package view;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The one window of the app: it shows one screen at a time on the soft background of the game, the windows that
 * open over a screen (a question, a surprise, Leave the game?) with the screen dimmed behind them, and the big
 * moments over everything.
 */
public final class Stage extends FrameLayout {

    private final FrameLayout screens;
    private final FrameLayout windows;
    private final FrameLayout moments;
    private View screen;
    private final Deque<Window> open = new ArrayDeque<>();

    /** A window open over the screen. */
    public final class Window {
        private final View holder;
        private final Runnable onBack;

        private Window(View holder, Runnable onBack) {
            this.holder = holder;
            this.onBack = onBack;
        }

        /** Closes this window. */
        public void close() {
            windows.removeView(holder);
            open.remove(this);
        }

        /** @return {@code true} while it is open */
        public boolean isOpen() {
            return open.contains(this);
        }
    }

    /**
     * @param context the app
     */
    public Stage(Context context) {
        super(context);
        setBackground(new Ui.Backdrop());
        screens = new FrameLayout(context);
        windows = new FrameLayout(context);
        moments = new FrameLayout(context);
        addView(screens, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addView(windows, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addView(moments, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        applyDirection();
    }

    /** Lays every screen out from right to left in Hebrew and Arabic, and from left to right otherwise. */
    public void applyDirection() {
        setLayoutDirection(Texts.language().isRightToLeft() ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
    }

    /** Draws the background again, after the look changed. */
    public void refreshLook() {
        setBackground(new Ui.Backdrop());
    }

    /**
     * Shows a screen in place of the one before; every window over the old screen closes.
     *
     * @param next the screen
     */
    public void show(View next) {
        closeAll();
        screens.removeAllViews();
        screen = next;
        next.setAlpha(0f);
        screens.addView(next, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        next.animate().alpha(1f).setDuration(180).start();
    }

    /** @return the screen now */
    public View screen() {
        return screen;
    }

    /**
     * Opens a window over the screen: the content in the middle, on the dimmed screen, scrolling when it is taller
     * than the screen.
     *
     * @param content what the window shows, usually a card
     * @param onBack  what the back key of the phone does while it is open, or {@code null} to close it
     * @return the open window
     */
    public Window open(View content, Runnable onBack) {
        FrameLayout dim = new FrameLayout(getContext());
        dim.setBackgroundColor(0x99120E2A);
        dim.setClickable(true);
        ScrollView scroll = new ScrollView(getContext());
        scroll.setFillViewport(true);
        LinearLayout middle = new LinearLayout(getContext());
        middle.setOrientation(LinearLayout.VERTICAL);
        middle.setGravity(Gravity.CENTER);
        middle.setPadding(Ui.dp(16), Ui.dp(24), Ui.dp(16), Ui.dp(24));
        middle.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        scroll.addView(middle, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        dim.addView(scroll, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        Window window = new Window(dim, onBack);
        windows.addView(dim, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        open.push(window);
        content.setScaleX(0.92f);
        content.setScaleY(0.92f);
        content.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
        return window;
    }

    /**
     * Opens a sheet from the bottom of the screen, such as GAME ACTIONS or the game's menu.
     *
     * @param content what the sheet shows
     * @return the open window; a tap above the sheet closes it
     */
    public Window sheet(View content) {
        FrameLayout dim = new FrameLayout(getContext());
        dim.setBackgroundColor(0x77120E2A);
        Window[] made = new Window[1];
        dim.setOnClickListener(v -> made[0].close());
        LayoutParams params = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        content.setClickable(true);
        dim.addView(content, params);
        made[0] = new Window(dim, null);
        windows.addView(dim, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        open.push(made[0]);
        content.setTranslationY(Ui.dp(400));
        content.animate().translationY(0).setDuration(200).start();
        return made[0];
    }

    /** Closes every open window. */
    public void closeAll() {
        while (!open.isEmpty()) {
            open.peek().close();
        }
    }

    /** @return {@code true} while a window is open over the screen */
    public boolean hasWindow() {
        return !open.isEmpty();
    }

    /**
     * The back key of the phone: it closes the top window, or does what that window asked for.
     *
     * @return {@code true} if a window used it
     */
    public boolean back() {
        Window top = open.peek();
        if (top == null) {
            return false;
        }
        if (top.onBack != null) {
            top.onBack.run();
        } else {
            top.close();
        }
        return true;
    }

    /**
     * Shows a big moment over everything; it is not touched and takes itself away.
     *
     * @param view the moment
     */
    public void showMoment(View view) {
        moments.removeAllViews();
        moments.addView(view, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** Takes the big moment away. */
    public void clearMoment() {
        moments.removeAllViews();
    }
}
