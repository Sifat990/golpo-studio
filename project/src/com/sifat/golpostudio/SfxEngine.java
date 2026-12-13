package com.sifat.golpostudio;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Random;

/** v1.1 built-in sound library — every sound is synthesized on-device
 *  (original, no downloads, no server): rain, birds, market, traffic,
 *  hospital, water ambience + door/bell/laugh/cry/footsteps/coin/splash/
 *  thunder/dog/cat/horn one-shots. Auto-added per scene + script keywords,
 *  manual picker can override, volume ducks under the voice, and the
 *  export/preview mix includes voice + SFX + ready-clip audio. */
public class SfxEngine {
    public static final int RATE = 22050;
    public static final String[][] LIBRARY = {
        {"auto", "🤖 Auto (গল্প থেকে)"}, {"off", "🔇 বন্ধ"},
        {"birds", "🐦 পাখি"}, {"rain", "🌧 বৃষ্টি"}, {"market", "🛒 বাজার"},
        {"traffic", "🏙 শহর/ট্রাফিক"}, {"water", "💧 পুকুর/পানি"},
        {"hospital", "🏥 হাসপাতাল"}, {"bell", "🔔 ঘণ্টা"}, {"laugh", "😂 হাসি"},
        {"cry", "😢 কান্না"}, {"door", "🚪 দরজা"}, {"footsteps", "👣 পায়ের শব্দ"},
        {"coin", "🪙 টাকার শব্দ"}, {"splash", "🌊 পানির ছিটা"}, {"thunder", "⛈ বজ্র"},
    };

    private static float[] buf(float sec) { return new float[Math.max(1, (int) (sec * RATE))]; }
    private static void add(float[] dst, float[] src, float gain) {
        for (int i = 0; i < Math.min(dst.length, src.length); i++) dst[i] += src[i] * gain;
    }
    private static float[] noise(float sec, long seed, float smooth) {
        float[] b = buf(sec); Random r = new Random(seed); float v = 0;
        for (int i = 0; i < b.length; i++) {
            float w = r.nextFloat() * 2 - 1;
            v += (w - v) * smooth; b[i] = v;
        }
        return b;
    }
    private static void tone(float[] b, float start, float dur, float f0, float f1,
                             float gain, float decay) {
        int s = (int) (start * RATE), n = (int) (dur * RATE);
        double phase = 0;
        for (int i = 0; i < n && s + i < b.length; i++) {
            float f = f0 + (f1 - f0) * i / Math.max(1, n);
            phase += 2 * Math.PI * f / RATE;
            float env = (float) Math.exp(-decay * i / (float) RATE)
                    * Math.min(1f, i / (0.01f * RATE));
            b[s + i] += (float) Math.sin(phase) * gain * env;
        }
    }

