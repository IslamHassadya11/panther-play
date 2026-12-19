package controller;

import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import model.Game;
import model.OnlineMatch;
import model.Player;
import model.QuestionBank;
import model.RoomMessages;
import view.GameWindows;
import view.OnlineScreen;
import view.Texts;

/**
 * Play Online on the phone, as on the computer: it enters a room on the room server (a new one, a friend's one by its
 * code, or a quick match), shows who is in it with their colors and the level, starts the match when the host presses
 * Start Game (or when a quick match is full), and hands the match to the game screen with its online side. When the
 * room or the connection is lost, it says why.
 */
final class OnlineController implements OnlineScreen.Listener {

    /** A player in the room before the match. */
    private static final class Member {
        private final String name;
        private Player.Color wish;
        private boolean away;

        Member(String name, Player.Color wish) {
            this.name = name;
            this.wish = wish;
        }
    }

    private static final int MATCH_START_STEP_MILLIS = 2500;

    private final AppController app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private OnlineScreen screen;
    private RoomClient client;
    private final Map<Integer, Member> members = new TreeMap<>();
    private Game.Level level = Game.Level.EASY;
    private OnlinePlay play;
    private GameController games;
    private String lastName = "";
    private Player.Color myColor = Player.Color.PRESETS.get(0);
    private int settledColor = RoomClient.NO_COLOR;
    private int attempt;
    private int matchSize;
    private Runnable matchStarter;

    /**
     * @param app the app, which starts the match on the game screen
     */
    OnlineController(AppController app) {
        this.app = app;
    }

    /**
     * Opens Play Online.
     *
     * @param online the Play Online screen
     */
    void open(OnlineScreen online) {
        screen = online;
        screen.setMyColor(myColor);
        if (client == null || play != null) {
            screen.showEntry(lastName);
        } else {
            screen.showRoom(client.code(), client.seat() == 0, matchSize);
            showRoom();
        }
    }

    private void showRoom() {
        if (screen == null || client == null) {
            return;
        }
        List<OnlineScreen.Member> shown = new ArrayList<>();
        Map<Integer, Player.Color> colors = colors();
        members.forEach((seat, member) -> shown.add(new OnlineScreen.Member(member.name, seat == 0 && matchSize == 0,
                seat == client.seat(), member.away, colors.get(seat))));
        screen.setMembers(shown);
        screen.setLevel(level);
    }

    private Map<Integer, Player.Color> colors() {
        List<Player.Color> wishes = new ArrayList<>();
        members.values().forEach(member -> wishes.add(member.wish));
        List<Player.Color> given = OnlineMatch.assignColors(wishes);
        Map<Integer, Player.Color> bySeat = new TreeMap<>();
        int i = 0;
        for (Integer seat : members.keySet()) {
            bySeat.put(seat, given.get(i++));
        }
        return bySeat;
    }

    @Override
    public void colorChosen(Player.Color color) {
        if (client == null || play != null) {
            myColor = color;
            screen.setMyColor(color);
            return;
        }
        for (Map.Entry<Integer, Player.Color> other : colors().entrySet()) {
            if (other.getKey() != client.seat() && (other.getValue().rgb() == color.rgb()
                    || other.getValue().isTooSimilarTo(color))) {
                showRoom();
                screen.showRoomMessage(Texts.get("online.problem.color", members.get(other.getKey()).name), true);
                return;
            }
        }
        myColor = color;
        settledColor = color.rgb();
        client.send("color", RoomMessages.values("color", String.valueOf(color.rgb())));
    }

    private void settleMyColor() {
        if (client == null || play != null) {
            return;
        }
        Member me = members.get(client.seat());
        Player.Color mine = colors().get(client.seat());
        if (me != null && mine != null && (me.wish == null || me.wish.rgb() != mine.rgb())
                && settledColor != mine.rgb()) {
            settledColor = mine.rgb();
            client.send("color", RoomMessages.values("color", String.valueOf(mine.rgb())));
        }
    }

    // ------------------------------------------------------------------ the entry

    @Override
    public void createRequested(String name) {
        if (nameIsFine(name)) {
            int color = myColor.rgb();
            enter(name, 0, Game.Level.EASY, () -> RoomClient.create(name, color));
        }
    }

