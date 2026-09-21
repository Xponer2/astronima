package play.xponer.astronima.crafting;
import java.util.*;
import org.junit.jupiter.api.Test;
class DepthProbeTest {
    @Test void depths() {
        Map<String,List<String>> needs = new LinkedHashMap<>();
        for (CraftingTree.Source s : CraftingTree.sources()) {
            String r; List<String> in;
            switch (s) {
                case CraftingTree.Shaped x -> { r = x.result(); in = List.copyOf(x.keys().values()); }
                case CraftingTree.Shapeless x -> { r = x.result(); in = List.copyOf(x.inputs().keySet()); }
                case CraftingTree.WorldSource x -> { r = x.id(); in = List.of(); }
                case CraftingTree.Transformation x -> { r = x.result(); in = List.of(x.from()); }
                case CraftingTree.Cooking x -> { r = x.result(); in = List.of(x.input()); }
                default -> { continue; }
            }
            needs.merge(r, in, (a,b) -> a.size() <= b.size() ? a : b);
        }
        Map<String,Integer> depth = new HashMap<>();
        for (int pass = 0; pass < 40; pass++) {
            for (var e : needs.entrySet()) {
                int d = 0; boolean ok = true;
                for (String i : e.getValue()) {
                    Integer di = depth.get(i);
                    if (di == null) { if (needs.containsKey(i)) { ok = false; break; } else { di = 0; } }
                    d = Math.max(d, di + 1);
                }
                if (ok) depth.merge(e.getKey(), d, Math::min);
            }
        }
        needs.keySet().stream()
            .sorted(Comparator.comparingInt(k -> depth.getOrDefault(k, 99)))
            .forEach(k -> System.out.println("DEPTH " + depth.getOrDefault(k,99) + " " + k));
    }
}