    /** One synthesized sound. Ambience ids loop well; one-shots are short. */
    public static float[] synth(String id, float sec) {
        float[] b = buf(sec);
        Random r = new Random(id.hashCode() * 7919L);
        switch (id) {
            case "rain": add(b, noise(sec, 11, 0.55f), 0.50f);
                add(b, noise(sec, 12, 0.08f), 0.35f); break;
            case "birds":
                for (float t = 0.1f; t < sec - 0.3f; t += 0.35f + r.nextFloat() * 0.9f) {
                    float f = 2400 + r.nextFloat() * 1600;
                    tone(b, t, 0.13f, f, f * 1.35f, 0.16f, 6);
                    if (r.nextBoolean()) tone(b, t + 0.16f, 0.10f, f * 1.2f, f * 0.9f, 0.12f, 7);
                } break;
            case "market": add(b, noise(sec, 21, 0.05f), 0.55f);
                for (float t = 0.2f; t < sec - 0.2f; t += 0.22f + r.nextFloat() * 0.5f)
                    tone(b, t, 0.09f, 500 + r.nextFloat() * 700, 400 + r.nextFloat() * 500, 0.05f, 9);
                break;
            case "traffic": add(b, noise(sec, 31, 0.02f), 0.85f);
                for (float t = 1.2f; t < sec - 0.6f; t += 2.6f + r.nextFloat() * 2.5f) {
                    tone(b, t, 0.42f, 370, 370, 0.10f, 1.2f);
                    tone(b, t, 0.42f, 466, 466, 0.08f, 1.2f);
                } break;
            case "water": { float[] n = noise(sec, 41, 0.06f);
                for (int i = 0; i < b.length; i++)
                    b[i] = n[i] * 0.55f * (0.55f + 0.45f * (float) Math.sin(i * 2 * Math.PI * 0.45 / RATE));
                break; }
            case "hospital": add(b, noise(sec, 51, 0.015f), 0.16f);
                for (float t = 0.4f; t < sec; t += 1.6f) tone(b, t, 0.14f, 880, 880, 0.07f, 4);
                break;
            case "bell":
                for (int k = 0; k < 3; k++) {
                    float t = k * 0.55f;
                    tone(b, t, 0.8f, 784, 784, 0.28f, 3.2f);
                    tone(b, t, 0.8f, 1568, 1568, 0.12f, 4.5f);
                    tone(b, t, 0.8f, 2352, 2352, 0.05f, 6);
                } break;
            case "laugh":
                for (int k = 0; k < 6; k++)
                    tone(b, k * 0.17f, 0.13f, 620 - k * 45, 430 - k * 30, 0.30f, 5);
                break;
            case "cry":
                for (int k = 0; k < 3; k++)
                    tone(b, k * 0.55f, 0.48f, 760, 520, 0.22f, 1.4f);
                break;
            case "door": { float[] n = noise(sec, 61, 0.03f);
                for (int i = 0; i < Math.min(b.length, (int) (0.55f * RATE)); i++)
                    b[i] += n[i] * 0.30f * (float) Math.sin(i * Math.PI / (0.55f * RATE));
                tone(b, 0.58f, 0.22f, 95, 55, 0.65f, 9); break; }
            case "footsteps":
                for (int k = 0; k < 8; k++) tone(b, k * 0.34f, 0.13f, 82, 52, 0.55f, 11);
                break;
            case "coin": tone(b, 0, 0.35f, 2093, 2093, 0.24f, 7);
                tone(b, 0.09f, 0.45f, 2637, 2637, 0.20f, 6);
                tone(b, 0.22f, 0.4f, 3136, 3136, 0.14f, 7); break;
            case "splash": { float[] n = noise(sec, 71, 0.16f);
                for (int i = 0; i < b.length; i++)
                    b[i] = n[i] * 0.8f * (float) Math.exp(-2.4 * i / (float) RATE);
                break; }
            case "thunder": { float[] n = noise(sec, 81, 0.012f);
                for (int i = 0; i < b.length; i++)
                    b[i] = n[i] * 1.15f * (float) Math.exp(-0.85 * i / (float) RATE)
                            * Math.min(1f, i / (0.05f * RATE));
                break; }
            case "dog": for (int k = 0; k < 3; k++) {
                    tone(b, k * 0.30f, 0.16f, 420, 240, 0.34f, 7);
                    tone(b, k * 0.30f, 0.16f, 840, 480, 0.14f, 8); } break;
            case "cat": tone(b, 0, 0.55f, 720, 980, 0.20f, 1.6f);
                tone(b, 0.62f, 0.45f, 880, 640, 0.16f, 1.8f); break;
            case "horn": tone(b, 0, 0.55f, 370, 370, 0.20f, 1.0f);
                tone(b, 0, 0.55f, 466, 466, 0.16f, 1.0f); break;
            default: break;
        }
        return b;
    }
    private static boolean isAmbience(String id) {
        return id.equals("rain") || id.equals("birds") || id.equals("market")
                || id.equals("traffic") || id.equals("water") || id.equals("hospital");
    }

