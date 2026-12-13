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
        // v1.1 age progression snapshot for THIS line (actorKey -> age years)
        public java.util.Map<String,Integer> ages = new java.util.HashMap<>();
        public int speakerAge = 25;
        public String timeLabel = "";      // e.g. "⏳ ২০ বছর পর" on a time-skip line
        public String giveActorKey = null; // who extends a hand giving money/item
        public String giveItem = "";       // money | gift | book | food | item
        public int scene = 0;              // v1.1 auto-detected scene for this line
        public String sfx = "";            // v1.1 auto sound effects (csv ids)
        public String ambience = "";       // v1.1 background sound for the scene
        public String gesture = "explain"; // v1.5 dialogue-matched hand gesture
        public String props = "";          // v1.5 story props on stage (csv ids, persist)
        public String holdItem = "";       // v1.5 item in speaker's hand (mug/book/food…)
        public boolean clip = false;       // v1.1 ready-clip segment (not a dialogue)
        public float fixedDur = 0;         // clip segment duration (sec)
        public Line(CharType s, String t) { speaker = s; text = t; }
        public Line(CharacterConfig c, String t) { speaker = CharType.RAFI; custom = c; text = t; }
        public String actorKey() { return custom != null ? "custom:" + custom.id() : "builtin:" + speaker.name(); }
        public String actorName() { return custom != null ? custom.name() : displayName(speaker); }
        public int actorColor() { return custom != null ? 0xFF2FBF71 : speaker.color; }
    }

    public static final String[] SCENES = {"গ্রাম", "ঘর", "পুকুরপাড়", "বাজার", "হাসপাতাল", "শহর", "ইতিহাস",
            "নদী", "বৃষ্টি", "রাত", "সন্ধ্যা", "বন", "পাহাড়", "সমুদ্র", "মাঠ", "রাস্তা", "স্কুল", "মসজিদ", "হাট"};
    public static final String[] SCENE_ICONS = {"🌳", "🏠", "🦆", "🛒", "🏥", "🏙", "🕌",
            "🏞", "🌧", "🌙", "🌇", "🌲", "⛰", "🌊", "🌾", "🛣", "🏫", "🕌", "🧺"};
    public static final int SC_VILLAGE=0, SC_HOME=1, SC_POND=2, SC_MARKET=3,
            SC_HOSPITAL=4, SC_CITY=5, SC_HISTORY=6, SC_RIVER=7, SC_RAIN=8, SC_NIGHT=9,
            SC_EVENING=10, SC_FOREST=11, SC_MOUNTAIN=12, SC_SEA=13, SC_FIELD=14,
            SC_ROAD=15, SC_SCHOOL=16, SC_MOSQUE=17, SC_HAAT=18;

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
        applyAgeProgression(out);
        applySceneAndSfx(out);
        applyGestureAndProps(out);
        return out;
    }

    // ---------- v1.1 age progression (like Cartoon Studio v5.3) ----------
    /** Base age of each built-in character before any time-skip. */
    public static int baseAge(CharType c) {
        switch (c) {
            case RAFI: return 10;   // class-five boy
            case RIYA: return 9;
            case DADU: return 70;   // already old
            case MA: return 35;
            case KRISHAK: return 40;
            default: return 35;     // DAKTAR
        }
    }
    public static String ageStage(int age) {
        if (age < 13) return "child";
        if (age < 20) return "teen";
        if (age < 55) return "adult";
        if (age < 65) return "mature";
        return "old";
    }
    private static String bnNum(int n) {
        String[] d = {"০","১","২","৩","৪","৫","৬","৭","৮","৯"};
        StringBuilder b = new StringBuilder();
        for (char ch : String.valueOf(n).toCharArray()) b.append(d[ch - '0']);
        return b.toString();
    }
    private static final String[][] BN_WORD_NUM = {
        {"একশো","100"},{"একশ","100"},{"নব্বই","90"},{"আশি","80"},{"সত্তর","70"},
        {"ষাট","60"},{"পঞ্চাশ","50"},{"চল্লিশ","40"},{"ত্রিশ","30"},{"বিশ","20"},
        {"উনিশ","19"},{"আঠারো","18"},{"সতেরো","17"},{"ষোলো","16"},{"পনেরো","15"},
        {"চৌদ্দ","14"},{"তেরো","13"},{"বারো","12"},{"এগারো","11"},{"দশ","10"},
        {"নয়","9"},{"আট","8"},{"সাত","7"},{"ছয়","6"},{"পাঁচ","5"},{"চার","4"},
        {"তিন","3"},{"দুই","2"},{"এক","1"}
    };
    /** Years in a Bengali time-skip phrase, or 0. Handles ২০ / 20 / বিশ বছর পর,
     *  অনেক বছর পর, কয়েক বছর পর, এক যুগ পর, বছর পেরোলে… */
    static int detectYears(String text) {
        String t = text;
        // Bengali digits -> ASCII
        StringBuilder nb = new StringBuilder();
        for (char ch : t.toCharArray())
            nb.append(ch >= '০' && ch <= '৯' ? (char) ('0' + ch - '০') : ch);
        t = nb.toString();
        if (t.contains("অনেক বছর")) return 20;
        if (t.contains("কয়েক বছর") || t.contains("কয়েক বছর")) return 5;
        if (t.contains("বছরখানেক")) return 1;
        if (t.contains("এক যুগ") || t.contains("যুগ পর") || t.contains("যুগ পরে")) return 12;
        boolean skipWord = t.contains("পর") || t.contains("পেরিয়ে") || t.contains("পেরোলে")
                || t.contains("পেরিয়ে গেল") || t.contains("কেটে গেল") || t.contains("বছর গেল");
        if (!t.contains("বছর") || !skipWord) return 0;
        // digits before বছর
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)\\s*বছর").matcher(t);
        if (m.find()) { try { return Integer.parseInt(m.group(1)); } catch (Exception ignored) {} }
        // Bengali word number before বছর
        for (String[] w : BN_WORD_NUM)
            if (t.contains(w[0] + " বছর")) return Integer.parseInt(w[1]);
        // "বছর পেরোলে / বছর পেরিয়ে গেল" with no number: a grown-up jump
        if (t.contains("পেরোলে") || t.contains("পেরিয়ে")) return 15;
        return 0;
    }
    private static boolean hasAny(String t, String... keys) {
        for (String k : keys) if (t.contains(k)) return true;
        return false;
    }
    /** Actor keys mentioned by name in the text (display or default name). */
    private static java.util.List<String> mentionedActors(String text) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (CharacterConfig cc : customCharacters)
            if (!cc.name().isEmpty() && text.contains(cc.name())) out.add("custom:" + cc.id());
        for (CharType c : CharType.values())
            if (text.contains(displayName(c)) || text.contains(c.bn)) out.add("builtin:" + c.name());
        return out;
    }
    /** Walk the script once: time-skips age EVERYONE (a child becomes an adult,
     *  an adult goes grey, the old stay old); explicit grown/old phrases age the
     *  mentioned character (or the speaker); giving money/item marks the giver
     *  so the renderer extends their hand. Snapshot stored on each line. */
    static void applyAgeProgression(List<Line> lines) {
        java.util.Map<String,Integer> ages = new java.util.HashMap<>();
        for (CharType c : CharType.values()) ages.put("builtin:" + c.name(), baseAge(c));
        for (CharacterConfig cc : customCharacters)
            ages.put("custom:" + cc.id(), Math.max(1, cc.getInt("age", 25)));
        for (Line line : lines) {
            if (line.custom != null && !ages.containsKey(line.actorKey()))
                ages.put(line.actorKey(), Math.max(1, line.custom.getInt("age", 25)));
            String t = line.text;
            int years = detectYears(t);
            if (years > 0) {
                for (java.util.Map.Entry<String,Integer> e : ages.entrySet())
                    e.setValue(Math.min(100, e.getValue() + years));
                line.timeLabel = "⏳ " + bnNum(years) + " বছর পর";
            }
            java.util.List<String> mentioned = mentionedActors(t);
            String target = mentioned.isEmpty() ? line.actorKey() : mentioned.get(0);
            if (hasAny(t, "বৃদ্ধ", "বুড়ো", "বুড়ি", "বার্ধক্য", "চুল পেকে", "চুল পাকল",
                    "চুল পাকে", "দাড়ি পেকে", "বয়স হয়ে গেছে")) {
                ages.put(target, Math.max(ages.containsKey(target) ? ages.get(target) : 25, 68));
                if (line.timeLabel.isEmpty()) line.timeLabel = "👴 বৃদ্ধ বয়স";
            } else if (hasAny(t, "বড় হয়ে", "বড় হলো", "বড় হয়ে ফিরে", "বড় হয়ে গেছে",
                    "যুবক হলো", "যুবতী হলো", "প্রাপ্তবয়স্ক", "বড় হয়ে ডাক্তার")) {
                ages.put(target, Math.max(ages.containsKey(target) ? ages.get(target) : 25, 25));
                if (line.timeLabel.isEmpty()) line.timeLabel = "🧑 বড় হয়ে গেছে";
            } else if (hasAny(t, "ছোটবেলায়", "শৈশবে", "তখন সে ছোট", "ছোট্ট বেলায়")) {
                ages.put(target, Math.min(ages.containsKey(target) ? ages.get(target) : 10, 10));
                if (line.timeLabel.isEmpty()) line.timeLabel = "🧒 ছোটবেলায়";
            }
            // giving money / item -> giver extends hand
            boolean giveVerb = hasAny(t, "দিল", "দিচ্ছে", "দিলেন", "দিলো", "দিলাম",
                    "দিচ্ছি", "হাতে দিল", "দান করল", "হাত বাড়িয়ে", "হাত বাড়ায়", "হাত বাড়াল");
            String item = t.contains("টাকা") || t.contains("পয়সা") ? "money"
                    : t.contains("উপহার") ? "gift"
                    : t.contains("বই") ? "book"
                    : hasAny(t, "খাবার", "ভাত", "রুটি") ? "food"
                    : hasAny(t, "জিনিস", "সাহায্য", "ওষুধ") ? "item" : "";
            if (giveVerb && (!item.isEmpty() || t.contains("হাত বাড়"))) {
                line.giveItem = item.isEmpty() ? "item" : item;
                if (hasAny(t, "দিলাম", "দিচ্ছি", "আমি দিল")) {
                    line.giveActorKey = line.actorKey();
                } else {
                    // first mentioned actor who is not the receiver ("নামকে")
                    String giver = line.actorKey();
                    for (String key : mentioned) {
                        String nm = null;
                        for (CharType c : CharType.values())
                            if (key.equals("builtin:" + c.name())) nm = displayName(c);
                        for (CharacterConfig cc : customCharacters)
                            if (key.equals("custom:" + cc.id())) nm = cc.name();
                        if (nm != null && !t.contains(nm + "কে")) { giver = key; break; }
                    }
                    line.giveActorKey = giver;
                }
            }
            line.ages = new java.util.HashMap<>(ages);
            Integer sa = ages.get(line.actorKey());
            line.speakerAge = sa != null ? sa : 25;
        }
    }

    // ---------- v1.1 auto scene + sound effects from script ----------
    /** Scene for one line from keywords, or -1 = keep previous scene.
     *  গল্প/voice থেকে নিজে নিজে: hospital/doctor, city, history/mosque,
     *  market, pond, home, village. Manual picker in the app can override. */
    static int detectScene(Line line) {
        String t = line.text;
        // v1.4 environment / আবহাওয়া first — weather & time of day win
        if (hasAny(t,"বৃষ্টি","বর্ষা","ঝুম বৃষ্টি","মেঘ ডাক","বজ্রপাত","ভিজে গেল","ছাতা"))
            return SC_RAIN;
        if (hasAny(t,"রাত হলো","রাতের","গভীর রাত","মাঝরাত","চাঁদ উঠ","তারায়","অন্ধকার রাত","রাতে"))
            return SC_NIGHT;
        if (hasAny(t,"সন্ধ্যা","সূর্য ডুব","গোধূলি","মাগরিব","সূর্যাস্ত"))
            return SC_EVENING;
        if (hasAny(t,"হাসপাতাল","নার্স","রোগী","চিকিৎসা","অপারেশন","ওয়ার্ড","স্যালাইন",
                "অসুখ","জ্বর","ওষুধ খা","ডাক্তারের কাছে","ক্লিনিক")) return SC_HOSPITAL;
        if (line.speaker == CharType.DAKTAR && hasAny(t,"রোগ","ওষুধ","ব্যথা","সুস্থ","চিকিৎসা"))
            return SC_HOSPITAL;
        if (hasAny(t,"মসজিদে","মসজিদের","জুমার নামাজ","ঈদের নামাজ","ওজু করে","মুসল্লি"))
            return SC_MOSQUE;
        if (hasAny(t,"ইতিহাস","প্রাচীন","মুঘল","নবাব","দুর্গ","খলিফা","সাহাবি",
                "রাজপ্রাসাদ","রাজা","রানি","সুলতান","আজান","নামাজ")) return SC_HISTORY;
        if (hasAny(t,"সমুদ্র","সৈকত","সমুদ্রের ঢেউ","জাহাজ","বাতিঘর","কক্সবাজার"))
            return SC_SEA;
        if (hasAny(t,"নদী","নদীর পাড়","নৌকা","মাঝি","ঘাটে","স্রোত","পারাপার","জেলে"))
            return SC_RIVER;
        if (hasAny(t,"পাহাড়","পর্বত","ঝরনা","চূড়া","বরফের পাহাড়"))
            return SC_MOUNTAIN;
        if (hasAny(t,"বনে","জঙ্গল","বনের ভিতর","গভীর বন","হরিণ","বাঘের"))
            return SC_FOREST;
        if (hasAny(t,"স্কুলে","স্কুলের","ক্লাসে","পরীক্ষা","ছাত্র","শিক্ষক বললেন","বই খাতা"))
            return SC_SCHOOL;
        if (hasAny(t,"হাটে","সাপ্তাহিক হাট","হাট বাজার","গরুর হাট"))
            return SC_HAAT;
        if (hasAny(t,"শহর","ঢাকা","ট্রাফিক","বাস স্ট্যান্ড","অফিস","বিল্ডিং","রাস্তায় জ্যাম","জ্যামে"))
            return SC_CITY;
        if (hasAny(t,"রাস্তায়","রাস্তা দিয়ে","পথে হাঁট","মোড়ে","ব্রিজ","সড়ক","রিকশায়","রিকশা"))
            return SC_ROAD;
        if (hasAny(t,"বাজার","দোকান","কিনতে","বিক্রি","মুদি")) return SC_MARKET;
        if (hasAny(t,"ধানক্ষেত","ক্ষেতে","মাঠে","ফসল","ধান কাট","সবুজ মাঠ","কৃষক"))
            return SC_FIELD;
        if (hasAny(t,"পুকুর","মাছ ধর","সাঁতার","হাঁস","জাল ফেল")) return SC_POND;
        if (hasAny(t,"ঘরে","বাড়িতে","রান্নাঘর","বিছানা","ঘুম থেকে","ভাত খা","রান্না"))
            return SC_HOME;
        if (hasAny(t,"গ্রাম","গাছতলা","গ্রামের")) return SC_VILLAGE;
        return -1;
    }
    static String ambienceFor(int scene) {
        switch (scene) {
            case SC_POND: return "water";
            case SC_MARKET: return "market";
            case SC_HOSPITAL: return "hospital";
            case SC_CITY: return "traffic";
            case SC_HOME: return "";
            case SC_HISTORY: return "birds";
            case SC_RIVER: case SC_SEA: return "water";
            case SC_RAIN: return "rain";
            case SC_NIGHT: return "";
            case SC_EVENING: case SC_FOREST: case SC_MOUNTAIN:
            case SC_FIELD: case SC_MOSQUE: return "birds";
            case SC_HAAT: return "market";
            case SC_ROAD: return "traffic";
            case SC_SCHOOL: return "birds";
            default: return "birds";
        }
    }
    /** One-shot SFX ids triggered by script keywords on this line. */
    static String detectSfx(String t) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (hasAny(t,"বৃষ্টি","বর্ষা")) out.add("rain");
        if (hasAny(t,"বজ্র","বাজ পড়")) out.add("thunder");
        if (hasAny(t,"পাখি","কিচিরমিচির","ভোর হলো","সকাল হলো")) out.add("birds");
        if (hasAny(t,"দরজা")) out.add("door");
        if (hasAny(t,"ঘণ্টা","স্কুলের ঘণ্টা","আজান")) out.add("bell");
        if (hasAny(t,"হাহা","হাসি","হাসল","হেসে")) out.add("laugh");
        if (hasAny(t,"কান্না","কাঁদ","কেঁদে")) out.add("cry");
        if (hasAny(t,"হাঁট","দৌড়","ফিরলাম","ফিরে এল","যাচ্ছি","এসে গেছি")) out.add("footsteps");
        if (hasAny(t,"টাকা","পয়সা")) out.add("coin");
        if (hasAny(t,"পুকুরে ঝাঁপ","সাঁতার","মাছ ধর","জাল ফেল","পানিতে পড়")) out.add("splash");
        if (hasAny(t,"কুকুর")) out.add("dog");
        if (hasAny(t,"বিড়াল")) out.add("cat");
        if (hasAny(t,"গাড়ি","বাসে","হর্ন")) out.add("horn");
        StringBuilder b = new StringBuilder();
        for (String id : out) { if (b.length() > 0) b.append(","); b.append(id); }
        return b.toString();
    }
    static void applySceneAndSfx(List<Line> lines) {
        int cur = SC_VILLAGE;
        for (Line line : lines) {
            int sc = detectScene(line);
            if (sc >= 0) cur = sc;
            line.scene = cur;
            line.ambience = ambienceFor(cur);
            line.sfx = detectSfx(line.text);
        }
    }


    // ---------- v1.5 dialogue gestures + story props ----------
    /** Props named in the story appear on stage and STAY there (continuity):
     *  গাছের কথা বললে চারা গাছ সামনে থাকবে, পানি দিলে বালতি/মগ আসবে.
     *  A scene change clears old props (a sapling does not follow to hospital). */
    static java.util.List<String> detectProps(String t) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (hasAny(t,"চারা","গাছটা","গাছে পানি","গাছ শুক","গাছের যত্ন","গাছ লাগা","ছোট গাছ")) out.add("sapling");
        else if (hasAny(t,"বড় গাছ","আম গাছ","কাঁঠাল গাছ","গাছতলা")) out.add("tree");
        if (hasAny(t,"ফুলের টব","টবটা","টব ভেঙ","টবে")) out.add("pot");
        if (hasAny(t,"বালতি")) out.add("bucket");
        if (hasAny(t,"মগ","জগ","কলসি","পানির পাত্র")) out.add("mug");
        // watering a plant implies the tools even if only পানি is said
        if (hasAny(t,"পানি দি","পানি দে","পানি দিল","পানি দেব","পানি ঢাল","পানি দিচ্ছি","পানি দাও")
                && (out.contains("sapling") || out.contains("pot") || hasAny(t,"গাছ","চারা","টব"))) {
            if (!out.contains("bucket")) out.add("bucket");
            if (!out.contains("mug")) out.add("mug");
        }
        if (hasAny(t,"বইটা","বই পড়","বই খুল","পড়তে বস","খাতা")) out.add("book");
        if (hasAny(t,"টাকা","পয়সা")) out.add("money");
        if (hasAny(t,"খাবার","ভাতের থালা","থালা","রুটি","আম খা","ফল খা")) out.add("food");
        if (hasAny(t,"ফুলটা","ফুল দিল","গোলাপ")) out.add("flower");
        if (hasAny(t,"বল খেল","ফুটবল","ক্রিকেট বল","বলটা")) out.add("ball");
        if (hasAny(t,"ছাতা")) out.add("umbrella");
        if (hasAny(t,"ব্যাগ","ঝুলি")) out.add("bag");
        if (hasAny(t,"মোবাইল","ফোনে","ফোনটা")) out.add("phone");
        if (hasAny(t,"চেয়ারে বস","চেয়ারটা")) out.add("chair");
        if (hasAny(t,"সাইকেল")) out.add("bicycle");
        if (hasAny(t,"হারিকেন","বাতি জ্বাল","প্রদীপ")) out.add("lamp");
        return out;
    }
    /** Gesture that matches WHAT is being said, not random arm waving. */
    static String detectGesture(Line line) {
        String t = line.text;
        if (!line.giveItem.isEmpty()) return "giving";
        if (hasAny(t,"পানি দিচ্ছি","পানি দিলাম","পানি ঢালছি","পানি দেব","এখনই পানি")
                && hasAny(t,"গাছ","চারা","টব","পানি")) return "watering";
        if (hasAny(t,"দোয়া কর","দোয়া কর","হাত তুলে দোয়া","আল্লাহর কাছে","মোনাজাত")) return "praying";
        if (hasAny(t,"বই পড়ছি","পড়ছি","পড়তে","বই খুল")) return "reading";
        if (hasAny(t,"খাচ্ছি","খেয়ে নিই","ভাত খা","খাবার খা")) return "eating";
        if (hasAny(t,"ফোনে কথা","মোবাইলে কথা","কল কর")) return "phone";
        if (hasAny(t,"আসসালামু","সালাম দিল","হ্যালো","এই যে আমি")) return "wave";
        if (hasAny(t,"হাহা","খুব খুশি","দারুণ","অভিনন্দন","সাব্বাশ")) return "clap";
        if (hasAny(t,"ভয় পা","ভয় লাগ","ওরে বাবা","আশ্চর্য","অবাক","কী হলো!","কি হলো!")) return "surprised";
        if (hasAny(t,"ভাবছি","চিন্তা কর","কী করি","কি করি","হুম")) return "thinking";
        if (hasAny(t,"কথা দিলাম","প্রতিদিন যত্ন নেব","যত্ন নেব","আর ভুল হবে না","শপথ","ঠিক আছে দাদু","ঠিক আছে মা","ঠিক আছে বাবা")) return "promise";
        if (hasAny(t,"কেন","ভুলে গেছ","ভুল কর","করলি না","দিলি না","করিস না","রাগ","বকা","শোনো বলছি")) return "scold";
        if (hasAny(t,"দেখো","দেখ","ওই যে","ওখানে","এই যে","এদিকে","গাছটা","ওটা","সেটা দেখ")) return "point";
        if (t.contains("?") || t.contains("？") || hasAny(t,"নাকি","কীভাবে","কিভাবে","কখন","কোথায়","কোথায়")) return "question";
        if (hasAny(t,"মনে রাখ","শোন","জানিস","যত্ন পেলেই","ভালোবাসা","শেখ","বুঝলি","সত্যি কথা")) return "teach";
        return "explain";
    }
    static void applyGestureAndProps(List<Line> lines) {
        java.util.List<String> stage = new java.util.ArrayList<>();
        int prevScene = -1;
        for (Line line : lines) {
            if (line.scene != prevScene) { stage.clear(); prevScene = line.scene; }
            for (String prop : detectProps(line.text))
                if (!stage.contains(prop)) stage.add(prop);
            // keep the stage readable: newest 4 props
            while (stage.size() > 4) stage.remove(0);
            StringBuilder b = new StringBuilder();
            for (String prop : stage) { if (b.length() > 0) b.append(","); b.append(prop); }
            line.props = b.toString();
            line.gesture = detectGesture(line);
            line.holdItem = line.gesture.equals("watering") ? "mug"
                    : line.gesture.equals("reading") ? "book"
                    : line.gesture.equals("eating") ? "food"
                    : line.gesture.equals("phone") ? "phone" : "";
        }
    }

    /** Line durations: proportional to text length, scaled to total (audio) or estimated. */
    public static float[] durations(List<Line> lines, float totalSec) {
        float[] d = new float[lines.size()];
        float sum = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).clip && lines.get(i).fixedDur > 0) { d[i] = lines.get(i).fixedDur; continue; }
            d[i] = Math.max(1.6f, lines.get(i).text.length() * 0.085f);
            sum += d[i];
        }
        if (totalSec > 0 && sum > 0) { // voice scales dialogue only, clip keeps its length
            float k = totalSec / sum;
            for (int i = 0; i < d.length; i++) if (!lines.get(i).clip) d[i] *= k;
        }
        return d;
    }

    public static float total(float[] d) { float s = 0; for (float v : d) s += v; return s; }
}
