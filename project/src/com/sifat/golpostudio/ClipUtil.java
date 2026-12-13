package com.sifat.golpostudio;

import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** v1.1 ready-clip upload: import a video clip, trim it, insert it into the
 *  story timeline at a chosen line. Frames are extracted on-device and drawn
 *  full-frame in preview + export; clip audio is mixed at its segment. */
public class ClipUtil {
    public static class Clip {
        public File file;
        public float duration;        // full clip duration (sec)
        public float trimStart = 0;   // sec
        public float trimDur = 3;     // sec used in timeline
        public int atLine = 1;        // insert before this line index
        public List<Bitmap> frames = new ArrayList<>();
        public float fps = 8;
        public AudioUtil.Pcm audio;   // trimmed clip audio (may be null)
    }

    public static float probeDuration(File f) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(f.getAbsolutePath());
            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            return d != null ? Long.parseLong(d) / 1000f : 0;
        } catch (Exception e) { return 0; }
        finally { try { r.release(); } catch (Exception ignored) {} }
    }

    /** Extract frames for the trimmed range (max 15s, 8fps, width<=720)
     *  and decode+trim the clip audio. Call off the UI thread. */
    public static void load(Clip clip) throws Exception {
        clip.trimDur = Math.max(0.5f, Math.min(15f, clip.trimDur));
        if (clip.duration > 0)
            clip.trimStart = Math.max(0, Math.min(clip.trimStart,
                    Math.max(0, clip.duration - clip.trimDur)));
        clip.frames.clear();
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(clip.file.getAbsolutePath());
            int count = Math.max(1, (int) (clip.trimDur * clip.fps));
            for (int i = 0; i < count; i++) {
                long us = (long) ((clip.trimStart + i / clip.fps) * 1000000L);
                Bitmap bmp = r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST);
                if (bmp == null) bmp = r.getFrameAtTime(us,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                if (bmp != null) {
                    if (bmp.getWidth() > 720) {
                        int h = Math.max(1, bmp.getHeight() * 720 / bmp.getWidth());
                        Bitmap scaled = Bitmap.createScaledBitmap(bmp, 720, h, true);
                        if (scaled != bmp) bmp.recycle();
                        bmp = scaled;
                    }
                    clip.frames.add(bmp);
                }
            }
        } finally { try { r.release(); } catch (Exception ignored) {} }
        if (clip.frames.isEmpty()) throw new Exception("Clip থেকে frame পাওয়া গেল না");
        // audio (optional — silent clips are fine)
        try {
            AudioUtil.Pcm full = AudioUtil.decode(clip.file);
            int rate = full.sampleRate;
            int from = (int) (clip.trimStart * rate) * 2;
            int len = Math.min(full.data.length - from, (int) (clip.trimDur * rate) * 2);
            if (len > 0) {
                AudioUtil.Pcm p = new AudioUtil.Pcm();
                p.sampleRate = rate; p.duration = clip.trimDur;
                p.data = new byte[len];
                System.arraycopy(full.data, Math.max(0, from), p.data, 0, len);
                clip.audio = p;
            }
        } catch (Exception ignored) { clip.audio = null; }
    }
}
