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
    private static final int OUT = 0xFF2B1A12; // thin clean outline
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
        // v1.5 story props on stage + gesture direction (toward the prop
        // being talked about, else toward the listener)
        boolean propFocus = line.props.contains("sapling") || line.props.contains("pot")
                || line.props.contains("tree");
        int gestureDir = propFocus
                ? (LW / 2 >= home[sSlot] ? 1 : -1)
                : (total > 1 ? (home[sSlot] <= LW / 2 ? 1 : -1) : 1);
        drawProps(cv, line, ground, cScale, t);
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
                    // CharacterRenderer age-scales; normalise so story height =
                    // baseH * ageScale(now)/ageScale(base age), no double shrink
                    cc.set("height", String.valueOf(Math.round(baseH
                            / CharacterRenderer.ageScale(order.get(sIdx).custom.getInt("age",25)))));
                    boolean famChar = FamilyPack.isFamily(cc);
                    if (age >= 65) { cc.set("hairColor","Grey"); cc.set("brow","Grey");
                        if (!famChar && cc.get("gender").equals("Male") && cc.get("beard").equals("None"))
                            cc.set("beard","Grey Full Beard"); }
                    else if (!famChar && age >= 20 && cc.get("gender").equals("Male")
                            && cc.get("beard").equals("None")) cc.set("beard","Moustache");
                    if (giving) { cc.set("giveItem", line.giveItem);
                        cc.set("giveDir", String.valueOf(giveDir)); }
                    // v1.5 dialogue-matched gesture (speaker only)
                    if (speaking) {
                        cc.set("gesture", line.gesture);
                        cc.set("gestureDir", String.valueOf(gestureDir));
                        cc.set("holdItem", line.holdItem);
                        if (line.gesture.equals("scold")) cc.set("expression","Angry");
                        else if (line.gesture.equals("surprised")) cc.set("expression","Surprised");
                        else if (line.gesture.equals("clap") || line.gesture.equals("wave")) cc.set("expression","Happy");
                        else if (line.gesture.equals("thinking") || line.gesture.equals("question")) cc.set("expression","Thinking");
                    }
                    new CharacterRenderer().draw(cv, x, ground,
                            cScale * (speaking ? 1.02f : 0.94f), cc,
                            speaking ? mouth : 0f, t, speaking, look);
                } else {
                    drawCharacter(cv, x, ground,
                            cScale * aScale * (speaking ? 1f : 0.92f), order.get(sIdx).speaker,
                            speaking ? mouth : 0f, bob, look, speaking, t,
                            age, giving, giveDir, line.giveItem,
                            speaking ? line.gesture : "idle", gestureDir,
                            speaking ? line.holdItem : "");
                }
            }
        }
        if (line.gesture.equals("watering"))
            drawWatering(cv, home[sSlot], ground, cScale, gestureDir, t);
        drawCaption(cv, line, lt / Math.max(0.1f, durs[idx]));
        // title pill (measured, centred)
        tp.setTypeface(fontBold != null ? fontBold : Typeface.DEFAULT_BOLD);
        tp.setTextSize(land ? 27 : 30); tp.setTextAlign(Paint.Align.CENTER);
        String ttl = "🎬 Golpo Studio";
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
        if (((col>>>24)&255)>200 && r>=9) c.drawCircle(x, y, r, stroke(OUT, Math.min(3.2f, r*0.32f))); }
    private void oval(Canvas c, float l, float t, float r, float b, int col) { c.drawOval(l, t, r, b, fill(col));
        if (((col>>>24)&255)>200 && (r-l)>=26 && (b-t)>=20) c.drawOval(l, t, r, b, stroke(OUT, 3.2f)); }
    private void tri(Canvas c, float x1, float y1, float x2, float y2, float x3, float y3, int col) {
        Path pa = new Path(); pa.moveTo(x1, y1); pa.lineTo(x2, y2); pa.lineTo(x3, y3); pa.close();
        c.drawPath(pa, fill(col));
        if (((col>>>24)&255)>200) c.drawPath(pa, stroke(OUT, 3));
    }
    private void line(Canvas c, float x1, float y1, float x2, float y2, int col, float w) {
        if (w >= 13 && ((col>>>24)&255) > 200) c.drawLine(x1, y1, x2, y2, stroke(OUT, w + 5));
        c.drawLine(x1, y1, x2, y2, stroke(col, w));
    }
    private void gradRect(Canvas c, float l, float t, float r, float b, int top, int bot) {
        c.drawRect(l, t, r, b, fill(top)); // v1.2 flat
    }
    private void gradOval(Canvas c, float l, float t, float r, float b, int top, int bot) {
        c.drawOval(l, t, r, b, fill(top)); // v1.2 flat + bold outline
        if (((top>>>24)&255)>200 && (r-l)>=26 && (b-t)>=20) c.drawOval(l, t, r, b, stroke(OUT, 3.2f));
    }
    private void gradRound(Canvas c, float l, float t, float r, float b, float rad, int top, int bot) {
        c.drawRoundRect(l, t, r, b, rad, rad, fill(top)); // v1.2 flat
        c.drawRoundRect(l, t, r, b, rad, rad, stroke(OUT, 3.2f));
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
        c.drawPath(tr, p); p.setShader(null); c.drawPath(tr, stroke(OUT, 3.2f));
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
        c.drawRect(x, y - h, x + w, y, stroke(OUT, 3.2f));
        // tiled roof
        Path rf = new Path();
        rf.moveTo(x - 18, y - h); rf.lineTo(x + w / 2, y - w * 1.08f); rf.lineTo(x + w + 18, y - h); rf.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, y - w * 1.08f, 0, y - h, shade(roof, 1.25f), shade(roof, 0.75f), Shader.TileMode.CLAMP));
        c.drawPath(rf, p); p.setShader(null);
        c.drawPath(rf, stroke(OUT, 3.2f));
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
                c.drawRect(bx, LH * 0.34f, bx + bw, floorY, stroke(OUT, 3.2f));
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
                c.drawPath(dome, p); p.setShader(null); c.drawPath(dome, stroke(OUT, 3.2f));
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
            case 7: { // ---- নদী flowing river ----
                gradRect(c, 0, 0, LW, HZ + 40, 0xFF4FC3F7, 0xFFE1F5FE);
                sunGlow(c, LW - 118, 112, 48, t);
                cloud(c, LW * 0.04f, 92, 1.1f, t); cloud(c, LW * 0.44f, 58, 0.85f, t);
                bird(c, LW * 0.30f, 196, 1f, t); bird(c, LW * 0.44f, 238, 0.7f, t);
                oval(c, -LW * 0.15f, HZ - 130, LW * 0.55f, HZ + 60, 0xFFA5D6A7);
                oval(c, LW * 0.45f, HZ - 150, LW * 1.15f, HZ + 60, 0xFF81C784);
                treeline(c, HZ + 6, t, 0xFF558B2F);
                house(c, LW * (land ? 0.06f : 0.05f), HZ + LH * 0.055f, land ? 190 : 165, 0xFFFFECB3, 0xFF6A1B9A);
                tree(c, LW * 0.90f, HZ + LH * 0.07f, 1.1f, t);
                if (land) tree(c, LW * 0.72f, HZ + LH * 0.06f, 0.85f, t);
                // far bank
                gradRect(c, 0, HZ + LH * 0.035f, LW, HZ + LH * 0.10f, 0xFF8BC34A, 0xFF558B2F);
                // flowing river body
                float rTop = HZ + LH * 0.095f, rBot = LH * 0.84f;
                gradRect(c, 0, rTop, LW, rBot, 0xFF29B6F6, 0xFF0277BD);
                // current streaks moving downstream (animated flow)
                for (int i = 0; i < 26; i++) {
                    float fy = rTop + 18 + (i * 67) % Math.max(40, (int) (rBot - rTop - 36));
                    float speed = 60 + (i % 5) * 26;
                    float fx = ((i * 173 + t * speed) % (LW + 220)) - 110;
                    float len = 44 + (i % 4) * 22;
                    c.drawArc(fx, fy, fx + len, fy + 16, 12, 156, false,
                            stroke(i % 3 == 0 ? 0xCCFFFFFF : 0x88B3E5FC, 4.5f));
                }
                for (int i = 0; i < 8; i++) { // sun glitter
                    float gy = rTop + 30 + i * (rBot - rTop) / 8.5f;
                    float gw = 24 + i * 12, off = (float) Math.sin(t * 2.4 + i * 1.6) * 14;
                    line(c, LW - 118 - gw + off, gy, LW - 118 + gw + off, gy, 0x77FFF59D, 5);
                }
                // boat with মাঝি, bobbing + drifting
                float boatX = LW * 0.50f + (float) Math.sin(t * 0.35) * LW * 0.16f;
                float boatY = rTop + (rBot - rTop) * 0.34f + (float) Math.sin(t * 1.8) * 7;
                c.drawArc(boatX - 120, boatY + 42, boatX + 90, boatY + 78, 12, 156, false, stroke(0x99FFFFFF, 5));
                Path hull = new Path();
                hull.moveTo(boatX - 118, boatY); hull.quadTo(boatX, boatY + 62, boatX + 118, boatY);
                hull.lineTo(boatX + 88, boatY - 16); hull.lineTo(boatX - 88, boatY - 16); hull.close();
                c.drawPath(hull, fill(0xFF6D4C41)); c.drawPath(hull, stroke(OUT, 3.2f));
                line(c, boatX - 88, boatY - 16, boatX + 88, boatY - 16, 0xFFFFD54F, 6);
                // sail
                line(c, boatX - 6, boatY - 14, boatX - 6, boatY - 138, 0xFF4E342E, 7);
                tri(c, boatX - 2, boatY - 134, boatX - 2, boatY - 24, boatX + 76, boatY - 30, 0xFFFFFFFF);
                tri(c, boatX - 10, boatY - 126, boatX - 10, boatY - 28, boatX - 62, boatY - 34, 0xFFFFECB3);
                // fisherman silhouette + oar
                circ(c, boatX - 52, boatY - 66, 17, 0xFFD99A6C);
                oval(c, boatX - 78, boatY - 92, boatX - 26, boatY - 70, 0xFFF6D365); // straw hat
                Path bd = new Path(); bd.moveTo(boatX - 70, boatY - 14); bd.lineTo(boatX - 66, boatY - 52);
                bd.lineTo(boatX - 38, boatY - 52); bd.lineTo(boatX - 34, boatY - 14); bd.close();
                c.drawPath(bd, fill(0xFF43A047)); c.drawPath(bd, stroke(OUT, 3));
                float oarA = (float) Math.sin(t * 1.8) * 16;
                line(c, boatX - 44, boatY - 40, boatX - 108, boatY + 30 + oarA, 0xFF8D6E63, 7);
                oval(c, boatX - 122, boatY + 24 + oarA, boatX - 94, boatY + 46 + oarA, 0xFFA1887F);
                // jumping fish
                float fishPh = (t * 0.45f) % 1f;
                if (fishPh < 0.45f) {
                    float fx = LW * 0.20f + fishPh * LW * 0.22f;
                    float fy = rTop + (rBot - rTop) * 0.62f - (float) Math.sin(fishPh / 0.45f * Math.PI) * 66;
                    oval(c, fx - 30, fy - 13, fx + 30, fy + 13, 0xFF90CAF9);
                    tri(c, fx - 28, fy, fx - 52, fy - 16, fx - 52, fy + 16, 0xFF42A5F5);
                    circ(c, fx + 16, fy - 3, 4, 0xFF102027);
                    c.drawArc(fx - 40, fy + 34, fx + 40, fy + 62, 12, 156, false, stroke(0xAAFFFFFF, 4));
                }
                // near bank where characters stand + reeds
                gradRect(c, 0, LH * 0.82f, LW, LH, 0xFF8BC34A, 0xFF33691E);
                oval(c, -LW * 0.1f, LH * 0.78f, LW * 1.1f, LH * 0.90f, 0xFF7CB342);
                for (int i = 0; i < (land ? 14 : 9); i++) {
                    float rx = (i % 2 == 0) ? 16 + i * 14 : LW - 16 - i * 14;
                    float rh = 86 + (i * 31) % 58, sway = (float) Math.sin(t * 1.7 + i) * 7;
                    line(c, rx, LH * 0.90f, rx + sway, LH * 0.90f - rh, 0xFF33691E, 5);
                    oval(c, rx + sway - 6, LH * 0.90f - rh - 32, rx + sway + 6, LH * 0.90f - rh + 4, 0xFF6D4C41);
                }
                grassAndFlowers(c, LH * 0.86f, t);
                bush(c, 44, LH * 0.94f, 1.0f, t, 0xFF2E7D32);
                bush(c, LW - 44, LH * 0.94f, 1.0f, t, 0xFF2E7D32);
                break;
            }
            case 8: { // ---- বৃষ্টি rain ----
                gradRect(c, 0, 0, LW, HZ + 60, 0xFF546E7A, 0xFF90A4AE);
                // dark storm clouds drifting
                for (int i = 0; i < 4; i++) {
                    float cx2 = ((i * LW * 0.34f + t * 22) % (LW + 320)) - 160;
                    float cy2 = 66 + (i % 2) * 58;
                    oval(c, cx2 - 120, cy2 - 34, cx2 + 120, cy2 + 42, 0xFF455A64);
                    circ(c, cx2 - 56, cy2 - 26, 52, 0xFF546E7A);
                    circ(c, cx2 + 30, cy2 - 38, 62, 0xFF37474F);
                    circ(c, cx2 + 88, cy2 - 18, 44, 0xFF546E7A);
                }
                // lightning flash occasionally
                float flashPh = (t * 0.16f) % 1f;
                if (flashPh < 0.035f) {
                    rect(c, 0, 0, LW, LH, 0x55FFFDE7);
                    Path bolt = new Path();
                    float bx2 = LW * 0.72f;
                    bolt.moveTo(bx2, 120); bolt.lineTo(bx2 - 34, 250); bolt.lineTo(bx2 - 4, 250);
                    bolt.lineTo(bx2 - 44, 400); bolt.lineTo(bx2 + 30, 236); bolt.lineTo(bx2 - 2, 236);
                    bolt.lineTo(bx2 + 36, 120); bolt.close();
                    c.drawPath(bolt, fill(0xFFFFF176));
                }
                oval(c, -LW * 0.15f, HZ - 110, LW * 0.55f, HZ + 60, 0xFF7FA383);
                oval(c, LW * 0.45f, HZ - 130, LW * 1.15f, HZ + 60, 0xFF6B8F71);
                treeline(c, HZ + 8, t, 0xFF4E6E52);
                gradRect(c, 0, HZ + 4, LW, LH, 0xFF558B2F, 0xFF274E13);
                house(c, LW * (land ? 0.05f : 0.04f), HZ + LH * 0.13f, land ? 220 : 195, 0xFFFFF8E1, 0xFFAD1457);
                house(c, LW - LW * 0.05f - (land ? 200 : 180), HZ + LH * 0.12f, land ? 200 : 180, 0xFFE3F2FD, 0xFF37474F);
                tree(c, LW * 0.50f, HZ + LH * 0.15f, 1.15f, t);
                // puddles with expanding ripples
                for (int i = 0; i < 6; i++) {
                    float px2 = LW * (0.12f + (i % 3) * 0.36f), py2 = LH * (0.80f + (i / 3) * 0.11f);
                    oval(c, px2 - 74, py2 - 15, px2 + 74, py2 + 17, 0xAA4FC3F7);
                    float rp = ((t * 0.9f + i * 0.37f) % 1f);
                    c.drawOval(px2 - 12 - rp * 52, py2 - 3 - rp * 11, px2 + 12 + rp * 52, py2 + 3 + rp * 11,
                            stroke(0xCCFFFFFF, 3));
                }
                grassAndFlowers(c, HZ + LH * 0.24f, t);
                bush(c, 42, LH * 0.96f, 1.1f, t, 0xFF1E5B2A);
                bush(c, LW - 42, LH * 0.96f, 1.1f, t, 0xFF1E5B2A);
                // animated rain streaks (slanted, falling fast)
                for (int i = 0; i < 130; i++) {
                    float rx = (i * 97 + (int) (t * 260)) % (int) (LW + 120) - 60;
                    float ry = (i * 149 + (int) (t * 880)) % (int) (LH + 80) - 40;
                    line(c, rx, ry, rx - 11, ry + 34, 0x99D6EEFA, 3.2f);
                }
                break;
            }
            case 9: { // ---- রাত night ----
                gradRect(c, 0, 0, LW, HZ + 70, 0xFF0D1B3E, 0xFF1B3260);
                // stars twinkling
                for (int i = 0; i < 90; i++) {
                    float sx = (i * 167 + 31) % (int) LW, sy = (i * 89 + 17) % (int) (LH * 0.46f);
                    float tw = 0.45f + 0.55f * (float) Math.abs(Math.sin(t * 2 + i * 1.7));
                    int a = (int) (tw * 255);
                    circ(c, sx, sy, i % 7 == 0 ? 3.4f : 2.1f, (a << 24) | 0xFFFDE7);
                }
                // crescent moon + glow
                circ(c, LW * 0.82f, 128, 74, 0x22FFF59D);
                circ(c, LW * 0.82f, 128, 52, 0xFFFFF59D);
                circ(c, LW * 0.82f + 30, 112, 46, 0xFF13294F);
                cloud(c, LW * 0.06f, 110, 0.9f, t);
                oval(c, -LW * 0.15f, HZ - 120, LW * 0.55f, HZ + 60, 0xFF1E3A2F);
                oval(c, LW * 0.45f, HZ - 140, LW * 1.15f, HZ + 60, 0xFF173026);
                treeline(c, HZ + 8, t, 0xFF12271E);
                gradRect(c, 0, HZ + 4, LW, LH, 0xFF1E4620, 0xFF0D2812);
                house(c, LW * (land ? 0.05f : 0.04f), HZ + LH * 0.13f, land ? 220 : 195, 0xFFD8CDB8, 0xFF5E1B3A);
                house(c, LW - LW * 0.05f - (land ? 200 : 180), HZ + LH * 0.12f, land ? 200 : 180, 0xFFBFCBD8, 0xFF26355E);
                // lit windows glow over houses
                for (int i = 0; i < 6; i++) {
                    float wx2 = LW * (0.10f + i * 0.155f), wy2 = HZ + LH * 0.055f;
                    if (i == 2 || i == 3) continue;
                    gradRect(c, wx2, wy2, wx2 + 38, wy2 + 46, 0xFFFFF59D, 0xFFFFB300);
                    circ(c, wx2 + 19, wy2 + 23, 42, 0x26FFD54F);
                }
                tree(c, LW * 0.50f, HZ + LH * 0.15f, 1.15f, t);
                // owl on branch
                float owlX = LW * 0.50f + 66, owlY = HZ + LH * 0.15f - 238;
                oval(c, owlX - 20, owlY - 26, owlX + 20, owlY + 30, 0xFF6D4C41);
                circ(c, owlX - 8, owlY - 12, 8, 0xFFFFF59D); circ(c, owlX + 8, owlY - 12, 8, 0xFFFFF59D);
                circ(c, owlX - 8, owlY - 12, 3.4f, 0xFF102027); circ(c, owlX + 8, owlY - 12, 3.4f, 0xFF102027);
                tri(c, owlX - 5, owlY - 2, owlX + 5, owlY - 2, owlX, owlY + 6, 0xFFFF9800);
                // fireflies drifting
                for (int i = 0; i < 26; i++) {
                    float fx = LW * 0.5f + (float) Math.sin(t * 0.6 + i * 2.3) * LW * 0.42f;
                    float fy = LH * 0.62f + (float) Math.cos(t * 0.9 + i * 1.9) * LH * 0.20f;
                    float gl = 0.35f + 0.65f * (float) Math.abs(Math.sin(t * 2.6 + i * 2.1));
                    circ(c, fx, fy, 9, ((int) (gl * 70) << 24) | 0xFFEEFF8A);
                    circ(c, fx, fy, 3.2f, ((int) (gl * 255) << 24) | 0xFFF9FF8A);
                }
                grassAndFlowers(c, HZ + LH * 0.24f, t);
                bush(c, 42, LH * 0.96f, 1.15f, t, 0xFF12351C);
                bush(c, LW - 42, LH * 0.96f, 1.15f, t, 0xFF12351C);
                break;
            }
            case 10: { // ---- সন্ধ্যা evening / sunset ----
                gradRect(c, 0, 0, LW, HZ * 0.45f, 0xFF5E35B1, 0xFF8E24AA);
                gradRect(c, 0, HZ * 0.45f, LW, HZ * 0.78f, 0xFFE65100, 0xFFFF8F00);
                gradRect(c, 0, HZ * 0.78f, LW, HZ + 70, 0xFFFFB300, 0xFFFFD54F);
                // big setting sun on horizon
                circ(c, LW * 0.5f, HZ + 16, 118, 0x33FFD54F);
                circ(c, LW * 0.5f, HZ + 16, 86, 0xFFFFCA28);
                circ(c, LW * 0.5f, HZ + 16, 86, 0x00000000);
                cloud(c, LW * 0.03f, 120, 1.0f, t); cloud(c, LW * 0.62f, 84, 0.8f, t);
                // birds flying home in V
                for (int i = 0; i < 7; i++) {
                    float bx2 = LW * 0.18f + i * 44 + (float) Math.sin(t * 0.8) * 26;
                    float by2 = 210 - Math.abs(i - 3) * -22 + Math.abs(i - 3) * 20;
                    bird(c, bx2, by2, 0.85f, t + i);
                }
                oval(c, -LW * 0.15f, HZ - 90, LW * 0.55f, HZ + 70, 0xFF6D4C5E);
                oval(c, LW * 0.45f, HZ - 110, LW * 1.15f, HZ + 70, 0xFF5D4037);
                treeline(c, HZ + 16, t, 0xFF3E2A30);
                gradRect(c, 0, HZ + 30, LW, LH, 0xFF4E6B34, 0xFF223B16);
                house(c, LW * (land ? 0.05f : 0.04f), HZ + LH * 0.15f, land ? 215 : 190, 0xFFE8DCC8, 0xFF7B1F3D);
                house(c, LW - LW * 0.05f - (land ? 195 : 175), HZ + LH * 0.14f, land ? 195 : 175, 0xFFD8DEE8, 0xFF37474F);
                for (int i = 0; i < 4; i++) { // lamps just lit
                    float wx2 = LW * (0.11f + i * 0.24f), wy2 = HZ + LH * 0.075f;
                    if (i == 1 || i == 2) continue;
                    gradRect(c, wx2, wy2, wx2 + 36, wy2 + 44, 0xFFFFF59D, 0xFFFFB300);
                    circ(c, wx2 + 18, wy2 + 22, 46, 0x2EFFD54F);
                }
                tree(c, LW * 0.50f, HZ + LH * 0.17f, 1.15f, t);
                grassAndFlowers(c, HZ + LH * 0.26f, t);
                bush(c, 42, LH * 0.96f, 1.1f, t, 0xFF2E4A22);
                bush(c, LW - 42, LH * 0.96f, 1.1f, t, 0xFF2E4A22);
                break;
            }
            case 11: { // ---- বন forest ----
                gradRect(c, 0, 0, LW, HZ + 60, 0xFF81D4FA, 0xFFE0F2E9);
                // god rays through canopy
                for (int i = 0; i < 5; i++) {
                    Path ray = new Path();
                    float rx = LW * (0.08f + i * 0.20f) + (float) Math.sin(t * 0.7 + i) * 12;
                    ray.moveTo(rx, 0); ray.lineTo(rx + 54, 0);
                    ray.lineTo(rx + 150, LH * 0.78f); ray.lineTo(rx + 60, LH * 0.78f); ray.close();
                    c.drawPath(ray, fill(0x1CFFF59D));
                }
                // back tree layers
                for (int i = 0; i < 8; i++)
                    distantTree(c, LW * i / 7f, HZ + 40, 1.7f, 0xFF7FA383);
                for (int i = 0; i < 6; i++)
                    distantTree(c, LW * (i + 0.5f) / 6f, HZ + 90, 2.1f, 0xFF558B5F);
                gradRect(c, 0, HZ + 60, LW, LH, 0xFF558B2F, 0xFF1B3A14);
                // big side trees framing
                tree(c, LW * 0.07f, HZ + LH * 0.30f, 1.55f, t);
                tree(c, LW * 0.93f, HZ + LH * 0.30f, 1.55f, t);
                tree(c, LW * 0.30f, HZ + LH * 0.20f, 1.05f, t);
                tree(c, LW * 0.70f, HZ + LH * 0.20f, 1.05f, t);
                // deer peeking
                float deerX = LW * 0.80f, deerY = HZ + LH * 0.34f;
                oval(c, deerX - 46, deerY - 52, deerX + 46, deerY + 6, 0xFFBC7A4A);
                for (int i = 0; i < 4; i++) line(c, deerX - 34 + i * 22, deerY, deerX - 34 + i * 22, deerY + 44, 0xFFA5663A, 9);
                line(c, deerX + 36, deerY - 40, deerX + 62, deerY - 92, 0xFFBC7A4A, 20);
                oval(c, deerX + 44, deerY - 116, deerX + 92, deerY - 80, 0xFFC98A58);
                circ(c, deerX + 76, deerY - 100, 4.5f, 0xFF102027);
                for (int k = -1; k <= 1; k += 2) {
                    line(c, deerX + 56 + k * 8, deerY - 112, deerX + 44 + k * 18, deerY - 152, 0xFF8D6E63, 5);
                    line(c, deerX + 50 + k * 12, deerY - 132, deerX + 36 + k * 22, deerY - 146, 0xFF8D6E63, 4);
                }
                for (int i = 0; i < 5; i++) circ(c, deerX - 28 + i * 15, deerY - 34 + (i % 2) * 16, 5, 0xFFFFF3E0);
                // mushrooms + ferns foreground
                for (int i = 0; i < 5; i++) {
                    float mx2 = LW * (0.10f + i * 0.20f), my2 = LH * 0.93f;
                    rect(c, mx2 - 7, my2 - 22, mx2 + 7, my2, 0xFFFFF3E0);
                    c.drawArc(mx2 - 28, my2 - 48, mx2 + 28, my2 - 8, 180, 180, true, fill(0xFFE53935));
                    circ(c, mx2 - 12, my2 - 34, 5, 0xFFFFFFFF); circ(c, mx2 + 10, my2 - 28, 4, 0xFFFFFFFF);
                }
                // butterflies
                for (int i = 0; i < 3; i++) {
                    float bfx = LW * (0.3f + i * 0.2f) + (float) Math.sin(t * 1.4 + i * 2) * 46;
                    float bfy = LH * 0.55f + (float) Math.cos(t * 1.9 + i) * 40;
                    float flap = (float) Math.abs(Math.sin(t * 9 + i)) * 12;
                    oval(c, bfx - 16 - flap * 0.4f, bfy - 12, bfx, bfy + 8, i == 0 ? 0xFFF48FB1 : 0xFF90CAF9);
                    oval(c, bfx, bfy - 12, bfx + 16 + flap * 0.4f, bfy + 8, i == 0 ? 0xFFEC407A : 0xFF42A5F5);
                    line(c, bfx, bfy - 10, bfx, bfy + 12, 0xFF37474F, 4);
                }
                grassAndFlowers(c, HZ + LH * 0.30f, t);
                bush(c, 40, LH * 0.97f, 1.2f, t, 0xFF14532D);
                bush(c, LW - 40, LH * 0.97f, 1.2f, t, 0xFF14532D);
                break;
            }
            case 12: { // ---- পাহাড় mountain + waterfall ----
                gradRect(c, 0, 0, LW, HZ + 60, 0xFF64B5F6, 0xFFE1F5FE);
                sunGlow(c, 112, 112, 46, t);
                cloud(c, LW * 0.42f, 76, 0.9f, t); cloud(c, LW * 0.74f, 140, 0.7f, t);
                bird(c, LW * 0.56f, 210, 0.9f, t);
                // far snow peaks
                float[][] peaks = {{0.02f, 0.34f}, {0.30f, 0.46f}, {0.58f, 0.38f}, {0.84f, 0.48f}};
                for (float[] pk : peaks) {
                    float px2 = LW * pk[0], pw2 = LW * 0.42f, ph2 = LH * pk[1];
                    tri(c, px2 - pw2 / 2, HZ + 70, px2, HZ + 70 - ph2, px2 + pw2 / 2, HZ + 70, 0xFF78909C);
                    tri(c, px2, HZ + 70 - ph2, px2 + pw2 / 2, HZ + 70, px2 + pw2 * 0.10f, HZ + 70, 0xFF607D8B);
                    Path snow = new Path();
                    snow.moveTo(px2 - pw2 * 0.14f, HZ + 70 - ph2 * 0.72f);
                    snow.lineTo(px2, HZ + 70 - ph2);
                    snow.lineTo(px2 + pw2 * 0.14f, HZ + 70 - ph2 * 0.72f);
                    snow.lineTo(px2 + pw2 * 0.05f, HZ + 70 - ph2 * 0.80f);
                    snow.lineTo(px2 - pw2 * 0.03f, HZ + 70 - ph2 * 0.74f);
                    snow.lineTo(px2 - pw2 * 0.08f, HZ + 70 - ph2 * 0.82f);
                    snow.close(); c.drawPath(snow, fill(0xFFFFFFFF));
                }
                // green foothills
                oval(c, -LW * 0.2f, HZ - 30, LW * 0.55f, HZ + 170, 0xFF66BB6A);
                oval(c, LW * 0.45f, HZ - 50, LW * 1.2f, HZ + 170, 0xFF43A047);
                // waterfall animated
                float wfX = LW * 0.50f, wfTop = HZ + LH * 0.02f, wfBot = LH * 0.82f;
                gradRect(c, wfX - 42, wfTop, wfX + 42, wfBot, 0xFFB3E5FC, 0xFF4FC3F7);
                for (int i = 0; i < 22; i++) {
                    float wy2 = wfTop + ((i * 83 + (int) (t * 420)) % Math.max(60, (int) (wfBot - wfTop)));
                    float wx2 = wfX - 32 + (i * 29) % 64;
                    line(c, wx2, wy2, wx2, wy2 + 42, 0xCCFFFFFF, 4.5f);
                }
                oval(c, wfX - 120, wfBot - 26, wfX + 120, wfBot + 40, 0xAA81D4FA);
                for (int i = 0; i < 7; i++) { // mist
                    float mx2 = wfX - 70 + i * 24, my2 = wfBot - 14 - (float) Math.abs(Math.sin(t * 2 + i)) * 22;
                    circ(c, mx2, my2, 20, 0x55FFFFFF);
                }
                // pine trees
                for (int i = 0; i < 7; i++) {
                    float px2 = LW * (0.06f + i * 0.145f);
                    if (Math.abs(px2 - wfX) < 90) continue;
                    float py2 = HZ + LH * (0.24f + (i % 2) * 0.06f), ps = 0.8f + (i % 3) * 0.22f;
                    rect(c, px2 - 7 * ps, py2 - 40 * ps, px2 + 7 * ps, py2, 0xFF5D4037);
                    tri(c, px2 - 52 * ps, py2 - 34 * ps, px2, py2 - 150 * ps, px2 + 52 * ps, py2 - 34 * ps, 0xFF1B5E20);
                    tri(c, px2 - 42 * ps, py2 - 92 * ps, px2, py2 - 196 * ps, px2 + 42 * ps, py2 - 92 * ps, 0xFF2E7D32);
                    tri(c, px2 - 30 * ps, py2 - 142 * ps, px2, py2 - 238 * ps, px2 + 30 * ps, py2 - 142 * ps, 0xFF43A047);
                }
                gradRect(c, 0, LH * 0.84f, LW, LH, 0xFF7CB342, 0xFF33691E);
                grassAndFlowers(c, LH * 0.86f, t);
                break;
            }
            case 13: { // ---- সমুদ্র sea ----
                gradRect(c, 0, 0, LW, HZ, 0xFF4FC3F7, 0xFFE1F5FE);
                sunGlow(c, LW * 0.16f, 112, 50, t);
                cloud(c, LW * 0.42f, 84, 1.0f, t); cloud(c, LW * 0.76f, 150, 0.75f, t);
                bird(c, LW * 0.60f, 220, 1f, t); bird(c, LW * 0.72f, 262, 0.75f, t); bird(c, LW * 0.48f, 282, 0.6f, t);
                // sea with animated waves
                float sTop = HZ - 10, sBot = LH * 0.84f;
                gradRect(c, 0, sTop, LW, sBot, 0xFF26C6DA, 0xFF006064);
                for (int row = 0; row < 7; row++) {
                    float wy2 = sTop + 34 + row * (sBot - sTop) / 7.5f;
                    float amp = 7 + row * 2.2f;
                    Path wave = new Path();
                    wave.moveTo(-20, wy2);
                    for (float x = -20; x <= LW + 40; x += 30)
                        wave.lineTo(x, wy2 + (float) Math.sin(x * 0.022 + t * (1.6 + row * 0.22) + row) * amp);
                    c.drawPath(wave, stroke(row % 2 == 0 ? 0xAAFFFFFF : 0x77B2EBF2, 4.5f));
                }
                // ship on horizon bobbing
                float shipX = LW * 0.72f + (float) Math.sin(t * 0.3) * 30;
                float shipY = sTop + 66 + (float) Math.sin(t * 1.5) * 6;
                Path hull2 = new Path();
                hull2.moveTo(shipX - 92, shipY); hull2.lineTo(shipX + 92, shipY);
                hull2.lineTo(shipX + 62, shipY + 34); hull2.lineTo(shipX - 62, shipY + 34); hull2.close();
                c.drawPath(hull2, fill(0xFF37474F)); c.drawPath(hull2, stroke(OUT, 3));
                rect(c, shipX - 58, shipY - 44, shipX + 30, shipY, 0xFFFFFFFF);
                rect(c, shipX + 38, shipY - 66, shipX + 62, shipY, 0xFFE53935);
                for (int i = 0; i < 5; i++) circ(c, shipX - 42 + i * 17, shipY - 24, 6, 0xFF4FC3F7);
                for (int i = 0; i < 3; i++) {
                    float smx = shipX + 50 + i * 16 + (float) Math.sin(t * 2 + i) * 6;
                    circ(c, smx, shipY - 84 - i * 24 - ((t * 26 + i * 18) % 26), 13 + i * 5, 0x88ECEFF1);
                }
                // lighthouse left with rotating beam
                float lhX = LW * 0.10f, lhBase = sBot - 30;
                for (int i = 0; i < 5; i++)
                    gradRect(c, lhX - 34 + i * 3, lhBase - (i + 1) * 62, lhX + 34 - i * 3, lhBase - i * 62,
                            i % 2 == 0 ? 0xFFFFFFFF : 0xFFE53935, i % 2 == 0 ? 0xFFECEFF1 : 0xFFC62828);
                rect(c, lhX - 26, lhBase - 344, lhX + 26, lhBase - 310, 0xFF263238);
                circ(c, lhX, lhBase - 327, 15, 0xFFFFF59D);
                tri(c, lhX - 32, lhBase - 344, lhX, lhBase - 386, lhX + 32, lhBase - 344, 0xFF37474F);
                float beamA = (float) Math.sin(t * 0.9) * 0.5f;
                Path beam = new Path();
                beam.moveTo(lhX, lhBase - 327);
                beam.lineTo(lhX + (float) Math.cos(beamA) * LW * 0.62f,
                        lhBase - 327 + (float) Math.sin(beamA) * LW * 0.62f - 44);
                beam.lineTo(lhX + (float) Math.cos(beamA) * LW * 0.62f,
                        lhBase - 327 + (float) Math.sin(beamA) * LW * 0.62f + 44);
                beam.close(); c.drawPath(beam, fill(0x2AFFF59D));
                // sandy beach foreground + foam edge animated
                gradRect(c, 0, LH * 0.82f, LW, LH, 0xFFFFE0B2, 0xFFFFCC80);
                float foamY = LH * 0.82f + (float) Math.sin(t * 1.3) * 12;
                Path foam = new Path(); foam.moveTo(-10, foamY);
                for (float x = -10; x <= LW + 30; x += 34)
                    foam.lineTo(x, foamY + (float) Math.sin(x * 0.03 + t * 2) * 9);
                c.drawPath(foam, stroke(0xEEFFFFFF, 10));
                // shells + starfish + palm
                for (int i = 0; i < 6; i++) {
                    float shx = LW * (0.12f + i * 0.15f), shy = LH * (0.90f + (i % 2) * 0.05f);
                    if (i % 2 == 0) { circ(c, shx, shy, 13, 0xFFF8BBD0);
                        c.drawArc(shx - 13, shy - 13, shx + 13, shy + 13, 200, 140, false, stroke(0xFFEC407A, 3)); }
                    else for (int k = 0; k < 5; k++) {
                        double an = k * Math.PI * 2 / 5 - Math.PI / 2;
                        line(c, shx, shy, shx + (float) Math.cos(an) * 20, shy + (float) Math.sin(an) * 20, 0xFFFF9800, 10);
                    }
                }
                float palmX = LW * 0.93f, palmY = LH * 0.94f;
                c.drawArc(palmX - 90, palmY - LH * 0.30f, palmX + 60, palmY, 270, 62, false, stroke(0xFF8D6E63, 16));
                for (int i = 0; i < 7; i++) {
                    double an = Math.PI * (0.02 + i * 0.16);
                    float sway = (float) Math.sin(t * 1.6 + i) * 8;
                    line(c, palmX - 38, palmY - LH * 0.295f,
                            palmX - 38 + (float) Math.cos(an) * 104 + sway,
                            palmY - LH * 0.295f - (float) Math.sin(an) * 62 + 34, 0xFF2E7D32, 9);
                }
                break;
            }
            case 14: { // ---- মাঠ field / paddy ----
                gradRect(c, 0, 0, LW, HZ + 40, 0xFF4FC3F7, 0xFFE1F5FE);
                sunGlow(c, LW - 118, 112, 48, t);
                cloud(c, LW * 0.04f, 92, 1.05f, t); cloud(c, LW * 0.44f, 58, 0.8f, t);
                bird(c, LW * 0.32f, 200, 0.9f, t);
                oval(c, -LW * 0.15f, HZ - 110, LW * 0.55f, HZ + 50, 0xFFA5D6A7);
                oval(c, LW * 0.45f, HZ - 130, LW * 1.15f, HZ + 50, 0xFF81C784);
                treeline(c, HZ + 4, t, 0xFF558B2F);
                house(c, LW * (land ? 0.40f : 0.34f), HZ + LH * 0.045f, land ? 180 : 165, 0xFFFFECB3, 0xFF8D6E63);
                tree(c, LW * 0.09f, HZ + LH * 0.07f, 1.0f, t);
                tree(c, LW * 0.92f, HZ + LH * 0.07f, 1.05f, t);
                // paddy plots with water reflection, perspective rows
                float fTop = HZ + LH * 0.06f;
                gradRect(c, 0, fTop, LW, LH, 0xFF7CB342, 0xFF33691E);
                for (int i = 0; i < 6; i++) {
                    float y = fTop + (LH - fTop) * (i + 1) / 6f;
                    line(c, 0, y, LW, y, 0xFF8D6E63, 7); // ail / bund
                    line(c, 0, y - 8, LW, y - 8, 0x664FC3F7, 5); // water sheen
                }
                for (int i = -4; i <= 4; i++)
                    line(c, LW / 2 + i * LW * 0.07f, fTop, LW / 2 + i * LW * 0.19f, LH, 0xFF8D6E63, 6);
                // golden + green crop patches
                oval(c, LW * 0.02f, LH * 0.66f, LW * 0.40f, LH * 0.84f, 0x55FDD835);
                oval(c, LW * 0.60f, LH * 0.60f, LW * 0.98f, LH * 0.78f, 0x442E7D32);
                // swaying crop rows
                for (int i = 0; i < 90; i++) {
                    float cx2 = (i * 83 + 19) % (int) LW;
                    float cy2 = fTop + 26 + (i * 71) % Math.max(50, (int) (LH - fTop - 60));
                    float sc2 = 0.6f + (cy2 - fTop) / Math.max(60, LH - fTop) * 1.1f;
                    float sway = (float) Math.sin(t * 2.2 + cx2 * 0.02 + i) * 5 * sc2;
                    int col = cx2 < LW * 0.42f && cy2 > LH * 0.64f ? 0xFFF9A825 : 0xFF43A047;
                    line(c, cx2, cy2, cx2 + sway, cy2 - 34 * sc2, col, 4 * sc2);
                    oval(c, cx2 + sway - 6 * sc2, cy2 - 46 * sc2, cx2 + sway + 6 * sc2, cy2 - 28 * sc2,
                            col == 0xFFF9A825 ? 0xFFFDD835 : 0xFF66BB6A);
                }
                // scarecrow
                float scX = LW * 0.84f, scY = LH * 0.74f;
                line(c, scX, scY, scX, scY - 150, 0xFF6D4C41, 9);
                line(c, scX - 62, scY - 116, scX + 62, scY - 124, 0xFF6D4C41, 8);
                Path shirt = new Path(); shirt.moveTo(scX - 40, scY - 84); shirt.lineTo(scX + 40, scY - 84);
                shirt.lineTo(scX + 30, scY - 138); shirt.lineTo(scX - 30, scY - 138); shirt.close();
                c.drawPath(shirt, fill(0xFFE53935)); c.drawPath(shirt, stroke(OUT, 3));
                circ(c, scX, scY - 162, 26, 0xFFF6D365);
                oval(c, scX - 44, scY - 186, scX + 44, scY - 164, 0xFFF2D38A);
                circ(c, scX - 9, scY - 166, 3.4f, 0xFF37474F); circ(c, scX + 9, scY - 166, 3.4f, 0xFF37474F);
                c.drawArc(scX - 12, scY - 164, scX + 12, scY - 146, 15, 150, false, stroke(0xFF37474F, 3.5f));
                bird(c, scX - 58, scY - 142, 0.55f, t);
                break;
            }
            case 15: { // ---- রাস্তা road ----
                gradRect(c, 0, 0, LW, HZ + 40, 0xFF64B5F6, 0xFFE1F5FE);
                sunGlow(c, LW * 0.86f, 108, 46, t);
                cloud(c, LW * 0.05f, 86, 0.95f, t); cloud(c, LW * 0.46f, 56, 0.75f, t);
                oval(c, -LW * 0.15f, HZ - 110, LW * 0.55f, HZ + 50, 0xFFA5D6A7);
                oval(c, LW * 0.45f, HZ - 130, LW * 1.15f, HZ + 50, 0xFF81C784);
                treeline(c, HZ + 6, t, 0xFF558B2F);
                house(c, LW * (land ? 0.04f : 0.03f), HZ + LH * 0.09f, land ? 200 : 175, 0xFFFFF8E1, 0xFFAD1457);
                house(c, LW - LW * 0.04f - (land ? 185 : 165), HZ + LH * 0.08f, land ? 185 : 165, 0xFFE3F2FD, 0xFF1565C0);
                tree(c, LW * 0.30f, HZ + LH * 0.10f, 0.95f, t);
                tree(c, LW * 0.70f, HZ + LH * 0.10f, 0.95f, t);
                // grass verges + perspective road to horizon
                gradRect(c, 0, HZ + LH * 0.08f, LW, LH, 0xFF66BB6A, 0xFF2E7D32);
                Path road = new Path();
                road.moveTo(LW * 0.42f, HZ + LH * 0.10f); road.lineTo(LW * 0.58f, HZ + LH * 0.10f);
                road.lineTo(LW * 0.94f, LH); road.lineTo(LW * 0.06f, LH); road.close();
                c.drawPath(road, fill(0xFF455A64)); c.drawPath(road, stroke(0xFFECEFF1, 5));
                for (int i = 0; i < 7; i++) { // centre dashes coming toward viewer
                    float ph = ((i / 7f + t * 0.14f) % 1f);
                    float y = HZ + LH * 0.12f + ph * ph * (LH - HZ - LH * 0.14f);
                    float w2 = 6 + ph * 26, h2 = 10 + ph * 54;
                    gradRound(c, LW / 2 - w2 / 2, y, LW / 2 + w2 / 2, y + h2, 6, 0xFFFFF59D, 0xFFFFD54F);
                }
                // rickshaw passing (animated)
                float rkX = ((t * 90) % (LW + 420)) - 300, rkY = LH * 0.76f;
                circ(c, rkX + 30, rkY + 66, 30, 0xFF263238); circ(c, rkX + 30, rkY + 66, 12, 0xFFB0BEC5);
                circ(c, rkX + 150, rkY + 66, 30, 0xFF263238); circ(c, rkX + 150, rkY + 66, 12, 0xFFB0BEC5);
                circ(c, rkX + 205, rkY + 66, 26, 0xFF263238);
                gradRound(c, rkX + 66, rkY - 6, rkX + 196, rkY + 52, 14, 0xFFE53935, 0xFFB71C1C);
                c.drawArc(rkX + 62, rkY - 96, rkX + 200, rkY + 6, 180, 180, true, fill(0xFF26A69A));
                c.drawArc(rkX + 62, rkY - 96, rkX + 200, rkY + 6, 180, 180, false, stroke(OUT, 3));
                for (int i = 0; i < 5; i++) circ(c, rkX + 84 + i * 24, rkY - 58 - (i % 2) * 14, 8,
                        new int[]{0xFFFFD54F, 0xFFF48FB1, 0xFFFFFFFF}[i % 3]);
                circ(c, rkX + 128, rkY - 34, 16, 0xFFD99A6C); // passenger
                line(c, rkX + 196, rkY + 30, rkX + 226, rkY + 6, 0xFF37474F, 8);
                circ(c, rkX + 42, rkY - 30, 15, 0xFFC98552); // puller
                Path pb = new Path(); pb.moveTo(rkX + 24, rkY + 44); pb.lineTo(rkX + 30, rkY - 14);
                pb.lineTo(rkX + 56, rkY - 14); pb.lineTo(rkX + 62, rkY + 44); pb.close();
                c.drawPath(pb, fill(0xFFFB8C00)); c.drawPath(pb, stroke(OUT, 3));
                float legPh = (float) Math.sin(t * 7) * 18;
                line(c, rkX + 38, rkY + 44, rkX + 30 + legPh, rkY + 84, 0xFF6A1B9A, 13);
                line(c, rkX + 52, rkY + 44, rkX + 60 - legPh, rkY + 84, 0xFF6A1B9A, 13);
                // signpost + lamp
                float sgX = LW * 0.10f, sgY = LH * 0.72f;
                line(c, sgX, sgY + 90, sgX, sgY - 70, 0xFF6D4C41, 10);
                gradRound(c, sgX - 8, sgY - 104, sgX + 118, sgY - 64, 10, 0xFF2E7D32, 0xFF1B5E20);
                tri(c, sgX + 118, sgY - 104, sgX + 146, sgY - 84, sgX + 118, sgY - 64, 0xFF2E7D32);
                gradRound(c, sgX - 104, sgY - 56, sgX + 8, sgY - 18, 10, 0xFF1565C0, 0xFF0D47A1);
                tri(c, sgX - 104, sgY - 56, sgX - 132, sgY - 37, sgX - 104, sgY - 18, 0xFF1565C0);
                grassAndFlowers(c, LH * 0.86f, t);
                break;
            }
            case 16: { // ---- স্কুল school ----
                gradRect(c, 0, 0, LW, HZ + 40, 0xFF4FC3F7, 0xFFE1F5FE);
                sunGlow(c, 112, 112, 46, t);
                cloud(c, LW * 0.46f, 72, 0.9f, t); cloud(c, LW * 0.78f, 140, 0.7f, t);
                bird(c, LW * 0.34f, 196, 0.85f, t);
                oval(c, -LW * 0.15f, HZ - 100, LW * 0.55f, HZ + 50, 0xFFA5D6A7);
                oval(c, LW * 0.45f, HZ - 120, LW * 1.15f, HZ + 50, 0xFF81C784);
                // school building
                float sbX = LW * 0.14f, sbW = LW * 0.72f, sbTop = HZ - LH * 0.20f, sbBot = HZ + LH * 0.16f;
                gradRect(c, sbX, sbTop, sbX + sbW, sbBot, 0xFFFFF3E0, 0xFFFFE0B2);
                c.drawRect(sbX, sbTop, sbX + sbW, sbBot, stroke(OUT, 3.2f));
                Path srf = new Path();
                srf.moveTo(sbX - 26, sbTop); srf.lineTo(sbX + sbW / 2, sbTop - LH * 0.11f);
                srf.lineTo(sbX + sbW + 26, sbTop); srf.close();
                c.drawPath(srf, fill(0xFFC62828)); c.drawPath(srf, stroke(OUT, 3.2f));
                for (int i = 1; i < 4; i++) {
                    float yy = sbTop - LH * 0.11f * i / 4f, inset = 26 + sbW / 2 * i / 4f;
                    line(c, sbX - 26 + inset, yy, sbX + sbW + 26 - inset, yy, 0xFF8E1414, 3);
                }
                // sign board
                gradRound(c, LW * 0.32f, sbTop + 18, LW * 0.68f, sbTop + 74, 12, 0xFF1565C0, 0xFF0D47A1);
                tp.setTypeface(fontBold != null ? fontBold : Typeface.DEFAULT_BOLD);
                tp.setTextSize(34); tp.setTextAlign(Paint.Align.CENTER); tp.setColor(0xFFFFFFFF);
                c.drawText("স্কুল", LW / 2, sbTop + 58, tp);
                // windows + door + clock
                for (int i = 0; i < 4; i++) {
                    float wx2 = sbX + sbW * (0.07f + i * 0.24f);
                    if (i == 1 || i == 2) continue;
                    gradRect(c, wx2, sbTop + 100, wx2 + sbW * 0.15f, sbTop + 196, 0xFFB3E5FC, 0xFF4FC3F7);
                    c.drawRect(wx2, sbTop + 100, wx2 + sbW * 0.15f, sbTop + 196, stroke(0xFF6D4C41, 5));
                    line(c, wx2 + sbW * 0.075f, sbTop + 100, wx2 + sbW * 0.075f, sbTop + 196, 0xFF6D4C41, 4);
                }
                gradRound(c, LW * 0.445f, sbBot - 150, LW * 0.555f, sbBot, 10, 0xFF795548, 0xFF4E342E);
                circ(c, LW * 0.535f, sbBot - 76, 6, 0xFFFFD54F);
                circ(c, LW / 2, sbTop + 128, 30, 0xFFFFFFFF);
                c.drawCircle(LW / 2, sbTop + 128, 30, stroke(0xFF5D4037, 6));
                line(c, LW / 2, sbTop + 128, LW / 2, sbTop + 108, 0xFF263238, 5);
                line(c, LW / 2, sbTop + 128, LW / 2 + 17, sbTop + 138, 0xFF263238, 4);
                // flag waving (green + red disc)
                float flX = LW * 0.88f, flTop = HZ - LH * 0.30f, flBot = HZ + LH * 0.20f;
                line(c, flX, flBot, flX, flTop, 0xFF78909C, 7);
                Path flag = new Path();
                float wv = (float) Math.sin(t * 4) * 10;
                flag.moveTo(flX, flTop + 6);
                flag.quadTo(flX + 56, flTop - 6 + wv, flX + 112, flTop + 12 + wv);
                flag.lineTo(flX + 112, flTop + 76 + wv);
                flag.quadTo(flX + 56, flTop + 58 + wv, flX, flTop + 70);
                flag.close(); c.drawPath(flag, fill(0xFF006A4E)); c.drawPath(flag, stroke(OUT, 3));
                circ(c, flX + 50, flTop + 38 + wv * 0.7f, 19, 0xFFF42A41);
                // playground: swing animated + slide
                gradRect(c, 0, sbBot, LW, LH, 0xFF7CB342, 0xFF33691E);
                float swX = LW * 0.16f, swTop = LH * 0.70f, swBot = LH * 0.88f;
                line(c, swX - 66, swBot, swX - 40, swTop, 0xFF546E7A, 8);
                line(c, swX + 66, swBot, swX + 40, swTop, 0xFF546E7A, 8);
                line(c, swX - 52, swTop, swX + 52, swTop, 0xFF546E7A, 8);
                float swingA = (float) Math.sin(t * 2.2) * 0.42f;
                float seatX = swX + (float) Math.sin(swingA) * 108;
                float seatY = swTop + (float) Math.cos(swingA) * 108;
                line(c, swX - 34, swTop, seatX - 30, seatY, 0xFF37474F, 4);
                line(c, swX + 34, swTop, seatX + 30, seatY, 0xFF37474F, 4);
                gradRound(c, seatX - 40, seatY, seatX + 40, seatY + 14, 6, 0xFFE53935, 0xFFB71C1C);
                // slide right
                float slX = LW * 0.84f, slTop = LH * 0.72f, slBot = LH * 0.88f;
                line(c, slX + 44, slBot, slX + 44, slTop, 0xFF546E7A, 8);
                for (int i = 0; i < 4; i++) line(c, slX + 22, slTop + 24 + i * 34, slX + 66, slTop + 24 + i * 34, 0xFF78909C, 6);
                Path slide = new Path();
                slide.moveTo(slX + 48, slTop); slide.quadTo(slX - 30, slTop + 66, slX - 96, slBot - 16);
                slide.lineTo(slX - 96, slBot); slide.quadTo(slX - 16, slTop + 92, slX + 48, slTop + 30);
                slide.close(); c.drawPath(slide, fill(0xFFFFB300)); c.drawPath(slide, stroke(OUT, 3));
                tree(c, LW * 0.05f, sbBot + 26, 0.9f, t);
                grassAndFlowers(c, LH * 0.86f, t);
                break;
            }
            case 17: { // ---- মসজিদ mosque courtyard ----
                gradRect(c, 0, 0, LW, HZ + 50, 0xFF81D4FA, 0xFFE8F6F0);
                sunGlow(c, LW * 0.14f, 110, 46, t);
                cloud(c, LW * 0.48f, 78, 0.9f, t); cloud(c, LW * 0.80f, 150, 0.7f, t);
                bird(c, LW * 0.36f, 200, 0.85f, t); bird(c, LW * 0.62f, 240, 0.65f, t);
                oval(c, -LW * 0.15f, HZ - 90, LW * 0.55f, HZ + 60, 0xFFB9DDB5);
                oval(c, LW * 0.45f, HZ - 110, LW * 1.15f, HZ + 60, 0xFF9CCC9C);
                // mosque building (white + green dome)
                float cxm = LW * 0.5f, baseY = HZ + LH * 0.17f, mw2 = LW * 0.56f;
                gradRect(c, cxm - mw2 / 2, baseY - LH * 0.19f, cxm + mw2 / 2, baseY, 0xFFFFFFFF, 0xFFE0E7DE);
                c.drawRect(cxm - mw2 / 2, baseY - LH * 0.19f, cxm + mw2 / 2, baseY, stroke(OUT, 3.2f));
                rect(c, cxm - mw2 / 2, baseY - LH * 0.19f, cxm + mw2 / 2, baseY - LH * 0.19f + 16, 0xFF00897B);
                for (int i = -2; i <= 2; i++) {
                    float ax = cxm + i * mw2 * 0.19f;
                    Path arch = new Path();
                    arch.moveTo(ax - 27, baseY); arch.lineTo(ax - 27, baseY - LH * 0.10f);
                    arch.quadTo(ax, baseY - LH * 0.165f, ax + 27, baseY - LH * 0.10f);
                    arch.lineTo(ax + 27, baseY); arch.close();
                    c.drawPath(arch, fill(i == 0 ? 0xFF4E342E : 0xFFB2DFDB));
                    c.drawPath(arch, stroke(0xFF00897B, 4));
                }
                Path dome = new Path();
                dome.moveTo(cxm - mw2 * 0.30f, baseY - LH * 0.19f);
                dome.quadTo(cxm - mw2 * 0.30f, baseY - LH * 0.37f, cxm, baseY - LH * 0.41f);
                dome.quadTo(cxm + mw2 * 0.30f, baseY - LH * 0.37f, cxm + mw2 * 0.30f, baseY - LH * 0.19f);
                dome.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(cxm - mw2 * 0.3f, 0, cxm + mw2 * 0.3f, 0,
                        0xFF26A69A, 0xFF00695C, Shader.TileMode.CLAMP));
                c.drawPath(dome, p); p.setShader(null); c.drawPath(dome, stroke(OUT, 3.2f));
                line(c, cxm, baseY - LH * 0.41f, cxm, baseY - LH * 0.465f, 0xFFFFB300, 6);
                // crescent
                circ(c, cxm, baseY - LH * 0.485f, 15, 0xFFFFB300);
                circ(c, cxm + 8, baseY - LH * 0.492f, 13, 0xFF9AD1EA);
                for (int k = -1; k <= 1; k += 2) { // minarets
                    float mnx = cxm + k * mw2 * 0.64f;
                    gradRect(c, mnx - 21, baseY - LH * 0.40f, mnx + 21, baseY, 0xFFFFFFFF, 0xFFDDE8DC);
                    c.drawRect(mnx - 21, baseY - LH * 0.40f, mnx + 21, baseY, stroke(OUT, 3));
                    rect(c, mnx - 32, baseY - LH * 0.32f, mnx + 32, baseY - LH * 0.30f, 0xFF00897B);
                    rect(c, mnx - 30, baseY - LH * 0.20f, mnx + 30, baseY - LH * 0.185f, 0xFF00897B);
                    Path cap = new Path();
                    cap.moveTo(mnx - 27, baseY - LH * 0.40f);
                    cap.quadTo(mnx, baseY - LH * 0.52f, mnx + 27, baseY - LH * 0.40f);
                    cap.close(); c.drawPath(cap, fill(0xFF00897B)); c.drawPath(cap, stroke(OUT, 3));
                    circ(c, mnx, baseY - LH * 0.53f, 7, 0xFFFFB300);
                    oval(c, mnx - 9, baseY - LH * 0.27f, mnx + 9, baseY - LH * 0.215f, 0xFF00695C);
                }
                // courtyard tiles + ablution fountain animated
                gradRect(c, 0, baseY, LW, LH, 0xFFE8E3D5, 0xFFB8AE97);
                for (int i = 0; i < 6; i++) line(c, 0, baseY + (LH - baseY) * i / 6f, LW, baseY + (LH - baseY) * i / 6f, 0x558D8570, 3.5f);
                for (int i = -5; i <= 5; i++)
                    line(c, LW / 2 + i * LW * 0.08f, baseY, LW / 2 + i * LW * 0.17f, LH, 0x448D8570, 3.5f);
                float fnX = LW * 0.13f, fnY = LH * 0.82f;
                oval(c, fnX - 66, fnY - 18, fnX + 66, fnY + 26, 0xFF4FC3F7);
                c.drawOval(fnX - 66, fnY - 18, fnX + 66, fnY + 26, stroke(0xFF00897B, 6));
                rect(c, fnX - 9, fnY - 74, fnX + 9, fnY - 8, 0xFFB0BEC5);
                oval(c, fnX - 34, fnY - 96, fnX + 34, fnY - 66, 0xFFECEFF1);
                for (int i = 0; i < 10; i++) { // water jets falling
                    float jx = fnX - 30 + i * 7;
                    float jy = fnY - 88 + ((i * 37 + (int) (t * 260)) % 74);
                    circ(c, jx + (i - 5) * 3.2f, jy, 3.6f, 0xCC81D4FA);
                }
                float rp2 = (t * 0.8f) % 1f;
                c.drawOval(fnX - 14 - rp2 * 44, fnY - 4 - rp2 * 10, fnX + 14 + rp2 * 44, fnY + 6 + rp2 * 10,
                        stroke(0xCCFFFFFF, 3));
                // date palms
                for (int k = 0; k < 2; k++) {
                    float px2 = k == 0 ? LW * 0.90f : LW * 0.06f, py2 = baseY + LH * 0.16f;
                    if (k == 1) continue;
                    c.drawArc(px2 - 70, py2 - LH * 0.26f, px2 + 50, py2, 270, 62, false, stroke(0xFF8D6E63, 15));
                    for (int i = 0; i < 7; i++) {
                        double an = Math.PI * (0.02 + i * 0.16);
                        line(c, px2 - 34, py2 - LH * 0.255f,
                                px2 - 34 + (float) Math.cos(an) * 100,
                                py2 - LH * 0.255f - (float) Math.sin(an) * 60 + 32, 0xFF2E7D32, 9);
                    }
                    for (int i = 0; i < 6; i++) circ(c, px2 - 44 + (i % 3) * 14, py2 - LH * 0.235f + (i / 3) * 16, 7, 0xFFFF9800);
                }
                tree(c, LW * 0.06f, baseY + LH * 0.14f, 0.85f, t);
                break;
            }
            case 18: { // ---- হাট village haat ----
                gradRect(c, 0, 0, LW, HZ + 50, 0xFFFFCC80, 0xFFFFF3E0);
                sunGlow(c, 108, 108, 44, t);
                cloud(c, LW * 0.52f, 70, 0.9f, t);
                oval(c, -LW * 0.15f, HZ - 100, LW * 0.55f, HZ + 50, 0xFFA5D6A7);
                oval(c, LW * 0.45f, HZ - 120, LW * 1.15f, HZ + 50, 0xFF81C784);
                treeline(c, HZ + 2, t, 0xFF558B2F);
                tree(c, LW * 0.50f, HZ + LH * 0.10f, 1.25f, t);
                tree(c, LW * 0.06f, HZ + LH * 0.12f, 0.95f, t);
                tree(c, LW * 0.94f, HZ + LH * 0.12f, 0.95f, t);
                // bunting
                for (int str = 0; str < 2; str++) {
                    float y0 = HZ - LH * 0.04f + str * 52;
                    for (int i = 0; i < 15; i++) {
                        float fx = 10 + i * (LW - 20) / 15f;
                        float fy = y0 + (float) Math.sin(i / 14f * Math.PI) * 30
                                + (float) Math.sin(i * 0.9 + t * 2) * 4;
                        tri(c, fx, fy, fx + 34, fy + 3, fx + 17, fy + 38,
                                new int[]{0xFFE53935, 0xFFFBC02D, 0xFF43A047, 0xFF1E88E5}[i % 4]);
                    }
                }
                // open stalls with big umbrellas
                gradRect(c, 0, HZ + LH * 0.14f, LW, LH, 0xFFD7C49A, 0xFFA98A5B);
                int ns2 = land ? 4 : 3;
                float stTop = HZ + LH * 0.16f, stBot = LH * 0.74f;
                for (int i = 0; i < ns2; i++) {
                    float sw2 = LW / ns2, x = i * sw2 + 12, w2 = sw2 - 24;
                    int umb = new int[]{0xFFD32F2F, 0xFF1565C0, 0xFF2E7D32, 0xFFEF6C00}[i % 4];
                    line(c, x + w2 / 2, stBot, x + w2 / 2, stTop - 30, 0xFF5D4037, 8);
                    for (int k = 0; k < 6; k++)
                        tri(c, x + k * w2 / 6, stTop + 34, x + w2 / 2, stTop - 56, x + (k + 1) * w2 / 6, stTop + 34,
                                k % 2 == 0 ? umb : 0xFFFFFFFF);
                    for (int k = 0; k < 6; k++)
                        circ(c, x + w2 / 12 + k * w2 / 6, stTop + 38, w2 / 14, k % 2 == 0 ? shade(umb, 0.85f) : 0xFFF5F5F5);
                    // mat + produce piles on ground
                    oval(c, x + 4, stBot - 44, x + w2 - 4, stBot + 26, 0xFFF2D38A);
                    c.drawOval(x + 4, stBot - 44, x + w2 - 4, stBot + 26, stroke(0xFFB08968, 3.5f));
                    for (int bsk = 0; bsk < 3; bsk++) {
                        float px2 = x + w2 * (0.22f + bsk * 0.28f), py2 = stBot - 26;
                        tri(c, px2 - 30, py2, px2 + 30, py2, px2 + 19, py2 + 30, 0xFF8D6E63);
                        tri(c, px2 - 30, py2, px2 + 30, py2, px2 - 19, py2 + 30, 0xFFA1887F);
                        int pc = new int[]{0xFFFF9800, 0xFFE53935, 0xFF7CB342, 0xFFFDD835}[(bsk + i) % 4];
                        for (int j = 0; j < 7; j++) {
                            float fx2 = px2 - 22 + (j % 4) * 15, fy2 = py2 - 12 - (j / 4) * 18;
                            circ(c, fx2, fy2, 12, pc); circ(c, fx2 - 4, fy2 - 4, 3.6f, 0x66FFFFFF);
                        }
                    }
                    // hanging scale
                    float scx = x + w2 * 0.82f, scy = stTop + 66 + (float) Math.sin(t * 2.4 + i * 2) * 4;
                    line(c, scx, stTop + 34, scx, scy, 0xFF4E342E, 3.5f);
                    line(c, scx - 30, scy, scx + 30, scy, 0xFF6D4C41, 5);
                    c.drawArc(scx - 52, scy + 16, scx - 8, scy + 44, 0, 180, true, fill(0xFFB0BEC5));
                    c.drawArc(scx + 8, scy + 16, scx + 52, scy + 44, 0, 180, true, fill(0xFFB0BEC5));
                    circ(c, scx - 30, scy + 14, 9, 0xFFFF9800); circ(c, scx - 18, scy + 16, 8, 0xFFE53935);
                }
                // sacks foreground
                for (int k = 0; k < 3; k++) {
                    float sx2 = LW * (0.10f + k * 0.40f), sy2 = LH * 0.90f;
                    oval(c, sx2 - 44, sy2 - 62, sx2 + 44, sy2 + 22, 0xFFD7B98A);
                    c.drawOval(sx2 - 44, sy2 - 62, sx2 + 44, sy2 + 22, stroke(0xFFA98A5B, 4));
                    oval(c, sx2 - 30, sy2 - 70, sx2 + 30, sy2 - 44, 0xFFF6D365);
                }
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

    // ---------- characters (v1.3 clean cute 2D cartoon style) ----------
    // Original drawing in the reference style Sifat sent: proportional slim
    // body, big oval eyes, thick brows, small nose/smile, flat colours and a
    // THIN clean outline. No gradients, no boxy torso, no ringed eyes.
    private static final int COUT = 0xFF26201C; // thin character outline
    private void cf(Canvas c, Path pa, int col) {
        c.drawPath(pa, fill(col)); c.drawPath(pa, stroke(COUT, 3f));
    }
    private void co(Canvas c, float l, float t, float r, float b, int col) {
        c.drawOval(l, t, r, b, fill(col)); c.drawOval(l, t, r, b, stroke(COUT, 3f));
    }
    private void coN(Canvas c, float l, float t, float r, float b, int col) {
        c.drawOval(l, t, r, b, fill(col));
    }
    private void cc(Canvas c, float x, float y, float r, int col) {
        c.drawCircle(x, y, r, fill(col)); c.drawCircle(x, y, r, stroke(COUT, 2.8f));
    }
    /** Tapered limb (arm/leg) as a smooth polygon, not a thick stick line. */
    private void limb(Canvas c, float x1, float y1, float x2, float y2,
                      float w1, float w2, int col) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.max(1, Math.hypot(dx, dy));
        float nx = -dy / len, ny = dx / len;
        Path pa = new Path();
        pa.moveTo(x1 + nx * w1 / 2, y1 + ny * w1 / 2);
        pa.quadTo((x1 + x2) / 2 + nx * (w1 + w2) / 4, (y1 + y2) / 2 + ny * (w1 + w2) / 4,
                x2 + nx * w2 / 2, y2 + ny * w2 / 2);
        pa.quadTo(x2 + dx / len * w2 * 0.45f, y2 + dy / len * w2 * 0.45f,
                x2 - nx * w2 / 2, y2 - ny * w2 / 2);
        pa.quadTo((x1 + x2) / 2 - nx * (w1 + w2) / 4, (y1 + y2) / 2 - ny * (w1 + w2) / 4,
                x1 - nx * w1 / 2, y1 - ny * w1 / 2);
        pa.close();
        cf(c, pa, col);
    }
    private void hand(Canvas c, float x, float y, float dir, int skin) {
        co(c, x - 11, y - 6, x + 11, y + 20, skin);
        for (int i = 0; i < 3; i++)
            c.drawLine(x - 6 + i * 6, y + 12, x - 7 + i * 7 + dir * 2, y + 22,
                    stroke(COUT, 2.2f));
    }
    private void shoe(Canvas c, float cx, int col) {
        Path pa = new Path();
        pa.moveTo(cx - 24, -2); pa.lineTo(cx - 24, -16);
        pa.quadTo(cx - 22, -26, cx - 4, -25);
        pa.quadTo(cx + 24, -22, cx + 27, -12);
        pa.quadTo(cx + 28, -2, cx + 18, -1);
        pa.close(); cf(c, pa, col);
        c.drawLine(cx - 24, -6, cx + 26, -6, stroke(0x55000000, 2.5f));
    }
    private Path torsoPath(float top, float bot, float shW, float waW) {
        Path pa = new Path();
        pa.moveTo(-shW, top + 22);
        pa.quadTo(-shW, top, -shW * 0.55f, top - 3);
        pa.quadTo(0, top - 9, shW * 0.55f, top - 3);
        pa.quadTo(shW, top, shW, top + 22);
        pa.quadTo(waW + 4, (top + bot) / 2, waW, bot);
        pa.quadTo(0, bot + 7, -waW, bot);
        pa.quadTo(-waW - 4, (top + bot) / 2, -shW, top + 22);
        pa.close(); return pa;
    }
    private void pantsLegs(Canvas c, int col, float top, float bot) {
        for (int k = 0; k < 2; k++) {
            float dir = k == 0 ? -1 : 1;
            Path pa = new Path();
            pa.moveTo(dir * 4, top); pa.lineTo(dir * 46, top);
            pa.quadTo(dir * 44, (top + bot) / 2, dir * 40, bot);
            pa.lineTo(dir * 10, bot);
            pa.quadTo(dir * 7, (top + bot) / 2, dir * 4, top);
            pa.close(); cf(c, pa, col);
            c.drawLine(dir * 25, top + 26, dir * 25, bot - 8, stroke(0x33000000, 2.5f));
            c.drawArc(dir > 0 ? 16 : -44, top + 4, dir > 0 ? 44 : -16, top + 38,
                    dir > 0 ? 20 : 70, 90, false, stroke(0x66000000, 2.5f)); // pocket
        }
        c.drawLine(0, top + 2, 0, top + 30, stroke(0x66000000, 2.5f));
    }

    private void drawCharacter(Canvas c, float cx, float ground, float sc,
                               Model.CharType type, float mouth, float bob,
                               int look, boolean speaking, float t,
                               int age, boolean giving, int giveDir, String giveItem,
                               String gesture, int gestureDir, String holdItem) {
        boolean child = age < 13, adult = age >= 20, mature = age >= 55, old = age >= 65;
        boolean female = type == Model.CharType.RIYA || type == Model.CharType.MA;
        coN(c, cx - 78 * sc, ground - 12 * sc, cx + 78 * sc, ground + 10 * sc, 0x2A000000);
        c.save(); c.translate(cx, ground - bob); c.scale(sc, sc);
        if (old) c.rotate(1.6f, 0, 0);
        int skin = type == Model.CharType.KRISHAK ? 0xFFF0BE96 : 0xFFF8CFA3;
        int skinD = shade(skin, 0.90f);
        int top, topD, bottom;
        switch (type) {
            case RIYA: top = 0xFFF27CA7; topD = 0xFFD94F83; bottom = 0xFFE75D90; break;
            case DADU: top = 0xFFFFF6E8; topD = 0xFFE8DCC8; bottom = 0xFFF3EDE2; break;
            case MA: top = 0xFFB03A6B; topD = 0xFF7E2A72; bottom = 0xFF8E2A7E; break;
            case KRISHAK: top = 0xFF58B368; topD = 0xFF3E9450; bottom = 0xFF7FA65A; break;
            case DAKTAR: top = 0xFFFFFFFF; topD = 0xFFE3E8EC; bottom = 0xFF39424E; break;
            default: top = 0xFF3049C9; topD = 0xFF24379E; bottom = 0xFF2B3A8F; // Rafi blue tee + pants
        }
        float swing = speaking ? (float) Math.sin(t * 5) * 7 : (float) Math.sin(t * 1.8) * 3;
        float breathe = (float) Math.sin(t * 2.2) * 1.6f;
        float shY = -318 + breathe;

        // long back hair behind shoulders (girls)
        if (female) {
            Path bh = new Path();
            bh.moveTo(-62, -448); bh.quadTo(-80, -330, -72, -238);
            bh.quadTo(-40, -222, -34, -300); bh.lineTo(-34, -430); bh.close();
            cf(c, bh, 0xFF211510);
            Path bh2 = new Path();
            bh2.moveTo(62, -448); bh2.quadTo(80, -330, 72, -238);
            bh2.quadTo(40, -222, 34, -300); bh2.lineTo(34, -430); bh2.close();
            cf(c, bh2, 0xFF211510);
        }

        // ----- legs / lower body -----
        switch (type) {
            case RIYA: {
                limb(c, -24, -150, -26, -20, 30, 22, skin);
                limb(c, 24, -150, 26, -20, 30, 22, skin);
                shoe(c, -27, 0xFFD93A3A); shoe(c, 27, 0xFFD93A3A);
                Path sk = new Path(); // flared frock skirt, wavy hem
                sk.moveTo(-42, -238); sk.quadTo(-78, -160, -82, -104);
                sk.quadTo(-62, -88, -42, -102); sk.quadTo(-21, -88, 0, -102);
                sk.quadTo(21, -88, 42, -102); sk.quadTo(62, -88, 82, -104);
                sk.quadTo(78, -160, 42, -238); sk.close();
                cf(c, sk, bottom);
                for (int i = 0; i < 9; i++)
                    coN(c, -54 + (i % 3) * 54 - 6, -196 + (i / 3) * 38, -54 + (i % 3) * 54 + 6,
                            -184 + (i / 3) * 38, 0x55FFFFFF);
                c.drawArc(-82, -122, 82, -78, 18, 144, false, stroke(0xFFFFFFFF, 4));
                break;
            }
            case MA: {
                Path sk = new Path(); // sari skirt to the feet
                sk.moveTo(-44, -242); sk.quadTo(-70, -130, -72, -14);
                sk.lineTo(72, -14); sk.quadTo(70, -130, 44, -242); sk.close();
                cf(c, sk, bottom);
                for (int i = 0; i < 5; i++)
                    c.drawLine(-48 + i * 24, -228, -54 + i * 27, -44, stroke(0x33FFD54F, 4));
                c.drawRect(-72, -42, 72, -16, fill(0xFFF2B33D));
                c.drawLine(-72, -42, 72, -42, stroke(COUT, 2.5f));
                shoe(c, -28, skinD); shoe(c, 28, skinD);
                break;
            }
            case DADU: {
                pantsLegs(c, bottom, -150, -16);
                shoe(c, -27, 0xFF7A4A2B); shoe(c, 27, 0xFF7A4A2B);
                break;
            }
            case KRISHAK: {
                limb(c, -25, -96, -27, -20, 30, 22, skin);
                limb(c, 25, -96, 27, -20, 30, 22, skin);
                shoe(c, -28, 0xFF7A4A2B); shoe(c, 28, 0xFF7A4A2B);
                Path lg = new Path(); // checked lungi wrap
                lg.moveTo(-50, -212); lg.lineTo(50, -212);
                lg.quadTo(56, -140, 52, -82); lg.lineTo(12, -82);
                lg.lineTo(0, -130); lg.lineTo(-12, -82); lg.lineTo(-52, -82);
                lg.quadTo(-56, -140, -50, -212); lg.close();
                cf(c, lg, bottom);
                for (int i = 0; i < 3; i++)
                    c.drawLine(-53, -182 + i * 36, 53, -182 + i * 36, stroke(0x552E5B2E, 5));
                for (int i = 0; i < 4; i++)
                    c.drawLine(-36 + i * 24, -210, -38 + i * 25, -86, stroke(0x552E5B2E, 4));
                c.drawRect(-50, -220, 50, -206, fill(shade(bottom, 0.8f)));
                break;
            }
            default: { // RAFI / DAKTAR long pants
                pantsLegs(c, bottom, -208, -18);
                shoe(c, -27, type == Model.CharType.RAFI ? 0xFF6B2F22 : 0xFF26262B);
                shoe(c, 27, type == Model.CharType.RAFI ? 0xFF6B2F22 : 0xFF26262B);
            }
        }

        // ----- arms: slim, tapered, hands with fingers -----
        float[] hx = new float[2], hy = new float[2], ex = new float[2], ey = new float[2];
        for (int k = 0; k < 2; k++) {
            float dir = k == 0 ? -1 : 1;
            float sw = k == 0 ? swing : -swing;
            ex[k] = dir * 76; ey[k] = -248 + sw * 0.5f;
            hx[k] = dir * 84; hy[k] = -176 + sw;
            if (speaking && !giving) gestureArm(gesture, gestureDir, k, dir, t, ex, ey, hx, hy);
            if (giving && dir == giveDir) { ex[k] = dir * 96; ey[k] = -278; hx[k] = dir * 140; hy[k] = -266 + (float) Math.sin(t * 3) * 3; }
            limb(c, dir * 50, shY + 8, ex[k], ey[k], 30, 24, skin);
            limb(c, ex[k], ey[k], hx[k], hy[k], 23, 18, skin);
        }

        // ----- torso -----
        float tTop = -330 + breathe;
        float tBot = type == Model.CharType.DADU ? -128
                : type == Model.CharType.DAKTAR ? -142
                : type == Model.CharType.RIYA || type == Model.CharType.MA ? -232 : -204;
        cf(c, torsoPath(tTop, tBot, 60, type == Model.CharType.DADU || type == Model.CharType.DAKTAR ? 54 : 50), top);
        // short sleeves over upper arms (long sleeves for panjabi/coat)
        boolean longSleeve = type == Model.CharType.DADU || type == Model.CharType.DAKTAR;
        for (int k = 0; k < 2; k++) {
            float dir = k == 0 ? -1 : 1;
            float sx = dir * 50, sy = shY + 8;
            float mx = longSleeve ? hx[k] : sx + (ex[k] - sx) * 0.62f;
            float my = longSleeve ? hy[k] - 14 : sy + (ey[k] - sy) * 0.62f;
            limb(c, sx, sy, mx, my, 38, longSleeve ? 24 : 32, top);
            if (!longSleeve) // sleeve hem band
                c.drawLine(mx - 15, my + 2, mx + 15, my - 4, stroke(topD, 5));
            hand(c, hx[k], hy[k], dir, skin);
            if (female) { // bangles at wrist
                cc(c, hx[k], hy[k] - 8, 11, 0xFFF2B33D);
                coN(c, hx[k] - 7, hy[k] - 15, hx[k] + 7, hy[k] - 1, skin);
            }
        }
        if (type == Model.CharType.DADU && !speaking) { // walking stick (hands free to gesture)
            c.drawLine(-92, -196 + swing, -104, -6, stroke(0xFF7A4A2B, 7));
            c.drawArc(-112, -224 + swing, -74, -186 + swing, 90, 180, false, stroke(0xFF7A4A2B, 7));
        }
        if (giving) drawGiveItem(c, giveDir * 140, -258 + (float) Math.sin(t * 3) * 3, giveItem, giveDir);
        if (speaking && !holdItem.isEmpty()) {
            int hk = gestureDir > 0 ? 1 : 0;
            drawHeldItem(c, hx[hk], hy[hk] + 8, holdItem, gestureDir, t);
        }

        // outfit details
        switch (type) {
            case RAFI: { // crew-neck tee + black belt
                c.drawArc(-24, tTop - 16, 24, tTop + 22, 15, 150, false, stroke(topD, 9));
                c.drawRect(-50, -208, 50, -192, fill(0xFF1C1C22));
                c.drawRect(-11, -206, 11, -194, fill(0xFFD8D8DE));
                c.drawRect(-6, -204, 6, -196, fill(0xFF1C1C22));
                break;
            }
            case RIYA: {
                c.drawArc(-22, tTop - 14, 22, tTop + 20, 15, 150, false, stroke(0xFFFFFFFF, 8));
                c.drawRect(-46, -246, 46, -230, fill(0xFFFFFFFF));
                Path bow = new Path();
                bow.moveTo(0, -238); bow.lineTo(-30, -254); bow.lineTo(-27, -222); bow.close();
                cf(c, bow, 0xFFF2C94C);
                Path bow2 = new Path();
                bow2.moveTo(0, -238); bow2.lineTo(30, -254); bow2.lineTo(27, -222); bow2.close();
                cf(c, bow2, 0xFFF2C94C);
                cc(c, 0, -238, 8, 0xFFF2994A);
                break;
            }
            case DADU: { // panjabi buttons + pocket
                c.drawArc(-20, tTop - 14, 20, tTop + 18, 15, 150, false, stroke(topD, 7));
                c.drawLine(0, tTop + 18, 0, -150, stroke(0xFFC9BBA6, 3));
                for (int i = 0; i < 4; i++) cc(c, 0, tTop + 42 + i * 34, 4, 0xFF9A7B5A);
                c.drawRoundRect(18, tTop + 58, 44, tTop + 92, 5, 5, fill(0xFFFFFBF2));
                c.drawRoundRect(18, tTop + 58, 44, tTop + 92, 5, 5, stroke(0xFFC9BBA6, 2.5f));
                break;
            }
            case MA: { // sari drape, gold edge, necklace
                Path dr = new Path();
                dr.moveTo(-58, tTop + 16); dr.lineTo(34, tTop - 2);
                dr.lineTo(-48, -228); dr.lineTo(-58, tTop + 66); dr.close();
                cf(c, dr, 0xFF7E2A72);
                c.drawLine(34, tTop - 2, -48, -228, stroke(0xFFF2B33D, 7));
                c.drawArc(-24, tTop - 12, 24, tTop + 26, 20, 140, false, stroke(0xFFF2B33D, 5));
                cc(c, 0, tTop + 24, 6, 0xFFF2C94C);
                break;
            }
            case KRISHAK: { // collar, buttons, red gamcha
                Path col1 = new Path();
                col1.moveTo(-24, tTop - 2); col1.lineTo(0, tTop + 26); col1.lineTo(-3, tTop - 4); col1.close();
                cf(c, col1, topD);
                Path col2 = new Path();
                col2.moveTo(24, tTop - 2); col2.lineTo(0, tTop + 26); col2.lineTo(3, tTop - 4); col2.close();
                cf(c, col2, topD);
                for (int i = 0; i < 3; i++) cc(c, 0, tTop + 44 + i * 32, 4, 0xFF2E5B2E);
                Path gm = new Path();
                gm.moveTo(20, tTop - 4); gm.lineTo(56, tTop + 18);
                gm.lineTo(46, -176); gm.lineTo(18, -190); gm.close();
                cf(c, gm, 0xFFE05252);
                for (int i = 0; i < 3; i++)
                    c.drawLine(22, tTop + 30 + i * 34, 52, tTop + 44 + i * 34, stroke(0xFFFFFFFF, 4));
                break;
            }
            case DAKTAR: { // open coat, shirt, tie, stethoscope
                Path v = new Path();
                v.moveTo(-24, tTop - 2); v.lineTo(24, tTop - 2); v.lineTo(0, tTop + 88); v.close();
                cf(c, v, 0xFF7FB2E5);
                Path tie = new Path();
                tie.moveTo(-8, tTop + 6); tie.lineTo(8, tTop + 6); tie.lineTo(0, tTop + 74); tie.close();
                cf(c, tie, 0xFFC0392B);
                Path lap1 = new Path();
                lap1.moveTo(-24, tTop - 2); lap1.lineTo(-52, tTop + 28); lap1.lineTo(-15, tTop + 92); lap1.close();
                cf(c, lap1, 0xFFF4F7F9);
                Path lap2 = new Path();
                lap2.moveTo(24, tTop - 2); lap2.lineTo(52, tTop + 28); lap2.lineTo(15, tTop + 92); lap2.close();
                cf(c, lap2, 0xFFEDF1F4);
                c.drawLine(-15, tTop + 92, -18, -150, stroke(0xFFC4CED6, 3));
                c.drawLine(15, tTop + 92, 18, -150, stroke(0xFFC4CED6, 3));
                c.drawRoundRect(-46, -196, -20, -164, 5, 5, fill(0xFFFFFFFF));
                c.drawRoundRect(-46, -196, -20, -164, 5, 5, stroke(0xFFC4CED6, 2.5f));
                c.drawRoundRect(20, -196, 46, -164, 5, 5, fill(0xFFFFFFFF));
                c.drawRoundRect(20, -196, 46, -164, 5, 5, stroke(0xFFC4CED6, 2.5f));
                c.drawArc(-32, tTop - 16, 32, tTop + 58, 15, 150, false, stroke(0xFF2B3238, 6));
                c.drawLine(27, tTop + 46, 34, tTop + 88, stroke(0xFF2B3238, 5));
                cc(c, 35, tTop + 97, 11, 0xFF9AA7B4);
                coN(c, 30, tTop + 90, 37, tTop + 97, 0xFFFFFFFF);
                break;
            }
        }

        // ----- neck + head -----
        c.drawRect(-15, -352, 15, -318, fill(skinD));
        float headTilt = speaking ? (float) Math.sin(t * 3.2) * 2f : (float) Math.sin(t * 1.6) * 1.2f;
        float hs = child ? 1.09f : adult ? 0.97f : 1f; // child: slightly bigger head
        c.save(); c.translate(0, -396); c.rotate(headTilt); c.scale(hs, hs); c.translate(0, 396);
        // ears
        cc(c, -59, -392, 13, skin); cc(c, 59, -392, 13, skin);
        coN(c, -64, -398, -54, -386, skinD); coN(c, 54, -398, 64, -386, skinD);
        if (female) { cc(c, -59, -374, 5, 0xFFF2B33D); cc(c, 59, -374, 5, 0xFFF2B33D); }
        // face: soft oval, narrower chin (reference shape)
        Path face = new Path();
        face.moveTo(-58, -410);
        face.quadTo(-60, -458, 0, -462);
        face.quadTo(60, -458, 58, -410);
        face.quadTo(56, -356, 30, -334);
        face.quadTo(0, -324, -30, -334);
        face.quadTo(-56, -356, -58, -410);
        face.close(); cf(c, face, skin);
        coN(c, -52, -366, -30, -348, 0x26F48FB1); // soft cheeks
        coN(c, 30, -366, 52, -348, 0x26F48FB1);

        // ----- hair / headwear -----
        int hair = 0xFF1B1512;
        switch (type) {
            case RIYA: {
                Path hr = new Path(); // centre-part cap
                hr.moveTo(-60, -404); hr.quadTo(-62, -468, 0, -470);
                hr.quadTo(62, -468, 60, -404); hr.quadTo(34, -436, 0, -432);
                hr.quadTo(-34, -436, -60, -404); hr.close();
                cf(c, hr, hair);
                c.drawLine(0, -468, 0, -434, stroke(0xFF4A352A, 3));
                for (int i = 0; i < 5; i++) // braid over shoulder
                    co(c, 48, -392 + i * 28, 76, -362 + i * 28, i % 2 == 0 ? 0xFF2A1D16 : hair);
                if (child) {
                    for (int k = 0; k < 5; k++) {
                        double a = k * Math.PI * 2 / 5;
                        cc(c, -40 + (float) Math.cos(a) * 10, -440 + (float) Math.sin(a) * 10, 8, 0xFFF7D54D);
                    }
                    cc(c, -40, -440, 6, 0xFFF2994A);
                }
                break;
            }
            case MA: {
                cc(c, 0, -466, 24, hair); // bun
                Path hr = new Path();
                hr.moveTo(-60, -406); hr.quadTo(-62, -466, 0, -468);
                hr.quadTo(62, -466, 60, -406); hr.quadTo(32, -434, 0, -434);
                hr.quadTo(-32, -434, -60, -406); hr.close();
                cf(c, hr, hair);
                cc(c, 0, -414, 7, 0xFFD93A3A); // tip
                break;
            }
            case DADU: {
                co(c, -62, -430, -46, -372, 0xFFF2F2F2); // side hair
                co(c, 46, -430, 62, -372, 0xFFF2F2F2);
                Path cap = new Path(); // white tupi
                cap.moveTo(-56, -424); cap.quadTo(-52, -478, 0, -480);
                cap.quadTo(52, -478, 56, -424); cap.quadTo(0, -410, -56, -424); cap.close();
                cf(c, cap, 0xFFFFFFFF);
                for (int i = 0; i < 6; i++)
                    c.drawLine(-40 + i * 16, -452, -36 + i * 15, -424, stroke(0xFFD8CFC2, 2.5f));
                break;
            }
            case KRISHAK: {
                co(c, -58, -432, 58, -398, hair); // hair under hat
                co(c, -98, -438, 98, -402, 0xFFF2C94C); // straw brim
                Path dome = new Path();
                dome.moveTo(-50, -424); dome.quadTo(-44, -482, 0, -484);
                dome.quadTo(44, -482, 50, -424); dome.quadTo(0, -410, -50, -424); dome.close();
                cf(c, dome, 0xFFF7D774);
                c.drawRect(-51, -434, 51, -420, fill(0xFF3E9450));
                break;
            }
            default: { // RAFI / DAKTAR neat swoop hair (reference style)
                Path hr = new Path();
                hr.moveTo(-60, -402);
                hr.quadTo(-64, -462, -18, -470);
                hr.quadTo(38, -476, 58, -442);
                hr.quadTo(62, -420, 58, -402);
                hr.quadTo(44, -428, 16, -426);
                hr.quadTo(-16, -438, -38, -428);
                hr.quadTo(-54, -420, -60, -402);
                hr.close();
                cf(c, hr, type == Model.CharType.DAKTAR ? 0xFF232B33 : hair);
                c.drawArc(-48, -464, 22, -416, 195, 100, false, stroke(0xFF4A352A, 4));
            }
        }

        // ----- big oval eyes, thick brows (reference style) -----
        float blinkPhase = (t * 0.45f + type.ordinal() * 0.37f) % 1f;
        boolean blink = blinkPhase > 0.965f;
        float px = look * 6;
        for (int k = 0; k < 2; k++) {
            float eyeX = k == 0 ? -27 : 27;
            if (blink) {
                c.drawArc(eyeX - 15, -400, eyeX + 15, -380, 15, 150, false, stroke(COUT, 4.5f));
            } else {
                co(c, eyeX - 17, -412, eyeX + 17, -370, 0xFFFFFFFF);
                cc(c, eyeX + px, -391, 10.5f, 0xFF2A1A10);
                coN(c, eyeX + px - 7, -400, eyeX + px - 1, -394, 0xFFFFFFFF);
                coN(c, eyeX + px + 3, -386, eyeX + px + 7, -382, 0xCCFFFFFF);
                if (female) for (int li = 0; li < 3; li++)
                    c.drawLine(eyeX + (k == 0 ? -14 : 14) + (k == 0 ? li * 3 : -li * 3), -404 - li * 3,
                            eyeX + (k == 0 ? -21 : 21) + (k == 0 ? li * 4 : -li * 4), -410 - li * 3,
                            stroke(COUT, 3.2f));
            }
            // thick curved brow
            int browCol = type == Model.CharType.DADU ? 0xFFF2F2F2 : 0xFF1B1512;
            float by = speaking ? -424 : -420;
            if ("surprised".equals(gesture) || "question".equals(gesture)) by -= 7;
            Path brow = new Path();
            if ("scold".equals(gesture)) { // angry brows slant to centre
                brow.moveTo(eyeX - 17, by - 4);
                brow.lineTo(eyeX + (k == 0 ? 17 : -17), by + 9);
            } else {
                brow.moveTo(eyeX - 17, by + 4);
                brow.quadTo(eyeX, by - 9, eyeX + 17, by + 2);
            }
            c.drawPath(brow, stroke(browCol, 8));
        }
        if (type == Model.CharType.DAKTAR) { // thin glasses
            c.drawCircle(-27, -391, 23, stroke(0xFF2B3238, 3.5f));
            c.drawCircle(27, -391, 23, stroke(0xFF2B3238, 3.5f));
            c.drawLine(-4, -394, 4, -394, stroke(0xFF2B3238, 3.5f));
            c.drawLine(-50, -396, -59, -400, stroke(0xFF2B3238, 3));
            c.drawLine(50, -396, 59, -400, stroke(0xFF2B3238, 3));
        }
        // small nose
        c.drawArc(-6, -374, 8, -356, 300, 110, false, stroke(skinD, 3.5f));
        // ----- mouth: only speaker opens -----
        if (mouth < 0.06f) {
            c.drawArc(-16, -356, 16, -332, 25, 130, false, stroke(0xFF9A4A3A, 4.5f));
        } else {
            float mh = 6 + mouth * 30, mw = 13 + mouth * 12;
            co(c, -mw, -346 - mh / 2, mw, -346 + mh / 2, 0xFF7A2430);
            if (mouth > 0.3f) coN(c, -mw * 0.7f, -346 - mh / 2 + 2, mw * 0.7f, -346 - mh * 0.12f, 0xFFFFFFFF);
            if (mouth > 0.45f) coN(c, -mw * 0.55f, -346 + mh * 0.12f, mw * 0.55f, -346 + mh * 0.44f, 0xFFE57373);
        }
        // beard / moustache (mouth stays visible)
        if (type == Model.CharType.DADU) {
            Path bd = new Path();
            bd.moveTo(-54, -388); bd.quadTo(-56, -318, 0, -300);
            bd.quadTo(56, -318, 54, -388); bd.quadTo(28, -356, 0, -358);
            bd.quadTo(-28, -356, -54, -388); bd.close();
            cf(c, bd, 0xFFF7F7F7);
            for (int i = 0; i < 5; i++)
                c.drawArc(-40 + i * 14, -352, -14 + i * 14, -306, 40, 100, false, stroke(0xFFD5DDE3, 3));
            co(c, -34, -362, 0, -348, 0xFFFFFFFF); // moustache
            co(c, 0, -362, 34, -348, 0xFFF2F2F2);
        } else if (adult && !female) {
            int bc = old ? 0xFFF2F2F2 : mature ? 0xFF8D8D8D : 0xFF241812;
            co(c, -32, -360, 0, -348, bc); co(c, 0, -360, 32, -348, bc);
            if (mature || old)
                c.drawArc(-48, -376, 48, -306, 25, 130, false, stroke(bc, old ? 17 : 11));
        }
        // ----- age marks: grey hair, wrinkles, spectacles -----
        if ((mature || old) && type != Model.CharType.DADU) {
            int grey = old ? 0xCCF2F2F2 : 0x77F2F2F2;
            if (type == Model.CharType.KRISHAK) {
                coN(c, -62, -424, -46, -368, grey); coN(c, 46, -424, 62, -368, grey);
            } else {
                for (int i = 0; i < 5; i++)
                    c.drawArc(-56 + i * 7, -468 + i * 3, 56 - i * 5, -404, 195, 150,
                            false, stroke(grey, old ? 8 : 5));
                if (female) {
                    coN(c, -72, -436, -54, -320, grey); coN(c, 54, -436, 72, -320, grey);
                    if (type == Model.CharType.MA) coN(c, -24, -490, 24, -442, grey);
                }
            }
            int wr = 0x443E2723;
            c.drawLine(-30, -428, 30, -428, stroke(wr, 3));
            c.drawLine(-48, -392, -39, -387, stroke(wr, 2.8f));
            c.drawLine(48, -392, 39, -387, stroke(wr, 2.8f));
            c.drawArc(-32, -356, -12, -330, 90, 90, false, stroke(wr, 3));
            c.drawArc(12, -356, 32, -330, 0, 90, false, stroke(wr, 3));
            if (old && type != Model.CharType.DAKTAR) {
                c.drawCircle(-27, -391, 23, stroke(0xFF4E342E, 3.2f));
                c.drawCircle(27, -391, 23, stroke(0xFF4E342E, 3.2f));
                c.drawLine(-4, -394, 4, -394, stroke(0xFF4E342E, 3.2f));
            }
        }
        c.restore(); // head
        c.restore(); // character
    }



    /** v1.5 hand positions per dialogue gesture. k: 0=left arm, 1=right arm.
     *  Hands move WITH the words: explaining alternates both hands, scolding
     *  wags a finger at the sapling, teaching raises one finger, watering
     *  reaches forward-down holding the mug, promise = hand on chest… */
    private void gestureArm(String g, int gDir, int k, float dir, float t,
                            float[] ex, float[] ey, float[] hx, float[] hy) {
        float ph = (float) Math.sin(t * 5.2f);
        float ph2 = (float) Math.sin(t * 5.2f + Math.PI);
        boolean main = (gDir > 0) == (k == 1); // arm toward prop/listener
        switch (g) {
            case "point":
                if (main) { ex[k] = dir * 96; ey[k] = -300; hx[k] = dir * 142; hy[k] = -294 + ph * 4; }
                break;
            case "scold": // finger wagging at the other / the sapling
                if (main) { ex[k] = dir * 92; ey[k] = -292; hx[k] = dir * 124; hy[k] = -318 + (float) Math.sin(t * 9) * 13; }
                else { hx[k] = dir * 62; hy[k] = -208; ex[k] = dir * 84; ey[k] = -252; } // hand on hip
                break;
            case "teach": // one finger up, other hand explaining
                if (main) { ex[k] = dir * 88; ey[k] = -286; hx[k] = dir * 84; hy[k] = -356 + ph * 6; }
                else { ex[k] = dir * 84; ey[k] = -256; hx[k] = dir * 76; hy[k] = -218 + ph2 * 16; }
                break;
            case "question": // both palms up, shrug
                ex[k] = dir * 86; ey[k] = -242; hx[k] = dir * 100; hy[k] = -268 + ph * 7;
                break;
            case "promise": // hand on chest
                if (main) { ex[k] = dir * 78; ey[k] = -232; hx[k] = dir * 16; hy[k] = -272 + ph * 3; }
                break;
            case "thinking": // hand on chin
                if (main) { ex[k] = dir * 74; ey[k] = -258; hx[k] = dir * 22; hy[k] = -340; }
                else { ex[k] = dir * 80; ey[k] = -238; hx[k] = dir * 30; hy[k] = -216; }
                break;
            case "surprised": // hands to cheeks
                ex[k] = dir * 92; ey[k] = -286; hx[k] = dir * 66; hy[k] = -362 + ph * 4;
                break;
            case "clap":
                ex[k] = dir * 76; ey[k] = -250;
                hx[k] = dir * (20 + Math.abs((float) Math.sin(t * 7)) * 26); hy[k] = -276;
                break;
            case "wave":
                if (main) { ex[k] = dir * 86; ey[k] = -330; hx[k] = dir * 94 + (float) Math.sin(t * 8) * 16; hy[k] = -398; }
                break;
            case "praying": // palms together, raised
                ex[k] = dir * 72; ey[k] = -236; hx[k] = dir * 15; hy[k] = -306 + ph * 3;
                break;
            case "reading": // both hands hold the book up
                ex[k] = dir * 80; ey[k] = -228; hx[k] = dir * 44; hy[k] = -242 + ph * 3;
                break;
            case "eating":
                if (main) { float bite = (float) Math.abs(Math.sin(t * 2.6f));
                    ex[k] = dir * 82; ey[k] = -262; hx[k] = dir * (58 - bite * 34); hy[k] = -252 - bite * 88; }
                else { ex[k] = dir * 80; ey[k] = -232; hx[k] = dir * 46; hy[k] = -240; }
                break;
            case "phone":
                if (main) { ex[k] = dir * 88; ey[k] = -300; hx[k] = dir * 64; hy[k] = -392; }
                else { ex[k] = dir * 84; ey[k] = -256; hx[k] = dir * 76; hy[k] = -218 + ph2 * 16; }
                break;
            case "watering": // reach forward-down, mug tilts over the sapling
                if (main) { ex[k] = dir * 98; ey[k] = -262; hx[k] = dir * 132; hy[k] = -240 + ph * 5; }
                else { ex[k] = dir * 72; ey[k] = -240; hx[k] = dir * 66; hy[k] = -206 + ph2 * 10; }
                break;
            default: // explain: both hands talk, alternating
                ex[k] = dir * 86; ey[k] = -254;
                hx[k] = dir * 80; hy[k] = -222 + (k == 1 ? ph : ph2) * 24;
        }
    }

    /** Item held in the gesturing hand: mug (watering), book, plate, phone. */
    private void drawHeldItem(Canvas c, float hx, float hy, String item, int dir, float t) {
        if (item.equals("mug")) {
            c.save(); c.translate(hx + dir * 14, hy + 6); c.rotate(dir * 38); // tilted, pouring
            Path mug = new Path();
            mug.moveTo(-24, -22); mug.lineTo(24, -22); mug.lineTo(19, 26); mug.lineTo(-19, 26); mug.close();
            cf(c, mug, 0xFF29B6F6);
            co(c, -24, -30, 24, -16, 0xFF81D4FA);
            coN(c, -19, -27, 19, -19, 0xFF4FC3F7); // water surface
            c.drawArc(dir > 0 ? 16 : -40, -16, dir > 0 ? 40 : -16, 18, dir > 0 ? -80 : 100, 160, false, stroke(COUT, 5));
            c.restore();
        } else if (item.equals("phone")) {
            c.save(); c.translate(hx, hy); c.rotate(dir * -12);
            c.drawRoundRect(-14, -30, 14, 30, 6, 6, fill(0xFF263238));
            c.drawRoundRect(-14, -30, 14, 30, 6, 6, stroke(COUT, 3));
            c.drawRoundRect(-10, -24, 10, 20, 3, 3, fill(0xFFB3E5FC));
            c.restore();
        } else if (item.equals("book") || item.equals("food")) {
            drawGiveItem(c, dir * 10, hy - 6, item, dir);
        }
    }

    /** v1.5 story props standing on the ground between the characters.
     *  Sapling centre-stage (the story is about it), bucket beside it… */
    private void drawProps(Canvas c, Model.Line line, float ground, float cScale, float t) {
        if (line.props.isEmpty()) return;
        float cx = LW / 2;
        for (String prop : line.props.split(",")) {
            if (prop.equals(line.holdItem) && !prop.equals("mug")) continue; // in hand
            if (prop.equals(line.giveItem)) continue; // in giver's hand
            float x = cx, sc = cScale;
            switch (prop) {
                case "sapling": x = cx; break;
                case "tree": x = cx - 235 * cScale; break;
                case "pot": x = cx - 105 * cScale; break;
                case "bucket": x = cx + 118 * cScale; break;
                case "mug": if (line.gesture.equals("watering")) continue; x = cx + 185 * cScale; break;
                case "flower": x = cx - 165 * cScale; break;
                case "ball": x = cx + 165 * cScale; break;
                case "bag": x = cx - 185 * cScale; break;
                case "chair": x = cx + 205 * cScale; break;
                case "bicycle": x = cx - 215 * cScale; break;
                case "umbrella": x = cx + 150 * cScale; break;
                case "lamp": x = cx - 150 * cScale; break;
                default: x = cx + 90 * cScale; // book/money/food/phone on ground
            }
            drawProp(c, prop, x, ground, sc, t);
        }
    }
    private void drawProp(Canvas c, String prop, float x, float ground, float sc, float t) {
        c.save(); c.translate(x, ground); c.scale(sc, sc);
        coN(c, -52, -9, 52, 8, 0x2A000000);
        switch (prop) {
            case "sapling": { // চারা গাছ — wilting leaves perk up, gentle sway
                float sway = (float) Math.sin(t * 1.7f) * 4;
                co(c, -46, -26, 46, 4, 0xFF8D6E63); // soil mound
                coN(c, -38, -24, 38, -8, 0xFF6D4C41);
                for (int i = 0; i < 6; i++) cc(c, -30 + i * 12, -14 - (i % 2) * 6, 4, 0xFFA1887F);
                Path trunk = new Path();
                trunk.moveTo(-7, -18); trunk.quadTo(-3 + sway * 0.4f, -80, sway, -128);
                trunk.lineTo(8 + sway, -128); trunk.quadTo(5, -80, 8, -18); trunk.close();
                cf(c, trunk, 0xFF7A4A2B);
                // branches + leaf clusters
                c.drawLine(sway, -104, -44 + sway, -142, stroke(0xFF7A4A2B, 8));
                c.drawLine(sway + 4, -116, 48 + sway, -150, stroke(0xFF7A4A2B, 8));
                int[] greens = {0xFF43A047, 0xFF66BB6A, 0xFF2E7D32, 0xFF81C784};
                float[][] blobs = {{-52,-156,34},{52,-164,36},{0,-196,42},{-30,-182,30},{34,-186,30},{2,-152,32}};
                for (int i = 0; i < blobs.length; i++) {
                    float bx = blobs[i][0] + sway, by = blobs[i][1], br = blobs[i][2];
                    cc(c, bx, by, br, greens[i % greens.length]);
                    coN(c, bx - br * 0.45f, by - br * 0.5f, bx + br * 0.1f, by - br * 0.05f, 0x55FFFFFF);
                }
                // little flowers/fruit dots
                cc(c, -38 + sway, -168, 6, 0xFFF2C94C); cc(c, 44 + sway, -150, 6, 0xFFF2994A);
                cc(c, 8 + sway, -204, 6, 0xFFF2C94C);
                break;
            }
            case "tree": {
                Path trunk = new Path();
                trunk.moveTo(-16, 0); trunk.lineTo(-8, -190); trunk.lineTo(12, -190); trunk.lineTo(18, 0); trunk.close();
                cf(c, trunk, 0xFF7A4A2B);
                cc(c, -52, -252, 62, 0xFF2E7D32); cc(c, 56, -258, 66, 0xFF388E3C);
                cc(c, 0, -310, 78, 0xFF43A047); cc(c, -6, -226, 58, 0xFF66BB6A);
                for (int i = 0; i < 7; i++) cc(c, -62 + i * 20, -286 + (i % 3) * 30, 8, 0xFFE05252);
                break;
            }
            case "pot": { // ফুলের টব
                Path pot = new Path();
                pot.moveTo(-40, -72); pot.lineTo(40, -72); pot.lineTo(30, -4); pot.lineTo(-30, -4); pot.close();
                cf(c, pot, 0xFFC65D21);
                c.drawRect(-46, -88, 46, -68, fill(0xFFA84E1B));
                c.drawRect(-46, -88, 46, -68, stroke(COUT, 3));
                co(c, -38, -96, 38, -78, 0xFF6D4C41);
                c.drawLine(0, -88, 0, -140, stroke(0xFF2E7D32, 7));
                cc(c, -26, -140, 20, 0xFF43A047); cc(c, 26, -146, 22, 0xFF66BB6A); cc(c, 0, -166, 24, 0xFF2E7D32);
                for (int i = 0; i < 5; i++) cc(c, -30 + i * 15, -150 - (i % 2) * 14, 7, 0xFFE5487C);
                break;
            }
            case "bucket": { // পানির বালতি, water shimmers
                Path bk = new Path();
                bk.moveTo(-42, -84); bk.lineTo(42, -84); bk.lineTo(34, -4); bk.lineTo(-34, -4); bk.close();
                cf(c, bk, 0xFF26A69A);
                c.drawLine(-38, -52, 38, -52, stroke(0xFF00897B, 6));
                co(c, -44, -96, 44, -76, 0xFF4DB6AC);
                coN(c, -38, -93, 38, -79, 0xFF4FC3F7);
                float rip = (float) Math.sin(t * 3) * 4;
                c.drawArc(-24 + rip, -92, 6 + rip, -80, 10, 160, false, stroke(0xFFFFFFFF, 3.5f));
                c.drawArc(-42, -128, 42, -78, 180, 180, false, stroke(0xFF455A64, 5)); // handle
                break;
            }
            case "mug": {
                Path mug = new Path();
                mug.moveTo(-24, -52); mug.lineTo(24, -52); mug.lineTo(19, -4); mug.lineTo(-19, -4); mug.close();
                cf(c, mug, 0xFF29B6F6);
                co(c, -24, -60, 24, -46, 0xFF81D4FA);
                c.drawArc(16, -46, 42, -14, -80, 160, false, stroke(COUT, 5));
                break;
            }
            case "flower": {
                c.drawLine(0, -4, 0, -86, stroke(0xFF2E7D32, 7));
                co(c, -30, -58, -2, -38, 0xFF43A047); co(c, 2, -70, 30, -50, 0xFF66BB6A);
                for (int i = 0; i < 6; i++) { double a = i * Math.PI / 3;
                    cc(c, (float) Math.cos(a) * 22, -104 + (float) Math.sin(a) * 22, 15, 0xFFE5487C); }
                cc(c, 0, -104, 13, 0xFFF2C94C);
                break;
            }
            case "ball": {
                cc(c, 0, -42, 42, 0xFFFFFFFF);
                cc(c, 0, -42, 15, 0xFF263238);
                for (int i = 0; i < 5; i++) { double a = i * Math.PI * 2 / 5 + 0.5;
                    cc(c, (float) Math.cos(a) * 34, -42 + (float) Math.sin(a) * 34, 10, 0xFF263238); }
                break;
            }
            case "bag": {
                c.drawRoundRect(-40, -92, 40, -4, 14, 14, fill(0xFF7B4FA6));
                c.drawRoundRect(-40, -92, 40, -4, 14, 14, stroke(COUT, 3));
                c.drawRoundRect(-26, -62, 26, -16, 10, 10, fill(0xFF9C6BC4));
                c.drawArc(-24, -122, 24, -84, 180, 180, false, stroke(COUT, 7));
                break;
            }
            case "chair": {
                c.drawRect(-38, -150, -28, -4, fill(0xFF8D6E63));
                c.drawRect(28, -150, 38, -4, fill(0xFF8D6E63));
                c.drawRect(-42, -84, 42, -70, fill(0xFFA1887F));
                c.drawRect(-38, -146, 38, -132, fill(0xFFA1887F));
                c.drawRect(-38, -120, 38, -108, fill(0xFFA1887F));
                c.drawRect(-42, -84, 42, -70, stroke(COUT, 3));
                break;
            }
            case "bicycle": {
                c.drawCircle(-52, -42, 42, stroke(0xFF263238, 6));
                c.drawCircle(58, -42, 42, stroke(0xFF263238, 6));
                c.drawLine(-52, -42, -6, -96, stroke(0xFFE53935, 7));
                c.drawLine(-6, -96, 44, -98, stroke(0xFFE53935, 7));
                c.drawLine(44, -98, 58, -42, stroke(0xFFE53935, 7));
                c.drawLine(-6, -96, 6, -42, stroke(0xFFE53935, 7));
                c.drawLine(6, -42, 58, -42, stroke(0xFFE53935, 7));
                c.drawLine(-24, -104, 8, -104, stroke(0xFF263238, 8)); // seat
                c.drawLine(44, -98, 38, -118, stroke(0xFF263238, 6));
                c.drawLine(24, -120, 54, -120, stroke(0xFF263238, 6)); // handlebar
                break;
            }
            case "umbrella": {
                c.drawArc(-78, -196, 78, -76, 180, 180, true, fill(0xFFE53935));
                c.drawArc(-78, -196, 78, -76, 180, 180, false, stroke(COUT, 3));
                for (int i = -2; i <= 2; i++)
                    c.drawLine(0, -196, i * 36, -140, stroke(0xFFB71C1C, 3.5f));
                c.drawLine(0, -196, 0, -30, stroke(0xFF455A64, 6));
                c.drawArc(-18, -48, 4, -22, 90, 180, false, stroke(0xFF455A64, 6));
                break;
            }
            case "lamp": {
                c.drawRoundRect(-30, -104, 30, -8, 10, 10, fill(0xFFFFC94D));
                c.drawRoundRect(-30, -104, 30, -8, 10, 10, stroke(COUT, 3));
                cc(c, 0, -56, 17, 0xFFFFF3C4);
                c.drawArc(-22, -132, 22, -100, 180, 180, false, stroke(COUT, 6));
                float glow = 0.10f + 0.04f * (float) Math.sin(t * 4);
                coN(c, -64, -120, 64, 8, ((int) (glow * 255) << 24) | 0xFFD54F);
                break;
            }
            case "book": drawGiveItem(c, 0, -44, "book", 1); break;
            case "money": drawGiveItem(c, 0, -36, "money", 1); break;
            case "food": drawGiveItem(c, 0, -30, "food", 1); break;
            case "phone": drawHeldItem(c, 0, -40, "phone", 1, t); break;
            default: drawGiveItem(c, 0, -40, "item", 1);
        }
        c.restore();
    }

    /** Water droplets arc from the tilted mug onto the sapling + splash rings. */
    private void drawWatering(Canvas c, float speakerX, float ground, float cScale,
                              int dir, float t) {
        float sx = speakerX + dir * 150 * cScale, sy = ground - 226 * cScale;
        float tx = LW / 2, ty = ground - 120 * cScale;
        for (int i = 0; i < 14; i++) {
            float f = ((t * 1.6f + i / 14f) % 1f);
            float x = sx + (tx - sx) * f;
            float y = sy + (ty - sy) * f - (float) Math.sin(f * Math.PI) * 26 * cScale;
            circ(c, x, y, (3.5f + f * 2.5f) * cScale, 0xFF4FC3F7);
        }
        for (int i = 0; i < 3; i++) {
            float f = ((t * 1.2f + i / 3f) % 1f);
            c.drawOval(tx - (14 + f * 44) * cScale, ground - (16 + f * 10) * cScale,
                    tx + (14 + f * 44) * cScale, ground - (4 + f * 4) * cScale,
                    stroke(((int) ((1 - f) * 180) << 24) | 0x4FC3F7, 3.5f));
        }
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
