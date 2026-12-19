package swing;

import awt.Color;
import awt.Dimension;
import awt.Font;
import awt.Insets;
import swing.border.Border;
import swing.plaf.ColorUIResource;
import swing.plaf.ComponentUI;
import swing.plaf.FontUIResource;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Stands in for javax.swing.UIManager on Android, with the defaults of Java's standard look (Metal). */
public class UIManager {
    private static final UIDefaults USER = new UIDefaults();
    private static final UIDefaults LOOK = metalDefaults();
    private static LookAndFeel lookAndFeel = new swing.plaf.metal.MetalLookAndFeel();
    private static final PropertyChangeSupport CHANGES = new PropertyChangeSupport(UIManager.class);

    public static class LookAndFeelInfo {
        private final String name;
        private final String className;

        public LookAndFeelInfo(String name, String className) {
            this.name = name;
            this.className = className;
        }

        public String getName() {
            return name;
        }

        public String getClassName() {
            return className;
        }
    }

    private static UIDefaults metalDefaults() {
        UIDefaults d = new UIDefaults();
        FontUIResource control = new FontUIResource(Font.DIALOG, Font.BOLD, 12);
        FontUIResource user = new FontUIResource(Font.DIALOG, Font.PLAIN, 12);
        ColorUIResource controlColor = new ColorUIResource(0xEEEEEE);
        ColorUIResource text = new ColorUIResource(0x333333);
        ColorUIResource white = new ColorUIResource(0xFFFFFF);
        ColorUIResource selection = new ColorUIResource(0xB8CFE5);
        ColorUIResource disabled = new ColorUIResource(0x8E8F91);
        ColorUIResource shadow = new ColorUIResource(0x7A8A99);
        Object[] values = {
            "Panel.background", controlColor, "Panel.foreground", text, "Panel.font", user,
            "Label.background", controlColor, "Label.foreground", text, "Label.font", control,
            "Label.disabledForeground", disabled,
            "Button.background", controlColor, "Button.foreground", text, "Button.font", control,
            "Button.disabledText", disabled, "Button.select", new ColorUIResource(0xB8CFE5),
            "Button.focus", new ColorUIResource(0xA3B8CC), "Button.margin", new Insets(2, 14, 2, 14),
            "Button.textIconGap", 4, "Button.textShiftOffset", 0,
            "ToggleButton.background", controlColor, "ToggleButton.foreground", text, "ToggleButton.font", control,
            "ToggleButton.margin", new Insets(2, 14, 2, 14),
            "CheckBox.font", control, "RadioButton.font", control,
            "MenuItem.background", controlColor, "MenuItem.foreground", text, "MenuItem.font", control,
            "MenuItem.selectionBackground", selection, "MenuItem.selectionForeground", text,
            "MenuItem.margin", new Insets(2, 2, 2, 2),
            "PopupMenu.background", controlColor, "PopupMenu.foreground", text, "PopupMenu.font", control,
            "ToolTip.background", new ColorUIResource(0xB8CFE5), "ToolTip.foreground", text, "ToolTip.font", user,
            "TextField.background", white, "TextField.foreground", text, "TextField.font", user,
            "TextField.caretForeground", text, "TextField.selectionBackground", selection,
            "TextField.selectionForeground", text, "TextField.inactiveForeground", disabled,
            "TextField.margin", new Insets(0, 0, 0, 0),
            "PasswordField.background", white, "PasswordField.foreground", text, "PasswordField.font", user,
            "FormattedTextField.background", white, "FormattedTextField.foreground", text,
            "FormattedTextField.font", user,
            "TextArea.background", white, "TextArea.foreground", text, "TextArea.font", user,
            "TextArea.caretForeground", text,
            "ComboBox.background", controlColor, "ComboBox.foreground", text, "ComboBox.font", control,
            "ComboBox.selectionBackground", selection, "ComboBox.selectionForeground", text,
            "ComboBox.disabledBackground", controlColor, "ComboBox.disabledForeground", disabled,
            "ComboBox.squareButton", Boolean.TRUE, "ComboBox.padding", new Insets(0, 0, 0, 0),
            "List.background", white, "List.foreground", text, "List.font", user,
            "List.selectionBackground", selection, "List.selectionForeground", text,
            "Table.background", white, "Table.foreground", text, "Table.font", user,
            "Table.selectionBackground", selection, "Table.selectionForeground", text,
            "Table.gridColor", shadow,
            "TableHeader.background", controlColor, "TableHeader.foreground", text, "TableHeader.font", user,
            "ScrollPane.background", controlColor, "ScrollPane.foreground", text, "ScrollPane.font", user,
            "Viewport.background", controlColor, "Viewport.foreground", text,
            "ScrollBar.width", 17, "ScrollBar.background", controlColor, "ScrollBar.thumb", selection,
            "ScrollBar.track", controlColor,
            "Spinner.background", controlColor, "Spinner.foreground", text, "Spinner.font", user,
            "OptionPane.background", controlColor, "OptionPane.messageForeground", text,
            "OptionPane.messageFont", user, "OptionPane.buttonFont", control,
            "RootPane.background", controlColor,
            "control", controlColor, "controlText", text, "controlShadow", shadow,
            "controlHighlight", white, "controlDkShadow", new ColorUIResource(0x333333),
            "LabelUI", "swing.plaf.metal.MetalLabelUI", "ScrollBarUI", "swing.plaf.basic.BasicScrollBarUI",
            "ComboBoxUI", "swing.plaf.basic.BasicComboBoxUI", "SpinnerUI", "swing.plaf.basic.BasicSpinnerUI",
        };
        d.putDefaults(values);
        return d;
    }

