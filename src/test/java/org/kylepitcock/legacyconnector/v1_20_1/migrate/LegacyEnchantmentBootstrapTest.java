package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantments;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LegacyEnchantmentBootstrapTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void compatibilityCallbacksCanReadVanillaEnchantmentsWithoutAWorld() {
        MigrateContext.remember(RegistryAccess.EMPTY);
        assertTrue(MigrateContext.provider().lookup(Registries.ENCHANTMENT).isEmpty());
        var custom = new LegacyEnchantment(LegacyEnchantment.Rarity.COMMON, null, new EquipmentSlot[0]) {
            @Override
            protected boolean checkCompatibility(LegacyEnchantment other) {
                return super.checkCompatibility(other) && !HolderCompat.enchantment(Enchantments.SMITE).equals(other);
            }
        };
        var peer = new LegacyEnchantment(LegacyEnchantment.Rarity.COMMON, null, new EquipmentSlot[0]);
        assertTrue(custom.isCompatibleWith(peer));

        var smite = HolderCompat.enchantment(Enchantments.SMITE);
        assertEquals(5, smite.getMaxLevel());
        assertEquals(Enchantments.SMITE, smite.holder().unwrapKey().orElseThrow());
        var world = VanillaRegistries.createLookup();
        var registry = world.lookupOrThrow(Registries.ENCHANTMENT);
        var registeredSmite = LegacyEnchantment.of(registry.getOrThrow(Enchantments.SMITE));
        MigrateContext.remember(world);
        assertSame(registry.getOrThrow(Enchantments.SMITE), smite.holder());
        assertEquals(smite, registeredSmite);
        assertEquals(registeredSmite, smite);
        assertEquals(smite.hashCode(), registeredSmite.hashCode());
        assertFalse(custom.isCompatibleWith(registeredSmite));
    }
}
