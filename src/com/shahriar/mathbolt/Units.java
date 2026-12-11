package com.shahriar.mathbolt;
import java.util.*;
import java.util.regex.*;

/** Unit conversion engine (pure Java, no Android). Far beyond the Casio
 *  fx-991CW's 40 conversions. Exact defined factors are used wherever a
 *  definition exists (inch, pound, gallon, atm, cal, eV, acre, AU, ...).
 *  Temperature (offset) and L/100km (reciprocal) are special-cased in
 *  convert() via Unit.kind. Natural-language requests in English, Bangla
 *  script and Roman Bangla are handled by tryConvert(). */
public class Units {

    public static class Unit {
        public String id, symbol, nameBn, nameEn, category, note;
        public double toBase;   // value_in_base = value * toBase (kind 0)
        public int kind;        // 0 linear, 1 temperature (offset), 2 reciprocal (base = toBase / value)
        Unit(String id, String symbol, String nameBn, String nameEn, String category, double toBase) {
            this(id, symbol, nameBn, nameEn, category, toBase, 0, "");
        }
        Unit(String id, String symbol, String nameBn, String nameEn, String category, double toBase, int kind, String note) {
            this.id = id; this.symbol = symbol; this.nameBn = nameBn; this.nameEn = nameEn;
            this.category = category; this.toBase = toBase; this.kind = kind; this.note = note;
        }
        public String toString() { return symbol; }
    }

    public static class Category {
        public String id, nameBn, nameEn;
        Category(String id, String nameBn, String nameEn) { this.id = id; this.nameBn = nameBn; this.nameEn = nameEn; }
    }

    private static final List<Category> CATS = new ArrayList<>();
    private static final List<Unit> UNITS = new ArrayList<>();
    private static final Map<String, Unit> BY_ID = new LinkedHashMap<>();
    private static final Map<String, Unit> ALIAS = new HashMap<>();

    private static void cat(String id, String bn, String en) { CATS.add(new Category(id, bn, en)); }
    private static Unit u(String id, String sym, String bn, String en, String cat, double f) {
        return u(id, sym, bn, en, cat, f, 0, "");
    }
    private static Unit u(String id, String sym, String bn, String en, String cat, double f, int kind, String note) {
        Unit un = new Unit(id, sym, bn, en, cat, f, kind, note);
        UNITS.add(un); BY_ID.put(id, un); return un;
    }
    private static void alias(String a, String id) { Unit un = BY_ID.get(id); if (un != null) ALIAS.put(normKey(a), un); }
    private static void aliases(String id, String... as) { for (String a : as) alias(a, id); }

