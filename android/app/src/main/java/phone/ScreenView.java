package phone;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Canvas;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The phone screen the game's window is drawn on; it passes touches, keys and typing to the game. */
final class ScreenView extends SurfaceView implements SurfaceHolder.Callback, awt.Display.Host {
    private final MainActivity activity;
    private volatile boolean surfaceReady;
    private final List<Object> kept = new ArrayList<>();

    ScreenView(MainActivity activity) {
        super(activity);
        this.activity = activity;
        getHolder().addCallback(this);
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    /** Keeps an object alive as long as the screen. */
    void keep(Object o) {
        kept.add(o);
    }

    // ------------------------------------------------------------------ the screen

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        surfaceReady = true;
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        surfaceReady = true;
        float scale = Math.min(width, height) / MainActivity.PHONE_WIDTH;
        awt.Display.setScreen(width, height, scale);
        awt.EventQueue.invokeLater(awt.Display::repaint);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        surfaceReady = false;
    }

    @Override
    public Canvas lockCanvas() {
        if (!surfaceReady) {
            return null;
        }
        try {
            return getHolder().lockHardwareCanvas();
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    public void unlockCanvas(Canvas canvas) {
        try {
            getHolder().unlockCanvasAndPost(canvas);
        } catch (RuntimeException ignored) {
            // The screen went away meanwhile.
        }
    }

    // ------------------------------------------------------------------ touches

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE) {
            for (int h = 0; h < e.getHistorySize(); h++) {
                awt.Display.touch(action, e.getHistoricalX(0, h), e.getHistoricalY(0, h));
            }
        }
        if (action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_POINTER_UP) {
            return true;
        }
        awt.Display.touch(action, e.getX(0), e.getY(0));
        if (action == MotionEvent.ACTION_UP) {
            performClick();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    /** The phone's back gesture works like Escape on the computer. */
    void back() {
        awt.Display.key(true, awt.event.KeyEvent.VK_ESCAPE, awt.event.KeyEvent.CHAR_UNDEFINED, 0);
        awt.Display.key(false, awt.event.KeyEvent.VK_ESCAPE, awt.event.KeyEvent.CHAR_UNDEFINED, 0);
    }

    // ------------------------------------------------------------------ keys

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        return key(true, keyCode, event) || super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        return key(false, keyCode, event) || super.onKeyUp(keyCode, event);
    }

    private boolean key(boolean down, int keyCode, KeyEvent event) {
        int code = gameKey(keyCode);
        int unicode = event.getUnicodeChar();
        char typed = unicode > 0 && !Character.isISOControl(unicode) ? (char) unicode : awt.event.KeyEvent.CHAR_UNDEFINED;
        if (keyCode == KeyEvent.KEYCODE_ENTER) {
            typed = '\n';
        } else if (keyCode == KeyEvent.KEYCODE_DEL) {
            typed = '\b';
        } else if (keyCode == KeyEvent.KEYCODE_TAB) {
            typed = '\t';
        }
        if (code == awt.event.KeyEvent.VK_UNDEFINED && typed == awt.event.KeyEvent.CHAR_UNDEFINED) {
            return false;
        }
        int mods = 0;
        if (event.isShiftPressed()) {
            mods |= awt.event.InputEvent.SHIFT_DOWN_MASK;
        }
        if (event.isCtrlPressed()) {
            mods |= awt.event.InputEvent.CTRL_DOWN_MASK;
        }
        if (event.isAltPressed()) {
            mods |= awt.event.InputEvent.ALT_DOWN_MASK;
        }
        awt.Display.key(down, code, typed, mods);
        return true;
    }

    private static int gameKey(int keyCode) {
        if (keyCode >= KeyEvent.KEYCODE_A && keyCode <= KeyEvent.KEYCODE_Z) {
            return awt.event.KeyEvent.VK_A + (keyCode - KeyEvent.KEYCODE_A);
        }
        if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
            return awt.event.KeyEvent.VK_0 + (keyCode - KeyEvent.KEYCODE_0);
        }
        if (keyCode >= KeyEvent.KEYCODE_F1 && keyCode <= KeyEvent.KEYCODE_F12) {
            return awt.event.KeyEvent.VK_F1 + (keyCode - KeyEvent.KEYCODE_F1);
        }
        return switch (keyCode) {
            case KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> awt.event.KeyEvent.VK_ENTER;
            case KeyEvent.KEYCODE_DEL -> awt.event.KeyEvent.VK_BACK_SPACE;
            case KeyEvent.KEYCODE_FORWARD_DEL -> awt.event.KeyEvent.VK_DELETE;
            case KeyEvent.KEYCODE_TAB -> awt.event.KeyEvent.VK_TAB;
            case KeyEvent.KEYCODE_ESCAPE -> awt.event.KeyEvent.VK_ESCAPE;
            case KeyEvent.KEYCODE_SPACE -> awt.event.KeyEvent.VK_SPACE;
            case KeyEvent.KEYCODE_DPAD_LEFT -> awt.event.KeyEvent.VK_LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT -> awt.event.KeyEvent.VK_RIGHT;
            case KeyEvent.KEYCODE_DPAD_UP -> awt.event.KeyEvent.VK_UP;
            case KeyEvent.KEYCODE_DPAD_DOWN -> awt.event.KeyEvent.VK_DOWN;
            case KeyEvent.KEYCODE_MOVE_HOME -> awt.event.KeyEvent.VK_HOME;
            case KeyEvent.KEYCODE_MOVE_END -> awt.event.KeyEvent.VK_END;
            case KeyEvent.KEYCODE_PAGE_UP -> awt.event.KeyEvent.VK_PAGE_UP;
            case KeyEvent.KEYCODE_PAGE_DOWN -> awt.event.KeyEvent.VK_PAGE_DOWN;
            case KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> awt.event.KeyEvent.VK_SHIFT;
            case KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT -> awt.event.KeyEvent.VK_CONTROL;
            case KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT -> awt.event.KeyEvent.VK_ALT;
            default -> awt.event.KeyEvent.VK_UNDEFINED;
        };
    }

