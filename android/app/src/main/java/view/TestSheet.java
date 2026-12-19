package view;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import model.Board;
import model.Game;
import model.Piece;
import model.Player;
import model.Question;
import model.Square;
import model.Surprise;

/**
 * The admin's test panel of a test game, as on the computer's phone screen: it opens as a sheet from the bottom with
 * NEXT ROLL, MOVE A PANTHER, BOARD, QUESTION, SURPRISE, TIMER and END THE GAME NOW, why a choice was refused, and the
 * log. On the board a panther can be taken to any square of its path, its castle or the home, and while BOARD is on a
 * tap changes a square. The panel only passes the admin's choices to its listener, which answers whether the game
 * accepted them.
 */
public final class TestSheet implements BoardView.TestEdits {

    /** Told the admin's choices; each answers {@code true} if the game carried it out. */
    public interface Listener {
        boolean nextRollChosen(int step, int multiplier);

        boolean placeChosen(Piece piece, int progress);

        boolean moveChosen(Piece piece, int steps);

        boolean homeChosen(Piece piece);

        boolean squareChosen(Square square, Square.Type type, Game.Level questionLevel);

        boolean questionChosen(Game.Level difficulty, Question.Topic topic);

        boolean surpriseChosen(Surprise surprise);

        boolean finishChosen();

        boolean timerSwitched(boolean on);

        boolean turnTimeChosen(int seconds);

        boolean timeLeftChosen(int seconds);

        boolean timerPauseChosen(boolean pause);

        boolean timeOutChosen();
    }

    /** A kind of square the admin can put on the board. */
    private record SquareKind(Square.Type type, Game.Level level) {
        String text() {
            return type == Square.Type.QUESTION ? Texts.get("test.kind.QUESTION", Texts.level(level))
                    : Texts.get("test.kind." + type.name());
        }
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final Integer[] TURN_SECONDS = {10, 20, 30, 45, 60, 90, 120};

    private final Game.State game;
    private final Listener listener;
    private final List<String[]> log = new ArrayList<>();
    private boolean editing;
    private SquareKind kind;
    private String problem = "";
    private boolean timerPaused;
    // The choices kept from one opening of the sheet to the next.
    private int step = 1;
    private int boost = 1;
    private int playerIndex;
    private int pantherNumber = 1;
    private int walk = 3;
    private int putOn = 6;
    private Game.Level questionLevel = Game.Level.MEDIUM;
    private Question.Topic topic;
    private Surprise surprise = Surprise.values()[0];
    private int turnSeconds = Game.TURN_TIME_LIMIT_SECONDS;
    private int secondsLeft = 5;

    /**
     * @param game     the test game
     * @param listener told the admin's choices
     */
    public TestSheet(Game.State game, Listener listener) {
        this.game = game;
        this.listener = listener;
        List<SquareKind> kinds = kinds();
        kind = kinds.get(0);
        add("TEST", Ui.PURPLE, Texts.get("test.log.started", Texts.level(game.level()), game.players().size()));
    }

    private List<SquareKind> kinds() {
        List<SquareKind> kinds = new ArrayList<>();
        if (game.level().questionSquares() > 0) {
            for (Game.Level difficulty : Game.Level.values()) {
                kinds.add(new SquareKind(Square.Type.QUESTION, difficulty));
            }
            kinds.add(new SquareKind(Square.Type.SURPRISE, null));
        }
        kinds.add(new SquareKind(Square.Type.STAR, null));
        kinds.add(new SquareKind(Square.Type.REGULAR, null));
        return kinds;
    }

    /**
     * Adds a line to the log.
     *
     * @param tag   its short tag
     * @param color the color of the tag
     * @param text  what happened
     */
    public void add(String tag, int color, String text) {
        log.add(0, new String[]{tag, String.valueOf(color), LocalTime.now().format(TIME) + "  " + text});
        if (log.size() > 60) {
            log.remove(log.size() - 1);
        }
    }

    private void refused(String text) {
        problem = text;
        add(Texts.get("test.tag.NO"), Ui.RED, text);
    }

    /** Tells the admin that the game refused the last choice. */
    public void showRefused() {
        refused(Texts.get("test.refused"));
    }

