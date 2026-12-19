package view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import java.util.Random;

/**
 * The big moments of a match, as in the computer game, shown for about a second and a half over the whole screen:
 * PANTHER HOME! (after the claw scratches in the player's color), THREE SIXES! and FIRST BLOOD! in the player's
 * color with the panther picture of the moment, and EATEN! and OUT! in grey with the cracked panther.
 */
public final class MomentView extends View {

    /** How long a moment stays, in milliseconds. */
    public static final int MILLIS = 1600;
    /** How long the claw scratches stay before PANTHER HOME!, in milliseconds. */
    public static final int CLAW_MILLIS = 500;

    /** The kinds of big moments. */
    public enum Kind {
        HOME("home", true), THREE_SIXES("sixes", false), FIRST_BLOOD("blood", false), EATEN(null, false),
        OUT(null, false);

        private final String picture;
        private final boolean claw;

        Kind(String picture, boolean claw) {
            this.picture = picture;
            this.claw = claw;
        }

        /** @return how long the moment stays in all, with the claw scratches before it */
        public int millis() {
            return claw ? CLAW_MILLIS + MILLIS : MILLIS;
        }
    }

    private final Kind kind;
    private final String title;
    private final String line;
    private final int color;
    private final long start = System.currentTimeMillis();
    private final Runnable done;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private boolean finished;

    /**
     * @param context the app
     * @param kind    which moment
     * @param title   its big comic words
     * @param line    the sentence under them
     * @param color   the color of the player it belongs to
     * @param done    told when it is over
     */
    public MomentView(Context context, Kind kind, String title, String line, int color, Runnable done) {
        super(context);
        this.kind = kind;
        this.title = title;
        this.line = line;
        this.color = color;
        this.done = done;
        setContentDescription(title + ". " + line);
    }

    private static double easeOut(double t) {
        double c = Math.max(0, Math.min(1, t));
        return 1 - Math.pow(1 - c, 3);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        double elapsed = System.currentTimeMillis() - start;
        if (elapsed >= kind.millis()) {
            if (!finished) {
                finished = true;
                post(done);
            }
            return;
        }
        int w = getWidth();
        int h = getHeight();
        double claw = kind.claw ? CLAW_MILLIS : 0;
        double t = Math.max(0, Math.min(1, (elapsed - claw) / MILLIS));
        float strength = (float) (Math.min(1, t / 0.1) * Math.min(1, (1 - t) / 0.14));
        if (claw > 0 && elapsed < claw + MILLIS * 0.1) {
            paintClaw(canvas, elapsed, w, h);
        }
        if (strength > 0) {
            int layer = canvas.saveLayerAlpha(0, 0, w, h, Math.round(strength * 255));
            if (kind.picture == null) {
                paintGrey(canvas, t, w, h);
            } else {
                paintColored(canvas, t, w, h);
            }
            canvas.restoreToCount(layer);
        }
        postInvalidateOnAnimation();
    }

    // ------------------------------------------------------------------ the claw before PANTHER HOME!

    private static final double[][] CLAWS = {
            {330, 130, 800, 330, 1180, 760},
            {470, 90, 940, 300, 1330, 700},
            {200, 200, 650, 380, 1030, 820}};

