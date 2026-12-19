package awt;

import awt.geom.AffineTransform;
import awt.geom.Point2D;
import awt.geom.Rectangle2D;

/** Stands in for java.awt.RadialGradientPaint on Android. */
public final class RadialGradientPaint extends MultipleGradientPaint {
    private final Point2D center;
    private final Point2D focus;
    private final float radius;

    public RadialGradientPaint(float cx, float cy, float radius, float[] fractions, Color[] colors) {
        this(cx, cy, radius, cx, cy, fractions, colors, CycleMethod.NO_CYCLE);
    }

    public RadialGradientPaint(Point2D center, float radius, float[] fractions, Color[] colors) {
        this(center, radius, center, fractions, colors, CycleMethod.NO_CYCLE);
    }

    public RadialGradientPaint(float cx, float cy, float radius, float[] fractions, Color[] colors,
                               CycleMethod cycleMethod) {
        this(cx, cy, radius, cx, cy, fractions, colors, cycleMethod);
    }

    public RadialGradientPaint(Point2D center, float radius, float[] fractions, Color[] colors,
                               CycleMethod cycleMethod) {
        this(center, radius, center, fractions, colors, cycleMethod);
    }

    public RadialGradientPaint(float cx, float cy, float radius, float fx, float fy, float[] fractions, Color[] colors,
                               CycleMethod cycleMethod) {
        this(new Point2D.Float(cx, cy), radius, new Point2D.Float(fx, fy), fractions, colors, cycleMethod);
    }

    public RadialGradientPaint(Point2D center, float radius, Point2D focus, float[] fractions, Color[] colors,
                               CycleMethod cycleMethod) {
        this(center, radius, focus, fractions, colors, cycleMethod, ColorSpaceType.SRGB, new AffineTransform());
    }

    public RadialGradientPaint(Point2D center, float radius, Point2D focus, float[] fractions, Color[] colors,
                               CycleMethod cycleMethod, ColorSpaceType colorSpace, AffineTransform gradientTransform) {
        super(fractions, colors, cycleMethod, gradientTransform);
        if (radius <= 0) {
            throw new IllegalArgumentException("Radius must be greater than zero");
        }
        this.center = new Point2D.Double(center.getX(), center.getY());
        this.focus = new Point2D.Double(focus.getX(), focus.getY());
        this.radius = radius;
    }

    public RadialGradientPaint(Rectangle2D gradientBounds, float[] fractions, Color[] colors, CycleMethod cycleMethod) {
        this(new Point2D.Double(gradientBounds.getCenterX(), gradientBounds.getCenterY()), 1.0f,
                new Point2D.Double(gradientBounds.getCenterX(), gradientBounds.getCenterY()), fractions, colors,
                cycleMethod, ColorSpaceType.SRGB, ellipse(gradientBounds));
    }

    private static AffineTransform ellipse(Rectangle2D b) {
        double cx = b.getCenterX();
        double cy = b.getCenterY();
        AffineTransform t = AffineTransform.getTranslateInstance(cx, cy);
        t.scale(b.getWidth() / 2, b.getHeight() / 2);
        t.translate(-cx, -cy);
        return t;
    }

    public Point2D getCenterPoint() {
        return new Point2D.Double(center.getX(), center.getY());
    }

    public Point2D getFocusPoint() {
        return new Point2D.Double(focus.getX(), focus.getY());
    }

    public float getRadius() {
        return radius;
    }
}