    /** Tells the admin that this square keeps its kind. */
    public void showSquareFixed() {
        refused(Texts.get("test.squareFixed"));
    }

    // ------------------------------------------------------------------ the board

    @Override
    public void pantherDropped(Piece piece, Square square, boolean inCastle) {
        problem = "";
        if (inCastle) {
            if (listener.placeChosen(piece, Piece.IN_CASTLE)) {
                add("PUT", Ui.PINK, Texts.get("test.log.placed", piece.owner().name(), piece.number(),
                        Texts.get("test.castle")));
            }
            return;
        }
        int progress = square == null ? -2 : piece.path().indexOf(square);
        if (progress == piece.lastIndex()) {
            if (listener.homeChosen(piece)) {
                add("PUT", Ui.PINK, Texts.get("test.log.home", piece.owner().name(), piece.number()));
            }
        } else if (progress < 0) {
            refused(Texts.get("test.notOnPath", piece.owner().name(), piece.number()));
        } else if (listener.placeChosen(piece, progress)) {
            add("PUT", Ui.PINK, Texts.get("test.log.placed", piece.owner().name(), piece.number(), progress));
        }
    }

    @Override
    public void squareClicked(Square square) {
        if (!editing) {
            return;
        }
        problem = "";
        if (listener.squareChosen(square, kind.type(), kind.level())) {
            add("BOARD", 0xFFFFD23F, Texts.get("test.log.square", kind.text()));
        }
    }

    // ------------------------------------------------------------------ the sheet

    /**
     * Builds the sheet as it is now; it is built again each time it opens.
     *
     * @param context the app
     * @param reopen  opens the sheet again after a choice, so it shows the new state
     * @return the sheet
     */
    public View build(Context context, Runnable reopen) {
        LinearLayout sheet = Widgets.column(context);
        sheet.setBackground(new Ui.ComicDrawable(new int[]{Ui.card()}, 18, 2.5f, 0));
        sheet.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(18));
        LinearLayout column = Widgets.column(context);
        column.addView(new Widgets.Title(context, Texts.upper("test.title"), 26), Widgets.wide(0, 8));

        // NEXT ROLL
        LinearLayout roll = box(context, Texts.get("test.nextRoll"));
        List<Integer> faces = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            faces.add(i);
        }
        roll.addView(choice(context, Texts.get("test.step"), faces, step, v -> step = v));
        int boostFaces = game.nextRollMultiplierFaces();
        if (boostFaces > 0) {
            List<Integer> boosts = new ArrayList<>();
            for (int i = 1; i <= boostFaces; i++) {
                boosts.add(i);
            }
            boost = Math.min(boost, boostFaces);
            roll.addView(choice(context, game.level().multiplierDieName(), boosts, boost, v -> boost = v));
        }
        roll.addView(key(context, Texts.upper("test.set"), Widgets.PURPLE, () -> {
            int multiplier = boostFaces > 0 ? boost : 0;
            if (listener.nextRollChosen(step, multiplier)) {
                add("SET", Ui.PURPLE, Texts.get("test.log.rollSet", step, multiplier > 0 ? "×" + multiplier : ""));
                return true;
            }
            return false;
        }, reopen));
        column.addView(roll, Widgets.wide(0, 10));

        // MOVE A PANTHER
        LinearLayout move = box(context, Texts.get("test.place"));
        List<Integer> players = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (int i = 0; i < game.players().size(); i++) {
            players.add(i);
            names.add(game.players().get(i).name());
        }
        playerIndex = Math.min(playerIndex, players.size() - 1);
        move.addView(choice(context, Texts.get("test.player"), players, names, playerIndex, v -> playerIndex = v));
        move.addView(choice(context, Texts.get("test.panther"), List.of(1, 2, 3, 4), pantherNumber,
                v -> pantherNumber = v));
        move.addView(stepper(context, Texts.get("test.walk"), Texts.get("test.walkUnit"), walk, -20, 60,
                v -> walk = v));
        move.addView(key(context, Texts.upper("test.move"), Widgets.CYAN_BLUE, () -> {
            Piece piece = piece();
            if (piece.owner() != game.currentPlayer()) {
                refused(Texts.get("test.moveTurnOnly", game.currentPlayer().name()));
                return false;
            }
            return listener.moveChosen(piece, walk);
        }, reopen));
        move.addView(stepper(context, Texts.get("test.putOn"), Texts.get("test.putUnit"), putOn, -1, 200,
                v -> putOn = v));
        move.addView(key(context, Texts.upper("test.put"), Widgets.PINK, () -> {
            Piece piece = piece();
            if (listener.placeChosen(piece, putOn)) {
                add("PUT", Ui.PINK, Texts.get("test.log.placed", piece.owner().name(), piece.number(),
                        putOn == Piece.IN_CASTLE ? Texts.get("test.castle") : String.valueOf(putOn)));
                return true;
            }
            return false;
        }, reopen));
        move.addView(note(context, Texts.get("test.tip.put")));
        column.addView(move, Widgets.wide(0, 10));

