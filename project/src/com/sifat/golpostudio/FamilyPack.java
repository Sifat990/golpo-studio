package com.sifat.golpostudio;

import java.util.*;

/** v1.4 যৌথ ফ্যামিলি + পেশা pack: 33 rigged characters matching the approved
 *  character_pack_family_v14 sheet (same names, outfits, colours, accessories),
 *  each with 4 clothing variants (clothing_variants_v14 style). Identity
 *  (face/skin/hair/accessories) never changes — only পোশাক changes. */
public class FamilyPack {

    // id, name, category, gender, age, height%, outfit, top, bottom, border,
    // skin, hairStyle, hairColor, flags(csv)
    private static final String[][] DATA = {
        {"fam-dada","দাদা","যৌথ ফ্যামিলি","Male","70","96","panjabi","#f5efe0","#e8e0cc","","#f2c29b","Short","#f5f5f5","tupi,beard:#f5f5f5,stick,old"},
        {"fam-dadi","দাদি","যৌথ ফ্যামিলি","Female","68","90","sari","#7b1fa2","#6a1b9a","#f2b705","#f6cfa8","Bun","#e0e0e0","old,glasses"},
        {"fam-nana","নানা","যৌথ ফ্যামিলি","Male","69","95","panjabi","#c8e6c9","#a5d6a7","","#e8b088","Short","#eeeeee","tupi,beard:#eeeeee,glasses,old"},
        {"fam-nani","নানি","যৌথ ফ্যামিলি","Female","66","89","sari","#00838f","#006064","#ffcc80","#f2c29b","Bun","#eceff1","old"},
        {"fam-baba","বাবা","যৌথ ফ্যামিলি","Male","42","100","shirt_long","#1565c0","#37474f","","#e8b088","Short","#1d1d1f","moustache:#212121"},
        {"fam-ma","মা","যৌথ ফ্যামিলি","Female","38","96","sari","#ad1457","#880e4f","#f2b705","#f6cfa8","Bun","#1d1d1f","tip,earring"},
        {"fam-chacha","চাচা","যৌথ ফ্যামিলি","Male","38","99","panjabi","#ef6c00","#fff3e0","","#d99a6c","Short","#1d1d1f","beard:#212121"},
        {"fam-chachi","চাচি","যৌথ ফ্যামিলি","Female","35","95","salwar","#26a69a","#00695c","","#f2c29b","Long","#1d1d1f","hijab:#80cbc4"},
        {"fam-mama","মামা","যৌথ ফ্যামিলি","Male","36","99","tshirt","#43a047","#283593","","#e8b088","Short","#1d1d1f",""},
        {"fam-mami","মামি","যৌথ ফ্যামিলি","Female","33","95","sari","#fb8c00","#e65100","#fff176","#f6cfa8","Long","#1d1d1f","earring"},
        {"fam-khala","খালা","যৌথ ফ্যামিলি","Female","34","96","salwar","#8e24aa","#4a148c","","#f2c29b","Long","#1d1d1f","earring"},
        {"fam-fufu","ফুফু","যৌথ ফ্যামিলি","Female","40","95","sari","#3949ab","#1a237e","#ff8a65","#e8b088","Bun","#1d1d1f",""},
        {"fam-bhai","ভাই","যৌথ ফ্যামিলি","Male","24","97","tshirt","#e53935","#263238","","#e8b088","Short","#1d1d1f",""},
        {"fam-bon","বোন","যৌথ ফ্যামিলি","Female","20","93","salwar","#ec407a","#ad1457","","#f6cfa8","Braid","#1d1d1f","flower"},
        {"fam-chhele","ছেলে","যৌথ ফ্যামিলি","Male","10","78","tshirt","#1e40d8","#1a237e","","#f2c29b","Short","#1d1d1f","child"},
        {"fam-meye","মেয়ে","যৌথ ফ্যামিলি","Female","9","76","frock","#f06292","#ec407a","","#f6cfa8","Braid","#1d1d1f","flower,child"},
        {"fam-shishu","শিশু","যৌথ ফ্যামিলি","Male","3","55","tshirt","#fdd835","#fb8c00","","#f6cfa8","Baby","#1d1d1f","child"},
        {"fam-kishor","কিশোর","যৌথ ফ্যামিলি","Male","16","89","shirt","#00acc1","#37474f","","#e8b088","Short","#1d1d1f",""},
        {"fam-kishori","কিশোরী","যৌথ ফ্যামিলি","Female","15","87","salwar","#7e57c2","#4527a0","","#f2c29b","Braid","#1d1d1f","flower"},
        {"fam-briddho","বৃদ্ধ","যৌথ ফ্যামিলি","Male","75","92","panjabi","#d7ccc8","#bcaaa4","","#d99a6c","Bald","#f5f5f5","beard:#f5f5f5,stick,old"},
        {"fam-briddha","বৃদ্ধা","যৌথ ফ্যামিলি","Female","73","87","sari","#90a4ae","#607d8b","#eceff1","#f2c29b","Bun","#f5f5f5","stick,old,glasses"},
        {"pro-krishak","কৃষক","পেশা","Male","40","97","shirt","#43a047","#558b2f","#ffffff","#d99a6c","Short","#1d1d1f","lower:lungi,hat:straw,gamcha:#e53935"},
        {"pro-daktar","ডাক্তার","পেশা","Male","35","100","coat","#ffffff","#37474f","","#f2c29b","Short","#1d1d1f","inner:#90caf9,glasses,stethoscope"},
        {"pro-shikkhok","শিক্ষক","পেশা","Male","45","99","shirt_long","#6d4c41","#263238","","#e8b088","Short","#1d1d1f","glasses,book:#1565c0,moustache:#212121"},
        {"pro-police","পুলিশ","পেশা","Male","32","100","uniform","#1a3a6b","#12294d","","#d99a6c","Short","#1d1d1f","hat:police:#1a3a6b,badge"},
        {"pro-dokandar","দোকানদার","পেশা","Male","44","97","panjabi","#00897b","#e0f2f1","","#e8b088","Short","#1d1d1f","apron:#ffecb3,beard:#212121"},
        {"pro-rickshaw","রিকশাওয়ালা","পেশা","Male","36","96","shirt","#fb8c00","#6a1b9a","#ffffff","#c98552","Short","#1d1d1f","lower:lungi,gamcha:#c62828"},
        {"pro-nurse","নার্স","পেশা","Female","28","95","salwar","#e3f2fd","#1565c0","","#f6cfa8","Bun","#1d1d1f","hat:nurse"},
        {"pro-imam","ইমাম","পেশা","Male","50","99","panjabi","#ffffff","#f5f5f5","","#f2c29b","Short","#1d1d1f","tupi,beard:#212121,vest:#004d40"},
        {"pro-jele","জেলে","পেশা","Male","38","96","shirt","#0288d1","#01579b","#ffffff","#c98552","Short","#1d1d1f","lower:lungi,hat:straw,gamcha:#fdd835"},
        {"pro-dorji","দর্জি","পেশা","Male","42","97","shirt_long","#5e35b1","#311b92","","#e8b088","Short","#1d1d1f","tape,glasses"},
        {"pro-driver","ড্রাইভার","পেশা","Male","34","98","shirt","#fdd835","#37474f","","#d99a6c","Short","#1d1d1f","hat:cap:#212121"},
        {"pro-mistri","মিস্ত্রি","পেশা","Male","36","98","tshirt","#ef6c00","#4e342e","","#c98552","Short","#1d1d1f","hat:helmet:#fdd835,vest:#fb8c00"},
    };

