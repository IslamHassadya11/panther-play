package awt.geom;

/** Stands in for java.awt.geom.RoundRectangle2D on Android. */
public abstract class RoundRectangle2D extends RectangularShape {
    public static class Double extends RoundRectangle2D {
        public double x, y, width, height, arcwidth, archeight;

        public Double() {
        }

        public Double(double x, double y, double w, double h, double arcw, double arch) {
            setRoundRect(x, y, w, h, arcw, arch);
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
        public double getArcWidth() {
            return arcwidth;
        }

        @Override
        public double getArcHeight() {
            return archeight;
        }

        @Override
        public boolean isEmpty() {
            return width <= 0.0 || height <= 0.0;
        }

        @Override
        public void setRoundRect(double x, double y, double w, double h, double arcw, double arch) {
            this.x = x;
            this.y = y;
            this.width = w;
            this.height = h;
            this.arcwidth = arcw;
            this.archeight = arch;
        }
    }

    public static class Float extends RoundRectangle2D {
        public float x, y, width, height, arcwidth, archeight;

        public Float() {
        }

        public Float(float x, float y, float w, float h, float arcw, float arch) {
            setRoundRect(x, y, w, h, arcw, arch);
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
        public double getArcWidth() {
            return arcwidth;
        }

        @Override
        public double getArcHeight() {
            return archeight;
        }

        @Override
        public boolean isEmpty() {
            return width <= 0.0f || height <= 0.0f;
        }

        @Override
        public void setRoundRect(double x, double y, double w, double h, double arcw, double arch) {
            this.x = (float) x;
            this.y = (float) y;
            this.width = (float) w;
            this.height = (float) h;
            this.arcwidth = (float) arcw;
            this.archeight = (float) arch;
        }
    }

    protected RoundRectangle2D() {
    }

    public abstract double getArcWidth();

    public abstract double getArcHeight();

    public abstract void setRoundRect(double x, double y, double w, double h, double arcWidth, double arcHeight);

    public void setRoundRect(RoundRectangle2D rr) {
        setRoundRect(rr.getX(), rr.getY(), rr.getWidth(), rr.getHeight(), rr.getArcWidth(), rr.getArcHeight());
    }

    @Override
    public void setFrame(double x, double y, double w, double h) {
        setRoundRect(x, y, w, h, getArcWidth(), getArcHeight());
    }

    @Override
    public boolean contains(double x, double y) {
        if (isEmpty()) {
            return false;
        }
        double rrx0 = getX(), rry0 = getY();
        double rrx1 = rrx0 + getWidth(), rry1 = rry0 + getHeight();
        if (x < rrx0 || y < rry0 || x >= rrx1 || y >= rry1) {
            return false;
        }
        double aw = Math.min(getWidth(), Math.abs(getArcWidth())) / 2.0;
        double ah = Math.min(getHeight(), Math.abs(getArcHeight())) / 2.0;
        if (x >= (rrx0 += aw) && x < (rrx0 = rrx1 - aw)) {
            return true;
        }
        if (y >= (rry0 += ah) && y < (rry0 = rry1 - ah)) {
            return true;
        }
        x = (x - rrx0) / aw;
        y = (y - rry0) / ah;
        return x * x + y * y <= 1.0;
    }

    @Override
    protected Path2D.Double outline() {
        Path2D.Double p = new Path2D.Double();
        double x = getX(), y = getY(), w = getWidth(), h = getHeight();
        if (w < 0 || h < 0) {
            return p;
        }
        double aw = Math.min(w, Math.abs(getArcWidth())) / 2.0;
        double ah = Math.min(h, Math.abs(getArcHeight())) / 2.0;
        double k = 0.5522847498307933;
        double cw = aw * k, ch = ah * k;
        p.moveTo(x, y + ah);
        p.lineTo(x, y + h - ah);
        p.curveTo(x, y + h - ah + ch, x + aw - cw, y + h, x + aw, y + h);
        p.lineTo(x + w - aw, y + h);
        p.curveTo(x + w - aw + cw, y + h, x + w, y + h - ah + ch, x + w, y + h - ah);
        p.lineTo(x + w, y + ah);
        p.curveTo(x + w, y + ah - ch, x + w - aw + cw, y, x + w - aw, y);
        p.lineTo(x + aw, y);
        p.curveTo(x + aw - cw, y, x, y + ah - ch, x, y + ah);
        p.closePath();
        return p;
    }
}
