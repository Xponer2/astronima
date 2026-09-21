package play.xponer.astronima.client.hud;

/**
 * Where everything sits on the gene sequencer's own bench — the same "free of {@code Screen}"
 * reasoning {@code DishLayout} already carries: geometry that lives inside a {@code Screen} cannot
 * be loaded by a unit test.
 */
public final class GeneSequencerLayout {

    public static final int WIDTH = 300;
    public static final int HEIGHT = 190;
    public static final int MARGIN = 8;

    /** The PCR/gel view, big and square — a real instrument face, not a plate. */
    public static Layout.Box view() {
        return new Layout.Box("view", MARGIN, MARGIN, 120, 120);
    }

    /** The readout: what the sample carries so far. */
    public static Layout.Box readout() {
        return new Layout.Box("readout", 136, MARGIN, WIDTH - 136 - MARGIN, 120);
    }

    /** The operations, along the bottom, with the hold bar under them. */
    public static Layout.Box tools() {
        return new Layout.Box("tools", MARGIN, 134, WIDTH - MARGIN * 2, HEIGHT - 134 - MARGIN);
    }

    public static Layout plan() {
        Layout layout = new Layout("gene_sequencer", WIDTH, HEIGHT);
        for (Layout.Box box : new Layout.Box[] {view(), readout(), tools()}) {
            layout.reserve(box.name(), box.x(), box.y(), box.width(), box.height());
        }
        return layout;
    }

    private GeneSequencerLayout() {}
}
