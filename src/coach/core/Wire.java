package coach.core;

import java.util.Locale;

/** What the recorder tells the screen, one line at a time: "L ..." now, "C ..." the drive under way ("C -" for none), "T ..." a kept drive, "." all sent, "X <n>" n drives saved to USB, "X nousb" or "X failed".
 * A screen says "E <merge minutes> <how the score counts heat> <gas correction> <price>" to have them saved, "S" when it's the
 * one that works in the background, "G <lat> <lon>" for where the car is, and "H off" or "H <gas>
 * <electric> <recovering> <pace> <level>" for the ambient light. "H <state>" comes back about it. "K <settings>" goes both ways: an
 * update of the package wipes the app's own copy, so the recorder keeps them. "K -": it has none. */
public final class Wire {
    public static final String SOCKET = "hybrid.coach";
    public int flow, motor, cause = -1;
    public double speed, soc = Double.NaN, pedal, limit = 25, accel, since = -1;
    public boolean engine;
    public int park = -1, camera = -1, look = -1, night = -1, drive = -1;
    public int climate = -1, fan = -1, ac = -1;
    public double temp = Double.NaN, coolant = Double.NaN;
    public int rpm = -1;

    static String n(double v) { return Double.isNaN(v) || Double.isInfinite(v) ? "-" : String.format(Locale.US, "%.2f", v); }
    static double d(String s) { return s.equals("-") ? Double.NaN : Double.parseDouble(s); }

    public static String live(Meter m) {
        Sample s = m.now;
        double v = s.speed >= 0 ? s.speed : 0;
        return "L " + m.flow() + " " + s.motor + " " + m.lastCause + " " + (m.engine ? 1 : 0) + " " + n(v) + " " + n(s.soc) + " " + n(s.pedal) + " "
                + n(m.learned.limitAt(v)) + " " + n(s.accel) + " " + n(m.sinceStart)
                + " " + s.climate + " " + s.fan + " " + s.ac + " " + n(s.temp) + " " + s.park + " " + s.camera + " " + s.look + " " + s.night + " " + s.drive + " " + n(s.coolant) + " " + s.rpm;
    }

    /** null for a line that isn't one */
    public static Wire parse(String line) {
        try {
            String[] p = line.split(" ");
            if (p.length < 15 || !p[0].equals("L")) return null;
            Wire w = new Wire();
            w.flow = Integer.parseInt(p[1]); w.motor = Integer.parseInt(p[2]); w.cause = Integer.parseInt(p[3]); w.engine = p[4].equals("1");
            w.speed = d(p[5]); w.soc = d(p[6]); w.pedal = d(p[7]); w.limit = d(p[8]); w.accel = d(p[9]); w.since = d(p[10]);
            w.climate = Integer.parseInt(p[11]); w.fan = Integer.parseInt(p[12]); w.ac = Integer.parseInt(p[13]); w.temp = d(p[14]);
            if (p.length > 15) w.park = Integer.parseInt(p[15]);
            if (p.length > 16) w.camera = Integer.parseInt(p[16]);
            if (p.length > 17) w.look = Integer.parseInt(p[17]);
            if (p.length > 18) w.night = Integer.parseInt(p[18]);
            if (p.length > 19) w.drive = Integer.parseInt(p[19]);
            if (p.length > 21) { w.coolant = d(p[20]); w.rpm = Integer.parseInt(p[21]); }
            return w;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