    static {
        cat("length", "দৈর্ঘ্য", "Length");
        cat("mass", "ভর", "Mass");
        cat("area", "ক্ষেত্রফল", "Area");
        cat("volume", "আয়তন", "Volume");
        cat("time", "সময়", "Time");
        cat("speed", "বেগ / গতি", "Speed");
        cat("acceleration", "ত্বরণ", "Acceleration");
        cat("force", "বল", "Force");
        cat("pressure", "চাপ", "Pressure");
        cat("energy", "শক্তি", "Energy");
        cat("power", "ক্ষমতা", "Power");
        cat("temperature", "তাপমাত্রা", "Temperature");
        cat("angle", "কোণ", "Angle");
        cat("angular_velocity", "কৌণিক বেগ", "Angular velocity");
        cat("charge", "তড়িৎ আধান", "Electric charge");
        cat("current", "তড়িৎ প্রবাহ", "Electric current");
        cat("voltage", "বিভব পার্থক্য", "Voltage");
        cat("resistance", "রোধ", "Resistance");
        cat("capacitance", "ধারকত্ব", "Capacitance");
        cat("inductance", "আবেশ", "Inductance");
        cat("magnetic_field", "চৌম্বক ক্ষেত্র", "Magnetic field");
        cat("magnetic_flux", "চৌম্বক ফ্লাক্স", "Magnetic flux");
        cat("frequency", "কম্পাঙ্ক", "Frequency");
        cat("density", "ঘনত্ব", "Density");
        cat("torque", "টর্ক", "Torque");
        cat("data", "ডেটা", "Data");
        cat("fuel", "জ্বালানি সাশ্রয়", "Fuel economy");
        cat("amount", "পদার্থের পরিমাণ", "Amount of substance");
        cat("radioactivity", "তেজস্ক্রিয়তা", "Radioactivity");
        cat("illuminance", "আলোকন", "Illuminance");
        cat("luminous_intensity", "দীপন তীব্রতা", "Luminous intensity");

        // ---- length, base metre ----
        u("m", "m", "মিটার", "metre", "length", 1);
        u("km", "km", "কিলোমিটার", "kilometre", "length", 1000);
        u("cm", "cm", "সেন্টিমিটার", "centimetre", "length", 0.01);
        u("mm", "mm", "মিলিমিটার", "millimetre", "length", 0.001);
        u("um", "µm", "মাইক্রোমিটার", "micrometre", "length", 1e-6);
        u("nm", "nm", "ন্যানোমিটার", "nanometre", "length", 1e-9);
        u("pm", "pm", "পিকোমিটার", "picometre", "length", 1e-12);
        u("fm", "fm", "ফেমটোমিটার", "femtometre", "length", 1e-15);
        u("angstrom", "Å", "অ্যাংস্ট্রম", "angstrom", "length", 1e-10);
        u("inch", "in", "ইঞ্চি", "inch", "length", 0.0254);
        u("ft", "ft", "ফুট", "foot", "length", 0.3048);
        u("yd", "yd", "গজ", "yard", "length", 0.9144);
        u("mile", "mi", "মাইল", "mile", "length", 1609.344);
        u("nmi", "nmi", "নটিক্যাল মাইল", "nautical mile", "length", 1852);
        u("fathom", "ftm", "ফ্যাদম", "fathom", "length", 1.8288);
        u("chain", "ch", "চেইন", "chain", "length", 20.1168);
        u("mil", "mil", "মিল (থাউ)", "mil / thou", "length", 2.54e-5);
        u("au", "AU", "জ্যোতির্বিদ্যা একক", "astronomical unit", "length", 149597870700.0);
        u("ly", "ly", "আলোকবর্ষ", "light-year", "length", 9460730472580800.0);
        u("pc", "pc", "পারসেক", "parsec", "length", 3.0856775814913673e16);
        u("kpc", "kpc", "কিলোপারসেক", "kiloparsec", "length", 3.0856775814913673e19);

        // ---- mass, base kilogram ----
        u("kg", "kg", "কেজি", "kilogram", "mass", 1);
        u("g", "g", "গ্রাম", "gram", "mass", 0.001);
        u("mg", "mg", "মিলিগ্রাম", "milligram", "mass", 1e-6);
        u("ug", "µg", "মাইক্রোগ্রাম", "microgram", "mass", 1e-9);
        u("tonne", "t", "মেট্রিক টন", "tonne", "mass", 1000);
        u("quintal", "q", "কুইন্টাল", "quintal", "mass", 100);
        u("lb", "lb", "পাউন্ড", "pound", "mass", 0.45359237);
        u("oz", "oz", "আউন্স", "ounce", "mass", 0.028349523125);
        u("short_ton", "ton (US)", "শর্ট টন (আমেরিকান)", "short ton (US)", "mass", 907.18474);
        u("long_ton", "ton (UK)", "লং টন (ব্রিটিশ)", "long ton (UK)", "mass", 1016.0469088);
        u("stone", "st", "স্টোন", "stone", "mass", 6.35029318);
        u("grain", "gr", "গ্রেইন", "grain", "mass", 6.479891e-5);
        u("carat", "ct", "ক্যারেট", "carat", "mass", 0.0002);
        u("amu", "u", "পারমাণবিক ভর একক", "atomic mass unit", "mass", 1.66053906660e-27);
        u("solar_mass", "M☉", "সৌর ভর", "solar mass", "mass", 1.98847e30);

        // ---- area, base m² ----
        u("m2", "m²", "বর্গমিটার", "square metre", "area", 1);
        u("km2", "km²", "বর্গকিলোমিটার", "square kilometre", "area", 1e6);
        u("cm2", "cm²", "বর্গসেন্টিমিটার", "square centimetre", "area", 1e-4);
        u("mm2", "mm²", "বর্গমিলিমিটার", "square millimetre", "area", 1e-6);
        u("hectare", "ha", "হেক্টর", "hectare", "area", 10000);
        u("are", "a", "আর (are)", "are", "area", 100);
        u("acre", "acre", "একর", "acre", "area", 4046.8564224);
        u("ft2", "ft²", "বর্গফুট", "square foot", "area", 0.09290304);
        u("in2", "in²", "বর্গইঞ্চি", "square inch", "area", 0.00064516);
        u("yd2", "yd²", "বর্গগজ", "square yard", "area", 0.83612736);
        u("mile2", "mi²", "বর্গমাইল", "square mile", "area", 2589988.110336);
        u("barn", "b", "বার্ন", "barn", "area", 1e-28);
        u("katha", "katha", "কাঠা", "katha (BD, 720 ft²)", "area", 720 * 0.09290304, 0, "বাংলাদেশে প্রচলিত মান: ১ কাঠা = ৭২০ বর্গফুট / BD standard 1 katha = 720 ft²");
        u("bigha", "bigha", "বিঘা", "bigha (BD, 20 katha)", "area", 20 * 720 * 0.09290304, 0, "১ বিঘা = ২০ কাঠা / 1 bigha = 20 katha");
        u("decimal_area", "decimal", "শতাংশ / ডেসিমাল", "decimal / shatak (BD)", "area", 435.6 * 0.09290304, 0, "১ শতাংশ = ৪৩৫.৬ বর্গফুট / 1 decimal = 435.6 ft²");

        // ---- volume, base litre ----
        u("litre", "L", "লিটার", "litre", "volume", 1);
        u("ml", "mL", "মিলিলিটার", "millilitre", "volume", 0.001);
        u("ul", "µL", "মাইক্রোলিটার", "microlitre", "volume", 1e-6);
        u("m3", "m³", "ঘনমিটার", "cubic metre", "volume", 1000);
        u("cm3", "cm³", "ঘনসেন্টিমিটার", "cubic centimetre", "volume", 0.001);
        u("mm3", "mm³", "ঘনমিলিমিটার", "cubic millimetre", "volume", 1e-6);
        u("gallon_us", "gal (US)", "গ্যালন (আমেরিকান)", "gallon (US)", "volume", 3.785411784);
        u("gallon_imp", "gal (imp)", "গ্যালন (ব্রিটিশ)", "gallon (imperial)", "volume", 4.54609);
        u("fl_oz_us", "fl oz (US)", "ফ্লুইড আউন্স (US)", "fluid ounce (US)", "volume", 0.0295735295625);
        u("fl_oz_imp", "fl oz (imp)", "ফ্লুইড আউন্স (imp)", "fluid ounce (imperial)", "volume", 0.0284130625);
        u("cup_us", "cup (US)", "কাপ (US)", "cup (US)", "volume", 0.2365882365);
        u("pint_us", "pt (US)", "পাইন্ট (US)", "pint (US)", "volume", 0.473176473);
        u("quart_us", "qt (US)", "কোয়ার্ট (US)", "quart (US)", "volume", 0.946352946);
        u("pint_imp", "pt (imp)", "পাইন্ট (imp)", "pint (imperial)", "volume", 0.56826125);
        u("barrel", "bbl", "ব্যারেল (তেল)", "barrel (oil, 42 US gal)", "volume", 158.987294928);
        u("ft3", "ft³", "ঘনফুট", "cubic foot", "volume", 28.316846592);
        u("in3", "in³", "ঘনইঞ্চি", "cubic inch", "volume", 0.016387064);
        u("tbsp", "tbsp", "টেবিল চামচ", "tablespoon (US)", "volume", 0.01478676478125);
        u("tsp", "tsp", "চা চামচ", "teaspoon (US)", "volume", 0.00492892159375);

        // ---- time, base second ----
        u("s", "s", "সেকেন্ড", "second", "time", 1);
        u("ms", "ms", "মিলিসেকেন্ড", "millisecond", "time", 0.001);
        u("us", "µs", "মাইক্রোসেকেন্ড", "microsecond", "time", 1e-6);
        u("ns", "ns", "ন্যানোসেকেন্ড", "nanosecond", "time", 1e-9);
        u("min", "min", "মিনিট", "minute", "time", 60);
        u("h", "h", "ঘণ্টা", "hour", "time", 3600);
        u("day", "day", "দিন", "day", "time", 86400);
        u("week", "week", "সপ্তাহ", "week", "time", 604800);
        u("fortnight", "fortnight", "পক্ষ (১৪ দিন)", "fortnight", "time", 1209600);
        u("month", "month", "মাস (গড়)", "month (mean Julian)", "time", 2629746, 0, "গড় মাস = জুলিয়ান বছরের ১/১২ / mean month = Julian year / 12");
        u("year", "yr", "বছর (জুলিয়ান)", "year (Julian, 365.25 d)", "time", 31557600);

        // ---- speed, base m/s ----
        u("mps", "m/s", "মিটার/সেকেন্ড", "metre per second", "speed", 1);
        u("kmh", "km/h", "কিলোমিটার/ঘণ্টা", "kilometre per hour", "speed", 1.0 / 3.6);
        u("mph", "mph", "মাইল/ঘণ্টা", "mile per hour", "speed", 0.44704);
        u("knot", "kn", "নট", "knot", "speed", 1852.0 / 3600.0);
        u("fps", "ft/s", "ফুট/সেকেন্ড", "foot per second", "speed", 0.3048);
        u("cms", "cm/s", "সেন্টিমিটার/সেকেন্ড", "centimetre per second", "speed", 0.01);
        u("mach", "Mach", "ম্যাক", "Mach", "speed", 343.0, 0, "আনুমানিক: সমুদ্রপৃষ্ঠে ২০°C-এ শব্দের বেগ ≈ 343 m/s / approx. speed of sound at sea level, 20 °C");
        u("light_speed", "c", "আলোর বেগ", "speed of light", "speed", 299792458.0);

        // ---- acceleration, base m/s² ----
        u("mps2", "m/s²", "মিটার/সেকেন্ড²", "metre per second squared", "acceleration", 1);
        u("gforce", "g₀", "অভিকর্ষজ ত্বরণ (g)", "standard gravity g", "acceleration", 9.80665);
        u("fps2", "ft/s²", "ফুট/সেকেন্ড²", "foot per second squared", "acceleration", 0.3048);
        u("gal_acc", "Gal", "গ্যাল (Gal)", "galileo", "acceleration", 0.01);

        // ---- force, base newton ----
        u("newton", "N", "নিউটন", "newton", "force", 1);
        u("kn_force", "kN", "কিলোনিউটন", "kilonewton", "force", 1000);
        u("mn_force", "mN", "মিলিনিউটন", "millinewton", "force", 0.001);
        u("dyne", "dyn", "ডাইন", "dyne", "force", 1e-5);
        u("lbf", "lbf", "পাউন্ড-বল", "pound-force", "force", 4.4482216152605);
        u("kgf", "kgf", "কেজি-বল", "kilogram-force", "force", 9.80665);
        u("kip", "kip", "কিপ", "kip", "force", 4448.2216152605);
        u("poundal", "pdl", "পাউন্ডাল", "poundal", "force", 0.138254954376);

        // ---- pressure, base pascal ----
        u("pa", "Pa", "প্যাসকেল", "pascal", "pressure", 1);
        u("kpa", "kPa", "কিলোপ্যাসকেল", "kilopascal", "pressure", 1000);
        u("mpa", "MPa", "মেগাপ্যাসকেল", "megapascal", "pressure", 1e6);
        u("bar", "bar", "বার", "bar", "pressure", 1e5);
        u("mbar", "mbar", "মিলিবার", "millibar", "pressure", 100);
        u("atm", "atm", "বায়ুমণ্ডলীয় চাপ", "atmosphere", "pressure", 101325);
        u("mmhg", "mmHg", "মিলিমিটার পারদ", "millimetre of mercury", "pressure", 133.322387415);
        u("torr", "Torr", "টর", "torr", "pressure", 101325.0 / 760.0);
        u("psi", "psi", "psi (পাউন্ড/বর্গইঞ্চি)", "pound per square inch", "pressure", 6894.757293168);
        u("inhg", "inHg", "ইঞ্চি পারদ", "inch of mercury", "pressure", 3386.389);
        u("cmh2o", "cmH₂O", "সেন্টিমিটার পানি", "centimetre of water", "pressure", 98.0665);
        u("kgf_cm2", "kgf/cm²", "কেজি-বল/বর্গসেমি", "kilogram-force per cm²", "pressure", 98066.5);

        // ---- energy, base joule ----
        u("joule", "J", "জুল", "joule", "energy", 1);
        u("kj", "kJ", "কিলোজুল", "kilojoule", "energy", 1000);
        u("mj", "MJ", "মেগাজুল", "megajoule", "energy", 1e6);
        u("mj_milli", "mJ", "মিলিজুল", "millijoule", "energy", 0.001);
        u("cal", "cal", "ক্যালরি", "calorie", "energy", 4.184);
        u("kcal", "kcal", "কিলোক্যালরি", "kilocalorie", "energy", 4184);
        u("ev", "eV", "ইলেকট্রন-ভোল্ট", "electronvolt", "energy", 1.602176634e-19);
        u("kev", "keV", "কিলো-ইলেকট্রন-ভোল্ট", "kiloelectronvolt", "energy", 1.602176634e-16);
        u("mev", "MeV", "মেগা-ইলেকট্রন-ভোল্ট", "megaelectronvolt", "energy", 1.602176634e-13);
        u("gev", "GeV", "গিগা-ইলেকট্রন-ভোল্ট", "gigaelectronvolt", "energy", 1.602176634e-10);
        u("kwh", "kWh", "কিলোওয়াট-ঘণ্টা (ইউনিট)", "kilowatt-hour", "energy", 3.6e6);
        u("wh", "Wh", "ওয়াট-ঘণ্টা", "watt-hour", "energy", 3600);
        u("erg", "erg", "আর্গ", "erg", "energy", 1e-7);
        u("btu", "BTU", "BTU", "British thermal unit (IT)", "energy", 1055.05585262);
        u("ft_lbf", "ft·lbf", "ফুট-পাউন্ড", "foot pound-force", "energy", 1.3558179483314004);
        u("hartree", "Eₕ", "হার্ট্রি", "hartree", "energy", 4.3597447222071e-18);

        // ---- power, base watt ----
        u("watt", "W", "ওয়াট", "watt", "power", 1);
        u("kw", "kW", "কিলোওয়াট", "kilowatt", "power", 1000);
        u("mw", "MW", "মেগাওয়াট", "megawatt", "power", 1e6);
        u("mw_milli", "mW", "মিলিওয়াট", "milliwatt", "power", 0.001);
        u("hp_mech", "hp", "হর্সপাওয়ার (যান্ত্রিক)", "horsepower (mechanical)", "power", 745.6998715822702);
        u("hp_metric", "PS", "হর্সপাওয়ার (মেট্রিক)", "horsepower (metric, PS)", "power", 735.49875);
        u("btu_h", "BTU/h", "BTU/ঘণ্টা", "BTU per hour", "power", 1055.05585262 / 3600.0);
        u("cal_s", "cal/s", "ক্যালরি/সেকেন্ড", "calorie per second", "power", 4.184);
        u("ft_lbf_s", "ft·lbf/s", "ফুট-পাউন্ড/সেকেন্ড", "foot pound-force per second", "power", 1.3558179483314004);
        u("ton_refrig", "TR", "টন রেফ্রিজারেশন", "ton of refrigeration", "power", 3516.852842066667);

        // ---- temperature, base kelvin, offset kind ----
        u("kelvin", "K", "কেলভিন", "kelvin", "temperature", 1, 1, "");
        u("degc", "°C", "ডিগ্রি সেলসিয়াস", "degree Celsius", "temperature", 1, 1, "");
        u("degf", "°F", "ডিগ্রি ফারেনহাইট", "degree Fahrenheit", "temperature", 5.0 / 9.0, 1, "");
        u("degr", "°R", "ডিগ্রি র‍্যাংকিন", "degree Rankine", "temperature", 5.0 / 9.0, 1, "");

        // ---- angle, base radian ----
        u("rad", "rad", "রেডিয়ান", "radian", "angle", 1);
        u("deg", "°", "ডিগ্রি", "degree", "angle", Math.PI / 180.0);
        u("grad", "gon", "গ্রেডিয়ান", "gradian", "angle", Math.PI / 200.0);
        u("arcmin", "′", "আর্কমিনিট", "arcminute", "angle", Math.PI / 10800.0);
        u("arcsec", "″", "আর্কসেকেন্ড", "arcsecond", "angle", Math.PI / 648000.0);
        u("rev", "rev", "পূর্ণ ঘূর্ণন", "revolution", "angle", 2 * Math.PI);

        // ---- angular velocity, base rad/s ----
        u("rad_s", "rad/s", "রেডিয়ান/সেকেন্ড", "radian per second", "angular_velocity", 1);
        u("rpm", "rpm", "rpm (ঘূর্ণন/মিনিট)", "revolution per minute", "angular_velocity", 2 * Math.PI / 60.0);
        u("deg_s", "°/s", "ডিগ্রি/সেকেন্ড", "degree per second", "angular_velocity", Math.PI / 180.0);
        u("rev_s", "rev/s", "ঘূর্ণন/সেকেন্ড", "revolution per second", "angular_velocity", 2 * Math.PI);

        // ---- electric charge, base coulomb ----
        u("coulomb", "C", "কুলম্ব", "coulomb", "charge", 1);
        u("mc", "mC", "মিলিকুলম্ব", "millicoulomb", "charge", 0.001);
        u("uc", "µC", "মাইক্রোকুলম্ব", "microcoulomb", "charge", 1e-6);
        u("nc", "nC", "ন্যানোকুলম্ব", "nanocoulomb", "charge", 1e-9);
        u("ah", "Ah", "অ্যাম্পিয়ার-ঘণ্টা", "ampere-hour", "charge", 3600);
        u("mah", "mAh", "মিলিঅ্যাম্পিয়ার-ঘণ্টা", "milliampere-hour", "charge", 3.6);
        u("elem_charge", "e", "মৌলিক আধান", "elementary charge", "charge", 1.602176634e-19);

        // ---- current, base ampere ----
        u("ampere", "A", "অ্যাম্পিয়ার", "ampere", "current", 1);
        u("ma", "mA", "মিলিঅ্যাম্পিয়ার", "milliampere", "current", 0.001);
        u("ua", "µA", "মাইক্রোঅ্যাম্পিয়ার", "microampere", "current", 1e-6);
        u("ka", "kA", "কিলোঅ্যাম্পিয়ার", "kiloampere", "current", 1000);

        // ---- voltage, base volt ----
        u("volt", "V", "ভোল্ট", "volt", "voltage", 1);
        u("mv", "mV", "মিলিভোল্ট", "millivolt", "voltage", 0.001);
        u("uv", "µV", "মাইক্রোভোল্ট", "microvolt", "voltage", 1e-6);
        u("kv", "kV", "কিলোভোল্ট", "kilovolt", "voltage", 1000);
        u("mv_mega", "MV", "মেগাভোল্ট", "megavolt", "voltage", 1e6);

        // ---- resistance, base ohm ----
        u("ohm", "Ω", "ওহম", "ohm", "resistance", 1);
        u("mohm", "mΩ", "মিলিওহম", "milliohm", "resistance", 0.001);
        u("kohm", "kΩ", "কিলোওহম", "kiloohm", "resistance", 1000);
        u("megohm", "MΩ", "মেগাওহম", "megaohm", "resistance", 1e6);

        // ---- capacitance, base farad ----
        u("farad", "F", "ফ্যারাড", "farad", "capacitance", 1);
        u("mf", "mF", "মিলিফ্যারাড", "millifarad", "capacitance", 0.001);
        u("uf", "µF", "মাইক্রোফ্যারাড", "microfarad", "capacitance", 1e-6);
        u("nf", "nF", "ন্যানোফ্যারাড", "nanofarad", "capacitance", 1e-9);
        u("pf", "pF", "পিকোফ্যারাড", "picofarad", "capacitance", 1e-12);

        // ---- inductance, base henry ----
        u("henry", "H", "হেনরি", "henry", "inductance", 1);
        u("mh", "mH", "মিলিহেনরি", "millihenry", "inductance", 0.001);
        u("uh", "µH", "মাইক্রোহেনরি", "microhenry", "inductance", 1e-6);
        u("nh", "nH", "ন্যানোহেনরি", "nanohenry", "inductance", 1e-9);

        // ---- magnetic field, base tesla ----
        u("tesla", "T", "টেসলা", "tesla", "magnetic_field", 1);
        u("mt", "mT", "মিলিটেসলা", "millitesla", "magnetic_field", 0.001);
        u("ut", "µT", "মাইক্রোটেসলা", "microtesla", "magnetic_field", 1e-6);
        u("gauss", "G", "গাউস", "gauss", "magnetic_field", 1e-4);

        // ---- magnetic flux, base weber ----
        u("weber", "Wb", "ওয়েবার", "weber", "magnetic_flux", 1);
        u("mwb", "mWb", "মিলিওয়েবার", "milliweber", "magnetic_flux", 0.001);
        u("maxwell", "Mx", "ম্যাক্সওয়েল", "maxwell", "magnetic_flux", 1e-8);

        // ---- frequency, base hertz ----
        u("hz", "Hz", "হার্টজ", "hertz", "frequency", 1);
        u("khz", "kHz", "কিলোহার্টজ", "kilohertz", "frequency", 1000);
        u("mhz", "MHz", "মেগাহার্টজ", "megahertz", "frequency", 1e6);
        u("ghz", "GHz", "গিগাহার্টজ", "gigahertz", "frequency", 1e9);
        u("thz", "THz", "টেরাহার্টজ", "terahertz", "frequency", 1e12);
        u("cpm", "cpm", "চক্র/মিনিট", "cycle per minute", "frequency", 1.0 / 60.0);

        // ---- density, base kg/m³ ----
        u("kg_m3", "kg/m³", "কেজি/ঘনমিটার", "kilogram per cubic metre", "density", 1);
        u("g_cm3", "g/cm³", "গ্রাম/ঘনসেমি", "gram per cubic centimetre", "density", 1000);
        u("kg_l", "kg/L", "কেজি/লিটার", "kilogram per litre", "density", 1000);
        u("g_l", "g/L", "গ্রাম/লিটার", "gram per litre", "density", 1);
        u("lb_ft3", "lb/ft³", "পাউন্ড/ঘনফুট", "pound per cubic foot", "density", 0.45359237 / 0.028316846592);
        u("lb_in3", "lb/in³", "পাউন্ড/ঘনইঞ্চি", "pound per cubic inch", "density", 0.45359237 / 1.6387064e-5);

        // ---- torque, base N·m ----
        u("nm_torque", "N·m", "নিউটন-মিটার", "newton metre", "torque", 1);
        u("ncm", "N·cm", "নিউটন-সেন্টিমিটার", "newton centimetre", "torque", 0.01);
        u("lbf_ft", "lbf·ft", "পাউন্ড-বল ফুট", "pound-force foot", "torque", 1.3558179483314004);
        u("lbf_in", "lbf·in", "পাউন্ড-বল ইঞ্চি", "pound-force inch", "torque", 0.1129848290276167);
        u("kgf_m", "kgf·m", "কেজি-বল মিটার", "kilogram-force metre", "torque", 9.80665);

        // ---- data, base byte (decimal KB/MB/... and binary KiB/MiB/... labelled) ----
        u("bit", "bit", "বিট", "bit", "data", 0.125);
        u("byte", "B", "বাইট", "byte", "data", 1);
        u("kb", "KB", "কিলোবাইট (দশমিক, ১০০০ B)", "kilobyte (decimal, 1000 B)", "data", 1000);
        u("mb", "MB", "মেগাবাইট (দশমিক)", "megabyte (decimal)", "data", 1e6);
        u("gb", "GB", "গিগাবাইট (দশমিক)", "gigabyte (decimal)", "data", 1e9);
        u("tb", "TB", "টেরাবাইট (দশমিক)", "terabyte (decimal)", "data", 1e12);
        u("pb", "PB", "পেটাবাইট (দশমিক)", "petabyte (decimal)", "data", 1e15);
        u("kib", "KiB", "কিবিবাইট (বাইনারি, ১০২৪ B)", "kibibyte (binary, 1024 B)", "data", 1024);
        u("mib", "MiB", "মেবিবাইট (বাইনারি)", "mebibyte (binary)", "data", 1048576);
        u("gib", "GiB", "গিবিবাইট (বাইনারি)", "gibibyte (binary)", "data", 1073741824);
        u("tib", "TiB", "টেবিবাইট (বাইনারি)", "tebibyte (binary)", "data", 1099511627776.0);
        u("kbit", "kbit", "কিলোবিট", "kilobit", "data", 125);
        u("mbit", "Mbit", "মেগাবিট", "megabit", "data", 125000);
        u("gbit", "Gbit", "গিগাবিট", "gigabit", "data", 125000000);

        // ---- fuel economy, base km/L; L/100km is reciprocal ----
        u("km_l", "km/L", "কিমি/লিটার", "kilometre per litre", "fuel", 1);
        u("l_100km", "L/100km", "লিটার/১০০ কিমি", "litre per 100 km", "fuel", 100, 2, "");
        u("mpg_us", "mpg (US)", "মাইল/গ্যালন (US)", "mile per gallon (US)", "fuel", 1.609344 / 3.785411784);
        u("mpg_imp", "mpg (imp)", "মাইল/গ্যালন (imp)", "mile per gallon (imperial)", "fuel", 1.609344 / 4.54609);

        // ---- amount of substance, base mol ----
        u("mol", "mol", "মোল", "mole", "amount", 1);
        u("mmol", "mmol", "মিলিমোল", "millimole", "amount", 0.001);
        u("umol", "µmol", "মাইক্রোমোল", "micromole", "amount", 1e-6);
        u("kmol", "kmol", "কিলোমোল", "kilomole", "amount", 1000);

        // ---- radioactivity, base becquerel ----
        u("bq", "Bq", "বেকেরেল", "becquerel", "radioactivity", 1);
        u("kbq", "kBq", "কিলোবেকেরেল", "kilobecquerel", "radioactivity", 1000);
        u("mbq", "MBq", "মেগাবেকেরেল", "megabecquerel", "radioactivity", 1e6);
        u("ci", "Ci", "কুরি", "curie", "radioactivity", 3.7e10);
        u("mci", "mCi", "মিলিকুরি", "millicurie", "radioactivity", 3.7e7);
        u("uci", "µCi", "মাইক্রোকুরি", "microcurie", "radioactivity", 3.7e4);
        u("dpm", "dpm", "ভাঙন/মিনিট", "disintegration per minute", "radioactivity", 1.0 / 60.0);

        // ---- light ----
        u("lux", "lx", "লাক্স", "lux", "illuminance", 1);
        u("footcandle", "fc", "ফুট-ক্যান্ডেল", "foot-candle", "illuminance", 10.763910416709722);
        u("candela", "cd", "ক্যান্ডেলা", "candela", "luminous_intensity", 1);
        u("millicandela", "mcd", "মিলিক্যান্ডেলা", "millicandela", "luminous_intensity", 0.001);

        buildAliases();
    }

