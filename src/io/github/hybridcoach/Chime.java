package io.github.hybridcoach;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;

/**
 * The knock before the engine starts. On this head unit Android can play all it wants, the amplifier only lets a sound through that was
 * announced to the car's own audio service (com.hkmc.media.MicomAudioManager), the way its message tone is. So: announce, wait for
 * the amplifier, knock twice, and say it's over. Media goes on meanwhile. Without that service it just plays.
 */
final class Chime {
    private static final String TAG = "HybridCoach";
    private static final int TONE = 1000, ROUTE = 4, GUIDANCE = 0x27; // an alert, by the speech route, as loud as the car's voice guidance
    private static final int EVERYWHERE = 4, BESIDE_MEDIA = 3;        // the place and the priority that were heard over music on the Elantra
    private static final int RATE = 44100, WAIT = 180, LONG = 420;    // ms

    private final Context app;
    private final Handler hand;
    private final HandlerThread thread = new HandlerThread("chime");
    private Object micom;
    private int stream = -1;
    private boolean looked, open;
    private AudioTrack track;
    private int made = -1;

    Chime(Context c) {
        app = c.getApplicationContext();
        thread.start();
        hand = new Handler(thread.getLooper());
    }

    /** 1 soft, 2 loud. Never holds anyone up */
    void knock(final int loud) {
        hand.post(new Runnable() { @Override public void run() { play(loud); } });
    }

    void close() {
        hand.removeCallbacksAndMessages(null);
        hand.post(new Runnable() { @Override public void run() { shut.run(); if (track != null) track.release(); track = null; thread.quit(); } });
    }

    private void play(int loud) {
        try {
            hand.removeCallbacks(shut);
            boolean first = !open;
            announce();
            if (first && open) Thread.sleep(WAIT);
            if (track == null || made != loud) {
                if (track != null) track.release();
                track = knocks(loud);
                made = loud;
            } else {
                track.stop();
                track.reloadStaticData();
            }
            track.play();
            hand.postDelayed(shut, LONG + 500);
        } catch (Exception e) {
            Log.w(TAG, "chime: " + e);
        }
    }

    private static AudioTrack knocks(int loud) {
        int n = RATE * LONG / 1000;
        short[] s = new short[n * 2];
        double k = loud == 2 ? 0.95 : 0.45;
        for (int i = 0; i < n; i++) { // two wooden knocks, the second a little higher
            double v = 0;
            for (int j = 0; j < 2; j++) {
                double t = i / (double) RATE - j * 0.13, f = j == 0 ? 880 : 1180;
                if (t >= 0) v += Math.exp(-t * 26) * Math.min(1, t * 700) * (0.7 * Math.sin(2 * Math.PI * f * t) + 0.3 * Math.sin(4 * Math.PI * f * t));
            }
            s[2 * i] = s[2 * i + 1] = (short) (32767 * k * Math.max(-1, Math.min(1, v)));
        }
        AudioTrack t = new AudioTrack(AudioManager.STREAM_NOTIFICATION, RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT, s.length * 2, AudioTrack.MODE_STATIC);
        t.write(s, 0, s.length);
        return t;
    }

    // ---- the car's audio service

    private void announce() {
        if (!looked) {
            looked = true;
            try {
                micom = Class.forName("com.hkmc.media.MicomAudioManager").getConstructor(Context.class).newInstance(app);
                stream = (Integer) micom.getClass().getMethod("createStreamType", String.class, int.class, int.class).invoke(micom, app.getPackageName(), ROUTE, TONE);
                mix();
                call("setStreamTypeVolumeGroup", stream, GUIDANCE);
            } catch (Throwable e) {
                Log.w(TAG, "chime: no audio service here: " + e);
                micom = null;
            }
        }
        if (micom == null || stream < 0) return;
        AudioManager a = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        int is = a.getStreamVolume(AudioManager.STREAM_NOTIFICATION), max = a.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION);
        if (is == 0 && max > 0) a.setStreamVolume(AudioManager.STREAM_NOTIFICATION, Math.max(1, max * 2 / 3), 0);
        if (open) return;
        Object r = call("startAudio", stream);
        mix(); // starting can set it back
        try { micom.getClass().getMethod("hideVolumeDisplay", boolean.class).invoke(micom, true); } catch (Throwable e) { }
        open = true;
        Log.i(TAG, "chime: stream " + stream + " started " + r + ", volume " + is + "/" + max);
    }

    private final Runnable shut = new Runnable() {
        @Override public void run() {
            if (open) call("endAudio", stream);
            open = false;
        }
    };

    private Object call(String name, int... a) {
        try {
            Class<?>[] c = new Class<?>[a.length];
            Object[] v = new Object[a.length];
            for (int i = 0; i < a.length; i++) { c[i] = int.class; v[i] = a[i]; }
            return micom.getClass().getMethod(name, c).invoke(micom, v);
        } catch (Throwable e) {
            Log.w(TAG, "chime: " + name + " " + e);
            return null;
        }
    }

    private void mix() {
        try {
            Object p = micom.getClass().getMethod("getStreamTypeParameter", int.class).invoke(micom, stream);
            if (p == null) return;
            Class<?> c = p.getClass();
            c.getMethod("setSoundPosition", int.class).invoke(p, EVERYWHERE);
            c.getMethod("setSoundPriority", int.class).invoke(p, BESIDE_MEDIA);
            try {
                c.getMethod("setMuteMain", boolean.class).invoke(p, false);
                c.getMethod("setForcedAVUnmute", boolean.class).invoke(p, true);
            } catch (Throwable e) { }
            micom.getClass().getMethod("setStreamTypeParameter", int.class, c).invoke(micom, stream, p);
        } catch (Throwable e) {
            Log.w(TAG, "chime: mix " + e);
        }
    }
}
