package swing.plaf;

/** Stands in for javax.swing.plaf.DimensionUIResource on Android. */
public class DimensionUIResource extends awt.Dimension implements UIResource {
    public DimensionUIResource(int width, int height) {
        super(width, height);
    }
}
