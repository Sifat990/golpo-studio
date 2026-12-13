package com.sifat.golpostudio;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

/** v1.0 Advanced Character Creator — all 10 spec sections, every field a
 *  working control, live rigged preview, local JSON storage (Room is not
 *  available in the manual no-AndroidX pipeline), library with 120 bundled
 *  pack presets + custom characters, integrated with Story Editor/Export
 *  (custom characters speak in scripts by name). */
public class CreatorActivity extends Activity {
    private static final int BG=0xFF0B1F16, CARD=0xFF14301F, CARD2=0xFF1B3A2A;
    private static final int GOLD=0xFFFFC94D, GOLD2=0xFFFF8F3D, TXT=0xFFF4FBF2, SUB=0xFFA9C7B2, LINE=0xFF26503A;
    private CharacterConfig cfg = new CharacterConfig();
    private CharacterStore store;
    private List<CharacterConfig> custom = new ArrayList<>();
    private List<CharacterConfig> presets = new ArrayList<>();
    private PreviewView preview;
    private TextView status, previewName;
    private LinearLayout libraryList;
    private EditText searchBox;
    private Spinner fCategory, fStyle, fAge, fGender;
    private final Map<String,View> controls = new HashMap<>();
    private boolean building=false;
    private TextToSpeech tts;
    private Handler handler=new Handler(Looper.getMainLooper());
    private long startMs=System.currentTimeMillis();
    private Bitmap importedPng;

