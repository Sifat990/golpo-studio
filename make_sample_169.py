#!/usr/bin/env python3
"""Golpo Studio v0.4 proof renders (PIL mirror of app Renderer):
16:9 sample video, 4-scene sheet, UI design screenshots."""
import math, subprocess, wave, os
import numpy as np
from PIL import Image, ImageDraw, ImageFont
BASE = os.path.expanduser('~/workspace/your_files/golpo_studio')
src = open(f'{BASE}/make_sample.py').read()
seg = src[src.index('def grad'):src.index('# sample video')]
g = {'math': math, 'Image': Image, 'ImageDraw': ImageDraw, 'ImageFont': ImageFont, 'W': 720, 'H': 1280}
exec(seg, g)
grad, cloud, house, character = g['grad'], g['cloud'], g['house'], g['character']

FONTS = f'{BASE}/project/assets/fonts'
def F(name, size): return ImageFont.truetype(f'{FONTS}/{name}', size)
f_cap = F('BalooDa2.ttf', 37); f_name = F('HindSiliguri-Bold.ttf', 30); f_title = F('BalooDa2.ttf', 27)

def tree(d, x, y, s, t):
    sway = math.sin(t*.9+x*.05)*4*s
    d.ellipse([x-70*s, y-8*s, x+70*s, y+12*s], fill=(60,90,40))
    for i in (-1,0,1): d.line([(x+i*6*s,y-26*s),(x+i*30*s,y+2*s)], fill=(78,46,23), width=max(1,int(8*s)))
    d.polygon([(x-16*s,y),(x-6*s,y-132*s),(x+8*s,y-132*s),(x+18*s,y)], fill=(107,66,38))
    d.polygon([(x+2*s,y),(x+8*s,y-132*s),(x+18*s,y)], fill=(62,36,18))
    for i in range(4): d.line([(x-8*s+i*6*s,y-10*s),(x-5*s+i*5*s,y-110*s)], fill=(64,42,18), width=max(1,int(2.6*s)))
    d.line([(x,y-112*s),(x-54*s,y-168*s)], fill=(93,58,31), width=max(1,int(10*s)))
    d.line([(x+2*s,y-120*s),(x+58*s,y-176*s)], fill=(93,58,31), width=max(1,int(10*s)))
    blobs=[(-58,-168,52,0),(58,-168,52,0),(0,-196,66,0),(-84,-140,40,0),(84,-140,40,0),
           (-46,-196,50,1),(48,-200,50,1),(0,-232,58,1),(-78,-172,40,1),(78,-174,40,1),
           (-30,-228,44,2),(34,-236,42,2),(2,-262,46,2),(-62,-206,34,2),(64,-210,32,2),
           (-16,-256,30,3),(28,-262,26,3),(0,-284,28,3)]
    cols=[(20,83,45),(30,107,52),(46,139,71),(87,178,94)]
    for dx,dy,r,lv in blobs:
        cx=x+sway*(0.4+lv*0.25)+dx*s; cy=y+dy*s; rr=r*s
        d.ellipse([cx-rr,cy-rr*.88,cx+rr,cy+rr*.88], fill=cols[lv])
        d.ellipse([cx-rr*.7,cy-rr*.8,cx+rr*.3,cy-rr*.1], fill=tuple(min(255,int(c*1.18)) for c in cols[lv]))
    for i in range(46):
        lx=x+sway+(((i*53)%190)-95)*s; ly=y-(138+(i*37)%150)*s
        d.ellipse([lx-3*s,ly-3*s,lx+3*s,ly+3*s], fill=(156,204,101) if i%3==0 else (67,160,71))
    for i in range(8):
        fx=x+sway+((i*41)%130-65)*s; fy=y-(150+(i*31)%105)*s
        d.ellipse([fx-6.5*s,fy-6.5*s,fx+6.5*s,fy+6.5*s], fill=(255,112,67))
        d.ellipse([fx-4*s,fy-4*s,fx-1*s,fy-1*s], fill=(255,204,188))

def bush(d,x,y,s,t,base=(30,107,52)):
    sway=math.sin(t*1.3+x*.07)*2*s
    for i,(dx,dy,r) in enumerate([(-42,-16,34),(0,-30,42),(42,-16,34),(-20,-38,32),(22,-40,30),(0,-52,28)]):
        cx,cy,rr=x+sway+dx*s,y+dy*s,r*s
        c=tuple(min(255,int(v*(0.85+i*0.07))) for v in base)
        d.ellipse([cx-rr,cy-rr*.8,cx+rr,cy+rr*.8],fill=c)
    for i in range(16):
        lx=x+sway+(((i*37)%110)-55)*s; ly=y-(12+(i*23)%52)*s
        d.ellipse([lx-2.6*s,ly-2.6*s,lx+2.6*s,ly+2.6*s],fill=(174,213,129))
        if i%4==0: d.ellipse([lx+2*s,ly-8*s,lx+10*s,ly],fill=(244,143,177) if i%8==0 else (255,245,157))

def distant(d,x,y,s,col=(111,168,107)):
    d.rectangle([x-3*s,y-34*s,x+3*s,y],fill=tuple(int(c*.75) for c in col))
    d.ellipse([x-34*s,y-96*s,x+34*s,y-30*s],fill=col)
    d.ellipse([x-22*s,y-112*s,x+24*s,y-52*s],fill=tuple(min(255,int(c*1.12)) for c in col))

