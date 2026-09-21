"""Texture generation for Astronima.

Replaces the earlier scripts, which drew flat rectangles of solid colour and looked
like it. The difference between "programmer art" and "deliberately simple art" is not
talent, it is applying a few rules consistently:

* **One light source.** Everything is lit from the top-left. Highlights go up-left,
  shadows go down-right, always, so separate objects look like they share a world.
* **Ramps, not colours.** Each material is a 5-step ramp from shadow to highlight, and
  shading picks a step. Two arbitrary greys never sit right together; two steps of one
  ramp always do.
* **Outlines that are not black.** A black outline reads as a sticker. A darkened
  version of the material reads as a form turning away from you.
* **Texture through dithering, not noise.** Ordered dithering between two adjacent
  ramp steps gives a surface that reads as metal or rock; random noise gives static.
* **Edge wear.** Real equipment is scuffed where it is handled and at its corners.

Run: python tools/textures.py
"""
import math
import random
import re
import pathlib
import sys
import struct
import zlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/astronima/textures"


# --------------------------------------------------------------------- palettes

def ramp(base, steps=5, spread=0.45):
    """A shadow-to-highlight ramp around a base colour.

    Saturation drops toward the highlight and rises slightly into shadow, which is how
    real surfaces behave and the main reason naive lighten/darken looks like plastic.
    """
    r, g, b = base
    out = []
    for i in range(steps):
        t = (i / (steps - 1) - 0.5) * 2  # -1 shadow .. +1 highlight
        f = 1 + t * spread
        # Pull toward a cool shadow and a warm highlight rather than pure black/white.
        tint = (18, 22, 34) if t < 0 else (255, 250, 235)
        w = abs(t) * 0.25
        out.append(tuple(
            max(0, min(255, round((c * f) * (1 - w) + tc * w)))
            for c, tc in zip((r, g, b), tint)))
    return out


STEEL = ramp((124, 134, 146))
DARK_STEEL = ramp((72, 80, 92))
SUIT_SHELL = ramp((198, 202, 196), spread=0.35)
SUIT_JOINT = ramp((92, 100, 112))
VISOR = ramp((38, 62, 84), spread=0.6)
BRASS = ramp((176, 132, 58))
GREEN = ramp((62, 138, 92))
AMBER = ramp((172, 122, 52))
ROCK = ramp((84, 78, 74))
LIOH = ramp((186, 192, 186))
COPPER = ramp((168, 96, 62))
# The interlock lamp: the one red in the mod that means "held, do not try".
LOCK_LAMP = ramp((172, 58, 48), spread=0.55)
# The molten pool every electrolysis-cell texture shares — one glow, whatever the
# installed electrode is, because it is always the same rock melted.
MOLTEN = ramp((196, 74, 24), spread=0.6)
# The cold-blue glow every cryogenics texture shares — a dewar's frosted wall, a
# cryocooler's cold head, a freeze dryer's frozen gel, all the same family of cold
# nobody else in the mod runs, the way MOLTEN is the one heat every reduction cell shares.
FROST = ramp((150, 196, 216), spread=0.55)
# Real periodic-table lustres for the cell's own cathode products: silicon's dark
# bluish-grey metalloid shine, aluminium's bright silvery-white.
SILICON_PAL = ramp((74, 92, 118), spread=0.4)
ALUMINUM_PAL = ramp((206, 210, 216), spread=0.3)
# Brighter and cooler than aluminum, deliberately: a precious native metal, not a bulk one.
PLATINUM_PAL = ramp((214, 218, 226), spread=0.25)
# Blued gun-metal for the telescope's own tube — darker and cooler than DARK_STEEL, the
# traditional finish on a real optical instrument rather than the SCADA tier's own machine grey.
GUNMETAL = ramp((44, 47, 56), spread=0.5)

BAYER4 = [
    [0, 8, 2, 10],
    [12, 4, 14, 6],
    [3, 11, 1, 9],
    [15, 7, 13, 5],
]


# ------------------------------------------------------------------ raster core

class Img:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.px = [[(0, 0, 0, 0)] * w for _ in range(h)]

    def put(self, x, y, colour):
        if 0 <= x < self.w and 0 <= y < self.h and colour is not None:
            self.px[y][x] = colour if len(colour) == 4 else (*colour, 255)

    def get(self, x, y):
        if 0 <= x < self.w and 0 <= y < self.h:
            return self.px[y][x]
        return (0, 0, 0, 0)

    def rect(self, x, y, w, h, colour):
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                self.put(xx, yy, colour)

    def dither(self, x, y, w, h, dark, light, bias=0.5):
        """Ordered dither between two ramp steps: surface texture without static."""
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                threshold = (BAYER4[yy % 4][xx % 4] + 0.5) / 16
                self.put(xx, yy, light if threshold < bias else dark)

    def panel(self, x, y, w, h, pal, bias=0.45):
        """A lit box: dithered body, top-left highlight, bottom-right shadow, and an
        outline that is the material's own shadow rather than black."""
        self.dither(x, y, w, h, pal[1], pal[2], bias)
        for i in range(w):
            self.put(x + i, y, pal[3])
        for i in range(h):
            self.put(x, y + i, pal[3])
        for i in range(w):
            self.put(x + i, y + h - 1, pal[0])
        for i in range(h):
            self.put(x + w - 1, y + i, pal[0])
        self.put(x, y, pal[4])

    def cylinder(self, x, y, w, h, pal, vertical=True):
        """A shaded cylinder: the band of light sits off-centre toward the light."""
        for i in range(w if vertical else h):
            across = i / max(1, (w if vertical else h) - 1)
            # Lambert-ish falloff with the highlight at 35% across.
            lit = max(0.0, 1 - abs(across - 0.35) * 2.1)
            step = min(4, max(0, int(round(lit * 4))))
            if vertical:
                self.rect(x + i, y, 1, h, pal[step])
            else:
                self.rect(x, y + i, w, 1, pal[step])

    def scuff(self, x, y, w, h, pal, density=7):
        """Wear at corners and along edges, where equipment actually gets knocked."""
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                edge = min(xx - x, yy - y, x + w - 1 - xx, y + h - 1 - yy)
                if edge <= 1 and (xx * 7 + yy * 13) % density == 0:
                    self.put(xx, yy, pal[0] if (xx + yy) % 2 else pal[4])

    def outline_alpha(self, colour):
        """Darkened border around every opaque pixel that touches transparency."""
        edges = []
        for y in range(self.h):
            for x in range(self.w):
                if self.get(x, y)[3] == 0:
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if self.get(x + dx, y + dy)[3] == 0:
                        edges.append((x + dx, y + dy))
        for x, y in edges:
            self.put(x, y, colour)


def encode(img):
    """The PNG bytes for an image, without touching the disk.

    Split out from write so a staleness check can compare what this file *would* draw
    against what is committed, rather than overwriting it and then asking git.
    """
    raw = b"".join(
        b"\x00" + b"".join(struct.pack("BBBB", *img.px[y][x]) for x in range(img.w))
        for y in range(img.h))

    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body))

    return (b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", struct.pack(">IIBBBBB", img.w, img.h, 8, 6, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(raw, 9))
            + chunk(b"IEND", b""))


def write(path, img):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(encode(img))
    return path


def stack_frames(frames):
    """Vertically stacks animation frames into the one PNG Minecraft's own texture animation
    system expects: same width, height = frame height * frame count, read top to bottom."""
    w, h = frames[0].w, frames[0].h
    total = Img(w, h * len(frames))
    for i, frame in enumerate(frames):
        for y in range(h):
            for x in range(w):
                total.put(x, i * h + y, frame.get(x, y))
    return total


def write_mcmeta(path, frametime=4):
    """The animation driving a stacked texture — frametime in game ticks per frame, the same
    mechanism vanilla's own lava and prismarine use. No shader, no renderer code: the atlas
    stitcher does the cycling for free once this file exists next to the PNG."""
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text('{"animation":{"frametime":%d}}' % frametime, encoding="utf-8")
    return path


# ------------------------------------------------------------------- slot icons

def slot_icon(draw):
    img = Img(16, 16)
    draw(img)
    # Slot icons sit behind an item, so they are dimmed to half alpha: legible when
    # empty, invisible the moment something is in the slot.
    for y in range(16):
        for x in range(16):
            r, g, b, a = img.get(x, y)
            img.px[y][x] = (r, g, b, a * 110 // 255)
    return img


def icon_suit(img):
    img.panel(4, 2, 8, 7, SUIT_SHELL)          # helmet
    img.rect(5, 4, 6, 3, VISOR[1])
    img.rect(6, 4, 4, 1, VISOR[3])
    img.panel(3, 9, 10, 5, SUIT_SHELL)         # torso
    img.rect(6, 10, 4, 2, SUIT_JOINT[2])       # chest pack


def icon_tank(img):
    img.cylinder(5, 3, 6, 11, STEEL)
    img.rect(5, 6, 6, 3, GREEN[2])
    img.rect(5, 6, 6, 1, GREEN[3])
    img.rect(6, 1, 4, 2, DARK_STEEL[2])        # neck
    img.rect(7, 0, 2, 1, BRASS[3])             # valve


def icon_cartridge(img):
    img.cylinder(2, 5, 12, 6, LIOH, vertical=False)
    img.rect(2, 5, 2, 6, DARK_STEEL[2])
    img.rect(12, 5, 2, 6, DARK_STEEL[2])
    img.rect(5, 7, 6, 1, COPPER[3])


def icon_implant(img):
    img.panel(4, 4, 8, 8, DARK_STEEL)
    img.rect(6, 6, 4, 4, COPPER[2])
    img.rect(6, 6, 4, 1, COPPER[4])
    for y in (5, 7, 9):
        img.rect(1, y, 3, 1, STEEL[2])
        img.rect(12, y, 3, 1, STEEL[2])


# --------------------------------------------------------------- entity: the suit

def suit_texture(damaged):
    """Player-skin layout, 64x64. Regions are the vanilla ones so the suit lines up."""
    img = Img(64, 64)

    def limb(x, y, w, h, d, pal):
        """Unwraps a box: caps on top, then right/front/left/back side by side.

        Each face gets its own light level, which is the single biggest reason this
        reads as a solid object rather than a decal — a cube lit evenly on all four
        sides looks flat no matter how detailed the pixels are."""
        img.dither(x + d, y, w * 2, d, pal[3], pal[4], 0.5)         # top and bottom
        faces = [(0, d, pal[1]), (d, w, pal[3]), (d + w, d, pal[2]), (d + w + d, w, pal[1])]
        for off, fw, tone in faces:
            img.dither(x + off, y + d, fw, h, tone, pal[min(4, pal.index(tone) + 1)], 0.42)

    # Head: 8x8x8 at (0,0). Visor across the front face only.
    limb(0, 0, 8, 8, 8, SUIT_SHELL)
    img.rect(8, 10, 8, 5, VISOR[1])
    img.dither(8, 10, 8, 4, VISOR[1], VISOR[2], 0.35)
    img.rect(9, 11, 6, 1, VISOR[4])                                 # reflection
    img.rect(8, 14, 8, 1, SUIT_JOINT[1])                            # visor seal
    img.rect(2, 11, 3, 2, SUIT_JOINT[2])                            # side vents
    img.rect(19, 11, 3, 2, SUIT_JOINT[2])

    # Body: 8x12x4 at (16,16).
    limb(16, 16, 8, 12, 4, SUIT_SHELL)
    img.panel(21, 22, 6, 5, SUIT_JOINT)                             # chest control pack
    img.rect(22, 23, 2, 1, GREEN[3])
    img.rect(25, 23, 1, 1, AMBER[3])
    img.rect(16, 29, 24, 1, SUIT_JOINT[1])                          # waist seal ring
    img.rect(16, 20, 24, 1, SUIT_JOINT[2])                          # chest seam

    # Arms: 4x12x4 at (40,16); gloves are a separate material at the cuff.
    limb(40, 16, 4, 12, 4, SUIT_SHELL)
    img.rect(40, 26, 16, 1, SUIT_JOINT[1])
    img.dither(40, 27, 16, 5, SUIT_JOINT[1], SUIT_JOINT[2], 0.5)

    # Legs: 4x12x4 at (0,16); boots likewise.
    limb(0, 16, 4, 12, 4, SUIT_SHELL)
    img.rect(0, 27, 16, 1, SUIT_JOINT[1])
    img.dither(0, 28, 16, 4, SUIT_JOINT[1], SUIT_JOINT[2], 0.5)

    if damaged:
        # Improvised repair tape and scorching, placed on panels rather than at random,
        # so it reads as damage to a made object instead of dirt.
        for (x, y, w, h) in [(22, 17, 5, 2), (30, 23, 4, 3), (44, 18, 3, 3), (5, 21, 3, 2)]:
            img.dither(x, y, w, h, BRASS[0], BRASS[1], 0.5)
            img.rect(x, y, w, 1, BRASS[2])
        for (x, y, w, h) in [(17, 24, 3, 4), (2, 22, 2, 3), (25, 26, 3, 2), (10, 12, 3, 1)]:
            img.dither(x, y, w, h, (34, 26, 22), (58, 44, 36), 0.55)
    else:
        img.scuff(16, 16, 24, 16, SUIT_SHELL, 11)
    return img


# --------------------------------------------------------- entity: tank, cartridge

def tank_texture(full):
    """32x32. Bottle 6x10x4 at (0,0); regulator 4x2x2 at (0,14)."""
    img = Img(32, 32)
    band = GREEN if full else AMBER

    img.cylinder(0, 4, 20, 10, STEEL)          # side strip, lit as a cylinder
    img.rect(0, 7, 20, 3, band[2])
    img.rect(0, 7, 20, 1, band[3])
    img.rect(0, 9, 20, 1, band[0])
    img.dither(4, 0, 12, 4, DARK_STEEL[1], DARK_STEEL[2], 0.5)     # caps
    img.rect(4, 0, 12, 1, DARK_STEEL[3])
    img.scuff(0, 4, 20, 10, STEEL, 9)

    img.dither(2, 14, 8, 2, DARK_STEEL[2], DARK_STEEL[3], 0.5)     # regulator caps
    img.cylinder(0, 16, 12, 2, DARK_STEEL, vertical=False)
    img.rect(2, 16, 2, 2, BRASS[3])
    return img


def cartridge_texture():
    """16x16. Canister 3x5x2 at (0,0)."""
    img = Img(16, 16)
    img.cylinder(0, 2, 10, 5, LIOH, vertical=False)
    img.rect(0, 3, 10, 1, COPPER[3])
    img.rect(0, 5, 10, 1, LIOH[0])
    img.dither(2, 0, 6, 2, DARK_STEEL[2], DARK_STEEL[3], 0.5)
    return img


# ---------------------------------------------------- entity: the valve handwheel

def wheel_texture():
    """Steel for the handwheel's model parts.

    The wheel is baked geometry (spokes, rim, hub) so the texture's job is only to be
    convincingly the same steel as the rest of the plumbing wherever a UV lands —
    near-uniform, brushed, with the ramp's own tone variation and no features that
    would visibly smear across a part.
    """
    img = Img(32, 32)
    img.dither(0, 0, 32, 32, STEEL[1], STEEL[2], 0.45)
    for y in range(0, 32, 3):               # brushing lines, faint
        img.rect(0, y, 32, 1, STEEL[2])
    for y in range(0, 32, 8):               # a catch-light and its shadow line
        img.rect(0, y, 32, 1, STEEL[3])
        img.rect(0, y + 4, 32, 1, STEEL[0])
    return img


# ------------------------------------------------------- entity: the telescope's moving parts

def telescope_tube_texture():
    """Shared entity texture for the telescope's yoke and optical tube assembly — the parts
    split out of the static block model into their own {@code ModelPart}s so the tube can
    actually turn (design/astra-telescope.md §6, direct request: "надо сделать чтобы труба
    крутилась" — a block-model JSON can only ever draw one fixed pose).

    Same materials as the plinth it sits on (`tex_block_telescope_brass`/`_barrel`), but
    drawn fresh at model-part scale rather than reusing those block textures directly: a
    block texture is shaded for one flat, tileable 16x16 face, and stamping it across a
    moving part's own small, irregular faces would sample its 1px edge highlight at the
    wrong scale and show up as a stray line — the exact "same door" a dedicated,
    near-uniform entity texture (this mod's own standing convention, `wheel_texture`) is
    already how {@code PlumbingModels} avoids.

    <p>Three bands, one per material, generous enough that every box's own UV unwrap stays
    inside its band regardless of exactly where a part's {@code texOffs} lands — the same
    "near-uniform, forgiving" approach {@code wheel_texture} already relies on rather than a
    hand-fitted atlas.
    """
    img = Img(64, 64)
    img.dither(0, 0, 64, 32, BRASS[1], BRASS[2], 0.42)
    img.scuff(0, 0, 64, 32, BRASS)
    img.cylinder(0, 32, 64, 24, GUNMETAL, vertical=True)
    img.scuff(0, 32, 64, 24, GUNMETAL)
    img.rect(0, 56, 64, 8, VISOR[0])
    img.dither(0, 56, 64, 8, VISOR[0], VISOR[1], 0.7)
    return img


# ------------------------------------------------------- entity: the retort's own glow

RETORT_GLOW_SIZE = 16


def tex_retort_glow():
    """A soft, turbulent glow blob for the vessel's crossed-quad mesh — built for additive
    rendering (`RenderTypes.energySwirl`), not alpha-blended.

    Under `BlendFunction.ADDITIVE` (source factor `ONE`) alpha never scales how much light a
    fragment adds to the framebuffer — only whether the pipeline's `ALPHA_CUTOUT` discards it
    outright. So the falloff has to live in the RGB brightness itself: near-black at the edge
    (contributes nothing when added), bright toward the centre. R, G and B carry the same value
    alpha does here, so the shape fades to true black — not merely to transparent — at its edge,
    which is what makes three overdrawn copies (`PlumbingIndicatorRenderers`) bloom toward white
    in the middle instead of just averaging into a bigger flat disc.

    Near-white at its peak rather than tinted, same reasoning as the incandescence particle
    sprite: the renderer multiplies this by the real BlackBody colour via the vertex tint, so
    baking a colour in here would double the physics and let the two drift (rule 46). Two
    octaves of wrapping noise warp the radius so the silhouette reads as something molten rather
    than a clean disc.

    Static rather than a `.mcmeta` animation: that mechanism only ticks textures stitched into
    an atlas (block/item/particle), and this is bound directly for the BER the same way
    STEEL_TEXTURE and GAUGE_TEXTURE already are — a standalone texture never gets ticked, so a
    stacked-frame version here would just sit on its first frame forever. The "alive" read comes
    honestly from the BER's own rotation, UV scroll and GlowPulse instead.
    """
    size = RETORT_GLOW_SIZE
    img = Img(size, size)
    coarse = wrap_noise(size, size, 3, 701)
    fine = wrap_noise(size, size, 7, 714)
    for y in range(size):
        for x in range(size):
            dx = (x + 0.5 - size / 2) / (size / 2)
            dy = (y + 0.5 - size / 2) / (size / 2)
            d = math.hypot(dx, dy)
            turbulence = coarse[y][x] * 0.6 + fine[y][x] * 0.4
            d *= 0.7 + 0.55 * turbulence
            if d >= 1.0:
                continue
            v = min(1.0, (1.0 - d) ** 1.35 * 1.25)
            c = round(v * 255)
            img.put(x, y, (c, c, c, c))
    return img


# ------------------------------------------------------------- seamless surfaces

def wrap_noise(w, h, cells, seed):
    """Value noise on a lattice that wraps, so the result tiles with itself.

    Block textures repeat across a wall, and any noise that does not wrap shows a
    visible grid the moment you place two blocks side by side. Interpolating a lattice
    whose indices wrap modulo the cell count removes the seam by construction rather
    than by blurring the edges and hoping.
    """
    def lattice(ix, iy):
        n = (ix % cells) * 374761393 + (iy % cells) * 668265263 + seed * 1442695040888963407
        n = (n ^ (n >> 13)) * 1274126177
        return ((n ^ (n >> 16)) & 0xFFFF) / 0xFFFF

    def smooth(t):
        return t * t * (3 - 2 * t)

    grid = []
    for y in range(h):
        row = []
        fy = y / h * cells
        iy, ty = int(fy), smooth(fy % 1)
        for x in range(w):
            fx = x / w * cells
            ix, tx = int(fx), smooth(fx % 1)
            a = lattice(ix, iy) * (1 - tx) + lattice(ix + 1, iy) * tx
            b = lattice(ix, iy + 1) * (1 - tx) + lattice(ix + 1, iy + 1) * tx
            row.append(a * (1 - ty) + b * ty)
        grid.append(row)
    return grid


def stone(img, pal, seed, octaves=(4, 8), contrast=1.0):
    """A rock face: two octaves of wrapping noise mapped onto the material ramp."""
    coarse = wrap_noise(img.w, img.h, octaves[0], seed)
    fine = wrap_noise(img.w, img.h, octaves[1], seed + 7)
    for y in range(img.h):
        for x in range(img.w):
            v = coarse[y][x] * 0.68 + fine[y][x] * 0.32
            v = min(1.0, max(0.0, (v - 0.5) * contrast + 0.5))
            img.put(x, y, pal[min(len(pal) - 1, int(v * len(pal)))])


def inclusions(img, pal, seed, density=0.06, cluster=True):
    """Mineral grains in a rock face, at a coverage that is actually guaranteed.

    The first version gated on a *product* of two noise fields exceeding a threshold.
    That product is heavily biased toward low values, so whether any pixel fired at
    all came down to the seed — and for hematite, none did: the ore texture came out
    byte-identical to plain rock. Density has to mean coverage, so this ranks every
    pixel and takes the top fraction. The result is the same clustered look and it
    cannot silently produce nothing.

    Grains are also drawn brighter than the host rock, not merely a different hue.
    Hematite is close to carbonaceous rock in brightness, and in the dark of a cave
    hue is the first thing to go — an ore you cannot pick out is not an ore.
    """
    field = wrap_noise(img.w, img.h, 3, seed + 31)
    detail = wrap_noise(img.w, img.h, 9, seed + 57)

    scored = []
    for y in range(img.h):
        for x in range(img.w):
            weight = 0.35 + 0.65 * field[y][x] if cluster else 1.0
            scored.append((detail[y][x] * weight, x, y))
    scored.sort(reverse=True)

    count = max(1, int(len(scored) * density))
    for rank, (score, x, y) in enumerate(scored[:count]):
        # The strongest third of the grains catch the light; the rest are body.
        lit = rank < count // 3
        img.put(x, y, pal[4] if lit else pal[3])
        if lit:
            img.put(x + 1, y + 1, pal[1])   # a shadow pixel makes the grain sit proud


def rivets(img, pal, spacing=7, offset=2):
    for y in range(offset, img.h, spacing):
        for x in range(offset, img.w, spacing):
            img.put(x, y, pal[4])
            img.put(x + 1, y + 1, pal[0])


def grille(img, x, y, w, h, pal, step=3):
    img.rect(x, y, w, h, pal[0])
    for i in range(x + 1, x + w - 1, step):
        img.rect(i, y + 1, 1, h - 2, pal[2])
        img.rect(i + 1, y + 1, 1, h - 2, pal[1])


def screen(img, x, y, w, h, glow):
    """A lit readout: dark glass, a bright scanline, and a soft top reflection."""
    img.rect(x, y, w, h, (14, 20, 26))
    img.rect(x + 1, y + 1, w - 2, h - 2, glow[1])
    img.rect(x + 1, y + 1, w - 2, 1, glow[3])
    for i in range(x + 1, x + w - 1, 2):
        img.put(i, y + h - 2, glow[4])


# ------------------------------------------------------------------ block faces

def tex_asteroid_rock():
    img = Img(16, 16)
    stone(img, ROCK, 11)
    inclusions(img, ramp((108, 100, 92)), 3, 0.05)
    return img


def tex_regolith():
    img = Img(16, 16)
    stone(img, ramp((104, 96, 88), spread=0.5), 23, octaves=(5, 11), contrast=1.15)
    # A scatter of coarser grains, so fine dust still has something to catch light.
    inclusions(img, ramp((132, 122, 110)), 29, 0.05, cluster=False)
    return img


def tex_hull_plate():
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, STEEL[2], STEEL[3], 0.28)
    img.rect(0, 0, 16, 1, STEEL[4])
    img.rect(0, 15, 16, 1, STEEL[0])
    img.rect(0, 7, 16, 1, DARK_STEEL[1])   # panel seam
    img.rect(0, 8, 16, 1, STEEL[3])
    rivets(img, STEEL)
    return img


def tex_painted_hull_plate():
    # The same panelled plate as tex_hull_plate, refinished white - real TiO2 paint changes
    # what a surface does with sunlight, not its construction (design/albedo-paint.md §3), so
    # the seam and rivets stay, only the metal's own colour is replaced.
    WHITE = ramp((232, 232, 226), spread=0.22)
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, WHITE[2], WHITE[3], 0.24)
    img.rect(0, 0, 16, 1, WHITE[4])
    img.rect(0, 15, 16, 1, WHITE[0])
    img.rect(0, 7, 16, 1, DARK_STEEL[1])   # panel seam
    img.rect(0, 8, 16, 1, WHITE[3])
    rivets(img, WHITE)
    return img


def tex_water_ice():
    img = Img(16, 16)
    pal = ramp((132, 176, 208), spread=0.4)
    stone(img, pal, 41, octaves=(3, 7), contrast=0.8)
    # Fracture planes: ice breaks in flat sheets, not lumps.
    for (x0, y0, dx, dy, n) in [(2, 1, 1, 1, 12), (11, 3, -1, 1, 9), (5, 10, 1, -1, 6)]:
        for i in range(n):
            img.put((x0 + dx * i) % 16, (y0 + dy * i) % 16, pal[4])
    return img


def tex_hematite_ore():
    img = Img(16, 16)
    stone(img, ROCK, 11)
    # Metallic red, deliberately lighter than the host so it reads in dim light.
    inclusions(img, ramp((178, 92, 74), spread=0.55), 13, 0.16)
    return img


def tex_chlorate_ore():
    img = Img(16, 16)
    stone(img, ROCK, 11)
    inclusions(img, ramp((222, 212, 150), spread=0.5), 19, 0.14)
    return img


def tex_halite_ore():
    # Rock salt: near-white, faintly translucent crystal veins, denser and brighter than
    # chlorate's own pale-yellow crystal so the two read apart at a glance.
    img = Img(16, 16)
    stone(img, ROCK, 11)
    inclusions(img, ramp((236, 236, 232), spread=0.35), 271, 0.19)
    return img


def tex_fluorite_ore():
    # Real fluorite's own iconic colour: violet-purple crystal veins, deliberately distinct from
    # halite's near-white and chlorate's pale yellow so all three read apart at a glance.
    img = Img(16, 16)
    stone(img, ROCK, 11)
    inclusions(img, ramp((132, 88, 176), spread=0.4), 293, 0.17)
    return img


def tex_mold():
    """Never actually seen: MoldBlock is RenderShape.INVISIBLE and MoldBlockEntityRenderer draws
    its real, per-position branching shape live (sim/MoldBranching, design/mold-growth.md §3c).
    This backs the placeholder trivial-cube model datagen still has to point at something real -
    the same reason GAS_POCKET_CORE, just below, has a texture nothing ever actually renders.
    """
    img = Img(16, 16)
    field = wrap_noise(16, 16, 4, 61)
    pal = ramp((78, 96, 58))
    for y in range(16):
        for x in range(16):
            v = field[y][x]
            if v > 0.46:
                img.put(x, y, pal[min(4, int((v - 0.46) * 9))])
    return img


def tex_gas_pocket_core():
    img = Img(16, 16)
    stone(img, ROCK, 11)
    # A vug: dark void with a rim of crystals around the opening.
    pal = ramp((92, 132, 118))
    for y in range(4, 12):
        for x in range(4, 12):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 2.6:
                img.put(x, y, (16, 22, 24))
            elif d < 3.6:
                img.put(x, y, pal[4] if (x + y) % 3 else pal[2])
    return img




def machine_housing():
    """The bare housing every device shares: bezel, and a body that is not a checker."""
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, DARK_STEEL[1], DARK_STEEL[2], 0.3)
    img.rect(0, 0, 16, 1, DARK_STEEL[3])
    img.rect(0, 15, 16, 1, DARK_STEEL[0])
    img.rect(0, 0, 1, 16, DARK_STEEL[3])
    img.rect(15, 0, 1, 16, DARK_STEEL[0])
    return img


def machine_face(detail):
    """Shared machine housing so every device in the mod reads as the same kit."""
    img = machine_housing()
    detail(img)
    return img


def machine_top():
    """Looking down on a machine: a vented deck plate with lifting points.

    A cube wearing one texture on all six faces looks like a sticker box — the top
    reading as another front is exactly what gives that away. A machine seen from
    above should show the things that are only on top: vents that exhaust upward, and
    the corners you would actually grab to move it.
    """
    img = machine_housing()
    grille(img, 3, 3, 10, 10, STEEL, step=3)
    img.rect(3, 3, 10, 1, STEEL[4])
    for (x, y) in [(1, 1), (13, 1), (1, 13), (13, 13)]:
        img.rect(x, y, 2, 2, DARK_STEEL[3])     # lifting lugs
        img.put(x, y, STEEL[4])
        img.put(x + 1, y + 1, DARK_STEEL[0])
    return img


def machine_bottom():
    """The underside: a plain plate on feet. Nothing works down here, and that is
    information too — you can tell at a glance which way up a machine sits."""
    img = machine_housing()
    img.rect(2, 2, 12, 12, DARK_STEEL[1])
    img.dither(3, 3, 10, 10, DARK_STEEL[0], DARK_STEEL[1], 0.35)
    for (x, y) in [(2, 2), (12, 2), (2, 12), (12, 12)]:
        img.rect(x, y, 2, 2, DARK_STEEL[2])     # feet
        img.put(x, y, DARK_STEEL[3])
    return img


def tex_candle_top():
    """The igniter cap: a pull-ring on a knurled collar, so lighting it has a place."""
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, DARK_STEEL[1], DARK_STEEL[2], 0.3)
    for r, pal in ((7, STEEL), (5, DARK_STEEL)):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if r - 1 <= d <= r:
                    img.put(x, y, pal[3] if (x + y) % 2 else pal[1])
    img.rect(6, 6, 4, 4, BRASS[2])
    img.rect(6, 6, 4, 1, BRASS[4])
    img.rect(7, 7, 2, 2, BRASS[0])              # the pull ring itself
    return img


