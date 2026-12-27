package io.github.hybridcoach;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import coach.core.Unit;
import coach.core.Wheel;
import coach.ui.Screens;
import java.util.Map;
import java.util.TreeMap;

/** The settings, kept for the screen and for the part that works in the background. */
final class Keep {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("screen", Context.MODE_PRIVATE); }

    static void load(SharedPreferences p, Screens s) {
        s.electric = p.getBoolean("electric", false);
        s.merge = p.getInt("merge", s.merge);
        s.heat = p.getInt("heat", s.heat);
        s.main = Screens.gauge(p.getInt("main", p.getBoolean("speed", true) ? Screens.SPEED : Screens.NONE), Screens.SPEED); // only yes or no until 2.0.0
        s.second = Screens.gauge(p.getInt("second", Screens.NONE), Screens.NONE);
        s.climate(p.getBoolean("climate", true)); // all there was to choose until 2.9.7
        s.deck(p.getString("deck", ""));
        s.band = p.getBoolean("band", false);
        for (int i = 0; i < s.classic.length; i++) s.classic[i] = p.getInt("color" + i, s.classic[i]);
        s.sets(p.getString("sets", ""));
        String[] own = p.getString("made", "").split(",");
        if (own.length == s.made.length) for (int i = 0; i < own.length; i++) try { s.make(i, Integer.parseInt(own[i])); } catch (NumberFormatException e) { }
        s.dressed(p.getString("dressed", ""));
        s.layout = Math.max(0, Math.min(Screens.ALONE, p.getInt("layout", Screens.BESIDE)));
        Unit.us = p.contains("us") ? p.getBoolean("us", false) : Unit.american(Build.PRODUCT);
        s.price = p.getFloat("litre", p.getInt("price", 0)); // whole cents until 1.7.0
        if (s.price < 20) s.price = Unit.us ? Screens.US_PRICE : 140;
        s.compare = p.getFloat("other", p.getInt("compare", 69));
        s.tank = p.getFloat("holds", p.getInt("tank", 420));
        s.over = p.getInt("over", s.over);
        s.tick = p.getInt("tick", s.tick);
        s.bye = p.getBoolean("bye", true);
        s.strong = p.getBoolean("strong", false);
        s.places = p.getBoolean("places", false);
        s.lights = p.getBoolean("lights", false);
        s.lightPace = Math.max(0, Math.min(2, p.getInt("lightPace", 1)));
        s.lightLevel = Math.max(0, Math.min(10, p.getInt("lightLevel", s.lights ? 10 : 0)));
        s.reverseSeen = p.getBoolean("reverseSeen", false);
        for (int i = 0; i < s.look.length; i++) s.look(i, p.getInt("look" + i, s.look[i]));
        s.fullAt = p.getFloat("fullAt", 0);
        s.seen.clear();
        for (String x : p.getString("dash", "").split(";")) {
            String[] v = x.split(":");
            try {
                double[] d = v.length != 3 ? null : new double[] { Double.parseDouble(v[0]), Double.parseDouble(v[1]), Double.parseDouble(v[2]) };
                if (d != null && d[0] > 0 && d[1] > 0 && d[2] > 0.5) s.seen.add(d);
            } catch (NumberFormatException e) { }
        }
        s.pumped.clear();
        for (String x : p.getString("pumped", "").split(";")) {
            String[] v = x.split(":");
            try {
                if (v.length == 2) s.pumped.put(Long.parseLong(v[0]), Double.parseDouble(v[1]));
            } catch (NumberFormatException e) { }
        }
        s.theme(p.getInt("theme", 0));
        s.match = p.getBoolean("match", false);
        s.smart = Math.max(0, Math.min(2, p.getInt("smart", 0)));
        Wheel.read(p.getString("taught", ""), s.taught);
        s.codes(p.getString("codes", ""));
        s.service.read(p.getString("service", ""));
        s.byMode = p.getBoolean("byMode", false);
        for (int i = 0; i < 3; i++) s.modes[i] = Math.max(0, Math.min(Wheel.ALL - 1, p.getInt("mode" + i, s.modes[i])));
        s.setup = p.getInt("setup", p.contains("merge") ? 0 : -1); // whoever had it before isn't asked
        for (int i = 0; i < 3; i++) s.saved[i] = p.getString("saved" + i, "");
        s.styled = p.getBoolean("styled", false);
        s.style = Math.max(0, Math.min(5, p.getInt("style", s.style)));
        s.lightSpeed = Math.max(0, Math.min(2, p.getInt("lightSpeed", 1)));
        for (int i = 0; i < 2; i++) s.pair[i] = Math.max(0, Math.min(Wheel.ALL - 1, p.getInt("pair" + i, s.pair[i])));
        s.holidays = p.getBoolean("holidays", false);
        s.brought = p.getBoolean("brought", false);
        s.changed();
    }

    /** everything as one line: "i.merge=5 b.speed=true ..." */
    static String text(SharedPreferences p) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, ?> x : new TreeMap<String, Object>(p.getAll()).entrySet()) {
            Object v = x.getValue();
            char type = v instanceof Integer ? 'i' : v instanceof Boolean ? 'b' : v instanceof Float ? 'f' : v instanceof String ? 's' : 0;
            if (type == 0 || x.getKey().equals("unsent")) continue;
            b.append(b.length() == 0 ? "" : " ").append(type).append('.').append(x.getKey()).append('=').append(v);
        }
        return b.toString();
    }

    /**
     * What the recorder has kept, on every connection. It wins, because an update of the package wipes the app's own copy; unless
     * something was changed here while the recorder couldn't be told. Returns what to tell it, or null.
     */
    static String meet(SharedPreferences p, String kept) {
        String mine = text(p);
        if (kept.equals("-") || p.getBoolean("unsent", false)) {
            p.edit().putBoolean("unsent", false).apply();
            return mine.length() == 0 ? null : "K " + mine;
        }
        if (kept.equals(mine)) return null;
        SharedPreferences.Editor e = p.edit();
        for (String x : kept.split(" ")) {
            int eq = x.indexOf('=');
            if (eq < 3) continue;
            String key = x.substring(2, eq), v = x.substring(eq + 1);
            try {
                switch (x.charAt(0)) {
                    case 'i': e.putInt(key, Integer.parseInt(v)); break;
                    case 'b': e.putBoolean(key, v.equals("true")); break;
                    case 'f': e.putFloat(key, Float.parseFloat(v)); break;
                    case 's': e.putString(key, v); break;
                    default:
                }
            } catch (NumberFormatException notOne) { }
        }
        e.apply();
        return null;
    }

    static void save(SharedPreferences p, Screens s) {
        SharedPreferences.Editor e = p.edit();
        e.putBoolean("electric", s.electric).putInt("merge", s.merge).putInt("heat", s.heat).putInt("main", s.main).putInt("second", s.second).putBoolean("climate", s.deck[5] == Screens.AIR).putString("deck", s.deck()).putBoolean("band", s.band);
        for (int i = 0; i < s.classic.length; i++) e.putInt("color" + i, s.classic[i]);
        StringBuilder own = new StringBuilder();
        for (int k : s.made) own.append(own.length() == 0 ? "" : ",").append(k);
        e.putString("sets", s.sets()).putString("made", own.toString()).putString("dressed", Wheel.text(s.dressed)).putInt("layout", s.layout);
        e.putBoolean("us", Unit.us).putFloat("litre", (float) s.price).putFloat("other", (float) s.compare).putFloat("holds", (float) s.tank).putInt("over", s.over).putInt("tick", s.tick);
        for (int i = 0; i < s.look.length; i++) e.putInt("look" + i, s.look[i]);
        e.putBoolean("bye", s.bye).putBoolean("strong", s.strong).putBoolean("places", s.places).putBoolean("lights", s.lights).putInt("lightPace", s.lightPace).putInt("lightLevel", s.lightLevel).putFloat("fullAt", (float) s.fullAt);
        StringBuilder b = new StringBuilder();
        for (Map.Entry<Long, Double> x : s.pumped.entrySet()) b.append(x.getKey()).append(':').append(x.getValue()).append(';');
        e.putString("pumped", b.toString());
        b.setLength(0);
        for (double[] d : s.seen) b.append(String.format(java.util.Locale.US, "%.1f:%.1f:%.3f;", d[0], d[1], d[2]));
        e.putString("dash", b.toString());
        e.putString("service", s.service.text());
        e.putInt("theme", s.theme).putBoolean("match", s.match).putInt("smart", s.smart).putString("taught", Wheel.text(s.taught)).putString("codes", s.codes()).putBoolean("byMode", s.byMode);
        for (int i = 0; i < 3; i++) e.putInt("mode" + i, s.modes[i]);
        e.putInt("setup", s.setup);
        for (int i = 0; i < 3; i++) e.putString("saved" + i, s.saved[i]);
        e.putBoolean("styled", s.styled).putInt("style", s.style).putInt("lightSpeed", s.lightSpeed).putInt("pair0", s.pair[0]).putInt("pair1", s.pair[1]).putBoolean("holidays", s.holidays).putBoolean("brought", s.brought);
        e.apply();
    }
}
