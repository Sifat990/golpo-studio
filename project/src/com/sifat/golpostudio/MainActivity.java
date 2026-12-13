package com.sifat.golpostudio;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.graphics.*;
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
    private TextView charListLabel;
    private TextView status;
    private PreviewView preview;
    private int scene = 0;
    private Button[] sceneBtns = new Button[4];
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
        return Model.displayName(Model.CharType.DADU) + ": রাফি, আজ পুকুরপাড়ে যাবি নাকি?\n" +
        Model.displayName(Model.CharType.RAFI) + ": হ্যাঁ দাদু, মাছ ধরতে যাব!\n" +
        Model.displayName(Model.CharType.MA) + ": আগে পড়া শেষ কর, তারপর যাস।\n" +
        Model.displayName(Model.CharType.RAFI) + ": ঠিক আছে মা, এখনই পড়তে বসছি।\n" +
        Model.displayName(Model.CharType.DADU) + ": এই তো আমার লক্ষ্মী নাতি!";
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        loadCustomNames();
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(36, 36, 36, 36);
        root.setBackgroundColor(0xFF10231B);
        scroll.addView(root);

        TextView title = tv("🎬 গল্প Studio", 30, 0xFFFFD54F, true);
        root.addView(title);
        root.addView(tv("Script লেখো, voice দাও, video বানাও — সব ফোনেই, server লাগবে না।", 15, 0xFFC8E6C9, false));
        LinearLayout updRow = row();
        updRow.addView(tv("Version " + currentVersion(), 13, 0xFFA5D6A7, false), weight());
        updRow.addView(btn("🔄 আপডেট চেক", v -> checkForUpdate(true)), weight());
        root.addView(updRow);

        root.addView(tv("\n📝 Script (প্রতি লাইনে: নাম: সংলাপ)", 16, 0xFFFFFFFF, true));
        charListLabel = tv("", 13, 0xFFA5D6A7, false);
        root.addView(charListLabel);
        refreshCharLabel();
        root.addView(btn("✏️ Character-এর নাম বদলাও", v -> showRenameDialog()));
        scriptBox = new EditText(this);
        scriptBox.setText(sampleScript());
        scriptBox.setTextColor(0xFFFFFFFF);
        scriptBox.setHintTextColor(0xFF9E9E9E);
        scriptBox.setBackgroundColor(0xFF1B3A2A);
        scriptBox.setPadding(24, 24, 24, 24);
        scriptBox.setMinLines(5);
        scriptBox.setGravity(Gravity.TOP);
        root.addView(scriptBox);

        root.addView(tv("\n🏞 Scene বাছো", 16, 0xFFFFFFFF, true));
        LinearLayout sceneRow = row();
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            sceneBtns[i] = btn(Model.SCENES[i], v -> { scene = idx; refreshSceneBtns(); updatePreview(0); });
            sceneRow.addView(sceneBtns[i], weight());
        }
        root.addView(sceneRow);
        refreshSceneBtns();

        root.addView(tv("\n🎙 Voice (না দিলেও video হবে)", 16, 0xFFFFFFFF, true));
        LinearLayout voiceRow = row();
        Button recBtn = btn("🎙 Record", null);
        recBtn.setOnClickListener(v -> toggleRecord(recBtn));
        voiceRow.addView(recBtn, weight());
        voiceRow.addView(btn("📂 Audio Import", v -> importAudio()), weight());
        root.addView(voiceRow);

        preview = new PreviewView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(520));
        lp.topMargin = dp(16);
        root.addView(preview, lp);

        LinearLayout playRow = row();
        playRow.addView(btn("▶ Preview", v -> togglePlay()), weight());
        playRow.addView(btn("🎞 MP4 Export", v -> exportVideo()), weight());
        root.addView(playRow);

        status = tv("", 15, 0xFFFFECB3, false);
        status.setPadding(0, dp(12), 0, dp(30));
        root.addView(status);
        setContentView(scroll);
        prepare();
        updatePreview(0);
        checkForUpdate(false); // auto-update check on launch (silent unless newer)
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
    private void refreshCharLabel() {
        StringBuilder sb = new StringBuilder("Character: ");
        Model.CharType[] all = Model.CharType.values();
        for (int i = 0; i < all.length; i++) {
            if (i > 0) sb.append(" • ");
            sb.append(Model.displayName(all[i]));
        }
        charListLabel.setText(sb.toString());
    }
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
        catch (Exception e) { return "0.3"; }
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
                        .setMessage("গল্প Studio-র নতুন version এসেছে। এখনই download করে install করবে?")
                        .setPositiveButton("⬇️ আপডেট করো", (d, w) -> downloadAndInstall(latest[1]))
                        .setNegativeButton("পরে", null).show());
            } else if (manual) {
                setStatus("✅ তুমি latest version-এই আছো (v" + currentVersion() + ")।");
            }
        }).start();
    }
    private void downloadAndInstall(final String apkUrl) {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            setStatus("আগে গল্প Studio-কে install-এর অনুমতি দাও — সেটিংস খুলে দিচ্ছি, Allow করে ফিরে এসে আবার আপডেট চেক চাপো।");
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
        Button b = new Button(this);
        b.setText(s); b.setTextColor(0xFF10231B);
        b.setBackgroundColor(0xFFFFD54F);
        if (l != null) b.setOnClickListener(l);
        return b;
    }
    private void refreshSceneBtns() {
        for (int i = 0; i < 4; i++)
            sceneBtns[i].setBackgroundColor(i == scene ? 0xFF66BB6A : 0xFFFFD54F);
    }
    private void setStatus(String s) { handler.post(() -> status.setText(s)); }

    private void prepare() {
        curLines = Model.parse(scriptBox.getText().toString());
        curDurs = Model.durations(curLines, pcm != null ? pcm.duration : 0);
        curTotal = Model.total(curDurs);
    }
    private void updatePreview(float t) {
        prepare();
        preview.setState(curLines, curDurs, t, pcm != null ? pcm.envelope : null, scene);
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

    private void importAudio() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("audio/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i, 42);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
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
        if (audioFile != null) {
            try {
                player = new MediaPlayer();
                player.setDataSource(audioFile.getAbsolutePath());
                player.prepare(); player.start();
            } catch (Exception ignored) { player = null; }
        }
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
            preview.setState(curLines, curDurs, t, pcm != null ? pcm.envelope : null, scene);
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
        new Thread(() -> {
            try {
                File dir = getExternalFilesDir(Environment.DIRECTORY_MOVIES);
                if (dir == null) dir = getCacheDir();
                dir.mkdirs();
                File out = Exporter.export(dir, lines, durs, total,
                        p != null ? p.envelope : null, sc, p,
                        (pct, msg) -> setStatus("🎞 " + msg));
                String where = publishToGallery(out);
                setStatus("✅ Video ready! Gallery-র Movies/GolpoStudio-তে পাবে।\n" + where);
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
        PreviewView(Context c) { super(c); setBackgroundColor(0xFF000000); }
        void setState(List<Model.Line> l, float[] d, float t, float[] e, int s) {
            lines = l; durs = d; this.t = t; env = e; scene = s; invalidate();
        }
        @Override protected void onDraw(Canvas cv) {
            super.onDraw(cv);
            if (lines != null) renderer.draw(cv, getWidth(), getHeight(), lines, durs, t, env, scene);
        }
    }
}
