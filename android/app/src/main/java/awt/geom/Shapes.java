package awt.geom;

import awt.Shape;

/** Geometry helpers shared by the shapes: hit tests, bounds and the Android path of a shape. */
public final class Shapes {
    private Shapes() {
    }

    /** Points of a shape's outline, flattened, with the winding rule; used for hit tests. */
    public static boolean contains(Shape s, double x, double y) {
        PathIterator it = s.getPathIterator(null, 0.25);
        int rule = it.getWindingRule();
        double[] c = new double[6];
        double mx = 0, my = 0, lx = 0, ly = 0;
        int crossings = 0;
        boolean open = false;
        while (!it.isDone()) {
            int t = it.currentSegment(c);
            if (t == PathIterator.SEG_MOVETO) {
                if (open) {
                    crossings += cross(lx, ly, mx, my, x, y);
                }
                mx = lx = c[0];
                my = ly = c[1];
                open = true;
            } else if (t == PathIterator.SEG_LINETO) {
                crossings += cross(lx, ly, c[0], c[1], x, y);
                lx = c[0];
                ly = c[1];
            } else if (t == PathIterator.SEG_CLOSE) {
                crossings += cross(lx, ly, mx, my, x, y);
                lx = mx;
                ly = my;
                open = false;
            }
            it.next();
        }
        if (open) {
            crossings += cross(lx, ly, mx, my, x, y);
        }
        return rule == PathIterator.WIND_NON_ZERO ? crossings != 0 : (crossings & 1) != 0;
    }

    private static int cross(double x0, double y0, double x1, double y1, double px, double py) {
        if (y0 == y1) {
            return 0;
        }
        if (py < Math.min(y0, y1) || py >= Math.max(y0, y1)) {
            return 0;
        }
        double xi = x0 + (py - y0) * (x1 - x0) / (y1 - y0);
        if (px < xi) {
            return 0;
        }
        return y1 > y0 ? 1 : -1;
    }

    public static Rectangle2D bounds(PathIterator it) {
        double[] c = new double[6];
        double x0 = Double.POSITIVE_INFINITY, y0 = Double.POSITIVE_INFINITY;
        double x1 = Double.NEGATIVE_INFINITY, y1 = Double.NEGATIVE_INFINITY;
        while (!it.isDone()) {
            int t = it.currentSegment(c);
            int n = t == PathIterator.SEG_MOVETO || t == PathIterator.SEG_LINETO ? 1
                    : t == PathIterator.SEG_QUADTO ? 2 : t == PathIterator.SEG_CUBICTO ? 3 : 0;
            for (int i = 0; i < n; i++) {
                x0 = Math.min(x0, c[2 * i]);
                y0 = Math.min(y0, c[2 * i + 1]);
                x1 = Math.max(x1, c[2 * i]);
                y1 = Math.max(y1, c[2 * i + 1]);
            }
            it.next();
        }
        if (x0 > x1) {
            return new Rectangle2D.Double();
        }
        return new Rectangle2D.Double(x0, y0, x1 - x0, y1 - y0);
    }

    public static boolean intersects(Shape s, double x, double y, double w, double h) {
        if (w <= 0 || h <= 0) {
            return false;
        }
        Rectangle2D b = s.getBounds2D();
        if (!b.intersects(x, y, w, h)) {
            return false;
        }
        if (s.contains(x, y) || s.contains(x + w, y) || s.contains(x, y + h) || s.contains(x + w, y + h)
                || s.contains(x + w / 2, y + h / 2)) {
            return true;
        }
        android.graphics.Path a = path(s, null);
        android.graphics.Path r = new android.graphics.Path();
        r.addRect((float) x, (float) y, (float) (x + w), (float) (y + h), android.graphics.Path.Direction.CW);
        return a.op(r, android.graphics.Path.Op.INTERSECT) && !a.isEmpty();
    }

