package coach.ui;

/**
 * The light that plays when the dial turns into another one, on a dial of Theme.R around 0, 0. Timed after how the car's own instrument screen
 * does it: a comet round the edge for Eco, ripples out of the hub for Smart, ribbons that snap onto the edge for Sport. How the car itself
 * comes to its cube wasn't on film, so that one is our own: the dial folds down into the floor and the box grows out of it.
 */
final class Morph {
    private Morph() { }
    /** ms. The cube has more to do */
    static int takes(int from, int to) { return to == Theme.CUBE || from == Theme.CUBE ? 1300 : 900; }
    /** a cube folds up before the new dial begins: where that one is */
    static double after(int from, double q) { return from == Theme.CUBE ? Math.max(0, (q - 0.3) / 0.7) : q; }
    private static final int R = Theme.R, HUB = Theme.HUB;

    /** 0 before from, 1 after to, gently between */
    static double ramp(double q, double from, double to) { double x = Math.max(0, Math.min(1, (q - from) / (to - from))); return x * x * (3 - 2 * x); }
    /** up from a to b, down from b to c */
    private static double bump(double q, double a, double b, double c) { return q < b ? ramp(q, a, b) : 1 - ramp(q, b, c); }
    private static int see(int c, double a) { return (int) Math.round(255 * Math.max(0, Math.min(1, a))) << 24 | c & 0xffffff; }

    /** how much of the new dial shows */
    static double fresh(double q) { return ramp(q, 0.36, 0.76); }
    static double fresh(int to, double q) { return to == Theme.CUBE ? ramp(q, 0.14, 0.44) : fresh(q); }
    /** how dark the old one has become by then: the light plays in the dark */
    static double dark(double q) { return 0.94 * ramp(q, 0.08, 0.34); }
    /** when the numbers change from the old ink to the new: dark ink only on a dial that's light by then */
    static double ink(int from, int to) { return to == Theme.CUBE ? 0.2 : from == Theme.CUBE ? 0.12 : Theme.bright(to) ? 0.56 : Theme.bright(from) ? 0.2 : 0.42; }
    private static boolean round(int t) { return t != Theme.ORIGINAL && t != Theme.CUBE; }
    /** the old dial going dark */
    static void dim(Pen p, int from, int to, double q) { if (round(from) && (round(to) || to == Theme.CUBE) && q < 1) p.box(-R, -R, 2 * R, 2 * R, R, see(0xff070a10, dark(q))); }

    static void play(Pen p, int to, double q) {
        if (q <= 0 || q >= 1) return;
        switch (to) {
            case Theme.ECO: eco(p, q); break;
            case Theme.SMART: case Theme.SMART_DARK: smart(p, q); break;
            case Theme.SPORT: sport(p, q); break;
            case Theme.CUBE: break; // that's build()
            default: if (Theme.skin(to)) skin(p, to, q); else plain(p, q);
        }
    }

    /** an arc with a glow */
    private static void glow(Pen p, double r, double thick, double from, double sweep, int c, double a) {
        if (a < 0.01 || sweep < 0.5) return;
        p.arc(0, 0, r, thick * 5, from, sweep, see(c, 0.10 * a));
        p.arc(0, 0, r, thick * 2.6, from, sweep, see(c, 0.22 * a));
        p.arc(0, 0, r, thick, from, sweep, see(c, a));
    }
    /** light in the hub */
    private static void fill(Pen p, double r, int c, double a, double edge) { if (a > 0.01) p.disc(0, 0, r, 0, 0, r, new float[] { 0, 0.6f, 1 }, new int[] { see(c, a), see(c, a * 0.75), see(c, a * edge) }); }
    /** rays from the middle, each a long thin blade that turns; bend: how much its tip trails behind, degrees */
    private static void star(Pen p, int rays, double long1, double wide, double turn, double bend, int c, double a) {
        if (a < 0.01) return;
        for (int i = 0; i < rays; i++) for (int k = 0; k < 2; k++) {
            double at = Math.toRadians(turn + 360.0 / rays * i), tip = at - Math.toRadians(bend), w = wide * (k == 0 ? 1 : 0.45), l = long1 * (i % 2 == 0 ? 1 : 0.72) * (k == 0 ? 1 : 0.85);
            double x = Math.cos(at + Math.PI / 2) * w, y = Math.sin(at + Math.PI / 2) * w, mx = Math.cos(at) * l * 0.4, my = Math.sin(at) * l * 0.4;
            p.shape(new double[] { 0, 0, mx + x, my + y, Math.cos(tip) * l, Math.sin(tip) * l, mx - x, my - y }, see(c, a * (k == 0 ? 0.4 : 0.8)), see(c, a * (k == 0 ? 0.4 : 0.8)));
        }
    }

