package coach.ui;

/** The same pen, with every word in bold: easier to read from the driver's seat. */
final class Strong implements Pen {
    private final Pen p;
    Strong(Pen p) { this.p = p; }
    private static int weight(int w) { return w == LIGHT || w == REGULAR ? BOLD : w; }
    public void text(String s, double x, double y, double size, int w, int align, int c) { p.text(s, x, y, size, weight(w), align, c); }
    public double width(String s, double size, int w) { return p.width(s, size, weight(w)); }
    public void box(double x, double y, double w, double h, double r, int c) { p.box(x, y, w, h, r, c); }
    public void arc(double x, double y, double r, double t, double s, double e, int c) { p.arc(x, y, r, t, s, e, c); }
    public void line(double a, double b, double c, double d, double t, int col) { p.line(a, b, c, d, t, col); }
    public void fade(double x, double y, double w, double h, double r, int c, int d) { p.fade(x, y, w, h, r, c, d); }
    public void rim(double x, double y, double w, double h, double r, double t, int c, int d) { p.rim(x, y, w, h, r, t, c, d); }
    public void disc(double x, double y, double r, double gx, double gy, double gr, float[] at, int[] c) { p.disc(x, y, r, gx, gy, gr, at, c); }
    public void shape(double[] v, int c, int d) { p.shape(v, c, d); }
    public void path(double[] v, boolean closed, double t, int c) { p.path(v, closed, t, c); }
    public void neon(String s, double x, double y, double z, int c, int d, int g) { p.neon(s, x, y, z, c, d, g); }
    public void slope(String s, double x, double y, double z, int c, double up) { p.slope(s, x, y, z, c, up); }
    public void turned(String s, double x, double y, double angle, double z, int w, int c) { p.turned(s, x, y, angle, z, w == SLANT ? SLANT : BOLD, c); }
    public void layer(String key, double see, double x, double y, double w, double h, Drawing d) { p.layer(key, see, x, y, w, h, d); }
}