        // BOARD
        LinearLayout board = box(context, Texts.get("test.board"));
        List<SquareKind> kinds = kinds();
        List<String> kindNames = new ArrayList<>();
        for (SquareKind each : kinds) {
            kindNames.add(each.text());
        }
        board.addView(choice(context, Texts.get("test.boardKind"), kinds, kindNames,
                kinds.contains(kind) ? kind : kinds.get(0), v -> kind = v));
        LinearLayout editRow = Widgets.row(context);
        editRow.setGravity(Gravity.CENTER_VERTICAL);
        editRow.addView(Widgets.label(context, Texts.get("test.boardEdit"), 14, true, Ui.text()), Widgets.share(1));
        Widgets.Switch onOff = new Widgets.Switch(context, editing);
        onOff.setContentDescription(Texts.get("test.boardEdit"));
        onOff.setListener(on -> editing = on);
        editRow.addView(onOff);
        board.addView(editRow, Widgets.wide(6, 0));
        board.addView(note(context, Texts.get("test.boardHint")));
        column.addView(board, Widgets.wide(0, 10));

        // QUESTION
        boolean questions = game.level().questionSquares() > 0;
        LinearLayout question = box(context, Texts.get("test.question"));
        List<String> levelNames = new ArrayList<>();
        for (Game.Level each : Game.Level.values()) {
            levelNames.add(Texts.level(each));
        }
        question.addView(choice(context, null, List.of(Game.Level.values()), levelNames, questionLevel,
                v -> questionLevel = v));
        // The topics by their place in the list; the first place is any topic.
        List<Integer> topics = new ArrayList<>();
        List<String> topicNames = new ArrayList<>();
        topics.add(0);
        topicNames.add(Texts.get("test.anyTopic"));
        for (Question.Topic each : Question.Topic.values()) {
            topics.add(each.ordinal() + 1);
            topicNames.add(Texts.get("topic." + each));
        }
        question.addView(choice(context, null, topics, topicNames, topic == null ? 0 : topic.ordinal() + 1,
                v -> topic = v == 0 ? null : Question.Topic.values()[v - 1]));
        View ask = key(context, Texts.upper("test.ask"), Widgets.CYAN_BLUE,
                () -> listener.questionChosen(questionLevel, topic), reopen);
        ask.setEnabled(questions);
        ask.setAlpha(questions ? 1f : 0.45f);
        question.addView(ask);
        if (!questions) {
            question.addView(note(context, Texts.get("test.easyHasNone")));
        }
        column.addView(question, Widgets.wide(0, 10));

        // SURPRISE
        LinearLayout surprises = box(context, Texts.get("test.surprise"));
        List<Surprise> kindsOfSurprise = List.of(Surprise.values());
        List<String> surpriseNames = new ArrayList<>();
        for (Surprise each : kindsOfSurprise) {
            surpriseNames.add(Texts.get("surprise.title." + each.name()));
        }
        surprises.addView(choice(context, null, kindsOfSurprise, surpriseNames, surprise, v -> surprise = v));
        View show = key(context, Texts.upper("test.draw"), Widgets.PINK, () -> listener.surpriseChosen(surprise),
                reopen);
        show.setEnabled(questions);
        show.setAlpha(questions ? 1f : 0.45f);
        surprises.addView(show);
        column.addView(surprises, Widgets.wide(0, 10));

