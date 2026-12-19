package view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * The look of the app, as in the approved phone mock-ups: the brand colors, the comic fonts, the soft lilac
 * background, and the comic shapes (a white card or a colored key with a thick ink line, standing on its ink shadow).
 * Light and dark look as in the computer game. This class only draws; it knows nothing of the game.
 */
public final class Ui {

    public static final int INK = 0xFF1B1640;
    public static final int PINK = 0xFFFF4FB8;
    public static final int DEEP_PINK = 0xFFE83E8C;
    public static final int PURPLE = 0xFF8B5CF6;
    public static final int DEEP_PURPLE = 0xFF7B3FE4;
    public static final int LIGHT_PURPLE = 0xFF9B6BFF;
    public static final int CYAN = 0xFF2CE5FF;
    public static final int BLUE = 0xFF2E9BFF;
    public static final int SKY = 0xFF0EA5E9;
    public static final int GOLD = 0xFFFFD23F;
    public static final int ORANGE = 0xFFFF8A2B;
    public static final int RED = 0xFFFF4D6D;
    public static final int GREEN = 0xFF22C55E;
    public static final int MINT = 0xFF8EE3A8;
    public static final int LILAC = 0xFFE6DDF7;

    private static float density = 3f;
    private static boolean dark;
    private static Context context;
    private static final Map<String, Typeface> FONTS = new HashMap<>();
    private static final Map<String, Bitmap> IMAGES = new HashMap<>();

    private Ui() {
    }

    /**
     * Gets the screen's density and the app's files; called once when the app starts.
     *
     * @param app the app
     */
    public static void init(Context app) {
        context = app.getApplicationContext();
        density = app.getResources().getDisplayMetrics().density;
    }

    /** @param on {@code true} for the dark look */
    public static void setDark(boolean on) {
        dark = on;
    }

    /** @return {@code true} in the dark look */
    public static boolean isDark() {
        return dark;
    }

    /**
     * @param value a length in dp
     * @return the length in pixels of this screen
     */
    public static int dp(float value) {
        return Math.round(value * density);
    }

    /** @return the length of 1 dp in pixels */
    public static float px() {
        return density;
    }

    // ------------------------------------------------------------------ colors of the look

    /** @return the color of the words */
    public static int text() {
        return dark ? 0xFFF2F2F8 : 0xFF1A1530;
    }

    /** @return the color of quieter words */
    public static int muted() {
        return dark ? 0xFFB4B4CC : 0xFF4B4565;
    }

    /** @return the fill of a card */
    public static int card() {
        return dark ? 0xFF1E1A3A : Color.WHITE;
    }

    /** @return the ink of the lines and shadows */
    public static int ink() {
        return dark ? 0xFF07051A : INK;
    }

    /** @return the fill of a field or a quiet area */
    public static int field() {
        return dark ? 0xFF2A2550 : 0xFFF4F2FA;
    }

