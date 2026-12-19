package controller;

import android.os.Handler;
import android.os.Looper;

import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import model.Game;
import model.Move;
import model.OnlineMatch;
import model.Piece;
import model.Player;
import model.Question;
import model.RandomGenerator;
import model.RoomMessages;
import view.GameScreen;
import view.GameWindows;
import view.Texts;

/**
 * The online side of a match on this phone, as on the computer: what the player here presses is sent to the room as a
 * command, and every command of the room (this player's too) is carried out on this phone's copy of the match in the
 * same order as on every other phone, so all copies stay the same. The phone of the first player still in the room
 * also plays for the computer players and for players who are away.
 */
final class OnlinePlay implements Game.Listener {

    private static final int STEP_MILLIS = 40;
    private static final long STUCK_MILLIS = 30_000;
    private static final long RESEND_MILLIS = 10_000;
    private static final long NOTICE_MILLIS = 2_200;

    private final GameController table;
    private final OnlineMatch match;
    private final Game game;
    private final int seat;
    private final Consumer<Map<String, String>> sender;
    private final Runnable lostSync;
    private final Deque<RoomMessages.Event> waiting = new ArrayDeque<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final RandomGenerator rng = new SecureRandom()::nextLong;
    private final Runnable stepper = new Runnable() {
        @Override
        public void run() {
            step();
            if (!stopped) {
                main.postDelayed(this, STEP_MILLIS);
            }
        }
    };
    private GameScreen screen;
    private int lastSent = -1;
    private long sentAt;
    private long settledSince = System.currentTimeMillis();
    private long headSince = System.currentTimeMillis();
    private GameWindows.Shown question;
    private GameWindows.Shown surprise;
    private boolean stepping;
    private boolean stopped;

    /**
     * @param table    the game controller of the match on this phone
     * @param match    the match as the room started it
     * @param seat     this player's seat in the room
     * @param sender   sends a command to the room
     * @param lostSync told when this phone's copy of the match is no longer the same as the others'
     */
    OnlinePlay(GameController table, OnlineMatch match, int seat, Consumer<Map<String, String>> sender,
               Runnable lostSync) {
        this.table = table;
        this.match = match;
        this.game = match.game();
        this.seat = seat;
        this.sender = sender;
        this.lostSync = lostSync;
    }

    /** @param gameScreen the game screen of the match */
    void start(GameScreen gameScreen) {
        screen = gameScreen;
        game.addListener(this);
        main.post(stepper);
    }

    /** Stops the online side and closes its windows. */
    void stop() {
        stopped = true;
        main.removeCallbacksAndMessages(null);
        game.removeListener(this);
        if (question != null) {
            question.close();
        }
        if (surprise != null) {
            surprise.close();
        }
    }

    /** @return {@code true} if this player of the match plays at this phone */
    boolean isMine(Player player) {
        return match.seatOf(player) == seat;
    }

    /** @return {@code true} if this player has left or lost the connection */
    boolean isAbsent(Player player) {
        return match.isAbsent(player);
    }

    // ------------------------------------------------------------------ from the room

    /** @param event an event of the room during the match */
    void receive(RoomMessages.Event event) {
        if (stopped) {
            return;
        }
        if (waiting.isEmpty()) {
            headSince = System.currentTimeMillis();
        }
        waiting.add(event);
        step();
    }

    private void step() {
        if (stopped || stepping || screen == null) {
            return;
        }
        stepping = true;
        try {
            long now = System.currentTimeMillis();
            while (!stopped && !waiting.isEmpty()
                    && (isReadyFor(waiting.peek()) || now - headSince > STUCK_MILLIS)) {
                RoomMessages.Event event = waiting.poll();
                headSince = now;
                perform(event);
            }
            if (!stopped) {
                drive();
            }
        } catch (RuntimeException ex) {
            reportLostSync();
        } finally {
            stepping = false;
        }
    }

    private boolean isReadyFor(RoomMessages.Event event) {
        if (event.type() != RoomMessages.Type.COMMAND || game.isOver()) {
            return true;
        }
        Optional<OnlineMatch.Command> command = OnlineMatch.Command.parse(event.get("c"));
        if (command.isEmpty() || !command.get().action().changesGame()) {
            return true;
        }
        return !screen.isBusyExceptWindows() && windowIsOpen();
    }

