package view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import model.Awards;
import model.Game;
import model.GameStats;
import model.Player;
import model.Question;

/**
 * The end of a match on a phone, as in the approved phone mock-up: the VICTORY! burst with its rays (or NO WINNER!
 * for a game that was quit), the facts of the game, the podium with the panthers, the short table, and the keys:
 * WHO ATE WHO, GAME STATS, AWARDS!, REVIEW THE QUESTIONS, MAIN MENU, GAME HISTORY and NEW GAME.
 */
public final class GameOverScreen extends ScrollView {

    /** Told which key the user pressed. */
    public interface Listener {
        void menuChosen();

        void historyChosen();

        void newGameChosen();
    }

    private final Stage stage;
    private final Game.State game;

    /**
     * @param context  the app
     * @param stage    the window of the app, for the windows over this screen
     * @param game     the finished match
     * @param gameId   its number
     * @param saved    {@code true} if it was saved to the game history
     * @param listener told which key the user pressed
     */
    public GameOverScreen(Context context, Stage stage, Game.State game, int gameId, boolean saved,
                          Listener listener) {
        super(context);
        this.stage = stage;
        this.game = game;
        setFillViewport(true);
        LinearLayout column = Widgets.column(context);
        column.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(14), Ui.dp(24));
        boolean noWinner = game.ranking().isEmpty() || game.wasQuitEarly() && game.ranking().isEmpty();
        column.addView(new Burst(context, Texts.upper(noWinner ? "over.noWinner" : "over.victory")),
                Widgets.wide(0, 4));
        String level = Texts.level(game.level());
        String line;
        if (game.winningTeam().isPresent()) {
            int team = game.winningTeam().get();
            line = Texts.get("over.teamWins", Texts.get("teams.color." + game.teamColor(team).name()), level);
        } else if (noWinner) {
            line = Texts.get("over.nobodyFinished", level);
        } else if (game.wasQuitEarly()) {
            line = Texts.get("over.winsQuit", game.ranking().get(0).name(), level);
        } else {
            line = Texts.get("over.winsLevel", game.ranking().get(0).name(), level);
        }
        TextView winner = Widgets.label(context, line, 17, true, Ui.text());
        winner.setGravity(Gravity.CENTER);
        column.addView(winner, Widgets.wide(0, 8));
        Duration time = game.elapsed();
        LinearLayout chips = Widgets.row(context);
        chips.setGravity(Gravity.CENTER);
        chips.addView(chip(context, Texts.get("over.chip.level"), level));
        chips.addView(chip(context, Texts.get("over.chip.time"), String.format(Locale.ROOT, "%d:%02d",
                time.toMinutes(), time.getSeconds() % 60)));
        chips.addView(chip(context, Texts.get("over.chip.players"), String.valueOf(game.players().size())));
        chips.addView(chip(context, Texts.get("over.chip.game"), "#" + gameId));
        column.addView(chips, Widgets.wide(0, 4));
        TextView savedLine = Widgets.label(context, saved ? Texts.get("over.savedShort")
                : Texts.get("over.quitNotSaved"), 12, false, Ui.muted());
        savedLine.setGravity(Gravity.CENTER);
        column.addView(savedLine, Widgets.wide(0, 8));
        column.addView(new Podium(context), Widgets.wide(0, 8));
        column.addView(table(context), Widgets.wide(0, 12));

