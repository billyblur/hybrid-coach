package coach.ui;

import coach.core.Costs;
import coach.core.Meter;
import coach.core.Service;
import coach.core.Style;
import coach.core.Tip;
import coach.core.Trip;
import coach.core.Unit;
import coach.core.Wheel;
import coach.core.Wire;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/** The pages, drawn on a sheet 1920 wide and H high. Holds what's shown; the app feeds it and passes on taps. */
public final class Screens {
    static final int BG = 0xff0a0d12, CARD = 0xff141922, LINE = 0xff232b38, TEXT = 0xfff2f5f9, DIM = 0xff98a4b5, FAINT = 0xff5d6878;
    static final int BLUE = 0xff3d9bff, GREEN = 0xff35d07f, ORANGE = 0xffff8b3d, AMBER = 0xffffc24a, VIOLET = 0xffb07cff;
    // the ones the owner picks
    private static final int GAS = 0, ELEC = 1, RECOVER = 2, MARK = 3, WARM = 4;
    private static final int[] FIRST_COLORS = { ORANGE, BLUE, GREEN, AMBER, VIOLET };
    /** the owner's colours: with the first five themes, and always for the lights in the car */
    public final int[] classic = FIRST_COLORS.clone();
    /** the ones shown now: those, or the ones that go with a newer theme. Changing these leaves the others alone */
    public int[] colors = classic;
    public final int[][] sets = new int[Skin.OWN - Skin.FIRST + 1][];
    { for (int t = Skin.FIRST; t <= Skin.OWN; t++) sets[t - Skin.FIRST] = firstOf(t); }
    /** what they are to start with */
    private static int[] firstOf(int t) { int[] f = t == Skin.OWN ? new int[] { ORANGE, 0xffb9a2ff, GREEN, 0xffffffff, 0xffff9fb0 } : Theme.skin(t) ? Skin.of(t).flow : FIRST_COLORS; return f.clone(); }
    /** the owner's own theme: two places on the colour wheel, then the parts, see Skin.PARTS */
    public final int[] made = { 43, 53, 2, 3, 3, 0, 0, 1, 4 };
    private void dress() { int t = shown(); Skin.set(made); colors = Theme.skin(t) ? sets[t - Skin.FIRST] : classic; }
    /** the finger is on a colour of the lights: what to tell the recorder so that they show it, or null */
    public String trying() {
        if (!lights || held == null || held.arg >= 30 || (held.arg == MARK || held.arg > 4 && held.arg < 10) || (styled ? 2 : byMode ? 1 : 0) != held.arg / 10) return null;
        return "H T " + told(held.arg >= 20 ? pair[held.arg - 20] : held.arg < 10 ? Wheel.of(classic[held.arg]) : modes[held.arg - 10]);
    }
    /** what to tell the recorder about the lights */
    public String lamp() {
        if (!lights) return "H off";
        String how = " " + lightPace + " " + lightLevel, more = (styled ? " S" + style().text() : "") + (holidays ? " Y" + country() : "");
        if (!byMode) return "H " + told(Wheel.of(classic[GAS])) + " " + told(Wheel.of(classic[ELEC])) + " " + told(Wheel.of(classic[RECOVER])) + how + " W" + told(Wheel.of(classic[WARM])) + more;
        String t = Wheel.text(taught);
        return "H D " + told(modes[0]) + " " + told(modes[1]) + " " + told(modes[apart() ? 2 : 0]) + how + (t.length() == 0 ? "" : " " + t) + more;
    }
    private Style style() { return new Style(style, lightSpeed, Wheel.light(pair[0]), Wheel.light(pair[1])); }
    private static int country() { return Unit.us ? Style.US : Style.CANADA; }
    /** the everyday light someone had in Light Studio, as their own light here */
    private void bring() {
        try {
            String[] v = studio.split(" ");
            int[] n = new int[6];
            for (int i = 0; i < 6; i++) n[i] = Integer.parseInt(v[i]);
            style = (int) limit(n[0], 0, Style.RAINBOW); lightSpeed = (int) limit(n[1], 0, 2);
            pair[0] = (int) limit(n[2], 0, Wheel.ALL - 1); pair[1] = (int) limit(n[3], 0, Wheel.ALL - 1);
            lightLevel = (int) limit(n[4], 1, 10); holidays = n[5] == 1;
            lights = styled = brought = true;
        } catch (RuntimeException e) { }
    }
    private static String told(int step) { return Integer.toHexString(Wheel.light(step)); }
    private int causeColor(int cause) { return cause == Trip.ACCEL ? colors[GAS] : cause == Trip.HOLD ? colors[MARK] : cause == Trip.HEAT ? colors[WARM] : 0xffff5d6c; }
    private int part;                       // of the settings
    public double price = 140, compare = 69, tank = 420; // cents a litre, tenths of L/100 km, tenths of a litre
    public static final double US_PRICE = 310 / Unit.GALLON; // to start with
    public int over = 1, tick = 1;          // the ring on top: off, over CarPlay, over everything; the sound: off, soft, loud
    public boolean bye = true, places, lights, strong; // strong: every word in bold
    public boolean byMode;              // the lights go by the drive mode, not by what the car does
    public final int[] modes = { 34, 0, Wheel.WHITE }; // their colours on the wheel: eco, sport, smart
    public boolean styled;              // or by neither: a style of the owner's own
    public int style = Style.FADE, lightSpeed = 1;
    public final int[] pair = { 34, 44 };
    public boolean holidays, brought;   // brought: the lights from Light Studio were copied
    public String studio = "";          // what Light Studio is set to, "" when it isn't on this car
    public int lightPace = 1, lightLevel; // how the lights change: quick, smooth, slow; how bright, 0 as the car has it
    // the theme: Original, or one that goes with the car's own instrument screen
    public int theme;
    public void theme(int t) { theme = Theme.valid(t); }
    public boolean match;               // follow the car
    public int smart;                   // Smart's dial: light, dark, or dark while the car's lights are on
    /** what a theme is drawn as right now */
    private int drawn(int t) { return t == Theme.SMART && (smart == 1 || smart == 2 && now != null && now.night == 1) ? Theme.SMART_DARK : t; }
    public final Map<Integer, Integer> taught = new TreeMap<Integer, Integer>(); // what the owner said a code of the car means
    /** the same for the newer themes, which the car doesn't know: apart, because the lights go by the other */
    public final Map<Integer, Integer> dressed = new TreeMap<Integer, Integer>();
    private int matched;                // the last one the car asked for
    public static final int ECO_AQUA = 0xff3fe3d2;

    /** the theme for what the car says: 101 to 104 its instrument screen's own, less is the drive mode. 0 when not known */
    public int themeFor(int code) {
        Integer own = dressed.get(code);
        return own != null ? own : Wheel.mode(code, taught);
    }
    /** the one to draw now */
    public int shown() {
        if (!match) return theme;
        int t = now == null ? 0 : themeFor(now.look);
        if (t > 0) matched = t;
        return matched > 0 ? matched : theme;
    }
    private static boolean isBlue(int c) { int k = Wheel.of(c); return k >= 27 && k <= 36; }
    /** on the blue dial and in the blue cube a blue bar gets lost; aqua doesn't, and the owner's other colours stay */
    private int electricIn(int t) { return (t == Theme.ECO || t == Theme.CUBE) && isBlue(colors[ELEC]) ? t == Theme.ECO ? ECO_AQUA : 0xff4fe4ff : colors[ELEC]; }

    // how the small ring looks
    public static final int RING = 0, THIN = 1, PILL = 2, STRIP = 3, ORB = 4, TALL = 5, NUMBER = 6, ARC = 7;
    public boolean reverseSeen;         // the car was caught in reverse once, so that signal can be trusted here
    private static final String[] STYLES = { "Ring", "Thin", "Pill", "Strip", "Orb", "Tall", "Number", "Arc" }, SIZES = { "S", "M", "L", "XL" }, BACKS = { "Clear", "Glass", "Solid" };
    // what the ring's numbers can be, in the order of CAN_SHOW. Kept as these codes: the first seven are from before the others came
    private static final int[] SHOWN = new int[Screens.LAST + 1];
    static { int[] old = { 1, 0, 2, 3, 15, 4, 7, 5, 8, 9, 10, 11, 12, 13, 14, 6, 16, 17 }; for (int i = 0; i <= Screens.LAST; i++) SHOWN[i] = i < 18 ? old[i] : i; }
    private static final double[] SCALE = { 0.8, 1, 1.3, 1.65 };
    /** style, size, first number, second number, background, the engine mark (0 off), locked (1: touches go through it) */
    public final int[] look = { RING, 1, 0, 2, 2, 1, 0 };
    private static final int[] LOOKS = { 8, 4, Screens.LAST + 1, Screens.LAST + 1, 3, 2, 2 };
    /** for settings read from a file */
    public void look(int i, int v) { if (v >= 0 && v < LOOKS[i] && v != WHY && v != AIR) look[i] = v; }
    /** the small ring's sheet */
    public double miniW() { return look[0] == PILL ? 330 : look[0] == STRIP ? 520 : look[0] == ORB ? 150 : look[0] == TALL ? 110 : look[0] == NUMBER ? 210 : look[0] == ARC ? 250 : 200; }
    public double miniH() { return look[0] == PILL ? 120 : look[0] == STRIP ? 84 : look[0] == ORB ? 150 : look[0] == TALL ? 430 : look[0] == NUMBER ? 100 : look[0] == ARC ? 152 : 200; }
    /** pixels for each point of that sheet, on a screen this wide */
    public double miniScale(double screen) { return screen / 2000 * SCALE[look[1]]; }
    public String lightState = "off";
    public double fullAt;                   // the gauge when the owner said the tank was full
    public final Map<Long, Double> pumped = new HashMap<Long, Double>();
    private long sure;                      // when "full" was tapped the first time: it takes two
    public static final int LIVE = 0, DRIVE = 1, HISTORY = 2, CAR = 3, SETTINGS = 4, SERVICE = 5, COLOURS = 6;
    private static final int RAIL = 190, LEFT = 84, PER_PAGE = 12; // the menu when it's open; the strip that stays free for its button

    public int page = LIVE;
    public boolean electric;            // which number comes first
    public boolean connected;
    public Wire now;                    // null: nothing heard
    public Trip current;                // the drive under way
    public final List<Trip> trips = new ArrayList<Trip>(); // as kept; call changed() after touching it
    // the settings
    public int merge = 5, heat = Trip.HALF;
    // what the gauges on Live can show
    public static final int SPEED = 0, BATTERY = 1, RANGE = 2, GAS_USE = 3, ELEC_USE = 4, ENGINE_OFF = 5, RECOVERED = 6, SCORE = 7, MOTOR = 8, PEDAL = 9, FORCE = 10, FUEL = 11, SMALL_BATTERY = 12, DISTANCE = 13, TIME = 14, NONE = 15, RACE = 16, BRAKING = 17;
    // since 2.9.7. On the overlay these have the same numbers. 18 to 21 are the cards' own, see there
    public static final int ENGINE_TEMP = 22, RPM = 23, AVERAGE = 24, TOP = 25, EV_KM = 26, LONGEST = 27, GAS_USED = 28, SAVED = 29, ENGINE_MIN = 30, ODOMETER = 31;
    // since 2.9.9
    public static final int POWER = 32, KWH = 33, CLOCK = 34, LITRES = 35, COST_100 = 36, CO2 = 37, STREAK = 38, SINCE = 39, HEAT_GAS = 40, BACK_KWH = 41, STANDING = 42, CABIN = 43,
            TODAY_KM = 44, TODAY_GAS = 45, TODAY_COST = 46, TODAY_EV = 47, MONTH_KM = 48, MONTH_GAS = 49, MONTH_COST = 50, MONTH_EV = 51, LAST = 51;
    /** one a gauge can show, or what's there instead */
    public static int gauge(int v, int otherwise) { return v >= 0 && v <= LAST && v != WHY && v != AIR ? v : otherwise; }
    public int setup;                   // the first questions: which one is up, 0 none; -1 not asked yet
    public final String[] saved = { "", "", "" }; // whole looks, see snap()
    private int swap = -1;               // the saved one about to be replaced: it takes two taps
    private long swapAt;
    private int tab, months;             // of History; months back
    private static final String[] CAN_SHOW = { "Speed", "Battery", "Range", "Gas use", "Electric use", "Engine off", "Recovered", "Score", "Motor", "Pedal", "G-force", "Fuel", "12 V", "Distance", "Time", "None", "Best run", "Braking", "Engine starts", "Cost", "Engine reason", "Climate",
            "Engine temp", "Engine rpm", "Avg speed", "Top speed", "Electric km", "Longest EV", "Gas used", "Saved", "Engine time", "Odometer",
            "Power", "Battery kWh", "Clock", "Gas left", "Cost per 100", "CO2", "EV streak", "Engine last on", "Gas for heat", "Recovered kWh", "Standing still", "Climate set",
            "Today", "Gas use today", "Cost today", "Electric today", "This month", "Gas use, month", "Cost, month", "Electric, month" };
    private static String called(int what) { return what == EV_KM && Unit.us ? "Electric mi" : CAN_SHOW[what]; }
    public double race = Double.NaN;    // litres burnt more than the best run on this way at the same spot; NaN: none to race
    /** the same in money: "-8¢" */
    private String racing() {
        if (Double.isNaN(race)) return "–";
        long c = Math.round(race * price);
        return (c < 0 ? "-" : c > 0 ? "+" : "") + (Math.abs(c) < 100 ? Math.abs(c) + "¢" : dollars(Math.abs(c) / 100.0));
    }
    public double side;                 // how much of the screen is left on both sides of a page, for its background
    public int main = SPEED, second = NONE;
    public boolean band;                // charge, eco and power on the dial, like the car's own, instead of one bar
    private double needle = Theme.ZERO;
    private long needleSeen;
    private boolean needleGoes;
    /** where the needle of the band is, gliding: below zero as hard as the car slows down, above it the gas pedal */
    private double needle(int f) {
        double to = f == Meter.OFF || now == null ? Theme.ZERO : f == Meter.BRAKING || f == Meter.SHARED ? Theme.ZERO - 70 * Math.max(0.04, Math.min(1, ring)) : Theme.ZERO + 200 * Math.max(0, Math.min(1, pedal / 60));
        long t = System.currentTimeMillis();
        if (posing || t - needleSeen > 1500) needle = to;
        needle += (to - needle) * Math.min(1, 0.012 * Math.max(8, Math.min(80, t - needleSeen))); // as quick on any screen
        needleGoes = Math.abs(to - needle) > 0.8;
        needleSeen = t;
        return needle;
    }
    private double bandEdge() { return Theme.ZERO + 200 * (now == null ? 0.45 : Math.max(0.12, Math.min(0.9, now.limit / 60))); }
    private int[] bandColors() { return new int[] { colors[RECOVER], colors[ELEC], colors[GAS] }; }
    public boolean menu;                // the pages' menu is open
    private long menuSince;
    private double sec;                 // where the second gauge is, gliding
    private static final int[] MERGES = { 0, 2, 5, 10, 15, 20, 30, 45, 60 };
    public int picked = -1;             // the drive on the Drive page; -1 the latest
    public int back;                    // pages back in History
    public String saying = "";          // about saving to USB
    public boolean asked;               // the save button was tapped; the app passes it on
    public double ring, pedal;          // smoothed by the app
    public long today = System.currentTimeMillis();

    private List<Trip> merged;
    private double mergedAt;
    private List<Trip> drives = new ArrayList<Trip>(); // what's shown: merged, the one under way last
    private boolean live;                               // the last of them is under way

    public void changed() { merged = null; costs = null; }
    private Costs costs;
    private double costsKm = -1;

    /** the tank and the money; worked out again when a drive is added or the one under way got 300 m further */
    private Costs costs() {
        double km = current == null ? 0 : current.km;
        if (costs != null && Math.abs(km - costsKm) < 0.3) return costs;
        List<Trip> all = trips;
        if (current != null && current.km >= 0.05) { all = new ArrayList<Trip>(trips); all.add(current); }
        costs = new Costs(all, pumped, fullAt, tank / 10.0);
        if (costs.level < 0 && current != null) costs.level = current.fuel1;
        costs.match(seen);
        costsKm = km;
        return costs;
    }

    public double factor() { return costs().factor; }
    /** km with what's in the tank, NaN until the gauge has been read */
    private double range() { return costs().range(); }
    /** the same as it's shown: rounded, until the owner matched it to the dash */
    private String left() { double km = range(); return Double.isNaN(km) ? "–" : seen.isEmpty() ? about(km) : num(Unit.dist(km), 0); }
    public final List<double[]> seen = new ArrayList<double[]>(); // what the dash said: Costs.match
    // the drives, or the drive modes, in History
    private int chart;
    // what has to be done now and then
    public final Service service = new Service();
    private int did = -1; private long didAt;
    /** the odometer as last heard, -1 when it never was */
    private double odo() {
        if (current != null && current.odo > 0) return current.odo;
        for (int i = trips.size() - 1; i >= 0; i--) if (trips.get(i).odo > 0) return trips.get(i).odo;
        return -1;
    }
    private double dash;                // being typed, as shown; 0 when it isn't
    private double money(double litres) { return litres * price / 100; }
    static String dollars(double v) { return Double.isNaN(v) ? "–" : String.format(Locale.US, v < 100 ? "$%.2f" : "$%.0f", v); }

    /** the latest drive as shown, or null */
    public Trip latest() { gather(); return drives.isEmpty() ? null : drives.get(drives.size() - 1); }

    private void gather() {
        streaks();
        double k = factor();
        if (merged == null || k != mergedAt) {
            merged = Trip.merge(trips, merge);
            for (int i = 0; i < merged.size(); i++) merged.set(i, merged.get(i).corrected(k));
            mergedAt = k;
        }
        live = current != null && current.km >= 0.05;
        drives = merged;
        if (!live) return;
        drives = new ArrayList<Trip>(merged);
        int n = drives.size() - 1;
        if (n >= 0 && Trip.continues(drives.get(n), current, merge)) drives.set(n, Trip.join(drives.get(n), current.corrected(k))); else drives.add(current.corrected(k));
    }

    private static final class Spot { double x, y, w, h; int what, arg; }
    private final List<Spot> spots = new ArrayList<Spot>();
    private static final int TAB = 0, SWITCH = 1, PICK = 2, OLDER = 3, NEWER = 4, SHOW = 5, SAVE = 6, MERGE = 7, HEAT = 8, FIRST = 11, RESET = 13, PART = 14, OVER = 15, TICK = 16, BYE = 17, PLACES = 18, PRICE = 19, COMPARE = 20, TANK = 21, FULL = 22, PUMP = 23, UNFULL = 25, UNPUMP = 26, LIGHTS = 27, STYLE = 60, LIGHT_SPEED = 61, DAYS = 62, BRING = 63, GO = 64, BAND = 73, CARDS = 74, CHOSEN = 75, MAKE = 76, WORKSHOP = 77, LAYOUT = 78, GROUP = 79, DEMO = 80, SETUP = 65, WEAR = 66, STORE = 67, HTAB = 68, MONTH = 69, TUNE = 71, TUNE_AT = 72, LOOK = 28, PACE = 29, LEVEL = 30, UNITS = 31, THEME = 32, MATCH = 33, SMARTS = 34, BAR = 35, TEACH = 36, MENU = 37, GEAR = 38, MAIN = 39, SECOND = 40, STRONG = 41, DASH = 42, DASH_BY = 43, CHART = 44, EVERY = 45, DONE = 46, SHIFT = 47;
    private Pen p;
    private double H;

    private void spot(double x, double y, double w, double h, int what, int arg) {
        Spot s = new Spot(); s.x = x; s.y = y; s.w = w; s.h = h; s.what = what; s.arg = arg; spots.add(s);
    }

    /** true when it changed something; the caller keeps the electric choice */
    public boolean tap(double x, double y) {
        for (int i = spots.size() - 1; i >= 0; i--) {
            Spot s = spots.get(i);
            if (x < s.x || y < s.y || x > s.x + s.w || y > s.y + s.h) continue;
            switch (s.what) {
                case TAB: menu = choosing = workshop = demo = false; dash = 0; page = s.arg; if (page == DRIVE) picked = -1; if (page == HISTORY) back = 0; break;
                case SWITCH: electric = !electric; break;
                case PICK: picked = s.arg; page = DRIVE; break;
                case OLDER: back++; break;
                case NEWER: back--; break;
                case SHOW: picked = s.arg; break;
                case SAVE: asked = true; break;
                case MERGE: merge = s.arg; picked = -1; back = 0; changed(); break;
                case HEAT: heat = s.arg; break;
                case MENU: menu = !menu; menuSince = System.currentTimeMillis(); break;
                case GEAR: choosing = workshop = demo = false; page = SETTINGS; part = 1; break;
                case MAIN: main = s.arg; break;
                case SECOND: second = s.arg; break;
                case BAND: band = s.arg == 1; break;
                case CARDS: if (!choosing) fromLive = page == LIVE; choosing = true; page = SETTINGS; part = s.arg > 7 ? 4 : 1; open(s.arg); break;
                case DEMO: demo = s.arg == 1; demoAt = System.currentTimeMillis(); break;
                case GROUP: group = s.arg; chosen = System.currentTimeMillis(); break;
                case LAYOUT: layout = s.arg; break;
                case MAKE: made[2 + s.arg / 10] = s.arg % 10; break;
                case WORKSHOP: // open, close, dice, start over
                    if (s.arg == 2) dice(); else if (s.arg == 3) System.arraycopy(new int[] { 43, 53, 2, 3, 3, 0, 0, 1, 4 }, 0, made, 0, made.length); else { workshop = s.arg == 1; if (workshop) { if (!match) theme = Skin.OWN; page = SETTINGS; part = 3; } }
                    break;
                case CHOSEN:
                    chosen = System.currentTimeMillis();
                    if (s.arg >= 0) { if (slot == 6) main = s.arg; else if (slot == 7) second = s.arg; else if (slot > 7) look(slot - 6, SHOWN[s.arg]); else put(slot, s.arg); }
                    else if (s.arg == -1) System.arraycopy(DECK, 0, deck, 0, deck.length);
                    else { choosing = false; if (fromLive) page = LIVE; }
                    break;
                case FIRST: electric = s.arg == 1; break;
                case PART: choosing = workshop = demo = false; part = s.arg; break;
                case OVER: over = s.arg; break;
                case TICK: tick = s.arg; break;
                case BYE: bye = s.arg == 1; break;
                case STRONG: strong = s.arg == 1; break;
                case DASH:
                    if (s.arg == 0) dash = Math.max(1, Math.round(Unit.dist(range())));
                    else {
                        if (s.arg == 1) costs().saw(seen, dash / Unit.dist(1)); else if (s.arg == 3) seen.clear();
                        dash = 0;
                        changed();
                    }
                    break;
                case CHART: chart = s.arg; break;
                case EVERY: service.next(s.arg, odo(), System.currentTimeMillis()); did = -1; break;
                case DONE: // a second tap is a yes
                    if (did != s.arg || System.currentTimeMillis() - didAt > 6000) { did = s.arg; didAt = System.currentTimeMillis(); }
                    else { service.done(s.arg, odo(), System.currentTimeMillis()); did = -1; }
                    break;
                case SHIFT: service.shift(s.arg / 2, (s.arg % 2 == 0 ? -500 : 500) * (Unit.us ? Unit.MILE : 1), odo()); break;
                case DASH_BY: dash = limit(dash + s.arg, 1, 1500); break;
                case PLACES: places = s.arg == 1; break;
                case LIGHTS: lights = s.arg > 0; styled = s.arg == 3; if (s.arg == 1 || s.arg == 2) byMode = s.arg == 2; break;
                case STYLE: style = s.arg; break;
                case LIGHT_SPEED: lightSpeed = s.arg; break;
                case DAYS: holidays = s.arg == 1; break;
                case BRING: bring(); break;
                case TUNE: tune = s.arg == 1; tuneUntil = 0; tuneSince = System.currentTimeMillis(); break;
                case TUNE_AT: tuneAt = s.arg; tuneUntil = System.currentTimeMillis() + 6000; break;
                case SETUP: tune = false; setup = s.arg; if (setup > STEPS.length) { setup = 0; page = LIVE; } break;
                case WEAR: if (wear(saved[s.arg])) match = false; break; // else the cluster would pick another theme over it
                case STORE:
                    if (saved[s.arg].length() > 0 && (swap != s.arg || System.currentTimeMillis() - swapAt > 6000)) { swap = s.arg; swapAt = System.currentTimeMillis(); }
                    else { saved[s.arg] = snap(); swap = -1; }
                    break;
                case HTAB: tab = s.arg; break;
                case MONTH: months = s.arg; break;
                case GO: page = s.arg; if (page == SETTINGS) part = 5; break; // between the colours and the lights that wear them
                case BAR: return false; // that's for a finger that slides
                case TEACH: if (now != null && now.drive >= 0) teach(now.drive, s.arg); break;
                case PACE:
                    lightPace = s.arg;
                    if (moving() && !styled) { // show it at once: on to the next colour
                        int n = byMode ? modeNames().length : 5, from = scene(), k = from;
                        do k = (k + 1) % n; while (k != from && stepOf(k) == stepOf(from));
                        tuneAt = k; tuneUntil = System.currentTimeMillis() + 6000;
                    }
                    break;
                case LEVEL: lightLevel = Math.max(0, Math.min(10, lightLevel + s.arg)); break;
                case LOOK: look(s.arg / 100, s.arg % 100); break;
                case PRICE: price = Unit.us ? limit(Math.round(price * Unit.GALLON) + s.arg, 150, 999) / Unit.GALLON : limit(Math.round(price) + s.arg, 50, 400); break;
                case COMPARE: compare = Unit.us ? 10 * Unit.MPG / limit(Math.round(10 * Unit.MPG / compare) + s.arg, 10, 117) : limit(Math.round(compare) + s.arg, 20, 250); break;
                case TANK: tank = Unit.us ? limit(Math.round(tank / Unit.GALLON) + s.arg / (s.arg % 50 == 0 ? 5 : 10), 53, 264) * Unit.GALLON : limit(Math.round(tank) + s.arg, 200, 1000); changed(); break;
                case UNITS: Unit.us = s.arg == 1; break;
                case MATCH: match = s.arg == 1; matched = 0; break;
                case SMARTS: smart = s.arg; break;
                case THEME:
                    if (!match || s.arg == Theme.ORIGINAL) { match = false; theme = s.arg; }
                    else if (now != null && now.look >= 0) { dressed.remove(now.look); if (themeFor(now.look) != s.arg) dressed.put(now.look, s.arg); }
                    else theme = s.arg;
                    break;
                case FULL:
                    if (asking()) { if (costs().level > 0) { fullAt = costs().level; changed(); } sure = 0; } else sure = System.currentTimeMillis();
                    break;
                case UNFULL: fullAt = 0; sure = 0; changed(); break;
                case UNPUMP: if (!costs().fills.isEmpty()) { pumped.remove(costs().fills.get(costs().fills.size() - 1).when); changed(); } break;
                case PUMP: pump(s.arg); break;
                case RESET: System.arraycopy(firstOf(shown()), 0, colors, 0, colors.length); break;
            }
            return true;
        }
        return false;
    }

    /** the numbers this car has said for its drive mode */
    public final java.util.TreeSet<Integer> codes = new java.util.TreeSet<Integer>();
    /** true when the car has a number of its own for Smart: it said a third one, or one that isn't known. The 2025 Elantra Hybrid hasn't */
    private boolean apart() { for (int c : codes) if (Wheel.mode(c, NOTHING) == 0) return true; return codes.size() > 2; }
    private static final Map<Integer, Integer> NOTHING = new TreeMap<Integer, Integer>();
    private void heard() { if (now != null && now.drive > 0 && now.drive < 15 && codes.add(now.drive)) changed(); }
    public String codes() { StringBuilder b = new StringBuilder(); for (int c : codes) b.append(c).append(';'); return b.toString(); }
    public void codes(String s) {
        codes.clear();
        for (String x : s.split(";")) try { int c = Integer.parseInt(x); if (c > 0 && c < 15) codes.add(c); } catch (NumberFormatException e) { }
        if (!apart()) for (java.util.Iterator<Integer> i = taught.values().iterator(); i.hasNext(); ) if (i.next() == Wheel.SMART) i.remove(); // from before that was known
    }
    /** which row a mode is on */
    private int row(int mode) { return mode == Wheel.SPORT ? 1 : mode == Wheel.SMART && apart() ? 2 : 0; }
    private String[] modeNames() { return apart() ? new String[] { "Eco", "Sport", "Smart" } : new String[] { "Eco / Smart", "Sport" }; }
    private void teach(int code, int what) {
        int was = Wheel.mode(code, taught);
        say(code, what);
        if (code < 100 && was > 0 && was <= Wheel.ECO && what <= Wheel.ECO && was != what) { // two modes with one name: the other one gets the name this one had
            TreeMap<Integer, Integer> all = new TreeMap<Integer, Integer>(taught);
            all.put(1, 0); all.put(2, 0);
            for (int c : all.keySet()) if (c != code && c < 100 && Wheel.mode(c, taught) == what) say(c, was);
        }
    }
    private void say(int code, int what) { taught.remove(code); if (Wheel.mode(code, taught) != what) taught.put(code, what); }

    // ---- the colour bars: a finger can slide along them
    private Spot held;
    /** true when a finger that comes down here takes hold of a bar */
    public boolean press(double x, double y) {
        held = null;
        for (int i = spots.size() - 1; i >= 0; i--) {
            Spot s = spots.get(i);
            if (x < s.x || y < s.y || x > s.x + s.w || y > s.y + s.h) continue;
            if (s.what != BAR) return false;
            held = s;
            slide(x);
            return true;
        }
        return false;
    }
    public void slide(double x) {
        if (held == null) return;
        slidAt = System.currentTimeMillis();
        // 64 steps, a gap, and white
        boolean greens = held.arg < 40;
        double part = (x - held.x - BAR_IN) / (held.w - 2 * BAR_IN - BAR_WHITE - (greens ? BAR_GREENS : 0)), end = held.x + held.w - BAR_IN - 6 - 28;
        int k = greens && part > 1.02 && x < end ? Wheel.FRESH + (int) limit(Math.floor((x - end + BAR_GREENS) / GREEN_EACH), 0, 4) : part > 1.02 ? Wheel.WHITE : (int) Math.max(0, Math.min(63, Math.floor(part * 64)));
        if (held.arg >= 40) { made[held.arg - 40] = k; return; }
        if (held.arg >= 30) { colors[held.arg - 30] = Wheel.screen(k); return; }
        if (held.arg < 10) classic[held.arg] = Wheel.screen(k); else if (held.arg < 20) modes[held.arg - 10] = k; else pair[held.arg - 20] = k;
        if (moving() && held.arg < 20) { tuneAt = held.arg >= 10 ? held.arg - 10 : held.arg == ELEC ? 0 : held.arg == GAS ? 1 : held.arg == RECOVER ? 2 : 4; tuneUntil = System.currentTimeMillis() + 4000; }
    }
    private static final double BAR_IN = 30, BAR_WHITE = 96, GREEN_EACH = 52, BAR_GREENS = 5 * GREEN_EACH;

    private void colourBar(double x, double cy, double w, int step, int arg) { colourBar(x, cy, w, step, arg, 92); }
    /** room: how high the row is */
    private void colourBar(double x, double cy, double w, int step, int arg, double room) {
        final double bh = Math.min(48, room - 26);
        final boolean greens = arg < 40;
        final double long1 = w - 2 * BAR_IN - BAR_WHITE - (greens ? BAR_GREENS : 0), one = long1 / 64;
        spot(x, cy - room / 2, w, room, BAR, arg);
        p.layer(greens ? "bar and greens" : "bar", 1, x, cy - bh / 2, w, bh, new Pen.Drawing() { @Override public void on(Pen q) {
            q.box(BAR_IN - 18, 0, long1 + 36, bh, bh / 2, Wheel.screen(0));
            q.box(BAR_IN + long1 - 24, 0, 42, bh, bh / 2, Wheel.screen(63));
            for (int k = 0; k < 64; k++) q.box(BAR_IN + k * one, 0, one + 0.7, bh, 0, Wheel.screen(k));
            double cut = Math.min(2.5, one * 0.16);
            for (int k = 1; k < 64; k++) q.box(BAR_IN + k * one - cut / 2, 0, cut, bh, 0, 0xff000000);
        } });
        double white = x + w - BAR_IN - 6;
        p.box(white - 24, cy - 24, 48, 48, 24, Wheel.screen(Wheel.WHITE));
        if (greens) for (int i = 0; i < 5; i++) p.box(white - 28 - BAR_GREENS + (i + 0.5) * GREEN_EACH - 20, cy - 20, 40, 40, 20, Wheel.screen(Wheel.FRESH + i));
        boolean isWhite = step >= Wheel.WHITE;
        double at = step > Wheel.WHITE ? white - 28 - BAR_GREENS + (step - Wheel.FRESH + 0.5) * GREEN_EACH : isWhite ? white : x + BAR_IN + (step + 0.5) * one, half = isWhite ? Math.min(greens ? step > Wheel.WHITE ? 26 : 28 : 32, room / 2 - 4) : Math.max(17, one / 2 + 6), up = isWhite ? half : Math.min(40, room / 2 - 6), r = isWhite ? half : 12;
        p.box(at - half - 4, cy - up - 4, 2 * half + 8, 2 * up + 8, r + 4, 0xb0000000); // narrow, so the ones beside it stay in sight
        p.box(at - half, cy - up, 2 * half, 2 * up, r, 0xffffffff);
        p.box(at - half + 5, cy - up + 5, 2 * half - 10, 2 * up - 10, Math.max(4, r - 5), Wheel.screen(step));
    }

