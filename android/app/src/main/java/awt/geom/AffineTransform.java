package awt.geom;

import awt.Shape;

/** Stands in for java.awt.geom.AffineTransform on Android. */
public class AffineTransform implements Cloneable, java.io.Serializable {
    public static final int TYPE_IDENTITY = 0;
    public static final int TYPE_TRANSLATION = 1;
    public static final int TYPE_UNIFORM_SCALE = 2;
    public static final int TYPE_GENERAL_SCALE = 4;
    public static final int TYPE_QUADRANT_ROTATION = 8;
    public static final int TYPE_GENERAL_ROTATION = 16;
    public static final int TYPE_GENERAL_TRANSFORM = 32;
    public static final int TYPE_FLIP = 64;

    double m00 = 1, m10, m01, m11 = 1, m02, m12;

    public AffineTransform() {
    }

    public AffineTransform(AffineTransform tx) {
        setTransform(tx);
    }

    public AffineTransform(double m00, double m10, double m01, double m11, double m02, double m12) {
        setTransform(m00, m10, m01, m11, m02, m12);
    }

    public AffineTransform(float m00, float m10, float m01, float m11, float m02, float m12) {
        setTransform(m00, m10, m01, m11, m02, m12);
    }

    public AffineTransform(double[] m) {
        m00 = m[0];
        m10 = m[1];
        m01 = m[2];
        m11 = m[3];
        if (m.length > 5) {
            m02 = m[4];
            m12 = m[5];
        }
    }

    public static AffineTransform getTranslateInstance(double tx, double ty) {
        AffineTransform t = new AffineTransform();
        t.setToTranslation(tx, ty);
        return t;
    }

    public static AffineTransform getRotateInstance(double theta) {
        AffineTransform t = new AffineTransform();
        t.setToRotation(theta);
        return t;
    }

    public static AffineTransform getRotateInstance(double theta, double anchorx, double anchory) {
        AffineTransform t = new AffineTransform();
        t.setToRotation(theta, anchorx, anchory);
        return t;
    }

    public static AffineTransform getScaleInstance(double sx, double sy) {
        AffineTransform t = new AffineTransform();
        t.setToScale(sx, sy);
        return t;
    }

    public static AffineTransform getShearInstance(double shx, double shy) {
        AffineTransform t = new AffineTransform();
        t.setToShear(shx, shy);
        return t;
    }

    public int getType() {
        if (isIdentity()) {
            return TYPE_IDENTITY;
        }
        int t = 0;
        if (m02 != 0 || m12 != 0) {
            t |= TYPE_TRANSLATION;
        }
        if (m01 != 0 || m10 != 0) {
            t |= TYPE_GENERAL_TRANSFORM;
        } else if (m00 != 1 || m11 != 1) {
            t |= m00 == m11 ? TYPE_UNIFORM_SCALE : TYPE_GENERAL_SCALE;
        }
        return t;
    }

    public double getDeterminant() {
        return m00 * m11 - m01 * m10;
    }

    public void getMatrix(double[] m) {
        m[0] = m00;
        m[1] = m10;
        m[2] = m01;
        m[3] = m11;
        if (m.length > 5) {
            m[4] = m02;
            m[5] = m12;
        }
    }

    public double getScaleX() {
        return m00;
    }

    public double getScaleY() {
        return m11;
    }

    public double getShearX() {
        return m01;
    }

    public double getShearY() {
        return m10;
    }

    public double getTranslateX() {
        return m02;
    }

    public double getTranslateY() {
        return m12;
    }

    public void translate(double tx, double ty) {
        m02 = tx * m00 + ty * m01 + m02;
        m12 = tx * m10 + ty * m11 + m12;
    }

    public void rotate(double theta) {
        double sin = Math.sin(theta);
        double cos = Math.cos(theta);
        if (Math.abs(sin) < 1e-15) {
            sin = 0;
            cos = Math.signum(cos);
        } else if (Math.abs(cos) < 1e-15) {
            cos = 0;
            sin = Math.signum(sin);
        }
        double n00 = m00 * cos + m01 * sin;
        double n01 = -m00 * sin + m01 * cos;
        double n10 = m10 * cos + m11 * sin;
        double n11 = -m10 * sin + m11 * cos;
        m00 = n00;
        m01 = n01;
        m10 = n10;
        m11 = n11;
    }

    public void rotate(double theta, double anchorx, double anchory) {
        translate(anchorx, anchory);
        rotate(theta);
        translate(-anchorx, -anchory);
    }

