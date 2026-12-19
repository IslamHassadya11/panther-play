package view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import java.util.List;
import java.util.Locale;

import model.Player;

/**
 * The opening of a new match, as on the computer. First four claw scratches, one in each corner, each slashing toward
 * its own corner: the first is there after a quarter of a second, the next after half a second, then the third and the
 * fourth, so all four are there after one second. They stay one more second with PANTHER LUDO and GET READY! Then a
 * card for every player, two seconds each, with the background of the name cards of round 3: the player's color, deep
 * behind the panther and bright toward the words, with a soft band of light across it, and the panther statue of the
 * player's color glowing in that color; black bars above and below, as in a film. On the card PLAYER 1, the name,
 * the color and Person or CPU, and the castle. A tap skips it.
 */
public final class IntroView extends View {

    /** How long it takes until all four scratches are there, in milliseconds. */
    public static final int SCRATCHES_MILLIS = 1000;
    /** How long the four scratches and the title stay before the cards, in milliseconds. */
    public static final int TITLE_MILLIS = 1000;
    /** How long each player's card stays, in milliseconds. */
    public static final int CARD_MILLIS = 2000;

    /** The night blue of the picture: in the middle, at 60%, at the corners. */
    private static final int[] NIGHT = {0xFF3B1D7A, 0xFF1B1640, 0xFF0C0A22};
    /** The ink of the outlines and the hard shadows. */
    private static final int INK = 0xFF1B1640;

    /** The colors of the four scratches, in the order they appear: top left, top right, bottom right, bottom left. */
    private static final int[] SCRATCH_COLORS = {0xFF2EE66B, 0xFFFFD23F, 0xFFFF4D5E, 0xFF3D9BFF};
    /**
     * The three claw lines of each scratch, each from its end toward the middle of the screen to its end toward the
     * corner, in the 1600 × 900 picture.
     */
    private static final double[][][] SCRATCH_LINES = {
            {{640, 60, 120, 250}, {700, 110, 150, 320}, {760, 160, 190, 390}},
            {{960, 60, 1480, 230}, {900, 110, 1450, 300}, {850, 160, 1410, 370}},
            {{960, 850, 1470, 650}, {900, 800, 1430, 580}, {840, 750, 1380, 510}},
            {{650, 850, 140, 660}, {710, 800, 180, 590}, {770, 750, 230, 520}},
    };

    /** The shape of each statue picture, made once, for its glow. */
    private static final java.util.Map<Bitmap, Bitmap> SHAPES = new java.util.WeakHashMap<>();

    private final List<Player> players;
    private final Runnable done;
    private final long start = System.currentTimeMillis();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private boolean finished;

    /**
     * @param context the app
     * @param players the players of the match, in turn order
     * @param done    told when it is over or skipped
     */
    public IntroView(Context context, List<Player> players, Runnable done) {
        super(context);
        this.players = players;
        this.done = done;
        setClickable(true);
        setOnClickListener(v -> finish());
        setContentDescription(Texts.get("app.title") + ". " + Texts.get("intro.ready"));
    }

    /** @return how long it lasts in all, in milliseconds */
    private long millis() {
        return SCRATCHES_MILLIS + TITLE_MILLIS + (long) CARD_MILLIS * players.size();
    }

    private void finish() {
        if (!finished) {
            finished = true;
            post(done);
        }
    }

    private static double clamp(double t) {
        return Math.max(0, Math.min(1, t));
    }

    private static double ease(double t) {
        return 1 - Math.pow(1 - clamp(t), 3);
    }

    private static boolean rightToLeft() {
        return Texts.language().isRightToLeft();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        double elapsed = System.currentTimeMillis() - start;
        if (elapsed >= millis() || finished) {
            finish();
            return;
        }
        int w = getWidth();
        int h = getHeight();
        // The night blue of the picture behind everything; it fades out in the last quarter of a second.
        int layer = canvas.saveLayerAlpha(0, 0, w, h, (int) Math.round(clamp((millis() - elapsed) / 250.0) * 255));
        float mx = w / 2f;
        float my = h * 0.45f;
        float reach = (float) Math.hypot(Math.max(mx, w - mx), Math.max(my, h - my));
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(mx, my, Math.max(1, reach), NIGHT, new float[]{0f, 0.6f, 1f},
                Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        // Laid out as in the 1600 × 900 picture: the scratches reach into the corners of the screen, the title and the
        // cards are fitted in its middle (on a phone held upright the card takes the whole width).
        float fit = w >= h ? Math.min(w / 1600f, h / 900f) : Math.min(w / 1060f, h / 900f);
        if (elapsed < SCRATCHES_MILLIS + TITLE_MILLIS) {
            paintScratches(canvas, elapsed, w, h, fit);
        } else {
            double cards = elapsed - SCRATCHES_MILLIS - TITLE_MILLIS;
            int index = Math.min((int) (cards / CARD_MILLIS), players.size() - 1);
            double within = (cards - index * (double) CARD_MILLIS) / CARD_MILLIS;
            // The black bars along the top and the bottom, as in a film; they slide in when the first card comes.
            float bar = (float) (h * 0.11 * ease(cards / 250.0));
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF000000);
            canvas.drawRect(0, 0, w, bar, paint);
            canvas.drawRect(0, h - bar, w, h, paint);
            canvas.save();
            canvas.translate(w / 2f - 800 * fit, h / 2f - 450 * fit);
            canvas.scale(fit, fit);
            paintCard(canvas, players.get(index), index + 1, within);
            canvas.restore();
        }
        canvas.restoreToCount(layer);
        postInvalidateOnAnimation();
    }

