package com.shahriar.mathbolt;
import java.util.*;
import java.util.regex.*;

/** OCR quality pipeline (v1.3.0): merge OCR lines into real questions,
 *  drop fragments/gibberish, score reading quality, and refuse to solve
 *  garbage. Pure logic, JVM-testable. Dense Bangla pages through a
 *  Latin-script OCR model produce line fragments like "20 L", "Y49+",
 *  "4A A1iK* 9A" — those must never become question cards or answers. */
public class OcrQuality {

    private static final Pattern MARKER = Pattern.compile(
        "^\\s*(?:\\(?[0-9\\u09E6-\\u09EF]{1,2}[.)]|\\(\\s*[a-zA-Z\\u0995-\\u09B9]\\s*\\)"
        + "|[\\u0995\\u0996\\u0997\\u0998\\u099A\\u099B\\u099C\\u099D\\u099F\\u09A0\\u09A1\\u09A2\\u09A4\\u09A5\\u09A6\\u09A7\\u09AA\\u09AB\\u09AC\\u09AD\\u09AE\\u09AF\\u09B0\\u09B2\\u09B6\\u09B7\\u09B8\\u09B9][.)]|[a-z][.)])\\s+");
    private static final Pattern INLINE_MARKER = Pattern.compile(
        "\\s+(?=\\(\\s*[a-zA-Z]\\s*\\)\\s|\\(?[0-9]{1,2}[.)]\\s+[A-Za-z\\u0980-\\u09FF(])");

    static boolean isBangla(char c) { return c >= '\u0980' && c <= '\u09FF'; }

    /** Fraction of tokens that look like OCR gibberish (0..1). */
    public static double gibberishRatio(String s) {
        if (s == null || s.trim().isEmpty()) return 1.0;
        String[] toks = s.trim().split("\\s+");
        int bad = 0, counted = 0;
        for (String tok : toks) {
            String t = tok.replaceAll("^[\\(\\[\"']+|[\\)\\]\\.,;:\"']+$", "");
            if (t.isEmpty()) continue;
            counted++;
            if (isGibberishToken(t)) bad++;
        }
        return counted == 0 ? 1.0 : (double) bad / counted;
    }

    static boolean isGibberishToken(String t) {
        // a real math expression token (x^2-5x+6=0, 2x+3=7, 1.8e-5) is not gibberish
        if (t.matches(".*\\d.*") && t.matches(".*[=+\\-*/^].*")
                && !t.matches(".*[¢£¥§©®•·~`\\\\|<>*#@].*")) return false;
        // stray OCR symbols inside a token
        if (t.matches(".*[¢£¥§©®°•·~`\\\\|<>].*") && !t.matches(".*\\d.*")) return true;
        if (t.contains("*") || t.contains("#") || t.contains("@")) return true;
        boolean hasBangla = false, hasLatin = false, hasDigit = false;
        for (char c : t.toCharArray()) {
            if (isBangla(c)) hasBangla = true;
            else if (Character.isLetter(c)) hasLatin = true;
            else if (Character.isDigit(c)) hasDigit = true;
        }
        // all-caps 2-letter non-element token (QA, ZZ) is OCR mush
        if (t.matches("[A-Z]{2}") && !"He Li Be Ne Na Mg Al Si Cl Ar Ca Cr Mn Fe Co Ni Cu Zn Ga Ge As Se Br Kr Rb Sr Ag Cd Sn Sb Te Xe Cs Ba Pt Au Hg Pb Bi Po At Rn Fr Ra Th Pa Np Pu".contains(t)) return true;
        // Bangla+Latin fused in one token = OCR mush (real mixed text keeps words separate)
        if (hasBangla && hasLatin) return true;
        if (hasLatin && !t.matches("(?i)[a-z]+/[a-z]+")) {
            String letters = t.replaceAll("[^A-Za-z]", "");
            // consonant-only cluster with no vowel (A1iK has vowel; tf, QA, Y49 style)
            if (letters.length() >= 2 && !letters.matches("(?i).*[aeiouy].*")
                    && !letters.matches("(?i)(pH|Ksp|Ka|Kb|Kw|HCl|NaOH|H2SO4|CO2|NH3|CH4)")) {
                // allow known chemistry/element-ish short forms
                if (!(letters.length() <= 3 && letters.equals(letters.toUpperCase())
                        && hasDigit)) return true;
            }
            // digit fused inside letters like A1iK, Y49, a1tf — except chemical
            // formulas / units (H2SO4, CO2, cm3, m2, x2) and powers
            if (hasDigit && t.matches(".*[A-Za-z]\\d[A-Za-z].*")
                    && !t.matches("(?i)[A-Z][a-z]?\\d+([A-Z][a-z]?\\d*)*")
                    && !t.matches("(?i)(cm|mm|km|kg|ml|mol|atm|hz|kw|mw)\\d+")) return true;
            if (hasDigit && t.matches("[A-Za-z]\\d{2,}.*")) return true; // Y49+
        }
        // lone symbol-ish token
        if (!hasBangla && !hasLatin && !hasDigit) return true;
        return false;
    }