    public void rotate(double vecx, double vecy) {
        rotate(Math.atan2(vecy, vecx));
    }

    public void quadrantRotate(int numquadrants) {
        rotate(numquadrants * Math.PI / 2);
    }

    public void scale(double sx, double sy) {
        m00 *= sx;
        m10 *= sx;
        m01 *= sy;
        m11 *= sy;
    }

    public void shear(double shx, double shy) {
        double n00 = m00 + m01 * shy;
        double n01 = m00 * shx + m01;
        double n10 = m10 + m11 * shy;
        double n11 = m10 * shx + m11;
        m00 = n00;
        m01 = n01;
        m10 = n10;
        m11 = n11;
    }

    public void setToIdentity() {
        m00 = m11 = 1;
        m10 = m01 = m02 = m12 = 0;
    }

    public void setToTranslation(double tx, double ty) {
        setToIdentity();
        m02 = tx;
        m12 = ty;
    }

    public void setToRotation(double theta) {
        setToIdentity();
        rotate(theta);
    }

    public void setToRotation(double theta, double anchorx, double anchory) {
        setToIdentity();
        rotate(theta, anchorx, anchory);
    }

    public void setToScale(double sx, double sy) {
        setToIdentity();
        m00 = sx;
        m11 = sy;
    }

    public void setToShear(double shx, double shy) {
        setToIdentity();
        m01 = shx;
        m10 = shy;
    }

    public void setTransform(AffineTransform tx) {
        setTransform(tx.m00, tx.m10, tx.m01, tx.m11, tx.m02, tx.m12);
    }

    public void setTransform(double m00, double m10, double m01, double m11, double m02, double m12) {
        this.m00 = m00;
        this.m10 = m10;
        this.m01 = m01;
        this.m11 = m11;
        this.m02 = m02;
        this.m12 = m12;
    }

    public void concatenate(AffineTransform tx) {
        double n00 = m00 * tx.m00 + m01 * tx.m10;
        double n01 = m00 * tx.m01 + m01 * tx.m11;
        double n02 = m00 * tx.m02 + m01 * tx.m12 + m02;
        double n10 = m10 * tx.m00 + m11 * tx.m10;
        double n11 = m10 * tx.m01 + m11 * tx.m11;
        double n12 = m10 * tx.m02 + m11 * tx.m12 + m12;
        setTransform(n00, n10, n01, n11, n02, n12);
    }

    public void preConcatenate(AffineTransform tx) {
        double n00 = tx.m00 * m00 + tx.m01 * m10;
        double n01 = tx.m00 * m01 + tx.m01 * m11;
        double n02 = tx.m00 * m02 + tx.m01 * m12 + tx.m02;
        double n10 = tx.m10 * m00 + tx.m11 * m10;
        double n11 = tx.m10 * m01 + tx.m11 * m11;
        double n12 = tx.m10 * m02 + tx.m11 * m12 + tx.m12;
        setTransform(n00, n10, n01, n11, n02, n12);
    }

    public AffineTransform createInverse() throws NoninvertibleTransformException {
        double det = getDeterminant();
        if (Math.abs(det) <= Double.MIN_VALUE) {
            throw new NoninvertibleTransformException("Determinant is " + det);
        }
        return new AffineTransform(m11 / det, -m10 / det, -m01 / det, m00 / det, (m01 * m12 - m11 * m02) / det,
                (m10 * m02 - m00 * m12) / det);
    }

    public void invert() throws NoninvertibleTransformException {
        setTransform(createInverse());
    }

    public Point2D transform(Point2D ptSrc, Point2D ptDst) {
        if (ptDst == null) {
            ptDst = new Point2D.Double();
        }
        double x = ptSrc.getX();
        double y = ptSrc.getY();
        ptDst.setLocation(x * m00 + y * m01 + m02, x * m10 + y * m11 + m12);
        return ptDst;
    }

    public void transform(Point2D[] ptSrc, int srcOff, Point2D[] ptDst, int dstOff, int numPts) {
        while (--numPts >= 0) {
            Point2D src = ptSrc[srcOff++];
            Point2D dst = ptDst[dstOff];
            ptDst[dstOff++] = transform(src, dst);
        }
    }