    private static String normKey(String s) {
        return s.trim().toLowerCase(Locale.ROOT).replace('μ', 'µ').replaceAll("\\s+", " ");
    }

    private static void buildAliases() {
        // automatic: id, symbol, English name
        for (Unit un : UNITS) {
            ALIAS.put(normKey(un.id), un);
            ALIAS.put(normKey(un.symbol), un);
            ALIAS.put(normKey(un.nameEn), un);
        }
        // manual aliases override ambiguous automatic ones
        aliases("m", "metre", "meter", "meters", "metres", "মিটার", "mitar", "মি");
        aliases("km", "kilometre", "kilometer", "kilometers", "kilometres", "কিলোমিটার", "কিমি", "kilo mitar");
        aliases("cm", "centimetre", "centimeter", "সেন্টিমিটার", "সেমি");
        aliases("mm", "millimetre", "millimeter", "মিলিমিটার", "মিমি");
        aliases("um", "um", "micrometre", "micrometer", "micron", "microns", "মাইক্রোমিটার", "মাইক্রন");
        aliases("nm", "nanometre", "nanometer", "ন্যানোমিটার");
        aliases("angstrom", "angstroms", "অ্যাংস্ট্রম");
        aliases("inch", "inches", "\"", "ইঞ্চি", "inchi");
        aliases("ft", "foot", "feet", "'", "ফুট", "fut");
        aliases("yd", "yard", "yards", "গজ", "goj");
        aliases("mile", "miles", "মাইল", "mail");
        aliases("nmi", "nautical miles", "নটিক্যাল মাইল");
        aliases("au", "astronomical units", "জ্যোতির্বিদ্যা একক");
        aliases("ly", "light year", "light years", "light-year", "light-years", "আলোকবর্ষ", "alokborsho");
        aliases("pc", "parsecs", "পারসেক");

        aliases("kg", "kilogram", "kilograms", "কেজি", "keji", "kilo");
        aliases("g", "gram", "grams", "গ্রাম", "gramm", "g");
        aliases("mg", "milligram", "milligrams", "মিলিগ্রাম");
        aliases("ug", "ug", "mcg", "microgram", "micrograms", "মাইক্রোগ্রাম");
        aliases("tonne", "tonne", "tonnes", "ton", "tons", "metric ton", "টন", "মেট্রিক টন", "t");
        aliases("quintal", "quintals", "কুইন্টাল");
        aliases("lb", "lbs", "pound", "pounds", "পাউন্ড");
        aliases("oz", "ounce", "ounces", "আউন্স");
        aliases("short_ton", "short ton", "us ton");
        aliases("long_ton", "long ton", "uk ton", "imperial ton");
        aliases("carat", "carats", "ক্যারেট", "keret");
        aliases("amu", "amu", "atomic mass units", "পারমাণবিক ভর একক", "dalton", "da");

        aliases("m2", "m2", "m^2", "sqm", "sq m", "square meter", "square meters", "square metres", "বর্গমিটার");
        aliases("km2", "km2", "km^2", "sq km", "square kilometer", "square kilometres", "বর্গকিলোমিটার");
        aliases("cm2", "cm2", "cm^2", "sq cm", "square centimeter", "বর্গসেন্টিমিটার");
        aliases("mm2", "mm2", "mm^2", "sq mm", "square millimeter", "বর্গমিলিমিটার");
        aliases("hectare", "hectares", "হেক্টর", "hector");
        aliases("acre", "acres", "একর", "ekor");
        aliases("ft2", "ft2", "ft^2", "sqft", "sq ft", "square feet", "square foot", "বর্গফুট");
        aliases("in2", "in2", "in^2", "sq in", "square inches", "বর্গইঞ্চি");
        aliases("yd2", "yd2", "yd^2", "sq yd", "square yards", "বর্গগজ");
        aliases("mile2", "mi2", "sq mi", "square miles", "বর্গমাইল");
        aliases("katha", "কাঠা");
        aliases("bigha", "বিঘা");
        aliases("decimal_area", "শতাংশ", "শতক", "ডেসিমাল", "decimal", "shatak", "shotangsho");

        aliases("litre", "liter", "liters", "litres", "l", "লিটার", "litar");
        aliases("ml", "millilitre", "milliliter", "millilitres", "মিলিলিটার", "cc");
        aliases("m3", "m3", "m^3", "cubic meter", "cubic meters", "cubic metres", "ঘনমিটার");
        aliases("cm3", "cm3", "cm^3", "cubic centimeter", "ঘনসেন্টিমিটার");
        aliases("gallon_us", "gallon", "gallons", "gal", "গ্যালন", "galon", "us gallon");
        aliases("gallon_imp", "imperial gallon", "uk gallon", "gal imp");
        aliases("fl_oz_us", "fl oz", "fluid ounce", "fluid ounces");
        aliases("cup_us", "cup", "cups", "কাপ");
        aliases("pint_us", "pint", "pints");
        aliases("quart_us", "quart", "quarts");
        aliases("barrel", "barrels", "ব্যারেল");
        aliases("ft3", "ft3", "ft^3", "cubic feet", "cubic foot", "ঘনফুট");
        aliases("in3", "in3", "in^3", "cubic inches", "ঘনইঞ্চি");

        aliases("s", "sec", "secs", "second", "seconds", "সেকেন্ড", "sekend");
        aliases("ms", "millisecond", "milliseconds", "মিলিসেকেন্ড");
        aliases("us", "us", "microsecond", "microseconds");
        aliases("ns", "nanosecond", "nanoseconds");
        aliases("min", "minute", "minutes", "মিনিট", "minit");
        aliases("h", "hr", "hrs", "hour", "hours", "ঘণ্টা", "ঘন্টা", "ghonta", "h");
        aliases("day", "days", "দিন", "din");
        aliases("week", "weeks", "সপ্তাহ", "soptaho");
        aliases("month", "months", "মাস", "mash");
        aliases("year", "years", "yr", "yrs", "বছর", "bochor");

        aliases("mps", "m/s", "metre per second", "meter per second", "meters per second", "মিটার/সেকেন্ড", "mitar/sekend");
        aliases("kmh", "km/h", "kmph", "kph", "kilometre per hour", "kilometer per hour", "kilometers per hour", "কিলোমিটার/ঘণ্টা", "কিমি/ঘণ্টা");
        aliases("mph", "mile per hour", "miles per hour", "মাইল/ঘণ্টা");
        aliases("knot", "knots", "নট");
        aliases("fps", "ft/s", "feet per second", "foot per second", "ফুট/সেকেন্ড");
        aliases("mach", "mach", "ম্যাক");
        aliases("light_speed", "speed of light", "আলোর বেগ");

        aliases("mps2", "m/s2", "m/s^2", "মিটার/সেকেন্ড²");
        aliases("gforce", "g-force", "g force", "standard gravity", "অভিকর্ষজ ত্বরণ");
        aliases("fps2", "ft/s2", "ft/s^2");

        aliases("newton", "newtons", "নিউটন");
        aliases("kn_force", "kilonewton", "kilonewtons", "কিলোনিউটন");
        aliases("dyne", "dynes", "ডাইন");
        aliases("lbf", "pound-force", "pound force", "পাউন্ড-বল");
        aliases("kgf", "kilogram-force", "kilogram force", "কেজি-বল");

        aliases("pa", "pascal", "pascals", "প্যাসকেল");
        aliases("kpa", "kilopascal", "kilopascals", "কিলোপ্যাসকেল");
        aliases("mpa", "megapascal", "megapascals");
        aliases("bar", "bars", "বার");
        aliases("mbar", "millibar", "millibars", "মিলিবার");
        aliases("atm", "atmosphere", "atmospheres", "বায়ুমণ্ডলীয় চাপ", "bayumondoliyo chap");
        aliases("mmhg", "mmhg", "mm hg", "millimetre of mercury", "millimeter of mercury", "মিলিমিটার পারদ");
        aliases("torr", "torr", "টর");
        aliases("psi", "pound per square inch", "pounds per square inch");
        aliases("inhg", "inhg", "in hg", "inch of mercury");

        aliases("joule", "joules", "জুল");
        aliases("mj", "mj");
        aliases("kj", "kilojoule", "kilojoules", "কিলোজুল");
        aliases("cal", "calorie", "calories", "ক্যালরি", "kalori");
        aliases("kcal", "kilocalorie", "kilocalories", "কিলোক্যালরি", "food calorie");
        aliases("ev", "electronvolt", "electronvolts", "electron volt", "ইলেকট্রন-ভোল্ট");
        aliases("kwh", "kilowatt-hour", "kilowatt hour", "kilowatt-hours", "কিলোওয়াট-ঘণ্টা", "unit", "ইউনিট");
        aliases("erg", "ergs", "আর্গ");
        aliases("btu", "btu", "british thermal unit");

        aliases("watt", "watts", "ওয়াট");
        aliases("kw", "kilowatt", "kilowatts", "কিলোওয়াট");
        aliases("mw", "mw", "megawatt", "megawatts", "মেগাওয়াট");
        aliases("hp_mech", "hp", "horsepower", "হর্সপাওয়ার", "horse power");
        aliases("hp_metric", "ps", "metric horsepower", "মেট্রিক হর্সপাওয়ার");
        aliases("btu_h", "btu/h", "btu/hr", "btu per hour");

        aliases("kelvin", "kelvins", "কেলভিন", "k");
        aliases("degc", "°c", "degc", "celsius", "centigrade", "degree celsius", "degrees celsius", "degree centigrade",
                "সেলসিয়াস", "ডিগ্রি সেলসিয়াস", "digri celsius");
        aliases("degf", "°f", "degf", "fahrenheit", "degree fahrenheit", "degrees fahrenheit", "ফারেনহাইট", "ডিগ্রি ফারেনহাইট");
        aliases("degr", "°r", "degr", "rankine", "degree rankine", "র‍্যাংকিন");

        aliases("rad", "radian", "radians", "রেডিয়ান");
        aliases("deg", "degree", "degrees", "deg", "ডিগ্রি", "digri");
        aliases("grad", "gradian", "gradians", "grad", "gon", "গ্রেডিয়ান");
        aliases("arcmin", "arcminute", "arcminutes", "arcmin", "আর্কমিনিট");
        aliases("arcsec", "arcsecond", "arcseconds", "arcsec", "আর্কসেকেন্ড");
        aliases("rev", "revolution", "revolutions", "পূর্ণ ঘূর্ণন");

        aliases("rad_s", "rad/s", "radian per second", "radians per second", "রেডিয়ান/সেকেন্ড");
        aliases("rpm", "rpm", "revolution per minute", "revolutions per minute");
        aliases("deg_s", "deg/s", "degree per second", "degrees per second");

        aliases("coulomb", "coulombs", "কুলম্ব", "c");
        aliases("mc", "millicoulomb", "মিলিকুলম্ব");
        aliases("uc", "uc", "microcoulomb", "মাইক্রোকুলম্ব");
        aliases("ah", "ampere-hour", "ampere hour", "amp-hour", "অ্যাম্পিয়ার-ঘণ্টা");
        aliases("mah", "milliampere-hour", "milliampere hour", "মিলিঅ্যাম্পিয়ার-ঘণ্টা");

        aliases("ampere", "a", "amp", "amps", "amperes", "অ্যাম্পিয়ার");
        aliases("ma", "milliampere", "milliamps", "মিলিঅ্যাম্পিয়ার");
        aliases("ua", "ua", "microampere", "microamps", "মাইক্রোঅ্যাম্পিয়ার");
        aliases("ka", "kiloampere", "kiloamps");

        aliases("volt", "volts", "ভোল্ট");
        aliases("mv", "mv", "millivolt", "millivolts", "মিলিভোল্ট");
        aliases("uv", "uv", "microvolt", "microvolts");
        aliases("kv", "kilovolt", "kilovolts", "কিলোভোল্ট");

        aliases("ohm", "ohms", "ω", "ওহম");
        aliases("kohm", "kohm", "kiloohm", "kilo-ohm", "কিলোওহম");
        aliases("megohm", "megohm", "megaohm", "mega-ohm", "মেগাওহম");
        aliases("mohm", "milliohm", "milli-ohm");

        aliases("farad", "farads", "ফ্যারাড", "f");
        aliases("uf", "uf", "microfarad", "microfarads", "মাইক্রোফ্যারাড");
        aliases("nf", "nanofarad", "nanofarads", "ন্যানোফ্যারাড");
        aliases("pf", "picofarad", "picofarads", "পিকোফ্যারাড");
        aliases("mf", "millifarad", "millifarads");

        aliases("henry", "henries", "হেনরি");
        aliases("mh", "millihenry", "millihenries", "মিলিহেনরি");
        aliases("uh", "uh", "microhenry", "microhenries");

        aliases("tesla", "teslas", "টেসলা");
        aliases("gauss", "gauss", "গাউস");
        aliases("weber", "webers", "ওয়েবার");
        aliases("maxwell", "maxwells", "ম্যাক্সওয়েল");

        aliases("hz", "hertz", "হার্টজ");
        aliases("khz", "kilohertz", "কিলোহার্টজ");
        aliases("mhz", "megahertz", "মেগাহার্টজ");
        aliases("ghz", "gigahertz", "গিগাহার্টজ");

        aliases("kg_m3", "kg/m3", "kg/m^3", "kilogram per cubic metre", "kilogram per cubic meter", "কেজি/ঘনমিটার");
        aliases("g_cm3", "g/cm3", "g/cc", "gram per cubic centimetre", "gram per cubic centimeter", "গ্রাম/ঘনসেমি");
        aliases("kg_l", "kg/l", "kilogram per litre", "kilogram per liter", "কেজি/লিটার");
        aliases("g_l", "g/l", "gram per litre", "gram per liter", "গ্রাম/লিটার");

        aliases("nm_torque", "n·m", "n.m", "newton metre", "newton meter", "newton-metre", "newton-meter", "নিউটন-মিটার");
        aliases("lbf_ft", "lbf·ft", "lb-ft", "pound-force foot", "পাউন্ড-বল ফুট");
        aliases("kgf_m", "kgf·m", "kgf-m", "kilogram-force metre");

        aliases("bit", "bits", "বিট");
        aliases("byte", "bytes", "বাইট");
        aliases("kb", "kb", "kilobyte", "kilobytes", "কিলোবাইট");
        aliases("mb", "mb", "megabyte", "megabytes", "মেগাবাইট");
        aliases("gb", "gb", "gigabyte", "gigabytes", "গিগাবাইট");
        aliases("tb", "tb", "terabyte", "terabytes", "টেরাবাইট");
        aliases("pb", "pb", "petabyte", "petabytes");
        aliases("kib", "kib", "kibibyte", "kibibytes");
        aliases("mib", "mib", "mebibyte", "mebibytes");
        aliases("gib", "gib", "gibibyte", "gibibytes");
        aliases("tib", "tib", "tebibyte", "tebibytes");
        aliases("kbit", "kbit", "kilobit", "kilobits");
        aliases("mbit", "mbit", "megabit", "megabits");
        aliases("gbit", "gbit", "gigabit", "gigabits");

        aliases("km_l", "km/l", "kmpl", "kilometre per litre", "kilometer per liter", "কিমি/লিটার", "কিলোমিটার/লিটার");
        aliases("l_100km", "l/100km", "l/100 km", "litre per 100 km", "liter per 100 km", "লিটার/১০০ কিমি");
        aliases("mpg_us", "mpg", "mile per gallon", "miles per gallon", "মাইল/গ্যালন");
        aliases("mpg_imp", "mpg imp", "imperial mpg");

        aliases("mol", "mole", "moles", "মোল");
        aliases("mmol", "millimole", "millimoles", "মিলিমোল");
        aliases("umol", "umol", "micromole", "micromoles");

        aliases("bq", "becquerel", "becquerels", "বেকেরেল");
        aliases("ci", "curie", "curies", "কুরি");
        aliases("lux", "lux", "লাক্স");
        aliases("candela", "candelas", "ক্যান্ডেলা");
    }

