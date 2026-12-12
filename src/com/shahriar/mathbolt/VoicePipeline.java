package com.shahriar.mathbolt;

import java.io.ByteArrayOutputStream;

/**
 * Own voice pipeline (v1.4.0) — pure logic, unit-testable on the JVM.
 *
 * Why: Shahriar's phone has no working Google recognition service; every
 * system/in-app SpeechRecognizer path died with ERROR_CLIENT (5) across
 * v1.1.2–v1.3.0. Architecture change (Superpowers systematic-debugging:
 * 3+ fixes failed -> question the architecture): record ourselves with
 * AudioRecord (16 kHz mono PCM), then transcribe with (a) the user's own
 * online AI key (Gemini audio / OpenAI-compatible), or (b) an offline
 * Bengali ASR pack (sherpa-onnx streaming Zipformer, Vosk bn model,
 * auto-downloaded once, then offline forever). System recognizer is only
 * a last fallback, never the primary path.
 */
public class VoicePipeline {
    public static final int SAMPLE_RATE = 16000;
    public static final int MAX_SECONDS = 60;
    public static final int MIN_MS = 400;

    // ---- offline Bengali ASR pack (sherpa-onnx / Vosk bn, Apache-2.0) ----
    // alphacep/vosk-model-small-streaming-bn (Zipformer2, WER ~18% Common
    // Voice / ~33% Banspeech self-reported): honest quality — usable for
    // Bangla math dictation with editable transcript, online is better.
    public static final String PACK_BASE =
        "https://huggingface.co/alphacep/vosk-model-small-streaming-bn/resolve/main/";
    public static final String[] PACK_FILES = {
        "encoder.onnx", "decoder.onnx", "joiner.onnx", "tokens.txt"
    };
    public static final String[] PACK_URLS = {
        PACK_BASE + "am-onnx/encoder.onnx",
        PACK_BASE + "am-onnx/decoder.onnx",
        PACK_BASE + "am-onnx/joiner.onnx",
        PACK_BASE + "lang/tokens.txt"
    };
    public static final long[] PACK_SIZES = {90994145L, 2093080L, 1026462L, 6252L};
    public static long packTotalBytes() {
        long s = 0; for (long v : PACK_SIZES) s += v; return s;
    }
    /** A downloaded file counts only at >=98% of expected size (truncated
     *  downloads must never be treated as a ready pack). */
    public static boolean packFileOk(int i, long actual) {
        return actual >= PACK_SIZES[i] * 98 / 100;
    }

    // ---- offline English ASR pack (v1.5.0) ----
    // Root cause of "whatever I speak, it writes Bangla": only a Bengali
    // model existed, so English speech was forced into Bangla phonetics.
    // sherpa-onnx streaming Zipformer English int8 (k2-fsa, Apache-2.0,
    // csukuangfj/sherpa-onnx-streaming-zipformer-en-2023-06-26,
    // chunk-16-left-128 int8): ~73 MB one-time download, then offline.
    public static final String EN_PACK_BASE =
        "https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-en-2023-06-26/resolve/main/";
    public static final String[] EN_PACK_FILES = {
        "encoder.onnx", "decoder.onnx", "joiner.onnx", "tokens.txt"
    };
    public static final String[] EN_PACK_URLS = {
        EN_PACK_BASE + "encoder-epoch-99-avg-1-chunk-16-left-128.int8.onnx",
        EN_PACK_BASE + "decoder-epoch-99-avg-1-chunk-16-left-128.int8.onnx",
        EN_PACK_BASE + "joiner-epoch-99-avg-1-chunk-16-left-128.int8.onnx",
        EN_PACK_BASE + "tokens.txt"
    };
    public static final long[] EN_PACK_SIZES = {71083163L, 1307236L, 259335L, 5048L};
    public static long enPackTotalBytes() {
        long s = 0; for (long v : EN_PACK_SIZES) s += v; return s;
    }
    public static boolean enPackFileOk(int i, long actual) {
        return actual >= EN_PACK_SIZES[i] * 98 / 100;
    }

    /** How math-like / parseable a transcript is. Both BN and EN models
     *  transcribe the same recording; the better-scoring transcript wins,
     *  so English speech comes out English/math and Bangla stays Bangla. */
    public static int transcriptScore(String raw) {
        String t = cleanTranscript(raw);
        if (t.isEmpty() || !looksLikeProblem(t)) return 0;
        String compact = Solver.compactMath(Solver.cleanSpoken(t));
        int score = 0;
        if (compact.matches(".*[0-9xyz].*=.*[0-9xyz].*")) score += 60;      // equation
        if (compact.matches(".*\\d.*[+\\-*/^].*\\d.*")) score += 30;        // arithmetic
        if (compact.matches("(?i).*(sin|cos|tan|log|ln|sqrt|d/dx|integrate|limit).*")) score += 20;
        int digits = 0, ops = 0;
        for (char c : compact.toCharArray()) {
            if (Character.isDigit(c)) digits++;
            if ("+-*/=^".indexOf(c) >= 0) ops++;
        }
        score += Math.min(digits, 10) * 2 + Math.min(ops, 6) * 3;
        // real-word ratio of the raw transcript; gibberish penalized
        score += (int) Math.round((1.0 - OcrQuality.gibberishRatio(t)) * 30);
        score += Math.min(OcrQuality.qualityScore(t) / 5, 20);
        // leftover unconverted Bangla/Latin word soup after normalization
        String cleaned = Solver.cleanSpoken(t);
        int leftover = 0;
        for (String tok : cleaned.split("\\s+"))
            if (tok.length() > 2 && tok.matches(".*[\\u0980-\\u09FF].*")) leftover++;
        score -= leftover * 8;
        return Math.max(0, score);
    }
    /** 0 = first (Bangla) wins, 1 = second (English) wins. Ties keep Bangla
     *  unless the English transcript is plainly Latin math words. */
    public static int pickBestTranscript(String bn, String en) {
        int sb = transcriptScore(bn), se = transcriptScore(en);
        if (se > sb) return 1;
        if (sb > se) return 0;
        String e = cleanTranscript(en);
        return e.matches("(?i).*(square|minus|plus|equals|root|sin|cos|tan|log).*")
            && !cleanTranscript(bn).matches(".*[\\u0980-\\u09FF].*") ? 1 : 0;
    }

