package view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The comic pieces every screen is built from, as in the approved phone mock-ups: comic keys, the ribbon, the big
 * comic title, white cards, pills to choose from, the round switch, round keys and the name field.
 */
public final class Widgets {

    private Widgets() {
    }

    /** The key colors of the mock-ups, as gradients from left to right. */
    public static final int[] PINK_PURPLE = {0xFFFF4FB8, 0xFFB45CF6, 0xFF8B5CF6};
    public static final int[] PURPLE = {0xFF9B6BFF, 0xFF7B3FE4};
    public static final int[] CYAN_BLUE = {0xFF2CE5FF, 0xFF2E9BFF};
    public static final int[] GOLD = {0xFFFFD23F, 0xFFFFA62B};
    public static final int[] ORANGE_GOLD = {0xFFFF8A2B, 0xFFFFD23F};
    public static final int[] RED = {0xFFFF4D6D, 0xFFE11D48};
    public static final int[] GREEN = {0xFF4ADE80, 0xFF16A34A};
    public static final int[] MINT = {0xFF9BE8B4, 0xFF6FD08E};
    public static final int[] TEAL = {0xFF2DD4BF, 0xFF0D9488};
    public static final int[] PINK = {0xFFFF8FC8, 0xFFE83E8C};
    public static final int[] LILAC = {0xFFD9CCFF, 0xFFB9A6F5};
    public static final int[] SLATE = {0xFF94A3B8, 0xFF64748B};

    // ------------------------------------------------------------------ layout helpers

    /**
     * @param width  width, or MATCH_PARENT / WRAP_CONTENT
     * @param height height, or MATCH_PARENT / WRAP_CONTENT
     * @return layout values for a view in a column or a row
     */
    public static LinearLayout.LayoutParams lp(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    /**
     * @param top    room above, in dp
     * @param bottom room below, in dp
     * @return layout values for a view across the whole width of a column
     */
    public static LinearLayout.LayoutParams wide(int top, int bottom) {
        LinearLayout.LayoutParams params = lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(top);
        params.bottomMargin = Ui.dp(bottom);
        return params;
    }

    /**
     * @param weight its share of the row
     * @return layout values for a view that shares the width of a row
     */
    public static LinearLayout.LayoutParams share(float weight) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
    }

    /**
     * @param context the app
     * @return empty room that takes the free width of a row and no height, so it never makes the row taller (an empty
     *         view of its own height would fill all the height the row may take, pushing the rest of the screen away)
     */
    public static View filler(Context context) {
        View filler = new View(context);
        filler.setLayoutParams(new LinearLayout.LayoutParams(0, 0, 1));
        return filler;
    }

    /**
     * @param context the app
     * @return a column
     */
    public static LinearLayout column(Context context) {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    /**
     * @param context the app
     * @return a row, its views in the middle from top to bottom
     */
    public static LinearLayout row(Context context) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    /**
     * @param context the app
     * @return a white comic card, a column with room inside
     */
    public static LinearLayout card(Context context) {
        LinearLayout card = column(context);
        card.setBackground(Ui.cardBackground());
        card.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(18), Ui.dp(18));
        return card;
    }

    /**
     * @param context the app
     * @param text    the words
     * @param sp      their size
     * @param bold    {@code true} for bold
     * @param color   their color
     * @return a label
     */
    public static TextView label(Context context, String text, float sp, boolean bold, int color) {
        TextView label = new TextView(context);
        label.setText(text);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        label.setTypeface(Ui.body(bold));
        label.setTextColor(color);
        label.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        return label;
    }

    /**
     * @param context the app
     * @param text    the words
     * @return a small heading in capitals, as PLAY and MORE on the menu
     */
    public static TextView heading(Context context, String text) {
        TextView heading = label(context, text.toUpperCase(Texts.locale()), 12, true, Ui.muted());
        heading.setLetterSpacing(0.06f);
        return heading;
    }

    /**
     * @param context the app
     * @param dp      its height
     * @return empty room
     */
    public static View space(Context context, int dp) {
        View space = new View(context);
        space.setLayoutParams(lp(1, Ui.dp(dp)));
        return space;
    }