    @Override
    public void matchRequested(String name, int players, Game.Level chosen) {
        if (nameIsFine(name)) {
            int color = myColor.rgb();
            enter(name, players, chosen, () -> RoomClient.match(name, players, chosen.name(), color));
        }
    }

    @Override
    public void joinRequested(String code, String name) {
        if (!nameIsFine(name)) {
            return;
        }
        if (RoomMessages.tidyCode(code).length() != RoomMessages.CODE_LENGTH) {
            screen.showEntryMessage(Texts.get("online.problem.code"), true);
            return;
        }
        int color = myColor.rgb();
        enter(name, 0, Game.Level.EASY, () -> RoomClient.join(code, name, color));
    }

    private boolean nameIsFine(String name) {
        if (Player.isValidName(name)) {
            return true;
        }
        screen.showEntryMessage(Texts.get("online.problem.name", Player.NAME_MAX_LENGTH), true);
        return false;
    }

    /** Opens a room on the room server. */
    private interface Entry {
        RoomClient open() throws IOException, RoomClient.Refused;
    }

    private void enter(String name, int waitsFor, Game.Level chosen, Entry entry) {
        if (client != null) {
            return;
        }
        lastName = name;
        int mine = ++attempt;
        screen.setBusy(true);
        Thread worker = new Thread(() -> {
            RoomClient opened = null;
            String problem = null;
            try {
                opened = entry.open();
            } catch (RoomClient.Refused ex) {
                problem = "online.problem." + ex.reason();
            } catch (IOException ex) {
                problem = "online.problem.unreachable";
            }
            RoomClient result = opened;
            String failed = problem;
            main.post(() -> entered(mine, result, failed, waitsFor, chosen));
        }, "room-enter");
        worker.setDaemon(true);
        worker.start();
    }

    private void entered(int tried, RoomClient opened, String problem, int waitsFor, Game.Level chosen) {
        if (tried != attempt || client != null) {
            if (opened != null) {
                opened.leave();
            }
            return;
        }
        screen.setBusy(false);
        if (opened == null) {
            screen.showEntryMessage(problemText(problem), true);
            return;
        }
        client = opened;
        play = null;
        members.clear();
        level = chosen;
        matchSize = waitsFor;
        settledColor = RoomClient.NO_COLOR;
        screen.showRoom(opened.code(), opened.seat() == 0, matchSize);
        showRoom();
        RoomClient room = opened;
        opened.listen(new RoomClient.Listener() {
            @Override
            public void event(RoomMessages.Event event) {
                if (room == client) {
                    handle(event);
                }
            }

            @Override
            public void connection(boolean connected) {
                if (room == client) {
                    connectionChanged(connected);
                }
            }

            @Override
            public void roomGone() {
                if (room == client) {
                    roomLost("online.problem.gone");
                }
            }
        });
    }

    private static String problemText(String key) {
        String text = Texts.get(key, Player.NAME_MAX_LENGTH);
        return text.endsWith(key) || text.isBlank() ? Texts.get("online.problem.unreachable") : text;
    }

    // ------------------------------------------------------------------ the room

    @Override
    public void levelChosen(Game.Level chosen) {
        if (client == null || client.seat() != 0 || play != null || matchSize > 0) {
            return;
        }
        if (!QuestionBank.instance().canPlay(chosen)) {
            screen.setLevel(level);
            screen.showRoomMessage(Texts.get("online.problem.questions"), true);
            return;
        }
        client.send("level", RoomMessages.values("level", chosen.name()));
    }

    @Override
    public void startRequested() {
        if (client == null || client.seat() != 0 || play != null || matchSize > 0
                || members.size() < Player.MIN_PLAYERS) {
            return;
        }
        if (!sendStart()) {
            screen.showRoomMessage(Texts.get("online.problem.questions"), true);
        }
    }

    private boolean sendStart() {
        QuestionBank bank = QuestionBank.instance();
        if (!bank.canPlay(level)) {
            return false;
        }
        try {
            String questions = OnlineMatch.encodeQuestions(bank.questions());
            client.send("start", RoomMessages.values("questions", questions));
            return true;
        } catch (UncheckedIOException ex) {
            return false;
        }
    }

