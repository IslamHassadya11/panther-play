package view;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

/**
 * Read aloud, as on the computer: the phone's own voice reads what happens in a match (whose turn it is, the dice,
 * the moves, the questions and their answers, the surprises) in the language of the app, at the chosen speed.
 */
public final class Speech {

    private static TextToSpeech voice;
    private static boolean ready;
    private static boolean on;
    private static float speed = 1f;
    private static Locale spoken;

    private Speech() {
    }

    /**
     * Prepares the phone's voice; called once when the app starts.
     *
     * @param app the app
     */
    public static void init(Context app) {
        voice = new TextToSpeech(app.getApplicationContext(), status -> {
            ready = status == TextToSpeech.SUCCESS;
            if (ready) {
                applyLanguage();
            }
        });
    }

    /**
     * @param reading   {@code true} to read aloud
     * @param readSpeed SLOW, NORMAL or FAST
     */
    public static void set(boolean reading, String readSpeed) {
        on = reading;
        speed = "SLOW".equals(readSpeed) ? 0.75f : "FAST".equals(readSpeed) ? 1.35f : 1f;
        if (!on) {
            stop();
        }
        applyLanguage();
    }

    /** @return {@code true} while read aloud is on */
    public static boolean isOn() {
        return on;
    }

    /** @return {@code true} while the voice is still reading */
    public static boolean isBusy() {
        return on && ready && voice != null && voice.isSpeaking();
    }

    private static void applyLanguage() {
        if (!ready || voice == null) {
            return;
        }
        Locale wanted = Texts.locale();
        if (!wanted.equals(spoken)) {
            int result = voice.setLanguage(wanted);
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                voice.setLanguage(Locale.ENGLISH);
            }
            spoken = wanted;
        }
        voice.setSpeechRate(speed);
    }

    /**
     * Reads a sentence after the ones already waiting.
     *
     * @param text what to read
     */
    public static void say(String text) {
        speak(text, TextToSpeech.QUEUE_ADD);
    }

    /**
     * Reads a sentence at once, in place of what was being read.
     *
     * @param text what to read
     */
    public static void sayNow(String text) {
        speak(text, TextToSpeech.QUEUE_FLUSH);
    }

    private static void speak(String text, int mode) {
        if (!on || !ready || voice == null || text == null || text.isBlank()) {
            return;
        }
        applyLanguage();
        // The invisible direction marks of Hebrew and Arabic are not read.
        voice.speak(text.replace("\u200F", "").replace("\u200E", ""), mode, null, "panther");
    }

    /** Stops reading. */
    public static void stop() {
        if (voice != null && ready) {
            voice.stop();
        }
    }
}
