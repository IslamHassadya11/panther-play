package awt.geom;

import awt.Shape;

/** Stands in for java.awt.geom.GeneralPath on Android. */
public final class GeneralPath extends Path2D.Float {
    public GeneralPath() {
        super(WIND_NON_ZERO);
    }

    public GeneralPath(int rule) {
        super(rule);
    }

    public GeneralPath(int rule, int initialCapacity) {
        super(rule);
    }

    public GeneralPath(Shape s) {
        super(s, null);
    }
}