    /** in the colours of an Elantra Hybrid's own Eco dial, measured from a photo: an ice-white needle, a bright blue glow and a touch of aqua */
    private static void eco(Pen p, double q) {
        int light = 0xffdafbfe, blue = 0xff29a5f2, aqua = 0xff12d2ea;
        fill(p, HUB, blue, 0.5 * bump(q, 0.1, 0.32, 0.62), 0);
        star(p, 4, 190, 34, q * 330, 42, aqua, bump(q, 0.1, 0.32, 0.62));
        double ring = ramp(q, 0.08, 0.34), warm = ring * (1 - ramp(q, 0.72, 1));
        p.arc(0, 0, HUB + 16, 46, 90 - 180 * ring, 360 * ring, see(blue, 0.32 * warm)); // the glow outside the hub, stronger than it stays
        p.arc(0, 0, HUB + 8, 24, 90 - 180 * ring, 360 * ring, see(blue, 0.5 * warm));
        glow(p, HUB, 5 + 5 * bump(q, 0.4, 0.62, 1), 90 - 180 * ring, 360 * ring, light, ring * (1 - ramp(q, 0.72, 1)));
        // once round the edge, with a tail
        double gone = 385 * ramp(q, 0, 0.88), tail = Math.min(gone, 95), fade = 1 - ramp(q, 0.8, 1);
        for (int i = 0; i < 10; i++) { // each a bit shorter than the last, all ending at the head
            double l = tail * (1 - i / 10.0);
            p.arc(0, 0, R - 5, 2.5 + 0.75 * i, -90 + gone - l, l, see(light, (0.10 + 0.035 * i) * fade));
        }
        p.arc(0, 0, R - 5, 40, -90 + gone - tail * 0.6, tail * 0.6, see(blue, 0.22 * fade));
        p.arc(0, 0, R - 5, 22, -90 + gone - tail * 0.4, tail * 0.4, see(blue, 0.35 * fade));
    }

    private static void smart(Pen p, double q) {
        int blue = 0xff1f8dff, light = 0xff6fdcff;
        fill(p, HUB, blue, 0.7 * bump(q, 0.1, 0.36, 0.66), 1);
        // up from the bottom of the hub, both sides at once
        double up = ramp(q, 0, 0.24), calm = 1 - ramp(q, 0.55, 0.85);
        glow(p, HUB - 34 * bump(q, 0.1, 0.36, 0.7), 14, 90 - 180 * up, 360 * up, light, up * calm);
        star(p, 8, 175, 9, 22, 0, 0xffe6f8ff, bump(q, 0.12, 0.28, 0.5));
        // two ends of the edge that meet
        double way = 180 * ramp(q, 0.04, 0.42), rim = 1 - ramp(q, 0.76, 1);
        glow(p, R - 6, 8, 235 - way / 2, way, blue, rim);
        glow(p, R - 6, 8, 55 - way / 2, way, light, rim);
        for (int i = 0; i < 3; i++) { // and ripples outwards
            double out = ramp(q, 0.34 + i * 0.09, 0.72 + i * 0.09);
            if (out > 0 && out < 1) glow(p, HUB - 20 + (R - HUB + 12) * out, 9 - 2 * i, 0, 360, i == 1 ? light : blue, 0.85 * Math.sin(Math.PI * out));
        }
    }

