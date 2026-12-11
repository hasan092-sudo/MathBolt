package com.shahriar.mathbolt;
import java.util.*;

/** Scientific constants library (pure Java, no Android). Values are exact
 *  SI definitions or CODATA 2018/2022 measured values; the note says which.
 *  Const.insert is text that can be dropped into the calculator/solver. */
public class Constants {

    public static class Const {
        public String symbol, nameBn, nameEn, unit, category, note, insert;
        public double value;
        Const(String symbol, String nameBn, String nameEn, double value, String unit,
              String category, String note, String insert) {
            this.symbol = symbol; this.nameBn = nameBn; this.nameEn = nameEn; this.value = value;
            this.unit = unit; this.category = category; this.note = note; this.insert = insert;
        }
        public String toString() { return symbol + " = " + value + " " + unit; }
    }

    private static final List<Const> ALL = new ArrayList<>();

    private static String ins(double v) {
        String s = Double.toString(v);
        if (s.endsWith(".0")) s = s.substring(0, s.length() - 2);
        return "(" + s.replace('E', 'e') + ")";
    }
    private static void c(String sym, String bn, String en, double v, String unit, String cat, String note) {
        ALL.add(new Const(sym, bn, en, v, unit, cat, note, ins(v)));
    }
    private static void cIns(String sym, String bn, String en, double v, String unit, String cat, String note, String insert) {
        ALL.add(new Const(sym, bn, en, v, unit, cat, note, insert));
    }