    // ---------- public API ----------
    public static List<Category> categories() { return new ArrayList<>(CATS); }
    public static List<Unit> all() { return new ArrayList<>(UNITS); }
    public static int unitCount() { return UNITS.size(); }
    public static Unit byId(String id) { return BY_ID.get(id); }
    public static List<Unit> unitsIn(String catId) {
        List<Unit> out = new ArrayList<>();
        for (Unit un : UNITS) if (un.category.equals(catId)) out.add(un);
        return out;
    }
    public static Category categoryOf(String catId) {
        for (Category c : CATS) if (c.id.equals(catId)) return c;
        return null;
    }
    /** Look up a unit by id/symbol/name/alias (English, Bangla, Roman Bangla). Null if unknown. */
    public static Unit lookup(String text) {
        if (text == null) return null;
        String k = normKey(text).replaceAll("\\s*/\\s*", "/").replaceAll("[।.!?]+$", "").trim();
        Unit un = ALIAS.get(k);
        if (un != null) return un;
        if (k.endsWith("es") && k.length() > 3) { un = ALIAS.get(k.substring(0, k.length() - 2)); if (un != null) return un; }
        if (k.endsWith("s") && k.length() > 2) { un = ALIAS.get(k.substring(0, k.length() - 1)); if (un != null) return un; }
        return null;
    }

