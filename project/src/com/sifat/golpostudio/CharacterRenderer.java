package com.sifat.golpostudio;

import android.graphics.*;

/** Rigged 2D vector character: head/eyes/brows/mouth/hair/arms/legs/body are
 *  separate parts driven by CharacterConfig + expression + pose + animation
 *  settings + lip-sync mouth value. Identity never changes between scenes. */
public class CharacterRenderer {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tp=new Paint(Paint.ANTI_ALIAS_FLAG);

    static int colorOf(String s,int def){
        if(s==null) return def;
        if(s.startsWith("#")&&s.length()==7){ try{return 0xFF000000|Integer.parseInt(s.substring(1),16);}catch(Exception e){return def;} }
        s=s.toLowerCase();
        if(s.contains("teal"))return 0xFF0E9594; if(s.contains("red"))return 0xFFD64545;
        if(s.contains("blue")||s.contains("navy"))return 0xFF2B6CB0;
        if(s.contains("green"))return 0xFF3E9B4F; if(s.contains("yellow"))return 0xFFF2C94C;
        if(s.contains("pink"))return 0xFFE5487C; if(s.contains("white"))return 0xFFF5F5F5;
        if(s.contains("purple"))return 0xFF7B4FA6; if(s.contains("orange"))return 0xFFF2994A;
        if(s.contains("brown"))return 0xFF8A5A33; if(s.contains("black"))return 0xFF2B211C;
        if(s.contains("grey")||s.contains("gray"))return 0xFFB0BEC5;
        if(s.contains("gold"))return 0xFFFFC94D; if(s.contains("checked"))return 0xFF4C7A57;
        if(s.contains("sports"))return 0xFF1565C0;
        return def;
    }
    static int skinOf(String s){
        if(s==null)return 0xFFF6C99B;
        if(s.startsWith("#")) return colorOf(s,0xFFF6C99B);
        s=s.toLowerCase();
        if(s.contains("pale"))return 0xFFF3E5DC; if(s.contains("light"))return 0xFFFFDFC4;
        if(s.contains("tan"))return 0xFFE8B088; if(s.contains("deep"))return 0xFFB07A4F;
        if(s.contains("dark"))return 0xFF8D5A33; return 0xFFF6C99B;
    }
    private Paint fill(int c){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(c);return p;}
    private Paint stroke(int c,float w){p.setShader(null);p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setColor(c);return p;}
    private void circ(Canvas c,float x,float y,float r,int col){c.drawCircle(x,y,r,fill(col));
        if(((col>>>24)&255)>200&&r>=9)c.drawCircle(x,y,r,stroke(0xFF26201C,Math.min(3f,r*0.32f)));}
    private void oval(Canvas c,float l,float t,float r,float b,int col){c.drawOval(l,t,r,b,fill(col));
        if(((col>>>24)&255)>200&&(r-l)>=26&&(b-t)>=20)c.drawOval(l,t,r,b,stroke(0xFF26201C,3f));}
    private void line(Canvas c,float x1,float y1,float x2,float y2,int col,float w){
        if(w>=13&&((col>>>24)&255)>200)c.drawLine(x1,y1,x2,y2,stroke(0xFF26201C,w+5));
        c.drawLine(x1,y1,x2,y2,stroke(col,w));}

    static boolean hasFlag(CharacterConfig cfg,String key){
        for(String f:cfg.get("flags").split(",")) if(f.trim().equals(key)||f.trim().startsWith(key+":")) return true;
        return false;
    }
    static String flagVal(CharacterConfig cfg,String key){
        for(String f:cfg.get("flags").split(",")){ f=f.trim();
            if(f.startsWith(key+":")) return f.substring(key.length()+1); }
        return "";
    }

    /** Draw centred at cx, feet at ground. sc: 1 ≈ 430px tall (before height%). */
    public void draw(Canvas cv,float cx,float ground,float sc,CharacterConfig cfg,
                     float mouth,float t,boolean speaking,int look){
        String view=cfg.get("view");
        if(view.equals("Turnaround")){
            drawOne(cv,cx-190*sc,ground,sc*0.82f,cfg,mouth,t,speaking,look,"Side");
            drawOne(cv,cx,ground,sc,cfg,mouth,t,speaking,look,"Front");
            drawOne(cv,cx+190*sc,ground,sc*0.82f,cfg,mouth,t,speaking,look,"Back");
            return;
        }
        drawOne(cv,cx,ground,sc,cfg,mouth,t,speaking,look,view);
    }

    /** Visible age scale: child short, teen, adult full, old slightly stooped-short.
     *  Age slider change is visible at every step, not only <13 / >=65. */
    public static float ageScale(int age){
        if(age<6) return 0.62f;
        if(age<13) return 0.78f;
        if(age<20) return 0.90f;
        if(age<55) return 1.0f;
        if(age<65) return 0.97f;
        return 0.93f;
    }

