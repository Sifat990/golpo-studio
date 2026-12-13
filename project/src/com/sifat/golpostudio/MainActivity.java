package com.sifat.golpostudio;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

public class MainActivity extends Activity {
    private EditText scriptBox;
    private TextView status;
    private PreviewView preview;
    private int scene = -1; // v1.1 -1 = Auto scene from story, >=0 manual override
    private int format = 0; // 0 = 9:16, 1 = 16:9
    private int fontIdx = 0;
    private Typeface fontRegular, fontBold;
    private Button[] sceneBtns; // Auto + all scenes (v1.4: 19)
    private String sfxMode = "auto";
    private Button[] sfxBtns;
    private ClipUtil.Clip clip;
    private TextView clipStatus;
    private Button[] formatBtns = new Button[2];
    private Button[] fontBtns;
    private LinearLayout charChips;
    private TextView previewLabel;
    private AudioUtil.Pcm pcm;
    private File audioFile;
    private MediaRecorder recorder;
    private File recFile;
    private boolean recording = false;
    private MediaPlayer player;
    private Handler handler = new Handler(Looper.getMainLooper());
    private long playStart; private boolean playing = false;
    private List<Model.Line> curLines; private float[] curDurs; private float curTotal;

    private static String sampleScript() {
        return Model.displayName(Model.CharType.DADU) + ": রাফি, গাছটা শুকিয়ে যাচ্ছে, পানি দিলি না কেন?\n" +
        Model.displayName(Model.CharType.RAFI) + ": দাদু, খেলতে গিয়ে ভুলে গেছি। এখনই পানি দিচ্ছি।\n" +
        Model.displayName(Model.CharType.DADU) + ": মনে রাখিস, যত্ন পেলেই ভালোবাসা বড় হয়।\n" +
        Model.displayName(Model.CharType.RAFI) + ": ঠিক আছে দাদু, আজ থেকে প্রতিদিন যত্ন নেব।\n" +
        Model.displayName(Model.CharType.MA) + ": আগে পড়া শেষ কর, তারপর যাস।\n" +
        Model.displayName(Model.CharType.RAFI) + ": ঠিক আছে মা, এখনই পড়তে বসছি।\n" +
        Model.displayName(Model.CharType.DADU) + ": এই তো আমার লক্ষ্মী নাতি!\n" +
        Model.displayName(Model.CharType.RAFI) + ": বিশ বছর পর আমি বড় হয়ে ডাক্তার হয়ে গ্রামে ফিরলাম।\n" +
        Model.displayName(Model.CharType.MA) + ": বাবা, তুই কত বড় হয়ে গেছিস!\n" +
        Model.displayName(Model.CharType.RAFI) + ": মা, এই টাকা নাও, আমি দিলাম।";
    }

    // ---- premium dark theme palette ----
    private static final int BG = 0xFF0B1F16, CARD = 0xFF14301F, CARD2 = 0xFF1B3A2A;
    private static final int GOLD = 0xFFFFC94D, GOLD2 = 0xFFFF8F3D, GREEN = 0xFF2FBF71;
    private static final int TXT = 0xFFF4FBF2, SUB = 0xFFA9C7B2, LINE = 0xFF26503A;