    private static double limit(double v, double least, double most) { return Math.max(least, Math.min(most, v)); }

    private boolean asking() { long t = System.currentTimeMillis() - sure; return t >= 0 && t < 6000; }

    private void pump(int tenths) {
        Costs c = costs();
        if (c.fills.isEmpty()) return;
        Costs.Fill f = c.fills.get(c.fills.size() - 1);
        double l = f.litres > 0 ? f.litres : Math.round(c.guess(f) * 2) / 2.0;
        double one = Unit.us ? Unit.GALLON : 1; // a tenth of what's shown at a time
        pumped.put(f.when, limit(Math.round((l / one + tenths / 10.0) * 10) / 10.0 * one, 1, tank / 10.0 + 5));
        changed();
    }

    static String num(double v, int places) { return Double.isNaN(v) ? "–" : String.format(Locale.US, "%." + places + "f", v); }
    static String pct(double v) { return Double.isNaN(v) ? "–" : Math.round(v) + "%"; }
    static String wh(double kwh) { return kwh < 0.995 ? Math.round(kwh * 100) * 10 + " Wh" : num(kwh, 1) + " kWh"; }
    static String time(double sec) { long m = Math.round(sec / 60); return m < 60 ? m + " min" : m / 60 + " h " + m % 60 + " min"; }
    static String date(Trip t, String how) { return t.start == 0 ? "Date unknown" : new SimpleDateFormat(how, Locale.US).format(new Date(t.start)); }
    static double main(Trip t, boolean electric) { return electric ? t.electric() : t.gas(); }
    static int scoreColor(double s) { return s >= 75 ? GREEN : s >= 45 ? AMBER : ORANGE; }

    public void draw(Pen pen, double height) {
        p = strong ? new Strong(pen) : pen; H = height;
        spots.clear();
        heard();
        dress();
        if (menu && Math.abs(System.currentTimeMillis() - menuSince) > 8000) menu = false; // nobody picked anything
        th = drawn(shown());
        int own = electricOwn = colors[ELEC];
        if (th == 0) p.box(0, 0, 1920, H, 0, well());
        else if (page != SETTINGS && setup <= 0) colors[ELEC] = electricIn(th); // Settings shows the owner's own
        if (setup < 0 && connected) setup = 1;
        try { if (setup > 0) firstTime(); else pages(); } finally { colors[ELEC] = own; }
    }

    private int th; // the theme of this page
    private void card(double x, double y, double w, double h, double r) { if (th > 0) Theme.card(p, th, x, y, w, h, r); else p.box(x, y, w, h, r, CARD); }
    /** what a switch or a button sinks into, the groove of a bar, and the colour of whatever is picked */
    private int well() { return th > 0 ? 0xb0000000 : BG; }
    private int groove() { return th > 0 ? 0x24ffffff : LINE; }
    private int accent() { return Theme.skin(th) ? Theme.button(th) : th == Theme.SPORT ? 0xffff4a3a : th == Theme.CUBE ? 0xff5b8cff : BLUE; }

    // Live, on a page 720 high: the main gauge, further left when there's a second one at the top beside it
    /** how Live is laid out: the gauge with cards beside it, in the middle of them, two big gauges, or only the gauge */
    public static final int BESIDE = 0, MIDDLE = 1, PAIR = 2, ALONE = 3;
    private static final String[] LAYOUTS = { "Cards", "Middle", "Two dials", "Dial only" };
    public int layout;
    /** what the second gauge shows in this layout: two big ones always have something, and between cards there's no room for it */
    private int second() { return layout == MIDDLE ? NONE : layout == PAIR && second == NONE ? main == BATTERY ? RANGE : BATTERY : second; }
    private boolean two() { return second() != NONE && th != Theme.CUBE; } // the cubes are two already
    private double mainX() { return mainX(second() != NONE && th != Theme.CUBE); }
    private double mainX(boolean two) { return layout == PAIR ? 500 : layout != BESIDE ? 960 : two ? 442 : 546; }
    // the second one, on a page 720 high
    private double secX() { return layout == PAIR ? 1420 : layout == ALONE ? 1392 : 874; }
    private double secY() { return layout == PAIR ? (H / 2 + 12) * 720 / H : 152; }
    private double secR() { return layout == PAIR ? (H / 2 - 42) * 720 / H : 118; }
    /** the same for the picture that never moves: x of the dial; x, y and size of the second one or null; the cubes' x */
    private double[][] places() { return new double[][] { { mainX() }, two() ? new double[] { secX(), secY(), secR() } : null, { cubeX(0), cubeX(1) } }; }
    private String placed() { return (layout == BESIDE ? "" : "@" + layout) + (two() ? "+" : ""); }

    /** what never moves on Live: on a sheet this wide, that starts edge before the page does; behind: with the sky too */
    private static void still(Pen w, int t, double[][] at, double all, double h, double edge, boolean behind) {
        Pen q = new Shift(w, edge, 0, 1);
        if (t != Theme.CUBE) {
            double mx = at[0][0];
            if (behind) Theme.scene(w, t, all, h, mx + edge);
            Theme.dial(new Shift(q, mx, h / 2 + 12, (h / 2 - 42) / Theme.R), t, true);
            if (at[1] != null) Theme.dial(new Shift(q, at[1][0], at[1][1] * h / 720, at[1][2] / Theme.R * h / 720), t, at[1][2] > 200);
            return;
        }
        double[] x = at[2];
        if (behind) Theme.night(w, (x[0] == 398 ? 560 : 960) + edge, all, h, h * 0.4, 620, 0);
        boolean same = x[1] == 1420;
        Theme.waves(new Shift(q, x[0], h * 0.745, h / 720), 285, 240, 1.1);
        if (x[1] > 0) Theme.waves(new Shift(q, x[1], h * (same ? 0.745 : 0.65), h / 720), same ? 285 : 185, same ? 240 : 140, same ? 1.1 : 0.8);
    }

    /** Live as it is with these choices, the gauges over the cards: the real thing, only smaller. x, y, w, h: where */
    private void preview(double x, double y, double w, double h) { preview(x, y, w, h, true); }
    /** full: with the cards; else only the gauges, as big as they go, and the overlay in the corner that's free */
    private void preview(double x, double y, double w, double h, boolean full) {
        card(x, y, w, h, 28);
        final double high = 630, wide = 1004, gap = 10, a = full ? Math.min((w - 28) / wide, (h - 28 - gap) * 0.56 / high) : Math.min((w - 20) / wide, (h - 20) / high), b = Math.min((w - 28) / 900, (h - 28 - gap - a * high) / high);
        Pen page = p;
        double was = H, ringWas = ring, pedalWas = pedal, kmWas = costsKm;
        int spotsWas = spots.size(), own = colors[ELEC];
        Wire real = now; Trip trip = current; boolean there = connected;
        if (real == null || real.flow == Meter.OFF || real.flow == Meter.IDLE) { // nothing moves yet: an example
            now = Wire.parse("L 2 11 -1 0 52.00 57.00 14.00 24.00 0.02 -1.00 1 2 0 21.50 0");
            ring = 0.45; pedal = 14;
        }
        if (current == null && !drives.isEmpty()) { current = drives.get(drives.size() - 1); costsKm = current.km; }
        connected = true;
        H = high;
        if (th > 0) colors[ELEC] = electricIn(th);
        if (layout != BESIDE) {
            double k = Math.min((w - 24) / 1840, (h - 24) / high);
            p = new Shift(page, x + w / 2 - 960 * k, y + (h - high * k) / 2, k);
            final int t = th;
            final double[][] at = places();
            if (th > 0) { p.layer("small" + Theme.name(t) + placed(), 1, 40, 0, 1840, high, new Pen.Drawing() { @Override public void on(Pen q) { still(new Shift(q, -40, 0, 1), t, at, 1920, high, 0, false); } }); themed(); }
            else gauge();
            if (two()) secondGauge();
            cards();
        } else {
        double ax = x + (w - wide * a) / 2, ay = full ? y + 14 : y + (h - high * a) / 2, bx = x + (w - 900 * b) / 2;
        p = new Shift(page, ax, ay, a);
        final int t = th; final boolean two = two(); final double[][] at = places();
        if (th > 0) { p.layer("small" + Theme.name(t) + placed(), 1, 0, 0, wide, high, new Pen.Drawing() { @Override public void on(Pen q) { still(q, t, at, wide, high, 0, false); } }); themed(); }
        else gauge();
        if (two) secondGauge();
        if (full) {
            p = new Shift(page, bx - 1000 * b, ay + a * high + gap, b);
            cards();
        } else if (th != Theme.CUBE) {
            double k = Math.min(1, Math.min(230 / miniW(), 230 / miniH()));
            Pen here = p;
            mini(new Shift(page, ax + a * (two ? wide - 10 - miniW() * k : 10), ay + a * (high - 10 - miniH() * k), a * k));
            p = here;
        }
        }
        p = page; H = was; ring = ringWas; pedal = pedalWas; costsKm = kmWas; colors[ELEC] = own; now = real; current = trip; connected = there;
        while (spots.size() > spotsWas) spots.remove(spots.size() - 1);
    }

    // ---- one theme turning into the next

    /** what a dial was, and since when it's becoming another */
    private static final class Turn {
        int is = -1, from;
        long since = -1, seen;          // since: -1 not begun, the new dial has to be drawn first, which takes a while in the car
        boolean on;
        void to(int t) {
            long now = System.currentTimeMillis();
            if (t != is) {
                on = is >= 0 && now - seen < 2500; // only when it's being looked at
                from = is; is = t; since = -1;
            }
            seen = now;
        }
        double at() { if (!on) return 1; double q = since < 0 ? 0 : (System.currentTimeMillis() - since) / (double) Morph.takes(from, is); if (q >= 1 || q < 0) { on = false; return 1; } return q; }
        boolean goes() { return on && System.currentTimeMillis() - seen < 400; } // whoever left the page in the middle isn't waiting for it
        void go() { if (since < 0) since = System.currentTimeMillis(); }
    }
    private double raise = 1, raise2 = 1; // how far the cubes are built, 1 all the time but in a switch
    private final Turn onLive = new Turn(), onRing = new Turn(), onPage = new Turn();
    private boolean posing;             // another look is being drawn, not the owner's own
    private int electricOwn;
    /** draw again soon */
    public boolean turning() { return onLive.goes() || onRing.goes() || onPage.goes() || System.currentTimeMillis() - making < 300 || (demo || workshop) && (setup == 2 || setup <= 0 && page == SETTINGS && part == 3) || band && needleGoes && System.currentTimeMillis() - needleSeen < 400; }
    /** Smart by day and by night: that only fades */
    private static boolean plain(int a, int b) { return Math.min(a, b) == Theme.SMART && Math.max(a, b) == Theme.SMART_DARK; }

    /** what lies under Live in this theme */
    private void sky(final int t, double see) {
        if (t == 0) { p.box(-side, 0, 1920 + 2 * side, H, 0, faint(BG, see)); return; }
        final double edge = side, all = 1920 + 2 * side, h = H;
        final int was = th;
        th = t;
        final double[][] at = places();
        String how = placed();
        th = was;
        p.layer("live" + Theme.name(t) + how, see, -edge, 0, all, H, new Pen.Drawing() { @Override public void on(Pen w) { still(w, t, at, all, h, edge, true); } });
    }

    private void pages() {
        final double edge = side, all = 1920 + 2 * side;
        if (th == Theme.CUBE && page != LIVE) Theme.sky(new Shift(p, -edge, 0, 1), all, H);
        else if (th > 0 && page != LIVE) Theme.back(new Shift(p, -edge, 0, 1), th, all, H, 960 + edge);
        else if (page == LIVE) {
            gather();
            onLive.to(th);
            double q = onLive.at();
            final int to = th, own = colors[ELEC];
            if (q < 1) {
                sky(onLive.from, 1);
                boolean had = second() != NONE;
                double z = Morph.after(onLive.from, q);
                Pen dial = new Shift(p, mainX(had), H / 2 + 12, (H / 2 - 42) / Theme.R);
                boolean calm = plain(onLive.from, to);
                if (!calm) Morph.dim(dial, onLive.from, to, q);
                if (had && to == Theme.CUBE) Morph.dim(new Shift(p, secX(), secY() * H / 720, (secR() + 6) / Theme.R * H / 720), onLive.from, to, q);
                sky(to, Morph.fresh(to, z));
                onLive.go();
                if (!calm) Morph.play(dial, to, z);
                if (to == Theme.CUBE || onLive.from == Theme.CUBE) { // both cubes, out of the dials or back into them
                    boolean come = to == Theme.CUBE;
                    raise = come ? Morph.coming(q, false) : Morph.going(q); raise2 = come ? Morph.coming(q, true) : Morph.going(q);
                    double k = H / 720, mx = mainX(had), x2 = had ? secX() : cubeX(1), y2 = had ? secY() : cubeY(1) + cubeK(1), r2 = had ? secR() : 14;
                    if (cubeX(1) > 0) Morph.build(new Shift(p, cubeX(1), cubeY(1) * k, k), cubeK(1), raise2, r2, x2 - cubeX(1), y2 - cubeY(1));
                    Morph.build(new Shift(p, cubeX(0), cubeY(0) * k, k), cubeK(0), raise, (H / 2 - 42) / k, mx - cubeX(0), (H / 2 + 12) / k - cubeY(0));
                }
                if (z < Morph.ink(onLive.from, to)) { th = onLive.from; colors[ELEC] = th > 0 ? electricIn(th) : electricOwn; }
            } else if (th > 0) sky(th, 1);
            if (th > 0) themed(); else gauge();
            if (two()) secondGauge();
            if (q < 1 && to == Theme.CUBE && th == Theme.ORIGINAL) p.box(mainX() - H / 2, 0, (two() ? secX() + 160 : mainX() + H / 2) - mainX() + H / 2, H, 0, faint(BG, Morph.ramp(q, 0, 0.2))); // that one has no picture to darken
            cards();
            raise = raise2 = 1;
            th = to; colors[ELEC] = own;
        }
        gather();
        if (page == LIVE) { } else if (page == DRIVE) drive(); else if (page == HISTORY) history(); else if (page == CAR) car(); else if (page == SERVICE) service(); else if (page == COLOURS) paints(); else settings();
        int c = th > 0 ? 0xffa9b4c2 : DIM;
        for (int i = -1; i < 2; i++) p.line(28, 54 + i * 14, 64, 54 + i * 14, 5, c);
        spot(0, 0, LEFT + 10, 112, MENU, 0);
        if (page == LIVE) gear(46, H - 52, c);
        if (page == CAR && dash > 0) dashboard();
        if (!menu) return;
        p.box(-edge, 0, all, H, 0, 0x99000000);
        p.box(-40 - edge, 0, RAIL + 52 + edge, H, 34, th > 0 ? 0xff000000 | Theme.PLATE[th] : 0xff0d1118);
        spot(0, 0, 1920, H, MENU, 0);
        rail();
    }

    /** to what Live shows */
    private void gear(double x, double y, int c) {
        for (int i = 0; i < 8; i++) { double q = Math.PI * i / 4; p.line(x + Math.cos(q) * 13, y + Math.sin(q) * 13, x + Math.cos(q) * 18, y + Math.sin(q) * 18, 6, c); }
        p.arc(x, y, 10.5, 5.5, 0, 360, c);
        spot(0, H - 110, LEFT + 10, 110, GEAR, 0);
    }

    /** a number for a gauge: how it's written, what's under it, how full its bar is (NaN for no bar), its colour */
    private static final class Shown { String v = "–", under = ""; double part = Double.NaN; int color; }

    private Shown show(int what) {
        Shown s = new Shown();
        Trip t = current == null ? null : live && !drives.isEmpty() ? drives.get(drives.size() - 1) : current;
        s.color = Theme.skin(th) ? Theme.ACCENT[th] : th == Theme.SPORT ? 0xffff4a3a : th == Theme.ECO ? ECO_AQUA : th == Theme.CUBE ? 0xff4fe4ff : BLUE;
        switch (what) {
            case SPEED: s.under = Unit.speed(); if (now != null) { s.v = num(Unit.dist(now.speed), 0); s.part = now.speed / 140; } break;
            case BATTERY: s.under = "Battery"; s.color = colors[ELEC]; if (now != null) { s.v = pct(now.soc); s.part = now.soc / 100; } break;
            case RANGE: s.under = Unit.km() + " left"; if (!Double.isNaN(range())) { s.v = left(); s.part = costs().litres() / costs().tank; } break;
            case GAS_USE: s.under = Unit.gas(); s.color = colors[GAS]; if (t != null) { s.v = gas(t.gas()); s.part = t.gas() / 10; } break;
            case ELEC_USE: s.under = Unit.electric(); s.color = colors[ELEC]; if (t != null) { s.v = electric(t.electric()); s.part = t.electric() / 30; } break;
            case ENGINE_OFF: s.under = "Engine off"; s.color = colors[ELEC]; if (t != null) { s.v = pct(t.evShare()); s.part = t.evShare() / 100; } break;
            case RECOVERED: s.under = "Recovered"; s.color = colors[RECOVER]; if (t != null) { s.v = pct(t.recovered); s.part = t.recovered / 100; } break;
            case SCORE: s.under = "Score"; if (t != null) { double v = t.score(heat); s.v = num(v, 0); s.part = v / 100; if (!Double.isNaN(v)) s.color = scoreColor(v); } break;
            case MOTOR: s.under = "Motor"; s.color = colors[ELEC]; if (now != null) { s.part = Math.max(0, Math.min(26, now.motor)) / 26.0; s.v = pct(s.part * 100); } break;
            case PEDAL: s.under = "Pedal"; if (now != null) { s.v = pct(now.pedal); s.part = now.pedal / 100; s.color = now.pedal > now.limit ? colors[GAS] : colors[ELEC]; } break;
            case FORCE: s.under = "G-force"; if (now != null && !Double.isNaN(now.accel)) { double v = Math.abs(now.accel) < 0.005 ? 0 : Math.abs(now.accel); s.v = num(v, 2); s.part = v / 0.5; s.color = now.accel < 0 ? colors[RECOVER] : colors[GAS]; } break;
            case FUEL: s.under = "Fuel"; s.color = colors[GAS]; if (!Double.isNaN(costs().litres())) { s.part = costs().litres() / costs().tank; s.v = pct(s.part * 100); } break;
            case SMALL_BATTERY: s.under = "12 V battery"; s.color = GREEN; if (current != null && current.v12 > 0) { s.v = pct(current.v12); s.part = current.v12 / 100; } break;
            case DISTANCE: s.under = Unit.km(); if (t != null) s.v = num(Unit.dist(t.km), 1); break;
            case TIME: s.under = "min"; if (t != null) s.v = num(Math.floor(t.sec / 60), 0); break;
            case RACE: s.under = "vs best run"; s.v = racing(); if (!Double.isNaN(race)) s.color = race <= 0 ? GREEN : ORANGE; break;
            case BRAKING: s.under = "Braking"; s.color = colors[RECOVER]; if (t != null) { s.v = pct(t.braking()); s.part = t.braking() / 100; } break;
            case STARTS: s.under = "Engine starts"; s.color = colors[GAS]; if (t != null) s.v = "" + t.startCount(); break;
            case COST: s.under = "Gas cost"; if (t != null) s.v = dollars(money(t.fuel)); break;
            case ENGINE_TEMP: s.under = Unit.us ? "Engine °F" : "Engine °C"; if (now != null && !Double.isNaN(now.coolant)) { s.v = num(Unit.us ? Unit.degrees(now.coolant) : now.coolant, 0) + "°"; s.part = now.coolant / 120; s.color = now.coolant < 60 ? BLUE : now.coolant < 108 ? GREEN : ORANGE; } break;
            case RPM: s.under = "Engine rpm"; s.color = colors[GAS]; if (now != null && now.rpm >= 0) { s.v = "" + (now.rpm + 25) / 50 * 50; s.part = now.rpm / 6000.0; } break;
            case AVERAGE: s.under = "avg " + Unit.speed(); if (t != null) s.v = num(Unit.dist(t.average()), 0); break;
            case TOP: s.under = "top " + Unit.speed(); if (t != null) s.v = num(Unit.dist(t.topSpeed()), 0); break;
            case EV_KM: s.under = "electric " + Unit.km(); s.color = colors[ELEC]; if (t != null) { s.v = num(Unit.dist(t.evKm), 1); s.part = t.km > 0 ? t.evKm / t.km : Double.NaN; } break;
            case LONGEST: s.under = "longest EV"; s.color = colors[ELEC]; if (t != null) s.v = num(Unit.dist(t.longestEv), 1); break;
            case GAS_USED: s.under = Unit.l() + " of gas"; s.color = colors[GAS]; if (t != null) s.v = num(Unit.volume(t.fuel), 2); break;
            case SAVED: s.under = "saved"; if (t != null && t.km >= 0.5) { double d = money(compare / 1000 * t.km - t.fuel); s.v = signed(d); s.color = d >= 0 ? GREEN : ORANGE; } break;
            case ENGINE_MIN: s.under = "min engine"; s.color = colors[GAS]; if (t != null) { s.v = num(Math.floor(t.onSec / 60), 0); s.part = t.sec > 0 ? t.onSec / t.sec : Double.NaN; } break;
            case ODOMETER: s.under = Unit.km() + " total"; if (odo() > 0) s.v = num(Math.floor(Unit.dist(odo())), 0); break;
            case POWER: s.under = "kW, about"; if (now != null) { double w = power(); s.v = "" + (Math.round(w) == 0 ? 0 : Math.round(w)); s.part = Math.abs(w) / 100; s.color = w < -0.5 ? colors[RECOVER] : now.engine ? colors[GAS] : colors[ELEC]; } break;
            case KWH: s.under = "kWh stored"; s.color = colors[ELEC]; if (now != null && !Double.isNaN(now.soc)) { s.v = num(now.soc * Trip.PACK_KWH / 100, 2); s.part = now.soc / 100; } break;
            case CLOCK: Date d0 = new Date(); s.v = new SimpleDateFormat("h:mm", Locale.US).format(d0); s.under = new SimpleDateFormat("a", Locale.US).format(d0).toLowerCase(Locale.US); s.color = TEXT; break;
            case LITRES: s.under = Unit.l() + " in the tank"; s.color = colors[GAS]; if (!Double.isNaN(costs().litres())) { s.v = num(Unit.volume(costs().litres()), 0); s.part = costs().litres() / costs().tank; } break;
            case COST_100: s.under = "per 100 " + Unit.km(); if (t != null && !Double.isNaN(t.gas())) s.v = dollars(money(t.gas()) * (Unit.us ? Unit.MILE : 1)); break;
            case CO2: s.under = Unit.us ? "lb of CO2" : "kg of CO2"; if (t != null) s.v = num(t.fuel * 2.31 * (Unit.us ? 2.2046 : 1), 1); break;
            case STREAK: s.under = Unit.km() + " without gas"; s.color = colors[ELEC]; if (t != null) s.v = num(Unit.dist(streak), 1); break;
            case SINCE: s.color = colors[GAS]; if (now != null && now.since >= 0) { boolean on = now.engine; s.v = on ? "On" : now.since < 60 ? "<1" : "" + (int) (now.since / 60); s.under = on ? "engine" : "min ago"; } else s.under = "engine"; break;
            case HEAT_GAS: s.under = Unit.l() + " for heat"; s.color = colors[WARM]; if (t != null) { s.v = num(Unit.volume(t.heatFuel), 2); s.part = t.fuel > 0.01 ? t.heatFuel / t.fuel : Double.NaN; } break;
            case BACK_KWH: s.under = "kWh recovered"; s.color = colors[RECOVER]; if (t != null) s.v = num(t.recoveredKwh(), 2); break;
            case STANDING: s.under = "min stopped"; if (t != null) { double w = Math.max(0, t.sec - t.moveSec); s.v = num(Math.floor(w / 60), 0); s.part = t.sec > 0 ? w / t.sec : Double.NaN; } break;
            case CABIN: s.under = "set"; s.color = TEXT; if (now != null && now.climate == 0) s.v = "Off"; else if (now != null && now.climate == 1) s.v = degrees(now.temp); break;
            case TODAY_KM: case MONTH_KM: s.under = Unit.km() + (what == TODAY_KM ? " today" : " this month"); s.color = TEXT; s.v = num(Unit.dist(sum(what == MONTH_KM)[0]), what == TODAY_KM ? 1 : 0); break;
            case TODAY_GAS: case MONTH_GAS: { double[] a = sum(what == MONTH_GAS); s.under = Unit.gasShort() + (what == TODAY_GAS ? " today" : " month"); s.color = colors[GAS]; if (a[0] >= 0.5) { s.v = gas(a[1] / a[0] * 100); s.part = a[1] / a[0] * 10; } break; }
            case TODAY_COST: case MONTH_COST: s.under = what == TODAY_COST ? "of gas today" : "gas this month"; s.color = TEXT; s.v = dollars(money(sum(what == MONTH_COST)[1])); break;
            case TODAY_EV: case MONTH_EV: { double[] a = sum(what == MONTH_EV); s.under = what == TODAY_EV ? "electric today" : "electric, month"; s.color = colors[ELEC]; if (a[0] >= 0.5) { s.v = pct(a[2] / a[0] * 100); s.part = a[2] / a[0]; } break; }
            default: s.v = "";
        }
        if (!Double.isNaN(s.part)) s.part = Math.max(0, Math.min(1, s.part));
        return s;
    }

    private double kw, streak, streak0;
    private long kwAt, streakOf = -1;
    /** what the wheels ask for now, kW, from the speed and how the car leans on you. About: wind and the road aren't known. Less than zero: slowing down */
    private double power() {
        double v = now.speed / 3.6, to = v < 0.5 || Double.isNaN(now.accel) ? 0 : (1450 * 9.81 * now.accel + 140 + 0.42 * v * v) * v / 1000;
        long t = System.currentTimeMillis();
        kw = t - kwAt > 1500 || t < kwAt ? to : kw + (to - kw) * Math.min(1, 0.004 * (t - kwAt));
        kwAt = t;
        return kw;
    }
    /** how far the car has gone since the engine last ran */
    private void streaks() {
        if (now == null || current == null) return;
        if (current.start != streakOf || current.evKm < streak0) { streakOf = current.start; streak0 = now.engine ? current.evKm : now.since < 0 ? 0 : current.evKm; }
        if (now.engine) streak0 = current.evKm;
        streak = current.evKm - streak0;
    }
    private final double[][] sums = new double[2][];
    private long sumsAt;
    /** km, litres and km without the engine, of today or of this month */
    private double[] sum(boolean month) {
        long t = System.currentTimeMillis();
        if (Math.abs(t - sumsAt) > 1500 || posing) { sums[0] = sums[1] = null; sumsAt = t; }
        int i = month ? 1 : 0;
        if (sums[i] != null) return sums[i];
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(today > 0 ? Math.max(t, today) : t);
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        if (month) c.set(Calendar.DAY_OF_MONTH, 1);
        double[] a = new double[3];
        for (Trip d : drives) if (d.start >= c.getTimeInMillis()) { a[0] += d.km; a[1] += d.fuel; a[2] += d.evKm; }
        return sums[i] = a;
    }

    /** where the bar of the second gauge has got to */
    private double glide(double part) {
        if (Double.isNaN(part)) part = 0;
        sec += (part - sec) * 0.35;
        return sec;
    }

    private double room(String s, double size, int weight, double room) {
        while (size > 16 && p.width(s, size, weight) > room) size -= 2;
        return size;
    }

    private void secondGauge() {
        int what = second();
        Shown s = show(what);
        double k = H / 720, x = secX(), y = secY() * k, r = secR() * k, part = glide(s.part);
        int ink = th > 0 ? Theme.ink(th) : TEXT, weight = Theme.stout(th);
        if (layout == PAIR) { // as big as the first
            int soft = Theme.SOFT[th];
            if (th > 0) {
                Pen d = new Shift(p, x, y, r / Theme.R);
                Theme.hands(d, th, part, Double.NaN, Double.NaN, s.color, s.color, 0, true);
                d.text(called(what), 0, -104, room(called(what), 38, Pen.BOLD, 300), Pen.BOLD, Pen.CENTER, Theme.onDial(th, s.color));
                d.text(s.v, 0, 47, room(s.v, 151, Theme.weight(th), 330), Theme.weight(th), Pen.CENTER, ink);
                if (!s.under.equals(called(what))) d.text(s.under, 0, 96, 34, Pen.REGULAR, Pen.CENTER, soft);
            } else {
                y = H / 2 + 24; r = Math.min(290, H / 2 - 66);
                p.arc(x, y, r, 38, 135, 270, LINE);
                if (part > 0.01) p.arc(x, y, r, 38, 135, 270 * part, s.color);
                double z = r / 290;
                p.text(called(what), x, y - 92 * z, 40, Pen.BOLD, Pen.CENTER, s.color);
                p.text(s.v, x, y + 44 * z, room(s.v, 156 * z, Pen.BOLD, r * 1.3), Pen.BOLD, Pen.CENTER, TEXT);
                if (!s.under.equals(called(what))) p.text(s.under, x, y + 88 * z, 32, Pen.REGULAR, Pen.CENTER, DIM);
            }
            return;
        }
        if (th > 0) Theme.hands(new Shift(p, x, y, r / Theme.R), th, part, Double.NaN, Double.NaN, s.color, s.color, 0, false);
        else {
            p.arc(x, y, r - 12, 17, 135, 270, LINE);
            if (part > 0.01) p.arc(x, y, r - 12, 17, 135, 270 * part, s.color);
        }
        double size = room(s.v, 60 * k, weight, 132 * k);
        p.text(s.v, x, y + size * 0.36, size, weight, Pen.CENTER, ink);
        p.text(s.under, x, y + r + 34 * k, 27, Pen.REGULAR, Pen.CENTER, th > 0 ? 0xffb6c0cc : DIM);
    }

    private void rail() {
        String[] names = { "Live", "Drive", "History", "Car", "Settings", "Service", "Colours" };
        int[] order = { LIVE, DRIVE, HISTORY, CAR, SERVICE, COLOURS, SETTINGS };
        final int n = order.length;
        double h = (H - 24) / n, k0 = Math.min(1, h / 101);
        Pen sheet = p;
        for (int at = 0; at < n; at++) {
            int i = order[at];
            double y = 12 + at * h, cy = 0, cx = 0, mid = RAIL / 2.0 + 6;
            boolean on = page == i;
            if (on) card(20, y + 5, RAIL - 28, h - 10, 26);
            int c = on ? th > 0 ? Theme.ACCENT[th] : BLUE : FAINT;
            p = new Shift(sheet, mid, y + h / 2 - 16 + (1 - k0) * 35, k0); // the picture shrinks with the room there is
            if (i == 0) { p.arc(cx, cy, 24, 7, 140, 260, c); p.line(cx, cy, cx + 11, cy - 11, 7, c); }
            else if (i == 1) { p.line(cx - 24, cy + 20, cx - 10, cy - 22, 7, c); p.line(cx + 24, cy + 20, cx + 10, cy - 22, 7, c); p.line(cx, cy + 20, cx, cy + 10, 6, c); p.line(cx, cy - 2, cx, cy - 10, 6, c); }
            else if (i == 3) { // a pump
                p.box(cx - 20, cy - 22, 26, 44, 6, c); p.box(cx - 14, cy - 15, 14, 12, 2, on ? CARD : BG);
                p.line(cx + 8, cy - 14, cx + 18, cy - 5, 5, c); p.line(cx + 18, cy - 5, cx + 18, cy + 14, 5, c);
            } else if (i == SERVICE) { // a wrench
                p.line(cx - 17, cy + 19, cx + 4, cy - 2, 10, c);
                p.arc(cx + 10, cy - 9, 11, 8, 10, 250, c);
            } else if (i == COLOURS) { // in the owner's own
                p.box(cx - 13, cy - 24, 26, 26, 13, colors[GAS]); p.box(cx - 28, cy - 1, 26, 26, 13, colors[ELEC]); p.box(cx + 2, cy - 1, 26, 26, 13, colors[RECOVER]);
            } else if (i == 4) {
                double[] knob = { 9, -9, 3 };
                for (int k = 0; k < 3; k++) { double ly = cy - 17 + k * 17; p.line(cx - 24, ly, cx + 24, ly, 5, c); p.box(cx + knob[k] - 8, ly - 8, 16, 16, 8, c); }
            } else { p.line(cx - 20, cy + 20, cx - 20, cy + 2, 10, c); p.line(cx, cy + 20, cx, cy - 20, 10, c); p.line(cx + 20, cy + 20, cx + 20, cy - 6, 10, c); }
            p = sheet;
            p.text(names[i], mid, y + h / 2 + 34 - (1 - k0) * 14, 24, on ? Pen.BOLD : Pen.REGULAR, Pen.CENTER, on ? TEXT : DIM);
            spot(0, y, RAIL + 10, h, TAB, i);
        }
    }

