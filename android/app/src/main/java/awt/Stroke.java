package awt;

/** Stands in for java.awt.Stroke on Android. */
public interface Stroke {
    Shape createStrokedShape(Shape p);
}
