package awt.font;

import awt.geom.AffineTransform;

/** Stands in for java.awt.font.FontRenderContext on Android. */
public class FontRenderContext {
    private final AffineTransform tx;
    private final boolean antiAliased;
    private final boolean fractional;

    protected FontRenderContext() {
        this(null, false, false);
    }

    public FontRenderContext(AffineTransform tx, boolean isAntiAliased, boolean usesFractionalMetrics) {
        this.tx = tx == null ? new AffineTransform() : new AffineTransform(tx);
        this.antiAliased = isAntiAliased;
        this.fractional = usesFractionalMetrics;
    }

    public FontRenderContext(AffineTransform tx, Object aaHint, Object fmHint) {
        this(tx, aaHint == awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON, fmHint == awt.RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    public AffineTransform getTransform() {
        return new AffineTransform(tx);
    }

    public boolean isAntiAliased() {
        return antiAliased;
    }

    public boolean usesFractionalMetrics() {
        return fractional;
    }

    public boolean isTransformed() {
        return !tx.isIdentity();
    }

    public Object getAntiAliasingHint() {
        return antiAliased ? awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON : awt.RenderingHints.VALUE_TEXT_ANTIALIAS_OFF;
    }

    public Object getFractionalMetricsHint() {
        return fractional ? awt.RenderingHints.VALUE_FRACTIONALMETRICS_ON : awt.RenderingHints.VALUE_FRACTIONALMETRICS_OFF;
    }
}