def tex_candle_bottom():
    """The underside: a recessed base with the ring it actually stands on.

    Lit like everything else — the ring catches light on its upper-left arc and falls
    into shadow on the lower-right, which is what stops an underside reading as a flat
    disc pasted onto the block.
    """
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, DARK_STEEL[0], DARK_STEEL[1], 0.3)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = math.hypot(dx, dy)
            if 5.5 <= d <= 6.8:
                # Upper-left of the ring faces the light, lower-right turns away.
                facing = (-dx - dy) / (d * 1.42)
                img.put(x, y, STEEL[min(4, max(0, int(round((facing + 1) * 2))))])
            elif d < 5.5:
                # Recessed pan, darkest at the centre where least light reaches.
                img.put(x, y, DARK_STEEL[0] if d < 3 else DARK_STEEL[1])
    return img


def tex_scrubber():
    def detail(img):
        grille(img, 2, 2, 12, 8, STEEL)
        img.panel(2, 11, 12, 3, STEEL)
        img.rect(3, 12, 6, 1, GREEN[3])     # charge gauge
    return machine_face(detail)


def tex_dehumidifier():
    def detail(img):
        grille(img, 2, 2, 12, 6, STEEL, step=2)
        # Condenser coil: the part that actually does the work.
        for i in range(3, 13):
            img.put(i, 10 + (i % 2), COPPER[3])
            img.put(i, 11 + (i % 2), COPPER[1])
        img.rect(6, 13, 4, 1, ramp((110, 150, 190))[2])
    return machine_face(detail)


def tex_alarm():
    def detail(img):
        img.panel(2, 2, 12, 7, STEEL)
        # Klaxon horn, drawn as a trapezoid of ramp steps.
        for i in range(5):
            img.rect(4 + i, 4 - min(i, 2) // 1, 1, 4 + min(i, 2), DARK_STEEL[3 - i % 2])
        img.rect(10, 3, 3, 6, AMBER[2])
        img.rect(10, 3, 3, 1, AMBER[4])
        grille(img, 2, 10, 12, 4, DARK_STEEL, step=2)
    return machine_face(detail)


def tex_pre_breathe_station():
    def detail(img):
        img.panel(2, 2, 12, 6, STEEL)
        screen(img, 3, 3, 6, 4, GREEN)
        img.rect(10, 3, 3, 4, AMBER[2])
        # Hose coil hanging below.
        for i, x in enumerate(range(3, 13)):
            img.put(x, 10 + (i % 3 == 0), DARK_STEEL[3])
            img.put(x, 11 + (i % 3 == 0), DARK_STEEL[1])
        img.rect(11, 12, 3, 2, STEEL[2])
    return machine_face(detail)


def tex_oxygen_candle():
    """The canister wall. Full width, because the block is a cube: leaving bare
    columns at the edges is what made it read as a striped box rather than a can."""
    img = Img(16, 16)
    img.cylinder(0, 0, 16, 16, STEEL)
    # Rolled ribs top and bottom, which is how thin-wall canisters are stiffened.
    for y in (1, 2, 13, 14):
        img.rect(0, y, 16, 1, DARK_STEEL[2 if y in (1, 13) else 1])
    # One service band, green for oxygen, sitting above the middle.
    img.rect(0, 5, 16, 3, GREEN[2])
    img.rect(0, 5, 16, 1, GREEN[4])
    img.rect(0, 7, 16, 1, GREEN[0])
    # A label patch, so the wrap has a front rather than being endlessly repeating.
    img.panel(4, 9, 8, 3, LIOH)
    img.rect(5, 10, 6, 1, DARK_STEEL[1])
    img.scuff(0, 0, 16, 16, STEEL, 11)
    return img


def tex_bulkhead_door(top, locked=False):
    """The pressure door, with the interlock latch either stowed or thrown.

    The locked variant is a *texture* rather than new geometry on purpose: the state has
    to be visible in world (rule 9) and a door that changed shape would be new surfaces to
    get wrong at half-pixel resolution (rule 15). Same model, different plate.

    Thrown, the bolt shoots out of its plate and across the frame — the one gesture that
    reads as "this will not open" from across a room without any text — and a warning lamp
    lights on both halves, so the state is legible even when a console or a crate hides the
    bottom of the door.
    """
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, STEEL[1], STEEL[2], 0.5)
    img.rect(0, 0, 1, 16, STEEL[3])
    img.rect(15, 0, 1, 16, STEEL[0])
    if top:
        # Viewport, so you can tell which half is which at a glance.
        img.panel(4, 3, 8, 7, DARK_STEEL)
        img.rect(5, 4, 6, 5, VISOR[1] if not locked else LOCK_LAMP[0])
        img.rect(5, 4, 6, 1, VISOR[3] if not locked else LOCK_LAMP[2])
        if locked:
            # The interlock lamp, in the viewport where an operator already looks.
            img.rect(7, 5, 2, 3, LOCK_LAMP[3])
            img.rect(7, 5, 2, 1, LOCK_LAMP[4])
        img.rect(0, 0, 16, 1, STEEL[4])
        img.rect(2, 12, 12, 1, DARK_STEEL[1])
    else:
        img.rect(2, 3, 12, 1, DARK_STEEL[1])
        img.panel(4, 6, 8, 5, DARK_STEEL)    # latch plate
        if locked:
            # Bolt shot out of the plate and home into the frame.
            img.rect(4, 8, 11, 2, BRASS[2])
            img.rect(4, 8, 11, 1, BRASS[4])
            img.rect(13, 7, 2, 4, BRASS[1])  # keeper, where it lands
            img.rect(5, 11, 2, 2, LOCK_LAMP[3])
            img.put(5, 11, LOCK_LAMP[4])
        else:
            img.rect(6, 8, 4, 1, BRASS[3])
        img.rect(0, 15, 16, 1, STEEL[0])
    for y in (1, 14):
        img.put(2, y, STEEL[4])
        img.put(13, y, STEEL[4])
    return img


def tex_glow_stick():
    """The 2x2x8 model samples across the sheet, so the whole thing is stick."""
    img = Img(16, 16)
    pal = ramp((122, 208, 150), spread=0.5)
    img.dither(0, 0, 16, 16, pal[2], pal[3], 0.5)
    for y in range(0, 16, 4):
        img.rect(0, y, 16, 1, pal[4])
    img.rect(0, 0, 16, 1, pal[1])
    img.rect(0, 15, 16, 1, pal[0])
    return img


def tex_unlit_torch():
    """Vanilla's torch model samples the column x7-8, y6-15 only."""
    img = Img(16, 16)
    handle = ramp((96, 88, 78))
    for y in range(6, 16):
        img.put(7, y, handle[3 if y % 3 else 2])
        img.put(8, y, handle[1 if y % 3 else 2])
    # A spent, blackened head rather than a hole where the flame used to be.
    img.rect(7, 6, 2, 2, (46, 40, 38))
    img.put(7, 6, (68, 60, 56))
    return img


# ---------------------------------------------------------- painterly GUI art

# Everything above draws blocky, hard-edged pixel art on purpose (the module's own
# docstring). A GUI backdrop is a different asset class - the mod's own title logo
# (textures/gui/title/logo.png, 2026x289, blitted whole by TitleLogoRenderer) is already
# proof that a smoothly shaded, high-resolution baked image looks right blitted into a
# screen at native size. These helpers paint that way: soft alpha-composited glows and
# gradients rather than dithered ramps, for panels that are meant to be looked at rather
# than picked up.


def _blend(img, x, y, rgb, alpha):
    """Porter-Duff 'over': paints rgb at alpha on top of whatever is already there,
    rather than overwriting it - so overlapping glows accumulate instead of clobbering."""
    if alpha <= 0 or not (0 <= x < img.w and 0 <= y < img.h):
        return
    alpha = min(1.0, alpha)
    base = img.get(x, y)
    ba = (base[3] / 255) if len(base) == 4 else 1.0
    out_a = alpha + ba * (1 - alpha)
    if out_a <= 0:
        return
    out = tuple(
        round((c * alpha + bc * ba * (1 - alpha)) / out_a)
        for c, bc in zip(rgb, base[:3])
    )
    img.put(x, y, out + (round(out_a * 255),))


