package play.xponer.astronima.sim.gene;

/**
 * What a gene sequencer is carrying — a real scraping from a mature mold colony, run through
 * {@link PcrAmplification} and read against {@link GelElectrophoresis} (design/gene-sequencer.md
 * §3c). The sequencer is the notebook, the same shape {@code sim.lab.Culture} already is for
 * {@code PetriDishItem} — one item id, state on the stack, not a second item per state.
 *
 * <p>Minecraft-free (rule 1); the codec lives on the item, matching {@code Culture}'s own
 * boundary.
 */
public record GeneticSample(boolean hasSample, PcrAmplification.Result pcrResult, boolean verified) {

    public static final GeneticSample EMPTY = new GeneticSample(false, null, false);

    public static GeneticSample sampled() {
        return new GeneticSample(true, null, false);
    }

    /** A fresh PCR attempt - whatever verification a previous attempt earned does not carry
     *  forward onto a new, possibly worse read. */
    public GeneticSample withPcrResult(PcrAmplification.Result result) {
        return new GeneticSample(true, result, false);
    }

    public GeneticSample readAsVerified() {
        return new GeneticSample(hasSample, pcrResult, true);
    }

    public boolean isAmplified() {
        return pcrResult == PcrAmplification.Result.AMPLIFIED;
    }
}