    private static void sport(Pen p, double q) {
        int red = 0xffff1f33, hot = 0xffffdcae;
        fill(p, HUB, red, 0.72 * bump(q, 0.06, 0.28, 0.54), 0.8);
        star(p, 6, 170, 14, 80 + q * 160, 25, 0xffff6a5c, 0.8 * bump(q, 0.1, 0.28, 0.5));
        double top = 360 * ramp(q, 0, 0.4), calm = 1 - ramp(q, 0.72, 1);
        glow(p, R - 6, 9 + 7 * bump(q, 0.4, 0.66, 1), -90 - top / 2, top, red, calm);
        // ribbons: tilted rings that open up until they lie on the edge
        double open = ramp(q, 0.18, 0.72), a = bump(q, 0.14, 0.34, 0.8);
        for (int i = 0; i < 3 && a > 0.01; i++) {
            double turn = Math.toRadians(-35 + i * 62 + q * 250), big = R - 10, small = 70 + i * 24 + (big - 70 - i * 24) * open;
            double[] xy = new double[80];
            for (int j = 0; j < 40; j++) {
                double t = Math.PI * 2 * j / 40, x = Math.cos(t) * big, y = Math.sin(t) * small;
                xy[2 * j] = x * Math.cos(turn) - y * Math.sin(turn);
                xy[2 * j + 1] = x * Math.sin(turn) + y * Math.cos(turn);
            }
            p.path(xy, true, 24, see(red, 0.14 * a));
            p.path(xy, true, 10, see(red, 0.30 * a));
            p.path(xy, true, 3.5, see(i == 1 ? 0xffffb3a8 : 0xffff4a50, a));
        }
        glow(p, HUB, 7, 0, 360, hot, 0.9 * bump(q, 0.34, 0.58, 1));
        p.arc(0, 0, HUB, 30, 0, 360, see(red, 0.35 * bump(q, 0.34, 0.6, 1)));
    }

    // ---- the cube puts itself together: b goes from 0, the round light of a dial, to 1, the finished cube; and back when it's left

    /** how much of the finished picture shows */
    static double glass(double b) { return ramp(b, 0.62, 0.9); }
    /** the bar on its floor, and its number: up from the floor */
    static double bar(double b) { return ramp(b, 0.6, 0.98); }
    static double word(double b) { return ramp(b, 0.72, 1); }
    /** where in its own time the cube is, for a switch that's at q: the second one starts a bit later */
    static double coming(double q, boolean second) { return Math.max(0, Math.min(1, second ? (q - 0.08) / 0.92 : q / 0.94)); }
    static double going(double q) { return 1 - Math.max(0, Math.min(1, q / 0.38)); }

    /** only the light. k: from its middle to a face. r, dx, dy: the round light it comes from, seen from the cube */
    static void build(Pen p, double k, double b, double r, double dx, double dy) {
        if (b <= 0.005 || b >= 0.995) return;
        final int ice = 0xffc9f6ff, sky = 0xff4fdcff, blue = 0xff2b6bff;
        double z = Math.max(0.42, Math.min(1.2, k / 118)), out = 1 - ramp(b, 0.8, 1), in = ramp(b, 0, 0.07);
        double[] low = Theme.floor(k), high = Theme.lid(k);
        // the ring falls flat and gets its four corners
        double fold = ramp(b, 0.03, 0.34);
        int n = 12;
        double[] v = new double[8 * n];
        for (int c = 0; c < 4; c++) for (int i = 0; i < n; i++) {
            double way = i / (double) n, at = Math.toRadians(90 + 90 * (c + way));
            int to = (c + 1) % 4, h = 2 * (c * n + i);
            double x = low[2 * c] + (low[2 * to] - low[2 * c]) * way, y = low[2 * c + 1] + (low[2 * to + 1] - low[2 * c + 1]) * way;
            v[h] = (dx + Math.cos(at) * r) * (1 - fold) + x * fold;
            v[h + 1] = (dy + Math.sin(at) * r) * (1 - fold) + y * fold;
        }
        line(p, v, true, 5 * z, blue, sky, in * out);
        // light runs over the floor, twice
        double cx = (low[0] + low[4]) / 2, cy = (low[1] + low[3] + low[5] + low[7]) / 4;
        for (int w = 0; w < 2; w++) {
            double far = ramp(b, 0.34 + 0.14 * w, 0.72 + 0.16 * w);
            if (far <= 0 || far >= 1) continue;
            double[] ring = new double[8];
            for (int i = 0; i < 4; i++) { ring[2 * i] = cx + (low[2 * i] - cx) * (1 + 0.75 * far); ring[2 * i + 1] = cy + (low[2 * i + 1] - cy) * (1 + 0.75 * far); }
            line(p, ring, true, 2.4 * z, blue, sky, 0.75 * (1 - far));
        }
        // four posts grow out of the corners, each with a light on its tip
        double grow = ramp(b, 0.32, 0.6);
        if (grow > 0) for (int i = 0; i < 4; i++) {
            double x = low[2 * i] + (high[2 * i] - low[2 * i]) * grow, y = low[2 * i + 1] + (high[2 * i + 1] - low[2 * i + 1]) * grow, a = out * (i == 2 ? 0.45 : 1);
            line(p, new double[] { low[2 * i], low[2 * i + 1], x, y }, false, 2.6 * z, blue, ice, a);
            double tip = a * (1 - ramp(b, 0.6, 0.74));
            if (tip > 0.01) dot(p, x, y, 5 * z, ice, sky, tip);
        }
        // the lid closes from both sides, to the front and to the back
        double lid = ramp(b, 0.56, 0.76);
        if (lid > 0) for (int s = 1; s < 4; s += 2) for (int e = 0; e < 4; e += 2)
            line(p, new double[] { high[2 * s], high[2 * s + 1], high[2 * s] + (high[2 * e] - high[2 * s]) * lid, high[2 * s + 1] + (high[2 * e + 1] - high[2 * s + 1]) * lid }, false, 2.6 * z, blue, ice, out * (e == 2 ? 0.5 : 1));
        // and where it's shut, a flash in the corners
        double flash = bump(b, 0.7, 0.8, 0.97);
        if (flash > 0.01) { dot(p, high[0], high[1], (6 + 7 * flash) * z, 0xffffffff, sky, flash); for (int s = 1; s < 4; s += 2) dot(p, low[2 * s], low[2 * s + 1], (5 + 5 * flash) * z, 0xffffffff, sky, flash); }
    }
    private static void line(Pen p, double[] v, boolean closed, double thick, int c, int core, double a) {
        if (a < 0.01) return;
        p.path(v, closed, thick * 5.5, see(c, 0.12 * a));
        p.path(v, closed, thick * 2.8, see(c, 0.28 * a));
        p.path(v, closed, thick, see(core, a));
    }
    private static void dot(Pen p, double x, double y, double r, int c, int light, double a) {
        p.disc(x, y, r * 3.4, x, y, r * 3.4, new float[] { 0, 1 }, new int[] { see(light, 0.7 * a), see(light, 0) });
        p.box(x - r, y - r, 2 * r, 2 * r, r, see(c, a));
    }

