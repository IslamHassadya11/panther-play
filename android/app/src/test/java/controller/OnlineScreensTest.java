package controller;

import android.graphics.Bitmap;
import android.view.View;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

import model.Game;
import model.Piece;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Two phones play online against a room server given with {@code -Dpantherludo.server}: Islam creates a room, Rami
 * joins it with its code, Islam starts the game, and both play turns; both phones must show the same game. Pictures
 * of both phones are taken along the way. Without a server given, the test is left out.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h891dp-xxhdpi")
public class OnlineScreensTest {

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

    private static void waitFor(java.util.function.BooleanSupplier done, long millis) {
        long until = System.currentTimeMillis() + millis;
        while (!done.getAsBoolean() && System.currentTimeMillis() < until) {
            idle(100);
        }
    }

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

    private static void shot(MainActivity activity, String name) throws Exception {
        View root = activity.getWindow().getDecorView();
        finishFades(root);
        root.measure(View.MeasureSpec.makeMeasureSpec(1233, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2673, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, root.getMeasuredWidth(), root.getMeasuredHeight());
        Bitmap picture = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new android.graphics.Canvas(picture));
        File dir = new File(System.getProperty("shots.dir", "build/shots"));
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            picture.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    private static AppController appOf(MainActivity activity) throws Exception {
        java.lang.reflect.Field field = MainActivity.class.getDeclaredField("app");
        field.setAccessible(true);
        return (AppController) field.get(activity);
    }

    private static Object field(Object owner, String name) throws Exception {
        java.lang.reflect.Field field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }

    private static GameController gameOf(AppController app) throws Exception {
        return (GameController) field(app, "gameController");
    }

    @Test
    public void twoPhonesPlayOnline() throws Exception {
        Assume.assumeTrue("no room server given", System.getProperty("pantherludo.server") != null);
        MainActivity islamPhone = Robolectric.buildActivity(MainActivity.class).setup().get();
        MainActivity ramiPhone = Robolectric.buildActivity(MainActivity.class).setup().get();
        idle(400);
        AppController islam = appOf(islamPhone);
        AppController rami = appOf(ramiPhone);
        islam.guestChosen();
        rami.guestChosen();
        idle(300);
        islam.onlineChosen();
        rami.onlineChosen();
        idle(400);
        shot(islamPhone, "online_1_islam_entry");
        OnlineController islamOnline = (OnlineController) field(islam, "online");
        OnlineController ramiOnline = (OnlineController) field(rami, "online");
        islamOnline.createRequested("Islam");
        waitFor(() -> {
            try {
                return field(islamOnline, "client") != null;
            } catch (Exception e) {
                return false;
            }
        }, 15_000);
        idle(1500);
        shot(islamPhone, "online_2_islam_room");
        Object client = field(islamOnline, "client");
        assertNotNull(client);
        String code = ((RoomClient) client).code();
        System.out.println("room code: " + code);
        ramiOnline.colorChosen(model.Player.Color.PRESETS.get(1));
        ramiOnline.joinRequested(code, "Rami");
        idle(4000);
        shot(islamPhone, "online_3_islam_room_two");
        shot(ramiPhone, "online_4_rami_room");
        islamOnline.startRequested();
        waitFor(() -> {
            try {
                return gameOf(islam) != null && gameOf(rami) != null;
            } catch (Exception e) {
                return false;
            }
        }, 15_000);
        idle(1500);
        GameController islamGame = gameOf(islam);
        GameController ramiGame = gameOf(rami);
        assertNotNull(islamGame);
        assertNotNull(ramiGame);
        shot(islamPhone, "online_5_islam_game");
        shot(ramiPhone, "online_6_rami_game");
        // Both play: whoever is on turn rolls and moves on their own phone.
        int actions = 0;
        long until = System.currentTimeMillis() + 60_000;
        while (actions < 24 && System.currentTimeMillis() < until && !islamGame.game().isOver()) {
            Game game = islamGame.game();
            boolean islamTurn = islamGame.online().isMine(game.playerToAct());
            GameController mover = islamTurn ? islamGame : ramiGame;
            Game moverGame = mover.game();
            if (moverGame.phase() == Game.Phase.AWAITING_ROLL) {
                mover.rollRequested();
                actions++;
            } else if (moverGame.phase() == Game.Phase.AWAITING_MOVE && !moverGame.movablePieces().isEmpty()) {
                Piece piece = moverGame.movablePieces().iterator().next();
                mover.pieceChosen(piece);
                actions++;
            } else if (moverGame.phase() == Game.Phase.SHOWING_NOTICE) {
                mover.noticeClosed();
            }
            idle(1500);
        }
        idle(3000);
        System.out.println("actions: " + actions + ", islam handled "
                + islamGame.game().phase() + ", rami " + ramiGame.game().phase());
        shot(islamPhone, "online_7_islam_after");
        shot(ramiPhone, "online_8_rami_after");
        assertTrue(actions > 4);
        // Both phones show the same game: the same panthers on the same squares.
        for (int p = 0; p < islamGame.game().players().size(); p++) {
            for (int k = 0; k < 4; k++) {
                assertEquals(islamGame.game().players().get(p).pieces().get(k).progress(),
                        ramiGame.game().players().get(p).pieces().get(k).progress());
            }
        }
    }
}
