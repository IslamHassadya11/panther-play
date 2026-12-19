package view;

import java.util.Random;

/**
 * The game's own theme songs, made note by note as on the computer: "Night Panther" for the menus, and "Panther Run",
 * "Panther Prowl" and "Panther Storm" for an Easy, a Medium and a Hard match.
 */
final class ThemeSynth {

    /** Samples per second; enough for these simple sounds. */
    static final float RATE = 22_050f;

    /**
     * Only static helpers; no objects of this class are created.
     */
    private ThemeSynth() {
    }

    /** The shape of a sound wave. */
    private enum Wave {
        /** Pure and soft (bells, chimes). */
        SINE,
        /** Mellow, a little hollow (bass, plucks). */
        TRIANGLE,
        /** Bright, game-like (melody), made of only a few harmonics so it is not harsh. */
        SQUARE
    }

    /** Rest in a melody. */
    private static final int REST = -1;
    /** The previous melody note goes on. */
    private static final int HOLD = 0;

    /**
     * @param music     a theme
     * @param intensity 0 (calm) to {@link Sounds#MAX_INTENSITY}; the menu theme ignores it
     * @return its samples, between -1 and 1; the end joins the start without a click
     */
    static float[] renderSong(Sounds.Music music, int intensity) {
        return switch (music) {
            case MENU -> nightPanther();
            case EASY -> levelTheme(PANTHER_RUN, intensity);
            case MEDIUM -> levelTheme(PANTHER_PROWL, intensity);
            case HARD -> levelTheme(PANTHER_STORM, intensity);
        };
    }

    /**
     * "Night Panther": calm A-minor theme for the menus, 84 beats per minute, 16 bars. Soft chords, a rippling
     * arpeggio, a bass and a dreamy melody.
     */
    private static float[] nightPanther() {
        double bar = 4 * 60.0 / 84;
        int[][] chords = {{57, 60, 64}, {57, 60, 65}, {55, 60, 64}, {55, 59, 62},
                {57, 60, 64}, {57, 60, 65}, {57, 62, 65}, {56, 59, 64}};
        int[] bass = {45, 41, 48, 43, 45, 41, 38, 40};
        int[][] melody = {
                {76, HOLD, 74, 72, 69, HOLD, 72, 74},
                {72, HOLD, HOLD, 69, 65, HOLD, 69, 72},
                {76, HOLD, 79, 76, 72, HOLD, 74, 76},
                {74, HOLD, HOLD, 71, 67, HOLD, REST, REST},
                {69, 72, 76, HOLD, 81, HOLD, 79, 76},
                {77, HOLD, 76, 74, 72, HOLD, 69, HOLD},
                {74, HOLD, 77, HOLD, 76, 74, 72, HOLD},
                {71, HOLD, 68, HOLD, 64, HOLD, REST, REST}};
        int bars = 16;
        float[] b = buffer(bar * bars);
        double eighth = bar / 8;
        for (int i = 0; i < bars; i++) {
            int c = i % 8;
            double start = i * bar;
            for (int n : chords[c]) {
                note(b, start, bar, frequencyOf(n), 0.07, Wave.SINE, 0.4, 0.5, 0, 0, 0);
            }
            note(b, start, bar * 0.48, frequencyOf(bass[c]), 0.22, Wave.TRIANGLE, 0.01, 0.2, 1.5, 0, 0);
            note(b, start + bar / 2, bar * 0.48, frequencyOf(bass[c]), 0.18, Wave.TRIANGLE, 0.01, 0.2, 1.5, 0, 0);
            for (int k = 0; k < 8; k++) {
                int n = chords[c][k % 3] + (k >= 3 && k < 6 ? 12 : 0);
                note(b, start + k * eighth, eighth * 1.6, frequencyOf(n + 12), 0.06, Wave.TRIANGLE, 0.005, 0.15, 5, 0, 0);
            }
            // The melody rests in bars 9-12, so the song breathes before it comes back.
            if (i < 8 || i >= 12) {
                melody(b, melody[c], start, eighth, 0, 0.13, Wave.SQUARE, 0.006);
            }
        }
        return normalize(b, 0.9);
    }

    /**
     * The notes of a level theme: 8 bars that are played twice (the second time the melody is an octave lower).
     *
     * @param bpm     beats per minute at the calmest intensity
     * @param chords  three MIDI notes per bar
     * @param bass    one MIDI bass note per bar
     * @param melody  eight eighth notes per bar ({@link #HOLD} and {@link #REST} allowed)
     * @param kickHz  pitch of the bass drum
     */
    private record ThemeNotes(double bpm, int[][] chords, int[] bass, int[][] melody, double kickHz) {
    }

