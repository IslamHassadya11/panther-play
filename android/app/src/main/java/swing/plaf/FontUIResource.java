package swing.plaf;

/** Stands in for javax.swing.plaf.FontUIResource on Android. */
public class FontUIResource extends awt.Font implements UIResource {
    public FontUIResource(String name, int style, int size) {
        super(name, style, size);
    }

    public FontUIResource(awt.Font font) {
        super(font);
    }
}