    private static double toKelvin(double v, Unit from) {
        switch (from.id) {
            case "degc": return v + 273.15;
            case "degf": return (v + 459.67) * 5.0 / 9.0;
            case "degr": return v * 5.0 / 9.0;
            default: return v; // kelvin
        }
    }
    private static double fromKelvin(double k, Unit to) {
        switch (to.id) {
            case "degc": return k - 273.15;
            case "degf": return k * 9.0 / 5.0 - 459.67;
            case "degr": return k * 9.0 / 5.0;
            default: return k;
        }
    }

    /** Convert value between units of the same category.
     *  @throws IllegalArgumentException on category mismatch / null unit /
     *          zero for a reciprocal unit (L/100km). */
    public static double convert(double v, Unit from, Unit to) {
        if (from == null || to == null) throw new IllegalArgumentException("unit is null");
        if (!from.category.equals(to.category))
            throw new IllegalArgumentException("category mismatch: " + from.category + " vs " + to.category);
        if (from.id.equals(to.id)) return v;
        if (from.kind == 1) return fromKelvin(toKelvin(v, from), to);
        double base;
        if (from.kind == 2) {
            if (v == 0) throw new IllegalArgumentException("0 " + from.symbol + " has no finite reciprocal");
            base = from.toBase / v;
        } else base = v * from.toBase;
        if (to.kind == 2) {
            if (base == 0) throw new IllegalArgumentException("0 has no finite value in " + to.symbol);
            return to.toBase / base;
        }
        return base / to.toBase;
    }

