package play.xponer.astronima.sim.wire;

/**
 * <strong>A test oracle, not production code — and that is deliberate.</strong>
 *
 * <p>This is the surface-level statement of when two faces can carry a connection: the coarse
 * rule that {@link PixelGeometry}, which works a pixel at a time, must never contradict. It lives
 * in the test sources because nothing in the running game asks it — the pixel graph answers every
 * runtime question — and PLAN rule 13 is explicit that a model the game never consults is one no
 * player will ever meet. Keeping it in {@code main} would have been a lie the rule-13 guard
 * correctly refused to accept.
 *
 * <p>Its value is entirely as an <em>independent second opinion</em>. {@code PixelGeometry}
 * derives corners with vector arithmetic; this derives them from three plainly-stated
 * comparisons. Where two implementations of one idea agree over the whole space, neither is
 * likely to be the wrong one — which is the only way to gain confidence in geometry whose
 * failures are invisible rather than loud.
 *
 * <hr>
 *
 * When two lengths of wire are touching.
 *
 * <p>The fiddliest part of a surface-routed wire system, and the one most worth getting right
 * before anything is drawn: a corner that joins when it should not turns two separate circuits
 * into one, and <em>everything still works</em> — the lights come on, the machine runs, and the
 * fault is invisible until the day a player wonders why their logic misbehaves. There is no
 * symptom to debug. So this is pure integer geometry with no world in sight, and its test walks
 * the whole space rather than sampling it.
 *
 * <h2>The three ways wire meets wire</h2>
 * <table>
 *   <tr><th></th><th>Case</th><th>Test</th></tr>
 *   <tr><td>1</td><td><strong>Straight</strong> — two slots on the same surface, side by side.
 *       Wire along a floor.</td>
 *       <td>same face, cells offset perpendicular to it</td></tr>
 *   <tr><td>2</td><td><strong>Inside corner</strong> — the floor meets the wall and the wire
 *       turns up it. Both slots are in the <em>same cell</em>.</td>
 *       <td>same cell, perpendicular faces</td></tr>
 *   <tr><td>3</td><td><strong>Outside corner</strong> — the wire runs off the edge of a block
 *       and wraps down its side. Both slots hang on the <em>same support block</em>.</td>
 *       <td>same support, perpendicular faces</td></tr>
 * </table>
 *
 * <p>Cases 2 and 3 are easy to confuse — both are a right-angle bend on perpendicular faces —
 * and the thing that separates them is exactly which of the two blocks they have in common: the
 * cell for an inside corner, the support for an outside one. Stated that way, each is one
 * comparison and neither can be mistaken for the other.
 *
 * <p><strong>What deliberately does not connect:</strong> two slots on opposite faces of one
 * cell (a floor wire and the ceiling wire above it are a pixel apart and a block apart, and
 * joining them would let a circuit jump a gap), and two slots on the same face stacked along
 * its normal (they are on different surfaces entirely).
 *
 * <p>Colour is checked by the caller, not here — insulated conductors of different colours cross
 * without joining, which is both how a real cable tray works and how this mod gets crossings for
 * free (design/electrical.md §4.3).
 *
 * <p>Minecraft-free (rule 1).
 */
public final class SurfaceAdjacency {

    /** Which surface a pixel lies on — the coarse view, used only to check the fine one. */
    public static WireNode slotOf(WirePixel pixel) {
        return new WireNode(pixel.x(), pixel.y(), pixel.z(), pixel.face());
    }

    /** True when current could pass between these two slots, ignoring colour. */
    public static boolean connects(WireNode a, WireNode b) {
        if (a.equals(b)) {
            return false; // a wire is not connected to itself
        }
        return straight(a, b) || insideCorner(a, b) || outsideCorner(a, b);
    }

    /**
     * Case 1 — the same surface, one cell along it.
     *
     * <p>The offset must be <em>perpendicular</em> to the face. Two floor slots stacked one
     * above the other share a face direction but lie on different floors, and joining them
     * would run current through the air between two storeys.
     */
    public static boolean straight(WireNode a, WireNode b) {
        if (a.face() != b.face()) {
            return false;
        }
        int dx = b.x() - a.x();
        int dy = b.y() - a.y();
        int dz = b.z() - a.z();
        if (manhattan(dx, dy, dz) != 1) {
            return false;
        }
        // Perpendicular to the face means the step has no component along its normal.
        return dx * a.face().dx() + dy * a.face().dy() + dz * a.face().dz() == 0;
    }

    /** Case 2 — the inside of a corner: one cell, two of its walls. */
    public static boolean insideCorner(WireNode a, WireNode b) {
        return a.sharesCellWith(b) && a.face().perpendicularTo(b.face());
    }

    /** Case 3 — the outside of a corner: one block, wire wrapping two of its faces. */
    public static boolean outsideCorner(WireNode a, WireNode b) {
        return a.sharesSupportWith(b) && a.face().perpendicularTo(b.face());
    }

    /**
     * Every slot a wire here could reach, whether or not anything is there.
     *
     * <p>What the router walks and what the network flood-fill asks. Built by enumerating the
     * three cases rather than by guessing at offsets, so it cannot disagree with
     * {@link #connects} — the two would otherwise be a classic pair of nearly-identical
     * implementations, and the router would find routes the network then refused to power.
     */
    public static java.util.List<WireNode> neighbours(WireNode node) {
        java.util.List<WireNode> found = new java.util.ArrayList<>(12);
        for (Face step : Face.values()) {
            // 1: along the surface
            if (step.dot(node.face()) == 0) {
                found.add(node.offset(step));
            }
            // 2: turning up a wall of the same cell
            if (step.perpendicularTo(node.face())) {
                found.add(new WireNode(node.x(), node.y(), node.z(), step));
                // 3: wrapping the edge of the same support block
                found.add(new WireNode(
                        node.supportX() - step.dx(),
                        node.supportY() - step.dy(),
                        node.supportZ() - step.dz(),
                        step));
            }
        }
        return found;
    }

    private static int manhattan(int dx, int dy, int dz) {
        return Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
    }

    private SurfaceAdjacency() {}
}