def _vgradient(img, top, bottom, y0=0, y1=None):
    """A smooth top-to-bottom blend, one flat colour per row (per-pixel would be identical
    within a row, so this is the cheap and exact way to do it)."""
    y1 = img.h if y1 is None else y1
    span = max(1, y1 - y0 - 1)
    for y in range(y0, y1):
        t = (y - y0) / span
        col = tuple(round(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
        img.rect(0, y, img.w, 1, col + (255,))


def _radial_glow(img, cx, cy, radius, rgb, peak_alpha, exponent=2.0):
    """A soft blob: alpha falls off from peak_alpha at the centre to 0 at radius, curved
    by exponent so it reads as a glow rather than a flat disc with a hard edge."""
    x0, x1 = int(max(0, cx - radius)), int(min(img.w, cx + radius + 1))
    y0, y1 = int(max(0, cy - radius)), int(min(img.h, cy + radius + 1))
    for y in range(y0, y1):
        for x in range(x0, x1):
            d = math.hypot(x - cx, y - cy)
            if d > radius:
                continue
            t = 1 - d / radius
            _blend(img, x, y, rgb, (t ** exponent) * peak_alpha)


def _band_glow(img, x0, y0, x1, y1, half_width, rgb, peak_alpha, exponent=1.6):
    """A soft straight glow along the infinite line through (x0,y0)-(x1,y1) - the galactic
    band's own diagonal sweep, the same shape astra-research.md §6.1 describes for the real
    sky chart, painted here at panel scale rather than projected from the world."""
    length = math.hypot(x1 - x0, y1 - y0)
    ux, uy = (x1 - x0) / length, (y1 - y0) / length
    for y in range(img.h):
        for x in range(img.w):
            perp = abs((x - x0) * -uy + (y - y0) * ux)
            if perp > half_width:
                continue
            t = 1 - perp / half_width
            _blend(img, x, y, rgb, (t ** exponent) * peak_alpha)


def _starfield(img, seed, count, rect, bright_fraction=0.06):
    """Scattered stars at varied brightness - most a single dim-to-mid pixel, a handful
    bright enough to earn a small glow of their own. Deterministic per seed, so the baked
    art is reproducible and diffable rather than different on every regeneration."""
    rng = random.Random(seed)
    x0, y0, x1, y1 = rect
    for _ in range(count):
        x, y = rng.randint(x0, x1), rng.randint(y0, y1)
        if rng.random() < bright_fraction:
            warm = rng.random() < 0.5
            col = (255, 244, 214) if warm else (214, 230, 255)
            _radial_glow(img, x, y, rng.uniform(2.6, 3.6), col, 0.5, exponent=2.2)
            img.put(x, y, col + (255,))
        else:
            v = rng.randint(110, 235)
            img.put(x, y, (v, v, min(255, v + 14), 255))


def _vignette(img, strength):
    """Darkens toward the corners so the eye settles on the centre rather than the frame."""
    cx, cy = img.w / 2, img.h / 2
    reach = math.hypot(cx, cy)
    for y in range(img.h):
        for x in range(img.w):
            t = math.hypot(x - cx, y - cy) / reach
            _blend(img, x, y, (0, 0, 0), max(0.0, t - 0.35) * strength)


def _gilt_frame(img, gold, dark, chamfer=5):
    """A gold hairline inset from a dark outer edge, with chipped (chamfered) corners -
    the same corner language celestial_atlas's own icon trim uses, at panel scale."""
    w, h = img.w, img.h
    img.rect(0, 0, w, 2, dark)
    img.rect(0, h - 2, w, 2, dark)
    img.rect(0, 0, 2, h, dark)
    img.rect(w - 2, 0, 2, h, dark)
    inset = 4
    for x in range(inset, w - inset):
        img.put(x, inset, gold)
        img.put(x, h - inset - 1, gold)
    for y in range(inset, h - inset):
        img.put(inset, y, gold)
        img.put(w - inset - 1, y, gold)
    for cx, cy, sx, sy in ((0, 0, 1, 1), (w, 0, -1, 1), (0, h, 1, -1), (w, h, -1, -1)):
        for i in range(chamfer):
            img.put(cx + sx * i, cy + sy * (chamfer - i), gold)


def build_atlas_panel(width, height):
    """textures/gui/atlas/panel.png - client/screen/AtlasScreen's whole backdrop, baked as
    one image and blitted at native size (TitleLogoRenderer's own technique) rather than
    assembled from filled rectangles. design/astra-research.md §2's argument in paint: the
    research tier's interface is meant to *be* the sky, so the atlas screen's own backdrop
    already looks like a night sky with a nebula in it, before a single node exists on it.
    """
    img = Img(width, height)
    _vgradient(img, (7, 6, 15), (24, 15, 36))
    _band_glow(img, -width * 0.15, height * 1.15, width * 1.1, -height * 0.1,
               width * 0.16, (128, 96, 150), 0.09)
    _radial_glow(img, width * 0.74, height * 0.28, width * 0.30, (196, 118, 68), 0.16, 1.6)
    _radial_glow(img, width * 0.20, height * 0.72, width * 0.24, (66, 128, 150), 0.14, 1.6)
    _radial_glow(img, width * 0.52, height * 0.52, width * 0.42, (58, 40, 88), 0.09, 2.0)
    _starfield(img, 20260820, int(width * height / 480), (5, 5, width - 6, height - 6))
    _vignette(img, 0.55)
    # chamfer scaled with the panel rather than left at the old fixed 5px - a hairline sized
    # for a 340-wide panel reads as thin and accidental on a panel twice that size.
    _gilt_frame(img, gold=(196, 162, 74, 255), dark=(10, 8, 14, 255), chamfer=round(5 * width / 340))
    return img


ICON_SIZE = 32

# design/astra-atlas-redesign-v2.md §3: the four real shapes an object's own Kind actually
# is, baked instead of assembled from a generic SDFRectTexture rounded rectangle - the
# rejected build's own root cause, named in that document's §3. Every shape is painted
# pure white; colour is applied at runtime by SpriteTexture's own tint (the object's real
# wavelength colour, WavelengthColor.rgb ported through _wavelength_rgb elsewhere in this
# file), because two objects of the same Kind can have different real colours and a colour
# baked into the PNG could not follow that.


def _ring_glow(img, cx, cy, inner_radius, outer_radius, rgb, peak_alpha, edge=1.4):
    """A soft annulus: full alpha between the two radii, falling off over `edge` pixels
    at both the inner and outer boundary - the planetary nebula's own real shape (a shell
    seen face-on), and the shared basis every kind's outline is built from (§3.1)."""
    x0, x1 = int(max(0, cx - outer_radius - edge)), int(min(img.w, cx + outer_radius + edge + 1))
    y0, y1 = int(max(0, cy - outer_radius - edge)), int(min(img.h, cy + outer_radius + edge + 1))
    for y in range(y0, y1):
        for x in range(x0, x1):
            d = math.hypot(x - cx, y - cy)
            if d < inner_radius - edge or d > outer_radius + edge:
                continue
            if d < inner_radius:
                t = 1 - (inner_radius - d) / edge
            elif d > outer_radius:
                t = 1 - (d - outer_radius) / edge
            else:
                t = 1.0
            _blend(img, x, y, rgb, max(0.0, t) * peak_alpha)


def _ellipse_glow(img, cx, cy, rx, ry, angle_rad, rgb, peak_alpha, exponent=1.8):
    """A soft glow stretched into an ellipse and canted by `angle_rad` - a disc galaxy seen
    from an oblique angle, never face-on (real galaxies at a real inclination), with a
    brighter core the same way `_radial_glow` shapes its own falloff."""
    cos_a, sin_a = math.cos(angle_rad), math.sin(angle_rad)
    reach = max(rx, ry) + 2
    x0, x1 = int(max(0, cx - reach)), int(min(img.w, cx + reach + 1))
    y0, y1 = int(max(0, cy - reach)), int(min(img.h, cy + reach + 1))
    for y in range(y0, y1):
        for x in range(x0, x1):
            dx, dy = x - cx, y - cy
            # Rotate into the ellipse's own frame, then normalise each axis separately -
            # the standard "is this point inside a rotated ellipse" test.
            u = (dx * cos_a + dy * sin_a) / rx
            v = (-dx * sin_a + dy * cos_a) / ry
            d = math.hypot(u, v)
            if d > 1.0:
                continue
            _blend(img, x, y, rgb, ((1 - d) ** exponent) * peak_alpha)


def _bar_glow(img, cx, cy, half_length, half_height, rgb, peak_alpha):
    """A soft horizontal bar: full alpha at the centre, tapering linearly to 0 at both the
    ends and the top/bottom edges. The galaxy icon's own bright bar through its core - the
    one asymmetric feature that actually survives the 32px-bake -> 16px-render downsample
    (see build_atlas_icon_galaxy's own comment: a full two-arm spiral was tried first and
    measured not to)."""
    x0, x1 = int(max(0, cx - half_length)), int(min(img.w, cx + half_length + 1))
    y0, y1 = int(max(0, cy - half_height)), int(min(img.h, cy + half_height + 1))
    for y in range(y0, y1):
        for x in range(x0, x1):
            dx, dy = abs(x - cx), abs(y - cy)
            if dx > half_length or dy > half_height:
                continue
            fall = (1 - dx / half_length) * (1 - dy / half_height)
            _blend(img, x, y, rgb, peak_alpha * fall)


def _outline_from_filled(filled, lo=0.12, hi=0.42):
    """Derives the "unresolved" stroke-only silhouette from an already-painted filled
    shape, generically, for any of the four shapes above - a thin band of the filled
    image's own alpha, remapped to a clean stroke, rather than a bespoke ring/ellipse-ring
    routine per kind. This is what Thaumcraft's own "dark = unknown" hollow-icon reading
    becomes here: the same real shape, shown as an edge rather than a glow."""
    out = Img(filled.w, filled.h)
    for y in range(filled.h):
        for x in range(filled.w):
            r, g, b, a = filled.get(x, y)
            t = a / 255
            if lo <= t <= hi:
                stroke_alpha = 1.0 - abs(t - (lo + hi) / 2) / ((hi - lo) / 2)
                out.put(x, y, (255, 255, 255, round(stroke_alpha * 255)))
    return out


def _icon(draw_filled):
    """One baked icon pair (filled, outline), both painted pure white for runtime tinting."""
    filled = Img(ICON_SIZE, ICON_SIZE)
    draw_filled(filled)
    return filled, _outline_from_filled(filled)


def build_atlas_icon_emission():
    def draw(img):
        c = ICON_SIZE / 2
        _radial_glow(img, c, c, ICON_SIZE * 0.42, (255, 255, 255), 0.85, exponent=1.6)
        _radial_glow(img, c, c, ICON_SIZE * 0.20, (255, 255, 255), 1.0, exponent=1.1)
    filled = Img(ICON_SIZE, ICON_SIZE)
    draw(filled)
    # Not the generic edge-derived ring other kinds use: a real emission nebula is a
    # diffuse blob, not a shell - "barely detected" is the same blob, fainter, never a
    # ring. A ring is specifically the planetary nebula's own real signature (below), and
    # the two must not read the same merely because both start from a round glow.
    outline = Img(ICON_SIZE, ICON_SIZE)
    _radial_glow(outline, ICON_SIZE / 2, ICON_SIZE / 2, ICON_SIZE * 0.42, (255, 255, 255), 0.30, exponent=1.6)
    return filled, outline


def build_atlas_icon_reflection():
    # Deliberately no baked flecks: AtlasUi layers its own small twinkling-dot overlays on
    # top of this (each with its own independent brightness animation, §3's own table) - a
    # static PNG cannot animate per-fleck, so the flecks stay procedural and only the
    # diffuse dust glow itself is baked here.
    def draw(img):
        c = ICON_SIZE / 2
        _radial_glow(img, c, c, ICON_SIZE * 0.40, (255, 255, 255), 0.55, exponent=1.0)
    return _icon(draw)


def build_atlas_icon_planetary():
    def draw(img):
        c = ICON_SIZE / 2
        _ring_glow(img, c, c, ICON_SIZE * 0.22, ICON_SIZE * 0.40, (255, 255, 255), 0.95)
        _radial_glow(img, c, c, ICON_SIZE * 0.12, (255, 255, 255), 0.5, exponent=1.2)
    filled = Img(ICON_SIZE, ICON_SIZE)
    draw(filled)
    # Bespoke, not the generic extractor: a planetary nebula really is a ring even
    # unresolved, so its own "barely detected" state is the same ring, thinner and
    # fainter - unlike emission's blob-not-ring distinction just above.
    outline = Img(ICON_SIZE, ICON_SIZE)
    _ring_glow(outline, ICON_SIZE / 2, ICON_SIZE / 2, ICON_SIZE * 0.30, ICON_SIZE * 0.38,
               (255, 255, 255), 0.55, edge=1.0)
    return filled, outline


def build_atlas_icon_galaxy():
    # Baked upright (angle 0) rather than pre-tilted: AtlasUi applies the real tilt and its
    # own animated shear as a rotation transform on top, exactly as it did for the old
    # procedural disc - baking a fixed tilt in here would fight that rotation instead of
    # combining with it.
    #
    # Barred disc, not a plain ellipse: the icon-review pick (2026-08-28) over a symmetric
    # blob, which read as a smudge at 16px. A two-arm spiral was tried first - it looked like
    # a real galaxy zoomed in, but rendered and compared against this at the game's actual
    # 16px icon size (the 32px bake downsamples 2x), the fine arms disappeared into the same
    # blob the ellipse already was. A bright bar through the core is a coarser feature and
    # does survive that downsample: still an asymmetric, structured silhouette at the size
    # the game actually draws it, unlike the arms.
    def draw(img):
        c = ICON_SIZE / 2
        _ellipse_glow(img, c, c, ICON_SIZE * 0.44, ICON_SIZE * 0.20, 0.0,
                      (255, 255, 255), 0.55, exponent=1.7)
        _bar_glow(img, c, c, ICON_SIZE * 0.30, ICON_SIZE * 0.08, (255, 255, 255), 0.9)
        _radial_glow(img, c, c, ICON_SIZE * 0.12, (255, 255, 255), 0.95, exponent=1.1)
    return _icon(draw)


# ---------------------------------------------------------------- GLSL port (S1a)

# The atlas node's appearance is computed from the sky's own shaders, not authored beside
# them (design/astra-atlas-s1-depiction.md section 3): the constants below are READ out of
# the .fsh files by name, so tuning the sky re-bakes the atlas and a renamed constant is a
# fatal generation error rather than a silently stale picture. Only the formulas' shape is
# ported; this file carries no appearance numbers of its own. The GPU evaluates these in
# float32 and Python in float64, so the baked frame is the same generative process, not the
# identical pixel arrangement (section 3.4) - which is the correspondence a player can
# actually check, and the one the sky itself does not offer either.


def _glsl_constants(shader_name, names):
    """Read named `const` declarations out of a sky shader. Fatal on a missing name,
    exactly like `_java_constants` above: a constant the port cannot find means the
    shader was renamed or tuned past the port, and the picture must not lie about it."""
    path = ROOT / "src/main/resources/assets/astronima/shaders/core" / shader_name
    source = path.read_text(encoding="utf-8")
    out = {}
    for name in names:
        match = re.search(r"const \w+ " + name + r"\s*=\s*([^;]+);", source)
        if not match:
            raise SystemExit("constant %s is gone from %s - fix the atlas port"
                             % (name, shader_name))
        out[name] = match.group(1).strip()
    return out


def _vec(s):
    """`vec2(a, b)` / `vec3(a, b, c)` literal -> tuple of floats. Parses inside the
    parentheses only: the dimension digit in "vec3" is not a component (found the hard
    way - it silently became the red channel of every ported colour)."""
    inner = s[s.index("(") + 1:s.rindex(")")]
    nums = [float(x) for x in re.findall(r"-?\d+\.?\d*", inner)]
    return tuple(nums)


def _f(c):
    return float(c)


def _glsl_hash(p):
    """noise.glsl hash(vec2): fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453)."""
    return math.modf(math.sin(p[0] * 127.1 + p[1] * 311.7) * 43758.5453)[0] % 1.0


def _glsl_noise(p):
    """noise.glsl noise(vec2): bilinear value noise with the smoothstep kernel."""
    ix, iy = math.floor(p[0]), math.floor(p[1])
    fx, fy = p[0] - ix, p[1] - iy
    sx = fx * fx * (3.0 - 2.0 * fx)
    sy = fy * fy * (3.0 - 2.0 * fy)
    a = _glsl_hash((ix, iy))
    b = _glsl_hash((ix + 1, iy))
    c = _glsl_hash((ix, iy + 1))
    d = _glsl_hash((ix + 1, iy + 1))
    return (a + (b - a) * sx) * (1 - sy) + (c + (d - c) * sx) * sy


def _mix(a, b, t):
    return a + (b - a) * t


def _mix3(a, b, t):
    return tuple(_mix(a[i], b[i], t) for i in range(3))


def _smoothstep(e0, e1, x):
    t = max(0.0, min(1.0, (x - e0) / (e1 - e0)))
    return t * t * (3.0 - 2.0 * t)


def _clamp01(x):
    return max(0.0, min(1.0, x))


class _Fbm:
    """Each shader's own fbm: octave count and lacunarity are real per-shader tuning
    (noise.glsl's own header refuses to share them), so the port carries each one's
    parameters as read from that shader's source, not a shared default."""

    def __init__(self, octaves, lacunarity):
        self.octaves = octaves
        self.lacunarity = lacunarity

    def __call__(self, p):
        value = 0.0
        amp = 0.5
        x, y = p[0], p[1]
        for _ in range(self.octaves):
            value += amp * _glsl_noise((x, y))
            x *= self.lacunarity
            y *= self.lacunarity
            amp *= 0.5
        return value


def _fbm_octaves(shader_source):
    m = re.search(r"for \(int i = 0; i < (\d+); i\+\+\)", shader_source)
    lac = re.search(r"p \*= ([\d.]+);", shader_source)
    if not m or not lac:
        raise SystemExit("cannot read the fbm parameters from a shader - fix the port")
    return int(m.group(1)), float(lac.group(1))


def _shader_source(shader_name):
    path = ROOT / "src/main/resources/assets/astronima/shaders/core" / shader_name
    return path.read_text(encoding="utf-8")


def _star_layer(pos, scale, salt, time_s):
    """astronima_reflection_nebula.fsh starLayer: jittered-point stars, 3x3 neighbourhood,
    per-star twinkle rate and phase. Ported for the reflection sheet's own stars."""
    spx = pos[0] * scale + salt * 13.0
    spy = pos[1] * scale + salt * 29.0
    bx, by = math.floor(spx), math.floor(spy)
    best = 0.0
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            cx, cy = bx + dx, by + dy
            has_star = 1.0 if _glsl_hash((cx + salt * 7.0 + 5.0,
                                          cy + salt * 7.0 + 9.0)) >= 0.7 else 0.0
            if not has_star:
                continue
            jx = cx + _glsl_hash((cx + salt * 7.0, cy + salt * 7.0))
            jy = cy + _glsl_hash((cx + salt * 7.0 + 17.0, cy + salt * 7.0 + 31.0))
            dist = math.hypot(spx - jx, spy - jy)
            phase = _glsl_hash((cx + salt * 7.0 + 90.0, cy + salt * 7.0 + 3.0)) * 30.0
            rate = 0.5 + _glsl_hash((cx + salt * 7.0 + 44.0, cy + salt * 7.0 + 61.0)) * 0.6
            twinkle = 0.4 + 0.6 * math.sin(time_s * rate + phase)
            glow = _smoothstep(0.32, 0.0, dist) * max(twinkle, 0.0)
            best = max(best, glow)
    return best


def _frame_shader(kind, x, y, time_s, C, fbm):
    """The four main() bodies, shape-only. (x, y) in [-1, 1] (the quad's localPos),
    time_s the frame's own time. Returns (r, g, b, a) floats 0..1."""
    if kind == "emission":
        d = math.hypot(x, y)
        if d > 1.0:
            return None
        drift = (time_s * _f(C["DRIFT_X"]), time_s * _f(C["DRIFT_Y"]))
        angle = math.atan2(y, x)
        edge = fbm((math.cos(angle) * _f(C["EDGE_WOBBLE_SCALE"]) + drift[0] * 0.5,
                    math.sin(angle) * _f(C["EDGE_WOBBLE_SCALE"]) + drift[1] * 0.5)) - 0.5
        wd = d + edge * _f(C["EDGE_WOBBLE_AMPLITUDE"])
        falloff = _smoothstep(1.0, 0.15, wd)
        turb = fbm((x * _f(C["TURBULENCE_SCALE"]) + drift[0],
                    y * _f(C["TURBULENCE_SCALE"]) + drift[1]))
        wispy = fbm((x * _f(C["WISPY_SCALE"]) - drift[0] * 1.6,
                     y * _f(C["WISPY_SCALE"]) - drift[1] * 1.6))
        density = falloff * _clamp01(0.35 + 0.4 * turb + 0.3 * wispy)
        hue = fbm((x * _f(C["HUE_SCALE"]) + _vec(C["HUE_OFFSET"])[0],
                   y * _f(C["HUE_SCALE"]) + _vec(C["HUE_OFFSET"])[1]))
        base = _mix3(_vec(C["H_ALPHA"]), _vec(C["OXYGEN_III"]), _smoothstep(0.4, 0.6, hue))
        pulse = _f(C["CORE_PULSE_BASE"]) + _f(C["CORE_PULSE_AMPLITUDE"]) * math.sin(
            time_s * _f(C["CORE_PULSE_RATE"]) + _f(C["CORE_PULSE_PHASE"]))
        core = _smoothstep(0.55, 0.0, d) * pulse
        color = _mix3(tuple(base[i] * density for i in range(3)),
                      (1.0, 0.95, 0.88), _clamp01(core * 1.4))
        alpha = _clamp01(density * 0.85 + core * 0.55)
        return (*color, alpha)

    if kind == "reflection":
        d = math.hypot(x, y)
        if d > 1.0:
            return None
        drift = (time_s * _f(C["DRIFT_X"]), time_s * _f(C["DRIFT_Y"]))
        angle = math.atan2(y, x)
        edge = fbm((math.cos(angle) * _f(C["EDGE_WOBBLE_SCALE"]) + drift[0] * 0.4,
                    math.sin(angle) * _f(C["EDGE_WOBBLE_SCALE"]) + drift[1] * 0.4)) - 0.5
        wd = d + edge * _f(C["EDGE_WOBBLE_AMPLITUDE"])
        falloff = _smoothstep(1.0, 0.05, wd)
        haze = fbm((x * _f(C["HAZE_SCALE"]) + drift[0], y * _f(C["HAZE_SCALE"]) + drift[1]))
        wispy = fbm((x * _f(C["WISPY_SCALE"]) - drift[0] * 1.4,
                     y * _f(C["WISPY_SCALE"]) - drift[1] * 1.4))
        fine = fbm((x * _f(C["FINE_WISPY_SCALE"]) + drift[0] * 2.3,
                    y * _f(C["FINE_WISPY_SCALE"]) + drift[1] * 2.3))
        density = falloff * _clamp01(0.24 + 0.30 * haze + 0.26 * wispy + 0.20 * fine)
        base = _mix3(_vec(C["DUST_BLUE"]), _vec(C["MID_BLUE"]), density)
        base = _mix3(base, _vec(C["BRIGHT_BLUE"]), pow(density, 2.0))
        stars = _star_layer((x, y), 3.0, 1.0, time_s) \
            + _star_layer((x, y), 4.6, 2.0, time_s) * 0.85 \
            + _star_layer((x, y), 6.5, 3.0, time_s) * 0.7
        stars = _clamp01(stars)
        color = _mix3(tuple(base[i] * density for i in range(3)), (0.92, 0.96, 1.0), stars)
        color = tuple(color[i] + (0.6, 0.75, 1.0)[i] * stars * 0.6 for i in range(3))
        alpha = _clamp01(density * 0.8 + stars)
        return (*color, alpha)

    if kind == "planetary":
        d = math.hypot(x, y)
        if d > 1.0:
            return None
        ring_angle = math.atan2(y, x) - time_s * _f(C["RING_ROTATION_RATE"])
        ap = (math.cos(ring_angle), math.sin(ring_angle))
        rn = fbm((ap[0] * _f(C["RING_NOISE_SCALE"]) + d * 3.0,
                  ap[1] * _f(C["RING_NOISE_SCALE"]) + time_s * 0.03))
        frn = fbm((ap[0] * _f(C["FINE_RING_NOISE_SCALE"]) + d * 6.0,
                   ap[1] * _f(C["FINE_RING_NOISE_SCALE"]) + 40.0))
        mrn = fbm((ap[0] * _f(C["MICRO_RING_NOISE_SCALE"]) + d * 12.0,
                   ap[1] * _f(C["MICRO_RING_NOISE_SCALE"]) + 80.0))
        ring_shape = _smoothstep(0.22, 0.52, d) * _smoothstep(1.0, 0.60, d)
        density = ring_shape * _clamp01(0.30 + 0.28 * rn + 0.24 * frn + 0.18 * mrn)
        base = _mix3(_vec(C["OXYGEN_III"]), _vec(C["H_ALPHA_RIM"]), _smoothstep(0.55, 0.95, d))
        color = tuple(base[i] * density for i in range(3))
        blow = pow(_clamp01(mrn), 4.0) * density * 0.8
        color = _mix3(color, (1.0, 0.95, 0.85), blow)
        fil_n = fbm((ap[0] * _f(C["FILAMENT_SCALE"]) + d * 1.6,
                     ap[1] * _f(C["FILAMENT_SCALE"])))
        fil = _smoothstep(0.52, 0.85, fil_n) * _smoothstep(0.0, 0.42, d) \
            * _smoothstep(0.62, 0.20, d)
        color = tuple(color[i] + _vec(C["OXYGEN_III"])[i] * fil * 0.7 for i in range(3))
        glow = _smoothstep(0.30, 0.0, d) * (0.10 + 0.10 * fbm(
            (ap[0] * _f(C["INNER_GLOW_SCALE"]) + d * 5.0,
             ap[1] * _f(C["INNER_GLOW_SCALE"]) + 12.0)))
        color = tuple(color[i] + _vec(C["OXYGEN_III"])[i] * glow for i in range(3))
        pinpoint = _smoothstep(0.065, 0.0, d)
        color = _mix3(color, (1.0, 0.98, 0.95), pinpoint)
        alpha = _clamp01(density * 0.9 + fil * 0.4 + glow * 1.8 + pinpoint * 0.95)
        return (*color, alpha)

    if kind == "galaxy":
        r0 = math.hypot(x, y)
        shear = time_s * _f(C["SHEAR_RATE"]) / (_f(C["SHEAR_CORE_RADIUS"]) + r0)
        cs, sn = math.cos(shear), math.sin(shear)
        sx = x * cs - y * sn
        sy = x * sn + y * cs
        ux, uy = sx, sy * _f(C["STRETCH_Y"])
        d = math.hypot(ux, uy)
        if d > 1.0:
            return None
        drift = (time_s * _f(C["DRIFT_X"]), time_s * _f(C["DRIFT_Y"]))
        bulge = _smoothstep(0.20, 0.0, d)
        disk = _smoothstep(1.0, 0.12, d)
        coarse = fbm((ux * _f(C["COARSE_SCALE"]) + drift[0],
                      uy * _f(C["COARSE_SCALE"]) + drift[1]))
        dust = fbm((ux * _f(C["DUST_SCALE"]) + drift[0] * 1.3,
                    uy * _f(C["DUST_SCALE"]) + drift[1] * 1.3))
        fine = fbm((ux * _f(C["FINE_GRAIN_SCALE"]) - drift[0] * 1.8,
                    uy * _f(C["FINE_GRAIN_SCALE"]) - drift[1] * 1.8))
        asym = _smoothstep(_f(C["DUST_ASYM_MIN"]), _f(C["DUST_ASYM_MAX"]),
                           ux + _f(C["DUST_ASYM_MIX"]) * coarse)
        dust_cut = _smoothstep(_f(C["DUST_CUT_MIN"]), _f(C["DUST_CUT_MAX"]), dust) * asym
        density = disk * _mix(1.0, 0.04, dust_cut) * _clamp01(0.45 + 0.25 * coarse + 0.2 * fine)
        base = _mix3(_vec(C["OUTER_DISK"]), _vec(C["MID_DISK"]), disk)
        base = _mix3(base, _vec(C["WARM_CORE"]), bulge)
        color = tuple(base[i] * density for i in range(3))
        color = _mix3(color, (1.0, 0.97, 0.90), bulge * 0.95)
        kc = fbm((ux * _f(C["KNOT_COARSE_SCALE"]) + _vec(C["KNOT_COARSE_OFFSET"])[0],
                  uy * _f(C["KNOT_COARSE_SCALE"]) + _vec(C["KNOT_COARSE_OFFSET"])[1]))
        kf = fbm((ux * _f(C["KNOT_FINE_SCALE"]) + _vec(C["KNOT_FINE_OFFSET"])[0],
                  uy * _f(C["KNOT_FINE_SCALE"]) + _vec(C["KNOT_FINE_OFFSET"])[1]))
        knots = _smoothstep(0.84, 0.96, kc) * 0.7 + _smoothstep(0.88, 0.97, kf) * 0.45
        color = tuple(color[i] + (1.0, 0.45, 0.45)[i] * knots * disk for i in range(3))
        alpha = _clamp01(density * 0.9 + bulge * 0.9 + knots * 0.8)
        return (*color, alpha)

    raise SystemExit("no port for kind " + kind)


SHEET_GRID = 4
SHEET_FRAME = 64
# 0.3, not the original 1/12: the 16 frames span 16 * SHEET_SECONDS_PER_FRAME of the shader's
# own time, and the drift/shear consts each shader declares (e.g. astronima_galaxy_disk.fsh's
# SHEAR_RATE = 0.06, astronima_nebula.fsh's DRIFT_X = 0.14) are tuned for motion visible over
# many real seconds - at the original 1.33s total window the sampled slice was too short for
# that drift to move anything a player could see, which is most of "иконки объектов не живые"
# (icon review, 2026-08-28). Frame COUNT stays 16: design/astra-atlas-s1-depiction.md §3.5
# fixed that at 16 for bake-time cost (measured ~58ms/frame), not for perceived smoothness -
# only the per-frame time delta changes here, so the bake-time budget is untouched.
SHEET_SECONDS_PER_FRAME = 0.3

_ATLAS_KIND_SHADER = {
    "emission": "astronima_nebula.fsh",
    "reflection": "astronima_reflection_nebula.fsh",
    "planetary": "astronima_planetary_nebula.fsh",
    "galaxy": "astronima_galaxy_disk.fsh",
}


def _shader_consts(kind):
    """The constants one kind's port reads. Adding a shader const without naming it here
    is caught by the structure scan, not by this list (ShaderPortStructureTest)."""
    name = _ATLAS_KIND_SHADER[kind]
    src = _shader_source(name)
    octaves, lac = _fbm_octaves(src)
    C = _glsl_constants(name, list(_const_names(name)))
    return C, _Fbm(octaves, lac)


def _const_names(shader_name):
    """Every const the shader declares - the port reads all of them, so the list is the
    file's own, not a hand-maintained subset."""
    src = _shader_source(shader_name)
    return re.findall(r"^const \w+ (\w+)", src, re.M)


def build_atlas_sheet(kind):
    """One 256x256 sheet: a 4x4 grid of 64px frames, the kind's own shader evaluated at 16
    evenly spaced times. Playback (AtlasUi): SpriteTexture.setSprite per frame, phase per
    object - which is why the sheet carries no per-object state of its own."""
    C, fbm = _shader_consts(kind)
    half = SHEET_FRAME // 2
    sheet = Img(SHEET_FRAME * SHEET_GRID, SHEET_FRAME * SHEET_GRID)
    for frame in range(SHEET_GRID * SHEET_GRID):
        t = frame * SHEET_SECONDS_PER_FRAME
        ox = (frame % SHEET_GRID) * SHEET_FRAME
        oy = (frame // SHEET_GRID) * SHEET_FRAME
        for py in range(SHEET_FRAME):
            # GL y up, PNG y down
            ly = 1.0 - 2.0 * (py + 0.5) / SHEET_FRAME
            for px in range(SHEET_FRAME):
                lx = 2.0 * (px + 0.5) / SHEET_FRAME - 1.0
                out = _frame_shader(kind, lx, ly, t, C, fbm)
                if out is None:
                    continue
                # GLSL's RGBA8 framebuffer clamps on write; Python does not, and the
                # galaxy's additive knots genuinely exceed 1.0. Clamp where the hardware
                # would, or the PNG encoder writes 275.
                r, g, b, a = (max(0.0, min(1.0, c)) for c in out)
                sheet.put(ox + px, oy + py,
                          (round(r * 255), round(g * 255), round(b * 255), round(a * 255)))
    return sheet


def _atlas_sheet_art():
    """One animated sheet per kind. The unresolved outline stays the existing static
    outline PNG (a faint silhouette that churns is noise, not information - the S1 leaf's
    own refusal)."""
    return {"atlas/sheet_%s" % kind: (lambda k=kind: build_atlas_sheet(k))
            for kind in _ATLAS_KIND_SHADER}


_ATLAS_ICON_BUILDERS = {
    "emission": build_atlas_icon_emission,
    "reflection": build_atlas_icon_reflection,
    "planetary": build_atlas_icon_planetary,
    "galaxy": build_atlas_icon_galaxy,
}


def _atlas_icon_art():
    """One GUI_ART entry per kind per state - built once here rather than eight repeated
    lambdas, so a fifth kind is one dict entry, not four new lines of boilerplate."""
    art = {}
    for kind, builder in _ATLAS_ICON_BUILDERS.items():
        filled, outline = builder()
        art["atlas/icon_%s_filled" % kind] = (lambda f=filled: f)
        art["atlas/icon_%s_outline" % kind] = (lambda o=outline: o)
    return art


GUI_ART = {
    # Read from AtlasUi.PANEL_WIDTH/PANEL_HEIGHT (ATLAS, below), never retyped - the same
    # rule 46 shape _java_constants already uses for the codex diagrams: a baked image is a
    # second copy of a size that already lives in Java, and a copy that falls out of sync
    # silently mismatches a blit. Found live: the panel was still 340x210 in this file after
    # the Java grew to 680x420, and nothing here would have said so until this line was added.
    "atlas/panel": lambda: build_atlas_panel(ATLAS["PANEL_WIDTH"], ATLAS["PANEL_HEIGHT"]),
    **_atlas_icon_art(),
    **_atlas_sheet_art(),
}


# ------------------------------------------------------------------ item icons

def item(draw, outline=(24, 20, 26)):
    img = Img(16, 16)
    draw(img)
    img.outline_alpha(outline)
    return img


def tex_item_gas_analyzer(img):
    img.panel(3, 2, 10, 12, DARK_STEEL)
    screen(img, 5, 4, 6, 5, GREEN)
    img.rect(5, 11, 2, 2, AMBER[3])
    img.rect(9, 11, 2, 2, STEEL[2])
    img.rect(7, 0, 2, 2, STEEL[3])          # probe stub


def tex_item_geiger_counter(img):
    """A handheld dosimeter: a probe wand into a body with an analogue dial rather than the
    gas analyzer's digital screen — the real, classic instrument shape, so the two are never
    mistaken for each other in a hotbar."""
    img.panel(4, 6, 9, 9, DARK_STEEL)
    img.rect(6, 8, 5, 5, (18, 22, 20))
    img.rect(6, 8, 5, 1, (30, 36, 32))
    img.put(8, 10, AMBER[3])              # needle pivot
    img.rect(8, 8, 1, 2, AMBER[4])         # needle, resting mid-scale
    img.rect(6, 1, 2, 6, STEEL[2])          # probe wand
    img.rect(5, 0, 4, 2, DARK_STEEL[2])    # probe head
    img.rect(9, 12, 3, 2, BRASS[2])        # a stud, matching every other instrument's trim


def tex_item_solar_storm_forecaster(img):
    """A handheld sun-tracker: a small dish aimed up rather than a probe aimed out, so it never
    reads as a second dosimeter in a hotbar next to the geiger counter's own wand-and-dial shape."""
    img.panel(5, 8, 7, 7, DARK_STEEL)
    img.rect(6, 10, 5, 3, (18, 22, 20))
    img.put(8, 11, AMBER[4])               # a single status light
    img.rect(3, 4, 10, 2, STEEL[3])         # the dish, seen edge-on
    img.rect(3, 4, 10, 1, STEEL[4])
    img.rect(7, 6, 2, 3, STEEL[1])          # the mount, dish to body
    img.rect(9, 14, 3, 2, BRASS[2])         # a stud, matching every other instrument's trim


def tex_item_rtg_core(img):
    """A sealed capsule, not a heap — the one radioisotope item in the mod is a manufactured
    thing, salvaged whole, not mined ore. Warm at the seams, the same amber this machine's own
    block texture glows with."""
    img.cylinder(6, 3, 4, 10, DARK_STEEL)
    img.rect(6, 6, 4, 4, (26, 16, 6))
    img.put(7, 7, AMBER[3])
    img.put(8, 8, AMBER[4])
    img.rect(6, 2, 4, 1, STEEL[4])
    img.rect(6, 13, 4, 1, STEEL[4])


def tex_item_oxygen_tank(full):
    def draw(img):
        img.cylinder(4, 3, 8, 12, STEEL)
        pal = GREEN if full else AMBER
        img.rect(4, 6, 8, 3, pal[2])
        img.rect(4, 6, 8, 1, pal[4])
        img.rect(5, 1, 6, 2, DARK_STEEL[2])
        img.rect(7, 0, 2, 1, BRASS[3])
    return draw


def tex_item_ammonia_canister(full):
    # A dark-steel body, distinct from the oxygen tank's bare steel one, so the two are
    # never confused reaching for a canister mid-build. Same full/empty colour language
    # the oxygen tank already established - green banked, amber spent.
    def draw(img):
        img.cylinder(4, 3, 8, 12, DARK_STEEL)
        pal = GREEN if full else AMBER
        img.rect(4, 6, 8, 3, pal[2])
        img.rect(4, 6, 8, 1, pal[4])
        img.rect(5, 1, 6, 2, STEEL[2])
        img.rect(7, 0, 2, 1, BRASS[3])
    return draw


def tex_item_cartridge(img):
    img.cylinder(2, 5, 12, 7, LIOH, vertical=False)
    img.rect(2, 5, 2, 7, DARK_STEEL[2])
    img.rect(12, 5, 2, 7, DARK_STEEL[2])
    img.rect(5, 7, 6, 1, COPPER[3])
    img.rect(5, 9, 6, 1, LIOH[0])


def tex_item_hepa_filter(img):
    # A flat pleated panel, not a cylinder like the LiOH cartridge (design/halogens.md §33): real
    # HEPA media is a folded mat in a metal frame, and this item has exactly one job, fed whole
    # into the controller, so it reads as fresh media rather than a part-used consumable.
    media = ramp((225, 225, 218), spread=0.4)
    img.rect(2, 2, 12, 12, DARK_STEEL[2])
    img.rect(3, 3, 10, 10, media[2])
    for i in range(3, 13, 2):
        img.rect(i, 3, 1, 10, media[0])
    img.rect(2, 2, 12, 1, DARK_STEEL[4])
    img.rect(2, 2, 1, 12, DARK_STEEL[3])


def tex_item_eva_suit(img):
    img.panel(5, 1, 6, 5, SUIT_SHELL)       # helmet
    img.rect(6, 3, 4, 2, VISOR[1])
    img.rect(6, 3, 4, 1, VISOR[3])
    img.panel(4, 6, 8, 6, SUIT_SHELL)       # torso
    img.rect(6, 8, 4, 2, SUIT_JOINT[2])
    img.rect(3, 7, 1, 4, SUIT_SHELL[1])     # arms
    img.rect(12, 7, 1, 4, SUIT_SHELL[1])
    img.rect(5, 12, 2, 3, SUIT_JOINT[2])    # legs
    img.rect(9, 12, 2, 3, SUIT_JOINT[2])


def tex_item_bulkhead_door(img):
    img.panel(4, 1, 8, 14, STEEL)
    img.rect(5, 3, 6, 4, VISOR[1])
    img.rect(5, 3, 6, 1, VISOR[3])
    img.rect(5, 9, 6, 1, DARK_STEEL[1])
    img.rect(6, 11, 4, 1, BRASS[3])


def tex_item_iron_rod(img):
    img.cylinder(6, 1, 4, 14, STEEL)
    img.rect(6, 1, 4, 1, STEEL[4])
    img.rect(6, 14, 4, 1, STEEL[0])


def tex_item_spectrograph(img):
    body = ramp((108, 118, 130))
    glass = ramp((150, 196, 214), spread=0.5)
    img.panel(3, 4, 10, 10, body)
    img.rect(4, 2, 3, 3, STEEL[3])          # eyepiece
    img.rect(4, 2, 3, 1, STEEL[4])
    img.rect(6, 6, 5, 5, glass[2])          # prism face — where the light actually splits
    img.rect(6, 6, 5, 1, glass[4])
    img.rect(6, 10, 5, 1, glass[0])
    img.rect(3, 13, 10, 1, BRASS[3])        # a carbonyl-nickel mirror in the base


def tex_item_gene_sequencer(img):
    """Same handheld-instrument family as the gas analyzer and coherence meter (body, probe
    stub, screen) - distinguished by a real melanin-dark readout (not the gas analyzer's green
    or the coherence meter's teal) and a small two-band ladder motif hinting at a real gel read,
    the same real signal the bench itself renders (design/gene-sequencer.md §3d)."""
    melanin_glow = ramp((90, 76, 40), spread=0.5)
    img.panel(3, 2, 10, 12, DARK_STEEL)
    screen(img, 5, 4, 6, 5, melanin_glow)
    img.rect(6, 5, 4, 1, melanin_glow[4])   # the marker band, near the top of the lane
    img.rect(6, 7, 4, 1, melanin_glow[2])   # a decoy band, farther down
    img.rect(5, 11, 2, 2, AMBER[3])
    img.rect(9, 11, 2, 2, STEEL[2])
    img.rect(7, 0, 2, 2, STEEL[3])          # probe stub, same family as the gas analyzer


def tex_item_coherence_meter(img):
    body = ramp((94, 100, 112))
    glow = ramp((70, 150, 190), spread=0.5)
    img.panel(3, 2, 10, 12, body)
    img.rect(7, 0, 2, 2, STEEL[3])          # probe stub, same family as the gas analyzer
    screen(img, 5, 4, 6, 5, glow)
    img.rect(7, 5, 1, 3, (232, 236, 240))   # the needle, off-centre so it reads as pointing
    img.rect(5, 11, 2, 2, AMBER[3])
    img.rect(9, 11, 2, 2, STEEL[2])


# design/astra-core.md's own reference hue (460 nm, AstraFieldGeometry/AstraGlowFx's placeholder
# colour) - rule 46: the icon glows the same blue the field itself does in-world, not a colour
# picked to look nice next to the coherence meter's teal.
ASTRA_GLOW = ramp((0, 102, 255), spread=0.5)


def tex_item_astra_field_meter(img):
    """Same handheld-instrument family as the coherence meter (body, probe stub, screen), so the
    two read as siblings on a shelf - distinguished by the astra-blue screen rather than the
    coherence meter's teal, and a single centred needle rather than an off-centre pointer, since
    this meter reads one number (density) rather than decomposing six."""
    body = ramp((94, 100, 112))
    img.panel(3, 2, 10, 12, body)
    img.rect(7, 0, 2, 2, STEEL[3])          # probe stub, same family as the coherence meter
    screen(img, 5, 4, 6, 5, ASTRA_GLOW)
    img.rect(7, 6, 1, 3, (232, 236, 240))   # a single centred needle - one reading, not six
    img.rect(5, 11, 2, 2, STEEL[2])
    img.rect(9, 11, 2, 2, STEEL[2])


def tex_item_astra_collector(img):
    """A canister with an intake funnel, not a screen - the collector sweeps rather than reads.
    Same steel/brass family as the oxygen tank and gas analyzer; the astra-blue band is what it is
    actually holding, the same colour the field itself glows, brightening as its buffer fills is
    the item's own job (client-side, from the held amount) rather than this static icon's."""
    body = ramp((108, 112, 120))
    img.rect(4, 1, 8, 3, STEEL[3])          # the intake funnel, wide mouth up top
    img.rect(4, 1, 8, 1, STEEL[4])
    img.cylinder(4, 4, 8, 9, body)
    img.rect(4, 8, 8, 2, ASTRA_GLOW[2])     # the held charge, banded like the tank's own gauge
    img.rect(4, 8, 8, 1, ASTRA_GLOW[4])
    img.rect(5, 13, 6, 1, BRASS[3])


def tex_item_astra_sounder(img):
    """Same downward shaft-and-spike shape the seismic probe already uses - both instruments read
    what is beneath rather than around them - but astra-blue rather than amber, so it reads as
    this tier's own family, not a re-skinned copy of the ore tier's probe."""
    img.cylinder(7, 4, 3, 9, STEEL)          # shaft, driven into the ground
    img.rect(7, 13, 3, 2, DARK_STEEL[1])     # spike
    img.put(8, 15, DARK_STEEL[0])
    img.panel(3, 1, 10, 5, DARK_STEEL)       # head unit
    screen(img, 5, 2, 6, 3, ASTRA_GLOW)


def tex_item_spectral_plate(img):
    frame = ramp((70, 74, 82))
    glass = ramp((172, 196, 206), spread=0.35)
    img.rect(2, 3, 12, 10, frame[2])
    img.rect(3, 4, 10, 8, glass[2])
    img.rect(3, 4, 10, 1, glass[4])
    img.rect(3, 11, 10, 1, glass[0])
    img.rect(4, 7, 8, 1, AMBER[3])          # a faint dispersed band — the plate's whole point


def tex_item_filter(rgb):
    """A small square of ground glass, coloured by its own real wavelength (rule 46) — the
    same physics WavelengthColor.rgb models in Java, reused here through the _wavelength_rgb
    port already built for the spectrum-band diagram rather than picked by eye."""
    frame = ramp((60, 58, 66), spread=0.3)
    glass = ramp(rgb, spread=0.35)

    def draw(img):
        img.rect(3, 3, 10, 10, frame[2])
        img.rect(4, 4, 8, 8, glass[2])
        img.rect(4, 4, 8, 1, glass[4])   # lit top edge
        img.rect(4, 11, 8, 1, glass[0])  # shadowed bottom edge
    return draw


def tex_item_celestial_atlas(img):
    """A closed tome, gilt-edged, with a constellation embossed on the cover.

    Deliberately not physics-derived (unlike the codex diagrams check_codex() guards): this is
    illustrative pixel art for an inert item, the same register as spectrograph/coherence_meter.
    """
    cover = ramp((34, 30, 58), spread=0.4)
    star = ramp((214, 224, 236), spread=0.3)
    img.panel(2, 1, 12, 14, cover)
    img.rect(2, 1, 12, 1, BRASS[3])        # gilt trim, top edge
    img.rect(2, 14, 12, 1, BRASS[3])       # gilt trim, bottom edge
    img.rect(2, 1, 1, 14, BRASS[2])        # spine
    dots = [(5, 5), (9, 4), (11, 8), (7, 10)]
    for (x0, y0), (x1, y1) in zip(dots, dots[1:]):
        steps = max(abs(x1 - x0), abs(y1 - y0))
        for i in range(steps + 1):
            t = i / max(1, steps)
            img.put(round(x0 + (x1 - x0) * t), round(y0 + (y1 - y0) * t), star[1])
    for x, y in dots:
        img.put(x, y, star[4])


def tex_item_wide_aperture_lens(img):
    """A bigger objective, ringed in a nickel mount - design/astra-atlas-s3d-unlocks.md §4.1.
    The same glass family tex_item_spectrograph/tex_item_spectral_plate already use (rule 46:
    the real recipe is the identical baked silicate, just more of it), in a wider disc than
    either carries - aperture, not a new material, is the whole point of this item."""
    glass = ramp((150, 196, 214), spread=0.5)
    rim = ramp((196, 162, 116), spread=0.35)
    rim_rows = [(6, 4), (4, 8), (3, 10), (2, 12), (2, 12), (2, 12),
                (2, 12), (2, 12), (2, 12), (3, 10), (4, 8), (6, 4)]
    for i, (x0, w) in enumerate(rim_rows):
        img.rect(x0, 2 + i, w, 1, rim[2])
    glass_rows = [(7, 2), (5, 6), (4, 8), (3, 10), (3, 10), (3, 10),
                  (3, 10), (3, 10), (3, 10), (4, 8), (5, 6), (7, 2)]
    for i, (x0, w) in enumerate(glass_rows):
        img.rect(x0, 2 + i, w, 1, glass[2])
    img.rect(5, 4, 3, 1, glass[4])  # top-left highlight, this file's own lighting convention
    img.rect(5, 5, 2, 1, glass[4])


def tex_item_improvised_pickaxe(img):
    """A pressed head: same silhouette as the forged pick, but lumpy and dull.

    The grains are still visible as separate lumps because that is what a green
    compact is — metal touching, not metal joined.
    """
    img.cylinder(9, 5, 2, 10, STEEL)
    field = wrap_noise(16, 16, 5, 41)
    for x in range(2, 13):
        for y in range(2, 6):
            if abs(x - 7) + abs(y - 3) > 6:
                continue
            v = field[y][x]
            # Mottled rather than evenly shaded: grain boundaries, not a smooth edge.
            img.put(x, y, STEEL[1 + (2 if v > 0.60 else 0)])
    img.rect(2, 5, 11, 1, STEEL[0])


def tex_item_meteoric_shovel(img):
    img.cylinder(9, 4, 2, 11, STEEL)
    img.panel(6, 1, 6, 5, STEEL)
    img.rect(6, 6, 6, 1, STEEL[0])


def tex_item_meteoric_axe(img):
    img.cylinder(9, 4, 2, 11, STEEL)
    for y in range(1, 8):
        width = 5 - abs(y - 4) // 2
        img.rect(9 - width, y, width, 1, STEEL[3 if y < 4 else 2])
    img.rect(4, 1, 1, 7, STEEL[4])
    img.rect(9, 1, 1, 7, STEEL[0])


def _valve(setting):
    """One valve face: handwheel angle and bore opening both track the setting.

    Two channels on purpose. The wheel alone is a few pixels and unreadable across a
    room; the bore alone is subtle. Together the state is obvious at any distance a
    player would care about it.
    """
    import math

    def draw():
        img = Img(16, 16)
        img.panel(0, 0, 16, 16, STEEL)
        open_fraction = 0 if setting <= 0 else min(1.0, setting / 4.0)

        # The bore: a dark hole that shrinks shut as the valve closes.
        half = int(round(open_fraction * 4))
        if half > 0:
            img.rect(8 - half, 8 - half, half * 2, half * 2, DARK_STEEL[0])
            if half > 1:
                img.rect(8 - half + 1, 8 - half + 1, half * 2 - 2, half * 2 - 2,
                         (10, 12, 15))
        else:
            # Shut: a seated disc, visibly filling where the hole was.
            img.rect(5, 5, 6, 6, STEEL[2])
            img.rect(6, 6, 4, 4, STEEL[3])

        # The handwheel, rotating 45 degrees per step around the bore.
        angle = math.radians(setting * 45)
        for spoke in range(4):
            a = angle + spoke * math.pi / 2
            for r in (5, 6):
                x = int(round(8 + math.cos(a) * r))
                y = int(round(8 + math.sin(a) * r))
                if 0 <= x < 16 and 0 <= y < 16:
                    img.put(x, y, STEEL[4] if r == 6 else STEEL[3])
        return img
    return draw


def tex_block_gas_pump_on():
    """Running: the same body with its status lamp lit."""
    img = tex_block_gas_pump()
    img.rect(12, 12, 3, 3, (90, 230, 120))
    img.rect(13, 13, 1, 1, (200, 255, 210))
    return img


def tex_block_gas_pump_suction():
    """The suction face: a large recessed bore.

    Real pump suction is bigger than discharge — a narrow inlet starves the impeller
    and cavitates. So the big mouth is not a game convention, it is why pumps look the
    way they do, and it means the two faces can be told apart at a glance.
    """
    img = Img(16, 16)
    img.panel(0, 0, 16, 16, STEEL)
    # A wide mouth, stepped inward so it reads as a hole rather than a dark square.
    img.rect(2, 2, 12, 12, DARK_STEEL[2])
    img.rect(3, 3, 10, 10, DARK_STEEL[1])
    img.rect(4, 4, 8, 8, DARK_STEEL[0])
    img.rect(5, 5, 6, 6, (6, 8, 11))
    img.rect(2, 2, 12, 1, STEEL[4])       # lit top lip
    img.rect(2, 13, 12, 1, DARK_STEEL[0])  # shadowed bottom lip
    for bx, by in ((0, 0), (15, 0), (0, 15), (15, 15)):
        img.put(bx, by, STEEL[4])
    return img


def tex_block_gas_pump_discharge():
    """The discharge face: a small raised flanged stub, with the flow arrow on it.

    Small and high-pressure, the opposite of the suction in every visible way.
    """
    img = Img(16, 16)
    img.panel(0, 0, 16, 16, STEEL)
    # Raised boss, then the flange, then the small bore.
    img.rect(4, 4, 8, 8, STEEL[3])
    img.rect(4, 4, 8, 1, STEEL[4])
    img.rect(4, 11, 8, 1, STEEL[0])
    img.rect(5, 5, 6, 6, STEEL[2])
    img.rect(6, 6, 4, 4, DARK_STEEL[0])
    img.rect(7, 7, 2, 2, (6, 8, 11))
    # Arrow pointing out of the block, over the boss.
    for i in range(3):
        img.rect(8 - i, 1 + i, i * 2 + 1, 1, STEEL[4])
    img.rect(7, 3, 3, 1, STEEL[4])
    return img


def tex_block_gas_pump_arrow():
    """The outlet face: an arrow, so which way it pushes is visible before it runs."""
    img = Img(16, 16)
    img.panel(0, 0, 16, 16, STEEL)
    img.rect(2, 2, 12, 12, DARK_STEEL[1])
    for i in range(5):                       # arrowhead
        img.rect(8 - i, 4 + i, i * 2 + 1, 1, STEEL[4])
    img.rect(6, 9, 5, 4, STEEL[4])           # shaft
    return img


def tex_block_gas_port_open():
    """The face that opens into the room: an unmistakable bore."""
    img = Img(16, 16)
    img.panel(0, 0, 16, 16, STEEL)
    img.rect(3, 3, 10, 10, DARK_STEEL[0])
    img.rect(4, 4, 8, 8, (8, 10, 13))
    for bx, by in ((2, 2), (13, 2), (2, 13), (13, 13)):
        img.put(bx, by, STEEL[4])
    return img


def tex_block_oxygen_candle_side_lit():
    img = tex_oxygen_candle()
    img.rect(3, 2, 10, 3, (250, 190, 90))
    img.rect(5, 1, 6, 1, (255, 235, 180))
    return img


def tex_block_oxygen_candle_side_spent():
    """Blackened and slumped. A used candle must never look like a fresh one."""
    img = tex_oxygen_candle()
    field = wrap_noise(16, 16, 5, 77)
    for y in range(16):
        for x in range(16):
            v = field[y][x]
            r, g, b = img.get(x, y)[:3]
            # Sooted: darkened unevenly, heaviest toward the top where it burned.
            k = 0.30 + 0.25 * v + 0.25 * (y / 16)
            img.put(x, y, (int(r * k), int(g * k), int(b * k)))
    img.rect(0, 0, 16, 2, (26, 22, 20))
    return img


def tex_block_alarm_side_lit():
    img = tex_alarm()
    img.rect(5, 5, 6, 6, (230, 70, 60))
    img.rect(6, 6, 4, 4, (255, 150, 130))
    img.rect(7, 7, 2, 2, (255, 225, 215))
    return img


def tex_block_gas_pump():
    """A pump body: a housing with an impeller cover and a direction arrow."""
    img = Img(16, 16)
    img.panel(0, 0, 16, 16, STEEL)
    img.rect(3, 3, 10, 10, DARK_STEEL[1])
    img.rect(4, 4, 8, 8, DARK_STEEL[2])
    # Impeller: four blades round a hub, so it reads as something that spins.
    for dx, dy in ((0, -3), (3, 0), (0, 3), (-3, 0)):
        img.rect(8 + dx - 1, 8 + dy - 1, 2, 2, STEEL[3])
    img.rect(7, 7, 2, 2, STEEL[4])
    img.rect(1, 1, 14, 1, STEEL[4])
    img.rect(1, 14, 14, 1, STEEL[0])
    return img


def tex_block_gas_tank():
    """A pressure vessel: a fat welded cylinder with banding straps."""
    img = Img(16, 16)
    img.rect(0, 0, 16, 16, DARK_STEEL[1])
    img.cylinder(1, 0, 14, 16, STEEL)
    for y in (2, 8, 13):                  # retaining bands
        img.rect(1, y, 14, 1, DARK_STEEL[0])
        img.rect(1, y + 1, 14, 1, STEEL[4])
    img.rect(0, 0, 1, 16, DARK_STEEL[0])
    img.rect(15, 0, 1, 16, DARK_STEEL[0])
    return img


def tex_tank_side():
    """The vessel wall for the modelled tank: one full-height shaded cylinder.

    Unlike the old cube face this is sampled by a slim octagonal body, so the shading
    runs the full width and the retaining straps sit where the model's shoulder and
    foot rings do not — three channels (form, straps, welds) that all say "pressure
    vessel" before the gauge is even drawn on it.
    """
    img = Img(16, 16)
    img.cylinder(0, 0, 16, 16, STEEL)
    for y in (4, 11):                       # retaining straps clear of the end caps
        img.rect(0, y, 16, 1, DARK_STEEL[0])
        img.rect(0, y + 1, 16, 1, STEEL[4])
    img.rect(0, 8, 16, 1, DARK_STEEL[2])    # girth weld between the two shell courses
    return img


def tex_tank_cap(boss):
    """A tank end viewed straight on: a dished head with, on top, the valve boss."""
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, STEEL[1], STEEL[2], 0.4)
    # Concentric dishing: rings darken toward the rim the way a pressed head curves away.
    for r, step in ((7, 0), (5, 1), (3, 2)):
        for y in range(16):
            for x in range(16):
                d = max(abs(x - 7.5), abs(y - 7.5))
                if r - 1 < d <= r:
                    img.put(x, y, STEEL[step])
    if boss:
        img.panel(5, 5, 6, 6, DARK_STEEL)   # the valve boss the plumbing joins
        img.rect(7, 7, 2, 2, DARK_STEEL[0])
    rivets(img, STEEL, spacing=14, offset=1)
    return img


def tex_airlock_controller():
    """The controller's housing: the machine kit, so it reads as one of the family."""
    return machine_housing()


def tex_airlock_controller_panel():
    """The panel face: a status screen above the one control the block has.

    The live phase and pressure are drawn by the field indicator; this face only has
    to read as "the thing in this room with a button" from across the chamber.
    """
    img = machine_housing()
    screen(img, 3, 3, 10, 4, GREEN)
    # The cycle button: a guarded amber pad, recessed in a dark well.
    img.rect(5, 9, 6, 5, DARK_STEEL[0])
    img.panel(6, 10, 4, 3, AMBER)
    img.dither(6, 10, 4, 3, AMBER[2], AMBER[3], 0.5)
    # Guard rails either side of the button, so a glove does not press it by lean.
    img.rect(4, 9, 1, 5, STEEL[3])
    img.rect(11, 9, 1, 5, STEEL[3])
    return img


def tex_block_gas_valve():
    """A valve body: a handwheel on a flanged block."""
    img = Img(16, 16)
    img.panel(0, 0, 16, 16, STEEL)
    img.rect(0, 6, 16, 4, DARK_STEEL[1])   # the line running through
    img.rect(0, 6, 16, 1, DARK_STEEL[0])
    # Handwheel: a ring with a hub, the one part you actually touch.
    for dx, dy in ((0, -4), (3, -3), (4, 0), (3, 3), (0, 4), (-3, 3), (-4, 0), (-3, -3)):
        img.put(8 + dx, 8 + dy, STEEL[4])
    img.rect(7, 7, 2, 2, STEEL[3])
    return img


def tex_block_gas_pipe():
    """Bare metal line: a lengthwise highlight so a run reads as a cylinder."""
    img = Img(16, 16)
    img.rect(0, 0, 16, 16, STEEL[1])
    field = wrap_noise(16, 16, 7, 63)
    for y in range(16):
        for x in range(16):
            if field[y][x] > 0.66:
                img.put(x, y, STEEL[2])
    img.rect(0, 4, 16, 1, STEEL[4])      # top highlight
    img.rect(0, 5, 16, 4, STEEL[3])
    img.rect(0, 11, 16, 1, STEEL[0])     # underside shadow
    for x in range(0, 16, 7):            # weld seams along the run
        img.rect(x, 4, 1, 8, STEEL[0])
    return img


def tex_block_ammonia_heat_pipe():
    """A sealed steel line with a brass heat-band down its length: a bare gas pipe reads
    as inert; this one is doing something, and the warm accent says so without becoming
    the power cable's own copper-and-sheath look one bench over."""
    img = Img(16, 16)
    img.rect(0, 0, 16, 16, STEEL[1])
    field = wrap_noise(16, 16, 7, 83)
    for y in range(16):
        for x in range(16):
            if field[y][x] > 0.66:
                img.put(x, y, STEEL[2])
    img.rect(0, 4, 16, 1, STEEL[4])       # top highlight, so the run reads as a cylinder
    img.rect(0, 5, 16, 4, STEEL[3])
    img.rect(0, 11, 16, 1, STEEL[0])      # underside shadow
    img.rect(0, 7, 16, 2, BRASS[2])       # the heat band - the one thing a bare pipe lacks
    img.rect(0, 7, 16, 1, BRASS[3])
    for x in range(0, 16, 7):             # sealed weld seams along the run
        img.rect(x, 4, 1, 8, STEEL[0])
    return img


def tex_block_power_cable():
    """An insulated conductor: a copper line under dark sheath bands.

    Deliberately not the gas pipe recoloured. It shares the pipe's lengthwise highlight so a
    run still reads as a round thing, but the copper core and the periodic dark bands say
    'insulated cable' — so a cable and a pipe are never confused, which is exactly the mix-up
    the player reported when it was a plain cube.
    """
    img = Img(16, 16)
    img.rect(0, 0, 16, 16, COPPER[1])
    field = wrap_noise(16, 16, 7, 41)
    for y in range(16):
        for x in range(16):
            if field[y][x] > 0.62:
                img.put(x, y, COPPER[2])
    img.rect(0, 4, 16, 1, COPPER[4])      # lengthwise highlight, so the wire reads as round
    img.rect(0, 5, 16, 4, COPPER[3])
    img.rect(0, 11, 16, 1, COPPER[0])     # underside shadow
    # Sheath bands wrapped across the run at intervals - the thing a bare pipe never has.
    for x in (2, 9):
        img.rect(x, 0, 3, 16, DARK_STEEL[1])
        img.rect(x, 4, 3, 1, DARK_STEEL[3])
        img.rect(x, 11, 3, 1, DARK_STEEL[0])
    return img


def tex_block_gas_port():
    """A flanged opening: bolt heads round a dark bore."""
    img = Img(16, 16)
    img.panel(0, 0, 16, 16, STEEL)
    img.rect(4, 4, 8, 8, DARK_STEEL[0])
    img.rect(5, 5, 6, 6, DARK_STEEL[1])
    img.rect(6, 6, 4, 4, DARK_STEEL[0])
    for bx, by in ((2, 2), (13, 2), (2, 13), (13, 13)):
        img.put(bx, by, STEEL[4])
        img.put(bx, by + 1 if by < 8 else by - 1, STEEL[0])
    return img


def tex_item_pry_bar(img):
    """Salvaged strut: a flattened, chisel-ended bar with a bend near the head.

    Read as a lever rather than a tool — no edge, no haft, just a length of
    structural member with one end worked flat.
    """
    # Shaft running corner to corner, so it reads as long rather than as a handle.
    for i in range(11):
        x, y = 3 + i, 13 - i
        img.put(x, y, STEEL[3] if i % 3 else STEEL[4])
        img.put(x + 1, y, STEEL[2])
        img.put(x, y + 1, STEEL[1])
    # The flattened prying end, wider and brighter where it is worn smooth.
    img.rect(1, 12, 3, 2, STEEL[4])
    img.rect(1, 14, 4, 1, STEEL[1])
    # The bent claw at the top.
    img.rect(13, 2, 2, 2, STEEL[3])
    img.put(15, 2, STEEL[4])
    img.put(12, 4, STEEL[1])


def powder(pal, seed):
    """A heaped pile: wider at the base, lit from the top-left."""
    def draw(img):
        field = wrap_noise(16, 16, 6, seed)
        for y in range(6, 15):
            half = min(6, 2 + (y - 5))          # the heap stops widening at the edges
            for x in range(max(0, 8 - half), min(16, 8 + half)):
                v = field[y][x]
                # Left of the crest catches the light, right of it falls away.
                shade = 3 if x < 8 else 1
                img.put(x, y, pal[min(4, shade + (1 if v > 0.62 else 0))])
        img.rect(3, 14, 10, 1, pal[0])          # contact shadow along the base
    return draw


def tex_item_seismic_probe(img):
    img.cylinder(7, 4, 3, 11, STEEL)        # shaft
    img.rect(7, 13, 3, 2, DARK_STEEL[1])    # spike
    img.put(8, 15, DARK_STEEL[0])
    img.panel(3, 1, 10, 5, DARK_STEEL)      # head unit
    screen(img, 5, 2, 6, 3, AMBER)






def tex_item_wire_snips(img):
    # Diagonal-cutter snips: a crossed X of blade and handle, not wire_cutters' single
    # wide jaw - this one takes a short length out of a run, not the whole circuit.
    grip = ramp((64, 56, 50))
    for i in range(6):
        x, y = 7 - i, 7 - i
        img.put(x, y, STEEL[3])
        img.put(x + 1, y, STEEL[2])
    img.put(1, 1, STEEL[4])
    img.put(0, 1, DARK_STEEL[1])
    for i in range(6):
        x, y = 8 + i, 7 - i
        img.put(x, y, STEEL[3])
        img.put(x - 1, y, STEEL[2])
    img.put(14, 1, STEEL[4])
    img.put(15, 1, DARK_STEEL[1])
    # Brass pivot pin, the one warm accent in an otherwise cold blade pair.
    img.put(7, 7, BRASS[3])
    img.put(8, 7, BRASS[2])
    img.put(7, 8, BRASS[1])
    img.put(8, 8, BRASS[1])
    # Left handle: down to a finger loop.
    for i in range(4):
        x, y = 6 - i, 8 + i
        img.put(x, y, grip[3])
    for (x, y) in [(1, 12), (2, 11), (3, 12), (2, 13)]:
        img.put(x, y, grip[2])
    img.put(2, 12, None)
    # Right handle: mirrored.
    for i in range(4):
        x, y = 9 + i, 8 + i
        img.put(x, y, grip[3])
    for (x, y) in [(14, 12), (13, 11), (12, 12), (13, 13)]:
        img.put(x, y, grip[2])
    img.put(13, 12, None)


def tex_item_striker(img):
    # A curved steel striker, held against a flint. The two have to overlap and the
    # sparks have to come off the contact point, or it reads as two loose objects.
    for i, x in enumerate(range(2, 13)):
        y = 11 - int(2.2 * math.sin(i / 10 * math.pi))     # gentle arc
        img.rect(x, y, 1, 3, DARK_STEEL[2])
        img.put(x, y, STEEL[4])
        img.put(x, y + 3, DARK_STEEL[0])

    img.panel(7, 3, 6, 5, ROCK)                            # flint, gripped above
    img.put(8, 4, ROCK[4])
    img.put(11, 6, ROCK[0])

    for (x, y, c) in [(12, 8, AMBER[4]), (13, 7, AMBER[3]),
                      (14, 9, AMBER[4]), (13, 10, AMBER[2])]:
        img.put(x, y, c)                                   # sparks off the contact


def tex_item_sealant_patch(img):
    img.panel(2, 4, 12, 8, ramp((186, 172, 128)))
    for i in range(3, 13, 2):                              # stitched edge
        img.put(i, 4, ramp((186, 172, 128))[0])
        img.put(i, 11, ramp((186, 172, 128))[0])
    img.rect(5, 7, 6, 2, ramp((150, 132, 96))[1])


def tex_item_latch_set(img):
    for i, y in enumerate((2, 7, 12)):
        img.panel(3, y, 10, 3, STEEL)
        img.rect(4, y + 1, 3, 1, BRASS[3])
        img.put(11, y + 1, DARK_STEEL[0])


def tex_item_calibrated_valve(img):
    img.cylinder(6, 6, 4, 4, DARK_STEEL)                   # body
    for (x, y) in [(7, 2), (7, 12), (2, 7), (12, 7)]:      # handwheel spokes
        img.rect(x, y, 2, 2, BRASS[3])
    img.rect(3, 7, 10, 2, BRASS[2])
    img.rect(7, 3, 2, 10, BRASS[2])
    img.rect(6, 6, 4, 1, BRASS[4])


def tex_item_insulation_weave(img):
    pal = ramp((168, 158, 140))
    for y in range(2, 14):
        for x in range(2, 14):
            over = ((x // 2) + (y // 2)) % 2 == 0          # basket weave
            img.put(x, y, pal[3] if over else pal[1])
    img.rect(2, 2, 12, 1, pal[4])
    img.rect(2, 13, 12, 1, pal[0])


def tex_item_electrode(pal):
    """A rod on a cross-bar handle — installed equipment, not consumed, so it reads as a
    tool rather than a lump of ore. The rod's own colour is the whole readout of what it
    is: the same palette the panel's own picture dips into the pool."""
    def draw(img):
        img.rect(7, 1, 2, 10, pal[2])
        img.rect(7, 1, 1, 10, pal[3])
        img.rect(4, 1, 8, 2, DARK_STEEL[2])        # cross-bar handle
        img.rect(4, 1, 8, 1, DARK_STEEL[3])
        img.rect(6, 11, 4, 3, pal[1])               # the tip, dipped and stained
        img.rect(6, 13, 4, 1, pal[0])
    return draw


def tex_item_salvaged_circuit(img):
    board = ramp((46, 92, 68))
    img.panel(2, 2, 12, 12, board)
    for (x, y, w, h) in [(4, 4, 5, 2), (10, 4, 2, 5), (4, 8, 2, 4), (7, 10, 5, 2)]:
        img.rect(x, y, w, h, BRASS[3])                     # traces
    img.rect(5, 6, 3, 3, (18, 18, 22))                     # chip
    img.rect(5, 6, 3, 1, (44, 44, 50))
    img.put(9, 12, COPPER[4])
    img.put(11, 6, COPPER[4])


def tex_item_data_cell(img):
    """A real digital manifest, not a bag of holding (design/data-cells.md): a compact cartridge
    with a small grid of indicator dots - a real index reading itself out, distinct from
    salvaged_circuit's own flat traces or the biomonitor's pulse line."""
    board = ramp((46, 92, 68))
    img.panel(3, 2, 10, 12, board)
    img.rect(4, 4, 8, 6, (18, 18, 22))
    for gy in range(5, 9):
        for gx in range(5, 12):
            if (gx + gy) % 3:
                img.put(gx, gy, (60, 220, 220))
    img.rect(5, 11, 6, 1, BRASS[3])
    img.put(6, 3, COPPER[4])
    img.put(10, 3, COPPER[4])


def tex_item_cell_compressor(img):
    """Applied by hand to a loaded data_cell, not crafted into one (design/data-cells.md §15): a
    small clamp squeezing a chip, reading as a tool you use rather than a part you install -
    distinct from tex_item_data_cell's own cartridge-with-dots shape."""
    metal = ramp((110, 116, 126))
    img.rect(3, 3, 10, 3, metal[3])
    img.rect(3, 10, 10, 3, metal[1])
    img.rect(6, 6, 4, 4, (18, 18, 22))
    img.put(7, 7, (60, 220, 220))
    img.put(8, 8, (60, 220, 220))
    img.rect(2, 2, 1, 2, BRASS[2])
    img.rect(13, 2, 1, 2, BRASS[2])
    img.rect(2, 11, 1, 2, BRASS[2])
    img.rect(13, 11, 1, 2, BRASS[2])


def tex_item_basic_biomonitor_chip(img):
    """The ladder's first rung (design/biomonitor-chips.md): a small board with a pulse trace
    across it, not the flat traces salvaged_circuit already owns - the one glance that says
    'this reads a body', not 'this reads a wire'."""
    board = ramp((46, 92, 68))
    img.panel(2, 2, 12, 12, board)
    for x, y in [(4, 9), (5, 7), (6, 11), (7, 5), (8, 11), (9, 8), (10, 9), (11, 8)]:
        img.put(x, y, (150, 240, 190))
    img.rect(5, 4, 3, 2, (18, 18, 22))
    img.put(11, 12, COPPER[4])


def tex_item_pathogen_analyzer_chip(img):
    """One tier up from the basic chip: the same board family, a cooler violet rather than
    green (a different instrument, not a recolour of the same one), and a small scan ring in
    place of the pulse trace - the sample stage a real analyzer needs to hold something under."""
    board = ramp((70, 58, 96))
    img.panel(2, 2, 12, 12, board)
    img.rect(6, 6, 4, 4, (24, 20, 30))
    img.put(6, 6, (190, 150, 235))
    img.put(9, 6, (190, 150, 235))
    img.put(6, 9, (190, 150, 235))
    img.put(9, 9, (190, 150, 235))
    img.rect(4, 4, 2, 1, BRASS[3])
    img.put(11, 12, COPPER[4])


def tex_asterium_block():
    """Nine grains compressed solid - a dense dark base with the same astra-blue glowing flecks
    the grains themselves show, now packed tight rather than heaped loose."""
    img = Img(16, 16)
    stone(img, ramp((48, 46, 58), spread=0.3), 251, octaves=(3, 6), contrast=0.7)
    inclusions(img, ASTRA_GLOW, 257, 0.14, cluster=False)
    img.rect(0, 0, 16, 1, (74, 72, 86))
    img.rect(0, 15, 16, 1, (28, 26, 36))
    return img


def tex_astra_altar():
    """A hull-plate housing (the same panel/rivet family every machine in this mod shares) with a
    single lit astra-blue socket at centre - where a real future model would seat the live draw's
    own glow, per design/astra-ritual-grammar.md's own "the beautiful thing is the gauge" rule,
    even though this leaf's own block is a plain cube on every face (rule 8: named, not hidden)."""
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, STEEL[2], STEEL[3], 0.28)
    img.rect(0, 0, 16, 1, STEEL[4])
    img.rect(0, 15, 16, 1, STEEL[0])
    rivets(img, STEEL)
    screen(img, 6, 6, 4, 4, ASTRA_GLOW)
    return img


def tex_metal_rich_ore():
    """A native-metal seam: bright metallic blebs, not oxide specks.

    Drawn markedly lighter than either the host rock or the hematite, because this is
    the block a player is hunting for and it has to be recognisable across a cave at
    torchlight. Native metal really does look like this — meteoric iron is shiny.
    """
    img = Img(16, 16)
    stone(img, ROCK, 11)
    inclusions(img, ramp((196, 200, 208), spread=0.5), 37, 0.2)
    return img


def tex_crusher_side():
    def detail(img):
        # The jaws: two angled plates with the gap between them.
        for i in range(6):
            img.rect(3 + i, 3 + i, 2, 1, STEEL[3])
            img.rect(11 - i, 3 + i, 2, 1, STEEL[2])
        img.rect(6, 9, 4, 2, DARK_STEEL[0])          # discharge throat
        img.panel(2, 11, 12, 3, STEEL)               # frame rail
        img.rect(12, 5, 2, 5, BRASS[2])              # handle boss
        img.put(13, 4, BRASS[4])
    return machine_face(detail)


def tex_separator_side():
    def detail(img):
        # The drum, seen end-on, with pole pieces around it.
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 6.5)
                if 3.5 <= d <= 5:
                    img.put(x, y, STEEL[3] if (x + y) % 3 else STEEL[1])
                elif d < 3.5:
                    img.put(x, y, DARK_STEEL[1] if (x + y) % 2 else DARK_STEEL[2])
        img.rect(6, 5, 4, 3, BRASS[2])               # pole piece
        img.rect(6, 5, 4, 1, BRASS[4])
        img.panel(2, 12, 12, 3, STEEL)               # splitter chute
        img.rect(7, 12, 2, 3, DARK_STEEL[0])         # the divide between streams
    return machine_face(detail)


def tex_winnowing_table_side():
    """A shallow deck with a perforated floor and a lip the lights blow over.

    Deliberately not another drum: the magnet is a machine that *pulls*, this one is a
    machine that *lifts*, and the face has to say which is which from the hotbar.
    """
    def detail(img):
        img.panel(1, 6, 14, 7, STEEL)                 # the deck
        # Perforated plenum floor: the gas comes up through it, so it is a grid of holes.
        for y in range(8, 12, 2):
            for x in range(3, 14, 2):
                img.put(x, y, DARK_STEEL[0])
                img.put(x, y + 1, DARK_STEEL[2])
        img.rect(1, 6, 14, 1, STEEL[4])               # lit top edge of the deck
        img.rect(13, 4, 2, 3, BRASS[2])               # the overflow lip
        img.put(14, 4, BRASS[4])
        # Rising gas, drawn as three short plumes so the direction is unmistakable.
        for x in (4, 7, 10):
            img.put(x, 4, STEEL[4])
            img.put(x, 3, STEEL[3])
            img.put(x, 2, STEEL[2])
        img.panel(2, 13, 12, 2, DARK_STEEL)           # the collection tray
    return machine_face(detail)


def tex_cargo_crate_side():
    """A plate box with corner brackets and banding — freight, not furniture.

    Full-bleed to the edges on purpose: this block is airtight and can be built into a
    hull, so anything that read as a lid or a gap would be telling the player it leaks.
    """
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, STEEL[1], STEEL[2], 0.5)
    # Corner brackets, the way a shipping case is reinforced where it gets dropped.
    for cx, cy in ((0, 0), (11, 0), (0, 11), (11, 11)):
        img.panel(cx, cy, 5, 5, DARK_STEEL)
    # Banding across the middle of each face, lit from the top-left like everything else.
    img.rect(0, 7, 16, 2, DARK_STEEL[1])
    img.rect(0, 7, 16, 1, STEEL[4])
    img.rect(7, 0, 2, 16, DARK_STEEL[1])
    img.rect(7, 0, 1, 16, STEEL[4])
    # A stencilled mass marking, because real freight carries one.
    img.rect(3, 10, 1, 3, BRASS[3])
    img.rect(5, 10, 1, 3, BRASS[3])
    img.rect(3, 10, 3, 1, BRASS[4])
    img.rect(0, 0, 16, 1, STEEL[4])
    img.rect(0, 15, 16, 1, STEEL[0])
    return img


def tex_cargo_crate_top():
    """The lid: the same box seen from above, with lifting eyes at the corners."""
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, STEEL[1], STEEL[2], 0.5)
    img.panel(2, 2, 12, 12, STEEL, bias=0.35)
    for cx, cy in ((3, 3), (12, 3), (3, 12), (12, 12)):
        img.rect(cx, cy, 1, 1, BRASS[3])
    img.rect(0, 0, 16, 1, STEEL[4])
    img.rect(0, 15, 16, 1, STEEL[0])
    return img


