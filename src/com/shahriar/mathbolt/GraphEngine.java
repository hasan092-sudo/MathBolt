package com.shahriar.mathbolt;
import java.util.*;
import java.util.regex.*;

/** Graph engine for MathBolt: parse natural graph commands (Bangla / English /
 *  Roman Bangla / mixed) and plain graph-screen input into curves, sample them
 *  for drawing, and analyse them (roots, intercepts, extrema, asymptotes,
 *  intersections, auto window, bilingual description).
 *
 *  Pure Java, no Android imports. Uses Expr only (parse / eval(Map) / fmtNum /
 *  polyCoeffs / linear). Graphing always uses RADIANS, regardless of the
 *  calculator DEG flag (saved/restored around every evaluation).
 *
 *  Kinds: EXPLICIT y=f(x); IMPLICIT F(x,y)=0 (incl. x=g(y), conics, xy=1);
 *  POLAR r=r(theta); PARAMETRIC x(t),y(t); INEQUALITY F(x,y) op 0.
 *  Unsupported forms (3D / z=..., differential equations, unknown parameters
 *  such as y=ax+b) parse to null — nothing is invented. */
public class GraphEngine {

    public enum Kind { EXPLICIT, IMPLICIT, POLAR, PARAMETRIC, INEQUALITY }

    public static class Curve {
        public Kind kind;
        public String text;      // original/normalized label for legend
        public String exprText;  // explicit f(x); implicit F(x,y) [=0]; polar r(theta);
                                 // parametric "x(t);y(t)"; inequality "F(x,y)<op>0"
        public String op = "";   // INEQUALITY: "<","<=",">",">=" ; else ""
        public Expr expr;        // main expr; parametric: xExpr
        public Expr expr2;       // parametric yExpr, else null
    }

    public static class Pt {
        public double x, y;
        public Pt(double x, double y) { this.x = x; this.y = y; }
        public String toString() { return "(" + fmt(x) + ", " + fmt(y) + ")"; }
    }

    private interface Fn { double apply(double x); }

    // ================= evaluation helpers =================

    private static double eval(Expr e, Map<String, Expr.Cpx> env) {
        if (e == null) return Double.NaN;
        boolean old = Expr.DEG; Expr.DEG = false; // graphs are in radians
        try {
            Expr.Cpx c = e.eval(env);
            if (!Double.isFinite(c.re) || Math.abs(c.im) > 1e-7 * (1 + Math.abs(c.re)))
                return Double.NaN;
            return c.re;
        } catch (Exception ex) { return Double.NaN; }
        finally { Expr.DEG = old; }
    }
    private static Map<String, Expr.Cpx> env1(String v, double x) {
        Map<String, Expr.Cpx> m = new HashMap<>();
        m.put(v, new Expr.Cpx(x, 0));
        // theta and t are interchangeable parameter names
        if (v.equals("theta")) m.put("t", new Expr.Cpx(x, 0));
        if (v.equals("t")) m.put("theta", new Expr.Cpx(x, 0));
        return m;
    }
    private static Map<String, Expr.Cpx> env2(double x, double y) {
        Map<String, Expr.Cpx> m = new HashMap<>();
        m.put("x", new Expr.Cpx(x, 0)); m.put("y", new Expr.Cpx(y, 0));
        return m;
    }
    static double evalXY(Expr e, double x, double y) { return eval(e, env2(x, y)); }
    static double eval1(Expr e, String v, double x) { return eval(e, env1(v, x)); }

    /** F(x,y) for a curve where that makes sense, else NaN. */
    private static double implicitF(Curve c, double x, double y) {
        switch (c.kind) {
            case IMPLICIT: case INEQUALITY: return evalXY(c.expr, x, y);
            case EXPLICIT: { double f = eval1(c.expr, "x", x); return Double.isNaN(f) ? Double.NaN : y - f; }
            default: return Double.NaN;
        }
    }

    // ================= command parsing =================

    private static final Pattern CMD_WORD = Pattern.compile(
        "(?i)\\b(graph|plot|draw|sketch|ako|anko|chitro|lekhachitro)\\b|লেখচিত্র|গ্রাফ|আঁকো|আঁক|অঙ্কন|প্লট");

    public static boolean isGraphCommand(String input) {
        if (input == null || !CMD_WORD.matcher(input).find()) return false;
        return parseCommand(input) != null;
    }

    /** Parse a natural graph command; null if it is not one / unsupported. */
    public static List<Curve> parseCommand(String input) {
        if (input == null || !CMD_WORD.matcher(input).find()) return null;
        String s = stripCommandPhrases(input.trim());
        if (s.isEmpty()) return null;
        return parseGraphInput(s);
    }

    /** Plain graph-screen input (no command word needed). Command phrases are
     *  also stripped if present, so this accepts everything parseCommand does. */
    public static List<Curve> parseGraphInput(String input) {
        if (input == null) return null;
        String s = stripCommandPhrases(input.trim());
        if (s.isEmpty()) return null;
        // honesty: 3D / differential equations are not 2D graphs
        String low = s.toLowerCase(Locale.US);
        if (low.contains("dy/dx") || low.contains("d^2") || low.contains("3d")
                || Pattern.compile("(?i)(?<![a-z])z\\s*=").matcher(s).find()
                || low.contains("surface") || low.contains("partial"))
            return null;
        boolean parametricHint = low.contains("parametric") || s.contains("প্যারামেট্রিক");
        s = s.replaceAll("(?i)\\bparametric\\b", " ").replace("প্যারামেট্রিক", " ");

        // split into chunks: ; newline " and " " এবং "
        String[] chunks = s.split("[;\\n\\r]+|\\s+এবং\\s+|(?i)\\s+and\\s+");
        List<Curve> out = new ArrayList<>();
        for (String chunk : chunks) {
            chunk = chunk.trim();
            if (chunk.isEmpty()) continue;
            Curve pc = tryParametricWhole(chunk, parametricHint);
            if (pc != null) { out.add(pc); continue; }
            List<String> parts = splitTopLevel(chunk, ',');
            for (int i = 0; i < parts.size(); i++) {
                String p = parts.get(i).trim();
                if (p.isEmpty()) continue;
                // parametric pair written with a comma: x=cos t, y=sin t
                if (i + 1 < parts.size()) {
                    Curve pair = tryParametricPair(p, parts.get(i + 1).trim(), parametricHint);
                    if (pair != null) { out.add(pair); i++; continue; }
                }
                Curve c = parseSingle(p);
                if (c == null) return null; // one bad piece -> whole input unsupported
                out.add(c);
            }
        }
        if (out.isEmpty() || out.size() > 8) return null;
        return out;
    }

    private static String stripCommandPhrases(String s) {
        String prev;
        do {
            prev = s;
            s = s.trim().replaceAll("^[:\\-–—]+\\s*", "").replaceAll("\\s*[:]+$", "");
            // leading: draw/plot/sketch/show (the) (graph|plot|curve) (of|for)
            s = s.replaceAll("(?i)^(please\\s+)?(draw|plot|sketch|show)\\s+(the\\s+)?(graph|plot|curve)?\\s*(of|for)?\\s*[:\\-]?\\s*", "");
            // leading: graph/chitro/lekho chitro + ako/anko/draw/koro/dekhao, or graph of
            s = s.replaceAll("(?i)^(lekho\\s*chitro|lekhachitro|graph|chitro|plot)\\s+(ako|anko|draw|koro|kor|dekhao|of|for)\\s*[:\\-]?\\s*", "");
            s = s.replaceAll("(?i)^(ako|anko)\\s+(graph|chitro|lekho\\s*chitro)?\\s*[:\\-]?\\s*", "");
            // bare leading graph/plot before an equation: "graph y<=2x+1"
            s = s.replaceAll("(?i)^(graph|plot|chitro)\\s+(?=[a-zA-Z0-9(])", "");
            s = s.replaceAll("(?i)^(ekti|ekta)\\s+(graph|chitro)\\s+(ako|anko)?\\s*", "");
            // Bangla leading
            s = s.replaceAll("^(একটি|একটা)?\\s*(লেখচিত্র|গ্রাফ|চিত্র|প্লট)\\s*(আঁকো|আঁক|অঙ্কন\\s*করো|অঙ্কন|দেখাও)?\\s*[:\\-]?\\s*", "");
            s = s.replaceAll("^(আঁকো|আঁক|অঙ্কন\\s*করো|দেখাও)\\s+(লেখচিত্র|গ্রাফ|চিত্র)?\\s*[:\\-]?\\s*", "");
            // shape word + equation: "circle x^2+y^2=25", "বৃত্ত x^2+y^2=25"
            s = s.replaceAll("(?i)^(circle|ellipse|parabola|hyperbola|line|curve|function)\\s+(of\\s+)?(?=[^a-zA-Z]|y\\s*=|x\\s*=|r\\s*=|f\\s*\\()", "");
            s = s.replaceAll("^(বৃত্ত|উপবৃত্ত|পরাবৃত্ত|অধিবৃত্ত|সরলরেখা|ফাংশন)\\s*(এর)?\\s*(?=[^\\u0980-\\u09FF]|y\\s*=|x\\s*=|r\\s*=)", "");
            // trailing: er graph (ako) / এর গ্রাফ / graph ako / ako / আঁকো
            s = s.replaceAll("(?i)\\s+(er|এর)\\s+(lekho\\s*chitro|lekhachitro|graph|chitro|গ্রাফ|লেখচিত্র|চিত্র)(\\s+(ako|anko|আঁকো|draw))?\\s*\\.?\\s*$", "");
            s = s.replaceAll("(?i)\\s+(graph|chitro|গ্রাফ|লেখচিত্র)\\s+(ako|anko|আঁকো)\\s*\\.?\\s*$", "");
            s = s.replaceAll("(?i)\\s+(ako|anko|আঁকো)\\s*\\.?\\s*$", "");
        } while (!s.equals(prev));
        return s.trim();
    }

