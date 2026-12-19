package view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import model.Dice;
import model.Game;
import model.Move;
import model.Piece;
import model.Player;
import model.Question;

/**
 * The game screen on a phone, as in the approved phone mock-up: MEDIUM GAME, the game number and MENU on top; the
 * round, time, squares and dice as small tags; the player card of the player on turn with the turn order; the board
 * with its zoom keys; 2D, 3D and First person; what to do now and GAME ACTIONS; the dice with ROLL DICE; and MOVE
 * PANTHER. A tap picks a glowing panther (the flat board comes close on it) and MOVE PANTHER moves it.
 * The screen shows the match and tells its controller what the user does; it never changes the match itself.
 */
public final class GameScreen extends FrameLayout implements Game.Listener {

    /** Told what the user does on the game screen. */
    public interface Listener {
        void rollRequested();

        void pieceChosen(Piece piece);

        void rulesRequested();

        void settingsRequested();

        void quitRequested();

        void takeBackRequested();

        void noticeClosed();

        void viewChanged(BoardView.ViewMode mode);
    }

    private final Stage stage;
    private final Game.State game;
    private final int gameId;
    private Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());

    private final TextView roundTag;
    private final TextView eliminationTag;
    private final PlayerCard playerCard;
    private final BoardView board;
    private final TextView prompt;
    private final DiceView dice;
    private final Widgets.ComicKey roll;
    private final Widgets.ComicKey move;
    private final List<TextView> viewKeys = new ArrayList<>();
    private Piece picked;
    private boolean computerPlaying;
    private boolean momentsOn = true;
    private boolean bloodDrawn;
    private boolean showingMoment;
    private final List<Runnable> idleTasks = new ArrayList<>();
    private final List<String[]> log = new ArrayList<>();
    private Game.TurnTimer timer;
    private boolean timerOn = true;
    private int stepMillis = 150;
    private final Runnable clock = new Runnable() {
        @Override
        public void run() {
            refreshTags();
            playerCard.invalidate();
            main.postDelayed(this, 500);
        }
    };

    /**
     * @param context  the app
     * @param stage    the window of the app, for the windows over the game
     * @param game     the match to show
     * @param gameId   its number in the game history
     * @param listener told what the user does
     */
    public GameScreen(Context context, Stage stage, Game.State game, int gameId, Listener listener) {
        super(context);
        this.stage = stage;
        this.game = game;
        this.gameId = gameId;
        this.listener = listener;

        LinearLayout column = Widgets.column(context);
        column.setPadding(Ui.dp(10), Ui.dp(8), Ui.dp(10), Ui.dp(10));

        // The top line: the level, the game number and MENU.
        LinearLayout top = Widgets.row(context);
        TextView level = Widgets.pill(context, Texts.get("hud.title", Texts.level(game.level()))
                .toUpperCase(Texts.locale()), true);
        Widgets.stylePill(level, true, 0xFFFFE08A);
        level.setTypeface(Ui.comic(level.getText().toString()));
        level.setTextSize(17);
        top.addView(level);
        TextView number = Widgets.pill(context, Texts.get("game.id", gameId), false);
        number.setTypeface(Ui.comic("GAME"));
        number.setTextSize(17);
        LinearLayout.LayoutParams numberParams = Widgets.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        numberParams.setMarginStart(Ui.dp(8));
        top.addView(number, numberParams);
        top.addView(Widgets.filler(context));
        TextView menu = Widgets.pill(context, "≡ " + Texts.upper("game.phone.menuKey"), false);
        menu.setTypeface(Ui.comic("MENU"));
        menu.setTextSize(17);
        menu.setContentDescription(Texts.get("game.phone.menu"));
        menu.setOnClickListener(v -> openMenu());
        top.addView(menu);
        if (game.isTestGame()) {
            // The strip of a test game, as on the computer: it is not saved to the history.
            TextView banner = Widgets.label(context, Texts.get("test.banner"), 13, true, 0xFFFFFFFF);
            banner.setGravity(android.view.Gravity.CENTER);
            banner.setPadding(Ui.dp(8), Ui.dp(4), Ui.dp(8), Ui.dp(4));
            banner.setBackground(new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{0xFFFF4FB8, 0xFF8B5CF6, 0xFF2CE5FF}));
            column.addView(banner, Widgets.wide(0, 6));
        }
        column.addView(top);

        // The small tags.
        LinearLayout tags = Widgets.row(context);
        roundTag = tag(context, "");
        tags.addView(roundTag);
        String dieName = game.level().multiplierDieName();
        tags.addView(tag(context, Texts.get("hud.squares", game.board().sharedTrack().size())), tagParams());
        tags.addView(tag(context, dieName.isEmpty() ? Texts.get("hud.stepDie") : Texts.get("hud.stepAnd", dieName)),
                tagParams());
        column.addView(tags, Widgets.wide(6, 6));
        eliminationTag = tag(context, "");
        eliminationTag.setVisibility(game.mode() == Game.Mode.ELIMINATION ? VISIBLE : GONE);
        column.addView(eliminationTag, Widgets.wide(0, 6));

        playerCard = new PlayerCard(context);
        column.addView(playerCard, Widgets.wide(0, 8));

        // The board with its zoom keys.
        FrameLayout boardHolder = new FrameLayout(context);
        board = new BoardView(context);
        board.setGame(game);
        board.setListener(this::pieceTapped);
        boardHolder.addView(board, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout zoomKeys = Widgets.column(context);
        Widgets.RoundKey plus = new Widgets.RoundKey(context, null, "+", Ui.card(), 34);
        plus.setContentDescription(Texts.get("game.zoomIn"));
        plus.setOnClickListener(v -> board.setZoom(board.zoom() * 1.25f));
        Widgets.RoundKey minus = new Widgets.RoundKey(context, null, "−", Ui.card(), 34);
        minus.setContentDescription(Texts.get("game.zoomOut"));
        minus.setOnClickListener(v -> board.setZoom(board.zoom() / 1.25f));
        zoomKeys.addView(plus);
        zoomKeys.addView(Widgets.space(context, 6));
        zoomKeys.addView(minus);
        FrameLayout.LayoutParams zoomParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
        zoomParams.setMargins(0, 0, Ui.dp(2), Ui.dp(4));
        boardHolder.addView(zoomKeys, zoomParams);
        column.addView(boardHolder, Widgets.wide(0, 6));

        // 2D, 3D and First person.
        LinearLayout views = Widgets.row(context);
        for (BoardView.ViewMode mode : BoardView.ViewMode.values()) {
            TextView key = Widgets.pill(context, Texts.get("game.view." + mode.name()), mode == BoardView.ViewMode.FLAT);
            key.setOnClickListener(v -> setViewMode(mode, true));
            LinearLayout.LayoutParams params = Widgets.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMarginEnd(Ui.dp(8));
            views.addView(key, params);
            viewKeys.add(key);
        }
        column.addView(views, Widgets.wide(2, 8));

        // What to do now, and GAME ACTIONS.
        LinearLayout doRow = Widgets.row(context);
        prompt = Widgets.label(context, "", 14, true, Ui.text());
        prompt.setGravity(Gravity.CENTER);
        prompt.setBackground(new Ui.ComicDrawable(new int[]{Ui.isDark() ? 0xFF1F4A33 : 0xFFD6F5E0}, 14, 2.2f, 3));
        prompt.setPadding(Ui.dp(10), Ui.dp(8), Ui.dp(12), Ui.dp(11));
        prompt.setMinHeight(Ui.dp(52));
        doRow.addView(prompt, Widgets.share(1.15f));
        Widgets.ComicKey actions = new Widgets.ComicKey(context, Texts.upper("game.log"), Widgets.PINK_PURPLE)
                .size(46, 20);
        actions.setOnClickListener(v -> openActions());
        LinearLayout.LayoutParams actionsParams = Widgets.share(1);
        actionsParams.setMarginStart(Ui.dp(10));
        doRow.addView(actions, actionsParams);
        column.addView(doRow, Widgets.wide(0, 8));

        // The dice and ROLL DICE.
        LinearLayout diceRow = Widgets.row(context);
        dice = new DiceView(context);
        dice.setBonusDie(!dieName.isEmpty(), dieName.toUpperCase(Locale.ROOT));
        diceRow.addView(dice);
        diceRow.addView(Widgets.filler(context));
        roll = new Widgets.ComicKey(context, Texts.upper("game.roll"), Widgets.LILAC).size(50, 24);
        roll.setOnClickListener(v -> listener.rollRequested());
        LinearLayout.LayoutParams rollParams = Widgets.lp(Ui.dp(160), ViewGroup.LayoutParams.WRAP_CONTENT);
        diceRow.addView(roll, rollParams);
        column.addView(diceRow, Widgets.wide(0, 6));

        move = new Widgets.ComicKey(context, Texts.upper("game.phone.moveNone"), Widgets.MINT).size(52, 26);
        move.setOnClickListener(v -> {
            if (picked != null) {
                listener.pieceChosen(picked);
            }
        });
        column.addView(move, Widgets.wide(0, 0));

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.addView(column, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(scroll, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        game.addListener(this);
        refresh();
    }

    private static TextView tag(Context context, String text) {
        TextView tag = Widgets.label(context, text, 12, true, Ui.text());
        tag.setPadding(Ui.dp(8), Ui.dp(2), Ui.dp(8), Ui.dp(3));
        tag.setBackground(GameWindows.rounded(Ui.card(), Ui.ink()));
        return tag;
    }

    private static LinearLayout.LayoutParams tagParams() {
        LinearLayout.LayoutParams params = Widgets.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMarginStart(Ui.dp(6));
        return params;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        main.post(clock);
    }

    @Override
    protected void onDetachedFromWindow() {
        main.removeCallbacks(clock);
        super.onDetachedFromWindow();
    }

    /** @param newListener told what the user does from now on */
    public void setListener(Listener newListener) {
        listener = newListener;
    }

    /** Stops listening to the match, when the screen is left. */
    public void unbind() {
        game.removeListener(this);
        main.removeCallbacksAndMessages(null);
    }

    // ------------------------------------------------------------------ choices of the look

    /**
     * @param effects {@code true} for the big moments
     * @param speed   how long a panther takes for one square, in milliseconds
     */
    public void applyChoices(boolean effects, int speed) {
        momentsOn = effects;
        stepMillis = speed;
        board.setStepMillis(speed);
    }

    /**
     * @param mode how the board is looked at
     * @param tell {@code true} to tell the controller, so it is remembered
     */
    public void setViewMode(BoardView.ViewMode mode, boolean tell) {
        board.setMode(mode);
        for (int i = 0; i < viewKeys.size(); i++) {
            Widgets.stylePill(viewKeys.get(i), BoardView.ViewMode.values()[i] == mode, 0);
        }
        if (tell) {
            listener.viewChanged(mode);
        }
    }

    // ------------------------------------------------------------------ what the controller asks

    /** @return {@code true} while something is still shown: a walk, the dice, a moment or a window */
    public boolean isBusy() {
        return board.isWalking() || dice.isRolling() || showingMoment || stage.hasWindow();
    }

    /** @return {@code true} while a walk, the dice or a moment is still shown; open windows do not count */
    public boolean isBusyExceptWindows() {
        return board.isWalking() || dice.isRolling() || showingMoment;
    }

    /**
     * Tells that a player of the online match left, lost the connection or came back.
     *
     * @param title what happened, in big words
     * @param text  what it means for the match
     */
    public void showPresence(String title, String text) {
        GameWindows.banner(stage, title, text, Ui.BLUE, 2600, () -> {
        });
    }

    /**
     * Runs a task as soon as nothing is shown any more.
     *
     * @param task the task
     */
    public void runWhenIdle(Runnable task) {
        if (isBusy()) {
            idleTasks.add(task);
            main.postDelayed(this::checkIdle, 120);
        } else {
            task.run();
        }
    }

    private void checkIdle() {
        if (idleTasks.isEmpty()) {
            return;
        }
        if (isBusy()) {
            main.postDelayed(this::checkIdle, 120);
            return;
        }
        List<Runnable> tasks = new ArrayList<>(idleTasks);
        idleTasks.clear();
        tasks.forEach(Runnable::run);
    }

    /**
     * @param turnTimer the turn timer
     * @param on        {@code true} while it counts
     */
    public void showTimer(Game.TurnTimer turnTimer, boolean on) {
        timer = turnTimer;
        timerOn = on;
        playerCard.invalidate();
    }

    /** @param on {@code true} while the computer plays for the player on turn */
    public void setComputerPlaying(boolean on) {
        computerPlaying = on;
        refresh();
    }

    /**
     * Shows the question window.
     *
     * @param player     who answers
     * @param question   the question
     * @param autoChoice the computer's answer, or -1
     * @param answers    told the choice and when it closes
     */
    public void showQuestion(Player player, Question question, int autoChoice, GameWindows.QuestionListener answers) {
        GameWindows.question(stage, player, question.in(Texts.language().code()), autoChoice, answers);
    }

    /**
     * Shows the question window of an online match: the answer shows when the room has it.
     *
     * @param mine {@code true} if the player at this phone answers
     * @return the open window
     */
    public GameWindows.Shown showOnlineQuestion(Player player, Question question, boolean mine,
                                                GameWindows.QuestionListener answers) {
        return GameWindows.question(stage, player, question.in(Texts.language().code()), -1, answers, true, mine);
    }

    /**
     * Shows the surprise window of an online match: it closes when the room says so.
     *
     * @param mine {@code true} if the player at this phone closes it
     * @return the open window
     */
    public GameWindows.Shown showOnlineSurprise(Game.SurpriseEvent event, boolean mine, Runnable closed) {
        return GameWindows.surprise(stage, event, false, closed, true, mine);
    }

    /**
     * Shows the surprise window.
     *
     * @param event    the surprise
     * @param computer {@code true} when the computer acts
     * @param closed   told when it closes
     */
    public void showSurprise(Game.SurpriseEvent event, boolean computer, Runnable closed) {
        GameWindows.surprise(stage, event, computer, closed);
    }

    /**
     * @param player the player the computer now plays for
     */
    public void showAutoPlay(Player player) {
        Sounds.play(Sounds.Effect.WARNING);
        GameWindows.message(stage, Texts.get("banner.computer.title", player.name()),
                Texts.get("banner.computer.text", player.name()), List.of(
                        new GameWindows.Choice(Texts.get("game.takeBack"), Widgets.PINK_PURPLE,
                                () -> listener.takeBackRequested()),
                        new GameWindows.Choice(Texts.get("common.ok"), Widgets.CYAN_BLUE, null)));
    }

    /** Refreshes everything the screen shows about the match. */
    public void refresh() {
        refreshTags();
        Game.Phase phase = game.phase();
        Player actor = game.currentPlayer();
        boolean computer = actor.isComputer() || computerPlaying;
        Set<Piece> choices = phase == Game.Phase.AWAITING_MOVE ? game.movablePieces()
                : phase == Game.Phase.CHOOSING_VICTIM ? game.victimChoices() : Set.of();
        if (picked != null && !choices.contains(picked)) {
            picked = null;
        }
        board.setChoices(computer ? Set.of() : choices, picked);
        if (picked == null && board.zoom() > 1 && board.mode() == BoardView.ViewMode.FLAT) {
            board.setZoom(1);
        }
        roll.setEnabled(phase == Game.Phase.AWAITING_ROLL && !computer);
        move.setEnabled(picked != null && !computer);
        move.setText(picked == null ? Texts.upper("game.phone.moveNone")
                : Texts.get("game.phone.move", picked.number()).toUpperCase(Texts.locale()));
        String words;
        switch (phase) {
            case AWAITING_ROLL:
                words = computer ? Texts.get("game.computerTurn", actor.name()) : Texts.get("game.yourTurn",
                        actor.name());
                break;
            case AWAITING_MOVE:
                words = computer ? Texts.get("game.computerMoves", actor.name()) : Texts.get("game.clickPanther");
                break;
            case CHOOSING_VICTIM:
                words = computer ? Texts.get("game.computerVictim", actor.name()) : Texts.get("game.chooseVictim",
                        actor.name());
                break;
            case GAME_OVER:
                words = Texts.get("game.over");
                break;
            default:
                words = prompt.getText().toString();
        }
        prompt.setText(words);
        playerCard.invalidate();
    }

    private void refreshTags() {
        Duration time = game.elapsed();
        long seconds = time.getSeconds();
        roundTag.setText(Texts.get("game.round", game.round()) + "  " + String.format(Locale.ROOT, "%02d:%02d",
                seconds / 60, seconds % 60));
        if (game.mode() == Game.Mode.ELIMINATION) {
            game.timeToNextElimination().ifPresent(left -> eliminationTag.setText(Texts.get("elimination.nextOut")
                    + "  " + String.format(Locale.ROOT, "%d:%02d", left.toMinutes(), left.getSeconds() % 60)));
        }
    }

    // ------------------------------------------------------------------ taps

    private void pieceTapped(Piece piece) {
        boolean computer = game.currentPlayer().isComputer() || computerPlaying;
        if (computer) {
            return;
        }
        if (game.phase() == Game.Phase.CHOOSING_VICTIM) {
            if (game.victimChoices().contains(piece)) {
                listener.pieceChosen(piece);
            }
            return;
        }
        if (game.phase() != Game.Phase.AWAITING_MOVE || !game.movablePieces().contains(piece)) {
            return;
        }
        if (piece == picked) {
            listener.pieceChosen(piece);
            return;
        }
        picked = piece;
        Sounds.play(Sounds.Effect.CLICK);
        if (board.mode() == BoardView.ViewMode.FLAT) {
            board.setZoom(1.6f);
        }
        refresh();
    }

    // ------------------------------------------------------------------ the match tells

    @Override
    public void turnStarted(Player player, boolean extraRoll) {
        picked = null;
        Sounds.play(Sounds.Effect.TURN);
        Speech.say(player.isComputer() ? Texts.get("game.computerTurn", player.name())
                : game.nextRollIsBonus() ? Texts.get("game.bonusRoll", player.name())
                : Texts.get(extraRoll ? "game.rollAgain" : "game.yourTurn", player.name()));
        refresh();
    }

    @Override
    public void diceRolled(Player player, Dice.Roll rolled) {
        Sounds.play(Sounds.Effect.DICE);
        dice.roll(rolled.step(), Math.max(1, rolled.multiplier()), 650, () -> {
            String text = rolled.hasMultiplier()
                    ? Texts.get("game.rolledMultiplier", rolled.step(), rolled.multiplier(),
                    game.level().multiplierDieName(), rolled.trackSteps(),
                    rolled.homeLaneSteps())
                    : Texts.get("game.rolled", rolled.step());
            addLog("ROLL", Ui.solid(player.color().rgb()), player.name() + ": " + text);
            refresh();
        });
        refresh();
    }

    @Override
    public void pieceMoved(Move.Result result) {
        Piece piece = result.move().piece();
        Player mover = piece.owner();
        picked = null;
        refresh();
        board.animate(result, () -> {
            Sounds.play(result.move().kind() == Move.Kind.RELEASE ? Sounds.Effect.RELEASE : Sounds.Effect.MOVE);
            if (!result.captured().isEmpty()) {
                Sounds.play(Sounds.Effect.CAPTURE);
                Player victim = result.captured().get(0).owner();
                addLog("EAT", Ui.solid(mover.color().rgb()), Texts.get("move.captured", victim.name()));
                if (!bloodDrawn) {
                    bloodDrawn = true;
                    showMoment(MomentView.Kind.FIRST_BLOOD, Texts.get("moment.firstBlood"),
                            Texts.get("moment.firstBloodLine", mover.name()), mover);
                } else {
                    showMoment(MomentView.Kind.EATEN, Texts.get("moment.eaten"),
                            Texts.get("moment.eatenLine", mover.name(), victim.name()).replace(" · ", ", "), victim);
                }
            } else if (result.pieceFinished()) {
                Sounds.play(Sounds.Effect.HOME);
                showMoment(MomentView.Kind.HOME, Texts.get("moment.home"), Texts.get("moment.homeLine", mover.name()),
                        mover);
            }
            if (result.pieceFinished()) {
                addLog("HOME", Ui.solid(mover.color().rgb()), Texts.get("move.pieceFinished"));
            }
            if (result.playerFinished()) {
                int place = game.ranking().indexOf(mover) + 1;
                addLog("HOME", Ui.solid(mover.color().rgb()), Texts.get("move.playerFinished", mover.name(),
                        ordinal(place)));
            }
            addLog("MOVE", Ui.solid(mover.color().rgb()), moveText(result));
            refresh();
            checkIdle();
        });
    }

    private String moveText(Move.Result result) {
        String name = result.move().piece().owner().name();
        int steps = Math.abs(result.move().to() - result.move().from());
        switch (result.move().kind()) {
            case RELEASE:
                return Texts.get("move.release", name);
            case STOP_BEFORE_BLOCK:
                return Texts.get("move.stopBeforeBlock", name);
            case QUESTION_FORWARD:
                return Texts.get("move.questionForward", name, steps);
            case QUESTION_BACK:
                return Texts.get("move.questionBack", name, steps);
            case JUMP_TO_FINISH:
                return Texts.get("move.jump", name);
            default:
                return steps == 1 ? Texts.get("move.full1", name) : Texts.get("move.full", name, steps);
        }
    }

    /**
     * @param place a place in the ranking
     * @return 1st, 2nd, ...
     */
    public static String ordinal(int place) {
        return Texts.has("ordinal." + place) ? Texts.get("ordinal." + place) : Texts.get("ordinal.other", place);
    }

    @Override
    public void noticeRaised(Game.TurnNotice notice) {
        Player player = notice.player();
        String kind = notice.kind().name();
        if (notice.kind() == Game.TurnNotice.Kind.THIRD_SIX) {
            showMoment(MomentView.Kind.THREE_SIXES, Texts.get("moment.threeSixes"),
                    Texts.get("moment.threeSixesLine", player.name()), player);
        }
        StringBuilder text = new StringBuilder();
        if (notice.kind() == Game.TurnNotice.Kind.NO_LEGAL_MOVE) {
            for (Move.NoMoveReason reason : notice.reasons()) {
                text.append(Texts.get("notice.reason." + reason.name())).append('\n');
            }
        } else if (Texts.has("notice.body." + kind)) {
            text.append(Texts.get("notice.body." + kind, player.name())).append('\n');
        }
        text.append(notice.rollsAgain() ? Texts.get("notice.rollsAgain", player.name())
                : Texts.get("notice.next", notice.nextPlayer().name()));
        addLog("NOTICE", Ui.solid(player.color().rgb()), Texts.get("notice.title." + kind, player.name()));
        Sounds.play(Sounds.Effect.NOTICE);
        runWhenIdle(() -> GameWindows.banner(stage, Texts.get("notice.title." + kind, player.name()),
                text.toString().strip(), Ui.solid(player.color().rgb()), 3500, () -> listener.noticeClosed()));
    }

    @Override
    public void questionAsked(Player player, Question question) {
        addLog("QUIZ", Ui.solid(player.color().rgb()), Texts.get("game.question", player.name(),
                Texts.get("level.inQuestion." + question.level()), question.steps()));
    }

    @Override
    public void questionAnswered(Game.Answer answer) {
        addLog(answer.wasCorrect() ? "SMART" : "OOPS", answer.wasCorrect() ? Ui.GREEN : Ui.RED,
                Texts.get(answer.wasCorrect() ? "question.right" : "question.wrong", answer.player().name(),
                        answer.question().steps()));
    }

    @Override
    public void surpriseDrawn(Game.SurpriseEvent event) {
        addLog("SURPRISE", 0xFFFF4FD8, Texts.get("surprise.title." + event.surprise().name()) + ": "
                + event.player().name());
    }

    @Override
    public void victimRequested(Game.SurpriseEvent event) {
        refresh();
    }

    @Override
    public void victimRolled(Piece victim, int stepRoll, int steps) {
        addLog("SURPRISE", 0xFFFF4FD8, Texts.get("game.victimRolled", stepRoll, victim.owner().name(), steps));
    }

    @Override
    public void playerEliminated(Player player) {
        String title = Texts.get("elimination.out", player.name()).toUpperCase(Texts.locale());
        addLog("OUT", Ui.solid(player.color().rgb()), title);
        runWhenIdle(() -> showMoment(MomentView.Kind.OUT, title, Texts.get("elimination.outText", player.name()),
                player));
    }

    @Override
    public void gameOver(List<Player> ranking, Duration duration) {
        refresh();
    }

    // ------------------------------------------------------------------ moments, sheets

    /**
     * Plays the opening of a new match: the four claw scratches, then a card for every player. The match waits until it
     * is over; a tap skips it.
     */
    public void playIntro() {
        showingMoment = true;
        stage.showMoment(new IntroView(getContext(), game.players(), () -> {
            stage.clearMoment();
            showingMoment = false;
            checkIdle();
        }));
    }

    private void showMoment(MomentView.Kind kind, String title, String line, Player player) {
        if (!momentsOn) {
            return;
        }
        showingMoment = true;
        if (kind == MomentView.Kind.HOME) {
            Sounds.play(Sounds.Effect.HOME);
        }
        stage.showMoment(new MomentView(getContext(), kind, title, line, Ui.solid(player.color().rgb()), () -> {
            stage.clearMoment();
            showingMoment = false;
            checkIdle();
        }));
    }

    private void addLog(String tag, int color, String text) {
        // Read aloud reads what happens, as it is written in the log.
        Speech.say(text);
        log.add(0, new String[]{tag, String.valueOf(color), text});
        if (log.size() > 200) {
            log.remove(log.size() - 1);
        }
    }

    private void openActions() {
        Context context = getContext();
        LinearLayout sheet = Widgets.column(context);
        sheet.setBackground(new Ui.ComicDrawable(new int[]{Ui.card()}, 18, 2.5f, 0));
        sheet.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(20));
        sheet.addView(new Widgets.Title(context, Texts.upper("game.log"), 26), Widgets.wide(0, 8));
        ScrollView scroll = new ScrollView(context);
        LinearLayout lines = Widgets.column(context);
        if (log.isEmpty()) {
            lines.addView(Widgets.label(context, Texts.get("game.yourTurn", game.currentPlayer().name()), 14, false,
                    Ui.muted()));
        }
        for (String[] entry : log) {
            LinearLayout line = Widgets.row(context);
            TextView tag = Widgets.label(context, entry[0], 11, true, 0xFFFFFFFF);
            tag.setPadding(Ui.dp(6), Ui.dp(2), Ui.dp(6), Ui.dp(2));
            tag.setBackground(GameWindows.rounded(Integer.parseInt(entry[1]), Ui.ink()));
            line.addView(tag);
            TextView words = Widgets.label(context, entry[2], 14, false, Ui.text());
            LinearLayout.LayoutParams params = Widgets.share(1);
            params.setMarginStart(Ui.dp(8));
            line.addView(words, params);
            lines.addView(line, Widgets.wide(3, 3));
        }
        scroll.addView(lines);
        sheet.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(320)));
        stage.sheet(sheet);
    }

    private void openMenu() {
        Context context = getContext();
        LinearLayout sheet = Widgets.column(context);
        sheet.setBackground(new Ui.ComicDrawable(new int[]{Ui.card()}, 18, 2.5f, 0));
        sheet.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(22));
        sheet.addView(new Widgets.Title(context, Texts.upper("game.phone.menuKey"), 26), Widgets.wide(0, 8));
        Stage.Window[] window = new Stage.Window[1];
        Widgets.ComicKey rules = new Widgets.ComicKey(context, Texts.upper("game.rules"), Widgets.GOLD);
        rules.setOnClickListener(v -> {
            window[0].close();
            listener.rulesRequested();
        });
        Widgets.ComicKey settings = new Widgets.ComicKey(context, Texts.upper("menu.settings"), Widgets.CYAN_BLUE);
        settings.setOnClickListener(v -> {
            window[0].close();
            listener.settingsRequested();
        });
        Widgets.ComicKey quit = new Widgets.ComicKey(context, Texts.upper("game.quit"), Widgets.RED);
        quit.setOnClickListener(v -> {
            window[0].close();
            listener.quitRequested();
        });
        sheet.addView(rules, Widgets.wide(4, 0));
        sheet.addView(settings, Widgets.wide(8, 0));
        sheet.addView(quit, Widgets.wide(8, 0));
        if (testSheet != null) {
            // In a test game the menu also opens the admin's test panel, as a sheet from the bottom.
            Widgets.ComicKey test = new Widgets.ComicKey(context, Texts.upper("test.title"), Widgets.PINK_PURPLE);
            test.setOnClickListener(v -> {
                window[0].close();
                openTestSheet();
            });
            sheet.addView(test, Widgets.wide(8, 0));
        }
        window[0] = stage.sheet(sheet);
    }

    // ------------------------------------------------------------------ the tutorial

    private TutorialCard tutorialCard;

    /**
     * Shows the card of the tutorial over the top of the game screen, or takes it away.
     *
     * @param card the card, or {@code null} to take it away
     */
    public void setTutorialCard(TutorialCard card) {
        if (tutorialCard != null) {
            removeView(tutorialCard);
        }
        tutorialCard = card;
        if (card != null) {
            LayoutParams params = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.TOP);
            params.setMargins(Ui.dp(10), Ui.dp(6), Ui.dp(10), 0);
            addView(card, params);
        }
    }

    /**
     * Points the tutorial at a part of the screen: squares of the board, the dice, or the player card.
     *
     * @param cells       the squares, or an empty list
     * @param diceSpot    {@code true} to point at the dice and ROLL DICE
     * @param playerSpot  {@code true} to point at the player card with the turn timer
     */
    public void tutorialSpot(List<model.Board.GridPosition> cells, boolean diceSpot, boolean playerSpot) {
        board.setSpot(cells);
        ring(dice, diceSpot);
        ring(roll, diceSpot);
        ring(playerCard, playerSpot);
    }

    private static void ring(View view, boolean on) {
        if (!on) {
            view.setForeground(null);
            return;
        }
        android.graphics.drawable.GradientDrawable ring = new android.graphics.drawable.GradientDrawable();
        ring.setCornerRadius(Ui.dp(14));
        ring.setStroke(Ui.dp(4), 0xFFFFB020);
        view.setForeground(ring);
    }

    /** The admin's test panel of a test game, or {@code null}. */
    private TestSheet testSheet;
    private Stage.Window testWindow;

    /**
     * Shows the admin's test panel in a test game: MENU opens it, and on the board panthers can be taken to any square
     * and squares changed.
     *
     * @param sheet the test panel
     */
    public void setTestSheet(TestSheet sheet) {
        testSheet = sheet;
        board.setTestEdits(sheet);
    }

    /** Opens the test panel, or builds it again with the new state when it is open. */
    private void openTestSheet() {
        if (testWindow != null) {
            testWindow.close();
        }
        if (game.isOver()) {
            return;
        }
        testWindow = stage.sheet(testSheet.build(getContext(), this::openTestSheet));
    }

    // ------------------------------------------------------------------ the player card

    /**
     * The card of the player on turn: the panther with the ring of the turn timer, NOW PLAYING, the name in the
     * player's color, what to do and how far the player is; on its other side every other player with the panthers
     * home and the chomps.
     */
    private final class PlayerCard extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        PlayerCard(Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int others = Math.max(0, game.players().size() - 1);
            setMeasuredDimension(MeasureSpec.getSize(widthSpec), Ui.dp(Math.max(96, 26 + others * 24)));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            Player player = game.currentPlayer();
            int color = Ui.solid(player.color().rgb());
            float shadow = Ui.dp(4);
            RectF box = new RectF(0, 0, getWidth() - shadow * 0.5f, getHeight() - shadow);
            Ui.comicBox(canvas, box, Ui.dp(16), new int[]{Ui.card()}, Ui.dp(2.5f), shadow);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(3));
            paint.setColor(color);
            RectF inner = new RectF(box);
            inner.inset(Ui.dp(3.5f), Ui.dp(3.5f));
            canvas.drawRoundRect(inner, Ui.dp(13), Ui.dp(13), paint);
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            float r = Ui.dp(27);
            float cx = rtl ? box.right - Ui.dp(14) - r : box.left + Ui.dp(14) + r;
            float cy = box.centerY();
            Bitmap face = Ui.avatar(color);
            if (face != null) {
                paint.setAlpha(255);
                canvas.drawBitmap(face, null, new RectF(cx - r, cy - r, cx + r, cy + r), paint);
            }
            // The ring of the turn timer.
            if (timer != null && timerOn && !game.isOver()) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Ui.dp(4));
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setColor(timer.isUrgent() ? Ui.RED : color);
                RectF ring = new RectF(cx - r - Ui.dp(3), cy - r - Ui.dp(3), cx + r + Ui.dp(3), cy + r + Ui.dp(3));
                canvas.drawArc(ring, -90, (float) (360 * timer.fractionLeft()), false, paint);
                paint.setStrokeCap(Paint.Cap.BUTT);
            }
            float textStart = rtl ? cx - r - Ui.dp(12) : cx + r + Ui.dp(12);
            float othersWidth = Ui.dp(94);
            float room = box.width() - (r * 2 + Ui.dp(40)) - othersWidth;
            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(Ui.body(true));
            paint.setTextSize(Ui.dp(11));
            paint.setColor(Ui.muted());
            String now = Texts.upper("music.nowPlaying");
            drawStart(canvas, now, textStart, box.top + Ui.dp(24), rtl);
            paint.setTypeface(Ui.comic(player.name()));
            paint.setTextSize(Ui.dp(26));
            Ui.fit(paint, player.name(), room, Ui.dp(12));
            float nameWidth = paint.measureText(player.name());
            float nameX = rtl ? textStart - nameWidth : textStart;
            Ui.comicText(canvas, player.name(), nameX, box.top + Ui.dp(50), paint, color, Ui.dp(2), 0);
            paint.setTypeface(Ui.body(true));
            paint.setTextSize(Ui.dp(12.5f));
            paint.setColor(Ui.text());
            String doing = prompt.getText().toString();
            Ui.fit(paint, doing, room, Ui.dp(8));
            drawStart(canvas, doing, textStart, box.top + Ui.dp(68), rtl);
            paint.setTypeface(Ui.body(false));
            paint.setTextSize(Ui.dp(11.5f));
            paint.setColor(Ui.muted());
            String far = Texts.get("over.ateEaten", game.stats().squaresWalked(player) + " "
                    + Texts.get("over.col.squares").toLowerCase(Texts.locale()), game.stats().captures(player) + " "
                    + Texts.get("over.col.chomps").toLowerCase(Texts.locale()));
            Ui.fit(paint, far, room, Ui.dp(8));
            drawStart(canvas, far, textStart, box.top + Ui.dp(84), rtl);
            // The other players.
            float y = box.top + Ui.dp(22);
            float listX = rtl ? box.left + Ui.dp(12) : box.right - othersWidth;
            for (Player other : game.players()) {
                if (other == player) {
                    continue;
                }
                int otherColor = Ui.solid(other.color().rgb());
                Bitmap small = Ui.avatar(otherColor);
                float s = Ui.dp(18);
                if (small != null) {
                    paint.setAlpha(255);
                    canvas.drawBitmap(small, null, new RectF(listX, y - s + Ui.dp(4), listX + s, y + Ui.dp(4)), paint);
                }
                paint.setTypeface(Ui.body(true));
                paint.setTextSize(Ui.dp(11.5f));
                paint.setColor(Ui.PINK);
                canvas.drawText("⌂", listX + s + Ui.dp(4), y, paint);
                paint.setColor(Ui.text());
                canvas.drawText(other.finishedCount() + "/4", listX + s + Ui.dp(16), y, paint);
                paint.setColor(Ui.PINK);
                canvas.drawText("×" + game.stats().captures(other), listX + s + Ui.dp(50), y, paint);
                y += Ui.dp(24);
            }
        }

        private void drawStart(Canvas canvas, String text, float start, float y, boolean rtl) {
            canvas.drawText(text, rtl ? start - paint.measureText(text) : start, y, paint);
        }
    }
}
