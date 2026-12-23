package org.kylepitcock.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LegacyArmor1122Test {
    @Test
    void capsOutOfRangeArmorAtTheLegacyLimitAndKeepsDamagePositive() {
        assertEquals(0.1F, LegacyArmor1122.damageAfterArmorAbsorb(0.5F, 500.0, 100.0, false), 0.00001F);
    }

    @Test
    void bypassArmorSourcesKeepTheirDamage() {
        assertEquals(12.5F, LegacyArmor1122.damageAfterArmorAbsorb(12.5F, 500.0, 100.0, true));
    }

    @Test
    void normalArmorUsesLegacyToughnessReduction() {
        assertEquals(8.0F, LegacyArmor1122.damageAfterArmorAbsorb(10.0F, 10.0, 0.0, false), 0.00001F);
    }
}
