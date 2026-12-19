package awt;

import awt.event.KeyEvent;
import awt.event.MouseEvent;
import awt.event.MouseMotionListener;

import java.util.ArrayList;
import java.util.List;

/**
 * The phone's screen for the game: the open windows (the main window, dialogs and pop-ups, in order from the bottom),
 * their drawing on the Android surface, and the touches and keys of the phone turned into the mouse and key events of
 * the game. Everything here runs on the event thread, apart from the calls the Android view makes, which hand their
 * work to the event thread.
 */
public final class Display {

    /** What the Android side does for the screens. */
    public interface Host {
        /** The canvas of the screen to draw a frame on, or null while there is no screen. */
        android.graphics.Canvas lockCanvas();

        void unlockCanvas(android.graphics.Canvas canvas);

        /** Shows or hides the phone's keyboard for typing. */
        void showKeyboard(boolean show);

        void setClipboard(String text);

        String getClipboard();

        /**
         * Lets the player choose a file to open ({@code save} false) or a place to save one; calls {@code done} with
         * the file (a copy in the app's folder for opening) or null.
         */
        void chooseFile(boolean save, String suggestedName, String[] extensions, java.util.function.Consumer<java.io.File> done);

        /** Closes the app. */
        void exit();
    }

    /** Lets the scroll panes of the screens scroll with a finger (the scroll panes are Swing's, in its package). */
    public interface Scroller {
        /** The scroll pane a drag from {@code target} by (dx, dy) scrolls, or null. */
        Component scrollerFor(Component target, int dx, int dy);

        void scrollBy(Component scroller, int dx, int dy);

        void fling(Component scroller, float vx, float vy);

        /** Stops a fling still running when the finger touches the screen again. */
        void stop();
    }

    private static Host host;
    private static Scroller scroller;
    private static volatile int screenWidth = 400;
    private static volatile int screenHeight = 860;
    private static volatile float density = 1f;
    private static final List<Window> WINDOWS = new ArrayList<>();
    private static boolean layoutNeeded;
    private static boolean paintNeeded;
    private static EventQueue.Task paintTask;
    private static long lastFrame;
    private static final long FRAME_NANOS = 16_000_000L;

    // touches
    private static Component pressed;
    private static boolean pressedInside;
    private static float downX;
    private static float downY;
    private static boolean moved;
    private static Component scrolling;
    private static float lastX;
    private static float lastY;
    private static long lastPressTime;
    private static float lastPressX;
    private static float lastPressY;
    private static int clickCount;
    private static final float[] SAMPLE_X = new float[6];
    private static final float[] SAMPLE_Y = new float[6];
    private static final long[] SAMPLE_T = new long[6];
    private static int samples;

    static {
        EventQueue.setAfterTask(Display::afterTask);
    }

    private Display() {
    }

    public static void setHost(Host h) {
        host = h;
    }

    public static Host host() {
        return host;
    }

    public static void setScroller(Scroller s) {
        scroller = s;
    }

    /** The size of the screen in pixels of the game. */
    public static Dimension screenSize() {
        return new Dimension(screenWidth, screenHeight);
    }

    public static float density() {
        return density;
    }

    /** The phone tells the size of the screen in its own pixels; the game's pixels are {@code density} of them. */
    public static void setScreen(int phoneWidth, int phoneHeight, float density) {
        EventQueue.invokeLater(() -> {
            Display.density = density;
            screenWidth = Math.max(1, Math.round(phoneWidth / density));
            screenHeight = Math.max(1, Math.round(phoneHeight / density));
            for (Window w : new ArrayList<>(WINDOWS)) {
                if (w instanceof Frame) {
                    w.setBounds(0, 0, screenWidth, screenHeight);
                }
                w.invalidate();
            }
            layoutNeeded = true;
            repaint();
        });
    }

    // ------------------------------------------------------------------ windows

    static void show(Window w) {
        WINDOWS.remove(w);
        WINDOWS.add(w);
        if (w instanceof Frame) {
            w.setBounds(0, 0, screenWidth, screenHeight);
        }
        layoutNeeded = true;
        repaint();
    }

    static void hide(Window w) {
        WINDOWS.remove(w);
        if (pressed != null && SwingWindowOf(pressed) == w) {
            pressed = null;
        }
        repaint();
    }

    static void toFront(Window w) {
        if (WINDOWS.remove(w)) {
            WINDOWS.add(w);
            repaint();
        }
    }

    static boolean isShown(Window w) {
        return WINDOWS.contains(w);
    }

