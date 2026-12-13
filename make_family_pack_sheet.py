#!/usr/bin/env python3
from PIL import Image, ImageDraw, ImageFont
import math, os
BASE=os.path.expanduser("~/workspace/your_files/golpo_studio")
FONT=os.path.join(BASE,"project/assets/fonts/HindSiliguri-Bold.ttf")
FONT_R=os.path.join(BASE,"project/assets/fonts/HindSiliguri-Regular.ttf")
OUT=os.path.join(BASE,"character_pack_family_v14.jpg")
OUT2=os.path.join(BASE,"clothing_variants_v14.jpg")
S=2
def C(h): return tuple(int(h[i:i+2],16) for i in (1,3,5))
INK=C("#263238"); SKINS=[C("#f2c29b"),C("#e8b088"),C("#d99a6c"),C("#c98552"),C("#f6cfa8")]

def rr(d,box,r,**kw): d.rounded_rectangle([x*S for x in box],radius=r*S,**kw)
def ell(d,box,**kw): d.ellipse([x*S for x in box],**kw)
def line(d,pts,w,fill): d.line([(x*S,y*S) for x,y in pts],fill=fill,width=int(w*S),joint="curve")
def poly(d,pts,**kw): d.polygon([(x*S,y*S) for x,y in pts],**kw)
def arc(d,box,a,b,w,fill): d.arc([x*S for x in box],a,b,fill=fill,width=int(w*S))

