package awt.geom;

/** Stands in for java.awt.geom.Arc2D on Android. */
public abstract class Arc2D extends RectangularShape {
    public static final int OPEN = 0;
    public static final int CHORD = 1;
    public static final int PIE = 2;
    private int type;

    public static class Double extends Arc2D {
        public double x, y, width, height, start, extent;

        public Double() {
            super(OPEN);
        }

        public Double(int type) {
            super(type);
        }

        public Double(double x, double y, double w, double h, double start, double extent, int type) {
            super(type);
            this.x = x;
            this.y = y;
            this.width = w;
            this.height = h;
            this.start = start;
            this.extent = extent;
        }

        public Double(Rectangle2D ellipseBounds, double start, double extent, int type) {
            this(ellipseBounds.getX(), ellipseBounds.getY(), ellipseBounds.getWidth(), ellipseBounds.getHeight(), start,
                    extent, type);
        }

        @Override
        public double getX() {
            return x;
        }

        @Override
        public double getY() {
            return y;
        }

        @Override
        public double getWidth() {
            return width;
        }

        @Override
        public double getHeight() {
            return height;
        }

        @Override
        public double getAngleStart() {
            return start;
        }

        @Override
        public double getAngleExtent() {
            return extent;
        }

        @Override
        public boolean isEmpty() {
            return width <= 0.0 || height <= 0.0;
        }

        @Override
        public void setArc(double x, double y, double w, double h, double angSt, double angExt, int closure) {
            setArcType(closure);
            this.x = x;
            this.y = y;
            this.width = w;
            this.height = h;
            this.start = angSt;
            this.extent = angExt;
        }

        @Override
        public void setAngleStart(double angSt) {
            this.start = angSt;
        }

        @Override
        public void setAngleExtent(double angExt) {
            this.extent = angExt;
        }
    }

    public static class Float extends Double {
        public Float() {
            super(OPEN);
        }

        public Float(int type) {
            super(type);
        }

        public Float(float x, float y, float w, float h, float start, float extent, int type) {
            super(x, y, w, h, start, extent, type);
        }
    }

    protected Arc2D(int type) {
        setArcType(type);
    }

    public abstract double getAngleStart();

    public abstract double getAngleExtent();

    public abstract void setArc(double x, double y, double w, double h, double angSt, double angExt, int closure);

    public abstract void setAngleStart(double angSt);

    public abstract void setAngleExtent(double angExt);

    public int getArcType() {
        return type;
    }

    public void setArcType(int type) {
        if (type < OPEN || type > PIE) {
            throw new IllegalArgumentException("invalid type for Arc: " + type);
        }
        this.type = type;
    }

    @Override
    public void setFrame(double x, double y, double w, double h) {
        setArc(x, y, w, h, getAngleStart(), getAngleExtent(), type);
    }

    public Point2D getStartPoint() {
        double angle = Math.toRadians(-getAngleStart());
        return new Point2D.Double(getCenterX() + Math.cos(angle) * getWidth() / 2,
                getCenterY() + Math.sin(angle) * getHeight() / 2);
    }

    public Point2D getEndPoint() {
        double angle = Math.toRadians(-getAngleStart() - getAngleExtent());
        return new Point2D.Double(getCenterX() + Math.cos(angle) * getWidth() / 2,
                getCenterY() + Math.sin(angle) * getHeight() / 2);
    }

    @Override
    public boolean contains(double x, double y) {
        return Shapes.contains(this, x, y);
    }

    @Override
    protected Path2D.Double outline() {
        Path2D.Double p = new Path2D.Double();
        double w = getWidth(), h = getHeight();
        if (w < 0 || h < 0) {
            return p;
        }
        double cx = getCenterX(), cy = getCenterY(), rx = w / 2, ry = h / 2;
        double ext = Math.max(-360, Math.min(360, getAngleExtent()));
        // Angles of the arc on the screen: y grows downward, so a positive angle turns counter-clockwise on screen.
        double a0 = Math.toRadians(-getAngleStart());
        double sweep = Math.toRadians(-ext);
        int segments = (int) Math.ceil(Math.abs(sweep) / (Math.PI / 2) - 1e-9);
        segments = Math.max(1, segments);
        double step = sweep / segments;
        double sx = cx + Math.cos(a0) * rx, sy = cy + Math.sin(a0) * ry;
        if (type == PIE) {
            p.moveTo(cx, cy);
            p.lineTo(sx, sy);
        } else {
            p.moveTo(sx, sy);
        }
        if (ext != 0) {
            double k = 4.0 / 3.0 * Math.tan(step / 4);
            double a = a0;
            for (int i = 0; i < segments; i++) {
                double b = a + step;
                double x1 = Math.cos(a), y1 = Math.sin(a), x2 = Math.cos(b), y2 = Math.sin(b);
                p.curveTo(cx + (x1 - k * y1) * rx, cy + (y1 + k * x1) * ry, cx + (x2 + k * y2) * rx,
                        cy + (y2 - k * x2) * ry, cx + x2 * rx, cy + y2 * ry);
                a = b;
            }
        }
        if (type != OPEN) {
            p.closePath();
        }
        return p;
    }
}
