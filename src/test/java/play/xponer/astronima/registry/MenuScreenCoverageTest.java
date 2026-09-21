package play.xponer.astronima.registry;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every menu the server can open has a screen the client can draw.
 *
 * <p>{@code ModMenus} already carries the scar in a comment: a menu type was added and its
 * screen was forgotten, so the server opened a menu the client could not draw and the block
 * simply <em>did nothing at all</em> when right-clicked. Nothing failed — not the build, not
 * the tests, not the datagen — because a missing screen registration is not a compile error
 * anywhere. That is the same shape as the invisible indicators, and it gets the same kind
 * of guard.
 *
 * <p>Read as source text because the registries need a running game, and a check that only
 * works inside the game is no use at the point this mistake gets made.
 */
class MenuScreenCoverageTest {
    private static final Path MENUS =
            Path.of("src/main/java/play/xponer/astronima/registry/ModMenus.java");
    private static final Path RENDERERS = Path.of(
            "src/main/java/play/xponer/astronima/client/render/ModCurioRenderers.java");

    @Test
    void everyRegisteredMenuHasAScreen() throws IOException {
        Set<String> menus = new LinkedHashSet<>();
        // Only the DeferredHolder entries: the DeferredRegister itself is the registry,
        // not a menu, and matching it made this guard cry wolf on its first run.
        Matcher declared = Pattern.compile(
                "DeferredHolder<MenuType<\\?>,\\s*MenuType<[^>]+>>\\s+([A-Z][A-Z0-9_]*)\\s*=",
                Pattern.DOTALL).matcher(Files.readString(MENUS));
        while (declared.find()) {
            menus.add(declared.group(1));
        }
        assertTrue(menus.size() >= 2,
                "found no menu registrations - has ModMenus been restructured?");

        String registration = Files.readString(RENDERERS);
        List<String> unopenable = new ArrayList<>();
        for (String menu : menus) {
            // Either registered by name, or swept up by a list the registration iterates
            // (the processing machines share one screen and are registered in a loop).
            boolean byName = registration.contains("ModMenus." + menu + ".get()");
            boolean byGroup = registration.contains("ModMenus.processing()")
                    && Files.readString(MENUS).contains("processing()")
                    && inProcessingList(menu);
            if (!byName && !byGroup) {
                unopenable.add(menu);
            }
        }
        assertTrue(unopenable.isEmpty(),
                "menus with no screen registered - the block would open nothing and look"
                        + " broken: " + unopenable);
    }

    /** True when the menu is one of the ones the processing() helper returns. */
    private static boolean inProcessingList(String menu) throws IOException {
        String source = Files.readString(MENUS);
        Matcher list = Pattern.compile("processing\\(\\)\\s*\\{[^}]*return[^;]*;", Pattern.DOTALL)
                .matcher(source);
        return list.find() && list.group().contains(menu);
    }
}
