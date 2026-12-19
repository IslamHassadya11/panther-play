package awt;

import awt.font.FontRenderContext;
import awt.geom.Rectangle2D;

/** Stands in for java.awt.FontMetrics on Android, measured with Android's text measuring. */
public class FontMetrics implements java.io.Serializable {
    private static final float ROUNDING_UP = 0.95f;
    protected Font font;
    private final int ascent;
    private final int descent;
    private final int leading;
    private final float floatAscent;
    private final float floatDescent;
    private final float floatLeading;

    protected FontMetrics(Font font) {
        this.font = font;
        android.graphics.Paint.FontMetrics fm = font.measuring().getFontMetrics();
        floatAscent = -fm.ascent;
        floatDescent = fm.descent;
        floatLeading = Math.max(0, fm.leading);
        ascent = (int) (ROUNDING_UP + floatAscent);
        descent = (int) (ROUNDING_UP + floatDescent);
        leading = (int) (ROUNDING_UP + floatDescent + floatLeading) - (int) (ROUNDING_UP + floatDescent);
    }

    /** The metrics of a font. */
    public static FontMetrics of(Font font) {
        return new FontMetrics(font);
    }

    public Font getFont() {
        return font;
    }

    public FontRenderContext getFontRenderContext() {
        return new FontRenderContext(null, true, true);
    }

    public int getLeading() {
        return leading;
    }

    public int getAscent() {
        return ascent;
    }

    public int getDescent() {
        return descent;
    }

    public int getHeight() {
        return leading + ascent + descent;
    }

    public int getMaxAscent() {
        return ascent;
    }

    public int getMaxDescent() {
        return descent;
    }

    public int getMaxAdvance() {
        return charWidth('W');
    }

    public float ascentFloat() {
        return floatAscent;
    }

    public float descentFloat() {
        return floatDescent;
    }

    public float leadingFloat() {
        return floatLeading;
    }

    public int charWidth(int codePoint) {
        return stringWidth(new String(Character.toChars(codePoint)));
    }

    public int charWidth(char ch) {
        return stringWidth(String.valueOf(ch));
    }

    public int stringWidth(String str) {
        if (str == null || str.isEmpty()) {
            return 0;
        }
        return (int) (0.5 + font.measuring().measureText(str));
    }

    public int charsWidth(char[] data, int off, int len) {
        return stringWidth(new String(data, off, len));
    }

    public int bytesWidth(byte[] data, int off, int len) {
        return stringWidth(new String(data, off, len, java.nio.charset.StandardCharsets.ISO_8859_1));
    }

    public int[] getWidths() {
        int[] widths = new int[256];
        for (char ch = 0; ch < 256; ch++) {
            widths[ch] = charWidth(ch);
        }
        return widths;
    }

    public Rectangle2D getStringBounds(String str, Graphics context) {
        float w = str == null ? 0 : font.measuring().measureText(str);
        return new Rectangle2D.Float(0, -floatAscent, w, floatAscent + floatDescent + floatLeading);
    }

    public Rectangle2D getStringBounds(String str, int beginIndex, int limit, Graphics context) {
        return getStringBounds(str.substring(beginIndex, limit), context);
    }

    public Rectangle2D getStringBounds(char[] chars, int beginIndex, int limit, Graphics context) {
        return getStringBounds(new String(chars, beginIndex, limit - beginIndex), context);
    }

    public Rectangle2D getMaxCharBounds(Graphics context) {
        return new Rectangle2D.Float(0, -floatAscent, getMaxAdvance(), floatAscent + floatDescent + floatLeading);
    }

    public awt.font.LineMetrics getLineMetrics(String str, Graphics context) {
        return new awt.font.LineMetrics(font, str.length());
    }

    @Override
    public String toString() {
        return getClass().getName() + "[font=" + font + "ascent=" + ascent + ", descent=" + descent + ", height="
                + getHeight() + "]";
    }
}
