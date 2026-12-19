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
        // The fade-in of a new screen does not run in this test, so the screen is shown as it is at its end.
        finishFades(root);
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

    /**
     * Puts every view that is still fading or growing in at the end of its animation.
     */
    private static void finishFades(View view) {
        if (view.getAlpha() < 1f) {
            view.animate().cancel();
            view.setAlpha(1f);
        }
        if (view.getScaleX() < 1f || view.getTranslationY() != 0f) {
            view.animate().cancel();
            view.setScaleX(1f);
            view.setScaleY(1f);
            view.setTranslationY(0f);
        }
        if (view instanceof android.view.ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                finishFades(group.getChildAt(i));
            }
        }
    }

    private static void dump(View view, int depth) {
        if (depth > 9) {
            return;
        }
        System.out.println("  ".repeat(depth) + view.getClass().getSimpleName() + " " + view.getLeft() + ","
                + view.getTop() + " " + view.getWidth() + "x" + view.getHeight() + " vis=" + view.getVisibility()
                + " a=" + view.getAlpha() + " ty=" + view.getTranslationY());
        if (view instanceof android.view.ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                dump(group.getChildAt(i), depth + 1);
            }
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
        // The opening of a new match: the scratches with the title, then the card of every player.
        idle(1500);
        shot(activity, "09_intro_scratches");
        idle(1300);
        shot(activity, "10_intro_card");
        idle(8000);
        shot(activity, "11_game");
        Stage stage = app.stage();
        assertNotNull(stage.screen());
        view.GameScreen game = (view.GameScreen) stage.screen();
        game.setViewMode(view.BoardView.ViewMode.RAISED, false);
        idle(300);
        shot(activity, "12_game_3d");
        game.setViewMode(view.BoardView.ViewMode.FIRST_PERSON, false);
        idle(300);
        shot(activity, "13_game_first_person");
        // The board looks and the weather of Settings.
        app.settingChanged(model.Settings.BOARD_LOOK, "BLACK");
        game.setViewMode(view.BoardView.ViewMode.FLAT, false);
        idle(300);
        shot(activity, "14_game_black_board");
        app.settingChanged(model.Settings.BOARD_LOOK, "LIGHT");
        app.settingChanged(model.Settings.TIME_OF_DAY, "NIGHT");
        app.settingChanged(model.Settings.WEATHER, "RAIN");
        idle(300);
        shot(activity, "15_game_night_rain");
        app.settingChanged(model.Settings.TIME_OF_DAY, "DAY");
        app.settingChanged(model.Settings.WEATHER, "CLEAR");
        // PICK ANY COLOR, on its own.
        view.ColorPickerView picker = new view.ColorPickerView(activity, 0xFF2EE66B);
        picker.measure(View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        picker.layout(0, 0, picker.getMeasuredWidth(), picker.getMeasuredHeight());
        Bitmap picture = Bitmap.createBitmap(picker.getWidth(), picker.getHeight(), Bitmap.Config.ARGB_8888);
        picture.eraseColor(0xFFFFFFFF);
        picker.draw(new android.graphics.Canvas(picture));
        File dir = new File(System.getProperty("shots.dir", "build/shots"));
        try (FileOutputStream out = new FileOutputStream(new File(dir, "16_pick_any_color.png"))) {
            picture.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        app.settingsChosen();
        idle(300);
        shot(activity, "17_settings");
        // The sound part of Settings: where the music comes from, and read aloud.
        android.widget.ScrollView scroll = findScroll(activity.getWindow().getDecorView());
        if (scroll != null) {
            scroll.scrollTo(0, 2600);
            idle(200);
            shot(activity, "18_settings_sound");
        }
        // First person with the minimap.
        app.showMenu();
        idle(300);
        app.startRequested(Game.Level.MEDIUM, Game.Mode.CLASSIC, setups);
        idle(12000);
        view.GameScreen again = (view.GameScreen) app.stage().screen();
        again.setViewMode(view.BoardView.ViewMode.FIRST_PERSON, false);
        idle(400);
        shot(activity, "19_first_person_minimap");
        // Play Online.
        app.onlineChosen();
        idle(400);
        shot(activity, "20_online");
        // The tutorial: its first step, then its fourth.
        app.howToPlayChosen();
        idle(800);
        shot(activity, "21_tutorial_1");
        java.lang.reflect.Field tutorialField = AppController.class.getDeclaredField("tutorial");
        tutorialField.setAccessible(true);
        Object tutorial = tutorialField.get(app);
        for (int i = 0; i < 3; i++) {
            ((view.TutorialCard.Listener) tutorial).nextChosen();
            idle(300);
        }
        shot(activity, "22_tutorial_4");
        app.tutorialEnded();
        idle(300);
        // A test game of the admin, with its test panel.
        java.lang.reflect.Field testField = AppController.class.getDeclaredField("testGame");
        testField.setAccessible(true);
        java.lang.reflect.Field adminField = AppController.class.getDeclaredField("admin");
        adminField.setAccessible(true);
        model.Admin admin = (model.Admin) adminField.get(app);
        admin.ensureDefaultAccount();
        boolean loggedIn = admin.login("admin", "PantherLudo-Admin-2026".toCharArray()).isSuccess();
        System.out.println("admin logged in: " + loggedIn);
        if (loggedIn) {
            testField.setBoolean(app, true);
            app.startRequested(Game.Level.MEDIUM, Game.Mode.CLASSIC, setups);
            idle(12000);
            view.GameScreen test = (view.GameScreen) app.stage().screen();
            java.lang.reflect.Method open = view.GameScreen.class.getDeclaredMethod("openTestSheet");
            open.setAccessible(true);
            open.invoke(test);
            idle(500);
            shot(activity, "23_test_panel");
        }
    }

    private static android.widget.ScrollView findScroll(View view) {
        if (view instanceof android.widget.ScrollView scroll) {
            return scroll;
        }
        if (view instanceof android.view.ViewGroup group) {
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                android.widget.ScrollView found = findScroll(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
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