    // ------------------------------------------------------------------ the four scratches

    private void paintScratches(Canvas canvas, double elapsed, int w, int h, float fit) {
        int slot = SCRATCHES_MILLIS / SCRATCH_LINES.length;
        float sx = w / 1600f;
        float sy = h / 900f;
        float thick = Math.min(sx, sy) * (w >= h ? 1 : 1.5f);
        for (int i = 0; i < SCRATCH_LINES.length; i++) {
            for (int line = 0; line < SCRATCH_LINES[i].length; line++) {
                // The three lines of a scratch slash one right after the other within its quarter of a second.
                double drawn = ease((elapsed - i * slot - line * 30) / (slot - 60.0));
                if (drawn > 0) {
                    double[] l = SCRATCH_LINES[i][line];
                    float x0 = (float) (l[0] * sx);
                    float y0 = (float) (l[1] * sy);
                    float x1 = (float) (x0 + (l[2] * sx - x0) * drawn);
                    float y1 = (float) (y0 + (l[3] * sy - y0) * drawn);
                    paintClawLine(canvas, x0, y0, x1, y1, SCRATCH_COLORS[i], thick);
                }
            }
        }
        double title = clamp((elapsed - SCRATCHES_MILLIS) / 200.0);
        if (title <= 0) {
            return;
        }
        int words = canvas.saveLayerAlpha(0, 0, w, h, (int) Math.round(title * 255));
        canvas.translate(w / 2f - 800 * fit, h / 2f - 450 * fit);
        canvas.scale(fit, fit);
        // A small pop as it comes.
        float pop = (float) (0.85 + 0.15 * ease(title));
        canvas.scale(pop, pop, 800, 450);
        String name = Texts.get("app.title").toUpperCase(Locale.ROOT);
        comicLine(canvas, name, 150, 800, 465, 3, 5, true, 0xFFFFFFFF);
        String ready = Texts.get("intro.ready").toUpperCase(Locale.ROOT);
        comicLine(canvas, ready, 46, 800, 540, 3, 5, true, 0xFFFFD23F);
        canvas.restoreToCount(words);
    }

    /**
     * One claw line: a glowing stripe of the scratch's color that is thick in the middle and sharp at both ends,
     * slightly bent, with the dark cut along it.
     */
    private void paintClawLine(Canvas canvas, float x0, float y0, float x1, float y1, int color, float size) {
        Path stripe = clawShape(x0, y0, x1, y1, 44 * size, 0);
        if (stripe == null) {
            return;
        }
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int ring = 4; ring >= 1; ring--) {
            paint.setColor(Ui.alpha(color, 0.10));
            paint.setStrokeWidth(ring * 7 * size);
            canvas.drawPath(stripe, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        canvas.drawPath(stripe, paint);
        paint.setColor(0xD90C0A22);
        canvas.drawPath(clawShape(x0, y0, x1, y1, 14 * size, -4 * size), paint);
    }

    /**
     * @param wide  how thick it is in the middle
     * @param shift how far the cut sits from the middle line
     * @return the outline of a claw line, or {@code null} while it is too short to see
     */
    private static Path clawShape(float x0, float y0, float x1, float y1, float wide, float shift) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = (float) Math.hypot(dx, dy);
        if (length < 2) {
            return null;
        }
        float nx = -dy / length;
        float ny = dx / length;
        float bend = length * 0.045f;
        int steps = 40;
        Path shape = new Path();
        for (int side = 1; side >= -1; side -= 2) {
            for (int k = 0; k <= steps; k++) {
                double t = side == 1 ? k / (double) steps : 1 - k / (double) steps;
                double along = Math.sin(Math.PI * t);
                double off = (bend + shift) * along + side * wide * Math.pow(along, 0.75) / 2;
                float px = (float) (x0 + dx * t + nx * off);
                float py = (float) (y0 + dy * t + ny * off);
                if (side == 1 && k == 0) {
                    shape.moveTo(px, py);
                } else {
                    shape.lineTo(px, py);
                }
            }
        }
        shape.close();
        return shape;
    }

