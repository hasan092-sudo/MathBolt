package com.shahriar.mathbolt;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.speech.*;
import android.text.*;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.*;
import java.util.*;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

/** MathBolt — BUET Math/Physics/Chemistry Solver.
 *  Bangla + English together, no language selection: answer language follows
 *  the language of the problem automatically. */
public class MainActivity extends Activity {
    // theme
    boolean dark = true;
    int BG, CARD, CARD2, INK, MUTED, ACCENT, ACCENT2, LINE, GOOD, WARN, BAD;
    SharedPreferences prefs;
    String mode = "offline"; // offline | auto | online
    String subject = "auto";
    int tab = 0;
    FrameLayout content;
    LinearLayout navBar;
    TextView modePill;
    // solve tab state
    EditText problemInput;
    LinearLayout resultBox;
    // big solve box (v1.2.0): question cards Q1/Q2/... with live status
    static class QCard {
        int idx, status = Solver.Q_WAITING;
        String question = "";
        int quality = 100;        // OCR reading quality 0..100 (typed = 100)
        String source = "typed";  // typed | ocr | online-vision
        Solution sol;
        LinearLayout cardView, answerBox;
        TextView statusChip;
        EditText field;
    }
    java.util.List<QCard> qCards = new ArrayList<>();
    TextView qProgress;
    LinearLayout qControls;
    ScrollView solveScroll;
    int voiceStage = 0; // 0 system bn, 1 system en, 2 in-app
    Solution lastSolution;
    String lastProblem = "";
    // calculator state
    String calcExpr = "";
    double ans = 0, memory = 0;
    boolean inv = false, deg = true;
    TextView calcDisplay, calcPreview;
    LinearLayout calcKeys;
    // graph
    EditText graphInput;
    GraphView graphView;
    TextView graphInfo;
    // converter state
    String convCat = "mass", convFromId = "lb", convToId = "kg", convValue = "5";
    String libMode = "formulas"; // formulas | constants
    // history
    List<String[]> history = new ArrayList<>(); // problem, answer, status, fav, time
    // premium UI state (v1.1.0): themes, calc session/tape, graph sliders
    String themeName = "midnight"; // midnight | light | emerald | royal | sunset
    boolean exactMode = false;
    MathExtras.Session calcSession;
    String calcMsg = ""; // one-shot session result shown in preview
    LinearLayout tapeBox, sliderBox;
    java.util.Map<Character, Double> paramVals = new java.util.LinkedHashMap<>();
    // voice/photo
    int voiceGen = 0;
    Uri cameraUri;
    java.io.File cameraFile;
    TextRecognizer ocrClient;
    static final int REQ_CAMERA = 11, REQ_GALLERY = 12, REQ_AUDIO = 13, REQ_CAM_PERM = 14, REQ_VOICE = 15;

    int dp(float v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            initUi();
        } catch (Throwable t) {
            // Never black-screen: show the real error honestly instead of dying.
            android.util.Log.e("MathBolt", "startup failed", t);
            TextView err = new TextView(this);
            err.setText("MathBolt চালু হতে সমস্যা হয়েছে · Startup problem\n\n"
                + t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage())
                + "\n\nঅ্যাপটি বন্ধ করে আবার খুলুন। সমস্যা থাকলে এই লেখাটির ছবি পাঠান।");
            err.setTextColor(0xFFF2F4FF); err.setTextSize(16); err.setPadding(48, 64, 48, 48);
            err.setBackgroundColor(0xFF0B1020);
            setContentView(err);
        }
    }
    void initUi() {
        prefs = getSharedPreferences("mathbolt", MODE_PRIVATE);
        dark = prefs.getBoolean("dark", true);
        themeName = prefs.getString("themeName", dark ? "midnight" : "light");
        exactMode = prefs.getBoolean("exactMode", false);
        ensureSession();
        mode = prefs.getString("mode", "auto");
        if (!mode.equals("offline") && !mode.equals("auto") && !mode.equals("online")) mode = "auto";
        if (mode.equals("online") && getApiKey().isEmpty()) {
            mode = "auto"; prefs.edit().putString("mode", mode).apply();
        }
        loadHistory();
        buildRoot();
        showTab(0);
    }

    void palette() {
        // Premium themes — all free/unlimited, no paywall (Photomath/Symbolab-style
        // customization, own implementation). Contrast kept >=4.5:1 for body text
        // (mobile-design-android + ui_design_impeccable craft-floor).
        switch (themeName) {
            case "light":
                BG = 0xFFF4F6FF; CARD = 0xFFFFFFFF; CARD2 = 0xFFE8ECFF; INK = 0xFF141A33; MUTED = 0xFF4A5278;
                ACCENT = 0xFFB96A00; ACCENT2 = 0xFF0B7A6E; LINE = 0xFFD5DBF5; dark = false; break;
            case "emerald":
                BG = 0xFF061410; CARD = 0xFF0C211A; CARD2 = 0xFF123128; INK = 0xFFEDFFF6; MUTED = 0xFF9CC9B4;
                ACCENT = 0xFF34D399; ACCENT2 = 0xFFFBBF24; LINE = 0xFF1E4A3A; dark = true; break;
            case "royal":
                BG = 0xFF120826; CARD = 0xFF1D1038; CARD2 = 0xFF2A1850; INK = 0xFFF5EFFF; MUTED = 0xFFB9A8DE;
                ACCENT = 0xFFC084FC; ACCENT2 = 0xFF38BDF8; LINE = 0xFF3B2570; dark = true; break;
            case "sunset":
                BG = 0xFF1C0F0A; CARD = 0xFF2A1810; CARD2 = 0xFF3A2115; INK = 0xFFFFF3E8; MUTED = 0xFFD8B49A;
                ACCENT = 0xFFFF8A3D; ACCENT2 = 0xFFFFD166; LINE = 0xFF52301D; dark = true; break;
            default: // midnight (original dark)
                BG = 0xFF0B1020; CARD = 0xFF151B31; CARD2 = 0xFF1C2440; INK = 0xFFF2F4FF; MUTED = 0xFF9AA3C7;
                ACCENT = 0xFFFFB300; ACCENT2 = 0xFF2DD4BF; LINE = 0xFF2A3358; dark = true; break;
        }
        GOOD = 0xFF22C55E; WARN = 0xFFF59E0B; BAD = 0xFFEF4444;
    }
    // customization prefs (all free): keypad height, font size, haptic, sound
    int keyHeightDp() { return prefs.getString("keyHeight", "comfortable").equals("compact") ? 48 : 60; }
    boolean fontLarge() { return prefs.getBoolean("fontLarge", false); }
    float stepSp() { return fontLarge() ? 18f : 16f; }
    void keyFeedback() {
        if (prefs.getBoolean("haptic", true)) {
            try {
                Vibrator vib = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                if (vib != null) vib.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE));
            } catch (Throwable ignored) {}
        }
        if (prefs.getBoolean("sound", false)) {
            try { getWindow().getDecorView().playSoundEffect(SoundEffectConstants.CLICK); }
            catch (Throwable ignored) {}
        }
    }
    void ensureSession() {
        if (calcSession != null) return;
        calcSession = new MathExtras.Session();
        try {
            String raw = prefs.getString("calcSession", "");
            if (!raw.isEmpty()) calcSession.deserialize(raw);
        } catch (Throwable ignored) {}
    }
    void persistSession() {
        ensureSession();
        try { prefs.edit().putString("calcSession", calcSession.serialize()).apply(); }
        catch (Throwable ignored) {}
    }

    GradientDrawable round(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(radius));
        return g;
    }
    GradientDrawable roundStroke(int color, int stroke, float radius) {
        GradientDrawable g = round(color, radius);
        g.setStroke(dp(1), stroke);
        return g;
    }
    TextView tv(String text, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        t.setLineSpacing(0, 1.15f);
        return t;
    }
    Button btn(String text, int bg, int fg, float sp) {
        Button b = new Button(this);
        b.setText(text); b.setTextSize(sp); b.setTextColor(fg);
        b.setBackground(round(bg, 14));
        b.setAllCaps(false);
        b.setMinHeight(dp(48)); b.setMinWidth(0); b.setMinimumWidth(0);
        b.setPadding(dp(6), dp(8), dp(6), dp(8));
        b.setGravity(Gravity.CENTER);
        b.setLineSpacing(0, 1.05f);
        if (text.length() <= 26) {
            b.setSingleLine(true); b.setEllipsize(null);
            try { b.setAutoSizeTextTypeUniformWithConfiguration(dp(8), dp((int) sp), dp(1),
                TypedValue.COMPLEX_UNIT_PX); } catch (Throwable ignored) {}
        } else { b.setMaxLines(3); }
        return b;
    }
    TextView fit(TextView t, float minSp) {
        t.setSingleLine(true); t.setEllipsize(null);
        try { t.setAutoSizeTextTypeUniformWithConfiguration(dp((int) minSp),
            dp((int) (t.getTextSize() / getResources().getDisplayMetrics().scaledDensity)), dp(1),
            TypedValue.COMPLEX_UNIT_PX); } catch (Throwable ignored) {}
        return t;
    }
    LinearLayout col() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    LinearLayout.LayoutParams lp(int w, int h, float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, weight);
        return p;
    }
    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    void buildRoot() {
        palette();
        LinearLayout root = col();
        root.setBackgroundColor(BG);
        root.setFitsSystemWindows(true);
        // header
        LinearLayout header = row();
        header.setPadding(dp(16), dp(12), dp(12), dp(6));
        TextView bolt = tv("⚡", 26, ACCENT, true);
        header.addView(bolt);
        LinearLayout titles = col();
        titles.setPadding(dp(8), 0, 0, 0);
        titles.addView(tv("MathBolt", 22, INK, true));
        titles.addView(fit(tv("BUET · HSC", 12, MUTED, false), 9));
        header.addView(titles, lp(0, -2, 1));
        modePill = tv("", 12, BG, true);
        modePill.setPadding(dp(10), dp(7), dp(10), dp(7)); fit(modePill, 9);
        modePill.setBackground(round(ACCENT2, 20));
        modePill.setOnClickListener(v -> cycleMode());
        header.addView(modePill);
        Button settings = btn("⚙", CARD, INK, 18);
        settings.setMinWidth(dp(48));
        LinearLayout.LayoutParams sp = lp(dp(48), dp(48), 0); sp.leftMargin = dp(8);
        settings.setOnClickListener(v -> showSettings());
        header.addView(settings, sp);
        root.addView(header);
        updateModePill();

        content = new FrameLayout(this);
        root.addView(content, lp(-1, 0, 1));

        navBar = row();
        navBar.setBackgroundColor(CARD);
        navBar.setPadding(dp(2), dp(4), dp(2), dp(10));
        String[][] tabs = {{"সমাধান"}, {"হিসাব"}, {"রূপান্তর"}, {"গ্রাফ"}, {"সূত্র"}, {"ইতিহাস"}};
        String[] icons = {"✎", "⌗", "⇄", "∿", "Σ", "☰"};
        for (int i = 0; i < tabs.length; i++) {
            final int idx = i;
            LinearLayout item = col();
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(2), dp(6), dp(2), dp(4));
            TextView ic = tv(icons[i], 18, MUTED, true); ic.setGravity(Gravity.CENTER);
            TextView lb = fit(tv(tabs[i][0], 12, MUTED, true), 9); lb.setGravity(Gravity.CENTER);
            item.addView(ic); item.addView(lb);
            item.setTag(new TextView[]{ic, lb});
            item.setOnClickListener(v -> showTab(idx));
            navBar.addView(item, lp(0, -2, 1));
        }
        root.addView(navBar);
        setContentView(root);
    }

    void updateModePill() {
        String label = mode.equals("offline") ? "অফলাইন" : mode.equals("auto") ? "অটো" : "অনলাইন";
        modePill.setText(label);
        modePill.setBackground(round(mode.equals("offline") ? ACCENT2 : ACCENT, 20));
    }
    void cycleMode() {
        if (mode.equals("auto") && getApiKey().isEmpty()) {
            new AlertDialog.Builder(this)
                .setTitle("Online মোডে API key লাগবে")
                .setMessage("এখনো কোনো API key বসানো নেই, তাই Online মোড চালু করা হয়নি — Auto মোডেই আছে (অফলাইন উত্তর চলবে)।\n\nফ্রি key নিতে নিচের লিংকে যান, key তৈরি করে ⚙ Settings-এ বসান।")
                .setPositiveButton("🔗 ফ্রি key নিন", (d, w) -> openApiKeyPage())
                .setNegativeButton("⚙ Settings", (d, w) -> showSettings())
                .setNeutralButton("বন্ধ", null).show();
            return;
        }
        mode = mode.equals("offline") ? "auto" : mode.equals("auto") ? "online" : "offline";
        prefs.edit().putString("mode", mode).apply();
        updateModePill();
        toast(mode.equals("offline") ? "Offline মোড: ইন্টারনেট ছাড়াই সব চলবে, নেটওয়ার্ক ব্যবহার হবে না।"
            : mode.equals("auto") ? "Auto মোড: আগে অফলাইন, না পারলে অনলাইন (key থাকলে), দুটো মিলিয়ে যাচাই।"
            : "Online মোড: নিজের API key দিয়ে AI; উত্তর যাচাইয়ের অবস্থাসহ দেখাবে।");
        if (tab == 0) showTab(0);
    }

    void showTab(int idx) {
        tab = idx;
        for (int i = 0; i < navBar.getChildCount(); i++) {
            View item = navBar.getChildAt(i);
            TextView[] parts = (TextView[]) item.getTag();
            int c = i == idx ? ACCENT : MUTED;
            for (TextView p : parts) p.setTextColor(c);
            item.setBackground(i == idx ? round(CARD2, 14) : null);
        }
        content.removeAllViews();
        switch (idx) {
            case 0: content.addView(solveScreen()); break;
            case 1: content.addView(calcScreen()); break;
            case 2: content.addView(convertScreen()); break;
            case 3: content.addView(graphScreen()); break;
            case 4: content.addView(formulasScreen()); break;
            case 5: content.addView(historyScreen()); break;
        }
    }
    ScrollView scroll(View v) {
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        s.setBackgroundColor(BG);
        s.setVerticalFadingEdgeEnabled(false);
        s.setHorizontalFadingEdgeEnabled(false);
        s.setOverScrollMode(View.OVER_SCROLL_NEVER);
        s.addView(v);
        return s;
    }

