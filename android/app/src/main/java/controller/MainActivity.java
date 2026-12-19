package controller;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.view.WindowInsets;
import android.window.OnBackInvokedDispatcher;

import java.nio.file.Path;

import model.Settings;
import view.Sounds;
import view.Speech;
import view.Stage;
import view.Texts;
import view.Ui;

/**
 * Panther Ludo on an Android phone: the one activity of the app. It keeps the game's data in the app's own folder,
 * prepares the look, the texts and the sounds, and hands everything else to the app controller.
 */
public class MainActivity extends Activity {

    private AppController app;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Path data = getFilesDir().toPath().resolve("data");
        try {
            java.nio.file.Files.createDirectories(data);
        } catch (java.io.IOException ignored) {
            // The model makes it when it first saves.
        }
        Settings.useDataDirectoryForThisRun(data);
        Ui.init(this);
        Texts.init(this);
        Sounds.init(this);
        Speech.init(this);
        Stage stage = new Stage(this);
        // The app draws under the status bar and the navigation bar; its screens keep clear of them.
        stage.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()
                    | WindowInsets.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(stage);
        app = new AppController(this, stage, data);
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> {
            if (!app.back()) {
                app.rememberMusic();
                finish();
            }
        });
        app.start();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (app != null) {
            app.rememberMusic();
        }
        Sounds.pauseForBackground();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Sounds.resumeFromBackground();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent result) {
        super.onActivityResult(requestCode, resultCode, result);
        app.fileChosen(requestCode, resultCode, result);
    }
}
