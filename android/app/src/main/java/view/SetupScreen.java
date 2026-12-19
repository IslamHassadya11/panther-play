package view;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import model.Board;
import model.ComputerPlayer;
import model.Game;
import model.Player;

/**
 * NEW GAME on a phone, as in the approved phone mock-up: Additional content, the number of players, the level, a
 * card for every player with the corner, the name and the color (and Person or CPU with its skill when Additional
 * content is on, with MORE MODES: vs Computer, 2 vs 2 and Elimination), what is still missing, and START GAME.
 */
public final class SetupScreen extends LinearLayout {

    /** Told what the user does on NEW GAME. */
    public interface Listener {
        void startRequested(Game.Level level, Game.Mode mode, List<Player.Setup> setups);

        void backChosen();

        void settingsChosen();
    }

    /** The colors the players get first, in the order of their seats (top-left and on clockwise). */
    private static final String[] FIRST_COLORS = {"Green", "Blue", "Yellow", "Red"};

    private final Listener listener;
    private final Widgets.Switch additional;
    private final Widgets.Choice<Integer> count;
    private final Widgets.Choice<Game.Level> level;
    private final Widgets.Choice<String> modes;
    private final LinearLayout modesBox;
    private final TextView hint;
    private final LinearLayout rows;
    private final TextView status;
    private final Widgets.ComicKey start;
    private final List<Row> players = new ArrayList<>();
    private final List<Player.Color> colors = new ArrayList<>();
    private final List<String> names = new ArrayList<>();
    private final List<Boolean> computers = new ArrayList<>();
    private final List<ComputerPlayer.Skill> skills = new ArrayList<>();