    public static Object get(Object key) {
        Object v = USER.get(key);
        return v != null || USER.containsKey(key) ? v : LOOK.get(key);
    }

    public static Object get(Object key, java.util.Locale l) {
        return get(key);
    }

    public static Object put(Object key, Object value) {
        Object old = get(key);
        USER.put(key, value);
        return old;
    }

    public static Font getFont(Object key) {
        Object v = get(key);
        return v instanceof Font f ? f : null;
    }

    public static Color getColor(Object key) {
        Object v = get(key);
        return v instanceof Color c ? c : null;
    }

    public static Border getBorder(Object key) {
        Object v = get(key);
        return v instanceof Border b ? b : null;
    }

    public static Icon getIcon(Object key) {
        Object v = get(key);
        return v instanceof Icon i ? i : null;
    }

    public static String getString(Object key) {
        Object v = get(key);
        return v instanceof String s ? s : null;
    }

    public static int getInt(Object key) {
        Object v = get(key);
        return v instanceof Integer i ? i : 0;
    }

    public static boolean getBoolean(Object key) {
        Object v = get(key);
        return v instanceof Boolean b && b;
    }

    public static Insets getInsets(Object key) {
        Object v = get(key);
        return v instanceof Insets i ? i : null;
    }

    public static Dimension getDimension(Object key) {
        Object v = get(key);
        return v instanceof Dimension d ? d : null;
    }

    public static UIDefaults getDefaults() {
        UIDefaults all = new UIDefaults();
        all.putAll(LOOK);
        all.putAll(USER);
        return all;
    }

    public static UIDefaults getLookAndFeelDefaults() {
        return LOOK;
    }

    /** The look delegate of a control: the class named under its UI class key, if any. */
    public static ComponentUI getUI(JComponent target) {
        Object v = get(target.getUIClassID());
        if (v == null) {
            return null;
        }
        UIDefaults one = new UIDefaults();
        one.put(target.getUIClassID(), v);
        return one.getUI(target);
    }

    public static LookAndFeel getLookAndFeel() {
        return lookAndFeel;
    }

    public static void setLookAndFeel(LookAndFeel newLookAndFeel) throws UnsupportedLookAndFeelException {
        LookAndFeel old = lookAndFeel;
        lookAndFeel = newLookAndFeel;
        CHANGES.firePropertyChange("lookAndFeel", old, newLookAndFeel);
    }

    public static void setLookAndFeel(String className) throws ClassNotFoundException, InstantiationException,
            IllegalAccessException, UnsupportedLookAndFeelException {
        // Every look is Java's standard one on a phone.
        setLookAndFeel(new swing.plaf.metal.MetalLookAndFeel());
    }

    public static String getSystemLookAndFeelClassName() {
        return "swing.plaf.metal.MetalLookAndFeel";
    }

    public static String getCrossPlatformLookAndFeelClassName() {
        return "swing.plaf.metal.MetalLookAndFeel";
    }

    public static LookAndFeelInfo[] getInstalledLookAndFeels() {
        return new LookAndFeelInfo[]{new LookAndFeelInfo("Metal", "swing.plaf.metal.MetalLookAndFeel")};
    }

    public static void addPropertyChangeListener(PropertyChangeListener listener) {
        CHANGES.addPropertyChangeListener(listener);
    }

    public static void removePropertyChangeListener(PropertyChangeListener listener) {
        CHANGES.removePropertyChangeListener(listener);
    }
}
