package com.shahriar.mathbolt;

import java.util.ArrayList;
import java.util.List;

/**
 * HSC + BUET admission formula library.
 * Pure Java (no Android imports), Java 8 compatible.
 *
 * Each item carries:
 *   chapter - localized chapter name (Bengali script when bn, else English)
 *   title   - localized short title
 *   formula - symbolic formula text (Unicode math symbols)
 *   insert  - a ready-to-solve example input the app solver can parse;
 *             tapping an item inserts this text into the solver input.
 */
public class Formulas {

    public static class Item {
        public String chapter;
        public String title;
        public String formula;
        public String insert;
        public String vars;

        public Item(String c, String t, String f, String i) {
            this(c, t, f, "", i);
        }

        public Item(String c, String t, String f, String v, String i) {
            this.chapter = c;
            this.title = t;
            this.formula = f;
            this.vars = v;
            this.insert = i;
        }
    }

    /** Helper: pick localized chapter/title, keep formula + insert as-is. */
    private static void a(List<Item> l, boolean bn,
                          String chBn, String chEn,
                          String tBn, String tEn,
                          String formula, String insert) {
        l.add(new Item(bn ? chBn : chEn, bn ? tBn : tEn, formula, insert));
    }

    /** Helper with variable meanings (vars). */
    private static void a(List<Item> l, boolean bn,
                          String chBn, String chEn,
                          String tBn, String tEn,
                          String formula, String vars, String insert) {
        l.add(new Item(bn ? chBn : chEn, bn ? tBn : tEn, formula, vars, insert));
    }

