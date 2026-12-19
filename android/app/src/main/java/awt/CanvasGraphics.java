package awt;

import awt.font.FontRenderContext;
import awt.geom.AffineTransform;
import awt.geom.Arc2D;
import awt.geom.Ellipse2D;
import awt.geom.Line2D;
import awt.geom.NoninvertibleTransformException;
import awt.geom.Path2D;
import awt.geom.Rectangle2D;
import awt.geom.RoundRectangle2D;
import awt.geom.Shapes;
import awt.image.BufferedImage;
import awt.image.BufferedImageOp;
import awt.image.ImageObserver;

import java.text.AttributedCharacterIterator;
import java.text.CharacterIterator;
import java.util.Map;

/**
 * The Graphics2D of the game on Android: it draws on an Android canvas, the screen's or an image's. All drawing
 * objects made from one canvas share it; before each drawing the canvas gets the clip and transform of the object
 * that draws.
 */
public final class CanvasGraphics extends Graphics2D {

    /** What the drawing objects of one canvas share. */
    private static final class Target {
        final android.graphics.Canvas canvas;
        final float density;
        final int baseCount;
        final BufferedImage image;
        CanvasGraphics owner;
        int ownerVersion = -1;

        Target(android.graphics.Canvas canvas, float density, BufferedImage image) {
            this.canvas = canvas;
            this.density = density;
            this.baseCount = canvas.save();
            this.image = image;
        }
    }

    private static final Font DEFAULT_FONT = new Font(Font.DIALOG, Font.PLAIN, 12);
    private final Target target;
    private AffineTransform transform;
    /** The clip in the space of the canvas before the transform (and before the screen's density), or null. */
    private Rectangle2D clipRect;
    private android.graphics.Path clipPath;
    private Color color = Color.WHITE;
    private Paint paint = Color.WHITE;
    private Font font = DEFAULT_FONT;
    private Stroke stroke = new BasicStroke();
    private Composite composite = AlphaComposite.SrcOver;
    private Color background = Color.BLACK;
    private RenderingHints hints = new RenderingHints(null);
    private final android.graphics.Paint fill = new android.graphics.Paint();
    private int version;
    private static int versions;
    private boolean disposed;

    /** Draws on the screen's canvas, where one pixel of the game is {@code density} pixels of the phone. */
    public CanvasGraphics(android.graphics.Canvas canvas, float density) {
        target = new Target(canvas, density, null);
        transform = new AffineTransform();
        newVersion();
    }

    /** Draws on an image. */
    public CanvasGraphics(BufferedImage image) {
        target = new Target(new android.graphics.Canvas(image.bitmap()), 1f, image);
        transform = new AffineTransform();
        color = Color.WHITE;
        paint = Color.WHITE;
        newVersion();
    }

    private CanvasGraphics(CanvasGraphics from) {
        target = from.target;
        transform = new AffineTransform(from.transform);
        clipRect = from.clipRect;
        clipPath = from.clipPath;
        color = from.color;
        paint = from.paint;
        font = from.font;
        stroke = from.stroke;
        composite = from.composite;
        background = from.background;
        hints = (RenderingHints) from.hints.clone();
        newVersion();
    }

    private void newVersion() {
        version = ++versions;
    }

    /** Gives the canvas this object's clip and transform, unless it has them already. */
    private android.graphics.Canvas canvas() {
        Target t = target;
        if (t.owner != this || t.ownerVersion != version) {
            android.graphics.Canvas c = t.canvas;
            c.restoreToCount(t.baseCount);
            c.save();
            if (t.density != 1f) {
                c.scale(t.density, t.density);
            }
            if (clipRect != null) {
                c.clipRect((float) clipRect.getX(), (float) clipRect.getY(), (float) clipRect.getMaxX(),
                        (float) clipRect.getMaxY());
            } else if (clipPath != null) {
                c.clipPath(clipPath);
            }
            if (!transform.isIdentity()) {
                c.concat(transform.toMatrix());
            }
            t.owner = this;
            t.ownerVersion = version;
        }
        if (t.image != null) {
            t.image.changed();
        }
        return t.canvas;
    }

