package coach.core;

/** Turns the car's readings into a drive's totals. No Android in here, so a recorded drive can be played through it. */
public final class Meter {
    public static final int OFF = 0, IDLE = 1, ELECTRIC = 2, BRAKING = 3, GAS = 4, BOTH = 5, CHARGING = 6, SHARED = 7;
    private static final double MIN_KM = 0.3;

    public final Learned learned;
    public Trip trip;               // the drive under way, or null
    public int lastCause = -1;      // of the last engine start in this drive
    public double sinceStart = -1;  // seconds since that start
    public boolean engine;
    public Sample now = new Sample();
    public double lat, lon;         // the last place told, 0 when none
    private double level;

    private double last = Double.NaN, notReady, stopped = -99, soc = Double.NaN, odo0 = Double.NaN, odo = Double.NaN;
    private double raw, rawEv, rawHeat, stretch, rawLongest;       // km by the speedometer, before the odometer corrects them
    private boolean heatRun;
    private double winKm, winOn, sureFuel;                          // since the car's last 2.5-minute number; the engine's seconds count for more when it works hard
    // the engine's seconds by drive mode since that number, in the window waiting, and the litres settled
    private java.util.Map<Integer, Double> winBy = new java.util.HashMap<Integer, Double>(), pendBy = new java.util.HashMap<Integer, Double>();
    private final java.util.Map<Integer, Double> sureBy = new java.util.HashMap<Integer, Double>(), rawBy = new java.util.HashMap<Integer, Double>(), evBy = new java.util.HashMap<Integer, Double>();
    private static void more(java.util.Map<Integer, Double> m, int code, double v) { Double is = m.get(code); m.put(code, (is == null ? 0 : is) + v); }
    private static double in(java.util.Map<Integer, Double> m, int code) { Double is = m.get(code); return is == null ? 0 : is; }
    private double pendKm, pendOn, pendAt = -1;                     // a window waiting for its number
    private int sync = -1;
    private double heatOn;
    private final double[] pedals = new double[8];                  // the last 1.6 s
    private int pi;
    private double slowFor, slowFrom = -1;                          // a second or so of the speed, for the braking
    private static final double KG = 1450, CATCH = 25000;           // the car with its driver; what the motor can take in, W
    private final double[] speeds = new double[6];                  // the last second
    private int si;
    /**
     * How much more an engine running now burns than one in everyday driving. There it's the same whatever the pedal says, because the battery
     * evens it out: within 10% on a real drive. But that ends at about 20 kW. Past it all comes from gas, 0.27 L/h for each kW, until the engine has no more.
     */
    private double load(double v, double dt) {
        double was = speeds[si % speeds.length] / 3.6, is = v / 3.6, m = (was + is) / 2;
        speeds[si++ % speeds.length] = v;
        if (!(dt > 0) || m < 1) return 1;
        double kw = (KG * (is - was) / (dt * speeds.length) + 140 + 0.42 * m * m) * m / 1000;
        return 1 + 0.27 * Math.max(0, Math.min(77, kw) - 20) / 5.04;
    }
    private double heldFor, heldPedal, before;                      // before: the speed one reading ago

    public Meter(Learned l) { learned = l; }

    /** the engine turns in this mode; null for one that hasn't been seen */
    static Boolean engineIn(int mode) {
        switch (mode) {
            case 0: case 1: case 2: case 6: return false;
            case 3: case 4: case 5: case 8: case 9: case 10: return true;
            default: return null;
        }
    }

    /** the engine runs only to make heat: nobody is pressing the gas */
    public boolean heating() { return trip != null && engine && heatRun && !(now.pedal >= 5) && now.mode != 10; }

    public int flow() {
        if (trip == null) return OFF;
        switch (now.mode) {
            case 2: return ELECTRIC;
            case 3: return BOTH;
            case 4: case 9: return GAS;
            case 5: case 8: return CHARGING;
            case 10: return SHARED; // slowing down with the engine on: the wheels and the engine both charge
            case 6: return BRAKING;
            default: return engine ? GAS : IDLE;
        }
    }