    private void paintClaw(Canvas canvas, double elapsed, int w, int h) {
        int layer = canvas.saveLayerAlpha(0, 0, w, h, (int) Math.round(Math.min(1, elapsed / 80) * 255));
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(115, 0, 0, 0));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setColor(Ui.alpha(color, 0.18));
        canvas.drawRect(0, 0, w, h, paint);
        // The scratches are laid across the screen as on a screen 1600 wide and 900 high, turned for an upright phone.
        boolean upright = h > w;
        float sx = (upright ? h : w) / 1600f;
        float sy = (upright ? w : h) / 900f;
        if (upright) {
            canvas.save();
            canvas.translate(w, 0);
            canvas.rotate(90);
        }
        int light = Ui.mix(color, 0xFFFFFFFF, 0.25);
        for (int i = 0; i < CLAWS.length; i++) {
            double drawn = easeOut((elapsed - i * 50) / 150);
            if (drawn <= 0) {
                continue;
            }
            double[] c = CLAWS[i];
            double[] curve = {c[0] * sx, c[1] * sy, c[2] * sx, c[3] * sy, c[4] * sx, c[5] * sy};
            Path scratch = scratch(curve, 70 * sx, drawn);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeCap(Paint.Cap.ROUND);
            for (int ring = 3; ring >= 1; ring--) {
                paint.setColor(Ui.alpha(light, 0.1 + 0.06 * (3 - ring)));
                paint.setStrokeWidth(ring * 9 * sx);
                canvas.drawPath(scratch, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            canvas.drawPath(scratch, paint);
            paint.setColor(Color.argb(215, 12, 10, 34));
            canvas.drawPath(scratch(curve, 22 * sx, drawn), paint);
        }
        if (upright) {
            canvas.restore();
        }
        canvas.restoreToCount(layer);
    }

    private static Path scratch(double[] curve, double wide, double drawn) {
        int steps = 40;
        float[][] left = new float[steps + 1][];
        float[][] right = new float[steps + 1][];
        for (int i = 0; i <= steps; i++) {
            double t = drawn * i / steps;
            double[] p = onCurve(curve, t);
            double[] before = onCurve(curve, Math.max(0, t - 0.01));
            double[] after = onCurve(curve, Math.min(1, t + 0.01));
            double dx = after[0] - before[0];
            double dy = after[1] - before[1];
            double length = Math.max(1e-9, Math.hypot(dx, dy));
            double half = wide * Math.pow(Math.sin(Math.PI * t), 0.7) * (1 + 0.12 * Math.sin(t * 37)) / 2;
            left[i] = new float[]{(float) (p[0] - dy / length * half), (float) (p[1] + dx / length * half)};
            right[i] = new float[]{(float) (p[0] + dy / length * half), (float) (p[1] - dx / length * half)};
        }
        Path path = new Path();
        path.moveTo(left[0][0], left[0][1]);
        for (int i = 1; i <= steps; i++) {
            path.lineTo(left[i][0], left[i][1]);
        }
        for (int i = steps; i >= 0; i--) {
            path.lineTo(right[i][0], right[i][1]);
        }
        path.close();
        return path;
    }

    private static double[] onCurve(double[] curve, double t) {
        double a = (1 - t) * (1 - t);
        double b = 2 * (1 - t) * t;
        double c = t * t;
        return new double[]{a * curve[0] + b * curve[2] + c * curve[4], a * curve[1] + b * curve[3] + c * curve[5]};
    }

    // ------------------------------------------------------------------ the moments in the player's color

    /** The four colors the pictures of the moments were painted in, by their place on the color wheel. */
    private static final String[] PICTURE_COLORS = {"red", "yellow", "green", "blue"};
    private static final float[] PICTURE_HUES = {346, 40, 133, 212};

    private Bitmap picture() {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        int best = 3;
        if (hsv[1] > 0.2f) {
            float nearest = 999;
            for (int i = 0; i < PICTURE_HUES.length; i++) {
                float d = Math.abs(hsv[0] - PICTURE_HUES[i]);
                d = Math.min(d, 360 - d);
                if (d < nearest) {
                    nearest = d;
                    best = i;
                }
            }
        }
        return Ui.image("images/moments/" + kind.picture + "_" + PICTURE_COLORS[best] + ".png");
    }

    private void paintColored(Canvas canvas, double t, int w, int h) {
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.mix(color, 0xFF000000, 0.26));
        canvas.drawRect(0, 0, w, h, paint);
        Path stripe = new Path();
        stripe.moveTo(0, h * 0.40f);
        stripe.lineTo(w, h * 0.28f);
        stripe.lineTo(w, h * 0.62f);
        stripe.lineTo(0, h * 0.74f);
        stripe.close();
        paint.setColor(Ui.mix(color, 0xFF000000, 0.5));
        canvas.drawPath(stripe, paint);
        boolean upright = h > w;
        boolean ltr = !Texts.language().isRightToLeft();
        float size = (float) (upright ? Math.min(w * 0.62, h * 0.34) : Math.min(h * 0.5, w * 0.3));
        float restX = upright ? w / 2f : (ltr ? w * 0.2f : w * 0.8f);
        float restY = upright ? h * 0.38f : h / 2f;
        float fromX = ltr ? -size : w + size;
        float x = (float) (fromX + (restX - fromX) * easeOut(t / 0.3));
        Bitmap art = picture();
        if (art != null) {
            paint.setAlpha(255);
            canvas.drawBitmap(art, null, new RectF(x - size / 2, restY - size / 2, x + size / 2, restY + size / 2),
                    paint);
        }
        paint.setTypeface(Ui.comic(title));
        paint.setTextSize(upright ? w * 0.15f : h * 0.11f);
        float room = upright ? w * 0.9f : w * 0.56f;
        Ui.fit(paint, title, room, 10);
        float titleWidth = paint.measureText(title);
        float titleX = upright ? (w - titleWidth) / 2
                : ltr ? restX + size / 2 + w * 0.03f : restX - size / 2 - w * 0.03f - titleWidth;
        float target = upright ? restY + size / 2 + paint.getTextSize() * 1.1f : h * 0.5f;
        double drop = easeOut((t - 0.14) / 0.26);
        float titleY = (float) (-paint.getTextSize() + (target + paint.getTextSize()) * drop);
        paint.setColor(Ui.mix(color, 0xFF000000, 0.15));
        canvas.drawText(title, titleX + 4, titleY + 5, paint);
        paint.setColor(Ui.mix(color, 0xFFFFFFFF, 0.45));
        canvas.drawText(title, titleX, titleY, paint);
        if (t > 0.36) {
            paint.setTypeface(Ui.body(true));
            paint.setTextSize(Math.max(Ui.dp(15), (upright ? w : h) * 0.035f));
            Ui.fit(paint, line, w * 0.9f, 8);
            float lineX = upright ? (w - paint.measureText(line)) / 2
                    : ltr ? titleX : titleX + titleWidth - paint.measureText(line);
            paint.setColor(0xFFFFFFFF);
            canvas.drawText(line, lineX, titleY + paint.getTextSize() * 1.6f, paint);
        }
    }

