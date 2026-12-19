package view;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The phone's own voice for reading aloud: Android's text-to-speech writes each sentence to a WAV file, which the
 * game plays like any other voice.
 */
public final class PhoneVoice implements Speech.Voice {
    /** {@code true} when the game runs on an Android phone. */
    static final boolean ON_PHONE = onAndroid();

    /** The app, set when it starts. */
    private static volatile android.content.Context context;

    private android.speech.tts.TextToSpeech tts;
    private final Object lock = new Object();
    private int next;

    /**
     * @param app the app, which the phone's voice belongs to
     */
    public static void setContext(android.content.Context app) {
        context = app;
    }

    private static boolean onAndroid() {
        try {
            Class.forName("android.os.Build");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    @Override
    public Set<String> start() throws IOException {
        android.content.Context c = context;
        if (c == null) {
            throw new IOException("no phone");
        }
        CountDownLatch ready = new CountDownLatch(1);
        AtomicBoolean ok = new AtomicBoolean();
        tts = new android.speech.tts.TextToSpeech(c, status -> {
            ok.set(status == android.speech.tts.TextToSpeech.SUCCESS);
            ready.countDown();
        });
        try {
            if (!ready.await(8, TimeUnit.SECONDS) || !ok.get()) {
                throw new IOException("the phone has no voice");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted");
        }
        Set<String> languages = new TreeSet<>();
        Set<Locale> available = null;
        try {
            available = tts.getAvailableLanguages();
        } catch (RuntimeException ignored) {
            // Some voices cannot list their languages.
        }
        if (available != null) {
            for (Locale l : available) {
                languages.add(code(l.getLanguage()));
            }
        }
        for (String code : new String[]{"en", "he", "ar", "ru"}) {
            int answer = tts.isLanguageAvailable(Locale.forLanguageTag(code));
            if (answer >= android.speech.tts.TextToSpeech.LANG_AVAILABLE) {
                languages.add(code);
            }
        }
        if (languages.isEmpty()) {
            throw new IOException("the phone has no voice");
        }
        return languages;
    }

    /** Android still calls Hebrew "iw" in places. */
    private static String code(String language) {
        return switch (language) {
            case "iw" -> "he";
            case "in" -> "id";
            case "ji" -> "yi";
            default -> language;
        };
    }

    @Override
    public byte[] wav(String text, String language) throws IOException {
        return wav(text, language, 1.0);
    }

    @Override
    public byte[] wav(String text, String language, double rate) throws IOException {
        if (tts == null || text == null || text.isBlank()) {
            return new byte[0];
        }
        synchronized (lock) {
            android.content.Context c = context;
            File file = new File(c.getCacheDir(), "voice-" + (next++ % 4) + ".wav");
            String id = "s" + next;
            CountDownLatch done = new CountDownLatch(1);
            AtomicBoolean ok = new AtomicBoolean();
            tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
                @Override
                public void onStart(String utteranceId) {
                }

                @Override
                public void onDone(String utteranceId) {
                    if (id.equals(utteranceId)) {
                        ok.set(true);
                        done.countDown();
                    }
                }

                @Override
                @SuppressWarnings("deprecation")
                public void onError(String utteranceId) {
                    if (id.equals(utteranceId)) {
                        done.countDown();
                    }
                }
            });
            tts.setLanguage(Locale.forLanguageTag(language));
            tts.setSpeechRate((float) rate);
            android.os.Bundle params = new android.os.Bundle();
            int started = tts.synthesizeToFile(text, params, file, id);
            if (started != android.speech.tts.TextToSpeech.SUCCESS) {
                throw new IOException("the voice does not work");
            }
            try {
                if (!done.await(30, TimeUnit.SECONDS) || !ok.get()) {
                    return new byte[0];
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return new byte[0];
            }
            byte[] bytes = Files.readAllBytes(file.toPath());
            file.delete();
            return bytes;
        }
    }
}
