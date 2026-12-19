package view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.Html;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import model.Achievements;
import model.Game;
import model.GameHistory;
import model.Settings;

/**
 * The screens to read: the settings, the game history, the achievements with the leaderboard, the game rules and
 * Panther News.
 */
public final class InfoScreens {

    private InfoScreens() {
    }

    private static LinearLayout screenColumn(Context context, String title, Runnable back) {
        LinearLayout column = Widgets.column(context);
        Widgets.ComicKey key = Widgets.smallKey(context, "← " + Texts.upper("common.back"), Widgets.CYAN_BLUE);
        key.setOnClickListener(v -> back.run());
        column.addView(StartScreens.topLine(context, key, null, null));
        LinearLayout ribbonRow = Widgets.row(context);
        ribbonRow.setGravity(Gravity.CENTER);
        ribbonRow.addView(new Widgets.Ribbon(context, title.toUpperCase(Texts.locale()), 24));
        column.addView(ribbonRow, Widgets.wide(8, 12));
        return column;
    }

    // ------------------------------------------------------------------ settings

    /** Told when a setting changes. */
    public interface SettingsListener {
        /**
         * @param key   the setting, one of the keys of {@link Settings}
         * @param value its new value
         */
        void settingChanged(String key, String value);

        void songChosen(int index);

        void rulesChosen();

        void backChosen();
    }