def char(d,cx,ground,h,cfg):
    # h total height px (unscaled coords), cx center, ground y
    skin=cfg.get("skin",SKINS[0]); top=C(cfg["top"]); bottom=C(cfg["bottom"]); hair=C(cfg.get("hair","#1d1d1f"))
    female=cfg.get("f"); old=cfg.get("old"); child=cfg.get("child")
    head_r=h*(0.155 if child else 0.135)
    head_cy=ground-h+head_r
    shoulder_y=head_cy+head_r*0.92
    waist_y=ground-h*0.42
    hip_y=waist_y+h*0.05
    bw=h*0.30  # body width
    # shadow
    ell(d,[cx-bw*0.75,ground-7,cx+bw*0.75,ground+5],fill=C("#dfe5df"))
    outfit=cfg.get("outfit","shirt")
    # long hair behind
    if female and cfg.get("hair_style") in ("long","braid","bun"):
        ell(d,[cx-head_r*1.12,head_cy-head_r*1.05,cx+head_r*1.12,shoulder_y+h*0.20],fill=hair,outline=INK,width=int(1.6*S))
    if cfg.get("hijab"):
        hc=C(cfg["hijab"]); ell(d,[cx-head_r*1.25,head_cy-head_r*1.22,cx+head_r*1.25,shoulder_y+h*0.16],fill=hc,outline=INK,width=int(1.8*S))
    # legs / lower
    if outfit in ("sari","frock","salwar"):
        # skirt / long lower
        poly(d,[(cx-bw*0.42,waist_y),(cx+bw*0.42,waist_y),(cx+bw*0.58,ground-14),(cx-bw*0.58,ground-14)],fill=bottom,outline=INK,width=int(1.8*S))
        if outfit=="sari":
            line(d,[(cx-bw*0.58,ground-24),(cx+bw*0.58,ground-24)],5,C(cfg.get("border","#f2b705")))
            # feet
            ell(d,[cx-bw*0.38,ground-13,cx-3,ground-2],fill=skin,outline=INK,width=int(1.4*S))
            ell(d,[cx+3,ground-13,cx+bw*0.38,ground-2],fill=skin,outline=INK,width=int(1.4*S))
        else:
            for sgn in (-1,1):
                line(d,[(cx+sgn*bw*0.20,ground-34),(cx+sgn*bw*0.20,ground-10)],h*0.055,skin)
                ell(d,[cx+sgn*bw*0.20-bw*0.20,ground-12,cx+sgn*bw*0.20+bw*0.20,ground-1],fill=C(cfg.get("shoes","#7a3b2e")),outline=INK,width=int(1.4*S))
        if outfit=="frock":
            for dx,dy in [(-.25,.55),(0,.62),(.25,.55),(-.15,.75),(.15,.75)]:
                ell(d,[cx+dx*bw-4,ground-h*dy-4,cx+dx*bw+4,ground-h*dy+4],fill=(255,255,255))
    elif outfit=="lungi" or cfg.get("lower")=="lungi":
        poly(d,[(cx-bw*0.44,waist_y),(cx+bw*0.44,waist_y),(cx+bw*0.50,ground-h*0.16),(cx-bw*0.50,ground-h*0.16)],fill=bottom,outline=INK,width=int(1.8*S))
        for i in range(-2,3): line(d,[(cx+i*bw*0.18,waist_y+4),(cx+i*bw*0.20,ground-h*0.17)],1.6,C(cfg.get("border","#ffffff")))
        for sgn in (-1,1):
            line(d,[(cx+sgn*bw*0.22,ground-h*0.16),(cx+sgn*bw*0.22,ground-10)],h*0.055,skin)
            ell(d,[cx+sgn*bw*0.22-bw*0.21,ground-12,cx+sgn*bw*0.22+bw*0.21,ground-1],fill=C(cfg.get("shoes","#5d4037")),outline=INK,width=int(1.4*S))
    else:
        for sgn in (-1,1):
            poly(d,[(cx+sgn*bw*0.05,hip_y),(cx+sgn*bw*0.42,hip_y),(cx+sgn*bw*0.40,ground-12),(cx+sgn*bw*0.08,ground-12)],fill=bottom,outline=INK,width=int(1.8*S))
            ell(d,[cx+sgn*bw*0.24-bw*0.24,ground-13,cx+sgn*bw*0.24+bw*0.24,ground-1],fill=C(cfg.get("shoes","#4e342e")),outline=INK,width=int(1.4*S))
    # arms behind torso sides
    sleeve_long = outfit in ("panjabi","coat","uniform","sari","salwar","shirt_long")
    for sgn in (-1,1):
        sx=cx+sgn*bw*0.46; sy=shoulder_y+8; hx=cx+sgn*bw*0.62; hy=waist_y+h*0.10
        line(d,[(sx,sy),(hx,hy)],h*0.062,INK)
        line(d,[(sx,sy),(hx,hy)],h*0.048, top if sleeve_long else skin)
        if not sleeve_long:
            line(d,[(sx,sy),(cx+sgn*bw*0.56,shoulder_y+h*0.14)],h*0.075,top)
        ell(d,[hx-8,hy-6,hx+8,hy+11],fill=skin,outline=INK,width=int(1.4*S))
    # torso
    torso_bottom = waist_y+h*0.10 if outfit in ("panjabi","coat","frock","salwar") else waist_y+6
    poly(d,[(cx-bw*0.50,shoulder_y),(cx+bw*0.50,shoulder_y),(cx+bw*0.44,torso_bottom),(cx-bw*0.44,torso_bottom)],fill=top,outline=INK,width=int(1.9*S))
    # neckline details
    if outfit=="sari":
        line(d,[(cx-bw*0.42,torso_bottom-4),(cx+bw*0.30,shoulder_y+8)],6,C(cfg.get("border","#f2b705")))
    if outfit in ("panjabi","coat","uniform","shirt","shirt_long"):
        line(d,[(cx,shoulder_y+8),(cx,torso_bottom-8)],2,INK)
        for i in range(3):
            y=shoulder_y+h*0.10+i*h*0.09; ell(d,[cx-3,y-3,cx+3,y+3],fill=INK)
    if outfit=="tshirt":
        arc(d,[cx-16,shoulder_y-4,cx+16,shoulder_y+20],0,180,3,INK)
        line(d,[(cx-bw*0.44,waist_y-2),(cx+bw*0.44,waist_y-2)],7,C("#212121"))
        rr(d,[cx-9,waist_y-8,cx+9,waist_y+4],2,fill=C("#e0e0e0"),outline=INK,width=int(1.4*S))
    if cfg.get("gamcha"):
        poly(d,[(cx+bw*0.18,shoulder_y+4),(cx+bw*0.44,shoulder_y+4),(cx+bw*0.40,waist_y+h*0.14),(cx+bw*0.16,waist_y+h*0.10)],fill=C(cfg["gamcha"]),outline=INK,width=int(1.5*S))
        for i in range(3): line(d,[(cx+bw*0.18,shoulder_y+h*(0.10+i*0.09)),(cx+bw*0.42,shoulder_y+h*(0.08+i*0.09))],2.4,(255,255,255))
    if cfg.get("apron"):
        poly(d,[(cx-bw*0.34,shoulder_y+h*0.08),(cx+bw*0.34,shoulder_y+h*0.08),(cx+bw*0.38,waist_y+h*0.12),(cx-bw*0.38,waist_y+h*0.12)],fill=C(cfg["apron"]),outline=INK,width=int(1.6*S))
    if cfg.get("vest"):
        poly(d,[(cx-bw*0.48,shoulder_y),(cx-bw*0.10,shoulder_y),(cx-bw*0.14,torso_bottom),(cx-bw*0.44,torso_bottom)],fill=C(cfg["vest"]),outline=INK,width=int(1.5*S))
        poly(d,[(cx+bw*0.48,shoulder_y),(cx+bw*0.10,shoulder_y),(cx+bw*0.14,torso_bottom),(cx+bw*0.44,torso_bottom)],fill=C(cfg["vest"]),outline=INK,width=int(1.5*S))
    if outfit=="coat":
        poly(d,[(cx-18,shoulder_y),(cx,shoulder_y+h*0.16),(cx+18,shoulder_y)],fill=C(cfg.get("inner","#90caf9")),outline=INK,width=int(1.5*S))
        
        if cfg.get("inner")=="#90caf9": arc(d,[cx-24,shoulder_y+16,cx+24,shoulder_y+h*0.24],20,160,4,INK)
        ell(d,[cx+14,shoulder_y+h*0.20,cx+30,shoulder_y+h*0.20+16],fill=C("#78909c"),outline=INK,width=int(1.5*S)) if cfg.get("inner")=="#90caf9" else None
    if cfg.get("badge"):
        ell(d,[cx+bw*0.20,shoulder_y+h*0.10,cx+bw*0.20+18,shoulder_y+h*0.10+18],fill=C("#ffd54f"),outline=INK,width=int(1.5*S))
    if cfg.get("tape"):
        line(d,[(cx-bw*0.30,shoulder_y+6),(cx+bw*0.34,waist_y)],7,C("#fdd835"))
        line(d,[(cx-bw*0.30,shoulder_y+6),(cx+bw*0.34,waist_y)],1.5,INK)
    if cfg.get("book"):
        rr(d,[cx+bw*0.28,waist_y-6,cx+bw*0.28+42,waist_y+48],4,fill=C(cfg["book"]),outline=INK,width=int(1.8*S))
        line(d,[ (cx+bw*0.28+8,waist_y+10),(cx+bw*0.28+34,waist_y+10)],2.5,(255,255,255))
    if cfg.get("stick"):
        line(d,[(cx-bw*0.66,waist_y),(cx-bw*0.70,ground-4)],5,C("#6d4c41"))
        arc(d,[cx-bw*0.80,waist_y-18,cx-bw*0.52,waist_y+10],90,270,5,C("#6d4c41"))
    # ears + head
    for sgn in (-1,1): ell(d,[cx+sgn*head_r-9,head_cy-8,cx+sgn*head_r+9,head_cy+12],fill=skin,outline=INK,width=int(1.5*S))
    ell(d,[cx-head_r,head_cy-head_r,cx+head_r,head_cy+head_r],fill=skin,outline=INK,width=int(1.9*S))
    # hair / headwear
    hs=cfg.get("hair_style","short")
    if cfg.get("hijab"):
        hc=C(cfg["hijab"]); arc(d,[cx-head_r*1.08,head_cy-head_r*1.15,cx+head_r*1.08,head_cy+head_r*0.75],180,360,head_r*0.42,hc)
        arc(d,[cx-head_r*0.92,head_cy-head_r*1.02,cx+head_r*0.92,head_cy+head_r*0.55],180,360,2.2,INK)
    elif cfg.get("tupi"):
        poly(d,[(cx-head_r*0.82,head_cy-head_r*0.42),(cx-head_r*0.70,head_cy-head_r*1.08),(cx+head_r*0.70,head_cy-head_r*1.08),(cx+head_r*0.82,head_cy-head_r*0.42)],fill=(255,255,255),outline=INK,width=int(1.8*S))
        for i in range(-2,3): line(d,[(cx+i*head_r*0.28,head_cy-head_r*1.0),(cx+i*head_r*0.30,head_cy-head_r*0.55)],1.6,C("#b0bec5"))
    elif cfg.get("hat")=="straw":
        ell(d,[cx-head_r*1.55,head_cy-head_r*0.78,cx+head_r*1.55,head_cy-head_r*0.28],fill=C("#f6d365"),outline=INK,width=int(1.8*S))
        poly(d,[(cx-head_r*0.75,head_cy-head_r*0.62),(cx-head_r*0.55,head_cy-head_r*1.25),(cx+head_r*0.55,head_cy-head_r*1.25),(cx+head_r*0.75,head_cy-head_r*0.62)],fill=C("#f9e07a"),outline=INK,width=int(1.8*S))
        line(d,[(cx-head_r*0.68,head_cy-head_r*0.78),(cx+head_r*0.68,head_cy-head_r*0.78)],8,C("#2e7d32"))
    elif cfg.get("hat") in ("police","cap","helmet","nurse"):
        col=C(cfg.get("hat_color","#1a237e"))
        arc(d,[cx-head_r,head_cy-head_r*1.15,cx+head_r,head_cy+head_r*0.25],180,360,head_r*0.55,col)
        if cfg["hat"]=="helmet": line(d,[(cx-head_r*1.08,head_cy-head_r*0.48),(cx+head_r*1.08,head_cy-head_r*0.48)],9,col)
        elif cfg["hat"]=="nurse":
            rr(d,[cx-head_r*0.55,head_cy-head_r*1.22,cx+head_r*0.55,head_cy-head_r*0.72],6,fill=(255,255,255),outline=INK,width=int(1.6*S))
            line(d,[(cx,head_cy-head_r*1.14),(cx,head_cy-head_r*0.80)],6,C("#e53935")); line(d,[(cx-11,head_cy-head_r*0.97),(cx+11,head_cy-head_r*0.97)],6,C("#e53935"))
        else:
            ell(d,[cx-head_r*1.05,head_cy-head_r*0.62,cx+head_r*1.05,head_cy-head_r*0.30],fill=col,outline=INK,width=int(1.6*S))
            if cfg["hat"]=="police": ell(d,[cx-8,head_cy-head_r*0.98,cx+8,head_cy-head_r*0.98+16],fill=C("#ffd54f"),outline=INK,width=int(1.4*S))
    elif hs=="bun":
        ell(d,[cx-17,head_cy-head_r*1.32,cx+17,head_cy-head_r*0.82],fill=hair,outline=INK,width=int(1.6*S))
        arc(d,[cx-head_r,head_cy-head_r*1.12,cx+head_r,head_cy+head_r*0.35],180,360,head_r*0.42,hair)
    elif hs in ("long","braid"):
        arc(d,[cx-head_r*1.02,head_cy-head_r*1.14,cx+head_r*1.02,head_cy+head_r*0.30],180,360,head_r*0.46,hair)
        if hs=="braid":
            for i in range(4): ell(d,[cx+head_r*0.72,head_cy+10+i*24,cx+head_r*0.72+24,head_cy+34+i*24],fill=hair,outline=INK,width=int(1.3*S))
        if cfg.get("flower"):
            for dx,dy in [(0,-8),(-8,0),(8,0),(0,8)]:
                ell(d,[cx-head_r*0.62+dx-6,head_cy-head_r*0.78+dy-6,cx-head_r*0.62+dx+6,head_cy-head_r*0.78+dy+6],fill=C("#fdd835"),outline=INK,width=int(1.1*S))
    elif hs=="bald":
        arc(d,[cx-head_r*0.9,head_cy-head_r*0.95,cx-head_r*0.25,head_cy-head_r*0.25],150,250,7,hair)
        arc(d,[cx+head_r*0.25,head_cy-head_r*0.95,cx+head_r*0.9,head_cy-head_r*0.25],290,30,7,hair)
    elif hs=="baby":
        arc(d,[cx-16,head_cy-head_r*1.02,cx+20,head_cy-head_r*0.55],180,340,5,hair)
    else:
        # neat swoop
        poly(d,[(cx-head_r,head_cy-head_r*0.30),(cx-head_r*0.92,head_cy-head_r*0.95),(cx-head_r*0.2,head_cy-head_r*1.12),(cx+head_r*0.78,head_cy-head_r*1.02),(cx+head_r,head_cy-head_r*0.38),(cx+head_r*0.55,head_cy-head_r*0.62),(cx-head_r*0.15,head_cy-head_r*0.55),(cx-head_r*0.72,head_cy-head_r*0.48)],fill=hair,outline=INK,width=int(1.6*S))
    # beard / moustache
    if cfg.get("beard"):
        bc=C(cfg["beard"])
        poly(d,[(cx-head_r*0.78,head_cy+head_r*0.18),(cx+head_r*0.78,head_cy+head_r*0.18),(cx+head_r*0.55,head_cy+head_r*1.18),(cx,head_cy+head_r*1.38),(cx-head_r*0.55,head_cy+head_r*1.18)],fill=bc,outline=INK,width=int(1.6*S))
    if cfg.get("moustache"):
        arc(d,[cx-24,head_cy+head_r*0.34,cx,head_cy+head_r*0.62],200,340,6,C(cfg["moustache"]))
        arc(d,[cx,head_cy+head_r*0.34,cx+24,head_cy+head_r*0.62],200,340,6,C(cfg["moustache"]))
    # face
    ey=head_cy+head_r*0.05; ex=head_r*0.38
    for sgn in (-1,1):
        arc(d,[cx+sgn*ex-17,ey-head_r*0.52,cx+sgn*ex+17,ey-head_r*0.18],200,340,5,hair if not old else C("#eeeeee"))
        ell(d,[cx+sgn*ex-15,ey-17,cx+sgn*ex+15,ey+19],fill=(255,255,255),outline=INK,width=int(1.7*S))
        ell(d,[cx+sgn*ex-8,ey-8,cx+sgn*ex+8,ey+11],fill=C("#263238"))
        ell(d,[cx+sgn*ex-4,ey-6,cx+sgn*ex+2,ey],fill=(255,255,255))
        if female:
            line(d,[(cx+sgn*ex+sgn*13,ey-14),(cx+sgn*ex+sgn*19,ey-20)],2.5,INK)
    if cfg.get("glasses"):
        for sgn in (-1,1): ell(d,[cx+sgn*ex-20,ey-21,cx+sgn*ex+20,ey+23],outline=INK,width=int(2.4*S))
        line(d,[(cx-ex+20,ey-4),(cx+ex-20,ey-4)],2.4,INK)
    arc(d,[cx-7,head_cy+head_r*0.28,cx+9,head_cy+head_r*0.52],300,80,2.2,C("#b26a45"))
    if not cfg.get("beard"):
        arc(d,[cx-16,head_cy+head_r*0.42,cx+16,head_cy+head_r*0.78],25,155,3,C("#8d4e3a"))
    else:
        arc(d,[cx-13,head_cy+head_r*0.48,cx+13,head_cy+head_r*0.78],25,155,3,C("#8d4e3a"))
    if cfg.get("tip"):
        ell(d,[cx-6,head_cy-head_r*0.42,cx+6,head_cy-head_r*0.42+12],fill=C("#c62828"),outline=INK,width=int(1.2*S))
    if old:
        arc(d,[cx-head_r*0.55,head_cy-head_r*0.30,cx+head_r*0.55,head_cy+head_r*0.10],210,330,1.8,C("#c48b63"))
    if cfg.get("earring"):
        for sgn in (-1,1): ell(d,[cx+sgn*head_r-4,head_cy+12,cx+sgn*head_r+4,head_cy+20],fill=C("#fdd835"),outline=INK,width=int(1.1*S))