    private void drawOne(Canvas cv,float cx,float ground,float sc,CharacterConfig cfg,
                         float mouth,float t,boolean speaking,int look,String view){
        float speed=0.4f+cfg.getInt("animSpeed",50)/50f;
        float tt=t*speed;
        String pose=cfg.get("pose"), expr=cfg.get("expression");
        float hScale=cfg.getInt("height",100)/100f*ageScale(cfg.getInt("age",25));
        float bodyW=cfg.get("bodyShape").equals("Slim")?0.82f:cfg.get("bodyShape").equals("Chubby")?1.22f:1f;
        float prop=cfg.get("proportions").equals("Chibi")?1.25f:cfg.get("proportions").equals("Tall")?0.85f:1f;
        if(cfg.getInt("age",25)<13) prop*=1.16f; // child: bigger head
        float bodyMove=cfg.getInt("bodyMove",50)/100f, handMove=cfg.getInt("handMove",60)/100f;
        float legMove=cfg.getInt("legMove",50)/100f, headMove=cfg.getInt("headMove",50)/100f;
        float bob=(float)Math.abs(Math.sin(tt*(speaking?2.2:1.8)))*4*bodyMove;
        float jump=0, lean=0, sit=0;
        if(pose.equals("Jumping")) jump=(float)Math.abs(Math.sin(tt*3.2))*46;
        if(pose.equals("Dancing")){ bob=(float)Math.abs(Math.sin(tt*5))*16; lean=(float)Math.sin(tt*5)*7; }
        if(pose.equals("Running")){ bob=(float)Math.abs(Math.sin(tt*9))*12; lean=9; }
        if(pose.equals("Walking")) bob=(float)Math.abs(Math.sin(tt*6))*8;
        if(pose.equals("Sitting")) sit=52;
        if(pose.equals("Sleeping")) lean=16;
        if(cfg.get("motionPreset").equals("Bouncy")) bob*=1.8f;
        if(cfg.get("motionPreset").equals("Calm")) bob*=0.4f;

        cv.save();
        cv.translate(cx,ground-jump*sc);
        cv.scale(sc*hScale,sc*hScale);
        cv.rotate(lean,0,-200);
        // shadow
        oval(cv,-95,-14,95,10,0x33000000);
        int skin=cfg.get("skinColor").isEmpty()?skinOf(cfg.get("skin")):skinOf(cfg.get("skinColor"));
        int age=cfg.getInt("age",25);
        int hairCol=age>=65?0xFFECEFF1:(!cfg.get("hairColorHex").isEmpty()?colorOf(cfg.get("hairColorHex"),0xFF2B211C):colorOf(cfg.get("hairColor"),0xFF2B211C));
        boolean female=cfg.get("gender").equals("Female");
        boolean back=view.equals("Back"), side=view.equals("Side");
        float faceShift=view.equals("Three-quarter")?10:side?26:0;

        // ---- legs / lower clothing ----
        float hipY=-150+sit;
        String outfit=cfg.get("outfit");
        boolean fam=!outfit.isEmpty();
        boolean lungi=hasFlag(cfg,"lower")&&flagVal(cfg,"lower").equals("lungi")
                ||outfit.equals("lungi")||(!fam&&!cfg.get("lungi").equals("None"));
        boolean saree=outfit.equals("sari")||(!fam&&!cfg.get("saree").equals("None"));
        boolean dress=outfit.equals("frock")||outfit.equals("salwar")||saree
                ||(!fam&&!cfg.get("dress").equals("None"));
        int pantsCol=fam?colorOf(cfg.get("bottomColor"),0xFF2B3A55):colorOf(cfg.get("pants"),0xFF2B3A55);
        int borderCol=cfg.get("borderColor").isEmpty()?0xFFFFC94D:colorOf(cfg.get("borderColor"),0xFFFFC94D);
        float legSwing=0;
        if(pose.equals("Walking")) legSwing=(float)Math.sin(tt*6)*26*legMove;
        if(pose.equals("Running")) legSwing=(float)Math.sin(tt*9)*44*legMove;
        if(pose.equals("Dancing")) legSwing=(float)Math.sin(tt*5)*20*legMove;
        if(dress){
            int dc=fam?colorOf(cfg.get("bottomColor"),0xFFD64545)
                    :(saree?colorOf(cfg.get("saree"),0xFFD64545):colorOf(cfg.get("dress"),0xFFE5487C));
            Path skirt=new Path(); skirt.moveTo(-34*bodyW,hipY-70); skirt.lineTo(34*bodyW,hipY-70);
            skirt.lineTo(78*bodyW,-6); skirt.lineTo(-78*bodyW,-6); skirt.close();
            cv.drawPath(skirt,fill(dc)); cv.drawPath(skirt,stroke(0xFF26201C,3f));
            if(saree) line(cv,-70,-22,70,-22,borderCol,7); // sari border
            if(outfit.equals("frock")) for(int i=0;i<6;i++)
                circ(cv,-42+(i%3)*42,-58-(i/3)*52,7,0xFFFFFFFF); // frock dots
            if(outfit.equals("salwar")){ line(cv,-24,-52,-24,-16,skin,16);
                line(cv,24,-52,24,-16,skin,16); }
        } else if(lungi){
            oval(cv,-52*bodyW,hipY-26,52*bodyW,-34,fam?pantsCol:colorOf(cfg.get("lungi"),0xFF4C7A57));
            for(int i=-2;i<=2;i++) line(cv,i*20*bodyW,hipY-20,i*20*bodyW,-42,fam?borderCol:0x55000000,fam?3.5f:3);
            line(cv,-24,hipY-10,-24+legSwing*0.4f,-16,skin,17);
            line(cv,24,hipY-10,24-legSwing*0.4f,-16,skin,17);
        } else {
            float kneeBend=pose.equals("Sitting")?44:0;
            line(cv,-24,hipY,-24+legSwing,-78+kneeBend*0.3f,pantsCol,25);
            line(cv,-24+legSwing,-78+kneeBend*0.3f,-26+legSwing*1.2f,-14,pantsCol,21);
            line(cv,24,hipY,24-legSwing,-78+kneeBend*0.3f,pantsCol,25);
            line(cv,24-legSwing,-78+kneeBend*0.3f,26-legSwing*1.2f,-14,pantsCol,21);
        }
        // shoes
        int shoeCol=colorOf(cfg.get("shoes"),0xFF6D4C41);
        oval(cv,-48+legSwing*1.2f,-20,-2+legSwing*1.2f,-2,shoeCol);
        oval(cv,2-legSwing*1.2f,-20,48-legSwing*1.2f,-2,shoeCol);

        // ---- torso / upper clothing ----
        float shY=hipY-118; // shoulders
        String top=!cfg.get("panjabi").equals("None")?cfg.get("panjabi")
                :!cfg.get("tshirt").equals("None")?cfg.get("tshirt"):cfg.get("shirt");
        int topCol=fam?colorOf(cfg.get("topColor"),0xFF0E9594)
                :dress?(saree?colorOf(cfg.get("saree"),0xFFD64545):colorOf(cfg.get("dress"),0xFFE5487C))
                :colorOf(top,0xFF0E9594);
        if(top.equals("None")&&!dress) topCol=skin;
        Path torso=new Path();
        torso.moveTo(-52*bodyW,shY); torso.quadTo(0,shY-16,52*bodyW,shY);
        float torsoBot=(outfit.equals("panjabi")||outfit.equals("coat")||outfit.equals("frock")
                ||outfit.equals("salwar")||outfit.equals("uniform"))?hipY+34:hipY+8;
        torso.lineTo(44*bodyW,torsoBot); torso.lineTo(-44*bodyW,torsoBot); torso.close();
        cv.drawPath(torso,fill(topCol));
        cv.drawPath(torso,stroke(0xFF26201C,3f));
        if(outfit.equals("panjabi")||outfit.equals("coat")||outfit.equals("uniform")
                ||outfit.equals("shirt")||outfit.equals("shirt_long")
                ||(!fam&&!cfg.get("panjabi").equals("None"))){
            line(cv,0,shY+4,0,torsoBot-6,0x66000000,3.5f);
            for(int i=0;i<3;i++) circ(cv,0,shY+24+i*26,4,0xFF26201C); }
        else if(outfit.equals("tshirt")){
            cv.drawArc(-18,shY-8,18,shY+22,0,180,false,stroke(0xFF26201C,4));
            line(cv,-44*bodyW,hipY-2,44*bodyW,hipY-2,0xFF212121,9); // belt
            cv.drawRoundRect(-10,hipY-10,10,hipY+6,3,3,fill(0xFFE0E0E0));
            cv.drawRoundRect(-10,hipY-10,10,hipY+6,3,3,stroke(0xFF26201C,3));
        }
        else if(!dress&&!fam){ Path col=new Path(); col.moveTo(-18,shY-4); col.lineTo(0,shY+22);
            col.lineTo(18,shY-4); col.close(); cv.drawPath(col,fill(0xFFFFFFFF)); }
        if(saree) line(cv,-46*bodyW,torsoBot-8,38*bodyW,shY+12,borderCol,9); // anchal
        // v1.4 family accessories on torso
        if(hasFlag(cfg,"gamcha")){ int gc=colorOf(flagVal(cfg,"gamcha"),0xFFE53935);
            Path g=new Path(); g.moveTo(16*bodyW,shY+2); g.lineTo(46*bodyW,shY+2);
            g.lineTo(42*bodyW,hipY+40); g.lineTo(14*bodyW,hipY+30); g.close();
            cv.drawPath(g,fill(gc)); cv.drawPath(g,stroke(0xFF26201C,3f));
            for(int i=0;i<3;i++) line(cv,15*bodyW,shY+30+i*30,44*bodyW,shY+24+i*30,0xFFFFFFFF,4); }
        if(hasFlag(cfg,"apron")){ int ac=colorOf(flagVal(cfg,"apron"),0xFFFFECB3);
            Path a=new Path(); a.moveTo(-34*bodyW,shY+24); a.lineTo(34*bodyW,shY+24);
            a.lineTo(38*bodyW,hipY+40); a.lineTo(-38*bodyW,hipY+40); a.close();
            cv.drawPath(a,fill(ac)); cv.drawPath(a,stroke(0xFF26201C,3f)); }
        if(hasFlag(cfg,"vest")){ int vc=colorOf(flagVal(cfg,"vest"),0xFF004D40);
            Path v1=new Path(); v1.moveTo(-50*bodyW,shY+2); v1.lineTo(-10*bodyW,shY+2);
            v1.lineTo(-14*bodyW,torsoBot); v1.lineTo(-44*bodyW,torsoBot); v1.close();
            Path v2=new Path(); v2.moveTo(50*bodyW,shY+2); v2.lineTo(10*bodyW,shY+2);
            v2.lineTo(14*bodyW,torsoBot); v2.lineTo(44*bodyW,torsoBot); v2.close();
            cv.drawPath(v1,fill(vc)); cv.drawPath(v1,stroke(0xFF26201C,3f));
            cv.drawPath(v2,fill(vc)); cv.drawPath(v2,stroke(0xFF26201C,3f)); }
        if(hasFlag(cfg,"inner")){ int ic=colorOf(flagVal(cfg,"inner"),0xFF90CAF9);
            Path inn=new Path(); inn.moveTo(-20,shY-2); inn.lineTo(0,shY+48); inn.lineTo(20,shY-2); inn.close();
            cv.drawPath(inn,fill(ic)); cv.drawPath(inn,stroke(0xFF26201C,3f));
            if(hasFlag(cfg,"stethoscope")){
                cv.drawArc(-26,shY+18,26,shY+82,20,140,false,stroke(0xFF26201C,5));
                circ(cv,24,shY+68,10,0xFF78909C); } }
        if(hasFlag(cfg,"badge")) circ(cv,28*bodyW,shY+38,11,0xFFFFD54F);
        if(hasFlag(cfg,"tape")){ line(cv,-32*bodyW,shY+8,36*bodyW,hipY,0xFFFDD835,9);
            line(cv,-32*bodyW,shY+8,36*bodyW,hipY,0xFF26201C,2); }

        // ---- arms (rigged, pose-driven) ----
        float armSwing=speaking?(float)Math.sin(tt*3.4)*18*handMove:0;
        float lHx=-72*bodyW,lHy=hipY-6,rHx=72*bodyW,rHy=hipY-6;
        if(pose.equals("Waving")){ rHx=88*bodyW; rHy=shY-66+(float)Math.sin(tt*7)*14; }
        if(pose.equals("Pointing")){ rHx=104*bodyW; rHy=shY+16; }
        if(pose.equals("Dancing")){ lHx=-88*bodyW; lHy=shY-52+(float)Math.sin(tt*5)*18;
            rHx=88*bodyW; rHy=shY-52-(float)Math.sin(tt*5)*18; }
        if(pose.equals("Fighting")){ lHx=-46*bodyW; lHy=shY+34; rHx=58*bodyW; rHy=shY+8+(float)Math.sin(tt*6)*10; }
        if(pose.equals("Walking")||pose.equals("Running")){
            lHy=hipY-6+legSwing*0.7f; rHy=hipY-6-legSwing*0.7f; }
        if(speaking&&pose.equals("Idle")) rHy=hipY-34+armSwing;
        // v1.5 dialogue-matched gesture (story speaker): hands follow the words
        String gesture=cfg.get("gesture"); int gDir=cfg.getInt("gestureDir",1);
        if(speaking&&!gesture.isEmpty()&&!gesture.equals("idle")){
            float ph=(float)Math.sin(tt*4.6f), ph2=(float)Math.sin(tt*4.6f+Math.PI);
            // main = arm toward prop/listener, other = far arm; coords rel. hipY/shY
            float mHx,mHy,oHx,oHy;
            switch(gesture){
                case "point": mHx=118*bodyW;mHy=shY+22+ph*3;oHx=-72*bodyW;oHy=hipY-6;break;
                case "scold": mHx=104*bodyW;mHy=shY-6+(float)Math.sin(tt*8)*11;oHx=-54*bodyW;oHy=hipY-38;break;
                case "teach": mHx=72*bodyW;mHy=shY-78+ph*5;oHx=-66*bodyW;oHy=hipY-52+ph2*14;break;
                case "question": mHx=86*bodyW;mHy=shY+6+ph*6;oHx=-86*bodyW;oHy=shY+6+ph*6;break;
                case "promise": mHx=14;mHy=shY+34+ph*3;oHx=-72*bodyW;oHy=hipY-6;break;
                case "thinking": mHx=20;mHy=shY-58;oHx=-30*bodyW;oHy=hipY-44;break;
                case "surprised": mHx=58*bodyW;mHy=shY-72+ph*3;oHx=-58*bodyW;oHy=shY-72+ph*3;break;
                case "clap": float gap=18+Math.abs((float)Math.sin(tt*6.2f))*22;
                    mHx=gap;mHy=shY+30;oHx=-gap;oHy=shY+30;break;
                case "wave": mHx=82*bodyW+(float)Math.sin(tt*7)*13;mHy=shY-96;oHx=-72*bodyW;oHy=hipY-6;break;
                case "praying": mHx=13;mHy=shY+2+ph*3;oHx=-13;oHy=shY+2+ph*3;break;
                case "reading": mHx=40*bodyW;mHy=hipY-66+ph*3;oHx=-40*bodyW;oHy=hipY-66+ph*3;break;
                case "eating": float bite=(float)Math.abs(Math.sin(tt*2.3f));
                    mHx=(50-bite*30)*bodyW;mHy=hipY-58-bite*76;oHx=-42*bodyW;oHy=hipY-62;break;
                case "phone": mHx=56*bodyW;mHy=shY-84;oHx=-66*bodyW;oHy=hipY-52+ph2*14;break;
                case "watering": mHx=112*bodyW;mHy=shY+44+ph*4;oHx=-58*bodyW;oHy=hipY-40+ph2*9;break;
                default: // explain: both hands talk, alternating
                    mHx=70*bodyW;mHy=hipY-56+ph*20;oHx=-70*bodyW;oHy=hipY-56+ph2*20;
            }
            if(gDir>0){rHx=mHx;rHy=mHy;lHx=oHx;lHy=oHy;}
            else{lHx=-mHx;lHy=mHy;rHx=-oHx;rHy=oHy;}
        }
        // v1.1 giver extends hand toward receiver holding money/item
        String giveItem=cfg.get("giveItem"); int giveDir=cfg.getInt("giveDir",1);
        boolean giving=!giveItem.isEmpty();
        if(giving){ if(giveDir<0){lHx=-118*bodyW;lHy=shY+34;} else {rHx=118*bodyW;rHy=shY+34;} }
        boolean longSleeve=outfit.equals("panjabi")||outfit.equals("coat")||outfit.equals("uniform")
                ||outfit.equals("sari")||outfit.equals("salwar")||outfit.equals("shirt_long")||!fam;
        if(longSleeve){
            line(cv,-48*bodyW,shY+10,lHx,lHy,topCol,21);
            line(cv,48*bodyW,shY+10,rHx,rHy,topCol,21);
        } else { // short sleeve, skin forearm (sheet style)
            float lMx=-48*bodyW+(lHx+48*bodyW)*0.42f, lMy=shY+10+(lHy-shY-10)*0.42f;
            float rMx=48*bodyW+(rHx-48*bodyW)*0.42f, rMy=shY+10+(rHy-shY-10)*0.42f;
            line(cv,-48*bodyW,shY+10,lMx,lMy,topCol,26);
            line(cv,lMx,lMy,lHx,lHy,skin,17);
            line(cv,48*bodyW,shY+10,rMx,rMy,topCol,26);
            line(cv,rMx,rMy,rHx,rHy,skin,17);
        }
        line(cv,lHx,lHy,lHx,lHy+16,skin,16); circ(cv,lHx,lHy+20,11,skin);
        line(cv,rHx,rHy,rHx,rHy+16,skin,16); circ(cv,rHx,rHy+20,11,skin);
        if(hasFlag(cfg,"stick")&&!giving&&!(speaking&&!cfg.get("gesture").isEmpty())){
            line(cv,lHx-4,lHy+8,lHx-10,-4,0xFF6D4C41,6);
            cv.drawArc(lHx-24,lHy-16,lHx+12,lHy+18,90,180,false,stroke(0xFF6D4C41,6)); }
        if(hasFlag(cfg,"book")&&!giving){
            int bc2=colorOf(flagVal(cfg,"book"),0xFF1565C0);
            cv.drawRoundRect(rHx-6,rHy-6,rHx+38,rHy+52,5,5,fill(bc2));
            cv.drawRoundRect(rHx-6,rHy-6,rHx+38,rHy+52,5,5,stroke(0xFF26201C,3f));
            line(cv,rHx+4,rHy+12,rHx+28,rHy+12,0xFFFFFFFF,4);
            line(cv,rHx+4,rHy+24,rHx+28,rHy+24,0xFFFFFFFF,4); }
        if(giving){ float ix=giveDir<0?lHx:rHx, iy=(giveDir<0?lHy:rHy)+18;
            if(giveItem.equals("money")){ cv.save(); cv.translate(ix,iy); cv.rotate(giveDir*-8);
                cv.drawRoundRect(-34,-20,34,20,5,5,fill(0xFF43A047));
                cv.drawRoundRect(-34,-20,34,20,5,5,stroke(0xFF1B5E20,3));
                circ(cv,0,0,12,0xFFC8E6C9); circ(cv,0,0,7,0xFF66BB6A); cv.restore(); }
            else if(giveItem.equals("book")){ cv.drawRoundRect(ix-22,iy-28,ix+22,iy+28,5,5,fill(0xFF1565C0));
                cv.drawRect(ix-16,iy-22,ix+16,iy+22,fill(0xFFFFFFFF)); }
            else if(giveItem.equals("food")){ cv.drawArc(ix-32,iy-14,ix+32,iy+24,0,180,true,fill(0xFF8D6E63));
                oval(cv,ix-32,iy-20,ix+32,iy-6,0xFFFFFFFF); }
            else { cv.drawRoundRect(ix-25,iy-22,ix+25,iy+24,6,6,fill(0xFFE53935));
                cv.drawRect(ix-29,iy-32,ix+29,iy-19,fill(0xFFC62828));
                cv.drawRect(ix-5,iy-32,ix+5,iy+24,fill(0xFFFFD54F)); } }
        // v1.5 held item in gesturing hand (mug/book/plate/phone)
        String holdItem=cfg.get("holdItem");
        if(speaking&&!holdItem.isEmpty()&&!giving){
            float ix=gDir<0?lHx:rHx, iy=(gDir<0?lHy:rHy)+16;
            if(holdItem.equals("mug")){ cv.save(); cv.translate(ix+gDir*12,iy); cv.rotate(gDir*38);
                Path mug=new Path(); mug.moveTo(-22,-20); mug.lineTo(22,-20);
                mug.lineTo(17,24); mug.lineTo(-17,24); mug.close();
                cv.drawPath(mug,fill(0xFF29B6F6)); cv.drawPath(mug,stroke(0xFF26201C,3f));
                oval(cv,-22,-28,22,-14,0xFF81D4FA); cv.restore(); }
            else if(holdItem.equals("phone")){ cv.save(); cv.translate(ix,iy-14); cv.rotate(gDir*-12);
                cv.drawRoundRect(-13,-28,13,28,6,6,fill(0xFF263238));
                cv.drawRoundRect(-9,-22,9,18,3,3,fill(0xFFB3E5FC)); cv.restore(); }
            else if(holdItem.equals("book")){
                cv.drawRoundRect(-30,iy-30,30,iy+30,5,5,fill(0xFF1565C0));
                cv.drawRoundRect(-30,iy-30,30,iy+30,5,5,stroke(0xFF26201C,3f));
                cv.drawRect(-24,iy-24,24,iy+24,fill(0xFFFFFFFF));
                line(cv,0,iy-24,0,iy+24,0xFF90A4AE,3); }
            else if(holdItem.equals("food")){
                cv.drawArc(ix-32,iy-14,ix+32,iy+24,0,180,true,fill(0xFF8D6E63));
                oval(cv,ix-32,iy-20,ix+32,iy-6,0xFFFFFFFF); }
        }
        if(!cfg.get("watch").equals("None")) circ(cv,rHx,rHy+8,10,0xFFFFC94D);
        if(!cfg.get("jewelry").equals("None")){ circ(cv,lHx,lHy+14,9,0xFFFFC94D);
            circ(cv,rHx,rHy+14,9,0xFFFFC94D); }

        // ---- head ----
        float headR=62*prop;
        float headY=shY-headR-14+bob*0.4f;
        float tilt=(float)Math.sin(tt*1.6)*4*headMove+(speaking?(float)Math.sin(tt*3)*2*headMove:0);
        if(expr.equals("Thinking")) tilt+=6;
        if(expr.equals("Sleepy")||pose.equals("Sleeping")) tilt+=10;
        cv.save(); cv.translate(faceShift*0.3f,headY); cv.rotate(tilt);
        // neck
        oval(cv,-15,headR-22,15,headR+22,skin);
        float fw=cfg.get("faceShape").equals("Oval")?0.86f:cfg.get("faceShape").equals("Square")?1.08f:1f;
        oval(cv,-headR*fw,-headR,headR*fw,headR,skin);
        oval(cv,-headR*fw,-headR,headR*fw,headR,0x00000000);
        cv.drawOval(-headR*fw,-headR,headR*fw,headR,stroke(0xFF26201C,3f));
        // cheeks
        circ(cv,-34*fw,20,11,0x33E5487C); circ(cv,34*fw,20,11,0x33E5487C);

        boolean hijab=hasFlag(cfg,"hijab")||!cfg.get("hijab").equals("None");
        if(back){
            // back of head: hair covers whole head
            oval(cv,-headR*fw-4,-headR-6,headR*fw+4,headR+16,hijab?colorOf(hasFlag(cfg,"hijab")?flagVal(cfg,"hijab"):cfg.get("hijab"),0xFF7B4FA6):hairCol);
        } else {
            drawFace(cv,cfg,headR,fw,faceShift,mouth,t,speaking,look,expr,side);
            drawHair(cv,cfg,headR,fw,hairCol,female,hijab);
            if(hasFlag(cfg,"moustache")&&!female)
                cv.drawArc(-26,26,26,52,10,160,false,
                    stroke(age>=65?0xFFECEFF1:colorOf(flagVal(cfg,"moustache"),0xFF212121),11));
            if((hasFlag(cfg,"beard")||!cfg.get("beard").equals("None"))&&!female){
                int bc=hasFlag(cfg,"beard")?(age>=65?0xFFECEFF1:colorOf(flagVal(cfg,"beard"),0xFF212121))
                        :cfg.get("beard").contains("Grey")?0xFFECEFF1:hairCol;
                if(cfg.get("beard").contains("Moustache"))
                    cv.drawArc(-26,26,26,52,10,160,false,stroke(bc,10));
                else { Path beard=new Path(); beard.moveTo(-44*fw,6);
                    beard.quadTo(0,headR+34,44*fw,6); beard.quadTo(0,44,-44*fw,6); beard.close();
                    cv.drawPath(beard,fill(bc)); cv.drawPath(beard,stroke(0xFF26201C,3f));
                    cv.drawArc(-24,24,24,50,10,160,false,stroke(bc,10)); }
            }
            if(hasFlag(cfg,"glasses")||!cfg.get("glasses").equals("None")){
                int gc=0xFF263238;
                cv.drawCircle(-26+faceShift,-6,21,stroke(gc,4.5f));
                cv.drawCircle(26+faceShift,-6,21,stroke(gc,4.5f));
                line(cv,-5+faceShift,-8,5+faceShift,-8,gc,4);
            }
            if(hasFlag(cfg,"tip")) circ(cv,faceShift,-headR*0.42f,7,0xFFC62828);
            if(hasFlag(cfg,"earring")||!cfg.get("jewelry").equals("None")){
                circ(cv,-headR*fw+2,16,6,0xFFFFC94D); circ(cv,headR*fw-2,16,6,0xFFFFC94D);
                if(!cfg.get("jewelry").equals("None")) cv.drawArc(-26,headR-26,26,headR+16,25,130,false,stroke(0xFFFFC94D,5));
            }
        }
        // v1.4 tupi / flower / family hats
        if(hasFlag(cfg,"flower")&&!hijab){
            float fx=-headR*fw*0.62f, fy=-headR*0.78f;
            circ(cv,fx,fy-9,7,0xFFFDD835); circ(cv,fx-9,fy,7,0xFFFDD835);
            circ(cv,fx+9,fy,7,0xFFFDD835); circ(cv,fx,fy+9,7,0xFFFDD835);
            circ(cv,fx,fy,5,0xFFFF9800); }
        if(hasFlag(cfg,"tupi")&&!hijab){
            Path tp2=new Path();
            tp2.moveTo(-headR*fw*0.82f,-headR*0.42f); tp2.lineTo(-headR*fw*0.70f,-headR*1.10f);
            tp2.lineTo(headR*fw*0.70f,-headR*1.10f); tp2.lineTo(headR*fw*0.82f,-headR*0.42f);
            tp2.close(); cv.drawPath(tp2,fill(0xFFFFFFFF)); cv.drawPath(tp2,stroke(0xFF26201C,3f));
            for(int i=-2;i<=2;i++) line(cv,i*headR*fw*0.28f,-headR*1.02f,i*headR*fw*0.30f,-headR*0.55f,0xFFB0BEC5,2.5f); }
        if(hasFlag(cfg,"hat")&&!hijab){
            String hv=flagVal(cfg,"hat"); String[] hp=hv.split(":");
            String kind=hp[0]; int hcol=hp.length>1?colorOf(hp[1],0xFF1A3A6B):0xFF1A3A6B;
            if(kind.equals("straw")){
                oval(cv,-headR*1.55f,-headR*0.80f,headR*1.55f,-headR*0.30f,0xFFF6D365);
                Path sh2=new Path(); sh2.moveTo(-headR*0.75f,-headR*0.62f);
                sh2.lineTo(-headR*0.55f,-headR*1.28f); sh2.lineTo(headR*0.55f,-headR*1.28f);
                sh2.lineTo(headR*0.75f,-headR*0.62f); sh2.close();
                cv.drawPath(sh2,fill(0xFFF9E07A)); cv.drawPath(sh2,stroke(0xFF26201C,3f));
                line(cv,-headR*0.68f,-headR*0.80f,headR*0.68f,-headR*0.80f,0xFF2E7D32,9);
            } else if(kind.equals("nurse")){
                cv.drawRoundRect(-headR*0.55f,-headR*1.24f,headR*0.55f,-headR*0.74f,8,8,fill(0xFFFFFFFF));
                cv.drawRoundRect(-headR*0.55f,-headR*1.24f,headR*0.55f,-headR*0.74f,8,8,stroke(0xFF26201C,3f));
                line(cv,0,-headR*1.16f,0,-headR*0.82f,0xFFE53935,7);
                line(cv,-12,-headR*0.99f,12,-headR*0.99f,0xFFE53935,7);
            } else { // police / cap / helmet
                cv.drawArc(-headR*fw,-headR*1.18f,headR*fw,headR*0.22f,180,180,true,fill(hcol));
                cv.drawArc(-headR*fw,-headR*1.18f,headR*fw,headR*0.22f,180,180,false,stroke(0xFF26201C,3f));
                if(kind.equals("helmet")) line(cv,-headR*1.08f,-headR*0.48f,headR*1.08f,-headR*0.48f,hcol,10);
                else oval(cv,-headR*1.05f,-headR*0.64f,headR*1.05f,-headR*0.32f,hcol);
                if(kind.equals("police")) circ(cv,0,-headR*0.92f,9,0xFFFFD54F);
            }
        }
        // hat
        String hat=cfg.get("hat");
        if(!hat.equals("None")&&!hijab){
            if(hat.contains("Straw")){ oval(cv,-headR-26,-headR+16,headR+26,-headR+40,0xFFF2D38A);
                oval(cv,-headR*0.7f,-headR-22,headR*0.7f,-headR+24,0xFFE8C877); }
            else if(hat.contains("Crown")){ Path cr=new Path();
                cr.moveTo(-36,-headR+18); cr.lineTo(-36,-headR-24); cr.lineTo(-18,-headR-4);
                cr.lineTo(0,-headR-32); cr.lineTo(18,-headR-4); cr.lineTo(36,-headR-24);
                cr.lineTo(36,-headR+18); cr.close(); cv.drawPath(cr,fill(0xFFFFC94D)); cv.drawPath(cr,stroke(0xFF26201C,3f));
                circ(cv,0,-headR-2,7,0xFFD64545); }
            else if(hat.contains("Wizard")){ Path wz=new Path();
                wz.moveTo(-40,-headR+20); wz.lineTo(14,-headR-92); wz.lineTo(42,-headR+20);
                wz.close(); cv.drawPath(wz,fill(0xFF5E35B1)); cv.drawPath(wz,stroke(0xFF26201C,3f));
                oval(cv,-headR-14,-headR+10,headR+14,-headR+32,0xFF4527A0); }
            else if(hat.contains("Cap")){ cv.drawArc(-headR,-headR-8,headR,headR-30,180,180,true,fill(0xFFD64545));
                oval(cv,0,-headR+8,headR+34,-headR+26,0xFFB03A3A); }
            else { oval(cv,-headR,-headR-14,headR,-headR+26,colorOf(hat,0xFF8A6D3B)); }
        }
        if(cfg.get("customAccessory").contains("Animal Ears")||cfg.get("type").equals("Animal")){
            Path e1=new Path(); e1.moveTo(-44,-headR+16); e1.lineTo(-52,-headR-34); e1.lineTo(-18,-headR-8); e1.close();
            Path e2=new Path(); e2.moveTo(44,-headR+16); e2.lineTo(52,-headR-34); e2.lineTo(18,-headR-8); e2.close();
            cv.drawPath(e1,fill(hairCol)); cv.drawPath(e1,stroke(0xFF26201C,3f)); cv.drawPath(e2,fill(hairCol)); cv.drawPath(e2,stroke(0xFF26201C,3f));
        }
        cv.restore();

        // custom accessory label badge
        String acc=cfg.get("customAccessory").trim();
        if(!acc.isEmpty()&&!acc.contains("Animal")){
            tp.setTextSize(30); tp.setTextAlign(Paint.Align.CENTER);
            cv.drawText("⭐",64*bodyW,shY+34,tp);
        }
        // sleep Zzz / thinking bubble
        if(pose.equals("Sleeping")||expr.equals("Sleepy")){
            tp.setTextSize(34); tp.setColor(0xFF5B7DB1); tp.setTypeface(Typeface.DEFAULT_BOLD);
            cv.drawText("z Z",headR+26,headY-headR,tp);
        }
        cv.restore();
    }