        // TIMER
        LinearLayout timer = box(context, Texts.get("test.timer"));
        LinearLayout timerRow = Widgets.row(context);
        timerRow.setGravity(Gravity.CENTER_VERTICAL);
        timerRow.addView(Widgets.label(context, Texts.get("test.timerOnOff"), 14, true, Ui.text()),
                Widgets.share(1));
        Widgets.Switch timerSwitch = new Widgets.Switch(context, timerOn);
        timerSwitch.setContentDescription(Texts.get("test.timerOnOff"));
        timerSwitch.setListener(on -> {
            if (listener.timerSwitched(on)) {
                timerOn = on;
                add("TIMER", Ui.BLUE, Texts.get(on ? "test.log.timerOn" : "test.log.timerOff"));
            }
        });
        timerRow.addView(timerSwitch);
        timer.addView(timerRow);
        timer.addView(choice(context, Texts.get("test.timerTurn"), List.of(TURN_SECONDS), turnSeconds,
                v -> turnSeconds = v));
        timer.addView(key(context, Texts.upper("test.set"), Widgets.PURPLE, () -> {
            if (listener.turnTimeChosen(turnSeconds)) {
                add("TIMER", Ui.BLUE, Texts.get("test.log.timerTurn", turnSeconds));
                return true;
            }
            return false;
        }, reopen));
        timer.addView(stepper(context, Texts.get("test.timerLeft"), Texts.get("test.timerLeftUnit"), secondsLeft, 1,
                120, v -> secondsLeft = v));
        timer.addView(key(context, Texts.upper("test.set"), Widgets.PURPLE, () -> {
            if (listener.timeLeftChosen(secondsLeft)) {
                add("TIMER", Ui.BLUE, Texts.get("test.log.timerLeft", secondsLeft));
                return true;
            }
            return false;
        }, reopen));
        LinearLayout timerKeys = Widgets.row(context);
        View pause = key(context, Texts.upper(timerPaused ? "test.timerResume" : "test.timerPause"),
                Widgets.CYAN_BLUE, () -> {
                    boolean wanted = !timerPaused;
                    if (listener.timerPauseChosen(wanted)) {
                        timerPaused = wanted;
                        add("TIMER", Ui.BLUE, Texts.get(wanted ? "test.log.timerPaused" : "test.log.timerResumed"));
                        return true;
                    }
                    return false;
                }, reopen);
        timerKeys.addView(pause, Widgets.share(1));
        View timeOut = key(context, Texts.upper("test.timeOut"), Widgets.ORANGE_GOLD, () -> {
            if (listener.timeOutChosen()) {
                add("TIMER", Ui.BLUE, Texts.get("test.log.timeOut"));
                return true;
            }
            return false;
        }, reopen);
        LinearLayout.LayoutParams gap = Widgets.share(1);
        gap.setMarginStart(Ui.dp(8));
        timerKeys.addView(timeOut, gap);
        timer.addView(timerKeys, Widgets.wide(6, 0));
        column.addView(timer, Widgets.wide(0, 10));

