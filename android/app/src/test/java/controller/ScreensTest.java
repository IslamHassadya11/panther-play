package controller;

import android.graphics.Bitmap;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;
import java.util.List;

import model.ComputerPlayer;
import model.Game;
import model.Player;
import view.Stage;

import static org.junit.Assert.assertNotNull;

/**
 * Opens every main screen of the app on a phone of 411 x 891 dp and draws it into a picture, so the screens can be
 * looked at; it also checks that each opens without an error.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h891dp-xxhdpi")
public class ScreensTest {

    private static void idle(long millis) {
        long until = System.currentTimeMillis() + millis;
        while (System.currentTimeMillis() < until) {
            ShadowLooper.idleMainLooper(50, java.util.concurrent.TimeUnit.MILLISECONDS);
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        ShadowLooper.idleMainLooper();
    }

    private static void shot(MainActivity activity, String name) throws Exception {
        View root = activity.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(root.getWidth() > 0 ? root.getWidth() : 1233,
                View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(root.getHeight() > 0 ? root.getHeight()
                : 2673, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, root.getMeasuredWidth(), root.getMeasuredHeight());
        Bitmap picture = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new android.graphics.Canvas(picture));
        File dir = new File(System.getProperty("shots.dir", "build/shots"));
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            picture.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    @Test
    public void everyScreenOpens() throws Exception {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity activity = controller.get();
        idle(400);
        shot(activity, "01_welcome");
        java.lang.reflect.Field field = MainActivity.class.getDeclaredField("app");
        field.setAccessible(true);
        AppController app = (AppController) field.get(activity);
        assertNotNull(app);
        app.adminChosen();
        idle(300);
        shot(activity, "02_login");
        app.guestChosen();
        idle(300);
        shot(activity, "03_menu");
        app.newGameChosen();
        idle(300);
        shot(activity, "04_setup");
        app.historyChosen();
        idle(300);
        shot(activity, "05_history");
        app.settingsChosen();
        idle(300);
        shot(activity, "06_settings");
        app.achievementsChosen();
        idle(300);
        shot(activity, "07_achievements");
        app.howToPlayChosen();
        idle(300);
        shot(activity, "08_rules");
        List<Player.Setup> setups = List.of(
                new Player.Setup("Lea", color("Green")),
                new Player.Setup("Fahid", color("Blue"), ComputerPlayer.Skill.MEDIUM),
                new Player.Setup("Islam", color("Yellow"), ComputerPlayer.Skill.MEDIUM),
                new Player.Setup("Rami", color("Red"), ComputerPlayer.Skill.MEDIUM));
        app.startRequested(Game.Level.MEDIUM, Game.Mode.CLASSIC, setups);
        idle(800);
        shot(activity, "09_game");
        Stage stage = app.stage();
        assertNotNull(stage.screen());
    }

    private static Player.Color color(String name) {
        for (Player.Color color : Player.Color.PRESETS) {
            if (color.name().equals(name)) {
                return color;
            }
        }
        throw new IllegalArgumentException(name);
    }
}
