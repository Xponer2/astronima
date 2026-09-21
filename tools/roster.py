# -*- coding: utf-8 -*-
"""Generate TIERS.md from the roster in code, and add a tier line to every JEI page."""
import os, re
ROOT = r'D:\astronima\astronima'

src = open(os.path.join(ROOT, 'src/main/java/play/xponer/astronima/crafting/Tiers.java'),
           encoding='utf-8').read()

tiers = re.findall(r'^\s+([A-Z_]+)\("([^"]+)", "([^"]+)"\)[,;]', src, re.M)
body = src[src.index('static {'):src.index('    /** Where a thing sits')]
groups = {}
for block in re.finditer(r'place\(Tier\.([A-Z_]+),(.*?)\);', body, re.S):
    name = block.group(1)
    ids = re.findall(r'"([a-z_]+:[a-z_]+)"', block.group(2))
    groups.setdefault(name, []).extend(ids)

lines = ['# The ladder',
         '',
         '> **Generated from `crafting/Tiers.java`.** Do not edit by hand — regenerate with',
         '> `python tools/roster.py`. The roster lives in code so it cannot drift away from the',
         '> recipes, and `TierTest` fails the build if anything is unplaced or if a rung needs',
         '> something from a later one.',
         '',
         '%d rungs. The ordinal is a real gate: **nothing on a rung may need an ingredient from'
         % len(tiers),
         'a rung above it**, and the build refuses it if one does.',
         '',
         '## Why ore comes before survival',
         '',
         'The design document talks in the order a castaway experiences panic: air first, then',
         'rock. The roster was written that way and the guard threw it out on the first run, with',
         'six inversions — and it was right. **A habitat is made of metal.** The hull plate, the',
         'bulkhead door, the gas pipe and the airlock are all downstream of the crusher. You do',
         'not survive and then mine; you mine in a suit and then build somewhere to take it off.',
         '',
         'The chemistry machines split off for the same reason. The retort, the Mond refiner and',
         'the fluidized bed are all *vessels*, and a vessel is plate and rod — so they sit above',
         'the forge rather than beside the crusher, even though what they do is ore processing.',
         '']

for key, title, blurb in tiers:
    ids = groups.get(key, [])
    lines.append('## %s' % title)
    lines.append('')
    lines.append('*%s*' % blurb)
    lines.append('')
    lines.append('%d things.' % len(ids))
    lines.append('')
    for chunk in [ids[i:i + 3] for i in range(0, len(ids), 3)]:
        lines.append('- ' + ' · '.join('`%s`' % i.split(':')[1] for i in chunk))
    lines.append('')

open(os.path.join(ROOT, 'TIERS.md'), 'w', encoding='utf-8').write('\n'.join(lines))
print('wrote TIERS.md with %d rungs' % len(tiers))
