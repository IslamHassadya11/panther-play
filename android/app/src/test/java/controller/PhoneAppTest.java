package controller;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import awt.Display;
import awt.EventQueue;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import swing.AbstractButton;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertTrue;

/**
 * Runs the whole game as the phone app does (the computer's own program), goes from the welcome screen into a match
 * and takes pictures on the way.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class PhoneAppTest {
    private static final int WIDTH = 366;
    private static final int HEIGHT = 820;
    private Bitmap bitmap;

    private void startPhone() throws Exception {
        // The app starts as on a phone: its screen starts the computer's program.
        org.robolectric.Robolectric.buildActivity(phone.MainActivity.class).setup();
        assertTrue(new File(System.getProperty("pantherludo.home")).isDirectory());
        // Robolectric has no real screen surface: the frames are drawn into a picture instead.
        bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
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
        Display.setScreen(WIDTH, HEIGHT, 1f);
    }

    private static boolean press(awt.Container box, String text) {
        for (awt.Component c : box.getComponents()) {
            if (c instanceof AbstractButton b && c.isShowing() && b.isEnabled() && text.equalsIgnoreCase(b.getText())) {
                b.doClick();
                return true;
            }
            if (c instanceof awt.Container k && press(k, text)) {
                return true;
            }
        }
        return false;
    }

    private static void press(String text) throws Exception {
        boolean[] done = new boolean[1];
        for (int tries = 0; tries < 40 && !done[0]; tries++) {
            EventQueue.invokeAndWait(() -> {
                for (int i = Display.windows().size() - 1; i >= 0 && !done[0]; i--) {
                    done[0] = press(Display.windows().get(i), text);
                }
            });
            if (!done[0]) {
                Thread.sleep(250);
            }
        }
        assertTrue("no key " + text, done[0]);
    }

    private static void names(String... names) throws Exception {
        EventQueue.invokeAndWait(() -> {
            int[] k = {0};
            for (awt.Window w : Display.windows()) {
                fill(w, names, k);
            }
        });
    }

    private static void fill(awt.Container box, String[] names, int[] k) {
        for (awt.Component c : box.getComponents()) {
            if (c instanceof swing.JTextField f && !(c instanceof swing.JPasswordField) && c.isShowing()
                    && k[0] < names.length) {
                f.setText(names[k[0]++]);
            } else if (c instanceof awt.Container x) {
                fill(x, names, k);
            }
        }
    }

    private void shoot(String name) throws Exception {
        Bitmap[] picture = new Bitmap[1];
        EventQueue.invokeAndWait(() -> {
            Display.repaint();
            Display.paintNow();
            picture[0] = bitmap.copy(Bitmap.Config.ARGB_8888, false);
        });
        File dir = new File(System.getProperty("shots.dir", "build/shots"));
        dir.mkdirs();
        try (FileOutputStream f = new FileOutputStream(new File(dir, name + ".png"))) {
            picture[0].compress(Bitmap.CompressFormat.PNG, 100, f);
        }
    }

    @Test
    public void fromWelcomeIntoAMatch() throws Exception {
        startPhone();
        Thread.sleep(3000);
        shoot("app_01_welcome");
        press("Let's play");
        Thread.sleep(1500);
        shoot("app_02_menu");
        press("Not now");
        Thread.sleep(800);
        press("New Game");
        Thread.sleep(1500);
        shoot("app_03_setup");
        names("Islam", "Rami");
        Thread.sleep(500);
        press("Start Game");
        for (int i = 0; i < 8; i++) {
            Thread.sleep(700);
            shoot("app_04_intro_" + i);
        }
        Thread.sleep(4000);
        shoot("app_05_game");
        press("Roll Dice");
        Thread.sleep(250);
        shoot("app_06_rolling");
        Thread.sleep(1500);
        shoot("app_07_rolled");
    }
}