    static {
        // ---------- universal / physical ----------
        String P = "physical";
        c("c", "শূন্য মাধ্যমে আলোর বেগ", "speed of light in vacuum", 299792458.0, "m/s", P, "exact (SI definition) / সঠিক মান (SI সংজ্ঞা)");
        c("G", "মহাকর্ষীয় ধ্রুবক", "gravitational constant", 6.67430e-11, "m³ kg⁻¹ s⁻²", P, "measured (CODATA)");
        c("h", "প্ল্যাংকের ধ্রুবক", "Planck constant", 6.62607015e-34, "J·s", P, "exact (SI definition)");
        c("ħ", "হ্রাসকৃত প্ল্যাংক ধ্রুবক (h/2π)", "reduced Planck constant", 1.054571817e-34, "J·s", P, "exact via h and π");
        c("e", "মৌলিক আধান", "elementary charge", 1.602176634e-19, "C", P, "exact (SI definition)");
        c("mₑ", "ইলেকট্রনের ভর", "electron mass", 9.1093837015e-31, "kg", P, "measured (CODATA)");
        c("mₚ", "প্রোটনের ভর", "proton mass", 1.67262192369e-27, "kg", P, "measured (CODATA)");
        c("mₙ", "নিউট্রনের ভর", "neutron mass", 1.67492749804e-27, "kg", P, "measured (CODATA)");
        c("m_μ", "মিউয়নের ভর", "muon mass", 1.883531627e-28, "kg", P, "measured (CODATA)");
        c("Nₐ", "অ্যাভোগাড্রো সংখ্যা", "Avogadro constant", 6.02214076e23, "mol⁻¹", P, "exact (SI definition)");
        c("k_B", "বোল্টজম্যান ধ্রুবক", "Boltzmann constant", 1.380649e-23, "J/K", P, "exact (SI definition)");
        c("R", "সার্বজনীন গ্যাস ধ্রুবক", "molar gas constant", 8.314462618, "J/(mol·K)", P, "exact via Nₐ·k_B; also 0.082057 L·atm/(mol·K)");
        c("ε₀", "শূন্য মাধ্যমের ভেদনযোগ্যতা", "vacuum permittivity", 8.8541878128e-12, "F/m", P, "measured (CODATA)");
        c("μ₀", "শূন্য মাধ্যমের চৌম্বক ভেদ্যতা", "vacuum permeability", 1.25663706212e-6, "N/A²", P, "measured (CODATA); ≈ 4π×10⁻⁷");
        c("k_e", "কুলম্বের ধ্রুবক (1/4πε₀)", "Coulomb constant", 8.9875517873681764e9, "N·m²/C²", P, "from ε₀; school value 9×10⁹");
        c("σ", "স্টেফান-বোল্টজম্যান ধ্রুবক", "Stefan–Boltzmann constant", 5.670374419e-8, "W/(m²·K⁴)", P, "exact via k_B, h, c");
        c("b", "ভিনের সরণ ধ্রুবক", "Wien displacement constant", 2.897771955e-3, "m·K", P, "λ_max·T = b");
        c("R∞", "রিডবার্গ ধ্রুবক", "Rydberg constant", 10973731.568160, "m⁻¹", P, "measured (CODATA)");
        c("a₀", "বোর ব্যাসার্ধ", "Bohr radius", 5.29177210903e-11, "m", P, "measured (CODATA)");
        c("F", "ফ্যারাডে ধ্রুবক", "Faraday constant", 96485.33212, "C/mol", P, "exact via Nₐ·e; school value 96500 C/mol");
        c("u", "পারমাণবিক ভর একক", "atomic mass constant", 1.66053906660e-27, "kg", P, "measured (CODATA); 1 u = 931.494 MeV/c²");
        c("μ_B", "বোর ম্যাগনেটন", "Bohr magneton", 9.2740100783e-24, "J/T", P, "measured (CODATA)");
        c("μ_N", "নিউক্লীয় ম্যাগনেটন", "nuclear magneton", 5.0507837461e-27, "J/T", P, "measured (CODATA)");
        c("α", "সূক্ষ্ম গঠন ধ্রুবক", "fine-structure constant", 7.2973525693e-3, "", P, "≈ 1/137.036, dimensionless");
        c("λ_C", "ইলেকট্রনের কম্পটন তরঙ্গদৈর্ঘ্য", "electron Compton wavelength", 2.42631023867e-12, "m", P, "h/(mₑc)");
        c("λ_C,p", "প্রোটনের কম্পটন তরঙ্গদৈর্ঘ্য", "proton Compton wavelength", 1.32140985539e-15, "m", P, "h/(mₚc)");
        c("rₑ", "ইলেকট্রনের চিরায়ত ব্যাসার্ধ", "classical electron radius", 2.8179403262e-15, "m", P, "measured (CODATA)");
        c("Eₕ", "হার্ট্রি শক্তি", "Hartree energy", 4.3597447222071e-18, "J", P, "= 27.211386 eV");
        c("E_R", "রিডবার্গ শক্তি", "Rydberg energy", 2.1798723611035e-18, "J", P, "= 13.605693 eV, hydrogen ground state");
        c("Z₀", "শূন্য মাধ্যমের প্রতিবন্ধকতা", "impedance of free space", 376.730313668, "Ω", P, "√(μ₀/ε₀)");
        c("Φ₀", "চৌম্বক ফ্লাক্স কোয়ান্টাম", "magnetic flux quantum", 2.067833848e-15, "Wb", P, "h/2e, exact via h and e");
        c("K_J", "জোসেফসন ধ্রুবক", "Josephson constant", 4.8359784841698e14, "Hz/V", P, "2e/h, exact via e and h");
        c("R_K", "ফন ক্লিৎজিং ধ্রুবক", "von Klitzing constant", 25812.80745, "Ω", P, "h/e², exact via h and e");
        c("G₀", "পরিবাহিতা কোয়ান্টাম", "conductance quantum", 7.748091729e-5, "S", P, "2e²/h");
        c("g_e", "ইলেকট্রনের g-ফ্যাক্টর", "electron g-factor", -2.00231930436256, "", P, "dimensionless, measured");
        c("g_p", "প্রোটনের g-ফ্যাক্টর", "proton g-factor", 5.5856946893, "", P, "dimensionless, measured");
        c("n₀", "লশমিট সংখ্যা", "Loschmidt constant", 2.686780111e25, "m⁻³", P, "ideal gas at 0 °C, 1 atm");
        c("l_P", "প্ল্যাংক দৈর্ঘ্য", "Planck length", 1.616255e-35, "m", P, "√(ħG/c³)");
        c("m_P", "প্ল্যাংক ভর", "Planck mass", 2.176434e-8, "kg", P, "√(ħc/G)");
        c("t_P", "প্ল্যাংক সময়", "Planck time", 5.391247e-44, "s", P, "√(ħG/c⁵)");
        c("T_P", "প্ল্যাংক তাপমাত্রা", "Planck temperature", 1.416784e32, "K", P, "m_P c²/k_B");
        c("g₀", "প্রমাণ অভিকর্ষজ ত্বরণ", "standard gravity", 9.80665, "m/s²", P, "defined standard; Dhaka ≈ 9.789 m/s², school value 9.8 / ঢাকায় প্রায় ৯.৭৮৯");
        c("atm", "প্রমাণ বায়ুমণ্ডলীয় চাপ", "standard atmosphere", 101325.0, "Pa", P, "exact definition; = 760 mmHg");
        c("eV", "এক ইলেকট্রন-ভোল্ট (জুলে)", "one electronvolt in joules", 1.602176634e-19, "J", P, "exact via e");
        c("cal", "এক ক্যালরি (জুলে)", "one calorie in joules", 4.184, "J", P, "exact (thermochemical calorie)");

        // ---------- mathematics ----------
        String M = "math";
        cIns("π", "পাই", "pi", Math.PI, "", M, "circumference / diameter", "pi");
        cIns("e", "অয়লারের সংখ্যা", "Euler's number", Math.E, "", M, "base of natural logarithm", "e");
        c("φ", "সোনালি অনুপাত", "golden ratio", 1.618033988749895, "", M, "(1+√5)/2");
        c("γ", "অয়লার-মাসকেরনি ধ্রুবক", "Euler–Mascheroni constant", 0.5772156649015329, "", M, "limit of Hₙ − ln n");
        c("√2", "২-এর বর্গমূল", "square root of 2", 1.4142135623730951, "", M, "Pythagoras constant");
        c("√3", "৩-এর বর্গমূল", "square root of 3", 1.7320508075688772, "", M, "");
        c("√5", "৫-এর বর্গমূল", "square root of 5", 2.23606797749979, "", M, "");
        c("ln 2", "ln 2", "natural log of 2", 0.6931471805599453, "", M, "");
        c("ln 10", "ln 10", "natural log of 10", 2.302585092994046, "", M, "");
        c("log₁₀e", "log₁₀ e", "log base 10 of e", 0.4342944819032518, "", M, "ln x = log₁₀x / log₁₀e");
        c("ζ(3)", "অ্যাপেরির ধ্রুবক", "Apéry's constant ζ(3)", 1.2020569031595942, "", M, "Σ 1/n³");
        c("G_cat", "কাতালানের ধ্রুবক", "Catalan's constant", 0.915965594177219, "", M, "Σ (−1)ⁿ/(2n+1)²");
        c("e^π", "গেলফন্ডের ধ্রুবক e^π", "Gelfond's constant", 23.14069263277927, "", M, "");
        c("π²", "পাই বর্গ", "pi squared", 9.869604401089358, "", M, "≈ g₀ in m/s², a handy coincidence");
        c("1/π", "1/π", "reciprocal of pi", 0.3183098861837907, "", M, "");

        // ---------- earth & astro ----------
        String A = "astro";
        c("M_⊕", "পৃথিবীর ভর", "Earth mass", 5.9722e24, "kg", A, "measured");
        c("R_⊕", "পৃথিবীর গড় ব্যাসার্ধ", "Earth mean radius", 6.371e6, "m", A, "6371 km mean; equatorial 6378 km");
        c("M☉", "সূর্যের ভর", "solar mass", 1.98847e30, "kg", A, "measured");
        c("R☉", "সূর্যের ব্যাসার্ধ", "solar radius", 6.957e8, "m", A, "nominal IAU value");
        c("L☉", "সূর্যের ঔজ্জ্বল্য", "solar luminosity", 3.828e26, "W", A, "nominal IAU value");
        c("M_moon", "চাঁদের ভর", "Moon mass", 7.342e22, "kg", A, "measured");
        c("R_moon", "চাঁদের ব্যাসার্ধ", "Moon radius", 1.7374e6, "m", A, "mean radius");
        c("d_⊕☾", "পৃথিবী-চাঁদ গড় দূরত্ব", "Earth–Moon mean distance", 3.844e8, "m", A, "384400 km");
        c("AU", "জ্যোতির্বিদ্যা একক", "astronomical unit", 149597870700.0, "m", A, "exact definition");
        c("ly", "আলোকবর্ষ", "light-year", 9460730472580800.0, "m", A, "c × Julian year, exact");
        c("pc", "পারসেক", "parsec", 3.0856775814913673e16, "m", A, "648000/π AU");
        c("v_esc,⊕", "পৃথিবীর মুক্তি বেগ", "Earth escape velocity", 11186.0, "m/s", A, "at the surface, ≈ 11.2 km/s");
        c("v_orb,⊕", "পৃথিবীর কক্ষীয় বেগ", "Earth orbital velocity", 29784.8, "m/s", A, "mean, ≈ 29.78 km/s");
        c("T_sid", "নাক্ষত্রিক দিন", "sidereal day", 86164.0905, "s", A, "Earth rotation vs stars");
        c("H₀", "হাবল ধ্রুবক", "Hubble constant", 67.4, "km/(s·Mpc)", A, "approx.; measured values still debated (67–73)");
        c("S₀", "সৌর ধ্রুবক", "solar constant", 1361.0, "W/m²", A, "mean irradiance at 1 AU, approx.");

        // ---------- chemistry ----------
        String C = "chemistry";
        c("K_w", "পানির আয়নিক গুণফল", "ionic product of water", 1.0e-14, "(mol/L)²", C, "at 25 °C; pK_w = 14.00");
        c("V_m,STP", "মোলার আয়তন (STP)", "molar volume at STP", 22.414, "L/mol", C, "0 °C, 1 atm, ideal gas");
        c("V_m,25", "মোলার আয়তন (২৫°C)", "molar volume at 25 °C", 24.465, "L/mol", C, "25 °C, 1 atm, ideal gas");
        c("R_L·atm", "গ্যাস ধ্রুবক (L·atm)", "gas constant in L·atm", 0.082057, "L·atm/(mol·K)", C, "for PV = nRT with litres and atm");

        // standard electrode potentials E° (V, 25 °C, vs SHE)
        pot("E°(Li⁺/Li)", "লিথিয়াম", "lithium", -3.04);
        pot("E°(K⁺/K)", "পটাশিয়াম", "potassium", -2.93);
        pot("E°(Ca²⁺/Ca)", "ক্যালসিয়াম", "calcium", -2.87);
        pot("E°(Na⁺/Na)", "সোডিয়াম", "sodium", -2.71);
        pot("E°(Mg²⁺/Mg)", "ম্যাগনেসিয়াম", "magnesium", -2.37);
        pot("E°(Al³⁺/Al)", "অ্যালুমিনিয়াম", "aluminium", -1.66);
        pot("E°(Mn²⁺/Mn)", "ম্যাঙ্গানিজ", "manganese", -1.18);
        pot("E°(Zn²⁺/Zn)", "জিংক (দস্তা)", "zinc", -0.76);
        pot("E°(Cr³⁺/Cr)", "ক্রোমিয়াম", "chromium", -0.74);
        pot("E°(Fe²⁺/Fe)", "লোহা (Fe²⁺/Fe)", "iron(II)/iron", -0.44);
        pot("E°(Ni²⁺/Ni)", "নিকেল", "nickel", -0.25);
        pot("E°(Sn²⁺/Sn)", "টিন", "tin", -0.14);
        pot("E°(Pb²⁺/Pb)", "সীসা", "lead", -0.13);
        pot("E°(H⁺/H₂)", "হাইড্রোজেন (SHE)", "hydrogen (SHE)", 0.00);
        pot("E°(Cu²⁺/Cu)", "তামা (কপার)", "copper", 0.34);
        pot("E°(Fe³⁺/Fe²⁺)", "লোহা (Fe³⁺/Fe²⁺)", "iron(III)/iron(II)", 0.77);
        pot("E°(Ag⁺/Ag)", "রুপা (সিলভার)", "silver", 0.80);
        pot("E°(Hg²⁺/Hg)", "পারদ", "mercury", 0.85);
        pot("E°(O₂/H₂O)", "অক্সিজেন/পানি", "oxygen/water", 1.23);
        pot("E°(Cr₂O₇²⁻/Cr³⁺)", "ডাইক্রোমেট", "dichromate", 1.33);
        pot("E°(Cl₂/Cl⁻)", "ক্লোরিন", "chlorine", 1.36);
        pot("E°(Au³⁺/Au)", "সোনা (গোল্ড)", "gold", 1.50);
        pot("E°(MnO₄⁻/Mn²⁺)", "পারম্যাঙ্গানেট", "permanganate", 1.51);
        pot("E°(F₂/F⁻)", "ফ্লোরিন", "fluorine", 2.87);

        // molar masses (g/mol)
        molar("M(H₂O)", "পানি", "water", 18.015);
        molar("M(H₂)", "হাইড্রোজেন গ্যাস", "hydrogen gas", 2.016);
        molar("M(O₂)", "অক্সিজেন গ্যাস", "oxygen gas", 31.998);
        molar("M(N₂)", "নাইট্রোজেন গ্যাস", "nitrogen gas", 28.014);
        molar("M(CO₂)", "কার্বন ডাই-অক্সাইড", "carbon dioxide", 44.01);
        molar("M(CO)", "কার্বন মনোক্সাইড", "carbon monoxide", 28.01);
        molar("M(CH₄)", "মিথেন", "methane", 16.04);
        molar("M(NH₃)", "অ্যামোনিয়া", "ammonia", 17.03);
        molar("M(HCl)", "হাইড্রোক্লোরিক অ্যাসিড", "hydrochloric acid", 36.46);
        molar("M(H₂SO₄)", "সালফিউরিক অ্যাসিড", "sulfuric acid", 98.08);
        molar("M(HNO₃)", "নাইট্রিক অ্যাসিড", "nitric acid", 63.01);
        molar("M(NaOH)", "কস্টিক সোডা", "sodium hydroxide", 40.00);
        molar("M(KOH)", "কস্টিক পটাশ", "potassium hydroxide", 56.11);
        molar("M(NaCl)", "খাবার লবণ", "sodium chloride", 58.44);
        molar("M(KCl)", "পটাশিয়াম ক্লোরাইড", "potassium chloride", 74.55);
        molar("M(CaCO₃)", "চুনাপাথর", "calcium carbonate", 100.09);
        molar("M(Na₂CO₃)", "সোডা অ্যাশ", "sodium carbonate", 105.99);
        molar("M(NaHCO₃)", "বেকিং সোডা", "sodium bicarbonate", 84.01);
        molar("M(CuSO₄)", "তুঁতে (অনার্দ্র)", "copper sulfate (anhydrous)", 159.61);
        molar("M(Fe₂O₃)", "লোহার অক্সাইড", "iron(III) oxide", 159.69);
        molar("M(SO₂)", "সালফার ডাই-অক্সাইড", "sulfur dioxide", 64.07);
        molar("M(H₂O₂)", "হাইড্রোজেন পারঅক্সাইড", "hydrogen peroxide", 34.01);
        molar("M(C₂H₅OH)", "ইথানল", "ethanol", 46.07);
        molar("M(CH₃COOH)", "অ্যাসিটিক অ্যাসিড (ভিনেগার)", "acetic acid", 60.05);
        molar("M(C₆H₁₂O₆)", "গ্লুকোজ", "glucose", 180.16);
        molar("M(C₁₂H₂₂O₁₁)", "সুক্রোজ (চিনি)", "sucrose", 342.30);
        molar("M(CO(NH₂)₂)", "ইউরিয়া", "urea", 60.06);
        molar("M(AgNO₃)", "সিলভার নাইট্রেট", "silver nitrate", 169.87);
        molar("M(BaCl₂)", "বেরিয়াম ক্লোরাইড", "barium chloride", 208.23);
        molar("M(KMnO₄)", "পটাশিয়াম পারম্যাঙ্গানেট", "potassium permanganate", 158.03);
    }

