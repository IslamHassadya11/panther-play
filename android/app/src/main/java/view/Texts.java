package view;

import android.content.Context;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

/**
 * Every text of the app in the five languages of the game. The texts are the same files as in the computer game
 * (texts_en, texts_he, texts_ar, texts_ru, texts_es), so both say the same words. A text that a language does not
 * have is taken from English. Values use {0}, {1}, ... for names and numbers.
 */
public final class Texts {

    /** The languages of the game. */
    public enum Language {
        ENGLISH("en", "English", false),
        HEBREW("he", "עברית", true),
        ARABIC("ar", "العربية", true),
        RUSSIAN("ru", "Русский", false),
        SPANISH("es", "Español", false);

        private final String code;
        private final String nativeName;
        private final boolean rightToLeft;

        Language(String code, String nativeName, boolean rightToLeft) {
            this.code = code;
            this.nativeName = nativeName;
            this.rightToLeft = rightToLeft;
        }

        /** @return the language's own name, such as עברית */
        public String nativeName() {
            return nativeName;
        }

        /** @return {@code true} for Hebrew and Arabic */
        public boolean isRightToLeft() {
            return rightToLeft;
        }

        /** @return the two-letter code of its text file */
        public String code() {
            return code;
        }
    }

    private static Properties english = new Properties();
    private static Properties current = english;
    private static Language language = Language.ENGLISH;
    private static Context context;

    private Texts() {
    }

    /**
     * Reads the English texts; called once when the app starts.
     *
     * @param app the app
     */
    public static void init(Context app) {
        context = app.getApplicationContext();
        english = read(Language.ENGLISH);
        current = english;
    }

    private static Properties read(Language language) {
        Properties texts = new Properties();
        if (context == null) {
            return texts;
        }
        try (InputStream in = context.getAssets().open("texts/texts_" + language.code() + ".properties")) {
            texts.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            // Missing texts fall back to English, and missing English texts to their key.
        }
        return texts;
    }

    /**
     * @param chosen the language of every text from now on
     */
    public static void setLanguage(Language chosen) {
        language = chosen == null ? Language.ENGLISH : chosen;
        current = language == Language.ENGLISH ? english : read(language);
    }

    /** @return the language of the texts now */
    public static Language language() {
        return language;
    }

    /**
     * @param name the name of a language as kept in the settings, or {@code null}
     * @return that language, or English
     */
    public static Language languageNamed(String name) {
        try {
            return name == null ? Language.ENGLISH : Language.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Language.ENGLISH;
        }
    }

    /**
     * @param key    the key of the text
     * @param values what goes in place of {0}, {1}, ...
     * @return the text in the language now
     */
    public static String get(String key, Object... values) {
        String text = current.getProperty(key);
        if (text == null) {
            text = english.getProperty(key, key);
        }
        for (int i = 0; i < values.length; i++) {
            text = text.replace("{" + i + "}", String.valueOf(values[i]));
        }
        return text;
    }

    /**
     * @param key the key of a text
     * @return {@code true} if a language has a text for it
     */
    public static boolean has(String key) {
        return current.getProperty(key) != null || english.getProperty(key) != null;
    }

    /**
     * @param level a level of the game
     * @return its name in the language of the app
     */
    public static String level(model.Game.Level level) {
        return get("level." + level.name());
    }

    /**
     * @param color a piece color
     * @return the color's name; a custom color shows its RGB code
     */
    public static String color(model.Player.Color color) {
        String key = "color." + color.name();
        if (has(key)) {
            return get(key);
        }
        return get("color.custom", String.format(Locale.ROOT, "#%06X", color.rgb()));
    }

    /**
     * @param key    the key of the text
     * @param values what goes in place of {0}, {1}, ...
     * @return the text in capitals, as on the comic keys
     */
    public static String upper(String key, Object... values) {
        return get(key, values).toUpperCase(locale());
    }

    /** @return the locale of the language now, for capitals and numbers */
    public static Locale locale() {
        return new Locale(language.code());
    }
}