    // ------------------------------------------------------------------ the phone's keyboard

    @Override
    public boolean onCheckIsTextEditor() {
        return true;
    }

    @Override
    public InputConnection onCreateInputConnection(EditorInfo out) {
        out.inputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD;
        out.imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN
                | EditorInfo.IME_ACTION_DONE;
        return new Typing(this);
    }

    /** Text from the phone's keyboard; a word it is still composing is typed and changed as it goes. */
    private static final class Typing extends BaseInputConnection {
        private final ScreenView view;
        private String composing = "";

        Typing(ScreenView view) {
            super(view, false);
            this.view = view;
        }

        private void erase(int count) {
            for (int i = 0; i < count; i++) {
                awt.Display.key(true, awt.event.KeyEvent.VK_BACK_SPACE, '\b', 0);
                awt.Display.key(false, awt.event.KeyEvent.VK_BACK_SPACE, '\b', 0);
            }
        }

        private void replaceComposing(String text) {
            int same = 0;
            while (same < composing.length() && same < text.length() && composing.charAt(same) == text.charAt(same)) {
                same++;
            }
            erase(composing.length() - same);
            if (same < text.length()) {
                awt.Display.type(text.substring(same));
            }
        }

        @Override
        public boolean commitText(CharSequence text, int newCursorPosition) {
            replaceComposing(text.toString());
            composing = "";
            return true;
        }

        @Override
        public boolean setComposingText(CharSequence text, int newCursorPosition) {
            replaceComposing(text.toString());
            composing = text.toString();
            return true;
        }

        @Override
        public boolean finishComposingText() {
            composing = "";
            return true;
        }

        @Override
        public boolean deleteSurroundingText(int beforeLength, int afterLength) {
            erase(beforeLength);
            return true;
        }

        @Override
        public boolean performEditorAction(int actionCode) {
            awt.Display.key(true, awt.event.KeyEvent.VK_ENTER, '\n', 0);
            awt.Display.key(false, awt.event.KeyEvent.VK_ENTER, '\n', 0);
            return true;
        }

        @Override
        public boolean sendKeyEvent(KeyEvent event) {
            return view.dispatchKeyEvent(event);
        }
    }

    @Override
    public void showKeyboard(boolean show) {
        post(() -> {
            InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm == null) {
                return;
            }
            if (show) {
                requestFocus();
                imm.restartInput(this);
                imm.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT);
            } else {
                imm.hideSoftInputFromWindow(getWindowToken(), 0);
            }
        });
    }

    // ------------------------------------------------------------------ the rest

    @Override
    public void setClipboard(String text) {
        post(() -> {
            ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Panther Ludo", text));
            }
        });
    }

    @Override
    public String getClipboard() {
        ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip() == null
                || cm.getPrimaryClip().getItemCount() == 0) {
            return null;
        }
        CharSequence text = cm.getPrimaryClip().getItemAt(0).coerceToText(getContext());
        return text == null ? null : text.toString();
    }

    @Override
    public void chooseFile(boolean save, String suggestedName, String[] extensions, Consumer<File> done) {
        activity.chooseFile(save, suggestedName, extensions, done);
    }

    @Override
    public void exit() {
        post(() -> {
            activity.finishAndRemoveTask();
            System.exit(0);
        });
    }
}
