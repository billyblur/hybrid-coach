import coach.core.*; import java.util.*; import java.io.*;
public class Units {
    static Trip t(long start, double km, double fuel, double f0, double f1) { Trip t = new Trip(); t.start = start; t.end = start + 600000; t.sec = 600; t.km = km; t.fuel = fuel; t.fuel0 = f0; t.fuel1 = f1; return t; }
    static void ok(boolean b, String s) { System.out.println((b ? "ok   " : "FAIL ") + s); }
    public static void main(String[] a) throws Exception {
        List<Trip> all = new ArrayList<Trip>(); long H = 3600000;
        all.add(t(H, 10, 0.5, 100, 99)); all.add(t(2 * H, 300, 14, 99, 66)); all.add(t(3 * H, 300, 14, 66, 33)); all.add(t(4 * H, 20, 1, 99, 97));
        Map<Long, Double> typed = new HashMap<Long, Double>(); Costs c = new Costs(all, typed, 0, 42);
        ok(c.fills.size() == 1 && Math.abs(c.guess(c.fills.get(0)) - 27.7) < 0.1, "one fill-up seen, gauge guess " + c.guess(c.fills.get(0)) + " L; range " + Math.round(c.range()) + " km at " + c.recent);
        all.add(t(5 * H, 600, 28, 97, 31)); all.add(t(6 * H, 5, 0.2, 98, 98)); typed.put(6 * H, 30.45); c = new Costs(all, typed, 0, 42);
        ok(c.fills.size() == 2 && Math.abs(c.factor - 1.05) < 0.001, "pumped 30.45 L for 29 thought: correction " + c.factor);
        Trip x = t(1, 5, 1, 50, 49), y = t(2, 5.5, 1, 50, 49); x.lat0 = 43.25; x.lon0 = -79.87; x.lat1 = 43.3; x.lon1 = -79.8; y.lat0 = 43.2515; y.lon0 = -79.871; y.lat1 = 43.301; y.lon1 = -79.801;
        ok(Trip.sameWay(x, y), "same way"); y.lat1 = 43.31; ok(!Trip.sameWay(x, y), "another place"); ok(x.line().equals(Trip.parse(x.line()).line()), "line back the same: " + x.line());
        ok(Trip.parse("v1 1798235743222 818.1 6.102 3.398 0.925 0.3226 0.2364 1.858 43.50 12.50 244.1 6 2 2 0").fuel0 == -1, "old line"); ok(new Costs(new ArrayList<Trip>(), typed, 0, 42).level == -1, "nothing yet");
        String csv = Csv.of(all, false, 1, 1.4, false); String[] h = csv.split("\r\n"); ok(h[0].split(",").length == h[1].split(",", -1).length, "table columns " + h[0].split(",").length); ok(!csv.contains("43.2"), "no places in the table");
        String usa = Csv.of(all, false, 1, 1.4, true); String[] u = usa.split("\r\n"); ok(u[0].split(",").length == h[0].split(",").length && !u[0].contains("km") && !u[0].contains("litres"), "US table: " + u[0].substring(0, 120)); System.out.println(h[2] + "\n" + u[2]);
        for (String q : new String[] { "wp_daudioplus_cn7hevpe_ca:false", "wp_daudioplus_cn7hevpe_us:true", "cvev_us:true", "wp_daudioplus_cn7hevpe_usa:true", "wp_daudioplus_cn7hevpe_kr:false", "wp_usb_ca:false" }) { String[] v = q.split(":"); ok(Unit.american(v[0]) == v[1].equals("true"), q); }
        Unit.us = true; ok(Math.abs(Unit.gas(4.7) - 50.05) < 0.01 && Unit.gas(0) == 199 && Double.isNaN(Unit.gas(Double.NaN)) && Unit.degrees(20) == 68, "mpg and F"); Unit.us = false; ok(Unit.gas(4.7) == 4.7, "metric untouched");
    }
}
