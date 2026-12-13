package com.sifat.golpostudio;

import org.json.JSONObject;
import java.util.*;

/** v1.0 Character Creator config. Every spec field is a key in {@code v};
 *  identity (face/body/clothing/colors) is stored once and reused in every
 *  scene — never randomised. Rigged 2D vector rendering reads this config. */
public class CharacterConfig {
    public final LinkedHashMap<String,String> v = new LinkedHashMap<>();
    public boolean favorite=false, preset=false;
    public long lastUsed=0;

    public static final String[][] DEFAULTS = {
        // 1 basic
        {"name","নতুন চরিত্র"},{"id",""},{"category","Family & Home"},{"type","Human"},
        {"gender","Male"},{"age","25"},{"nationality","Bangladeshi"},{"personality","Kind"},
        {"role","Hero"},{"description",""},
        // 2 body
        {"skin","Medium"},{"faceShape","Round"},{"eyeShape","Round"},{"eyeColor","Brown"},
        {"brow","Natural"},{"nose","Medium"},{"mouth","Smile"},{"hairStyle","Short"},
        {"hairColor","Black"},{"beard","None"},{"bodyShape","Normal"},{"height","100"},
        {"proportions","Normal"},
        // 3 clothing
        {"shirt","Teal Shirt"},{"tshirt","None"},{"pants","Navy Pants"},{"saree","None"},
        {"dress","None"},{"panjabi","None"},{"lungi","None"},{"hijab","None"},
        {"shoes","Brown Shoes"},{"hat","None"},{"glasses","None"},{"watch","None"},
        {"jewelry","None"},{"customAccessory",""},
        // 4/5/6
        {"expression","Happy"},{"pose","Idle"},{"view","Front"},
        // 7 animation (0-100 sliders, on/off switches)
        {"headMove","50"},{"blink","On"},{"handMove","60"},{"legMove","50"},
        {"bodyMove","50"},{"lipSync","On"},{"animSpeed","50"},{"motionPreset","Natural"},
        {"customAnimation",""},
        // 8 voice
        {"voiceAssign","Default"},{"voiceType","Male"},{"pitch","50"},{"speakSpeed","50"},
        {"dialogue","আসসালামু আলাইকুম! আমি গল্পের চরিত্র।"},
        // 9 asset
        {"folder","My Characters"},{"pngPath",""},{"svgPath",""},{"transparent","On"},
        {"layer","Character"},{"style","2D Cartoon"},
    };
    public CharacterConfig(){ for(String[] d:DEFAULTS) v.put(d[0],d[1]);
        v.put("id","char-"+System.currentTimeMillis()); }
    public String get(String k){ String s=v.get(k); return s==null?"":s; }
    public void set(String k,String s){ v.put(k,s==null?"":s); }
    public int getInt(String k,int def){ try{return Integer.parseInt(get(k).trim());}catch(Exception e){return def;} }
    public String name(){ String n=get("name").trim(); return n.isEmpty()?"চরিত্র":n; }
    public String id(){ return get("id"); }

    public JSONObject toJson(){
        JSONObject o=new JSONObject();
        try{ for(Map.Entry<String,String> e:v.entrySet()) o.put(e.getKey(),e.getValue());
            o.put("_favorite",favorite); o.put("_preset",preset); o.put("_lastUsed",lastUsed);
        }catch(Exception ignored){}
        return o;
    }
    public static CharacterConfig fromJson(JSONObject o){
        CharacterConfig c=new CharacterConfig();
        Iterator<String> it=o.keys();
        while(it.hasNext()){ String k=it.next();
            if(k.equals("_favorite")) c.favorite=o.optBoolean(k);
            else if(k.equals("_preset")) c.preset=o.optBoolean(k);
            else if(k.equals("_lastUsed")) c.lastUsed=o.optLong(k);
            else c.v.put(k,o.optString(k,""));
        }
        return c;
    }
    public CharacterConfig copy(){
        CharacterConfig c=fromJson(toJson()); return c;
    }

    /** Deterministic rigged preset from a bundled pack catalog entry.
     *  The pack SVGs are static starter art; the animated character is this
     *  rigged vector config (same name/category, stable identity). */
    public static CharacterConfig preset(String id,String nameBn,String packId,String packName){
        CharacterConfig c=new CharacterConfig();
        c.preset=true;
        c.set("id",id); c.set("name",nameBn); c.set("category",packName);
        c.set("folder","Downloaded Packs"); c.set("svgPath","characters/"+packId+"/"+id+".svg");
        int h=Math.abs(id.hashCode());
        String[] skins={"Light","Medium","Tan","Deep"};
        String[] hair={"Short","Spiky","Long","Bun","Braid","Curly","Bald"};
        String[] hairCol={"Black","Brown","Dark Brown","Grey","Red"};
        String[] shirts={"Teal Shirt","Red Shirt","Blue Shirt","Green Shirt","Yellow Shirt","Pink Shirt","White Shirt","Purple Shirt"};
        c.set("skin",skins[h%skins.length]);
        c.set("hairStyle",hair[h%hair.length]);
        c.set("hairColor",hairCol[(h/7)%hairCol.length]);
        c.set("shirt",shirts[(h/13)%shirts.length]);
        // gender / age / clothing hints from Bengali name + pack
        String n=nameBn;
        boolean female = n.contains("মা")||n.contains("বোন")||n.contains("মেয়ে")||n.contains("ছাত্রী")
            ||n.contains("শিক্ষিকা")||n.contains("নারী")||n.contains("রানি")||n.contains("রাজকন্যা")
            ||n.contains("জাদুকরী")||n.contains("পরী")||n.contains("মৎস্যকন্যা")||n.contains("দাদি")
            ||n.contains("খালা")||n.contains("নার্স");
        boolean child = n.contains("ছোট")||n.contains("শিশু")||n.contains("ছাত্র")&&!n.contains("বিশ্ববিদ্যালয়");
        boolean elder = n.contains("দাদা")||n.contains("দাদি")||n.contains("প্রধান")||n.contains("পণ্ডিত");
        c.set("gender",female?"Female":"Male");
        c.set("age",child?"10":elder?"65":"30");
        c.set("height",child?"72":elder?"92":"100");
        c.set("voiceType",child?"Child":female?"Female":"Male");
        if(female){ c.set("saree",packId.equals("family")||packId.equals("village")?"Red Saree":"None");
            if(c.get("saree").equals("None")) c.set("dress","Pink Dress");
            if(c.get("hairStyle").equals("Bald")||c.get("hairStyle").equals("Spiky")) c.set("hairStyle","Long");
        }
        if(elder){ c.set("hairColor","Grey"); if(!female) c.set("beard","Full Beard"); }
        if(packId.equals("village")&&!female){ c.set("lungi","Checked Lungi"); c.set("hat","Straw Hat"); }
        if(packId.equals("medical")){ c.set("shirt","White Shirt"); c.set("glasses","Round Glasses"); }
        if(packId.equals("royal")){ c.set("hat","Crown"); c.set("jewelry","Gold Necklace"); }
        if(packId.equals("fantasy")){ c.set("hat","Wizard Hat"); }
        if(packId.equals("animals")){ c.set("type","Animal"); c.set("customAccessory","Animal Ears"); }
        if(packId.equals("mystery")){ c.set("skin","Pale"); }
        if(packId.equals("sports")){ c.set("tshirt","Sports Jersey"); c.set("shirt","None"); }
        c.set("role",packName); c.set("description","Bundled pack preset: "+packName);
        return c;
    }
}
