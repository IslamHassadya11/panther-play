package awt.geom;

import awt.Rectangle;
import awt.Shape;

import java.util.Arrays;

/** Stands in for java.awt.geom.Path2D on Android: the segments are kept as in Java. */
public abstract class Path2D implements Shape, Cloneable {
    public static final int WIND_EVEN_ODD = PathIterator.WIND_EVEN_ODD;
    public static final int WIND_NON_ZERO = PathIterator.WIND_NON_ZERO;

    byte[] types = new byte[16];
    double[] coords = new double[32];
    int numTypes;
    int numCoords;
    int windingRule;

    public static class Double extends Path2D {
        public Double() {
            this(WIND_NON_ZERO);
        }

        public Double(int rule) {
            setWindingRule(rule);
        }

        public Double(int rule, int initialCapacity) {
            this(rule);
        }

        public Double(Shape s) {
            this(s, null);
        }

        public Double(Shape s, AffineTransform at) {
            PathIterator pi = s.getPathIterator(at);
            setWindingRule(pi.getWindingRule());
            append(pi, false);
        }
    }

    public static class Float extends Path2D {
        public Float() {
            this(WIND_NON_ZERO);
        }

        public Float(int rule) {
            setWindingRule(rule);
        }

        public Float(int rule, int initialCapacity) {
            this(rule);
        }

        public Float(Shape s) {
            this(s, null);
        }

        public Float(Shape s, AffineTransform at) {
            PathIterator pi = s.getPathIterator(at);
            setWindingRule(pi.getWindingRule());
            append(pi, false);
        }
    }

    Path2D() {
    }

    private void needRoom(boolean needMove, int n) {
        if (needMove && numTypes == 0) {
            throw new IllegalPathStateException("missing initial moveto in path definition");
        }
        if (numTypes >= types.length) {
            types = Arrays.copyOf(types, types.length * 2 + 1);
        }
        if (numCoords + n > coords.length) {
            coords = Arrays.copyOf(coords, Math.max(coords.length * 2, numCoords + n));
        }
    }

    public final synchronized void moveTo(double x, double y) {
        if (numTypes > 0 && types[numTypes - 1] == PathIterator.SEG_MOVETO) {
            coords[numCoords - 2] = x;
            coords[numCoords - 1] = y;
        } else {
            needRoom(false, 2);
            types[numTypes++] = PathIterator.SEG_MOVETO;
            coords[numCoords++] = x;
            coords[numCoords++] = y;
        }
    }

    public final synchronized void lineTo(double x, double y) {
        needRoom(true, 2);
        types[numTypes++] = PathIterator.SEG_LINETO;
        coords[numCoords++] = x;
        coords[numCoords++] = y;
    }

    public final synchronized void quadTo(double x1, double y1, double x2, double y2) {
        needRoom(true, 4);
        types[numTypes++] = PathIterator.SEG_QUADTO;
        coords[numCoords++] = x1;
        coords[numCoords++] = y1;
        coords[numCoords++] = x2;
        coords[numCoords++] = y2;
    }

    public final synchronized void curveTo(double x1, double y1, double x2, double y2, double x3, double y3) {
        needRoom(true, 6);
        types[numTypes++] = PathIterator.SEG_CUBICTO;
        coords[numCoords++] = x1;
        coords[numCoords++] = y1;
        coords[numCoords++] = x2;
        coords[numCoords++] = y2;
        coords[numCoords++] = x3;
        coords[numCoords++] = y3;
    }

    public final synchronized void closePath() {
        if (numTypes == 0 || types[numTypes - 1] != PathIterator.SEG_CLOSE) {
            needRoom(true, 0);
            types[numTypes++] = PathIterator.SEG_CLOSE;
        }
    }

    public final void append(Shape s, boolean connect) {
        append(s.getPathIterator(null), connect);
    }

    public void append(PathIterator pi, boolean connect) {
        double[] c = new double[6];
        while (!pi.isDone()) {
            switch (pi.currentSegment(c)) {
                case PathIterator.SEG_MOVETO:
                    if (!connect || numTypes < 1 || numCoords < 1) {
                        moveTo(c[0], c[1]);
                        break;
                    }
                    if (types[numTypes - 1] != PathIterator.SEG_CLOSE && coords[numCoords - 2] == c[0]
                            && coords[numCoords - 1] == c[1]) {
                        break;
                    }
                    lineTo(c[0], c[1]);
                    break;
                case PathIterator.SEG_LINETO:
                    lineTo(c[0], c[1]);
                    break;
                case PathIterator.SEG_QUADTO:
                    quadTo(c[0], c[1], c[2], c[3]);
                    break;
                case PathIterator.SEG_CUBICTO:
                    curveTo(c[0], c[1], c[2], c[3], c[4], c[5]);
                    break;
                case PathIterator.SEG_CLOSE:
                    closePath();
                    break;
                default:
                    break;
            }
            pi.next();
            connect = false;
        }
    }

