package com.shahriar.mathbolt;
import java.util.*;
import java.util.regex.*;

/** Expression AST + parser + complex evaluator + simplifier + symbolic
 *  differentiation/integration. Pure Java, no eval hacks. */
public class Expr {
    public enum T { NUM, VAR, ADD, SUB, MUL, DIV, POW, NEG, FUNC, FACT }
    public T t; public double v; public String name; public Expr a, b;
    private Expr(T t) { this.t = t; }
    public static Expr num(double v) { Expr e = new Expr(T.NUM); e.v = v; return e; }
    public static Expr var(String n) { Expr e = new Expr(T.VAR); e.name = n; return e; }
    public static Expr bin(T t, Expr a, Expr b) { Expr e = new Expr(t); e.a = a; e.b = b; return e; }
    public static Expr un(T t, Expr a) { Expr e = new Expr(t); e.a = a; return e; }
    public static Expr func(String n, Expr a) { Expr e = new Expr(T.FUNC); e.name = n; e.a = a; return e; }
    public boolean isNum(double x) { return t == T.NUM && Math.abs(v - x) < 1e-12; }
    public boolean hasVar(String n) {
        if (t == T.VAR) return name.equals(n);
        if (a != null && a.hasVar(n)) return true;
        return b != null && b.hasVar(n);
    }
    public Set<String> vars() { Set<String> s = new TreeSet<>(); collect(s); return s; }
    private void collect(Set<String> s) {
        if (t == T.VAR) s.add(name);
        if (a != null) a.collect(s); if (b != null) b.collect(s);
    }

    // ---------- complex ----------
    public static class Cpx {
        public double re, im;
        public Cpx(double r, double i) { re = r; im = i; }
        public Cpx add(Cpx o) { return new Cpx(re + o.re, im + o.im); }
        public Cpx sub(Cpx o) { return new Cpx(re - o.re, im - o.im); }
        public Cpx mul(Cpx o) { return new Cpx(re * o.re - im * o.im, re * o.im + im * o.re); }
        public Cpx div(Cpx o) { double d = o.re * o.re + o.im * o.im; return new Cpx((re * o.re + im * o.im) / d, (im * o.re - re * o.im) / d); }
        public Cpx neg() { return new Cpx(-re, -im); }
        public double abs() { return Math.hypot(re, im); }
        public double arg() { return Math.atan2(im, re); }
        public Cpx pow(Cpx o) {
            if (Math.abs(o.im) < 1e-15 && o.re == Math.rint(o.re) && Math.abs(o.re) <= 1000) {
                int n = (int) o.re;
                if (n == 0) return new Cpx(1, 0);
                Cpx base = n < 0 ? new Cpx(1, 0).div(this) : this;
                Cpx r = new Cpx(1, 0);
                for (int i = 0, m = Math.abs(n); i < m; i++) r = r.mul(base);
                return r;
            }
            if (Math.abs(im) < 1e-15 && Math.abs(o.im) < 1e-15 && re >= 0) return new Cpx(Math.pow(re, o.re), 0);
            if (abs() == 0) return new Cpx(0, 0);
            double lnr = Math.log(abs()), th = arg();
            double nr = o.re * lnr - o.im * th, ni = o.re * th + o.im * lnr;
            double m = Math.exp(nr); return new Cpx(m * Math.cos(ni), m * Math.sin(ni));
        }
        public String fmt() {
            if (Math.abs(im) < 1e-10) return Expr.fmtNum(re);
            String ims = Math.abs(Math.abs(im) - 1) < 1e-10 ? "" : Expr.fmtNum(Math.abs(im));
            if (Math.abs(re) < 1e-10) return (im < 0 ? "−" : "") + ims + "i";
            return Expr.fmtNum(re) + (im >= 0 ? " + " : " − ") + ims + "i";
        }
    }

    public static boolean DEG = false; // calculator angle mode

    public Cpx eval(Map<String, Cpx> env) {
        switch (t) {
            case NUM: return new Cpx(v, 0);
            case VAR:
                if (name.equals("pi")) return new Cpx(Math.PI, 0);
                if (name.equals("e")) return new Cpx(Math.E, 0);
                if (name.equals("i")) return new Cpx(0, 1);
                Cpx c = env == null ? null : env.get(name);
                if (c == null) throw new IllegalArgumentException("unknown variable " + name);
                return c;
            case ADD: return a.eval(env).add(b.eval(env));
            case SUB: return a.eval(env).sub(b.eval(env));
            case MUL: return a.eval(env).mul(b.eval(env));
            case DIV: return a.eval(env).div(b.eval(env));
            case POW: return a.eval(env).pow(b.eval(env));
            case NEG: return a.eval(env).neg();
            case FACT: { double x = a.eval(env).re; return new Cpx(gamma(x + 1), 0); }
            case FUNC: return evalFunc(name, a.eval(env));
        }
        throw new IllegalStateException();
    }
    public double evalReal(double x) { Map<String, Cpx> m = new HashMap<>(); m.put("x", new Cpx(x, 0)); return eval(m).re; }
    public double evalRealVar(String var, double x) { Map<String, Cpx> m = new HashMap<>(); m.put(var, new Cpx(x, 0)); Cpx c = eval(m); if (Math.abs(c.im) > 1e-9) throw new ArithmeticException("complex"); return c.re; }