    // ---- the newer themes: each by what its dial is made of, in its own two colours

    private static void skin(Pen p, int t, double q) {
        Skin s = Skin.of(t);
        int light = s.light, second = s.second;
        double calm = 1 - ramp(q, 0.76, 1);
        switch (s.part[0]) {
            case Skin.SCREEN: { // every block lights up and goes out again
                double go = q < 0.46 ? ramp(q, 0, 0.44) : 1 - ramp(q, 0.52, 0.86);
                if (go > 0.02) Theme.hands(p, t, go, Double.NaN, Double.NaN, second, light, 0, true);
                glow(p, HUB, 5, 135, 270 * ramp(q, 0.05, 0.5), light, 0.9 * calm);
                break;
            }
            case Skin.LIGHT: { // light that runs round polished gold
                double way = 400 * ramp(q, 0.02, 0.9);
                for (int i = 0; i < 8; i++) { double l = 70 * (1 - i / 8.0); p.arc(0, 0, R - 5, 3 + 1.1 * i, -120 + way - l, l, see(0xfffff6dc, (0.12 + 0.05 * i) * calm)); p.arc(0, 0, R - 5, 3 + 1.1 * i, 60 + way - l, l, see(0xfffff6dc, (0.12 + 0.05 * i) * calm)); }
                glow(p, HUB, 6, -90 - 180 * ramp(q, 0.1, 0.5), 360 * ramp(q, 0.1, 0.5), light, calm);
                star(p, 12, 180, 5, 15, 0, light, 0.8 * bump(q, 0.16, 0.36, 0.62));
                break;
            }
            case Skin.SUNSET: { // the sun comes up over the lines, which run towards you
                double a = bump(q, 0.04, 0.34, 0.86), sea = 74, up = ramp(q, 0.06, 0.6);
                double sy = sea + 60 - 150 * up;
                for (int i = 0; i < 9; i++) { // in stripes, only above the line
                    double y = sy - 84 + i * 19, w = 84 * 84 - (y - sy) * (y - sy);
                    if (w > 0 && y < sea - 2) p.line(-Math.sqrt(w), y, Math.sqrt(w), y, 16 - i * 1.3, see(Skin.mix(second, light, i / 9.0), 0.95 * a));
                }
                for (int i = 0; i < 6; i++) { double d = (i + q * 5) % 6 / 6, y = sea + (HUB - sea - 6) * d * d, w = HUB * HUB - y * y; if (w > 9) p.line(3 - Math.sqrt(w), y, Math.sqrt(w) - 3, y, 1.5 + 2.5 * d, see(light, a * (0.35 + 0.6 * d))); }
                glow(p, R - 6, 8, 90 - 180 * ramp(q, 0, 0.46), 360 * ramp(q, 0, 0.46), light, calm);
                glow(p, HUB, 6, -90 - 180 * ramp(q, 0.12, 0.56), 360 * ramp(q, 0.12, 0.56), second, calm);
                break;
            }
            case Skin.AURORA: { // folds of light that rise through the dial
                double a = bump(q, 0.02, 0.36, 0.9);
                for (int k = 0; k < 5; k++) {
                    double[] v = new double[60];
                    double y0 = 210 - 420 * ramp(q, 0.02 + k * 0.05, 0.72 + k * 0.05), wide = Math.sqrt(Math.max(0, 0.9 * R * R * 0.81 - y0 * y0));
                    for (int i = 0; i < 30; i++) { double u = i / 29.0 * 2 - 1; v[2 * i] = u * wide; v[2 * i + 1] = y0 + 38 * Math.sin(u * 4 + k * 1.4 + q * 7) * (1 - u * u); }
                    int c = k % 2 == 0 ? light : second;
                    p.path(v, false, 34, see(c, 0.10 * a)); p.path(v, false, 15, see(c, 0.2 * a)); p.path(v, false, 3.5, see(c, 0.85 * a));
                }
                glow(p, R - 6, 6, 90 - 180 * ramp(q, 0.05, 0.6), 360 * ramp(q, 0.05, 0.6), light, calm);
                break;
            }
            case Skin.METAL: { // two lights that pass each other
                double way = 380 * ramp(q, 0, 0.86), tail = Math.min(way, 110);
                for (int i = 0; i < 9; i++) { double l = tail * (1 - i / 9.0); p.arc(0, 0, R - 6, 3 + 0.9 * i, -90 + way - l, l, see(light, (0.1 + 0.05 * i) * calm)); p.arc(0, 0, R - 22, 2 + 0.7 * i, -90 - way, l, see(second, (0.1 + 0.05 * i) * calm)); }
                fill(p, HUB, light, 0.5 * bump(q, 0.1, 0.34, 0.66), 0.5);
                glow(p, HUB, 6, 90 - 180 * ramp(q, 0.1, 0.5), 360 * ramp(q, 0.1, 0.5), Skin.mix(light, 0xffffffff, 0.4), calm);
                break;
            }
            default: { // the needle goes all the way and comes back, as when an old car wakes up; the marks light up behind it
                double go = q < 0.5 ? ramp(q, 0.02, 0.48) : 1 - ramp(q, 0.54, 0.96), far = q < 0.5 ? go : 1, a = 1 - ramp(q, 0.82, 1);
                for (int i = 0; i <= 50; i++) { if (i / 50.0 > far) break; double w = Math.toRadians(135 + 5.4 * i), c = Math.cos(w), n = Math.sin(w); p.line(c * 262, n * 262, c * 284, n * 284, i % 5 == 0 ? 7 : 3, see(light, 0.95 * a)); }
                double w = Math.toRadians(135 + 270 * go), c = Math.cos(w), n = Math.sin(w);
                p.arc(0, 0, 238, 60, 135 + 270 * go - (q < 0.5 ? 26 : 0), 26, see(second, 0.10 * a));
                p.line(c * 90, n * 90, c * 284, n * 284, 16, see(second, 0.25 * a)); p.line(c * 90, n * 90, c * 284, n * 284, 6, see(second == 0xff9aa0a8 ? 0xffffffff : second, a));
                glow(p, HUB, 4, 135, 270 * far, light, 0.8 * calm);
            }
        }
    }

    private static void plain(Pen p, double q) { glow(p, R - 10, 9, 135, 270 * ramp(q, 0, 0.6), 0xff3d9bff, 1 - ramp(q, 0.6, 1)); }
}
