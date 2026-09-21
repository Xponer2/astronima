package play.xponer.astronima.sim.codex;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * codex-calculator.md §2.1 / codex-calculator-c4a.md §2.5: a calculator calls the real model, it
 * never reimplements it. Rule 13's own guard already proves the mechanical half of that -
 * {@code Calculators.java} is under {@code sim/} and {@code CodexUi} consults it by name, so it
 * cannot sit unwired. This is the other half: every {@code compute()} body holds no floating-
 * point literal of its own — only calls into {@code sim/}, comparisons against named constants
 * declared above it, and the {@code Output} records it returns. Ranges, steps and presets in
 * {@code inputs()} are deliberately out of scope — parent design §2.1: "UI, not physics".
 */
class CalculatorSourceTest {

    private static final Path SOURCE =
            Path.of("src/main/java/play/xponer/astronima/sim/codex/Calculators.java");

    // A floating-point literal: digits, a decimal point, digits, optional exponent. Deliberately
    // does not match a bare integer - values.get(0), List.of(...) and friends stay legal, which
    // is the actual line parent §2.1 draws.
    private static final Pattern FLOAT_LITERAL =
            Pattern.compile("\\b\\d+\\.\\d+([eE][-+]?\\d+)?[fFdD]?\\b");

    @Test
    void computeNeverContainsABareFloatingPointLiteral() throws IOException {
        String source = code(Files.readString(SOURCE));
        List<String> offenders = new ArrayList<>();
        int at = 0;
        while (true) {
            int start = source.indexOf("compute(List<Double> values)", at);
            if (start < 0) {
                break;
            }
            String body = methodBody(source, start);
            at = start + 1;
            Matcher matcher = FLOAT_LITERAL.matcher(body);
            while (matcher.find()) {
                offenders.add(matcher.group());
            }
        }
        assertTrue(offenders.isEmpty(),
                "a calculator's compute() held a bare floating-point literal instead of a named"
                        + " constant or a call into sim/ - rule 46's own scar, a port of a model"
                        + " that can silently drift from it: " + offenders);
    }

    /** The text strictly between the matching {@code {}} pair opening right after
     *  {@code declarationStart} - the method's own body, brace-counted rather than assumed to sit
     *  at one fixed indent, since {@code compute()} here is nested two classes deep. */
    private static String methodBody(String source, int declarationStart) {
        int open = source.indexOf('{', declarationStart);
        int depth = 0;
        for (int i = open; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return source.substring(open + 1, i);
                }
            }
        }
        return source.substring(open + 1);
    }

    /** Comments and string literals blanked, so a number written in prose does not count
     *  (rule 33: a guard that greps text is satisfied by prose). */
    private static String code(String source) {
        return source
                .replaceAll("(?s)/\\*.*?\\*/", " ")
                .replaceAll("(?m)//.*$", " ")
                .replaceAll("\"(\\\\.|[^\"\\\\])*\"", "\"\"");
    }
}
