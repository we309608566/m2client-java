import java.io.File;
import java.io.IOException;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.jootnet.m2client.map.Map;
import org.jootnet.m2client.map.internal.Maps;
import org.jootnet.m2client.ui.GamePanel;

/** Desktop entry point. Paths can be overridden with command-line options or system properties. */
public final class Main {
    private static final String DEFAULT_ROOT = "/storage/emulated/0/mir2";

    private Main() {}

    public static void main(String[] args) throws IOException {
        configurePaths(args);
        SwingUtilities.invokeLater(() -> {
            Map map = Maps.get(System.getProperty("org.jootnet.m2client.map.id", "0"));
            if (map == null) {
                System.err.println("Unable to load map. Check --root/--map-dir and --map-id.");
                return;
            }
            map.move(333, 330);
            JFrame frame = new JFrame("Mir2 Java Client");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1366, 768);
            frame.setLocationRelativeTo(null);
            JPanel gamePanel = new GamePanel(map);
            frame.setContentPane(gamePanel);
            frame.setVisible(true);
        });
    }

    private static void configurePaths(String[] args) {
        String root = System.getProperty("org.jootnet.m2client.root",
                System.getenv().getOrDefault("MIR2_ROOT", DEFAULT_ROOT));
        String data = new File(root, "data").getPath();
        String map = new File(root, "map").getPath();
        String wav = new File(root, "wav").getPath();

        for (int i = 0; i < args.length; i++) {
            if ("--root".equals(args[i]) && i + 1 < args.length) {
                root = args[++i];
                data = new File(root, "data").getPath();
                map = new File(root, "map").getPath();
                wav = new File(root, "wav").getPath();
            } else if ("--data-dir".equals(args[i]) && i + 1 < args.length) {
                data = args[++i];
            } else if ("--map-dir".equals(args[i]) && i + 1 < args.length) {
                map = args[++i];
            } else if ("--wav-dir".equals(args[i]) && i + 1 < args.length) {
                wav = args[++i];
            } else if ("--map-id".equals(args[i]) && i + 1 < args.length) {
                System.setProperty("org.jootnet.m2client.map.id", args[++i]);
            }
        }

        System.setProperty("org.jootnet.m2client.root", root);
        System.setProperty("org.jootnet.m2client.data.dir", data);
        System.setProperty("org.jootnet.m2client.map.dir", map);
        System.setProperty("org.jootnet.m2client.wav.dir", wav);
        System.out.println("MIR2 root: " + root);
        System.out.println("Data directory: " + data);
        System.out.println("Map directory: " + map);
        System.out.println("WAV directory: " + wav);
    }
}
