package swing.plaf;

/** Stands in for javax.swing.plaf.InsetsUIResource on Android. */
public class InsetsUIResource extends awt.Insets implements UIResource {
    public InsetsUIResource(int top, int left, int bottom, int right) {
        super(top, left, bottom, right);
    }
}
