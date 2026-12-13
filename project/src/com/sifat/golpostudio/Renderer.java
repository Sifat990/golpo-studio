package com.sifat.golpostudio;

import android.graphics.*;
import java.util.List;

/** All-original vector scenes + characters, drawn on Canvas.
 *  v0.4: 9:16 (720x1280) AND 16:9 (1280x720) layouts, high-quality layered
 *  scenes (depth, atmospheric light, detailed trees), selectable Bengali font.
 *  v0.5: a character walks in ONLY on first appearance and then stays on
 *  stage at a fixed home slot — never re-enters from the side on later lines.
 *  v1.1: age progression — time-skip lines age everyone (child taller/adult,
 *  grey hair+beard+wrinkles when old), giver extends hand with money/item,
 *  speaker always stays on screen in front. */
public class Renderer {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int OUT = 0xFF2B1A12; // v1.2 bold hand-drawn outline (opaque)
    public Typeface fontRegular, fontBold; // selected Bengali font (v0.4)
    public java.util.List<Bitmap> clipFrames; // v1.1 ready-clip frames
    public float clipFps = 8;
    private float LW = 720, LH = 1280;     // logical canvas size
    private boolean land = false;

    public void draw(Canvas cv, int W, int H, List<Model.Line> lines, float[] durs,
                     float t, float[] envelope, int scene) {
        land = W > H;
        LW = land ? 1280 : 720; LH = land ? 720 : 1280;
        float s = Math.min(W / LW, H / LH);
        cv.save();
        cv.translate((W - LW * s) / 2f, (H - LH * s) / 2f);
        cv.scale(s, s);
        cv.clipRect(0, 0, LW, LH);
        float acc = 0; int idx = lines.size() - 1; float lt = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (t < acc + durs[i]) { idx = i; lt = t - acc; break; }
            acc += durs[i]; lt = durs[i];
        }
        Model.Line line = lines.get(idx);
        // v1.1 scene auto-adds from the story per line; manual picker overrides
        drawScene(cv, scene >= 0 ? scene : line.scene, t);
        if (line.clip) { // v1.1 ready clip fills the frame at its timeline slot
            if (clipFrames != null && !clipFrames.isEmpty()) {
                int fi = Math.min(clipFrames.size() - 1, Math.max(0, (int) (lt * clipFps)));
                Bitmap bmp = clipFrames.get(fi);
                float sc2 = Math.max(LW / bmp.getWidth(), LH / bmp.getHeight());
                float dw = bmp.getWidth() * sc2, dh = bmp.getHeight() * sc2;
                cv.drawBitmap(bmp, null, new RectF((LW - dw) / 2, (LH - dh) / 2,
                        (LW + dw) / 2, (LH + dh) / 2), p);
            }
            drawCaption(cv, line, lt / Math.max(0.1f, durs[idx]));
            cv.restore();
            return;
        }
        float mouthT = t; // voice pauses during ready-clip segment
        { float a2 = 0; for (int i = 0; i < idx; i++) { if (lines.get(i).clip) mouthT -= durs[i]; a2 += durs[i]; } }
        float mouth = mouthAt(Math.max(0, mouthT), envelope, lt, durs[idx]);
        float ground = land ? 612 : 1010;
        float cScale = land ? 0.80f : 1.0f;
        // Stage model (v0.5 bug fix): every character has ONE fixed home slot
        // (by order of first speaking appearance) and ONE entrance moment.
        // The opening pair walks in together at t=0; any later character
        // walks in at the start of their first line. After that entrance a
        // character STAYS on stage at home for the rest of the video — a
        // later line never teleports them back to the side to re-enter.
        // (Old bug: the listener was already drawn on stage, yet their first
        // speaking line still triggered the walk-in, so they vanished to the
        // edge and came in again.) Position is a pure function of t, so
        // preview scrubbing and export agree frame for frame.
        java.util.List<Model.Line> order = new java.util.ArrayList<>();
        java.util.List<Float> firstStart = new java.util.ArrayList<>();
        float lineStart = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).clip) { lineStart += durs[i]; continue; }
            boolean seen=false;
            for(Model.Line o:order) if(o.actorKey().equals(lines.get(i).actorKey())) seen=true;
            if (!seen) {
                order.add(lines.get(i));
                firstStart.add(lineStart);
            }
            lineStart += durs[i];
        }
        int total = order.size();
        if (total > 2) cScale *= (total == 3 ? 0.85f : 0.72f);
        float[] home = new float[total];
        for (int sIdx = 0; sIdx < total; sIdx++) home[sIdx] = homeX(sIdx, total);
        int sSlot = 0;
        for(int i=0;i<order.size();i++) if(order.get(i).actorKey().equals(line.actorKey())) sSlot=i;
        // Non-speakers first (in slot order), speaker last / in front.
        for (int pass = 0; pass < 2; pass++) {
            for (int sIdx = 0; sIdx < total; sIdx++) {
                boolean speaking = sIdx == sSlot;
                if ((pass == 0) == speaking) continue;
                float enterAt = sIdx < 2 ? 0f : firstStart.get(sIdx);
                if (t < enterAt) continue; // not on stage yet
                float walk = Math.min(1f, Math.max(0f, (t - enterAt) / 0.7f));
                float ease = 1 - (1 - walk) * (1 - walk);
                float from = home[sIdx] <= LW / 2 ? -170 : LW + 170;
                float x = from + ease * (home[sIdx] - from);
                float bob = walk < 1
                        ? (float) Math.abs(Math.sin(t * 10 + sIdx)) * 10 * cScale
                        : (float) Math.abs(Math.sin(t * (speaking ? 2.2 : 1.8) + sIdx)) * (speaking ? 4 : 3) * cScale;
                int look = 0;
                if (total > 1) {
                    // Speaker looks at the nearest other character on stage;
                    // everyone else looks at the speaker.
                    float target = home[sSlot];
                    if (speaking) {
                        float best = Float.MAX_VALUE;
                        for (int o = 0; o < total; o++) {
                            if (o == sIdx) continue;
                            float oEnter = o < 2 ? 0f : firstStart.get(o);
                            if (t < oEnter) continue;
                            float d = Math.abs(home[o] - home[sIdx]);
                            if (d < best) { best = d; target = home[o]; }
                        }
                        if (best == Float.MAX_VALUE) target = home[sIdx];
                    }
                    look = target > home[sIdx] ? 1 : (target < home[sIdx] ? -1 : 0);
                }
                // v1.1 age of THIS actor on THIS line (time-skip snapshot)
                Integer ageObj = line.ages.get(order.get(sIdx).actorKey());
                int age = ageObj != null ? ageObj : 25;
                float aScale = age < 13 ? 0.78f : age < 20 ? 0.90f
                        : age >= 65 ? 0.94f : age >= 55 ? 0.98f : 1f;
                boolean giving = order.get(sIdx).actorKey().equals(line.giveActorKey);
                int giveDir = look != 0 ? look : (home[sIdx] <= LW / 2 ? 1 : -1);
                if (order.get(sIdx).custom != null) {
                    // v1.0 rigged Character Creator / pack character.
                    // Story view is front/three-quarter; turnaround preview
                    // stays in the Creator so scenes keep one identity.
                    CharacterConfig cc = order.get(sIdx).custom.copy();
                    if (cc.get("view").equals("Turnaround") || cc.get("view").equals("Back")
                            || cc.get("view").equals("Side")) cc.set("view","Front");
                    if (cc.get("pose").equals("Sleeping")) cc.set("pose","Idle");
                    // v1.1 age the rigged character, identity otherwise unchanged
                    cc.set("age", String.valueOf(age));
                    int baseH = cc.getInt("height", 100);
                    cc.set("height", String.valueOf(Math.round(baseH * aScale
                            / (order.get(sIdx).custom.getInt("age",25) < 13 ? 0.78f : 1f))));
                    if (age >= 65) { cc.set("hairColor","Grey"); cc.set("brow","Grey");
                        if (cc.get("gender").equals("Male") && cc.get("beard").equals("None"))
                            cc.set("beard","Grey Full Beard"); }
                    else if (age >= 20 && cc.get("gender").equals("Male")
                            && cc.get("beard").equals("None")) cc.set("beard","Moustache");
                    if (giving) { cc.set("giveItem", line.giveItem);
                        cc.set("giveDir", String.valueOf(giveDir)); }
                    new CharacterRenderer().draw(cv, x, ground,
                            cScale * (speaking ? 1.02f : 0.94f), cc,
                            speaking ? mouth : 0f, t, speaking, look);
                } else {
                    drawCharacter(cv, x, ground,
                            cScale * aScale * (speaking ? 1f : 0.92f), order.get(sIdx).speaker,
                            speaking ? mouth : 0f, bob, look, speaking, t,
                            age, giving, giveDir, line.giveItem);
                }
            }
        }
        drawCaption(cv, line, lt / Math.max(0.1f, durs[idx]));
        // title pill (measured, centred)
        tp.setTypeface(fontBold != null ? fontBold : Typeface.DEFAULT_BOLD);
        tp.setTextSize(land ? 27 : 30); tp.setTextAlign(Paint.Align.CENTER);
        String ttl = "🎬 গল্প Studio";
        float tw = tp.measureText(ttl) + 52;
        p.setStyle(Paint.Style.FILL); p.setColor(0xAA10231B);
        cv.drawRoundRect(LW / 2 - tw / 2, 16, LW / 2 + tw / 2, land ? 64 : 70, 26, 26, p);
        tp.setColor(0xFFFFD54F);
        cv.drawText(ttl, LW / 2, land ? 51 : 57, tp);
        if (!line.timeLabel.isEmpty()) { // v1.1 time-skip badge
            tp.setTextSize(land ? 26 : 29);
            float bw = tp.measureText(line.timeLabel) + 48;
            float by = land ? 74 : 82;
            p.setStyle(Paint.Style.FILL); p.setColor(0xE6FF8F00);
            cv.drawRoundRect(LW / 2 - bw / 2, by, LW / 2 + bw / 2, by + 46, 23, 23, p);
            tp.setColor(0xFFFFFFFF);
            cv.drawText(line.timeLabel, LW / 2, by + 33, tp);
        }
        cv.restore();
    }

    /** Fixed home slot for a character; never changes during the video, so
     *  nobody shifts or re-enters when another character starts speaking. */
    private float homeX(int slot, int total) {
        if (total <= 1) return LW / 2;
        if (total == 2) return slot == 0 ? (land ? 430 : 240) : (land ? 850 : 500);
        float margin = land ? 190 : 120;
        return margin + slot * (LW - 2 * margin) / (total - 1);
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
    private void circ(Canvas c, float x, float y, float r, int col) { c.drawCircle(x, y, r, fill(col));
        if (((col>>>24)&255)>200 && r>=9) c.drawCircle(x, y, r, stroke(OUT, Math.min(6f, r*0.32f))); }
    private void oval(Canvas c, float l, float t, float r, float b, int col) { c.drawOval(l, t, r, b, fill(col));
        if (((col>>>24)&255)>200 && (r-l)>=26 && (b-t)>=20) c.drawOval(l, t, r, b, stroke(OUT, 5.5f)); }
    private void tri(Canvas c, float x1, float y1, float x2, float y2, float x3, float y3, int col) {
        Path pa = new Path(); pa.moveTo(x1, y1); pa.lineTo(x2, y2); pa.lineTo(x3, y3); pa.close();
        c.drawPath(pa, fill(col));
        if (((col>>>24)&255)>200) c.drawPath(pa, stroke(OUT, 5));
    }
    private void line(Canvas c, float x1, float y1, float x2, float y2, int col, float w) {
        if (w >= 13 && ((col>>>24)&255) > 200) c.drawLine(x1, y1, x2, y2, stroke(OUT, w + 8));
        c.drawLine(x1, y1, x2, y2, stroke(col, w));
    }
    private void gradRect(Canvas c, float l, float t, float r, float b, int top, int bot) {
        c.drawRect(l, t, r, b, fill(top)); // v1.2 flat
    }
    private void gradOval(Canvas c, float l, float t, float r, float b, int top, int bot) {
        c.drawOval(l, t, r, b, fill(top)); // v1.2 flat + bold outline
        if (((top>>>24)&255)>200 && (r-l)>=26 && (b-t)>=20) c.drawOval(l, t, r, b, stroke(OUT, 5.5f));
    }
    private void gradRound(Canvas c, float l, float t, float r, float b, float rad, int top, int bot) {
        c.drawRoundRect(l, t, r, b, rad, rad, fill(top)); // v1.2 flat
        c.drawRoundRect(l, t, r, b, rad, rad, stroke(OUT, 5.5f));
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
    /** High-quality tree: tapered trunk, branches, layered foliage
     *  (dark base -> mid -> sunlit top), leaf speckles, fruit, vines. */
    private void tree(Canvas c, float x, float y, float s, float t) {
        float sway = (float) Math.sin(t * 0.9 + x * 0.05) * 4 * s;
        oval(c, x - 70 * s, y - 8 * s, x + 70 * s, y + 12 * s, 0x2A1B3A14); // ground shade
        // roots + tapered trunk with bark shading
        for (int i = -1; i <= 1; i++)
            line(c, x + i * 6 * s, y - 26 * s, x + i * 30 * s, y + 2 * s, 0xFF4E2E17, 8 * s);
        Path tr = new Path();
        tr.moveTo(x - 16 * s, y); tr.quadTo(x - 9 * s, y - 80 * s, x - 6 * s, y - 132 * s);
        tr.lineTo(x + 8 * s, y - 132 * s); tr.quadTo(x + 11 * s, y - 70 * s, x + 18 * s, y); tr.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(x - 16 * s, 0, x + 18 * s, 0, 0xFF8A5A33, 0xFF3E2412, Shader.TileMode.CLAMP));
        c.drawPath(tr, p); p.setShader(null); c.drawPath(tr, stroke(OUT, 5.5f));
        for (int i = 0; i < 4; i++)
            line(c, x - 8 * s + i * 6 * s, y - 10 * s, x - 5 * s + i * 5 * s, y - 110 * s, 0x66402A12, 2.6f * s);
        line(c, x, y - 112 * s, x - 54 * s, y - 168 * s, 0xFF5D3A1F, 10 * s);
        line(c, x + 2 * s, y - 120 * s, x + 58 * s, y - 176 * s, 0xFF5D3A1F, 10 * s);
        line(c, x, y - 128 * s, x - 14 * s, y - 196 * s, 0xFF4E2E17, 8 * s);
        // layered foliage blobs: {dx,dy,r,shadeLevel}
        float[][] blobs = {
            {-58,-168,52,0},{58,-168,52,0},{0,-196,66,0},{-84,-140,40,0},{84,-140,40,0},
            {-46,-196,50,1},{48,-200,50,1},{0,-232,58,1},{-78,-172,40,1},{78,-174,40,1},
            {-30,-228,44,2},{34,-236,42,2},{2,-262,46,2},{-62,-206,34,2},{64,-210,32,2},
            {-16,-256,30,3},{28,-262,26,3},{0,-284,28,3}};
        int[] cols = {0xFF14532D, 0xFF1E6B34, 0xFF2E8B47, 0xFF57B25E};
        for (float[] bl : blobs) {
            float cx = x + sway * (0.4f + bl[3] * 0.25f) + bl[0] * s, cy = y + bl[1] * s, r = bl[2] * s;
            gradOval(c, cx - r, cy - r * 0.88f, cx + r, cy + r * 0.88f,
                    shade(cols[(int) bl[3]], 1.18f), shade(cols[(int) bl[3]], 0.78f));
        }
        // leaf speckles (deterministic) + sunlit rim
        for (int i = 0; i < 46; i++) {
            float lx = x + sway + (((i * 53) % 190) - 95) * s;
            float ly = y - (138 + (i * 37) % 150) * s;
            circ(c, lx, ly, (2.4f + (i % 3)) * s, i % 3 == 0 ? 0xAA9CCC65 : 0x7743A047);
        }
        c.drawArc(x - 92 * s + sway, y - 300 * s, x + 70 * s + sway, y - 150 * s, 195, 95, false, stroke(0x66C5E1A5, 5 * s));
        for (int i = 0; i < 8; i++) { // fruit with highlight
            float fx = x + sway + ((i * 41) % 130 - 65) * s, fy = y - (150 + (i * 31) % 105) * s;
            circ(c, fx, fy, 6.5f * s, 0xFFFF7043); circ(c, fx - 2 * s, fy - 2 * s, 2.2f * s, 0xFFFFCCBC);
        }
        // hanging vine
        float vx = x - 70 * s + sway;
        line(c, vx, y - 150 * s, vx + 6 * s, y - 86 * s, 0xFF2E7D32, 3 * s);
        for (int i = 0; i < 4; i++) oval(c, vx - 7 * s, y - (140 - i * 15) * s, vx + 7 * s, y - (128 - i * 15) * s, 0xFF43A047);
    }
    private void bush(Canvas c, float x, float y, float s, float t, int base) {
        float sway = (float) Math.sin(t * 1.3 + x * 0.07) * 2 * s;
        float[][] bl = {{-42,-16,34},{0,-30,42},{42,-16,34},{-20,-38,32},{22,-40,30},{0,-52,28}};
        for (int i = 0; i < bl.length; i++) {
            float cx = x + sway + bl[i][0] * s, cy = y + bl[i][1] * s, r = bl[i][2] * s;
            gradOval(c, cx - r, cy - r * 0.8f, cx + r, cy + r * 0.8f,
                    shade(base, 1.15f + i * 0.05f), shade(base, 0.7f));
        }
        for (int i = 0; i < 16; i++) {
            float lx = x + sway + (((i * 37) % 110) - 55) * s, ly = y - (12 + (i * 23) % 52) * s;
            circ(c, lx, ly, 2.6f * s, 0x99AED581);
            if (i % 4 == 0) circ(c, lx + 6 * s, ly - 4 * s, 4 * s, i % 8 == 0 ? 0xFFF48FB1 : 0xFFFFF59D);
        }
    }
    private void distantTree(Canvas c, float x, float y, float s, int col) {
        rect(c, x - 3 * s, y - 34 * s, x + 3 * s, y, shade(col, 0.75f));
        oval(c, x - 34 * s, y - 96 * s, x + 34 * s, y - 30 * s, col);
        oval(c, x - 22 * s, y - 112 * s, x + 24 * s, y - 52 * s, shade(col, 1.12f));
    }
    private void sunGlow(Canvas c, float x, float y, float r, float t) {
        sun(c, x, y, r, t);
    }
    private void lightWash(Canvas c) { /* v1.2: no soft wash — flat sharp art */ }
    private void treeline(Canvas c, float y, float t, int col) {
        for (float x = -20; x < LW + 40; x += 64) {
            float s = 0.55f + ((int) (x / 64) % 3) * 0.16f;
            distantTree(c, x + ((int) (x / 64) % 2) * 18, y + 6, s, col);
        }
    }

    private void house(Canvas c, float x, float y, float w, int wall, int roof) {
        float h = w * 0.62f;
        gradRect(c, x, y - h, x + w, y, shade(wall, 1.03f), shade(wall, 0.86f));
        c.drawRect(x, y - h, x + w, y, stroke(OUT, 6));
        // tiled roof
        Path rf = new Path();
        rf.moveTo(x - 18, y - h); rf.lineTo(x + w / 2, y - w * 1.08f); rf.lineTo(x + w + 18, y - h); rf.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, y - w * 1.08f, 0, y - h, shade(roof, 1.25f), shade(roof, 0.75f), Shader.TileMode.CLAMP));
        c.drawPath(rf, p); p.setShader(null);
        c.drawPath(rf, stroke(OUT, 6));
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
        float span = Math.max(60, LH - top - 14);
        int n = land ? 90 : 52;
        for (int i = 0; i < n; i++) {
            float x = (i * 167 + 23) % (int) LW, y = top + (i * 89) % (int) span;
            float sc = 0.7f + (y - top) / span * 0.9f; // nearer = bigger
            float sway = (float) Math.sin(t * 2 + i) * 3 * sc;
            line(c, x, y, x - 5 * sc + sway, y - 19 * sc, 0xFF2E7D32, 3 * sc);
            line(c, x + 6 * sc, y, x + 11 * sc + sway, y - 16 * sc, 0xFF43A047, 3 * sc);
            line(c, x + 3 * sc, y, x + 3 * sc + sway, y - 23 * sc, 0xFF66BB6A, 2.6f * sc);
            if (i % 3 == 0) {
                int col = i % 9 == 0 ? 0xFFE91E63 : (i % 6 == 0 ? 0xFFFFEB3B : 0xFFFFFFFF);
                for (int k = 0; k < 5; k++) {
                    double an = k * Math.PI * 2 / 5;
                    circ(c, x + 3 * sc + (float) Math.cos(an) * 6 * sc, y - 26 * sc + (float) Math.sin(an) * 6 * sc, 5 * sc, col);
                }
                circ(c, x + 3 * sc, y - 26 * sc, 4 * sc, 0xFFFF9800);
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

    /** v0.4 high-quality scenes: sky depth, far hills/treeline, mid layer,
     *  foreground framing, atmospheric light. Adapts to 9:16 and 16:9. */
    private void drawScene(Canvas c, int scene, float t) {
        float HZ = LH * 0.52f; // horizon
        switch (scene) {
            case 1: { // ---- home interior ----
                float floorY = LH * 0.70f;
                gradRect(c, 0, 0, LW, floorY, 0xFFF9ECD2, 0xFFE6C69C);
                for (float x = 0; x < LW; x += 92) line(c, x, 0, x, floorY, 0x14B08968, 3);
                // warm lamp glow
                circ(c, LW * 0.5f, LH * 0.10f, LH * 0.30f, 0x18FFD54F);
                circ(c, LW * 0.5f, LH * 0.10f, LH * 0.17f, 0x20FFE082);
                line(c, LW * 0.5f, 0, LW * 0.5f, LH * 0.07f, 0xFF4E342E, 5);
                tri(c, LW * 0.5f - 52, LH * 0.14f, LW * 0.5f + 52, LH * 0.14f, LW * 0.5f, LH * 0.055f, 0xFFC2185B);
                circ(c, LW * 0.5f, LH * 0.145f, 13, 0xFFFFF59D);
                // floor with perspective planks
                gradRect(c, 0, floorY, LW, LH, 0xFFC79A6B, 0xFF7A5A44);
                for (int i = 0; i < 6; i++) {
                    float y = floorY + (LH - floorY) * (i + 1) / 6f;
                    line(c, 0, y, LW, y, 0xFF6B4A33, 3.5f);
                }
                for (int i = -4; i <= 4; i++)
                    line(c, LW / 2 + i * LW * 0.09f, floorY, LW / 2 + i * LW * 0.20f, LH, 0x336B4A33, 3);
                rect(c, 0, floorY - 14, LW, floorY, 0xFF8D6E63); // skirting
                // window left with view, curtains, light spill
                float wx = LW * 0.06f, wy = LH * 0.15f, ww = LW * (land ? 0.20f : 0.30f), wh = LH * 0.34f;
                Path spill = new Path();
                spill.moveTo(wx, wy + wh); spill.lineTo(wx + ww, wy + wh);
                spill.lineTo(wx + ww + LW * 0.16f, LH); spill.lineTo(wx + LW * 0.05f, LH); spill.close();
                c.drawPath(spill, fill(0x26FFF3C4));
                gradRect(c, wx, wy, wx + ww, wy + wh, 0xFF81D4FA, 0xFFE1F5FE);
                sunGlow(c, wx + ww * 0.74f, wy + wh * 0.24f, 26, t);
                oval(c, wx, wy + wh * 0.72f, wx + ww, wy + wh, 0xFF66BB6A);
                tree(c, wx + ww * 0.28f, wy + wh * 0.94f, 0.42f, t);
                distantTree(c, wx + ww * 0.82f, wy + wh * 0.86f, 0.5f, 0xFF43A047);
                c.drawRect(wx, wy, wx + ww, wy + wh, stroke(0xFF6D4C41, 11));
                line(c, wx + ww / 2, wy, wx + ww / 2, wy + wh, 0xFF6D4C41, 7);
                line(c, wx, wy + wh / 2, wx + ww, wy + wh / 2, 0xFF6D4C41, 7);
                for (int k = 0; k < 2; k++) {
                    float cx0 = k == 0 ? wx - 20 : wx + ww + 20;
                    float dir = k == 0 ? 1 : -1;
                    Path cu = new Path();
                    cu.moveTo(cx0, wy - 22); cu.lineTo(cx0 + dir * 50, wy - 22);
                    cu.quadTo(cx0 + dir * 16, wy + wh * 0.5f, cx0 + dir * 42, wy + wh + 22);
                    cu.lineTo(cx0, wy + wh + 22); cu.close();
                    p.setStyle(Paint.Style.FILL);
                    p.setShader(new LinearGradient(cx0, 0, cx0 + dir * 50, 0, 0xFFE91E63, 0xFF880E4F, Shader.TileMode.CLAMP));
                    c.drawPath(cu, p); p.setShader(null);
                    line(c, cx0 + dir * 15, wy - 12, cx0 + dir * 13, wy + wh + 10, 0xFF880E4F, 4);
                    circ(c, cx0 + dir * 30, wy + wh * 0.62f, 8, 0xFFFFD54F); // tie-back
                }
                line(c, wx - 30, wy - 26, wx + ww + 30, wy - 26, 0xFF4E342E, 7);
                circ(c, wx - 34, wy - 26, 9, 0xFFFFB300); circ(c, wx + ww + 34, wy - 26, 9, 0xFFFFB300);
                // wall clock
                float clx = LW * (land ? 0.40f : 0.57f), cly = LH * 0.20f;
                circ(c, clx, cly, 50, 0xFFFFFFFF); c.drawCircle(clx, cly, 50, stroke(0xFF5D4037, 8));
                for (int i = 0; i < 12; i++) {
                    double an = i * Math.PI / 6;
                    circ(c, clx + (float) Math.sin(an) * 40, cly - (float) Math.cos(an) * 40, 3, 0xFF5D4037);
                }
                line(c, clx, cly, clx, cly - 32, 0xFF263238, 6);
                line(c, clx, cly, clx + 27, cly + 13, 0xFF263238, 5);
                circ(c, clx, cly, 6, 0xFFD32F2F);
                // framed picture
                float px = LW * (land ? 0.56f : 0.72f), py = LH * 0.13f, pw = LW * (land ? 0.13f : 0.20f), ph = LH * 0.17f;
                gradRect(c, px, py, px + pw, py + ph, 0xFFFFF8E1, 0xFFFFECB3);
                c.drawRect(px, py, px + pw, py + ph, stroke(0xFF8D6E63, 9));
                sun(c, px + pw * 0.76f, py + ph * 0.30f, 16, t);
                tri(c, px + 6, py + ph - 6, px + pw * 0.42f, py + ph * 0.36f, px + pw * 0.78f, py + ph - 6, 0xFF66BB6A);
                tri(c, px + pw * 0.45f, py + ph - 6, px + pw * 0.72f, py + ph * 0.52f, px + pw - 6, py + ph - 6, 0xFF43A047);
                // bookshelf right
                float bx = LW * (land ? 0.80f : 0.70f), bw = LW * (land ? 0.15f : 0.24f);
                gradRect(c, bx, LH * 0.34f, bx + bw, floorY, 0xFF795548, 0xFF4E342E);
                c.drawRect(bx, LH * 0.34f, bx + bw, floorY, stroke(OUT, 6));
                int[] bookCols = {0xFFD32F2F, 0xFF1976D2, 0xFF388E3C, 0xFFFBC02D, 0xFF7B1FA2, 0xFF0097A7};
                for (int sh = 0; sh < 3; sh++) {
                    float sy = LH * 0.34f + (floorY - LH * 0.34f) * (sh + 1) / 3f;
                    rect(c, bx + 8, sy - 10, bx + bw - 8, sy, 0xFF3E2723);
                    float bh = (floorY - LH * 0.34f) / 3f - 26;
                    for (int i = 0; i < 6; i++) {
                        float bxx = bx + 14 + i * (bw - 28) / 6f;
                        gradRect(c, bxx, sy - 10 - bh + (i % 3) * 7, bxx + (bw - 40) / 6f, sy - 10,
                                bookCols[(i + sh) % 6], shade(bookCols[(i + sh) % 6], 0.7f));
                    }
                }
                // plant + rug
                float plx = LW * (land ? 0.70f : 0.54f);
                tri(c, plx - 38, floorY, plx + 38, floorY, plx + 24, floorY - 66, 0xFFBF360C);
                tri(c, plx - 38, floorY, plx + 38, floorY, plx - 24, floorY - 66, 0xFFD84315);
                for (int i = 0; i < 7; i++) {
                    double an = -Math.PI / 2 + (i - 3) * 0.40;
                    float exx = plx + (float) Math.cos(an) * 76, eyy = floorY - 58 + (float) Math.sin(an) * 92;
                    line(c, plx, floorY - 58, exx, eyy, 0xFF2E7D32, 8);
                    oval(c, exx - 13, eyy - 9, exx + 13, eyy + 9, 0xFF43A047);
                }
                gradOval(c, LW * 0.13f, LH * 0.80f, LW * 0.87f, LH * 0.90f, 0xFFC2185B, 0xFF880E4F);
                oval(c, LW * 0.19f, LH * 0.822f, LW * 0.81f, LH * 0.878f, 0xFFAD1457);
                c.drawOval(LW * 0.25f, LH * 0.838f, LW * 0.75f, LH * 0.862f, stroke(0xFFFFD54F, 3.5f));
                break;
            }
            case 2: { // ---- pond ----
                gradRect(c, 0, 0, LW, HZ + 60, 0xFF4FC3F7, 0xFFE1F5FE);
                sunGlow(c, LW - 118, 112, 48, t);
                cloud(c, LW * 0.04f, 92, 1.1f, t); cloud(c, LW * 0.42f, 58, 0.85f, t);
                if (land) cloud(c, LW * 0.68f, 120, 0.7f, t);
                bird(c, LW * 0.30f, 190, 1f, t); bird(c, LW * 0.42f, 232, 0.7f, t);
                oval(c, -LW * 0.15f, HZ - 120, LW * 0.55f, HZ + 60, 0xFFA5D6A7);
                oval(c, LW * 0.45f, HZ - 140, LW * 1.15f, HZ + 60, 0xFF81C784);
                treeline(c, HZ + 8, t, 0xFF558B2F);
                gradRect(c, 0, HZ, LW, HZ + LH * 0.10f, 0xFF7CB342, 0xFF558B2F);
                house(c, LW * (land ? 0.44f : 0.35f), HZ + LH * 0.075f, land ? 175 : 165, 0xFFFFECB3, 0xFFB71C1C);
                tree(c, LW * 0.10f, HZ + LH * 0.09f, 1.05f, t);
                tree(c, LW * 0.90f, HZ + LH * 0.085f, 1.18f, t);
                if (land) { tree(c, LW * 0.27f, HZ + LH * 0.07f, 0.8f, t); tree(c, LW * 0.70f, HZ + LH * 0.07f, 0.85f, t); }
                // water with depth + sky reflection
                float wTop = HZ + LH * 0.085f, wBot = LH * 0.86f;
                gradOval(c, -LW * 0.08f, wTop, LW * 1.08f, wBot + LH * 0.10f, 0xFF4FC3F7, 0xFF01579B);
                oval(c, LW * 0.06f, wTop + 26, LW * 0.94f, wBot - 8, 0x2E81D4FA);
                for (int i = 0; i < 7; i++) { // sun glitter path
                    float gy = wTop + 34 + i * (wBot - wTop) / 7.5f;
                    float gw = 26 + i * 13, off = (float) Math.sin(t * 2.2 + i * 1.7) * 12;
                    line(c, LW - 118 - gw + off, gy, LW - 118 + gw + off, gy, 0x77FFF59D, 5);
                }
                for (int i = 0; i < 6; i++) {
                    float y = wTop + 52 + i * (wBot - wTop) / 6.5f, off = (float) Math.sin(t * 1.5 + i) * 16;
                    c.drawArc(LW * 0.12f + off, y, LW * 0.44f + off, y + 34, 15, 150, false, stroke(0x99FFFFFF, 4.5f));
                    c.drawArc(LW * 0.56f - off, y + 20, LW * 0.86f - off, y + 50, 15, 150, false, stroke(0x77FFFFFF, 4.5f));
                }
                // lotus + lily pads
                int pads = land ? 5 : 3;
                for (int i = 0; i < pads; i++) {
                    float lx = LW * (0.16f + i * 0.68f / Math.max(1, pads - 1)), ly = wTop + (wBot - wTop) * (0.34f + (i % 2) * 0.30f);
                    oval(c, lx - 44, ly - 14, lx + 44, ly + 16, 0xFF2E7D32);
                    oval(c, lx - 36, ly - 11, lx + 30, ly + 10, 0xFF43A047);
                    tri(c, lx, ly - 14, lx + 42, ly + 2, lx + 8, ly + 12, 0xFF29B6F6);
                    for (int k = -2; k <= 2; k++)
                        oval(c, lx + k * 11 - 9, ly - 36 + Math.abs(k) * 7, lx + k * 11 + 9, ly - 6, 0xFFF48FB1);
                    circ(c, lx, ly - 19, 7, 0xFFFFD54F);
                }
                // duck family with wake
                float dx = (float) Math.sin(t * 0.5) * 24, dy = wTop + (wBot - wTop) * 0.22f;
                float duckX = LW * 0.68f + dx;
                c.drawArc(duckX - 70, dy + 30, duckX + 40, dy + 62, 15, 150, false, stroke(0x88FFFFFF, 4));
                oval(c, duckX - 48, dy, duckX + 48, dy + 46, 0xFFFFFFFF);
                oval(c, duckX - 32, dy + 16, duckX + 24, dy + 42, 0xFFE0E0E0);
                circ(c, duckX + 46, dy - 2, 21, 0xFFFFFFFF);
                tri(c, duckX + 60, dy - 8, duckX + 94, dy + 3, duckX + 60, dy + 12, 0xFFFF9800);
                circ(c, duckX + 52, dy - 6, 4.5f, 0xFF212121); circ(c, duckX + 54, dy - 8, 1.6f, 0xFFFFFFFF);
                oval(c, duckX - 104, dy + 24, duckX - 52, dy + 52, 0xFFFFF59D);
                circ(c, duckX - 54, dy + 22, 13, 0xFFFFF59D);
                tri(c, duckX - 45, dy + 19, duckX - 26, dy + 25, duckX - 45, dy + 31, 0xFFFF9800);
                // dragonfly
                float dfx = LW * 0.30f + (float) Math.sin(t * 1.7) * 40, dfy = wTop + 60 + (float) Math.cos(t * 2.3) * 16;
                line(c, dfx - 20, dfy, dfx + 20, dfy + 4, 0xFF00838F, 5);
                oval(c, dfx - 26, dfy - 16, dfx + 2, dfy - 2, 0x66B2EBF2);
                oval(c, dfx - 2, dfy - 16, dfx + 26, dfy - 2, 0x66B2EBF2);
                // foreground bank + reeds
                gradRect(c, 0, LH * 0.82f, LW, LH, 0xFF8BC34A, 0xFF33691E);
                oval(c, -LW * 0.1f, LH * 0.78f, LW * 1.1f, LH * 0.90f, 0xFF7CB342);
                for (int i = 0; i < (land ? 14 : 8); i++) {
                    float rx = (i % 2 == 0) ? 18 + i * 13 : LW - 18 - i * 13;
                    float rh = 90 + (i * 29) % 60, sway = (float) Math.sin(t * 1.6 + i) * 6;
                    line(c, rx, LH * 0.90f, rx + sway, LH * 0.90f - rh, 0xFF33691E, 5);
                    oval(c, rx + sway - 6, LH * 0.90f - rh - 34, rx + sway + 6, LH * 0.90f - rh + 4, 0xFF6D4C41);
                }
                grassAndFlowers(c, LH * 0.86f, t);
                bush(c, 46, LH * 0.94f, 1.0f, t, 0xFF2E7D32);
                bush(c, LW - 46, LH * 0.94f, 1.0f, t, 0xFF2E7D32);
                break;
            }
            case 3: { // ---- market ----
                gradRect(c, 0, 0, LW, HZ + 90, 0xFFFFCC80, 0xFFFFF3E0);
                sunGlow(c, 108, 108, 44, t);
                cloud(c, LW * 0.52f, 66, 0.9f, t);
                if (land) cloud(c, LW * 0.80f, 118, 0.7f, t);
                // buildings row (depth: paler behind)
                int nb = land ? 5 : 3;
                int[] bcol = {0xFFFFE0B2, 0xFFD1C4E9, 0xFFFFCDD2, 0xFFC8E6C9, 0xFFBBDEFB};
                for (int i = 0; i < nb; i++) {
                    float bw2 = LW / nb, bx = i * bw2, by = HZ - LH * (0.16f + (i % 3) * 0.045f);
                    gradRect(c, bx + 3, by, bx + bw2 - 3, HZ + LH * 0.16f, shade(bcol[i % 5], 1.05f), shade(bcol[i % 5], 0.80f));
                    rect(c, bx + 3, by, bx + bw2 - 3, by + 15, shade(bcol[i % 5], 0.68f));
                    for (int r = 0; r < 2; r++) for (int colI = 0; colI < 3; colI++) {
                        float wx2 = bx + 22 + colI * (bw2 - 60) / 3f, wy2 = by + 38 + r * 78;
                        if (wy2 + 52 > HZ + LH * 0.13f) continue;
                        gradRect(c, wx2, wy2, wx2 + 42, wy2 + 54, 0xFFB3E5FC, 0xFF4FC3F7);
                        c.drawRect(wx2, wy2, wx2 + 42, wy2 + 54, stroke(0xFF6D4C41, 4));
                        line(c, wx2 + 6, wy2 + 46, wx2 + 25, wy2 + 8, 0xAAFFFFFF, 4);
                        rect(c, wx2 - 3, wy2 + 54, wx2 + 45, wy2 + 62, 0xFF8D6E63);
                        circ(c, wx2 + 10, wy2 + 52, 6, 0xFFE91E63); circ(c, wx2 + 30, wy2 + 52, 6, 0xFF43A047);
                    }
                }
                // bunting strings with sag
                for (int str = 0; str < 2; str++) {
                    float y0 = HZ - LH * 0.10f + str * 54;
                    for (int i = 0; i < 16; i++) {
                        float fx = 8 + i * (LW - 16) / 16f;
                        float sag = (float) Math.sin(i / 15f * Math.PI) * 26;
                        float fy = y0 + sag + (float) Math.sin(i * 0.9 + t * 2) * 4;
                        if (i < 15) line(c, fx, fy, fx + (LW - 16) / 16f,
                                y0 + (float) Math.sin((i + 1) / 15f * Math.PI) * 26, 0xFF5D4037, 2.5f);
                        tri(c, fx, fy, fx + 32, fy + 3, fx + 16, fy + 36,
                                new int[]{0xFFE53935, 0xFFFBC02D, 0xFF43A047, 0xFF1E88E5}[i % 4]);
                    }
                }
                // stalls
                int ns = land ? 4 : 3;
                float stallTop = HZ + LH * 0.045f, stallBot = LH * 0.72f;
                for (int i = 0; i < ns; i++) {
                    float sw2 = LW / ns, x = i * sw2 + 10, w2 = sw2 - 20;
                    int awn = i % 2 == 0 ? 0xFFD32F2F : 0xFF1565C0;
                    oval(c, x, stallBot - 8, x + w2, stallBot + 16, 0x2A000000); // shade
                    for (int k = 0; k < 6; k++)
                        tri(c, x + k * w2 / 6, stallTop + 62, x + w2 / 2, stallTop - 34, x + (k + 1) * w2 / 6, stallTop + 62,
                                k % 2 == 0 ? awn : 0xFFFFFFFF);
                    for (int k = 0; k < 6; k++)
                        circ(c, x + w2 / 12 + k * w2 / 6, stallTop + 66, w2 / 13, k % 2 == 0 ? shade(awn, 0.85f) : 0xFFF5F5F5);
                    line(c, x + 20, stallTop + 62, x + 20, stallBot, 0xFF5D4037, 9);
                    line(c, x + w2 - 20, stallTop + 62, x + w2 - 20, stallBot, 0xFF5D4037, 9);
                    gradRect(c, x + 8, stallBot - 118, x + w2 - 8, stallBot, 0xFFA1887F, 0xFF6D4C41);
                    for (int j = 0; j < 4; j++)
                        line(c, x + 16, stallBot - 96 + j * 26, x + w2 - 16, stallBot - 96 + j * 26, 0xFF5D4037, 3);
                    for (int bsk = 0; bsk < 3; bsk++) {
                        float px2 = x + w2 * (0.22f + bsk * 0.28f), py2 = stallBot - 118;
                        tri(c, px2 - 28, py2, px2 + 28, py2, px2 + 18, py2 + 28, 0xFF8D6E63);
                        tri(c, px2 - 28, py2, px2 + 28, py2, px2 - 18, py2 + 28, 0xFFA1887F);
                        int pc = new int[]{0xFFFF9800, 0xFFE53935, 0xFF7CB342}[(bsk + i) % 3];
                        for (int j = 0; j < 6; j++) {
                            float fx2 = px2 - 20 + (j % 3) * 20, fy2 = py2 - 12 - (j / 3) * 17;
                            circ(c, fx2, fy2, 13, pc); circ(c, fx2 - 4, fy2 - 4, 4, 0x66FFFFFF);
                        }
                        circ(c, px2, py2 - 36, 6, 0xFF43A047);
                    }
                    // hanging lantern
                    float lx2 = x + w2 / 2, ly2 = stallTop + 96 + (float) Math.sin(t * 2 + i) * 3;
                    line(c, lx2, stallTop + 62, lx2, ly2 - 16, 0xFF4E342E, 3);
                    circ(c, lx2, ly2, 26, 0x33FFD54F);
                    oval(c, lx2 - 15, ly2 - 18, lx2 + 15, ly2 + 18, 0xFFFFD54F);
                    line(c, lx2 - 15, ly2, lx2 + 15, ly2, 0xFFFF8F00, 3);
                }
                // paved ground with perspective
                gradRect(c, 0, stallBot, LW, LH, 0xFFD7CCC8, 0xFF8D6E63);
                for (int i = 0; i < 5; i++) {
                    float y = stallBot + (LH - stallBot) * (i + 1) / 5f;
                    line(c, 0, y, LW, y, 0x558D6E63, 4);
                }
                for (int i = -5; i <= 5; i++)
                    line(c, LW / 2 + i * LW * 0.08f, stallBot, LW / 2 + i * LW * 0.17f, LH, 0x338D6E63, 4);
                // foreground crates
                for (int k = 0; k < 2; k++) {
                    float cx2 = k == 0 ? 8 : LW - 92, cy2 = LH * 0.86f;
                    gradRect(c, cx2, cy2, cx2 + 84, cy2 + 66, 0xFFBCAAA4, 0xFF795548);
                    c.drawRect(cx2, cy2, cx2 + 84, cy2 + 66, stroke(0xFF5D4037, 4));
                    line(c, cx2, cy2, cx2 + 84, cy2 + 66, 0xFF8D6E63, 5);
                    line(c, cx2 + 84, cy2, cx2, cy2 + 66, 0xFF8D6E63, 5);
                    for (int j = 0; j < 4; j++) circ(c, cx2 + 18 + j * 17, cy2 - 6, 11, k == 0 ? 0xFFFF9800 : 0xFFE53935);
                }
                break;
            }

            case 4: { // ---- hospital interior (auto: হাসপাতাল/ডাক্তার) ----
                float floorY = LH * 0.70f;
                gradRect(c, 0, 0, LW, floorY, 0xFFE8F4F1, 0xFFC9E4DC);
                gradRect(c, 0, floorY, LW, LH, 0xFFB9CFC9, 0xFF7E9A94);
                for (int i = 0; i < 6; i++) line(c, 0, floorY + (LH - floorY) * i / 6f, LW, floorY + (LH - floorY) * i / 6f, 0xFF6E8A84, 3);
                // red cross sign
                gradRound(c, LW * 0.42f, LH * 0.06f, LW * 0.58f, LH * 0.06f + LW * 0.16f, 18, 0xFFFFFFFF, 0xFFE0E0E0);
                rect(c, LW * 0.485f, LH * 0.06f + LW * 0.025f, LW * 0.515f, LH * 0.06f + LW * 0.135f, 0xFFE53935);
                rect(c, LW * 0.445f, LH * 0.06f + LW * 0.065f, LW * 0.555f, LH * 0.06f + LW * 0.095f, 0xFFE53935);
                // window + curtain
                float wx = LW * 0.05f, wy = LH * 0.14f, ww = LW * 0.24f, wh = LH * 0.30f;
                gradRect(c, wx, wy, wx + ww, wy + wh, 0xFFB3E5FC, 0xFFE1F5FE);
                c.drawRect(wx, wy, wx + ww, wy + wh, stroke(0xFF78909C, 8));
                line(c, wx + ww / 2, wy, wx + ww / 2, wy + wh, 0xFF78909C, 5);
                rect(c, wx - 8, wy - 14, wx + ww + 8, wy + 12, 0xFF26A69A);
                // heart monitor with animated trace
                float mx = LW * 0.72f, my = LH * 0.16f, mw = LW * 0.23f, mh = LH * 0.15f;
                gradRound(c, mx, my, mx + mw, my + mh, 14, 0xFF263238, 0xFF102027);
                Path ecg = new Path(); float base = my + mh * 0.55f;
                ecg.moveTo(mx + 10, base);
                for (int i = 1; i <= 12; i++) {
                    float ex = mx + 10 + (mw - 20) * i / 12f;
                    float ey = base - ((i + (int) (t * 3)) % 4 == 2 ? mh * 0.34f : (i % 4 == 3 ? -mh * 0.14f : 0));
                    ecg.lineTo(ex, ey);
                }
                c.drawPath(ecg, stroke(0xFF69F0AE, 4.5f));
                circ(c, mx + mw - 18, my + 18, 6, ((int) (t * 2) % 2 == 0) ? 0xFFFF5252 : 0xFF7A1F1F);
                // beds both sides + IV stand
                for (int k = 0; k < 2; k++) {
                    float bx = k == 0 ? LW * 0.03f : LW * 0.68f, by = floorY - LH * 0.035f, bw = LW * 0.29f;
                    gradRound(c, bx, by - 34, bx + bw, by + 16, 12, 0xFFFFFFFF, 0xFFCFD8DC);
                    gradRound(c, bx + 8, by - 52, bx + bw * 0.34f, by - 26, 10, 0xFFFFFFFF, 0xFFE3F2FD);
                    gradRound(c, bx + bw * 0.30f, by - 40, bx + bw - 6, by + 8, 10, 0xFF4FC3F7, 0xFF0288D1);
                    rect(c, bx + 14, by + 16, bx + 26, by + 58, 0xFF78909C);
                    rect(c, bx + bw - 26, by + 16, bx + bw - 14, by + 58, 0xFF78909C);
                    rect(c, bx - 6, by - 66, bx + 4, by + 30, 0xFF90A4AE);
                }
                float ivx = LW * 0.64f;
                line(c, ivx, floorY - LH * 0.30f, ivx, floorY + 40, 0xFF78909C, 6);
                gradRound(c, ivx - 20, floorY - LH * 0.30f, ivx + 20, floorY - LH * 0.30f + 62, 12, 0xCCB3E5FC, 0xCC81D4FA);
                c.drawArc(ivx - 20, floorY - LH * 0.30f + 62, ivx + 26, floorY - LH * 0.10f, 0, 120, false, stroke(0xFF90A4AE, 3.5f));
                break;
            }
            case 5: { // ---- city (auto: শহর/ঢাকা/ট্রাফিক) ----
                gradRect(c, 0, 0, LW, HZ + 60, 0xFF64B5F6, 0xFFD6EEFA);
                sunGlow(c, LW * 0.86f, 104, 44, t);
                cloud(c, LW * 0.05f, 80, 0.9f, t); cloud(c, LW * 0.45f, 52, 0.7f, t);
                // skyline layers
                int[] cols = {0xFF90A4AE, 0xFF78909C, 0xFF607D8B, 0xFF546E7A};
                for (int layer = 0; layer < 2; layer++) {
                    float baseY = HZ + 56 - layer * 26;
                    for (int i = 0; i < 7; i++) {
                        float bw = LW * (0.13f + ((i * 37 + layer * 13) % 5) * 0.012f);
                        float bx = LW * (i / 7f) + layer * 26 - 10;
                        float bh = LH * (0.20f + ((i * 53 + layer * 29) % 7) * 0.028f) + layer * 30;
                        gradRect(c, bx, baseY - bh, bx + bw, baseY, cols[(i + layer) % 4], shade(cols[(i + layer) % 4], 0.75f));
                        for (int wy2 = 0; wy2 < 6; wy2++) for (int wx2 = 0; wx2 < 3; wx2++)
                            if ((i * 7 + wy2 * 3 + wx2 + layer) % 3 != 0)
                                rect(c, bx + 10 + wx2 * bw / 3.4f, baseY - bh + 16 + wy2 * bh / 7f,
                                        bx + 10 + wx2 * bw / 3.4f + bw * 0.17f, baseY - bh + 16 + wy2 * bh / 7f + bh * 0.07f,
                                        ((i + wy2 + wx2) % 4 == 0) ? 0xFFFFF59D : 0xFFB3E5FC);
                    }
                }
                // road + pavement
                gradRect(c, 0, HZ + 52, LW, LH, 0xFF9E9E9E, 0xFF616161);
                gradRect(c, 0, HZ + 52, LW, HZ + LH * 0.10f, 0xFFBDBDBD, 0xFF9E9E9E);
                for (float x = 10; x < LW; x += 92)
                    gradRound(c, x, LH * 0.80f, x + 52, LH * 0.80f + 12, 6, 0xFFFFFFFF, 0xFFE0E0E0);
                // bus passing (animated)
                float busX = ((t * 70) % (LW + 460)) - 380, busY = HZ + LH * 0.13f;
                gradRound(c, busX, busY, busX + 330, busY + 118, 22, 0xFF26A69A, 0xFF00695C);
                for (int i = 0; i < 5; i++) gradRound(c, busX + 18 + i * 62, busY + 18, busX + 66 + i * 62, busY + 62, 8, 0xFFB3E5FC, 0xFF81D4FA);
                rect(c, busX, busY + 76, busX + 330, busY + 90, 0xFFFFD54F);
                circ(c, busX + 62, busY + 118, 27, 0xFF263238); circ(c, busX + 62, busY + 118, 12, 0xFFB0BEC5);
                circ(c, busX + 268, busY + 118, 27, 0xFF263238); circ(c, busX + 268, busY + 118, 12, 0xFFB0BEC5);
                // traffic light
                float tx = LW * 0.90f;
                line(c, tx, HZ + LH * 0.28f, tx, HZ - LH * 0.02f, 0xFF37474F, 9);
                gradRound(c, tx - 24, HZ - LH * 0.16f, tx + 24, HZ - LH * 0.015f, 12, 0xFF263238, 0xFF102027);
                int phase = (int) (t / 2.2f) % 3;
                circ(c, tx, HZ - LH * 0.125f, 13, phase == 0 ? 0xFFFF5252 : 0xFF5D2121);
                circ(c, tx, HZ - LH * 0.088f, 13, phase == 1 ? 0xFFFFD740 : 0xFF5D4A1F);
                circ(c, tx, HZ - LH * 0.051f, 13, phase == 2 ? 0xFF69F0AE : 0xFF1F4A33);
                // street trees
                tree(c, LW * 0.07f, HZ + LH * 0.16f, 0.72f, t);
                tree(c, LW * 0.97f, HZ + LH * 0.18f, 0.66f, t);
                break;
            }
            case 6: { // ---- history / mosque (auto: ইতিহাস/মসজিদ/রাজা) ----
                gradRect(c, 0, 0, LW, HZ + 70, 0xFFFFB74D, 0xFFFFE0B2);
                sunGlow(c, LW * 0.5f, HZ - LH * 0.16f, 62, t);
                cloud(c, LW * 0.04f, 86, 0.9f, t); cloud(c, LW * 0.68f, 64, 0.75f, t);
                bird(c, LW * 0.30f, 190, 0.9f, t); bird(c, LW * 0.62f, 150, 0.7f, t);
                oval(c, -LW * 0.2f, HZ - 120, LW * 0.5f, HZ + 80, 0xFFD7B98A);
                oval(c, LW * 0.5f, HZ - 140, LW * 1.2f, HZ + 80, 0xFFC9A86F);
                gradRect(c, 0, HZ + 30, LW, LH, 0xFFD9BE8C, 0xFFA98A5B);
                // mosque: dome, minarets, arches
                float cxm = LW * 0.5f, baseY = HZ + LH * 0.16f, mw2 = LW * 0.52f;
                gradRect(c, cxm - mw2 / 2, baseY - LH * 0.20f, cxm + mw2 / 2, baseY, 0xFFFFF3E0, 0xFFE8D3AC);
                for (int i = -2; i <= 2; i++) {
                    float ax = cxm + i * mw2 * 0.19f;
                    Path arch = new Path();
                    arch.moveTo(ax - 26, baseY); arch.lineTo(ax - 26, baseY - LH * 0.10f);
                    arch.quadTo(ax, baseY - LH * 0.17f, ax + 26, baseY - LH * 0.10f);
                    arch.lineTo(ax + 26, baseY); arch.close();
                    c.drawPath(arch, fill(i == 0 ? 0xFF6D4C41 : 0xFF8D6E63));
                }
                Path dome = new Path();
                dome.moveTo(cxm - mw2 * 0.30f, baseY - LH * 0.20f);
                dome.quadTo(cxm - mw2 * 0.30f, baseY - LH * 0.38f, cxm, baseY - LH * 0.42f);
                dome.quadTo(cxm + mw2 * 0.30f, baseY - LH * 0.38f, cxm + mw2 * 0.30f, baseY - LH * 0.20f);
                dome.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(cxm - mw2 * 0.3f, 0, cxm + mw2 * 0.3f, 0,
                        0xFF26A69A, 0xFF00695C, Shader.TileMode.CLAMP));
                c.drawPath(dome, p); p.setShader(null); c.drawPath(dome, stroke(OUT, 6));
                line(c, cxm, baseY - LH * 0.42f, cxm, baseY - LH * 0.47f, 0xFFFFB300, 6);
                circ(c, cxm, baseY - LH * 0.485f, 9, 0xFFFFB300);
                for (int k = -1; k <= 1; k += 2) { // minarets
                    float mnx = cxm + k * mw2 * 0.62f;
                    gradRect(c, mnx - 20, baseY - LH * 0.40f, mnx + 20, baseY, 0xFFFFF3E0, 0xFFDCC49A);
                    rect(c, mnx - 30, baseY - LH * 0.32f, mnx + 30, baseY - LH * 0.30f, 0xFF00897B);
                    Path cap = new Path();
                    cap.moveTo(mnx - 26, baseY - LH * 0.40f);
                    cap.quadTo(mnx, baseY - LH * 0.52f, mnx + 26, baseY - LH * 0.40f);
                    cap.close(); c.drawPath(cap, fill(0xFF00897B));
                    circ(c, mnx, baseY - LH * 0.525f, 7, 0xFFFFB300);
                    oval(c, mnx - 9, baseY - LH * 0.26f, mnx + 9, baseY - LH * 0.18f, 0xFF6D4C41);
                }
                // fort wall + palms
                for (float x = 0; x < LW; x += 64)
                    rect(c, x, baseY + LH * 0.015f, x + 40, baseY + LH * 0.055f, 0xFFB08968);
                gradRect(c, 0, baseY + LH * 0.05f, LW, baseY + LH * 0.11f, 0xFFC19A6B, 0xFF9C7A52);
                for (int k = 0; k < 2; k++) {
                    float px2 = k == 0 ? LW * 0.08f : LW * 0.92f, py2 = baseY + LH * 0.20f;
                    c.drawArc(px2 - 60, py2 - LH * 0.24f, px2 + 60, py2, 270, 60, false, stroke(0xFF8D6E63, 13));
                    for (int i = 0; i < 7; i++) {
                        double an = Math.PI * (0.05 + i * 0.15);
                        line(c, px2 + 18, py2 - LH * 0.235f,
                                px2 + 18 + (float) Math.cos(an) * 86, py2 - LH * 0.235f - (float) Math.sin(an) * 52 + 26,
                                0xFF2E7D32, 8);
                    }
                }
                grassAndFlowers(c, HZ + LH * 0.30f, t);
                break;
            }
            default: { // ---- village ----
                gradRect(c, 0, 0, LW, HZ + 70, 0xFF29B6F6, 0xFFE1F5FE);
                sunGlow(c, LW - 118, 114, 50, t);
                cloud(c, LW * 0.04f, 94, 1.15f, t); cloud(c, LW * 0.40f, 56, 0.82f, t);
                if (land) cloud(c, LW * 0.66f, 128, 0.72f, t);
                bird(c, LW * 0.34f, 202, 1f, t); bird(c, LW * 0.46f, 246, 0.72f, t); bird(c, LW * 0.22f, 262, 0.6f, t);
                // far hills + treeline (atmospheric depth)
                oval(c, -LW * 0.18f, HZ - 150, LW * 0.52f, HZ + 70, 0xFFB9DDB5);
                oval(c, LW * 0.42f, HZ - 175, LW * 1.18f, HZ + 70, 0xFF9CCC9C);
                treeline(c, HZ + 10, t, 0xFF6FA86B);
                gradRect(c, 0, HZ + 4, LW, LH, 0xFF66BB6A, 0xFF1B5E20);
                oval(c, -LW * 0.2f, HZ + LH * 0.10f, LW * 0.6f, LH * 1.05f, 0x2243A047);
                oval(c, LW * 0.5f, HZ + LH * 0.16f, LW * 1.25f, LH * 1.1f, 0x1A2E7D32);
                // houses + trees (mid layer)
                float houseW = land ? 238 : 208, houseBase = HZ + LH * (land ? 0.20f : 0.115f);
                house(c, LW * (land ? 0.055f : 0.045f), houseBase, houseW, 0xFFFFF8E1, 0xFFAD1457);
                house(c, LW - LW * (land ? 0.055f : 0.045f) - houseW * 0.92f, houseBase - 14, houseW * 0.92f, 0xFFE3F2FD, 0xFF1565C0);
                if (land) house(c, LW * 0.315f, HZ + LH * 0.13f, 150, 0xFFFFECB3, 0xFF6A1B9A);
                tree(c, LW * 0.50f, HZ + LH * (land ? 0.22f : 0.14f), land ? 1.12f : 1.22f, t);
                tree(c, LW * (land ? 0.255f : 0.93f), HZ + LH * 0.20f, 0.9f, t);
                if (land) tree(c, LW * 0.755f, HZ + LH * 0.20f, 0.95f, t);
                // fence behind characters
                float fenceY = HZ + LH * (land ? 0.30f : 0.20f);
                for (float fx = LW * 0.34f; fx < LW * 0.66f; fx += 26) {
                    gradRect(c, fx, fenceY, fx + 14, fenceY + 58, 0xFFBCAAA4, 0xFF8D6E63);
                    tri(c, fx, fenceY, fx + 7, fenceY - 14, fx + 14, fenceY, 0xFFA1887F);
                }
                line(c, LW * 0.335f, fenceY + 18, LW * 0.665f, fenceY + 18, 0xFF8D6E63, 7);
                line(c, LW * 0.335f, fenceY + 42, LW * 0.665f, fenceY + 42, 0xFF8D6E63, 7);
                // dirt path to viewer
                Path pa = new Path();
                pa.moveTo(LW * 0.40f, LH); pa.quadTo(LW * 0.455f, LH * 0.78f, LW * 0.485f, fenceY + 56);
                pa.lineTo(LW * 0.525f, fenceY + 56); pa.quadTo(LW * 0.555f, LH * 0.80f, LW * 0.62f, LH); pa.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, fenceY, 0, LH, 0xFFEFE3D0, 0xFFC9B08A, Shader.TileMode.CLAMP));
                c.drawPath(pa, p); p.setShader(null);
                for (int i = 0; i < 9; i++) {
                    float sy = fenceY + 80 + i * (LH - fenceY - 90) / 9f;
                    float sx2 = LW * 0.47f + (i * 41) % (int) (LW * 0.07f);
                    oval(c, sx2, sy, sx2 + 30, sy + 15, 0xFFB8A586);
                    oval(c, sx2 + 4, sy + 2, sx2 + 20, sy + 8, 0xFFD8C8AC);
                }
                grassAndFlowers(c, HZ + LH * 0.22f, t);
                // foreground framing: bushes + overhanging leaves
                bush(c, 40, LH * 0.965f, 1.25f, t, 0xFF1E6B34);
                bush(c, LW - 40, LH * 0.965f, 1.25f, t, 0xFF1E6B34);
                bush(c, LW * 0.16f, LH * 0.99f, 0.9f, t, 0xFF2E7D32);
                bush(c, LW * 0.84f, LH * 0.99f, 0.9f, t, 0xFF2E7D32);
                for (int i = 0; i < 7; i++) {
                    float lx = -30 + i * 44, sway = (float) Math.sin(t * 1.2 + i) * 5;
                    oval(c, lx + sway, -46, lx + 96 + sway, 30, i % 2 == 0 ? 0xDD1E6B34 : 0xDD2E8B47);
                    float rx = LW - 66 - i * 44;
                    oval(c, rx - sway, -50, rx + 96 - sway, 26, i % 2 == 0 ? 0xDD2E8B47 : 0xDD1E6B34);
                }
            }
        }
        lightWash(c);
    }

    // ---------- characters ----------
    private void drawCharacter(Canvas c, float cx, float ground, float sc,
                               Model.CharType type, float mouth, float bob,
                               int look, boolean speaking, float t,
                               int age, boolean giving, int giveDir, String giveItem) {
        boolean child = age < 13, adult = age >= 20, mature = age >= 55, old = age >= 65;
        // soft ground shadow (unscaled-ish, before transform)
        oval(c, cx - 92 * sc, ground - 16 * sc, cx + 92 * sc, ground + 14 * sc, 0x33000000);
        c.save(); c.translate(cx, ground - bob); c.scale(sc, sc);
        if (old) c.rotate(2.2f, 0, 0); // slight old-age stoop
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
            c.drawPath(sk, p); p.setShader(null); c.drawPath(sk, stroke(OUT, 6)); c.drawPath(sk, stroke(OUT, 6));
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
            c.drawPath(sk, p); p.setShader(null); c.drawPath(sk, stroke(OUT, 6)); c.drawPath(sk, stroke(OUT, 6));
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
            c.drawPath(lg, p); p.setShader(null); c.drawPath(lg, stroke(OUT, 6)); c.drawPath(lg, stroke(OUT, 6));
            int chk = type == Model.CharType.KRISHAK ? 0x552E7D32 : 0x44BCAAA4;
            for (int i = 0; i < 4; i++) line(c, -54, -160 + i * 42, 54, -160 + i * 42, chk, 6);
            for (int i = 0; i < 4; i++) line(c, -38 + i * 25, -185, -40 + i * 26, -14, chk, 5);
            rect(c, -52, -192, 52, -176, shade(pants, 0.75f)); // waist fold
            oval(c, -52, -15, -8, 0, 0xFF6D4C41); oval(c, 10, -15, 54, 0, 0xFF6D4C41); // sandals
            line(c, -40, -12, -24, -20, 0xFF4E342E, 4); line(c, 22, -12, 38, -20, 0xFF4E342E, 4);
        } else {
            // trousers / shorts with shading, cuffs, shoes
            boolean shorts = type == Model.CharType.RAFI && !adult; // grown Rafi wears long pants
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
            if (giving && dir == giveDir) { // v1.1 hand extended toward receiver
                ex = dir * 98; ey = -246; hx = dir * 142; hy = -238 + (float) Math.sin(t * 3) * 4; }
            line(c, dir * 48, shY, ex, ey, shirtD, 34);        // sleeve
            line(c, dir * 48, shY - 4, ex, ey - 4, shirt, 26);
            if (type == Model.CharType.RIYA) circ(c, dir * 56, shY + 2, 24, shirt); // puff sleeve
            line(c, ex, ey, hx, hy, skinD, 21);
            line(c, ex, ey - 3, hx, hy - 3, skin, 16);
            circ(c, hx, hy, 14, skin);                          // hand
            c.drawCircle(hx, hy, 14, stroke(OUT, 5));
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

        if (giving) drawGiveItem(c, giveDir * 142, -238 + (float) Math.sin(t * 3) * 4, giveItem, giveDir);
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
        c.drawPath(torso, p); p.setShader(null); c.drawPath(torso, stroke(OUT, 6)); c.drawPath(torso, stroke(OUT, 6));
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
                c.drawPath(dr, p); p.setShader(null); c.drawPath(dr, stroke(OUT, 6));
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
                c.drawPath(gm, fill(0xFFE53935)); c.drawPath(gm, stroke(OUT, 5));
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
            circ(c, ex, -374, 15, skin); c.drawCircle(ex, -374, 15, stroke(OUT, 5));
            oval(c, ex - 7, -382, ex + 7, -364, skinD);
            if (dress) { circ(c, ex, -352, 6, 0xFFFFB300); circ(c, ex - 2, -354, 2, 0xFFFFFFFF); }
        }
        // face: gradient + jaw shade + outline
        gradOval(c, -70, -452, 70, -308, shade(skin, 1.06f), skinD);
        c.drawOval(-70, -452, 70, -308, stroke(OUT, 6));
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
                c.drawPath(hr, p); p.setShader(null); c.drawPath(hr, stroke(OUT, 6));
                for (int i = 0; i < 5; i++)
                    c.drawArc(-58 + i * 26, -468, -6 + i * 26, -398, 200, 120, false, stroke(0xFF6D4C41, 4));
                // braid with segments + bow (bow/flower only while a child)
                for (int i = 0; i < 5; i++) {
                    float by = -398 + i * 30;
                    oval(c, 58, by, 88, by + 34, i % 2 == 0 ? 0xFF2A1A10 : 0xFF3E2723);
                    line(c, 62, by + 8, 84, by + 26, 0xFF5D4037, 4);
                }
                if (child) { tri(c, 73, -238, 44, -256, 48, -222, 0xFFE91E63);
                tri(c, 73, -238, 102, -256, 98, -222, 0xFFF06292);
                circ(c, 73, -238, 9, 0xFFC2185B);
                // flower clip
                for (int k = 0; k < 5; k++) {
                    double a = k * Math.PI * 2 / 5;
                    circ(c, -44 + (float) Math.cos(a) * 11, -438 + (float) Math.sin(a) * 11, 9, 0xFFFFEB3B);
                }
                circ(c, -44, -438, 7, 0xFFFF9800); }
                break;
            }
            case MA: {
                Path hr = new Path();
                hr.moveTo(-72, -396); hr.quadTo(-74, -470, 0, -474);
                hr.quadTo(74, -470, 72, -396); hr.quadTo(40, -428, 0, -430);
                hr.quadTo(-42, -428, -72, -396); hr.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, -474, 0, -392, 0xFF3E2723, 0xFF120A06, Shader.TileMode.CLAMP));
                c.drawPath(hr, p); p.setShader(null); c.drawPath(hr, stroke(OUT, 6));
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
                c.drawPath(cap, p); p.setShader(null); c.drawPath(cap, stroke(OUT, 6)); c.drawPath(cap, stroke(OUT, 6));
                for (int i = 0; i < 7; i++) line(c, -48 + i * 16, -452, -44 + i * 15, -420, 0xFFBCAAA4, 3);
                oval(c, -72, -428, -52, -372, 0xFFEEEEEE); oval(c, 52, -428, 72, -372, 0xFFEEEEEE);
                // beard with strands (mouth drawn after, on top centre)
                Path bd = new Path();
                bd.moveTo(-56, -382); bd.quadTo(-58, -300, 0, -282);
                bd.quadTo(58, -300, 56, -382); bd.quadTo(30, -352, 0, -354);
                bd.quadTo(-32, -352, -56, -382); bd.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, -382, 0, -282, 0xFFFFFFFF, 0xFFCFD8DC, Shader.TileMode.CLAMP));
                c.drawPath(bd, p); p.setShader(null); c.drawPath(bd, stroke(OUT, 6));
                for (int i = 0; i < 7; i++)
                    c.drawArc(-48 + i * 15, -356, -18 + i * 15, -292, 40, 100, false, stroke(0xFFB0BEC5, 3.5f));
                break;
            }
            case KRISHAK: {
                oval(c, -66, -438, 66, -398, 0xFF212121); // hair under hat
                gradOval(c, -104, -440, 104, -398, 0xFFFFD54F, 0xFFFF8F00); // brim
                c.drawOval(-104, -440, 104, -398, stroke(0xFF2B1A12, 5));
                for (int i = 0; i < 5; i++)
                    c.drawArc(-96 + i * 8, -438 + i * 3, 96 - i * 8, -400 - i * 3, 15, 150, false, stroke(0x66B8860B, 3));
                Path dome = new Path();
                dome.moveTo(-56, -422); dome.quadTo(-50, -488, 0, -490);
                dome.quadTo(50, -488, 56, -422); dome.quadTo(0, -406, -56, -422); dome.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, -490, 0, -410, 0xFFFFECB3, 0xFFFFA000, Shader.TileMode.CLAMP));
                c.drawPath(dome, p); p.setShader(null); c.drawPath(dome, stroke(OUT, 6)); c.drawPath(dome, stroke(0xFF2B1A12, 5));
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
                c.drawPath(hr, p); p.setShader(null); c.drawPath(hr, stroke(OUT, 6));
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
                c.drawPath(hr, p); p.setShader(null); c.drawPath(hr, stroke(OUT, 6));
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
                oval(c, ex - 16, -398, ex + 16, -364, 0xFFFFFFFF);
                c.drawOval(ex - 16, -398, ex + 16, -364, stroke(OUT, 5));
                circ(c, ex + px, -381, 10.5f, iris);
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
        c.drawArc(-44, browY - 8, -12, browY + 12, 195, 140, false, stroke(browCol, type == Model.CharType.DADU ? 10 : 8.5f));
        c.drawArc(12, browY - 8, 44, browY + 12, 205, 140, false, stroke(browCol, type == Model.CharType.DADU ? 10 : 8.5f));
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
        // ----- v1.1 age marks: grey hair, wrinkles, grown beard -----
        if ((mature || old) && type != Model.CharType.DADU) {
            int grey = old ? 0xDDECEFF1 : 0x88ECEFF1;
            if (type == Model.CharType.KRISHAK) { // grey at the sides under hat
                oval(c, -72, -420, -50, -360, grey); oval(c, 50, -420, 72, -360, grey);
            } else {
                for (int i = 0; i < 6; i++)
                    c.drawArc(-62 + i * 8, -472 + i * 3, 62 - i * 6, -398, 195, 150,
                            false, stroke(grey, old ? 9 : 6));
                if (dress) { // grey bun / side strands
                    oval(c, -80, -440, -58, -300, grey); oval(c, 58, -440, 80, -300, grey);
                    if (type == Model.CharType.MA) circ(c, 0, -464, 26, grey);
                }
            }
            // wrinkles: forehead, crow's feet, smile lines
            int wr = 0x553E2723;
            line(c, -34, -424, 34, -424, wr, 3.5f);
            line(c, -30, -414, 30, -414, wr, 3);
            line(c, -52, -384, -42, -378, wr, 3); line(c, 52, -384, 42, -378, wr, 3);
            c.drawArc(-34, -348, -12, -318, 90, 90, false, stroke(wr, 3.5f));
            c.drawArc(12, -348, 34, -318, 0, 90, false, stroke(wr, 3.5f));
            if (old && type != Model.CharType.DAKTAR) { // spectacles in old age
                c.drawCircle(-27, -381, 22, stroke(0xFF4E342E, 4));
                c.drawCircle(27, -381, 22, stroke(0xFF4E342E, 4));
                line(c, -5, -384, 5, -384, 0xFF4E342E, 4);
            }
        }
        if (adult && !dress && type != Model.CharType.DADU) {
            int bc = old ? 0xFFECEFF1 : mature ? 0xFF8D8D8D : 0xFF2A1A10;
            oval(c, -36, -356, 2, -340, bc); oval(c, -2, -356, 36, -340, bc); // moustache
            if (old || mature) // beard along jaw, mouth stays visible
                c.drawArc(-52, -368, 52, -292, 25, 130, false, stroke(bc, old ? 20 : 12));
        }
        c.restore(); // head tilt
        c.restore(); // character
    }


    /** v1.1 money / gift / book / food held in the giver's extended hand. */
    private void drawGiveItem(Canvas c, float hx, float hy, String item, int dir) {
        c.save(); c.translate(hx, hy); c.rotate(dir * -8);
        if ("money".equals(item)) {
            gradRound(c, -34, -20, 34, 20, 5, 0xFF43A047, 0xFF2E7D32);
            c.drawRoundRect(-34, -20, 34, 20, 5, 5, stroke(0xFF1B5E20, 3));
            circ(c, 0, 0, 13, 0xFFC8E6C9); circ(c, 0, 0, 8, 0xFF66BB6A);
            line(c, -28, -13, -16, -13, 0xFFFFFFFF, 4); line(c, 16, 13, 28, 13, 0xFFFFFFFF, 4);
        } else if ("book".equals(item)) {
            gradRound(c, -24, -30, 24, 30, 5, 0xFF1565C0, 0xFF0D47A1);
            rect(c, -18, -24, 18, 24, 0xFFFFFFFF);
            for (int i = 0; i < 4; i++) line(c, -12, -14 + i * 10, 12, -14 + i * 10, 0xFF90A4AE, 3.5f);
        } else if ("food".equals(item)) {
            c.drawArc(-34, -16, 34, 26, 0, 180, true, fill(0xFF8D6E63));
            oval(c, -34, -22, 34, -6, 0xFFFFFFFF);
            oval(c, -20, -30, 20, -12, 0xFFFFF8E1);
        } else { // gift / generic item box
            gradRound(c, -26, -24, 26, 26, 6, 0xFFE53935, 0xFFB71C1C);
            rect(c, -30, -34, 30, -20, 0xFFC62828);
            rect(c, -5, -34, 5, 26, 0xFFFFD54F);
            c.drawArc(-24, -52, -2, -30, 180, 180, false, stroke(0xFFFFD54F, 6));
            c.drawArc(2, -52, 24, -30, 180, 180, false, stroke(0xFFFFD54F, 6));
        }
        c.restore();
    }

    // ---------- caption ----------
    private void drawCaption(Canvas c, Model.Line line, float prog) {
        float capH = land ? 124 : 196, capY = LH - capH - (land ? 18 : 32);
        float capX = land ? 44 : 28, capR = LW - capX;
        p.setStyle(Paint.Style.FILL); p.setColor(0xE6111111);
        c.drawRoundRect(capX, capY, capR, capY + capH, 26, 26, p);
        c.drawRoundRect(capX, capY, capR, capY + capH, 26, 26, stroke(0xFFFFD54F, 4));
        String speakerName = line.actorName();
        tp.setTypeface(fontBold != null ? fontBold : Typeface.DEFAULT_BOLD);
        tp.setTextSize(land ? 30 : 32); tp.setTextAlign(Paint.Align.LEFT);
        float chipW = Math.min(capR - capX - 48, tp.measureText(speakerName) + 44f);
        p.setColor(line.actorColor());
        c.drawRoundRect(capX + 24, capY + 18, capX + 24 + chipW, capY + (land ? 62 : 68), 22, 22, p);
        tp.setColor(0xFFFFFFFF);
        c.drawText(speakerName, capX + 46, capY + (land ? 52 : 56), tp);
        tp.setTextSize(land ? 37 : 40);
        String[] words = line.text.split("\\s+");
        int cur = Math.min(words.length - 1, (int) (prog * words.length));
        float x = capX + 28, y = capY + (land ? 106 : 128), lineH = land ? 44 : 50;
        for (int i = 0; i < words.length; i++) {
            float w = tp.measureText(words[i] + " ");
            if (x + w > capR - 24 && x > capX + 28) { x = capX + 28; y += lineH; if (y > capY + capH - 8) break; }
            tp.setColor(i == cur ? 0xFFFFEB3B : 0xFFFFFFFF);
            c.drawText(words[i], x, y, tp);
            x += w;
        }
    }
}
