package org.kylepitcock.legacyconnector.compat.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.random.Weight;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.MonsterRoomHooks;
import org.junit.jupiter.api.Test;

class LegacyDungeonMobHooksTest {
    @Test
    void registrationsAccumulateAndMergeWithNeoForgeMonsterRoomWeights() {
        EntityType<?> mob = EntityType.ALLAY;
        assertEquals(12.0f, LegacyDungeonMobHooks.addDungeonMob(mob, 12));
        assertEquals(17.0f, LegacyDungeonMobHooks.addDungeonMob(mob, 5));

        List<MonsterRoomHooks.MobEntry> merged = LegacyDungeonMobHooks.merge(List.of(
                new MonsterRoomHooks.MobEntry(mob, Weight.of(40)),
                new MonsterRoomHooks.MobEntry(EntityType.SKELETON, Weight.of(100))));

        assertEquals(2, merged.size());
        assertEquals(57, merged.get(0).weight().asInt());
        assertTrue(merged.stream().anyMatch(entry -> entry.type() == EntityType.SKELETON && entry.weight().asInt() == 100));
    }
}