    private boolean windowIsOpen() {
        switch (game.phase()) {
            case AWAITING_ANSWER:
            case SHOWING_ANSWER:
                return question != null;
            case SHOWING_SURPRISE:
                return surprise != null;
            default:
                return true;
        }
    }

    private void perform(RoomMessages.Event event) {
        switch (event.type()) {
            case LEFT:
            case AWAY:
                presenceChanged(event, false);
                break;
            case BACK:
                presenceChanged(event, true);
                break;
            case COMMAND:
                command(event);
                break;
            default:
                break;
        }
    }

    private void presenceChanged(RoomMessages.Event event, boolean present) {
        Optional<Player> player = match.playerAt(event.seat());
        if (player.isEmpty() || match.isAbsent(player.get()) == !present
                && event.type() != RoomMessages.Type.LEFT) {
            return;
        }
        match.setPresent(event.seat(), present);
        String name = player.get().name();
        String key = event.type() == RoomMessages.Type.LEFT ? "online.left"
                : event.type() == RoomMessages.Type.AWAY ? "online.lost" : "online.back";
        if (!game.isOver()) {
            screen.showPresence(Texts.get(key + ".title", name), Texts.get(key + ".text", name));
        }
        settledSince = System.currentTimeMillis();
        table.onlineChanged();
    }

    private void command(RoomMessages.Event event) {
        String theirs = event.get("h");
        if (!theirs.isEmpty() && !theirs.equals(match.digest())) {
            reportLostSync();
            return;
        }
        Optional<OnlineMatch.Command> parsed = OnlineMatch.Command.parse(event.get("c"));
        Player actor = game.isOver() ? null : game.playerToAct();
        long salt = parseLong(event.get("salt"));
        // A text that is not an action still counts, so every phone keeps the same count.
        OnlineMatch.Command command = parsed.orElse(new OnlineMatch.Command(OnlineMatch.Action.AUTO_OFF, -1, 0));
        boolean performed = match.perform(command, event.seat(), salt);
        settledSince = System.currentTimeMillis();
        if (!performed) {
            return;
        }
        switch (command.action()) {
            case AUTO_ON:
                table.computerPlays(actor, true);
                break;
            case AUTO_OFF:
                table.computerPlays(actor, false);
                break;
            case CONTINUE:
                if (question != null) {
                    question.close();
                }
                question = null;
                break;
            case SURPRISE:
                if (surprise != null) {
                    surprise.close();
                }
                surprise = null;
                break;
            default:
                break;
        }
        if (command.action().changesGame()) {
            table.playerActed();
        }
    }