    /** Reading-quality score 0..100 for one question text. */
    public static int qualityScore(String s) {
        if (s == null) return 0;
        String t = s.trim();
        if (t.length() < 3) return 0;
        double gib = gibberishRatio(t);
        int score = 100;
        score -= (int) Math.round(gib * 90);
        String[] toks = t.split("\\s+");
        if (toks.length <= 2) score -= 35;
        else if (toks.length <= 4) score -= 15;
        if (t.length() < 10) score -= 20;
        boolean hasMath = t.matches("(?s).*(=|\\+|-|\\*|/|\\^|\\?|%|sqrt|sin|cos|tan|log|ln|pH|mol|M\\b).*")
            || t.contains("\u09AE\u09BE\u09A8") || t.contains("\u09A8\u09BF\u09B0\u09CD\u09A3\u09AF\u09BC")
            || t.contains("\u0995\u09A4") || t.contains("\u09B8\u09AE\u09BE\u09A7\u09BE\u09A8");
        if (!hasMath) score -= 15;
        // real words (Bangla word or English word >=3 letters with vowel)
        int realWords = 0;
        for (String tok : toks) {
            if (tok.length() >= 3 && (isBangla(tok.charAt(0))
                    || tok.matches("(?i)[a-z]{3,}.*") && tok.matches("(?i).*[aeiou].*"))) realWords++;
        }
        if (realWords == 0 && !t.contains("=")) score -= 25;
        return Math.max(0, Math.min(100, score));
    }

    public static String qualityLabel(int score) {
        if (score >= 70) return "\u09AD\u09BE\u09B2\u09CB \u09AA\u09A1\u09BC\u09BE";       // ভালো পড়া
        if (score >= 45) return "\u09AE\u09BE\u099D\u09BE\u09B0\u09BF \u09AA\u09A1\u09BC\u09BE"; // মাঝারি পড়া
        return "\u0996\u09BE\u09B0\u09BE\u09AA \u09AA\u09A1\u09BC\u09BE";                    // খারাপ পড়া
    }

    /** A fragment is not a question: too short / too gibberish / no content. */
    public static boolean isFragment(String s) {
        if (s == null) return true;
        String t = s.trim();
        if (t.length() < 6) {
            // short but complete equation like 2x=8 / x+2=5 is real
            return !t.matches(".*[0-9a-zA-Z\\u09E6-\\u09EF]\\s*[=+\\-*/^]\\s*[0-9a-zA-Z\\u09E6-\\u09EF].*");
        }
        if (gibberishRatio(t) >= 0.45) return true;
        if (qualityScore(t) < 35) return true;
        String[] toks = t.split("\\s+");
        if (toks.length <= 3 && !t.contains("=") && !t.contains("?")
                && !t.matches("(?i).*(pH|solve|find|calculate).*")
                && !t.contains("\u09AE\u09BE\u09A8") && !t.contains("\u0995\u09A4")) return true;
        return false;
    }