    /** Ends the drawing on the canvas (the screen's canvas is then handed back to Android). */
    public void finish() {
        target.canvas.restoreToCount(target.baseCount);
        target.owner = null;
    }

    // ------------------------------------------------------------------ paint

    private boolean antialias() {
        return hints.get(RenderingHints.KEY_ANTIALIASING) == RenderingHints.VALUE_ANTIALIAS_ON;
    }

    private boolean smoothImages() {
        Object v = hints.get(RenderingHints.KEY_INTERPOLATION);
        if (v != null) {
            return v != RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR;
        }
        return hints.get(RenderingHints.KEY_RENDERING) == RenderingHints.VALUE_RENDER_QUALITY;
    }

    private float extraAlpha() {
        return composite instanceof AlphaComposite ac ? ac.getAlpha() : 1f;
    }

    private void blend(android.graphics.Paint p) {
        p.setBlendMode(composite instanceof AlphaComposite ac ? ac.blendMode() : null);
    }

    private android.graphics.Paint shapePaint(boolean stroked) {
        android.graphics.Paint p = fill;
        p.reset();
        p.setAntiAlias(antialias());
        p.setStyle(stroked ? android.graphics.Paint.Style.STROKE : android.graphics.Paint.Style.FILL);
        if (stroked && stroke instanceof BasicStroke bs) {
            bs.applyTo(p);
        }
        setColorOrShader(p);
        blend(p);
        return p;
    }

    private void setColorOrShader(android.graphics.Paint p) {
        float extra = extraAlpha();
        if (paint instanceof Color c) {
            int argb = c.getRGB();
            if (extra < 1f) {
                int a = Math.round((argb >>> 24) * extra);
                argb = (a << 24) | (argb & 0xffffff);
            }
            p.setColor(argb);
            p.setShader(null);
        } else {
            p.setColor(0xff000000);
            p.setShader(shaderOf(paint));
            if (extra < 1f) {
                p.setAlpha(Math.round(255 * extra));
            }
        }
    }

    private static android.graphics.Shader shaderOf(Paint paint) {
        if (paint instanceof GradientPaint gp) {
            return new android.graphics.LinearGradient((float) gp.getPoint1().getX(), (float) gp.getPoint1().getY(),
                    (float) gp.getPoint2().getX(), (float) gp.getPoint2().getY(), gp.getColor1().getRGB(),
                    gp.getColor2().getRGB(), gp.isCyclic() ? android.graphics.Shader.TileMode.MIRROR
                    : android.graphics.Shader.TileMode.CLAMP);
        }
        if (paint instanceof MultipleGradientPaint mg) {
            Color[] cs = mg.getColors();
            int[] colors = new int[cs.length];
            long[] packed = new long[cs.length];
            for (int i = 0; i < cs.length; i++) {
                colors[i] = cs[i].getRGB();
                packed[i] = android.graphics.Color.pack(colors[i]);
            }
            float[] fractions = mg.getFractions();
            android.graphics.Shader.TileMode tile = switch (mg.getCycleMethod()) {
                case REFLECT -> android.graphics.Shader.TileMode.MIRROR;
                case REPEAT -> android.graphics.Shader.TileMode.REPEAT;
                default -> android.graphics.Shader.TileMode.CLAMP;
            };
            android.graphics.Shader shader;
            if (mg instanceof LinearGradientPaint lg) {
                shader = new android.graphics.LinearGradient((float) lg.getStartPoint().getX(),
                        (float) lg.getStartPoint().getY(), (float) lg.getEndPoint().getX(),
                        (float) lg.getEndPoint().getY(), colors, fractions, tile);
            } else {
                RadialGradientPaint rg = (RadialGradientPaint) mg;
                double cx = rg.getCenterPoint().getX(), cy = rg.getCenterPoint().getY();
                double fx = rg.getFocusPoint().getX(), fy = rg.getFocusPoint().getY();
                float r = rg.getRadius();
                double d = Math.hypot(fx - cx, fy - cy);
                if (d < 1e-6) {
                    shader = new android.graphics.RadialGradient((float) cx, (float) cy, r, colors, fractions, tile);
                } else {
                    if (d > r * 0.99) {
                        fx = cx + (fx - cx) * r * 0.99 / d;
                        fy = cy + (fy - cy) * r * 0.99 / d;
                    }
                    shader = new android.graphics.RadialGradient((float) fx, (float) fy, 0f, (float) cx, (float) cy, r,
                            packed, fractions, tile);
                }
            }
            AffineTransform gt = mg.getTransform();
            if (!gt.isIdentity()) {
                shader.setLocalMatrix(gt.toMatrix());
            }
            return shader;
        }
        return null;
    }

