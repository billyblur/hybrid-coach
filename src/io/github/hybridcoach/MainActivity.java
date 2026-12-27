package io.github.hybridcoach;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import coach.core.Unit;

/** The screen. It listens to the recorder while it's in front and lets go when it isn't. */
public final class MainActivity extends Activity {
    /** the small ring stays away while this is */
    static volatile boolean front;

    private final Handler main = new Handler();
    private CoachView view;
    private SharedPreferences kept;
    private Ear ear;
    private String told, shown = ""; // about the lights
    private long shownAt;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        kept = Keep.prefs(this);
        view = new CoachView(this);
        Keep.load(kept, view.screens);
        told = view.screens.lamp();
        view.tapped = new Runnable() {
            @Override public void run() {
                if (view.screens.asked) {
                    view.screens.asked = false;
                    say("Saving…");
                    if (ear != null) ear.say("E " + view.screens.merge + " " + view.screens.heat + " " + view.screens.factor() + " " + view.screens.price / 100.0 + " " + (Unit.us ? 1 : 0));
                }
                Keep.save(kept, view.screens);
                if (ear != null && view.screens.connected) ear.say("K " + Keep.text(kept)); else kept.edit().putBoolean("unsent", true).apply();
                shown = "";
                String lamp = view.screens.lamp();
                if (ear != null && !lamp.equals(told)) { told = lamp; ear.say(lamp); }
            }
        };
        view.note = new CoachView.Note() { @Override public void say(String s) { if (ear != null && view.screens.connected) ear.say(s); } };
        view.trying = new Runnable() {
            @Override public void run() {
                String t = view.screens.trying();
                long now = android.os.SystemClock.elapsedRealtime();
                if (ear == null || t == null || t.equals(shown) || now - shownAt < 120) return;
                shown = t;
                shownAt = now;
                ear.say(t);
            }
        };
        setContentView(view);
        startService(new Intent(this, Side.class));
    }

    @Override protected void onResume() {
        super.onResume();
        front = true;
        ear = new Ear(main, view.screens, null) {
            @Override void heard() {
                view.invalidate();
                String t = view.screens.showing(); // the car's own light does what the picture does
                long now = android.os.SystemClock.elapsedRealtime();
                if (t == null || t.equals(shown) && now - shownAt < 1500) return;
                shown = t;
                shownAt = now;
                if (ear != null) ear.say(t);
            }
            @Override void saved(String answer) { say(about(answer)); }
            @Override void kept(String settings) {
                String tell = Keep.meet(MainActivity.this.kept, settings);
                if (tell != null) { say(tell); return; }
                Keep.load(MainActivity.this.kept, view.screens);
                told = view.screens.lamp();
            }
        };
        ear.start();
    }

    @Override protected void onPause() {
        super.onPause();
        front = false;
        ear.close();
        ear = null;
    }

    private final Runnable quiet = new Runnable() {
        @Override public void run() { view.screens.saying = ""; view.invalidate(); }
    };

    private void say(String s) {
        main.removeCallbacks(quiet);
        view.screens.saying = s;
        main.postDelayed(quiet, 10000);
        view.invalidate();
    }

    private static String about(String answer) {
        if (answer.equals("gone")) return "The recorder isn't running yet";
        if (answer.equals("nousb")) return "Plug in a USB stick first";
        if (answer.equals("failed")) return "Couldn't write to the stick";
        return "Saved " + answer + (answer.equals("1") ? " drive" : " drives") + ". Safe to unplug.";
    }
}