    /** "Panther Run": lively C-major theme of an Easy match, 116 beats per minute. */
    private static final ThemeNotes PANTHER_RUN = new ThemeNotes(116,
            new int[][]{{60, 64, 67}, {59, 62, 67}, {60, 64, 69}, {60, 65, 69},
                    {60, 64, 67}, {59, 62, 67}, {60, 65, 69}, {59, 62, 67}},
            new int[]{36, 43, 45, 41, 36, 43, 41, 43},
            new int[][]{
                    {72, 76, 79, 76, 84, HOLD, 79, HOLD},
                    {79, HOLD, 74, 71, 74, HOLD, 79, HOLD},
                    {81, HOLD, 76, 72, 76, HOLD, 81, 79},
                    {77, HOLD, 72, 69, 72, 74, 76, 77},
                    {79, HOLD, 76, HOLD, 72, 76, 79, 84},
                    {83, HOLD, 79, HOLD, 74, HOLD, 79, 81},
                    {81, 79, 77, 76, 77, HOLD, 81, HOLD},
                    {79, HOLD, HOLD, HOLD, 74, HOLD, 71, HOLD}}, 120);

    /** "Panther Prowl": driving A-minor theme of a Medium match, 126 beats per minute. */
    private static final ThemeNotes PANTHER_PROWL = new ThemeNotes(126,
            new int[][]{{57, 60, 64}, {53, 57, 60}, {55, 60, 64}, {55, 59, 62},
                    {57, 60, 64}, {53, 57, 60}, {50, 53, 57}, {52, 56, 59}},
            new int[]{45, 41, 48, 43, 45, 41, 38, 40},
            new int[][]{
                    {76, HOLD, 72, 76, 79, HOLD, 76, 72},
                    {77, HOLD, 76, 74, 72, HOLD, 69, HOLD},
                    {72, 74, 76, HOLD, 79, 76, 74, 72},
                    {74, HOLD, 71, HOLD, 67, HOLD, 71, 74},
                    {76, HOLD, 81, HOLD, 79, 76, 74, 76},
                    {77, 76, 74, 72, 74, HOLD, 69, HOLD},
                    {74, HOLD, 77, HOLD, 81, HOLD, 77, 74},
                    {76, HOLD, 71, HOLD, 68, HOLD, 64, HOLD}}, 110);

    /** "Panther Storm": fast, heavy D-minor theme of a Hard match, 140 beats per minute. */
    private static final ThemeNotes PANTHER_STORM = new ThemeNotes(140,
            new int[][]{{62, 65, 69}, {58, 62, 65}, {60, 64, 67}, {57, 60, 64},
                    {62, 65, 69}, {58, 62, 65}, {55, 58, 62}, {57, 61, 64}},
            new int[]{38, 34, 36, 33, 38, 34, 31, 33},
            new int[][]{
                    {74, HOLD, 77, 74, 81, HOLD, 77, 74},
                    {77, HOLD, 74, 70, 74, HOLD, 77, HOLD},
                    {79, HOLD, 76, 72, 76, 79, 84, HOLD},
                    {81, HOLD, 76, HOLD, 72, HOLD, 76, HOLD},
                    {86, HOLD, 81, 77, 74, 77, 81, 86},
                    {82, HOLD, 77, HOLD, 74, HOLD, 70, HOLD},
                    {79, 82, 86, HOLD, 82, 79, 74, HOLD},
                    {81, HOLD, HOLD, HOLD, 73, HOLD, 76, HOLD}}, 100);

    /**
     * A level theme at an intensity, 16 bars with drums, a pulsing bass, chords and a bouncy melody (an octave
     * lower the second time).
     * <ul>
     *     <li>0, calm: a soft kick, quiet hi-hats, no snare.</li>
     *     <li>1, the match is on: kick, snare and hi-hats on every eighth.</li>
     *     <li>2, the final stretch: 6% faster, hi-hats on every sixteenth, an extra kick, a crash every four bars
     *         and the melody doubled an octave higher.</li>
     * </ul>
     */
    private static float[] levelTheme(ThemeNotes theme, int intensity) {
        int level = Math.max(0, Math.min(Sounds.MAX_INTENSITY, intensity));
        double bpm = theme.bpm() * (level == Sounds.MAX_INTENSITY ? 1.06 : 1.0);
        double bar = 4 * 60.0 / bpm;
        int bars = 16;
        float[] b = buffer(bar * bars);
        double eighth = bar / 8;
        Random random = new Random(11);
        for (int i = 0; i < bars; i++) {
            int c = i % 8;
            double start = i * bar;
            if (level == Sounds.MAX_INTENSITY && i % 4 == 0) {
                noise(b, start, 0.6, 0.16, 5, random);
            }
            for (int beat = 0; beat < 4; beat++) {
                double t = start + beat * bar / 4;
                if (beat % 2 == 0) {
                    note(b, t, 0.18, theme.kickHz(), level == 0 ? 0.35 : 0.5, Wave.SINE, 0.001, 0.08, 18, 0, 45);
                } else if (level > 0) {
                    noise(b, t, 0.14, 0.22, 28, random);
                    note(b, t, 0.08, 190, 0.15, Wave.TRIANGLE, 0.001, 0.05, 30, 0, 0);
                }
                if (level == Sounds.MAX_INTENSITY && beat == 3) {
                    note(b, t + eighth, 0.15, theme.kickHz(), 0.4, Wave.SINE, 0.001, 0.07, 18, 0, 45);
                }
                int hats = level == 0 ? 1 : level == 1 ? 2 : 4;
                for (int h = 0; h < hats; h++) {
                    noise(b, t + h * bar / 4 / hats, 0.03, level == 0 ? 0.03 : 0.06, 140, random);
                }
                for (int n : theme.chords()[c]) {
                    note(b, t + eighth, eighth * 0.9, frequencyOf(n), 0.045, Wave.TRIANGLE, 0.004, 0.05, 6, 0, 0);
                }
            }
            for (int k = 0; k < 8; k++) {
                if (level == 0 && k % 2 == 1) {
                    continue;
                }
                int n = theme.bass()[c] + (k % 4 == 3 ? 7 : 0);
                note(b, start + k * eighth, eighth * (level == 0 ? 1.7 : 0.85), frequencyOf(n), 0.22,
                        Wave.TRIANGLE, 0.004, 0.04, 3, 0, 0);
            }
            int transpose = i < 8 ? 0 : -12;
            melody(b, theme.melody()[c], start, eighth, transpose, level == 0 ? 0.1 : 0.12, Wave.SQUARE, 0.004);
            if (level == Sounds.MAX_INTENSITY) {
                melody(b, theme.melody()[c], start, eighth, transpose + 12, 0.05, Wave.SINE, 0.004);
            }
        }
        return normalize(b, 0.9);
    }

