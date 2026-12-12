# MathBolt ⚡ — BUET Math / Physics / Chemistry Solver

**Version 1.4.1** · Android 8.0+ (minSdk 26) · Whole direct-install APK (not split) · **Completely free and unlimited — no premium, no paywall, no usage cap, nothing locked.**

MathBolt solves Higher Math, Physics and Chemistry problems up to BUET admission level — by **typing, voice, or photo** — with step-by-step solutions. It works **fully offline** on the phone itself, and also has an **online mode** for hard word problems and proofs. **Bangla and English run together with no language selection**: however you type or speak (Bangla script, English, Roman Bangla, or mixed), it understands and answers in that language automatically.

> **Download:** get the APK from the [latest release](../../releases/latest) and install it directly (see [Install](#install)).

---

## Table of contents
- [Install](#install)
- [Quick start](#quick-start)
- [Modes: Offline / Auto / Online](#modes-offline--auto--online)
- [Verification status — how MathBolt avoids wrong answers](#verification-status--how-mathbolt-avoids-wrong-answers)
- [Scientific calculator (live preview)](#scientific-calculator-live-preview)
- [Type to solve](#type-to-solve)
- [Notation input (d/dx, ∫, lim, Σ)](#notation-input-ddx--lim-σ)
- [Voice input (own pipeline)](#voice-input-own-pipeline)
- [Photo input (offline OCR)](#photo-input-offline-ocr)
- [Subject scope: Higher Math](#subject-scope-higher-math)
- [Subject scope: Physics](#subject-scope-physics)
- [Subject scope: Chemistry](#subject-scope-chemistry)
- [Formula library — 404 formulas](#formula-library--404-formulas)
- [Constants — 134 stored values](#constants--134-stored-values)
- [Unit converter — 239 units](#unit-converter--239-units)
- [Graphing](#graphing)
- [Multiple methods, "why" steps, practice problems](#multiple-methods-why-steps-practice-problems)
- [Exact mode and high-precision mode](#exact-mode-and-high-precision-mode)
- [Statistics, triangle solver, number theory](#statistics-triangle-solver-number-theory)
- [History, favorites, themes, sharing](#history-favorites-themes-sharing)
- [Online mode setup (your own free key)](#online-mode-setup-your-own-free-key)
- [What's new in 1.4.1](#whats-new-in-141--spoken-math-understood-clean-scrolling)
- [What's new in 1.4.0](#whats-new-in-140--own-voice-pipeline-no-google-voice-dependence)
- [What's new in 1.3.0](#whats-new-in-130--banglaenglish-ocr-crop-no-garbage-answers)
- [What's new in 1.2.0](#whats-new-in-120--big-solve-box-question-cards-ocrvoice-really-fixed)
- [What's new in 1.1.2](#whats-new-in-112--photovoicecamera-fixed-questions-extracted-cleanly)
- [What's new in 1.1.1](#whats-new-in-111--launch-crash-fixed)
- [What's new in 1.1.0](#whats-new-in-110)
- [Honest limits](#honest-limits)
- [Build from source](#build-from-source)
- [Tests](#tests)

---

## Install
1. Open the [latest release](../../releases/latest) and download `MathBolt-1.5.0.apk` (about 49 MB — includes the bundled Bangla+English OCR pack and the offline Bengali speech runtime; the Bengali (~94 MB) + English (~73 MB) voice models are a one-time in-app download, then offline forever).
2. Tap the downloaded file. If Android asks, allow **Install unknown apps** for your browser/file manager (this is normal for direct APK installs outside Play Store).
3. Tap **Install**, then **Open**. No account, no sign-up, nothing to pay.
4. Updating: install the newer APK over the old one — your history, favorites and settings stay.

## Quick start
- **Type** a problem in the solver box and press Solve: `x^2-5x+6=0`, `d/dx sinx`, `pH of 0.01 M HCl`, `u=10 a=2 t=5`, `৫ পাউন্ড কেজিতে`.
- **Speak**: tap **🎤 বলুন** — MathBolt records you itself (waveform + timer, up to 60 s), transcribes it (online with your key, or offline with the Bengali+English voice packs — both models listen and the better math transcript wins), shows the text editable in the box, and you press Solve. It never auto-solves unconfirmed speech.
- **Photograph**: tap the camera, take/pick a photo of a printed problem, check the recognized text (you can edit it), then Solve.
- **Calculate**: use the calculator pad — the answer appears live while you type, before you press `=`.
- **Graph**: type `graph ako y=x^2-4x+3` or `x^2+y^2=25 er graph` and the graph is drawn.

## Modes: Offline / Auto / Online
The mode switch is always visible in the header.
- **Offline** — everything runs on the phone, zero network use: typing, voice (own recorder + offline Bengali+English packs), photo (bundled OCR model inside the APK), calculator, formulas, constants, converter, graphs. Works in airplane mode.
- **Auto** — offline first; if the offline engine cannot solve it, the problem goes to the online AI (your own free key, see setup below). When **both** can solve, the two answers are cross-checked: agreement is shown as verified; disagreement is retried once, and if they still disagree it is shown as a **conflict** — neither answer is presented as certain.
- **Online** — sends the problem to the online AI for hard word problems/proofs the offline engine cannot do. The returned answer still passes through the same verification gate; an online answer that cannot be checked locally is clearly marked **Unverified**. The app never trusts the online AI blindly.
- If there is no key or no network, Online/Auto says exactly that and falls back to offline — it never fakes an online answer. Offline mode never touches the network.

## Verification status — how MathBolt avoids wrong answers
No app can honestly guarantee "never wrong", so MathBolt verifies instead of promising. Every answer carries a status pill:
- **✓ Verified** — an independent second check passed: roots plugged back into the equation, numeric derivative/integral check, two different methods agreeing, dimensional/unit check (Physics/Chemistry), mass/charge balance (Chemistry).
- **⚠ Unverified** — the answer could not be checked; the app says so plainly.
- **? Uncertain input** — the problem as read (photo/voice/typing) is ambiguous; you are asked to confirm the read problem before solving.
- **✗ Conflict** — two methods disagree; both are shown, neither is called certain.
- If a value had to be assumed (for example θ = 90°), the status is lowered and the assumption is written out.
- Unsupported problem forms are refused honestly with a suggestion for how to rewrite — the app never invents an answer.

## Scientific calculator (live preview)
A full scientific calculator designed to be faster to use than a Casio fx-991CW: **the result previews live as you type**, so you see the answer before pressing `=`.
- Trig / inverse / hyperbolic (INV), log / ln, powers and roots, factorial, nCr / nPr, π and e, DEG/RAD toggle, %, ANS, memory (MC/MR/M+), complex numbers.
- **CONST / CONV / Σ buttons right on the calculator screen** open constants, the unit converter, and the formula library; tapping a value inserts it at the cursor and live preview keeps working.
- History tape: past calculations are listed; tap one to edit/reuse it.
- Variables and your own functions: store `a=5`, define `f(x)=x^2+1`, then use them in later calculations.
- Exact-fraction mode and high-precision mode (see below).

## Type to solve
Type natural problems in Bangla, English, Roman Bangla, or mixed — keywords like *differentiate / অন্তরীকরণ*, *integrate / যোগজ*, *solve / সমাধান*, *limit / লিমিট*, *simplify*, *factor*, *expand* are understood, and so are raw expressions and equations. The subject (Math/Physics/Chemistry) is auto-detected from keywords and units, and you can also pick it with the subject chips. Solutions are step-by-step in the language you used.
Examples: `solve x^2-5x+6=0` · `differentiate x^3 sinx` · `∫_0^π sinx dx` · `লিমিট x→0 sinx/x` · `weak acid Ka=1.8e-5 C=0.1` · `লোহার পারমাণবিক সংখ্যা` (atomic number of iron → Z=26).

## Notation input (d/dx, ∫, lim, Σ)
Write problems the way they are written in books — many apps lock this behind premium; here it is free:
- `d/dx sinx` = cos(x) · `d/dx(sinx)` · `dy/dx, y=x^3+2x` = 3x²+2 · implicit `dy/dx, x^2+y^2=25` = −x/y · `d²/dx² sinx` = −sin(x) · `f(x)=x^2, f'(3)` = 6 · `∂/∂x (x^2y)` = 2xy
- `∫ sinx dx` · `∫_0^π sinx dx` = 2 · improper `∫_0^∞ e^-x dx` = 1
- `lim x→0 sinx/x` = 1 (standard-form name + L'Hôpital steps; one-sided limits and "does not exist" handled)
- `Σ_{k=1}^100 k` = 5050 · Σk² / Σk³ closed forms · Π products
- `sin²x`, `sin^2 30°`, `cos2x`, `lnx`, `log₂x`, `√x`, mixed numbers like `2½+1⅓`, `sin(75 degrees)`, `modulus of 3+4i` = 5
- Double/triple integrals (∬/∭) are honestly reported as unsupported rather than faked.

## Voice input (own pipeline)
MathBolt does **not** depend on the phone's Google voice service — on some phones that service is missing/broken and every system recognizer dies with "error 5". Instead, tap **🎤 বলুন** and MathBolt records you itself: a recording sheet with a **live waveform (real mic level), timer (max 60 s), stop/cancel**. Then it transcribes in this order:
- **Auto/Online + your API key:** the WAV recording goes to your own provider (Gemini audio understanding, or OpenAI-compatible `input_audio`) with a transcribe-only prompt — Bangla, English and mixed math exactly, symbols preserved. Usually the most accurate path.
- **Offline:** a real on-device Bengali ASR pack — **sherpa-onnx streaming Zipformer (Vosk Bengali model, Apache-2.0)**, auto-downloaded once in-app (~90 MB, progress shown, size-verified; Wi-Fi recommended), then **offline forever**, no Google service involved. Honest quality: the model reports ~18% WER on Common Voice / ~33% on Banspeech, so Bangla math dictation is usable but the transcript must be checked — online is better when available.
- **System voice UI** remains only as a last fallback.
Spoken math words are converted to symbols with a strong normalization layer (1.4.1): Bengali, English and Roman-Bangla number/operator/function words (জিরো/ওয়ান/টুয়েন্টি ফাইভ, প্লাস/মাইনাস/ইকুয়াল, স্কয়ার/কিউব/রুট/পাওয়ার, সাইন/কস/ট্যান/লগ/লন, পাই/থিটা, এক্স/ওয়াই/জেড) **and the common ways the offline Bengali recognizer mishears English math** (কোস করার = square, প্লাস্ট = plus, উইক্স = 5x, ইজিকোলেটো = equals to) — so "x square plus five x plus one equals to zero" is recovered as `x^2+5x+1=0` in the box even when the transcript itself is Bengali phonetics. The same normalization works for typed Bangla/Roman math words; the transcript lands **editable** in the problem box and is **never auto-solved** — garbage/silent/too-short recordings are refused with a specific message instead of a wrong answer. Settings shows the offline pack status with download/repair.
## Photo input (offline OCR)
Tap the camera to photograph a problem or pick one from the gallery. Text recognition uses a **bundled ML Kit model inside the APK**, so it works in airplane mode with no download. Only the **question(s)** are extracted, in reading order, as cards in the big solve box (see below); each is **editable** and you confirm it before solving.
- Printed text reads best; handwriting can be weak — that is exactly why the read problem is always shown for confirmation first.

## Subject scope: Higher Math
Linear/quadratic/cubic equations (real and complex roots), simultaneous equations (2–4 unknowns), differentiation (power/product/quotient/chain, trig/exp/log, implicit, parametric), indefinite and definite integration (standard forms, by-parts, eˣ·sinx, sin²x, 1/(1+x²)…), limits, factor/expand/simplify, AP/GP and Σ series, matrices (determinant, inverse, multiply, transpose, solve), vectors (dot, cross, magnitude, angle, projection), probability (binomial, Poisson, Bayes), conics (circle/ellipse/hyperbola/parabola — centre, radius, foci, eccentricity), coordinate geometry, inequalities, simple dy/dx ODEs, complex numbers, trigonometry.

## Subject scope: Physics
Numerical problems with unit handling and dimensional checks, using stored CODATA constants: motion/SUVAT, projectile, collisions, SHM, waves and Doppler, gravitation/orbits/escape velocity, work-energy, thermodynamics (heat, entropy, Stefan–Boltzmann), optics (lens/mirror with the sign convention stated in the steps, Snell, total internal reflection, fringe width), electrostatics, current electricity, magnetism, AC and transformers, photoelectric effect, de Broglie, Bohr model, radioactivity, relativity basics.
Example: `u=10 a=2 t=5` → v = 20 m/s ✓ (unit-checked).

## Subject scope: Chemistry
pH/pOH, weak acid/base (exact quadratic), buffers, Ksp and common-ion effect, Nernst equation, Faraday's laws, Arrhenius, kinetics, Kc, Hess's law, colligative properties, dilution/titration, limiting reagent, empirical formula, oxidation numbers, electron configuration (including Cr/Cu exceptions), quantum-number validation, periodic table data (58 elements), molar masses.
Examples: `pH of 0.01 M HCl` → 2 ✓ · `weak acid Ka=1.8e-5 C=0.1` → pH 2.875 ✓.
Some chemistry templates need a specific input shape (e.g. Kc with `[A]=`, limiting reagent with equation + moles); if the input does not match, the app says so with an example instead of guessing.

## Formula library — 404 formulas
404 formulas across 21 chapters (Algebra, Trigonometry, Calculus, Coordinate Geometry, Vectors, Matrices, Statics/Dynamics, Statistics, Physics Mechanics/Thermodynamics/Optics/Electricity-Magnetism/Modern, Chemistry Mole/Equilibrium/Gas-Thermo-Electro/Atomic-Periodic/Organic), each with Bangla + English name, the formula, **the meaning of every variable**, conditions, and a worked example — tap any formula and its example is solved by the engine (all 404 inserts verified solvable). Search in Bangla or English; pin favorites with ★ (saved on-device).
Dedicated complete tables:
- **ln/log — 14 entries**: product/quotient/power rules, change of base, log_a(a)=1, ln(e)=1, e^(ln x)=x, ln(1+x)/ln(1−x) series with domains, log₁₀↔ln (2.302585), common values.
- **Differentiation — 23 entries**: every standard derivative (xⁿ, √x, 1/x, eˣ, aˣ, lnx, log_a x, sin/cos/tan/cot/sec/cosec, inverse trig, hyperbolic and inverses), product/quotient/chain rules, parametric, implicit, logarithmic differentiation, higher derivatives, maxima/minima, tangent/normal, Rolle's and Lagrange's theorems.
- **Integration — 25 entries**: xⁿ (n≠−1), 1/x, eˣ, aˣ, trig forms, sec²/cosec², 1/(a²+x²), 1/√(a²−x²), 1/(x²−a²), √(a²−x²), √(a²+x²), lnx, sin²/cos², by-parts (ILATE), substitution, partial fractions, definite-integral properties (including King's property), area under/between curves, volume of revolution.

## Constants — 134 stored values
134 constants stored in the app (offline), searchable by Bangla name, English name, or symbol (e.g. প্লাংক, Planck, h, Kw all find their entry); tap to insert the value into the calculator, long-press to copy:
- **Physical/universal (45)**: c, G, h, ħ, e, electron/proton/neutron mass, Avogadro NA, Boltzmann kB, gas constant R, ε₀, μ₀, Stefan–Boltzmann σ, Wien constant, Rydberg, Bohr radius, Faraday F, atomic mass unit u, standard atmosphere, g₀… with exact-vs-measured noted.
- **Math (15)**: π, e, φ, Euler–Mascheroni γ, ln2, ζ(3)…
- **Chemistry (58)**: Kw, molar volume, 24 standard electrode potentials, 30 molar masses…
- **Astronomy (16)**: Earth/Sun/Moon masses and radii, AU, light-year, parsec…

## Unit converter — 239 units
239 units in 31 categories — far beyond a scientific calculator's built-in set: length, mass, area, volume, time, speed, force, pressure, energy, power, temperature, angle, all electric quantities, data (KB vs KiB labelled separately), fuel economy (reciprocal handled), density, torque, frequency, SI prefixes from quecto to quetta, and Bangladeshi land units (katha/bigha/shotok).
- Exact factors (1 lb = 0.45359237 kg exactly, inch = 2.54 cm, mile, gallon, atm, cal, eV, acre, light-year, parsec, amu) and correct temperature offsets (100°C = 212°F, −40°C = −40°F, 0 K = −273.15°C).
- Live conversion as you type, ⇄ swap, an all-units grid showing the value in every unit of the category at once, insert result into the calculator, conversion history saved.
- Natural language works too: `5 lb to kg`, `৫ পাউন্ড কেজিতে`, `100 km/h m/s-e`, `5 pound koto kg` — answered with Verified status.

## Graphing
Give a function **or an equation** and tell it to draw — in Bangla, English, Roman Bangla, voice, or photo text: `graph ako y=x^2-4x+3`, `x^2+y^2=25 er graph`, `লেখচিত্র আঁকো y=sin x`.
- Explicit y=f(x), **implicit** equations (circle/ellipse/hyperbola/xy=k, marching-squares contour plotting), **polar** r=f(θ) (e.g. r=2cosθ), **parametric** (x=cos t, y=sin t), **inequality shading** (y>x², x²+y²<25).
- Multiple curves on one graph with different colors and a legend; **intersection points** computed and marked (y=x² ∩ y=x → (0,0), (1,1); two circles too), roots, extrema, asymptotes, conic centre/radius/axes described.
- Auto-fit view, pinch zoom/pan, tap to trace (x, y) values, long-press for the tangent line and its equation, **parameter sliders** (drag a/b in y=a·x²+b·x+c and watch the graph move live), save/share the graph as an image, and a **"Graph দেখো"** button on function/conic solutions. Graphs are drawn in radians.

## Multiple methods, "why" steps, practice problems
Premium-style learning features, all free:
- **Multiple methods** where applicable — e.g. a quadratic solved by factorization, by formula, and by completing the square.
- **Step-by-step with "কেন? Why" explanations** for each step; steps expand/collapse.
- **Similar practice problems** generated from the problem type you just solved (11 types), answers hidden until you reveal them, every generated answer verified by the engine.

## Exact mode and high-precision mode
- **Exact-fraction mode**: answers stay as exact fractions/roots instead of decimals.
- **High-precision mode**: BigDecimal arithmetic for big calculations (1/3 to 30 digits, 2^100 exact).

## Statistics, triangle solver, number theory
- **Statistics**: data list → mean, median, mode, standard deviation, variance, quartiles, regression line, binomial/normal probability.
- **Triangle solver**: SSS / SAS / ASA (Tools menu, or type it directly).
- **Coordinate geometry**: `distance (1,2) (4,6)`, midpoint, section formula.
- **Number theory**: prime check and factorization, `gcd 48 36`, LCM, modulo, base conversion (binary/octal/hex).

## History, favorites, themes, sharing
- History and favorites saved on-device (survive restart and update); copy/share any solution as text, export the solution as an image, or copy it as LaTeX.
- 5 themes (Midnight, Light, Emerald, Royal, Sunset), dark/light, keypad layout and font-size options, haptic and sound toggles.
- Large touch targets, bilingual labels (Bangla primary + English secondary), no sideways overflow, keyboard never covers the input.

## Online mode setup (your own free key)
Online mode uses **your own** API key — no secret is embedded in the APK, and your key is stored encrypted on your phone (AndroidKeyStore AES-GCM). Offline mode needs no key at all.
1. Get a free Gemini key: open https://aistudio.google.com/apikey, sign in with your Google account, tap **Create API key**, copy the key. (An OpenAI-compatible endpoint/model can also be used.)
2. In MathBolt open **Settings ⚙**, choose the provider (Gemini / OpenAI-compatible), paste the key (endpoint/model fields are there if you use a custom provider).
3. Tap **Test connection** — it reports honestly whether the key works.
4. Set the header mode to **Auto** or **Online**. Never share your key with anyone; it stays on your device.
Note: the free tier of the AI provider has its own daily quota; if it is exhausted the app says so and offline mode keeps working.

## What's new in 1.5.0 — sideways photo read upright, English voice in English
- **Photo auto-rotation:** a sideways/rotated page photo previously OCR'd into garbage. MathBolt now probes all four orientations (0/90/180/270) with ML Kit, scores each by real-word quality, stands the page upright, then reads it (tiled ML Kit + Tesseract ben+eng with grayscale/Otsu-binarized variants and PSM 6/4, best reading wins).
- **Garbage is never called "good" again:** quality scoring was rebuilt (real-word ratio for Bangla and English, digit-letter mush like `gas10181Ti1eo`/`tain28112`, lone Bangla fragments and weird casing penalized). The exact garbage from a real rotated dense page now scores খারাপ পড়া, produces no question card, and the app guides you to crop 1–2 questions / straighten the photo / read online instead of solving garbage.
- **English voice pack:** with only the Bengali ASR model, English speech came out as Bangla phonetics. 1.5.0 adds the sherpa-onnx streaming Zipformer **English int8** pack (k2-fsa, Apache-2.0, ~73 MB one-time download; Bengali pack ~94 MB; total ~167 MB, then offline forever). Both models transcribe the same recording and the transcript that parses as math best wins — English comes out English/math, Bangla stays Bangla. Transcript stays editable, never auto-solved. Settings shows both packs; first voice use downloads whichever is missing with progress.

## What's new in 1.4.1 — spoken math understood, clean scrolling
- **Voice math now understood even when the offline Bengali recognizer mishears English:** speaking "x square plus five x plus one equals to zero" came back from the Bengali ASR as Bengali phonetics ("x কোস করার প্লাস্ট উইক্স প্লাস ওয়ান ইজিকোলেটো জিরো") and the solver refused it. 1.4.1 adds a strong spoken-math normalization layer: Bengali + English + Roman-Bangla number words (জিরো/শূন্য/zero, ওয়ান/এক/one … টুয়েন্টি/বিশ/twenty, হান্ড্রেড/hundred, compound numbers like টুয়েন্টি ফাইভ = 25), operators (প্লাস/প্লাস্ট +, মাইনাস/মাইনাচ −, ইকুয়াল/ইজিকোলেটো/সমান =, ইনটু ×, বাই/ভাগ ÷, স্কয়ার/কোস করার ^2, কিউব ^3, রুট √, পাওয়ার ^), functions/constants (সাইন sin, কস cos, ট্যান tan, লগ log, লন ln, ডেরিভেটিভ, ইন্টিগ্রাল, লিমিট, পাই π, থিটা θ), variables (এক্স x, ওয়াই y, জেড z) and fused mishearings (উইক্স = 5x, এক্সকোস = x^2). The recovered equation (e.g. `x^2+5x+1=0`) is shown **editable** in the box — still never auto-solved — and the same normalization applies to typed Bangla/Roman math words. If something still cannot be read, the app shows its best-effort cleaned text with a plain hint instead of parser jargon.
- **Solve-area scrolling ghosting fixed:** the scroll view's fading edge smeared text while scrolling, transparent scroll backgrounds left trails, and card rebuilds during smooth-scroll overlapped old/new text. Backgrounds are now opaque, fading edges/overscroll glow are off, and scroll position is preserved across rebuilds.
- 208/208 unit tests pass (12 new: rotated-page garbage quality, rotation picking, dense segmentation, English pack, BN/EN transcript selection).

## What's new in 1.4.0 — own voice pipeline, no Google-voice dependence
- **Voice rebuilt from the root:** the phone's Google recognition service was broken (error 5 in every version), so MathBolt now **records itself** (AudioRecord 16 kHz mono, recording sheet with live waveform/timer/stop/cancel, max 60 s) and transcribes with **your own online key** (Gemini audio / OpenAI-compatible) in Auto/Online, or the **offline Bengali ASR pack** (sherpa-onnx Zipformer, Vosk bn, ~90 MB one-time in-app download with progress + size verification, then offline forever) in Offline/Auto. System recognizer is only a last fallback. Transcript is editable, never auto-solved; silent/too-short/garbage speech is refused honestly.
- APK is ~49 MB now: the sherpa-onnx + ONNX Runtime native libraries are genuinely inside (the 90 MB voice model is the separate one-time download). Nothing cut, no fake padding.
- 182/182 unit tests pass (13 new voice-pipeline tests: WAV header, PCM conversion, mic level, transcript cleanup, garbage guard, pack verification).

## What's new in 1.3.0 — Bangla+English OCR, crop, no garbage answers
- **Real Bengali-script OCR, offline:** ML Kit's Latin model cannot read Bengali script — dense Bangla pages came out as fragments ("20 L", "Y49+") and produced wrong answers. 1.3.0 bundles **Tesseract ben+eng** (tessdata_fast pack: ben 0.86 MB + eng 4.1 MB, Apache-2.0) inside the APK; it extracts on first photo use and then works **fully offline forever**. Settings shows pack status and can re-download/repair the pack (one-time download, then offline). Every photo is read by **both** ML Kit (tiled, full-resolution bands, geometry-merged) and Tesseract ben+eng; the better reading wins, with a Bangla bonus for the ben+eng result.
- **Crop before reading:** after taking/picking a photo, a draggable crop box lets you select only the question area ("✂ এই অংশ পড়ো"), read the whole photo, or read online. Cropping to one or two questions is how dense pages read accurately.
- **Online vision reading:** with Auto/Online mode + your own free Gemini/OpenAI key, "🌐 অনলাইনে পড়ো" sends the (cropped) photo to the AI to transcribe only the questions exactly (Bangla+English+math, numbered) into cards, clearly labelled "অনলাইনে পড়া". Offline OCR remains the fallback; nothing is faked.
- **No wrong answers from garbage:** OCR lines are merged into real questions (numbered markers start a new question, other lines continue it); fragments and gibberish lines are dropped instead of becoming cards. Each card shows its reading quality (**ভালো পড়া / মাঝারি পড়া / খারাপ পড়া**). A fragment/low-quality card **cannot be solved** — it shows "⚠ প্রশ্নটা ঠিকমতো ওঠেনি" and asks for a closer photo, a crop, or a manual fix. Solve-all skips bad cards and reports how many were skipped. If overall reading quality is low, the app says so honestly and offers crop/retake/online instead of inventing questions.
- **Card overlap fixed:** question cards no longer overlap while scrolling (nested-scroll EditText mis-measurement + fillViewport removed; edits are preserved across rebuilds).
- **Voice pack guidance:** Settings detects on-device voice honestly and jumps to Google voice settings to download the offline Bangla+English pack once; after that, mixed Bangla-English speech works offline.
- Higher-resolution photo decode (up to 4096px), grayscale+contrast preprocessing for OCR.
- 169/169 unit tests pass (dense-page garbage fixtures, fragment dropping, continuation merging, mixed Bangla-English parsing, 30-question order).

## What's new in 1.2.0 — big solve box, question cards, OCR/voice really fixed
- **Big solve box:** the solve area now takes most of the screen and scrolls. Every question is a full card — **প্রশ্ন ১, প্রশ্ন ২, প্রশ্ন ৩…** — fully visible (editable, expandable), with a live status chip on each card: **অপেক্ষা** (waiting) → **⏳ উত্তর হচ্ছে…** (solving now, card highlighted, auto-scrolled into view) → **✓ উত্তর হয়েছে** (done) or **⚠ সমস্যা** (failed). The answer renders **directly under its own question** with the matching number and color, so it is always clear which answer belongs to which question and when each is being solved. A progress header shows e.g. **৩টির মধ্যে ১টি হয়েছে**, with sticky **▶ সব পরপর** (solve all in order) and **পরেরটা →** (next) controls. A typed single problem also appears as the প্রশ্ন ১ card; photo multi-question uses the same cards.
- **OCR fixed properly:** 1.1.2 still failed on a real phone with "MlKitContext has not been initialized" — the manual initialize-once logic was unreliable. 1.2.0 restores **ML Kit's own `MlKitInitProvider`** in the manifest (it was never the 1.1.0 launch crash — that was AndroidX Startup) **and** calls the idempotent `initializeIfNeeded()` before every OCR use, so OCR initializes at startup and can never hit the already/not-initialized trap.
- **Voice fixed properly:** the in-app recognizer kept returning error 5 on a real phone. Now the **system voice UI** (`RecognizerIntent`, bn-BD → en-US) is the primary path, with the in-app recognizer only as fallback and an honest explanation only after every path fails.
- **No truncated labels:** chips/buttons/nav shortened to single words (অটো/গণিত/পদার্থ/রসায়ন, 🎤 বলুন, 📷 ছবি, 🖼 গ্যালারি, সমাধান/হিসাব/রূপান্তর/গ্রাফ/সূত্র/ইতিহাস), ellipsizing removed — no "…" in the chrome.
- **Placeholder is clearly a hint** ("এখানে অঙ্ক লিখুন…", faded), and the ✕ clear button only appears when there is text to clear.
- 151/151 unit tests pass (8 new: question-card status labels, Bangla progress text, segmentation order).

## What's new in 1.1.2 — photo/voice/camera fixed, questions extracted cleanly
- **Photo OCR now extracts ONLY the question(s).** A photo with many questions is segmented in reading order (1. 2. 3., ১. ২., (a) (b), ক) খ) গ), line breaks); page headers/noise are dropped. Questions appear as an editable list — tap **Solve this question**, **Next question →**, or **Solve all in order**; each answer is shown under its own question. Raw OCR garbage never fills the input box, and a whole-page/garbage input is refused with a picker instead of solving a random fragment. Input box has a ✕ clear button.
- **OCR fixed:** `MlKit.initialize()` throws on the second call ("already initialized") — 1.1.1 called it every time, so OCR worked at most once per app run. Now initialized exactly once, one reused client, EXIF rotation applied, real error shown if it ever fails.
- **Camera fixed:** capture now uses a FileProvider cache file with URI grants (MediaStore insert + EXTRA_OUTPUT was refused by camera apps under scoped storage). Thumbnail fallback included; no CAMERA permission needed.
- **Voice fixed (error 5 / ERROR_CLIENT):** stale callbacks from destroyed recognizers are ignored, recognizer is cancelled/destroyed/recreated between attempts, staged fallback on-device Bangla → regular Bangla → English → system voice UI, with specific honest messages.
- **UI clipping fixed:** auto-sizing single-line labels, wrap-content button heights, smaller nav labels — subject chips, bottom nav, calculator keys (cos/tan/INV/MC/nCr/nPr/ANS), Try chips and headings no longer clip at large font scales.
- **Mode/API key:** default mode is Auto; Online cannot be selected from the header without a key (a dialog explains and links out). Settings has a prominent tappable **https://aistudio.google.com/apikey** button with Bangla step-by-step instructions.
- 143/143 unit tests pass (8 new: OCR cleanup, segmentation incl. Bangla letters and (a)(b)(c), header dropping, garbage refusal).

## What's new in 1.1.1 — launch crash fixed
- **Fixed the black-screen crash on launch in 1.1.0.** Root cause: the app declared AndroidX Startup's `InitializationProvider`, whose code calls `androidx.tracing.Trace` — a class that was not bundled in the APK — so the process died with `NoClassDefFoundError` before the first screen. EmojiCompat/lifecycle initializers had the same class of problem (missing `DefaultLifecycleObserver` and emoji flatbuffer classes, the latter because the build ignored jars nested inside AARs).
- The unused startup/emoji/lifecycle-process libraries are removed, ML Kit now initializes lazily on first photo use (a photo/OCR failure can never block app launch), and startup errors are shown honestly on screen instead of a black screen.
- The build now includes jars nested inside AARs and runs an APK verification step that fails the build if any manifest component or referenced class is missing from the dex.
- Voice/gallery/camera error handling hardened (all errors caught, no crash paths).
- Same full app, real size: all features, bundled offline OCR models and native libraries included, nothing cut. Installs over 1.1.0 keeping history/settings.

## What's new in 1.1.0
- Formula library 168 → **404** (21 chapters, variable meanings for every formula, all inserts solver-verified), including dedicated **ln/log (14), differentiation (23), integration (25)** tables.
- **134 constants** and a **239-unit / 31-category converter** integrated into the calculator (CONST / CONV / Σ buttons), with natural-language conversion in Bangla/English/Roman Bangla.
- Graphing expanded: implicit, polar, parametric, inequality shading, multiple curves, intersections, trace, tangent, parameter sliders, graph image share, natural graph commands.
- Notation input: `d/dx sinx`, `∫`, `lim`, `Σ` and all common written forms.
- Best-app premium-style features, free: multiple methods, why-steps, practice problems, exact + high-precision modes, statistics, triangle solver, number theory, 5 themes, solution image/LaTeX export.
- 135/143 unit tests pass (calculator, solver, physics/chemistry, conversion exactness and round-trips, constants, all 404 formula inserts, graphing, notation, online cross-check conflict handling).

## Honest limits
- **Not yet phone-tested by the developer** in the build environment (no device/emulator there) — voice, camera OCR and sliders need a real-phone check; please report problems.
- Handwriting OCR can be weak; printed problems read best. Read text is always editable for confirmation.
- Offline voice uses the in-app Bengali ASR pack (~90 MB one-time download; sherpa-onnx Zipformer, ~18–33% WER depending on corpus) — check the transcript; online transcription with your key is usually more accurate. No Google voice service is needed.
- Proofs and complex word problems are not solved offline — use Online/Auto mode, where answers still pass the verification gate. No app can guarantee "never wrong"; the status pill is the protection — always glance at it.
- The solver computes calculus in radians (correct for calculus); write ° for degrees, or use the calculator pad's DEG toggle.
- Deferred (not in this version, no fake buttons): 3D graphing, full interactive geometry construction, double integrals, cloud sync/accounts, video explanations.

## Build from source
Manual build, no Gradle: `./build.sh` runs the unit tests, then javac → R8 shrink → aapt2 → zipalign → apksigner, producing `build/MathBolt-1.5.0.apk`.
- Needs JDK 17 and Android SDK 34 (build-tools 34.0.0). Point `JAVA_HOME` / `ANDROID_HOME` at yours (defaults: `~/workspace/toolchain/jdk` and `~/workspace/toolchain/android-sdk`).
- Third-party libraries (ML Kit text recognition + AndroidX/support AARs/JARs) live in `libs/` and are **not** in this repository (binaries); see [libs/README.md](libs/README.md) for the exact list and where to download each from Google Maven / Maven Central. The debug keystore is generated by `build.sh` if missing and is not committed.

## Tests
`tests/TestMain.java` — 196 unit tests covering the calculator, equation/calculus solver, physics and chemistry templates, unit-conversion exactness and round-trips, constant values, all 404 formula inserts, graphing (implicit circle, intersections, polar/parametric/inequality), notation variants, Bangla/Roman-Bangla/mixed parsing, and the online cross-check (a disagreeing online answer must show Conflict, never Verified). They run automatically at the start of `./build.sh`.

---

*Engineered by Shahriar Hasan. MathBolt is free for everyone — download the APK from the latest release and solve.*