def tex_item_crushed_ore(img):
    """Coarse grit rather than a smooth heap: it is broken rock, not powder."""
    field = wrap_noise(16, 16, 7, 101)
    for y in range(7, 15):
        half = min(6, 2 + (y - 6))
        for x in range(max(0, 8 - half), min(16, 8 + half)):
            v = field[y][x]
            base = ROCK[3] if x < 8 else ROCK[1]
            img.put(x, y, ROCK[4] if v > 0.72 else base)
    img.rect(3, 14, 10, 1, ROCK[0])


def tex_item_grains(img):
    """Loose metallic grains, each with a highlight, spilling into a low pile."""
    for (x, y, big) in [(5, 8, True), (8, 7, False), (10, 9, True), (4, 11, False),
                        (7, 11, True), (10, 12, False), (6, 13, False), (9, 13, True)]:
        size = 2 if big else 1
        img.rect(x, y, size + 1, size + 1, STEEL[2])
        img.put(x, y, STEEL[4])
        img.put(x + size, y + size, STEEL[0])
    img.rect(4, 14, 8, 1, STEEL[0])


def tex_item_platinum_grains(img):
    """The same pile shape as tex_item_grains, in far fewer, far brighter pieces - a trace
    find beside a bulk one, not a recolour of it."""
    for (x, y, big) in [(7, 9, True), (5, 11, False), (9, 12, False), (8, 13, True)]:
        size = 2 if big else 1
        img.rect(x, y, size + 1, size + 1, PLATINUM_PAL[2])
        img.put(x, y, PLATINUM_PAL[4])
        img.put(x + size, y + size, PLATINUM_PAL[0])
    img.rect(6, 14, 5, 1, PLATINUM_PAL[0])


def tex_item_slag(img):
    """Real furnace slag: a glassy, once-molten chunk, not ground grit or dull spoil.
    Same broken-rock silhouette as crushed ore, but with a hard glass highlight where
    the cooled melt caught the light - the one detail that marks it as having been liquid."""
    field = wrap_noise(16, 16, 7, 211)
    pal = ramp((96, 92, 88), spread=0.32)
    for y in range(7, 15):
        half = min(6, 2 + (y - 6))
        for x in range(max(0, 8 - half), min(16, 8 + half)):
            v = field[y][x]
            base = pal[3] if x < 8 else pal[1]
            img.put(x, y, pal[4] if v > 0.72 else base)
    img.put(6, 9, (222, 220, 216))
    img.put(9, 8, (200, 198, 194))
    img.rect(3, 14, 10, 1, pal[0])


def tex_item_gypsum(img):
    """Real gypsum: a pale, chalky-white chunk, not glassy like slag - it never melted, it was
    digested. Same broken-rock silhouette as slag, recoloured to real CaSO4's own dull white."""
    field = wrap_noise(16, 16, 7, 349)
    pal = ramp((222, 216, 204), spread=0.22)
    for y in range(7, 15):
        half = min(6, 2 + (y - 6))
        for x in range(max(0, 8 - half), min(16, 8 + half)):
            v = field[y][x]
            base = pal[3] if x < 8 else pal[1]
            img.put(x, y, pal[4] if v > 0.72 else base)
    img.rect(3, 14, 10, 1, pal[0])


def tex_item_tailings(img):
    """Spoil: dull, fine, and visibly not worth anything."""
    field = wrap_noise(16, 16, 5, 137)
    pal = ramp((92, 88, 82), spread=0.3)
    for y in range(9, 15):
        half = min(7, 3 + (y - 8))
        for x in range(max(0, 8 - half), min(16, 8 + half)):
            img.put(x, y, pal[3] if field[y][x] > 0.55 else pal[1])
    img.rect(2, 14, 12, 1, pal[0])


