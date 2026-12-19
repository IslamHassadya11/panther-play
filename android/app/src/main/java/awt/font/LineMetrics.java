package awt.font;

import awt.Font;

/** Stands in for java.awt.font.LineMetrics on Android. */
public class LineMetrics {
    private final int chars;
    private final float ascent;
    private final float descent;
    private final float leading;

    public LineMetrics(Font font, int chars) {
        android.graphics.Paint.FontMetrics fm = font.measuring().getFontMetrics();
        this.chars = chars;
        this.ascent = -fm.ascent;
        this.descent = fm.descent;
        this.leading = Math.max(0, fm.leading);
    }

    public int getNumChars() {
        return chars;
    }

    public float getAscent() {
        return ascent;
    }

    public float getDescent() {
        return descent;
    }

    public float getLeading() {
        return leading;
    }

    public float getHeight() {
        return ascent + descent + leading;
    }

    public int getBaselineIndex() {
        return 0;
    }

    public float[] getBaselineOffsets() {
        return new float[]{0, (descent - ascent) / 2, -ascent};
    }

    public float getStrikethroughOffset() {
        return -ascent / 3;
    }

    public float getStrikethroughThickness() {
        return Math.max(1, ascent / 12);
    }

    public float getUnderlineOffset() {
        return descent / 3;
    }

    public float getUnderlineThickness() {
        return Math.max(1, ascent / 12);
    }
}
