package legacyconnector.v1_12_2.net.minecraft.server.management;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.server.level.ServerLevel;
import org.junit.jupiter.api.Test;

class PlayerChunkMapTest {
    @Test
    void detachedMapHasNoWatchersEvenForExplicitEntries() {
        var map = new PlayerChunkMap((ServerLevel) null);
        assertNull(map.getEntry(-1, 2));
        var entry = map.getOrCreateEntry(-1, 2);
        assertFalse(entry.isSentToPlayers());
        assertFalse(entry.containsPlayer(null));
    }
}
