package com.axen.noor;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.nio.ByteBuffer;

/**
 * Plays a file's audio track through Android's own software decoders, for files the TV's vendor player refuses:
 * the MediaTek player on this AXEN set fails on Opus (WebM) with "Prepare failed", although Android itself ships
 * an Opus decoder. Extractor, decoder and AudioTrack run on one background thread.
 */
final class DecodePlayer {
    private volatile boolean stopped;
    private final Handler main = new Handler(Looper.getMainLooper());

    void start(String path, AudioAttributes attrs, Runnable onDone) {
        Thread t = new Thread(() -> {
            try {
                play(path, attrs);
            } catch (Exception e) {
                Log.w(Scheduler.TAG, "decode playback failed: " + path, e);
            }
            if (!stopped) main.post(onDone);
        }, "noor-adhan");
        t.start();
    }

    void stop() { stopped = true; }

    private void play(String path, AudioAttributes attrs) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec codec = null;
        AudioTrack track = null;
        try {
            ex.setDataSource(path);
            MediaFormat format = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat f = ex.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) { ex.selectTrack(i); format = f; break; }
            }
            if (format == null) throw new IllegalStateException("no audio track");
            String mime = format.getString(MediaFormat.KEY_MIME);
            codec = MediaCodec.createByCodecName(softwareDecoder(mime));
            codec.configure(format, null, null, 0);
            codec.start();
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean inputDone = false;
            int rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE);
            int channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
            while (!stopped) {
                if (!inputDone) {
                    int in = codec.dequeueInputBuffer(10000);
                    if (in >= 0) {
                        ByteBuffer buf = codec.getInputBuffer(in);
                        int n = ex.readSampleData(buf, 0);
                        if (n < 0) {
                            codec.queueInputBuffer(in, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            inputDone = true;
                        } else {
                            codec.queueInputBuffer(in, 0, n, ex.getSampleTime(), 0);
                            ex.advance();
                        }
                    }
                }
                int out = codec.dequeueOutputBuffer(info, 10000);
                if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat f = codec.getOutputFormat();
                    rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                } else if (out >= 0) {
                    if (info.size > 0) {
                        if (track == null) track = track(attrs, rate, channels);
                        ByteBuffer pcm = codec.getOutputBuffer(out);
                        byte[] chunk = new byte[info.size];
                        pcm.position(info.offset);
                        pcm.get(chunk);
                        track.write(chunk, 0, chunk.length);   // blocks at playback speed
                    }
                    codec.releaseOutputBuffer(out, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                }
            }
            if (track != null && !stopped) {
                // Let the last buffered half second play out before reporting the end.
                Thread.sleep(500);
            }
        } finally {
            if (track != null) { try { track.stop(); } catch (Exception ignored) { } track.release(); }
            if (codec != null) { try { codec.stop(); } catch (Exception ignored) { } codec.release(); }
            ex.release();
        }
    }

    private static AudioTrack track(AudioAttributes attrs, int rate, int channels) {
        int mask = channels == 1 ? AudioFormat.CHANNEL_OUT_MONO : AudioFormat.CHANNEL_OUT_STEREO;
        AudioFormat fmt = new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(rate).setChannelMask(mask).build();
        int min = AudioTrack.getMinBufferSize(rate, mask, AudioFormat.ENCODING_PCM_16BIT);
        AudioTrack t = new AudioTrack.Builder().setAudioAttributes(attrs).setAudioFormat(fmt)
                .setBufferSizeInBytes(Math.max(min * 4, 32768)).setTransferMode(AudioTrack.MODE_STREAM).build();
        t.play();
        return t;
    }

    /** Android's own decoder for the type (OMX.google.* or c2.android.*), else the first one there is. */
    private static String softwareDecoder(String mime) throws Exception {
        String any = null;
        for (MediaCodecInfo ci : new MediaCodecList(MediaCodecList.ALL_CODECS).getCodecInfos()) {
            if (ci.isEncoder()) continue;
            for (String type : ci.getSupportedTypes()) {
                if (!type.equalsIgnoreCase(mime)) continue;
                String name = ci.getName();
                if (name.startsWith("OMX.google.") || name.startsWith("c2.android.")) return name;
                if (any == null) any = name;
            }
        }
        if (any == null) throw new IllegalStateException("no decoder for " + mime);
        return any;
    }
}
