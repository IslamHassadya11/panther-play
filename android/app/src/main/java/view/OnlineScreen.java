package view;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import model.Game;
import model.Player;

/**
 * Play Online, as on the computer's phone screen: on entry YOUR NAME with the panther and the color, With friends
 * (CREATE A ROOM, or a room code and JOIN ROOM) or With anyone (the number of players and the level, FIND A MATCH);
 * in a room the code in four big boxes with COPY, the players with HOST and YOU and their colors, the level, and
 * LEAVE ROOM and START GAME.
 */
public final class OnlineScreen extends FrameLayout {

    /** Told what the player does on Play Online. */
    public interface Listener {
        void createRequested(String name);

        void joinRequested(String code, String name);

        void matchRequested(String name, int players, Game.Level level);

        void colorChosen(Player.Color color);

        void levelChosen(Game.Level level);

        void startRequested();

        void leaveRequested();

        void onlineClosed();

        void settingsChosen();
    }

    /**
     * A player of the room, as the room screen shows it.
     *
     * @param name  the name
     * @param host  {@code true} for the host
     * @param me    {@code true} for the player at this phone
     * @param away  {@code true} while the connection is lost
     * @param color the color the player gets
     */
    public record Member(String name, boolean host, boolean me, boolean away, Player.Color color) {
    }

    private final Listener listener;
    private Player.Color color = Player.Color.PRESETS.get(0);
    private boolean anyone;
    private int matchPlayers = 2;
    private Game.Level matchLevel = Game.Level.EASY;
    private String name = "";
    private String message = "";
    private boolean messageIsProblem;
    private boolean busy;
    // The room.
    private boolean inRoom;
    private String code = "";
    private boolean host;
    private int matchSize;
    private List<Member> members = List.of();
    private Game.Level level = Game.Level.EASY;

    /**
     * @param context  the app
     * @param listener told what the player does
     */
    public OnlineScreen(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        rebuild();
    }

    /** @param chosen the color the player wishes */
    public void setMyColor(Player.Color chosen) {
        color = chosen;
        rebuild();
    }

    /** Shows the entry, with the name typed last time. */
    public void showEntry(String lastName) {
        inRoom = false;
        name = lastName == null ? "" : lastName;
        busy = false;
        rebuild();
    }

    /** Shows a line under the entry: a problem in red, or news. */
    public void showEntryMessage(String text, boolean problem) {
        message = text;
        messageIsProblem = problem;
        busy = false;
        rebuild();
    }

    /** @param on {@code true} while the phone connects to the room server */
    public void setBusy(boolean on) {
        busy = on;
        if (on) {
            message = Texts.get("online.connecting");
            messageIsProblem = false;
        }
        rebuild();
    }

    /** Shows a room: its code, and whether this player is its host or the room is a quick match. */
    public void showRoom(String roomCode, boolean isHost, int size) {
        inRoom = true;
        code = roomCode;
        host = isHost;
        matchSize = size;
        message = "";
        rebuild();
    }

    /** @param shown the players of the room */
    public void setMembers(List<Member> shown) {
        members = List.copyOf(shown);
        rebuild();
    }

    /** @param chosen the level of the room */
    public void setLevel(Game.Level chosen) {
        level = chosen;
        rebuild();
    }

    /** Shows a line in the room: a problem in red, or news. */
    public void showRoomMessage(String text, boolean problem) {
        message = text;
        messageIsProblem = problem;
        rebuild();
    }

    private void rebuild() {
        removeAllViews();
        Context context = getContext();
        LinearLayout column = Widgets.column(context);
        column.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(22));
        Widgets.ComicKey back = Widgets.smallKey(context, "← " + Texts.upper("common.back"), Widgets.CYAN_BLUE);
        back.setOnClickListener(v -> listener.onlineClosed());
        Widgets.RoundKey gear = Widgets.gear(context);
        gear.setOnClickListener(v -> listener.settingsChosen());
        column.addView(StartScreens.topLine(context, back, null, gear));
        if (inRoom) {
            buildRoom(context, column);
        } else {
            buildEntry(context, column);
        }
        addView(StartScreens.scrolling(context, column));
        setLayoutDirection(Texts.language().isRightToLeft() ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
    }

    // ------------------------------------------------------------------ the entry

