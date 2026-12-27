package despairscent.skyblockm.tweaks.features.blocktracker;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Client commands under {@code /sbm_blocks} for inspecting and verifying tracked custom blocks.
 */
public final class BlockTrackerCommands {

    private BlockTrackerCommands() {
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        //? if >=26.1 {
        /*var root = net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("sbm_blocks")
                .executes(ctx -> sendLines(ctx.getSource(), buildStatsReport()))
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("stats")
                        .executes(ctx -> sendLines(ctx.getSource(), buildStatsReport())))
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("look")
                        .executes(ctx -> sendLines(ctx.getSource(), buildLookReport())))
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("rescan")
                        .executes(ctx -> sendLines(ctx.getSource(), buildRescanReport())))
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("at")
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument("x", IntegerArgumentType.integer())
                                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument("y", IntegerArgumentType.integer())
                                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument("z", IntegerArgumentType.integer())
                                                .executes(ctx -> sendLines(ctx.getSource(), buildAtReport(new BlockPos(
                                                        IntegerArgumentType.getInteger(ctx, "x"),
                                                        IntegerArgumentType.getInteger(ctx, "y"),
                                                        IntegerArgumentType.getInteger(ctx, "z")
                                                ))))))))
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("nearby")
                        .executes(ctx -> sendLines(ctx.getSource(), buildNearbyReport(6)))
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument("radius", IntegerArgumentType.integer(1, 32))
                                .executes(ctx -> sendLines(ctx.getSource(), buildNearbyReport(IntegerArgumentType.getInteger(ctx, "radius"))))))
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("find")
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument("query", StringArgumentType.greedyString())
                                .executes(ctx -> sendLines(ctx.getSource(), buildFindReport(StringArgumentType.getString(ctx, "query"))))));
        *///?} else {
        var root = net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("sbm_blocks")
                .executes(ctx -> sendLines(ctx.getSource(), buildStatsReport()))
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("stats")
                        .executes(ctx -> sendLines(ctx.getSource(), buildStatsReport())))
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("look")
                        .executes(ctx -> sendLines(ctx.getSource(), buildLookReport())))
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("rescan")
                        .executes(ctx -> sendLines(ctx.getSource(), buildRescanReport())))
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("at")
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument("x", IntegerArgumentType.integer())
                                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument("y", IntegerArgumentType.integer())
                                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument("z", IntegerArgumentType.integer())
                                                .executes(ctx -> sendLines(ctx.getSource(), buildAtReport(new BlockPos(
                                                        IntegerArgumentType.getInteger(ctx, "x"),
                                                        IntegerArgumentType.getInteger(ctx, "y"),
                                                        IntegerArgumentType.getInteger(ctx, "z")
                                                ))))))))
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("nearby")
                        .executes(ctx -> sendLines(ctx.getSource(), buildNearbyReport(6)))
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument("radius", IntegerArgumentType.integer(1, 32))
                                .executes(ctx -> sendLines(ctx.getSource(), buildNearbyReport(IntegerArgumentType.getInteger(ctx, "radius"))))))
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("find")
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument("query", StringArgumentType.greedyString())
                                .executes(ctx -> sendLines(ctx.getSource(), buildFindReport(StringArgumentType.getString(ctx, "query"))))));
        //?}
        dispatcher.register(root);
    }

    private static int sendLines(FabricClientCommandSource source, List<String> lines) {
        for (String line : lines) {
            source.sendFeedback(Component.literal(line));
        }
        return 1;
    }

    public static List<String> buildStatsReport() {
        List<String> lines = new ArrayList<>();
        ResourcePackBlockIndex.Snapshot snap = ResourcePackBlockIndex.getSnapshot();
        Map<String, Integer> counts = CustomBlockWorldTracker.getBlockCounts();

        lines.add("§6=== SkyBlockM Custom Block Tracker ===");
        lines.add("§7Ресурспак: §f" + snap.getTotalMappedModels() + " §7моделей (§a" + snap.getUniqueBlockTypes()
                + " §7уникальных блоков) в §f" + snap.getIndexedItemCount() + " §7предметах и §f"
                + snap.getOverriddenBlockCount() + " §7blockstates (" + snap.getReloadDurationMs() + " ms)");
        lines.add("§7Отслеживается в мире: §e" + CustomBlockWorldTracker.getTrackedEntityBlockCount()
                + " §7блоков на §f" + CustomBlockWorldTracker.getTrackedPositionCount()
                + " §7координатах (§b" + counts.size() + " §7типов)");

        if (!counts.isEmpty()) {
            lines.add("§eТоп-10 блоков в загруженном мире:");
            counts.entrySet().stream()
                    .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                    .limit(10)
                    .forEach(e -> lines.add("  §7- §f" + e.getKey() + "§7: §a" + e.getValue()));
        }
        lines.add("§8Команды: /sbm_blocks look | at <x> <y> <z> | nearby [r] | find <query> | rescan");
        return lines;
    }

    public static List<String> buildAtReport(BlockPos pos) {
        List<String> lines = new ArrayList<>();
        List<TrackedCustomBlock> blocks = CustomBlockWorldTracker.getBlocksAt(pos);
        lines.add("§6=== Custom Blocks @ " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + " ===");
        if (blocks.isEmpty()) {
            lines.add("§7Кастомных блоков на этих координатах не найдено.");
            return lines;
        }
        for (int i = 0; i < blocks.size(); i++) {
            TrackedCustomBlock b = blocks.get(i);
            CustomBlockState st = b.getState();
            String prefix = i == 0 ? "§a[Primary] " : "§b[Extra] ";
            lines.add(prefix + "§f" + st.formatWithState() + " §7(" + st.getKind().name().toLowerCase() + ", facing=" + b.getFacing().getName() + ")");
            lines.add("  §8model: " + st.getResourcePath() + " | src=" + b.getSource()
                    + (b.getEntityId() >= 0 ? " #" + b.getEntityId() + " (" + b.getSourceItemId() + " cmd=" + b.getCustomModelData() + ")" : ""));
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.level != null) {
            var shape = despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.getOutlineShape(mc.level, pos);
            String shapeStr = shape == null ? "null (1x1x1)" : shape.toAabbs().size() + " boxes " + shape.bounds();
            lines.add("§7Hitbox: enabled=" + despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.isCustomHitboxEnabled()
                    + " mode=" + (despairscent.skyblockm.tweaks.ModUtils.CONFIG != null && despairscent.skyblockm.tweaks.ModUtils.CONFIG.itemDisplayHitbox != null
                    ? despairscent.skyblockm.tweaks.ModUtils.CONFIG.itemDisplayHitbox.hitboxType : "null")
                    + " customCollision=" + despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.isCustomCollisionEnabled()
                    + " shape=" + shapeStr);
        }
        return lines;
    }

    public static List<String> buildLookReport() {
        List<String> lines = new ArrayList<>();
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.level == null || client.player == null) {
            lines.add("§cМир не загружен.");
            return lines;
        }
        HitResult hit = client.hitResult;
        if (hit == null || hit.getType() == HitResult.Type.MISS) {
            lines.add("§7Вы не смотрите на блок.");
            return lines;
        }
        if (hit instanceof EntityHitResult ehr && ehr.getEntity() instanceof Display.ItemDisplay display) {
            return buildAtReport(display.blockPosition());
        }
        if (hit instanceof BlockHitResult bhr) {
            return buildAtReport(bhr.getBlockPos());
        }
        lines.add("§7Наведение не на блок (" + hit.getType() + ").");
        return lines;
    }

    public static List<String> buildNearbyReport(int radius) {
        List<String> lines = new ArrayList<>();
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.level == null || client.player == null) {
            lines.add("§cМир не загружен.");
            return lines;
        }
        BlockPos center = client.player.blockPosition();
        List<TrackedCustomBlock> found = CustomBlockWorldTracker.getBlocksInBox(
                center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius)
        );
        found.sort(Comparator.comparingDouble(b -> b.getPos().distSqr(center)));

        lines.add("§6=== Nearby Custom Blocks (r=" + radius + "): " + found.size() + " ===");
        int limit = Math.min(20, found.size());
        for (int i = 0; i < limit; i++) {
            TrackedCustomBlock b = found.get(i);
            BlockPos p = b.getPos();
            lines.add("§7(" + p.getX() + "," + p.getY() + "," + p.getZ() + ") §f"
                    + b.getState().formatWithState() + " §8[" + b.getKind().name().toLowerCase() + "]");
        }
        if (found.size() > limit) {
            lines.add("§8...и ещё " + (found.size() - limit) + " блоков");
        }
        return lines;
    }

    public static List<String> buildFindReport(String query) {
        List<String> lines = new ArrayList<>();
        Minecraft client = Minecraft.getInstance();
        List<TrackedCustomBlock> matches = CustomBlockWorldTracker.findBlocks(query);
        if (client != null && client.player != null) {
            BlockPos playerPos = client.player.blockPosition();
            matches.sort(Comparator.comparingDouble(b -> b.getPos().distSqr(playerPos)));
        }
        lines.add("§6=== Find \"" + query + "\": " + matches.size() + " ===");
        int limit = Math.min(20, matches.size());
        for (int i = 0; i < limit; i++) {
            TrackedCustomBlock b = matches.get(i);
            BlockPos p = b.getPos();
            lines.add("§7(" + p.getX() + "," + p.getY() + "," + p.getZ() + ") §f" + b.getState().formatWithState());
        }
        if (matches.size() > limit) {
            lines.add("§8...и ещё " + (matches.size() - limit) + " совпадений");
        }
        return lines;
    }

    public static List<String> buildRescanReport() {
        List<String> lines = new ArrayList<>();
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.level == null) {
            lines.add("§cМир не загружен.");
            return lines;
        }
        int count = CustomBlockWorldTracker.rescanLoadedWorld(client);
        lines.add("§aПересканирование завершено: §f" + count + " §aкастомных блоков на §f"
                + CustomBlockWorldTracker.getTrackedPositionCount() + " §aкоординатах.");
        return lines;
    }
}