    private static void pot(String sym, String bn, String en, double v) {
        c(sym, "প্রমাণ তড়িৎদ্বার বিভব: " + bn, "standard electrode potential: " + en,
          v, "V", "chemistry", "E° at 25 °C vs standard hydrogen electrode");
    }
    private static void molar(String sym, String bn, String en, double v) {
        c(sym, "মোলার ভর: " + bn, "molar mass: " + en, v, "g/mol", "chemistry", "molar mass");
    }

    // ---------- public API ----------
    public static List<Const> all() { return new ArrayList<>(ALL); }
    public static int count() { return ALL.size(); }

    /** Categories as rows {id, nameBn, nameEn}. */
    public static List<String[]> categories() {
        List<String[]> out = new ArrayList<>();
        out.add(new String[]{"physical", "ভৌত ধ্রুবক", "Physical constants"});
        out.add(new String[]{"math", "গাণিতিক ধ্রুবক", "Mathematical constants"});
        out.add(new String[]{"chemistry", "রসায়ন", "Chemistry"});
        out.add(new String[]{"astro", "পৃথিবী ও মহাবিশ্ব", "Earth & astro"});
        return out;
    }
    public static List<Const> inCategory(String catId) {
        List<Const> out = new ArrayList<>();
        for (Const k : ALL) if (k.category.equals(catId)) out.add(k);
        return out;
    }
    public static Const bySymbol(String symbol) {
        for (Const k : ALL) if (k.symbol.equals(symbol)) return k;
        return null;
    }