    /** The windows on the screen, from the bottom. */
    public static List<Window> windows() {
        return new ArrayList<>(WINDOWS);
    }

    static Window topWindow() {
        return WINDOWS.isEmpty() ? null : WINDOWS.get(WINDOWS.size() - 1);
    }

    private static Window SwingWindowOf(Component c) {
        while (c != null && !(c instanceof Window)) {
            c = c.getParent();
        }
        return (Window) c;
    }

    /** The lowest window that still takes touches: a modal dialog blocks the windows under it. */
    private static int firstActiveIndex() {
        for (int i = WINDOWS.size() - 1; i >= 0; i--) {
            Window w = WINDOWS.get(i);
            if (w instanceof Dialog d && d.isModal()) {
                return i;
            }
        }
        return 0;
    }

    // ------------------------------------------------------------------ layout and drawing

    static void layoutLater() {
        layoutNeeded = true;
    }

    /** Asks for the screen to be drawn again (at most once a frame). */
    public static void repaint() {
        paintNeeded = true;
        if (paintTask == null) {
            long wait = Math.max(0, FRAME_NANOS - (System.nanoTime() - lastFrame)) / 1_000_000L;
            paintTask = EventQueue.post(Display::paintNow, wait);
        }
    }

    private static void afterTask() {
        if (layoutNeeded) {
            layoutNeeded = false;
            for (Window w : new ArrayList<>(WINDOWS)) {
                w.validate();
            }
        }
    }

    /** Lays out what changed and draws the screen now. */
    public static void paintNow() {
        paintTask = null;
        afterTask();
        if (!paintNeeded || host == null) {
            return;
        }
        android.graphics.Canvas canvas = host.lockCanvas();
        if (canvas == null) {
            return;
        }
        paintNeeded = false;
        lastFrame = System.nanoTime();
        try {
            render(canvas, density);
        } finally {
            host.unlockCanvas(canvas);
        }
    }

    /** Draws all windows on a canvas where one pixel of the game is {@code scale} pixels. */
    public static void render(android.graphics.Canvas canvas, float scale) {
        canvas.drawColor(0xff000000);
        CanvasGraphics g = new CanvasGraphics(canvas, scale);
        for (Window w : new ArrayList<>(WINDOWS)) {
            if (!w.isVisible() || w.getWidth() <= 0 || w.getHeight() <= 0) {
                continue;
            }
            Graphics wg = g.create(w.getX(), w.getY(), w.getWidth(), w.getHeight());
            try {
                w.paintWindow(wg);
            } catch (RuntimeException e) {
                Thread.UncaughtExceptionHandler h = Thread.getDefaultUncaughtExceptionHandler();
                if (h != null) {
                    h.uncaughtException(Thread.currentThread(), e);
                }
            } finally {
                wg.dispose();
            }
        }
        g.finish();
    }

    // ------------------------------------------------------------------ touches

    /** A touch of the phone (Android's MotionEvent action), at a point in the phone's pixels. */
    public static void touch(int action, float phoneX, float phoneY) {
        float x = phoneX / density;
        float y = phoneY / density;
        long when = System.currentTimeMillis();
        EventQueue.invokeLater(() -> handleTouch(action, x, y, when));
    }

    private static void handleTouch(int action, float x, float y, long when) {
        switch (action) {
            case android.view.MotionEvent.ACTION_DOWN -> down(x, y, when);
            case android.view.MotionEvent.ACTION_MOVE -> move(x, y, when);
            case android.view.MotionEvent.ACTION_UP -> up(x, y, when, false);
            case android.view.MotionEvent.ACTION_CANCEL -> up(x, y, when, true);
            default -> {
            }
        }
    }

    private static Window windowAt(float x, float y) {
        int first = firstActiveIndex();
        for (int i = WINDOWS.size() - 1; i >= first; i--) {
            Window w = WINDOWS.get(i);
            if (w.isVisible() && w.getBounds().contains((int) x, (int) y)) {
                return w;
            }
        }
        return null;
    }

