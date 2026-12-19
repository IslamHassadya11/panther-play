package awt.font;

import awt.Font;

import java.text.AttributedCharacterIterator;
import java.text.BreakIterator;
import java.text.CharacterIterator;

/** Stands in for java.awt.font.LineBreakMeasurer on Android: breaks text into lines at word boundaries. */
public final class LineBreakMeasurer {
    private final String text;
    private final int begin;
    private final Font font;
    private final Boolean rtl;
    private final BreakIterator breaker;
    private int position;

    public LineBreakMeasurer(AttributedCharacterIterator text, FontRenderContext frc) {
        this(text, BreakIterator.getLineInstance(), frc);
    }

    public LineBreakMeasurer(AttributedCharacterIterator text, BreakIterator breakIter, FontRenderContext frc) {
        StringBuilder sb = new StringBuilder();
        for (char c = text.first(); c != CharacterIterator.DONE; c = text.next()) {
            sb.append(c);
        }
        this.begin = text.getBeginIndex();
        text.first();
        this.text = sb.toString();
        Object f = text.getAttribute(TextAttribute.FONT);
        this.font = f instanceof Font ff ? ff : new Font(text.getAttributes());
        Object r = text.getAttribute(TextAttribute.RUN_DIRECTION);
        this.rtl = r instanceof Boolean b ? b : null;
        this.breaker = breakIter;
        this.breaker.setText(this.text);
        this.position = begin;
    }

    public int nextOffset(float wrappingWidth) {
        return nextOffset(wrappingWidth, begin + text.length(), false);
    }

    public int nextOffset(float wrappingWidth, int offsetLimit, boolean requireNextWord) {
        int start = position - begin;
        int limit = Math.min(offsetLimit - begin, text.length());
        if (start >= limit) {
            return position;
        }
        android.graphics.Paint p = font.measuring();
        int fit = start + p.breakText(text, start, limit, true, wrappingWidth, null);
        if (fit >= limit) {
            return begin + limit;
        }
        int at = breaker.preceding(fit + 1);
        if (at <= start || at == BreakIterator.DONE) {
            if (requireNextWord) {
                return position;
            }
            at = Math.max(start + 1, fit);
        }
        return begin + at;
    }

    public TextLayout nextLayout(float wrappingWidth) {
        return nextLayout(wrappingWidth, begin + text.length(), false);
    }

    public TextLayout nextLayout(float wrappingWidth, int offsetLimit, boolean requireNextWord) {
        if (position >= begin + text.length()) {
            return null;
        }
        int end = nextOffset(wrappingWidth, offsetLimit, requireNextWord);
        if (end == position) {
            return null;
        }
        TextLayout layout = new TextLayout(text.substring(position - begin, end - begin), font, rtl);
        position = end;
        return layout;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int newPosition) {
        position = newPosition;
    }
}
