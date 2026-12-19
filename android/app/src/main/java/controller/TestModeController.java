package controller;

import model.Admin;
import model.Dice;
import model.Game;
import model.Game.TestControls.Outcome;
import model.Move;
import model.Piece;
import model.Player;
import model.Question;
import model.Square;
import model.Surprise;
import view.GameScreen;
import view.TestSheet;
import view.Ui;

/**
 * The admin's test panel of a test game, as on the computer: it passes every choice of the panel through the game's
 * test controls (and the turn timer of the game controller), and tells the panel why a choice was refused. Only the
 * admin can use it, and only in a test game.
 */
final class TestModeController implements TestSheet.Listener, Game.Listener {

    private final Game game;
    private final GameController games;
    private final Admin admin;
    private final TestSheet sheet;
    private final GameScreen screen;

    /**
     * @param game   the test game
     * @param games  its game controller, for the turn timer
     * @param admin  the admin, who must be logged in
     * @param screen its game screen
     */
    TestModeController(Game game, GameController games, Admin admin, GameScreen screen) {
        this.game = game;
        this.games = games;
        this.admin = admin;
        this.screen = screen;
        this.sheet = new TestSheet(game.state(), this);
        sheet.setTimerOn(games.isTimerOn());
        game.addListener(this);
        screen.setTestSheet(sheet);
    }

    /** Stops listening to the game. */
    void stop() {
        game.removeListener(this);
    }

    /**
     * Carries out a choice through the test controls: refused when the game is over, it is not a test game or the
     * admin is not logged in, and explained when the game refuses it.
     */
    private boolean carryOut(java.util.function.Supplier<Outcome> choice, boolean squareChoice) {
        if (game.isOver() || !game.isTestGame() || !admin.isAdmin()) {
            sheet.showRefused();
            return false;
        }
        Outcome outcome;
        try {
            outcome = choice.get();
        } catch (IllegalStateException | IllegalArgumentException e) {
            sheet.showRefused();
            return false;
        }
        if (!outcome.isDone()) {
            if (squareChoice && outcome == Outcome.DOES_NOT_FIT) {
                sheet.showSquareFixed();
            } else {
                sheet.showRefused();
            }
        }
        return outcome.isDone();
    }

    private boolean timer(Runnable change) {
        if (game.isOver() || !admin.isAdmin()) {
            sheet.showRefused();
            return false;
        }
        try {
            change.run();
            return true;
        } catch (IllegalStateException e) {
            sheet.showRefused();
            return false;
        }
    }

    @Override
    public boolean nextRollChosen(int step, int multiplier) {
        boolean done = carryOut(() -> game.phase() != Game.Phase.AWAITING_ROLL ? Outcome.NOT_NOW
                : game.testControls().setNextRoll(step, multiplier), false);
        if (done) {
            // The chosen roll is rolled as soon as the panel is closed.
            screen.runWhenIdle(games::rollRequested);
        }
        return done;
    }

    @Override
    public boolean placeChosen(Piece piece, int progress) {
        return carryOut(() -> game.testControls().placePiece(piece, progress), false);
    }

    @Override
    public boolean moveChosen(Piece piece, int steps) {
        return carryOut(() -> game.testControls().movePiece(piece, steps), false);
    }

    @Override
    public boolean homeChosen(Piece piece) {
        return carryOut(() -> game.testControls().placeHome(piece), false);
    }

    @Override
    public boolean squareChosen(Square square, Square.Type type, Game.Level questionLevel) {
        return carryOut(() -> game.testControls().changeSquare(square, type, questionLevel), true);
    }

    @Override
    public boolean questionChosen(Game.Level difficulty, Question.Topic topic) {
        return carryOut(() -> topic == null ? game.testControls().askQuestion(difficulty)
                : game.testControls().askQuestion(difficulty, topic), false);
    }

    @Override
    public boolean surpriseChosen(Surprise surprise) {
        return carryOut(() -> game.testControls().drawSurprise(surprise), false);
    }

    @Override
    public boolean finishChosen() {
        return carryOut(() -> game.testControls().finishNow(), false);
    }

    @Override
    public boolean timerSwitched(boolean on) {
        return timer(() -> games.setTestTimerOn(on));
    }

    @Override
    public boolean turnTimeChosen(int seconds) {
        return timer(() -> games.setTestTurnSeconds(seconds));
    }

    @Override
    public boolean timeLeftChosen(int seconds) {
        return timer(() -> games.setTestSecondsLeft(seconds));
    }

    @Override
    public boolean timerPauseChosen(boolean pause) {
        return timer(() -> games.setTestPaused(pause));
    }

    @Override
    public boolean timeOutChosen() {
        return timer(games::testTimeOutNow);
    }

    // ------------------------------------------------------------------ the log of the panel

    @Override
    public void turnStarted(Player player, boolean extraRoll) {
        if (!extraRoll) {
            sheet.add(view.Texts.get("test.tag.TURN"), Ui.BLUE, view.Texts.get("test.log.turn", player.name()));
        }
    }

    @Override
    public void diceRolled(Player player, Dice.Roll roll) {
        sheet.add("ROLL", Ui.solid(player.color().rgb()), view.Texts.get("test.log.rolled", player.name(),
                roll.hasMultiplier() ? roll.step() + " ×" + roll.multiplier() : String.valueOf(roll.step())));
    }

    @Override
    public void pieceMoved(Move.Result result) {
        Piece piece = result.move().piece();
        sheet.add("MOVE", Ui.solid(piece.owner().color().rgb()), view.Texts.get("test.log.moved",
                piece.owner().name(), piece.number(), result.move().from(), result.move().to()));
    }
}