    /** 44-byte WAV header for 16-bit mono PCM. */
    public static byte[] wavHeader(int pcmBytes, int sampleRate) {
        ByteArrayOutputStream b = new ByteArrayOutputStream(44);
        writeAscii(b, "RIFF"); writeLe32(b, 36 + pcmBytes);
        writeAscii(b, "WAVE"); writeAscii(b, "fmt ");
        writeLe32(b, 16); writeLe16(b, 1); writeLe16(b, 1);
        writeLe32(b, sampleRate); writeLe32(b, sampleRate * 2);
        writeLe16(b, 2); writeLe16(b, 16);
        writeAscii(b, "data"); writeLe32(b, pcmBytes);
        return b.toByteArray();
    }
    public static byte[] toWav(byte[] pcm, int len, int sampleRate) {
        byte[] h = wavHeader(len, sampleRate);
        byte[] out = new byte[h.length + len];
        System.arraycopy(h, 0, out, 0, h.length);
        System.arraycopy(pcm, 0, out, h.length, len);
        return out;
    }
    private static void writeAscii(ByteArrayOutputStream b, String s) {
        for (int i = 0; i < s.length(); i++) b.write(s.charAt(i));
    }
    private static void writeLe32(ByteArrayOutputStream b, int v) {
        b.write(v & 0xff); b.write((v >> 8) & 0xff);
        b.write((v >> 16) & 0xff); b.write((v >> 24) & 0xff);
    }
    private static void writeLe16(ByteArrayOutputStream b, int v) {
        b.write(v & 0xff); b.write((v >> 8) & 0xff);
    }

    /** PCM16 little-endian -> float [-1,1] for sherpa-onnx. */
    public static float[] pcmToFloat(byte[] pcm, int len) {
        int n = len / 2;
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            int v = (pcm[2 * i] & 0xff) | (pcm[2 * i + 1] << 8);
            out[i] = v / 32768f;
        }
        return out;
    }
    /** RMS level 0..1 of a PCM16 chunk (real mic level for the UI). */
    public static double rmsLevel(byte[] pcm, int len) {
        int n = len / 2;
        if (n == 0) return 0;
        double sum = 0;
        for (int i = 0; i < n; i++) {
            int v = (pcm[2 * i] & 0xff) | (pcm[2 * i + 1] << 8);
            double f = v / 32768.0;
            sum += f * f;
        }
        return Math.min(1.0, Math.sqrt(sum / n) * 3.0);
    }
    public static boolean tooShort(long ms) { return ms < MIN_MS; }
    public static boolean silent(double peakRms) { return peakRms < 0.01; }

    /** Clean a raw transcript from any engine: strip code fences/quotes/
     *  labels, collapse whitespace. Returns "" for NO_SPEECH/empty so the
     *  caller refuses honestly instead of solving garbage. */
    public static String cleanTranscript(String raw) {
        if (raw == null) return "";
        String t = raw.trim();
        t = t.replaceAll("(?s)^```[a-zA-Z]*\\s*", "").replaceAll("(?s)\\s*```$", "");
        t = t.replaceAll("(?i)^(transcript|transcription|text)\\s*:\\s*", "");
        if (t.length() >= 2 && ((t.startsWith("\"") && t.endsWith("\""))
                || (t.startsWith("“") && t.endsWith("”"))))
            t = t.substring(1, t.length() - 1).trim();
        t = t.replaceAll("\\s+", " ").trim();
        if (t.equalsIgnoreCase("NO_SPEECH") || t.equalsIgnoreCase("[no speech]")
                || t.equalsIgnoreCase("no speech")) return "";
        return t;
    }
    /** Garbage guard: a transcript with almost no letters/digits/math is
     *  not a problem — never auto-solve it. */
    public static boolean looksLikeProblem(String t) {
        if (t == null) return false;
        String s = t.trim();
        if (s.length() < 2) return false;
        int meaningful = 0;
        for (char c : s.toCharArray())
            if (Character.isLetterOrDigit(c) || "+-*/=^()√∫πθ%".indexOf(c) >= 0) meaningful++;
        return meaningful >= 2 && meaningful * 2 >= s.length() / 2;
    }
}