# name, cfg, height factor
FAMILY=[
 ("দাদা",dict(outfit="panjabi",top="#f5efe0",bottom="#e8e0cc",tupi=1,beard="#f5f5f5",stick=1,old=1,skin=SKINS[0]),0.96),
 ("দাদি",dict(f=1,outfit="sari",top="#7b1fa2",bottom="#6a1b9a",border="#f2b705",hair="#e0e0e0",hair_style="bun",old=1,glasses=1,skin=SKINS[4]),0.90),
 ("নানা",dict(outfit="panjabi",top="#c8e6c9",bottom="#a5d6a7",tupi=1,beard="#eeeeee",glasses=1,old=1,skin=SKINS[1]),0.95),
 ("নানি",dict(f=1,outfit="sari",top="#00838f",bottom="#006064",border="#ffcc80",hair="#eceff1",hair_style="bun",old=1,skin=SKINS[0]),0.89),
 ("বাবা",dict(outfit="shirt_long",top="#1565c0",bottom="#37474f",moustache="#212121",skin=SKINS[1]),1.0),
 ("মা",dict(f=1,outfit="sari",top="#ad1457",bottom="#880e4f",border="#f2b705",hair_style="bun",tip=1,earring=1,skin=SKINS[4]),0.96),
 ("চাচা",dict(outfit="panjabi",top="#ef6c00",bottom="#fff3e0",beard="#212121",skin=SKINS[2]),0.99),
 ("চাচি",dict(f=1,outfit="salwar",top="#26a69a",bottom="#00695c",hijab="#80cbc4",skin=SKINS[0]),0.95),
 ("মামা",dict(outfit="tshirt",top="#43a047",bottom="#283593",skin=SKINS[1]),0.99),
 ("মামি",dict(f=1,outfit="sari",top="#fb8c00",bottom="#e65100",border="#fff176",hair_style="long",earring=1,skin=SKINS[4]),0.95),
 ("খালা",dict(f=1,outfit="salwar",top="#8e24aa",bottom="#4a148c",hair_style="long",earring=1,skin=SKINS[0]),0.96),
 ("ফুফু",dict(f=1,outfit="sari",top="#3949ab",bottom="#1a237e",border="#ff8a65",hair_style="bun",skin=SKINS[1]),0.95),
 ("ভাই",dict(outfit="tshirt",top="#e53935",bottom="#263238",skin=SKINS[1]),0.97),
 ("বোন",dict(f=1,outfit="salwar",top="#ec407a",bottom="#ad1457",hair_style="braid",flower=1,skin=SKINS[4]),0.93),
 ("ছেলে",dict(outfit="tshirt",top="#1e40d8",bottom="#1a237e",child=1,skin=SKINS[0]),0.78),
 ("মেয়ে",dict(f=1,outfit="frock",top="#f06292",bottom="#ec407a",hair_style="braid",flower=1,child=1,skin=SKINS[4]),0.76),
 ("শিশু",dict(outfit="tshirt",top="#fdd835",bottom="#fb8c00",hair_style="baby",child=1,skin=SKINS[4]),0.55),
 ("কিশোর",dict(outfit="shirt",top="#00acc1",bottom="#37474f",skin=SKINS[1]),0.89),
 ("কিশোরী",dict(f=1,outfit="salwar",top="#7e57c2",bottom="#4527a0",hair_style="braid",flower=1,skin=SKINS[0]),0.87),
 ("বৃদ্ধ",dict(outfit="panjabi",top="#d7ccc8",bottom="#bcaaa4",hair="#f5f5f5",hair_style="bald",beard="#f5f5f5",stick=1,old=1,skin=SKINS[2]),0.92),
 ("বৃদ্ধা",dict(f=1,outfit="sari",top="#90a4ae",bottom="#607d8b",border="#eceff1",hair="#f5f5f5",hair_style="bun",stick=1,old=1,glasses=1,skin=SKINS[0]),0.87),
]
PROF=[
 ("কৃষক",dict(outfit="shirt",top="#43a047",bottom="#558b2f",lower="lungi",hat="straw",gamcha="#e53935",skin=SKINS[2]),0.97),
 ("ডাক্তার",dict(outfit="coat",top="#ffffff",bottom="#37474f",inner="#90caf9",glasses=1,skin=SKINS[0]),1.0),
 ("শিক্ষক",dict(outfit="shirt_long",top="#6d4c41",bottom="#263238",glasses=1,book="#1565c0",moustache="#212121",skin=SKINS[1]),0.99),
 ("পুলিশ",dict(outfit="uniform",top="#1a3a6b",bottom="#12294d",hat="police",hat_color="#1a3a6b",badge=1,skin=SKINS[2]),1.0),
 ("দোকানদার",dict(outfit="panjabi",top="#00897b",bottom="#e0f2f1",apron="#ffecb3",beard="#212121",skin=SKINS[1]),0.97),
 ("রিকশাওয়ালা",dict(outfit="shirt",top="#fb8c00",bottom="#6a1b9a",lower="lungi",gamcha="#c62828",skin=SKINS[3]),0.96),
 ("নার্স",dict(f=1,outfit="salwar",top="#e3f2fd",bottom="#1565c0",hat="nurse",hair_style="bun",skin=SKINS[4]),0.95),
 ("ইমাম",dict(outfit="panjabi",top="#ffffff",bottom="#f5f5f5",tupi=1,beard="#212121",vest="#004d40",skin=SKINS[0]),0.99),
 ("জেলে",dict(outfit="shirt",top="#0288d1",bottom="#01579b",lower="lungi",hat="straw",gamcha="#fdd835",skin=SKINS[3]),0.96),
 ("দর্জি",dict(outfit="shirt_long",top="#5e35b1",bottom="#311b92",tape=1,glasses=1,skin=SKINS[1]),0.97),
 ("ড্রাইভার",dict(outfit="shirt",top="#fdd835",bottom="#37474f",hat="cap",hat_color="#212121",skin=SKINS[2]),0.98),
 ("মিস্ত্রি",dict(outfit="tshirt",top="#ef6c00",bottom="#4e342e",hat="helmet",hat_color="#fdd835",vest="#fb8c00",skin=SKINS[3]),0.98),
]

