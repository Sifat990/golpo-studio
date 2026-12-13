package com.sifat.golpostudio;

import java.util.ArrayList;
import java.util.List;

public class Model {
    public enum CharType {
        RAFI("রাফি", 0xFF0E9594),
        RIYA("রিয়া", 0xFFE5487C),
        DADU("দাদু", 0xFF8A6D3B),
        MA("মা", 0xFFB03A8C),
        KRISHAK("কৃষক", 0xFF4C9A2A),
        DAKTAR("ডাক্তার", 0xFF2B6CB0);
        public final String bn; public final int color;
        CharType(String bn, int color) { this.bn = bn; this.color = color; }
    }

    /** Custom character names (v0.3): anyone can rename any character.
     *  null/empty = default name. Loaded/saved by MainActivity (SharedPreferences). */
    public static final String[] customNames = new String[CharType.values().length];

    public static String displayName(CharType c) {
        String n = customNames[c.ordinal()];
        return (n != null && !n.trim().isEmpty()) ? n.trim() : c.bn;
    }

    public static void setCustomName(CharType c, String name) {
        customNames[c.ordinal()] = (name == null || name.trim().isEmpty()
                || name.trim().equals(c.bn)) ? null : name.trim();
    }

    /** v1.0 custom / pack characters usable in scripts by name. */
    public static final java.util.List<CharacterConfig> customCharacters = new java.util.ArrayList<>();

    public static class Line {
        public CharType speaker; public String text;
        public CharacterConfig custom; // non-null = Character Creator / pack character
        public Line(CharType s, String t) { speaker = s; text = t; }
        public Line(CharacterConfig c, String t) { speaker = CharType.RAFI; custom = c; text = t; }
        public String actorKey() { return custom != null ? "custom:" + custom.id() : "builtin:" + speaker.name(); }
        public String actorName() { return custom != null ? custom.name() : displayName(speaker); }
        public int actorColor() { return custom != null ? 0xFF2FBF71 : speaker.color; }
    }

    public static final String[] SCENES = {"গ্রাম", "ঘর", "পুকুরপাড়", "বাজার"};
    public static final String[] SCENE_ICONS = {"🌳", "🏠", "🦆", "🛒"};

    /** v0.4 video formats: index 0 = 9:16 Reels, 1 = 16:9 YouTube. */
    public static final String[] FORMATS = {"9:16 Reels", "16:9 YouTube"};
    public static final int[][] FORMAT_SIZE = {{720, 1280}, {1280, 720}};

    /** v0.4 bundled open Bengali fonts (all SIL OFL 1.1, licenses in assets/fonts).
     *  {display name, regular asset, bold asset or null = synthesise bold} */
    public static final String[][] FONTS = {
        {"Hind Siliguri", "fonts/HindSiliguri-Regular.ttf", "fonts/HindSiliguri-Bold.ttf"},
        {"Noto Sans Bengali", "fonts/NotoSansBengali.ttf", null},
        {"Baloo Da 2", "fonts/BalooDa2.ttf", null},
        {"Tiro Bangla", "fonts/TiroBangla-Regular.ttf", null},
        {"Noto Serif Bengali", "fonts/NotoSerifBengali.ttf", null},
    };

    public static List<Line> parse(String script) {
        List<Line> out = new ArrayList<>();
        CharType last = CharType.RAFI;
        for (String raw : script.split("\n")) {
            String s = raw.trim();
            if (s.isEmpty()) continue;
            CharType sp = null; String text = s; CharacterConfig customSp = null;
            int colon = Math.max(s.indexOf(':'), s.indexOf('ঃ'));
            if (colon > 0 && colon < 40) {
                String name = s.substring(0, colon).trim();
                for (CharacterConfig cc : customCharacters)
                    if (name.equals(cc.name())) customSp = cc;
                if (customSp == null)
                    for (CharType c : CharType.values())
                        if (name.equals(displayName(c)) || name.equals(c.bn)) sp = c;
                if (sp != null || customSp != null) text = s.substring(colon + 1).trim();
            }
            if (customSp == null) {
                for (CharacterConfig cc : customCharacters) {
                    if (s.startsWith(cc.name() + " বলল") || s.startsWith(cc.name() + " বললেন")) {
                        customSp = cc;
                        int comma = s.indexOf(',');
                        if (comma > 0) text = s.substring(comma + 1).trim();
                        break;
                    }
                }
            }
            if (sp == null) {
                for (CharType c : CharType.values()) {
                    if (s.startsWith(displayName(c) + " বলল") || s.startsWith(displayName(c) + " বললেন")
                            || s.startsWith(c.bn + " বলল") || s.startsWith(c.bn + " বললেন")) {
                        sp = c;
                        int comma = s.indexOf(',');
                        if (comma > 0) text = s.substring(comma + 1).trim();
                        break;
                    }
                }
            }
            if (customSp != null) {
                if (!text.isEmpty()) out.add(new Line(customSp, text));
                continue;
            }
            if (sp == null) sp = last;
            last = sp;
            if (!text.isEmpty()) out.add(new Line(sp, text));
        }
        if (out.isEmpty()) out.add(new Line(CharType.RAFI, "গল্প শুরু হোক।"));
        return out;
    }

    /** Line durations: proportional to text length, scaled to total (audio) or estimated. */
    public static float[] durations(List<Line> lines, float totalSec) {
        float[] d = new float[lines.size()];
        float sum = 0;
        for (int i = 0; i < lines.size(); i++) {
            d[i] = Math.max(1.6f, lines.get(i).text.length() * 0.085f);
            sum += d[i];
        }
        if (totalSec > 0 && sum > 0) {
            float k = totalSec / sum;
            for (int i = 0; i < d.length; i++) d[i] *= k;
        }
        return d;
    }

    public static float total(float[] d) { float s = 0; for (float v : d) s += v; return s; }
}
