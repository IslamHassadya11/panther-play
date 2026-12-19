package phone;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.function.Consumer;

/**
 * The app on the phone: it runs the very same game as on the computer (its model, screens and controllers) and shows
 * its window on the whole phone screen.
 */
public class MainActivity extends Activity {
    /** The approved phone screens are this many of the game's pixels wide. */
    static final float PHONE_WIDTH = 366f;
    private static final int OPEN_FILE = 41;
    private static final int SAVE_FILE = 42;
    private static boolean started;
    private ScreenView screen;
    private Consumer<File> fileDone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        screen = new ScreenView(this);
        setContentView(screen);
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, screen::back);
        awt.Display.setHost(screen);
        view.PhoneVoice.setContext(getApplicationContext());
        if (!started) {
            started = true;
            File home = getFilesDir();
            System.setProperty("pantherludo.home", home.getAbsolutePath());
            System.setProperty("java.awt.headless", "false");
            new Thread(() -> {
                copyMusic(new File(home, "music"));
                controller.AppController.main(new String[0]);
            }, "start").start();
        }
    }

    /** The songs come inside the app; the game plays them from its folder, as on the computer. */
    private void copyMusic(File folder) {
        try {
            String[] names = getAssets().list("music");
            if (names == null) {
                return;
            }
            folder.mkdirs();
            for (String name : names) {
                File target = new File(folder, name);
                try (InputStream in = getAssets().open("music/" + name)) {
                    long size = in.available();
                    if (target.isFile() && target.length() == size && size > 0) {
                        continue;
                    }
                    File part = new File(folder, name + ".part");
                    Files.copy(in, part.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    if (!part.renameTo(target)) {
                        part.delete();
                    }
                }
            }
        } catch (IOException ignored) {
            // The game plays without songs.
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            screen.requestFocus();
        }
    }

    /** Opens the phone's file picker for the game. */
    void chooseFile(boolean save, String suggestedName, String[] extensions, Consumer<File> done) {
        runOnUiThread(() -> {
            fileDone = done;
            Intent intent = new Intent(save ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            if (save && suggestedName != null) {
                intent.putExtra(Intent.EXTRA_TITLE, suggestedName);
            }
            try {
                startActivityForResult(intent, save ? SAVE_FILE : OPEN_FILE);
            } catch (RuntimeException e) {
                finishChoosing(null);
            }
        });
    }

    private void finishChoosing(File file) {
        Consumer<File> done = fileDone;
        fileDone = null;
        if (done != null) {
            done.accept(file);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Uri uri = (resultCode == RESULT_OK && data != null) ? data.getData() : null;
        if (uri == null) {
            finishChoosing(null);
            return;
        }
        String name = nameOf(uri);
        File folder = new File(getCacheDir(), "files");
        folder.mkdirs();
        File file = new File(folder, name);
        if (requestCode == OPEN_FILE) {
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                Files.copy(in, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                finishChoosing(file);
            } catch (IOException | RuntimeException e) {
                finishChoosing(null);
            }
        } else {
            // The game writes the file here; once it is written it goes to the place the player chose.
            file.delete();
            watchSave(file, uri);
            finishChoosing(file);
        }
    }

    private void watchSave(File file, Uri uri) {
        android.os.FileObserver observer = new android.os.FileObserver(file.getParentFile(),
                android.os.FileObserver.CLOSE_WRITE) {
            @Override
            public void onEvent(int event, String path) {
                if (path == null || !path.equals(file.getName())) {
                    return;
                }
                stopWatching();
                try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                    Files.copy(file.toPath(), out);
                } catch (IOException | RuntimeException ignored) {
                    // The file stays in the app.
                }
            }
        };
        observer.startWatching();
        screen.keep(observer);
    }

    private String nameOf(Uri uri) {
        String name = null;
        try (android.database.Cursor c = getContentResolver().query(uri,
                new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                name = c.getString(0);
            }
        } catch (RuntimeException ignored) {
            // A picker that does not tell the name.
        }
        if (name == null || name.isBlank()) {
            name = "file";
        }
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        screen.requestLayout();
    }
}
