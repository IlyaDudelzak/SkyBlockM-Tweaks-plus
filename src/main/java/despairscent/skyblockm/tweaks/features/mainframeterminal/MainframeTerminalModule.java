package despairscent.skyblockm.tweaks.features.mainframeterminal;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.wrench.WrenchCooldownBypass;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

/**
 * Coordinates opening the fullscreen {@link MainframeTerminalScreen} when the player
 * right-clicks a {@code computers:monitor} block (main monitor or extender),
 * and intercepts books opened from the terminal into {@link MainframeCodeEditorScreen}.
 */
public final class MainframeTerminalModule {

    private static final long CLICK_MATCH_WINDOW_MS = 1500L;
    private static final long REOPEN_COOLDOWN_MS = 250L;
    private static final long BOOK_EXPECT_TIMEOUT_MS = 1500L;

    @Nullable
    private static BlockPos lastClickPos;
    @Nullable
    private static Direction lastClickFace;
    private static long lastClickTimeMs;
    private static long lastCloseTimeMs;

    @Nullable
    private static MonitorCluster returnClusterAfterBookEdit;
    private static long returnExpectStartMs;
    private static boolean sawBookEditScreen;
    private static boolean allowVanillaBookOnce;

    private MainframeTerminalModule() {
    }

    public static boolean isEnabled() {
        return CONFIG != null && CONFIG.mainframeTerminal != null && CONFIG.mainframeTerminal.enabled;
    }

    public static void init() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (message != null) {
                onServerMessage(Minecraft.getInstance(), message);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(MainframeTerminalModule::onClientTick);
    }

    private static void onClientTick(Minecraft mc) {
        if (returnClusterAfterBookEdit == null) return;
        if (mc == null || mc.player == null || mc.level == null) {
            clearBookEditReturn();
            return;
        }

        Screen current = ModUtils.getScreen(mc);
        if (current instanceof BookEditScreen) {
            if (!allowVanillaBookOnce) {
                openCodeEditorIfBookOpened(mc, returnClusterAfterBookEdit);
                return;
            }
            sawBookEditScreen = true;
            return;
        }

        if (sawBookEditScreen) {
            MonitorCluster cluster = returnClusterAfterBookEdit;
            clearBookEditReturn();
            if (current == null && isEnabled()) {
                openForCluster(mc, cluster);
            }
            return;
        }

        if (System.currentTimeMillis() - returnExpectStartMs > BOOK_EXPECT_TIMEOUT_MS) {
            clearBookEditReturn();
        }
    }

    /**
     * If Minecraft just opened {@link BookEditScreen} for a mainframe book triggered from our terminal,
     * swaps it immediately for the unified {@link MainframeCodeEditorScreen} with all pages merged.
     */
    public static boolean openCodeEditorIfBookOpened(Minecraft mc, MonitorCluster cluster) {
        if (mc == null || mc.player == null || cluster == null) return false;
        if (!(ModUtils.getScreen(mc) instanceof BookEditScreen)) return false;

        InteractionHand hand = InteractionHand.MAIN_HAND;
        ItemStack stack = mc.player.getMainHandItem();
        if (!stack.is(Items.WRITABLE_BOOK)) {
            if (mc.player.getOffhandItem().is(Items.WRITABLE_BOOK)) {
                hand = InteractionHand.OFF_HAND;
                stack = mc.player.getOffhandItem();
            } else {
                return false;
            }
        }

        List<String> pages = MainframeCodeEditorScreen.readBookPages(stack);
        clearBookEditReturn();
        ModUtils.setScreen(mc, new MainframeCodeEditorScreen(cluster, stack, hand, pages));
        return true;
    }

    /**
     * Opens the vanilla {@link BookEditScreen} on user request from {@link MainframeCodeEditorScreen}
     * and returns to {@link MainframeTerminalScreen} once closed.
     */
    public static void openVanillaBookAndReturn(Minecraft mc, ItemStack bookStack, InteractionHand hand, MonitorCluster cluster) {
        if (mc == null || mc.player == null) return;
        returnClusterAfterBookEdit = cluster;
        returnExpectStartMs = System.currentTimeMillis();
        sawBookEditScreen = false;
        allowVanillaBookOnce = true;
        mc.player.openItemGui(bookStack, hand);
    }

    public static void expectBookEditReturn(MonitorCluster cluster) {
        returnClusterAfterBookEdit = cluster;
        returnExpectStartMs = System.currentTimeMillis();
        sawBookEditScreen = false;
        allowVanillaBookOnce = false;
    }

    public static void clearBookEditReturn() {
        returnClusterAfterBookEdit = null;
        sawBookEditScreen = false;
        allowVanillaBookOnce = false;
    }

    public static void markClosed() {
        lastCloseTimeMs = System.currentTimeMillis();
    }

    /**
     * Called at {@code startUseItem} HEAD after custom-block hitbox redirection,
     * before vanilla sends {@code useItemOn} to the server.
     */
    public static void onBeforeUseBlock(Minecraft mc, BlockHitResult blockHit) {
        if (!isEnabled()) return;
        if (mc == null || mc.player == null || mc.level == null) return;
        if (ModUtils.getScreen(mc) != null) return;
        if (mc.player.isShiftKeyDown()) return;
        if (WrenchCooldownBypass.isWrenchStack(mc.player.getMainHandItem())) return;
        if (mc.player.getMainHandItem().is(Items.WRITABLE_BOOK)) return;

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
        if (!isEnabled()) return;
        if (mc == null || mc.player == null || mc.level == null) return;
        if (ModUtils.getScreen(mc) != null) return;
        if (mc.player.isShiftKeyDown()) return;
        if (WrenchCooldownBypass.isWrenchStack(mc.player.getMainHandItem())) return;
        if (mc.player.getMainHandItem().is(Items.WRITABLE_BOOK)) return;

        long now = System.currentTimeMillis();
        if (now - lastCloseTimeMs < REOPEN_COOLDOWN_MS) return;

        BlockPos pos = blockHit.getBlockPos().immutable();
        Direction face = blockHit.getDirection();

        MonitorCluster cluster = MonitorCluster.discoverFromTracker(pos, face);
        if (cluster == null) {
            return;
        }

        if (!cluster.collectDisplays(mc.level).isEmpty()) {
            openForCluster(mc, cluster);
        }
    }

    /**
     * Called from {@code InGameHudMixin#setOverlayMessage} (and {@code ClientReceiveMessageEvents.GAME})
     * when the server confirms monitor connection (e.g. {@code "Терминал подключён. Команды: /t help"}).
     */
    public static void onServerMessage(@Nullable Minecraft mc, @Nullable Component message) {
        if (!isEnabled()) return;
        if (mc == null || mc.player == null || mc.level == null || message == null) return;
        if (ModUtils.getScreen(mc) != null) return;
        if (mc.player.getMainHandItem().is(Items.WRITABLE_BOOK)) return;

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
            if (isEnabled() && ModUtils.getScreen(mc) == null && mc.player != null) {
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
