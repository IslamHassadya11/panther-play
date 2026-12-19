package controller;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import model.Achievements;
import model.ActivityLog;
import model.Admin;
import model.Game;
import model.GameHistory;
import model.Player;
import model.QuestionBank;
import model.QuestionStats;
import model.SavedGame;
import model.Settings;
import view.BoardView;
import view.GameOverScreen;
import view.GameScreen;
import view.GameWindows;
import view.InfoScreens;
import view.SetupScreen;
import view.Sounds;
import view.Speech;
import view.Stage;
import view.StartScreens;
import view.Texts;
import view.Ui;
import view.Widgets;

/**
 * The app on a phone, as the computer game's app controller: it opens the screens (who is playing, the admin login,
 * the main menu, NEW GAME, the game, the end of the game, the settings, the history, the achievements, the rules),
 * keeps the settings, saves and continues a game, and writes finished games to the game history. The rules of the
 * game are the model's; the screens only show them.
 */
final class AppController implements StartScreens.WelcomeListener, StartScreens.MenuListener,
        StartScreens.LoginListener, SetupScreen.Listener, InfoScreens.SettingsListener, GameOverScreen.Listener {

    /** Code of the file chooser for a question file to import. */
    static final int IMPORT_REQUEST = 41;

    private final Activity activity;
    private final Stage stage;
    private final Path data;
    private final Settings settings;
    private final Admin admin;
    private final GameHistory history;
    private final Achievements achievements;
    private final QuestionStats questionStats;
    private final ActivityLog activityLog;
    private final AdminController adminController;
    private GameController gameController;
    private Runnable afterOverlay;
    private boolean testGame;

    /**
     * @param activity the activity of the app
     * @param stage    its one window
     * @param data     the folder of the app's data
     */
    AppController(Activity activity, Stage stage, Path data) {
        this.activity = activity;
        this.stage = stage;
        this.data = data;
        this.settings = Settings.load(data);
        this.admin = new Admin(data);
        this.history = new GameHistory(data);
        this.achievements = new Achievements(data);
        this.questionStats = new QuestionStats(data);
        this.activityLog = new ActivityLog(data);
        this.adminController = new AdminController(this, admin, activityLog, questionStats);
        applySettings();
    }

    /** @return the window of the app */
    Stage stage() {
        return stage;
    }

    /** @return the activity, for the file chooser */
    Activity activity() {
        return activity;
    }

    /** Opens the first screen: who is playing today. */
    void start() {
        admin.ensureDefaultAccount();
        int place = 0;
        int song = 0;
        try {
            String[] saved = settings.get(Settings.MUSIC_PLACE, "0:0").split(":");
            song = Integer.parseInt(saved[0]);
            place = Integer.parseInt(saved[1]);
        } catch (RuntimeException ignored) {
            // From the first song.
        }
        if (settings.isOn(Settings.MUSIC)) {
            Sounds.goOn(song, place);
        }
        showWelcome();
    }

    /** Keeps where the song stopped, so it goes on from there next time. */
    void rememberMusic() {
        settings.set(Settings.MUSIC_PLACE, Math.max(0, Sounds.currentIndex()) + ":" + Sounds.position());
        settings.save();
    }

    /**
     * The back key of the phone.
     *
     * @return {@code true} if it was used
     */
    boolean back() {
        if (stage.back()) {
            return true;
        }
        if (afterOverlay != null) {
            Runnable back = afterOverlay;
            afterOverlay = null;
            back.run();
            return true;
        }
        if (gameController != null && gameController.isRunning()) {
            quitGameRequested();
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ settings

    private void applySettings() {
        Texts.setLanguage(Texts.languageNamed(settings.get(Settings.LANGUAGE, "ENGLISH")));
        Ui.setDark("DARK".equals(settings.get(Settings.APPEARANCE, "LIGHT")));
        BoardView.setMinimap("FLAT".equals(settings.get(Settings.MINIMAP, "ROUND")) ? BoardView.MinimapStyle.FLAT
                : BoardView.MinimapStyle.ROUND);
        BoardView.setLook(boardLook(), "NIGHT".equals(settings.get(Settings.TIME_OF_DAY, ""))
                || "NIGHT".equals(settings.get(Settings.WEATHER, "")), weather());
        stage.applyDirection();
        stage.refreshLook();
        Sounds.setEffects(settings.isOn(Settings.SOUND_EFFECTS), percent(Settings.EFFECTS_VOLUME, 80));
        try {
            Sounds.setSource(Sounds.Source.valueOf(settings.get(Settings.MUSIC_SOURCE, "SOUNDTRACK")));
        } catch (IllegalArgumentException e) {
            Sounds.setSource(Sounds.Source.SOUNDTRACK);
        }
        Speech.set(settings.isSwitchedOn(Settings.READ_ALOUD), settings.get(Settings.READ_SPEED, "NORMAL"));
        Sounds.setMusic(settings.isOn(Settings.MUSIC), percent(Settings.MUSIC_VOLUME, 60),
                settings.isSwitchedOn(Settings.SHUFFLE), settings.isSwitchedOn(Settings.REPEAT));
    }

    /** @return the board look chosen in Settings, the light board unless the black one was chosen */
    private BoardView.BoardLook boardLook() {
        return "BLACK".equals(settings.get(Settings.BOARD_LOOK, "LIGHT")) ? BoardView.BoardLook.BLACK
                : BoardView.BoardLook.LIGHT;
    }

    /** @return the weather chosen in Settings; clear unless another was chosen (an older Day or Night is clear) */
    private BoardView.Weather weather() {
        try {
            return BoardView.Weather.valueOf(settings.get(Settings.WEATHER, "CLEAR"));
        } catch (IllegalArgumentException e) {
            return BoardView.Weather.CLEAR;
        }
    }

    private float percent(String key, int fallback) {
        try {
            return Math.max(0, Math.min(100, Integer.parseInt(settings.get(key, String.valueOf(fallback))))) / 100f;
        } catch (NumberFormatException e) {
            return fallback / 100f;
        }
    }

    private int stepMillis() {
        switch (settings.get(Settings.ANIMATION_SPEED, "NORMAL")) {
            case "SLOW":
                return 260;
            case "FAST":
                return 80;
            default:
                return 150;
        }
    }

    @Override
    public void settingChanged(String key, String value) {
        settings.set(key, value);
        settings.save();
        boolean look = key.equals(Settings.LANGUAGE) || key.equals(Settings.APPEARANCE);
        if (key.equals(Settings.EFFECTS_VOLUME) || key.equals(Settings.MUSIC_VOLUME)) {
            Sounds.setEffects(settings.isOn(Settings.SOUND_EFFECTS), percent(Settings.EFFECTS_VOLUME, 80));
            Sounds.setMusic(settings.isOn(Settings.MUSIC), percent(Settings.MUSIC_VOLUME, 60),
                    settings.isSwitchedOn(Settings.SHUFFLE), settings.isSwitchedOn(Settings.REPEAT));
            return;
        }
        applySettings();
        if (gameController != null && key.equals(Settings.TURN_TIMER)) {
            gameController.setTimerEnabled(settings.isOn(Settings.TURN_TIMER));
        }
        if (look) {
            // The screen is built again in the new language or look.
            showSettings();
        }
    }

    @Override
    public void songChosen(int index) {
        if (!settings.isOn(Settings.MUSIC)) {
            settingChanged(Settings.MUSIC, "true");
        }
        Sounds.playSong(index);
    }

    @Override
    public void rulesChosen() {
        Runnable back = afterOverlay;
        showOverlay(InfoScreens.rules(activity, null, this::showSettingsAgain), back);
    }

    private void showSettingsAgain() {
        showSettings();
    }

    @Override
    public void backChosen() {
        if (afterOverlay != null) {
            Runnable back = afterOverlay;
            afterOverlay = null;
            back.run();
        } else {
            showMenu();
        }
    }

    /** Opens the settings from the menu or the welcome screen. */
    private void showSettings() {
        Runnable back = afterOverlay != null ? afterOverlay : this::showStartAgain;
        afterOverlay = null;
        showOverlay(InfoScreens.settings(activity, settings, this), back);
    }

    private void showStartAgain() {
        if (gameController != null && gameController.isRunning()) {
            resumeGameScreen();
        } else if (admin.role() == null) {
            showWelcome();
        } else {
            showMenu();
        }
    }

    private void showOverlay(android.view.View screen, Runnable back) {
        stage.show(screen);
        afterOverlay = back;
    }

    // ------------------------------------------------------------------ welcome and login

    private void showWelcome() {
        afterOverlay = null;
        stage.show(StartScreens.welcome(activity, this));
    }

    @Override
    public void guestChosen() {
        admin.enterAsGuest();
        showMenu();
    }

    @Override
    public void adminChosen() {
        admin.ensureDefaultAccount();
        stage.show(new StartScreens.Login(activity, !admin.hasAccount(), this));
        afterOverlay = this::showWelcome;
    }

    @Override
    public void exitChosen() {
        rememberMusic();
        activity.finishAffinity();
    }

    @Override
    public void settingsChosen() {
        afterOverlay = null;
        showSettings();
    }

    @Override
    public void loginRequested(String username, char[] password) {
        StartScreens.Login screen = (StartScreens.Login) stage.screen();
        screen.showMessage(Texts.get("login.checking"));
        android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
        boolean creating = !admin.hasAccount();
        // The password check takes a moment on a phone, so it runs away from the screen.
        new Thread(() -> {
            List<model.Security.Problem> problems = List.of();
            Admin.LoginResult result = null;
            try {
                if (creating) {
                    char[] repeat = password.clone();
                    problems = admin.createAccount(username, password, repeat);
                    Arrays.fill(repeat, '\0');
                } else {
                    result = admin.login(username, password);
                }
            } finally {
                Arrays.fill(password, '\0');
            }
            List<model.Security.Problem> found = problems;
            Admin.LoginResult checked = result;
            main.post(() -> loginChecked(screen, username, creating, found, checked));
        }).start();
    }

    private void loginChecked(StartScreens.Login screen, String username, boolean created,
                              List<model.Security.Problem> problems, Admin.LoginResult result) {
        if (stage.screen() != screen) {
            return;
        }
        if (created) {
            if (problems.isEmpty()) {
                activityLog.record(ActivityLog.Kind.ACCOUNT_CREATED, username);
                showMenu();
            } else {
                screen.showMessage(Texts.get("account.problem." + problems.get(0).name()));
            }
            return;
        }
        switch (result.status()) {
            case SUCCESS:
                activityLog.record(ActivityLog.Kind.LOGIN, admin.username().orElse(username));
                showMenu();
                break;
            case FAILED:
                activityLog.record(ActivityLog.Kind.LOGIN_FAILED, username);
                screen.showMessage(Texts.get("login.failed") + (result.waitSeconds() > 0
                        ? " " + Texts.get("login.wait", result.waitSeconds()) : ""));
                screen.clearPassword();
                break;
            case LOCKED:
                activityLog.record(ActivityLog.Kind.LOGIN_BLOCKED, username);
                screen.showMessage(Texts.get("login.locked") + " " + Texts.get("login.wait", result.waitSeconds()));
                break;
            default:
                activityLog.record(ActivityLog.Kind.LOGIN_TAMPERED);
                screen.showMessage(Texts.get("login.tampered"));
                break;
        }
    }

    // ------------------------------------------------------------------ main menu

    void showMenu() {
        Sounds.setScreenTheme(Sounds.Music.MENU);
        afterOverlay = null;
        String name = admin.isAdmin() ? admin.username().orElse("admin") : null;
        stage.show(StartScreens.menu(activity, name, SavedGame.exists(savedGameFile()), this));
        offerTutorialOnce();
    }

    private Path savedGameFile() {
        return data.resolve(SavedGame.FILE_NAME);
    }

    @Override
    public void newGameChosen() {
        testGame = false;
        showSetup();
    }

    private void showSetup() {
        QuestionBank bank = QuestionBank.instance();
        List<Game.Level> playable = new ArrayList<>();
        for (Game.Level level : Game.Level.values()) {
            if (bank.canPlay(level)) {
                playable.add(level);
            }
        }
        stage.show(new SetupScreen(activity, playable, this));
        afterOverlay = this::showMenu;
    }

    @Override
    public void continueChosen() {
        Optional<SavedGame> saved = SavedGame.open(savedGameFile());
        if (saved.isEmpty()) {
            SavedGame.remove(savedGameFile());
            GameWindows.info(stage, Texts.get("save.cannotOpen"), Texts.get("save.cannotOpenFix"));
            showMenu();
            return;
        }
        SavedGame.Summary summary = saved.get().summary();
        GameWindows.continueGame(stage, summary.players(), summary.level(), when(summary.savedAt()), () -> {
            try {
                Game game = saved.get().rebuild();
                SavedGame.remove(savedGameFile());
                play(game);
            } catch (RuntimeException e) {
                SavedGame.remove(savedGameFile());
                GameWindows.info(stage, Texts.get("save.cannotOpen"), Texts.get("save.cannotOpenFix"));
                showMenu();
            }
        });
    }

    private static String when(Instant saved) {
        LocalDateTime at = LocalDateTime.ofInstant(saved, ZoneId.systemDefault());
        LocalDate today = LocalDate.now();
        if (Duration.between(saved, Instant.now()).toMinutes() < 2) {
            return Texts.get("save.when.now");
        }
        if (at.toLocalDate().equals(today)) {
            return Texts.get("save.when.today", at.format(DateTimeFormatter.ofPattern("HH:mm")));
        }
        if (at.toLocalDate().equals(today.minusDays(1))) {
            return Texts.get("save.when.yesterday");
        }
        return Texts.get("save.when.date", at.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
    }

    @Override
    public void onlineChosen() {
        view.OnlineScreen screen = new view.OnlineScreen(activity, online);
        stage.show(screen);
        online.open(screen);
    }

    @Override
    public void howToPlayChosen() {
        startTutorial();
    }

    /** Play Online: the rooms of the room server and the online match. */
    private final OnlineController online = new OnlineController(this);

    /**
     * Starts the online match the room started, on the game screen.
     *
     * @param game the match, as the room started it
     * @return its game controller, or {@code null} if it could not get its number in the game history
     */
    GameController startOnlineMatch(Game game) {
        try {
            play(game, false);
            return gameController;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** @param text why the online room or match was lost, and what to do */
    void showOnlineProblem(String text) {
        GameWindows.info(stage, Texts.get("menu.online"), text);
    }

    /** The tutorial (How to Play): a short guided game against the computer. */
    private final TutorialController tutorial = new TutorialController(this);

    /** Starts the tutorial: its game on the game screen, in 2D, then its first step. */
    private void startTutorial() {
        Game game = tutorial.newGame();
        play(game, false);
        if (stage.screen() instanceof GameScreen screen) {
            screen.setViewMode(BoardView.ViewMode.FLAT, false);
            screen.runWhenIdle(() -> tutorial.showFirstStep(screen));
        }
    }

    /** Skip, or the end of the last step: the tutorial and its game end, and the main menu opens. */
    void tutorialEnded() {
        tutorial.stop();
        if (gameController != null) {
            gameController.stop();
            gameController = null;
        }
        showMenu();
    }

    /** The first time the app opens, the main menu offers the tutorial once: FIRST TIME HERE? */
    private void offerTutorialOnce() {
        if (settings.contains(Settings.TUTORIAL_OFFERED)) {
            return;
        }
        settings.set(Settings.TUTORIAL_OFFERED, true);
        settings.save();
        android.widget.LinearLayout card = view.Widgets.card(activity);
        card.addView(new view.Widgets.Title(activity, Texts.upper("tutorial.firstTitle"), 28),
                view.Widgets.wide(0, 6));
        card.addView(view.Widgets.label(activity, Texts.get("tutorial.firstLine"), 15, false, view.Ui.text()),
                view.Widgets.wide(0, 12));
        view.Widgets.ComicKey start = new view.Widgets.ComicKey(activity, Texts.upper("tutorial.start"),
                view.Widgets.PINK_PURPLE).size(44, 18);
        view.Widgets.ComicKey later = new view.Widgets.ComicKey(activity, Texts.upper("tutorial.notNow"),
                view.Widgets.LILAC).size(40, 17);
        card.addView(start, view.Widgets.wide(0, 8));
        card.addView(later, view.Widgets.wide(0, 0));
        Stage.Window window = stage.open(card, null);
        start.setOnClickListener(v -> {
            window.close();
            startTutorial();
        });
        later.setOnClickListener(v -> window.close());
    }

    @Override
    public void achievementsChosen() {
        List<GameHistory.GameRecord> games = history.readAll().games();
        List<Achievements.Standing> standings = Achievements.leaderboard(games);
        Map<String, Map<Achievements.Achievement, LocalDate>> unlocked = new HashMap<>();
        for (Achievements.Standing standing : standings) {
            unlocked.put(standing.name(), achievements.of(standing.name()));
        }
        showOverlay(InfoScreens.achievements(activity, standings, unlocked, this::showMenu), this::showMenu);
    }

    @Override
    public void historyChosen() {
        showOverlay(InfoScreens.history(activity, history.readAll().games(), this::showMenu), this::showMenu);
    }

    @Override
    public void newsChosen() {
        List<GameHistory.GameRecord> games = history.readAll().games();
        stage.open(StartScreens.linesCard(activity, Texts.get("news.title").toUpperCase(Texts.locale()),
                InfoScreens.news(activity, games, GameHistory.topWinners(games, 3))), null);
    }

    @Override
    public void questionsChosen() {
        adminController.showQuestions();
    }

    @Override
    public void profileChosen() {
        adminController.showProfile();
    }

    @Override
    public void testGameChosen() {
        testGame = true;
        showSetup();
    }

    @Override
    public void logOutChosen() {
        if (admin.isAdmin()) {
            activityLog.record(ActivityLog.Kind.LOGOUT, admin.username().orElse(""));
        }
        admin.enterAsGuest();
        showWelcome();
    }

    // ------------------------------------------------------------------ a match

    @Override
    public void startRequested(Game.Level level, Game.Mode mode, List<Player.Setup> setups) {
        try {
            QuestionBank bank = QuestionBank.instance();
            if (!bank.canPlay(level)) {
                throw new IllegalStateException(Texts.get("bank.easyOnly"));
            }
            List<Player.Setup> players = mode == Game.Mode.TEAMS ? Game.inTeamColors(setups) : setups;
            Game game;
            if (testGame && admin.isAdmin()) {
                java.security.SecureRandom strong = new java.security.SecureRandom();
                model.RandomGenerator rng = strong::nextLong;
                model.Board board = model.Board.build(level, model.Board.Seat.forPlayers(players.size()), rng);
                activityLog.record(ActivityLog.Kind.TEST_GAME, level.name(), players.size());
                game = Game.testGame(level, board, players, model.Dice.forLevel(level, rng),
                        new model.Dice.Boosted(rng, model.Dice.ULTRA_BOOST_FACES), bank.newDeck(rng),
                        () -> model.Surprise.draw(rng), rng, java.time.Clock.systemUTC(), mode);
            } else {
                game = SavedGame.newGame(level, mode, players, bank.questions());
            }
            SavedGame.remove(savedGameFile());
            play(game, true);
        } catch (IllegalArgumentException | IllegalStateException e) {
            GameWindows.info(stage, Texts.get("game.cannotStart", e.getMessage()), Texts.get("game.cannotStartFix"));
        }
    }

    private void play(Game game) {
        play(game, false);
    }

    /**
     * Starts a match on the game screen.
     *
     * @param game  the match
     * @param intro {@code true} for a new match: the scratches, then a card for every player
     */
    private void play(Game game, boolean intro) {
        if (gameController != null) {
            gameController.stop();
        }
        int gameId = history.nextGameId();
        GameScreen screen = new GameScreen(activity, stage, game.state(), gameId, null);
        GameController controller = new GameController(this, game, gameId, screen,
                settings.isOn(Settings.TURN_TIMER));
        screen.setListener(controller);
        screenOf.clear();
        screenOf.put(controller, screen);
        gameController = controller;
        screen.applyChoices(settings.isOn(Settings.COMIC_EFFECTS), stepMillis());
        screen.setViewMode(viewMode(), false);
        afterOverlay = null;
        stage.show(screen);
        if (testMode != null) {
            testMode.stop();
            testMode = null;
        }
        if (game.isTestGame() && admin.isAdmin() && !tutorial.isTutorial(game)) {
            testMode = new TestModeController(game, controller, admin, screen);
        }
        Sounds.setScreenTheme(Sounds.Music.forLevel(game.level()));
        if (intro) {
            screen.playIntro();
        }
        controller.start();
    }

    private final Map<GameController, GameScreen> screenOf = new HashMap<>();
    /** The admin's test panel of the test game on the screen, or {@code null}. */
    private TestModeController testMode;

    private BoardView.ViewMode viewMode() {
        try {
            return BoardView.ViewMode.valueOf(settings.get(Settings.BOARD_VIEW, "FLAT"));
        } catch (IllegalArgumentException e) {
            return BoardView.ViewMode.FLAT;
        }
    }

    /** @param mode how the board is looked at, remembered for the next game */
    void boardViewChosen(BoardView.ViewMode mode) {
        settings.set(Settings.BOARD_VIEW, mode.name());
        settings.save();
    }

    private void resumeGameScreen() {
        GameScreen screen = screenOf.get(gameController);
        if (screen != null) {
            screen.applyChoices(settings.isOn(Settings.COMIC_EFFECTS), stepMillis());
            stage.show(screen);
            screen.refresh();
        }
        gameController.setPaused(false);
        afterOverlay = null;
    }

    /** Opens the rules over a running game; the turn timer waits. */
    void showRulesOverGame(Game.Level level) {
        gameController.setPaused(true);
        showOverlay(InfoScreens.rules(activity, level, this::resumeGameScreen), this::resumeGameScreen);
    }

    /** Opens the settings over a running game; the turn timer waits. */
    void showSettingsOverGame() {
        gameController.setPaused(true);
        afterOverlay = this::resumeGameScreen;
        showSettings();
    }

    /** Leave the game?: Stay, Save and quit, Quit without saving. */
    void quitGameRequested() {
        if (gameController == null || !gameController.isRunning()) {
            showMenu();
            return;
        }
        if (online.isPlaying()) {
            // Online the game goes on for the others, and the computer plays for this player.
            List<GameWindows.Choice> choices = new ArrayList<>();
            choices.add(new GameWindows.Choice(Texts.get("save.leave.stay"), Widgets.GREEN, () -> {
            }));
            choices.add(new GameWindows.Choice(Texts.get("online.leave"), Widgets.RED, () -> {
                online.leaveMatch();
                gameController = null;
                showMenu();
            }));
            GameWindows.message(stage, Texts.get("save.leave.title"), Texts.get("online.quitConfirm"), choices);
            return;
        }
        gameController.setPaused(true);
        Game game = gameController.game();
        List<GameWindows.Choice> choices = new ArrayList<>();
        choices.add(new GameWindows.Choice(Texts.get("save.leave.stay"), Widgets.GREEN,
                () -> gameController.setPaused(false)));
        if (SavedGame.canSave(game)) {
            choices.add(new GameWindows.Choice(Texts.get("save.leave.save"), Widgets.CYAN_BLUE, () -> {
                if (SavedGame.save(game, savedGameFile())) {
                    gameController.stop();
                    gameController = null;
                    showMenu();
                } else {
                    gameController.setPaused(false);
                    GameWindows.info(stage, Texts.get("save.cannotSave"), Texts.get("save.cannotSaveFix"));
                }
            }));
        }
        choices.add(new GameWindows.Choice(Texts.get("save.leave.quit"), Widgets.RED, () -> {
            gameController.setPaused(false);
            game.quit();
        }));
        GameWindows.message(stage, Texts.get("save.leave.title"), Texts.get("save.leave.line"), choices);
    }

    /** @param answer a question answered by a person, for the question statistics */
    void questionAnswered(Game.Answer answer) {
        questionStats.record(answer.question(), answer.chosenIndex());
    }

    /**
     * The match is over: it is written to the game history (unless it was quit or a test game), achievements are
     * unlocked, and the end of the game is shown.
     *
     * @param controller the match's controller
     */
    void matchFinished(GameController controller) {
        online.matchEnded();
        Game game = controller.game();
        controller.stop();
        gameController = null;
        boolean saved = false;
        if (!game.isTestGame() && !game.wasQuitEarly()) {
            try {
                history.append(GameHistory.GameRecord.of(controller.gameId(), game, LocalDateTime.now()));
                achievements.record(game, LocalDate.now());
                saved = true;
            } catch (UncheckedIOException ex) {
                GameWindows.info(stage, Texts.get("over.saveFailed", controller.gameId()),
                        Texts.get("over.saveFailedFix"));
            }
        }
        if (!game.wasQuitEarly() && !game.ranking().isEmpty()) {
            Sounds.play(Sounds.Effect.WIN);
        }
        stage.show(new GameOverScreen(activity, stage, game.state(), controller.gameId(), saved, this));
        afterOverlay = this::showMenu;
    }

    @Override
    public void menuChosen() {
        showMenu();
    }

    // ------------------------------------------------------------------ files from the phone

    /**
     * Copies a file the user chose with the phone's file chooser into the app, so the model can read it.
     *
     * @param uri  the chosen file
     * @param name the name to give it
     * @return where it is in the app
     * @throws IOException if it cannot be read
     */
    Path copyIn(Uri uri, String name) throws IOException {
        Path target = data.resolve("import").resolve(name);
        Files.createDirectories(target.getParent());
        try (InputStream in = activity.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IOException("The file cannot be opened");
            }
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return target;
    }

    /**
     * The phone's file chooser came back.
     *
     * @param requestCode what it was opened for
     * @param resultCode  whether a file was chosen
     * @param result      the chosen file
     */
    void fileChosen(int requestCode, int resultCode, Intent result) {
        if (requestCode == IMPORT_REQUEST && resultCode == Activity.RESULT_OK && result != null
                && result.getData() != null) {
            adminController.importFile(result.getData());
        }
    }
}