    /** the finished drive when this sample ended one that's worth keeping, else null */
    public Trip step(Sample s) {
        double dt = Double.isNaN(last) ? 0 : s.t - last;
        last = s.t;
        now = s;
        if (dt < 0 || dt > 2) dt = 0; // a pause (the head unit slept): nothing is known of it
        if (!s.ready) {
            notReady += dt;
            return trip != null && notReady > 3 ? finish() : null;
        }
        notReady = 0;
        if (trip == null) begin(s);
        Trip r = trip;
        r.sec += dt;
        double v = s.speed >= 0 && s.speed < 300 ? s.speed : 0, d = v * dt / 3600;
        double p = s.pedal >= 0 && s.pedal <= 100.5 ? s.pedal : 0;
        pedals[pi++ % pedals.length] = p;

        Boolean e = engineIn(s.mode);
        boolean was = engine;
        if (e != null) engine = e;
        if (engine && !was) {
            if (s.t - stopped >= 2) { // the same run when it only paused
                double top = 0;
                for (double x : pedals) top = Math.max(top, x);
                lastCause = cause(top, s);
                sinceStart = 0;
                r.starts[lastCause]++;
                heatRun = lastCause == Trip.HEAT;
                if (top >= 5) learned.engineStarted(v, top);
            }
            stretch = 0;
        } else if (!engine && was) stopped = s.t;
        if (sinceStart >= 0) sinceStart += dt;

        raw += d;
        winKm += d;
        more(rawBy, s.drive, d);
        if (!engine) more(evBy, s.drive, d);
        if (v >= 1) r.moveSec += dt;
        r.top = Math.max(r.top, Math.min(v, before)); // two readings, so one wrong number isn't a record
        before = v;
        if (s.climate == 1) {
            r.climateSec += dt;
            if (s.ac == 1) r.acSec += dt;
            if (!Double.isNaN(s.temp)) { r.tempSec += dt; r.tempSum += dt * Math.max(16.5, Math.min(27.5, s.temp)); } // LO and HI just past the ends
        }
        double load = load(v, dt);
        if (engine) {
            r.onSec += dt;
            winOn += dt * load;
            more(winBy, s.drive, dt * load);
            if (heatRun) { heatOn += dt; r.heatSec += dt; rawHeat += d; }
        } else {
            rawEv += d;
            stretch += d;
            rawLongest = Math.max(rawLongest, stretch);
        }
        // a pedal held for 1.5 s without the engine is one that's allowed
        if (!engine && v > 3 && p >= 5) {
            heldPedal = heldFor == 0 ? p : Math.min(heldPedal, p);
            heldFor += dt;
            if (heldFor >= 1.5) { learned.stayedElectric(v, heldPedal); heldFor = 0; }
        } else heldFor = 0;

        // braking: what the speed lost beyond what air and tyres take by themselves
        if (p > 2 || slowFrom < 0) { slowFrom = v; slowFor = 0; }
        else if ((slowFor += dt) >= 0.9) {
            double a = slowFrom / 3.6, b = v / 3.6, m = (a + b) / 2, took = KG / 2 * (a * a - b * b) - (140 + 0.42 * m * m) * m * slowFor;
            if (a > b && took > 0) { r.brakes += took / 3600; r.hard += Math.max(0, took - CATCH * slowFor) / 3600; }
            slowFrom = v; slowFor = 0;
        }

        if (s.soc >= 0 && s.soc <= 100) {
            double c = Double.isNaN(soc) ? 0 : s.soc - soc;
            soc = s.soc;
            if (Math.abs(c) <= 5) {
                if (engine) { if (c > 0 && s.mode == 10) r.shared += c; }
                else if (c < 0) r.used -= c;
                else r.recovered += c;
            }
        }
        if (s.odo > 0) { r.odo = s.odo; if (Double.isNaN(odo0)) odo0 = s.odo; odo = s.odo; }
        gas(s);

        if (r.v12 < 0 && s.v12 > 0 && s.v12 <= 100) r.v12 = s.v12;
        if (s.level > 0 && s.level < 250) { // it sloshes: a slow average, quick at first
            level = Double.isNaN(level) ? s.level : level + (s.level - level) * Math.min(1, dt / Math.min(40, 2 + r.sec));
            r.fuel1 = level;
            if (r.sec < 20) r.fuel0 = level;
        }
        if (lat != 0) {
            if (r.lat0 == 0 && raw < 0.5) { r.lat0 = lat; r.lon0 = lon; }
            r.lat1 = lat; r.lon1 = lon;
        }
        double k = scale();
        r.km = raw * k; r.evKm = rawEv * k; r.longestEv = rawLongest * k; r.heatKm = rawHeat * k;
        r.fuel = sureFuel + (pendOn + winOn) * learned.rate();
        r.heatFuel = Math.min(r.fuel, heatOn * learned.rate());
        for (int code : rawBy.keySet()) {
            if (code < 0) continue; // the car didn't say
            double[] m = r.mode(code);
            m[0] = in(rawBy, code) * k; m[1] = in(sureBy, code) + (in(pendBy, code) + in(winBy, code)) * learned.rate(); m[2] = in(evBy, code) * k;
        }
        return null;
    }

