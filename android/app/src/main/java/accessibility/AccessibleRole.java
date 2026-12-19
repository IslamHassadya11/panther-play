package accessibility;

/** Stands in for javax.accessibility.AccessibleRole on Android. */
public class AccessibleRole {
    public static final AccessibleRole ALERT = new AccessibleRole("alert");
    public static final AccessibleRole COLUMN_HEADER = new AccessibleRole("column header");
    public static final AccessibleRole COMBO_BOX = new AccessibleRole("combo box");
    public static final AccessibleRole DIALOG = new AccessibleRole("dialog");
    public static final AccessibleRole FRAME = new AccessibleRole("frame");
    public static final AccessibleRole LABEL = new AccessibleRole("label");
    public static final AccessibleRole LIST = new AccessibleRole("list");
    public static final AccessibleRole LIST_ITEM = new AccessibleRole("list item");
    public static final AccessibleRole PANEL = new AccessibleRole("panel");
    public static final AccessibleRole PASSWORD_TEXT = new AccessibleRole("password text");
    public static final AccessibleRole PUSH_BUTTON = new AccessibleRole("push button");
    public static final AccessibleRole TOGGLE_BUTTON = new AccessibleRole("toggle button");
    public static final AccessibleRole CHECK_BOX = new AccessibleRole("check box");
    public static final AccessibleRole RADIO_BUTTON = new AccessibleRole("radio button");
    public static final AccessibleRole ROW_HEADER = new AccessibleRole("row header");
    public static final AccessibleRole SCROLL_PANE = new AccessibleRole("scroll pane");
    public static final AccessibleRole SCROLL_BAR = new AccessibleRole("scroll bar");
    public static final AccessibleRole SLIDER = new AccessibleRole("slider");
    public static final AccessibleRole TABLE = new AccessibleRole("table");
    public static final AccessibleRole TEXT = new AccessibleRole("text");
    public static final AccessibleRole MENU_ITEM = new AccessibleRole("menu item");
    public static final AccessibleRole POPUP_MENU = new AccessibleRole("popup menu");
    public static final AccessibleRole SPIN_BOX = new AccessibleRole("spinbox");
    public static final AccessibleRole ICON = new AccessibleRole("icon");
    public static final AccessibleRole IMAGE = new AccessibleRole("image");
    public static final AccessibleRole CANVAS = new AccessibleRole("canvas");
    public static final AccessibleRole PROGRESS_BAR = new AccessibleRole("progress bar");
    public static final AccessibleRole HEADING = new AccessibleRole("heading");
    public static final AccessibleRole UNKNOWN = new AccessibleRole("unknown");
    protected String key;

    protected AccessibleRole(String key) {
        this.key = key;
    }

    public String toDisplayString() {
        return key;
    }

    public String toDisplayString(java.util.Locale locale) {
        return key;
    }

    @Override
    public String toString() {
        return key;
    }
}
