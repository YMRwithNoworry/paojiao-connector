package org.kylepitcock.legacyconnector.v1_12_2.compat.srparasites;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class SrpSpawnCompat1122Test {
    @Test
    void correctsUnderfilledParasitesOnlyForValidLivingHealth() {
        assertTrue(SrpSpawnCompat1122.needsHealthCorrection(3, 15));
        assertTrue(SrpSpawnCompat1122.needsHealthCorrection(15, 16.05F));
        assertFalse(SrpSpawnCompat1122.needsHealthCorrection(15, 15));
        assertFalse(SrpSpawnCompat1122.needsHealthCorrection(15, 15.00001F));
        assertFalse(SrpSpawnCompat1122.needsHealthCorrection(0, 15));
        assertFalse(SrpSpawnCompat1122.needsHealthCorrection(15, Float.POSITIVE_INFINITY));
    }

    @Test
    void samplesTheFirstSectionOfModernFlatWorlds() {
        Random random = new Random(42);
        boolean sampledSurface = false;
        for (int i = 0; i < 128; i++) {
            int y = SrpSpawnCompat1122.spawnY(random, -60, -64);
            assertTrue(y >= -64 && y < -48);
            if (y == -60) sampledSurface = true;
        }
        assertTrue(sampledSurface);
    }

    @Test
    void preservesTheOriginalRollForOrdinaryTerrain() {
        Random original = new Random(17);
        Random adapted = new Random(17);
        for (int floor : new int[]{-64, 0}) {
            for (int height : new int[]{4, 15, 16, 63, 64, 80, 150}) {
                int bound = (height / 16 + 1) * 16;
                assertEquals(original.nextInt(bound), SrpSpawnCompat1122.spawnY(adapted, height, floor));
            }
        }
    }

    @Test
    void parsesTheLegacyMaximumAndMinimumCountFields() {
        assertEquals(3, SrpSpawnCompat1122.rollLegacySpawnCount(new String[]{"srparasites:buglin", "3", "3"}, new Random(1)));
        for (int seed = 0; seed < 100; seed++) {
            int count = SrpSpawnCompat1122.rollLegacySpawnCount(
                    new String[]{"srparasites:buglin", "2", "1"}, new Random(seed));
            assertTrue(count == 1 || count == 2);
        }
    }
}
