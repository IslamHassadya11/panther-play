package awt;

/** Stands in for java.awt.Taskbar on Android: a phone has no task bar. */
public class Taskbar {
    public enum Feature { ICON_BADGE_TEXT, ICON_BADGE_NUMBER, ICON_BADGE_IMAGE, ICON_IMAGE, MENU, PROGRESS_STATE_WINDOW,
        PROGRESS_VALUE, PROGRESS_VALUE_WINDOW, USER_ATTENTION, USER_ATTENTION_WINDOW }

    private static final Taskbar INSTANCE = new Taskbar();

    public static boolean isTaskbarSupported() {
        return false;
    }

    public static Taskbar getTaskbar() {
        return INSTANCE;
    }

    public boolean isSupported(Feature feature) {
        return false;
    }

    public void setIconImage(Image image) {
    }
}
