package play.xponer.astronima.sim.wire;

/**
 * One place a wire can be: pressed against one face, inside one cell.
 *
 * <p><strong>This is the decision the whole electrical tier rests on.</strong> A wire is not a
 * block and does not own the cell it lies in — it hugs a surface inside it, one pixel thick. So
 * the cell stays free, and a player can lay a run and then build a wall straight through it, the
 * wire disappearing into the wall exactly as it would in a real building. That was the stated
 * requirement, and no block-based scheme — not even a multipart one — can meet it, because
 * anything occupying the block-space competes with the wall.
 *
 * <p>The cell is where the wire <em>is</em>; {@link #supportX()} and friends are the block it is
 * fastened to. Breaking the support drops the wire; building in the cell merely hides it.
 *
 * <p>Minecraft-free (rule 1) — plain ints, so the geometry can be tested completely.
 */
public record WireNode(int x, int y, int z, Face face) {

    /** The block this wire is fastened to. Break it and the wire has nothing to hang on. */
    public int supportX() {
        return x + face.dx();
    }

    public int supportY() {
        return y + face.dy();
    }

    public int supportZ() {
        return z + face.dz();
    }

    /** True when both wires hang on the same block, whatever cell each sits in. */
    public boolean sharesSupportWith(WireNode other) {
        return supportX() == other.supportX()
                && supportY() == other.supportY()
                && supportZ() == other.supportZ();
    }

    /** True when both wires sit in the same cell. */
    public boolean sharesCellWith(WireNode other) {
        return x == other.x && y == other.y && z == other.z;
    }

    /** The same slot on the neighbouring cell in a direction. */
    public WireNode offset(Face direction) {
        return new WireNode(x + direction.dx(), y + direction.dy(), z + direction.dz(), face);
    }
}
