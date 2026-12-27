package io.github.hybridcoach;

import android.content.Context;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import coach.core.Meter;
import coach.core.Wire;
import coach.ui.Screens;

/** Shows the pages, scaled to whatever room the head unit gives, and passes taps on. */
final class CoachView extends View {
    final Screens screens = new Screens();
    Runnable tapped;
    /** told how quickly it draws, for the check on the USB stick */
    interface Note { void say(String s); }
    Note note;
    private long last, drawn, slowest, nano, slowNano, spoke;
    private int n, times;
    private boolean turned;
    private void timed(long from, long nanos) {
        boolean live = screens.page == Screens.LIVE && screens.setup <= 0, turning = live && screens.turning();
        if (turned && live) { long d = from - last; n++; drawn += d; slowest = Math.max(slowest, d); }
        if (turned && !turning && n > 2 && note != null) note.say("P switch to theme " + screens.shown() + ", layout " + screens.layout + ": " + n + " pictures, one every " + drawn / n + " ms, longest wait " + slowest + " ms");
        if (!turning) { n = 0; drawn = slowest = 0; }
        turned = turning;
        last = from;
        if (!live || turning) return;
        times++; nano += nanos; slowNano = Math.max(slowNano, nanos);
        if (times < 200 || from - spoke < 60000) return;
        if (note != null) note.say("P live in theme " + screens.shown() + ", layout " + screens.layout + ": " + nano / times / 10000 / 100.0 + " ms a picture, slowest " + slowNano / 1000000 + " ms");
        spoke = from; times = 0; nano = slowNano = 0;
    }
    private final Brush brush = new Brush();
    private float downX, downY;

    CoachView(Context c) {
        super(c);
    }

    private float scale() { return Math.min(getWidth() / 1920f, getHeight() / 624f); }
    private float left() { return (getWidth() - 1920 * scale()) / 2; }

    /** where the ring is heading: motor effort, how hard it slows down, or your foot */
    static double wanted(Wire w) {
        if (w == null) return 0;
        switch (w.flow) {
            case Meter.ELECTRIC: return Math.max(0, w.motor) / 26.0;
            case Meter.BRAKING: case Meter.SHARED: return Double.isNaN(w.accel) ? 0.1 : Math.max(0.05, -w.accel / 0.3);
            case Meter.GAS: case Meter.BOTH: case Meter.CHARGING: return Double.isNaN(w.pedal) ? 0.3 : Math.max(0.08, w.pedal / 60);
            default: return 0;
        }
    }

    @Override protected void onDraw(Canvas c) {
        float k = scale();
        if (k <= 0) return;
        long from = SystemClock.uptimeMillis(), nanos = System.nanoTime();
        Wire w = screens.now;
        double ring = Math.min(1, wanted(w)), pedal = w == null || Double.isNaN(w.pedal) ? 0 : w.pedal;
        screens.ring += (ring - screens.ring) * 0.3;
        screens.pedal += (pedal - screens.pedal) * 0.4;
        screens.today = System.currentTimeMillis();
        c.drawColor(0xff0a0d12);
        brush.canvas = c;
        brush.scale = k;
        int save = c.save();
        c.translate(left(), 0);
        c.scale(k, k);
        screens.side = left() / k;
        screens.draw(brush, getHeight() / k);
        c.restoreToCount(save);
        timed(from, System.nanoTime() - nanos);
        if (screens.page == Screens.CAR || screens.page == Screens.SERVICE || screens.menu || screens.moving()) postInvalidateDelayed(screens.moving() ? 60 : 1000); // "tap again" and the menu go away by themselves
        if (screens.turning()) postInvalidateDelayed(20);
        // glide to the new place, then rest until the next reading
        if (screens.page == Screens.LIVE && (Math.abs(ring - screens.ring) > 0.004 || Math.abs(pedal - screens.pedal) > 0.3)) postInvalidateDelayed(33);
    }

    private boolean sliding;
    Runnable trying; // told while a finger is on a colour

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = (e.getX() - left()) / scale(), y = e.getY() / scale();
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX(); downY = e.getY();
                sliding = screens.press(x, y);
                if (sliding) { invalidate(); if (trying != null) trying.run(); }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (sliding) { screens.slide(x); invalidate(); if (trying != null) trying.run(); }
                return true;
            case MotionEvent.ACTION_UP:
                if (sliding || (Math.abs(e.getX() - downX) < 60 && Math.abs(e.getY() - downY) < 60 && screens.tap(x, y))) {
                    if (sliding && trying != null) postDelayed(trying, 130); // where it was let go
                    if (tapped != null) tapped.run();
                    invalidate();
                }
                sliding = false;
                return true;
            default:
                sliding = false;
                return true;
        }
    }
}
