package play.xponer.astronima.block.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code 2 H2O -> 2 H2 + O2}: the electrolyzer's own batch yield must keep that real 2:1 mole
 * ratio between hydrogen and oxygen, not just happen to produce both.
 */
class WaterElectrolyzerBlockEntityTest {

    @Test
    void hydrogenComesOffAtTwiceTheOxygen() {
        assertEquals(2.0 * WaterElectrolyzerBlockEntity.O2_PER_BATCH_MOL,
                WaterElectrolyzerBlockEntity.H2_PER_BATCH_MOL, 1e-9,
                "2 H2O -> 2 H2 + O2 is a fixed 2:1 ratio, not two independent numbers");
    }
}
