package awt;

import awt.geom.AffineTransform;
import awt.geom.Point2D;

/** Stands in for java.awt.LinearGradientPaint on Android. */
public final class LinearGradientPaint extends MultipleGradientPaint {
    private final Point2D start;
    private final Point2D end;

    public LinearGradientPaint(float startX, float startY, float endX, float endY, float[] fractions, Color[] colors) {
        this(new Point2D.Float(startX, startY), new Point2D.Float(endX, endY), fractions, colors, CycleMethod.NO_CYCLE);
    }

    public LinearGradientPaint(float startX, float startY, float endX, float endY, float[] fractions, Color[] colors,
                               CycleMethod cycleMethod) {
        this(new Point2D.Float(startX, startY), new Point2D.Float(endX, endY), fractions, colors, cycleMethod);
    }

    public LinearGradientPaint(Point2D start, Point2D end, float[] fractions, Color[] colors) {
        this(start, end, fractions, colors, CycleMethod.NO_CYCLE);
    }

    public LinearGradientPaint(Point2D start, Point2D end, float[] fractions, Color[] colors, CycleMethod cycleMethod) {
        this(start, end, fractions, colors, cycleMethod, ColorSpaceType.SRGB, new AffineTransform());
    }

    public LinearGradientPaint(Point2D start, Point2D end, float[] fractions, Color[] colors, CycleMethod cycleMethod,
                               ColorSpaceType colorSpace, AffineTransform gradientTransform) {
        super(fractions, colors, cycleMethod, gradientTransform);
        if (start.equals(end)) {
            throw new IllegalArgumentException("Start point cannot equal endpoint");
        }
        this.start = new Point2D.Double(start.getX(), start.getY());
        this.end = new Point2D.Double(end.getX(), end.getY());
    }

    public Point2D getStartPoint() {
        return new Point2D.Double(start.getX(), start.getY());
    }

    public Point2D getEndPoint() {
        return new Point2D.Double(end.getX(), end.getY());
    }
}
