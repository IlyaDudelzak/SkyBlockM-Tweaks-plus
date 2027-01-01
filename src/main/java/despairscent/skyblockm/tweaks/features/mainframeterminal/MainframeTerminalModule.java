package despairscent.skyblockm.tweaks.features.mainframeterminal;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.wrench.WrenchCooldownBypass;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Coordinates opening the fullscreen {@link MainframeTerminalScreen} when the player
 * right-clicks a {@code computers:monitor} block (main monitor or extender).
 */
public final class MainframeTerminalModule {

    private static final long CLICK_MATCH_WINDOW_MS = 1500L;
    private static final long REOPEN_COOLDOWN_MS = 250L;

    @Nullable
    private static BlockPos lastClickPos;
    @Nullable
    private static Direction lastClickFace;
    private static long lastClickTimeMs;
    private static long lastCloseTimeMs;

    private MainframeTerminalModule() {
    }

    public static void init() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (message != null) {
                onServerMessage(Minecraft.getInstance(), message);
            }
        });
    }

    public static void markClosed() {
        lastCloseTimeMs = System.currentTimeMillis();
    }

    /**
     * Called at {@code startUseItem} HEAD after custom-block hitbox redirection,
     * before vanilla sends {@code useItemOn} to the server.
     */
    public static void onBeforeUseBlock(Minecraft mc, BlockHitResult blockHit) {
        if (mc == null || mc.player == null || mc.level == null) return;
        if (ModUtils.getScreen(mc) != null) return;
        if (mc.player.isShiftKeyDown()) return;
        if (WrenchCooldownBypass.isWrenchStack(mc.player.getMainHandItem())) return;

        lastClickPos = blockHit.getBlockPos().immutable();
        lastClickFace = blockHit.getDirection();
        lastClickTimeMs = System.currentTimeMillis();
    }

    /**
     * Called at {@code startUseItem} TAIL right after vanilla sends the interaction packet to the server.
     * If the clicked block is a tracked {@code computers:monitor} with an active {@code TextDisplay},
     * opens the fullscreen terminal immediately.
     */
    public static void onAfterUseBlock(Minecraft mc, BlockHitResult blockHit) {
        if (mc == null || mc.player == null || mc.level == null) return;
        if (ModUtils.getScreen(mc) != null) return;
        if (mc.player.isShiftKeyDown()) return;
        if (WrenchCooldownBypass.isWrenchStack(mc.player.getMainHandItem())) return;

        long now = System.currentTimeMillis();
        if (now - lastCloseTimeMs < REOPEN_COOLDOWN_MS) return;

        BlockPos pos = blockHit.getBlockPos().immutable();
        Direction face = blockHit.getDirection();

        MonitorCluster cluster = MonitorCluster.discoverFromTracker(pos, face);
        if (cluster == null) {
            return;
        }

        // Only open immediately if this monitor already has at least one TextDisplay mounted on it;
        // otherwise wait for the server's "Терминал подключён" confirmation so we don't pop open
        // on unpowered / disconnected monitor blocks.
        if (!cluster.collectDisplays(mc.level).isEmpty()) {
            openForCluster(mc, cluster);
        }
    }

    /**
     * Called from {@code InGameHudMixin#setOverlayMessage} (and {@code ClientReceiveMessageEvents.GAME})
     * when the server confirms monitor connection (e.g. {@code "Терминал подключён. Команды: /t help"}).
     */
    public static void onServerMessage(@Nullable Minecraft mc, @Nullable Component message) {
        if (mc == null || mc.player == null || mc.level == null || message == null) return;
        if (ModUtils.getScreen(mc) != null) return;

        String raw = message.getString();
        if (!isTerminalConnectedMessage(raw)) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastCloseTimeMs < REOPEN_COOLDOWN_MS) return;

        BlockPos targetPos = null;
        Direction targetFace = null;

        if (lastClickPos != null && (now - lastClickTimeMs) <= CLICK_MATCH_WINDOW_MS) {
            targetPos = lastClickPos;
            targetFace = lastClickFace;
        } else if (mc.hitResult instanceof BlockHitResult hit) {
            targetPos = hit.getBlockPos().immutable();
            targetFace = hit.getDirection();
        }

        if (targetPos == null) return;

        MonitorCluster cluster = MonitorCluster.discoverFromTracker(targetPos, targetFace);
        if (cluster == null) {
            cluster = MonitorCluster.discoverFallback(mc.level, targetPos, targetFace);
        }
        if (cluster == null) return;

        final MonitorCluster resolved = cluster;
        mc.execute(() -> {
            if (ModUtils.getScreen(mc) == null && mc.player != null) {
                openForCluster(mc, resolved);
            }
        });
    }

    private static boolean isTerminalConnectedMessage(@Nullable String text) {
        if (text == null || text.isBlank()) return false;
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("терминал подключ")
                || lower.contains("terminal connected")
                || (lower.contains("/t help") && (lower.contains("терминал") || lower.contains("terminal")));
    }

    private static void openForCluster(Minecraft mc, MonitorCluster cluster) {
        lastClickPos = null;
        ModUtils.setScreen(mc, new MainframeTerminalScreen(cluster));
    }
}