    public final synchronized int getWindingRule() {
        return windingRule;
    }

    public final void setWindingRule(int rule) {
        if (rule != WIND_EVEN_ODD && rule != WIND_NON_ZERO) {
            throw new IllegalArgumentException("winding rule must be WIND_EVEN_ODD or WIND_NON_ZERO");
        }
        windingRule = rule;
    }

    public final synchronized Point2D getCurrentPoint() {
        if (numTypes < 1 || numCoords < 1) {
            return null;
        }
        int index = numCoords;
        if (types[numTypes - 1] == PathIterator.SEG_CLOSE) {
            for (int i = numTypes - 2, c = numCoords; i > 0; i--) {
                switch (types[i]) {
                    case PathIterator.SEG_MOVETO:
                        return new Point2D.Double(coords[c - 2], coords[c - 1]);
                    case PathIterator.SEG_LINETO:
                        c -= 2;
                        break;
                    case PathIterator.SEG_QUADTO:
                        c -= 4;
                        break;
                    case PathIterator.SEG_CUBICTO:
                        c -= 6;
                        break;
                    default:
                        break;
                }
            }
            return new Point2D.Double(coords[0], coords[1]);
        }
        return new Point2D.Double(coords[index - 2], coords[index - 1]);
    }

    public final synchronized void reset() {
        numTypes = numCoords = 0;
    }

    public void transform(AffineTransform at) {
        at.transform(coords, 0, coords, 0, numCoords / 2);
    }

    public final synchronized Shape createTransformedShape(AffineTransform at) {
        Path2D p = (Path2D) clone();
        if (at != null) {
            p.transform(at);
        }
        return p;
    }

    @Override
    public final Rectangle getBounds() {
        return getBounds2D().getBounds();
    }

    @Override
    public synchronized Rectangle2D getBounds2D() {
        return Shapes.bounds(getPathIterator(null));
    }

    @Override
    public final boolean contains(double x, double y) {
        return numTypes >= 2 && Shapes.contains(this, x, y);
    }

    @Override
    public final boolean contains(double x, double y, double w, double h) {
        return Shapes.containsRect(this, x, y, w, h);
    }

    @Override
    public final boolean intersects(double x, double y, double w, double h) {
        return Shapes.intersects(this, x, y, w, h);
    }

    @Override
    public PathIterator getPathIterator(AffineTransform at) {
        return new Iter(this, at);
    }

    @Override
    public Object clone() {
        try {
            Path2D p = (Path2D) super.clone();
            p.types = types.clone();
            p.coords = coords.clone();
            return p;
        } catch (CloneNotSupportedException e) {
            throw new InternalError(e);
        }
    }

    static final class Iter implements PathIterator {
        private static final int[] COUNT = {2, 2, 4, 6, 0};
        private final Path2D path;
        private final AffineTransform at;
        private int typeIdx;
        private int pointIdx;

        Iter(Path2D path, AffineTransform at) {
            this.path = path;
            this.at = at;
        }

        @Override
        public int getWindingRule() {
            return path.getWindingRule();
        }

        @Override
        public boolean isDone() {
            return typeIdx >= path.numTypes;
        }

        @Override
        public void next() {
            int type = path.types[typeIdx++];
            pointIdx += COUNT[type];
        }

        @Override
        public int currentSegment(float[] c) {
            int type = path.types[typeIdx];
            int n = COUNT[type];
            if (n > 0) {
                if (at != null) {
                    at.transform(path.coords, pointIdx, c, 0, n / 2);
                } else {
                    for (int i = 0; i < n; i++) {
                        c[i] = (float) path.coords[pointIdx + i];
                    }
                }
            }
            return type;
        }

        @Override
        public int currentSegment(double[] c) {
            int type = path.types[typeIdx];
            int n = COUNT[type];
            if (n > 0) {
                if (at != null) {
                    at.transform(path.coords, pointIdx, c, 0, n / 2);
                } else {
                    System.arraycopy(path.coords, pointIdx, c, 0, n);
                }
            }
            return type;
        }
    }
}