    // ------------------------------------------------------------------ a player's card

    private void paintCard(Canvas canvas, Player player, int number, double within) {
        // The card slides in, waits, and slides out.
        double slide = within < 0.15 ? 1 - ease(within / 0.15) : within > 0.87 ? -ease((within - 0.87) / 0.13) : 0;
        boolean ltr = !rightToLeft();
        float x = (float) (300 + slide * 1500 * (ltr ? 1 : -1));
        float y = 110;
        float cw = 1000;
        float ch = 680;
        int color = Ui.solid(player.color().rgb());
        RectF card = new RectF(x, y, x + cw, y + ch);
        // The hard shadow, then the card.
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(INK);
        canvas.drawRoundRect(new RectF(x + 16, y + 16, x + cw + 16, y + ch + 16), 34, 34, paint);
        canvas.save();
        Path shape = new Path();
        shape.addRoundRect(card, 34, 34, Path.Direction.CW);
        canvas.clipPath(shape);
        paintBackground(canvas, color, x, y, cw, ch, ltr);
        paintStatue(canvas, color, ltr ? x + cw - 40 : x + 40, y + ch + 10, ltr);
        canvas.restore();
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(6);
        paint.setColor(INK);
        canvas.drawRoundRect(card, 34, 34, paint);
        float textX = ltr ? x + 46 : x + cw - 46;
        // PLAYER 1
        comicLine(canvas, Texts.get("setup.player", number).toUpperCase(Locale.ROOT), 44, textX, y + 30 + 44, 3, 5,
                false, 0xFFFFFFFF);
        // The name, big; a long name is made smaller to fit beside the statue.
        String name = player.name().toUpperCase(Locale.ROOT);
        paint.setTypeface(Ui.comic(name));
        paint.setTextSize(150);
        float room = cw - 46 - 480;
        float wide = paint.measureText(name);
        float size = wide > room ? 150 * room / wide : 150;
        float nameBase = y + 200 + 128;
        comicLine(canvas, name, size, textX, nameBase, 3, 5, false, 0xFFFFFFFF);
        // The pills: the color, and Person or CPU with its skill.
        float pillTop = nameBase + 22 + 26;
        String who = player.computer().map(skill -> Texts.get("setup.who.CPU") + " "
                + Texts.get("setup.skill." + skill.name())).orElse(Texts.get("setup.who.PERSON"));
        float next = pill(canvas, Texts.color(player.color()).toUpperCase(Locale.ROOT), textX,
                pillTop, ltr);
        pill(canvas, who.toUpperCase(Locale.ROOT), next + (ltr ? 12 : -12), pillTop, ltr);
        // The castle.
        String castle = Texts.get("intro.castle", Texts.get("seat." + player.seat().name())).toUpperCase(Locale.ROOT);
        comicLine(canvas, castle, 34, textX, pillTop + pillHeight() + 26 + 30, 2, 3, false, 0xFFFFFFFF);
    }

