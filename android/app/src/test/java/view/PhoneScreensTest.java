package view;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import awt.Display;
import awt.EventQueue;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import swing.AbstractButton;
import swing.JComponent;
import swing.JScrollPane;
import swing.SwingUtilities;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;

import static org.junit.Assert.assertTrue;

/**
 * Draws the game's own screens, as the phone app shows them, into pictures (the same screens the computer version
 * draws in a phone-sized window).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class PhoneScreensTest {
    private static final int WIDTH = 366;
    private static final int HEIGHT = 820;
    private static final float SCALE = Float.parseFloat(System.getProperty("shots.scale", "1"));
    private static Bitmap bitmap;

    @Before
    public void setUpPhone() throws Exception {
        if (bitmap != null) {
            return;
        }
        File home = Files.createTempDirectory("pantherludo").toFile();
        System.setProperty("pantherludo.home", home.getAbsolutePath());
        bitmap = Bitmap.createBitmap(Math.round(WIDTH * SCALE), Math.round(HEIGHT * SCALE), Bitmap.Config.ARGB_8888);
        Display.setHost(new Display.Host() {
            @Override
            public Canvas lockCanvas() {
                return new Canvas(bitmap);
            }

            @Override
            public void unlockCanvas(Canvas canvas) {
            }

            @Override
            public void showKeyboard(boolean show) {
            }

            @Override
            public void setClipboard(String text) {
            }

            @Override
            public String getClipboard() {
                return null;
            }

            @Override
            public void chooseFile(boolean save, String name, String[] extensions,
                                   java.util.function.Consumer<File> done) {
                done.accept(null);
            }

            @Override
            public void exit() {
            }
        });
        Display.setScreen(Math.round(WIDTH * SCALE), Math.round(HEIGHT * SCALE), SCALE);
        EventQueue.invokeAndWait(Theme::setUp);
    }

    private static boolean press(awt.Container box, String text) {
        for (awt.Component c : box.getComponents()) {
            if (c instanceof AbstractButton b && c.isShowing() && text.equalsIgnoreCase(b.getText())) {
                b.doClick();
                return true;
            }
            if (c instanceof awt.Container k && press(k, text)) {
                return true;
            }
        }
        return false;
    }

    private static MainFrame frame;

    private static void show(JComponent screen) throws Exception {
        EventQueue.invokeAndWait(() -> {
            if (frame != null) {
                frame.dispose();
            }
            frame = new MainFrame();
            frame.setUndecorated(true);
            frame.addScreen("s", screen);
            frame.showScreen("s", false);
            frame.setVisible(true);
        });
        Thread.sleep(900);
    }

    private static void dump(awt.Component c, String in, int depth) {
        if (depth > Integer.getInteger("dump", -1)) {
            return;
        }
        System.out.println(in + c.getClass().getName().replaceAll(".*\\.", "") + " " + c.getX() + "," + c.getY()
                + " " + c.getWidth() + "x" + c.getHeight() + " pref " + c.getPreferredSize().width + "x" + c.getPreferredSize().height + (c.isVisible() ? "" : " hidden")
                + (c.isOpaque() ? " opaque" : "")
                + (c instanceof swing.JLabel l ? " '" + l.getText() + "'" : c instanceof AbstractButton b ? " ["
                + b.getText() + "]" : ""));
        if (c instanceof awt.Container k) {
            for (awt.Component x : k.getComponents()) {
                dump(x, in + "  ", depth + 1);
            }
        }
    }

    private static void shoot(String name) throws Exception {
        Thread.sleep(600);
        if (Integer.getInteger("dump", -1) >= 0) {
            EventQueue.invokeAndWait(() -> {
                for (awt.Window w : Display.windows()) {
                    dump(w, name + ": ", 0);
                }
            });
        }
        // The screen keeps drawing its animations: the picture is copied on the event thread, between two frames.
        Bitmap[] picture = new Bitmap[1];
        EventQueue.invokeAndWait(() -> {
            Display.repaint();
            Display.paintNow();
            picture[0] = bitmap.copy(Bitmap.Config.ARGB_8888, false);
        });
        File dir = new File(System.getProperty("shots.dir", "build/shots"));
        dir.mkdirs();
        File out = new File(dir, name + ".png");
        try (FileOutputStream f = new FileOutputStream(out)) {
            picture[0].compress(Bitmap.CompressFormat.PNG, 100, f);
        }
        assertTrue(out.length() > 0);
    }

    @Test
    public void welcome() throws Exception {
        show(new WelcomePanel());
        shoot("welcome");
    }

    @Test
    public void login() throws Exception {
        show(new AdminLoginPanel());
        shoot("login");
    }

    @Test
    public void menu() throws Exception {
        MenuPanel[] m = new MenuPanel[1];
        EventQueue.invokeAndWait(() -> {
            m[0] = new MenuPanel();
            m[0].showSession(false, "islam");
            m[0].setCanContinue(false);
        });
        show(m[0]);
        shoot("menu");
    }

    @Test
    public void setup() throws Exception {
        JComponent[] s = new JComponent[1];
        EventQueue.invokeAndWait(() -> s[0] = Widgets.scrollWhenSmall(new SetupPanel()));
        show(s[0]);
        shoot("setup");
    }

    @Test
    public void history() throws Exception {
        HistoryPanel[] h = new HistoryPanel[1];
        EventQueue.invokeAndWait(() -> {
            h[0] = new HistoryPanel();
            java.time.LocalDateTime t0 = java.time.LocalDateTime.of(2026, 12, 13, 19, 40);
            h[0].setAdmin(false);
            h[0].showRecords(new model.GameHistory.ReadResult(java.util.List.of(
                    new model.GameHistory.GameRecord(6, model.Game.Level.MEDIUM, t0,
                            java.util.List.of("Fahid", "Islam", "Rami"), java.time.Duration.ofMinutes(24)),
                    new model.GameHistory.GameRecord(5, model.Game.Level.EASY, t0.minusHours(2),
                            java.util.List.of("Islam", "Ghazal"), java.time.Duration.ofMinutes(11)),
                    new model.GameHistory.GameRecord(4, model.Game.Level.HARD, t0.minusDays(1),
                            java.util.List.of("Rami", "Fahid", "Ghazal", "Islam"), java.time.Duration.ofMinutes(38)),
                    new model.GameHistory.GameRecord(3, model.Game.Level.MEDIUM, t0.minusDays(1).minusHours(4),
                            java.util.List.of("Ghazal", "Rami"), java.time.Duration.ofMinutes(18))), 0));
        });
        show(h[0]);
        shoot("history");
    }

    @Test
    public void settings() throws Exception {
        JComponent[] s = new JComponent[1];
        EventQueue.invokeAndWait(() -> s[0] = Widgets.scrollWhenSmall(new SettingsPanel(true, true)));
        show(s[0]);
        shoot("settings");
    }

    @Test
    public void online() throws Exception {
        JComponent[] s = new JComponent[1];
        EventQueue.invokeAndWait(() -> s[0] = Widgets.scrollWhenSmall(new OnlinePanel()));
        show(s[0]);
        shoot("online");
    }

    @Test
    public void profile() throws Exception {
        JComponent[] s = new JComponent[1];
        EventQueue.invokeAndWait(() -> s[0] = Widgets.scrollWhenSmall(new ProfilePanel()));
        show(s[0]);
        shoot("profile");
    }

    @Test
    public void questions() throws Exception {
        AdminHomePanel[] a = new AdminHomePanel[1];
        EventQueue.invokeAndWait(() -> {
            a[0] = new AdminHomePanel();
            a[0].showQuestions(model.QuestionBank.startingQuestions());
            a[0].setUser("admin");
        });
        show(a[0]);
        shoot("questions");
    }
}
