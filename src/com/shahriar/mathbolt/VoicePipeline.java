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
