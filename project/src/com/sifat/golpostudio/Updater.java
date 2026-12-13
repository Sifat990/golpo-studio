package com.sifat.golpostudio;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;

/**
 * GitHub in-app auto-update — the ONLY network code in Golpo Studio.
 * Checks Sifat's own repo (Sifat990/golpo-studio) on launch:
 *   1. jsDelivr CDN mirror of version.json
 *   2. raw.githubusercontent.com version.json
 *   3. api.github.com latest release
 * Story/script/voice/video code makes NO network calls.
 * Blocking — background thread only. lastError: short Bengali reason.
 */
public final class Updater {

    private Updater() { }

    static final String JSDELIVR_URL =
            "https://cdn.jsdelivr.net/gh/Sifat990/golpo-studio@main/version.json";
    static final String RAW_URL =
            "https://raw.githubusercontent.com/Sifat990/golpo-studio/main/version.json";
    static final String API_URL =
            "https://api.github.com/repos/Sifat990/golpo-studio/releases/latest";
    static final String USER_AGENT = "GolpoStudio-Android/0.4 (com.sifat.golpostudio)";
    static final String RELEASES_PAGE = "github.com/Sifat990/golpo-studio/releases";


    /**
     * Why the most recent fetchLatest() failed, in short Bengali plus a
     * technical hint — e.g. "(code 403)", "(সময় শেষ — নেট ধীর)",
     * "(নেট নেই)". Null when the last check succeeded (or none ran).
     * Read by the Settings UI after a failed check.
     */
    public static volatile String lastError = null;

    /**
     * Ask for the latest release over the three routes, in order.
     *
     * @param ctx       used only for the offline pre-check (may be null,
     *                  which skips the check)
     * @param connectMs per-route connect timeout
     * @param readMs    per-route read timeout
     * @param retryOnce true (Settings/manual check): if every route
     *                  fails, wait 2s and run one full second pass
     * @return {versionWithoutV, apkUrl} or null on failure, with
     *         {@link #lastError} saying why.
     */
    public static String[] fetchLatest(Context ctx, int connectMs, int readMs,
                                       boolean retryOnce) {
        lastError = null;
        if (ctx != null && !isOnline(ctx)) {
            lastError = "(নেট নেই)";
            return null;
        }
        String[] r = fetchPass(connectMs, readMs);
        if (r == null && retryOnce) {
            try { Thread.sleep(2000); } catch (InterruptedException ignored) { }
            r = fetchPass(connectMs, readMs);
        }
        if (r != null) lastError = null;
        return r;
    }

    /** One pass over the three routes; returns the HIGHEST version any
     *  route reports (a stale CDN cache must not hide a newer release),
     *  or null if all fail. */
    private static String[] fetchPass(int connectMs, int readMs) {
        String[] best = fetchVersionJson(JSDELIVR_URL, connectMs, readMs);
        String[] r = fetchVersionJson(RAW_URL, connectMs, readMs);
        if (r != null && (best == null || isNewerVersion(r[0], best[0]))) best = r;
        r = fetchApiLatest(connectMs, readMs);
        if (r != null && (best == null || isNewerVersion(r[0], best[0]))) best = r;
        return best;
    }

    /** Routes 1+2: a version.json of the form {"version":"X","apk":"url"}. */
    private static String[] fetchVersionJson(String url, int connectMs, int readMs) {
        String json = httpGet(url, connectMs, readMs, false);
        if (json == null) return null;
        String ver = jsonString(json, "version");
        String apk = jsonString(json, "apk");
        if (ver != null && apk != null) return new String[]{ver, apk};
        lastError = "(ডেটা মেলেনি)";
        return null;
    }

    /** Route 3: the GitHub releases API (tag_name + .apk download URL). */
    private static String[] fetchApiLatest(int connectMs, int readMs) {
        String json = httpGet(API_URL, connectMs, readMs, true);
        if (json == null) return null;
        String tag = jsonString(json, "tag_name");
        String apk = apkDownloadUrl(json);
        if (tag != null && apk != null) {
            if (tag.startsWith("v") || tag.startsWith("V")) tag = tag.substring(1);
            return new String[]{tag, apk};
        }
        lastError = "(ডেটা মেলেনি)";
        return null;
    }

