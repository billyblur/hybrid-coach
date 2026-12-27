package coach.core;

import java.util.Locale;

/** Everything is measured and kept in km, litres and degrees C. This is how it's shown: that way, or in miles, US gallons and degrees F. */
public final class Unit {
    public static final double MILE = 1.609344, GALLON = 3.785411784, MPG = 235.214583;
    /** the owner's choice; one car, so one for the whole app */
    public static volatile boolean us;

    /** an American car, by the name of its software: wp_daudioplus_cn7hevpe_us */
    public static boolean american(String product) { return product != null && product.toLowerCase(Locale.US).matches(".*_usa?(_.*)?"); }

    public static double dist(double km) { return us ? km / MILE : km; }
    public static double volume(double l) { return us ? l / GALLON : l; }
    public static double electric(double kwh100) { return us ? kwh100 * MILE : kwh100; }
    public static double degrees(double c) { return us ? c * 1.8 + 32 : c; }
    /** L/100 km or mpg; next to no gas is a lot of mpg, so it stops at 199 */
    public static double gas(double l100) { return !us || Double.isNaN(l100) ? l100 : l100 < MPG / 199 ? 199 : MPG / l100; }

    public static String km() { return us ? "mi" : "km"; }
    public static String speed() { return us ? "mph" : "km/h"; }
    public static String l() { return us ? "gal" : "L"; }
    public static String litre() { return us ? "gallon" : "litre"; }
    public static String gas() { return us ? "mpg" : "L/100 km"; }
    public static String gasShort() { return us ? "mpg" : "L/100"; }
    public static String electric() { return us ? "kWh/100 mi" : "kWh/100 km"; }
}
