package view;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The sounds of the app: the same sound effects as the computer game, made by the same little synthesizer, and the
 * game's own songs with their covers, as in the music bar and the Sound window.
 */
public final class Sounds {

    /** The sound effects of the game. */
    public enum Effect { CLICK, DICE, MOVE, RELEASE, CAPTURE, HOME, RIGHT, WRONG, SURPRISE, NOTICE, TURN, WARNING, TICK, WIN }

    /** Where the music comes from, as on the computer. */
    public enum Source {
        /** The songs of the music folder. */
        SOUNDTRACK,
        /** The game's own themes, one for each screen. */
        THEMES,
        /** The songs, then the themes. */
        BOTH,
        /** No music. */
        OFF
    }

    /** The game's own themes: one for the menus and one for each level. */
    public enum Music {
        /** "Night Panther": the calm theme of the menus. */
        MENU,
        /** "Panther Run": the lively theme of an Easy match. */
        EASY,
        /** "Panther Prowl": the driving theme of a Medium match. */
        MEDIUM,
        /** "Panther Storm": the fast, heavy theme of a Hard match. */
        HARD;

        /**
         * @param level a game level
         * @return the theme of that level
         */
        public static Music forLevel(model.Game.Level level) {
            switch (level) {
                case EASY:
                    return EASY;
                case MEDIUM:
                    return MEDIUM;
                default:
                    return HARD;
            }
        }
    }

    /** One song of the soundtrack. */
    public record Song(String file, String title, String artist, String cover) {
    }

    /** Told when the song or its state changes, so the music bar can show it. */
    public interface Listener {
        void songChanged(Song song, boolean playing);
    }

    private static Context context;
    private static SoundPool pool;
    private static final Map<Effect, Integer> LOADED = new EnumMap<>(Effect.class);
    private static final ExecutorService MAKER = Executors.newSingleThreadExecutor();
    private static boolean effectsOn = true;
    private static float effectsVolume = 0.8f;

    private static final List<Song> SONGS = new ArrayList<>();
    /** What can be played: the songs, the game's themes, or both, as chosen in Settings. */
    private static final List<Song> TRACKS = new ArrayList<>();
    /** The start of the file name of a theme in the list of tracks. */
    private static final String THEME = "theme:";
    /** The highest intensity of a level theme, as on the computer. */
    static final int MAX_INTENSITY = 2;
    private static Source source = Source.SOUNDTRACK;
    /** The theme of the screen on display: the menus, or the level of the match. */
    private static Music screenTheme = Music.MENU;
    private static final android.os.Handler MAIN = new android.os.Handler(android.os.Looper.getMainLooper());
    private static MediaPlayer player;
    private static int current = -1;
    private static boolean musicOn = true;
    private static float musicVolume = 0.6f;
    private static boolean shuffle;
    private static boolean repeat;
    private static boolean paused;
    private static final List<Listener> LISTENERS = new ArrayList<>();
    private static final Random RANDOM = new Random();

    private Sounds() {
    }