    private void drawFace(Canvas cv,CharacterConfig cfg,float headR,float fw,float shift,
                          float mouth,float t,boolean speaking,int look,String expr,boolean side){
        int iris=colorOf(cfg.get("eyeColor"),0xFF3E2723);
        if(cfg.get("eyeColor").equals("Blue"))iris=0xFF1565C0;
        if(cfg.get("eyeColor").equals("Green"))iris=0xFF2E7D32;
        boolean blink=cfg.get("blink").equals("On")&&((t*0.55f)%1f)>0.94f;
        boolean closed=blink||expr.equals("Sleepy")||expr.equals("Laughing");
        float eyeY=-6, eyeDX=side?14:26;
        float lookX=look*5;
        for(int s=-1;s<=1;s+=2){
            if(side&&s<0) continue;
            float ex=s*eyeDX+shift;
            if(closed){ cv.drawArc(ex-13,eyeY-8,ex+13,eyeY+10,15,150,false,stroke(0xFF3E2723,4.5f)); }
            else{
                float ew=cfg.get("eyeShape").equals("Almond")?17:16;
                float eh=cfg.get("eyeShape").equals("Big")?22:cfg.get("eyeShape").equals("Small")?12:20;
                if(expr.equals("Surprised")||expr.equals("Scared")||expr.equals("Excited")) eh+=4;
                oval(cv,ex-ew,eyeY-eh,ex+ew,eyeY+eh,0xFFFFFFFF);
                circ(cv,ex+lookX,eyeY,eh*0.55f,iris);
                circ(cv,ex+lookX,eyeY,eh*0.28f,0xFF1A120B);
                circ(cv,ex+lookX+3,eyeY-4,3,0xFFFFFFFF);
                if(cfg.get("gender").equals("Female"))
                    for(int i=-1;i<=1;i++) line(cv,ex+i*9,eyeY-eh,ex+i*12,eyeY-eh-7,0xFF3E2723,3);
            }
            // brows by expression
            float browY=eyeY-30;
            int browCol=cfg.get("brow").contains("Grey")?0xFFECEFF1:0xFF3E2723;
            float bw=cfg.get("brow").contains("Thick")?9:6.5f;
            if(expr.equals("Angry")) line(cv,ex-14*s,browY-8,ex+12*s,browY+6,browCol,bw);
            else if(expr.equals("Sad")||expr.equals("Worried")||expr.equals("Crying"))
                line(cv,ex-14*s,browY+6,ex+12*s,browY-8,browCol,bw);
            else if(expr.equals("Surprised")||expr.equals("Excited"))
                cv.drawArc(ex-14,browY-14,ex+14,browY+8,195,150,false,stroke(browCol,bw));
            else cv.drawArc(ex-14,browY-8,ex+14,browY+12,195,150,false,stroke(browCol,bw));
        }
        // nose
        float noseS=cfg.get("nose").equals("Small")?0.7f:cfg.get("nose").equals("Big")?1.4f:1f;
        if(cfg.get("nose").equals("Pointed"))
            line(cv,shift,4,shift+10*noseS,20,0xFFD89A6A,4);
        else cv.drawArc(shift-6*noseS,6,shift+8*noseS,26,300,120,false,stroke(0xFFD89A6A,4));
        if(cfg.getInt("age",25)>=55){ int wr=0x553E2723; // v1.1 wrinkles
            line(cv,shift-30,-38,shift+30,-38,wr,3.5f);
            line(cv,shift-26,-29,shift+26,-29,wr,3);
            cv.drawArc(shift-32,24,shift-10,50,90,90,false,stroke(wr,3.5f));
            cv.drawArc(shift+10,24,shift+32,50,0,90,false,stroke(wr,3.5f)); }
        // tears
        if(expr.equals("Crying")){
            circ(cv,-26+shift,18+((t*40)%26),5,0xFF64B5F6);
            circ(cv,26+shift,18+((t*40+13)%26),5,0xFF64B5F6);
        }
        // mouth: lip-sync while speaking, else expression shape
        float m=speaking&&cfg.get("lipSync").equals("On")?mouth:0;
        float my=38;
        if(m>0.08f){
            float open=6+m*24, wide=20+m*8;
            oval(cv,shift-wide,my-open/2,shift+wide,my+open/2+6,0xFF7A2E2E);
            oval(cv,shift-wide*0.6f,my+open*0.12f,shift+wide*0.6f,my+open/2+4,0xFFE57373);
            oval(cv,shift-wide*0.85f,my-open/2,shift+wide*0.85f,my-open/2+9,0xFFFFFFFF);
        } else if(expr.equals("Sad")||expr.equals("Worried")||expr.equals("Crying")){
            cv.drawArc(shift-18,my+2,shift+18,my+30,200,140,false,stroke(0xFF8B4B48,5));
        } else if(expr.equals("Angry")){
            line(cv,shift-16,my+8,shift+16,my+8,0xFF8B4B48,5.5f);
        } else if(expr.equals("Surprised")||expr.equals("Scared")){
            oval(cv,shift-11,my-4,shift+11,my+22,0xFF7A2E2E);
        } else if(expr.equals("Laughing")||expr.equals("Excited")){
            Path laugh=new Path(); laugh.moveTo(shift-24,my);
            laugh.quadTo(shift,my+38,shift+24,my); laugh.close();
            cv.drawPath(laugh,fill(0xFF7A2E2E)); cv.drawPath(laugh,stroke(0xFF26201C,3f));
            oval(cv,shift-20,my-3,shift+20,my+9,0xFFFFFFFF);
        } else if(expr.equals("Confused")||expr.equals("Thinking")){
            cv.drawArc(shift-14,my,shift+16,my+20,20,120,false,stroke(0xFF8B4B48,5));
        } else { // Happy / Talking / default smile, mouth shape variants
            float wide=cfg.get("mouth").equals("Wide")?26:cfg.get("mouth").equals("Small")?13:19;
            cv.drawArc(shift-wide,my-10,shift+wide,my+22,15,150,false,stroke(0xFF8B4B48,5.5f));
        }
    }