        // END THE GAME NOW, why the last choice was refused, and the log.
        column.addView(key(context, Texts.upper("test.finish"), Widgets.RED, listener::finishChosen, reopen),
                Widgets.wide(0, 8));
        if (!problem.isEmpty()) {
            column.addView(Widgets.label(context, problem, 13, true, Ui.RED), Widgets.wide(0, 8));
        }
        LinearLayout logBox = box(context, Texts.get("test.log"));
        for (int i = 0; i < Math.min(12, log.size()); i++) {
            String[] entry = log.get(i);
            LinearLayout line = Widgets.row(context);
            TextView tag = Widgets.label(context, entry[0], 11, true, 0xFFFFFFFF);
            tag.setPadding(Ui.dp(6), Ui.dp(2), Ui.dp(6), Ui.dp(2));
            tag.setBackground(GameWindows.rounded(Integer.parseInt(entry[1]), Ui.ink()));
            line.addView(tag);
            TextView words = Widgets.label(context, entry[2], 12, false, Ui.text());
            LinearLayout.LayoutParams wordsParams = Widgets.share(1);
            wordsParams.setMarginStart(Ui.dp(8));
            line.addView(words, wordsParams);
            logBox.addView(line, Widgets.wide(2, 2));
        }
        column.addView(logBox);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(column);
        int tall = (int) (context.getResources().getDisplayMetrics().heightPixels * 0.68f);
        sheet.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, tall));
        sheet.setLayoutDirection(Texts.language().isRightToLeft() ? View.LAYOUT_DIRECTION_RTL
                : View.LAYOUT_DIRECTION_LTR);
        return sheet;
    }

    /** {@code true} while the turn timer of the test game counts. */
    private boolean timerOn;

    /** @param on {@code true} while the turn timer of the test game counts */
    public void setTimerOn(boolean on) {
        timerOn = on;
    }

    private Piece piece() {
        Player player = game.players().get(playerIndex);
        return player.pieces().get(Math.max(0, Math.min(player.pieces().size() - 1, pantherNumber - 1)));
    }

    // ------------------------------------------------------------------ parts of the sheet

    private static LinearLayout box(Context context, String title) {
        LinearLayout box = Widgets.card(context);
        box.addView(new ComicLabel(context, title.toUpperCase(Texts.locale()), 19, Ui.PURPLE), Widgets.wide(0, 4));
        return box;
    }

    private static TextView note(Context context, String text) {
        return Widgets.label(context, text, 12, false, Ui.muted());
    }

    private static <T> View choice(Context context, String name, List<T> values, T chosen,
                                   java.util.function.Consumer<T> changed) {
        List<String> names = new ArrayList<>();
        for (T value : values) {
            names.add(String.valueOf(value));
        }
        return choice(context, name, values, names, chosen, changed);
    }

    private static <T> View choice(Context context, String name, List<T> values, List<String> names, T chosen,
                                   java.util.function.Consumer<T> changed) {
        LinearLayout row = Widgets.column(context);
        if (name != null) {
            row.addView(Widgets.label(context, name, 14, true, Ui.text()));
        }
        // A list that has no value for "none" chooses its first value.
        T start = values.contains(chosen) ? chosen : values.get(0);
        Widgets.Choice<T> keys = new Widgets.Choice<>(context, values, names, start);
        keys.setListener(changed::accept);
        android.widget.HorizontalScrollView scroll = new android.widget.HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.addView(keys);
        row.addView(scroll, Widgets.wide(4, 6));
        return row;
    }

    /** A number with - and + keys beside it. */
    private static View stepper(Context context, String name, String unit, int value, int min, int max,
                                java.util.function.IntConsumer changed) {
        LinearLayout row = Widgets.row(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(Widgets.label(context, name, 14, true, Ui.text()), Widgets.share(1));
        int[] now = {value};
        TextView number = Widgets.pill(context, String.valueOf(value), false);
        TextView minus = Widgets.pill(context, "−", false);
        TextView plus = Widgets.pill(context, "+", false);
        minus.setOnClickListener(v -> {
            now[0] = Math.max(min, now[0] - 1);
            number.setText(String.valueOf(now[0]));
            changed.accept(now[0]);
        });
        plus.setOnClickListener(v -> {
            now[0] = Math.min(max, now[0] + 1);
            number.setText(String.valueOf(now[0]));
            changed.accept(now[0]);
        });
        row.addView(minus);
        LinearLayout.LayoutParams middle = Widgets.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        middle.setMargins(Ui.dp(6), 0, Ui.dp(6), 0);
        row.addView(number, middle);
        row.addView(plus);
        TextView units = Widgets.label(context, unit, 12, false, Ui.muted());
        LinearLayout.LayoutParams after = Widgets.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        after.setMarginStart(Ui.dp(6));
        row.addView(units, after);
        LinearLayout block = Widgets.column(context);
        block.addView(row, Widgets.wide(4, 4));
        return block;
    }

    /**
     * A comic key that carries out a choice, then shows the sheet again with the new state.
     *
     * @param choice the choice; answers {@code true} if the game carried it out
     */
    private View key(Context context, String text, int[] colors, java.util.function.BooleanSupplier choice,
                     Runnable reopen) {
        Widgets.ComicKey key = new Widgets.ComicKey(context, text, colors).size(40, 17);
        key.setOnClickListener(v -> {
            problem = "";
            choice.getAsBoolean();
            reopen.run();
        });
        LinearLayout holder = Widgets.column(context);
        holder.addView(key, Widgets.wide(4, 4));
        return holder;
    }
}