    // ------------------------------------------------------------------ Graphics

    @Override
    public Graphics create() {
        return new CanvasGraphics(this);
    }

    @Override
    public void translate(int x, int y) {
        translate((double) x, (double) y);
    }

    @Override
    public Color getColor() {
        return color;
    }

    @Override
    public void setColor(Color c) {
        if (c != null) {
            color = c;
            paint = c;
        }
    }

    @Override
    public void setPaintMode() {
        composite = AlphaComposite.SrcOver;
    }

    @Override
    public void setXORMode(Color c1) {
        // A phone screen has no XOR drawing; the color is drawn normally.
    }

    @Override
    public Font getFont() {
        return font;
    }

    @Override
    public void setFont(Font font) {
        if (font != null) {
            this.font = font;
        }
    }

    @Override
    public FontMetrics getFontMetrics(Font f) {
        return FontMetrics.of(f);
    }

    // ------------------------------------------------------------------ clip

    private AffineTransform inverse() {
        try {
            return transform.createInverse();
        } catch (NoninvertibleTransformException e) {
            return new AffineTransform();
        }
    }

    @Override
    public Rectangle getClipBounds() {
        Shape c = getClip();
        return c == null ? null : c.getBounds();
    }

    @Override
    public void clipRect(int x, int y, int width, int height) {
        clip(new Rectangle(x, y, width, height));
    }

    @Override
    public void setClip(int x, int y, int width, int height) {
        setClip(new Rectangle(x, y, width, height));
    }

    @Override
    public Shape getClip() {
        if (clipRect == null && clipPath == null) {
            return null;
        }
        AffineTransform inv = inverse();
        if (clipRect != null) {
            if (isTranslateOnly(transform)) {
                return new Rectangle2D.Double(clipRect.getX() - transform.getTranslateX(),
                        clipRect.getY() - transform.getTranslateY(), clipRect.getWidth(), clipRect.getHeight());
            }
            return inv.createTransformedShape(clipRect);
        }
        android.graphics.Path p = new android.graphics.Path(clipPath);
        p.transform(inv.toMatrix());
        return Shapes.fromPath(p);
    }

    private static boolean isTranslateOnly(AffineTransform t) {
        return t.getScaleX() == 1 && t.getScaleY() == 1 && t.getShearX() == 0 && t.getShearY() == 0;
    }

    @Override
    public void setClip(Shape clip) {
        clipRect = null;
        clipPath = null;
        if (clip != null) {
            setDeviceClip(clip);
        }
        newVersion();
    }

    private void setDeviceClip(Shape clip) {
        if (clip instanceof Rectangle2D r && isTranslateOnly(transform)) {
            clipRect = new Rectangle2D.Double(r.getX() + transform.getTranslateX(), r.getY() + transform.getTranslateY(),
                    Math.max(0, r.getWidth()), Math.max(0, r.getHeight()));
        } else if (clip instanceof Rectangle2D r && transform.getShearX() == 0 && transform.getShearY() == 0) {
            clipRect = transform.createTransformedShape(r).getBounds2D();
        } else {
            clipPath = Shapes.path(clip, transform);
        }
    }