    private static void down(float x, float y, long when) {
        if (scroller != null) {
            scroller.stop();
        }
        // An open pop-up closes when the screen is touched outside it.
        for (int i = WINDOWS.size() - 1; i >= 0; i--) {
            Window w = WINDOWS.get(i);
            if (w.isPopup() && !w.getBounds().contains((int) x, (int) y) && !w.keepsPopupOpenAt((int) x, (int) y)) {
                w.cancelPopup();
            }
        }
        scrolling = null;
        moved = false;
        downX = lastX = x;
        downY = lastY = y;
        samples = 0;
        sample(x, y);
        Window w = windowAt(x, y);
        pressed = null;
        if (w == null) {
            return;
        }
        int wx = (int) x - w.getX();
        int wy = (int) y - w.getY();
        pressed = w.mouseTargetAt(wx, wy);
        if (pressed == null) {
            return;
        }
        if (when - lastPressTime < 400 && Math.hypot(x - lastPressX, y - lastPressY) < 24) {
            clickCount++;
        } else {
            clickCount = 1;
        }
        lastPressTime = when;
        lastPressX = x;
        lastPressY = y;
        pressedInside = true;
        send(pressed, MouseEvent.MOUSE_ENTERED, x, y, when, 0);
        send(pressed, MouseEvent.MOUSE_PRESSED, x, y, when, clickCount);
    }

    private static void sample(float x, float y) {
        System.arraycopy(SAMPLE_X, 0, SAMPLE_X, 1, SAMPLE_X.length - 1);
        System.arraycopy(SAMPLE_Y, 0, SAMPLE_Y, 1, SAMPLE_Y.length - 1);
        System.arraycopy(SAMPLE_T, 0, SAMPLE_T, 1, SAMPLE_T.length - 1);
        SAMPLE_X[0] = x;
        SAMPLE_Y[0] = y;
        SAMPLE_T[0] = System.nanoTime();
        samples = Math.min(samples + 1, SAMPLE_X.length);
    }

    private static void move(float x, float y, long when) {
        sample(x, y);
        if (scrolling != null) {
            scroller.scrollBy(scrolling, Math.round(lastX - x), Math.round(lastY - y));
            lastX = x;
            lastY = y;
            return;
        }
        float slop = 8f;
        if (!moved && Math.hypot(x - downX, y - downY) > slop) {
            moved = true;
            if (scroller != null && pressed != null && !wantsDrags(pressed)) {
                Component s = scroller.scrollerFor(pressed, Math.round(downX - x), Math.round(downY - y));
                if (s != null) {
                    // The finger scrolls: the touched control lets go without being pressed.
                    if (pressedInside) {
                        send(pressed, MouseEvent.MOUSE_EXITED, x, y, when, 0);
                    }
                    send(pressed, MouseEvent.MOUSE_RELEASED, -100_000, -100_000, when, 0);
                    pressed = null;
                    scrolling = s;
                    scroller.scrollBy(scrolling, Math.round(downX - x), Math.round(downY - y));
                    lastX = x;
                    lastY = y;
                    return;
                }
            }
        }
        lastX = x;
        lastY = y;
        if (pressed == null || !moved) {
            return;
        }
        boolean inside = contains(pressed, x, y);
        if (inside != pressedInside) {
            pressedInside = inside;
            send(pressed, inside ? MouseEvent.MOUSE_ENTERED : MouseEvent.MOUSE_EXITED, x, y, when, 0);
        }
        send(pressed, MouseEvent.MOUSE_DRAGGED, x, y, when, 0);
    }

    private static void up(float x, float y, long when, boolean cancelled) {
        if (scrolling != null) {
            float vx = 0, vy = 0;
            if (samples >= 2 && !cancelled) {
                int last = samples - 1;
                double dt = (SAMPLE_T[0] - SAMPLE_T[last]) / 1e9;
                if (dt > 0 && dt < 0.25) {
                    vx = (float) ((SAMPLE_X[last] - SAMPLE_X[0]) / dt);
                    vy = (float) ((SAMPLE_Y[last] - SAMPLE_Y[0]) / dt);
                }
            }
            scroller.fling(scrolling, vx, vy);
            scrolling = null;
            return;
        }
        Component target = pressed;
        pressed = null;
        if (target == null) {
            return;
        }
        if (cancelled) {
            send(target, MouseEvent.MOUSE_EXITED, x, y, when, 0);
            send(target, MouseEvent.MOUSE_RELEASED, -100_000, -100_000, when, 0);
            return;
        }
        send(target, MouseEvent.MOUSE_RELEASED, x, y, when, clickCount);
        if (!moved || contains(target, x, y) && Math.hypot(x - downX, y - downY) < 24) {
            send(target, MouseEvent.MOUSE_CLICKED, x, y, when, clickCount);
        }
        if (pressedInside) {
            send(target, MouseEvent.MOUSE_EXITED, x, y, when, 0);
        }
    }