    // field spec: key, label, kind(text|choice|slider|switch), options...
    private static String[] F(String... a){return a;}
    private static final String[][][] SECTIONS = {
      {F("name","Character Name","text"),F("id","Unique Character ID","text"),
       F("category","Character Category","choice","Family & Home","Village Life","School & Campus","Hospital & Care","Police & Public Service","Business & City","Royal & Historical","Fantasy & Magic","Animals & Birds","Mystery & Spooky","Sports & Action","World Characters","My Characters"),
       F("type","Character Type","choice","Human","Animal","Fantasy","Robot","Ghost"),
       F("gender","Gender","choice","Male","Female","Other"),
       F("age","Age","slider"),F("nationality","Nationality","text"),
       F("personality","Personality","choice","Kind","Brave","Funny","Shy","Wise","Angry","Cheerful","Serious"),
       F("role","Character Role","text"),F("description","Description","text")},
      {F("skin","Skin Tone","choice","Pale","Light","Medium","Tan","Deep","Dark"),
       F("faceShape","Face Shape","choice","Round","Oval","Square"),
       F("eyeShape","Eye Shape","choice","Round","Almond","Big","Small"),
       F("eyeColor","Eye Color","choice","Brown","Black","Blue","Green"),
       F("brow","Eyebrow Style","choice","Natural","Thick","Thin","Grey"),
       F("nose","Nose Shape","choice","Small","Medium","Big","Pointed"),
       F("mouth","Mouth Shape","choice","Smile","Wide","Small"),
       F("hairStyle","Hair Style","choice","Short","Spiky","Long","Bun","Braid","Curly","Bald"),
       F("hairColor","Hair Color","choice","Black","Dark Brown","Brown","Grey","Red","Yellow"),
       F("beard","Beard / Mustache","choice","None","Moustache","Full Beard","Grey Beard"),
       F("bodyShape","Body Shape","choice","Slim","Normal","Chubby"),
       F("height","Height %","slider"),F("proportions","Body Proportions","choice","Normal","Chibi","Tall")},
      {F("shirt","Shirt","choice","None","Teal Shirt","Red Shirt","Blue Shirt","Green Shirt","Yellow Shirt","Pink Shirt","White Shirt","Purple Shirt"),
       F("tshirt","T-Shirt","choice","None","Red Shirt","Blue Shirt","Sports Jersey","Yellow Shirt"),
       F("pants","Pants","choice","Navy Pants","Brown Pants","Black Pants","Blue Pants"),
       F("saree","Saree","choice","None","Red Saree","Green Saree","Blue Saree","Pink Saree"),
       F("dress","Dress","choice","None","Pink Dress","Red Dress","Blue Dress","Purple Dress"),
       F("panjabi","Panjabi","choice","None","White Shirt","Teal Shirt","Blue Shirt","Green Shirt"),
       F("lungi","Lungi","choice","None","Checked Lungi","Blue Pants","Green Shirt"),
       F("hijab","Hijab","choice","None","Purple Dress","Blue Dress","Pink Dress","Black Pants"),
       F("shoes","Shoes","choice","Brown Shoes","Black Shoes","Red Shoes","White Shoes"),
       F("hat","Hat","choice","None","Straw Hat","Cap","Crown","Wizard Hat","Brown Hat"),
       F("glasses","Glasses","choice","None","Round Glasses","Black Glasses"),
       F("watch","Watch","choice","None","Gold Watch"),
       F("jewelry","Jewelry","choice","None","Gold Necklace"),
       F("customAccessory","Custom Accessory","text")},
      {F("expression","Facial Expression","choice","Happy","Sad","Angry","Crying","Laughing","Surprised","Scared","Confused","Sleepy","Excited","Thinking","Talking","Worried")},
      {F("pose","Character Pose","choice","Idle","Walking","Running","Sitting","Standing","Jumping","Waving","Pointing","Dancing","Sleeping","Fighting","Custom")},
      {F("view","Character View","choice","Front","Side","Back","Three-quarter","Turnaround")},
      {F("headMove","Head Movement","slider"),F("blink","Eye Blinking","switch"),
       F("handMove","Hand Movement","slider"),F("legMove","Leg Movement","slider"),
       F("bodyMove","Body Movement","slider"),F("lipSync","Lip Sync","switch"),
       F("animSpeed","Animation Speed","slider"),
       F("motionPreset","Motion Preset","choice","Natural","Calm","Bouncy","Energetic"),
       F("customAnimation","Custom Animation","text")},
      {F("voiceAssign","Voice Assignment","choice","Default","Voice 1","Voice 2","Voice 3","Own Recording"),
       F("voiceType","Voice Type (Male/Female/Child)","choice","Male","Female","Child"),
       F("pitch","Voice Pitch","slider"),F("speakSpeed","Speaking Speed","slider"),
       F("dialogue","Dialogue (preview line)","text")},
      {F("folder","Asset Folder","text"),F("pngPath","PNG Import (path)","text"),
       F("svgPath","SVG Import (path)","text"),F("transparent","Transparent Background","switch"),
       F("layer","Layer","choice","Background","Character","Accessory","Foreground"),
       F("style","Style","choice","2D Cartoon","Flat","Storybook","Hand-drawn")},
    };
    private static final String[] SECTION_TITLES={
        "1. Basic Information","2. Body and Appearance","3. Clothing and Accessories",
        "4. Facial Expressions","5. Character Poses","6. Character Views",
        "7. Animation Settings","8. Voice Settings","9. Character Asset Management"};

    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private GradientDrawable grad(int[] cols,float rad){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,cols);
        g.setCornerRadius(dp((int)rad)); return g; }
    private TextView tv(String s,int size,int col,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(col);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
    private Button pill(String s,boolean primary){
        Button b=new Button(this); b.setText(s); b.setTextSize(15); b.setAllCaps(false);
        b.setPadding(dp(14),dp(10),dp(14),dp(10));
        if(primary){b.setTextColor(0xFF231300);b.setBackground(grad(new int[]{0xFFFFD54F,GOLD2},26));}
        else{b.setTextColor(TXT);GradientDrawable g=grad(new int[]{0xFF245C3C,0xFF17402A},26);
            g.setStroke(dp(1),LINE);b.setBackground(g);}
        return b; }
    private LinearLayout card(){
        LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(18),dp(16),dp(18),dp(18));
        GradientDrawable g=grad(new int[]{CARD2,CARD},18); g.setStroke(dp(1),LINE);
        l.setBackground(g); l.setElevation(dp(4));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(8),0,dp(8)); l.setLayoutParams(lp); return l; }
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL); return l;}
    private LinearLayout.LayoutParams weight(){LinearLayout.LayoutParams lp=
        new LinearLayout.LayoutParams(0,-2,1f); lp.setMargins(dp(4),dp(4),dp(4),dp(4)); return lp;}

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        store=new CharacterStore(this);
        custom=store.loadCustom();
        presets=new ArrayList<>(FamilyPack.all());
        presets.addAll(CharacterStore.loadPresets(this));
        if(!custom.isEmpty()) cfg=custom.get(0).copy();
        tts=new TextToSpeech(this,s->{});

        FrameLayout frame=new FrameLayout(this);
        frame.setBackground(grad(new int[]{0xFF0E2A1B,BG,0xFF07150D},0));
        ScrollView scroll=new ScrollView(this);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(356),dp(18),dp(130)); // room for sticky preview
        scroll.addView(root); frame.addView(scroll);

        LinearLayout header=new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL); header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20),dp(18),dp(20),dp(18));
        header.setBackground(grad(new int[]{0xFF1E7A46,0xFF0F4D2E,0xFF0B3520},24));
        LinearLayout ht=new LinearLayout(this); ht.setOrientation(LinearLayout.VERTICAL);
        ht.addView(tv("🎨 Character Creator",26,0xFFFFFFFF,true));
        ht.addView(tv("নিজের character বানাও • 120 pack preset • rigged animation",13,0xFFCDEBD6,false));
        header.addView(ht,new LinearLayout.LayoutParams(0,-2,1f));
        Button back=pill("← ফিরে যাও",false); back.setOnClickListener(v->finish());
        header.addView(back); root.addView(header);

        // live preview — STICKY at top, always visible while scrolling controls
        LinearLayout prevCard=card();
        prevCard.setPadding(dp(14),dp(10),dp(14),dp(10));
        previewName=tv("",16,GOLD,true); prevCard.addView(previewName);
        preview=new PreviewView(this);
        preview.setBackground(grad(new int[]{0xFFBFE3F2,0xFFE8F6E9},18));
        LinearLayout.LayoutParams plp=new LinearLayout.LayoutParams(-1,dp(238));
        plp.topMargin=dp(6); prevCard.addView(preview,plp);
        LinearLayout act1=row();
        Button save=pill("💾 Save",true); save.setOnClickListener(v->saveCurrent());
        Button use=pill("📝 Script-এ ব্যবহার",false); use.setOnClickListener(v->useInStory());
        act1.addView(save,weight()); act1.addView(use,weight()); prevCard.addView(act1);
        FrameLayout.LayoutParams stickyLp=new FrameLayout.LayoutParams(-1,-2);
        stickyLp.gravity=Gravity.TOP;
        stickyLp.setMargins(dp(18),dp(10),dp(18),0);
        prevCard.setElevation(dp(18));
        frame.addView(prevCard,stickyLp);
        // character actions (in scroll)
        LinearLayout actCard=card();
        actCard.addView(tv("👤 Character Actions",18,TXT,true));
        LinearLayout act2=row();
        Button nw=pill("➕ নতুন",false); nw.setOnClickListener(v->{cfg=new CharacterConfig();syncControls();refreshPreview();});
        Button dup=pill("⧉ Duplicate",false); dup.setOnClickListener(v->duplicate());
        Button fav=pill("★ Favorite",false); fav.setOnClickListener(v->{cfg.favorite=!cfg.favorite;saveCurrent();refreshPreview();});
        Button del=pill("🗑 Delete",false); del.setOnClickListener(v->deleteCurrent());
        act2.addView(nw,weight());act2.addView(dup,weight());act2.addView(fav,weight());act2.addView(del,weight());
        actCard.addView(act2);
        root.addView(actCard);

        // 10. library
        root.addView(libraryCard());
        // 1-9 sections
        for(int i=0;i<SECTIONS.length;i++) root.addView(sectionCard(i));
        // asset actions (part of section 9)
        LinearLayout asset=card();
        asset.addView(tv("📦 Asset Actions",18,TXT,true));
        LinearLayout ar=row();
        Button impPng=pill("🖼 PNG Import",false); impPng.setOnClickListener(v->importFile(41,"image/png"));
        Button impSvg=pill("✒ SVG Import",false); impSvg.setOnClickListener(v->importFile(42,"image/svg+xml"));
        ar.addView(impPng,weight()); ar.addView(impSvg,weight()); asset.addView(ar);
        LinearLayout ar2=row();
        Button exp=pill("⬆ Export Character Pack",true); exp.setOnClickListener(v->exportPack());
        Button voice=pill("🔊 Voice Preview",false); voice.setOnClickListener(v->voicePreview());
        ar2.addView(exp,weight()); ar2.addView(voice,weight()); asset.addView(ar2);
        asset.addView(tv("PNG/SVG import হলে accessory layer হিসেবে থাকে — মূল character সবসময় rigged vector, static ছবি না।",13,SUB,false));
        root.addView(asset);

        status=tv("",15,0xFFFFECB3,false); status.setPadding(dp(6),dp(10),dp(6),dp(10));
        root.addView(status);
        setContentView(frame);
        syncControls(); refreshLibrary(); refreshPreview();
        handler.post(ticker);
    }
    private final Runnable ticker=new Runnable(){public void run(){
        if(preview!=null)preview.invalidate(); handler.postDelayed(this,50);}};
    @Override protected void onDestroy(){handler.removeCallbacks(ticker);
        if(tts!=null){tts.stop();tts.shutdown();} super.onDestroy();}

    private LinearLayout libraryCard(){
        LinearLayout c=card();
        c.addView(tv("10. Character Library",18,TXT,true));
        c.addView(tv("৩৩ যৌথ ফ্যামিলি/পেশা + 120 bundled pack + তোমার custom — tap করলেই editor-এ আসবে",13,SUB,false));
        searchBox=new EditText(this); searchBox.setHint("🔍 Search character…");
        searchBox.setTextColor(TXT); searchBox.setHintTextColor(0xFF7FA38C);
        searchBox.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int d){}
            public void onTextChanged(CharSequence s,int a,int b,int d){refreshLibrary();}
            public void afterTextChanged(android.text.Editable s){}});
        c.addView(searchBox);
        LinearLayout fr=row();
        fCategory=filterSpinner(fr,"Category",new String[]{"All","যৌথ ফ্যামিলি","পেশা","Family & Home","Village Life","School & Campus","Hospital & Care","Police & Public Service","Business & City","Royal & Historical","Fantasy & Magic","Animals & Birds","Mystery & Spooky","Sports & Action","World Characters","My Characters"});
        fStyle=filterSpinner(fr,"Style",new String[]{"All","2D Cartoon","Flat","Storybook","Hand-drawn"});
        c.addView(fr);
        LinearLayout fr2=row();
        fAge=filterSpinner(fr2,"Age",new String[]{"All","Child","Teen","Adult","Elder"});
        fGender=filterSpinner(fr2,"Gender",new String[]{"All","Male","Female","Other"});
        c.addView(fr2);
        LinearLayout fr3=row();
        Button favB=pill("★ Favorites",false); favB.setOnClickListener(v->refreshLibrary("fav"));
        Button recB=pill("🕘 Recently Used",false); recB.setOnClickListener(v->refreshLibrary("recent"));
        Button dlB=pill("⬇ Downloaded Packs",false); dlB.setOnClickListener(v->refreshLibrary("preset"));
        Button cuB=pill("🎨 Custom Packs",false); cuB.setOnClickListener(v->refreshLibrary("custom"));
        fr3.addView(favB,weight());fr3.addView(recB,weight());fr3.addView(dlB,weight());fr3.addView(cuB,weight());
        c.addView(fr3);
        libraryList=new LinearLayout(this); libraryList.setOrientation(LinearLayout.VERTICAL);
        c.addView(libraryList);
        return c;
    }
    private Spinner filterSpinner(LinearLayout parent,String label,String[] opts){
        LinearLayout col=new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        col.addView(tv(label,12,SUB,true));
        Spinner sp=new Spinner(this);
        ArrayAdapter<String> ad=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,opts);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad); sp.setBackgroundColor(0xFF245C3C);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int i,long id){refreshLibrary();}
            public void onNothingSelected(AdapterView<?> p){}});
        col.addView(sp); parent.addView(col,weight()); return sp;
    }
    private List<CharacterConfig> allCharacters(){
        LinkedHashMap<String,CharacterConfig> map=new LinkedHashMap<>();
        for(CharacterConfig c:presets) map.put(c.id(),c);
        for(CharacterConfig c:custom) map.put(c.id(),c); // custom edit wins, identity kept
        return new ArrayList<>(map.values());
    }
    private void refreshLibrary(){refreshLibrary("all");}
    private void refreshLibrary(String mode){
        if(libraryList==null)return;
        libraryList.removeAllViews();
        String q=searchBox==null?"":searchBox.getText().toString().trim().toLowerCase();
        String cat=fCategory==null?"All":String.valueOf(fCategory.getSelectedItem());
        String sty=fStyle==null?"All":String.valueOf(fStyle.getSelectedItem());
        String age=fAge==null?"All":String.valueOf(fAge.getSelectedItem());
        String gen=fGender==null?"All":String.valueOf(fGender.getSelectedItem());
        List<CharacterConfig> all=allCharacters();
        if(mode.equals("recent")) Collections.sort(all,(a,b)->Long.compare(b.lastUsed,a.lastUsed));
        int shown=0;
        for(final CharacterConfig c:all){
            if(mode.equals("fav")&&!c.favorite)continue;
            if(mode.equals("preset")&&!c.preset)continue;
            if(mode.equals("custom")&&c.preset)continue;
            if(mode.equals("recent")&&c.lastUsed==0)continue;
            if(!q.isEmpty()&&!c.name().toLowerCase().contains(q)
                &&!c.id().toLowerCase().contains(q)
                &&!c.get("category").toLowerCase().contains(q))continue;
            if(!cat.equals("All")&&!c.get("category").equals(cat))continue;
            if(!sty.equals("All")&&!c.get("style").equals(sty))continue;
            if(!gen.equals("All")&&!c.get("gender").equals(gen))continue;
            int a=c.getInt("age",25);
            if(age.equals("Child")&&a>12)continue;
            if(age.equals("Teen")&&(a<13||a>19))continue;
            if(age.equals("Adult")&&(a<20||a>59))continue;
            if(age.equals("Elder")&&a<60)continue;
            Button b=pill((c.favorite?"★ ":"")+(c.preset?"📦 ":"🎨 ")+c.name()
                +"  •  "+c.get("category"),false);
            b.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);
            b.setOnClickListener(v->{cfg=c.copy();cfg.lastUsed=System.currentTimeMillis();
                syncControls();refreshPreview();
                setStatus("✅ "+cfg.name()+" editor-এ এসেছে — বদলে Save করলেই custom হয়ে যাবে।");});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(0,dp(3),0,dp(3)); libraryList.addView(b,lp);
            if(++shown>=60)break;
        }
        if(shown==0)libraryList.addView(tv("কোনো character মিলল না।",14,SUB,false));
        else libraryList.addView(tv(shown+"টা দেখানো হচ্ছে (filter/search দিয়ে খুঁজো)",12,SUB,false));
    }

    private LinearLayout sectionCard(int idx){
        LinearLayout c=card();
        c.addView(tv(SECTION_TITLES[idx],18,TXT,true));
        for(String[] f:SECTIONS[idx]) c.addView(fieldRow(f));
        return c;
    }
    private View fieldRow(String[] f){
        final String key=f[0], label=f[1], kind=f[2];
        LinearLayout col=new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0,dp(7),0,dp(3));
        col.addView(tv(label,13,SUB,true));
        if(kind.equals("choice")){
            Spinner sp=new Spinner(this);
            String[] opts=Arrays.copyOfRange(f,3,f.length);
            ArrayAdapter<String> ad=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,opts);
            ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            sp.setAdapter(ad); sp.setBackgroundColor(0xFF245C3C);
            sp.setTag(opts);
            sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
                public void onItemSelected(AdapterView<?> p,View v,int i,long id){
                    if(building)return;
                    applyChoice(key,opts[i]);
                    syncControls(); refreshPreview();}
                public void onNothingSelected(AdapterView<?> p){}});
            controls.put(key,sp); col.addView(sp);
        } else if(kind.equals("slider")){
            LinearLayout r=row();
            SeekBar sb=new SeekBar(this); sb.setMax(key.equals("age")?100:120);
            final TextView val=tv("",14,GOLD,true);
            sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(SeekBar s,int prog,boolean user){
                    val.setText(key.equals("age")
                        ? prog+" ("+(prog<13?"শিশু":prog<20?"কিশোর":prog<55?"প্রাপ্তবয়স্ক":prog<65?"পাকা বয়স":"বৃদ্ধ")+")"
                        : String.valueOf(prog));
                    if(!building&&user){cfg.set(key,String.valueOf(prog));refreshPreview();}}
                public void onStartTrackingTouch(SeekBar s){}
                public void onStopTrackingTouch(SeekBar s){}});
            r.addView(sb,new LinearLayout.LayoutParams(0,-2,1f)); r.addView(val);
            controls.put(key,sb); col.addView(r);
        } else if(kind.equals("switch")){
            Switch sw=new Switch(this); sw.setText(label); sw.setTextColor(TXT);
            sw.setOnCheckedChangeListener((v,checked)->{
                if(building)return; cfg.set(key,checked?"On":"Off"); refreshPreview();});
            controls.put(key,sw); col.addView(sw);
        } else {
            EditText et=new EditText(this); et.setTextColor(TXT);
            et.setHintTextColor(0xFF7FA38C); et.setTextSize(15);
            GradientDrawable g=grad(new int[]{0xFF0E2A1B,0xFF0A2013},12); g.setStroke(dp(1),LINE);
            et.setBackground(g); et.setPadding(dp(12),dp(9),dp(12),dp(9));
            et.addTextChangedListener(new android.text.TextWatcher(){
                public void beforeTextChanged(CharSequence s,int a,int b,int d){}
                public void onTextChanged(CharSequence s,int a,int b,int d){
                    if(building)return; cfg.set(key,s.toString()); refreshPreview();}
                public void afterTextChanged(android.text.Editable s){}});
            controls.put(key,et); col.addView(et);
        }
        return col;
    }
    /** Every control change must show in live preview immediately.
     *  Clothing: last-changed wins (old precedence panjabi>tshirt>shirt and
     *  saree/dress overriding top hid changes). Family-pack characters map
     *  the choice onto outfit/topColor so their sheet outfit updates too. */
    private void applyChoice(String key,String val){
        cfg.set(key,val);
        boolean fam=FamilyPack.isFamily(cfg);
        String hex=String.format("#%06X",CharacterRenderer.colorOf(val,0xFF0E9594)&0xFFFFFF);
        if(fam){
            if(key.equals("shirt")&&!val.equals("None")){cfg.set("outfit","shirt_long");cfg.set("topColor",hex);}
            else if(key.equals("tshirt")&&!val.equals("None")){cfg.set("outfit","tshirt");cfg.set("topColor",hex);}
            else if(key.equals("panjabi")&&!val.equals("None")){cfg.set("outfit","panjabi");cfg.set("topColor",hex);}
            else if(key.equals("saree")&&!val.equals("None")){cfg.set("outfit","sari");cfg.set("topColor",hex);cfg.set("bottomColor",hex);}
            else if(key.equals("dress")&&!val.equals("None")){cfg.set("outfit","salwar");cfg.set("topColor",hex);cfg.set("bottomColor",hex);}
            else if(key.equals("pants")){cfg.set("bottomColor",hex);
                cfg.set("flags",cfg.get("flags").replace("lower:lungi","").replace(",,",","));}
            else if(key.equals("lungi")&&!val.equals("None")){
                if(!cfg.get("flags").contains("lower:lungi"))
                    cfg.set("flags",cfg.get("flags")+",lower:lungi");
                cfg.set("bottomColor",hex);}
            else if(key.equals("hijab")){
                String fl=cfg.get("flags").replaceAll("hijab:#[0-9a-fA-F]+","").replace(",,",",");
                if(!val.equals("None")) fl=fl+",hijab:"+hex;
                cfg.set("flags",fl);}
            else if(key.equals("hat")){
                String fl=cfg.get("flags").replaceAll("hat:[a-z]+(:#[0-9a-fA-F]+)?","").replace(",,",",");
                if(val.contains("Straw")) fl=fl+",hat:straw";
                else if(val.contains("Cap")) fl=fl+",hat:cap:#212121";
                cfg.set("flags",fl);}
            else if(key.equals("glasses")){
                String fl=cfg.get("flags").replace("glasses","").replace(",,",",");
                if(!val.equals("None")) fl=fl+",glasses";
                cfg.set("flags",fl);}
            else if(key.equals("hairColor")) cfg.set("hairColorHex",hex);
            else if(key.equals("skin")) cfg.set("skinColor",
                String.format("#%06X",CharacterRenderer.skinOf(val)&0xFFFFFF));
            return;
        }
        if(val.equals("None"))return;
        if(key.equals("shirt")||key.equals("tshirt")||key.equals("panjabi")){
            if(!key.equals("shirt"))cfg.set("shirt","None");
            if(!key.equals("tshirt"))cfg.set("tshirt","None");
            if(!key.equals("panjabi"))cfg.set("panjabi","None");
            cfg.set("saree","None"); cfg.set("dress","None");
        }
        if(key.equals("saree"))cfg.set("dress","None");
        if(key.equals("dress"))cfg.set("saree","None");
    }
    private void syncControls(){
        building=true;
        for(String[][] sec:SECTIONS) for(String[] f:sec){
            View v=controls.get(f[0]); if(v==null)continue;
            String val=cfg.get(f[0]);
            if(v instanceof Spinner){ String[] opts=(String[])v.getTag();
                for(int i=0;i<opts.length;i++) if(opts[i].equals(val))((Spinner)v).setSelection(i); }
            else if(v instanceof SeekBar) ((SeekBar)v).setProgress(cfg.getInt(f[0],50));
            else if(v instanceof Switch) ((Switch)v).setChecked(val.equals("On"));
            else if(v instanceof EditText) ((EditText)v).setText(val);
        }
        building=false;
        loadImportedPng();
    }
    private void refreshPreview(){
        if(previewName!=null) previewName.setText((cfg.favorite?"★ ":"")+cfg.name()
            +"  •  "+cfg.get("expression")+"  •  "+cfg.get("pose")+"  •  "+cfg.get("view"));
        if(preview!=null)preview.invalidate();
    }
    private void setStatus(String s){if(status!=null)status.setText(s);}

    private void saveCurrent(){
        cfg.lastUsed=System.currentTimeMillis();
        if(cfg.id().trim().isEmpty())cfg.set("id","char-"+System.currentTimeMillis());
        boolean wasPreset=cfg.preset;
        cfg.preset=false;
        if(cfg.get("folder").equals("Downloaded Packs"))cfg.set("folder","My Characters");
        boolean replaced=false;
        for(int i=0;i<custom.size();i++)
            if(custom.get(i).id().equals(cfg.id())){custom.set(i,cfg.copy());replaced=true;}
        if(!replaced)custom.add(cfg.copy());
        store.saveCustom(custom);
        refreshLibrary();
        setStatus("💾 Save হয়েছে: "+cfg.name()+" ("+cfg.id()+")"
            +(wasPreset?" — pack preset থেকে তোমার custom character হলো।":"")
            +" Script-এ \""+cfg.name()+": সংলাপ\" লিখলেই আসবে।");
    }
    private void duplicate(){
        cfg=cfg.copy(); cfg.set("id","char-"+System.currentTimeMillis());
        cfg.set("name",cfg.name()+" (Copy)"); cfg.preset=false;
        syncControls(); saveCurrent();
    }
    private void deleteCurrent(){
        boolean removed=false;
        for(int i=custom.size()-1;i>=0;i--)
            if(custom.get(i).id().equals(cfg.id())){custom.remove(i);removed=true;}
        store.saveCustom(custom);
        setStatus(removed?"🗑 Delete হয়েছে: "+cfg.name()
            :"এটা bundled pack preset — delete করা যাবে না, বদলে Save করলে custom হবে।");
        cfg=new CharacterConfig(); syncControls(); refreshLibrary(); refreshPreview();
    }
    private void useInStory(){
        saveCurrent();
        Intent i=new Intent(); i.putExtra("character_name",cfg.name());
        setResult(RESULT_OK,i); finish();
    }
    private void exportPack(){
        saveCurrent();
        File f=store.exportPack(this,cfg);
        if(f==null){setStatus("Export হলো না।");return;}
        setStatus("⬆ Character pack export: "+f.getAbsolutePath());
        try{
            Intent share=new Intent(Intent.ACTION_SEND);
            share.setType("application/json");
            share.putExtra(Intent.EXTRA_TEXT,cfg.toJson().toString(2));
            share.putExtra(Intent.EXTRA_SUBJECT,cfg.name()+" — Golpo Studio Character Pack");
            startActivity(Intent.createChooser(share,"Character Pack পাঠাও"));
        }catch(Exception ignored){}
    }
    private void voicePreview(){
        if(tts==null)return;
        float pitch=0.5f+cfg.getInt("pitch",50)/50f;
        if(cfg.get("voiceType").equals("Child"))pitch*=1.5f;
        if(cfg.get("voiceType").equals("Female"))pitch*=1.2f;
        if(cfg.get("voiceType").equals("Male"))pitch*=0.85f;
        tts.setPitch(pitch);
        tts.setSpeechRate(0.5f+cfg.getInt("speakSpeed",50)/50f);
        try{tts.setLanguage(new Locale("bn","BD"));}catch(Exception ignored){}
        String line=cfg.get("dialogue");
        tts.speak(line.isEmpty()?"আসসালামু আলাইকুম":line,TextToSpeech.QUEUE_FLUSH,null,"golpo");
        setStatus("🔊 Voice preview: "+cfg.get("voiceType")+" voice, pitch "+cfg.get("pitch"));
    }
    private void importFile(int req,String type){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE); i.setType(type);
        try{startActivityForResult(i,req);}catch(Exception e){setStatus("File picker খুলল না।");}
    }
    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(res!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        try{
            File dir=new File(getFilesDir(),"imports"); if(!dir.exists())dir.mkdirs();
            String ext=req==41?".png":".svg";
            File out=new File(dir,cfg.id()+ext);
            InputStream is=getContentResolver().openInputStream(uri);
            FileOutputStream fos=new FileOutputStream(out);
            byte[] buf=new byte[8192]; int n;
            while((n=is.read(buf))>0)fos.write(buf,0,n);
            is.close(); fos.close();
            cfg.set(req==41?"pngPath":"svgPath",out.getAbsolutePath());
            syncControls(); refreshPreview();
            setStatus((req==41?"🖼 PNG":"✒ SVG")+" import হয়েছে accessory layer হিসেবে: "+out.getName());
        }catch(Exception e){setStatus("Import হলো না: "+e.getMessage());}
    }
    private void loadImportedPng(){
        importedPng=null;
        String path=cfg.get("pngPath");
        if(path!=null&&!path.isEmpty()){
            File f=new File(path);
            if(f.exists()) importedPng=BitmapFactory.decodeFile(path);
        }
    }

    class PreviewView extends View{
        private final CharacterRenderer renderer=new CharacterRenderer();
        PreviewView(Context c){super(c);}
        @Override protected void onDraw(Canvas cv){
            super.onDraw(cv);
            int W=getWidth(),H=getHeight();
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new LinearGradient(0,0,0,H,0xFFBFE3F2,0xFFE8F6E9,Shader.TileMode.CLAMP));
            cv.drawRect(0,0,W,H,p); p.setShader(null);
            p.setColor(0xFF9CCC8A); cv.drawRect(0,H*0.82f,W,H,p);
            p.setColor(0xFFFFD54F); cv.drawCircle(W*0.85f,H*0.14f,34,p);
            float t=(System.currentTimeMillis()-startMs)/1000f;
            float mouth=cfg.get("expression").equals("Talking")
                ?0.25f+0.75f*(float)Math.abs(Math.sin(t*9)*Math.sin(t*3.7+1)):0f;
            boolean speaking=cfg.get("expression").equals("Talking");
            float sc=Math.min(W,H)/560f;
            if(cfg.get("view").equals("Turnaround"))sc*=0.72f;
            renderer.draw(cv,W/2f,H*0.94f,sc,cfg,mouth,t,speaking,0);
            if(importedPng!=null){
                RectF dst=new RectF(W-150,H-190,W-24,H-40);
                cv.drawBitmap(importedPng,null,dst,p);
            }
        }
    }
}