    static Cpx evalFunc(String n, Cpx z) {
        double k = DEG ? Math.PI / 180 : 1, ik = DEG ? 180 / Math.PI : 1;
        switch (n) {
            case "sin": return new Cpx(Math.sin(z.re * k) * Math.cosh(z.im * k), Math.cos(z.re * k) * Math.sinh(z.im * k));
            case "cos": return new Cpx(Math.cos(z.re * k) * Math.cosh(z.im * k), -Math.sin(z.re * k) * Math.sinh(z.im * k));
            case "tan": return evalFunc("sin", z).div(evalFunc("cos", z));
            case "asin": { Cpx w = clog(new Cpx(-z.im, z.re).add(csqrt(new Cpx(1, 0).sub(z.mul(z))))); return new Cpx(w.im * ik, -w.re * ik); }
            case "acos": { Cpx s = evalFunc("asin", new Cpx(z.re, z.im)); return new Cpx((DEG ? 90 : Math.PI / 2) - s.re, -s.im); }
            case "atan": { Cpx w = clog(new Cpx(1 - z.im, z.re).div(new Cpx(1 + z.im, -z.re))); return new Cpx(w.im * ik / 2, -w.re * ik / 2); }
            case "sinh": return new Cpx(Math.sinh(z.re) * Math.cos(z.im), Math.cosh(z.re) * Math.sin(z.im));
            case "cosh": return new Cpx(Math.cosh(z.re) * Math.cos(z.im), Math.sinh(z.re) * Math.sin(z.im));
            case "tanh": return evalFunc("sinh", z).div(evalFunc("cosh", z));
            case "exp": { double m = Math.exp(z.re); return new Cpx(m * Math.cos(z.im), m * Math.sin(z.im)); }
            case "ln": return clog(z);
            case "log": case "log10": return clog(z).div(new Cpx(Math.log(10), 0));
            case "sqrt": return csqrt(z);
            case "abs": return new Cpx(z.abs(), 0);
            case "sec": return new Cpx(1, 0).div(evalFunc("cos", z));
            case "csc": case "cosec": return new Cpx(1, 0).div(evalFunc("sin", z));
            case "cot": return new Cpx(1, 0).div(evalFunc("tan", z));
            case "asec": return evalFunc("acos", new Cpx(1, 0).div(z));
            case "acsc": return evalFunc("asin", new Cpx(1, 0).div(z));
            case "acot": return evalFunc("atan", new Cpx(1, 0).div(z));
            case "cbrt":
                if (Math.abs(z.im) < 1e-15) return new Cpx(Math.cbrt(z.re), 0);
                return z.pow(new Cpx(1.0 / 3, 0));
        }
        throw new IllegalArgumentException("unknown function " + n);
    }
    static Cpx clog(Cpx z) { return new Cpx(Math.log(z.abs()), z.arg()); }
    static Cpx csqrt(Cpx z) { double r = Math.sqrt(z.abs()), th = z.arg() / 2; return new Cpx(r * Math.cos(th), r * Math.sin(th)); }
    public static double gamma(double x) { // Lanczos
        double[] p = {0.99999999999980993, 676.5203681218851, -1259.1392167224028, 771.32342877765313,
            -176.61502916214059, 12.507343278686905, -0.13857109526572012, 9.9843695780195716e-6, 1.5056327351493116e-7};
        if (x < 0.5) return Math.PI / (Math.sin(Math.PI * x) * gamma(1 - x));
        x -= 1; double a = p[0], t = x + 7.5;
        for (int i = 1; i < 9; i++) a += p[i] / (x + i);
        return Math.sqrt(2 * Math.PI) * Math.pow(t, x + 0.5) * Math.exp(-t) * a;
    }
    public static double nCr(double n, double r) { return gamma(n + 1) / (gamma(r + 1) * gamma(n - r + 1)); }
    public static double nPr(double n, double r) { return gamma(n + 1) / gamma(n - r + 1); }

    // ---------- parser ----------
    public static class ParseException extends Exception { public ParseException(String m) { super(m); } }
    private static class Tok { String s; double num; boolean isNum; Tok(String s) { this.s = s; } }
    private List<Tok> toks; private int pos;
    private static final Set<String> FUNCS = new HashSet<>(Arrays.asList(
        "sin","cos","tan","asin","acos","atan","asec","acsc","acot","sinh","cosh","tanh","ln","log","log10","sqrt","abs","exp","sec","csc","cosec","cot","arcsin","arccos","arctan","cbrt"));
    private static final Set<String> GREEK = new HashSet<>(Arrays.asList(
        "theta","alpha","beta","gamma","delta","lambda","mu","phi","omega"));

