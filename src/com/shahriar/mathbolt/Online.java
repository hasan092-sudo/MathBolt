package com.shahriar.mathbolt;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.Charset;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import org.json.JSONArray;
import org.json.JSONObject;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

/**
 * Optional online AI solving with the user's own API key (bring-your-own-key).
 *
 * Honesty rules enforced here:
 *  - No key / bad key / quota / no network  -> clear onError, never a fake answer.
 *  - An online answer alone is UNVERIFIED (it was not checked locally).
 *  - It becomes VERIFIED only when it numerically agrees with an offline
 *    VERIFIED answer. Disagreement -> CONFLICT (after one unbiased retry),
 *    with both answers shown and neither presented as trustworthy.
 *
 * Callbacks are invoked on the background worker thread; the caller is
 * responsible for posting to the UI thread.
 *
 * The pure-logic methods (extractFinalNumber, crossCheck, buildPrompt,
 * keyHelp) have no Android dependencies and are unit-testable on the JVM.
 * Only encryptKey/decryptKey touch Android APIs (AndroidKeyStore, Base64).
 */
public class Online {

    public interface Callback {
        void onResult(Solution s);
        void onError(String messageBnEn);
    }

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final int TIMEOUT_MS = 30000;
    private static final String KEY_ALIAS = "mathbolt_api_key";

    // ------------------------------------------------------------------
    // Public async API
    // ------------------------------------------------------------------

    /**
     * Solve with an online provider and cross-check against the offline
     * solution (may be null). provider: "gemini" or "openai"
     * (OpenAI-compatible). Empty endpoint/model -> provider defaults.
     */
    public static void solveAsync(final String provider, final String endpoint,
                                  final String model, final String apiKey,
                                  final String problem, final boolean bn,
                                  final Solution offline, final Callback cb) {
        Thread t = new Thread(new Runnable() {
            public void run() {
                try {
                    String err = validate(provider, apiKey, bn);
                    if (err != null) { cb.onError(err); return; }
                    if (problem == null || problem.trim().isEmpty()) {
                        cb.onError(bn ? "প্রশ্নটি খালি — আগে প্রশ্ন লিখুন।"
                                      : "The problem is empty — please enter a problem first.");
                        return;
                    }
                    String text = request(provider, endpoint, model, apiKey,
                            buildPrompt(problem, bn), bn);
                    Solution online = solutionFromAiText(text, problem, offline, bn);

                    boolean offlineVerifiedNumeric = offline != null
                            && offline.status == Solution.Status.VERIFIED
                            && !Double.isNaN(offline.numericAnswer);
                    boolean disagree = offlineVerifiedNumeric
                            && !Double.isNaN(online.numericAnswer)
                            && !numbersAgree(offline.numericAnswer, online.numericAnswer);

                    if (disagree) {
                        // Retry ONCE, without revealing the offline answer
                        // (no biasing): just say a previous attempt differed.
                        try {
                            String retryText = request(provider, endpoint, model, apiKey,
                                    buildRetryPrompt(problem, bn), bn);
                            Solution second = solutionFromAiText(retryText, problem, offline, bn);
                            cb.onResult(crossCheck(offline, second, bn));
                        } catch (OnlineError retryErr) {
                            Solution conflict = crossCheck(offline, online, bn);
                            conflict.note = conflict.note + (bn
                                    ? " দ্বিতীয়বার যাচাইয়ের চেষ্টা ব্যর্থ হয়েছে: "
                                    : " A second checking attempt failed: ")
                                    + retryErr.getMessage();
                            cb.onResult(conflict);
                        }
                        return;
                    }
                    cb.onResult(crossCheck(offline, online, bn));
                } catch (OnlineError e) {
                    cb.onError(e.getMessage());
                } catch (Exception e) {
                    cb.onError(bn ? "অনলাইন সমাধানে অপ্রত্যাশিত সমস্যা হয়েছে। আবার চেষ্টা করুন।"
                                  : "Unexpected problem with the online solver. Please try again.");
                }
            }
        }, "mathbolt-online");
        t.start();
    }

    public interface TextCallback {
        void onText(String text);
        void onError(String messageBnEn);
    }

    /** Online vision (v1.3.0): transcribe ONLY the questions from a photo,
     *  exactly, Bangla+English+math, numbered in reading order. The caller
     *  labels the source; nothing is invented here — empty/error is honest. */
    public static void transcribePhotoAsync(final String provider, final String endpoint,
                                  final String model, final String apiKey,
                                  final String jpegBase64, final TextCallback cb) {
        Thread t = new Thread(new Runnable() {
            public void run() {
                try {
                    String err = validate(provider, apiKey, true);
                    if (err != null) { cb.onError(err); return; }
                    String prompt = "Transcribe ONLY the questions/problems visible in this photo, "
                        + "exactly as written (Bangla, English and math/chemistry symbols preserved). "
                        + "Number them in reading order: 1. ... 2. ... 3. ... "
                        + "Do NOT solve them. Do NOT add explanations, headers, page numbers or options "
                        + "that are not part of a question. If a word is unreadable write [?] in its place. "
                        + "If there is no question in the photo, reply exactly: NO_QUESTION";
                    String text = requestImage(provider, endpoint, model, apiKey, prompt, jpegBase64);
                    if (text == null || text.trim().isEmpty() || text.trim().equals("NO_QUESTION")) {
                        cb.onError("\u099B\u09AC\u09BF\u09A4\u09C7 \u09AA\u09CD\u09B0\u09B6\u09CD\u09A8 \u09AA\u09BE\u0993\u09AF\u09BC\u09BE \u09AF\u09BE\u09AF\u09BC\u09A8\u09BF\u0964");
                        return;
                    }
                    cb.onText(text.trim());
                } catch (OnlineError e) {
                    cb.onError(e.getMessage());
                } catch (Exception e) {
                    cb.onError("\u0985\u09A8\u09B2\u09BE\u0987\u09A8\u09C7 \u099B\u09AC\u09BF \u09AA\u09A1\u09BC\u09BE \u09AF\u09BE\u09AF\u09BC\u09A8\u09BF\u0964 \u0986\u09AC\u09BE\u09B0 \u099A\u09C7\u09B7\u09CD\u099F\u09BE \u0995\u09B0\u09C1\u09A8\u0964");
                }
            }
        }, "mathbolt-vision");
        t.start();
    }


