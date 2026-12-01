package org.kylepitcock.legacyconnector.mixin.compat;

import java.util.List;
import net.neoforged.neoforge.common.MonsterRoomHooks;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;
import org.kylepitcock.legacyconnector.compat.v1_20_1.LegacyDungeonMobHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MonsterRoomHooks.class, remap = false)
public abstract class LegacyMonsterRoomHooksMixin {
    @Shadow(remap = false)
    private static List<MonsterRoomHooks.MobEntry> monsterRoomMobs;

    @Inject(method = "onDataMapsUpdated", at = @At("TAIL"), remap = false, require = 1)
    private static void legacyconnector$mergeLegacyDungeonMobs(DataMapsUpdatedEvent event, CallbackInfo callback) {
        monsterRoomMobs = LegacyDungeonMobHooks.merge(monsterRoomMobs);
    }
}
