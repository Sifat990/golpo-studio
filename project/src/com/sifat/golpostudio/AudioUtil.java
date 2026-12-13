package com.sifat.golpostudio;

import android.media.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/** Decode any audio to mono PCM16 (for amplitude envelope + AAC re-encode). No server. */
public class AudioUtil {
    public static class Pcm {
        public byte[] data; public int sampleRate; public float[] envelope; public float duration;
    }

    public static Pcm decode(File in) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        ex.setDataSource(in.getAbsolutePath());
        int track = -1; MediaFormat fmt = null;
        for (int i = 0; i < ex.getTrackCount(); i++) {
            MediaFormat f = ex.getTrackFormat(i);
            if (f.getString(MediaFormat.KEY_MIME).startsWith("audio/")) { track = i; fmt = f; break; }
        }
        if (track < 0) throw new IOException("No audio track");
        ex.selectTrack(track);
        int rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE);
        int chans = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
        MediaCodec dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
        dec.configure(fmt, null, null, 0); dec.start();
        ByteArrayOutputStream mono = new ByteArrayOutputStream();
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        boolean inDone = false, outDone = false;
        while (!outDone) {
            if (!inDone) {
                int id = dec.dequeueInputBuffer(10000);
                if (id >= 0) {
                    ByteBuffer buf = dec.getInputBuffer(id);
                    int n = ex.readSampleData(buf, 0);
                    if (n < 0) {
                        dec.queueInputBuffer(id, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        inDone = true;
                    } else {
                        dec.queueInputBuffer(id, 0, n, ex.getSampleTime(), 0);
                        ex.advance();
                    }
                }
            }
            int oid = dec.dequeueOutputBuffer(info, 10000);
            if (oid >= 0) {
                if (info.size > 0) {
                    ByteBuffer buf = dec.getOutputBuffer(oid);
                    buf.position(info.offset); buf.limit(info.offset + info.size);
                    byte[] raw = new byte[info.size]; buf.get(raw);
                    // downmix to mono
                    int frame = 2 * chans;
                    for (int i = 0; i + frame <= raw.length; i += frame) {
                        int sum = 0;
                        for (int ch = 0; ch < chans; ch++) {
                            int o = i + ch * 2;
                            sum += (short) ((raw[o] & 0xff) | (raw[o + 1] << 8));
                        }
                        short v = (short) (sum / chans);
                        mono.write(v & 0xff); mono.write((v >> 8) & 0xff);
                    }
                }
                dec.releaseOutputBuffer(oid, false);
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outDone = true;
            }
        }
        dec.stop(); dec.release(); ex.release();
        Pcm p = new Pcm();
        p.data = mono.toByteArray(); p.sampleRate = rate;
        p.duration = p.data.length / 2f / rate;
        // RMS envelope per 50ms, normalized
        int bucket = Math.max(1, rate / 20);
        int n = (p.data.length / 2 + bucket - 1) / bucket;
        p.envelope = new float[n]; float max = 0.0001f;
        for (int b = 0; b < n; b++) {
            double acc = 0; int cnt = 0;
            for (int i = b * bucket; i < Math.min(p.data.length / 2, (b + 1) * bucket); i++) {
                short v = (short) ((p.data[i * 2] & 0xff) | (p.data[i * 2 + 1] << 8));
                acc += (double) v * v; cnt++;
            }
            p.envelope[b] = cnt > 0 ? (float) Math.sqrt(acc / cnt) / 32768f : 0;
            max = Math.max(max, p.envelope[b]);
        }
        for (int b = 0; b < n; b++) p.envelope[b] = Math.min(1f, p.envelope[b] / max * 1.6f);
        return p;
    }

    /** Encode PCM to AAC in an .m4a file (for remux into final MP4). */
    public static void encodeAac(Pcm pcm, File out) throws Exception {
        MediaFormat fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, pcm.sampleRate, 1);
        fmt.setInteger(MediaFormat.KEY_BIT_RATE, 128000);
        fmt.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        fmt.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384);
        MediaCodec enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
        enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); enc.start();
        MediaMuxer mux = new MediaMuxer(out.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        int track = -1; boolean started = false;
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        int pos = 0; boolean inDone = false, outDone = false;
        long bytesPerSec = pcm.sampleRate * 2L;
        while (!outDone) {
            if (!inDone) {
                int id = enc.dequeueInputBuffer(10000);
                if (id >= 0) {
                    ByteBuffer buf = enc.getInputBuffer(id);
                    int cap = buf.capacity();
                    int n = Math.min(cap, pcm.data.length - pos);
                    if (n <= 0) {
                        enc.queueInputBuffer(id, 0, 0, pos * 1000000L / bytesPerSec,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        inDone = true;
                    } else {
                        buf.clear(); buf.put(pcm.data, pos, n);
                        enc.queueInputBuffer(id, 0, n, pos * 1000000L / bytesPerSec, 0);
                        pos += n;
                    }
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
        mux.release();
    }
}
