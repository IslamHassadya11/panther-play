package swing;

/** Stands in for javax.swing.LookAndFeel on Android. */
public abstract class LookAndFeel {
    public abstract String getName();

    public abstract String getID();

    public abstract String getDescription();

    public boolean isNativeLookAndFeel() {
        return false;
    }

    public boolean isSupportedLookAndFeel() {
        return true;
    }

    public UIDefaults getDefaults() {
        return new UIDefaults();
    }

    public void initialize() {
    }

    public void uninitialize() {
    }

    public static void installColors(JComponent c, String defaultBgName, String defaultFgName) {
        if (!c.isBackgroundSet() || c.getBackground() instanceof swing.plaf.UIResource) {
            c.setBackground(UIManager.getColor(defaultBgName));
        }
        if (!c.isForegroundSet() || c.getForeground() instanceof swing.plaf.UIResource) {
            c.setForeground(UIManager.getColor(defaultFgName));
        }
    }

    public static void installColorsAndFont(JComponent c, String defaultBgName, String defaultFgName,
                                            String defaultFontName) {
        if (!c.isFontSet() || c.getFont() instanceof swing.plaf.UIResource) {
            c.setFont(UIManager.getFont(defaultFontName));
        }
        installColors(c, defaultBgName, defaultFgName);
    }

    public static void installBorder(JComponent c, String defaultBorderName) {
        if (c.getBorder() == null || c.getBorder() instanceof swing.plaf.UIResource) {
            c.setBorder(UIManager.getBorder(defaultBorderName));
        }
    }

    public static void installProperty(JComponent c, String propertyName, Object propertyValue) {
        if ("opaque".equals(propertyName) && propertyValue instanceof Boolean b) {
            c.installOpaque(b);
        }
    }

    @Override
    public String toString() {
        return "[" + getDescription() + " - " + getClass().getName() + "]";
    }
}