    private static List<String> splitTopLevel(String s, char sep) {
        List<String> out = new ArrayList<>();
        int depth = 0, start = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '(' || c == '[' || c == '{') depth++;
            else if (c == ')' || c == ']' || c == '}') depth--;
            else if (c == sep && depth == 0) { out.add(s.substring(start, i)); start = i + 1; }
        }
        out.add(s.substring(start));
        return out;
    }

    private static Expr tryParse(String text) {
        try { return Expr.parse(text); } catch (Exception e) { return null; }
    }
    private static boolean varsOk(Expr e, String... allowed) {
        Set<String> allow = new HashSet<>(Arrays.asList(allowed));
        allow.add("pi"); allow.add("e");
        for (String v : e.vars()) if (!allow.contains(v)) return false;
        return true;
    }
    private static String label(String s) {
        s = s.trim().replaceAll("\\s+", " ")
             .replaceAll("(?i)\\btheta\\b", "θ").replaceAll("(?i)\\bpi\\b", "π")
             .replace("≤", "<=").replace("≥", ">=");
        s = s.replaceAll("\\s*(<=|>=|<|>|=)\\s*", " $1 ");
        return s.trim();
    }
    private static Curve mk(Kind k, String text, String exprText, Expr e) {
        Curve c = new Curve(); c.kind = k; c.text = label(text);
        c.exprText = exprText.trim(); c.expr = e; c.op = "";
        return c;
    }

    /** "x=cos t, y=sin t" / "x=t^2 y=t^3" as one chunk, else null. */
    private static Curve tryParametricWhole(String chunk, boolean hint) {
        Matcher mx = Pattern.compile("(?i)(?<![a-z])x\\s*=(?!=)").matcher(chunk);
        Matcher my = Pattern.compile("(?i)(?<![a-z])y\\s*=(?!=)").matcher(chunk);
        if (!mx.find() || !my.find()) return null;
        String xRhs, yRhs;
        if (mx.start() < my.start()) {
            if (chunk.substring(0, mx.start()).trim().length() > 0) return null;
            xRhs = chunk.substring(mx.end(), my.start());
            yRhs = chunk.substring(my.end());
        } else {
            if (chunk.substring(0, my.start()).trim().length() > 0) return null;
            yRhs = chunk.substring(my.end(), mx.start());
            xRhs = chunk.substring(mx.end());
        }
        xRhs = xRhs.replaceAll("[,;\\s]+$", "").trim();
        yRhs = yRhs.replaceAll("[,;\\s]+$", "").trim();
        return parametricCurve(xRhs, yRhs, hint, chunk);
    }
    private static Curve tryParametricPair(String p1, String p2, boolean hint) {
        String[] a = assign(p1), b = assign(p2);
        if (a == null || b == null) return null;
        if (a[0].equals("x") && b[0].equals("y"))
            return parametricCurve(a[1], b[1], hint, p1 + ", " + p2);
        if (a[0].equals("y") && b[0].equals("x"))
            return parametricCurve(b[1], a[1], hint, p1 + ", " + p2);
        return null;
    }
    private static Curve parametricCurve(String xRhs, String yRhs, boolean hint, String whole) {
        Expr xe = tryParse(xRhs), ye = tryParse(yRhs);
        if (xe == null || ye == null) return null;
        if (!varsOk(xe, "t", "theta") || !varsOk(ye, "t", "theta")) return null;
        boolean hasParam = xe.hasVar("t") || xe.hasVar("theta") || ye.hasVar("t") || ye.hasVar("theta");
        if (!hasParam && !hint) return null; // x=3, y=4 is two lines, not parametric
        Curve c = mk(Kind.PARAMETRIC, whole, xRhs.trim() + ";" + yRhs.trim(), xe);
        c.expr2 = ye;
        return c;
    }
    /** returns {lhsVar, rhs} for "y = ..." style, else null */
    private static String[] assign(String p) {
        Matcher m = Pattern.compile("(?i)^\\s*([a-z])\\s*=(?!=)\\s*(.+)$", Pattern.DOTALL).matcher(p.trim());
        if (!m.matches()) return null;
        return new String[]{m.group(1).toLowerCase(Locale.US), m.group(2).trim()};
    }

    private static Curve parseSingle(String p) {
        p = p.trim().replaceAll("\\.\\s*$", "").replace("==", "=");
        if (p.isEmpty()) return null;

        // ---- inequality: top-level < <= > >= ≤ ≥ ----
        int[] ineq = findTopLevelOp(p);
        if (ineq != null) {
            String lhs = p.substring(0, ineq[0]).trim();
            String op = p.substring(ineq[0], ineq[0] + ineq[1]).replace("≤", "<=").replace("≥", ">=");
            String rhs = p.substring(ineq[0] + ineq[1]).trim();
            Expr le = tryParse(lhs), re = tryParse(rhs);
            if (le == null || re == null) return null;
            Expr f = Expr.bin(Expr.T.SUB, le, re);
            if (!varsOk(f, "x", "y")) return null;
            Curve c = mk(Kind.INEQUALITY, p, "(" + lhs + ")-(" + rhs + ")" + op + "0", f);
            c.op = op;
            return c;
        }

        // ---- equality ----
        int eq = findTopLevel(p, '=');
        if (eq >= 0) {
            String lhs = p.substring(0, eq).trim();
            String rhs = p.substring(eq + 1).trim();
            if (lhs.isEmpty() || rhs.isEmpty()) return null;
            String lhsLow = lhs.toLowerCase(Locale.US).replaceAll("\\s+", "");
            Expr re = tryParse(rhs);
            if (re == null) return null;
            // y = f(x)  /  f(x) = ...  /  g(x) = ...
            if (lhsLow.equals("y") || lhsLow.matches("[a-z]\\(x\\)")) {
                if (varsOk(re, "x")) return mk(Kind.EXPLICIT, p, rhs, re);
                // y appears on RHS too -> implicit
                Expr le = tryParse(lhsLow.equals("y") ? "y" : lhs);
                if (le != null && varsOk(Expr.bin(Expr.T.SUB, le, re), "x", "y"))
                    return mk(Kind.IMPLICIT, p, "(" + lhs + ")-(" + rhs + ")",
                              Expr.bin(Expr.T.SUB, le, re));
                return null;
            }
            // r = r(theta)
            if (lhsLow.equals("r")) {
                if (varsOk(re, "theta", "t")) return mk(Kind.POLAR, p, rhs, re);
                return null;
            }
            // theta = const (ray) and other single unknown letters: unsupported
            if (lhsLow.equals("theta") || lhsLow.equals("θ")) return null;
            // general implicit F(x,y)=0, incl. x=g(y), x=3, x^2=4, y^2=9
            Expr le = tryParse(lhs);
            if (le == null) return null;
            Expr f = Expr.bin(Expr.T.SUB, le, re);
            if (!varsOk(f, "x", "y")) return null;
            if (f.vars().isEmpty()) return null; // "3=3" is not a curve
            return mk(Kind.IMPLICIT, p, "(" + lhs + ")-(" + rhs + ")", f);
        }

        // ---- bare expression ----
        Expr e = tryParse(p);
        if (e == null) return null;
        Set<String> vs = e.vars();
        if (varsOk(e, "x")) return mk(Kind.EXPLICIT, "y = " + p, p, e);       // "sin x", "x^2-4x+3", "5"
        if (varsOk(e, "theta", "t") && (e.hasVar("theta") || e.hasVar("t")))
            return mk(Kind.POLAR, "r = " + p, p, e);                            // "2cos(theta)"
        if (varsOk(e, "x", "y") && (e.hasVar("x") || e.hasVar("y")))
            return mk(Kind.IMPLICIT, p + " = 0", p, e);                         // "x^2+y^2-25"
        return null;
    }

    /** {index, length} of top-level inequality operator, or null */
    private static int[] findTopLevelOp(String s) {
        int depth = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '(' || c == '[' || c == '{') depth++;
            else if (c == ')' || c == ']' || c == '}') depth--;
            else if (depth == 0 && (c == '<' || c == '>' || c == '≤' || c == '≥')) {
                int len = (i + 1 < s.length() && s.charAt(i + 1) == '=') ? 2 : 1;
                return new int[]{i, len};
            }
        }
        return null;
    }
    private static int findTopLevel(String s, char target) {
        int depth = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '(' || c == '[' || c == '{') depth++;
            else if (c == ')' || c == ']' || c == '}') depth--;
            else if (c == target && depth == 0) return i;
        }
        return -1;
    }

    // ================= sampling =================

    /** n points across [xMin,xMax]; y = NaN where undefined (gaps/asymptotes). */
    public static List<Pt> sampleExplicit(Curve c, double xMin, double xMax, int n) {
        List<Pt> out = new ArrayList<>();
        if (n < 2) n = 2;
        Map<String, Expr.Cpx> env = env1("x", 0);
        for (int i = 0; i < n; i++) {
            double x = xMin + (xMax - xMin) * i / (n - 1);
            env.get("x").re = x;
            out.add(new Pt(x, eval(c.expr, env)));
        }
        return out;
    }

    /** Theta range used by samplePolar: 0..2pi, extended to 0..4pi only when
     *  the curve does not close at 2pi but does close at 4pi (e.g. r=sin(theta/2)). */
    public static double polarThetaMax(Curve c) {
        double r0 = eval1(c.expr, "theta", 0);
        double r2 = eval1(c.expr, "theta", 2 * Math.PI);
        if (Double.isNaN(r0) || Double.isNaN(r2)) return 2 * Math.PI;
        if (Math.abs(r2 - r0) > 1e-6 * (1 + Math.abs(r0))) {
            double r4 = eval1(c.expr, "theta", 4 * Math.PI);
            if (!Double.isNaN(r4) && Math.abs(r4 - r0) <= 1e-6 * (1 + Math.abs(r0)))
                return 4 * Math.PI;
        }
        return 2 * Math.PI;
    }

    public static List<Pt> samplePolar(Curve c, int n) {
        List<Pt> out = new ArrayList<>();
        if (n < 2) n = 2;
        double tMax = polarThetaMax(c);
        Map<String, Expr.Cpx> env = env1("theta", 0);
        for (int i = 0; i < n; i++) {
            double th = tMax * i / (n - 1);
            env.get("theta").re = th; env.get("t").re = th;
            double r = eval(c.expr, env);
            if (Double.isNaN(r)) out.add(new Pt(Double.NaN, Double.NaN));
            else out.add(new Pt(r * Math.cos(th), r * Math.sin(th)));
        }
        return out;
    }

    /** t range used by sampleParametric: [0,2pi] if both parts are purely
     *  trig-periodic in t (circle/ellipse/Lissajous); [-2pi,2pi] if trig mixes
     *  with bare t (cycloid); otherwise [-2,2] (polynomial curves stay on screen). */
    public static double[] parametricTRange(Curve c) {
        boolean bare = hasBareParam(c.expr) || hasBareParam(c.expr2);
        boolean trig = hasTrigParam(c.expr) || hasTrigParam(c.expr2);
        if (trig && !bare) return new double[]{0, 2 * Math.PI};
        if (trig) return new double[]{-2 * Math.PI, 2 * Math.PI};
        return new double[]{-2, 2};
    }
    private static boolean hasBareParam(Expr e) { return hasBareParam(e, false); }
    private static boolean hasBareParam(Expr e, boolean inTrig) {
        if (e == null) return false;
        if (e.t == Expr.T.VAR && (e.name.equals("t") || e.name.equals("theta"))) return !inTrig;
        boolean childTrig = inTrig || (e.t == Expr.T.FUNC && isTrig(e.name));
        return hasBareParam(e.a, childTrig) || hasBareParam(e.b, childTrig);
    }
    private static boolean hasTrigParam(Expr e) {
        if (e == null) return false;
        if (e.t == Expr.T.FUNC && isTrig(e.name)
                && (e.a.hasVar("t") || e.a.hasVar("theta"))) return true;
        return hasTrigParam(e.a) || hasTrigParam(e.b);
    }
    private static boolean isTrig(String n) {
        return n.equals("sin") || n.equals("cos") || n.equals("tan")
            || n.equals("sec") || n.equals("csc") || n.equals("cosec") || n.equals("cot");
    }

    public static List<Pt> sampleParametric(Curve c, int n) {
        List<Pt> out = new ArrayList<>();
        if (n < 2) n = 2;
        double[] tr = parametricTRange(c);
        Map<String, Expr.Cpx> env = env1("t", 0);
        for (int i = 0; i < n; i++) {
            double t = tr[0] + (tr[1] - tr[0]) * i / (n - 1);
            env.get("t").re = t; env.get("theta").re = t;
            out.add(new Pt(eval(c.expr, env), eval(c.expr2, env)));
        }
        return out;
    }

    /** Marching squares for F(x,y)=0. Returns segment endpoint pairs
     *  (list size is even: p0,p1, p0,p1, ...). Saddle cells are resolved with
     *  the cell-centre sign. Cells touching a NaN corner are skipped. */
    public static List<Pt> implicitSegments(Curve c, double xMin, double xMax,
                                            double yMin, double yMax, int nx, int ny) {
        List<Pt> out = new ArrayList<>();
        if (nx < 1) nx = 1; if (ny < 1) ny = 1;
        double dx = (xMax - xMin) / nx, dy = (yMax - yMin) / ny;
        double[][] v = new double[ny + 1][nx + 1];
        Map<String, Expr.Cpx> env = env2(0, 0);
        for (int j = 0; j <= ny; j++)
            for (int i = 0; i <= nx; i++) {
                env.get("x").re = xMin + i * dx;
                env.get("y").re = yMin + j * dy;
                v[j][i] = eval(c.expr, env);
            }
        for (int j = 0; j < ny; j++) {
            for (int i = 0; i < nx; i++) {
                double x0 = xMin + i * dx, y0 = yMin + j * dy;
                double v00 = v[j][i], v10 = v[j][i + 1], v11 = v[j + 1][i + 1], v01 = v[j + 1][i];
                if (Double.isNaN(v00) || Double.isNaN(v10) || Double.isNaN(v11) || Double.isNaN(v01))
                    continue;
                int idx = (v00 > 0 ? 1 : 0) | (v10 > 0 ? 2 : 0) | (v11 > 0 ? 4 : 0) | (v01 > 0 ? 8 : 0);
                if (idx == 0 || idx == 15) continue;
                // edge crossing points: bottom, right, top, left
                Pt bot = interp(x0, y0, v00, x0 + dx, y0, v10);
                Pt rig = interp(x0 + dx, y0, v10, x0 + dx, y0 + dy, v11);
                Pt top = interp(x0, y0 + dy, v01, x0 + dx, y0 + dy, v11);
                Pt lef = interp(x0, y0, v00, x0, y0 + dy, v01);
                switch (idx) {
                    case 1: case 14: seg(out, lef, bot); break;
                    case 2: case 13: seg(out, bot, rig); break;
                    case 3: case 12: seg(out, lef, rig); break;
                    case 4: case 11: seg(out, rig, top); break;
                    case 6: case 9:  seg(out, bot, top); break;
                    case 7: case 8:  seg(out, lef, top); break;
                    case 5: { // saddle: v00,v11 positive
                        double vc = evalXY(c.expr, x0 + dx / 2, y0 + dy / 2);
                        if (vc > 0) { seg(out, lef, top); seg(out, bot, rig); }
                        else        { seg(out, lef, bot); seg(out, rig, top); }
                        break;
                    }
                    case 10: { // saddle: v10,v01 positive
                        double vc = evalXY(c.expr, x0 + dx / 2, y0 + dy / 2);
                        if (vc > 0) { seg(out, lef, bot); seg(out, rig, top); }
                        else        { seg(out, lef, top); seg(out, bot, rig); }
                        break;
                    }
                    default: break;
                }
            }
        }
        return out;
    }
    private static Pt interp(double x1, double y1, double v1, double x2, double y2, double v2) {
        double t = (v2 - v1) == 0 ? 0.5 : -v1 / (v2 - v1);
        if (t < 0) t = 0; if (t > 1) t = 1;
        return new Pt(x1 + t * (x2 - x1), y1 + t * (y2 - y1));
    }
    private static void seg(List<Pt> out, Pt a, Pt b) { out.add(a); out.add(b); }

    /** Cell centres inside the inequality region (for shading). */
    public static List<Pt> inequalityInside(Curve c, double xMin, double xMax,
                                            double yMin, double yMax, int nx, int ny) {
        List<Pt> out = new ArrayList<>();
        if (nx < 1) nx = 1; if (ny < 1) ny = 1;
        double dx = (xMax - xMin) / nx, dy = (yMax - yMin) / ny;
        Map<String, Expr.Cpx> env = env2(0, 0);
        for (int j = 0; j < ny; j++)
            for (int i = 0; i < nx; i++) {
                double x = xMin + (i + 0.5) * dx, y = yMin + (j + 0.5) * dy;
                env.get("x").re = x; env.get("y").re = y;
                double f = eval(c.expr, env);
                if (Double.isNaN(f)) continue;
                boolean inside;
                if (c.op.equals("<")) inside = f < 0;
                else if (c.op.equals("<=")) inside = f <= 1e-12;
                else if (c.op.equals(">")) inside = f > 0;
                else inside = f >= -1e-12;
                if (inside) out.add(new Pt(x, y));
            }
        return out;
    }

    // ================= 1-D numeric core =================

    /** Zeros of f on [lo,hi]: sign-change bisection + tangent-touch detection. */
    private static List<Double> scanZeros(Fn f, double lo, double hi, int steps) {
        List<Double> roots = new ArrayList<>();
        double[] xs = new double[steps + 1], ys = new double[steps + 1];
        for (int i = 0; i <= steps; i++) {
            xs[i] = lo + (hi - lo) * i / steps;
            ys[i] = f.apply(xs[i]);
        }
        for (int i = 0; i < steps; i++) {
            double a = xs[i], b = xs[i + 1], fa = ys[i], fb = ys[i + 1];
            if (Double.isNaN(fa) || Double.isNaN(fb)) continue;
            if (fa == 0) addRoot(roots, a);
            else if (fa * fb < 0) {
                // reject asymptote sign flips: |f| explodes toward the bracket centre
                double mid = (a + b) / 2, fm = f.apply(mid);
                double r = bisect(f, a, b, fa);
                double fr = f.apply(r);
                if (!Double.isNaN(fr) && Math.abs(fr) < 1e-6 * (1 + Math.abs(fa) + Math.abs(fb))
                        || (!Double.isNaN(fm) && Math.abs(fm) <= Math.max(Math.abs(fa), Math.abs(fb))))
                    addRoot(roots, r);
            }
        }
        if (ys[steps] == 0) addRoot(roots, xs[steps]);
        // tangent touches: local min of |f| that truly reaches ~0
        for (int i = 1; i < steps; i++) {
            if (Double.isNaN(ys[i]) || Double.isNaN(ys[i - 1]) || Double.isNaN(ys[i + 1])) continue;
            double ai = Math.abs(ys[i]);
            if (ai <= Math.abs(ys[i - 1]) && ai <= Math.abs(ys[i + 1]) && ai < 1e-3) {
                double r = goldenMinAbs(f, xs[i - 1], xs[i + 1]);
                if (Math.abs(f.apply(r)) < 1e-9) addRoot(roots, r);
            }
        }
        Collections.sort(roots);
        return roots;
    }
    private static void addRoot(List<Double> roots, double r) {
        r = snap(r);
        for (double q : roots) if (Math.abs(q - r) < 1e-6) return;
        roots.add(r);
    }
    private static double bisect(Fn f, double a, double b, double fa) {
        for (int i = 0; i < 90; i++) {
            double m = (a + b) / 2, fm = f.apply(m);
            if (Double.isNaN(fm)) break;
            if (fa * fm <= 0) b = m; else { a = m; fa = fm; }
        }
        return (a + b) / 2;
    }
    private static double goldenMinAbs(Fn f, double a, double b) {
        double gr = (Math.sqrt(5) - 1) / 2;
        double c = b - gr * (b - a), d = a + gr * (b - a);
        for (int i = 0; i < 90; i++) {
            if (Math.abs(f.apply(c)) < Math.abs(f.apply(d))) { b = d; d = c; c = b - gr * (b - a); }
            else { a = c; c = d; d = a + gr * (b - a); }
        }
        return (a + b) / 2;
    }
    /** Snap near-integers / near half-integers for clean reporting. */
    private static double snap(double v) {
        if (Math.abs(v) < 1e-5) return 0;
        double r = Math.rint(v);
        if (Math.abs(v - r) < 1e-9) return r;
        double h = Math.rint(v * 2) / 2;
        if (Math.abs(v - h) < 1e-9) return h;
        return v;
    }
    private static List<Pt> dedupeSort(List<Pt> pts, double tol) {
        List<Pt> out = new ArrayList<>();
        for (Pt p : pts) {
            if (Double.isNaN(p.x) || Double.isNaN(p.y)) continue;
            Pt q = new Pt(snap(p.x), snap(p.y));
            boolean dup = false;
            for (Pt e : out) if (Math.abs(e.x - q.x) < tol && Math.abs(e.y - q.y) < tol) { dup = true; break; }
            if (!dup) out.add(q);
        }
        Collections.sort(out, new Comparator<Pt>() {
            public int compare(Pt a, Pt b) {
                if (Math.abs(a.x - b.x) > 1e-9) return a.x < b.x ? -1 : 1;
                return a.y < b.y ? -1 : (a.y > b.y ? 1 : 0);
            }
        });
        return out;
    }

    // ================= analysis =================

    /** Roots / x-intercepts. Explicit: f(x)=0 on [-10,10] (widened to [-25,25]
     *  if none found there). Implicit: F(x,0)=0. Polar/parametric: x-axis
     *  crossings of the sampled curve. Inequality: empty. */
    public static List<Pt> roots(Curve c) {
        List<Pt> out = new ArrayList<>();
        if (c.kind == Kind.EXPLICIT) {
            final Expr e = c.expr;
            Fn f = new Fn() { public double apply(double x) { return eval1(e, "x", x); } };
            List<Double> rs = scanZeros(f, -10, 10, 4000);
            if (rs.isEmpty()) rs = scanZeros(f, -25, 25, 5000);
            for (double r : rs) out.add(new Pt(r, 0));
        } else if (c.kind == Kind.IMPLICIT) {
            final Expr e = c.expr;
            Fn f = new Fn() { public double apply(double x) { return evalXY(e, x, 0); } };
            List<Double> rs = scanZeros(f, -15, 15, 6000);
            if (rs.isEmpty()) rs = scanZeros(f, -40, 40, 8000);
            for (double r : rs) out.add(new Pt(r, 0));
        } else if (c.kind == Kind.POLAR || c.kind == Kind.PARAMETRIC) {
            List<Pt> pts = c.kind == Kind.POLAR ? samplePolar(c, 1440) : sampleParametric(c, 1440);
            for (int i = 0; i + 1 < pts.size(); i++) {
                Pt a = pts.get(i), b = pts.get(i + 1);
                if (Double.isNaN(a.y) || Double.isNaN(b.y)) continue;
                if (a.y == 0) out.add(new Pt(a.x, 0));
                else if (a.y * b.y < 0) {
                    double t = -a.y / (b.y - a.y);
                    out.add(new Pt(a.x + t * (b.x - a.x), 0));
                }
            }
            out = dedupeSort(out, 1e-4);
        }
        return out;
    }

    /** All y-intercepts (x=0 crossings), sorted by y. */
    public static List<Pt> yIntercepts(Curve c) {
        List<Pt> out = new ArrayList<>();
        if (c.kind == Kind.EXPLICIT) {
            double y = eval1(c.expr, "x", 0);
            if (!Double.isNaN(y)) out.add(new Pt(0, snap(y)));
        } else if (c.kind == Kind.IMPLICIT) {
            final Expr e = c.expr;
            Fn f = new Fn() { public double apply(double y) { return evalXY(e, 0, y); } };
            List<Double> rs = scanZeros(f, -15, 15, 6000);
            if (rs.isEmpty()) rs = scanZeros(f, -40, 40, 8000);
            for (double r : rs) out.add(new Pt(0, r));
        } else if (c.kind == Kind.POLAR || c.kind == Kind.PARAMETRIC) {
            List<Pt> pts = c.kind == Kind.POLAR ? samplePolar(c, 1440) : sampleParametric(c, 1440);
            for (int i = 0; i + 1 < pts.size(); i++) {
                Pt a = pts.get(i), b = pts.get(i + 1);
                if (Double.isNaN(a.x) || Double.isNaN(b.x)) continue;
                if (a.x == 0) out.add(new Pt(0, a.y));
                else if (a.x * b.x < 0) {
                    double t = -a.x / (b.x - a.x);
                    out.add(new Pt(0, a.y + t * (b.y - a.y)));
                }
            }
            out = dedupeSort(out, 1e-4);
        }
        return out;
    }

    /** One y-intercept (smallest |y|, positive on a tie), or null.
     *  Use yIntercepts() when a curve may cross the y-axis more than once. */
    public static Pt yIntercept(Curve c) {
        List<Pt> all = yIntercepts(c);
        if (all.isEmpty()) return null;
        Pt best = all.get(0);
        for (Pt p : all)
            if (Math.abs(p.y) < Math.abs(best.y) - 1e-12
                    || (Math.abs(Math.abs(p.y) - Math.abs(best.y)) <= 1e-12 && p.y > best.y))
                best = p;
        return best;
    }

    /** Local extrema of an explicit curve in [-10,10] (empty for other kinds). */
    public static List<Pt> extrema(Curve c) {
        List<Pt> out = new ArrayList<>();
        if (c.kind != Kind.EXPLICIT) return out;
        final Expr e = c.expr;
        Fn deriv = new Fn() { public double apply(double x) {
            double h = 1e-6;
            double fp = eval1(e, "x", x + h), fm = eval1(e, "x", x - h);
            if (Double.isNaN(fp) || Double.isNaN(fm)) return Double.NaN;
            return (fp - fm) / (2 * h);
        }};
        for (double r : scanZeros(deriv, -10, 10, 4000)) {
            double y = eval1(e, "x", r);
            if (Double.isNaN(y)) continue;
            double d = 1e-4;
            double yl = eval1(e, "x", r - d), yr = eval1(e, "x", r + d);
            if (Double.isNaN(yl) || Double.isNaN(yr)) continue;
            boolean isMin = y <= yl + 1e-9 && y <= yr + 1e-9;
            boolean isMax = y >= yl - 1e-9 && y >= yr - 1e-9;
            if (isMin || isMax) out.add(new Pt(r, snap(y)));
        }
        return dedupeSort(out, 1e-5);
    }

    /** Vertical asymptotes of an explicit curve in [-10,10], by blow-up scan.
     *  May be empty (none found / not explicit). */
    public static List<Double> verticalAsymptotes(Curve c) {
        List<Double> out = new ArrayList<>();
        if (c.kind != Kind.EXPLICIT) return out;
        final Expr e = c.expr;
        int steps = 8000; double lo = -10, hi = 10;
        double[] xs = new double[steps + 1], ys = new double[steps + 1];
        for (int i = 0; i <= steps; i++) {
            xs[i] = lo + (hi - lo) * i / steps;
            ys[i] = eval1(e, "x", xs[i]);
        }
        for (int i = 1; i < steps; i++) {
            if (Double.isNaN(ys[i])) continue;
            double ai = Math.abs(ys[i]);
            if (ai < 100) continue;
            double al = Double.isNaN(ys[i - 1]) ? 0 : Math.abs(ys[i - 1]);
            double ar = Double.isNaN(ys[i + 1]) ? 0 : Math.abs(ys[i + 1]);
            if (ai < al || ai < ar) continue; // need a local |f| peak
            // refine: maximise |f| in the bracket; a true asymptote explodes
            double a = xs[i - 1], b = xs[i + 1];
            double gr = (Math.sqrt(5) - 1) / 2;
            double p = b - gr * (b - a), q = a + gr * (b - a);
            for (int k = 0; k < 80; k++) {
                double fp = Math.abs(eval1(e, "x", p)), fq = Math.abs(eval1(e, "x", q));
                if (Double.isNaN(fp)) fp = 0; if (Double.isNaN(fq)) fq = 0;
                if (fp > fq) { b = q; q = p; p = b - gr * (b - a); }
                else { a = p; p = q; q = a + gr * (b - a); }
            }
            double cand = (a + b) / 2;
            double fc = Math.abs(eval1(e, "x", cand));
            double near = Math.max(Math.abs(eval1(e, "x", cand - 1e-7)),
                                   Math.abs(eval1(e, "x", cand + 1e-7)));
            if (fc > 1e5 || near > 1e5 || Double.isInfinite(fc)) {
                double s = snap(cand);
                // snap to a multiple of pi/2 when very close (tan/sec asymptotes)
                double k = Math.rint(s / (Math.PI / 2));
                if (k != 0 && Math.abs(s - k * Math.PI / 2) < 1e-6) s = k * Math.PI / 2;
                boolean dup = false;
                for (double v : out) if (Math.abs(v - s) < 1e-4) { dup = true; break; }
                if (!dup) out.add(s);
            }
        }
        Collections.sort(out);
        return out;
    }

    // ================= intersections =================

    /** Intersection points, deduped and sorted by x then y.
     *  Explicit-explicit and explicit-implicit: accurate 1-D scan on [-15,15]
     *  (widened once if empty). Other pairs (implicit-implicit incl. conics,
     *  polar/parametric): polyline segment crossings, Newton-refined when both
     *  curves have an implicit F(x,y) form. Coincident curves and pairs
     *  involving an inequality return an empty list. */
    public static List<Pt> intersections(Curve a, Curve b) {
        List<Pt> out = new ArrayList<>();
        if (a.kind == Kind.INEQUALITY || b.kind == Kind.INEQUALITY) return out;
        if (a.kind == Kind.EXPLICIT && b.kind == Kind.EXPLICIT) {
            final Expr ea = a.expr, eb = b.expr;
            Fn h = new Fn() { public double apply(double x) {
                double u = eval1(ea, "x", x), v = eval1(eb, "x", x);
                return (Double.isNaN(u) || Double.isNaN(v)) ? Double.NaN : u - v;
            }};
            if (identicallyZero(h)) return out; // coincident
            List<Double> rs = scanZeros(h, -15, 15, 6000);
            if (rs.isEmpty()) rs = scanZeros(h, -40, 40, 8000);
            for (double r : rs) {
                double y = eval1(ea, "x", r);
                if (!Double.isNaN(y)) out.add(new Pt(r, y));
            }
            return dedupeSort(out, 1e-5);
        }
        if ((a.kind == Kind.EXPLICIT && b.kind == Kind.IMPLICIT)
                || (a.kind == Kind.IMPLICIT && b.kind == Kind.EXPLICIT)) {
            final Curve ex = a.kind == Kind.EXPLICIT ? a : b;
            final Curve im = a.kind == Kind.EXPLICIT ? b : a;
            Fn g = new Fn() { public double apply(double x) {
                double y = eval1(ex.expr, "x", x);
                return Double.isNaN(y) ? Double.NaN : evalXY(im.expr, x, y);
            }};
            if (identicallyZero(g)) return out;
            List<Double> rs = scanZeros(g, -15, 15, 6000);
            if (rs.isEmpty()) rs = scanZeros(g, -40, 40, 8000);
            for (double r : rs) {
                double y = eval1(ex.expr, "x", r);
                if (!Double.isNaN(y)) out.add(new Pt(r, y));
            }
            return dedupeSort(out, 1e-5);
        }
        // generic: segment crossings over the union window
        List<Curve> both = Arrays.asList(a, b);
        double[] w = autoWindow(both);
        List<Pt> segA = curveSegments(a, w), segB = curveSegments(b, w);
        for (int i = 0; i + 1 < segA.size(); i += 2)
            for (int j = 0; j + 1 < segB.size(); j += 2) {
                Pt p = segmentCross(segA.get(i), segA.get(i + 1), segB.get(j), segB.get(j + 1));
                if (p != null) out.add(p);
            }
        out = dedupeSort(out, 0.02);
        // Newton refine where both have F(x,y) forms (implicit/explicit)
        List<Pt> refined = new ArrayList<>();
        for (Pt p : out) {
            Pt q = newtonRefine(a, b, p);
            refined.add(q != null ? q : p);
        }
        return dedupeSort(refined, 1e-4);
    }
    private static boolean identicallyZero(Fn f) {
        int zero = 0, total = 0;
        for (int i = 0; i <= 40; i++) {
            double v = f.apply(-10 + 0.5 * i);
            if (Double.isNaN(v)) continue;
            total++;
            if (Math.abs(v) < 1e-9) zero++;
        }
        return total > 10 && zero == total;
    }
    private static List<Pt> curveSegments(Curve c, double[] w) {
        List<Pt> segs = new ArrayList<>();
        List<Pt> pts;
        switch (c.kind) {
            case IMPLICIT: case INEQUALITY:
                return implicitSegments(c, w[0], w[1], w[2], w[3], 180, 180);
            case EXPLICIT: pts = sampleExplicit(c, w[0], w[1], 1200); break;
            case POLAR: pts = samplePolar(c, 1440); break;
            case PARAMETRIC: pts = sampleParametric(c, 1440); break;
            default: pts = new ArrayList<>();
        }
        for (int i = 0; i + 1 < pts.size(); i++) {
            Pt p = pts.get(i), q = pts.get(i + 1);
            if (Double.isNaN(p.x) || Double.isNaN(p.y) || Double.isNaN(q.x) || Double.isNaN(q.y)) continue;
            if (Math.hypot(q.x - p.x, q.y - p.y) > (w[1] - w[0])) continue; // asymptote jump
            segs.add(p); segs.add(q);
        }
        return segs;
    }
    private static Pt segmentCross(Pt p1, Pt p2, Pt p3, Pt p4) {
        double d1x = p2.x - p1.x, d1y = p2.y - p1.y;
        double d2x = p4.x - p3.x, d2y = p4.y - p3.y;
        double den = d1x * d2y - d1y * d2x;
        if (Math.abs(den) < 1e-14) return null;
        double t = ((p3.x - p1.x) * d2y - (p3.y - p1.y) * d2x) / den;
        double u = ((p3.x - p1.x) * d1y - (p3.y - p1.y) * d1x) / den;
        if (t < -1e-9 || t > 1 + 1e-9 || u < -1e-9 || u > 1 + 1e-9) return null;
        return new Pt(p1.x + t * d1x, p1.y + t * d1y);
    }
    private static Pt newtonRefine(Curve a, Curve b, Pt start) {
        if (a.kind == Kind.POLAR || a.kind == Kind.PARAMETRIC
                || b.kind == Kind.POLAR || b.kind == Kind.PARAMETRIC) return null;
        double x = start.x, y = start.y, h = 1e-6;
        for (int i = 0; i < 30; i++) {
            double fa = implicitF(a, x, y), fb = implicitF(b, x, y);
            if (Double.isNaN(fa) || Double.isNaN(fb)) return null;
            double fax = (implicitF(a, x + h, y) - implicitF(a, x - h, y)) / (2 * h);
            double fay = (implicitF(a, x, y + h) - implicitF(a, x, y - h)) / (2 * h);
            double fbx = (implicitF(b, x + h, y) - implicitF(b, x - h, y)) / (2 * h);
            double fby = (implicitF(b, x, y + h) - implicitF(b, x, y - h)) / (2 * h);
            double det = fax * fby - fay * fbx;
            if (Double.isNaN(det) || Math.abs(det) < 1e-14) return null;
            double dx = (-fa * fby + fb * fay) / det;
            double dy = (-fax * fb + fbx * fa) / det;
            x += dx; y += dy;
            if (Math.hypot(dx, dy) < 1e-12) break;
        }
        double fa = implicitF(a, x, y), fb = implicitF(b, x, y);
        double ga = Math.hypot((implicitF(a, x + h, y) - implicitF(a, x - h, y)) / (2 * h),
                               (implicitF(a, x, y + h) - implicitF(a, x, y - h)) / (2 * h));
        double gb = Math.hypot((implicitF(b, x + h, y) - implicitF(b, x - h, y)) / (2 * h),
                               (implicitF(b, x, y + h) - implicitF(b, x, y - h)) / (2 * h));
        if (Double.isNaN(fa) || Double.isNaN(fb)) return null;
        if (Math.abs(fa) / Math.max(ga, 1e-12) > 1e-5 || Math.abs(fb) / Math.max(gb, 1e-12) > 1e-5)
            return null;
        return new Pt(x, y);
    }

    // ================= conic recognition =================

    /** Coefficients {A,B,C,D,E,F} of A x^2+B xy+C y^2+D x+E y+F, or null if the
     *  expression is not a polynomial of degree <= 2 in x,y. */
    static double[] conicCoeffs(Expr e) {
        Map<Integer, Double> m = new HashMap<>();
        if (!collectPoly2(Expr.expand(e), 1, m)) return null;
        for (int k : m.keySet()) {
            int px = k / 10, py = k % 10;
            if (px + py > 2) return null;
        }
        return new double[]{get(m, 20), get(m, 11), get(m, 2), get(m, 10), get(m, 1), get(m, 0)};
    }
    private static double get(Map<Integer, Double> m, int k) {
        Double v = m.get(k); return v == null ? 0 : v;
    }
    private static boolean collectPoly2(Expr e, double sign, Map<Integer, Double> m) {
        switch (e.t) {
            case NUM: merge(m, 0, sign * e.v); return true;
            case VAR:
                if (e.name.equals("x")) { merge(m, 10, sign); return true; }
                if (e.name.equals("y")) { merge(m, 1, sign); return true; }
                if (e.name.equals("pi")) { merge(m, 0, sign * Math.PI); return true; }
                if (e.name.equals("e")) { merge(m, 0, sign * Math.E); return true; }
                return false;
            case NEG: return collectPoly2(e.a, -sign, m);
            case ADD: return collectPoly2(e.a, sign, m) && collectPoly2(e.b, sign, m);
            case SUB: return collectPoly2(e.a, sign, m) && collectPoly2(e.b, -sign, m);
            case MUL: {
                Map<Integer, Double> m1 = new HashMap<>(), m2 = new HashMap<>();
                if (!collectPoly2(e.a, 1, m1) || !collectPoly2(e.b, 1, m2)) return false;
                for (Map.Entry<Integer, Double> en1 : m1.entrySet())
                    for (Map.Entry<Integer, Double> en2 : m2.entrySet()) {
                        int px = en1.getKey() / 10 + en2.getKey() / 10;
                        int py = en1.getKey() % 10 + en2.getKey() % 10;
                        if (px > 9 || py > 9) return false;
                        merge(m, px * 10 + py, sign * en1.getValue() * en2.getValue());
                    }
                return true;
            }
            case POW: {
                if (e.b.t != Expr.T.NUM || e.b.v != Math.floor(e.b.v) || e.b.v < 0 || e.b.v > 4)
                    return false;
                Map<Integer, Double> base = new HashMap<>();
                if (!collectPoly2(e.a, 1, base)) return false;
                Map<Integer, Double> r = new HashMap<>(); r.put(0, 1.0);
                for (int i = 0; i < (int) e.b.v; i++) {
                    Map<Integer, Double> nr = new HashMap<>();
                    for (Map.Entry<Integer, Double> en1 : r.entrySet())
                        for (Map.Entry<Integer, Double> en2 : base.entrySet()) {
                            int px = en1.getKey() / 10 + en2.getKey() / 10;
                            int py = en1.getKey() % 10 + en2.getKey() % 10;
                            if (px > 9 || py > 9) return false;
                            Double old = nr.get(px * 10 + py);
                            nr.put(px * 10 + py, (old == null ? 0 : old) + en1.getValue() * en2.getValue());
                        }
                    r = nr;
                }
                for (Map.Entry<Integer, Double> en : r.entrySet())
                    merge(m, en.getKey(), sign * en.getValue());
                return true;
            }
            case DIV: {
                if (e.b.t == Expr.T.NUM && e.b.v != 0) return collectPoly2(e.a, sign / e.b.v, m);
                return false;
            }
            default: return false;
        }
    }
    private static void merge(Map<Integer, Double> m, int k, double v) {
        Double old = m.get(k);
        m.put(k, (old == null ? 0 : old) + v);
    }

    // ================= auto window =================

    /** {xMin,xMax,yMin,yMax} sensible fit for the curves together.
     *  Bounded implicit curves (circle/ellipse) fit their extent + padding
     *  (x^2+y^2=25 -> [-6,6]x[-6,6]); polar/parametric fit sampled extent;
     *  explicit fits robust y-range over x in [-10,10]; default [-10,10]^2. */
    public static double[] autoWindow(List<Curve> curves) {
        double[] w = null;
        if (curves != null)
            for (Curve c : curves) {
                double[] cw = curveWindow(c);
                if (w == null) w = cw;
                else {
                    w[0] = Math.min(w[0], cw[0]); w[1] = Math.max(w[1], cw[1]);
                    w[2] = Math.min(w[2], cw[2]); w[3] = Math.max(w[3], cw[3]);
                }
            }
        if (w == null) w = new double[]{-10, 10, -10, 10};
        // sanity: positive span, minimum span 4
        w = ensureSpan(w, 0, 1); w = ensureSpan(w, 2, 3);
        return w;
    }
    private static double[] ensureSpan(double[] w, int lo, int hi) {
        if (!(w[hi] > w[lo])) { double c = Double.isFinite(w[lo]) ? w[lo] : 0; w[lo] = c - 5; w[hi] = c + 5; }
        if (w[hi] - w[lo] < 4) {
            double c = (w[lo] + w[hi]) / 2;
            w[lo] = c - 2; w[hi] = c + 2;
        }
        return w;
    }
    private static double[] curveWindow(Curve c) {
        switch (c.kind) {
            case POLAR: return ptsWindow(samplePolar(c, 720));
            case PARAMETRIC: return ptsWindow(sampleParametric(c, 720));
            case EXPLICIT: return explicitWindow(c);
            case IMPLICIT: case INEQUALITY: return implicitWindow(c);
            default: return new double[]{-10, 10, -10, 10};
        }
    }
    private static double[] ptsWindow(List<Pt> pts) {
        double xLo = Double.POSITIVE_INFINITY, xHi = Double.NEGATIVE_INFINITY;
        double yLo = Double.POSITIVE_INFINITY, yHi = Double.NEGATIVE_INFINITY;
        for (Pt p : pts) {
            if (Double.isNaN(p.x) || Double.isNaN(p.y)
                    || Math.abs(p.x) > 1e6 || Math.abs(p.y) > 1e6) continue;
            xLo = Math.min(xLo, p.x); xHi = Math.max(xHi, p.x);
            yLo = Math.min(yLo, p.y); yHi = Math.max(yHi, p.y);
        }
        if (!Double.isFinite(xLo)) return new double[]{-10, 10, -10, 10};
        double px = Math.max(0.1 * (xHi - xLo), 0.4), py = Math.max(0.1 * (yHi - yLo), 0.4);
        return new double[]{xLo - px, xHi + px, yLo - py, yHi + py};
    }
    private static double[] explicitWindow(Curve c) {
        List<Double> ys = new ArrayList<>();
        double xLo = 10, xHi = -10;
        for (Pt p : sampleExplicit(c, -10, 10, 401)) {
            if (Double.isNaN(p.y) || Math.abs(p.y) > 1e6) continue;
            ys.add(p.y); xLo = Math.min(xLo, p.x); xHi = Math.max(xHi, p.x);
        }
        if (ys.isEmpty()) { // defined only far away, e.g. sqrt(x-20)
            for (Pt p : sampleExplicit(c, -50, 50, 1001)) {
                if (Double.isNaN(p.y) || Math.abs(p.y) > 1e6) continue;
                ys.add(p.y); xLo = Math.min(xLo, p.x); xHi = Math.max(xHi, p.x);
            }
            if (ys.isEmpty()) return new double[]{-10, 10, -10, 10};
            double[] yw = robustY(ys);
            double pad = Math.max(1, 0.15 * (xHi - xLo));
            return new double[]{xLo - pad, xHi + pad, yw[0], yw[1]};
        }
        double[] yw = robustY(ys);
        // keep roots/extrema visible
        for (Pt p : roots(c)) yw[1] = Math.max(yw[1], 0.5);
        for (Pt p : extrema(c)) {
            if (p.y > yw[1] && p.y < 25) yw[1] = p.y + 1;
            if (p.y < yw[0] && p.y > -25) yw[0] = p.y - 1;
        }
        return new double[]{-10, 10, yw[0], yw[1]};
    }
    private static double[] robustY(List<Double> ys) {
        Collections.sort(ys);
        double lo = ys.get((int) (0.02 * (ys.size() - 1)));
        double hi = ys.get((int) (0.98 * (ys.size() - 1)));
        lo = Math.max(lo, -12); hi = Math.min(hi, 12);
        if (hi - lo < 2) { double mid = (lo + hi) / 2; lo = mid - 1; hi = mid + 1; }
        double pad = 0.15 * (hi - lo);
        return new double[]{lo - pad, hi + pad};
    }
    private static double[] implicitWindow(Curve c) {
        double R = 12;
        List<Pt> segs = implicitSegments(c, -R, R, -R, R, 120, 120);
        if (segs.isEmpty()) {
            R = 40;
            segs = implicitSegments(c, -R, R, -R, R, 160, 160);
            if (segs.isEmpty()) return new double[]{-10, 10, -10, 10};
        }
        double xLo = 1e18, xHi = -1e18, yLo = 1e18, yHi = -1e18;
        for (Pt p : segs) {
            xLo = Math.min(xLo, p.x); xHi = Math.max(xHi, p.x);
            yLo = Math.min(yLo, p.y); yHi = Math.max(yHi, p.y);
        }
        boolean touches = xLo < -R + 0.6 || xHi > R - 0.6 || yLo < -R + 0.6 || yHi > R - 0.6;
        if (!touches) { // bounded curve: fit extent + 10% of span each side
            double px = Math.max(0.1 * (xHi - xLo), 0.4), py = Math.max(0.1 * (yHi - yLo), 0.4);
            return new double[]{xLo - px, xHi + px, yLo - py, yHi + py};
        }
        // unbounded: default window, shifted to a conic centre if it is far off
        double cx = 0, cy = 0;
        double[] cc = conicCoeffs(c.expr);
        if (cc != null) {
            double det = 4 * cc[0] * cc[2] - cc[1] * cc[1];
            if (Math.abs(det) > 1e-12) {
                cx = (cc[1] * cc[4] - 2 * cc[2] * cc[3]) / det;
                cy = (cc[1] * cc[3] - 2 * cc[0] * cc[4]) / det;
                if (!Double.isFinite(cx) || Math.abs(cx) > 20) cx = 0;
                if (!Double.isFinite(cy) || Math.abs(cy) > 20) cy = 0;
            }
        }
        return new double[]{cx - 10, cx + 10, cy - 10, cy + 10};
    }

    // ================= describe =================

    /** Bilingual info text. Only computed features are stated — nothing invented. */
    public static String describe(List<Curve> curves, boolean bn) {
        if (curves == null || curves.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (Curve c : curves) {
            if (sb.length() > 0) sb.append("\n");
            sb.append(c.text).append("  [").append(kindName(c.kind, bn)).append("]");
            List<String> lines = new ArrayList<>();
            switch (c.kind) {
                case EXPLICIT: describeExplicit(c, bn, lines); break;
                case IMPLICIT: describeImplicit(c, bn, lines); break;
                case POLAR: describePolar(c, bn, lines); break;
                case PARAMETRIC: describeParametric(c, bn, lines); break;
                case INEQUALITY: describeInequality(c, bn, lines); break;
            }
            for (String l : lines) sb.append("\n  • ").append(l);
        }
        // pairwise intersections
        for (int i = 0; i < curves.size(); i++)
            for (int j = i + 1; j < curves.size(); j++) {
                Curve a = curves.get(i), b = curves.get(j);
                if (a.kind == Kind.INEQUALITY || b.kind == Kind.INEQUALITY) continue;
                List<Pt> pts = intersections(a, b);
                sb.append("\n").append(bn ? "ছেদবিন্দু" : "Intersections")
                  .append(" (").append(a.text).append(" ∩ ").append(b.text).append("): ");
                if (pts.isEmpty())
                    sb.append(bn ? "দৃশ্যমান পরিসরে কোনো ছেদবিন্দু পাওয়া যায়নি (অথবা লেখ দুটি একই)"
                                 : "none found in the searched range (or the curves coincide)");
                else sb.append(joinPts(pts, 12));
            }
        return sb.toString();
    }
    private static String kindName(Kind k, boolean bn) {
        switch (k) {
            case EXPLICIT: return bn ? "স্পষ্ট ফাংশন y=f(x)" : "explicit y=f(x)";
            case IMPLICIT: return bn ? "অন্তর্নিহিত F(x,y)=0" : "implicit F(x,y)=0";
            case POLAR: return bn ? "পোলার r(θ)" : "polar r(θ)";
            case PARAMETRIC: return bn ? "প্যারামেট্রিক" : "parametric";
            case INEQUALITY: return bn ? "অসমতা (ছায়া-অঞ্চল)" : "inequality (shaded region)";
            default: return "";
        }
    }
    private static void describeExplicit(Curve c, boolean bn, List<String> lines) {
        double[] poly = null;
        try { poly = Expr.polyCoeffs(c.expr, "x"); } catch (Exception ignored) {}
        if (poly != null && poly.length == 3 && Math.abs(poly[2]) > 1e-12) {
            double a = poly[2], b = poly.length > 1 ? poly[1] : 0, cc = poly[0];
            double vx = -b / (2 * a), vy = cc - b * b / (4 * a);
            lines.add((bn ? "পরাবৃত্ত, শীর্ষবিন্দু " : "Parabola, vertex ")
                    + new Pt(snap(vx), snap(vy)) + (a > 0
                    ? (bn ? ", ঊর্ধ্বমুখী (সর্বনিম্ন মান " + fmt(snap(vy)) + ")"
                          : ", opens upward (minimum " + fmt(snap(vy)) + ")")
                    : (bn ? ", নিম্নমুখী (সর্বোচ্চ মান " + fmt(snap(vy)) + ")"
                          : ", opens downward (maximum " + fmt(snap(vy)) + ")")));
        } else if (poly != null && poly.length == 2 && Math.abs(poly[1]) > 1e-12) {
            lines.add((bn ? "সরলরেখা, ঢাল " : "Straight line, slope ") + fmt(poly[1]));
        }
        List<Pt> rs = roots(c);
        lines.add((bn ? "মূল / x-ছেদ: " : "Roots / x-intercepts: ")
                + (rs.isEmpty() ? (bn ? "[-10,10]-এ নেই" : "none in [-10,10]") : joinPts(rs, 12)));
        Pt yi = yIntercept(c);
        lines.add((bn ? "y-ছেদ: " : "y-intercept: ")
                + (yi == null ? (bn ? "নেই (x=0-তে অনির্ধারিত)" : "none (undefined at x=0)") : yi.toString()));
        if (poly == null || poly.length != 3) {
            List<Pt> ex = extrema(c);
            if (!ex.isEmpty())
                lines.add((bn ? "স্থানীয় চরম বিন্দু: " : "Local extrema: ") + joinPts(ex, 8));
        }
        List<Double> asym = verticalAsymptotes(c);
        if (!asym.isEmpty()) {
            StringBuilder s = new StringBuilder(bn ? "উল্লম্ব অসীমতট: x = " : "Vertical asymptotes: x = ");
            for (int i = 0; i < Math.min(asym.size(), 8); i++) {
                if (i > 0) s.append(", ");
                s.append(fmtPi(asym.get(i)));
            }
            if (asym.size() > 8) s.append(", …");
            lines.add(s.toString());
        }
        // trig period / amplitude
        double[] trig = trigInfo(c.expr);
        if (trig != null) {
            lines.add((bn ? "পর্যায়কাল: " : "Period: ") + fmtPi(trig[0]));
            if (!Double.isNaN(trig[1]))
                lines.add((bn ? "বিস্তার ≈ " : "Amplitude ≈ ") + fmt(trig[1]));
        }
    }
    /** {period, amplitudeOrNaN} if the expr is built from trig of (a x+b) with a
     *  single |a|, else null. Amplitude only when x occurs solely inside trig. */
    private static double[] trigInfo(Expr e) {
        List<double[]> found = new ArrayList<>(); // {a, isTanLike}
        collectTrig(e, found);
        if (found.isEmpty()) return null;
        double a0 = Math.abs(found.get(0)[0]);
        boolean tanLike = found.get(0)[1] > 0;
        for (double[] f : found) {
            if (Math.abs(Math.abs(f[0]) - a0) > 1e-9) return null; // mixed frequencies
            if ((f[1] > 0) != tanLike && f[1] > 0) tanLike = true;
        }
        if (a0 == 0) return null;
        double period = (tanLike && found.size() == 1 && found.get(0)[1] > 0)
                ? Math.PI / a0 : 2 * Math.PI / a0;
        double amp = Double.NaN;
        if (!hasBareX(e, false)) {
            double lo = 1e18, hi = -1e18;
            for (int i = 0; i <= 720; i++) {
                double y = eval1(e, "x", period * i / 720);
                if (Double.isNaN(y) || Math.abs(y) > 1e6) { lo = hi = Double.NaN; break; }
                lo = Math.min(lo, y); hi = Math.max(hi, y);
            }
            if (!Double.isNaN(lo) && hi > lo) amp = (hi - lo) / 2;
        }
        return new double[]{period, amp};
    }
    private static void collectTrig(Expr e, List<double[]> out) {
        if (e == null) return;
        if (e.t == Expr.T.FUNC && isTrig(e.name)) {
            double[] lin = null;
            try { lin = Expr.linear(e.a, "x"); } catch (Exception ignored) {}
            if (lin != null && lin[0] != 0) {
                boolean tanLike = e.name.equals("tan") || e.name.equals("cot");
                out.add(new double[]{lin[0], tanLike ? 1 : 0});
            }
        }
        collectTrig(e.a, out); collectTrig(e.b, out);
    }
    private static boolean hasBareX(Expr e, boolean inTrig) {
        if (e == null) return false;
        if (e.t == Expr.T.VAR && e.name.equals("x")) return !inTrig;
        boolean child = inTrig || (e.t == Expr.T.FUNC && isTrig(e.name));
        return hasBareX(e.a, child) || hasBareX(e.b, child);
    }

    private static void describeImplicit(Curve c, boolean bn, List<String> lines) {
        double[] cc = conicCoeffs(c.expr);
        if (cc != null) {
            double A = cc[0], B = cc[1], C = cc[2], D = cc[3], E = cc[4], F = cc[5];
            boolean quad = Math.abs(A) > 1e-12 || Math.abs(B) > 1e-12 || Math.abs(C) > 1e-12;
            if (!quad && (Math.abs(D) > 1e-12 || Math.abs(E) > 1e-12)) {
                lines.add(bn ? "সরলরেখা" : "Straight line");
            } else if (quad) {
                double disc = B * B - 4 * A * C;
                // circle: A=C, B=0
                if (Math.abs(B) < 1e-12 && Math.abs(A - C) < 1e-12 && Math.abs(A) > 1e-12) {
                    double cx = -D / (2 * A), cy = -E / (2 * A);
                    double r2 = cx * cx + cy * cy - F / A;
                    if (r2 > 0)
                        lines.add((bn ? "বৃত্ত, কেন্দ্র " : "Circle, centre ")
                                + new Pt(snap(cx), snap(cy))
                                + (bn ? ", ব্যাসার্ধ " : ", radius ") + fmt(Math.sqrt(r2)));
                    else if (Math.abs(r2) <= 1e-12)
                        lines.add((bn ? "একটি বিন্দু " : "Single point ") + new Pt(snap(cx), snap(cy)));
                    else
                        lines.add(bn ? "বাস্তব লেখ নেই (r² < 0)" : "No real curve (r² < 0)");
                } else if (disc < -1e-12) {
                    lines.add(bn ? "উপবৃত্ত-ধরনের কনিক" : "Ellipse-type conic");
                    addAxisAlignedAxes(cc, bn, lines);
                } else if (disc > 1e-12) {
                    lines.add(bn ? "অধিবৃত্ত-ধরনের কনিক" : "Hyperbola-type conic");
                    addAxisAlignedAxes(cc, bn, lines);
                } else {
                    lines.add(bn ? "পরাবৃত্ত-ধরনের কনিক" : "Parabola-type conic");
                }
            }
        }
        List<Pt> rs = roots(c);
        lines.add((bn ? "x-ছেদ: " : "x-intercepts: ")
                + (rs.isEmpty() ? (bn ? "পাওয়া যায়নি" : "none found") : joinPts(rs, 12)));
        List<Pt> ys = yIntercepts(c);
        lines.add((bn ? "y-ছেদ: " : "y-intercepts: ")
                + (ys.isEmpty() ? (bn ? "পাওয়া যায়নি" : "none found") : joinPts(ys, 12)));
    }
    private static void addAxisAlignedAxes(double[] cc, boolean bn, List<String> lines) {
        double A = cc[0], B = cc[1], C = cc[2], D = cc[3], E = cc[4], F = cc[5];
        if (Math.abs(B) > 1e-12 || Math.abs(A) < 1e-12 || Math.abs(C) < 1e-12) return;
        double cx = -D / (2 * A), cy = -E / (2 * C);
        double k = A * cx * cx + C * cy * cy - F; // A(x-cx)^2 + C(y-cy)^2 = k
        if (k / A > 0 && k / C > 0)
            lines.add((bn ? "কেন্দ্র " : "Centre ") + new Pt(snap(cx), snap(cy))
                    + (bn ? ", অর্ধ-অক্ষ a=" : ", semi-axes a=") + fmt(Math.sqrt(k / A))
                    + ", b=" + fmt(Math.sqrt(k / C)));
        else if (k != 0)
            lines.add((bn ? "কেন্দ্র " : "Centre ") + new Pt(snap(cx), snap(cy)));
    }
    private static void describePolar(Curve c, boolean bn, List<String> lines) {
        double tMax = polarThetaMax(c);
        lines.add((bn ? "θ পরিসর: 0 থেকে " : "θ range: 0 to ") + fmtPi(tMax));
        double rLo = 1e18, rHi = -1e18;
        for (int i = 0; i <= 720; i++) {
            double r = eval1(c.expr, "theta", tMax * i / 720);
            if (Double.isNaN(r)) continue;
            rLo = Math.min(rLo, r); rHi = Math.max(rHi, r);
        }
        if (rHi >= rLo)
            lines.add((bn ? "r-এর পরিসর ≈ [" : "r range ≈ [") + fmt(rLo) + ", " + fmt(rHi) + "]");
        List<Pt> rs = roots(c);
        if (!rs.isEmpty())
            lines.add((bn ? "x-অক্ষ ছেদ: " : "x-axis crossings: ") + joinPts(rs, 12));
    }
    private static void describeParametric(Curve c, boolean bn, List<String> lines) {
        double[] tr = parametricTRange(c);
        lines.add((bn ? "t পরিসর: [" : "t range: [") + fmtPi(tr[0]) + ", " + fmtPi(tr[1]) + "]");
        List<Pt> pts = sampleParametric(c, 720);
        double xLo = 1e18, xHi = -1e18, yLo = 1e18, yHi = -1e18;
        for (Pt p : pts) {
            if (Double.isNaN(p.x) || Double.isNaN(p.y)) continue;
            xLo = Math.min(xLo, p.x); xHi = Math.max(xHi, p.x);
            yLo = Math.min(yLo, p.y); yHi = Math.max(yHi, p.y);
        }
        if (xHi >= xLo) {
            lines.add("x ≈ [" + fmt(xLo) + ", " + fmt(xHi) + "]");
            lines.add("y ≈ [" + fmt(yLo) + ", " + fmt(yHi) + "]");
        }
    }
    private static void describeInequality(Curve c, boolean bn, List<String> lines) {
        lines.add((bn ? "সীমানা: " : "Boundary: ") + c.text.replace(c.op, "=")
                + (c.op.contains("=")
                    ? (bn ? " (সীমানাসহ)" : " (boundary included)")
                    : (bn ? " (সীমানা ছাড়া)" : " (boundary excluded)")));
        double f0 = evalXY(c.expr, 0, 0);
        if (!Double.isNaN(f0) && Math.abs(f0) > 1e-12) {
            boolean inside = c.op.equals("<") ? f0 < 0 : c.op.equals("<=") ? f0 <= 0
                           : c.op.equals(">") ? f0 > 0 : f0 >= 0;
            lines.add(inside
                    ? (bn ? "ছায়া-অঞ্চলে মূলবিন্দু (0, 0) আছে" : "Shaded region contains the origin (0, 0)")
                    : (bn ? "ছায়া-অঞ্চলে মূলবিন্দু (0, 0) নেই" : "Shaded region does not contain the origin (0, 0)"));
        }
    }

    // ================= formatting =================

    static String fmt(double v) {
        if (Double.isNaN(v)) return "—";
        if (Math.abs(v) < 5e-13) return "0";
        double r = Math.rint(v);
        if (Math.abs(v - r) < 1e-9 && Math.abs(r) < 1e15)
            return String.valueOf((long) r).replace("-", "−");
        String s = String.format(Locale.US, "%.4g", v);
        if (s.contains(".")) s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s.replace("-", "−");
    }
    /** Format a multiple of pi nicely: 2π, π/2, −3π/2, else plain number. */
    static String fmtPi(double v) {
        double k = v / Math.PI;
        for (int d = 1; d <= 6; d++) {
            double n = k * d;
            if (Math.abs(n - Math.rint(n)) < 1e-9 && Math.rint(n) != 0) {
                long nn = (long) Math.rint(n);
                long g = gcd(Math.abs(nn), d);
                nn /= g; long dd = d / g;
                String num = (Math.abs(nn) == 1 ? "" : String.valueOf(Math.abs(nn))) + "π";
                String s = dd == 1 ? num : num + "/" + dd;
                return (nn < 0 ? "−" : "") + s;
            }
        }
        return fmt(v);
    }
    private static long gcd(long a, long b) { return b == 0 ? a : gcd(b, a % b); }
    private static String joinPts(List<Pt> pts, int cap) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < Math.min(pts.size(), cap); i++) {
            if (i > 0) s.append(", ");
            s.append(pts.get(i).toString());
        }
        if (pts.size() > cap) s.append(", …");
        return s.toString();
    }
}
