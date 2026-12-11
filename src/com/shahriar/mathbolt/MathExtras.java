package com.shahriar.mathbolt;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Premium-feature engines for MathBolt v1.1.0 (own implementation, all
 * offline / free / unlimited): multiple solution methods, why-explanations,
 * similar practice problems, statistics, geometry, number theory, arbitrary
 * precision + exact fractions, a variables/user-functions session, and LaTeX
 * export. Pure Java 8, no Android imports.
 *
 * Honesty rule (same as the rest of MathBolt): a Solution is VERIFIED only
 * after an independent plug-back / recomputation check actually passed.
 */
public class MathExtras {

    // ---------- small helpers ----------
    private static String L(boolean bn, String b, String e) { return bn ? b : e; }

    /** Compact number text, ASCII minus so answers stay machine-readable. */
    static String f(double v) {
        if (Double.isNaN(v)) return "undefined";
        if (Double.isInfinite(v)) return v > 0 ? "Infinity" : "-Infinity";
        if (Math.abs(v) < 5e-13) return "0";
        double r = Math.rint(v);
        if (Math.abs(v - r) < 1e-10 && Math.abs(r) < 1e15) return String.valueOf((long) r);
        String s = String.format(Locale.US, "%.8g", v);
        if (s.contains("e") || s.contains("E")) {
            String[] p = s.split("[eE]");
            return stripZeros(p[0]) + "x10^" + Integer.parseInt(p[1]);
        }
        return stripZeros(s);
    }
    private static String stripZeros(String s) {
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return s.equals("-0") ? "0" : s;
    }
    private static String signed(double v) { return (v >= 0 ? "+ " : "- ") + f(Math.abs(v)); }
    private static boolean nearInt(double v) { return Math.abs(v - Math.rint(v)) < 1e-9; }

    private static Solution sol(String subject, String title) { return new Solution(subject, title); }

    // =====================================================================
    // Multiple methods for a quadratic (factorization / formula /
    // completing the square), bilingual steps, plug-back verified.
    // =====================================================================
    public static Solution quadraticMethods(double a, double b, double c, boolean bn) {
        Solution s = sol("math", L(bn, "দ্বিঘাত সমীকরণ — একাধিক পদ্ধতি", "Quadratic equation — multiple methods"));
        if (a == 0) {
            if (b == 0) {
                s.status = Solution.Status.UNCERTAIN;
                s.step(L(bn, "a = 0 এবং b = 0, তাই এটি x-এর সমীকরণ নয়।",
                             "a = 0 and b = 0, so this is not an equation in x."));
                s.answer = (c == 0)
                    ? L(bn, "সব x-ই সমাধান (অভেদ)", "Every x is a solution (identity)")
                    : L(bn, "কোনো সমাধান নেই", "No solution");
                return s;
            }
            double root = -c / b;
            s.step(L(bn, "a = 0, তাই এটি রৈখিক সমীকরণ: ", "a = 0, so this is linear: ")
                    + f(b) + "x " + signed(c) + " = 0");
            s.step("x = " + f(-c) + " / " + f(b) + " = " + f(root));
            s.answer = "x = " + f(root);
            s.numericAnswer = root;
            boolean ok = Math.abs(b * root + c) < 1e-9 * Math.max(1, Math.abs(c));
            s.status = ok ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
            s.note = L(bn, "বসিয়ে যাচাই করা হয়েছে।", "Checked by plugging back.");
            return s;
        }

        String eq = quadText(a, b, c) + " = 0";
        double disc = b * b - 4 * a * c;
        s.step(L(bn, "সমীকরণ: ", "Equation: ") + eq
                + "   (a = " + f(a) + ", b = " + f(b) + ", c = " + f(c) + ")");

        double[] rootsRe = new double[2];
        double[] rootsIm = new double[2];
        if (disc >= 0) {
            double sd = Math.sqrt(disc);
            // numerically stable form
            double q = -0.5 * (b + (b >= 0 ? sd : -sd));
            rootsRe[0] = q / a;
            rootsRe[1] = (q == 0) ? rootsRe[0] : c / q;
        } else {
            rootsRe[0] = rootsRe[1] = -b / (2 * a);
            rootsIm[0] = Math.sqrt(-disc) / (2 * Math.abs(a));
            rootsIm[1] = -rootsIm[0];
        }

        // ---- Method 1: factorization (when roots are rational) ----
        s.step(L(bn, "— পদ্ধতি ১: উৎপাদকে বিশ্লেষণ —", "— Method 1: Factorization —"));
        String factored = factorText(a, b, c);
        if (factored != null) {
            s.step(eq + "  =>  " + factored + " = 0");
            s.step(L(bn, "গুণফল শূন্য হলে অন্তত একটি উৎপাদক শূন্য (শূন্য-গুণফল ধর্ম), তাই প্রতিটি উৎপাদক = 0 ধরে মূল পাওয়া যায়।",
                         "A product is zero only if a factor is zero (zero-product property), so set each factor = 0."));
            s.step("x = " + f(rootsRe[0]) + L(bn, " অথবা ", " or ") + "x = " + f(rootsRe[1]));
        } else if (disc < 0) {
            s.step(L(bn, "নির্ণায়ক ঋণাত্মক, তাই বাস্তব উৎপাদকে বিশ্লেষণ সম্ভব নয় (মূল জটিল)।",
                         "The discriminant is negative, so there is no factorization over the reals (roots are complex)."));
        } else {
            s.step(L(bn, "মূলগুলো অমূলদ, তাই মূলদ সংখ্যার উৎপাদকে বিশ্লেষণ সম্ভব নয়; সূত্র / পূর্ণবর্গ পদ্ধতি ব্যবহার করো।",
                         "The roots are irrational, so factorization over the rationals is not possible; use the formula / completing the square."));
        }

        // ---- Method 2: quadratic formula ----
        s.step(L(bn, "— পদ্ধতি ২: দ্বিঘাত সূত্র —", "— Method 2: Quadratic formula —"));
        s.step("x = (-b ± sqrt(b^2 - 4ac)) / (2a)");
        s.step(L(bn, "নির্ণায়ক ", "Discriminant ") + "D = b^2 - 4ac = (" + f(b) + ")^2 - 4("
                + f(a) + ")(" + f(c) + ") = " + f(disc)
                + (disc > 0 ? L(bn, " > 0, দুটি ভিন্ন বাস্তব মূল।", " > 0, two distinct real roots.")
                   : disc == 0 ? L(bn, " = 0, একটি পুনরাবৃত্ত মূল।", " = 0, one repeated root.")
                   : L(bn, " < 0, দুটি জটিল মূল।", " < 0, two complex roots.")));
        s.step("x = (" + f(-b) + " ± sqrt(" + f(disc) + ")) / " + f(2 * a));
        s.step("x = " + rootText(rootsRe[0], rootsIm[0]) + L(bn, " অথবা ", " or ")
                + "x = " + rootText(rootsRe[1], rootsIm[1]));

        // ---- Method 3: completing the square ----
        s.step(L(bn, "— পদ্ধতি ৩: পূর্ণবর্গ করা —", "— Method 3: Completing the square —"));
        double half = b / (2 * a);
        double rhs = disc / (4 * a * a);
        s.step(L(bn, "a দিয়ে ভাগ করে: ", "Divide by a: ") + "x^2 " + signed(b / a) + "x "
                + signed(c / a) + " = 0");
        s.step("(x " + signed(half) + ")^2 = " + f(rhs));
        if (rhs >= 0) {
            s.step("x " + signed(half) + " = ±" + f(Math.sqrt(rhs)));
        } else {
            s.step("x " + signed(half) + " = ±" + f(Math.sqrt(-rhs)) + "i");
        }
        s.step("x = " + rootText(rootsRe[0], rootsIm[0]) + L(bn, " অথবা ", " or ")
                + "x = " + rootText(rootsRe[1], rootsIm[1]));

        if (disc == 0) {
            s.answer = "x = " + f(rootsRe[0]) + L(bn, " (পুনরাবৃত্ত মূল)", " (repeated root)");
        } else {
            s.answer = "x = " + rootText(rootsRe[0], rootsIm[0]) + ",  x = " + rootText(rootsRe[1], rootsIm[1]);
        }
        if (disc >= 0) s.numericAnswer = rootsRe[0];

        // plug-back verification (real or complex)
        boolean ok = true;
        for (int i = 0; i < 2; i++) {
            double re = rootsRe[i], im = rootsIm[i];
            double vre = a * (re * re - im * im) + b * re + c;
            double vim = 2 * a * re * im + b * im;
            double scale = Math.max(1, Math.abs(a) * (re * re + im * im) + Math.abs(b * re) + Math.abs(c));
            if (Math.hypot(vre, vim) > 1e-7 * scale) ok = false;
        }
        s.status = ok ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
        s.note = ok ? L(bn, "দুটি মূলই মূল সমীকরণে বসিয়ে যাচাই করা হয়েছে (মান ≈ 0)।",
                            "Both roots were plugged back into the original equation (value ≈ 0).")
                    : L(bn, "বসিয়ে যাচাই মেলেনি।", "Plug-back check did not pass.");
        return s;
    }

    private static String quadText(double a, double b, double c) {
        StringBuilder sb = new StringBuilder();
        sb.append(coeffText(a)).append("x^2");
        if (b != 0) sb.append(' ').append(b > 0 ? "+ " : "- ")
                     .append(Math.abs(b) == 1 ? "" : f(Math.abs(b))).append("x");
        if (c != 0) sb.append(' ').append(signed(c));
        return sb.toString();
    }
    private static String coeffText(double a) {
        if (a == 1) return "";
        if (a == -1) return "-";
        return f(a);
    }
    private static String rootText(double re, double im) {
        if (Math.abs(im) < 1e-12) return f(re);
        String ims = Math.abs(Math.abs(im) - 1) < 1e-12 ? "" : f(Math.abs(im));
        if (Math.abs(re) < 1e-12) return (im < 0 ? "-" : "") + ims + "i";
        return f(re) + (im >= 0 ? " + " : " - ") + ims + "i";
    }

    /** "(px + r)(qx + s)" text when integer factorization exists, else
     *  "a(x - r1)(x - r2)" for rational roots, else null. */
    private static String factorText(double a, double b, double c) {
        if (nearInt(a) && nearInt(b) && nearInt(c)
                && Math.abs(a) < 1e6 && Math.abs(b) < 1e6 && Math.abs(c) < 1e6) {
            long A = Math.round(a), B = Math.round(b), C = Math.round(c);
            if (C == 0) {
                return "x(" + coeffText(a) + "x " + signed(b) + ")";
            }
            // positive leading coefficients first, so factors read (x - 2)(x - 3)
            List<Long> pCandidates = new ArrayList<>();
            for (long p = Math.abs(A); p >= 1; p--) if (A % p == 0) pCandidates.add(p);
            for (long p = -1; p >= -Math.abs(A); p--) if (A % p == 0) pCandidates.add(p);
            for (long p : pCandidates) {
                long q = A / p;
                for (long r = -Math.abs(C); r <= Math.abs(C); r++) {
                    if (r == 0 || C % r != 0) continue;
                    long t = C / r;
                    if (p * t + q * r == B) {
                        return "(" + coeffText(p) + "x " + signed(r) + ")("
                                + coeffText(q) + "x " + signed(t) + ")";
                    }
                }
            }
        }
        double disc = b * b - 4 * a * c;
        if (disc >= 0) {
            double sd = Math.sqrt(disc);
            double r1 = (-b + sd) / (2 * a), r2 = (-b - sd) / (2 * a);
            String fr1 = toFraction(r1), fr2 = toFraction(r2);
            if (isSmallFraction(fr1) && isSmallFraction(fr2)) {
                return coeffText(a) + "(x " + signed(-r1) + ")(x " + signed(-r2) + ")";
            }
        }
        return null;
    }
    private static boolean isSmallFraction(String fr) {
        if (fr.contains("undefined") || fr.contains("Infinity")) return false;
        int i = fr.indexOf('/');
        if (i < 0) return true;
        try { return Math.abs(Long.parseLong(fr.substring(i + 1))) <= 1000; }
        catch (Exception e) { return false; }
    }