    /** SI prefixes, quecto..quetta. Each row: {symbol, nameEn, nameBn, factor}. */
    public static List<String[]> siPrefixes() {
        List<String[]> out = new ArrayList<>();
        String[][] p = {
            {"Q", "quetta", "কোয়েটা", "1e30"}, {"R", "ronna", "রন্না", "1e27"},
            {"Y", "yotta", "ইয়োটা", "1e24"}, {"Z", "zetta", "জেটা", "1e21"},
            {"E", "exa", "এক্সা", "1e18"}, {"P", "peta", "পেটা", "1e15"},
            {"T", "tera", "টেরা", "1e12"}, {"G", "giga", "গিগা", "1e9"},
            {"M", "mega", "মেগা", "1e6"}, {"k", "kilo", "কিলো", "1e3"},
            {"h", "hecto", "হেক্টো", "1e2"}, {"da", "deca", "ডেকা", "1e1"},
            {"d", "deci", "ডেসি", "1e-1"}, {"c", "centi", "সেন্টি", "1e-2"},
            {"m", "milli", "মিলি", "1e-3"}, {"µ", "micro", "মাইক্রো", "1e-6"},
            {"n", "nano", "ন্যানো", "1e-9"}, {"p", "pico", "পিকো", "1e-12"},
            {"f", "femto", "ফেমটো", "1e-15"}, {"a", "atto", "অ্যাটো", "1e-18"},
            {"z", "zepto", "জেপ্টো", "1e-21"}, {"y", "yocto", "ইয়োক্টো", "1e-24"},
            {"r", "ronto", "রন্টো", "1e-27"}, {"q", "quecto", "কোয়েক্টো", "1e-30"}
        };
        for (String[] row : p) out.add(row);
        return out;
    }

