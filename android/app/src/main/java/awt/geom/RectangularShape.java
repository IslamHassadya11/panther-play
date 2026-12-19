package awt.geom;

import awt.Rectangle;
import awt.Shape;

/** Stands in for java.awt.geom.RectangularShape on Android. */
public abstract class RectangularShape implements Shape, Cloneable {
    protected RectangularShape() {
    }

    public abstract double getX();

    public abstract double getY();

    public abstract double getWidth();

    public abstract double getHeight();

    public abstract boolean isEmpty();

    public abstract void setFrame(double x, double y, double w, double h);

    public double getMinX() {
        return getX();
    }

    public double getMinY() {
        return getY();
    }

    public double getMaxX() {
        return getX() + getWidth();
    }

    public double getMaxY() {
        return getY() + getHeight();
    }

    public double getCenterX() {
        return getX() + getWidth() / 2.0;
    }

    public double getCenterY() {
        return getY() + getHeight() / 2.0;
    }

    public Rectangle2D getFrame() {
        return new Rectangle2D.Double(getX(), getY(), getWidth(), getHeight());
    }

    public void setFrame(Point2D loc, awt.geom.Dimension2D size) {
        setFrame(loc.getX(), loc.getY(), size.getWidth(), size.getHeight());
    }

    public void setFrame(Rectangle2D r) {
        setFrame(r.getX(), r.getY(), r.getWidth(), r.getHeight());
    }

    public void setFrameFromDiagonal(double x1, double y1, double x2, double y2) {
        if (x2 < x1) {
            double t = x1;
            x1 = x2;
            x2 = t;
        }
        if (y2 < y1) {
            double t = y1;
            y1 = y2;
            y2 = t;
        }
        setFrame(x1, y1, x2 - x1, y2 - y1);
    }

    public void setFrameFromCenter(double cx, double cy, double cornerX, double cornerY) {
        double hw = Math.abs(cornerX - cx);
        double hh = Math.abs(cornerY - cy);
        setFrame(cx - hw, cy - hh, hw * 2, hh * 2);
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
    public Rectangle getBounds() {
        double width = getWidth();
        double height = getHeight();
        if (width < 0 || height < 0) {
            return new Rectangle();
        }
        double x = Math.floor(getX());
        double y = Math.floor(getY());
        double x2 = Math.ceil(getX() + width);
        double y2 = Math.ceil(getY() + height);
        return new Rectangle((int) x, (int) y, (int) (x2 - x), (int) (y2 - y));
    }

    @Override
    public Rectangle2D getBounds2D() {
        return new Rectangle2D.Double(getX(), getY(), getWidth(), getHeight());
    }

    @Override
    public Object clone() {
        try {
            return super.clone();
        } catch (CloneNotSupportedException e) {
            throw new InternalError(e);
        }
    }

    /** The outline of the shape as a path; subclasses build it. */
    protected abstract Path2D.Double outline();

    @Override
    public PathIterator getPathIterator(AffineTransform at) {
        return outline().getPathIterator(at);
    }
}