    /** the odometer against the speedometer, which reads a little high */
    private double scale() {
        double o = odo - odo0;
        if (!(o >= 1) || raw < 0.5) return 1;
        double k = o / raw;
        return k > 0.9 && k < 1.1 ? k : 1;
    }

    /** every 2.5 minutes the car gives its own average for them; until then it's the engine's time running */
    private void gas(Sample s) {
        if (s.sync >= 0 && s.sync <= 3 && s.sync != sync) {
            if (sync >= 0) { settle(-1); pendKm = winKm; pendOn = winOn; pendAt = s.t; winKm = winOn = 0; pendBy = winBy; winBy = new java.util.HashMap<Integer, Double>(); }
            sync = s.sync;
        }
        if (pendAt >= 0 && s.t - pendAt >= 1.5) settle(s.fci);
    }

    private void settle(int fci) {
        if (pendAt < 0) return;
        double said = fci / 10.0 * pendKm * scale() / 100, guess = pendOn * learned.rate();
        // not a number the car means (999, 1023), or one that can't be for how long the engine ran
        boolean ok = fci >= 0 && fci < 600 && (guess < 0.005 ? said < 0.03 : said > guess * 0.3 && said < guess * 3);
        sureFuel += ok ? said : guess;
        for (java.util.Map.Entry<Integer, Double> x : pendBy.entrySet()) if (pendOn > 0) more(sureBy, x.getKey(), (ok ? said : guess) * x.getValue() / pendOn);
        pendBy = new java.util.HashMap<Integer, Double>();
        if (ok) learned.burnt(said, pendOn);
        pendKm = pendOn = 0;
        pendAt = -1;
    }

    private static int cause(double pedal, Sample s) {
        if (s.soc < 40) return Trip.BATTERY;
        if (pedal < 5) return Trip.HEAT;
        return pedal >= 25 || s.accel >= 0.05 ? Trip.ACCEL : Trip.HOLD;
    }

    private void begin(Sample s) {
        trip = new Trip();
        slowFrom = -1; slowFor = 0;
        winBy.clear(); pendBy.clear(); sureBy.clear(); rawBy.clear(); evBy.clear();
        level = Double.NaN;
        raw = rawEv = rawHeat = stretch = rawLongest = winKm = winOn = sureFuel = pendKm = pendOn = heatOn = heldFor = before = 0;
        pendAt = -1; sync = -1; soc = odo0 = odo = Double.NaN; engine = heatRun = false; stopped = -99; lastCause = -1; sinceStart = -1;
        java.util.Arrays.fill(pedals, 0);
        java.util.Arrays.fill(speeds, 0);
    }

    /** ends the drive under way; null when it was too short to keep */
    public Trip finish() {
        Trip r = trip;
        trip = null;
        engine = false;
        return r != null && r.km >= MIN_KM ? r : null;
    }
}