    public static List<Item> all(boolean bn) {
        List<Item> l = new ArrayList<Item>();

        // ================= Algebra =================
        String cBn = "বীজগণিত", cEn = "Algebra";
        a(l, bn, cBn, cEn, "দ্বিঘাত সমীকরণের সূত্র", "Quadratic formula",
                "ax² + bx + c = 0  ⇒  x = [−b ± √(b² − 4ac)] / (2a)",
                "solve x^2-5x+6=0");
        a(l, bn, cBn, cEn, "নিশ্চায়ক ও মূলের প্রকৃতি", "Discriminant & nature of roots",
                "D = b² − 4ac;  D > 0: দুটি বাস্তব ও অসমান মূল;  D = 0: বাস্তব ও সমান মূল;  D < 0: জটিল মূল (conjugate pair)",
                "solve x^2+2x+5=0");
        a(l, bn, cBn, cEn, "মূলদ্বয়ের যোগফল ও গুণফল", "Sum & product of roots",
                "α + β = −b/a,   αβ = c/a;   সমীকরণ: x² − (α+β)x + αβ = 0",
                "solve 2x^2-7x+3=0");
        a(l, bn, cBn, cEn, "ঘন সমীকরণের মূলসমূহ", "Cubic roots (Vieta)",
                "ax³+bx²+cx+d=0:  α+β+γ = −b/a,  αβ+βγ+γα = c/a,  αβγ = −d/a",
                "solve x^3-6x^2+11x-6=0");
        a(l, bn, cBn, cEn, "AM–GM অসমতা", "AM–GM inequality",
                "(x₁+x₂+…+xₙ)/n ≥ (x₁x₂…xₙ)^(1/n)  (xᵢ ≥ 0);  QM ≥ AM ≥ GM ≥ HM",
                "2*sqrt(4)");
        a(l, bn, cBn, cEn, "দ্বিপদী উপপাদ্য", "Binomial theorem",
                "(x+y)ⁿ = Σₖ₌₀ⁿ ⁿCₖ xⁿ⁻ᵏ yᵏ;   (1+x)ⁿ = 1 + nx + n(n−1)/2! x² + …  (|x|<1, যেকোনো n)",
                "expand (x+2)^5");
        a(l, bn, cBn, cEn, "দ্বিপদী বিস্তৃতির সাধারণ পদ", "Binomial general term",
                "T_{r+1} = ⁿCᵣ x^(n−r) yʳ;  মধ্যপদ: n জোড় হলে T_{n/2+1}, n বিজোড় হলে দুটি মধ্যপদ",
                "expand (1+2x)^5");
        a(l, bn, cBn, cEn, "সমান্তর ধারা (AP)", "Arithmetic progression",
                "Tₙ = a + (n−1)d;   Sₙ = n/2 · [2a + (n−1)d] = n/2 · (a + Tₙ)",
                "AP a=3 d=4 n=10 sum");
        a(l, bn, cBn, cEn, "গুণোত্তর ধারা (GP)", "Geometric progression",
                "Tₙ = arⁿ⁻¹;   Sₙ = a(rⁿ−1)/(r−1) (r≠1);   S∞ = a/(1−r)  (|r|<1)",
                "GP a=2 r=3 n=6 sum");
        a(l, bn, cBn, cEn, "লগারিদমের সূত্রাবলি", "Logarithm laws",
                "logₐ(xy)=logₐx+logₐy;  logₐ(x/y)=logₐx−logₐy;  logₐ(xⁿ)=n·logₐx;  logₐa=1;  logₐ1=0",
                "log_2(32)");
        a(l, bn, cBn, cEn, "ভিত্তি পরিবর্তন", "Change of base",
                "logₐx = ln x / ln a = log₁₀x / log₁₀a;   logₐb · log_b a = 1;   a^(logₐx) = x",
                "log_2(64)");
        a(l, bn, cBn, cEn, "সূচকের সূত্রাবলি", "Index / exponent laws",
                "aᵐ·aⁿ=aᵐ⁺ⁿ;  aᵐ/aⁿ=aᵐ⁻ⁿ;  (aᵐ)ⁿ=aᵐⁿ;  a⁰=1;  a⁻ⁿ=1/aⁿ;  a^(m/n)=ⁿ√(aᵐ)",
                "2^10*2^5");
        a(l, bn, cBn, cEn, "আংশিক ভগ্নাংশের আকার", "Partial fractions form",
                "P(x)/[(x−a)(x−b)] = A/(x−a) + B/(x−b);   P(x)/(x−a)² = A/(x−a) + B/(x−a)²;\nP(x)/[(x−a)(x²+bx+c)] = A/(x−a) + (Bx+C)/(x²+bx+c)",
                "factor x^2+x-2");
        a(l, bn, cBn, cEn, "জটিল সংখ্যা: মডুলাস ও আর্গুমেন্ট", "Complex modulus & argument",
                "z = x + iy;  |z| = √(x²+y²);  arg z = θ, tan θ = y/x (চতুর্ভাগ অনুযায়ী);\nz = r(cos θ + i sin θ) = r·e^(iθ);  z·z̄ = |z|²",
                "abs(3+4i)");
        a(l, bn, cBn, cEn, "ডি ময়ভারের উপপাদ্য", "De Moivre's theorem",
                "(cos θ + i sin θ)ⁿ = cos nθ + i sin nθ;   z^(1/n) এর nটি মান: r^(1/n)·e^[i(θ+2kπ)/n], k=0,…,n−1",
                "(1+i)^8");
        a(l, bn, cBn, cEn, "এককের ঘনমূল", "Cube roots of unity",
                "1, ω, ω²;  ω = (−1+i√3)/2;  1+ω+ω² = 0;  ω³ = 1;  ω² = ω̄",
                "solve x^3-1=0");
        a(l, bn, cBn, cEn, "পর্যায়ক্রম (Permutation)", "Permutation",
                "ⁿPᵣ = n!/(n−r)!;   বৃত্তীয় বিন্যাস = (n−1)!;   পুনরাবৃত্তিসহ: n!/(p!q!r!…)",
                "10P3");
        a(l, bn, cBn, cEn, "সমাবেশ (Combination)", "Combination",
                "ⁿCᵣ = n!/[r!(n−r)!];   ⁿCᵣ = ⁿC_{n−r};   ⁿCᵣ + ⁿC_{r−1} = ⁿ⁺¹Cᵣ",
                "10C3");
        a(l, bn, cBn, cEn, "সম্ভাবনার মৌলিক সূত্র", "Probability basics",
                "P(A∪B) = P(A)+P(B)−P(A∩B);  P(A|B) = P(A∩B)/P(B);\nস্বাধীন হলে P(A∩B) = P(A)·P(B);  P(A′) = 1 − P(A)",
                "probability favourable=6 total=36");
        a(l, bn, cBn, cEn, "বেজের উপপাদ্য", "Bayes' theorem",
                "P(Aᵢ|B) = P(B|Aᵢ)·P(Aᵢ) / Σⱼ P(B|Aⱼ)·P(Aⱼ)",
                "Bayes P(A)=0.3 P(B|A)=0.9 P(B)=0.5");
        a(l, bn, cBn, cEn, "দ্বিপদী বিন্যাস", "Binomial distribution",
                "P(X=r) = ⁿCᵣ pʳ qⁿ⁻ʳ (q=1−p);   গড় = np;   ভেদাঙ্ক = npq",
                "binomial n=10 p=0.5 P(X=5)");
        a(l, bn, cBn, cEn, "পয়সন বিন্যাস", "Poisson distribution",
                "P(X=r) = e^(−λ) λʳ / r!;   গড় = ভেদাঙ্ক = λ",
                "Poisson lambda=3 P(X=2)");
        a(l, bn, cBn, cEn, "পরম মানের অসমতা", "Modulus inequalities",
                "|x| < a ⇔ −a < x < a;   |x| > a ⇔ x > a অথবা x < −a  (a>0);\n|x+y| ≤ |x|+|y|",
                "solve |2x-3|<5");

        // ================= Trigonometry =================
        cBn = "ত্রিকোণমিতি"; cEn = "Trigonometry";
        a(l, bn, cBn, cEn, "মৌলিক অভেদ", "Fundamental identities",
                "sin²θ + cos²θ = 1;   1 + tan²θ = sec²θ;   1 + cot²θ = cosec²θ",
                "sin^2(30)+cos^2(30)");
        a(l, bn, cBn, cEn, "যৌগিক কোণের সূত্র", "Compound angle formulas",
                "sin(A±B) = sinA cosB ± cosA sinB\ncos(A±B) = cosA cosB ∓ sinA sinB\ntan(A±B) = (tanA ± tanB)/(1 ∓ tanA tanB)",
                "sin(75*pi/180)");
        a(l, bn, cBn, cEn, "দ্বিগুণ কোণের সূত্র", "Double angle formulas",
                "sin2θ = 2 sinθ cosθ = 2tanθ/(1+tan²θ)\ncos2θ = cos²θ−sin²θ = 2cos²θ−1 = 1−2sin²θ = (1−tan²θ)/(1+tan²θ)\ntan2θ = 2tanθ/(1−tan²θ)",
                "cos(30*pi/180)");
        a(l, bn, cBn, cEn, "অর্ধ কোণের সূত্র", "Half angle formulas",
                "sin(θ/2) = ±√[(1−cosθ)/2];   cos(θ/2) = ±√[(1+cosθ)/2];\ntan(θ/2) = sinθ/(1+cosθ) = (1−cosθ)/sinθ",
                "sin(15*pi/180)");
        a(l, bn, cBn, cEn, "ত্রিগুণ কোণের সূত্র", "Triple angle formulas",
                "sin3θ = 3sinθ − 4sin³θ;   cos3θ = 4cos³θ − 3cosθ;\ntan3θ = (3tanθ − tan³θ)/(1 − 3tan²θ)",
                "sin(30*pi/180)");
        a(l, bn, cBn, cEn, "যোগফল থেকে গুণফল", "Sum to product",
                "sinC + sinD = 2 sin[(C+D)/2] cos[(C−D)/2]\nsinC − sinD = 2 cos[(C+D)/2] sin[(C−D)/2]\ncosC + cosD = 2 cos[(C+D)/2] cos[(C−D)/2]\ncosC − cosD = −2 sin[(C+D)/2] sin[(C−D)/2]",
                "sin(75*pi/180)+sin(15*pi/180)");
        a(l, bn, cBn, cEn, "গুণফল থেকে যোগফল", "Product to sum",
                "2 sinA cosB = sin(A+B) + sin(A−B)\n2 cosA sinB = sin(A+B) − sin(A−B)\n2 cosA cosB = cos(A+B) + cos(A−B)\n2 sinA sinB = cos(A−B) − cos(A+B)",
                "2*sin(50*pi/180)*cos(10*pi/180)");
        a(l, bn, cBn, cEn, "সাইন সূত্র", "Sine rule",
                "a/sinA = b/sinB = c/sinC = 2R  (R = পরিবৃত্তের ব্যাসার্ধ)",
                "asin(7*sin(30*pi/180)/5)*180/pi");
        a(l, bn, cBn, cEn, "কোসাইন সূত্র", "Cosine rule",
                "c² = a² + b² − 2ab cosC;   cosC = (a²+b²−c²)/(2ab)",
                "acos((5^2+6^2-7^2)/(2*5*6))");
        a(l, bn, cBn, cEn, "ত্রিভুজের ক্ষেত্রফল", "Area of triangle",
                "Δ = ½ab sinC = abc/(4R) = r·s = √[s(s−a)(s−b)(s−c)],  s = (a+b+c)/2",
                "sqrt(9*4*3*2)");
        a(l, bn, cBn, cEn, "বিপরীত ত্রিকোণমিতিক অভেদ", "Inverse trig identities",
                "sin⁻¹x + cos⁻¹x = π/2;   tan⁻¹x + cot⁻¹x = π/2;\ntan⁻¹x ± tan⁻¹y = tan⁻¹[(x±y)/(1∓xy)]  (প্রধান মান সতর্কতা);\n2tan⁻¹x = sin⁻¹[2x/(1+x²)] = cos⁻¹[(1−x²)/(1+x²)] = tan⁻¹[2x/(1−x²)]",
                "atan(1)+atan(2)");
        a(l, bn, cBn, cEn, "সাধারণ সমাধান", "General solution",
                "sinθ = sinα ⇒ θ = nπ + (−1)ⁿα\ncosθ = cosα ⇒ θ = 2nπ ± α\ntanθ = tanα ⇒ θ = nπ + α      (n ∈ ℤ)",
                "solve sin(x)=1/2");
        a(l, bn, cBn, cEn, "উচ্চতা ও দূরত্ব", "Height & distance",
                "tan(উন্নতি কোণ) = উচ্চতা / অনুভূমিক দূরত্ব;   চাপ দৈর্ঘ্য s = rθ  (θ রেডিয়ানে)",
                "height if distance=50 angle=30 degrees");

        // ================= Calculus =================
        cBn = "ক্যালকুলাস"; cEn = "Calculus";
        a(l, bn, cBn, cEn, "প্রমিত সীমা (Limit)", "Standard limits",
                "lim(x→0) sinx/x = 1;   lim(x→0) tanx/x = 1;   lim(x→0) (1−cosx)/x² = 1/2;\nlim(x→∞) (1+1/x)ˣ = e;   lim(x→0) (eˣ−1)/x = 1;   lim(x→0) ln(1+x)/x = 1;\nlim(x→0) (aˣ−1)/x = ln a",
                "limit sin(x)/x as x->0");
        a(l, bn, cBn, cEn, "অন্তরীকরণ: বীজগাণিতিক", "Derivatives: algebraic",
                "d/dx (xⁿ) = n·xⁿ⁻¹;   d/dx (√x) = 1/(2√x);   d/dx (1/x) = −1/x²;   d/dx (c) = 0",
                "differentiate x^4-3x^2+5");
        a(l, bn, cBn, cEn, "অন্তরীকরণ: ত্রিকোণমিতিক", "Derivatives: trigonometric",
                "d/dx sinx = cosx;   d/dx cosx = −sinx;   d/dx tanx = sec²x;\nd/dx secx = secx tanx;   d/dx cosecx = −cosecx cotx;   d/dx cotx = −cosec²x",
                "differentiate sin(x)*cos(x)");
        a(l, bn, cBn, cEn, "অন্তরীকরণ: বিপরীত ত্রিকোণমিতিক", "Derivatives: inverse trig",
                "d/dx sin⁻¹x = 1/√(1−x²);   d/dx cos⁻¹x = −1/√(1−x²);\nd/dx tan⁻¹x = 1/(1+x²);   d/dx sec⁻¹x = 1/(|x|√(x²−1))",
                "differentiate atan(x^2)");
        a(l, bn, cBn, cEn, "অন্তরীকরণ: সূচকীয় ও লগ", "Derivatives: exp & log",
                "d/dx eˣ = eˣ;   d/dx aˣ = aˣ ln a;   d/dx ln x = 1/x;   d/dx log₁₀x = 1/(x ln 10)",
                "differentiate e^(2x)*ln(x)");
        a(l, bn, cBn, cEn, "গুণফল, ভাগফল ও চেইন রুল", "Product, quotient & chain rule",
                "(uv)′ = u′v + uv′;   (u/v)′ = (u′v − uv′)/v²;   d/dx f(g(x)) = f′(g(x))·g′(x)",
                "differentiate x^3*sin(x)");
        a(l, bn, cBn, cEn, "স্পর্শক ও অভিলম্ব", "Tangent & normal",
                "স্পর্শকের ঢাল m = dy/dx |₍ₓ₀,ᵧ₀₎;   স্পর্শক: y−y₀ = m(x−x₀);\nঅভিলম্ব: y−y₀ = −(1/m)(x−x₀)",
                "tangent to y=x^2 at x=3");
        a(l, bn, cBn, cEn, "সর্বোচ্চ ও সর্বনিম্ন মান", "Maxima & minima",
                "চরম বিন্দুতে f′(x)=0;   f″(x)<0 ⇒ সর্বোচ্চ;   f″(x)>0 ⇒ সর্বনিম্ন;\nf′ চিহ্ন + থেকে − হলে সর্বোচ্চ, − থেকে + হলে সর্বনিম্ন",
                "differentiate -x^2+6x-5");
        a(l, bn, cBn, cEn, "বর্ধমান/হ্রাসমান ও অবতলতা", "Increasing/decreasing & concavity",
                "f′(x)>0 ⇒ বর্ধমান;  f′(x)<0 ⇒ হ্রাসমান;\nf″(x)>0 ⇒ ঊর্ধ্বমুখী অবতল (concave up);  f″(x)<0 ⇒ নিম্নমুখী অবতল;  f″=0 ও চিহ্ন বদল ⇒ inflection",
                "differentiate x^3-3x");
        a(l, bn, cBn, cEn, "যোগজীকরণ: বীজগাণিতিক", "Integrals: algebraic",
                "∫xⁿ dx = xⁿ⁺¹/(n+1) + C (n≠−1);   ∫(1/x) dx = ln|x| + C;   ∫dx = x + C",
                "integrate x^3+2x");
        a(l, bn, cBn, cEn, "যোগজীকরণ: ত্রিকোণমিতিক", "Integrals: trigonometric",
                "∫sinx dx = −cosx + C;   ∫cosx dx = sinx + C;   ∫sec²x dx = tanx + C;\n∫cosec²x dx = −cotx + C;   ∫tanx dx = ln|secx| + C;   ∫secx dx = ln|secx+tanx| + C",
                "integrate sin(x)*cos(x)");
        a(l, bn, cBn, cEn, "যোগজীকরণ: সূচকীয় ও লগ", "Integrals: exp & log",
                "∫eˣ dx = eˣ + C;   ∫aˣ dx = aˣ/ln a + C;   ∫ln x dx = x ln x − x + C",
                "integrate x*e^x");
        a(l, bn, cBn, cEn, "যোগজীকরণ: প্রমিত আকার", "Integrals: standard forms",
                "∫dx/(a²+x²) = (1/a)tan⁻¹(x/a) + C\n∫dx/√(a²−x²) = sin⁻¹(x/a) + C\n∫dx/(x²−a²) = (1/2a) ln|(x−a)/(x+a)| + C\n∫dx/√(x²+a²) = ln|x+√(x²+a²)| + C",
                "integrate 1/(1+x^2)");
        a(l, bn, cBn, cEn, "খণ্ডায়ন দ্বারা যোগজীকরণ", "Integration by parts",
                "∫u dv = u·v − ∫v du;   u বাছাইয়ের ক্রম: ILATE\n(Inverse, Log, Algebraic, Trig, Exponential)",
                "integrate x*sin(x)");
        a(l, bn, cBn, cEn, "নির্দিষ্ট যোগজের ধর্ম", "Definite integral properties",
                "∫ₐᵇ f(x)dx = F(b)−F(a);   ∫ₐᵇ = −∫ᵦᵃ;   ∫ₐᵇ = ∫ₐᶜ + ∫ᶜᵇ;\n∫₀ᵃ f(x)dx = ∫₀ᵃ f(a−x)dx;   f জোড়: ∫₋ₐᵃ = 2∫₀ᵃ;   f বিজোড়: ∫₋ₐᵃ = 0",
                "integrate x^2 from 0 to 3");
        a(l, bn, cBn, cEn, "বক্ররেখার নিচের ক্ষেত্রফল", "Area under a curve",
                "A = ∫ₐᵇ |f(x)| dx;   দুই বক্রের মাঝে: A = ∫ₐᵇ |f(x)−g(x)| dx;\nx-অক্ষের সাপেক্ষে ঘূর্ণন আয়তন: V = π∫ₐᵇ y² dx",
                "area under y=x^2 from 0 to 2");
        a(l, bn, cBn, cEn, "অন্তরক সমীকরণ (পৃথকীকরণযোগ্য)", "Differential equation (separable)",
                "dy/dx = f(x)g(y)  ⇒  ∫dy/g(y) = ∫f(x)dx + C;\nবৃদ্ধি/ক্ষয়: dy/dt = ky  ⇒  y = y₀e^(kt)",
                "solve dy/dx=2x");

        // ================= Coordinate geometry =================
        cBn = "স্থানাঙ্ক জ্যামিতি"; cEn = "Coordinate Geometry";
        a(l, bn, cBn, cEn, "দূরত্ব ও মধ্যবিন্দু", "Distance & midpoint",
                "d = √[(x₂−x₁)² + (y₂−y₁)²];   মধ্যবিন্দু = ((x₁+x₂)/2, (y₁+y₂)/2)",
                "distance between (1,2) and (4,6)");
        a(l, bn, cBn, cEn, "বিভাজন সূত্র ও ভরকেন্দ্র", "Section formula & centroid",
                "অন্তঃবিভাজন (m:n): ((mx₂+nx₁)/(m+n), (my₂+ny₁)/(m+n));\nবহিঃবিভাজন: ((mx₂−nx₁)/(m−n), (my₂−ny₁)/(m−n));\nভরকেন্দ্র: ((x₁+x₂+x₃)/3, (y₁+y₂+y₃)/3)",
                "centroid of (0,0) (6,0) (0,6)");
        a(l, bn, cBn, cEn, "সরলরেখার সমীকরণের আকার", "Forms of a straight line",
                "y = mx + c;   y−y₁ = m(x−x₁);   x/a + y/b = 1 (ছেদক আকার);\n(y−y₁)/(y₂−y₁) = (x−x₁)/(x₂−x₁);   x cosα + y sinα = p (লম্ব আকার)",
                "line through (1,2) slope 3");
        a(l, bn, cBn, cEn, "দুই সরলরেখার মধ্যবর্তী কোণ", "Angle between two lines",
                "tan θ = |(m₁−m₂)/(1+m₁m₂)|;   সমান্তরাল: m₁=m₂;   লম্ব: m₁m₂ = −1",
                "angle between y=2x+1 and y=-x+3");
        a(l, bn, cBn, cEn, "বিন্দু থেকে রেখার লম্ব দূরত্ব", "Distance from point to line",
                "d = |ax₀ + by₀ + c| / √(a²+b²)   [রেখা: ax+by+c=0, বিন্দু (x₀,y₀)]",
                "distance from (3,4) to line 3x+4y-5=0");
        a(l, bn, cBn, cEn, "ত্রিভুজের ক্ষেত্রফল (স্থানাঙ্ক)", "Area from coordinates",
                "Δ = ½|x₁(y₂−y₃) + x₂(y₃−y₁) + x₃(y₁−y₂)|",
                "area of triangle (0,0) (4,0) (0,3)");
        a(l, bn, cBn, cEn, "বৃত্তের সমীকরণ", "Equation of a circle",
                "(x−h)² + (y−k)² = r²;   x²+y²+2gx+2fy+c=0 ⇒ কেন্দ্র (−g,−f), r = √(g²+f²−c)",
                "circle x^2+y^2-4x+6y-12=0 center radius");
        a(l, bn, cBn, cEn, "বৃত্তের স্পর্শক", "Tangent to a circle",
                "x²+y²=r² এর (x₁,y₁) বিন্দুতে স্পর্শক: xx₁ + yy₁ = r²;\nস্পর্শক দৈর্ঘ্য = √(x₁²+y₁²+2gx₁+2fy₁+c)",
                "tangent to x^2+y^2=25 at (3,4)");
        a(l, bn, cBn, cEn, "পরাবৃত্ত (Parabola)", "Parabola",
                "y² = 4ax: শীর্ষ (0,0), উপকেন্দ্র (a,0), নিয়ামক x = −a,\nনাভিলম্ব (latus rectum) = 4a, উৎকেন্দ্রিকতা e = 1;\nx² = 4ay: উপকেন্দ্র (0,a), নিয়ামক y = −a",
                "parabola y^2=12x focus");
        a(l, bn, cBn, cEn, "উপবৃত্ত (Ellipse)", "Ellipse",
                "x²/a² + y²/b² = 1 (a>b): e = √(1−b²/a²), উপকেন্দ্র (±ae, 0),\nনাভিলম্ব = 2b²/a, নিয়ামক x = ±a/e, শীর্ষ (±a,0), (0,±b)",
                "sqrt(1-9/25)");
        a(l, bn, cBn, cEn, "অধিবৃত্ত (Hyperbola)", "Hyperbola",
                "x²/a² − y²/b² = 1: e = √(1+b²/a²), উপকেন্দ্র (±ae, 0),\nনাভিলম্ব = 2b²/a, অসীমতট (asymptote) y = ±(b/a)x;\nআয়ত অধিবৃত্ত xy = c², e = √2",
                "sqrt(1+16/9)");
        a(l, bn, cBn, cEn, "কণিকের উৎকেন্দ্রিকতা", "Conic eccentricity",
                "e < 1: উপবৃত্ত;   e = 1: পরাবৃত্ত;   e > 1: অধিবৃত্ত;   e = 0: বৃত্ত;\nPS = e · (নিয়ামক থেকে লম্ব দূরত্ব)",
                "eccentricity of ellipse a=5 b=3");

        // ================= Vectors =================
        cBn = "ভেক্টর"; cEn = "Vectors";
        a(l, bn, cBn, cEn, "মান ও একক ভেক্টর", "Magnitude & unit vector",
                "|a| = √(a₁²+a₂²+a₃²);   â = a/|a|;   অবস্থান ভেক্টর r = xî + yĵ + zk̂",
                "magnitude of vector (3,4,0)");
        a(l, bn, cBn, cEn, "ডট গুণফল ও কোণ", "Dot product & angle",
                "a·b = a₁b₁+a₂b₂+a₃b₃ = |a||b|cosθ;   লম্ব হলে a·b = 0;\ncosθ = (a·b)/(|a||b|)",
                "dot product (1,2,3) (4,5,6)");
        a(l, bn, cBn, cEn, "ক্রস গুণফল", "Cross product",
                "a×b = |î ĵ k̂; a₁ a₂ a₃; b₁ b₂ b₃|;   |a×b| = |a||b|sinθ\n= সামান্তরিকের ক্ষেত্রফল;  ত্রিভুজের ক্ষেত্রফল = ½|a×b|",
                "cross product (1,0,0) (0,1,0)");
        a(l, bn, cBn, cEn, "অভিক্ষেপ (Projection)", "Projection",
                "b-এর উপর a-এর স্কেলার অভিক্ষেপ = (a·b)/|b|;\nভেক্টর অভিক্ষেপ = [(a·b)/|b|²]·b",
                "projection of (2,3) on (1,0)");
        a(l, bn, cBn, cEn, "স্কেলার ত্রিগুণফল ও আয়তন", "Scalar triple product & volume",
                "a·(b×c) = |a₁ a₂ a₃; b₁ b₂ b₃; c₁ c₂ c₃| = সমান্তর ষটতলকের আয়তন;\nএকতলীয় (coplanar) হলে = 0",
                "volume (1,0,0) (0,2,0) (0,0,3)");
        a(l, bn, cBn, cEn, "ভেক্টর আকারে সরলরেখা", "Vector equation of a line",
                "r = a + t·b  (a = একটি বিন্দুর অবস্থান ভেক্টর, b = দিক ভেক্টর);\nদুই বিন্দু দিয়ে: r = a + t(b−a)",
                "line through (1,2) direction (3,4)");

        // ================= Matrices =================
        cBn = "ম্যাট্রিক্স ও নির্ণায়ক"; cEn = "Matrices & Determinants";
        a(l, bn, cBn, cEn, "নির্ণায়ক ২×২ ও ৩×৩", "Determinant 2x2 & 3x3",
                "|a b; c d| = ad − bc;\n৩×৩: a₁(b₂c₃−b₃c₂) − a₂(b₁c₃−b₃c₁) + a₃(b₁c₂−b₂c₁)  (প্রথম সারি বরাবর বিস্তার)",
                "determinant [[2,3],[1,4]]");
        a(l, bn, cBn, cEn, "বিপরীত ম্যাট্রিক্স ২×২", "Inverse of 2x2 matrix",
                "A = [a b; c d]  ⇒  A⁻¹ = 1/(ad−bc) · [d −b; −c a]   (ad−bc ≠ 0)",
                "inverse of [[2,1],[5,3]]");
        a(l, bn, cBn, cEn, "অ্যাডজুগেট ও বিপরীত ম্যাট্রিক্স", "Adjugate & inverse",
                "A⁻¹ = adj(A)/|A|;   adj(A) = (সহগুণক ম্যাট্রিক্স)ᵀ;   A·A⁻¹ = I;\n|A| = 0 হলে A singular, বিপরীত নেই",
                "determinant [[1,2],[3,4]]");
        a(l, bn, cBn, cEn, "ক্রেমারের নিয়ম", "Cramer's rule",
                "ax+by=e, cx+dy=f:  x = |e b; f d|/|a b; c d|,  y = |a e; c f|/|a b; c d|",
                "solve 2x+3y=8, x-y=1");
        a(l, bn, cBn, cEn, "নির্ণায়কের ধর্ম", "Determinant properties",
                "|Aᵀ| = |A|;   |AB| = |A||B|;   |kA| = kⁿ|A| (n×n);   |A⁻¹| = 1/|A|;\nদুই সারি/কলাম সমান বা সমানুপাতিক হলে |A| = 0;  সারি অদলবদলে চিহ্ন বদলায়",
                "determinant [[3,0],[0,3]]");
        a(l, bn, cBn, cEn, "ম্যাট্রিক্স গুণ ও ট্রান্সপোজ", "Matrix product & transpose",
                "(AB)ᵀ = BᵀAᵀ;   (AB)⁻¹ = B⁻¹A⁻¹;   AB ≠ BA (সাধারণত);\nপ্রতিসম: Aᵀ=A;  বিপ্রতিসম: Aᵀ=−A",
                "multiply [[1,2],[3,4]] [[5,6],[7,8]]");

        // ================= Statics / dynamics (math) =================
        cBn = "স্থিতিবিদ্যা ও গতিবিদ্যা"; cEn = "Statics & Dynamics";
        a(l, bn, cBn, cEn, "বলের লব্ধি", "Resultant of forces",
                "R = √(P² + Q² + 2PQ cosα);   tanθ = Q sinα/(P + Q cosα)\n(α = P ও Q-এর মধ্যবর্তী কোণ, θ = P-এর সাথে R-এর কোণ)",
                "resultant P=3 Q=4 angle=90");
        a(l, bn, cBn, cEn, "বলের বিভাজন ও সাম্যাবস্থা", "Resolution & equilibrium",
                "Fₓ = F cosθ,  F_y = F sinθ;   সাম্যাবস্থায় ΣFₓ = 0, ΣF_y = 0, ΣM = 0",
                "10*cos(pi/6)");
        a(l, bn, cBn, cEn, "ল্যামির উপপাদ্য", "Lami's theorem",
                "P/sinα = Q/sinβ = R/sinγ  (তিন বল সাম্যাবস্থায়; α,β,γ যথাক্রমে P,Q,R-এর বিপরীত কোণ)",
                "Lami theorem P angle 120 Q angle 120 R=10");
        a(l, bn, cBn, cEn, "ঘর্ষণ", "Friction",
                "f ≤ μₛN;   সীমাস্থ ঘর্ষণ f_max = μₛN;   গতীয় ঘর্ষণ f_k = μ_k N;\ntanλ = μ (λ = ঘর্ষণ কোণ);   ঢালু তলে: mg sinθ বনাম μ mg cosθ",
                "friction mu=0.3 N=100");
        a(l, bn, cBn, cEn, "ভ্রামক (Moment)", "Moment of a force",
                "M = F × লম্ব দূরত্ব = rF sinθ;   ভেক্টর আকারে M = r × F;\nভারকেন্দ্র: x̄ = Σmᵢxᵢ/Σmᵢ,  ȳ = Σmᵢyᵢ/Σmᵢ",
                "moment F=20 distance=0.5");

        // ================= Physics: mechanics =================
        cBn = "পদার্থবিজ্ঞান: বলবিদ্যা"; cEn = "Physics: Mechanics";
        a(l, bn, cBn, cEn, "গতির সমীকরণ", "Equations of motion",
                "v = u + at;   s = ut + ½at²;   v² = u² + 2as;\nsₙ (n-তম সেকেন্ডে) = u + a(2n−1)/2",
                "u=10 a=2 t=5 v");
        a(l, bn, cBn, cEn, "মুক্ত পতন", "Free fall",
                "v = gt;   h = ½gt²;   v² = 2gh   (g ≈ 9.8 m/s², স্থির অবস্থা থেকে)",
                "u=0 a=9.8 t=3 s");
        a(l, bn, cBn, cEn, "প্রাসের গতি", "Projectile motion",
                "উড্ডয়নকাল T = 2u sinθ/g;   সর্বোচ্চ উচ্চতা H = u²sin²θ/(2g);\nপাল্লা R = u²sin2θ/g  (θ=45° হলে সর্বোচ্চ);   গতিপথ: y = x tanθ − gx²/(2u²cos²θ)",
                "projectile u=20 angle=45 range");
        a(l, bn, cBn, cEn, "নিউটনের সূত্র, ভরবেগ ও ঘাত", "Newton, momentum & impulse",
                "F = ma = Δp/Δt;   p = mv;   ঘাত J = F·Δt = Δp;\nভরবেগ সংরক্ষণ: m₁u₁+m₂u₂ = m₁v₁+m₂v₂",
                "m=5 a=4 F");
        a(l, bn, cBn, cEn, "স্থিতিস্থাপক সংঘর্ষ", "Elastic collision",
                "v₁ = [(m₁−m₂)u₁ + 2m₂u₂]/(m₁+m₂);   v₂ = [(m₂−m₁)u₂ + 2m₁u₁]/(m₁+m₂);\nপ্রত্যাবর্তন গুণাঙ্ক e = (v₂−v₁)/(u₁−u₂)",
                "collision m1=2 u1=6 m2=2 u2=0");
        a(l, bn, cBn, cEn, "বৃত্তীয় গতি", "Circular motion",
                "v = ωr;   a_c = v²/r = ω²r (কেন্দ্রমুখী);   F_c = mv²/r;\nω = 2π/T = 2πf;   ব্যাংকিং কোণ tanθ = v²/(rg)",
                "centripetal m=1 v=10 r=5");
        a(l, bn, cBn, cEn, "ঘূর্ণন গতি", "Rotational motion",
                "τ = rF sinθ = Iα;   L = Iω;   KE_rot = ½Iω²;\nI (চাকতি, কেন্দ্র) = ½MR²;  I (গোলক) = ⅖MR²;  I (দণ্ড, কেন্দ্র) = ML²/12;\nসমান্তর অক্ষ: I = I_cm + Md²",
                "torque r=0.5 F=20");
        a(l, bn, cBn, cEn, "মহাকর্ষ", "Gravitation",
                "F = Gm₁m₂/r²;   g = GM/R²;   g_h = g[R/(R+h)]²;\nগভীরতায় g_d = g(1 − d/R);   G = 6.674×10⁻¹¹ N·m²/kg²",
                "gravitation m1=5 m2=10 r=2");
        a(l, bn, cBn, cEn, "মুক্তিবেগ ও কক্ষীয় বেগ", "Escape & orbital velocity",
                "v_esc = √(2gR) = √(2GM/R) ≈ 11.2 km/s (পৃথিবী);\nv_orb = √(GM/r);   T = 2π√(r³/GM);   কেপলার: T² ∝ r³",
                "escape velocity earth");
        a(l, bn, cBn, cEn, "কাজ, শক্তি ও ক্ষমতা", "Work, energy & power",
                "W = F·s·cosθ;   KE = ½mv²;   PE = mgh;   P = W/t = F·v;\nকাজ-শক্তি উপপাদ্য: W_net = ΔKE;   দক্ষতা η = কার্যকর শক্তি/মোট শক্তি",
                "kinetic energy m=2 v=10");
        a(l, bn, cBn, cEn, "স্প্রিং ও সরল ছন্দিত গতি", "Spring & SHM",
                "F = −kx;   T = 2π√(m/k);   x = A sin(ωt+φ);   v_max = Aω;   a_max = Aω²;\nমোট শক্তি E = ½kA²;   সরল দোলক T = 2π√(L/g)",
                "pendulum L=1 period");
        a(l, bn, cBn, cEn, "তরঙ্গ", "Waves",
                "v = fλ;   y = A sin(kx − ωt);   k = 2π/λ;   ω = 2πf;\nস্থির তরঙ্গ (দুই প্রান্ত বদ্ধ): fₙ = nv/(2L);   এক প্রান্ত খোলা: fₙ = (2n−1)v/(4L)",
                "wave f=50 lambda=6.8 v");
        a(l, bn, cBn, cEn, "শব্দ: তীব্রতা ও ডপলার", "Sound: intensity & Doppler",
                "β = 10 log₁₀(I/I₀) dB,  I₀ = 10⁻¹² W/m²;\nডপলার: f′ = f·(v ± v_o)/(v ∓ v_s)  (কাছে এলে উপরের চিহ্ন);\nবীট কম্পাঙ্ক = |f₁ − f₂|",
                "10*log(1e-6/1e-12)");
        a(l, bn, cBn, cEn, "স্থিতিস্থাপকতা", "Elasticity",
                "পীড়ন = F/A;   বিকৃতি = ΔL/L;   ইয়ং গুণাঙ্ক Y = (F/A)/(ΔL/L) = FL/(A·ΔL);\nশক্তি ঘনত্ব = ½ × পীড়ন × বিকৃতি",
                "Young modulus F=100 A=0.001 L=2 dL=0.002");
        a(l, bn, cBn, cEn, "তরল: চাপ ও বার্নুলি", "Fluids: pressure & Bernoulli",
                "P = P₀ + ρgh;   প্লবতা = ρ_fluid·V·g;   ধারাবাহিকতা: A₁v₁ = A₂v₂;\nবার্নুলি: P + ½ρv² + ρgh = ধ্রুবক;   স্টোকস: F = 6πηrv",
                "pressure rho=1000 g=9.8 h=10");

        // ================= Physics: thermodynamics =================
        cBn = "পদার্থবিজ্ঞান: তাপগতিবিদ্যা"; cEn = "Physics: Thermodynamics";
        a(l, bn, cBn, cEn, "তাপ ও আপেক্ষিক তাপ", "Heat & specific heat",
                "Q = mcΔT;   গলন/বাষ্পীভবন: Q = mL;   তাপ ধারণক্ষমতা C = mc",
                "heat m=2 c=4200 dT=10");
        a(l, bn, cBn, cEn, "গ্যাসের সূত্র ও আদর্শ গ্যাস", "Gas laws & ideal gas",
                "বয়েল: PV = ধ্রুবক (T স্থির);   চার্লস: V/T = ধ্রুবক (P স্থির);\nPV = nRT;   R = 8.314 J/(mol·K);   P₁V₁/T₁ = P₂V₂/T₂",
                "ideal gas n=2 T=300 P=101325 V");
        a(l, bn, cBn, cEn, "গ্যাসের গতিতত্ত্ব", "Kinetic theory of gases",
                "P = ⅓ρc̄²;   v_rms = √(3RT/M) = √(3kT/m);\nপ্রতি অণুর গড় KE = (3/2)kT;   v_mean = √(8RT/πM);  v_mp = √(2RT/M)",
                "rms speed T=300 M=0.032");
        a(l, bn, cBn, cEn, "Cp, Cv ও মেয়ারের সূত্র", "Cp, Cv & Mayer's relation",
                "C_p − C_v = R (প্রতি মোল);   γ = C_p/C_v;\nএক-পরমাণুক: C_v=3R/2, γ=5/3;   দ্বি-পরমাণুক: C_v=5R/2, γ=7/5",
                "7/5");
        a(l, bn, cBn, cEn, "তাপগতিবিদ্যার প্রথম সূত্র", "First law of thermodynamics",
                "ΔU = Q − W  (W = গ্যাস কর্তৃক কৃতকাজ);   সমোষ্ণ: ΔU=0, Q=W;\nরুদ্ধতাপীয়: Q=0, PV^γ = ধ্রুবক, TV^(γ−1) = ধ্রুবক",
                "first law Q=500 W=200 dU");
        a(l, bn, cBn, cEn, "সমোষ্ণ ও রুদ্ধতাপীয় কাজ", "Isothermal & adiabatic work",
                "সমোষ্ণ: W = nRT ln(V₂/V₁);   রুদ্ধতাপীয়: W = (P₁V₁−P₂V₂)/(γ−1);\nসমচাপ: W = PΔV;   সমআয়তন: W = 0",
                "8.314*300*ln(2)");
        a(l, bn, cBn, cEn, "কার্নো চক্র ও দক্ষতা", "Carnot cycle & efficiency",
                "η = 1 − T_c/T_h = 1 − Q_c/Q_h  (T কেলভিনে);\nরেফ্রিজারেটর COP = T_c/(T_h−T_c);   তাপ পাম্প COP = T_h/(T_h−T_c)",
                "(1-300/600)*100");
        a(l, bn, cBn, cEn, "এনট্রপি", "Entropy",
                "ΔS = Q_rev/T;   ΔS = nR ln(V₂/V₁) (সমোষ্ণ প্রসারণ);\nবিচ্ছিন্ন ব্যবস্থায় ΔS_total ≥ 0",
                "entropy Q=600 T=300");
        a(l, bn, cBn, cEn, "বিকিরণ: স্টেফান ও ভিন", "Radiation: Stefan & Wien",
                "P = εσAT⁴;   σ = 5.67×10⁻⁸ W/(m²K⁴);   ভিন: λ_max·T = 2.898×10⁻³ m·K;\nনিউটনের শীতলীকরণ: dT/dt ∝ (T − T_পরিবেশ)",
                "Stefan radiation A=1 T=300");
        a(l, bn, cBn, cEn, "তাপীয় প্রসারণ ও পরিবহন", "Thermal expansion & conduction",
                "ΔL = αLΔT;   ΔA = βAΔT (β≈2α);   ΔV = γVΔT (γ≈3α);\nপরিবহন: Q/t = kA(T₁−T₂)/d",
                "thermal expansion alpha=1.2e-5 L=10 dT=50");

        // ================= Physics: optics =================
        cBn = "পদার্থবিজ্ঞান: আলোকবিজ্ঞান"; cEn = "Physics: Optics";
        a(l, bn, cBn, cEn, "দর্পণ ও লেন্সের সূত্র", "Mirror & lens formula",
                "1/f = 1/v + 1/u  (চিহ্ন রীতি অনুযায়ী);   বিবর্ধন m = −v/u (দর্পণ), m = v/u (লেন্স);\nদর্পণে f = R/2;   লেন্সের ক্ষমতা P = 1/f (ডায়াপ্টার, f মিটারে)",
                "lens f=10 u=-30 v");
        a(l, bn, cBn, cEn, "স্নেলের সূত্র ও পূর্ণ অভ্যন্তরীণ প্রতিফলন", "Snell's law & TIR",
                "n₁ sinθ₁ = n₂ sinθ₂;   n = c/v = বাস্তব গভীরতা/আপাত গভীরতা;\nসংকট কোণ sinθ_c = n₂/n₁  (n₁>n₂)",
                "Snell n1=1 n2=1.5 angle1=30");
        a(l, bn, cBn, cEn, "প্রিজম", "Prism",
                "ন্যূনতম বিচ্যুতিতে: n = sin[(A+δ_m)/2] / sin(A/2);\nপাতলা প্রিজমে δ ≈ (n−1)A",
                "prism n=1.5 A=60 deviation");
        a(l, bn, cBn, cEn, "লেন্স নির্মাতার সূত্র", "Lens maker's formula",
                "1/f = (n−1)[1/R₁ − 1/R₂];   সংযোগে লেন্স: 1/F = 1/f₁ + 1/f₂,  P = P₁+P₂",
                "1/((1.5-1)*(1/0.2+1/0.2))");
        a(l, bn, cBn, cEn, "ব্যতিচার (ইয়ং-এর পরীক্ষা)", "Interference (Young)",
                "ঝালর প্রস্থ β = λD/d;   উজ্জ্বল ঝালর: xₙ = nλD/d;\nঅন্ধকার ঝালর: xₙ = (n−½)λD/d;   পথ পার্থক্য = d·x/D",
                "600e-9*1/0.001");
        a(l, bn, cBn, cEn, "অপবর্তন", "Diffraction",
                "একক চিড়ে ন্যূনতম: a sinθ = nλ (n=±1,±2,…);\nকেন্দ্রীয় সর্বোচ্চের কৌণিক প্রস্থ ≈ 2λ/a;   গ্রেটিং: (a+b)sinθ = nλ",
                "asin(500e-9/1e-4)*180/pi");
        a(l, bn, cBn, cEn, "সমবর্তন", "Polarization",
                "ম্যালাসের সূত্র: I = I₀cos²θ;   ব্রুস্টারের কোণ tanθ_B = n₂/n₁;\nθ_B + প্রতিসরণ কোণ = 90°",
                "Malus I0=100 angle=60");
        a(l, bn, cBn, cEn, "অণুবীক্ষণ ও দূরবীক্ষণ যন্ত্র", "Microscope & telescope",
                "যৌগিক অণুবীক্ষণ: M ≈ (L/f_o)(D/f_e)  (D=25 cm);\nজ্যোতির্বিদ্যা দূরবীক্ষণ: M = −f_o/f_e;   নল দৈর্ঘ্য = f_o + f_e",
                "telescope fo=100 fe=5 magnification");

        // ================= Physics: electricity & magnetism =================
        cBn = "পদার্থবিজ্ঞান: তড়িৎ ও চুম্বকত্ব"; cEn = "Physics: Electricity & Magnetism";
        a(l, bn, cBn, cEn, "কুলম্বের সূত্র", "Coulomb's law",
                "F = (1/4πε₀)·q₁q₂/r²;   1/(4πε₀) ≈ 9×10⁹ N·m²/C²",
                "Coulomb q1=1e-6 q2=2e-6 r=0.1");
        a(l, bn, cBn, cEn, "তড়িৎ ক্ষেত্র ও বিভব", "Electric field & potential",
                "E = F/q = (1/4πε₀)Q/r²;   V = (1/4πε₀)Q/r;   E = −dV/dr;\nU = qV;   সুষম ক্ষেত্রে V = Ed",
                "electric field Q=1e-6 r=0.3");
        a(l, bn, cBn, cEn, "গাউসের সূত্র", "Gauss's law",
                "Φ_E = ∮E·dA = Q_enc/ε₀;\nঅসীম তার: E = λ/(2πε₀r);   অসীম পাত: E = σ/(2ε₀);   গোলক বাইরে: E = Q/(4πε₀r²)",
                "Gauss flux Q=8.85e-12");
        a(l, bn, cBn, cEn, "ধারক (Capacitor)", "Capacitor",
                "C = Q/V;   সমান্তরাল পাত: C = ε₀ε_r A/d;   শক্তি U = ½CV² = Q²/(2C);\nশ্রেণিতে 1/C = Σ1/Cᵢ;   সমান্তরালে C = ΣCᵢ",
                "1/(1/2+1/3)");
        a(l, bn, cBn, cEn, "ওহমের সূত্র ও রোধ", "Ohm's law & resistance",
                "V = IR;   R = ρL/A;   ρ_T = ρ₀[1+α(T−T₀)];   P = VI = I²R = V²/R;\nতড়িৎশক্তি W = VIt",
                "V=12 R=4 I");
        a(l, bn, cBn, cEn, "শ্রেণি ও সমান্তরাল রোধ", "Series & parallel resistors",
                "শ্রেণি: R = R₁+R₂+… (তড়িৎ একই);   সমান্তরাল: 1/R = 1/R₁+1/R₂+… (বিভব একই)",
                "resistors parallel 6 ohm 3 ohm");
        a(l, bn, cBn, cEn, "কিরশফের সূত্র", "Kirchhoff's laws",
                "সংযোগস্থলে ΣI_in = ΣI_out;   বদ্ধ লুপে ΣV = 0;\nকোষের অভ্যন্তরীণ রোধ: V = ε − Ir;   সর্বোচ্চ ক্ষমতা যখন R = r",
                "cell emf=12 r=1 R=5 current");
        a(l, bn, cBn, cEn, "হুইটস্টোন ব্রিজ ও পটেনশিওমিটার", "Wheatstone bridge & potentiometer",
                "সাম্যাবস্থায় P/Q = R/S;   পটেনশিওমিটারে ε₁/ε₂ = l₁/l₂;\nবিভব নতি k = V/L",
                "20*30/10");
        a(l, bn, cBn, cEn, "চৌম্বক বল", "Magnetic force",
                "চার্জে: F = qvB sinθ;   তারে: F = BIL sinθ;\nবৃত্তীয় পথের ব্যাসার্ধ r = mv/(qB);   পর্যায়কাল T = 2πm/(qB)",
                "magnetic force q=1.6e-19 v=1e6 B=0.5");
        a(l, bn, cBn, cEn, "বায়ো-সাভার্ট ও অ্যাম্পিয়ারের সূত্র", "Biot–Savart & Ampere's law",
                "dB = (μ₀/4π)·I dl sinθ/r²;   লম্বা তার: B = μ₀I/(2πr);\nবৃত্তীয় কুণ্ডলী কেন্দ্রে: B = μ₀NI/(2R);   সলিনয়েড: B = μ₀nI;\n∮B·dl = μ₀I_enc",
                "(4*pi*1e-7*10)/(2*pi*0.05)");
        a(l, bn, cBn, cEn, "ফ্যারাডের আবেশ সূত্র", "Faraday's induction law",
                "ε = −N dΦ_B/dt;   Φ_B = BA cosθ;   চলমান দণ্ডে ε = Blv;\nআবেশাঙ্ক L: ε = −L dI/dt;   শক্তি U = ½LI²",
                "induced emf B=0.5 l=0.2 v=10");
        a(l, bn, cBn, cEn, "পরিবর্তী তড়িৎ (AC)", "Alternating current",
                "X_L = ωL = 2πfL;   X_C = 1/(ωC);   Z = √[R² + (X_L−X_C)²];\ntanφ = (X_L−X_C)/R;   I_rms = I₀/√2;   P_avg = V_rms I_rms cosφ",
                "sqrt(3^2+(8-4)^2)");
        a(l, bn, cBn, cEn, "অনুনাদ (Resonance)", "Resonance",
                "f₀ = 1/(2π√(LC));   অনুনাদে X_L = X_C, Z = R (ন্যূনতম), তড়িৎ সর্বোচ্চ;\nQ-গুণক = ω₀L/R = (1/R)√(L/C)",
                "resonance L=0.01 C=1e-6 frequency");
        a(l, bn, cBn, cEn, "ট্রান্সফরমার", "Transformer",
                "V_s/V_p = N_s/N_p = I_p/I_s (আদর্শ);   দক্ষতা η = P_out/P_in × 100%",
                "transformer Vp=220 Np=1000 Ns=100 Vs");

        // ================= Physics: modern =================
        cBn = "পদার্থবিজ্ঞান: আধুনিক পদার্থবিজ্ঞান"; cEn = "Physics: Modern Physics";
        a(l, bn, cBn, cEn, "ফোটন", "Photon",
                "E = hf = hc/λ;   p = h/λ = E/c;   h = 6.626×10⁻³⁴ J·s;\nE(eV) ≈ 1240/λ(nm)",
                "photon energy lambda=500nm");
        a(l, bn, cBn, cEn, "আলোক তড়িৎ ক্রিয়া", "Photoelectric effect",
                "hf = φ + KE_max;   KE_max = eV₀ (নিবৃত্তি বিভব);\nসূচন কম্পাঙ্ক f₀ = φ/h;   λ₀ = hc/φ",
                "photoelectric lambda=400nm work function=2.3eV");
        a(l, bn, cBn, cEn, "ডি ব্রগলি তরঙ্গদৈর্ঘ্য", "de Broglie wavelength",
                "λ = h/(mv) = h/p;   ইলেকট্রন (V ভোল্টে ত্বরিত): λ ≈ 1.227/√V nm",
                "de broglie m=9.11e-31 v=1e6");
        a(l, bn, cBn, cEn, "বোর মডেল", "Bohr model",
                "rₙ = 0.529·n²/Z Å;   Eₙ = −13.6·Z²/n² eV;\n1/λ = R_H Z²(1/n₁² − 1/n₂²);   mvr = nh/(2π)",
                "Bohr energy n=2");
        a(l, bn, cBn, cEn, "তেজস্ক্রিয়তা ও অর্ধায়ু", "Radioactivity & half-life",
                "N = N₀e^(−λt);   T½ = ln2/λ ≈ 0.693/λ;   সক্রিয়তা A = λN;\nগড় আয়ু τ = 1/λ;   N = N₀(½)^(t/T½)",
                "half life N0=1000 t=10 Thalf=5");
        a(l, bn, cBn, cEn, "ভর-শক্তি ও বন্ধন শক্তি", "Mass–energy & binding energy",
                "E = mc²;   Δm = [Zm_p + (A−Z)m_n] − M_nucleus;\nবন্ধন শক্তি = Δm·c²;   1 u ≈ 931.5 MeV/c²",
                "E=mc^2 m=0.001");
        a(l, bn, cBn, cEn, "আপেক্ষিকতা", "Relativity",
                "γ = 1/√(1−v²/c²);   সময় প্রসারণ Δt = γΔt₀;\nদৈর্ঘ্য সংকোচন L = L₀/γ;   ভরবেগ p = γmv;   মোট শক্তি E = γmc²",
                "10/sqrt(1-0.8^2)");
        a(l, bn, cBn, cEn, "অর্ধপরিবাহী: ডায়োড ও ট্রানজিস্টর", "Semiconductor: diode & transistor",
                "ডায়োড: সম্মুখ বায়াসে পরিবহন, বিপরীত বায়াসে প্রায় বন্ধ (Si ~0.7 V, Ge ~0.3 V);\nট্রানজিস্টর: I_E = I_B + I_C;   β = I_C/I_B;   α = I_C/I_E;   β = α/(1−α)",
                "transistor beta=100 Ib=0.02mA Ic");

        // ================= Chemistry: mole & concentration =================
        cBn = "রসায়ন: মোল ও ঘনমাত্রা"; cEn = "Chemistry: Mole & Concentration";
        a(l, bn, cBn, cEn, "মোলের ধারণা", "Mole concept",
                "n = m/M = N/N_A;   N_A = 6.022×10²³ mol⁻¹;\nSTP-তে গ্যাসের মোলার আয়তন = 22.4 L/mol (0°C, 1 atm)",
                "36/18.015");
        a(l, bn, cBn, cEn, "ঘনমাত্রা: মোলারিটি ও মোলালিটি", "Molarity & molality",
                "মোলারিটি M = মোল/লিটার দ্রবণ;   মোলালিটি m = মোল/কেজি দ্রাবক;\nমোল ভগ্নাংশ x_A = n_A/(n_A+n_B);   ppm = (দ্রাবের ভর/দ্রবণের ভর)×10⁶",
                "(5.85/58.44)/0.5");
        a(l, bn, cBn, cEn, "লঘুকরণ", "Dilution",
                "M₁V₁ = M₂V₂;   শতকরা (w/w) = দ্রাবের ভর/দ্রবণের ভর × 100%",
                "dilution M1=2 V1=50 V2=500 M2");
        a(l, bn, cBn, cEn, "শতকরা সংযুক্তি ও স্থূল সংকেত", "Percent composition & empirical formula",
                "% মৌল = (মৌলের মোট ভর/যৌগের মোলার ভর)×100%;\nস্থূল সংকেত: মোল অনুপাতকে ক্ষুদ্রতম পূর্ণসংখ্যায় নামানো;\nআণবিক সংকেত = n × স্থূল সংকেত",
                "(2.016/98.079)*100");
        a(l, bn, cBn, cEn, "সীমাবদ্ধ বিক্রিয়ক ও শতকরা উৎপাদন", "Limiting reagent & percent yield",
                "শতকরা উৎপাদন = (প্রকৃত উৎপাদন/তাত্ত্বিক উৎপাদন)×100%;\nসীমাবদ্ধ বিক্রিয়কই তাত্ত্বিক উৎপাদন নির্ধারণ করে",
                "percent yield actual=8 theoretical=10");
        a(l, bn, cBn, cEn, "জারণ সংখ্যা", "Oxidation number",
                "মুক্ত মৌল = 0;  O সাধারণত −2 (পারক্সাইডে −1);  H সাধারণত +1 (ধাতব হাইড্রাইডে −1);\nযৌগে সব জারণ সংখ্যার যোগফল = 0;  আয়নে = আয়নের চার্জ",
                "oxidation number of S in H2SO4");
        a(l, bn, cBn, cEn, "সংখ্যাগত ধর্ম (Colligative)", "Colligative properties",
                "ΔT_b = i·K_b·m;   ΔT_f = i·K_f·m;   অভিস্রবণ চাপ π = iCRT;\nরাউল্ট: P = x_দ্রাবক·P°;   ΔP/P° = x_দ্রাব  (i = ভ্যান্ট হফ গুণক)",
                "0.1*8.314*300");

        // ================= Chemistry: equilibrium & acid-base =================
        cBn = "রসায়ন: সাম্যাবস্থা ও অম্ল-ক্ষারক"; cEn = "Chemistry: Equilibrium & Acid–Base";
        a(l, bn, cBn, cEn, "pH ও pOH", "pH & pOH",
                "pH = −log₁₀[H⁺];   pOH = −log₁₀[OH⁻];   25°C-তে pH + pOH = 14;\nK_w = [H⁺][OH⁻] = 1.0×10⁻¹⁴ (25°C)",
                "pH of 0.01 M HCl");
        a(l, bn, cBn, cEn, "Ka, Kb ও তাদের সম্পর্ক", "Ka, Kb & relation",
                "K_a = [H⁺][A⁻]/[HA];   K_b = [BH⁺][OH⁻]/[B];\nঅনুবন্ধী যুগলে K_a·K_b = K_w;   pK_a + pK_b = 14 (25°C)",
                "-log(1.8e-5)");
        a(l, bn, cBn, cEn, "দুর্বল অম্লের pH", "pH of weak acid",
                "[H⁺] ≈ √(K_a·C)  (বিয়োজন কম হলে);   pH = ½(pK_a − log C);\nবিয়োজন মাত্রা α ≈ √(K_a/C);   অস্টওয়াল্ড: K_a = Cα²/(1−α)",
                "pH of 0.1 M acetic acid Ka=1.8e-5");
        a(l, bn, cBn, cEn, "বাফার দ্রবণ (হেন্ডারসন)", "Buffer (Henderson–Hasselbalch)",
                "pH = pK_a + log([লবণ]/[অম্ল]);   pOH = pK_b + log([লবণ]/[ক্ষারক])",
                "buffer pKa=4.74 salt=0.1 acid=0.1 pH");
        a(l, bn, cBn, cEn, "দ্রাব্যতা গুণফল Ksp", "Solubility product Ksp",
                "AₓB_y(s) ⇌ xA + yB:  K_sp = [A]ˣ[B]ʸ;\nAB ধরনে K_sp = s²;   AB₂/A₂B ধরনে K_sp = 4s³  (s = মোলার দ্রাব্যতা)",
                "solubility if Ksp=1.8e-10 AgCl");
        a(l, bn, cBn, cEn, "লবণের আর্দ্রবিশ্লেষণ", "Salt hydrolysis",
                "দুর্বল অম্ল+শক্তিশালী ক্ষারকের লবণ: pH = 7 + ½(pK_a + log C);\nশক্তিশালী অম্ল+দুর্বল ক্ষারকের লবণ: pH = 7 − ½(pK_b + log C)  (25°C)",
                "7+0.5*(-log(1.8e-5)+log(0.1))");
        a(l, bn, cBn, cEn, "টাইট্রেশন", "Titration",
                "M₁V₁/n₁ = M₂V₂/n₂  (সমতুল্য বিন্দুতে; n = স্টয়কিওমেট্রিক সহগ);\nঅম্ল-ক্ষারকে: M_aV_a × অম্লের ক্ষারকত্ব = M_bV_b × ক্ষারকের অম্লত্ব",
                "25*0.1/0.1");
        a(l, bn, cBn, cEn, "Kp ও Kc-এর সম্পর্ক", "Kp–Kc relation",
                "K_p = K_c(RT)^Δn;   Δn = গ্যাসীয় উৎপাদের মোল − গ্যাসীয় বিক্রিয়কের মোল;\nQ < K হলে সম্মুখমুখী, Q > K হলে পশ্চাৎমুখী বিক্রিয়া",
                "0.5*(0.082057*300)");

        // ================= Chemistry: gas, thermo, kinetics, electro =================
        cBn = "রসায়ন: গ্যাস, তাপরসায়ন ও তড়িৎরসায়ন"; cEn = "Chemistry: Gas, Thermo & Electrochemistry";
        a(l, bn, cBn, cEn, "আদর্শ ও বাস্তব গ্যাস", "Ideal & real gas",
                "PV = nRT;   ডাল্টন: P_total = P₁+P₂+…;   গ্রাহাম: r₁/r₂ = √(M₂/M₁);\nভ্যান ডার ওয়ালস: (P + an²/V²)(V − nb) = nRT",
                "ideal gas n=1 T=273 P=1 atm V");
        a(l, bn, cBn, cEn, "হেসের সূত্র ও এনথালপি", "Hess's law & enthalpy",
                "ΔH_rxn = ΣΔH_f°(উৎপাদ) − ΣΔH_f°(বিক্রিয়ক);\nΔH = ΔU + Δn_gRT;   বন্ধন এনথালপি: ΔH ≈ Σ(ভাঙা বন্ধন) − Σ(গঠিত বন্ধন)",
                "enthalpy products=-800 reactants=-600");
        a(l, bn, cBn, cEn, "গিবস মুক্ত শক্তি", "Gibbs free energy",
                "ΔG = ΔH − TΔS;   ΔG < 0: স্বতঃস্ফূর্ত;   ΔG = 0: সাম্যাবস্থা;\nΔG° = −RT ln K = −nFE°_cell",
                "Gibbs dH=-100kJ dS=-200J/K T=300");
        a(l, bn, cBn, cEn, "বিক্রিয়ার হার ও হার সূত্র", "Rate law",
                "হার = k[A]ˣ[B]ʸ;   মোট ক্রম = x+y;\nশূন্য ক্রম: [A]=[A]₀−kt, t½=[A]₀/2k;   প্রথম ক্রম: ln[A]=ln[A]₀−kt, t½=0.693/k;\nদ্বিতীয় ক্রম: 1/[A]=1/[A]₀+kt, t½=1/(k[A]₀)",
                "first order half life k=0.0693");
        a(l, bn, cBn, cEn, "আরহেনিয়াস সমীকরণ", "Arrhenius equation",
                "k = A·e^(−E_a/RT);   ln(k₂/k₁) = −(E_a/R)(1/T₂ − 1/T₁);\nln k বনাম 1/T লেখচিত্রের ঢাল = −E_a/R",
                "arrhenius k1=0.01 Ea=50000 T1=300 T2=310");
        a(l, bn, cBn, cEn, "ফ্যারাডের তড়িৎবিশ্লেষণ সূত্র", "Faraday's electrolysis law",
                "m = ZIt = (M/nF)·It;   F = 96485 C/mol e⁻;\nQ = It;   1 মোল ইলেকট্রনের চার্জ = 1 F",
                "electrolysis Cu current=2 time=3600 mass");
        a(l, bn, cBn, cEn, "কোষ বিভব ও নার্নস্ট সমীকরণ", "Cell potential & Nernst equation",
                "E°_cell = E°_cathode − E°_anode;   ΔG° = −nFE°;\nE = E° − (RT/nF) ln Q;   25°C-তে E = E° − (0.0592/n) log₁₀Q",
                "cell potential cathode=0.34 anode=-0.76");
        a(l, bn, cBn, cEn, "পরিবাহিতা", "Conductance",
                "κ = (1/R)·(l/A);   মোলার পরিবাহিতা Λ_m = κ×1000/C  (C mol/L, κ S/cm);\nকোলরাউশ: Λ°_m = ν₊λ°₊ + ν₋λ°₋",
                "0.01*1000/0.1");

        // ================= Chemistry: atomic & periodic =================
        cBn = "রসায়ন: পরমাণু ও পর্যায় সারণি"; cEn = "Chemistry: Atomic Structure & Periodic Table";
        a(l, bn, cBn, cEn, "হাইড্রোজেন বর্ণালি (রিডবার্গ)", "Hydrogen spectrum (Rydberg)",
                "1/λ = R_H(1/n₁² − 1/n₂²),  R_H = 1.097×10⁷ m⁻¹;\nEₙ = −13.6/n² eV;   ΔE = hf = hc/λ",
                "1/(1.097e7*(1/2^2-1/3^2))");
        a(l, bn, cBn, cEn, "কোয়ান্টাম সংখ্যা", "Quantum numbers",
                "n = 1,2,3,…;   l = 0…(n−1) (s,p,d,f);   m_l = −l…+l;   m_s = ±½;\nকক্ষে সর্বোচ্চ ইলেকট্রন = 2n²;   উপকক্ষে: s=2, p=6, d=10, f=14",
                "max electrons n=3");
        a(l, bn, cBn, cEn, "ইলেকট্রন বিন্যাস (আউফবাউ)", "Electron configuration (Aufbau)",
                "ক্রম: 1s 2s 2p 3s 3p 4s 3d 4p 5s 4d 5p 6s 4f 5d 6p 7s…\nপাউলি: এক অরবিটালে বিপরীত স্পিনসহ সর্বোচ্চ ২টি;  হুন্ড: আগে এককভাবে, সমস্পিনে",
                "electron configuration of Fe");
        a(l, bn, cBn, cEn, "হাইজেনবার্গের অনিশ্চয়তা", "Heisenberg uncertainty",
                "Δx·Δp ≥ h/(4π);   ΔE·Δt ≥ h/(4π)",
                "(6.626e-34/(4*pi*1e-10))/1e-25");
        a(l, bn, cBn, cEn, "পর্যায় সারণির প্রবণতা", "Periodic trends",
                "বাম→ডান (পর্যায়ে): পারমাণবিক আকার ↓, আয়নীকরণ শক্তি ↑, তড়িৎঋণাত্মকতা ↑;\nউপর→নিচ (গ্রুপে): আকার ↑, আয়নীকরণ শক্তি ↓, তড়িৎঋণাত্মকতা ↓;\nধাতব ধর্ম: বামে ও নিচে বেশি;  অধাতব ধর্ম: ডানে ও উপরে বেশি",
                "atomic number of F");
        a(l, bn, cBn, cEn, "সংকরায়ণ ও আকৃতি (VSEPR)", "Hybridization & shape (VSEPR)",
                "স্টেরিক সংখ্যা = σ-বন্ধন + নিঃসঙ্গ জোড়;\n2: sp, সরলরৈখিক 180°;  3: sp², সমতলীয় ত্রিভুজ 120°;\n4: sp³, চতুস্তলকীয় 109.5°;  5: sp³d, ত্রিকোণীয় দ্বিপিরামিড;  6: sp³d², অষ্টতলকীয় 90°",
                "(4+4)/2");
        a(l, bn, cBn, cEn, "বন্ধন ক্রম (আণবিক অরবিটাল)", "Bond order (molecular orbital)",
                "বন্ধন ক্রম = (বন্ধন ইলেকট্রন − প্রতিবন্ধন ইলেকট্রন)/2;\nবন্ধন ক্রম ↑ ⇒ বন্ধন দৈর্ঘ্য ↓, বন্ধন শক্তি ↑;   0 হলে অণু অস্তিত্বহীন",
                "(10-6)/2");
        a(l, bn, cBn, cEn, "জৈব রসায়ন: মৌলিক বিক্রিয়া", "Organic basics",
                "দহন: CₙH₂ₙ₊₂ + (3n+1)/2 O₂ → nCO₂ + (n+1)H₂O;\nএস্টারীকরণ: RCOOH + R′OH ⇌ RCOOR′ + H₂O (অম্ল অনুঘটক);\nঅ্যালকোহলের জারণ: 1° → অ্যালডিহাইড → কার্বক্সিলিক অম্ল;  2° → কিটোন",
                "molar mass of CH4");


        // ================= Algebra (18) =================
        cBn = "বীজগণিত"; cEn = "Algebra";
        a(l, bn, cBn, cEn, "স্বাভাবিক সংখ্যার যোগফল Σn", "Sum of first n natural numbers",
                "Σₖ₌₁ⁿ k = n(n+1)/2;  জোড় সংখ্যার যোগফল = n(n+1);  বিজোড় সংখ্যার যোগফল = n²",
                "n = পদের সংখ্যা number of terms; k = চলমান সূচক running index",
                "sum k=1 to 100 k");
        a(l, bn, cBn, cEn, "বর্গের যোগফল Σn²", "Sum of squares Σn²",
                "Σₖ₌₁ⁿ k² = n(n+1)(2n+1)/6",
                "n = পদের সংখ্যা number of terms",
                "sum k=1 to 50 k^2");
        a(l, bn, cBn, cEn, "ঘনের যোগফল Σn³", "Sum of cubes Σn³",
                "Σₖ₌₁ⁿ k³ = [n(n+1)/2]² = (Σk)²",
                "n = পদের সংখ্যা number of terms",
                "sum k=1 to 20 k^3");
        a(l, bn, cBn, cEn, "হারমোনিক ধারা", "Harmonic series",
                "Hₙ = 1 + 1/2 + 1/3 + … + 1/n ≈ ln n + γ (γ≈0.577);  অসীম পর্যন্ত অপসারী (divergent)",
                "n = পদের সংখ্যা number of terms; γ = অয়লার ধ্রুবক Euler constant",
                "sum k=1 to 10 1/k");
        a(l, bn, cBn, cEn, "অসীম গুণোত্তর ধারার যোগফল", "Infinite GP sum",
                "S∞ = a/(1−r),  |r| < 1;  |r| ≥ 1 হলে অপসারী",
                "a = প্রথম পদ first term; r = সাধারণ অনুপাত common ratio",
                "sum GP a=1 r=0.5");
        a(l, bn, cBn, cEn, "সূচকীয় সমীকরণ", "Exponential equation",
                "aˣ = b ⇒ x = logₐb = ln b/ln a (a>0, a≠1);  একই ভিত্তি হলে ঘাত সমান",
                "a = ভিত্তি base; x = ঘাত exponent; b = মান value",
                "solve 2^x=32");
        a(l, bn, cBn, cEn, "লগারিদমিক সমীকরণ", "Logarithmic equation",
                "logₐx = b ⇒ x = aᵇ (x>0);  ln x = b ⇒ x = eᵇ",
                "a = ভিত্তি base; x = চলক variable (x>0)",
                "solve ln(x)=3");
        a(l, bn, cBn, cEn, "বর্গমূলযুক্ত সমীকরণ", "Radical equation",
                "√(x+a) = b ⇒ x+a = b² (b ≥ 0);  বর্গ করার পর মূল যাচাই আবশ্যক (extraneous root)",
                "x = চলক variable; a, b = ধ্রুবক constants",
                "solve sqrt(x+3)=5");
        a(l, bn, cBn, cEn, "চতুর্ঘাত (দ্বিঘাত আকারের) সমীকরণ", "Biquadratic equation",
                "ax⁴+bx²+c=0: y=x² ধরলে ay²+by+c=0;  তারপর x = ±√y",
                "a, b, c = সহগ coefficients; y = x² প্রতিস্থাপন substitution",
                "solve x^4-5x^2+4=0");
        a(l, bn, cBn, cEn, "উৎপাদকে বিশ্লেষণ: বর্গের অন্তর ও ঘন", "Factorisation: difference of squares & cubes",
                "a²−b² = (a−b)(a+b);  a³−b³ = (a−b)(a²+ab+b²);  a³+b³ = (a+b)(a²−ab+b²)",
                "a, b = রাশি expressions",
                "factor x^2-9");
        a(l, bn, cBn, cEn, "ফাংশনের ডোমেন ও রেঞ্জ", "Domain & range of a function",
                "√f(x): f(x) ≥ 0;  ln f(x): f(x) > 0;  1/f(x): f(x) ≠ 0;\nরেঞ্জ = সম্ভাব্য সব আউটপুট মানের সেট",
                "x = ইনপুট input; f(x) = আউটপুট output",
                "graph y=sqrt(x)");
        a(l, bn, cBn, cEn, "বিপরীত ফাংশন", "Inverse function",
                "y = f(x) ⇒ x = f⁻¹(y);  f(f⁻¹(x)) = x;  লেখচিত্র y=x রেখা সাপেক্ষে প্রতিসম",
                "f = ফাংশন function; f⁻¹ = বিপরীত ফাংশন inverse",
                "solve 3x+7=22");
        a(l, bn, cBn, cEn, "যৌগিক ফাংশন", "Composite function",
                "(f∘g)(x) = f(g(x));  সাধারণত f∘g ≠ g∘f",
                "f, g = ফাংশন functions; x = ইনপুট input",
                "(2*3+1)");
        a(l, bn, cBn, cEn, "জোড় ও বিজোড় ফাংশন", "Even & odd functions",
                "জোড়: f(−x) = f(x) (y-অক্ষ সাপেক্ষে প্রতিসম);  বিজোড়: f(−x) = −f(x) (মূলবিন্দু সাপেক্ষে প্রতিসম)",
                "f = ফাংশন function; x = চলক variable",
                "graph y=x^2-4x+3");
        a(l, bn, cBn, cEn, "বহুপদীর ভাগশেষ ও উৎপাদক উপপাদ্য", "Remainder & factor theorem",
                "f(x)-কে (x−a) দিয়ে ভাগে ভাগশেষ = f(a);  f(a)=0 ⇔ (x−a) একটি উৎপাদক",
                "f = বহুপদী polynomial; a = ধ্রুবক constant",
                "factor x^3-8");
        a(l, bn, cBn, cEn, "অসমতা: চিহ্ন-চার্ট", "Inequalities: sign chart",
                "(x−a)(x−b) > 0 (a<b) ⇒ x<a বা x>b;  < 0 ⇒ a<x<b;\nঋণাত্মক সংখ্যা দিয়ে গুণ/ভাগে অসমতার চিহ্ন উল্টে যায়",
                "x = চলক variable; a, b = মূল roots",
                "solve |2x-3|<5");
        a(l, bn, cBn, cEn, "ফ্যাক্টোরিয়াল ও বিন্যাসের ধর্ম", "Factorial properties",
                "n! = n(n−1)(n−2)…1;  0! = 1;  ⁿPₙ = n!;  ⁿC₀ = ⁿCₙ = 1",
                "n = অঋণাত্মক পূর্ণসংখ্যা non-negative integer",
                "10!");
        a(l, bn, cBn, cEn, "জটিল সংখ্যার গুণ ও ভাগ", "Complex multiplication & division",
                "(a+ib)(c+id) = (ac−bd) + i(ad+bc);\n(a+ib)/(c+id) = [(ac+bd) + i(bc−ad)]/(c²+d²);  i² = −1",
                "a, b, c, d = বাস্তব সংখ্যা real numbers; i = √(−1)",
                "(2+3i)*(1-i)");

        // ================= Trigonometry (10) =================
        cBn = "ত্রিকোণমিতি"; cEn = "Trigonometry";
        a(l, bn, cBn, cEn, "প্রমিত কোণের মান", "Standard angle values",
                "sin30°=cos60°=1/2;  cos30°=sin60°=√3/2;  tan45°=1;\nsin0°=0, sin90°=1, cos0°=1, cos90°=0;  রেডিয়ান = ডিগ্রি×π/180",
                "θ = কোণ angle; π rad = 180°",
                "sin(pi/6)");
        a(l, bn, cBn, cEn, "পরিপূরক ও সম্পূরক কোণ", "Complementary & supplementary angles",
                "sin(90°−θ)=cosθ;  cos(90°−θ)=sinθ;  tan(90°−θ)=cotθ;\nsin(180°−θ)=sinθ;  cos(180°−θ)=−cosθ;  tan(180°−θ)=−tanθ",
                "θ = কোণ angle",
                "cos(pi/3)");
        a(l, bn, cBn, cEn, "ঋণাত্মক কোণ ও পর্যায়", "Negative angles & period",
                "sin(−θ)=−sinθ;  cos(−θ)=cosθ;  tan(−θ)=−tanθ;\nsin, cos-এর পর্যায় 2π;  tan-এর পর্যায় π",
                "θ = কোণ angle",
                "tan(pi/4)");
        a(l, bn, cBn, cEn, "ট্যানজেন্ট সূত্র", "Tangent rule",
                "(a−b)/(a+b) = tan[(A−B)/2] / tan[(A+B)/2]",
                "a, b = বাহু sides; A, B = বিপরীত কোণ opposite angles",
                "atan(1)");
        a(l, bn, cBn, cEn, "অভিক্ষেপ সূত্র", "Projection formula",
                "a = b cosC + c cosB;  b = c cosA + a cosC;  c = a cosB + b cosA",
                "a, b, c = বাহু sides; A, B, C = বিপরীত কোণ opposite angles",
                "acos((5^2+6^2-7^2)/(2*5*6))");
        a(l, bn, cBn, cEn, "অর্ধ-কোণ: ত্রিভুজের ক্ষেত্রে", "Half-angle in a triangle",
                "sin(A/2) = √[(s−b)(s−c)/(bc)];  cos(A/2) = √[s(s−a)/(bc)];\ntan(A/2) = √[(s−b)(s−c)/(s(s−a))],  s=(a+b+c)/2",
                "a, b, c = বাহু sides; s = অর্ধপরিসীমা semiperimeter",
                "sqrt(9*4*3*2)");
        a(l, bn, cBn, cEn, "বিপরীত ত্রিকোণমিতিক মান", "Inverse trig values",
                "sin⁻¹(1/2)=π/6;  cos⁻¹(1/2)=π/3;  tan⁻¹(1)=π/4;\nsin⁻¹-এর রেঞ্জ [−π/2, π/2];  cos⁻¹-এর [0, π];  tan⁻¹-এর (−π/2, π/2)",
                "x = অনুপাত ratio; উত্তর রেডিয়ানে answer in radians",
                "asin(0.5)");
        a(l, bn, cBn, cEn, "ত্রিকোণমিতিক সমীকরণ সমাধান", "Solving trig equations",
                "sinx=k (|k|≤1): x = nπ+(−1)ⁿsin⁻¹k;  cosx=k: x = 2nπ±cos⁻¹k;\ntanx=k: x = nπ+tan⁻¹k  (n∈ℤ)",
                "x = কোণ angle (rad); k = ধ্রুবক constant; n = পূর্ণসংখ্যা integer",
                "solve cos(x)=1/2");
        a(l, bn, cBn, cEn, "চাপ, বৃত্তকলা ও বৃত্তাংশ", "Arc, sector & segment",
                "চাপ s = rθ;  বৃত্তকলার ক্ষেত্রফল = ½r²θ;  বৃত্তাংশ = ½r²(θ−sinθ)  (θ রেডিয়ানে)",
                "r = ব্যাসার্ধ radius; θ = কেন্দ্রীয় কোণ central angle (rad)",
                "0.5*10^2*(pi/3)");
        a(l, bn, cBn, cEn, "সাইন-কোসাইন বক্ররেখার বিস্তার ও পর্যায়", "Amplitude & period of sine/cosine",
                "y = A sin(Bx+C)+D: বিস্তার |A|, পর্যায় 2π/|B|, দশা সরণ −C/B, মধ্যরেখা y=D",
                "A = বিস্তার amplitude; B = কম্পাঙ্ক গুণক; C = দশা phase; D = উল্লম্ব সরণ shift",
                "graph y=sin(x)");

        // ================= Calculus (16) =================
        cBn = "ক্যালকুলাস"; cEn = "Calculus";
        a(l, bn, cBn, cEn, "প্রমিত অন্তরজ তালিকা", "Standard derivatives table",
                "d/dx xⁿ=nxⁿ⁻¹;  d/dx sinx=cosx;  d/dx cosx=−sinx;  d/dx tanx=sec²x;\nd/dx eˣ=eˣ;  d/dx lnx=1/x;  d/dx sin⁻¹x=1/√(1−x²);  d/dx tan⁻¹x=1/(1+x²)",
                "x = চলক variable; n = ঘাত power",
                "differentiate x^5");
        a(l, bn, cBn, cEn, "প্রমিত যোগজ তালিকা", "Standard integrals table",
                "∫xⁿdx=xⁿ⁺¹/(n+1)+C;  ∫sinx dx=−cosx+C;  ∫cosx dx=sinx+C;\n∫eˣdx=eˣ+C;  ∫dx/x=ln|x|+C;  ∫sec²x dx=tanx+C;  ∫dx/(1+x²)=tan⁻¹x+C",
                "x = চলক variable; C = যোগজ ধ্রুবক constant of integration",
                "integrate x^5");
        a(l, bn, cBn, cEn, "দ্বিতীয় অন্তরজ", "Second derivative",
                "f″(x) = d/dx[f′(x)];  ত্বরণ a = dv/dt = d²s/dt²;  অবতলতা f″-এর চিহ্নে",
                "f = ফাংশন function; s = সরণ displacement; t = সময় time",
                "second derivative x^4-3x^2");
        a(l, bn, cBn, cEn, "পরিবর্তনের হার", "Rate of change",
                "dy/dt = (dy/dx)(dx/dt);  বৃত্তে dA/dt = 2πr·dr/dt;  গোলকে dV/dt = 4πr²·dr/dt",
                "y, x = চলক variables; t = সময় time; r = ব্যাসার্ধ radius",
                "differentiate sin(x^2)");
        a(l, bn, cBn, cEn, "আংশিক অন্তরজ ও মোট অন্তরক", "Partial derivatives & total differential",
                "z=f(x,y): ∂z/∂x (y ধ্রুবক), ∂z/∂y (x ধ্রুবক);  dz = (∂z/∂x)dx + (∂z/∂y)dy",
                "z = নির্ভরশীল চলক dependent variable; x, y = স্বাধীন চলক independent variables",
                "differentiate x^3+2x");
        a(l, bn, cBn, cEn, "ল'হপিটালের নিয়ম", "L'Hopital's rule",
                "lim f(x)/g(x) (0/0 বা ∞/∞ আকারে) = lim f′(x)/g′(x), সীমা বিদ্যমান থাকলে",
                "f, g = ফাংশন functions",
                "limit sin(3x)/x as x->0");
        a(l, bn, cBn, cEn, "সীমা: বীজগাণিতিক", "Limits: algebraic",
                "lim(x→a) [xⁿ−aⁿ]/[x−a] = n·aⁿ⁻¹;  lim(x→∞) (ax²+bx+c)/(px²+qx+r) = a/p",
                "x, a = চলক ও বিন্দু variable & point; n = ঘাত power",
                "limit (x^2-1)/(x-1) as x->1");
        a(l, bn, cBn, cEn, "নির্দিষ্ট যোগজ: প্রতিস্থাপন", "Definite integral by substitution",
                "∫ₐᵇ f(g(x))g′(x)dx = ∫_{g(a)}^{g(b)} f(u)du  (u=g(x))",
                "u = নতুন চলক new variable; a, b = সীমা limits",
                "integrate sin(x) from 0 to pi");
        a(l, bn, cBn, cEn, "ঘূর্ণন বস্তুর আয়তন", "Volume of revolution",
                "x-অক্ষ সাপেক্ষে V = π∫ₐᵇ y²dx;  y-অক্ষ সাপেক্ষে V = π∫ x²dy;\nখোলস পদ্ধতি V = 2π∫ₐᵇ x·f(x)dx",
                "y=f(x) = বক্ররেখা curve; a, b = সীমা limits",
                "pi*integrate x^2 from 0 to 2");
        a(l, bn, cBn, cEn, "চাপ দৈর্ঘ্য ও পৃষ্ঠ ক্ষেত্রফল", "Arc length & surface area",
                "চাপ L = ∫ₐᵇ √[1+(dy/dx)²] dx;  ঘূর্ণন পৃষ্ঠ S = 2π∫ₐᵇ y√[1+(dy/dx)²] dx",
                "y = বক্ররেখা curve; a, b = সীমা limits",
                "integrate sqrt(1+4*x^2) from 0 to 1");
        a(l, bn, cBn, cEn, "অন্তরক সমীকরণ: রৈখিক", "Linear differential equation",
                "dy/dx + P(x)y = Q(x);  সমাকলন গুণক μ = e^{∫P dx};  y·μ = ∫Q·μ dx + C",
                "P, Q = x-এর ফাংশন functions of x; μ = সমাকলন গুণক integrating factor",
                "solve dy/dx=3x^2");
        a(l, bn, cBn, cEn, "অন্তরক সমীকরণ: বৃদ্ধি ও ক্ষয়", "Growth & decay ODE",
                "dy/dt = ky ⇒ y = y₀e^{kt};  k>0 বৃদ্ধি, k<0 ক্ষয়;  অর্ধায়ু t½ = ln2/|k|",
                "y = পরিমাণ quantity; k = হার ধ্রুবক rate constant; t = সময় time",
                "solve dy/dx=y");
        a(l, bn, cBn, cEn, "টেলর ও ম্যাকলরিন ধারা", "Taylor & Maclaurin series",
                "f(x)=f(a)+f′(a)(x−a)+f″(a)(x−a)²/2!+…;\neˣ=1+x+x²/2!+…;  sinx=x−x³/6+…;  cosx=1−x²/2+…;  ln(1+x)=x−x²/2+…",
                "f = ফাংশন function; a = কেন্দ্র centre",
                "expand (x+1)^3");
        a(l, bn, cBn, cEn, "নিউটন-র্যাফসন পদ্ধতি", "Newton-Raphson method",
                "x_{n+1} = xₙ − f(xₙ)/f′(xₙ)  (f(x)=0-এর আসন্ন মূল)",
                "xₙ = n-তম আসন্ন মান nth approximation; f = ফাংশন function",
                "2-(2^2-2)/(2*2)");
        a(l, bn, cBn, cEn, "ট্রাপিজয়ডাল নিয়ম", "Trapezoidal rule",
                "∫ₐᵇ f(x)dx ≈ (h/2)[f(x₀)+2f(x₁)+…+2f(x_{n−1})+f(xₙ)],  h=(b−a)/n",
                "h = ধাপের প্রস্থ step width; n = খণ্ডের সংখ্যা number of strips",
                "integrate x^2 from 1 to 4");
        a(l, bn, cBn, cEn, "অভিলম্বের সমীকরণ", "Equation of normal",
                "স্পর্শকের ঢাল m হলে অভিলম্বের ঢাল −1/m;  অভিলম্ব: y−y₀ = −(x−x₀)/m",
                "m = স্পর্শকের ঢাল tangent slope; (x₀,y₀) = স্পর্শবিন্দু point of contact",
                "tangent to y=x^3 at x=2");

        // ================= Coordinate Geometry (10) =================
        cBn = "স্থানাঙ্ক জ্যামিতি"; cEn = "Coordinate Geometry";
        a(l, bn, cBn, cEn, "মধ্যবিন্দু সূত্র", "Midpoint formula",
                "মধ্যবিন্দু = ((x₁+x₂)/2, (y₁+y₂)/2)",
                "(x₁,y₁), (x₂,y₂) = প্রান্তবিন্দু endpoints",
                "distance between (0,0) and (3,4)");
        a(l, bn, cBn, cEn, "ঢাল ও ছেদক", "Slope & intercepts",
                "ঢাল m = (y₂−y₁)/(x₂−x₁) = tanθ;  x-ছেদক: y=0 বসিয়ে;  y-ছেদক: x=0 বসিয়ে",
                "m = ঢাল slope; θ = x-অক্ষের সাথে কোণ angle with x-axis",
                "line through (0,0) slope -2");
        a(l, bn, cBn, cEn, "সমান্তরাল ও লম্ব রেখা", "Parallel & perpendicular lines",
                "সমান্তরাল: m₁=m₂;  লম্ব: m₁m₂=−1;  ax+by+c=0-এর সমান্তরাল ax+by+k=0, লম্ব bx−ay+k=0",
                "m₁, m₂ = দুই রেখার ঢাল slopes",
                "angle between y=x+1 and y=-x+2");
        a(l, bn, cBn, cEn, "দুই সমান্তরাল রেখার দূরত্ব", "Distance between parallel lines",
                "ax+by+c₁=0 ও ax+by+c₂=0-এর দূরত্ব = |c₁−c₂|/√(a²+b²)",
                "a, b = সহগ coefficients; c₁, c₂ = ধ্রুবক constants",
                "distance from (0,0) to line 3x+4y-10=0");
        a(l, bn, cBn, cEn, "যুগল সরলরেখা", "Pair of straight lines",
                "ax²+2hxy+by²=0: রেখাদ্বয়ের মধ্যবর্তী কোণ tanθ = 2√(h²−ab)/(a+b);\nলম্ব শর্ত a+b=0;  একই রেখা শর্ত h²=ab",
                "a, b, h = সহগ coefficients; θ = মধ্যবর্তী কোণ angle between lines",
                "solve x^2-5x+6=0");
        a(l, bn, cBn, cEn, "বৃত্তের সাধারণ সমীকরণ", "General circle equation",
                "x²+y²+2gx+2fy+c=0: কেন্দ্র (−g,−f), ব্যাসার্ধ r=√(g²+f²−c);  বাস্তব বৃত্তে g²+f²>c",
                "g, f, c = ধ্রুবক constants; r = ব্যাসার্ধ radius",
                "circle x^2+y^2+2x-4y-4=0 center radius");
        a(l, bn, cBn, cEn, "বৃত্তের জ্যা ও স্পর্শজ্যা", "Chord & chord of contact",
                "x²+y²=r²-এ (x₁,y₁) থেকে স্পর্শজ্যা: xx₁+yy₁=r²;\nমধ্যবিন্দু (x₁,y₁) বিশিষ্ট জ্যা: xx₁+yy₁ = x₁²+y₁²",
                "(x₁,y₁) = বহিঃস্থ/মধ্যবিন্দু external point/midpoint; r = ব্যাসার্ধ radius",
                "tangent to x^2+y^2=25 at (3,4)");
        a(l, bn, cBn, cEn, "পরাবৃত্তের নাভিলম্ব ও স্পর্শক", "Parabola latus rectum & tangent",
                "y²=4ax: নাভিলম্ব 4a, প্রান্তবিন্দু (a,±2a);  (x₁,y₁) বিন্দুতে স্পর্শক yy₁=2a(x+x₁)",
                "a = উপকেন্দ্রের দূরত্ব focal distance; (x₁,y₁) = বক্ররেখার বিন্দু point on curve",
                "parabola y^2=8x focus");
        a(l, bn, cBn, cEn, "উপবৃত্তের উপকেন্দ্র ও নিয়ামক", "Ellipse foci & directrices",
                "x²/a²+y²/b²=1 (a>b): উপকেন্দ্র (±ae,0), নিয়ামক x=±a/e, e=√(1−b²/a²), নাভিলম্ব 2b²/a",
                "a, b = অর্ধ-অক্ষ semi-axes; e = উৎকেন্দ্রিকতা eccentricity",
                "ellipse x^2/16+y^2/4=1 eccentricity");
        a(l, bn, cBn, cEn, "অধিবৃত্তের অসীমতট", "Hyperbola asymptotes",
                "x²/a²−y²/b²=1: অসীমতট y=±(b/a)x;  e=√(1+b²/a²);  উপকেন্দ্র (±ae,0);  নাভিলম্ব 2b²/a",
                "a, b = অর্ধ-অক্ষ semi-axes; e = উৎকেন্দ্রিকতা eccentricity",
                "sqrt(1+16/9)");

        // ================= Vectors (6) =================
        cBn = "ভেক্টর"; cEn = "Vectors";
        a(l, bn, cBn, cEn, "ভেক্টর যোগ ও বিয়োগ", "Vector addition & subtraction",
                "a±b = (a₁±b₁, a₂±b₂, a₃±b₃);  সামান্তরিক সূত্রে লব্ধি;  |a+b|²=|a|²+|b|²+2a·b",
                "a, b = ভেক্টর vectors; a₁,a₂,a₃ = উপাংশ components",
                "dot product (2,-1,3) (1,4,-2)");
        a(l, bn, cBn, cEn, "দুই ভেক্টরের মধ্যবর্তী কোণ", "Angle between vectors",
                "cosθ = (a·b)/(|a||b|);  θ=90° ⇔ a·b=0;  সমান্তরাল ⇔ a×b=0",
                "a, b = ভেক্টর vectors; θ = মধ্যবর্তী কোণ angle between them",
                "acos(32/(sqrt(14)*sqrt(77)))");
        a(l, bn, cBn, cEn, "ত্রিভুজ ও সামান্তরিকের ক্ষেত্রফল (ভেক্টর)", "Vector area of triangle & parallelogram",
                "সামান্তরিক = |a×b|;  ত্রিভুজ = ½|a×b|",
                "a, b = সন্নিহিত বাহুর ভেক্টর adjacent side vectors",
                "cross product (2,3,4) (5,6,7)");
        a(l, bn, cBn, cEn, "দিক কোসাইন", "Direction cosines",
                "l=cosα, m=cosβ, n=cosγ;  l²+m²+n²=1;  একক ভেক্টর = (l,m,n)",
                "α, β, γ = অক্ষত্রয়ের সাথে কোণ angles with axes",
                "magnitude of vector (2,3,6)");
        a(l, bn, cBn, cEn, "ভেক্টর ত্রিগুণফল", "Vector triple product",
                "a×(b×c) = (a·c)b − (a·b)c  (BAC−CAB নিয়ম)",
                "a, b, c = ভেক্টর vectors",
                "volume (2,0,0) (0,3,0) (0,0,4)");
        a(l, bn, cBn, cEn, "সমতলের ভেক্টর সমীকরণ", "Vector equation of a plane",
                "r·n̂ = d;  কার্তেসীয়: ax+by+cz=d, অভিলম্ব ভেক্টর (a,b,c);\nবিন্দু থেকে দূরত্ব = |ax₀+by₀+cz₀−d|/√(a²+b²+c²)",
                "n̂ = একক অভিলম্ব unit normal; d = মূলবিন্দু থেকে দূরত্ব distance from origin",
                "projection of (3,4) on (1,1)");

        // ================= Matrices & Determinants (6) =================
        cBn = "ম্যাট্রিক্স ও নির্ণায়ক"; cEn = "Matrices & Determinants";
        a(l, bn, cBn, cEn, "ম্যাট্রিক্স যোগ ও স্কেলার গুণ", "Matrix addition & scalar multiplication",
                "(A+B)ᵢⱼ = aᵢⱼ+bᵢⱼ;  (kA)ᵢⱼ = k·aᵢⱼ;  A+B=B+A;  শূন্য ম্যাট্রিক্স O, একক ম্যাট্রিক্স I",
                "A, B = একই ক্রমের ম্যাট্রিক্স same-order matrices; k = স্কেলার scalar",
                "add [[1,2],[3,4]] [[5,6],[7,8]]");
        a(l, bn, cBn, cEn, "ট্রান্সপোজের ধর্ম", "Transpose properties",
                "(Aᵀ)ᵀ=A;  (A+B)ᵀ=Aᵀ+Bᵀ;  (AB)ᵀ=BᵀAᵀ;  |Aᵀ|=|A|",
                "A, B = ম্যাট্রিক্স matrices; Aᵀ = ট্রান্সপোজ transpose",
                "transpose [[1,2],[3,4]]");
        a(l, bn, cBn, cEn, "সহগুণক ও মাইনর", "Cofactor & minor",
                "সহগুণক Cᵢⱼ = (−1)^{i+j}Mᵢⱼ (Mᵢⱼ = মাইনর);  |A| = Σⱼ aᵢⱼCᵢⱼ (যেকোনো সারি বরাবর)",
                "Mᵢⱼ = i-তম সারি j-তম কলাম বাদে নির্ণায়ক minor; Cᵢⱼ = সহগুণক cofactor",
                "determinant [[1,2,3],[4,5,6],[7,8,10]]");
        a(l, bn, cBn, cEn, "রৈখিক সমীকরণজোট: ম্যাট্রিক্স পদ্ধতি", "Linear system: matrix method",
                "AX=B ⇒ X=A⁻¹B (|A|≠0);  |A|=0 হলে হয় অসীম সমাধান নয়তো সমাধান নেই",
                "A = সহগ ম্যাট্রিক্স coefficient matrix; X = অজ্ঞাত রাশি unknowns; B = ধ্রুবক constants",
                "solve x+y+z=6; x-y+z=2; 2x+y-z=1");
        a(l, bn, cBn, cEn, "বিপরীত ম্যাট্রিক্সের ধর্ম", "Inverse matrix properties",
                "(A⁻¹)⁻¹=A;  (AB)⁻¹=B⁻¹A⁻¹;  (Aᵀ)⁻¹=(A⁻¹)ᵀ;  |A⁻¹|=1/|A|",
                "A, B = বিপরীতযোগ্য ম্যাট্রিক্স invertible matrices",
                "inverse of [[4,7],[2,6]]");
        a(l, bn, cBn, cEn, "প্রতিসম ও বিপ্রতিসম ম্যাট্রিক্স", "Symmetric & skew-symmetric matrices",
                "প্রতিসম Aᵀ=A;  বিপ্রতিসম Aᵀ=−A (কর্ণের পদ 0);\nযেকোনো A = ½(A+Aᵀ) + ½(A−Aᵀ)",
                "A = বর্গ ম্যাট্রিক্স square matrix",
                "multiply [[2,0],[0,3]] [[1,2],[3,4]]");

        // ================= Statics & Dynamics (4) =================
        cBn = "স্থিতিবিদ্যা ও গতিবিদ্যা"; cEn = "Statics & Dynamics";
        a(l, bn, cBn, cEn, "সমান্তরাল বল ও যুগল", "Parallel forces & couple",
                "সদৃশ সমান্তরাল বলের লব্ধি P+Q, বিসদৃশের |P−Q|;\nযুগলের ভ্রামক = বল × বলদ্বয়ের লম্ব দূরত্ব",
                "P, Q = বলদ্বয় forces",
                "resultant P=3 Q=4 angle=90");
        a(l, bn, cBn, cEn, "ভরকেন্দ্র", "Centre of mass",
                "x̄ = Σmᵢxᵢ/Σmᵢ,  ȳ = Σmᵢyᵢ/Σmᵢ;  সুষম ত্রিভুজের ভরকেন্দ্র = শীর্ষত্রয়ের গড়",
                "mᵢ = ভর masses; (xᵢ,yᵢ) = অবস্থান positions",
                "centroid of (1,2) (4,5) (7,8)");
        a(l, bn, cBn, cEn, "ঢালু তলে গতি", "Motion on inclined plane",
                "ত্বরণ a = g sinθ (ঘর্ষণহীন);  ঘর্ষণসহ a = g(sinθ−μcosθ);\nস্থির থাকার শর্ত tanθ ≤ μₛ",
                "θ = ঢালের কোণ incline angle; μ = ঘর্ষণ গুণাঙ্ক friction coefficient; g = অভিকর্ষজ ত্বরণ",
                "9.8*sin(pi/6)");
        a(l, bn, cBn, cEn, "উল্লম্ব বৃত্তে গতি", "Vertical circular motion",
                "সর্বনিম্ন বিন্দুতে টান T = mg + mv²/r;  সর্বোচ্চ বিন্দুতে T = mv²/r − mg;\nপূর্ণ বৃত্তের শর্ত v_top ≥ √(gr)",
                "m = ভর mass; v = বেগ speed; r = ব্যাসার্ধ radius; T = টান tension",
                "centripetal m=2 v=6 r=3");

        // ================= Statistics (8) =================
        cBn = "পরিসংখ্যান"; cEn = "Statistics";
        a(l, bn, cBn, cEn, "গাণিতিক গড়", "Arithmetic mean",
                "x̄ = Σxᵢ/n;  ভারযুক্ত গড় = Σwᵢxᵢ/Σwᵢ;  শ্রেণিবদ্ধ: x̄ = Σfᵢxᵢ/Σfᵢ",
                "xᵢ = মান values; n = সংখ্যা count; wᵢ = ভার weights; fᵢ = গণসংখ্যা frequency",
                "(2+4+6+8+10)/5");
        a(l, bn, cBn, cEn, "মধ্যমা ও প্রচুরক", "Median & mode",
                "মধ্যমা = মাঝের মান (n বিজোড়) বা মাঝের দুটির গড় (n জোড়);\nপ্রচুরক ≈ 3×মধ্যমা − 2×গড় (অভিজ্ঞতামূলক)",
                "n = তথ্যের সংখ্যা number of data",
                "(3+5+7+9+11)/5");
        a(l, bn, cBn, cEn, "ভেদাঙ্ক ও পরিমিত ব্যবধান", "Variance & standard deviation",
                "σ² = Σ(xᵢ−x̄)²/n = Σxᵢ²/n − x̄²;  σ = √σ²;\nনমুনা ভেদাঙ্ক s² = Σ(xᵢ−x̄)²/(n−1)",
                "x̄ = গড় mean; n = সংখ্যা count; σ = পরিমিত ব্যবধান SD",
                "sqrt(((2-5)^2+(4-5)^2+(4-5)^2+(4-5)^2+(5-5)^2+(5-5)^2+(7-5)^2+(9-5)^2)/8)");
        a(l, bn, cBn, cEn, "পরিসর ও চতুর্থক ব্যবধান", "Range & quartile deviation",
                "পরিসর = সর্বোচ্চ − সর্বনিম্ন;  চতুর্থক ব্যবধান = (Q₃−Q₁)/2",
                "Q₁, Q₃ = প্রথম ও তৃতীয় চতুর্থক quartiles",
                "(10-7)/2");
        a(l, bn, cBn, cEn, "সহসম্পর্ক গুণাঙ্ক", "Correlation coefficient",
                "r = Σ(x−x̄)(y−ȳ) / √[Σ(x−x̄)²·Σ(y−ȳ)²];  −1 ≤ r ≤ 1",
                "x, y = চলকদ্বয় variables; x̄, ȳ = গড় means",
                "8/sqrt(10*10)");
        a(l, bn, cBn, cEn, "নির্ভরণ রেখা", "Regression line",
                "y-এর উপর x: y−ȳ = r(σ_y/σ_x)(x−x̄);  ঢাল b_yx = rσ_y/σ_x;  b_yx·b_xy = r²",
                "r = সহসম্পর্ক correlation; σ_x, σ_y = পরিমিত ব্যবধান SDs",
                "0.8*2.5/2");
        a(l, bn, cBn, cEn, "স্বাভাবিক বণ্টন (আসন্ন)", "Normal distribution (approx)",
                "z = (x−μ)/σ;  μ±σ-এর মধ্যে ≈68%, μ±2σ ≈95%, μ±3σ ≈99.7%",
                "μ = গড় mean; σ = পরিমিত ব্যবধান SD; z = প্রমিত মান standard score",
                "(85-70)/10");
        a(l, bn, cBn, cEn, "গড়ের প্রমিত ত্রুটি", "Standard error of mean",
                "SE = σ/√n;  আস্থা ব্যবধান ≈ x̄ ± 1.96·SE (95%)",
                "σ = পরিমিত ব্যবধান SD; n = নমুনার আকার sample size",
                "2.5/sqrt(25)");

        // ================= Physics: Mechanics (20) =================
        cBn = "পদার্থবিজ্ঞান: বলবিদ্যা"; cEn = "Physics: Mechanics";
        a(l, bn, cBn, cEn, "পরিমাপের ত্রুটি", "Measurement errors",
                "পরম ত্রুটি = |পরিমাপ − প্রকৃত মান|;  আপেক্ষিক ত্রুটি = পরম ত্রুটি/প্রকৃত মান;\nশতকরা ত্রুটি = আপেক্ষিক ত্রুটি × 100%",
                "পরিমাপ = measured value; প্রকৃত মান = true value",
                "abs(9.8-10)/10*100");
        a(l, bn, cBn, cEn, "মাত্রা বিশ্লেষণ", "Dimensional analysis",
                "বল [MLT⁻²];  শক্তি [ML²T⁻²];  ক্ষমতা [ML²T⁻³];  চাপ [ML⁻¹T⁻²];\nসমীকরণের দুই পাশের মাত্রা সমান হতে হবে",
                "M = ভর mass; L = দৈর্ঘ্য length; T = সময় time",
                "2*3");
        a(l, bn, cBn, cEn, "গড় বেগ ও তাৎক্ষণিক বেগ", "Average & instantaneous velocity",
                "গড় বেগ = মোট সরণ/মোট সময়;  v = ds/dt;  a = dv/dt = d²s/dt²",
                "s = সরণ displacement; t = সময় time; v = বেগ velocity; a = ত্বরণ acceleration",
                "100/20");
        a(l, bn, cBn, cEn, "আপেক্ষিক বেগ", "Relative velocity",
                "B-এর সাপেক্ষে A-এর বেগ v_AB = v_A − v_B (ভেক্টর বিয়োগ)",
                "v_A, v_B = ভূমির সাপেক্ষে বেগ velocities w.r.t. ground",
                "10-4");
        a(l, bn, cBn, cEn, "নদী পারাপার ও সাঁতারু", "River crossing",
                "স্রোতের লম্বভাবে নৌকার বেগ u, স্রোত v হলে লব্ধি বেগ √(u²+v²), সময় = প্রস্থ/u;\nসোজা পার হতে sinθ = v/u (স্রোতের বিপরীতে কোণ)",
                "u = নৌকার বেগ boat speed; v = স্রোতের বেগ current speed",
                "sqrt(5^2+3^2)");
        a(l, bn, cBn, cEn, "ভরবেগের সংরক্ষণ", "Conservation of momentum",
                "বাহ্যিক বল না থাকলে মোট ভরবেগ ধ্রুবক: Σmᵢuᵢ = Σmᵢvᵢ;\nরকেট: Δv = u·ln(m₀/m)",
                "m = ভর mass; u, v = আদি ও শেষ বেগ initial/final velocity",
                "momentum m=3 v=7");
        a(l, bn, cBn, cEn, "ঘাত ও ঘাত বল", "Impulse & impulsive force",
                "J = F_avg·Δt = Δp = m(v−u)",
                "J = ঘাত impulse; F = বল force; Δt = সংঘর্ষের সময় contact time; p = ভরবেগ momentum",
                "impulse F=50 t=0.2");
        a(l, bn, cBn, cEn, "অস্থিতিস্থাপক সংঘর্ষ", "Inelastic collision",
                "আটকে গেলে v = (m₁u₁+m₂u₂)/(m₁+m₂);  গতিশক্তির ক্ষয় সর্বোচ্চ, ভরবেগ সংরক্ষিত",
                "m₁, m₂ = ভর masses; u₁, u₂ = আদি বেগ initial velocities",
                "collision m1=2 u1=6 m2=2 u2=0");
        a(l, bn, cBn, cEn, "কৌণিক বেগ ও ত্বরণ", "Angular velocity & acceleration",
                "ω = Δθ/Δt = 2π/T = 2πf;  α = Δω/Δt;  a_t = rα;  a_c = ω²r",
                "ω = কৌণিক বেগ angular velocity; α = কৌণিক ত্বরণ; r = ব্যাসার্ধ radius",
                "6.283/2");
        a(l, bn, cBn, cEn, "জড়তার ভ্রামক", "Moment of inertia",
                "দণ্ড (কেন্দ্র) ML²/12;  চাকতি ½MR²;  নিরেট গোলক ⅖MR²;  ফাঁপা গোলক ⅔MR²;\nবলয় MR²;  সমান্তর অক্ষ I=I_cm+Md²;  লম্ব অক্ষ I_z=I_x+I_y",
                "M = ভর mass; R = ব্যাসার্ধ radius; L = দৈর্ঘ্য length; d = অক্ষের দূরত্ব axis distance",
                "0.5*4*0.5^2");
        a(l, bn, cBn, cEn, "কৌণিক ভরবেগ সংরক্ষণ", "Angular momentum conservation",
                "L = Iω = r×p;  বাহ্যিক টর্ক না থাকলে L ধ্রুবক: I₁ω₁ = I₂ω₂",
                "L = কৌণিক ভরবেগ angular momentum; I = জড়তার ভ্রামক; ω = কৌণিক বেগ",
                "angular momentum I=2 omega=5");
        a(l, bn, cBn, cEn, "মহাকর্ষীয় বিভব শক্তি", "Gravitational potential energy",
                "U = −Gm₁m₂/r;  বিভব V = −GM/r;  পৃষ্ঠের কাছে ΔU ≈ mgh",
                "G = মহাকর্ষ ধ্রুবক; M, m = ভর masses; r = দূরত্ব distance",
                "10*9.8*5");
        a(l, bn, cBn, cEn, "কেপলারের সূত্র ও উপগ্রহ", "Kepler's laws & satellites",
                "T² = 4π²r³/(GM);  v_orb = √(GM/r);  স্থির উপগ্রহের পর্যায়কাল 24 ঘণ্টা",
                "T = পর্যায়কাল period; r = কক্ষের ব্যাসার্ধ orbit radius; M = গ্রহের ভর planet mass",
                "satellite period r=7000000");
        a(l, bn, cBn, cEn, "সরল ছন্দিত গতি: বেগ ও ত্বরণ", "SHM: velocity & acceleration",
                "x=A sin(ωt+φ);  v=Aω cos(ωt+φ)=ω√(A²−x²);  a=−ω²x;  v_max=Aω;  a_max=Aω²",
                "A = বিস্তার amplitude; ω = কৌণিক কম্পাঙ্ক angular frequency; x = সরণ displacement",
                "0.1*20");
        a(l, bn, cBn, cEn, "শব্দের বেগ", "Speed of sound",
                "v = √(γP/ρ) = √(γRT/M);  বাতাসে v ≈ 331 + 0.6·t m/s (t °C-তে)",
                "γ = Cp/Cv; P = চাপ pressure; ρ = ঘনত্ব density; t = তাপমাত্রা (°C)",
                "331+0.6*20");
        a(l, bn, cBn, cEn, "ডপলার ক্রিয়া", "Doppler effect",
                "f′ = f·(v±v_o)/(v∓v_s);  পর্যবেক্ষক কাছে এলে লবে +, উৎস কাছে এলে হরে −",
                "f = প্রকৃত কম্পাঙ্ক; v = শব্দের বেগ; v_o, v_s = পর্যবেক্ষক ও উৎসের বেগ",
                "doppler f=500 v=340 vs=20");
        a(l, bn, cBn, cEn, "বীট", "Beats",
                "বীট কম্পাঙ্ক = |f₁−f₂|;  বীট পর্যায়কাল = 1/|f₁−f₂|",
                "f₁, f₂ = দুই সুরের কম্পাঙ্ক frequencies",
                "abs(256-260)");
        a(l, bn, cBn, cEn, "পৃষ্ঠটান", "Surface tension",
                "γ = F/L;  পৃষ্ঠ শক্তি = γ×ক্ষেত্রফল বৃদ্ধি;  ফোঁটার ভিতরে অতিরিক্ত চাপ ΔP = 2γ/r (বুদবুদে 4γ/r)",
                "γ = পৃষ্ঠটান surface tension; F = বল force; L = দৈর্ঘ্য length; r = ব্যাসার্ধ radius",
                "surface tension F=0.072 L=0.1");
        a(l, bn, cBn, cEn, "সান্দ্রতা ও স্টোকসের সূত্র", "Viscosity & Stokes' law",
                "F = 6πηrv;  প্রান্তীয় বেগ v_t = 2r²(ρ−σ)g/(9η)",
                "η = সান্দ্রতা গুণাঙ্ক viscosity; r = গোলকের ব্যাসার্ধ; ρ, σ = গোলক ও তরলের ঘনত্ব",
                "6*pi*0.001*0.001*0.1");
        a(l, bn, cBn, cEn, "ধারাবাহিকতা ও বার্নুলির সমীকরণ", "Continuity & Bernoulli",
                "A₁v₁=A₂v₂;  P+½ρv²+ρgh=ধ্রুবক;  টরিচেলি: v=√(2gh)",
                "A = প্রস্থচ্ছেদ ক্ষেত্রফল area; v = বেগ speed; P = চাপ pressure; ρ = ঘনত্ব density",
                "0.1*2/0.05");

        // ================= Physics: Thermodynamics (10) =================
        cBn = "পদার্থবিজ্ঞান: তাপগতিবিদ্যা"; cEn = "Physics: Thermodynamics";
        a(l, bn, cBn, cEn, "তাপমাত্রার স্কেল", "Temperature scales",
                "K = °C + 273.15;  °F = (9/5)°C + 32;  Δ1K = Δ1°C",
                "K = কেলভিন kelvin; °C = সেলসিয়াস; °F = ফারেনহাইট",
                "100+273.15");
        a(l, bn, cBn, cEn, "আপেক্ষিক তাপ নির্ণয় (ক্যালরিমিতি)", "Calorimetry",
                "বর্জিত তাপ = গৃহীত তাপ: m₁c₁(T₁−T) = m₂c₂(T−T₂);  Q=mcΔT",
                "m = ভর mass; c = আপেক্ষিক তাপ specific heat; T = তাপমাত্রা temperature",
                "8400/(2*10)");
        a(l, bn, cBn, cEn, "গুপ্ততাপ", "Latent heat",
                "Q = mL;  বরফ গলনে L≈3.34×10⁵ J/kg;  পানি বাষ্পীভবনে L≈2.26×10⁶ J/kg",
                "m = ভর mass; L = আপেক্ষিক গুপ্ততাপ specific latent heat",
                "latent heat m=0.5 L=334000");
        a(l, bn, cBn, cEn, "বয়েল ও চার্লসের সূত্র", "Boyle's & Charles's laws",
                "বয়েল: P₁V₁=P₂V₂ (T স্থির);  চার্লস: V₁/T₁=V₂/T₂ (P স্থির);  গে-লুসাক: P₁/T₁=P₂/T₂ (V স্থির)",
                "P = চাপ pressure; V = আয়তন volume; T = কেলভিন তাপমাত্রা",
                "boyle P1=100 V1=2 V2=4");
        a(l, bn, cBn, cEn, "ডাল্টনের আংশিক চাপ", "Dalton's partial pressure",
                "P_total = P₁+P₂+…;  Pᵢ = xᵢ·P_total (xᵢ = মোল ভগ্নাংশ)",
                "Pᵢ = আংশিক চাপ partial pressure; xᵢ = মোল ভগ্নাংশ mole fraction",
                "0.21*101325");
        a(l, bn, cBn, cEn, "গ্রাহামের ব্যাপন সূত্র", "Graham's diffusion law",
                "r₁/r₂ = √(M₂/M₁) = √(ρ₂/ρ₁)  (একই T, P-তে)",
                "r = ব্যাপন হার diffusion rate; M = মোলার ভর molar mass",
                "sqrt(32/2)");
        a(l, bn, cBn, cEn, "সমচাপ ও সমআয়তন প্রক্রিয়া", "Isobaric & isochoric processes",
                "সমচাপে W=PΔV, Q=nC_pΔT;  সমআয়তনে W=0, Q=ΔU=nC_vΔT",
                "W = কাজ work; P = চাপ; ΔV = আয়তন পরিবর্তন; n = মোল সংখ্যা",
                "200000*0.01");
        a(l, bn, cBn, cEn, "রেফ্রিজারেটরের COP", "Refrigerator COP",
                "COP = Q_c/W = T_c/(T_h−T_c) (কার্নো);  তাপ পাম্প COP = T_h/(T_h−T_c)",
                "Q_c = অপসারিত তাপ heat removed; W = কৃতকাজ work input; T কেলভিনে",
                "260/(300-260)");
        a(l, bn, cBn, cEn, "ভিনের সরণ সূত্র", "Wien's displacement law",
                "λ_max·T = 2.898×10⁻³ m·K",
                "λ_max = সর্বোচ্চ বিকিরণের তরঙ্গদৈর্ঘ্য peak wavelength; T = কেলভিন তাপমাত্রা",
                "2.898e-3/6000");
        a(l, bn, cBn, cEn, "তাপ পরিবহন", "Heat conduction",
                "Q/t = kA(T₁−T₂)/d;  তাপীয় রোধ = d/(kA)",
                "k = তাপ পরিবাহিতা thermal conductivity; A = ক্ষেত্রফল; d = পুরুত্ব thickness",
                "0.8*2*30/0.1");

        // ================= Physics: Optics (8) =================
        cBn = "পদার্থবিজ্ঞান: আলোকবিজ্ঞান"; cEn = "Physics: Optics";
        a(l, bn, cBn, cEn, "বিবর্ধন", "Magnification",
                "m = প্রতিবিম্বের আকার/বস্তুর আকার;  দর্পণে m=−v/u;  লেন্সে m=v/u (চিহ্ন রীতি অনুযায়ী)",
                "v = প্রতিবিম্বের দূরত্ব image distance; u = বস্তুর দূরত্ব object distance",
                "30/15");
        a(l, bn, cBn, cEn, "লেন্সের ক্ষমতা", "Power of a lens",
                "P = 1/f (f মিটারে, একক ডায়াপ্টার D);  সংযোগে P=P₁+P₂",
                "f = ফোকাস দূরত্ব focal length; P = ক্ষমতা power",
                "1/(-0.25)");
        a(l, bn, cBn, cEn, "সংকট কোণ ও পূর্ণ অভ্যন্তরীণ প্রতিফলন", "Critical angle & TIR",
                "sinθ_c = n₂/n₁ (n₁>n₂);  আপতন কোণ > θ_c হলে পূর্ণ অভ্যন্তরীণ প্রতিফলন",
                "n₁, n₂ = প্রতিসরাঙ্ক refractive indices; θ_c = সংকট কোণ",
                "critical angle n=1.5");
        a(l, bn, cBn, cEn, "ব্রুস্টারের কোণ", "Brewster's angle",
                "tanθ_B = n₂/n₁;  θ_B + প্রতিসরণ কোণ = 90°",
                "θ_B = সমবর্তন কোণ polarizing angle; n = প্রতিসরাঙ্ক",
                "atan(1.5)*180/pi");
        a(l, bn, cBn, cEn, "গ্রেটিং", "Diffraction grating",
                "(a+b)sinθ = nλ;  সর্বোচ্চ ক্রম n_max = (a+b)/λ",
                "a+b = গ্রেটিং ধ্রুবক grating element; λ = তরঙ্গদৈর্ঘ্য; n = ক্রম order",
                "grating d=1e-6 lambda=500nm");
        a(l, bn, cBn, cEn, "বিভেদন ক্ষমতা", "Resolving power",
                "কৌণিক বিভেদন সীমা θ_min = 1.22λ/D (বৃত্তীয় ছিদ্র);  R = λ/Δλ",
                "λ = তরঙ্গদৈর্ঘ্য wavelength; D = ছিদ্রের ব্যাস aperture diameter",
                "1.22*500e-9/0.1");
        a(l, bn, cBn, cEn, "প্রতিসরাঙ্ক ও আপাত গভীরতা", "Refractive index & apparent depth",
                "n = c/v = বাস্তব গভীরতা/আপাত গভীরতা;  পার্শ্ব সরণ = t·sin(i−r)/cos r",
                "c = শূন্যে আলোর বেগ; v = মাধ্যমে বেগ; t = পাতের পুরুত্ব",
                "refractive index c=3e8 v=2e8");
        a(l, bn, cBn, cEn, "যৌগিক অণুবীক্ষণ যন্ত্র", "Compound microscope",
                "M ≈ (L/f_o)(D/f_e);  D=25 cm (স্পষ্ট দর্শনের ন্যূনতম দূরত্ব)",
                "L = নলের দৈর্ঘ্য tube length; f_o, f_e = অভিলক্ষ্য ও অভিনেত্রের ফোকাস দূরত্ব",
                "(16/1)*(25/2.5)");

        // ================= Physics: Electricity & Magnetism (12) =================
        cBn = "পদার্থবিজ্ঞান: তড়িৎ ও চুম্বকত্ব"; cEn = "Physics: Electricity & Magnetism";
        a(l, bn, cBn, cEn, "তড়িৎ বিভব ও বিভব শক্তি", "Electric potential & PE",
                "V = Q/(4πε₀r);  U = qV = q₁q₂/(4πε₀r);  E = −dV/dr",
                "Q, q = চার্জ charges; r = দূরত্ব distance; ε₀ = শূন্যের ভেদ্যতা permittivity",
                "electric potential Q=2e-6 r=0.1");
        a(l, bn, cBn, cEn, "ধারকের শক্তি", "Capacitor energy",
                "U = ½CV² = Q²/(2C) = ½QV",
                "C = ধারকত্ব capacitance; V = বিভব পার্থক্য; Q = চার্জ charge",
                "capacitor energy C=1e-6 V=100");
        a(l, bn, cBn, cEn, "ধারকের শ্রেণি ও সমান্তরাল সংযোগ", "Capacitors in series & parallel",
                "শ্রেণি: 1/C=Σ1/Cᵢ (চার্জ একই);  সমান্তরাল: C=ΣCᵢ (বিভব একই)",
                "Cᵢ = প্রতিটি ধারকত্ব capacitances",
                "1/(1/2+1/3)");
        a(l, bn, cBn, cEn, "রোধের তাপমাত্রা নির্ভরতা", "Resistance & temperature",
                "R_T = R₀[1+α(T−T₀)];  ρ_T = ρ₀[1+α(T−T₀)]",
                "α = তাপমাত্রা গুণাঙ্ক temperature coefficient; T = তাপমাত্রা",
                "100*(1+0.0039*50)");
        a(l, bn, cBn, cEn, "তড়িৎ প্রবাহ ও বিচলন বেগ", "Current & drift velocity",
                "I = Q/t = neAv_d;  তড়িৎ ঘনত্ব J = I/A = σE",
                "n = মুক্ত ইলেকট্রন ঘনত্ব; e = ইলেকট্রন চার্জ; A = প্রস্থচ্ছেদ; v_d = বিচলন বেগ",
                "1/(8.5e28*1.6e-19*1e-6)");
        a(l, bn, cBn, cEn, "কোষের অভ্যন্তরীণ রোধ", "Internal resistance of a cell",
                "V = ε − Ir;  I = ε/(R+r);  সর্বোচ্চ ক্ষমতা যখন R=r, P_max=ε²/(4r)",
                "ε = তড়িচ্চালক বল emf; r = অভ্যন্তরীণ রোধ; R = বহিঃরোধ",
                "cell emf=12 r=1 R=5 current");
        a(l, bn, cBn, cEn, "চৌম্বক ফ্লাক্স", "Magnetic flux",
                "Φ_B = BA cosθ;  একক ওয়েবার (Wb = T·m²)",
                "B = চৌম্বক ক্ষেত্র magnetic field; A = ক্ষেত্রফল area; θ = অভিলম্বের সাথে কোণ",
                "0.5*0.02");
        a(l, bn, cBn, cEn, "সলিনয়েডের চৌম্বক ক্ষেত্র", "Solenoid magnetic field",
                "B = μ₀nI (ভিতরে, সুষম);  n = প্রতি মিটারে পাক সংখ্যা",
                "μ₀ = 4π×10⁻⁷; n = পাক ঘনত্ব turns per metre; I = তড়িৎ current",
                "solenoid B n=500 I=3");
        a(l, bn, cBn, cEn, "আবেশাঙ্ক ও সঞ্চিত শক্তি", "Inductance & stored energy",
                "ε = −L dI/dt;  U = ½LI²;  সলিনয়েড L = μ₀n²Al",
                "L = আবেশাঙ্ক inductance; I = তড়িৎ current; l = দৈর্ঘ্য length",
                "0.5*0.5*2^2");
        a(l, bn, cBn, cEn, "প্রতিঘাত (Reactance)", "Reactance",
                "X_L = 2πfL;  X_C = 1/(2πfC);  Z = √[R²+(X_L−X_C)²]",
                "f = কম্পাঙ্ক frequency; L = আবেশাঙ্ক; C = ধারকত্ব; R = রোধ",
                "reactance L=0.1 f=50");
        a(l, bn, cBn, cEn, "AC-এর RMS মান ও ক্ষমতা", "AC rms values & power",
                "V_rms=V₀/√2;  I_rms=I₀/√2;  P_avg=V_rmsI_rms cosφ;  cosφ=R/Z (ক্ষমতা গুণক)",
                "V₀, I₀ = শীর্ষ মান peak values; φ = দশা পার্থক্য phase difference",
                "311/sqrt(2)");
        a(l, bn, cBn, cEn, "ট্রান্সফরমারের দক্ষতা", "Transformer efficiency",
                "η = P_out/P_in×100%;  V_s/V_p=N_s/N_p;  আদর্শে V_pI_p=V_sI_s",
                "V_p, V_s = প্রাথমিক ও গৌণ বিভব; N = পাক সংখ্যা turns",
                "900/1000*100");

        // ================= Physics: Modern Physics (8) =================
        cBn = "পদার্থবিজ্ঞান: আধুনিক পদার্থবিজ্ঞান"; cEn = "Physics: Modern Physics";
        a(l, bn, cBn, cEn, "ফোটনের ভরবেগ", "Photon momentum",
                "p = h/λ = E/c;  E = hf = hc/λ",
                "h = প্ল্যাঙ্ক ধ্রুবক; λ = তরঙ্গদৈর্ঘ্য; c = আলোর বেগ",
                "6.626e-34/(500e-9)");
        a(l, bn, cBn, cEn, "নিবৃত্তি বিভব ও সূচন কম্পাঙ্ক", "Stopping potential & threshold frequency",
                "eV₀ = hf − φ;  f₀ = φ/h;  λ₀ = hc/φ",
                "V₀ = নিবৃত্তি বিভব; φ = কার্য অপেক্ষক work function; f = আপতিত কম্পাঙ্ক",
                "photoelectric lambda=400nm work function=2.3eV");
        a(l, bn, cBn, cEn, "বোর ব্যাসার্ধ ও শক্তিস্তর", "Bohr radius & energy levels",
                "rₙ = 0.529n²/Z Å;  Eₙ = −13.6Z²/n² eV;  ΔE = hf",
                "n = প্রধান কোয়ান্টাম সংখ্যা; Z = পারমাণবিক সংখ্যা",
                "bohr radius n=3");
        a(l, bn, cBn, cEn, "ক্ষয় ধ্রুবক ও গড় আয়ু", "Decay constant & mean life",
                "λ = ln2/T½;  গড় আয়ু τ = 1/λ = T½/ln2;  সক্রিয়তা A = λN",
                "λ = ক্ষয় ধ্রুবক; T½ = অর্ধায়ু; N = অনক্ষয়িত নিউক্লিয়াস সংখ্যা",
                "decay constant Thalf=10");
        a(l, bn, cBn, cEn, "বন্ধন শক্তি", "Binding energy",
                "BE = Δm·c²;  1 u = 931.5 MeV/c²;  প্রতি নিউক্লিয়নে BE স্থায়িত্ব নির্দেশ করে",
                "Δm = ভর ত্রুটি mass defect (u); c = আলোর বেগ",
                "0.03*931.5");
        a(l, bn, cBn, cEn, "দৈর্ঘ্য সংকোচন", "Length contraction",
                "L = L₀√(1−v²/c²) = L₀/γ;  γ = 1/√(1−v²/c²)",
                "L₀ = প্রকৃত দৈর্ঘ্য proper length; v = আপেক্ষিক বেগ; c = আলোর বেগ",
                "10*sqrt(1-0.8^2)");
        a(l, bn, cBn, cEn, "আপেক্ষিক ভরবেগ ও শক্তি", "Relativistic momentum & energy",
                "p = γmv;  E = γmc²;  E² = (pc)² + (mc²)²;  KE = (γ−1)mc²",
                "m = স্থির ভর rest mass; γ = লরেন্টজ গুণক Lorentz factor",
                "1/sqrt(1-0.6^2)");
        a(l, bn, cBn, cEn, "ট্রানজিস্টরের α ও β", "Transistor alpha & beta",
                "α = I_C/I_E;  β = I_C/I_B;  β = α/(1−α);  I_E = I_B+I_C",
                "I_E, I_B, I_C = নিঃসারক, ভূমি ও সংগ্রাহক তড়িৎ emitter/base/collector currents",
                "0.98/(1-0.98)");

        // ================= Chemistry: Mole & Concentration (8) =================
        cBn = "রসায়ন: মোল ও ঘনমাত্রা"; cEn = "Chemistry: Mole & Concentration";
        a(l, bn, cBn, cEn, "মোলার ভর", "Molar mass",
                "M = যৌগের সব পরমাণুর পারমাণবিক ভরের যোগফল (g/mol);  n = m/M",
                "m = ভর mass (g); M = মোলার ভর molar mass; n = মোল সংখ্যা",
                "molar mass of H2SO4");
        a(l, bn, cBn, cEn, "অ্যাভোগাড্রো সংখ্যা ও কণার সংখ্যা", "Avogadro number & particles",
                "N = n×N_A;  N_A = 6.022×10²³ mol⁻¹;  STP-তে 1 mol গ্যাস = 22.4 L",
                "N = কণার সংখ্যা number of particles; n = মোল সংখ্যা",
                "2*6.022e23");
        a(l, bn, cBn, cEn, "মোল ভগ্নাংশ", "Mole fraction",
                "x_A = n_A/(n_A+n_B+…);  Σxᵢ = 1",
                "n_A = A-এর মোল সংখ্যা; x_A = মোল ভগ্নাংশ",
                "1/(1+3)");
        a(l, bn, cBn, cEn, "মোলালিটি", "Molality",
                "m = দ্রাবের মোল/দ্রাবকের ভর (kg);  তাপমাত্রা-নিরপেক্ষ",
                "m = মোলালিটি molality (mol/kg)",
                "0.5/0.25");
        a(l, bn, cBn, cEn, "শতকরা ঘনমাত্রা ও ppm", "Percent concentration & ppm",
                "%(w/w) = দ্রাবের ভর/দ্রবণের ভর×100;  ppm = দ্রাবের ভর/দ্রবণের ভর×10⁶",
                "দ্রাব = solute; দ্রবণ = solution",
                "10/200*100");
        a(l, bn, cBn, cEn, "রাউল্টের সূত্র", "Raoult's law",
                "P = x_দ্রাবক·P°;  ΔP/P° = x_দ্রাব (অবাষ্পশীল দ্রাব)",
                "P° = বিশুদ্ধ দ্রাবকের বাষ্পচাপ; x = মোল ভগ্নাংশ",
                "raoult P0=100 x=0.9");
        a(l, bn, cBn, cEn, "স্ফুটনাঙ্ক বৃদ্ধি", "Boiling point elevation",
                "ΔT_b = i·K_b·m;  পানির K_b = 0.512 K·kg/mol",
                "i = ভ্যান্ট হফ গুণক; K_b = স্ফুটনাঙ্ক ধ্রুবক; m = মোলালিটি",
                "boiling point elevation Kb=0.512 m=1");
        a(l, bn, cBn, cEn, "হিমাঙ্ক অবনমন", "Freezing point depression",
                "ΔT_f = i·K_f·m;  পানির K_f = 1.86 K·kg/mol",
                "i = ভ্যান্ট হফ গুণক; K_f = হিমাঙ্ক ধ্রুবক; m = মোলালিটি",
                "freezing point depression Kf=1.86 m=0.5");

        // ================= Chemistry: Equilibrium & Acid–Base (8) =================
        cBn = "রসায়ন: সাম্যাবস্থা ও অম্ল-ক্ষারক"; cEn = "Chemistry: Equilibrium & Acid–Base";
        a(l, bn, cBn, cEn, "শক্তিশালী ক্ষারকের pH", "pH of strong base",
                "[OH⁻] = ক্ষারকের ঘনমাত্রা (সম্পূর্ণ বিয়োজন);  pOH=−log[OH⁻];  pH=14−pOH (25°C)",
                "[OH⁻] = হাইড্রক্সাইড ঘনমাত্রা (mol/L)",
                "pH of 0.1 M NaOH");
        a(l, bn, cBn, cEn, "pH থেকে [H⁺]", "Hydrogen ion from pH",
                "[H⁺] = 10^(−pH);  [OH⁻] = 10^(−pOH);  K_w=[H⁺][OH⁻]=10⁻¹⁴ (25°C)",
                "pH = −log[H⁺]; [H⁺] mol/L এককে",
                "[H+] if pH=3");
        a(l, bn, cBn, cEn, "pKa ও Ka-এর সম্পর্ক", "pKa–Ka relation",
                "pK_a = −log K_a;  K_a = 10^(−pK_a);  pK_a ছোট ⇒ অম্ল শক্তিশালী",
                "K_a = অম্ল বিয়োজন ধ্রুবক acid dissociation constant",
                "10^(-4.74)");
        a(l, bn, cBn, cEn, "দুর্বল ক্ষারকের pH", "pH of weak base",
                "[OH⁻] ≈ √(K_b·C);  pOH = ½(pK_b − log C);  pH = 14 − pOH",
                "K_b = ক্ষারক বিয়োজন ধ্রুবক; C = ঘনমাত্রা (mol/L)",
                "14-0.5*(4.75-log(0.1))");
        a(l, bn, cBn, cEn, "সাধারণ আয়ন ক্রিয়া", "Common ion effect",
                "দুর্বল তড়িৎবিশ্লেষ্যের বিয়োজন সাধারণ আয়ন দ্বারা হ্রাস পায়;\nAgCl-এ [Cl⁻]=C হলে দ্রাব্যতা s ≈ K_sp/C",
                "K_sp = দ্রাব্যতা গুণফল; C = সাধারণ আয়নের ঘনমাত্রা",
                "1.8e-10/0.1");
        a(l, bn, cBn, cEn, "Ksp থেকে দ্রাব্যতা (AB₂ ধরন)", "Solubility from Ksp (AB2 type)",
                "AB₂: K_sp = 4s³ ⇒ s = (K_sp/4)^(1/3);  AB: K_sp=s²;  A₂B₃: K_sp=108s⁵",
                "s = মোলার দ্রাব্যতা molar solubility (mol/L)",
                "Ksp CaF2 s=2e-4");
        a(l, bn, cBn, cEn, "বিক্রিয়া ভাগফল Q", "Reaction quotient Q",
                "Q < K: সম্মুখমুখী;  Q = K: সাম্যাবস্থা;  Q > K: পশ্চাৎমুখী বিক্রিয়া",
                "Q = যেকোনো মুহূর্তের ভাগফল; K = সাম্য ধ্রুবক equilibrium constant",
                "0.5/0.25");
        a(l, bn, cBn, cEn, "লা শাতালিয়ের নীতি", "Le Chatelier's principle",
                "সাম্যাবস্থায় চাপ/তাপমাত্রা/ঘনমাত্রা বদলালে ব্যবস্থা পরিবর্তন প্রশমিত করার দিকে সরে;\nতাপোৎপাদী বিক্রিয়ায় T বাড়ালে K কমে",
                "K = সাম্য ধ্রুবক; T = তাপমাত্রা temperature",
                "0.2/0.5");

        // ================= Chemistry: Gas, Thermo & Electrochemistry (8) =================
        cBn = "রসায়ন: গ্যাস, তাপরসায়ন ও তড়িৎরসায়ন"; cEn = "Chemistry: Gas, Thermo & Electrochemistry";
        a(l, bn, cBn, cEn, "গ্যাসের ঘনত্ব", "Gas density",
                "ρ = PM/(RT);  মোলার ভর M = ρRT/P",
                "P = চাপ; M = মোলার ভর; R = 0.0821 L·atm/(mol·K); T = কেলভিন তাপমাত্রা",
                "(1*32)/(0.0821*273)");
        a(l, bn, cBn, cEn, "বন্ধন এনথালপি থেকে ΔH", "Delta H from bond enthalpies",
                "ΔH ≈ Σ(ভাঙা বন্ধনের শক্তি) − Σ(গঠিত বন্ধনের শক্তি)",
                "বন্ধন শক্তি = bond enthalpy (kJ/mol)",
                "800-900");
        a(l, bn, cBn, cEn, "ΔG ও সাম্য ধ্রুবক", "Delta G & equilibrium constant",
                "ΔG° = −RT ln K;  K>1 হলে ΔG°<0 (উৎপাদ অনুকূল)",
                "R = 8.314 J/(mol·K); T = কেলভিন তাপমাত্রা; K = সাম্য ধ্রুবক",
                "-8.314*300*ln(10)");
        a(l, bn, cBn, cEn, "হার সূত্র ও বিক্রিয়ার ক্রম", "Rate law & order",
                "হার = k[A]ˣ[B]ʸ;  মোট ক্রম = x+y;  k-এর একক ক্রমের উপর নির্ভরশীল",
                "k = হার ধ্রুবক rate constant; x, y = আংশিক ক্রম orders",
                "2*0.3*0.4");
        a(l, bn, cBn, cEn, "প্রথম ক্রম বিক্রিয়ার সমাকলিত হার", "First-order integrated rate law",
                "ln([A]₀/[A]) = kt;  t½ = 0.693/k (ঘনমাত্রা-নিরপেক্ষ)",
                "[A]₀, [A] = আদি ও বর্তমান ঘনমাত্রা; k = হার ধ্রুবক; t = সময়",
                "half life first order k=0.05");
        a(l, bn, cBn, cEn, "নার্নস্ট সমীকরণ", "Nernst equation",
                "E = E° − (0.0592/n)log Q  (25°C);  ΔG° = −nFE°",
                "E° = প্রমিত কোষ বিভব; n = ইলেকট্রন সংখ্যা; Q = বিক্রিয়া ভাগফল",
                "nernst E0=1.1 n=2 Q=10");
        a(l, bn, cBn, cEn, "ফ্যারাডের সূত্র: জমা ভর", "Faraday's law: deposited mass",
                "m = (M/nF)·It;  F = 96485 C/mol;  Q = It",
                "M = মোলার ভর; n = আয়নের চার্জ; I = তড়িৎ (A); t = সময় (s)",
                "electrolysis Ag current=1 time=96500 mass");
        a(l, bn, cBn, cEn, "মোলার পরিবাহিতা", "Molar conductivity",
                "Λ_m = κ×1000/C (κ S/cm, C mol/L ⇒ Λ_m S·cm²/mol);  কোলরাউশ Λ°=ν₊λ°₊+ν₋λ°₋",
                "κ = আপেক্ষিক পরিবাহিতা conductivity; C = ঘনমাত্রা",
                "molar conductivity kappa=0.01 C=0.1");

        // ================= Chemistry: Atomic Structure & Periodic Table (8) =================
        cBn = "রসায়ন: পরমাণু ও পর্যায় সারণি"; cEn = "Chemistry: Atomic Structure & Periodic Table";
        a(l, bn, cBn, cEn, "পারমাণবিক সংখ্যা ও ভর সংখ্যা", "Atomic & mass number",
                "Z = প্রোটন সংখ্যা;  A = Z + নিউট্রন সংখ্যা;  নিরপেক্ষ পরমাণুতে ইলেকট্রন = Z",
                "Z = পারমাণবিক সংখ্যা; A = ভর সংখ্যা mass number",
                "atomic number of Fe");
        a(l, bn, cBn, cEn, "ইলেকট্রন বিন্যাস: ব্যতিক্রম", "Electron configuration exceptions",
                "Cr: [Ar]3d⁵4s¹;  Cu: [Ar]3d¹⁰4s¹ (অর্ধপূর্ণ/পূর্ণ d-উপকক্ষ স্থিতিশীল)",
                "[Ar] = আর্গন কোর argon core",
                "electron configuration of Ca");
        a(l, bn, cBn, cEn, "আয়নীকরণ শক্তির প্রবণতা", "Ionization energy trend",
                "পর্যায়ে বাম→ডান IE বাড়ে;  গ্রুপে উপর→নিচ IE কমে;\nব্যতিক্রম: Be>B, N>O (স্থিতিশীল বিন্যাস)",
                "IE = আয়নীকরণ শক্তি ionization energy",
                "atomic number of Ca");
        a(l, bn, cBn, cEn, "তড়িৎঋণাত্মকতা", "Electronegativity",
                "F সবচেয়ে বেশি (4.0, পলিং স্কেল);  পর্যায়ে ডানে ও গ্রুপে উপরে বাড়ে",
                "পলিং স্কেল = Pauling scale",
                "atomic number of F");
        a(l, bn, cBn, cEn, "সংকরায়ণ নির্ণয়", "Determining hybridization",
                "স্টেরিক সংখ্যা = σ-বন্ধন + নিঃসঙ্গ জোড়;  2=sp, 3=sp², 4=sp³, 5=sp³d, 6=sp³d²",
                "σ-বন্ধন = সিগমা বন্ধন সংখ্যা; নিঃসঙ্গ জোড় = lone pairs",
                "(4+4)/2");
        a(l, bn, cBn, cEn, "আকৃতি ও বন্ধন কোণ (VSEPR)", "Shapes & bond angles (VSEPR)",
                "CH₄ চতুস্তলকীয় 109.5°;  NH₃ পিরামিডীয় ~107°;  H₂O বাঁকানো ~104.5°;\nBF₃ সমতলীয় ত্রিভুজ 120°;  CO₂ সরলরৈখিক 180°",
                "নিঃসঙ্গ জোড় বিকর্ষণে কোণ কমে lone-pair repulsion reduces angle",
                "180-70.5");
        a(l, bn, cBn, cEn, "বন্ধন ক্রম: O₂ ও N₂", "Bond order: O2 & N2",
                "বন্ধন ক্রম = (N_b−N_a)/2;  N₂=3, O₂=2, O₂⁺=2.5, O₂⁻=1.5;  চুম্বকীয় ধর্ম অযুগ্ম ইলেকট্রনে",
                "N_b = বন্ধন ইলেকট্রন; N_a = প্রতিবন্ধন ইলেকট্রন antibonding electrons",
                "(10-6)/2");
        a(l, bn, cBn, cEn, "জারণ সংখ্যা: জটিল যৌগ", "Oxidation number: complex compounds",
                "K₂Cr₂O₇-এ Cr=+6;  KMnO₄-এ Mn=+7;  H₂O₂-এ O=−1;  OF₂-এ O=+2",
                "জারণ সংখ্যা = oxidation state",
                "oxidation number of Cr in K2Cr2O7");

        // ================= Chemistry: Organic Chemistry (6) =================
        cBn = "রসায়ন: জৈব রসায়ন"; cEn = "Chemistry: Organic Chemistry";
        a(l, bn, cBn, cEn, "অ্যালকেনের সাধারণ সংকেত ও দহন", "Alkane formula & combustion",
                "অ্যালকেন CₙH₂ₙ₊₂;  দহন: CₙH₂ₙ₊₂ + (3n+1)/2 O₂ → nCO₂ + (n+1)H₂O",
                "n = কার্বন সংখ্যা number of carbons",
                "molar mass of CH4");
        a(l, bn, cBn, cEn, "কার্যকরী মূলক", "Functional groups",
                "−OH অ্যালকোহল;  −CHO অ্যালডিহাইড;  >C=O কিটোন;  −COOH কার্বক্সিলিক অম্ল;\n−NH₂ অ্যামিন;  −COOR এস্টার;  C=C অ্যালকিন;  C≡C অ্যালকাইন",
                "R = অ্যালকিল মূলক alkyl group",
                "molar mass of CH3COOH");
        a(l, bn, cBn, cEn, "সমাবয়বতা", "Isomerism",
                "C₄H₁₀-এর 2টি শৃঙ্খল সমাবয়ব;  C₅H₁₂-এর 3টি;  জ্যামিতিক সমাবয়ব cis/trans (C=C-এ)",
                "সমাবয়ব = একই আণবিক সংকেত, ভিন্ন গঠন same formula, different structure",
                "2+1");
        a(l, bn, cBn, cEn, "এস্টারীকরণ ও সাবানীকরণ", "Esterification & saponification",
                "RCOOH+R′OH ⇌ RCOOR′+H₂O (অম্ল অনুঘটক);\nসাবানীকরণ: এস্টার+NaOH → সাবান+গ্লিসারল",
                "R, R′ = অ্যালকিল মূলক alkyl groups",
                "molar mass of C6H12O6");
        a(l, bn, cBn, cEn, "অ্যালকোহলের জারণ", "Oxidation of alcohols",
                "1° অ্যালকোহল → অ্যালডিহাইড → কার্বক্সিলিক অম্ল;  2° → কিটোন;  3° সাধারণত জারিত হয় না",
                "1°, 2°, 3° = প্রাথমিক, মাধ্যমিক, তৃতীয়ক primary/secondary/tertiary",
                "molar mass of NaOH");
        a(l, bn, cBn, cEn, "অসম্পৃক্ততার মাত্রা", "Degree of unsaturation",
                "DoU = C − H/2 + N/2 + 1 (হ্যালোজেনকে H ধরতে হয়);  বলয়/দ্বিবন্ধন প্রতিটি 1",
                "C, H, N = পরমাণুর সংখ্যা atom counts",
                "6-6/2+1");

        // ================= Logarithm & ln (14) =================
        cBn = "লগারিদম ও ln"; cEn = "Logarithm & ln";
        a(l, bn, cBn, cEn, "log: গুণফলের নিয়ম", "log: product rule",
                "logₐ(xy) = logₐx + logₐy  (a>0, a≠1, x>0, y>0);  ln(xy)=lnx+lny",
                "a = ভিত্তি base (a>0, a≠1); x, y > 0",
                "log_2(32)");
        a(l, bn, cBn, cEn, "log: ভাগফলের নিয়ম", "log: quotient rule",
                "logₐ(x/y) = logₐx − logₐy  (x>0, y>0);  ln(x/y)=lnx−lny",
                "a = ভিত্তি base; x, y > 0",
                "log_2(8)");
        a(l, bn, cBn, cEn, "log: ঘাতের নিয়ম", "log: power rule",
                "logₐ(xⁿ) = n·logₐx  (x>0);  logₐ(√x) = ½logₐx;  ln(xⁿ)=n lnx",
                "n = ঘাত power; x > 0",
                "ln(e^5)");
        a(l, bn, cBn, cEn, "log: ভিত্তি পরিবর্তন (টেবিল)", "log: change of base (table)",
                "logₐx = lnx/lna = log₁₀x/log₁₀a;  logₐb = 1/log_b a",
                "a, b = ভিত্তি bases (>0, ≠1); x > 0",
                "ln(100)/ln(10)");
        a(l, bn, cBn, cEn, "logₐa ও logₐ1", "log_a a and log_a 1",
                "logₐa = 1;  logₐ1 = 0;  ln e = 1;  ln 1 = 0;  log₁₀10 = 1",
                "a = ভিত্তি base (a>0, a≠1)",
                "log_5(5)");
        a(l, bn, cBn, cEn, "e^(ln x) ও a^(logₐx)", "e^(ln x) and a^(log_a x)",
                "e^(ln x) = x (x>0);  a^(logₐx) = x (x>0);  ln(eˣ) = x;  logₐ(aˣ) = x",
                "x > 0; a = ভিত্তি base",
                "e^(ln(7))");
        a(l, bn, cBn, cEn, "ln(1+x)-এর ধারা", "Series for ln(1+x)",
                "ln(1+x) = x − x²/2 + x³/3 − x⁴/4 + …  (−1 < x ≤ 1)",
                "x = চলক, শর্ত −1<x≤1 condition",
                "ln(1.1)");
        a(l, bn, cBn, cEn, "ln(1−x)-এর ধারা", "Series for ln(1-x)",
                "ln(1−x) = −(x + x²/2 + x³/3 + x⁴/4 + …)  (−1 ≤ x < 1)",
                "x = চলক, শর্ত −1≤x<1 condition",
                "ln(0.9)");
        a(l, bn, cBn, cEn, "ln((1+x)/(1−x))-এর ধারা", "Series for ln((1+x)/(1-x))",
                "ln[(1+x)/(1−x)] = 2(x + x³/3 + x⁵/5 + …)  (|x| < 1)",
                "x = চলক, শর্ত |x|<1 condition",
                "2*(0.1+0.1^3/3)");
        a(l, bn, cBn, cEn, "ln ও log₁₀-এর রূপান্তর", "ln and log10 conversion",
                "ln x = 2.302585·log₁₀x;  log₁₀x = 0.434294·ln x  (x>0)",
                "x > 0; 2.302585 = ln 10",
                "2.302585*log(100)");
        a(l, bn, cBn, cEn, "ln ও log-এর সাধারণ মান", "Common ln/log values",
                "ln2≈0.6931;  ln3≈1.0986;  ln10≈2.3026;  log₁₀2≈0.3010;  log₁₀3≈0.4771;  log₁₀7≈0.8451",
                "আসন্ন মান approximate values",
                "ln(2)");
        a(l, bn, cBn, cEn, "log-এর ডোমেন ও অসমতা", "Log domain & inequalities",
                "logₐx সংজ্ঞায়িত শুধু x>0-এর জন্য;  a>1 হলে logₐx বাড়ন্ত: x₁<x₂⇒logₐx₁<logₐx₂;\n0<a<1 হলে কমন্ত, অসমতার দিক উল্টে যায়",
                "a = ভিত্তি base; x > 0 আবশ্যক",
                "solve ln(x)=2");
        a(l, bn, cBn, cEn, "ln x-এর অন্তরজ ও যোগজ", "Derivative & integral of ln x",
                "d/dx lnx = 1/x (x>0);  d/dx ln|f(x)| = f′(x)/f(x);  ∫lnx dx = x lnx − x + C",
                "x > 0; C = যোগজ ধ্রুবক constant",
                "differentiate ln(x)");
        a(l, bn, cBn, cEn, "logₐx-এর অন্তরজ", "Derivative of log_a x",
                "d/dx logₐx = 1/(x ln a);  d/dx log₁₀x = 1/(x ln10) ≈ 0.4343/x  (x>0)",
                "a = ভিত্তি base; x > 0",
                "differentiate log(x)");

        // ================= Differentiation Table (23) =================
        cBn = "অন্তরীকরণের টেবিল"; cEn = "Differentiation Table";
        a(l, bn, cBn, cEn, "d/dx ধ্রুবক ও xⁿ", "d/dx constant and x^n",
                "d/dx(c) = 0;  d/dx(xⁿ) = n·xⁿ⁻¹ (যেকোনো বাস্তব n);  d/dx(√x)=1/(2√x);  d/dx(1/x)=−1/x²",
                "c = ধ্রুবক constant; n = ঘাত power; x≠0 (1/x-এর ক্ষেত্রে)",
                "differentiate x^7");
        a(l, bn, cBn, cEn, "d/dx eˣ ও aˣ", "d/dx e^x and a^x",
                "d/dx(eˣ) = eˣ;  d/dx(e^{kx}) = k·e^{kx};  d/dx(aˣ) = aˣ ln a (a>0)",
                "a = ভিত্তি base (a>0); k = ধ্রুবক constant",
                "differentiate e^x");
        a(l, bn, cBn, cEn, "d/dx ln x ও logₐx (টেবিল)", "d/dx ln x and log_a x (table)",
                "d/dx(lnx) = 1/x (x>0);  d/dx(logₐx) = 1/(x ln a);  d/dx(ln|f(x)|)=f′(x)/f(x)",
                "x > 0; a = ভিত্তি base",
                "differentiate ln(x)");
        a(l, bn, cBn, cEn, "d/dx sin x ও cos x", "d/dx sin x and cos x",
                "d/dx(sin x) = cos x;  d/dx(cos x) = −sin x;  d/dx(sin kx)=k cos kx",
                "x রেডিয়ানে x in radians; k = ধ্রুবক",
                "differentiate sin(x)");
        a(l, bn, cBn, cEn, "d/dx tan x ও cot x", "d/dx tan x and cot x",
                "d/dx(tan x) = sec²x;  d/dx(cot x) = −cosec²x",
                "x রেডিয়ানে; tan-এ x≠(2n+1)π/2",
                "differentiate tan(x)");
        a(l, bn, cBn, cEn, "d/dx sec x ও cosec x", "d/dx sec x and cosec x",
                "d/dx(sec x) = sec x tan x;  d/dx(cosec x) = −cosec x cot x",
                "x রেডিয়ানে x in radians",
                "differentiate sec(x)");
        a(l, bn, cBn, cEn, "d/dx sin⁻¹x ও cos⁻¹x", "d/dx sin^-1 x and cos^-1 x",
                "d/dx(sin⁻¹x) = 1/√(1−x²);  d/dx(cos⁻¹x) = −1/√(1−x²)  (−1<x<1)",
                "শর্ত |x|<1 condition",
                "differentiate asin(x)");
        a(l, bn, cBn, cEn, "d/dx tan⁻¹x ও cot⁻¹x", "d/dx tan^-1 x and cot^-1 x",
                "d/dx(tan⁻¹x) = 1/(1+x²);  d/dx(cot⁻¹x) = −1/(1+x²)",
                "x যেকোনো বাস্তব any real x",
                "differentiate atan(x)");
        a(l, bn, cBn, cEn, "d/dx sec⁻¹x ও cosec⁻¹x", "d/dx sec^-1 x and cosec^-1 x",
                "d/dx(sec⁻¹x) = 1/(|x|√(x²−1));  d/dx(cosec⁻¹x) = −1/(|x|√(x²−1))  (|x|>1)",
                "শর্ত |x|>1 condition",
                "differentiate asin(2x)");
        a(l, bn, cBn, cEn, "d/dx sinh, cosh, tanh", "d/dx sinh, cosh, tanh",
                "d/dx(sinh x)=cosh x;  d/dx(cosh x)=sinh x;  d/dx(tanh x)=sech²x=1−tanh²x",
                "x = চলক variable",
                "differentiate sinh(x)");
        a(l, bn, cBn, cEn, "d/dx sinh⁻¹, cosh⁻¹, tanh⁻¹", "d/dx inverse hyperbolic",
                "d/dx(sinh⁻¹x)=1/√(x²+1);  d/dx(cosh⁻¹x)=1/√(x²−1) (x>1);\nd/dx(tanh⁻¹x)=1/(1−x²) (|x|<1)",
                "শর্তসমূহ formula-তে conditions as shown",
                "differentiate cosh(x)");
        a(l, bn, cBn, cEn, "গুণফলের নিয়ম (টেবিল)", "Product rule (table)",
                "(uv)′ = u′v + uv′;  (uvw)′ = u′vw + uv′w + uvw′",
                "u, v, w = x-এর ফাংশন functions of x",
                "differentiate x*sin(x)");
        a(l, bn, cBn, cEn, "ভাগফলের নিয়ম (টেবিল)", "Quotient rule (table)",
                "(u/v)′ = (u′v − uv′)/v²  (v≠0)",
                "u, v = x-এর ফাংশন; v≠0",
                "differentiate sin(x)/x");
        a(l, bn, cBn, cEn, "চেইন রুল (টেবিল)", "Chain rule (table)",
                "dy/dx = (dy/du)(du/dx);  d/dx f(g(x)) = f′(g(x))·g′(x)",
                "y=f(u), u=g(x)",
                "differentiate sin(3x)");
        a(l, bn, cBn, cEn, "প্যারামেট্রিক অন্তরজ", "Parametric differentiation",
                "x=f(t), y=g(t) হলে dy/dx = (dy/dt)/(dx/dt)  (dx/dt≠0);\nd²y/dx² = d/dt(dy/dx) ÷ (dx/dt)",
                "t = প্যারামিটার parameter",
                "differentiate sin(x^2)");
        a(l, bn, cBn, cEn, "অন্তর্নিহিত অন্তরজ", "Implicit differentiation",
                "F(x,y)=0-কে x-এর সাপেক্ষে অন্তরীকরণ করে dy/dx বের করতে হয়;\nযেমন x²+y²=r² ⇒ dy/dx = −x/y",
                "y = x-এর অন্তর্নিহিত ফাংশন implicit function",
                "differentiate x^2+y^2");
        a(l, bn, cBn, cEn, "লগারিদমিক অন্তরজ", "Logarithmic differentiation",
                "y=[f(x)]^{g(x)} হলে ln y = g(x)·ln f(x), তারপর অন্তরীকরণ;\nযেমন d/dx(xˣ) = xˣ(lnx+1) (x>0)",
                "x > 0 শর্ত condition",
                "differentiate x^x");
        a(l, bn, cBn, cEn, "উচ্চতর অন্তরজ: sin, cos, e^{ax}", "Higher derivatives: sin, cos, e^ax",
                "dⁿ/dxⁿ(sin x) = sin(x+nπ/2);  dⁿ/dxⁿ(cos x) = cos(x+nπ/2);\ndⁿ/dxⁿ(e^{ax}) = aⁿe^{ax}",
                "n = অন্তরজের ক্রম order; a = ধ্রুবক",
                "second derivative sin(x)");
        a(l, bn, cBn, cEn, "উচ্চতর অন্তরজ: ln x ও 1/x", "Higher derivatives: ln x and 1/x",
                "dⁿ/dxⁿ(lnx) = (−1)ⁿ⁻¹(n−1)!/xⁿ (x>0);  dⁿ/dxⁿ(1/x) = (−1)ⁿn!/xⁿ⁺¹",
                "n = ক্রম order (n≥1); x≠0",
                "differentiate 1/x");
        a(l, bn, cBn, cEn, "চরম মানের শর্ত (টেবিল)", "Maxima/minima conditions (table)",
                "f′(x₀)=0 ও f″(x₀)<0 ⇒ স্থানীয় সর্বোচ্চ;  f″(x₀)>0 ⇒ স্থানীয় সর্বনিম্ন;\nf″(x₀)=0 হলে চিহ্ন-পরীক্ষা দরকার",
                "x₀ = চরম বিন্দু stationary point",
                "differentiate -x^2+6x-5");
        a(l, bn, cBn, cEn, "স্পর্শক ও অভিলম্বের সমীকরণ (টেবিল)", "Tangent & normal equations (table)",
                "স্পর্শক: y−y₀ = f′(x₀)(x−x₀);  অভিলম্ব: y−y₀ = −(x−x₀)/f′(x₀)",
                "(x₀,y₀) = স্পর্শবিন্দু point of contact",
                "tangent to y=x^2 at x=3");
        a(l, bn, cBn, cEn, "পরিবর্তনের হার (টেবিল)", "Rate of change (table)",
                "dy/dt = (dy/dx)(dx/dt);  বেগ v=ds/dt;  ত্বরণ a=dv/dt",
                "s = সরণ; v = বেগ; a = ত্বরণ; t = সময়",
                "differentiate x^3-3x");
        a(l, bn, cBn, cEn, "রোলের উপপাদ্য ও ল্যাগ্রাঞ্জের MVT", "Rolle's theorem & Lagrange MVT",
                "রোল: f(a)=f(b) হলে কোনো c∈(a,b)-তে f′(c)=0;\nল্যাগ্রাঞ্জ: f′(c) = [f(b)−f(a)]/(b−a) কোনো c∈(a,b)-এর জন্য",
                "f [a,b]-তে অবিচ্ছিন্ন ও (a,b)-তে অন্তরীকরণযোগ্য continuous/differentiable",
                "limit sin(x)/x as x->0");

        // ================= Integration Table (25) =================
        cBn = "যোগজীকরণের টেবিল"; cEn = "Integration Table";
        a(l, bn, cBn, cEn, "∫xⁿ dx (n≠−1)", "Integral of x^n (n not -1)",
                "∫xⁿ dx = xⁿ⁺¹/(n+1) + C  (n≠−1);  ∫√x dx = (2/3)x^{3/2}+C;  ∫dx = x+C",
                "n = ঘাত power, শর্ত n≠−1; C = ধ্রুবক",
                "integrate x^7");
        a(l, bn, cBn, cEn, "∫dx/x", "Integral of 1/x",
                "∫(1/x) dx = ln|x| + C  (x≠0);  ∫f′(x)/f(x) dx = ln|f(x)| + C",
                "x≠0 শর্ত; C = ধ্রুবক",
                "integrate 1/x");
        a(l, bn, cBn, cEn, "∫eˣ ও ∫aˣ dx", "Integral of e^x and a^x",
                "∫eˣ dx = eˣ + C;  ∫e^{kx} dx = e^{kx}/k + C (k≠0);  ∫aˣ dx = aˣ/ln a + C (a>0, a≠1)",
                "a = ভিত্তি base; k≠0",
                "integrate e^x");
        a(l, bn, cBn, cEn, "∫sin x ও ∫cos x dx", "Integral of sin x and cos x",
                "∫sin x dx = −cos x + C;  ∫cos x dx = sin x + C;\n∫sin kx dx = −cos kx/k + C;  ∫cos kx dx = sin kx/k + C",
                "x রেডিয়ানে; k≠0",
                "integrate sin(x)");
        a(l, bn, cBn, cEn, "∫tan x ও ∫cot x dx", "Integral of tan x and cot x",
                "∫tan x dx = ln|sec x| + C = −ln|cos x| + C;  ∫cot x dx = ln|sin x| + C",
                "x রেডিয়ানে x in radians",
                "integrate tan(x)");
        a(l, bn, cBn, cEn, "∫sec x ও ∫cosec x dx", "Integral of sec x and cosec x",
                "∫sec x dx = ln|sec x + tan x| + C;  ∫cosec x dx = ln|cosec x − cot x| + C",
                "x রেডিয়ানে x in radians",
                "integrate sec(x) from 0 to 1");
        a(l, bn, cBn, cEn, "∫sec²x ও ∫cosec²x dx", "Integral of sec^2 x and cosec^2 x",
                "∫sec²x dx = tan x + C;  ∫cosec²x dx = −cot x + C",
                "x রেডিয়ানে x in radians",
                "integrate sec(x)^2");
        a(l, bn, cBn, cEn, "∫sec x tan x ও ∫cosec x cot x", "Integral of sec x tan x etc.",
                "∫sec x tan x dx = sec x + C;  ∫cosec x cot x dx = −cosec x + C",
                "x রেডিয়ানে x in radians",
                "integrate sec(x)*tan(x) from 0 to 1");
        a(l, bn, cBn, cEn, "∫dx/(a²+x²)", "Integral of 1/(a^2+x^2)",
                "∫dx/(a²+x²) = (1/a)tan⁻¹(x/a) + C  (a≠0)",
                "a = ধ্রুবক constant (a≠0)",
                "integrate 1/(4+x^2)");
        a(l, bn, cBn, cEn, "∫dx/√(a²−x²)", "Integral of 1/sqrt(a^2-x^2)",
                "∫dx/√(a²−x²) = sin⁻¹(x/a) + C  (|x|<a)",
                "শর্ত |x|<a condition; a>0",
                "integrate 1/sqrt(1-x^2)");
        a(l, bn, cBn, cEn, "∫dx/(x²−a²) ও ∫dx/(a²−x²)", "Integral of 1/(x^2-a^2) and 1/(a^2-x^2)",
                "∫dx/(x²−a²) = (1/2a)ln|(x−a)/(x+a)| + C;\n∫dx/(a²−x²) = (1/2a)ln|(a+x)/(a−x)| + C = (1/a)tanh⁻¹(x/a)+C (|x|<a)",
                "a≠0; দ্বিতীয়টিতে |x|<a",
                "integrate 1/(x^2-1)");
        a(l, bn, cBn, cEn, "∫√(a²−x²) dx", "Integral of sqrt(a^2-x^2)",
                "∫√(a²−x²) dx = (x/2)√(a²−x²) + (a²/2)sin⁻¹(x/a) + C  (|x|≤a)",
                "শর্ত |x|≤a condition",
                "integrate sqrt(1-x^2) from 0 to 1");
        a(l, bn, cBn, cEn, "∫√(a²+x²) ও ∫√(x²−a²) dx", "Integral of sqrt(a^2+x^2) etc.",
                "∫√(a²+x²) dx = (x/2)√(a²+x²) + (a²/2)ln|x+√(a²+x²)| + C;\n∫√(x²−a²) dx = (x/2)√(x²−a²) − (a²/2)ln|x+√(x²−a²)| + C (|x|>a)",
                "দ্বিতীয়টিতে |x|>a condition",
                "integrate sqrt(x^2+1) from 0 to 1");
        a(l, bn, cBn, cEn, "∫dx/√(x²+a²) ও ∫dx/√(x²−a²)", "Integral of 1/sqrt(x^2+a^2) etc.",
                "∫dx/√(x²+a²) = ln|x+√(x²+a²)| + C = sinh⁻¹(x/a)+C;\n∫dx/√(x²−a²) = ln|x+√(x²−a²)| + C = cosh⁻¹(x/a)+C (|x|>a)",
                "দ্বিতীয়টিতে |x|>a condition",
                "integrate 1/(1+x^2)");
        a(l, bn, cBn, cEn, "∫ln x dx (টেবিল)", "Integral of ln x (table)",
                "∫ln x dx = x ln x − x + C  (x>0)",
                "x > 0 শর্ত; C = ধ্রুবক",
                "integrate ln(x)");
        a(l, bn, cBn, cEn, "∫sin²x ও ∫cos²x dx", "Integral of sin^2 x and cos^2 x",
                "∫sin²x dx = x/2 − sin2x/4 + C;  ∫cos²x dx = x/2 + sin2x/4 + C",
                "x রেডিয়ানে x in radians",
                "integrate sin(x)^2");
        a(l, bn, cBn, cEn, "∫eˣ sin x ও ∫eˣ cos x", "Integral of e^x sin x and e^x cos x",
                "∫e^{ax}sin bx dx = e^{ax}(a sin bx − b cos bx)/(a²+b²) + C;\n∫e^{ax}cos bx dx = e^{ax}(a cos bx + b sin bx)/(a²+b²) + C",
                "a, b = ধ্রুবক constants",
                "integrate e^x*sin(x)");
        a(l, bn, cBn, cEn, "খণ্ডায়ন ও ILATE (টেবিল)", "By parts & ILATE (table)",
                "∫u dv = uv − ∫v du;  u বাছাই: ILATE (Inverse, Log, Algebraic, Trig, Exponential)",
                "u, v = x-এর ফাংশন functions",
                "integrate x*cos(x)");
        a(l, bn, cBn, cEn, "প্রতিস্থাপন পদ্ধতি", "Substitution method",
                "∫f(g(x))g′(x) dx = ∫f(u) du  (u=g(x));  যেমন ∫2x/(x²+1)dx = ln(x²+1)+C",
                "u = প্রতিস্থাপিত চলক substituted variable",
                "integrate 2x/(x^2+1)");
        a(l, bn, cBn, cEn, "আংশিক ভগ্নাংশের আকার (টেবিল)", "Partial fraction forms (table)",
                "P/[(x−a)(x−b)] = A/(x−a)+B/(x−b);  P/(x−a)² = A/(x−a)+B/(x−a)²;\nP/[(x−a)(x²+bx+c)] = A/(x−a)+(Bx+C)/(x²+bx+c)",
                "A, B, C = নির্ণেয় ধ্রুবক constants to find",
                "integrate 1/(x^2-1)");
        a(l, bn, cBn, cEn, "নির্দিষ্ট যোগজের ধর্ম (টেবিল)", "Definite integral properties (table)",
                "∫ₐᵇf = −∫ᵦᵃf;  ∫ₐᵇf = ∫ₐᶜf+∫ᶜᵇf;  ∫ₐᵃf = 0;\nকিং-এর ধর্ম: ∫₀ᵃf(x)dx = ∫₀ᵃf(a−x)dx",
                "a, b, c = সীমা limits",
                "integrate sin(x) from 0 to pi");
        a(l, bn, cBn, cEn, "জোড়-বিজোড় ও পর্যায়ক্রমিক যোগজ", "Even/odd & periodic integrals",
                "f জোড়: ∫₋ₐᵃf = 2∫₀ᵃf;  f বিজোড়: ∫₋ₐᵃf = 0;\nপর্যায় T হলে ∫₀^{nT}f = n∫₀ᵀf",
                "a = সীমা limit; T = পর্যায় period; n = পূর্ণসংখ্যা",
                "integrate x^2 from -1 to 1");
        a(l, bn, cBn, cEn, "বক্ররেখার নিচের ক্ষেত্রফল (টেবিল)", "Area under curve (table)",
                "A = ∫ₐᵇ|f(x)| dx;  y-অক্ষের সাপেক্ষে A = ∫|x| dy",
                "f(x) = বক্ররেখা curve; a, b = সীমা",
                "area under y=x^2 from 0 to 3");
        a(l, bn, cBn, cEn, "দুই বক্রের মধ্যবর্তী ক্ষেত্রফল", "Area between curves",
                "A = ∫ₐᵇ|f(x)−g(x)| dx  (a, b = ছেদবিন্দুর x-স্থানাঙ্ক)",
                "f, g = বক্ররেখাদ্বয় curves",
                "integrate (x-x^2) from 0 to 1");
        a(l, bn, cBn, cEn, "ঘূর্ণন আয়তন: চাকতি ও খোলস", "Volume of revolution: disc & shell",
                "চাকতি: V = π∫ₐᵇ[f(x)]²dx (x-অক্ষ);  খোলস: V = 2π∫ₐᵇx·f(x)dx (y-অক্ষ)",
                "f(x) = বক্ররেখা curve; a, b = সীমা limits",
                "pi*integrate x^2 from 0 to 2");

        for (Item it : l) {
            if (it.vars == null || it.vars.trim().isEmpty()) it.vars = varsFor(it.chapter, it.title);
        }
        return l;
    }