    /** Whether a control does something with a dragging finger itself (so a drag does not scroll its pane). */
    private static boolean wantsDrags(Component c) {
        for (MouseMotionListener l : c.getMouseMotionListeners()) {
            if (l instanceof Component.QuietDrags) {
                continue;
            }
            try {
                Class<?> declaring = l.getClass().getMethod("mouseDragged", MouseEvent.class).getDeclaringClass();
                if (declaring != awt.event.MouseAdapter.class && declaring != awt.event.MouseMotionAdapter.class) {
                    return true;
                }
            } catch (NoSuchMethodException e) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(Component c, float x, float y) {
        Point p = screenOf(c);
        return x >= p.x && y >= p.y && x < p.x + c.getWidth() && y < p.y + c.getHeight();
    }

    private static Point screenOf(Component c) {
        int x = 0, y = 0;
        for (Component at = c; at != null; at = at.getParent()) {
            x += at.getX();
            y += at.getY();
            if (at instanceof Window) {
                break;
            }
        }
        return new Point(x, y);
    }

    private static void send(Component target, int id, float x, float y, long when, int count) {
        Point origin = screenOf(target);
        int mods = id == MouseEvent.MOUSE_PRESSED || id == MouseEvent.MOUSE_DRAGGED
                ? awt.event.InputEvent.BUTTON1_DOWN_MASK | awt.event.InputEvent.BUTTON1_MASK
                : id == MouseEvent.MOUSE_RELEASED || id == MouseEvent.MOUSE_CLICKED ? awt.event.InputEvent.BUTTON1_MASK : 0;
        int button = id == MouseEvent.MOUSE_PRESSED || id == MouseEvent.MOUSE_RELEASED || id == MouseEvent.MOUSE_CLICKED
                ? MouseEvent.BUTTON1 : MouseEvent.NOBUTTON;
        MouseEvent e = new MouseEvent(target, id, when, mods, Math.round(x) - origin.x, Math.round(y) - origin.y,
                Math.round(x), Math.round(y), count, false, button);
        target.dispatchEvent(e);
    }

    // ------------------------------------------------------------------ keys and typing

    /** A key of the phone, already as the game's key code ({@code typed} is its character or CHAR_UNDEFINED). */
    public static void key(boolean down, int keyCode, char typed, int modifiers) {
        long when = System.currentTimeMillis();
        EventQueue.invokeLater(() -> {
            KeyboardFocusManager kfm = KeyboardFocusManager.getCurrentKeyboardFocusManager();
            kfm.dispatchKey(new KeyEvent(kfm.keyTarget(), down ? KeyEvent.KEY_PRESSED : KeyEvent.KEY_RELEASED, when,
                    modifiers, keyCode, typed));
            if (down && typed != KeyEvent.CHAR_UNDEFINED) {
                kfm.dispatchKey(new KeyEvent(kfm.keyTarget(), KeyEvent.KEY_TYPED, when, modifiers,
                        KeyEvent.VK_UNDEFINED, typed));
            }
        });
    }

    /** Text typed with the phone's keyboard. */
    public static void type(String text) {
        long when = System.currentTimeMillis();
        EventQueue.invokeLater(() -> {
            KeyboardFocusManager kfm = KeyboardFocusManager.getCurrentKeyboardFocusManager();
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '\n') {
                    kfm.dispatchKey(new KeyEvent(kfm.keyTarget(), KeyEvent.KEY_PRESSED, when, 0, KeyEvent.VK_ENTER, c));
                    kfm.dispatchKey(new KeyEvent(kfm.keyTarget(), KeyEvent.KEY_TYPED, when, 0, KeyEvent.VK_UNDEFINED, c));
                    kfm.dispatchKey(new KeyEvent(kfm.keyTarget(), KeyEvent.KEY_RELEASED, when, 0, KeyEvent.VK_ENTER, c));
                } else {
                    kfm.dispatchKey(new KeyEvent(kfm.keyTarget(), KeyEvent.KEY_TYPED, when, 0, KeyEvent.VK_UNDEFINED, c));
                }
            }
        });
    }

    /** The focused control asks for the phone's keyboard, or no longer needs it. */
    static void focusChanged(Component owner) {
        if (host != null) {
            host.showKeyboard(owner instanceof TextInput t && t.wantsKeyboard());
        }
    }

    /** A control the phone's keyboard types into (Swing's text fields). */
    public interface TextInput {
        boolean wantsKeyboard();
    }
}