    private void startMatchWhenFull() {
        if (matchStarter != null) {
            main.removeCallbacks(matchStarter);
            matchStarter = null;
        }
        if (client == null || play != null || matchSize == 0 || members.size() != matchSize) {
            return;
        }
        RoomClient room = client;
        int turn = new ArrayList<>(members.keySet()).indexOf(room.seat());
        matchStarter = () -> {
            if (client == room && play == null && members.size() == matchSize) {
                sendStart();
            }
        };
        main.postDelayed(matchStarter, Math.max(1, turn * MATCH_START_STEP_MILLIS));
    }

    @Override
    public void leaveRequested() {
        leaveRoom();
        screen.showEntry(lastName);
    }

    @Override
    public void onlineClosed() {
        attempt++;
        leaveRoom();
        app.showMenu();
    }

    @Override
    public void settingsChosen() {
        app.settingsChosen();
    }

    private void handle(RoomMessages.Event event) {
        if (play != null) {
            play.receive(event);
            return;
        }
        switch (event.type()) {
            case JOINED:
                members.put(event.seat(), new Member(event.get("name"), OnlineMatch.colorOf(event.get("color"))));
                break;
            case COLOR: {
                Member member = members.get(event.seat());
                if (member != null) {
                    member.wish = OnlineMatch.colorOf(event.get("color"));
                }
                break;
            }
            case LEFT:
                members.remove(event.seat());
                break;
            case AWAY:
            case BACK: {
                Member member = members.get(event.seat());
                if (member != null) {
                    member.away = event.type() == RoomMessages.Type.AWAY;
                }
                break;
            }
            case LEVEL:
                try {
                    level = Game.Level.valueOf(event.get("level"));
                } catch (IllegalArgumentException ex) {
                    // A level this game does not know is ignored.
                }
                break;
            case CLOSED:
                roomLost("online.problem.closed");
                return;
            case START:
                startMatch(event);
                return;
            default:
                break;
        }
        showRoom();
        settleMyColor();
        startMatchWhenFull();
    }

    private void startMatch(RoomMessages.Event start) {
        OnlineMatch match;
        try {
            match = new OnlineMatch(start);
        } catch (RuntimeException ex) {
            roomLost("online.problem.start");
            return;
        }
        RoomClient room = client;
        games = app.startOnlineMatch(match.game());
        if (games == null) {
            leaveRoom();
            screen.showEntry(lastName);
            return;
        }
        play = new OnlinePlay(games, match, room.seat(), values -> room.send("command", values),
                () -> roomLost("online.problem.sync"));
        games.playOnline(play);
    }

    private void connectionChanged(boolean connected) {
        if (play != null) {
            if (!connected) {
                app.showOnlineProblem(Texts.get("online.connectionLost"));
            }
        } else if (client != null) {
            if (connected) {
                showRoom();
            } else {
                screen.showRoomMessage(Texts.get("online.connectionLost"), true);
            }
        }
    }

    private void roomLost(String reason) {
        boolean inMatch = play != null;
        if (inMatch && games != null) {
            games.stop();
        }
        leaveRoom();
        if (inMatch) {
            app.showMenu();
            app.showOnlineProblem(Texts.get(reason) + "\n\n" + Texts.get("online.problem.fix"));
        } else if (screen != null) {
            screen.showEntry(lastName);
            screen.showEntryMessage(Texts.get(reason), true);
        }
    }

    /** The player left the online match from the game screen: the computer plays on for them. */
    void leaveMatch() {
        if (games != null) {
            games.stop();
        }
        leaveRoom();
    }

    /** The online match is over: the room is left. */
    void matchEnded() {
        if (play != null) {
            leaveRoom();
        }
    }

    /** @return {@code true} while this phone plays an online match */
    boolean isPlaying() {
        return play != null;
    }

    private void leaveRoom() {
        RoomClient room = client;
        client = null;
        if (play != null) {
            play.stop();
        }
        play = null;
        matchSize = 0;
        if (matchStarter != null) {
            main.removeCallbacks(matchStarter);
            matchStarter = null;
        }
        members.clear();
        if (room != null) {
            room.leave();
        }
    }
}