    private static long parseLong(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private void reportLostSync() {
        if (!stopped) {
            stopped = true;
            main.removeCallbacksAndMessages(null);
            lostSync.run();
        }
    }

    @Override
    public void questionAnswered(Game.Answer answer) {
        if (question != null) {
            question.reveal(answer);
        }
    }

    // ------------------------------------------------------------------ what this phone sends by itself

    private void drive() {
        if (game.isOver() || !waiting.isEmpty() || awaitsOwnAction()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (screen.isBusyExceptWindows() || !windowIsOpen()) {
            settledSince = now;
            return;
        }
        Player actor = game.playerToAct();
        if (match.driverOf(actor) != seat) {
            return;
        }
        long waited = now - settledSince;
        boolean computer = table.computerActs();
        boolean computerMoves = computer && waited >= GameController.AUTO_PLAY_DELAY_MILLIS;
        boolean computerCloses = computer && waited >= 2L * GameController.AUTO_PLAY_DELAY_MILLIS;
        switch (game.phase()) {
            case SHOWING_NOTICE:
                if (waited >= NOTICE_MILLIS) {
                    send(new OnlineMatch.Command(OnlineMatch.Action.NOTICE));
                }
                break;
            case AWAITING_MOVE:
                if (game.legalMoves().size() == 1) {
                    if (waited >= GameController.AUTO_MOVE_DELAY_MILLIS) {
                        send(match.move(game.legalMoves().get(0).piece()));
                    }
                } else if (computerMoves) {
                    send(match.move(Move.chooseMove(game.legalMoves(), game.players()).piece()));
                }
                break;
            case AWAITING_ROLL:
                if (computerMoves) {
                    send(new OnlineMatch.Command(OnlineMatch.Action.ROLL));
                }
                break;
            case CHOOSING_VICTIM:
                if (computerMoves) {
                    send(match.victim(Move.chooseVictim(game.surprise().orElseThrow().victims())));
                }
                break;
            case AWAITING_ANSWER:
                if (computerMoves) {
                    send(new OnlineMatch.Command(OnlineMatch.Action.ANSWER,
                            Question.computerAnswer(game.question().orElseThrow(), rng), 0));
                }
                break;
            case SHOWING_ANSWER:
                if (computerCloses) {
                    send(new OnlineMatch.Command(OnlineMatch.Action.CONTINUE));
                }
                break;
            case SHOWING_SURPRISE:
                if (computerCloses) {
                    send(new OnlineMatch.Command(OnlineMatch.Action.SURPRISE));
                }
                break;
            default:
                break;
        }
    }

    private boolean awaitsOwnAction() {
        if (lastSent >= match.handled() && System.currentTimeMillis() - sentAt > RESEND_MILLIS) {
            lastSent = match.handled() - 1;
        }
        return lastSent >= match.handled();
    }

    private void send(OnlineMatch.Command command) {
        int number = Math.max(match.handled(), lastSent + 1);
        lastSent = number;
        sentAt = System.currentTimeMillis();
        sender.accept(RoomMessages.values("c", command.encode(), "n", String.valueOf(number),
                "h", number == match.handled() ? match.digest() : ""));
    }

    // ------------------------------------------------------------------ what the player at this phone presses

    private boolean mayPress() {
        return !stopped && !game.isOver() && isMine(game.playerToAct()) && waiting.isEmpty() && !awaitsOwnAction();
    }

    void rollPressed() {
        if (!mayPress()) {
            return;
        }
        if (table.computerActs()) {
            send(match.control(OnlineMatch.Action.AUTO_OFF, game.playerToAct()));
        } else if (game.phase() == Game.Phase.AWAITING_ROLL && !screen.isBusy()) {
            send(new OnlineMatch.Command(OnlineMatch.Action.ROLL));
        }
    }

    void piecePressed(Piece piece) {
        if (!mayPress() || screen.isBusy()) {
            return;
        }
        boolean move = game.phase() == Game.Phase.AWAITING_MOVE && game.movablePieces().contains(piece);
        boolean victim = game.phase() == Game.Phase.CHOOSING_VICTIM && game.victimChoices().contains(piece);
        if (!move && !victim) {
            return;
        }
        if (table.computerActs()) {
            send(match.control(OnlineMatch.Action.AUTO_OFF, game.playerToAct()));
        }
        send(move ? match.move(piece) : match.victim(piece));
    }

    void noticePressed() {
        if (mayPress() && game.phase() == Game.Phase.SHOWING_NOTICE) {
            send(new OnlineMatch.Command(OnlineMatch.Action.NOTICE));
        }
    }

    void timeRanOut() {
        if (mayPress()) {
            send(match.control(OnlineMatch.Action.AUTO_ON, game.playerToAct()));
        }
    }

    // ------------------------------------------------------------------ the question and surprise windows

    void showQuestion(Player player, Question asked) {
        question = screen.showOnlineQuestion(player, asked, isMine(player), new GameWindows.QuestionListener() {
            @Override
            public Game.Answer answerChosen(int index) {
                if (mayPress() && game.phase() == Game.Phase.AWAITING_ANSWER) {
                    send(new OnlineMatch.Command(OnlineMatch.Action.ANSWER, index, 0));
                }
                return null;
            }

            @Override
            public void questionClosed() {
                if (mayPress() && game.phase() == Game.Phase.SHOWING_ANSWER) {
                    send(new OnlineMatch.Command(OnlineMatch.Action.CONTINUE));
                }
            }
        });
        settledSince = System.currentTimeMillis();
    }

    void showSurprise(Game.SurpriseEvent event) {
        surprise = screen.showOnlineSurprise(event, isMine(game.playerToAct()), () -> {
            if (mayPress() && game.phase() == Game.Phase.SHOWING_SURPRISE) {
                send(new OnlineMatch.Command(OnlineMatch.Action.SURPRISE));
            }
        });
        settledSince = System.currentTimeMillis();
    }
}