        LinearLayout keys = Widgets.column(context);
        LinearLayout pair = Widgets.row(context);
        Widgets.ComicKey eaten = new Widgets.ComicKey(context, Texts.upper("over.whoAteWho"), Widgets.RED);
        eaten.setOnClickListener(v -> whoAteWho());
        Widgets.ComicKey stats = new Widgets.ComicKey(context, Texts.upper("over.gameStats"), Widgets.PINK_PURPLE);
        stats.setOnClickListener(v -> gameStats());
        pair.addView(eaten, Widgets.share(1));
        LinearLayout.LayoutParams statsParams = Widgets.share(1);
        statsParams.setMarginStart(Ui.dp(8));
        pair.addView(stats, statsParams);
        keys.addView(pair, Widgets.wide(0, 8));
        Widgets.ComicKey awards = new Widgets.ComicKey(context, Texts.get("awards.button"), Widgets.GOLD);
        awards.setOnClickListener(v -> awards());
        keys.addView(awards, Widgets.wide(0, 8));
        if (!game.stats().answers().isEmpty()) {
            Widgets.ComicKey review = new Widgets.ComicKey(context, Texts.upper("review.button"), Widgets.TEAL);
            review.setOnClickListener(v -> review(0));
            keys.addView(review, Widgets.wide(0, 8));
        }
        LinearLayout bottom = Widgets.row(context);
        Widgets.ComicKey menu = new Widgets.ComicKey(context, Texts.upper("over.bar.menu"), Widgets.GREEN).size(46, 18);
        menu.setOnClickListener(v -> listener.menuChosen());
        Widgets.ComicKey history = new Widgets.ComicKey(context, Texts.upper("over.bar.history"), Widgets.ORANGE_GOLD)
                .size(46, 18);
        history.setOnClickListener(v -> listener.historyChosen());
        bottom.addView(menu, Widgets.share(1));
        LinearLayout.LayoutParams historyParams = Widgets.share(1);
        historyParams.setMarginStart(Ui.dp(8));
        bottom.addView(history, historyParams);
        keys.addView(bottom, Widgets.wide(0, 8));
        Widgets.ComicKey again = new Widgets.ComicKey(context, Texts.upper("menu.newGame"), Widgets.CYAN_BLUE);
        again.setOnClickListener(v -> listener.newGameChosen());
        keys.addView(again);
        column.addView(keys);
        addView(column, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private static View chip(Context context, String name, String value) {
        TextView chip = Widgets.label(context, name.toUpperCase(Texts.locale()) + "  " + value, 12, true, Ui.text());
        chip.setPadding(Ui.dp(8), Ui.dp(3), Ui.dp(8), Ui.dp(4));
        chip.setBackground(GameWindows.rounded(Ui.card(), Ui.ink()));
        LinearLayout.LayoutParams params = Widgets.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(Ui.dp(3), 0, Ui.dp(3), 0);
        chip.setLayoutParams(params);
        return chip;
    }

    /** @return every player from the first place down, the unfinished ones after the ranking */
    private List<Player> order() {
        List<Player> order = new ArrayList<>(game.ranking());
        List<Player> rest = new ArrayList<>(game.players());
        rest.removeAll(order);
        rest.sort((a, b) -> b.finishedCount() - a.finishedCount());
        order.addAll(rest);
        return order;
    }

    private View table(Context context) {
        LinearLayout card = Widgets.card(context);
        LinearLayout head = Widgets.row(context);
        head.setBackground(GameWindows.rounded(Ui.isDark() ? 0xFF3A3070 : 0xFFE6DDF7, 0x00000000));
        head.setPadding(Ui.dp(6), Ui.dp(4), Ui.dp(6), Ui.dp(4));
        String[] names = {Texts.get("over.col.place"), Texts.get("over.col.player"), Texts.get("over.col.home"),
                Texts.get("over.col.chomps"), Texts.get("over.col.gotEaten")};
        float[] shares = {0.8f, 2f, 0.9f, 1f, 1.1f};
        for (int i = 0; i < names.length; i++) {
            head.addView(Widgets.label(context, names[i].toUpperCase(Texts.locale()), 11, true, Ui.muted()),
                    Widgets.share(shares[i]));
        }
        card.addView(head);
        GameStats stats = game.stats();
        int place = 1;
        for (Player player : order()) {
            LinearLayout row = Widgets.row(context);
            row.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(6), Ui.dp(6));
            boolean ranked = game.ranking().contains(player);
            String medal = !ranked ? "-" : place == 1 ? "🥇" : place == 2 ? "🥈" : place == 3 ? "🥉" : "#" + place;
            row.addView(Widgets.label(context, medal, 15, true, Ui.text()), Widgets.share(shares[0]));
            TextView name = Widgets.label(context, player.name(), 15, true, Ui.solid(player.color().rgb()));
            name.setShadowLayer(1.5f, 0, 0, Ui.ink());
            row.addView(name, Widgets.share(shares[1]));
            row.addView(Widgets.label(context, player.finishedCount() + "/4", 14, false, Ui.text()),
                    Widgets.share(shares[2]));
            row.addView(Widgets.label(context, String.valueOf(stats.captures(player)), 14, false, Ui.text()),
                    Widgets.share(shares[3]));
            row.addView(Widgets.label(context, String.valueOf(stats.timesCaptured(player)), 14, false, Ui.text()),
                    Widgets.share(shares[4]));
            card.addView(row);
            if (ranked) {
                place++;
            }
        }
        return card;
    }