    /**
     * @param a     one color
     * @param b     the other color
     * @param share how much of the other, from 0 to 1
     * @return the two mixed
     */
    public static int mix(int a, int b, double share) {
        double s = Math.max(0, Math.min(1, share));
        int r = (int) Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * s);
        int g = (int) Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * s);
        int bl = (int) Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * s);
        int al = (int) Math.round(Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * s);
        return Color.argb(al, r, g, bl);
    }

    /**
     * @param color   a color
     * @param opacity from 0 (clear) to 1 (solid)
     * @return the color with that opacity
     */
    public static int alpha(int color, double opacity) {
        return (color & 0x00FFFFFF) | ((int) Math.round(Math.max(0, Math.min(1, opacity)) * 255) << 24);
    }

    /**
     * @param rgb a color of the game, as 0xRRGGBB
     * @return the color, solid
     */
    public static int solid(int rgb) {
        return 0xFF000000 | rgb;
    }

    /**
     * @param color a color
     * @return {@code true} if dark words read better on it than white ones
     */
    public static boolean isLight(int color) {
        return Color.red(color) * 0.299 + Color.green(color) * 0.587 + Color.blue(color) * 0.114 > 160;
    }

    // ------------------------------------------------------------------ fonts

    private static Typeface font(String file) {
        return FONTS.computeIfAbsent(file, name -> {
            try {
                return Typeface.createFromAsset(context.getAssets(), "fonts/" + name);
            } catch (RuntimeException e) {
                return Typeface.DEFAULT_BOLD;
            }
        });
    }

    /**
     * The comic font for these words: Bangers for Latin letters, as in the mock-ups; Karantina for Hebrew, Lalezar for
     * Arabic and Rubik Black for Russian, which Bangers does not have.
     *
     * @param text the words
     * @return the font
     */
    public static Typeface comic(String text) {
        if (text != null) {
            for (int i = 0; i < text.length(); i++) {
                Character.UnicodeBlock block = Character.UnicodeBlock.of(text.charAt(i));
                if (block == Character.UnicodeBlock.HEBREW) {
                    return font("Karantina-Bold.ttf");
                }
                if (block == Character.UnicodeBlock.ARABIC) {
                    return font("Lalezar-Regular.ttf");
                }
                if (block == Character.UnicodeBlock.CYRILLIC) {
                    return font("Rubik-Black.ttf");
                }
            }
        }
        return font("Bangers-Regular.ttf");
    }

    /** @return the round font of the numbers on the clock */
    public static Typeface digital() {
        return font("Audiowide-Regular.ttf");
    }

    /**
     * @param bold {@code true} for bold
     * @return the font of ordinary words
     */
    public static Typeface body(boolean bold) {
        return bold ? Typeface.create("sans-serif", Typeface.BOLD) : Typeface.create("sans-serif", Typeface.NORMAL);
    }

    // ------------------------------------------------------------------ pictures

    /**
     * @param path the path of a picture in the app, such as "images/panthers/avatar_blue.png"
     * @return the picture, or {@code null} if it cannot be read
     */
    public static Bitmap image(String path) {
        if (IMAGES.containsKey(path)) {
            return IMAGES.get(path);
        }
        Bitmap bitmap = null;
        try (InputStream in = context.getAssets().open(path)) {
            bitmap = BitmapFactory.decodeStream(in);
        } catch (IOException | RuntimeException e) {
            // Drawn without the picture.
        }
        IMAGES.put(path, bitmap);
        return bitmap;
    }

    /** The colors the panther pictures were painted in, by their place on the color wheel. */
    private static final String[] AVATARS = {"red", "gold", "green", "blue", "purple", "pink"};
    private static final float[] AVATAR_HUES = {355, 45, 135, 212, 272, 320};

    /**
     * @param color a player's color
     * @return the name of the panther picture nearest to it (blue for white, grey and black)
     */
    public static String avatarName(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        if (hsv[1] < 0.2f) {
            return "blue";
        }
        int best = 0;
        float nearest = 999;
        for (int i = 0; i < AVATAR_HUES.length; i++) {
            float d = Math.abs(hsv[0] - AVATAR_HUES[i]);
            d = Math.min(d, 360 - d);
            if (d < nearest) {
                nearest = d;
                best = i;
            }
        }
        return AVATARS[best];
    }

    /**
     * @param color a player's color
     * @return the round panther face in that color
     */
    public static Bitmap avatar(int color) {
        return image("images/panthers/avatar_" + avatarName(color) + ".png");
    }

    /**
     * @param color a player's color
     * @return the panther statue in that color, as on the podium and the board
     */
    public static Bitmap statue(int color) {
        String name = avatarName(color);
        return image("images/panthers/statue_" + (name.equals("gold") ? "yellow" : name) + ".png");
    }

    // ------------------------------------------------------------------ comic shapes

    /**
     * Paints a comic shape: its ink shadow, its fill (one color or a gradient from left to right) and its thick ink
     * line.
     *
     * @param canvas where to paint
     * @param box    where the shape stands (its shadow is under and to the right of it)
     * @param radius the round of its corners
     * @param fill   one color, or two or three for a gradient
     * @param line   how thick the ink line is, in pixels
     * @param shadow how far the shadow lies, in pixels
     */
    public static void comicBox(Canvas canvas, RectF box, float radius, int[] fill, float line, float shadow) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (shadow > 0) {
            paint.setColor(ink());
            canvas.drawRoundRect(new RectF(box.left + shadow * 0.5f, box.top + shadow, box.right + shadow * 0.5f,
                    box.bottom + shadow), radius, radius, paint);
        }
        if (fill.length == 1) {
            paint.setColor(fill[0]);
        } else {
            paint.setShader(new LinearGradient(box.left, 0, box.right, 0, fill, null, Shader.TileMode.CLAMP));
        }
        canvas.drawRoundRect(box, radius, radius, paint);
        paint.setShader(null);
        if (line > 0) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(line);
            paint.setColor(ink());
            RectF inside = new RectF(box);
            inside.inset(line / 2, line / 2);
            canvas.drawRoundRect(inside, radius, radius, paint);
        }
    }

    /**
     * Draws comic words: white (or the given color) with a thick ink edge, and a colored shadow under them if one is
     * given.
     *
     * @param canvas where to draw
     * @param text   the words
     * @param x      where they start
     * @param y      their base line
     * @param paint  the font and size
     * @param fill   the color of the letters
     * @param edge   how thick the ink edge is, in pixels
     * @param shadow the color of the shadow, or 0 for none
     */
    public static void comicText(Canvas canvas, String text, float x, float y, Paint paint, int fill, float edge,
                                 int shadow) {
        Paint p = new Paint(paint);
        p.setShader(null);
        if (shadow != 0) {
            p.setStyle(Paint.Style.FILL_AND_STROKE);
            p.setStrokeWidth(edge);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(shadow);
            canvas.drawText(text, x + edge * 0.6f, y + edge * 1.1f, p);
        }
        if (edge > 0) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(edge);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(ink());
            canvas.drawText(text, x, y, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(fill);
        canvas.drawText(text, x, y, p);
    }

    /**
     * @param paint a paint with its font and size
     * @param text  words to fit
     * @param width the room they have
     * @param min   the smallest size allowed
     */
    public static void fit(Paint paint, String text, float width, float min) {
        while (paint.getTextSize() > min && paint.measureText(text) > width) {
            paint.setTextSize(paint.getTextSize() * 0.94f);
        }
    }

    /**
     * The soft background of every screen, as in the mock-ups: lilac, with a haze of cyan at the top and soft pink and
     * purple light; in the dark look a deep night purple.
     */
    public static final class Backdrop extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        @Override
        public void draw(Canvas canvas) {
            float w = getBounds().width();
            float h = getBounds().height();
            int[] base = dark ? new int[]{0xFF120E2A, 0xFF1A1438, 0xFF0D0A20}
                    : new int[]{0xFFE4F4F8, 0xFFF1EAFA, 0xFFE9DFF8};
            paint.setShader(new LinearGradient(0, 0, 0, h, base, null, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
            blob(canvas, w * 0.1f, h * 0.08f, w * 0.8f, dark ? 0x3322D3EE : 0x5522D3EE);
            blob(canvas, w * 0.95f, h * 0.35f, w * 0.7f, dark ? 0x33B86BFF : 0x44C9A7FF);
            blob(canvas, w * 0.05f, h * 0.75f, w * 0.75f, dark ? 0x33FF4FB8 : 0x33FF9BD3);
            blob(canvas, w * 0.9f, h * 0.95f, w * 0.6f, dark ? 0x332E9BFF : 0x33A5B4FC);
        }

        private void blob(Canvas canvas, float x, float y, float r, int color) {
            paint.setShader(new RadialGradient(x, y, r, new int[]{color, color & 0x00FFFFFF}, null,
                    Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y, r, paint);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }

    /**
     * A comic shape as the background of a view: a card or a key, with its ink line and its shadow.
     */
    public static final class ComicDrawable extends Drawable {
        private final int[] fill;
        private final float radius;
        private final float line;
        private final float shadow;

        /**
         * @param fill   one color, or more for a gradient
         * @param radius the round of the corners, in dp
         * @param line   how thick the ink line is, in dp
         * @param shadow how far the shadow lies, in dp
         */
        public ComicDrawable(int[] fill, float radius, float line, float shadow) {
            this.fill = fill;
            this.radius = dp(radius);
            this.line = dp(line);
            this.shadow = dp(shadow);
        }

        @Override
        public void draw(Canvas canvas) {
            RectF box = new RectF(getBounds());
            box.right -= shadow * 0.5f;
            box.bottom -= shadow;
            comicBox(canvas, box, radius, fill, line, shadow);
        }

        @Override
        public boolean getPadding(android.graphics.Rect padding) {
            padding.set(0, 0, Math.round(shadow * 0.5f), Math.round(shadow));
            return true;
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /**
     * @return a white comic card, as the cards of the mock-ups
     */
    public static Drawable cardBackground() {
        return new ComicDrawable(new int[]{card()}, 16, 2.5f, 4);
    }
}