    private int flowColor(int f) {
        switch (f) {
            case Meter.ELECTRIC: return colors[ELEC];
            case Meter.BRAKING: return colors[RECOVER];
            case Meter.GAS: case Meter.BOTH: case Meter.CHARGING: case Meter.SHARED: return colors[GAS];
            default: return FAINT;
        }
    }
    /** the second colour when two things happen at once, else the same one */
    private int flowColor2(int f) { return f == Meter.BOTH ? colors[ELEC] : f == Meter.SHARED ? colors[RECOVER] : flowColor(f); }
    static String flowName(int f) {
        switch (f) {
            case Meter.ELECTRIC: return "Electric";
            case Meter.BRAKING: return "Recovering";
            case Meter.GAS: return "Gas";
            case Meter.BOTH: return "Gas + electric";
            case Meter.CHARGING: return "Gas, charging";
            case Meter.SHARED: return "Gas + recovering";
            case Meter.IDLE: return "Ready";
            default: return "Car is off";
        }
    }

    // the cubes: speed in the big one, the battery in the small one, further back. Where, how high, how big, on a page 720 high
    private double cubeX(int i) { return i == 0 ? layout == PAIR ? 500 : layout != BESIDE ? 960 : 398 : layout == PAIR ? 1420 : layout == ALONE ? 1330 : layout == MIDDLE ? -1 : 768; } // under 0: there's none
    private double cubeY(int i) { return i == 0 || layout == PAIR ? 326 : 336; }
    private double cubeK(int i) { return i == 0 || layout == PAIR ? 148 : 84; }
    /** the dial, or the cubes, over the picture that's already there */
    private void themed() {
        int f = now == null || !connected ? Meter.OFF : now.flow, c = flowColor(f), c2 = flowColor2(f), soft = Theme.SOFT[th];
        boolean on = f != Meter.OFF;
        double go = on ? ring : 0, foot = on ? Math.max(0, Math.min(1, pedal / 60)) : Double.NaN, mark = on ? Math.min(1, now.limit / 60) : Double.NaN;
        String name = !connected ? "Connecting…" : flowName(f), bat = now == null ? "–" : pct(now.soc), far = Double.isNaN(range()) ? "" : left() + " " + Unit.km() + " left";
        int nc = f == Meter.OFF || f == Meter.IDLE ? TEXT : c, big1 = main == NONE ? BATTERY : main;
        Shown first = show(big1);
        if (th == Theme.CUBE) {
            double k = H / 720;
            Pen one = new Shift(p, cubeX(0), cubeY(0) * k, k), two = new Shift(p, cubeX(1), cubeY(1) * k, k);
            double word = Morph.word(raise), word2 = Morph.word(raise2);
            flowText(name, cubeX(0), 76 * k, 42, faint(nc, word), faint(c2, word), word);
            // the small cube is the second gauge: the battery, unless something else was picked or the big one has it
            if (cubeX(1) > 0) {
            int what = second() != NONE ? second() : on && big1 == BATTERY ? RANGE : BATTERY;
            Shown other = show(what);
            final double room2 = layout == PAIR ? 330 : 200;
            p.layer("cube2" + (layout == PAIR ? "b" : ""), Morph.glass(raise2), cubeX(1) - room2, 0, 2 * room2, H, new Pen.Drawing() { @Override public void on(Pen q) { Theme.cube(new Shift(q, room2, cubeY(1) * H / 720, H / 720), cubeK(1)); } });
            if (!Double.isNaN(other.part)) Theme.edge(two, cubeK(1), glide(other.part) * Morph.bar(raise2), Double.NaN, Double.NaN, other.color, other.color, 0);
            if (layout == PAIR) { double big = room(other.v, other.v.length() > 2 ? 154 : 180, Pen.BOLD, 262); Theme.number(two, other.v, 0, big * 0.27, big, Morph.bar(raise2)); }
            else Theme.number(two, other.v, 0, 19, room(other.v, 70, Pen.BOLD, 138), Morph.bar(raise2));
            boolean ranges = what == RANGE || big1 == RANGE && on || far.length() == 0;
            p.text(other.under, cubeX(1), ranges ? H - 42 : H - 80, 28, Pen.REGULAR, Pen.CENTER, faint(soft, word2));
            if (!ranges) p.text(far, cubeX(1), H - 42, 32, Pen.BOLD, Pen.CENTER, faint(TEXT, word2));
            }
            // and the big one in front of it
            final double room = 330;
            p.layer("cube", Morph.glass(raise), (cubeX(0) - room), 0, 2 * room, H, new Pen.Drawing() { @Override public void on(Pen q) { Theme.cube(new Shift(q, room, cubeY(0) * H / 720, H / 720), cubeK(0)); } });
            double bar = Morph.bar(raise);
            Theme.edge(one, cubeK(0), go * bar, raise < 1 ? Double.NaN : foot, raise < 1 ? Double.NaN : mark, c, c2, colors[MARK]);
            if (!on) return;
            double z = Math.min(first.v.length() > 2 ? 154 : 180, room(first.v, 180, Pen.BOLD, 262));
            Theme.number(one, first.v, 0, z * 0.27, z, bar);
            one.slope(first.under, first.under.length() > 8 ? 118 : 131, first.under.length() > 8 ? 159 : 155, first.under.length() > 8 ? 24 : 28, faint(0xffffff, word), 0.31);
            double half = (p.width("engine usually starts", 25, Pen.REGULAR) + 24) / 2;
            p.box(cubeX(0) - half, H - 58, 14, 14, 7, faint(colors[MARK], word));
            p.text("engine usually starts", cubeX(0) - half + 24, H - 42, 25, Pen.REGULAR, Pen.LEFT, faint(soft, word));
            return;
        }
        double k = (H / 2 - 42) / Theme.R;
        Pen d = new Shift(p, mainX(), H / 2 + 12, k);
        if (band) {
            double at = needle(f), edge = bandEdge();
            Theme.band(d, th, at, edge, 32, bandColors(), c2, c, true);
            Theme.hands(d, th, 0, on ? (at - 135) / 270 : Double.NaN, on ? (edge - 135) / 270 : Double.NaN, c, c2, colors[MARK], true);
        } else Theme.hands(d, th, go, foot, mark, c, c2, colors[MARK], true);
        Pen page = p;
        p = d;
        int ink = Theme.ink(th);
        double size = on ? 38 : 44;
        while (p.width(name, size, Pen.BOLD) > 325) size -= 2;
        if (!on) {
            p.text(name, 0, now == null ? 14 : -14, size, Pen.BOLD, Pen.CENTER, ink);
            if (now != null) { p.text("Battery " + bat, 0, 40, 32, Pen.REGULAR, Pen.CENTER, soft); p.text(far, 0, 84, 30, Pen.BOLD, Pen.CENTER, ink); }
        } else {
            flowText(name, 0, -104, size, f == Meter.IDLE ? ink : Theme.onDial(th, nc), Theme.onDial(th, c2));
            int weight = Theme.weight(th);
            boolean both = big1 != BATTERY && big1 != RANGE; // the battery and the range under it, unless it's one of them
            double z = Math.min(both ? 151 : 125, room(first.v, 151, weight, 330));
            p.text(first.v, 0, 38 - (151 - z) * 0.2, z, weight, Pen.CENTER, ink);
            p.text(first.under, 0, 76, 28, Pen.REGULAR, Pen.CENTER, soft);
            if (big1 != BATTERY) p.text("Battery " + bat, 0, both ? 121 : 135, 27, both ? Pen.REGULAR : Pen.BOLD, Pen.CENTER, both ? soft : ink);
            if (big1 != RANGE) p.text(far, 0, both ? 157 : 135, 27, Pen.BOLD, Pen.CENTER, ink);
            double half = (p.width("engine usually starts", 22, Pen.REGULAR) + 24) / 2;
            p.box(-half, 250, 15, 8, 4, th == Theme.SMART && colors[MARK] == AMBER ? 0xffd08a00 : Theme.skin(th) ? Theme.onDial(th, colors[MARK]) : colors[MARK]);
            p.text("engine usually starts", 24 - half, 262, 22, Pen.REGULAR, Pen.LEFT, th == Theme.SMART ? 0xff2c343f : Theme.bright(th) ? 0xff43351c : soft);
        }
        p = page;
    }

    /** a line across the band */
    private static void tickOn(Pen d, double at, double thick, int color) {
        double q = Math.toRadians(at), cos = Math.cos(q), sin = Math.sin(q);
        d.line(cos * 218, sin * 218, cos * 258, sin * 258, thick + 5, 0xc0000000);
        d.line(cos * 218, sin * 218, cos * 258, sin * 258, thick, color);
    }
    private void gauge() {
        double cx = mainX(), cy = H / 2 + 24, r = Math.min(290, H / 2 - 66);
        int f = now == null ? Meter.OFF : now.flow, c = flowColor(f);
        if (band) {
            Pen d = new Shift(p, cx, cy, r / Theme.TRACK);
            double at = needle(f), edge = bandEdge();
            Theme.band(d, 0, at, edge, 32, bandColors(), flowColor2(f), c, true);
            if (f != Meter.OFF && now != null) { tickOn(d, edge, 9, colors[MARK]); tickOn(d, at, 9, 0xffffffff); }
        } else p.arc(cx, cy, r, 38, 135, 270, LINE);
        if (!band && ring > 0.01 && f != Meter.OFF) {
            double sweep = 270 * Math.min(1, ring);
            p.arc(cx, cy, r, 38, 135, sweep, flowColor2(f));
            if (flowColor2(f) != c) p.arc(cx, cy, r, 38, 135, sweep / 2, c);
        }
        // the thin arc inside: your foot, and where the engine usually comes on
        double r2 = r - 48;
        if (!band) p.arc(cx, cy, r2, 10, 135, 270, 0xff1a212c);
        if (!band && now != null && f != Meter.OFF) {
            double full = 60, lim = Math.min(full, now.limit) / full * 270 + 135;
            if (pedal > 0.5) p.arc(cx, cy, r2, 10, 135, 270 * Math.min(1, pedal / full), pedal > now.limit ? colors[GAS] : 0xffc6d0dd);
            double a = Math.toRadians(lim);
            p.line(cx + Math.cos(a) * (r2 - 17), cy + Math.sin(a) * (r2 - 17), cx + Math.cos(a) * (r2 + 13), cy + Math.sin(a) * (r2 + 13), 8, colors[MARK]);
        }
        String name = !connected ? "Connecting…" : flowName(f);
        boolean on = f != Meter.OFF && connected && now != null, fast = on && main != NONE;
        double size = fast ? 40 : 60, z = r / 290;
        while (p.width(name, size, Pen.BOLD) > r2 * 1.5) size -= 2;
        int nc = f == Meter.OFF || f == Meter.IDLE ? TEXT : c;
        String battery = "Battery " + (now == null ? "–" : pct(now.soc));
        if (fast) {
            flowText(name, cx, cy - 92 * z, size, nc, flowColor2(f));
            Shown s = show(main);
            double big = room(s.v, 156 * z, Pen.BOLD, r2 * 1.5);
            p.text(s.v, cx, cy + 44 * z - (156 * z - big) * 0.2, big, Pen.BOLD, Pen.CENTER, TEXT);
            p.text(s.under, cx, cy + 88 * z, 32, Pen.REGULAR, Pen.CENTER, DIM);
            if (main != BATTERY) p.text(battery, cx, cy + (main == RANGE ? 164 : 142) * z, 32, Pen.REGULAR, Pen.CENTER, DIM);
            if (main != RANGE && !Double.isNaN(range())) p.text(left() + " " + Unit.km() + " left", cx, cy + (main == BATTERY ? 164 : 186) * z, 32, Pen.BOLD, Pen.CENTER, TEXT);
        } else {
            flowText(name, cx, cy - 6, size, nc, flowColor2(f));
            p.text(battery, cx, cy + 56, 38, Pen.REGULAR, Pen.CENTER, DIM);
            if (!Double.isNaN(range())) p.text(left() + " " + Unit.km() + " left", cx, cy + 108, 34, Pen.BOLD, Pen.CENTER, TEXT);
        }
        p.box(cx - 116, cy + r * 0.84 - 7, 20, 8, 4, colors[MARK]);
        p.text("engine usually starts", cx - 86, cy + r * 0.84 + 6, 25, Pen.REGULAR, Pen.LEFT, DIM);
    }

    /** the cards this layout has room for */
    private boolean has(int at) { return layout < PAIR || layout == PAIR && at < 3; }
    private void columns(Trip t) {
        if (layout == PAIR) {
            double x = 824, w = 272, gap = 18, h = (H - 60 - 2 * gap) / 3;
            for (int i = 0; i < 3; i++) slab(i, t, x, 30 + i * (h + gap), w, h);
            return;
        }
        int[][] by = { { 0, 1, 4 }, { 2, 3, 5 } };
        for (int c = 0; c < 2; c++) {
            int n = choosing || seen(deck[by[c][2]]) ? 3 : 2;
            double w = 500, x = c == 0 ? 110 : 1310, gap = 20, h = (H - 60 - (n - 1) * gap) / n;
            for (int i = 0; i < n; i++) slab(by[c][i], t, x, 30 + i * (h + gap), w, h);
        }
    }
    /** a big card: its name, a big number, and a bar under it when it can be full or empty */
    private void slab(int at, Trip t, double x, double y, double w, double h) {
        int what = deck[at];
        if (what == WHY || what == AIR || what == NONE) { low(at, t, x, y, w, h, true); return; }
        place(at, x, y, w, h);
        card(x, y, w, h, 26);
        Shown s = item(what, t);
        boolean slim = w < 400, bar = !Double.isNaN(s.part);
        double in = slim ? 22 : 30, base = y + h - (bar ? 46 : 34), z = Math.min(slim ? 66 : 92, h * 0.46);
        p.text(called(what), x + in, y + 46, room(called(what), 29, Pen.REGULAR, w - 2 * in), Pen.REGULAR, Pen.LEFT, DIM);
        z = room(s.v, z, Pen.BOLD, slim ? w - 2 * in : w * 0.6);
        p.text(s.v, x + in, base, z, Pen.BOLD, Pen.LEFT, s.color);
        if (!slim) p.text(s.under, x + w - in, base - 2, room(s.under, 28, Pen.REGULAR, w - 2 * in - 16 - p.width(s.v, z, Pen.BOLD)), Pen.REGULAR, Pen.RIGHT, DIM);
        else { double left = w - 2 * in - 10 - p.width(s.v, z, Pen.BOLD); if (p.width(s.under, 17, Pen.REGULAR) <= left) p.text(s.under, x + w - in, base - 2, room(s.under, 23, Pen.REGULAR, left), Pen.REGULAR, Pen.RIGHT, DIM); }
        if (bar) { p.box(x + in, y + h - 26, w - 2 * in, 8, 4, groove()); if (s.part > 0.02) p.box(x + in, y + h - 26, Math.max(8, (w - 2 * in) * s.part), 8, 4, s.color); }
    }

    private void cards() {
        Trip t = current == null ? null : live ? drives.get(drives.size() - 1) : current;
        for (int i = 0; i < 6; i++) slots[i] = null;
        if (layout == ALONE) return;
        if (layout != BESIDE) { columns(t); return; }
        double x = 1020, w = 1920 - x - 40;
        double top = 30, big = (H - 90) * 0.5;
        bigCard(t, x, top, w, big, "this drive");
        if (!Double.isNaN(race) && live) {
            String v = racing().replaceAll("^[-+]", ""), so = v.equals("0¢") ? "Level with your best run" : v + (race < 0 ? " less gas than your best run" : " more gas than your best run");
            p.box(x + 34, top + 84, 14, 14, 7, race <= 0 ? GREEN : ORANGE);
            p.text(so, x + 60, top + 101, fit(so, 28, w - 420), Pen.BOLD, Pen.LEFT, race <= 0 ? GREEN : ORANGE);
        }
        double y = top + big + 20, h = (H - y - 30 - 20) * 0.62, gap = 20, tw = (w - 3 * gap) / 4;
        boolean a = choosing || seen(deck[4]), b = choosing || seen(deck[5]);
        if (!a && !b) h = H - y - 30;
        for (int i = 0; i < 4; i++) {
            Shown s = item(deck[i], t);
            place(i, x + i * (tw + gap), y, tw, h);
            tile(x + i * (tw + gap), y, tw, h, called(deck[i]), s.v, s.under, s.color);
        }
        y += h + 20;
        h = H - y - 30;
        double cw = a && b ? (w - gap) * 0.56 : w;
        if (a) low(4, t, x, y, cw, h, b);
        if (b) low(5, t, a ? x + cw + gap : x, y, a ? w - cw - gap : w, h, a);
    }

    // ---- what the cards on Live show, the owner's choice

    /** besides the gauges' numbers: how often the engine came on, what the gas cost, what it came on for, the climate. NONE leaves a low card out */
    public static final int STARTS = 18, COST = 19, WHY = 20, AIR = 21;
    private static final int[] DECK = { DISTANCE, RECOVERED, STARTS, SCORE, WHY, AIR };
    /** four small ones, then the two low ones under them */
    public final int[] deck = DECK.clone();
    /** what one can't show is another's: a sentence needs the widest */
    private static boolean fits(int at, int what) { return what >= 0 && what <= LAST && (what == WHY ? at == 4 : what != AIR && what != NONE || at > 3); }
    public void deck(int at, int what) { if (fits(at, what)) deck[at] = what; }
    /** as it's kept */
    public String deck() { StringBuilder b = new StringBuilder(); for (int k : deck) b.append(b.length() == 0 ? "" : ",").append(k); return b.toString(); }
    public void deck(String s) {
        String[] v = s.split(",");
        if (v.length == deck.length) for (int i = 0; i < v.length; i++) try { deck(i, Integer.parseInt(v[i])); } catch (NumberFormatException notOne) { }
    }
    /** the last card with the climate or, before there was a choice, without it */
    public void climate(boolean on) { if (on != (deck[5] == AIR)) deck[5] = on ? AIR : deck[5] == AIR ? NONE : deck[5]; }
    /** another number for a card. If it's on another card already, the two change places */
    private void put(int at, int what) {
        int was = deck[at];
        if (!fits(at, what) || was == what) return;
        for (int i = 0; i < deck.length; i++) if (deck[i] == what && what != NONE && fits(i, was)) deck[i] = was;
        deck[at] = what;
    }

    private boolean choosing, fromLive;
    private int slot;
    private long chosen;
    private final double[][] slots = new double[6][];
    private void place(int i, double x, double y, double w, double h) { slots[i] = new double[] { x, y, w, h }; if (page == LIVE) spot(x, y, w, h, CARDS, i); }

    private boolean seen(int what) { return what != NONE && (what != AIR || connected && now != null && now.climate >= 0); }

    /** a number for a card, with the few words under it */
    private Shown item(int what, Trip t) {
        Shown s = show(what);
        switch (what) {
            case SPEED: s.color = TEXT; break;
            case RANGE: s.color = TEXT; break;
            case AVERAGE: case TOP: s.under = Unit.speed(); s.color = TEXT; break;
            case ODOMETER: s.under = Unit.km(); s.color = TEXT; break;
            case ENGINE_TEMP: s.under = Double.isNaN(now == null ? Double.NaN : now.coolant) ? "not said yet" : now.coolant < 60 ? "still cold" : now.coolant < 108 ? "warmed up" : "running hot"; break;
            case RPM: s.under = "rpm"; break;
            case EV_KM: s.under = Unit.km() + ", engine off"; break;
            case LONGEST: s.under = Unit.km() + " in one go"; break;
            case GAS_USED: s.under = Unit.l() + " this drive"; break;
            case SAVED: s.under = "vs " + (Unit.us ? num(Unit.gas(compare / 10), 0) + " mpg" : num(compare / 10, 1) + " L"); break;
            case ENGINE_MIN: s.under = "min running"; break;
            case POWER: s.under = "kW, about"; break;
            case KWH: s.under = "kWh of 1.32"; break;
            case LITRES: s.under = Unit.l() + " in the tank"; break;
            case STREAK: s.under = Unit.km() + ", no engine"; break;
            case BACK_KWH: s.under = "kWh this drive"; break;
            case STANDING: s.under = "min this drive"; break;
            case TODAY_KM: case MONTH_KM: s.under = Unit.km() + " driven"; break;
            case TODAY_GAS: case MONTH_GAS: s.under = Unit.gas(); break;
            case TODAY_COST: case MONTH_COST: s.under = "of gas"; break;
            case TODAY_EV: case MONTH_EV: s.under = "of the way"; break;
            case TIME: s.color = TEXT; break;
            case BATTERY: s.under = "charged"; break;
            case ENGINE_OFF: s.under = "of the way"; break;
            case MOTOR: s.under = "of its power"; break;
            case PEDAL: s.under = "pressed"; break;
            case FORCE: s.under = "g"; break;
            case FUEL: s.under = "in the tank"; break;
            case SMALL_BATTERY: s.under = "battery"; break;
            case BRAKING: s.under = "was gentle"; break;
            case RACE: s.under = "in gas"; break;
            case DISTANCE: s.under = t == null ? Unit.km() : Unit.km() + "  ·  " + dollars(money(t.fuel)); s.color = TEXT; break;
            case RECOVERED: s.under = t != null && t.shared >= 0.5 ? "+" + pct(t.shared) + " with gas" : "of battery"; break;
            case SCORE: s.under = t != null && t.mostlyHeat(heat) ? "mostly heat" : "out of 100"; if (t == null || Double.isNaN(t.score(heat))) s.color = TEXT; break;
            case STARTS: s.v = t == null ? "–" : "" + t.startCount(); s.under = t == null ? "" : t.starts[Trip.HEAT] == 0 ? "this drive" : t.starts[Trip.HEAT] + " for heat"; s.color = colors[GAS]; break;
            case COST: s.v = t == null ? "–" : dollars(money(t.fuel)); s.under = "of gas"; s.color = TEXT; break;
            default:
        }
        return s;
    }

    /** one of the two under the small ones. narrow: the other is there too */
    private void low(int at, Trip t, double x, double y, double w, double h, boolean narrow) {
        int what = deck[at];
        place(at, x, y, w, h);
        card(x, y, w, h, 24);
        double m = y + h / 2;
        if (what == WHY) {
            boolean started = t != null && now != null && now.cause >= 0;
            String say = !connected ? "Waiting for the recorder. It starts with the car." : t == null ? narrow ? "Ready to record" : "Your next drive is recorded by itself." :
                    !started ? "No engine so far. Nice." : now.engine && now.cause == Trip.HEAT ? "Heat is running the engine" : (narrow ? "" : "Engine came on: ") + Trip.CAUSES[now.cause].toLowerCase(Locale.US) + (now.since >= 0 ? ", " + ago(now.since) : "");
            if (narrow && started && !say.startsWith("Heat")) say = "Engine: " + say;
            p.box(x + 26, m - 9, 18, 18, 9, !started ? (connected ? BLUE : FAINT) : causeColor(now.cause));
            p.text(say, x + 62, m + 10, fit(say, 31, w - 84), Pen.REGULAR, Pen.LEFT, TEXT);
        } else if (what == AIR && (now == null || now.climate <= 0)) p.text(now == null || now.climate < 0 ? "Climate" : "Climate off", x + w / 2, m + 10, 31, Pen.REGULAR, Pen.CENTER, DIM);
        else if (what == AIR) {
            String set = degrees(now.temp), rest = (now.fan >= 0 ? "Fan " + now.fan : "") + (now.ac == 1 ? "  ·  A/C" : "");
            p.text(set, x + 26, m + 15, 42, Pen.BOLD, Pen.LEFT, now.temp > 27 ? ORANGE : now.temp < 17 ? BLUE : TEXT);
            p.text(rest, x + w - 26, m + 11, 30, Pen.REGULAR, Pen.RIGHT, DIM);
        } else if (what == NONE) p.text("Off", x + w / 2, m + 10, 31, Pen.REGULAR, Pen.CENTER, FAINT); // only while choosing
        else {
            Shown s = item(what, t);
            String name = called(what);
            double all = p.width(name, 30, Pen.REGULAR) + p.width(s.v, 42, Pen.BOLD) + p.width(s.under, 26, Pen.REGULAR) + 36, k = Math.min(1, (w - 52) / all);
            p.text(name, x + 26, m + 11 * k, 30 * k, Pen.REGULAR, Pen.LEFT, DIM);
            p.text(s.under, x + w - 26, m + 11 * k, 26 * k, Pen.REGULAR, Pen.RIGHT, DIM);
            p.text(s.v, x + w - 26 - (p.width(s.under, 26 * k, Pen.REGULAR) + (s.under.length() > 0 ? 12 * k : 0)), m + 14 * k, 42 * k, Pen.BOLD, Pen.RIGHT, s.color);
        }
    }

    /** a picture of what's being chosen for, and beside it all it could show */
    private void deckPage() {
        if (fromLive && now != null && now.speed > 5 && System.currentTimeMillis() - chosen > 20000) { choosing = false; page = LIVE; } // touched by accident on the road: back to the gauge
        final boolean cards = slot < 6;
        double x = LEFT + 40, top = head(), h = H - top - foot(), gap = 9;
        double rx = layout == BESIDE ? 1020 : layout == PAIR ? 800 : 90, rw = layout == BESIDE ? 860 : layout == PAIR ? 320 : 1740; // the part of Live with the cards
        double k = cards ? Math.min(h / (H - 60), 760 / rw) : 0, lw = cards ? layout == BESIDE ? 860 * k : 760 : 640;
        String title = cards ? "Cards on Live" : slot == 6 ? "Big number" : slot == 7 ? "Second gauge" : slot == 8 ? "Overlay, big number" : "Overlay, small number";
        p.text(title, x, 74, 44, Pen.BOLD, Pen.LEFT, TEXT);
        p.text(cards ? "Tap a card, then what it shows" : "Tap what it shows", x + p.width(title, 44, Pen.BOLD) + 30, 72, 28, Pen.REGULAR, Pen.LEFT, DIM);
        button(1880 - 210, 59, 210, "Done", CHOSEN, -2);
        if (cards) button(1880 - 210 - 16 - 210, 59, 210, "Reset", CHOSEN, -1);
        Pen page = p;
        Trip trip = current;
        double km = costsKm;
        if (current == null && !drives.isEmpty()) { current = drives.get(drives.size() - 1); costsKm = current.km; }
        if (cards) {
            int spotsWas = spots.size();
            double ox = x + (lw - rw * k) / 2 - rx * k, oy = top + (h - (H - 60) * k) / 2 - 30 * k;
            p = new Shift(page, ox, oy, k);
            if (layout == MIDDLE) { p.arc(960, H / 2 + 12, H / 2 - 60, 10, 135, 270, LINE); p.text("Your gauge", 960, H / 2 + 22, 40, Pen.BOLD, Pen.CENTER, FAINT); }
            cards();
            double[] on = slots[slot];
            if (on != null) p.rim(on[0] - 3, on[1] - 3, on[2] + 6, on[3] + 6, 27, 6, accent(), accent());
            p = page;
            while (spots.size() > spotsWas) spots.remove(spots.size() - 1);
            if (layout == BESIDE) spot(x, top, 860 * k, slots[0][1] * k - 30 * k - 6, SWITCH, 0);
            for (int i = 0; i < 6; i++) if (slots[i] != null) { double[] s = slots[i]; spot(ox + s[0] * k - 6, oy + s[1] * k - 6, s[2] * k + 12, s[3] * k + 12, CARDS, i); }
        } else if (slot < 8) preview(x, top, lw, h, false);
        else floating(x, top, lw, h);
        Trip t = current == null ? null : live && !drives.isEmpty() ? drives.get(drives.size() - 1) : current;
        double gx = x + lw + 26, gw = 1880 - gx, tabs = 60, y0 = top + tabs + 12, cw = (gw - 2 * gap) / 3, ch = (h - tabs - 12 - 4 * gap) / 5, one = gw / GROUPS.length;
        p.box(gx, top, gw, tabs, tabs / 2, well());
        p.box(gx + group * one + 4, top + 4, one - 8, tabs - 8, (tabs - 8) / 2, accent());
        for (int i = 0; i < GROUPS.length; i++) { p.text(GROUPS[i], gx + (i + 0.5) * one, top + tabs / 2 + 10, room(GROUPS[i], 28, Pen.BOLD, one - 18), Pen.BOLD, Pen.CENTER, i == group ? BG : DIM); spot(gx + i * one, top - 6, one, tabs + 12, GROUP, i); }
        int now = chosenNow(), at = 0;
        int[] list = CHOICE[group];
        boolean none = !cards || slot > 3; // it can be left out: always in the last place
        for (int n = 0; n < 15; n++) {
            int i = n < list.length ? list[n] : n == 14 && none ? NONE : -1;
            if (i < 0 || i != NONE && (cards ? !fits(slot, i) : i == WHY || i == AIR)) continue;
            if (i != NONE) at++;
            int cell = i == NONE ? 14 : at - 1;
            double cx = gx + cell % 3 * (cw + gap), cy = y0 + cell / 3 * (ch + gap);
            boolean is = now == i;
            p.box(cx, cy, cw, ch, 20, is ? accent() : Theme.skin(th) ? Skin.mix(0xff000000 | Theme.PLATE[th], 0xff000000, 0.45) : 0xff10151d);
            if (!is) p.rim(cx, cy, cw, ch, 20, 1.5, i == NONE ? FAINT : LINE, LINE);
            String name = i == NONE ? cards || slot == 7 ? "Off" : "None" : called(i), v = i == WHY || i == AIR || i == NONE ? "" : item(i, t).v, u = v.length() == 0 || v.equals("–") ? "" : item(i, t).under;
            if (v.equals("–")) v = "";
            p.text(name, cx + cw / 2, cy + ch / 2 + (v.length() > 0 ? -3 : 10), room(name, 28, Pen.BOLD, cw - 24), Pen.BOLD, Pen.CENTER, is ? BG : TEXT);
            if (v.length() > 0) p.text(v + (u.length() > 0 && p.width(v + "  " + u, 21, Pen.REGULAR) < cw - 24 ? "  " + u : ""), cx + cw / 2, cy + ch / 2 + 25, 21, Pen.REGULAR, Pen.CENTER, is ? BG : DIM);
            spot(cx - gap / 2, cy - gap / 2, cw + gap, ch + gap, CHOSEN, i);
        }
        current = trip; costsKm = km;
    }
    private static final String[] GROUPS = { "Driving", "Electric", "Engine", "Money", "Totals" };
    private static final int[][] CHOICE = { { SPEED, POWER, PEDAL, FORCE, BRAKING, AVERAGE, TOP, DISTANCE, TIME, STANDING, ODOMETER, CLOCK, CABIN, AIR },
            { BATTERY, KWH, MOTOR, ELEC_USE, RECOVERED, BACK_KWH, ENGINE_OFF, EV_KM, STREAK, LONGEST, SMALL_BATTERY },
            { ENGINE_TEMP, RPM, STARTS, ENGINE_MIN, SINCE, WHY, GAS_USE, GAS_USED, HEAT_GAS, RANGE, FUEL, LITRES },
            { COST, COST_100, SAVED, SCORE, RACE, CO2 }, { TODAY_KM, TODAY_GAS, TODAY_COST, TODAY_EV, MONTH_KM, MONTH_GAS, MONTH_COST, MONTH_EV } };
    private int group;
    private static int groupOf(int what) { for (int g = 0; g < CHOICE.length; g++) for (int k : CHOICE[g]) if (k == what) return g; return -1; }
    /** what the thing being chosen for shows now */
    private int chosenNow() { return slot < 6 ? deck[slot] : slot == 6 ? main : slot == 7 ? second : shows(look[slot - 6]); }
    /** to choose for this one */
    private void open(int at) {
        slot = at;
        if (slot < 6 && !has(slot)) slot = 0;
        chosen = System.currentTimeMillis();
        int g = groupOf(chosenNow());
        if (g >= 0) group = g;
    }

