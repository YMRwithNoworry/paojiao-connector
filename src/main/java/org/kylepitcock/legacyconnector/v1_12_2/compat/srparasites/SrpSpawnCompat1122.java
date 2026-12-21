package org.kylepitcock.legacyconnector.v1_12_2.compat.srparasites;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.StatesBridge1122;

/** Spawn helpers for SRP's custom spawner and the legacy spawnM entry point. */
public final class SrpSpawnCompat1122 {
    private SrpSpawnCompat1122() {}

    public static BlockPos getRandomChunkPosition(World world, int chunkX, int chunkZ) {
        var chunk = world.getChunk(chunkX, chunkZ);
        int x = chunkX * 16 + world.rand.nextInt(16);
        int z = chunkZ * 16 + world.rand.nextInt(16);
        int height = chunk.getHeight(new BlockPos(x, 0, z));
        int floor = world.mcc$access().getMinBuildHeight();
        int y = spawnY(world.rand, height, floor);
        return new BlockPos(x, y, z);
    }

    static int spawnY(Random random, int height, int floor) {
        // Keep SRP's original sampling density above zero. A modern flat world starts four blocks above -64.
        int base = height <= 0 ? floor : Math.max(0, floor);
        int range = MathHelper.roundUp(height - base + 1, 16);
        return base + random.nextInt(Math.max(1, range));
    }

    public static IBlockState spawnBlockState(World world, BlockPos pos) {
        // Only this spawner can read below zero. Other 1.12 mods index section arrays with y >> 4.
        if (pos.getY() >= 0) return world.getBlockState(pos);
        var state = StatesBridge1122.toLegacy(world.mcc$state(pos.mcc$modern()));
        return state != null ? state : world.getBlockState(pos);
    }

    public static int rollLegacySpawnCount(String[] parts, Random random) {
        int maximum = Integer.parseInt(parts[1]);
        int minimum = Integer.parseInt(parts[2]);
        return maximum == minimum ? minimum : random.nextInt(maximum - minimum + 1) + minimum;
    }
}