    public static List<CharacterConfig> all() {
        List<CharacterConfig> out = new ArrayList<>();
        for (String[] d : DATA) out.add(make(d));
        return out;
    }

    private static CharacterConfig make(String[] d) {
        CharacterConfig c = new CharacterConfig();
        c.preset = true;
        c.set("id", d[0]); c.set("name", d[1]); c.set("category", d[2]);
        c.set("folder", "যৌথ ফ্যামিলি + পেশা"); c.set("style", "2D Cartoon");
        c.set("gender", d[3]); c.set("age", d[4]); c.set("height", d[5]);
        c.set("outfit", d[6]); c.set("topColor", d[7]); c.set("bottomColor", d[8]);
        c.set("borderColor", d[9]); c.set("skinColor", d[10]);
        c.set("hairStyle", d[11]); c.set("hairColorHex", d[12]);
        c.set("flags", d[13]); c.set("baseFlags", d[13]);
        c.set("baseOutfit", d[6]); c.set("baseTop", d[7]);
        c.set("baseBottom", d[8]); c.set("baseBorder", d[9]);
        c.set("clothing", "0");
        c.set("voiceType", d[4].equals("3") || Integer.parseInt(d[4]) < 13 ? "Child"
                : d[3].equals("Female") ? "Female" : "Male");
        c.set("eyeShape", "Big"); c.set("brow", "Thick");
        c.set("role", d[2]); c.set("description", "যৌথ ফ্যামিলি + পেশা pack: " + d[1]);
        return c;
    }

