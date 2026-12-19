package view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import java.util.Random;

/**
 * The dice of the match: the white step die with its pips and, on Medium and Hard, the gold Boost or UltraBoost die
 * with its × number, each with its name under it. A roll tumbles them for a moment before they show the numbers.
 */
public final class DiceView extends View {

    private int step = 6;
    private int multiplier = 2;
    private boolean bonusDie;
    private String bonusName = "BOOST";
    private long rollingUntil;
    private final Random random = new Random();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Runnable rolled;

    /**
     * @param context the app
     */
    public DiceView(Context context) {
        super(context);
    }

    /**
     * @param shown {@code true} when the level has the second die
     * @param name  its name, such as BOOST or ULTRABOOST
     */
    public void setBonusDie(boolean shown, String name) {
        bonusDie = shown;
        bonusName = name;
        requestLayout();
        invalidate();
    }

    /**
     * Tumbles the dice, then shows the numbers.
     *
     * @param stepValue  the step die
     * @param multiplierValue the second die
     * @param millis     how long they tumble
     * @param done       told when they show the numbers
     */
    public void roll(int stepValue, int multiplierValue, int millis, Runnable done) {
        step = stepValue;
        multiplier = multiplierValue;
        rollingUntil = System.currentTimeMillis() + millis;
        rolled = done;
        invalidate();
    }

    /** @return {@code true} while the dice tumble */
    public boolean isRolling() {
        return System.currentTimeMillis() < rollingUntil;
    }

    /**
     * @param stepValue       the step die
     * @param multiplierValue the second die
     */
    public void show(int stepValue, int multiplierValue) {
        step = stepValue;
        multiplier = multiplierValue;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(Ui.dp(bonusDie ? 150 : 76), Ui.dp(84));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        boolean rolling = isRolling();
        int shownStep = rolling ? 1 + random.nextInt(6) : step;
        int shownMultiplier = rolling ? 1 + random.nextInt(3) : multiplier;
        float size = Ui.dp(58);
        float tilt = rolling ? (random.nextFloat() - 0.5f) * 30 : -8;
        drawDie(canvas, Ui.dp(8), Ui.dp(4), size, tilt, false, shownStep, 0);
        label(canvas, Texts.upper("dice.step"), Ui.dp(8) + size / 2);
        if (bonusDie) {
            float x = Ui.dp(82);
            drawDie(canvas, x, Ui.dp(4), size, rolling ? -tilt : 8, true, 0, shownMultiplier);
            label(canvas, bonusName, x + size / 2);
        }
        if (rolling) {
            postInvalidateDelayed(70);
        } else if (rolled != null) {
            Runnable done = rolled;
            rolled = null;
            post(done);
        }
    }

    private void label(Canvas canvas, String text, float cx) {
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Ui.comic(text));
        paint.setTextSize(Ui.dp(12));
        paint.setColor(Ui.text());
        canvas.drawText(text, cx - paint.measureText(text) / 2, getHeight() - Ui.dp(4), paint);
    }

    private void drawDie(Canvas canvas, float x, float y, float size, float tilt, boolean gold, int pips,
                         int times) {
        canvas.save();
        canvas.rotate(tilt, x + size / 2, y + size / 2);
        float depth = size * 0.16f;
        RectF face = new RectF(x, y + depth, x + size - depth, y + size);
        // The top and the side of the cube.
        Path top = new Path();
        top.moveTo(face.left + depth * 0.3f, face.top);
        top.lineTo(face.left + depth, y);
        top.lineTo(face.right + depth, y);
        top.lineTo(face.right, face.top);
        top.close();
        Path side = new Path();
        side.moveTo(face.right, face.top);
        side.lineTo(face.right + depth, y);
        side.lineTo(face.right + depth, face.bottom - depth);
        side.lineTo(face.right, face.bottom);
        side.close();
        int base = gold ? 0xFFFFF1C7 : 0xFFFFFFFF;
        int shade = gold ? 0xFFF2C46B : 0xFFD9D4EA;
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(shade);
        canvas.drawPath(side, paint);
        paint.setColor(Ui.mix(base, shade, 0.4));
        canvas.drawPath(top, paint);
        paint.setShader(new LinearGradient(0, face.top, 0, face.bottom, base, Ui.mix(base, shade, 0.5),
                Shader.TileMode.CLAMP));
        canvas.drawRoundRect(face, size * 0.12f, size * 0.12f, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(2));
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(gold ? 0xFFB7791F : 0xFF3F9D5C);
        canvas.drawRoundRect(face, size * 0.12f, size * 0.12f, paint);
        canvas.drawPath(top, paint);
        canvas.drawPath(side, paint);
        paint.setStyle(Paint.Style.FILL);
        if (gold) {
            String text = "X" + times;
            paint.setTypeface(Ui.comic(text));
            paint.setTextSize(face.height() * 0.5f);
            paint.setColor(0xFFB7791F);
            Paint.FontMetrics fm = paint.getFontMetrics();
            canvas.drawText(text, face.centerX() - paint.measureText(text) / 2,
                    face.centerY() - (fm.ascent + fm.descent) / 2, paint);
        } else {
            paint.setColor(0xFF3F9D5C);
            float r = face.width() * 0.085f;
            float l = face.left + face.width() * 0.25f;
            float m = face.centerX();
            float rr = face.right - face.width() * 0.25f;
            float t = face.top + face.height() * 0.25f;
            float c = face.centerY();
            float b = face.bottom - face.height() * 0.25f;
            float[][] spots;
            switch (pips) {
                case 1:
                    spots = new float[][]{{m, c}};
                    break;
                case 2:
                    spots = new float[][]{{l, t}, {rr, b}};
                    break;
                case 3:
                    spots = new float[][]{{l, t}, {m, c}, {rr, b}};
                    break;
                case 4:
                    spots = new float[][]{{l, t}, {rr, t}, {l, b}, {rr, b}};
                    break;
                case 5:
                    spots = new float[][]{{l, t}, {rr, t}, {m, c}, {l, b}, {rr, b}};
                    break;
                default:
                    spots = new float[][]{{l, t}, {rr, t}, {l, c}, {rr, c}, {l, b}, {rr, b}};
                    break;
            }
            for (float[] s : spots) {
                canvas.drawCircle(s[0], s[1], r, paint);
            }
        }
        canvas.restore();
    }
}
