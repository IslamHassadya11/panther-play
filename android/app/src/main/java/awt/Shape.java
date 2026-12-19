package awt;

import awt.geom.AffineTransform;
import awt.geom.PathIterator;
import awt.geom.Point2D;
import awt.geom.Rectangle2D;

/** Stands in for java.awt.Shape on Android. */
public interface Shape {
    Rectangle getBounds();

    Rectangle2D getBounds2D();

    boolean contains(double x, double y);

    default boolean contains(Point2D p) {
        return contains(p.getX(), p.getY());
    }

    boolean intersects(double x, double y, double w, double h);

    default boolean intersects(Rectangle2D r) {
        return intersects(r.getX(), r.getY(), r.getWidth(), r.getHeight());
    }

    boolean contains(double x, double y, double w, double h);

    default boolean contains(Rectangle2D r) {
        return contains(r.getX(), r.getY(), r.getWidth(), r.getHeight());
    }

    PathIterator getPathIterator(AffineTransform at);

    default PathIterator getPathIterator(AffineTransform at, double flatness) {
        return new awt.geom.FlatteningPathIterator(getPathIterator(at), flatness);
    }
}