    private void buildEntry(Context context, LinearLayout column) {
        column.addView(new Widgets.Title(context, Texts.get("online.title"), 32), Widgets.wide(4, 10));
        LinearLayout card = Widgets.card(context);
        card.addView(Widgets.label(context, Texts.get("online.name").toUpperCase(Texts.locale()), 12, true,
                Ui.muted()));
        LinearLayout nameRow = Widgets.row(context);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView panther = StartScreens.picture(context, Ui.avatar(Ui.solid(color.rgb())), 44);
        nameRow.addView(panther);
        EditText field = Widgets.field(context, Texts.get("setup.namePlaceholder"));
        field.setText(name);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(Player.NAME_MAX_LENGTH)});
        field.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                name = s.toString();
            }
        });
        LinearLayout.LayoutParams fieldParams = Widgets.share(1);
        fieldParams.setMarginStart(Ui.dp(10));
        nameRow.addView(field, fieldParams);
        card.addView(nameRow, Widgets.wide(4, 6));
        card.addView(colorPill(context), Widgets.wide(0, 10));
        // With friends or with anyone.
        Widgets.Choice<Boolean> tabs = new Widgets.Choice<>(context, List.of(false, true),
                List.of(Texts.get("online.tabFriends"), Texts.get("online.tabAnyone")), anyone);
        tabs.setListener(v -> {
            anyone = v;
            rebuild();
        });
        card.addView(tabs, Widgets.wide(0, 10));
        View line = new View(context);
        line.setBackgroundColor(Ui.ink());
        card.addView(line, Widgets.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(2)));
        if (!anyone) {
            Widgets.ComicKey create = new Widgets.ComicKey(context, Texts.upper("online.create"), Widgets.PURPLE);
            create.setOnClickListener(v -> listener.createRequested(name.strip()));
            create.setEnabled(!busy);
            card.addView(create, Widgets.wide(12, 8));
            card.addView(Widgets.label(context, Texts.get("online.orJoin"), 13, true, 0xFF0E7490),
                    Widgets.wide(2, 6));
            card.addView(Widgets.label(context, Texts.get("online.codeHint").toUpperCase(Texts.locale()), 12, true,
                    Ui.muted()));
            LinearLayout joinRow = Widgets.row(context);
            joinRow.setGravity(Gravity.CENTER_VERTICAL);
            EditText codeField = Widgets.field(context, "");
            codeField.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4), new InputFilter.AllCaps()});
            joinRow.addView(codeField, Widgets.share(1));
            Widgets.ComicKey join = new Widgets.ComicKey(context, Texts.upper("online.join"), Widgets.CYAN_BLUE)
                    .size(42, 18);
            join.setOnClickListener(v -> listener.joinRequested(codeField.getText().toString(), name.strip()));
            join.setEnabled(!busy);
            LinearLayout.LayoutParams joinParams = Widgets.share(1);
            joinParams.setMarginStart(Ui.dp(10));
            joinRow.addView(join, joinParams);
            card.addView(joinRow, Widgets.wide(4, 0));
        } else {
            card.addView(Widgets.label(context, Texts.get("online.matchIntro", matchPlayers), 13, false, Ui.muted()),
                    Widgets.wide(8, 6));
            Widgets.Choice<Integer> size = new Widgets.Choice<>(context, List.of(2, 3, 4), List.of("2", "3", "4"),
                    matchPlayers);
            size.setListener(v -> {
                matchPlayers = v;
                rebuild();
            });
            card.addView(size, Widgets.wide(0, 6));
            Widgets.Choice<Game.Level> levels = new Widgets.Choice<>(context, List.of(Game.Level.values()),
                    List.of(Texts.level(Game.Level.EASY), Texts.level(Game.Level.MEDIUM),
                            Texts.level(Game.Level.HARD)), matchLevel);
            levels.setListener(v -> matchLevel = v);
            card.addView(levels, Widgets.wide(0, 10));
            Widgets.ComicKey find = new Widgets.ComicKey(context, Texts.upper("online.match"), Widgets.PURPLE);
            find.setOnClickListener(v -> listener.matchRequested(name.strip(), matchPlayers, matchLevel));
            find.setEnabled(!busy);
            card.addView(find, Widgets.wide(4, 0));
        }
        if (!message.isEmpty()) {
            card.addView(Widgets.label(context, message, 13, true, messageIsProblem ? Ui.RED : Ui.muted()),
                    Widgets.wide(10, 0));
        }
        column.addView(card, Widgets.wide(0, 0));
    }

    private View colorPill(Context context) {
        TextView pill = Widgets.pill(context, "● " + Texts.color(color), false);
        Widgets.stylePill(pill, true, Ui.mix(Ui.solid(color.rgb()), Ui.card(), 0.75));
        pill.setOnClickListener(v -> pickColor());
        LinearLayout holder = Widgets.row(context);
        holder.addView(pill);
        return holder;
    }

    private void pickColor() {
        Stage stage = stage();
        if (stage == null) {
            return;
        }
        Context context = getContext();
        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, Texts.upper("color.pick"), 28), Widgets.wide(0, 8));
        Stage.Window[] window = new Stage.Window[1];
        android.widget.GridLayout grid = new android.widget.GridLayout(context);
        grid.setColumnCount(3);
        for (Player.Color preset : Player.Color.PRESETS) {
            TextView pill = Widgets.pill(context, Texts.color(preset), false);
            GradientDrawable box = new GradientDrawable();
            box.setCornerRadius(Ui.dp(20));
            box.setColor(Ui.solid(preset.rgb()));
            box.setStroke(Ui.dp(2), Ui.ink());
            pill.setBackground(box);
            pill.setTextColor(Ui.isLight(Ui.solid(preset.rgb())) ? Ui.INK : 0xFFFFFFFF);
            android.widget.GridLayout.LayoutParams params = new android.widget.GridLayout.LayoutParams();
            params.width = 0;
            params.columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f);
            params.setMargins(Ui.dp(4), Ui.dp(4), Ui.dp(4), Ui.dp(4));
            pill.setOnClickListener(v -> {
                window[0].close();
                listener.colorChosen(preset);
            });
            grid.addView(pill, params);
        }
        card.addView(grid);
        window[0] = stage.open(card, null);
    }

    private Stage stage() {
        View view = this;
        while (view != null && !(view instanceof Stage)) {
            view = view.getParent() instanceof View ? (View) view.getParent() : null;
        }
        return (Stage) view;
    }

    // ------------------------------------------------------------------ the room

    private void buildRoom(Context context, LinearLayout column) {
        column.addView(new Widgets.Title(context, Texts.get(matchSize > 0 ? "online.matchTitle"
                : "online.roomTitleShort"), 32), Widgets.wide(4, 10));
        if (matchSize == 0) {
            LinearLayout boxes = Widgets.row(context);
            boxes.setGravity(Gravity.CENTER);
            for (int i = 0; i < code.length(); i++) {
                TextView letter = Widgets.label(context, String.valueOf(code.charAt(i)), 34, true, Ui.text());
                letter.setTypeface(Ui.comic("A"));
                letter.setGravity(Gravity.CENTER);
                letter.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
                letter.setIncludeFontPadding(false);
                letter.setBackground(new Ui.ComicDrawable(new int[]{Ui.card()}, 12, 2.5f, 4));
                LinearLayout.LayoutParams box = Widgets.lp(Ui.dp(58), Ui.dp(64));
                box.setMargins(Ui.dp(5), 0, Ui.dp(5), 0);
                boxes.addView(letter, box);
            }
            column.addView(boxes, Widgets.wide(0, 8));
            Widgets.ComicKey copy = Widgets.smallKey(context, Texts.upper("online.copy"), Widgets.CYAN_BLUE);
            copy.setOnClickListener(v -> {
                ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(ClipData.newPlainText("room", code));
                }
                showRoomMessage(Texts.get("online.copied"), false);
            });
            LinearLayout copyRow = Widgets.row(context);
            copyRow.setGravity(Gravity.CENTER);
            copyRow.addView(copy);
            column.addView(copyRow, Widgets.wide(0, 4));
            TextView intro = Widgets.label(context, Texts.get("online.roomIntro"), 13, false, 0xFF0E7490);
            intro.setGravity(Gravity.CENTER);
            column.addView(intro, Widgets.wide(0, 10));
        } else {
            TextView intro = Widgets.label(context, members.size() == matchSize ? Texts.get("online.matchStarting")
                    : Texts.get("online.matchWaiting", members.size(), matchSize), 14, true, 0xFF0E7490);
            intro.setGravity(Gravity.CENTER);
            column.addView(intro, Widgets.wide(0, 10));
        }
        LinearLayout card = Widgets.card(context);
        int seats = matchSize > 0 ? matchSize : Player.MAX_PLAYERS;
        card.addView(Widgets.label(context, Texts.get("online.playersCount", members.size(), seats)
                .toUpperCase(Texts.locale()), 12, true, Ui.muted()), Widgets.wide(0, 6));
        for (int i = 0; i < seats; i++) {
            LinearLayout row = Widgets.row(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            Member member = i < members.size() ? members.get(i) : null;
            int shown = member != null && member.color() != null ? Ui.solid(member.color().rgb())
                    : Ui.solid(Player.Color.PRESETS.get(i % Player.Color.PRESETS.size()).rgb());
            row.addView(StartScreens.picture(context, Ui.avatar(shown), 40));
            LinearLayout words = Widgets.column(context);
            if (member == null) {
                words.addView(Widgets.label(context, Texts.get("online.emptySeat"), 14, false, Ui.muted()));
            } else {
                words.addView(Widgets.label(context, member.name(), 16, true, Ui.text()));
                if (member.away()) {
                    words.addView(Widgets.label(context, Texts.get("online.away"), 12, false, Ui.RED));
                }
            }
            LinearLayout.LayoutParams wordsParams = Widgets.share(1);
            wordsParams.setMarginStart(Ui.dp(10));
            row.addView(words, wordsParams);
            if (member != null) {
                LinearLayout tags = Widgets.column(context);
                tags.setGravity(Gravity.END);
                LinearLayout pills = Widgets.row(context);
                if (member.host()) {
                    pills.addView(tag(context, Texts.get("online.host"), 0xFFFF8A2B));
                }
                if (member.me()) {
                    pills.addView(tag(context, Texts.get("online.you"), 0xFF2CE5FF));
                }
                tags.addView(pills);
                if (member.me() && member.color() != null) {
                    color = member.color();
                    tags.addView(colorPill(context), Widgets.wide(4, 0));
                }
                row.addView(tags);
            }
            card.addView(row, Widgets.wide(4, 4));
        }
        column.addView(card, Widgets.wide(0, 10));
        if (matchSize == 0) {
            Widgets.Choice<Game.Level> levels = new Widgets.Choice<>(context, List.of(Game.Level.values()),
                    List.of(Texts.level(Game.Level.EASY), Texts.level(Game.Level.MEDIUM),
                            Texts.level(Game.Level.HARD)), level);
            levels.setListener(listener::levelChosen);
            levels.setEnabled(host);
            LinearLayout levelRow = Widgets.row(context);
            levelRow.setGravity(Gravity.CENTER);
            levelRow.addView(levels);
            column.addView(levelRow, Widgets.wide(0, 6));
            String hint = !host ? Texts.get("online.waitingForHost")
                    : members.size() < Player.MIN_PLAYERS ? Texts.get("online.needPlayers")
                    : Texts.get("online.readyToStart");
            TextView hintLine = Widgets.label(context, hint, 13, true, 0xFF0E7490);
            hintLine.setGravity(Gravity.CENTER);
            column.addView(hintLine, Widgets.wide(0, 10));
        }
        if (!message.isEmpty()) {
            TextView line = Widgets.label(context, message, 13, true, messageIsProblem ? Ui.RED : Ui.muted());
            line.setGravity(Gravity.CENTER);
            column.addView(line, Widgets.wide(0, 8));
        }
        LinearLayout keys = Widgets.row(context);
        Widgets.ComicKey leave = new Widgets.ComicKey(context, Texts.upper("online.leave"), Widgets.RED).size(46, 19);
        leave.setOnClickListener(v -> listener.leaveRequested());
        keys.addView(leave, Widgets.share(1));
        if (host && matchSize == 0) {
            Widgets.ComicKey start = new Widgets.ComicKey(context, Texts.upper("online.start"), Widgets.GREEN)
                    .size(46, 19);
            start.setOnClickListener(v -> listener.startRequested());
            start.setEnabled(members.size() >= Player.MIN_PLAYERS);
            LinearLayout.LayoutParams gap = Widgets.share(1);
            gap.setMarginStart(Ui.dp(10));
            keys.addView(start, gap);
        }
        column.addView(keys, Widgets.wide(0, 0));
    }

    private static TextView tag(Context context, String text, int color) {
        TextView tag = Widgets.label(context, text, 11, true, Ui.INK);
        tag.setTypeface(Ui.comic(text));
        tag.setPadding(Ui.dp(8), Ui.dp(2), Ui.dp(8), Ui.dp(2));
        tag.setBackground(GameWindows.rounded(color, Ui.INK));
        LinearLayout.LayoutParams params = Widgets.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMarginStart(Ui.dp(4));
        tag.setLayoutParams(params);
        return tag;
    }
}