    /**
     * Prepares the sound effects in the background and reads the list of songs; called once when the app starts.
     *
     * @param app the app
     */
    public static void init(Context app) {
        context = app.getApplicationContext();
        pool = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()).build();
        MAKER.execute(() -> {
            for (Effect effect : Effect.values()) {
                try {
                    File file = new File(context.getCacheDir(), "effect_" + effect.name().toLowerCase() + ".wav");
                    if (!file.exists()) {
                        writeWave(file, Synth.render(effect));
                    }
                    int id = pool.load(file.getPath(), 1);
                    synchronized (LOADED) {
                        LOADED.put(effect, id);
                    }
                } catch (IOException | RuntimeException e) {
                    // That effect stays silent.
                }
            }
        });
        readSongs();
    }

    private static void readSongs() {
        SONGS.clear();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(context.getAssets().open("music/songs.txt"),
                StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\|");
                if (parts.length >= 4) {
                    SONGS.add(new Song(parts[0].strip(), parts[1].strip(), parts[2].strip(), parts[3].strip()));
                }
            }
        } catch (IOException e) {
            // No songs.
        }
        refreshTracks();
    }

    /** Builds the list of tracks again from the chosen source. */
    private static void refreshTracks() {
        TRACKS.clear();
        if (source == Source.SOUNDTRACK || source == Source.BOTH) {
            TRACKS.addAll(SONGS);
        }
        if (source == Source.THEMES || source == Source.BOTH) {
            for (Music theme : Music.values()) {
                TRACKS.add(new Song(THEME + theme.name(), Texts.get("song." + theme.name()), "Panther Ludo", ""));
            }
        }
    }

    /**
     * Chooses where the music comes from: the songs, the game's themes, both, or none.
     *
     * @param chosen the source
     */
    public static void setSource(Source chosen) {
        Source old = source;
        source = chosen == null ? Source.SOUNDTRACK : chosen;
        if (old == source) {
            return;
        }
        refreshTracks();
        stopPlayer();
        current = -1;
        if (source == Source.OFF || !musicOn) {
            tell();
        } else if (source == Source.THEMES) {
            playTheme(screenTheme);
        } else {
            playSong(0);
        }
    }

    /** @return where the music comes from */
    public static Source source() {
        return source;
    }

    /**
     * Tells which screen is on display, so that with the game's themes each screen plays its own: the menus their
     * theme, a match the theme of its level.
     *
     * @param theme the theme of the screen
     */
    public static void setScreenTheme(Music theme) {
        if (theme == screenTheme) {
            return;
        }
        screenTheme = theme;
        Song now = song();
        boolean themePlays = now == null || now.file().startsWith(THEME);
        if (source == Source.THEMES && musicOn && themePlays) {
            playTheme(theme);
        }
    }

    private static void playTheme(Music theme) {
        for (int i = 0; i < TRACKS.size(); i++) {
            if (TRACKS.get(i).file().equals(THEME + theme.name())) {
                playSong(i);
                return;
            }
        }
    }

    /**
     * Plays a theme: made into a sound file the first time, in the background, then played again and again while the
     * themes alone are chosen.
     */
    private static void startTheme(Music theme, int index) {
        MAKER.execute(() -> {
            File file = new File(context.getCacheDir(), "theme_" + theme.name().toLowerCase() + ".wav");
            try {
                if (!file.exists()) {
                    writeWave(file, ThemeSynth.renderSong(theme, 1));
                }
            } catch (IOException | RuntimeException e) {
                return;
            }
            MAIN.post(() -> {
                if (current != index || !musicOn || source == Source.OFF) {
                    return;
                }
                stopPlayer();
                try {
                    MediaPlayer media = new MediaPlayer();
                    media.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
                    media.setDataSource(file.getPath());
                    media.setVolume(musicVolume, musicVolume);
                    media.setLooping(source == Source.THEMES || repeat);
                    media.setOnCompletionListener(done -> next());
                    media.prepare();
                    media.start();
                    player = media;
                    paused = false;
                } catch (IOException | RuntimeException e) {
                    player = null;
                }
                tell();
            });
        });
        tell();
    }

    // ------------------------------------------------------------------ sound effects

    /**
     * @param on     {@code true} to hear the sound effects
     * @param volume their volume, from 0 to 1
     */
    public static void setEffects(boolean on, float volume) {
        effectsOn = on;
        effectsVolume = volume;
    }

    /**
     * Plays a sound effect, if the sound effects are on.
     *
     * @param effect the effect
     */
    public static void play(Effect effect) {
        if (!effectsOn || pool == null) {
            return;
        }
        Integer id;
        synchronized (LOADED) {
            id = LOADED.get(effect);
        }
        if (id != null) {
            pool.play(id, effectsVolume, effectsVolume, 1, 0, 1f);
        }
    }

    private static void writeWave(File file, float[] samples) throws IOException {
        int rate = (int) Synth.RATE;
        ByteBuffer data = ByteBuffer.allocate(44 + samples.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        data.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + samples.length * 2)
                .put("WAVE".getBytes(StandardCharsets.US_ASCII)).put("fmt ".getBytes(StandardCharsets.US_ASCII))
                .putInt(16).putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * 2)
                .putShort((short) 2).putShort((short) 16).put("data".getBytes(StandardCharsets.US_ASCII))
                .putInt(samples.length * 2);
        for (float s : samples) {
            data.putShort((short) Math.round(Math.max(-1, Math.min(1, s)) * 32000));
        }
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(data.array());
        }
    }

    // ------------------------------------------------------------------ the songs

    /** @return the songs of the soundtrack */
    public static List<Song> songs() {
        return List.copyOf(TRACKS);
    }

    /** @param listener told whenever the song changes */
    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
        listener.songChanged(song(), isPlaying());
    }

    /** @param listener no longer told */
    public static void removeListener(Listener listener) {
        LISTENERS.remove(listener);
    }

    private static void tell() {
        Song song = song();
        boolean playing = isPlaying();
        for (Listener listener : new ArrayList<>(LISTENERS)) {
            listener.songChanged(song, playing);
        }
    }

    /**
     * @param song a song or a theme of the list
     * @return the place of its cover picture in the app; the game's themes show the game's icon
     */
    public static String coverOf(Song song) {
        return song.cover().isEmpty() ? "images/app/icon_128.png" : "music/covers/" + song.cover();
    }

    /** @return the song now, or {@code null} for none */
    public static Song song() {
        return current >= 0 && current < TRACKS.size() ? TRACKS.get(current) : null;
    }

    /** @return {@code true} while a song is heard */
    public static boolean isPlaying() {
        return player != null && !paused && musicOn;
    }

    /**
     * @param on       {@code true} for music
     * @param volume   its volume, from 0 to 1
     * @param mixed    {@code true} to play the songs in a random order
     * @param again    {@code true} to play the same song again and again
     */
    public static void setMusic(boolean on, float volume, boolean mixed, boolean again) {
        musicOn = on;
        musicVolume = volume;
        shuffle = mixed;
        repeat = again;
        if (player != null) {
            player.setVolume(volume, volume);
        }
        if (!on || source == Source.OFF) {
            stopPlayer();
        } else if (player == null && !TRACKS.isEmpty()) {
            if (current < 0 && source == Source.THEMES && screenTheme != null) {
                playTheme(screenTheme);
            } else {
                playSong(current < 0 ? 0 : current);
            }
        }
        tell();
    }

    /** @return {@code true} if the songs are mixed */
    public static boolean isShuffle() {
        return shuffle;
    }

    /** @return {@code true} if a song plays again and again */
    public static boolean isRepeat() {
        return repeat;
    }

    /** @return the place of the song now in the list, or -1 */
    public static int currentIndex() {
        return current;
    }

    /**
     * Plays a song of the list from its beginning.
     *
     * @param index its place in the list
     */
    public static void playSong(int index) {
        if (TRACKS.isEmpty() || context == null) {
            return;
        }
        current = Math.floorMod(index, TRACKS.size());
        stopPlayer();
        if (!musicOn) {
            tell();
            return;
        }
        Song track = TRACKS.get(current);
        if (track.file().startsWith(THEME)) {
            startTheme(Music.valueOf(track.file().substring(THEME.length())), current);
            return;
        }
        try (AssetFileDescriptor file = context.getAssets().openFd("music/" + track.file())) {
            MediaPlayer media = new MediaPlayer();
            media.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            media.setDataSource(file.getFileDescriptor(), file.getStartOffset(), file.getLength());
            media.setVolume(musicVolume, musicVolume);
            media.setOnCompletionListener(done -> {
                if (repeat) {
                    playSong(current);
                } else {
                    next();
                }
            });
            media.prepare();
            media.start();
            player = media;
            paused = false;
        } catch (IOException | RuntimeException e) {
            player = null;
        }
        tell();
    }

    /** Plays the next song (a random one when the songs are mixed). */
    public static void next() {
        if (TRACKS.isEmpty()) {
            return;
        }
        playSong(shuffle && TRACKS.size() > 1 ? (current + 1 + RANDOM.nextInt(TRACKS.size() - 1)) : current + 1);
    }

    /** Plays the song before. */
    public static void back() {
        playSong(current - 1);
    }

    /** Pauses the song, or goes on with it. */
    public static void pauseOrPlay() {
        if (player == null) {
            if (musicOn) {
                playSong(Math.max(0, current));
            }
            return;
        }
        if (paused) {
            player.start();
            paused = false;
        } else {
            player.pause();
            paused = true;
        }
        tell();
    }

    /** @return how far the song is, from 0 to 1 */
    public static float progress() {
        try {
            return player == null || player.getDuration() <= 0 ? 0
                    : player.getCurrentPosition() / (float) player.getDuration();
        } catch (IllegalStateException e) {
            return 0;
        }
    }

    /** @return where the song now is, in milliseconds, so it can go on from there */
    public static int position() {
        try {
            return player == null ? 0 : player.getCurrentPosition();
        } catch (IllegalStateException e) {
            return 0;
        }
    }

    /**
     * Goes on with a song from where it stopped.
     *
     * @param index  its place in the list
     * @param millis where it stopped
     */
    public static void goOn(int index, int millis) {
        playSong(index);
        if (player != null && millis > 0) {
            player.seekTo(millis);
        }
    }

    /** Stops the music while the app is not on the screen. */
    public static void pauseForBackground() {
        if (player != null && !paused) {
            player.pause();
        }
    }

    /** Goes on with the music when the app is back on the screen. */
    public static void resumeFromBackground() {
        if (player != null && !paused && musicOn) {
            player.start();
        }
    }

    private static void stopPlayer() {
        if (player != null) {
            try {
                player.release();
            } catch (RuntimeException ignored) {
                // Already gone.
            }
            player = null;
        }
    }

    /**
     * The little synthesizer of the computer game's sound effects, note for note the same.
     */
    static final class Synth {
        static final float RATE = 22_050f;

        private enum Wave { SINE, TRIANGLE, SQUARE }

        private Synth() {
        }

        static float[] render(Effect effect) {
            switch (effect) {
                case CLICK: {
                    float[] b = buffer(0.06);
                    note(b, 0, 0.05, 1250, 0.5, Wave.SINE, 0.002, 0.03, 40, 0, 0);
                    return b;
                }
                case DICE:
                    return diceKnocks();
                case MOVE: {
                    float[] b = buffer(0.22);
                    note(b, 0, 0.09, 520, 0.45, Wave.TRIANGLE, 0.003, 0.04, 20, 0, 640);
                    note(b, 0.09, 0.11, 640, 0.4, Wave.TRIANGLE, 0.003, 0.05, 20, 0, 780);
                    return b;
                }
                case RELEASE:
                    return arpeggio(new int[]{72, 76, 79, 84}, 0.07, 0.25, Wave.TRIANGLE, 0.45);
                case CAPTURE: {
                    float[] b = buffer(0.45);
                    note(b, 0, 0.38, 760, 0.42, Wave.SQUARE, 0.003, 0.1, 4, 0, 110);
                    noise(b, 0, 0.12, 0.35, 30, new Random(3));
                    return b;
                }
                case HOME:
                    return homeChime();
                case RIGHT: {
                    float[] b = buffer(0.7);
                    note(b, 0, 0.5, frequencyOf(88), 0.45, Wave.SINE, 0.003, 0.3, 5, 0, 0);
                    note(b, 0.12, 0.55, frequencyOf(93), 0.45, Wave.SINE, 0.003, 0.35, 4, 0, 0);
                    return b;
                }
                case WRONG: {
                    float[] b = buffer(0.55);
                    note(b, 0, 0.2, 220, 0.35, Wave.SQUARE, 0.005, 0.05, 3, 0, 0);
                    note(b, 0.22, 0.3, 185, 0.35, Wave.SQUARE, 0.005, 0.12, 3, 0, 0);
                    return b;
                }
                case SURPRISE:
                    return arpeggio(new int[]{72, 74, 76, 78, 80, 82, 84, 86}, 0.05, 0.3, Wave.SINE, 0.4);
                case NOTICE: {
                    float[] b = buffer(0.35);
                    note(b, 0, 0.3, 330, 0.5, Wave.TRIANGLE, 0.004, 0.12, 8, 0, 240);
                    return b;
                }
                case TURN: {
                    float[] b = buffer(0.5);
                    note(b, 0, 0.45, frequencyOf(79), 0.3, Wave.SINE, 0.004, 0.3, 6, 0, 0);
                    note(b, 0.06, 0.4, frequencyOf(86), 0.25, Wave.SINE, 0.004, 0.3, 6, 0, 0);
                    return b;
                }
                case WARNING: {
                    float[] b = buffer(0.36);
                    note(b, 0, 0.12, 880, 0.4, Wave.SQUARE, 0.003, 0.03, 0, 0, 0);
                    note(b, 0.2, 0.12, 880, 0.4, Wave.SQUARE, 0.003, 0.03, 0, 0, 0);
                    return b;
                }
                case TICK: {
                    float[] b = buffer(0.05);
                    note(b, 0, 0.04, 1500, 0.35, Wave.TRIANGLE, 0.001, 0.02, 80, 0, 0);
                    return b;
                }
                default:
                    return winFanfare();
            }
        }

        private static float[] diceKnocks() {
            float[] b = buffer(0.7);
            Random random = new Random(7);
            double t = 0;
            for (int i = 0; i < 7; i++) {
                double amp = 0.55 * Math.pow(0.82, i);
                noise(b, t, 0.025, amp, 120, random);
                note(b, t, 0.05, 260 + random.nextInt(220), amp * 0.8, Wave.TRIANGLE, 0.001, 0.02, 60, 0, 0);
                t += 0.04 + random.nextDouble() * 0.05;
            }
            return b;
        }

        private static float[] homeChime() {
            float[] b = arpeggio(new int[]{84, 88, 91, 96}, 0.08, 0.45, Wave.SINE, 0.45);
            int delay = (int) (0.18 * RATE);
            float[] echo = Arrays.copyOf(b, b.length + delay);
            for (int i = 0; i < b.length; i++) {
                echo[i + delay] += b[i] * 0.35f;
            }
            return echo;
        }

        private static float[] winFanfare() {
            float[] b = buffer(1.9);
            int[] run = {60, 64, 67, 72};
            for (int i = 0; i < run.length; i++) {
                note(b, i * 0.15, 0.16, frequencyOf(run[i] + 12), 0.35, Wave.SQUARE, 0.004, 0.05, 2, 0, 0);
            }
            for (int n : new int[]{72, 76, 79, 84}) {
                note(b, 0.6, 1.25, frequencyOf(n), 0.22, Wave.TRIANGLE, 0.01, 0.6, 1.2, 0.004, 0);
            }
            note(b, 0.6, 1.25, frequencyOf(48), 0.3, Wave.TRIANGLE, 0.01, 0.6, 1.2, 0, 0);
            return b;
        }

        private static float[] arpeggio(int[] notes, double step, double ring, Wave wave, double amp) {
            float[] b = buffer(step * notes.length + ring);
            for (int i = 0; i < notes.length; i++) {
                note(b, i * step, ring, frequencyOf(notes[i]), amp, wave, 0.003, ring * 0.6, 6, 0, 0);
            }
            return b;
        }

        private static float[] buffer(double seconds) {
            return new float[Math.max(1, (int) (seconds * RATE))];
        }

        private static void note(float[] b, double start, double length, double hz, double amp, Wave wave,
                                 double attack, double release, double decay, double vibrato, double endHz) {
            int first = (int) (start * RATE);
            int count = (int) (length * RATE);
            double phase = 0;
            for (int i = 0; i < count; i++) {
                double t = i / RATE;
                double f = endHz > 0 ? hz + (endHz - hz) * t / length : hz;
                if (vibrato > 0) {
                    f *= 1 + vibrato * Math.sin(2 * Math.PI * 5.5 * t);
                }
                phase += 2 * Math.PI * f / RATE;
                double env = Math.min(1, t / attack) * Math.min(1, (length - t) / release) * Math.exp(-decay * t);
                b[(first + i) % b.length] += (float) (amp * env * wave(wave, phase));
            }
        }

        private static void noise(float[] b, double start, double length, double amp, double decay, Random random) {
            int first = (int) (start * RATE);
            int count = (int) (length * RATE);
            for (int i = 0; i < count; i++) {
                double t = i / RATE;
                b[(first + i) % b.length] += (float) (amp * Math.exp(-decay * t) * (random.nextDouble() * 2 - 1));
            }
        }

        private static double wave(Wave wave, double x) {
            switch (wave) {
                case SINE:
                    return Math.sin(x);
                case TRIANGLE:
                    return 0.81 * (Math.sin(x) - Math.sin(3 * x) / 9 + Math.sin(5 * x) / 25);
                default:
                    return 0.8 * (Math.sin(x) + Math.sin(3 * x) / 3 + Math.sin(5 * x) / 5 + Math.sin(7 * x) / 7);
            }
        }

        static double frequencyOf(int midi) {
            return 440 * Math.pow(2, (midi - 69) / 12.0);
        }
    }
}
