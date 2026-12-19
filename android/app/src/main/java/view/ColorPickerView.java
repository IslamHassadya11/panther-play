package view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ComposeShader;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import java.util.Locale;
import java.util.function.IntConsumer;

/**
 * PICK ANY COLOR in the look of the game, as on the computer, for a custom player color: a field of every shade of the
 * chosen color, the rainbow bar with the neon knob, and the panther in the chosen color with its color code. A touch on
 * the field or the bar changes the color.
 */
public final class ColorPickerView extends View {

    private final float[] hsv = new float[3];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private IntConsumer onChange = color -> {
    };
    /** Which part a finger is moving: 1 the field, 2 the bar, 0 none. */
    private int dragging;

    /**
     * @param context the app
     * @param start   the color to start from
     */
    public ColorPickerView(Context context, int start) {
        super(context);
        Color.colorToHSV(start, hsv);
        setContentDescription(Texts.get("color.pickAny"));
    }

    /** @param listener told the new color whenever it changes */
    public void setOnChange(IntConsumer listener) {
        onChange = listener;
    }

    /** @return the chosen color */
    public int color() {
        return Color.HSVToColor(hsv);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(width, Math.round(width * 0.78f));
    }

    private RectF field() {
        float w = getWidth();
        return new RectF(Ui.dp(4), Ui.dp(4), w * 0.64f, getHeight() - Ui.dp(52));
    }

    private RectF bar() {
        return new RectF(Ui.dp(4), getHeight() - Ui.dp(38), getWidth() - Ui.dp(4), getHeight() - Ui.dp(10));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        RectF field = field();
        RectF bar = bar();
        float round = Ui.dp(12);
        // Every shade of the chosen color: white to the color across, dark toward the bottom.
        int pure = Color.HSVToColor(new float[]{hsv[0], 1, 1});
        Shader across = new LinearGradient(field.left, 0, field.right, 0, 0xFFFFFFFF, pure, Shader.TileMode.CLAMP);
        Shader down = new LinearGradient(0, field.top, 0, field.bottom, 0x00000000, 0xFF000000, Shader.TileMode.CLAMP);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new ComposeShader(across, down, PorterDuff.Mode.SRC_OVER));
        canvas.drawRoundRect(field, round, round, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(2.5f));
        paint.setColor(Ui.ink());
        canvas.drawRoundRect(field, round, round, paint);
        // The ring where the shade is chosen.
        float rx = field.left + hsv[1] * field.width();
        float ry = field.top + (1 - hsv[2]) * field.height();
        paint.setStrokeWidth(Ui.dp(3));
        paint.setColor(0xFFFFFFFF);
        canvas.drawCircle(rx, ry, Ui.dp(9), paint);
        paint.setStrokeWidth(Ui.dp(1.5f));
        paint.setColor(Ui.INK);
        canvas.drawCircle(rx, ry, Ui.dp(11), paint);
        // The rainbow bar with the neon knob.
        int[] rainbow = new int[7];
        for (int i = 0; i < rainbow.length; i++) {
            rainbow[i] = Color.HSVToColor(new float[]{i * 60f % 360, 1, 1});
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(bar.left, 0, bar.right, 0, rainbow, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(bar, bar.height() / 2, bar.height() / 2, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(2.5f));
        paint.setColor(Ui.ink());
        canvas.drawRoundRect(bar, bar.height() / 2, bar.height() / 2, paint);
        float kx = bar.left + hsv[0] / 360f * bar.width();
        float ky = bar.centerY();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.alpha(Ui.PINK, 0.35));
        canvas.drawCircle(kx, ky, Ui.dp(16), paint);
        paint.setColor(0xFFFFFFFF);
        canvas.drawCircle(kx, ky, Ui.dp(11), paint);
        paint.setColor(pure);
        canvas.drawCircle(kx, ky, Ui.dp(7), paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(2.5f));
        paint.setColor(Ui.PINK);
        canvas.drawCircle(kx, ky, Ui.dp(11), paint);
        // The panther in the chosen color, with its color code.
        int chosen = color();
        float px = (field.right + getWidth()) / 2f;
        float size = Math.min(getWidth() - field.right - Ui.dp(12), field.height() * 0.72f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.alpha(chosen, 0.25));
        canvas.drawCircle(px, field.top + size / 2, size / 2, paint);
        Bitmap avatar = Ui.avatar(chosen);
        if (avatar != null) {
            canvas.drawBitmap(avatar, null, new RectF(px - size / 2, field.top, px + size / 2, field.top + size),
                    paint);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(4));
        paint.setColor(chosen);
        canvas.drawCircle(px, field.top + size / 2, size / 2, paint);
        String code = String.format(Locale.ROOT, "#%06X", chosen & 0xFFFFFF);
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Ui.comic(code));
        paint.setTextSize(Ui.dp(16));
        float tw = paint.measureText(code) + Ui.dp(20);
        RectF pill = new RectF(px - tw / 2, field.top + size + Ui.dp(10), px + tw / 2,
                field.top + size + Ui.dp(38));
        paint.setColor(chosen);
        canvas.drawRoundRect(pill, pill.height() / 2, pill.height() / 2, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(2));
        paint.setColor(Ui.INK);
        canvas.drawRoundRect(pill, pill.height() / 2, pill.height() / 2, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.isLight(chosen) ? Ui.INK : 0xFFFFFFFF);
        Paint.FontMetrics fm = paint.getFontMetrics();
        canvas.drawText(code, px - (tw - Ui.dp(20)) / 2, pill.centerY() - (fm.ascent + fm.descent) / 2, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            RectF field = field();
            RectF bar = bar();
            bar.inset(0, -Ui.dp(10));
            dragging = field.contains(x, y) ? 1 : bar.contains(x, y) ? 2 : 0;
            if (dragging != 0) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
        }
        if (dragging == 1) {
            RectF field = field();
            hsv[1] = Math.max(0, Math.min(1, (x - field.left) / field.width()));
            hsv[2] = 1 - Math.max(0, Math.min(1, (y - field.top) / field.height()));
        } else if (dragging == 2) {
            RectF bar = bar();
            hsv[0] = Math.max(0, Math.min(359.9f, (x - bar.left) / bar.width() * 360));
        }
        if (dragging != 0) {
            invalidate();
            onChange.accept(color());
        }
        if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
            dragging = 0;
        }
        return true;
    }
}
