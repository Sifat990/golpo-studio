package com.sifat.golpostudio;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.util.*;

/** Local character storage. NOTE: Room is not available in this manual
 *  (no-Gradle/AndroidX) build pipeline, so configs persist as JSON in the
 *  app's private files dir — same local-only guarantee, stable ID key. */
public class CharacterStore {
    private final File file;
    public CharacterStore(Context ctx){ file=new File(ctx.getFilesDir(),"characters.json"); }

    public List<CharacterConfig> loadCustom(){
        List<CharacterConfig> out=new ArrayList<>();
        try{
            if(!file.exists()) return out;
            StringBuilder sb=new StringBuilder();
            BufferedReader r=new BufferedReader(new InputStreamReader(new FileInputStream(file),"UTF-8"));
            String line; while((line=r.readLine())!=null) sb.append(line); r.close();
            JSONArray a=new JSONArray(sb.toString());
            for(int i=0;i<a.length();i++) out.add(CharacterConfig.fromJson(a.getJSONObject(i)));
        }catch(Exception ignored){}
        return out;
    }
    public void saveCustom(List<CharacterConfig> list){
        try{
            JSONArray a=new JSONArray();
            for(CharacterConfig c:list) if(!c.preset) a.put(c.toJson());
            FileOutputStream fos=new FileOutputStream(file);
            fos.write(a.toString().getBytes("UTF-8")); fos.close();
        }catch(Exception ignored){}
    }
    /** 120 bundled pack presets from assets/character_catalog.json */
    public static List<CharacterConfig> loadPresets(Context ctx){
        List<CharacterConfig> out=new ArrayList<>();
        try{
            InputStream is=ctx.getAssets().open("character_catalog.json");
            ByteArrayOutputStream bos=new ByteArrayOutputStream();
            byte[] buf=new byte[8192]; int n;
            while((n=is.read(buf))>0) bos.write(buf,0,n); is.close();
            JSONObject root=new JSONObject(bos.toString("UTF-8"));
            JSONArray chars=root.getJSONArray("characters");
            for(int i=0;i<chars.length();i++){
                JSONObject c=chars.getJSONObject(i);
                out.add(CharacterConfig.preset(c.optString("id"),c.optString("name_bn"),
                        c.optString("pack_id"),c.optString("pack_name")));
            }
        }catch(Exception ignored){}
        return out;
    }
    public File exportPack(Context ctx,CharacterConfig c){
        try{
            File dir=new File(ctx.getExternalFilesDir(null),"character_packs");
            if(!dir.exists()) dir.mkdirs();
            File f=new File(dir,c.id()+".json");
            FileOutputStream fos=new FileOutputStream(f);
            fos.write(c.toJson().toString(2).getBytes("UTF-8")); fos.close();
            return f;
        }catch(Exception e){ return null; }
    }
}
