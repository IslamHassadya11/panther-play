package awt;

import awt.geom.AffineTransform;
import awt.geom.Path2D;
import awt.geom.PathIterator;
import awt.geom.Rectangle2D;
import awt.geom.Shapes;

/** Stands in for java.awt.Polygon on Android. */
public class Polygon implements Shape, java.io.Serializable {
    public int npoints;
    public int[] xpoints;
    public int[] ypoints;

    public Polygon() {
        xpoints = new int[4];
        ypoints = new int[4];
    }

    public Polygon(int[] xpoints, int[] ypoints, int npoints) {
        this.npoints = npoints;
        this.xpoints = java.util.Arrays.copyOf(xpoints, npoints);
        this.ypoints = java.util.Arrays.copyOf(ypoints, npoints);
    }

    public void reset() {
        npoints = 0;
    }

    public void addPoint(int x, int y) {
        if (npoints >= xpoints.length) {
            xpoints = java.util.Arrays.copyOf(xpoints, npoints * 2 + 1);
            ypoints = java.util.Arrays.copyOf(ypoints, npoints * 2 + 1);
        }
        xpoints[npoints] = x;
        ypoints[npoints] = y;
        npoints++;
    }

    public void translate(int dx, int dy) {
        for (int i = 0; i < npoints; i++) {
            xpoints[i] += dx;
            ypoints[i] += dy;
        }
    }

    private Path2D.Double outline() {
        Path2D.Double p = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        if (npoints > 0) {
            p.moveTo(xpoints[0], ypoints[0]);
            for (int i = 1; i < npoints; i++) {
                p.lineTo(xpoints[i], ypoints[i]);
            }
            p.closePath();
        }
        return p;
    }

    public boolean contains(Point p) {
        return contains(p.x, p.y);
    }

    public boolean contains(int x, int y) {
        return contains((double) x, (double) y);
    }

    @Override
    public Rectangle getBounds() {
        return getBounds2D().getBounds();
    }

    @Override
    public Rectangle2D getBounds2D() {
        return outline().getBounds2D();
    }

    @Override
    public boolean contains(double x, double y) {
        return npoints > 2 && Shapes.contains(this, x, y);
    }

    @Override
    public boolean intersects(double x, double y, double w, double h) {
        return Shapes.intersects(this, x, y, w, h);
    }

    @Override
    public boolean contains(double x, double y, double w, double h) {
        return Shapes.containsRect(this, x, y, w, h);
    }

    @Override
    public PathIterator getPathIterator(AffineTransform at) {
        return outline().getPathIterator(at);
    }
}
