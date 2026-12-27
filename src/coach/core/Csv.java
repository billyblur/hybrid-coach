package coach.core;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** The drives as a table that Numbers, Excel and Google Sheets open. */
public final class Csv {
    private static String n(double v, int places) { return Double.isNaN(v) ? "" : String.format(Locale.US, "%." + places + "f", v); }

    /** live: the last one is still under way; in the units shown on the screen. Asked for by the recorder, which doesn't know them: us says */
    public static String of(List<Trip> trips, boolean live, int heat, double price, boolean us) {
        double mi = us ? Unit.MILE : 1, gal = us ? Unit.GALLON : 1;
        StringBuilder b = new StringBuilder(("Date,Start time,Minutes,Distance km,Score,Gas L/100 km,Gas litres,Electric kWh/100 km,Engine off %,Engine off km,"
                + "Longest engine off km,Battery used %,Battery recovered %,Recovered kWh,Battery gained slowing with engine on %,Average speed km/h,Top speed km/h,Minutes standing still,"
                + "Engine on minutes,Engine on for heat minutes,Climate on minutes,A/C on minutes,Average temperature set C,Engine starts,"
                + "Starts accelerating,Starts holding speed,Starts for heat,Starts low battery,Cost $,Heat cost $,12V battery at start %,Status,Braking the motor could catch %\r\n")
                .replace("Gas L/100 km", us ? "Gas mpg" : "Gas L/100 km").replace("Gas litres", us ? "Gas gallons" : "Gas litres").replace("km/h", us ? "mph" : "km/h")
                .replace(" km", us ? " mi" : " km").replace("set C", us ? "set F" : "set C"));
        for (int i = 0; i < trips.size(); i++) {
            Trip t = trips.get(i);
            Date d = new Date(t.start);
            boolean old = t.moveSec == 0; // kept before speeds and climate were
            String[] v = { t.start == 0 ? "" : new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d), t.start == 0 ? "" : new SimpleDateFormat("HH:mm", Locale.US).format(d),
                    n(t.sec / 60, 1), n(t.km / mi, 2), t.mostlyHeat(heat) ? "mostly heat" : n(t.score(heat), 0), us ? n(t.gas() > 1 ? Unit.MPG / t.gas() : Double.NaN, 1) : n(t.gas(), 2), n(t.fuel / gal, 3), n(t.electric() * mi, 1), n(t.evShare(), 1),
                    n(t.evKm / mi, 2), n(t.longestEv / mi, 2), n(t.used, 1), n(t.recovered, 1), n(t.recoveredKwh(), 3), n(t.shared, 1), n(t.average() / mi, 1), n(t.topSpeed() / mi, 0),
                    old ? "" : n(Math.max(0, t.sec - t.moveSec) / 60, 1), n(t.onSec / 60, 1), n(t.heatSec / 60, 1), old ? "" : n(t.climateSec / 60, 1), old ? "" : n(t.acSec / 60, 1),
                    t.tempSec < 1 ? "" : n(us ? t.tempSum / t.tempSec * 1.8 + 32 : t.tempSum / t.tempSec, 1), "" + t.startCount(), "" + t.starts[0], "" + t.starts[1], "" + t.starts[2], "" + t.starts[3],
                    n(t.fuel * price, 2), n(t.heatFuel * price, 2), t.v12 < 0 ? "" : n(t.v12, 0),
                    live && i == trips.size() - 1 ? "still going" : "finished", n(t.braking(), 0) };
            for (int k = 0; k < v.length; k++) b.append(k == 0 ? "" : ",").append(v[k]);
            b.append("\r\n");
        }
        return b.toString();
    }
}
