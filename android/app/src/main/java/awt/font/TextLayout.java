package awt.font;

import awt.Font;
import awt.Graphics2D;
import awt.Shape;
import awt.geom.AffineTransform;
import awt.geom.Rectangle2D;
import awt.geom.Shapes;

import java.text.AttributedCharacterIterator;
import java.text.CharacterIterator;
import java.util.Map;

/** Stands in for java.awt.font.TextLayout on Android: one line of text in one font. */
public final class TextLayout {
    private final String text;
    private final Font font;
    private final Boolean rtl;

    public TextLayout(String string, Font font, FontRenderContext frc) {
        if (string == null || string.isEmpty()) {
            throw new IllegalArgumentException("Zero length string passed to TextLayout constructor.");
        }
        this.text = string;
        this.font = font;
        this.rtl = null;
    }

    public TextLayout(String string, Map<? extends AttributedCharacterIterator.Attribute, ?> attributes,
                      FontRenderContext frc) {
        if (string == null || string.isEmpty()) {
            throw new IllegalArgumentException("Zero length string passed to TextLayout constructor.");
        }
        this.text = string;
        this.font = attributes.get(TextAttribute.FONT) instanceof Font f ? f : new Font(attributes);
        this.rtl = attributes.get(TextAttribute.RUN_DIRECTION) instanceof Boolean b ? b : null;
    }

    public TextLayout(AttributedCharacterIterator text, FontRenderContext frc) {
        StringBuilder sb = new StringBuilder();
        for (char c = text.first(); c != CharacterIterator.DONE; c = text.next()) {
            sb.append(c);
        }
        text.first();
        Object f = text.getAttribute(TextAttribute.FONT);
        this.text = sb.toString();
        this.font = f instanceof Font ff ? ff : new Font(text.getAttributes());
        Object r = text.getAttribute(TextAttribute.RUN_DIRECTION);
        this.rtl = r instanceof Boolean b ? b : null;
    }

    TextLayout(String text, Font font, Boolean rtl) {
        this.text = text;
        this.font = font;
        this.rtl = rtl;
    }

    public String text() {
        return text;
    }

    public Font font() {
        return font;
    }

    private android.graphics.Paint paint() {
        return font.measuring();
    }

    public float getAdvance() {
        return paint().measureText(text);
    }

    public float getVisibleAdvance() {
        String t = text.stripTrailing();
        return t.isEmpty() ? 0 : paint().measureText(t);
    }

    public float getAscent() {
        return -paint().getFontMetrics().ascent;
    }

    public float getDescent() {
        return paint().getFontMetrics().descent;
    }

    public float getLeading() {
        return Math.max(0, paint().getFontMetrics().leading);
    }

    public int getCharacterCount() {
        return text.length();
    }

    public boolean isLeftToRight() {
        if (rtl != null) {
            return !rtl;
        }
        for (int i = 0; i < text.length(); i++) {
            byte d = Character.getDirectionality(text.charAt(i));
            if (d == Character.DIRECTIONALITY_RIGHT_TO_LEFT || d == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC) {
                return false;
            }
            if (d == Character.DIRECTIONALITY_LEFT_TO_RIGHT) {
                return true;
            }
        }
        return true;
    }

    /** The outline of the text with its start at (0, 0) on the baseline. */
    private android.graphics.Path path() {
        android.graphics.Path p = new android.graphics.Path();
        paint().getTextPath(text, 0, text.length(), 0, 0, p);
        return p;
    }

    public Rectangle2D getBounds() {
        android.graphics.RectF r = new android.graphics.RectF();
        android.graphics.Path p = path();
        p.computeBounds(r, true);
        if (r.isEmpty()) {
            return new Rectangle2D.Float(0, 0, getAdvance(), 0);
        }
        return new Rectangle2D.Float(r.left, r.top, r.width(), r.height());
    }

    public awt.Rectangle getPixelBounds(FontRenderContext frc, float x, float y) {
        Rectangle2D b = getBounds();
        return new Rectangle2D.Double(b.getX() + x, b.getY() + y, b.getWidth(), b.getHeight()).getBounds();
    }

    public Shape getOutline(AffineTransform tx) {
        android.graphics.Path p = path();
        if (tx != null) {
            p.transform(tx.toMatrix());
        }
        return Shapes.fromPath(p);
    }

    public void draw(Graphics2D g2, float x, float y) {
        Font old = g2.getFont();
        g2.setFont(font);
        g2.drawString(text, x, y);
        g2.setFont(old);
    }

    @Override
    public String toString() {
        return "TextLayout[" + text + "]";
    }
}