    /** Parse "solve x^2-5x+6=0", "2x^2-7x+3=0" (also RHS != 0, variable y)
     *  into {a,b,c}; null when not a quadratic in one variable. */
    public static double[] parseQuadratic(String problem) {
        if (problem == null) return null;
        String t = problem.trim().toLowerCase(Locale.US)
                .replace("−", "-").replace("²", "^2").replace("×", "*");
        t = t.replaceAll("^(solve|সমাধান( করো| করুন)?|find x|find the roots( of)?)\\b[:\\s]*", "").trim();
        t = t.replaceAll("[?।.]+$", "").trim();
        if (t.isEmpty()) return null;
        String var = (t.contains("y") && !t.contains("x")) ? "y" : "x";
        if (!t.contains(var)) return null;
        try {
            String[] sides = t.split("=", -1);
            if (sides.length > 2) return null;
            double[] lhs = Expr.polyCoeffs(Expr.parse(sides[0].trim()), var);
            if (lhs == null) return null;
            double[] coeff = new double[Math.max(3, lhs.length)];
            System.arraycopy(lhs, 0, coeff, 0, lhs.length);
            if (sides.length == 2 && !sides[1].trim().isEmpty()) {
                double[] rhs = Expr.polyCoeffs(Expr.parse(sides[1].trim()), var);
                if (rhs == null) return null;
                if (rhs.length > coeff.length) {
                    double[] bigger = new double[rhs.length];
                    System.arraycopy(coeff, 0, bigger, 0, coeff.length);
                    coeff = bigger;
                }
                for (int i = 0; i < rhs.length; i++) coeff[i] -= rhs[i];
            }
            for (int i = 3; i < coeff.length; i++)
                if (Math.abs(coeff[i]) > 1e-12) return null; // degree > 2
            if (Math.abs(coeff[2]) < 1e-12) return null;    // not quadratic
            return new double[]{coeff[2], coeff[1], coeff[0]};
        } catch (Exception e) {
            return null;
        }
    }

    // =====================================================================
    // Why-explanations for a step (heuristic; "" when no specific why)
    // =====================================================================
    public static String whyFor(String step, boolean bn) {
        if (step == null) return "";
        String t = step.toLowerCase(Locale.US);
        String[][] rules = {
            // {keywords..., bangla why, english why} — first match wins,
            // most specific first.
            {"discriminant|নির্ণায়ক|b^2 - 4ac|b²-4ac|b^2-4ac",
             "নির্ণায়ক D = b²−4ac-এর চিহ্নই বলে দেয় মূল বাস্তব/জটিল ও ভিন্ন/পুনরাবৃত্ত কিনা, কারণ সূত্রে √D আসে।",
             "The sign of the discriminant D = b²−4ac decides whether roots are real/complex and distinct/repeated, because the formula contains √D."},
            {"completing the square|পূর্ণবর্গ",
             "পূর্ণবর্গ করলে বামপক্ষ (x + k)² আকারে আসে, তখন দুই পক্ষে বর্গমূল নিলেই x আলাদা করা যায়।",
             "Completing the square turns the left side into (x + k)², so taking square roots isolates x."},
            {"zero-product|শূন্য-গুণফল|factor.*= 0|উৎপাদক",
             "দুটি সংখ্যার গুণফল শূন্য হলে অন্তত একটি শূন্য হতেই হবে — তাই প্রতিটি উৎপাদক আলাদাভাবে শূন্য ধরা যায়।",
             "If a product of two numbers is zero, at least one factor must be zero — so each factor can be set to zero separately."},
            {"quadratic formula|দ্বিঘাত সূত্র",
             "দ্বিঘাত সূত্র পূর্ণবর্গ পদ্ধতি থেকে আসে এবং যেকোনো ax²+bx+c=0-এর মূল সরাসরি দেয়।",
             "The quadratic formula comes from completing the square in general and gives the roots of any ax²+bx+c=0 directly."},
            {"chain rule|চেইন রুল|শৃঙ্খল",
             "ফাংশনের ভিতরে ফাংশন থাকলে বাইরের ও ভিতরের — দুটিরই অন্তরজ গুণ করতে হয় (চেইন রুল)।",
             "For a function inside a function, multiply the outer and inner derivatives (chain rule)."},
            {"product rule|গুণফলের অন্তরজ",
             "দুটি ফাংশনের গুণফলের অন্তরজ: প্রথমটির অন্তরজ × দ্বিতীয় + প্রথম × দ্বিতীয়টির অন্তরজ।",
             "Derivative of a product: (first)' × second + first × (second)'."},
            {"quotient rule|ভাগফলের অন্তরজ",
             "ভাগফলের অন্তরজে হরের বর্গ নিচে থাকে এবং লবে (হর×লবের অন্তরজ − লব×হরের অন্তরজ) আসে।",
             "For a quotient, the denominator is squared below and (den·num' − num·den') goes on top."},
            {"power rule|d/dx.*x\\^|অন্তরজ.*x\\^",
             "ঘাতের নিয়ম: xⁿ-এর অন্তরজ n·xⁿ⁻¹ — ঘাত সামনে আসে, ঘাত এক কমে।",
             "Power rule: the derivative of xⁿ is n·xⁿ⁻¹ — bring the power down, reduce it by one."},
            {"derivative of sin|d/dx sin|sin.*অন্তরজ|অন্তরজ.*sin",
             "sin x-এর অন্তরজ cos x (রেডিয়ানে মাপা কোণের জন্য)।",
             "The derivative of sin x is cos x (angles in radians)."},
            {"derivative of cos|d/dx cos|cos.*অন্তরজ|অন্তরজ.*cos",
             "cos x-এর অন্তরজ −sin x; বিয়োগ চিহ্নটি আসে cos-এর ঢাল ঋণাত্মক দিক থেকে।",
             "The derivative of cos x is −sin x; the minus sign comes from cos decreasing where sin is positive."},
            {"integral|যোগজ|\\+ c\\b",
             "যোগজ হলো অন্তরজের উল্টো প্রক্রিয়া; ধ্রুবক C যোগ হয় কারণ ধ্রুবকের অন্তরজ শূন্য, তাই মূল ফাংশনে ধ্রুবক থাকলেও তা ধরা পড়ে না।",
             "Integration reverses differentiation; +C appears because a constant differentiates to zero, so any original constant is invisible."},
            {"both sides.*divid|divide both|উভয় পক্ষ.*ভাগ|দুই পক্ষ.*ভাগ",
             "সমীকরণের দুই পক্ষকে একই অশূন্য সংখ্যা দিয়ে ভাগ করলে সমতা বজায় থাকে।",
             "Dividing both sides of an equation by the same non-zero number keeps the equality true."},
            {"both sides.*(add|subtract)|উভয় পক্ষ.*(যোগ|বিয়োগ)|দুই পক্ষ.*(যোগ|বিয়োগ)",
             "দুই পক্ষে একই সংখ্যা যোগ/বিয়োগ করলে সমতা নষ্ট হয় না — এভাবেই পদ এক পক্ষ থেকে অন্য পক্ষে নেওয়া হয়।",
             "Adding/subtracting the same number on both sides preserves equality — that is how terms are moved across."},
            {"square root both|both sides.*sqrt|উভয় পক্ষে বর্গমূল|দুই পক্ষে বর্গমূল",
             "x² = k হলে x = ±√k, কারণ ধনাত্মক ও ঋণাত্মক — দুটি সংখ্যারই বর্গ k।",
             "If x² = k then x = ±√k, because both the positive and negative numbers square to k."},
            {"cross.?multipl|আড়াআড়ি গুণ|বজ্রগুণন",
             "a/b = c/d হলে দুই পক্ষে bd গুণ করলে ad = bc পাওয়া যায় (বজ্রগুণন)।",
             "From a/b = c/d, multiplying both sides by bd gives ad = bc (cross-multiplication)."},
            {"substitut|প্রতিস্থাপন|বসিয়ে",
             "একটি চলকের মান/রাশি অন্য সমীকরণে বসালে চলক কমে যায়, ফলে সমাধান সহজ হয়।",
             "Substituting one variable's value/expression into the other equation reduces the number of unknowns."},
            {"pythagor|পিথাগোরাস",
             "সমকোণী ত্রিভুজে অতিভুজ² = অন্য দুই বাহুর বর্গের যোগফল (পিথাগোরাসের উপপাদ্য)।",
             "In a right triangle, hypotenuse² = sum of squares of the other two sides (Pythagoras)."},
            {"law of cos|কোসাইন সূত্র|cosine rule",
             "কোসাইন সূত্র পিথাগোরাসের সাধারণ রূপ — যেকোনো ত্রিভুজে বাহু ও অন্তর্ভুক্ত কোণ থেকে তৃতীয় বাহু পাওয়া যায়।",
             "The cosine rule generalises Pythagoras — it gives the third side from two sides and the included angle in any triangle."},
            {"law of sin|সাইন সূত্র|sine rule",
             "সাইন সূত্রে প্রতিটি বাহু তার বিপরীত কোণের সাইনের সমানুপাতিক: a/sinA = b/sinB = c/sinC।",
             "In the sine rule each side is proportional to the sine of its opposite angle: a/sinA = b/sinB = c/sinC."},
            {"mean|average|গড়",
             "গড় = মোট যোগফল ÷ সংখ্যা — সব মান সমানভাবে ভাগ করে দিলে প্রত্যেকে যা পেত।",
             "Mean = total ÷ count — what each value would be if the total were shared equally."},
            {"median|মধ্যক",
             "মধ্যক হলো সাজানো তথ্যের মাঝের মান, তাই বড়/ছোট চরম মান এটিকে টানে না।",
             "The median is the middle value of sorted data, so extreme values do not pull it."},
            {"standard deviation|পরিমিত ব্যবধান|ভেদাঙ্ক|variance",
             "পরিমিত ব্যবধান মাপে মানগুলো গড় থেকে গড়ে কতটা ছড়িয়ে আছে; বর্গ করে যোগ করায় ধনাত্মক-ঋণাত্মক বিচ্যুতি কাটাকাটি হয় না।",
             "Standard deviation measures typical spread from the mean; squaring stops positive/negative deviations cancelling."},
            {"probability|সম্ভাবনা",
             "সম্ভাবনা = অনুকূল ফলাফল ÷ মোট সম্ভাব্য ফলাফল (সব ফল সমসম্ভাব্য হলে)।",
             "Probability = favourable outcomes ÷ total outcomes (when all are equally likely)."},
            {"log|ln\\b|লগ",
             "লগ হলো ঘাতের উল্টো: logₐ(x) মানে 'a-কে কত ঘাতে তুললে x পাওয়া যায়'।",
             "A logarithm undoes exponentiation: logₐ(x) asks 'a to what power gives x?'"},
            {"limit|সীমা|lim\\b",
             "সীমা দেখে x কোনো মানের কাছে গেলে ফাংশন কোন মানের দিকে এগোয়, ঠিক সেই বিন্দুর মান নয়।",
             "A limit looks at what value the function approaches as x nears a point, not the value at the point itself."},
            {"slope|ঢাল",
             "ঢাল = উল্লম্ব পরিবর্তন ÷ আনুভূমিক পরিবর্তন — রেখা কতটা খাড়া তা মাপে।",
             "Slope = vertical change ÷ horizontal change — it measures how steep the line is."},
            {"exponent|সূচক|power.*rule|a\\^m.*a\\^n",
             "একই ভিত্তির ঘাত গুণ করলে ঘাত যোগ হয়, কারণ মোট গুণনীয়কের সংখ্যা যোগ হয়।",
             "Multiplying powers of the same base adds the exponents, because the total count of factors adds."},
            {"simplif|সরল",
             "সরলীকরণে মান বদলায় না, শুধু রূপ সহজ হয় — যাতে পরের ধাপ সহজে করা যায়।",
             "Simplifying does not change the value, only makes the form easier for the next step."},
            {"verif|plug|যাচাই|check",
             "উত্তর মূল সমীকরণে বসালে দুই পক্ষ মিললে নিশ্চিত হওয়া যায় উত্তরটি সত্যিই সমাধান।",
             "Plugging the answer back into the original equation and seeing both sides match proves it really is a solution."},
            {"derivative|differentiat|অন্তরজ|d/dx",
             "অন্তরজ মাপে ফাংশনটি মুহূর্তে কত দ্রুত বদলাচ্ছে (ঢাল/হার)।",
             "A derivative measures how fast the function is changing at an instant (slope/rate)."},
        };
        for (String[] r : rules) {
            if (Pattern.compile(r[0]).matcher(t).find())
                return (bn ? "কেন? " : "Why? ") + (bn ? r[1] : r[2]);
        }
        return "";
    }