def sheet(items,cols,path,title,subtitle=None):
    cell_w,cell_h=380,500; pad=28; header=130
    rows=math.ceil(len(items)/cols)
    W=pad*2+cols*cell_w+(cols-1)*18; H=header+rows*cell_h+(rows-1)*18+pad
    img=Image.new("RGB",(W*S,H*S),C("#eef3ec")); d=ImageDraw.Draw(img)
    ft=ImageFont.truetype(FONT,46*S); fs=ImageFont.truetype(FONT_R,30*S); fl=ImageFont.truetype(FONT,38*S)
    rr(d,[W/2-700,18,W/2+700,96],40,fill=C("#063d2a"))
    d.text((W*S/2,57*S),title,font=ft,fill=C("#ffd54f"),anchor="mm")
    if subtitle: d.text((W*S/2,112*S),subtitle,font=fs,fill=C("#33691e"),anchor="mm")
    for i,(name,cfg,hf) in enumerate(items):
        r,c=divmod(i,cols); x=pad+c*(cell_w+18); y=header+r*(cell_h+18)
        rr(d,[x,y,x+cell_w,y+cell_h],26,fill=(255,255,255),outline=C("#c8d6c5"),width=int(2*S))
        char(d,x+cell_w/2,y+cell_h-78,360*hf,cfg)
        d.text(((x+cell_w/2)*S,(y+cell_h-38)*S),name,font=fl,fill=C("#063d2a"),anchor="mm")
    img=img.resize((W,H),Image.LANCZOS); img.save(path,quality=92); print(path,img.size,len(items))