    public void transform(double[] src, int srcOff, double[] dst, int dstOff, int numPts) {
        if (dst == src && dstOff > srcOff && dstOff < srcOff + numPts * 2) {
            System.arraycopy(src, srcOff, dst, dstOff, numPts * 2);
            srcOff = dstOff;
        }
        for (int i = 0; i < numPts; i++) {
            double x = src[srcOff + 2 * i], y = src[srcOff + 2 * i + 1];
            dst[dstOff + 2 * i] = x * m00 + y * m01 + m02;
            dst[dstOff + 2 * i + 1] = x * m10 + y * m11 + m12;
        }
    }

    public void transform(float[] src, int srcOff, float[] dst, int dstOff, int numPts) {
        for (int i = 0; i < numPts; i++) {
            double x = src[srcOff + 2 * i], y = src[srcOff + 2 * i + 1];
            dst[dstOff + 2 * i] = (float) (x * m00 + y * m01 + m02);
            dst[dstOff + 2 * i + 1] = (float) (x * m10 + y * m11 + m12);
        }
    }

    public void transform(double[] src, int srcOff, float[] dst, int dstOff, int numPts) {
        for (int i = 0; i < numPts; i++) {
            double x = src[srcOff + 2 * i], y = src[srcOff + 2 * i + 1];
            dst[dstOff + 2 * i] = (float) (x * m00 + y * m01 + m02);
            dst[dstOff + 2 * i + 1] = (float) (x * m10 + y * m11 + m12);
        }
    }

    public void transform(float[] src, int srcOff, double[] dst, int dstOff, int numPts) {
        for (int i = 0; i < numPts; i++) {
            double x = src[srcOff + 2 * i], y = src[srcOff + 2 * i + 1];
            dst[dstOff + 2 * i] = x * m00 + y * m01 + m02;
            dst[dstOff + 2 * i + 1] = x * m10 + y * m11 + m12;
        }
    }

    public Point2D inverseTransform(Point2D ptSrc, Point2D ptDst) throws NoninvertibleTransformException {
        return createInverse().transform(ptSrc, ptDst);
    }

    public void inverseTransform(double[] src, int srcOff, double[] dst, int dstOff, int numPts)
            throws NoninvertibleTransformException {
        createInverse().transform(src, srcOff, dst, dstOff, numPts);
    }

    public Point2D deltaTransform(Point2D ptSrc, Point2D ptDst) {
        if (ptDst == null) {
            ptDst = new Point2D.Double();
        }
        double x = ptSrc.getX();
        double y = ptSrc.getY();
        ptDst.setLocation(x * m00 + y * m01, x * m10 + y * m11);
        return ptDst;
    }

    public void deltaTransform(double[] src, int srcOff, double[] dst, int dstOff, int numPts) {
        for (int i = 0; i < numPts; i++) {
            double x = src[srcOff + 2 * i], y = src[srcOff + 2 * i + 1];
            dst[dstOff + 2 * i] = x * m00 + y * m01;
            dst[dstOff + 2 * i + 1] = x * m10 + y * m11;
        }
    }

    public Shape createTransformedShape(Shape pSrc) {
        if (pSrc == null) {
            return null;
        }
        return new Path2D.Double(pSrc, this);
    }

    public boolean isIdentity() {
        return m00 == 1 && m11 == 1 && m10 == 0 && m01 == 0 && m02 == 0 && m12 == 0;
    }

    /** The same transform as an Android matrix. */
    public android.graphics.Matrix toMatrix() {
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.setValues(new float[]{(float) m00, (float) m01, (float) m02, (float) m10, (float) m11, (float) m12, 0, 0, 1});
        return m;
    }

    @Override
    public Object clone() {
        try {
            return super.clone();
        } catch (CloneNotSupportedException e) {
            throw new InternalError(e);
        }
    }

    @Override
    public int hashCode() {
        long bits = Double.doubleToLongBits(m00);
        bits = bits * 31 + Double.doubleToLongBits(m01);
        bits = bits * 31 + Double.doubleToLongBits(m02);
        bits = bits * 31 + Double.doubleToLongBits(m10);
        bits = bits * 31 + Double.doubleToLongBits(m11);
        bits = bits * 31 + Double.doubleToLongBits(m12);
        return ((int) bits) ^ ((int) (bits >> 32));
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof AffineTransform a)) {
            return false;
        }
        return m00 == a.m00 && m01 == a.m01 && m02 == a.m02 && m10 == a.m10 && m11 == a.m11 && m12 == a.m12;
    }

    @Override
    public String toString() {
        return "AffineTransform[[" + m00 + ", " + m01 + ", " + m02 + "], [" + m10 + ", " + m11 + ", " + m12 + "]]";
    }
}