// ================= SOLVE (big box, v1.2.0) =================
    // Compact input on top; the MAJORITY of the screen is one big scrollable
    // solve area holding question cards Q1/Q2/Q3... — every question fully
    // visible, each with a live status chip (অপেক্ষা / উত্তর হচ্ছে… /
    // ✓ উত্তর হয়েছে / সমস্যা), its answer directly underneath with the same
    // number, a progress header, sticky solve-all/next controls, and
    // auto-scroll to the question currently being solved.
    View solveScreen() {
        LinearLayout page = col();
        page.setPadding(dp(14), dp(4), dp(14), dp(8));
        LinearLayout chips = row();
        chips.setPadding(0, dp(2), 0, dp(6));
        String[][] subs = {{"auto", "অটো"}, {"math", "গণিত"}, {"physics", "পদার্থ"}, {"chemistry", "রসায়ন"}};
        for (String[] sub : subs) {
            Button c = btn(sub[1], subject.equals(sub[0]) ? ACCENT : CARD, subject.equals(sub[0]) ? 0xFF1A1200 : INK, 14);
            LinearLayout.LayoutParams p = lp(0, dp(44), 1); p.rightMargin = dp(6);
            c.setOnClickListener(v -> { subject = sub[0]; showTab(0); });
            chips.addView(c, p);
        }
        page.addView(chips);

        LinearLayout inputCard = col();
        inputCard.setBackground(roundStroke(CARD, LINE, 18));
        inputCard.setPadding(dp(12), dp(6), dp(8), dp(8));
        problemInput = new EditText(this);
        problemInput.setHint("এখানে অঙ্ক লিখুন…");
        problemInput.setHintTextColor((MUTED & 0x00FFFFFF) | 0x99000000);
        problemInput.setTextColor(INK);
        problemInput.setTextSize(17);
        problemInput.setBackground(null);
        problemInput.setMinLines(1); problemInput.setMaxLines(3);
        problemInput.setGravity(Gravity.CENTER_VERTICAL);
        if (!lastProblem.isEmpty() && lastProblem.length() <= 300) problemInput.setText(lastProblem);
        LinearLayout inputRow = row();
        inputRow.addView(problemInput, lp(0, -2, 1));
        final Button clearBtn = btn("✕", CARD2, BAD, 18);
        clearBtn.setContentDescription("মুছুন");
        clearBtn.setVisibility(problemInput.getText().toString().isEmpty() ? View.GONE : View.VISIBLE);
        clearBtn.setOnClickListener(v -> {
            if (problemInput.getText().toString().isEmpty()) return;
            problemInput.setText(""); lastProblem = ""; lastSolution = null;
            qCards.clear(); refreshQCards();
            toast("মুছে ফেলা হয়েছে");
        });
        problemInput.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence a, int b, int c, int d) {}
            public void onTextChanged(CharSequence a, int b, int c, int d) {
                clearBtn.setVisibility(a.toString().trim().isEmpty() ? View.GONE : View.VISIBLE);
            }
            public void afterTextChanged(Editable e) {}
        });
        inputRow.addView(clearBtn, lp(dp(48), dp(48), 0));
        inputCard.addView(inputRow);
        LinearLayout actions = row();
        Button voice = btn("🎤 বলুন", CARD2, INK, 15);
        Button photo = btn("📷 ছবি", CARD2, INK, 15);
        Button gallery = btn("🖼 গ্যালারি", CARD2, INK, 15);
        voice.setOnClickListener(v -> startVoice());
        photo.setOnClickListener(v -> startCamera());
        gallery.setOnClickListener(v -> startGallery());
        LinearLayout.LayoutParams ap = lp(0, dp(48), 1); ap.rightMargin = dp(6);
        actions.addView(voice, ap);
        LinearLayout.LayoutParams ap2 = lp(0, dp(48), 1); ap2.rightMargin = dp(6);
        actions.addView(photo, ap2);
        actions.addView(gallery, lp(0, dp(48), 1));
        inputCard.addView(actions);
        page.addView(inputCard);

        LinearLayout solveRow = row();
        solveRow.setPadding(0, dp(8), 0, dp(2));
        Button solve = btn("⚡ সমাধান", ACCENT, 0xFF1A1200, 18);
        solve.setOnClickListener(v -> doSolve());
        LinearLayout.LayoutParams slp = lp(0, dp(54), 1.6f); slp.rightMargin = dp(6);
        solveRow.addView(solve, slp);
        Button toolsSolve = btn("🧰 সরঞ্জাম", CARD2, ACCENT2, 15);
        toolsSolve.setOnClickListener(v -> toolsDialog());
        solveRow.addView(toolsSolve, lp(0, dp(54), 1));
        page.addView(solveRow);

        // sticky progress + controls (visible once cards exist)
        qProgress = tv("", 15, ACCENT, true);
        qProgress.setPadding(dp(4), dp(8), dp(4), dp(2));
        qProgress.setVisibility(qCards.isEmpty() ? View.GONE : View.VISIBLE);
        page.addView(qProgress);
        qControls = row();
        Button allBtn = btn("▶ সব পরপর", ACCENT, 0xFF1A1200, 15);
        allBtn.setOnClickListener(v -> solveAllCards(0));
        LinearLayout.LayoutParams alp = lp(0, dp(48), 1); alp.rightMargin = dp(6);
        qControls.addView(allBtn, alp);
        Button nextBtn = btn("পরেরটা →", CARD2, ACCENT2, 15);
        nextBtn.setOnClickListener(v -> {
            for (QCard qc : qCards)
                if (qc.status == Solver.Q_WAITING || qc.status == Solver.Q_FAILED) { solveCard(qc, null); return; }
            toast("সব প্রশ্নের উত্তর হয়ে গেছে ✓");
        });
        qControls.addView(nextBtn, lp(0, dp(48), 1));
        qControls.setVisibility(qCards.size() > 1 ? View.VISIBLE : View.GONE);
        page.addView(qControls);

        // THE BIG SOLVE BOX: takes all remaining screen height, scrollable.
        resultBox = col();
        resultBox.setPadding(0, dp(6), 0, dp(16));
        resultBox.setBackgroundColor(BG); // opaque: transparent scroll child left ghost trails (v1.4.1)
        solveScroll = new ScrollView(this);
        solveScroll.setFillViewport(false); // fillViewport + rebuilt cards overlapped (v1.2.0)
        solveScroll.setBackgroundColor(BG);
        solveScroll.setVerticalFadingEdgeEnabled(false); // fading edge smeared text while scrolling
        solveScroll.setHorizontalFadingEdgeEnabled(false);
        solveScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        solveScroll.setClipToPadding(true);
        solveScroll.addView(resultBox);
        page.addView(solveScroll, lp(-1, 0, 1));
        refreshQCards();
        return page;
    }

    int[] qColors() { return new int[]{ACCENT, ACCENT2, 0xFF38BDF8, 0xFFC084FC, 0xFF34D399, 0xFFFF8A3D}; }

    void refreshQCards() {
        if (resultBox == null) return;
        final int keepScrollY = solveScroll != null ? solveScroll.getScrollY() : 0;
        // preserve in-progress edits across rebuilds
        for (QCard qc : qCards)
            if (qc.field != null) qc.question = qc.field.getText().toString();
        resultBox.removeAllViews();
        if (qProgress != null) {
            int done = 0;
            for (QCard qc : qCards) if (qc.status == Solver.Q_DONE) done++;
            qProgress.setText(qCards.isEmpty() ? ""
                : "প্রশ্ন " + Solver.bnNum(qCards.size()) + "টি · " + Solver.qProgressText(done, qCards.size()));
            qProgress.setVisibility(qCards.isEmpty() ? View.GONE : View.VISIBLE);
        }
        if (qControls != null)
            qControls.setVisibility(qCards.size() > 1 ? View.VISIBLE : View.GONE);
        if (qCards.isEmpty()) {
            TextView hint = tv("উপরে অঙ্ক লিখুন, বলুন বা ছবি তুলুন।\nছবিতে অনেক প্রশ্ন থাকলে সবগুলো এখানে পরপর সাজানো থাকবে — কোনটার উত্তর হচ্ছে, কার্ডেই দেখা যাবে।\n\nযেমন: x^2-5x+6=0 · d/dx sinx · pH of 0.01 M HCl", 15, MUTED, false);
            hint.setPadding(dp(6), dp(14), dp(6), dp(6));
            resultBox.addView(hint);
            String[] examples = {"solve x^2-5x+6=0", "differentiate x^3*sin(x)",
                "integrate x*e^x from 0 to 1", "সমাধান 2x+3=7",
                "pH of 0.01 M HCl", "u=10 a=2 t=5", "৫ পাউন্ড কেজিতে", "x^2+y^2=25 er graph"};
            for (int i = 0; i < examples.length; i += 2) {
                LinearLayout r = row();
                for (int j = i; j < Math.min(i + 2, examples.length); j++) {
                    final String ex = examples[j];
                    Button c = btn(ex, CARD, MUTED, 12);
                    LinearLayout.LayoutParams p = lp(0, dp(44), 1); p.rightMargin = dp(6); p.topMargin = dp(6);
                    c.setOnClickListener(v -> { problemInput.setText(ex); doSolve(); });
                    r.addView(c, p);
                }
                resultBox.addView(r);
            }
            return;
        }
        for (QCard qc : qCards) {
            LinearLayout.LayoutParams cp = lp(-1, -2, 0); cp.topMargin = dp(10);
            resultBox.addView(buildQCardView(qc), cp);
        }
        resultBox.requestLayout();
        // restore scroll after rebuild so text does not jump/ghost mid-scroll;
        // scrollToCard() (when solving) runs after this and wins.
        if (solveScroll != null && keepScrollY > 0)
            solveScroll.post(() -> solveScroll.scrollTo(0, keepScrollY));
    }

    View buildQCardView(final QCard qc) {
        int color = qColors()[qc.idx % qColors().length];
        LinearLayout card = col();
        qc.cardView = card;
        boolean solving = qc.status == Solver.Q_SOLVING;
        card.setBackground(roundStroke(CARD, solving ? color : LINE, 16));
        card.setPadding(dp(14), dp(10), dp(14), dp(12));
        LinearLayout.LayoutParams cp = lp(-1, -2, 0); cp.topMargin = dp(10);
        card.setLayoutParams(cp);
        LinearLayout head = row();
        TextView badge = tv("প্রশ্ন " + Solver.bnNum(qc.idx + 1), 15, 0xFF10131F, true);
        badge.setPadding(dp(10), dp(5), dp(10), dp(5));
        badge.setBackground(round(color, 14));
        head.addView(badge);
        View spacer = new View(this);
        head.addView(spacer, lp(0, 1, 1));
        int chipColor = qc.status == Solver.Q_DONE ? GOOD
            : qc.status == Solver.Q_FAILED ? BAD
            : qc.status == Solver.Q_SOLVING ? WARN : MUTED;
        qc.statusChip = tv(Solver.qStatusLabel(qc.status), 13, 0xFF10131F, true);
        qc.statusChip.setPadding(dp(10), dp(5), dp(10), dp(5));
        qc.statusChip.setBackground(round(chipColor, 14));
        head.addView(qc.statusChip);
        card.addView(head);
        if (!qc.source.equals("typed")) {
            int qcol = qc.quality >= 70 ? GOOD : qc.quality >= 45 ? WARN : BAD;
            TextView qt = tv((qc.source.equals("online-vision") ? "অনলাইনে পড়া · "
                : qc.source.equals("ocr-ben") ? "বাংলা+English OCR · " : "ছবি থেকে পড়া · ")
                + OcrQuality.qualityLabel(qc.quality), 12, qcol, true);
            qt.setPadding(dp(2), dp(6), dp(2), 0);
            card.addView(qt);
        }
        qc.field = new EditText(this);
        qc.field.setText(qc.question);
        qc.field.setTextColor(INK); qc.field.setHintTextColor(MUTED);
        qc.field.setTextSize(16);
        qc.field.setSingleLine(false); qc.field.setMinLines(2);
        qc.field.setMaxLines(30); qc.field.setVerticalScrollBarEnabled(false);
        qc.field.setNestedScrollingEnabled(false); // nested scroll mis-measured card height -> overlap
        qc.field.setHorizontallyScrolling(false);
        qc.field.setOverScrollMode(View.OVER_SCROLL_NEVER);
        qc.field.setVerticalFadingEdgeEnabled(false);
        qc.field.setBackground(roundStroke(CARD2, LINE, 12));
        qc.field.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams fp = lp(-1, -2, 0); fp.topMargin = dp(8);
        card.addView(qc.field, fp);
        LinearLayout btnRow = row(); btnRow.setPadding(0, dp(8), 0, 0);
        Button solveBtn = btn("⚡ এইটার উত্তর", ACCENT, 0xFF1A1200, 14);
        solveBtn.setOnClickListener(v -> solveCard(qc, null));
        LinearLayout.LayoutParams bp1 = lp(0, dp(48), 1.4f); bp1.rightMargin = dp(6);
        btnRow.addView(solveBtn, bp1);
        if (qc.idx + 1 < qCards.size()) {
            Button nextBtn = btn("পরেরটা →", CARD2, ACCENT2, 14);
            nextBtn.setOnClickListener(v -> solveCard(qc, () -> {
                QCard nxt = qCards.get(qc.idx + 1);
                scrollToCard(nxt);
                if (nxt.status == Solver.Q_WAITING) solveCard(nxt, null);
            }));
            btnRow.addView(nextBtn, lp(0, dp(48), 1));
        }
        card.addView(btnRow);
        qc.answerBox = col();
        card.addView(qc.answerBox);
        if (qc.sol != null) renderSolutionInto(qc.answerBox, qc.sol, qc.question);
        else if (solving) qc.answerBox.addView(tv("⏳ উত্তর করা হচ্ছে…", 15, MUTED, false));
        return card;
    }

    void scrollToCard(final QCard qc) {
        if (solveScroll == null || qc.cardView == null) return;
        solveScroll.post(() -> solveScroll.smoothScrollTo(0, Math.max(0, qc.cardView.getTop() - dp(8))));
    }

    void setQStatus(QCard qc, int status) {
        qc.status = status;
        refreshQCards();
        if (status == Solver.Q_SOLVING) scrollToCard(qc);
    }

    void showQuestionCards(java.util.List<String> questions) {
        showQuestionCards(questions, "ocr");
    }
    void showQuestionCards(java.util.List<String> questions, String source) {
        qCards.clear();
        for (int i = 0; i < questions.size(); i++) {
            QCard qc = new QCard();
            qc.idx = i;
            qc.source = source;
            qc.question = Solver.compactMath(Solver.cleanSpoken(questions.get(i)));
            qc.quality = source.equals("typed") ? 100
                : OcrQuality.qualityScore(questions.get(i));
            qCards.add(qc);
        }
        if (tab != 0) showTab(0); else refreshQCards();
        if (!qCards.isEmpty()) scrollToCard(qCards.get(0));
        toast(Solver.bnNum(qCards.size()) + "টি প্রশ্ন পাওয়া গেছে — যেটার উত্তর চান সেটায় চাপুন, বা ▶ সব পরপর।");
    }

    int solveAllSkipped = 0;
    void solveAllCards(int idx) {
        if (idx == 0) solveAllSkipped = 0;
        if (idx >= qCards.size()) {
            toast(solveAllSkipped > 0
                ? "শেষ ✓ তবে " + Solver.bnNum(solveAllSkipped) + "টি প্রশ্ন ঠিকমতো ওঠেনি বলে বাদ দেওয়া হয়েছে — ওগুলোর লেখা ঠিক করে আবার চাপুন।"
                : "সব প্রশ্নের সমাধান শেষ ✓");
            return;
        }
        QCard qc = qCards.get(idx);
        if (qc.status == Solver.Q_DONE) { solveAllCards(idx + 1); return; }
        if (!qc.source.equals("typed") && !OcrQuality.isSolvable(
                qc.field != null ? qc.field.getText().toString() : qc.question)) {
            qc.status = Solver.Q_FAILED; solveAllSkipped++;
            refreshQCards(); solveAllCards(idx + 1); return;
        }
        solveCard(qc, () -> solveAllCards(idx + 1));
    }

    void solveCard(final QCard qc, final Runnable done) {
        String q = qc.field != null ? qc.field.getText().toString().trim() : qc.question.trim();
        if (q.isEmpty()) {
            qc.status = Solver.Q_FAILED; refreshQCards();
            toast("প্রশ্ন " + Solver.bnNum(qc.idx + 1) + " খালি।");
            if (done != null) done.run();
            return;
        }
        if (!qc.source.equals("typed") && !OcrQuality.isSolvable(q)) {
            qc.status = Solver.Q_FAILED; qc.sol = null; refreshQCards(); scrollToCard(qc);
            toast("⚠ প্রশ্নটা ঠিকমতো ওঠেনি — ভুল উত্তর না দিতে থামলাম। ছবি কাছ থেকে তোলো, অংশটা কেটে (crop) পড়ো, বা লেখাটা ঠিক করো।");
            if (qc.field != null) { qc.field.requestFocus(); qc.field.setSelection(qc.field.getText().length()); }
            if (done != null) done.run();
            return;
        }
        qc.question = q;
        lastProblem = q;
        setQStatus(qc, Solver.Q_SOLVING);
        final boolean bn = Solver.detectBangla(q);
        Solution offline;
        try { offline = Solver.solve(q, subject); }
        catch (Throwable t) { offline = Solver.unsupported(q, bn, "ত্রুটি / Error"); }
        String key = getApiKey();
        boolean crossCheck = mode.equals("auto") && !key.isEmpty()
            && offline.status == Solution.Status.VERIFIED;
        boolean needOnline = !mode.equals("offline") && !key.isEmpty()
            && (mode.equals("online") || offline.status == Solution.Status.UNSUPPORTED
                || offline.status == Solution.Status.UNCERTAIN);
        if (crossCheck) {
            // show verified offline answer at once, cross-check online behind it
            qc.sol = offline; lastSolution = offline;
            qc.status = Solver.Q_DONE;
            refreshQCards(); scrollToCard(qc);
            saveHistory(q, offline);
            Online.solveAsync(prefs.getString("provider", "gemini"), prefs.getString("endpoint", ""),
                prefs.getString("model", ""), key, q, bn, offline, new Online.Callback() {
                    public void onResult(Solution sol) {
                        runOnUiThread(() -> {
                            qc.sol = sol; lastSolution = sol;
                            qc.status = Solver.qStatusFor(sol);
                            refreshQCards();
                        });
                    }
                    public void onError(String msg) { /* offline verified answer stands */ }
                });
            if (done != null) done.run();
            return;
        }
        if (!needOnline) {
            qc.sol = offline; lastSolution = offline;
            qc.status = Solver.qStatusFor(offline);
            refreshQCards(); scrollToCard(qc);
            saveHistory(q, offline);
            if (done != null) done.run();
            return;
        }
        final Solution off = offline;
        Online.solveAsync(prefs.getString("provider", "gemini"), prefs.getString("endpoint", ""),
            prefs.getString("model", ""), key, q, bn, off, new Online.Callback() {
                public void onResult(Solution sol) {
                    runOnUiThread(() -> {
                        qc.sol = sol; lastSolution = sol;
                        qc.status = Solver.qStatusFor(sol);
                        refreshQCards(); scrollToCard(qc);
                        saveHistory(q, sol);
                        if (done != null) done.run();
                    });
                }
                public void onError(String msg) {
                    runOnUiThread(() -> {
                        qc.sol = off;
                        qc.status = Solver.qStatusFor(off);
                        refreshQCards(); scrollToCard(qc);
                        toast(msg);
                        if (done != null) done.run();
                    });
                }
            });
    }

    void showSegmentPicker(String text) {
        java.util.List<String> segs = Solver.problemSegments(text);
        if (segs.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("লেখাটা বোঝা যাচ্ছে না")
                .setMessage("অনেক লেখা একসঙ্গে এসেছে বা লেখাটা এলোমেলো। ভুল উত্তর না দিতে আমি থামলাম। একটা মাত্র অঙ্ক রেখে বাকিটা মুছে দিন, তারপর সমাধান চাপুন।")
                .setPositiveButton("ঠিক করি", null)
                .setNegativeButton("✕ সব মুছুন", (d, w) -> { problemInput.setText(""); lastProblem = ""; })
                .show();
            return;
        }
        showQuestionCards(segs);
    }
        void showRealError(String title, Throwable t) {
        String msg = t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage());
        android.util.Log.e("MathBolt", title, t);
        TextView tv = tv(msg + "\n\nএই লেখাটির ছবি পাঠালে ঠিক করা সহজ হবে।", 14, INK, false);
        tv.setTextIsSelectable(true); tv.setPadding(dp(20), dp(14), dp(20), dp(6));
        new AlertDialog.Builder(this).setTitle(title).setView(tv)
            .setPositiveButton("বুঝেছি", null).show();
    }
    void openApiKeyPage() {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"));
            startActivity(i);
        } catch (Throwable t) {
            toast("ব্রাউজার খোলা গেল না। নিজে যান: aistudio.google.com/apikey");
        }
    }
    void doSolve() {
        String problem = problemInput.getText().toString().trim();
        if (problem.isEmpty()) { toast("আগে অঙ্কটি লিখুন / বলুন / ছবি তুলুন।"); return; }
        if (Solver.isGarbageInput(problem)) { showSegmentPicker(problem); return; }
        lastProblem = problem;
        hideKeyboard();
        // "graph ako ..." / "x^2+y^2=25 er graph" -> draw directly
        try {
            if (GraphEngine.isGraphCommand(problem)) {
                java.util.List<GraphEngine.Curve> gc = GraphEngine.parseCommand(problem);
                if (gc != null && !gc.isEmpty()) {
                    StringBuilder gb = new StringBuilder();
                    for (int i = 0; i < gc.size(); i++) {
                        if (i > 0) gb.append("; ");
                        gb.append(gc.get(i).text);
                    }
                    prefs.edit().putString("graphFn", gb.toString()).apply();
                    showTab(3);
                    return;
                }
            }
        } catch (Throwable ignored) {}
        // typed single problem = প্রশ্ন ১ card in the big solve box
        qCards.clear();
        QCard qc = new QCard();
        qc.idx = 0; qc.question = problem;
        qCards.add(qc);
        refreshQCards();
        solveCard(qc, null);
    }

    void renderSolutionInto(LinearLayout box, Solution s, String problem) {
        if (box == null || s == null) return;
        final String probText = problem == null ? "" : problem;
        boolean bn = Solver.detectBangla(probText);
        box.removeAllViews();
        LinearLayout card = col();
        card.setBackground(roundStroke(CARD2, LINE, 14));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams cardLp = lp(-1, -2, 0); cardLp.topMargin = dp(10); card.setLayoutParams(cardLp);
        LinearLayout head = col();
        head.addView(tv(s.title.isEmpty() ? "সমাধান" : s.title, 17, INK, true));
        int sc = s.status == Solution.Status.VERIFIED ? GOOD
               : s.status == Solution.Status.CONFLICT ? BAD : WARN;
        TextView pill = tv(s.statusLabel(bn), 12, 0xFF10131F, true);
        pill.setPadding(dp(10), dp(5), dp(10), dp(5));
        pill.setBackground(round(sc, 20));
        LinearLayout pillRow2 = row(); pillRow2.setPadding(0, dp(6), 0, dp(2));
        pillRow2.addView(pill); head.addView(pillRow2);
        card.addView(head);
        // Expandable steps (Photomath/Symbolab style): first 3 shown, rest on tap;
        // a muted "কেন? Why:" line under a step when the engine can explain it.
        LinearLayout stepsBox = col();
        card.addView(stepsBox);
        final boolean[] expanded = {s.steps.size() <= 3};
        Runnable renderSteps = new Runnable() {
            public void run() {
                stepsBox.removeAllViews();
                int limit = expanded[0] ? s.steps.size() : Math.min(3, s.steps.size());
                for (int i = 0; i < limit; i++) addStepView(stepsBox, s.steps.get(i), bn);
                if (s.steps.size() > 3) {
                    Button more = btn(expanded[0] ? "ধাপ কম দেখুন · Fewer steps"
                            : "আরও ধাপ দেখুন · More steps (" + (s.steps.size() - 3) + ")",
                        CARD2, ACCENT2, 14);
                    LinearLayout.LayoutParams mp = lp(-1, dp(48), 0); mp.topMargin = dp(10);
                    more.setOnClickListener(v -> { expanded[0] = !expanded[0]; run(); });
                    stepsBox.addView(more, mp);
                }
            }
        };
        renderSteps.run();
        if (!s.answer.isEmpty()) {
            LinearLayout ansBox = col();
            ansBox.setBackground(round(CARD2, 14));
            ansBox.setPadding(dp(14), dp(10), dp(14), dp(10));
            LinearLayout.LayoutParams alp = lp(-1, -2, 0); alp.topMargin = dp(12);
            ansBox.addView(tv(bn ? "উত্তর · Answer" : "Answer · উত্তর", 12, ACCENT, true));
            TextView ans = tv(s.answer, fontLarge() ? 24 : 21, INK, true);
            ans.setTextIsSelectable(true);
            ansBox.addView(ans);
            card.addView(ansBox, alp);
        }
        if (!s.note.isEmpty()) {
            TextView note = tv(s.note, 13, MUTED, false);
            note.setPadding(0, dp(10), 0, 0);
            card.addView(note);
        }
        LinearLayout acts = row();
        acts.setPadding(0, dp(12), 0, 0);
        Button copy = btn("কপি Copy", CARD2, INK, 13);
        Button share = btn("শেয়ার Share", CARD2, INK, 13);
        Button fav = btn("★ প্রিয়", CARD2, ACCENT, 13);
        copy.setOnClickListener(v -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("MathBolt", probText + "\n" + s.toText(bn)));
            toast("কপি হয়েছে ✓");
        });
        share.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, probText + "\n" + s.toText(bn) + "\n— MathBolt ⚡");
            startActivity(Intent.createChooser(i, "শেয়ার করুন"));
        });
        fav.setOnClickListener(v -> { markFavorite(probText); toast("★ প্রিয়তে রাখা হয়েছে"); });
        LinearLayout.LayoutParams p1 = lp(0, dp(44), 1); p1.rightMargin = dp(6);
        LinearLayout.LayoutParams p2 = lp(0, dp(44), 1); p2.rightMargin = dp(6);
        acts.addView(copy, p1); acts.addView(share, p2); acts.addView(fav, lp(0, dp(44), 1));
        // function/conic/equation answers get a Graph button
        String graphCandidate = null;
        try {
            String prob = probText == null ? "" : probText;
            if (prob.contains("x") && (prob.contains("=") || prob.contains("<") || prob.contains(">"))) {
                java.util.List<GraphEngine.Curve> gc = GraphEngine.parseGraphInput(
                    prob.replaceAll("(?i)^(solve|সমাধান|somadhan)\\s+", ""));
                if (gc != null && !gc.isEmpty()) graphCandidate = prob.replaceAll("(?i)^(solve|সমাধান|somadhan)\\s+", "");
            }
        } catch (Throwable ignored) {}
        if (graphCandidate != null) {
            final String gf = graphCandidate;
            Button graphBtn = btn("∿ Graph দেখো · See graph", ACCENT, 0xFF1A1200, 15);
            LinearLayout.LayoutParams gbp = lp(-1, dp(50), 0); gbp.topMargin = dp(10);
            graphBtn.setOnClickListener(v -> {
                prefs.edit().putString("graphFn", gf).apply();
                showTab(3);
            });
            card.addView(graphBtn, gbp);
        }
        card.addView(acts);
        // Premium row (all free): alternative methods, practice, image export, LaTeX
        LinearLayout acts2 = row();
        acts2.setPadding(0, dp(8), 0, 0);
        List<Button> extra = new ArrayList<>();
        double[] quad = null;
        try { quad = MathExtras.parseQuadratic(probText); } catch (Throwable ignored) {}
        if (quad != null) {
            final double[] q = quad;
            Button methods = btn("অন্য পদ্ধতি · Methods", CARD2, ACCENT2, 13);
            methods.setOnClickListener(v -> {
                try { showSolutionDialog("অন্য পদ্ধতি · Other methods",
                        MathExtras.quadraticMethods(q[0], q[1], q[2], bn), bn); }
                catch (Throwable t) { toast("অন্য পদ্ধতি দেখানো গেল না।"); }
            });
            extra.add(methods);
        }
        Button practice = btn("অনুশীলনী · Practice", CARD2, ACCENT2, 13);
        practice.setOnClickListener(v -> practiceDialog(s, bn));
        extra.add(practice);
        Button image = btn("ছবি · Image", CARD2, INK, 13);
        image.setOnClickListener(v -> exportSolutionImage(s, bn));
        extra.add(image);
        Button latex = btn("LaTeX কপি", CARD2, INK, 13);
        latex.setOnClickListener(v -> {
            try {
                copyText(MathExtras.toLatex(probText) + "\n" + MathExtras.toLatex(s.answer), "MathBolt LaTeX");
                toast("LaTeX কপি হয়েছে ✓");
            } catch (Throwable t) { toast("LaTeX করা গেল না।"); }
        });
        extra.add(latex);
        for (int i = 0; i < extra.size(); i++) {
            LinearLayout.LayoutParams ep = lp(0, dp(48), 1);
            if (i < extra.size() - 1) ep.rightMargin = dp(6);
            acts2.addView(extra.get(i), ep);
        }
        card.addView(acts2);
        box.addView(card);
    }
    void addStepView(LinearLayout box, String step, boolean bn) {
        TextView t = tv(step, stepSp(), INK, false);
        t.setPadding(0, dp(5), 0, 0);
        t.setTextIsSelectable(true);
        box.addView(t);
        String why = null;
        try { why = MathExtras.whyFor(step, bn); } catch (Throwable ignored) {}
        if (why != null && !why.trim().isEmpty()) {
            TextView w = tv("কেন? Why: " + why, 13, MUTED, false);
            w.setPadding(dp(12), dp(2), 0, dp(2));
            w.setTextIsSelectable(true);
            box.addView(w);
        }
    }
    /** Solution in a dialog: status pill, all steps + why lines, answer, copy. */
    void showSolutionDialog(String title, Solution sol, boolean bn) {
        if (sol == null) { toast("সমাধান পাওয়া যায়নি — ভুয়া উত্তর দেওয়া হবে না।"); return; }
        LinearLayout page = col();
        page.setPadding(dp(18), dp(14), dp(18), dp(18));
        page.setBackgroundColor(BG);
        page.addView(tv(title, 18, INK, true));
        int sc = sol.status == Solution.Status.VERIFIED ? GOOD
               : sol.status == Solution.Status.CONFLICT ? BAD : WARN;
        TextView pill = tv(sol.statusLabel(bn), 12, 0xFF10131F, true);
        pill.setPadding(dp(10), dp(5), dp(10), dp(5));
        pill.setBackground(round(sc, 20));
        LinearLayout pillRow = row(); pillRow.setPadding(0, dp(8), 0, dp(4));
        pillRow.addView(pill);
        page.addView(pillRow);
        if (!sol.title.isEmpty()) page.addView(tv(sol.title, 15, ACCENT, true));
        for (String step : sol.steps) addStepView(page, step, bn);
        if (!sol.answer.isEmpty()) {
            LinearLayout ansBox = col();
            ansBox.setBackground(round(CARD2, 14));
            ansBox.setPadding(dp(14), dp(10), dp(14), dp(10));
            LinearLayout.LayoutParams alp = lp(-1, -2, 0); alp.topMargin = dp(12);
            ansBox.addView(tv("উত্তর · Answer", 12, ACCENT, true));
            TextView ans = tv(sol.answer, fontLarge() ? 23 : 20, INK, true);
            ans.setTextIsSelectable(true);
            ansBox.addView(ans);
            page.addView(ansBox, alp);
        }
        if (!sol.note.isEmpty()) {
            TextView note = tv(sol.note, 13, MUTED, false);
            note.setPadding(0, dp(10), 0, 0);
            page.addView(note);
        }
        Button copy = btn("কপি Copy", CARD2, INK, 14);
        LinearLayout.LayoutParams cp = lp(-1, dp(48), 0); cp.topMargin = dp(14);
        copy.setOnClickListener(v -> { copyText(sol.toText(bn), "MathBolt"); toast("কপি হয়েছে ✓"); });
        page.addView(copy, cp);
        new AlertDialog.Builder(this).setView(scroll(page)).show();
    }
    void practiceDialog(Solution s, boolean bn) {
        List<String[]> items = null;
        try { items = MathExtras.practice(lastProblem, bn); } catch (Throwable ignored) {}
        if (items == null || items.isEmpty()) {
            toast("এই অঙ্কের অনুশীলনী এখনো তৈরি করা যায়নি — ভুয়া অঙ্ক দেওয়া হবে না।");
            return;
        }
        LinearLayout page = col();
        page.setPadding(dp(18), dp(14), dp(18), dp(18));
        page.setBackgroundColor(BG);
        page.addView(tv("অনুশীলনী · Practice", 18, INK, true));
        page.addView(tv("নিজে চেষ্টা করুন, তারপর উত্তর দেখুন। Try first, then reveal.", 13, MUTED, false));
        AlertDialog dlg = new AlertDialog.Builder(this).setView(scroll(page)).create();
        int n = 1;
        for (String[] it : items) {
            if (it == null || it.length < 2) continue;
            LinearLayout card = col();
            card.setBackground(roundStroke(CARD, LINE, 14));
            card.setPadding(dp(14), dp(10), dp(14), dp(10));
            card.addView(tv(n++ + ". " + it[0], stepSp(), INK, true));
            TextView ans = tv("উত্তর: " + it[1], 15, ACCENT2, true);
            ans.setPadding(0, dp(6), 0, 0);
            ans.setVisibility(View.GONE);
            ans.setTextIsSelectable(true);
            card.addView(ans);
            LinearLayout r = row(); r.setPadding(0, dp(8), 0, 0);
            Button reveal = btn("উত্তর দেখুন · Reveal", CARD2, INK, 13);
            Button solveIt = btn("সমাধান করো · Solve it", ACCENT, 0xFF1A1200, 13);
            reveal.setOnClickListener(v -> {
                boolean show = ans.getVisibility() != View.VISIBLE;
                ans.setVisibility(show ? View.VISIBLE : View.GONE);
                reveal.setText(show ? "উত্তর লুকান · Hide" : "উত্তর দেখুন · Reveal");
            });
            final String prob = it[0];
            solveIt.setOnClickListener(v -> {
                dlg.dismiss();
                showTab(0);
                problemInput.setText(prob);
                doSolve();
            });
            LinearLayout.LayoutParams rp1 = lp(0, dp(48), 1); rp1.rightMargin = dp(6);
            r.addView(reveal, rp1);
            r.addView(solveIt, lp(0, dp(48), 1));
            card.addView(r);
            LinearLayout.LayoutParams cp = lp(-1, -2, 0); cp.topMargin = dp(10);
            page.addView(card, cp);
        }
        dlg.show();
    }
    /** Export the full solution card as a PNG to the gallery and open share. */
    void exportSolutionImage(Solution s, boolean bn) {
        try {
            int width = dp(720), pad = dp(36);
            int textW = width - pad * 2;
            TextPaint titleP = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            titleP.setColor(ACCENT); titleP.setTextSize(dp(26)); titleP.setTypeface(Typeface.DEFAULT_BOLD);
            TextPaint probP = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            probP.setColor(INK); probP.setTextSize(dp(22)); probP.setTypeface(Typeface.DEFAULT_BOLD);
            TextPaint stepP = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            stepP.setColor(INK); stepP.setTextSize(dp(20));
            TextPaint ansP = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            ansP.setColor(ACCENT2); ansP.setTextSize(dp(24)); ansP.setTypeface(Typeface.DEFAULT_BOLD);
            TextPaint footP = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            footP.setColor(MUTED); footP.setTextSize(dp(16));
            List<StaticLayout> blocks = new ArrayList<>();
            blocks.add(layout("⚡ MathBolt", titleP, textW));
            blocks.add(layout(lastProblem, probP, textW));
            for (String step : s.steps) blocks.add(layout(step, stepP, textW));
            if (!s.answer.isEmpty())
                blocks.add(layout((bn ? "উত্তর: " : "Answer: ") + s.answer, ansP, textW));
            blocks.add(layout(s.statusLabel(bn) + "  ·  MathBolt — BUET · HSC", footP, textW));
            int height = pad * 2;
            for (StaticLayout b : blocks) height += b.getHeight() + dp(14);
            Bitmap bmp = Bitmap.createBitmap(width, Math.max(height, dp(200)), Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bmp);
            cv.drawColor(BG);
            int y = pad;
            for (StaticLayout b : blocks) {
                cv.save(); cv.translate(pad, y); b.draw(cv); cv.restore();
                y += b.getHeight() + dp(14);
            }
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.TITLE, "MathBolt solution");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) { toast("ছবি রাখা গেল না।"); return; }
            OutputStream os = getContentResolver().openOutputStream(uri);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
            os.close();
            toast("ছবি গ্যালারিতে রাখা হয়েছে ✓");
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("image/png");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "সমাধানের ছবি শেয়ার করুন"));
        } catch (Exception e) {
            toast("ছবি তৈরি করা গেল না: " + e.getMessage());
        }
    }
    StaticLayout layout(String text, TextPaint paint, int width) {
        return StaticLayout.Builder.obtain(text == null ? "" : text, 0,
                text == null ? 0 : text.length(), paint, Math.max(width, 1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0, 1.2f).build();
    }
    void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (getCurrentFocus() != null) imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
    }

    // ================= CALCULATOR =================
    View calcScreen() {
        LinearLayout page = col();
        page.setPadding(dp(14), dp(6), dp(14), dp(10));
        LinearLayout dispCard = col();
        dispCard.setBackground(roundStroke(CARD, LINE, 18));
        dispCard.setPadding(dp(16), dp(12), dp(16), dp(12));
        calcDisplay = tv(calcExpr.isEmpty() ? "0" : calcExpr, fontLarge() ? 34 : 30, INK, true);
        calcDisplay.setGravity(Gravity.END);
        calcDisplay.setSingleLine(false);
        calcPreview = tv("", fontLarge() ? 21 : 19, ACCENT2, true);
        calcPreview.setGravity(Gravity.END);
        dispCard.addView(calcDisplay);
        dispCard.addView(calcPreview);
        page.addView(dispCard);
        LinearLayout toolRow = row();
        toolRow.setPadding(0, dp(10), 0, 0);
        Button constBtn = btn("CONST ধ্রুবক", CARD2, ACCENT2, 14);
        Button convBtn = btn("CONV ⇄ রূপান্তর", CARD2, ACCENT2, 14);
        Button formBtn = btn("Σ সূত্র", CARD2, ACCENT2, 14);
        constBtn.setOnClickListener(v -> constantsDialog(true));
        convBtn.setOnClickListener(v -> showTab(2));
        formBtn.setOnClickListener(v -> formulasDialog());
        LinearLayout.LayoutParams tp1 = lp(0, -2, 1); tp1.rightMargin = dp(6);
        LinearLayout.LayoutParams tp2 = lp(0, -2, 1); tp2.rightMargin = dp(6);
        toolRow.addView(constBtn, tp1); toolRow.addView(convBtn, tp2);
        toolRow.addView(formBtn, lp(0, -2, 1));
        page.addView(toolRow);
        // Premium row (HiPER/Qalculate/SpeedCrunch style, all free):
        // variables/functions, tools, exact-fraction toggle, big precision.
        LinearLayout toolRow2 = row();
        toolRow2.setPadding(0, dp(8), 0, 0);
        Button varBtn = btn("VAR চলক", CARD2, ACCENT2, 14);
        Button toolsBtn = btn("🧰 Tools সরঞ্জাম", CARD2, ACCENT2, 14);
        Button exactBtn = btn(exactMode ? "Exact ভগ্নাংশ ✓" : "Exact ভগ্নাংশ", exactMode ? ACCENT : CARD2,
            exactMode ? 0xFF1A1200 : INK, 13);
        Button bigBtn = btn("Big নির্ভুল", CARD2, INK, 14);
        varBtn.setOnClickListener(v -> varDialog());
        toolsBtn.setOnClickListener(v -> toolsDialog());
        exactBtn.setOnClickListener(v -> {
            exactMode = !exactMode;
            prefs.edit().putBoolean("exactMode", exactMode).apply();
            showTab(1);
        });
        bigBtn.setOnClickListener(v -> bigPrecisionDialog());
        LinearLayout.LayoutParams q1 = lp(0, -2, 1); q1.rightMargin = dp(6);
        LinearLayout.LayoutParams q2 = lp(0, -2, 1.4f); q2.rightMargin = dp(6);
        LinearLayout.LayoutParams q3 = lp(0, -2, 1.3f); q3.rightMargin = dp(6);
        toolRow2.addView(varBtn, q1); toolRow2.addView(toolsBtn, q2);
        toolRow2.addView(exactBtn, q3); toolRow2.addView(bigBtn, lp(0, -2, 1));
        page.addView(toolRow2);
        // History tape (SpeedCrunch/HiPER style): chips above the keypad
        LinearLayout tapeHead = row();
        tapeHead.setPadding(dp(2), dp(10), 0, 0);
        TextView tapeTitle = tv("টেপ · Tape (চাপে বসবে, লম্বা চাপে মুছবে)", 12, MUTED, true);
        tapeHead.addView(tapeTitle, lp(0, -2, 1));
        TextView tapeClear = tv("✕ সব মুছুন", 12, BAD, true);
        tapeClear.setPadding(dp(12), dp(6), dp(4), dp(6));
        tapeClear.setOnClickListener(v -> {
            prefs.edit().remove("calcTape").apply(); renderTape(); toast("টেপ মুছে গেছে");
        });
        tapeHead.addView(tapeClear);
        page.addView(tapeHead);
        HorizontalScrollView tapeScroll = new HorizontalScrollView(this);
        tapeScroll.setHorizontalScrollBarEnabled(false);
        tapeBox = row();
        tapeScroll.addView(tapeBox);
        page.addView(tapeScroll);
        renderTape();
        calcKeys = col();
        calcKeys.setPadding(0, dp(10), 0, 0);
        page.addView(calcKeys, lp(-1, 0, 1));
        buildCalcKeys();
        updateCalcPreview();
        return page;
    }
    void buildCalcKeys() {
        calcKeys.removeAllViews();
        String[][] rows = inv ? new String[][]{
            {"DEG", "INV", "MC", "MR", "M+", "⌫"},
            {"asin", "acos", "atan", "sinh", "cosh", "tanh"},
            {"π", "e", "x²", "xʸ", "√", "n!"},
            {"7", "8", "9", "÷", "(", ")"},
            {"4", "5", "6", "×", "ln", "log"},
            {"1", "2", "3", "−", "nCr", "nPr"},
            {"0", ".", "ANS", "+", "%", "="},
            {"C", "±", "1/x", "|x|", "10ˣ", "eˣ"},
        } : new String[][]{
            {"DEG", "INV", "MC", "MR", "M+", "⌫"},
            {"sin", "cos", "tan", "ln", "log", "√"},
            {"π", "e", "x²", "xʸ", "(", ")"},
            {"7", "8", "9", "÷", "n!", "%"},
            {"4", "5", "6", "×", "nCr", "nPr"},
            {"1", "2", "3", "−", "ANS", "±"},
            {"0", ".", "C", "+", "=", "⌫"},
        };
        for (String[] r : rows) {
            LinearLayout rowL = row();
            for (String k : r) {
                boolean isEq = k.equals("=");
                boolean isOp = "÷×−+⌫C".contains(k);
                boolean isNum = k.length() == 1 && Character.isDigit(k.charAt(0)) || k.equals(".");
                Button b = btn(k.equals("DEG") ? (deg ? "DEG°" : "RAD") : k,
                    isEq ? ACCENT : isNum ? CARD : CARD2,
                    isEq ? 0xFF1A1200 : isOp ? ACCENT : INK, isNum ? 20 : 15);
                LinearLayout.LayoutParams p = lp(0, dp(keyHeightDp()), 1);
                p.rightMargin = dp(5); p.topMargin = dp(5);
                final String key = k;
                b.setOnClickListener(v -> calcKey(key));
                b.setOnLongClickListener(v -> {
                    if (key.equals("⌫")) { calcExpr = ""; refreshCalc(); return true; }
                    return false;
                });
                rowL.addView(b, p);
            }
            calcKeys.addView(rowL);
        }
        TextView hint = tv("লাইভ উত্তর উপরে দেখায় — = চাপার আগেই। fx-991CW-এর চেয়ে দ্রুত ⚡  ·  Live preview, no need to press =",
            12, MUTED, false);
        hint.setPadding(dp(4), dp(8), dp(4), 0);
        calcKeys.addView(hint);
    }
    void calcKey(String k) {
        keyFeedback();
        if (!k.equals("=")) calcMsg = "";
        switch (k) {
            case "C": calcExpr = ""; break;
            case "⌫": if (!calcExpr.isEmpty()) calcExpr = calcExpr.substring(0, calcExpr.length() - 1); break;
            case "DEG": deg = !deg; buildCalcKeys(); break;
            case "INV": inv = !inv; buildCalcKeys(); break;
            case "MC": memory = 0; toast("Memory মুছে গেছে"); break;
            case "MR": calcExpr += trimNum(memory); break;
            case "M+": { Double v = calcValue(); if (v != null) { memory += v; toast("M = " + Expr.fmtNum(memory)); } break; }
            case "ANS": calcExpr += "ans"; break;
            case "π": calcExpr += "π"; break;
            case "x²": calcExpr += "^2"; break;
            case "xʸ": calcExpr += "^"; break;
            case "√": calcExpr += "√("; break;
            case "n!": calcExpr += "!"; break;
            case "÷": calcExpr += "/"; break;
            case "×": calcExpr += "*"; break;
            case "−": calcExpr += "-"; break;
            case "±": calcExpr = calcExpr.startsWith("-(") ? calcExpr.substring(2, calcExpr.length() - 1) : "-(" + calcExpr + ")"; break;
            case "1/x": calcExpr = "1/(" + calcExpr + ")"; break;
            case "|x|": calcExpr += "abs("; break;
            case "10ˣ": calcExpr += "10^("; break;
            case "eˣ": calcExpr += "e^("; break;
            case "nCr": calcExpr += "C"; break;
            case "nPr": calcExpr += "P"; break;
            case "=": {
                String input = calcExpr.trim();
                // Variables/functions (Qalculate style): only route to the Session
                // when the input is an assignment/definition OR mentions a defined
                // var/func name — normal arithmetic never touches it, so plain
                // calculation cannot break.
                if (sessionApplicable(input)) {
                    String out = null;
                    try { out = calcSession.handle(input); } catch (Throwable ignored) {}
                    if (out != null) {
                        persistSession();
                        appendTape(input + " = " + out);
                        history.add(0, new String[]{input + " =", out, "VERIFIED", "0",
                            String.valueOf(System.currentTimeMillis())});
                        persistHistory();
                        String num = out.trim();
                        if (num.matches("-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?")) {
                            ans = Double.parseDouble(num);
                            calcExpr = num; calcMsg = "";
                        } else {
                            calcExpr = ""; calcMsg = out;
                        }
                        break;
                    }
                    // handle() declined -> fall through to normal evaluation
                }
                Double v = calcValue();
                if (v != null) {
                    ans = v;
                    appendTape(input + " = " + Expr.fmtNum(v));
                    String[] h = {calcExpr + " =", Expr.fmtNum(v), "VERIFIED", "0", String.valueOf(System.currentTimeMillis())};
                    history.add(0, h); persistHistory();
                    calcExpr = trimNum(v);
                }
                break;
            }
            default:
                if (Arrays.asList("sin","cos","tan","asin","acos","atan","sinh","cosh","tanh","ln","log").contains(k))
                    calcExpr += k + "(";
                else calcExpr += k;
        }
        refreshCalc();
    }
    String trimNum(double v) {
        String s = Expr.fmtNum(v);
        if (s.contains(" (≈")) s = s.substring(0, s.indexOf(" (≈"));
        if (s.contains("/")) s = String.valueOf(v);
        return s.replace("−", "-").replace("×10^", "e");
    }
    Double calcValue() {
        if (calcExpr.trim().isEmpty()) return null;
        String e = calcExpr.replace("π", "pi").replace("√", "sqrt").replace("ans", "(" + ans + ")");
        ensureSession();
        for (java.util.Map.Entry<String, Double> en : calcSession.vars.entrySet()) {
            e = e.replaceAll("\\b" + java.util.regex.Pattern.quote(en.getKey()) + "\\b",
                "(" + en.getValue() + ")");
        }
        // nCr/nPr inside expression: replace aCb pattern iteratively
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)([CP])(\\d+(?:\\.\\d+)?)").matcher(e);
            StringBuffer sb = new StringBuffer();
            while (m.find()) {
                double n = Double.parseDouble(m.group(1)), r = Double.parseDouble(m.group(3));
                double v = m.group(2).equals("C") ? Expr.nCr(n, r) : Expr.nPr(n, r);
                m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement("(" + v + ")"));
            }
            m.appendTail(sb);
            e = sb.toString();
            // auto-close brackets for live preview
            int open = 0; for (char c : e.toCharArray()) { if (c == '(') open++; if (c == ')') open--; }
            while (open-- > 0) e += ")";
            boolean oldDeg = Expr.DEG; Expr.DEG = deg;
            Expr.Cpx c = Expr.parse(e).eval(null);
            Expr.DEG = oldDeg;
            if (Math.abs(c.im) > 1e-12) return null;
            return c.re;
        } catch (Exception ex) { return null; }
    }
    void refreshCalc() {
        if (calcDisplay == null) return;
        calcDisplay.setText(calcExpr.isEmpty() ? "0" : calcExpr);
        updateCalcPreview();
    }
    void updateCalcPreview() {
        if (calcPreview == null) return;
        if (!calcMsg.isEmpty()) { calcPreview.setText(calcMsg); return; }
        Double v = calcValue();
        if (v == null) { calcPreview.setText(calcExpr.isEmpty() ? "" : "…"); return; }
        if (exactMode) {
            String frac = null;
            try { frac = MathExtras.exactFraction(normalizedCalcExpr()); } catch (Throwable ignored) {}
            if (frac == null || frac.trim().isEmpty()) {
                try { frac = MathExtras.toFraction(v); } catch (Throwable ignored) {}
            }
            if (frac != null && frac.contains("/")) {
                calcPreview.setText("= " + frac + "  (≈ " + Expr.fmtNum(v) + ")");
                return;
            }
        }
        calcPreview.setText("= " + Expr.fmtNum(v));
    }
    String normalizedCalcExpr() {
        return calcExpr.replace("π", "pi").replace("√", "sqrt")
            .replace("ans", "(" + ans + ")").trim();
    }
    boolean sessionApplicable(String input) {
        if (input == null || input.isEmpty()) return false;
        ensureSession();
        // assignment a=5 or definition f(x)=x^2
        if (input.matches("^[A-Za-z]\\w*\\s*(\\(\\s*[A-Za-z]\\s*\\))?\\s*=.*")) return true;
        for (String name : calcSession.vars.keySet())
            if (input.matches(".*\\b" + java.util.regex.Pattern.quote(name) + "\\b.*")) return true;
        for (String name : calcSession.funcs.keySet())
            if (input.matches(".*\\b" + java.util.regex.Pattern.quote(name) + "\\s*\\(.*")) return true;
        return false;
    }
    // ---- history tape (max 50, persisted) ----
    List<String> tapeEntries() {
        List<String> out = new ArrayList<>();
        for (String line : prefs.getString("calcTape", "").split("\n"))
            if (!line.trim().isEmpty()) out.add(line);
        return out;
    }
    void appendTape(String entry) {
        List<String> items = tapeEntries();
        items.add(entry);
        while (items.size() > 50) items.remove(0);
        prefs.edit().putString("calcTape", String.join("\n", items)).apply();
        renderTape();
    }
    void renderTape() {
        if (tapeBox == null) return;
        tapeBox.removeAllViews();
        List<String> items = tapeEntries();
        if (items.isEmpty()) {
            tapeBox.addView(tv("এখনো কিছু নেই — = চাপলেই এখানে জমবে", 12, MUTED, false));
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            final String entry = items.get(i);
            Button chip = btn(entry, CARD, MUTED, 12);
            chip.setMinHeight(dp(40));
            LinearLayout.LayoutParams cp = lp(-2, dp(40), 0); cp.rightMargin = dp(6);
            chip.setOnClickListener(v -> {
                int eq = entry.lastIndexOf(" = ");
                calcExpr = eq > 0 ? entry.substring(0, eq) : entry;
                calcMsg = "";
                refreshCalc();
            });
            chip.setOnLongClickListener(v -> {
                List<String> cur = tapeEntries();
                if (idx < cur.size()) cur.remove(idx);
                prefs.edit().putString("calcTape", String.join("\n", cur)).apply();
                renderTape();
                toast("টেপ থেকে মুছে গেছে");
                return true;
            });
            tapeBox.addView(chip, cp);
        }
    }
    void varDialog() {
        ensureSession();
        LinearLayout page = col();
        page.setPadding(dp(18), dp(14), dp(18), dp(18));
        page.setBackgroundColor(BG);
        page.addView(tv("চলক ও ফাংশন · Variables & Functions", 17, INK, true));
        page.addView(tv("ক্যালকুলেটরে লিখুন: a=5 তারপর = · f(x)=x^2 তারপর = · এরপর a+f(2) লিখে = চাপলেই হবে। চাপ দিলে নাম বসবে।",
            13, MUTED, false));
        LinearLayout list = col();
        page.addView(list);
        AlertDialog dlg = new AlertDialog.Builder(this).setView(scroll(page)).create();
        Runnable render = new Runnable() {
            public void run() {
                list.removeAllViews();
                if (calcSession.vars.isEmpty() && calcSession.funcs.isEmpty()) {
                    TextView empty = tv("\nএখনো কোনো চলক/ফাংশন নেই। উপরের মতো করে বানান — সব ফ্রি, সীমা নেই।",
                        14, MUTED, false);
                    list.addView(empty);
                    return;
                }
                for (java.util.Map.Entry<String, Double> en : calcSession.vars.entrySet()) {
                    list.addView(varRow(en.getKey(), en.getKey() + " = " + Expr.fmtNum(en.getValue()),
                        en.getKey(), true, this));
                }
                for (java.util.Map.Entry<String, String> en : calcSession.funcs.entrySet()) {
                    list.addView(varRow(en.getKey(), en.getKey() + "(x) = " + en.getValue(),
                        en.getKey() + "(", false, this));
                }
            }
        };
        render.run();
        dlg.show();
        varDialogRef = dlg;
    }
    AlertDialog varDialogRef;
    View varRow(String name, String label, String insert, boolean isVar, Runnable rerender) {
        LinearLayout r = row();
        r.setBackground(roundStroke(CARD, LINE, 12));
        r.setPadding(dp(14), dp(8), dp(8), dp(8));
        r.addView(tv(label, 16, INK, true), lp(0, -2, 1));
        TextView del = tv("✕ মুছুন", 13, BAD, true);
        del.setPadding(dp(12), dp(10), dp(8), dp(10));
        del.setOnClickListener(v -> {
            if (isVar) calcSession.vars.remove(name); else calcSession.funcs.remove(name);
            persistSession();
            rerender.run();
            toast(name + " মুছে গেছে");
        });
        r.addView(del);
        LinearLayout.LayoutParams rp = lp(-1, -2, 0); rp.topMargin = dp(8);
        r.setLayoutParams(rp);
        r.setOnClickListener(v -> {
            calcExpr += insert;
            if (varDialogRef != null) varDialogRef.dismiss();
            if (tab == 1) refreshCalc(); else showTab(1);
        });
        return r;
    }
    void bigPrecisionDialog() {
        String expr = normalizedCalcExpr();
        LinearLayout page = col();
        page.setPadding(dp(18), dp(14), dp(18), dp(18));
        page.setBackgroundColor(BG);
        page.addView(tv("Big নির্ভুলতা · 30-digit precision", 17, INK, true));
        page.addView(tv(expr.isEmpty() ? "(ক্যালকুলেটরে আগে রাশি লিখুন)" : expr, 15, MUTED, false));
        String result;
        if (expr.isEmpty()) result = "আগে ক্যালকুলেটরে একটি রাশি লিখুন, তারপর Big চাপুন।";
        else {
            try { result = MathExtras.evalBig(expr, 30); }
            catch (Throwable t) {
                result = "এই রাশি 30-অঙ্ক নির্ভুলতায় হিসাব করা গেল না"
                    + (t.getMessage() == null ? "।" : ": " + t.getMessage())
                    + "\nভুয়া অঙ্ক বানানো হবে না।";
            }
        }
        TextView res = tv(result, 17, ACCENT2, true);
        res.setPadding(0, dp(12), 0, 0);
        res.setTextIsSelectable(true);
        page.addView(res);
        Button copy = btn("কপি Copy", CARD2, INK, 14);
        LinearLayout.LayoutParams cp = lp(-1, dp(48), 0); cp.topMargin = dp(14);
        final String toCopy = result;
        copy.setOnClickListener(v -> { copyText(toCopy, "MathBolt Big"); toast("কপি হয়েছে ✓"); });
        page.addView(copy, cp);
        new AlertDialog.Builder(this).setView(scroll(page)).show();
    }

    // ================= TOOLS (statistics / triangle / coordinate / number theory) =================
    // WolframAlpha/Symbolab/GeoGebra-style toolboxes, own implementation, all free.
    EditText toolInput(String hint, boolean numeric) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(MUTED); e.setTextColor(INK); e.setTextSize(16);
        e.setBackground(roundStroke(CARD, LINE, 12));
        e.setPadding(dp(14), dp(10), dp(14), dp(10));
        if (numeric) e.setInputType(InputType.TYPE_CLASS_NUMBER
            | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        LinearLayout.LayoutParams ep = lp(-1, dp(54), 0); ep.topMargin = dp(10);
        e.setLayoutParams(ep);
        return e;
    }
    LinearLayout toolPage(String title, String sub) {
        LinearLayout page = col();
        page.setPadding(dp(18), dp(14), dp(18), dp(18));
        page.setBackgroundColor(BG);
        page.addView(tv(title, 18, INK, true));
        page.addView(tv(sub, 13, MUTED, false));
        return page;
    }
    void toolsDialog() {
        LinearLayout page = toolPage("🧰 Tools সরঞ্জাম",
            "সব ফ্রি, সীমা নেই · Everything free and unlimited");
        AlertDialog dlg = new AlertDialog.Builder(this).setView(scroll(page)).create();
        String[][] items = {
            {"📊 পরিসংখ্যান · Statistics", "mean, median, mode, SD, variance…"},
            {"△ ত্রিভুজ সমাধান · Triangle solver", "SSS / SAS / ASA — সব বাহু ও কোণ"},
            {"📍 স্থানাঙ্ক জ্যামিতি · Coordinate geometry", "distance, midpoint, slope, line…"},
            {"🔢 সংখ্যাতত্ত্ব ও ভিত্তি · Number theory & bases", "gcd, lcm, prime, binary/hex…"},
        };
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            LinearLayout card = col();
            card.setBackground(roundStroke(CARD, LINE, 14));
            card.setPadding(dp(16), dp(12), dp(16), dp(12));
            card.addView(tv(items[i][0], 16, INK, true));
            card.addView(tv(items[i][1], 13, MUTED, false));
            LinearLayout.LayoutParams cp = lp(-1, -2, 0); cp.topMargin = dp(10);
            card.setOnClickListener(v -> {
                dlg.dismiss();
                if (idx == 0) statsDialog();
                else if (idx == 1) triangleDialog();
                else if (idx == 2) coordinateDialog();
                else numberTheoryDialog();
            });
            page.addView(card, cp);
        }
        dlg.show();
    }
    void statsDialog() {
        LinearLayout page = toolPage("📊 পরিসংখ্যান · Statistics",
            "সংখ্যাগুলো কমা বা ফাঁক দিয়ে লিখুন · e.g. 2, 4, 4, 4, 5, 5, 7, 9");
        EditText input = toolInput("2, 4, 4, 4, 5, 5, 7, 9", false);
        input.setMinLines(2);
        page.addView(input);
        Button go = btn("হিসাব করুন · Compute", ACCENT, 0xFF1A1200, 16);
        LinearLayout.LayoutParams gp = lp(-1, dp(54), 0); gp.topMargin = dp(12);
        page.addView(go, gp);
        AlertDialog dlg = new AlertDialog.Builder(this).setView(scroll(page)).create();
        go.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) { toast("আগে সংখ্যাগুলো লিখুন।"); return; }
            try {
                Solution sol = MathExtras.statsSolution(text, true);
                dlg.dismiss();
                showSolutionDialog("📊 পরিসংখ্যান · Statistics", sol, true);
            } catch (Throwable t) { toast("পরিসংখ্যান হিসাব করা গেল না — সংখ্যাগুলো ঠিক করে লিখুন।"); }
        });
        dlg.show();
    }
    void triangleDialog() {
        LinearLayout page = toolPage("△ ত্রিভুজ সমাধান · Triangle solver",
            "যা জানা আছে বেছে নিন, মান বসান — বাকি সব বাহু ও কোণ বের হবে।");
        final String[] modeT = {"SSS"};
        LinearLayout chips = row(); chips.setPadding(0, dp(12), 0, 0);
        TextView labels = tv("", 14, ACCENT, true);
        labels.setPadding(0, dp(12), 0, 0);
        EditText f1 = toolInput("", true), f2 = toolInput("", true), f3 = toolInput("", true);
        Runnable refreshLabels = () -> {
            if (modeT[0].equals("SSS")) {
                labels.setText("তিন বাহু · Three sides");
                f1.setHint("a"); f2.setHint("b"); f3.setHint("c");
            } else if (modeT[0].equals("SAS")) {
                labels.setText("দুই বাহু ও মাঝের কোণ · Two sides + included angle");
                f1.setHint("b"); f2.setHint("কোণ A (ডিগ্রি)"); f3.setHint("c");
            } else {
                labels.setText("দুই কোণ ও মাঝের বাহু · Two angles + included side");
                f1.setHint("কোণ A (ডিগ্রি)"); f2.setHint("বাহু c"); f3.setHint("কোণ B (ডিগ্রি)");
            }
        };
        for (String m : new String[]{"SSS", "SAS", "ASA"}) {
            Button chip = btn(m, CARD2, INK, 15);
            LinearLayout.LayoutParams cp = lp(0, dp(50), 1); cp.rightMargin = dp(6);
            chip.setOnClickListener(v -> {
                modeT[0] = m;
                for (int i = 0; i < chips.getChildCount(); i++) {
                    Button b = (Button) chips.getChildAt(i);
                    boolean sel = b.getText().toString().equals(m);
                    b.setBackground(round(sel ? ACCENT : CARD2, 14));
                    b.setTextColor(sel ? 0xFF1A1200 : INK);
                }
                refreshLabels.run();
            });
            chips.addView(chip, cp);
        }
        page.addView(chips);
        page.addView(labels);
        page.addView(f1); page.addView(f2); page.addView(f3);
        Button go = btn("সমাধান · Solve triangle", ACCENT, 0xFF1A1200, 16);
        LinearLayout.LayoutParams gp = lp(-1, dp(54), 0); gp.topMargin = dp(14);
        page.addView(go, gp);
        AlertDialog dlg = new AlertDialog.Builder(this).setView(scroll(page)).create();
        // select SSS initially
        chips.getChildAt(0).performClick();
        go.setOnClickListener(v -> {
            double v1, v2, v3;
            try {
                v1 = Double.parseDouble(f1.getText().toString().trim());
                v2 = Double.parseDouble(f2.getText().toString().trim());
                v3 = Double.parseDouble(f3.getText().toString().trim());
            } catch (Exception e) { toast("তিনটি মানই সংখ্যায় লিখুন।"); return; }
            try {
                Solution sol = modeT[0].equals("SSS") ? MathExtras.triangleSSS(v1, v2, v3, true)
                    : modeT[0].equals("SAS") ? MathExtras.triangleSAS(v1, v2, v3, true)
                    : MathExtras.triangleASA(v1, v2, v3, true);
                dlg.dismiss();
                showSolutionDialog("△ ত্রিভুজ · Triangle (" + modeT[0] + ")", sol, true);
            } catch (Throwable t) {
                toast("এই মান দিয়ে ত্রিভুজ হয় না — মানগুলো যাচাই করুন।");
            }
        });
        dlg.show();
    }
    void coordinateDialog() {
        LinearLayout page = toolPage("📍 স্থানাঙ্ক জ্যামিতি · Coordinate geometry",
            "উদাহরণ · Examples:\ndistance (1,2) (4,6)\nmidpoint (1,2) (4,6)\nslope (1,2) (4,6)\nline through (1,2) (4,6)");
        EditText input = toolInput("distance (1,2) (4,6)", false);
        page.addView(input);
        Button go = btn("সমাধান · Solve", ACCENT, 0xFF1A1200, 16);
        LinearLayout.LayoutParams gp = lp(-1, dp(54), 0); gp.topMargin = dp(12);
        page.addView(go, gp);
        AlertDialog dlg = new AlertDialog.Builder(this).setView(scroll(page)).create();
        go.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) { toast("আগে লিখুন — উপরের উদাহরণের মতো।"); return; }
            Solution sol = null;
            try { sol = MathExtras.coordinate(text, true); } catch (Throwable ignored) {}
            if (sol == null) {
                toast("এই লেখা বোঝা যায়নি — উদাহরণের আকারে লিখুন। ভুয়া উত্তর দেওয়া হবে না।");
                return;
            }
            dlg.dismiss();
            showSolutionDialog("📍 স্থানাঙ্ক · Coordinate", sol, true);
        });
        dlg.show();
    }
    void numberTheoryDialog() {
        LinearLayout page = toolPage("🔢 সংখ্যাতত্ত্ব ও ভিত্তি · Number theory & bases",
            "উদাহরণ · Examples:\ngcd 48 36 · lcm 12 18\nprime factors 360 · is 97 prime\n255 to binary · 0b1010 to decimal · ff hex to decimal");
        EditText input = toolInput("gcd 48 36", false);
        page.addView(input);
        Button go = btn("সমাধান · Solve", ACCENT, 0xFF1A1200, 16);
        LinearLayout.LayoutParams gp = lp(-1, dp(54), 0); gp.topMargin = dp(12);
        page.addView(go, gp);
        AlertDialog dlg = new AlertDialog.Builder(this).setView(scroll(page)).create();
        go.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) { toast("আগে লিখুন — উপরের উদাহরণের মতো।"); return; }
            Solution sol = null;
            try { sol = MathExtras.numberTheory(text, true); } catch (Throwable ignored) {}
            if (sol == null) {
                toast("এই লেখা বোঝা যায়নি — উদাহরণের আকারে লিখুন। ভুয়া উত্তর দেওয়া হবে না।");
                return;
            }
            dlg.dismiss();
            showSolutionDialog("🔢 সংখ্যাতত্ত্ব · Number theory", sol, true);
        });
        dlg.show();
    }

    // ================= CONVERT (unit converter) =================
    EditText convInput;
    TextView convResult, convFormula;
    LinearLayout convGrid, convHistBox;
    Button convFromBtn, convToBtn;

    View convertScreen() {
        convCat = prefs.getString("convCat", convCat);
        convFromId = prefs.getString("convFrom", convFromId);
        convToId = prefs.getString("convTo", convToId);
        convValue = prefs.getString("convValue", convValue);
        LinearLayout page = col();
        page.setPadding(dp(16), dp(8), dp(16), dp(16));
        page.addView(tv("একক রূপান্তর · Unit Converter", 18, INK, true));
        page.addView(tv("lb → kg সহ scientific calculator-এর সব রূপান্তর, লিখতে লিখতেই উত্তর। All fx-991CW conversions and more — live as you type.", 13, MUTED, false));

        // category chips (horizontal scroll, no sideways page overflow)
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = row();
        chips.setPadding(0, dp(12), 0, dp(4));
        for (Units.Category c : Units.categories()) {
            Button chip = btn(c.nameBn + " " + c.nameEn,
                c.id.equals(convCat) ? ACCENT : CARD, c.id.equals(convCat) ? 0xFF1A1200 : INK, 13);
            LinearLayout.LayoutParams cp = lp(-2, dp(44), 0); cp.rightMargin = dp(6);
            chip.setOnClickListener(v -> {
                convCat = c.id;
                List<Units.Unit> us = Units.unitsIn(convCat);
                if (us.size() >= 2) { convFromId = us.get(0).id; convToId = us.get(1).id; }
                saveConvState();
                showTab(2);
            });
            chips.addView(chip, cp);
        }
        hsv.addView(chips);
        page.addView(hsv);

        LinearLayout card = col();
        card.setBackground(roundStroke(CARD, LINE, 18));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams cardLp = lp(-1, -2, 0); cardLp.topMargin = dp(8);
        convInput = new EditText(this);
        convInput.setText(convValue);
        convInput.setTextColor(INK); convInput.setTextSize(26);
        convInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        convInput.setBackground(roundStroke(CARD2, LINE, 14));
        convInput.setPadding(dp(14), dp(10), dp(14), dp(10));
        convInput.setHint("মান · Value");
        convInput.setHintTextColor(MUTED);
        card.addView(convInput, lp(-1, dp(60), 0));

        LinearLayout unitRow = row();
        unitRow.setPadding(0, dp(10), 0, 0);
        convFromBtn = btn("", CARD2, INK, 15);
        convToBtn = btn("", CARD2, INK, 15);
        Button swap = btn("⇄", ACCENT, 0xFF1A1200, 20);
        convFromBtn.setOnClickListener(v -> unitPicker(true));
        convToBtn.setOnClickListener(v -> unitPicker(false));
        swap.setOnClickListener(v -> {
            String t = convFromId; convFromId = convToId; convToId = t;
            saveConvState(); updateConv();
        });
        LinearLayout.LayoutParams up1 = lp(0, dp(54), 1); up1.rightMargin = dp(6);
        LinearLayout.LayoutParams up2 = lp(dp(56), dp(54), 0); up2.rightMargin = dp(6);
        unitRow.addView(convFromBtn, up1);
        unitRow.addView(swap, up2);
        unitRow.addView(convToBtn, lp(0, dp(54), 1));
        card.addView(unitRow);

        convResult = tv("", 28, ACCENT2, true);
        convResult.setGravity(Gravity.END);
        convResult.setPadding(0, dp(14), 0, 0);
        convResult.setTextIsSelectable(true);
        card.addView(convResult);
        convFormula = tv("", 13, MUTED, false);
        convFormula.setGravity(Gravity.END);
        card.addView(convFormula);

        LinearLayout acts = row();
        acts.setPadding(0, dp(12), 0, 0);
        Button toCalc = btn("⌗ ক্যালকুলেটরে বসান", ACCENT, 0xFF1A1200, 14);
        Button copyB = btn("কপি Copy", CARD2, INK, 14);
        toCalc.setOnClickListener(v -> {
            Double r = convCompute();
            if (r == null) { toast("আগে সঠিক মান লিখুন।"); return; }
            calcExpr += "(" + trimNum(r) + ")";
            saveConvHistory();
            showTab(1);
            toast("ক্যালকুলেটরে বসানো হয়েছে ✓");
        });
        copyB.setOnClickListener(v -> {
            Double r = convCompute();
            if (r == null) { toast("আগে সঠিক মান লিখুন।"); return; }
            Units.Unit to = Units.byId(convToId);
            copyText(Expr.fmtNum(r) + " " + (to == null ? "" : to.symbol), "MathBolt conversion");
            saveConvHistory();
            toast("কপি হয়েছে ✓");
        });
        LinearLayout.LayoutParams ap1 = lp(0, dp(50), 1); ap1.rightMargin = dp(6);
        acts.addView(toCalc, ap1);
        acts.addView(copyB, lp(0, dp(50), 1));
        card.addView(acts);
        page.addView(card, cardLp);

        TextView gridTitle = tv("\nসব এককে একসাথে · In every unit (চাপ দিলে ওই একক হবে)", 14, ACCENT, true);
        page.addView(gridTitle);
        convGrid = col();
        page.addView(convGrid);

        LinearLayout histHead = row();
        histHead.setPadding(0, dp(16), 0, dp(4));
        histHead.addView(tv("রূপান্তরের ইতিহাস · Conversion history", 14, ACCENT, true), lp(0, -2, 1));
        TextView clearH = tv("মুছুন", 13, BAD, true);
        clearH.setPadding(dp(10), dp(6), dp(4), dp(6));
        clearH.setOnClickListener(v -> { prefs.edit().remove("convHistory").apply(); renderConvHistory(); });
        histHead.addView(clearH);
        page.addView(histHead);
        convHistBox = col();
        page.addView(convHistBox);

        convInput.addTextChangedListener(new TextWatcher() {
            public void afterTextChanged(Editable e) { convValue = e.toString(); saveConvState(); updateConv(); }
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
        });
        updateConv();
        renderConvHistory();
        return scroll(page);
    }
    void saveConvState() {
        prefs.edit().putString("convCat", convCat).putString("convFrom", convFromId)
            .putString("convTo", convToId).putString("convValue", convValue).apply();
    }
    Double convCompute() {
        try {
            double v = Double.parseDouble(convValue.trim());
            Units.Unit f = Units.byId(convFromId), t = Units.byId(convToId);
            if (f == null || t == null) return null;
            return Units.convert(v, f, t);
        } catch (Exception e) { return null; }
    }
    void updateConv() {
        if (convResult == null) return;
        Units.Unit f = Units.byId(convFromId), t = Units.byId(convToId);
        if (convFromBtn != null && f != null) convFromBtn.setText(f.symbol + " · " + f.nameBn);
        if (convToBtn != null && t != null) convToBtn.setText(t.symbol + " · " + t.nameBn);
        Double r = convCompute();
        if (r == null || f == null || t == null) {
            convResult.setText("…");
            convFormula.setText("মান লিখুন · Type a value");
        } else {
            convResult.setText("= " + Expr.fmtNum(r) + " " + t.symbol);
            double one = Units.convert(1, f, t);
            convFormula.setText(convCat.equals("temperature") || convCat.equals("fuel")
                ? f.symbol + " → " + t.symbol
                : "1 " + f.symbol + " = " + Expr.fmtNum(one) + " " + t.symbol);
        }
        // live grid: value in every unit of the category
        if (convGrid != null) {
            convGrid.removeAllViews();
            double v;
            try { v = Double.parseDouble(convValue.trim()); } catch (Exception e) { v = Double.NaN; }
            for (Units.Unit u : Units.unitsIn(convCat)) {
                LinearLayout rrow = row();
                rrow.setBackground(roundStroke(u.id.equals(convToId) ? CARD2 : CARD, LINE, 12));
                rrow.setPadding(dp(14), dp(9), dp(14), dp(9));
                rrow.addView(tv(u.symbol + "  " + u.nameBn + " · " + u.nameEn, 14, INK, u.id.equals(convToId)), lp(0, -2, 1));
                String val = "…";
                if (!Double.isNaN(v) && f != null) {
                    try { val = Expr.fmtNum(Units.convert(v, f, u)); } catch (Exception ignored) {}
                }
                TextView vv = tv(val, 15, ACCENT2, true);
                rrow.addView(vv);
                LinearLayout.LayoutParams rp = lp(-1, -2, 0); rp.topMargin = dp(6);
                rrow.setOnClickListener(x -> { convToId = u.id; saveConvState(); updateConv(); });
                convGrid.addView(rrow, rp);
            }
        }
    }
    void unitPicker(boolean isFrom) {
        LinearLayout list = col();
        list.setPadding(dp(16), dp(10), dp(16), dp(16));
        list.setBackgroundColor(BG);
        list.addView(tv(isFrom ? "কোন একক থেকে · From" : "কোন এককে · To", 17, INK, true));
        AlertDialog dlg = new AlertDialog.Builder(this).setView(scroll(list)).create();
        for (Units.Unit u : Units.unitsIn(convCat)) {
            TextView item = tv(u.symbol + "   " + u.nameBn + " · " + u.nameEn, 16, INK, false);
            item.setPadding(dp(12), dp(13), dp(12), dp(13));
            item.setBackground(roundStroke(CARD, LINE, 12));
            LinearLayout.LayoutParams ip = lp(-1, -2, 0); ip.topMargin = dp(8);
            item.setOnClickListener(v -> {
                if (isFrom) convFromId = u.id; else convToId = u.id;
                saveConvState(); updateConv(); dlg.dismiss();
            });
            list.addView(item, ip);
        }
        dlg.show();
    }
    void saveConvHistory() {
        Double r = convCompute();
        Units.Unit f = Units.byId(convFromId), t = Units.byId(convToId);
        if (r == null || f == null || t == null) return;
        String entry = convValue.trim() + " " + f.symbol + " = " + Expr.fmtNum(r) + " " + t.symbol;
        String raw = prefs.getString("convHistory", "");
        List<String> items = new ArrayList<>();
        items.add(entry);
        for (String line : raw.split("\n")) if (!line.trim().isEmpty() && !line.equals(entry)) items.add(line);
        while (items.size() > 50) items.remove(items.size() - 1);
        prefs.edit().putString("convHistory", String.join("\n", items)).apply();
        renderConvHistory();
    }
    void renderConvHistory() {
        if (convHistBox == null) return;
        convHistBox.removeAllViews();
        String raw = prefs.getString("convHistory", "");
        if (raw.trim().isEmpty()) {
            convHistBox.addView(tv("এখনো কোনো রূপান্তর রাখা হয়নি।", 13, MUTED, false));
            return;
        }
        for (String line : raw.split("\n")) {
            if (line.trim().isEmpty()) continue;
            TextView item = tv(line, 15, INK, false);
            item.setPadding(dp(14), dp(10), dp(14), dp(10));
            item.setBackground(roundStroke(CARD, LINE, 12));
            LinearLayout.LayoutParams ip = lp(-1, -2, 0); ip.topMargin = dp(6);
            final String entry = line;
            item.setOnClickListener(v -> { copyText(entry, "MathBolt conversion"); toast("কপি হয়েছে ✓"); });
            convHistBox.addView(item, ip);
        }
    }
    void copyText(String text, String label) {
        android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText(label, text));
    }

    // ================= CONSTANTS / FORMULA PICKERS (from calculator) =================
    void constantsDialog(boolean insertToCalc) {
        LinearLayout page = col();
        page.setPadding(dp(16), dp(12), dp(16), dp(16));
        page.setBackgroundColor(BG);
        page.addView(tv("ধ্রুবক · Constants (মান সংরক্ষিত)", 18, INK, true));
        page.addView(tv("চাপ দিলে মান ক্যালকুলেটরে বসবে · Tap to insert · লম্বা চাপে কপি", 13, MUTED, false));
        EditText search = new EditText(this);
        search.setHint("খুঁজুন · Search (c, প্লাংক, Planck, π, Kw…)");
        search.setHintTextColor(MUTED); search.setTextColor(INK); search.setTextSize(16);
        search.setBackground(roundStroke(CARD, LINE, 14));
        search.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams sep = lp(-1, dp(52), 0); sep.topMargin = dp(10); sep.bottomMargin = dp(6);
        page.addView(search, sep);
        LinearLayout list = col();
        page.addView(list);
        AlertDialog dlg = new AlertDialog.Builder(this).setView(scroll(page)).create();
        Runnable render = () -> {
            list.removeAllViews();
            String q = search.getText().toString().trim();
            String lastCat = "";
            for (Constants.Const c : Constants.search(q)) {
                if (!c.category.equals(lastCat)) {
                    lastCat = c.category;
                    TextView ch = tv(c.category, 14, ACCENT, true);
                    ch.setPadding(dp(2), dp(14), 0, dp(4));
                    list.addView(ch);
                }
                LinearLayout card = col();
                card.setBackground(roundStroke(CARD, LINE, 12));
                card.setPadding(dp(14), dp(9), dp(14), dp(9));
                card.addView(tv(c.symbol + "   " + c.nameBn + " · " + c.nameEn, 15, INK, true));
                card.addView(tv(Expr.fmtNum(c.value) + (c.unit.isEmpty() ? "" : " " + c.unit)
                    + (c.note.isEmpty() ? "" : "   (" + c.note + ")"), 13, MUTED, false));
                LinearLayout.LayoutParams cp = lp(-1, -2, 0); cp.bottomMargin = dp(7);
                card.setOnClickListener(v -> {
                    if (insertToCalc) {
                        calcExpr += c.insert;
                        dlg.dismiss();
                        if (tab == 1) refreshCalc(); else showTab(1);
                        toast(c.symbol + " বসানো হয়েছে ✓");
                    } else {
                        copyText(String.valueOf(c.value), c.symbol);
                        toast("কপি হয়েছে: " + c.symbol + " = " + Expr.fmtNum(c.value));
                    }
                });
                card.setOnLongClickListener(v -> {
                    copyText(String.valueOf(c.value), c.symbol);
                    toast("কপি হয়েছে: " + c.symbol + " = " + Expr.fmtNum(c.value));
                    return true;
                });
                list.addView(card, cp);
            }
            if (list.getChildCount() == 0) list.addView(tv("কিছু পাওয়া যায়নি।", 14, MUTED, false));
        };
        search.addTextChangedListener(new TextWatcher() {
            public void afterTextChanged(Editable e) { render.run(); }
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
        });
        render.run();
        dlg.show();
    }
    void formulasDialog() {
        LinearLayout page = col();
        page.setPadding(dp(16), dp(12), dp(16), dp(16));
        page.setBackgroundColor(BG);
        page.addView(tv("সূত্র · Formulas", 18, INK, true));
        page.addView(tv("চাপ দিলে উদাহরণ অঙ্ক সমাধান হবে · Tap to try a worked example", 13, MUTED, false));
        EditText search = new EditText(this);
        search.setHint("খুঁজুন · Search");
        search.setHintTextColor(MUTED); search.setTextColor(INK); search.setTextSize(16);
        search.setBackground(roundStroke(CARD, LINE, 14));
        search.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams sep = lp(-1, dp(52), 0); sep.topMargin = dp(10); sep.bottomMargin = dp(6);
        page.addView(search, sep);
        LinearLayout list = col();
        page.addView(list);
        AlertDialog dlg = new AlertDialog.Builder(this).setView(scroll(page)).create();
        Runnable render = () -> {
            list.removeAllViews();
            String q = search.getText().toString().toLowerCase().trim();
            int shown = 0;
            for (Formulas.Item it : Formulas.all(true)) {
                if (!q.isEmpty() && !(it.chapter + it.title + it.formula).toLowerCase().contains(q)) continue;
                LinearLayout card = col();
                card.setBackground(roundStroke(CARD, LINE, 12));
                card.setPadding(dp(14), dp(9), dp(14), dp(9));
                card.addView(tv(it.title, 15, INK, true));
                card.addView(tv(it.formula, 13, MUTED, false));
                LinearLayout.LayoutParams cp = lp(-1, -2, 0); cp.bottomMargin = dp(7);
                card.setOnClickListener(v -> {
                    dlg.dismiss();
                    lastProblem = it.insert;
                    showTab(0);
                    problemInput.setText(it.insert);
                    doSolve();
                });
                list.addView(card, cp);
                if (++shown >= 200) break;
            }
            if (shown == 0) list.addView(tv("কিছু পাওয়া যায়নি।", 14, MUTED, false));
        };
        search.addTextChangedListener(new TextWatcher() {
            public void afterTextChanged(Editable e) { render.run(); }
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
        });
        render.run();
        dlg.show();
    }

    // ================= GRAPH =================
    List<GraphEngine.Curve> graphCurves;
    TextView graphLegend, graphTrace;
    static final int[] CURVE_COLORS = {0xFFFFB300, 0xFF2DD4BF, 0xFFF472B6, 0xFF60A5FA, 0xFFA3E635, 0xFFF87171};

    View graphScreen() {
        LinearLayout page = col();
        page.setPadding(dp(16), dp(8), dp(16), dp(12));
        page.addView(tv("লেখচিত্র · Graph", 18, INK, true));
        page.addView(tv("function বা সমীকরণ দিন — y=x^2-4x+3 · x^2+y^2=25 · r=2cos(theta) · x=cos t, y=sin t · y>x^2 — একসাথে অনেকগুলো ; দিয়ে।",
            13, MUTED, false));
        LinearLayout r = row();
        r.setPadding(0, dp(10), 0, dp(6));
        graphInput = new EditText(this);
        graphInput.setText(prefs.getString("graphFn", "y=x^2-4x+3"));
        graphInput.setTextColor(INK); graphInput.setTextSize(16);
        graphInput.setBackground(roundStroke(CARD, LINE, 14));
        graphInput.setPadding(dp(14), dp(10), dp(14), dp(10));
        graphInput.setSingleLine(true);
        graphInput.setHint("y=sin x  ·  x^2/9+y^2/4=1  ·  y=x^2; y=x");
        graphInput.setHintTextColor(MUTED);
        Button draw = btn("আঁকুন Draw", ACCENT, 0xFF1A1200, 15);
        LinearLayout.LayoutParams gp = lp(0, dp(52), 1); gp.rightMargin = dp(8);
        r.addView(graphInput, gp);
        r.addView(draw, lp(dp(120), dp(52), 0));
        page.addView(r);

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout exRow = row();
        String[] gex = {"y=x^2-4x+3", "y=a*x^2+b*x+c", "x^2+y^2=25", "x^2/9+y^2/4=1", "y=sin x", "y=x^2; y=x",
            "r=2cos(theta)", "x=cos t, y=sin t", "y>x^2", "xy=4", "y=e^x; y=ln x"};
        for (String ex : gex) {
            Button c = btn(ex, CARD, MUTED, 12);
            LinearLayout.LayoutParams cp = lp(-2, dp(40), 0); cp.rightMargin = dp(6);
            c.setOnClickListener(v -> { graphInput.setText(ex); drawGraph(); });
            exRow.addView(c, cp);
        }
        hsv.addView(exRow);
        page.addView(hsv);
        // GeoGebra-style parameter sliders (free): a/b/c/... in the input get a
        // slider each; dragging redraws live with the value substituted.
        sliderBox = col();
        page.addView(sliderBox);

        graphLegend = tv("", 13, INK, true);
        graphLegend.setPadding(dp(2), dp(8), dp(2), dp(2));
        page.addView(graphLegend);

        graphView = new GraphView(this);
        graphView.setBackground(roundStroke(CARD, LINE, 18));
        page.addView(graphView, lp(-1, 0, 1));

        graphTrace = tv("curve-এ চাপ দিলে (x, y) দেখাবে · লম্বা চাপে স্পর্শক (tangent) · দুই আঙুলে zoom, টেনে সরান", 12, MUTED, false);
        graphTrace.setPadding(dp(4), dp(8), dp(4), 0);
        page.addView(graphTrace);
        graphInfo = tv("", 14, MUTED, false);
        graphInfo.setPadding(dp(4), dp(6), dp(4), 0);
        graphInfo.setTextIsSelectable(true);
        page.addView(graphInfo);

        LinearLayout acts = row();
        acts.setPadding(0, dp(10), 0, 0);
        Button fit = btn("⛶ Auto-fit", CARD2, INK, 14);
        Button save = btn("💾 ছবি Save", CARD2, INK, 14);
        Button share = btn("শেয়ার Share", CARD2, INK, 14);
        fit.setOnClickListener(v -> { if (graphView != null) graphView.autoFit(); });
        save.setOnClickListener(v -> saveGraphImage(false));
        share.setOnClickListener(v -> saveGraphImage(true));
        LinearLayout.LayoutParams a1 = lp(0, dp(48), 1); a1.rightMargin = dp(6);
        LinearLayout.LayoutParams a2 = lp(0, dp(48), 1); a2.rightMargin = dp(6);
        acts.addView(fit, a1); acts.addView(save, a2); acts.addView(share, lp(0, dp(48), 1));
        page.addView(acts);

        draw.setOnClickListener(v -> drawGraph());
        drawGraph();
        return page;
    }
    void drawGraph() { drawGraph(true); }
    void drawGraph(boolean rebuildSliders) {
        String fn = graphInput.getText().toString().trim();
        prefs.edit().putString("graphFn", fn).apply();
        if (rebuildSliders) buildSliders(fn);
        String substituted = substituteParams(fn);
        List<GraphEngine.Curve> curves = null;
        try { curves = GraphEngine.parseGraphInput(substituted); } catch (Throwable ignored) {}
        if (curves == null || curves.isEmpty()) {
            graphCurves = null;
            graphView.setCurves(null, !rebuildSliders);
            graphLegend.setText("");
            graphInfo.setText("এই আকারের লেখচিত্র আঁকা গেল না — ভুয়া ছবি দেওয়া হবে না। এভাবে লিখুন: y=x^2-4x+3 · x^2+y^2=25 · x^2/9+y^2/4=1 · r=2cos(theta) · x=cos t, y=sin t · y>x^2");
            return;
        }
        graphCurves = curves;
        graphView.setCurves(curves, !rebuildSliders);
        StringBuilder legend = new StringBuilder();
        String[] dots = {"🟠", "🩵", "🩷", "🔵", "🟢", "🔴"};
        for (int i = 0; i < curves.size(); i++) {
            if (i > 0) legend.append("   ");
            legend.append(dots[i % dots.length]).append(" ").append(curves.get(i).text);
        }
        if (!paramVals.isEmpty()) {
            legend.append("   ·   ");
            boolean firstP = true;
            for (java.util.Map.Entry<Character, Double> en : paramVals.entrySet()) {
                if (!firstP) legend.append(", ");
                firstP = false;
                legend.append(en.getKey()).append("=").append(Expr.fmtNum(en.getValue()));
            }
        }
        graphLegend.setText(legend.toString());
        try { graphInfo.setText(GraphEngine.describe(curves, true)); }
        catch (Throwable t) { graphInfo.setText(""); }
        if (rebuildSliders) hideKeyboard();
    }
    static final String GRAPH_FUNCS =
        "asin|acos|atan|sinh|cosh|tanh|sin|cos|tan|sqrt|ln|log|abs|exp|theta|pi";
    /** Parameter letters: single letters other than x,y,t,r,e,i and function names. */
    List<Character> detectParams(String fn) {
        String cleaned = fn.toLowerCase().replaceAll("\\b(" + GRAPH_FUNCS + ")\\b", " ");
        List<Character> out = new ArrayList<>();
        for (char c : cleaned.toCharArray()) {
            if (c >= 'a' && c <= 'z' && "xyt rei".indexOf(c) < 0 && !out.contains(c)) out.add(c);
        }
        return out;
    }
    void buildSliders(String fn) {
        if (sliderBox == null) return;
        List<Character> params = detectParams(fn);
        java.util.Map<Character, Double> next = new java.util.LinkedHashMap<>();
        for (char c : params) {
            Double cur = paramVals.get(c);
            if (cur == null) cur = (double) prefs.getFloat("graphParam_" + c, 1f);
            next.put(c, Math.max(-5, Math.min(5, cur)));
        }
        paramVals = next;
        sliderBox.removeAllViews();
        if (params.isEmpty()) return;
        TextView head = tv("স্লাইডার · Sliders — টেনে মান বদলান, লেখচিত্র সঙ্গে সঙ্গে বদলাবে",
            13, ACCENT, true);
        head.setPadding(dp(2), dp(8), 0, dp(2));
        sliderBox.addView(head);
        for (char c : params) {
            LinearLayout r = row();
            r.setBackground(roundStroke(CARD, LINE, 12));
            r.setPadding(dp(14), dp(4), dp(14), dp(4));
            TextView label = tv(c + " = " + Expr.fmtNum(paramVals.get(c)), 15, INK, true);
            label.setMinWidth(dp(86));
            SeekBar bar = new SeekBar(this);
            bar.setMax(100); // -5..5 step 0.1
            bar.setProgress((int) Math.round((paramVals.get(c) + 5) * 10));
            bar.setMinimumHeight(dp(48));
            final char pc = c;
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                    double v = -5 + progress / 10.0;
                    paramVals.put(pc, v);
                    label.setText(pc + " = " + Expr.fmtNum(v));
                    if (fromUser) drawGraph(false);
                }
                public void onStartTrackingTouch(SeekBar sb) { keyFeedback(); }
                public void onStopTrackingTouch(SeekBar sb) {
                    prefs.edit().putFloat("graphParam_" + pc,
                        (float) (double) paramVals.get(pc)).apply();
                }
            });
            r.addView(label);
            r.addView(bar, lp(0, dp(48), 1));
            LinearLayout.LayoutParams rp = lp(-1, -2, 0); rp.topMargin = dp(6);
            sliderBox.addView(r, rp);
        }
    }
    /** Substitute "(value)" for each parameter letter, never inside function names. */
    String substituteParams(String fn) {
        if (paramVals.isEmpty()) return fn;
        java.util.regex.Matcher m = java.util.regex.Pattern
            .compile("\\b(" + GRAPH_FUNCS + ")\\b", java.util.regex.Pattern.CASE_INSENSITIVE)
            .matcher(fn);
        StringBuilder out = new StringBuilder();
        int last = 0;
        while (m.find()) {
            out.append(substituteSegment(fn.substring(last, m.start())));
            out.append(m.group());
            last = m.end();
        }
        out.append(substituteSegment(fn.substring(last)));
        return out.toString();
    }
    String substituteSegment(String seg) {
        StringBuilder b = new StringBuilder();
        for (char c : seg.toCharArray()) {
            Double v = paramVals.get(Character.toLowerCase(c));
            if (v != null && Character.isLetter(c)) b.append("(").append(v).append(")");
            else b.append(c);
        }
        return b.toString();
    }
    void saveGraphImage(boolean share) {
        if (graphView == null || graphCurves == null) { toast("আগে লেখচিত্র আঁকুন।"); return; }
        try {
            int w = graphView.getWidth(), h = graphView.getHeight();
            if (w <= 0 || h <= 0) { toast("লেখচিত্র এখনো তৈরি হয়নি।"); return; }
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bmp);
            cv.drawColor(BG);
            graphView.draw(cv);
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.TITLE, "MathBolt graph " + graphInput.getText().toString());
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) { toast("ছবি রাখা গেল না।"); return; }
            OutputStream os = getContentResolver().openOutputStream(uri);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
            os.close();
            if (share) {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("image/png");
                i.putExtra(Intent.EXTRA_STREAM, uri);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(i, "লেখচিত্র শেয়ার করুন"));
            } else toast("ছবি গ্যালারিতে রাখা হয়েছে ✓");
        } catch (Exception e) {
            toast("ছবি রাখা গেল না: " + e.getMessage());
        }
    }

    public class GraphView extends View {
        List<GraphEngine.Curve> curves;
        double cx = 0, cy = 0, scale = 40; // px per unit
        float lastX, lastY, lastDist, downX, downY;
        long downTime;
        GraphEngine.Pt tracePt;
        double[] tangent; // {x0,y0,slope} or null
        Paint axis = new Paint(), grid = new Paint(), curvePaint = new Paint(),
              dot = new Paint(), text = new Paint(), shade = new Paint();
        public GraphView(Context c) {
            super(c);
            axis.setColor(MUTED); axis.setStrokeWidth(2);
            grid.setColor(LINE); grid.setStrokeWidth(1);
            curvePaint.setStrokeWidth(4); curvePaint.setStyle(Paint.Style.STROKE);
            curvePaint.setAntiAlias(true);
            dot.setColor(ACCENT2);
            text.setColor(MUTED); text.setTextSize(dp(11));
            shade.setStyle(Paint.Style.FILL);
        }
        void setCurves(List<GraphEngine.Curve> cs) { setCurves(cs, false); }
        void setCurves(List<GraphEngine.Curve> cs, boolean keepWindow) {
            boolean had = curves != null && !curves.isEmpty();
            curves = cs; tracePt = null; tangent = null;
            if (!(keepWindow && had)) autoFit();
            invalidate();
        }
        void autoFit() {
            if (curves == null || curves.isEmpty()) { cx = 0; cy = 0; scale = dp(40); invalidate(); return; }
            try {
                double[] win = GraphEngine.autoWindow(curves);
                cx = (win[0] + win[1]) / 2; cy = (win[2] + win[3]) / 2;
                int w = getWidth() > 0 ? getWidth() : dp(360);
                int h = getHeight() > 0 ? getHeight() : dp(360);
                double sx = w / Math.max(1e-9, win[1] - win[0]);
                double sy = h / Math.max(1e-9, win[3] - win[2]);
                scale = Math.max(2, Math.min(sx, sy));
            } catch (Throwable t) { cx = 0; cy = 0; scale = dp(40); }
            invalidate();
        }
        float px(double x) { return (float) (getWidth() / 2.0 + (x - cx) * scale); }
        float py(double y) { return (float) (getHeight() / 2.0 - (y - cy) * scale); }
        double ux(float pxv) { return cx + (pxv - getWidth() / 2.0) / scale; }
        double uy(float pyv) { return cy - (pyv - getHeight() / 2.0) / scale; }
        @Override protected void onDraw(Canvas cv) {
            super.onDraw(cv);
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            double xMin = ux(0), xMax = ux(w), yMin = uy(h), yMax = uy(0);
            double step = niceStep(60 / scale);
            for (double gx = Math.floor(xMin / step) * step; gx <= xMax; gx += step) {
                float p = px(gx);
                cv.drawLine(p, 0, p, h, Math.abs(gx) < 1e-9 ? axis : grid);
                if (Math.abs(gx) > 1e-9) cv.drawText(Expr.fmtNum(gx).split(" ")[0], p + 3, py(0) + dp(14), text);
            }
            for (double gy = Math.floor(yMin / step) * step; gy <= yMax; gy += step) {
                float p = py(gy);
                cv.drawLine(0, p, w, p, Math.abs(gy) < 1e-9 ? axis : grid);
                if (Math.abs(gy) > 1e-9) cv.drawText(Expr.fmtNum(gy).split(" ")[0], px(0) + dp(4), p - 3, text);
            }
            if (curves == null) return;
            for (int i = 0; i < curves.size(); i++) {
                GraphEngine.Curve c = curves.get(i);
                int color = CURVE_COLORS[i % CURVE_COLORS.length];
                curvePaint.setColor(color);
                try {
                    switch (c.kind) {
                        case EXPLICIT: {
                            Path path = new Path(); boolean started = false;
                            for (GraphEngine.Pt pt : GraphEngine.sampleExplicit(c, xMin, xMax, Math.max(200, w / 2))) {
                                if (!Double.isFinite(pt.y) || pt.y < yMin - (yMax - yMin) || pt.y > yMax + (yMax - yMin)) { started = false; continue; }
                                if (!started) { path.moveTo(px(pt.x), py(pt.y)); started = true; }
                                else path.lineTo(px(pt.x), py(pt.y));
                            }
                            cv.drawPath(path, curvePaint);
                            break;
                        }
                        case POLAR: drawPolyline(cv, GraphEngine.samplePolar(c, 720), true); break;
                        case PARAMETRIC: drawPolyline(cv, GraphEngine.sampleParametric(c, 720), false); break;
                        case IMPLICIT: {
                            List<GraphEngine.Pt> segs = GraphEngine.implicitSegments(c, xMin, xMax, yMin, yMax, 140, 140);
                            for (int k = 0; k + 1 < segs.size(); k += 2)
                                cv.drawLine(px(segs.get(k).x), py(segs.get(k).y),
                                            px(segs.get(k + 1).x), py(segs.get(k + 1).y), curvePaint);
                            break;
                        }
                        case INEQUALITY: {
                            shade.setColor((color & 0x00FFFFFF) | 0x33000000);
                            int nx = 70, ny = 70;
                            float cw = (float) ((xMax - xMin) / nx * scale), ch = (float) ((yMax - yMin) / ny * scale);
                            for (GraphEngine.Pt pt : GraphEngine.inequalityInside(c, xMin, xMax, yMin, yMax, nx, ny))
                                cv.drawRect(px(pt.x) - cw / 2, py(pt.y) - ch / 2, px(pt.x) + cw / 2, py(pt.y) + ch / 2, shade);
                            // boundary
                            List<GraphEngine.Pt> segs = GraphEngine.implicitSegments(c, xMin, xMax, yMin, yMax, 140, 140);
                            for (int k = 0; k + 1 < segs.size(); k += 2)
                                cv.drawLine(px(segs.get(k).x), py(segs.get(k).y),
                                            px(segs.get(k + 1).x), py(segs.get(k + 1).y), curvePaint);
                            break;
                        }
                    }
                } catch (Throwable ignored) {}
            }
            // markers: roots, extrema, intersections
            Paint marker = new Paint(); marker.setColor(ACCENT2); marker.setAntiAlias(true);
            Paint mText = new Paint(text); mText.setColor(INK);
            try {
                for (GraphEngine.Curve c : curves) {
                    for (GraphEngine.Pt pt : GraphEngine.roots(c)) mark(cv, pt, marker, mText);
                    for (GraphEngine.Pt pt : GraphEngine.extrema(c)) mark(cv, pt, marker, mText);
                }
                for (int i = 0; i < curves.size(); i++)
                    for (int j = i + 1; j < curves.size(); j++)
                        for (GraphEngine.Pt pt : GraphEngine.intersections(curves.get(i), curves.get(j)))
                            mark(cv, pt, marker, mText);
            } catch (Throwable ignored) {}
            if (tangent != null) {
                Paint tp = new Paint(curvePaint); tp.setColor(BAD); tp.setStrokeWidth(3);
                double x0 = tangent[0], y0 = tangent[1], m = tangent[2];
                cv.drawLine(px(xMin), py(y0 + m * (xMin - x0)), px(xMax), py(y0 + m * (xMax - x0)), tp);
            }
            if (tracePt != null) {
                Paint tp = new Paint(); tp.setColor(BAD); tp.setAntiAlias(true);
                cv.drawCircle(px(tracePt.x), py(tracePt.y), dp(6), tp);
                String label = "(" + Expr.fmtNum(tracePt.x) + ", " + Expr.fmtNum(tracePt.y) + ")";
                cv.drawText(label, px(tracePt.x) + dp(9), py(tracePt.y) - dp(9), mText);
            }
        }
        void mark(Canvas cv, GraphEngine.Pt pt, Paint marker, Paint mText) {
            if (!Double.isFinite(pt.x) || !Double.isFinite(pt.y)) return;
            float pxx = px(pt.x), pyy = py(pt.y);
            if (pxx < -20 || pxx > getWidth() + 20 || pyy < -20 || pyy > getHeight() + 20) return;
            cv.drawCircle(pxx, pyy, dp(5), marker);
            cv.drawText("(" + Expr.fmtNum(pt.x).split(" ")[0] + "," + Expr.fmtNum(pt.y).split(" ")[0] + ")",
                pxx + dp(7), pyy - dp(7), mText);
        }
        void drawPolyline(Canvas cv, List<GraphEngine.Pt> pts, boolean close) {
            Path path = new Path(); boolean started = false;
            for (GraphEngine.Pt pt : pts) {
                if (!Double.isFinite(pt.x) || !Double.isFinite(pt.y)) { started = false; continue; }
                if (!started) { path.moveTo(px(pt.x), py(pt.y)); started = true; }
                else path.lineTo(px(pt.x), py(pt.y));
            }
            if (close && started) path.close();
            cv.drawPath(path, curvePaint);
        }
        double niceStep(double raw) {
            double[] steps = {0.05, 0.1, 0.2, 0.5, 1, 2, 5, 10, 20, 50, 100, 200, 500};
            for (double s : steps) if (raw <= s) return s;
            return 1000;
        }
        void traceAt(float fx, float fy, boolean wantTangent) {
            if (curves == null || curves.isEmpty()) return;
            double tx = ux(fx), ty = uy(fy);
            GraphEngine.Pt best = null; GraphEngine.Curve bestCurve = null; double bestD = 1e18;
            double xMin = ux(0), xMax = ux(getWidth()), yMin = uy(getHeight()), yMax = uy(0);
            for (GraphEngine.Curve c : curves) {
                List<GraphEngine.Pt> pts;
                try {
                    switch (c.kind) {
                        case EXPLICIT: pts = GraphEngine.sampleExplicit(c, xMin, xMax, 400); break;
                        case POLAR: pts = GraphEngine.samplePolar(c, 720); break;
                        case PARAMETRIC: pts = GraphEngine.sampleParametric(c, 720); break;
                        default: pts = GraphEngine.implicitSegments(c, xMin, xMax, yMin, yMax, 100, 100); break;
                    }
                } catch (Throwable t) { continue; }
                for (GraphEngine.Pt pt : pts) {
                    if (!Double.isFinite(pt.x) || !Double.isFinite(pt.y)) continue;
                    double d = (pt.x - tx) * (pt.x - tx) + (pt.y - ty) * (pt.y - ty);
                    if (d < bestD) { bestD = d; best = pt; bestCurve = c; }
                }
            }
            if (best == null) return;
            tracePt = best;
            String msg = "বিন্দু (" + Expr.fmtNum(best.x) + ", " + Expr.fmtNum(best.y) + ")  ·  " + bestCurve.text;
            tangent = null;
            if (wantTangent && bestCurve.kind == GraphEngine.Kind.EXPLICIT) {
                try {
                    double h = 1e-5;
                    List<GraphEngine.Pt> a = GraphEngine.sampleExplicit(bestCurve, best.x - h, best.x - h, 1);
                    List<GraphEngine.Pt> b = GraphEngine.sampleExplicit(bestCurve, best.x + h, best.x + h, 1);
                    if (!a.isEmpty() && !b.isEmpty()) {
                        double m = (b.get(0).y - a.get(0).y) / (2 * h);
                        tangent = new double[]{best.x, best.y, m};
                        msg += "\nস্পর্শক: ঢাল dy/dx = " + Expr.fmtNum(m)
                            + " · সমীকরণ y − (" + Expr.fmtNum(best.y) + ") = " + Expr.fmtNum(m)
                            + "(x − (" + Expr.fmtNum(best.x) + "))";
                    }
                } catch (Throwable ignored) {}
            } else if (wantTangent) {
                msg += "\nস্পর্শক শুধু y=f(x) আকারে দেওয়া হয়।";
            }
            if (graphTrace != null) graphTrace.setText(msg);
            invalidate();
        }
        @Override public boolean onTouchEvent(MotionEvent ev) {
            if (ev.getPointerCount() == 2) {
                float dx = ev.getX(0) - ev.getX(1), dy = ev.getY(0) - ev.getY(1);
                float dist = (float) Math.hypot(dx, dy);
                if (ev.getActionMasked() == MotionEvent.ACTION_MOVE && lastDist > 0) {
                    scale = Math.max(2, Math.min(5000, scale * dist / lastDist));
                    invalidate();
                }
                lastDist = dist;
                return true;
            }
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastX = downX = ev.getX(); lastY = downY = ev.getY();
                    lastDist = 0; downTime = System.currentTimeMillis();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (Math.hypot(ev.getX() - downX, ev.getY() - downY) > dp(8)) {
                        cx -= (ev.getX() - lastX) / scale;
                        cy += (ev.getY() - lastY) / scale;
                        invalidate();
                    }
                    lastX = ev.getX(); lastY = ev.getY();
                    return true;
                case MotionEvent.ACTION_UP: {
                    boolean tap = Math.hypot(ev.getX() - downX, ev.getY() - downY) <= dp(8);
                    boolean longPress = System.currentTimeMillis() - downTime > 550;
                    if (tap) traceAt(ev.getX(), ev.getY(), longPress);
                    return true;
                }
            }
            return super.onTouchEvent(ev);
        }
    }

    // ================= FORMULAS =================
    View formulasScreen() {
        LinearLayout page = col();
        page.setPadding(dp(16), dp(8), dp(16), dp(16));
        page.addView(tv("সূত্র ও ধ্রুবক · Formula & Constants Library", 18, INK, true));
        page.addView(tv(Formulas.all(true).size() + "টি সূত্র · " + Constants.all().size()
            + "টি ধ্রুবকের মান — সব অফলাইনে সংরক্ষিত। সূত্রে চাপ দিলে উদাহরণ সমাধান হবে, ধ্রুবকে চাপ দিলে মান ক্যালকুলেটরে বসবে।", 13, MUTED, false));
        LinearLayout libChips = row();
        libChips.setPadding(0, dp(12), 0, 0);
        Button fChip = btn("Σ সূত্র Formulas", libMode.equals("formulas") ? ACCENT : CARD,
            libMode.equals("formulas") ? 0xFF1A1200 : INK, 14);
        Button cChip = btn("ধ্রুবক Constants", libMode.equals("constants") ? ACCENT : CARD,
            libMode.equals("constants") ? 0xFF1A1200 : INK, 14);
        fChip.setOnClickListener(v -> { libMode = "formulas"; showTab(4); });
        cChip.setOnClickListener(v -> { libMode = "constants"; showTab(4); });
        LinearLayout.LayoutParams lc1 = lp(0, dp(48), 1); lc1.rightMargin = dp(6);
        libChips.addView(fChip, lc1);
        libChips.addView(cChip, lp(0, dp(48), 1));
        page.addView(libChips);
        EditText search = new EditText(this);
        search.setHint("খুঁজুন · Search (যেমন: pH, projectile, যোগজ, circle)");
        search.setHintTextColor(MUTED); search.setTextColor(INK); search.setTextSize(16);
        search.setBackground(roundStroke(CARD, LINE, 14));
        search.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams sep = lp(-1, dp(52), 0); sep.topMargin = dp(10); sep.bottomMargin = dp(8);
        page.addView(search, sep);
        LinearLayout list = col();
        page.addView(list);
        Runnable render = () -> {
            list.removeAllViews();
            String q = search.getText().toString().toLowerCase().trim();
            if (libMode.equals("constants")) {
                String lastCat = "";
                int shownC = 0;
                for (Constants.Const c : Constants.search(search.getText().toString().trim())) {
                    if (!c.category.equals(lastCat)) {
                        lastCat = c.category;
                        TextView ch = tv(c.category, 15, ACCENT, true);
                        ch.setPadding(dp(2), dp(14), 0, dp(6));
                        list.addView(ch);
                    }
                    LinearLayout card = col();
                    card.setBackground(roundStroke(CARD, LINE, 14));
                    card.setPadding(dp(14), dp(10), dp(14), dp(10));
                    card.addView(tv(c.symbol + "   " + c.nameBn + " · " + c.nameEn, 15, INK, true));
                    TextView f = tv(Expr.fmtNum(c.value) + (c.unit.isEmpty() ? "" : " " + c.unit)
                        + (c.note.isEmpty() ? "" : "   (" + c.note + ")"), 14, MUTED, false);
                    f.setPadding(0, dp(3), 0, 0);
                    card.addView(f);
                    LinearLayout.LayoutParams cp = lp(-1, -2, 0); cp.bottomMargin = dp(8);
                    card.setOnClickListener(v -> {
                        calcExpr += c.insert;
                        showTab(1);
                        toast(c.symbol + " ক্যালকুলেটরে বসানো হয়েছে ✓");
                    });
                    card.setOnLongClickListener(v -> {
                        copyText(String.valueOf(c.value), c.symbol);
                        toast("কপি হয়েছে: " + c.symbol + " = " + Expr.fmtNum(c.value));
                        return true;
                    });
                    list.addView(card, cp);
                    shownC++;
                }
                if (shownC == 0) list.addView(tv("কিছু পাওয়া যায়নি। অন্য শব্দে খুঁজুন।", 14, MUTED, false));
                return;
            }
            java.util.Set<String> favs = new java.util.HashSet<>(
                prefs.getStringSet("favFormulas", new java.util.HashSet<>()));
            List<Formulas.Item> filtered = new ArrayList<>();
            for (Formulas.Item it : Formulas.all(true)) {
                if (!q.isEmpty() && !(it.chapter + it.title + it.formula + it.vars).toLowerCase().contains(q)) continue;
                filtered.add(it);
            }
            // pinned favorites first, then the rest grouped by chapter
            List<Formulas.Item> ordered = new ArrayList<>();
            for (Formulas.Item it : filtered) if (favs.contains(it.title)) ordered.add(it);
            int favCount = ordered.size();
            for (Formulas.Item it : filtered) if (!favs.contains(it.title)) ordered.add(it);
            String lastChapter = "";
            int shown = 0;
            for (Formulas.Item it : ordered) {
                boolean isFav = favs.contains(it.title);
                String head = isFav ? "★ প্রিয় · Pinned" : it.chapter;
                if (!head.equals(lastChapter)) {
                    lastChapter = head;
                    TextView ch = tv(head, 15, ACCENT, true);
                    ch.setPadding(dp(2), dp(14), 0, dp(6));
                    list.addView(ch);
                }
                LinearLayout card = col();
                card.setBackground(roundStroke(CARD, LINE, 14));
                card.setPadding(dp(14), dp(10), dp(14), dp(10));
                LinearLayout titleRow = row();
                titleRow.addView(tv(it.title, 15, INK, true), lp(0, -2, 1));
                TextView star = tv(isFav ? "★" : "☆", 20, ACCENT, true);
                star.setPadding(dp(12), dp(2), dp(2), dp(2));
                star.setOnClickListener(v -> {
                    java.util.Set<String> cur = new java.util.HashSet<>(
                        prefs.getStringSet("favFormulas", new java.util.HashSet<>()));
                    if (cur.contains(it.title)) cur.remove(it.title); else cur.add(it.title);
                    prefs.edit().putStringSet("favFormulas", cur).apply();
                    showTab(4);
                });
                titleRow.addView(star);
                card.addView(titleRow);
                TextView f = tv(it.formula, 15, MUTED, false);
                f.setPadding(0, dp(3), 0, 0);
                card.addView(f);
                if (it.vars != null && !it.vars.isEmpty()) {
                    TextView vars = tv(it.vars, 13, MUTED, false);
                    vars.setPadding(0, dp(4), 0, 0);
                    card.addView(vars);
                }
                LinearLayout.LayoutParams cp = lp(-1, -2, 0); cp.bottomMargin = dp(8);
                card.setOnClickListener(v -> {
                    lastProblem = it.insert;
                    showTab(0);
                    problemInput.setText(it.insert);
                    doSolve();
                });
                list.addView(card, cp);
                if (++shown >= 500) break;
            }
            if (shown == 0) list.addView(tv("কিছু পাওয়া যায়নি। অন্য শব্দে খুঁজুন।", 14, MUTED, false));
        };
        search.addTextChangedListener(new TextWatcher() {
            public void afterTextChanged(Editable e) { render.run(); }
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
        });
        render.run();
        return scroll(page);
    }

    // ================= HISTORY =================
    View historyScreen() {
        LinearLayout page = col();
        page.setPadding(dp(16), dp(8), dp(16), dp(16));
        LinearLayout head = row();
        head.addView(tv("ইতিহাস · History", 18, INK, true), lp(0, -2, 1));
        Button clear = btn("সব মুছুন", CARD2, BAD, 13);
        clear.setOnClickListener(v -> { history.clear(); persistHistory(); showTab(5); });
        head.addView(clear);
        page.addView(head);
        page.addView(tv("★ প্রিয়গুলো উপরে থাকে। চাপ দিলে আবার সমাধান হবে।", 13, MUTED, false));
        if (history.isEmpty())
            page.addView(tv("\nএখনো কোনো অঙ্ক করা হয়নি। সমাধান ট্যাবে প্রথম অঙ্কটি দিন ⚡", 15, MUTED, false));
        List<String[]> sorted = new ArrayList<>(history);
        sorted.sort((a, b) -> b[3].compareTo(a[3]));
        for (String[] h : sorted) {
            LinearLayout card = col();
            card.setBackground(roundStroke(CARD, LINE, 14));
            card.setPadding(dp(14), dp(10), dp(14), dp(10));
            LinearLayout r = row();
            r.addView(tv(("1".equals(h[3]) ? "★ " : "") + h[0], 15, INK, true), lp(0, -2, 1));
            TextView del = tv("✕", 16, BAD, true);
            del.setPadding(dp(10), dp(4), dp(4), dp(4));
            del.setOnClickListener(v -> { history.remove(h); persistHistory(); showTab(5); });
            r.addView(del);
            card.addView(r);
            card.addView(tv("= " + h[1], 15, ACCENT2, false));
            LinearLayout.LayoutParams cp = lp(-1, -2, 0); cp.topMargin = dp(8);
            card.setOnClickListener(v -> {
                lastProblem = h[0].replaceAll(" =$", "");
                showTab(0);
                problemInput.setText(lastProblem);
                doSolve();
            });
            page.addView(card, cp);
        }
        return scroll(page);
    }
    void saveHistory(String problem, Solution s) {
        if (s.answer.isEmpty()) return;
        history.removeIf(h -> h[0].equals(problem));
        history.add(0, new String[]{problem, s.answer, s.status.name(), "0", String.valueOf(System.currentTimeMillis())});
        while (history.size() > 200) history.remove(history.size() - 1);
        persistHistory();
    }
    void markFavorite(String problem) {
        for (String[] h : history) if (h[0].equals(problem)) h[3] = "1";
        persistHistory();
    }
    void persistHistory() {
        StringBuilder b = new StringBuilder();
        for (String[] h : history) {
            for (int i = 0; i < h.length; i++) {
                if (i > 0) b.append('\u0001');
                b.append(h[i].replace("\u0001", " ").replace("\n", " "));
            }
            b.append('\n');
        }
        prefs.edit().putString("history", b.toString()).apply();
    }
    void loadHistory() {
        history.clear();
        String raw = prefs.getString("history", "");
        for (String line : raw.split("\n")) {
            if (line.trim().isEmpty()) continue;
            String[] p = line.split("\u0001");
            if (p.length >= 5) history.add(p);
        }
    }

    // ================= VOICE (own pipeline v1.4.0) =================
    // Root cause of repeated error 5: this phone has no working Google
    // recognition service, so system UI + in-app SpeechRecognizer both die
    // (ERROR_CLIENT). Architecture change: record ourselves (AudioRecord
    // 16 kHz mono), transcribe via (a) user's own online key (Gemini audio /
    // OpenAI-compatible), or (b) offline Bengali ASR pack (sherpa-onnx
    // streaming Zipformer, Vosk bn, auto-downloaded once ~90 MB, then
    // offline forever). System recognizer = last fallback only.
    android.media.AudioRecord audioRec;
    Thread recThread;
    volatile boolean recording = false;
    java.io.ByteArrayOutputStream pcmBuf;
    double recPeak = 0;
    long recStartMs = 0;
    AlertDialog recDialog;
    TextView recTimer, recStatus;
    LinearLayout waveBox;
    java.util.List<Double> waveLevels = new ArrayList<>();
    com.k2fsa.sherpa.onnx.OnlineRecognizer asrBn, asrEn;

    void startVoice() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_AUDIO);
            return;
        }
        showRecordingSheet();
    }
    String voicePathLabel() {
        boolean key = !getApiKey().isEmpty();
        if (!mode.equals("offline") && key) return "অনলাইনে শোনা হবে (নিজের key) · বাংলা+English মিশিয়ে বলুন";
        if (asrBothReady()) return "অফলাইনে শোনা হবে (বাংলা+English প্যাক) · যেভাবে বলবেন সেভাবেই উঠবে";
        if (asrAnyReady()) return "একটা ভয়েস প্যাক আছে — অন্যটা নামালে বাংলা+English দুটোই ঠিক উঠবে";
        if (mode.equals("offline")) return "অফলাইন ভয়েস প্যাক নেই — রেকর্ডের পর নামানোর সুযোগ আসবে";
        return "key/প্যাক নেই — রেকর্ডের পর বেছে নিতে পারবেন";
    }
    void showRecordingSheet() {
        LinearLayout sheet = col();
        sheet.setPadding(dp(22), dp(18), dp(22), dp(18));
        sheet.setBackgroundColor(CARD);
        TextView title = tv("🎤 অঙ্কটা বলুন", 20, INK, true);
        title.setGravity(Gravity.CENTER);
        sheet.addView(title);
        recStatus = tv(voicePathLabel(), 13, MUTED, false);
        recStatus.setGravity(Gravity.CENTER);
        recStatus.setPadding(0, dp(6), 0, dp(10));
        sheet.addView(recStatus);
        waveBox = row();
        waveBox.setGravity(Gravity.CENTER);
        waveBox.setMinimumHeight(dp(64));
        sheet.addView(waveBox, lp(-1, dp(64), 0));
        recTimer = tv("0:00 / 1:00", 16, ACCENT, true);
        recTimer.setGravity(Gravity.CENTER);
        recTimer.setPadding(0, dp(8), 0, dp(12));
        sheet.addView(recTimer);
        LinearLayout btns = row();
        Button cancel = btn("বাতিল", CARD2, INK, 16);
        Button stop = btn("⏹ থামুন · শুনুন", ACCENT, 0xFF1A1200, 16);
        LinearLayout.LayoutParams cp = lp(0, dp(56), 1); cp.rightMargin = dp(8);
        btns.addView(cancel, cp);
        btns.addView(stop, lp(0, dp(56), 1));
        sheet.addView(btns);
        sheet.addView(tv("বলার পর লেখাটা বাক্সে আসবে — ঠিক আছে কিনা দেখে সমাধান চাপুন। নিজে থেকে সমাধান হবে না।",
            12, MUTED, false));
        recDialog = new AlertDialog.Builder(this).setView(sheet).setCancelable(false).create();
        cancel.setOnClickListener(v -> { stopRecording(false); recDialog.dismiss(); });
        stop.setOnClickListener(v -> { recDialog.dismiss(); stopRecording(true); });
        recDialog.show();
        beginCapture();
    }
    void drawWave() {
        if (waveBox == null) return;
        waveBox.removeAllViews();
        int bars = 28;
        for (int i = 0; i < bars; i++) {
            double lv = waveLevels.isEmpty() ? 0.05
                : waveLevels.get(Math.max(0, waveLevels.size() - bars + i) % waveLevels.size());
            View bar = new View(this);
            bar.setBackground(round(lv > 0.55 ? ACCENT : ACCENT2, 4));
            LinearLayout.LayoutParams p = lp(dp(5), Math.max(dp(6), (int) (dp(56) * Math.min(1, lv + 0.08))), 0);
            p.leftMargin = dp(2); p.rightMargin = dp(2);
            p.gravity = Gravity.CENTER_VERTICAL;
            waveBox.addView(bar, p);
        }
    }
    void beginCapture() {
        try {
            int minBuf = android.media.AudioRecord.getMinBufferSize(
                VoicePipeline.SAMPLE_RATE,
                android.media.AudioFormat.CHANNEL_IN_MONO,
                android.media.AudioFormat.ENCODING_PCM_16BIT);
            audioRec = new android.media.AudioRecord(
                android.media.MediaRecorder.AudioSource.VOICE_RECOGNITION,
                VoicePipeline.SAMPLE_RATE,
                android.media.AudioFormat.CHANNEL_IN_MONO,
                android.media.AudioFormat.ENCODING_PCM_16BIT,
                Math.max(minBuf, VoicePipeline.SAMPLE_RATE));
            if (audioRec.getState() != android.media.AudioRecord.STATE_INITIALIZED)
                throw new IllegalStateException("AudioRecord init failed");
            pcmBuf = new java.io.ByteArrayOutputStream();
            waveLevels.clear(); recPeak = 0; recording = true;
            recStartMs = System.currentTimeMillis();
            audioRec.startRecording();
            recThread = new Thread(() -> {
                byte[] buf = new byte[3200]; // 100 ms
                while (recording) {
                    int n = audioRec.read(buf, 0, buf.length);
                    if (n > 0) {
                        synchronized (pcmBuf) { pcmBuf.write(buf, 0, n); }
                        double lv = VoicePipeline.rmsLevel(buf, n);
                        recPeak = Math.max(recPeak, lv);
                        final long elapsed = System.currentTimeMillis() - recStartMs;
                        runOnUiThread(() -> {
                            waveLevels.add(lv);
                            if (waveLevels.size() > 200) waveLevels.remove(0);
                            drawWave();
                            if (recTimer != null)
                                recTimer.setText(String.format(Locale.US, "%d:%02d / 1:00",
                                    elapsed / 60000, (elapsed / 1000) % 60));
                        });
                        if (elapsed >= VoicePipeline.MAX_SECONDS * 1000L) {
                            runOnUiThread(() -> {
                                if (recDialog != null) recDialog.dismiss();
                                stopRecording(true);
                            });
                            break;
                        }
                    }
                }
            }, "mathbolt-record");
            recThread.start();
        } catch (Throwable t) {
            recording = false;
            if (recDialog != null) recDialog.dismiss();
            showRealError("মাইক্রোফোন চালু করা গেল না", t);
        }
    }
    void stopRecording(boolean transcribe) {
        if (!recording && audioRec == null) return;
        recording = false;
        try { if (audioRec != null) { audioRec.stop(); audioRec.release(); } }
        catch (Throwable ignored) {}
        audioRec = null;
        if (!transcribe) return;
        final byte[] pcm;
        synchronized (pcmBuf) { pcm = pcmBuf.toByteArray(); }
        long ms = pcm.length * 1000L / (VoicePipeline.SAMPLE_RATE * 2);
        if (VoicePipeline.tooShort(ms)) {
            toast("খুব ছোট রেকর্ড হয়েছে। অঙ্কটা পুরোটা বলে তারপর থামুন চাপুন।");
            return;
        }
        if (VoicePipeline.silent(recPeak)) {
            toast("কোনো শব্দ শোনা যায়নি। মাইক্রোফোনের কাছে, স্পষ্ট করে আবার বলুন।");
            return;
        }
        transcribeRecording(pcm);
    }
    void applyTranscript(String raw, String sourceLabel) {
        String clean = VoicePipeline.cleanTranscript(raw);
        if (!VoicePipeline.looksLikeProblem(clean)) {
            new AlertDialog.Builder(this).setTitle("ঠিকমতো শোনা যায়নি")
                .setMessage("শোনা লেখাটা অঙ্কের মতো লাগছে না: \"" + clean
                    + "\"\n\nআবার স্পষ্ট করে বলুন, বা লিখে/ছবিতে অঙ্ক দিন। ভুল লেখা থেকে উত্তর বানানো হবে না।")
                .setPositiveButton("আবার বলুন", (d, w) -> startVoice())
                .setNegativeButton("বুঝেছি", null).show();
            return;
        }
        String cleaned = Solver.compactMath(Solver.cleanSpoken(clean));
        if (problemInput != null) {
            problemInput.setText(cleaned);
            problemInput.setSelection(problemInput.getText().length());
        }
        boolean recovered = !cleaned.equals(clean);
        toast("শুনেছি (" + sourceLabel + "): " + clean
            + (recovered ? "\nবুঝেছি: " + cleaned : "")
            + "\nঠিক আছে কিনা দেখে সমাধান চাপুন। ভুল হলে লেখাটা ঠিক করে নিন।");
    }
    void transcribeRecording(final byte[] pcm) {
        boolean key = !getApiKey().isEmpty();
        if (!mode.equals("offline") && key) {
            final AlertDialog pd = progressDialog("🎤 অনলাইনে শোনা হচ্ছে…");
            String b64 = android.util.Base64.encodeToString(
                VoicePipeline.toWav(pcm, pcm.length, VoicePipeline.SAMPLE_RATE),
                android.util.Base64.NO_WRAP);
            Online.transcribeAudioAsync(prefs.getString("provider", "gemini"),
                prefs.getString("endpoint", ""), prefs.getString("model", ""),
                getApiKey(), b64, new Online.TextCallback() {
                    public void onText(String text) {
                        runOnUiThread(() -> { pd.dismiss(); applyTranscript(text, "অনলাইন"); });
                    }
                    public void onError(String msg) {
                        runOnUiThread(() -> {
                            pd.dismiss();
                            if (asrAnyReady()) {
                                toast("অনলাইনে শোনা যায়নি, অফলাইন প্যাকে শুনছি…");
                                transcribeOffline(pcm);
                            } else voiceFallbackDialog(pcm, msg);
                        });
                    }
                });
        } else if (asrBothReady()) {
            transcribeOffline(pcm);
        } else if (asrAnyReady()) {
            // one pack present: fetch the other once (~73/94 MB) so English
            // stops coming out as Bangla phonetics; fall back to the ready
            // pack if the download fails.
            toast("বাংলা+English দুটো প্যাকই লাগবে — বাকিটা নামাচ্ছি…");
            downloadAsrPack(() -> transcribeOffline(pcm), () -> transcribeOffline(pcm));
        } else {
            voiceFallbackDialog(pcm, mode.equals("offline")
                ? "অফলাইন মোডে বাংলা+English ভয়েস প্যাক লাগবে (একবার মোট ~১৬৭ MB নামালে তারপর ইন্টারনেট ছাড়াই চলবে)।"
                : "ভয়েস শুনতে হয় নিজের API key (অনলাইন), নয়তো অফলাইন বাংলা+English প্যাক (মোট ~১৬৭ MB, একবার) লাগবে।");
        }
    }
    AlertDialog progressDialog(String msg) {
        android.app.ProgressDialog pd = new android.app.ProgressDialog(this);
        pd.setMessage(msg); pd.setCancelable(false); pd.show();
        return pd;
    }
    void voiceFallbackDialog(final byte[] pcm, String why) {
        new AlertDialog.Builder(this).setTitle("🎤 ভয়েস শোনার উপায় বেছে নিন")
            .setMessage(why + "\n\nএই ফোনের Google ভয়েস সার্ভিস কাজ করছে না (error 5), তাই MathBolt নিজে রেকর্ড করে শোনে।")
            .setPositiveButton("⬇ অফলাইন বাংলা+English প্যাক (~১৬৭ MB)", (d, w) ->
                downloadAsrPack(() -> transcribeOffline(pcm), null))
            .setNeutralButton("API key বসাই", (d, w) -> showSettings())
            .setNegativeButton("সিস্টেম ভয়েস চেষ্টা", (d, w) -> {
                voiceStage = 0;
                if (!launchSystemVoice("bn-BD") && !launchSystemVoice("en-US"))
                    toast("সিস্টেম ভয়েস এই ফোনে নেই। প্যাক বা key-ই উপায়।");
            }).show();
    }
    // ---- offline BN+EN ASR packs (sherpa-onnx Zipformer) ----
    // v1.5.0: English pack added — with only the Bengali model, English
    // speech came out as Bangla phonetics ("যাই বলি বাংলা লেখে").
    // Both models transcribe; math-parseability picks the winner.
    java.io.File asrDir(String lang) { return new java.io.File(getFilesDir(), "asr-" + lang); }
    boolean asrPackReady(String lang) {
        String[] files = lang.equals("en") ? VoicePipeline.EN_PACK_FILES : VoicePipeline.PACK_FILES;
        for (int i = 0; i < files.length; i++) {
            java.io.File f = new java.io.File(asrDir(lang), files[i]);
            boolean ok = lang.equals("en") ? VoicePipeline.enPackFileOk(i, f.length())
                                           : VoicePipeline.packFileOk(i, f.length());
            if (!f.exists() || !ok) return false;
        }
        return true;
    }
    boolean asrAnyReady() { return asrPackReady("bn") || asrPackReady("en"); }
    boolean asrBothReady() { return asrPackReady("bn") && asrPackReady("en"); }
    String asrPackStatus() {
        boolean bn = asrPackReady("bn"), en = asrPackReady("en");
        if (bn && en) return "✓ অফলাইন বাংলা (~৯৪ MB) + English (~৭৩ MB) ভয়েস প্যাক দুটোই তৈরি। বাংলা বললে বাংলা, English বললে English/math উঠবে; লেখাটা সবসময় যাচাই করে নিন।";
        if (bn || en) return (bn ? "বাংলা প্যাক তৈরি, English প্যাক (~৭৩ MB) বাকি" : "English প্যাক তৈরি, বাংলা প্যাক (~৯৪ MB) বাকি")
            + " — দুটো থাকলেই বাংলা+English দুটোই ঠিক উঠবে। একবার নামালে তারপর অফলাইন।";
        return "অফলাইন ভয়েস প্যাক এখনো নামানো হয়নি। বাংলা ~৯৪ MB + English ~৭৩ MB (মোট ~১৬৭ MB) একবার নামালে তারপর ইন্টারনেট ছাড়াই চলবে (Wi-Fi-তে নামানো ভালো)। অনলাইন key থাকলে প্যাক ছাড়াই ভয়েস চলবে, আর অনলাইনে শোনা সাধারণত বেশি নিখুঁত।";
    }
    void downloadAsrPack(final Runnable onDone, final Runnable onFail) {
        final android.app.ProgressDialog pd = new android.app.ProgressDialog(this);
        pd.setTitle("অফলাইন বাংলা+English ভয়েস প্যাক");
        pd.setMessage("নামানো হচ্ছে… (বাংলা ~৯৪ MB + English ~৭৩ MB, একবারই; তারপর অফলাইন)");
        pd.setProgressStyle(android.app.ProgressDialog.STYLE_HORIZONTAL);
        pd.setMax(100); pd.setCancelable(false); pd.show();
        new Thread(() -> {
            String error = null;
            try {
                String[] langs = {"bn", "en"};
                long total = VoicePipeline.packTotalBytes() + VoicePipeline.enPackTotalBytes();
                long doneBytes = 0;
                for (String lang : langs) {
                    boolean en = lang.equals("en");
                    String[] files = en ? VoicePipeline.EN_PACK_FILES : VoicePipeline.PACK_FILES;
                    String[] urls = en ? VoicePipeline.EN_PACK_URLS : VoicePipeline.PACK_URLS;
                    long[] sizes = en ? VoicePipeline.EN_PACK_SIZES : VoicePipeline.PACK_SIZES;
                    java.io.File dir = asrDir(lang);
                    if (!dir.exists()) dir.mkdirs();
                    for (int i = 0; i < files.length; i++) {
                        java.io.File out = new java.io.File(dir, files[i]);
                        boolean ok = en ? VoicePipeline.enPackFileOk(i, out.length())
                                        : VoicePipeline.packFileOk(i, out.length());
                        if (out.exists() && ok) { doneBytes += sizes[i]; continue; }
                        java.io.File tmp = new java.io.File(dir, files[i] + ".part");
                        java.net.HttpURLConnection c = (java.net.HttpURLConnection)
                            new java.net.URL(urls[i]).openConnection();
                        c.setConnectTimeout(30000); c.setReadTimeout(60000);
                        c.setInstanceFollowRedirects(true);
                        if (c.getResponseCode() / 100 != 2)
                            throw new java.io.IOException("HTTP " + c.getResponseCode()
                                + " (" + lang + "/" + files[i] + ")");
                        try (InputStream in = c.getInputStream();
                             java.io.FileOutputStream fos = new java.io.FileOutputStream(tmp)) {
                            byte[] buf = new byte[65536]; int n;
                            long fileDone = 0;
                            while ((n = in.read(buf)) > 0) {
                                fos.write(buf, 0, n); fileDone += n;
                                final int pct = (int) ((doneBytes + fileDone) * 100 / total);
                                runOnUiThread(() -> pd.setProgress(Math.min(100, pct)));
                            }
                        } finally { c.disconnect(); }
                        boolean sizeOk = en ? VoicePipeline.enPackFileOk(i, tmp.length())
                                            : VoicePipeline.packFileOk(i, tmp.length());
                        if (!sizeOk)
                            throw new java.io.IOException("অসম্পূর্ণ নামানো: " + lang + "/" + files[i]);
                        if (out.exists()) out.delete();
                        if (!tmp.renameTo(out))
                            throw new java.io.IOException("ফাইল রাখা যায়নি: " + lang + "/" + files[i]);
                        doneBytes += sizes[i];
                    }
                }
            } catch (Throwable t) {
                error = t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage());
            }
            final String err = error;
            runOnUiThread(() -> {
                pd.dismiss();
                if (err == null && asrBothReady()) {
                    toast("✓ বাংলা+English ভয়েস প্যাক তৈরি — এখন ইন্টারনেট ছাড়াই দুটো ভাষাই উঠবে।");
                    if (onDone != null) onDone.run();
                } else if (onFail != null) {
                    toast("বাকি প্যাক নামানো যায়নি — তৈরি প্যাক দিয়েই শুনছি।");
                    onFail.run();
                } else {
                    new AlertDialog.Builder(this).setTitle("প্যাক নামানো যায়নি")
                        .setMessage("ইন্টারনেট দেখে আবার চেষ্টা করুন।\n" + String.valueOf(err))
                        .setPositiveButton("আবার চেষ্টা", (d, w) -> downloadAsrPack(onDone, onFail))
                        .setNegativeButton("বুঝেছি", null).show();
                }
            });
        }, "mathbolt-asr-download").start();
    }
    void transcribeOffline(final byte[] pcm) {
        final AlertDialog pd = progressDialog("🎤 অফলাইনে শোনা হচ্ছে… (বাংলা+English প্যাক)");
        new Thread(() -> {
            try {
                String bn = asrPackReady("bn") ? sherpaTranscribe(pcm, "bn") : "";
                String en = asrPackReady("en") ? sherpaTranscribe(pcm, "en") : "";
                final int pick = VoicePipeline.pickBestTranscript(
                    VoicePipeline.cleanTranscript(bn), VoicePipeline.cleanTranscript(en));
                final String text = pick == 1 ? en : bn;
                final String label = pick == 1 ? "অফলাইন English প্যাক" : "অফলাইন বাংলা প্যাক";
                runOnUiThread(() -> { pd.dismiss(); applyTranscript(text, label); });
            } catch (Throwable t) {
                android.util.Log.e("MathBolt", "offline ASR failed", t);
                runOnUiThread(() -> {
                    pd.dismiss();
                    showRealError("অফলাইন ভয়েসে শোনা যায়নি", t);
                });
            }
        }, "mathbolt-asr").start();
    }
    synchronized String sherpaTranscribe(byte[] pcm, String lang) throws Exception {
        com.k2fsa.sherpa.onnx.OnlineRecognizer rec = lang.equals("en") ? asrEn : asrBn;
        if (rec == null) {
            com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig transducer =
                new com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig();
            transducer.setEncoder(new java.io.File(asrDir(lang), "encoder.onnx").getAbsolutePath());
            transducer.setDecoder(new java.io.File(asrDir(lang), "decoder.onnx").getAbsolutePath());
            transducer.setJoiner(new java.io.File(asrDir(lang), "joiner.onnx").getAbsolutePath());
            com.k2fsa.sherpa.onnx.OnlineModelConfig model =
                new com.k2fsa.sherpa.onnx.OnlineModelConfig();
            model.setTransducer(transducer);
            model.setTokens(new java.io.File(asrDir(lang), "tokens.txt").getAbsolutePath());
            model.setNumThreads(2);
            model.setProvider("cpu");
            model.setModelType(lang.equals("en") ? "zipformer" : "zipformer2");
            com.k2fsa.sherpa.onnx.FeatureConfig feat =
                new com.k2fsa.sherpa.onnx.FeatureConfig();
            feat.setSampleRate(VoicePipeline.SAMPLE_RATE);
            feat.setFeatureDim(80);
            feat.setDither(0.00003f);
            com.k2fsa.sherpa.onnx.OnlineRecognizerConfig cfg =
                new com.k2fsa.sherpa.onnx.OnlineRecognizerConfig();
            cfg.setFeatConfig(feat);
            cfg.setModelConfig(model);
            cfg.setDecodingMethod("modified_beam_search");
            cfg.setMaxActivePaths(10);
            rec = new com.k2fsa.sherpa.onnx.OnlineRecognizer(null, cfg);
            if (lang.equals("en")) asrEn = rec; else asrBn = rec;
        }
        com.k2fsa.sherpa.onnx.OnlineStream stream = rec.createStream("");
        try {
            float[] samples = VoicePipeline.pcmToFloat(pcm, pcm.length);
            int chunk = VoicePipeline.SAMPLE_RATE / 10;
            for (int off = 0; off < samples.length; off += chunk) {
                int len = Math.min(chunk, samples.length - off);
                float[] part = new float[len];
                System.arraycopy(samples, off, part, 0, len);
                stream.acceptWaveform(part, VoicePipeline.SAMPLE_RATE);
                while (rec.isReady(stream)) rec.decode(stream);
            }
            stream.acceptWaveform(new float[VoicePipeline.SAMPLE_RATE / 2],
                VoicePipeline.SAMPLE_RATE); // tail padding flushes last words
            stream.inputFinished();
            while (rec.isReady(stream)) rec.decode(stream);
            return rec.getResult(stream).getText();
        } finally {
            try { stream.release(); } catch (Throwable ignored) {}
        }
    }
    // ---- system recognizer: LAST fallback only (broken on this phone) ----
    boolean launchSystemVoice(String lang) {
        try {
            Intent vi = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            vi.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            vi.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
            vi.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang);
            vi.putExtra(RecognizerIntent.EXTRA_PROMPT,
                lang.startsWith("bn") ? "অঙ্কটা বলুন" : "Say the problem");
            vi.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            if (vi.resolveActivity(getPackageManager()) == null) return false;
            startActivityForResult(vi, REQ_VOICE);
            return true;
        } catch (Throwable t) {
            android.util.Log.e("MathBolt", "system voice launch failed " + lang, t);
            return false;
        }
    }
    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        super.onRequestPermissionsResult(req, perms, grants);
        if (req == REQ_AUDIO && grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED)
            new Handler(Looper.getMainLooper()).postDelayed(this::showRecordingSheet, 250);
        else if (req == REQ_AUDIO) toast("মাইক্রোফোনের অনুমতি ছাড়া ভয়েস চলবে না। লিখে/ছবিতে অঙ্ক দিন।");
        if (req == REQ_CAM_PERM && grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) startCamera();
    }

    // ================= PHOTO / OCR (bundled ML Kit, fully offline) =================
    // Camera: FileProvider cache file (MediaStore insert + EXTRA_OUTPUT was
    // refused by camera apps under scoped storage -> "camera could not open").
    // OCR: MlKit.initialize() throws IllegalStateException on the SECOND call
    // ("already initialized") — 1.1.1 called it every time, so OCR worked at
    // most once per app run. Now: initialize exactly once, reuse one client.
    void startCamera() {
        try {
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            if (i.resolveActivity(getPackageManager()) == null) {
                toast("এই ফোনে ক্যামেরা অ্যাপ পাওয়া যায়নি। গ্যালারি থেকে ছবি দিন।");
                return;
            }
            java.io.File dir = new java.io.File(getCacheDir(), "camera");
            if (!dir.exists()) dir.mkdirs();
            cameraFile = new java.io.File(dir, "problem_" + System.currentTimeMillis() + ".jpg");
            cameraUri = androidx.core.content.FileProvider.getUriForFile(
                this, "com.shahriar.mathbolt.fileprovider", cameraFile);
            i.putExtra(MediaStore.EXTRA_OUTPUT, cameraUri);
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            for (android.content.pm.ResolveInfo ri : getPackageManager()
                    .queryIntentActivities(i, PackageManager.MATCH_DEFAULT_ONLY)) {
                grantUriPermission(ri.activityInfo.packageName, cameraUri,
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
            startActivityForResult(i, REQ_CAMERA);
        } catch (Throwable e) {
            // fallback: thumbnail capture without EXTRA_OUTPUT
            try {
                cameraUri = null; cameraFile = null;
                startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE), REQ_CAMERA);
            } catch (Throwable e2) {
                showRealError("ক্যামেরা খোলা গেল না", e2);
            }
        }
    }
    void startGallery() {
        try {
            Intent i = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            i.setType("image/*");
            startActivityForResult(i, REQ_GALLERY);
        } catch (Throwable e) {
            try {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                startActivityForResult(i, REQ_GALLERY);
            } catch (Throwable e2) { showRealError("গ্যালারি খোলা গেল না", e2); }
        }
    }
    Bitmap decodeUri(Uri uri) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (bounds.outWidth / sample > 4096 || bounds.outHeight / sample > 4096
                || (long)(bounds.outWidth / sample) * (bounds.outHeight / sample) > 12000000L) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bmp;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            bmp = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bmp == null) return null;
        // apply EXIF rotation so sideways photos OCR correctly
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            androidx.exifinterface.media.ExifInterface ex =
                new androidx.exifinterface.media.ExifInterface(in);
            int o = ex.getAttributeInt(androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION,
                androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL);
            int deg = o == androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_90 ? 90
                : o == androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_180 ? 180
                : o == androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
            if (deg != 0) {
                Matrix m = new Matrix(); m.postRotate(deg);
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
            }
        } catch (Throwable ignored) {}
        return bmp;
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_VOICE) {
            ArrayList<String> list = (res == RESULT_OK && data != null)
                ? data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS) : null;
            if (list != null && !list.isEmpty() && !list.get(0).trim().isEmpty()) {
                if (problemInput != null) problemInput.setText(
                    Solver.compactMath(Solver.cleanSpoken(list.get(0))));
                toast("শুনেছি: " + list.get(0) + "\nঠিক আছে কিনা দেখে সমাধান চাপুন।");
            } else if (voiceStage == 0) {
                voiceStage = 1;
                toast("বাংলায় শোনা যায়নি, English-এ চেষ্টা করছি…");
                if (!launchSystemVoice("en-US"))
                    toast("সিস্টেম ভয়েস এই ফোনে কাজ করছে না। 🎤 বলুন দিয়ে MathBolt-এর নিজের ভয়েস ব্যবহার করুন।");
            } else {
                toast("কিছু শোনা যায়নি। আবার স্পষ্ট করে বলুন, বা লিখে/ছবিতে দিন।");
            }
            return;
        }
        if (res != RESULT_OK) return;
        Uri uri = null;
        if (req == REQ_CAMERA) uri = cameraUri;
        else if (req == REQ_GALLERY && data != null) uri = data.getData();
        if (uri == null && data != null && data.getExtras() != null) {
            Object thumb = data.getExtras().get("data");
            if (thumb instanceof Bitmap) { showCropDialog((Bitmap) thumb); return; }
        }
        if (uri == null) { toast("ছবি পাওয়া যায়নি।"); return; }
        try {
            Bitmap bmp = decodeUri(uri);
            if (bmp == null) { toast("ছবি পড়া গেল না। আবার চেষ্টা করুন।"); return; }
            showCropDialog(bmp);
        } catch (Throwable e) {
            showRealError("ছবি পড়া গেল না", e);
        }
    }
    synchronized TextRecognizer ocr() {
        // Belt and braces (v1.2.0): MlKitInitProvider in the manifest
        // initializes at startup, AND initializeIfNeeded() here is idempotent
        // (returns existing instance; never throws "already"/"not
        // initialized" the way MlKit.initialize()+static-flag did on phone).
        com.google.mlkit.common.sdkinternal.MlKitContext.initializeIfNeeded(
            getApplicationContext());
        if (ocrClient == null) {
            try {
                ocrClient = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            } catch (IllegalStateException notInit) {
                com.google.mlkit.common.sdkinternal.MlKitContext.initializeIfNeeded(
                    getApplicationContext());
                ocrClient = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            }
        }
        return ocrClient;
    }
    // ---- v1.3.0 photo pipeline: crop -> tiled/preprocessed OCR or online
    // vision -> merged real questions only -> quality-labelled cards ----
    Bitmap lastPhoto;

    /** Crop UI: draggable box over the photo. Cropping to one/few questions
     *  is how accurate OCR is achieved on dense pages. */
    void showCropDialog(final Bitmap bmp) {
        lastPhoto = bmp;
        final CropView cv = new CropView(this, bmp);
        LinearLayout box = col();
        box.setPadding(dp(12), dp(8), dp(12), dp(4));
        box.addView(tv("শুধু প্রশ্নের অংশটা বেছে নিন — বাক্সটা টেনে ছোট/বড় করুন।\nঘন পৃষ্ঠায় একটা-দুটো প্রশ্ন কেটে পড়লে লেখা ঠিক উঠবে।", 14, INK, false));
        LinearLayout.LayoutParams cvp = lp(-1, dp(420), 0); cvp.topMargin = dp(8);
        box.addView(cv, cvp);
        final AlertDialog dlg = new AlertDialog.Builder(this)
            .setTitle("📷 ছবির কোন অংশ পড়ব?").setView(box).create();
        LinearLayout btns = row(); btns.setPadding(0, dp(10), 0, dp(6));
        Button readCrop = btn("✂ এই অংশ পড়ো", ACCENT, 0xFF1A1200, 15);
        readCrop.setOnClickListener(v -> { dlg.dismiss(); runOcr(cv.croppedBitmap()); });
        LinearLayout.LayoutParams b1 = lp(0, dp(52), 1.3f); b1.rightMargin = dp(6);
        btns.addView(readCrop, b1);
        Button readAll = btn("পুরো ছবি", CARD2, INK, 15);
        readAll.setOnClickListener(v -> { dlg.dismiss(); runOcr(bmp); });
        LinearLayout.LayoutParams b2 = lp(0, dp(52), 1); b2.rightMargin = dp(6);
        btns.addView(readAll, b2);
        box.addView(btns);
        boolean canOnline = !mode.equals("offline") && !getApiKey().isEmpty();
        Button onlineBtn = btn(canOnline ? "🌐 অনলাইনে পড়ো (সবচেয়ে নির্ভুল)"
            : "🌐 অনলাইনে পড়তে API key লাগবে", CARD2, ACCENT2, 15);
        LinearLayout.LayoutParams b3 = lp(-1, dp(52), 0);
        onlineBtn.setOnClickListener(v -> {
            if (!canOnline) {
                toast("Settings ⚙-এ ফ্রি Gemini key বসালে অনলাইনে ছবি পড়া যাবে। অফলাইন OCR-ও চলবে।");
                return;
            }
            dlg.dismiss(); runOnlineVision(cv.croppedBitmap());
        });
        box.addView(onlineBtn, b3);
        Button cancel = btn("বাতিল", CARD2, MUTED, 14);
        cancel.setOnClickListener(v -> dlg.dismiss());
        LinearLayout.LayoutParams b4 = lp(-1, dp(46), 0); b4.topMargin = dp(6);
        box.addView(cancel, b4);
        dlg.show();
    }

    class CropView extends View {
        final Bitmap bmp; final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float scale, ox, oy; RectF crop; int dragMode = -1; float lastX, lastY;
        CropView(android.content.Context c, Bitmap b) { super(c); bmp = b; }
        void layout() {
            scale = Math.min((float) getWidth() / bmp.getWidth(), (float) getHeight() / bmp.getHeight());
            ox = (getWidth() - bmp.getWidth() * scale) / 2f;
            oy = (getHeight() - bmp.getHeight() * scale) / 2f;
            if (crop == null) crop = new RectF(ox, oy, ox + bmp.getWidth() * scale, oy + bmp.getHeight() * scale);
        }
        @Override protected void onDraw(Canvas canvas) {
            layout();
            canvas.drawBitmap(bmp, null, new RectF(ox, oy, ox + bmp.getWidth() * scale,
                oy + bmp.getHeight() * scale), paint);
            paint.setColor(0x99000000); paint.setStyle(Paint.Style.FILL);
            canvas.drawRect(ox, oy, ox + bmp.getWidth() * scale, crop.top, paint);
            canvas.drawRect(ox, crop.bottom, ox + bmp.getWidth() * scale, oy + bmp.getHeight() * scale, paint);
            canvas.drawRect(ox, crop.top, crop.left, crop.bottom, paint);
            canvas.drawRect(crop.right, crop.top, ox + bmp.getWidth() * scale, crop.bottom, paint);
            paint.setColor(ACCENT); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(3));
            canvas.drawRect(crop, paint);
            paint.setStyle(Paint.Style.FILL);
            float r = dp(11);
            canvas.drawCircle(crop.left, crop.top, r, paint);
            canvas.drawCircle(crop.right, crop.top, r, paint);
            canvas.drawCircle(crop.left, crop.bottom, r, paint);
            canvas.drawCircle(crop.right, crop.bottom, r, paint);
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            layout();
            float x = e.getX(), y = e.getY(), tol = dp(36);
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                dragMode = -1;
                float[][] corners = {{crop.left, crop.top}, {crop.right, crop.top},
                    {crop.left, crop.bottom}, {crop.right, crop.bottom}};
                for (int i = 0; i < 4; i++)
                    if (Math.hypot(x - corners[i][0], y - corners[i][1]) < tol) dragMode = i;
                if (dragMode < 0 && crop.contains(x, y)) dragMode = 4;
                lastX = x; lastY = y;
                return dragMode >= 0;
            }
            if (e.getAction() == MotionEvent.ACTION_MOVE && dragMode >= 0) {
                float dx = x - lastX, dy = y - lastY; lastX = x; lastY = y;
                float minW = dp(70), minH = dp(46);
                float maxR = ox + bmp.getWidth() * scale, maxB = oy + bmp.getHeight() * scale;
                switch (dragMode) {
                    case 0: crop.left = Math.min(crop.right - minW, Math.max(ox, crop.left + dx));
                            crop.top = Math.min(crop.bottom - minH, Math.max(oy, crop.top + dy)); break;
                    case 1: crop.right = Math.max(crop.left + minW, Math.min(maxR, crop.right + dx));
                            crop.top = Math.min(crop.bottom - minH, Math.max(oy, crop.top + dy)); break;
                    case 2: crop.left = Math.min(crop.right - minW, Math.max(ox, crop.left + dx));
                            crop.bottom = Math.max(crop.top + minH, Math.min(maxB, crop.bottom + dy)); break;
                    case 3: crop.right = Math.max(crop.left + minW, Math.min(maxR, crop.right + dx));
                            crop.bottom = Math.max(crop.top + minH, Math.min(maxB, crop.bottom + dy)); break;
                    case 4: float w = crop.width(), h = crop.height();
                            crop.left = Math.max(ox, Math.min(maxR - w, crop.left + dx));
                            crop.top = Math.max(oy, Math.min(maxB - h, crop.top + dy));
                            crop.right = crop.left + w; crop.bottom = crop.top + h; break;
                }
                invalidate(); return true;
            }
            if (e.getAction() == MotionEvent.ACTION_UP) dragMode = -1;
            return super.onTouchEvent(e);
        }
        Bitmap croppedBitmap() {
            layout();
            int x = Math.max(0, Math.round((crop.left - ox) / scale));
            int y = Math.max(0, Math.round((crop.top - oy) / scale));
            int w = Math.min(bmp.getWidth() - x, Math.round(crop.width() / scale));
            int h = Math.min(bmp.getHeight() - y, Math.round(crop.height() / scale));
            if (w < 40 || h < 30) return bmp;
            return Bitmap.createBitmap(bmp, x, y, w, h);
        }
    }

    /** Grayscale + contrast stretch + slight sharpen via color matrix. */
    Bitmap preprocessOcr(Bitmap src) {
        try {
            Bitmap out = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(out);
            Paint paint = new Paint();
            float c = 1.35f, t = -45f;
            ColorMatrix cm = new ColorMatrix(new float[]{
                0.299f * c, 0.587f * c, 0.114f * c, 0, t,
                0.299f * c, 0.587f * c, 0.114f * c, 0, t,
                0.299f * c, 0.587f * c, 0.114f * c, 0, t,
                0, 0, 0, 1, 0});
            paint.setColorFilter(new ColorMatrixColorFilter(cm));
            canvas.drawBitmap(src, 0, 0, paint);
            return out;
        } catch (Throwable e) { return src; }
    }

    static class OcrLine { String text; int x, y; OcrLine(String t, int x, int y) { text = t; this.x = x; this.y = y; } }

    Bitmap rotateBitmap(Bitmap src, int deg) {
        if (deg % 360 == 0) return src;
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.postRotate(deg);
        return Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
    }
    /** v1.5.0 auto-rotation: Shahriar's page photo was sideways (text
     *  vertical) and OCR returned garbage labelled "good". Probe all four
     *  orientations with ML Kit on a downscaled copy, score by real-word
     *  quality, then OCR the upright image. */
    void runOcr(final Bitmap bmp0) {
        lastPhoto = bmp0; ocrBitmap = bmp0;
        toast("ছবি পড়া হচ্ছে (অফলাইন OCR)…");
        Bitmap probe = preprocessOcr(bmp0);
        int maxDim = 1400;
        if (probe.getWidth() > maxDim || probe.getHeight() > maxDim) {
            float sc = Math.min((float) maxDim / probe.getWidth(), (float) maxDim / probe.getHeight());
            probe = Bitmap.createScaledBitmap(probe,
                Math.max(1, Math.round(probe.getWidth() * sc)),
                Math.max(1, Math.round(probe.getHeight() * sc)), true);
        }
        ocrProbe(bmp0, probe, new int[]{0, 90, 180, 270}, 0, new String[4]);
    }
    void ocrProbe(final Bitmap bmp0, final Bitmap probe, final int[] rots,
                  final int idx, final String[] texts) {
        if (idx >= rots.length) {
            int best = OcrQuality.bestRotationIndex(texts);
            int deg = rots[best];
            // rotationDegrees d = image is d° clockwise from upright,
            // so rotate content back by 360-d to stand it upright.
            Bitmap upright = deg == 0 ? bmp0 : rotateBitmap(bmp0, 360 - deg);
            if (deg != 0) toast("ছবিটা বাঁকা ছিল — সোজা করে পড়ছি ↻");
            lastPhoto = upright; ocrBitmap = upright;
            runOcrUpright(upright);
            return;
        }
        try {
            ocr().process(InputImage.fromBitmap(probe, rots[idx]))
                .addOnSuccessListener(text -> {
                    texts[idx] = text.getText() == null ? "" : text.getText();
                    ocrProbe(bmp0, probe, rots, idx + 1, texts);
                })
                .addOnFailureListener(e -> {
                    texts[idx] = "";
                    ocrProbe(bmp0, probe, rots, idx + 1, texts);
                });
        } catch (Throwable t) {
            texts[idx] = "";
            ocrProbe(bmp0, probe, rots, idx + 1, texts);
        }
    }
    /** Tiled OCR: overlapping horizontal bands at full resolution, lines
     *  merged by geometry (dedupe overlap), reading order by y then x. */
    void runOcrUpright(final Bitmap bmp0) {
        final Bitmap bmp = preprocessOcr(bmp0);
        final java.util.List<Bitmap> bands = new ArrayList<>();
        final java.util.List<Integer> bandY = new ArrayList<>();
        int bandH = 1200, overlap = 220;
        if (bmp.getHeight() <= bandH + overlap) { bands.add(bmp); bandY.add(0); }
        else {
            for (int y = 0; y < bmp.getHeight(); y += bandH - overlap) {
                int h = Math.min(bandH, bmp.getHeight() - y);
                bands.add(Bitmap.createBitmap(bmp, 0, y, bmp.getWidth(), h));
                bandY.add(y);
                if (y + h >= bmp.getHeight()) break;
            }
        }
        ocrBand(bands, bandY, 0, new ArrayList<OcrLine>());
    }
    void ocrBand(final java.util.List<Bitmap> bands, final java.util.List<Integer> bandY,
                 final int idx, final java.util.List<OcrLine> acc) {
        if (idx >= bands.size()) { finishOcr(acc); return; }
        try {
            ocr().process(InputImage.fromBitmap(bands.get(idx), 0))
                .addOnSuccessListener(text -> {
                    for (com.google.mlkit.vision.text.Text.TextBlock block : text.getTextBlocks())
                        for (com.google.mlkit.vision.text.Text.Line line : block.getLines()) {
                            Rect bb = line.getBoundingBox();
                            int y = bandY.get(idx) + (bb != null ? bb.top : 0);
                            int x = bb != null ? bb.left : 0;
                            String t = line.getText().trim();
                            if (t.length() < 2) continue;
                            boolean dup = false;
                            for (OcrLine o : acc)
                                if (Math.abs(o.y - y) < 26 && o.text.equalsIgnoreCase(t)) { dup = true; break; }
                            if (!dup) acc.add(new OcrLine(t, x, y));
                        }
                    ocrBand(bands, bandY, idx + 1, acc);
                })
                .addOnFailureListener(e -> {
                    if (acc.isEmpty() && idx == bands.size() - 1) showRealError("OCR ব্যর্থ হয়েছে", e);
                    else ocrBand(bands, bandY, idx + 1, acc);
                });
        } catch (Throwable t) { showRealError("OCR চালু করা গেল না", t); }
    }
    Bitmap ocrBitmap;
    void finishOcr(java.util.List<OcrLine> lines) {
        Collections.sort(lines, (a, b) -> Math.abs(a.y - b.y) > 18
            ? Integer.compare(a.y, b.y) : Integer.compare(a.x, b.x));
        java.util.List<String> texts = new ArrayList<>();
        for (OcrLine l : lines) texts.add(l.text);
        final java.util.List<String> mlSegs = OcrQuality.segmentLines(texts);
        // ML Kit Latin cannot read Bengali script: also run Tesseract
        // ben+eng (bundled pack, offline) and keep the better reading.
        runTesseract(ocrBitmap, tessSegs -> {
            java.util.List<String> segs = mlSegs;
            String src = "ocr";
            int mlQ = OcrQuality.overallQuality(mlSegs);
            int tessQ = OcrQuality.overallQuality(tessSegs);
            boolean tessBangla = false;
            for (String q : tessSegs) if (Solver.detectBangla(q)
                    && q.matches(".*[\u0980-\u09FF].*")) tessBangla = true;
            if (!tessSegs.isEmpty() && (tessQ > mlQ || (tessBangla && tessQ >= mlQ - 10))) {
                segs = tessSegs; src = "ocr-ben";
            }
            presentOcrSegs(segs, src);
        });
    }
    void presentOcrSegs(java.util.List<String> segs, String src) {
        int overall = OcrQuality.overallQuality(segs);
        if (segs.isEmpty() || overall < 45) {
            boolean canOnline = !mode.equals("offline") && !getApiKey().isEmpty();
            AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle("⚠ ছবিটা ঠিকমতো পড়া যায়নি")
                .setMessage("ঘন/ছোট লেখা অফলাইন OCR-এ এলোমেলো উঠেছে, তাই ভুল প্রশ্ন আর ভুল উত্তর না দিতে আমি থামলাম।\n\nভালো ফল পেতে:\n• একটা-দুটো প্রশ্ন কেটে (crop) আবার পড়ুন\n• আলোতে, সোজা করে, কাছ থেকে ছবি তুলুন"
                    + (canOnline ? "\n• বা অনলাইনে পড়ুন — বাংলা+ইংরেজি সবচেয়ে নির্ভুল ওঠে"
                                 : "\n• Settings-এ ফ্রি Gemini key বসালে অনলাইনে সবচেয়ে নির্ভুল পড়া যাবে"));
            if (canOnline) b.setPositiveButton("🌐 অনলাইনে পড়ো", (d, w) -> runOnlineVision(lastPhoto));
            b.setNeutralButton("✂ কেটে আবার পড়ি", (d, w) -> { if (lastPhoto != null) showCropDialog(lastPhoto); });
            if (!segs.isEmpty()) b.setNegativeButton("তবু দেখাও", (d, w) -> showQuestionCards(segs, src));
            else b.setNegativeButton("বুঝেছি", null);
            b.show();
            return;
        }
        showQuestionCards(segs, src);
        if (overall < 70)
            toast("পড়া মাঝারি মানের — উত্তর নেওয়ার আগে প্রতিটা প্রশ্নের লেখা মিলিয়ে নিন।");
    }

    // ---- Tesseract ben+eng: real Bengali-script OCR, offline ----
    // Pack (ben 0.86 MB + eng 4.1 MB, tessdata_fast, Apache-2.0) is bundled
    // in the APK and extracted on first use; Settings can re-download it.
    java.io.File tessDir() { return new java.io.File(getFilesDir(), "tessdata"); }
    boolean tessPackReady() {
        java.io.File ben = new java.io.File(tessDir(), "ben.traineddata");
        java.io.File eng = new java.io.File(tessDir(), "eng.traineddata");
        return ben.length() > 400000 && eng.length() > 2000000;
    }
    /** Extract bundled pack (or download if asset missing). Background thread. */
    boolean ensureTessPack() {
        if (tessPackReady()) return true;
        try {
            tessDir().mkdirs();
            for (String lang : new String[]{"ben", "eng"}) {
                java.io.File out = new java.io.File(tessDir(), lang + ".traineddata");
                if (out.length() > 400000) continue;
                try (InputStream in = getAssets().open("tessdata/" + lang + ".traineddata");
                     java.io.FileOutputStream fos = new java.io.FileOutputStream(out)) {
                    byte[] buf = new byte[65536]; int n;
                    while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                } catch (Throwable assetMissing) {
                    // auto-download fallback (one time, then offline forever)
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(
                        "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/"
                        + lang + ".traineddata").openConnection();
                    conn.setConnectTimeout(20000); conn.setReadTimeout(60000);
                    try (InputStream in = conn.getInputStream();
                         java.io.FileOutputStream fos = new java.io.FileOutputStream(out)) {
                        byte[] buf = new byte[65536]; int n;
                        while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                    } finally { conn.disconnect(); }
                }
            }
        } catch (Throwable t) {
            android.util.Log.e("MathBolt", "tess pack failed", t);
        }
        return tessPackReady();
    }
    interface SegCallback { void onSegs(java.util.List<String> segs); }
    /** Otsu binarization: printed text -> clean black on white for Tesseract. */
    Bitmap binarizeOtsu(Bitmap src) {
        try {
            int w = src.getWidth(), h = src.getHeight();
            int[] px = new int[w * h];
            src.getPixels(px, 0, w, 0, 0, w, h);
            int[] hist = new int[256];
            int[] gray = new int[w * h];
            for (int i = 0; i < px.length; i++) {
                int c = px[i];
                int g = (int) (0.299 * ((c >> 16) & 0xff) + 0.587 * ((c >> 8) & 0xff)
                    + 0.114 * (c & 0xff));
                gray[i] = g; hist[g]++;
            }
            long total = px.length, sum = 0;
            for (int i = 0; i < 256; i++) sum += (long) i * hist[i];
            long sumB = 0; int wB = 0, thresh = 127; double maxVar = -1;
            for (int i = 0; i < 256; i++) {
                wB += hist[i]; if (wB == 0) continue;
                int wF = (int) (total - wB); if (wF == 0) break;
                sumB += (long) i * hist[i];
                double mB = (double) sumB / wB, mF = (double) (sum - sumB) / wF;
                double var = (double) wB * wF * (mB - mF) * (mB - mF);
                if (var > maxVar) { maxVar = var; thresh = i; }
            }
            for (int i = 0; i < px.length; i++)
                px[i] = gray[i] <= thresh ? 0xFF000000 : 0xFFFFFFFF;
            Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            out.setPixels(px, 0, w, 0, 0, w, h);
            return out;
        } catch (Throwable e) { return src; }
    }
    void runTesseract(final Bitmap bmp, final SegCallback cb) {
        if (bmp == null) { cb.onSegs(new ArrayList<>()); return; }
        new Thread(() -> {
            java.util.List<String> best = new ArrayList<>();
            int bestScore = -1;
            com.googlecode.tesseract.android.TessBaseAPI tess = null;
            try {
                if (ensureTessPack()) {
                    Bitmap img = preprocessOcr(bmp);
                    // scale toward ~300dpi text, cap size for speed/memory
                    float sc = img.getWidth() < 1600
                        ? Math.min(2.2f, 2000f / Math.max(1, img.getWidth()))
                        : Math.min(1f, 2600f / Math.max(1, img.getWidth()));
                    if (sc != 1f) img = Bitmap.createScaledBitmap(img,
                        Math.round(img.getWidth() * sc), Math.round(img.getHeight() * sc), true);
                    Bitmap bin = binarizeOtsu(img);
                    // try gray+PSM6, binarized+PSM6, binarized+PSM4; best wins
                    Bitmap[] variants = {img, bin, bin};
                    int[] psms = {6, 6, 4};
                    tess = new com.googlecode.tesseract.android.TessBaseAPI();
                    if (tess.init(getFilesDir().getAbsolutePath(), "ben+eng")) {
                        for (int v = 0; v < variants.length; v++) {
                            tess.setPageSegMode(psms[v]);
                            tess.setImage(variants[v]);
                            String text = tess.getUTF8Text();
                            if (text == null) continue;
                            java.util.List<String> segs = OcrQuality.segmentText(text);
                            int score = OcrQuality.overallQuality(segs) * 10
                                + Math.min(segs.size(), 10) * 15
                                + Math.min(OcrQuality.rotationScore(text) / 50, 40);
                            if (score > bestScore) { bestScore = score; best = segs; }
                            if (OcrQuality.overallQuality(best) >= 85) break;
                        }
                    }
                }
            } catch (Throwable t) {
                android.util.Log.e("MathBolt", "tesseract failed", t);
            } finally {
                if (tess != null) try { tess.recycle(); } catch (Throwable ignored) {}
            }
            final java.util.List<String> out = best;
            runOnUiThread(() -> cb.onSegs(out));
        }).start();
    }
    /** Settings: download/repair ben+eng pack with progress, honest status. */
    void downloadTessPack() {
        final android.app.ProgressDialog pd = new android.app.ProgressDialog(this);
        pd.setMessage("বাংলা+English OCR প্যাক নামানো হচ্ছে… (ben ০.৯ MB + eng ৪.১ MB)");
        pd.setCancelable(false); pd.show();
        new Thread(() -> {
            // force re-download
            for (String lang : new String[]{"ben", "eng"})
                new java.io.File(tessDir(), lang + ".traineddata").delete();
            boolean ok = false;
            try {
                tessDir().mkdirs();
                for (String lang : new String[]{"ben", "eng"}) {
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(
                        "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/"
                        + lang + ".traineddata").openConnection();
                    conn.setConnectTimeout(20000); conn.setReadTimeout(60000);
                    try (InputStream in = conn.getInputStream();
                         java.io.FileOutputStream fos = new java.io.FileOutputStream(
                             new java.io.File(tessDir(), lang + ".traineddata"))) {
                        byte[] buf = new byte[65536]; int n;
                        while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                    } finally { conn.disconnect(); }
                }
                ok = tessPackReady();
            } catch (Throwable t) { ok = ensureTessPack(); }
            final boolean done = ok;
            runOnUiThread(() -> {
                pd.dismiss();
                toast(done ? "✓ বাংলা+English OCR প্যাক তৈরি — এখন অফলাইনেই বাংলা ছবি পড়া যাবে।"
                           : "প্যাক নামানো যায়নি (ইন্টারনেট দেখুন)। অ্যাপে বসানো প্যাকটাই ব্যবহার হবে।");
            });
        }).start();
    }
    /** Online vision transcription (Gemini/OpenAI with user's own key). */
    void runOnlineVision(final Bitmap bmp) {
        if (bmp == null) { toast("ছবি পাওয়া যায়নি।"); return; }
        String key = getApiKey();
        if (key.isEmpty()) { toast("আগে Settings ⚙-এ API key বসান।"); return; }
        toast("🌐 অনলাইনে ছবি পড়া হচ্ছে…");
        new Thread(() -> {
            try {
                Bitmap scaled = bmp;
                int maxDim = 2048;
                if (bmp.getWidth() > maxDim || bmp.getHeight() > maxDim) {
                    float sc = Math.min((float) maxDim / bmp.getWidth(), (float) maxDim / bmp.getHeight());
                    scaled = Bitmap.createScaledBitmap(bmp,
                        Math.round(bmp.getWidth() * sc), Math.round(bmp.getHeight() * sc), true);
                }
                java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, bos);
                String b64 = android.util.Base64.encodeToString(bos.toByteArray(), android.util.Base64.NO_WRAP);
                Online.transcribePhotoAsync(prefs.getString("provider", "gemini"),
                    prefs.getString("endpoint", ""), prefs.getString("model", ""), key, b64,
                    new Online.TextCallback() {
                        public void onText(String text) {
                            runOnUiThread(() -> {
                                java.util.List<String> segs = OcrQuality.parseVision(text);
                                if (segs.isEmpty()) {
                                    toast("অনলাইনেও প্রশ্ন আলাদা করা যায়নি। কাছ থেকে আবার ছবি তুলুন।");
                                    return;
                                }
                                showQuestionCards(segs, "online-vision");
                            });
                        }
                        public void onError(String msg) {
                            runOnUiThread(() -> new AlertDialog.Builder(MainActivity.this)
                                .setTitle("অনলাইনে পড়া যায়নি").setMessage(msg
                                    + "\n\nঅফলাইন OCR দিয়ে চেষ্টা করতে পারেন (✂ কেটে পড়লে ভালো ওঠে)।")
                                .setPositiveButton("অফলাইন OCR", (d, w) -> runOcr(bmp))
                                .setNegativeButton("বুঝেছি", null).show());
                        }
                    });
            } catch (Throwable t) {
                runOnUiThread(() -> showRealError("ছবি পাঠানো যায়নি", t));
            }
        }).start();
    }

    // ================= SETTINGS / ONLINE KEY =================
    String getApiKey() {
        String enc = prefs.getString("apiKeyEnc", "");
        if (enc.isEmpty()) return "";
        try { String k = Online.decryptKey(enc); return k == null ? "" : k; }
        catch (Throwable t) { return ""; }
    }
    void showSettings() {
        ScrollView sv = new ScrollView(this);
        LinearLayout page = col();
        page.setPadding(dp(20), dp(14), dp(20), dp(20));
        page.setBackgroundColor(BG);
        page.addView(tv("⚙ Settings · সেটিংস", 19, INK, true));

        page.addView(tv("\nথিম · Theme (সব ফ্রি · all free)", 15, ACCENT, true));
        String[][] themes = {{"midnight", "🌙 Midnight"}, {"light", "☀ Light"},
            {"emerald", "💚 Emerald"}, {"royal", "👑 Royal"}, {"sunset", "🌇 Sunset"}};
        for (int i = 0; i < themes.length; i += 3) {
            LinearLayout tRow = row();
            for (int j = i; j < Math.min(i + 3, themes.length); j++) {
                final String name = themes[j][0];
                boolean sel = themeName.equals(name);
                Button chip = btn(themes[j][1], sel ? ACCENT : CARD2, sel ? 0xFF1A1200 : INK, 14);
                LinearLayout.LayoutParams tp = lp(0, dp(50), 1);
                tp.rightMargin = dp(6); tp.topMargin = dp(8);
                chip.setOnClickListener(v -> {
                    themeName = name;
                    prefs.edit().putString("themeName", name)
                        .putBoolean("dark", !name.equals("light")).apply();
                    buildRoot(); showTab(tab);
                    showSettingsRefresh(null);
                });
                tRow.addView(chip, tp);
            }
            page.addView(tRow);
        }
        page.addView(tv("\nসাজসজ্জা · Customization (সব ফ্রি)", 15, ACCENT, true));
        page.addView(tv("কীবোর্ডের বোতামের উচ্চতা · Keypad key height", 13, MUTED, false));
        LinearLayout khRow = row();
        for (String[] opt : new String[][]{{"compact", "ছোট Compact"}, {"comfortable", "বড় Comfortable"}}) {
            boolean sel = prefs.getString("keyHeight", "comfortable").equals(opt[0]);
            Button chip = btn(opt[1], sel ? ACCENT : CARD2, sel ? 0xFF1A1200 : INK, 14);
            LinearLayout.LayoutParams tp = lp(0, dp(50), 1); tp.rightMargin = dp(6); tp.topMargin = dp(8);
            chip.setOnClickListener(v -> {
                prefs.edit().putString("keyHeight", opt[0]).apply();
                if (tab == 1) showTab(1);
                showSettingsRefresh(null);
            });
            khRow.addView(chip, tp);
        }
        page.addView(khRow);
        page.addView(tv("লেখার আকার · Font size (ধাপ ও ক্যালকুলেটর)", 13, MUTED, false));
        LinearLayout fsRow = row();
        for (String[] opt : new String[][]{{"normal", "সাধারণ Normal"}, {"large", "বড় Large"}}) {
            boolean sel = fontLarge() == opt[0].equals("large");
            Button chip = btn(opt[1], sel ? ACCENT : CARD2, sel ? 0xFF1A1200 : INK, 14);
            LinearLayout.LayoutParams tp = lp(0, dp(50), 1); tp.rightMargin = dp(6); tp.topMargin = dp(8);
            chip.setOnClickListener(v -> {
                prefs.edit().putBoolean("fontLarge", opt[0].equals("large")).apply();
                showTab(tab);
                showSettingsRefresh(null);
            });
            fsRow.addView(chip, tp);
        }
        page.addView(fsRow);
        LinearLayout hsRow = row();
        boolean hap = prefs.getBoolean("haptic", true);
        boolean snd = prefs.getBoolean("sound", false);
        Button hapBtn = btn("কাঁপন Haptic " + (hap ? "✓" : "✕"), hap ? ACCENT : CARD2,
            hap ? 0xFF1A1200 : INK, 14);
        Button sndBtn = btn("শব্দ Sound " + (snd ? "✓" : "✕"), snd ? ACCENT : CARD2,
            snd ? 0xFF1A1200 : INK, 14);
        hapBtn.setOnClickListener(v -> {
            prefs.edit().putBoolean("haptic", !hap).apply();
            keyFeedback();
            showSettingsRefresh(null);
        });
        sndBtn.setOnClickListener(v -> {
            prefs.edit().putBoolean("sound", !snd).apply();
            keyFeedback();
            showSettingsRefresh(null);
        });
        LinearLayout.LayoutParams hp1 = lp(0, dp(50), 1); hp1.rightMargin = dp(6); hp1.topMargin = dp(8);
        LinearLayout.LayoutParams hp2 = lp(0, dp(50), 1); hp2.topMargin = dp(8);
        hsRow.addView(hapBtn, hp1); hsRow.addView(sndBtn, hp2);
        page.addView(hsRow);

        page.addView(tv("\nমোড · Mode", 15, ACCENT, true));
        page.addView(tv("Offline: ইন্টারনেট ছাড়া, নেটওয়ার্ক একদম ব্যবহার হয় না।\nAuto: আগে অফলাইন; না পারলে অনলাইন; দুটো পারলে মিলিয়ে যাচাই — না মিললে কোনোটাই নিশ্চিত বলা হয় না।\nOnline: নিজের API key দিয়ে AI; যাচাই করা না গেলে স্পষ্ট \"যাচাই করা যায়নি\" লেখা থাকে।",
            13, MUTED, false));
        LinearLayout modeRow = row();
        for (String m : new String[]{"offline", "auto", "online"}) {
            Button b = btn(m, mode.equals(m) ? ACCENT : CARD2, mode.equals(m) ? 0xFF1A1200 : INK, 14);
            LinearLayout.LayoutParams p = lp(0, dp(46), 1); p.rightMargin = dp(6); p.topMargin = dp(8);
            final String mm = m;
            b.setOnClickListener(v -> { mode = mm; prefs.edit().putString("mode", mode).apply(); updateModePill(); showSettingsRefresh(sv); });
            modeRow.addView(b, p);
        }
        page.addView(modeRow);

        page.addView(tv("\nঅনলাইন AI key (নিজের, ফ্রি)", 15, ACCENT, true));
        Button keyLink = btn("🔗 ফ্রি API key নিন · aistudio.google.com/apikey", ACCENT, 0xFF1A1200, 15);
        LinearLayout.LayoutParams klp = lp(-1, -2, 0); klp.topMargin = dp(8); klp.bottomMargin = dp(8);
        keyLink.setOnClickListener(v -> openApiKeyPage());
        page.addView(keyLink, klp);
        page.addView(tv("ধাপ: ১) উপরের লিংকে চাপ দিন → ২) Google অ্যাকাউন্টে সাইন ইন → ৩) Create API key → ৪) key কপি করে নিচের বাক্সে বসান → ৫) সংরক্ষণ Save → ৬) সংযোগ পরীক্ষা Test। key কারো সঙ্গে ভাগ করবেন না, চ্যাটে পাঠাবেন না।", 13, INK, false));
        page.addView(tv(Online.keyHelp(true), 13, MUTED, false));
        String[] providers = {"gemini", "openai"};
        LinearLayout provRow = row();
        for (String pr : providers) {
            boolean sel = prefs.getString("provider", "gemini").equals(pr);
            Button b = btn(pr.equals("gemini") ? "Gemini (ফ্রি)" : "OpenAI-compatible", sel ? ACCENT : CARD2, sel ? 0xFF1A1200 : INK, 14);
            LinearLayout.LayoutParams p = lp(0, dp(46), 1); p.rightMargin = dp(6); p.topMargin = dp(8);
            b.setOnClickListener(v -> { prefs.edit().putString("provider", pr).apply(); showSettingsRefresh(sv); });
            provRow.addView(b, p);
        }
        page.addView(provRow);

        EditText keyField = new EditText(this);
        keyField.setHint(getApiKey().isEmpty() ? "API key এখানে বসান (ডিভাইসেই এনক্রিপ্ট করে রাখা হবে)" : "•••••••• key রাখা আছে — বদলাতে নতুন key বসান");
        keyField.setHintTextColor(MUTED); keyField.setTextColor(INK);
        keyField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyField.setBackground(roundStroke(CARD, LINE, 12));
        keyField.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams kp = lp(-1, dp(52), 0); kp.topMargin = dp(10);
        page.addView(keyField, kp);

        EditText modelField = new EditText(this);
        modelField.setText(prefs.getString("model", ""));
        modelField.setHint("Model (খালি রাখলে ডিফল্ট: gemini-2.0-flash / gpt-4o-mini)");
        modelField.setHintTextColor(MUTED); modelField.setTextColor(INK);
        modelField.setBackground(roundStroke(CARD, LINE, 12));
        modelField.setPadding(dp(12), dp(10), dp(12), dp(10));
        page.addView(modelField, kp);

        EditText endpointField = new EditText(this);
        endpointField.setText(prefs.getString("endpoint", ""));
        endpointField.setHint("Endpoint (শুধু OpenAI-compatible custom হলে)");
        endpointField.setHintTextColor(MUTED); endpointField.setTextColor(INK);
        endpointField.setBackground(roundStroke(CARD, LINE, 12));
        endpointField.setPadding(dp(12), dp(10), dp(12), dp(10));
        page.addView(endpointField, kp);

        TextView status = tv("", 13, MUTED, false);
        status.setPadding(0, dp(8), 0, 0);
        LinearLayout btnRow = row();
        Button save = btn("সংরক্ষণ Save", ACCENT, 0xFF1A1200, 15);
        Button test = btn("সংযোগ পরীক্ষা Test", CARD2, INK, 15);
        Button wipe = btn("key মুছুন", CARD2, BAD, 15);
        save.setOnClickListener(v -> {
            String k = keyField.getText().toString().trim();
            SharedPreferences.Editor ed = prefs.edit();
            ed.putString("model", modelField.getText().toString().trim());
            ed.putString("endpoint", endpointField.getText().toString().trim());
            if (!k.isEmpty()) {
                String enc = Online.encryptKey(k);
                if (enc == null) { status.setText("key এনক্রিপ্ট করা গেল না — সংরক্ষণ হয়নি।"); return; }
                ed.putString("apiKeyEnc", enc);
            }
            ed.apply();
            status.setText("✓ সংরক্ষণ হয়েছে। key শুধু এই ডিভাইসে এনক্রিপ্ট করে রাখা আছে।");
        });
        test.setOnClickListener(v -> {
            String k = keyField.getText().toString().trim();
            if (k.isEmpty()) k = getApiKey();
            if (k.isEmpty()) { status.setText("আগে API key বসান।"); return; }
            status.setText("পরীক্ষা চলছে…");
            Online.testAsync(prefs.getString("provider", "gemini"),
                endpointField.getText().toString().trim(), modelField.getText().toString().trim(),
                k, true, new Online.Callback() {
                    public void onResult(Solution s) { runOnUiThread(() -> status.setText("✓ সংযোগ ঠিক আছে। অনলাইন মোড ব্যবহার করা যাবে।")); }
                    public void onError(String msg) { runOnUiThread(() -> status.setText("✗ " + msg)); }
                });
        });
        wipe.setOnClickListener(v -> {
            prefs.edit().remove("apiKeyEnc").apply();
            status.setText("key মুছে ফেলা হয়েছে।");
        });
        LinearLayout.LayoutParams bp = lp(0, dp(50), 1); bp.rightMargin = dp(6); bp.topMargin = dp(10);
        btnRow.addView(save, bp);
        LinearLayout.LayoutParams bp2 = lp(0, dp(50), 1); bp2.rightMargin = dp(6); bp2.topMargin = dp(10);
        btnRow.addView(test, bp2);
        LinearLayout.LayoutParams bp3 = lp(0, dp(50), 1); bp3.topMargin = dp(10);
        btnRow.addView(wipe, bp3);
        page.addView(btnRow);
        page.addView(status);

        page.addView(tv("\nবাংলা+English ছবি পড়া (OCR প্যাক)", 15, ACCENT, true));
        page.addView(tv(tessPackReady()
            ? "✓ বাংলা+English OCR প্যাক তৈরি আছে (ben+eng, অফলাইন)। ছবিতে বাংলা-ইংরেজি মেশানো লেখা পড়া যাবে।"
            : "বাংলা+English OCR প্যাক অ্যাপের ভেতরেই আছে, প্রথম ছবিতেই তৈরি হয়ে যাবে (অফলাইন)। চাইলে এখনই নামিয়ে/মেরামত করে নিন।", 13, MUTED, false));
        Button tessBtn = btn("⬇ বাংলা+English OCR প্যাক নামাও/মেরামত", CARD2, ACCENT2, 15);
        LinearLayout.LayoutParams tbp = lp(-1, dp(52), 0); tbp.topMargin = dp(8);
        tessBtn.setOnClickListener(v -> downloadTessPack());
        page.addView(tessBtn, tbp);
        page.addView(tv("\nবাংলা+English ভয়েস (অফলাইন প্যাক)", 15, ACCENT, true));
        page.addView(tv(asrPackStatus(), 13, MUTED, false));
        Button voicePackBtn = btn("🎤 অফলাইন বাংলা+English ভয়েস প্যাক নামাও", CARD2, ACCENT2, 15);
        LinearLayout.LayoutParams vbp = lp(-1, dp(52), 0); vbp.topMargin = dp(8);
        voicePackBtn.setOnClickListener(v -> downloadAsrPack(null, null));
        page.addView(voicePackBtn, vbp);
        page.addView(tv("প্যাক নামানোর পর ইন্টারনেট ছাড়াই বাংলা-ইংরেজি মিশিয়ে বললেও বুঝবে। Google ভয়েসের উপর নির্ভর করে না — MathBolt নিজে রেকর্ড করে শোনে।", 13, MUTED, false));

        page.addView(tv("\nসততার কথা · Honest limits", 15, ACCENT, true));
        page.addView(tv("কোনো অ্যাপই \"কখনো ভুল হবে না\" গ্যারান্টি দিতে পারে না। MathBolt-এর সুরক্ষা হলো যাচাই ব্যবস্থা: প্রতিটি উত্তর দ্বিতীয় পদ্ধতিতে মেলানো হয়; মিললে \"✓ যাচাইকৃত\", মেলানো না গেলে \"যাচাই করা যায়নি\", দুই পদ্ধতি আলাদা হলে দুটোই দেখিয়ে সতর্ক করা হয়। প্রমাণ ও জটিল শব্দ-অঙ্কে Online মোড সাহায্য করে, কিন্তু সেখানেও একই যাচাই-দরজা। ছবি/ভয়েসে পড়া অঙ্ক সবসময় নিজে যাচাই করে নিন।",
            13, MUTED, false));
        page.addView(tv("\nMathBolt v1.5.0 — Engineered for Shahriar ⚡", 12, MUTED, false));

        sv.addView(page);
        settingsDialog = new AlertDialog.Builder(this).setView(sv).create();
        settingsDialog.show();
    }
    AlertDialog settingsDialog;
    void showSettingsRefresh(ScrollView old) {
        if (settingsDialog != null) settingsDialog.dismiss();
        showSettings();
    }

    @Override protected void onDestroy() {
        voiceGen++;
        recording = false;
        try { if (audioRec != null) { audioRec.stop(); audioRec.release(); } } catch (Throwable ignored) {}
        audioRec = null;
        if (asrBn != null) { try { asrBn.release(); } catch (Throwable ignored) {} asrBn = null; }
        if (asrEn != null) { try { asrEn.release(); } catch (Throwable ignored) {} asrEn = null; }
        if (ocrClient != null) { try { ocrClient.close(); } catch (Throwable ignored) {} ocrClient = null; }
        super.onDestroy();
    }
}