    /** "Gas + electric" with each word in its own colour */
    private void flowText(String name, double cx, double base, double size, int first, int second) { flowText(name, cx, base, size, first, second, 1); }
    private void flowText(String name, double cx, double base, double size, int first, int second, double see) {
        int plus = name.indexOf(" + ");
        if (plus < 0) { p.text(name, cx, base, size, Pen.BOLD, Pen.CENTER, first); return; }
        String a = name.substring(0, plus), b = name.substring(plus + 3);
        double wa = p.width(a, size, Pen.BOLD), wm = p.width("+", size, Pen.BOLD), gap = size * 0.28, all = wa + wm + p.width(b, size, Pen.BOLD) + 2 * gap, x = cx - all / 2;
        p.text(a, x, base, size, Pen.BOLD, Pen.LEFT, first);
        p.text("+", x + wa + gap, base, size, Pen.BOLD, Pen.LEFT, faint(DIM, see));
        p.text(b, x + wa + wm + 2 * gap, base, size, Pen.BOLD, Pen.LEFT, second);
    }

    static String degrees(double c) { return Double.isNaN(c) ? "On" : c < 17 ? "LO" : c > 27 ? "HI" : (Unit.us ? num(Unit.degrees(c), 0) : num(c, 1)) + "°"; }

    private double fit(String t, double size, double room) {
        while (size > 18 && p.width(t, size, Pen.REGULAR) > room) size--;
        return size;
    }

    /** to the nearest 10 km or 5 miles: it isn't better than that */
    static String about(double km) { return "" + (Unit.us ? Math.round(km / Unit.MILE / 5) * 5 : Math.round(km / 10) * 10); }

    /** the distance with its unit */
    static String far(double km, int places) { return num(Unit.dist(km), places) + " " + Unit.km(); }
    /** gas use as a number: L/100 km, or mpg without a decimal once it's in the hundreds */
    static String gas(double l100) { double v = Unit.gas(l100); return v >= 199 && Unit.us ? "199+" : num(v, v >= 100 && Unit.us ? 0 : 1); }
    static String electric(double kwh100) { return num(Unit.electric(kwh100), 1); }
    static String litres(double l, int places) { return num(Unit.volume(l), Unit.us && places == 0 ? 1 : places) + " " + Unit.l(); }

    static String ago(double s) { return s < 60 ? "just now" : Math.round(s / 60) + " min ago"; }

    /** the switchable one: gas first or electric first */
    private void bigCard(Trip t, double x, double y, double w, double h, String when) {
        card(x, y, w, h, 28);
        spot(x, y, w, h, SWITCH, 0);
        double g = t == null ? Double.NaN : t.gas(), e = t == null ? Double.NaN : t.electric();
        p.text((electric ? "Electric " : "Gas ") + when, x + 34, y + 58, 32, Pen.REGULAR, Pen.LEFT, DIM);
        // the switch
        double sw = 300, sx = x + w - sw - 28, sh = 62, sy = y + 24;
        p.box(sx, sy, sw, sh, sh / 2, th > 0 ? 0xb0000000 : BG);
        p.box(sx + (electric ? sw / 2 : 0) + 5, sy + 5, sw / 2 - 10, sh - 10, (sh - 10) / 2, electric ? colors[ELEC] : colors[GAS]);
        p.text("Gas", sx + sw / 4, sy + 41, 28, Pen.BOLD, Pen.CENTER, electric ? DIM : BG);
        p.text("Electric", sx + sw * 3 / 4, sy + 41, 28, Pen.BOLD, Pen.CENTER, electric ? BG : DIM);
        String v = electric ? electric(e) : gas(g);
        double size = Math.min(v.length() > 3 ? 126 : 150, h * 0.5), base = y + h - 44;
        p.text(v, x + 32, base, size, Pen.BOLD, Pen.LEFT, TEXT);
        double ux = x + 32 + p.width(v, size, Pen.BOLD) + 18;
        p.text(electric ? Unit.electric() : Unit.gas(), ux, base - 4, 36, Pen.REGULAR, Pen.LEFT, DIM);
        // the other numbers, at the right
        double rx = x + w - 34;
        pair(rx, base - 62, pct(t == null ? Double.NaN : t.evShare()), "with the engine off", colors[ELEC]);
        if (electric) pair(rx, base, gas(g), Unit.gas() + " gas", colors[GAS]);
        else pair(rx, base, electric(e), Unit.electric() + " electric", colors[ELEC]);
    }

    private void pair(double right, double base, String v, String what, int color) {
        p.text(what, right, base, 28, Pen.REGULAR, Pen.RIGHT, DIM);
        p.text(v, right - p.width(what, 28, Pen.REGULAR) - 14, base, 42, Pen.BOLD, Pen.RIGHT, color);
    }

    private void tile(double x, double y, double w, double h, String what, String v, String unit, int color) {
        card(x, y, w, h, 24);
        double m = y + h / 2;
        p.text(what, x + 22, m - 38, room(what, 26, Pen.REGULAR, w - 38), Pen.REGULAR, Pen.LEFT, DIM);
        p.text(v, x + 20, m + 24, room(v, 56, Pen.BOLD, w - 40), Pen.BOLD, Pen.LEFT, color);
        p.text(unit, x + 22, m + 60, room(unit, 24, Pen.REGULAR, w - 36), Pen.REGULAR, Pen.LEFT, DIM);
    }

    private void empty(String a, String b) {
        p.text(a, (1920 + LEFT) / 2.0, H / 2 - 10, 48, Pen.BOLD, Pen.CENTER, TEXT);
        p.text(b, (1920 + LEFT) / 2.0, H / 2 + 48, 32, Pen.REGULAR, Pen.CENTER, DIM);
    }

    /** where a page's cards start and what stays free under them: in the car, under its own bar, there's less height */
    private double head() { return H < 660 ? 102 : 112; }
    private double foot() { return H < 660 ? 14 : 30; }

    private void drive() {
        if (drives.isEmpty()) { empty("No drives yet", "Drives over " + (Unit.us ? "0.2 mi" : "300 m") + " show up here once the car is off."); return; }
        int last = drives.size() - 1, i = picked < 0 || picked > last ? last : picked;
        Trip t = drives.get(i);
        String title = i < last ? "Drive" : live ? "This drive" : "Last drive";
        double x = LEFT + 40, w = 1920 - x - 40;
        p.text(title, x, 74, 44, Pen.BOLD, Pen.LEFT, TEXT);
        double tx = x + p.width(title, 44, Pen.BOLD) + 26;
        String about = date(t, "EEE MMM d, h:mm a") + "  ·  " + far(t.km, 1) + "  ·  " + time(t.sec) + "  ·  " + dollars(money(t.fuel));
        if (!Double.isNaN(t.average())) about += "  ·  avg " + num(Unit.dist(t.average()), 0) + ", top " + num(Unit.dist(t.topSpeed()), 0) + " " + Unit.speed();
        p.text(about, tx, 72, fit(about, 32, 1920 - 262 - tx), Pen.REGULAR, Pen.LEFT, DIM);
        arrow(1920 - 40 - 190, 24, true, i > 0, SHOW, i - 1);
        arrow(1920 - 40 - 90, 24, false, i < last, SHOW, i + 1 == last ? -1 : i + 1);
        // score
        double top = head(), h = H - top - foot(), sw = 400;
        card(x, top, sw, h, 28);
        double s = t.score(heat), cx = x + sw / 2, r = Math.min(130, h / 2 - 110), cy = top + 44 + r;
        final int face = th == Theme.CUBE ? 0 : th; // a dial like the one on Live, but for Cube's
        final double all = r + 26, z = (r + 14) / Theme.R;
        if (face > 0) {
            p.layer("score" + Theme.name(face), 1, cx - all, cy - all, 2 * all, 2 * all, new Pen.Drawing() { @Override public void on(Pen q) { Theme.dial(new Shift(q, all, all, z), face, false); } });
            Theme.hands(new Shift(p, cx, cy, z), face, Double.isNaN(s) ? 0 : s / 100, Double.NaN, Double.NaN, scoreColor(s), scoreColor(s), 0, false);
        } else {
            p.arc(cx, cy, r, 26, 135, 270, groove());
            if (!Double.isNaN(s) && s > 0) p.arc(cx, cy, r, 26, 135, 270 * s / 100, scoreColor(s));
        }
        if (t.mostlyHeat(heat)) {
            int c = Theme.onDial(face, colors[WARM]);
            p.text("Mostly", cx, cy - 2, face > 0 ? 40 : 46, Pen.BOLD, Pen.CENTER, c);
            p.text("heat", cx, cy + (face > 0 ? 40 : 46), face > 0 ? 40 : 46, Pen.BOLD, Pen.CENTER, c);
        } else {
            p.text(num(s, 0), cx, cy + (face > 0 ? 24 : 32), face > 0 ? 80 : 96, Theme.stout(face), Pen.CENTER, face > 0 ? Theme.ink(face) : TEXT);
            p.text("Score", cx, cy + (face > 0 ? 58 : 74), face > 0 ? 25 : 28, Pen.REGULAR, Pen.CENTER, face > 0 ? Theme.SOFT[face] : DIM);
        }
        // the climate, under it
        double ly = top + h - 28, lx0 = x + 32, lx1 = x + sw - 32;
        boolean known = t.moveSec > 0;
        p.line(lx0, ly - 122, lx1, ly - 122, 2, groove());
        small(lx0, lx1, ly - 74, "Climate on", known ? time(t.climateSec) : "–", TEXT);
        small(lx0, lx1, ly - 36, "Set to, on average", t.tempSec < 30 ? "–" : degrees(t.tempSum / t.tempSec), TEXT);
        small(lx0, lx1, ly + 2, "Gas for heat", time(t.heatSec) + (t.heatFuel < 0.005 ? "" : ", " + dollars(money(t.heatFuel))), t.heatSec >= 30 ? colors[WARM] : TEXT);
        // numbers
        double x2 = x + sw + 20, w2 = w - sw - 20, bh = h * 0.46;
        bigCard(t, x2, top, w2, bh, "on this drive");
        same(t, i, x2 + w2 / 2 + 10, top + bh - 44);
        String tip = live && i == last ? null : tip(t, drives.subList(0, i)); // not while you're driving
        if (tip != null) {
            double tx0 = x2 + 400, room = w2 - 400 - 350;
            List<String> say = wrap(tip, 25, Pen.REGULAR, room - 24);
            p.box(tx0, top + 37, 10, 10, 5, th > 0 ? Theme.ACCENT[th] : BLUE);
            for (int k = 0; k < say.size() && k < 2; k++) p.text(say.get(k), tx0 + 24, top + 51 + k * 32, 25, Pen.REGULAR, Pen.LEFT, TEXT);
        }
        double y = top + bh + 20, h2 = h - bh - 20, half = (w2 - 20) / 2;
        // electric
        card(x2, y, half, h2, 28);
        double bx = x2 + 32, bw = half - 64, share = Double.isNaN(t.evShare()) ? 0 : t.evShare() / 100;
        p.text("Engine off", bx, y + 52, 28, Pen.REGULAR, Pen.LEFT, DIM);
        p.text("Engine on", bx + bw, y + 52, 28, Pen.REGULAR, Pen.RIGHT, DIM);
        p.box(bx, y + 70, bw, 26, 13, colors[GAS]);
        if (share > 0.02) { p.box(bx, y + 70, Math.max(26, bw * share), 26, 13, colors[ELEC]); if (share < 0.97) p.box(bx + Math.max(26, bw * share) - 4, y + 70, 8, 26, 0, th > 0 ? Theme.middle(th) : CARD); }
        double rows = (h2 - 106) / 4, ry = y + 106 + rows / 2 + 6;
        row(bx, ry, bw, "Electric distance", far(t.evKm, 1), colors[ELEC]);
        row(bx, ry + rows, bw, "Longest without the engine", far(t.longestEv, 1), colors[ELEC]);
        row(bx, ry + rows * 2, bw, "Recovered slowing down", pct(t.recovered) + ", " + wh(t.recoveredKwh()), colors[RECOVER]);
        if (!Double.isNaN(t.braking())) row(bx, ry + rows * 3, bw, "Braking the motor could catch", pct(t.braking()), t.braking() >= 85 ? colors[RECOVER] : ORANGE);
        else row(bx, ry + rows * 3, bw, "Same, engine charging too", t.shared == 0 && t.recovered > 0 && t.moveSec == 0 ? "–" : pct(t.shared), colors[RECOVER]);
        // why
        double x3 = x2 + half + 20;
        card(x3, y, half, h2, 28);
        p.text("Why the engine came on", x3 + 32, y + 52, 28, Pen.REGULAR, Pen.LEFT, DIM);
        p.text(t.startCount() + (t.startCount() == 1 ? " time" : " times"), x3 + half - 32, y + 52, 28, Pen.BOLD, Pen.RIGHT, TEXT);
        double rh = (h2 - 76) / 4;
        int most = 1;
        for (int n : t.starts) most = Math.max(most, n);
        for (int k = 0; k < 4; k++) {
            double by = y + 66 + rh * k + rh / 2, lx = x3 + 32 + 230, lw = half - 64 - 230 - 56;
            p.text(Trip.CAUSES[k], x3 + 32, by + 10, 27, Pen.REGULAR, Pen.LEFT, t.starts[k] == 0 ? FAINT : TEXT);
            p.box(lx, by - 8, lw, 16, 8, groove());
            if (t.starts[k] > 0) p.box(lx, by - 8, Math.max(16, lw * t.starts[k] / most), 16, 8, causeColor(k));
            p.text("" + t.starts[k], x3 + half - 32, by + 11, 30, Pen.BOLD, Pen.RIGHT, t.starts[k] == 0 ? FAINT : TEXT);
        }
    }

    /** how it did against the other times on the same way */
    private String tip(Trip t, List<Trip> before) {
        if (places && t.km >= 2 && !Double.isNaN(t.gas())) {
            double best = Double.NaN;
            for (Trip o : before) if (Trip.sameWay(t, o) && !(o.gas() >= best)) best = o.gas();
            double less = Double.isNaN(best) ? 0 : (best - t.gas()) / 100 * t.km;
            if (Math.round(less * price) >= 1) return "Your best run on this trip yet: " + (less * price < 99.5 ? Math.round(less * price) + "¢" : dollars(less * price / 100)) + " less gas than the one before.";
        }
        return heatTip(t, before);
    }
    private String heatTip(Trip t, List<Trip> before) { return Tip.of(t, before, heat, dollars(money(t.heatFuel))); }

