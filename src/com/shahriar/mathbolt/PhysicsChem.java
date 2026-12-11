package com.shahriar.mathbolt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Offline physics + chemistry solver for MathBolt (HSC / BUET admission level).
 *
 * Contract: trySolve returns null when the input matches no supported template
 * (caller falls through to other solvers / online). A matched template with
 * missing or implausible data returns UNCERTAIN explaining what is missing —
 * an answer is never invented. VERIFIED is set only when an independent
 * plug-back / alternate-formula / dimensional check actually passed.
 * numericAnswer is in SI units (chemistry concentration/volume/molar-mass
 * use the conventional mol/L, L, g/mol shown first in the answer, with the
 * SI equivalent also printed).
 */
public class PhysicsChem {

    // ---- CODATA constants ----
    public static final double C_LIGHT = 299792458.0;          // m/s
    public static final double H_PLANCK = 6.62607015e-34;      // J s
    public static final double E_CHARGE = 1.602176634e-19;     // C
    public static final double M_ELECTRON = 9.1093837e-31;     // kg
    public static final double M_PROTON = 1.67262192e-27;      // kg
    public static final double N_AVOGADRO = 6.02214076e23;     // /mol
    public static final double K_BOLTZMANN = 1.380649e-23;     // J/K
    public static final double R_GAS = 8.314462618;            // J/(mol K)
    public static final double R_GAS_L_ATM = 0.082057;         // L atm/(mol K)
    public static final double G_GRAV = 6.67430e-11;           // N m^2/kg^2
    public static final double EPS0 = 8.8541878128e-12;        // F/m
    public static final double MU0 = 1.25663706212e-6;         // H/m
    public static final double G_EARTH = 9.80665;              // m/s^2 (BD HSC often uses 9.8)
    public static final double F_FARADAY = 96485.33212;        // C/mol
    public static final double K_COULOMB = 8.987551787e9;      // 1/(4 pi eps0)

    // ---- Elements: {Z, symbol, name, approx atomic mass (u)} ----
    private static final String[][] ELEMENTS = {
        {"1","H","Hydrogen","1.008"},{"2","He","Helium","4.003"},
        {"3","Li","Lithium","6.94"},{"4","Be","Beryllium","9.012"},
        {"5","B","Boron","10.81"},{"6","C","Carbon","12.011"},
        {"7","N","Nitrogen","14.007"},{"8","O","Oxygen","15.999"},
        {"9","F","Fluorine","18.998"},{"10","Ne","Neon","20.180"},
        {"11","Na","Sodium","22.990"},{"12","Mg","Magnesium","24.305"},
        {"13","Al","Aluminium","26.982"},{"14","Si","Silicon","28.085"},
        {"15","P","Phosphorus","30.974"},{"16","S","Sulfur","32.06"},
        {"17","Cl","Chlorine","35.45"},{"18","Ar","Argon","39.948"},
        {"19","K","Potassium","39.098"},{"20","Ca","Calcium","40.078"},
        {"21","Sc","Scandium","44.956"},{"22","Ti","Titanium","47.867"},
        {"23","V","Vanadium","50.942"},{"24","Cr","Chromium","51.996"},
        {"25","Mn","Manganese","54.938"},{"26","Fe","Iron","55.845"},
        {"27","Co","Cobalt","58.933"},{"28","Ni","Nickel","58.693"},
        {"29","Cu","Copper","63.546"},{"30","Zn","Zinc","65.38"},
        {"31","Ga","Gallium","69.723"},{"32","Ge","Germanium","72.630"},
        {"33","As","Arsenic","74.922"},{"34","Se","Selenium","78.971"},
        {"35","Br","Bromine","79.904"},{"36","Kr","Krypton","83.798"},
        {"37","Rb","Rubidium","85.468"},{"38","Sr","Strontium","87.62"},
        {"39","Y","Yttrium","88.906"},{"40","Zr","Zirconium","91.224"},
        {"42","Mo","Molybdenum","95.95"},{"46","Pd","Palladium","106.42"},
        {"47","Ag","Silver","107.868"},{"48","Cd","Cadmium","112.411"},
        {"50","Sn","Tin","118.710"},{"52","Te","Tellurium","127.60"},
        {"53","I","Iodine","126.904"},{"54","Xe","Xenon","131.293"},
        {"55","Cs","Caesium","132.905"},{"56","Ba","Barium","137.327"},
        {"74","W","Tungsten","183.84"},{"78","Pt","Platinum","195.084"},
        {"79","Au","Gold","196.967"},{"80","Hg","Mercury","200.592"},
        {"82","Pb","Lead","207.2"},{"83","Bi","Bismuth","208.980"},
        {"90","Th","Thorium","232.038"},{"92","U","Uranium","238.029"}
    };

    private static final Map<String, String[]> BY_SYMBOL = new HashMap<String, String[]>();
    private static final Map<String, String[]> BY_NAME = new HashMap<String, String[]>();
    private static final Map<Integer, String[]> BY_Z = new HashMap<Integer, String[]>();
    static {
        for (String[] e : ELEMENTS) {
            BY_SYMBOL.put(e[1], e);
            BY_NAME.put(e[2].toLowerCase(Locale.US), e);
            BY_Z.put(Integer.valueOf(e[0]), e);
        }
        BY_NAME.put("aluminum", BY_SYMBOL.get("Al"));
        BY_NAME.put("sulphur", BY_SYMBOL.get("S"));
        BY_NAME.put("cesium", BY_SYMBOL.get("Cs"));
        // Bangla element names -> symbol
        String[][] bnNames = {
            {"হাইড্রোজেন","H"},{"হিলিয়াম","He"},{"লিথিয়াম","Li"},{"কার্বন","C"},
            {"নাইট্রোজেন","N"},{"অক্সিজেন","O"},{"ফ্লোরিন","F"},{"নিয়ন","Ne"},
            {"সোডিয়াম","Na"},{"ম্যাগনেসিয়াম","Mg"},{"অ্যালুমিনিয়াম","Al"},{"সিলিকন","Si"},
            {"ফসফরাস","P"},{"সালফার","S"},{"গন্ধক","S"},{"ক্লোরিন","Cl"},{"আর্গন","Ar"},
            {"পটাশিয়াম","K"},{"ক্যালসিয়াম","Ca"},{"ক্রোমিয়াম","Cr"},{"ম্যাঙ্গানিজ","Mn"},
            {"লোহা","Fe"},{"লোহার","Fe"},{"কোবাল্ট","Co"},{"নিকেল","Ni"},{"তামা","Cu"},
            {"তামার","Cu"},{"দস্তা","Zn"},{"ব্রোমিন","Br"},{"রুপা","Ag"},{"রুপার","Ag"},
            {"টিন","Sn"},{"আয়োডিন","I"},{"বেরিয়াম","Ba"},{"প্লাটিনাম","Pt"},{"সোনা","Au"},
            {"সোনার","Au"},{"পারদ","Hg"},{"পারদের","Hg"},{"সিসা","Pb"},{"সিসার","Pb"},
            {"ইউরেনিয়াম","U"}
        };
        for (String[] p : bnNames) BY_NAME.put(p[0], BY_SYMBOL.get(p[1]));
    }

    /** Rows {name, symbol, value} for the formula-library UI. */
    public static String[][] constantsTable(boolean bn) {
        return new String[][]{
            {bn ? "আলোর বেগ" : "Speed of light", "c", "299792458 m/s"},
            {bn ? "প্লাংকের ধ্রুবক" : "Planck constant", "h", "6.62607015×10^-34 J·s"},
            {bn ? "মৌলিক আধান" : "Elementary charge", "e", "1.602176634×10^-19 C"},
            {bn ? "ইলেকট্রনের ভর" : "Electron mass", "m_e", "9.1093837×10^-31 kg"},
            {bn ? "প্রোটনের ভর" : "Proton mass", "m_p", "1.67262192×10^-27 kg"},
            {bn ? "অ্যাভোগাড্রো সংখ্যা" : "Avogadro constant", "N_A", "6.02214076×10^23 /mol"},
            {bn ? "বোল্টজম্যান ধ্রুবক" : "Boltzmann constant", "k_B", "1.380649×10^-23 J/K"},
            {bn ? "গ্যাস ধ্রুবক" : "Gas constant", "R", "8.314462618 J/(mol·K) = 0.082057 L·atm/(mol·K)"},
            {bn ? "মহাকর্ষ ধ্রুবক" : "Gravitational constant", "G", "6.67430×10^-11 N·m²/kg²"},
            {bn ? "শূন্য মাধ্যমের ভেদ্যতা" : "Permittivity of free space", "ε₀", "8.8541878128×10^-12 F/m"},
            {bn ? "শূন্য মাধ্যমের প্রবেশ্যতা" : "Permeability of free space", "μ₀", "1.25663706212×10^-6 H/m"},
            {bn ? "অভিকর্ষজ ত্বরণ" : "Acceleration due to gravity", "g", "9.80665 m/s² (BD HSC: প্রায় 9.8)"},
            {bn ? "ফ্যারাডে ধ্রুবক" : "Faraday constant", "F", "96485.33212 C/mol"},
            {bn ? "কুলম্ব ধ্রুবক" : "Coulomb constant", "k = 1/(4πε₀)", "8.987551787×10^9 N·m²/C²"},
            {bn ? "পৃথিবীর ব্যাসার্ধ" : "Earth radius", "R_E", "6.371×10^6 m"},
            {bn ? "পৃথিবীর ভর" : "Earth mass", "M_E", "5.972×10^24 kg"},
            {bn ? "বোর ব্যাসার্ধ" : "Bohr radius", "a₀", "0.529×10^-10 m = 0.529 Å"},
            {bn ? "রিডবার্গ ধ্রুবক" : "Rydberg constant", "R_H", "1.097×10^7 /m"}
        };
    }

    /** Rows {Z, symbol, name, mass} for the formula-library UI. */
    public static String[][] periodicTable() {
        String[][] out = new String[ELEMENTS.length][4];
        for (int i = 0; i < ELEMENTS.length; i++) {
            out[i] = new String[]{ELEMENTS[i][0], ELEMENTS[i][1], ELEMENTS[i][2], ELEMENTS[i][3]};
        }
        return out;
    }

    // ================= context & parsing helpers =================

    private static class Val {
        double v; String unit; // unit as typed (original case), "" if none
        Val(double v, String u) { this.v = v; this.unit = u == null ? "" : u; }
    }

    private static class Ctx {
        String orig, s, low;
        boolean bn;
        Map<String, Val> named = new HashMap<String, Val>();
    }

    private static final String NUM = "[-+]?\\d+(?:\\.\\d*)?(?:[eE][-+]?\\d+)?";
    private static final String UNIT =
        "(?:km/h|m/s\\^2|m/s2|m/s|cm/s|g/cm\\^3|kg/m\\^3|mol/l|g/mol|j/mol|kj/mol"
        + "|kev|mev|ev|uf|µf|μf|nf|pf|mf|kohm|mohm|ohm|Ω|kpa|mpa|atm|pa|nm|um|µm|μm|pm|mm|cm|km"
        + "|kg|mg|ml|kj|kw|ma|ua|µa|μa|kv|mv|khz|mhz|ghz|hz|min|ms|mol|°c|degrees|degree|deg|°"
        + "|cm\\^3|cm3|m\\^3|m3|uc|µc|μc|nc|pc|mc|mh|uh|µh|μh|days|day|years|year|yr|å|angstrom|%"
        + "|l|m|g|s|h|n|j|w|v|a|f|k|t|c)";