    @Override
    public void clip(Shape s) {
        if (s == null) {
            setClip(null);
            return;
        }
        Rectangle2D oldRect = clipRect;
        android.graphics.Path oldPath = clipPath;
        clipRect = null;
        clipPath = null;
        setDeviceClip(s);
        if (oldRect != null) {
            if (clipRect != null) {
                Rectangle2D both = oldRect.createIntersection(clipRect);
                clipRect = new Rectangle2D.Double(both.getX(), both.getY(), Math.max(0, both.getWidth()),
                        Math.max(0, both.getHeight()));
            } else {
                android.graphics.Path r = new android.graphics.Path();
                r.addRect((float) oldRect.getX(), (float) oldRect.getY(), (float) oldRect.getMaxX(),
                        (float) oldRect.getMaxY(), android.graphics.Path.Direction.CW);
                android.graphics.Path out = new android.graphics.Path();
                out.op(r, clipPath, android.graphics.Path.Op.INTERSECT);
                clipPath = out;
            }
        } else if (oldPath != null) {
            android.graphics.Path mine = clipPath;
            if (clipRect != null) {
                mine = new android.graphics.Path();
                mine.addRect((float) clipRect.getX(), (float) clipRect.getY(), (float) clipRect.getMaxX(),
                        (float) clipRect.getMaxY(), android.graphics.Path.Direction.CW);
                clipRect = null;
            }
            android.graphics.Path out = new android.graphics.Path();
            out.op(oldPath, mine, android.graphics.Path.Op.INTERSECT);
            clipPath = out;
        }
        newVersion();
    }

    @Override
    public boolean hitClip(int x, int y, int width, int height) {
        Shape c = getClip();
        return c == null || c.intersects(x, y, width, height);
    }

    @Override
    public void copyArea(int x, int y, int width, int height, int dx, int dy) {
        if (target.image == null) {
            return;
        }
        android.graphics.Bitmap part = android.graphics.Bitmap.createBitmap(target.image.bitmap(),
                Math.max(0, x + (int) transform.getTranslateX()), Math.max(0, y + (int) transform.getTranslateY()),
                width, height);
        drawImage(new BufferedImage(part), x + dx, y + dy, null);
    }

    // ------------------------------------------------------------------ shapes

    @Override
    public void drawLine(int x1, int y1, int x2, int y2) {
        android.graphics.Canvas c = canvas();
        android.graphics.Paint p = shapePaint(true);
        float off = pixelOffset();
        if (x1 == x2 && y1 == y2 && isSquareCap()) {
            p.setStyle(android.graphics.Paint.Style.FILL);
            float w = Math.max(1f, p.getStrokeWidth());
            c.drawRect(x1 + off - w / 2, y1 + off - w / 2, x1 + off + w / 2, y1 + off + w / 2, p);
            return;
        }
        c.drawLine(x1 + off, y1 + off, x2 + off, y2 + off, p);
    }

    private boolean isSquareCap() {
        return stroke instanceof BasicStroke bs && bs.getEndCap() == BasicStroke.CAP_SQUARE;
    }

    /** Half a pixel for the outlines drawn on whole pixels, so a one-pixel line covers one row of pixels, as in Java. */
    private float pixelOffset() {
        if (hints.get(RenderingHints.KEY_STROKE_CONTROL) == RenderingHints.VALUE_STROKE_PURE) {
            return 0f;
        }
        if (stroke instanceof BasicStroke bs) {
            float w = bs.getLineWidth();
            return Math.round(w) % 2 == 1 || w <= 1f ? 0.5f : 0f;
        }
        return 0f;
    }

    @Override
    public void fillRect(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        canvas().drawRect(x, y, x + width, y + height, shapePaint(false));
    }

    @Override
    public void drawRect(int x, int y, int width, int height) {
        if (width < 0 || height < 0) {
            return;
        }
        float off = pixelOffset();
        canvas().drawRect(x + off, y + off, x + width + off, y + height + off, shapePaint(true));
    }

    @Override
    public void clearRect(int x, int y, int width, int height) {
        Composite c = composite;
        Paint p = paint;
        composite = AlphaComposite.Src;
        paint = background;
        fillRect(x, y, width, height);
        composite = c;
        paint = p;
    }

