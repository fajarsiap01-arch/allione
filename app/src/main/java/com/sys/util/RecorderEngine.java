package com.sys.util;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.media.projection.MediaProjection;
import android.os.Environment;
import android.util.DisplayMetrics;
import android.view.Surface;
import android.view.WindowManager;

import java.io.File;
import java.nio.ByteBuffer;

public class RecorderEngine {

    private final Context ctx;
    private MediaProjection projection;
    private VirtualDisplay vd;
    private MediaCodec codec;
    private Surface surface;
    private MediaMuxer muxer;
    private int track = -1;
    private boolean running = false;
    private boolean muxerStarted = false;

    public RecorderEngine(Context c) { ctx = c; }

    public void start(MediaProjection mp, int targetRes, int fps, int bitrate) {
        this.projection = mp;

        DisplayMetrics dm = new DisplayMetrics();
        ((WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE))
                .getDefaultDisplay().getRealMetrics(dm);

        int dstW;
        switch (targetRes) {
            case 144:  dstW = 256;  break;
            case 240:  dstW = 426;  break;
            case 360:  dstW = 640;  break;
            case 1080: dstW = 1920; break;
            default:   dstW = 1280; // 720
        }
        float aspect = (float) dm.widthPixels / dm.heightPixels;
        int dstH = Math.round(dstW / aspect);
        dstW += dstW % 2;
        dstH += dstH % 2;

        try {
            MediaFormat fmt = MediaFormat.createVideoFormat("video/avc", dstW, dstH);
            fmt.setInteger(MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
            fmt.setInteger(MediaFormat.KEY_BIT_RATE, bitrate);
            fmt.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
            fmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);

            codec = MediaCodec.createEncoderByType("video/avc");
            codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            surface = codec.createInputSurface();
            codec.start();

            vd = projection.createVirtualDisplay("Rec", dstW, dstH, dm.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC, surface, null, null);

            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_MOVIES), "SystemUtility");
            dir.mkdirs();
            File out = new File(dir, "rec_" + System.currentTimeMillis() + ".mp4");
            muxer = new MediaMuxer(out.getAbsolutePath(),
                    MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            running = true;

            new Thread(this::pump).start();
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    private void pump() {
        MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
        while (running) {
            try {
                int idx = codec.dequeueOutputBuffer(bi, 10000);
                if (idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        track = muxer.addTrack(codec.getOutputFormat());
                        muxer.start();
                        muxerStarted = true;
                    }
                } else if (idx >= 0) {
                    ByteBuffer buf = codec.getOutputBuffer(idx);
                    if (buf != null && bi.size > 0
                            && (bi.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        buf.position(bi.offset);
                        buf.limit(bi.offset + bi.size);
                        if (muxerStarted) muxer.writeSampleData(track, buf, bi);
                    }
                    codec.releaseOutputBuffer(idx, false);
                }
            } catch (Throwable t) {
                break;
            }
        }
    }

    public void stop() {
        running = false;
        try { if (codec != null) codec.stop(); } catch (Exception ignored) {}
        try { if (codec != null) codec.release(); } catch (Exception ignored) {}
        try { if (vd != null) vd.release(); } catch (Exception ignored) {}
        try { if (surface != null) surface.release(); } catch (Exception ignored) {}
        try { if (muxerStarted && muxer != null) muxer.stop(); } catch (Exception ignored) {}
        try { if (muxer != null) muxer.release(); } catch (Exception ignored) {}
        try { if (projection != null) projection.stop(); } catch (Exception ignored) {}
    }
}