    /** Meaningful variable meanings for items added without explicit vars. */
    private static String varsFor(String chapter, String title) {
        String s = chapter + " " + title;
        if (s.contains("দ্বিঘাত") || s.contains("Quadratic") || s.contains("নিশ্চায়ক") || s.contains("Discriminant") || s.contains("মূলদ্বয়") || s.contains("Sum & product")) return "a, b, c = সহগ coefficients; x = চলক variable; α, β = মূল roots";
        if (s.contains("ঘন সমীকরণ") || s.contains("Cubic")) return "a, b, c, d = সহগ coefficients; α, β, γ = মূল roots";
        if (s.contains("AM–GM")) return "xᵢ = অঋণাত্মক সংখ্যা non-negative numbers; n = সংখ্যার পরিমাণ count";
        if (s.contains("দ্বিপদী") || s.contains("Binomial theorem") || s.contains("Binomial general")) return "n = ঘাত power; x, y = পদ terms; r = পদের সূচক term index";
        if (s.contains("সমান্তর") || s.contains("Arithmetic progression")) return "a = প্রথম পদ first term; d = সাধারণ অন্তর common difference; n = পদের সংখ্যা";
        if (s.contains("গুণোত্তর") || s.contains("Geometric progression")) return "a = প্রথম পদ first term; r = সাধারণ অনুপাত common ratio; n = পদের সংখ্যা";
        if (s.contains("লগারিদম") || s.contains("Logarithm") || s.contains("ভিত্তি পরিবর্তন") || s.contains("Change of base")) return "a = ভিত্তি base (a>0, a≠1); x, y > 0";
        if (s.contains("সূচক") || s.contains("Index")) return "a = ভিত্তি base; m, n = ঘাত exponents";
        if (s.contains("আংশিক") || s.contains("Partial fractions")) return "A, B, C = নির্ণেয় ধ্রুবক constants to find; x = চলক variable";
        if (s.contains("জটিল") || s.contains("Complex") || s.contains("ময়ভার") || s.contains("Moivre") || s.contains("ঘনমূল") || s.contains("Cube roots")) return "z = x+iy জটিল সংখ্যা; r = মডুলাস modulus; θ = আর্গুমেন্ট argument; i²=−1";
        if (s.contains("পর্যায়ক্রম") || s.contains("Permutation") || s.contains("সমাবেশ") || s.contains("Combination")) return "n = মোট বস্তু total objects; r = নির্বাচিত সংখ্যা chosen";
        if (s.contains("সম্ভাবনা") || s.contains("Probability") || s.contains("বেজ") || s.contains("Bayes") || s.contains("বিন্যাস") || s.contains("distribution")) return "P(A) = A ঘটনার সম্ভাবনা probability; n = পরীক্ষার সংখ্যা trials; p = সাফল্যের সম্ভাবনা; λ = গড় হার mean rate";
        if (s.contains("পরম মান") || s.contains("Modulus inequalities")) return "x = চলক variable; a > 0 ধ্রুবক constant";
        if (s.contains("ত্রিকোণমিতি") || s.contains("Trigonometry") || s.contains("অভেদ") || s.contains("identities") || s.contains("কোণ") || s.contains("angle") || s.contains("সাইন সূত্র") || s.contains("Sine rule") || s.contains("কোসাইন") || s.contains("Cosine") || s.contains("ত্রিভুজের ক্ষেত্রফল") || s.contains("Area of triangle") || s.contains("উচ্চতা") || s.contains("Height")) return "θ, A, B, C = কোণ angles; a, b, c = বাহু sides; R = পরিবৃত্তের ব্যাসার্ধ circumradius";
        if (s.contains("ক্যালকুলাস") || s.contains("Calculus") || s.contains("অন্তরীকরণ") || s.contains("Derivative") || s.contains("যোগজ") || s.contains("Integral") || s.contains("সীমা") || s.contains("limit") || s.contains("স্পর্শক") || s.contains("Tangent") || s.contains("সর্বোচ্চ") || s.contains("Maxima") || s.contains("বর্ধমান") || s.contains("Increasing") || s.contains("ক্ষেত্রফল") || s.contains("Area under") || s.contains("অন্তরক সমীকরণ") || s.contains("Differential")) return "x = চলক variable; f(x) = ফাংশন function; C = যোগজ ধ্রুবক constant of integration";
        if (s.contains("স্থানাঙ্ক") || s.contains("Coordinate") || s.contains("দূরত্ব") || s.contains("Distance") || s.contains("বিভাজন") || s.contains("Section") || s.contains("সরলরেখা") || s.contains("straight line") || s.contains("বৃত্ত") || s.contains("circle") || s.contains("পরাবৃত্ত") || s.contains("Parabola") || s.contains("উপবৃত্ত") || s.contains("Ellipse") || s.contains("অধিবৃত্ত") || s.contains("Hyperbola") || s.contains("কণিক") || s.contains("Conic")) return "(x,y) = বিন্দুর স্থানাঙ্ক coordinates; m = ঢাল slope; r = ব্যাসার্ধ radius; e = উৎকেন্দ্রিকতা eccentricity";
        if (s.contains("ভেক্টর") || s.contains("Vector") || s.contains("ডট") || s.contains("Dot") || s.contains("ক্রস") || s.contains("Cross") || s.contains("অভিক্ষেপ") || s.contains("Projection") || s.contains("ত্রিগুণফল") || s.contains("triple")) return "a, b, c = ভেক্টর vectors; θ = মধ্যবর্তী কোণ angle between them";
        if (s.contains("ম্যাট্রিক্স") || s.contains("Matri") || s.contains("নির্ণায়ক") || s.contains("Determinant") || s.contains("ক্রেমার") || s.contains("Cramer")) return "A, B = ম্যাট্রিক্স matrices; |A| = নির্ণায়ক determinant";
        if (s.contains("লব্ধি") || s.contains("Resultant") || s.contains("বিভাজন ও সাম্য") || s.contains("Resolution") || s.contains("ল্যামি") || s.contains("Lami") || s.contains("ঘর্ষণ") || s.contains("Friction") || s.contains("ভ্রামক") || s.contains("Moment")) return "P, Q, R, F = বল forces; θ, α = কোণ angles; μ = ঘর্ষণ গুণাঙ্ক friction coefficient; N = অভিলম্ব প্রতিক্রিয়া normal reaction";
        if (s.contains("গতির সমীকরণ") || s.contains("Equations of motion") || s.contains("মুক্ত পতন") || s.contains("Free fall") || s.contains("প্রাস") || s.contains("Projectile")) return "u = আদি বেগ initial velocity; v = শেষ বেগ final velocity; a = ত্বরণ acceleration; t = সময় time; s/h = সরণ/উচ্চতা; θ = নিক্ষেপ কোণ launch angle; g ≈ 9.8 m/s²";
        if (s.contains("নিউটন") || s.contains("Newton") || s.contains("সংঘর্ষ") || s.contains("collision")) return "m = ভর mass; F = বল force; p = ভরবেগ momentum; v, u = বেগ velocities";
        if (s.contains("বৃত্তীয়") || s.contains("Circular") || s.contains("ঘূর্ণন") || s.contains("Rotational")) return "r/R = ব্যাসার্ধ radius; ω = কৌণিক বেগ angular velocity; I = জড়তার ভ্রামক moment of inertia; τ = টর্ক torque";
        if (s.contains("মহাকর্ষ") || s.contains("Gravitation") || s.contains("মুক্তিবেগ") || s.contains("Escape")) return "G = মহাকর্ষ ধ্রুবক; M, m = ভর masses; r/R = দূরত্ব/ব্যাসার্ধ distance/radius";
        if (s.contains("কাজ") || s.contains("Work") || s.contains("স্প্রিং") || s.contains("Spring") || s.contains("SHM")) return "W = কাজ work; KE = গতিশক্তি; PE = বিভব শক্তি; P = ক্ষমতা power; k = স্প্রিং ধ্রুবক; A = বিস্তার amplitude; T = পর্যায়কাল period";
        if (s.contains("তরঙ্গ") || s.contains("Waves") || s.contains("শব্দ") || s.contains("Sound")) return "f = কম্পাঙ্ক frequency; λ = তরঙ্গদৈর্ঘ্য wavelength; v = বেগ speed; I = তীব্রতা intensity";
        if (s.contains("স্থিতিস্থাপকতা") || s.contains("Elasticity")) return "F = বল force; A = ক্ষেত্রফল area; L = দৈর্ঘ্য length; Y = ইয়ং গুণাঙ্ক Young's modulus";
        if (s.contains("তরল") || s.contains("Fluids")) return "P = চাপ pressure; ρ = ঘনত্ব density; h = গভীরতা depth; v = বেগ speed";
        if (s.contains("তাপ") || s.contains("Heat") || s.contains("গ্যাস") || s.contains("gas") || s.contains("কার্নো") || s.contains("Carnot") || s.contains("এনট্রপি") || s.contains("Entropy") || s.contains("বিকিরণ") || s.contains("Radiation") || s.contains("প্রসারণ") || s.contains("expansion") || s.contains("তাপগতিবিদ্যা") || s.contains("Thermodynamics") || s.contains("সমোষ্ণ") || s.contains("Isothermal")) return "Q = তাপ heat; T = কেলভিন তাপমাত্রা temperature (K); P = চাপ; V = আয়তন volume; n = মোল সংখ্যা; R = 8.314 J/(mol·K)";
        if (s.contains("দর্পণ") || s.contains("Mirror") || s.contains("লেন্স") || s.contains("lens") || s.contains("স্নেল") || s.contains("Snell") || s.contains("প্রিজম") || s.contains("Prism") || s.contains("ব্যতিচার") || s.contains("Interference") || s.contains("অপবর্তন") || s.contains("Diffraction") || s.contains("সমবর্তন") || s.contains("Polarization") || s.contains("অণুবীক্ষণ") || s.contains("Microscope")) return "f = ফোকাস দূরত্ব focal length; u, v = বস্তু ও প্রতিবিম্বের দূরত্ব; n = প্রতিসরাঙ্ক refractive index; λ = তরঙ্গদৈর্ঘ্য";
        if (s.contains("কুলম্ব") || s.contains("Coulomb") || s.contains("তড়িৎ ক্ষেত্র") || s.contains("Electric field") || s.contains("গাউস") || s.contains("Gauss") || s.contains("ধারক") || s.contains("Capacitor")) return "q, Q = চার্জ charge; r = দূরত্ব distance; E = তড়িৎ ক্ষেত্র; V = বিভব potential; C = ধারকত্ব capacitance";
        if (s.contains("ওহম") || s.contains("Ohm") || s.contains("রোধ") || s.contains("resistor") || s.contains("কিরশফ") || s.contains("Kirchhoff") || s.contains("হুইটস্টোন") || s.contains("Wheatstone")) return "V = বিভব পার্থক্য voltage; I = তড়িৎ current; R = রোধ resistance; ε = তড়িচ্চালক বল emf";
        if (s.contains("চৌম্বক") || s.contains("Magnetic") || s.contains("বায়ো") || s.contains("Biot") || s.contains("ফ্যারাডে") || s.contains("Faraday") || s.contains("পরিবর্তী") || s.contains("Alternating") || s.contains("অনুনাদ") || s.contains("Resonance") || s.contains("ট্রান্সফরমার") || s.contains("Transformer")) return "B = চৌম্বক ক্ষেত্র magnetic field; I = তড়িৎ current; Φ = ফ্লাক্স flux; L = আবেশাঙ্ক inductance; f = কম্পাঙ্ক frequency";
        if (s.contains("ফোটন") || s.contains("Photon") || s.contains("আলোক তড়িৎ") || s.contains("Photoelectric") || s.contains("ব্রগলি") || s.contains("de Broglie") || s.contains("বোর") || s.contains("Bohr") || s.contains("তেজস্ক্রিয়") || s.contains("Radioactivity") || s.contains("ভর-শক্তি") || s.contains("Mass") || s.contains("আপেক্ষিকতা") || s.contains("Relativity") || s.contains("অর্ধপরিবাহী") || s.contains("Semiconductor")) return "h = প্ল্যাঙ্ক ধ্রুবক; λ = তরঙ্গদৈর্ঘ্য; f = কম্পাঙ্ক; c = আলোর বেগ speed of light; T½ = অর্ধায়ু half-life";
        if (s.contains("মোল") || s.contains("Mole") || s.contains("ঘনমাত্রা") || s.contains("Molarity") || s.contains("লঘুকরণ") || s.contains("Dilution") || s.contains("শতকরা") || s.contains("Percent") || s.contains("সীমাবদ্ধ") || s.contains("Limiting") || s.contains("জারণ") || s.contains("Oxidation") || s.contains("সংখ্যাগত") || s.contains("Colligative")) return "n = মোল সংখ্যা moles; m = ভর mass; M = মোলার ভর/মোলারিটি; C = ঘনমাত্রা concentration";
        if (s.contains("pH") || s.contains("Ka") || s.contains("বাফার") || s.contains("Buffer") || s.contains("Ksp") || s.contains("আর্দ্রবিশ্লেষণ") || s.contains("hydrolysis") || s.contains("টাইট্রেশন") || s.contains("Titration") || s.contains("Kp")) return "[H⁺], [OH⁻] = ঘনমাত্রা (mol/L); K_a, K_b, K_sp = সাম্য ধ্রুবক equilibrium constants; C = ঘনমাত্রা";
        if (s.contains("হেস") || s.contains("Hess") || s.contains("গিবস") || s.contains("Gibbs") || s.contains("হার") || s.contains("Rate") || s.contains("আরহেনিয়াস") || s.contains("Arrhenius") || s.contains("তড়িৎবিশ্লেষণ") || s.contains("electrolysis") || s.contains("কোষ বিভব") || s.contains("Cell potential") || s.contains("পরিবাহিতা") || s.contains("Conductance")) return "ΔH = এনথালপি পরিবর্তন; ΔG = মুক্ত শক্তি পরিবর্তন; T = কেলভিন তাপমাত্রা; k = হার ধ্রুবক rate constant; F = 96485 C/mol";
        if (s.contains("বর্ণালি") || s.contains("spectrum") || s.contains("কোয়ান্টাম") || s.contains("Quantum") || s.contains("ইলেকট্রন বিন্যাস") || s.contains("Electron configuration") || s.contains("অনিশ্চয়তা") || s.contains("uncertainty") || s.contains("পর্যায় সারণি") || s.contains("Periodic") || s.contains("সংকরায়ণ") || s.contains("Hybridization") || s.contains("বন্ধন ক্রম") || s.contains("Bond order") || s.contains("জৈব") || s.contains("Organic")) return "n = প্রধান কোয়ান্টাম সংখ্যা principal quantum number; Z = পারমাণবিক সংখ্যা atomic number; λ = তরঙ্গদৈর্ঘ্য wavelength";
        return "x = চলক variable; ধ্রুবকসমূহ সূত্রে উল্লেখিত constants as in formula";
    }
}