sheet(FAMILY+PROF,6,OUT,"Golpo Studio — যৌথ ফ্যামিলি + পেশা Character Pack","প্রত্যেকের আলাদা পোশাক ও রং  •  মোট ৩৩ জন")

# Clothing variants: 4 characters x 4 outfits
def variant(base,**kw):
    c=dict(base); c.update(kw); return c
rafi=dict(outfit="tshirt",top="#1e40d8",bottom="#1a237e",child=1,skin=SKINS[0])
ma=dict(f=1,outfit="sari",top="#ad1457",bottom="#880e4f",border="#f2b705",hair_style="bun",tip=1,earring=1,skin=SKINS[4])
baba=dict(outfit="shirt_long",top="#1565c0",bottom="#37474f",moustache="#212121",skin=SKINS[1])
dadi=dict(f=1,outfit="sari",top="#7b1fa2",bottom="#6a1b9a",border="#f2b705",hair="#e0e0e0",hair_style="bun",old=1,glasses=1,skin=SKINS[4])
VAR=[
 ("ছেলে — নীল টি-শার্ট",rafi,0.82),
 ("ছেলে — লাল পাঞ্জাবি",variant(rafi,outfit="panjabi",top="#c62828",bottom="#fff8e1"),0.82),
 ("ছেলে — স্কুল ড্রেস",variant(rafi,outfit="shirt",top="#ffffff",bottom="#1a3a6b"),0.82),
 ("ছেলে — সবুজ শার্ট+লুঙ্গি",variant(rafi,outfit="shirt",top="#2e7d32",bottom="#6a1b9a",lower="lungi",gamcha="#fdd835"),0.82),
 ("মা — গোলাপি শাড়ি",ma,0.96),
 ("মা — সবুজ শাড়ি",variant(ma,top="#2e7d32",bottom="#1b5e20",border="#ffcc80"),0.96),
 ("মা — নীল সালোয়ার",variant(ma,outfit="salwar",top="#1565c0",bottom="#0d47a1"),0.96),
 ("মা — হিজাবসহ",variant(ma,outfit="salwar",top="#6a1b9a",bottom="#4a148c",hijab="#ba68c8",tip=None),0.96),
 ("বাবা — নীল শার্ট",baba,1.0),
 ("বাবা — সাদা পাঞ্জাবি",variant(baba,outfit="panjabi",top="#ffffff",bottom="#eceff1",tupi=1),1.0),
 ("বাবা — খয়েরি কোট",variant(baba,outfit="coat",top="#4e342e",bottom="#263238",inner="#ffecb3"),1.0),
 ("বাবা — লুঙ্গি+গামছা",variant(baba,outfit="shirt",top="#00897b",bottom="#283593",lower="lungi",gamcha="#e53935"),1.0),
 ("দাদি — বেগুনি শাড়ি",dadi,0.90),
 ("দাদি — সাদা শাড়ি",variant(dadi,top="#eceff1",bottom="#cfd8dc",border="#90a4ae"),0.90),
 ("দাদি — মেরুন শাড়ি",variant(dadi,top="#880e4f",bottom="#560027",border="#ffd54f"),0.90),
 ("দাদি — হিজাবসহ",variant(dadi,outfit="salwar",top="#00695c",bottom="#004d40",hijab="#80cbc4"),0.90),
]
# remove None tip handling: tip None is falsy fine
sheet(VAR,4,OUT2,"পোশাক Change — একই চরিত্র, আলাদা পোশাক","বড় গল্পে প্রত্যেক চরিত্রের পোশাক/রং বদলানো যাবে")
