package play.xponer.astronima;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The Russian translation covers everything the game can say, and says nothing the game cannot.
 *
 * <p>Translation rots in one direction and silently: a new item is added, its English name is
 * generated, and the Russian file simply does not have that key. Minecraft falls back to English
 * for it, so the game keeps working and the only symptom is a menu that is nine tenths translated.
 * This project had drifted to <strong>32 of 407 keys</strong> before anybody counted — the UI and
 * the keybinds were translated and every single item name was not.
 *
 * <p>The reverse rots too. A key removed from the English file leaves a dead entry behind that
 * nothing will ever show, and the next person reads it as coverage.
 */
class LanguageTest {

    private static final Path ENGLISH = Path.of(
            "src/generated/resources/assets/astronima/lang/en_us.json");
    private static final Path RUSSIAN = Path.of(
            "src/main/resources/assets/astronima/lang/ru_ru.json");

    @Test
    void everyEnglishStringHasARussianOne() throws IOException {
        JsonObject english = read(ENGLISH);
        JsonObject russian = read(RUSSIAN);

        List<String> untranslated = new ArrayList<>();
        for (String key : english.keySet()) {
            if (!russian.has(key)) {
                untranslated.add(key);
            }
        }
        if (!untranslated.isEmpty()) {
            fail(untranslated.size() + " strings have no Russian: " + untranslated);
        }
    }

    @Test
    void noRussianStringIsLeftBehindByTheEnglishItTranslated() throws IOException {
        JsonObject english = read(ENGLISH);
        JsonObject russian = read(RUSSIAN);

        List<String> orphans = new ArrayList<>();
        for (String key : russian.keySet()) {
            if (!english.has(key)) {
                orphans.add(key);
            }
        }
        if (!orphans.isEmpty()) {
            fail("Russian keys the game will never show, because English dropped them: "
                    + orphans);
        }
    }

    /**
     * <strong>A format argument that changes count or order is a crash, not a typo.</strong>
     *
     * <p>{@code %1$s wearing out — %2$s%% left} translated with one placeholder throws when the
     * suit reports wear, and it throws in Russian only — which means it ships. Counting them is
     * the cheapest check that exists for the one translation mistake that is not cosmetic.
     */
    @Test
    void aTranslationTakesTheSameArgumentsAsTheStringItReplaces() throws IOException {
        JsonObject english = read(ENGLISH);
        JsonObject russian = read(RUSSIAN);

        List<String> mismatched = new ArrayList<>();
        for (Map.Entry<String, com.google.gson.JsonElement> entry : english.entrySet()) {
            if (!russian.has(entry.getKey())) {
                continue; // the other test owns that complaint
            }
            int expected = placeholders(entry.getValue().getAsString());
            int actual = placeholders(russian.get(entry.getKey()).getAsString());
            if (expected != actual) {
                mismatched.add(entry.getKey() + " takes " + expected + " arguments in English and "
                        + actual + " in Russian");
            }
        }
        if (!mismatched.isEmpty()) {
            fail(String.join("\n", mismatched));
        }
    }

    /** Every {@code %s}, {@code %d} or {@code %1$s}, but not the {@code %%} that means a sign. */
    private static int placeholders(String text) {
        int count = 0;
        for (int i = 0; i < text.length() - 1; i++) {
            if (text.charAt(i) != '%') {
                continue;
            }
            char next = text.charAt(i + 1);
            if (next == '%') {
                i++; // an escaped percent sign is not an argument
            } else {
                count++;
            }
        }
        return count;
    }

    @Test
    void theRussianFileIsActuallyRussian() throws IOException {
        JsonObject russian = read(RUSSIAN);
        List<String> english = new ArrayList<>();
        for (String key : russian.keySet()) {
            if (!key.startsWith("item.") && !key.startsWith("block.")) {
                continue;
            }
            String value = russian.get(key).getAsString();
            if (value.chars().noneMatch(c -> c >= 0x0400 && c <= 0x04FF)) {
                english.add(key + " = " + value);
            }
        }
        // "Astronima" is a name and stays a name; anything else is a line somebody forgot.
        assertTrue(english.isEmpty(), "these names were copied across untranslated: " + english);
    }

    private static List<String> first(List<String> all) {
        return all.size() <= 8 ? all : all.subList(0, 8);
    }

    private static JsonObject read(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