    /** 4 clothing variants per character: {label, outfit, top, bottom, border, flagDelta}
     *  flagDelta: "+hijab:#ba68c8" add, "-hijab" remove prefix, "+tupi", "-tip" etc.
     *  Variant 0 is always the sheet outfit. Profession identity accessories stay. */
    public static String[][] variants(CharacterConfig c) {
        String outfit = c.get("baseOutfit"), top = c.get("baseTop"),
               bottom = c.get("baseBottom"), border = c.get("baseBorder");
        boolean female = c.get("gender").equals("Female");
        boolean prof = c.get("category").equals("পেশা");
        String name = c.name();
        if (prof) {
            // role stays recognisable; colours change
            return new String[][]{
                {name + " — আসল পোশাক", outfit, top, bottom, border, ""},
                {name + " — রং ২", outfit, alt(top, 1), bottom, border, ""},
                {name + " — রং ৩", outfit, alt(top, 2), alt(bottom, 1), border, ""},
                {name + " — রং ৪", outfit, alt(top, 3), bottom, border, ""},
            };
        }
        if (female) {
            if (outfit.equals("sari")) return new String[][]{
                {name + " — আসল শাড়ি", "sari", top, bottom, border, ""},
                {name + " — সবুজ শাড়ি", "sari", "#2e7d32", "#1b5e20", "#ffcc80", ""},
                {name + " — নীল সালোয়ার", "salwar", "#1565c0", "#0d47a1", "", ""},
                {name + " — হিজাবসহ", "salwar", "#6a1b9a", "#4a148c", "", "+hijab:#ba68c8,-tip"},
            };
            if (outfit.equals("frock")) return new String[][]{
                {name + " — গোলাপি ফ্রক", "frock", top, bottom, "", ""},
                {name + " — নীল ফ্রক", "frock", "#42a5f5", "#1565c0", "", ""},
                {name + " — হলুদ ফ্রক", "frock", "#fdd835", "#f9a825", "", ""},
                {name + " — সালোয়ার", "salwar", "#26a69a", "#00695c", "", ""},
            };
            return new String[][]{ // salwar
                {name + " — আসল সালোয়ার", "salwar", top, bottom, "", ""},
                {name + " — গোলাপি শাড়ি", "sari", "#ad1457", "#880e4f", "#f2b705", "-hijab"},
                {name + " — টিল সালোয়ার", "salwar", "#00838f", "#006064", "", "-hijab"},
                {name + " — হিজাবসহ", "salwar", "#4527a0", "#311b92", "", "+hijab:#9575cd"},
            };
        }
        // male family
        if (c.getInt("age", 25) < 13) return new String[][]{
            {name + " — আসল পোশাক", outfit, top, bottom, "", ""},
            {name + " — লাল পাঞ্জাবি", "panjabi", "#c62828", "#fff8e1", "", ""},
            {name + " — স্কুল ড্রেস", "shirt", "#ffffff", "#1a3a6b", "", ""},
            {name + " — সবুজ শার্ট+লুঙ্গি", "shirt", "#2e7d32", "#6a1b9a", "#ffffff", "+lower:lungi,+gamcha:#fdd835"},
        };
        if (outfit.equals("panjabi")) return new String[][]{
            {name + " — আসল পাঞ্জাবি", "panjabi", top, bottom, "", ""},
            {name + " — সাদা পাঞ্জাবি+টুপি", "panjabi", "#ffffff", "#eceff1", "", "+tupi"},
            {name + " — নীল শার্ট", "shirt_long", "#1565c0", "#37474f", "", "-tupi"},
            {name + " — লুঙ্গি+গামছা", "shirt", "#00897b", "#283593", "#ffffff", "-tupi,+lower:lungi,+gamcha:#e53935"},
        };
        return new String[][]{ // shirt / tshirt
            {name + " — আসল পোশাক", outfit, top, bottom, "", ""},
            {name + " — সাদা পাঞ্জাবি+টুপি", "panjabi", "#ffffff", "#eceff1", "", "+tupi"},
            {name + " — খয়েরি কোট", "coat", "#4e342e", "#263238", "", "+inner:#ffecb3"},
            {name + " — লুঙ্গি+গামছা", "shirt", "#00897b", "#283593", "#ffffff", "+lower:lungi,+gamcha:#e53935"},
        };
    }

    private static String alt(String hex, int i) {
        String[] palette = {"#1565c0", "#2e7d32", "#c62828", "#6a1b9a", "#ef6c00", "#00838f"};
        int h = Math.abs((hex + i).hashCode());
        String c = palette[h % palette.length];
        return c.equalsIgnoreCase(hex) ? palette[(h + 1) % palette.length] : c;
    }

    /** Apply clothing variant idx (0-3) to a family character in place. */
    public static void applyClothing(CharacterConfig c, int idx) {
        String[][] vs = variants(c);
        idx = Math.max(0, Math.min(vs.length - 1, idx));
        String[] v = vs[idx];
        c.set("clothing", String.valueOf(idx));
        c.set("outfit", v[1]); c.set("topColor", v[2]);
        c.set("bottomColor", v[3]); c.set("borderColor", v[4]);
        // rebuild flags from base + delta
        List<String> flags = new ArrayList<>();
        for (String f : c.get("baseFlags").split(",")) if (!f.trim().isEmpty()) flags.add(f.trim());
        if (!v[5].isEmpty()) for (String d : v[5].split(",")) {
            d = d.trim();
            if (d.startsWith("-")) {
                String key = d.substring(1);
                flags.removeIf(f -> f.equals(key) || f.startsWith(key + ":"));
            } else if (d.startsWith("+")) {
                String add = d.substring(1);
                String key = add.contains(":") ? add.substring(0, add.indexOf(':')) : add;
                flags.removeIf(f -> f.equals(key) || f.startsWith(key + ":"));
                flags.add(add);
            }
        }
        StringBuilder b = new StringBuilder();
        for (String f : flags) { if (b.length() > 0) b.append(","); b.append(f); }
        c.set("flags", b.toString());
    }

    public static boolean isFamily(CharacterConfig c) {
        return c.id().startsWith("fam-") || c.id().startsWith("pro-");
    }
}
