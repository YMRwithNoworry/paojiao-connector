// Run with lib.js in an isolated flat test world with SRParasites 1.10.9 on Hard.
// This scenario changes the overworld evolution phase.
var level = server.overworld();
var types = T("net.minecraft.core.registries.BuiltInRegistries").ENTITY_TYPE;
var id = T("net.minecraft.resources.ResourceLocation");
var world = T("org.kylepitcock.legacyconnector.v1_12_2.bridge.WorldBridge1122").wrap(level);
var save = T("com.dhanantry.scapeandrunparasites.world.SRPSaveData").get(world, 72);
var sample, target, start;
var reloaded = false;

function spawn(phase) {
    save.setEvolutionPhase(0, phase, true, world);
    if (save.getEvolutionPhase(0) != phase) throw new Error("phase " + phase);
    var type = types.get(id.parse("srparasites:sim_human"));
    var mob = type.create(level);
    mob.moveTo(0.5, -60, 0.5, 0, 0);
    mob.setNoAi(true);
    var before = mob.getMaxHealth();
    mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), T("net.minecraft.world.entity.MobSpawnType").COMMAND, null);
    if (!level.addFreshEntity(mob)) throw new Error("spawn failed");
    log.info("HP_PROBE phase=" + phase + " base=" + before + " hp=" + mob.getHealth() + "/" + mob.getMaxHealth());
    return mob;
}

function onTick() {
    var n = server.getTickCount();
    if (start === undefined) {
        start = n;
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set midnight");
        var control = spawn(1);
        sample = spawn(10);
        target = sample.getMaxHealth();
        if (control.getHealth() != control.getMaxHealth()) throw new Error("Control not full");
        if (target <= control.getMaxHealth()) throw new Error("No phase boost");
    } else if (n === start + 2 && !reloaded) {
        log.info("HP_PROBE after spawn=" + sample.getHealth() + "/" + sample.getMaxHealth());
        if (sample.getHealth() != target || sample.getMaxHealth() != target) throw new Error("Health mismatch");
        sample.setHealth(5);
        var tag = sample.saveWithoutId(new (T("net.minecraft.nbt.CompoundTag"))());
        log.info("HP_PROBE saved=" + tag.getFloat("Health") + " current=" + sample.getHealth());
        var restored = sample.getType().create(level);
        sample.discard();
        restored.load(tag);
        if (!restored.getPersistentData().getBoolean("parasite_hp_fix_corrected")) throw new Error("Missing health marker");
        restored.setUUID(T("java.util.UUID").randomUUID());
        if (!level.addFreshEntity(restored)) throw new Error("reload failed");
        if (restored.getHealth() != 5) throw new Error("Join rescaled saved health");
        sample = restored;
        reloaded = true;
    } else if (n >= start + 6) {
        log.info("HP_PROBE restored=" + sample.getHealth() + "/" + sample.getMaxHealth());
        if (sample.getHealth() != 5 || sample.getMaxHealth() != target) throw new Error("Reload changed health");
        log.info("HP_PROBE PASS");
        return true;
    }
    return false;
}
