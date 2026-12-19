package view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/**
 * Comic words at the start of a line, in a color with a thick ink edge, such as I'M A GUEST on the welcome cards or
 * a player's name on the player card.
 */
public final class ComicLabel extends View {

    private String text;
    private int fill;
    private final float textDp;
    private boolean centered;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    /**
     * @param context the app
     * @param text    the words
     * @param textDp  their size
     * @param fill    the color of the letters
     */
    public ComicLabel(Context context, String text, float textDp, int fill) {
        super(context);
        this.text = text;
        this.textDp = textDp;
        this.fill = fill;
        setContentDescription(text);
    }

    /**
     * @param words the words from now on
     * @param color the color of the letters from now on
     */
    public void set(String words, int color) {
        text = words;
        fill = color;
        setContentDescription(words);
        requestLayout();
        invalidate();
    }

    /** @return this label, its words in the middle */
    public ComicLabel centered() {
        centered = true;
        return this;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        paint.setTypeface(Ui.comic(text));
        paint.setTextSize(Ui.dp(textDp));
        int wanted = (int) paint.measureText(text) + Ui.dp(8);
        int width = MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED ? wanted
                : MeasureSpec.getMode(widthSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(widthSpec)
                : Math.min(wanted, MeasureSpec.getSize(widthSpec));
        setMeasuredDimension(width, (int) (Ui.dp(textDp) * 1.25f));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        paint.setTypeface(Ui.comic(text));
        paint.setTextSize(Ui.dp(textDp));
        Ui.fit(paint, text, getWidth() - Ui.dp(6), Ui.dp(9));
        Paint.FontMetrics fm = paint.getFontMetrics();
        float width = paint.measureText(text);
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        float x = centered ? (getWidth() - width) / 2 : rtl ? getWidth() - width - Ui.dp(3) : Ui.dp(3);
        float y = getHeight() / 2f - (fm.ascent + fm.descent) / 2;
        Ui.comicText(canvas, text, x, y, paint, fill, Ui.dp(2.2f), 0);
    }
}