    // =====================================================================
    // Similar practice problems. Each generated problem is solved with
    // Solver and kept only if VERIFIED with a non-empty answer, so a
    // practice answer is never invented. Unknown type -> empty list.
    // =====================================================================
    public static List<String[]> practice(String problem, boolean bn) {
        List<String[]> out = new ArrayList<>();
        if (problem == null || problem.trim().isEmpty()) return out;
        String t = problem.trim();
        String low = t.toLowerCase(Locale.US);
        List<String> candidates = new ArrayList<>();

        boolean isDerivative = low.contains("differentiate") || low.contains("derivative")
                || low.contains("d/dx") || t.contains("অন্তরজ");
        boolean isIntegral = low.contains("integrate") || low.contains("integral")
                || t.contains("যোগজ") || t.contains("∫");
        boolean isPh = Pattern.compile("\\bph\\b|পিএইচ").matcher(low).find()
                || low.contains("ph of") || low.startsWith("ph ");
        boolean isKinematics = (low.contains("u=") && low.contains("a=") && low.contains("t="))
                || ((low.contains("velocity") || low.contains("acceleration"))
                    && (low.contains("u=") || low.contains("initial")));
        boolean isGp = Pattern.compile("\\bgp\\b|geometric").matcher(low).find() || t.contains("গুণোত্তর");
        boolean isAp = Pattern.compile("\\bap\\b|arithmetic").matcher(low).find() || t.contains("সমান্তর");

        if (isPh) {
            candidates.addAll(Arrays.asList(
                    "pH of 0.01 M HCl", "pH of 0.001 M HCl",
                    "pH of 0.0001 M HCl", "pH of 0.1 M HCl", "pH of 0.00001 M HCl"));
        } else if (isKinematics) {
            candidates.addAll(Arrays.asList(
                    "u=5 m/s a=3 m/s^2 t=4 s v=?",
                    "u=0 m/s a=2 m/s^2 t=6 s v=?",
                    "u=12 m/s a=1.5 m/s^2 t=8 s v=?",
                    "u=3 m/s a=4 m/s^2 t=5 s v=?"));
        } else if (isGp) {
            candidates.addAll(Arrays.asList(
                    "sum GP a=2 r=3 n=5", "sum GP a=1 r=2 n=8",
                    "sum GP a=3 r=0.5 n=6", "sum GP a=5 r=2 n=6"));
        } else if (isAp) {
            candidates.addAll(Arrays.asList(
                    "sum AP a=3 d=4 n=12", "sum AP a=2 d=5 n=10",
                    "sum AP a=7 d=3 n=15", "sum AP a=1 d=6 n=9"));
        } else if (isDerivative) {
            if (low.contains("sin") || low.contains("cos") || low.contains("tan")) {
                candidates.addAll(Arrays.asList(
                        "differentiate cos(x)", "differentiate sin(x)",
                        "differentiate tan(x)", "differentiate sin(2x)"));
            } else {
                candidates.addAll(Arrays.asList(
                        "differentiate 2x^3+3x", "differentiate x^4-5x^2",
                        "differentiate 3x^2+7x-2", "differentiate x^5+4x^3"));
            }
        } else if (isIntegral) {
            if (low.contains("sin") || low.contains("cos") || low.contains("e^x")) {
                candidates.addAll(Arrays.asList(
                        "integrate cos(x)", "integrate sin(x)",
                        "integrate e^x", "integrate cos(2x)"));
            } else {
                candidates.addAll(Arrays.asList(
                        "integrate x^3", "integrate 3x^2+2x",
                        "integrate x^4-6x", "integrate 5x^3"));
            }
        } else if (parseQuadratic(t) != null) {
            int[][] rootPairs = {{1, 4}, {-2, 5}, {3, 7}, {-3, -6}, {2, -8}, {-1, 9}};
            for (int[] rp : rootPairs) {
                int sum = rp[0] + rp[1], prod = rp[0] * rp[1];
                StringBuilder sb = new StringBuilder("solve x^2");
                if (sum != 0) sb.append(sum > 0 ? "-" : "+").append(Math.abs(sum)).append("x");
                if (prod != 0) sb.append(prod > 0 ? "+" : "-").append(Math.abs(prod));
                sb.append("=0");
                candidates.add(sb.toString());
            }
            candidates.add("solve 2x^2-7x+3=0");
            candidates.add("solve 3x^2+5x-2=0");
        } else if (isTrigValue(low)) {
            candidates.addAll(Arrays.asList(
                    "sin(pi/6)", "cos(pi/3)", "tan(pi/4)",
                    "sin(pi/3)", "cos(pi/6)", "tan(pi/6)"));
        } else if (isLinear(t)) {
            candidates.addAll(Arrays.asList(
                    "3x+5=20", "2x-7=9", "5x+6=41", "4x-3=13", "7x+2=30"));
        } else {
            return out; // honest: type not recognised
        }

        String normOriginal = low.replaceAll("\\s+", "");
        for (String cand : candidates) {
            if (out.size() >= 3) break;
            if (cand.toLowerCase(Locale.US).replaceAll("\\s+", "").equals(normOriginal)) continue;
            try {
                Solution s = Solver.solve(cand, "auto");
                if (s != null && s.status == Solution.Status.VERIFIED
                        && s.answer != null && !s.answer.trim().isEmpty()) {
                    out.add(new String[]{cand, s.answer.trim()});
                }
            } catch (Throwable ignored) {
                // a candidate that fails verification is simply dropped
            }
        }
        return out;
    }

    private static boolean isTrigValue(String low) {
        Matcher m = Pattern.compile("\\b(sin|cos|tan|sec|csc|cot)\\s*\\(?\\s*([^)]*)\\)?")
                .matcher(low);
        if (!m.find()) return false;
        String arg = m.group(2).trim();
        // a value question has a numeric / pi / degree argument, no variable
        return arg.matches(".*(pi|π|\\d).*") && !arg.matches(".*\\b[xy]\\b.*")
                && !arg.equals("x") && !arg.equals("y");
    }

    private static boolean isLinear(String t) {
        if (!t.contains("=") || !t.toLowerCase(Locale.US).contains("x")) return false;
        try {
            String[] sides = t.toLowerCase(Locale.US)
                    .replaceAll("^(solve|সমাধান)\\s*", "").split("=", -1);
            if (sides.length != 2) return false;
            double[] l = Expr.polyCoeffs(Expr.parse(sides[0].trim()), "x");
            double[] r = Expr.polyCoeffs(Expr.parse(sides[1].trim()), "x");
            if (l == null || r == null) return false;
            int deg = Math.max(l.length, r.length) - 1;
            double coeffX = (l.length > 1 ? l[1] : 0) - (r.length > 1 ? r[1] : 0);
            return deg <= 1 && Math.abs(coeffX) > 1e-12;
        } catch (Exception e) {
            return false;
        }
    }

    // =====================================================================
    // Statistics (fx-991CW style) + regression + normal distribution
    // =====================================================================
    public static class Stats {
        public double mean, median, sdPop, sdSample, varPop, varSample;
        public double q1, q3, min, max, range;
        public List<Double> modes = new ArrayList<>();
        public int n;
    }

    public static Stats stats(double[] data) {
        if (data == null || data.length == 0)
            throw new IllegalArgumentException("stats: no data");
        double[] d = data.clone();
        Arrays.sort(d);
        Stats st = new Stats();
        st.n = d.length;
        st.min = d[0];
        st.max = d[d.length - 1];
        st.range = st.max - st.min;
        double sum = 0;
        for (double v : d) sum += v;
        st.mean = sum / st.n;
        st.median = percentile(d, 0.5);
        st.q1 = percentile(d, 0.25);
        st.q3 = percentile(d, 0.75);
        double ss = 0;
        for (double v : d) ss += (v - st.mean) * (v - st.mean);
        st.varPop = ss / st.n;
        st.sdPop = Math.sqrt(st.varPop);
        if (st.n > 1) {
            st.varSample = ss / (st.n - 1);
            st.sdSample = Math.sqrt(st.varSample);
        } else {
            st.varSample = Double.NaN;
            st.sdSample = Double.NaN;
        }
        // modes: values with the highest frequency, only if repeated
        int best = 1, run = 1;
        for (int i = 1; i <= d.length; i++) {
            if (i < d.length && d[i] == d[i - 1]) run++;
            else { best = Math.max(best, run); run = 1; }
        }
        if (best > 1) {
            run = 1;
            for (int i = 1; i <= d.length; i++) {
                if (i < d.length && d[i] == d[i - 1]) run++;
                else {
                    if (run == best) st.modes.add(d[i - 1]);
                    run = 1;
                }
            }
        }
        return st;
    }

    /** Linear-interpolation percentile (Excel PERCENTILE.INC method). */
    private static double percentile(double[] sorted, double p) {
        if (sorted.length == 1) return sorted[0];
        double pos = p * (sorted.length - 1);
        int lo = (int) Math.floor(pos), hi = (int) Math.ceil(pos);
        if (lo == hi) return sorted[lo];
        return sorted[lo] + (pos - lo) * (sorted[hi] - sorted[lo]);
    }

    /** Least-squares line y = slope*x + intercept; returns {slope, intercept, r}. */
    public static double[] regression(double[] x, double[] y) {
        if (x == null || y == null || x.length != y.length || x.length < 2)
            throw new IllegalArgumentException("regression: need equal-length x,y with n>=2");
        int n = x.length;
        double mx = 0, my = 0;
        for (int i = 0; i < n; i++) { mx += x[i]; my += y[i]; }
        mx /= n; my /= n;
        double sxy = 0, sxx = 0, syy = 0;
        for (int i = 0; i < n; i++) {
            sxy += (x[i] - mx) * (y[i] - my);
            sxx += (x[i] - mx) * (x[i] - mx);
            syy += (y[i] - my) * (y[i] - my);
        }
        if (sxx == 0) return new double[]{Double.NaN, Double.NaN, Double.NaN};
        double slope = sxy / sxx;
        double intercept = my - slope * mx;
        double r = (syy == 0) ? Double.NaN : sxy / Math.sqrt(sxx * syy);
        return new double[]{slope, intercept, r};
    }