    public static boolean containsRect(Shape s, double x, double y, double w, double h) {
        if (w <= 0 || h <= 0) {
            return false;
        }
        if (!(s.contains(x, y) && s.contains(x + w, y) && s.contains(x, y + h) && s.contains(x + w, y + h))) {
            return false;
        }
        android.graphics.Path r = new android.graphics.Path();
        r.addRect((float) x, (float) y, (float) (x + w), (float) (y + h), android.graphics.Path.Direction.CW);
        return r.op(path(s, null), android.graphics.Path.Op.DIFFERENCE) && r.isEmpty();
    }

    /** The Android path of a shape, in the shape's coordinates moved by {@code at}. */
    public static android.graphics.Path path(Shape s, AffineTransform at) {
        if (s instanceof Area && at == null) {
            return new android.graphics.Path(((Area) s).path());
        }
        android.graphics.Path p = new android.graphics.Path();
        PathIterator it = s.getPathIterator(at);
        p.setFillType(it.getWindingRule() == PathIterator.WIND_EVEN_ODD ? android.graphics.Path.FillType.EVEN_ODD
                : android.graphics.Path.FillType.WINDING);
        float[] c = new float[6];
        while (!it.isDone()) {
            switch (it.currentSegment(c)) {
                case PathIterator.SEG_MOVETO -> p.moveTo(c[0], c[1]);
                case PathIterator.SEG_LINETO -> p.lineTo(c[0], c[1]);
                case PathIterator.SEG_QUADTO -> p.quadTo(c[0], c[1], c[2], c[3]);
                case PathIterator.SEG_CUBICTO -> p.cubicTo(c[0], c[1], c[2], c[3], c[4], c[5]);
                default -> p.close();
            }
            it.next();
        }
        return p;
    }

    /** A shape made from an Android path (conics become quadratic curves). */
    public static Path2D.Double fromPath(android.graphics.Path p) {
        Path2D.Double out = new Path2D.Double(p.getFillType() == android.graphics.Path.FillType.EVEN_ODD
                || p.getFillType() == android.graphics.Path.FillType.INVERSE_EVEN_ODD ? PathIterator.WIND_EVEN_ODD
                : PathIterator.WIND_NON_ZERO);
        android.graphics.PathIterator it = p.getPathIterator();
        float[] pts = new float[8];
        while (it.hasNext()) {
            int verb = it.next(pts, 0);
            switch (verb) {
                case android.graphics.PathIterator.VERB_MOVE -> out.moveTo(pts[0], pts[1]);
                case android.graphics.PathIterator.VERB_LINE -> out.lineTo(pts[2], pts[3]);
                case android.graphics.PathIterator.VERB_QUAD -> out.quadTo(pts[2], pts[3], pts[4], pts[5]);
                case android.graphics.PathIterator.VERB_CUBIC -> out.curveTo(pts[2], pts[3], pts[4], pts[5], pts[6], pts[7]);
                case android.graphics.PathIterator.VERB_CONIC -> conic(out, pts, pts[6]);
                case android.graphics.PathIterator.VERB_CLOSE -> out.closePath();
                default -> {
                }
            }
        }
        return out;
    }

    private static void conic(Path2D.Double out, float[] p, float w) {
        // A conic as four quadratic curves, each approximating a quarter of it.
        int n = 4;
        double px = p[0], py = p[1];
        for (int i = 1; i <= n; i++) {
            double t = (double) i / n;
            double tm = (i - 0.5) / n;
            double[] end = conicAt(p, w, t);
            double[] mid = conicAt(p, w, tm);
            double cx = 2 * mid[0] - (px + end[0]) / 2;
            double cy = 2 * mid[1] - (py + end[1]) / 2;
            out.quadTo(cx, cy, end[0], end[1]);
            px = end[0];
            py = end[1];
        }
    }

    private static double[] conicAt(float[] p, float w, double t) {
        double u = 1 - t;
        double a = u * u, b = 2 * w * t * u, c = t * t;
        double d = a + b + c;
        return new double[]{(a * p[0] + b * p[2] + c * p[4]) / d, (a * p[1] + b * p[3] + c * p[5]) / d};
    }
}