    private GradientDrawable grad(int[] cols, float rad) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, cols);
        g.setCornerRadius(dp((int) rad));
        return g;
    }
    private GradientDrawable cardBg(boolean selected) {
        GradientDrawable g = selected
                ? grad(new int[]{0xFF1E6B3C, 0xFF144A2C}, 18)
                : grad(new int[]{CARD2, CARD}, 18);
        g.setStroke(dp(selected ? 2 : 1), selected ? GOLD : LINE);
        return g;
    }
    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(18), dp(16), dp(18), dp(18));
        l.setBackground(cardBg(false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(8), 0, dp(8));
        l.setLayoutParams(lp);
        l.setElevation(dp(4));
        return l;
    }
    private TextView sectionHead(String icon, String title, String sub) {
        TextView t = tv(icon + "  " + title, 18, TXT, true);
        return t;
    }
    private TextView sectionSub(String sub) {
        TextView t = tv(sub, 13, SUB, false);
        t.setPadding(0, dp(2), 0, dp(12));
        return t;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        loadCustomNames();
        loadCustomCharacters();
        SharedPreferences prefs = getSharedPreferences("golpo_prefs", MODE_PRIVATE);
        format = prefs.getInt("format", 0);
        fontIdx = prefs.getInt("font", 0);
        loadFont(fontIdx);

        FrameLayout frame = new FrameLayout(this);
        frame.setBackground(grad(new int[]{0xFF0E2A1B, BG, 0xFF07150D}, 0));
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(118)); // room for bottom bar
        scroll.addView(root);
        frame.addView(scroll);

        // ===== gradient header with logo =====
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(20), dp(20), dp(20));
        header.setBackground(grad(new int[]{0xFF1E7A46, 0xFF0F4D2E, 0xFF0B3520}, 24));
        header.setElevation(dp(8));
        TextView logo = tv("🎬", 34, GOLD, true);
        logo.setGravity(Gravity.CENTER);
        GradientDrawable logoBg = grad(new int[]{0xFFFFD54F, GOLD2}, 18);
        logo.setBackground(logoBg);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(64), dp(64));
        logoLp.setMargins(0, 0, dp(16), 0);
        header.addView(logo, logoLp);
        LinearLayout headTxt = new LinearLayout(this);
        headTxt.setOrientation(LinearLayout.VERTICAL);
        headTxt.addView(tv("Golpo Studio", 30, 0xFFFFFFFF, true));
        headTxt.addView(tv("Script লেখো • Voice দাও • Cartoon video বানাও", 13, 0xFFCDEBD6, false));
        headTxt.addView(tv("সব ফোনেই — server লাগবে না  •  v" + currentVersion(), 12, GOLD, true));
        header.addView(headTxt, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button updBtn = pillBtn("🔄", false);
        updBtn.setOnClickListener(v -> checkForUpdate(true));
        header.addView(updBtn);
        root.addView(header);

        // ===== script card =====
        LinearLayout scriptCard = card();
        scriptCard.addView(sectionHead("📝", "গল্পের Script", ""));
        scriptCard.addView(sectionSub("প্রতি লাইনে লেখো:  নাম: সংলাপ   (যেমন — রাফি: আমি যাব!)"));
        scriptCard.addView(sectionSub("⏳ বয়স বাড়ে: লিখো \"বিশ বছর পর\" / \"বৃদ্ধ হলে\" — character বড়/বৃদ্ধ হবে, চুল পাকবে। টাকা দিলে হাত বাড়াবে।"));
        charChips = new LinearLayout(this);
        charChips.setOrientation(LinearLayout.HORIZONTAL);
        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.addView(charChips);
        scriptCard.addView(chipScroll);
        refreshCharChips();
        Button renameBtn = pillBtn("✏️  Character-এর নাম বদলাও", false);
        renameBtn.setOnClickListener(v -> showRenameDialog());
        LinearLayout.LayoutParams rbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rbLp.setMargins(0, dp(10), 0, dp(12));
        scriptCard.addView(renameBtn, rbLp);
        Button creatorBtn = pillBtn("🎨  Character Creator — নিজের character বানাও", true);
        creatorBtn.setOnClickListener(v ->
            startActivityForResult(new Intent(this, CreatorActivity.class), 77));
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cbLp.setMargins(0, 0, 0, dp(12));
        scriptCard.addView(creatorBtn, cbLp);
        Button clothingBtn = pillBtn("👕  পোশাক বদলাও — যৌথ ফ্যামিলি + পেশা (৩৩ জন)", false);
        clothingBtn.setOnClickListener(v -> showClothingPicker());
        LinearLayout.LayoutParams clLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clLp.setMargins(0, 0, 0, dp(12));
        scriptCard.addView(clothingBtn, clLp);
        scriptCard.addView(sectionSub("নিচের chip-এ tap করলেই সেই চরিত্র script-এ বসবে — দাদা, দাদি, বাবা, চাচা, পুলিশ, শিক্ষক… সবার আলাদা পোশাক।"));
        scriptBox = new EditText(this);
        scriptBox.setText(sampleScript());
        scriptBox.setTextColor(TXT);
        scriptBox.setHintTextColor(0xFF7FA38C);
        scriptBox.setHint("এখানে তোমার গল্প লেখো…");
        scriptBox.setTextSize(16);
        scriptBox.setLineSpacing(0, 1.25f);
        GradientDrawable scriptBg = grad(new int[]{0xFF0E2A1B, 0xFF0A2013}, 16);
        scriptBg.setStroke(dp(1), LINE);
        scriptBox.setBackground(scriptBg);
        scriptBox.setPadding(dp(16), dp(14), dp(16), dp(14));
        scriptBox.setMinLines(5);
        scriptBox.setGravity(Gravity.TOP);
        if (fontRegular != null) scriptBox.setTypeface(fontRegular);
        scriptCard.addView(scriptBox);
        root.addView(scriptCard);

        // ===== scene picker card (v1.4: 19 environments) =====
        LinearLayout sceneCard = card();
        sceneCard.addView(sectionHead("🏞", "পরিবেশ / Environment — Auto", ""));
        sceneCard.addView(sectionSub("গল্প থেকে নিজে নিজে পরিবেশ বদলাবে — নদী বয়ে যাওয়া, বৃষ্টি, রাত, সন্ধ্যা, বন, পাহাড়, সমুদ্র, মাঠ, রাস্তা, স্কুল, মসজিদ, হাট… চাইলে manual বাছো।"));
        sceneBtns = new Button[Model.SCENES.length + 1];
        for (int r = 0; r * 4 < sceneBtns.length; r++) {
            LinearLayout rowL = row();
            for (int i = r * 4; i < Math.min(sceneBtns.length, r * 4 + 4); i++) {
                final int idx = i - 1; // button 0 = Auto (-1)
                sceneBtns[i] = pickerBtn(i == 0 ? "🤖\nAuto"
                        : Model.SCENE_ICONS[idx] + "\n" + Model.SCENES[idx]);
                sceneBtns[i].setTextSize(14);
                sceneBtns[i].setOnClickListener(v -> { scene = idx; refreshPickers(); updatePreview(0);
                    setStatus(idx < 0 ? "🤖 Auto পরিবেশ — গল্প অনুযায়ী নিজে বদলাবে।"
                            : "🏞 Manual পরিবেশ: " + Model.SCENES[idx]); });
                rowL.addView(sceneBtns[i], weight());
            }
            sceneCard.addView(rowL);
        }
        root.addView(sceneCard);

        // ===== format picker card =====
        LinearLayout fmtCard = card();
        fmtCard.addView(sectionHead("📐", "Video Format", ""));
        fmtCard.addView(sectionSub("Reels/Shorts-এর জন্য 9:16, YouTube-এর জন্য 16:9"));
        LinearLayout fmtRow = row();
        formatBtns[0] = pickerBtn("📱\n9:16  Reels\n720 × 1280");
        formatBtns[1] = pickerBtn("🖥\n16:9  YouTube\n1280 × 720");
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            formatBtns[i].setOnClickListener(v -> {
                format = idx;
                getSharedPreferences("golpo_prefs", MODE_PRIVATE).edit().putInt("format", idx).apply();
                refreshPickers(); resizePreview(); updatePreview(0);
                setStatus(idx == 1 ? "🖥 16:9 YouTube format — 1280×720 video হবে।"
                        : "📱 9:16 Reels format — 720×1280 video হবে।");
            });
            fmtRow.addView(formatBtns[i], weight());
        }
        fmtCard.addView(fmtRow);
        root.addView(fmtCard);

        // ===== font picker card =====
        LinearLayout fontCard = card();
        fontCard.addView(sectionHead("🔤", "বাংলা Font Style", ""));
        fontCard.addView(sectionSub("Caption আর app-এর লেখা এই font-এ হবে"));
        HorizontalScrollView fontScroll = new HorizontalScrollView(this);
        fontScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout fontRow = new LinearLayout(this);
        fontRow.setOrientation(LinearLayout.HORIZONTAL);
        fontBtns = new Button[Model.FONTS.length];
        for (int i = 0; i < Model.FONTS.length; i++) {
            final int idx = i;
            fontBtns[i] = pickerBtn("অ আ ক\n" + Model.FONTS[i][0]);
            try {
                Typeface tf = Typeface.createFromAsset(getAssets(), Model.FONTS[i][1]);
                fontBtns[i].setTypeface(tf);
            } catch (Exception ignored) {}
            fontBtns[i].setOnClickListener(v -> {
                fontIdx = idx; loadFont(idx);
                getSharedPreferences("golpo_prefs", MODE_PRIVATE).edit().putInt("font", idx).apply();
                applyUiFont(root);
                refreshPickers(); updatePreview(0);
                setStatus("🔤 Font: " + Model.FONTS[idx][0] + " — caption-এ এই style-ই আসবে।");
            });
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(dp(132), dp(84));
            flp.setMargins(dp(4), dp(4), dp(4), dp(4));
            fontRow.addView(fontBtns[i], flp);
        }
        fontScroll.addView(fontRow);
        fontCard.addView(fontScroll);
        root.addView(fontCard);

        // ===== voice card =====
        LinearLayout voiceCard = card();
        voiceCard.addView(sectionHead("🎙", "Voice দাও", ""));
        voiceCard.addView(sectionSub("নিজের গলা record করো অথবা audio file দাও — না দিলেও video হবে"));
        LinearLayout voiceRow = row();
        Button recBtn = pillBtn("🎙  Record", true);
        recBtn.setOnClickListener(v -> toggleRecord(recBtn));
        voiceRow.addView(recBtn, weight());
        Button impBtn = pillBtn("📂  Audio Import", false);
        impBtn.setOnClickListener(v -> importAudio());
        voiceRow.addView(impBtn, weight());
        voiceCard.addView(voiceRow);
        root.addView(voiceCard);

        // ===== v1.1 sound effects card =====
        LinearLayout sfxCard = card();
        sfxCard.addView(sectionHead("🔊", "Sound Effects", ""));
        sfxCard.addView(sectionSub("Auto: scene + গল্পের শব্দ থেকে নিজে আসবে (বৃষ্টি, পাখি, বাজার, হাসি, ঘণ্টা…)। Voice-এর নিচে আস্তে বাজবে।"));
        HorizontalScrollView sfxScroll = new HorizontalScrollView(this);
        sfxScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout sfxRow = new LinearLayout(this);
        sfxRow.setOrientation(LinearLayout.HORIZONTAL);
        sfxBtns = new Button[SfxEngine.LIBRARY.length];
        for (int i = 0; i < SfxEngine.LIBRARY.length; i++) {
            final String id = SfxEngine.LIBRARY[i][0];
            sfxBtns[i] = pickerBtn(SfxEngine.LIBRARY[i][1]);
            sfxBtns[i].setOnClickListener(v -> { sfxMode = id; refreshPickers();
                setStatus("🔊 Sound: " + id); });
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(150), dp(64));
            slp.setMargins(dp(4), dp(4), dp(4), dp(4));
            sfxRow.addView(sfxBtns[i], slp);
        }
        sfxScroll.addView(sfxRow);
        sfxCard.addView(sfxScroll);
        root.addView(sfxCard);

        // ===== v1.1 ready clip card =====
        LinearLayout clipCard = card();
        clipCard.addView(sectionHead("🎬", "Ready Clip Upload", ""));
        clipCard.addView(sectionSub("নিজের video clip দাও — trim করে গল্পের মাঝে বসবে, preview/export দুটোতেই চলবে।"));
        LinearLayout clipRow = row();
        Button clipBtn = pillBtn("📂  Clip Upload", true);
        clipBtn.setOnClickListener(v -> importClip());
        clipRow.addView(clipBtn, weight());
        Button clipTrimBtn = pillBtn("✂️  Trim / জায়গা", false);
        clipTrimBtn.setOnClickListener(v -> { if (clip != null) showClipDialog();
            else setStatus("আগে একটা clip upload করো।"); });
        clipRow.addView(clipTrimBtn, weight());
        Button clipDelBtn = pillBtn("🗑", false);
        clipDelBtn.setOnClickListener(v -> { clip = null;
            if (clipStatus != null) clipStatus.setText("কোনো clip নেই।");
            updatePreview(0); setStatus("Clip সরিয়ে দেওয়া হয়েছে।"); });
        clipRow.addView(clipDelBtn, weight());
        clipCard.addView(clipRow);
        clipStatus = tv("কোনো clip নেই।", 14, SUB, false);
        clipStatus.setPadding(dp(6), dp(8), dp(6), dp(4));
        clipCard.addView(clipStatus);
        root.addView(clipCard);

        // ===== preview card =====
        LinearLayout prevCard = card();
        LinearLayout prevHead = row();
        prevHead.setGravity(Gravity.CENTER_VERTICAL);
        prevHead.addView(sectionHead("👀", "Preview", ""),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        previewLabel = tv("", 13, GOLD, true);
        prevHead.addView(previewLabel);
        prevCard.addView(prevHead);
        preview = new PreviewView(this);
        preview.setBackground(grad(new int[]{0xFF000000, 0xFF101010}, 18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(520));
        lp.topMargin = dp(12);
        prevCard.addView(preview, lp);
        root.addView(prevCard);

        status = tv("", 15, 0xFFFFECB3, false);
        status.setPadding(dp(6), dp(10), dp(6), dp(10));
        root.addView(status);

        // ===== sticky bottom action bar =====
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(dp(16), dp(12), dp(16), dp(16));
        bar.setBackground(grad(new int[]{0xF2143020, 0xF20B1F16}, 0));
        bar.setElevation(dp(16));
        Button playBtn = pillBtn("▶  Preview", false);
        playBtn.setOnClickListener(v -> togglePlay());
        bar.addView(playBtn, weight());
        Button expBtn = pillBtn("🎞  MP4 Export", true);
        expBtn.setOnClickListener(v -> exportVideo());
        bar.addView(expBtn, weight());
        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.gravity = Gravity.BOTTOM;
        frame.addView(bar, barLp);

        setContentView(frame);
        applyUiFont(root);
        refreshPickers();
        resizePreview();
        prepare();
        updatePreview(0);
        checkForUpdate(false); // auto-update check on launch (silent unless newer)
    }

    private Button pillBtn(String text, boolean primary) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(16);
        b.setAllCaps(false);
        b.setPadding(dp(18), dp(12), dp(18), dp(12));
        if (primary) {
            b.setTextColor(0xFF231300);
            b.setBackground(grad(new int[]{0xFFFFD54F, GOLD2}, 28));
        } else {
            b.setTextColor(TXT);
            GradientDrawable g = grad(new int[]{0xFF245C3C, 0xFF17402A}, 28);
            g.setStroke(dp(1), LINE);
            b.setBackground(g);
        }
        b.setElevation(dp(3));
        return b;
    }
    private Button pickerBtn(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(16);
        b.setAllCaps(false);
        b.setLineSpacing(0, 1.15f);
        b.setPadding(dp(10), dp(14), dp(10), dp(14));
        b.setMinHeight(dp(84));
        return b;
    }
    private void refreshPickers() {
        for (int i = 0; i < sceneBtns.length; i++) if (sceneBtns[i] != null) {
            sceneBtns[i].setBackground(cardBg(i - 1 == scene));
            sceneBtns[i].setTextColor(i - 1 == scene ? 0xFFFFFFFF : SUB);
        }
        if (sfxBtns != null) for (int i = 0; i < sfxBtns.length; i++) if (sfxBtns[i] != null) {
            boolean sel = SfxEngine.LIBRARY[i][0].equals(sfxMode);
            sfxBtns[i].setBackground(cardBg(sel));
            sfxBtns[i].setTextColor(sel ? 0xFFFFFFFF : SUB);
        }
        for (int i = 0; i < 2; i++) {
            formatBtns[i].setBackground(cardBg(i == format));
            formatBtns[i].setTextColor(i == format ? 0xFFFFFFFF : SUB);
        }
        if (fontBtns != null) for (int i = 0; i < fontBtns.length; i++) {
            fontBtns[i].setBackground(cardBg(i == fontIdx));
            fontBtns[i].setTextColor(i == fontIdx ? 0xFFFFFFFF : SUB);
        }
        if (previewLabel != null)
            previewLabel.setText(format == 1 ? "16:9 • 1280×720" : "9:16 • 720×1280");
    }
    private void resizePreview() {
        if (preview == null) return;
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) preview.getLayoutParams();
        lp.height = dp(format == 1 ? 252 : 520);
        preview.setLayoutParams(lp);
    }
    /** v1.0: custom + pack characters become script speakers by name. */
    private void loadCustomCharacters() {
        Model.customCharacters.clear();
        CharacterStore store = new CharacterStore(this);
        java.util.LinkedHashMap<String, CharacterConfig> map = new java.util.LinkedHashMap<>();
        for (CharacterConfig c : store.loadCustom()) map.put(c.id(), c);
        // v1.4 যৌথ ফ্যামিলি + পেশা 33 জন, saved পোশাক সহ
        SharedPreferences cloth = getSharedPreferences("golpo_clothing", MODE_PRIVATE);
        for (CharacterConfig c : FamilyPack.all()) {
            FamilyPack.applyClothing(c, cloth.getInt(c.id(), 0));
            if (!map.containsKey(c.id())) map.put(c.id(), c);
        }
        for (CharacterConfig c : CharacterStore.loadPresets(this))
            if (!map.containsKey(c.id())) map.put(c.id(), c);
        Model.customCharacters.addAll(map.values());
    }

    /** v1.4 পোশাক change picker: character বাছো → ৪টা পোশাক থেকে বাছো।
     *  Choice saved on phone; মুখ/পরিচয় একই থাকে, শুধু পোশাক বদলায়। */
    private void showClothingPicker() {
        java.util.List<CharacterConfig> fam = new java.util.ArrayList<>();
        for (CharacterConfig c : Model.customCharacters)
            if (FamilyPack.isFamily(c)) fam.add(c);
        String[] names = new String[fam.size()];
        for (int i = 0; i < fam.size(); i++)
            names[i] = fam.get(i).name() + "  (" + fam.get(i).get("category") + ")";
        new AlertDialog.Builder(this)
            .setTitle("👕 কার পোশাক বদলাবে?")
            .setItems(names, (d, which) -> {
                CharacterConfig c = fam.get(which);
                String[][] vs = FamilyPack.variants(c);
                String[] labels = new String[vs.length];
                int cur = c.getInt("clothing", 0);
                for (int i = 0; i < vs.length; i++)
                    labels[i] = (i == cur ? "✅ " : "") + vs[i][0];
                new AlertDialog.Builder(this)
                    .setTitle("👕 " + c.name() + " — পোশাক বাছো")
                    .setItems(labels, (d2, v) -> {
                        FamilyPack.applyClothing(c, v);
                        getSharedPreferences("golpo_clothing", MODE_PRIVATE)
                                .edit().putInt(c.id(), v).apply();
                        updatePreview(0);
                        setStatus("👕 " + c.name() + "-এর পোশাক বদলে গেছে: "
                                + vs[v][0] + " — preview/export-এ এটাই আসবে।");
                    })
                    .setNegativeButton("বাতিল", null).show();
            })
            .setNegativeButton("বাতিল", null).show();
    }
    @Override protected void onResume() {
        super.onResume();
        loadCustomCharacters();
        refreshCharChips();
        if (scriptBox != null) updatePreview(0);
    }
    private void refreshCharChips() {
        if (charChips == null) return;
        charChips.removeAllViews();
        for (Model.CharType c : Model.CharType.values()) {
            TextView chip = tv("● " + Model.displayName(c), 14, 0xFFFFFFFF, true);
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));
            GradientDrawable g = new GradientDrawable();
            g.setColor(c.color); g.setCornerRadius(dp(20));
            chip.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(4), dp(2), dp(4), dp(2));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> showRenameDialog());
            charChips.addView(chip);
        }
        // v1.4 family/profession chips: tap inserts "নাম: " into script
        for (CharacterConfig cc : Model.customCharacters) {
            if (!FamilyPack.isFamily(cc)) continue;
            TextView chip = tv("👤 " + cc.name(), 14, 0xFFFFFFFF, true);
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));
            GradientDrawable g = new GradientDrawable();
            g.setColor(cc.get("category").equals("পেশা") ? 0xFF1565C0 : 0xFF6A1B9A);
            g.setCornerRadius(dp(20));
            chip.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(4), dp(2), dp(4), dp(2));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                String cur = scriptBox.getText().toString();
                scriptBox.setText(cur + (cur.endsWith("\n") || cur.isEmpty() ? "" : "\n")
                        + cc.name() + ": ");
                scriptBox.setSelection(scriptBox.getText().length());
                updatePreview(0);
            });
            charChips.addView(chip);
        }
        // custom characters: tap chip inserts "নাম: " line into script
        int shown = 0;
        for (CharacterConfig cc : Model.customCharacters) {
            if (cc.preset) continue;
            TextView chip = tv("🎨 " + cc.name(), 14, 0xFFFFFFFF, true);
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));
            GradientDrawable g = new GradientDrawable();
            g.setColor(0xFF2FBF71); g.setCornerRadius(dp(20));
            chip.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(4), dp(2), dp(4), dp(2));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                String cur = scriptBox.getText().toString();
                scriptBox.setText(cur + (cur.endsWith("\n") || cur.isEmpty() ? "" : "\n")
                        + cc.name() + ": ");
                scriptBox.setSelection(scriptBox.getText().length());
                updatePreview(0);
            });
            charChips.addView(chip);
            if (++shown >= 12) break;
        }
    }
    private void loadFont(int idx) {
        try {
            fontRegular = Typeface.createFromAsset(getAssets(), Model.FONTS[idx][1]);
            fontBold = Model.FONTS[idx][2] != null
                    ? Typeface.createFromAsset(getAssets(), Model.FONTS[idx][2])
                    : Typeface.create(fontRegular, Typeface.BOLD);
        } catch (Exception e) { fontRegular = null; fontBold = null; }
    }
    private void applyUiFont(View v) {
        if (fontRegular == null) return;
        if (v instanceof TextView && !(v instanceof Button)) {
            TextView t = (TextView) v;
            boolean bold = t.getTypeface() != null && t.getTypeface().isBold();
            t.setTypeface(bold && fontBold != null ? fontBold : fontRegular);
        } else if (v instanceof Button) {
            // keep font-picker chips in their own preview font
            boolean isFontChip = false;
            if (fontBtns != null) for (Button fb : fontBtns) if (fb == v) isFontChip = true;
            if (!isFontChip && fontBold != null) ((Button) v).setTypeface(fontBold);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) applyUiFont(g.getChildAt(i));
        }
    }

    // ---- character name change (v0.3): anyone can rename any character ----
    private void loadCustomNames() {
        SharedPreferences sp = getSharedPreferences("golpo_names", MODE_PRIVATE);
        for (Model.CharType c : Model.CharType.values())
            Model.setCustomName(c, sp.getString(c.name(), null));
    }
    private void saveCustomNames() {
        SharedPreferences.Editor e = getSharedPreferences("golpo_names", MODE_PRIVATE).edit();
        for (Model.CharType c : Model.CharType.values()) {
            String n = Model.customNames[c.ordinal()];
            if (n == null) e.remove(c.name()); else e.putString(c.name(), n);
        }
        e.apply();
    }
    private void refreshCharLabel() { refreshCharChips(); }
    /** Rewrite line-start speaker tags in the script from old names to new names. */
    private void rewriteScriptNames(String[] oldNames) {
        String[] lines = scriptBox.getText().toString().split("\n", -1);
        Model.CharType[] all = Model.CharType.values();
        for (int i = 0; i < lines.length; i++) {
            String t = lines[i].trim();
            for (int k = 0; k < all.length; k++) {
                String oldN = oldNames[k], newN = Model.displayName(all[k]);
                if (oldN.equals(newN)) continue;
                if (t.startsWith(oldN + ":") || t.startsWith(oldN + "ঃ"))
                    lines[i] = newN + t.substring(oldN.length());
                else if (t.startsWith(oldN + " বলল"))
                    lines[i] = newN + t.substring(oldN.length());
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) { if (i > 0) sb.append("\n"); sb.append(lines[i]); }
        scriptBox.setText(sb.toString());
    }
    private void applyNames(String[] oldNames, String msg) {
        saveCustomNames();
        rewriteScriptNames(oldNames);
        refreshCharLabel();
        updatePreview(0);
        setStatus(msg);
    }
    private void showRenameDialog() {
        Model.CharType[] all = Model.CharType.values();
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), dp(8));
        sv.addView(box);
        box.addView(tv("যে কারো নাম বদলাতে পারো। খালি রাখলে আগের নামই থাকবে। Script-এ নতুন নাম লিখলেই হবে, caption-এও নতুন নাম দেখাবে।",
                14, 0xFF333333, false));
        EditText[] fields = new EditText[all.length];
        for (int i = 0; i < all.length; i++) {
            box.addView(tv("\n" + all[i].bn + " →", 15, 0xFF10231B, true));
            fields[i] = new EditText(this);
            fields[i].setText(Model.displayName(all[i]));
            fields[i].setHint(all[i].bn);
            fields[i].setSingleLine(true);
            box.addView(fields[i]);
        }
        new AlertDialog.Builder(this)
            .setTitle("✏️ Character-এর নাম বদলাও")
            .setView(sv)
            .setPositiveButton("💾 Save", (d, w) -> {
                String[] oldNames = new String[all.length];
                String[] wanted = new String[all.length];
                for (int i = 0; i < all.length; i++) {
                    oldNames[i] = Model.displayName(all[i]);
                    String v = fields[i].getText().toString().trim();
                    wanted[i] = v.isEmpty() ? all[i].bn : v;
                }
                for (int i = 0; i < all.length; i++)
                    for (int j = i + 1; j < all.length; j++)
                        if (wanted[i].equals(wanted[j])) {
                            setStatus("❌ দুই character-এর একই নাম (\"" + wanted[i]
                                    + "\") হবে না — আলাদা নাম দাও।");
                            return;
                        }
                for (int i = 0; i < all.length; i++) Model.setCustomName(all[i], wanted[i]);
                applyNames(oldNames, "✅ নাম save হয়েছে! Script আর caption-এ নতুন নামই চলবে।");
            })
            .setNeutralButton("↩️ সব আগের নাম", (d, w) -> {
                String[] oldNames = new String[all.length];
                for (int i = 0; i < all.length; i++) {
                    oldNames[i] = Model.displayName(all[i]);
                    Model.setCustomName(all[i], null);
                }
                applyNames(oldNames, "↩️ সব character-এর নাম আগেরটায় ফিরে গেছে।");
            })
            .setNegativeButton("বাতিল", null)
            .show();
    }

    // ---- auto-update (GitHub Sifat990/golpo-studio) ----
    private String currentVersion() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Exception e) { return "0.5"; }
    }
    private void checkForUpdate(final boolean manual) {
        if (manual) setStatus("🔄 আপডেট চেক হচ্ছে…");
        new Thread(() -> {
            String[] latest = Updater.fetchLatest(this, 15000, 20000, manual);
            if (latest == null) {
                if (manual) setStatus("আপডেট চেক হয়নি " + (Updater.lastError != null ? Updater.lastError : "") + "।");
                return;
            }
            if (Updater.isNewerVersion(latest[0], currentVersion())) {
                handler.post(() -> new AlertDialog.Builder(this)
                        .setTitle("🆕 নতুন আপডেট v" + latest[0])
                        .setMessage("Golpo Studio-র নতুন version এসেছে। এখনই download করে install করবে?")
                        .setPositiveButton("⬇️ আপডেট করো", (d, w) -> downloadAndInstall(latest[1]))
                        .setNegativeButton("পরে", null).show());
            } else if (manual) {
                setStatus("✅ তুমি latest version-এই আছো (v" + currentVersion() + ")।");
            }
        }).start();
    }
    private void downloadAndInstall(final String apkUrl) {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            setStatus("আগে Golpo Studio-কে install-এর অনুমতি দাও — সেটিংস খুলে দিচ্ছি, Allow করে ফিরে এসে আবার আপডেট চেক চাপো।");
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception e) { setStatus("সেটিংস খোলা যায়নি: " + e.getMessage()); }
            return;
        }
        setStatus("⬇️ আপডেট download হচ্ছে…");
        new Thread(() -> {
            try {
                File out = new File(getCacheDir(), "update.apk");
                HttpURLConnection c = (HttpURLConnection) new URL(apkUrl).openConnection();
                c.setConnectTimeout(20000); c.setReadTimeout(60000);
                c.setRequestProperty("User-Agent", Updater.USER_AGENT);
                c.setInstanceFollowRedirects(true);
                long total = c.getContentLengthLong(); long done = 0; int lastPct = -1;
                try (InputStream in = c.getInputStream(); OutputStream os = new FileOutputStream(out)) {
                    byte[] buf = new byte[16384]; int n;
                    while ((n = in.read(buf)) > 0) {
                        os.write(buf, 0, n); done += n;
                        if (total > 0) {
                            int pct = (int) (done * 100 / total);
                            if (pct != lastPct && pct % 5 == 0) { lastPct = pct; setStatus("⬇️ আপডেট download হচ্ছে… " + pct + "%"); }
                        }
                    }
                }
                setStatus("📦 Download শেষ, install শুরু হচ্ছে…");
                installApk(out);
            } catch (Exception e) { setStatus("❌ আপডেট download হয়নি: " + e.getMessage()); }
        }).start();
    }
    private void installApk(File apk) throws Exception {
        PackageInstaller installer = getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(getPackageName());
        int sessionId = installer.createSession(params);
        try (PackageInstaller.Session session = installer.openSession(sessionId)) {
            try (OutputStream os = session.openWrite("golpo_update", 0, apk.length());
                 InputStream in = new FileInputStream(apk)) {
                byte[] buf = new byte[16384]; int n;
                while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
                session.fsync(os);
            }
            Intent intent = new Intent(this, MainActivity.class);
            intent.setAction("com.sifat.golpostudio.INSTALL_RESULT");
            PendingIntent pi = PendingIntent.getActivity(this, sessionId, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
            session.commit(pi.getIntentSender());
        }
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }
    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.setMargins(6, 6, 6, 6);
        return p;
    }
    private TextView tv(String s, int sp, int col, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(col);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    private Button btn(String s, View.OnClickListener l) {
        Button b = pillBtn(s, false);
        if (l != null) b.setOnClickListener(l);
        return b;
    }
    private void refreshSceneBtns() { refreshPickers(); }
    private void setStatus(String s) { handler.post(() -> status.setText(s)); }

    private void prepare() {
        curLines = Model.parse(scriptBox.getText().toString());
        if (clip != null && !clip.frames.isEmpty()) { // v1.1 ready clip in timeline
            Model.Line cl = new Model.Line(Model.CharType.RAFI, "🎬 Ready clip");
            cl.clip = true; cl.fixedDur = clip.trimDur;
            int at = Math.max(0, Math.min(curLines.size(), clip.atLine));
            cl.scene = at > 0 ? curLines.get(at - 1).scene : 0;
            curLines.add(at, cl);
        }
        curDurs = Model.durations(curLines, pcm != null ? pcm.duration : 0);
        curTotal = Model.total(curDurs);
    }
    private float clipStartSec() {
        float acc = 0;
        if (curLines != null && curDurs != null)
            for (int i = 0; i < curLines.size(); i++) {
                if (curLines.get(i).clip) return acc;
                acc += curDurs[i];
            }
        return -1;
    }
    private void updatePreview(float t) {
        prepare();
        preview.setState(curLines, curDurs, t, pcm != null ? pcm.envelope : null, scene, fontRegular, fontBold);
        preview.setClip(clip);
    }

    // ---- record / import ----
    private void toggleRecord(Button recBtn) {
        if (recording) {
            try { recorder.stop(); } catch (Exception ignored) {}
            recorder.release(); recorder = null; recording = false;
            recBtn.setText("🎙 Record");
            loadAudio(recFile, "Record করা voice");
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 7);
            setStatus("Microphone permission দাও, তারপর আবার Record চাপো।");
            return;
        }
        try {
            recFile = new File(getCacheDir(), "voice.m4a");
            recorder = new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioSamplingRate(44100);
            recorder.setOutputFile(recFile.getAbsolutePath());
            recorder.prepare(); recorder.start();
            recording = true;
            recBtn.setText("⏹ Stop");
            setStatus("🔴 Recording… script-এর সংলাপগুলো পরপর বলো, শেষে Stop চাপো।");
        } catch (Exception e) { setStatus("Record শুরু হলো না: " + e.getMessage()); }
    }

    private void importClip() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("video/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i, 43);
    }
    private void showClipDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(14), dp(22), dp(6));
        TextView info = tv("", 15, TXT, false); box.addView(info);
        SeekBar startBar = new SeekBar(this);
        startBar.setMax(Math.max(1, (int) (clip.duration * 10)));
        startBar.setProgress((int) (clip.trimStart * 10));
        box.addView(tv("Trim শুরু (sec)", 13, SUB, false)); box.addView(startBar);
        SeekBar durBar = new SeekBar(this);
        durBar.setMax(150); durBar.setProgress((int) (clip.trimDur * 10));
        box.addView(tv("Clip কত sec চলবে (সর্বোচ্চ 15)", 13, SUB, false)); box.addView(durBar);
        SeekBar lineBar = new SeekBar(this);
        int maxLine = Math.max(1, Model.parse(scriptBox.getText().toString()).size());
        lineBar.setMax(maxLine); lineBar.setProgress(Math.min(clip.atLine, maxLine));
        box.addView(tv("কোন লাইনের আগে বসবে", 13, SUB, false)); box.addView(lineBar);
        Runnable upd = () -> info.setText(String.format(
                "Clip %.1f sec • শুরু %.1f sec থেকে %.1f sec • লাইন %d-এর আগে",
                clip.duration, startBar.getProgress() / 10f,
                Math.max(0.5f, durBar.getProgress() / 10f), lineBar.getProgress() + 1));
        SeekBar.OnSeekBarChangeListener l = new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int pr, boolean u) { upd.run(); }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        };
        startBar.setOnSeekBarChangeListener(l); durBar.setOnSeekBarChangeListener(l);
        lineBar.setOnSeekBarChangeListener(l); upd.run();
        new AlertDialog.Builder(this).setTitle("✂️ Ready Clip Trim")
                .setView(box)
                .setPositiveButton("ঠিক আছে", (d, w) -> {
                    clip.trimStart = startBar.getProgress() / 10f;
                    clip.trimDur = Math.max(0.5f, durBar.getProgress() / 10f);
                    clip.atLine = lineBar.getProgress();
                    reloadClip();
                })
                .setNegativeButton("বাদ", null).show();
    }
    private void reloadClip() {
        setStatus("🎬 Clip প্রসেস হচ্ছে…");
        new Thread(() -> {
            try {
                ClipUtil.load(clip);
                handler.post(() -> {
                    if (clipStatus != null) clipStatus.setText(String.format(
                            "🎬 Clip ready: %.1f sec, লাইন %d-এর আগে বসবে।",
                            clip.trimDur, clip.atLine + 1));
                    setStatus("✅ Ready clip timeline-এ বসেছে।");
                    updatePreview(0);
                });
            } catch (Exception e) { setStatus("❌ Clip হলো না: " + e.getMessage()); }
        }).start();
    }
    private void importAudio() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("audio/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i, 42);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == 77) {
            loadCustomCharacters(); refreshCharChips();
            if (res == RESULT_OK && data != null && data.hasExtra("character_name")) {
                String nm = data.getStringExtra("character_name");
                String cur = scriptBox.getText().toString();
                scriptBox.setText(cur + (cur.endsWith("\n") || cur.isEmpty() ? "" : "\n")
                        + nm + ": তোমার সংলাপ লেখো।");
                setStatus("🎨 " + nm + " script-এ যোগ হয়েছে — সংলাপ বদলে নাও।");
            }
            updatePreview(0);
            return;
        }
        super.onActivityResult(req, res, data);
        if (req == 43 && res == RESULT_OK && data != null && data.getData() != null) {
            new Thread(() -> {
                try {
                    File f = new File(getCacheDir(), "ready_clip.mp4");
                    try (InputStream in = getContentResolver().openInputStream(data.getData());
                         OutputStream out = new FileOutputStream(f)) {
                        byte[] buf = new byte[16384]; int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    }
                    ClipUtil.Clip c = new ClipUtil.Clip();
                    c.file = f; c.duration = ClipUtil.probeDuration(f);
                    c.trimStart = 0; c.trimDur = Math.min(3f, Math.max(0.5f, c.duration));
                    c.atLine = 1;
                    handler.post(() -> { clip = c; reloadClip(); showClipDialog(); });
                } catch (Exception e) { setStatus("Clip পড়া গেল না: " + e.getMessage()); }
            }).start();
            return;
        }
        if (req == 42 && res == RESULT_OK && data != null && data.getData() != null) {
            new Thread(() -> {
                try {
                    File f = new File(getCacheDir(), "imported_audio");
                    try (InputStream in = getContentResolver().openInputStream(data.getData());
                         OutputStream out = new FileOutputStream(f)) {
                        byte[] buf = new byte[8192]; int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    }
                    handler.post(() -> loadAudio(f, "Import করা audio"));
                } catch (Exception e) { setStatus("Audio পড়া গেল না: " + e.getMessage()); }
            }).start();
        }
    }

    private void loadAudio(File f, String label) {
        setStatus(label + " প্রসেস হচ্ছে…");
        new Thread(() -> {
            try {
                AudioUtil.Pcm p = AudioUtil.decode(f);
                handler.post(() -> {
                    pcm = p; audioFile = f;
                    setStatus("✅ " + label + " ready (" + String.format("%.1f", p.duration)
                            + " sec)। যে বলবে শুধু তার মুখ নড়বে।");
                    updatePreview(0);
                });
            } catch (Exception e) { setStatus("Audio decode হলো না: " + e.getMessage()); }
        }).start();
    }

    // ---- preview ----
    private void togglePlay() {
        if (playing) { stopPlay(); return; }
        prepare();
        playing = true;
        playStart = System.currentTimeMillis();
        try { // v1.1 preview plays voice + SFX + clip audio mixed, ducked
            float cs = clipStartSec();
            AudioUtil.Pcm mixed = SfxEngine.mix(curLines, curDurs, curTotal, pcm, sfxMode,
                    clip != null ? clip.audio : null, cs, clip != null && cs >= 0 ? clip.trimDur : 0);
            File wav = new File(getCacheDir(), "preview_mix.wav");
            SfxEngine.writeWav(mixed, wav);
            player = new MediaPlayer();
            player.setDataSource(wav.getAbsolutePath());
            player.prepare(); player.start();
        } catch (Exception ignored) { player = null; }
        handler.post(tick);
    }
    private void stopPlay() {
        playing = false;
        handler.removeCallbacks(tick);
        if (player != null) { try { player.stop(); } catch (Exception ignored) {} player.release(); player = null; }
        updatePreview(0);
    }
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!playing) return;
            float t = player != null ? player.getCurrentPosition() / 1000f
                    : (System.currentTimeMillis() - playStart) / 1000f;
            if (t >= curTotal) { stopPlay(); return; }
            preview.setState(curLines, curDurs, t, pcm != null ? pcm.envelope : null, scene, fontRegular, fontBold);
        preview.setClip(clip);
            handler.postDelayed(this, 33);
        }
    };

    // ---- export ----
    private void exportVideo() {
        if (playing) stopPlay();
        prepare();
        setStatus("🎞 Export শুরু… ফোনেই বানানো হচ্ছে, একটু অপেক্ষা করো।");
        final List<Model.Line> lines = curLines;
        final float[] durs = curDurs; final float total = curTotal;
        final int sc = scene; final AudioUtil.Pcm p = pcm;
        final int fmt = format; final Typeface fr = fontRegular, fb = fontBold;
        final String sm = sfxMode; final ClipUtil.Clip cl = clip;
        new Thread(() -> {
            try {
                File dir = getExternalFilesDir(Environment.DIRECTORY_MOVIES);
                if (dir == null) dir = getCacheDir();
                dir.mkdirs();
                File out = Exporter.export(dir, lines, durs, total,
                        p != null ? p.envelope : null, sc, p, fmt, fr, fb, sm, cl,
                        (pct, msg) -> setStatus("🎞 " + msg));
                String where = publishToGallery(out);
                setStatus("✅ Video ready (" + (fmt == 1 ? "16:9, 1280×720" : "9:16, 720×1280")
                        + ")! Gallery-র Movies/GolpoStudio-তে পাবে।\n" + where);
            } catch (Exception e) {
                setStatus("❌ Export হলো না: " + e.getMessage());
            }
        }).start();
    }

    private String publishToGallery(File f) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Video.Media.DISPLAY_NAME, f.getName());
                cv.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
                cv.put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/GolpoStudio");
                Uri uri = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cv);
                if (uri != null) {
                    try (InputStream in = new FileInputStream(f);
                         OutputStream out = getContentResolver().openOutputStream(uri)) {
                        byte[] buf = new byte[8192]; int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    }
                    return f.getName();
                }
            }
        } catch (Exception ignored) {}
        return f.getAbsolutePath();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleInstallResult(intent);
    }
    private void handleInstallResult(Intent intent) {
        if (intent == null || !"com.sifat.golpostudio.INSTALL_RESULT".equals(intent.getAction())) return;
        int st = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) startActivity(confirm);
        } else if (st == PackageInstaller.STATUS_SUCCESS) {
            setStatus("✅ আপডেট install হয়ে গেছে!");
        } else {
            setStatus("❌ Install হয়নি: " + intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
        }
    }

    @Override protected void onDestroy() {
        stopPlay();
        super.onDestroy();
    }

    // ---- preview view ----
    static class PreviewView extends View {
        private final Renderer renderer = new Renderer();
        private List<Model.Line> lines; private float[] durs; private float t;
        private float[] env; private int scene;
        PreviewView(Context c) { super(c); }
        void setClip(ClipUtil.Clip c) {
            renderer.clipFrames = c != null ? c.frames : null;
            renderer.clipFps = c != null ? c.fps : 8;
        }
        void setState(List<Model.Line> l, float[] d, float t, float[] e, int s,
                      Typeface fr, Typeface fb) {
            lines = l; durs = d; this.t = t; env = e; scene = s;
            renderer.fontRegular = fr; renderer.fontBold = fb; invalidate();
        }
        @Override protected void onDraw(Canvas cv) {
            super.onDraw(cv);
            if (lines != null) renderer.draw(cv, getWidth(), getHeight(), lines, durs, t, env, scene);
        }
    }
}