    /**
     * @param context  the app
     * @param settings the settings now
     * @param listener told what changes
     * @return SETTINGS: the look, the game, sound and music with the songs, and who made the game
     */
    public static View settings(Context context, Settings settings, SettingsListener listener) {
        LinearLayout column = screenColumn(context, Texts.get("settings.title"), listener::backChosen);
        LinearLayout look = section(context, Texts.get("settings.groupLook"));
        look.addView(choiceRow(context, Texts.get("settings.name.appearance"), List.of("LIGHT", "DARK"),
                List.of(Texts.get("settings.light"), Texts.get("settings.dark")),
                settings.get(Settings.APPEARANCE, "LIGHT"), v -> listener.settingChanged(Settings.APPEARANCE, v)));
        List<String> languages = new ArrayList<>();
        List<String> languageNames = new ArrayList<>();
        for (Texts.Language language : Texts.Language.values()) {
            languages.add(language.name());
            languageNames.add(language.nativeName());
        }
        look.addView(choiceRow(context, Texts.get("settings.name.language"), languages, languageNames,
                Texts.language().name(), v -> listener.settingChanged(Settings.LANGUAGE, v)));
        // The board, the time of day and the weather, as on the computer.
        List<String> looks = new ArrayList<>();
        List<String> lookNames = new ArrayList<>();
        for (BoardView.BoardLook each : BoardView.BoardLook.values()) {
            looks.add(each.name());
            lookNames.add(Texts.get("settings.board." + each.name()));
        }
        look.addView(choiceRow(context, Texts.get("settings.name.minimap"), List.of("ROUND", "FLAT"),
                List.of(Texts.get("settings.minimap.ROUND"), Texts.get("settings.minimap.FLAT")),
                settings.get(Settings.MINIMAP, "ROUND"), v -> listener.settingChanged(Settings.MINIMAP, v)));
        look.addView(choiceRow(context, Texts.get("settings.name.board"), looks, lookNames,
                settings.get(Settings.BOARD_LOOK, "LIGHT"), v -> listener.settingChanged(Settings.BOARD_LOOK, v)));
        boolean atNight = "NIGHT".equals(settings.get(Settings.TIME_OF_DAY, ""))
                || "NIGHT".equals(settings.get(Settings.WEATHER, ""));
        look.addView(choiceRow(context, Texts.get("settings.name.time"), List.of("DAY", "NIGHT"),
                List.of(Texts.get("settings.time.DAY"), Texts.get("settings.time.NIGHT")), atNight ? "NIGHT" : "DAY",
                v -> listener.settingChanged(Settings.TIME_OF_DAY, v)));
        List<String> weathers = new ArrayList<>();
        List<String> weatherNames = new ArrayList<>();
        for (BoardView.Weather each : BoardView.Weather.values()) {
            weathers.add(each.name());
            weatherNames.add(Texts.get("settings.weather." + each.name()));
        }
        look.addView(choiceRow(context, Texts.get("settings.name.weather"), weathers, weatherNames,
                settings.get(Settings.WEATHER, "CLEAR"), v -> listener.settingChanged(Settings.WEATHER, v)));
        look.addView(switchRow(context, Texts.get("settings.name.effects"), Texts.get("settings.effectsHint"),
                settings.isOn(Settings.COMIC_EFFECTS), on -> listener.settingChanged(Settings.COMIC_EFFECTS,
                        String.valueOf(on))));
        column.addView(look, Widgets.wide(0, 12));

        LinearLayout gameBox = section(context, Texts.get("settings.groupGame"));
        gameBox.addView(switchRow(context, Texts.get("settings.name.timer"), Texts.get("settings.timerHint"),
                settings.isOn(Settings.TURN_TIMER), on -> listener.settingChanged(Settings.TURN_TIMER,
                        String.valueOf(on))));
        gameBox.addView(choiceRow(context, Texts.get("settings.name.animationSpeed"), List.of("SLOW", "NORMAL",
                "FAST"), List.of(Texts.get("settings.speed.SLOW"), Texts.get("settings.speed.NORMAL"),
                Texts.get("settings.speed.FAST")), settings.get(Settings.ANIMATION_SPEED, "NORMAL"),
                v -> listener.settingChanged(Settings.ANIMATION_SPEED, v)));
        Widgets.ComicKey rules = new Widgets.ComicKey(context, Texts.upper("settings.openRules"), Widgets.GOLD)
                .size(42, 20);
        rules.setOnClickListener(v -> listener.rulesChosen());
        gameBox.addView(rules, Widgets.wide(10, 0));
        column.addView(gameBox, Widgets.wide(0, 12));

        LinearLayout sound = section(context, Texts.get("settings.soundAndMusic"));
        sound.addView(switchRow(context, Texts.get("settings.sound"), Texts.get("settings.soundNote"),
                settings.isOn(Settings.SOUND_EFFECTS), on -> listener.settingChanged(Settings.SOUND_EFFECTS,
                        String.valueOf(on))));
        sound.addView(slider(context, settings, Settings.EFFECTS_VOLUME, 80, listener));
        sound.addView(switchRow(context, Texts.get("settings.music"), Texts.get("settings.musicNote.soundtrack",
                Sounds.songs().size()), settings.isOn(Settings.MUSIC), on -> listener.settingChanged(Settings.MUSIC,
                String.valueOf(on))));
        sound.addView(slider(context, settings, Settings.MUSIC_VOLUME, 60, listener));
        // Where the music comes from: the songs, the game's themes, both, or none, as in the computer's Sound window.
        List<String> sources = new ArrayList<>();
        List<String> sourceNames = new ArrayList<>();
        for (Sounds.Source each : Sounds.Source.values()) {
            sources.add(each.name());
            sourceNames.add(Texts.get("settings.source." + each.name()));
        }
        sound.addView(choiceRow(context, Texts.get("settings.soundWindow"), sources, sourceNames,
                Sounds.source().name(), v -> listener.settingChanged(Settings.MUSIC_SOURCE, v)));
        // Read aloud with the phone's own voice, and how fast it reads.
        sound.addView(switchRow(context, Texts.get("settings.name.readAloud"), Texts.get("settings.readAloudPhone"),
                settings.isSwitchedOn(Settings.READ_ALOUD), on -> listener.settingChanged(Settings.READ_ALOUD,
                        String.valueOf(on))));
        sound.addView(choiceRow(context, Texts.get("settings.name.readSpeed"), List.of("SLOW", "NORMAL", "FAST"),
                List.of(Texts.get("settings.speed.SLOW"), Texts.get("settings.speed.NORMAL"),
                        Texts.get("settings.speed.FAST")), settings.get(Settings.READ_SPEED, "NORMAL"),
                v -> listener.settingChanged(Settings.READ_SPEED, v)));
        sound.addView(switchRow(context, Texts.get("settings.songs.shuffle"), null,
                settings.isSwitchedOn(Settings.SHUFFLE), on -> listener.settingChanged(Settings.SHUFFLE,
                        String.valueOf(on))));
        sound.addView(switchRow(context, Texts.get("settings.songs.repeat"), null,
                settings.isSwitchedOn(Settings.REPEAT), on -> listener.settingChanged(Settings.REPEAT,
                        String.valueOf(on))));
        sound.addView(Widgets.heading(context, Texts.get("settings.songs")), Widgets.wide(10, 4));
        List<Sounds.Song> songs = Sounds.songs();
        for (int i = 0; i < songs.size(); i++) {
            sound.addView(songCard(context, songs.get(i), i, listener), Widgets.wide(3, 3));
        }
        column.addView(sound, Widgets.wide(0, 12));

        column.addView(aboutStrip(context), Widgets.wide(0, 0));
        return StartScreens.scrolling(context, column);
    }