def sun_glow(d,x,y,r,t):
    for i in range(5,0,-1):
        rr=r*(1+i*.55); d.ellipse([x-rr,y-rr,x+rr,y+rr],fill=(255,236,170))
    for i in range(12):
        a=i*math.pi/6+t*.05
        d.line([(x+math.cos(a)*(r+8),y+math.sin(a)*(r+8)),(x+math.cos(a)*(r+26),y+math.sin(a)*(r+26))],fill=(255,213,79),width=6)
    d.ellipse([x-r,y-r,x+r,y+r],fill=(255,193,7)); d.ellipse([x-r*.7,y-r*.7,x+r*.1,y+r*.1],fill=(255,241,118))

def grass(d,LW,LH,top,t,n=90):
    span=max(60,LH-top-14)
    for i in range(n):
        x=(i*167+23)%LW; y=top+(i*89)%int(span); sc=.7+(y-top)/span*.9
        sway=math.sin(t*2+i)*3*sc
        d.line([(x,y),(x-5*sc+sway,y-19*sc)],fill=(46,125,50),width=max(1,int(3*sc)))
        d.line([(x+6*sc,y),(x+11*sc+sway,y-16*sc)],fill=(67,160,71),width=max(1,int(3*sc)))
        if i%3==0:
            col=[(233,30,99),(255,235,59),(255,255,255)][(i//3)%3]
            for k in range(5):
                a=k*math.pi*2/5
                d.ellipse([x+3*sc+math.cos(a)*6*sc-5*sc,y-26*sc+math.sin(a)*6*sc-5*sc,
                           x+3*sc+math.cos(a)*6*sc+5*sc,y-26*sc+math.sin(a)*6*sc+5*sc],fill=col)
            d.ellipse([x-1*sc,y-30*sc,x+7*sc,y-22*sc],fill=(255,152,0))

def light_wash(img):
    ov=Image.new('RGBA',img.size,(0,0,0,0)); d=ImageDraw.Draw(ov)
    LW,LH=img.size
    for i in range(24):
        a=int(26*(1-i/24)); d.polygon([(0,0),(LW*(0.25+i*0.035),0),(0,LH*(0.35+i*0.04))],fill=(255,243,196,a))
    img.paste(Image.alpha_composite(img.convert('RGBA'),ov).convert('RGB'),(0,0))

def scene_land(d, LW, LH, scene, t):
    HZ=LH*.52
    if scene==1:
        floorY=LH*.70
        grad(d,(0,0,LW,floorY),(249,236,210),(230,198,156))
        for x in range(0,LW,92): d.line([(x,0),(x,floorY)],fill=(222,196,160),width=3)
        d.ellipse([LW*.5-190,-120,LW*.5+190,190],fill=(255,240,190))
        d.line([(LW*.5,0),(LW*.5,LH*.07)],fill=(78,52,46),width=5)
        d.polygon([(LW*.5-52,LH*.14),(LW*.5+52,LH*.14),(LW*.5,LH*.055)],fill=(194,24,91))
        d.ellipse([LW*.5-13,LH*.14-13,LW*.5+13,LH*.14+13],fill=(255,245,157))
        grad(d,(0,floorY,LW,LH),(199,154,107),(122,90,68))
        for i in range(6):
            y=floorY+(LH-floorY)*(i+1)/6; d.line([(0,y),(LW,y)],fill=(107,74,51),width=3)
        for i in range(-4,5): d.line([(LW/2+i*LW*.09,floorY),(LW/2+i*LW*.20,LH)],fill=(150,110,80),width=3)
        d.rectangle([0,floorY-14,LW,floorY],fill=(141,110,99))
        wx,wy,ww,wh=LW*.06,LH*.15,LW*.20,LH*.34
        d.polygon([(wx,wy+wh),(wx+ww,wy+wh),(wx+ww+LW*.16,LH),(wx+LW*.05,LH)],fill=(246,226,180))
        grad(d,(wx,wy,wx+ww,wy+wh),(129,212,250),(225,245,254))
        sun_glow(d,wx+ww*.74,wy+wh*.24,26,t)
        d.ellipse([wx,wy+wh*.72,wx+ww,wy+wh],fill=(102,187,106))
        tree(d,wx+ww*.28,wy+wh*.94,.42,t); distant(d,wx+ww*.82,wy+wh*.86,.5,(67,160,71))
        d.rectangle([wx,wy,wx+ww,wy+wh],outline=(109,76,65),width=11)
        d.line([(wx+ww/2,wy),(wx+ww/2,wy+wh)],fill=(109,76,65),width=7)
        d.line([(wx,wy+wh/2),(wx+ww,wy+wh/2)],fill=(109,76,65),width=7)
        for k in range(2):
            cx0=wx-20 if k==0 else wx+ww+20; dir=1 if k==0 else -1
            d.polygon([(cx0,wy-22),(cx0+dir*50,wy-22),(cx0+dir*42,wy+wh+22),(cx0,wy+wh+22)],fill=(194,24,91))
            d.ellipse([cx0+dir*30-8,wy+wh*.62-8,cx0+dir*30+8,wy+wh*.62+8],fill=(255,213,79))
        d.line([(wx-30,wy-26),(wx+ww+30,wy-26)],fill=(78,52,46),width=7)
        clx,cly=LW*.40,LH*.20
        d.ellipse([clx-50,cly-50,clx+50,cly+50],fill=(255,255,255),outline=(93,64,55),width=8)
        for i in range(12):
            a=i*math.pi/6; d.ellipse([clx+math.sin(a)*40-3,cly-math.cos(a)*40-3,clx+math.sin(a)*40+3,cly-math.cos(a)*40+3],fill=(93,64,55))
        d.line([(clx,cly),(clx,cly-32)],fill=(38,50,56),width=6); d.line([(clx,cly),(clx+27,cly+13)],fill=(38,50,56),width=5)
        d.ellipse([clx-6,cly-6,clx+6,cly+6],fill=(211,47,47))
        px,py,pw,ph=LW*.56,LH*.13,LW*.13,LH*.17
        grad(d,(px,py,px+pw,py+ph),(255,248,225),(255,236,179)); d.rectangle([px,py,px+pw,py+ph],outline=(141,110,99),width=9)
        d.polygon([(px+6,py+ph-6),(px+pw*.42,py+ph*.36),(px+pw*.78,py+ph-6)],fill=(102,187,106))
        d.polygon([(px+pw*.45,py+ph-6),(px+pw*.72,py+ph*.52),(px+pw-6,py+ph-6)],fill=(67,160,71))
        bx,bw=LW*.80,LW*.15
        grad(d,(bx,LH*.34,bx+bw,floorY),(121,85,72),(78,52,46))
        cols=[(211,47,47),(25,118,210),(56,142,60),(251,192,45),(123,31,162),(0,151,167)]
        for sh in range(3):
            sy=LH*.34+(floorY-LH*.34)*(sh+1)/3
            d.rectangle([bx+8,sy-10,bx+bw-8,sy],fill=(62,39,35))
            bh=(floorY-LH*.34)/3-26
            for i in range(6):
                bxx=bx+14+i*(bw-28)/6
                grad(d,(bxx,sy-10-bh+(i%3)*7,bxx+(bw-40)/6,sy-10),cols[(i+sh)%6],tuple(int(c*.7) for c in cols[(i+sh)%6]))
        plx=LW*.70
        d.polygon([(plx-38,floorY),(plx+38,floorY),(plx+24,floorY-66),(plx-24,floorY-66)],fill=(216,67,21))
        for i in range(7):
            a=-math.pi/2+(i-3)*.40; exx=plx+math.cos(a)*76; eyy=floorY-58+math.sin(a)*92
            d.line([(plx,floorY-58),(exx,eyy)],fill=(46,125,50),width=8)
            d.ellipse([exx-13,eyy-9,exx+13,eyy+9],fill=(67,160,71))
        d.ellipse([LW*.13,LH*.80,LW*.87,LH*.90],fill=(194,24,91))
        d.ellipse([LW*.19,LH*.822,LW*.81,LH*.878],fill=(173,20,87))
        d.ellipse([LW*.25,LH*.838,LW*.75,LH*.862],outline=(255,213,79),width=3)
    elif scene==2:
        grad(d,(0,0,LW,HZ+60),(79,195,247),(225,245,254))
        sun_glow(d,LW-118,112,48,t); cloud(d,LW*.04,92,1.1,t); cloud(d,LW*.42,58,.85,t); cloud(d,LW*.68,120,.7,t)
        d.ellipse([-LW*.15,HZ-120,LW*.55,HZ+60],fill=(165,214,167)); d.ellipse([LW*.45,HZ-140,LW*1.15,HZ+60],fill=(129,199,132))
        for x in range(-20,LW+40,64): distant(d,x+((x//64)%2)*18,HZ+14,.55+((x//64)%3)*.16,(85,139,47))
        grad(d,(0,HZ,LW,HZ+LH*.10),(124,179,66),(85,139,47))
        house(d,LW*.44,HZ+LH*.075,175,(255,236,179),(183,28,28))
        tree(d,LW*.10,HZ+LH*.09,1.05,t); tree(d,LW*.90,HZ+LH*.085,1.18,t); tree(d,LW*.27,HZ+LH*.07,.8,t); tree(d,LW*.70,HZ+LH*.07,.85,t)
        wTop,wBot=HZ+LH*.085,LH*.86
        d.ellipse([-LW*.08,wTop,LW*1.08,wBot+LH*.10],fill=(2,119,189))
        d.ellipse([-LW*.08,wTop,LW*1.08,wBot],fill=(41,182,246))
        d.ellipse([LW*.06,wTop+26,LW*.94,wBot-8],fill=(100,200,250))
        for i in range(7):
            gy=wTop+34+i*(wBot-wTop)/7.5; gw=26+i*13; off=math.sin(t*2.2+i*1.7)*12
            d.line([(LW-118-gw+off,gy),(LW-118+gw+off,gy)],fill=(255,245,157),width=5)
        for i in range(6):
            y=wTop+52+i*(wBot-wTop)/6.5; off=math.sin(t*1.5+i)*16
            d.arc([LW*.12+off,y,LW*.44+off,y+34],15,165,fill=(255,255,255),width=4)
            d.arc([LW*.56-off,y+20,LW*.86-off,y+50],15,165,fill=(220,245,255),width=4)
        for i in range(5):
            lx=LW*(.16+i*.68/4); ly=wTop+(wBot-wTop)*(.34+(i%2)*.30)
            d.ellipse([lx-44,ly-14,lx+44,ly+16],fill=(46,125,50)); d.ellipse([lx-36,ly-11,lx+30,ly+10],fill=(67,160,71))
            for k in range(-2,3): d.ellipse([lx+k*11-9,ly-36+abs(k)*7,lx+k*11+9,ly-6],fill=(244,143,177))
            d.ellipse([lx-7,ly-26,lx+7,ly-12],fill=(255,213,79))
        dx=math.sin(t*.5)*24; dy=wTop+(wBot-wTop)*.22; duckX=LW*.68+dx
        d.arc([duckX-70,dy+30,duckX+40,dy+62],15,165,fill=(255,255,255),width=4)
        d.ellipse([duckX-48,dy,duckX+48,dy+46],fill=(255,255,255)); d.ellipse([duckX-32,dy+16,duckX+24,dy+42],fill=(224,224,224))
        d.ellipse([duckX+25,dy-23,duckX+67,dy+19],fill=(255,255,255))
        d.polygon([(duckX+60,dy-8),(duckX+94,dy+3),(duckX+60,dy+12)],fill=(255,152,0))
        d.ellipse([duckX+48,dy-10,duckX+57,dy-1],fill=(33,33,33))
        d.ellipse([duckX-104,dy+24,duckX-52,dy+52],fill=(255,245,157)); d.ellipse([duckX-67,dy+9,duckX-41,dy+35],fill=(255,245,157))
        d.polygon([(duckX-45,dy+19),(duckX-26,dy+25),(duckX-45,dy+31)],fill=(255,152,0))
        grad(d,(0,LH*.82,LW,LH),(139,195,74),(51,105,30))
        d.ellipse([-LW*.1,LH*.78,LW*1.1,LH*.90],fill=(124,179,66))
        for i in range(14):
            rx=18+i*13 if i%2==0 else LW-18-i*13; rh=90+(i*29)%60; sway=math.sin(t*1.6+i)*6
            d.line([(rx,LH*.90),(rx+sway,LH*.90-rh)],fill=(51,105,30),width=5)
            d.ellipse([rx+sway-6,LH*.90-rh-34,rx+sway+6,LH*.90-rh+4],fill=(109,76,65))
        grass(d,LW,LH,LH*.86,t)
        bush(d,46,LH*.94,1.0,t,(46,125,50)); bush(d,LW-46,LH*.94,1.0,t,(46,125,50))
    elif scene==3:
        grad(d,(0,0,LW,HZ+90),(255,204,128),(255,243,224))
        sun_glow(d,108,108,44,t); cloud(d,LW*.52,66,.9,t); cloud(d,LW*.80,118,.7,t)
        bcol=[(255,224,178),(209,196,233),(255,205,210),(200,230,201),(187,222,251)]
        for i in range(5):
            bw2=LW/5; bx=i*bw2; by=HZ-LH*(.16+(i%3)*.045)
            grad(d,(bx+3,by,bx+bw2-3,HZ+LH*.16),tuple(min(255,int(c*1.05)) for c in bcol[i]),tuple(int(c*.8) for c in bcol[i]))
            d.rectangle([bx+3,by,bx+bw2-3,by+15],fill=tuple(int(c*.68) for c in bcol[i]))
            for r in range(2):
                for ci in range(3):
                    wx2=bx+22+ci*(bw2-60)/3; wy2=by+38+r*78
                    if wy2+52>HZ+LH*.13: continue
                    grad(d,(wx2,wy2,wx2+42,wy2+54),(179,229,252),(79,195,247))
                    d.rectangle([wx2,wy2,wx2+42,wy2+54],outline=(109,76,65),width=4)
                    d.rectangle([wx2-3,wy2+54,wx2+45,wy2+62],fill=(141,110,99))
                    d.ellipse([wx2+4,wy2+46,wx2+16,wy2+58],fill=(233,30,99)); d.ellipse([wx2+24,wy2+46,wx2+36,wy2+58],fill=(67,160,71))
        for st in range(2):
            y0=HZ-LH*.10+st*54
            for i in range(16):
                fx=8+i*(LW-16)/16; sag=math.sin(i/15*math.pi)*26; fy=y0+sag+math.sin(i*.9+t*2)*4
                if i<15: d.line([(fx,fy),(fx+(LW-16)/16,y0+math.sin((i+1)/15*math.pi)*26)],fill=(93,64,55),width=2)
                d.polygon([(fx,fy),(fx+32,fy+3),(fx+16,fy+36)],fill=[(229,57,53),(251,192,45),(67,160,71),(30,136,229)][i%4])
        stallTop,stallBot=HZ+LH*.045,LH*.72
        for i in range(4):
            sw2=LW/4; x=i*sw2+10; w2=sw2-20; awn=(211,47,47) if i%2==0 else (21,101,192)
            d.ellipse([x,stallBot-8,x+w2,stallBot+16],fill=(160,140,120))
            for k in range(6):
                d.polygon([(x+k*w2/6,stallTop+62),(x+w2/2,stallTop-34),(x+(k+1)*w2/6,stallTop+62)],fill=awn if k%2==0 else (255,255,255))
            for k in range(6):
                cx=x+w2/12+k*w2/6; d.ellipse([cx-w2/13,stallTop+66-w2/13,cx+w2/13,stallTop+66+w2/13],fill=tuple(int(c*.85) for c in awn) if k%2==0 else (245,245,245))
            d.line([(x+20,stallTop+62),(x+20,stallBot)],fill=(93,64,55),width=9)
            d.line([(x+w2-20,stallTop+62),(x+w2-20,stallBot)],fill=(93,64,55),width=9)
            grad(d,(x+8,stallBot-118,x+w2-8,stallBot),(161,136,127),(109,76,65))
            for bsk in range(3):
                px2=x+w2*(.22+bsk*.28); py2=stallBot-118
                d.polygon([(px2-28,py2),(px2+28,py2),(px2+18,py2+28),(px2-18,py2+28)],fill=(141,110,99))
                pc=[(255,152,0),(229,57,53),(124,179,66)][(bsk+i)%3]
                for j in range(6):
                    fx2=px2-20+(j%3)*20; fy2=py2-12-(j//3)*17
                    d.ellipse([fx2-13,fy2-13,fx2+13,fy2+13],fill=pc); d.ellipse([fx2-8,fy2-8,fx2,fy2],fill=(255,220,190))
            lx2=x+w2/2; ly2=stallTop+96+math.sin(t*2+i)*3
            d.line([(lx2,stallTop+62),(lx2,ly2-16)],fill=(78,52,46),width=3)
            d.ellipse([lx2-26,ly2-26,lx2+26,ly2+26],fill=(255,240,180))
            d.ellipse([lx2-15,ly2-18,lx2+15,ly2+18],fill=(255,213,79))
        grad(d,(0,stallBot,LW,LH),(215,204,200),(141,110,99))
        for i in range(5):
            y=stallBot+(LH-stallBot)*(i+1)/5; d.line([(0,y),(LW,y)],fill=(160,135,115),width=4)
        for i in range(-5,6): d.line([(LW/2+i*LW*.08,stallBot),(LW/2+i*LW*.17,LH)],fill=(175,150,130),width=4)
        for k in range(2):
            cx2=8 if k==0 else LW-92; cy2=LH*.86
            grad(d,(cx2,cy2,cx2+84,cy2+66),(188,170,164),(121,85,72))
            d.rectangle([cx2,cy2,cx2+84,cy2+66],outline=(93,64,55),width=4)
            d.line([(cx2,cy2),(cx2+84,cy2+66)],fill=(141,110,99),width=5); d.line([(cx2+84,cy2),(cx2,cy2+66)],fill=(141,110,99),width=5)
            for j in range(4): d.ellipse([cx2+7+j*17,cy2-17,cx2+29+j*17,cy2+5],fill=(255,152,0) if k==0 else (229,57,53))
    else:
        grad(d,(0,0,LW,HZ+70),(41,182,246),(225,245,254))
        sun_glow(d,LW-118,114,50,t); cloud(d,LW*.04,94,1.15,t); cloud(d,LW*.40,56,.82,t); cloud(d,LW*.66,128,.72,t)
        for bx,by,s in [(LW*.34,202,1),(LW*.46,246,.72),(LW*.22,262,.6)]:
            f=math.sin(t*6+bx)*6*s
            d.arc([bx-22*s,by-10*s-f,bx,by+10*s-f],200,330,fill=(55,71,79),width=3)
            d.arc([bx,by-10*s-f,bx+22*s,by+10*s-f],210,340,fill=(55,71,79),width=3)
        d.ellipse([-LW*.18,HZ-150,LW*.52,HZ+70],fill=(185,221,181)); d.ellipse([LW*.42,HZ-175,LW*1.18,HZ+70],fill=(156,204,156))
        for x in range(-20,LW+40,64): distant(d,x+((x//64)%2)*18,HZ+16,.55+((x//64)%3)*.16)
        grad(d,(0,HZ+4,LW,LH),(102,187,106),(27,94,32))
        d.ellipse([-LW*.2,HZ+LH*.10,LW*.6,LH*1.05],fill=(80,170,85)); d.ellipse([LW*.5,HZ+LH*.16,LW*1.25,LH*1.1],fill=(60,150,70))
        houseW,houseBase=238,HZ+LH*.20
        house(d,LW*.055,houseBase,houseW,(255,248,225),(173,20,87))
        house(d,LW-LW*.055-houseW*.92,houseBase-14,houseW*.92,(227,242,253),(21,101,192))
        house(d,LW*.315,HZ+LH*.13,150,(255,236,179),(106,27,154))
        tree(d,LW*.50,HZ+LH*.22,1.12,t); tree(d,LW*.255,HZ+LH*.20,.9,t); tree(d,LW*.755,HZ+LH*.20,.95,t)
        fenceY=HZ+LH*.30
        fx=LW*.34
        while fx<LW*.66:
            grad(d,(fx,fenceY,fx+14,fenceY+58),(188,170,164),(141,110,99))
            d.polygon([(fx,fenceY),(fx+7,fenceY-14),(fx+14,fenceY)],fill=(161,136,127)); fx+=26
        d.line([(LW*.335,fenceY+18),(LW*.665,fenceY+18)],fill=(141,110,99),width=7)
        d.line([(LW*.335,fenceY+42),(LW*.665,fenceY+42)],fill=(141,110,99),width=7)
        d.polygon([(LW*.40,LH),(LW*.485,fenceY+56),(LW*.525,fenceY+56),(LW*.62,LH)],fill=(232,214,188))
        for i in range(9):
            sy=fenceY+80+i*(LH-fenceY-90)/9; sx2=LW*.47+(i*41)%int(LW*.07)
            d.ellipse([sx2,sy,sx2+30,sy+15],fill=(184,165,134)); d.ellipse([sx2+4,sy+2,sx2+20,sy+8],fill=(216,200,172))
        grass(d,LW,LH,HZ+LH*.22,t)
        bush(d,40,LH*.965,1.25,t); bush(d,LW-40,LH*.965,1.25,t)
        bush(d,LW*.16,LH*.99,.9,t,(46,125,50)); bush(d,LW*.84,LH*.99,.9,t,(46,125,50))
        for i in range(7):
            lx=-30+i*44; sway=math.sin(t*1.2+i)*5
            d.ellipse([lx+sway,-46,lx+96+sway,30],fill=(30,107,52) if i%2==0 else (46,139,71))
            rx=LW-66-i*44
            d.ellipse([rx-sway,-50,rx+96-sway,26],fill=(46,139,71) if i%2==0 else (30,107,52))

def caption(d, LW, LH, name, text, prog):
    capH,capY,capX=124,LH-124-18,44; capR=LW-capX
    d.rounded_rectangle([capX,capY,capR,capY+capH],26,fill=(17,17,17),outline=(255,213,79),width=3)
    col=(138,109,59) if name=='দাদু' else (14,149,148)
    chipW=d.textlength(name,font=f_name)+44
    d.rounded_rectangle([capX+24,capY+18,capX+24+chipW,capY+62],22,fill=col)
    d.text((capX+46,capY+24),name,font=f_name,fill=(255,255,255))
    words=text.split(); cur=min(len(words)-1,int(prog*len(words)))
    x,y=capX+28,capY+72
    for i,wd in enumerate(words):
        ww=d.textlength(wd+' ',font=f_cap)
        if x+ww>capR-24 and x>capX+28: x,y=capX+28,y+44
        d.text((x,y),wd,font=f_cap,fill=(255,235,59) if i==cur else (255,255,255)); x+=ww

def title_pill(d,LW):
    tw=d.textlength('গল্প Studio',font=f_title)+52
    d.rounded_rectangle([LW/2-tw/2,16,LW/2+tw/2,64],24,fill=(16,35,27))
    d.text((LW/2,26),'গল্প Studio',font=f_title,fill=(255,213,79),anchor='ma')

# ---------- 16:9 sample video ----------
WAV=f'{BASE}/sample_voice.wav'
w=wave.open(WAV); n=w.getnframes(); rate=w.getframerate()
pcm=np.frombuffer(w.readframes(n),dtype=np.int16).astype(float)/32768; dur=n/rate
b=rate//20; env=np.array([np.sqrt(np.mean(pcm[i:i+b]**2)) if len(pcm[i:i+b]) else 0 for i in range(0,len(pcm),b)])
env=np.clip(env/max(env.max(),1e-6)*1.6,0,1)
LINES=[('দাদু','রাফি, আজ পুকুরপাড়ে যাবি নাকি?'),('রাফি','হ্যাঁ দাদু, মাছ ধরতে যাব!'),
       ('দাদু','আগে পড়া শেষ কর, তারপর যাস।'),('রাফি','ঠিক আছে দাদু, এখনই পড়তে বসছি।')]
wt=np.array([max(1.6,len(t)*0.085) for _,t in LINES]); durs=wt/wt.sum()*dur
LW,LH,FPS=1280,720,30
proc=subprocess.Popen(['ffmpeg','-y','-v','error','-f','rawvideo','-pix_fmt','rgb24','-s',f'{LW}x{LH}',
    '-r',str(FPS),'-i','-','-i',WAV,'-c:v','libx264','-pix_fmt','yuv420p','-c:a','aac','-shortest',
    f'{BASE}/GolpoStudio_Sample_16x9.mp4'],stdin=subprocess.PIPE)
sheet=[]
for fi in range(int(dur*FPS)):
    t=fi/FPS; acc=0; idx=len(LINES)-1; lt=durs[-1]
    for i,dd in enumerate(durs):
        if t<acc+dd: idx,lt=i,t-acc; break
        acc+=dd
    name,text=LINES[idx]; other='রাফি' if name=='দাদু' else 'দাদু'
    mouth=min(1,float(env[min(len(env)-1,int(t/.05))])*1.25)
    img=Image.new('RGB',(LW,LH)); d=ImageDraw.Draw(img)
    scene_land(d,LW,LH,0,t); light_wash(img); d=ImageDraw.Draw(img)
    order=[]
    for nm,_ in LINES:
        if nm not in order: order.append(nm)
    sslot=order.index(name); home=430 if sslot==0 else 850
    first=all(LINES[i][0]!=name for i in range(idx)); walk=min(1,lt/.7) if first else 1; ease=1-(1-walk)**2
    frm=-170 if sslot==0 else LW+170; sx=frm+ease*(home-frm)
    character(d,850 if sslot==0 else 430,612,other,0,abs(math.sin(t*1.8+1))*2.4,-1 if sslot==0 else 1,False,t,.736)
    character(d,sx,612,name,mouth,abs(math.sin(t*(10 if walk<1 else 2.2)))*(8 if walk<1 else 3.2),1 if sslot==0 else -1,True,t,.80)
    caption(d,LW,LH,name,text,lt/durs[idx]); title_pill(d,LW)
    if fi in (60,150,270): sheet.append(img.copy())
    proc.stdin.write(img.tobytes())
proc.stdin.close(); proc.wait()
sh=Image.new('RGB',(1280,240),(255,255,255))
for i,im in enumerate(sheet): sh.paste(im.resize((427,240)),(i*427,0))
sh.save(f'{BASE}/sample_frames_16x9.jpg',quality=88)

# ---------- scene sheet (4 scenes, 16:9) ----------
names=['গ্রাম','ঘর','পুকুরপাড়','বাজার']
sheet_img=Image.new('RGB',(1280,800),(11,31,22)); sd=ImageDraw.Draw(sheet_img)
sd.text((640,18),'গল্প Studio v0.4 — Scene Sheet (16:9)',font=F('BalooDa2.ttf',34),fill=(255,213,79),anchor='ma')
for i in range(4):
    im=Image.new('RGB',(1280,720)); dd=ImageDraw.Draw(im)
    scene_land(dd,1280,720,i,1.3+i); light_wash(im); dd=ImageDraw.Draw(im)
    character(dd,430,612,'রাফি',.55,0,1,True,1.3+i,.80)
    character(dd,850,612,'দাদু',0,2,-1,False,1.3+i,.736)
    im=im.resize((624,351))
    x=10+(i%2)*646; y=72+(i//2)*364
    sheet_img.paste(im,(x,y))
    sd.rounded_rectangle([x+14,y+12,x+150,y+56],20,fill=(16,35,27))
    sd.text((x+82,y+20),names[i],font=F('HindSiliguri-Bold.ttf',26),fill=(255,213,79),anchor='ma')
sheet_img.save(f'{BASE}/scene_sheet_v04.jpg',quality=90)

# ---------- UI design screenshots (rendered mock of the v0.4 UI) ----------
def rr(d,box,r,fill,outline=None,width=1): d.rounded_rectangle(box,r,fill=fill,outline=outline,width=width)
def ui_screen(page):
    W,H=720,1280; img=Image.new('RGB',(W,H),(11,31,22)); d=ImageDraw.Draw(img)
    grad(d,(0,0,W,H),(14,42,27),(7,21,13))
    fh=F('BalooDa2.ttf',40); fs=F('HindSiliguri-Regular.ttf',24); fb=F('HindSiliguri-Bold.ttf',28)
    fsm=F('HindSiliguri-Regular.ttf',21); fchip=F('HindSiliguri-Bold.ttf',23)
    y=30
    if page==0:
        rr(d,[30,y,690,y+150],34,(18,92,52),outline=(38,80,58),width=2)
        rr(d,[54,y+28,148,y+122],26,(255,183,60))
        d.polygon([(82,y+52),(82,y+98),(122,y+75)],fill=(35,19,0))
        d.text((170,y+24),'গল্প Studio',font=fh,fill=(255,255,255))
        d.text((172,y+82),'Script লেখো • Voice দাও • Cartoon video',font=fsm,fill=(205,235,214))
        d.text((172,y+112),'সব ফোনেই — server লাগবে না  •  v0.4',font=fsm,fill=(255,201,77))
        y+=176
        # script card
        rr(d,[30,y,690,y+430],28,(20,48,31),outline=(38,80,58),width=2)
        d.text((56,y+24),'গল্পের Script',font=fb,fill=(255,255,255))
        d.text((56,y+66),'প্রতি লাইনে লেখো:  নাম: সংলাপ',font=fsm,fill=(169,199,178))
        chips=[('রাফি',(14,149,148)),('রিয়া',(229,72,124)),('দাদু',(138,109,59)),('মা',(176,58,140)),('কৃষক',(76,154,42)),('ডাক্তার',(43,108,176))]
        cx=56; cy=y+104
        for nm,col in chips:
            tw=d.textlength(nm,font=fchip)+34
            if cx+tw>664: cx=56; cy+=56
            rr(d,[cx,cy,cx+tw,cy+46],23,col); d.text((cx+17,cy+8),nm,font=fchip,fill=(255,255,255)); cx+=tw+10
        rr(d,[56,y+166,664,y+222],28,(27,74,47),outline=(38,80,58),width=2)
        d.text((360,y+178),'Character-এর নাম বদলাও',font=fchip,fill=(255,255,255),anchor='ma')
        rr(d,[56,y+238,664,y+404],24,(10,32,19),outline=(38,80,58),width=2)
        lines=['দাদু: রাফি, আজ পুকুরপাড়ে যাবি নাকি?','রাফি: হ্যাঁ দাদু, মাছ ধরতে যাব!',
               'মা: আগে পড়া শেষ কর, তারপর যাস।','রাফি: ঠিক আছে মা, এখনই পড়তে বসছি।']
        for i,ln in enumerate(lines): d.text((80,y+256+i*38),ln,font=fs,fill=(244,251,242))
        y+=456
        # scene card
        rr(d,[30,y,690,y+330],28,(20,48,31),outline=(38,80,58),width=2)
        d.text((56,y+24),'Scene বাছো',font=fb,fill=(255,255,255))
        d.text((56,y+66),'গল্পটা কোথায় হবে?',font=fsm,fill=(169,199,178))
        scenes=[('','গ্রাম',True),('','ঘর',False),('','পুকুরপাড়',False),('','বাজার',False)]
        for i,(ic,nm,sel) in enumerate(scenes):
            bx=56+(i%2)*310; by=y+106+(i//2)*106
            rr(d,[bx,by,bx+294,by+92],24,(30,107,60) if sel else (27,58,42),
               outline=(255,201,77) if sel else (38,80,58),width=3 if sel else 2)
            d.text((bx+147,by+14),ic+'  '+nm,font=fb,fill=(255,255,255) if sel else (169,199,178),anchor='ma')
        y+=356
        # format card (top visible)
        rr(d,[30,y,690,y+240],28,(20,48,31),outline=(38,80,58),width=2)
        d.text((56,y+24),'Video Format',font=fb,fill=(255,255,255))
        d.text((56,y+66),'Reels-এর জন্য 9:16, YouTube-এর জন্য 16:9',font=fsm,fill=(169,199,178))
        for i,(lab,sel) in enumerate([('9:16 Reels\n720 × 1280',False),('16:9 YouTube\n1280 × 720',True)]):
            bx=56+i*310
            rr(d,[bx,y+106,bx+294,y+216],24,(30,107,60) if sel else (27,58,42),
               outline=(255,201,77) if sel else (38,80,58),width=3 if sel else 2)
            for j,part in enumerate(lab.split('\n')):
                d.text((bx+147,y+124+j*42),part,font=fchip,fill=(255,255,255) if sel else (169,199,178),anchor='ma')
    else:
        # font card
        rr(d,[30,y,690,y+250],28,(20,48,31),outline=(38,80,58),width=2)
        d.text((56,y+24),'বাংলা Font Style',font=fb,fill=(255,255,255))
        d.text((56,y+66),'Caption আর app-এর লেখা এই font-এ হবে',font=fsm,fill=(169,199,178))
        fonts=[('HindSiliguri-Bold.ttf','Hind Siliguri',False),('BalooDa2.ttf','Baloo Da 2',True),
               ('TiroBangla-Regular.ttf','Tiro Bangla',False),('NotoSerifBengali.ttf','Noto Serif',False)]
        for i,(fn,nm,sel) in enumerate(fonts):
            bx=56+i*156
            rr(d,[bx,y+106,bx+144,y+222],22,(30,107,60) if sel else (27,58,42),
               outline=(255,201,77) if sel else (38,80,58),width=3 if sel else 2)
            d.text((bx+72,y+120),'অ আ ক',font=F(fn,32),fill=(255,255,255) if sel else (200,220,205),anchor='ma')
            d.text((bx+72,y+172),nm,font=F(fn,19),fill=(255,213,79) if sel else (169,199,178),anchor='ma')
        y+=276
        # voice card
        rr(d,[30,y,690,y+190],28,(20,48,31),outline=(38,80,58),width=2)
        d.text((56,y+24),'Voice দাও',font=fb,fill=(255,255,255))
        d.text((56,y+66),'নিজের গলা record করো অথবা audio file দাও',font=fsm,fill=(169,199,178))
        rr(d,[56,y+106,350,y+168],31,(255,183,60))
        d.text((203,y+120),'Record',font=fchip,fill=(35,19,0),anchor='ma')
        rr(d,[370,y+106,664,y+168],31,(27,74,47),outline=(38,80,58),width=2)
        d.text((517,y+120),'Audio Import',font=fchip,fill=(255,255,255),anchor='ma')
        y+=216
        # preview card with 16:9 scene
        rr(d,[30,y,690,y+470],28,(20,48,31),outline=(38,80,58),width=2)
        d.text((56,y+24),'Preview',font=fb,fill=(255,255,255))
        d.text((664,y+28),'16:9 • 1280×720',font=fchip,fill=(255,201,77),anchor='ra')
        pv=Image.new('RGB',(1280,720)); pd=ImageDraw.Draw(pv)
        scene_land(pd,1280,720,0,1.6); light_wash(pv); pd=ImageDraw.Draw(pv)
        character(pd,430,612,'দাদু',.6,0,1,True,1.6,.80)
        character(pd,850,612,'রাফি',0,2,-1,False,1.6,.736)
        caption(pd,1280,720,'দাদু','রাফি, আজ পুকুরপাড়ে যাবি নাকি?',0.4); title_pill(pd,1280)
        img.paste(pv.resize((608,342)),(56,y+86))
        d=ImageDraw.Draw(img)
        rr(d,[56,y+86,664,y+428],24,None,outline=(38,80,58),width=3)
    # bottom action bar
    d.rectangle([0,1168,720,1280],fill=(16,42,28))
    d.line([(0,1168),(720,1168)],fill=(38,80,58),width=2)
    rr(d,[30,1192,350,1256],32,(27,74,47),outline=(38,80,58),width=2)
    d.text((190,1208),'Preview',font=F('HindSiliguri-Bold.ttf',27),fill=(255,255,255),anchor='ma')
    rr(d,[370,1192,690,1256],32,(255,183,60))
    d.text((530,1208),'MP4 Export',font=F('HindSiliguri-Bold.ttf',27),fill=(35,19,0),anchor='ma')
    return img

ui=Image.new('RGB',(1460,1280),(7,21,13))
ui.paste(ui_screen(0),(0,0)); ui.paste(ui_screen(1),(740,0))
ui.save(f'{BASE}/ui_screenshots_v04.jpg',quality=90)
print('done',dur)