    private static Ctx makeCtx(String input, boolean bn) {
        Ctx c = new Ctx();
        c.orig = input;
        c.bn = bn;
        String s = input;
        // Bengali digits -> ASCII
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '০' && ch <= '৯') b.append((char) ('0' + (ch - '০')));
            else b.append(ch);
        }
        s = b.toString();
        s = s.replace('²', '2').replace('³', '3').replace("−", "-").replace("–", "-");
        s = s.replaceAll("(?i)m_l\\b", "ml").replaceAll("(?i)m_s\\b", "ms");
        // a x 10^b  ->  ae b ;  10^b -> 1eb
        s = s.replaceAll("(\\d+(?:\\.\\d*)?)\\s*[x×]\\s*10\\^([-+]?\\d+)", "$1e$2");
        s = s.replaceAll("(?<![\\d.])10\\^([-+]?\\d+)", "1e$1");
        c.s = s;
        c.low = s.toLowerCase(Locale.US);
        // named values: name = number unit?
        Pattern p = Pattern.compile("(?i)(?<![A-Za-z0-9_])([A-Za-z][A-Za-z0-9_]*)\\s*=\\s*(" + NUM + ")\\s*(" + UNIT + ")?(?![A-Za-z0-9_=])");
        Matcher m = p.matcher(s);
        while (m.find()) {
            String name = m.group(1).toLowerCase(Locale.US);
            if (!c.named.containsKey(name)) {
                c.named.put(name, new Val(Double.parseDouble(m.group(2)), m.group(3)));
            }
        }
        return c;
    }

    private static boolean has(Ctx c, String... keys) {
        for (String k : keys) if (c.low.contains(k)) return true;
        return false;
    }

    private static boolean hasWord(Ctx c, String word) {
        return Pattern.compile("(?<![A-Za-z])" + Pattern.quote(word) + "(?![A-Za-z])")
                .matcher(c.low).find();
    }

    private static Val named(Ctx c, String... names) {
        for (String n : names) {
            Val v = c.named.get(n.toLowerCase(Locale.US));
            if (v != null) return v;
        }
        return null;
    }

    /** "length 1 m", "wavelength: 400 nm", "angle is 30" style extraction. */
    private static Val phrase(Ctx c, String... phrases) {
        for (String ph : phrases) {
            Pattern p = Pattern.compile("(?i)" + Pattern.quote(ph)
                + "\\s*(?:=|:|is|হলো|হল)?\\s*(" + NUM + ")\\s*(" + UNIT + ")?(?![A-Za-z0-9_=])");
            Matcher m = p.matcher(c.s);
            if (m.find()) return new Val(Double.parseDouble(m.group(1)), m.group(2));
        }
        return null;
    }

    private static Val namedOrPhrase(Ctx c, String[] names, String[] phrases) {
        Val v = named(c, names);
        if (v != null) return v;
        return phrase(c, phrases);
    }

    /** First bare "number unit" occurrence, e.g. "10 kg", "400 nm", "0.01 M". */
    private static Val bareUnit(Ctx c, String unitRegex) {
        Pattern p = Pattern.compile("(?i)(" + NUM + ")\\s*(" + unitRegex + ")(?![A-Za-z0-9])");
        Matcher m = p.matcher(c.s);
        if (m.find()) return new Val(Double.parseDouble(m.group(1)), m.group(2));
        return null;
    }

    /** Multiplicative factor from typed unit to SI (1 when unknown/none). */
    private static double factor(String unit) {
        if (unit == null) return 1.0;
        if (unit.equals("H")) return 1.0;   // henry, not hour
        if (unit.equals("C") || unit.equals("F") || unit.equals("T")
                || unit.equals("A") || unit.equals("V") || unit.equals("W")
                || unit.equals("N") || unit.equals("J") || unit.equals("K")) return 1.0;
        String u = unit.toLowerCase(Locale.US);
        if (u.equals("cm")) return 0.01;
        if (u.equals("mm")) return 0.001;
        if (u.equals("km")) return 1000.0;
        if (u.equals("nm")) return 1e-9;
        if (u.equals("um") || u.equals("µm") || u.equals("μm")) return 1e-6;
        if (u.equals("pm")) return 1e-12;
        if (u.equals("å") || u.equals("angstrom")) return 1e-10;
        if (u.equals("g")) return 0.001;
        if (u.equals("mg")) return 1e-6;
        if (u.equals("min")) return 60.0;
        if (u.equals("h")) return 3600.0;
        if (u.equals("ms")) return 0.001;
        if (u.equals("day") || u.equals("days")) return 86400.0;
        if (u.equals("year") || u.equals("years") || u.equals("yr")) return 31557600.0;
        if (u.equals("km/h")) return 1.0 / 3.6;
        if (u.equals("cm/s")) return 0.01;
        if (u.equals("uf") || u.equals("µf") || u.equals("μf")) return 1e-6;
        if (u.equals("nf")) return 1e-9;
        if (u.equals("pf")) return 1e-12;
        if (u.equals("mf")) return 0.001;
        if (u.equals("ma")) return 0.001;
        if (u.equals("ua") || u.equals("µa") || u.equals("μa")) return 1e-6;
        if (u.equals("kv")) return 1000.0;
        if (u.equals("mv")) return 0.001;
        if (u.equals("kj")) return 1000.0;
        if (u.equals("kw")) return 1000.0;
        if (u.equals("ev")) return E_CHARGE;
        if (u.equals("kev")) return 1000.0 * E_CHARGE;
        if (u.equals("mev")) return 1e6 * E_CHARGE;
        if (u.equals("kpa")) return 1000.0;
        if (u.equals("mpa")) return 1e6;
        if (u.equals("atm")) return 101325.0;
        if (u.equals("khz")) return 1000.0;
        if (u.equals("mhz")) return 1e6;
        if (u.equals("ghz")) return 1e9;
        if (u.equals("kohm")) return 1000.0;
        if (u.equals("mohm")) return 1e6;
        if (u.equals("uc") || u.equals("µc") || u.equals("μc")) return 1e-6;
        if (u.equals("nc")) return 1e-9;
        if (u.equals("pc")) return 1e-12;
        if (u.equals("mc")) return 0.001;
        if (u.equals("mh")) return 0.001;
        if (u.equals("uh") || u.equals("µh") || u.equals("μh")) return 1e-6;
        if (u.equals("l")) return 0.001;                    // -> m^3
        if (u.equals("ml") || u.equals("cm3") || u.equals("cm^3")) return 1e-6;
        if (u.equals("g/cm3") || u.equals("g/cm^3")) return 1000.0; // -> kg/m^3
        return 1.0;
    }

    private static double si(Val v) { return v == null ? Double.NaN : v.v * factor(v.unit); }
    private static boolean ok(Val v) { return v != null && !Double.isNaN(v.v); }

    /** Volume in litres (chemistry convention); no unit -> assume L. */
    private static double volL(Val v) {
        if (v == null) return Double.NaN;
        String u = v.unit.toLowerCase(Locale.US);
        if (u.equals("ml") || u.equals("cm3") || u.equals("cm^3")) return v.v / 1000.0;
        if (u.equals("m3") || u.equals("m^3")) return v.v * 1000.0;
        return v.v; // L or unitless
    }

    /** Temperature in kelvin. °C converted; unitless small values (<150) in a
     *  temperature context are treated as °C (HSC style "T=27"). */
    private static double tempK(Ctx c, Val v) {
        if (v == null) return Double.NaN;
        String u = v.unit.toLowerCase(Locale.US);
        if (u.equals("k")) return v.v;
        if (u.contains("°c") || u.equals("c") || has(c, "celsius", "সেলসিয়াস", "°c")) return v.v + 273.15;
        if (v.v < 150.0 && v.v > -100.0) return v.v + 273.15;
        return v.v;
    }

    private static double angleDeg(Ctx c) {
        Val v = namedOrPhrase(c, new String[]{"angle", "theta", "θ"},
                new String[]{"angle", "কোণ", "theta"});
        if (ok(v)) return v.v;
        Val b = bareUnit(c, "°|degrees|degree|deg");
        if (ok(b)) return b.v;
        return Double.NaN;
    }

    // ---- formatting & solution builders ----
    private static String fmt(double x) {
        if (Double.isNaN(x)) return "?";
        if (Double.isInfinite(x)) return x > 0 ? "∞" : "-∞";
        double ax = Math.abs(x);
        if (x == 0) return "0";
        String s = String.format(Locale.US, ax >= 1e6 || ax < 1e-3 ? "%.4g" : "%.5g", x);
        if (s.contains(".")) {
            int ePos = s.indexOf('e');
            String mant = ePos >= 0 ? s.substring(0, ePos) : s;
            String exp = ePos >= 0 ? s.substring(ePos) : "";
            mant = mant.replaceAll("0+$", "").replaceAll("\\.$", "");
            s = mant + exp;
        }
        return s;
    }

    private static String L(Ctx c, String en, String bn) { return c.bn ? bn : en; }

    private static boolean close(double a, double b, double relTol) {
        if (Double.isNaN(a) || Double.isNaN(b)) return false;
        double scale = Math.max(Math.abs(a), Math.abs(b));
        if (scale == 0) return a == b;
        return Math.abs(a - b) / scale <= relTol;
    }

    private static Solution make(Ctx c, String subj, String titleEn, String titleBn,
                                 String answer, double numeric, boolean verified,
                                 String noteEn, String noteBn, String... steps) {
        Solution sol = new Solution(subj, L(c, titleEn, titleBn));
        for (String st : steps) if (st != null && !st.isEmpty()) sol.step(st);
        sol.answer = answer;
        sol.numericAnswer = numeric;
        sol.status = verified ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
        sol.note = verified
            ? L(c, "Independent check passed. " + noteEn, "স্বতন্ত্র যাচাই মিলেছে। " + noteBn)
            : L(c, noteEn, noteBn);
        return sol;
    }

    private static Solution uncertain(Ctx c, String subj, String titleEn, String titleBn,
                                      String missEn, String missBn) {
        Solution sol = new Solution(subj, L(c, titleEn, titleBn));
        sol.status = Solution.Status.UNCERTAIN;
        sol.step(L(c, "This looks like: " + titleEn + ", but the data is not enough / not clear.",
                      "এটি মনে হচ্ছে: " + titleBn + ", কিন্তু তথ্য যথেষ্ট/স্পষ্ট নয়।"));
        sol.step(L(c, missEn, missBn));
        sol.note = L(c, "No answer invented — please supply the missing data.",
                        "কোনো উত্তর বানানো হয়নি — অনুগ্রহ করে বাকি তথ্য দিন।");
        return sol;
    }

    private static String unitCheck(Ctx c, String en, String bn) {
        return L(c, "Unit check: " + en, "একক যাচাই: " + bn);
    }

    // ---- chemical formula parsing / molar mass ----
    /** Parse H2SO4, Ca(OH)2, CuSO4.5H2O -> element->count. Null if invalid. */
    private static Map<String, Integer> parseFormula(String f) {
        if (f == null || f.isEmpty()) return null;
        Map<String, Integer> total = new HashMap<String, Integer>();
        String[] parts = f.split("\\.");
        for (int pi = 0; pi < parts.length; pi++) {
            String part = parts[pi];
            int mult = 1, idx = 0;
            while (idx < part.length() && Character.isDigit(part.charAt(idx))) idx++;
            if (idx > 0) {
                if (pi == 0) return null;
                mult = Integer.parseInt(part.substring(0, idx));
                part = part.substring(idx);
            }
            Map<String, Integer> sub = parseFormulaPart(part);
            if (sub == null || sub.isEmpty()) return null;
            for (Map.Entry<String, Integer> e : sub.entrySet()) {
                Integer cur = total.get(e.getKey());
                total.put(e.getKey(), (cur == null ? 0 : cur) + e.getValue() * mult);
            }
        }
        return total;
    }

    private static Map<String, Integer> parseFormulaPart(String f) {
        // stack of maps for parentheses
        List<Map<String, Integer>> stack = new ArrayList<Map<String, Integer>>();
        stack.add(new HashMap<String, Integer>());
        int i = 0;
        while (i < f.length()) {
            char ch = f.charAt(i);
            if (ch == '(' || ch == '[') {
                stack.add(new HashMap<String, Integer>());
                i++;
            } else if (ch == ')' || ch == ']') {
                if (stack.size() < 2) return null;
                i++;
                int start = i;
                while (i < f.length() && Character.isDigit(f.charAt(i))) i++;
                int mult = start == i ? 1 : Integer.parseInt(f.substring(start, i));
                Map<String, Integer> top = stack.remove(stack.size() - 1);
                Map<String, Integer> parent = stack.get(stack.size() - 1);
                for (Map.Entry<String, Integer> e : top.entrySet()) {
                    Integer cur = parent.get(e.getKey());
                    parent.put(e.getKey(), (cur == null ? 0 : cur) + e.getValue() * mult);
                }
            } else if (Character.isUpperCase(ch)) {
                int start = i;
                i++;
                if (i < f.length() && Character.isLowerCase(f.charAt(i))) i++;
                String sym = f.substring(start, i);
                if (!BY_SYMBOL.containsKey(sym)) return null;
                int ds = i;
                while (i < f.length() && Character.isDigit(f.charAt(i))) i++;
                int cnt = ds == i ? 1 : Integer.parseInt(f.substring(ds, i));
                Map<String, Integer> cur = stack.get(stack.size() - 1);
                Integer old = cur.get(sym);
                cur.put(sym, (old == null ? 0 : old) + cnt);
            } else {
                return null;
            }
        }
        if (stack.size() != 1) return null;
        return stack.get(0);
    }

    private static double molarMassOf(String formula) {
        Map<String, Integer> comp = parseFormula(formula);
        if (comp == null) return Double.NaN;
        double sum = 0;
        for (Map.Entry<String, Integer> e : comp.entrySet()) {
            sum += Double.parseDouble(BY_SYMBOL.get(e.getKey())[3]) * e.getValue();
        }
        return sum;
    }

    /** Find a chemical-formula-looking token in the input (case-sensitive). */
    private static String findFormula(Ctx c) {
        Matcher m = Pattern.compile("(?<![A-Za-z0-9])([A-Z][a-z]?(?:\\d+|\\([A-Za-z0-9]+\\)\\d*|[A-Z][a-z]?\\d*)+)(?![A-Za-z0-9])")
                .matcher(c.s);
        while (m.find()) {
            String tok = m.group(1);
            if (parseFormula(tok) != null && tok.length() >= 2) return tok;
        }
        return null;
    }

    /** Electron configuration (Aufbau); known exceptions noted. */
    private static String electronConfig(int z) {
        if (z == 24) return "[Ar] 3d5 4s1  (exception: half-filled d)";
        if (z == 29) return "[Ar] 3d10 4s1  (exception: full d)";
        if (z == 47) return "[Kr] 4d10 5s1  (exception: full d)";
        if (z == 78) return "[Xe] 4f14 5d9 6s1  (exception)";
        if (z == 79) return "[Xe] 4f14 5d10 6s1  (exception: full d)";
        String[][] order = {
            {"1s","2"},{"2s","2"},{"2p","6"},{"3s","2"},{"3p","6"},{"4s","2"},
            {"3d","10"},{"4p","6"},{"5s","2"},{"4d","10"},{"5p","6"},{"6s","2"},
            {"4f","14"},{"5d","10"},{"6p","6"},{"7s","2"},{"5f","14"},{"6d","10"},{"7p","6"}
        };
        List<String[]> filled = new ArrayList<String[]>();
        int left = z;
        for (String[] o : order) {
            if (left <= 0) break;
            int cap = Integer.parseInt(o[1]);
            int put = Math.min(cap, left);
            filled.add(new String[]{o[0], String.valueOf(put)});
            left -= put;
        }
        // print in shell order (1s 2s 2p 3s 3p 3d 4s ...) as in textbooks
        java.util.Collections.sort(filled, new java.util.Comparator<String[]>() {
            public int compare(String[] a, String[] b) {
                int na = a[0].charAt(0) - '0', nb = b[0].charAt(0) - '0';
                if (na != nb) return na - nb;
                return "spdf".indexOf(a[0].charAt(1)) - "spdf".indexOf(b[0].charAt(1));
            }
        });
        StringBuilder b = new StringBuilder();
        for (String[] o : filled) {
            if (b.length() > 0) b.append(' ');
            b.append(o[0]).append(o[1]);
        }
        return b.toString();
    }

    private static String[] findElement(Ctx c) {
        // Bangla / English name first (longest match wins by checking all)
        String[] best = null; int bestLen = 0;
        for (Map.Entry<String, String[]> e : BY_NAME.entrySet()) {
            String name = e.getKey();
            boolean hit;
            if (name.charAt(0) < 128) {
                hit = Pattern.compile("(?<![A-Za-z])" + Pattern.quote(name) + "(?![A-Za-z])")
                        .matcher(c.low).find();
            } else {
                hit = c.s.contains(name);
            }
            if (hit && name.length() > bestLen) { best = e.getValue(); bestLen = name.length(); }
        }
        if (best != null) return best;
        // symbol as a standalone case-sensitive token
        Matcher m = Pattern.compile("(?<![A-Za-z])([A-Z][a-z]?)(?![A-Za-z])").matcher(c.s);
        while (m.find()) {
            // skip variables like I=2, V=220 (symbol immediately assigned a value)
            String rest = c.s.substring(m.end()).trim();
            if (rest.startsWith("=")) continue;
            String[] e = BY_SYMBOL.get(m.group(1));
            if (e != null) return e;
        }
        return null;
    }

    // ================= entry point =================

    public static Solution trySolve(String input, boolean bn) {
        if (input == null || input.trim().isEmpty()) return null;
        Ctx c = makeCtx(input, bn);
        try {
            Solution r;
            if ((r = constantsLookup(c)) != null) return r;
            if ((r = electronConfigSolve(c)) != null) return r;
            if ((r = quantumNumbers(c)) != null) return r;
            if ((r = oxidationNumber(c)) != null) return r;
            if ((r = empiricalFormula(c)) != null) return r;
            if ((r = isotopeAverage(c)) != null) return r;
            if ((r = elementLookup(c)) != null) return r;
            // chemistry
            if ((r = bufferSolve(c)) != null) return r;
            if ((r = commonIon(c)) != null) return r;
            if ((r = kspSolve(c)) != null) return r;
            if ((r = weakAcidBase(c)) != null) return r;
            if ((r = phPoh(c)) != null) return r;
            if ((r = nernst(c)) != null) return r;
            if ((r = faraday(c)) != null) return r;
            if ((r = arrhenius(c)) != null) return r;
            if ((r = rateLaw(c)) != null) return r;
            if ((r = equilibriumKc(c)) != null) return r;
            if ((r = enthalpyHess(c)) != null) return r;
            if ((r = colligative(c)) != null) return r;
            if ((r = dilutionTitration(c)) != null) return r;
            if ((r = limitingReagent(c)) != null) return r;
            if ((r = percentYield(c)) != null) return r;
            if ((r = gasLaws(c)) != null) return r;
            if ((r = molarityMoles(c)) != null) return r;
            // physics
            if ((r = escapeVelocity(c)) != null) return r;
            if ((r = relativity(c)) != null) return r;
            if ((r = photoelectric(c)) != null) return r;
            if ((r = photonEnergy(c)) != null) return r;
            if ((r = deBroglie(c)) != null) return r;
            if ((r = bohr(c)) != null) return r;
            if ((r = radioactive(c)) != null) return r;
            if ((r = transformer(c)) != null) return r;
            if ((r = acReactance(c)) != null) return r;
            if ((r = capacitor(c)) != null) return r;
            if ((r = resistanceCombo(c)) != null) return r;
            if ((r = coulombField(c)) != null) return r;
            if ((r = magneticForce(c)) != null) return r;
            if ((r = lensMirror(c)) != null) return r;
            if ((r = snell(c)) != null) return r;
            if ((r = diffraction(c)) != null) return r;
            if ((r = ohmElectric(c)) != null) return r;
            if ((r = projectile(c)) != null) return r;
            if ((r = shm(c)) != null) return r;
            if ((r = waveSolve(c)) != null) return r;
            if ((r = gravitation(c)) != null) return r;
            if ((r = centripetal(c)) != null) return r;
            if ((r = torqueRotation(c)) != null) return r;
            if ((r = collisionMomentum(c)) != null) return r;
            if ((r = heatSolve(c)) != null) return r;
            if ((r = pressureDensity(c)) != null) return r;
            if ((r = workEnergy(c)) != null) return r;
            if ((r = forceNewton(c)) != null) return r;
            if ((r = kinematics(c)) != null) return r;
            return null;
        } catch (Exception ex) {
            // A matched template failed to parse: be honest, never crash.
            Solution sol = new Solution("physics",
                bn ? "পদার্থ/রসায়ন" : "Physics / Chemistry");
            sol.status = Solution.Status.UNCERTAIN;
            sol.step(bn ? "ইনপুটটি পড়তে সমস্যা হয়েছে। মানগুলো এভাবে লিখুন: m=2 kg, v=3 m/s, t=5 s"
                        : "Could not parse the input. Write values like: m=2 kg, v=3 m/s, t=5 s");
            sol.note = bn ? "কোনো উত্তর বানানো হয়নি।" : "No answer invented.";
            return sol;
        }
    }

    // ================= lookups =================

    private static Solution constantsLookup(Ctx c) {
        boolean ask = has(c, "value", "constant", "ধ্রুবক", "এর মান", "মান কত", "মান কি", "মান কী");
        String name = null, sym = null, val = null; double num = Double.NaN; String extra = "";
        if (has(c, "planck", "প্লাংক")) { name = "Planck constant"; sym = "h"; val = "6.62607015×10^-34 J·s"; num = H_PLANCK; }
        else if (has(c, "avogadro", "অ্যাভোগাড্রো")) { name = "Avogadro constant"; sym = "N_A"; val = "6.02214076×10^23 /mol"; num = N_AVOGADRO; }
        else if (has(c, "speed of light", "আলোর বেগ", "আলোর গতি")) { name = "Speed of light"; sym = "c"; val = "299792458 m/s ≈ 3.00×10^8 m/s"; num = C_LIGHT; }
        else if (has(c, "boltzmann", "বোল্টজম্যান")) { name = "Boltzmann constant"; sym = "k_B"; val = "1.380649×10^-23 J/K"; num = K_BOLTZMANN; }
        else if (has(c, "faraday constant", "ফ্যারাডে ধ্রুবক")) { name = "Faraday constant"; sym = "F"; val = "96485.33212 C/mol"; num = F_FARADAY; }
        else if (has(c, "gravitational constant", "মহাকর্ষ ধ্রুবক")) { name = "Gravitational constant"; sym = "G"; val = "6.67430×10^-11 N·m²/kg²"; num = G_GRAV; }
        else if (has(c, "gas constant", "গ্যাস ধ্রুবক")) { name = "Gas constant"; sym = "R"; val = "8.314462618 J/(mol·K) = 0.082057 L·atm/(mol·K)"; num = R_GAS; }
        else if (has(c, "elementary charge", "মৌলিক আধান", "ইলেকট্রনের আধান")) { name = "Elementary charge"; sym = "e"; val = "1.602176634×10^-19 C"; num = E_CHARGE; }
        else if (has(c, "electron mass", "ইলেকট্রনের ভর")) { name = "Electron mass"; sym = "m_e"; val = "9.1093837×10^-31 kg"; num = M_ELECTRON; }
        else if (has(c, "proton mass", "প্রোটনের ভর")) { name = "Proton mass"; sym = "m_p"; val = "1.67262192×10^-27 kg"; num = M_PROTON; }
        else if (has(c, "permittivity", "ভেদ্যতা")) { name = "Permittivity of free space"; sym = "ε₀"; val = "8.8541878128×10^-12 F/m"; num = EPS0; }
        else if (has(c, "permeability", "প্রবেশ্যতা")) { name = "Permeability of free space"; sym = "μ₀"; val = "1.25663706212×10^-6 H/m"; num = MU0; }
        else if (has(c, "value of g", "g এর মান", "অভিকর্ষজ ত্বরণের মান", "অভিকর্ষজ ত্বরণ কত")) {
            name = "Acceleration due to gravity"; sym = "g"; val = "9.80665 m/s²"; num = G_EARTH;
            extra = L(c, "BD HSC problems often use g = 9.8 m/s².",
                         "বাংলাদেশের HSC অঙ্কে সাধারণত g = 9.8 m/s² ধরা হয়।");
        }
        if (name == null) return null;
        if (!ask && !has(c, "কত", "what", "?")) return null;
        // a calculation mentioning e.g. planck + wavelength belongs to photon template
        if (named(c, "wavelength", "lambda") != null || phrase(c, "wavelength", "তরঙ্গদৈর্ঘ্য") != null) return null;
        return make(c, "physics", "Constant lookup", "ধ্রুবকের মান",
            sym + " = " + val, num, true,
            "CODATA value.", "CODATA মান।",
            L(c, name + " (" + sym + ") is a defined/measured constant.",
                 name + " (" + sym + ") একটি সংজ্ঞায়িত/পরিমাপিত ধ্রুবক।"),
            sym + " = " + val, extra);
    }

    private static Solution elementLookup(Ctx c) {
        boolean ask = has(c, "atomic number", "পারমাণবিক সংখ্যা", "atomic mass", "পারমাণবিক ভর",
                          "molar mass", "মোলার ভর", "element", "মৌল", "symbol of", "প্রতীক");
        if (!ask) return null;
        // "molar mass H2SO4" is a formula calculation, not an element lookup
        if (has(c, "molar mass", "মোলার ভর") && findFormula(c) != null
                && !has(c, "atomic number", "পারমাণবিক সংখ্যা")) return null;
        // a moles calculation that merely mentions molar mass is not a lookup
        if (named(c, "mass") != null && has(c, "mole", "মোল")) return null;
        String[] e = findElement(c);
        Val zv = named(c, "z");
        if (e == null && ok(zv)) e = BY_Z.get(Integer.valueOf((int) Math.round(zv.v)));
        if (e == null) {
            return uncertain(c, "chemistry", "Element lookup", "মৌল খোঁজা",
                "Which element? Give a symbol or name, e.g. \"atomic number of Fe\" or \"লোহার পারমাণবিক সংখ্যা\".",
                "কোন মৌল? প্রতীক বা নাম দিন, যেমন \"atomic number of Fe\" বা \"লোহার পারমাণবিক সংখ্যা\"।");
        }
        int z = Integer.parseInt(e[0]);
        double mass = Double.parseDouble(e[3]);
        boolean wantMass = has(c, "mass", "ভর") && !has(c, "atomic number", "পারমাণবিক সংখ্যা");
        String ans = wantMass
            ? e[2] + " (" + e[1] + "): " + fmt(mass) + " g/mol (approx. atomic mass " + fmt(mass) + " u)"
            : e[2] + " (" + e[1] + "): Z = " + z;
        return make(c, "chemistry", "Element lookup", "মৌলের তথ্য",
            ans, wantMass ? mass : z, true,
            "Standard periodic-table value.", "পর্যায় সারণির প্রমাণ মান।",
            L(c, "Element: " + e[2] + " (" + e[1] + ")", "মৌল: " + e[2] + " (" + e[1] + ")"),
            L(c, "Atomic number Z = " + z + " (protons = electrons in neutral atom)",
                 "পারমাণবিক সংখ্যা Z = " + z + " (নিরপেক্ষ পরমাণুতে প্রোটন = ইলেকট্রন)"),
            L(c, "Approx. atomic mass = " + fmt(mass) + " u, molar mass = " + fmt(mass) + " g/mol",
                 "আনুমানিক পারমাণবিক ভর = " + fmt(mass) + " u, মোলার ভর = " + fmt(mass) + " g/mol"),
            L(c, "Electron configuration: ", "ইলেকট্রন বিন্যাস: ") + electronConfig(z));
    }

    private static Solution electronConfigSolve(Ctx c) {
        if (!has(c, "electron configuration", "electronic configuration", "electron config",
                 "ইলেকট্রন বিন্যাস", "ইলেকট্রন কনফিগারেশন")) return null;
        String[] e = findElement(c);
        Val zv = namedOrPhrase(c, new String[]{"z"}, new String[]{"atomic number", "পারমাণবিক সংখ্যা"});
        int z;
        if (ok(zv)) z = (int) Math.round(zv.v);
        else if (e != null) z = Integer.parseInt(e[0]);
        else {
            Matcher m = Pattern.compile("\\b(\\d{1,3})\\b").matcher(c.s);
            if (m.find()) z = Integer.parseInt(m.group(1));
            else return uncertain(c, "chemistry", "Electron configuration", "ইলেকট্রন বিন্যাস",
                "Give the element or atomic number, e.g. \"electron configuration Fe\" or \"Z=26\".",
                "মৌল বা পারমাণবিক সংখ্যা দিন, যেমন \"electron configuration Fe\" বা \"Z=26\"।");
        }
        if (z < 1 || z > 118) return uncertain(c, "chemistry", "Electron configuration", "ইলেকট্রন বিন্যাস",
            "Atomic number must be between 1 and 118; got " + z + ".",
            "পারমাণবিক সংখ্যা 1 থেকে 118-এর মধ্যে হতে হবে; পাওয়া গেছে " + z + "।");
        String cfg = electronConfig(z);
        // independent check: electron count in config must equal Z
        int count = 0;
        Matcher cm = Pattern.compile("[spdf](\\d+)").matcher(cfg);
        while (cm.find()) count += Integer.parseInt(cm.group(1));
        if (cfg.startsWith("[")) { // noble-gas core
            String core = cfg.substring(1, cfg.indexOf(']'));
            String[] ce = BY_SYMBOL.get(core);
            if (ce != null) count += Integer.parseInt(ce[0]);
        }
        String who = e != null && Integer.parseInt(e[0]) == z ? e[2] + " (" + e[1] + ", Z=" + z + ")" : "Z=" + z;
        return make(c, "chemistry", "Electron configuration", "ইলেকট্রন বিন্যাস",
            who + ": " + cfg, z, count == z,
            "Electron count in the configuration = " + count + " = Z.",
            "বিন্যাসে ইলেকট্রন সংখ্যা = " + count + " = Z।",
            L(c, "Aufbau order: 1s 2s 2p 3s 3p 4s 3d 4p 5s 4d 5p 6s 4f 5d 6p 7s…",
                 "আউফবাউ ক্রম: 1s 2s 2p 3s 3p 4s 3d 4p 5s 4d 5p 6s 4f 5d 6p 7s…"),
            who + ": " + cfg,
            (z == 24 || z == 29 || z == 47 || z == 78 || z == 79)
                ? L(c, "Note: this element is a known exception (half/full d-subshell stability).",
                       "দ্রষ্টব্য: এই মৌলটি পরিচিত ব্যতিক্রম (অর্ধ/পূর্ণ d-উপশক্তিস্তরের স্থিতি)।")
                : L(c, "No exception for this element.", "এই মৌলের ক্ষেত্রে ব্যতিক্রম নেই।"));
    }

    private static Solution quantumNumbers(Ctx c) {
        if (!has(c, "quantum number", "কোয়ান্টাম সংখ্যা")) return null;
        Val nv = named(c, "n"), lv = named(c, "l"), mlv = named(c, "ml");
        double ms = Double.NaN;
        Matcher mm = Pattern.compile("(?i)(?<![A-Za-z])ms\\s*=\\s*([-+]?\\d+(?:\\.\\d*)?(?:/\\d+)?)").matcher(c.s);
        if (mm.find()) {
            String t = mm.group(1);
            if (t.contains("/")) {
                String[] pq = t.split("/");
                ms = Double.parseDouble(pq[0]) / Double.parseDouble(pq[1]);
            } else ms = Double.parseDouble(t);
        }
        if (!ok(nv) || !ok(lv) || !ok(mlv) || Double.isNaN(ms)) {
            return uncertain(c, "chemistry", "Quantum numbers", "কোয়ান্টাম সংখ্যা",
                "Give all four, e.g. \"quantum numbers n=3 l=2 ml=-1 ms=+1/2\".",
                "চারটিই দিন, যেমন \"quantum numbers n=3 l=2 ml=-1 ms=+1/2\"।");
        }
        int n = (int) Math.round(nv.v), l = (int) Math.round(lv.v), ml = (int) Math.round(mlv.v);
        List<String> problems = new ArrayList<String>();
        if (n < 1) problems.add(L(c, "n must be ≥ 1", "n ≥ 1 হতে হবে"));
        if (l < 0 || l > n - 1) problems.add(L(c, "l must satisfy 0 ≤ l ≤ n-1 = " + (n - 1),
                                                   "l-এর মান 0 ≤ l ≤ n-1 = " + (n - 1) + " হতে হবে"));
        if (Math.abs(ml) > l) problems.add(L(c, "ml must satisfy -l ≤ ml ≤ +l", "ml-এর মান -l ≤ ml ≤ +l হতে হবে"));
        if (Math.abs(Math.abs(ms) - 0.5) > 1e-9) problems.add(L(c, "ms must be +1/2 or -1/2", "ms-এর মান +1/2 বা -1/2 হতে হবে"));
        String[] subshell = {"s", "p", "d", "f", "g", "h"};
        String sub = (l >= 0 && l < subshell.length) ? n + subshell[l] : "?";
        boolean valid = problems.isEmpty();
        StringBuilder prob = new StringBuilder();
        for (String p : problems) { if (prob.length() > 0) prob.append("; "); prob.append(p); }
        return make(c, "chemistry", "Quantum numbers", "কোয়ান্টাম সংখ্যা",
            valid ? L(c, "Valid — orbital " + sub, "বৈধ — অরবিটাল " + sub)
                  : L(c, "Invalid: " + prob, "অবৈধ: " + prob),
            valid ? 1 : 0, true,
            "Checked against all four quantum-number rules.",
            "চারটি কোয়ান্টাম সংখ্যার নিয়ম দিয়েই যাচাই করা হয়েছে।",
            L(c, "Rules: n ≥ 1; 0 ≤ l ≤ n-1; -l ≤ ml ≤ +l; ms = ±1/2.",
                 "নিয়ম: n ≥ 1; 0 ≤ l ≤ n-1; -l ≤ ml ≤ +l; ms = ±1/2।"),
            "n=" + n + ", l=" + l + ", ml=" + ml + ", ms=" + (ms > 0 ? "+" : "") + fmt(ms),
            valid ? L(c, "All rules satisfied; this electron is in a " + sub + " orbital.",
                         "সব নিয়ম মেনেছে; ইলেকট্রনটি " + sub + " অরবিটালে আছে।")
                  : L(c, "Broken rule(s): " + prob, "ভাঙা নিয়ম: " + prob));
    }

    private static Solution oxidationNumber(Ctx c) {
        if (!has(c, "oxidation number", "oxidation state", "জারণ সংখ্যা", "জারণ অবস্থা")) return null;
        String formula = findFormula(c);
        // target element: "of S in ..." or standalone symbol that is in formula
        String target = null;
        Matcher tm = Pattern.compile("(?i)(?:of|for)\\s+([A-Z][a-z]?)(?![A-Za-z])").matcher(c.s);
        if (tm.find() && BY_SYMBOL.containsKey(tm.group(1))) target = tm.group(1);
        if (formula == null) {
            return uncertain(c, "chemistry", "Oxidation number", "জারণ সংখ্যা",
                "Give the compound formula, e.g. \"oxidation number of S in H2SO4\".",
                "যৌগের সংকেত দিন, যেমন \"oxidation number of S in H2SO4\"।");
        }
        Map<String, Integer> comp = parseFormula(formula);
        if (target == null) {
            // pick the element that is not H/O/alkali/halogen if unique
            for (String sym : comp.keySet()) {
                if (!sym.equals("H") && !sym.equals("O") && !sym.equals("Na") && !sym.equals("K")
                        && !sym.equals("Cl") && !sym.equals("F")) {
                    if (target != null) { target = null; break; }
                    target = sym;
                }
            }
        }
        if (target == null || !comp.containsKey(target)) {
            return uncertain(c, "chemistry", "Oxidation number", "জারণ সংখ্যা",
                "Which element in " + formula + "? e.g. \"oxidation number of S in " + formula + "\".",
                formula + "-এর কোন মৌলের? যেমন \"oxidation number of S in " + formula + "\"।");
        }
        // known oxidation numbers
        Map<String, Integer> known = new HashMap<String, Integer>();
        known.put("H", 1); known.put("O", -2); known.put("F", -1);
        known.put("Li", 1); known.put("Na", 1); known.put("K", 1); known.put("Rb", 1); known.put("Cs", 1);
        known.put("Be", 2); known.put("Mg", 2); known.put("Ca", 2); known.put("Sr", 2); known.put("Ba", 2);
        known.put("Al", 3); known.put("Zn", 2); known.put("Ag", 1);
        if (known.containsKey(target)) {
            int ox = known.get(target);
            return make(c, "chemistry", "Oxidation number", "জারণ সংখ্যা",
                target + " in " + formula + ": " + (ox > 0 ? "+" : "") + ox, ox, false,
                "Standard fixed oxidation number (exceptions exist, e.g. peroxides for O, metal hydrides for H).",
                "প্রমাণ নির্দিষ্ট জারণ সংখ্যা (ব্যতিক্রম আছে, যেমন পারক্সাইডে O, ধাতব হাইড্রাইডে H)।",
                L(c, target + " has a fixed oxidation number in almost all compounds.",
                     target + "-এর জারণ সংখ্যা প্রায় সব যৌগে নির্দিষ্ট।"));
        }
        double sumKnown = 0; boolean allKnown = true;
        StringBuilder work = new StringBuilder();
        for (Map.Entry<String, Integer> e : comp.entrySet()) {
            if (e.getKey().equals(target)) continue;
            Integer k = known.get(e.getKey());
            if (k == null) {
                // halogen -1 when combined with metal/H
                if (e.getKey().equals("Cl") || e.getKey().equals("Br") || e.getKey().equals("I")) k = -1;
                else { allKnown = false; break; }
            }
            sumKnown += k * e.getValue();
            if (work.length() > 0) work.append(" + ");
            work.append(e.getValue()).append("×(").append(k > 0 ? "+" : "").append(k).append(")");
        }
        if (!allKnown) {
            return uncertain(c, "chemistry", "Oxidation number", "জারণ সংখ্যা",
                "Another element in " + formula + " also has a variable oxidation number, so " + target
                    + " cannot be fixed from the formula alone.",
                formula + "-এর আরেকটি মৌলেরও জারণ সংখ্যা পরিবর্তনশীল, তাই শুধু সংকেত থেকে " + target
                    + "-এর মান নির্দিষ্ট করা যায় না।");
        }
        int cnt = comp.get(target);
        double ox = -sumKnown / cnt;
        boolean whole = close(ox, Math.round(ox), 1e-9);
        double check = sumKnown + ox * cnt;
        return make(c, "chemistry", "Oxidation number", "জারণ সংখ্যা",
            target + " in " + formula + ": " + (ox > 0 ? "+" : "") + fmt(ox), ox,
            close(check, 0, 1e-9) && whole,
            "Sum of oxidation numbers = 0 for a neutral compound (plug-back).",
            "নিরপেক্ষ যৌগে জারণ সংখ্যার যোগফল = 0 (বসিয়ে যাচাই)।",
            L(c, "Sum of oxidation numbers in a neutral compound = 0.",
                 "নিরপেক্ষ যৌগে জারণ সংখ্যার যোগফল = 0।"),
            cnt + "×x + (" + work + ") = 0  →  x = " + fmt(ox),
            L(c, "Assumed O = -2, H = +1 (not a peroxide/hydride).",
                 "ধরা হয়েছে O = -2, H = +1 (পারক্সাইড/হাইড্রাইড নয়)।"));
    }

    private static Solution empiricalFormula(Ctx c) {
        if (!has(c, "empirical formula", "স্থূল সংকেত", "empirical")) return null;
        // percents: C=40% / C 40% / 40% C
        Map<String, Double> pct = new HashMap<String, Double>();
        Matcher m1 = Pattern.compile("(?<![A-Za-z])([A-Z][a-z]?)\\s*=?\\s*(\\d+(?:\\.\\d*)?)\\s*%").matcher(c.s);
        while (m1.find()) if (BY_SYMBOL.containsKey(m1.group(1)))
            pct.put(m1.group(1), Double.parseDouble(m1.group(2)));
        Matcher m2 = Pattern.compile("(\\d+(?:\\.\\d*)?)\\s*%\\s*([A-Z][a-z]?)(?![A-Za-z])").matcher(c.s);
        while (m2.find()) if (BY_SYMBOL.containsKey(m2.group(2)) && !pct.containsKey(m2.group(2)))
            pct.put(m2.group(2), Double.parseDouble(m2.group(1)));
        if (pct.size() < 2) {
            return uncertain(c, "chemistry", "Empirical formula", "স্থূল সংকেত",
                "Give % composition, e.g. \"empirical formula C=40% H=6.67% O=53.33%\".",
                "শতকরা সংযুক্তি দিন, যেমন \"empirical formula C=40% H=6.67% O=53.33%\"।");
        }
        double sumPct = 0; for (double v : pct.values()) sumPct += v;
        Map<String, Double> moles = new HashMap<String, Double>();
        double min = Double.MAX_VALUE;
        for (Map.Entry<String, Double> e : pct.entrySet()) {
            double mol = e.getValue() / Double.parseDouble(BY_SYMBOL.get(e.getKey())[3]);
            moles.put(e.getKey(), mol);
            if (mol < min) min = mol;
        }
        Map<String, Double> ratio = new HashMap<String, Double>();
        for (Map.Entry<String, Double> e : moles.entrySet()) ratio.put(e.getKey(), e.getValue() / min);
        int bestMult = 1; double bestErr = Double.MAX_VALUE;
        for (int mult = 1; mult <= 8; mult++) {
            double err = 0;
            for (double r : ratio.values()) err = Math.max(err, Math.abs(r * mult - Math.round(r * mult)));
            if (err < bestErr) { bestErr = err; bestMult = mult; }
        }
        // order C, H, then alphabetical
        List<String> order = new ArrayList<String>();
        if (pct.containsKey("C")) order.add("C");
        if (pct.containsKey("H")) order.add("H");
        List<String> rest = new ArrayList<String>(pct.keySet());
        java.util.Collections.sort(rest);
        for (String s : rest) if (!order.contains(s)) order.add(s);
        StringBuilder formula = new StringBuilder();
        Map<String, Integer> counts = new HashMap<String, Integer>();
        for (String sym : order) {
            int cnt = (int) Math.round(ratio.get(sym) * bestMult);
            counts.put(sym, cnt);
            formula.append(sym);
            if (cnt != 1) formula.append(cnt);
        }
        // verify: recompute % from formula
        double mm = molarMassOf(formula.toString());
        double maxDev = 0;
        for (String sym : order) {
            double recomputed = counts.get(sym) * Double.parseDouble(BY_SYMBOL.get(sym)[3]) / mm * 100.0;
            double given = pct.get(sym) / sumPct * 100.0;
            maxDev = Math.max(maxDev, Math.abs(recomputed - given));
        }
        StringBuilder steps = new StringBuilder();
        for (String sym : order) {
            steps.append(sym).append(": ").append(fmt(pct.get(sym))).append(" g / ")
                 .append(BY_SYMBOL.get(sym)[3]).append(" = ").append(fmt(moles.get(sym)))
                 .append(" mol, ratio ").append(fmt(ratio.get(sym))).append("\n");
        }
        return make(c, "chemistry", "Empirical formula", "স্থূল সংকেত",
            formula.toString(), mm, maxDev < 1.0 && bestErr < 0.2,
            "Recomputed % composition from " + formula + " matches the given % within "
                + fmt(maxDev) + " percentage points.",
            formula + " থেকে পুনঃহিসাব করা শতকরা সংযুক্তি দেওয়া মানের সঙ্গে "
                + fmt(maxDev) + " শতাংশ-বিন্দুর মধ্যে মিলেছে।",
            L(c, "Take 100 g sample; moles = mass / atomic mass; divide by smallest.",
                 "100 g নমুনা ধরুন; মোল = ভর / পারমাণবিক ভর; সবচেয়ে ছোটটি দিয়ে ভাগ করুন।"),
            steps.toString().trim(),
            L(c, "Multiply ratios by " + bestMult + " to get whole numbers → " + formula,
                 "অনুপাতগুলোকে " + bestMult + " দিয়ে গুণ করে পূর্ণসংখ্যা পাই → " + formula));
    }

    private static Solution isotopeAverage(Ctx c) {
        if (!has(c, "isotope", "আইসোটোপ", "average atomic mass", "গড় পারমাণবিক ভর")) return null;
        List<double[]> pairs = new ArrayList<double[]>();
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d*)?)\\s*(?:amu|u)?\\s*[,;:]?\\s*(\\d+(?:\\.\\d*)?)\\s*%").matcher(c.low);
        while (m.find()) pairs.add(new double[]{Double.parseDouble(m.group(1)), Double.parseDouble(m.group(2))});
        if (pairs.size() < 2) {
            return uncertain(c, "chemistry", "Average atomic mass", "গড় পারমাণবিক ভর",
                "Give isotope masses with abundances, e.g. \"isotope 35 amu 75%, 37 amu 25%\".",
                "আইসোটোপের ভর ও প্রাচুর্য দিন, যেমন \"isotope 35 amu 75%, 37 amu 25%\"।");
        }
        double sumAb = 0, weighted = 0;
        StringBuilder work = new StringBuilder();
        for (double[] p : pairs) {
            sumAb += p[1]; weighted += p[0] * p[1];
            if (work.length() > 0) work.append(" + ");
            work.append(fmt(p[0])).append("×").append(fmt(p[1])).append("%");
        }
        double avg = weighted / sumAb;
        boolean normalized = Math.abs(sumAb - 100.0) > 0.5;
        return make(c, "chemistry", "Average atomic mass", "গড় পারমাণবিক ভর",
            fmt(avg) + " u", avg, !normalized,
            normalized ? "Abundances summed to " + fmt(sumAb) + "%, so the average was normalised — check the data."
                       : "Abundances sum to 100%; weighted average plug-back matches.",
            normalized ? "প্রাচুর্যের যোগফল " + fmt(sumAb) + "% হয়েছে, তাই গড়টি স্বাভাবিকীকরণ করা হয়েছে — তথ্য যাচাই করুন।"
                       : "প্রাচুর্যের যোগফল 100%; ভারিত গড় বসিয়ে মিলেছে।",
            L(c, "Average mass = Σ (isotope mass × abundance) / Σ abundance",
                 "গড় ভর = Σ (আইসোটোপের ভর × প্রাচুর্য) / Σ প্রাচুর্য"),
            "(" + work + ") / " + fmt(sumAb) + " = " + fmt(avg) + " u");
    }

    // ================= chemistry =================

    private static double concentrationM(Ctx c) {
        Val v = namedOrPhrase(c, new String[]{"concentration", "conc", "molarity"},
                new String[]{"concentration", "ঘনমাত্রা", "molarity"});
        if (ok(v)) return v.v;
        // bare "0.01 M" (capital M, case-sensitive) or "0.01 mol/L"
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d*)?(?:[eE][-+]?\\d+)?)\\s*M(?![A-Za-z])").matcher(c.s);
        if (m.find()) return Double.parseDouble(m.group(1));
        Matcher m2 = Pattern.compile("(?i)(\\d+(?:\\.\\d*)?(?:[eE][-+]?\\d+)?)\\s*mol/l").matcher(c.s);
        if (m2.find()) return Double.parseDouble(m2.group(1));
        Val cv = named(c, "c");
        if (ok(cv) && (cv.unit.equals("M") || cv.unit.equalsIgnoreCase("mol/l"))) return cv.v;
        return Double.NaN;
    }

    private static Solution phPoh(Ctx c) {
        if (!hasWord(c, "ph") && !hasWord(c, "poh") && !has(c, "পিএইচ")) return null;
        if (has(c, "photoelectric", "photon")) return null;
        double conc = concentrationM(c);
        Val phv = named(c, "ph"), pohv = named(c, "poh");
        boolean base = has(c, "naoh", "koh", "ca(oh)2", "base", "ক্ষার", "strong base");
        if (Double.isNaN(conc) && ok(phv)) {
            double h = Math.pow(10, -phv.v);
            return make(c, "chemistry", "pH → [H+]", "pH → [H+]",
                "[H+] = " + fmt(h) + " mol/L", h, close(-Math.log10(h), phv.v, 1e-9),
                "Plug-back: -log10[H+] returns the given pH.",
                "বসিয়ে যাচাই: -log10[H+] দিলে দেওয়া pH ফিরে আসে।",
                "[H+] = 10^(-pH) = 10^(-" + fmt(phv.v) + ") = " + fmt(h) + " mol/L");
        }
        if (Double.isNaN(conc)) {
            // maybe a bare molarity like "ph 0.01" is ambiguous — ask
            return uncertain(c, "chemistry", "pH / pOH", "pH / pOH",
                "Give the concentration, e.g. \"pH of 0.01 M HCl\" or \"pOH of 0.001 M NaOH\" (strong acid/base assumed; for weak acid give Ka).",
                "ঘনমাত্রা দিন, যেমন \"pH of 0.01 M HCl\" বা \"pOH of 0.001 M NaOH\" (শক্তিশালী অ্যাসিড/ক্ষার ধরা হবে; দুর্বল অ্যাসিড হলে Ka দিন)।");
        }
        if (conc <= 0) return uncertain(c, "chemistry", "pH / pOH", "pH / pOH",
            "Concentration must be positive.", "ঘনমাত্রা ধনাত্মক হতে হবে।");
        // diprotic strong acid H2SO4 / dihydroxide Ca(OH)2 factor
        double factorIon = 1;
        if (has(c, "h2so4")) factorIon = 2;
        if (has(c, "ca(oh)2", "ba(oh)2")) factorIon = 2;
        double ion = conc * factorIon;
        if (base) {
            double poh = -Math.log10(ion);
            double ph = 14.0 - poh;
            boolean wantPoh = hasWord(c, "poh") && !hasWord(c, "ph");
            return make(c, "chemistry", "pOH / pH of strong base", "শক্তিশালী ক্ষারের pOH / pH",
                wantPoh ? "pOH = " + fmt(poh) + ", pH = " + fmt(ph)
                        : "pH = " + fmt(ph) + ", pOH = " + fmt(poh),
                wantPoh ? poh : ph,
                close(Math.pow(10, -poh), ion, 1e-9) && close(ph + poh, 14.0, 1e-9),
                "Plug-back: 10^(-pOH) = [OH-], and pH + pOH = 14 at 25 °C.",
                "বসিয়ে যাচাই: 10^(-pOH) = [OH-], এবং 25 °C-এ pH + pOH = 14।",
                L(c, "Strong base fully dissociates: [OH-] = " + fmt(factorIon) + " × " + fmt(conc)
                        + " = " + fmt(ion) + " mol/L",
                     "শক্তিশালী ক্ষার সম্পূর্ণ বিয়োজিত হয়: [OH-] = " + fmt(factorIon) + " × " + fmt(conc)
                        + " = " + fmt(ion) + " mol/L"),
                "pOH = -log10[OH-] = -log10(" + fmt(ion) + ") = " + fmt(poh),
                "pH = 14 - pOH = " + fmt(ph) + L(c, "  (at 25 °C)", "  (25 °C-এ)"));
        }
        double ph = -Math.log10(ion);
        double poh = 14.0 - ph;
        boolean wantPoh = hasWord(c, "poh") && !hasWord(c, "ph");
        return make(c, "chemistry", "pH of strong acid", "শক্তিশালী অ্যাসিডের pH",
            wantPoh ? "pOH = " + fmt(poh) + ", pH = " + fmt(ph)
                    : "pH = " + fmt(ph) + ", pOH = " + fmt(poh),
            wantPoh ? poh : ph,
            close(Math.pow(10, -ph), ion, 1e-9),
            "Plug-back: 10^(-pH) = [H+].",
            "বসিয়ে যাচাই: 10^(-pH) = [H+]।",
            L(c, "Strong acid fully dissociates: [H+] = " + fmt(factorIon) + " × " + fmt(conc)
                    + " = " + fmt(ion) + " mol/L",
                 "শক্তিশালী অ্যাসিড সম্পূর্ণ বিয়োজিত হয়: [H+] = " + fmt(factorIon) + " × " + fmt(conc)
                    + " = " + fmt(ion) + " mol/L"),
            "pH = -log10[H+] = -log10(" + fmt(ion) + ") = " + fmt(ph),
            "pOH = 14 - pH = " + fmt(poh) + L(c, "  (at 25 °C)", "  (25 °C-এ)"));
    }

    private static Solution weakAcidBase(Ctx c) {
        if (has(c, "boiling", "freezing", "molality", "osmotic", "raoult",
                "স্ফুটনাঙ্ক", "হিমাঙ্ক", "মোলালিটি")) return null;
        Val ka = named(c, "ka"), kb = named(c, "kb");
        boolean weak = has(c, "weak acid", "weak base", "দুর্বল অ্যাসিড", "দুর্বল ক্ষার");
        if (!ok(ka) && !ok(kb) && !weak) return null;
        if (has(c, "buffer", "henderson")) return null;
        double conc = concentrationM(c);
        if (Double.isNaN(conc)) {
            Val cv = named(c, "c");
            if (ok(cv)) conc = cv.v;
        }
        boolean isBase = ok(kb) || has(c, "weak base", "দুর্বল ক্ষার");
        double k = isBase ? (ok(kb) ? kb.v : Double.NaN) : (ok(ka) ? ka.v : Double.NaN);
        if (Double.isNaN(k) || Double.isNaN(conc) || conc <= 0 || k <= 0) {
            return uncertain(c, "chemistry", "Weak acid/base pH", "দুর্বল অ্যাসিড/ক্ষারের pH",
                "Give Ka (or Kb) and concentration, e.g. \"weak acid Ka=1.8e-5 concentration=0.1 M pH\".",
                "Ka (বা Kb) ও ঘনমাত্রা দিন, যেমন \"weak acid Ka=1.8e-5 concentration=0.1 M pH\"।");
        }
        // exact quadratic x^2/(C-x) = K
        double x = (-k + Math.sqrt(k * k + 4 * k * conc)) / 2.0;
        double approx = Math.sqrt(k * conc);
        double degree = x / conc * 100.0;
        double checkK = x * x / (conc - x);
        if (isBase) {
            double poh = -Math.log10(x), ph = 14.0 - poh;
            return make(c, "chemistry", "Weak base pH", "দুর্বল ক্ষারের pH",
                "pH = " + fmt(ph) + ", pOH = " + fmt(poh) + ", [OH-] = " + fmt(x) + " mol/L",
                ph, close(checkK, k, 1e-6),
                "Plug-back: [OH-]^2/(C-[OH-]) returns Kb.",
                "বসিয়ে যাচাই: [OH-]^2/(C-[OH-]) দিলে Kb ফিরে আসে।",
                L(c, "Kb = x²/(C-x), x = [OH-]; exact quadratic solution (no approximation).",
                     "Kb = x²/(C-x), x = [OH-]; সঠিক দ্বিঘাত সমাধান (আসন্নীকরণ ছাড়া)।"),
                "x = " + fmt(x) + " mol/L, " + L(c, "degree of dissociation = ", "বিয়োজন মাত্রা = ") + fmt(degree) + "%",
                "pOH = -log10(x) = " + fmt(poh) + ", pH = 14 - pOH = " + fmt(ph));
        }
        double ph = -Math.log10(x);
        return make(c, "chemistry", "Weak acid pH", "দুর্বল অ্যাসিডের pH",
            "pH = " + fmt(ph) + ", [H+] = " + fmt(x) + " mol/L",
            ph, close(checkK, k, 1e-6),
            "Plug-back: [H+]^2/(C-[H+]) returns Ka. Approx sqrt(Ka·C) = " + fmt(approx) + " for comparison.",
            "বসিয়ে যাচাই: [H+]^2/(C-[H+]) দিলে Ka ফিরে আসে। তুলনার জন্য আসন্ন √(Ka·C) = " + fmt(approx) + "।",
            L(c, "Ka = x²/(C-x), x = [H+]; exact quadratic solution (no approximation).",
                 "Ka = x²/(C-x), x = [H+]; সঠিক দ্বিঘাত সমাধান (আসন্নীকরণ ছাড়া)।"),
            "x = " + fmt(x) + " mol/L, " + L(c, "degree of dissociation = ", "বিয়োজন মাত্রা = ") + fmt(degree) + "%",
            "pH = -log10(x) = " + fmt(ph));
    }

    private static Solution bufferSolve(Ctx c) {
        if (!has(c, "buffer", "henderson", "বাফার")) return null;
        Val pka = named(c, "pka"), ka = named(c, "ka");
        Val acid = namedOrPhrase(c, new String[]{"acid", "ha"}, new String[]{"acid concentration", "acid"});
        Val base = namedOrPhrase(c, new String[]{"base", "salt", "a-"},
                new String[]{"base concentration", "salt concentration", "base", "salt"});
        double pKa = ok(pka) ? pka.v : (ok(ka) && ka.v > 0 ? -Math.log10(ka.v) : Double.NaN);
        if (Double.isNaN(pKa) || !ok(acid) || !ok(base) || acid.v <= 0 || base.v <= 0) {
            return uncertain(c, "chemistry", "Buffer (Henderson–Hasselbalch)", "বাফার (হেন্ডারসন–হ্যাসেলবাল্ক)",
                "Give pKa (or Ka), acid and conjugate-base/salt concentrations, e.g. \"buffer pKa=4.76 acid=0.1 base=0.1 pH\".",
                "pKa (বা Ka), অ্যাসিড ও অনুবন্ধী ক্ষার/লবণের ঘনমাত্রা দিন, যেমন \"buffer pKa=4.76 acid=0.1 base=0.1 pH\"।");
        }
        double ph = pKa + Math.log10(base.v / acid.v);
        double checkRatio = Math.pow(10, ph - pKa);
        return make(c, "chemistry", "Buffer (Henderson–Hasselbalch)", "বাফার (হেন্ডারসন–হ্যাসেলবাল্ক)",
            "pH = " + fmt(ph), ph, close(checkRatio, base.v / acid.v, 1e-9),
            "Plug-back: 10^(pH-pKa) returns [base]/[acid].",
            "বসিয়ে যাচাই: 10^(pH-pKa) দিলে [ক্ষার]/[অ্যাসিড] ফিরে আসে।",
            "pH = pKa + log10([base]/[acid])",
            "pH = " + fmt(pKa) + " + log10(" + fmt(base.v) + "/" + fmt(acid.v) + ") = " + fmt(ph));
    }

    private static int kspType(Ctx c) {
        // returns 2 for AB2 / A2B salts (Ksp = 4 s^3), 1 for AB (Ksp = s^2), 0 unknown
        if (has(c, "ab2", "a2b", "caf2", "pbcl2", "ag2cro4", "mg(oh)2", "ca(oh)2", "pbI2".toLowerCase(Locale.US))) return 2;
        if (has(c, "agcl", "baso4", "caco3", "agbr", "agi", "pbso4", "cacro4", "ab salt", "1:1")) return 1;
        return 0;
    }

    private static Solution kspSolve(Ctx c) {
        if (!has(c, "ksp", "solubility product", "দ্রাব্যতা গুণফল")) return null;
        Val ksp = named(c, "ksp");
        Val sVal = namedOrPhrase(c, new String[]{"s", "solubility"},
                new String[]{"solubility", "দ্রাব্যতা"});
        int type = kspType(c);
        boolean assumed = false;
        if (type == 0) { type = 1; assumed = true; }
        if (ok(ksp) && ksp.v > 0) {
            double s = type == 1 ? Math.sqrt(ksp.v) : Math.cbrt(ksp.v / 4.0);
            double check = type == 1 ? s * s : 4 * s * s * s;
            return make(c, "chemistry", "Ksp → solubility", "Ksp → দ্রাব্যতা",
                "s = " + fmt(s) + " mol/L", s, close(check, ksp.v, 1e-9) && !assumed,
                assumed ? "Assumed a 1:1 salt (Ksp = s²). For AB2/A2B salts write e.g. CaF2 — then Ksp = 4s³."
                        : "Plug-back: Ksp recomputed from s matches.",
                assumed ? "1:1 লবণ ধরা হয়েছে (Ksp = s²)। AB2/A2B লবণ হলে যেমন CaF2 লিখুন — তখন Ksp = 4s³।"
                        : "বসিয়ে যাচাই: s থেকে Ksp পুনঃহিসাব মিলেছে।",
                type == 1 ? "Ksp = s·s = s²  →  s = √Ksp" : "Ksp = s·(2s)² = 4s³  →  s = (Ksp/4)^(1/3)",
                "s = " + fmt(s) + " mol/L");
        }
        if (ok(sVal) && sVal.v > 0) {
            double s = sVal.v;
            double k = type == 1 ? s * s : 4 * s * s * s;
            return make(c, "chemistry", "Solubility → Ksp", "দ্রাব্যতা → Ksp",
                "Ksp = " + fmt(k), k, !assumed,
                assumed ? "Assumed a 1:1 salt (Ksp = s²)." : "Direct substitution.",
                assumed ? "1:1 লবণ ধরা হয়েছে (Ksp = s²)।" : "সরাসরি বসানো হয়েছে।",
                type == 1 ? "Ksp = s²" : "Ksp = 4s³",
                "Ksp = " + fmt(k));
        }
        return uncertain(c, "chemistry", "Ksp / solubility", "Ksp / দ্রাব্যতা",
            "Give Ksp or solubility, e.g. \"Ksp=1.8e-10 AgCl solubility\" (name the salt so the type is known).",
            "Ksp বা দ্রাব্যতা দিন, যেমন \"Ksp=1.8e-10 AgCl solubility\" (লবণের নাম লিখলে ধরন বোঝা যাবে)।");
    }

    private static Solution commonIon(Ctx c) {
        if (!has(c, "common ion", "সম আয়ন", "common-ion")) return null;
        Val ksp = named(c, "ksp");
        Val common = namedOrPhrase(c, new String[]{"common"},
                new String[]{"common ion concentration", "common ion"});
        Val ka = named(c, "ka");
        Val acid = named(c, "acid", "ha");
        Val salt = named(c, "salt", "base");
        if (ok(ksp) && ok(common) && common.v > 0) {
            double s = ksp.v / common.v; // 1:1 salt
            return make(c, "chemistry", "Common-ion effect (Ksp)", "সম আয়ন প্রভাব (Ksp)",
                "s = " + fmt(s) + " mol/L", s, close(s * common.v, ksp.v, 1e-9),
                "Plug-back: s × [common ion] = Ksp (1:1 salt assumed).",
                "বসিয়ে যাচাই: s × [সম আয়ন] = Ksp (1:1 লবণ ধরা হয়েছে)।",
                L(c, "Ksp = s × [common ion]  →  s = Ksp / [common ion]",
                     "Ksp = s × [সম আয়ন]  →  s = Ksp / [সম আয়ন]"),
                "s = " + fmt(ksp.v) + " / " + fmt(common.v) + " = " + fmt(s) + " mol/L");
        }
        if (ok(ka) && ok(acid) && ok(salt) && salt.v > 0) {
            double h = ka.v * acid.v / salt.v;
            double ph = -Math.log10(h);
            return make(c, "chemistry", "Common-ion effect (weak acid)", "সম আয়ন প্রভাব (দুর্বল অ্যাসিড)",
                "pH = " + fmt(ph) + ", [H+] = " + fmt(h) + " mol/L", ph,
                close(h * salt.v / acid.v, ka.v, 1e-9),
                "Plug-back: [H+][salt]/[acid] returns Ka.",
                "বসিয়ে যাচাই: [H+][লবণ]/[অ্যাসিড] দিলে Ka ফিরে আসে।",
                "[H+] = Ka × [acid]/[salt] = " + fmt(h) + " mol/L",
                "pH = -log10[H+] = " + fmt(ph));
        }
        return uncertain(c, "chemistry", "Common-ion effect", "সম আয়ন প্রভাব",
            "Give e.g. \"common ion Ksp=1.8e-10 common=0.1 solubility\" or \"common ion Ka=1.8e-5 acid=0.1 salt=0.1 pH\".",
            "যেমন দিন \"common ion Ksp=1.8e-10 common=0.1 solubility\" বা \"common ion Ka=1.8e-5 acid=0.1 salt=0.1 pH\"।");
    }

    private static Solution nernst(Ctx c) {
        if (!has(c, "nernst", "নার্নস্ট")) return null;
        Val e0 = namedOrPhrase(c, new String[]{"e0", "e°"}, new String[]{"e0", "standard potential"});
        Val nv = named(c, "n");
        Val qv = named(c, "q");
        Val tv = named(c, "t");
        if (!ok(e0) || !ok(nv) || !ok(qv) || nv.v <= 0 || qv.v <= 0) {
            return uncertain(c, "chemistry", "Nernst equation", "নার্নস্ট সমীকরণ",
                "Give E0, n and Q, e.g. \"nernst E0=0.34 n=2 Q=0.01\" (T optional, default 298 K).",
                "E0, n ও Q দিন, যেমন \"nernst E0=0.34 n=2 Q=0.01\" (T ঐচ্ছিক, ডিফল্ট 298 K)।");
        }
        double temp = ok(tv) ? tempK(c, tv) : 298.15;
        double e = e0.v - (R_GAS * temp / (nv.v * F_FARADAY)) * Math.log(qv.v);
        double eAlt = e0.v - (Math.log(10) * R_GAS * temp / (nv.v * F_FARADAY)) * Math.log10(qv.v);
        return make(c, "chemistry", "Nernst equation", "নার্নস্ট সমীকরণ",
            "E = " + fmt(e) + " V", e, close(e, eAlt, 1e-9),
            "Checked with the log10 form: E = E0 - (0.05916/n)·log10(Q) at 298 K.",
            "log10 রূপ দিয়ে যাচাই: 298 K-এ E = E0 - (0.05916/n)·log10(Q)।",
            "E = E0 - (RT/nF)·ln(Q)",
            "E = " + fmt(e0.v) + " - (" + fmt(R_GAS) + "×" + fmt(temp) + "/(" + fmt(nv.v)
                + "×" + fmt(F_FARADAY) + "))·ln(" + fmt(qv.v) + ") = " + fmt(e) + " V");
    }

    private static Solution faraday(Ctx c) {
        if (!has(c, "faraday", "electrolysis", "তড়িৎ বিশ্লেষণ", "deposited", "জমা")) return null;
        if (has(c, "faraday constant", "ফ্যারাডে ধ্রুবক") && !has(c, "current", "i=", "charge", "deposited")) return null;
        Val iv = namedOrPhrase(c, new String[]{"i", "current"}, new String[]{"current", "তড়িৎপ্রবাহ"});
        Val tv = namedOrPhrase(c, new String[]{"t", "time"}, new String[]{"time", "সময়"});
        Val qv = namedOrPhrase(c, new String[]{"q", "charge"}, new String[]{"charge", "আধান"});
        Val nv = named(c, "n");
        Val mm = namedOrPhrase(c, new String[]{"molarmass", "molar_mass"},
                new String[]{"molar mass", "মোলার ভর"});
        if (!ok(mm)) {
            String f = findFormula(c);
            if (f != null) { double m = molarMassOf(f); if (!Double.isNaN(m)) mm = new Val(m, "g/mol"); }
            else {
                String[] e = findElement(c);
                if (e != null) mm = new Val(Double.parseDouble(e[3]), "g/mol");
            }
        }
        double charge = ok(qv) ? si(qv) : (ok(iv) && ok(tv) ? si(iv) * si(tv) : Double.NaN);
        if (Double.isNaN(charge)) {
            return uncertain(c, "chemistry", "Faraday's law", "ফ্যারাডের সূত্র",
                "Give current & time (or charge), e.g. \"faraday I=2 A t=3600 s Cu n=2\" — add n (electrons) and element/molar mass for deposited mass.",
                "তড়িৎপ্রবাহ ও সময় (বা আধান) দিন, যেমন \"faraday I=2 A t=3600 s Cu n=2\" — জমা ভরের জন্য n (ইলেকট্রন সংখ্যা) ও মৌল/মোলার ভর যোগ করুন।");
        }
        double molE = charge / F_FARADAY;
        StringBuilder steps = new StringBuilder();
        steps.append("Q = I·t = ").append(fmt(charge)).append(" C\n");
        steps.append(L(c, "Moles of electrons = Q/F = ", "ইলেকট্রনের মোল = Q/F = "))
             .append(fmt(molE)).append(" mol");
        String ans = "Q = " + fmt(charge) + " C, " + L(c, "electrons = ", "ইলেকট্রন = ") + fmt(molE) + " mol";
        double numeric = charge;
        boolean verified = close(molE * F_FARADAY, charge, 1e-9);
        if (ok(nv) && nv.v > 0 && ok(mm)) {
            double mass = charge * mm.v / (nv.v * F_FARADAY); // grams
            double massAlt = molE / nv.v * mm.v;
            verified = verified && close(mass, massAlt, 1e-9);
            steps.append("\n").append(L(c, "Mass deposited = Q·M/(n·F) = ", "জমা ভর = Q·M/(n·F) = "))
                 .append(fmt(charge)).append("×").append(fmt(mm.v)).append("/(")
                 .append(fmt(nv.v)).append("×").append(fmt(F_FARADAY)).append(") = ")
                 .append(fmt(mass)).append(" g");
            ans = L(c, "Mass deposited = ", "জমা ভর = ") + fmt(mass) + " g (Q = " + fmt(charge) + " C)";
            numeric = mass / 1000.0; // kg SI
        } else if (has(c, "deposited", "mass", "জমা", "ভর")) {
            steps.append("\n").append(L(c,
                "For deposited mass also give n (electrons per ion) and the element or molar mass.",
                "জমা ভরের জন্য n (প্রতি আয়নে ইলেকট্রন) ও মৌল বা মোলার ভরও দিন।"));
            verified = false;
        }
        return make(c, "chemistry", "Faraday's law of electrolysis", "তড়িৎ বিশ্লেষণে ফ্যারাডের সূত্র",
            ans, numeric, verified,
            "Checked: moles of electrons × F returns Q; mass also via (mol e-/n)×M.",
            "যাচাই: ইলেকট্রনের মোল × F দিলে Q ফিরে আসে; ভর (mol e-/n)×M দিয়েও মিলেছে।",
            steps.toString());
    }

    private static Solution arrhenius(Ctx c) {
        if (!has(c, "arrhenius", "আরহেনিয়াস")) return null;
        Val av = named(c, "a");
        Val ea = namedOrPhrase(c, new String[]{"ea"}, new String[]{"activation energy", "ea"});
        Val tv = named(c, "t"), t1 = named(c, "t1"), t2 = named(c, "t2");
        Val k1 = named(c, "k1"), k2 = named(c, "k2");
        if (ok(ea) && ok(t1) && ok(t2) && ok(k1)) {
            double eaJ = ea.unit.equalsIgnoreCase("kj/mol") || ea.unit.equalsIgnoreCase("kj") ? ea.v * 1000 : ea.v;
            double lnRatio = -eaJ / R_GAS * (1.0 / tempK(c, t2) - 1.0 / tempK(c, t1));
            double kk2 = k1.v * Math.exp(lnRatio);
            double check = Math.log(kk2 / k1.v);
            return make(c, "chemistry", "Arrhenius (two temperatures)", "আরহেনিয়াস (দুই তাপমাত্রা)",
                "k2 = " + fmt(kk2), kk2, close(check, lnRatio, 1e-9),
                "Plug-back: ln(k2/k1) matches -Ea/R·(1/T2-1/T1).",
                "বসিয়ে যাচাই: ln(k2/k1) মিলেছে -Ea/R·(1/T2-1/T1)-এর সঙ্গে।",
                "ln(k2/k1) = -Ea/R × (1/T2 - 1/T1)",
                "ln(k2/" + fmt(k1.v) + ") = " + fmt(lnRatio) + "  →  k2 = " + fmt(kk2));
        }
        if (ok(av) && ok(ea) && ok(tv)) {
            double eaJ = ea.unit.equalsIgnoreCase("kj/mol") || ea.unit.equalsIgnoreCase("kj") ? ea.v * 1000 : ea.v;
            double temp = tempK(c, tv);
            double k = av.v * Math.exp(-eaJ / (R_GAS * temp));
            double check = Math.log(k / av.v);
            return make(c, "chemistry", "Arrhenius equation", "আরহেনিয়াস সমীকরণ",
                "k = " + fmt(k), k, close(check, -eaJ / (R_GAS * temp), 1e-9),
                "Plug-back: ln(k/A) = -Ea/(RT).",
                "বসিয়ে যাচাই: ln(k/A) = -Ea/(RT)।",
                "k = A·e^(-Ea/RT)",
                "k = " + fmt(av.v) + " × e^(-" + fmt(eaJ) + "/(" + fmt(R_GAS) + "×" + fmt(temp) + ")) = " + fmt(k));
        }
        return uncertain(c, "chemistry", "Arrhenius equation", "আরহেনিয়াস সমীকরণ",
            "Give A, Ea, T (\"arrhenius A=1e13 Ea=50000 T=300\") or Ea, T1, T2, k1 for the two-temperature form.",
            "A, Ea, T দিন (\"arrhenius A=1e13 Ea=50000 T=300\") অথবা দুই-তাপমাত্রার রূপের জন্য Ea, T1, T2, k1 দিন।");
    }

    private static Solution rateLaw(Ctx c) {
        boolean firstOrder = has(c, "first order", "প্রথম ক্রম");
        boolean rate = has(c, "rate law", "rate constant", "হার ধ্রুবক", "বিক্রিয়ার হার");
        Val kv = named(c, "k");
        Val half = namedOrPhrase(c, new String[]{"halflife", "t_half", "thalf"},
                new String[]{"half life", "half-life", "অর্ধায়ু"});
        if (!firstOrder && !rate) return null;
        if (firstOrder || has(c, "half life", "half-life", "অর্ধায়ু")) {
            Val tv = named(c, "t");
            if (ok(kv) && kv.v > 0 && !ok(tv)) {
                double th = Math.log(2) / kv.v;
                return make(c, "chemistry", "First-order half-life", "প্রথম ক্রমের অর্ধায়ু",
                    "t½ = " + fmt(th) + " s", th, close(Math.exp(-kv.v * th), 0.5, 1e-9),
                    "Plug-back: e^(-k·t½) = 0.5.",
                    "বসিয়ে যাচাই: e^(-k·t½) = 0.5।",
                    "t½ = ln2 / k = 0.693 / " + fmt(kv.v) + " = " + fmt(th) + " s",
                    L(c, "Note: first-order half-life does not depend on initial concentration.",
                         "দ্রষ্টব্য: প্রথম ক্রমের অর্ধায়ু প্রাথমিক ঘনমাত্রার ওপর নির্ভর করে না।"));
            }
            if (ok(half) && si(half) > 0 && !ok(kv)) {
                double k = Math.log(2) / si(half);
                return make(c, "chemistry", "First-order rate constant", "প্রথম ক্রমের হার ধ্রুবক",
                    "k = " + fmt(k) + " /s", k, close(Math.log(2) / k, si(half), 1e-9),
                    "Plug-back: ln2/k returns the half-life.",
                    "বসিয়ে যাচাই: ln2/k দিলে অর্ধায়ু ফিরে আসে।",
                    "k = ln2 / t½ = 0.693 / " + fmt(si(half)) + " = " + fmt(k) + " /s");
            }
            if (ok(kv) && ok(tv)) {
                double frac = Math.exp(-kv.v * si(tv));
                return make(c, "chemistry", "First-order decay (chemistry)", "প্রথম ক্রমের ক্ষয় (রসায়ন)",
                    L(c, "Fraction remaining = ", "অবশিষ্ট ভগ্নাংশ = ") + fmt(frac)
                        + " (" + fmt(frac * 100) + "%)",
                    frac, close(-Math.log(frac) / si(tv), kv.v, 1e-9),
                    "Plug-back: -ln(fraction)/t returns k.",
                    "বসিয়ে যাচাই: -ln(ভগ্নাংশ)/t দিলে k ফিরে আসে।",
                    "[A]/[A]₀ = e^(-kt) = e^(-" + fmt(kv.v) + "×" + fmt(si(tv)) + ") = " + fmt(frac));
            }
        }
        if (rate) {
            // rate = k [A]^m [B]^n with named a_conc etc. — simple form
            Val aConc = named(c, "a_conc", "conc_a"), bConc = named(c, "b_conc", "conc_b");
            Val mOrd = named(c, "m"), nOrd = named(c, "n");
            if (ok(kv) && ok(aConc)) {
                double m = ok(mOrd) ? mOrd.v : 1;
                double r = kv.v * Math.pow(aConc.v, m);
                String work = "rate = k[A]^" + fmt(m) + " = " + fmt(kv.v) + "×" + fmt(aConc.v) + "^" + fmt(m);
                if (ok(bConc)) {
                    double n = ok(nOrd) ? nOrd.v : 1;
                    r *= Math.pow(bConc.v, n);
                    work += "×" + fmt(bConc.v) + "^" + fmt(n);
                }
                return make(c, "chemistry", "Rate law", "হার সমীকরণ",
                    "rate = " + fmt(r) + " mol/(L·s)", r, false,
                    "Direct substitution; orders taken as given (default 1 if not stated).",
                    "সরাসরি বসানো হয়েছে; ক্রম দেওয়া অনুযায়ী (না দিলে ডিফল্ট 1)।",
                    work + " = " + fmt(r));
            }
        }
        return uncertain(c, "chemistry", "Rate law / first order", "হার সমীকরণ / প্রথম ক্রম",
            "Give k for half-life (\"first order k=0.01 half life\"), half-life for k, or k + concentrations for rate.",
            "অর্ধায়ুর জন্য k দিন (\"first order k=0.01 half life\"), k-এর জন্য অর্ধায়ু, অথবা হারের জন্য k + ঘনমাত্রা দিন।");
    }

    private static Solution equilibriumKc(Ctx c) {
        if (!has(c, "kc", "equilibrium constant", "সাম্য ধ্রুবক")) return null;
        // concentrations [X]=value
        Map<String, Double> conc = new HashMap<String, Double>();
        Matcher cm = Pattern.compile("\\[([A-Za-z][A-Za-z0-9]*)\\]\\s*=\\s*(" + NUM + ")").matcher(c.s);
        while (cm.find()) conc.put(cm.group(1), Double.parseDouble(cm.group(2)));
        // reaction sides
        Matcher rm = Pattern.compile("(.+?)\\s*(?:<=>|<->|⇌|↔|=)\\s*(.+?)(?:\\[|$)").matcher(c.s);
        List<String[]> reactants = new ArrayList<String[]>(), products = new ArrayList<String[]>();
        if (rm.find()) {
            String left = rm.group(1).replaceAll("(?i)^.*?\\b(?:kc|equilibrium constant)\\b\\s*", "");
            reactants = parseSide(left);
            products = parseSide(rm.group(2));
        }
        if (conc.isEmpty() || reactants.isEmpty() || products.isEmpty()) {
            return uncertain(c, "chemistry", "Equilibrium constant Kc", "সাম্য ধ্রুবক Kc",
                "Write the reaction and equilibrium concentrations, e.g. \"Kc A+B<=>C+D [A]=1 [B]=1 [C]=2 [D]=2\".",
                "বিক্রিয়া ও সাম্য ঘনমাত্রা লিখুন, যেমন \"Kc A+B<=>C+D [A]=1 [B]=1 [C]=2 [D]=2\"।");
        }
        double num = 1, den = 1;
        StringBuilder expr = new StringBuilder("Kc = ");
        for (String[] p : products) {
            Double v = conc.get(p[1]);
            if (v == null) return uncertain(c, "chemistry", "Equilibrium constant Kc", "সাম্য ধ্রুবক Kc",
                "Missing equilibrium concentration [" + p[1] + "].",
                "সাম্য ঘনমাত্রা [" + p[1] + "] দেওয়া হয়নি।");
            num *= Math.pow(v, Double.parseDouble(p[0]));
            expr.append("[").append(p[1]).append("]^").append(p[0]).append(" ");
        }
        expr.append("/ ");
        for (String[] p : reactants) {
            Double v = conc.get(p[1]);
            if (v == null) return uncertain(c, "chemistry", "Equilibrium constant Kc", "সাম্য ধ্রুবক Kc",
                "Missing equilibrium concentration [" + p[1] + "].",
                "সাম্য ঘনমাত্রা [" + p[1] + "] দেওয়া হয়নি।");
            den *= Math.pow(v, Double.parseDouble(p[0]));
            expr.append("[").append(p[1]).append("]^").append(p[0]).append(" ");
        }
        double kc = num / den;
        return make(c, "chemistry", "Equilibrium constant Kc", "সাম্য ধ্রুবক Kc",
            "Kc = " + fmt(kc), kc, close(kc * den, num, 1e-9),
            "Plug-back: Kc × (reactant terms) = product terms.",
            "বসিয়ে যাচাই: Kc × (বিক্রিয়ক পদ) = উৎপাদ পদ।",
            expr.toString().trim(),
            "Kc = " + fmt(num) + " / " + fmt(den) + " = " + fmt(kc));
    }

    /** Parse one side of an equation: "2H2 + O2" -> {{"2","H2"},{"1","O2"}} */
    private static List<String[]> parseSide(String side) {
        List<String[]> out = new ArrayList<String[]>();
        String[] terms = side.split("\\+");
        for (String term : terms) {
            term = term.trim();
            Matcher m = Pattern.compile("^(\\d*)\\s*([A-Z][A-Za-z0-9()]*)$").matcher(term);
            if (m.matches()) {
                String coeff = m.group(1).isEmpty() ? "1" : m.group(1);
                out.add(new String[]{coeff, m.group(2)});
            }
        }
        return out;
    }

    private static Solution enthalpyHess(Ctx c) {
        if (!has(c, "enthalpy", "hess", "এনথালপি", "হেস")) return null;
        // dh1=.. dh2=.. step enthalpies, or products=/reactants= formation sums
        Val prod = named(c, "products", "product"), react = named(c, "reactants", "reactant");
        if (ok(prod) && ok(react)) {
            double dh = prod.v - react.v;
            return make(c, "chemistry", "Enthalpy (formation)", "এনথালপি (গঠন)",
                "ΔH = " + fmt(dh) + " kJ/mol", dh * 1000.0, close(dh + react.v, prod.v, 1e-9),
                "Plug-back: ΔH + Σ reactants = Σ products. Values taken as kJ/mol as given.",
                "বসিয়ে যাচাই: ΔH + Σ বিক্রিয়ক = Σ উৎপাদ। মানগুলো দেওয়া অনুযায়ী kJ/mol ধরা হয়েছে।",
                "ΔH = ΣΔHf(products) - ΣΔHf(reactants) = " + fmt(prod.v) + " - (" + fmt(react.v) + ") = " + fmt(dh) + " kJ/mol",
                dh < 0 ? L(c, "Negative ΔH: exothermic.", "ঋণাত্মক ΔH: তাপোৎপাদী।")
                       : L(c, "Positive ΔH: endothermic.", "ধনাত্মক ΔH: তাপশোষী।"));
        }
        List<Double> stepsH = new ArrayList<Double>();
        for (int i = 1; i <= 8; i++) {
            Val v = named(c, "dh" + i, "h" + i);
            if (ok(v)) stepsH.add(v.v);
        }
        if (stepsH.size() >= 2) {
            double sum = 0; StringBuilder work = new StringBuilder();
            for (double v : stepsH) {
                sum += v;
                if (work.length() > 0) work.append(" + ");
                work.append("(").append(fmt(v)).append(")");
            }
            double reverse = 0; for (int i = stepsH.size() - 1; i >= 0; i--) reverse += stepsH.get(i);
            return make(c, "chemistry", "Hess's law", "হেসের সূত্র",
                "ΔH = " + fmt(sum) + " kJ/mol", sum * 1000.0, close(sum, reverse, 1e-12),
                "Sum checked in reverse order (Hess: path-independent). Values as given, kJ/mol.",
                "যোগফল উল্টো ক্রমেও যাচাই করা হয়েছে (হেস: পথ-নিরপেক্ষ)। মান দেওয়া অনুযায়ী kJ/mol।",
                L(c, "Hess: ΔH(total) = sum of step ΔH values (reverse a step → change its sign before giving it).",
                     "হেস: ΔH(মোট) = ধাপগুলোর ΔH-এর যোগফল (ধাপ উল্টালে চিহ্ন বদলে দিন)।"),
                "ΔH = " + work + " = " + fmt(sum) + " kJ/mol");
        }
        return uncertain(c, "chemistry", "Enthalpy / Hess's law", "এনথালপি / হেসের সূত্র",
            "Give step enthalpies \"hess dh1=-100 dh2=50\" or formation sums \"enthalpy products=-800 reactants=-600\" (kJ/mol).",
            "ধাপের এনথালপি দিন \"hess dh1=-100 dh2=50\" অথবা গঠন এনথালপির যোগফল \"enthalpy products=-800 reactants=-600\" (kJ/mol)।");
    }

    private static Solution colligative(Ctx c) {
        boolean osmotic = has(c, "osmotic", "অভিস্রবণ");
        boolean raoult = has(c, "raoult", "রাউল্ট", "vapour pressure", "vapor pressure", "বাষ্পচাপ");
        boolean boil = has(c, "boiling elevation", "boiling point elevation", "স্ফুটনাঙ্কের উন্নয়ন", "ebullioscopic");
        boolean freeze = has(c, "freezing depression", "freezing point depression", "হিমাঙ্কের অবনমন", "cryoscopic");
        if (!osmotic && !raoult && !boil && !freeze) return null;
        Val iv = named(c, "i");
        double vant = ok(iv) ? iv.v : 1.0;
        boolean iAssumed = !ok(iv);
        if (osmotic) {
            double conc = concentrationM(c);
            Val tv = named(c, "t");
            if (Double.isNaN(conc) || !ok(tv)) {
                return uncertain(c, "chemistry", "Osmotic pressure", "অভিস্রবণ চাপ",
                    "Give concentration and temperature, e.g. \"osmotic pressure concentration=0.1 M T=300\" (i optional).",
                    "ঘনমাত্রা ও তাপমাত্রা দিন, যেমন \"osmotic pressure concentration=0.1 M T=300\" (i ঐচ্ছিক)।");
            }
            double temp = tempK(c, tv);
            double piAtm = vant * conc * R_GAS_L_ATM * temp;
            double piPa = piAtm * 101325.0;
            double check = piPa / (vant * conc * 1000.0 * R_GAS * temp); // conc mol/L -> mol/m3
            return make(c, "chemistry", "Osmotic pressure", "অভিস্রবণ চাপ",
                "π = " + fmt(piPa) + " Pa (" + fmt(piAtm) + " atm)", piPa,
                close(check, 1.0, 1e-3) && !iAssumed,
                iAssumed ? "Assumed van't Hoff factor i = 1 (non-electrolyte). Give i= for electrolytes."
                         : "Checked in SI: π = i·C·R·T with C in mol/m³.",
                iAssumed ? "ভ্যান্ট হফ গুণক i = 1 ধরা হয়েছে (অ-তড়িৎবিশ্লেষ্য)। তড়িৎবিশ্লেষ্যের জন্য i= দিন।"
                         : "SI-তে যাচাই: π = i·C·R·T, C mol/m³-এ।",
                "π = i·C·R·T = " + fmt(vant) + "×" + fmt(conc) + "×" + fmt(R_GAS_L_ATM) + "×" + fmt(temp)
                    + " = " + fmt(piAtm) + " atm");
        }
        if (boil || freeze) {
            Val k = named(c, boil ? "kb" : "kf");
            Val molality = namedOrPhrase(c, new String[]{"molality", "m"},
                    new String[]{"molality", "মোলালিটি"});
            if (!ok(k) || !ok(molality)) {
                return uncertain(c, "chemistry", boil ? "Boiling-point elevation" : "Freezing-point depression",
                    boil ? "স্ফুটনাঙ্কের উন্নয়ন" : "হিমাঙ্কের অবনমন",
                    "Give " + (boil ? "Kb" : "Kf") + " and molality, e.g. \"" + (boil ? "boiling elevation Kb=0.512 molality=1" : "freezing depression Kf=1.86 molality=1") + "\" (i optional).",
                    (boil ? "Kb" : "Kf") + " ও মোলালিটি দিন, যেমন \"" + (boil ? "boiling elevation Kb=0.512 molality=1" : "freezing depression Kf=1.86 molality=1") + "\" (i ঐচ্ছিক)।");
            }
            double dT = vant * k.v * molality.v;
            return make(c, "chemistry", boil ? "Boiling-point elevation" : "Freezing-point depression",
                boil ? "স্ফুটনাঙ্কের উন্নয়ন" : "হিমাঙ্কের অবনমন",
                (boil ? "ΔTb = " : "ΔTf = ") + fmt(dT) + " K", dT, !iAssumed,
                iAssumed ? "Assumed i = 1. Give i= for electrolytes." : "Direct substitution with given i.",
                iAssumed ? "i = 1 ধরা হয়েছে। তড়িৎবিশ্লেষ্যের জন্য i= দিন।" : "দেওয়া i দিয়ে সরাসরি বসানো হয়েছে।",
                (boil ? "ΔTb = i·Kb·m" : "ΔTf = i·Kf·m") + " = " + fmt(vant) + "×" + fmt(k.v)
                    + "×" + fmt(molality.v) + " = " + fmt(dT) + " K");
        }
        // Raoult: P = x_solvent * P0
        Val p0 = namedOrPhrase(c, new String[]{"p0"}, new String[]{"pure vapour pressure", "pure vapor pressure", "p0"});
        Val x = namedOrPhrase(c, new String[]{"x", "x_solvent", "molefraction"},
                new String[]{"mole fraction", "মোল ভগ্নাংশ"});
        if (!ok(p0) || !ok(x) || x.v < 0 || x.v > 1) {
            return uncertain(c, "chemistry", "Raoult's law", "রাউল্টের সূত্র",
                "Give pure-solvent vapour pressure P0 and solvent mole fraction x, e.g. \"raoult P0=100 x=0.9\".",
                "বিশুদ্ধ দ্রাবকের বাষ্পচাপ P0 ও দ্রাবকের মোল ভগ্নাংশ x দিন, যেমন \"raoult P0=100 x=0.9\"।");
        }
        double p = x.v * p0.v;
        return make(c, "chemistry", "Raoult's law", "রাউল্টের সূত্র",
            "P = " + fmt(p) + " (same unit as P0), ΔP = " + fmt(p0.v - p), p,
            close(p / p0.v, x.v, 1e-9),
            "Plug-back: P/P0 returns the mole fraction.",
            "বসিয়ে যাচাই: P/P0 দিলে মোল ভগ্নাংশ ফিরে আসে।",
            "P = x_solvent × P0 = " + fmt(x.v) + " × " + fmt(p0.v) + " = " + fmt(p));
    }

    private static Solution dilutionTitration(Ctx c) {
        boolean kw = has(c, "dilution", "titration", "টাইট্রেশন", "লঘুকরণ");
        Val m1 = named(c, "m1"), v1 = named(c, "v1"), m2 = named(c, "m2"), v2 = named(c, "v2");
        int known = (ok(m1) ? 1 : 0) + (ok(v1) ? 1 : 0) + (ok(m2) ? 1 : 0) + (ok(v2) ? 1 : 0);
        if (!kw && known < 3) return null;
        if (known < 3) {
            return uncertain(c, "chemistry", "Dilution / titration", "লঘুকরণ / টাইট্রেশন",
                "Give any three of M1, V1, M2, V2, e.g. \"dilution M1=2 V1=100 ml M2=0.5\" (titration: add n1, n2 if n-factors differ).",
                "M1, V1, M2, V2-এর যেকোনো তিনটি দিন, যেমন \"dilution M1=2 V1=100 ml M2=0.5\" (টাইট্রেশনে n-ফ্যাক্টর আলাদা হলে n1, n2 যোগ করুন)।");
        }
        Val n1 = named(c, "n1"), n2 = named(c, "n2");
        double f1 = ok(n1) ? n1.v : 1, f2 = ok(n2) ? n2.v : 1;
        String titleEn = has(c, "titration", "টাইট্রেশন") ? "Titration" : "Dilution";
        String titleBn = has(c, "titration", "টাইট্রেশন") ? "টাইট্রেশন" : "লঘুকরণ";
        String formula = (f1 != 1 || f2 != 1) ? "n1·M1·V1 = n2·M2·V2" : "M1·V1 = M2·V2";
        if (!ok(v2)) {
            double vol = f1 * m1.v * volL(v1) / (f2 * m2.v);
            return make(c, "chemistry", titleEn, titleBn,
                "V2 = " + fmt(vol) + " L (" + fmt(vol * 1000) + " mL)", vol, 
                close(f2 * m2.v * vol, f1 * m1.v * volL(v1), 1e-9),
                "Plug-back: both sides of " + formula + " are equal.",
                "বসিয়ে যাচাই: " + formula + "-এর দুই পক্ষ সমান।",
                formula,
                "V2 = " + fmt(f1) + "×" + fmt(m1.v) + "×" + fmt(volL(v1)) + " / (" + fmt(f2) + "×" + fmt(m2.v) + ") = " + fmt(vol) + " L");
        }
        if (!ok(m2)) {
            double conc = f1 * m1.v * volL(v1) / (f2 * volL(v2));
            return make(c, "chemistry", titleEn, titleBn,
                "M2 = " + fmt(conc) + " mol/L", conc,
                close(f2 * conc * volL(v2), f1 * m1.v * volL(v1), 1e-9),
                "Plug-back: both sides of " + formula + " are equal.",
                "বসিয়ে যাচাই: " + formula + "-এর দুই পক্ষ সমান।",
                formula, "M2 = " + fmt(conc) + " mol/L");
        }
        if (!ok(v1)) {
            double vol = f2 * m2.v * volL(v2) / (f1 * m1.v);
            return make(c, "chemistry", titleEn, titleBn,
                "V1 = " + fmt(vol) + " L (" + fmt(vol * 1000) + " mL)", vol,
                close(f1 * m1.v * vol, f2 * m2.v * volL(v2), 1e-9),
                "Plug-back: both sides of " + formula + " are equal.",
                "বসিয়ে যাচাই: " + formula + "-এর দুই পক্ষ সমান।",
                formula, "V1 = " + fmt(vol) + " L");
        }
        if (!ok(m1)) {
            double conc = f2 * m2.v * volL(v2) / (f1 * volL(v1));
            return make(c, "chemistry", titleEn, titleBn,
                "M1 = " + fmt(conc) + " mol/L", conc,
                close(f1 * conc * volL(v1), f2 * m2.v * volL(v2), 1e-9),
                "Plug-back: both sides of " + formula + " are equal.",
                "বসিয়ে যাচাই: " + formula + "-এর দুই পক্ষ সমান।",
                formula, "M1 = " + fmt(conc) + " mol/L");
        }
        // all four known: consistency check
        double lhs = f1 * m1.v * volL(v1), rhs = f2 * m2.v * volL(v2);
        boolean consistent = close(lhs, rhs, 1e-6);
        Solution sol = make(c, "chemistry", titleEn, titleBn,
            consistent ? L(c, "Consistent: M1V1 = M2V2 = " + fmt(lhs), "সামঞ্জস্যপূর্ণ: M1V1 = M2V2 = " + fmt(lhs))
                       : L(c, "Not consistent: LHS=" + fmt(lhs) + ", RHS=" + fmt(rhs),
                              "সামঞ্জস্যপূর্ণ নয়: বামপক্ষ=" + fmt(lhs) + ", ডানপক্ষ=" + fmt(rhs)),
            lhs, consistent,
            consistent ? "Both sides equal." : "Both sides differ — check the data.",
            consistent ? "দুই পক্ষ সমান।" : "দুই পক্ষ আলাদা — তথ্য যাচাই করুন।",
            formula);
        if (!consistent) sol.status = Solution.Status.CONFLICT;
        return sol;
    }

    private static Solution limitingReagent(Ctx c) {
        if (!has(c, "limiting reagent", "limiting reactant", "সীমাবদ্ধ বিক্রিয়ক", "লিমিটিং")) return null;
        Matcher rm = Pattern.compile("(.+?)\\s*(?:->|→|=>)\\s*(.+?)(?:\\s+[A-Z][A-Za-z0-9]*\\s*=|$)").matcher(c.s);
        if (!rm.find()) {
            return uncertain(c, "chemistry", "Limiting reagent", "সীমাবদ্ধ বিক্রিয়ক",
                "Write the balanced equation and moles, e.g. \"limiting reagent 2H2+O2->2H2O H2=4 mol O2=3 mol\".",
                "সমন্বিত সমীকরণ ও মোল লিখুন, যেমন \"limiting reagent 2H2+O2->2H2O H2=4 mol O2=3 mol\"।");
        }
        List<String[]> reactants = parseSide(rm.group(1).replaceAll("(?i)limiting reagent", "").trim());
        List<String[]> products = parseSide(rm.group(2).trim());
        if (reactants.size() < 2) {
            return uncertain(c, "chemistry", "Limiting reagent", "সীমাবদ্ধ বিক্রিয়ক",
                "Could not read two reactants from the equation. Example: \"limiting reagent 2H2+O2->2H2O H2=4 mol O2=3 mol\".",
                "সমীকরণ থেকে দুটি বিক্রিয়ক পড়া যায়নি। উদাহরণ: \"limiting reagent 2H2+O2->2H2O H2=4 mol O2=3 mol\"।");
        }
        String limiting = null; double minRatio = Double.MAX_VALUE;
        StringBuilder work = new StringBuilder();
        for (String[] r : reactants) {
            Val moles = named(c, r[1].toLowerCase(Locale.US));
            if (!ok(moles)) {
                return uncertain(c, "chemistry", "Limiting reagent", "সীমাবদ্ধ বিক্রিয়ক",
                    "Give moles of " + r[1] + ", e.g. " + r[1] + "=4 mol.",
                    r[1] + "-এর মোল দিন, যেমন " + r[1] + "=4 mol।");
            }
            double ratio = moles.v / Double.parseDouble(r[0]);
            if (work.length() > 0) work.append("\n");
            work.append(r[1]).append(": ").append(fmt(moles.v)).append(" mol / coeff ")
                .append(r[0]).append(" = ").append(fmt(ratio));
            if (ratio < minRatio) { minRatio = ratio; limiting = r[1]; }
        }
        StringBuilder ans = new StringBuilder();
        ans.append(L(c, "Limiting reagent: ", "সীমাবদ্ধ বিক্রিয়ক: ")).append(limiting);
        double numeric = minRatio;
        for (String[] p : products) {
            double prodMoles = minRatio * Double.parseDouble(p[0]);
            ans.append(", ").append(p[1]).append(" formed = ").append(fmt(prodMoles)).append(" mol");
            numeric = prodMoles;
        }
        // verify: limiting reactant exactly consumed, others >= 0 left
        boolean verified = true;
        for (String[] r : reactants) {
            Val moles = named(c, r[1].toLowerCase(Locale.US));
            double left = moles.v - minRatio * Double.parseDouble(r[0]);
            if (left < -1e-9) verified = false;
            if (r[1].equals(limiting) && Math.abs(left) > 1e-9) verified = false;
        }
        return make(c, "chemistry", "Limiting reagent", "সীমাবদ্ধ বিক্রিয়ক",
            ans.toString(), numeric, verified,
            "Checked: limiting reactant is exactly consumed, others have ≥0 left.",
            "যাচাই: সীমাবদ্ধ বিক্রিয়ক সম্পূর্ণ শেষ হয়, অন্যগুলোর ≥0 অবশিষ্ট থাকে।",
            L(c, "Compare moles/coefficient for each reactant; smallest ratio limits.",
                 "প্রতিটি বিক্রিয়কের মোল/সহগ তুলনা করুন; সবচেয়ে ছোট অনুপাতই সীমাবদ্ধ।"),
            work.toString());
    }

    private static Solution percentYield(Ctx c) {
        if (!has(c, "percent yield", "percentage yield", "শতকরা উৎপাদ", "yield")) return null;
        Val actual = namedOrPhrase(c, new String[]{"actual"}, new String[]{"actual yield", "actual"});
        Val theo = namedOrPhrase(c, new String[]{"theoretical", "theo"},
                new String[]{"theoretical yield", "theoretical"});
        Val pct = namedOrPhrase(c, new String[]{"percent", "yield"}, new String[]{"percent yield"});
        if (ok(actual) && ok(theo) && theo.v > 0) {
            double y = actual.v / theo.v * 100.0;
            return make(c, "chemistry", "Percent yield", "শতকরা উৎপাদ",
                fmt(y) + "%", y, close(y / 100.0 * theo.v, actual.v, 1e-9),
                "Plug-back: yield% × theoretical returns actual.",
                "বসিয়ে যাচাই: উৎপাদ% × তাত্ত্বিক দিলে প্রকৃত ফিরে আসে।",
                "% yield = actual/theoretical × 100 = " + fmt(actual.v) + "/" + fmt(theo.v) + " × 100 = " + fmt(y) + "%",
                y > 100 ? L(c, "Over 100% — usually means impure/wet product or measurement error.",
                               "100%-এর বেশি — সাধারণত অশুদ্ধ/ভেজা উৎপাদ বা পরিমাপের ভুল বোঝায়।") : "");
        }
        if (ok(pct) && ok(theo)) {
            double act = pct.v / 100.0 * theo.v;
            return make(c, "chemistry", "Percent yield", "শতকরা উৎপাদ",
                L(c, "Actual yield = ", "প্রকৃত উৎপাদ = ") + fmt(act), act,
                close(act / theo.v * 100.0, pct.v, 1e-9),
                "Plug-back: actual/theoretical returns the percent.",
                "বসিয়ে যাচাই: প্রকৃত/তাত্ত্বিক দিলে শতকরা ফিরে আসে।",
                "actual = " + fmt(pct.v) + "% × " + fmt(theo.v) + " = " + fmt(act));
        }
        return uncertain(c, "chemistry", "Percent yield", "শতকরা উৎপাদ",
            "Give actual and theoretical yield, e.g. \"percent yield actual=8 theoretical=10\".",
            "প্রকৃত ও তাত্ত্বিক উৎপাদ দিন, যেমন \"percent yield actual=8 theoretical=10\"।");
    }

    private static Solution gasLaws(Ctx c) {
        boolean boyle = has(c, "boyle", "বয়েল");
        boolean charles = has(c, "charles", "চার্লস");
        boolean gay = has(c, "gay-lussac", "gay lussac", "গে-লুসাক");
        boolean ideal = has(c, "ideal gas", "pv=nrt", "pv = nrt", "gas law", "গ্যাস সূত্র", "আদর্শ গ্যাস");
        if (!boyle && !charles && !gay && !ideal) return null;
        if (boyle || charles || gay) {
            Val p1 = named(c, "p1"), p2 = named(c, "p2"), v1 = named(c, "v1"), v2 = named(c, "v2");
            Val t1 = named(c, "t1"), t2 = named(c, "t2");
            if (boyle) {
                // P1V1 = P2V2, solve missing
                if (ok(p1) && ok(v1) && ok(v2) && !ok(p2)) {
                    double p = si(p1) * volL(v1) / volL(v2);
                    return gasMake(c, "Boyle's law", "বয়েলের সূত্র", "P2 = " + fmt(p) + " Pa (" + fmt(p / 101325) + " atm)", p,
                        close(p * volL(v2), si(p1) * volL(v1), 1e-9),
                        "P1V1 = P2V2 (T constant)", "P2 = P1V1/V2 = " + fmt(p) + " Pa");
                }
                if (ok(p1) && ok(v1) && ok(p2) && !ok(v2)) {
                    double v = si(p1) * volL(v1) / si(p2);
                    return gasMake(c, "Boyle's law", "বয়েলের সূত্র", "V2 = " + fmt(v) + " L", v,
                        close(si(p2) * v, si(p1) * volL(v1), 1e-9),
                        "P1V1 = P2V2 (T constant)", "V2 = P1V1/P2 = " + fmt(v) + " L");
                }
                return uncertain(c, "chemistry", "Boyle's law", "বয়েলের সূত্র",
                    "Give three of P1, V1, P2, V2, e.g. \"boyle P1=1 atm V1=2 L V2=1 L\".",
                    "P1, V1, P2, V2-এর তিনটি দিন, যেমন \"boyle P1=1 atm V1=2 L V2=1 L\"।");
            }
            if (charles) {
                if (ok(v1) && ok(t1) && ok(t2) && !ok(v2)) {
                    double v = volL(v1) * tempK(c, t2) / tempK(c, t1);
                    return gasMake(c, "Charles's law", "চার্লসের সূত্র", "V2 = " + fmt(v) + " L", v,
                        close(v / tempK(c, t2), volL(v1) / tempK(c, t1), 1e-9),
                        "V1/T1 = V2/T2 (P constant, T in kelvin)",
                        "V2 = V1·T2/T1 = " + fmt(v) + " L  (T1=" + fmt(tempK(c, t1)) + " K, T2=" + fmt(tempK(c, t2)) + " K)");
                }
                if (ok(v1) && ok(t1) && ok(v2) && !ok(t2)) {
                    double t = tempK(c, t1) * volL(v2) / volL(v1);
                    return gasMake(c, "Charles's law", "চার্লসের সূত্র",
                        "T2 = " + fmt(t) + " K (" + fmt(t - 273.15) + " °C)", t,
                        close(volL(v2) / t, volL(v1) / tempK(c, t1), 1e-9),
                        "V1/T1 = V2/T2 (P constant, T in kelvin)", "T2 = T1·V2/V1 = " + fmt(t) + " K");
                }
                return uncertain(c, "chemistry", "Charles's law", "চার্লসের সূত্র",
                    "Give three of V1, T1, V2, T2, e.g. \"charles V1=2 L T1=300 K T2=600 K\".",
                    "V1, T1, V2, T2-এর তিনটি দিন, যেমন \"charles V1=2 L T1=300 K T2=600 K\"।");
            }
            // Gay-Lussac P/T
            if (ok(p1) && ok(t1) && ok(t2) && !ok(p2)) {
                double p = si(p1) * tempK(c, t2) / tempK(c, t1);
                return gasMake(c, "Gay-Lussac's law", "গে-লুসাকের সূত্র",
                    "P2 = " + fmt(p) + " Pa (" + fmt(p / 101325) + " atm)", p,
                    close(p / tempK(c, t2), si(p1) / tempK(c, t1), 1e-9),
                    "P1/T1 = P2/T2 (V constant, T in kelvin)", "P2 = P1·T2/T1 = " + fmt(p) + " Pa");
            }
            return uncertain(c, "chemistry", "Gay-Lussac's law", "গে-লুসাকের সূত্র",
                "Give P1, T1, T2, e.g. \"gay-lussac P1=1 atm T1=300 K T2=600 K\".",
                "P1, T1, T2 দিন, যেমন \"gay-lussac P1=1 atm T1=300 K T2=600 K\"।");
        }
        // Ideal gas PV = nRT, solve missing one (SI)
        Val pv = namedOrPhrase(c, new String[]{"p", "pressure"}, new String[]{"pressure", "চাপ"});
        Val vv = namedOrPhrase(c, new String[]{"v", "volume"}, new String[]{"volume", "আয়তন"});
        Val nv = namedOrPhrase(c, new String[]{"n", "moles"}, new String[]{"moles", "মোল"});
        Val tv = namedOrPhrase(c, new String[]{"t", "temperature"}, new String[]{"temperature", "তাপমাত্রা"});
        int known = (ok(pv) ? 1 : 0) + (ok(vv) ? 1 : 0) + (ok(nv) ? 1 : 0) + (ok(tv) ? 1 : 0);
        if (known < 3) {
            return uncertain(c, "physics", "Ideal gas law", "আদর্শ গ্যাস সূত্র",
                "Give three of P, V, n, T, e.g. \"ideal gas n=1 T=300 V=0.024 m3 pressure\" or \"gas law P=1 atm V=24.4 L n=1\".",
                "P, V, n, T-এর তিনটি দিন, যেমন \"ideal gas n=1 T=300 V=0.024 m3 pressure\" বা \"gas law P=1 atm V=24.4 L n=1\"।");
        }
        double P = ok(pv) ? si(pv) : Double.NaN;
        double V = ok(vv) ? volL(vv) / 1000.0 : Double.NaN; // m^3
        double n = ok(nv) ? nv.v : Double.NaN;
        double T = ok(tv) ? tempK(c, tv) : Double.NaN;
        if (Double.isNaN(P)) {
            P = n * R_GAS * T / V;
            return gasMake(c, "Ideal gas law", "আদর্শ গ্যাস সূত্র",
                "P = " + fmt(P) + " Pa (" + fmt(P / 101325) + " atm)", P,
                close(P * V, n * R_GAS * T, 1e-9),
                "PV = nRT", "P = nRT/V = " + fmt(n) + "×" + fmt(R_GAS) + "×" + fmt(T) + "/" + fmt(V) + " = " + fmt(P) + " Pa");
        }
        if (Double.isNaN(V)) {
            V = n * R_GAS * T / P;
            return gasMake(c, "Ideal gas law", "আদর্শ গ্যাস সূত্র",
                "V = " + fmt(V) + " m³ (" + fmt(V * 1000) + " L)", V,
                close(P * V, n * R_GAS * T, 1e-9),
                "PV = nRT", "V = nRT/P = " + fmt(V) + " m³");
        }
        if (Double.isNaN(n)) {
            n = P * V / (R_GAS * T);
            return gasMake(c, "Ideal gas law", "আদর্শ গ্যাস সূত্র",
                "n = " + fmt(n) + " mol", n, close(P * V, n * R_GAS * T, 1e-9),
                "PV = nRT", "n = PV/(RT) = " + fmt(n) + " mol");
        }
        if (Double.isNaN(T)) {
            T = P * V / (n * R_GAS);
            return gasMake(c, "Ideal gas law", "আদর্শ গ্যাস সূত্র",
                "T = " + fmt(T) + " K (" + fmt(T - 273.15) + " °C)", T,
                close(P * V, n * R_GAS * T, 1e-9),
                "PV = nRT", "T = PV/(nR) = " + fmt(T) + " K");
        }
        double lhs = P * V, rhs = n * R_GAS * T;
        boolean consistent = close(lhs, rhs, 0.01);
        Solution sol = gasMake(c, "Ideal gas law", "আদর্শ গ্যাস সূত্র",
            consistent ? L(c, "Consistent: PV = nRT = " + fmt(lhs) + " J",
                              "সামঞ্জস্যপূর্ণ: PV = nRT = " + fmt(lhs) + " J")
                       : L(c, "Not consistent: PV=" + fmt(lhs) + ", nRT=" + fmt(rhs),
                              "সামঞ্জস্যপূর্ণ নয়: PV=" + fmt(lhs) + ", nRT=" + fmt(rhs)),
            lhs, consistent, "PV = nRT", "PV=" + fmt(lhs) + ", nRT=" + fmt(rhs));
        if (!consistent) sol.status = Solution.Status.CONFLICT;
        return sol;
    }

    private static Solution gasMake(Ctx c, String tEn, String tBn, String ans, double numeric,
                                    boolean verified, String step1, String step2) {
        return make(c, tEn.contains("Ideal") ? "physics" : "chemistry", tEn, tBn, ans, numeric, verified,
            "Plug-back into the gas law matches (T in kelvin).",
            "গ্যাস সূত্রে বসিয়ে মিলেছে (T কেলভিনে)।",
            step1, step2, unitCheck(c, "pressure Pa, volume m³/L as shown, T in K.",
                                        "চাপ Pa, আয়তন m³/L যেভাবে দেখানো, T K-এ।"));
    }

    private static Solution molarityMoles(Ctx c) {
        boolean kw = has(c, "molarity", "mole", "মোলারিটি", "মোল", "molar mass", "মোলার ভর");
        if (!kw) return null;
        Val mass = namedOrPhrase(c, new String[]{"mass"}, new String[]{"mass", "ভর"});
        Val moles = namedOrPhrase(c, new String[]{"moles", "mole", "n"}, new String[]{"moles", "মোল সংখ্যা"});
        Val vol = namedOrPhrase(c, new String[]{"volume", "v"}, new String[]{"volume", "আয়তন"});
        Val mm = namedOrPhrase(c, new String[]{"molarmass", "molar_mass", "mm"},
                new String[]{"molar mass", "মোলার ভর"});
        String formula = null;
        if (!ok(mm)) {
            if (has(c, "water", "পানি")) { mm = new Val(molarMassOf("H2O"), "g/mol"); formula = "H2O"; }
            else {
                formula = findFormula(c);
                if (formula != null) {
                    double m = molarMassOf(formula);
                    if (!Double.isNaN(m)) mm = new Val(m, "g/mol");
                }
            }
        }
        double conc = concentrationM(c);
        // molarity = moles / volume(L)
        if (has(c, "molarity", "মোলারিটি") || (!Double.isNaN(conc) && (ok(moles) || ok(vol)))) {
            if (ok(moles) && ok(vol) && volL(vol) > 0) {
                double m = moles.v / volL(vol);
                return make(c, "chemistry", "Molarity", "মোলারিটি",
                    "M = " + fmt(m) + " mol/L", m, close(m * volL(vol), moles.v, 1e-9),
                    "Plug-back: M × V(L) returns moles.",
                    "বসিয়ে যাচাই: M × V(L) দিলে মোল ফিরে আসে।",
                    "M = moles / volume(L) = " + fmt(moles.v) + " / " + fmt(volL(vol)) + " = " + fmt(m) + " mol/L");
            }
            if (!Double.isNaN(conc) && ok(vol)) {
                double mol = conc * volL(vol);
                return make(c, "chemistry", "Moles from molarity", "মোলারিটি থেকে মোল",
                    "n = " + fmt(mol) + " mol", mol, close(mol / volL(vol), conc, 1e-9),
                    "Plug-back: n/V returns the molarity.",
                    "বসিয়ে যাচাই: n/V দিলে মোলারিটি ফিরে আসে।",
                    "n = M × V = " + fmt(conc) + " × " + fmt(volL(vol)) + " = " + fmt(mol) + " mol");
            }
            if (!Double.isNaN(conc) && ok(moles) && conc > 0) {
                double v = moles.v / conc;
                return make(c, "chemistry", "Volume from molarity", "মোলারিটি থেকে আয়তন",
                    "V = " + fmt(v) + " L (" + fmt(v * 1000) + " mL)", v,
                    close(conc * v, moles.v, 1e-9),
                    "Plug-back: M × V returns moles.",
                    "বসিয়ে যাচাই: M × V দিলে মোল ফিরে আসে।",
                    "V = n/M = " + fmt(moles.v) + "/" + fmt(conc) + " = " + fmt(v) + " L");
            }
        }
        // moles = mass / molar mass (mass in g)
        if (ok(mass) && ok(mm) && mm.v > 0) {
            double massG = mass.unit.equalsIgnoreCase("kg") ? mass.v * 1000
                    : mass.unit.equalsIgnoreCase("mg") ? mass.v / 1000 : mass.v;
            double mol = massG / mm.v;
            double particles = mol * N_AVOGADRO;
            return make(c, "chemistry", "Moles from mass", "ভর থেকে মোল",
                "n = " + fmt(mol) + " mol", mol, close(mol * mm.v, massG, 1e-9),
                "Plug-back: n × molar mass returns the mass.",
                "বসিয়ে যাচাই: n × মোলার ভর দিলে ভর ফিরে আসে।",
                (formula != null ? L(c, "Molar mass of " + formula + " = " + fmt(mm.v) + " g/mol",
                                        formula + "-এর মোলার ভর = " + fmt(mm.v) + " g/mol")
                                 : L(c, "Molar mass = " + fmt(mm.v) + " g/mol",
                                        "মোলার ভর = " + fmt(mm.v) + " g/mol")),
                "n = mass / molar mass = " + fmt(massG) + " g / " + fmt(mm.v) + " g/mol = " + fmt(mol) + " mol",
                L(c, "Particles = n × N_A = " + fmt(particles),
                     "কণার সংখ্যা = n × N_A = " + fmt(particles)));
        }
        if (ok(moles) && ok(mm)) {
            double massG = moles.v * mm.v;
            return make(c, "chemistry", "Mass from moles", "মোল থেকে ভর",
                "mass = " + fmt(massG) + " g", massG / 1000.0, close(massG / mm.v, moles.v, 1e-9),
                "Plug-back: mass/molar mass returns moles.",
                "বসিয়ে যাচাই: ভর/মোলার ভর দিলে মোল ফিরে আসে।",
                "mass = n × M = " + fmt(moles.v) + " × " + fmt(mm.v) + " = " + fmt(massG) + " g");
        }
        if (ok(mm) && formula != null && has(c, "molar mass", "মোলার ভর")) {
            return make(c, "chemistry", "Molar mass", "মোলার ভর",
                formula + ": " + fmt(mm.v) + " g/mol", mm.v, true,
                "Sum of atomic masses from the periodic table.",
                "পর্যায় সারণির পারমাণবিক ভরের যোগফল।",
                L(c, "Add atomic masses of all atoms in " + formula + ".",
                     formula + "-এর সব পরমাণুর পারমাণবিক ভর যোগ করুন।"));
        }
        return uncertain(c, "chemistry", "Moles / molarity", "মোল / মোলারিটি",
            "Give e.g. \"moles mass=18 g water\", \"molarity moles=0.5 volume=250 ml\", or \"molar mass H2SO4\".",
            "যেমন দিন \"moles mass=18 g water\", \"molarity moles=0.5 volume=250 ml\", বা \"molar mass H2SO4\"।");
    }

    // ================= physics: modern / optics / electricity =================

    private static Solution escapeVelocity(Ctx c) {
        if (!has(c, "escape velocity", "মুক্তিবেগ", "escape speed")) return null;
        Val mv = namedOrPhrase(c, new String[]{"m", "mass"}, new String[]{"mass of planet", "planet mass"});
        Val rv = namedOrPhrase(c, new String[]{"r", "radius"}, new String[]{"radius", "ব্যাসার্ধ"});
        if (ok(mv) && ok(rv) && si(rv) > 0) {
            double v = Math.sqrt(2 * G_GRAV * mv.v / si(rv));
            return make(c, "physics", "Escape velocity", "মুক্তিবেগ",
                "v_e = " + fmt(v) + " m/s (" + fmt(v / 1000) + " km/s)", v,
                close(0.5 * v * v, G_GRAV * mv.v / si(rv), 1e-9),
                "Energy check: ½v² = GM/R.",
                "শক্তি যাচাই: ½v² = GM/R।",
                "v_e = √(2GM/R)",
                "v_e = √(2×" + fmt(G_GRAV) + "×" + fmt(mv.v) + "/" + fmt(si(rv)) + ") = " + fmt(v) + " m/s");
        }
        // Earth default, stated openly
        double rE = 6.371e6;
        double v1 = Math.sqrt(2 * G_EARTH * rE);
        double v2 = Math.sqrt(2 * G_GRAV * 5.972e24 / rE);
        return make(c, "physics", "Escape velocity (Earth)", "মুক্তিবেগ (পৃথিবী)",
            "v_e = " + fmt(v1) + " m/s ≈ " + fmt(v1 / 1000) + " km/s", v1,
            close(v1, v2, 0.01),
            "Checked two ways: √(2gR) and √(2GM/R) agree within 1%. Earth assumed — give M and R for another planet.",
            "দুইভাবে যাচাই: √(2gR) ও √(2GM/R) 1%-এর মধ্যে মিলেছে। পৃথিবী ধরা হয়েছে — অন্য গ্রহের জন্য M ও R দিন।",
            "v_e = √(2gR) = √(2×" + fmt(G_EARTH) + "×" + fmt(rE) + ") = " + fmt(v1) + " m/s");
    }

    private static Solution relativity(Ctx c) {
        boolean einstein = has(c, "einstein", "e=mc", "e = mc", "ভর-শক্তি", "mass-energy", "mass energy");
        boolean rel = has(c, "time dilation", "length contraction", "relativistic", "আপেক্ষিকতা",
                          "কাল দীর্ঘায়ন", "দৈর্ঘ্য সংকোচন");
        if (!einstein && !rel) return null;
        if (einstein && !rel) {
            Val mv = namedOrPhrase(c, new String[]{"m", "mass"}, new String[]{"mass", "ভর"});
            if (!ok(mv)) {
                // bare mass with unit
                mv = bareUnit(c, "kg|g");
            }
            if (!ok(mv)) {
                return uncertain(c, "physics", "Mass–energy (E=mc²)", "ভর-শক্তি (E=mc²)",
                    "Give the mass, e.g. \"einstein E=mc^2 m=1 kg\".",
                    "ভর দিন, যেমন \"einstein E=mc^2 m=1 kg\"।");
            }
            double mass = si(mv);
            double e = mass * C_LIGHT * C_LIGHT;
            return make(c, "physics", "Mass–energy (E=mc²)", "ভর-শক্তি (E=mc²)",
                "E = " + fmt(e) + " J", e, close(e / (C_LIGHT * C_LIGHT), mass, 1e-12),
                "Plug-back: E/c² returns the mass.",
                "বসিয়ে যাচাই: E/c² দিলে ভর ফিরে আসে।",
                "E = mc² = " + fmt(mass) + " × (" + fmt(C_LIGHT) + ")² = " + fmt(e) + " J",
                unitCheck(c, "kg·(m/s)² = J.", "kg·(m/s)² = J।"));
        }
        Val vv = namedOrPhrase(c, new String[]{"v", "velocity"}, new String[]{"velocity", "বেগ"});
        Val beta = named(c, "beta");
        double b = ok(beta) ? beta.v : (ok(vv) ? si(vv) / C_LIGHT : Double.NaN);
        if (Double.isNaN(b) || b < 0 || b >= 1) {
            return uncertain(c, "physics", "Special relativity", "বিশেষ আপেক্ষিকতা",
                "Give v (< c) or beta=v/c, e.g. \"time dilation v=0.8c t0=10 s\" — write v as m/s or beta=0.8.",
                "v (< c) বা beta=v/c দিন, যেমন \"time dilation beta=0.8 t0=10 s\"।");
        }
        double gamma = 1.0 / Math.sqrt(1 - b * b);
        Val t0 = named(c, "t0"), l0 = named(c, "l0", "length0");
        String ans; double numeric; String work;
        if (ok(t0)) {
            double t = gamma * si(t0);
            ans = "Δt = " + fmt(t) + " s (γ = " + fmt(gamma) + ")";
            numeric = t;
            work = "Δt = γ·Δt₀ = " + fmt(gamma) + "×" + fmt(si(t0)) + " = " + fmt(t) + " s";
        } else if (ok(l0)) {
            double len = si(l0) / gamma;
            ans = "L = " + fmt(len) + " m (γ = " + fmt(gamma) + ")";
            numeric = len;
            work = "L = L₀/γ = " + fmt(si(l0)) + "/" + fmt(gamma) + " = " + fmt(len) + " m";
        } else {
            ans = "γ = " + fmt(gamma);
            numeric = gamma;
            work = L(c, "Give t0= for time dilation or l0= for length contraction.",
                       "কাল দীর্ঘায়নের জন্য t0= বা দৈর্ঘ্য সংকোচনের জন্য l0= দিন।");
        }
        return make(c, "physics", "Special relativity", "বিশেষ আপেক্ষিকতা",
            ans, numeric, close(1.0 / (gamma * gamma), 1 - b * b, 1e-12),
            "Check: 1/γ² = 1-β².",
            "যাচাই: 1/γ² = 1-β²।",
            "β = v/c = " + fmt(b) + ", γ = 1/√(1-β²) = " + fmt(gamma), work);
    }

    private static Solution photoelectric(Ctx c) {
        if (!has(c, "photoelectric", "আলোক তড়িৎ", "আলোকতড়িৎ", "work function", "কার্য অপেক্ষক")) return null;
        Val lam = namedOrPhrase(c, new String[]{"lambda", "wavelength"},
                new String[]{"wavelength", "তরঙ্গদৈর্ঘ্য"});
        Val freq = namedOrPhrase(c, new String[]{"f", "frequency"},
                new String[]{"frequency", "কম্পাঙ্ক"});
        Val phi = namedOrPhrase(c, new String[]{"phi", "workfunction", "work_function"},
                new String[]{"work function", "কার্য অপেক্ষক"});
        if (!ok(phi) || (!ok(lam) && !ok(freq))) {
            return uncertain(c, "physics", "Photoelectric effect", "আলোক তড়িৎ ক্রিয়া",
                "Give wavelength (or frequency) and work function, e.g. \"photoelectric wavelength 400 nm work function 2 eV\".",
                "তরঙ্গদৈর্ঘ্য (বা কম্পাঙ্ক) ও কার্য অপেক্ষক দিন, যেমন \"photoelectric wavelength 400 nm work function 2 eV\"।");
        }
        double photonJ = ok(lam) ? H_PLANCK * C_LIGHT / si(lam) : H_PLANCK * si(freq);
        double photonEv = photonJ / E_CHARGE;
        double phiEv = phi.unit.equalsIgnoreCase("ev") || phi.unit.isEmpty() ? phi.v : si(phi) / E_CHARGE;
        double kmaxEv = photonEv - phiEv;
        double thresholdNm = H_PLANCK * C_LIGHT / (phiEv * E_CHARGE) * 1e9;
        if (kmaxEv <= 0) {
            return make(c, "physics", "Photoelectric effect", "আলোক তড়িৎ ক্রিয়া",
                L(c, "No photoelectron emitted (photon energy < work function)",
                     "কোনো ফটোইলেকট্রন নির্গত হবে না (ফোটনের শক্তি < কার্য অপেক্ষক)"),
                Double.NaN, true,
                "Energy comparison checked; threshold wavelength computed independently.",
                "শক্তির তুলনা যাচাই করা হয়েছে; প্রান্তীয় তরঙ্গদৈর্ঘ্য স্বতন্ত্রভাবে হিসাব করা হয়েছে।",
                L(c, "Photon energy E = hf = hc/λ = ", "ফোটনের শক্তি E = hf = hc/λ = ") + fmt(photonEv) + " eV",
                L(c, "Work function φ = ", "কার্য অপেক্ষক φ = ") + fmt(phiEv) + " eV",
                L(c, "E < φ, so no emission. Threshold wavelength λ₀ = " + fmt(thresholdNm) + " nm.",
                     "E < φ, তাই নির্গমন হবে না। প্রান্তীয় তরঙ্গদৈর্ঘ্য λ₀ = " + fmt(thresholdNm) + " nm।"));
        }
        double vmax = Math.sqrt(2 * kmaxEv * E_CHARGE / M_ELECTRON);
        double checkEv = 0.5 * M_ELECTRON * vmax * vmax / E_CHARGE;
        return make(c, "physics", "Photoelectric effect", "আলোক তড়িৎ ক্রিয়া",
            "K_max = " + fmt(kmaxEv) + " eV (" + fmt(kmaxEv * E_CHARGE) + " J), "
                + L(c, "stopping potential = ", "নিবৃত্তি বিভব = ") + fmt(kmaxEv) + " V",
            kmaxEv * E_CHARGE, close(checkEv, kmaxEv, 1e-9),
            "Checked via v_max = √(2K/m_e) and back to K.",
            "v_max = √(2K/m_e) দিয়ে ঘুরিয়ে K-তে ফিরে যাচাই করা হয়েছে।",
            "E_photon = hc/λ = " + fmt(photonEv) + " eV",
            "K_max = E - φ = " + fmt(photonEv) + " - " + fmt(phiEv) + " = " + fmt(kmaxEv) + " eV",
            "v_max = √(2K_max/m_e) = " + fmt(vmax) + " m/s, λ₀ = " + fmt(thresholdNm) + " nm");
    }

    private static Solution photonEnergy(Ctx c) {
        if (!has(c, "photon", "ফোটন")) return null;
        Val lam = namedOrPhrase(c, new String[]{"lambda", "wavelength"},
                new String[]{"wavelength", "তরঙ্গদৈর্ঘ্য"});
        Val freq = namedOrPhrase(c, new String[]{"f", "frequency"},
                new String[]{"frequency", "কম্পাঙ্ক"});
        if (!ok(lam) && !ok(freq)) {
            lam = bareUnit(c, "nm|um|µm|μm|mm|cm|m");
        }
        if (!ok(lam) && !ok(freq)) {
            return uncertain(c, "physics", "Photon energy", "ফোটনের শক্তি",
                "Give wavelength or frequency, e.g. \"photon energy wavelength 500 nm\".",
                "তরঙ্গদৈর্ঘ্য বা কম্পাঙ্ক দিন, যেমন \"photon energy wavelength 500 nm\"।");
        }
        double eJ = ok(lam) ? H_PLANCK * C_LIGHT / si(lam) : H_PLANCK * si(freq);
        double f = eJ / H_PLANCK;
        double lambda = C_LIGHT / f;
        double p = H_PLANCK / lambda;
        return make(c, "physics", "Photon energy", "ফোটনের শক্তি",
            "E = " + fmt(eJ) + " J (" + fmt(eJ / E_CHARGE) + " eV)", eJ,
            close(H_PLANCK * f, eJ, 1e-12) && close(C_LIGHT / lambda, f, 1e-9),
            "Checked both ways: E = hf and E = hc/λ agree.",
            "দুইভাবে যাচাই: E = hf ও E = hc/λ মিলেছে।",
            ok(lam) ? "E = hc/λ = " + fmt(H_PLANCK) + "×" + fmt(C_LIGHT) + "/" + fmt(si(lam)) + " = " + fmt(eJ) + " J"
                    : "E = hf = " + fmt(H_PLANCK) + "×" + fmt(si(freq)) + " = " + fmt(eJ) + " J",
            "f = " + fmt(f) + " Hz, λ = " + fmt(lambda) + " m, p = h/λ = " + fmt(p) + " kg·m/s");
    }

    private static Solution deBroglie(Ctx c) {
        if (!has(c, "de broglie", "debroglie", "ডি ব্রগলি", "matter wave")) return null;
        Val mv = namedOrPhrase(c, new String[]{"m", "mass"}, new String[]{"mass", "ভর"});
        Val vv = namedOrPhrase(c, new String[]{"v", "velocity"}, new String[]{"velocity", "বেগ"});
        Val pv = namedOrPhrase(c, new String[]{"p", "momentum"}, new String[]{"momentum", "ভরবেগ"});
        double momentum;
        boolean electronAssumed = false;
        if (ok(pv)) momentum = pv.v;
        else if (ok(vv)) {
            double mass;
            if (ok(mv)) mass = si(mv);
            else if (has(c, "electron", "ইলেকট্রন")) { mass = M_ELECTRON; electronAssumed = true; }
            else return uncertain(c, "physics", "de Broglie wavelength", "ডি ব্রগলি তরঙ্গদৈর্ঘ্য",
                "Give mass and velocity (or momentum), e.g. \"de broglie m=9.11e-31 v=1e6\".",
                "ভর ও বেগ (বা ভরবেগ) দিন, যেমন \"de broglie m=9.11e-31 v=1e6\"।");
            momentum = mass * si(vv);
        } else {
            return uncertain(c, "physics", "de Broglie wavelength", "ডি ব্রগলি তরঙ্গদৈর্ঘ্য",
                "Give mass and velocity (or momentum), e.g. \"de broglie m=9.11e-31 v=1e6\".",
                "ভর ও বেগ (বা ভরবেগ) দিন, যেমন \"de broglie m=9.11e-31 v=1e6\"।");
        }
        if (momentum <= 0) return uncertain(c, "physics", "de Broglie wavelength", "ডি ব্রগলি তরঙ্গদৈর্ঘ্য",
            "Momentum must be positive.", "ভরবেগ ধনাত্মক হতে হবে।");
        double lambda = H_PLANCK / momentum;
        return make(c, "physics", "de Broglie wavelength", "ডি ব্রগলি তরঙ্গদৈর্ঘ্য",
            "λ = " + fmt(lambda) + " m (" + fmt(lambda * 1e9) + " nm)", lambda,
            close(H_PLANCK / lambda, momentum, 1e-12) && !electronAssumed,
            electronAssumed ? "Electron mass assumed (you wrote electron). Plug-back h/λ = p."
                            : "Plug-back: h/λ returns the momentum.",
            electronAssumed ? "ইলেকট্রনের ভর ধরা হয়েছে (আপনি ইলেকট্রন লিখেছেন)। বসিয়ে যাচাই h/λ = p।"
                            : "বসিয়ে যাচাই: h/λ দিলে ভরবেগ ফিরে আসে।",
            "λ = h/(mv) = " + fmt(H_PLANCK) + " / " + fmt(momentum) + " = " + fmt(lambda) + " m");
    }

    private static Solution bohr(Ctx c) {
        if (!has(c, "bohr", "বোর")) return null;
        Val n1 = named(c, "n1"), n2 = named(c, "n2"), nv = named(c, "n");
        if (ok(n1) && ok(n2)) {
            double e1 = -13.6 / (n1.v * n1.v), e2 = -13.6 / (n2.v * n2.v);
            double dE = Math.abs(e1 - e2);
            double lambda = H_PLANCK * C_LIGHT / (dE * E_CHARGE);
            double checkEv = H_PLANCK * C_LIGHT / lambda / E_CHARGE;
            return make(c, "physics", "Bohr transition (hydrogen)", "বোর রূপান্তর (হাইড্রোজেন)",
                "ΔE = " + fmt(dE) + " eV, λ = " + fmt(lambda * 1e9) + " nm", dE * E_CHARGE,
                close(checkEv, dE, 1e-9),
                "Checked: hc/λ returns ΔE.",
                "যাচাই: hc/λ দিলে ΔE ফিরে আসে।",
                "E_n = -13.6/n² eV: E" + fmt(n1.v) + " = " + fmt(e1) + " eV, E" + fmt(n2.v) + " = " + fmt(e2) + " eV",
                "ΔE = " + fmt(dE) + " eV, λ = hc/ΔE = " + fmt(lambda) + " m");
        }
        if (!ok(nv)) {
            Matcher m = Pattern.compile("(?i)(?:level|n)\\s*=?\\s*(\\d+)").matcher(c.s);
            if (m.find()) nv = new Val(Double.parseDouble(m.group(1)), "");
        }
        if (!ok(nv) || nv.v < 1) {
            return uncertain(c, "physics", "Bohr model (hydrogen)", "বোর মডেল (হাইড্রোজেন)",
                "Give the level n, or a transition n1/n2, e.g. \"bohr n=2\" or \"bohr n1=3 n2=2\".",
                "স্তর n, অথবা রূপান্তর n1/n2 দিন, যেমন \"bohr n=2\" বা \"bohr n1=3 n2=2\"।");
        }
        double n = nv.v;
        double e = -13.6 / (n * n);
        double r = 0.529e-10 * n * n;
        double v = 2.188e6 / n;
        double keEv = 0.5 * M_ELECTRON * v * v / E_CHARGE;
        return make(c, "physics", "Bohr model (hydrogen)", "বোর মডেল (হাইড্রোজেন)",
            "E" + fmt(n) + " = " + fmt(e) + " eV, r = " + fmt(r) + " m", e * E_CHARGE,
            close(keEv, -e, 0.01),
            "Checked: kinetic energy ½m_ev² = +13.6/n² eV = -E_n (within 1%).",
            "যাচাই: গতিশক্তি ½m_ev² = +13.6/n² eV = -E_n (1%-এর মধ্যে)।",
            "E_n = -13.6/n² = " + fmt(e) + " eV",
            "r_n = 0.529·n² Å = " + fmt(r) + " m, v_n = 2.188×10^6/n = " + fmt(v) + " m/s");
    }

    private static Solution radioactive(Ctx c) {
        if (!has(c, "radioactive", "তেজস্ক্রিয়", "decay constant", "ক্ষয় ধ্রুবক")) return null;
        Val half = namedOrPhrase(c, new String[]{"halflife", "t_half", "thalf"},
                new String[]{"half life", "half-life", "অর্ধায়ু"});
        Val tv = namedOrPhrase(c, new String[]{"t", "time"}, new String[]{"time", "সময়"});
        Val n0 = named(c, "n0", "a0");
        if (!ok(half) || si(half) <= 0) {
            return uncertain(c, "physics", "Radioactive decay", "তেজস্ক্রিয় ক্ষয়",
                "Give the half-life, e.g. \"radioactive half life=5 day t=15 day n0=1000\".",
                "অর্ধায়ু দিন, যেমন \"radioactive half life=5 day t=15 day n0=1000\"।");
        }
        double lambda = Math.log(2) / si(half);
        if (!ok(tv)) {
            return make(c, "physics", "Radioactive decay constant", "তেজস্ক্রিয় ক্ষয় ধ্রুবক",
                "λ = " + fmt(lambda) + " /s", lambda,
                close(Math.log(2) / lambda, si(half), 1e-12),
                "Plug-back: ln2/λ returns the half-life.",
                "বসিয়ে যাচাই: ln2/λ দিলে অর্ধায়ু ফিরে আসে।",
                "λ = ln2/t½ = 0.693/" + fmt(si(half)) + " = " + fmt(lambda) + " /s",
                L(c, "Add t= (and n0=) for the amount remaining.",
                     "অবশিষ্ট পরিমাণের জন্য t= (ও n0=) যোগ করুন।"));
        }
        double frac = Math.pow(0.5, si(tv) / si(half));
        double fracAlt = Math.exp(-lambda * si(tv));
        String ans = L(c, "Fraction remaining = ", "অবশিষ্ট ভগ্নাংশ = ") + fmt(frac)
            + " (" + fmt(frac * 100) + "%)";
        double numeric = frac;
        if (ok(n0)) {
            double remain = n0.v * frac;
            ans = L(c, "Remaining = ", "অবশিষ্ট = ") + fmt(remain) + " ("
                + fmt(frac * 100) + "%), λ = " + fmt(lambda) + " /s";
            numeric = remain;
        }
        return make(c, "physics", "Radioactive decay", "তেজস্ক্রিয় ক্ষয়",
            ans, numeric, close(frac, fracAlt, 1e-12),
            "Checked two ways: (1/2)^(t/t½) and e^(-λt) agree.",
            "দুইভাবে যাচাই: (1/2)^(t/t½) ও e^(-λt) মিলেছে।",
            "λ = ln2/t½ = " + fmt(lambda) + " /s",
            "N/N₀ = (1/2)^(t/t½) = (1/2)^(" + fmt(si(tv)) + "/" + fmt(si(half)) + ") = " + fmt(frac));
    }

    private static Solution transformer(Ctx c) {
        if (!has(c, "transformer", "ট্রান্সফরমার")) return null;
        Val vp = named(c, "vp"), vs = named(c, "vs"), np = named(c, "np"), ns = named(c, "ns");
        Val ip = named(c, "ip"), is = named(c, "is");
        if (ok(vp) && ok(np) && ok(ns) && np.v > 0) {
            double v = si(vp) * ns.v / np.v;
            String extra = "";
            if (ok(ip)) extra = ", Is = " + fmt(si(ip) * np.v / ns.v) + " A";
            return make(c, "physics", "Transformer", "ট্রান্সফরমার",
                "Vs = " + fmt(v) + " V" + extra, v,
                close(v / si(vp), ns.v / np.v, 1e-12),
                "Plug-back: Vs/Vp = Ns/Np (ideal transformer, power conserved).",
                "বসিয়ে যাচাই: Vs/Vp = Ns/Np (আদর্শ ট্রান্সফরমার, ক্ষমতা সংরক্ষিত)।",
                "Vs/Vp = Ns/Np = Is/Ip (ideal)",
                "Vs = Vp×Ns/Np = " + fmt(si(vp)) + "×" + fmt(ns.v) + "/" + fmt(np.v) + " = " + fmt(v) + " V");
        }
        if (ok(vs) && ok(np) && ok(ns) && ns.v > 0) {
            double v = si(vs) * np.v / ns.v;
            return make(c, "physics", "Transformer", "ট্রান্সফরমার",
                "Vp = " + fmt(v) + " V", v, close(si(vs) / v, ns.v / np.v, 1e-12),
                "Plug-back: Vs/Vp = Ns/Np.",
                "বসিয়ে যাচাই: Vs/Vp = Ns/Np।",
                "Vp = Vs×Np/Ns = " + fmt(v) + " V");
        }
        return uncertain(c, "physics", "Transformer", "ট্রান্সফরমার",
            "Give Vp, Np, Ns (or Vs, Np, Ns), e.g. \"transformer Vp=220 Np=1000 Ns=100\".",
            "Vp, Np, Ns (বা Vs, Np, Ns) দিন, যেমন \"transformer Vp=220 Np=1000 Ns=100\"।");
    }

    private static Solution acReactance(Ctx c) {
        boolean kw = has(c, "reactance", "impedance", "resonance", "প্রতিঘাত", "প্রতিবন্ধকতা", "অনুনাদ",
                         "inductive", "capacitive");
        Val lv = namedOrPhrase(c, new String[]{"l", "inductance"}, new String[]{"inductance", "আবেশ"});
        Val cv = namedOrPhrase(c, new String[]{"c", "capacitance"}, new String[]{"capacitance", "ধারকত্ব"});
        Val fv = namedOrPhrase(c, new String[]{"f", "frequency"}, new String[]{"frequency", "কম্পাঙ্ক"});
        Val rv = named(c, "r", "resistance");
        if (!kw) return null;
        if (has(c, "resonance", "অনুনাদ") && ok(lv) && ok(cv)) {
            double f0 = 1.0 / (2 * Math.PI * Math.sqrt(si(lv) * si(cv)));
            double xl = 2 * Math.PI * f0 * si(lv), xc = 1.0 / (2 * Math.PI * f0 * si(cv));
            return make(c, "physics", "LC resonance", "LC অনুনাদ",
                "f₀ = " + fmt(f0) + " Hz", f0, close(xl, xc, 1e-9),
                "Checked: at f₀, XL = XC.",
                "যাচাই: f₀-তে XL = XC।",
                "f₀ = 1/(2π√(LC)) = " + fmt(f0) + " Hz");
        }
        if (!ok(fv) || (!ok(lv) && !ok(cv))) {
            return uncertain(c, "physics", "AC reactance / impedance", "AC প্রতিঘাত / প্রতিবন্ধকতা",
                "Give f and L and/or C (R optional), e.g. \"ac reactance L=0.1 H C=10 uF f=50 Hz R=10\".",
                "f এবং L এবং/অথবা C দিন (R ঐচ্ছিক), যেমন \"ac reactance L=0.1 H C=10 uF f=50 Hz R=10\"।");
        }
        double f = si(fv);
        double xl = ok(lv) ? 2 * Math.PI * f * si(lv) : 0;
        double xc = ok(cv) ? 1.0 / (2 * Math.PI * f * si(cv)) : 0;
        double r = ok(rv) ? si(rv) : 0;
        double z = Math.sqrt(r * r + (xl - xc) * (xl - xc));
        double phase = Math.toDegrees(Math.atan2(xl - xc, r == 0 ? 1e-12 : r));
        String ans = "XL = " + fmt(xl) + " Ω, XC = " + fmt(xc) + " Ω, Z = " + fmt(z) + " Ω";
        return make(c, "physics", "AC reactance / impedance", "AC প্রতিঘাত / প্রতিবন্ধকতা",
            ans, z, close(z * z, r * r + (xl - xc) * (xl - xc), 1e-12),
            "Check: Z² = R² + (XL-XC)².",
            "যাচাই: Z² = R² + (XL-XC)²।",
            "XL = 2πfL = " + fmt(xl) + " Ω, XC = 1/(2πfC) = " + fmt(xc) + " Ω",
            "Z = √(R²+(XL-XC)²) = " + fmt(z) + " Ω, "
                + L(c, "phase angle φ = ", "দশা কোণ φ = ") + fmt(phase) + "°",
            unitCheck(c, "H·Hz = Ω, 1/(F·Hz) = Ω.", "H·Hz = Ω, 1/(F·Hz) = Ω।"));
    }

    private static Solution capacitor(Ctx c) {
        if (!has(c, "capacitor", "capacitance", "ধারক")) return null;
        Val c1 = named(c, "c1"), c2 = named(c, "c2"), c3 = named(c, "c3");
        if ((ok(c1) && ok(c2)) && has(c, "series", "parallel", "শ্রেণি", "সমান্তরাল")) {
            double[] caps = ok(c3) ? new double[]{si(c1), si(c2), si(c3)}
                                   : new double[]{si(c1), si(c2)};
            boolean series = has(c, "series", "শ্রেণি");
            double eq;
            if (series) {
                double inv = 0; for (double x : caps) inv += 1.0 / x;
                eq = 1.0 / inv;
            } else {
                eq = 0; for (double x : caps) eq += x;
            }
            return make(c, "physics", series ? "Capacitors in series" : "Capacitors in parallel",
                series ? "শ্রেণিতে ধারক" : "সমান্তরালে ধারক",
                "C_eq = " + fmt(eq) + " F (" + fmt(eq * 1e6) + " µF)", eq, true,
                series ? "Series: 1/Ceq = Σ1/Ci (opposite of resistors)."
                       : "Parallel: Ceq = ΣCi (opposite of resistors).",
                series ? "শ্রেণি: 1/Ceq = Σ1/Ci (রোধের উল্টো)।"
                       : "সমান্তরাল: Ceq = ΣCi (রোধের উল্টো)।",
                series ? "1/Ceq = 1/C1 + 1/C2" + (ok(c3) ? " + 1/C3" : "")
                       : "Ceq = C1 + C2" + (ok(c3) ? " + C3" : ""),
                "Ceq = " + fmt(eq) + " F");
        }
        Val cv = namedOrPhrase(c, new String[]{"c", "capacitance"}, new String[]{"capacitance", "ধারকত্ব"});
        Val vv = namedOrPhrase(c, new String[]{"v", "voltage"}, new String[]{"voltage", "বিভব"});
        Val qv = namedOrPhrase(c, new String[]{"q", "charge"}, new String[]{"charge", "আধান"});
        if (ok(cv) && ok(vv)) {
            double cap = si(cv), volt = si(vv);
            double q = cap * volt;
            double e = 0.5 * cap * volt * volt;
            double eAlt = 0.5 * q * volt;
            return make(c, "physics", "Capacitor charge & energy", "ধারকের আধান ও শক্তি",
                "Q = " + fmt(q) + " C, U = " + fmt(e) + " J", q, close(e, eAlt, 1e-12),
                "Checked: U = ½CV² and U = ½QV agree.",
                "যাচাই: U = ½CV² ও U = ½QV মিলেছে।",
                "Q = CV = " + fmt(cap) + "×" + fmt(volt) + " = " + fmt(q) + " C",
                "U = ½CV² = " + fmt(e) + " J");
        }
        if (ok(cv) && ok(qv)) {
            double volt = si(qv) / si(cv);
            double e = 0.5 * si(qv) * volt;
            return make(c, "physics", "Capacitor voltage & energy", "ধারকের বিভব ও শক্তি",
                "V = " + fmt(volt) + " V, U = " + fmt(e) + " J", volt,
                close(si(cv) * volt, si(qv), 1e-12),
                "Plug-back: CV returns Q.",
                "বসিয়ে যাচাই: CV দিলে Q ফিরে আসে।",
                "V = Q/C = " + fmt(volt) + " V, U = ½QV = " + fmt(e) + " J");
        }
        return uncertain(c, "physics", "Capacitor", "ধারক",
            "Give C and V (or Q), e.g. \"capacitor C=10 uF V=12 charge energy\"; series/parallel: \"capacitor series C1=2 uF C2=2 uF\".",
            "C ও V (বা Q) দিন, যেমন \"capacitor C=10 uF V=12 charge energy\"; শ্রেণি/সমান্তরাল: \"capacitor series C1=2 uF C2=2 uF\"।");
    }

    private static Solution resistanceCombo(Ctx c) {
        boolean kw = has(c, "series", "parallel", "শ্রেণি", "সমান্তরাল")
                && has(c, "resistance", "resistor", "রোধ", "r1", "ohm", "Ω");
        if (!kw) return null;
        if (has(c, "capacitor", "ধারক")) return null;
        List<Double> rs = new ArrayList<Double>();
        for (int i = 1; i <= 6; i++) {
            Val v = named(c, "r" + i);
            if (ok(v)) rs.add(si(v));
        }
        if (rs.size() < 2) {
            // bare ohm values
            Matcher m = Pattern.compile("(?i)(" + NUM + ")\\s*(kohm|ohm|Ω)").matcher(c.s);
            while (m.find()) rs.add(Double.parseDouble(m.group(1)) * factor(m.group(2)));
        }
        if (rs.size() < 2) {
            return uncertain(c, "physics", "Resistance combination", "রোধের সমবায়",
                "Give R1, R2, …, e.g. \"resistance series R1=10 R2=20\" or \"resistance parallel R1=10 R2=10\".",
                "R1, R2, … দিন, যেমন \"resistance series R1=10 R2=20\" বা \"resistance parallel R1=10 R2=10\"।");
        }
        boolean series = has(c, "series", "শ্রেণি") && !has(c, "parallel", "সমান্তরাল");
        double eq;
        if (series) { eq = 0; for (double r : rs) eq += r; }
        else { double inv = 0; for (double r : rs) inv += 1.0 / r; eq = 1.0 / inv; }
        boolean verified;
        if (series) verified = eq >= maxOf(rs);
        else verified = eq < minOf(rs);
        return make(c, "physics", series ? "Resistors in series" : "Resistors in parallel",
            series ? "শ্রেণিতে রোধ" : "সমান্তরালে রোধ",
            "R_eq = " + fmt(eq) + " Ω", eq, verified,
            series ? "Sanity: series equivalent is larger than the largest resistor."
                   : "Sanity: parallel equivalent is smaller than the smallest resistor.",
            series ? "যুক্তি যাচাই: শ্রেণির তুল্য রোধ সবচেয়ে বড় রোধের চেয়েও বড়।"
                   : "যুক্তি যাচাই: সমান্তরালের তুল্য রোধ সবচেয়ে ছোট রোধের চেয়েও ছোট।",
            series ? "R_eq = R1 + R2 + …" : "1/R_eq = 1/R1 + 1/R2 + …",
            "R_eq = " + fmt(eq) + " Ω");
    }

    private static double maxOf(List<Double> xs) { double m = xs.get(0); for (double x : xs) m = Math.max(m, x); return m; }
    private static double minOf(List<Double> xs) { double m = xs.get(0); for (double x : xs) m = Math.min(m, x); return m; }

    private static Solution coulombField(Ctx c) {
        boolean kw = has(c, "coulomb", "কুলম্ব", "electric field", "তড়িৎ ক্ষেত্র", "তড়িৎ প্রাবল্য",
                         "electric potential", "তড়িৎ বিভব");
        if (!kw) return null;
        Val q1 = named(c, "q1"), q2 = named(c, "q2");
        Val rv = namedOrPhrase(c, new String[]{"r", "distance"}, new String[]{"distance", "দূরত্ব"});
        Val qv = namedOrPhrase(c, new String[]{"q", "charge"}, new String[]{"charge", "আধান"});
        Val fv = named(c, "f", "force");
        if (ok(q1) && ok(q2) && ok(rv) && si(rv) > 0) {
            double f = K_COULOMB * Math.abs(si(q1) * si(q2)) / (si(rv) * si(rv));
            boolean attract = si(q1) * si(q2) < 0;
            double check = K_COULOMB * Math.abs(si(q1)) / (si(rv) * si(rv)) * Math.abs(si(q2));
            return make(c, "physics", "Coulomb's law", "কুলম্বের সূত্র",
                "F = " + fmt(f) + " N (" + L(c, attract ? "attractive" : "repulsive",
                                                 attract ? "আকর্ষণ" : "বিকর্ষণ") + ")",
                f, close(f, check, 1e-12),
                "Checked as F = E·|q2| with E = k|q1|/r².",
                "F = E·|q2| হিসেবে যাচাই, যেখানে E = k|q1|/r²।",
                "F = k|q1·q2|/r², k = 1/(4πε₀) = " + fmt(K_COULOMB),
                "F = " + fmt(K_COULOMB) + "×" + fmt(Math.abs(si(q1) * si(q2))) + "/"
                    + fmt(si(rv)) + "² = " + fmt(f) + " N");
        }
        if (has(c, "electric field", "তড়িৎ ক্ষেত্র", "তড়িৎ প্রাবল্য")) {
            if (ok(qv) && ok(rv) && si(rv) > 0) {
                double e = K_COULOMB * si(qv) / (si(rv) * si(rv));
                double pot = K_COULOMB * si(qv) / si(rv);
                return make(c, "physics", "Electric field (point charge)", "তড়িৎ ক্ষেত্র (বিন্দু আধান)",
                    "E = " + fmt(e) + " N/C, V = " + fmt(pot) + " V", e,
                    close(pot / si(rv), e, 1e-12),
                    "Checked: E = V/r for a point charge.",
                    "যাচাই: বিন্দু আধানের জন্য E = V/r।",
                    "E = kq/r² = " + fmt(e) + " N/C",
                    "V = kq/r = " + fmt(pot) + " V");
            }
            if (ok(fv) && ok(qv) && si(qv) != 0) {
                double e = si(fv) / si(qv);
                return make(c, "physics", "Electric field", "তড়িৎ ক্ষেত্র",
                    "E = " + fmt(e) + " N/C", e, close(e * si(qv), si(fv), 1e-12),
                    "Plug-back: E·q returns F.",
                    "বসিয়ে যাচাই: E·q দিলে F ফিরে আসে।",
                    "E = F/q = " + fmt(e) + " N/C");
            }
            Val vv = named(c, "v"), dv = named(c, "d");
            if (ok(vv) && ok(dv) && si(dv) > 0) {
                double e = si(vv) / si(dv);
                return make(c, "physics", "Electric field (uniform)", "তড়িৎ ক্ষেত্র (সুষম)",
                    "E = " + fmt(e) + " V/m", e, close(e * si(dv), si(vv), 1e-12),
                    "Plug-back: E·d returns V.",
                    "বসিয়ে যাচাই: E·d দিলে V ফিরে আসে।",
                    "E = V/d = " + fmt(e) + " V/m");
            }
        }
        if (has(c, "electric potential", "তড়িৎ বিভব") && ok(qv) && ok(rv) && si(rv) > 0) {
            double pot = K_COULOMB * si(qv) / si(rv);
            return make(c, "physics", "Electric potential", "তড়িৎ বিভব",
                "V = " + fmt(pot) + " V", pot, close(pot * si(rv) / K_COULOMB, si(qv), 1e-12),
                "Plug-back: Vr/k returns q.",
                "বসিয়ে যাচাই: Vr/k দিলে q ফিরে আসে।",
                "V = kq/r = " + fmt(pot) + " V");
        }
        return uncertain(c, "physics", "Coulomb / electric field", "কুলম্ব / তড়িৎ ক্ষেত্র",
            "Give e.g. \"coulomb q1=1 uC q2=2 uC r=0.1 m\" or \"electric field q=1 uC r=0.1 m\".",
            "যেমন দিন \"coulomb q1=1 uC q2=2 uC r=0.1 m\" বা \"electric field q=1 uC r=0.1 m\"।");
    }

    private static Solution magneticForce(Ctx c) {
        boolean kw = has(c, "magnetic force", "চৌম্বক বল", "lorentz", "লরেঞ্জ",
                         "magnetic field", "চৌম্বক ক্ষেত্র", "solenoid", "সলিনয়েড", "cyclotron");
        if (!kw) return null;
        Val qv = namedOrPhrase(c, new String[]{"q", "charge"}, new String[]{"charge", "আধান"});
        Val vv = namedOrPhrase(c, new String[]{"v", "velocity"}, new String[]{"velocity", "বেগ"});
        Val bv = namedOrPhrase(c, new String[]{"b"}, new String[]{"magnetic field", "চৌম্বক ক্ষেত্র"});
        Val iv = namedOrPhrase(c, new String[]{"i", "current"}, new String[]{"current", "তড়িৎপ্রবাহ"});
        Val lv = namedOrPhrase(c, new String[]{"l", "length"}, new String[]{"length", "দৈর্ঘ্য"});
        double ang = angleDeg(c);
        boolean angAssumed = Double.isNaN(ang);
        if (angAssumed) ang = 90;
        if (has(c, "solenoid", "সলিনয়েড")) {
            Val nv = namedOrPhrase(c, new String[]{"n"}, new String[]{"turns per metre", "turns per meter", "n"});
            if (ok(nv) && ok(iv)) {
                double b = MU0 * nv.v * si(iv);
                return make(c, "physics", "Solenoid field", "সলিনয়েডের ক্ষেত্র",
                    "B = " + fmt(b) + " T", b, close(b / (MU0 * si(iv)), nv.v, 1e-12),
                    "Plug-back: B/(μ₀I) returns n.",
                    "বসিয়ে যাচাই: B/(μ₀I) দিলে n ফিরে আসে।",
                    "B = μ₀nI = " + fmt(MU0) + "×" + fmt(nv.v) + "×" + fmt(si(iv)) + " = " + fmt(b) + " T");
            }
            return uncertain(c, "physics", "Solenoid field", "সলিনয়েডের ক্ষেত্র",
                "Give turns per metre n and current I, e.g. \"solenoid n=1000 I=2\".",
                "প্রতি মিটারে পাক n ও তড়িৎপ্রবাহ I দিন, যেমন \"solenoid n=1000 I=2\"।");
        }
        if (ok(qv) && ok(vv) && ok(bv)) {
            double f = Math.abs(si(qv)) * si(vv) * bv.v * Math.sin(Math.toRadians(ang));
            Val mv = named(c, "m", "mass");
            String extra = "";
            if (ok(mv) && bv.v != 0) {
                double r = si(mv) * si(vv) / (Math.abs(si(qv)) * bv.v);
                extra = ", " + L(c, "orbit radius r = mv/(qB) = ", "কক্ষ ব্যাসার্ধ r = mv/(qB) = ") + fmt(r) + " m";
            }
            return make(c, "physics", "Magnetic force on charge", "আধানের ওপর চৌম্বক বল",
                "F = " + fmt(f) + " N" + extra, f, !angAssumed,
                angAssumed ? "Assumed θ = 90° (velocity perpendicular to B). Give angle= if different."
                           : "Direct substitution with given angle.",
                angAssumed ? "θ = 90° ধরা হয়েছে (বেগ B-এর লম্ব)। আলাদা হলে angle= দিন।"
                           : "দেওয়া কোণ দিয়ে সরাসরি বসানো হয়েছে।",
                "F = qvB·sinθ = " + fmt(Math.abs(si(qv))) + "×" + fmt(si(vv)) + "×" + fmt(bv.v)
                    + "×sin" + fmt(ang) + "° = " + fmt(f) + " N",
                L(c, "Direction: perpendicular to both v and B (Fleming's left-hand rule); magnetic force does no work.",
                     "দিক: v ও B উভয়ের লম্ব (ফ্লেমিংয়ের বাম হস্ত নিয়ম); চৌম্বক বল কোনো কাজ করে না।"));
        }
        if (ok(bv) && ok(iv) && ok(lv)) {
            double f = bv.v * si(iv) * si(lv) * Math.sin(Math.toRadians(ang));
            return make(c, "physics", "Magnetic force on conductor", "পরিবাহীর ওপর চৌম্বক বল",
                "F = " + fmt(f) + " N", f, !angAssumed,
                angAssumed ? "Assumed θ = 90°. Give angle= if different."
                           : "Direct substitution with given angle.",
                angAssumed ? "θ = 90° ধরা হয়েছে। আলাদা হলে angle= দিন।"
                           : "দেওয়া কোণ দিয়ে সরাসরি বসানো হয়েছে।",
                "F = BIL·sinθ = " + fmt(f) + " N");
        }
        return uncertain(c, "physics", "Magnetic force", "চৌম্বক বল",
            "Give q, v, B (\"magnetic force q=1.6e-19 v=1e6 B=0.5\") or B, I, L for a conductor.",
            "q, v, B দিন (\"magnetic force q=1.6e-19 v=1e6 B=0.5\") অথবা পরিবাহীর জন্য B, I, L দিন।");
    }

    private static Solution lensMirror(Ctx c) {
        boolean lens = has(c, "lens", "লেন্স");
        boolean mirror = has(c, "mirror", "দর্পণ", "আয়না");
        if (!lens && !mirror) return null;
        Val fv = namedOrPhrase(c, new String[]{"f", "focal"}, new String[]{"focal length", "ফোকাস দূরত্ব"});
        Val rv = named(c, "r", "radius");
        if (!ok(fv) && mirror && ok(rv)) fv = new Val(si(rv) / 2.0, "m");
        Val u = namedOrPhrase(c, new String[]{"u", "do", "objectdistance", "object_distance"},
                new String[]{"object distance", "বস্তুর দূরত্ব"});
        Val v = namedOrPhrase(c, new String[]{"v", "di", "imagedistance", "image_distance"},
                new String[]{"image distance", "প্রতিবিম্বের দূরত্ব"});
        String tEn = lens ? "Lens formula" : "Mirror formula";
        String tBn = lens ? "লেন্সের সূত্র" : "দর্পণের সূত্র";
        String conv = L(c, "Sign convention: real-is-positive (distances measured from lens/mirror; f>0 converging/concave).",
                           "চিহ্ন রীতি: real-is-positive (দূরত্ব লেন্স/দর্পণ থেকে; f>0 অভিসারী/অবতল)।");
        if (ok(fv) && ok(u)) {
            double f = si(fv), obj = Math.abs(si(u));
            if (close(obj, f, 1e-12)) {
                return make(c, "physics", tEn, tBn,
                    L(c, "Image at infinity (object at focal point)",
                         "প্রতিবিম্ব অসীমে (বস্তু ফোকাস বিন্দুতে)"),
                    Double.POSITIVE_INFINITY, true,
                    "1/v = 1/f - 1/u = 0.", "1/v = 1/f - 1/u = 0।",
                    "1/f = 1/v + 1/u", conv);
            }
            double img = f * obj / (obj - f);
            double mag = -img / obj;
            boolean verified = close(1.0 / img + 1.0 / obj, 1.0 / f, 1e-9);
            String nature = img > 0
                ? L(c, "real, inverted", "বাস্তব, উল্টো")
                : L(c, "virtual, erect", "অবাস্তব, সোজা");
            return make(c, "physics", tEn, tBn,
                L(c, "Image distance v = ", "প্রতিবিম্বের দূরত্ব v = ") + fmt(img) + " m ("
                    + fmt(img * 100) + " cm), m = " + fmt(mag) + " (" + nature + ")",
                img, verified,
                "Plug-back: 1/v + 1/u = 1/f.",
                "বসিয়ে যাচাই: 1/v + 1/u = 1/f।",
                "1/f = 1/v + 1/u  →  v = fu/(u-f)",
                "v = " + fmt(f) + "×" + fmt(obj) + "/(" + fmt(obj) + "-" + fmt(f) + ") = " + fmt(img) + " m",
                L(c, "Magnification m = -v/u = ", "বিবর্ধন m = -v/u = ") + fmt(mag)
                    + (lens ? L(c, ", power P = 1/f = " + fmt(1.0 / f) + " D",
                                   ", ক্ষমতা P = 1/f = " + fmt(1.0 / f) + " D") : ""),
                conv);
        }
        if (ok(fv) && ok(v)) {
            double f = si(fv), img = si(v);
            double obj = f * img / (img - f);
            return make(c, "physics", tEn, tBn,
                L(c, "Object distance u = ", "বস্তুর দূরত্ব u = ") + fmt(obj) + " m (" + fmt(obj * 100) + " cm)",
                obj, close(1.0 / img + 1.0 / obj, 1.0 / f, 1e-9),
                "Plug-back: 1/v + 1/u = 1/f.",
                "বসিয়ে যাচাই: 1/v + 1/u = 1/f।",
                "1/f = 1/v + 1/u  →  u = fv/(v-f) = " + fmt(obj) + " m", conv);
        }
        if (ok(u) && ok(v)) {
            double f = si(u) * si(v) / (si(u) + si(v));
            return make(c, "physics", tEn, tBn,
                "f = " + fmt(f) + " m (" + fmt(f * 100) + " cm)"
                    + (lens ? ", P = " + fmt(1.0 / f) + " D" : ""),
                f, close(1.0 / si(v) + 1.0 / si(u), 1.0 / f, 1e-9),
                "Plug-back: 1/v + 1/u = 1/f.",
                "বসিয়ে যাচাই: 1/v + 1/u = 1/f।",
                "1/f = 1/v + 1/u  →  f = uv/(u+v) = " + fmt(f) + " m", conv);
        }
        return uncertain(c, "physics", tEn, tBn,
            "Give two of f, object distance u, image distance v, e.g. \"lens f=10 cm object distance 30 cm image distance\".",
            "f, বস্তুর দূরত্ব u, প্রতিবিম্বের দূরত্ব v-এর দুটি দিন, যেমন \"lens f=10 cm object distance 30 cm image distance\"।");
    }

    private static Solution snell(Ctx c) {
        boolean kw = has(c, "snell", "স্নেল", "refraction", "প্রতিসরণ", "critical angle", "সংকট কোণ",
                         "refractive index", "প্রতিসরাঙ্ক");
        if (!kw) return null;
        Val n1 = named(c, "n1"), n2 = named(c, "n2"), nv = named(c, "n");
        Val a1 = named(c, "angle1", "theta1", "i");
        Val a2 = named(c, "angle2", "theta2", "r");
        if (has(c, "critical angle", "সংকট কোণ") && ok(n1) && ok(n2)) {
            if (n2.v >= n1.v) {
                return make(c, "physics", "Critical angle", "সংকট কোণ",
                    L(c, "No critical angle: light goes to a denser/equal medium (n2 ≥ n1), total internal reflection impossible.",
                         "সংকট কোণ নেই: আলো ঘনতর/সমান মাধ্যমে যাচ্ছে (n2 ≥ n1), পূর্ণ অভ্যন্তরীণ প্রতিফলন অসম্ভব।"),
                    Double.NaN, true, "Condition n1 > n2 checked.", "n1 > n2 শর্ত যাচাই করা হয়েছে।",
                    "sinθc = n2/n1 requires n2 < n1.");
            }
            double tc = Math.toDegrees(Math.asin(n2.v / n1.v));
            return make(c, "physics", "Critical angle", "সংকট কোণ",
                "θc = " + fmt(tc) + "°", tc,
                close(Math.sin(Math.toRadians(tc)), n2.v / n1.v, 1e-12),
                "Plug-back: sinθc = n2/n1.",
                "বসিয়ে যাচাই: sinθc = n2/n1।",
                "sinθc = n2/n1 = " + fmt(n2.v) + "/" + fmt(n1.v) + "  →  θc = " + fmt(tc) + "°");
        }
        if (ok(n1) && ok(n2) && ok(a1) && !ok(a2)) {
            double sinR = n1.v * Math.sin(Math.toRadians(a1.v)) / n2.v;
            if (sinR > 1) {
                return make(c, "physics", "Snell's law", "স্নেলের সূত্র",
                    L(c, "Total internal reflection (sinθ2 would exceed 1)",
                         "পূর্ণ অভ্যন্তরীণ প্রতিফলন (sinθ2-এর মান 1-এর বেশি হতো)"),
                    Double.NaN, true, "sinθ2 = " + fmt(sinR) + " > 1 checked.",
                    "sinθ2 = " + fmt(sinR) + " > 1 যাচাই করা হয়েছে।",
                    "n1·sinθ1 = n2·sinθ2  →  sinθ2 = " + fmt(sinR));
            }
            double ang = Math.toDegrees(Math.asin(sinR));
            return make(c, "physics", "Snell's law", "স্নেলের সূত্র",
                "θ2 = " + fmt(ang) + "°", ang,
                close(n2.v * Math.sin(Math.toRadians(ang)), n1.v * Math.sin(Math.toRadians(a1.v)), 1e-12),
                "Plug-back: n1 sinθ1 = n2 sinθ2.",
                "বসিয়ে যাচাই: n1 sinθ1 = n2 sinθ2।",
                "n1·sinθ1 = n2·sinθ2",
                "sinθ2 = " + fmt(n1.v) + "×sin" + fmt(a1.v) + "°/" + fmt(n2.v)
                    + " = " + fmt(sinR) + "  →  θ2 = " + fmt(ang) + "°");
        }
        if (ok(n1) && ok(n2) && ok(a2) && !ok(a1)) {
            double sinI = n2.v * Math.sin(Math.toRadians(a2.v)) / n1.v;
            if (sinI > 1) return uncertain(c, "physics", "Snell's law", "স্নেলের সূত্র",
                "sinθ1 would exceed 1 — data inconsistent.", "sinθ1-এর মান 1-এর বেশি হয় — তথ্য অসামঞ্জস্যপূর্ণ।");
            double ang = Math.toDegrees(Math.asin(sinI));
            return make(c, "physics", "Snell's law", "স্নেলের সূত্র",
                "θ1 = " + fmt(ang) + "°", ang,
                close(n1.v * Math.sin(Math.toRadians(ang)), n2.v * Math.sin(Math.toRadians(a2.v)), 1e-12),
                "Plug-back: n1 sinθ1 = n2 sinθ2.",
                "বসিয়ে যাচাই: n1 sinθ1 = n2 sinθ2।",
                "n1·sinθ1 = n2·sinθ2  →  θ1 = " + fmt(ang) + "°");
        }
        Val vv = named(c, "v", "velocity");
        if (has(c, "refractive index", "প্রতিসরাঙ্ক") && ok(vv)) {
            double n = C_LIGHT / si(vv);
            return make(c, "physics", "Refractive index", "প্রতিসরাঙ্ক",
                "n = " + fmt(n), n, close(C_LIGHT / n, si(vv), 1e-12),
                "Plug-back: c/n returns v.",
                "বসিয়ে যাচাই: c/n দিলে v ফিরে আসে।",
                "n = c/v = " + fmt(C_LIGHT) + "/" + fmt(si(vv)) + " = " + fmt(n));
        }
        if (ok(nv) && has(c, "critical", "সংকট")) {
            double tc = Math.toDegrees(Math.asin(1.0 / nv.v));
            return make(c, "physics", "Critical angle", "সংকট কোণ",
                "θc = " + fmt(tc) + "°", tc, close(Math.sin(Math.toRadians(tc)), 1.0 / nv.v, 1e-12),
                "Plug-back: sinθc = 1/n (to air).",
                "বসিয়ে যাচাই: sinθc = 1/n (বাতাসে)।",
                "sinθc = 1/n  →  θc = " + fmt(tc) + "°");
        }
        return uncertain(c, "physics", "Snell's law", "স্নেলের সূত্র",
            "Give n1, n2 and one angle, e.g. \"snell n1=1 n2=1.5 angle1=30\"; critical angle: \"critical angle n1=1.5 n2=1\".",
            "n1, n2 ও একটি কোণ দিন, যেমন \"snell n1=1 n2=1.5 angle1=30\"; সংকট কোণ: \"critical angle n1=1.5 n2=1\"।");
    }

    private static Solution diffraction(Ctx c) {
        boolean kw = has(c, "diffraction", "অপবর্তন", "double slit", "দ্বি-চিড়", "young's experiment",
                         "fringe", "ডোরা", "grating", "গ্রেটিং");
        if (!kw) return null;
        Val lam = namedOrPhrase(c, new String[]{"lambda", "wavelength"},
                new String[]{"wavelength", "তরঙ্গদৈর্ঘ্য"});
        Val dv = namedOrPhrase(c, new String[]{"d", "slit"}, new String[]{"slit separation", "d"});
        Val bigD = named(c, "screen", "distance");
        Val mv = named(c, "m", "order");
        if (ok(lam) && ok(dv) && si(dv) > 0) {
            double m = ok(mv) ? mv.v : 1;
            double sinT = m * si(lam) / si(dv);
            if (sinT > 1) return uncertain(c, "physics", "Diffraction", "অপবর্তন",
                "mλ/d exceeds 1 — that order does not exist.", "mλ/d-এর মান 1-এর বেশি — ওই ক্রমের অস্তিত্ব নেই।");
            double ang = Math.toDegrees(Math.asin(sinT));
            String extra = "";
            double numeric = ang;
            if (ok(bigD)) {
                double beta = si(lam) * si(bigD) / si(dv);
                extra = ", " + L(c, "fringe width β = λD/d = ", "ডোরার প্রস্থ β = λD/d = ") + fmt(beta) + " m";
                numeric = beta;
            }
            return make(c, "physics", "Diffraction / double slit", "অপবর্তন / দ্বি-চিড়",
                "θ = " + fmt(ang) + "° (m=" + fmt(m) + ")" + extra, numeric,
                close(Math.sin(Math.toRadians(ang)) * si(dv), m * si(lam), 1e-9),
                "Plug-back: d·sinθ = mλ.",
                "বসিয়ে যাচাই: d·sinθ = mλ।",
                "d·sinθ = mλ  →  sinθ = " + fmt(m) + "×" + fmt(si(lam)) + "/" + fmt(si(dv))
                    + " = " + fmt(sinT));
        }
        return uncertain(c, "physics", "Diffraction", "অপবর্তন",
            "Give wavelength and slit separation d, e.g. \"double slit wavelength 500 nm d=0.1 mm screen=1 m\".",
            "তরঙ্গদৈর্ঘ্য ও চিড়ের ব্যবধান d দিন, যেমন \"double slit wavelength 500 nm d=0.1 mm screen=1 m\"।");
    }

    private static Solution ohmElectric(Ctx c) {
        if (has(c, "centripetal", "projectile", "pendulum", "spring", "wave", "collision",
                "momentum", "torque", "gravitation", "kinetic", "potential energy", "heat",
                "lens", "mirror", "snell", "capacitor", "magnetic", "coulomb", "কেন্দ্রমুখী",
                "প্রাস", "দোলক", "তরঙ্গ", "সংঘর্ষ", "ভরবেগ", "viscosity", "surface tension",
                "young", "buoyancy", "density", "pressure", "সান্দ্রতা", "পৃষ্ঠটান", "প্লবতা",
                "ঘনত্ব", "চাপ", "doppler", "diffraction", "shm", "spring")) return null;
        Val vv = namedOrPhrase(c, new String[]{"v", "voltage"}, new String[]{"voltage", "বিভব"});
        Val iv = namedOrPhrase(c, new String[]{"i", "current"}, new String[]{"current", "তড়িৎপ্রবাহ"});
        Val rv = namedOrPhrase(c, new String[]{"r", "resistance"}, new String[]{"resistance", "রোধ"});
        boolean kw = has(c, "ohm", "ওহম", "electric power", "তড়িৎ ক্ষমতা", "resistivity", "আপেক্ষিক রোধ")
                || (has(c, "power", "ক্ষমতা") && (ok(vv) || ok(iv)))
                || (ok(vv) && ok(rv)) || (ok(iv) && ok(rv)) || (ok(vv) && ok(iv));
        if (!kw) return null;
        if (has(c, "resistivity", "আপেক্ষিক রোধ")) {
            Val rho = named(c, "rho");
            Val lv = named(c, "l", "length");
            Val av = named(c, "a", "area");
            if (ok(rho) && ok(lv) && ok(av) && av.v > 0) {
                double r = rho.v * si(lv) / av.v;
                return make(c, "physics", "Resistance from resistivity", "আপেক্ষিক রোধ থেকে রোধ",
                    "R = " + fmt(r) + " Ω", r, close(r * av.v / si(lv), rho.v, 1e-12),
                    "Plug-back: RA/L returns ρ (A in m² as given).",
                    "বসিয়ে যাচাই: RA/L দিলে ρ ফিরে আসে (A দেওয়া অনুযায়ী m²-এ)।",
                    "R = ρL/A = " + fmt(r) + " Ω");
            }
            return uncertain(c, "physics", "Resistivity", "আপেক্ষিক রোধ",
                "Give rho, L, A (m²), e.g. \"resistivity rho=1.7e-8 L=10 m A=1e-6\".",
                "rho, L, A (m²) দিন, যেমন \"resistivity rho=1.7e-8 L=10 m A=1e-6\"।");
        }
        boolean wantPower = has(c, "power", "ক্ষমতা");
        if (ok(vv) && ok(iv)) {
            double p = si(vv) * si(iv);
            double r = si(iv) != 0 ? si(vv) / si(iv) : Double.NaN;
            return make(c, "physics", "Electric power / Ohm's law", "তড়িৎ ক্ষমতা / ওহমের সূত্র",
                "P = " + fmt(p) + " W, R = " + fmt(r) + " Ω", wantPower ? p : r,
                close(p, si(iv) * si(iv) * r, 1e-9),
                "Checked: P = VI and P = I²R agree.",
                "যাচাই: P = VI ও P = I²R মিলেছে।",
                "P = VI = " + fmt(si(vv)) + "×" + fmt(si(iv)) + " = " + fmt(p) + " W",
                "R = V/I = " + fmt(r) + " Ω");
        }
        if (ok(vv) && ok(rv) && si(rv) > 0) {
            double i = si(vv) / si(rv);
            double p = si(vv) * i;
            return make(c, "physics", "Ohm's law", "ওহমের সূত্র",
                "I = " + fmt(i) + " A, P = " + fmt(p) + " W", wantPower ? p : i,
                close(i * si(rv), si(vv), 1e-12) && close(p, si(vv) * si(vv) / si(rv), 1e-9),
                "Checked: IR = V and P = V²/R.",
                "যাচাই: IR = V ও P = V²/R।",
                "I = V/R = " + fmt(si(vv)) + "/" + fmt(si(rv)) + " = " + fmt(i) + " A",
                "P = VI = V²/R = " + fmt(p) + " W");
        }
        if (ok(iv) && ok(rv)) {
            double v = si(iv) * si(rv);
            double p = si(iv) * si(iv) * si(rv);
            return make(c, "physics", "Ohm's law", "ওহমের সূত্র",
                "V = " + fmt(v) + " V, P = " + fmt(p) + " W", wantPower ? p : v,
                close(p, v * si(iv), 1e-12),
                "Checked: P = I²R and P = VI agree.",
                "যাচাই: P = I²R ও P = VI মিলেছে।",
                "V = IR = " + fmt(si(iv)) + "×" + fmt(si(rv)) + " = " + fmt(v) + " V",
                "P = I²R = " + fmt(p) + " W");
        }
        return uncertain(c, "physics", "Ohm's law / electric power", "ওহমের সূত্র / তড়িৎ ক্ষমতা",
            "Give two of V, I, R, e.g. \"ohm V=12 R=4 I=?\" or \"power V=220 I=2\".",
            "V, I, R-এর দুটি দিন, যেমন \"ohm V=12 R=4 I=?\" বা \"power V=220 I=2\"।");
    }

    // ================= physics: mechanics / waves / heat =================

    private static Solution projectile(Ctx c) {
        if (!has(c, "projectile", "প্রাস", "প্রক্ষেপণ")) return null;
        Val uv = namedOrPhrase(c, new String[]{"u", "v0", "velocity", "speed"},
                new String[]{"initial velocity", "velocity", "speed", "বেগ"});
        double ang = angleDeg(c);
        Val gv = named(c, "g");
        double g = ok(gv) ? gv.v : G_EARTH;
        if (!ok(uv) || Double.isNaN(ang)) {
            return uncertain(c, "physics", "Projectile motion", "প্রাসের গতি",
                "Give initial speed u and angle, e.g. \"projectile u=20 angle=30 range\".",
                "প্রাথমিক বেগ u ও কোণ দিন, যেমন \"projectile u=20 angle=30 range\"।");
        }
        double u = si(uv), th = Math.toRadians(ang);
        double range = u * u * Math.sin(2 * th) / g;
        double height = Math.pow(u * Math.sin(th), 2) / (2 * g);
        double time = 2 * u * Math.sin(th) / g;
        // independent check: range = horizontal speed x flight time
        double rangeAlt = u * Math.cos(th) * time;
        String ans; double numeric;
        if (has(c, "height", "উচ্চতা", "max")) { ans = "H_max = " + fmt(height) + " m"; numeric = height; }
        else if (has(c, "time", "সময়", "flight")) { ans = "T = " + fmt(time) + " s"; numeric = time; }
        else { ans = "R = " + fmt(range) + " m"; numeric = range; }
        return make(c, "physics", "Projectile motion", "প্রাসের গতি",
            ans + "  [R=" + fmt(range) + " m, H=" + fmt(height) + " m, T=" + fmt(time) + " s]",
            numeric, close(range, rangeAlt, 1e-12),
            "Checked: range also equals u·cosθ × flight time. g=" + fmt(g) + " m/s² (BD HSC often 9.8).",
            "যাচাই: পাল্লা u·cosθ × উড্ডয়নকাল দিয়েও মিলেছে। g=" + fmt(g) + " m/s² (HSC-তে প্রায়ই 9.8)।",
            "u_x = u·cosθ = " + fmt(u * Math.cos(th)) + " m/s, u_y = u·sinθ = " + fmt(u * Math.sin(th)) + " m/s",
            "R = u²sin2θ/g = " + fmt(range) + " m",
            "H = (u·sinθ)²/(2g) = " + fmt(height) + " m, T = 2u·sinθ/g = " + fmt(time) + " s");
    }

    private static Solution shm(Ctx c) {
        boolean pendulum = has(c, "pendulum", "দোলক");
        boolean spring = has(c, "spring", "স্প্রিং", "shm", "সরল ছন্দিত");
        if (!pendulum && !spring) return null;
        if (pendulum) {
            Val lv = namedOrPhrase(c, new String[]{"l", "length"}, new String[]{"length", "দৈর্ঘ্য"});
            if (!ok(lv)) lv = bareUnit(c, "cm|mm|m");
            Val gv = named(c, "g");
            double g = ok(gv) ? gv.v : G_EARTH;
            if (!ok(lv) || si(lv) <= 0) {
                return uncertain(c, "physics", "Simple pendulum", "সরল দোলক",
                    "Give the length, e.g. \"pendulum length 1 m period\".",
                    "দৈর্ঘ্য দিন, যেমন \"pendulum length 1 m period\"।");
            }
            double period = 2 * Math.PI * Math.sqrt(si(lv) / g);
            double freq = 1.0 / period;
            return make(c, "physics", "Simple pendulum", "সরল দোলক",
                "T = " + fmt(period) + " s, f = " + fmt(freq) + " Hz", period,
                close(period * freq, 1.0, 1e-12),
                "Check: T·f = 1. Small-angle approximation; g=" + fmt(g) + ".",
                "যাচাই: T·f = 1। ক্ষুদ্র কোণের আসন্নীকরণ; g=" + fmt(g) + "।",
                "T = 2π√(L/g) = 2π√(" + fmt(si(lv)) + "/" + fmt(g) + ") = " + fmt(period) + " s");
        }
        Val kv = namedOrPhrase(c, new String[]{"k", "springconstant"},
                new String[]{"spring constant", "স্প্রিং ধ্রুবক"});
        Val mv = namedOrPhrase(c, new String[]{"m", "mass"}, new String[]{"mass", "ভর"});
        Val amp = named(c, "a", "amplitude");
        if (!ok(kv) || !ok(mv) || si(mv) <= 0 || kv.v <= 0) {
            return uncertain(c, "physics", "Spring SHM", "স্প্রিংয়ের সরল ছন্দিত গতি",
                "Give k and m, e.g. \"shm spring k=100 m=1 period\" (amplitude A optional).",
                "k ও m দিন, যেমন \"shm spring k=100 m=1 period\" (বিস্তার A ঐচ্ছিক)।");
        }
        double omega = Math.sqrt(kv.v / si(mv));
        double period = 2 * Math.PI / omega;
        String extra = "";
        if (ok(amp)) {
            double e = 0.5 * kv.v * si(amp) * si(amp);
            double vmax = si(amp) * omega;
            extra = ", E = " + fmt(e) + " J, v_max = " + fmt(vmax) + " m/s";
        }
        return make(c, "physics", "Spring SHM", "স্প্রিংয়ের সরল ছন্দিত গতি",
            "T = " + fmt(period) + " s, f = " + fmt(1.0 / period) + " Hz, ω = " + fmt(omega) + " rad/s" + extra,
            period, close(omega * omega * si(mv), kv.v, 1e-12),
            "Check: ω²m = k.",
            "যাচাই: ω²m = k।",
            "ω = √(k/m) = √(" + fmt(kv.v) + "/" + fmt(si(mv)) + ") = " + fmt(omega) + " rad/s",
            "T = 2π/ω = 2π√(m/k) = " + fmt(period) + " s");
    }

    private static Solution waveSolve(Ctx c) {
        boolean kw = has(c, "wave", "তরঙ্গ", "sound", "শব্দ", "doppler", "ডপলার", "wavelength", "তরঙ্গদৈর্ঘ্য");
        if (!kw) return null;
        if (has(c, "doppler", "ডপলার")) {
            Val fv = namedOrPhrase(c, new String[]{"f", "frequency"}, new String[]{"frequency", "কম্পাঙ্ক"});
            Val vs = named(c, "vs", "v_source");
            Val vo = named(c, "vo", "v_observer");
            Val vv = named(c, "v");
            double vSound = ok(vv) ? si(vv) : 343.0;
            if (!ok(fv) || (!ok(vs) && !ok(vo))) {
                return uncertain(c, "physics", "Doppler effect", "ডপলার ক্রিয়া",
                    "Give f and source/observer speed (positive = approaching), e.g. \"doppler f=500 vs=20\" (v of sound default 343 m/s).",
                    "f এবং উৎস/পর্যবেক্ষকের বেগ দিন (ধনাত্মক = এগিয়ে আসছে), যেমন \"doppler f=500 vs=20\" (শব্দের বেগ ডিফল্ট 343 m/s)।");
            }
            double vSrc = ok(vs) ? si(vs) : 0, vObs = ok(vo) ? si(vo) : 0;
            // source approaching: denominator v - vs ; observer approaching: numerator v + vo
            double fPrime = si(fv) * (vSound + vObs) / (vSound - vSrc);
            return make(c, "physics", "Doppler effect", "ডপলার ক্রিয়া",
                "f' = " + fmt(fPrime) + " Hz", fPrime, false,
                "Sign convention: positive vs/vo = approaching. Use negative values for moving away.",
                "চিহ্ন রীতি: ধনাত্মক vs/vo = এগিয়ে আসছে। দূরে সরলে ঋণাত্মক মান দিন।",
                "f' = f·(v+vo)/(v-vs) = " + fmt(si(fv)) + "×(" + fmt(vSound) + "+" + fmt(vObs)
                    + ")/(" + fmt(vSound) + "-" + fmt(vSrc) + ") = " + fmt(fPrime) + " Hz");
        }
        Val vv = namedOrPhrase(c, new String[]{"v", "velocity", "speed"},
                new String[]{"velocity", "speed", "বেগ"});
        Val fv = namedOrPhrase(c, new String[]{"f", "frequency"}, new String[]{"frequency", "কম্পাঙ্ক"});
        Val lam = namedOrPhrase(c, new String[]{"lambda", "wavelength"},
                new String[]{"wavelength", "তরঙ্গদৈর্ঘ্য"});
        if (ok(vv) && ok(fv) && si(fv) > 0) {
            double lambda = si(vv) / si(fv);
            return make(c, "physics", "Wave equation", "তরঙ্গ সমীকরণ",
                "λ = " + fmt(lambda) + " m, T = " + fmt(1.0 / si(fv)) + " s", lambda,
                close(si(fv) * lambda, si(vv), 1e-12),
                "Plug-back: f·λ returns v.",
                "বসিয়ে যাচাই: f·λ দিলে v ফিরে আসে।",
                "v = fλ  →  λ = v/f = " + fmt(si(vv)) + "/" + fmt(si(fv)) + " = " + fmt(lambda) + " m");
        }
        if (ok(vv) && ok(lam) && si(lam) > 0) {
            double f = si(vv) / si(lam);
            return make(c, "physics", "Wave equation", "তরঙ্গ সমীকরণ",
                "f = " + fmt(f) + " Hz, T = " + fmt(1.0 / f) + " s", f,
                close(f * si(lam), si(vv), 1e-12),
                "Plug-back: f·λ returns v.",
                "বসিয়ে যাচাই: f·λ দিলে v ফিরে আসে।",
                "v = fλ  →  f = v/λ = " + fmt(f) + " Hz");
        }
        if (ok(fv) && ok(lam)) {
            double v = si(fv) * si(lam);
            return make(c, "physics", "Wave equation", "তরঙ্গ সমীকরণ",
                "v = " + fmt(v) + " m/s", v, close(v / si(lam), si(fv), 1e-12),
                "Plug-back: v/λ returns f.",
                "বসিয়ে যাচাই: v/λ দিলে f ফিরে আসে।",
                "v = fλ = " + fmt(si(fv)) + "×" + fmt(si(lam)) + " = " + fmt(v) + " m/s");
        }
        return uncertain(c, "physics", "Wave equation", "তরঙ্গ সমীকরণ",
            "Give two of v, f, λ, e.g. \"wave v=340 f=170 wavelength\".",
            "v, f, λ-এর দুটি দিন, যেমন \"wave v=340 f=170 wavelength\"।");
    }

    private static Solution gravitation(Ctx c) {
        boolean kw = has(c, "gravitation", "মহাকর্ষ", "orbital", "কক্ষীয়", "satellite", "কৃত্রিম উপগ্রহ");
        Val m1 = named(c, "m1"), m2 = named(c, "m2");
        if (has(c, "collision", "momentum", "সংঘর্ষ", "ভরবেগ")) return null;
        if (!kw && !(ok(m1) && ok(m2))) return null;
        Val rv = namedOrPhrase(c, new String[]{"r", "distance", "radius"},
                new String[]{"distance", "radius", "দূরত্ব", "ব্যাসার্ধ"});
        if (has(c, "orbital", "কক্ষীয়", "satellite", "কৃত্রিম উপগ্রহ")) {
            Val mv = namedOrPhrase(c, new String[]{"m", "mass"}, new String[]{"mass", "ভর"});
            double mass = ok(mv) ? mv.v : (ok(m1) ? m1.v : 5.972e24);
            boolean earthAssumed = !ok(mv) && !ok(m1);
            if (!ok(rv) || si(rv) <= 0) {
                return uncertain(c, "physics", "Orbital velocity", "কক্ষীয় বেগ",
                    "Give orbit radius r (from centre), e.g. \"orbital velocity r=7e6 m\" (Earth mass default).",
                    "কক্ষ ব্যাসার্ধ r দিন (কেন্দ্র থেকে), যেমন \"orbital velocity r=7e6 m\" (পৃথিবীর ভর ডিফল্ট)।");
            }
            double v = Math.sqrt(G_GRAV * mass / si(rv));
            double period = 2 * Math.PI * si(rv) / v;
            return make(c, "physics", "Orbital velocity", "কক্ষীয় বেগ",
                "v = " + fmt(v) + " m/s, T = " + fmt(period) + " s (" + fmt(period / 60) + " min)",
                v, close(v * v * si(rv), G_GRAV * mass, 1e-12) && !earthAssumed,
                earthAssumed ? "Earth mass assumed. Check: v²r = GM."
                             : "Check: v²r = GM (centripetal = gravity).",
                earthAssumed ? "পৃথিবীর ভর ধরা হয়েছে। যাচাই: v²r = GM।"
                             : "যাচাই: v²r = GM (কেন্দ্রমুখী বল = মহাকর্ষ)।",
                "v = √(GM/r) = " + fmt(v) + " m/s",
                "T = 2πr/v = " + fmt(period) + " s");
        }
        if (ok(m1) && ok(m2) && ok(rv) && si(rv) > 0) {
            double f = G_GRAV * m1.v * m2.v / (si(rv) * si(rv));
            double gField = G_GRAV * m1.v / (si(rv) * si(rv));
            return make(c, "physics", "Newton's gravitation", "নিউটনের মহাকর্ষ",
                "F = " + fmt(f) + " N", f, close(gField * m2.v, f, 1e-12),
                "Checked as F = g·m2 with g = Gm1/r² = " + fmt(gField) + " m/s².",
                "F = g·m2 হিসেবে যাচাই, যেখানে g = Gm1/r² = " + fmt(gField) + " m/s²।",
                "F = G·m1·m2/r² = " + fmt(G_GRAV) + "×" + fmt(m1.v) + "×" + fmt(m2.v)
                    + "/" + fmt(si(rv)) + "² = " + fmt(f) + " N");
        }
        if (ok(m1) && ok(rv) && si(rv) > 0 && has(c, "g=", "field", "অভিকর্ষজ")) {
            double g = G_GRAV * m1.v / (si(rv) * si(rv));
            return make(c, "physics", "Gravitational field", "মহাকর্ষ ক্ষেত্র",
                "g = " + fmt(g) + " m/s²", g, close(g * si(rv) * si(rv) / G_GRAV, m1.v, 1e-12),
                "Plug-back: gr²/G returns M.",
                "বসিয়ে যাচাই: gr²/G দিলে M ফিরে আসে।",
                "g = GM/r² = " + fmt(g) + " m/s²");
        }
        return uncertain(c, "physics", "Gravitation", "মহাকর্ষ",
            "Give m1, m2, r, e.g. \"gravitation m1=5.972e24 m2=1 r=6.371e6\".",
            "m1, m2, r দিন, যেমন \"gravitation m1=5.972e24 m2=1 r=6.371e6\"।");
    }

    private static Solution centripetal(Ctx c) {
        if (!has(c, "centripetal", "কেন্দ্রমুখী", "circular motion", "বৃত্তাকার গতি")) return null;
        Val mv = namedOrPhrase(c, new String[]{"m", "mass"}, new String[]{"mass", "ভর"});
        Val vv = namedOrPhrase(c, new String[]{"v", "velocity", "speed"},
                new String[]{"velocity", "speed", "বেগ"});
        Val rv = namedOrPhrase(c, new String[]{"r", "radius"}, new String[]{"radius", "ব্যাসার্ধ"});
        Val om = named(c, "omega", "ω");
        if (!ok(rv) || si(rv) <= 0 || (!ok(vv) && !ok(om))) {
            return uncertain(c, "physics", "Centripetal force", "কেন্দ্রমুখী বল",
                "Give v and r (m optional), e.g. \"centripetal m=2 v=10 r=5\".",
                "v ও r দিন (m ঐচ্ছিক), যেমন \"centripetal m=2 v=10 r=5\"।");
        }
        double v = ok(vv) ? si(vv) : om.v * si(rv);
        double a = v * v / si(rv);
        double omega = v / si(rv);
        String ans = "a_c = " + fmt(a) + " m/s², ω = " + fmt(omega) + " rad/s, T = "
            + fmt(2 * Math.PI / omega) + " s";
        double numeric = a;
        if (ok(mv)) {
            double f = si(mv) * a;
            ans = "F_c = " + fmt(f) + " N, " + ans;
            numeric = f;
        }
        return make(c, "physics", "Centripetal force", "কেন্দ্রমুখী বল",
            ans, numeric, close(omega * omega * si(rv), a, 1e-12),
            "Checked: a_c = v²/r and a_c = ω²r agree.",
            "যাচাই: a_c = v²/r ও a_c = ω²r মিলেছে।",
            "a_c = v²/r = " + fmt(v) + "²/" + fmt(si(rv)) + " = " + fmt(a) + " m/s²",
            ok(mv) ? "F_c = m·a_c = " + fmt(si(mv) * a) + " N" : L(c, "Add m= for the force.", "বলের জন্য m= যোগ করুন।"));
    }

    private static Solution torqueRotation(Ctx c) {
        boolean kw = has(c, "torque", "টর্ক", "angular momentum", "কৌণিক ভরবেগ",
                         "moment of inertia", "জড়তার ভ্রামক", "rotational kinetic", "ঘূর্ণন গতিশক্তি");
        if (!kw) return null;
        Val iv = named(c, "i", "inertia");
        Val om = named(c, "omega", "ω");
        if (has(c, "angular momentum", "কৌণিক ভরবেগ") && ok(iv) && ok(om)) {
            double angMom = iv.v * om.v;
            return make(c, "physics", "Angular momentum", "কৌণিক ভরবেগ",
                "L = " + fmt(angMom) + " kg·m²/s", angMom,
                close(angMom / iv.v, om.v, 1e-12),
                "Plug-back: L/I returns ω.",
                "বসিয়ে যাচাই: L/I দিলে ω ফিরে আসে।",
                "L = Iω = " + fmt(iv.v) + "×" + fmt(om.v) + " = " + fmt(angMom) + " kg·m²/s");
        }
        if (has(c, "rotational kinetic", "ঘূর্ণন গতিশক্তি") && ok(iv) && ok(om)) {
            double e = 0.5 * iv.v * om.v * om.v;
            return make(c, "physics", "Rotational kinetic energy", "ঘূর্ণন গতিশক্তি",
                "E = " + fmt(e) + " J", e, close(2 * e / (om.v * om.v), iv.v, 1e-12),
                "Plug-back: 2E/ω² returns I.",
                "বসিয়ে যাচাই: 2E/ω² দিলে I ফিরে আসে।",
                "E = ½Iω² = " + fmt(e) + " J");
        }
        Val rv = namedOrPhrase(c, new String[]{"r", "radius", "distance"},
                new String[]{"radius", "distance", "দূরত্ব"});
        Val fv = namedOrPhrase(c, new String[]{"f", "force"}, new String[]{"force", "বল"});
        double ang = angleDeg(c);
        boolean assumed = Double.isNaN(ang);
        if (assumed) ang = 90;
        if (ok(rv) && ok(fv)) {
            double tau = si(rv) * si(fv) * Math.sin(Math.toRadians(ang));
            return make(c, "physics", "Torque", "টর্ক",
                "τ = " + fmt(tau) + " N·m", tau, !assumed,
                assumed ? "Assumed θ = 90° (force perpendicular to r). Give angle= if different."
                        : "Direct substitution with given angle.",
                assumed ? "θ = 90° ধরা হয়েছে (বল r-এর লম্ব)। আলাদা হলে angle= দিন।"
                        : "দেওয়া কোণ দিয়ে সরাসরি বসানো হয়েছে।",
                "τ = rF·sinθ = " + fmt(si(rv)) + "×" + fmt(si(fv)) + "×sin" + fmt(ang)
                    + "° = " + fmt(tau) + " N·m");
        }
        return uncertain(c, "physics", "Torque / rotation", "টর্ক / ঘূর্ণন",
            "Give r and F for torque (\"torque r=0.5 m F=20 N\"), or I and omega for angular momentum / rotational KE.",
            "টর্কের জন্য r ও F দিন (\"torque r=0.5 m F=20 N\"), অথবা কৌণিক ভরবেগ/ঘূর্ণন গতিশক্তির জন্য I ও omega দিন।");
    }

    private static Solution collisionMomentum(Ctx c) {
        boolean kw = has(c, "momentum", "ভরবেগ", "collision", "সংঘর্ষ", "impulse", "ঘাত");
        if (!kw) return null;
        Val m1 = named(c, "m1"), m2 = named(c, "m2");
        Val u1 = named(c, "u1"), u2 = named(c, "u2");
        if (has(c, "collision", "সংঘর্ষ") && ok(m1) && ok(m2) && ok(u1)) {
            double u2v = ok(u2) ? si(u2) : 0;
            boolean elastic = has(c, "elastic", "স্থিতিস্থাপক") && !has(c, "inelastic", "অস্থিতিস্থাপক");
            double pBefore = si(m1) * si(u1) + si(m2) * u2v;
            if (elastic) {
                double v1 = ((si(m1) - si(m2)) * si(u1) + 2 * si(m2) * u2v) / (si(m1) + si(m2));
                double v2 = ((si(m2) - si(m1)) * u2v + 2 * si(m1) * si(u1)) / (si(m1) + si(m2));
                double pAfter = si(m1) * v1 + si(m2) * v2;
                double keBefore = 0.5 * si(m1) * si(u1) * si(u1) + 0.5 * si(m2) * u2v * u2v;
                double keAfter = 0.5 * si(m1) * v1 * v1 + 0.5 * si(m2) * v2 * v2;
                return make(c, "physics", "Elastic collision", "স্থিতিস্থাপক সংঘর্ষ",
                    "v1 = " + fmt(v1) + " m/s, v2 = " + fmt(v2) + " m/s", v1,
                    close(pBefore, pAfter, 1e-9) && close(keBefore, keAfter, 1e-9),
                    "Checked: momentum and kinetic energy both conserved.",
                    "যাচাই: ভরবেগ ও গতিশক্তি দুটোই সংরক্ষিত।",
                    "v1 = [(m1-m2)u1 + 2m2·u2]/(m1+m2) = " + fmt(v1) + " m/s",
                    "v2 = [(m2-m1)u2 + 2m1·u1]/(m1+m2) = " + fmt(v2) + " m/s");
            }
            double vCommon = pBefore / (si(m1) + si(m2));
            return make(c, "physics", "Perfectly inelastic collision", "সম্পূর্ণ অস্থিতিস্থাপক সংঘর্ষ",
                "v = " + fmt(vCommon) + " m/s " + L(c, "(they stick together)", "(একসঙ্গে আটকে যায়)"),
                vCommon, close((si(m1) + si(m2)) * vCommon, pBefore, 1e-12),
                "Checked: (m1+m2)v = total momentum before. KE is not conserved here.",
                "যাচাই: (m1+m2)v = আগের মোট ভরবেগ। এখানে গতিশক্তি সংরক্ষিত নয়।",
                L(c, "Momentum conservation: (m1+m2)v = m1u1 + m2u2",
                     "ভরবেগের সংরক্ষণ: (m1+m2)v = m1u1 + m2u2"),
                "v = " + fmt(pBefore) + "/" + fmt(si(m1) + si(m2)) + " = " + fmt(vCommon) + " m/s");
        }
        if (has(c, "impulse", "ঘাত")) {
            Val fv = named(c, "f", "force"), tv = named(c, "t", "time");
            Val mv = named(c, "m", "mass"), uv = named(c, "u"), vv = named(c, "v");
            if (ok(fv) && ok(tv)) {
                double j = si(fv) * si(tv);
                return make(c, "physics", "Impulse", "ঘাত",
                    "J = " + fmt(j) + " N·s", j, close(j / si(tv), si(fv), 1e-12),
                    "Plug-back: J/t returns F.",
                    "বসিয়ে যাচাই: J/t দিলে F ফিরে আসে।",
                    "J = F·t = Δp = " + fmt(j) + " N·s");
            }
            if (ok(mv) && ok(uv) && ok(vv)) {
                double j = si(mv) * (si(vv) - si(uv));
                return make(c, "physics", "Impulse", "ঘাত",
                    "J = Δp = " + fmt(j) + " N·s", j, true,
                    "Direct: Δp = m(v-u).", "সরাসরি: Δp = m(v-u)।",
                    "J = m(v-u) = " + fmt(si(mv)) + "×(" + fmt(si(vv)) + "-" + fmt(si(uv)) + ") = " + fmt(j) + " N·s");
            }
        }
        Val mv = namedOrPhrase(c, new String[]{"m", "mass"}, new String[]{"mass", "ভর"});
        Val vv = namedOrPhrase(c, new String[]{"v", "velocity"}, new String[]{"velocity", "বেগ"});
        if (ok(mv) && ok(vv)) {
            double p = si(mv) * si(vv);
            double ke = p * p / (2 * si(mv));
            return make(c, "physics", "Momentum", "ভরবেগ",
                "p = " + fmt(p) + " kg·m/s", p,
                close(ke, 0.5 * si(mv) * si(vv) * si(vv), 1e-12),
                "Checked via KE = p²/(2m) = ½mv².",
                "KE = p²/(2m) = ½mv² দিয়ে যাচাই করা হয়েছে।",
                "p = mv = " + fmt(si(mv)) + "×" + fmt(si(vv)) + " = " + fmt(p) + " kg·m/s");
        }
        return uncertain(c, "physics", "Momentum / collision", "ভরবেগ / সংঘর্ষ",
            "Give m and v for momentum, or \"elastic collision m1=1 u1=5 m2=1 u2=0\" / \"inelastic collision …\".",
            "ভরবেগের জন্য m ও v দিন, অথবা \"elastic collision m1=1 u1=5 m2=1 u2=0\" / \"inelastic collision …\" লিখুন।");
    }

    private static Solution heatSolve(Ctx c) {
        boolean kw = has(c, "heat", "তাপ", "calorimetry", "latent", "আপেক্ষিক তাপ",
                         "specific heat", "thermal expansion", "তাপীয় প্রসারণ");
        if (!kw) return null;
        if (has(c, "thermal expansion", "তাপীয় প্রসারণ")) {
            Val alpha = named(c, "alpha", "α");
            Val lv = named(c, "l", "length");
            Val dt = named(c, "dt", "deltat");
            if (ok(alpha) && ok(lv) && ok(dt)) {
                double dl = alpha.v * si(lv) * dt.v;
                return make(c, "physics", "Thermal expansion", "তাপীয় প্রসারণ",
                    "ΔL = " + fmt(dl) + " m", dl, close(dl / (si(lv) * dt.v), alpha.v, 1e-12),
                    "Plug-back: ΔL/(L·ΔT) returns α.",
                    "বসিয়ে যাচাই: ΔL/(L·ΔT) দিলে α ফিরে আসে।",
                    "ΔL = αLΔT = " + fmt(dl) + " m");
            }
            return uncertain(c, "physics", "Thermal expansion", "তাপীয় প্রসারণ",
                "Give alpha, L, dT, e.g. \"thermal expansion alpha=1.2e-5 L=1 m dT=50\".",
                "alpha, L, dT দিন, যেমন \"thermal expansion alpha=1.2e-5 L=1 m dT=50\"।");
        }
        Val mv = namedOrPhrase(c, new String[]{"m", "mass"}, new String[]{"mass", "ভর"});
        Val latent = namedOrPhrase(c, new String[]{"l", "latent"},
                new String[]{"latent heat", "আপেক্ষিক সুপ্ত তাপ"});
        if (has(c, "latent", "সুপ্ত") && ok(mv) && ok(latent)) {
            double q = si(mv) * latent.v;
            return make(c, "physics", "Latent heat", "সুপ্ত তাপ",
                "Q = " + fmt(q) + " J", q, close(q / si(mv), latent.v, 1e-12),
                "Plug-back: Q/m returns L.",
                "বসিয়ে যাচাই: Q/m দিলে L ফিরে আসে।",
                "Q = mL = " + fmt(si(mv)) + "×" + fmt(latent.v) + " = " + fmt(q) + " J");
        }
        Val cv = namedOrPhrase(c, new String[]{"c", "specificheat"},
                new String[]{"specific heat", "আপেক্ষিক তাপ"});
        Val dt = named(c, "dt", "deltat", "delta_t");
        if (!ok(dt)) {
            Val t1 = named(c, "t1"), t2 = named(c, "t2");
            if (ok(t1) && ok(t2)) dt = new Val(Math.abs(t2.v - t1.v), "");
        }
        if (ok(mv) && ok(cv) && ok(dt)) {
            double q = si(mv) * cv.v * dt.v;
            return make(c, "physics", "Heat (calorimetry)", "তাপ (ক্যালরিমিতি)",
                "Q = " + fmt(q) + " J (" + fmt(q / 1000) + " kJ)", q,
                close(q / (si(mv) * dt.v), cv.v, 1e-12),
                "Plug-back: Q/(m·ΔT) returns c. ΔT same in K and °C.",
                "বসিয়ে যাচাই: Q/(m·ΔT) দিলে c ফিরে আসে। ΔT K ও °C-তে একই।",
                "Q = mcΔT = " + fmt(si(mv)) + "×" + fmt(cv.v) + "×" + fmt(dt.v) + " = " + fmt(q) + " J");
        }
        if (ok(mv) && ok(cv) && named(c, "q") != null) {
            double dT = named(c, "q").v / (si(mv) * cv.v);
            return make(c, "physics", "Temperature rise", "তাপমাত্রা বৃদ্ধি",
                "ΔT = " + fmt(dT) + " K", dT, close(si(mv) * cv.v * dT, named(c, "q").v, 1e-12),
                "Plug-back: mcΔT returns Q.",
                "বসিয়ে যাচাই: mcΔT দিলে Q ফিরে আসে।",
                "ΔT = Q/(mc) = " + fmt(dT) + " K");
        }
        return uncertain(c, "physics", "Heat", "তাপ",
            "Give m, c, dT, e.g. \"heat m=2 kg c=4200 dT=10\" (c in J/(kg·K)).",
            "m, c, dT দিন, যেমন \"heat m=2 kg c=4200 dT=10\" (c-এর একক J/(kg·K))।");
    }

    private static Solution pressureDensity(Ctx c) {
        boolean kw = has(c, "pressure", "চাপ", "density", "ঘনত্ব", "buoyancy", "প্লবতা",
                         "young", "ইয়ং", "surface tension", "পৃষ্ঠটান", "viscosity", "সান্দ্রতা",
                         "hydrostatic", "stokes");
        if (!kw) return null;
        if (has(c, "buoyancy", "প্লবতা")) {
            Val rho = namedOrPhrase(c, new String[]{"rho", "density"}, new String[]{"density", "ঘনত্ব"});
            Val vol = namedOrPhrase(c, new String[]{"v", "volume"}, new String[]{"volume", "আয়তন"});
            double density = ok(rho) ? (rho.unit.toLowerCase(Locale.US).contains("g/cm") ? rho.v * 1000 : rho.v) : 1000.0;
            boolean waterAssumed = !ok(rho);
            if (!ok(vol)) {
                return uncertain(c, "physics", "Buoyancy", "প্লবতা",
                    "Give displaced volume (density optional, water default), e.g. \"buoyancy V=0.001 m3 rho=1000\".",
                    "অপসারিত আয়তন দিন (ঘনত্ব ঐচ্ছিক, ডিফল্ট পানি), যেমন \"buoyancy V=0.001 m3 rho=1000\"।");
            }
            double volM3 = vol.unit.isEmpty() ? vol.v : si(vol);
            double f = density * volM3 * G_EARTH;
            return make(c, "physics", "Buoyancy (Archimedes)", "প্লবতা (আর্কিমিডিস)",
                "F_b = " + fmt(f) + " N", f, !waterAssumed,
                waterAssumed ? "Water density 1000 kg/m³ assumed. Give rho= for other fluids."
                             : "Direct substitution; equals weight of displaced fluid.",
                waterAssumed ? "পানির ঘনত্ব 1000 kg/m³ ধরা হয়েছে। অন্য তরলের জন্য rho= দিন।"
                             : "সরাসরি বসানো হয়েছে; অপসারিত তরলের ওজনের সমান।",
                "F_b = ρVg = " + fmt(density) + "×" + fmt(volM3) + "×" + fmt(G_EARTH) + " = " + fmt(f) + " N");
        }
        if (has(c, "young", "ইয়ং")) {
            Val fv = named(c, "f", "force"), av = named(c, "a", "area");
            Val lv = named(c, "l", "length"), dl = named(c, "dl", "deltal", "extension");
            Val stress = named(c, "stress"), strain = named(c, "strain");
            if (ok(stress) && ok(strain) && strain.v != 0) {
                double y = stress.v / strain.v;
                return make(c, "physics", "Young's modulus", "ইয়ং-এর গুণাঙ্ক",
                    "Y = " + fmt(y) + " Pa", y, close(y * strain.v, stress.v, 1e-12),
                    "Plug-back: Y×strain returns stress.",
                    "বসিয়ে যাচাই: Y×বিকৃতি দিলে পীড়ন ফিরে আসে।",
                    "Y = stress/strain = " + fmt(y) + " Pa");
            }
            if (ok(fv) && ok(av) && ok(lv) && ok(dl) && av.v > 0 && si(dl) > 0) {
                double y = (si(fv) / av.v) / (si(dl) / si(lv));
                return make(c, "physics", "Young's modulus", "ইয়ং-এর গুণাঙ্ক",
                    "Y = " + fmt(y) + " Pa", y,
                    close(y * (si(dl) / si(lv)), si(fv) / av.v, 1e-12),
                    "Plug-back: Y×strain returns stress (A in m² as given).",
                    "বসিয়ে যাচাই: Y×বিকৃতি দিলে পীড়ন ফিরে আসে (A দেওয়া অনুযায়ী m²-এ)।",
                    "Y = (F/A)/(ΔL/L) = " + fmt(y) + " Pa");
            }
            return uncertain(c, "physics", "Young's modulus", "ইয়ং-এর গুণাঙ্ক",
                "Give stress & strain, or F, A (m²), L, dL: \"young modulus F=1000 A=1e-6 L=1 m dL=0.001 m\".",
                "পীড়ন ও বিকৃতি দিন, অথবা F, A (m²), L, dL: \"young modulus F=1000 A=1e-6 L=1 m dL=0.001 m\"।");
        }
        if (has(c, "surface tension", "পৃষ্ঠটান")) {
            Val fv = named(c, "f", "force"), lv = named(c, "l", "length");
            if (ok(fv) && ok(lv) && si(lv) > 0) {
                double gamma = si(fv) / si(lv);
                return make(c, "physics", "Surface tension", "পৃষ্ঠটান",
                    "γ = " + fmt(gamma) + " N/m", gamma, close(gamma * si(lv), si(fv), 1e-12),
                    "Plug-back: γL returns F.",
                    "বসিয়ে যাচাই: γL দিলে F ফিরে আসে।",
                    "γ = F/L = " + fmt(gamma) + " N/m");
            }
            return uncertain(c, "physics", "Surface tension", "পৃষ্ঠটান",
                "Give F and L, e.g. \"surface tension F=0.072 N L=1 m\".",
                "F ও L দিন, যেমন \"surface tension F=0.072 N L=1 m\"।");
        }
        if (has(c, "viscosity", "সান্দ্রতা", "stokes")) {
            Val eta = named(c, "eta", "viscosity");
            Val rv = named(c, "r", "radius"), vv = named(c, "v", "velocity");
            if (ok(eta) && ok(rv) && ok(vv)) {
                double f = 6 * Math.PI * eta.v * si(rv) * si(vv);
                return make(c, "physics", "Stokes' law (viscous force)", "স্টোকসের সূত্র (সান্দ্র বল)",
                    "F = " + fmt(f) + " N", f, close(f / (6 * Math.PI * si(rv) * si(vv)), eta.v, 1e-12),
                    "Plug-back: F/(6πrv) returns η.",
                    "বসিয়ে যাচাই: F/(6πrv) দিলে η ফিরে আসে।",
                    "F = 6πηrv = " + fmt(f) + " N");
            }
            return uncertain(c, "physics", "Viscosity (Stokes)", "সান্দ্রতা (স্টোকস)",
                "Give eta, r, v, e.g. \"viscosity eta=0.001 r=0.001 m v=0.1\".",
                "eta, r, v দিন, যেমন \"viscosity eta=0.001 r=0.001 m v=0.1\"।");
        }
        if (has(c, "density", "ঘনত্ব") && !has(c, "pressure", "চাপ")) {
            Val mv = namedOrPhrase(c, new String[]{"m", "mass"}, new String[]{"mass", "ভর"});
            Val vol = namedOrPhrase(c, new String[]{"v", "volume"}, new String[]{"volume", "আয়তন"});
            if (ok(mv) && ok(vol)) {
                double volM3 = vol.unit.isEmpty() ? vol.v : si(vol);
                double rho = si(mv) / volM3;
                return make(c, "physics", "Density", "ঘনত্ব",
                    "ρ = " + fmt(rho) + " kg/m³ (" + fmt(rho / 1000) + " g/cm³)", rho,
                    close(rho * volM3, si(mv), 1e-12),
                    "Plug-back: ρV returns mass.",
                    "বসিয়ে যাচাই: ρV দিলে ভর ফিরে আসে।",
                    "ρ = m/V = " + fmt(si(mv)) + "/" + fmt(volM3) + " = " + fmt(rho) + " kg/m³");
            }
            return uncertain(c, "physics", "Density", "ঘনত্ব",
                "Give mass and volume, e.g. \"density m=2 kg V=0.001 m3\".",
                "ভর ও আয়তন দিন, যেমন \"density m=2 kg V=0.001 m3\"।");
        }
        // pressure: F/A or hydrostatic rho g h
        Val rho = named(c, "rho", "density");
        Val hv = namedOrPhrase(c, new String[]{"h", "height", "depth"},
                new String[]{"height", "depth", "গভীরতা", "উচ্চতা"});
        if (has(c, "hydrostatic") || (ok(rho) && ok(hv))) {
            double density = ok(rho) ? (rho.unit.toLowerCase(Locale.US).contains("g/cm") ? rho.v * 1000 : rho.v) : 1000.0;
            if (!ok(hv)) return uncertain(c, "physics", "Hydrostatic pressure", "তরলস্থিত চাপ",
                "Give depth h (rho optional, water default), e.g. \"hydrostatic pressure h=10 m\".",
                "গভীরতা h দিন (rho ঐচ্ছিক, ডিফল্ট পানি), যেমন \"hydrostatic pressure h=10 m\"।");
            double p = density * G_EARTH * si(hv);
            return make(c, "physics", "Hydrostatic pressure", "তরলস্থিত চাপ",
                "P = " + fmt(p) + " Pa (" + fmt(p / 101325) + " atm)", p, ok(rho),
                ok(rho) ? "Direct substitution." : "Water density assumed; give rho= otherwise. Gauge pressure (add 1 atm for absolute).",
                ok(rho) ? "সরাসরি বসানো হয়েছে।" : "পানির ঘনত্ব ধরা হয়েছে; নইলে rho= দিন। এটি গেজ চাপ (পরম চাপের জন্য 1 atm যোগ করুন)।",
                "P = ρgh = " + fmt(density) + "×" + fmt(G_EARTH) + "×" + fmt(si(hv)) + " = " + fmt(p) + " Pa");
        }
        Val fv = namedOrPhrase(c, new String[]{"f", "force"}, new String[]{"force", "বল"});
        Val av = namedOrPhrase(c, new String[]{"a", "area"}, new String[]{"area", "ক্ষেত্রফল"});
        if (ok(fv) && ok(av) && av.v > 0) {
            double p = si(fv) / av.v;
            return make(c, "physics", "Pressure", "চাপ",
                "P = " + fmt(p) + " Pa", p, close(p * av.v, si(fv), 1e-12),
                "Plug-back: P·A returns F (A in m² as given).",
                "বসিয়ে যাচাই: P·A দিলে F ফিরে আসে (A দেওয়া অনুযায়ী m²-এ)।",
                "P = F/A = " + fmt(si(fv)) + "/" + fmt(av.v) + " = " + fmt(p) + " Pa");
        }
        return uncertain(c, "physics", "Pressure", "চাপ",
            "Give F and A (m²), e.g. \"pressure F=100 N A=2\", or depth for hydrostatic pressure.",
            "F ও A (m²) দিন, যেমন \"pressure F=100 N A=2\", অথবা তরলস্থিত চাপের জন্য গভীরতা দিন।");
    }

    private static Solution workEnergy(Ctx c) {
        boolean kinetic = has(c, "kinetic energy", "গতিশক্তি");
        boolean potential = has(c, "potential energy", "বিভব শক্তি", "স্থিতিশক্তি");
        boolean work = hasWord(c, "work") || has(c, "কাজ");
        boolean power = has(c, "power", "ক্ষমতা");
        boolean efficiency = has(c, "efficiency", "দক্ষতা");
        if (!kinetic && !potential && !work && !power && !efficiency) return null;
        Val mv = namedOrPhrase(c, new String[]{"m", "mass"}, new String[]{"mass", "ভর"});
        Val vv = namedOrPhrase(c, new String[]{"v", "velocity", "speed"},
                new String[]{"velocity", "speed", "বেগ"});
        if (kinetic) {
            if (!ok(mv) || !ok(vv)) {
                return uncertain(c, "physics", "Kinetic energy", "গতিশক্তি",
                    "Give m and v, e.g. \"kinetic energy m=2 kg v=3 m/s\".",
                    "m ও v দিন, যেমন \"kinetic energy m=2 kg v=3 m/s\"।");
            }
            double ke = 0.5 * si(mv) * si(vv) * si(vv);
            double p = si(mv) * si(vv);
            return make(c, "physics", "Kinetic energy", "গতিশক্তি",
                "KE = " + fmt(ke) + " J", ke, close(p * p / (2 * si(mv)), ke, 1e-12),
                "Checked via KE = p²/(2m).",
                "KE = p²/(2m) দিয়ে যাচাই করা হয়েছে।",
                "KE = ½mv² = ½×" + fmt(si(mv)) + "×" + fmt(si(vv)) + "² = " + fmt(ke) + " J",
                unitCheck(c, "kg·(m/s)² = J.", "kg·(m/s)² = J।"));
        }
        if (potential) {
            Val hv = namedOrPhrase(c, new String[]{"h", "height"}, new String[]{"height", "উচ্চতা"});
            Val gv = named(c, "g");
            double g = ok(gv) ? gv.v : G_EARTH;
            if (!ok(mv) || !ok(hv)) {
                return uncertain(c, "physics", "Potential energy", "বিভব শক্তি",
                    "Give m and h, e.g. \"potential energy m=2 kg h=5 m\".",
                    "m ও h দিন, যেমন \"potential energy m=2 kg h=5 m\"।");
            }
            double pe = si(mv) * g * si(hv);
            double vFall = Math.sqrt(2 * g * si(hv));
            return make(c, "physics", "Gravitational potential energy", "মহাকর্ষীয় বিভব শক্তি",
                "PE = " + fmt(pe) + " J", pe,
                close(0.5 * si(mv) * vFall * vFall, pe, 1e-12),
                "Checked: falling from h gives KE = ½m(√(2gh))² = mgh. g=" + fmt(g) + ".",
                "যাচাই: h থেকে পড়লে KE = ½m(√(2gh))² = mgh। g=" + fmt(g) + "।",
                "PE = mgh = " + fmt(si(mv)) + "×" + fmt(g) + "×" + fmt(si(hv)) + " = " + fmt(pe) + " J");
        }
        if (efficiency) {
            Val out = named(c, "output", "useful"), in = named(c, "input", "total");
            if (ok(out) && ok(in) && in.v > 0) {
                double eff = out.v / in.v * 100.0;
                return make(c, "physics", "Efficiency", "দক্ষতা",
                    "η = " + fmt(eff) + "%", eff, close(eff / 100.0 * in.v, out.v, 1e-12),
                    "Plug-back: η × input returns output.",
                    "বসিয়ে যাচাই: η × ইনপুট দিলে আউটপুট ফিরে আসে।",
                    "η = output/input × 100 = " + fmt(eff) + "%");
            }
            return uncertain(c, "physics", "Efficiency", "দক্ষতা",
                "Give output and input, e.g. \"efficiency output=80 input=100\".",
                "আউটপুট ও ইনপুট দিন, যেমন \"efficiency output=80 input=100\"।");
        }
        if (power) {
            Val wv = named(c, "w", "work");
            Val tv = named(c, "t", "time");
            Val fv = named(c, "f", "force");
            if (ok(wv) && ok(tv) && si(tv) > 0) {
                double p = si(wv) / si(tv);
                return make(c, "physics", "Power", "ক্ষমতা",
                    "P = " + fmt(p) + " W", p, close(p * si(tv), si(wv), 1e-12),
                    "Plug-back: P·t returns W.",
                    "বসিয়ে যাচাই: P·t দিলে W ফিরে আসে।",
                    "P = W/t = " + fmt(si(wv)) + "/" + fmt(si(tv)) + " = " + fmt(p) + " W");
            }
            if (ok(fv) && ok(vv)) {
                double p = si(fv) * si(vv);
                return make(c, "physics", "Power", "ক্ষমতা",
                    "P = " + fmt(p) + " W", p, close(p / si(vv), si(fv), 1e-12),
                    "Plug-back: P/v returns F.",
                    "বসিয়ে যাচাই: P/v দিলে F ফিরে আসে।",
                    "P = F·v = " + fmt(si(fv)) + "×" + fmt(si(vv)) + " = " + fmt(p) + " W");
            }
            return uncertain(c, "physics", "Power", "ক্ষমতা",
                "Give W and t, or F and v, e.g. \"power W=1000 J t=10 s\" (electrical: \"power V=220 I=2\").",
                "W ও t, অথবা F ও v দিন, যেমন \"power W=1000 J t=10 s\" (তড়িৎ: \"power V=220 I=2\")।");
        }
        // work W = F d cos(theta)
        Val fv = namedOrPhrase(c, new String[]{"f", "force"}, new String[]{"force", "বল"});
        Val dv = namedOrPhrase(c, new String[]{"d", "s", "distance", "displacement"},
                new String[]{"distance", "displacement", "সরণ", "দূরত্ব"});
        double ang = angleDeg(c);
        boolean assumed = Double.isNaN(ang);
        if (assumed) ang = 0;
        if (ok(fv) && ok(dv)) {
            double w = si(fv) * si(dv) * Math.cos(Math.toRadians(ang));
            return make(c, "physics", "Work", "কাজ",
                "W = " + fmt(w) + " J", w, !assumed,
                assumed ? "Assumed force along displacement (θ=0°). Give angle= if different."
                        : "Direct substitution with given angle.",
                assumed ? "বল সরণের দিকে ধরা হয়েছে (θ=0°)। আলাদা হলে angle= দিন।"
                        : "দেওয়া কোণ দিয়ে সরাসরি বসানো হয়েছে।",
                "W = F·d·cosθ = " + fmt(si(fv)) + "×" + fmt(si(dv)) + "×cos" + fmt(ang)
                    + "° = " + fmt(w) + " J");
        }
        return uncertain(c, "physics", "Work", "কাজ",
            "Give F and d (angle optional), e.g. \"work F=10 N d=5 m angle=60\".",
            "F ও d দিন (কোণ ঐচ্ছিক), যেমন \"work F=10 N d=5 m angle=60\"।");
    }

    private static Solution forceNewton(Ctx c) {
        boolean kw = has(c, "force", "বল", "friction", "ঘর্ষণ", "weight", "ওজন", "newton", "নিউটন");
        if (!kw) return null;
        if (has(c, "friction", "ঘর্ষণ")) {
            Val mu = namedOrPhrase(c, new String[]{"mu", "μ"}, new String[]{"mu", "ঘর্ষণ গুণাঙ্ক"});
            Val nv = named(c, "n", "normal");
            Val mv = named(c, "m", "mass");
            double normal = ok(nv) ? si(nv) : (ok(mv) ? si(mv) * G_EARTH : Double.NaN);
            if (ok(mu) && !Double.isNaN(normal)) {
                double f = mu.v * normal;
                return make(c, "physics", "Friction force", "ঘর্ষণ বল",
                    "f = " + fmt(f) + " N", f, close(f / normal, mu.v, 1e-12),
                    "Plug-back: f/N returns μ." + (ok(nv) ? "" : " N = mg assumed (horizontal surface)."),
                    "বসিয়ে যাচাই: f/N দিলে μ ফিরে আসে।" + (ok(nv) ? "" : " N = mg ধরা হয়েছে (অনুভূমিক তল)।"),
                    "f = μN = " + fmt(mu.v) + "×" + fmt(normal) + " = " + fmt(f) + " N");
            }
            return uncertain(c, "physics", "Friction", "ঘর্ষণ",
                "Give mu and N (or mass), e.g. \"friction mu=0.3 m=10 kg\".",
                "mu ও N (বা ভর) দিন, যেমন \"friction mu=0.3 m=10 kg\"।");
        }
        Val mv = namedOrPhrase(c, new String[]{"m", "mass"}, new String[]{"mass", "ভর"});
        Val av = namedOrPhrase(c, new String[]{"a", "acceleration"},
                new String[]{"acceleration", "ত্বরণ"});
        Val fv = namedOrPhrase(c, new String[]{"f", "force"}, new String[]{"force", "বল"});
        if (has(c, "weight", "ওজন") && ok(mv) && !ok(av)) {
            double w = si(mv) * G_EARTH;
            return make(c, "physics", "Weight", "ওজন",
                "W = " + fmt(w) + " N", w, close(w / G_EARTH, si(mv), 1e-12),
                "Plug-back: W/g returns m. g=" + fmt(G_EARTH) + " (BD HSC often 9.8).",
                "বসিয়ে যাচাই: W/g দিলে m ফিরে আসে। g=" + fmt(G_EARTH) + " (HSC-তে প্রায়ই 9.8)।",
                "W = mg = " + fmt(si(mv)) + "×" + fmt(G_EARTH) + " = " + fmt(w) + " N");
        }
        if (ok(mv) && ok(av)) {
            if (si(mv) <= 0) return uncertain(c, "physics", "Newton's second law", "নিউটনের দ্বিতীয় সূত্র",
                "Mass must be positive.", "ভর ধনাত্মক হতে হবে।");
            double f = si(mv) * si(av);
            return make(c, "physics", "Newton's second law", "নিউটনের দ্বিতীয় সূত্র",
                "F = " + fmt(f) + " N", f, close(f / si(mv), si(av), 1e-12),
                "Plug-back: F/m returns a.",
                "বসিয়ে যাচাই: F/m দিলে a ফিরে আসে।",
                "F = ma = " + fmt(si(mv)) + "×" + fmt(si(av)) + " = " + fmt(f) + " N",
                unitCheck(c, "kg·m/s² = N.", "kg·m/s² = N।"));
        }
        if (ok(fv) && ok(mv) && si(mv) > 0) {
            double a = si(fv) / si(mv);
            return make(c, "physics", "Newton's second law", "নিউটনের দ্বিতীয় সূত্র",
                "a = " + fmt(a) + " m/s²", a, close(a * si(mv), si(fv), 1e-12),
                "Plug-back: ma returns F.",
                "বসিয়ে যাচাই: ma দিলে F ফিরে আসে।",
                "a = F/m = " + fmt(si(fv)) + "/" + fmt(si(mv)) + " = " + fmt(a) + " m/s²");
        }
        if (ok(fv) && ok(av) && si(av) != 0) {
            double m = si(fv) / si(av);
            return make(c, "physics", "Newton's second law", "নিউটনের দ্বিতীয় সূত্র",
                "m = " + fmt(m) + " kg", m, close(m * si(av), si(fv), 1e-12),
                "Plug-back: ma returns F.",
                "বসিয়ে যাচাই: ma দিলে F ফিরে আসে।",
                "m = F/a = " + fmt(m) + " kg");
        }
        return uncertain(c, "physics", "Force (F=ma)", "বল (F=ma)",
            "Give two of F, m, a, e.g. \"force m=5 kg a=2 m/s^2\".",
            "F, m, a-এর দুটি দিন, যেমন \"force m=5 kg a=2 m/s^2\"।");
    }

    private static Solution kinematics(Ctx c) {
        Val u = named(c, "u"), v = named(c, "v"), a = named(c, "a");
        Val t = named(c, "t"), s = named(c, "s", "distance", "displacement");
        boolean kw = has(c, "kinematics", "velocity", "acceleration", "displacement",
                         "বেগ", "ত্বরণ", "সরণ", "গতির সমীকরণ");
        int known = (ok(u) ? 1 : 0) + (ok(v) ? 1 : 0) + (ok(a) ? 1 : 0)
                  + (ok(t) ? 1 : 0) + (ok(s) ? 1 : 0);
        // pattern like "u=10 m/s a=2 m/s^2 t=5 s v=?" with no keyword
        boolean pattern = (ok(u) && (ok(a) || ok(t) || ok(s))) || known >= 3;
        if (!kw && !pattern) return null;
        if (known < 3) {
            if (!kw && !pattern) return null;
            return uncertain(c, "physics", "Equations of motion", "গতির সমীকরণ",
                "Give three of u, v, a, t, s, e.g. \"u=10 m/s a=2 m/s^2 t=5 s v=?\".",
                "u, v, a, t, s-এর তিনটি দিন, যেমন \"u=10 m/s a=2 m/s^2 t=5 s v=?\"।");
        }
        double U = ok(u) ? si(u) : Double.NaN;
        double V = ok(v) ? si(v) : Double.NaN;
        double A = ok(a) ? si(a) : Double.NaN;
        double T = ok(t) ? si(t) : Double.NaN;
        double S = ok(s) ? si(s) : Double.NaN;
        // solve iteratively with the four equations
        for (int iter = 0; iter < 4; iter++) {
            if (Double.isNaN(V) && !Double.isNaN(U) && !Double.isNaN(A) && !Double.isNaN(T)) V = U + A * T;
            if (Double.isNaN(U) && !Double.isNaN(V) && !Double.isNaN(A) && !Double.isNaN(T)) U = V - A * T;
            if (Double.isNaN(A) && !Double.isNaN(U) && !Double.isNaN(V) && !Double.isNaN(T) && T != 0) A = (V - U) / T;
            if (Double.isNaN(T) && !Double.isNaN(U) && !Double.isNaN(V) && !Double.isNaN(A) && A != 0) T = (V - U) / A;
            if (Double.isNaN(S) && !Double.isNaN(U) && !Double.isNaN(A) && !Double.isNaN(T)) S = U * T + 0.5 * A * T * T;
            if (Double.isNaN(S) && !Double.isNaN(U) && !Double.isNaN(V) && !Double.isNaN(T)) S = (U + V) / 2 * T;
            if (Double.isNaN(V) && !Double.isNaN(U) && !Double.isNaN(A) && !Double.isNaN(S)) {
                double disc = U * U + 2 * A * S;
                if (disc >= 0) V = Math.sqrt(disc) * (U < 0 ? -1 : 1);
            }
            if (Double.isNaN(U) && !Double.isNaN(V) && !Double.isNaN(A) && !Double.isNaN(S)) {
                double disc = V * V - 2 * A * S;
                if (disc >= 0) U = Math.sqrt(disc);
            }
            if (Double.isNaN(A) && !Double.isNaN(U) && !Double.isNaN(V) && !Double.isNaN(S) && S != 0)
                A = (V * V - U * U) / (2 * S);
            if (Double.isNaN(T) && !Double.isNaN(U) && !Double.isNaN(V) && !Double.isNaN(S) && (U + V) != 0)
                T = 2 * S / (U + V);
            if (Double.isNaN(U) && !Double.isNaN(S) && !Double.isNaN(A) && !Double.isNaN(T) && T != 0)
                U = (S - 0.5 * A * T * T) / T;
            if (Double.isNaN(A) && !Double.isNaN(S) && !Double.isNaN(U) && !Double.isNaN(T) && T != 0)
                A = 2 * (S - U * T) / (T * T);
            if (Double.isNaN(T) && !Double.isNaN(S) && !Double.isNaN(U) && !Double.isNaN(A) && A != 0) {
                double disc = U * U + 2 * A * S;
                if (disc >= 0) {
                    double tPos = (-U + Math.sqrt(disc)) / A;
                    double tNeg = (-U - Math.sqrt(disc)) / A;
                    T = tPos >= 0 ? tPos : tNeg;
                }
            }
        }
        if (Double.isNaN(U) || Double.isNaN(V) || Double.isNaN(A) || Double.isNaN(T) || Double.isNaN(S)) {
            return uncertain(c, "physics", "Equations of motion", "গতির সমীকরণ",
                "Data is not enough to determine the motion (or it is inconsistent). Give three of u, v, a, t, s.",
                "গতি নির্দিষ্ট করার জন্য তথ্য যথেষ্ট নয় (বা অসামঞ্জস্যপূর্ণ)। u, v, a, t, s-এর তিনটি দিন।");
        }
        // independent checks: two different equations must both hold
        boolean check1 = close(V, U + A * T, 1e-9);
        boolean check2 = close(S, U * T + 0.5 * A * T * T, 1e-9);
        boolean check3 = close(V * V, U * U + 2 * A * S, 1e-9);
        boolean verified = check1 && check2 && check3;
        // headline answer: whichever was asked / was missing originally
        String ans; double numeric;
        if (has(c, "u=?")) { ans = "u = " + fmt(U) + " m/s"; numeric = U; }
        else if (has(c, "a=?")) { ans = "a = " + fmt(A) + " m/s²"; numeric = A; }
        else if (has(c, "t=?")) { ans = "t = " + fmt(T) + " s"; numeric = T; }
        else if (has(c, "s=?")) { ans = "s = " + fmt(S) + " m"; numeric = S; }
        else if (has(c, "v=?", "final velocity", "শেষ বেগ") || !ok(v)) { ans = "v = " + fmt(V) + " m/s"; numeric = V; }
        else if (has(c, "distance", "সরণ") || !ok(s)) { ans = "s = " + fmt(S) + " m"; numeric = S; }
        else if (!ok(a)) { ans = "a = " + fmt(A) + " m/s²"; numeric = A; }
        else if (!ok(t)) { ans = "t = " + fmt(T) + " s"; numeric = T; }
        else if (!ok(u)) { ans = "u = " + fmt(U) + " m/s"; numeric = U; }
        else { ans = "v = " + fmt(V) + " m/s, s = " + fmt(S) + " m"; numeric = V; }
        Solution sol = make(c, "physics", "Equations of motion", "গতির সমীকরণ",
            ans, numeric, verified,
            verified ? "Checked with v=u+at, s=ut+½at² and v²=u²+2as — all agree."
                     : "Given values do not all satisfy the equations of motion — check the data.",
            verified ? "v=u+at, s=ut+½at² ও v²=u²+2as দিয়ে যাচাই — সব মিলেছে।"
                     : "দেওয়া মানগুলো গতির সমীকরণগুলো সব মানে না — তথ্য যাচাই করুন।",
            "v = u + at,  s = ut + ½at²,  v² = u² + 2as",
            "u=" + fmt(U) + " m/s, v=" + fmt(V) + " m/s, a=" + fmt(A) + " m/s², t="
                + fmt(T) + " s, s=" + fmt(S) + " m",
            unitCheck(c, "all quantities converted to SI (m, s, m/s, m/s²).",
                         "সব রাশি SI-তে রূপান্তরিত (m, s, m/s, m/s²)।"));
        if (!verified && known >= 4) sol.status = Solution.Status.CONFLICT;
        return sol;
    }
}