    private static LinearLayout section(Context context, String title) {
        LinearLayout card = Widgets.card(context);
        // The title in white on a cyan band across the top of the card, as on the computer's phone screen.
        ComicLabel label = new ComicLabel(context, title.toUpperCase(Texts.locale()), 20, 0xFFFFFFFF).centered();
        android.graphics.drawable.GradientDrawable band = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFF2CE5FF, 0xFF2E9BFF});
        float round = Ui.dp(13.5f);
        band.setCornerRadii(new float[]{round, round, round, round, 0, 0, 0, 0});
        label.setBackground(band);
        LinearLayout.LayoutParams across = Widgets.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(40));
        across.setMargins(-Ui.dp(13.5f), -Ui.dp(11.5f), -Ui.dp(13.5f), Ui.dp(6));
        // The band reaches into the card's padding, up to its frame.
        card.setClipToPadding(false);
        card.addView(label, across);
        return card;
    }

    private static View separator(Context context) {
        View line = new View(context);
        line.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Ui.alpha(Ui.BLUE, 0.5), Ui.alpha(Ui.PURPLE, 0.5), Ui.alpha(Ui.PINK, 0.5)}));
        LinearLayout.LayoutParams params = Widgets.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(3));
        params.setMargins(0, Ui.dp(10), 0, Ui.dp(10));
        line.setLayoutParams(params);
        return line;
    }

    private static View choiceRow(Context context, String name, List<String> values, List<String> names,
                                  String chosen, Consumer<String> changed) {
        LinearLayout row = Widgets.column(context);
        row.addView(separator(context));
        Widgets.Choice<String> choice = new Widgets.Choice<>(context, values, names,
                values.contains(chosen) ? chosen : values.get(0));
        choice.setChosenColor(0xFF9FF3FF);
        choice.setListener(changed);
        android.widget.HorizontalScrollView scroll = new android.widget.HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.addView(choice);
        if (values.size() <= 2) {
            // Two choices fit beside the name, as on the computer's phone screen.
            LinearLayout line = Widgets.row(context);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.addView(Widgets.label(context, name, 15, true, Ui.text()), Widgets.share(1));
            line.addView(scroll);
            row.addView(line);
        } else {
            row.addView(Widgets.label(context, name, 15, true, Ui.text()));
            row.addView(scroll, Widgets.wide(6, 0));
        }
        return row;
    }

    private static View switchRow(Context context, String name, String note, boolean on, Consumer<Boolean> changed) {
        LinearLayout block = Widgets.column(context);
        block.addView(separator(context));
        LinearLayout row = Widgets.row(context);
        LinearLayout words = Widgets.column(context);
        words.addView(Widgets.label(context, name, 15, true, Ui.text()));
        if (note != null) {
            words.addView(Widgets.label(context, note, 12, false, Ui.muted()));
        }
        row.addView(words, Widgets.share(1));
        Widgets.Switch toggle = new Widgets.Switch(context, on);
        toggle.setContentDescription(name);
        toggle.setListener(changed);
        row.addView(toggle);
        block.addView(row);
        return block;
    }

    private static View slider(Context context, Settings settings, String key, int fallback,
                               SettingsListener listener) {
        SeekBar bar = new SeekBar(context);
        bar.setMax(100);
        int value;
        try {
            value = Integer.parseInt(settings.get(key, String.valueOf(fallback)));
        } catch (NumberFormatException e) {
            value = fallback;
        }
        bar.setProgress(value);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    listener.settingChanged(key, String.valueOf(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        bar.setLayoutParams(Widgets.wide(4, 0));
        return bar;
    }

    private static View songCard(Context context, Sounds.Song song, int index, SettingsListener listener) {
        LinearLayout row = Widgets.row(context);
        row.setBackground(GameWindows.rounded(Ui.field(), Ui.alpha(Ui.ink(), 0.4)));
        row.setPadding(Ui.dp(8), Ui.dp(6), Ui.dp(8), Ui.dp(6));
        android.widget.ImageView cover = StartScreens.picture(context, Ui.image(Sounds.coverOf(song)), 44);
        cover.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        row.addView(cover);
        LinearLayout words = Widgets.column(context);
        words.addView(Widgets.label(context, song.title(), 14, true, Ui.text()));
        words.addView(Widgets.label(context, song.artist(), 12, false, Ui.muted()));
        LinearLayout.LayoutParams params = Widgets.share(1);
        params.setMarginStart(Ui.dp(10));
        row.addView(words, params);
        Widgets.RoundKey play = new Widgets.RoundKey(context, null, "▶", Ui.LIGHT_PURPLE, 34);
        play.setContentDescription(song.title());
        play.setOnClickListener(v -> listener.songChosen(index));
        row.addView(play);
        return row;
    }

    /**
     * @param context the app
     * @return PANTHER LUDO - TEAM PANTHER on one ribbon, then our names on stickers with the panther of their color
     *         and a star: Islam yellow, Fahid blue, Rami pink, Ghazal purple
     */
    static View aboutStrip(Context context) {
        LinearLayout strip = Widgets.column(context);
        strip.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout ribbonRow = Widgets.row(context);
        ribbonRow.setGravity(Gravity.CENTER);
        ribbonRow.addView(new Widgets.Ribbon(context, (Texts.get("app.title") + " - " + Texts.get("app.team"))
                .toUpperCase(Texts.locale()), 16));
        strip.addView(ribbonRow, Widgets.wide(4, 8));
        android.widget.GridLayout names = new android.widget.GridLayout(context);
        names.setColumnCount(2);
        String[][] team = {{"Islam", "gold", "FFD23F"}, {"Fahid", "blue", "3D9BFF"}, {"Rami", "pink", "FF5FC8"},
                {"Ghazal", "purple", "B86BFF"}};
        for (String[] member : team) {
            android.widget.GridLayout.LayoutParams params = new android.widget.GridLayout.LayoutParams();
            params.width = 0;
            params.columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f);
            params.setMargins(Ui.dp(4), Ui.dp(4), Ui.dp(4), Ui.dp(4));
            names.addView(new NameSticker(context, member[0], member[1], 0xFF000000 | Integer.parseInt(member[2], 16)),
                    params);
        }
        strip.addView(names, Widgets.wide(0, 0));
        return strip;
    }

    /** A name on a sticker of a color of the game, with the panther of that color and a yellow star. */
    private static final class NameSticker extends View {
        private final String name;
        private final String panther;
        private final int color;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        NameSticker(Context context, String name, String panther, int color) {
            super(context);
            this.name = name;
            this.panther = panther;
            this.color = color;
            setContentDescription(name);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension(MeasureSpec.getSize(widthSpec), Ui.dp(52));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            RectF box = new RectF(0, Ui.dp(2), getWidth() - Ui.dp(2), getHeight() - Ui.dp(4));
            canvas.save();
            canvas.rotate(-2, box.centerX(), box.centerY());
            Ui.comicBox(canvas, box, Ui.dp(12), new int[]{Ui.mix(color, 0xFFFFFFFF, 0.25), color}, Ui.dp(2.4f),
                    Ui.dp(3));
            float r = box.height() * 0.36f;
            float cx = box.left + Ui.dp(8) + r;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFFFFF);
            canvas.drawCircle(cx, box.centerY(), r, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(2));
            paint.setColor(Ui.INK);
            canvas.drawCircle(cx, box.centerY(), r, paint);
            Bitmap face = Ui.image("images/panthers/avatar_" + panther + ".png");
            if (face != null) {
                paint.setAlpha(255);
                canvas.drawBitmap(face, null, new RectF(cx - r * 0.9f, box.centerY() - r * 0.9f, cx + r * 0.9f,
                        box.centerY() + r * 0.9f), paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(Ui.comic(name));
            paint.setTextSize(Ui.dp(22));
            Paint.FontMetrics fm = paint.getFontMetrics();
            float x = cx + r + Ui.dp(8);
            Ui.comicText(canvas, name.toUpperCase(Locale.ROOT), x, box.centerY() - (fm.ascent + fm.descent) / 2,
                    paint, 0xFFFFFFFF, Ui.dp(2.2f), 0);
            float sx = box.right - Ui.dp(16);
            float sy = box.top + Ui.dp(12);
            android.graphics.Path star = new android.graphics.Path();
            for (int i = 0; i < 10; i++) {
                double a = Math.PI / 5 * i - Math.PI / 2;
                float rr = i % 2 == 0 ? Ui.dp(9) : Ui.dp(4);
                float px = sx + (float) Math.cos(a) * rr;
                float py = sy + (float) Math.sin(a) * rr;
                if (i == 0) {
                    star.moveTo(px, py);
                } else {
                    star.lineTo(px, py);
                }
            }
            star.close();
            paint.setColor(0xFFFFD23F);
            canvas.drawPath(star, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(1.5f));
            paint.setColor(Ui.INK);
            canvas.drawPath(star, paint);
            canvas.restore();
        }
    }

    // ------------------------------------------------------------------ game history

    /**
     * @param context the app
     * @param games   the finished games
     * @param back    goes back to the menu
     * @return the game history, newest first: the game number, the level, when it ended, how long it took, and the
     *         places with medals
     */
    public static View history(Context context, List<GameHistory.GameRecord> games, Runnable back) {
        LinearLayout column = screenColumn(context, Texts.get("history.title"), back);
        if (games.isEmpty()) {
            LinearLayout empty = Widgets.card(context);
            empty.addView(new Widgets.Title(context, Texts.upper("history.emptyTitle"), 30));
            TextView line = Widgets.label(context, Texts.get("history.emptyLine"), 15, false, Ui.muted());
            line.setGravity(Gravity.CENTER);
            empty.addView(line);
            column.addView(empty);
        }
        List<GameHistory.GameRecord> newest = new ArrayList<>(games);
        newest.sort((a, b) -> b.finishedAt().compareTo(a.finishedAt()));
        DateTimeFormatter when = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        for (GameHistory.GameRecord game : newest) {
            LinearLayout card = Widgets.card(context);
            LinearLayout top = Widgets.row(context);
            top.addView(new ComicLabel(context, Texts.get("game.id", game.gameId()), 22, Ui.PINK), Widgets.share(1));
            TextView level = Widgets.pill(context, Texts.level(game.level()), true);
            Widgets.stylePill(level, true, levelColor(game.level()));
            top.addView(level);
            card.addView(top);
            Duration took = game.duration();
            card.addView(Widgets.label(context, game.finishedAt().format(when) + "   ⏱ "
                    + String.format(Locale.ROOT, "%d:%02d", took.toMinutes(), took.getSeconds() % 60), 13, false,
                    Ui.muted()), Widgets.wide(2, 6));
            String[] medals = {"🥇", "🥈", "🥉", "4"};
            for (int i = 0; i < game.placeNames().size(); i++) {
                String name = game.placeNames().get(i);
                if (name == null || name.isBlank()) {
                    continue;
                }
                card.addView(Widgets.label(context, medals[Math.min(i, 3)] + "  " + name, 15, i == 0, Ui.text()));
            }
            column.addView(card, Widgets.wide(0, 10));
        }
        return StartScreens.scrolling(context, column);
    }

    static int levelColor(Game.Level level) {
        switch (level) {
            case EASY:
                return 0xFF8EE3A8;
            case MEDIUM:
                return 0xFFFDE68A;
            default:
                return 0xFFFCA5A5;
        }
    }

    // ------------------------------------------------------------------ achievements and leaderboard

    /**
     * @param context   the app
     * @param standings the leaderboard
     * @param unlocked  every player's achievements with the day they were unlocked
     * @param back      goes back to the menu
     * @return the achievements and the leaderboard on one page
     */
    public static View achievements(Context context, List<Achievements.Standing> standings,
                                    Map<String, Map<Achievements.Achievement, LocalDate>> unlocked, Runnable back) {
        LinearLayout column = screenColumn(context, Texts.get("achievements.title"), back);
        LinearLayout board = Widgets.card(context);
        board.addView(new ComicLabel(context, Texts.upper("leaderboard.title"), 24, Ui.PURPLE), Widgets.wide(0, 6));
        LinearLayout achievements = Widgets.column(context);
        if (standings.isEmpty()) {
            board.addView(Widgets.label(context, Texts.get("leaderboard.empty"), 14, false, Ui.muted()));
        }
        Consumer<String> show = name -> {
            achievements.removeAllViews();
            achievements.addView(new ComicLabel(context, name.toUpperCase(Texts.locale()), 24, Ui.PINK),
                    Widgets.wide(0, 6));
            Map<Achievements.Achievement, LocalDate> mine = unlocked.getOrDefault(name, Map.of());
            for (Achievements.Achievement achievement : Achievements.Achievement.values()) {
                LinearLayout row = Widgets.row(context);
                boolean got = mine.containsKey(achievement);
                row.setBackground(GameWindows.rounded(got ? (Ui.isDark() ? 0xFF2D3A1F : 0xFFFFF7D6) : Ui.field(),
                        got ? 0xFFFFC93D : Ui.alpha(Ui.ink(), 0.25)));
                row.setPadding(Ui.dp(10), Ui.dp(8), Ui.dp(10), Ui.dp(8));
                row.setAlpha(got ? 1f : 0.6f);
                LinearLayout words = Widgets.column(context);
                words.addView(Widgets.label(context, (got ? "★ " : "☆ ") + Texts.get("achievement." + achievement),
                        15, true, Ui.text()));
                words.addView(Widgets.label(context, Texts.get("achievement." + achievement + ".text"), 13, false,
                        Ui.muted()));
                words.addView(Widgets.label(context, got ? Texts.get("achievements.unlocked",
                        mine.get(achievement).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                        : Texts.get("achievements.locked"), 12, true, got ? 0xFFB7791F : Ui.muted()));
                row.addView(words, Widgets.share(1));
                achievements.addView(row, Widgets.wide(3, 3));
            }
        };
        int rank = 1;
        for (Achievements.Standing standing : standings) {
            TextView line = Widgets.label(context, Texts.get("leaderboard.row", rank++, standing.name(),
                    standing.wins(), standing.games(), Math.round(standing.winRate() * 100)), 15, rank == 2,
                    Ui.text());
            line.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(6), Ui.dp(6));
            line.setOnClickListener(v -> show.accept(standing.name()));
            line.setContentDescription(Texts.get("leaderboard.pick"));
            board.addView(line);
        }
        column.addView(board, Widgets.wide(0, 12));
        LinearLayout card = Widgets.card(context);
        if (standings.isEmpty()) {
            card.addView(Widgets.label(context, Texts.get("achievements.empty"), 14, false, Ui.muted()));
        } else {
            show.accept(standings.get(0).name());
        }
        card.addView(achievements);
        column.addView(card);
        return StartScreens.scrolling(context, column);
    }

    // ------------------------------------------------------------------ rules

    /**
     * @param context the app
     * @param level   the level of the game being played, or {@code null} from the menu
     * @param back    closes the rules
     * @return GAME RULES: the goal, turns, dice, sixes, moving, capturing, blocks, going home, questions,
     *         surprises, the timer, and every kind of square
     */
    public static View rules(Context context, Game.Level level, Runnable back) {
        LinearLayout column = screenColumn(context, Texts.get("rules.title"), back);
        if (level != null) {
            column.addView(Widgets.label(context, Texts.get("rules.forLevel", Texts.level(level)), 15, true,
                    Ui.text()), Widgets.wide(0, 8));
        }
        String[] parts = {"goal", "turns", "dice", "six", "moving", "capture", "block", "home", "question",
                "surprise", "timer"};
        for (String part : parts) {
            LinearLayout card = Widgets.card(context);
            card.addView(new ComicLabel(context, Texts.get("rules." + part + ".title").toUpperCase(Texts.locale()),
                    20, Ui.PURPLE), Widgets.wide(0, 4));
            for (String p : new String[]{"p1", "p2"}) {
                TextView words = Widgets.label(context, "", 14, false, Ui.text());
                words.setText(Html.fromHtml(Texts.get("rules." + part + "." + p), Html.FROM_HTML_MODE_LEGACY));
                card.addView(words, Widgets.wide(2, 4));
            }
            column.addView(card, Widgets.wide(0, 10));
        }
        LinearLayout legend = Widgets.card(context);
        legend.addView(new ComicLabel(context, Texts.get("rules.squares").toUpperCase(Texts.locale()), 20,
                Ui.PURPLE), Widgets.wide(0, 4));
        for (String kind : new String[]{"REGULAR", "START", "STAR", "ARROW", "HOME_LANE", "FINISH", "QUESTION",
                "SURPRISE"}) {
            legend.addView(Widgets.label(context, Texts.get("rules.legend." + kind), 14, true, Ui.text()),
                    Widgets.wide(4, 0));
            legend.addView(Widgets.label(context, Texts.get("rules.legend." + kind + ".meaning"), 13, false,
                    Ui.muted()));
        }
        column.addView(legend);
        return StartScreens.scrolling(context, column);
    }

    // ------------------------------------------------------------------ news

    /**
     * @param context the app
     * @param games   the finished games
     * @param winners the hall of fame
     * @return the lines of Panther News: the last winner, the hall of fame and a fact
     */
    public static List<String> news(Context context, List<GameHistory.GameRecord> games,
                                    List<GameHistory.Winner> winners) {
        List<String> lines = new ArrayList<>();
        if (games.isEmpty()) {
            lines.add(Texts.get("news.noChamp"));
            lines.add(Texts.get("news.noGames"));
        } else {
            GameHistory.GameRecord last = games.get(0);
            for (GameHistory.GameRecord game : games) {
                if (game.finishedAt().isAfter(last.finishedAt())) {
                    last = game;
                }
            }
            Duration took = last.duration();
            lines.add(Texts.get("news.lastWinner") + " " + last.placeNames().get(0) + " " + Texts.get(
                    "news.lastWinnerText", last.gameId(), last.finishedAt().format(DateTimeFormatter.ofPattern(
                            "dd/MM/yyyy")), String.format(Locale.ROOT, "%d:%02d", took.toMinutes(),
                            took.getSeconds() % 60), Texts.level(last.level())));
            if (!winners.isEmpty()) {
                StringBuilder fame = new StringBuilder(Texts.get("news.hallOfFame")).append(":");
                for (GameHistory.Winner winner : winners) {
                    fame.append("\n").append(winner.name()).append("  ").append(Texts.get("news.wins",
                            winner.wins()));
                }
                lines.add(fame.toString());
            }
        }
        int fact = 1 + (int) (System.currentTimeMillis() / 86_400_000L % 6);
        lines.add(Texts.get("news.didYouKnow") + " " + Texts.get("news.fact" + fact));
        return lines;
    }
}
