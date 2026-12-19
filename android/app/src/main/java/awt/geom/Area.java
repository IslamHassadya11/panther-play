package awt.geom;

import awt.Rectangle;
import awt.Shape;

/** Stands in for java.awt.geom.Area on Android, with Android's path operations. */
public class Area implements Shape, Cloneable {
    private android.graphics.Path path;

    public Area() {
        path = new android.graphics.Path();
    }

    public Area(Shape s) {
        if (s instanceof Area a) {
            path = new android.graphics.Path(a.path);
        } else {
            path = Shapes.path(s, null);
            // An area keeps only the inside of the shape, as in Java.
            android.graphics.Path empty = new android.graphics.Path();
            android.graphics.Path solid = new android.graphics.Path();
            solid.op(path, empty, android.graphics.Path.Op.UNION);
            path = solid;
        }
    }

    android.graphics.Path path() {
        return path;
    }

    private void op(Area other, android.graphics.Path.Op op) {
        android.graphics.Path result = new android.graphics.Path();
        result.op(path, other.path, op);
        path = result;
    }

    public void add(Area rhs) {
        op(rhs, android.graphics.Path.Op.UNION);
    }

    public void subtract(Area rhs) {
        op(rhs, android.graphics.Path.Op.DIFFERENCE);
    }

    public void intersect(Area rhs) {
        op(rhs, android.graphics.Path.Op.INTERSECT);
    }

    public void exclusiveOr(Area rhs) {
        op(rhs, android.graphics.Path.Op.XOR);
    }

    public void reset() {
        path = new android.graphics.Path();
    }

    public boolean isEmpty() {
        return path.isEmpty();
    }

    public boolean isPolygonal() {
        return false;
    }

    public boolean isRectangular() {
        return path.isRect(null);
    }

    public boolean isSingular() {
        return true;
    }

    public void transform(AffineTransform t) {
        path.transform(t.toMatrix());
    }

    public Area createTransformedArea(AffineTransform t) {
        Area a = new Area(this);
        a.transform(t);
        return a;
    }

    @Override
    public Rectangle2D getBounds2D() {
        android.graphics.RectF r = new android.graphics.RectF();
        path.computeBounds(r, true);
        return new Rectangle2D.Double(r.left, r.top, r.width(), r.height());
    }

    @Override
    public Rectangle getBounds() {
        return getBounds2D().getBounds();
    }

    @Override
    public boolean contains(double x, double y) {
        return Shapes.contains(this, x, y);
    }

    @Override
    public boolean contains(double x, double y, double w, double h) {
        return Shapes.containsRect(this, x, y, w, h);
    }

    @Override
    public boolean intersects(double x, double y, double w, double h) {
        return Shapes.intersects(this, x, y, w, h);
    }

    @Override
    public PathIterator getPathIterator(AffineTransform at) {
        return Shapes.fromPath(path).getPathIterator(at);
    }

    public boolean equals(Area other) {
        if (other == null) {
            return false;
        }
        Area x = new Area(this);
        x.exclusiveOr(other);
        return x.isEmpty();
    }

    @Override
    public Object clone() {
        return new Area(this);
    }
}
