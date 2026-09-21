package play.xponer.astronima.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import play.xponer.astronima.crafting.CraftingTree;
import play.xponer.astronima.crafting.Tiers;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Dumps {@link CraftingTree} to a single self-contained HTML page, so the whole crafting web can
 * be read without opening the game.
 *
 * <h2>Why this stays correct without ever being touched again</h2>
 * It never names an item. It walks {@link CraftingTree#sources()} — the same list every reachability
 * and tier test in this project already walks — and {@link CraftingTree#usageNotes()} and
 * {@link Tiers#roster()} the same way, so a new recipe added anywhere in {@code CraftingTree.java}
 * appears here the next time this runs, with no line in this file to update. The one thing that
 * would need a real edit is a wholly new {@link CraftingTree.Source} variant, and the compiler
 * would refuse to build this file until the new {@code case} was added — the same
 * exhaustiveness the sealed interface already buys every switch in the main codebase.
 *
 * <p>Run with {@code ./gradlew dumpCraftingTree}. Writes {@code build/reports/crafting-tree.html}.
 */
public final class CraftingDump {

    /** Where the mod's own procedural sprites live — see {@code tools/textures.py}. */
    private static final List<Path> SPRITE_DIRS = List.of(
            Path.of("src/main/resources/assets/astronima/textures/item"),
            Path.of("src/main/resources/assets/astronima/textures/block"));

    public static void main(String[] args) throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("generatedAt", Instant.now().toString());
        root.add("tiers", tiersJson());
        root.add("items", itemsJson());
        root.add("sprites", spritesJson());

        String html = PAGE.replace("__CRAFTING_DATA__", root.toString());

        Path out = Path.of(args.length > 0 ? args[0] : "build/reports/crafting-tree.html");
        Files.createDirectories(out.getParent());
        Files.writeString(out, html, StandardCharsets.UTF_8);
        System.out.println("Wrote " + out.toAbsolutePath());
    }

    /**
     * Every procedural sprite this mod ships, as {@code astronima:<name> -> data: URI} — so the
     * page needs no second file beside it and no network fetch to show a real icon rather than a
     * text label. Read straight off disk rather than through Minecraft's own resource-loading
     * (which would need the game booted), the same "walk the tree, name nothing" shape the rest
     * of this class already uses: a new texture from {@code tools/textures.py} appears here the
     * next time this runs, nothing in this file names it.
     */
    private static JsonObject spritesJson() throws IOException {
        JsonObject sprites = new JsonObject();
        for (Path dir : SPRITE_DIRS) {
            if (!Files.isDirectory(dir)) {
                continue;
            }
            try (var files = Files.list(dir)) {
                List<Path> pngs = files.filter(p -> p.toString().endsWith(".png"))
                        .sorted(Comparator.comparing(Path::toString))
                        .toList();
                for (Path png : pngs) {
                    String name = png.getFileName().toString();
                    name = name.substring(0, name.length() - ".png".length());
                    String id = "astronima:" + name;
                    if (sprites.has(id)) {
                        continue; // item texture already claimed this id; block texture yields
                    }
                    byte[] bytes = Files.readAllBytes(png);
                    sprites.addProperty(id, "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes));
                }
            }
        }
        return sprites;
    }

    private static JsonArray tiersJson() {
        JsonArray tiers = new JsonArray();
        for (Tiers.Tier tier : Tiers.Tier.values()) {
            JsonObject t = new JsonObject();
            t.addProperty("id", tier.name());
            t.addProperty("title", tier.title());
            t.addProperty("blurb", tier.blurb());
            tiers.add(t);
        }
        return tiers;
    }

    private static JsonArray itemsJson() {
        Map<String, List<CraftingTree.Source>> byResult = new LinkedHashMap<>();
        for (CraftingTree.Source source : CraftingTree.sources()) {
            byResult.computeIfAbsent(resultOf(source), k -> new ArrayList<>()).add(source);
        }
        Map<String, String> notes = CraftingTree.usageNotes();
        Map<String, Tiers.Tier> tiers = Tiers.roster();

        // Sorted rather than emitted in declaration order, for the same reason
        // Shapeless#orderedInputs() sorts: a stable diff across regenerations.
        JsonArray items = new JsonArray();
        for (Map.Entry<String, List<CraftingTree.Source>> entry : new TreeMap<>(byResult).entrySet()) {
            JsonObject item = new JsonObject();
            item.addProperty("id", entry.getKey());
            Tiers.Tier tier = tiers.get(entry.getKey());
            item.addProperty("tier", tier == null ? null : tier.name());
            String note = notes.get(entry.getKey());
            item.addProperty("note", note);

            JsonArray recipes = new JsonArray();
            for (CraftingTree.Source source : entry.getValue()) {
                recipes.add(recipeJson(source));
            }
            item.add("recipes", recipes);
            items.add(item);
        }
        return items;
    }

    private static String resultOf(CraftingTree.Source source) {
        return switch (source) {
            case CraftingTree.Shaped s -> s.result();
            case CraftingTree.Shapeless s -> s.result();
            case CraftingTree.Cooking s -> s.result();
            case CraftingTree.Transformation s -> s.result();
            case CraftingTree.WorldSource s -> s.id();
        };
    }

    private static JsonObject recipeJson(CraftingTree.Source source) {
        JsonObject r = new JsonObject();
        switch (source) {
            case CraftingTree.Shaped s -> {
                r.addProperty("kind", "shaped");
                r.addProperty("count", s.count());
                JsonArray pattern = new JsonArray();
                s.pattern().forEach(pattern::add);
                r.add("pattern", pattern);
                JsonObject keys = new JsonObject();
                s.keys().forEach((symbol, ingredient) -> keys.addProperty(String.valueOf(symbol), ingredient));
                r.add("keys", keys);
            }
            case CraftingTree.Shapeless s -> {
                r.addProperty("kind", "shapeless");
                r.addProperty("count", s.count());
                JsonObject inputs = new JsonObject();
                s.inputs().forEach(inputs::addProperty);
                r.add("inputs", inputs);
            }
            case CraftingTree.Cooking s -> {
                r.addProperty("kind", "cooking");
                r.addProperty("input", s.input());
                r.addProperty("xp", s.xp());
                r.addProperty("timeTicks", s.timeTicks());
            }
            case CraftingTree.Transformation s -> {
                r.addProperty("kind", "transformation");
                r.addProperty("from", s.from());
            }
            case CraftingTree.WorldSource s -> {
                r.addProperty("kind", "world");
                r.addProperty("how", s.how());
            }
        }
        return r;
    }

    /**
     * The page template, written once. Everything that can change between runs is the one
     * {@code __CRAFTING_DATA__} substitution above — the markup, styling and search/filter logic
     * below never touch a specific item id, so there is nothing here a new recipe could break.
     */
    private static final String PAGE = """
            <!doctype html>
            <html lang="ru">
            <head>
            <meta charset="utf-8">
            <title>Astronima — дерево крафтов</title>
            <style>
              :root {
                --bg: #0B1D17; --surface: #10281F; --surface-raised: #16332A;
                --edge: #06342a; --edge-soft: #1c3b30;
                --ink: #CBD6D2; --ink-dim: #8fa89f; --ink-faint: #5c7168;
                --accent: #63D98A; --accent-dim: #1D4432; --accent-strong: #9CF0B8;
                --warn: #E0A840; --warn-dim: #3A2C10;
                --font-display: ui-monospace, "SF Mono", "Cascadia Code", "JetBrains Mono", Consolas, monospace;
                --font-body: -apple-system, "Segoe UI", system-ui, Arial, sans-serif;
              }
              * { box-sizing: border-box; }
              html, body { margin: 0; padding: 0; }
              body {
                background: var(--bg); color: var(--ink); font-family: var(--font-body);
                font-size: 15px; line-height: 1.5;
              }
              a { color: var(--accent); }
              header {
                position: sticky; top: 0; z-index: 5;
                background: var(--surface); border-bottom: 1px solid var(--edge);
                padding: 14px 20px; display: flex; gap: 14px; flex-wrap: wrap; align-items: center;
              }
              header h1 { font-family: var(--font-display); font-size: 17px; margin: 0; white-space: nowrap; }
              header .count { font-family: var(--font-display); color: var(--ink-faint); font-size: 12.5px; }
              #search {
                flex: 1; min-width: 180px; max-width: 360px;
                background: var(--surface-raised); border: 1px solid var(--edge-soft);
                color: var(--ink); border-radius: 5px; padding: 8px 12px; font-size: 14px;
                font-family: var(--font-body);
              }
              #search:focus { outline: 1px solid var(--accent); }
              .tierbar { display: flex; gap: 6px; flex-wrap: wrap; }
              .tierbtn {
                font-family: var(--font-display); font-size: 12px; cursor: pointer;
                border: 1px solid var(--edge-soft); background: var(--surface-raised); color: var(--ink-dim);
                border-radius: 20px; padding: 5px 12px; user-select: none;
              }
              .tierbtn.active { border-color: var(--accent); color: var(--accent-strong); background: var(--accent-dim); }
              main { max-width: 1400px; margin: 0 auto; padding: 18px 20px 60px; }
              .tiergroup { margin-bottom: 26px; }
              .tiergroup .th {
                font-family: var(--font-display); font-size: 13px; text-transform: uppercase;
                letter-spacing: .08em; color: var(--accent-strong); margin: 0 0 3px;
              }
              .tiergroup .tb { color: var(--ink-faint); font-size: 12.5px; margin: 0 0 10px; max-width: 70ch; }
              .grid {
                display: grid; grid-template-columns: repeat(auto-fill, minmax(270px, 1fr)); gap: 10px;
              }
              .card {
                background: var(--surface); border: 1px solid var(--edge); border-radius: 6px;
                padding: 12px 14px;
              }
              .card-head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
              .card .id {
                font-family: var(--font-display); font-size: 12.5px; color: var(--ink);
                word-break: break-word;
              }
              .slot {
                width: 30px; height: 30px; flex: none;
                background: var(--surface-raised); border: 1px solid var(--edge-soft); border-radius: 4px;
                display: flex; align-items: center; justify-content: center; position: relative;
              }
              .slot img { width: 22px; height: 22px; image-rendering: pixelated; }
              .slot.blank { background: transparent; border-color: var(--edge); opacity: .4; }
              .slot.big { width: 38px; height: 38px; border-color: var(--accent); }
              .slot.big img { width: 28px; height: 28px; }
              .slot .n {
                position: absolute; right: 1px; bottom: 0; font-family: var(--font-display);
                font-size: 10px; color: var(--accent-strong); background: rgba(11,29,23,.85);
                border-radius: 2px; padding: 0 2px; line-height: 1.3;
              }
              .kind {
                display: inline-block; font-family: var(--font-display); font-size: 10.5px;
                text-transform: uppercase; letter-spacing: .05em; color: var(--bg); background: var(--accent);
                border-radius: 3px; padding: 1px 6px; margin: 0 0 5px;
              }
              .kind.world { background: var(--warn); }
              .recipe { border-top: 1px dashed var(--edge-soft); padding-top: 8px; margin-top: 8px; font-size: 12.5px; }
              .recipe:first-of-type { border-top: none; margin-top: 0; padding-top: 0; }
              .craftrow { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; margin: 4px 0; }
              .craftgrid { display: inline-grid; gap: 2px; }
              .arrow { color: var(--ink-faint); font-size: 16px; flex: none; }
              .ingredients { color: var(--ink-dim); font-family: var(--font-display); font-size: 11.5px; }
              .ingredients b { color: var(--ink); font-weight: 600; }
              .note { color: var(--ink-dim); font-size: 12.5px; margin-top: 8px; border-top: 1px solid var(--edge-soft); padding-top: 8px; }
              .empty { color: var(--ink-faint); text-align: center; padding: 40px 0; font-family: var(--font-display); }
            </style>
            </head>
            <body>
              <header>
                <h1>ASTRONIMA · ДЕРЕВО КРАФТОВ</h1>
                <input id="search" type="text" placeholder="Поиск по названию или ингредиенту…">
                <div class="tierbar" id="tierbar"></div>
                <span class="count" id="count"></span>
              </header>
              <main id="main"></main>

              <script id="data" type="application/json">__CRAFTING_DATA__</script>
              <script>
              const DATA = JSON.parse(document.getElementById('data').textContent);
              const tierbar = document.getElementById('tierbar');
              const main = document.getElementById('main');
              const search = document.getElementById('search');
              const countEl = document.getElementById('count');
              let activeTier = null;

              function short(id) { return id.includes(':') ? id.split(':')[1] : id; }

              function kindLabel(kind) {
                return { shaped: 'КРАФТ', shapeless: 'КРАФТ', cooking: 'ПЕЧЬ', transformation: 'МАШИНА', world: 'МИР' }[kind] || kind;
              }

              // A slot always shows something: the real sprite when one was found on disk,
              // or the item's own short id as a fallback (mainly vanilla minecraft: ids this
              // mod ships no texture for) - never a blank box pretending nothing is there.
              function slot(id, count, big) {
                const src = DATA.sprites[id];
                const cls = 'slot' + (big ? ' big' : '');
                const badge = count && count > 1 ? `<span class="n">${count}</span>` : '';
                const inner = src ? `<img src="${src}" alt="${id}" title="${id}">`
                  : `<span style="font-size:8px;color:var(--ink-faint);text-align:center;line-height:1.1">${short(id)}</span>`;
                return `<div class="${cls}" title="${id}">${inner}${badge}</div>`;
              }

              function blank() { return '<div class="slot blank"></div>'; }

              function recipeHtml(r, resultId) {
                if (r.kind === 'shaped') {
                  const cols = r.pattern[0].length;
                  const cells = r.pattern.join('').split('').map(ch =>
                    ch === ' ' ? blank() : slot(r.keys[ch], null, false)).join('');
                  return `<div class="recipe"><span class="kind">${kindLabel(r.kind)}</span>
                    <div class="craftrow">
                      <div class="craftgrid" style="grid-template-columns:repeat(${cols},30px)">${cells}</div>
                      <span class="arrow">→</span>${slot(resultId, r.count, true)}
                    </div></div>`;
                }
                if (r.kind === 'shapeless') {
                  const cells = Object.entries(r.inputs).map(([k, v]) => slot(k, v, false)).join('');
                  return `<div class="recipe"><span class="kind">${kindLabel(r.kind)}</span>
                    <div class="craftrow">${cells}<span class="arrow">→</span>${slot(resultId, r.count, true)}</div></div>`;
                }
                if (r.kind === 'cooking') {
                  return `<div class="recipe"><span class="kind">${kindLabel(r.kind)}</span>
                    <div class="craftrow">${slot(r.input, null, false)}<span class="arrow">🔥→</span>${slot(resultId, null, true)}</div>
                    <div class="ingredients">${r.xp} опыта · ${(r.timeTicks/20).toFixed(1)} с в печи</div></div>`;
                }
                if (r.kind === 'transformation') {
                  return `<div class="recipe"><span class="kind">${kindLabel(r.kind)}</span>
                    <div class="craftrow">${slot(r.from, null, false)}<span class="arrow">⚙→</span>${slot(resultId, null, true)}</div>
                    <div class="ingredients">через машину, не в сетке крафта</div></div>`;
                }
                return `<div class="recipe"><span class="kind world">${kindLabel(r.kind)}</span>
                  <div class="craftrow">${slot(resultId, null, true)}
                  <div class="ingredients">${r.how}</div></div></div>`;
              }

              function itemCard(item) {
                const recipes = item.recipes.map(r => recipeHtml(r, item.id)).join('');
                const note = item.note ? `<div class="note">${item.note}</div>` : '';
                return `<div class="card" data-search="${(item.id + ' ' + (item.note||'') + ' ' +
                  item.recipes.map(r => JSON.stringify(r)).join(' ')).toLowerCase()}">
                  <div class="card-head">${slot(item.id, null, true)}<div class="id">${item.id}</div></div>
                  ${recipes}${note}</div>`;
              }

              function render() {
                const q = search.value.trim().toLowerCase();
                main.innerHTML = '';
                let shown = 0;
                const byTier = {};
                DATA.tiers.forEach(t => byTier[t.id] = []);
                byTier['__none'] = [];
                DATA.items.forEach(item => {
                  (byTier[item.tier] || byTier['__none']).push(item);
                });
                DATA.tiers.forEach(t => {
                  if (activeTier && activeTier !== t.id) return;
                  const cards = byTier[t.id].filter(it =>
                    !q || (it.id + ' ' + (it.note||'') + ' ' + it.recipes.map(r => JSON.stringify(r)).join(' ')).toLowerCase().includes(q));
                  if (!cards.length) return;
                  shown += cards.length;
                  const g = document.createElement('div');
                  g.className = 'tiergroup';
                  g.innerHTML = `<div class="th">${t.title}</div><div class="tb">${t.blurb}</div>
                    <div class="grid">${cards.map(itemCard).join('')}</div>`;
                  main.appendChild(g);
                });
                if (!shown) main.innerHTML = '<div class="empty">Ничего не найдено</div>';
                countEl.textContent = shown + ' / ' + DATA.items.length + ' предметов';
              }

              DATA.tiers.forEach(t => {
                const b = document.createElement('span');
                b.className = 'tierbtn';
                b.textContent = t.title;
                b.onclick = () => { activeTier = activeTier === t.id ? null : t.id;
                  [...tierbar.children].forEach(c => c.classList.toggle('active', c === b && activeTier));
                  render(); };
                tierbar.appendChild(b);
              });
              search.addEventListener('input', render);
              render();
              </script>
            </body>
            </html>
            """;

    private CraftingDump() {}
}