    /** Search normalization: Kw finds K_w; প্লাংক finds প্ল্যাংক. */
    private static String normSearch(String s) {
        return s.replace("_", "").replace(" ", "").replace("প্লাংক", "প্ল্যাংক");
    }
    /** Bilingual / symbol search. Empty query returns everything.
     *  Exact symbol matches rank first, then prefix, then substring. */
    public static List<Const> search(String q) {
        if (q == null || q.trim().isEmpty()) return all();
        String needle = normSearch(q.trim().toLowerCase(Locale.ROOT));
        List<Const> exact = new ArrayList<>(), prefix = new ArrayList<>(), sub = new ArrayList<>();
        for (Const k : ALL) {
            String sym = normSearch(k.symbol.toLowerCase(Locale.ROOT));
            String hay = normSearch((k.symbol + " " + k.nameEn + " " + k.nameBn + " " + k.category + " " + k.note)
                    .toLowerCase(Locale.ROOT));
            if (sym.equals(needle)) exact.add(k);
            else if (sym.startsWith(needle) || k.nameEn.toLowerCase(Locale.ROOT).startsWith(needle)) prefix.add(k);
            else if (hay.contains(needle)) sub.add(k);
        }
        List<Const> out = new ArrayList<>(exact);
        out.addAll(prefix); out.addAll(sub);
        return out;
    }
}
