package legacyconnector.v1_20_1;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;

/** Static replacements for Forge 1.20.1 calls whose meaning changed; the 1.20.1 translator redirects the call sites here ({@code CallRewrites1201}). */
public final class Compat1201 {
    private Compat1201() {
    }

    /** Replaces 1.20.1's removed enum lookup while retaining its type/index semantics. */
    public static net.minecraft.world.entity.EquipmentSlot equipmentSlotByTypeAndIndex(
            net.minecraft.world.entity.EquipmentSlot.Type type, int index) {
        for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            if (slot.getType() == type && slot.getIndex() == index) return slot;
        }
        throw new IllegalArgumentException("No equipment slot for type " + type + " and index " + index);
    }

    /** 1.20.1 exposed this predicate directly; in 1.21.1 it is the distinction between causing and direct entities. */
    public static boolean damageSourceIsIndirect(net.minecraft.world.damagesource.DamageSource source) {
        return source.getEntity() != source.getDirectEntity();
    }

    /** Forge's {@code IEventBus.post} returned true when a listener cancelled the event; NeoForge's returns the event. */
    public static boolean post(IEventBus bus, Event event) {
        bus.post(event);
        return event instanceof ICancellableEvent cancellable && cancellable.isCanceled();
    }

    /** Forge 1.20.1 allowed a null entity to request an empty raycast context. */
    public static ClipContext clipContext(Vec3 from, Vec3 to, ClipContext.Block block, ClipContext.Fluid fluid, Entity entity) {
        return entity == null ? new ClipContext(from, to, block, fluid, CollisionContext.empty())
                : new ClipContext(from, to, block, fluid, entity);
    }

    /** {@code new CompoundIngredient(list) {}} (an anonymous subclass that opened the constructor): NeoForge's final class through its factory. */
    public static net.minecraft.world.item.crafting.Ingredient compoundIngredient(java.util.List<net.minecraft.world.item.crafting.Ingredient> children) {
        return net.neoforged.neoforge.common.crafting.CompoundIngredient.of(children.toArray(new net.minecraft.world.item.crafting.Ingredient[0]));
    }

    /**
     * Palladium 4.5.x's addon-pack folder is a child of the game directory. Minecraft
     * 1.21.1 requires the repository's symlink validator explicitly; use the same
     * allowed_symlinks.txt policy as the game's own pack discovery.
     */
    public static net.minecraft.server.packs.repository.FolderRepositorySource folderRepositorySource(
            java.nio.file.Path folder,
            net.minecraft.server.packs.PackType packType,
            net.minecraft.server.packs.repository.PackSource packSource) {
        java.nio.file.Path gameDirectory = folder.getParent();
        if (gameDirectory == null) {
            throw new IllegalArgumentException("Palladium addon-pack directory has no game-directory parent: " + folder);
        }
        net.minecraft.world.level.validation.DirectoryValidator validator =
                net.minecraft.world.level.storage.LevelStorageSource.parseValidator(
                        gameDirectory.resolve("allowed_symlinks.txt"));
        return new net.minecraft.server.packs.repository.FolderRepositorySource(
                folder, packType, packSource, validator);
    }

    
    /**
     * Minecraft 1.21.1 uses resource-pack format 34 and data-pack format 48.
     * Keep Palladium's generated pack.mcmeta accurate for the PackType being loaded.
     */
    public static int packFormat(net.minecraft.server.packs.PackType packType) {
        if (packType == null) {
            throw new IllegalArgumentException("Palladium addon-pack type must not be null");
        }
        return packFormat(packType.name());
    }

    /** Palladium extends PackType with ADDON; its pack.mcmeta pack_format follows the resource-pack format. */
    static int packFormat(String packTypeName) {
        return switch (packTypeName) {
            case "CLIENT_RESOURCES", "ADDON" -> 34;
            case "SERVER_DATA" -> 48;
            default -> throw new IllegalArgumentException("Unsupported Palladium addon-pack type: " + packTypeName);
        };
    }

}
