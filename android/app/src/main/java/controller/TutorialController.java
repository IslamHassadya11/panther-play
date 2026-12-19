package controller;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import model.Board;
import model.ComputerPlayer;
import model.Dice;
import model.Game;
import model.Piece;
import model.Player;
import model.QuestionBank;
import model.RandomGenerator;
import model.Square;
import model.Surprise;
import view.GameScreen;
import view.Texts;
import view.TutorialCard;

/**
 * The tutorial (How to Play), as on the computer: a short guided game against the computer on a Medium board, in
 * twelve steps. Each step puts the panthers where it needs them and chooses the next roll, so the player can try it on
 * the board at once; the card says what to do and points at the part of the screen it is about.
 */
final class TutorialController implements TutorialCard.Listener {

    /** The steps of the tutorial, in their order. */
    enum Step {
        BOARD, ROLL, SIX, CHOOSE, SAFE, EAT, QUESTION, SURPRISE, BOOST, TIMER, HOME_LANE, WIN
    }

    private final AppController app;
    private Game game;
    private Player you;
    private Player computer;
    private GameScreen screen;
    private TutorialCard card;
    private int step;

    /**
     * @param app the app, told when the tutorial ends
     */
    TutorialController(AppController app) {
        this.app = app;
    }

    /**
     * Makes the game of the tutorial: you in green against the computer in yellow, on a Medium board.
     *
     * @return the game
     */
    Game newGame() {
        SecureRandom strong = new SecureRandom();
        RandomGenerator rng = strong::nextLong;
        Game.Level level = Game.Level.MEDIUM;
        List<Player.Setup> players = List.of(
                new Player.Setup(Texts.get("tutorial.you"), color("Green")),
                new Player.Setup(Texts.get("tutorial.computer"), color("Yellow"), ComputerPlayer.Skill.EASY));
        Board board = Board.build(level, Board.Seat.forPlayers(players.size()), rng);
        game = Game.testGame(level, board, players, Dice.forLevel(level, rng),
                new Dice.Boosted(rng, Dice.ULTRA_BOOST_FACES), QuestionBank.instance().newDeck(rng),
                () -> Surprise.draw(rng), rng, Clock.systemUTC());
        for (Player player : game.players()) {
            if (player.computer().isEmpty()) {
                you = player;
            } else {
                computer = player;
            }
        }
        step = 0;
        return game;
    }

    /** @return {@code true} if this match is the game of the tutorial */
    boolean isTutorial(Game match) {
        return match != null && match == game;
    }

    /**
     * Shows the first step on the game screen of the tutorial's game.
     *
     * @param gameScreen its game screen
     */
    void showFirstStep(GameScreen gameScreen) {
        screen = gameScreen;
        card = new TutorialCard(gameScreen.getContext(), this);
        screen.setTutorialCard(card);
        show();
    }

    /** Takes the card away. */
    void stop() {
        if (screen != null) {
            screen.setTutorialCard(null);
            screen.tutorialSpot(List.of(), false, false);
        }
        card = null;
        game = null;
    }

    @Override
    public void backChosen() {
        if (step > 0) {
            step--;
            show();
        }
    }

    @Override
    public void nextChosen() {
        if (step < Step.values().length - 1) {
            step++;
            show();
        } else {
            app.tutorialEnded();
        }
    }

    @Override
    public void skipChosen() {
        app.tutorialEnded();
    }

    private void show() {
        if (card == null || game == null || game.isOver()) {
            return;
        }
        Step shown = Step.values()[step];
        prepare(shown);
        String key = "tutorial." + shown.name();
        card.show(step + 1, Step.values().length, Texts.get(key + ".title"), Texts.get(key + ".text"));
    }