    private void drawHair(Canvas cv,CharacterConfig cfg,float headR,float fw,int hairCol,
                          boolean female,boolean hijab){
        if(hijab){
            int hc=colorOf(hasFlag(cfg,"hijab")?flagVal(cfg,"hijab"):cfg.get("hijab"),0xFF7B4FA6);
            Path h=new Path();
            h.moveTo(-headR*fw-10,headR+42);
            h.quadTo(-headR*fw-16,-headR-14,0,-headR-16);
            h.quadTo(headR*fw+16,-headR-14,headR*fw+10,headR+42);
            h.lineTo(headR*fw-16,headR+42);
            h.quadTo(headR*fw+2,-headR+16,0,-headR+12);
            h.quadTo(-headR*fw-2,-headR+16,-headR*fw+16,headR+42);
            h.close(); cv.drawPath(h,fill(hc)); cv.drawPath(h,stroke(0xFF26201C,3f));
            return;
        }
        String style=cfg.get("hairStyle");
        if(style.equals("Baby")){ cv.drawArc(-18,-headR-4,22,-headR+30,180,160,false,stroke(hairCol,6)); return; }
        if(style.equals("Bald")){ cv.drawArc(-30,-headR+8,10,-headR+34,190,120,false,stroke(0x66FFFFFF,5)); return; }
        if(style.equals("Long")||style.equals("Braid")){
            oval(cv,-headR*fw-12,-headR-8,-headR*fw+22,headR+86,hairCol);
            oval(cv,headR*fw-22,-headR-8,headR*fw+12,headR+86,hairCol);
            if(style.equals("Braid")) for(int i=0;i<5;i++)
                circ(cv,headR*fw+2,headR+6+i*22,15-i,hairCol);
        }
        if(style.equals("Bun")) circ(cv,0,-headR-12,24,hairCol);
        if(style.equals("Curly")) for(int i=0;i<9;i++){
            double a=Math.PI*(0.08+0.105*i);
            circ(cv,(float)(-Math.cos(a)*headR*fw*0.92),(float)(-Math.sin(a)*headR*0.92)-6,19,hairCol);
        }
        // top cap
        Path cap=new Path();
        cap.moveTo(-headR*fw,-headR*0.28f);
        cap.quadTo(-headR*fw,-headR-10,0,-headR-10);
        cap.quadTo(headR*fw,-headR-10,headR*fw,-headR*0.28f);
        if(style.equals("Spiky")){
            for(int i=4;i>=-4;i--) cap.lineTo(i*headR*fw/4.6f,-headR*0.62f-(Math.abs(i)%2)*16);
        } else {
            cap.quadTo(headR*fw*0.5f,-headR*0.72f,0,-headR*0.66f);
            cap.quadTo(-headR*fw*0.5f,-headR*0.72f,-headR*fw,-headR*0.28f);
        }
        cap.close(); cv.drawPath(cap,fill(hairCol)); cv.drawPath(cap,stroke(0xFF26201C,3f));
        cv.drawArc(-headR*0.55f,-headR-2,headR*0.2f,-headR*0.55f,190,110,false,stroke(0x44FFFFFF,7));
    }
}
