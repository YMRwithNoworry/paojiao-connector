// Run with tools/dev/benchmark-srp.ps1. The integrated tick sample ends before the scan benchmark.
var level = server.overworld();
var player, started, outstanding, map, previousTick;
var ticks = [], scans = [], allocations = [];
var clock = T("java.lang.System");
var bean = T("java.lang.management.ManagementFactory").getThreadMXBean();
var threadId = T("java.lang.Thread").currentThread().getId();
var registry = T("net.minecraft.core.registries.BuiltInRegistries").ENTITY_TYPE;

function command(line) {
    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), line);
}

function parasites() {
    var it = level.getAllEntities().iterator();
    var count = 0;
    while (it.hasNext()) {
        if (registry.getKey(it.next().getType()).getNamespace() === "srparasites") count++;
    }
    return count;
}

function scan(cx, cz, rounds) {
    var sent = 0;
    for (var i = 0; i < rounds; i++) {
        for (var x = cx - 7; x <= cx + 7; x++) {
            for (var z = cz - 7; z <= cz + 7; z++) {
                var entry = map.getEntry(x, z);
                if (entry !== null && entry.isSentToPlayers()) sent++;
            }
        }
    }
    return sent;
}

function percentile(values, fraction) {
    values.sort(function(a, b) { return a - b; });
    return values[Math.ceil(fraction * values.length) - 1];
}

// Compare with the original watcher-list query outside both timing windows.
function verifyTracking(center) {
    var ChunkPos = T("net.minecraft.world.level.ChunkPos");
    var modern = level.getChunkSource().chunkMap;
    var legacyPlayer = T("org.kylepitcock.legacyconnector.v1_12_2.bridge.EntityBridge1122").wrap(player);
    for (var x = center.x - 10; x <= center.x + 10; x++) {
        for (var z = center.z - 10; z <= center.z + 10; z++) {
            var pos = new ChunkPos(x, z);
            var watchers = modern.getPlayers(pos, false);
            var expected = !watchers.isEmpty() && modern.getChunkToSend(pos.toLong()) !== null;
            if (map.isPlayerWatchingChunk(legacyPlayer, x, z) !== watchers.contains(player)) {
                throw new Error("Watcher mismatch at " + pos);
            }
            if (map.isSentToPlayers(x, z) !== expected) throw new Error("Tracking mismatch at " + pos);
        }
    }
    if (!map.isSentToPlayers(center.x, center.z)) throw new Error("Center chunk missing");
    player.connection.chunkSender.markChunkPendingToSend(modern.getChunkToSend(center.toLong()));
    if (map.isSentToPlayers(center.x, center.z)) throw new Error("Pending chunk reported as sent");
}

function onTick() {
    // More than one legacy platform can register the script listener.
    var n = server.getTickCount();
    if (n === previousTick) return false;
    previousTick = n;
    if (started === undefined) {
        started = n;
        command("gamerule doDaylightCycle false");
        command("time set midnight");
        player = realPlayer("SrpBenchmark");
        var ClientInformation = T("net.minecraft.server.level.ClientInformation");
        var info = player.clientInformation();
        player.updateOptions(new ClientInformation(info.language(), 8, info.chatVisibility(), info.chatColors(),
            info.modelCustomisation(), info.mainHand(), info.textFilteringEnabled(), info.allowsListing()));
        player.setInvulnerable(true);
        outstanding = player.connection.chunkSender.getClass().getDeclaredField("unacknowledgedBatches");
        outstanding.setAccessible(true);
        var world = T("org.kylepitcock.legacyconnector.v1_12_2.bridge.WorldBridge1122").wrap(level);
        map = world.getPlayerChunkMap();
        var save = T("com.dhanantry.scapeandrunparasites.world.SRPSaveData").get(world, 72);
        save.setEvolutionPhase(0, 1, true, world);
        if (save.getEvolutionPhase(0) != 1 || !bean.isThreadAllocatedMemoryEnabled()) {
            throw new Error("Requires phase 1 and thread allocation counters");
        }
    }
    var elapsed = n - started;
    // The embedded connection has no client to acknowledge batches.
    var sender = player.connection.chunkSender;
    if (outstanding.getInt(sender) > 0) sender.onChunkBatchReceivedByClient(32);
    if (elapsed <= 300) return false;
    if (elapsed <= 800) {
        ticks.push(server.getTickTimesNanos()[n % 100] / 1e6);
        return false;
    }
    var center = player.chunkPosition();
    var rounds = 50;
    var before = bean.getThreadAllocatedBytes(threadId);
    var start = clock.nanoTime();
    var sent = scan(center.x, center.z, rounds);
    var micros = (clock.nanoTime() - start) / 1000 / rounds;
    var bytes = (bean.getThreadAllocatedBytes(threadId) - before) / rounds;
    if (elapsed <= 830) return false;
    var visible = scan(center.x, center.z, 1);
    if (visible !== 225 || sent !== visible * rounds) throw new Error("Unstable chunk coverage " + visible);
    scans.push(micros);
    allocations.push(bytes);
    if (scans.length < 60) return false;
    var count = parasites();
    if (count === 0 || ticks.length !== 500) throw new Error("Invalid workload");
    verifyTracking(center);
    // Exercise the multi-player path while only the first player's chunk is pending.
    var second = realPlayer("SrpWatcher");
    var modern = level.getChunkSource().chunkMap;
    second.setChunkTrackingView(player.getChunkTrackingView());
    second.connection.chunkSender.dropChunk(second, center);
    if (!modern.getPlayers(center, false).contains(second) || !map.isSentToPlayers(center.x, center.z)) {
        throw new Error("Second watcher missing");
    }
    log.info("SRP_BENCH " + JSON.stringify({
        tickMedianMs: percentile(ticks, 0.5), tickP95Ms: percentile(ticks, 0.95),
        scanMedianUs: percentile(scans, 0.5), scanP95Us: percentile(scans, 0.95),
        scanMedianBytes: percentile(allocations, 0.5), visible: visible, srpEntities: count
    }));
    return true;
}
