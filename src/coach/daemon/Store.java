package coach.daemon;

import coach.core.Learned;
import coach.core.Trip;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/** The drives on disk. Every file is written whole beside the old one and then renamed, because the head unit can lose power at any time. */
public final class Store {
    static final int KEEP = 1000;
    final File dir;
    public final List<Trip> trips = new ArrayList<Trip>();

    public Store(File dir) {
        this.dir = dir;
        dir.mkdirs();
        for (String l : lines("trips")) {
            Trip t = Trip.parse(l);
            if (t != null) trips.add(t);
        }
        // the drive that was under way when the power went
        for (String l : lines("current")) {
            Trip t = Trip.parse(l);
            if (t != null && t.km >= 0.3 && (trips.isEmpty() || !trips.get(trips.size() - 1).line().equals(l))) add(t);
        }
        current(null);
    }

    private List<String> lines(String name) {
        List<String> out = new ArrayList<String>();
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(new File(dir, name)), "UTF-8"));
            try {
                for (String l; (l = in.readLine()) != null; ) if (l.length() > 0) out.add(l);
            } finally {
                in.close();
            }
        } catch (IOException e) { } // not there yet
        return out;
    }

    /** the app's settings as one line, or "-" */
    public String settings() {
        List<String> l = lines("settings");
        if (l.isEmpty() && new File(dir, "old-settings.xml").isFile()) { // saved from 1.5.1 or before by the update stick
            String s = fromXml(lines("old-settings.xml"));
            if (s.length() > 0) { settings(s); l = lines("settings"); }
        }
        return l.isEmpty() ? "-" : l.get(0);
    }

    public void settings(String s) { if (s.length() < 20000 && s.indexOf('=') > 0) write("settings", s + "\n"); }

    /** Android's own file of an app's settings as "<type>.<name>=<value> ..." */
    static String fromXml(List<String> lines) {
        java.util.TreeSet<String> out = new java.util.TreeSet<String>();
        java.util.regex.Pattern v = java.util.regex.Pattern.compile("<(int|boolean|float) name=\"(\\w+)\" value=\"([^\" ]+)\""), t = java.util.regex.Pattern.compile("<string name=\"(\\w+)\">([^<& ]*)</string>");
        for (String l : lines) {
            java.util.regex.Matcher m = v.matcher(l);
            while (m.find()) out.add(m.group(1).charAt(0) + "." + m.group(2) + "=" + m.group(3));
            m = t.matcher(l);
            while (m.find()) out.add("s." + m.group(1) + "=" + m.group(2));
        }
        StringBuilder b = new StringBuilder();
        for (String s : out) b.append(b.length() == 0 ? "" : " ").append(s);
        return b.toString();
    }

    private synchronized void write(String name, String text) {
        File tmp = new File(dir, name + ".new");
        try {
            FileOutputStream out = new FileOutputStream(tmp);
            try {
                out.write(text.getBytes("UTF-8"));
                out.getFD().sync();
            } finally {
                out.close();
            }
            if (!tmp.renameTo(new File(dir, name))) throw new IOException("rename");
        } catch (IOException e) {
            System.out.println("could not save " + name + ": " + e);
        }
    }

    public void add(Trip t) {
        StringBuilder b = new StringBuilder();
        synchronized (trips) { // the talking thread reads them too
            trips.add(t);
            while (trips.size() > KEEP) trips.remove(0);
            for (Trip x : trips) b.append(x.line()).append('\n');
        }
        write("trips", b.toString());
    }

    public void current(Trip t) {
        if (t != null) write("current", t.line() + "\n");
        else new File(dir, "current").delete();
    }

    public Learned learned() {
        List<String> l = lines("learned");
        return l.isEmpty() ? new Learned() : Learned.parse(l.get(0));
    }

    /** the best runs, for Race */
    void runs(coach.core.Race r) { for (String l : lines("runs")) { coach.core.Race.Run x = coach.core.Race.Run.parse(l); if (x != null) r.runs.add(x); } }
    void keep(coach.core.Race r) {
        StringBuilder b = new StringBuilder();
        synchronized (r.runs) { for (coach.core.Race.Run x : r.runs) b.append(x.line()).append('\n'); }
        if (b.length() == 0) new File(dir, "runs").delete(); else write("runs", b.toString());
    }

    public void learned(Learned l) { write("learned", l.line() + "\n"); }
}