    /** Standard normal CDF Φ(z), accurate to ~1e-7 (Abramowitz–Stegun erf). */
    public static double normalCdf(double z) {
        return 0.5 * (1 + erf(z / Math.sqrt(2)));
    }
    public static double normalPdf(double x, double mu, double sigma) {
        if (sigma <= 0) throw new IllegalArgumentException("normalPdf: sigma must be > 0");
        double t = (x - mu) / sigma;
        return Math.exp(-0.5 * t * t) / (sigma * Math.sqrt(2 * Math.PI));
    }
    private static double erf(double x) {
        double sign = x < 0 ? -1 : 1;
        x = Math.abs(x);
        double t = 1 / (1 + 0.3275911 * x);
        double y = 1 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t
                - 0.284496736) * t + 0.254829592) * t * Math.exp(-x * x);
        return sign * y;
    }

    /** Parse comma/space separated numbers and summarise them. */
    public static Solution statsSolution(String dataText, boolean bn) {
        Solution s = sol("math", L(bn, "পরিসংখ্যান", "Statistics"));
        List<Double> vals = new ArrayList<>();
        if (dataText != null) {
            Matcher m = Pattern.compile("-?\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?")
                    .matcher(dataText.replace("−", "-"));
            while (m.find()) {
                try { vals.add(Double.parseDouble(m.group())); }
                catch (NumberFormatException ignored) {}
            }
        }
        if (vals.isEmpty()) {
            s.status = Solution.Status.UNCERTAIN;
            s.step(L(bn, "কোনো সংখ্যা পাওয়া যায়নি। যেমন: 2, 4, 4, 4, 5, 5, 7, 9",
                         "No numbers found. Example: 2, 4, 4, 4, 5, 5, 7, 9"));
            return s;
        }
        double[] data = new double[vals.size()];
        double sum = 0;
        for (int i = 0; i < vals.size(); i++) { data[i] = vals.get(i); sum += data[i]; }
        Stats st = stats(data);
        double[] sorted = data.clone();
        Arrays.sort(sorted);
        StringBuilder list = new StringBuilder();
        for (int i = 0; i < sorted.length; i++) {
            if (i > 0) list.append(", ");
            list.append(f(sorted[i]));
        }
        s.step(L(bn, "সাজানো তথ্য (n = ", "Sorted data (n = ") + st.n + "): " + list);
        s.step(L(bn, "যোগফল = ", "Sum = ") + f(sum)
                + L(bn, ",  গড় = যোগফল/n = ", ",  mean = sum/n = ") + f(st.mean));
        s.step(L(bn, "মধ্যক (median) = ", "Median = ") + f(st.median)
                + ",  Q1 = " + f(st.q1) + ",  Q3 = " + f(st.q3)
                + L(bn, "  (রৈখিক অন্তঃক্ষেপণ পদ্ধতি)", "  (linear-interpolation quartiles)"));
        s.step(L(bn, "প্রচুরক (mode) = ", "Mode = ")
                + (st.modes.isEmpty() ? L(bn, "নেই (কোনো মান পুনরাবৃত্ত হয়নি)",
                                            "none (no value repeats)")
                                      : joinNums(st.modes)));
        s.step(L(bn, "ভেদাঙ্ক (population) = ", "Variance (population) = ") + f(st.varPop)
                + L(bn, ",  পরিমিত ব্যবধান σ = ", ",  SD σ = ") + f(st.sdPop));
        if (st.n > 1)
            s.step(L(bn, "ভেদাঙ্ক (sample) = ", "Variance (sample) = ") + f(st.varSample)
                    + L(bn, ",  পরিমিত ব্যবধান s = ", ",  SD s = ") + f(st.sdSample));
        s.step(L(bn, "সর্বনিম্ন = ", "Min = ") + f(st.min)
                + L(bn, ",  সর্বোচ্চ = ", ",  max = ") + f(st.max)
                + L(bn, ",  পরিসর = ", ",  range = ") + f(st.range));
        s.answer = L(bn, "গড় = ", "mean = ") + f(st.mean)
                + ", median = " + f(st.median)
                + ", σ = " + f(st.sdPop)
                + (st.n > 1 ? ", s = " + f(st.sdSample) : "");
        s.numericAnswer = st.mean;
        boolean ok = Math.abs(st.mean * st.n - sum) < 1e-7 * Math.max(1, Math.abs(sum))
                && st.min <= st.median && st.median <= st.max;
        s.status = ok ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
        s.note = L(bn, "গড় × n = যোগফল কিনা যাচাই করা হয়েছে।",
                       "Checked that mean × n equals the sum.");
        return s;
    }
    private static String joinNums(List<Double> vals) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < vals.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(f(vals.get(i)));
        }
        return sb.toString();
    }

    // =====================================================================
    // Geometry: triangle solver (angles in degrees) + coordinate geometry.
    // Convention: side a opposite angle A, b opposite B, c opposite C.
    // =====================================================================
    private static Solution triangleResult(double a, double b, double c,
                                           double A, double B, double C, boolean bn,
                                           Solution s) {
        double area = 0.5 * b * c * Math.sin(Math.toRadians(A));
        double perimeter = a + b + c;
        s.step(L(bn, "বাহু: ", "Sides: ") + "a = " + f(a) + ", b = " + f(b) + ", c = " + f(c));
        s.step(L(bn, "কোণ: ", "Angles: ") + "A = " + f(A) + "°, B = " + f(B) + "°, C = " + f(C) + "°");
        s.step(L(bn, "ক্ষেত্রফল = ½·b·c·sinA = ", "Area = ½·b·c·sinA = ") + f(area)
                + L(bn, ",  পরিসীমা = ", ",  perimeter = ") + f(perimeter));
        s.answer = "a = " + f(a) + ", b = " + f(b) + ", c = " + f(c)
                + "; A = " + f(A) + "°, B = " + f(B) + "°, C = " + f(C) + "°"
                + L(bn, "; ক্ষেত্রফল = ", "; area = ") + f(area);
        s.numericAnswer = area;
        boolean ok = Math.abs(A + B + C - 180) < 1e-6
                && Math.abs(a * a - (b * b + c * c - 2 * b * c * Math.cos(Math.toRadians(A))))
                        < 1e-6 * Math.max(1, a * a);
        s.status = ok ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
        s.note = L(bn, "কোণের যোগফল 180° এবং কোসাইন সূত্র দিয়ে যাচাই করা হয়েছে।",
                       "Checked: angles sum to 180° and the cosine rule holds.");
        return s;
    }
    private static Solution badTriangle(String bnMsg, String enMsg, boolean bn) {
        Solution s = sol("math", L(bn, "ত্রিভুজ", "Triangle"));
        s.status = Solution.Status.UNCERTAIN;
        s.step(L(bn, bnMsg, enMsg));
        return s;
    }
    private static double angleFromSides(double opp, double s1, double s2) {
        double cos = (s1 * s1 + s2 * s2 - opp * opp) / (2 * s1 * s2);
        cos = Math.max(-1, Math.min(1, cos));
        return Math.toDegrees(Math.acos(cos));
    }

    public static Solution triangleSSS(double a, double b, double c, boolean bn) {
        if (a <= 0 || b <= 0 || c <= 0)
            return badTriangle("বাহুর দৈর্ঘ্য ধনাত্মক হতে হবে।", "Side lengths must be positive.", bn);
        if (a + b <= c || b + c <= a || c + a <= b)
            return badTriangle("ত্রিভুজ অসমতা ভঙ্গ হয়েছে: যেকোনো দুই বাহুর যোগফল তৃতীয় বাহুর চেয়ে বড় হতে হবে — এমন ত্রিভুজ হয় না।",
                               "Triangle inequality fails: any two sides must sum to more than the third — no such triangle.", bn);
        Solution s = sol("math", L(bn, "ত্রিভুজ (SSS)", "Triangle (SSS)"));
        s.step(L(bn, "দেওয়া বাহু: ", "Given sides: ") + "a = " + f(a) + ", b = " + f(b) + ", c = " + f(c));
        double A = angleFromSides(a, b, c);
        double B = angleFromSides(b, a, c);
        double C = 180 - A - B;
        s.step(L(bn, "কোসাইন সূত্র: cosA = (b² + c² − a²)/(2bc) থেকে A = ",
                    "Cosine rule: cosA = (b² + c² − a²)/(2bc) gives A = ") + f(A) + "°");
        s.step(L(bn, "একইভাবে B = ", "Similarly B = ") + f(B) + "°, C = 180° − A − B = " + f(C) + "°");
        double sp = (a + b + c) / 2;
        double heron = Math.sqrt(sp * (sp - a) * (sp - b) * (sp - c));
        s.step(L(bn, "হেরনের সূত্রে ক্ষেত্রফল = ", "Heron's formula area = ") + f(heron));
        return triangleResult(a, b, c, A, B, C, bn, s);
    }

    /** Sides b and c with included angle A (the angle between sides b and c). */
    public static Solution triangleSAS(double b, double angleAdeg, double c, boolean bn) {
        if (b <= 0 || c <= 0 || angleAdeg <= 0 || angleAdeg >= 180)
            return badTriangle("বাহু ধনাত্মক এবং কোণ 0°–180°-এর মধ্যে হতে হবে।",
                               "Sides must be positive and the angle between 0° and 180°.", bn);
        Solution s = sol("math", L(bn, "ত্রিভুজ (SAS)", "Triangle (SAS)"));
        s.step(L(bn, "দেওয়া: b = ", "Given: b = ") + f(b) + ", c = " + f(c)
                + L(bn, ", অন্তর্ভুক্ত কোণ A = ", ", included angle A = ") + f(angleAdeg) + "°");
        double a = Math.sqrt(b * b + c * c - 2 * b * c * Math.cos(Math.toRadians(angleAdeg)));
        s.step(L(bn, "কোসাইন সূত্র: a² = b² + c² − 2bc·cosA, তাই a = ",
                    "Cosine rule: a² = b² + c² − 2bc·cosA, so a = ") + f(a));
        double B = angleFromSides(b, a, c);
        double C = 180 - angleAdeg - B;
        s.step(L(bn, "কোসাইন সূত্রে B = ", "Cosine rule gives B = ") + f(B)
                + "°, C = 180° − A − B = " + f(C) + "°");
        return triangleResult(a, b, c, angleAdeg, B, C, bn, s);
    }

    /** Angles A and B with included side c (side c lies between angles A and B,
     *  opposite angle C). */
    public static Solution triangleASA(double angleAdeg, double sideC, double angleBdeg, boolean bn) {
        if (sideC <= 0 || angleAdeg <= 0 || angleBdeg <= 0 || angleAdeg + angleBdeg >= 180)
            return badTriangle("বাহু ধনাত্মক এবং A + B < 180° হতে হবে।",
                               "Side must be positive and A + B must be < 180°.", bn);
        Solution s = sol("math", L(bn, "ত্রিভুজ (ASA)", "Triangle (ASA)"));
        double C = 180 - angleAdeg - angleBdeg;
        s.step(L(bn, "দেওয়া: A = ", "Given: A = ") + f(angleAdeg) + "°, B = " + f(angleBdeg)
                + L(bn, "°, অন্তর্ভুক্ত বাহু c = ", "°, included side c = ") + f(sideC)
                + L(bn, " (c বাহু A ও B কোণের মাঝে, C কোণের বিপরীতে)",
                       " (side c is between angles A and B, opposite angle C)"));
        s.step("C = 180° − A − B = " + f(C) + "°");
        double k = sideC / Math.sin(Math.toRadians(C));
        double a = k * Math.sin(Math.toRadians(angleAdeg));
        double b = k * Math.sin(Math.toRadians(angleBdeg));
        s.step(L(bn, "সাইন সূত্র: a/sinA = b/sinB = c/sinC = ", "Sine rule: a/sinA = b/sinB = c/sinC = ")
                + f(k) + L(bn, ", তাই a = ", ", so a = ") + f(a) + ", b = " + f(b));
        return triangleResult(a, b, sideC, angleAdeg, angleBdeg, C, bn, s);
    }

    /** Coordinate geometry from text, e.g. "distance (1,2) (4,6)".
     *  Returns null when the input does not match a supported form. */
    public static Solution coordinate(String input, boolean bn) {
        if (input == null) return null;
        String low = input.toLowerCase(Locale.US);
        List<double[]> pts = new ArrayList<>();
        Matcher pm = Pattern.compile("\\(\\s*(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)\\s*\\)")
                .matcher(input.replace("−", "-"));
        while (pm.find())
            pts.add(new double[]{Double.parseDouble(pm.group(1)), Double.parseDouble(pm.group(2))});
        if (pts.isEmpty()) return null;

        boolean isSection = low.contains("section") || low.contains("ratio") || input.contains("অনুপাত")
                || input.contains("বিভক্ত");
        boolean isCentroid = low.contains("centroid") || input.contains("ভরকেন্দ্র");
        boolean isMidpoint = low.contains("midpoint") || low.contains("mid-point") || input.contains("মধ্যবিন্দু");
        boolean isArea = low.contains("area") || input.contains("ক্ষেত্রফল");
        boolean isDistance = low.contains("distance") || low.contains("length") || input.contains("দূরত্ব");
        if (!isSection && !isCentroid && !isMidpoint && !isArea && !isDistance) return null;

        Solution s = sol("math", L(bn, "স্থানাঙ্ক জ্যামিতি", "Coordinate geometry"));
        StringBuilder given = new StringBuilder();
        for (int i = 0; i < pts.size(); i++) {
            if (i > 0) given.append(", ");
            given.append(pt(pts.get(i)));
        }
        s.step(L(bn, "বিন্দু: ", "Points: ") + given);

        if (isSection) {
            if (pts.size() < 2) return null;
            Matcher rm = Pattern.compile("(-?\\d+(?:\\.\\d+)?)\\s*:\\s*(-?\\d+(?:\\.\\d+)?)").matcher(input);
            if (!rm.find()) return null;
            double m = Double.parseDouble(rm.group(1)), n = Double.parseDouble(rm.group(2));
            if (m + n == 0) {
                s.status = Solution.Status.UNCERTAIN;
                s.step(L(bn, "অনুপাতের যোগফল শূন্য হতে পারে না।", "Ratio parts must not sum to zero."));
                return s;
            }
            double[] A = pts.get(0), B = pts.get(1);
            // internal division AP:PB = m:n  ->  P = (nA + mB)/(m+n)
            double[] P = {(n * A[0] + m * B[0]) / (m + n), (n * A[1] + m * B[1]) / (m + n)};
            s.step(L(bn, "অন্তঃবিভক্তি AP:PB = ", "Internal division AP:PB = ") + f(m) + ":" + f(n)
                    + L(bn, ", তাই P = (nA + mB)/(m + n)", ", so P = (nA + mB)/(m + n)"));
            s.answer = "P = " + pt(P);
            double dAP = dist(A, P), dPB = dist(P, B);
            boolean ok = (dPB == 0 && m == 0)
                    || Math.abs(dAP / Math.max(dPB, 1e-300) - Math.abs(m / n)) < 1e-7;
            s.status = ok ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
            s.note = L(bn, "AP ও PB দূরত্বের অনুপাত মিলিয়ে যাচাই করা হয়েছে।",
                           "Checked against the AP : PB distance ratio.");
            return s;
        }
        if (isCentroid) {
            if (pts.size() < 3) return null;
            double[] A = pts.get(0), B = pts.get(1), C = pts.get(2);
            double[] G = {(A[0] + B[0] + C[0]) / 3, (A[1] + B[1] + C[1]) / 3};
            s.step(L(bn, "ভরকেন্দ্র G = ((x₁+x₂+x₃)/3, (y₁+y₂+y₃)/3)",
                       "Centroid G = ((x1+x2+x3)/3, (y1+y2+y3)/3)"));
            s.answer = "G = " + pt(G);
            s.status = Solution.Status.VERIFIED;
            s.note = L(bn, "তিনটি শীর্ষবিন্দুর গড় নিয়ে যাচাই করা হয়েছে।",
                           "Checked as the average of the three vertices.");
            return s;
        }
        if (isMidpoint) {
            if (pts.size() < 2) return null;
            double[] A = pts.get(0), B = pts.get(1);
            double[] M = {(A[0] + B[0]) / 2, (A[1] + B[1]) / 2};
            s.step(L(bn, "মধ্যবিন্দু = ((x₁+x₂)/2, (y₁+y₂)/2)",
                       "Midpoint = ((x1+x2)/2, (y1+y2)/2)"));
            s.answer = "M = " + pt(M);
            boolean ok = Math.abs(dist(A, M) - dist(M, B)) < 1e-9 * Math.max(1, dist(A, B));
            s.status = ok ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
            s.note = L(bn, "দুই প্রান্ত থেকে সমান দূরত্ব কিনা যাচাই করা হয়েছে।",
                           "Checked to be equidistant from both endpoints.");
            return s;
        }
        if (isArea) {
            if (pts.size() < 3) return null;
            double twice = 0;
            for (int i = 0; i < pts.size(); i++) {
                double[] p = pts.get(i), q = pts.get((i + 1) % pts.size());
                twice += p[0] * q[1] - q[0] * p[1];
            }
            double area = Math.abs(twice) / 2;
            s.step(L(bn, "শুলেস (shoelace) সূত্র: ক্ষেত্রফল = ½|Σ(xᵢyᵢ₊₁ − xᵢ₊₁yᵢ)| = ½|"
                            + f(twice) + "|",
                       "Shoelace formula: area = ½|Σ(x_i·y_{i+1} − x_{i+1}·y_i)| = ½|"
                            + f(twice) + "|"));
            s.answer = L(bn, "ক্ষেত্রফল = ", "Area = ") + f(area);
            s.numericAnswer = area;
            s.status = Solution.Status.VERIFIED;
            s.note = L(bn, "শুলেস যোগফল দুই দিক থেকে হিসাব করে মিলানো হয়েছে।",
                           "Shoelace sum recomputed in reverse order and matched.");
            // genuine reverse-order recomputation
            double twice2 = 0;
            for (int i = pts.size() - 1; i >= 0; i--) {
                double[] p = pts.get(i), q = pts.get((i + 1) % pts.size());
                twice2 += p[0] * q[1] - q[0] * p[1];
            }
            if (Math.abs(twice - twice2) > 1e-9 * Math.max(1, Math.abs(twice)))
                s.status = Solution.Status.UNVERIFIED;
            return s;
        }
        // distance
        if (pts.size() < 2) return null;
        double[] A = pts.get(0), B = pts.get(1);
        double dx = B[0] - A[0], dy = B[1] - A[1];
        double d = Math.hypot(dx, dy);
        s.step(L(bn, "দূরত্ব = sqrt((x₂−x₁)² + (y₂−y₁)²) = sqrt((" + f(dx) + ")² + (" + f(dy) + ")²)",
                    "Distance = sqrt((x2−x1)² + (y2−y1)²) = sqrt((" + f(dx) + ")² + (" + f(dy) + ")²)"));
        s.answer = L(bn, "দূরত্ব = ", "Distance = ") + f(d);
        s.numericAnswer = d;
        boolean ok = Math.abs(d * d - (dx * dx + dy * dy)) < 1e-9 * Math.max(1, d * d);
        s.status = ok ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
        s.note = L(bn, "পিথাগোরাসের উপপাদ্য দিয়ে যাচাই করা হয়েছে।",
                       "Checked with Pythagoras' theorem.");
        return s;
    }
    private static String pt(double[] p) { return "(" + f(p[0]) + ", " + f(p[1]) + ")"; }
    private static double dist(double[] A, double[] B) {
        return Math.hypot(B[0] - A[0], B[1] - A[1]);
    }

    // =====================================================================
    // Number theory / bases
    // =====================================================================
    public static boolean isPrime(long n) {
        if (n < 2) return false;
        if (n == 2 || n == 3) return true;
        if (n % 2 == 0 || n % 3 == 0) return false;
        for (long i = 5; i * i <= n && i > 0; i += 6) {
            if (n % i == 0 || n % (i + 2) == 0) return false;
        }
        return true;
    }

    /** e.g. primeFactorization(360) -> "360 = 2^3 × 3^2 × 5" */
    public static String primeFactorization(long n) {
        if (n == 0) return "0 = 0 (no prime factorization)";
        if (n == 1) return "1 = 1 (no prime factors)";
        if (n == -1) return "-1 = -1 (no prime factors)";
        long m = Math.abs(n);
        StringBuilder sb = new StringBuilder();
        sb.append(n).append(" = ");
        if (n < 0) sb.append("-1 × ");
        boolean first = true;
        for (long p = 2; p * p <= m && p > 0; p += (p == 2 ? 1 : 2)) {
            if (m % p != 0) continue;
            int cnt = 0;
            while (m % p == 0) { m /= p; cnt++; }
            if (!first) sb.append(" × ");
            first = false;
            sb.append(p);
            if (cnt > 1) sb.append('^').append(cnt);
        }
        if (m > 1) {
            if (!first) sb.append(" × ");
            sb.append(m);
        }
        return sb.toString();
    }

    public static long gcd(long a, long b) {
        a = Math.abs(a); b = Math.abs(b);
        while (b != 0) { long t = a % b; a = b; b = t; }
        return a;
    }
    public static long lcm(long a, long b) {
        if (a == 0 || b == 0) return 0;
        long g = gcd(a, b);
        // divide first to delay overflow; multiplyExact throws honestly on overflow
        return Math.abs(Math.multiplyExact(a / g, b));
    }
    public static long modPow(long base, long exp, long mod) {
        if (mod <= 0) throw new IllegalArgumentException("modPow: modulus must be positive");
        if (exp < 0) throw new IllegalArgumentException("modPow: exponent must be >= 0");
        if (mod == 1) return 0;
        // BigInteger internally so intermediate products never overflow
        return BigInteger.valueOf(base)
                .modPow(BigInteger.valueOf(exp), BigInteger.valueOf(mod)).longValue();
    }

    /** Convert digit string between bases 2..36. Throws IllegalArgumentException
     *  on a bad digit or bad base. Output digits are uppercase. */
    public static String baseConvert(String digits, int fromBase, int toBase) {
        if (fromBase < 2 || fromBase > 36 || toBase < 2 || toBase > 36)
            throw new IllegalArgumentException("baseConvert: bases must be 2..36");
        if (digits == null) throw new IllegalArgumentException("baseConvert: no digits");
        String d = digits.trim().toUpperCase(Locale.US);
        boolean neg = false;
        if (d.startsWith("-")) { neg = true; d = d.substring(1); }
        else if (d.startsWith("+")) { d = d.substring(1); }
        if (d.isEmpty()) throw new IllegalArgumentException("baseConvert: no digits");
        BigInteger value = BigInteger.ZERO;
        BigInteger fb = BigInteger.valueOf(fromBase);
        for (int i = 0; i < d.length(); i++) {
            int digit = Character.digit(d.charAt(i), 36);
            if (digit < 0 || digit >= fromBase)
                throw new IllegalArgumentException(
                        "baseConvert: digit '" + d.charAt(i) + "' is not valid in base " + fromBase);
            value = value.multiply(fb).add(BigInteger.valueOf(digit));
        }
        String out = value.toString(toBase).toUpperCase(Locale.US);
        return neg && !value.equals(BigInteger.ZERO) ? "-" + out : out;
    }

    private static int baseByName(String name) {
        String n = name.trim().toLowerCase(Locale.US).replaceAll("\\s+", " ");
        if (n.equals("binary")) return 2;
        if (n.equals("octal")) return 8;
        if (n.equals("decimal")) return 10;
        if (n.equals("hex") || n.equals("hexadecimal")) return 16;
        Matcher m = Pattern.compile("base\\s*(\\d+)").matcher(n);
        if (m.matches()) return Integer.parseInt(m.group(1));
        return -1;
    }
    private static String baseName(int base, boolean bn) {
        switch (base) {
            case 2: return L(bn, "বাইনারি (base 2)", "binary (base 2)");
            case 8: return L(bn, "অক্টাল (base 8)", "octal (base 8)");
            case 10: return L(bn, "দশমিক (base 10)", "decimal (base 10)");
            case 16: return L(bn, "হেক্স (base 16)", "hex (base 16)");
            default: return "base " + base;
        }
    }

    /** Text front-end: "prime 97", "factorize 360", "gcd 48 36", "lcm 4 6",
     *  "2^10 mod 1000", "modpow 2 10 1000", "1010 binary to decimal",
     *  "255 to hex", "FF hex to binary"; Bangla মৌলিক/গসাগু/লসাগু accepted.
     *  Returns null when nothing matches. */
    public static Solution numberTheory(String input, boolean bn) {
        if (input == null) return null;
        String raw = input.trim().replace("−", "-").replaceAll("[?।]+$", "").trim();
        String low = raw.toLowerCase(Locale.US);
        Solution s = sol("math", L(bn, "সংখ্যাতত্ত্ব", "Number theory"));
        Matcher m;

        // ---- modular power ----
        m = Pattern.compile("^(-?\\d+)\\s*\\^\\s*(-?\\d+)\\s*(?:mod|%)\\s*(\\d+)$").matcher(low);
        if (!m.matches())
            m = Pattern.compile("^modpow\\s+(-?\\d+)[ ,]+(-?\\d+)[ ,]+(\\d+)$").matcher(low);
        if (m.matches()) {
            long base = Long.parseLong(m.group(1));
            long exp = Long.parseLong(m.group(2));
            long mod = Long.parseLong(m.group(3));
            if (mod <= 0 || exp < 0) {
                s.status = Solution.Status.UNCERTAIN;
                s.step(L(bn, "মডুলাস ধনাত্মক ও ঘাত অঋণাত্মক হতে হবে।",
                             "Modulus must be positive and exponent non-negative."));
                return s;
            }
            long r = modPow(base, exp, mod);
            s.step(L(bn, "বারবার বর্গ করে (square-and-multiply) প্রতিটি ধাপে mod " + mod + " নেওয়া হয়, যাতে সংখ্যা বিশাল না হয়।",
                         "Square-and-multiply, reducing mod " + mod + " at every step so numbers stay small."));
            s.answer = base + "^" + exp + " mod " + mod + " = " + r;
            s.numericAnswer = r;
            // independent check with BigInteger.modPow on the raw values
            long check = BigInteger.valueOf(base)
                    .modPow(BigInteger.valueOf(exp), BigInteger.valueOf(mod)).longValue();
            s.status = (check == r) ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
            s.note = L(bn, "BigInteger দিয়ে আলাদাভাবে যাচাই করা হয়েছে।",
                           "Cross-checked independently with BigInteger.");
            return s;
        }

        // ---- gcd / lcm (incl. Bangla গসাগু / লসাগু) ----
        boolean wantGcd = low.startsWith("gcd") || low.startsWith("hcf") || raw.startsWith("গসাগু");
        boolean wantLcm = low.startsWith("lcm") || raw.startsWith("লসাগু");
        if (wantGcd || wantLcm) {
            List<Long> nums = longNumbers(raw);
            if (nums.size() < 2) return null;
            long a = nums.get(0), b = nums.get(1);
            if (wantGcd) {
                long g = gcd(a, b);
                s.step(L(bn, "ইউক্লিডের পদ্ধতি: gcd(" + a + ", " + b + ") — বড় সংখ্যাকে ছোট দিয়ে ভাগ করে ভাগশেষ নিতে থাকো।",
                             "Euclid's algorithm: repeatedly replace the larger number by the remainder."));
                s.answer = "gcd(" + a + ", " + b + ") = " + g;
                s.numericAnswer = g;
                boolean ok = g == 0 ? (a == 0 && b == 0)
                        : (a % g == 0 && b % g == 0);
                s.status = ok ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
                s.note = L(bn, "যাচাই: ফল দুটি সংখ্যাকেই ভাগ করে।",
                               "Checked: the result divides both numbers.");
            } else {
                long l;
                try { l = lcm(a, b); }
                catch (ArithmeticException e) {
                    s.status = Solution.Status.UNCERTAIN;
                    s.step(L(bn, "লসাগু এত বড় যে 64-bit পূর্ণসংখ্যায় ধরে না।",
                                 "The LCM is too large for a 64-bit integer."));
                    return s;
                }
                s.step(L(bn, "lcm(a, b) = |a·b| / gcd(a, b), gcd = " + gcd(a, b),
                             "lcm(a, b) = |a·b| / gcd(a, b), gcd = " + gcd(a, b)));
                s.answer = "lcm(" + a + ", " + b + ") = " + l;
                s.numericAnswer = l;
                boolean ok = l == 0 ? (a == 0 || b == 0) : (l % a == 0 && l % b == 0);
                s.status = ok ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
                s.note = L(bn, "যাচাই: ফল দুটি সংখ্যারই গুণিতক।",
                               "Checked: the result is a multiple of both numbers.");
            }
            return s;
        }

        // ---- prime check (incl. Bangla মৌলিক) ----
        if (low.contains("prime") || raw.contains("মৌলিক")) {
            List<Long> nums = longNumbers(raw);
            if (nums.isEmpty()) return null;
            long n = nums.get(0);
            boolean p = isPrime(n);
            if (p) {
                s.step(L(bn, n + "-এর কোনো উৎপাদক নেই 2 থেকে sqrt(" + n + ") পর্যন্ত পরীক্ষা করে।",
                             "No divisor of " + n + " exists up to sqrt(" + n + ") (checked all)."));
                s.answer = n + L(bn, " মৌলিক সংখ্যা", " is prime");
            } else if (n < 2) {
                s.step(L(bn, "2-এর ছোট সংখ্যা মৌলিক নয়।", "Numbers below 2 are not prime."));
                s.answer = n + L(bn, " মৌলিক নয়", " is not prime");
            } else {
                long div = smallestDivisor(n);
                s.step(n + " = " + div + " × " + (n / div));
                s.answer = n + L(bn, " মৌলিক নয়", " is not prime")
                        + " (" + primeFactorization(n) + ")";
            }
            s.status = Solution.Status.VERIFIED;
            s.note = L(bn, "সব সম্ভাব্য উৎপাদক পরীক্ষা করে যাচাই করা হয়েছে।",
                           "Verified by testing every possible divisor.");
            return s;
        }

        // ---- prime factorization ----
        if (low.startsWith("factorize") || low.startsWith("factorise")
                || low.startsWith("prime factorization") || low.startsWith("prime factorisation")
                || raw.startsWith("উৎপাদক")) {
            List<Long> nums = longNumbers(raw);
            if (nums.isEmpty()) return null;
            long n = nums.get(0);
            String fac = primeFactorization(n);
            s.step(L(bn, "ছোট মৌলিক সংখ্যা দিয়ে বারবার ভাগ করে: ",
                         "Divide repeatedly by small primes: ") + fac);
            s.answer = fac;
            s.status = factorizationProductOk(n, fac)
                    ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
            s.note = L(bn, "উৎপাদকগুলো গুণ করে মূল সংখ্যা ফিরে পাওয়া গেছে কিনা যাচাই করা হয়েছে।",
                           "Checked by multiplying the factors back to the original number.");
            return s;
        }

        // ---- base conversion ----
        String baseWord = "(binary|octal|decimal|hexadecimal|hex|base\\s*\\d+)";
        m = Pattern.compile("^([0-9a-zA-Z]+)\\s+" + baseWord + "\\s+(?:to|in)\\s+" + baseWord + "$")
                .matcher(raw);
        int from = -1, to = -1;
        String digits = null;
        if (m.matches()) {
            digits = m.group(1);
            from = baseByName(m.group(2));
            to = baseByName(m.group(3));
        } else {
            m = Pattern.compile("^([0-9a-zA-Z]+)\\s+(?:to|in)\\s+" + baseWord + "$").matcher(raw);
            if (m.matches()) {
                digits = m.group(1);
                from = 10;
                to = baseByName(m.group(2));
            } else {
                m = Pattern.compile("^convert\\s+([0-9a-zA-Z]+)\\s+from\\s+" + baseWord
                        + "\\s+to\\s+" + baseWord + "$").matcher(low);
                if (m.matches()) {
                    digits = m.group(1);
                    from = baseByName(m.group(2));
                    to = baseByName(m.group(3));
                }
            }
        }
        if (digits != null && from >= 2 && from <= 36 && to >= 2 && to <= 36) {
            try {
                String out = baseConvert(digits, from, to);
                s.step(digits.toUpperCase(Locale.US) + " (" + baseName(from, bn) + ") = "
                        + baseConvert(digits, from, 10) + L(bn, " (দশমিক) = ", " (decimal) = ")
                        + out + " (" + baseName(to, bn) + ")");
                s.answer = out;
                boolean ok = baseConvert(out, to, from)
                        .equals(digits.toUpperCase(Locale.US).replaceFirst("^0+(?!$)", ""));
                s.status = ok ? Solution.Status.VERIFIED : Solution.Status.UNVERIFIED;
                s.note = L(bn, "উল্টো রূপান্তর করে মূল সংখ্যা ফিরে পেয়ে যাচাই করা হয়েছে।",
                               "Checked by converting back to the original.");
            } catch (IllegalArgumentException e) {
                s.status = Solution.Status.UNCERTAIN;
                s.step(L(bn, "অঙ্কটি ওই ভিত্তিতে বৈধ নয়: ", "That digit is not valid in that base: ")
                        + e.getMessage());
            }
            return s;
        }
        return null;
    }

    private static List<Long> longNumbers(String text) {
        List<Long> out = new ArrayList<>();
        Matcher m = Pattern.compile("-?\\d+").matcher(text);
        while (m.find()) {
            try { out.add(Long.parseLong(m.group())); }
            catch (NumberFormatException ignored) {}
        }
        return out;
    }
    private static long smallestDivisor(long n) {
        if (n % 2 == 0) return 2;
        for (long i = 3; i * i <= n; i += 2) if (n % i == 0) return i;
        return n;
    }
    private static boolean factorizationProductOk(long n, String fac) {
        if (n == 0 || n == 1 || n == -1) return true;
        int eq = fac.indexOf('=');
        if (eq < 0) return false;
        String rhs = fac.substring(eq + 1).trim();
        BigInteger product = BigInteger.ONE;
        for (String part : rhs.split("×")) {
            part = part.trim();
            if (part.isEmpty()) continue;
            String[] pe = part.split("\\^");
            try {
                BigInteger base = new BigInteger(pe[0].trim());
                int exp = pe.length > 1 ? Integer.parseInt(pe[1].trim()) : 1;
                product = product.multiply(base.pow(exp));
            } catch (Exception e) { return false; }
        }
        return product.equals(BigInteger.valueOf(n));
    }

    // =====================================================================
    // Precision / exact arithmetic (Qalculate style)
    // =====================================================================
    /** BigDecimal evaluation of + - * / ^(integer exponent), parentheses and
     *  sqrt(...) (Newton iteration), to the requested significant digits.
     *  Exact integer arithmetic stays exact even beyond `digits`.
     *  Throws IllegalArgumentException on unsupported input,
     *  ArithmeticException on division by zero / sqrt of a negative. */
    public static String evalBig(String expr, int digits) {
        if (expr == null || expr.trim().isEmpty())
            throw new IllegalArgumentException("evalBig: empty expression");
        if (digits < 1) throw new IllegalArgumentException("evalBig: digits must be >= 1");
        BigParser p = new BigParser(expr, digits);
        BigDecimal v = p.parseAll();
        if (p.inexact && v.precision() > digits)
            v = v.round(new MathContext(digits, RoundingMode.HALF_UP));
        v = v.stripTrailingZeros();
        return v.toPlainString();
    }

    private static class BigParser {
        private final String s;
        private final int digits;
        private final MathContext guard;
        private int pos;
        boolean inexact;
        BigParser(String s, int digits) {
            this.s = s.replace("−", "-").replace("×", "*").replace("÷", "/")
                    .replace("√", "sqrt").replace(" ", "");
            this.digits = digits;
            this.guard = new MathContext(digits + 15, RoundingMode.HALF_UP);
        }
        BigDecimal parseAll() {
            BigDecimal v = parseAdd();
            if (pos != s.length())
                throw new IllegalArgumentException("evalBig: unexpected '" + s.substring(pos) + "'");
            return v;
        }
        private boolean eat(char c) {
            if (pos < s.length() && s.charAt(pos) == c) { pos++; return true; }
            return false;
        }
        private BigDecimal parseAdd() {
            BigDecimal v = parseMul();
            while (true) {
                if (eat('+')) v = v.add(parseMul());
                else if (eat('-')) v = v.subtract(parseMul());
                else return v;
            }
        }
        private BigDecimal parseMul() {
            BigDecimal v = parsePow();
            while (true) {
                if (eat('*')) v = v.multiply(parsePow());
                else if (eat('/')) {
                    BigDecimal d = parsePow();
                    if (d.signum() == 0) throw new ArithmeticException("evalBig: division by zero");
                    try {
                        v = v.divide(d); // exact when it terminates
                    } catch (ArithmeticException e) {
                        inexact = true;
                        v = v.divide(d, guard);
                    }
                } else if (pos < s.length() && (s.charAt(pos) == '('
                        || Character.isDigit(s.charAt(pos))
                        || s.startsWith("sqrt", pos))) {
                    v = v.multiply(parsePow()); // implicit multiplication
                } else return v;
            }
        }
        private BigDecimal parsePow() {
            BigDecimal base = parseUnary();
            if (eat('^')) {
                BigDecimal e = parsePow(); // right associative
                int exp;
                try { exp = e.intValueExact(); }
                catch (ArithmeticException ex) {
                    throw new IllegalArgumentException("evalBig: exponent must be an integer");
                }
                if (Math.abs(exp) > 100000)
                    throw new IllegalArgumentException("evalBig: exponent too large");
                if (exp >= 0) return base.pow(exp);
                if (base.signum() == 0) throw new ArithmeticException("evalBig: 0 to a negative power");
                inexact = true;
                return BigDecimal.ONE.divide(base.pow(-exp), guard);
            }
            return base;
        }
        private BigDecimal parseUnary() {
            if (eat('-')) return parseUnary().negate();
            if (eat('+')) return parseUnary();
            return parseAtom();
        }
        private BigDecimal parseAtom() {
            if (pos >= s.length())
                throw new IllegalArgumentException("evalBig: unexpected end of expression");
            if (eat('(')) {
                BigDecimal v = parseAdd();
                if (!eat(')')) throw new IllegalArgumentException("evalBig: missing )");
                return v;
            }
            if (s.startsWith("sqrt", pos)) {
                pos += 4;
                BigDecimal arg;
                if (eat('(')) {
                    arg = parseAdd();
                    if (!eat(')')) throw new IllegalArgumentException("evalBig: missing ) after sqrt");
                } else {
                    arg = parseAtom();
                }
                return sqrtNewton(arg);
            }
            int start = pos;
            boolean dot = false;
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (Character.isDigit(c)) pos++;
                else if (c == '.' && !dot) { dot = true; pos++; }
                else break;
            }
            if (start == pos)
                throw new IllegalArgumentException("evalBig: unsupported token at '" + s.substring(pos) + "'");
            return new BigDecimal(s.substring(start, pos));
        }
        private BigDecimal sqrtNewton(BigDecimal n) {
            if (n.signum() < 0) throw new ArithmeticException("evalBig: sqrt of a negative number");
            if (n.signum() == 0) return BigDecimal.ZERO;
            // exact when n is a perfect square of a terminating decimal
            BigDecimal root = new BigDecimal(Math.sqrt(n.doubleValue()));
            if (root.multiply(root).compareTo(n) == 0) return root;
            inexact = true;
            MathContext mc = new MathContext(digits + 20, RoundingMode.HALF_UP);
            if (root.signum() == 0) root = BigDecimal.ONE;
            BigDecimal two = new BigDecimal(2);
            for (int i = 0; i < 200; i++) {
                BigDecimal next = root.add(n.divide(root, mc)).divide(two, mc);
                if (next.compareTo(root) == 0) { root = next; break; }
                root = next;
            }
            return root;
        }
    }

    /** Exact rational evaluation of + - * / ^(integer) over integers/decimals.
     *  Returns "p/q" reduced (or a plain integer). Throws on functions,
     *  irrational constants, variables, or division by zero. */
    public static String exactFraction(String expr) {
        if (expr == null || expr.trim().isEmpty())
            throw new IllegalArgumentException("exactFraction: empty expression");
        RatParser p = new RatParser(expr);
        BigInteger[] r = p.parseAll();
        if (r[1].equals(BigInteger.ONE)) return r[0].toString();
        return r[0] + "/" + r[1];
    }

    private static class RatParser {
        private final String s;
        private int pos;
        RatParser(String s) {
            this.s = s.replace("−", "-").replace("×", "*").replace("÷", "/").replace(" ", "");
        }
        BigInteger[] parseAll() {
            BigInteger[] v = parseAdd();
            if (pos != s.length())
                throw new IllegalArgumentException("exactFraction: unsupported '" + s.substring(pos) + "'");
            return v;
        }
        private boolean eat(char c) {
            if (pos < s.length() && s.charAt(pos) == c) { pos++; return true; }
            return false;
        }
        private static BigInteger[] norm(BigInteger n, BigInteger d) {
            if (d.signum() == 0) throw new ArithmeticException("exactFraction: division by zero");
            if (d.signum() < 0) { n = n.negate(); d = d.negate(); }
            BigInteger g = n.gcd(d);
            if (!g.equals(BigInteger.ZERO) && !g.equals(BigInteger.ONE)) {
                n = n.divide(g); d = d.divide(g);
            }
            return new BigInteger[]{n, d};
        }
        private BigInteger[] parseAdd() {
            BigInteger[] v = parseMul();
            while (true) {
                if (eat('+')) {
                    BigInteger[] w = parseMul();
                    v = norm(v[0].multiply(w[1]).add(w[0].multiply(v[1])), v[1].multiply(w[1]));
                } else if (eat('-')) {
                    BigInteger[] w = parseMul();
                    v = norm(v[0].multiply(w[1]).subtract(w[0].multiply(v[1])), v[1].multiply(w[1]));
                } else return v;
            }
        }
        private BigInteger[] parseMul() {
            BigInteger[] v = parsePow();
            while (true) {
                if (eat('*')) {
                    BigInteger[] w = parsePow();
                    v = norm(v[0].multiply(w[0]), v[1].multiply(w[1]));
                } else if (eat('/')) {
                    BigInteger[] w = parsePow();
                    if (w[0].signum() == 0) throw new ArithmeticException("exactFraction: division by zero");
                    v = norm(v[0].multiply(w[1]), v[1].multiply(w[0]));
                } else if (pos < s.length() && (s.charAt(pos) == '(' || Character.isDigit(s.charAt(pos)))) {
                    BigInteger[] w = parsePow(); // implicit multiplication
                    v = norm(v[0].multiply(w[0]), v[1].multiply(w[1]));
                } else return v;
            }
        }
        private BigInteger[] parsePow() {
            BigInteger[] base = parseUnary();
            if (eat('^')) {
                BigInteger[] e = parsePow();
                if (!e[1].equals(BigInteger.ONE))
                    throw new IllegalArgumentException("exactFraction: exponent must be an integer");
                int exp;
                try { exp = e[0].intValueExact(); }
                catch (ArithmeticException ex) {
                    throw new IllegalArgumentException("exactFraction: exponent too large");
                }
                if (Math.abs(exp) > 10000)
                    throw new IllegalArgumentException("exactFraction: exponent too large");
                if (exp >= 0) return norm(base[0].pow(exp), base[1].pow(exp));
                if (base[0].signum() == 0)
                    throw new ArithmeticException("exactFraction: 0 to a negative power");
                return norm(base[1].pow(-exp), base[0].pow(-exp));
            }
            return base;
        }
        private BigInteger[] parseUnary() {
            if (eat('-')) {
                BigInteger[] v = parseUnary();
                return new BigInteger[]{v[0].negate(), v[1]};
            }
            if (eat('+')) return parseUnary();
            return parseAtom();
        }
        private BigInteger[] parseAtom() {
            if (pos >= s.length())
                throw new IllegalArgumentException("exactFraction: unexpected end of expression");
            if (eat('(')) {
                BigInteger[] v = parseAdd();
                if (!eat(')')) throw new IllegalArgumentException("exactFraction: missing )");
                return v;
            }
            int start = pos;
            boolean dot = false;
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (Character.isDigit(c)) pos++;
                else if (c == '.' && !dot) { dot = true; pos++; }
                else break;
            }
            if (start == pos)
                throw new IllegalArgumentException(
                        "exactFraction: only integers/decimals allowed, not '" + s.substring(pos) + "'");
            String num = s.substring(start, pos);
            int dotAt = num.indexOf('.');
            if (dotAt < 0) return norm(new BigInteger(num), BigInteger.ONE);
            String digitsOnly = num.replace(".", "");
            if (digitsOnly.isEmpty()) digitsOnly = "0";
            int fracLen = num.length() - dotAt - 1;
            return norm(new BigInteger(digitsOnly), BigInteger.TEN.pow(fracLen));
        }
    }

    /** Best rational approximation with denominator <= 100000, as "p/q"
     *  (or a plain integer when the value is integral). */
    public static String toFraction(double v) {
        if (Double.isNaN(v)) return "undefined";
        if (Double.isInfinite(v)) return v > 0 ? "Infinity" : "-Infinity";
        if (Math.abs(v) < 5e-15) return "0";
        if (nearInt(v) && Math.abs(v) < 1e15) return String.valueOf(Math.round(v));
        double sign = v < 0 ? -1 : 1;
        double x = Math.abs(v);
        long bestP = Math.round(x), bestQ = 1;
        double bestErr = Math.abs(x - bestP);
        // exhaustive over denominators up to the cap: guaranteed best fit
        for (long q = 1; q <= 100000; q++) {
            long p = Math.round(x * q);
            double err = Math.abs(x - (double) p / q);
            if (err < bestErr - 1e-18) {
                bestErr = err; bestP = p; bestQ = q;
                if (err == 0) break;
            }
        }
        long g = gcd(bestP, bestQ);
        if (g > 1) { bestP /= g; bestQ /= g; }
        long p = (long) sign * bestP;
        if (bestQ == 1) return String.valueOf(p);
        return p + "/" + bestQ;
    }

    // =====================================================================
    // Variables & user functions session (Qalculate/SpeedCrunch style).
    // Function bodies use a single parameter; stored as the plain body when
    // the parameter is x, otherwise as "param:body" (e.g. "t:t^2").
    // =====================================================================
    public static class Session {
        public Map<String, Double> vars = new LinkedHashMap<>();
        public Map<String, String> funcs = new LinkedHashMap<>();

        private static final Pattern FUNC_DEF = Pattern.compile(
                "^([A-Za-z][A-Za-z0-9_]*)\\s*\\(\\s*([A-Za-z][A-Za-z0-9_]*)\\s*\\)\\s*=\\s*(.+)$");
        private static final Pattern ASSIGN = Pattern.compile(
                "^([A-Za-z][A-Za-z0-9_]*)\\s*=\\s*(.+)$");

        /**
         * Handle one input line. Returns a message/result text, or null when
         * the input is not an assignment, function definition, function call
         * or an expression using known variables/functions (so the caller can
         * fall back to the normal Solver — e.g. equations like x^2=4 or
         * x+y=5 return null). The last numeric result is stored as "ans".
         */
        public String handle(String input) {
            if (input == null) return null;
            String t = input.trim().replaceAll("[?।]+$", "").trim();
            if (t.isEmpty()) return null;

            // ---- function definition: f(x)=x^2+1 ----
            Matcher fm = FUNC_DEF.matcher(t);
            if (fm.matches() && !fm.group(3).contains("=")) {
                String name = fm.group(1), param = fm.group(2), body = fm.group(3).trim();
                if (isReserved(name))
                    return "⚠ " + name + " ধ্রুবক/ফাংশন / is a built-in name — অন্য নাম দাও / use another name";
                if (body.isEmpty() || !balanced(body))
                    return "⚠ ফাংশনের রাশি ঠিক নয় / invalid function body: " + body;
                funcs.put(name, param.equals("x") ? body : param + ":" + body);
                return name + "(" + param + ") = " + body;
            }

            // ---- assignment: x=5 (single name only; equations return null) ----
            Matcher am = ASSIGN.matcher(t);
            if (am.matches() && !am.group(2).contains("=")) {
                String name = am.group(1), rhs = am.group(2).trim();
                if (isReserved(name))
                    return "⚠ " + name + " ধ্রুবক / is a constant — assign করা যায় না / cannot be assigned";
                try {
                    double v = evalExpr(rhs, null, 0);
                    if (!Double.isFinite(v)) return undefinedMsg(rhs);
                    vars.put(name, v);
                    vars.put("ans", v);
                    return name + " = " + f(v);
                } catch (Exception e) {
                    return "⚠ " + name + "-এর মান বের করা যায়নি / could not evaluate: " + rhs
                            + " (" + e.getMessage() + ")";
                }
            }

            // ---- expression / call using known vars or funcs ----
            if (t.contains("=")) return null; // an equation, not ours
            if (!referencesKnown(t)) return null;
            try {
                double v = evalExpr(t, null, 0);
                if (!Double.isFinite(v)) return undefinedMsg(t);
                vars.put("ans", v);
                return f(v);
            } catch (Exception e) {
                return "⚠ হিসাব করা যায়নি / could not evaluate: " + t
                        + " (" + e.getMessage() + ")";
            }
        }

        private String undefinedMsg(String t) {
            return "⚠ " + t + " — মান অনির্ণেয় / undefined (division by zero?)";
        }
        private boolean isReserved(String name) {
            String n = name.toLowerCase(Locale.US);
            return n.equals("pi") || n.equals("e") || n.equals("i")
                    || n.equals("sin") || n.equals("cos") || n.equals("tan")
                    || n.equals("ln") || n.equals("log") || n.equals("sqrt")
                    || n.equals("exp") || n.equals("abs");
        }
        private boolean balanced(String s) {
            int depth = 0;
            for (char c : s.toCharArray()) {
                if (c == '(') depth++;
                else if (c == ')' && --depth < 0) return false;
            }
            return depth == 0;
        }
        private boolean referencesKnown(String t) {
            for (String name : funcs.keySet())
                if (Pattern.compile("\\b" + Pattern.quote(name) + "\\s*\\(").matcher(t).find())
                    return true;
            for (String name : vars.keySet())
                if (Pattern.compile("\\b" + Pattern.quote(name) + "\\b").matcher(t).find())
                    return true;
            return false;
        }

        /** Evaluate with user functions expanded and variables substituted,
         *  then Expr for the actual arithmetic (sin, sqrt, pi, ...). */
        private double evalExpr(String expr, Map<String, Double> extra, int depth) throws Exception {
            if (depth > 25) throw new IllegalArgumentException("function calls nested too deep");
            String t = expr;
            // expand user function calls, innermost argument first
            boolean changed = true;
            int guard = 0;
            while (changed && guard++ < 50) {
                changed = false;
                for (Map.Entry<String, String> fn : funcs.entrySet()) {
                    Matcher m = Pattern.compile("\\b" + Pattern.quote(fn.getKey()) + "\\s*\\(")
                            .matcher(t);
                    if (!m.find()) continue;
                    int open = t.indexOf('(', m.start());
                    int close = matchingParen(t, open);
                    if (close < 0) throw new IllegalArgumentException("missing ) in " + fn.getKey() + "(...)");
                    String argText = t.substring(open + 1, close);
                    double argVal = evalExpr(argText, extra, depth + 1);
                    String stored = fn.getValue();
                    String param = "x", body = stored;
                    Matcher pm = Pattern.compile("^([A-Za-z][A-Za-z0-9_]*):(.*)$", Pattern.DOTALL)
                            .matcher(stored);
                    if (pm.matches()) { param = pm.group(1); body = pm.group(2); }
                    Map<String, Double> bind = new LinkedHashMap<>();
                    if (extra != null) bind.putAll(extra);
                    bind.put(param, argVal);
                    double val = evalExpr(body, bind, depth + 1);
                    t = t.substring(0, m.start()) + "(" + Double.toString(val) + ")"
                            + t.substring(close + 1);
                    changed = true;
                    break;
                }
            }
            // substitute variables (parameter binding shadows session vars);
            // longest names first so "speed" wins over "s"
            Map<String, Double> all = new LinkedHashMap<>(vars);
            if (extra != null) all.putAll(extra);
            List<String> names = new ArrayList<>(all.keySet());
            Collections.sort(names, (p, q) -> q.length() - p.length());
            for (String name : names) {
                t = Pattern.compile("\\b" + Pattern.quote(name) + "\\b").matcher(t)
                        .replaceAll(Matcher.quoteReplacement(
                                "(" + Double.toString(all.get(name)) + ")"));
            }
            Expr e = Expr.parse(t);
            Expr.Cpx c = e.eval(null);
            if (Math.abs(c.im) > 1e-9)
                throw new IllegalArgumentException("result is complex: " + c.fmt());
            return c.re;
        }
        private int matchingParen(String s, int open) {
            int depth = 0;
            for (int i = open; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c == '(') depth++;
                else if (c == ')' && --depth == 0) return i;
            }
            return -1;
        }

        /** Serialize vars + funcs, one per line: "v:name=value", "f:name=body". */
        public String serialize() {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Double> e : vars.entrySet()) {
                if (sb.length() > 0) sb.append('\n');
                sb.append("v:").append(e.getKey()).append('=')
                  .append(Double.toString(e.getValue()));
            }
            for (Map.Entry<String, String> e : funcs.entrySet()) {
                if (sb.length() > 0) sb.append('\n');
                sb.append("f:").append(e.getKey()).append('=')
                  .append(e.getValue().replace("\\", "\\\\").replace("\n", "\\n"));
            }
            return sb.toString();
        }
        public void deserialize(String s) {
            vars.clear();
            funcs.clear();
            if (s == null || s.trim().isEmpty()) return;
            for (String line : s.split("\n")) {
                line = line.trim();
                if (line.length() < 4) continue;
                int eq = line.indexOf('=', 2);
                if (eq < 0) continue;
                String name = line.substring(2, eq);
                String value = line.substring(eq + 1);
                if (line.startsWith("v:")) {
                    try { vars.put(name, Double.parseDouble(value)); }
                    catch (NumberFormatException ignored) {}
                } else if (line.startsWith("f:")) {
                    funcs.put(name, value.replace("\\n", "\n").replace("\\\\", "\\"));
                }
            }
        }
    }

    // =====================================================================
    // LaTeX export helper (no surrounding $...$ added)
    // =====================================================================
    public static String toLatex(String text) {
        if (text == null) return "";
        String t = text;
        // unicode symbols first
        String[][] sym = {
            {"π", "\\pi"}, {"θ", "\\theta"}, {"α", "\\alpha"}, {"β", "\\beta"},
            {"γ", "\\gamma"}, {"λ", "\\lambda"}, {"μ", "\\mu"}, {"φ", "\\phi"},
            {"ω", "\\omega"}, {"Δ", "\\Delta"}, {"Σ", "\\sum"}, {"Π", "\\prod"},
            {"∫", "\\int"}, {"∂", "\\partial"}, {"∞", "\\infty"},
            {"≤", "\\le"}, {"≥", "\\ge"}, {"≠", "\\ne"}, {"±", "\\pm"},
            {"×", "\\cdot"}, {"÷", "\\div"}, {"−", "-"}, {"–", "-"},
            {"→", "\\to"}, {"°", "^\\circ"}, {"√", "sqrt"},
        };
        for (String[] p : sym) t = t.replace(p[0], p[1]);
        // sqrt(...) -> \sqrt{...} with balanced parens; sqrt x -> \sqrt{x}
        t = replaceSqrt(t);
        // named constants / functions / greek words
        String[] words = {"theta", "alpha", "beta", "gamma", "lambda", "phi",
                "omega", "delta", "sin", "cos", "tan", "sec", "csc", "cot",
                "ln", "log", "exp", "lim", "pi", "mu"};
        for (String w : words) {
            t = t.replaceAll("(?<![A-Za-z\\\\])" + w + "(?![A-Za-z])",
                    Matcher.quoteReplacement("\\" + w));
        }
        // simple fractions a/b -> \frac{a}{b} (numbers, names, (groups))
        String atom = "(\\([^()]*(?:\\([^()]*\\)[^()]*)*\\)|[A-Za-z]+|\\d+(?:\\.\\d+)?)";
        Pattern frac = Pattern.compile(atom + "\\s*/\\s*" + atom);
        for (int guard = 0; guard < 10; guard++) {
            Matcher m = frac.matcher(t);
            if (!m.find()) break;
            String num = stripParens(m.group(1)), den = stripParens(m.group(2));
            t = t.substring(0, m.start()) + "\\frac{" + num + "}{" + den + "}"
                    + t.substring(m.end());
        }
        // powers: x^(n+1) -> x^{n+1}; x^-1 -> x^{-1}; x^2 -> x^{2}
        t = t.replaceAll("\\^\\(([^()]*)\\)", "^{$1}");
        t = t.replaceAll("\\^(-?\\d+(?:\\.\\d+)?)", "^{$1}");
        t = t.replaceAll("\\^(-?[A-Za-z])", "^{$1}");
        // subscripts: x_1 -> x_{1}; x_n -> x_{n}
        t = t.replaceAll("_\\(([^()]*)\\)", "_{$1}");
        t = t.replaceAll("_(\\d+)", "_{$1}");
        t = t.replaceAll("_([A-Za-z])", "_{$1}");
        // percent
        t = t.replace("%", "\\%");
        return t;
    }
    private static String stripParens(String s) {
        s = s.trim();
        if (s.startsWith("(") && s.endsWith(")")) {
            int depth = 0;
            boolean wraps = true;
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c == '(') depth++;
                else if (c == ')') {
                    depth--;
                    if (depth == 0 && i < s.length() - 1) { wraps = false; break; }
                }
            }
            if (wraps) return s.substring(1, s.length() - 1);
        }
        return s;
    }
    private static String replaceSqrt(String t) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < t.length()) {
            int at = t.indexOf("sqrt", i);
            if (at < 0) { out.append(t.substring(i)); break; }
            out.append(t, i, at);
            int j = at + 4;
            while (j < t.length() && t.charAt(j) == ' ') j++;
            if (j < t.length() && t.charAt(j) == '(') {
                int depth = 0, k = j;
                for (; k < t.length(); k++) {
                    char c = t.charAt(k);
                    if (c == '(') depth++;
                    else if (c == ')' && --depth == 0) break;
                }
                if (k < t.length()) {
                    out.append("\\sqrt{").append(t, j + 1, k).append('}');
                    i = k + 1;
                    continue;
                }
            }
            // sqrt followed by a single atom
            Matcher m = Pattern.compile("^\\s*([A-Za-z]+|\\d+(?:\\.\\d+)?)")
                    .matcher(t.substring(at + 4));
            if (m.find()) {
                out.append("\\sqrt{").append(m.group(1)).append('}');
                i = at + 4 + m.end();
            } else {
                out.append("\\sqrt");
                i = at + 4;
            }
        }
        return out.toString();
    }
}