    private List<String> wrap(String s, double size, int weight, double room) {
        List<String> out = new ArrayList<String>();
        String line = "";
        for (String word : s.split(" ")) {
            String more = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && p.width(more, size, weight) > room) { out.add(line); line = word; } else line = more;
        }
        out.add(line);
        return out;
    }

    private void same(Trip t, int at, double cx, double base) {
        if (!places || t.lat0 == 0) return;
        int n = 0, better = 0;
        double best = Double.NaN;
        for (int i = 0; i < drives.size(); i++) {
            Trip o = drives.get(i);
            if (i == at || !Trip.sameWay(t, o) || Double.isNaN(main(o, electric))) continue;
            n++;
            if (Double.isNaN(best) || main(o, electric) < best) best = main(o, electric);
            if (main(o, electric) < main(t, electric)) better++;
        }
        if (n == 0) return;
        String[] places = { "Your best", "2nd best", "3rd best" };
        p.text(better < 3 ? places[better] : (better + 1) + "th", cx, base - 62, 36, Pen.BOLD, Pen.CENTER, better == 0 ? GREEN : TEXT);
        p.text("of " + (n + 1) + " same trips", cx, base - 26, 26, Pen.REGULAR, Pen.CENTER, DIM);
        p.text("best other " + num(best, 1), cx, base + 8, 26, Pen.REGULAR, Pen.CENTER, DIM);
    }

    private void small(double left, double right, double base, String what, String v, int color) {
        p.text(what, left, base, 26, Pen.REGULAR, Pen.LEFT, DIM);
        p.text(v, right, base, 28, Pen.BOLD, Pen.RIGHT, color);
    }

    private void row(double x, double base, double w, String what, String v, int color) {
        p.text(what, x, base, 27, Pen.REGULAR, Pen.LEFT, TEXT);
        p.text(v, x + w, base, 30, Pen.BOLD, Pen.RIGHT, color);
    }

    private void arrow(double x, double y, boolean left, boolean on, int what, int arg) {
        card(x, y, 90, 70, 20);
        double cx = x + 45, cy = y + 35, d = left ? 1 : -1;
        int c = on ? TEXT : LINE;
        p.line(cx + 8 * d, cy - 15, cx - 8 * d, cy, 6, c);
        p.line(cx - 8 * d, cy, cx + 8 * d, cy + 15, 6, c);
        if (on) spot(x - 5, y - 24, 100, 104, what, arg);
    }

    /** the drives in [from, to) as one */
    static Trip sum(List<Trip> all, long from, long to) {
        Trip s = new Trip();
        for (Trip t : all) if (t.start >= from && t.start < to) s = Trip.join(s, t);
        return s;
    }

    private void history() {
        if (drives.isEmpty()) { empty("No history yet", "Every drive over " + (Unit.us ? "0.2 mi" : "300 m") + " is kept, up to 1000 of them."); return; }
        double x = LEFT + 40, w = 1920 - x - 40;
        p.text("History", x, 74, 44, Pen.BOLD, Pen.LEFT, TEXT);
        choice(x + 180, 59, 480, new String[] { "Drives", "Records", "Months" }, tab, HTAB, accent());
        if (tab == 1) { records(x, w); return; }
        if (tab == 2) { monthPage(x, w); return; }
        double ex = x + 690;
        card(ex, 28, 230, 62, 31);
        p.text("Save to USB", ex + 115, 69, 28, Pen.BOLD, Pen.CENTER, TEXT);
        spot(ex - 10, 0, 250, 108, SAVE, 0);
        p.text(saying, ex + 254, 69, fit(saying, 28, 280), Pen.REGULAR, Pen.LEFT, saying.startsWith("Saved") ? GREEN : AMBER);
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(today);
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DAY_OF_MONTH, -((c.get(Calendar.DAY_OF_WEEK) + 5) % 7)); // back to Monday
        long week = c.getTimeInMillis();
        c.add(Calendar.DAY_OF_MONTH, -7);
        Trip a = sum(drives, week, Long.MAX_VALUE), b = sum(drives, c.getTimeInMillis(), week);
        double top = head(), h = H - top - foot(), sw = 500, ch = (h - 40) / 3;
        weekCard(x, top, sw, ch, "This week", a);
        weekCard(x, top + ch + 20, sw, ch, "Last week", b);
        int best = -1;
        for (int i = 0; i < drives.size(); i++) {
            Trip t = drives.get(i);
            if (t.km >= (Unit.us ? 2 * Unit.MILE : 3) && !Double.isNaN(main(t, electric)) && (best < 0 || main(t, electric) < main(drives.get(best), electric))) best = i;
        }
        double y = top + 2 * (ch + 20);
        card(x, y, sw, ch, 28);
        p.text("Best drive over " + (Unit.us ? "2 mi" : "3 km"), x + 30, y + ch / 2 - 30, 28, Pen.REGULAR, Pen.LEFT, DIM);
        if (best >= 0) {
            Trip t = drives.get(best);
            figure(x + 30, y + ch / 2 + 32, t);
            p.text(date(t, "MMM d") + ", " + far(t.km, 1), x + 30, y + ch / 2 + 70, 26, Pen.REGULAR, Pen.LEFT, DIM);
            spot(x, y, sw, ch, PICK, best);
        } else p.text("None yet", x + 30, y + ch / 2 + 28, 44, Pen.BOLD, Pen.LEFT, FAINT);
        // bars
        int pages = (drives.size() - 1) / PER_PAGE;
        back = Math.max(0, Math.min(back, pages));
        int to = drives.size() - back * PER_PAGE, from = Math.max(0, to - PER_PAGE);
        double x2 = x + sw + 20, w2 = w - sw - 20;
        card(x2, top, w2, h, 28);
        double s2 = 300, sx = x2 + w2 - s2, sy = 28, sh = 62;
        arrow(sx - 210, 24, true, back < pages, OLDER, 0);
        arrow(sx - 110, 24, false, back > 0, NEWER, 0);
        card(sx, sy, s2, sh, sh / 2);
        p.box(sx + (electric ? s2 / 2 : 0) + 5, sy + 5, s2 / 2 - 10, sh - 10, (sh - 10) / 2, electric ? colors[ELEC] : colors[GAS]);
        p.text("Gas", sx + s2 / 4, sy + 41, 28, Pen.BOLD, Pen.CENTER, electric ? DIM : BG);
        p.text("Electric", sx + s2 * 3 / 4, sy + 41, 28, Pen.BOLD, Pen.CENTER, electric ? BG : DIM);
        spot(sx, 0, s2, 105, SWITCH, 0);
        double cs = 290;
        choice(x2 + w2 - cs - 20, top + 48, cs, new String[] { "Drives", "Modes" }, chart, CHART, th > 0 && th != Theme.ORIGINAL ? accent() : BLUE);
        if (chart == 1) { modes(x2, top, w2, h); return; }
        p.text((electric ? "Electric, " + Unit.electric() : "Gas, " + Unit.gas()) + (Unit.us && !electric ? "  ·  higher is better" : "  ·  lower is better"), x2 + 34, top + 54, 30, Pen.REGULAR, Pen.LEFT, DIM);
        double most = electric ? Unit.electric(12) : Unit.us ? 60 : 6;
        for (int i = from; i < to; i++) if (!Double.isNaN(bar(drives.get(i)))) most = Math.max(most, bar(drives.get(i)));
        double by = top + h - 86, room = by - top - 130, slot = (w2 - 60) / PER_PAGE, bw = Math.min(64, slot - 22);
        p.line(x2 + 30, by, x2 + w2 - 30, by, 2, groove());
        for (int i = from; i < to; i++) {
            Trip t = drives.get(i);
            double v = bar(t), mx = x2 + 30 + slot * (i - from) + slot / 2;
            double bh = Double.isNaN(v) ? 8 : Math.max(8, room * v / most);
            p.box(mx - bw / 2, by - bh, bw, bh, 10, Double.isNaN(v) ? LINE : electric ? colors[ELEC] : colors[GAS]);
            p.text(electric ? electric(t.electric()) : gas(t.gas()), mx, by - bh - 14, 28, Pen.BOLD, Pen.CENTER, Double.isNaN(v) ? FAINT : TEXT);
            p.text(live && i == drives.size() - 1 ? "Now" : t.start == 0 ? "–" : date(t, "MMM d"), mx, by + 36, 23, Pen.REGULAR, Pen.CENTER, TEXT);
            p.text(far(t.km, Unit.dist(t.km) < 100 ? 1 : 0), mx, by + 66, 22, Pen.REGULAR, Pen.CENTER, DIM);
            spot(mx - slot / 2, top + 70, slot, h - 70, PICK, i);
        }
    }

    /** a drive's bar; a drive with next to no gas would push all others down in mpg, so there it stops at 120 */
    private double bar(Trip t) { return electric ? Unit.electric(t.electric()) : Unit.us ? Math.min(120, Unit.gas(t.gas())) : t.gas(); }

    private void figure(double x, double base, Trip t) {
        String v = electric ? electric(t.electric()) : gas(t.gas());
        p.text(v, x, base, 56, Pen.BOLD, Pen.LEFT, TEXT);
        p.text(electric ? Unit.electric() : Unit.gas(), x + p.width(v, 56, Pen.BOLD) + 12, base - 2, 28, Pen.REGULAR, Pen.LEFT, DIM);
    }

    private void weekCard(double x, double y, double w, double h, String name, Trip t) {
        card(x, y, w, h, 28);
        p.text(name, x + 30, y + h / 2 - 30, 28, Pen.REGULAR, Pen.LEFT, DIM);
        if (t.km < 0.1) { p.text("No drives", x + 30, y + h / 2 + 28, 44, Pen.BOLD, Pen.LEFT, FAINT); return; }
        figure(x + 30, y + h / 2 + 32, t);
        p.text(far(t.km, 0) + ", " + pct(t.evShare()) + " with the engine off", x + 30, y + h / 2 + 70, 26, Pen.REGULAR, Pen.LEFT, DIM);
    }

    private long daysAgo(int days) { return today - days * 86400000L; }

    /** what the car's own range is, typed over the page */
    private void dashboard() {
        p.box(-side, 0, 1920 + 2 * side, H, 0, 0xb3000000);
        spot(-side, 0, 1920 + 2 * side, H, DASH, 2);
        double w = 1180, h = 430, x = (1920 - w) / 2, y = (H - h) / 2, m = 960;
        if (th > 0) card(x, y, w, h, 34); else p.box(x, y, w, h, 34, 0xff1a212c);
        spot(x, y, w, h, DASH_BY, 0);
        p.text("What range does your dash say?", m, y + 66, 40, Pen.BOLD, Pen.CENTER, TEXT);
        p.text("Right now, on the instrument screen or in the Hyundai app", m, y + 108, 27, Pen.REGULAR, Pen.CENTER, DIM);
        int[] by = { -50, -10, -1, 1, 10, 50 };
        for (int i = 0; i < 6; i++) {
            double bx = i < 3 ? x + 40 + i * 126 : x + w - 40 - 112 - (5 - i) * 126;
            p.box(bx, y + 158, 112, 104, 26, well());
            p.text((by[i] > 0 ? "+" : "–") + Math.abs(by[i]), bx + 56, y + 224, 38, Pen.BOLD, Pen.CENTER, TEXT);
            spot(bx - 6, y + 146, 124, 128, DASH_BY, by[i]);
        }
        p.text(num(dash, 0), m, y + 230, 92, Pen.BOLD, Pen.CENTER, TEXT);
        p.text(Unit.km(), m, y + 270, 30, Pen.REGULAR, Pen.CENTER, DIM);
        boolean some = !seen.isEmpty();
        String[] names = some ? new String[] { "Stop matching", "Cancel", "Save" } : new String[] { "Cancel", "Save" };
        int[] does = some ? new int[] { 3, 2, 1 } : new int[] { 2, 1 };
        double one = (w - 80 - 20 * (names.length - 1)) / names.length;
        for (int i = 0; i < names.length; i++) {
            double bx = x + 40 + i * (one + 20);
            p.box(bx, y + h - 118, one, 78, 26, does[i] == 1 ? accent() : well());
            p.text(names[i], bx + one / 2, y + h - 68, 32, Pen.BOLD, Pen.CENTER, does[i] == 1 ? BG : does[i] == 3 ? ORANGE : TEXT);
            spot(bx - 8, y + h - 128, one + 16, 98, DASH, does[i]);
        }
    }

    /** what each drive mode really uses, over every drive that knows its mode */
    private void modes(double x, double top, double w, double h) {
        p.text(electric ? "Engine off in each drive mode, %" : "Gas in each drive mode, " + Unit.gas(), x + 34, top + 54, 30, Pen.REGULAR, Pen.LEFT, DIM);
        String[] names = modeNames();
        final int n = names.length;
        double[][] m = new double[n][3];
        for (Trip t : drives) for (Map.Entry<Integer, double[]> e : t.modes.entrySet()) {
            int is = Wheel.mode(e.getKey(), taught);
            if (is > 0 && is < 4) for (int k = 0; k < 3; k++) m[row(is)][k] += e.getValue()[k];
        }
        double[] v = new double[n];
        double most = electric ? 100 : Unit.us ? 60 : 6, by = top + h - 132, room = by - top - 150, slot = (w - 60) / n, bw = 150;
        int low = -1, high = -1;
        for (int i = 0; i < n; i++) {
            v[i] = m[i][0] < 5 ? Double.NaN : electric ? Math.min(100, m[i][2] / m[i][0] * 100) : Unit.gas(m[i][1] / m[i][0] * 100);
            if (!Double.isNaN(v[i])) most = Math.max(most, v[i]);
            if (m[i][0] < 20) continue;
            if (low < 0 || m[i][1] / m[i][0] < m[low][1] / m[low][0]) low = i;
            if (high < 0 || m[i][1] / m[i][0] > m[high][1] / m[high][0]) high = i;
        }
        p.line(x + 30, by, x + w - 30, by, 2, groove());
        for (int i = 0; i < n; i++) {
            double mx = x + 30 + slot * (i + 0.5), bh = Double.isNaN(v[i]) ? 8 : Math.max(8, room * v[i] / most);
            p.box(mx - bw / 2, by - bh, bw, bh, 14, Double.isNaN(v[i]) ? LINE : electric ? colors[ELEC] : colors[GAS]);
            p.text(Double.isNaN(v[i]) ? "–" : num(v[i], electric || Unit.us ? 0 : 1) + (electric ? "%" : ""), mx, by - bh - 16, 44, Pen.BOLD, Pen.CENTER, Double.isNaN(v[i]) ? FAINT : TEXT);
            p.text(names[i], mx, by + 38, 30, Pen.BOLD, Pen.CENTER, TEXT);
            p.text(m[i][0] < 5 ? "needs " + far(5, 0) : "over " + far(m[i][0], 0), mx, by + 68, 24, Pen.REGULAR, Pen.CENTER, DIM);
        }
        double less = low < 0 || low == high ? 0 : m[high][1] / m[high][0] * 100 - m[low][1] / m[low][0] * 100;
        String say = low < 0 || low == high ? "Drive " + far(20, 0) + " in two modes to compare them" : less < 0.15 ? "No real difference so far" :
                Unit.us ? names[low] + " uses " + Math.round(less / (m[high][1] / m[high][0] * 100) * 100) + "% less gas than " + names[high] + " so far" : names[low] + " uses " + num(less, 1) + " L/100 km less than " + names[high] + " so far";
        p.text(say, x + w / 2, top + h - 26, 27, Pen.BOLD, Pen.CENTER, TEXT);
    }

    private void service() {
        double x = LEFT + 40, w = 1920 - x - 40, top = head(), gap = 14, h = (H - top - foot() - 3 * gap) / 4, odo = odo();
        p.text("Service", x, 74, 44, Pen.BOLD, Pen.LEFT, TEXT);
        p.text(odo < 0 ? "Works after your next drive" : "Your owner's manual says how often", 1880, 72, 28, Pen.REGULAR, Pen.RIGHT, DIM);
        long now = System.currentTimeMillis();
        for (int i = 0; i < 4; i++) {
            double y = top + i * (h + gap), cy = y + h / 2, l = x + 32, bw = 700;
            boolean on = service.on(i) && odo >= 0, due = on && service.due(i, odo, now), sure = did == i && now - didAt >= 0 && now - didAt < 6000;
            card(x, y, w, h, 26);
            p.text(Service.NAMES[i], l, cy - 14, 34, Pen.BOLD, Pen.LEFT, TEXT);
            if (on) {
                double left = service.left(i, odo), part = Math.max(0, Math.min(1, left / service.every[i]));
                String by = service.by(i) == 0 ? "" : " or by " + new SimpleDateFormat("MMM yyyy", Locale.US).format(new Date(service.by(i)));
                p.text(due ? "Due now" : far(left, 0) + " left" + by, l + bw, cy - 14, 28, Pen.BOLD, Pen.RIGHT, due ? AMBER : TEXT);
                p.box(l, cy, bw, 12, 6, groove());
                if (part > 0.02) p.box(l, cy, Math.max(12, bw * part), 12, 6, due || left < 500 ? AMBER : GREEN);
                double[] run = service.since(i, drives);
                String s = i != 0 && i != 3 ? "" : run[1] < 1 ? "" : "The engine really ran for " + far(run[0], 0) + " of the last " + far(run[1], 0);
                p.text(s, l, cy + 42, 24, Pen.REGULAR, Pen.LEFT, DIM);
            } else p.text(odo < 0 && service.on(i) ? "Waiting for the odometer" : "Off", l, cy + 28, 26, Pen.REGULAR, Pen.LEFT, DIM);
            double bh = Math.min(74, h - 30), r = x + w - 24, by = cy - bh / 2;
            if (on) {
                p.box(r - 180, by, 180, bh, 24, sure ? AMBER : well());
                p.text(sure ? "Sure?" : "Done", r - 90, cy + 10, 29, Pen.BOLD, Pen.CENTER, sure ? BG : TEXT);
                spot(r - 190, y, 210, h, DONE, i);
                for (int k = 0; k < 2; k++) {
                    double bx = r - 390 + k * 98;
                    p.box(bx, by, 88, bh, 24, well());
                    p.line(bx + 31, cy, bx + 57, cy, 6, TEXT);
                    if (k == 1) p.line(bx + 44, cy - 13, bx + 44, cy + 13, 6, TEXT);
                    spot(bx - 5, y, 98, h, SHIFT, i * 2 + k);
                }
            }
            double ew = 280, ex = on ? r - 390 - 20 - ew : r - ew;
            p.box(ex, by, ew, bh, 24, well());
            p.text(service.on(i) ? "Every " + far(service.every[i], 0) : "Turn on", ex + ew / 2, cy + 10, 28, Pen.BOLD, Pen.CENTER, odo < 0 ? FAINT : service.on(i) ? TEXT : th > 0 ? 0xffffffff : BLUE);
            if (odo >= 0) spot(ex - 8, y, ew + 16, h, EVERY, i);
        }
    }

    private void car() {
        double x = LEFT + 40, w = 1920 - x - 40, top = head(), h = H - top - foot(), gap = 20, cw = (w - 2 * gap) / 3, in = 32;
        p.text("Car", x, 74, 44, Pen.BOLD, Pen.LEFT, TEXT);
        p.text("Money at " + dollars(money(Unit.us ? Unit.GALLON : 1)) + " a " + Unit.litre() + ", change it in Settings", 1880, 72, 28, Pen.REGULAR, Pen.RIGHT, DIM);
        Costs c = costs();
        // the tank
        card(x, top, cw, h, 28);
        double l = x + in, rr = x + cw - in, y = top;
        boolean known = c.level >= 0;
        p.text("Range left", l, y + 52, 30, Pen.REGULAR, Pen.LEFT, DIM);
        if (known) {
            p.box(rr - 214, y + 20, 214, 52, 26, well());
            p.text("Match my dash", rr - 107, y + 55, 25, Pen.BOLD, Pen.CENTER, TEXT);
            spot(rr - 230, y, 250, 92, DASH, 0);
        }
        String km = known ? left() : "–";
        p.text(km, l, y + 142, 92, Pen.BOLD, Pen.LEFT, TEXT);
        p.text(Unit.km(), l + p.width(km, 92, Pen.BOLD) + 14, y + 140, 34, Pen.REGULAR, Pen.LEFT, DIM);
        double part = known ? Math.max(0, Math.min(1, c.level / c.full)) : 0;
        p.box(l, y + 168, cw - 2 * in, 22, 11, groove());
        if (part > 0.02) p.box(l, y + 168, Math.max(22, (cw - 2 * in) * part), 22, 11, part < 0.12 ? 0xffff5d6c : colors[GAS]);
        p.text(known ? "About " + litres(c.litres(), 0) + " left" + (!seen.isEmpty() ? ", matched to your dash" : fullAt > 0 ? "" : ", a guess until you fill up") : "Shows after your next drive starts", l, y + 226, 26, Pen.REGULAR, Pen.LEFT, DIM);
        double fy = y + 252, fh = 64;
        double undo = fullAt > 0 ? 130 : 0, fw = cw - 2 * in - undo - (undo > 0 ? 10 : 0);
        boolean ask = asking();
        p.box(l, fy, fw, fh, 20, ask ? AMBER : well());
        p.text(ask ? "Sure? Tap again" : undo > 0 ? "Full right now" : "The tank is full right now", l + fw / 2, fy + 42, 28, Pen.BOLD, Pen.CENTER, ask ? BG : known ? TEXT : FAINT);
        if (known) spot(l, fy - 8, fw, fh + 16, FULL, 0);
        if (undo > 0) {
            p.box(rr - undo, fy, undo, fh, 20, well());
            p.text("Undo", rr - undo / 2, fy + 42, 28, Pen.BOLD, Pen.CENTER, ORANGE);
            spot(rr - undo - 4, fy - 8, undo + 8, fh + 16, UNFULL, 0);
        }
        double ly = fy + fh + 46, step = Math.min(44, (top + h - 24 - ly) / 3);
        if (c.fills.isEmpty()) {
            small(l, rr, ly, "Since the last fill-up", far(c.kmSince, 0), TEXT);
            small(l, rr, ly + step, "Your recent use", gas(c.recent) + " " + Unit.gasShort(), TEXT);
        } else {
            Costs.Fill f = c.fills.get(c.fills.size() - 1);
            double litres = f.litres > 0 ? f.litres : c.guess(f);
            p.text("Filled " + new SimpleDateFormat("MMM d", Locale.US).format(new Date(f.when)) + ", you pumped", l, ly, 26, Pen.REGULAR, Pen.LEFT, DIM);
            double sy = ly + 46;
            stepper(l, sy, cw - 2 * in, (f.litres > 0 ? "" : "~") + litres(litres, 1), PUMP, -1, 1, -10, 10);
            if (f.litres > 0) spot(l + 150, sy - 44, cw - 2 * in - 300, 88, UNPUMP, 0); // tap the number to go back to the gauge's guess
            small(l, rr, sy + 76, "Since then", far(c.kmSince, 0) + ", " + litres(c.fuelSince * c.factor, 1), TEXT);
            if (sy + 114 < top + h - 10) small(l, rr, sy + 112, "Gas correction", c.factor == 1 ? "none yet" : (c.factor > 1 ? "+" : "") + num((c.factor - 1) * 100, 0) + "%", TEXT);
        }
        // the money
        double mx = x + cw + gap;
        card(mx, top, cw, h, 28);
        l = mx + in; rr = mx + cw - in;
        Trip week = sum(drives, daysAgo(7), Long.MAX_VALUE), month = sum(drives, daysAgo(30), Long.MAX_VALUE), all = sum(drives, 0, Long.MAX_VALUE);
        p.text("Gas, last 30 days", l, y + 52, 30, Pen.REGULAR, Pen.LEFT, DIM);
        p.text(dollars(money(month.fuel)), l, y + 142, 92, Pen.BOLD, Pen.LEFT, TEXT);
        double my = y + 200, ms = Math.min(46, (h - 220) / 7);
        small(l, rr, my, "Last 7 days", dollars(money(week.fuel)), TEXT);
        small(l, rr, my + ms, "Everything recorded", dollars(money(all.fuel)) + ", " + far(all.km, 0), TEXT);
        p.line(l, my + ms * 1.55, rr, my + ms * 1.55, 2, groove());
        double saved = money(month.km * compare / 1000.0 - month.fuel), savedAll = money(all.km * compare / 1000.0 - all.fuel);
        small(l, rr, my + ms * 2.5, "Saved in 30 days", signed(saved), saved >= 0 ? GREEN : ORANGE);
        small(l, rr, my + ms * 3.5, "Saved in all", signed(savedAll), savedAll >= 0 ? GREEN : ORANGE);
        p.text("against a car using " + (Unit.us ? num(Unit.gas(compare / 10), 0) : num(compare / 10, 1)) + " " + Unit.gas(), l, my + ms * 4.35, 23, Pen.REGULAR, Pen.LEFT, DIM);
        small(l, rr, my + ms * 5.6, "Heat, 30 days", dollars(money(month.heatFuel)) + ", " + litres(month.heatFuel, 1), colors[WARM]);
        small(l, rr, my + ms * 6.6, "Engine ran for heat", time(month.heatSec), colors[WARM]);
        // the 12 V battery
        double bx = mx + cw + gap;
        card(bx, top, cw, h, 28);
        l = bx + in; rr = bx + cw - in;
        List<Trip> had = new ArrayList<Trip>();
        for (Trip t : drives) if (t.v12 > 0) had.add(t);
        p.text("12 V battery at start", l, y + 52, 30, Pen.REGULAR, Pen.LEFT, DIM);
        if (had.isEmpty()) {
            p.text("–", l, y + 142, 92, Pen.BOLD, Pen.LEFT, TEXT);
            p.text("Recorded from your next drive on", l, y + 226, 26, Pen.REGULAR, Pen.LEFT, DIM);
        } else {
            String[] say = battery(had);
            double v = had.get(had.size() - 1).v12;
            int vc = say[0].equals("Good") ? GREEN : say[0].equals("Dropping") ? AMBER : ORANGE;
            p.text(pct(v), l, y + 142, 92, Pen.BOLD, Pen.LEFT, TEXT);
            p.text(say[0], rr, y + 138, 38, Pen.BOLD, Pen.RIGHT, vc);
            p.text(say[1], l, y + 186, 25, Pen.REGULAR, Pen.LEFT, DIM);
            int n = Math.min(14, had.size());
            double by = top + h - 120, room = by - (y + 220), one = (cw - 2 * in) / 14;
            for (int i = 0; i < n; i++) {
                double q = had.get(had.size() - n + i).v12, bh = Math.max(6, room * q / 100);
                p.box(l + one * i + 3, by - bh, one - 6, bh, 5, q < 60 ? ORANGE : q < 75 ? AMBER : GREEN);
            }
            p.line(l, by + 8, rr, by + 8, 2, groove());
        }
        Trip before = sum(drives, daysAgo(60), daysAgo(30));
        p.text("Hybrid battery, " + Unit.electric() + " electric", l, top + h - 66, 24, Pen.REGULAR, Pen.LEFT, DIM);
        small(l, rr, top + h - 28, electric(month.electric()) + " this month", before.evKm < 5 ? "no month before yet" : electric(before.electric()) + " before", TEXT);
    }

    static String signed(double v) { return v < 0 ? "-" + dollars(-v) : dollars(v); }

    /** a word and a line about the 12 V battery. It's a trend, not a test */
    static String[] battery(List<Trip> had) {
        int n = had.size();
        double last = 0, first = 0;
        int k = Math.min(3, n), older = Math.min(10, n - k);
        for (int i = n - k; i < n; i++) last += had.get(i).v12 / k;
        for (int i = n - k - older; i < n - k; i++) first += had.get(i).v12 / Math.max(1, older);
        if (last < 60) return new String[] { "Low", "Low at your last starts. Worth a test." };
        if (older >= 5 && first - last >= 12) return new String[] { "Dropping", "Down from about " + pct(first) + ". Keep an eye on it." };
        return new String[] { last < 75 ? "Fair" : "Good", n < 5 ? "Too few starts for a trend yet" : "Your last " + Math.min(14, n) + " starts" };
    }

    /** value in the middle, a small and a big step on both sides */
    private void stepper(double x, double cy, double w, String v, int what, int down, int up, int down2, int up2) {
        int[] by = { down2, down, up, up2 };
        double[] at = { x, x + 78, x + w - 146, x + w - 68 };
        for (int i = 0; i < 4; i++) {
            p.box(at[i], cy - 30, 68, 60, 18, well());
            double c = at[i] + 34;
            boolean big = i == 0 || i == 3;
            if (big) p.text(i == 0 ? "––" : "++", c, cy + 11, 32, Pen.BOLD, Pen.CENTER, TEXT);
            else { p.line(c - 11, cy, c + 11, cy, 5, TEXT); if (i == 2) p.line(c, cy - 11, c, cy + 11, 5, TEXT); }
            spot(at[i] - 4, cy - 44, 76, 88, what, by[i]);
        }
        p.text(v, x + w / 2, cy + 12, 34, Pen.BOLD, Pen.CENTER, TEXT);
    }

    private void settings() {
        if (choosing) { deckPage(); return; }
        double x = LEFT + 40, w = 1920 - x - 40, top = 112, gap = 14, h = (H - top - 30 - 4 * gap) / 5, cx = x + w - 510;
        if (demo) { p.text(DEMO_NAME, x, 74, 44, Pen.BOLD, Pen.LEFT, TEXT); p.text(DEMO_ABOUT, x + p.width(DEMO_NAME, 44, Pen.BOLD) + 30, 72, 26, Pen.REGULAR, Pen.LEFT, DIM); demoPage(x, top, w, H - top - 30); button(1880 - 210, 59, 210, "Got it", DEMO, 0); return; }
        if (workshop) { p.text("Your own theme", x, 74, 44, Pen.BOLD, Pen.LEFT, TEXT); p.text("Pick two colours, then the parts. The gauge's colours are under Colours", x + 360, 72, 26, Pen.REGULAR, Pen.LEFT, DIM); workshop(x, w, top); return; }
        p.text("Settings", x, 74, 44, Pen.BOLD, Pen.LEFT, TEXT);
        choice(x + 210, 59, 1200, new String[] { "General", "Live", "Extras", "Theme", "Overlay", "Lights", "Money", "Presets" }, part, PART, accent());
        if (part == 3) { themePage(x, w, top); return; }
        if (part == 4) { ringPage(x, w, top); return; }
        if (part == 1) { livePage(x, w, top); return; }
        if (part == 7) { wardrobe(x, w, top); return; }
        p.text("Hybrid Coach " + VERSION, 1880, 69, 28, Pen.REGULAR, Pen.RIGHT, DIM);
        double y = top;
        String[] onOff = { "Off", "On" };
        if (part == 0) {
            setting(x, y, w, h, "Units", Unit.us ? "Miles, mpg, gallons and Fahrenheit" : "Kilometres, L/100 km, litres and Celsius");
            choice(cx, y + h / 2, 480, new String[] { "Metric", "US" }, Unit.us ? 1 : 0, UNITS, accent());
            y += h + gap;
            int at = 0;
            for (int i = 0; i < MERGES.length; i++) if (MERGES[i] <= merge) at = i;
            double cy = y + h / 2;
            setting(x, y, w, h, "Merge drives within", merge == 0 ? "Every stop with the car off starts a new drive" : "A stop this short stays the same drive. Change it any time, old drives regroup too");
            double bx = x + w - 400;
            step(bx, cy, false, at > 0, at > 0 ? MERGES[at - 1] : 0);
            p.text(merge == 0 ? "Off" : merge + " min", bx + 187, cy + 14, 40, Pen.BOLD, Pen.CENTER, TEXT);
            step(bx + 284, cy, true, at < MERGES.length - 1, at < MERGES.length - 1 ? MERGES[at + 1] : 0);
            y += h + gap;
            setting(x, y, w, h, "Heat in the score", heat == Trip.IGNORE ? "Gas burnt for heat is left out" : heat == Trip.HALF ? "Half of it counts, because the engine also charges the battery then" : "All gas counts, whatever it was for");
            choice(cx, y + h / 2, 480, new String[] { "Ignore", "Half", "All" }, heat, HEAT, accent());
            y += h + gap;
            setting(x, y, w, h, "Bold text", "Every word in bold, on every page. The overlay always is");
            choice(cx, y + h / 2, 480, onOff, strong ? 1 : 0, STRONG, accent());
            y += h + gap;
            setting(x, y, w, h, "First-time setup", "The questions a new owner gets. Yours stay as they are until you change one");
            button(x + w - 270, y + h / 2, 240, "Start", SETUP, 1);
        } else if (part == 2) {
            extras(x, w, y, h, gap);
        } else if (part == 5) {
            lightsPage(x, w, top, 86, 12);
        } else {
            setting(x, y, w, h, "Gas price", "A " + Unit.litre() + ". For every cost in the app, old drives too");
            stepper(cx, y + h / 2, 480, dollars(money(Unit.us ? Unit.GALLON : 1)), PRICE, -1, 1, -10, 10);
            y += h + gap;
            setting(x, y, w, h, "Compare with", "What the other car burns" + (Unit.us ? ", in mpg" : ". A gas Elantra Luxury is rated 6.9 L/100 km"));
            stepper(cx, y + h / 2, 480, Unit.us ? num(Unit.gas(compare / 10), 0) : num(compare / 10, 1), COMPARE, -1, 1, -10, 10);
            y += h + gap;
            setting(x, y, w, h, "Tank size", "The Elantra Hybrid holds " + (Unit.us ? "11.1 gal" : "42 L"));
            stepper(cx, y + h / 2, 480, litres(tank / 10, 0), TANK, -10, 10, -50, 50);
        }
    }

    private void extras(double x, double w, double y, double h, double gap) {
        double cx = x + w - 510;
        String[] onOff = { "Off", "On" };
        if (setup <= 0) { // that has a page of its own the first time
            setting(x, y, w, h, "Overlay", reverseSeen ? "A small gauge over CarPlay or Android Auto. Hides in reverse and for the camera. Style it in the Overlay tab" : "In Park and over " + (Unit.us ? "6 mph" : "10 km/h") + ". Go into reverse once, foot on the brake, and it shows at any speed");
            choice(cx, y + h / 2, 480, new String[] { "Off", "CarPlay", "Always" }, over, OVER, accent());
            y += h + gap;
        }
        {
            setting(x, y, w, h, "Engine warning sound", "Two knocks when you're about to press far enough to start the engine. Pick one to hear it");
            choice(cx, y + h / 2, 480, new String[] { "Off", "Soft", "Loud" }, tick, TICK, accent());
            y += h + gap;
            setting(x, y, w, h, "Pop-up after a drive", "How it went, for a moment when you turn the car off. Your drives are saved either way");
            choice(cx, y + h / 2, 480, onOff, bye ? 1 : 0, BYE, accent());
            y += h + gap;
            setting(x, y, w, h, "Race your best run", "On a trip you repeat. Keeps your routes, but only on this car, and off forgets them");
            choice(cx, y + h / 2, 480, onOff, places ? 1 : 0, PLACES, accent());
        }
    }

    private void lightsPage(double x, double w, double top, double h, double gap) {
        double y = top, cx = x + w - 510;
        {
            int drive = now == null ? -1 : now.drive, is = Wheel.mode(drive, taught);
            boolean theirs = lightState.equals("studio"), offer = studio.length() > 0 && !brought;
            String day = lights && holidays ? Style.next(Calendar.getInstance(), country()) : "";
            card(x, y, w, h, 24);
            p.text("Ambient lights", x + 32, y + h / 2 - 5, 34, Pen.BOLD, Pen.LEFT, TEXT);
            String about = offer ? "Used Light Studio? Tap here to copy your lights from it" : theirs ? "Light Studio has the lights. Switch it off or remove it, and this takes over" :
                    !lights ? "Off: they stay as they're set in the car" : lightState.equals("nolight") ? "This car's lights can't be reached" :
                    lightState.equals("nocolor") ? "Couldn't read your own colour, so the lights are left alone" :
                    lightState.equals("other") ? "Your lights don't take that colour, so they show the closest one they do" :
                    lightState.equals("linked") ? "Turn off Link to Drive Mode in the car's own light settings, or the two will fight" :
                    day.startsWith("Today") ? day + ". Its colours are on" :
                    styled ? "Your own colours and style, whatever the car does" :
                    !byMode ? driven() ? "The cabin does what your car does right now" : "The colour shows what's moving the car" :
                    drive < 0 ? "Your own colour for each drive mode" : is == 0 || is > 3 ? "Tap the name of the mode you're in, and it's remembered" : "Wrong one marked as now? Tap the name of the right one";
            p.text(about, x + 32, y + h / 2 + 31, fit(about, 25, w - 840), offer ? Pen.BOLD : Pen.REGULAR, Pen.LEFT, offer ? accent() : DIM);
            if (offer) spot(x, y, w - 800, h, BRING, 0);
            choice(x + w - 790, y + h / 2, 760, new String[] { "Off", "Driving", "Drive mode", "Custom" }, !lights ? 0 : styled ? 3 : byMode ? 2 : 1, LIGHTS, accent());
            y += h + gap;
            double rest = H - 30 - y;
            if (lights) tunePage(x, y, w, rest);
            else lampCards(x, y, w, rest);
        }
    }

    private void button(double x, double cy, double w, String label, int what, int arg) {
        p.box(x, cy - 33, w, 66, 33, well());
        p.text(label, x + w / 2, cy + 10, 28, Pen.BOLD, Pen.CENTER, TEXT);
        spot(x - 6, cy - 48, w + 12, 96, what, arg);
    }

    // ---- the first time

    private static final String[] STEPS = { "Units and gas price", "Pick a look", "The overlay on CarPlay", "While you drive", "Ambient lights", "There's more" };
    private static final String[] ABOUT = { "So costs and distances come out right", "How the Live page and the overlay look", "Keep an eye on gas or electric without leaving your map", "Change any of these later in Settings, Extras", "Tap the one you like, then Customize to see what its colours mean", "All of it is in the menu: the three lines at the top left" };

    /** a few short pages for a new owner: the choices, what they do, and what else there is */
    private void firstTime() {
        double all = H;
        if (th > 0) Theme.back(new Shift(p, -side, 0, 1), th == Theme.CUBE ? Theme.ECO : th, 1920 + 2 * side, H, 960 + side);
        gather();
        int at = Math.min(setup, STEPS.length) - 1;
        double x = LEFT + 40, w = 1920 - 2 * x, top = 126, gap = 14, foot = 100;
        H = all - foot + 30;
        if (tuning()) {
            p.text(byMode && !styled ? "A colour for each drive mode" : styled ? "Your own lights" : "What the colours mean", x, 66, 46, Pen.BOLD, Pen.LEFT, TEXT);
            p.text("Slide a bar to change a colour and watch the cabin" + (showing() == null ? "" : ". Your car's own lights show it too"), x, 104, 28, Pen.REGULAR, Pen.LEFT, DIM);
            tunePage(x, top, w, H - top - 30);
            H = all;
            if (!styled) {
                p.text("Colour change", x + 4, H - 39, 32, Pen.BOLD, Pen.LEFT, TEXT);
                choice(x + 240, H - 50, 480, new String[] { "Quick", "Smooth", "Slow" }, lightPace, PACE, accent());
                p.text("Pick one and watch it glide", x + 750, H - 40, 27, Pen.REGULAR, Pen.LEFT, DIM);
            }
            p.box(x + w - 240, H - 83, 240, 66, 33, accent());
            p.text("Done", x + w - 120, H - 40, 30, Pen.BOLD, Pen.CENTER, BG);
            spot(x + w - 250, H - 98, 260, 96, TUNE, 0);
            return;
        }
        if (at == 0) demoSeen = false;
        if (at != 1) demo = false; else if (!demoSeen) { demo = demoSeen = true; demoAt = System.currentTimeMillis(); }
        if (at == 1) themePage(x, w, top);
        p.text(demo ? DEMO_NAME : STEPS[at], x, 66, 46, Pen.BOLD, Pen.LEFT, TEXT);
        p.text(demo ? DEMO_ABOUT : ABOUT[at], x, 104, 28, Pen.REGULAR, Pen.LEFT, DIM);
        double h = Math.min(130, (H - top - 30 - 3 * gap) / 4), y = top, cx = x + w - 510;
        if (at == 0) {
            setting(x, y, w, h, "Units", Unit.us ? "Miles, mpg, gallons and Fahrenheit" : "Kilometres, L/100 km, litres and Celsius");
            choice(cx, y + h / 2, 480, new String[] { "Metric", "US" }, Unit.us ? 1 : 0, UNITS, accent());
            y += h + gap;
            setting(x, y, w, h, "Gas price", "What you pay for a " + Unit.litre());
            stepper(cx, y + h / 2, 480, dollars(money(Unit.us ? Unit.GALLON : 1)), PRICE, -1, 1, -10, 10);
            y += h + gap;
            setting(x, y, w, h, "Bold text", "Every word in bold, easier to read while driving");
            choice(cx, y + h / 2, 480, new String[] { "Off", "On" }, strong ? 1 : 0, STRONG, accent());
        } else if (at == 2) overlayStep(x, top, w, H - top - 30);
        else if (at == 3) extras(x, w, y, h, gap);
        else if (at == 5) tour(x, top, w, H - top - 30);
        else if (at == 4) {
            double low = 86, room = H - top - 30 - low - gap;
            lampCards(x, top, w, room);
            double half = (w - gap) / 2;
            lastTwo(x, top + room + gap, half, gap, low, lightLevel == 0 ? "Car's own" : lightLevel == 10 ? "Max" : "" + lightLevel);
        }
        H = all;
        double cy = H - 50;
        if (at > 0) button(x, cy, 200, "Back", SETUP, at); else button(x, cy, 200, "Skip", SETUP, 99);
        for (int i = 0; i < STEPS.length; i++) p.box(960 - STEPS.length * 22 + i * 44, cy - 7, i == at ? 34 : 14, 14, 7, i == at ? accent() : FAINT);
        p.box(x + w - 240, cy - 33, 240, 66, 33, accent());
        p.text(demo ? "Got it" : at + 1 == STEPS.length ? "Done" : "Next", x + w - 120, cy + 10, 30, Pen.BOLD, Pen.CENTER, BG);
        spot(x + w - 250, cy - 48, 260, 96, demo ? DEMO : SETUP, demo ? 0 : at + 1 == STEPS.length ? 99 : at + 2);
    }

    /** what the overlay is, shown on a made-up CarPlay */
    private void overlayStep(double x, double y, double w, double h) {
        double pw = 740, rx = x + pw + 18, rw = w - pw - 18;
        card(x, y, pw, h, 26);
        double mx = x + 12, my = y + 12, mw = pw - 24, mh = h - 24;
        p.box(mx, my, mw, mh, 20, 0xff26333c);
        p.line(mx + 110, my + mh * 0.78, mx + mw - 14, my + mh * 0.56, 24, 0xff3a4a55); p.line(mx + 110, my + mh * 0.22, mx + mw - 14, my + mh * 0.34, 12, 0xff33424c);
        p.line(mx + 210, my + 14, mx + 270, my + mh - 14, 12, 0xff33424c);
        p.line(mx + 440, my + 14, mx + 400, my + mh * 0.67, 18, 0xff3a4a55); p.line(mx + 400, my + mh * 0.67, mx + 385, my + mh - 14, 18, 0xff4aa3ff);
        p.box(mx + 378, my + mh * 0.67 - 22, 44, 44, 22, 0xffffffff); p.box(mx + 385, my + mh * 0.67 - 15, 30, 30, 15, 0xff2f7dff);
        p.box(mx, my, 92, mh, 20, 0xff10151c);
        int[] app = { 0xff37c26b, 0xffe8506a, 0xff4a90e2, 0xffa06be0 };
        double each = (mh - 40) / 4;
        for (int i = 0; i < 4; i++) p.box(mx + 20, my + 20 + each * i + (each - 52) / 2, 52, 52, 14, app[i]);
        p.text("CarPlay", mx + 116, my + 42, 28, Pen.BOLD, Pen.LEFT, 0xffa9b4c2);
        if (over > 0) {
            Wire real = now; double r0 = ring, p0 = pedal;
            if (real == null || real.flow == Meter.OFF || real.flow == Meter.IDLE) { now = Wire.parse("L 2 11 -1 0 52.00 57.00 14.00 24.00 0.02 -1.00 1 2 0 21.50 0"); ring = 0.45; pedal = 14; }
            double k = Math.min(miniScale(1920), Math.min(330 / miniW(), (mh - 40) / miniH()));
            mini(new Shift(p, mx + mw - 26 - miniW() * k, my + (mh - miniH() * k) / 2, k));
            now = real; ring = r0; pedal = p0;
        }
        String say = over == 0 ? "No overlay. You see Hybrid Coach only when you open it." : over == 1 ? "A small gauge that floats on top of CarPlay or Android Auto while you drive, so you see gas or electric beside your map and music." :
                "A small gauge that floats on top of every screen while you drive: CarPlay, Android Auto, the radio, the car's own home screen.";
        double gap = 10, row = 76, ah = h - 3 * (row + gap);
        card(rx, y, rw, ah, 24);
        List<String> lines = wrap(say, 28, Pen.REGULAR, rw - 60);
        if (over > 0) lines.addAll(wrap("Drag it anywhere. Tap it to open Hybrid Coach.", 28, Pen.REGULAR, rw - 60));
        int first = wrap(say, 28, Pen.REGULAR, rw - 60).size();
        double ty = y + ah / 2 - (lines.size() - 1) * 17 + 10;
        for (int i = 0; i < lines.size(); i++) p.text(lines.get(i), rx + 30, ty + i * 34, 28, Pen.REGULAR, Pen.LEFT, i < first ? TEXT : DIM);
        String[] names = { "Show it on", "Shape", "Size" };
        for (int i = 0; i < 3; i++) {
            double ry = y + ah + gap + i * (row + gap), cy = ry + row / 2;
            card(rx, ry, rw, row, 22);
            p.text(names[i], rx + 28, cy + 11, 31, Pen.BOLD, Pen.LEFT, i > 0 && over == 0 ? FAINT : TEXT);
            if (i == 0) choice(rx + 220, cy, rw - 240, new String[] { "Nothing", "CarPlay", "Every screen" }, over, OVER, accent());
            else looks(rx + 220, cy, rw - 240, 62, i == 1 ? STYLES : SIZES, i - 1);
        }
    }

    /** what else there is, and where */
    private void tour(double x, double y, double w, double h) {
        String[] name = { "The engine mark", "After each drive", "Records and months", "Range and money", "Service", "Make it yours" };
        String[] where = { "on Live", "Drive", "History", "Car", "Service", "Colours, Settings" };
        String[] say = { "Press the gas past this mark and the engine usually starts. Stay under it to stay electric.", "Your score, why the engine came on, and one tip to do better next time.", "Your best drives, what each month cost, and Save to USB to keep it all in a file.",
                "How far the tank still goes, what heat costs you, and what the hybrid saves you.", "Keeps count for the oil, tires and filters, and tells you when one is due.", "Change any colour, choose what the gauges show, and save presets to switch between." };
        double gap = 16, cw = (w - 2 * gap) / 3, ch = (h - gap) / 2;
        for (int i = 0; i < 6; i++) {
            double cx = x + i % 3 * (cw + gap), cy = y + i / 3 * (ch + gap);
            card(cx, cy, cw, ch, 26);
            p.box(cx + 28, cy + 28, 10, 34, 5, i == 0 ? colors[MARK] : accent());
            p.text(name[i], cx + 54, cy + 56, 32, Pen.BOLD, Pen.LEFT, TEXT);
            p.text(where[i], cx + cw - 26, cy + 55, 25, Pen.BOLD, Pen.RIGHT, i == 0 ? colors[MARK] : accent());
            List<String> lines = wrap(say[i], 27, Pen.REGULAR, cw - 56);
            for (int k = 0; k < lines.size(); k++) p.text(lines.get(k), cx + 28, cy + 102 + k * 35, 27, Pen.REGULAR, Pen.LEFT, DIM);
        }
    }

    /** what the lights can do, each with its colours and a plain word about it */
    private void lampCards(double x, double y, double w, double h) {
        String[] name = { "Off", "Driving", "Drive mode", "Custom" };
        String[] say = { "Hybrid Coach leaves your lights alone. They stay how you set them in the car.", "The colour shows what's moving the car right now, and changes while you drive.",
                apart() ? "One colour for each drive mode. Change the mode and the lights change with it." : "One colour for Eco and Smart, one for Sport. Change the mode and the lights change with it.", "Your own two colours and a style, like a slow fade or a rainbow." };
        String[][] of = { { }, { "Gas", "Electric", "Slowing", "Heat" }, modeNames(), { "First", "Second" } };
        int[][] in = { { }, { colors[GAS], colors[ELEC], colors[RECOVER], colors[WARM] }, { Wheel.screen(modes[0]), Wheel.screen(modes[1]), Wheel.screen(modes[2]) }, { Wheel.screen(pair[0]), Wheel.screen(pair[1]) } };
        int is = !lights ? 0 : styled ? 3 : byMode ? 2 : 1;
        double gap = 16, cw = (w - 3 * gap) / 4, more = Math.max(0, Math.min(1, (h - 304) / 60)); // more air when there's room
        for (int i = 0; i < 4; i++) {
            double cx = x + i * (cw + gap), mid = cx + cw / 2, dy = y + 88 + 12 * more, ty = dy + 86 + 14 * more;
            card(cx, y, cw, h, 26);
            if (i == is) p.rim(cx + 2, y + 2, cw - 4, h - 4, 24, 4, accent(), accent());
            p.text(name[i], mid, y + 45 + 4 * more, 34, Pen.BOLD, Pen.CENTER, TEXT);
            int n = of[i].length;
            for (int k = 0; k < n; k++) {
                double at = mid + (k - (n - 1) / 2.0) * (n > 3 ? 95 : i == 2 && !apart() ? 150 : 116);
                p.box(at - 23, dy - 23, 46, 46, 23, in[i][k] | 0xff000000);
                p.text(of[i][k], at, dy + 48, 23, Pen.REGULAR, Pen.CENTER, DIM);
            }
            if (n == 0) { p.arc(mid, dy, 21, 4, 0, 360, FAINT); p.line(mid - 13, dy + 13, mid + 13, dy - 13, 4, FAINT); p.text("As in the car", mid, dy + 48, 23, Pen.REGULAR, Pen.CENTER, DIM); }
            List<String> lines = wrap(say[i], 25, Pen.REGULAR, cw - 40);
            for (int k = 0; k < lines.size(); k++) p.text(lines.get(k), mid, ty + k * 30, 25, Pen.REGULAR, Pen.CENTER, TEXT);
            spot(cx, y, cw, h, LIGHTS, i);
            if (i == 0 || i != is || setup <= 0) continue;
            p.box(cx + 24, y + h - 60, cw - 48, 48, 24, accent());
            p.text("Customize", mid, y + h - 27, 27, Pen.BOLD, Pen.CENTER, BG);
            spot(cx, y + h - 72, cw, 72, TUNE, 1);
        }
    }

    // ---- what the lights mean, in a little cabin

    private boolean tune;                   // that page is up, instead of the lights' step
    private int tuneAt;                     // the scene somebody asked for, until then
    private long tuneUntil, tuneSince;
    public boolean tuning() { return tune && setup == 5 && lights; }
    /** the cabin is on the screen and moves */
    public boolean moving() { return tuning() || setup <= 0 && page == SETTINGS && part == 5 && lights && !menu; }
    private long sceneLasts() { return 2400 + Style.takes(14, lightPace); }
    /** which scene is on: the one just touched, what the car really does (in Settings, while it drives), or one after the other */
    private int scene() {
        long t = System.currentTimeMillis();
        int n = byMode ? modeNames().length : 5;
        if (t < tuneUntil) return Math.min(n - 1, tuneAt);
        if (byMode && setup <= 0) { int m = now == null ? 0 : Wheel.mode(now.drive, taught); if (m > 0 && m < 4) return row(m); }
        if (!byMode && driven()) {
            if (now.engine && now.cause == Trip.HEAT && !(now.pedal >= 5) && now.flow != Meter.SHARED) return 4;
            switch (now.flow) {
                case Meter.GAS: case Meter.BOTH: case Meter.CHARGING: return 1;
                case Meter.BRAKING: case Meter.SHARED: return now.accel < -0.09 ? 3 : 2;
                default: return 0;
            }
        }
        return (int) (Math.abs(t - tuneSince) / sceneLasts() % n);
    }
    /** the cabin does what the car does */
    private boolean driven() { return setup <= 0 && now != null && now.flow != Meter.OFF && now.speed >= 1; }
    private int stepOf(int i) { return byMode ? modes[Math.min(2, i)] : Wheel.of(classic[i == 0 ? ELEC : i == 1 ? GAS : i == 4 ? WARM : RECOVER]); }

    // the light on its way from one colour to the next, as the real one goes
    private int glideTo = -1, glideAt = -1; // places on the wheel, or white
    private int[] glideWay = { };
    private long glideFrom, slidAt;         // slidAt: a finger moved on a bar; no gliding then
    private int glided() {
        int to = stepOf(scene());
        long t = System.currentTimeMillis();
        if (to != glideTo) {
            glideWay = glideTo < 0 || t - slidAt < 200 ? new int[0] : Style.places(Style.near(Wheel.light(glideAt)), Wheel.light(glideAt), Wheel.light(to));
            glideTo = to; glideFrom = t;
        }
        long takes = Style.takes(glideWay.length, lightPace), gone = t - glideFrom;
        if (gone >= takes || glideWay.length == 0) return glideAt = glideTo;
        double part = gone / (double) takes;
        part = part * part * (3 - 2 * part);
        int far = (int) Math.round(glideWay.length * part);
        return far == 0 ? glideAt : (glideAt = glideWay[far - 1]);
    }

    /** what to tell the recorder so that the car's own light does the same; a style runs there by itself. In Settings only what was just tapped, and never on the road */
    public String showing() { return !moving() || styled || setup <= 0 && (System.currentTimeMillis() >= tuneUntil || driven()) ? null : "H T " + told(glided()); }

    private void tunePage(double x, double y, double w, double h) {
        final boolean set = setup <= 0; // in Settings: smaller, with a row more
        int at = scene();
        long t = System.currentTimeMillis();
        double gw = set ? 570 : 660, rx = x + gw + 18, rw = w - gw - 18, k = (gw - 24) / 660;
        String title, about; double gas = 0, brake = 0, dim = 1; int color;
        String[] chips;
        if (styled) {
            Style s = style();
            int seen = s.color(t) & 0xffffff;
            color = Wheel.screen(Wheel.step(seen));
            dim = s.dim(t);
            title = Style.NAMES[style];
            about = new String[] { "One colour, always on.", "Switches between your two colours.", "Glides from one colour to the other.", "One colour, breathing in and out.", "Breathes, and swaps colour each time.", "Every colour, one after the other." }[style];
            chips = new String[0];
            gas = 0.3;
        } else if (byMode) {
            color = Wheel.screen(glided());
            title = modeNames()[at];
            about = new String[] { apart() ? "Calm, and easy on gas." : "Your car says the same for these two.", "Quicker, and the engine helps sooner.", "The car adapts to how you drive." }[at];
            chips = modeNames();
            gas = at == 1 ? 0.7 : 0.3;
        } else {
            color = Wheel.screen(glided());
            title = new String[] { "Easy on the gas", "Pushing harder", "Foot off, coasting", "Braking", "Heat, while standing still" }[at];
            about = new String[] { "The battery moves the car. No gas is used.", "The engine comes on to help.", "The car rolls and charges its battery.", "Slowing down charges the battery even more.", "The engine runs only to warm the cabin." }[at];
            chips = new String[] { "Electric", "Gas", "Coast", "Brake", "Heat" };
            gas = at == 0 ? 0.3 : at == 1 ? 0.9 : 0; brake = at == 3 ? 0.8 : 0;
        }
        if (driven()) {
            gas = Double.isNaN(now.pedal) ? 0 : Math.min(1, now.pedal / 45);
            brake = now.pedal > 2 || Double.isNaN(now.accel) ? 0 : Math.max(0, Math.min(1, (-now.accel - 0.05) / 0.25));
        }
        card(x, y, gw, h, 26);
        shownGas += (gas - shownGas) * 0.18; shownBrake += (brake - shownBrake) * 0.18;
        cabin(new Shift(p, x + 12, y + 12, k), color, dim, shownGas, shownBrake, !styled && !byMode ? at : -1, t);
        double low = chips.length == 0 ? 0 : 58, my = y + 12 + 268 * k, ty = my + (h - 12 - 268 * k - low) / 2;
        p.box(x + 28, ty - 26, 10, 52, 5, color);
        p.text(title, x + 52, ty - 4, 31, Pen.BOLD, Pen.LEFT, TEXT);
        p.text(about, x + 52, ty + 27, fit(about, 25, gw - 80), Pen.REGULAR, Pen.LEFT, DIM);
        double one = (gw - 24) / Math.max(1, chips.length);
        for (int i = 0; i < chips.length; i++) {
            p.box(x + 12 + i * one + 3, y + h - 56, one - 6, 44, 22, i == at ? color : well());
            p.text(chips[i], x + 12 + (i + 0.5) * one, y + h - 26, 24, Pen.BOLD, Pen.CENTER, i == at ? BG : DIM);
            spot(x + 12 + i * one, y + h - 64, one, 64, TUNE_AT, i);
        }
        // the bars
        int rows = styled ? set ? 3 : 4 : byMode ? modeNames().length : 4, all = rows + (set ? 1 : 0);
        double gap = set ? 10 : 12, rh = (h - (all - 1) * gap) / all;
        String[] name = styled ? new String[] { "Style", "First", "Second", "Speed" } : byMode ? modeNames() : new String[] { "Electric", "Gas", "Slowing", "Heat" };
        String[] sub = styled ? null : byMode ? new String[] { "Calm", "Quick", "Adapts" } : new String[] { "Battery only", "Engine on", "Coast and brake", "Engine for heat" };
        int[] arg = byMode ? new int[] { 10, 11, 12 } : new int[] { ELEC, GAS, RECOVER, WARM };
        for (int i = 0; i < rows; i++) {
            double ry = y + i * (rh + gap), cy = ry + rh / 2;
            card(rx, ry, rw, rh, 24);
            boolean live2 = !styled && (byMode ? i == at : (at == 0 ? 0 : at == 1 ? 1 : at == 4 ? 3 : 2) == i);
            if (live2) p.rim(rx + 2, ry + 2, rw - 4, rh - 4, 22, 3, color, color);
            if (styled) {
                boolean used = i == 0 || i == 3 ? i == 0 || style != Style.STATIC : style != Style.RAINBOW && (i == 1 || Style.two(style));
                p.text(name[i], rx + 26, cy + 11, 30, Pen.BOLD, Pen.LEFT, used ? TEXT : FAINT);
                if (i == 0) choice(rx + 112, cy, rw - 124, Style.NAMES, style, STYLE, accent());
                else if (i == 3) choice(rx + rw - 496, cy, 480, new String[] { "Slow", "Medium", "Fast" }, lightSpeed, LIGHT_SPEED, used ? accent() : FAINT);
                else if (used) colourBar(rx + 150, cy, rw - 160, pair[i - 1], 19 + i, Math.min(92, rh));
                else p.text(style == Style.RAINBOW ? "Rainbow goes through all 64" : Style.NAMES[style] + " uses only the first", rx + 180, cy + 10, 27, Pen.REGULAR, Pen.LEFT, FAINT);
                continue;
            }
            int step = byMode ? modes[i] : Wheel.of(classic[arg[i]]);
            p.box(rx + 22, cy - 24, 10, 48, 5, Wheel.screen(step));
            p.text(name[i], rx + 48, cy - 2, 30, Pen.BOLD, Pen.LEFT, TEXT);
            p.text(sub[i], rx + 48, cy + 27, 22, Pen.REGULAR, Pen.LEFT, DIM);
            colourBar(rx + 210, cy, rw - 220, step, arg[i], Math.min(92, rh));
            if (!set || !byMode) continue;
            int[] which = { Wheel.ECO, Wheel.SPORT, Wheel.SMART };
            int said = now == null ? 0 : Wheel.mode(now.drive, taught);
            if (said > 0 && said < 4 && row(said) == i) { double nx = rx + 48 + p.width(sub[i], 22, Pen.REGULAR) + 14; p.box(nx, cy + 4, 62, 34, 17, 0xff16301f); p.text("now", nx + 31, cy + 28, 22, Pen.BOLD, Pen.CENTER, GREEN); }
            spot(rx, ry, 205, rh, TEACH, which[i]);
        }
        if (!set) return;
        // the last row: how quickly, how bright, holidays
        double ry = y + rows * (rh + gap), cy = ry + rh / 2, wide = 436, one3 = (rw - wide - 2 * gap) / 2;
        card(rx, ry, wide, rh, 22);
        for (int i = 0; i < 2; i++) card(rx + wide + gap + i * (one3 + gap), ry, one3, rh, 22);
        p.text(styled ? "Speed" : "Change", rx + 20, cy + 10, 27, Pen.BOLD, Pen.LEFT, styled && style == Style.STATIC ? FAINT : TEXT);
        if (styled) few(rx + 126, cy, wide - 138, new String[] { "Slow", "Medium", "Fast" }, lightSpeed, LIGHT_SPEED, style != Style.STATIC);
        else few(rx + 126, cy, wide - 138, new String[] { "Quick", "Smooth", "Slow" }, lightPace, PACE, true);
        double bx = rx + wide + gap;
        p.text("Brightness", bx + 20, cy + 10, 26, Pen.BOLD, Pen.LEFT, TEXT);
        for (int i = 0; i < 2; i++) {
            double ax = bx + one3 - 200 + i * 128, c = ax + 30;
            p.box(ax, cy - 25, 60, 50, 16, well());
            p.line(c - 9, cy, c + 9, cy, 4.5, TEXT);
            if (i == 1) p.line(c, cy - 9, c, cy + 9, 4.5, TEXT);
            spot(ax - 6, ry, 72, rh, LEVEL, i == 0 ? -1 : 1);
        }
        p.text(lightLevel == 0 ? "Own" : lightLevel == 10 ? "Max" : "" + lightLevel, bx + one3 - 200 + 94, cy + 10, 26, Pen.BOLD, Pen.CENTER, TEXT);
        double hx = bx + one3 + gap;
        String next = Style.next(Calendar.getInstance(), country());
        p.text("Holidays", hx + 20, cy - 1, 27, Pen.BOLD, Pen.LEFT, TEXT);
        p.text(next, hx + 20, cy + 23, fit(next, 20, one3 - 190), Pen.REGULAR, Pen.LEFT, DIM);
        few(hx + one3 - 160, cy, 148, new String[] { "Off", "On" }, holidays ? 1 : 0, DAYS, true);
    }
    /** a choice for a small row */
    private void few(double x, double cy, double w, String[] names, int on, int what, boolean used) {
        double one = w / names.length;
        p.box(x, cy - 25, w, 50, 25, well());
        p.box(x + on * one + 4, cy - 21, one - 8, 42, 21, used ? accent() : FAINT);
        for (int i = 0; i < names.length; i++) {
            p.text(names[i], x + one * (i + 0.5), cy + 9, room(names[i], 25, Pen.BOLD, one - 14), Pen.BOLD, Pen.CENTER, i == on ? BG : DIM);
            spot(x + one * i, cy - 36, one, 72, what, i);
        }
    }
    private double shownGas, shownBrake;

    private static int faint(int color, double see) { return (int) Math.round(255 * Math.max(0, Math.min(1, see))) << 24 | color & 0xffffff; }

    /** a cabin at night from the driver's seat, 660 by 268: road, dash with its strip of light, wheel and two pedals. scene: 0 to 4 as on the page, or -1 */
    private static void cabin(Pen p, int color, double dim, double gas, double brake, int scene, long t) {
        p.layer("cabin", 1, 0, 0, 660, 268, new Pen.Drawing() { @Override public void on(Pen q) {
            q.box(0, 0, 660, 268, 18, 0xff07090d);
            q.shape(new double[] { 96, 10, 564, 10, 636, 112, 24, 112 }, 0xff1a2c4a, 0xff101a2a);
            q.shape(new double[] { 318, 40, 342, 40, 520, 112, 140, 112 }, 0xff2a313c, 0xff3a424f);
            for (int i = 0; i < 9; i++) q.box(120 + i * 53 % 430, 18 + i * 29 % 34, 2.5, 2.5, 1.2, 0x88ffffff);
        } });
        // the road comes towards you, except when standing still
        double speed = scene == 4 ? 0 : 1, run = t / 900.0 * speed % 1;
        for (int i = 0; i < 4; i++) {
            double a = (i + run) / 4, b = Math.min(1, a + 0.11), ya = 40 + 60 * a * a, yb = 40 + 60 * b * b;
            p.shape(new double[] { 330 - 1 - 4 * a, ya, 330 + 1 + 4 * a, ya, 330 + 1 + 4 * b, yb, 330 - 1 - 4 * b, yb }, 0xffd8dee8, 0xffd8dee8);
        }
        p.layer("dash", 1, 0, 0, 660, 268, new Pen.Drawing() { @Override public void on(Pen q) {
            q.shape(new double[] { 10, 106, 180, 98, 480, 98, 650, 106, 650, 190, 470, 200, 190, 200, 10, 190 }, 0xff2a313d, 0xff141920);
            q.shape(new double[] { 8, 150, 74, 178, 96, 260, 8, 260 }, 0xff222934, 0xff12161d);
            q.shape(new double[] { 652, 150, 586, 178, 564, 260, 652, 260 }, 0xff222934, 0xff12161d);
            q.shape(new double[] { 216, 200, 444, 200, 470, 260, 190, 260 }, 0xff0d1117, 0xff07090d);
            q.box(190, 100, 300, 42, 10, 0xff05070a);
            q.rim(190, 100, 300, 42, 10, 1.5, 0xff3a4454, 0xff1c232d);
            for (int s = 0; s < 2; s++) { double vx = s == 0 ? 40 : 556; q.box(vx, 124, 64, 18, 6, 0xff0a0d12); for (int i = 1; i < 5; i++) q.line(vx + i * 13, 127, vx + i * 13, 139, 1.5, 0xff2c3542); }
        } });
        // the light: a strip through the dash and both doors, and what it does to the cabin
        double[][] strip = { { 36, 172, 190, 163, 470, 163, 624, 172 }, { 32, 196, 76, 212 }, { 628, 196, 584, 212 } };
        double[] thick = { 44, 26, 14, 5 }, see = { 0.07, 0.13, 0.28, 1 };
        for (int k = 0; k < 4; k++) for (double[] s : strip) p.path(s, false, thick[k], faint(color, see[k] * dim));
        for (double[] s : strip) p.path(s, false, 1.8, faint(0xffffff, 0.55 * dim));
        p.box(190, 216, 280, 44, 20, faint(color, 0.08 * dim));
        // what the car says
        String say = scene == 0 ? "ELECTRIC" : scene == 1 ? "ENGINE ON" : scene == 2 || scene == 3 ? "CHARGING" : scene == 4 ? "HEAT" : "";
        if (scene >= 0) {
            double fill = scene == 2 || scene == 3 ? 0.35 + 0.55 * (t % 1600 / 1600.0) : 0.62;
            p.rim(424, 111, 40, 20, 5, 2, 0xffa9b4c2, 0xffa9b4c2); p.box(465, 117, 4, 8, 2, 0xffa9b4c2);
            p.box(427, 114, 34 * fill, 14, 3, scene == 2 || scene == 3 ? color : 0xffa9b4c2);
            p.text(say, 316, 129, 22, Pen.BOLD, Pen.CENTER, color);
        } else p.text("Hybrid Coach", 340, 128, 20, Pen.BOLD, Pen.CENTER, 0xffa9b4c2);
        if (scene == 4) for (int s = 0; s < 2; s++) for (int i = 0; i < 3; i++) { // warm air
            double[] xy = new double[16];
            for (int j = 0; j < 8; j++) { xy[2 * j] = (s == 0 ? 52 : 568) + i * 20 + 4 * Math.sin(j * 0.9 - t / 220.0); xy[2 * j + 1] = 120 - j * 6; }
            p.path(xy, false, 3, faint(color, 0.8));
        }
        // the wheel
        p.arc(128, 176, 52, 11, 0, 360, 0xff39424f); p.arc(128, 176, 52, 3, 200, 140, 0xff566170);
        p.box(106, 162, 44, 30, 12, 0xff2a313c); p.line(80, 176, 108, 176, 8, 0xff39424f); p.line(148, 176, 176, 176, 8, 0xff39424f); p.line(128, 190, 128, 224, 8, 0xff39424f);
        // the pedals go down and light up
        double by = 208 + 10 * brake, gy = 202 + 10 * gas;
        p.box(262, by, 58, 34 - 4 * brake, 7, 0xff343d4a); p.box(262, by, 58, 34 - 4 * brake, 7, faint(color, brake));
        p.box(356, gy, 32, 52 - 6 * gas, 7, 0xff343d4a); p.box(356, gy, 32, 52 - 6 * gas, 7, faint(color, gas * 1.05));
        for (int i = 1; i < 4; i++) { p.line(270, by + i * 7.5, 312, by + i * 7.5, 2, 0x66000000); p.line(362, gy + i * 11.5, 382, gy + i * 11.5, 2, 0x66000000); }
        p.text("Brake", 252, 236, 20, Pen.BOLD, Pen.RIGHT, brake > 0.1 ? 0xfff2f5f9 : 0xff8b97a8);
        p.text("Gas", 398, 236, 20, Pen.BOLD, Pen.LEFT, gas > 0.1 ? 0xfff2f5f9 : 0xff8b97a8);
    }

    // ---- whole looks to change between

    private static final String[] WARDROBE = { "Preset 1", "Preset 2", "Preset 3" };

    /** all that makes the look, in one word: theme, gauges, colours, overlay and lights */
    /** for a preset: it has a theme of its own, the one on the screen now, whoever picked it */
    String snap() { return snap(shown(), false); }
    private String snap(int theme, boolean match) {
        StringBuilder b = new StringBuilder("1");
        int[] v = { theme, match ? 1 : 0, smart, strong ? 1 : 0, electric ? 1 : 0, main, second, deck[5] == AIR ? 1 : 0, lights ? 1 : 0, byMode ? 1 : 0, styled ? 1 : 0, style, lightSpeed, pair[0], pair[1], holidays ? 1 : 0, lightPace, lightLevel, modes[0], modes[1], modes[2] };
        for (int k : v) b.append(',').append(k);
        for (int k : look) b.append(',').append(k);
        for (int k : colors) b.append(',').append(k);
        return b.append(band ? ",1," : ",0,").append(deck()).append(rest()).toString();
    }
    /** what's new since 2.9.9: the layout, the owner's own theme, and the colours that the lights have */
    private String rest() {
        StringBuilder b = new StringBuilder(",").append(layout);
        for (int k : made) b.append(',').append(k);
        for (int k : classic) b.append(',').append(k);
        return b.toString();
    }
    private static final int PARTS = 1 + 21 + 7 + 5, REST = 1 + 9 + 5;
    boolean wear(String s) {
        String[] t = s.split(",");
        int[] v = new int[PARTS];
        try {
            if (t.length != PARTS && t.length != PARTS + 1 && t.length != PARTS + 7 && t.length != PARTS + 7 + REST || !t[0].equals("1")) return false;
            for (int i = 0; i < PARTS; i++) v[i] = Integer.parseInt(t[i]);
        } catch (NumberFormatException e) {
            return false;
        }
        band = t.length > PARTS && t[PARTS].equals("1");
        theme = Theme.valid(v[1]); match = v[2] == 1; matched = 0; smart = in(v[3], 2); strong = v[4] == 1; electric = v[5] == 1; main = gauge(v[6], SPEED); second = gauge(v[7], NONE);
        climate(v[8] == 1); // the ones from before 2.9.7 know only that
        if (t.length >= PARTS + 7) for (int i = 0; i < 6; i++) try { deck(i, Integer.parseInt(t[PARTS + 1 + i])); } catch (NumberFormatException e) { }
        lights = v[9] == 1; byMode = v[10] == 1; styled = v[11] == 1; style = in(v[12], Style.RAINBOW); lightSpeed = in(v[13], 2); pair[0] = in(v[14], Wheel.ALL - 1); pair[1] = in(v[15], Wheel.ALL - 1); holidays = v[16] == 1;
        lightPace = in(v[17], 2); lightLevel = in(v[18], 10);
        for (int i = 0; i < 3; i++) modes[i] = in(v[19 + i], Wheel.ALL - 1);
        for (int i = 0; i < 7; i++) look(i, v[22 + i]);
        layout = BESIDE;
        if (t.length > PARTS + 7) try {
            int at = PARTS + 7;
            layout = in(Integer.parseInt(t[at]), ALONE);
            for (int i = 0; i < made.length; i++) make(i, Integer.parseInt(t[at + 1 + i]));
            for (int i = 0; i < 5; i++) classic[i] = Integer.parseInt(t[at + 10 + i]) | 0xff000000;
        } catch (NumberFormatException e) { }
        dress();
        // 2.9.9 and 3.0.0 kept them with Match on: then these colours are of a theme nobody wrote down
        if (!match || t.length <= PARTS + 7) for (int i = 0; i < 5; i++) colors[i] = v[29 + i] | 0xff000000;
        return true;
    }
    /** a number of the owner's own theme, if it can be */
    public void make(int i, int v) { if (v >= 0 && v < (i < 2 ? Wheel.ALL : Skin.CAN[i - 2].length)) made[i] = v; }
    /** the newer themes' colours in one line, and back */
    public String sets() { StringBuilder b = new StringBuilder(); for (int[] s : sets) for (int k : s) b.append(b.length() == 0 ? "" : ",").append(Integer.toHexString(k & 0xffffff)); return b.toString(); }
    public void sets(String s) {
        String[] v = s.split(",");
        for (int i = 0; i < v.length && i < sets.length * 5; i++) try { sets[i / 5][i % 5] = Integer.parseInt(v[i], 16) | 0xff000000; } catch (NumberFormatException e) { }
    }
    /** what the owner said a code of the car means, when that's a newer theme */
    public void dressed(String s) {
        dressed.clear();
        for (String x : s.split(";")) { String[] v = x.split(":"); try { if (v.length == 2 && Theme.valid(Integer.parseInt(v[1])) > 0) dressed.put(Integer.parseInt(v[0]), Integer.parseInt(v[1])); } catch (NumberFormatException e) { } }
    }
    private static int in(int v, int most) { return Math.max(0, Math.min(most, v)); }

    private static int themeOf(String s) { try { return Theme.valid(Integer.parseInt(s.split(",")[1])); } catch (RuntimeException e) { return 0; } }
    private void wardrobe(double x, double w, double top) {
        p.text("Hybrid Coach " + VERSION, 1880, 69, 28, Pen.REGULAR, Pen.RIGHT, DIM);
        final double head = 74, gap = 18, cw = (w - 2 * gap) / 3, y = top + head, h = H - y - (H < 660 ? 20 : 30), ph = h - 92;
        p.text("Like the radio: save how it all looks now, and get it back with one tap", x + 4, top + 24, 31, Pen.BOLD, Pen.LEFT, TEXT);
        p.text("Theme, gauges, cards, colours, overlay and lights together. Using one turns Match my cluster off", x + 4, top + 56, 25, Pen.REGULAR, Pen.LEFT, DIM);
        String is = snap();
        for (int i = 0; i < 3; i++) {
            double cx = x + i * (cw + gap), by = y + h - 46;
            final String s = saved[i];
            boolean has = s.length() > 0, on = has && s.equals(is), sure = swap == i && System.currentTimeMillis() - swapAt < 6000;
            card(cx, y, cw, h, 26);
            if (on) p.rim(cx + 2, y + 2, cw - 4, h - 4, 24, 4, accent(), accent());
            p.text(WARDROBE[i], cx + 26, by + (has ? -4 : 11), 32, Pen.BOLD, Pen.LEFT, has ? TEXT : DIM);
            if (has) { String own = Theme.NAMES[themeOf(s)]; p.text(own, cx + 26, by + 27, room(own, 24, Pen.REGULAR, 170), Pen.REGULAR, Pen.LEFT, DIM); }
            if (!has) {
                p.text("Empty", cx + cw / 2, y + ph / 2 + 16, 34, Pen.BOLD, Pen.CENTER, FAINT);
                double bw = 300;
                p.box(cx + cw - bw - 18, by - 30, bw, 60, 30, accent());
                p.text("Save this look here", cx + cw - bw / 2 - 18, by + 9, 27, Pen.BOLD, Pen.CENTER, BG);
                spot(cx, y, cw, h, STORE, i);
                continue;
            }
            p.layer("worn" + s + Theme.name(th), 1, cx + 12, y + 12, cw - 24, ph - 14, new Pen.Drawing() { @Override public void on(Pen q) { worn(q, s, cw - 24, ph - 14); } });
            spot(cx, y, cw, h, WEAR, i);
            double uw = 128, rw = sure ? 232 : 156, ux = cx + cw - uw - 18, rx = ux - rw - 10;
            if (on) p.text("On now", ux + uw / 2, by + 9, 27, Pen.BOLD, Pen.CENTER, GREEN);
            else { p.box(ux, by - 30, uw, 60, 30, accent()); p.text("Use", ux + uw / 2, by + 9, 27, Pen.BOLD, Pen.CENTER, BG); }
            if (on) continue; // nothing to replace: it's the same
            p.box(rx, by - 30, rw, 60, 30, sure ? ORANGE : well());
            p.text(sure ? "Sure? Tap again" : "Replace", rx + rw / 2, by + 9, 26, Pen.BOLD, Pen.CENTER, sure ? BG : TEXT);
            spot(rx - 8, by - 48, rw + 12, 96, STORE, i);
        }
    }

    /** a saved look on a small Live page */
    private void worn(Pen q, String s, double w, double h) {
        Pen page = p; String mine = snap(theme, match); int t0 = th, m0 = matched; double sec0 = sec, race0 = race; Wire real = now; Trip trip = current;
        int[][] sets0 = new int[sets.length][]; for (int i = 0; i < sets.length; i++) sets0[i] = sets[i].clone();
        int[] made0 = made.clone(), classic0 = classic.clone();
        try {
            if (!wear(s)) return;
            now = null; current = null; race = Double.NaN; match = false; posing = true;
            dress();
            th = drawn(theme);
            p = strong ? new Strong(q) : q;
            preview(0, 0, w, h, false);
        } finally {
            now = real; current = trip; matched = m0; // first: which colours wear() puts back depends on what the car shows
            wear(mine); posing = false;
            for (int i = 0; i < sets.length; i++) System.arraycopy(sets0[i], 0, sets[i], 0, 5);
            System.arraycopy(made0, 0, made, 0, made.length);
            System.arraycopy(classic0, 0, classic, 0, classic.length);
            dress();
            p = page; th = t0; matched = m0; sec = sec0; race = race0;
        }
    }

    // ---- History: records and months

    private void records(double x, double w) {
        double top = head(), h = H - top - foot(), gap = 18, cw = (w - 2 * gap) / 3, ch = (h - gap) / 2;
        int[] at = { -1, -1, -1, -1, -1 };
        double[] best = { 0, -1, 1e9, -1, 0 };
        double least = Unit.us ? 3 * Unit.MILE : 5;
        for (int i = 0; i < drives.size() - (live ? 1 : 0); i++) {
            Trip t = drives.get(i);
            if (t.longestEv > best[0]) { best[0] = t.longestEv; at[0] = i; }
            if (t.recovered > best[4]) { best[4] = t.recovered; at[4] = i; }
            if (t.km < least) continue;
            if (t.score(heat) > best[1]) { best[1] = t.score(heat); at[1] = i; }
            if (t.gas() < best[2]) { best[2] = t.gas(); at[2] = i; }
            if (t.braking() > best[3]) { best[3] = t.braking(); at[3] = i; }
        }
        // the cheapest week with some driving in it
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(today);
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DAY_OF_MONTH, -((c.get(Calendar.DAY_OF_WEEK) + 5) % 7));
        double cheap = Double.NaN, far = 0; long when = 0;
        for (int k = 0; k < 104; k++) {
            long from = c.getTimeInMillis();
            c.add(Calendar.DAY_OF_MONTH, 7);
            Trip s = sum(drives, from, c.getTimeInMillis());
            c.add(Calendar.DAY_OF_MONTH, -14);
            if (s.km < 30) continue;
            double per = money(s.fuel) / Unit.dist(s.km) * 100;
            if (!(per >= cheap)) { cheap = per; far = s.km; when = from; }
        }
        String over = " on a drive over " + (Unit.us ? "3 mi" : "5 km");
        String[] name = { "Longest without the engine", "Best score", "Least gas", "Gentlest braking", "Most battery recovered", "Cheapest week" };
        String[] v = { at[0] < 0 ? "–" : num(Unit.dist(best[0]), 1), at[1] < 0 ? "–" : num(best[1], 0), at[2] < 0 ? "–" : gas(best[2]), at[3] < 0 ? "–" : pct(best[3]), at[4] < 0 ? "–" : pct(best[4]), Double.isNaN(cheap) ? "–" : dollars(cheap) };
        String[] unit = { Unit.km(), "out of 100", Unit.gas(), "caught", "", "per 100 " + Unit.km() };
        int[] color = { colors[ELEC], at[1] < 0 ? TEXT : scoreColor(best[1]), colors[GAS], colors[RECOVER], colors[RECOVER], TEXT };
        for (int i = 0; i < 6; i++) {
            double cx = x + i % 3 * (cw + gap), cy = top + i / 3 * (ch + gap), m = cy + ch / 2;
            card(cx, cy, cw, ch, 28);
            p.text(name[i], cx + 34, m - 62, 30, Pen.REGULAR, Pen.LEFT, DIM);
            p.text(v[i], cx + 32, m + 24, 84, Pen.BOLD, Pen.LEFT, v[i].equals("–") ? FAINT : color[i]);
            p.text(unit[i], cx + 32 + p.width(v[i], 84, Pen.BOLD) + 16, m + 22, 32, Pen.REGULAR, Pen.LEFT, DIM);
            Trip t = i < 5 && at[i] >= 0 ? drives.get(at[i]) : null;
            String sub = i == 5 ? when == 0 ? "A week with " + (Unit.us ? "20 mi" : "30 km") + " or more counts" : "Week of " + new SimpleDateFormat("MMM d", Locale.US).format(new Date(when)) + ", " + far(far, 0) : t == null ? "Yours goes here" + (i == 0 || i == 4 ? "" : "," + over) : date(t, "MMM d") + ", " + far(t.km, 1);
            p.text(sub, cx + 34, m + 78, fit(sub, 27, cw - 68), Pen.REGULAR, Pen.LEFT, DIM);
            if (t == null) continue;
            if (t.end > 0 && today - t.end < 86400000L) { p.box(cx + cw - 104, cy + 26, 76, 40, 20, 0xff16301f); p.text("new", cx + cw - 66, cy + 54, 25, Pen.BOLD, Pen.CENTER, GREEN); }
            spot(cx, cy, cw, ch, PICK, at[i]);
        }
    }

    private static long month(long today, int back) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(today);
        c.set(Calendar.DAY_OF_MONTH, 1); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.MONTH, -back);
        return c.getTimeInMillis();
    }

    private void monthPage(double x, double w) {
        double top = head(), h = H - top - foot(), lw = 760;
        long first = Long.MAX_VALUE;
        for (Trip t : drives) if (t.start > 0) first = Math.min(first, t.start);
        int oldest = 0;
        while (oldest < 60 && month(today, oldest) > first) oldest++;
        months = Math.max(0, Math.min(oldest, months));
        long from = month(today, months), to = month(today, months - 1);
        Trip t = sum(drives, from, to), b = sum(drives, month(today, months + 1), from);
        int n = 0, scored = 0; double score = 0;
        for (Trip d : drives) if (d.start >= from && d.start < to) { n++; double s = d.score(heat); if (!Double.isNaN(s)) { score += s * d.km; scored += 1; } }
        double weighed = 0;
        for (Trip d : drives) if (d.start >= from && d.start < to && !Double.isNaN(d.score(heat))) weighed += d.km;
        score = scored == 0 ? Double.NaN : score / weighed;
        String name = new SimpleDateFormat("MMMM yyyy", Locale.US).format(new Date(from));
        arrow(1880 - 190, 24, true, months < oldest, MONTH, months + 1);
        arrow(1880 - 90, 24, false, months > 0, MONTH, months - 1);
        double saves = money(t.km * compare / 1000 - t.fuel);
        card(x, top, lw, h, 28);
        p.text(name, x + 34, top + 56, 36, Pen.BOLD, Pen.LEFT, TEXT);
        p.text(n + (n == 1 ? " drive" : " drives"), x + lw - 34, top + 54, 28, Pen.REGULAR, Pen.RIGHT, DIM);
        String cost = dollars(money(t.fuel));
        double size = H < 660 ? 84 : 100, base = top + 56 + size;
        p.text(cost, x + 32, base, size, Pen.BOLD, Pen.LEFT, n == 0 ? FAINT : TEXT);
        p.text("of gas", x + 32 + p.width(cost, size, Pen.BOLD) + 18, base - 2, 32, Pen.REGULAR, Pen.LEFT, DIM);
        String[] what = { "Distance", "Gas use", "With the engine off", "Average score", "Heat", saves < 0 ? "More than the other car" : "Saved against the other car" };
        String[] v = { far(t.km, 0), gas(t.gas()) + " " + Unit.gas() + than(t, b), pct(t.evShare()), num(score, 0), dollars(money(t.heatFuel)), dollars(Math.abs(saves)) };
        int[] color = { TEXT, colors[GAS], colors[ELEC], Double.isNaN(score) ? TEXT : scoreColor(score), colors[WARM], saves < 0 ? ORANGE : GREEN };
        double y0 = base + 26, rows = (top + h - 18 - y0) / 6;
        for (int i = 0; i < 6; i++) row(x + 34, y0 + rows * (i + 0.5) + 10, lw - 68, what[i], v[i], color[i]);
        double x2 = x + lw + 20, w2 = w - lw - 20;
        card(x2, top, w2, h, 28);
        p.text("Gas each month, " + Unit.gas(), x2 + 34, top + 56, 30, Pen.REGULAR, Pen.LEFT, DIM);
        double by = top + h - 92, tall = by - top - 150, slot = (w2 - 60) / 6, most = Unit.us ? 60 : 6;
        Trip[] m = new Trip[6];
        int start = months < 6 ? 0 : months - 5; // the last six, or the six up to the one shown
        for (int i = 0; i < 6; i++) { m[i] = sum(drives, month(today, start + 5 - i), month(today, start + 4 - i)); if (!Double.isNaN(bars(m[i]))) most = Math.max(most, bars(m[i])); }
        p.line(x2 + 30, by, x2 + w2 - 30, by, 2, groove());
        for (int i = 0; i < 6; i++) {
            int back = start + 5 - i;
            double mx = x2 + 30 + slot * (i + 0.5), g = bars(m[i]), bh = Double.isNaN(g) ? 8 : Math.max(8, tall * g / most);
            boolean on = back == months;
            p.box(mx - 42, by - bh, 84, bh, 12, Double.isNaN(g) ? LINE : on ? colors[GAS] : colors[GAS] & 0xffffff | 0x73000000);
            p.text(gas(m[i].gas()), mx, by - bh - 14, 30, Pen.BOLD, Pen.CENTER, Double.isNaN(g) ? FAINT : TEXT);
            p.text(new SimpleDateFormat("MMM", Locale.US).format(new Date(month(today, back))), mx, by + 38, 28, on ? Pen.BOLD : Pen.REGULAR, Pen.CENTER, on ? TEXT : DIM);
            if (m[i].km > 0.1) p.text(far(m[i].km, 0), mx, by + 68, 22, Pen.REGULAR, Pen.CENTER, DIM);
            if (back <= oldest) spot(mx - slot / 2, top + 70, slot, h - 70, MONTH, back);
        }
    }
    private static double bars(Trip t) { return Unit.us ? Math.min(120, Unit.gas(t.gas())) : t.gas(); }
    /** against the month before, when that had some driving too */
    private static String than(Trip t, Trip b) {
        if (t.km < 20 || b.km < 20 || Double.isNaN(t.gas()) || Double.isNaN(b.gas())) return "";
        long d = Math.round((t.gas() / b.gas() - 1) * 100);
        return d == 0 ? "" : ", " + Math.abs(d) + "% " + (d < 0 ? "less" : "more");
    }

    /** brightness and holidays, small, beside each other */
    private void lastTwo(double x, double y, double w, double gap, double h, String level) {
        card(x, y, w, h, 24); card(x + w + gap, y, w, h, 24);
        p.text("Brightness", x + 30, y + h / 2 + 12, 32, Pen.BOLD, Pen.LEFT, TEXT);
        double bx = x + w - 312, cy = y + h / 2;
        String v = level.equals("Car's own") ? "Car's" : level;
        for (int i = 0; i < 2; i++) {
            double at = bx + i * 210, c = at + 40;
            p.box(at, cy - 30, 80, 60, 18, well());
            p.line(c - 12, cy, c + 12, cy, 5, TEXT);
            if (i == 1) p.line(c, cy - 12, c, cy + 12, 5, TEXT);
            spot(at - 10, cy - 44, 100, 88, LEVEL, i == 0 ? -1 : 1);
        }
        p.text(v, bx + 145, cy + 12, 34, Pen.BOLD, Pen.CENTER, TEXT);
        x += w + gap;
        String next = Style.next(Calendar.getInstance(), country());
        p.text("Holidays", x + 30, y + h / 2 - 3, 32, Pen.BOLD, Pen.LEFT, TEXT);
        p.text(next, x + 30, y + h / 2 + 29, fit(next, 24, w - 310), Pen.REGULAR, Pen.LEFT, DIM);
        choice(x + w - 262, y + h / 2, 240, new String[] { "Off", "On" }, holidays ? 1 : 0, DAYS, accent());
    }

    private void livePage(double x, double w, double top) {
        p.text("Hybrid Coach " + VERSION, 1880, 69, 28, Pen.REGULAR, Pen.RIGHT, DIM);
        double gap = 12, all = H - top - (H < 660 ? 20 : 30), h = (all - 4 * gap) / 5, pw = 440, lw = w - pw - 20, y = top, right = x + lw - 24;
        setting(x, y, lw, h, "Layout", new String[] { "The gauge, and cards beside it", "The gauge between two rows of cards", "Two big gauges", "Nothing but the gauge" }[layout]);
        choice(right - 700, y + h / 2, 700, LAYOUTS, layout, LAYOUT, accent());
        y += h + gap;
        setting(x, y, lw, h, "Big number", "In the middle of the main gauge");
        picker(right, y + h / 2, main == NONE ? "None" : called(main), 6, false);
        y += h + gap;
        boolean not = layout == MIDDLE;
        setting(x, y, lw, h, "Second gauge", not ? "There's no room for it in this layout" : th == Theme.CUBE ? "The other cube" : layout == PAIR ? "The one on the right" : "A small one beside the main one");
        if (!not) picker(right, y + h / 2, layout == PAIR && second == NONE ? called(second()) : second == NONE ? "Off" : called(second), 7, false);
        y += h + gap;
        setting(x, y, lw, h, "Cards", layout == ALONE ? "None in this layout" : layout == PAIR ? "Three, between the gauges" : "What each of them shows");
        if (layout != ALONE) picker(right, y + h / 2, "Choose", 0, true);
        if (layout == BESIDE) choice(right - 300 - 16 - 330, y + h / 2, 330, new String[] { "Gas first", "Electric" }, electric ? 1 : 0, FIRST, electric ? colors[ELEC] : colors[GAS]);
        y += h + gap;
        boolean cube = th == Theme.CUBE;
        setting(x, y, lw, h, "Power band", cube ? "Not on Cube" : "Charge, eco and power on the dial, like the car's own");
        choice(right - 300, y + h / 2, 300, new String[] { "Off", "On" }, band ? 1 : 0, BAND, accent());
        preview(x + lw + 20, top, pw, all);
    }

    /** a button with what's picked on it, that opens the choice */
    private void picker(double right, double cy, String is, int at, boolean plain) {
        double w = 300;
        p.box(right - w, cy - 33, w, 66, 33, well());
        p.text(is, right - w / 2 - 12, cy + 10, room(is, 28, Pen.BOLD, w - 90), Pen.BOLD, Pen.CENTER, plain ? TEXT : accent());
        p.line(right - 40, cy - 10, right - 30, cy, 4, TEXT); p.line(right - 30, cy, right - 40, cy + 10, 4, TEXT);
        spot(right - w - 6, cy - 48, w + 12, 96, CARDS, at);
    }

    private static final String[] TELL = { "", "", "", "", "", "", "Amber on black, like a night drive in the nineties", "Pink light over a purple sea", "Northern lights over a dark forest", "Ivory and gold, like a watch",
            "Nothing but black and white", "Lime blocks, like a dashboard from the eighties", "Your own colours and parts" };
    private void themePage(double x, double w, double top) {
        if (demo) { demoPage(x, top, w, H - top - 30); return; }
        if (workshop) { workshop(x, w, top); return; }
        if (setup <= 0) p.text("Hybrid Coach " + VERSION, 1880, 69, 28, Pen.REGULAR, Pen.RIGHT, DIM);
        int code = now == null ? -1 : now.look, is = shown();
        double h = Math.min(100, H * 0.145), half = (w - 14) / 2, x2 = x + half + 14;
        card(x, top, half, h, 24);
        p.text("Match my cluster", x + 28, top + h / 2 - 5, 32, Pen.BOLD, Pen.LEFT, TEXT);
        String tell = !match ? "Changes when the car's own screen does" : code < 0 ? "The car isn't saying which one it shows" : themeFor(code) == 0 ? "Tap the one your cluster shows now" : "Now " + Theme.NAMES[themeFor(code)] + ". Tap another to change that";
        p.text(tell, x + 28, top + h / 2 + 29, room(tell, 24, Pen.REGULAR, half - 28 - 410), Pen.REGULAR, Pen.LEFT, DIM);
        button(x + half - 396, top + h / 2, 150, "See how", DEMO, 1);
        choice(x + half - 230, top + h / 2, 210, new String[] { "Off", "On" }, match ? 1 : 0, MATCH, accent());
        card(x2, top, half, h, 24);
        p.text(Theme.NAMES[is], x2 + 28, top + h / 2 - 5, 32, Pen.BOLD, Pen.LEFT, TEXT);
        String about = is == Theme.SMART ? "Dark follows the headlights on Auto" : Theme.skin(is) ? TELL[is] : is == Theme.ORIGINAL ? "Where Hybrid Coach began" : "Goes with the car's own screen";
        double room = is == Theme.SMART ? 390 : is == Skin.OWN ? 290 : 50;
        p.text(about, x2 + 28, top + h / 2 + 29, room(about, 24, Pen.REGULAR, half - room), Pen.REGULAR, Pen.LEFT, DIM);
        if (is == Theme.SMART) choice(x2 + half - 350, top + h / 2, 330, new String[] { "Light", "Dark", "Auto" }, smart, SMARTS, accent());
        if (is == Skin.OWN && setup <= 0) button(x2 + half - 240, top + h / 2, 220, "Change it", WORKSHOP, 1);
        double gap = 12, y = top + h + gap, cw = (w - 5 * gap) / 6, ch = (H - y - (H < 660 && setup <= 0 ? 20 : 30) - gap) / 2, look = Math.min(cw - 24, ch - 52);
        onPage.to(is);
        for (int n = 0; n < Theme.ORDER.length; n++) {
            final int i = Theme.ORDER[n], as = drawn(i);
            double cx = x + n % 6 * (cw + gap), cy = y + n / 6 * (ch + gap);
            card(cx, cy, cw, ch, 24);
            if (i == is) p.rim(cx + 2, cy + 2, cw - 4, ch - 4, 22, 4, accent(), accent());
            Pen d = new Shift(p, cx + cw / 2, cy + (ch - 40) / 2 + 2, look / 640);
            int[] own = Theme.skin(i) ? sets[i - Skin.FIRST] : classic;
            int e = Theme.skin(i) || i != Theme.ECO && i != Theme.CUBE || !isBlue(own[ELEC]) ? own[ELEC] : i == Theme.ECO ? ECO_AQUA : 0xff4fe4ff;
            double q = i == is ? onPage.at() : 1, b = i == Theme.CUBE && q < 1 ? Morph.coming(q, false) : 1;
            if (i == 0) { d.arc(0, 0, 262, 40, 135, 270, LINE); d.arc(0, 0, 262, 40, 135, 135, e); d.arc(0, 0, 205, 12, 135, 270, 0xff1a212c); d.arc(0, 0, 205, 12, 135, 75, 0xffc6d0dd); }
            else if (i == Theme.CUBE) { d.layer("pick4", b < 1 ? Morph.glass(b) : 1, -335, -335, 670, 670, new Pen.Drawing() { @Override public void on(Pen w) { Theme.waves(new Shift(w, 335, 480, 1), 300, 260, 1.3); Theme.cube(new Shift(w, 335, 290, 1), 172); } }); Theme.edge(new Shift(d, 0, -45, 1), 172, 0.5 * Morph.bar(b), Double.NaN, b < 1 ? Double.NaN : 0.42, e, e, own[MARK]); }
            else { d.layer("pick" + Theme.name(as), 1, -335, -335, 670, 670, new Pen.Drawing() { @Override public void on(Pen w) { Theme.dial(new Shift(w, 335, 335, 1), as, false); } }); Theme.hands(d, as, 0.5, 0.28, 0.42, e, e, own[MARK], false); }
            if (q < 1) { onPage.go(); if (i == Theme.CUBE) Morph.build(new Shift(d, 0, -45, 1), 172, b, 270, 0, 45); else Morph.play(i == 0 ? new Shift(d, 0, 0, 262.0 / Theme.R) : d, as, q); }
            if (i != Theme.CUBE) d.text("58", 0, 58, 165, Theme.weight(as), Pen.CENTER, i == 0 ? TEXT : Theme.ink(as));
            else Theme.number(d, "58", 0, 12, 200, b < 1 ? Morph.bar(b) : 1);
            p.text(Theme.NAMES[i], cx + cw / 2, cy + ch - 15, 27, Pen.BOLD, Pen.CENTER, i == is ? TEXT : DIM);
            spot(cx - gap / 2, cy - gap / 2, cw + gap, ch + gap, THEME, i);
        }
    }

    // ---- a little film of what Match my cluster does, and that a tap makes it stick

    private static final String DEMO_NAME = "It changes with your car", DEMO_ABOUT = "This is Match my cluster. You can pick what each drive mode looks like";
    private static final double FILM = 14; // s
    private static final int[] CHIPS = { 6, 7, 8, 9 };
    private boolean demo, demoSeen;
    private long demoAt;
    private static double soft(double t, double from, double takes) { return Morph.ramp(t, from, from + takes); }
    private void demoPage(double x, double top, double w, double h) {
        making = System.currentTimeMillis();
        double t = (making - demoAt) / 1000.0 % FILM;
        // when the mode button is pressed, and what comes of it: the cluster at once, this app a bit later
        double[] press = { 1.3, 8.4, 10.7 };
        int[] mode = { Theme.SMART, Theme.ECO, Theme.SPORT, Theme.ECO }, app = { Theme.SMART, Theme.ECO, 8, Theme.SPORT, 8 };
        double[] shows = { press[0] + 0.9, 5.6, press[1] + 0.9, press[2] + 0.9 };
        int part = t < 4 ? 0 : t < 7.4 ? 1 : 2;
        String[] say = { "Press your drive mode button. Your cluster changes, and Hybrid Coach follows", "Want Eco to look different? Tap another theme", "It remembers. Eco is Aurora every time now, and Sport is still Sport" };
        double cy = top + 26;
        for (int i = 0; i < 3; i++) {
            p.box(x + i * 56, cy - 22, 44, 44, 22, i == part ? accent() : well());
            p.text("" + (i + 1), x + i * 56 + 22, cy + 9, 26, Pen.BOLD, Pen.CENTER, i == part ? BG : DIM);
        }
        p.text(say[part], x + 188, cy + 11, room(say[part], 32, Pen.BOLD, w - 190), Pen.BOLD, Pen.LEFT, TEXT);
        double y = top + 66, ph = h - 66, gap = 56, bw = 270, cw = 270, sw = (w - bw - cw - 3 * gap) / 2, x1 = x + bw + gap, x2 = x1 + sw + gap, x3 = x2 + sw + gap, mid = y + ph / 2;
        // the button
        double down = 0;
        int n = 0;
        for (int i = 0; i < 3; i++) { down = Math.max(down, soft(t, press[i] - 0.22, 0.14) * (1 - soft(t, press[i] + 0.1, 0.2))); if (t >= press[i] + 0.1) n = i + 1; }
        card(x, y, bw, ph, 26);
        double k = 1 - 0.05 * down, uw = 190 * k, uh = 104 * k, ux = x + bw / 2, uy = mid - 40;
        p.box(ux - 103, uy - 60, 206, 120, 30, 0xff05070a);
        p.fade(ux - uw / 2, uy - uh / 2, uw, uh, 24, down > 0.3 ? 0xff20252d : 0xff363d48, 0xff14181e);
        p.rim(ux - uw / 2, uy - uh / 2, uw, uh, 24, 2, 0x70ffffff, 0x18ffffff);
        p.text("DRIVE", ux, uy - 3, 28 * k, Pen.BOLD, Pen.CENTER, 0xffeef2f7);
        p.text("MODE", ux, uy + 28, 28 * k, Pen.BOLD, Pen.CENTER, 0xffeef2f7);
        p.text("In your car", ux, y + ph - 22, 27, Pen.REGULAR, Pen.CENTER, DIM);
        // the two screens
        double sq = n == 0 ? 1 : (t - press[n - 1] - 0.1) / 0.9;
        screenOf(x1, y, sw, ph, "Your cluster", mode[n], n == 0 ? mode[0] : mode[n - 1], sq, false);
        int m = 0;
        for (int i = 0; i < 4; i++) if (t >= shows[i]) m = i + 1;
        screenOf(x2, y, sw, ph, "Hybrid Coach", app[m], m == 0 ? app[0] : app[m - 1], m == 0 ? 1 : (t - shows[m - 1]) / 0.9, t > shows[1] && app[m] == 8);
        // what goes from one to the next
        for (int i = 0; i < 3; i++) { beam(x + bw, x1, mid, (t - press[i]) / 0.35); beam(x1 + sw, x2, mid, (t - press[i] - 0.45) / 0.45); }
        beam(x3, x2 + sw, mid, (t - shows[1] + 0.4) / 0.4);
        // some themes to tap
        card(x3, y, cw, ph, 26);
        double cell = Math.min((cw - 24) / 2, (ph - 56) / 2), ty = y + 10 + (ph - 56 - 2 * cell) / 2, tap = soft(t, 4.9, 0.14) * (1 - soft(t, 5.25, 0.2));
        double fx = 0, fy = 0;
        for (int i = 0; i < 4; i++) {
            double ax = x3 + cw / 2 + (i % 2 == 0 ? -0.5 : 0.5) * cell, ay = ty + (i / 2 + 0.5) * cell;
            boolean it = CHIPS[i] == 8;
            if (it) { fx = ax; fy = ay; }
            small(ax, ay, cell / 2 - 9 - (it ? 4 * tap : 0), CHIPS[i]);
            if (it && app[m] == 8 && t >= shows[1] - 0.2) p.rim(ax - cell / 2 + 3, ay - cell / 2 + 3, cell - 6, cell - 6, 18, 4, accent(), accent());
        }
        p.text("The themes here", x3 + cw / 2, y + ph - 22, 27, Pen.REGULAR, Pen.CENTER, DIM);
        // the finger
        for (int i = 0; i < 3; i++) finger(ux, uy + 34, t, press[i] - 0.05);
        finger(fx, fy + 8, t, 5.05);
    }
    /** a screen with its dial: the one before, then the next one the way it switches in the car */
    private void screenOf(double x, double y, double w, double h, String name, final int is, int was, double q, boolean kept) {
        card(x, y, w, h, 26);
        double r = Math.min(w / 2 - 24, (h - 74) / 2), cx = x + w / 2, cy = y + 16 + r;
        Pen d = new Shift(p, cx, cy, r / 316);
        boolean on = q < 1 && q >= 0;
        double f = on ? Morph.fresh(is, q) : 1;
        if (f < 1) face(d, was, 1);
        if (f > 0) face(d, is, f);
        if (on) Morph.play(d, is, q);
        int see = f > 0.5 ? is : was;
        int[] own = Theme.skin(see) ? sets[see - Skin.FIRST] : classic;
        Theme.hands(d, see, 0.42, 0.3, 0.45, own[ELEC], own[ELEC], own[MARK], true);
        d.text("52", 0, 30, 170, Theme.weight(see), Pen.CENTER, Theme.ink(see));
        d.text(Unit.speed(), 0, 86, 40, Pen.REGULAR, Pen.CENTER, Theme.SOFT[see]);
        double by = y + h - 22;
        String what = Theme.NAMES[see], all = name + ":  ";
        double wide = p.width(all, 27, Pen.REGULAR) + p.width(what, 29, Pen.BOLD), x0 = cx - wide / 2;
        p.text(all, x0, by, 27, Pen.REGULAR, Pen.LEFT, DIM);
        p.text(what, x0 + wide, by, 29, Pen.BOLD, Pen.RIGHT, kept && see == is ? GREEN : TEXT);
    }
    private void face(Pen d, final int t, double see) { d.layer("film" + Theme.name(t), see, -335, -335, 670, 670, new Pen.Drawing() { @Override public void on(Pen w) { Theme.dial(new Shift(w, 335, 335, 1), t, true); } }); }
    private void small(double x, double y, double r, final int t) {
        Pen d = new Shift(p, x, y, r / 316);
        d.layer("chip" + Theme.name(t), 1, -335, -335, 670, 670, new Pen.Drawing() { @Override public void on(Pen w) { Theme.dial(new Shift(w, 335, 335, 1), t, false); } });
        int[] own = sets[t - Skin.FIRST];
        Theme.hands(d, t, 0.5, 0.28, 0.42, own[ELEC], own[ELEC], own[MARK], false);
    }
    /** a light that runs from one box to the next. from can be on the right */
    private void beam(double from, double to, double y, double q) {
        if (q <= 0 || q >= 1.6) return;
        double go = Math.min(1, q), a = q > 1 ? 1 - (q - 1) / 0.6 : 1, x = from + (to - from) * go;
        int c = accent() & 0xffffff;
        p.line(from, y, x, y, 14, (int) (60 * a) << 24 | c);
        p.line(from, y, x, y, 5, (int) (255 * a) << 24 | c);
    }
    /** a fingertip that comes from below, touches at this moment, and goes */
    private void finger(double x, double y, double t, double at) {
        double a = soft(t, at - 0.75, 0.3) * (1 - soft(t, at + 0.35, 0.35));
        if (a <= 0.01) return;
        double far = 70 * (1 - soft(t, at - 0.75, 0.65)) + 50 * soft(t, at + 0.2, 0.5), ring = (t - at) / 0.5;
        if (ring > 0 && ring < 1) p.arc(x, y, 24 + 46 * ring, 6 * (1 - ring) + 1, 0, 360, (int) (200 * (1 - ring)) << 24 | 0xffffff);
        double fy = y + far;
        p.fade(x - 27, fy - 27, 54, 150, 27, (int) (235 * a) << 24 | 0xf3cdb2, 0x00d9a88a);
        p.box(x - 15, fy - 21, 30, 32, 14, (int) (150 * a) << 24 | 0xffeee2);
    }

    // ---- the owner's own theme

    private boolean workshop;
    private final Random chance = new Random();
    /** parts that go together, two colours that aren't neighbours */
    private void dice() {
        made[0] = chance.nextInt(64); made[1] = chance.nextInt(5) == 0 ? Wheel.WHITE : (made[0] + 9 + chance.nextInt(46)) % 64;
        for (int i = 0; i < Skin.PARTS.length; i++) made[2 + i] = chance.nextInt(Skin.CAN[i].length);
        if (made[2] != Skin.SCREEN && chance.nextInt(3) > 0) made[5] = Skin.FULL; // blocks look best on their own dial
        if (made[2] == Skin.SCREEN) { made[5] = Skin.BLOCKS; if (made[4] == Skin.WEDGES) made[4] = Skin.NO_MARKS; }
    }
    private void workshop(double x, double w, double top) {
        p.text(shown() == Skin.OWN ? "" : "Your cluster picks another theme now", 1880, 69, 24, Pen.REGULAR, Pen.RIGHT, DIM);
        final double all = H - top - (H < 660 ? 20 : 30), pw = 470, gap = 10, rx = x + pw + 16, rw = w - pw - 16, h = (all - 4 * gap) / 5;
        // how it comes out
        final double mid = pw / 2, dy = (all - 84) / 2, k = Math.min(mid - 16, dy - 14) / Theme.R;
        p.layer("own" + Theme.name(Skin.OWN), 1, x, top, pw, all, new Pen.Drawing() { @Override public void on(Pen q) { Theme.scene(q, Skin.OWN, pw, all, mid); Theme.dial(new Shift(q, mid, dy, k), Skin.OWN, true); } });
        p.rim(x, top, pw, all, 6, 2, LINE, LINE);
        Pen d = new Shift(p, x + mid, top + dy, k);
        int[] own = sets[Skin.OWN - Skin.FIRST];
        double go = 0.55 + 0.2 * Math.sin(System.currentTimeMillis() / 1400.0);
        Theme.hands(d, Skin.OWN, go, go * 0.7, 0.45, go > 0.6 ? own[GAS] : own[ELEC], own[ELEC], own[MARK], true);
        d.text(go > 0.6 ? "Gas + electric" : "Electric", 0, -104, 38, Pen.BOLD, Pen.CENTER, Theme.onDial(Skin.OWN, own[ELEC]));
        d.text("72", 0, 47, 151, Theme.weight(Skin.OWN), Pen.CENTER, Theme.ink(Skin.OWN));
        d.text(Unit.speed(), 0, 92, 34, Pen.REGULAR, Pen.CENTER, Theme.SOFT[Skin.OWN]);
        making = System.currentTimeMillis();
        double by = top + all - 40, bw = (pw - 24 - 2 * 8) / 3;
        String[] names = { "Surprise me", "Start over", "Done" };
        int[] does = { 2, 3, 0 };
        for (int i = 0; i < 3; i++) {
            double bx = x + 12 + i * (bw + 8);
            p.box(bx, by - 28, bw, 56, 28, i == 2 ? Theme.ACCENT[Skin.OWN] : 0xd0000000);
            p.text(names[i], bx + bw / 2, by + 9, room(names[i], 25, Pen.BOLD, bw - 16), Pen.BOLD, Pen.CENTER, i == 2 ? BG : TEXT);
            spot(bx - 4, by - 46, bw + 8, 88, WORKSHOP, does[i]);
        }
        // its colours
        double y = top, half = (rw - gap) / 2;
        for (int i = 0; i < 2; i++) {
            double cx = rx + i * (half + gap);
            card(cx, y, half, h, 22);
            p.text(i == 0 ? "Light" : "Second", cx + 22, y + h / 2 + 10, 28, Pen.BOLD, Pen.LEFT, TEXT);
            colourBar(cx + 132, y + h / 2, half - 142, made[i], 40 + i, h);
        }
        y += h + gap;
        // its parts: the dial has a row of its own, the others share
        int[][] rows = { { 0 }, { 1, 2 }, { 3, 4 }, { 5, 6 } };
        for (int[] row : rows) {
            double rowW = (rw - (row.length - 1) * gap) / row.length;
            for (int c = 0; c < row.length; c++) {
                int at = row[c], n = Skin.CAN[at].length;
                double cx = rx + c * (rowW + gap), in = 146, cw = (rowW - in - 12) / n, bh = Math.min(62, h - 16), cy = y + h / 2;
                card(cx, y, rowW, h, 22);
                p.text(Skin.PARTS[at], cx + 20, cy + 9, 26, Pen.BOLD, Pen.LEFT, TEXT);
                p.box(cx + in, cy - bh / 2, rowW - in - 12, bh, bh / 2, well());
                p.box(cx + in + made[2 + at] * cw + 4, cy - bh / 2 + 4, cw - 8, bh - 8, (bh - 8) / 2, accent());
                for (int i = 0; i < n; i++) {
                    p.text(Skin.CAN[at][i], cx + in + (i + 0.5) * cw, cy + 9, room(Skin.CAN[at][i], 25, Pen.BOLD, cw - 20), Pen.BOLD, Pen.CENTER, made[2 + at] == i ? BG : DIM);
                    spot(cx + in + i * cw, y, cw, h, MAKE, at * 10 + i);
                }
            }
            y += h + gap;
        }
    }
    private long making;

    private void ringPage(double x, double w, double top) {
        p.text("Hybrid Coach " + VERSION, 1880, 69, 28, Pen.REGULAR, Pen.RIGHT, DIM);
        double pw = 440, lw = w - pw - 20, gap = 11, all = H - top - (H < 660 ? 20 : 30), h = (all - 5 * gap) / 6, y = top, in = Math.min(62, h - 10), right = x + lw - 14;
        String[] names = { "Shape", "Size", "Big number", "Small number", "Background", "Engine mark" };
        for (int i = 0; i < 6; i++) {
            double cy = y + h / 2;
            card(x, y, lw, h, 22);
            p.text(names[i], x + 28, cy + 10, 29, Pen.BOLD, Pen.LEFT, TEXT);
            if (i == 2 || i == 3) {
                int is = shows(look[i]);
                p.text(i == 2 ? "The one you see first" : "Under it, or beside it", x + 260, cy + 9, 25, Pen.REGULAR, Pen.LEFT, DIM);
                picker(right, cy, is == NONE ? "None" : called(is), 6 + i, false);
            } else if (i < 5) looks(x + 235, cy, lw - 249, in, i == 0 ? STYLES : i == 1 ? SIZES : BACKS, i);
            else {
                looks(x + 235, cy, 240, in, new String[] { "Off", "On" }, 5);
                p.text("Touch", x + 540, cy + 10, 29, Pen.BOLD, Pen.LEFT, TEXT);
                looks(x + 660, cy, lw - 674, in, new String[] { "Move and open", "Locked" }, 6);
            }
            y += h + gap;
        }
        floating(x + lw + 20, top, pw, all);
    }

    /** what the overlay looks like, over a made-up map */
    private void floating(double px, double top, double pw, double ph) {
        double roomH = ph - 96;
        card(px, top, pw, ph, 28);
        p.box(px + 14, top + 14, pw - 28, roomH, 20, 0xff26333c);
        double m = top + 14, mr = px + pw - 28;
        p.line(px + 28, m + roomH * 0.75, mr, m + roomH * 0.55, 22, 0xff3a4a55); p.line(px + 28, m + roomH * 0.2, mr, m + roomH * 0.3, 12, 0xff33424c);
        p.line(px + 130, m + 14, px + 190, m + roomH - 14, 12, 0xff33424c); p.line(px + 370, m + 14, px + 330, m + roomH - 14, 16, 0xff3a4a55);
        double k = Math.min(miniScale(1920), Math.min((pw - 60) / miniW(), (roomH - 20) / miniH()));
        Wire real = now; double r0 = ring, p0 = pedal;
        if (real == null || real.flow == Meter.OFF || real.flow == Meter.IDLE) { // nothing moves yet: an example
            now = Wire.parse("L 2 11 -1 0 52.00 57.00 14.00 24.00 0.02 -1.00 1 2 0 21.50 0");
            ring = 0.45; pedal = 14;
        }
        mini(new Shift(p, px + pw / 2 - miniW() * k / 2, m + roomH / 2 - miniH() * k / 2, k));
        now = real; ring = r0; pedal = p0;
        String touch = !reverseSeen ? "Go into reverse once to unlock low speed" : look[6] == 1 ? "Touches go through it" : "Drag it to move, tap it to open";
        p.text(touch, px + pw / 2, top + ph - 48, fit(touch, 25, pw - 40), Pen.REGULAR, Pen.CENTER, TEXT);
        p.text("Its colours are in the menu", px + pw / 2, top + ph - 18, 22, Pen.REGULAR, Pen.CENTER, DIM);
    }

    /** which of SHOWN this code is */
    private static int shows(int code) { for (int i = 0; i < SHOWN.length; i++) if (SHOWN[i] == code) return i; return NONE; }

    private void looks(double x, double cy, double w, double h, String[] names, int which) {
        double one = w / names.length;
        p.box(x, cy - h / 2, w, h, h / 2, well());
        p.box(x + look[which] * one + 4, cy - h / 2 + 4, one - 8, h - 8, (h - 8) / 2, accent());
        for (int i = 0; i < names.length; i++) {
            p.text(names[i], x + one * (i + 0.5), cy + 9, fit(names[i], 25, one - 16), Pen.BOLD, Pen.CENTER, i == look[which] ? BG : DIM);
            spot(x + one * i, cy - h / 2 - 6, one, h + 12, LOOK, which * 100 + i);
        }
    }

    // ---- the small ring

    /** one of SHOWN: the number and its unit */
    private String[] shown(int what) {
        Trip t = current == null ? null : live && !drives.isEmpty() ? drives.get(drives.size() - 1) : current;
        switch (what) {
            case 0: return new String[] { pct(now.soc), "" };
            case 1: return new String[] { num(Unit.dist(now.speed), 0), Unit.speed() };
            case 2: return new String[] { left(), Unit.km() };
            case 3: return new String[] { t == null ? "–" : gas(t.gas()), Unit.gasShort() };
            case 4: return new String[] { t == null ? "–" : pct(t.evShare()), "EV" };
            case 5: return new String[] { t == null ? "–" : num(t.score(heat), 0), "pts" };
            case 7: return new String[] { show(RECOVERED).v, "regen" };
            case 8: return new String[] { show(MOTOR).v, "motor" };
            case 9: return new String[] { show(PEDAL).v, "pedal" };
            case 10: return new String[] { show(FORCE).v, "g" };
            case 11: return new String[] { show(FUEL).v, "fuel" };
            case 12: return new String[] { show(SMALL_BATTERY).v, "12 V" };
            case 13: return new String[] { show(DISTANCE).v, Unit.km() };
            case 14: return new String[] { show(TIME).v, "min" };
            case 15: return new String[] { show(ELEC_USE).v, "kWh" };
            case 16: return new String[] { racing(), "best" };
            case 17: return new String[] { show(BRAKING).v, "brake" };
            case STARTS: return new String[] { show(what).v, "starts" };
            case COST: return new String[] { show(what).v, "" };
            case ENGINE_TEMP: return new String[] { show(what).v, "engine" };
            case RPM: return new String[] { show(what).v, "rpm" };
            case AVERAGE: return new String[] { show(what).v, "avg" };
            case TOP: return new String[] { show(what).v, "top" };
            case EV_KM: return new String[] { show(what).v, Unit.km() + " EV" };
            case LONGEST: return new String[] { show(what).v, Unit.km() + " EV" };
            case GAS_USED: return new String[] { show(what).v, Unit.l() };
            case SAVED: return new String[] { show(what).v, "saved" };
            case ENGINE_MIN: return new String[] { show(what).v, "min" };
            case ODOMETER: return new String[] { show(what).v, Unit.km() };
            case POWER: return new String[] { show(what).v, "kW" };
            case KWH: return new String[] { show(what).v, "kWh" };
            case CLOCK: return new String[] { show(what).v, show(what).under };
            case LITRES: return new String[] { show(what).v, Unit.l() };
            case COST_100: return new String[] { show(what).v, "/100" };
            case CO2: return new String[] { show(what).v, "CO2" };
            case STREAK: return new String[] { show(what).v, Unit.km() };
            case SINCE: return new String[] { show(what).v, now.engine ? "" : "min" };
            case HEAT_GAS: return new String[] { show(what).v, Unit.l() };
            case BACK_KWH: return new String[] { show(what).v, "kWh" };
            case STANDING: return new String[] { show(what).v, "min" };
            case CABIN: return new String[] { show(what).v, "set" };
            case TODAY_KM: case MONTH_KM: return new String[] { show(what).v, Unit.km() };
            case TODAY_GAS: case MONTH_GAS: return new String[] { show(what).v, Unit.gasShort() };
            case TODAY_COST: case MONTH_COST: return new String[] { show(what).v, "" };
            case TODAY_EV: case MONTH_EV: return new String[] { show(what).v, "EV" };
            default: return null;
        }
    }

    /** readable on anything: without a background it gets a dark edge */
    private void over(String s, double x, double base, double size, int weight, int align, int color) {
        if (look[4] < 2 && (color >> 8 & 255) > 100) for (int i = 0; i < 4; i++) p.text(s, x + (i % 2 * 2 - 1) * 2, base + (i / 2 * 2 - 1) * 2, size, weight, align, look[4] == 0 ? 0xd0000000 : 0x70000000);
        p.text(s, x, base, size, weight, align, color);
    }

    private double fitB(String s, double size, double room) {
        while (size > 14 && p.width(s, size, Pen.BOLD) > room) size--;
        return size;
    }

    /** the small thing that floats over other apps, on a sheet of miniW by miniH */
    public void mini(Pen pen) {
        Pen before = p;
        p = strong ? new Strong(pen) : pen;
        gather();
        dress();
        int own = colors[ELEC];
        mt = drawn(shown());
        colors[ELEC] = electricIn(mt);
        if (now != null) {
            int f = now.flow, c = flowColor(f), c2 = flowColor2(f), back = look[4] == 0 ? 0 : (look[4] == 1 ? 0x8c000000 : 0xee000000) | Theme.PLATE[mt];
            double go = Math.max(0, Math.min(1, ring)), mark = Math.max(0, Math.min(1, now.limit / 60)), foot = Math.max(0, Math.min(1, pedal / 60));
            String[] a = shown(look[2]), b = shown(look[3]);
            switch (look[0]) {
                case PILL: pill(330, 120, back, c, c2, go, mark, foot, a, b); break;
                case STRIP: strip(520, 84, back, c, c2, go, mark, foot, a, b); break;
                case ORB: orb(back, c, c2, go, a, b); break;
                case TALL: tall(110, 430, back, c, c2, go, mark, foot, a, b); break;
                case NUMBER: number(back, c, c2, a, b); break;
                case ARC: half(back, c, c2, go, mark, foot, a, b); break;
                default: if (mt > 0 && look[0] == RING) little(mt, c, c2, go, mark, foot, a, b); else dial(look[0] == THIN, back, c, c2, go, mark, foot, a, b);
            }
        }
        colors[ELEC] = own;
        p = before;
    }

    private int mt; // the small ring's theme
    /** what the small ring lies on, with the theme's light along its edge */
    private void plate(final double w, final double h, final double r, int back) {
        // on silver everything is written in dark
        boolean silver = Theme.bright(mt) && back != 0;
        ink = silver ? 0xff12161b : TEXT; ink2 = silver ? 0xff30373f : 0xffc6d0dd; groove = silver ? 0x4d404858 : look[4] == 0 ? 0xa0141922 : mt == 0 ? LINE : Theme.PLATE[mt] == 0 ? 0xff2a2c31 : 0x99000000;
        if (mt == 0) { if (back != 0) p.box(0, 0, w, h, r, back); return; }
        if (back != 0) {
            final int t = mt;
            p.layer("plate" + Theme.name(t) + " " + (int) w, look[4] == 2 ? 1 : silver ? 0.75 : 0.62, 0, 0, w, h, new Pen.Drawing() { @Override public void on(Pen q) { Theme.plate(q, t, w, h, r); } });
            return;
        }
        p.rim(3, 3, w - 6, h - 6, r - 3, 6, 0x59000000, 0x59000000); // seen on a light map too
        p.rim(1.5, 1.5, w - 3, h - 3, r - 1.5, 3, Theme.a(Theme.ACCENT[mt], 0.9), Theme.a(Theme.ACCENT[mt], 0.6));
    }
    private int ink = TEXT, ink2 = 0xffc6d0dd, groove = LINE;

    /** the ring as a dial or a cube, on 200 by 200 */
    private void plate(final int t, double see) { p.layer("face" + Theme.name(t), see, 0, 0, 200, 200, new Pen.Drawing() { @Override public void on(Pen q) { Theme.face(new Shift(q, 100, 100, 0.3), t, false); } }); }
    private void rim(final int t, double see) { p.layer("frame" + Theme.name(t), see, 0, 0, 200, 200, new Pen.Drawing() { @Override public void on(Pen q) { Theme.frame(new Shift(q, 100, 100, 0.3), t, false); } }); }
    private void little(int theme, int c, int c2, double go, double mark, double foot, String[] a, String[] b) {
        final int t = look[4] > 0 || !Theme.bright(theme) ? theme : theme == Theme.SMART ? Theme.SMART_DARK : theme == Skin.OWN ? Skin.TWIN + 1 : Skin.TWIN; // dark marks would get lost on a map
        double see = look[4] == 0 ? 0 : look[4] == 2 ? 1 : Theme.bright(t) ? 0.75 : 0.6;
        if (look[5] != 1) mark = Double.NaN;
        boolean unit = a != null && a[1].length() > 0;
        String s = b == null ? "" : b[0] + (b[1].length() > 0 ? " " + b[1] : "");
        if (t == Theme.CUBE) {
            if (!posing) onRing.to(t);
            double q = posing ? 1 : onRing.at(), up = Morph.coming(q, false), fresh = q < 1 ? Morph.fresh(t, q) : 1;
            if (q < 1 && onRing.from > 0) { if (see > 0) plate(onRing.from, see * (1 - fresh)); rim(onRing.from, 1 - fresh); Morph.dim(new Shift(p, 100, 100, 0.3), onRing.from, t, q * (1 - fresh)); }
            if (see > 0) p.layer("night", see * fresh, 0, 0, 200, 200, new Pen.Drawing() { @Override public void on(Pen q) { Theme.night(q, 100, 200, 200, 82, 96, 36); } });
            p.layer("little" + t, up < 1 ? Morph.glass(up) : 1, 0, 0, 200, 200, new Pen.Drawing() { @Override public void on(Pen q) { Theme.waves(new Shift(q, 100, 142, 1), 98, 78, 0.5); Theme.cube(new Shift(q, 100, 80, 1), 49); } });
            if (see > 0) p.rim(1.5, 1.5, 197, 197, 34.5, 2, faint(0x6f8dff, 0.56 * fresh), faint(0x6f8dff, 0.25 * fresh));
            if (q < 1) { onRing.go(); Morph.build(new Shift(p, 100, 80, 1), 49, up, 88, 0, 20); }
            Theme.edge(new Shift(p, 100, 80, 1), 49, go * Morph.bar(up), Double.NaN, up < 1 ? Double.NaN : mark, c, c2, colors[MARK]);
            if (a != null) { // and what it is, just above the floor and its bar
                double z = fitB(a[0], 46, 88);
                Theme.number(p, a[0], 100, 66 + z * 0.35, z, Morph.bar(up));
                String what = unit ? a[1] : "battery";
                if (up > 0.85) over(what, 100, 106, fitB(what, 17, 60), Pen.BOLD, Pen.CENTER, 0xffffffff);
            }
            if (up > 0.85) over(s, 100, 188, fitB(s, 21, 150), Pen.BOLD, Pen.CENTER, 0xffc6e6ff);
            return;
        }
        if (!posing) onRing.to(t);
        double q = posing ? 1 : onRing.at(), late = Morph.after(onRing.from, q), fresh = q < 1 ? Morph.fresh(late) : 1;
        if (q < 1 && onRing.from != 0 && onRing.from != Theme.CUBE) { if (see > 0) plate(onRing.from, see * (1 - fresh)); rim(onRing.from, 1 - fresh); if (!plain(onRing.from, t)) Morph.dim(new Shift(p, 100, 100, 0.3), onRing.from, t, Math.min(q, 1) * (1 - fresh)); }
        if (see > 0) plate(t, q < 1 ? see * fresh : see);
        rim(t, fresh);
        if (q < 1 && onRing.from == Theme.CUBE) { // the cube folds back into a ring
            double up = Morph.going(q);
            if (see > 0) p.layer("night", see * (1 - fresh), 0, 0, 200, 200, new Pen.Drawing() { @Override public void on(Pen w) { Theme.night(w, 100, 200, 200, 82, 96, 36); } });
            p.layer("little" + Theme.CUBE, Morph.glass(up), 0, 0, 200, 200, new Pen.Drawing() { @Override public void on(Pen w) { Theme.waves(new Shift(w, 100, 142, 1), 98, 78, 0.5); Theme.cube(new Shift(w, 100, 80, 1), 49); } });
            Morph.build(new Shift(p, 100, 80, 1), 49, up, 88, 0, 20);
            Theme.edge(new Shift(p, 100, 80, 1), 49, go * Morph.bar(up), Double.NaN, Double.NaN, c, c2, colors[MARK]);
            if (a != null) { double big = fitB(a[0], 46, 88); Theme.number(p, a[0], 100, 66 + big * 0.35, big, Morph.bar(up)); }
        }
        if (q < 1) { onRing.go(); if (!plain(onRing.from, t)) Morph.play(new Shift(p, 100, 100, 0.3), t, late); }
        if (q < 1 && onRing.from == Theme.CUBE && late < Morph.ink(onRing.from, t)) return; // its number went down with the cube
        final int k = q < Morph.ink(onRing.from, t) && onRing.from != 0 && onRing.from != Theme.CUBE ? onRing.from : t; // whose ink
        if (band) {
            double at = needle(now.flow), edge = bandEdge();
            Pen d = new Shift(p, 100, 100, 0.3);
            Theme.band(d, k, at, edge, 38, bandColors(), c2, c, false);
            Theme.hands(d, k, 0, (at - 135) / 270, Double.isNaN(mark) ? mark : (edge - 135) / 270, c, c2, colors[MARK], false);
        } else Theme.hands(new Shift(p, 100, 100, 0.3), k, go, foot, mark, c, c2, colors[MARK], false);
        if (a != null) {
            double z = fitB(a[0], 45, 102);
            write(k, a[0], (b == null ? 100 : unit ? 92 : 96) + z * 0.35, z, Theme.stout(k), Theme.ink(k));
            if (unit) write(k, a[1], b == null ? 134 : 122, 15, Pen.BOLD, k == Theme.SMART ? 0xff30373f : Theme.bright(k) ? 0xff43351c : 0xffc6d0dd);
        }
        write(k, s, a == null ? 107 : unit ? 142 : 138, fitB(s, 20, unit ? 74 : 86), Pen.BOLD, k == Theme.SMART ? 0xff1f252b : Theme.bright(k) ? 0xff33260f : a == null ? TEXT : 0xffd5dde6);
    }
    /** in the middle; light letters get a dark edge where the map shows through */
    private void write(int t, String s, double base, double size, int weight, int color) {
        if (Theme.bright(t)) p.text(s, 100, base, size, weight, Pen.CENTER, color); else over(s, 100, base, size, weight, Pen.CENTER, color);
    }

    private void dial(boolean thin, int back, int c, int c2, double go, double mark, double foot, String[] a, String[] b) {
        double r = thin ? 90 : 82, t = thin ? 8 : 17, sweep = 270 * go;
        plate(200, 200, 100, back);
        if (!thin && band) {
            Pen d = new Shift(p, 100, 100, r / Theme.TRACK);
            double at = needle(now.flow), edge = bandEdge();
            Theme.band(d, 0, at, edge, 50, bandColors(), c2, c, false);
            if (look[5] == 1) tickOn(d, edge, 15, colors[MARK]);
            tickOn(d, at, 17, 0xffffffff);
        } else p.arc(100, 100, r, t, 135, 270, look[4] == 0 ? 0x90141922 : groove);
        if (!(band && !thin) && sweep > 2) { p.arc(100, 100, r, t, 135, sweep, c2); if (c2 != c) p.arc(100, 100, r, t, 135, sweep / 2, c); }
        double in = thin ? 0 : 64;
        if (!thin && !band) {
            p.arc(100, 100, in, 5, 135, 270, look[4] == 0 ? 0x70141922 : mt == 0 ? 0xff1a212c : groove);
            if (foot > 0.01) p.arc(100, 100, in, 5, 135, 270 * foot, foot > mark ? colors[GAS] : ink2);
        }
        if (look[5] == 1 && (thin || !band)) {
            double q = Math.toRadians(135 + mark * 270), r1 = thin ? 76 : 56, r2 = thin ? 97 : 70;
            p.line(100 + Math.cos(q) * r1, 100 + Math.sin(q) * r1, 100 + Math.cos(q) * r2, 100 + Math.sin(q) * r2, 6, colors[MARK]);
        }
        if (a != null) {
            double z = fitB(a[0], thin ? 60 : 46, thin ? 130 : 96);
            over(a[0], 100, 100 + z * 0.35, z, Pen.BOLD, Pen.CENTER, ink);
            if (a[1].length() > 0) over(a[1], 100, 100 + z * 0.35 + 22, 18, Pen.BOLD, Pen.CENTER, ink2);
        }
        if (b != null) over(b[0] + (b[1].length() > 0 ? " " + b[1] : ""), 100, 180, fitB(b[0] + " " + b[1], 23, 104), Pen.BOLD, Pen.CENTER, a == null ? ink : ink2);
    }

    /** a bar that fills up from the left, with the foot's mark on it */
    private void bar(double x, double y, double w, double h, int c, int c2, double go, double mark, double foot) {
        p.box(x, y, w, h, h / 2, groove);
        double full = Math.max(h, w * go);
        if (go > 0.01) { p.box(x, y, full, h, h / 2, c2); if (c2 != c) p.box(x, y, full / 2, h, h / 2, c); }
        if (look[5] != 1) return;
        double fx = x + w * foot, mx = x + w * mark;
        if (foot > 0.01) p.box(fx - 3, y + h + 4, 6, 6, 3, foot > mark ? colors[GAS] : ink2);
        p.line(mx, y - 3, mx, y + h + 3, 5, colors[MARK]);
    }

    private void pill(double w, double h, int back, int c, int c2, double go, double mark, double foot, String[] a, String[] b) {
        plate(w, h, h / 2, back);
        if (c2 == c) p.box(26, 34, 26, 26, 13, c);
        else { p.box(34, 37, 22, 22, 11, c2); p.box(20, 37, 22, 22, 11, c); }
        double x = 66, end = x;
        if (a != null) { double z = fitB(a[0], 48, 130); over(a[0], x, 47 + z * 0.35, z, Pen.BOLD, Pen.LEFT, ink); end = x + p.width(a[0], z, Pen.BOLD); if (a[1].length() > 0) { over(a[1], x + p.width(a[0], z, Pen.BOLD) + 7, 47 + z * 0.35, 18, Pen.BOLD, Pen.LEFT, ink2); end += 7 + p.width(a[1], 18, Pen.BOLD); } }
        if (b != null) { String s = b[0] + (b[1].length() > 0 ? " " + b[1] : ""); over(s, w - 32, 56, fitB(s, 24, Math.min(95, w - 32 - 12 - end)), Pen.BOLD, Pen.RIGHT, ink2); }
        bar(40, 80, w - 80, 13, c, c2, go, mark, foot);
    }

    private void strip(double w, double h, int back, int c, int c2, double go, double mark, double foot, String[] a, String[] b) {
        plate(w, h, 26, back);
        double l = 28, r = w - 28;
        if (a != null) { double z = fitB(a[0], 42, 92); over(a[0], l, 42 + z * 0.35, z, Pen.BOLD, Pen.LEFT, ink); l += Math.max(96, p.width(a[0], z, Pen.BOLD) + 18); }
        if (b != null) { String s = b[0] + (b[1].length() > 0 ? " " + b[1] : ""); double z = fitB(s, 26, 104); over(s, r, 42 + z * 0.35, z, Pen.BOLD, Pen.RIGHT, ink2); r -= p.width(s, z, Pen.BOLD) + 20; }
        bar(l, 33, r - l, 18, c, c2, go, mark, foot);
    }

    /** standing up, for a side bar: the bar fills from the bottom */
    private void tall(double w, double h, int back, int c, int c2, double go, double mark, double foot, String[] a, String[] b) {
        plate(w, h, 34, back);
        double m = w / 2, top = 26, low = h - 26;
        if (a != null) {
            double z = fitB(a[0], 44, 90);
            over(a[0], m, 58, z, Pen.BOLD, Pen.CENTER, ink);
            if (a[1].length() > 0) over(a[1], m, 80, 18, Pen.BOLD, Pen.CENTER, ink2);
            top = 98;
        }
        if (b != null) {
            double z = fitB(b[0], 32, 90);
            boolean unit = b[1].length() > 0;
            over(b[0], m, h - (unit ? 42 : 28), z, Pen.BOLD, Pen.CENTER, ink2);
            if (unit) over(b[1], m, h - 20, 18, Pen.BOLD, Pen.CENTER, ink2);
            low = h - (unit ? 84 : 70);
        }
        double bw = 30, x = m - bw / 2, tall = low - top;
        p.box(x, top, bw, tall, bw / 2, groove);
        if (go > 0.01) { double full = tall * Math.min(1, go); filled(x, low, bw, tall, c2 == c ? 0 : Math.max(0, full / 2 - 1), full, c2); if (c2 != c) filled(x, low, bw, tall, 0, full / 2, c); }
        if (look[5] != 1) return;
        double fy = low - tall * foot, my = low - tall * mark;
        if (foot > 0.01) p.box(x - 14, fy - 4, 8, 8, 4, foot > mark ? colors[GAS] : ink2);
        p.line(x - 5, my, x + bw + 5, my, 6, colors[MARK]);
    }

    /** what's in a standing tube with round ends, from one height to another: level on top like a glass, round only where the tube is */
    private void filled(double x, double low, double w, double high, double from, double to, int color) {
        double r = w / 2;
        int n = 12, all = 2 * n + 2; // enough points for each round end
        double[] xy = new double[4 * all];
        for (int i = 0; i < all; i++) {
            double q = Math.PI / 2 * (i % (n + 1)) / n, u = Math.max(from, Math.min(to, i <= n ? r - r * Math.cos(q) : high - r + r * Math.sin(q)));
            double d = Math.max(0, Math.max(r - u, u - (high - r))), half = Math.sqrt(Math.max(0, r * r - d * d));
            xy[2 * i] = x + r - half; xy[2 * i + 1] = low - u;
            xy[4 * all - 2 - 2 * i] = x + r + half; xy[4 * all - 1 - 2 * i] = low - u;
        }
        p.shape(xy, color, color);
    }

    /** as little as can be: the number, and what moves the car as a line of light under it */
    private void number(int back, int c, int c2, String[] a, String[] b) {
        plate(210, 100, 30, back);
        String big = a != null ? a[0] : b != null ? b[0] : "", unit = a != null ? a[1] : b != null ? b[1] : "", low = a != null && b != null ? b[0] + (b[1].length() > 0 ? " " + b[1] : "") : "";
        double z = fitB(big, 54, low.length() > 0 ? 104 : 124), wide = p.width(big, z, Pen.BOLD);
        over(big, 22, 46 + z * 0.33, z, Pen.BOLD, Pen.LEFT, ink);
        double left = 210 - 20 - 22 - wide - 10;
        if (unit.length() > 0) over(unit, 190, low.length() > 0 ? 37 : 56, fitB(unit, 21, left), Pen.BOLD, Pen.RIGHT, ink2);
        if (low.length() > 0) over(low, 190, unit.length() > 0 ? 62 : 52, fitB(low, 21, left), Pen.BOLD, Pen.RIGHT, ink);
        p.box(22, 80, 166, 7, 3.5, c2);
        if (c2 != c) p.box(22, 80, 83, 7, 3.5, c);
    }

    /** half a ring */
    private void half(int back, int c, int c2, double go, double mark, double foot, String[] a, String[] b) {
        plate(250, 152, 40, back);
        double cx = 125, cy = 122, r = 92;
        p.arc(cx, cy, r, 18, 180, 180, groove);
        if (go > 0.01) { p.arc(cx, cy, r, 18, 180, Math.max(1, 180 * go), c2); if (c2 != c) p.arc(cx, cy, r, 18, 180, Math.max(1, 90 * go), c); }
        if (look[5] == 1) {
            double q = Math.toRadians(180 + 180 * mark), f = Math.toRadians(180 + 180 * foot);
            p.line(cx + Math.cos(q) * (r - 12), cy + Math.sin(q) * (r - 12), cx + Math.cos(q) * (r + 12), cy + Math.sin(q) * (r + 12), 5, colors[MARK]);
            if (foot > 0.01) p.box(cx + Math.cos(f) * (r - 19) - 4, cy + Math.sin(f) * (r - 19) - 4, 8, 8, 4, foot > mark ? colors[GAS] : ink2);
        }
        if (a != null) { double z = fitB(a[0], 50, 116); over(a[0], cx, 100, z, Pen.BOLD, Pen.CENTER, ink); if (a[1].length() > 0) over(a[1], cx, 121, fitB(a[1], 18, 100), Pen.BOLD, Pen.CENTER, ink2); }
        if (b != null) { String s = b[0] + (b[1].length() > 0 ? " " + b[1] : ""); over(s, cx, a == null ? 108 : a[1].length() > 0 ? 142 : 134, fitB(s, a == null ? 34 : 20, 120), Pen.BOLD, Pen.CENTER, a == null ? ink : ink2); }
    }

    /** a light that gets fuller the harder it works */
    private void orb(int back, int c, int c2, double go, String[] a, String[] b) {
        plate(150, 150, 75, back);
        for (int i = 5; i > 0; i--) { double r = 44 + i * 5 * (0.35 + go * 0.75); p.box(75 - r, 75 - r, 2 * r, 2 * r, r, (c2 & 0xffffff) | 0x1c000000); }
        p.box(33, 33, 84, 84, 42, c2);
        if (c2 != c) p.arc(75, 75, 37, 10, 90, 180, c);
        if (a != null) { double z = fitB(a[0], b == null ? 38 : 34, 74); p.text(a[0], 75, (b == null ? 75 : 68) + z * 0.35, z, Pen.BOLD, Pen.CENTER, BG); }
        if (b != null) p.text(b[0], 75, a == null ? 83 : 103, fitB(b[0], a == null ? 34 : 19, 60), Pen.BOLD, Pen.CENTER, BG);
    }

    /** how the drive went, on a sheet of 900 by 380 */
    public static final int GOODBYE = 462; // how high it is with something to say
    /** how long the card after a drive stays, ms */
    public static final int STAYS = 12000;
    /** left: ms until it closes by itself */
    public void goodbye(Pen pen, Trip t, double left) {
        p = strong ? new Strong(pen) : pen;
        List<Trip> before = new ArrayList<Trip>();
        for (Trip o : trips) if (o.start < t.start) before.add(o);
        String say = tip(t, before);
        double odo = odo();
        for (int i = 3; i >= 0 && odo > 0; i--) {
            if (service.due(i, odo, System.currentTimeMillis())) say = Service.NAMES[i] + " is due. Tap Done under Service when it's been done.";
            else if (service.on(i) && service.left(i, odo) < 500) say = Service.NAMES[i] + " is due in " + far(service.left(i, odo), 0) + ".";
        }
        p.box(0, 0, 900, say == null ? 380 : GOODBYE, 36, 0xf5141922);
        if (say != null) {
            p.line(45, 368, 855, 368, 2, LINE);
            List<String> lines = wrap(say, 27, Pen.REGULAR, 780);
            double y0 = lines.size() > 1 ? 404 : 421;
            p.box(47, y0 - 15, 12, 12, 6, BLUE);
            for (int i = 0; i < lines.size() && i < 2; i++) p.text(lines.get(i), 76, y0 + i * 34, 27, Pen.REGULAR, Pen.LEFT, TEXT);
        }
        p.box(822, 24, 54, 54, 27, 0xff2a3341);
        p.line(840, 42, 858, 60, 5, TEXT); p.line(858, 42, 840, 60, 5, TEXT);
        left = Math.max(0, Math.min(STAYS, left));
        p.arc(849, 51, 33, 5, 270, 360, LINE);
        if (left > 60) p.arc(849, 51, 33, 5, 270, 360 * left / STAYS, BLUE); // runs out round the cross
        p.text("" + (int) Math.ceil(left / 1000), 800, 61, 28, Pen.BOLD, Pen.RIGHT, DIM);
        double s = t.score(heat);
        p.arc(170, 190, 100, 22, 135, 270, LINE);
        if (!Double.isNaN(s) && s > 0) p.arc(170, 190, 100, 22, 135, 270 * s / 100, scoreColor(s));
        if (t.mostlyHeat(heat)) { p.text("Mostly", 170, 188, 38, Pen.BOLD, Pen.CENTER, colors[WARM]); p.text("heat", 170, 228, 38, Pen.BOLD, Pen.CENTER, colors[WARM]); }
        else { p.text(num(s, 0), 170, 216, 76, Pen.BOLD, Pen.CENTER, TEXT); p.text("Score", 170, 252, 25, Pen.REGULAR, Pen.CENTER, DIM); }
        p.text(s >= 75 ? "Nice drive" : "Drive saved", 330, 78, 44, Pen.BOLD, Pen.LEFT, TEXT);
        p.text(far(t.km, 1) + " in " + time(t.sec) + ", " + dollars(money(t.fuel)), 330, 122, 30, Pen.REGULAR, Pen.LEFT, DIM);
        row(330, 188, 530, "Gas", gas(t.gas()) + " " + Unit.gas(), colors[GAS]);
        row(330, 236, 530, "With the engine off", pct(t.evShare()), colors[ELEC]);
        row(330, 284, 530, "Recovered", pct(t.recovered), colors[RECOVER]);
        double km = range();
        row(330, 332, 530, "Range left", Double.isNaN(km) ? "–" : left() + " " + Unit.km(), TEXT);
    }

    private void paints() {
        double x = LEFT + 40, w = 1920 - x - 40, top = 112, gap = 14, h = (H - top - 30 - 4 * gap) / 5;
        p.text("Colours", x, 74, 44, Pen.BOLD, Pen.LEFT, TEXT);
        if (Theme.skin(shown())) p.text("Only for " + Theme.NAMES[shown()] + ". Your other themes keep theirs", x + 200, 72, 27, Pen.REGULAR, Pen.LEFT, DIM);
        String[][] names = { { "Gas", "Gauges, numbers and bars" }, { "Electric", "Gauges, numbers and bars" }, { "Recovering", "Slowing down and charging" },
                { "Engine mark", "Where the engine usually starts" }, { "Heat", "When heat runs the engine" } };
        card(1880 - 250, 26, 250, 66, 33);
        p.text("Reset colours", 1880 - 125, 69, 28, Pen.BOLD, Pen.CENTER, TEXT);
        spot(1880 - 260, 0, 300, 108, RESET, 0);
        double bw = 290, bx = 1880 - 250 - 18 - bw;
        card(bx, 26, bw, 66, 33);
        p.text("Ambient lights", bx + 30, 69, 28, Pen.BOLD, Pen.LEFT, TEXT);
        p.line(bx + bw - 40, 49, bx + bw - 30, 59, 4, TEXT); p.line(bx + bw - 30, 59, bx + bw - 40, 69, 4, TEXT);
        spot(bx - 8, 0, bw + 16, 108, GO, SETTINGS);
        for (int i = 0; i < names.length; i++) {
            double y = top + i * (h + gap), cy = y + h / 2;
            card(x, y, w, h, 24);
            p.box(x + 28, cy - 30, 12, 60, 6, colors[i]);
            p.text(names[i][0], x + 62, cy - 5, 34, Pen.BOLD, Pen.LEFT, colors[i]);
            p.text(names[i][1], x + 62, cy + 31, 25, Pen.REGULAR, Pen.LEFT, DIM);
            colourBar(x + 430, cy, w - 450, Wheel.of(colors[i]), Theme.skin(shown()) ? 30 + i : i);
        }
    }

    static final String VERSION = "1.0.0";

    private void setting(double x, double y, double w, double h, String name, String about) {
        card(x, y, w, h, 24);
        p.text(name, x + 32, y + h / 2 - 5, 34, Pen.BOLD, Pen.LEFT, TEXT);
        p.text(about, x + 32, y + h / 2 + 31, 25, Pen.REGULAR, Pen.LEFT, DIM);
    }

    private void step(double x, double cy, boolean plus, boolean on, int arg) {
        p.box(x, cy - 34, 90, 68, 22, well());
        int c = on ? TEXT : LINE;
        p.line(x + 31, cy, x + 59, cy, 6, c);
        if (plus) p.line(x + 45, cy - 14, x + 45, cy + 14, 6, c);
        if (on) spot(x - 10, cy - 50, 110, 100, MERGE, arg);
    }

    private void choice(double x, double cy, double w, String[] names, int on, int what, int color) {
        double h = 66, one = w / names.length;
        p.box(x, cy - h / 2, w, h, h / 2, well());
        p.box(x + on * one + 5, cy - h / 2 + 5, one - 10, h - 10, (h - 10) / 2, color);
        for (int i = 0; i < names.length; i++) {
            p.text(names[i], x + one * (i + 0.5), cy + 10, room(names[i], 28, Pen.BOLD, one - 26), Pen.BOLD, Pen.CENTER, i == on ? BG : DIM);
            spot(x + one * i, cy - 50, one, 100, what, i);
        }
    }
}
