package awt;

import java.util.Locale;
import java.util.TreeSet;

/** Stands in for java.awt.GraphicsEnvironment on Android: the phone's one screen. */
public class GraphicsEnvironment {
    private static final GraphicsEnvironment LOCAL = new GraphicsEnvironment();
    private final GraphicsDevice screen = new GraphicsDevice();

    protected GraphicsEnvironment() {
    }

    public static GraphicsEnvironment getLocalGraphicsEnvironment() {
        return LOCAL;
    }

    public static boolean isHeadless() {
        return false;
    }

    public boolean isHeadlessInstance() {
        return false;
    }

    public GraphicsDevice[] getScreenDevices() {
        return new GraphicsDevice[]{screen};
    }

    public GraphicsDevice getDefaultScreenDevice() {
        return screen;
    }

    public Graphics2D createGraphics(awt.image.BufferedImage img) {
        return img.createGraphics();
    }

    public Font[] getAllFonts() {
        String[] names = getAvailableFontFamilyNames();
        Font[] fonts = new Font[names.length];
        for (int i = 0; i < names.length; i++) {
            fonts[i] = new Font(names[i], Font.PLAIN, 1);
        }
        return fonts;
    }

    public String[] getAvailableFontFamilyNames() {
        TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        names.add(Font.DIALOG);
        names.add(Font.DIALOG_INPUT);
        names.add(Font.SANS_SERIF);
        names.add(Font.SERIF);
        names.add(Font.MONOSPACED);
        for (String key : Font.FAMILIES.keySet()) {
            names.add(key);
        }
        return names.toArray(new String[0]);
    }

    public String[] getAvailableFontFamilyNames(Locale l) {
        return getAvailableFontFamilyNames();
    }

    public boolean registerFont(Font font) {
        return Font.register(font);
    }

    public Point getCenterPoint() {
        Rectangle b = screen.getDefaultConfiguration().getBounds();
        return new Point(b.width / 2, b.height / 2);
    }

    public Rectangle getMaximumWindowBounds() {
        return screen.getDefaultConfiguration().getBounds();
    }
}
