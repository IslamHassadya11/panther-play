package awt.geom;

/** Stands in for java.awt.geom.FlatteningPathIterator on Android: curves become short lines. */
public class FlatteningPathIterator implements PathIterator {
    private final PathIterator src;
    private final double squareflat;
    private final int limit;
    private final java.util.ArrayDeque<double[]> pending = new java.util.ArrayDeque<>();
    private int curType;
    private final double[] cur = new double[2];
    private double lastX, lastY, moveX, moveY;
    private boolean done;

    public FlatteningPathIterator(PathIterator src, double flatness) {
        this(src, flatness, 10);
    }

    public FlatteningPathIterator(PathIterator src, double flatness, int limit) {
        if (flatness < 0.0) {
            throw new IllegalArgumentException("flatness must be >= 0");
        }
        this.src = src;
        this.squareflat = flatness * flatness;
        this.limit = limit;
        advance();
    }

    public double getFlatness() {
        return Math.sqrt(squareflat);
    }

    public int getRecursionLimit() {
        return limit;
    }

    @Override
    public int getWindingRule() {
        return src.getWindingRule();
    }

    @Override
    public boolean isDone() {
        return done;
    }

    private void advance() {
        if (!pending.isEmpty()) {
            double[] p = pending.poll();
            curType = SEG_LINETO;
            cur[0] = p[0];
            cur[1] = p[1];
            lastX = p[0];
            lastY = p[1];
            return;
        }
        if (src.isDone()) {
            done = true;
            return;
        }
        double[] c = new double[6];
        int type = src.currentSegment(c);
        src.next();
        switch (type) {
            case SEG_MOVETO -> {
                curType = SEG_MOVETO;
                cur[0] = moveX = lastX = c[0];
                cur[1] = moveY = lastY = c[1];
            }
            case SEG_LINETO -> {
                curType = SEG_LINETO;
                cur[0] = lastX = c[0];
                cur[1] = lastY = c[1];
            }
            case SEG_QUADTO -> {
                flattenCubic(lastX, lastY, lastX + 2.0 / 3 * (c[0] - lastX), lastY + 2.0 / 3 * (c[1] - lastY),
                        c[2] + 2.0 / 3 * (c[0] - c[2]), c[3] + 2.0 / 3 * (c[1] - c[3]), c[2], c[3], 0);
                advance();
            }
            case SEG_CUBICTO -> {
                flattenCubic(lastX, lastY, c[0], c[1], c[2], c[3], c[4], c[5], 0);
                advance();
            }
            default -> {
                curType = SEG_CLOSE;
                lastX = moveX;
                lastY = moveY;
            }
        }
    }

    private void flattenCubic(double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3,
                              int level) {
        double d1 = Line2D.ptSegDistSq(x0, y0, x3, y3, x1, y1);
        double d2 = Line2D.ptSegDistSq(x0, y0, x3, y3, x2, y2);
        if (level >= limit || Math.max(d1, d2) <= squareflat) {
            pending.add(new double[]{x3, y3});
            return;
        }
        double mx01 = (x0 + x1) / 2, my01 = (y0 + y1) / 2;
        double mx12 = (x1 + x2) / 2, my12 = (y1 + y2) / 2;
        double mx23 = (x2 + x3) / 2, my23 = (y2 + y3) / 2;
        double ax = (mx01 + mx12) / 2, ay = (my01 + my12) / 2;
        double bx = (mx12 + mx23) / 2, by = (my12 + my23) / 2;
        double mx = (ax + bx) / 2, my = (ay + by) / 2;
        flattenCubic(x0, y0, mx01, my01, ax, ay, mx, my, level + 1);
        flattenCubic(mx, my, bx, by, mx23, my23, x3, y3, level + 1);
    }

    @Override
    public void next() {
        advance();
    }

    @Override
    public int currentSegment(float[] coords) {
        coords[0] = (float) cur[0];
        coords[1] = (float) cur[1];
        return curType;
    }

    @Override
    public int currentSegment(double[] coords) {
        coords[0] = cur[0];
        coords[1] = cur[1];
        return curType;
    }
}
