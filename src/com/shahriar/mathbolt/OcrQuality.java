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

private static final java.util.Set<String> KNOWN_WORDS = new java.util.HashSet<>(Arrays.asList(
        "the","and","for","with","find","value","solve","calculate","determine","what","when","where",
        "velocity","acceleration","mass","force","energy","power","pressure","temperature","volume",
        "solution","equation","function","integral","derivative","limit","angle","triangle","circle",
        "radius","height","distance","time","speed","current","voltage","resistance","charge","field",
        "acid","base","mole","molar","concentration","reaction","electron","proton","neutron","atom",
        "square","minus","plus","equals","equal","zero","one","two","three","four","five","six","seven",
        "eight","nine","ten","root","sin","cos","tan","log","graph","area","ratio","percent","degree",
        "initial","final","maximum","minimum","given","hence","prove","show","that","this","from","into",
        "কত","এর","এবং","হলে","করো","নির্ণয়","মান","সমাধান","একটি","বস্তুর","ভর","বেগ","দূরত্ব","সময়",
        "ত্বরণ","বল","শক্তি","চাপ","তাপমাত্রা","আয়তন","দ্রবণের","সমীকরণের","গতিশক্তি","ওজন","গাড়ি","সেকেন্ডে",
        "যাবে","চললে","হয়","থেকে","জন্য","করে","দেওয়া","আছে","কী","কি","না","ও","বা","যদি","তবে"));
    private static final String BN_VOWEL_SIGNS = "ািীুূৃেৈোৌংঃঁ্য";
    private static final String BN_VOWELS = "অআইঈউঊঋএঐওঔ";

    static String stripTok(String tok) {
        return tok.replaceAll("^[\\(\\[\"'“]+|[\\)\\]\\.,;:\"'”।?!]+$", "");
    }
    /** 1 = real word/number/math, 0 = neutral, -1 = gibberish. v1.5.0:
     *  rotated-page OCR mush ("gas10181Ti1eo", "tain28112", "EERE",
     *  lone Bangla fragments) must classify as gibberish — v1.4.1 called
     *  that page "ভালো পড়া" because any Bangla token counted as real. */
    static int tokenClass(String tok0) {
        String t = stripTok(tok0);
        if (t.isEmpty()) return 0;
        if (t.matches(".*[{}|\\~`<>#@¢£¥§©®•·].*")) return -1;
        if (t.matches("[0-9]+(\\.[0-9]+)?%?")) return 1;                 // number
        if (t.matches(".*\\d.*") && t.matches(".*[=+\\-*/^].*")
                && t.matches("[A-Za-z0-9+\\-*/^=().,%°]+")) return 1;    // math expr
        if (t.matches("[=+\\-*/^()<>≤≥√∫πθ°%]")) return 0;               // lone symbol
        boolean hasBangla = false, hasLatin = false, hasDigit = false;
        for (char c : t.toCharArray()) {
            if (isBangla(c)) hasBangla = true;
            else if (Character.isLetter(c)) hasLatin = true;
            else if (Character.isDigit(c)) hasDigit = true;
        }
        if (hasBangla && (hasLatin || hasDigit)) return -1;              // fused mush
        if (hasBangla) {
            if (KNOWN_WORDS.contains(t)) return 1;
            if (t.length() <= 1) return -1;                              // ই, টি fragments
            boolean vowel = false;
            for (char c : t.toCharArray())
                if (BN_VOWEL_SIGNS.indexOf(c) >= 0 || BN_VOWELS.indexOf(c) >= 0) vowel = true;
            if (!vowel) return -1;                                       // সস, সত, ইক
            if (t.length() == 2 && !KNOWN_WORDS.contains(t)) return 0;   // বি, পু unsure
            return 1;
        }
        if (hasLatin) {
            String low = t.toLowerCase();
            if (KNOWN_WORDS.contains(low)) return 1;
            if (t.matches("(?i)(pH|Ksp|Ka|Kb|Kw|HCl|NaOH|H2SO4|CO2|NH3|CH4|H2O|O2|N2|"
                    + "kg|mg|cm|mm|km|ml|mol|atm|hz|kw|mw|pa|ev|si|ac|dc)")) return 1;
            if (hasDigit) {
                // chemical formula / unit+power / variable+digit only
                if (t.matches("([A-Z][a-z]?\\d*)+")) return 1;
                if (t.matches("(?i)(cm|mm|km|kg|ml|m|s|a|v|w|j|n|k)\\d+")) return 1;
                if (t.matches("[a-zA-Z]\\d")) return 1;
                if (t.matches("\\d+(\\.\\d+)?[eE][+\\-]?\\d+")) return 1;
                return -1;                                               // gas10181Ti1eo, tain28112, a24age1qf
            }
            if (!t.matches("[A-Za-z]+(/[A-Za-z]+)?")) return -1;
            // weird casing: EERE, ASSoy, Ti1eo-style mixed case
            boolean allUpper = t.equals(t.toUpperCase()), allLower = t.equals(low);
            boolean capitalized = t.length() > 1 && Character.isUpperCase(t.charAt(0))
                && t.substring(1).equals(t.substring(1).toLowerCase());
            if (!allLower && !capitalized) {
                if (allUpper && t.length() == 2 && !"He Li Be Ne Na Mg Al Si Cl Ar Ca Cr Mn Fe Co Ni Cu Zn Ga Ge As Se Br Kr Rb Sr Ag Cd Sn Sb Te Xe Cs Ba Pt Au Hg Pb Bi Po At Rn Fr Ra Th Pa Np Pu".contains(t)) return -1;
                if (!(allUpper && t.length() <= 3)) return -1;
            }
            if (t.length() == 1) return "xytuvabcnmpqrsz".contains(low) ? 1 : 0;
            if (!low.matches(".*[aeiou].*") && !low.matches("(pH|ksp|hcl|naoh)")) return -1;
            if (low.matches(".*[^aeiou]{5,}.*")) return -1;              // consonant mush
            if (low.matches(".*(.)\1\1.*")) return -1;                 // triple repeat
            if (allUpper && t.length() >= 4) return -1;                  // EERE
            return 1;
        }
        return hasDigit ? 0 : -1;
    }

    static boolean isGibberishToken(String t) { return tokenClass(t) < 0; }

