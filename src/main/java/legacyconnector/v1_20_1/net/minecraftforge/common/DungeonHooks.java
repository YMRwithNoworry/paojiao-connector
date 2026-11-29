package legacyconnector.v1_20_1.net.minecraftforge.common;

import net.minecraft.world.entity.EntityType;
import org.kylepitcock.legacyconnector.compat.v1_20_1.LegacyDungeonMobHooks;

/** Forge 1.20.1 dungeon-mob registration facade for NeoForge 1.21.1. */
public final class DungeonHooks {
    private DungeonHooks() {}

    public static float addDungeonMob(EntityType<?> type, int rarity) {
        return LegacyDungeonMobHooks.addDungeonMob(type, rarity);
    }
}
