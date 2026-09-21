package play.xponer.astronima.sim.gene;

/**
 * Real gel electrophoresis: DNA fragments separated by size, smaller travelling farther through
 * the gel — a real log-linear relationship, the same shape {@code sim.lab.DiscDiffusion}'s own
 * real {@code zone ∝ −log10(MIC)} formula already uses (design/gene-sequencer.md §0).
 *
 * <p>The radiotrophic marker's own real primers always amplify to the same real fixed size —
 * real specific PCR product size is consistent run to run — so {@link #MARKER_SIZE_BP} is a fixed
 * real number, not a randomized one; {@link #DECOY_SIZES_BP} are real non-specific bands at other
 * real fixed sizes a player must not mistake for it.
 *
 * <p>Minecraft-free (rule 1).
 */
public final class GelElectrophoresis {

    public static final int MARKER_SIZE_BP = 520;
    public static final int[] DECOY_SIZES_BP = {180, 950};

    private static final int MIN_SIZE_BP = 100;
    private static final int MAX_SIZE_BP = 2000;
    private static final double LANE_LENGTH_MM = 60.0;
    private static final double READ_TOLERANCE_MM = 3.0;

    /** How far a fragment of this real size travels down the real lane - smaller travels
     *  farther, the real log-linear relationship. */
    public static double travelMm(int sizeBp) {
        double t = (Math.log10(MAX_SIZE_BP) - Math.log10(sizeBp))
                / (Math.log10(MAX_SIZE_BP) - Math.log10(MIN_SIZE_BP));
        return Math.clamp(t, 0.0, 1.0) * LANE_LENGTH_MM;
    }

    public static double markerTravelMm() {
        return travelMm(MARKER_SIZE_BP);
    }

    /** Whether a clicked lane position reads as the real marker band, within a real tolerance
     *  a ruler read against a rendered band actually has. */
    public static boolean isMarkerBand(double clickedMm) {
        return Math.abs(clickedMm - markerTravelMm()) <= READ_TOLERANCE_MM;
    }

    private GelElectrophoresis() {}
}