    /**
     * One GET with the shared User-Agent. Returns the body on HTTP 200,
     * otherwise null and records the reason in {@link #lastError}.
     */
    private static String httpGet(String url, int connectMs, int readMs,
                                  boolean githubApi) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(connectMs);
            c.setReadTimeout(readMs);
            c.setRequestProperty("User-Agent", USER_AGENT);
            if (githubApi) c.setRequestProperty("Accept", "application/vnd.github+json");
            int code = c.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                lastError = "(code " + code + ")";
                return null;
            }
            return readAll(c.getInputStream());
        } catch (SocketTimeoutException e) {
            lastError = "(সময় শেষ — নেট ধীর)";
            return null;
        } catch (UnknownHostException e) {
            lastError = "(সার্ভার মিলছে না)";
            return null;
        } catch (Exception e) {
            lastError = "(যোগাযোগ হয়নি)";
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    /** True when the device reports a network with internet capability. */
    private static boolean isOnline(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true; // can't tell — let the routes try
            if (Build.VERSION.SDK_INT >= 23) {
                Network net = cm.getActiveNetwork();
                if (net == null) return false;
                NetworkCapabilities caps = cm.getNetworkCapabilities(net);
                return caps != null
                        && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
            }
            NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected();
        } catch (Exception e) {
            return true; // a failed check must not block a real attempt
        }
    }

    /** "0.3" vs "0.2": dotted numbers compared segment by segment. */
    public static boolean isNewerVersion(String latest, String current) {
        int[] a = versionParts(latest), b = versionParts(current);
        int n = Math.max(a.length, b.length);
        for (int i = 0; i < n; i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < b.length ? b[i] : 0;
            if (x != y) return x > y;
        }
        return false;
    }

    private static int[] versionParts(String v) {
        if (v == null) return new int[0];
        v = v.trim();
        if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        String[] segs = v.split("\\.");
        int[] out = new int[segs.length];
        for (int i = 0; i < segs.length; i++) {
            int val = 0;
            for (int j = 0; j < segs[i].length(); j++) {
                char ch = segs[i].charAt(j);
                if (ch < '0' || ch > '9') break;
                val = val * 10 + (ch - '0');
            }
            out[i] = val;
        }
        return out;
    }

    /** Value of a simple "key": "value" string field in the JSON, or null. */
    public static String jsonString(String json, String key) {
        if (json == null) return null;
        String pat = "\"" + key + "\"";
        int i = json.indexOf(pat);
        if (i < 0) return null;
        int colon = json.indexOf(':', i + pat.length());
        if (colon < 0) return null;
        int start = json.indexOf('"', colon);
        if (start < 0) return null;
        StringBuilder sb = new StringBuilder();
        for (int p = start + 1; p < json.length(); p++) {
            char ch = json.charAt(p);
            if (ch == '\\' && p + 1 < json.length()) { sb.append(json.charAt(++p)); continue; }
            if (ch == '"') return sb.toString();
            sb.append(ch);
        }
        return null;
    }

    /** The first browser_download_url in the release JSON that points at an .apk asset. */
    public static String apkDownloadUrl(String json) {
        if (json == null) return null;
        String pat = "\"browser_download_url\"";
        int idx = 0;
        while (true) {
            int i = json.indexOf(pat, idx);
            if (i < 0) return null;
            int colon = json.indexOf(':', i + pat.length());
            if (colon < 0) return null;
            int start = json.indexOf('"', colon);
            if (start < 0) return null;
            int end = json.indexOf('"', start + 1);
            if (end < 0) return null;
            String url = json.substring(start + 1, end);
            if (url.contains(".apk")) return url;
            idx = end;
        }
    }

    public static String readAll(InputStream in) throws Exception {
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();
        return sb.toString();
    }
}