    /** Online voice (v1.4.0): transcribe a WAV recording with the user's own
     *  key. Own AudioRecord pipeline — no dependence on the phone's Google
     *  recognition service (error 5 on Shahriar's phone). Transcribe-only;
     *  the caller shows the text editable and never auto-solves it. */
    public static void transcribeAudioAsync(final String provider, final String endpoint,
                                  final String model, final String apiKey,
                                  final String wavBase64, final TextCallback cb) {
        Thread t = new Thread(new Runnable() {
            public void run() {
                try {
                    String err = validate(provider, apiKey, true);
                    if (err != null) { cb.onError(err); return; }
                    String prompt = "Transcribe this audio EXACTLY as spoken. The speaker uses "
                        + "Bangla, English, or mixed Bangla-English, usually dictating a "
                        + "math/physics/chemistry problem. Write Bangla words in Bengali script, "
                        + "English words in English, numbers as digits, and math symbols as "
                        + "symbols (+ - * / = ^ sqrt integral derivative pi theta) where clearly "
                        + "spoken. Output ONLY the transcript, no explanation, no solving. "
                        + "If there is no clear speech, reply exactly: NO_SPEECH";
                    String text = requestMedia(provider, endpoint, model, apiKey, prompt,
                            "audio/wav", wavBase64, true);
                    String clean = VoicePipeline.cleanTranscript(text);
                    if (clean.isEmpty()) {
                        cb.onError("\u09AD\u09AF\u09BC\u09C7\u09B8\u09C7 \u09B8\u09CD\u09AA\u09B7\u09CD\u099F \u0995\u09CB\u09A8\u09CB \u0985\u0999\u09CD\u0995 \u09B6\u09CB\u09A8\u09BE \u09AF\u09BE\u09AF\u09BC\u09A8\u09BF\u0964 \u0986\u09AC\u09BE\u09B0 \u09B8\u09CD\u09AA\u09B7\u09CD\u099F \u0995\u09B0\u09C7, \u0995\u09BE\u099B\u09C7 \u09A5\u09C7\u0995\u09C7 \u09AC\u09B2\u09C1\u09A8\u0964");
                        return;
                    }
                    cb.onText(clean);
                } catch (OnlineError e) {
                    cb.onError(e.getMessage());
                } catch (Exception e) {
                    cb.onError("\u0985\u09A8\u09B2\u09BE\u0987\u09A8\u09C7 \u09AD\u09AF\u09BC\u09C7\u09B8 \u09B6\u09CB\u09A8\u09BE \u09AF\u09BE\u09AF\u09BC\u09A8\u09BF\u0964 \u0986\u09AC\u09BE\u09B0 \u099A\u09C7\u09B7\u09CD\u099F\u09BE \u0995\u09B0\u09C1\u09A8, \u09AC\u09BE \u0985\u09AB\u09B2\u09BE\u0987\u09A8 \u09AA\u09CD\u09AF\u09BE\u0995 \u09A6\u09BF\u09AF\u09BC\u09C7 \u09B6\u09C1\u09A8\u09C1\u09A8\u0964");
                }
            }
        }, "mathbolt-voice-online");
        t.start();
    }
    private static String requestImage(String provider, String endpoint, String model,
                                  String apiKey, String prompt, String jpegBase64)
            throws OnlineError {
        return requestMedia(provider, endpoint, model, apiKey, prompt,
                "image/jpeg", jpegBase64, false);
    }
    private static String requestMedia(String provider, String endpoint, String model,
                                  String apiKey, String prompt, String mime,
                                  String mediaBase64, boolean audio)
            throws OnlineError {
        boolean gemini = "gemini".equals(provider.trim().toLowerCase());
        String useModel = (model == null || model.trim().isEmpty())
                ? (gemini ? "gemini-2.0-flash" : "gpt-4o-mini") : model.trim();
        String url;
        if (endpoint != null && !endpoint.trim().isEmpty()) url = endpoint.trim().replace("{model}", useModel);
        else if (gemini) url = "https://generativelanguage.googleapis.com/v1beta/models/" + useModel + ":generateContent";
        else url = "https://api.openai.com/v1/chat/completions";
        String body;
        try {
            if (gemini) {
                JSONObject textPart = new JSONObject(); textPart.put("text", prompt);
                JSONObject inline = new JSONObject();
                inline.put("mime_type", mime); inline.put("data", mediaBase64);
                JSONObject imgPart = new JSONObject(); imgPart.put("inline_data", inline);
                JSONArray parts = new JSONArray(); parts.put(textPart); parts.put(imgPart);
                JSONObject content = new JSONObject(); content.put("parts", parts);
                JSONArray contents = new JSONArray(); contents.put(content);
                JSONObject gen = new JSONObject(); gen.put("temperature", 0.0); gen.put("maxOutputTokens", 4096);
                JSONObject root = new JSONObject(); root.put("contents", contents); root.put("generationConfig", gen);
                body = root.toString();
            } else {
                JSONObject textPart = new JSONObject(); textPart.put("type", "text"); textPart.put("text", prompt);
                JSONObject imgPart = new JSONObject();
                if (audio) {
                    JSONObject ia = new JSONObject();
                    ia.put("data", mediaBase64); ia.put("format", "wav");
                    imgPart.put("type", "input_audio"); imgPart.put("input_audio", ia);
                } else {
                    JSONObject imgUrl = new JSONObject();
                    imgUrl.put("url", "data:" + mime + ";base64," + mediaBase64);
                    imgPart.put("type", "image_url"); imgPart.put("image_url", imgUrl);
                }
                JSONArray content = new JSONArray(); content.put(textPart); content.put(imgPart);
                JSONObject msg = new JSONObject(); msg.put("role", "user"); msg.put("content", content);
                JSONArray messages = new JSONArray(); messages.put(msg);
                JSONObject root = new JSONObject(); root.put("model", useModel); root.put("messages", messages); root.put("temperature", 0.0);
                body = root.toString();
            }
        } catch (Exception e) {
            throw new OnlineError("\u0985\u09A8\u09C1\u09B0\u09CB\u09A7 \u09A4\u09C8\u09B0\u09BF \u0995\u09B0\u09BE \u09AF\u09BE\u09AF\u09BC\u09A8\u09BF\u0964");
        }
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(TIMEOUT_MS); conn.setReadTimeout(60000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            if (gemini) conn.setRequestProperty("x-goog-api-key", apiKey.trim());
            else conn.setRequestProperty("Authorization", "Bearer " + apiKey.trim());
            byte[] payload = body.getBytes(UTF8);
            conn.setFixedLengthStreamingMode(payload.length);
            OutputStream os = conn.getOutputStream();
            try { os.write(payload); } finally { os.close(); }
            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                String resp = readAll(conn.getInputStream());
                return gemini ? parseGemini(resp) : parseOpenAi(resp);
            }
            String errBody = "";
            try { InputStream es = conn.getErrorStream(); if (es != null) errBody = readAll(es); }
            catch (Exception ignored) { }
            throw httpError(code, errBody, true);
        } catch (OnlineError e) { throw e; }
        catch (UnknownHostException e) { throw new OnlineError("\u0987\u09A8\u09CD\u099F\u09BE\u09B0\u09A8\u09C7\u099F \u09B8\u0982\u09AF\u09CB\u0997 \u09AA\u09BE\u0993\u09AF\u09BC\u09BE \u09AF\u09BE\u099A\u09CD\u099B\u09C7 \u09A8\u09BE\u0964"); }
        catch (SocketTimeoutException e) { throw new OnlineError("\u09B8\u09BE\u09B0\u09CD\u09AD\u09BE\u09B0 \u0989\u09A4\u09CD\u09A4\u09B0 \u09A6\u09BF\u09A4\u09C7 \u09A6\u09C7\u09B0\u09BF \u0995\u09B0\u09C7\u099B\u09C7\u0964 \u0986\u09AC\u09BE\u09B0 \u099A\u09C7\u09B7\u09CD\u099F\u09BE \u0995\u09B0\u09C1\u09A8\u0964"); }
        catch (IOException e) { throw new OnlineError("\u09A8\u09C7\u099F\u0993\u09AF\u09BC\u09BE\u09B0\u09CD\u0995 \u09B8\u09AE\u09B8\u09CD\u09AF\u09BE \u09B9\u09AF\u09BC\u09C7\u099B\u09C7\u0964"); }
        catch (Exception e) { throw new OnlineError("\u0985\u09A8\u09B2\u09BE\u0987\u09A8\u09C7 \u099B\u09AC\u09BF \u09AA\u09A1\u09BC\u09BE \u09AC\u09CD\u09AF\u09B0\u09CD\u09A5 \u09B9\u09AF\u09BC\u09C7\u099B\u09C7\u0964"); }
        finally { if (conn != null) conn.disconnect(); }
    }

    /** Test that provider/endpoint/model/key actually work. */
    public static void testAsync(final String provider, final String endpoint,
                                 final String model, final String apiKey,
                                 final boolean bn, final Callback cb) {
        Thread t = new Thread(new Runnable() {
            public void run() {
                try {
                    String err = validate(provider, apiKey, bn);
                    if (err != null) { cb.onError(err); return; }
                    String text = request(provider, endpoint, model, apiKey,
                            "Reply with exactly this one line and nothing else:\nFINAL: 1", bn);
                    if (text == null || text.trim().isEmpty()) {
                        cb.onError(bn ? "সার্ভার থেকে খালি উত্তর এসেছে — মডেলের নাম ঠিক আছে কি না দেখুন।"
                                      : "The server returned an empty reply — check the model name.");
                        return;
                    }
                    Solution s = new Solution("math",
                            bn ? "API সংযোগ পরীক্ষা" : "API connection test");
                    s.answer = "OK";
                    s.numericAnswer = 1;
                    s.status = Solution.Status.VERIFIED;
                    s.note = bn ? "সংযোগ সফল হয়েছে। এই কী দিয়ে অনলাইন AI ব্যবহার করা যাবে।"
                                : "Connection succeeded. This key can be used for the online AI.";
                    s.step(bn ? "সার্ভার উত্তর দিয়েছে।" : "The server responded.");
                    cb.onResult(s);
                } catch (OnlineError e) {
                    cb.onError(e.getMessage());
                } catch (Exception e) {
                    cb.onError(bn ? "সংযোগ পরীক্ষায় অপ্রত্যাশিত সমস্যা হয়েছে।"
                                  : "Unexpected problem while testing the connection.");
                }
            }
        }, "mathbolt-online-test");
        t.start();
    }

    // ------------------------------------------------------------------
    // Pure logic (JVM unit-testable, no Android dependencies)
    // ------------------------------------------------------------------

    /** Prompt instructing the AI to solve honestly and end with FINAL:. */
    public static String buildPrompt(String problem, boolean bn) {
        StringBuilder b = new StringBuilder();
        if (bn) {
            b.append("তুমি HSC ও BUET ভর্তি পরীক্ষার স্তরের গণিত, পদার্থবিজ্ঞান ও রসায়নের একজন সতর্ক শিক্ষক।\n");
            b.append("নিচের প্রশ্নটি ধাপে ধাপে সমাধান করো। পুরো উত্তর বাংলায় (বাংলা অক্ষরে) লেখো; ");
            b.append("শুধু গাণিতিক চিহ্ন, একক ও সূত্র ইংরেজি/প্রতীকে থাকতে পারে।\n");
            b.append("নিয়ম:\n");
            b.append("১. প্রতিটি ধাপে কোন সূত্র ব্যবহার করছ এবং কেন, তা সংক্ষেপে বলো।\n");
            b.append("২. একক ও মাত্রা ঠিক রাখো; শেষে সম্ভব হলে উত্তরটি মূল সমীকরণে বসিয়ে যাচাই করো।\n");
            b.append("৩. প্রশ্ন অস্পষ্ট হলে কোন অনুমান নিচ্ছ তা স্পষ্ট করে বলো।\n");
            b.append("৪. নিশ্চিত না হলে সৎভাবে অনিশ্চয়তার কথা বলো — কখনো অনুমান করে উত্তর বানাবে না।\n");
            b.append("৫. উত্তরের একদম শেষ লাইনে ঠিক এই আকারে লেখো:\n");
            b.append("FINAL: <একটি মাত্র সংখ্যা হলে সেই সংখ্যা (একক ছাড়া, দশমিক আকারে), নইলে সংক্ষিপ্ত উত্তর>\n");
            b.append("FINAL লাইনের পরে আর কিছু লিখবে না।\n\n");
            b.append("প্রশ্ন:\n").append(problem == null ? "" : problem.trim());
        } else {
            b.append("You are a careful HSC and BUET admission level teacher of mathematics, physics and chemistry.\n");
            b.append("Solve the problem below step by step, in English.\n");
            b.append("Rules:\n");
            b.append("1. At each step, briefly state which formula you use and why.\n");
            b.append("2. Keep units and dimensions correct; at the end, verify by substituting back when possible.\n");
            b.append("3. If the problem is ambiguous, state your assumption explicitly.\n");
            b.append("4. If you are not sure, honestly say so — never guess or fabricate an answer.\n");
            b.append("5. End your reply with exactly one final line in this form:\n");
            b.append("FINAL: <the numeric answer if it is a single number (no unit, decimal form), otherwise a short answer>\n");
            b.append("Write nothing after the FINAL line.\n\n");
            b.append("Problem:\n").append(problem == null ? "" : problem.trim());
        }
        return b.toString();
    }

    /** Retry prompt: notes a conflict without revealing any other answer. */
    private static String buildRetryPrompt(String problem, boolean bn) {
        String extra = bn
                ? "\n\nবিশেষ নির্দেশ: আগের একটি চেষ্টায় এই প্রশ্নের ভিন্ন ফলাফল এসেছিল। "
                  + "আগের ফলাফল সম্পর্কে কিছু ধরে না নিয়ে, একদম শুরু থেকে খুব সতর্কভাবে আবার সমাধান করো, "
                  + "প্রতিটি হিসাব দুবার করে মিলিয়ে দেখো।"
                : "\n\nImportant: a previous attempt at this problem gave a different result. "
                  + "Without assuming anything about that result, re-solve carefully from scratch "
                  + "and double-check every calculation.";
        return buildPrompt(problem, bn) + extra;
    }

    /**
     * Extract the final numeric answer from AI text.
     * Prefers a "FINAL: <number>" line; otherwise takes the first number
     * after the last "answer"/"উত্তর" mention. Returns null if none.
     */
    public static Double extractFinalNumber(String aiText) {
        if (aiText == null || aiText.trim().isEmpty()) return null;
        String text = normalizeDigits(aiText);

        Pattern finalPat = Pattern.compile("(?im)^\\s*FINAL\\s*[:：]\\s*(.+)$");
        Matcher m = finalPat.matcher(text);
        String finalSegment = null;
        while (m.find()) finalSegment = m.group(1); // last FINAL line wins
        if (finalSegment != null) {
            Double v = parseFirstNumber(finalSegment);
            if (v != null) return v;
            // FINAL present but non-numeric (e.g. "FINAL: x = 2, y = 3"
            // still yields first number above; "FINAL: no solution" -> null)
            return null;
        }

        String lower = text.toLowerCase();
        int idx = Math.max(lower.lastIndexOf("answer"), text.lastIndexOf("উত্তর"));
        if (idx >= 0) {
            String tail = text.substring(idx);
            // Only look within the remainder of that line / short window,
            // so a stray later number is not mistaken for the answer.
            int nl = tail.indexOf('\n');
            String window = (nl >= 0) ? tail.substring(0, Math.min(tail.length(), nl + 80))
                                     : tail;
            return parseFirstNumber(window);
        }
        return null;
    }

    /**
     * Merge offline + online solutions honestly.
     *  - Both numeric and offline VERIFIED: agree -> VERIFIED;
     *    disagree -> CONFLICT showing both, trusting neither.
     *  - Offline VERIFIED but online has no number: keep the offline
     *    answer, note the online one could not be cross-checked.
     *  - Otherwise the online answer stands alone as UNVERIFIED.
     * Inputs are not mutated.
     */
    public static Solution crossCheck(Solution offline, Solution online, boolean bn) {
        if (online == null) {
            if (offline != null) return copyOf(offline);
            Solution s = new Solution("math", "");
            s.status = Solution.Status.UNSUPPORTED;
            s.note = bn ? "কোনো উত্তর পাওয়া যায়নি।" : "No answer was obtained.";
            return s;
        }

        boolean offlineVerified = offline != null
                && offline.status == Solution.Status.VERIFIED;
        boolean offlineNumeric = offline != null && !Double.isNaN(offline.numericAnswer);
        boolean onlineNumeric = !Double.isNaN(online.numericAnswer);

        if (offlineVerified && offlineNumeric && onlineNumeric) {
            if (numbersAgree(offline.numericAnswer, online.numericAnswer)) {
                Solution s = new Solution(offline.subject,
                        offline.title.isEmpty() ? online.title : offline.title);
                s.answer = offline.answer;
                s.numericAnswer = offline.numericAnswer;
                s.status = Solution.Status.VERIFIED;
                s.steps.addAll(offline.steps);
                if (!online.steps.isEmpty()) {
                    s.step(bn ? "— অনলাইন AI-এর ধাপসমূহ —" : "— Online AI steps —");
                    s.steps.addAll(online.steps);
                }
                s.note = bn ? "অফলাইন যাচাইকৃত উত্তর ও অনলাইন AI-এর উত্তর মিলেছে।"
                            : "The offline verified answer and the online AI answer agree.";
                return s;
            }
            // Disagreement: show both, trust neither.
            Solution s = new Solution(offline.subject,
                    offline.title.isEmpty() ? online.title : offline.title);
            String offAns = offline.answer.isEmpty()
                    ? formatNumber(offline.numericAnswer) : offline.answer;
            String onAns = online.answer.isEmpty()
                    ? formatNumber(online.numericAnswer) : online.answer;
            s.answer = bn ? ("অফলাইন (যাচাইকৃত): " + offAns + "  |  অনলাইন AI: " + onAns)
                          : ("Offline (verified): " + offAns + "  |  Online AI: " + onAns);
            s.numericAnswer = Double.NaN;
            s.status = Solution.Status.CONFLICT;
            s.step(bn ? "অফলাইন উত্তরের ধাপসমূহ:" : "Offline solution steps:");
            s.steps.addAll(offline.steps);
            s.step(bn ? ("অফলাইন উত্তর: " + offAns) : ("Offline answer: " + offAns));
            s.step(bn ? "অনলাইন AI-এর ধাপসমূহ:" : "Online AI steps:");
            s.steps.addAll(online.steps);
            s.step(bn ? ("অনলাইন AI-এর উত্তর: " + onAns) : ("Online AI answer: " + onAns));
            s.note = bn ? "দুটি পদ্ধতির উত্তর মেলেনি — কোনোটিই নিশ্চিত ধরে নেবেন না। "
                          + "প্রশ্নটি ঠিকমতো লেখা হয়েছে কি না আবার পরীক্ষা করুন।"
                        : "The two methods disagree — do not trust either answer yet. "
                          + "Please re-check that the problem was entered correctly.";
            return s;
        }

        if (offlineVerified) {
            // Online gave no single number to compare: keep offline answer.
            Solution s = copyOf(offline);
            if (!online.steps.isEmpty()) {
                s.step(bn ? "— অনলাইন AI-এর ধাপসমূহ (সংখ্যায় মেলানো যায়নি) —"
                          : "— Online AI steps (could not be compared numerically) —");
                s.steps.addAll(online.steps);
            }
            s.note = bn ? "অফলাইন উত্তরটি যাচাইকৃত। অনলাইন AI-এর উত্তরে একক সংখ্যা না থাকায় "
                          + "সংখ্যাগতভাবে মিলিয়ে দেখা যায়নি।"
                        : "The offline answer is verified. The online AI answer had no single "
                          + "number, so it could not be cross-checked numerically.";
            return s;
        }

        // Online stands alone: honest UNVERIFIED.
        Solution s = copyOf(online);
        s.status = Solution.Status.UNVERIFIED;
        s.note = bn ? "অনলাইন AI-এর উত্তর, স্থানীয়ভাবে যাচাই করা যায়নি"
                    : "Online AI answer; it could not be verified locally.";
        return s;
    }

    /** Step-by-step help for getting a free Gemini API key. */
    public static String keyHelp(boolean bn) {
        if (bn) {
            return "বিনামূল্যে Gemini API কী পাওয়ার ধাপ:\n"
                    + "১. ব্রাউজারে aistudio.google.com খুলুন এবং নিজের Google অ্যাকাউন্ট দিয়ে সাইন ইন করুন।\n"
                    + "২. বাম পাশে বা উপরে \"Get API key\" অপশনে চাপ দিন।\n"
                    + "৩. \"Create API key\" বোতামে চাপ দিন (প্রয়োজনে একটি প্রজেক্ট বেছে নিন বা নতুন তৈরি করুন)।\n"
                    + "৪. তৈরি হওয়া কীটি কপি করুন।\n"
                    + "৫. এই অ্যাপের সেটিংসে প্রোভাইডার হিসেবে Gemini বেছে নিয়ে কীটি বসিয়ে সংরক্ষণ করুন, তারপর \"পরীক্ষা\" দিয়ে যাচাই করুন।\n\n"
                    + "মনে রাখুন:\n"
                    + "• কীটি শুধু আপনার ফোনেই এনক্রিপ্ট করে রাখা হয়; অ্যাপের সার্ভারে পাঠানো হয় না।\n"
                    + "• বিনামূল্যের স্তরে দৈনিক/মিনিটপ্রতি ব্যবহারের সীমা থাকতে পারে; সীমা শেষ হলে অ্যাপ সেটা জানিয়ে দেবে।\n"
                    + "• কীটি কারো সঙ্গে ভাগ করবেন না, চ্যাটে বা স্ক্রিনশটে পাঠাবেন না।\n"
                    + "• সন্দেহ হলে Google AI Studio থেকে কীটি মুছে নতুন কী তৈরি করুন।";
        }
        return "How to get a free Gemini API key:\n"
                + "1. Open aistudio.google.com in a browser and sign in with your Google account.\n"
                + "2. Tap \"Get API key\" (left side / top).\n"
                + "3. Tap \"Create API key\" (choose a project, or create a new one if asked).\n"
                + "4. Copy the key that is created.\n"
                + "5. In this app's settings, choose Gemini as the provider, paste the key, save, then run the test.\n\n"
                + "Please note:\n"
                + "• The key is stored encrypted only on your device; it is not sent to any app server.\n"
                + "• The free tier may have daily / per-minute usage limits; the app will tell you if a limit is hit.\n"
                + "• Never share the key with anyone, or send it in chat or screenshots.\n"
                + "• If in doubt, delete the key in Google AI Studio and create a new one.";
    }

    // ------------------------------------------------------------------
    // Encrypted key storage (AndroidKeyStore AES/GCM, API 23+)
    // ------------------------------------------------------------------

    /** Encrypt with a device-bound AndroidKeyStore key. Null on failure. */
    public static String encryptKey(String plain) {
        if (plain == null || plain.isEmpty()) return null;
        try {
            SecretKey key = getOrCreateKey();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key);
            byte[] iv = cipher.getIV();
            byte[] ct = cipher.doFinal(plain.getBytes(UTF8));
            return "v1:" + Base64.encodeToString(iv, Base64.NO_WRAP)
                    + ":" + Base64.encodeToString(ct, Base64.NO_WRAP);
        } catch (Throwable e) {
            return null;
        }
    }

    /** Decrypt a value produced by encryptKey. Null on any failure. */
    public static String decryptKey(String stored) {
        if (stored == null || stored.isEmpty()) return null;
        try {
            String[] parts = stored.split(":");
            if (parts.length != 3 || !"v1".equals(parts[0])) return null;
            byte[] iv = Base64.decode(parts[1], Base64.NO_WRAP);
            byte[] ct = Base64.decode(parts[2], Base64.NO_WRAP);
            KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
            ks.load(null);
            SecretKey key = (SecretKey) ks.getKey(KEY_ALIAS, null);
            if (key == null) return null;
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(ct), UTF8);
        } catch (Throwable e) {
            return null;
        }
    }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(KEY_ALIAS)) {
            SecretKey existing = (SecretKey) ks.getKey(KEY_ALIAS, null);
            if (existing != null) return existing;
        }
        KeyGenerator gen = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return gen.generateKey();
    }

    // ------------------------------------------------------------------
    // Networking
    // ------------------------------------------------------------------

    private static class OnlineError extends Exception {
        OnlineError(String message) { super(message); }
    }

    private static String validate(String provider, String apiKey, boolean bn) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            return bn ? "API কী দেওয়া হয়নি। সেটিংসে নিজের API কী বসান — "
                        + "বিনামূল্যে Gemini কী পাওয়ার ধাপ সেটিংসেই দেওয়া আছে।"
                      : "No API key provided. Add your own API key in settings — "
                        + "steps for a free Gemini key are shown there.";
        }
        String p = provider == null ? "" : provider.trim().toLowerCase();
        if (!"gemini".equals(p) && !"openai".equals(p)) {
            return bn ? "অজানা প্রোভাইডার। Gemini অথবা OpenAI বেছে নিন।"
                      : "Unknown provider. Choose Gemini or OpenAI.";
        }
        return null;
    }

    /** One HTTP round-trip; returns the AI's text or throws OnlineError. */
    private static String request(String provider, String endpoint, String model,
                                  String apiKey, String prompt, boolean bn)
            throws OnlineError {
        boolean gemini = "gemini".equals(provider.trim().toLowerCase());
        String useModel = (model == null || model.trim().isEmpty())
                ? (gemini ? "gemini-2.0-flash" : "gpt-4o-mini")
                : model.trim();
        String url;
        if (endpoint != null && !endpoint.trim().isEmpty()) {
            url = endpoint.trim().replace("{model}", useModel);
        } else if (gemini) {
            url = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + useModel + ":generateContent";
        } else {
            url = "https://api.openai.com/v1/chat/completions";
        }

        String body;
        try {
            body = gemini ? geminiBody(prompt) : openAiBody(useModel, prompt);
        } catch (Exception e) {
            throw new OnlineError(bn ? "অনুরোধ তৈরি করা যায়নি।"
                                     : "Could not build the request.");
        }

        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "application/json");
            if (gemini) {
                conn.setRequestProperty("x-goog-api-key", apiKey.trim());
            } else {
                conn.setRequestProperty("Authorization", "Bearer " + apiKey.trim());
            }
            byte[] payload = body.getBytes(UTF8);
            conn.setFixedLengthStreamingMode(payload.length);
            OutputStream os = conn.getOutputStream();
            try { os.write(payload); } finally { os.close(); }

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                String resp = readAll(conn.getInputStream());
                String text = gemini ? parseGemini(resp) : parseOpenAi(resp);
                if (text == null || text.trim().isEmpty()) {
                    throw new OnlineError(bn
                            ? "AI থেকে খালি উত্তর এসেছে। মডেলের নাম ঠিক আছে কি না দেখে আবার চেষ্টা করুন।"
                            : "The AI returned an empty reply. Check the model name and try again.");
                }
                return text;
            }
            String errBody = "";
            try {
                InputStream es = conn.getErrorStream();
                if (es != null) errBody = readAll(es);
            } catch (Exception ignored) { }
            throw httpError(code, errBody, bn);
        } catch (OnlineError e) {
            throw e;
        } catch (UnknownHostException e) {
            throw new OnlineError(bn ? "ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
                                     : "No internet connection. Check your connection and try again.");
        } catch (SocketTimeoutException e) {
            throw new OnlineError(bn ? "সার্ভার উত্তর দিতে বেশি সময় নিচ্ছে (৩০ সেকেন্ড)। আবার চেষ্টা করুন।"
                                     : "The server took too long to respond (30s). Please try again.");
        } catch (IOException e) {
            throw new OnlineError(bn ? "নেটওয়ার্ক সমস্যা হয়েছে। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
                                     : "Network problem. Check your internet connection and try again.");
        } catch (Exception e) {
            throw new OnlineError(bn ? "অনলাইন অনুরোধ ব্যর্থ হয়েছে। এন্ডপয়েন্ট ঠিক আছে কি না দেখুন।"
                                     : "The online request failed. Check that the endpoint is correct.");
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static OnlineError httpError(int code, String errBody, boolean bn) {
        String detail = extractServerMessage(errBody);
        String suffix = detail.isEmpty() ? "" : (bn ? " সার্ভারের বার্তা: " : " Server said: ") + detail;
        if (code == 401 || code == 403) {
            return new OnlineError((bn ? "API কীটি সঠিক নয় বা অনুমতি নেই (HTTP " + code + ")। "
                                        + "কীটি আবার কপি করে বসান।"
                                       : "The API key is invalid or lacks permission (HTTP " + code + "). "
                                        + "Copy the key again and re-enter it.") + suffix);
        }
        if (code == 429) {
            return new OnlineError((bn ? "ব্যবহারের সীমা (কোটা) শেষ হয়েছে বা খুব ঘন ঘন অনুরোধ যাচ্ছে (HTTP 429)। "
                                        + "কিছুক্ষণ পরে আবার চেষ্টা করুন।"
                                       : "Usage quota exhausted or too many requests (HTTP 429). "
                                        + "Please wait a while and try again.") + suffix);
        }
        if (code == 400 || code == 404) {
            return new OnlineError((bn ? "অনুরোধ গ্রহণ হয়নি (HTTP " + code + ")। "
                                        + "মডেলের নাম ও এন্ডপয়েন্ট ঠিক আছে কি না দেখুন।"
                                       : "The request was rejected (HTTP " + code + "). "
                                        + "Check the model name and endpoint.") + suffix);
        }
        if (code >= 500) {
            return new OnlineError((bn ? "AI সার্ভারে সাময়িক সমস্যা (HTTP " + code + ")। পরে আবার চেষ্টা করুন।"
                                       : "Temporary AI server problem (HTTP " + code + "). Try again later.") + suffix);
        }
        return new OnlineError((bn ? "অনলাইন অনুরোধ ব্যর্থ হয়েছে (HTTP " + code + ")।"
                                   : "The online request failed (HTTP " + code + ").") + suffix);
    }

    /** Pull a short human message out of an error JSON, if present. */
    private static String extractServerMessage(String errBody) {
        if (errBody == null || errBody.trim().isEmpty()) return "";
        try {
            JSONObject root = new JSONObject(errBody);
            JSONObject err = root.optJSONObject("error");
            String msg = err != null ? err.optString("message", "")
                                     : root.optString("message", "");
            msg = msg.trim();
            if (msg.length() > 200) msg = msg.substring(0, 200) + "…";
            return msg;
        } catch (Exception e) {
            return "";
        }
    }

    private static String geminiBody(String prompt) throws Exception {
        JSONObject part = new JSONObject();
        part.put("text", prompt);
        JSONArray parts = new JSONArray();
        parts.put(part);
        JSONObject content = new JSONObject();
        content.put("parts", parts);
        JSONArray contents = new JSONArray();
        contents.put(content);
        JSONObject gen = new JSONObject();
        gen.put("temperature", 0.2);
        gen.put("maxOutputTokens", 4096);
        JSONObject root = new JSONObject();
        root.put("contents", contents);
        root.put("generationConfig", gen);
        return root.toString();
    }

    private static String openAiBody(String model, String prompt) throws Exception {
        JSONObject msg = new JSONObject();
        msg.put("role", "user");
        msg.put("content", prompt);
        JSONArray messages = new JSONArray();
        messages.put(msg);
        JSONObject root = new JSONObject();
        root.put("model", model);
        root.put("messages", messages);
        root.put("temperature", 0.2);
        return root.toString();
    }

    private static String parseGemini(String resp) {
        try {
            JSONObject root = new JSONObject(resp);
            JSONArray candidates = root.optJSONArray("candidates");
            if (candidates == null || candidates.length() == 0) return null;
            JSONObject content = candidates.optJSONObject(0) == null
                    ? null : candidates.optJSONObject(0).optJSONObject("content");
            if (content == null) return null;
            JSONArray parts = content.optJSONArray("parts");
            if (parts == null) return null;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length(); i++) {
                JSONObject p = parts.optJSONObject(i);
                if (p != null) sb.append(p.optString("text", ""));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private static String parseOpenAi(String resp) {
        try {
            JSONObject root = new JSONObject(resp);
            JSONArray choices = root.optJSONArray("choices");
            if (choices == null || choices.length() == 0) return null;
            JSONObject first = choices.optJSONObject(0);
            if (first == null) return null;
            JSONObject message = first.optJSONObject("message");
            if (message == null) return first.optString("text", null);
            Object content = message.opt("content");
            if (content instanceof String) return (String) content;
            if (content instanceof JSONArray) {
                JSONArray arr = (JSONArray) content;
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject p = arr.optJSONObject(i);
                    if (p != null) sb.append(p.optString("text", ""));
                }
                return sb.toString();
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        BufferedReader r = new BufferedReader(new InputStreamReader(in, UTF8));
        StringBuilder sb = new StringBuilder();
        char[] buf = new char[4096];
        int n;
        try {
            while ((n = r.read(buf)) != -1) sb.append(buf, 0, n);
        } finally {
            r.close();
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // Small pure helpers
    // ------------------------------------------------------------------

    private static Solution solutionFromAiText(String text, String problem,
                                               Solution offline, boolean bn) {
        Solution s = new Solution(offline != null ? offline.subject : "math",
                problem == null ? "" : truncate(problem.trim(), 80));
        Double num = extractFinalNumber(text);
        s.numericAnswer = num == null ? Double.NaN : num.doubleValue();

        String finalAnswer = extractFinalAnswerText(text);
        List<String> lines = new ArrayList<String>();
        String[] raw = text.replace("\r\n", "\n").split("\n");
        for (int i = 0; i < raw.length; i++) {
            String line = raw[i].trim();
            if (line.isEmpty()) continue;
            if (line.toUpperCase().startsWith("FINAL")) continue;
            lines.add(line);
        }
        s.steps.addAll(lines);
        if (finalAnswer != null && !finalAnswer.isEmpty()) {
            s.answer = finalAnswer;
        } else if (!lines.isEmpty()) {
            s.answer = lines.get(lines.size() - 1);
        }
        s.status = Solution.Status.UNVERIFIED;
        s.note = bn ? "অনলাইন AI-এর উত্তর, স্থানীয়ভাবে যাচাই করা যায়নি"
                    : "Online AI answer; it could not be verified locally.";
        return s;
    }

    private static String extractFinalAnswerText(String text) {
        if (text == null) return null;
        Matcher m = Pattern.compile("(?im)^\\s*FINAL\\s*[:：]\\s*(.+)$").matcher(text);
        String last = null;
        while (m.find()) last = m.group(1).trim();
        return last;
    }

    private static boolean numbersAgree(double a, double b) {
        double diff = Math.abs(a - b);
        if (diff <= 1e-9) return true;
        double scale = Math.max(Math.abs(a), Math.abs(b));
        return scale > 0 && diff / scale <= 1e-6;
    }

    private static Solution copyOf(Solution s) {
        Solution c = new Solution(s.subject, s.title);
        c.answer = s.answer;
        c.steps.addAll(s.steps);
        c.status = s.status;
        c.note = s.note;
        c.numericAnswer = s.numericAnswer;
        return c;
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }

    private static String formatNumber(double v) {
        if (v == Math.floor(v) && Math.abs(v) < 1e15) {
            return Long.toString((long) v);
        }
        return Double.toString(v);
    }

    /** Bengali digits and unicode minus -> ASCII, for number parsing. */
    private static String normalizeDigits(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '০' && c <= '৯') sb.append((char) ('0' + (c - '০')));
            else if (c == '−' || c == '–') sb.append('-');
            else sb.append(c);
        }
        return sb.toString();
    }

    private static final Pattern NUMBER = Pattern.compile(
            "[-+]?(?:\\d{1,3}(?:,\\d{3})+|\\d+)(?:\\.\\d*)?(?:[eE][-+]?\\d+)?"
            + "|[-+]?\\.\\d+(?:[eE][-+]?\\d+)?");

    /** First number in the segment; handles fractions and a×10^b forms. */
    private static Double parseFirstNumber(String segment) {
        if (segment == null) return null;
        String s = segment.trim();
        // Scientific form like 1.6×10^-19 or 1.6 x 10^-19
        Matcher sci = Pattern.compile(
                "([-+]?(?:\\d+(?:\\.\\d*)?|\\.\\d+))\\s*[×xX]\\s*10\\s*\\^\\s*([-+]?\\d+)")
                .matcher(s);
        Matcher plain = NUMBER.matcher(s);
        boolean hasPlain = plain.find();
        if (sci.find() && (!hasPlain || sci.start() <= plain.start())) {
            try {
                double mantissa = Double.parseDouble(sci.group(1));
                int exp = Integer.parseInt(sci.group(2));
                return Double.valueOf(mantissa * Math.pow(10, exp));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        if (!hasPlain) return null;
        String first = plain.group().replace(",", "");
        try {
            double value = Double.parseDouble(first);
            // Fraction form a/b immediately after the first number.
            String rest = s.substring(plain.end()).trim();
            if (rest.startsWith("/")) {
                Matcher denom = NUMBER.matcher(rest.substring(1).trim());
                if (denom.lookingAt()) {
                    double d = Double.parseDouble(denom.group().replace(",", ""));
                    if (d != 0) return Double.valueOf(value / d);
                }
            }
            return Double.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
