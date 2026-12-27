package coach.daemon;

import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.SystemClock;
import coach.core.Csv;
import coach.core.Meter;
import coach.core.Trip;
import coach.core.Wire;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Hybrid Coach's recorder: reads the car 5 times a second, keeps the drives, and tells the screen. Started and restarted by NEMESIS. */
public final class Daemon {
    private static final long CLOCK_SET = 1767225600000L; // 2026: before that the head unit doesn't know the time yet
    private static final class Client { LocalSocket s; OutputStream out; boolean greeted; volatile boolean side; }

    private final List<Client> clients = new ArrayList<Client>();

    public static void main(String[] a) throws Exception {
        if (a.length > 1 && a[1].equals("restore")) { // the package is being removed or updated
            for (int i = 0; i < 3 && !new Lights(new File(a[0])).giveBack(); i++) { }
            System.exit(0);
        }
        new Daemon().run(new File(a[0]));
    }

    private Lights lights;
    private Check check;

    /** the drive under way, for the thread that saves */
    private volatile String underWay;

    /** where the head unit has a USB stick, or null; never a folder without one, that would fill the car's own storage */
    private static File usb() throws IOException {
        String[] places = { "/storage/usb0", "/mnt/media_rw/usb0", "/storage/usb1", "/mnt/media_rw/usb1" };
        java.util.Set<String> mounted = new java.util.HashSet<String>();
        BufferedReader in = new BufferedReader(new FileReader("/proc/mounts"));
        try {
            for (String l; (l = in.readLine()) != null; ) { String[] p = l.split(" "); if (p.length > 1) mounted.add(p[1]); }
        } finally {
            in.close();
        }
        for (String p : places) if (mounted.contains(p)) return new File(p);
        return null;
    }

    private String save(Store store, String asked) {
        try {
            File to = usb();
            if (to == null) return "X nousb\n";
            Trip now = underWay == null ? null : Trip.parse(underWay);
            if (now != null && now.km < 0.3) now = null;
            String[] how = asked.split(" ");
            int minutes = how.length > 1 ? Integer.parseInt(how[1]) : 0, heat = how.length > 2 ? Integer.parseInt(how[2]) : Trip.HALF;
            double factor = how.length > 3 ? Double.parseDouble(how[3]) : 1, price = how.length > 4 ? Double.parseDouble(how[4]) : 0;
            List<Trip> all;
            synchronized (store.trips) { all = new ArrayList<Trip>(store.trips); }
            if (now != null) all.add(now);
            all = Trip.merge(all, minutes);
            for (int i = 0; i < all.size(); i++) all.set(i, all.get(i).corrected(factor));
            String text = Csv.of(all, now != null, heat, price, how.length > 5 && how[5].equals("1"));
            int n = all.size();
            FileOutputStream out = new FileOutputStream(new File(to, "hybridcoach-drives.csv"));
            try {
                out.write(text.getBytes("UTF-8"));
                out.getFD().sync();
            } finally {
                out.close();
            }
            try { check.save(new File(to, "hybridcoach-check.txt"), store.settings()); } catch (IOException e) { System.out.println("check: " + e); }
            System.out.println("saved " + n + " drives to " + to);
            return "X " + n + "\n";
        } catch (Exception e) {
            System.out.println("save: " + e);
            return "X failed\n";
        }
    }

    private final coach.core.Race race = new coach.core.Race();
    private volatile boolean forget;
    private volatile double lat, lon;
    private volatile long placed;

    private void place(String l) {
        try {
            String[] p = l.split(" ");
            double a = Double.parseDouble(p[1]), o = Double.parseDouble(p[2]);
            if (Math.abs(a) > 90 || Math.abs(o) > 180) return;
            lat = a; lon = o;
            placed = SystemClock.elapsedRealtime();
        } catch (RuntimeException notOne) { }
    }

    /** the part of the app that works in the background (ring, sound, summary): started again when it isn't there */
    private long asked = -60000;
    private void side(long now) {
        if (now - asked < 60000) return;
        synchronized (clients) { for (Client c : clients) if (c.side) return; }
        asked = now;
        new Thread("side") {
            @Override public void run() {
                try {
                    Process p = new ProcessBuilder("/system/bin/am", "startservice", "--user", "0", "-n", "io.github.hybridcoach/.Side").redirectErrorStream(true).start();
                    p.getOutputStream().close();
                    byte[] b = new byte[512];
                    while (p.getInputStream().read(b) > 0) { }
                    p.waitFor();
                } catch (Exception e) {
                    System.out.println("side: " + e);
                }
            }
        }.start();
    }

    /** what one screen asks for, until it's gone */
    private void hear(final Client c, final Store store) {
        Thread t = new Thread("hear") {
            @Override public void run() {
                try {
                    BufferedReader in = new BufferedReader(new InputStreamReader(c.s.getInputStream(), "UTF-8"), 64);
                    for (String l; (l = in.readLine()) != null; ) {
                        if (l.startsWith("E")) words.offer(save(store, l));
                        else if (l.equals("S")) c.side = true;
                        else if (l.startsWith("G ")) place(l);
                        else if (l.startsWith("P ")) check.note(l.substring(2));
                        else if (l.startsWith("H ")) lights.choose(l.substring(2));
                        else if (l.startsWith("K ")) {
                            store.settings(l.substring(2));
                            if (l.contains(" b.places=false")) forget = true; // the routes go with it
                        }
                    }
                } catch (IOException gone) { }
            }
        };
        t.setDaemon(true);
        t.start();
    }