    // ------------------------------------------------------------------ windows over the victory

    private void whoAteWho() {
        Context context = getContext();
        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, Texts.upper("over.whoAteWho"), 28), Widgets.wide(0, 4));
        GameStats stats = game.stats();
        boolean anyone = false;
        for (Player eater : game.players()) {
            for (Player victim : game.players()) {
                int times = eater == victim ? 0 : stats.captures(eater, victim);
                if (times > 0) {
                    anyone = true;
                    card.addView(Widgets.label(context, Texts.get("board.burst.ate", eater.name(), victim.name())
                            + "  ×" + times, 16, true, Ui.solid(eater.color().rgb())), Widgets.wide(4, 0));
                }
            }
        }
        if (!anyone) {
            card.addView(new ComicLabel(context, Texts.upper("over.peaceful"), 30, Ui.GREEN).centered(),
                    Widgets.wide(8, 8));
        }
        for (Player player : game.players()) {
            TextView line = Widgets.label(context, player.name() + ": " + Texts.get("over.ateEaten",
                    ate(stats.captures(player)), eaten(stats.timesCaptured(player))), 14, false, Ui.text());
            card.addView(line, Widgets.wide(6, 0));
        }
        closeKey(context, card);
    }

    private static String ate(int n) {
        return n <= 2 ? Texts.get("over.ate." + n) : Texts.get("over.ate.n", n);
    }

    private static String eaten(int n) {
        return n <= 2 ? Texts.get("over.eaten." + n) : Texts.get("over.eaten.n", n);
    }

    private void gameStats() {
        Context context = getContext();
        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, Texts.upper("over.gameStats"), 28), Widgets.wide(0, 6));
        GameStats stats = game.stats();
        for (Player player : order()) {
            LinearLayout block = Widgets.column(context);
            block.setBackground(GameWindows.rounded(Ui.mix(Ui.solid(player.color().rgb()), Ui.card(), 0.82),
                    Ui.solid(player.color().rgb())));
            block.setPadding(Ui.dp(10), Ui.dp(8), Ui.dp(10), Ui.dp(8));
            block.addView(new ComicLabel(context, player.name(), 22, Ui.solid(player.color().rgb())));
            String[][] facts = {
                    {Texts.get("over.col.home"), player.finishedCount() + "/4"},
                    {Texts.get("over.col.chomps"), String.valueOf(stats.captures(player))},
                    {Texts.get("over.col.gotEaten"), String.valueOf(stats.timesCaptured(player))},
                    {Texts.get("over.col.quizRight"), String.valueOf(stats.questionsRight(player))},
                    {Texts.get("over.col.quizWrong"), String.valueOf(stats.questionsWrong(player))},
                    {Texts.get("over.col.sixes"), String.valueOf(stats.sixes(player))},
                    {Texts.get("over.col.squares"), String.valueOf(stats.squaresWalked(player))},
                    {Texts.get("over.col.surprises"), String.valueOf(stats.surprises(player))}};
            for (String[] fact : facts) {
                LinearLayout row = Widgets.row(context);
                row.addView(Widgets.label(context, fact[0], 14, false, Ui.text()), Widgets.share(1));
                row.addView(Widgets.label(context, fact[1], 14, true, Ui.text()));
                block.addView(row);
            }
            card.addView(block, Widgets.wide(4, 4));
        }
        closeKey(context, card);
    }

    private void awards() {
        Context context = getContext();
        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, Texts.upper("awards.title"), 28), Widgets.wide(0, 6));
        for (Awards.Award award : Awards.of(game.stats(), game.players())) {
            String kind = award.kind().name();
            card.addView(new ComicLabel(context, Texts.get("awards." + kind).toUpperCase(Texts.locale()), 22,
                    Ui.PINK), Widgets.wide(8, 0));
            if (award.winners().isEmpty()) {
                card.addView(Widgets.label(context, "-", 15, true, Ui.text()));
                continue;
            }
            List<String> names = new ArrayList<>();
            award.winners().forEach(p -> names.add(p.name()));
            boolean shared = award.winners().size() > 1;
            String words;
            if (kind.equals("BIG_BRAIN") && award.asked() > 0 && !shared) {
                words = Texts.get("awards.BIG_BRAIN.of", award.value(), award.asked());
            } else if (shared) {
                words = award.value() == 1 ? Texts.get("awards." + kind + ".sharedOne")
                        : Texts.get("awards." + kind + ".shared", award.value());
            } else {
                words = Texts.get("awards." + kind + (award.value() == 1 ? ".one" : ".many"), award.value());
            }
            card.addView(Widgets.label(context, String.join(", ", names) + ": " + words, 15, true, Ui.text()));
        }
        closeKey(context, card);
    }

    private void review(int index) {
        List<Game.Answer> answers = game.stats().answers();
        if (index >= answers.size()) {
            return;
        }
        Context context = getContext();
        Game.Answer answer = answers.get(index);
        Question question = answer.question().in(Texts.language().code());
        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, Texts.upper("review.title"), 28), Widgets.wide(0, 2));
        card.addView(Widgets.label(context, Texts.get("review.count", index + 1, answers.size()), 13, false,
                Ui.muted()));
        card.addView(new ComicLabel(context, Texts.get(answer.wasCorrect() ? "review.shout.right"
                : "review.shout.wrong"), 26, answer.wasCorrect() ? Ui.GREEN : Ui.RED), Widgets.wide(6, 0));
        card.addView(Widgets.label(context, Texts.get(answer.wasCorrect() ? "review.right" : "review.wrong",
                answer.player().name()), 14, true, Ui.text()));
        card.addView(Widgets.label(context, question.text(), 17, true, Ui.text()), Widgets.wide(8, 6));
        for (int i = 0; i < question.answers().size(); i++) {
            GameWindows.AnswerKey key = new GameWindows.AnswerKey(context, (char) ('A' + i),
                    question.answers().get(i), new int[]{0xFF2E9BFF, 0xFFFF4FB8, 0xFFFFB020, 0xFF22C55E}[i % 4]);
            key.setEnabled(false);
            if (i == question.correctIndex()) {
                key.mark(true);
            } else if (i == answer.chosenIndex()) {
                key.mark(false);
            }
            card.addView(key, Widgets.wide(3, 3));
        }
        if (question.explanation() != null && !question.explanation().isBlank()) {
            card.addView(Widgets.label(context, Texts.get("question.explanation", question.explanation()), 14, false,
                    Ui.text()), Widgets.wide(6, 4));
        }
        Stage.Window[] window = new Stage.Window[1];
        if (index + 1 < answers.size()) {
            Widgets.ComicKey next = new Widgets.ComicKey(context, Texts.upper("review.next"), Widgets.PINK_PURPLE);
            next.setOnClickListener(v -> {
                window[0].close();
                review(index + 1);
            });
            card.addView(next, Widgets.wide(8, 0));
        }
        Widgets.ComicKey close = new Widgets.ComicKey(context, Texts.upper("common.close"), Widgets.PINK);
        close.setOnClickListener(v -> window[0].close());
        card.addView(close, Widgets.wide(8, 0));
        window[0] = stage.open(card, null);
    }

    private void closeKey(Context context, LinearLayout card) {
        Stage.Window[] window = new Stage.Window[1];
        Widgets.ComicKey close = new Widgets.ComicKey(context, Texts.upper("common.close"), Widgets.PINK);
        close.setOnClickListener(v -> window[0].close());
        card.addView(close, Widgets.wide(12, 0));
        window[0] = stage.open(card, null);
    }

    // ------------------------------------------------------------------ burst and podium

    /** The comic burst with its rays and VICTORY! (or NO WINNER!) in it. */
    private static final class Burst extends View {
        private final String text;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Burst(Context context, String text) {
            super(context);
            this.text = text;
            setContentDescription(text);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension(MeasureSpec.getSize(widthSpec), Ui.dp(120));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float r = Math.min(getWidth() * 0.46f, getHeight() * 0.62f);
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                Path ray = new Path();
                ray.moveTo(cx, cy);
                ray.lineTo(cx + (float) Math.cos(a - 0.09) * r * 1.6f, cy + (float) Math.sin(a - 0.09) * r);
                ray.lineTo(cx + (float) Math.cos(a + 0.09) * r * 1.6f, cy + (float) Math.sin(a + 0.09) * r);
                ray.close();
                paint.setColor(i % 2 == 0 ? 0x55FFD23F : 0x44FF4FB8);
                canvas.drawPath(ray, paint);
            }
            Path burst = new Path();
            int points = 14;
            for (int i = 0; i < points * 2; i++) {
                double a = Math.PI * i / points;
                float rr = i % 2 == 0 ? r * 0.62f : r * 0.48f;
                float x = cx + (float) Math.cos(a) * rr * 1.7f;
                float y = cy + (float) Math.sin(a) * rr;
                if (i == 0) {
                    burst.moveTo(x, y);
                } else {
                    burst.lineTo(x, y);
                }
            }
            burst.close();
            paint.setColor(0xFFFFD23F);
            canvas.drawPath(burst, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(3));
            paint.setColor(Ui.ink());
            canvas.drawPath(burst, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(Ui.comic(text));
            paint.setTextSize(Ui.dp(40));
            Ui.fit(paint, text, r * 1.7f, Ui.dp(14));
            Paint.FontMetrics fm = paint.getFontMetrics();
            Ui.comicText(canvas, text, cx - paint.measureText(text) / 2, cy - (fm.ascent + fm.descent) / 2, paint,
                    0xFFFFFFFF, Ui.dp(3), Ui.PINK);
        }
    }

    /** The podium: the first three places with their panthers, first in the middle and highest. */
    private final class Podium extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        Podium(Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension(MeasureSpec.getSize(widthSpec), Ui.dp(190));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            List<Player> order = order();
            int[] slots = {1, 0, 2};
            float[] heights = {Ui.dp(70), Ui.dp(50), Ui.dp(36)};
            int[] colors = {0xFFFFD23F, 0xFFD9D9E6, 0xFFF2A65A};
            float w = getWidth() / 3f;
            for (int k = 0; k < 3; k++) {
                int place = slots[k];
                if (place >= order.size()) {
                    continue;
                }
                Player player = order.get(place);
                float left = k * w + Ui.dp(6);
                float right = (k + 1) * w - Ui.dp(6);
                float top = getHeight() - heights[place] - Ui.dp(4);
                RectF step = new RectF(left, top, right, getHeight() - Ui.dp(4));
                Ui.comicBox(canvas, step, Ui.dp(8), new int[]{colors[place]}, Ui.dp(2.4f), Ui.dp(3));
                String number = String.valueOf(place + 1);
                paint.setStyle(Paint.Style.FILL);
                paint.setTypeface(Ui.comic(number));
                paint.setTextSize(Ui.dp(28));
                Ui.comicText(canvas, number, step.centerX() - paint.measureText(number) / 2,
                        step.top + Ui.dp(32), paint, 0xFFFFFFFF, Ui.dp(2.4f), 0);
                Bitmap statue = Ui.statue(Ui.solid(player.color().rgb()));
                float h = Ui.dp(place == 0 ? 96 : 80);
                if (statue != null) {
                    float sw = h * statue.getWidth() / statue.getHeight();
                    paint.setAlpha(255);
                    canvas.drawBitmap(statue, null, new RectF(step.centerX() - sw / 2, top - h, step.centerX() + sw / 2,
                            top + Ui.dp(4)), paint);
                }
                paint.setTypeface(Ui.body(true));
                paint.setTextSize(Ui.dp(13));
                paint.setColor(Ui.text());
                String name = player.name();
                Ui.fit(paint, name, w - Ui.dp(12), Ui.dp(8));
                canvas.drawText(name, step.centerX() - paint.measureText(name) / 2, top - h - Ui.dp(4), paint);
            }
        }
    }
}