def tex_forge_side():
    def detail(img):
        img.panel(2, 2, 12, 5, STEEL)                # anvil face, worked flat
        img.rect(3, 3, 10, 1, STEEL[4])
        # The hammer resting against it: the only tool in this whole process.
        img.rect(11, 7, 2, 6, ramp((122, 104, 82))[2])
        img.rect(9, 7, 5, 2, DARK_STEEL[2])
        img.rect(9, 7, 5, 1, DARK_STEEL[3])
        img.dither(2, 10, 6, 4, DARK_STEEL[1], DARK_STEEL[2], 0.4)   # stone base
    return machine_face(detail)


def tex_electrolysis_cell():
    # createTrivialCube uses this one texture on all six faces (matching the refiner and
    # the fluidized bed one bench over), so the viewport reads whichever way the block
    # is placed rather than only from the front.
    def detail(img):
        # A glass viewport onto the melt: dark glass, the molten glow underneath, and a
        # bright meniscus where it catches the light — the same "lit readout" shape
        # screen() already establishes, at the pool's own warm colour rather than a
        # display's cool one.
        img.rect(3, 3, 10, 9, (14, 12, 12))
        img.dither(4, 5, 8, 6, MOLTEN[1], MOLTEN[2], 0.4)
        img.rect(4, 5, 8, 1, MOLTEN[4])
        img.rect(4, 10, 8, 1, MOLTEN[0])
        # The electrode, dipped in from the top edge of the viewport — steel, since the
        # texture cannot know which one is installed and the panel's own picture is
        # where that colour actually lives.
        img.rect(7, 1, 2, 5, STEEL[2])
        img.rect(7, 1, 1, 5, STEEL[3])
        # Terminal studs low on the housing, matching every other worked machine's own
        # strip so the kit reads as one family.
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_downs_cell():
    # A hot amber melt like the electrolysis cell's own, but with a sickly yellow-green cast
    # along the top of the viewport - real chlorine gas collecting under the lid, the one
    # visual tell that separates this cell from every other molten bath in the kit.
    def detail(img):
        img.rect(4, 3, 8, 10, (58, 40, 14))
        img.rect(4, 3, 8, 1, (150, 176, 70))
        img.rect(5, 4, 6, 8, (28, 18, 6))
        for i, (x, y) in enumerate([(6, 10), (8, 9), (7, 7), (9, 8), (6, 6)]):
            shade = [(214, 130, 40), (240, 168, 60), (255, 210, 110)][i % 3]
            img.put(x, y, shade)
        for (x, y) in [(6, 4), (8, 4), (7, 5)]:
            img.put(x, y, (204, 224, 96))
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_sls_printer():
    # createTrivialCube uses this one texture on all six faces, matching the electrolysis
    # cell and every other worked machine in this kit.
    def detail(img):
        # A dark optics housing with a small red laser aperture - the one warm point of
        # light on an otherwise cold, precise instrument.
        img.rect(3, 3, 10, 9, (16, 17, 20))
        img.rect(6, 6, 4, 4, (34, 10, 8))
        img.rect(7, 7, 2, 2, (214, 54, 40))
        img.put(7, 7, (255, 140, 110))
        # A thin strip of the process plane's own palette along the bottom of the
        # viewport - green in the middle, cooling to blue on one side and warming to red
        # on the other, so the housing itself hints at the plane the panel draws.
        for i, colour in enumerate([(58, 90, 120), (58, 90, 120), (40, 110, 60),
                                     (40, 130, 70), (40, 110, 60), (176, 90, 40),
                                     (176, 90, 40), (140, 50, 46)]):
            img.rect(4 + i, 11, 1, 1, colour)
        # Terminal studs, matching the kit's own shared strip.
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_cracking_tower():
    # A tall reaction vessel: the cracked charge reads as a hot coal-bright slit behind
    # a narrow sight-glass, everything else in the machine kit's own cold steel - the
    # one machine in this pair that runs hot.
    def detail(img):
        img.rect(5, 2, 6, 12, DARK_STEEL[1])
        img.rect(5, 2, 6, 1, DARK_STEEL[3])
        img.rect(6, 4, 4, 7, (28, 14, 8))
        for i, y in enumerate((9, 10, 11)):
            img.rect(6, y, 4, 1, (176 - i * 24, 70 - i * 14, 30))
        img.rect(7, 8, 2, 2, (214, 84, 30))
        img.put(7, 8, (255, 160, 100))
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_polymerizer():
    # A reaction vessel too, but cool rather than hot: the polymer melt behind the
    # glass is a milky swirl, nothing glowing - the contrast with the tower one bench
    # over is the whole point (design/petrochemicals.md §2).
    def detail(img):
        img.rect(4, 3, 8, 10, DARK_STEEL[1])
        img.rect(4, 3, 8, 1, DARK_STEEL[3])
        img.rect(5, 4, 6, 8, (58, 64, 70))
        for (x, y, c) in [(6, 6, (214, 216, 220)), (8, 5, (196, 198, 204)),
                          (7, 9, (224, 226, 230)), (9, 8, (186, 188, 194)),
                          (6, 10, (206, 208, 214))]:
            img.rect(x, y, 2, 2, c)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_water_electrolyzer():
    # Two electrode plates in a blue-tinted cell, bubbles rising off each - hydrogen's
    # stream wider than oxygen's, a real 2:1 ratio even in the picture.
    def detail(img):
        img.rect(3, 3, 10, 10, (24, 46, 66))
        img.rect(3, 3, 10, 1, (40, 70, 96))
        img.rect(5, 4, 1, 8, DARK_STEEL[3])
        img.rect(10, 4, 1, 8, DARK_STEEL[3])
        for (x, y) in [(6, 9), (6, 7), (6, 5), (7, 8), (7, 6)]:
            img.put(x, y, (150, 200, 230))
        for (x, y) in [(9, 8), (9, 6)]:
            img.put(x, y, (150, 200, 230))
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_sabatier_reactor():
    # A warm catalyst bed - amber rather than the tower's coal-red or the polymerizer's
    # cool white, so the three reaction vessels in this kit read apart at a glance.
    def detail(img):
        img.rect(4, 3, 8, 10, DARK_STEEL[1])
        img.rect(4, 3, 8, 1, DARK_STEEL[3])
        img.rect(5, 4, 6, 8, (46, 32, 16))
        for i, (x, y) in enumerate([(6, 10), (8, 9), (7, 7), (9, 6), (6, 5), (9, 11)]):
            shade = [(120, 80, 30), (168, 112, 46), (206, 146, 66)][i % 3]
            img.put(x, y, shade)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_exercise_equipment():
    # A resistance frame with a weight stack visible through the housing - real
    # countermeasure gear reads as mechanical load, not electronics, so this is the
    # kit's own steel rather than the reactors' warm interiors.
    def detail(img):
        img.rect(4, 2, 8, 11, DARK_STEEL[1])
        img.rect(4, 2, 8, 1, DARK_STEEL[3])
        for i, y in enumerate(range(3, 12, 2)):
            shade = STEEL[3] if i % 2 == 0 else STEEL[2]
            img.rect(5, y, 6, 1, shade)
        img.rect(5, 3, 6, 1, STEEL[4])
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_bosch_reactor():
    # Sooty, not glowing: real Bosch reactors deposit carbon as dark flakes on the
    # catalyst bed, rust-brown iron rather than nickel's grey or the tower's coal-red.
    def detail(img):
        img.rect(4, 3, 8, 10, DARK_STEEL[1])
        img.rect(4, 3, 8, 1, DARK_STEEL[3])
        img.rect(5, 4, 6, 8, (28, 26, 24))
        for i, (x, y) in enumerate([(6, 10), (8, 9), (7, 6), (9, 7), (6, 5)]):
            shade = [(12, 11, 10), (46, 42, 38), (74, 40, 26)][i % 3]
            img.put(x, y, shade)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_troilite_roaster():
    # A rust-red roasting chamber: the ore glows through the wall as it oxidizes, a
    # sulfurous yellow-green haze rising off the vent - the sulfur chain's own machine,
    # reading apart from the loop's blue/amber/sooty trio next to it.
    def detail(img):
        img.rect(4, 3, 8, 10, (58, 22, 16))
        img.rect(4, 3, 8, 1, (86, 34, 22))
        img.rect(5, 4, 6, 8, (30, 12, 8))
        for i, (x, y) in enumerate([(6, 10), (8, 9), (7, 7), (9, 8), (6, 6)]):
            shade = [(214, 90, 40), (240, 140, 40), (255, 190, 90)][i % 3]
            img.put(x, y, shade)
        for (x, y) in [(6, 4), (8, 4), (7, 3)]:
            img.put(x, y, (196, 214, 92))
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_algae_bioreactor():
    # A real algae slurry under real LED light, not fire or molten glow - cool green-white,
    # distinct from every other lit viewport in the mod (the roaster's orange-red, the
    # graphitizer's white-hot, the acid plant's sulfur-yellow).
    def detail(img):
        img.rect(4, 3, 8, 10, (18, 40, 22))
        img.rect(4, 3, 8, 1, (28, 58, 32))
        img.rect(5, 4, 6, 8, (10, 26, 14))
        for i, (x, y) in enumerate([(6, 10), (8, 9), (7, 6), (9, 7), (6, 5), (7, 8)]):
            shade = [(70, 168, 84), (120, 214, 120), (210, 240, 200)][i % 3]
            img.put(x, y, shade)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_graphitizer():
    # White-hot, not orange: real Acheson graphitization runs roughly a thousand degrees
    # hotter than the roaster's own oxidation glow one bench over, and a real blackbody
    # that hot reads yellow-white shading to blue-white at its own core, not red.
    def detail(img):
        img.rect(4, 3, 8, 10, (40, 38, 40))
        img.rect(4, 3, 8, 1, (60, 58, 60))
        img.rect(5, 4, 6, 8, (18, 16, 18))
        for i, (x, y) in enumerate([(6, 10), (8, 9), (7, 6), (9, 7), (6, 5), (7, 8)]):
            shade = [(255, 236, 190), (255, 250, 240), (210, 226, 255)][i % 3]
            img.put(x, y, shade)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_anaerobic_digester():
    # Dark and sealed, not lit - real anaerobic digestion happens in total darkness, the one
    # machine in this whole family whose own real chemistry needs no light at all. A murky
    # sludge-brown viewport with a dim bubble or two, not a bright glow.
    def detail(img):
        img.rect(4, 3, 8, 10, (46, 38, 24))
        img.rect(4, 3, 8, 1, (60, 50, 32))
        img.rect(5, 4, 6, 8, (24, 20, 12))
        for i, (x, y) in enumerate([(6, 10), (8, 9), (7, 6), (9, 7), (6, 5), (7, 8)]):
            shade = [(70, 60, 36), (94, 82, 50), (58, 50, 30)][i % 3]
            img.put(x, y, shade)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_sulfuric_acid_plant():
    # A pale sulfur-yellow converter tower: the catalyst bed glows faint amber through a
    # sight-glass, with a hazard-brass trim distinct from the roaster's rust-red walls one
    # bench over - the sulfur chain's own second machine, reading as a pair with it.
    def detail(img):
        img.rect(4, 3, 8, 10, (150, 132, 40))
        img.rect(4, 3, 8, 1, (186, 166, 62))
        img.rect(5, 4, 6, 8, (54, 44, 14))
        for i, (x, y) in enumerate([(6, 10), (8, 9), (7, 7), (9, 8), (6, 6)]):
            shade = [(168, 116, 42), (206, 150, 60), (236, 190, 96)][i % 3]
            img.put(x, y, shade)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_heavy_water_cell():
    # A deeper, colder cousin of the plain electrolyzer's blue cell: violet-indigo rather than
    # sky-blue, since what leaves this one is not the reaction's gas but the water itself, one
    # isotope fraction further along. A bright cyan-white core reads as the live purity gauge
    # rather than the electrolyzer's own rising bubbles - a stage advances, it does not bubble.
    def detail(img):
        img.rect(3, 3, 10, 10, (34, 26, 62))
        img.rect(3, 3, 10, 1, (54, 42, 92))
        img.rect(5, 4, 1, 8, DARK_STEEL[3])
        img.rect(10, 4, 1, 8, DARK_STEEL[3])
        img.rect(7, 6, 2, 5, (40, 30, 74))
        for (x, y) in [(7, 10), (8, 9), (7, 8), (8, 7), (7, 6)]:
            img.put(x, y, (140, 210, 232))
        img.put(7, 9, (220, 250, 255))
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_titanium_cell():
    # A violet-white glow through a dark cell wall: molten CaCl2 at 900C, distinct from the
    # blue electrolyzer and the indigo heavy-water cell one bench over - this one runs hottest.
    def detail(img):
        img.rect(4, 3, 8, 10, (44, 30, 54))
        img.rect(4, 3, 8, 1, (70, 48, 84))
        img.rect(5, 4, 6, 8, (24, 16, 30))
        for i, (x, y) in enumerate([(6, 10), (8, 9), (7, 7), (9, 8), (6, 6), (8, 5)]):
            shade = [(196, 150, 214), (224, 186, 236), (246, 220, 250)][i % 3]
            img.put(x, y, shade)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_zone_refiner():
    # Unlike every sibling cell's whole molten pool, zone refining heats only a thin travelling
    # band along an otherwise cool silicon rod - the housing stays dark, a pale rod runs down
    # the middle, and one narrow bright zone crosses it: the real visual signature that sets this
    # machine apart from a bath of melt (design/halogens.md §9-10).
    def detail(img):
        img.rect(4, 3, 8, 10, (28, 28, 30))
        img.rect(6, 3, 4, 10, (150, 150, 156))
        img.rect(7, 3, 2, 10, (188, 188, 194))
        img.rect(5, 7, 6, 2, (255, 224, 150))
        img.rect(5, 7, 6, 1, (255, 250, 230))
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_hf_digester():
    # A kiln, not a melt pool: real HF digestion is endothermic (design/halogens.md §15.2), so
    # the viewport reads as glowing slits in a grate rather than the smooth molten surface every
    # sibling cell shows - a pale haze along the top stands for HF vapor above the mix.
    def detail(img):
        img.rect(4, 3, 8, 10, (40, 26, 20))
        img.rect(4, 3, 8, 1, (200, 220, 224))
        for gy in (5, 7, 9, 11):
            img.rect(5, gy, 6, 1, (230, 120, 40))
        img.put(6, 7, (255, 190, 110))
        img.put(9, 9, (255, 190, 110))
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_cleanroom_controller():
    # A real HEPA intake, not a viewport: a fine grille (the filter element) over a housing
    # that stays cool and pale rather than glowing, since this machine's whole point is that
    # nothing inside it burns (design/halogens.md §33) - a pale blue "positive pressure" gauge
    # sets it apart from the scrubber's own green charge bar.
    def detail(img):
        grille(img, 3, 3, 10, 7, STEEL, step=2)
        img.panel(3, 11, 10, 3, STEEL)
        img.rect(4, 12, 6, 1, (150, 210, 255))
    return machine_face(detail)


def tex_etch_station():
    # A shallow liquid bath, not a viewport into fire or a grille (design/halogens.md §42): a
    # pale, near-colourless HF fill under a wafer's own real disc shape, half submerged -
    # visually distinct from every glowing/molten sibling cell, because nothing here is hot.
    def detail(img):
        img.rect(3, 4, 10, 8, (28, 28, 30))
        img.rect(4, 6, 8, 5, (206, 220, 224))
        img.rect(4, 6, 8, 1, (230, 240, 242))
        img.rect(6, 5, 4, 2, (70, 86, 110))
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_storage_frame():
    """A lattice, not a plate: real shelving/racking framework rather than hull_plate's solid
    seam-and-rivet panel - the buildable shell design/data-cells.md counts as connected
    structure around a storage_drive, so it should read as something to build *with*."""
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, DARK_STEEL[1], DARK_STEEL[2], 0.3)
    img.rect(0, 0, 16, 1, STEEL[3])
    img.rect(0, 15, 16, 1, DARK_STEEL[0])
    img.rect(0, 0, 1, 16, STEEL[3])
    img.rect(15, 0, 1, 16, DARK_STEEL[0])
    for i in range(16):
        img.put(i, i, STEEL[4])
        img.put(15 - i, i, STEEL[4])
    return img


def tex_storage_drive():
    """Where real data_cell items go in: a coarse, inset slot grid on the machine kit's own
    housing - distinct from tex_item_data_cell's own fine dot-grid readout by reading as real
    slots rather than a display (design/data-cells.md §9)."""
    def detail(img):
        img.rect(3, 3, 10, 9, (28, 28, 32))
        for gy in (4, 7, 10):
            for gx in (4, 7, 10):
                img.rect(gx, gy, 2, 2, (60, 90, 110))
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_storage_terminal():
    """The real browsing screen (design/data-cells.md §12): a lit list of rows, not a slot grid
    or a dot matrix - the one block in this family that reads as a display you scroll rather
    than a container you open."""
    def detail(img):
        img.rect(2, 2, 12, 11, (12, 16, 18))
        for i, gy in enumerate(range(3, 12, 2)):
            shade = (70, 210, 210) if i % 2 == 0 else (40, 150, 160)
            img.rect(3, gy, 10, 1, shade)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_induction_furnace():
    # A bright orange-white glow through the wall, hotter and whiter than the roaster's rust-red
    # or the electrolyzer's cool blue - this one is a real melt, not a reaction bath.
    def detail(img):
        img.rect(4, 3, 8, 10, (60, 34, 12))
        img.rect(4, 3, 8, 1, (92, 54, 20))
        img.rect(5, 4, 6, 8, (34, 18, 6))
        for i, (x, y) in enumerate([(6, 10), (8, 9), (7, 7), (9, 8), (6, 6), (8, 5), (7, 11)]):
            shade = [(224, 120, 30), (250, 168, 60), (255, 224, 150)][i % 3]
            img.put(x, y, shade)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_iron_smelter():
    # Real slag floats on real molten iron - lower density, same as a real blast furnace tap.
    # A visible two-layer melt is the one detail that tells this furnace apart from the
    # induction furnace's own uniform orange-white glow: this one is genuinely fluxed.
    def detail(img):
        img.rect(4, 3, 8, 10, (60, 34, 12))
        img.rect(4, 3, 8, 1, (92, 54, 20))
        # The slag layer: pale, dull, floating on top of the melt.
        img.rect(5, 4, 6, 3, (168, 156, 138))
        img.rect(5, 4, 6, 1, (196, 186, 168))
        for x, y in [(6, 5), (8, 6), (7, 4)]:
            img.put(x, y, (140, 128, 110))
        # The iron layer beneath it: hot, bright, the real melt.
        img.rect(5, 7, 6, 5, (34, 18, 6))
        for i, (x, y) in enumerate([(6, 10), (8, 9), (7, 11), (9, 8), (6, 8)]):
            shade = [(224, 120, 30), (250, 168, 60), (255, 224, 150)][i % 3]
            img.put(x, y, shade)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_vr_simulation_pod():
    # A holographic grid, not a melt or a glow through glass - every other machine's window shows
    # a real physical reaction; this one shows a projected simulation, cyan and violet rather than
    # anyone's version of hot metal.
    def detail(img):
        img.rect(3, 3, 10, 10, (10, 8, 20))
        for x in range(4, 13, 3):
            img.rect(x, 3, 1, 10, (40, 60, 90))
        for y in range(4, 13, 3):
            img.rect(3, y, 10, 1, (40, 60, 90))
        for x, y in [(6, 6), (9, 9), (7, 10), (10, 5)]:
            img.put(x, y, (140, 220, 235))
        img.put(8, 7, (200, 140, 235))
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_acoustic_foam():
    # An egg-crate foam panel: rows of soft wedges, a real interior wall covering
    # rather than a machine (design/petrochemicals.md §3 - no dampening physics yet,
    # but the block itself is genuine content).
    FOAM = ramp((94, 92, 96), spread=0.32)
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, FOAM[1], FOAM[2], 0.3)
    for row in range(4):
        y = row * 4
        for col in range(4):
            x = col * 4
            shade = FOAM[3] if (row + col) % 2 == 0 else FOAM[2]
            img.rect(x + 1, y + 1, 2, 2, shade)
            img.put(x + 1, y + 1, FOAM[4])
            img.put(x + 2, y + 2, FOAM[0])
    return img


def tex_paraffin_thermal_mass():
    # Poured wax, not machined metal: horizontal drip lines the way tex_packed_tailings
    # reads as rammed courses rather than natural rock - a real, if plain, cast block.
    WAX = ramp((224, 208, 168), spread=0.3)
    img = Img(16, 16)
    img.rect(0, 0, 16, 16, WAX[2])
    img.dither(0, 0, 16, 16, WAX[2], WAX[1], 0.35)
    for y in range(2, 14, 3):
        img.rect(1, y, 14, 1, WAX[0])
        img.rect(1, y + 1, 14, 1, WAX[3])
    img.rect(0, 0, 16, 1, WAX[4])
    return img


def tex_rtg():
    """A radioisotope generator: black/amber hazard stripes on the housing (this mod's one
    explicit warning-stripe machine, because unlike every reaction cell this one is dangerous
    even switched off), a warm glow through a small window standing in for the isotope core's
    own heat."""
    def detail(img):
        img.rect(3, 2, 10, 12, DARK_STEEL[1])
        for i, x in enumerate(range(2, 14, 2)):
            stripe = (40, 32, 8) if i % 2 == 0 else AMBER[3]
            img.rect(x, 1, 2, 1, stripe)
            img.rect(x, 14, 2, 1, stripe)
        img.rect(5, 5, 6, 6, (24, 14, 4))
        for i, (x, y) in enumerate([(7, 8), (8, 7), (6, 7), (8, 9), (7, 6)]):
            shade = [AMBER[2], AMBER[3], AMBER[4]][i % 3]
            img.put(x, y, shade)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_cryo_tank():
    """A dewar: the same welded-cylinder vessel language as {@link tex_block_gas_tank}, but
    frosted — a real vacuum-jacketed cryogenic tank rimes over in service, which is how anyone
    who has stood next to one tells it apart from an ordinary gas cylinder before reading a
    single gauge."""
    img = Img(16, 16)
    img.rect(0, 0, 16, 16, DARK_STEEL[1])
    img.cylinder(1, 0, 14, 16, STEEL)
    for y in (2, 8, 13):                  # retaining bands
        img.rect(1, y, 14, 1, DARK_STEEL[0])
        img.rect(1, y + 1, 14, 1, STEEL[4])
    img.rect(0, 0, 1, 16, DARK_STEEL[0])
    img.rect(15, 0, 1, 16, DARK_STEEL[0])
    img.dither(2, 1, 12, 6, FROST[4], STEEL[3], 0.5)   # rime frost, heaviest near the top
    img.rect(6, 7, 4, 3, DARK_STEEL[1])                # a small gauge boss
    img.put(7, 8, FROST[4])
    img.put(8, 8, FROST[2])
    return img


def tex_cryo_cooler():
    """A Stirling cryocooler: the shared machine housing, cold-blue through the cold-head
    window rather than the electrolysis family's warm molten glow — the one machine in the mod
    that runs toward absolute zero instead of away from it."""
    def detail(img):
        img.rect(4, 3, 8, 10, (28, 34, 42))
        img.rect(4, 3, 8, 1, (46, 54, 64))
        img.rect(5, 4, 6, 8, (14, 18, 24))
        for i, (x, y) in enumerate([(6, 10), (8, 9), (7, 7), (9, 8), (6, 6), (8, 5)]):
            shade = [FROST[2], FROST[3], FROST[4]][i % 3]
            img.put(x, y, shade)
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_freeze_dryer():
    """Rehydrated silicate freezing solid behind a frosted viewport — pale and matte rather than
    glowing, since nothing here burns: the whole process is cold and vacuum, not heat."""
    def detail(img):
        img.rect(3, 3, 10, 10, (52, 62, 70))
        img.rect(3, 3, 10, 1, (74, 86, 96))
        img.dither(4, 4, 8, 8, (30, 38, 46), (44, 54, 62), 0.5)
        for (x, y) in [(6, 6), (9, 6), (6, 9), (9, 9), (7, 7), (8, 8)]:
            img.put(x, y, FROST[4])
        img.rect(3, 13, 2, 2, BRASS[2])
        img.rect(11, 13, 2, 2, BRASS[2])
    return machine_face(detail)


def tex_sleeping_bag():
    # Seen from above: a quilted bag, blue shell and an orange collar - a real bedroll
    # colour scheme, not decoration for its own sake.
    SHELL = ramp((58, 92, 130), spread=0.3)
    TRIM = ramp((188, 96, 44), spread=0.3)
    img = Img(16, 16)
    img.rect(0, 0, 16, 16, SHELL[1])
    img.dither(1, 3, 14, 11, SHELL[1], SHELL[2], 0.4)
    for y in range(3, 14, 3):
        img.rect(1, y, 14, 1, SHELL[0])
    img.rect(0, 0, 16, 3, TRIM[2])
    img.rect(0, 0, 16, 1, TRIM[3])
    img.rect(0, 2, 16, 1, TRIM[0])
    img.rect(6, 0, 4, 3, DARK_STEEL[1])  # the zip pull, folded back
    return img


def tex_lbnp_sleeping_bag():
    # Seen from above: the same quilted bag shell, but a real medical device rather than
    # plain bedding - a teal shell (clinical, not cozy) and a real pressure line running
    # to a pump unit at the foot end, not a zip pull.
    SHELL = ramp((44, 118, 118), spread=0.3)
    TUBE = ramp((188, 96, 44), spread=0.3)
    img = Img(16, 16)
    img.rect(0, 0, 16, 16, SHELL[1])
    img.dither(1, 3, 14, 11, SHELL[1], SHELL[2], 0.4)
    for y in range(3, 14, 3):
        img.rect(1, y, 14, 1, SHELL[0])
    img.rect(0, 0, 16, 3, DARK_STEEL[1])  # the pump housing, foot end
    img.rect(0, 0, 16, 1, DARK_STEEL[3])
    img.rect(6, 1, 4, 1, DARK_STEEL[3])  # the gauge
    img.rect(7, 3, 2, 11, TUBE[2])  # the pressure line running the bag's own length
    img.rect(7, 3, 1, 11, TUBE[3])
    return img


def tex_item_mylar(img):
    # A folded reflective sheet: sharp highlight, sharp shadow - metallised film, not
    # cloth.
    SILVER = ramp((198, 202, 208), spread=0.5)
    img.rect(2, 3, 12, 10, SILVER[2])
    img.rect(2, 3, 12, 2, SILVER[4])
    img.rect(2, 11, 12, 2, SILVER[0])
    for x in (5, 9, 12):
        img.rect(x, 3, 1, 10, SILVER[3])
        img.rect(x + 1, 3, 1, 10, SILVER[1])
    img.put(3, 4, (255, 255, 255))


def tex_item_kapton_tape(img):
    # A roll of tape, amber-gold - real kapton's own colour, not an invented one.
    KAPTON = ramp((178, 110, 42), spread=0.4)
    img.cylinder(2, 3, 12, 10, KAPTON, vertical=False)
    img.rect(2, 3, 12, 1, KAPTON[4])
    img.rect(2, 12, 12, 1, KAPTON[0])
    img.dither(6, 6, 4, 4, DARK_STEEL[0], DARK_STEEL[1], 0.5)  # the empty core


PITCH = ramp((30, 22, 18), spread=0.3)
GRAPHITE = ramp((58, 60, 64), spread=0.5)
CARBON_FIBER_PAL = ramp((20, 21, 24), spread=0.55)


def _fiber_bundle(img, pal, cross_hatch):
    """A diagonal tow of parallel strands - real melt-spun fiber, not a woven cloth.
    cross_hatch adds short perpendicular ticks across each strand, the one honest visual
    difference stabilization makes: real cross-linking between chains, not a new colour."""
    for i in range(11):
        x, y = 2 + i, 13 - i
        img.put(x, y, pal[3])
        img.put(x + 1, y, pal[2])
        img.put(x, y + 1, pal[1])
        if cross_hatch and i % 3 == 1:
            img.put(x + 1, y - 1, pal[4])
            img.put(x - 1, y + 1, pal[0])


LETTUCE = ramp((58, 132, 54), spread=0.4)
LETTUCE_RED = ramp((156, 54, 44), spread=0.4)
# Real melanin: near-black with a warm undertone, the same real pigment radiotrophic fungi use
# for radiosynthesis (design/gene-sequencer.md §0) - a radiation-hardened plant expressing it
# reads visibly darker, not just a tinted green.
MELANIN = ramp((30, 24, 20), spread=0.5)
MELANIN_RED = ramp((74, 30, 26), spread=0.4)


def tex_hydroponic_crop_stage(stage):
    """A real growth series: a bare sprout, a small rosette, a fuller one, then a mature
    red-tipped romaine head - real 'Outredgeous' lettuce genuinely reddens at the leaf tips
    under real light stress, not an invented colour cue."""
    def build():
        img = Img(16, 16)
        draw(img)
        return img

    def draw(img):
        cx = 8
        # Real ramp shading throughout, not one flat green: the stem reads shadow-dark,
        # each leaf's own base is midtone, its outer tip catches the highlight - the same
        # light-from-top-left-to-shadow-bottom-right rule every other texture here follows.
        if stage == 0:
            img.put(cx, 12, LETTUCE[0])
            img.put(cx, 11, LETTUCE[3])
            img.put(cx - 1, 12, LETTUCE[1])
            img.put(cx + 1, 12, LETTUCE[2])
        elif stage == 1:
            img.put(cx, 13, LETTUCE[0])
            img.put(cx, 12, LETTUCE[1])
            img.put(cx, 11, LETTUCE[2])
            img.put(cx - 2, 12, LETTUCE[1])
            img.put(cx - 1, 10, LETTUCE[3])
            img.put(cx + 2, 12, LETTUCE[2])
            img.put(cx + 1, 10, LETTUCE[2])
            img.put(cx, 9, LETTUCE[4])
        elif stage == 2:
            for (x, y, t) in [(cx, 14, 0), (cx, 13, 0), (cx, 12, 1), (cx, 11, 2), (cx, 10, 3),
                               (cx - 3, 12, 1), (cx - 2, 11, 2), (cx - 1, 9, 4),
                               (cx + 3, 12, 2), (cx + 2, 11, 3), (cx + 1, 9, 3)]:
                img.put(x, y, LETTUCE[t])
            img.put(cx, 8, LETTUCE[4])
        else:
            for (x, y, t) in [(cx, 15, 0), (cx, 14, 0), (cx, 13, 1), (cx, 12, 1), (cx, 11, 2),
                               (cx, 10, 3), (cx - 4, 13, 1), (cx - 3, 12, 1), (cx - 2, 11, 2),
                               (cx + 4, 13, 2), (cx + 3, 12, 2), (cx + 2, 11, 3),
                               (cx - 1, 9, 3), (cx + 1, 9, 4)]:
                img.put(x, y, LETTUCE[t])
            img.put(cx, 8, LETTUCE[4])
            for (x, y, t) in [(cx - 4, 13, 2), (cx + 4, 13, 3), (cx, 8, 1)]:
                img.put(x, y, LETTUCE_RED[t])
            img.put(cx - 1, 9, LETTUCE_RED[2])
            img.put(cx + 1, 9, LETTUCE_RED[3])
            img.put(cx, 7, LETTUCE_RED[4])
    return build