/** Reading-quality score 0..100. Real-word ratio dominates: garbage
     *  from a sideways dense page scores low even though it is long. */
    public static int qualityScore(String s) {
        if (s == null) return 0;
        String t = s.trim();
        if (t.length() < 3) return 0;
        String[] toks = t.split("\\s+");
        int good = 0, bad = 0, counted = 0;
        for (String tok : toks) {
            if (stripTok(tok).isEmpty()) continue;
            counted++;
            int c = tokenClass(tok);
            if (c > 0) good++; else if (c < 0) bad++;
        }
        if (counted == 0) return 0;
        double goodRatio = (double) good / counted;
        double badRatio = (double) bad / counted;
        int score = (int) Math.round(goodRatio * 85 + (1 - badRatio) * 15);
        boolean hasMath = t.matches("(?s).*(=|\\+|-|\\*|/|\\^|\\?|%|sqrt|sin|cos|tan|log|ln|pH|mol).*")
            || t.contains("মান") || t.contains("নির্ণয়") || t.contains("কত")
            || t.contains("সমাধান") || t.toLowerCase().contains("find")
            || t.toLowerCase().contains("solve");
        if (!hasMath) score -= 10;
        if (counted <= 2 && !t.contains("=")) score -= 30;
        else if (counted <= 4 && !t.contains("=")) score -= 12;
        if (badRatio >= 0.35) score = Math.min(score, 30);
        else if (badRatio >= 0.22) score = Math.min(score, 44);
        return Math.max(0, Math.min(100, score));
    }

    /** Score of one OCR orientation result: quality + amount of real text.
     *  Used to pick upright rotation (0/90/180/270) for sideways pages. */
    public static int rotationScore(String text) {
        if (text == null || text.trim().isEmpty()) return 0;
        int q = qualityScore(text);
        int good = 0;
        for (String tok : text.trim().split("\\s+")) if (tokenClass(tok) > 0) good++;
        return q * 10 + Math.min(good, 200);
    }
    public static int bestRotationIndex(String[] textsByRotation) {
        int best = 0, bestScore = -1;
        for (int i = 0; i < textsByRotation.length; i++) {
            int sc = rotationScore(textsByRotation[i]);
            if (sc > bestScore) { bestScore = sc; best = i; }
        }
        return best;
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
        return qualityScore(s) >= 45 && gibberishRatio(s) < 0.35;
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
                if (gibberishRatio(bare) >= 0.34 && !(bare.contains("=") && qualityScore(bare) >= 45)) continue;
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
            if (isFragment(t) || qualityScore(t) < 45) {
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
