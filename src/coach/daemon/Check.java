package coach.daemon;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Map;
import java.util.TreeMap;

/** How it does in this car: how quickly the pages draw, and whether the engine's readings came. For a page on the USB stick. Nothing about where the car was */
final class Check {
    private final File file;
    private final Map<String, String> notes = new TreeMap<String, String>();

    Check(File dir) {
        file = new File(dir, "check");
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            try { for (String l; (l = in.readLine()) != null && notes.size() < 80; ) { int i = l.indexOf(": "); if (i > 0) notes.put(l.substring(0, i), l.substring(i + 2)); } } finally { in.close(); }
        } catch (IOException none) { }
    }

    /** "what: how it went", the newest of each */
    synchronized void note(String l) {
        int i = l.indexOf(": ");
        if (i < 1 || i > 60 || l.length() > 200 || notes.size() >= 80 && !notes.containsKey(l.substring(0, i))) return;
        notes.put(l.substring(0, i), l.substring(i + 2));
        try { write(file, text()); } catch (IOException e) { System.out.println("check: " + e); }
    }
    private String text() {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, String> x : notes.entrySet()) b.append(x.getKey()).append(": ").append(x.getValue()).append('\n');
        return b.toString();
    }
    synchronized void save(File to, String settings) throws IOException { write(to, "Hybrid Coach check\n" + text() + "settings: " + settings + "\n"); }

    private static void write(File to, String s) throws IOException {
        FileOutputStream out = new FileOutputStream(to);
        try {
            out.write(s.getBytes("UTF-8"));
            out.getFD().sync();
        } finally {
            out.close();
        }
    }
}