    private void listen(final Store store) {
        Thread t = new Thread("screens") {
            @Override public void run() {
                while (true) {
                    LocalServerSocket server = null;
                    try {
                        server = new LocalServerSocket(Wire.SOCKET);
                        while (true) {
                            Client c = new Client();
                            c.s = server.accept();
                            c.out = c.s.getOutputStream();
                            synchronized (clients) {
                                if (clients.size() < 4) { clients.add(c); hear(c, store); } else c.s.close();
                            }
                        }
                    } catch (Exception e) {
                        System.out.println("socket: " + e);
                    }
                    try { if (server != null) server.close(); } catch (Exception e) { }
                    SystemClock.sleep(5000);
                }
            }
        };
        t.setDaemon(true);
        t.start();
    }

    /** a screen that stops reading must never hold up the drive, so another thread does the talking */
    private final java.util.concurrent.ArrayBlockingQueue<String> words = new java.util.concurrent.ArrayBlockingQueue<String>(20);

    private void talk(final Store store) {
        Thread t = new Thread("talk") {
            @Override public void run() {
                while (true) {
                    try { tell(words.take(), store); } catch (InterruptedException e) { return; }
                }
            }
        };
        t.setDaemon(true);
        t.start();
    }

    private void tell(String text, Store store) {
        List<Client> to;
        synchronized (clients) { to = new ArrayList<Client>(clients); }
        for (Client c : to) {
            try {
                if (!c.greeted) c.out.write(all(store).getBytes("UTF-8"));
                c.greeted = true;
                c.out.write(text.getBytes("UTF-8"));
            } catch (Exception gone) {
                try { c.s.close(); } catch (Exception e) { }
                synchronized (clients) { clients.remove(c); }
            }
        }
    }

    private boolean anyone() { synchronized (clients) { return !clients.isEmpty(); } }

    private static String all(Store store) {
        StringBuilder b = new StringBuilder("K ").append(store.settings()).append('\n');
        synchronized (store.trips) { for (Trip t : store.trips) b.append("T ").append(t.line()).append('\n'); }
        return b.append(".\n").toString();
    }

    private static coach.core.Sample read(Car car, Engine engine, long now) {
        coach.core.Sample s = car.read(now);
        s.coolant = engine.coolant();
        s.rpm = engine.rpm();
        return s;
    }

    private void run(File dir) {
        Store store = new Store(dir);
        Meter meter = new Meter(store.learned());
        Car car = new Car();
        check = new Check(dir);
        Engine engine = new Engine(check);
        engine.start();
        System.out.println("started, " + store.trips.size() + " drives kept");
        store.runs(race);
        lights = new Lights(dir);
        lights.start();
        listen(store);
        talk(store);
        long saved = 0, round = 0;
        while (true) {
            long now = SystemClock.elapsedRealtime();
            StringBuilder news = new StringBuilder();
            try {
                boolean fresh = now - placed < 30000;
                meter.lat = fresh ? lat : 0;
                meter.lon = fresh ? lon : 0;
                Trip before = meter.trip, done = meter.step(read(car, engine, now));
                Trip t = meter.trip;
                if (forget) { forget = false; if (!race.runs.isEmpty()) { synchronized (race.runs) { race.runs.clear(); } store.keep(race); } }
                if (done != null) { if (race.finish(done)) store.keep(race); } else race.step(t, meter.lat, meter.lon);
                lights.drive = meter.now.drive;
                lights.flow = meter.heating() ? Lights.HEATING : meter.flow();
                if (t != null && t.start != 0) t.end = t.start + (long) (t.sec * 1000);
                underWay = t == null ? null : t.line();
                long clock = System.currentTimeMillis();
                if (t != null && t.start == 0 && clock > CLOCK_SET) t.start = clock - (long) (t.sec * 1000);
                if (done != null) {
                    store.add(done);
                    news.append("T ").append(done.line()).append('\n');
                    System.out.println("drive kept: " + done.line());
                }
                if (before != null && t == null) { store.current(null); store.learned(meter.learned); }
                if (t != null) side(now);
                if (t != null && t.km >= 0.3 && now - saved >= 10000) {
                    saved = now;
                    store.current(t);
                    if (round % 6 == 0) store.learned(meter.learned);
                    round++;
                }
            } catch (Throwable e) { // a reading that broke something must not end the drive
                System.out.println("step: " + e);
                SystemClock.sleep(1000);
            }
            if (anyone()) {
                news.append("C ").append(meter.trip == null ? "-" : meter.trip.line()).append('\n').append("H ").append(lights.state).append('\n').append("Y ").append(lights.studio).append('\n').append("R ").append(race.ahead).append('\n').append(Wire.live(meter)).append('\n');
                words.offer(news.toString());
            }
            long rest = (meter.trip == null ? 1000 : 200) - (SystemClock.elapsedRealtime() - now);
            if (rest > 0) SystemClock.sleep(rest);
        }
    }
}
