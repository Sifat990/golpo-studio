package com.sifat.golpostudio;

import android.graphics.*;
import android.media.*;
import java.io.File;
import java.nio.ByteBuffer;
import java.util.List;

/** On-device MP4 export: Canvas frames -> AVC encoder (720x1280 or 1280x720), remux with AAC. */
public class Exporter {
    public interface Progress { void on(int pct, String msg); }

    public static File export(File dir, List<Model.Line> lines, float[] durs, float total,
                              float[] envelope, int scene, AudioUtil.Pcm pcm,
                              int format, Typeface fontRegular, Typeface fontBold,
                              String sfxMode, ClipUtil.Clip clip,
                              Progress prog) throws Exception {
        File vTmp = new File(dir, "tmp_video.mp4");
        encodeVideo(vTmp, lines, durs, total, envelope, scene, format, fontRegular, fontBold, clip, prog);
        File out = new File(dir, "GolpoStudio_" + (format == 1 ? "16x9_" : "9x16_")
                + System.currentTimeMillis() + ".mp4");
        // v1.1 mixed audio: voice + auto/manual SFX (ducked) + ready-clip audio
        float clipStart = -1, clipDur = 0; float acc2 = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).clip) { clipStart = acc2; clipDur = durs[i]; }
            acc2 += durs[i];
        }
        AudioUtil.Pcm mixed = SfxEngine.mix(lines, durs, total, pcm,
                sfxMode != null ? sfxMode : "auto",
                clip != null ? clip.audio : null, clipStart, clipDur);
        if (mixed != null) {
            prog.on(92, "Voice + sound যোগ হচ্ছে…");
            File aTmp = new File(dir, "tmp_audio.m4a");
            AudioUtil.encodeAac(mixed, aTmp);
            remux(vTmp, aTmp, out);
            aTmp.delete();
        } else {
            if (!vTmp.renameTo(out)) throw new java.io.IOException("rename failed");
        }
        vTmp.delete();
        prog.on(100, "হয়ে গেছে!");
        return out;
    }

    private static void encodeVideo(File out, List<Model.Line> lines, float[] durs, float total,
                                    float[] envelope, int scene, int format,
                                    Typeface fontRegular, Typeface fontBold,
                                    ClipUtil.Clip clip,
                                    Progress prog) throws Exception {
        final int W = Model.FORMAT_SIZE[format][0], H = Model.FORMAT_SIZE[format][1], FPS = 30;
        MediaFormat fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, W, H);
        fmt.setInteger(MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        fmt.setInteger(MediaFormat.KEY_BIT_RATE, format == 1 ? 6000000 : 4500000);
        fmt.setInteger(MediaFormat.KEY_FRAME_RATE, FPS);
        fmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
        MediaCodec enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
        enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); enc.start();
        MediaMuxer mux = new MediaMuxer(out.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        int track = -1; boolean started = false;
        Renderer renderer = new Renderer();
        renderer.fontRegular = fontRegular; renderer.fontBold = fontBold;
        if (clip != null) { renderer.clipFrames = clip.frames; renderer.clipFps = clip.fps; }
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        int[] pixels = new int[W * H];
        int frames = Math.max(1, (int) Math.ceil(total * FPS));
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        int sent = 0; boolean outDone = false;
        while (!outDone) {
            if (sent < frames) {
                int id = enc.dequeueInputBuffer(10000);
                if (id >= 0) {
                    float t = sent / (float) FPS;
                    bmp.eraseColor(0xFF000000);
                    renderer.draw(cv, W, H, lines, durs, t, envelope, scene);
                    bmp.getPixels(pixels, 0, W, 0, 0, W, H);
                    Image img = enc.getInputImage(id);
                    fillYuv(img, pixels, W, H);
                    enc.queueInputBuffer(id, 0, 0, sent * 1000000L / FPS, 0);
                    sent++;
                    if (sent % 15 == 0) prog.on((int) (sent * 88f / frames),
                            "Video বানানো হচ্ছে… " + (sent * 100 / frames) + "%");
                    continue;
                }
            } else if (sent == frames) {
                int id = enc.dequeueInputBuffer(10000);
                if (id >= 0) {
                    enc.queueInputBuffer(id, 0, 0, sent * 1000000L / FPS,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                    sent++;
                    continue;
                }
            }
            int oid = enc.dequeueOutputBuffer(info, 10000);
            if (oid == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                track = mux.addTrack(enc.getOutputFormat()); mux.start(); started = true;
            } else if (oid >= 0) {
                ByteBuffer buf = enc.getOutputBuffer(oid);
                if (started && info.size > 0 && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                    buf.position(info.offset); buf.limit(info.offset + info.size);
                    mux.writeSampleData(track, buf, info);
                }
                enc.releaseOutputBuffer(oid, false);
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outDone = true;
            }
        }
        enc.stop(); enc.release();
        if (started) mux.stop();
        mux.release(); bmp.recycle();
    }

    /** ARGB -> YUV420 (BT.601 limited), respecting plane strides/pixelStride. */
    private static void fillYuv(Image img, int[] px, int W, int H) {
        Image.Plane[] planes = img.getPlanes();
        ByteBuffer yBuf = planes[0].getBuffer(), uBuf = planes[1].getBuffer(), vBuf = planes[2].getBuffer();
        int yStride = planes[0].getRowStride(), uStride = planes[1].getRowStride(),
            vStride = planes[2].getRowStride();
        int uPix = planes[1].getPixelStride(), vPix = planes[2].getPixelStride();
        for (int y = 0; y < H; y++) {
            int row = y * W, yRow = y * yStride;
            for (int x = 0; x < W; x++) {
                int c = px[row + x];
                int r = (c >> 16) & 0xff, g = (c >> 8) & 0xff, b = c & 0xff;
                int yy = ((66 * r + 129 * g + 25 * b + 128) >> 8) + 16;
                yBuf.put(yRow + x, (byte) Math.max(16, Math.min(235, yy)));
                if ((x & 1) == 0 && (y & 1) == 0) {
                    int uu = ((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128;
                    int vv = ((112 * r - 94 * g - 18 * b + 128) >> 8) + 128;
                    uBuf.put((y / 2) * uStride + (x / 2) * uPix,
                            (byte) Math.max(16, Math.min(240, uu)));
                    vBuf.put((y / 2) * vStride + (x / 2) * vPix,
                            (byte) Math.max(16, Math.min(240, vv)));
                }
            }
        }
    }

    private static void remux(File video, File audio, File out) throws Exception {
        MediaMuxer mux = new MediaMuxer(out.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        MediaExtractor[] exs = new MediaExtractor[2];
        int[] tracks = new int[2];
        File[] files = {video, audio};
        for (int i = 0; i < 2; i++) {
            exs[i] = new MediaExtractor();
            exs[i].setDataSource(files[i].getAbsolutePath());
            exs[i].selectTrack(0);
            tracks[i] = mux.addTrack(exs[i].getTrackFormat(0));
        }
        mux.start();
        ByteBuffer buf = ByteBuffer.allocate(1024 * 1024);
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        for (int i = 0; i < 2; i++) {
            while (true) {
                buf.clear();
                int n = exs[i].readSampleData(buf, 0);
                if (n < 0) break;
                info.offset = 0; info.size = n;
                info.presentationTimeUs = exs[i].getSampleTime();
                info.flags = exs[i].getSampleFlags();
                mux.writeSampleData(tracks[i], buf, info);
                exs[i].advance();
            }
            exs[i].release();
        }
        mux.stop(); mux.release();
    }
}
