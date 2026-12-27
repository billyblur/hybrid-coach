package io.github.hybridcoach;

import android.app.ActivityManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.PixelFormat;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import coach.core.Meter;
import coach.core.Trip;
import coach.core.Wire;
import coach.ui.Screens;
import java.util.List;
import java.util.Locale;

/** What works while another app is in front: the small ring, the engine tick, the goodbye summary, and where a drive starts and ends. */
public final class Side extends Service implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final String TAG = "HybridCoach";
    /** after a camera went away */
    private static final long LINGER = 2500;
    private long camera = -LINGER;
    /** until the car has been caught in reverse once: out of Park shown from the first speed, hidden again under the second */
    private static final double SHOW = 10, HIDE = 7;

    private final Handler main = new Handler();
    private final Screens screens = new Screens();
    private SharedPreferences kept;
    private WindowManager windows;
    private Ear ear;
    private int wide, high, bar; // bar: how high the car's own bar at the top is

    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent i, int flags, int id) { return START_STICKY; }

    @Override public void onCreate() {
        super.onCreate();
        kept = Keep.prefs(this);
        Keep.load(kept, screens);
        kept.registerOnSharedPreferenceChangeListener(this);
        chime = new Chime(this);
        windows = (WindowManager) getSystemService(WINDOW_SERVICE);
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        windows.getDefaultDisplay().getRealMetrics(m);
        wide = m.widthPixels;
        high = m.heightPixels;
        bar = high * 96 / 720; // measured in the car
        ear = new Ear(main, screens, "S") {
            @Override void heard() { Side.this.heard(); }
            @Override void finished() { if (screens.bye) goodbye(); }
            @Override void kept(String settings) {
                String tell = Keep.meet(Side.this.kept, settings);
                if (tell != null) say(tell);
                Keep.load(Side.this.kept, screens);
                say(screens.lamp());
            }
        };
        ear.start();
    }

    @Override public void onDestroy() {
        ear.close();
        chime.close();
        main.removeCallbacksAndMessages(null);
        kept.unregisterOnSharedPreferenceChangeListener(this);
        ring(false);
        away.run();
        follow(false);
        super.onDestroy();
    }

    @Override public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        if ("x".equals(key) || "y".equals(key)) return;
        int was = screens.tick, style = screens.look[0], size = screens.look[1], locked = screens.look[6];
        Keep.load(p, screens);
        if (screens.tick != was && screens.tick > 0) chime.knock(screens.tick); // so it's heard while choosing
        if (style != screens.look[0] || size != screens.look[1] || locked != screens.look[6]) ring(false); // it comes back in its new shape
    }

    private void heard() {
        Wire w = screens.now;
        boolean driving = w != null && w.flow != Meter.OFF;
        follow(driving && screens.places);
        boolean clear = driving && !camera(w) && (w.park == 1 || (w.camera == 0 && screens.reverseSeen) || w.speed >= (ring == null ? SHOW : HIDE));
        ring(clear && !MainActivity.front && (screens.over == 2 || (screens.over == 1 && carPlay())));
        if (ring != null) { ring.settle(); ring.invalidate(); }
        if (driving && screens.tick > 0) listenForFoot(w);
    }

    /** a camera is up, or was a moment ago */
    private boolean camera(Wire w) {
        long now = SystemClock.elapsedRealtime();
        if (w.camera > 0) camera = now;
        if (w.camera == 1 && !screens.reverseSeen) { // the car does say it, so it can be relied on from here on
            kept.edit().putBoolean("reverseSeen", true).apply();
            ear.say("K " + Keep.text(kept));
        }
        return now - camera < LINGER;
    }

    // ---- the ring

    private long looked;
    private boolean there;

    private boolean carPlay() {
        long now = SystemClock.elapsedRealtime();
        if (now - looked < 1000) return there;
        looked = now;
        try {
            List<ActivityManager.RunningTaskInfo> top = ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getRunningTasks(1);
            String name = top.isEmpty() ? "" : top.get(0).topActivity.getPackageName();
            there = name.contains(".dipo") || name.equals("com.google.android.projection.sink"); // CarPlay, Android Auto
        } catch (RuntimeException e) {
            there = false;
        }
        return there;
    }

    private Ring ring;
    private boolean refused;

    private WindowManager.LayoutParams place(int w, int h) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, h, WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT); // the whole screen, not only what's under the car's bar
        p.gravity = Gravity.TOP | Gravity.LEFT;
        return p;
    }

    /** over CarPlay it can go all the way up; the car's own screens have their bar there, and it would be behind that */
    private int top() { return carPlay() ? 0 : bar; }
    /** where it was put, as far as that's free now. What's kept counts from under the bar, as it did before it could go higher */
    private int spot(int h) { return Math.max(top(), Math.min(high - h, bar + kept.getInt("y", (high - h) / 2 - bar))); }

    private void ring(boolean on) {
        if (on == (ring != null) || (on && refused)) return;
        if (on) {
            int w = (int) Math.round(screens.miniW() * screens.miniScale(wide)), h = (int) Math.round(screens.miniH() * screens.miniScale(wide));
            Ring r = new Ring(this);
            r.at = place(w, h);
            if (screens.look[6] == 1) r.at.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE; // what's under it gets the touches
            r.at.x = Math.max(0, Math.min(wide - w, kept.getInt("x", wide - w - 24)));
            r.at.y = spot(h);
            try {
                windows.addView(r, r.at);
                ring = r;
            } catch (RuntimeException e) { // not allowed here: don't try 5 times a second
                refused = true;
                Log.w(TAG, "ring: " + e);
            }
        } else {
            try { windows.removeView(ring); } catch (RuntimeException e) { }
            ring = null;
        }
    }

    private final class Ring extends View {
        private final Brush brush = new Brush();
        WindowManager.LayoutParams at;
        private float x0, y0;
        private int ax, ay;
        private boolean moved, down;

        Ring(Context c) { super(c); }

        /** CarPlay came or went */
        void settle() {
            if (down || getHeight() == 0) return;
            int y = spot(getHeight());
            if (y == at.y) return;
            at.y = y;
            windows.updateViewLayout(this, at);
        }

        @Override protected void onDraw(Canvas c) {
            Wire w = screens.now;
            double goal = Math.min(1, CoachView.wanted(w)), foot = w == null || Double.isNaN(w.pedal) ? 0 : w.pedal;
            screens.ring += (goal - screens.ring) * 0.4;
            screens.pedal += (foot - screens.pedal) * 0.5;
            float k = (float) (getWidth() / screens.miniW());
            brush.canvas = c;
            brush.scale = k;
            c.scale(k, k);
            screens.mini(brush);
            if (screens.turning()) postInvalidateDelayed(33);
            else if (Math.abs(goal - screens.ring) > 0.01 || Math.abs(foot - screens.pedal) > 0.5) postInvalidateDelayed(50);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    x0 = e.getRawX(); y0 = e.getRawY(); ax = at.x; ay = at.y; moved = false; down = true;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (!moved && Math.abs(e.getRawX() - x0) < 20 && Math.abs(e.getRawY() - y0) < 20) return true;
                    moved = true;
                    at.x = Math.max(0, Math.min(wide - getWidth(), ax + (int) (e.getRawX() - x0)));
                    at.y = Math.max(top(), Math.min(high - getHeight(), ay + (int) (e.getRawY() - y0)));
                    if (ring == this) windows.updateViewLayout(this, at);
                    return true;
                case MotionEvent.ACTION_UP:
                    down = false;
                    if (moved) {
                        kept.edit().putInt("x", at.x).putInt("y", at.y - bar).apply();
                        ear.say("K " + Keep.text(kept));
                    }
                    else startActivity(new Intent(Side.this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    down = false;
                    return true;
                default:
                    return true;
            }
        }
    }

    // ---- the goodbye

    private View card;

    private final Runnable away = new Runnable() {
        @Override public void run() {
            if (card == null) return;
            try { windows.removeView(card); } catch (RuntimeException e) { }
            card = null;
        }
    };

    private void goodbye() {
        final Trip t = screens.latest();
        if (t == null) return;
        away.run();
        main.removeCallbacks(away);
        final float k = Math.min(1, Math.min(wide / 1000f, high / 520f));
        final Brush brush = new Brush();
        final long until = SystemClock.elapsedRealtime() + Screens.STAYS;
        View v = new View(this) {
            @Override protected void onDraw(Canvas c) {
                brush.canvas = c;
                c.scale(k, k);
                screens.goodbye(brush, t, until - SystemClock.elapsedRealtime());
                if (card == this) postInvalidateDelayed(80);
            }
            @Override public boolean onTouchEvent(MotionEvent e) {
                main.removeCallbacks(away);
                main.post(away); // any touch, on it or beside it, as soon as it comes
                return true;
            }
        };
        WindowManager.LayoutParams p = place((int) (900 * k), (int) (Screens.GOODBYE * k));
        p.gravity = Gravity.CENTER;
        p.flags |= WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
        // once the car is off the head unit can have something of its own over everything, which takes the touches: go above it if that's allowed
        for (int type : new int[] { WindowManager.LayoutParams.TYPE_SYSTEM_ERROR, WindowManager.LayoutParams.TYPE_SYSTEM_ALERT }) {
            p.type = type;
            try {
                windows.addView(v, p);
                card = v;
                main.postDelayed(away, Screens.STAYS);
                v.invalidate();
                return;
            } catch (RuntimeException e) {
                Log.w(TAG, "goodbye: " + e);
            }
        }
    }

    // ---- the tick

    private boolean armed = true;
    private long ticked;
    private Chime chime;

    private void listenForFoot(Wire w) {
        if (Double.isNaN(w.pedal)) return;
        if (w.engine || w.pedal < w.limit * 0.65) { armed = !w.engine; return; }
        if (!armed || w.speed < 5 || w.pedal < w.limit * 0.84) return;
        armed = false;
        long now = SystemClock.elapsedRealtime();
        if (now - ticked < 5000) return;
        ticked = now;
        chime.knock(screens.tick);
    }

    // ---- where

    private boolean following;

    private final LocationListener where = new LocationListener() {
        @Override public void onLocationChanged(Location l) {
            if (l != null && (l.getLatitude() != 0 || l.getLongitude() != 0)) ear.say(String.format(Locale.US, "G %.5f %.5f", l.getLatitude(), l.getLongitude()));
        }
        @Override public void onStatusChanged(String p, int s, Bundle b) { }
        @Override public void onProviderEnabled(String p) { }
        @Override public void onProviderDisabled(String p) { }
    };

    private void follow(boolean on) {
        if (on == following) return;
        following = on;
        try {
            LocationManager m = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (on) m.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000, 0, where); else m.removeUpdates(where);
        } catch (RuntimeException e) { // no GPS for apps on this unit
            Log.w(TAG, "where: " + e);
        }
    }
}
