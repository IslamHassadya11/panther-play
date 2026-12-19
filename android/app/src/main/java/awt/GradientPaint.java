package awt;

import awt.geom.Point2D;

/** Stands in for java.awt.GradientPaint on Android. */
public class GradientPaint implements Paint {
    private final Point2D.Float p1;
    private final Point2D.Float p2;
    private final Color color1;
    private final Color color2;
    private final boolean cyclic;

    public GradientPaint(float x1, float y1, Color color1, float x2, float y2, Color color2) {
        this(x1, y1, color1, x2, y2, color2, false);
    }

    public GradientPaint(Point2D pt1, Color color1, Point2D pt2, Color color2) {
        this((float) pt1.getX(), (float) pt1.getY(), color1, (float) pt2.getX(), (float) pt2.getY(), color2, false);
    }

    public GradientPaint(float x1, float y1, Color color1, float x2, float y2, Color color2, boolean cyclic) {
        if (color1 == null || color2 == null) {
            throw new NullPointerException("Colors cannot be null");
        }
        p1 = new Point2D.Float(x1, y1);
        p2 = new Point2D.Float(x2, y2);
        this.color1 = color1;
        this.color2 = color2;
        this.cyclic = cyclic;
    }

    public GradientPaint(Point2D pt1, Color color1, Point2D pt2, Color color2, boolean cyclic) {
        this((float) pt1.getX(), (float) pt1.getY(), color1, (float) pt2.getX(), (float) pt2.getY(), color2, cyclic);
    }

    public Point2D getPoint1() {
        return new Point2D.Float(p1.x, p1.y);
    }

    public Color getColor1() {
        return color1;
    }

    public Point2D getPoint2() {
        return new Point2D.Float(p2.x, p2.y);
    }

    public Color getColor2() {
        return color2;
    }

    public boolean isCyclic() {
        return cyclic;
    }

    @Override
    public int getTransparency() {
        return (color1.getAlpha() & color2.getAlpha()) == 0xff ? OPAQUE : TRANSLUCENT;
    }
}
