package view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import model.Game;
import model.Player;
import model.Question;
import model.Surprise;

/**
 * The windows that open over the game: the question with the Quiz Master, the surprise, a message with keys (such as
 * Leave the game?), and the card of a saved game to continue.
 */
public final class GameWindows {

    private GameWindows() {
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final char[] LETTERS = {'A', 'B', 'C', 'D', 'E', 'F'};
    private static final int[] LETTER_COLORS = {0xFF2E9BFF, 0xFFFF4FB8, 0xFFFFB020, 0xFF22C55E, 0xFF8B5CF6,
            0xFF14B8A6};

    // ------------------------------------------------------------------ question

    /** Told what happens in the question window. */
    public interface QuestionListener {
        /**
         * @param index the answer chosen
         * @return the answer as the game judged it, or {@code null} in an online match: the window then shows it
         *         when the room has it ({@link Shown#reveal})
         */
        Game.Answer answerChosen(int index);

        /** The window was closed after the feedback. */
        void questionClosed();
    }

    /**
     * Opens the question: who answers and what a right or wrong answer does, the question, its four answers as comic
     * keys. After the choice the right answer turns green with CORRECT, a wrong choice red with YOUR ANSWER, and the
     * explanation shows; Continue closes it. A computer chooses by itself after a short wait.
     *
     * @param stage      the window of the app
     * @param player     who answers
     * @param question   the question, in the language now
     * @param autoChoice the answer the computer gives, or -1 when a person answers
     * @param listener   told the choice and when it closes
     */
    public static Shown question(Stage stage, Player player, Question question, int autoChoice,
                                 QuestionListener listener) {
        return question(stage, player, question, autoChoice, listener, false, true);
    }

    /**
     * An open question or surprise window of an online match: it shows the answer and closes when the room says so.
     */
    public static final class Shown {
        private Stage.Window window;
        private java.util.function.Consumer<Game.Answer> reveal = answer -> {
        };

        /** @param answer the answer the room judged: the window shows it */
        public void reveal(Game.Answer answer) {
            reveal.accept(answer);
        }

        /** Closes the window. */
        public void close() {
            if (window != null && window.isOpen()) {
                window.close();
            }
        }

        /** @return {@code true} while it is open */
        public boolean isOpen() {
            return window != null && window.isOpen();
        }
    }

    /**
     * Opens the question window, on this phone or in an online match.
     *
     * @param remote {@code true} in an online match: the answer is shown when the room has it, and the window
     *               closes when the room says so
     * @param mine   {@code true} if the player at this phone answers (always {@code true} off line)
     * @return the open window
     */
    public static Shown question(Stage stage, Player player, Question question, int autoChoice,
                                 QuestionListener listener, boolean remote, boolean mine) {
        Shown shown = new Shown();
        Context context = stage.getContext();
        // Read aloud reads the question and its four answers.
        StringBuilder read = new StringBuilder(question.text());
        for (int i = 0; i < question.answers().size(); i++) {
            read.append(". ").append((char) ('A' + i)).append(": ").append(question.answers().get(i));
        }
        Speech.sayNow(read.toString());
        LinearLayout card = Widgets.card(context);
        LinearLayout head = Widgets.row(context);
        head.addView(StartScreens.picture(context, Ui.image("images/icons/quiz_master.png"), 56));
        LinearLayout titles = Widgets.column(context);
        titles.addView(new ComicLabel(context, Texts.upper("question.title"), 26, Ui.PINK));
        TextView level = Widgets.label(context, Texts.get("question.level", Texts.level(question.level()),
                Texts.get("topic." + question.topic())), 13, true, Ui.muted());
        titles.addView(level);
        LinearLayout.LayoutParams titleParams = Widgets.share(1);
        titleParams.setMarginStart(Ui.dp(10));
        head.addView(titles, titleParams);
        card.addView(head);
        int color = Ui.solid(player.color().rgb());
        TextView who = Widgets.label(context, Texts.get("question.who", player.name(), question.steps()), 14, true,
                Ui.text());
        who.setBackground(rounded(Ui.mix(color, Ui.card(), 0.78), Ui.alpha(color, 0.9)));
        who.setPadding(Ui.dp(10), Ui.dp(6), Ui.dp(10), Ui.dp(6));
        card.addView(who, Widgets.wide(10, 8));
        TextView text = Widgets.label(context, question.text(), 18, true, Ui.text());
        card.addView(text, Widgets.wide(4, 10));
        List<AnswerKey> keys = new ArrayList<>();
        LinearLayout feedback = Widgets.column(context);
        feedback.setVisibility(View.GONE);
        Widgets.ComicKey go = new Widgets.ComicKey(context, Texts.upper("common.continue"), Widgets.PINK_PURPLE);
        go.setVisibility(View.GONE);
        Stage.Window[] window = new Stage.Window[1];
        boolean[] answered = {false};
        boolean[] revealed = {false};
        java.util.function.Consumer<Game.Answer> show = answer -> {
            if (revealed[0]) {
                return;
            }
            revealed[0] = true;
            answered[0] = true;
            int index = answer.chosenIndex();
            boolean right = answer.wasCorrect();
            Sounds.play(right ? Sounds.Effect.RIGHT : Sounds.Effect.WRONG);
            for (int i = 0; i < keys.size(); i++) {
                keys.get(i).setEnabled(false);
                if (i == question.correctIndex()) {
                    keys.get(i).mark(true);
                } else if (i == index) {
                    keys.get(i).mark(false);
                }
            }
            String shout = Texts.get(right ? "pop.right" + (1 + index % 3) : "pop.wrong" + (1 + index % 3));
            feedback.addView(new ComicLabel(context, shout, 26, right ? Ui.GREEN : Ui.RED), Widgets.wide(6, 0));
            feedback.addView(Widgets.label(context, Texts.get(right ? "question.right" : "question.wrong",
                    player.name(), question.steps()), 15, true, Ui.text()), Widgets.wide(2, 4));
            if (!right) {
                feedback.addView(Widgets.label(context, Texts.get("question.correctAnswer",
                        question.correctAnswer()), 14, true, Ui.GREEN), Widgets.wide(0, 4));
                String whyWrong = question.whyWrong(index);
                if (whyWrong != null && !whyWrong.isBlank()) {
                    feedback.addView(Widgets.label(context, Texts.get("question.whyWrong",
                            question.answers().get(index), whyWrong), 14, false, Ui.text()), Widgets.wide(0, 4));
                }
            }
            if (question.explanation() != null && !question.explanation().isBlank()) {
                feedback.addView(Widgets.label(context, Texts.get("question.explanation", question.explanation()),
                        14, false, Ui.text()), Widgets.wide(0, 4));
            }
            feedback.setVisibility(View.VISIBLE);
            go.setVisibility(!remote || mine ? View.VISIBLE : View.GONE);
            if (autoChoice >= 0) {
                MAIN.postDelayed(() -> {
                    if (window[0].isOpen()) {
                        go.performClick();
                    }
                }, 2600);
            }
        };
        shown.reveal = show;
        IntFunction<Void> choose = index -> {
            if (answered[0]) {
                return null;
            }
            answered[0] = true;
            Game.Answer answer = listener.answerChosen(index);
            if (answer != null) {
                show.accept(answer);
            }
            return null;
        };
        for (int i = 0; i < question.answers().size(); i++) {
            int index = i;
            AnswerKey key = new AnswerKey(context, LETTERS[i % LETTERS.length], question.answers().get(i),
                    LETTER_COLORS[i % LETTER_COLORS.length]);
            key.setOnClickListener(v -> choose.apply(index));
            key.setEnabled(autoChoice < 0 && mine);
            keys.add(key);
            card.addView(key, Widgets.wide(4, 4));
        }
        card.addView(feedback);
        go.setOnClickListener(v -> {
            if (!remote) {
                window[0].close();
            }
            listener.questionClosed();
        });
        card.addView(go, Widgets.wide(10, 0));
        if (autoChoice >= 0) {
            card.addView(Widgets.label(context, Texts.get("question.opponent", player.name()), 13, false,
                    Ui.muted()), Widgets.wide(6, 0));
        }
        window[0] = stage.open(card, () -> {
        });
        shown.window = window[0];
        if (autoChoice >= 0) {
            MAIN.postDelayed(() -> choose.apply(autoChoice), 1600);
        }
        return shown;
    }

    /**
     * An answer key: the letter in a colored circle and the words; after the answer it turns green with CORRECT or red
     * with YOUR ANSWER.
     */
    static final class AnswerKey extends View {
        private final char letter;
        private final String text;
        private final int color;
        private int mark;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private android.text.StaticLayout layout;

        AnswerKey(Context context, char letter, String text, int color) {
            super(context);
            this.letter = letter;
            this.text = text;
            this.color = color;
            setClickable(true);
            setFocusable(true);
            setContentDescription(letter + ". " + text);
        }

        void mark(boolean right) {
            mark = right ? 1 : -1;
            invalidate();
        }

        private android.text.StaticLayout layoutFor(int width) {
            android.text.TextPaint words = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);
            words.setTypeface(Ui.body(true));
            words.setTextSize(Ui.dp(15));
            words.setColor(Ui.text());
            return android.text.StaticLayout.Builder.obtain(text, 0, text.length(), words, Math.max(10, width))
                    .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL).build();
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int width = MeasureSpec.getSize(widthSpec);
            int markRoom = mark != 0 ? Ui.dp(96) : 0;
            layout = layoutFor(width - Ui.dp(70) - markRoom);
            setMeasuredDimension(width, Math.max(Ui.dp(52), layout.getHeight() + Ui.dp(26)));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float shadow = Ui.dp(3);
            RectF box = new RectF(0, 0, getWidth() - shadow * 0.5f, getHeight() - shadow);
            int fill = mark > 0 ? 0xFFBBF7D0 : mark < 0 ? 0xFFFECACA : Ui.card();
            Ui.comicBox(canvas, box, Ui.dp(12), new int[]{fill}, Ui.dp(2.2f), shadow);
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            float r = Ui.dp(15);
            float cx = rtl ? box.right - Ui.dp(12) - r : box.left + Ui.dp(12) + r;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            canvas.drawCircle(cx, box.centerY(), r, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(2));
            paint.setColor(Ui.ink());
            canvas.drawCircle(cx, box.centerY(), r, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFFFFF);
            paint.setTypeface(Ui.comic("A"));
            paint.setTextSize(Ui.dp(19));
            String l = String.valueOf(letter);
            Paint.FontMetrics fm = paint.getFontMetrics();
            canvas.drawText(l, cx - paint.measureText(l) / 2, box.centerY() - (fm.ascent + fm.descent) / 2, paint);
            int markRoom = mark != 0 ? Ui.dp(96) : 0;
            if (layout == null || layout.getWidth() != (int) (getWidth() - Ui.dp(70) - markRoom)) {
                layout = layoutFor(getWidth() - Ui.dp(70) - markRoom);
            }
            canvas.save();
            float textX = rtl ? box.left + Ui.dp(10) + markRoom : cx + r + Ui.dp(10);
            canvas.translate(textX, box.centerY() - layout.getHeight() / 2f);
            layout.draw(canvas);
            canvas.restore();
            if (mark != 0) {
                String word = Texts.get(mark > 0 ? "question.mark.correct" : "question.mark.wrong");
                paint.setTypeface(Ui.comic(word));
                paint.setTextSize(Ui.dp(14));
                float ww = paint.measureText(word) + Ui.dp(14);
                float x = rtl ? box.left + Ui.dp(8) : box.right - Ui.dp(8) - ww;
                RectF sticker = new RectF(x, box.centerY() - Ui.dp(12), x + ww, box.centerY() + Ui.dp(12));
                paint.setColor(mark > 0 ? Ui.GREEN : Ui.RED);
                canvas.drawRoundRect(sticker, Ui.dp(8), Ui.dp(8), paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(Ui.ink());
                canvas.drawRoundRect(sticker, Ui.dp(8), Ui.dp(8), paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFFFFFFFF);
                Paint.FontMetrics sm = paint.getFontMetrics();
                canvas.drawText(word, x + Ui.dp(7), sticker.centerY() - (sm.ascent + sm.descent) / 2, paint);
            }
            if (!isEnabled() && mark == 0) {
                paint.setColor(0x33FFFFFF);
                canvas.drawRoundRect(box, Ui.dp(12), Ui.dp(12), paint);
            }
        }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            requestLayout();
            invalidate();
        }
    }

    static GradientDrawable rounded(int fill, int line) {
        GradientDrawable box = new GradientDrawable();
        box.setColor(fill);
        box.setCornerRadius(Ui.dp(12));
        box.setStroke(Ui.dp(2), line);
        return box;
    }

    // ------------------------------------------------------------------ surprise

    /**
     * Opens the surprise: SURPRISE!, its comic word, what happens and OK. For a computer it closes by itself.
     *
     * @param stage    the window of the app
     * @param event    the surprise
     * @param computer {@code true} when the computer acts
     * @param closed   told when it closes
     */
    public static void surprise(Stage stage, Game.SurpriseEvent event, boolean computer, Runnable closed) {
        surprise(stage, event, computer, closed, false, true);
    }

    /**
     * Opens the surprise window, on this phone or in an online match.
     *
     * @param remote {@code true} in an online match: the window closes when the room says so
     * @param mine   {@code true} if the player at this phone closes it (always {@code true} off line)
     * @return the open window
     */
    public static Shown surprise(Stage stage, Game.SurpriseEvent event, boolean computer, Runnable closed,
                                 boolean remote, boolean mine) {
        Shown shown = new Shown();
        Context context = stage.getContext();
        Surprise surprise = event.surprise();
        LinearLayout card = Widgets.card(context);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.addView(new Widgets.Title(context, Texts.upper("surprise.heading"), 34), Widgets.wide(0, 0));
        ImageView gift = StartScreens.picture(context, Ui.image("images/icons/tile_surprise.png"), 72);
        LinearLayout.LayoutParams giftParams = Widgets.lp(Ui.dp(72), Ui.dp(72));
        giftParams.gravity = Gravity.CENTER_HORIZONTAL;
        card.addView(gift, giftParams);
        card.addView(new ComicLabel(context, Texts.get("pop." + surprise.name()), 30, Ui.PINK).centered(),
                Widgets.wide(4, 0));
        TextView title = Widgets.label(context, Texts.get("surprise.title." + surprise.name()), 17, true, Ui.text());
        title.setGravity(Gravity.CENTER);
        card.addView(title, Widgets.wide(2, 4));
        String key = "surprise." + surprise.name();
        if (surprise == Surprise.OPPONENT_BACK && event.victims().isEmpty()) {
            key += ".cancelled";
        } else if (surprise == Surprise.EXTRA_ROLL && !event.inOwnTurn()) {
            key += ".nextTurn";
        }
        TextView text = Widgets.label(context, Texts.get(key, event.player().name(), 3), 15, false, Ui.text());
        text.setGravity(Gravity.CENTER);
        card.addView(text, Widgets.wide(4, 10));
        Widgets.ComicKey ok = new Widgets.ComicKey(context, Texts.upper("common.ok"), Widgets.PINK_PURPLE);
        Stage.Window[] window = new Stage.Window[1];
        ok.setOnClickListener(v -> {
            if (window[0].isOpen()) {
                if (!remote) {
                    window[0].close();
                }
                closed.run();
            }
        });
        ok.setVisibility(!remote || mine ? View.VISIBLE : View.GONE);
        card.addView(ok, Widgets.wide(4, 0));
        window[0] = stage.open(card, () -> {
        });
        shown.window = window[0];
        Sounds.play(Sounds.Effect.SURPRISE);
        if (computer) {
            MAIN.postDelayed(ok::performClick, 2200);
        }
        return shown;
    }

    // ------------------------------------------------------------------ messages

    /** One key of a message window. */
    public record Choice(String text, int[] colors, Runnable action) {
    }

    /**
     * Opens a message with a title, words and keys; each key closes it and does its action.
     *
     * @param stage   the window of the app
     * @param title   the title
     * @param text    the words, or {@code null}
     * @param choices the keys, from top to bottom
     * @return the open window
     */
    public static Stage.Window message(Stage stage, String title, String text, List<Choice> choices) {
        Context context = stage.getContext();
        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, title, 28), Widgets.wide(0, 4));
        if (text != null) {
            TextView words = Widgets.label(context, text, 15, false, Ui.text());
            words.setGravity(Gravity.CENTER);
            card.addView(words, Widgets.wide(4, 10));
        }
        Stage.Window[] window = new Stage.Window[1];
        for (Choice choice : choices) {
            Widgets.ComicKey key = new Widgets.ComicKey(context, choice.text().toUpperCase(Texts.locale()),
                    choice.colors());
            key.setOnClickListener(v -> {
                window[0].close();
                if (choice.action() != null) {
                    choice.action().run();
                }
            });
            card.addView(key, Widgets.wide(6, 0));
        }
        window[0] = stage.open(card, null);
        return window[0];
    }

    /**
     * @param stage the window of the app
     * @param title the title
     * @param text  the words
     */
    public static void info(Stage stage, String title, String text) {
        message(stage, title, text, List.of(new Choice(Texts.get("common.ok"), Widgets.PINK_PURPLE, null)));
    }

    /**
     * A short banner over the board that goes away by itself, such as "Lea can't move".
     *
     * @param stage  the window of the app
     * @param title  its big words
     * @param text   the line under them, or {@code null}
     * @param color  the color of the player
     * @param millis how long it stays
     * @param closed told when it goes, or {@code null}
     */
    public static void banner(Stage stage, String title, String text, int color, int millis, Runnable closed) {
        Context context = stage.getContext();
        LinearLayout card = Widgets.column(context);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(new Ui.ComicDrawable(new int[]{Ui.mix(color, Ui.card(), 0.7), Ui.card()}, 16, 2.5f, 4));
        card.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(18), Ui.dp(16));
        card.addView(new ComicLabel(context, title, 26, Ui.mix(color, 0xFF000000, 0.15)).centered(),
                Widgets.wide(0, 2));
        if (text != null && !text.isBlank()) {
            TextView words = Widgets.label(context, text, 14, true, Ui.text());
            words.setGravity(Gravity.CENTER);
            card.addView(words);
        }
        TextView tap = Widgets.label(context, Texts.get("banner.clickShort"), 11, false, Ui.muted());
        tap.setGravity(Gravity.CENTER);
        card.addView(tap, Widgets.wide(4, 0));
        Stage.Window[] window = new Stage.Window[1];
        Runnable close = () -> {
            if (window[0] != null && window[0].isOpen()) {
                window[0].close();
                if (closed != null) {
                    closed.run();
                }
            }
        };
        card.setClickable(true);
        card.setOnClickListener(v -> close.run());
        window[0] = stage.open(card, close);
        MAIN.postDelayed(close, millis);
    }

    // ------------------------------------------------------------------ continue a saved game

    /**
     * The card of a saved game, as in the computer game: who plays, the level and when it was saved, with CONTINUE
     * and BACK.
     *
     * @param stage    the window of the app
     * @param players  the players' names, in turn order
     * @param level    the level
     * @param when     when it was saved, in words
     * @param go       continues it
     */
    public static void continueGame(Stage stage, List<String> players, Game.Level level, String when, Runnable go) {
        Context context = stage.getContext();
        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, Texts.upper("save.continue.title"), 28), Widgets.wide(0, 6));
        TextView names = Widgets.label(context, String.join("  " + Texts.get("save.continue.vs") + "  ", players), 17,
                true, Ui.text());
        names.setGravity(Gravity.CENTER);
        card.addView(names, Widgets.wide(4, 4));
        TextView about = Widgets.label(context, Texts.level(level) + "  |  " + when, 14, false, Ui.muted());
        about.setGravity(Gravity.CENTER);
        card.addView(about, Widgets.wide(0, 10));
        Stage.Window[] window = new Stage.Window[1];
        Widgets.ComicKey yes = new Widgets.ComicKey(context, Texts.upper("save.continue.go"), Widgets.GREEN);
        yes.setOnClickListener(v -> {
            window[0].close();
            go.run();
        });
        Widgets.ComicKey back = new Widgets.ComicKey(context, Texts.upper("save.continue.back"), Widgets.CYAN_BLUE);
        back.setOnClickListener(v -> window[0].close());
        card.addView(yes, Widgets.wide(4, 0));
        card.addView(back, Widgets.wide(8, 0));
        window[0] = stage.open(card, null);
    }

    /**
     * @param context the app
     * @param width   its width in dp, or MATCH_PARENT
     * @return a thin line between parts of a card
     */
    static View divider(Context context, int width) {
        View line = new View(context);
        line.setBackgroundColor(Ui.isDark() ? 0x33FFFFFF : 0xFFE6DDF7);
        line.setLayoutParams(new LinearLayout.LayoutParams(width, Ui.dp(1.5f)));
        return line;
    }

    /** @return layout values for a view that fills the width */
    static ViewGroup.LayoutParams fill() {
        return new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }
}
