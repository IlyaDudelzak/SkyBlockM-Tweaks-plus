package despairscent.skyblockm.tweaks.features.wrench;

import despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Optimistically removes a {@link Blocks#BARRIER} block client-side for up to 1 second
 * when the player Shift+Left-Clicks it with a wrench, allowing rapid dismantling of lines
 * of pipes/wires without waiting for server round-trip latency.
 * <p>
 * If the server confirms the block change (or explicitly sends back a barrier), the pending
 * entry is cleared immediately. If no server block update arrives within 1 second, the
 * original barrier is automatically restored.
 */
public final class WrenchInstantBreakManager {

    private static final long RESTORE_TIMEOUT_MS = 1000L;

    private static final class PendingBreak {
        final BlockState originalState;
        final long expiresAtMs;

        PendingBreak(BlockState originalState, long expiresAtMs) {
            this.originalState = originalState;
            this.expiresAtMs = expiresAtMs;
        }
    }

    private static final ConcurrentHashMap<BlockPos, PendingBreak> PENDING_BREAKS = new ConcurrentHashMap<>();

    private WrenchInstantBreakManager() {
    }

    public static boolean isOptimisticallyRemoved(BlockPos pos) {
        return pos != null && !PENDING_BREAKS.isEmpty() && PENDING_BREAKS.containsKey(pos);
    }

    /**
     * Called at the end of {@code MultiPlayerGameMode.startDestroyBlock} after the server
     * packet has already been sent.
     */
    public static void onWrenchShiftAttackBlock(Minecraft client, BlockPos pos) {
        if (!WrenchCooldownBypass.isEnabled()) {
            return;
        }
        if (client == null || client.level == null || client.player == null || pos == null) {
            return;
        }
        if (!client.player.isShiftKeyDown()) {
            return;
        }
        if (!WrenchCooldownBypass.isWrenchStack(client.player.getMainHandItem())) {
            return;
        }

        BlockState current = client.level.getBlockState(pos);
        if (!current.is(Blocks.BARRIER)) {
            return;
        }

        BlockPos immutablePos = pos.immutable();
        PENDING_BREAKS.put(immutablePos, new PendingBreak(current, System.currentTimeMillis() + RESTORE_TIMEOUT_MS));

        client.level.setBlock(immutablePos, Blocks.AIR.defaultBlockState(), 11);
        ItemDisplayBakingManager.onOptimisticBarrierRemoved(client.level, immutablePos);
    }

    /**
     * Called when an authoritative block update arrives from the server
     * ({@code ClientLevel.setServerVerifiedBlockState}).
     */
    public static void onServerBlockUpdate(BlockPos pos, BlockState serverState) {
        if (PENDING_BREAKS.isEmpty() || pos == null) {
            return;
        }
        PENDING_BREAKS.remove(pos);
    }

    /**
     * Restores any optimistically removed barriers that were not confirmed by the server within 1 second.
     */
    public static void tick(Minecraft client) {
        if (PENDING_BREAKS.isEmpty()) {
            return;
        }
        if (client == null || client.level == null) {
            PENDING_BREAKS.clear();
            return;
        }

        long now = System.currentTimeMillis();
        Iterator<Map.Entry<BlockPos, PendingBreak>> it = PENDING_BREAKS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, PendingBreak> entry = it.next();
            PendingBreak pending = entry.getValue();
            if (now < pending.expiresAtMs) {
                continue;
            }
            BlockPos pos = entry.getKey();
            it.remove();

            if (client.level.isLoaded(pos) && client.level.getBlockState(pos).isAir()) {
                client.level.setBlock(pos, pending.originalState, 11);
                ItemDisplayBakingManager.onBlockChanged(pos, pending.originalState);
            }
        }
    }

    public static void clear() {
        PENDING_BREAKS.clear();
    }
}
