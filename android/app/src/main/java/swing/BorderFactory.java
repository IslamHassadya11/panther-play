package swing;

import awt.Color;
import swing.border.Border;
import swing.border.CompoundBorder;
import swing.border.EmptyBorder;
import swing.border.LineBorder;
import swing.border.MatteBorder;

/** Stands in for javax.swing.BorderFactory on Android. */
public class BorderFactory {
    private static final Border EMPTY = new EmptyBorder(0, 0, 0, 0);

    private BorderFactory() {
    }

    public static Border createLineBorder(Color color) {
        return new LineBorder(color, 1);
    }

    public static Border createLineBorder(Color color, int thickness) {
        return new LineBorder(color, thickness);
    }

    public static Border createLineBorder(Color color, int thickness, boolean rounded) {
        return new LineBorder(color, thickness, rounded);
    }

    public static Border createEmptyBorder() {
        return EMPTY;
    }

    public static Border createEmptyBorder(int top, int left, int bottom, int right) {
        return new EmptyBorder(top, left, bottom, right);
    }

    public static CompoundBorder createCompoundBorder() {
        return new CompoundBorder();
    }

    public static CompoundBorder createCompoundBorder(Border outsideBorder, Border insideBorder) {
        return new CompoundBorder(outsideBorder, insideBorder);
    }

    public static MatteBorder createMatteBorder(int top, int left, int bottom, int right, Color color) {
        return new MatteBorder(top, left, bottom, right, color);
    }

    public static MatteBorder createMatteBorder(int top, int left, int bottom, int right, Icon tileIcon) {
        return new MatteBorder(top, left, bottom, right, tileIcon);
    }

    public static Border createEtchedBorder() {
        return new LineBorder(new Color(0xB8CFE5), 1);
    }

    public static Border createRaisedBevelBorder() {
        return new LineBorder(Color.gray, 1);
    }

    public static Border createLoweredBevelBorder() {
        return new LineBorder(Color.gray, 1);
    }

    public static swing.border.TitledBorder createTitledBorder(String title) {
        return new swing.border.TitledBorder(title);
    }

    public static swing.border.TitledBorder createTitledBorder(Border border, String title) {
        return new swing.border.TitledBorder(border, title);
    }
}