def tex_hydroponic_crop_stage3_hardened():
    """The same real mature silhouette as tex_hydroponic_crop_stage(3), real melanin-dark
    instead of chlorophyll green - a radiation-hardened plant expressing a real fungal melanin
    gene, the one visible tell this design ships (design/gene-sequencer.md §3e/§6)."""
    def build():
        img = Img(16, 16)
        cx = 8
        for (x, y, t) in [(cx, 15, 0), (cx, 14, 0), (cx, 13, 1), (cx, 12, 1), (cx, 11, 2),
                           (cx, 10, 3), (cx - 4, 13, 1), (cx - 3, 12, 1), (cx - 2, 11, 2),
                           (cx + 4, 13, 2), (cx + 3, 12, 2), (cx + 2, 11, 3),
                           (cx - 1, 9, 3), (cx + 1, 9, 4)]:
            img.put(x, y, MELANIN[t])
        img.put(cx, 8, MELANIN[4])
        for (x, y, t) in [(cx - 4, 13, 2), (cx + 4, 13, 3), (cx, 8, 1)]:
            img.put(x, y, MELANIN_RED[t])
        img.put(cx - 1, 9, MELANIN_RED[2])
        img.put(cx + 1, 9, MELANIN_RED[3])
        img.put(cx, 7, MELANIN_RED[4])
        return img
    return build


def tex_item_lettuce(img):
    # A harvested head, not a growing plant - a rounded clump of leaves, the same real
    # red-tipped colouring the mature crop stage carries.
    for (x, y) in [(6, 9), (7, 8), (8, 8), (9, 9), (6, 11), (7, 12), (8, 12), (9, 11),
                   (7, 10), (8, 10), (5, 10), (10, 10)]:
        img.put(x, y, LETTUCE[2])
    for (x, y) in [(6, 8), (9, 8), (7, 13), (8, 13)]:
        img.put(x, y, LETTUCE[1])
    img.put(7, 9, LETTUCE_RED[3])
    img.put(8, 11, LETTUCE_RED[3])


def tex_item_lettuce_seedling(img):
    # A small real seed pouch, not a growing thing - flat and rectangular, unmistakably
    # supply-kit equipment rather than a plant.
    POUCH = ramp((150, 128, 88), spread=0.35)
    img.rect(4, 5, 8, 8, POUCH[2])
    img.rect(4, 5, 8, 1, POUCH[3])
    img.rect(4, 12, 8, 1, POUCH[0])
    img.rect(4, 5, 1, 8, POUCH[1])
    img.rect(11, 5, 1, 8, POUCH[0])
    img.rect(6, 4, 4, 1, POUCH[1])  # the drawn-cord neck


def tex_item_crop_waste(img):
    # A wilted clump, not a fresh harvest - the same silhouette tex_item_lettuce uses, dulled
    # brown-olive rather than real chlorophyll green, since this is what a real leafy-green
    # harvest leaves behind, not the part anyone eats.
    WASTE = ramp((104, 92, 54), spread=0.35)
    for (x, y) in [(6, 9), (7, 8), (8, 8), (9, 9), (6, 11), (7, 12), (8, 12), (9, 11),
                   (7, 10), (8, 10), (5, 10), (10, 10)]:
        img.put(x, y, WASTE[2])
    for (x, y) in [(6, 8), (9, 8), (7, 13), (8, 13)]:
        img.put(x, y, WASTE[1])
    img.put(7, 9, WASTE[0])
    img.put(8, 11, WASTE[0])


def tex_item_pitch_fiber(img):
    _fiber_bundle(img, PITCH, cross_hatch=False)


def tex_item_stabilized_fiber(img):
    _fiber_bundle(img, PITCH, cross_hatch=True)


def _twill_weave(img, x0, y0, w, h, pal):
    """The real carbon-fiber look: a 2x2 twill weave, diagonal bands of light and dark
    rather than a plain checkerboard - the one pattern that reads as this material and
    nothing else in the mod."""
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            band = ((x - x0) + (y - y0) * 2) % 4
            img.put(x, y, pal[3] if band < 2 else pal[1])


def tex_item_carbon_fiber(img):
    _twill_weave(img, 2, 2, 12, 12, CARBON_FIBER_PAL)
    img.rect(2, 2, 12, 1, CARBON_FIBER_PAL[4])
    img.rect(2, 13, 12, 1, CARBON_FIBER_PAL[0])


def tex_item_carbon_composite_plate(img):
    # A rigid panel, not a fabric - real C-C composite is stiff, the weave visible under a
    # resin-like sheen rather than loose strands.
    img.panel(2, 3, 12, 10, GRAPHITE)
    _twill_weave(img, 4, 5, 8, 6, CARBON_FIBER_PAL)
    img.rect(2, 3, 12, 1, GRAPHITE[4])
    img.rect(2, 12, 12, 1, GRAPHITE[0])


def tex_item_sintered_frame(img):
    # Built up layer by layer rather than pressed in one stroke - horizontal seams are
    # the whole point, the one visual cue that separates this from a billet.
    img.rect(3, 3, 10, 10, STEEL[2])
    img.rect(3, 3, 10, 1, STEEL[4])
    for y in range(4, 13, 2):
        img.rect(3, y, 10, 1, STEEL[1])
    img.rect(3, 12, 10, 1, STEEL[0])
    img.put(4, 4, STEEL[4])
    img.put(11, 11, STEEL[0])


def tex_item_billet(img):
    """A pressed slug: still visibly made of grains, but solid now."""
    img.cylinder(3, 5, 10, 6, STEEL, vertical=False)
    img.rect(3, 5, 10, 1, STEEL[4])
    img.rect(3, 10, 10, 1, STEEL[0])
    for (x, y) in [(5, 7), (8, 6), (10, 8), (6, 9)]:
        img.put(x, y, STEEL[4])                      # weld seams between grains
        img.put(x + 1, y + 1, STEEL[1])


CERAMIC = ramp((214, 200, 176))
RUBBER = ramp((44, 44, 48))


def tex_item_refractory_lining(img):
    """A baked-ceramic panel in a worked-metal rim - the wall of something that has to
    survive real heat, not a bare plate."""
    img.rect(1, 1, 14, 14, STEEL[2])
    img.panel(3, 3, 10, 10, CERAMIC)
    img.scuff(3, 3, 10, 10, CERAMIC, 5)


def tex_item_precision_bearing(img):
    """A machined race, seen end-on: a bright outer ring around a dark axle bore -
    distinct from a billet's own solid, seamed slug."""
    img.cylinder(2, 2, 12, 12, STEEL, vertical=False)
    img.rect(6, 6, 4, 4, DARK_STEEL[0])
    img.put(6, 6, (18, 18, 22))
    img.put(9, 9, (18, 18, 22))


def tex_item_control_board(img):
    """A salvaged circuit re-laid on a pale ceramic substrate - the same board family,
    a different, costlier base than plain salvage."""
    img.panel(2, 2, 12, 12, CERAMIC)
    for (x, y, w, h) in [(4, 4, 5, 1), (10, 4, 1, 5), (4, 9, 1, 4), (7, 11, 5, 1)]:
        img.rect(x, y, w, h, COPPER[3])
    img.rect(5, 6, 3, 3, (18, 18, 22))
    img.rect(5, 6, 3, 1, (44, 44, 50))
    img.put(9, 12, BRASS[4])
    img.put(11, 5, BRASS[4])


def tex_item_gas_seal(img):
    """A dark elastomer ring clamped inside a worked-metal retaining ring."""
    img.rect(1, 1, 14, 14, STEEL[1])
    img.rect(3, 3, 10, 10, RUBBER[2])
    img.rect(5, 5, 6, 6, STEEL[2])
    img.rect(6, 6, 4, 4, RUBBER[0])


def tex_item_reinforced_frame(img):
    """A hull plate braced with a real cross member, not a bare panel."""
    img.panel(1, 1, 14, 14, STEEL)
    img.rect(2, 7, 12, 2, STEEL[4])
    img.rect(7, 2, 2, 12, STEEL[4])
    img.rect(2, 7, 12, 1, STEEL[0])
    img.rect(7, 2, 1, 12, STEEL[0])


