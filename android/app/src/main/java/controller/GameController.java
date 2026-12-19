package controller;

import android.os.Handler;
import android.os.Looper;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import model.Dice;
import model.Game;
import model.Move;
import model.Piece;
import model.Player;
import model.Question;
import model.RandomGenerator;
import view.BoardView;
import view.GameScreen;
import view.GameWindows;
import view.Texts;

/**
 * Plays one match on the phone, as the computer game's game controller does: it turns what the user does on the game
 * screen into moves of the match, lets the computer play for CPU players (and for a player whose turn time ran out),
 * runs the turn timer, moves a panther by itself when it is the only move, and tells the app when the match is over.
 */
final class GameController implements Game.Listener, GameScreen.Listener {

    /** How long the computer waits before it rolls or moves, so the user can follow. */
    static final int AUTO_PLAY_DELAY_MILLIS = 1300;
    /** How long before the only possible move is made by itself. */
    static final int AUTO_MOVE_DELAY_MILLIS = 450;

    private final AppController app;
    private final Game game;
    private final int gameId;
    private final GameScreen screen;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final RandomGenerator rng = new SecureRandom()::nextLong;
    private final Set<Player> computerPlaysFor = new HashSet<>();
    private final Game.TurnTimer turnTimer = new Game.TurnTimer(Game.TURN_TIME_LIMIT_SECONDS,
            Game.TURN_WARNING_SECONDS);
    private boolean timerEnabled;
    private boolean running = true;
    private boolean paused;
    private long lastTick = System.nanoTime();
    private Runnable autoPlay;
    private Runnable autoMove;
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            tick();
            main.postDelayed(this, 250);
        }
    };

    /**
     * @param app          the app
     * @param game         the match
     * @param gameId       its number in the game history
     * @param screen       its game screen
     * @param timerEnabled {@code true} when the turn timer is on
     */
    GameController(AppController app, Game game, int gameId, GameScreen screen, boolean timerEnabled) {
        this.app = app;
        this.game = game;
        this.gameId = gameId;
        this.screen = screen;
        this.timerEnabled = timerEnabled;
        game.addListener(this);
    }

    /** Starts the match: the first player is on turn. */
    void start() {
        main.post(ticker);
        restartTimer();
        showWhoPlays();
        scheduleAutoPlay();
        if (game.phase() == Game.Phase.AWAITING_MOVE && hasOnlyMove()) {
            scheduleAutoMove();
        } else if (game.phase() == Game.Phase.SHOWING_NOTICE) {
            noticeClosed();
        }
    }

    /** Stops the match's timers and stops listening to it. */
    void stop() {
        running = false;
        main.removeCallbacksAndMessages(null);
        game.removeListener(this);
        screen.unbind();
    }

    /** @return the match */
    Game game() {
        return game;
    }

    /** @return its number */
    int gameId() {
        return gameId;
    }

    /** @return {@code true} while the match is played */
    boolean isRunning() {
        return running && !game.isOver();
    }

    /** @param pause {@code true} while a window of the app stops the turn timer */
    void setPaused(boolean pause) {
        paused = pause;
        lastTick = System.nanoTime();
    }

    /** @param on {@code true} for the turn timer */
    void setTimerEnabled(boolean on) {
        timerEnabled = on;
        restartTimer();
    }

    private void runSafely(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            GameWindows.info(app.stage(), Texts.get("common.problem"), Texts.get("common.unexpected", ex.getMessage()));
        }
    }

    // ------------------------------------------------------------------ the user

    @Override
    public void rollRequested() {
        runSafely(() -> {
            if (!isRunning() || computerOpponentActs()) {
                return;
            }
            if (computerActs()) {
                takeBackRequested();
                return;
            }
            if (game.phase() == Game.Phase.AWAITING_ROLL && !screen.isBusy()) {
                game.roll();
            }
        });
    }

    @Override
    public void pieceChosen(Piece piece) {
        runSafely(() -> {
            if (!isRunning() || screen.isBusy() || computerOpponentActs()) {
                return;
            }
            if (computerActs()) {
                takeBackRequested();
            }
            if (game.phase() == Game.Phase.AWAITING_MOVE && game.movablePieces().contains(piece)) {
                game.move(piece);
            } else if (game.phase() == Game.Phase.CHOOSING_VICTIM && game.victimChoices().contains(piece)) {
                game.chooseVictim(piece);
            }
        });
    }

    @Override
    public void takeBackRequested() {
        Player player = game.playerToAct();
        computerPlaysFor.remove(player);
        if (autoPlay != null) {
            main.removeCallbacks(autoPlay);
        }
        screen.setComputerPlaying(false);
        restartTimer();
    }

    @Override
    public void rulesRequested() {
        app.showRulesOverGame(game.level());
    }

    @Override
    public void settingsRequested() {
        app.showSettingsOverGame();
    }

    @Override
    public void quitRequested() {
        app.quitGameRequested();
    }

    @Override
    public void noticeClosed() {
        runSafely(() -> {
            if (isRunning() && game.phase() == Game.Phase.SHOWING_NOTICE) {
                game.acknowledgeNotice();
            }
        });
    }

    @Override
    public void viewChanged(BoardView.ViewMode mode) {
        app.boardViewChosen(mode);
    }

    // ------------------------------------------------------------------ the turn timer

    private void tick() {
        long now = System.nanoTime();
        long elapsed = (now - lastTick) / 1_000_000;
        lastTick = now;
        if (running && !game.isOver()) {
            game.eliminateIfDue();
        }
        if (!running || !timerEnabled || game.isOver() || paused || computerActs() || !playerMustAct()) {
            screen.showTimer(turnTimer, timerEnabled && !computerActs());
            return;
        }
        boolean wasWarning = turnTimer.isWarning();
        turnTimer.tick(elapsed);
        if (!wasWarning && turnTimer.isWarning()) {
            view.Sounds.play(view.Sounds.Effect.WARNING);
        }
        screen.showTimer(turnTimer, true);
        if (turnTimer.isExpired()) {
            Player player = game.playerToAct();
            computerPlaysFor.add(player);
            turnTimer.reset();
            screen.setComputerPlaying(true);
            screen.showAutoPlay(player);
            scheduleAutoPlay();
        }
    }

    private boolean playerMustAct() {
        Game.Phase phase = game.phase();
        boolean mustAct = phase == Game.Phase.AWAITING_ROLL || phase == Game.Phase.CHOOSING_VICTIM
                || phase == Game.Phase.AWAITING_MOVE && !hasOnlyMove();
        return mustAct && !screen.isBusy();
    }

    private void restartTimer() {
        turnTimer.reset();
        lastTick = System.nanoTime();
        screen.showTimer(turnTimer, timerEnabled);
    }

    // ------------------------------------------------------------------ the computer

    private boolean computerActs() {
        Player actor = game.playerToAct();
        return actor.isComputer() || computerPlaysFor.contains(actor);
    }

    private boolean computerOpponentActs() {
        return game.playerToAct().isComputer();
    }

    private void showWhoPlays() {
        screen.setComputerPlaying(computerActs());
    }

    private boolean hasOnlyMove() {
        return game.phase() == Game.Phase.AWAITING_MOVE && game.legalMoves().size() == 1;
    }

    private void scheduleAutoMove() {
        if (autoMove != null) {
            main.removeCallbacks(autoMove);
        }
        autoMove = () -> screen.runWhenIdle(() -> runSafely(() -> {
            if (isRunning() && hasOnlyMove()) {
                game.move(game.legalMoves().get(0).piece());
            }
        }));
        main.postDelayed(autoMove, AUTO_MOVE_DELAY_MILLIS);
    }

    private void scheduleAutoPlay() {
        if (!computerActs()) {
            return;
        }
        screen.runWhenIdle(() -> {
            if (autoPlay != null) {
                main.removeCallbacks(autoPlay);
            }
            autoPlay = () -> runSafely(() -> {
                if (!isRunning() || !computerActs()) {
                    return;
                }
                if (paused || screen.isBusy()) {
                    main.postDelayed(autoPlay, 300);
                    return;
                }
                switch (game.phase()) {
                    case AWAITING_ROLL:
                        game.roll();
                        break;
                    case AWAITING_MOVE:
                        if (!hasOnlyMove()) {
                            game.move(computerMove().piece());
                        }
                        break;
                    case CHOOSING_VICTIM:
                        game.chooseVictim(computerVictim());
                        break;
                    default:
                        break;
                }
            });
            main.postDelayed(autoPlay, AUTO_PLAY_DELAY_MILLIS);
        });
    }

    private Move computerMove() {
        List<Move> moves = game.legalMoves();
        return game.playerToAct().computer()
                .map(skill -> skill.strategy().chooseMove(moves, game.level(), game.players(), rng))
                .orElseGet(() -> Move.chooseMove(moves, game.players()));
    }

    private Piece computerVictim() {
        List<Piece> victims = game.surprise().orElseThrow().victims();
        return game.playerToAct().computer().map(skill -> skill.strategy().chooseVictim(victims, rng))
                .orElseGet(() -> Move.chooseVictim(victims));
    }

    // ------------------------------------------------------------------ the match tells

    @Override
    public void turnStarted(Player player, boolean extraRoll) {
        if (!extraRoll) {
            computerPlaysFor.clear();
        }
        showWhoPlays();
        restartTimer();
        scheduleAutoPlay();
    }

    @Override
    public void diceRolled(Player player, Dice.Roll roll) {
        restartTimer();
        if (hasOnlyMove()) {
            screen.runWhenIdle(this::scheduleAutoMove);
        } else {
            scheduleAutoPlay();
        }
    }

    @Override
    public void pieceMoved(Move.Result result) {
        if (autoMove != null) {
            main.removeCallbacks(autoMove);
        }
    }

    @Override
    public void questionAsked(Player player, Question question) {
        main.post(() -> screen.runWhenIdle(() -> {
            if (!isRunning() || game.phase() != Game.Phase.AWAITING_ANSWER) {
                return;
            }
            showWhoPlays();
            int autoChoice = !computerActs() ? -1 : player.computer()
                    .map(skill -> skill.strategy().chooseAnswer(question, rng))
                    .orElseGet(() -> Question.computerAnswer(question, rng));
            screen.showQuestion(player, question, autoChoice, new GameWindows.QuestionListener() {
                @Override
                public Game.Answer answerChosen(int index) {
                    return game.answer(index);
                }

                @Override
                public void questionClosed() {
                    restartTimer();
                    runSafely(() -> {
                        if (isRunning() && game.phase() == Game.Phase.SHOWING_ANSWER) {
                            game.continueAfterAnswer();
                        }
                    });
                }
            });
        }));
    }

    @Override
    public void questionAnswered(Game.Answer answer) {
        if (!computerActs() && !game.isTestGame()) {
            app.questionAnswered(answer);
        }
    }

    @Override
    public void surpriseDrawn(Game.SurpriseEvent event) {
        main.post(() -> screen.runWhenIdle(() -> {
            if (!isRunning() || game.phase() != Game.Phase.SHOWING_SURPRISE) {
                return;
            }
            showWhoPlays();
            screen.showSurprise(event, computerActs(), () -> {
                restartTimer();
                runSafely(() -> {
                    if (isRunning() && game.phase() == Game.Phase.SHOWING_SURPRISE) {
                        game.acknowledgeSurprise();
                    }
                });
            });
        }));
    }

    @Override
    public void victimRequested(Game.SurpriseEvent event) {
        restartTimer();
        showWhoPlays();
        scheduleAutoPlay();
    }

    @Override
    public void gameOver(List<Player> ranking, Duration duration) {
        computerPlaysFor.clear();
        screen.runWhenIdle(() -> {
            if (running) {
                app.matchFinished(this);
            }
        });
    }
}