    /** May this OCR-read card be solved at all? Garbage never gets an answer. */
    public static boolean isSolvable(String s) {
        if (isFragment(s)) return false;
        return qualityScore(s) >= 45;
    }

    static boolean isHeader(String t) {
        String low = t.toLowerCase();
        return (low.startsWith("chapter") || low.startsWith("page") || low.startsWith("exercise")
            || low.startsWith("unit ") || t.startsWith("\u0985\u09A7\u09CD\u09AF\u09BE\u09AF\u09BC")
            || t.startsWith("\u09AA\u09C3\u09B7\u09CD\u09A0\u09BE")
            || t.startsWith("\u0985\u09A8\u09C1\u09B6\u09C0\u09B2\u09A8\u09C0")
            || t.startsWith("\u09B0\u09B8\u09BE\u09AF\u09BC\u09A8") && t.length() < 30)
            && !t.contains("=") && !t.contains("?");
    }

    /** Merge OCR lines (reading order) into real questions: a numbered /
     *  lettered marker starts a new question, every other line continues
     *  the previous one. Fragments and headers are dropped, never carded. */
    public static List<String> segmentLines(List<String> lines) {
        List<String> raw = new ArrayList<>();
        String cur = null;
        boolean sawMarker = false;
        for (String line0 : lines) {
            if (line0 == null) continue;
            // split inline markers "(a) ... (b) ..." / "1. ... 2. ..."
            String[] pieces = INLINE_MARKER.split(line0.trim());
            for (String piece : pieces) {
                String t = piece.trim().replaceAll("\\s+", " ");
                if (t.length() < 2) continue;
                // drop gibberish lines before merging (dense-page fragments
                // must not dilute into one fake "question")
                String bare = MARKER.matcher(t).replaceFirst("").trim();
                if (gibberishRatio(bare) >= 0.5) continue;
                if (gibberishRatio(bare) >= 0.34 && !bare.contains("=") && !bare.contains("?")) continue;
                if (bare.split("\\s+").length <= 3 && qualityScore(bare) < 35
                        && !bare.contains("=")) continue;
                Matcher m = MARKER.matcher(t);
                if (m.find() && m.start() == 0) {
                    sawMarker = true;
                    if (cur != null) raw.add(cur);
                    cur = t.substring(m.end()).trim();
                } else if (isHeader(t)) {
                    continue;
                } else if (cur == null) {
                    cur = t;
                } else {
                    cur = cur + " " + t; // continuation line
                }
            }
        }
        if (cur != null) raw.add(cur);
        // No markers at all: the whole text is (at most) one question if it
        // reads like one; a pile of fragments is not 30 questions.
        List<String> out = new ArrayList<>();
        for (String q : raw) {
            String t = q.trim();
            if (t.length() > 600) t = t.substring(0, 600);
            if (isFragment(t)) {
                // short continuation that still carries content joins previous
                if (!out.isEmpty() && t.length() >= 8 && gibberishRatio(t) < 0.45) {
                    int last = out.size() - 1;
                    out.set(last, out.get(last) + " " + t);
                }
                continue;
            }
            out.add(t);
            if (out.size() >= 30) break;
        }
        if (!sawMarker && out.size() > 1) {
            // unnumbered multi-line text merged above into one cur already;
            // keep as-is (defensive)
        }
        return out;
    }

    public static List<String> segmentText(String raw) {
        if (raw == null) return new ArrayList<>();
        return segmentLines(Arrays.asList(raw.split("\\n")));
    }

    /** Parse online-vision transcription: "1. ...\n2. ..." (or Q1: style). */
    public static List<String> parseVision(String text) {
        if (text == null) return new ArrayList<>();
        String t = text.replaceAll("(?mi)^\\s*Q\\s*([0-9]{1,2})\\s*[:.)]\\s*", "$1. ");
        return segmentText(t);
    }

    /** Overall reading quality of a set of extracted questions (0..100). */
    public static int overallQuality(List<String> qs) {
        if (qs == null || qs.isEmpty()) return 0;
        int sum = 0;
        for (String q : qs) sum += qualityScore(q);
        return sum / qs.size();
    }
}
