package awt;

import awt.geom.Shapes;

/** Stands in for java.awt.BasicStroke on Android. */
public class BasicStroke implements Stroke {
    public static final int JOIN_MITER = 0;
    public static final int JOIN_ROUND = 1;
    public static final int JOIN_BEVEL = 2;
    public static final int CAP_BUTT = 0;
    public static final int CAP_ROUND = 1;
    public static final int CAP_SQUARE = 2;

    final float width;
    final int join;
    final int cap;
    final float miterlimit;
    final float[] dash;
    final float dashPhase;

    public BasicStroke(float width, int cap, int join, float miterlimit, float[] dash, float dashPhase) {
        if (width < 0.0f) {
            throw new IllegalArgumentException("negative width");
        }
        this.width = width;
        this.cap = cap;
        this.join = join;
        this.miterlimit = miterlimit;
        this.dash = dash == null ? null : dash.clone();
        this.dashPhase = dashPhase;
    }

    public BasicStroke(float width, int cap, int join, float miterlimit) {
        this(width, cap, join, miterlimit, null, 0.0f);
    }

    public BasicStroke(float width, int cap, int join) {
        this(width, cap, join, 10.0f, null, 0.0f);
    }

    public BasicStroke(float width) {
        this(width, CAP_SQUARE, JOIN_MITER, 10.0f, null, 0.0f);
    }

    public BasicStroke() {
        this(1.0f, CAP_SQUARE, JOIN_MITER, 10.0f, null, 0.0f);
    }

    public float getLineWidth() {
        return width;
    }

    public int getEndCap() {
        return cap;
    }

    public int getLineJoin() {
        return join;
    }

    public float getMiterLimit() {
        return miterlimit;
    }

    public float[] getDashArray() {
        return dash == null ? null : dash.clone();
    }

    public float getDashPhase() {
        return dashPhase;
    }

    /** Puts this stroke into an Android paint. */
    public void applyTo(android.graphics.Paint p) {
        p.setStrokeWidth(width);
        p.setStrokeCap(cap == CAP_ROUND ? android.graphics.Paint.Cap.ROUND
                : cap == CAP_SQUARE ? android.graphics.Paint.Cap.SQUARE : android.graphics.Paint.Cap.BUTT);
        p.setStrokeJoin(join == JOIN_ROUND ? android.graphics.Paint.Join.ROUND
                : join == JOIN_BEVEL ? android.graphics.Paint.Join.BEVEL : android.graphics.Paint.Join.MITER);
        p.setStrokeMiter(miterlimit);
        if (dash != null && dash.length > 0) {
            float[] d = dash.length % 2 == 0 ? dash : concat(dash, dash);
            p.setPathEffect(new android.graphics.DashPathEffect(d, dashPhase));
        } else {
            p.setPathEffect(null);
        }
    }

    private static float[] concat(float[] a, float[] b) {
        float[] r = new float[a.length + b.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    @Override
    public Shape createStrokedShape(Shape s) {
        android.graphics.Paint p = new android.graphics.Paint();
        p.setStyle(android.graphics.Paint.Style.STROKE);
        applyTo(p);
        if (width == 0) {
            p.setStrokeWidth(0.01f);
        }
        android.graphics.Path out = new android.graphics.Path();
        p.getFillPath(Shapes.path(s, null), out);
        out.setFillType(android.graphics.Path.FillType.WINDING);
        return Shapes.fromPath(out);
    }

    @Override
    public int hashCode() {
        int hash = Float.floatToIntBits(width);
        hash = hash * 31 + join;
        hash = hash * 31 + cap;
        hash = hash * 31 + Float.floatToIntBits(miterlimit);
        if (dash != null) {
            hash = hash * 31 + Float.floatToIntBits(dashPhase);
            for (float v : dash) {
                hash = hash * 31 + Float.floatToIntBits(v);
            }
        }
        return hash;
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof BasicStroke bs)) {
            return false;
        }
        return width == bs.width && join == bs.join && cap == bs.cap && miterlimit == bs.miterlimit
                && java.util.Arrays.equals(dash, bs.dash) && dashPhase == bs.dashPhase;
    }
}