    /**
     * @param context the app
     * @param hint    the gray words while it is empty
     * @return a field to type in, with the pink line under it as in the mock-ups
     */
    public static EditText field(Context context, String hint) {
        EditText field = new EditText(context);
        field.setHint(hint);
        field.setSingleLine(true);
        field.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        field.setTextColor(Ui.text());
        field.setHintTextColor(Ui.alpha(Ui.muted(), 0.7));
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        GradientDrawable box = new GradientDrawable();
        box.setColor(Ui.card());
        box.setCornerRadius(Ui.dp(10));
        box.setStroke(Ui.dp(2), Ui.ink());
        android.graphics.drawable.LayerDrawable layers = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{box, new UnderLine()});
        field.setBackground(layers);
        field.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(12));
        return field;
    }

    /** The pink line under a field. */
    private static final class UnderLine extends android.graphics.drawable.Drawable {
        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(Ui.PINK);
            canvas.drawRoundRect(new RectF(b.left + Ui.dp(4), b.bottom - Ui.dp(5), b.right - Ui.dp(4),
                    b.bottom - Ui.dp(2)), Ui.dp(2), Ui.dp(2), paint);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter filter) {
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    // ------------------------------------------------------------------ the comic key

    /**
     * A comic key: a colored gradient with a thick ink line on its ink shadow, the words in white comic letters with
     * an ink edge, and a picture before them if it has one. Pressed, it sinks onto its shadow.
     */
    public static final class ComicKey extends View {
        private String text;
        private int[] colors;
        private Bitmap icon;
        private float heightDp = 50;
        private float textDp = 24;
        private boolean pressedDown;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        /**
         * @param context the app
         * @param text    the words on it
         * @param colors  its gradient
         */
        public ComicKey(Context context, String text, int[] colors) {
            super(context);
            this.text = text;
            this.colors = colors;
            setClickable(true);
            setFocusable(true);
            setContentDescription(text);
        }

        /** @param words the words on it from now on */
        public void setText(String words) {
            text = words;
            setContentDescription(words);
            invalidate();
        }

        /** @param gradient its colors from now on */
        public void setColors(int[] gradient) {
            colors = gradient;
            invalidate();
        }

        /** @param picture the picture before its words, or {@code null} */
        public void setIcon(Bitmap picture) {
            icon = picture;
            invalidate();
        }

        /**
         * @param height its height in dp
         * @param words  the size of its words in dp
         * @return this key
         */
        public ComicKey size(float height, float words) {
            heightDp = height;
            textDp = words;
            requestLayout();
            return this;
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            paint.setTypeface(Ui.comic(text));
            paint.setTextSize(Ui.dp(textDp));
            int wanted = (int) paint.measureText(text) + Ui.dp(icon != null ? 70 : 40);
            int width = MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED ? wanted
                    : MeasureSpec.getMode(widthSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(widthSpec)
                    : Math.min(wanted, MeasureSpec.getSize(widthSpec));
            setMeasuredDimension(width, Ui.dp(heightDp) + Ui.dp(4));
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled()) {
                return false;
            }
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                pressedDown = true;
                invalidate();
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                pressedDown = false;
                invalidate();
            }
            return super.onTouchEvent(event);
        }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float shadow = Ui.dp(4);
            float sink = pressedDown ? shadow * 0.7f : 0;
            RectF box = new RectF(0, sink, getWidth() - shadow * 0.5f, getHeight() - shadow + sink);
            int[] fill = isEnabled() ? colors : new int[]{0xFFCBC5DD, 0xFFB7B0CC};
            Ui.comicBox(canvas, box, Ui.dp(14), fill, Ui.dp(2.6f), shadow - sink);
            // A soft light along the top.
            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x33FFFFFF);
            canvas.drawRoundRect(new RectF(box.left + Ui.dp(6), box.top + Ui.dp(4), box.right - Ui.dp(6),
                    box.top + box.height() * 0.42f), Ui.dp(10), Ui.dp(10), paint);
            paint.setTypeface(Ui.comic(text));
            paint.setTextSize(Ui.dp(textDp));
            float room = box.width() - Ui.dp(icon != null ? 64 : 24);
            Ui.fit(paint, text, room, Ui.dp(10));
            float textWidth = paint.measureText(text);
            float iconSize = icon != null ? box.height() * 0.62f : 0;
            float gap = icon != null ? Ui.dp(8) : 0;
            float start = box.centerX() - (textWidth + iconSize + gap) / 2;
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            if (icon != null) {
                float iconX = rtl ? start + textWidth + gap : start;
                canvas.drawBitmap(icon, null, new RectF(iconX, box.centerY() - iconSize / 2, iconX + iconSize,
                        box.centerY() + iconSize / 2), new Paint(Paint.FILTER_BITMAP_FLAG));
            }
            float textX = rtl || icon == null ? start : start + iconSize + gap;
            Paint.FontMetrics fm = paint.getFontMetrics();
            float baseline = box.centerY() - (fm.ascent + fm.descent) / 2;
            boolean lightFill = isEnabled() && Ui.isLight(colors[colors.length - 1]) && Ui.isLight(colors[0]);
            Ui.comicText(canvas, text, textX, baseline, paint, lightFill ? Ui.INK : 0xFFFFFFFF,
                    lightFill ? 0 : Ui.dp(2.4f), 0);
        }
    }

    // ------------------------------------------------------------------ ribbon and title

    /**
     * The ribbon of the mock-ups: a slanted band from pink through purple to cyan with an ink line, and white comic
     * words on it, such as RACE YOUR PANTHERS HOME!.
     */
    public static final class Ribbon extends View {
        private final String text;
        private final float textDp;
        private final int[] colors;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        /**
         * @param context the app
         * @param text    the words on it
         * @param textDp  the size of its words
         */
        public Ribbon(Context context, String text, float textDp) {
            this(context, text, textDp, new int[]{0xFFFF4FB8, 0xFF8B5CF6, 0xFF2CE5FF});
        }

        /**
         * @param context the app
         * @param text    the words on it
         * @param textDp  the size of its words
         * @param colors  its gradient
         */
        public Ribbon(Context context, String text, float textDp, int[] colors) {
            super(context);
            this.text = text;
            this.textDp = textDp;
            this.colors = colors;
            setContentDescription(text);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            paint.setTypeface(Ui.comic(text));
            paint.setTextSize(Ui.dp(textDp));
            int wanted = (int) paint.measureText(text) + Ui.dp(56);
            int width = MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED ? wanted
                    : Math.min(wanted, MeasureSpec.getSize(widthSpec));
            setMeasuredDimension(width, (int) (Ui.dp(textDp) * 1.55f) + Ui.dp(5));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float shadow = Ui.dp(3);
            float w = getWidth() - shadow;
            float h = getHeight() - shadow;
            float slant = h * 0.45f;
            Path band = new Path();
            band.moveTo(slant, 0);
            band.lineTo(w, 0);
            band.lineTo(w - slant, h);
            band.lineTo(0, h);
            band.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setColor(Ui.ink());
            canvas.save();
            canvas.translate(shadow, shadow);
            canvas.drawPath(band, paint);
            canvas.restore();
            paint.setShader(new LinearGradient(0, 0, w, 0, colors, null, Shader.TileMode.CLAMP));
            canvas.drawPath(band, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(2.2f));
            paint.setColor(Ui.ink());
            canvas.drawPath(band, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(Ui.comic(text));
            paint.setTextSize(Ui.dp(textDp));
            Ui.fit(paint, text, w - slant * 2 - Ui.dp(8), Ui.dp(9));
            Paint.FontMetrics fm = paint.getFontMetrics();
            float x = (w - paint.measureText(text)) / 2;
            float y = h / 2 - (fm.ascent + fm.descent) / 2;
            Ui.comicText(canvas, text, x, y, paint, 0xFFFFFFFF, Ui.dp(2f), 0);
        }
    }

    /**
     * The big comic title of a screen, such as WHO'S PLAYING TODAY? or NEW GAME: white letters with a thick ink edge
     * and a pink shadow, as large as the room allows.
     */
    public static final class Title extends View {
        private String text;
        private final float textDp;
        private final int shadow;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        /**
         * @param context the app
         * @param text    the words
         * @param textDp  their size
         */
        public Title(Context context, String text, float textDp) {
            this(context, text, textDp, Ui.PINK);
        }

        /**
         * @param context the app
         * @param text    the words
         * @param textDp  their size
         * @param shadow  the color of their shadow
         */
        public Title(Context context, String text, float textDp, int shadow) {
            super(context);
            this.text = text;
            this.textDp = textDp;
            this.shadow = shadow;
            setContentDescription(text);
        }

        /** @param words the words from now on */
        public void setText(String words) {
            text = words;
            setContentDescription(words);
            invalidate();
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            if (MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED) {
                paint.setTypeface(Ui.comic(text));
                paint.setTextSize(Ui.dp(textDp));
                width = (int) paint.measureText(text) + Ui.dp(12);
            }
            setMeasuredDimension(width, (int) (Ui.dp(textDp) * 1.3f));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            paint.setTypeface(Ui.comic(text));
            paint.setTextSize(Ui.dp(textDp));
            Ui.fit(paint, text, getWidth() - Ui.dp(10), Ui.dp(12));
            Paint.FontMetrics fm = paint.getFontMetrics();
            float x = (getWidth() - paint.measureText(text)) / 2;
            float y = getHeight() / 2f - (fm.ascent + fm.descent) / 2 - Ui.dp(2);
            Ui.comicText(canvas, text, x, y, paint, 0xFFFFFFFF, Ui.dp(3.2f), shadow);
        }
    }

    // ------------------------------------------------------------------ pills and choices

    /**
     * @param context  the app
     * @param text     the words
     * @param selected {@code true} for the chosen one
     * @return a round pill with an ink line, lilac when it is the chosen one
     */
    public static TextView pill(Context context, String text, boolean selected) {
        TextView pill = label(context, text, 15, true, Ui.text());
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(Ui.dp(14), Ui.dp(6), Ui.dp(14), Ui.dp(7));
        stylePill(pill, selected, 0);
        return pill;
    }

    /**
     * @param pill     a pill
     * @param selected {@code true} for the chosen one
     * @param color    its own color when chosen, or 0 for lilac
     */
    public static void stylePill(TextView pill, boolean selected, int color) {
        GradientDrawable box = new GradientDrawable();
        box.setCornerRadius(Ui.dp(20));
        int chosen = color != 0 ? color : (Ui.isDark() ? 0xFF5B4B9A : 0xFFD9CCFF);
        box.setColor(selected ? chosen : Ui.card());
        box.setStroke(Ui.dp(selected ? 2.6f : 2f), Ui.ink());
        pill.setBackground(box);
        pill.setTextColor(selected && color != 0 && !Ui.isLight(color) ? 0xFFFFFFFF : Ui.text());
    }

    /**
     * A row of pills of which one is chosen, such as the number of players or the level.
     *
     * @param <T> what is chosen
     */
    public static final class Choice<T> extends LinearLayout {
        private final List<T> values;
        private final List<TextView> pills = new ArrayList<>();
        private T chosen;
        /** The color of the chosen key, or 0 for lilac. */
        private int chosenColor;
        private Consumer<T> listener = value -> {
        };

        /**
         * @param context the app
         * @param values  what can be chosen
         * @param names   the words of each
         * @param chosen  the one chosen first
         */
        public Choice(Context context, List<T> values, List<String> names, T chosen) {
            super(context);
            setOrientation(HORIZONTAL);
            this.values = values;
            this.chosen = chosen;
            for (int i = 0; i < values.size(); i++) {
                T value = values.get(i);
                TextView pill = pill(context, names.get(i), value.equals(chosen));
                LayoutParams params = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                params.setMarginEnd(Ui.dp(10));
                pill.setLayoutParams(params);
                pill.setOnClickListener(v -> choose(value, true));
                pills.add(pill);
                addView(pill);
            }
        }

        /** @param onChange told the new choice whenever the user picks another */
        public void setListener(Consumer<T> onChange) {
            listener = onChange;
        }

        /**
         * @param color the color of the chosen key from now on, or 0 for lilac
         */
        public void setChosenColor(int color) {
            chosenColor = color;
            choose(chosen, false);
        }

        /** @return the chosen value */
        public T chosen() {
            return chosen;
        }

        /**
         * @param value the value to choose
         * @param tell  {@code true} to tell the listener
         */
        public void choose(T value, boolean tell) {
            chosen = value;
            for (int i = 0; i < values.size(); i++) {
                stylePill(pills.get(i), values.get(i).equals(value), chosenColor);
            }
            if (tell) {
                listener.accept(value);
            }
        }

        /**
         * @param value   a value
         * @param enabled {@code false} to show it cannot be chosen now
         */
        public void setChoiceEnabled(T value, boolean enabled) {
            int index = values.indexOf(value);
            if (index >= 0) {
                pills.get(index).setEnabled(enabled);
                pills.get(index).setAlpha(enabled ? 1f : 0.4f);
            }
        }
    }

    // ------------------------------------------------------------------ switch and round keys

    /**
     * The round switch of the mock-ups: an ink outline with a white knob, lilac when on.
     */
    public static final class Switch extends View {
        private boolean on;
        private Consumer<Boolean> listener = value -> {
        };
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        /**
         * @param context the app
         * @param on      {@code true} if it starts on
         */
        public Switch(Context context, boolean on) {
            super(context);
            this.on = on;
            setClickable(true);
            setFocusable(true);
            setOnClickListener(v -> setOn(!this.on, true));
        }

        /** @param onChange told whenever the user turns it */
        public void setListener(Consumer<Boolean> onChange) {
            listener = onChange;
        }

        /** @return {@code true} while it is on */
        public boolean isOn() {
            return on;
        }

        /**
         * @param value {@code true} for on
         * @param tell  {@code true} to tell the listener
         */
        public void setOn(boolean value, boolean tell) {
            on = value;
            invalidate();
            if (tell) {
                listener.accept(value);
            }
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension(Ui.dp(46), Ui.dp(28));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float line = Ui.dp(2.2f);
            RectF track = new RectF(line, line, getWidth() - line, getHeight() - line);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(on ? Ui.LIGHT_PURPLE : Ui.card());
            canvas.drawRoundRect(track, track.height() / 2, track.height() / 2, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(line);
            paint.setColor(Ui.ink());
            canvas.drawRoundRect(track, track.height() / 2, track.height() / 2, paint);
            float r = track.height() / 2 - Ui.dp(3);
            float cx = on ? track.right - r - Ui.dp(3) : track.left + r + Ui.dp(3);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFFFFF);
            canvas.drawCircle(cx, track.centerY(), r, paint);
            paint.setStyle(Paint.Style.STROKE);
            canvas.drawCircle(cx, track.centerY(), r, paint);
        }
    }

    /**
     * A round key with an ink line: the gear of the settings, or a sign such as + or a play mark.
     */
    public static final class RoundKey extends View {
        private Bitmap picture;
        private String sign;
        private int fill;
        private final float sizeDp;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        /**
         * @param context the app
         * @param picture its picture, or {@code null}
         * @param sign    its sign when it has no picture
         * @param fill    its color
         * @param sizeDp  how wide it is
         */
        public RoundKey(Context context, Bitmap picture, String sign, int fill, float sizeDp) {
            super(context);
            this.picture = picture;
            this.sign = sign;
            this.fill = fill;
            this.sizeDp = sizeDp;
            setClickable(true);
            setFocusable(true);
        }

        /**
         * @param newSign the sign from now on
         * @param color   its color from now on
         */
        public void setSign(String newSign, int color) {
            sign = newSign;
            fill = color;
            invalidate();
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension(Ui.dp(sizeDp), Ui.dp(sizeDp));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float line = Ui.dp(2.2f);
            float r = getWidth() / 2f - line;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(fill);
            canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, r, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(line);
            paint.setColor(Ui.ink());
            canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, r, paint);
            if (picture != null) {
                float s = r * 1.25f;
                paint.setAlpha(255);
                canvas.drawBitmap(picture, null, new RectF(getWidth() / 2f - s / 2, getHeight() / 2f - s / 2,
                        getWidth() / 2f + s / 2, getHeight() / 2f + s / 2), paint);
            } else if (sign != null) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Ui.isLight(fill) ? Ui.INK : 0xFFFFFFFF);
                paint.setTypeface(Ui.body(true));
                paint.setTextSize(r * 1.05f);
                Paint.FontMetrics fm = paint.getFontMetrics();
                canvas.drawText(sign, getWidth() / 2f - paint.measureText(sign) / 2,
                        getHeight() / 2f - (fm.ascent + fm.descent) / 2, paint);
            }
        }
    }

    /**
     * @param context the app
     * @param text    the words
     * @param colors  the key's gradient
     * @return a small comic key, such as BACK
     */
    public static ComicKey smallKey(Context context, String text, int[] colors) {
        return new ComicKey(context, text, colors).size(38, 18);
    }

    /**
     * @param context the app
     * @return the gear key that opens the settings
     */
    public static RoundKey gear(Context context) {
        RoundKey gear = new RoundKey(context, Ui.image("images/icons/icon_settings.png"), null, Ui.card(), 40);
        gear.setContentDescription(Texts.get("menu.settings"));
        return gear;
    }
}