    /**
     * @param context  the app
     * @param playable the levels that can be played now (Medium and Hard need the question bank)
     * @param listener told what the user does
     */
    public SetupScreen(Context context, List<Game.Level> playable, Listener listener) {
        super(context);
        this.listener = listener;
        setOrientation(VERTICAL);
        for (int i = 0; i < 4; i++) {
            colors.add(preset(FIRST_COLORS[i]));
            names.add("");
            computers.add(false);
            skills.add(ComputerPlayer.Skill.MEDIUM);
        }
        LinearLayout column = Widgets.column(context);
        Widgets.ComicKey back = Widgets.smallKey(context, "← " + Texts.upper("common.back"), Widgets.CYAN_BLUE);
        back.setOnClickListener(v -> listener.backChosen());
        Widgets.RoundKey gear = Widgets.gear(context);
        gear.setOnClickListener(v -> listener.settingsChosen());
        column.addView(StartScreens.topLine(context, back, null, gear));

        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, Texts.upper("setup.title"), 34), Widgets.wide(0, 4));
        LinearLayout additionalRow = Widgets.row(context);
        additional = new Widgets.Switch(context, false);
        additional.setContentDescription(Texts.get("setup.additional"));
        additionalRow.addView(additional);
        TextView additionalWords = Widgets.label(context, Texts.get("setup.additional"), 15, true, Ui.text());
        LinearLayout.LayoutParams wordsParams = Widgets.share(1);
        wordsParams.setMarginStart(Ui.dp(10));
        additionalRow.addView(additionalWords, wordsParams);
        card.addView(additionalRow, Widgets.wide(4, 10));
        modesBox = Widgets.column(context);
        modesBox.addView(Widgets.heading(context, Texts.get("setup.moreModes")));
        modes = new Widgets.Choice<>(context, List.of("NONE", "COMPUTER", "TEAMS", "ELIMINATION"),
                List.of("-", Texts.get("setup.mode.computer"), Texts.get("setup.mode.teams"),
                        Texts.get("setup.mode.elimination")), "NONE");
        android.widget.HorizontalScrollView modesScroll = new android.widget.HorizontalScrollView(context);
        modesScroll.setHorizontalScrollBarEnabled(false);
        modesScroll.addView(modes);
        modesBox.addView(modesScroll, Widgets.wide(6, 10));
        modesBox.setVisibility(GONE);
        card.addView(modesBox);
        card.addView(Widgets.heading(context, Texts.get("setup.players")));
        count = new Widgets.Choice<>(context, List.of(2, 3, 4), List.of("2", "3", "4"), 2);
        card.addView(count, Widgets.wide(6, 10));
        card.addView(Widgets.heading(context, Texts.get("setup.level")));
        level = new Widgets.Choice<>(context, List.of(Game.Level.EASY, Game.Level.MEDIUM, Game.Level.HARD),
                List.of(Texts.get("level.EASY"), Texts.get("level.MEDIUM"), Texts.get("level.HARD")),
                Game.Level.EASY);
        for (Game.Level l : Game.Level.values()) {
            level.setChoiceEnabled(l, playable.contains(l));
        }
        card.addView(level, Widgets.wide(6, 0));
        column.addView(card, Widgets.wide(6, 10));
        hint = Widgets.label(context, "", 13, false, Ui.muted());
        column.addView(hint, Widgets.wide(0, 10));
        rows = Widgets.column(context);
        column.addView(rows);
        status = Widgets.label(context, "", 14, false, Ui.SKY);
        column.addView(status, Widgets.wide(6, 10));
        ScrollView scroll = StartScreens.scrolling(context, column);
        addView(scroll, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        start = new Widgets.ComicKey(context, Texts.upper("setup.start"), Widgets.PINK_PURPLE).size(52, 28);
        start.setOnClickListener(v -> startPressed());
        LayoutParams startParams = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        startParams.setMargins(Ui.dp(16), Ui.dp(4), Ui.dp(16), Ui.dp(14));
        addView(start, startParams);

        additional.setListener(on -> {
            modesBox.setVisibility(on ? VISIBLE : GONE);
            if (!on) {
                modes.choose("NONE", false);
                for (int i = 0; i < 4; i++) {
                    computers.set(i, false);
                }
            }
            rebuildRows();
        });
        modes.setListener(mode -> {
            if (mode.equals("TEAMS")) {
                count.choose(4, false);
            }
            if (mode.equals("COMPUTER")) {
                for (int i = 1; i < 4; i++) {
                    computers.set(i, true);
                }
                computers.set(0, false);
            }
            rebuildRows();
        });
        count.setListener(n -> {
            if (n != 4 && modes.chosen().equals("TEAMS")) {
                modes.choose("NONE", false);
            }
            rebuildRows();
        });
        level.setListener(l -> check());
        rebuildRows();
    }

    private static Player.Color preset(String name) {
        for (Player.Color color : Player.Color.PRESETS) {
            if (color.name().equals(name)) {
                return color;
            }
        }
        return Player.Color.PRESETS.get(0);
    }

    private Game.Mode mode() {
        switch (modes.chosen()) {
            case "TEAMS":
                return Game.Mode.TEAMS;
            case "ELIMINATION":
                return Game.Mode.ELIMINATION;
            default:
                return Game.Mode.CLASSIC;
        }
    }

    /** One player's card: the panther, PLAYER 1 and the corner, the name, the color, and Person or CPU. */
    private final class Row {
        final int index;
        final LinearLayout card;
        final EditText name;
        final TextView color;
        final ImageView face;

        Row(Context context, int index, Board.Seat seat) {
            this.index = index;
            card = Widgets.card(context);
            card.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(14), Ui.dp(14));
            LinearLayout line = Widgets.row(context);
            face = StartScreens.picture(context, Ui.avatar(Ui.solid(colors.get(index).rgb())), 44);
            line.addView(face);
            LinearLayout right = Widgets.column(context);
            right.addView(Widgets.heading(context, Texts.get("setup.player", index + 1) + "  "
                    + Texts.get("setup.corner", Texts.get("seat." + seat.name()))));
            LinearLayout fields = Widgets.row(context);
            name = Widgets.field(context, computers.get(index) ? Texts.get("setup.computerName", index + 1)
                    : Texts.get("setup.namePlaceholder"));
            name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(10)});
            name.setText(names.get(index));
            name.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {
                }

                @Override
                public void onTextChanged(CharSequence s, int a, int b, int c) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    names.set(index, s.toString());
                    check();
                }
            });
            fields.addView(name, Widgets.share(1));
            color = Widgets.pill(context, "● " + Texts.color(colors.get(index)), false);
            color.setTextColor(Ui.text());
            color.setOnClickListener(v -> pickColor(this));
            LinearLayout.LayoutParams colorParams = Widgets.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            colorParams.setMarginStart(Ui.dp(8));
            fields.addView(color, colorParams);
            right.addView(fields, Widgets.wide(4, 0));
            if (additional.isOn()) {
                LinearLayout who = Widgets.row(context);
                Widgets.Choice<Boolean> person = new Widgets.Choice<>(context, List.of(false, true),
                        List.of(Texts.get("setup.who.PERSON"), Texts.get("setup.who.CPU")), computers.get(index));
                person.setListener(cpu -> {
                    computers.set(index, cpu);
                    rebuildRows();
                });
                who.addView(person);
                right.addView(who, Widgets.wide(8, 0));
                if (computers.get(index)) {
                    Widgets.Choice<ComputerPlayer.Skill> skill = new Widgets.Choice<>(context,
                            List.of(ComputerPlayer.Skill.EASY, ComputerPlayer.Skill.MEDIUM, ComputerPlayer.Skill.HARD),
                            List.of(Texts.get("setup.skill.EASY"), Texts.get("setup.skill.MEDIUM"),
                                    Texts.get("setup.skill.HARD")), skills.get(index));
                    skill.setListener(s -> skills.set(index, s));
                    right.addView(skill, Widgets.wide(6, 0));
                }
            }
            LinearLayout.LayoutParams rightParams = Widgets.share(1);
            rightParams.setMarginStart(Ui.dp(10));
            line.addView(right, rightParams);
            card.addView(line);
            styleColor();
        }

        void styleColor() {
            int rgb = Ui.solid(colors.get(index).rgb());
            GradientDrawable box = new GradientDrawable();
            box.setCornerRadius(Ui.dp(20));
            box.setColor(Ui.mix(rgb, Ui.card(), 0.8));
            box.setStroke(Ui.dp(2), Ui.ink());
            color.setBackground(box);
            color.setText("● " + Texts.color(colors.get(index)));
            face.setImageBitmap(Ui.avatar(rgb));
        }
    }

    private void rebuildRows() {
        rows.removeAllViews();
        players.clear();
        int n = count.chosen();
        List<Board.Seat> seats = Board.Seat.forPlayers(n);
        boolean teams = mode() == Game.Mode.TEAMS;
        for (int i = 0; i < n; i++) {
            if (teams) {
                colors.set(i, Game.defaultTeamColor(i % 2));
            } else if (i < FIRST_COLORS.length && n == 2 && i == 1 && colors.get(1).name().equals("Blue")) {
                colors.set(i, preset("Blue"));
            }
            Row row = new Row(getContext(), i, seats.get(i));
            players.add(row);
            rows.addView(row.card, Widgets.wide(0, 10));
        }
        if (teams) {
            hint.setText(Texts.get("setup.teamsHint", Texts.get("color." + Game.defaultTeamColor(0).name()),
                    Texts.get("color." + Game.defaultTeamColor(1).name())));
        } else if (mode() == Game.Mode.ELIMINATION) {
            hint.setText(Texts.get("setup.eliminationHint"));
        } else {
            hint.setText(Texts.get(n == 2 ? "setup.seatingTwo" : "setup.seatingMore") + " "
                    + Texts.get("setup.computerHint"));
        }
        check();
    }

    private void pickColor(Row row) {
        if (mode() == Game.Mode.TEAMS) {
            return;
        }
        Context context = getContext();
        Stage stage = (Stage) findStage();
        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, Texts.upper("color.pick"), 28), Widgets.wide(0, 8));
        GridLayout grid = new GridLayout(context);
        grid.setColumnCount(3);
        Stage.Window[] window = new Stage.Window[1];
        for (Player.Color color : Player.Color.PRESETS) {
            TextView pill = Widgets.pill(context, Texts.get("color." + color.name()), false);
            GradientDrawable box = new GradientDrawable();
            box.setCornerRadius(Ui.dp(20));
            box.setColor(Ui.solid(color.rgb()));
            box.setStroke(Ui.dp(2), Ui.ink());
            pill.setBackground(box);
            pill.setTextColor(Ui.isLight(Ui.solid(color.rgb())) ? Ui.INK : 0xFFFFFFFF);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(Ui.dp(4), Ui.dp(4), Ui.dp(4), Ui.dp(4));
            pill.setOnClickListener(v -> {
                colors.set(row.index, color);
                row.styleColor();
                window[0].close();
                check();
            });
            grid.addView(pill, params);
        }
        card.addView(grid);
        // Any other color, in our own PICK ANY COLOR window, as on the computer.
        Widgets.ComicKey custom = new Widgets.ComicKey(context, Texts.upper("color.customButton"), Widgets.CYAN_BLUE)
                .size(40, 18);
        custom.setOnClickListener(v -> {
            window[0].close();
            pickAnyColor(row);
        });
        card.addView(custom, Widgets.wide(10, 0));
        if (stage != null) {
            window[0] = stage.open(card, null);
        }
    }

    /**
     * Opens PICK ANY COLOR for a player: the field of shades, the rainbow bar and the panther in the chosen color, with
     * CANCEL and OK.
     */
    private void pickAnyColor(Row row) {
        Context context = getContext();
        Stage stage = (Stage) findStage();
        if (stage == null) {
            return;
        }
        LinearLayout card = Widgets.card(context);
        card.addView(new Widgets.Title(context, Texts.upper("color.pickAny"), 28), Widgets.wide(0, 10));
        ColorPickerView picker = new ColorPickerView(context, Ui.solid(colors.get(row.index).rgb()));
        card.addView(picker, Widgets.wide(0, 12));
        LinearLayout keys = Widgets.row(context);
        Widgets.ComicKey cancel = new Widgets.ComicKey(context, Texts.upper("common.cancel"), Widgets.LILAC)
                .size(40, 18);
        Widgets.ComicKey ok = new Widgets.ComicKey(context, Texts.upper("common.ok"), Widgets.PINK_PURPLE)
                .size(40, 18);
        keys.addView(cancel, Widgets.share(1));
        LinearLayout.LayoutParams gap = Widgets.share(1);
        gap.setMarginStart(Ui.dp(12));
        keys.addView(ok, gap);
        card.addView(keys);
        Stage.Window window = stage.open(card, null);
        cancel.setOnClickListener(v -> window.close());
        ok.setOnClickListener(v -> {
            colors.set(row.index, Player.Color.of(picker.color()));
            row.styleColor();
            window.close();
            check();
        });
    }

    private View findStage() {
        View view = this;
        while (view != null && !(view instanceof Stage)) {
            view = view.getParent() instanceof View ? (View) view.getParent() : null;
        }
        return view;
    }

    private List<Player.Setup> setups() {
        List<Player.Setup> setups = new ArrayList<>();
        for (int i = 0; i < count.chosen(); i++) {
            String name = names.get(i).strip();
            boolean cpu = computers.get(i);
            if (cpu && name.isEmpty()) {
                name = Texts.get("setup.computerName", i + 1);
            }
            setups.add(new Player.Setup(name, colors.get(i), cpu ? skills.get(i) : null));
        }
        return setups;
    }

    private void check() {
        if (status == null) {
            return;
        }
        boolean teams = mode() == Game.Mode.TEAMS;
        List<Player.SetupProblem> problems = Player.setupProblems(setups(), teams);
        boolean allComputers = setups().stream().allMatch(s -> s.computer() != null);
        start.setText(Texts.upper(allComputers ? "setup.spectate" : "setup.start"));
        if (problems.isEmpty()) {
            status.setText(Texts.get(allComputers ? "setup.readySpectate" : "setup.ready"));
            status.setTextColor(Ui.SKY);
        } else {
            Player.SetupProblem first = problems.get(0);
            boolean onlyEmpty = problems.stream().allMatch(p -> p.kind() == Player.SetupProblem.Kind.NAME_EMPTY);
            status.setText(onlyEmpty ? Texts.get("setup.typeNames")
                    : Texts.get("setup.problem." + first.kind().name(), first.values().toArray()));
            status.setTextColor(onlyEmpty ? Ui.muted() : Ui.RED);
        }
        start.setEnabled(problems.isEmpty());
    }

    private void startPressed() {
        List<Player.Setup> setups = setups();
        if (!Player.setupProblems(setups, mode() == Game.Mode.TEAMS).isEmpty()) {
            check();
            return;
        }
        listener.startRequested(level.chosen(), mode(), setups);
    }

    /** @return the gravity of the hint words, for tests */
    int hintGravity() {
        return hint.getGravity() & Gravity.HORIZONTAL_GRAVITY_MASK;
    }
}
