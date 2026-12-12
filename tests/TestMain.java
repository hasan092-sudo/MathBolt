import com.shahriar.mathbolt.*;
import java.util.*;

public class TestMain {
    static int pass = 0, fail = 0;
    static void check(String name, boolean cond, String detail) {
        if (cond) { pass++; System.out.println("PASS " + name); }
        else { fail++; System.out.println("FAIL " + name + " :: " + detail); }
    }
    static Solution solve(String s) { return Solver.solve(s, "auto"); }
    static boolean ansContains(Solution s, String sub) { return s.answer.contains(sub) || s.toText(true).contains(sub); }
    static boolean near(Solution s, double v, double tol) { return Math.abs(s.numericAnswer - v) < tol; }

    public static void main(String[] args) throws Exception {
        // --- calculator / evaluate ---
        check("eval arithmetic", near(solve("2+3*4"), 14, 1e-9), solve("2+3*4").answer);
        check("eval power assoc", near(solve("2^3^2"), 512, 1e-9), solve("2^3^2").answer);
        check("eval sqrt", near(solve("sqrt(144)"), 12, 1e-9), solve("sqrt(144)").answer);
        check("eval factorial", near(solve("5!"), 120, 1e-9), solve("5!").answer);
        check("eval nCr", near(solve("10C3"), 120, 1e-9), solve("10C3").answer);
        check("eval nPr", near(solve("10P3"), 720, 1e-9), solve("10P3").answer);
        check("eval complex", ansContains(solve("(2+3i)*(1-i)"), "5 + i"), solve("(2+3i)*(1-i)").answer);
        check("eval log", near(solve("log(1000)"), 3, 1e-9), solve("log(1000)").answer);
        check("eval implicit mul", near(solve("2pi"), 2 * Math.PI, 1e-9), solve("2pi").answer);
        check("verified status", solve("2+2").status == Solution.Status.VERIFIED, "" + solve("2+2").status);

        // --- equations ---
        Solution q = solve("solve x^2-5x+6=0");
        check("quadratic roots", ansContains(q, "3") && ansContains(q, "2") && q.status == Solution.Status.VERIFIED, q.answer);
        Solution q2 = solve("solve x^2+1=0");
        check("complex roots", ansContains(q2, "i"), q2.answer);
        Solution lin = solve("2x+3=7");
        check("linear", near(lin, 2, 1e-9), lin.answer);
        Solution cub = solve("solve x^3-6x^2+11x-6=0");
        check("cubic roots 1,2,3", ansContains(cub, "1") && ansContains(cub, "2") && ansContains(cub, "3")
            && cub.status == Solution.Status.VERIFIED, cub.answer + " " + cub.status);
        Solution sys = solve("x+y=5; x-y=1");
        check("system 2", ansContains(sys, "x = 3") && ansContains(sys, "y = 2"), sys.answer);
        Solution sys3 = solve("x+y+z=6; x-y=1; y+z=3");
        check("system 3", sys3.status == Solution.Status.VERIFIED, sys3.answer);
        Solution expEq = solve("solve e^x=5");
        check("exp equation numeric", expEq.numericAnswer > 1.6 && expEq.numericAnswer < 1.62, expEq.answer);

        // --- calculus ---
        Solution d1 = solve("differentiate x^3");
        check("diff power", ansContains(d1, "3x^2") && d1.status == Solution.Status.VERIFIED, d1.answer);
        Solution d2 = solve("differentiate sin(x)");
        check("diff sin", ansContains(d2, "cos"), d2.answer);
        Solution d3 = solve("differentiate x*e^x");
        check("diff product verified", d3.status == Solution.Status.VERIFIED, d3.answer);
        Solution d4 = solve("differentiate ln(x^2+1)");
        check("diff chain verified", d4.status == Solution.Status.VERIFIED, d4.answer);
        Solution i1 = solve("integrate x^2");
        check("int power", ansContains(i1, "x^3") && i1.status == Solution.Status.VERIFIED, i1.answer);
        Solution i2 = solve("integrate x*e^x");
        check("int by parts verified", i2.status == Solution.Status.VERIFIED, i2.answer);
        Solution i3 = solve("integrate sin(x) from 0 to pi");
        check("definite int =2", near(i3, 2, 1e-6), i3.answer);
        Solution i4 = solve("integrate 1/x");
        check("int 1/x ln", ansContains(i4, "ln"), i4.answer);
        Solution i5 = solve("integrate 1/(1+x^2)");
        check("int atan", ansContains(i5, "atan"), i5.answer);
        Solution i6 = solve("integrate e^x*sin(x)");
        check("int exp-trig verified", i6.status == Solution.Status.VERIFIED, i6.answer);
        Solution lim1 = solve("limit (sin x)/x as x->0");
        check("limit sinx/x=1", near(lim1, 1, 1e-6), lim1.answer);
        Solution lim2 = solve("limit (1+1/x)^x as x->infinity");
        check("limit e", Math.abs(lim2.numericAnswer - Math.E) < 1e-4, lim2.answer);

        // --- algebra ---
        Solution f1 = solve("factor x^2-9");
        check("factor diff squares", ansContains(f1, "x − 3") && ansContains(f1, "x + 3"), f1.answer);
        Solution ex1 = solve("expand (x+2)^2");
        check("expand square", ansContains(ex1, "x^2") && ansContains(ex1, "4x"), ex1.answer);
        Solution s1 = solve("sum AP a=2 d=3 n=10");
        check("AP sum", near(s1, 155, 1e-9), s1.answer);
        Solution s2 = solve("sum GP a=1 r=0.5");
        check("GP infinite", near(s2, 2, 1e-9), s2.answer);
        Solution s3 = solve("sum k=1 to 100 k");
        check("sum 1..100", near(s3, 5050, 1e-9), s3.answer);
        Solution det = solve("det [[2,3],[1,4]]");
        check("det 2x2", near(det, 5, 1e-9) && det.status == Solution.Status.VERIFIED, det.answer);
        Solution inv = solve("inverse [[2,0],[0,4]]");
        check("matrix inverse", ansContains(inv, "0.5") && inv.status == Solution.Status.VERIFIED, inv.answer);
        Solution dot = solve("dot <1,2,3> <4,5,6>");
        check("dot product", near(dot, 32, 1e-9), dot.answer);
        Solution cross = solve("cross <1,0,0> <0,1,0>");
        check("cross product", ansContains(cross, "<0, 0, 1>"), cross.answer);
        Solution prob = solve("probability n=10 p=0.5 k=5");
        check("binomial prob", Math.abs(prob.numericAnswer - 0.24609375) < 1e-9, prob.answer);
        Solution conic = solve("conic x^2+y^2-4x-6y+4=0");
        check("circle conic", ansContains(conic, "বৃত্ত") || ansContains(conic, "Circle"), conic.answer);

        // --- Bangla / mixed / Roman Bangla ---
        Solution bn1 = solve("সমাধান x^2-5x+6=0");
        check("bangla solve", bn1.status == Solution.Status.VERIFIED && bn1.toText(true).contains("মূল") || ansContains(bn1, "3"), bn1.answer);
        check("bangla detect", Solver.detectBangla("সমাধান করো"), "");
        check("english detect", !Solver.detectBangla("solve x+1=2"), "");
        check("roman bangla detect", Solver.detectBangla("somadhan x^2-9=0"), "");
        Solution rb = solve("somadhan x^2-9=0");
        check("roman bangla solve", ansContains(rb, "3"), rb.answer);
        Solution mixed = solve("x এর মান বের করো: 2x+4=10");
        check("mixed bangla-english", mixed != null, mixed == null ? "null" : mixed.answer);
        String spoken = Solver.cleanSpoken("x স্কয়ার বিয়োগ পাঁচ x যোগ ছয় সমান শূন্য");
        check("spoken bangla cleanup", spoken.contains("^2") && spoken.contains("="), spoken);
        String spokenEn = Solver.cleanSpoken("square root of sixteen plus two");
        check("spoken english cleanup", spokenEn.contains("sqrt") && spokenEn.contains("16"), spokenEn);

        // --- honesty ---
        Solution uns = solve("prove that sqrt(2) is irrational");
        check("proof not faked", uns.status == Solution.Status.UNSUPPORTED || uns.status == Solution.Status.UNCERTAIN,
            uns.status + " " + uns.answer);
        Solution uns2 = solve("integrate e^(x^2)");
        check("non-elementary integral honest", uns2.status == Solution.Status.UNSUPPORTED, uns2.status + " " + uns2.answer);

        // --- physics ---
        Solution ph1 = solve("u=10 m/s a=2 m/s^2 t=5 s v=?");
        check("physics kinematics v=20", ph1 != null && Math.abs(ph1.numericAnswer - 20) < 0.01, ph1 == null ? "null" : ph1.answer);
        Solution ph2 = solve("kinetic energy m=2 kg v=3 m/s");
        check("physics KE=9", ph2 != null && Math.abs(ph2.numericAnswer - 9) < 0.01, ph2 == null ? "null" : ph2.answer);
        Solution ph3 = solve("ohm V=12 R=4 I=?");
        check("physics ohm I=3", ph3 != null && Math.abs(ph3.numericAnswer - 3) < 0.01, ph3 == null ? "null" : ph3.answer);

        // --- chemistry ---
        Solution ch1 = solve("pH of 0.01 M HCl");
        check("chem pH=2", ch1 != null && Math.abs(ch1.numericAnswer - 2) < 0.01, ch1 == null ? "null" : ch1.answer);
        Solution ch2 = solve("moles mass=18 g water");
        check("chem moles water", ch2 != null && Math.abs(ch2.numericAnswer - 1) < 0.05, ch2 == null ? "null" : ch2.answer);

        // --- online cross-check gate ---
        Solution off = new Solution("math", "t"); off.status = Solution.Status.VERIFIED; off.numericAnswer = 42; off.answer = "42";
        Solution onBad = new Solution("math", "t"); onBad.numericAnswer = 43; onBad.answer = "43";
        Solution cc1 = Online.crossCheck(off, onBad, true);
        check("online disagree -> CONFLICT not verified", cc1.status == Solution.Status.CONFLICT, "" + cc1.status);
        Solution onGood = new Solution("math", "t"); onGood.numericAnswer = 42; onGood.answer = "42";
        check("online agree -> VERIFIED", Online.crossCheck(off, onGood, true).status == Solution.Status.VERIFIED, "");
        Solution onOnly = new Solution("math", "t"); onOnly.numericAnswer = 7; onOnly.answer = "7";
        check("online only -> UNVERIFIED", Online.crossCheck(null, onOnly, true).status == Solution.Status.UNVERIFIED, "");
        check("extract FINAL", Online.extractFinalNumber("steps...\nFINAL: 3.5") == 3.5, "");

        // --- formulas ---
        check("formulas count >300", Formulas.all(true).size() > 300, "" + Formulas.all(true).size());
        check("formulas english", Formulas.all(false).size() > 300, "");
        int solvable = 0, varsOk = 0; String firstBad = "";
        java.util.Set<String> titles = new java.util.HashSet<>();
        for (Formulas.Item it : Formulas.all(true)) {
            titles.add(it.title);
            if (it.vars != null && !it.vars.trim().isEmpty()) varsOk++;
            Solution fs = Solver.solve(it.insert, "auto");
            if (fs != null && fs.status != Solution.Status.UNSUPPORTED && !fs.answer.isEmpty()) solvable++;
            else if (firstBad.isEmpty()) firstBad = it.title + " :: " + it.insert + " :: " + (fs == null ? "null" : fs.status + " " + fs.answer);
        }
        check("all formula inserts solvable", solvable == Formulas.all(true).size(), solvable + "/" + Formulas.all(true).size() + " first bad: " + firstBad);
        check("all formulas have vars", varsOk == Formulas.all(true).size(), varsOk + "/" + Formulas.all(true).size());
        check("no duplicate formula titles", titles.size() == Formulas.all(true).size(), titles.size() + " unique");

        // --- unit conversion exactness ---
        check("units count >=120", Units.unitCount() >= 120, "" + Units.unitCount());
        check("1 lb = 0.45359237 kg exact",
            Math.abs(Units.convert(1, Units.byId("lb"), Units.byId("kg")) - 0.45359237) < 1e-12, "");
        check("1 inch = 2.54 cm exact",
            Math.abs(Units.convert(1, Units.byId("inch"), Units.byId("cm")) - 2.54) < 1e-12, "");
        check("1 mile = 1609.344 m",
            Math.abs(Units.convert(1, Units.byId("mile"), Units.byId("m")) - 1609.344) < 1e-9, "");
        check("100 C = 212 F", Math.abs(Units.convert(100, Units.byId("degc"), Units.byId("degf")) - 212) < 1e-9, "");
        check("-40 C = -40 F", Math.abs(Units.convert(-40, Units.byId("degc"), Units.byId("degf")) + 40) < 1e-9, "");
        check("0 K = -273.15 C", Math.abs(Units.convert(0, Units.byId("kelvin"), Units.byId("degc")) + 273.15) < 1e-9, "");
        check("36 km/h = 10 m/s",
            Math.abs(Units.convert(36, Units.byId("kmh"), Units.byId("mps")) - 10) < 1e-9, "");
        check("1 atm = 101325 Pa",
            Math.abs(Units.convert(1, Units.byId("atm"), Units.byId("pa")) - 101325) < 1e-6, "");
        check("1 cal = 4.184 J",
            Math.abs(Units.convert(1, Units.byId("cal"), Units.byId("joule")) - 4.184) < 1e-12, "");
        boolean mismatchThrows = false;
        try { Units.convert(1, Units.byId("kg"), Units.byId("m")); }
        catch (IllegalArgumentException e) { mismatchThrows = true; }
        check("category mismatch refused", mismatchThrows, "");
        // round-trips every unit pair in every category
        int rtBad = 0; String rtFirst = "";
        for (Units.Category cat : Units.categories()) {
            for (Units.Unit a : Units.unitsIn(cat.id)) {
                for (Units.Unit b : Units.unitsIn(cat.id)) {
                    double v = 3.7;
                    double back = Units.convert(Units.convert(v, a, b), b, a);
                    if (Math.abs(back - v) > 1e-6 * Math.max(1, Math.abs(v))) {
                        rtBad++; if (rtFirst.isEmpty()) rtFirst = cat.id + " " + a.id + "->" + b.id + " back=" + back;
                    }
                }
            }
        }
        check("all conversion round-trips", rtBad == 0, rtBad + " bad, first: " + rtFirst);

        // --- natural-language conversion ---
        Solution cv1 = solve("5 lb to kg");
        check("NL 5 lb to kg", Math.abs(cv1.numericAnswer - 5 * 0.45359237) < 1e-9
            && cv1.status == Solution.Status.VERIFIED, cv1.answer + " " + cv1.status);
        Solution cv2 = solve("৫ পাউন্ড কেজিতে");
        check("NL bangla pound to kg", Math.abs(cv2.numericAnswer - 5 * 0.45359237) < 1e-9, cv2.answer);
        Solution cv3 = solve("100 km/h to m/s");
        check("NL kmh to ms", Math.abs(cv3.numericAnswer - 100.0 / 3.6) < 1e-9, cv3.answer);
        Solution cv4 = solve("100 km/h m/s-e");
        check("NL roman bangla kmh", Math.abs(cv4.numericAnswer - 100.0 / 3.6) < 1e-9, cv4.answer);
        Solution cv5 = solve("36 degree celsius to fahrenheit");
        check("NL celsius to fahrenheit", Math.abs(cv5.numericAnswer - 96.8) < 1e-9, cv5.answer);
        Solution cv6 = solve("2.5 acre to hectare");
        check("NL acre to hectare", Math.abs(cv6.numericAnswer - 2.5 * 0.40468564224) < 1e-9, cv6.answer);
        Solution cv7 = solve("5 pound koto kg");
        check("NL roman koto", Math.abs(cv7.numericAnswer - 5 * 0.45359237) < 1e-9, cv7.answer);

        // --- constants ---
        check("constants count >=70", Constants.all().size() >= 70, "" + Constants.all().size());
        boolean cOk = false, hOk = false, naOk = false, piOk = false;
        for (Constants.Const c : Constants.all()) {
            if (c.symbol.equals("c") && c.value == 299792458.0) cOk = true;
            if (c.symbol.equals("h") && Math.abs(c.value - 6.62607015e-34) < 1e-42) hOk = true;
            if (c.value == 6.02214076e23) naOk = true;
            if (Math.abs(c.value - Math.PI) < 1e-15) piOk = true;
        }
        check("constant c exact", cOk, "");
        check("constant h exact", hOk, "");
        check("constant NA exact", naOk, "");
        check("constant pi present", piOk, "");
        check("constants search bangla", !Constants.search("প্লাংক").isEmpty(), "");
        check("constants search symbol", !Constants.search("Kw").isEmpty(), "");

        // --- notation-style input ---
        check("d/dx sinx = cos", ansContains(solve("d/dx sinx"), "cos"), solve("d/dx sinx").answer);
        check("d/dx(sinx)", ansContains(solve("d/dx(sinx)"), "cos"), solve("d/dx(sinx)").answer);
        check("d/dx x^3", ansContains(solve("d/dx x^3"), "3x^2"), solve("d/dx x^3").answer);
        check("integral notation", ansContains(solve("∫ sinx dx"), "cos"), solve("∫ sinx dx").answer);
        Solution dint = solve("∫_0^π sinx dx");
        check("definite integral notation =2", Math.abs(dint.numericAnswer - 2) < 1e-6, dint.answer);
        Solution limN = solve("lim x→0 sinx/x");
        check("lim notation sinx/x=1", Math.abs(limN.numericAnswer - 1) < 1e-6, limN.answer);
        Solution limE = solve("lim x→∞ (1+1/x)^x");
        check("lim notation e", Math.abs(limE.numericAnswer - Math.E) < 1e-4, limE.answer);
        Solution limStd = solve("limit (e^x-1)/x as x->0");
        check("limit (e^x-1)/x=1", Math.abs(limStd.numericAnswer - 1) < 1e-6, limStd.answer);
        check("sin^2x notation", Math.abs(solve("sin^2(30°)").numericAnswer - 0.25) < 1e-9, solve("sin^2(30°)").answer);
        check("sin^2 30 no paren", Math.abs(solve("sin^2 30°").numericAnswer - 0.25) < 1e-9, solve("sin^2 30°").answer);
        check("lnx notation", Math.abs(solve("ln e").numericAnswer - 1) < 1e-9, solve("ln e").answer);

        // --- graph engine ---
        java.util.List<GraphEngine.Curve> gc1 = GraphEngine.parseCommand("graph ako y=x^2-4x+3");
        check("graph roman command", gc1 != null && gc1.size() == 1, "" + gc1);
        java.util.List<GraphEngine.Curve> gc2 = GraphEngine.parseCommand("x^2+y^2=25 er graph");
        check("graph implicit circle parse", gc2 != null && gc2.size() == 1
            && gc2.get(0).kind == GraphEngine.Kind.IMPLICIT, "" + gc2);
        java.util.List<GraphEngine.Curve> gc3 = GraphEngine.parseCommand("লেখচিত্র আঁকো y=sin x");
        check("graph bangla command", gc3 != null && gc3.size() == 1, "" + gc3);
        if (gc2 != null && gc2.size() == 1) {
            java.util.List<GraphEngine.Pt> segs = GraphEngine.implicitSegments(gc2.get(0), -6, 6, -6, 6, 120, 120);
            double worst = 0;
            for (GraphEngine.Pt pt : segs) worst = Math.max(worst, Math.abs(pt.x*pt.x + pt.y*pt.y - 25));
            check("implicit circle points on curve", segs.size() > 40 && worst < 1.5, segs.size() + " pts worst=" + worst);
            double[] win = GraphEngine.autoWindow(gc2);
            check("auto window circle", win[0] <= -5 && win[1] >= 5 && win[2] <= -5 && win[3] >= 5,
                java.util.Arrays.toString(win));
        }
        java.util.List<GraphEngine.Curve> two = GraphEngine.parseGraphInput("y=x^2; y=x");
        check("two curves parse", two != null && two.size() == 2, "" + two);
        if (two != null && two.size() == 2) {
            java.util.List<GraphEngine.Pt> inter = GraphEngine.intersections(two.get(0), two.get(1));
            boolean has00 = false, has11 = false;
            for (GraphEngine.Pt pt : inter) {
                if (Math.abs(pt.x) < 1e-6 && Math.abs(pt.y) < 1e-6) has00 = true;
                if (Math.abs(pt.x - 1) < 1e-6 && Math.abs(pt.y - 1) < 1e-6) has11 = true;
            }
            check("intersections (0,0)(1,1)", has00 && has11, inter.size() + " pts");
        }
        java.util.List<GraphEngine.Curve> polar = GraphEngine.parseGraphInput("r=2cos(theta)");
        check("polar parse", polar != null && polar.size() == 1 && polar.get(0).kind == GraphEngine.Kind.POLAR, "" + polar);
        if (polar != null && polar.size() == 1) {
            double maxX = -1e9;
            for (GraphEngine.Pt pt : GraphEngine.samplePolar(polar.get(0), 360)) maxX = Math.max(maxX, pt.x);
            check("polar r=2cos max x=2", Math.abs(maxX - 2) < 0.05, "" + maxX);
        }
        java.util.List<GraphEngine.Curve> par = GraphEngine.parseGraphInput("x=cos t, y=sin t");
        check("parametric parse", par != null && par.size() == 1 && par.get(0).kind == GraphEngine.Kind.PARAMETRIC, "" + par);
        if (par != null && par.size() == 1) {
            double worst = 0;
            for (GraphEngine.Pt pt : GraphEngine.sampleParametric(par.get(0), 180))
                worst = Math.max(worst, Math.abs(pt.x*pt.x + pt.y*pt.y - 1));
            check("parametric unit circle", worst < 1e-9, "" + worst);
        }
        java.util.List<GraphEngine.Curve> ineq = GraphEngine.parseGraphInput("x^2+y^2<25");
        check("inequality parse", ineq != null && ineq.size() == 1 && ineq.get(0).kind == GraphEngine.Kind.INEQUALITY, "" + ineq);
        if (ineq != null && ineq.size() == 1) {
            boolean allIn = true;
            for (GraphEngine.Pt pt : GraphEngine.inequalityInside(ineq.get(0), -6, 6, -6, 6, 60, 60))
                if (pt.x*pt.x + pt.y*pt.y >= 25) allIn = false;
            check("inequality inside points", allIn, "");
        }
        if (gc1 != null && gc1.size() == 1) {
            java.util.List<GraphEngine.Pt> rts = GraphEngine.roots(gc1.get(0));
            check("graph roots 1,3", rts.size() == 2, rts.size() + "");
        }

        // --- premium engines (MathExtras) ---
        double[] pq = MathExtras.parseQuadratic("solve x^2-5x+6=0");
        check("parseQuadratic", pq != null && pq[0] == 1 && pq[1] == -5 && pq[2] == 6, java.util.Arrays.toString(pq));
        Solution qm = MathExtras.quadraticMethods(1, -5, 6, true);
        check("quadratic multiple methods", qm.status == Solution.Status.VERIFIED
            && qm.toText(true).contains("3") && qm.toText(true).contains("2"), qm.answer);
        java.util.List<String[]> prac = MathExtras.practice("solve x^2-5x+6=0", true);
        check("practice generated", prac.size() >= 3, prac.size() + "");
        boolean pracOk = true;
        for (String[] pr : prac) {
            Solution ps = Solver.solve(pr[0], "auto");
            if (ps == null || ps.status == Solution.Status.UNSUPPORTED || ps.answer.isEmpty()) pracOk = false;
        }
        check("practice answers verified by engine", pracOk, "");
        MathExtras.Stats st = MathExtras.stats(new double[]{2,4,4,4,5,5,7,9});
        check("stats mean/median/sd", Math.abs(st.mean - 5) < 1e-9 && Math.abs(st.median - 4.5) < 1e-9
            && Math.abs(st.sdPop - 2) < 1e-9, st.mean + " " + st.median + " " + st.sdPop);
        double[] reg = MathExtras.regression(new double[]{1,2,3}, new double[]{2,4,6});
        check("regression y=2x", Math.abs(reg[0] - 2) < 1e-9 && Math.abs(reg[1]) < 1e-9 && Math.abs(reg[2] - 1) < 1e-9,
            java.util.Arrays.toString(reg));
        check("normal cdf 0 = 0.5", Math.abs(MathExtras.normalCdf(0) - 0.5) < 1e-6, "" + MathExtras.normalCdf(0));
        Solution tri = MathExtras.triangleSSS(3, 4, 5, true);
        check("triangle 3-4-5", tri.toText(true).contains("90") && tri.status == Solution.Status.VERIFIED, tri.answer);
        Solution coord = MathExtras.coordinate("distance (1,2) (4,6)", true);
        check("coordinate distance 5", coord != null && Math.abs(coord.numericAnswer - 5) < 1e-9,
            coord == null ? "null" : coord.answer);
        check("prime 97", MathExtras.isPrime(97) && !MathExtras.isPrime(91), "");
        check("factorization 360", MathExtras.primeFactorization(360).contains("2^3"), MathExtras.primeFactorization(360));
        check("gcd/lcm", MathExtras.gcd(48, 36) == 12 && MathExtras.lcm(4, 6) == 12, "");
        check("modpow", MathExtras.modPow(2, 10, 1000) == 24, "");
        check("base convert", MathExtras.baseConvert("1010", 2, 10).equals("10")
            && MathExtras.baseConvert("255", 10, 16).equalsIgnoreCase("FF"), "");
        Solution nt = MathExtras.numberTheory("gcd 48 36", true);
        check("number theory NL", nt != null && Math.abs(nt.numericAnswer - 12) < 1e-9, nt == null ? "null" : nt.answer);
        check("big precision 1/3", MathExtras.evalBig("1/3", 30).startsWith("0.33333333333333333333"),
            MathExtras.evalBig("1/3", 30));
        check("exact fraction", MathExtras.exactFraction("1/3+1/6").equals("1/2"), MathExtras.exactFraction("1/3+1/6"));
        check("toFraction 0.75", MathExtras.toFraction(0.75).equals("3/4"), MathExtras.toFraction(0.75));
        MathExtras.Session sess = new MathExtras.Session();
        sess.handle("x=5"); sess.handle("f(x)=x^2+1");
        String sessOut = sess.handle("x*2+f(3)");
        check("session vars+functions", sessOut != null && sessOut.contains("20"), "" + sessOut);
        check("latex export", MathExtras.toLatex("x^2+1/2").contains("^"), MathExtras.toLatex("x^2+1/2"));

        // v1.1.2 garbage/OCR guards
        check("ocr clean drops noise", Solver.cleanOcrText("@@@\nx^2-5x+6=0\n|").contains("x^2-5x+6=0"),
            Solver.cleanOcrText("@@@\nx^2-5x+6=0\n|"));
        check("segments split problems", Solver.problemSegments("1. x+2=5\n2. pH of 0.01 M HCl\n3. 2x=8").size() >= 3,
            "" + Solver.problemSegments("1. x+2=5\n2. pH of 0.01 M HCl\n3. 2x=8"));
        check("garbage page refused", Solver.isGarbageInput(
            "chapter 5 page 120 exercise 1. x+2=5 2. y-3=7 3. pH of 0.1 M HCl 4. u=10 a=2 t=5 "
            + "5. integrate x dx 6. sin 30 degrees value find out and also explain everything in detail "
            + "with all the steps and the theory behind it and the history of the topic and more text here "
            + "to make this a whole photographed page instead of a single problem for the solver to answer"),
            "");
        check("normal problem not garbage", !Solver.isGarbageInput("solve x^2-5x+6=0"), "");
        check("single ocr problem one segment", Solver.problemSegments("pH of 0.01 M HCl").size() == 1, "");

        check("segments bangla letters", Solver.problemSegments(
            "ক) x+2=5\nখ) 2x=8\nগ) pH of 0.01 M HCl").size() == 3,
            "" + Solver.problemSegments("ক) x+2=5\nখ) 2x=8\nগ) pH of 0.01 M HCl"));
        check("segments a b c", Solver.problemSegments(
            "(a) solve x+1=3 (b) solve y-2=4 (c) 3z=9").size() == 3,
            "" + Solver.problemSegments("(a) solve x+1=3 (b) solve y-2=4 (c) 3z=9"));
        check("segments drop header keep order", Solver.problemSegments(
            "Chapter 5\n1. x+2=5\n2. 2x=8").toString().contains("x+2=5")
            && Solver.problemSegments("Chapter 5\n1. x+2=5\n2. 2x=8").size() == 2,
            "" + Solver.problemSegments("Chapter 5\n1. x+2=5\n2. 2x=8"));

        
        // --- v1.2.0 question cards: status/progress/segmentation order ---
        check("q status waiting", Solver.qStatusLabel(Solver.Q_WAITING).contains("\u0985\u09AA\u09C7\u0995\u09CD\u09B7\u09BE"), Solver.qStatusLabel(0));
        check("q status solving", Solver.qStatusLabel(Solver.Q_SOLVING).contains("\u09B9\u099A\u09CD\u099B\u09C7"), Solver.qStatusLabel(1));
        check("q status done", Solver.qStatusLabel(Solver.Q_DONE).startsWith("\u2713"), Solver.qStatusLabel(2));
        check("q status failed", Solver.qStatusLabel(Solver.Q_FAILED).contains("\u09B8\u09AE\u09B8\u09CD\u09AF\u09BE"), Solver.qStatusLabel(3));
        check("q progress bn", Solver.qProgressText(1, 3).equals("\u09E9\u099F\u09BF\u09B0 \u09AE\u09A7\u09CD\u09AF\u09C7 \u09E7\u099F\u09BF \u09B9\u09AF\u09BC\u09C7\u099B\u09C7"), Solver.qProgressText(1,3));
        check("q bnNum 12", Solver.bnNum(12).equals("\u09E7\u09E8"), Solver.bnNum(12));
        check("q statusFor verified", Solver.qStatusFor(solve("2+2")) == Solver.Q_DONE, "");
        java.util.List<String> segs120 = Solver.problemSegments("1. solve x^2-5x+6=0\n2. 2x+3=7\n3. pH of 0.01 M HCl");
        check("q segments 3 in order", segs120.size() == 3 && segs120.get(0).contains("x^2") && segs120.get(2).contains("pH"), segs120.toString());


        // --- v1.3.0 OCR quality: dense-page fragments must never card/solve ---
        String denseGarbage = "20 L\n4A A1iK* 9A\nQA (a1tf¢ 188.00 g/mol) 0.95\nY49+\n0.1\ntf QA zz";
        check("dense garbage no cards", OcrQuality.segmentText(denseGarbage).isEmpty(),
            OcrQuality.segmentText(denseGarbage).toString());
        check("fragment 20 L", OcrQuality.isFragment("20 L"), "");
        check("fragment Y49+", OcrQuality.isFragment("Y49+"), "");
        check("fragment gibberish", !OcrQuality.isSolvable("4A A1iK* 9A"), "");
        check("real question solvable", OcrQuality.isSolvable(
            "0.01 M HCl দ্রবণের pH কত?"), "" + OcrQuality.qualityScore("0.01 M HCl দ্রবণের pH কত?"));
        check("real english solvable", OcrQuality.isSolvable(
            "Calculate the pH of 0.01 M HCl solution"), "");
        check("short equation solvable", OcrQuality.isSolvable("2x+3=7"), "");
        // continuation lines merge into one real question, fragments dropped
        java.util.List<String> merged = OcrQuality.segmentText(
            "রসায়ন\n1. 0.1 M CH3COOH দ্রবণের\npH নির্ণয় করো। Ka = 1.8e-5\n2. 250 mL দ্রবণে 5 g NaOH\nদ্রবীভূত থাকলে মোলারিটি কত?\nY49+");
        check("merge continuation 2 questions", merged.size() == 2
            && merged.get(0).contains("Ka") && merged.get(1).contains("NaOH"), merged.toString());
        // unnumbered dense lines merge, not 30 fragment cards
        java.util.List<String> unnum = OcrQuality.segmentText(
            "একটি বস্তু 10 m/s বেগে চলছে\n5 সেকেন্ড পরে বেগ কত হবে\nত্বরণ 2 m/s^2");
        check("unnumbered merges to one", unnum.size() == 1, unnum.toString());
        check("quality good label", OcrQuality.qualityScore(
            "Calculate the pH of 0.01 M HCl solution at 25 degrees") >= 70, "");
        check("quality bad label", OcrQuality.qualityScore("QA a1tf 0.95 Y49") < 45, "");
        check("vision parse numbered", OcrQuality.parseVision(
            "1. x^2-5x+6=0 সমাধান করো\n2. 0.01 M HCl এর pH কত?").size() == 2, "");
        check("vision parse Q style", OcrQuality.parseVision(
            "Q1: solve 2x+3=7 for x\nQ2: find the value of sin 30 degrees").size() == 2, "");
        // 30-card layout data: segmentation caps and keeps order
        StringBuilder many = new StringBuilder();
        for (int i = 1; i <= 30; i++) many.append(i).append(". solve x+").append(i).append("=10 for x\n");
        java.util.List<String> thirty = OcrQuality.segmentText(many.toString());
        check("30 questions in order", thirty.size() == 30
            && thirty.get(0).contains("x+1") && thirty.get(29).contains("x+30"), "" + thirty.size());
        check("overall quality garbage low", OcrQuality.overallQuality(
            OcrQuality.segmentText(denseGarbage)) == 0, "");


        // --- mixed Bangla+English OCR output parsing ---
        java.util.List<String> mixedOcr = OcrQuality.segmentText(
            "1. 0.01 M HCl solution এর pH কত?\n2. একটি projectile এর initial velocity 20 m/s হলে\nmaximum height নির্ণয় করো। g = 9.8 m/s^2");
        check("mixed bn-en 2 questions", mixedOcr.size() == 2
            && mixedOcr.get(0).contains("HCl") && mixedOcr.get(1).contains("projectile"), mixedOcr.toString());
        check("mixed solvable quality", OcrQuality.isSolvable(mixedOcr.get(0))
            && OcrQuality.isSolvable(mixedOcr.get(1)), mixedOcr.toString());
        check("mixed solver pH", solve("0.01 M HCl solution এর pH কত?").status != Solution.Status.UNSUPPORTED,
            solve("0.01 M HCl solution এর pH কত?").answer);

        // --- own voice pipeline (v1.4.0) ---
        byte[] pcm = new byte[3200];
        for (int i = 0; i < 1600; i++) { int v = (int)(12000*Math.sin(i/8.0)); pcm[2*i]=(byte)v; pcm[2*i+1]=(byte)(v>>8); }
        byte[] wav = VoicePipeline.toWav(pcm, pcm.length, 16000);
        check("wav header RIFF/WAVE", wav.length == 44 + pcm.length
            && wav[0]=='R' && wav[8]=='W' && wav[36]=='d', "" + wav.length);
        check("wav sample rate 16000", (wav[24]&0xff) + ((wav[25]&0xff)<<8) == 16000, "");
        float[] fl = VoicePipeline.pcmToFloat(pcm, pcm.length);
        check("pcm to float range", fl.length == 1600 && Math.abs(fl[100]) <= 1f, "" + fl.length);
        check("rms loud > silent", VoicePipeline.rmsLevel(pcm, pcm.length) > 0.05
            && VoicePipeline.rmsLevel(new byte[3200], 3200) == 0, "");
        check("silent guard", VoicePipeline.silent(0.001) && !VoicePipeline.silent(0.2), "");
        check("too short guard", VoicePipeline.tooShort(100) && !VoicePipeline.tooShort(2000), "");
        check("transcript fence strip", VoicePipeline.cleanTranscript("```\nx^2-5x+6=0\n```").equals("x^2-5x+6=0"), "");
        check("transcript NO_SPEECH empty", VoicePipeline.cleanTranscript("NO_SPEECH").isEmpty(), "");
        check("transcript label strip", VoicePipeline.cleanTranscript("Transcript: দুই যোগ তিন").equals("দুই যোগ তিন"), "");
        check("garbage transcript refused", !VoicePipeline.looksLikeProblem("...?!")
            && VoicePipeline.looksLikeProblem("x স্কয়ার বিয়োগ পাঁচ x যোগ ছয় সমান শূন্য"), "");
        check("pack total ~94MB", VoicePipeline.packTotalBytes() > 90_000_000L
            && VoicePipeline.packTotalBytes() < 100_000_000L, "" + VoicePipeline.packTotalBytes());
        check("pack truncated rejected", !VoicePipeline.packFileOk(0, 1000000)
            && VoicePipeline.packFileOk(0, VoicePipeline.PACK_SIZES[0]), "");
        check("spoken mixed symbols", Solver.cleanSpoken("x স্কয়ার plus পাঁচ equals দশ").contains("^2"), Solver.cleanSpoken("x স্কয়ার plus পাঁচ equals দশ"));

        // --- spoken-math normalization (v1.4.1): ASR hears English math as
        // Bengali phonetics; Shahriar's exact phone transcript must recover ---
        String vid = "x কোস করার প্লাস্ট উইক্স প্লাস ওয়ান ইজিকোলেটো জিরো";
        check("video transcript normalizes", Solver.compactMath(Solver.cleanSpoken(vid)).equals("x^2+5x+1=0"),
            Solver.cleanSpoken(vid));
        Solution vidSol = solve(vid);
        check("video equation solves verified", vidSol.status == Solution.Status.VERIFIED
            && ansContains(vidSol, "0.2087"), vidSol.answer + " " + vidSol.status);
        String vid2 = "এক্সকোস করার প্লাস্ট উইক্স প্লাস ওয়ান ইজিকোলেটো জিরো";
        check("video toast variant normalizes", Solver.compactMath(Solver.cleanSpoken(vid2)).equals("x^2+5x+1=0"),
            Solver.cleanSpoken(vid2));
        check("bangla words equation", Solver.compactMath(Solver.cleanSpoken(
            "এক্স স্কয়ার মাইনাস ফাইভ এক্স প্লাস সিক্স সমান জিরো")).equals("x^2-5x+6=0"),
            Solver.cleanSpoken("এক্স স্কয়ার মাইনাস ফাইভ এক্স প্লাস সিক্স সমান জিরো"));
        Solution bw = solve("এক্স স্কয়ার মাইনাস ফাইভ এক্স প্লাস সিক্স সমান জিরো");
        check("bangla words roots 2,3", bw.status == Solution.Status.VERIFIED
            && ansContains(bw, "3") && ansContains(bw, "2"), bw.answer);
        check("english words equation", Solver.compactMath(Solver.cleanSpoken(
            "x square minus five x plus six equals zero")).equals("x^2-5x+6=0"),
            Solver.cleanSpoken("x square minus five x plus six equals zero"));
        check("roman bangla equation", Solver.compactMath(Solver.cleanSpoken(
            "x square minus pach x plus choy soman shunno")).equals("x^2-5x+6=0"),
            Solver.cleanSpoken("x square minus pach x plus choy soman shunno"));
        check("native bangla numbers", Solver.compactMath(Solver.cleanSpoken(
            "এক্স বর্গ বিয়োগ পাঁচ এক্স যোগ ছয় সমান শূন্য")).equals("x^2-5x+6=0"),
            Solver.cleanSpoken("এক্স বর্গ বিয়োগ পাঁচ এক্স যোগ ছয় সমান শূন্য"));
        check("misheard minus/equals", Solver.compactMath(Solver.cleanSpoken(
            "x স্কোয়ার মাইনাচ টু এক্স প্লাস ওয়ান ইকুয়ালটো জিরো")).equals("x^2-2x+1=0"),
            Solver.cleanSpoken("x স্কোয়ার মাইনাচ টু এক্স প্লাস ওয়ান ইকুয়ালটো জিরো"));
        check("spoken trig", Solver.cleanSpoken("সাইন থিটা প্লাস কস থিটা").contains("sin")
            && Solver.cleanSpoken("সাইন থিটা প্লাস কস থিটা").contains("cos")
            && Solver.cleanSpoken("সাইন থিটা").contains("theta"), Solver.cleanSpoken("সাইন থিটা প্লাস কস থিটা"));
        check("spoken root/log/pi", Solver.cleanSpoken("রুট টু প্লাস লগ হান্ড্রেড প্লাস পাই").contains("sqrt")
            && Solver.cleanSpoken("লগ হান্ড্রেড").contains("100")
            && Solver.cleanSpoken("পাই").contains("pi"), Solver.cleanSpoken("রুট টু প্লাস লগ হান্ড্রেড প্লাস পাই"));
        check("spoken twenty five", Solver.cleanSpoken("টুয়েন্টি ফাইভ প্লাস ফাইভ").contains("25"),
            Solver.cleanSpoken("টুয়েন্টি ফাইভ প্লাস ফাইভ"));
        check("spoken into/by/power", Solver.cleanSpoken("টু ইনটু থ্রি").contains("*")
            && Solver.cleanSpoken("টেন বাই টু").contains("/")
            && Solver.cleanSpoken("x পাওয়ার ফোর").contains("^"), Solver.cleanSpoken("টু ইনটু থ্রি"));
        Solution garb = solve("কোস করার প্লাস্ট উইক্স ব্লাব্লা");
        check("garbage honest no jargon", garb.status == Solution.Status.UNSUPPORTED
            && !garb.toText(true).contains("bad character"), garb.toText(true));

        // --- v1.5.0: rotated dense page garbage must never be "good" ---
        String vidGarbage = "সস ey gas10181Ti1eo} HI tain28112 ই ই 111af tee ই a4 টি ay ই EERE ও 22ASS9oy a4 48 28; ই; বি a24age1qf Here ইক সত=ঃ Ss পু। টি B25E288 4 3";
        check("video garbage quality low", OcrQuality.qualityScore(vidGarbage) < 45,
            "" + OcrQuality.qualityScore(vidGarbage));
        check("video garbage not solvable", !OcrQuality.isSolvable(vidGarbage), "");
        check("video garbage no cards", OcrQuality.segmentText(vidGarbage).isEmpty(),
            OcrQuality.segmentText(vidGarbage).toString());
        check("good bangla math quality", OcrQuality.qualityScore(
            "একটি বস্তুর ভর 5 kg এবং বেগ 10 m/s হলে গতিশক্তি নির্ণয় করো।") >= 70,
            "" + OcrQuality.qualityScore("একটি বস্তুর ভর 5 kg এবং বেগ 10 m/s হলে গতিশক্তি নির্ণয় করো।"));
        check("good english math quality", OcrQuality.qualityScore(
            "Find the value of x if x squared minus five x plus six equals zero.") >= 70,
            "" + OcrQuality.qualityScore("Find the value of x if x squared minus five x plus six equals zero."));
        check("rotation pick upright", OcrQuality.bestRotationIndex(new String[]{
            vidGarbage, "1. একটি বস্তুর ভর 5 kg হলে ওজন কত? g = 9.8 m/s^2",
            "x9q zzz 111af", "EERE 22ASS9oy"}) == 1, "");
        check("dense numbered segmentation", OcrQuality.segmentText(
            "1. 0.01 M HCl দ্রবণের pH কত?\n2. x^2-5x+6=0 সমীকরণের সমাধান নির্ণয় করো।\n3. একটি গাড়ি 20 m/s বেগে চললে 5 সেকেন্ডে কত দূর যাবে?").size() == 3, "");
        // --- v1.5.0: English ASR pack + transcript selection ---
        check("en pack total ~73MB", VoicePipeline.enPackTotalBytes() > 70_000_000L
            && VoicePipeline.enPackTotalBytes() < 76_000_000L, "" + VoicePipeline.enPackTotalBytes());
        check("en pack truncated rejected", !VoicePipeline.enPackFileOk(0, 1000000)
            && VoicePipeline.enPackFileOk(0, VoicePipeline.EN_PACK_SIZES[0]), "");
        check("english transcript wins", VoicePipeline.pickBestTranscript(
            "এক্স কোস করার প্লাস্ট ব্লাব্লা জিরো",
            "x square minus five x plus six equals zero") == 1, "");
        check("bangla transcript wins", VoicePipeline.pickBestTranscript(
            "এক্স স্কয়ার মাইনাস ফাইভ এক্স প্লাস সিক্স সমান জিরো",
            "ex square minus blabla equals") == 0, "");
        check("transcript score equation high", VoicePipeline.transcriptScore(
            "x square minus five x plus six equals zero") > VoicePipeline.transcriptScore("blabla zzz qqq"), "");
        System.out.println("\n==== " + pass + " passed, " + fail + " failed ====");
        if (fail > 0) System.exit(1);
    }
}
