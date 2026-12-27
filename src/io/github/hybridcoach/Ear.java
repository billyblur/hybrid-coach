package io.github.hybridcoach;

import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.os.Handler;
import android.os.SystemClock;
import coach.core.Trip;
import coach.core.Wire;
import coach.ui.Screens;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/** Listens to the recorder and keeps a set of pages up to date, on the main thread. Connects again by itself until it's closed. */
class Ear extends Thread {
    private final Handler main;
    private final Screens screens;
    private final String hello; // the first thing to say, or null
    private volatile boolean stopped;
    private volatile LocalSocket socket;

    Ear(Handler main, Screens screens, String hello) {
        super("ear");
        this.main = main;
        this.screens = screens;
        this.hello = hello;
    }

    /** something new; on the main thread */
    void heard() { }
    /** a drive was just finished and kept */
    void finished() { }
    /** the settings the recorder kept, or "-" */
    void kept(String settings) { }
    /** how saving to USB went */
    void saved(String answer) { }

    void close() {
        stopped = true;
        shut();
    }

    private void shut() {
        LocalSocket s = socket;
        // shutting it down wakes a read that waits; close alone doesn't on this Android
        if (s != null) {
            try { s.shutdownInput(); } catch (IOException e) { }
            try { s.close(); } catch (IOException e) { }
        }
    }

    void say(final String words) {
        final LocalSocket s = socket;
        new Thread("say") {
            @Override public void run() {
                try {
                    synchronized (Ear.this) { s.getOutputStream().write((words + "\n").getBytes("UTF-8")); }
                } catch (Exception e) { // the recorder isn't there
                    if (words.startsWith("E")) post(new Runnable() { @Override public void run() { saved("gone"); } });
                }
            }
        }.start();
    }

    private void post(final Runnable r) {
        main.post(new Runnable() {
            @Override public void run() {
                if (stopped) return;
                if (r != null) r.run();
                heard();
            }
        });
    }

    @Override public void run() {
        while (!stopped) {
            try {
                listen();
            } catch (IOException e) { // not up yet, or restarted
            }
            shut();
            post(new Runnable() {
                @Override public void run() { screens.connected = false; screens.now = null; screens.current = null; }
            });
            if (!stopped) SystemClock.sleep(1000);
        }
    }

    private void listen() throws IOException {
        LocalSocket s = new LocalSocket();
        socket = s;
        s.connect(new LocalSocketAddress(Wire.SOCKET));
        if (hello != null) s.getOutputStream().write((hello + "\n").getBytes("UTF-8"));
        BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"), 8192);
        final List<Trip> first = new ArrayList<Trip>();
        boolean greeted = false;
        Trip current = null;
        for (String l; !stopped && (l = in.readLine()) != null; ) {
            if (l.startsWith("T ")) {
                final Trip t = Trip.parse(l.substring(2));
                if (t == null) continue;
                if (!greeted) first.add(t);
                else post(new Runnable() {
                    @Override public void run() {
                        List<Trip> all = screens.trips;
                        if (!all.isEmpty() && all.get(all.size() - 1).line().equals(t.line())) return;
                        all.add(t);
                        screens.current = null; // it's this one
                        screens.changed();
                        finished();
                    }
                });
            } else if (l.equals(".")) {
                greeted = true;
                post(new Runnable() {
                    @Override public void run() { screens.trips.clear(); screens.trips.addAll(first); screens.changed(); screens.connected = true; }
                });
            } else if (l.startsWith("X ")) {
                final String answer = l.substring(2);
                post(new Runnable() { @Override public void run() { saved(answer); } });
            } else if (l.startsWith("K ")) {
                final String settings = l.substring(2);
                post(new Runnable() { @Override public void run() { kept(settings); } });
            } else if (l.startsWith("H ")) {
                final String state = l.substring(2);
                if (!state.equals(screens.lightState)) post(new Runnable() { @Override public void run() { screens.lightState = state; } });
            } else if (l.startsWith("R ")) {
                try { screens.race = Double.parseDouble(l.substring(2)); } catch (NumberFormatException e) { }
            } else if (l.startsWith("Y ")) {
                final String studio = l.substring(2);
                if (!studio.equals(screens.studio)) post(new Runnable() { @Override public void run() { screens.studio = studio; } });
            } else if (l.startsWith("C ")) {
                current = Trip.parse(l.substring(2));
            } else if (l.startsWith("L ")) {
                final Wire w = Wire.parse(l);
                final Trip c = current;
                if (w != null) post(new Runnable() {
                    @Override public void run() { screens.now = w; screens.current = c; }
                });
            }
        }
    }
}