    @Override
    public void drawRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        float off = pixelOffset();
        draw(new RoundRectangle2D.Float(x + off, y + off, width, height, arcWidth, arcHeight));
    }

    @Override
    public void fillRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        fill(new RoundRectangle2D.Float(x, y, width, height, arcWidth, arcHeight));
    }

    @Override
    public void drawOval(int x, int y, int width, int height) {
        float off = pixelOffset();
        draw(new Ellipse2D.Float(x + off, y + off, width, height));
    }

    @Override
    public void fillOval(int x, int y, int width, int height) {
        fill(new Ellipse2D.Float(x, y, width, height));
    }

    @Override
    public void drawArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
        float off = pixelOffset();
        draw(new Arc2D.Double(x + off, y + off, width, height, startAngle, arcAngle, Arc2D.OPEN));
    }

    @Override
    public void fillArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
        fill(new Arc2D.Double(x, y, width, height, startAngle, arcAngle, Arc2D.PIE));
    }

    private static Path2D.Float poly(int[] xs, int[] ys, int n, boolean close, float off) {
        Path2D.Float p = new Path2D.Float(Path2D.WIND_EVEN_ODD);
        if (n > 0) {
            p.moveTo(xs[0] + off, ys[0] + off);
            for (int i = 1; i < n; i++) {
                p.lineTo(xs[i] + off, ys[i] + off);
            }
            if (close) {
                p.closePath();
            }
        }
        return p;
    }

    @Override
    public void drawPolyline(int[] xPoints, int[] yPoints, int nPoints) {
        draw(poly(xPoints, yPoints, nPoints, false, pixelOffset()));
    }

    @Override
    public void drawPolygon(int[] xPoints, int[] yPoints, int nPoints) {
        draw(poly(xPoints, yPoints, nPoints, true, pixelOffset()));
    }

    @Override
    public void fillPolygon(int[] xPoints, int[] yPoints, int nPoints) {
        fill(poly(xPoints, yPoints, nPoints, true, 0));
    }

    @Override
    public void draw(Shape s) {
        if (s == null) {
            return;
        }
        if (!(stroke instanceof BasicStroke)) {
            fill(stroke.createStrokedShape(s));
            return;
        }
        android.graphics.Canvas c = canvas();
        android.graphics.Paint p = shapePaint(true);
        if (s instanceof Line2D l) {
            c.drawLine((float) l.getX1(), (float) l.getY1(), (float) l.getX2(), (float) l.getY2(), p);
        } else if (s instanceof Rectangle2D r) {
            c.drawRect((float) r.getX(), (float) r.getY(), (float) r.getMaxX(), (float) r.getMaxY(), p);
        } else if (s instanceof Ellipse2D e) {
            c.drawOval((float) e.getX(), (float) e.getY(), (float) e.getMaxX(), (float) e.getMaxY(), p);
        } else {
            c.drawPath(Shapes.path(s, null), p);
        }
    }

    @Override
    public void fill(Shape s) {
        if (s == null) {
            return;
        }
        android.graphics.Canvas c = canvas();
        android.graphics.Paint p = shapePaint(false);
        if (s instanceof Rectangle2D r) {
            if (r.getWidth() > 0 && r.getHeight() > 0) {
                c.drawRect((float) r.getX(), (float) r.getY(), (float) r.getMaxX(), (float) r.getMaxY(), p);
            }
        } else if (s instanceof Ellipse2D e) {
            if (e.getWidth() > 0 && e.getHeight() > 0) {
                c.drawOval((float) e.getX(), (float) e.getY(), (float) e.getMaxX(), (float) e.getMaxY(), p);
            }
        } else if (s instanceof RoundRectangle2D rr) {
            if (rr.getWidth() > 0 && rr.getHeight() > 0) {
                float rx = (float) Math.min(rr.getWidth(), Math.abs(rr.getArcWidth())) / 2f;
                float ry = (float) Math.min(rr.getHeight(), Math.abs(rr.getArcHeight())) / 2f;
                c.drawRoundRect((float) rr.getX(), (float) rr.getY(), (float) rr.getMaxX(), (float) rr.getMaxY(), rx,
                        ry, p);
            }
        } else {
            c.drawPath(Shapes.path(s, null), p);
        }
    }

    @Override
    public boolean hit(Rectangle rect, Shape s, boolean onStroke) {
        if (onStroke) {
            s = stroke.createStrokedShape(s);
        }
        return transform.createTransformedShape(s).intersects(rect);
    }

    // ------------------------------------------------------------------ text

    @Override
    public void drawString(String str, int x, int y) {
        drawString(str, (float) x, (float) y);
    }

    @Override
    public void drawString(String str, float x, float y) {
        if (str == null) {
            throw new NullPointerException("String is null");
        }
        if (str.isEmpty()) {
            return;
        }
        android.graphics.Canvas c = canvas();
        android.graphics.Paint p = fill;
        p.reset();
        p.setAntiAlias(true);
        p.setSubpixelText(true);
        p.setStyle(android.graphics.Paint.Style.FILL);
        font.applyTo(p);
        setColorOrShader(p);
        blend(p);
        c.drawText(str, x, y, p);
    }

    @Override
    public void drawString(AttributedCharacterIterator iterator, int x, int y) {
        drawString(iterator, (float) x, (float) y);
    }

    @Override
    public void drawString(AttributedCharacterIterator iterator, float x, float y) {
        StringBuilder sb = new StringBuilder();
        for (char ch = iterator.first(); ch != CharacterIterator.DONE; ch = iterator.next()) {
            sb.append(ch);
        }
        Object f = iterator.getAttribute(awt.font.TextAttribute.FONT);
        Font old = font;
        if (f instanceof Font ff) {
            font = ff;
        }
        drawString(sb.toString(), x, y);
        font = old;
    }

    @Override
    public FontRenderContext getFontRenderContext() {
        return new FontRenderContext(transform, true,
                hints.get(RenderingHints.KEY_FRACTIONALMETRICS) == RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    // ------------------------------------------------------------------ images

    private android.graphics.Paint imagePaint() {
        android.graphics.Paint p = fill;
        p.reset();
        p.setFilterBitmap(smoothImages());
        p.setAntiAlias(smoothImages());
        float extra = extraAlpha();
        if (extra < 1f) {
            p.setAlpha(Math.round(255 * extra));
        }
        blend(p);
        return p;
    }

    private static android.graphics.Bitmap bitmapOf(Image img) {
        return img instanceof BufferedImage bi ? bi.bitmap() : null;
    }

    @Override
    public boolean drawImage(Image img, int x, int y, ImageObserver observer) {
        android.graphics.Bitmap b = bitmapOf(img);
        if (b == null) {
            return true;
        }
        canvas().drawBitmap(b, x, y, imagePaint());
        return true;
    }

    @Override
    public boolean drawImage(Image img, int x, int y, int width, int height, ImageObserver observer) {
        android.graphics.Bitmap b = bitmapOf(img);
        if (b == null || width == 0 || height == 0) {
            return true;
        }
        canvas().drawBitmap(b, null, new android.graphics.RectF(x, y, x + width, y + height), imagePaint());
        return true;
    }

    @Override
    public boolean drawImage(Image img, int x, int y, Color bgcolor, ImageObserver observer) {
        if (bgcolor != null && img != null) {
            Paint p = paint;
            setColor(bgcolor);
            fillRect(x, y, img.getWidth(null), img.getHeight(null));
            paint = p;
        }
        return drawImage(img, x, y, observer);
    }

    @Override
    public boolean drawImage(Image img, int x, int y, int width, int height, Color bgcolor, ImageObserver observer) {
        if (bgcolor != null) {
            Paint p = paint;
            setColor(bgcolor);
            fillRect(x, y, width, height);
            paint = p;
        }
        return drawImage(img, x, y, width, height, observer);
    }

    @Override
    public boolean drawImage(Image img, int dx1, int dy1, int dx2, int dy2, int sx1, int sy1, int sx2, int sy2,
                             ImageObserver observer) {
        android.graphics.Bitmap b = bitmapOf(img);
        if (b == null) {
            return true;
        }
        android.graphics.Canvas c = canvas();
        boolean flipX = (dx2 < dx1) != (sx2 < sx1);
        boolean flipY = (dy2 < dy1) != (sy2 < sy1);
        android.graphics.Rect src = new android.graphics.Rect(Math.min(sx1, sx2), Math.min(sy1, sy2),
                Math.max(sx1, sx2), Math.max(sy1, sy2));
        android.graphics.RectF dst = new android.graphics.RectF(Math.min(dx1, dx2), Math.min(dy1, dy2),
                Math.max(dx1, dx2), Math.max(dy1, dy2));
        if (flipX || flipY) {
            int save = c.save();
            c.scale(flipX ? -1 : 1, flipY ? -1 : 1, dst.centerX(), dst.centerY());
            c.drawBitmap(b, src, dst, imagePaint());
            c.restoreToCount(save);
        } else {
            c.drawBitmap(b, src, dst, imagePaint());
        }
        return true;
    }

    @Override
    public boolean drawImage(Image img, int dx1, int dy1, int dx2, int dy2, int sx1, int sy1, int sx2, int sy2,
                             Color bgcolor, ImageObserver observer) {
        return drawImage(img, dx1, dy1, dx2, dy2, sx1, sy1, sx2, sy2, observer);
    }

    @Override
    public boolean drawImage(Image img, AffineTransform xform, ImageObserver obs) {
        android.graphics.Bitmap b = bitmapOf(img);
        if (b == null) {
            return true;
        }
        android.graphics.Canvas c = canvas();
        int save = c.save();
        if (xform != null) {
            c.concat(xform.toMatrix());
        }
        c.drawBitmap(b, 0, 0, imagePaint());
        c.restoreToCount(save);
        return true;
    }

    @Override
    public void drawImage(BufferedImage img, BufferedImageOp op, int x, int y) {
        drawImage(op == null ? img : op.filter(img, null), x, y, null);
    }

    // ------------------------------------------------------------------ state

    @Override
    public GraphicsConfiguration getDeviceConfiguration() {
        return GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
    }

    @Override
    public void setComposite(Composite comp) {
        if (comp == null) {
            throw new IllegalArgumentException("null Composite");
        }
        composite = comp;
    }

    @Override
    public void setPaint(Paint paint) {
        if (paint == null) {
            return;
        }
        this.paint = paint;
        if (paint instanceof Color c) {
            color = c;
        }
    }

    @Override
    public void setStroke(Stroke s) {
        if (s == null) {
            throw new IllegalArgumentException("null Stroke");
        }
        stroke = s;
    }

    @Override
    public void setRenderingHint(RenderingHints.Key hintKey, Object hintValue) {
        hints.put(hintKey, hintValue);
    }

    @Override
    public Object getRenderingHint(RenderingHints.Key hintKey) {
        return hints.get(hintKey);
    }

    @Override
    public void setRenderingHints(Map<?, ?> hints) {
        this.hints = new RenderingHints(null);
        addRenderingHints(hints);
    }

    @Override
    public void addRenderingHints(Map<?, ?> hints) {
        for (Map.Entry<?, ?> e : hints.entrySet()) {
            this.hints.put(e.getKey(), e.getValue());
        }
    }

    @Override
    public RenderingHints getRenderingHints() {
        return (RenderingHints) hints.clone();
    }

    @Override
    public void translate(double tx, double ty) {
        transform.translate(tx, ty);
        newVersion();
    }

    @Override
    public void rotate(double theta) {
        transform.rotate(theta);
        newVersion();
    }

    @Override
    public void rotate(double theta, double x, double y) {
        transform.rotate(theta, x, y);
        newVersion();
    }

    @Override
    public void scale(double sx, double sy) {
        transform.scale(sx, sy);
        newVersion();
    }

    @Override
    public void shear(double shx, double shy) {
        transform.shear(shx, shy);
        newVersion();
    }

    @Override
    public void transform(AffineTransform tx) {
        transform.concatenate(tx);
        newVersion();
    }

    @Override
    public void setTransform(AffineTransform tx) {
        transform = new AffineTransform(tx);
        newVersion();
    }

    @Override
    public AffineTransform getTransform() {
        return new AffineTransform(transform);
    }

    @Override
    public Paint getPaint() {
        return paint;
    }

    @Override
    public Composite getComposite() {
        return composite;
    }

    @Override
    public void setBackground(Color color) {
        background = color;
    }

    @Override
    public Color getBackground() {
        return background;
    }

    @Override
    public Stroke getStroke() {
        return stroke;
    }

    @Override
    public void dispose() {
        disposed = true;
        if (target.owner == this) {
            target.owner = null;
        }
    }

    public boolean isDisposed() {
        return disposed;
    }
}