def tex_item_tool_head(img):
    """A forged pick head: a wedge with an eye for the haft."""
    for i in range(10):
        img.rect(3 + i, 4 + i // 3, 2, 4 - i // 4, STEEL[3 if i < 5 else 2])
    img.rect(2, 4, 4, 5, STEEL[2])
    img.rect(2, 4, 4, 1, STEEL[4])
    img.rect(3, 6, 2, 2, DARK_STEEL[0])              # the eye
    img.rect(11, 7, 3, 2, STEEL[1])


def tex_item_hammer_stone(img):
    """A rock lashed to a rod. Crude on purpose - it is the bootstrap."""
    img.cylinder(7, 6, 3, 9, ramp((122, 104, 82)), vertical=True)
    img.panel(3, 1, 9, 6, ROCK)
    img.scuff(3, 1, 9, 6, ROCK, 5)
    for y in (5, 6):                                  # the lashing
        img.rect(6, y, 5, 1, ramp((92, 78, 56))[1])


def tex_item_pickaxe(img):
    """Meteoric iron on a rod. The head is the tool head, mounted."""
    img.cylinder(7, 5, 2, 10, ramp((122, 104, 82)), vertical=True)
    for i in range(11):
        img.put(2 + i, 4 - abs(i - 5) // 2, STEEL[3])
        img.put(2 + i, 5 - abs(i - 5) // 2, STEEL[2])
        img.put(2 + i, 6 - abs(i - 5) // 2, STEEL[1])
    img.rect(6, 3, 4, 1, STEEL[4])


def tex_packed_tailings():
    """Rammed spoil: fine, dense, and visibly compacted rather than natural rock."""
    img = Img(16, 16)
    pal = ramp((96, 92, 86), spread=0.35)
    stone(img, pal, 53, octaves=(7, 13), contrast=0.85)
    # Ramming courses: horizontal seams where each layer was tamped down.
    for y in (0, 5, 10, 15):
        img.rect(0, y, 16, 1, pal[0])
        if y + 1 < 16:
            img.rect(0, y + 1, 16, 1, pal[3])
    return img


def tex_ilmenite_ore():
    """Iron-titanium oxide in rock: blebs of iron-black with a metallic sheen.

    Bluer and darker than hematite's red so the two ores are never confused, but still drawn
    with a lit highlight (the ramp's top step) so a bleb catches torchlight in a cave — an ore
    you cannot pick out of the dark is not an ore.
    """
    img = Img(16, 16)
    stone(img, ROCK, 11)
    inclusions(img, ramp((84, 90, 104), spread=0.6), 47, 0.15)
    return img


def tex_fluidized_bed():
    """A reactor drum, not another furnace box: the spun bed seen end-on, with radial vanes
    that say 'this turns' and a perforated wall the reducing gas blows in through.

    The whole machine is that it spins to make its own gravity, so the face has to read as a
    rotor from the hotbar — the separator pulls, the refiner heats, this one turns.
    """
    def detail(img):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if 3.0 <= d <= 6.0:
                    # Radial vanes every 45 degrees, so the drum reads as spinning.
                    ang = math.atan2(y - 7.5, x - 7.5)
                    spoke = (int((ang + math.pi) / (math.pi / 4)) % 2) == 0
                    img.put(x, y, STEEL[3] if spoke else STEEL[1])
                elif d < 3.0:
                    img.put(x, y, DARK_STEEL[1] if (x + y) % 2 else DARK_STEEL[2])
        img.rect(6, 6, 4, 4, BRASS[2])           # the motor hub the drum turns on
        img.rect(6, 6, 4, 1, BRASS[4])
        # Perforations round the wall, where the hydrogen blows inward to fluidize the bed.
        for a in range(0, 360, 30):
            rad = math.radians(a)
            px = int(round(7.5 + math.cos(rad) * 5.3))
            py = int(round(7.5 + math.sin(rad) * 5.3))
            img.put(px, py, (8, 10, 13))
    return machine_face(detail)


# --------------------------------------------------------------------- registry

def tex_block_synthesiser():
    """Glassware on a frame: a column, a condenser coil and a collection flask."""
    shell = ramp((62, 70, 76))
    img = Img(16, 16)
    img.rect(0, 0, 16, 16, shell[2])
    img.rect(0, 0, 16, 1, shell[4])
    img.rect(0, 15, 16, 1, shell[0])
    glass = ramp((188, 210, 218))
    img.rect(4, 2, 3, 9, glass[3])            # the column
    img.rect(4, 2, 3, 1, glass[4])
    for y in range(3, 10, 2):                 # the coil
        img.rect(7, y, 3, 1, glass[1])
    img.rect(9, 9, 4, 4, glass[2])            # the flask
    img.rect(10, 10, 2, 2, (120, 196, 148))   # what is in it
    img.rect(3, 11, 10, 2, shell[1])          # the bench
    return img


def tex_block_microscope():
    """A bench instrument: a dark body, a brass tube and the lit slit of a stage."""
    shell = ramp((62, 68, 78))
    img = Img(16, 16)
    img.rect(0, 0, 16, 16, shell[2])
    img.rect(0, 0, 16, 1, shell[4])
    img.rect(0, 15, 16, 1, shell[0])
    brass = ramp((156, 122, 62))
    img.rect(6, 1, 4, 8, brass[2])
    img.rect(6, 1, 4, 1, brass[4])
    img.rect(9, 2, 1, 7, brass[0])
    img.rect(4, 9, 8, 2, shell[3])
    img.rect(6, 9, 4, 1, (232, 236, 240))
    img.rect(3, 11, 10, 4, shell[1])
    img.rect(12, 4, 2, 3, shell[4])
    return img


def tex_block_incubator():
    """A warm box with a door: dark glass, a warm seam of light around it, and a latch."""
    img = Img(16, 16)
    shell = ramp((78, 84, 92))
    img.rect(0, 0, 16, 16, shell[2])
    img.rect(0, 0, 16, 1, shell[4])
    img.rect(0, 15, 16, 1, shell[0])
    img.rect(0, 0, 1, 16, shell[3])
    img.rect(15, 0, 1, 16, shell[1])
    img.rect(3, 3, 10, 10, (86, 62, 34))          # the warm seam around the door
    img.rect(4, 4, 8, 8, (24, 30, 36))            # dark glass
    for (x, y) in ((6, 6), (8, 7), (7, 9), (9, 9)):
        img.put(x, y, (188, 172, 132))            # what is growing in there, barely visible
    img.rect(12, 7, 2, 2, shell[4])               # the latch
    return img



def _decon(lit):
    """The decon booth: a grille of ultraviolet tubes behind a guard, and rinse nozzles.

    Lit, the tubes go the pale blue-violet a germicidal lamp actually is - not purple.
    254 nm is invisible; what you see beside it is mercury lines leaking into the visible,
    and they read as a cold whitish blue. Drawing it purple would be drawing a blacklight,
    which is a different lamp doing a different job.
    """
    img = Img(16, 16)
    shell = ramp((72, 80, 88))
    img.rect(0, 0, 16, 16, shell[2])
    img.rect(0, 0, 16, 1, shell[4])
    img.rect(0, 15, 16, 1, shell[0])
    img.rect(0, 0, 1, 16, shell[3])
    img.rect(15, 0, 1, 16, shell[1])

    # the recess the tubes sit in
    img.rect(2, 3, 12, 10, (26, 31, 37))
    tube = (206, 224, 246) if lit else (128, 136, 146)
    glow = (150, 186, 226) if lit else (96, 104, 114)
    for i in range(3):
        x = 3 + i * 4
        img.rect(x, 4, 2, 8, tube)
        img.rect(x, 4, 1, 8, glow)
    # the guard bars in front of them, which is why the light does not reach everything
    for y in range(4, 12, 3):
        img.rect(2, y, 12, 1, shell[1])
    # rinse nozzles along the top
    for x in (4, 8, 12):
        img.rect(x, 1, 1, 2, shell[4])
    return img


def tex_block_decon_top():
    """The head of the booth: the nozzle plate, seen from above."""
    img = Img(16, 16)
    shell = ramp((72, 80, 88))
    img.rect(0, 0, 16, 16, shell[2])
    img.dither(1, 1, 14, 14, shell[1], shell[3], 0.45)
    for (x, y) in ((4, 4), (11, 4), (4, 11), (11, 11), (8, 8)):
        img.rect(x - 1, y - 1, 3, 3, shell[0])
        img.put(x, y, (22, 26, 32))
    return img


# ------------------------------------------------------ codex diagrams
#
# Drawn here rather than painted by hand for the same reason every other texture in this
# mod is: a diagram whose numbers come from a picture drifts away from the game the first
# time anything is tuned, and nothing notices. These are built from the same constants the
# code uses, at a size the codex column can show.

CODEX_INK = (206, 214, 222)
CODEX_DIM = (122, 132, 142)
CODEX_BACK = (22, 27, 32)
CODEX_ACCENT = (111, 176, 238)
CODEX_WARN = (217, 162, 76)
CODEX_BAD = (210, 68, 56)
CODEX_GOOD = (120, 196, 148)


def _frame(w, h):
    img = Img(w, h)
    img.rect(0, 0, w, h, CODEX_BACK)
    img.rect(0, 0, w, 1, (44, 52, 60))
    img.rect(0, h - 1, w, 1, (12, 16, 20))
    return img


def tex_codex_gauges():
    """The three conductors, to scale, with what each is for.

    Areas are 0.5, 4 and 50 mm2, so the diameters go as their square roots - which is the
    whole point a bar chart would hide: a busbar is not a hundred times a signal wire to
    look at, it is ten.
    """
    img = _frame(160, 90)
    areas = (0.5, 4.0, 50.0)
    widest = max(areas) ** 0.5
    for i, area in enumerate(areas):
        x = 26 + i * 46
        radius = int(2 + 16 * (area ** 0.5) / widest)
        cy = 40
        for dy in range(-radius, radius + 1):
            half = int((radius * radius - dy * dy) ** 0.5)
            img.rect(x - half, cy + dy, half * 2 + 1, 1, (150, 132, 96))
        for dy in range(-radius + 2, radius - 1):
            half = int(((radius - 2) ** 2 - dy * dy) ** 0.5)
            img.rect(x - half, cy + dy, half * 2 + 1, 1, (198, 176, 128))
        # the insulation, which is what actually fails
        img.rect(x - radius, cy - radius, 1, radius * 2 + 1, CODEX_DIM)
        img.rect(x + radius, cy - radius, 1, radius * 2 + 1, CODEX_DIM)
    img.rect(8, 68, 144, 1, (44, 52, 60))
    return img


def tex_codex_streak():
    """The four-quadrant streak, and why it ends in single colonies.

    Each pass starts from the tail of the last, so the population is divided four times
    over. By the fourth quadrant single cells are landing far enough apart to grow into
    separate colonies - which is the entire technique, and it is a picture rather than a
    sentence.
    """
    img = _frame(120, 120)
    cx, cy, radius = 60, 58, 48
    for dy in range(-radius, radius + 1):
        half = int((radius * radius - dy * dy) ** 0.5)
        img.rect(cx - half, cy + dy, half * 2 + 1, 1, (140, 116, 68))
    for dy in range(-radius + 2, radius - 1):
        half = int(((radius - 2) ** 2 - dy * dy) ** 0.5)
        img.rect(cx - half, cy + dy, half * 2 + 1, 1, (184, 154, 94))

    seed = 7
    for quadrant in range(4):
        base = quadrant * 90 + 20
        density = (54, 22, 10, 5)[quadrant]
        size = (1, 1, 2, 3)[quadrant]
        for i in range(density):
            seed = (seed * 1103515245 + 12345) % 2147483648
            angle = (base + (seed % 70)) * 3.14159 / 180.0
            away = 0.35 + ((seed // 97) % 100) / 190.0
            import math
            x = cx + int(math.cos(angle) * radius * away)
            y = cy + int(math.sin(angle) * radius * away)
            img.rect(x, y, size, size, (238, 232, 214))
    return img


def tex_codex_zones():
    """Kirby-Bauer: three discs, three rings, and the line the call is made on.

    The radii are the real relation - zone against the logarithm of the concentration -
    so the picture is the measurement rather than an impression of it.
    """
    img = _frame(160, 100)
    import math
    cx, cy, radius = 80, 50, 44
    for dy in range(-radius, radius + 1):
        half = int((radius * radius - dy * dy) ** 0.5)
        img.rect(cx - half, cy + dy, half * 2 + 1, 1, (140, 116, 68))
    for dy in range(-radius + 2, radius - 1):
        half = int(((radius - 2) ** 2 - dy * dy) ** 0.5)
        img.rect(cx - half, cy + dy, half * 2 + 1, 1, (184, 154, 94))
    # a lawn of growth, so the clear rings read as absences rather than as decoration
    seed = 11
    for _ in range(420):
        seed = (seed * 1103515245 + 12345) % 2147483648
        angle = (seed % 360) * 3.14159 / 180.0
        away = ((seed // 71) % 100) / 100.0
        x = cx + int(math.cos(angle) * radius * away)
        y = cy + int(math.sin(angle) * radius * away)
        img.put(x, y, (206, 190, 150))

    for i, (zone, colour) in enumerate(((22, CODEX_ACCENT), (16, CODEX_WARN),
                                        (7, CODEX_BAD))):
        angle = math.pi * 2 * i / 3 - math.pi / 2
        dx = cx + int(math.cos(angle) * radius * 0.46)
        dy = cy + int(math.sin(angle) * radius * 0.46)
        ring = zone // 2
        for oy in range(-ring, ring + 1):
            half = int(max(0, ring * ring - oy * oy) ** 0.5)
            img.rect(dx - half, dy + oy, half * 2 + 1, 1, CODEX_BACK)
        for step in range(72):
            a = math.pi * 2 * step / 72
            img.put(dx + int(round(math.cos(a) * ring)),
                    dy + int(round(math.sin(a) * ring)), colour)
        img.rect(dx - 3, dy - 3, 6, 6, (232, 228, 216))
    return img


def tex_codex_gram():
    """The four reagents, and which step is the one that goes wrong.

    Two rows: a thick-walled cell and a thin-walled one, through crystal violet, iodine,
    alcohol and safranin. Only the third column differs between them, which is the whole
    test - and it is the column with the timer on it.
    """
    img = _frame(160, 74)
    steps = ((123, 79, 168), (123, 79, 168), None, None)
    for row, keeps in enumerate((True, False)):
        y = 18 + row * 26
        for column in range(4):
            x = 16 + column * 36
            img.rect(x - 12, y - 9, 25, 19, (30, 36, 42))
            if column < 2:
                colour = (123, 79, 168)
            elif column == 2:
                colour = (123, 79, 168) if keeps else (150, 156, 164)
            else:
                colour = (123, 79, 168) if keeps else (208, 90, 122)
            cell_w = 7 if row == 0 else 6
            for k in range(3):
                img.rect(x - 6 + k * 5, y - 3, cell_w - 2, cell_w - 2, colour)
        # the wall, thick or thin, drawn on the first cell of the row
        img.rect(3, y - 6, 2, 13, CODEX_INK if row == 0 else CODEX_DIM)
    # the alcohol column is the one with the clock on it
    img.rect(16 + 2 * 36 - 13, 6, 27, 1, CODEX_WARN)
    img.rect(16 + 2 * 36 - 13, 6, 1, 4, CODEX_WARN)
    img.rect(16 + 2 * 36 + 13, 6, 1, 4, CODEX_WARN)
    return img


def _java_constants(relative, names):
    """Pull named `public static final double` values straight out of a Java source file.

    The two diagrams below are *maps of the model*, not impressions of it: one shades the
    band of drum speeds that actually fluidize, the other marks the temperatures at which
    nickel carbonyl actually forms and breaks. Retyping those numbers here would work
    exactly once - the first time anybody tunes a threshold the picture would go on
    teaching the old one and nothing would say so, which is the failure these diagrams
    were generated rather than painted to avoid. Missing a constant is fatal on purpose.
    """
    source = (ROOT / relative).read_text(encoding="utf-8")
    out = {}
    for name in names:
        # private or public: a diagram has no way to see a getter, so it reads the field
        # directly whichever visibility it was given.
        match = re.search(r"(?:public |private )?static final double " + name
                          + r"\s*=\s*([-\d.eE]+)", source)
        if not match:
            raise SystemExit("constant %s is gone from %s - fix the diagram" % (name, relative))
        out[name] = float(match.group(1))
    return out


BED = _java_constants(
    "src/main/java/play/xponer/astronima/sim/metal/CentrifugalBed.java",
    ("DRUM_RADIUS_M", "GAS_VELOCITY_MPS", "GAS_DENSITY_KGM3", "GAS_VISCOSITY_PAS",
     "SOLID_DENSITY_KGM3"))
DIAL = _java_constants(
    "src/main/java/play/xponer/astronima/sim/metal/FluidizedBedControl.java",
    ("MIN_RPM", "MAX_RPM"))
MOND = _java_constants(
    "src/main/java/play/xponer/astronima/sim/metal/Carbonyl.java",
    ("FORMING_K", "FORMING_COMPLETE_K", "DECOMPOSING_K", "DECOMPOSING_COMPLETE_K"))


def _spectral_lines():
    """Every line SpectralLine.java declares: name -> (wavelength_nm, forbidden).

    Not a `static final double`, so `_java_constants` cannot read it - this reads the enum
    body directly with its own pattern. Missing a line is fatal on purpose, same as above:
    a diagram that quietly stopped drawing a line would look exactly like a diagram that
    never had it.
    """
    path = ROOT / "src/main/java/play/xponer/astronima/sim/magic/SpectralLine.java"
    source = path.read_text(encoding="utf-8")
    found = {}
    for match in re.finditer(
            r"([A-Z][A-Z0-9_]*)\((\d+\.?\d*),\s*(true|false)\)", source):
        name, nm, forbidden = match.groups()
        found[name] = (float(nm), forbidden == "true")
    if len(found) < 8:
        raise SystemExit("expected 8 spectral lines in SpectralLine.java, found %d - fix"
                          " the diagram" % len(found))
    return found


SPECTRAL_LINES = _spectral_lines()


def _wavelength_rgb(nm):
    """Port of WavelengthColor.rgb (Java): the 1996 Dan Bruton wavelength approximation.

    A port is a second copy of a model (rule 46) - CodexPortTest holds this against the
    real class through --dump-curves, the same way the crusher and fall-damage curves are.
    """
    if nm < 380 or nm > 780:
        return (0, 0, 0)
    if nm < 440:
        r, g, b = -(nm - 440) / (440 - 380), 0.0, 1.0
    elif nm < 490:
        r, g, b = 0.0, (nm - 440) / (490 - 440), 1.0
    elif nm < 510:
        r, g, b = 0.0, 1.0, -(nm - 510) / (510 - 490)
    elif nm < 580:
        r, g, b = (nm - 510) / (580 - 510), 1.0, 0.0
    elif nm < 645:
        r, g, b = 1.0, -(nm - 645) / (645 - 580), 0.0
    else:
        r, g, b = 1.0, 0.0, 0.0

    if nm < 420:
        factor = 0.3 + 0.7 * (nm - 380) / (420 - 380)
    elif nm < 701:
        factor = 1.0
    else:
        factor = 0.3 + 0.7 * (780 - nm) / (780 - 700)

    def channel(v):
        if v <= 0.0:
            return 0
        return int(round(255.0 * (v * factor) ** 0.8))

    return (channel(r), channel(g), channel(b))


FILTER_ICONS = {
    "filter_" + name.lower(): tex_item_filter(_wavelength_rgb(nm))
    for name, (nm, forbidden) in SPECTRAL_LINES.items()
}


def _java_minerals():
    """Every mineral in the game with its real density and susceptibility, from the enum.

    The separations diagram is a map of exactly two numbers per mineral, and both of them
    are tuning: the density decides what a gas stream keeps and the susceptibility decides
    what a magnet takes. Retyping them here would draw a picture of a rock that used to
    exist. Missing the enum entirely is fatal, like every other constant read here.
    """
    source = (ROOT / "src/main/java/play/xponer/astronima/sim/ore/Mineral.java").read_text(
        encoding="utf-8")
    found = re.findall(
        r"\n    ([A-Z_]+)\(\"[^\"]*\", \"[^\"]*\", ([\d.]+), ([\d.]+), ([\d.]+), Tier\.",
        source)
    if len(found) < 5:
        raise SystemExit("Mineral.java no longer reads as an enum of physical constants"
                         " - fix the separations diagram")
    return {name: (float(density), float(chi), float(metal))
            for name, density, chi, metal in found}


MINERALS = _java_minerals()
MAGNET = _java_constants(
    "src/main/java/play/xponer/astronima/sim/ore/MagneticSeparation.java",
    ("CAPTURE_CUT",))
FIELD = _java_constants(
    # Moved here from MagneticSeparatorBlockEntity.java 2026-08-21 (rule 46: the codex
    # calculator needed a real constant to reference for its work-input step, not a bare
    # literal, and this is the Minecraft-free file it could actually reach).
    "src/main/java/play/xponer/astronima/sim/ore/MagneticSeparation.java",
    ("MAX_FIELD", "MIN_FIELD"))
DENSITY_CUT = _java_constants(
    "src/main/java/play/xponer/astronima/sim/ore/Elutriation.java",
    ("CUT_DENSITY",))


def tex_codex_separations():
    """Which separation reaches which mineral, on the only two axes that decide it.

    The decision a player makes blind: magnet or winnowing table. It is not a preference -
    it is a question about the rock, and the rock answers it. Density along the bottom,
    magnetic susceptibility up the side, every mineral in the game plotted where its own
    two numbers put it.

    The picture makes one thing unmissable: **pentlandite, which is where the nickel is,
    sits in the corner no magnet reaches** - and it is dense. That is the whole argument
    for the winnowing table existing, and later for the carbonyl route.

    The magnet's cut is drawn as a band rather than a line because it moves: capture goes
    as chi*B^2, so winding the field up lowers the susceptibility a grain needs to be
    taken - and drags rock in with it.
    """
    w, h = 160, 112
    img = _frame(w, h)
    left, right, top, bottom = 20, w - 6, 8, h - 16
    lo_d, hi_d = 1.0, 8.5
    lo_chi, hi_chi = 0.001, 1.0

    def at_x(density):
        return left + int((density - lo_d) / (hi_d - lo_d) * (right - left - 1))

    def at_y(chi):
        clamped = max(chi, lo_chi)
        up = math.log(clamped / lo_chi) / math.log(hi_chi / lo_chi)
        return bottom - 1 - int(up * (bottom - top - 1))

    # What a magnet takes, and what it only takes if you wind it up. The cut point is where
    # chi * B^2 reaches CAPTURE_CUT, so a weak field needs a far more magnetic grain.
    strong = MAGNET["CAPTURE_CUT"] / (FIELD["MAX_FIELD"] ** 2)
    weak = MAGNET["CAPTURE_CUT"] / (FIELD["MIN_FIELD"] ** 2)
    caught = at_y(min(weak, hi_chi))
    marginal = at_y(strong)
    dense = at_x(DENSITY_CUT["CUT_DENSITY"])

    for py in range(top, bottom):
        for px in range(left, right):
            if py <= caught:
                img.put(px, py, (30, 44, 38))          # any field takes it
            elif py <= marginal:
                img.put(px, py, (44, 40, 30))          # only a hard-wound field
            elif px >= dense:
                img.put(px, py, (28, 36, 46))          # no magnet, but a gas stream sorts it
            else:
                img.put(px, py, (26, 30, 34))          # tailings, and the water in them

    img.rect(dense, top, 1, bottom - top, CODEX_DIM)
    img.rect(left, caught, right - left, 1, CODEX_GOOD)
    img.rect(left, marginal, right - left, 1, CODEX_WARN)

    # One mark per mineral, coloured by what actually reaches it.
    for name, (density, chi, metal) in MINERALS.items():
        x, y = at_x(density), at_y(chi)
        if chi * FIELD["MAX_FIELD"] ** 2 >= MAGNET["CAPTURE_CUT"]:
            ink = CODEX_GOOD
        elif density >= DENSITY_CUT["CUT_DENSITY"]:
            ink = CODEX_ACCENT if name == "PENTLANDITE" else CODEX_WARN
        else:
            ink = CODEX_DIM
        # A drop line to the density axis, because three of these minerals sit within a
        # tenth of a gram of each other and a bare dot leaves the reader guessing which
        # column any of them is in.
        for py in range(y + 2, bottom):
            if py % 2 == 0:
                img.put(x, py, (46, 54, 62))
        img.rect(x - 1, y - 1, 3, 3, CODEX_BACK)
        img.rect(x - 1, y, 3, 1, ink)
        img.rect(x, y - 1, 1, 3, ink)
        if name == "PENTLANDITE":
            # The nickel ore, ringed: the one the early tiers cannot have and the reason
            # the whole chemical tier is built.
            img.rect(x - 3, y - 3, 7, 1, CODEX_ACCENT)
            img.rect(x - 3, y + 3, 7, 1, CODEX_ACCENT)
            img.rect(x - 3, y - 3, 1, 7, CODEX_ACCENT)
            img.rect(x + 3, y - 3, 1, 7, CODEX_ACCENT)

    img.rect(left - 2, top, 1, bottom - top, CODEX_DIM)
    img.rect(left - 2, bottom, right - left + 2, 1, CODEX_DIM)
    for i in range(4):
        img.rect(left - 5, top + i * (bottom - top) // 3, 3, 1, CODEX_DIM)
        img.rect(left + i * (right - left) // 3, bottom + 1, 1, 3, CODEX_DIM)
    return img


GRIND = _java_constants(
    "src/main/java/play/xponer/astronima/sim/ore/Comminution.java",
    ("COARSEST_MICRONS", "FINEST_MICRONS", "GRAIN_SIZE_MICRONS"))


def _grind_size(setting):
    """Comminution.particleSizeMicrons, ported line for line."""
    t = min(max(setting, 0.0), 1.0)
    return GRIND["COARSEST_MICRONS"] * (
        GRIND["FINEST_MICRONS"] / GRIND["COARSEST_MICRONS"]) ** t


def _grind_liberation(microns):
    """Comminution.liberation. Flattens once a particle is smaller than a grain."""
    ratio = GRIND["GRAIN_SIZE_MICRONS"] / max(microns, 1e-6)
    return ratio / (1.0 + ratio)


def _grind_work(microns):
    """Comminution.workPerKilogram - Bond's law, so fine grinding gets expensive fast.

    The Java multiplies this by ten to land in the effort units the machine charges. That
    factor is deliberately *not* carried here: the diagram normalises the axis to the
    hardest grind it can reach, so any constant scale cancels exactly. Retyping it would
    be a constant that looks like it matters, and the first person to tune it would go
    looking for a picture that had not changed.
    """
    return (1.0 / math.sqrt(max(microns, 1e-6))
            - 1.0 / math.sqrt(GRIND["COARSEST_MICRONS"]))


def tex_codex_grind():
    """What another turn of the jaws actually buys, plotted against what it costs.

    Not two lines against the dial. Two curves normalised into one box both go up and say
    nothing: the choice a player is making is *how much liberation per unit of work*, so
    that is what this plots. Work per kilogram along the bottom, mineral freed up the side,
    one curve, no normalising decision to argue with.

    The shape is the whole lesson. It climbs steeply and then **bends over**: liberation
    flattens once a particle is smaller than the mineral grain inside it, because there is
    nothing left to free, while work goes on as the reciprocal square root of size and does
    not flatten at all. Past the bend you are spending real effort to free mineral that is
    already free.

    The marked point is where the product first gets down to grain size. It is not the end
    of the dial, and that is the point.
    """
    w, h = 160, 104
    img = _frame(w, h)
    left, right, top, bottom = 20, w - 6, 10, h - 16
    span = right - left - 1

    hardest = _grind_work(_grind_size(1.0))
    steps = 400
    trail = []
    for i in range(steps + 1):
        setting = i / float(steps)
        microns = _grind_size(setting)
        x = left + int(_grind_work(microns) / hardest * span)
        y = bottom - 1 - int(_grind_liberation(microns) * (bottom - top - 1))
        trail.append((x, y))

    # Under the curve: what this crusher can actually reach, at what price.
    for x, y in trail:
        img.rect(x, y, 1, bottom - y, (28, 40, 35))
    for i, (x, y) in enumerate(trail):
        img.put(x, y, CODEX_GOOD)
        if i:                                   # join the steps so the line never breaks
            previous = trail[i - 1][1]
            for py in range(min(previous, y), max(previous, y) + 1):
                img.put(x, py, CODEX_GOOD)

    # Where the product reaches the size of the grains it is made of.
    grain_work = _grind_work(GRIND["GRAIN_SIZE_MICRONS"])
    at_x = left + int(grain_work / hardest * span)
    at_y = bottom - 1 - int(_grind_liberation(GRIND["GRAIN_SIZE_MICRONS"])
                            * (bottom - top - 1))
    for py in range(top, bottom):
        if py % 3 != 2:
            img.put(at_x, py, CODEX_ACCENT)
    img.rect(at_x - 2, at_y - 2, 5, 1, CODEX_ACCENT)
    img.rect(at_x - 2, at_y + 2, 5, 1, CODEX_ACCENT)
    img.rect(at_x - 2, at_y - 2, 1, 5, CODEX_ACCENT)
    img.rect(at_x + 2, at_y - 2, 1, 5, CODEX_ACCENT)

    img.rect(left - 2, top, 1, bottom - top, CODEX_DIM)
    img.rect(left - 2, bottom, right - left + 2, 1, CODEX_DIM)
    for i in range(4):
        img.rect(left - 5, top + i * (bottom - top) // 3, 3, 1, CODEX_DIM)
        img.rect(left + i * span // 3, bottom + 1, 1, 3, CODEX_DIM)
    return img


def _java_ints(relative, names):
    """The same as _java_constants for interface fields, which carry no modifiers.

    Terminated declares its stud positions as bare `int NAME = 4;` because an interface
    field is already public static final. The strip diagram draws studs where the game
    puts them, so it reads them from there rather than counting pixels off a screenshot.
    """
    source = (ROOT / relative).read_text(encoding="utf-8")
    out = {}
    for name in names:
        match = re.search(r"\bint " + name + r"\s*=\s*(\d+)", source)
        if not match:
            raise SystemExit("constant %s is gone from %s - fix the diagram" % (name, relative))
        out[name] = int(match.group(1))
    return out


STRIP = _java_ints(
    "src/main/java/play/xponer/astronima/wire/Terminated.java",
    ("STRIP_IN_U", "STRIP_POWER_U", "STRIP_OUT_U", "FAULT_V"))
ATLAS = _java_ints(
    "src/main/java/play/xponer/astronima/client/screen/AtlasUi.java",
    ("PANEL_WIDTH", "PANEL_HEIGHT"))


def tex_codex_strip():
    """A machine's terminal strip, and the difference between landed and crossed.

    The rule that is otherwise only three words in the goggles. A stud is one pixel of the
    block's face, and a run is wired to it only when it **ends** there - a run driven
    straight through is passing by, exactly as a cable running past a screw terminal is not
    connected to it.

    Drawn as the case that actually bites: a power cable coming in along the strip's own row
    crosses the enable stud on its way to the power stud. Both wires are on that pixel. Only
    the one that stops there is landed.
    """
    grid = 16
    cell = 7
    w, h = 160, 132
    img = _frame(w, h)
    left = (w - grid * cell) // 2
    top = 10

    def px(u, v):
        """Top-left corner of a face pixel. v counts up the face, y counts down the image."""
        return left + u * cell, top + (grid - 1 - v) * cell

    # The face itself, with a faint grid so a pixel reads as a pixel.
    img.rect(left, top, grid * cell, grid * cell, (32, 38, 44))
    for i in range(grid + 1):
        img.rect(left + i * cell, top, 1, grid * cell, (38, 45, 52))
        img.rect(left, top + i * cell, grid * cell, 1, (38, 45, 52))

    def run(cells, colour):
        for u, v in cells:
            x, y = px(u, v)
            img.rect(x + 1, y + 1, cell - 1, cell - 1, colour)

    # The power cable, coming in along the strip's row and stopping on the power stud.
    power_row = 8
    run([(u, power_row) for u in range(0, STRIP["STRIP_POWER_U"] + 1)], (150, 152, 156))
    # The control line, coming up from below and stopping on the servo stud.
    run([(STRIP["STRIP_IN_U"], v) for v in range(0, STRIP["FAULT_V"] + 1)], (108, 176, 108))

    studs = (
        (STRIP["STRIP_IN_U"], power_row, (96, 132, 210)),        # enable, SIGNAL_IN
        (STRIP["STRIP_POWER_U"], power_row, (198, 176, 128)),    # power
        (STRIP["STRIP_OUT_U"], power_row, (217, 162, 76)),       # working, SIGNAL_OUT
        (STRIP["STRIP_OUT_U"], STRIP["FAULT_V"], (217, 162, 76)),  # stuck
        (STRIP["STRIP_IN_U"], STRIP["FAULT_V"], (96, 132, 210)),   # servo
    )
    for u, v, colour in studs:
        x, y = px(u, v)
        img.rect(x + 2, y + 2, cell - 3, cell - 3, colour)
        img.rect(x + 1, y + 1, cell - 1, 1, (18, 22, 26))
        img.rect(x + 1, y + 1, 1, cell - 1, (18, 22, 26))

    # Landed: the control line stops on the servo stud, so it is ringed.
    x, y = px(STRIP["STRIP_IN_U"], STRIP["FAULT_V"])
    for i in range(cell + 2):
        img.put(x - 1 + i, y - 1, CODEX_GOOD)
        img.put(x - 1 + i, y + cell, CODEX_GOOD)
        img.put(x - 1, y - 1 + i, CODEX_GOOD)
        img.put(x + cell, y - 1 + i, CODEX_GOOD)

    # Crossed: the power cable runs straight over the enable stud on its way to the power
    # stud and is not wired to it. Struck through rather than ringed, because this is the
    # case that looks connected and is not - and it is the one that shipped broken.
    x, y = px(STRIP["STRIP_IN_U"], power_row)
    for i in range(cell):
        img.put(x + i, y + i, CODEX_BAD)
        img.put(x + cell - 1 - i, y + i, CODEX_BAD)
    return img


FALL = _java_constants(
    "src/main/java/play/xponer/astronima/sim/gravity/Microgravity.java",
    ("VANILLA_GRAVITY", "GRAVITY_MULTIPLIER", "VANILLA_SAFE_FALL_BLOCKS", "FATAL_SPEED"))
FALL["FREE_SPEED"] = math.sqrt(
    2 * FALL["VANILLA_GRAVITY"] * FALL["VANILLA_SAFE_FALL_BLOCKS"])


def _fall_speed(blocks):
    """Microgravity.speedAfterFalling. No terminal velocity term, and that is the point."""
    if blocks <= 0:
        return 0.0
    return math.sqrt(2 * FALL["VANILLA_GRAVITY"] * FALL["GRAVITY_MULTIPLIER"] * blocks)


def _fall_damage(speed):
    """Microgravity.impactDamage - quadratic, because kinetic energy is."""
    over = speed - FALL["FREE_SPEED"]
    if over <= 0:
        return 0.0
    span = FALL["FATAL_SPEED"] - FALL["FREE_SPEED"]
    return 20.0 * (over * over) / (span * span)


def tex_codex_fall():
    """What a drop costs here, against how far it was.

    Low gravity produces exactly the wrong intuition. Falls *are* safe here - far safer than
    on Earth - right up until they are not, and the corner is sharp: nothing at all costs
    anything until about fourteen blocks, and a full bar arrives at around sixty-five.

    Two facts make that shape. Damage is measured from the speed vanilla already forgives, so
    ordinary movement sits flat at zero instead of accruing a trickle. And it is quadratic,
    because kinetic energy is - so the deep shaft is not twice the shallow one, it is four
    times.

    The marked point is where a player's own jump lands. It has to be inside the free band:
    a phase whose entire reward is movement cannot punish the movement it just handed out.
    """
    w, h = 160, 104
    img = _frame(w, h)
    left, right, top, bottom = 20, w - 6, 10, h - 16
    span = right - left - 1
    deepest = 80.0

    def at_x(blocks):
        return left + int(min(blocks / deepest, 1.0) * span)

    free_blocks = FALL["FREE_SPEED"] ** 2 / (
        2 * FALL["VANILLA_GRAVITY"] * FALL["GRAVITY_MULTIPLIER"])

    for px in range(span + 1):
        blocks = px / float(span) * deepest
        hurt = min(_fall_damage(_fall_speed(blocks)), 20.0) / 20.0
        y = bottom - 1 - int(hurt * (bottom - top - 1))
        img.rect(left + px, y, 1, bottom - y,
                 (28, 40, 35) if blocks <= free_blocks else (46, 32, 30))
        img.put(left + px, y, CODEX_GOOD if blocks <= free_blocks else CODEX_BAD)

    # Where it first costs anything. The whole safety of the phase is to the left of this.
    edge = at_x(free_blocks)
    for py in range(top, bottom):
        if py % 3 != 2:
            img.put(edge, py, CODEX_WARN)

    # Where a jump of its own lands, which must be inside the free band.
    jump = at_x(5.0)
    img.rect(jump - 2, bottom - 3, 5, 1, CODEX_ACCENT)
    img.rect(jump, bottom - 5, 1, 5, CODEX_ACCENT)

    img.rect(left - 2, top, 1, bottom - top, CODEX_DIM)
    img.rect(left - 2, bottom, right - left + 2, 1, CODEX_DIM)
    for i in range(4):
        img.rect(left - 5, top + i * (bottom - top) // 3, 3, 1, CODEX_DIM)
        img.rect(left + i * span // 3, bottom + 1, 1, 3, CODEX_DIM)
    return img


WEAR = _java_constants(
    "src/main/java/play/xponer/astronima/sim/tool/ToolWear.java",
    ("SHARP", "SPENT_SPEED", "BASE_WEAR_PER_BLOCK", "MIN_EFFECTIVE_HARDNESS"))
HEAD = _java_constants(
    "src/main/java/play/xponer/astronima/sim/tool/ToolHead.java",
    ("GREEN_COMPACT_HARDNESS",))


def _wear_per_block(hardness):
    """ToolWear.wearPerBlock at load 1, both its constants read straight off the class
    even though they are private - a diagram has no getter to call, so it reads the
    field itself, and CodexPortTest is what would notice if that field's MEANING changed
    without its NAME doing so."""
    return WEAR["BASE_WEAR_PER_BLOCK"] / max(WEAR["MIN_EFFECTIVE_HARDNESS"], hardness)


def _tool_edge(hardness, blocks):
    return max(0.0, WEAR["SHARP"] - _wear_per_block(hardness) * blocks)


def _tool_speed(hardness, blocks):
    edge = _tool_edge(hardness, blocks)
    return WEAR["SPENT_SPEED"] + (1.0 - WEAR["SPENT_SPEED"]) * edge


def tex_codex_tool():
    """Mining speed against blocks cut, for a pressed head and a well-forged one.

    Both lines are read off the same law - Archard's, wear proportional to load and
    inverse to hardness - at two different hardnesses, so the gap between them **is**
    the argument that forging is worth doing: a pressed head is not a worse pickaxe, it
    is the same pickaxe on a much shorter clock.

    The floor both lines are drawn toward and never cross is the softlock invariant: a
    spent edge still cuts, slowly, so no sequence of events can leave a player unable to
    reach metal.
    """
    w, h = 160, 100
    img = _frame(w, h)
    left, right, top, bottom = 20, w - 6, 10, h - 16
    span = right - left - 1

    green_life = 1.0 / _wear_per_block(HEAD["GREEN_COMPACT_HARDNESS"])
    forged_hardness = 0.85
    x_max = green_life

    def draw(hardness, colour):
        previous = None
        for px in range(span + 1):
            blocks = px / float(span) * x_max
            speed = _tool_speed(hardness, blocks)
            y = bottom - 1 - int(speed * (bottom - top - 1))
            img.put(left + px, y, colour)
            if previous is not None:
                for py in range(min(previous, y), max(previous, y) + 1):
                    img.put(left + px, py, colour)
            previous = y

    draw(forged_hardness, CODEX_GOOD)
    draw(HEAD["GREEN_COMPACT_HARDNESS"], CODEX_BAD)

    # The floor every edge is worn toward and can never cross.
    floor_y = bottom - 1 - int(WEAR["SPENT_SPEED"] * (bottom - top - 1))
    for px in range(left, right):
        if px % 3 != 2:
            img.put(px, floor_y, CODEX_WARN)

    img.rect(left - 2, top, 1, bottom - top, CODEX_DIM)
    img.rect(left - 2, bottom, right - left + 2, 1, CODEX_DIM)
    for i in range(4):
        img.rect(left - 5, top + i * (bottom - top) // 3, 3, 1, CODEX_DIM)
        img.rect(left + i * span // 3, bottom + 1, 1, 3, CODEX_DIM)
    return img


def _bed_regime(microns, rpm):
    """Wen & Yu and Haider & Levenspiel, with artificial gravity in place of g.

    A port of `CentrifugalBed`, kept to the same handful of lines so the two can be read
    side by side. Every constant in it comes from the Java above.
    """
    omega = 2 * math.pi * max(rpm, 0) / 60.0
    accel = omega * omega * BED["DRUM_RADIUS_M"]
    d = max(microns, 1e-6) * 1e-6
    mu = BED["GAS_VISCOSITY_PAS"]
    rho_g = BED["GAS_DENSITY_KGM3"]
    rho_s = BED["SOLID_DENSITY_KGM3"]
    ar = rho_g * (rho_s - rho_g) * accel * d * d * d / (mu * mu)
    if ar <= 0:
        return "packed"
    umf = (math.sqrt(33.7 * 33.7 + 0.0408 * ar) - 33.7) * mu / (rho_g * d)
    d_star = ar ** (1.0 / 3.0)
    u_star = 1.0 / (18.0 / (d_star * d_star) + 0.5909 / math.sqrt(d_star))
    ut = u_star * (mu * (rho_s - rho_g) * accel / (rho_g * rho_g)) ** (1.0 / 3.0)
    gas = BED["GAS_VELOCITY_MPS"]
    if gas < umf:
        return "packed"
    return "blowing_out" if gas >= ut else "boiling"


def tex_codex_window():
    """The fluidization window, as a map of grain size against drum speed.

    Every column of this image is one grind, and the green in it is the set of drum speeds
    that boil rather than pack or blow out. The band **leans**, and the lean is the whole
    machine: fine dust has to be spun hard to be pinned against the fixed gas flow, and a
    coarse grind packs solid at the speed the dust needed. "There is no better grind, only
    a match" is a sentence; this is the same statement as a place you can point at.
    """
    w, h = 160, 108
    img = _frame(w, h)
    left, right, top, bottom = 20, w - 6, 8, h - 16
    fine, coarse = 20.0, 400.0
    for px in range(left, right):
        along = (px - left) / float(right - left - 1)
        microns = fine * (coarse / fine) ** along
        for py in range(top, bottom):
            up = 1.0 - (py - top) / float(bottom - top - 1)
            rpm = DIAL["MIN_RPM"] * (DIAL["MAX_RPM"] / DIAL["MIN_RPM"]) ** up
            regime = _bed_regime(microns, rpm)
            if regime == "boiling":
                img.put(px, py, CODEX_GOOD)
            elif regime == "packed":
                img.put(px, py, (48, 42, 38))
            else:
                img.put(px, py, (54, 33, 31))
    # axes: spin up the left, grain size along the bottom
    img.rect(left - 2, top, 1, bottom - top, CODEX_DIM)
    img.rect(left - 2, bottom, right - left + 2, 1, CODEX_DIM)
    for i in range(4):
        img.rect(left - 5, top + i * (bottom - top) // 3, 3, 1, CODEX_DIM)
        img.rect(left + i * (right - left) // 3, bottom + 1, 1, 3, CODEX_DIM)
    # the grain the crusher liberates at, which is where most players start
    grain = 120.0
    at = left + int((math.log(grain / fine) / math.log(coarse / fine)) * (right - left - 1))
    img.rect(at, top - 4, 1, bottom - top + 4, CODEX_ACCENT)
    return img


def tex_codex_mond():
    """The two carbonyl temperatures, and the gap between them that does the work.

    Nickel leaves as a gas over one band of temperatures and comes back as metal over a
    higher one. Between them the vessel is busy and gives nothing back - the trap this
    machine actually allows - so that gap is hatched rather than left blank.
    """
    w, h = 160, 96
    img = _frame(w, h)
    top, bottom = 10, h - 14
    low, high = 300.0, 540.0

    def at(kelvin):
        return bottom - int(((kelvin - low) / (high - low)) * (bottom - top))

    for x0 in (26, 96):
        img.rect(x0, top, 26, bottom - top, (30, 36, 42))
        img.rect(x0, top, 1, bottom - top, CODEX_DIM)
        img.rect(x0 + 25, top, 1, bottom - top, CODEX_DIM)

    forming = at(MOND["FORMING_K"])
    formed = at(MOND["FORMING_COMPLETE_K"])
    breaking = at(MOND["DECOMPOSING_K"])
    broken = at(MOND["DECOMPOSING_COMPLETE_K"])

    # left column: where the gas is made. right column: where the metal comes back.
    img.rect(26, formed, 26, forming - formed + 1, CODEX_ACCENT)
    img.rect(96, broken, 26, breaking - broken + 1, CODEX_GOOD)
    # the gap, hatched in the corridor between the two ladders so neither is muddied:
    # warm enough to have formed, too cool to give it back
    for y in range(breaking, formed + 1):
        if y % 3 == 2:
            img.rect(53, y, 43, 1, CODEX_WARN)
    img.rect(52, breaking, 1, formed - breaking + 1, CODEX_WARN)
    img.rect(96, breaking, 1, formed - breaking + 1, CODEX_WARN)
    img.rect(8, top, 1, bottom - top, CODEX_DIM)
    for kelvin in (MOND["FORMING_K"], MOND["FORMING_COMPLETE_K"], MOND["DECOMPOSING_K"],
                   MOND["DECOMPOSING_COMPLETE_K"]):
        img.rect(6, at(kelvin), 5, 1, CODEX_INK)
    return img


def tex_codex_spectrum():
    """The visible spectrum, true wavelength to true colour, every line this tier's
    spectrograph can find marked at its real position.

    Not an illustration of the idea - _wavelength_rgb is the same port WavelengthColor.java
    carries, checked against it by --dump-curves (rule 46). The forbidden line gets a taller,
    warm-coloured tick: it is the one line nothing built so far can actually capture, and the
    diagram says so the same way the codex prose does.
    """
    w, h = 160, 96
    img = _frame(w, h)
    band_x0, band_x1 = 8, 152
    band_y0, band_y1 = 20, 50
    low, high = 380.0, 780.0

    for x in range(band_x0, band_x1):
        t = (x - band_x0) / (band_x1 - band_x0 - 1)
        nm = low + t * (high - low)
        img.rect(x, band_y0, 1, band_y1 - band_y0, _wavelength_rgb(nm))
    img.rect(band_x0, band_y0, band_x1 - band_x0, 1, CODEX_DIM)
    img.rect(band_x0, band_y1 - 1, band_x1 - band_x0, 1, (12, 16, 20))

    def at(nm):
        t = (nm - low) / (high - low)
        return band_x0 + int(t * (band_x1 - band_x0 - 1))

    for name, (nm, forbidden) in sorted(SPECTRAL_LINES.items(), key=lambda kv: kv[1][0]):
        x = at(nm)
        if forbidden:
            img.rect(x, band_y1 + 2, 1, 16, CODEX_WARN)
        else:
            img.rect(x, band_y1 + 2, 1, 9, CODEX_INK)
    return img


# ------------------------------------------------------------------ particle sprites

def _incandescence_frame(size, seed, wobble):
    """One soft ember disc: bright core, long alpha skirt, an organic (not circular) edge.

    Drawn near-white with only alpha shaped, deliberately not tinted here. The renderer
    multiplies this by the particle's own vertex colour, which is BlackBody's real
    temperature colour computed server-side (see IncandescenceOptions) — baking a colour
    into the sprite too would double the physics and let the two drift apart (rule 46's
    concern about a second copy of the same formula, applied to a texture this time).
    """
    img = Img(size, size)
    field = wrap_noise(size, size, 4, seed)
    for y in range(size):
        for x in range(size):
            dx = (x + 0.5 - size / 2) / (size / 2)
            dy = (y + 0.5 - size / 2) / (size / 2)
            d = math.hypot(dx, dy) / wobble
            d *= 0.82 + 0.36 * field[y][x]
            if d >= 1.0:
                continue
            v = min(1.0, (1.0 - d) ** 1.7 * 1.15)
            a = round(v * 255)
            c = round(200 + v * 55)
            img.put(x, y, (c, c, c, a))
    return img


def tex_particle_incandescence(index, frame_count):
    """One frame of an animated ember; SpriteSet steps through these by particle age.

    The per-frame wobble is a slow sine rather than independent noise per frame, so
    consecutive frames stay close to each other and the flicker reads as breathing light
    instead of a slideshow.
    """
    wobble = 0.86 + 0.14 * math.sin(index / frame_count * math.pi * 2)
    return _incandescence_frame(16, 401 + index, wobble)


def tex_particle_regolith(index):
    """One chip of thrown-up rock: an irregular opaque grain, not a soft puff.

    Hard-edged and fully opaque on purpose. A soft alpha skirt would read as dust hanging in
    air, which is exactly the wrong lesson on a body that has none — every grain here is a
    solid fragment on its own ballistic arc (see RegolithBallistics). Drawn near-white with
    only the shape carried, because the particle tints itself per grain so no two are the
    same shade; baking a colour in here too would be a second copy of that choice.
    """
    size = 8
    img = Img(size, size)
    field = wrap_noise(size, size, 3, 811 + index * 37)
    for y in range(size):
        for x in range(size):
            dx = (x + 0.5 - size / 2) / (size / 2)
            dy = (y + 0.5 - size / 2) / (size / 2)
            # A lumpy radius, so the chip is angular rather than a circle.
            d = math.hypot(dx, dy) * (0.72 + 0.55 * field[y][x])
            if d >= 1.0:
                continue
            # A little shading across the grain so it reads as a solid with a lit side.
            v = 0.72 + 0.28 * (1.0 - (dx * 0.5 + dy * 0.5 + 1.0) / 2.0)
            c = round(210 * v + 45)
            img.put(x, y, (c, c, c, 255))
    return img


INCANDESCENCE_FRAMES = 6
REGOLITH_FRAMES = 4
PARTICLES = {
    f"incandescence_{i}": (lambda i=i: tex_particle_incandescence(i, INCANDESCENCE_FRAMES))
    for i in range(INCANDESCENCE_FRAMES)
}
PARTICLES.update({
    f"regolith_{i}": (lambda i=i: tex_particle_regolith(i))
    for i in range(REGOLITH_FRAMES)
})


CODEX = {
    "gauges": tex_codex_gauges,
    "streak": tex_codex_streak,
    "zones": tex_codex_zones,
    "gram": tex_codex_gram,
    "window": tex_codex_window,
    "mond": tex_codex_mond,
    "separations": tex_codex_separations,
    "grind": tex_codex_grind,
    "strip": tex_codex_strip,
    "fall": tex_codex_fall,
    "tool": tex_codex_tool,
    "spectrum": tex_codex_spectrum,
}


# --------------------------------------------------------------------- telescope

def tex_block_telescope_brass():
    """The instrument's own body — base, post, yoke and objective ring all share this one
    panel (design/astra-telescope.md §6, the model rewrite). One material, several shapes:
    Minecraft's own per-face directional lighting is what tells the plinth's top from its
    side, not a separate light/dark texture pair for every part."""
    img = Img(16, 16)
    img.dither(0, 0, 16, 16, BRASS[1], BRASS[2], 0.42)
    img.rect(0, 0, 16, 1, BRASS[4])
    img.rect(0, 0, 1, 16, BRASS[3])
    img.rect(0, 15, 16, 1, BRASS[0])
    img.rect(15, 0, 1, 16, BRASS[0])
    rivets(img, BRASS, spacing=6, offset=2)
    img.scuff(0, 0, 16, 16, BRASS)
    return img


BLOCKS = {
    "asterium_block": tex_asterium_block,
    "astra_altar": tex_astra_altar,
    "telescope_brass": tex_block_telescope_brass,
    "decon_station_side": lambda: _decon(False),
    "decon_station_side_lit": lambda: _decon(True),
    "decon_station_top": tex_block_decon_top,
    "incubator_side": tex_block_incubator,
    "microscope_side": tex_block_microscope,
    "synthesiser_side": tex_block_synthesiser,
    "gas_pipe": tex_block_gas_pipe,
    "ammonia_heat_pipe": tex_block_ammonia_heat_pipe,
    "power_cable": tex_block_power_cable,
    "gas_pump": tex_block_gas_pump,
    "gas_tank": tex_block_gas_tank,
    "gas_valve_0": _valve(0),
    "gas_valve_1": _valve(1),
    "gas_valve_2": _valve(2),
    "gas_valve_3": _valve(3),
    "gas_valve_4": _valve(4),
    "gas_pump_on": tex_block_gas_pump_on,
    "gas_pump_arrow": tex_block_gas_pump_arrow,
    "gas_pump_suction": tex_block_gas_pump_suction,
    "gas_pump_discharge": tex_block_gas_pump_discharge,
    "gas_port_open": tex_block_gas_port_open,
    "gas_tank_side": tex_tank_side,
    "gas_tank_top": lambda: tex_tank_cap(True),
    "gas_tank_bottom": lambda: tex_tank_cap(False),
    "airlock_controller": tex_airlock_controller,
    "airlock_controller_panel": tex_airlock_controller_panel,
    "oxygen_candle_side_lit": tex_block_oxygen_candle_side_lit,
    "oxygen_candle_side_spent": tex_block_oxygen_candle_side_spent,
    "alarm_side_lit": tex_block_alarm_side_lit,
    "gas_port": tex_block_gas_port,
    "asteroid_rock": tex_asteroid_rock,
    "regolith": tex_regolith,
    "hull_plate": tex_hull_plate,
    "painted_hull_plate": tex_painted_hull_plate,
    "painted_insulated_hull_plate": tex_painted_hull_plate,
    "water_ice": tex_water_ice,
    "hematite_ore": tex_hematite_ore,
    "metal_rich_ore": tex_metal_rich_ore,
    "packed_tailings": tex_packed_tailings,
    "ilmenite_ore": tex_ilmenite_ore,
    "fluidized_bed": tex_fluidized_bed,
    "ore_crusher_side": tex_crusher_side,
    "magnetic_separator_side": tex_separator_side,
    "winnowing_table_side": tex_winnowing_table_side,
    "cargo_crate_side": tex_cargo_crate_side,
    "cargo_crate_top": tex_cargo_crate_top,
    "cargo_crate_bottom": tex_cargo_crate_top,
    "cold_forge_side": tex_forge_side,
    "electrolysis_cell": tex_electrolysis_cell,
    "sls_printer": tex_sls_printer,
    "cracking_tower": tex_cracking_tower,
    "polymerizer": tex_polymerizer,
    "acoustic_foam": tex_acoustic_foam,
    "sleeping_bag": tex_sleeping_bag,
    "lbnp_sleeping_bag": tex_lbnp_sleeping_bag,
    "exercise_equipment": tex_exercise_equipment,
    "water_electrolyzer": tex_water_electrolyzer,
    "sabatier_reactor": tex_sabatier_reactor,
    "bosch_reactor": tex_bosch_reactor,
    "troilite_roaster": tex_troilite_roaster,
    "graphitizer": tex_graphitizer,
    "algae_bioreactor": tex_algae_bioreactor,
    "anaerobic_digester": tex_anaerobic_digester,
    "hydroponic_crop_stage0": tex_hydroponic_crop_stage(0),
    "hydroponic_crop_stage1": tex_hydroponic_crop_stage(1),
    "hydroponic_crop_stage2": tex_hydroponic_crop_stage(2),
    "hydroponic_crop_stage3": tex_hydroponic_crop_stage(3),
    "hydroponic_crop_stage3_hardened": tex_hydroponic_crop_stage3_hardened(),
    "sulfuric_acid_plant": tex_sulfuric_acid_plant,
    "heavy_water_cell": tex_heavy_water_cell,
    "titanium_cell": tex_titanium_cell,
    "induction_furnace": tex_induction_furnace,
    "iron_smelter": tex_iron_smelter,
    "vr_simulation_pod": tex_vr_simulation_pod,
    "paraffin_thermal_mass": tex_paraffin_thermal_mass,
    "chlorate_ore": tex_chlorate_ore,
    "mold": tex_mold,
    "gas_pocket_core": tex_gas_pocket_core,
    "scrubber_side": tex_scrubber,
    "dehumidifier_side": tex_dehumidifier,
    "alarm_side": tex_alarm,
    "pre_breathe_station_side": tex_pre_breathe_station,
    "oxygen_candle_side": tex_oxygen_candle,
    "oxygen_candle_top": tex_candle_top,
    "oxygen_candle_bottom": tex_candle_bottom,
    "bulkhead_door_top": lambda: tex_bulkhead_door(True),
    "bulkhead_door_bottom": lambda: tex_bulkhead_door(False),
    "bulkhead_door_locked_top": lambda: tex_bulkhead_door(True, locked=True),
    "bulkhead_door_locked_bottom": lambda: tex_bulkhead_door(False, locked=True),
    "glow_stick": tex_glow_stick,
    "unlit_torch": tex_unlit_torch,
    "cryo_tank": tex_cryo_tank,
    "cryo_cooler": tex_cryo_cooler,
    "freeze_dryer": tex_freeze_dryer,
    "rtg": tex_rtg,
    "halite_ore": tex_halite_ore,
    "fluorite_ore": tex_fluorite_ore,
    "downs_cell": tex_downs_cell,
    "zone_refiner": tex_zone_refiner,
    "hf_digester": tex_hf_digester,
    "storage_frame": tex_storage_frame,
    "storage_drive": tex_storage_drive,
    "storage_terminal": tex_storage_terminal,
    "cleanroom_controller": tex_cleanroom_controller,
    "etch_station": tex_etch_station,
}



# ------------------------------------------------ the one-pixel cube everything is drawn from

def tex_wire():
    """The six texels a 1x1x1 cube actually samples, lit from above and the left.

    **This is the whole reason the wire layer looked flat.** `WireModels.wire()` is a single
    one-pixel cube at texOffs(0, 0), so of the 256 texels in this file it reads exactly six --
    one per face -- and every one of them used to be white. Every trace, every terminal stud,
    every logic part and both ghosts are drawn with that cube, so all of them came out as
    unshaded blocks of flat colour however carefully the rest of the sheet was painted.

    The renderer multiplies this by the wire's insulation colour, so the shading has to be
    **neutral**: a hue here would drag every colour toward it. Greys only, and the lit faces
    stay near full so a red wire is still red.

    Face layout for a w=h=d=1 box at texOffs(0, 0), which is what decides where these go:

        (1,0) down   (2,0) up
        (0,1) east   (1,1) north   (2,1) west   (3,1) south
    """
    img = Img(16, 16)
    # Everything else on the sheet is never sampled; a mid grey keeps the file honest rather
    # than leaving 250 texels of whatever was there before.
    img.rect(0, 0, 16, 16, (200, 200, 200))

    faces = {
        (2, 0): 255,   # up: full, so a tinted wire keeps its colour at its brightest
        (1, 1): 232,   # north
        (2, 1): 220,   # west
        (0, 1): 186,   # east
        (3, 1): 172,   # south
        (1, 0): 138,   # down: deepest, and the face you see least of
    }
    for (x, y), tone in faces.items():
        img.put(x, y, (tone, tone, tone))
    return img



def tex_item_power_fuse(img):
    """A cartridge fuse: two metal caps, a glass body and the element you inspect."""
    body = ramp((86, 92, 104), spread=0.4)
    img.rect(2, 6, 12, 5, body[1])
    img.rect(2, 6, 12, 1, body[4])
    img.rect(2, 10, 12, 1, body[0])
    img.rect(1, 5, 3, 7, STEEL[2])                 # end cap
    img.rect(1, 5, 3, 1, STEEL[4])
    img.rect(12, 5, 3, 7, STEEL[2])
    img.rect(12, 5, 3, 1, STEEL[4])
    img.rect(5, 8, 6, 1, (242, 228, 168))          # the element
    img.put(7, 7, (255, 246, 214))

def tex_item_dose(img):
    """A small vial with a crimped cap and something in it."""
    glass = ramp((190, 208, 216))
    img.rect(6, 3, 4, 2, STEEL[3])            # the cap
    img.rect(6, 3, 4, 1, STEEL[4])
    img.rect(5, 5, 6, 8, glass[3])
    img.rect(5, 5, 1, 8, glass[4])
    img.rect(10, 5, 1, 8, glass[1])
    img.rect(6, 8, 4, 4, (150, 206, 178))     # the fill line and what is under it
    img.rect(6, 8, 4, 1, (206, 236, 220))
    img.rect(5, 12, 6, 1, glass[0])


def tex_item_sulfuric_acid(img):
    """A stoppered glass bottle of corrosive amber-brown liquid, technical-grade H2SO4's own
    real colour from its impurities - a brass hazard band stands in for a warning label."""
    glass = ramp((190, 208, 216))
    img.rect(6, 2, 4, 2, DARK_STEEL[1])       # the stopper
    img.rect(6, 2, 4, 1, DARK_STEEL[3])
    img.rect(5, 4, 6, 9, glass[3])
    img.rect(5, 4, 1, 9, glass[4])
    img.rect(10, 4, 1, 9, glass[1])
    img.rect(6, 6, 4, 6, (120, 78, 26))       # the acid fill
    img.rect(6, 6, 4, 1, (168, 116, 42))
    img.rect(6, 8, 4, 1, BRASS[2])            # the hazard band
    img.rect(5, 13, 6, 1, glass[0])


def tex_item_hydrofluoric_acid(img):
    """A waxy polyethylene bottle, not glass - real HF actually dissolves glass, which is why
    labs store it in plastic. Near-colourless liquid, and a doubled, brighter hazard band than
    sulfuric acid's single brass one, for the one substance this mod treats as the most feared."""
    wax = ramp((222, 224, 214))
    img.rect(6, 2, 4, 2, DARK_STEEL[1])
    img.rect(6, 2, 4, 1, DARK_STEEL[3])
    img.rect(5, 4, 6, 9, wax[3])
    img.rect(5, 4, 1, 9, wax[4])
    img.rect(10, 4, 1, 9, wax[1])
    img.rect(6, 6, 4, 6, (214, 226, 230))
    img.rect(6, 6, 4, 1, (232, 240, 242))
    img.rect(6, 7, 4, 1, (214, 70, 40))
    img.rect(6, 10, 4, 1, (214, 70, 40))
    img.rect(5, 13, 6, 1, wax[0])


def tex_item_fluorosilicic_acid(img):
    """The etch station's own real byproduct - the same waxy plastic bottle hydrofluoric_acid
    uses (fluoride chemistry still eats glass), but a plain pale, slightly cloudy fill and no
    hazard band at all: this mod models no hazard for it (design/halogens.md §45), so it must
    not read as dangerous the way the raw acid deliberately does."""
    wax = ramp((222, 224, 214))
    img.rect(6, 2, 4, 2, DARK_STEEL[1])
    img.rect(6, 2, 4, 1, DARK_STEEL[3])
    img.rect(5, 4, 6, 9, wax[3])
    img.rect(5, 4, 1, 9, wax[4])
    img.rect(10, 4, 1, 9, wax[1])
    img.rect(6, 6, 4, 6, (206, 210, 196))
    img.rect(6, 6, 4, 1, (224, 228, 214))
    img.rect(5, 13, 6, 1, wax[0])


def tex_item_etched_die(img):
    """Wafer-grade silicon's own flat disc (see the 'wafer_silicon' powder swatch), now scored
    with real circuit traces - the visible difference between raw stock and a fabricated part,
    this mod's real electronics gate (design/halogens.md §45)."""
    die = ramp((60, 76, 102), spread=0.12)
    img.rect(3, 3, 10, 10, die[2])
    img.rect(3, 3, 10, 1, die[3])
    img.rect(3, 12, 10, 1, die[0])
    trace = (150, 200, 220)
    img.rect(5, 5, 6, 1, trace)
    img.rect(5, 7, 6, 1, trace)
    img.rect(5, 9, 6, 1, trace)
    img.rect(5, 5, 1, 5, trace)
    img.rect(10, 5, 1, 5, trace)


def tex_item_petri_dish(img):
    """A shallow dish seen at a slight angle: a glass rim, amber agar, and colonies on it.

    Round, because everything else in the item list is a block or a tool and a circle reads
    as laboratory glassware at sixteen pixels where nothing else does.
    """
    agar = ramp((196, 158, 92))
    glass = ramp((188, 206, 214))
    # the dish, as a chunky circle
    for y in range(3, 13):
        span = 6 if y in (3, 12) else (7 if y in (4, 11) else 8)
        img.rect(8 - span // 2 - (span % 2), y, span + (span % 2), 1, agar[2])
    img.rect(5, 3, 6, 1, glass[4])
    img.rect(5, 12, 6, 1, glass[0])
    img.rect(3, 6, 1, 4, glass[1])
    img.rect(12, 6, 1, 4, glass[1])
    img.rect(4, 5, 1, 6, agar[3])
    # colonies: a few pale dots, deliberately not in a pattern
    for (x, y) in ((6, 6), (9, 7), (7, 9), (10, 10), (8, 5)):
        img.put(x, y, (238, 232, 214))
    img.put(6, 7, (216, 208, 186))


def tex_item_power_breaker(img):
    """A panel breaker: a housing with a toggle standing out of it, shown in the ON position.

    Deliberately unlike the fuse, which is a glass cartridge. This is the shape of a thing
    you throw - a body with a lever proud of it - because the whole difference between the
    two parts is that one is replaced and one is operated, and an icon that did not show
    that would be the fuse with different colours.
    """
    pal = ramp((62, 68, 78))
    img.panel(3, 2, 10, 12, pal)
    img.rect(4, 3, 8, 1, pal[4])
    img.rect(4, 12, 8, 1, pal[0])
    img.rect(5, 4, 6, 4, (26, 30, 34))             # the window the lever swings in
    lever = ramp((196, 204, 212))
    img.rect(6, 4, 4, 3, lever[3])                 # thrown to ON: up in its slot
    img.rect(6, 4, 4, 1, lever[4])
    img.put(9, 6, lever[0])
    img.rect(5, 9, 6, 1, (196, 140, 52))           # the terminal bar
    img.put(5, 9, (255, 214, 140))
    img.rect(5, 11, 6, 1, (78, 132, 190))


# ------------------------------------------------ wire-layer logic parts

def part_icon(body, glyph, bubble, pads_in, plunger=None):
    """A logic part, drawn as the thing it actually is on a wall.

    These were blocks with six separate housing textures; they are now components in the
    wire layer, so the icon shows what the player will see when they bolt one down: a
    housing with blue listening pads down one side and an amber driving pad on the other,
    and — for the inverting gates — the bubble that is the real schematic notation for
    "not". Same rules as everything else here: one light source, ramps not colours, a
    darkened outline rather than a black one.
    """
    pal = ramp(body)
    def draw(img):
        img.panel(2, 3, 12, 10, pal)
        img.rect(3, 4, 10, 1, pal[4])              # lit top edge
        img.rect(3, 11, 10, 1, pal[0])             # shadowed bottom edge
        # Listening pads down the left, driving pad on the right.
        for y in pads_in:
            img.rect(1, y, 2, 2, (78, 132, 190))
            img.put(1, y, (150, 196, 236))
        img.rect(13, 7, 2, 2, (196, 140, 52))
        img.put(14, 7, (255, 214, 140))
        if bubble:
            img.rect(11, 7, 2, 2, (238, 242, 245))
            img.put(11, 7, (255, 255, 255))
        if plunger is not None:
            img.rect(6, 6, 4, 4, plunger)
            img.rect(6, 6, 4, 1, tuple(min(255, c + 40) for c in plunger))
        for (x, y, w, h) in glyph:
            img.rect(x, y, w, h, (196, 204, 210))
    return draw


# A cross for the AND family (all of these), a bar for the OR family (any of these), two
# strokes for XOR, one stroke for NOT. Three pixels of pattern is not a label and is not
# trying to be one: it is the second channel behind colour, for a dark room.
GLYPH_AND = [(7, 5, 2, 6), (5, 7, 6, 2)]
GLYPH_OR = [(5, 7, 6, 2)]
GLYPH_XOR = [(5, 5, 2, 2), (7, 7, 2, 2), (9, 9, 2, 2), (9, 5, 2, 2), (5, 9, 2, 2)]
GLYPH_NOT = [(6, 6, 2, 4), (8, 7, 2, 2)]

PAIR = (5, 9)
SINGLE = (7,)

PART_ICONS = {
    "gate_and": part_icon((60, 78, 108), GLYPH_AND, False, PAIR),
    "gate_or": part_icon((75, 92, 58), GLYPH_OR, False, PAIR),
    "gate_xor": part_icon((85, 59, 98), GLYPH_XOR, False, PAIR),
    "gate_nand": part_icon((60, 78, 108), GLYPH_AND, True, PAIR),
    "gate_nor": part_icon((75, 92, 58), GLYPH_OR, True, PAIR),
    "gate_not": part_icon((74, 78, 82), GLYPH_NOT, True, SINGLE),
    "signal_switch": part_icon((74, 78, 82), [], False, (), plunger=(185, 72, 60)),
    "signal_button": part_icon((74, 78, 82), [], False, (), plunger=(110, 42, 34)),
    "power_fuse": tex_item_power_fuse,
    "petri_dish": tex_item_petri_dish,
    "dose": tex_item_dose,
    "power_breaker": tex_item_power_breaker,
}


ITEMS = {
    "gas_analyzer": tex_item_gas_analyzer,
    "geiger_counter": tex_item_geiger_counter,
    "solar_storm_forecaster": tex_item_solar_storm_forecaster,
    "rtg_core": tex_item_rtg_core,
    "oxygen_tank": tex_item_oxygen_tank(True),
    "oxygen_tank_empty": tex_item_oxygen_tank(False),
    "ammonia_canister": tex_item_ammonia_canister(True),
    "ammonia_canister_empty": tex_item_ammonia_canister(False),
    "lithium_hydroxide_cartridge": tex_item_cartridge,
    "hepa_filter": tex_item_hepa_filter,
    "eva_suit": tex_item_eva_suit,
    "bulkhead_door": tex_item_bulkhead_door,
    "iron_rod": tex_item_iron_rod,
    "refractory_lining": tex_item_refractory_lining,
    "precision_bearing": tex_item_precision_bearing,
    "control_board": tex_item_control_board,
    "gas_seal": tex_item_gas_seal,
    "reinforced_frame": tex_item_reinforced_frame,
    "mineral_salts": powder(ramp((208, 202, 186)), 71),
    "chlorate_powder": powder(ramp((214, 206, 148)), 83),
    "tholin_clump": powder(ramp((96, 68, 48)), 97),
    "seismic_probe": tex_item_seismic_probe,
    "striker": tex_item_striker,
    "sealant_patch": tex_item_sealant_patch,
    "latch_set": tex_item_latch_set,
    "calibrated_valve": tex_item_calibrated_valve,
    "insulation_weave": tex_item_insulation_weave,
    "salvaged_circuit": tex_item_salvaged_circuit,
    "data_cell": tex_item_data_cell,
    "cell_compressor": tex_item_cell_compressor,
    "basic_biomonitor_chip": tex_item_basic_biomonitor_chip,
    "pathogen_analyzer_chip": tex_item_pathogen_analyzer_chip,
    "crushed_ore": tex_item_crushed_ore,
    "crushed_ilmenite": powder(ramp((66, 70, 82), spread=0.4), 149),
    "iron_powder": powder(ramp((122, 124, 128), spread=0.35), 151),
    # Titanium sponge, straight off the FFC-Cambridge cathode: a cooler, slightly purplish
    # grey-silver next to iron powder's warmer grey - real titanium sponge's own actual colour.
    "titanium": powder(ramp((176, 172, 186), spread=0.4), 233),
    "titania": powder(ramp((222, 224, 230), spread=0.28), 157),
    "silica_aerogel": powder(ramp((198, 220, 228), spread=0.45), 211),
    # Periclase, real MgO's own mineral name - a duller, warmer off-white than titania's cool
    # bluish-white, the real colour difference between the two oxides.
    "magnesium_oxide": powder(ramp((232, 226, 210), spread=0.3), 241),
    "slag": tex_item_slag,
    "gypsum": tex_item_gypsum,
    "silicon": powder(SILICON_PAL, 173),
    "aluminum": powder(ALUMINUM_PAL, 191),
    # Fresh-cut sodium: brighter and whiter than aluminum's cooler grey - real sodium metal's
    # own colour before it has a chance to tarnish.
    "sodium": powder(ramp((232, 232, 238), spread=0.28), 271),
    # Same real element as plain silicon, same base hue - but real purity reads as uniformity,
    # not a different colour, so the spread tightens hard against silicon's own 0.4 and the base
    # darkens slightly toward a real wafer's polished, near-mirror look.
    "wafer_silicon": powder(ramp((60, 76, 102), spread=0.12), 281),
    "silicon_electrode": tex_item_electrode(SILICON_PAL),
    "aluminum_electrode": tex_item_electrode(ALUMINUM_PAL),
    "iron_nickel_grains": tex_item_grains,
    "platinum_group_grains": tex_item_platinum_grains,
    "tailings": tex_item_tailings,
    "metal_billet": tex_item_billet,
    "tool_head": tex_item_tool_head,
    "hammer_stone": tex_item_hammer_stone,
    "meteoric_pickaxe": tex_item_pickaxe,
    "pry_bar": tex_item_pry_bar,
    "improvised_pickaxe": tex_item_improvised_pickaxe,
    "meteoric_shovel": tex_item_meteoric_shovel,
    "meteoric_axe": tex_item_meteoric_axe,
    # wrench.png is deliberately not generated here any more: the procedural spanner this
    # produced did not read as a wrench at a glance, and it now carries a real reference
    # design supplied directly for the item instead - the same "hand-authored, not this
    # pipeline" exception the title logo already is (see the painterly-GUI-art note above).
    # Re-running this script must not silently revert that choice.
    "wire_snips": tex_item_wire_snips,
    "sintered_frame": tex_item_sintered_frame,
    "polyethylene": powder(ramp((228, 226, 218), spread=0.22), 211),
    "paraffin_wax": powder(ramp((224, 208, 168), spread=0.28), 219),
    "mylar": tex_item_mylar,
    "kapton_tape": tex_item_kapton_tape,
    "carbon_powder": powder(ramp((28, 26, 24), spread=0.4), 233),
    "graphite_powder": powder(GRAPHITE, 241),
    "algae_biomass": powder(ramp((58, 122, 54), spread=0.4), 251),
    "lettuce": tex_item_lettuce,
    "lettuce_seedling": tex_item_lettuce_seedling,
    "crop_waste": tex_item_crop_waste,
    "fertilizer": powder(ramp((84, 66, 40), spread=0.35), 263),
    "pitch_fiber": tex_item_pitch_fiber,
    "stabilized_fiber": tex_item_stabilized_fiber,
    "carbon_fiber": tex_item_carbon_fiber,
    "carbon_composite_plate": tex_item_carbon_composite_plate,
    "sulfuric_acid": tex_item_sulfuric_acid,
    "hydrofluoric_acid": tex_item_hydrofluoric_acid,
    "fluorosilicic_acid": tex_item_fluorosilicic_acid,
    "etched_die": tex_item_etched_die,
    "spectrograph": tex_item_spectrograph,
    "spectral_plate": tex_item_spectral_plate,
    "coherence_meter": tex_item_coherence_meter,
    "gene_sequencer": tex_item_gene_sequencer,
    "astra_field_meter": tex_item_astra_field_meter,
    "astra_collector": tex_item_astra_collector,
    "astra_sounder": tex_item_astra_sounder,
    # design/astra-precipitation.md: precipitated matter, not a mined grain - the same
    # astra-blue reference hue the meter/collector/ambient glow already share (rule 46), heaped
    # the same way every other grain material on this roster is.
    "asterium_grains": powder(ASTRA_GLOW, 241),
    "celestial_atlas": tex_item_celestial_atlas,
    "wide_aperture_lens": tex_item_wide_aperture_lens,
    **PART_ICONS,
    **FILTER_ICONS,
}


# ---------------------------------------------------------------------- writing

def check_codex():
    """Redraw the codex diagrams and report any that differ from what is committed.

    The diagrams read their numbers out of the Java, so they cannot be drawn wrong - but
    they are committed as PNGs, so they can be left behind. Tune a threshold, forget to
    run this file, and the picture goes on teaching the old number with nothing to say so:
    the exact failure the generator was written to avoid, arriving through the back door.

    Exits non-zero listing whatever is stale, so a test can call it.
    """
    stale = []
    for name, build in CODEX.items():
        path = ASSETS / "codex" / f"{name}.png"
        fresh = encode(build())
        if not path.exists() or path.read_bytes() != fresh:
            stale.append(name)
    if stale:
        print("stale codex diagrams (run tools/textures.py): " + ", ".join(sorted(stale)))
        raise SystemExit(1)
    print("codex diagrams are current")


def check_gui_art():
    """Redraw everything in GUI_ART and report any file that differs from what is committed.

    The same gap `check_codex` closes for the codex diagrams, generalised: the atlas panel and
    (design/astra-atlas-redesign-v2.md §3) its eight per-kind icon textures are baked, committed
    PNGs with nothing else in the build checking they still match what this generator would
    actually draw today - not because either was ever hand-edited, but because tuning a shape
    here and forgetting to run this file is exactly as silent as it was for the codex.

    Exits non-zero listing whatever is stale, so a test can call it.
    """
    stale = []
    for name, build in GUI_ART.items():
        path = ASSETS / "gui" / f"{name}.png"
        fresh = encode(build())
        if not path.exists() or path.read_bytes() != fresh:
            stale.append(name)
    if stale:
        print("stale GUI art (run tools/textures.py): " + ", ".join(sorted(stale)))
        raise SystemExit(1)
    print("GUI art is current")


def dump_curves():
    """Print what this file believes the models say, for the Java to check against.

    The diagrams read their *constants* out of the source, so a tuned threshold cannot be
    left behind. Their *formulas* are a different matter: Bond's law, the liberation curve
    and the fluidization correlations are ported here as Python, and a port is a second
    copy of a model. Change the shape of one in Java and the picture goes on drawing the
    old shape with every constant in it perfectly up to date - which is worse than an
    obviously stale number, because everything looks right.

    So the port states itself in numbers and `CodexDiagramFreshnessTest` holds those
    numbers against the real classes. Nothing here is a threshold; it is the shape.
    """
    print("# port curve setting value")
    for i in range(21):
        setting = i / 20.0
        microns = _grind_size(setting)
        print("grind %.4f %.6f %.6f %.6f"
              % (setting, microns, _grind_liberation(microns), _grind_work(microns)))
    for blocks in (0.0, 5.0, 10.0, 14.0, 20.0, 30.0, 45.0, 65.0, 80.0):
        speed = _fall_speed(blocks)
        print("fall %.1f %.6f %.6f" % (blocks, speed, _fall_damage(speed)))
    for hardness in (HEAD["GREEN_COMPACT_HARDNESS"], 0.55, 0.85):
        for blocks in (0.0, 40.0, 80.0, 120.0, 160.0, 250.0, 400.0):
            print("tool %.2f %.1f %.6f" % (hardness, blocks, _tool_speed(hardness, blocks)))
    for microns in (30.0, 60.0, 120.0, 250.0, 500.0):
        for rpm in (40.0, 80.0, 120.0, 200.0, 320.0):
            print("bed %.1f %.1f %s" % (microns, rpm, _bed_regime(microns, rpm)))
    for nm in (300.0, 380.0, 393.4, 396.8, 420.0, 440.0, 490.0, 500.7, 510.0, 527.0, 580.0,
               587.6, 589.0, 589.6, 645.0, 656.3, 700.0, 780.0, 850.0):
        r, g, b = _wavelength_rgb(nm)
        print("wavelength %.1f %d %d %d" % (nm, r, g, b))


def main():
    if "--check-codex" in sys.argv:
        check_codex()
        return
    if "--check-gui-art" in sys.argv:
        check_gui_art()
        return
    if "--dump-curves" in sys.argv:
        dump_curves()
        return
    written = []
    for name, draw in (("suit", icon_suit), ("tank", icon_tank),
                       ("cartridge", icon_cartridge), ("implant", icon_implant)):
        written.append(write(ASSETS / "slot" / f"{name}.png", slot_icon(draw)))

    written.append(write(ASSETS / "entity/eva_suit.png", suit_texture(False)))
    written.append(write(ASSETS / "entity/eva_suit_damaged.png", suit_texture(True)))
    written.append(write(ASSETS / "entity/oxygen_tank.png", tank_texture(True)))
    written.append(write(ASSETS / "entity/oxygen_tank_empty.png", tank_texture(False)))
    written.append(write(ASSETS / "entity/lioh_cartridge.png", cartridge_texture()))
    written.append(write(ASSETS / "entity/gas_valve_wheel.png", wheel_texture()))
    written.append(write(ASSETS / "entity/telescope_tube.png", telescope_tube_texture()))
    written.append(write(ASSETS / "entity/wire.png", tex_wire()))
    written.append(write(ASSETS / "entity/retort_glow.png", tex_retort_glow()))

    for name, build in BLOCKS.items():
        written.append(write(ASSETS / "block" / f"{name}.png", build()))

    # Every machine shares a deck and an underside, so they are generated once here
    # rather than repeated per device.
    for machine in ("scrubber", "dehumidifier", "alarm", "pre_breathe_station",
                    "ore_crusher", "magnetic_separator", "cold_forge",
                    "winnowing_table", "incubator", "microscope", "synthesiser"):
        written.append(write(ASSETS / "block" / f"{machine}_top.png", machine_top()))
        written.append(write(ASSETS / "block" / f"{machine}_bottom.png", machine_bottom()))
    for name, build in CODEX.items():
        written.append(write(ASSETS / "codex" / f"{name}.png", build()))
    for name, build in PARTICLES.items():
        written.append(write(ASSETS / "particle" / f"{name}.png", build()))
    for name, draw in ITEMS.items():
        written.append(write(ASSETS / "item" / f"{name}.png", item(draw)))
    for name, build in GUI_ART.items():
        written.append(write(ASSETS / "gui" / f"{name}.png", build()))

    print(f"wrote {len(written)} textures")


if __name__ == "__main__":
    main()
