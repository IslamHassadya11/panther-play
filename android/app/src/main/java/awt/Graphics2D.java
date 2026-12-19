package awt;

import awt.font.FontRenderContext;
import awt.geom.AffineTransform;
import awt.image.BufferedImage;
import awt.image.BufferedImageOp;
import awt.image.ImageObserver;

import java.text.AttributedCharacterIterator;
import java.util.Map;

/** Stands in for java.awt.Graphics2D on Android. */
public abstract class Graphics2D extends Graphics {
    protected Graphics2D() {
    }

    public abstract void draw(Shape s);

    public abstract boolean drawImage(Image img, AffineTransform xform, ImageObserver obs);

    public abstract void drawImage(BufferedImage img, BufferedImageOp op, int x, int y);

    public abstract void drawString(String str, float x, float y);

    public abstract void drawString(AttributedCharacterIterator iterator, float x, float y);

    public abstract void fill(Shape s);

    public abstract boolean hit(Rectangle rect, Shape s, boolean onStroke);

    public abstract GraphicsConfiguration getDeviceConfiguration();

    public abstract void setComposite(Composite comp);

    public abstract void setPaint(Paint paint);

    public abstract void setStroke(Stroke s);

    public abstract void setRenderingHint(RenderingHints.Key hintKey, Object hintValue);

    public abstract Object getRenderingHint(RenderingHints.Key hintKey);

    public abstract void setRenderingHints(Map<?, ?> hints);

    public abstract void addRenderingHints(Map<?, ?> hints);

    public abstract RenderingHints getRenderingHints();

    public abstract void translate(double tx, double ty);

    public abstract void rotate(double theta);

    public abstract void rotate(double theta, double x, double y);

    public abstract void scale(double sx, double sy);

    public abstract void shear(double shx, double shy);

    public abstract void transform(AffineTransform tx);

    public abstract void setTransform(AffineTransform tx);

    public abstract AffineTransform getTransform();

    public abstract Paint getPaint();

    public abstract Composite getComposite();

    public abstract void setBackground(Color color);

    public abstract Color getBackground();

    public abstract Stroke getStroke();

    public abstract void clip(Shape s);

    public abstract FontRenderContext getFontRenderContext();
}