    /**
     * The background of the name cards of round 3: the player's color, deep on the panther's side and bright on the
     * side of the words, a soft band of light across it, a little darker along the top and the bottom, and the glow of
     * the player's color behind the panther.
     */
    private void paintBackground(Canvas canvas, int color, float x, float y, float cw, float ch, boolean ltr) {
        int deep = Ui.mix(color, 0xFF000000, 0.74);
        int bright = Ui.mix(color, 0xFFFFFFFF, 0.06);
        float near = ltr ? x + cw : x;
        float far = ltr ? x : x + cw;
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(near, 0, far, 0, new int[]{deep, Ui.mix(color, 0xFF000000, 0.42), bright},
                new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(x, y, x + cw, y + ch, paint);
        // The soft band of light, rising across the card.
        canvas.save();
        canvas.rotate(ltr ? -11 : 11, x + cw / 2, y + ch / 2);
        float middle = y + ch * 0.55f;
        float half = ch * 0.17f;
        paint.setShader(new LinearGradient(0, middle - half, 0, middle + half,
                new int[]{0x00FFFFFF, 0x26FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(x - cw, middle - half, x + cw * 2, middle + half, paint);
        canvas.restore();
        // A little darker along the top and the bottom.
        paint.setShader(new LinearGradient(0, y, 0, y + ch, new int[]{0x46000000, 0, 0, 0x50000000},
                new float[]{0f, 0.18f, 0.82f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(x, y, x + cw, y + ch, paint);
        // The glow of the player's color behind the panther.
        float gx = ltr ? x + cw - 40 - 215 : x + 40 + 215;
        float gy = y + ch * 0.55f;
        paint.setShader(new RadialGradient(gx, gy, 300, new int[]{Ui.alpha(color, 0.55), Ui.alpha(color, 0.22),
                Ui.alpha(color, 0)}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(x, y, x + cw, y + ch, paint);
        paint.setShader(null);
    }

    /**
     * The panther statue of the player's color, 600 tall, standing on the bottom of the card, glowing in its color all
     * around its shape.
     *
     * @param side   the edge of the statue away from the words
     * @param bottom where the base stands
     */
    private void paintStatue(Canvas canvas, int color, float side, float bottom, boolean ltr) {
        Bitmap statue = Ui.statue(color);
        if (statue == null) {
            return;
        }
        float tall = 600;
        float wide = tall * statue.getWidth() / statue.getHeight();
        float left = ltr ? side - wide : side;
        RectF where = new RectF(left, bottom - tall, left + wide, bottom);
        // The glow: the shape in a light tone of the color, blurred, a little larger than the statue.
        Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        glow.setColorFilter(new PorterDuffColorFilter(Ui.mix(color, 0xFFFFFFFF, 0.4), PorterDuff.Mode.SRC_IN));
        glow.setMaskFilter(new BlurMaskFilter(26, BlurMaskFilter.Blur.NORMAL));
        RectF larger = new RectF(where);
        larger.inset(-wide * 0.05f, -tall * 0.05f);
        Bitmap shape = SHAPES.computeIfAbsent(statue, Bitmap::extractAlpha);
        canvas.drawBitmap(shape, null, larger, glow);
        canvas.drawBitmap(shape, null, larger, glow);
        paint.setShader(null);
        canvas.drawBitmap(statue, null, where, paint);
    }

    /**
     * Writes a line of comic letters: in its color with an ink outline and a hard ink shadow.
     *
     * @param x        where the line starts (its end on a right-to-left screen), or its middle when centered
     * @param baseline the baseline
     */
    private void comicLine(Canvas canvas, String text, float size, float x, float baseline, float stroke,
                           float shadow, boolean centered, int fill) {
        paint.setShader(null);
        paint.setTypeface(Ui.comic(text));
        paint.setTextSize(size);
        float width = paint.measureText(text);
        float left = centered ? x - width / 2 : rightToLeft() ? x - width : x;
        paint.setStrokeJoin(Paint.Join.ROUND);
        for (int pass = 0; pass < 2; pass++) {
            float dx = pass == 0 ? shadow : 0;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke * 2);
            paint.setColor(INK);
            canvas.drawText(text, left + dx, baseline + dx, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(pass == 0 ? INK : fill);
            canvas.drawText(text, left + dx, baseline + dx, paint);
        }
    }

    /**
     * Draws a white pill with ink letters, an ink frame and a hard shadow under it.
     *
     * @return where the next pill starts
     */
    private float pill(Canvas canvas, String text, float x, float top, boolean ltr) {
        paint.setShader(null);
        paint.setTypeface(Ui.comic(text));
        paint.setTextSize(34);
        float w = paint.measureText(text) + 52;
        float h = pillHeight();
        float left = ltr ? x : x - w;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(INK);
        canvas.drawRoundRect(new RectF(left, top + 5, left + w, top + 5 + h), h / 2, h / 2, paint);
        RectF shape = new RectF(left, top, left + w, top + h);
        paint.setColor(0xFFFFFFFF);
        canvas.drawRoundRect(shape, h / 2, h / 2, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4);
        paint.setColor(INK);
        canvas.drawRoundRect(shape, h / 2, h / 2, paint);
        paint.setStyle(Paint.Style.FILL);
        Paint.FontMetrics fm = paint.getFontMetrics();
        canvas.drawText(text, left + 26, top + (h - fm.ascent - fm.descent) / 2, paint);
        return ltr ? left + w : left;
    }

    /** @return how tall a pill is */
    private float pillHeight() {
        paint.setTypeface(Ui.comic("A"));
        paint.setTextSize(34);
        Paint.FontMetrics fm = paint.getFontMetrics();
        return fm.descent - fm.ascent + 12;
    }
}
