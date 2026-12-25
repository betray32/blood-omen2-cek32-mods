package dev.cek32.bo2launcher;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/** The launcher's own texts, in the language the player chose. */
final class Strings {

    static final List<String> LANGUAGES = List.of("en", "es");

    private static String language = "en";
    private static Properties texts = load("en");

    private Strings() {}

    static String language() {
        return language;
    }

    static void use(String code) {
        language = LANGUAGES.contains(code) ? code : "en";
        texts = load(language);
    }

    /** The system language if the launcher speaks it, otherwise English. */
    static String systemLanguage() {
        String code = Locale.getDefault().getLanguage();
        return LANGUAGES.contains(code) ? code : "en";
    }

    static String get(String key, Object... values) {
        String text = texts.getProperty(key, key);
        return values.length == 0 ? text : MessageFormat.format(text.replace("'", "''"), values);
    }

    static Properties load(String code) {
        return loadFile("strings_" + code + ".properties");
    }

    static Properties loadFile(String name) {
        try (InputStream in = Strings.class.getResourceAsStream(name);
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            Properties properties = new Properties();
            properties.load(reader);
            return properties;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