    // ---------- natural-language conversion ----------
    private static String cleanFmt(double v) {
        String s = Expr.fmtNum(v);
        int i = s.indexOf(" (≈");
        if (i >= 0) s = s.substring(i + 3, s.length() - 1); // decimal part of "1/3 (≈0.333)"
        return s;
    }

    private static String normalizeInput(String input) {
        StringBuilder b = new StringBuilder();
        for (char c : input.toCharArray()) {
            if (c >= '০' && c <= '৯') b.append((char) ('0' + (c - '০')));          // Bangla digits
            else if (c >= '٠' && c <= '٩') b.append((char) ('0' + (c - '٠')));   // Arabic-Indic
            else if (c == '−' || c == '–') b.append('-');
            else if (c == 'μ') b.append('µ');
            else b.append(c);
        }
        return b.toString().toLowerCase(Locale.ROOT).trim();
    }

    /** Strip a Bangla/Roman-Bangla locative suffix (-তে/-এ/-য়, -te/-e) if the
     *  stripped form is a known unit and the whole form is not. */
    private static String stripLocative(String part) {
        String p = part.trim();
        if (lookup(p) != null) return p;
        String[] suffixes = {"-te", "-ye", "-e", "তে", "য়ে", "এ", "য়", "ে"};
        for (String suf : suffixes) {
            if (p.endsWith(suf) && p.length() > suf.length()) {
                String cand = p.substring(0, p.length() - suf.length()).trim();
                if (lookup(cand) != null) return cand;
            }
        }
        // Roman Bangla separate word: "kg te", "kg e"
        String[] toks = p.split("\\s+");
        if (toks.length > 1) {
            String last = toks[toks.length - 1];
            if (last.equals("te") || last.equals("e") || last.equals("ye")) {
                String cand = p.substring(0, p.length() - last.length()).trim();
                if (lookup(cand) != null) return cand;
            }
        }
        return p;
    }