    /**
     * Plays one bar of a melody: each value is a MIDI note, {@link #HOLD} (the note before goes on) or {@link #REST}.
     */
    private static void melody(float[] b, int[] notes, double start, double eighth, int transpose, double amp,
                               Wave wave, double vibrato) {
        for (int k = 0; k < notes.length; k++) {
            if (notes[k] <= HOLD) {
                continue;
            }
            int length = 1;
            while (k + length < notes.length && notes[k + length] == HOLD) {
                length++;
            }
            note(b, start + k * eighth, eighth * length, frequencyOf(notes[k] + transpose), amp, wave, 0.01, 0.06, 1.2,
                    vibrato, 0);
        }
    }

    // ------------------------------------------------------------------ building blocks

    /**
     * Adds one note to the buffer. Samples past the end continue at the start, so loops stay seamless.
     *
     * @param start   start time in seconds
     * @param length  length in seconds
     * @param hz      pitch
     * @param amp     loudness 0–1
     * @param attack  seconds to fade in
     * @param release seconds to fade out at the end
     * @param decay   how fast the note dies away (0 = it holds)
     * @param vibrato depth of a gentle pitch wobble (0 = none)
     * @param endHz   pitch at the end for a slide, or 0 for a steady pitch
     */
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

    /**
     * Adds a burst of noise (drums, dice knocks).
     */
    private static void noise(float[] b, double start, double length, double amp, double decay, Random random) {
        int first = (int) (start * RATE);
        int count = (int) (length * RATE);
        for (int i = 0; i < count; i++) {
            double t = i / RATE;
            b[(first + i) % b.length] += (float) (amp * Math.exp(-decay * t) * (random.nextDouble() * 2 - 1));
        }
    }

    /**
     * One value of a wave at the given phase.
     */
    private static double wave(Wave wave, double x) {
        return switch (wave) {
            case SINE -> Math.sin(x);
            case TRIANGLE -> 0.81 * (Math.sin(x) - Math.sin(3 * x) / 9 + Math.sin(5 * x) / 25);
            case SQUARE -> 0.8 * (Math.sin(x) + Math.sin(3 * x) / 3 + Math.sin(5 * x) / 5 + Math.sin(7 * x) / 7);
        };
    }

    /**
     * @param midi a MIDI note number (60 = middle C)
     * @return its pitch in Hz
     */
    static double frequencyOf(int midi) {
        return 440 * Math.pow(2, (midi - 69) / 12.0);
    }

    /**
     * An empty buffer of the given length.
     */
    private static float[] buffer(double seconds) {
        return new float[Math.max(1, (int) (seconds * RATE))];
    }

    /**
     * Scales the samples so the loudest one reaches the given peak.
     */
    private static float[] normalize(float[] b, double peak) {
        float max = 0;
        for (float v : b) {
            max = Math.max(max, Math.abs(v));
        }
        if (max > 0) {
            float scale = (float) (peak / max);
            for (int i = 0; i < b.length; i++) {
                b[i] *= scale;
            }
        }
        return b;
    }

    /**
     * Turns samples into 16-bit little-endian sound data at the given volume; values are clipped to -1..1.
     *
     * @param samples samples between -1 and 1
     * @param volume  0–1
     * @return the sound data
     */
    static byte[] toPcmBytes(float[] samples, double volume) {
        byte[] out = new byte[samples.length * 2];
        for (int i = 0; i < samples.length; i++) {
            double v = Math.max(-1, Math.min(1, samples[i] * volume));
            short s = (short) Math.round(v * Short.MAX_VALUE);
            out[2 * i] = (byte) s;
            out[2 * i + 1] = (byte) (s >> 8);
        }
        return out;
    }
}