    /** Mix voice + auto/manual SFX + ready-clip audio into one PCM.
     *  mode: "auto" | "off" | a library id (manual override ambience/one-shot).
     *  Background ducks under voice (envelope-driven). Clip segment pauses
     *  the voice: story time after the clip maps back to voice time. */
    public static AudioUtil.Pcm mix(List<Model.Line> lines, float[] durs, float total,
                                    AudioUtil.Pcm voice, String mode,
                                    AudioUtil.Pcm clipAudio, float clipStart, float clipDur) {
        int n = Math.max(1, (int) (total * RATE));
        float[] mix = new float[n];
        // voice (resampled, shifted around clip segment)
        if (voice != null && voice.data != null) {
            int vn = voice.data.length / 2;
            for (int i = 0; i < n; i++) {
                float t = i / (float) RATE;
                float vt = (clipDur > 0 && t >= clipStart + clipDur) ? t - clipDur
                        : (clipDur > 0 && t >= clipStart) ? -1 : t;
                if (vt < 0) continue;
                int vi = (int) (vt * voice.sampleRate);
                if (vi >= 0 && vi < vn) {
                    short v = (short) ((voice.data[vi * 2] & 0xff) | (voice.data[vi * 2 + 1] << 8));
                    mix[i] += v / 32768f * 0.92f;
                }
            }
        }
        // ready-clip audio at its segment
        if (clipAudio != null && clipAudio.data != null && clipDur > 0) {
            int cn = clipAudio.data.length / 2;
            int start = (int) (clipStart * RATE);
            for (int i = 0; i < (int) (clipDur * RATE) && start + i < n; i++) {
                int ci = (int) (i / (float) RATE * clipAudio.sampleRate);
                if (ci < cn) {
                    short v = (short) ((clipAudio.data[ci * 2] & 0xff) | (clipAudio.data[ci * 2 + 1] << 8));
                    mix[start + i] += v / 32768f * 0.9f;
                }
            }
        }
        if (mode != null && !mode.equals("off")) {
            float acc = 0;
            for (int li = 0; li < lines.size(); li++) {
                Model.Line line = lines.get(li);
                float dur = durs[li];
                if (!line.clip) {
                    String amb = mode.equals("auto") ? line.ambience
                            : isAmbience(mode) ? mode : "";
                    if (amb != null && !amb.isEmpty()) {
                        float[] a = synth(amb, dur + 0.3f);
                        int start = (int) (acc * RATE);
                        for (int i = 0; i < a.length && start + i < n; i++) {
                            float t = (start + i) / (float) RATE;
                            // duck under voice: quieter while speaking
                            float duck = 0.30f;
                            if (voice != null && voice.envelope != null) {
                                float vt = (clipDur > 0 && t >= clipStart + clipDur) ? t - clipDur : t;
                                int ei = (int) (vt / 0.05f);
                                if (ei >= 0 && ei < voice.envelope.length && voice.envelope[ei] > 0.22f)
                                    duck = 0.13f;
                            } else duck = 0.42f;
                            float fade = Math.min(1f, Math.min(i, a.length - i) / (0.25f * RATE));
                            mix[start + i] += a[i] * duck * Math.max(0f, fade);
                        }
                    }
                    String shots = mode.equals("auto") ? line.sfx
                            : isAmbience(mode) ? "" : mode;
                    if (shots != null && !shots.isEmpty()) {
                        for (String id : shots.split(",")) {
                            if (id.isEmpty()) continue;
                            float[] a = synth(id, 2.2f);
                            int start = (int) ((acc + 0.12f) * RATE);
                            for (int i = 0; i < a.length && start + i < n; i++)
                                mix[start + i] += a[i] * 0.55f;
                        }
                    }
                }
                acc += dur;
            }
        }
        // soft clip + to PCM16
        AudioUtil.Pcm p = new AudioUtil.Pcm();
        p.sampleRate = RATE; p.duration = total;
        p.data = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            float v = mix[i];
            v = v / (1f + Math.abs(v) * 0.35f);
            short s = (short) (Math.max(-1f, Math.min(1f, v)) * 32767);
            p.data[i * 2] = (byte) (s & 0xff); p.data[i * 2 + 1] = (byte) ((s >> 8) & 0xff);
        }
        p.envelope = voice != null ? voice.envelope : null;
        return p;
    }

    /** Write PCM16 mono as WAV (for preview playback). */
    public static void writeWav(AudioUtil.Pcm p, File out) throws Exception {
        try (FileOutputStream o = new FileOutputStream(out)) {
            int dataLen = p.data.length;
            o.write(new byte[]{'R','I','F','F'}); le32(o, 36 + dataLen);
            o.write(new byte[]{'W','A','V','E','f','m','t',' '});
            le32(o, 16); le16(o, 1); le16(o, 1); le32(o, p.sampleRate);
            le32(o, p.sampleRate * 2); le16(o, 2); le16(o, 16);
            o.write(new byte[]{'d','a','t','a'}); le32(o, dataLen);
            o.write(p.data);
        }
    }
    private static void le32(FileOutputStream o, int v) throws Exception {
        o.write(v & 0xff); o.write((v >> 8) & 0xff); o.write((v >> 16) & 0xff); o.write((v >> 24) & 0xff);
    }
    private static void le16(FileOutputStream o, int v) throws Exception {
        o.write(v & 0xff); o.write((v >> 8) & 0xff);
    }
}