    /** Parse a conversion request, or return null if it is not one.
     *  Handles English / Bangla script / Roman Bangla, e.g.
     *  "5 lb to kg", "100 km/h m/s-e", "৫ পাউন্ড কেজিতে", "5 pound koto kg",
     *  "36 degree celsius to fahrenheit", "100°C to °F". */
    public static Solution tryConvert(String input, boolean bn) {
        if (input == null) return null;
        String s = normalizeInput(input);
        s = s.replaceAll("[?।]+$", "").trim();
        // leading request words
        s = s.replaceFirst("^(please\\s+)?(convert|change|কনভার্ট( করো| করুন)?|রূপান্তর( করো| করুন)?)\\s+", "");
        Matcher nm = Pattern.compile("[-+]?(?:\\d[\\d,]*(?:\\.\\d+)?|\\.\\d+)(?:e[-+]?\\d+)?").matcher(s);
        if (!nm.find()) return null;
        String before = s.substring(0, nm.start()).trim();
        if (!before.isEmpty() && !before.equals("কত") && !before.equals("koto")) return null; // not a bare conversion
        double value;
        try { value = Double.parseDouble(nm.group().replace(",", "")); }
        catch (NumberFormatException ex) { return null; }
        String rest = s.substring(nm.end()).trim();
        if (rest.isEmpty()) return null;
        // trailing filler
        rest = rest.replaceAll("\\s+(hobe|হবে|hoy|হয়|koto|কত)$", "").trim();

        String fromPart = null, toPart = null;
        // explicit separators, most explicit first ("in" last: it is also inch)
        String[][] seps = {
            {"\\s+to\\s+", "\\s+into\\s+", "\\s*->\\s*", "\\s*→\\s*", "\\s*=\\s*\\??\\s*",
             "\\s+koto\\s+", "\\s+কত\\s+", "\\s+theke\\s+", "\\s+থেকে\\s+", "\\s+in\\s+"}
        };
        for (String sep : seps[0]) {
            Matcher sm = Pattern.compile(sep).matcher(rest);
            while (sm.find()) {
                String f = rest.substring(0, sm.start()).trim();
                String t = rest.substring(sm.end()).trim();
                if (!f.isEmpty() && !t.isEmpty()) { fromPart = f; toPart = t; break; }
            }
            if (fromPart != null) break;
        }
        if (fromPart == null) {
            // separator-less: "৫ পাউন্ড কেজিতে", "100 km/h m/s-e" — try every split
            String[] toks = rest.split("\\s+");
            if (toks.length < 2) return null;
            for (int i = 1; i < toks.length && fromPart == null; i++) {
                String f = join(toks, 0, i), t = join(toks, i, toks.length);
                if (lookup(f) != null && lookup(stripLocative(t)) != null) { fromPart = f; toPart = t; }
            }
            if (fromPart == null) return null;
        }
        fromPart = stripLocative(fromPart);
        toPart = stripLocative(toPart);
        Unit from = lookup(fromPart), to = lookup(toPart);
        // bare c/f/k next to a temperature unit means the temperature scale
        if (from != null && to != null) {
            if (to.category.equals("temperature") && (fromPart.equals("c") || fromPart.equals("f")))
                from = byId(fromPart.equals("c") ? "degc" : "degf");
            if (from.category.equals("temperature") && (toPart.equals("c") || toPart.equals("f")))
                to = byId(toPart.equals("c") ? "degc" : "degf");
        }
        if (from == null || to == null) return null;

        // bare "degree/ডিগ্রি" against a temperature scale is ambiguous
        boolean bareDegree = fromPart.equals("degree") || fromPart.equals("degrees") || fromPart.equals("ডিগ্রি")
                || toPart.equals("degree") || toPart.equals("degrees") || toPart.equals("ডিগ্রি");
        if (bareDegree && (from.category.equals("temperature") || to.category.equals("temperature"))) {
            Solution sol = new Solution("physics", bn ? "একক রূপান্তর" : "Unit conversion");
            sol.status = Solution.Status.UNCERTAIN;
            Unit assumedFrom = from.id.equals("deg") ? byId("degc") : from;
            Unit assumedTo = to.id.equals("deg") ? byId("degc") : to;
            double r = convert(value, assumedFrom, assumedTo);
            sol.step(bn ? "শুধু “ডিগ্রি” বললে বোঝা যায় না সেলসিয়াস নাকি কোণ।"
                        : "Bare “degree” is ambiguous: Celsius or an angle?");
            sol.step(bn ? "যদি ডিগ্রি সেলসিয়াস হয়: " + cleanFmt(value) + " °C = " + cleanFmt(r) + " " + assumedTo.symbol
                        : "If you meant degrees Celsius: " + cleanFmt(value) + " °C = " + cleanFmt(r) + " " + assumedTo.symbol);
            sol.note = bn ? "“ডিগ্রি সেলসিয়াস” লিখে আবার চেষ্টা করুন।" : "Please write “degree celsius” to confirm.";
            return sol;
        }

        if (!from.category.equals(to.category)) {
            Solution sol = new Solution("physics", bn ? "একক রূপান্তর" : "Unit conversion");
            sol.status = Solution.Status.UNCERTAIN;
            Category cf = categoryOf(from.category), ct = categoryOf(to.category);
            sol.step(bn ? from.symbol + " হলো " + cf.nameBn + "-এর একক, কিন্তু " + to.symbol + " হলো " + ct.nameBn + "-এর একক — এই দুটি রূপান্তর করা যায় না।"
                        : from.symbol + " measures " + cf.nameEn.toLowerCase(Locale.ROOT) + " but " + to.symbol
                          + " measures " + ct.nameEn.toLowerCase(Locale.ROOT) + " — they cannot be converted into each other.");
            sol.note = bn ? "একই ধরনের দুটি একক দিন।" : "Please give two units of the same kind.";
            return sol;
        }

        double result;
        try { result = convert(value, from, to); }
        catch (IllegalArgumentException ex) {
            Solution sol = new Solution("physics", bn ? "একক রূপান্তর" : "Unit conversion");
            sol.status = Solution.Status.UNCERTAIN;
            sol.step(bn ? "এই মানের কোনো সসীম রূপান্তর নেই (শূন্য দিয়ে ভাগ)।"
                        : "This value has no finite conversion (division by zero).");
            return sol;
        }
        // independent round-trip check before claiming VERIFIED
        boolean ok;
        try {
            double back = convert(result, to, from);
            double scale = Math.max(1.0, Math.abs(value));
            ok = Math.abs(back - value) <= 1e-9 * scale;
        } catch (IllegalArgumentException ex) { ok = false; }

        Solution sol = new Solution("physics",
                (bn ? "একক রূপান্তর: " : "Unit conversion: ") + from.symbol + " → " + to.symbol);
        sol.numericAnswer = result;
        sol.answer = cleanFmt(result) + " " + to.symbol;
        if (from.kind == 1) {
            sol.step(tempFormula(value, from, result, to, bn));
        } else if (from.kind == 2 || to.kind == 2) {
            sol.step(bn ? "সম্পর্কটি বিপরীত (reciprocal): km/L = 100 ÷ (L/100km)"
                        : "The relation is reciprocal: km/L = 100 ÷ (L/100km)");
            sol.step(cleanFmt(value) + " " + from.symbol + " = " + cleanFmt(result) + " " + to.symbol);
        } else {
            double factor = convert(1, from, to);
            sol.step("1 " + from.symbol + " = " + cleanFmt(factor) + " " + to.symbol);
            sol.step(cleanFmt(value) + " " + from.symbol + " = " + cleanFmt(value) + " × " + cleanFmt(factor)
                    + " " + to.symbol + " = " + cleanFmt(result) + " " + to.symbol);
        }
        if (!from.note.isEmpty()) sol.step(from.note);
        if (!to.note.isEmpty() && !to.note.equals(from.note)) sol.step(to.note);
        sol.status = ok ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
        sol.note = ok ? (bn ? "উল্টো রূপান্তর করে যাচাই করা হয়েছে।" : "Checked by converting back.")
                      : (bn ? "উল্টো রূপান্তরে মেলেনি।" : "Round-trip check did not match.");
        return sol;
    }

    private static String join(String[] toks, int a, int b) {
        StringBuilder sb = new StringBuilder();
        for (int i = a; i < b; i++) { if (i > a) sb.append(' '); sb.append(toks[i]); }
        return sb.toString();
    }

    private static String tempFormula(double v, Unit from, double r, Unit to, boolean bn) {
        String lhs = cleanFmt(v) + " " + from.symbol, rhs = cleanFmt(r) + " " + to.symbol;
        String f;
        if (from.id.equals("degc") && to.id.equals("degf")) f = "°F = °C × 9/5 + 32";
        else if (from.id.equals("degf") && to.id.equals("degc")) f = "°C = (°F − 32) × 5/9";
        else if (from.id.equals("degc") && to.id.equals("kelvin")) f = "K = °C + 273.15";
        else if (from.id.equals("kelvin") && to.id.equals("degc")) f = "°C = K − 273.15";
        else if (from.id.equals("degf") && to.id.equals("kelvin")) f = "K = (°F + 459.67) × 5/9";
        else if (from.id.equals("kelvin") && to.id.equals("degf")) f = "°F = K × 9/5 − 459.67";
        else if (from.id.equals("degr") && to.id.equals("kelvin")) f = "K = °R × 5/9";
        else if (from.id.equals("kelvin") && to.id.equals("degr")) f = "°R = K × 9/5";
        else f = bn ? "কেলভিন হয়ে রূপান্তর" : "converted via kelvin";
        return f + "  ⇒  " + lhs + " = " + rhs;
    }
}