    /** Puts the panthers where the step needs them, chooses the next roll, and points at the part of the screen. */
    private void prepare(Step shown) {
        Game.TestControls controls = game.testControls();
        controls.giveTurn(you);
        resetPanthers();
        Piece first = you.pieces().get(0);
        List<Square> path = first.path();
        List<Board.GridPosition> cells = new ArrayList<>();
        boolean dice = false;
        boolean player = false;
        switch (shown) {
            case BOARD:
                cells.addAll(cellsOf(game.board().castleArea(you.seat())));
                break;
            case ROLL:
                controls.setNextRoll(6, 1);
                dice = true;
                break;
            case SIX:
                controls.setNextRoll(6, 1);
                cells.addAll(cellsOf(game.board().castleArea(you.seat())));
                break;
            case CHOOSE:
                controls.placePiece(first, 3);
                controls.placePiece(you.pieces().get(1), 9);
                controls.setNextRoll(4, 1);
                cells.add(cell(path, 3));
                cells.add(cell(path, 9));
                cells.add(cell(path, 13));
                break;
            case SAFE: {
                int star = firstIndex(path, 4, Square.Type.STAR);
                place(computer, path.get(star));
                controls.placePiece(first, star - 3);
                controls.setNextRoll(3, 1);
                cells.add(cell(path, star - 3));
                cells.add(cell(path, star));
                break;
            }
            case EAT: {
                int target = firstRegularOnBothPaths(path, 6);
                place(computer, path.get(target));
                controls.placePiece(first, target - 3);
                controls.setNextRoll(3, 1);
                cells.add(cell(path, target - 3));
                cells.add(cell(path, target));
                break;
            }
            case QUESTION: {
                int target = firstIndex(path, 3, Square.Type.QUESTION);
                controls.placePiece(first, target - 2);
                controls.setNextRoll(2, 1);
                cells.add(cell(path, target - 2));
                cells.add(cell(path, target));
                break;
            }
            case SURPRISE: {
                int target = firstIndex(path, 3, Square.Type.SURPRISE);
                controls.placePiece(first, target - 2);
                controls.setNextRoll(2, 1);
                cells.add(cell(path, target - 2));
                cells.add(cell(path, target));
                break;
            }
            case BOOST:
                controls.placePiece(first, 2);
                controls.setNextRoll(2, 2);
                dice = true;
                break;
            case TIMER:
                player = true;
                break;
            case HOME_LANE: {
                int lane = firstIndex(path, 1, Square.Type.HOME_LANE);
                controls.placePiece(first, lane - 2);
                controls.setNextRoll(3, 1);
                for (int i = lane - 2; i < path.size(); i++) {
                    cells.add(cell(path, i));
                }
                break;
            }
            default: {
                for (int i = 1; i < you.pieces().size(); i++) {
                    controls.placeHome(you.pieces().get(i));
                }
                controls.placePiece(first, first.lastIndex() - 3);
                controls.setNextRoll(3, 1);
                for (int i = first.lastIndex() - 3; i < path.size(); i++) {
                    cells.add(cell(path, i));
                }
                break;
            }
        }
        screen.tutorialSpot(cells, dice, player);
    }

    private void resetPanthers() {
        for (Player player : game.players()) {
            for (Piece piece : player.pieces()) {
                game.testControls().placePiece(piece, Piece.IN_CASTLE);
            }
        }
    }

    private void place(Player player, Square square) {
        Piece piece = player.pieces().get(0);
        int index = piece.path().indexOf(square);
        if (index >= 0) {
            game.testControls().placePiece(piece, index);
        }
    }

    private int firstRegularOnBothPaths(List<Square> path, int from) {
        List<Square> theirs = computer.pieces().get(0).path();
        for (int i = from; i < path.size() - 1; i++) {
            if (path.get(i).type() == Square.Type.REGULAR && theirs.contains(path.get(i))) {
                return i;
            }
        }
        return from;
    }

    private static int firstIndex(List<Square> path, int from, Square.Type wanted) {
        for (int i = from; i < path.size() - 1; i++) {
            if (path.get(i).type() == wanted) {
                return i;
            }
        }
        return from;
    }

    private static Board.GridPosition cell(List<Square> path, int index) {
        return path.get(Math.max(0, Math.min(path.size() - 1, index))).position();
    }

    private static List<Board.GridPosition> cellsOf(Board.GridArea area) {
        List<Board.GridPosition> cells = new ArrayList<>();
        for (int r = area.row(); r < area.row() + area.rows(); r++) {
            for (int c = area.col(); c < area.col() + area.cols(); c++) {
                if (r == area.row() || c == area.col() || r == area.row() + area.rows() - 1
                        || c == area.col() + area.cols() - 1) {
                    cells.add(new Board.GridPosition(r, c));
                }
            }
        }
        return cells;
    }

    private static Player.Color color(String name) {
        for (Player.Color color : Player.Color.PRESETS) {
            if (color.name().equals(name)) {
                return color;
            }
        }
        return Player.Color.PRESETS.get(0);
    }
}