    // ------------------------------------------------------------------ the grey moments

    private void paintGrey(Canvas canvas, double t, int w, int h) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(Color.argb(226, 26, 26, 32));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(new RadialGradient(w / 2f, h * 0.45f, Math.max(w, h) * 0.7f,
                new int[]{0x00000000, 0x96000000}, new float[]{0.3f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        float size = (float) Math.min(h * 0.34, w * 0.5);
        float cx = w / 2f;
        float cy = h * 0.38f;
        Random shake = new Random((long) (t * 40));
        if (t > 0.18 && t < 0.42) {
            cx += (shake.nextFloat() - 0.5f) * 5;
            cy += (shake.nextFloat() - 0.5f) * 5;
        }
        Bitmap face = Ui.avatar(color);
        if (face != null) {
            Paint grey = new Paint(paint);
            android.graphics.ColorMatrix matrix = new android.graphics.ColorMatrix();
            matrix.setSaturation(0);
            grey.setColorFilter(new android.graphics.ColorMatrixColorFilter(matrix));
            canvas.drawBitmap(face, null, new RectF(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2),
                    grey);
        }
        double open = easeOut((t - 0.16) / 0.3);
        if (open > 0) {
            Random lines = new Random(7);
            Path crack = new Path();
            float top = cy - size * 0.5f;
            crack.moveTo(cx + size * 0.06f, top);
            for (int part = 1; part <= 7; part++) {
                float y = (float) (top + size * open * part / 7);
                float x = cx + (part % 2 == 0 ? 1 : -1) * size * (0.05f + lines.nextFloat() * 0.06f);
                crack.lineTo(x, y);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(Math.max(5, size * 0.04f));
            paint.setColor(Color.rgb(14, 14, 18));
            canvas.drawPath(crack, paint);
            paint.setStrokeWidth(Math.max(2.5f, size * 0.016f));
            paint.setColor(Color.rgb(245, 245, 250));
            canvas.drawPath(crack, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        paint.setTypeface(Ui.comic(title));
        paint.setTextSize(Math.min(h * 0.15f, w * 0.2f));
        Ui.fit(paint, title, w * 0.8f, 10);
        double land = easeOut((t - 0.1) / 0.22);
        float scale = (float) (1.6 - 0.6 * land);
        canvas.save();
        canvas.translate(w / 2f, h * 0.68f);
        canvas.rotate(-4);
        canvas.scale(scale, scale);
        float titleX = -paint.measureText(title) / 2;
        paint.setColor(Color.rgb(20, 12, 40));
        canvas.drawText(title, titleX + 5, 6, paint);
        paint.setColor(0xFFFF3D6E);
        canvas.drawText(title, titleX, 0, paint);
        canvas.restore();
        if (t > 0.3) {
            paint.setTypeface(Ui.body(true));
            paint.setTextSize(Math.max(Ui.dp(14), h * 0.022f));
            Ui.fit(paint, line, w * 0.86f, 8);
            float tagWidth = paint.measureText(line) + Ui.dp(28);
            RectF tag = new RectF(w / 2f - tagWidth / 2, h * 0.76f, w / 2f + tagWidth / 2,
                    h * 0.76f + paint.getTextSize() * 1.9f);
            paint.setColor(0xFFFFFFFF);
            canvas.drawRoundRect(tag, Ui.dp(12), Ui.dp(12), paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(2.4f));
            paint.setColor(Ui.INK);
            canvas.drawRoundRect(tag, Ui.dp(12), Ui.dp(12), paint);
            paint.setStyle(Paint.Style.FILL);
            Paint.FontMetrics fm = paint.getFontMetrics();
            canvas.drawText(line, w / 2f - paint.measureText(line) / 2, tag.centerY() - (fm.ascent + fm.descent) / 2,
                    paint);
        }
    }
}
