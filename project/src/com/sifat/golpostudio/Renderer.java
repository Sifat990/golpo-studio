package com.sifat.golpostudio;

import android.graphics.*;
import java.util.List;

/** All-original vector scenes + characters, drawn on Canvas. Logical size 720x1280.
 *  v0.2: shaded, outlined, detailed characters + richer scenes. */
public class Renderer {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int OUT = 0x55331F14; // soft warm outline

    public void draw(Canvas cv, int W, int H, List<Model.Line> lines, float[] durs,
                     float t, float[] envelope, int scene) {
        float s = Math.min(W / 720f, H / 1280f);
        cv.save();
        cv.translate((W - 720 * s) / 2f, (H - 1280 * s) / 2f);
        cv.scale(s, s);
        drawScene(cv, scene, t);
        float acc = 0; int idx = lines.size() - 1; float lt = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (t < acc + durs[i]) { idx = i; lt = t - acc; break; }
            acc += durs[i]; lt = durs[i];
        }
        Model.Line line = lines.get(idx);
        Model.CharType listener = null;
        for (Model.Line l : lines) if (l.speaker != line.speaker) { listener = l.speaker; break; }
        float mouth = mouthAt(t, envelope, lt, durs[idx]);
        float ground = 1010f;
        java.util.List<Model.CharType> order = new java.util.ArrayList<>();
        for (Model.Line l : lines) if (!order.contains(l.speaker)) order.add(l.speaker);
        int sSlot = order.indexOf(line.speaker);
        float sHome = listener == null ? 360 : (sSlot == 0 ? 240 : 500);
        boolean firstTime = true;
        for (int i = 0; i < idx; i++) if (lines.get(i).speaker == line.speaker) firstTime = false;
        float walk = firstTime ? Math.min(1f, lt / 0.7f) : 1f;
        float ease = 1 - (1 - walk) * (1 - walk);
        float from = sSlot == 0 ? -150 : 870;
        float sx = from + ease * (sHome - from);
        float bob = (float) Math.abs(Math.sin(t * (walk < 1 ? 10 : 2.2))) * (walk < 1 ? 10 : 4);
        if (listener != null) {
            int lSlot = order.indexOf(listener);
            float lbob = (float) Math.abs(Math.sin(t * 1.8 + 1)) * 3;
            drawCharacter(cv, lSlot == 0 ? 240 : 500, ground, 0.92f, listener, 0f, lbob,
                    sSlot == 0 ? -1 : 1, false, t);
        }
        drawCharacter(cv, sx, ground, 1.0f, line.speaker, mouth, bob,
                listener == null ? 0 : (sSlot == 0 ? 1 : -1), true, t);
        drawCaption(cv, line, lt / Math.max(0.1f, durs[idx]));
        // title pill
        p.setStyle(Paint.Style.FILL); p.setColor(0xAA10231B);
        cv.drawRoundRect(268, 18, 452, 72, 27, 27, p);
        tp.setColor(0xFFFFD54F); tp.setTextSize(30); tp.setTypeface(Typeface.DEFAULT_BOLD);
        tp.setTextAlign(Paint.Align.CENTER);
        cv.drawText("🎬 গল্প Studio", 360, 58, tp);
        cv.restore();
    }

    private float mouthAt(float t, float[] env, float lt, float dur) {
        if (env != null && env.length > 0) {
            int i = (int) (t / 0.05f); float v = 0;
            for (int k = Math.max(0, i - 1); k <= Math.min(env.length - 1, i + 1); k++)
                v = Math.max(v, env[k]);
            return Math.min(1f, v * 1.25f);
        }
        float edge = Math.min(1f, Math.min(lt, dur - lt) / 0.25f);
        float v = 0.25f + 0.75f * (float) Math.abs(Math.sin(t * 9.0) * Math.sin(t * 3.7 + 1));
        return Math.max(0f, edge) * v;
    }

    // ---------- paint helpers ----------
    private Paint fill(int col) { p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(col); return p; }
    private Paint stroke(int col, float w) {
        p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(col); return p;
    }
    private void rect(Canvas c, float l, float t, float r, float b, int col) { c.drawRect(l, t, r, b, fill(col)); }
    private void circ(Canvas c, float x, float y, float r, int col) { c.drawCircle(x, y, r, fill(col)); }
    private void oval(Canvas c, float l, float t, float r, float b, int col) { c.drawOval(l, t, r, b, fill(col)); }
    private void tri(Canvas c, float x1, float y1, float x2, float y2, float x3, float y3, int col) {
        Path pa = new Path(); pa.moveTo(x1, y1); pa.lineTo(x2, y2); pa.lineTo(x3, y3); pa.close();
        c.drawPath(pa, fill(col));
    }
    private void line(Canvas c, float x1, float y1, float x2, float y2, int col, float w) {
        c.drawLine(x1, y1, x2, y2, stroke(col, w));
    }
    private void gradRect(Canvas c, float l, float t, float r, float b, int top, int bot) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, t, 0, b, top, bot, Shader.TileMode.CLAMP));
        c.drawRect(l, t, r, b, p); p.setShader(null);
    }
    private void gradOval(Canvas c, float l, float t, float r, float b, int top, int bot) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, t, 0, b, top, bot, Shader.TileMode.CLAMP));
        c.drawOval(l, t, r, b, p); p.setShader(null);
    }
    private void gradRound(Canvas c, float l, float t, float r, float b, float rad, int top, int bot) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, t, 0, b, top, bot, Shader.TileMode.CLAMP));
        c.drawRoundRect(l, t, r, b, rad, rad, p); p.setShader(null);
        c.drawRoundRect(l, t, r, b, rad, rad, stroke(OUT, 3));
    }
    private int shade(int col, float f) { // f<1 darker, >1 lighter
        int a = (col >>> 24) & 255, r = (col >> 16) & 255, g = (col >> 8) & 255, b = col & 255;
        r = Math.min(255, (int) (r * f)); g = Math.min(255, (int) (g * f)); b = Math.min(255, (int) (b * f));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    private void cloud(Canvas c, float x, float y, float s, float t) {
        float dx = (float) Math.sin(t * 0.12 + x) * 10;
        int col = 0xF2FFFFFF;
        oval(c, x + dx, y, x + dx + 150 * s, y + 48 * s, col);
        circ(c, x + dx + 45 * s, y + 6 * s, 34 * s, col);
        circ(c, x + dx + 95 * s, y - 4 * s, 42 * s, col);
        oval(c, x + dx + 18 * s, y + 30 * s, x + dx + 140 * s, y + 52 * s, 0xDDEAF6FF);
    }
    private void bird(Canvas c, float x, float y, float s, float t) {
        float f = (float) Math.sin(t * 6 + x) * 6 * s;
        c.drawArc(x - 22 * s, y - 10 * s - f, x, y + 10 * s - f, 200, 130, false, stroke(0xFF37474F, 3.5f));
        c.drawArc(x, y - 10 * s - f, x + 22 * s, y + 10 * s - f, 210, 130, false, stroke(0xFF37474F, 3.5f));
    }
    private void tree(Canvas c, float x, float y, float s, float t) {
        float sway = (float) Math.sin(t * 0.9 + x) * 3 * s;
        // trunk with branches + bark lines
        Path tr = new Path();
        tr.moveTo(x - 13 * s, y); tr.quadTo(x - 7 * s, y - 70 * s, x - 5 * s, y - 120 * s);
        tr.lineTo(x + 6 * s, y - 120 * s); tr.quadTo(x + 9 * s, y - 60 * s, x + 15 * s, y); tr.close();
        c.drawPath(tr, fill(0xFF6B4226));
        line(c, x, y - 105 * s, x - 42 * s, y - 150 * s, 0xFF5D3A1F, 9 * s);
        line(c, x + 2 * s, y - 110 * s, x + 46 * s, y - 155 * s, 0xFF5D3A1F, 9 * s);
        line(c, x - 4 * s, y - 8 * s, x - 2 * s, y - 80 * s, 0xFF4E2E17, 3 * s);
        // layered foliage
        gradOval(c, x - 78 * s + sway, y - 240 * s, x + 78 * s + sway, y - 105 * s, 0xFF43A047, 0xFF1B5E20);
        circ(c, x - 52 * s + sway, y - 150 * s, 46 * s, 0xFF388E3C);
        circ(c, x + 52 * s + sway, y - 150 * s, 46 * s, 0xFF2E7D32);
        circ(c, x - 26 * s + sway, y - 196 * s, 30 * s, 0xFF66BB6A);
        circ(c, x + 30 * s + sway, y - 182 * s, 24 * s, 0xFF81C784);
        for (int i = 0; i < 7; i++) { // fruit dots
            float fx = x + sway + ((i * 37) % 110 - 55) * s, fy = y - (130 + (i * 29) % 80) * s;
            circ(c, fx, fy, 6 * s, 0xFFFF7043); circ(c, fx - 2 * s, fy - 2 * s, 2 * s, 0xFFFFCCBC);
        }
    }
    private void house(Canvas c, float x, float y, float w, int wall, int roof) {
        float h = w * 0.62f;
        gradRect(c, x, y - h, x + w, y, shade(wall, 1.03f), shade(wall, 0.86f));
        c.drawRect(x, y - h, x + w, y, stroke(OUT, 3));
        // tiled roof
        Path rf = new Path();
        rf.moveTo(x - 18, y - h); rf.lineTo(x + w / 2, y - w * 1.08f); rf.lineTo(x + w + 18, y - h); rf.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, y - w * 1.08f, 0, y - h, shade(roof, 1.25f), shade(roof, 0.75f), Shader.TileMode.CLAMP));
        c.drawPath(rf, p); p.setShader(null);
        c.drawPath(rf, stroke(OUT, 3));
        for (int i = 1; i < 4; i++) {
            float yy = y - h - (w * 0.46f) * i / 4f, inset = 18 + (w / 2) * i / 4f;
            line(c, x - 18 + inset, yy, x + w + 18 - inset, yy, shade(roof, 0.65f), 3);
        }
        // door + step
        gradRound(c, x + w * 0.38f, y - w * 0.44f, x + w * 0.62f, y, 8, 0xFF795548, 0xFF4E342E);
        line(c, x + w * 0.5f, y - w * 0.44f, x + w * 0.5f, y, 0xFF3E2723, 3);
        circ(c, x + w * 0.56f, y - w * 0.22f, 5, 0xFFFFD54F);
        rect(c, x + w * 0.34f, y, x + w * 0.66f, y + 9, 0xFFA1887F);
        // windows with curtains + shine
        for (int k = 0; k < 2; k++) {
            float wx = x + w * (k == 0 ? 0.09f : 0.71f);
            gradRect(c, wx, y - w * 0.52f, wx + w * 0.2f, y - w * 0.28f, 0xFFB3E5FC, 0xFF4FC3F7);
            c.drawRect(wx, y - w * 0.52f, wx + w * 0.2f, y - w * 0.28f, stroke(0xFF5D4037, 5));
            tri(c, wx, y - w * 0.52f, wx + w * 0.09f, y - w * 0.52f, wx, y - w * 0.34f, 0xFFF48FB1);
            tri(c, wx + w * 0.2f, y - w * 0.52f, wx + w * 0.11f, y - w * 0.52f, wx + w * 0.2f, y - w * 0.34f, 0xFFF48FB1);
            line(c, wx + w * 0.04f, y - w * 0.32f, wx + w * 0.13f, y - w * 0.5f, 0xCCFFFFFF, 4);
        }
        // flower pots
        for (int k = 0; k < 2; k++) {
            float px = x + w * (k == 0 ? 0.14f : 0.8f);
            tri(c, px - 14, y - 4, px + 14, y - 4, px + 9, y + 16, 0xFFBF360C);
            tri(c, px - 14, y - 4, px + 14, y - 4, px - 9, y + 16, 0xFFD84315);
            circ(c, px, y - 14, 10, 0xFF43A047);
            circ(c, px - 8, y - 20, 6, 0xFFE91E63); circ(c, px + 8, y - 22, 6, 0xFFFFEB3B);
        }
    }
    private void grassAndFlowers(Canvas c, float top, float t) {
        for (int i = 0; i < 46; i++) {
            float x = (i * 167 + 23) % 720, y = top + (i * 89) % 430;
            float sway = (float) Math.sin(t * 2 + i) * 3;
            line(c, x, y, x - 5 + sway, y - 18, 0xFF2E7D32, 3);
            line(c, x + 6, y, x + 11 + sway, y - 15, 0xFF43A047, 3);
            if (i % 3 == 0) {
                int col = i % 9 == 0 ? 0xFFE91E63 : (i % 6 == 0 ? 0xFFFFEB3B : 0xFFFFFFFF);
                for (int k = 0; k < 5; k++) {
                    double a = k * Math.PI * 2 / 5;
                    circ(c, x + 3 + (float) Math.cos(a) * 6, y - 24 + (float) Math.sin(a) * 6, 5, col);
                }
                circ(c, x + 3, y - 24, 4, 0xFFFF9800);
            }
        }
    }
    private void sun(Canvas c, float x, float y, float r, float t) {
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + t * 0.05;
            line(c, x + (float) Math.cos(a) * (r + 8), y + (float) Math.sin(a) * (r + 8),
                    x + (float) Math.cos(a) * (r + 26), y + (float) Math.sin(a) * (r + 26), 0x99FFD54F, 6);
        }
        gradOval(c, x - r, y - r, x + r, y + r, 0xFFFFF176, 0xFFFFB300);
        circ(c, x - r * 0.35f, y - r * 0.35f, r * 0.28f, 0x66FFFFFF);
    }

    private void drawScene(Canvas c, int scene, float t) {
        switch (scene) {
            case 1: { // home interior
                gradRect(c, 0, 0, 720, 900, 0xFFF7E8CE, 0xFFE8CBA0);
                for (int i = 0; i < 8; i++) line(c, i * 95, 0, i * 95, 900, 0x14B08968, 3); // wallpaper stripes
                gradRect(c, 0, 900, 720, 1280, 0xFFC49A72, 0xFF8D6E63);
                for (int i = 0; i < 6; i++) line(c, 0, 945 + i * 58, 720, 945 + i * 58, 0xFF7A5A44, 4);
                for (int i = 0; i < 5; i++) line(c, 60 + i * 150, 900, 20 + i * 170, 1280, 0x337A5A44, 3);
                // window with view + curtains
                gradRect(c, 84, 184, 292, 462, 0xFF81D4FA, 0xFFE1F5FE);
                sun(c, 238, 252, 30, t);
                oval(c, 84, 384, 292, 462, 0xFF66BB6A);
                tree(c, 140, 440, 0.55f, t);
                c.drawRect(84, 184, 292, 462, stroke(0xFF6D4C41, 12));
                line(c, 188, 184, 188, 462, 0xFF6D4C41, 8); line(c, 84, 323, 292, 323, 0xFF6D4C41, 8);
                for (int k = 0; k < 2; k++) { // curtains
                    float cx0 = k == 0 ? 62 : 292;
                    Path cu = new Path();
                    cu.moveTo(cx0, 160); cu.lineTo(cx0 + (k == 0 ? 52 : -52), 160);
                    cu.quadTo(cx0 + (k == 0 ? 18 : -18), 320, cx0 + (k == 0 ? 44 : -44), 486);
                    cu.lineTo(cx0, 486); cu.close();
                    c.drawPath(cu, fill(0xFFC2185B));
                    line(c, cx0 + (k == 0 ? 16 : -16), 170, cx0 + (k == 0 ? 14 : -14), 470, 0xFF880E4F, 4);
                }
                line(c, 52, 156, 332, 156, 0xFF4E342E, 7);
                // wall clock
                circ(c, 410, 215, 52, 0xFFFFFFFF);
                c.drawCircle(410, 215, 52, stroke(0xFF5D4037, 8));
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6;
                    circ(c, 410 + (float) Math.sin(a) * 42, 215 - (float) Math.cos(a) * 42, 3, 0xFF5D4037);
                }
                line(c, 410, 215, 410, 182, 0xFF263238, 6);
                line(c, 410, 215, 438, 228, 0xFF263238, 5);
                circ(c, 410, 215, 6, 0xFFD32F2F);
                // framed picture
                gradRect(c, 520, 150, 660, 300, 0xFFFFF8E1, 0xFFFFECB3);
                c.drawRect(520, 150, 660, 300, stroke(0xFF8D6E63, 10));
                sun(c, 625, 195, 18, t);
                tri(c, 530, 292, 585, 205, 640, 292, 0xFF66BB6A);
                tri(c, 575, 292, 620, 228, 655, 292, 0xFF43A047);
                // bookshelf
                gradRect(c, 500, 430, 672, 900, 0xFF795548, 0xFF4E342E);
                int[] bookCols = {0xFFD32F2F, 0xFF1976D2, 0xFF388E3C, 0xFFFBC02D, 0xFF7B1FA2, 0xFF0097A7};
                for (int sh = 0; sh < 3; sh++) {
                    float sy = 560 + sh * 130;
                    rect(c, 512, sy, 660, sy + 12, 0xFF3E2723);
                    for (int i = 0; i < 6; i++)
                        gradRect(c, 520 + i * 23, sy - 78 + (i % 3) * 8, 540 + i * 23, sy,
                                bookCols[(i + sh) % 6], shade(bookCols[(i + sh) % 6], 0.7f));
                }
                // plant + sofa hint + rug
                tri(c, 348, 900, 428, 900, 412, 830, 0xFFBF360C);
                tri(c, 348, 900, 428, 900, 364, 830, 0xFFD84315);
                for (int i = 0; i < 6; i++) {
                    double a = -Math.PI / 2 + (i - 2.5) * 0.42;
                    line(c, 388, 845, 388 + (float) Math.cos(a) * 78, 845 + (float) Math.sin(a) * 95, 0xFF2E7D32, 9);
                }
                gradOval(c, 80, 1015, 640, 1145, 0xFFC2185B, 0xFF880E4F);
                oval(c, 125, 1038, 595, 1122, 0xFFAD1457);
                c.drawOval(165, 1052, 555, 1108, stroke(0xFFFFD54F, 4));
                break;
            }
            case 2: { // pond
                gradRect(c, 0, 0, 720, 700, 0xFF4FC3F7, 0xFFE1F5FE);
                sun(c, 618, 128, 50, t);
                cloud(c, 40, 105, 1.1f, t); cloud(c, 330, 66, 0.85f, t);
                bird(c, 210, 210, 1f, t); bird(c, 300, 250, 0.7f, t);
                oval(c, -80, 500, 420, 700, 0xFF81C784); oval(c, 330, 480, 800, 700, 0xFF66BB6A);
                gradRect(c, 0, 580, 720, 790, 0xFF7CB342, 0xFF558B2F);
                house(c, 255, 625, 165, 0xFFFFECB3, 0xFFB71C1C);
                tree(c, 92, 650, 1.2f, t); tree(c, 645, 640, 1.35f, t); tree(c, 515, 615, 0.8f, t);
                // pond water
                gradOval(c, -70, 715, 790, 1190, 0xFF29B6F6, 0xFF0277BD);
                oval(c, 30, 765, 690, 1125, 0x334FC3F7);
                for (int i = 0; i < 6; i++) {
                    float y = 815 + i * 56, off = (float) Math.sin(t * 1.5 + i) * 16;
                    c.drawArc(110 + off, y, 340 + off, y + 38, 15, 150, false, stroke(0xAAFFFFFF, 5));
                    c.drawArc(415 - off, y + 22, 625 - off, y + 56, 15, 150, false, stroke(0x88FFFFFF, 5));
                }
                // lotus + lily pads
                for (int i = 0; i < 3; i++) {
                    float lx = 140 + i * 190, ly = 880 + (i % 2) * 110;
                    oval(c, lx - 42, ly - 14, lx + 42, ly + 16, 0xFF2E7D32);
                    tri(c, lx, ly - 14, lx + 40, ly + 2, lx + 8, ly + 12, 0xFF29B6F6);
                    for (int k = -2; k <= 2; k++)
                        oval(c, lx + k * 11 - 9, ly - 34 + Math.abs(k) * 7, lx + k * 11 + 9, ly - 6, 0xFFF48FB1);
                    circ(c, lx, ly - 18, 7, 0xFFFFD54F);
                }
                // duck family
                float dx = (float) Math.sin(t * 0.5) * 22;
                oval(c, 505 + dx, 795, 600 + dx, 842, 0xFFFFFFFF);
                oval(c, 520 + dx, 812, 575 + dx, 838, 0xFFE0E0E0);
                circ(c, 598 + dx, 792, 21, 0xFFFFFFFF);
                tri(c, 612 + dx, 786, 646 + dx, 797, 612 + dx, 806, 0xFFFF9800);
                circ(c, 604 + dx, 788, 4.5f, 0xFF212121); circ(c, 606 + dx, 786, 1.6f, 0xFFFFFFFF);
                oval(c, 448 + dx, 822, 500 + dx, 850, 0xFFFFF59D);
                circ(c, 498 + dx, 820, 13, 0xFFFFF59D);
                tri(c, 507 + dx, 817, 526 + dx, 823, 507 + dx, 829, 0xFFFF9800);
                gradRect(c, 0, 1005, 720, 1280, 0xFF8BC34A, 0xFF558B2F);
                grassAndFlowers(c, 1030, t);
                break;
            }
            case 3: { // market
                gradRect(c, 0, 0, 720, 720, 0xFFFFCC80, 0xFFFFF3E0);
                sun(c, 102, 118, 46, t);
                cloud(c, 400, 80, 0.9f, t);
                // buildings with windows
                int[] bcol = {0xFFFFE0B2, 0xFFD1C4E9, 0xFFFFCDD2};
                float[] bx = {0, 240, 490}, bw = {230, 240, 230}, by = {300, 355, 278};
                for (int i = 0; i < 3; i++) {
                    gradRect(c, bx[i], by[i], bx[i] + bw[i], 830, shade(bcol[i], 1.04f), shade(bcol[i], 0.82f));
                    rect(c, bx[i], by[i], bx[i] + bw[i], by[i] + 16, shade(bcol[i], 0.7f));
                    for (int r = 0; r < 2; r++) for (int colI = 0; colI < 3; colI++) {
                        float wx = bx[i] + 26 + colI * 68, wy = by[i] + 44 + r * 92;
                        gradRect(c, wx, wy, wx + 44, wy + 58, 0xFFB3E5FC, 0xFF4FC3F7);
                        c.drawRect(wx, wy, wx + 44, wy + 58, stroke(0xFF6D4C41, 4));
                        line(c, wx + 6, wy + 50, wx + 26, wy + 8, 0xAAFFFFFF, 4);
                    }
                }
                // bunting flags
                for (int i = 0; i < 12; i++) {
                    float fx = 10 + i * 60, fy = 420 + (float) Math.sin(i * 0.9 + t * 2) * 5 + (i % 2) * 8;
                    tri(c, fx, fy, fx + 34, fy, fx + 17, fy + 36,
                            new int[]{0xFFE53935, 0xFFFBC02D, 0xFF43A047, 0xFF1E88E5}[i % 4]);
                }
                // stalls
                for (int i = 0; i < 3; i++) {
                    float x = 14 + i * 240;
                    int awn = i % 2 == 0 ? 0xFFD32F2F : 0xFF1565C0;
                    for (int k = 0; k < 6; k++) // striped awning
                        tri(c, x + k * 37, 565, x + 110, 468, x + (k + 1) * 37, 565,
                                k % 2 == 0 ? awn : 0xFFFFFFFF);
                    for (int k = 0; k < 6; k++) circ(c, x + 18 + k * 37, 568, 17, k % 2 == 0 ? shade(awn, 0.85f) : 0xFFF5F5F5);
                    line(c, x + 24, 565, x + 24, 835, 0xFF5D4037, 9);
                    line(c, x + 196, 565, x + 196, 835, 0xFF5D4037, 9);
                    gradRect(c, x + 12, 705, x + 208, 838, 0xFFA1887F, 0xFF6D4C41);
                    for (int j = 0; j < 5; j++) line(c, x + 20, 728 + j * 24, x + 200, 728 + j * 24, 0xFF5D4037, 3);
                    // produce piles in baskets
                    for (int bsk = 0; bsk < 3; bsk++) {
                        float px = x + 48 + bsk * 62;
                        tri(c, px - 28, 700, px + 28, 700, px + 18, 728, 0xFF8D6E63);
                        tri(c, px - 28, 700, px + 28, 700, px - 18, 728, 0xFFA1887F);
                        int pc = new int[]{0xFFFF9800, 0xFFE53935, 0xFF7CB342}[(bsk + i) % 3];
                        for (int j = 0; j < 6; j++) {
                            float fx2 = px - 20 + (j % 3) * 20, fy2 = 688 - (j / 3) * 17;
                            circ(c, fx2, fy2, 13, pc);
                            circ(c, fx2 - 4, fy2 - 4, 4, 0x66FFFFFF);
                        }
                        circ(c, px, 664, 6, 0xFF43A047);
                    }
                }
                gradRect(c, 0, 838, 720, 1280, 0xFFD7CCC8, 0xFFA1887F);
                for (int i = 0; i < 6; i++) line(c, 0, 880 + i * 68, 720, 880 + i * 68, 0x558D6E63, 4);
                for (int i = 0; i < 7; i++) line(c, i * 118, 838, i * 98 - 30, 1280, 0x338D6E63, 4);
                break;
            }
            default: { // village
                gradRect(c, 0, 0, 720, 760, 0xFF29B6F6, 0xFFE1F5FE);
                sun(c, 622, 122, 52, t);
                cloud(c, 36, 100, 1.15f, t); cloud(c, 300, 62, 0.8f, t);
                bird(c, 250, 215, 1f, t); bird(c, 345, 260, 0.72f, t); bird(c, 160, 275, 0.6f, t);
                oval(c, -120, 520, 380, 740, 0xFFA5D6A7); oval(c, 350, 500, 840, 740, 0xFF81C784);
                gradRect(c, 0, 625, 720, 1280, 0xFF66BB6A, 0xFF2E7D32);
                house(c, 36, 688, 212, 0xFFFFF8E1, 0xFFAD1457);
                house(c, 478, 672, 192, 0xFFE3F2FD, 0xFF1565C0);
                tree(c, 338, 700, 1.28f, t); tree(c, 684, 742, 0.95f, t); tree(c, 26, 800, 0.78f, t);
                // fence
                for (int i = 0; i < 9; i++) {
                    float fx = 268 + i * 24;
                    gradRect(c, fx, 712, fx + 13, 772, 0xFFBCAAA4, 0xFF8D6E63);
                    tri(c, fx, 712, fx + 6.5f, 698, fx + 13, 712, 0xFFA1887F);
                }
                line(c, 264, 730, 484, 730, 0xFF8D6E63, 7);
                line(c, 264, 754, 484, 754, 0xFF8D6E63, 7);
                // dirt path with stones
                Path pa = new Path();
                pa.moveTo(292, 1280); pa.quadTo(330, 980, 356, 770);
                pa.lineTo(398, 770); pa.quadTo(420, 1000, 448, 1280); pa.close();
                c.drawPath(pa, fill(0xFFE3D5C3));
                for (int i = 0; i < 9; i++)
                    oval(c, 330 + (i * 41) % 80, 830 + i * 50, 362 + (i * 41) % 80, 848 + i * 50, 0xFFC9BBA6);
                grassAndFlowers(c, 770, t);
            }
        }
    }

    // ---------- characters ----------
    private void drawCharacter(Canvas c, float cx, float ground, float sc,
                               Model.CharType type, float mouth, float bob,
                               int look, boolean speaking, float t) {
        // soft ground shadow (unscaled-ish, before transform)
        oval(c, cx - 92 * sc, ground - 16 * sc, cx + 92 * sc, ground + 14 * sc, 0x33000000);
        c.save(); c.translate(cx, ground - bob); c.scale(sc, sc);
        int skin = type == Model.CharType.KRISHAK ? 0xFFE8B088 : 0xFFF6C99B;
        int skinD = shade(skin, 0.88f);
        int shirt, shirtD, pants;
        switch (type) {
            case RIYA: shirt = 0xFFF06292; shirtD = 0xFFC2185B; pants = 0xFFAD1457; break;
            case DADU: shirt = 0xFFFFF8E1; shirtD = 0xFFD7CCC8; pants = 0xFFEFEBE9; break;
            case MA: shirt = 0xFFC2185B; shirtD = 0xFF7B1FA2; pants = 0xFF6A1B9A; break;
            case KRISHAK: shirt = 0xFF66BB6A; shirtD = 0xFF2E7D32; pants = 0xFF9CCC65; break;
            case DAKTAR: shirt = 0xFFFFFFFF; shirtD = 0xFFCFD8DC; pants = 0xFF37474F; break;
            default: shirt = 0xFF26A69A; shirtD = 0xFF00695C; pants = 0xFF283593;
        }
        boolean dress = type == Model.CharType.RIYA || type == Model.CharType.MA;
        float swing = speaking ? (float) Math.sin(t * 6) * 18 : (float) Math.sin(t * 2) * 5;
        float breathe = (float) Math.sin(t * 2.4) * 2;

        // ----- legs / lower body -----
        if (type == Model.CharType.RIYA) {
            // layered frock skirt
            Path sk = new Path();
            sk.moveTo(-34, -215); sk.quadTo(-78, -110, -86, -26);
            sk.quadTo(-43, -6, 0, -22); sk.quadTo(43, -6, 86, -26);
            sk.quadTo(78, -110, 34, -215); sk.close();
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, -215, 0, 0, shirt, shirtD, Shader.TileMode.CLAMP));
            c.drawPath(sk, p); p.setShader(null); c.drawPath(sk, stroke(OUT, 3));
            for (int i = 0; i < 12; i++) { // polka dots
                float dx = -58 + (i % 4) * 38, dy = -160 + (i / 4) * 48;
                circ(c, dx, dy, 7, 0x88FFFFFF);
            }
            c.drawArc(-86, -52, 86, 6, 15, 150, false, stroke(0xFFFFFFFF, 7)); // hem lace
            rect(c, -30, -34, -12, -8, skin); rect(c, 14, -34, 32, -8, skin); // legs
            oval(c, -40, -16, -4, 0, 0xFFD32F2F); oval(c, 6, -16, 42, 0, 0xFFD32F2F); // shoes
            line(c, -34, -13, -12, -13, 0xFFFFFFFF, 4); line(c, 14, -13, 36, -13, 0xFFFFFFFF, 4);
        } else if (type == Model.CharType.MA) {
            // sari skirt with gold border
            Path sk = new Path();
            sk.moveTo(-40, -225); sk.quadTo(-72, -110, -76, -8);
            sk.lineTo(76, -8); sk.quadTo(72, -110, 40, -225); sk.close();
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(-60, 0, 70, 0, shirtD, shirt, Shader.TileMode.CLAMP));
            c.drawPath(sk, p); p.setShader(null); c.drawPath(sk, stroke(OUT, 3));
            for (int i = 0; i < 5; i++) line(c, -52 + i * 26, -200, -58 + i * 29, -30, 0x33FFD54F, 5);
            rect(c, -76, -34, 76, -10, 0xFFFFB300); // gold border
            for (int i = 0; i < 10; i++) circ(c, -64 + i * 14.5f, -22, 3.5f, 0xFFB71C1C);
            oval(c, -38, -14, -4, 0, skinD); oval(c, 8, -14, 42, 0, skinD); // feet
            for (int i = 0; i < 3; i++) { circ(c, -28 + i * 9, -7, 2.6f, skin); circ(c, 18 + i * 9, -7, 2.6f, skin); }
        } else if (type == Model.CharType.DADU || type == Model.CharType.KRISHAK) {
            // lungi / pajama with checks
            Path lg = new Path();
            lg.moveTo(-52, -185); lg.lineTo(52, -185); lg.lineTo(58, -12); lg.lineTo(14, -12);
            lg.lineTo(0, -95); lg.lineTo(-14, -12); lg.lineTo(-58, -12); lg.close();
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, -185, 0, 0, pants, shade(pants, 0.82f), Shader.TileMode.CLAMP));
            c.drawPath(lg, p); p.setShader(null); c.drawPath(lg, stroke(OUT, 3));
            int chk = type == Model.CharType.KRISHAK ? 0x552E7D32 : 0x44BCAAA4;
            for (int i = 0; i < 4; i++) line(c, -54, -160 + i * 42, 54, -160 + i * 42, chk, 6);
            for (int i = 0; i < 4; i++) line(c, -38 + i * 25, -185, -40 + i * 26, -14, chk, 5);
            rect(c, -52, -192, 52, -176, shade(pants, 0.75f)); // waist fold
            oval(c, -52, -15, -8, 0, 0xFF6D4C41); oval(c, 10, -15, 54, 0, 0xFF6D4C41); // sandals
            line(c, -40, -12, -24, -20, 0xFF4E342E, 4); line(c, 22, -12, 38, -20, 0xFF4E342E, 4);
        } else {
            // trousers / shorts with shading, cuffs, shoes
            boolean shorts = type == Model.CharType.RAFI;
            float legBot = shorts ? -92 : -14;
            gradRound(c, -46, -168, -6, legBot, 12, pants, shade(pants, 0.78f));
            gradRound(c, 8, -168, 48, legBot, 12, shade(pants, 0.94f), shade(pants, 0.72f));
            if (shorts) {
                rect(c, -46, -104, -6, -90, 0xFFFFFFFF); rect(c, 8, -104, 48, -90, 0xFFF5F5F5);
                rect(c, -34, -92, -16, -14, skin); rect(c, 18, -92, 36, -14, skinD);
                oval(c, -30, -58, -20, -44, skinD); oval(c, 22, -58, 32, -44, shade(skin, 0.82f)); // knees
            } else {
                line(c, -26, -160, -26, -24, shade(pants, 0.65f), 4);
                line(c, 28, -160, 28, -24, shade(pants, 0.6f), 4);
            }
            // shoes with sole + laces
            for (int k = 0; k < 2; k++) {
                float sx0 = k == 0 ? -54 : 4;
                gradRound(c, sx0, -26, sx0 + 52, -4, 11, k == 0 ? 0xFF37474F : 0xFF263238, 0xFF102027);
                rect(c, sx0, -9, sx0 + 52, -1, 0xFFFFFFFF);
                for (int i = 0; i < 3; i++) line(c, sx0 + 16 + i * 9, -22, sx0 + 22 + i * 9, -13, 0xFFFFFFFF, 3);
            }
        }

        // ----- arms (behind torso sides, sleeves + hands) -----
        float shY = -282 + breathe;
        for (int k = 0; k < 2; k++) {
            float dir = k == 0 ? -1 : 1;
            float sw = (k == 0 ? swing : -swing);
            float ex = dir * 88, ey = -205 + sw * 0.55f;      // elbow
            float hx = dir * 100, hy = -158 + sw;              // hand
            if (speaking && k == 1) { ex = 92; ey = -232 + sw * 0.4f; hx = 112; hy = -268 + sw; } // gesture up
            line(c, dir * 48, shY, ex, ey, shirtD, 34);        // sleeve
            line(c, dir * 48, shY - 4, ex, ey - 4, shirt, 26);
            if (type == Model.CharType.RIYA) circ(c, dir * 56, shY + 2, 24, shirt); // puff sleeve
            line(c, ex, ey, hx, hy, skinD, 21);
            line(c, ex, ey - 3, hx, hy - 3, skin, 16);
            circ(c, hx, hy, 14, skin);                          // hand
            c.drawCircle(hx, hy, 14, stroke(OUT, 2.5f));
            for (int fI = 0; fI < 3; fI++)
                line(c, hx + dir * 8, hy + 4 + fI * 5, hx + dir * 17, hy + 8 + fI * 5, skinD, 4);
            if (type == Model.CharType.MA || type == Model.CharType.RIYA) { // bangles
                float bx = ex + (hx - ex) * 0.72f, by = ey + (hy - ey) * 0.72f;
                circ(c, bx, by, 13, 0xFFFFB300); circ(c, bx, by, 9, skin);
                circ(c, bx + dir * 3, by + 7, 12, 0xFFD32F2F); circ(c, bx + dir * 3, by + 7, 8, skin);
            }
        }
        if (type == Model.CharType.DADU) { // walking stick in left hand
            line(c, -100, -170 + swing, -112, -4, 0xFF6D4C41, 9);
            c.drawArc(-122, -196 + swing, -82, -156 + swing, 90, 180, false, stroke(0xFF6D4C41, 9));
        }

        // ----- torso -----
        float tTop = -308 + breathe, tBot = dress ? -200 : -150;
        Path torso = new Path();
        torso.moveTo(-56, tTop + 26);
        torso.quadTo(-60, tTop, -34, tTop - 4);
        torso.lineTo(34, tTop - 4);
        torso.quadTo(60, tTop, 56, tTop + 26);
        torso.lineTo(50, tBot); torso.quadTo(0, tBot + 14, -50, tBot); torso.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(-56, 0, 56, 0, shirt, shirtD, Shader.TileMode.CLAMP));
        c.drawPath(torso, p); p.setShader(null); c.drawPath(torso, stroke(OUT, 3));
        // side shade + centre highlight
        oval(c, 22, tTop + 16, 58, tBot, 0x18000000);
        oval(c, -38, tTop + 14, 2, tBot - 30, 0x22FFFFFF);

        switch (type) {
            case RAFI: { // check shirt: collar, placket, buttons, pocket
                for (int i = 0; i < 4; i++) line(c, -52, tTop + 34 + i * 34, 52, tTop + 34 + i * 34, 0x3300645A, 7);
                for (int i = 0; i < 4; i++) line(c, -39 + i * 26, tTop + 6, -39 + i * 26, tBot, 0x2200645A, 6);
                tri(c, -30, tTop - 2, 0, tTop + 34, -4, tTop - 4, 0xFF004D40);
                tri(c, 30, tTop - 2, 0, tTop + 34, 4, tTop - 4, 0xFF00695C);
                line(c, 0, tTop + 34, 0, tBot, 0xFF004D40, 4);
                for (int i = 0; i < 3; i++) circ(c, 0, tTop + 58 + i * 36, 5, 0xFFFFFFFF);
                gradRound(c, -46, tTop + 66, -14, tTop + 104, 6, 0xFF00897B, 0xFF00695C);
                line(c, -46, tTop + 78, -14, tTop + 78, 0xFFFFD54F, 4);
                rect(c, -50, tBot - 4, 50, tBot + 12, 0xFF5D4037); // belt
                gradRound(c, -13, tBot - 2, 13, tBot + 11, 4, 0xFFFFD54F, 0xFFFF8F00);
                break;
            }
            case RIYA: { // frock bodice, sash bow, necklace
                rect(c, -52, -222, 52, -198, 0xFFFFFFFF);
                tri(c, 0, -210, -34, -228, -30, -192, 0xFFFFD54F);
                tri(c, 0, -210, 34, -228, 30, -192, 0xFFFFC107);
                circ(c, 0, -210, 10, 0xFFFF8F00);
                c.drawArc(-30, tTop - 16, 30, tTop + 34, 20, 140, false, stroke(0xFFFFD54F, 5));
                circ(c, 0, tTop + 30, 8, 0xFFE91E63); circ(c, -2, tTop + 27, 3, 0xFFFFFFFF);
                for (int i = 0; i < 8; i++) circ(c, -42 + (i % 4) * 28, tTop + 46 + (i / 4) * 34, 6, 0x66FFFFFF);
                break;
            }
            case DADU: { // panjabi: collar, buttons, pocket, embroidery
                tri(c, -24, tTop - 2, 0, tTop + 30, -2, tTop - 4, 0xFFD7CCC8);
                tri(c, 24, tTop - 2, 0, tTop + 30, 2, tTop - 4, 0xFFEFE6DA);
                line(c, 0, tTop + 30, 0, tBot, 0xFFBCAAA4, 4);
                for (int i = 0; i < 4; i++) circ(c, 0, tTop + 52 + i * 32, 4.5f, 0xFF8D6E63);
                gradRound(c, 16, tTop + 62, 46, tTop + 98, 6, 0xFFF5EFE2, 0xFFD7CCC8);
                for (int i = 0; i < 5; i++) circ(c, -44 + i * 22, tBot - 12, 3.5f, 0xFFB08968);
                break;
            }
            case MA: { // sari drape with gold edge over blouse
                Path dr = new Path();
                dr.moveTo(-56, tTop + 10); dr.lineTo(40, tTop - 2);
                dr.lineTo(-50, tBot + 8); dr.lineTo(-56, tTop + 60); dr.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(-56, tTop, 40, tBot, 0xFF8E24AA, 0xFF4A148C, Shader.TileMode.CLAMP));
                c.drawPath(dr, p); p.setShader(null);
                line(c, 40, tTop - 2, -50, tBot + 8, 0xFFFFB300, 9);
                line(c, 34, tTop + 8, -44, tBot + 6, 0xFFD32F2F, 4);
                for (int i = 0; i < 6; i++) circ(c, -40 + (i % 3) * 26, tTop + 60 + (i / 3) * 44, 5, 0x55FFD54F);
                c.drawArc(-28, tTop - 14, 28, tTop + 30, 20, 140, false, stroke(0xFFFFB300, 6));
                circ(c, 0, tTop + 26, 7, 0xFFFFD54F);
                break;
            }
            case KRISHAK: { // shirt + gamcha on shoulder
                tri(c, -26, tTop - 2, 0, tTop + 28, -2, tTop - 4, shirtD);
                tri(c, 26, tTop - 2, 0, tTop + 28, 2, tTop - 4, shirtD);
                for (int i = 0; i < 3; i++) circ(c, 0, tTop + 48 + i * 34, 5, 0xFF1B5E20);
                Path gm = new Path(); // red-check gamcha
                gm.moveTo(18, tTop - 6); gm.lineTo(54, tTop + 16); gm.lineTo(44, tBot + 26);
                gm.lineTo(16, tBot + 10); gm.close();
                c.drawPath(gm, fill(0xFFE53935));
                for (int i = 0; i < 4; i++) line(c, 20, tTop + 26 + i * 34, 50, tTop + 40 + i * 34, 0xFFFFFFFF, 4);
                line(c, 32, tTop, 28, tBot + 18, 0xFFFFFFFF, 4);
                break;
            }
            case DAKTAR: { // coat, shirt+tie, stethoscope, pockets, pen
                tri(c, -26, tTop - 2, 26, tTop - 2, 0, tTop + 92, 0xFF90CAF9);
                tri(c, -9, tTop + 6, 9, tTop + 6, 0, tTop + 78, 0xFFB71C1C); // tie
                tri(c, -26, tTop - 2, -52, tTop + 30, -16, tTop + 96, 0xFFECEFF1); // lapels
                tri(c, 26, tTop - 2, 52, tTop + 30, 16, tTop + 96, 0xFFE0E6EA);
                line(c, -16, tTop + 96, -20, tBot, 0xFFB0BEC5, 4);
                line(c, 16, tTop + 96, 20, tBot, 0xFFB0BEC5, 4);
                gradRound(c, -48, tBot - 52, -22, tBot - 16, 5, 0xFFFFFFFF, 0xFFCFD8DC);
                gradRound(c, 22, tBot - 52, 48, tBot - 16, 5, 0xFFFFFFFF, 0xFFCFD8DC);
                rect(c, 30, tTop + 58, 37, tTop + 84, 0xFF1565C0); // pen
                c.drawArc(-36, tTop - 18, 36, tTop + 66, 15, 150, false, stroke(0xFF263238, 8));
                line(c, 30, tTop + 52, 38, tTop + 96, 0xFF263238, 7);
                circ(c, 39, tTop + 104, 13, 0xFF78909C);
                circ(c, 39, tTop + 104, 8, 0xFFB0BEC5); circ(c, 36, tTop + 100, 3, 0xFFFFFFFF);
                break;
            }
        }

        // ----- neck + head -----
        rect(c, -17, -336, 17, -296, skinD);
        oval(c, -17, -318, 17, -296, shade(skin, 0.8f));
        float headTilt = speaking ? (float) Math.sin(t * 3.2) * 2.2f : (float) Math.sin(t * 1.6) * 1.4f;
        c.save(); c.translate(0, -382); c.rotate(headTilt); c.translate(0, 382);
        // back hair (girls) behind head
        if (type == Model.CharType.RIYA || type == Model.CharType.MA) {
            // long hair falling at the SIDES only (never across the chin)
            gradOval(c, -84, -458, -46, -272, 0xFF3E2723, 0xFF120A06);
            gradOval(c, 46, -458, 84, -272, 0xFF3E2723, 0xFF120A06);
            gradOval(c, -76, -470, 76, -392, 0xFF3E2723, 0xFF1B0F08);
        }
        // ears with inner detail + earrings
        for (int k = 0; k < 2; k++) {
            float ex = k == 0 ? -68 : 68;
            circ(c, ex, -374, 15, skin); c.drawCircle(ex, -374, 15, stroke(OUT, 2.5f));
            oval(c, ex - 7, -382, ex + 7, -364, skinD);
            if (dress) { circ(c, ex, -352, 6, 0xFFFFB300); circ(c, ex - 2, -354, 2, 0xFFFFFFFF); }
        }
        // face: gradient + jaw shade + outline
        gradOval(c, -70, -452, 70, -308, shade(skin, 1.06f), skinD);
        c.drawOval(-70, -452, 70, -308, stroke(OUT, 3));
        oval(c, -58, -352, -18, -316, 0x14FFFFFF);
        // nose
        c.drawArc(-7, -362, 9, -338, 300, 110, false, stroke(skinD, 4));
        circ(c, 3, -342, 2.6f, shade(skin, 0.78f));
        // cheeks
        oval(c, -58, -356, -30, -332, 0x40F48FB1); oval(c, 30, -356, 58, -332, 0x40F48FB1);

        // ----- hair / headwear -----
        switch (type) {
            case RIYA: {
                Path hr = new Path();
                hr.moveTo(-72, -392); hr.quadTo(-76, -472, 0, -476);
                hr.quadTo(76, -472, 72, -392); hr.quadTo(48, -430, 22, -424);
                hr.quadTo(0, -438, -24, -424); hr.quadTo(-50, -432, -72, -392); hr.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, -476, 0, -390, 0xFF4E342E, 0xFF160C07, Shader.TileMode.CLAMP));
                c.drawPath(hr, p); p.setShader(null);
                for (int i = 0; i < 5; i++)
                    c.drawArc(-58 + i * 26, -468, -6 + i * 26, -398, 200, 120, false, stroke(0xFF6D4C41, 4));
                // braid with segments + bow
                for (int i = 0; i < 5; i++) {
                    float by = -398 + i * 30;
                    oval(c, 58, by, 88, by + 34, i % 2 == 0 ? 0xFF2A1A10 : 0xFF3E2723);
                    line(c, 62, by + 8, 84, by + 26, 0xFF5D4037, 4);
                }
                tri(c, 73, -238, 44, -256, 48, -222, 0xFFE91E63);
                tri(c, 73, -238, 102, -256, 98, -222, 0xFFF06292);
                circ(c, 73, -238, 9, 0xFFC2185B);
                // flower clip
                for (int k = 0; k < 5; k++) {
                    double a = k * Math.PI * 2 / 5;
                    circ(c, -44 + (float) Math.cos(a) * 11, -438 + (float) Math.sin(a) * 11, 9, 0xFFFFEB3B);
                }
                circ(c, -44, -438, 7, 0xFFFF9800);
                break;
            }
            case MA: {
                Path hr = new Path();
                hr.moveTo(-72, -396); hr.quadTo(-74, -470, 0, -474);
                hr.quadTo(74, -470, 72, -396); hr.quadTo(40, -428, 0, -430);
                hr.quadTo(-42, -428, -72, -396); hr.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, -474, 0, -392, 0xFF3E2723, 0xFF120A06, Shader.TileMode.CLAMP));
                c.drawPath(hr, p); p.setShader(null);
                line(c, 0, -472, 0, -432, 0xFFD32F2F, 5); // sindoor line
                circ(c, 0, -464, 27, 0xFF201109); // bun
                c.drawArc(-24, -486, 24, -442, 190, 150, false, stroke(0xFF5D4037, 5));
                for (int k = 0; k < 6; k++) { // jasmine in bun
                    double a = k * Math.PI / 3;
                    circ(c, (float) Math.cos(a) * 24, -464 + (float) Math.sin(a) * 20, 6, 0xFFFFFFFF);
                }
                circ(c, 0, -406, 8, 0xFFD32F2F); circ(c, -2, -409, 2.5f, 0xFFFFCDD2); // tip
                break;
            }
            case DADU: {
                // white tupi cap + side hair
                Path cap = new Path();
                cap.moveTo(-64, -420); cap.quadTo(-60, -482, 0, -484);
                cap.quadTo(60, -482, 64, -420); cap.quadTo(0, -404, -64, -420); cap.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, -484, 0, -408, 0xFFFFFFFF, 0xFFD7CCC8, Shader.TileMode.CLAMP));
                c.drawPath(cap, p); p.setShader(null); c.drawPath(cap, stroke(OUT, 3));
                for (int i = 0; i < 7; i++) line(c, -48 + i * 16, -452, -44 + i * 15, -420, 0xFFBCAAA4, 3);
                oval(c, -72, -428, -52, -372, 0xFFEEEEEE); oval(c, 52, -428, 72, -372, 0xFFEEEEEE);
                // beard with strands (mouth drawn after, on top centre)
                Path bd = new Path();
                bd.moveTo(-56, -382); bd.quadTo(-58, -300, 0, -282);
                bd.quadTo(58, -300, 56, -382); bd.quadTo(30, -352, 0, -354);
                bd.quadTo(-32, -352, -56, -382); bd.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, -382, 0, -282, 0xFFFFFFFF, 0xFFCFD8DC, Shader.TileMode.CLAMP));
                c.drawPath(bd, p); p.setShader(null);
                for (int i = 0; i < 7; i++)
                    c.drawArc(-48 + i * 15, -356, -18 + i * 15, -292, 40, 100, false, stroke(0xFFB0BEC5, 3.5f));
                break;
            }
            case KRISHAK: {
                oval(c, -66, -438, 66, -398, 0xFF212121); // hair under hat
                gradOval(c, -104, -440, 104, -398, 0xFFFFD54F, 0xFFFF8F00); // brim
                c.drawOval(-104, -440, 104, -398, stroke(0xFF8D6E00, 3));
                for (int i = 0; i < 5; i++)
                    c.drawArc(-96 + i * 8, -438 + i * 3, 96 - i * 8, -400 - i * 3, 15, 150, false, stroke(0x66B8860B, 3));
                Path dome = new Path();
                dome.moveTo(-56, -422); dome.quadTo(-50, -488, 0, -490);
                dome.quadTo(50, -488, 56, -422); dome.quadTo(0, -406, -56, -422); dome.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, -490, 0, -410, 0xFFFFECB3, 0xFFFFA000, Shader.TileMode.CLAMP));
                c.drawPath(dome, p); p.setShader(null); c.drawPath(dome, stroke(0xFF8D6E00, 3));
                for (int i = 0; i < 6; i++) line(c, -42 + i * 17, -462, -46 + i * 18, -424, 0xFFB8860B, 3.5f);
                rect(c, -57, -432, 57, -418, 0xFF2E7D32); // hat band
                break;
            }
            case DAKTAR: {
                Path hr = new Path();
                hr.moveTo(-70, -400); hr.quadTo(-72, -468, -6, -474);
                hr.quadTo(66, -470, 70, -404); hr.quadTo(38, -436, 4, -430);
                hr.quadTo(-40, -438, -70, -400); hr.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, -474, 0, -400, 0xFF455A64, 0xFF102027, Shader.TileMode.CLAMP));
                c.drawPath(hr, p); p.setShader(null);
                for (int i = 0; i < 4; i++)
                    c.drawArc(-52 + i * 28, -466, -4 + i * 28, -406, 205, 110, false, stroke(0xFF78909C, 4));
                break;
            }
            default: { // RAFI spiky hair with highlight
                Path hr = new Path();
                hr.moveTo(-70, -398);
                hr.quadTo(-74, -452, -44, -462); hr.lineTo(-52, -486); hr.lineTo(-26, -466);
                hr.lineTo(-16, -494); hr.lineTo(2, -468); hr.lineTo(18, -490); hr.lineTo(28, -464);
                hr.lineTo(52, -478); hr.lineTo(50, -452);
                hr.quadTo(74, -440, 70, -398); hr.quadTo(40, -428, 0, -426);
                hr.quadTo(-42, -428, -70, -398); hr.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, -494, 0, -398, 0xFF4E342E, 0xFF140B06, Shader.TileMode.CLAMP));
                c.drawPath(hr, p); p.setShader(null);
                c.drawArc(-52, -468, 30, -410, 195, 105, false, stroke(0xFF795548, 6));
                c.drawArc(-30, -478, 52, -416, 200, 95, false, stroke(0xFF5D4037, 5));
            }
        }

        // ----- eyes: iris, highlight, lashes, blink -----
        float blinkPhase = (t * 0.45f + type.ordinal() * 0.37f) % 1f;
        boolean blink = blinkPhase > 0.965f;
        float px = look * 7;
        int iris = type == Model.CharType.DADU ? 0xFF5D4037 : 0xFF3E2723;
        for (int k = 0; k < 2; k++) {
            float ex = k == 0 ? -27 : 27;
            if (blink) {
                c.drawArc(ex - 13, -392, ex + 13, -372, 15, 150, false, stroke(0xFF3E2723, 5));
            } else {
                oval(c, ex - 14, -396, ex + 14, -366, 0xFFFFFFFF);
                c.drawOval(ex - 14, -396, ex + 14, -366, stroke(OUT, 2.5f));
                circ(c, ex + px, -381, 9, iris);
                circ(c, ex + px, -381, 4.5f, 0xFF120A06);
                circ(c, ex + px - 3, -385, 3, 0xFFFFFFFF);
                circ(c, ex + px + 3.5f, -377, 1.7f, 0xCCFFFFFF);
                c.drawArc(ex - 14, -398, ex + 14, -370, 185, 170, false, stroke(0xFF2A1A10, 5)); // upper lid
                if (dress) for (int li = 0; li < 3; li++) // lashes
                    line(c, ex + (k == 0 ? -12 : 12) + (k == 0 ? li * 3 : -li * 3), -392 - li * 2,
                            ex + (k == 0 ? -19 : 19) + (k == 0 ? li * 4 : -li * 4), -398 - li * 3, 0xFF212121, 3.5f);
            }
        }
        // brows (expression)
        float browY = speaking ? -410 : -405;
        int browCol = type == Model.CharType.DADU ? 0xFFECEFF1 : 0xFF3E2723;
        c.drawArc(-44, browY - 8, -12, browY + 12, 195, 140, false, stroke(browCol, type == Model.CharType.DADU ? 9 : 6.5f));
        c.drawArc(12, browY - 8, 44, browY + 12, 205, 140, false, stroke(browCol, type == Model.CharType.DADU ? 9 : 6.5f));
        if (type == Model.CharType.DAKTAR) { // glasses over eyes
            c.drawCircle(-27, -381, 22, stroke(0xFF263238, 5));
            c.drawCircle(27, -381, 22, stroke(0xFF263238, 5));
            line(c, -5, -384, 5, -384, 0xFF263238, 5);
            line(c, -49, -386, -68, -392, 0xFF263238, 4);
            line(c, 49, -386, 68, -392, 0xFF263238, 4);
            line(c, -38, -368, -24, -392, 0x55FFFFFF, 6);
        }
        // ----- mouth: only speaker opens -----
        if (mouth < 0.06f) { // gentle smile
            c.drawArc(-19, -348, 19, -318, 25, 130, false, stroke(0xFF8E3B2F, 5.5f));
            if (dress) oval(c, -13, -334, 13, -326, 0x66E91E63); // lip tint
        } else {
            float mh = 6 + mouth * 34, mw = 15 + mouth * 14;
            oval(c, -mw, -336 - mh / 2, mw, -336 + mh / 2, 0xFF6D1420);
            c.drawOval(-mw, -336 - mh / 2, mw, -336 + mh / 2, stroke(0xFF8E3B2F, 3.5f));
            if (mouth > 0.3f) oval(c, -mw * 0.72f, -336 - mh / 2 + 2, mw * 0.72f, -336 - mh * 0.14f, 0xFFFFFFFF); // teeth
            if (mouth > 0.45f) oval(c, -mw * 0.58f, -336 + mh * 0.1f, mw * 0.58f, -336 + mh * 0.46f, 0xFFE57373); // tongue
        }
        if (type == Model.CharType.DADU) { // moustache above mouth
            oval(c, -38, -356, 2, -338, 0xFFFAFAFA); oval(c, -2, -356, 38, -338, 0xFFECEFF1);
            for (int i = 0; i < 4; i++) line(c, -32 + i * 9, -350, -26 + i * 9, -342, 0xFFB0BEC5, 3);
            for (int i = 0; i < 4; i++) line(c, 8 + i * 9, -350, 14 + i * 9, -342, 0xFFB0BEC5, 3);
        }
        c.restore(); // head tilt
        c.restore(); // character
    }

    // ---------- caption ----------
    private void drawCaption(Canvas c, Model.Line line, float prog) {
        p.setStyle(Paint.Style.FILL); p.setColor(0xE6111111);
        c.drawRoundRect(28, 1052, 692, 1246, 26, 26, p);
        c.drawRoundRect(28, 1052, 692, 1246, 26, 26, stroke(0x55FFD54F, 3));
        String speakerName = Model.displayName(line.speaker); // custom name if renamed
        tp.setTextSize(32); tp.setTypeface(Typeface.DEFAULT_BOLD);
        tp.setTextAlign(Paint.Align.LEFT);
        float chipW = Math.min(600f, tp.measureText(speakerName) + 44f);
        p.setColor(line.speaker.color);
        c.drawRoundRect(52, 1072, 52 + chipW, 1120, 24, 24, p);
        tp.setColor(0xFFFFFFFF);
        c.drawText(speakerName, 72, 1108, tp);
        tp.setTextSize(40);
        String[] words = line.text.split("\\s+");
        int cur = Math.min(words.length - 1, (int) (prog * words.length));
        float x = 56, y = 1178;
        for (int i = 0; i < words.length; i++) {
            float w = tp.measureText(words[i] + " ");
            if (x + w > 672 && x > 56) { x = 56; y += 50; if (y > 1238) break; }
            tp.setColor(i == cur ? 0xFFFFEB3B : 0xFFFFFFFF);
            c.drawText(words[i], x, y, tp);
            x += w;
        }
    }
}
