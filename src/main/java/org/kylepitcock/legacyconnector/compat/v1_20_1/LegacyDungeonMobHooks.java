package org.kylepitcock.legacyconnector.compat.v1_20_1;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.util.random.Weight;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.MonsterRoomHooks;

/** Holds Forge 1.20.1 dungeon-spawner additions until NeoForge rebuilds its monster-room data map. */
public final class LegacyDungeonMobHooks {
    private static final Map<EntityType<?>, Integer> LEGACY_WEIGHTS = new LinkedHashMap<>();
    private static final Map<EntityType<?>, Integer> ADDITIONAL_WEIGHTS = new LinkedHashMap<>();

    static {
        LEGACY_WEIGHTS.put(EntityType.SKELETON, 100);
        LEGACY_WEIGHTS.put(EntityType.ZOMBIE, 200);
        LEGACY_WEIGHTS.put(EntityType.SPIDER, 100);
    }

    private LegacyDungeonMobHooks() {}

    public static synchronized float addDungeonMob(EntityType<?> type, int rarity) {
        Objects.requireNonNull(type, "type");
        if (rarity <= 0) {
            throw new IllegalArgumentException("Rarity must be greater than zero");
        }

        int total = LEGACY_WEIGHTS.merge(type, rarity, Integer::sum);
        ADDITIONAL_WEIGHTS.merge(type, rarity, Integer::sum);
        return total;
    }

    public static synchronized List<MobWeight> additions() {
        List<MobWeight> additions = new ArrayList<>(ADDITIONAL_WEIGHTS.size());
        ADDITIONAL_WEIGHTS.forEach((type, weight) -> additions.add(new MobWeight(type, weight)));
        return List.copyOf(additions);
    }

    public static List<MonsterRoomHooks.MobEntry> merge(List<MonsterRoomHooks.MobEntry> current) {
        List<MonsterRoomHooks.MobEntry> merged = new ArrayList<>(current);
        for (MobWeight addition : additions()) {
            int existingIndex = -1;
            for (int i = 0; i < merged.size(); i++) {
                if (merged.get(i).type() == addition.type()) {
                    existingIndex = i;
                    break;
                }
            }
            if (existingIndex >= 0) {
                MonsterRoomHooks.MobEntry existing = merged.get(existingIndex);
                merged.set(existingIndex, new MonsterRoomHooks.MobEntry(addition.type(),
                        Weight.of(existing.weight().asInt() + addition.weight())));
            } else {
                merged.add(new MonsterRoomHooks.MobEntry(addition.type(), Weight.of(addition.weight())));
            }
        }
        return List.copyOf(merged);
    }

    public record MobWeight(EntityType<?> type, int weight) {}
}
