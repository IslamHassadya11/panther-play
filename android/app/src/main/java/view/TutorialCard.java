package view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The card of the tutorial (How to Play), as on the computer's phone screen: the panther beside the title, the dots of
 * the steps, what to do now, and BACK, NEXT (FINISH on the last step) and SKIP. It stands over the top of the game
 * screen, so the board, the dice and the keys stay free to play the step.
 */
public final class TutorialCard extends LinearLayout {

    /** Told what the user chose on the card. */
    public interface Listener {
        void backChosen();

        void nextChosen();

        void skipChosen();
    }

    private final ComicLabel title;
    private final TextView text;
    private final Dots dots;
    private final Widgets.ComicKey back;
    private final Widgets.ComicKey next;

    /**
     * @param context  the app
     * @param listener told what the user chose
     */
    public TutorialCard(Context context, Listener listener) {
        super(context);
        setOrientation(VERTICAL);
        setBackground(Ui.cardBackground());
        setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(16), Ui.dp(14));
        setClickable(true);
        LinearLayout head = Widgets.row(context);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView panther = StartScreens.picture(context, Ui.avatar(0xFF2EE66B), 44);
        head.addView(panther);
        LinearLayout titles = Widgets.column(context);
        title = new ComicLabel(context, "", 22, Ui.PURPLE);
        titles.addView(title, Widgets.wide(0, 0));
        dots = new Dots(context);
        titles.addView(dots, Widgets.lp(Ui.dp(200), Ui.dp(12)));
        LayoutParams titleParams = Widgets.share(1);
        titleParams.setMarginStart(Ui.dp(10));
        head.addView(titles, titleParams);
        TextView skip = Widgets.pill(context, Texts.get("tutorial.skipShort").toUpperCase(Texts.locale()), false);
        skip.setTypeface(Ui.comic("SKIP"));
        skip.setOnClickListener(v -> listener.skipChosen());
        head.addView(skip);
        addView(head);
        text = Widgets.label(context, "", 14, false, Ui.text());
        addView(text, Widgets.wide(6, 8));
        LinearLayout keys = Widgets.row(context);
        back = new Widgets.ComicKey(context, Texts.upper("tutorial.back"), Widgets.LILAC).size(38, 16);
        back.setOnClickListener(v -> listener.backChosen());
        next = new Widgets.ComicKey(context, Texts.upper("tutorial.next"), Widgets.PINK_PURPLE).size(38, 16);
        next.setOnClickListener(v -> listener.nextChosen());
        keys.addView(back, Widgets.share(1));
        LayoutParams gap = Widgets.share(1);
        gap.setMarginStart(Ui.dp(10));
        keys.addView(next, gap);
        addView(keys);
    }

    /**
     * Shows a step.
     *
     * @param step  its number, from 1
     * @param count how many steps there are
     * @param words its title
     * @param line  what to do in it
     */
    public void show(int step, int count, String words, String line) {
        title.set(words.toUpperCase(Texts.locale()), Ui.PURPLE);
        text.setText(line);
        dots.set(step, count);
        back.setVisibility(step > 1 ? VISIBLE : INVISIBLE);
        next.setText(Texts.upper(step == count ? "tutorial.finish" : "tutorial.next"));
        setContentDescription(Texts.get("tutorial.step", step, count) + ". " + words + ". " + line);
        Speech.sayNow(words + ". " + line);
    }

    /** The dots of the steps: the steps done and the one now in purple, the others light. */
    private static final class Dots extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int step = 1;
        private int count = 1;

        Dots(Context context) {
            super(context);
        }

        void set(int now, int all) {
            step = now;
            count = all;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float r = Math.min(getHeight() / 2f - 1, Ui.dp(4));
            float gap = Math.min(Ui.dp(14), (getWidth() - 2 * r) / Math.max(1, count - 1));
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            for (int i = 0; i < count; i++) {
                float x = rtl ? getWidth() - r - i * gap : r + i * gap;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(i < step ? Ui.PURPLE : 0xFFD9CCFF);
                canvas.drawCircle(x, getHeight() / 2f, i == step - 1 ? r * 1.3f : r, paint);
            }
        }
    }
}