    public static Expr parse(String input) throws ParseException {
        String s = normalize(input);
        Expr p = new Expr(T.NUM); p.toks = tokenize(s); p.pos = 0;
        if (p.toks.isEmpty()) throw new ParseException("empty");
        Expr e = p.parseAdd();
        if (p.pos < p.toks.size()) throw new ParseException("unexpected '" + p.toks.get(p.pos).s + "'");
        return e;
    }
    public static String normalize(String s) {
        if (s == null) return "";
        s = s.trim()
            .replace("π", "pi").replace("∛", "cbrt").replace("√", "sqrt").replace("×", "*").replace("·", "*")
            .replace("÷", "/").replace("−", "-").replace("–", "-").replace("—", "-")
            .replace("²", "^2").replace("³", "^3").replace("⁴", "^4").replace("⁵", "^5")
            .replace("⁶", "^6").replace("⁷", "^7").replace("⁸", "^8").replace("⁹", "^9")
            .replace("⁰", "^0").replace("¹", "^1").replace("θ", "theta")
            .replace("α", "alpha").replace("β", "beta").replace("γ", "gamma").replace("δ", "delta")
            .replace("λ", "lambda").replace("μ", "mu").replace("φ", "phi").replace("ω", "omega")
            .replace("₁", "_1").replace("₂", "_2").replace("₃", "_3").replace("₄", "_4")
            .replace("₅", "_5").replace("₆", "_6").replace("₇", "_7").replace("₈", "_8")
            .replace("₉", "_9").replace("₀", "_0");
        s = rewriteLogBase(s);
        // remaining subscripts (x_1, a_n) name a single variable: keep the letter
        s = s.replaceAll("_([0-9]+|[a-zA-Z])", "");
        s = s.replace("{", "(").replace("}", ")").replace("[", "(").replace("]", ")")
            .replace(" ", "");
        // Bangla digits
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= '০' && c <= '৯') b.append((char) ('0' + c - '০')); else b.append(c);
        }
        return b.toString();
    }
    /** log_2 x, log_{2}(x), log₂x, log2(x), log_x y  ->  ln(arg)/ln(base).
     *  Runs before spaces/braces are stripped so the argument can be found. */
    private static String rewriteLogBase(String s) {
        // log2(x) / log10(x) function-style base; glued log2x = log base 2 of x
        // (but "log 2x" with a space stays log(2x))
        s = s.replaceAll("(?i)\\blog([0-9]+(?:\\.[0-9]+)?)\\s*\\(", "log_$1(");
        s = s.replaceAll("(?i)\\blog([0-9]+(?:\\.[0-9]+)?)(?=[a-zA-Z])", "log_$1 ");
        Pattern p = Pattern.compile("(?i)\\blog\\s*_\\s*\\{?\\s*([0-9]+(?:\\.[0-9]+)?|[a-zA-Z])\\s*\\}?\\s*");
        Pattern atom = Pattern.compile("(?i)(?:arcsin|arccos|arctan|sin|cos|tan|sec|csc|cot|ln|log|sqrt|abs|exp|cbrt)?\\s*(?:\\([^()]*(?:\\([^()]*\\)[^()]*)*\\)|[0-9]+(?:\\.[0-9]+)?|pi|theta|alpha|beta|gamma|lambda|phi|[a-zA-Z])");
        for (int guard = 0; guard < 20; guard++) {
            Matcher m = p.matcher(s);
            if (!m.find()) break;
            String base = m.group(1).toLowerCase();
            int argStart = m.end();
            if (argStart >= s.length()) break;
            String arg; int argEnd;
            if (s.charAt(argStart) == '(') {
                int depth = 0, i = argStart;
                for (; i < s.length(); i++) {
                    if (s.charAt(i) == '(') depth++;
                    else if (s.charAt(i) == ')' && --depth == 0) break;
                }
                if (i >= s.length()) break;
                arg = s.substring(argStart + 1, i); argEnd = i + 1;
            } else {
                Matcher am = atom.matcher(s.substring(argStart));
                if (!am.lookingAt() || am.group().trim().isEmpty()) break;
                arg = am.group().trim(); argEnd = argStart + am.end();
            }
            String repl = base.equals("e") ? "(ln(" + arg + "))"
                        : base.equals("10") ? "(log(" + arg + "))"
                        : "((ln(" + arg + "))/(ln(" + base + ")))";
            s = s.substring(0, m.start()) + repl + s.substring(argEnd);
        }
        return s;
    }
    private static List<Tok> tokenize(String s) throws ParseException {
        List<Tok> out = new ArrayList<>(); int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (Character.isDigit(c) || (c == '.' && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1)))) {
                int j = i; boolean dot = false;
                while (j < s.length() && (Character.isDigit(s.charAt(j)) || s.charAt(j) == '.')) {
                    if (s.charAt(j) == '.') { if (dot) break; dot = true; } j++;
                }
                // scientific notation, only if followed by digit/sign+digit and prev not var
                if (j < s.length() && (s.charAt(j) == 'e' || s.charAt(j) == 'E')) {
                    int k = j + 1; if (k < s.length() && (s.charAt(k) == '+' || s.charAt(k) == '-')) k++;
                    if (k < s.length() && Character.isDigit(s.charAt(k))) { while (k < s.length() && Character.isDigit(s.charAt(k))) k++; j = k; }
                }
                Tok t = new Tok(s.substring(i, j)); t.isNum = true; t.num = Double.parseDouble(t.s); out.add(t); i = j;
            } else if (Character.isLetter(c)) {
                int j = i; while (j < s.length() && Character.isLetter(s.charAt(j))) j++;
                String w = s.substring(i, j).toLowerCase();
                // split known function/constant prefixes from glued variables e.g. sinx, pix
                while (w.length() > 1 && !FUNCS.contains(w) && !w.equals("pi") && !GREEK.contains(w) && !w.equals("ans")) {
                    boolean split = false;
                    for (String f : new String[]{"arcsin","arccos","arctan","cosec","asec","acsc","acot","sinh","cosh","tanh","cbrt","sin","cos","tan","sec","csc","cot","ln","log","sqrt","abs","exp","pi"}) {
                        if (w.startsWith(f) && w.length() > f.length()) { out.add(new Tok(f)); w = w.substring(f.length()); split = true; break; }
                    }
                    if (!split) break;
                }
                if (w.length() > 1 && !FUNCS.contains(w) && !w.equals("pi") && !GREEK.contains(w) && !w.equals("ans")) {
                    // xyz = x*y*z, but glued products keep their functions:
                    // xcosx = x·cos(x), sinxcosx (remainder xcosx), xpi = x·π
                    int k = 0;
                    while (k < w.length()) {
                        String hit = null;
                        for (String f : new String[]{"arcsin","arccos","arctan","cosec","theta","alpha","gamma","lambda","asec","acsc","acot","sinh","cosh","tanh","cbrt","beta","sin","cos","tan","sec","csc","cot","phi","ln","log","sqrt","abs","exp","pi","mu"}) {
                            if (w.startsWith(f, k) && k > 0) { hit = f; break; }
                        }
                        if (hit != null) { out.add(new Tok(hit)); k += hit.length(); }
                        else { out.add(new Tok(String.valueOf(w.charAt(k)))); k++; }
                    }
                } else out.add(new Tok(w));
                i = j;
            } else if ("+-*/^(),!%°|".indexOf(c) >= 0) { out.add(new Tok(String.valueOf(c))); i++; }
            else throw new ParseException("bad character '" + c + "'");
        }
        return out;
    }
    private Tok peek() { return pos < toks.size() ? toks.get(pos) : null; }
    private boolean eat(String s) { Tok t = peek(); if (t != null && !t.isNum && t.s.equals(s)) { pos++; return true; } return false; }
    private Expr parseAdd() throws ParseException {
        Expr e = parseMul();
        while (true) {
            if (eat("+")) e = bin(T.ADD, e, parseMul());
            else if (eat("-")) e = bin(T.SUB, e, parseMul());
            else return e;
        }
    }
    private Expr parseMul() throws ParseException {
        Expr e = parsePow();
        while (true) {
            if (eat("*")) e = bin(T.MUL, e, parsePow());
            else if (eat("/")) e = bin(T.DIV, e, parsePow());
            else if (eat("%")) e = bin(T.MUL, e, num(0.01));
            else { // implicit multiplication
                Tok t = peek();
                if (t != null && (t.isNum || t.s.equals("(") || Character.isLetter(t.s.charAt(0)))) e = bin(T.MUL, e, parsePow());
                else return e;
            }
        }
    }
    private Expr parsePow() throws ParseException {
        Expr base = parseUnary();
        if (eat("^")) return bin(T.POW, base, parsePow()); // right assoc
        return base;
    }
    private Expr parseUnary() throws ParseException {
        if (eat("-")) return un(T.NEG, parseUnary());
        if (eat("+")) return parseUnary();
        Expr e = parseAtom();
        while (eat("!")) e = un(T.FACT, e);
        if (eat("°") && !DEG) e = bin(T.MUL, e, bin(T.DIV, var("pi"), num(180)));
        return e;
    }
    private Expr parseAtom() throws ParseException {
        Tok t = peek();
        if (t == null) throw new ParseException("unexpected end");
        if (t.isNum) { pos++; return num(t.num); }
        if (t.s.equals("(")) {
            pos++; Expr e = parseAdd();
            if (!eat(")")) throw new ParseException("missing )");
            return e;
        }
        if (t.s.equals("|")) {
            pos++; Expr e = parseAdd();
            if (!eat("|")) throw new ParseException("missing |");
            return func("abs", e);
        }
        if (FUNCS.contains(t.s)) {
            String f = t.s; pos++;
            if (f.equals("arcsin")) f = "asin"; if (f.equals("arccos")) f = "acos"; if (f.equals("arctan")) f = "atan";
            Expr pow = null;
            if (eat("^")) { // sin^2 x, sin^-1 x — exponent is a single signed atom,
                // so sin^2 30 does not swallow the 30 into the power
                boolean negPow = eat("-");
                Tok pt = peek();
                if (pt != null && pt.isNum) { pos++; pow = num(negPow ? -pt.num : pt.num); }
                else { pow = parseUnary().simplify(); if (negPow) pow = un(T.NEG, pow).simplify(); }
            }
            if (pow != null && pow.isNum(-1)) { // inverse-function notation, not reciprocal
                String inv = null;
                switch (f) {
                    case "sin": inv = "asin"; break; case "cos": inv = "acos"; break;
                    case "tan": inv = "atan"; break; case "sec": inv = "asec"; break;
                    case "csc": case "cosec": inv = "acsc"; break; case "cot": inv = "acot"; break;
                }
                if (inv != null) { f = inv; pow = null; }
            }
            Expr arg;
            if (eat("(")) { arg = parseAdd(); if (!eat(")")) throw new ParseException("missing )"); }
            else arg = parseFuncArg(f);
            Expr fn = func(f, arg);
            return pow == null ? fn : bin(T.POW, fn, pow);
        }
        if (Character.isLetter(t.s.charAt(0))) { pos++; return var(t.s); }
        throw new ParseException("unexpected '" + t.s + "'");
    }
    /** Argument of a function written without parentheses. Notation binds a
     *  coefficient to the variable: sin2x = sin(2x), cos 3θ, ln2x, tan2π/3,
     *  sin π/2. But sin x/2 stays (sin x)/2 and √2x stays √2·x. */
    private Expr parseFuncArg(String f) throws ParseException {
        boolean bind = f.equals("sin") || f.equals("cos") || f.equals("tan") || f.equals("sec")
            || f.equals("csc") || f.equals("cosec") || f.equals("cot")
            || f.equals("ln") || f.equals("log") || f.equals("log10") || f.equals("exp")
            || f.equals("asin") || f.equals("acos") || f.equals("atan")
            || f.equals("sinh") || f.equals("cosh") || f.equals("tanh");
        Tok t = peek();
        if (bind && t != null && t.isNum && pos + 1 < toks.size()) {
            Tok n = toks.get(pos + 1);
            boolean varNext = !n.isNum && (n.s.equals("pi") || GREEK.contains(n.s)
                || (n.s.length() == 1 && Character.isLetter(n.s.charAt(0))));
            if (varNext || n.s.equals("(")) {
                pos++; Expr arg = bin(T.MUL, num(t.num), parseAtom());
                // tan2π/3, sin2pi/3: the /number belongs inside
                if (varNext && n.s.equals("pi") && peek() != null && peek().s.equals("/")
                        && pos + 1 < toks.size() && toks.get(pos + 1).isNum) {
                    pos++; arg = bin(T.DIV, arg, num(toks.get(pos).num)); pos++;
                }
                return arg;
            }
        }
        if (bind && t != null && t.s.equals("pi") && pos + 2 < toks.size()
                && toks.get(pos + 1).s.equals("/") && toks.get(pos + 2).isNum) {
            pos += 2; Expr den = num(toks.get(pos).num); pos++;
            return bin(T.DIV, var("pi"), den);
        }
        return parseUnary();
    }

    // ---------- simplify ----------
    public Expr simplify() {
        switch (t) {
            case NUM: case VAR: return this;
            case NEG: { Expr x = a.simplify(); if (x.t == T.NUM) return num(-x.v); if (x.t == T.NEG) return x.a;
                if (x.t == T.MUL && x.a.t == T.NUM) return bin(T.MUL, num(-x.a.v), x.b);
                if (x.t == T.DIV) return bin(T.DIV, un(T.NEG, x.a).simplify(), x.b).simplify();
                return un(T.NEG, x); }
            case FACT: { Expr x = a.simplify(); if (x.t == T.NUM) return num(gamma(x.v + 1)); return un(T.FACT, x); }
            case FUNC: {
                Expr x = a.simplify();
                if (x.t == T.NUM) { try { Cpx c = evalFunc(name, new Cpx(x.v, 0)); if (Math.abs(c.im) < 1e-12 && Double.isFinite(c.re)) return num(c.re); } catch (Exception ignored) {} }
                if (name.equals("ln") && x.t == T.VAR && x.name.equals("e")) return num(1);
                if (name.equals("ln") && x.t == T.POW && x.a.t == T.VAR && x.a.name.equals("e")) return x.b.simplify();
                if (name.equals("ln") && x.t == T.FUNC && x.name.equals("exp")) return x.a;
                if (name.equals("exp") && x.t == T.FUNC && x.name.equals("ln")) return x.a;
                if (name.equals("exp") && x.isNum(0)) return num(1);
                if (name.equals("sqrt") && x.t == T.POW && x.b.isNum(2)) return func("abs", x.a);
                return func(name, x);
            }
            default: {
                Expr x = a.simplify(), y = b.simplify();
                if (x.t == T.NUM && y.t == T.NUM) {
                    try { Cpx c = bin(t, x, y).eval(null); if (Math.abs(c.im) < 1e-12 && Double.isFinite(c.re)) return num(c.re); } catch (Exception ignored) {}
                }
                switch (t) {
                    case ADD:
                        if (x.isNum(0)) return y; if (y.isNum(0)) return x;
                        // sin²u + cos²u = 1
                        if (x.t == T.POW && y.t == T.POW && x.b.isNum(2) && y.b.isNum(2)
                                && x.a.t == T.FUNC && y.a.t == T.FUNC && same(x.a.a, y.a.a)
                                && ((x.a.name.equals("sin") && y.a.name.equals("cos"))
                                 || (x.a.name.equals("cos") && y.a.name.equals("sin")))) return num(1);
                        if (x.t == T.NUM && y.t == T.ADD && y.a.t == T.NUM) return bin(T.ADD, num(x.v + y.a.v), y.b).simplify();
                        if (y.t == T.NUM && x.t == T.ADD && x.a.t == T.NUM) return bin(T.ADD, num(y.v + x.a.v), x.b).simplify();
                        if (same(x, y)) return bin(T.MUL, num(2), x);
                        return bin(T.ADD, x, y);
                    case SUB:
                        if (y.isNum(0)) return x; if (x.isNum(0)) return un(T.NEG, y).simplify();
                        if (same(x, y)) return num(0);
                        return bin(T.SUB, x, y);
                    case MUL: {
                        if (x.isNum(0) || y.isNum(0)) return num(0);
                        if (x.isNum(1)) return y; if (y.isNum(1)) return x;
                        if (x.isNum(-1)) return un(T.NEG, y).simplify();
                        if (y.isNum(-1)) return un(T.NEG, x).simplify();
                        if (x.t == T.NUM && y.t == T.MUL && y.a.t == T.NUM) return bin(T.MUL, num(x.v * y.a.v), y.b).simplify();
                        if (y.t == T.NUM && x.t == T.MUL && x.a.t == T.NUM) return bin(T.MUL, num(y.v * x.a.v), x.b).simplify();
                        if (x.t == T.MUL && x.a.t == T.NUM && y.t == T.MUL && y.a.t == T.NUM)
                            return bin(T.MUL, num(x.a.v * y.a.v), bin(T.MUL, x.b, y.b)).simplify();
                        if (y.t == T.NUM && x.t != T.NUM) return bin(T.MUL, y, x); // coeff first
                        if (same(x, y)) return bin(T.POW, x, num(2));
                        if (x.t == T.POW && same(x.a, y) && x.b.t == T.NUM) return bin(T.POW, y, num(x.b.v + 1));
                        if (y.t == T.POW && same(y.a, x) && y.b.t == T.NUM) return bin(T.POW, x, num(y.b.v + 1));
                        if (x.t == T.POW && y.t == T.POW && same(x.a, y.a) && x.b.t == T.NUM && y.b.t == T.NUM)
                            return bin(T.POW, x.a, num(x.b.v + y.b.v)).simplify();
                        return bin(T.MUL, x, y);
                    }
                    case DIV:
                        if (x.isNum(0)) return num(0); if (y.isNum(1)) return x;
                        if (same(x, y)) return num(1);
                        if (x.t == T.MUL && x.a.t == T.NUM && y.t == T.MUL && y.a.t == T.NUM && y.a.v != 0)
                            return bin(T.DIV, bin(T.MUL, num(x.a.v / y.a.v), x.b), y.b).simplify();
                        if (y.t == T.NUM && x.t == T.MUL && x.a.t == T.NUM) return bin(T.MUL, num(x.a.v / y.v), x.b).simplify();
                        if (y.t == T.NUM) return bin(T.MUL, num(1 / y.v), x).simplify();
                        return bin(T.DIV, x, y);
                    case POW:
                        if (y.isNum(0)) return num(1); if (y.isNum(1)) return x;
                        if (x.isNum(0)) return num(0); if (x.isNum(1)) return num(1);
                        if (x.t == T.POW && x.b.t == T.NUM && y.t == T.NUM) return bin(T.POW, x.a, num(x.b.v * y.v)).simplify();
                        if (x.t == T.VAR && x.name.equals("e") && y.t == T.FUNC && y.name.equals("ln")) return y.a;
                        return bin(T.POW, x, y);
                    default: return bin(t, x, y);
                }
            }
        }
    }
    public boolean same(Expr o) { return same(this, o); }
    public static boolean same(Expr x, Expr y) {
        if (x == null || y == null) return x == y;
        if (x.t != y.t) return false;
        if (x.t == T.NUM) return Math.abs(x.v - y.v) < 1e-12;
        if (x.t == T.VAR || x.t == T.FUNC) { if (!x.name.equals(y.name)) return false; }
        return same(x.a, y.a) && same(x.b, y.b);
    }

    // ---------- differentiate ----------
    public Expr diff(String var) {
        switch (t) {
            case NUM: return num(0);
            case VAR: return num(name.equals(var) ? 1 : 0);
            case NEG: return un(T.NEG, a.diff(var));
            case ADD: return bin(T.ADD, a.diff(var), b.diff(var));
            case SUB: return bin(T.SUB, a.diff(var), b.diff(var));
            case MUL: return bin(T.ADD, bin(T.MUL, a.diff(var), b), bin(T.MUL, a, b.diff(var)));
            case DIV: return bin(T.DIV, bin(T.SUB, bin(T.MUL, a.diff(var), b), bin(T.MUL, a, b.diff(var))), bin(T.POW, b, num(2)));
            case POW: {
                if (b.t == T.NUM) return bin(T.MUL, bin(T.MUL, num(b.v), bin(T.POW, a, num(b.v - 1))), a.diff(var));
                if (a.t == T.VAR && a.name.equals("e")) return bin(T.MUL, this, b.diff(var));
                if (!b.hasVar(var)) return bin(T.MUL, bin(T.MUL, b, bin(T.POW, a, bin(T.SUB, b, num(1)))), a.diff(var));
                // general: a^b = e^(b ln a)
                return bin(T.MUL, this, bin(T.ADD, bin(T.MUL, b.diff(var), func("ln", a)), bin(T.DIV, bin(T.MUL, b, a.diff(var)), a)));
            }
            case FACT: return num(0);
            case FUNC: {
                Expr u = a, du = a.diff(var);
                Expr d;
                switch (name) {
                    case "sin": d = func("cos", u); break;
                    case "cos": d = un(T.NEG, func("sin", u)); break;
                    case "tan": d = bin(T.POW, func("sec", u), num(2)); break;
                    case "sec": d = bin(T.MUL, func("sec", u), func("tan", u)); break;
                    case "csc": case "cosec": d = un(T.NEG, bin(T.MUL, func("csc", u), func("cot", u))); break;
                    case "cot": d = un(T.NEG, bin(T.POW, func("csc", u), num(2))); break;
                    case "asin": d = bin(T.DIV, num(1), func("sqrt", bin(T.SUB, num(1), bin(T.POW, u, num(2))))); break;
                    case "acos": d = un(T.NEG, bin(T.DIV, num(1), func("sqrt", bin(T.SUB, num(1), bin(T.POW, u, num(2)))))); break;
                    case "atan": d = bin(T.DIV, num(1), bin(T.ADD, num(1), bin(T.POW, u, num(2)))); break;
                    case "sinh": d = func("cosh", u); break;
                    case "cosh": d = func("sinh", u); break;
                    case "tanh": d = bin(T.DIV, num(1), bin(T.POW, func("cosh", u), num(2))); break;
                    case "exp": d = func("exp", u); break;
                    case "ln": d = bin(T.DIV, num(1), u); break;
                    case "log": case "log10": d = bin(T.DIV, num(1), bin(T.MUL, u, func("ln", num(10)))); break;
                    case "sqrt": d = bin(T.DIV, num(1), bin(T.MUL, num(2), func("sqrt", u))); break;
                    case "cbrt": d = bin(T.DIV, num(1), bin(T.MUL, num(3), bin(T.POW, func("cbrt", u), num(2)))); break;
                    case "asec": d = bin(T.DIV, num(1), bin(T.MUL, func("abs", u), func("sqrt", bin(T.SUB, bin(T.POW, u, num(2)), num(1))))); break;
                    case "acsc": d = un(T.NEG, bin(T.DIV, num(1), bin(T.MUL, func("abs", u), func("sqrt", bin(T.SUB, bin(T.POW, u, num(2)), num(1)))))); break;
                    case "acot": d = un(T.NEG, bin(T.DIV, num(1), bin(T.ADD, num(1), bin(T.POW, u, num(2))))); break;
                    case "abs": d = bin(T.DIV, u, func("abs", u)); break;
                    default: d = num(0);
                }
                return bin(T.MUL, d, du);
            }
        }
        return num(0);
    }

    // ---------- integrate (returns null if unsupported) ----------
    private static int integrateDepth = 0;
    public Expr integrate(String var) {
        if (integrateDepth > 40) return null; // by-parts loops (sinx/x) end honestly
        integrateDepth++;
        try { return integrateInner(var); } finally { integrateDepth--; }
    }
    private Expr integrateInner(String var) {
        Expr e = simplify();
        if (!e.hasVar(var)) return bin(T.MUL, e, var(var));
        switch (e.t) {
            case VAR: return bin(T.DIV, bin(T.POW, e, num(2)), num(2));
            case NEG: { Expr r = e.a.integrate(var); return r == null ? null : un(T.NEG, r); }
            case ADD: case SUB: {
                Expr r1 = e.a.integrate(var), r2 = e.b.integrate(var);
                return (r1 == null || r2 == null) ? null : bin(e.t, r1, r2);
            }
            case DIV: {
                // a / f  ->  a * f^(-1)  (1/x^2 -> x^(-2), 1/(ax+b) -> (ax+b)^(-1))
                Expr inv = (e.b.t == T.POW && e.b.b.t == T.NUM)
                    ? bin(T.POW, e.b.a, num(-e.b.b.v))
                    : bin(T.POW, e.b, num(-1));
                return bin(T.MUL, e.a, inv).integrate(var);
            }
            case POW: {
                if (e.a.t == T.VAR && e.a.name.equals(var) && e.b.t == T.NUM) {
                    if (Math.abs(e.b.v + 1) < 1e-12) return func("ln", func("abs", var(var)));
                    return bin(T.DIV, bin(T.POW, var(var), num(e.b.v + 1)), num(e.b.v + 1));
                }
                if (e.a.t == T.VAR && e.a.name.equals("e")) { // e^(ax+b)
                    double[] lin = linear(e.b, var);
                    if (lin != null && lin[0] != 0) return bin(T.DIV, e, num(lin[0]));
                    if (!e.b.hasVar(var)) return bin(T.MUL, e, var(var));
                    return null;
                }
                if (e.b.t == T.NUM && e.a.hasVar(var)) { // (ax+b)^n
                    double[] lin = linear(e.a, var);
                    if (lin != null && lin[0] != 0) {
                        if (Math.abs(e.b.v + 1) < 1e-12) return bin(T.DIV, func("ln", func("abs", e.a)), num(lin[0]));
                        return bin(T.DIV, bin(T.POW, e.a, num(e.b.v + 1)), num(lin[0] * (e.b.v + 1)));
                    }
                }
                if (e.a.t == T.VAR && e.a.name.equals(var) && !e.b.hasVar(var)) {
                    // x^n with symbolic n (n ≠ −1): x^(n+1)/(n+1)
                    return bin(T.DIV, bin(T.POW, var(var), bin(T.ADD, e.b, num(1))), bin(T.ADD, e.b, num(1)));
                }
                if (!e.b.hasVar(var) && e.a.t == T.NUM) return null; // a^x handled in MUL? a^(kx)
                if (!e.a.hasVar(var) && e.b.hasVar(var)) {
                    double[] lin = linear(e.b, var);
                    if (lin != null && lin[0] != 0)
                        return bin(T.DIV, e, bin(T.MUL, num(lin[0]), func("ln", e.a)));
                }
                return null;
            }
            case FUNC: {
                double[] lin = linear(e.a, var);
                if (lin == null || lin[0] == 0) return null;
                double A = lin[0]; Expr u = e.a;
                switch (e.name) {
                    case "sin": return bin(T.DIV, un(T.NEG, func("cos", u)), num(A));
                    case "cos": return bin(T.DIV, func("sin", u), num(A));
                    case "tan": return bin(T.DIV, un(T.NEG, func("ln", func("abs", func("cos", u)))), num(A));
                    case "cot": return bin(T.DIV, func("ln", func("abs", func("sin", u))), num(A));
                    case "sec": return bin(T.DIV, func("ln", func("abs", bin(T.ADD, func("sec", u), func("tan", u)))), num(A));
                    case "csc": case "cosec": return bin(T.DIV, func("ln", func("abs", bin(T.SUB, func("csc", u), func("cot", u)))), num(A));
                    case "cbrt": return bin(T.MUL, num(3.0 / (4 * A)), bin(T.MUL, u, func("cbrt", u)));
                    case "exp": return bin(T.DIV, func("exp", u), num(A));
                    case "sinh": return bin(T.DIV, func("cosh", u), num(A));
                    case "cosh": return bin(T.DIV, func("sinh", u), num(A));
                    case "ln": if (u.t == T.VAR) return bin(T.SUB, bin(T.MUL, u, func("ln", u)), u); return null;
                    case "sqrt": { Expr r = bin(T.POW, u, num(0.5)).integrate(var); return r; }
                    case "asin": if (u.t == T.VAR) return bin(T.ADD, bin(T.MUL, u, func("asin", u)), func("sqrt", bin(T.SUB, num(1), bin(T.POW, u, num(2))))); return null;
                    case "acos": if (u.t == T.VAR) return bin(T.SUB, bin(T.MUL, u, func("acos", u)), func("sqrt", bin(T.SUB, num(1), bin(T.POW, u, num(2))))); return null;
                    case "atan": if (u.t == T.VAR) return bin(T.SUB, bin(T.MUL, u, func("atan", u)), bin(T.DIV, func("ln", bin(T.ADD, num(1), bin(T.POW, u, num(2)))), num(2))); return null;
                    default: return null;
                }
            }
            case MUL: {
                // constant factor
                if (!e.a.hasVar(var)) { Expr r = e.b.integrate(var); return r == null ? null : bin(T.MUL, e.a, r); }
                if (!e.b.hasVar(var)) { Expr r = e.a.integrate(var); return r == null ? null : bin(T.MUL, e.b, r); }
                // flatten factors
                List<Expr> fs = new ArrayList<>(); flattenMul(e, fs);
                Expr poly = null, other = null;
                for (Expr f : fs) {
                    if (isPolyFactor(f, var)) poly = poly == null ? f : bin(T.MUL, poly, f);
                    else other = other == null ? f : bin(T.MUL, other, f);
                }
                if (other != null && poly != null) {
                    // integration by parts: u=poly, dv=other  (works for x^n e^x, x^n sin/cos, x ln x via other=ln)
                    Expr v = other.integrate(var);
                    if (v != null) {
                        Expr du = poly.diff(var).simplify();
                        Expr rest = bin(T.MUL, v, du).simplify().integrate(var);
                        if (rest != null) return bin(T.SUB, bin(T.MUL, poly, v), rest);
                    }
                    // try u=other if other is ln/asin/atan and poly integrable
                    if (other.t == T.FUNC && (other.name.equals("ln") || other.name.equals("asin") || other.name.equals("atan") || other.name.equals("acos"))) {
                        Expr v2 = poly.integrate(var);
                        if (v2 != null) {
                            Expr rest = bin(T.MUL, v2, other.diff(var)).simplify().integrate(var);
                            if (rest != null) return bin(T.SUB, bin(T.MUL, other, v2), rest);
                        }
                    }
                }
                // e^(ax) * sin/cos(bx) standard
                Expr ec = expTrig(e, var);
                if (ec != null) return ec;
                // sin^2 / cos^2 handled via POW of func: rewrite
                return null;
            }
            default: return null;
        }
    }
    private static void flattenMul(Expr e, List<Expr> out) {
        if (e.t == T.MUL) { flattenMul(e.a, out); flattenMul(e.b, out); } else out.add(e);
    }
    private static boolean isPolyFactor(Expr f, String var) {
        return (f.t == T.VAR && f.name.equals(var)) || (f.t == T.POW && f.a.t == T.VAR && f.a.name.equals(var) && f.b.t == T.NUM);
    }
    private Expr expTrig(Expr e, String var) {
        List<Expr> fs = new ArrayList<>(); flattenMul(e, fs);
        Expr expPart = null, trigPart = null;
        for (Expr f : fs) {
            if ((f.t == T.POW && f.a.t == T.VAR && f.a.name.equals("e")) || (f.t == T.FUNC && f.name.equals("exp"))) expPart = f;
            else if (f.t == T.FUNC && (f.name.equals("sin") || f.name.equals("cos"))) trigPart = f;
            else return null;
        }
        if (expPart == null || trigPart == null) return null;
        Expr expArg = expPart.t == T.POW ? expPart.b : expPart.a;
        double[] l1 = linear(expArg, var), l2 = linear(trigPart.a, var);
        if (l1 == null || l2 == null) return null;
        double A = l1[0], B = l2[0], den = A * A + B * B;
        if (den == 0) return null;
        Expr ex = bin(T.POW, var("e"), expArg);
        Expr inner;
        if (trigPart.name.equals("sin"))
            inner = bin(T.SUB, bin(T.MUL, num(A), func("sin", trigPart.a)), bin(T.MUL, num(B), func("cos", trigPart.a)));
        else
            inner = bin(T.ADD, bin(T.MUL, num(A), func("cos", trigPart.a)), bin(T.MUL, num(B), func("sin", trigPart.a)));
        return bin(T.DIV, bin(T.MUL, ex, inner), num(den));
    }
    /** returns {a,b} if e = a*var+b with numeric a,b else null */
    public static double[] linear(Expr e, String var) {
        e = e.simplify();
        if (e.t == T.NUM) return new double[]{0, e.v};
        if (e.t == T.VAR && e.name.equals(var)) return new double[]{1, 0};
        if (e.t == T.NEG) { double[] r = linear(e.a, var); return r == null ? null : new double[]{-r[0], -r[1]}; }
        if (e.t == T.ADD || e.t == T.SUB) {
            double[] r1 = linear(e.a, var), r2 = linear(e.b, var);
            if (r1 == null || r2 == null) return null;
            double s = e.t == T.ADD ? 1 : -1;
            return new double[]{r1[0] + s * r2[0], r1[1] + s * r2[1]};
        }
        if (e.t == T.MUL) {
            double[] r1 = linear(e.a, var), r2 = linear(e.b, var);
            if (r1 == null || r2 == null) return null;
            if (r1[0] == 0) return new double[]{r1[1] * r2[0], r1[1] * r2[1]};
            if (r2[0] == 0) return new double[]{r2[1] * r1[0], r2[1] * r1[1]};
            return null;
        }
        if (e.t == T.DIV && e.b.t == T.NUM) { double[] r = linear(e.a, var); return r == null ? null : new double[]{r[0] / e.b.v, r[1] / e.b.v}; }
        return null;
    }
    /** polynomial coefficients ascending, or null if not polynomial in var */
    public static double[] polyCoeffs(Expr e, String var) {
        e = expand(e).simplify();
        Map<Integer, Double> m = new TreeMap<>();
        if (!collectPoly(e, var, 1, m)) return null;
        int deg = m.isEmpty() ? 0 : Collections.max(m.keySet());
        double[] c = new double[deg + 1];
        for (Map.Entry<Integer, Double> en : m.entrySet()) c[en.getKey()] = en.getValue();
        return c;
    }
    private static boolean collectPoly(Expr e, String var, double sign, Map<Integer, Double> m) {
        switch (e.t) {
            case NUM: m.merge(0, sign * e.v, Double::sum); return true;
            case VAR: if (e.name.equals(var)) { m.merge(1, sign, Double::sum); return true; } return false;
            case NEG: return collectPoly(e.a, var, -sign, m);
            case ADD: return collectPoly(e.a, var, sign, m) && collectPoly(e.b, var, sign, m);
            case SUB: return collectPoly(e.a, var, sign, m) && collectPoly(e.b, var, -sign, m);
            case MUL: {
                if (e.a.t == T.NUM) return collectPoly(e.b, var, sign * e.a.v, m);
                if (e.b.t == T.NUM) return collectPoly(e.a, var, sign * e.b.v, m);
                double[] p = polyCoeffsRaw(e, var);
                if (p == null) return false;
                for (int i = 0; i < p.length; i++) m.merge(i, sign * p[i], Double::sum);
                return true;
            }
            case POW: {
                if (e.a.t == T.VAR && e.a.name.equals(var) && e.b.t == T.NUM && e.b.v == Math.floor(e.b.v) && e.b.v >= 0) {
                    m.merge((int) e.b.v, sign, Double::sum); return true;
                }
                double[] p = polyCoeffsRaw(e, var);
                if (p == null) return false;
                for (int i = 0; i < p.length; i++) m.merge(i, sign * p[i], Double::sum);
                return true;
            }
            case DIV: if (e.b.t == T.NUM) return collectPoly(e.a, var, sign / e.b.v, m); return false;
            default: return false;
        }
    }
    private static double[] polyCoeffsRaw(Expr e, String var) {
        if (e.t == T.MUL) {
            double[] p = polyCoeffs(e.a, var), q = polyCoeffs(e.b, var);
            if (p == null || q == null) return null;
            double[] r = new double[p.length + q.length - 1];
            for (int i = 0; i < p.length; i++) for (int j = 0; j < q.length; j++) r[i + j] += p[i] * q[j];
            return r;
        }
        if (e.t == T.POW && e.b.t == T.NUM && e.b.v == Math.floor(e.b.v) && e.b.v >= 0 && e.b.v <= 12) {
            double[] p = polyCoeffs(e.a, var); if (p == null) return null;
            double[] r = {1};
            for (int k = 0; k < (int) e.b.v; k++) {
                double[] nr = new double[r.length + p.length - 1];
                for (int i = 0; i < r.length; i++) for (int j = 0; j < p.length; j++) nr[i + j] += r[i] * p[j];
                r = nr;
            }
            return r;
        }
        return null;
    }
    public static Expr expand(Expr e) {
        switch (e.t) {
            case ADD: return bin(T.ADD, expand(e.a), expand(e.b));
            case SUB: return bin(T.SUB, expand(e.a), expand(e.b));
            case NEG: return un(T.NEG, expand(e.a));
            case MUL: {
                Expr x = expand(e.a), y = expand(e.b);
                if (x.t == T.ADD || x.t == T.SUB) return expand(bin(x.t, bin(T.MUL, x.a, y), bin(T.MUL, x.b, y)));
                if (y.t == T.ADD || y.t == T.SUB) return expand(bin(y.t, bin(T.MUL, x, y.a), bin(T.MUL, x, y.b)));
                return bin(T.MUL, x, y);
            }
            case POW: {
                if (e.b.t == T.NUM && e.b.v == Math.floor(e.b.v) && e.b.v >= 2 && e.b.v <= 6) {
                    Expr r = expand(e.a);
                    for (int i = 1; i < (int) e.b.v; i++) r = expand(bin(T.MUL, r, expand(e.a)));
                    return r;
                }
                return bin(T.POW, expand(e.a), expand(e.b));
            }
            case DIV: return bin(T.DIV, expand(e.a), expand(e.b));
            case FUNC: return func(e.name, expand(e.a));
            default: return e;
        }
    }

    // ---------- formatting ----------
    public static String fmtNum(double v) {
        if (Double.isNaN(v)) return "undefined";
        if (Double.isInfinite(v)) return v > 0 ? "∞" : "−∞";
        if (Math.abs(v) < 5e-13) return "0";
        double r = Math.rint(v);
        if (Math.abs(v - r) < 1e-10 && Math.abs(r) < 1e15) return String.valueOf((long) r);
        // nice fraction?
        for (int d = 2; d <= 100; d++) {
            double n = v * d;
            if (Math.abs(n - Math.rint(n)) < 1e-9 && Math.abs(Math.rint(n)) < 10000) {
                long nn = (long) Math.rint(n); long g = gcd(Math.abs(nn), d);
                if (d / g != 1) return (nn / g) + "/" + (d / g) + " (≈" + trim(v) + ")";
            }
        }
        if (Math.abs(v - Math.PI) < 1e-12) return "π";
        if (Math.abs(v - Math.E) < 1e-12) return "e";
        return trim(v);
    }
    public static String trim(double v) {
        String s = String.format(Locale.US, "%.10g", v);
        if (s.contains("e") || s.contains("E")) {
            String[] p = s.split("[eE]");
            return stripZeros(p[0]) + "×10^" + Integer.parseInt(p[1]);
        }
        return stripZeros(s);
    }
    private static String stripZeros(String s) {
        if (s.contains(".")) { s = s.replaceAll("0+$", "").replaceAll("\\.$", ""); }
        return s.replace("-", "−");
    }
    private static long gcd(long a, long b) { return b == 0 ? a : gcd(b, a % b); }

    public String fmt() { return fmt(0); }
    private int prec() {
        switch (t) { case ADD: case SUB: return 1; case MUL: case DIV: return 2; case NEG: return 3; case POW: return 4; default: return 5; }
    }
    private String fmt(int parentPrec) {
        String s;
        switch (t) {
            case NUM: s = fmtNum(v); if (s.contains(" (≈")) s = s.substring(0, s.indexOf(" (≈")); break;
            case VAR: s = name.equals("pi") ? "π" : name.equals("theta") ? "θ" : name.equals("alpha") ? "α"
                    : name.equals("beta") ? "β" : name.equals("gamma") ? "γ" : name.equals("lambda") ? "λ"
                    : name.equals("mu") ? "μ" : name.equals("phi") ? "φ" : name.equals("omega") ? "ω"
                    : name.equals("delta") ? "δ" : name; break;
            case NEG: s = "−" + a.fmt(a.t == T.DIV ? 2 : 3); break;
            case FACT: s = a.fmt(5) + "!"; break;
            case FUNC: s = name.equals("sqrt") ? "√(" + a.fmt(0) + ")" : name + "(" + a.fmt(0) + ")"; break;
            case ADD: s = a.fmt(1) + " + " + b.fmt(1); break;
            case SUB: s = a.fmt(1) + " − " + b.fmt(2); break;
            case MUL: {
                String x = a.fmt(2), y = b.fmt(2);
                boolean implicit = (b.t == T.VAR || b.t == T.FUNC || b.t == T.MUL
                        || (b.t == T.POW && b.a.t == T.VAR) || b.t == T.FACT)
                        && !(a.t == T.NUM && b.t == T.NUM);
                s = implicit ? x + y : x + "·" + y;
                break;
            }
            case DIV: s = a.fmt(2) + "/" + b.fmt(3); break;
            case POW: s = a.fmt(5) + "^" + (b.t == T.NUM || b.t == T.VAR ? b.fmt(5) : "(" + b.fmt(0) + ")"); break;
            default: s = "?";
        }
        return prec() < parentPrec ? "(" + s + ")" : s;
    }
}
