package despairscent.skyblockm.tweaks.features.litematica;

import com.mojang.math.Transformation;
import despairscent.skyblockm.tweaks.features.blocktracker.BlockModelClassifier;
import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockKind;
import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockPickHandler;
import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockState;
import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockWorldTracker;
import despairscent.skyblockm.tweaks.features.blocktracker.ResourcePackBlockIndex;
import despairscent.skyblockm.tweaks.features.blocktracker.TrackedCustomBlock;
import despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Core SkyBlockM <-> Litematica bridge.
 * <p>
 * Only loaded when Litematica is present on the classpath (guarded by {@link LitematicaCompat}
 * and {@code SkyBlockMixinPlugin}).
 */
public final class LitematicaSkyBlockBridge {

    public enum ComparisonResult {
        NOT_APPLICABLE,
        MATCH,
        WRONG_BLOCK,
        WRONG_STATE
    }

    public static final class SchematicCustomBlock {
        public final BlockPos pos;
        public final CustomBlockState state;
        public final String blockId;
        public final String modelId;
        public final ItemStack displayStack;
        public final float yaw;
        public final float pitch;
        public final boolean multiblockFootprint;

        public SchematicCustomBlock(
                BlockPos pos,
                CustomBlockState state,
                String blockId,
                String modelId,
                ItemStack displayStack,
                float yaw,
                float pitch
        ) {
            this(pos, state, blockId, modelId, displayStack, yaw, pitch, false);
        }

        public SchematicCustomBlock(
                BlockPos pos,
                CustomBlockState state,
                String blockId,
                String modelId,
                ItemStack displayStack,
                float yaw,
                float pitch,
                boolean multiblockFootprint
        ) {
            this.pos = pos;
            this.state = state;
            this.blockId = blockId;
            this.modelId = modelId;
            this.displayStack = displayStack != null ? displayStack : ItemStack.EMPTY;
            this.yaw = yaw;
            this.pitch = pitch;
            this.multiblockFootprint = multiblockFootprint;
        }

        public boolean isAttachment() {
            return state != null && state.getKind() == CustomBlockKind.ATTACHMENT;
        }

        public Direction getFacing() {
            if (state != null && state.getModelFacing() != null) {
                return state.getModelFacing();
            }
            return yawToHorizontalDirection(yaw);
        }
    }

    public static final class CustomBlockRenderInfo {
        public final ItemStack iconStack;
        public final String displayName;
        public final String blockId;
        public final List<String> properties;

        public CustomBlockRenderInfo(ItemStack iconStack, String displayName, String blockId, List<String> properties) {
            this.iconStack = iconStack;
            this.displayName = displayName;
            this.blockId = blockId;
            this.properties = properties;
        }
    }

    public static final class BlockInfoHudContext {
        public final BlockPos pos;
        public final WorldSchematic worldSchematic;
        public final ClientLevel worldClient;

        public BlockInfoHudContext(BlockPos pos, WorldSchematic worldSchematic, ClientLevel worldClient) {
            this.pos = pos;
            this.worldSchematic = worldSchematic;
            this.worldClient = worldClient;
        }
    }

    /**
     * Per-task accumulator for {@code TaskCountBlocksPlacement} so SkyBlockM custom blocks
     * are counted separately from generic {@code minecraft:barrier} blocks.
     */
    public static final class CustomMaterialAccumulator {
        private static final class EntryCounts {
            CustomBlockState state;
            ItemStack sampleStack;
            int total;
            int missing;
            int mismatched;
        }

        private final Map<String, EntryCounts> byBlockId = new LinkedHashMap<>();

        public void record(CustomBlockState state, ItemStack sampleStack, boolean isMissing, boolean isMismatched) {
            if (state == null) return;
            String blockId = state.getBlockId();
            EntryCounts counts = byBlockId.computeIfAbsent(blockId, k -> new EntryCounts());
            if (counts.state == null) {
                counts.state = state;
                counts.sampleStack = sampleStack != null ? sampleStack : ItemStack.EMPTY;
            }
            counts.total++;
            if (isMissing) {
                counts.missing++;
            }
            if (isMismatched) {
                counts.mismatched++;
            }
        }

        public boolean isEmpty() {
            return byBlockId.isEmpty();
        }

        public List<MaterialListEntry> buildEntries(Player player) {
            if (byBlockId.isEmpty()) return Collections.emptyList();
            Minecraft mc = Minecraft.getInstance();
            if (player != null) {
                warmKnownNamesFromInventory(player.getInventory());
            }
            List<MaterialListEntry> out = new ArrayList<>(byBlockId.size());
            for (Map.Entry<String, EntryCounts> e : byBlockId.entrySet()) {
                String blockId = e.getKey();
                EntryCounts c = e.getValue();
                ItemStack repStack = createDisplayStack(blockId, c.state, c.sampleStack);
                int available = (player != null)
                        ? CustomBlockPickHandler.countMatchingInInventory(mc, player.getInventory(), c.state, c.state.getModelId(), c.sampleStack)
                        : 0;
                out.add(new MaterialListEntry(repStack, c.total, c.missing, c.mismatched, available));
            }
            return out;
        }
    }

    private static final class ChunkCacheEntry {
        final long timestampMs;
        final int worldIdentity;
        final int worldEntityCount;
        final Map<BlockPos, List<SchematicCustomBlock>> byPos;

        ChunkCacheEntry(long timestampMs, int worldIdentity, int worldEntityCount, Map<BlockPos, List<SchematicCustomBlock>> byPos) {
            this.timestampMs = timestampMs;
            this.worldIdentity = worldIdentity;
            this.worldEntityCount = worldEntityCount;
            this.byPos = byPos;
        }
    }

    private static int schematicBlockPriority(SchematicCustomBlock b) {
        if (b.multiblockFootprint) return 4;
        if (b.state == null) return 99;
        if (b.state.getKind() == CustomBlockKind.ATTACHMENT) return 5;
        if (b.state.getKind() == CustomBlockKind.OVERLAY) return 6;
        return b.state.getKind().getPrimaryPriority();
    }

    private static final Comparator<SchematicCustomBlock> SCHEMATIC_BLOCK_ORDER = Comparator
            .comparingInt(LitematicaSkyBlockBridge::schematicBlockPriority)
            .thenComparing(b -> b.blockId != null ? b.blockId : "");

    private static final long CHUNK_CACHE_TTL_MS = 350L;
    private static final long EMPTY_CHUNK_CACHE_TTL_MS = 50L;
    private static final int MAX_CHUNK_CACHE_SIZE = 512;

    private static final ConcurrentHashMap<Long, ChunkCacheEntry> SCHEMATIC_CHUNK_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Component> KNOWN_ITEM_NAMES = new ConcurrentHashMap<>();
    private static final ThreadLocal<BlockInfoHudContext> BLOCK_INFO_CONTEXT = new ThreadLocal<>();

    private LitematicaSkyBlockBridge() {
    }

    public static boolean isSchematicWorld(Level level) {
        return level instanceof WorldSchematic;
    }

    public static void clearCaches() {
        SCHEMATIC_CHUNK_CACHE.clear();
    }

    public static void setBlockInfoContext(BlockInfoHudContext ctx) {
        if (ctx == null) {
            BLOCK_INFO_CONTEXT.remove();
        } else {
            BLOCK_INFO_CONTEXT.set(ctx);
        }
    }

    public static BlockInfoHudContext getBlockInfoContext() {
        return BLOCK_INFO_CONTEXT.get();
    }

    // ==================== Schematic Entity Querying ====================

    /**
     * Returns all non-overlay SkyBlockM custom blocks represented by {@link Display.ItemDisplay} entities
     * at {@code pos} in {@code worldSchematic}, ordered with primary block first and attachments after.
     */
    public static List<SchematicCustomBlock> getSchematicBlocksAt(WorldSchematic worldSchematic, BlockPos pos) {
        if (worldSchematic == null || pos == null || !ResourcePackBlockIndex.isLoaded()) {
            return Collections.emptyList();
        }
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        long chunkKey = packChunkKey(cx, cz);
        long now = System.currentTimeMillis();
        int worldId = System.identityHashCode(worldSchematic);
        int entityCount = worldSchematic.getRegularEntityCount();

        ChunkCacheEntry cached = SCHEMATIC_CHUNK_CACHE.get(chunkKey);
        if (cached != null && cached.worldIdentity == worldId && cached.worldEntityCount == entityCount) {
            long ttl = cached.byPos.isEmpty() ? EMPTY_CHUNK_CACHE_TTL_MS : CHUNK_CACHE_TTL_MS;
            if ((now - cached.timestampMs) <= ttl) {
                List<SchematicCustomBlock> list = cached.byPos.get(pos);
                return list != null ? list : Collections.emptyList();
            }
        }

        if (SCHEMATIC_CHUNK_CACHE.size() > MAX_CHUNK_CACHE_SIZE) {
            SCHEMATIC_CHUNK_CACHE.clear();
        }

        Map<BlockPos, List<SchematicCustomBlock>> map = scanSchematicChunk(worldSchematic, cx, cz);
        SCHEMATIC_CHUNK_CACHE.put(chunkKey, new ChunkCacheEntry(now, worldId, entityCount, map));
        List<SchematicCustomBlock> list = map.get(pos);
        return list != null ? list : Collections.emptyList();
    }

    public static SchematicCustomBlock getPrimarySchematicBlockAt(WorldSchematic worldSchematic, BlockPos pos) {
        List<SchematicCustomBlock> all = getSchematicBlocksAt(worldSchematic, pos);
        return all.isEmpty() ? null : all.get(0);
    }

    public static boolean hasSchematicCustomBlockAt(WorldSchematic worldSchematic, BlockPos pos) {
        return !getSchematicBlocksAt(worldSchematic, pos).isEmpty();
    }

    private static Map<BlockPos, List<SchematicCustomBlock>> scanSchematicChunk(WorldSchematic world, int cx, int cz) {
        // Also inspect 1-chunk neighbors for large multi-block ItemDisplays whose footprint crosses chunk boundaries
        List<Display.ItemDisplay> displays = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                List<Display.ItemDisplay> chunkDisplays = collectSchematicChunkItemDisplays(world, cx + dx, cz + dz);
                if (!chunkDisplays.isEmpty()) {
                    displays.addAll(chunkDisplays);
                }
            }
        }
        if (displays.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<BlockPos, List<SchematicCustomBlock>> map = new HashMap<>();
        Map<BlockPos, String> hostMultiblockByPos = new HashMap<>();

        for (Display.ItemDisplay display : displays) {
            if (display == null || display.isRemoved()) continue;
            ItemStack stack = CustomBlockWorldTracker.extractSyncedItemStack(display);
            if (stack.isEmpty()) continue;

            CustomBlockState state = ResourcePackBlockIndex.resolveItemStack(stack);
            if (state == null || state.getKind() == CustomBlockKind.OVERLAY) continue;

            BlockPos anchorPos = BlockPos.containing(display.getX(), display.getY() + 1.0e-4, display.getZ());
            if (!world.getBlockState(anchorPos).is(Blocks.BARRIER)) {
                BlockPos rawPos = display.blockPosition().immutable();
                if (world.getBlockState(rawPos).is(Blocks.BARRIER)) {
                    anchorPos = rawPos;
                }
            }

            boolean inTargetChunk = (anchorPos.getX() >> 4) == cx && (anchorPos.getZ() >> 4) == cz;
            boolean isMultiBlock = CustomBlockHitboxManager.isOversizedMultiblockDisplay(display, state);
            if (!inTargetChunk && !isMultiBlock) {
                continue;
            }

            if (inTargetChunk && world.getBlockState(anchorPos).is(Blocks.BARRIER)) {
                SchematicCustomBlock entry = new SchematicCustomBlock(
                        anchorPos,
                        state,
                        state.getBlockId(),
                        state.getModelId(),
                        stack.copyWithCount(1),
                        display.getYRot(),
                        display.getXRot(),
                        false
                );
                map.computeIfAbsent(anchorPos, k -> new ArrayList<>(2)).add(entry);
            }

            if (isMultiBlock) {
                AABB worldBox = CustomBlockHitboxManager.computeEntityWorldUnionBox(display, state.getModelId());
                List<BlockPos> covered = CustomBlockHitboxManager.collectCoveredBlocks(worldBox, 2048);
                if (covered.size() > 1) {
                    CustomBlockState projectedState = resolveProjectedMultiblockState(state);
                    String hostRoot = BlockModelClassifier.getMultiblockRoot(projectedState);
                    for (BlockPos bpos : covered) {
                        if ((bpos.getX() >> 4) != cx || (bpos.getZ() >> 4) != cz) continue;
                        if (bpos.equals(anchorPos)) continue;
                        if (!world.getBlockState(bpos).is(Blocks.BARRIER)) continue;

                        if (hostRoot != null) {
                            hostMultiblockByPos.putIfAbsent(bpos, hostRoot);
                        }
                        SchematicCustomBlock fb = new SchematicCustomBlock(
                                bpos,
                                projectedState,
                                projectedState.getBlockId(),
                                projectedState.getModelId(),
                                ItemStack.EMPTY,
                                display.getYRot(),
                                display.getXRot(),
                                true
                        );
                        map.computeIfAbsent(bpos, k -> new ArrayList<>(2)).add(fb);
                    }
                }
            }
        }

        // Remap shared vacuum_freezer/*_completed ports inside other multiblocks and drop redundant footprint entries
        for (Map.Entry<BlockPos, List<SchematicCustomBlock>> e : map.entrySet()) {
            BlockPos pos = e.getKey();
            List<SchematicCustomBlock> list = e.getValue();
            String hostRoot = hostMultiblockByPos.get(pos);
            boolean hasRealPrimary = false;

            for (int i = 0; i < list.size(); i++) {
                SchematicCustomBlock b = list.get(i);
                if (!b.multiblockFootprint && !b.isAttachment()) {
                    hasRealPrimary = true;
                }
                if (hostRoot != null && !b.multiblockFootprint) {
                    CustomBlockState remapped = ResourcePackBlockIndex.remapSharedMultiblockPort(hostRoot, b.state);
                    if (remapped != null) {
                        list.set(i, new SchematicCustomBlock(
                                b.pos,
                                remapped,
                                remapped.getBlockId(),
                                remapped.getModelId(),
                                ItemStack.EMPTY,
                                b.yaw,
                                b.pitch,
                                false
                        ));
                    }
                }
            }

            if (hasRealPrimary) {
                list.removeIf(b -> b.multiblockFootprint);
            }
            if (list.size() > 1) {
                list.sort(SCHEMATIC_BLOCK_ORDER);
            }
        }
        return map;
    }

    private static CustomBlockState resolveProjectedMultiblockState(CustomBlockState state) {
        if (BlockModelClassifier.isHomogeneousMultiblockShell(state)) {
            return state;
        }
        if (BlockModelClassifier.isWholeMultiblockCompleted(state)) {
            CustomBlockState part = ResourcePackBlockIndex.resolveDefaultMultiblockPartState(state);
            if (part != null) {
                return part;
            }
        }
        return state;
    }

    private static List<Display.ItemDisplay> collectSchematicChunkItemDisplays(WorldSchematic world, int cx, int cz) {
        List<Display.ItemDisplay> result = new ArrayList<>();
        try {
            //? if >=1.21.11 {
            var entities = world.getEntitiesByChunk(cx, cz, e -> e instanceof Display.ItemDisplay && !e.isRemoved());
            if (entities != null) {
                for (var entity : entities) {
                    if (entity instanceof Display.ItemDisplay display) {
                        result.add(display);
                    }
                }
            }
            //?} else {
            /*var chunk = world.getChunk(cx, cz);
            if (chunk != null) {
                var entities = chunk.getEntityList();
                if (entities != null) {
                    for (var entity : entities) {
                        if (entity instanceof Display.ItemDisplay display && !display.isRemoved()) {
                            result.add(display);
                        }
                    }
                }
            }
            *///?}
        } catch (Throwable ignored) {
            return Collections.emptyList();
        }
        return result;
    }

    // ==================== Comparison (Schematic vs World) ====================

    /**
     * Compares the SkyBlockM custom block(s) at {@code pos} between {@code worldSchematic}
     * and the live client world ({@link CustomBlockWorldTracker}).
     * <p>
     * Only invoked when both schematic and client world have {@link Blocks#BARRIER} at {@code pos}.
     */
    public static ComparisonResult compareBarrierCustomBlocks(WorldSchematic worldSchematic, BlockPos pos) {
        if (worldSchematic == null || pos == null || !ResourcePackBlockIndex.isLoaded()) {
            return ComparisonResult.NOT_APPLICABLE;
        }
        List<SchematicCustomBlock> schemBlocks = getSchematicBlocksAt(worldSchematic, pos);
        List<TrackedCustomBlock> worldBlocks = filterNonOverlay(CustomBlockWorldTracker.getBlocksAt(pos));

        if (schemBlocks.isEmpty() && worldBlocks.isEmpty()) {
            return ComparisonResult.NOT_APPLICABLE;
        }
        if (schemBlocks.isEmpty() || worldBlocks.isEmpty()) {
            // One side is a SkyBlockM custom block and the other is a plain barrier (or not yet loaded)
            return ComparisonResult.WRONG_BLOCK;
        }

        SchematicCustomBlock schemPrimary = schemBlocks.get(0);
        TrackedCustomBlock worldPrimary = worldBlocks.get(0);

        if (!Objects.equals(schemPrimary.blockId, worldPrimary.getBlockId())) {
            return ComparisonResult.WRONG_BLOCK;
        }

        // Check facing for directional non-conduit blocks when configured
        if (LitematicaCompat.isCompareFacingEnabled() && shouldCompareFacing(schemPrimary.state)) {
            Direction schemDir = schemPrimary.getFacing();
            Direction worldDir = getWorldFacing(worldPrimary);
            if (schemDir != null && worldDir != null && schemDir != worldDir) {
                return ComparisonResult.WRONG_STATE;
            }
        }

        // Compare attachments (e.g. servos, filters, ES buses) by canonical blockId + optional facing
        List<SchematicCustomBlock> schemAtts = extractSchematicAttachments(schemBlocks);
        List<TrackedCustomBlock> worldAtts = extractWorldAttachments(worldBlocks);
        if (!attachmentsMatch(schemAtts, worldAtts)) {
            return ComparisonResult.WRONG_STATE;
        }

        return ComparisonResult.MATCH;
    }

    private static List<TrackedCustomBlock> filterNonOverlay(List<TrackedCustomBlock> list) {
        if (list == null || list.isEmpty()) return Collections.emptyList();
        List<TrackedCustomBlock> out = new ArrayList<>(list.size());
        for (TrackedCustomBlock b : list) {
            if (b.getKind() != CustomBlockKind.OVERLAY) {
                out.add(b);
            }
        }
        return out;
    }

    private static List<SchematicCustomBlock> extractSchematicAttachments(List<SchematicCustomBlock> list) {
        if (list.size() <= 1) return Collections.emptyList();
        List<SchematicCustomBlock> out = new ArrayList<>();
        for (int i = 1; i < list.size(); i++) {
            if (list.get(i).isAttachment()) {
                out.add(list.get(i));
            }
        }
        return out;
    }

    private static List<TrackedCustomBlock> extractWorldAttachments(List<TrackedCustomBlock> list) {
        if (list.size() <= 1) return Collections.emptyList();
        List<TrackedCustomBlock> out = new ArrayList<>();
        for (int i = 1; i < list.size(); i++) {
            if (list.get(i).getKind() == CustomBlockKind.ATTACHMENT) {
                out.add(list.get(i));
            }
        }
        return out;
    }

    private static boolean attachmentsMatch(List<SchematicCustomBlock> schemAtts, List<TrackedCustomBlock> worldAtts) {
        if (schemAtts.size() != worldAtts.size()) return false;
        if (schemAtts.isEmpty()) return true;

        boolean checkFacing = LitematicaCompat.isCompareFacingEnabled();
        Map<String, Integer> counts = new HashMap<>();
        for (SchematicCustomBlock s : schemAtts) {
            String key = attachmentKey(s.blockId, checkFacing ? s.getFacing() : null);
            counts.merge(key, 1, Integer::sum);
        }
        for (TrackedCustomBlock w : worldAtts) {
            String key = attachmentKey(w.getBlockId(), checkFacing ? getWorldFacing(w) : null);
            int remaining = counts.getOrDefault(key, 0) - 1;
            if (remaining < 0) return false;
            if (remaining == 0) counts.remove(key);
            else counts.put(key, remaining);
        }
        return counts.isEmpty();
    }

    private static String attachmentKey(String blockId, Direction facing) {
        return facing != null ? (blockId + "@" + facing.getName()) : blockId;
    }

    public static boolean shouldCompareFacing(CustomBlockState state) {
        if (state == null) return false;
        CustomBlockKind kind = state.getKind();
        if (kind == CustomBlockKind.CONDUIT || kind == CustomBlockKind.OVERLAY) {
            return false;
        }
        if (state.getModelFacing() != null) {
            return true;
        }
        if (kind == CustomBlockKind.MULTIBLOCK_CONTROLLER || kind == CustomBlockKind.ATTACHMENT) {
            return true;
        }
        if (kind == CustomBlockKind.MULTIBLOCK_PART) {
            return false;
        }
        // For BLOCKs, skip symmetric structural/casing blocks to avoid noisy false positives
        String path = state.getPath().toLowerCase(Locale.ROOT);
        if (path.contains("casing") || path.contains("hull") || path.contains("coil")
                || path.contains("frame") || path.contains("glass") || path.contains("block")
                || path.contains("plating") || path.contains("bricks") || path.contains("ore")) {
            return false;
        }
        return true;
    }

    public static Direction getWorldFacing(TrackedCustomBlock block) {
        if (block == null) return null;
        if (block.getState() != null && block.getState().getModelFacing() != null) {
            return block.getState().getModelFacing();
        }
        return yawToHorizontalDirection(block.getYaw());
    }

    public static Direction yawToHorizontalDirection(float yaw) {
        float wrapped = Mth.wrapDegrees(yaw);
        if (wrapped >= -45.0f && wrapped < 45.0f) return Direction.SOUTH;
        if (wrapped >= 45.0f && wrapped < 135.0f) return Direction.WEST;
        if (wrapped >= -135.0f && wrapped < -45.0f) return Direction.EAST;
        return Direction.NORTH;
    }

    // ==================== Pick Block & Easy Place ====================

    /**
     * Resolves the required SkyBlockM custom {@link ItemStack} at {@code pos} in {@code world}.
     * Returns {@code null} if {@code pos} is not a SkyBlockM custom block on a {@code BARRIER}.
     */
    public static ItemStack getRequiredBuildItemForPos(BlockState state, Level world, BlockPos pos) {
        if (state == null || !state.is(Blocks.BARRIER) || pos == null || !(world instanceof WorldSchematic worldSchematic)) {
            return null;
        }
        List<SchematicCustomBlock> schemBlocks = getSchematicBlocksAt(worldSchematic, pos);
        if (schemBlocks.isEmpty()) {
            return null;
        }

        // If the primary block is already correctly placed in the live world, check if an attachment (servo/filter/bus) is missing!
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.level != null && mc.level.getBlockState(pos).is(Blocks.BARRIER)) {
            List<TrackedCustomBlock> worldBlocks = filterNonOverlay(CustomBlockWorldTracker.getBlocksAt(pos));
            if (!worldBlocks.isEmpty() && Objects.equals(schemBlocks.get(0).blockId, worldBlocks.get(0).getBlockId())) {
                SchematicCustomBlock missingAtt = findFirstMissingAttachment(schemBlocks, worldBlocks);
                if (missingAtt != null) {
                    return createDisplayStack(missingAtt.blockId, missingAtt.state, missingAtt.displayStack);
                }
            }
        }

        SchematicCustomBlock primary = schemBlocks.get(0);
        return createDisplayStack(primary.blockId, primary.state, primary.displayStack);
    }

    private static SchematicCustomBlock findFirstMissingAttachment(
            List<SchematicCustomBlock> schemBlocks,
            List<TrackedCustomBlock> worldBlocks
    ) {
        List<SchematicCustomBlock> schemAtts = extractSchematicAttachments(schemBlocks);
        if (schemAtts.isEmpty()) return null;
        List<TrackedCustomBlock> worldAtts = extractWorldAttachments(worldBlocks);
        Map<String, Integer> present = new HashMap<>();
        for (TrackedCustomBlock w : worldAtts) {
            present.merge(w.getBlockId(), 1, Integer::sum);
        }
        for (SchematicCustomBlock s : schemAtts) {
            int count = present.getOrDefault(s.blockId, 0);
            if (count > 0) {
                present.put(s.blockId, count - 1);
            } else {
                return s;
            }
        }
        return null;
    }

    /**
     * Handles Litematica's {@code InventoryUtils.schematicWorldPickBlock} for SkyBlockM custom items.
     *
     * @return {@code true} if handled (or suppressed so vanilla/Litematica doesn't pick a random BARRIER),
     *         {@code false} to let Litematica proceed normally.
     */
    public static boolean tryHandleSchematicPickBlock(ItemStack requiredStack, BlockPos pos, Level world, Minecraft mc) {
        if (mc == null || mc.player == null || mc.gameMode == null) return false;

        CustomBlockState targetState = ResourcePackBlockIndex.resolveItemStack(requiredStack);
        String targetModelId = targetState != null ? targetState.getModelId() : ResourcePackBlockIndex.resolveItemModelId(requiredStack);
        ItemStack sampleStack = requiredStack;

        if (targetState == null && world instanceof WorldSchematic worldSchematic && pos != null) {
            if (worldSchematic.getBlockState(pos).is(Blocks.BARRIER)) {
                SchematicCustomBlock primary = getPrimarySchematicBlockAt(worldSchematic, pos);
                if (primary != null) {
                    targetState = primary.state;
                    targetModelId = primary.modelId;
                    sampleStack = primary.displayStack;
                }
            }
        }

        if (targetState == null) {
            return false;
        }

        LocalPlayer player = mc.player;
        warmKnownNamesFromInventory(player.getInventory());

        // Already holding the right custom item in main hand? Nothing to swap!
        ItemStack held = player.getMainHandItem();
        if (CustomBlockPickHandler.doesStackMatchBlock(mc, held, targetState, targetModelId, sampleStack)) {
            return true;
        }

        int slot = CustomBlockPickHandler.findBestMatchingSlotForState(mc, player.getInventory(), targetState, targetModelId, sampleStack);
        if (slot >= 0) {
            CustomBlockPickHandler.pickInventorySlot(player, mc.gameMode, slot);
            return true;
        }

        // Suppress Litematica's default pick (which ignores NBT and would select any random BARRIER in survival)
        return !isCreativeMode(player);
    }

    /**
     * Custom-block-aware replacement for {@code EntityUtils.getUsedHandForItem} when {@code requiredStack}
     * represents a SkyBlockM custom block.
     *
     * @return non-null {@link InteractionHand} if the entity holds a matching custom block,
     *         or {@code null} if neither hand holds a matching custom block.
     */
    public static InteractionHand findUsedHandForCustomStack(LivingEntity entity, ItemStack requiredStack, boolean ignoreNbt) {
        if (entity == null || requiredStack == null || requiredStack.isEmpty()) return null;
        CustomBlockState targetState = ResourcePackBlockIndex.resolveItemStack(requiredStack);
        if (targetState == null) return null;

        Minecraft mc = Minecraft.getInstance();
        String modelId = targetState.getModelId();
        if (CustomBlockPickHandler.doesStackMatchBlock(mc, entity.getMainHandItem(), targetState, modelId, requiredStack)) {
            return InteractionHand.MAIN_HAND;
        }
        if (CustomBlockPickHandler.doesStackMatchBlock(mc, entity.getOffhandItem(), targetState, modelId, requiredStack)) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    public static boolean isSkyBlockCustomStack(ItemStack stack) {
        return stack != null && !stack.isEmpty() && ResourcePackBlockIndex.resolveItemStack(stack) != null;
    }

    // ==================== Material List ====================

    /**
     * Counts a {@link Blocks#BARRIER} position in {@code TaskCountBlocksPlacement}.
     *
     * @return {@code true} if the position was accounted for as SkyBlockM custom block(s)
     *         (meaning the caller should skip adding a generic {@code BARRIER} entry).
     */
    public static boolean countPlacementBarrierPosition(
            WorldSchematic worldSchematic,
            ClientLevel clientWorld,
            BlockPos pos,
            CustomMaterialAccumulator accumulator
    ) {
        if (worldSchematic == null || pos == null || accumulator == null) return false;
        List<SchematicCustomBlock> schemBlocks = getSchematicBlocksAt(worldSchematic, pos);
        if (schemBlocks.isEmpty()) return false;

        BlockState worldState = clientWorld != null ? clientWorld.getBlockState(pos) : Blocks.AIR.defaultBlockState();
        boolean worldIsAir = worldState.isAir();
        boolean worldIsBarrier = worldState.is(Blocks.BARRIER);
        List<TrackedCustomBlock> worldBlocks = worldIsBarrier
                ? filterNonOverlay(CustomBlockWorldTracker.getBlocksAt(pos))
                : Collections.emptyList();

        // 1. Primary block
        SchematicCustomBlock schemPrimary = schemBlocks.get(0);
        if (worldIsAir) {
            accumulator.record(schemPrimary.state, schemPrimary.displayStack, true, false);
        } else if (!worldIsBarrier || worldBlocks.isEmpty()) {
            accumulator.record(schemPrimary.state, schemPrimary.displayStack, true, true);
        } else {
            TrackedCustomBlock worldPrimary = worldBlocks.get(0);
            if (!Objects.equals(schemPrimary.blockId, worldPrimary.getBlockId())) {
                accumulator.record(schemPrimary.state, schemPrimary.displayStack, true, true);
            } else if (LitematicaCompat.isCompareFacingEnabled() && shouldCompareFacing(schemPrimary.state)) {
                Direction sd = schemPrimary.getFacing();
                Direction wd = getWorldFacing(worldPrimary);
                boolean wrongDir = sd != null && wd != null && sd != wd;
                accumulator.record(schemPrimary.state, schemPrimary.displayStack, wrongDir, wrongDir);
            } else {
                accumulator.record(schemPrimary.state, schemPrimary.displayStack, false, false);
            }
        }

        // 2. Attachments (servos, filters, buses, etc.)
        List<SchematicCustomBlock> schemAtts = extractSchematicAttachments(schemBlocks);
        if (!schemAtts.isEmpty()) {
            Map<String, Integer> presentAtts = new HashMap<>();
            for (TrackedCustomBlock w : extractWorldAttachments(worldBlocks)) {
                presentAtts.merge(w.getBlockId(), 1, Integer::sum);
            }
            for (SchematicCustomBlock s : schemAtts) {
                int have = presentAtts.getOrDefault(s.blockId, 0);
                if (have > 0) {
                    presentAtts.put(s.blockId, have - 1);
                    accumulator.record(s.state, s.displayStack, false, false);
                } else {
                    accumulator.record(s.state, s.displayStack, true, false);
                }
            }
        }

        return true;
    }

    /**
     * Enhances a static schematic material list ({@code MaterialListUtils.createMaterialListFor})
     * by inspecting saved {@code Display.ItemDisplay} entities in {@code schematic} and replacing
     * the corresponding generic {@code minecraft:barrier} entries with real SkyBlockM custom blocks.
     */
    public static List<MaterialListEntry> enrichSchematicMaterialList(
            List<MaterialListEntry> originalEntries,
            LitematicaSchematic schematic,
            Collection<String> subRegions,
            Player player
    ) {
        if (originalEntries == null || schematic == null || subRegions == null || !ResourcePackBlockIndex.isLoaded()) {
            return originalEntries;
        }
        if (player != null) {
            warmKnownNamesFromInventory(player.getInventory());
        }

        Map<String, Integer> countsByBlockId = new LinkedHashMap<>();
        Map<String, CustomBlockState> stateByBlockId = new HashMap<>();
        Set<BlockPos> customBarrierPositions = new HashSet<>();

        for (String regionName : subRegions) {
            List<LitematicaSchematic.EntityInfo> entities = schematic.getEntityListForRegion(regionName);
            if (entities == null || entities.isEmpty()) continue;

            LitematicaBlockStateContainer container = schematic.getSubRegionContainer(regionName);
            BlockPos signedAreaSize = schematic.getAreaSize(regionName);
            int minRx = (signedAreaSize != null && signedAreaSize.getX() < 0) ? signedAreaSize.getX() + 1 : 0;
            int minRy = (signedAreaSize != null && signedAreaSize.getY() < 0) ? signedAreaSize.getY() + 1 : 0;
            int minRz = (signedAreaSize != null && signedAreaSize.getZ() < 0) ? signedAreaSize.getZ() + 1 : 0;

            Map<BlockPos, CustomBlockState> localPrimaryByPos = new HashMap<>();
            Map<BlockPos, CustomBlockState> footprintByPos = new HashMap<>();
            Map<BlockPos, String> hostRootByPos = new HashMap<>();
            List<CustomBlockState> regionAttachments = new ArrayList<>();

            for (LitematicaSchematic.EntityInfo info : entities) {
                CustomBlockState state = resolveSchematicEntityInfo(info);
                if (state == null || state.getKind() == CustomBlockKind.OVERLAY) continue;

                Vec3 vec = extractEntityInfoPos(info);
                if (state.getKind() == CustomBlockKind.ATTACHMENT) {
                    regionAttachments.add(state);
                    continue;
                }

                BlockPos anchorPos = vec != null
                        ? BlockPos.containing(vec.x, vec.y + 1.0e-4, vec.z)
                        : null;
                if (anchorPos != null) {
                    if (container == null || isBarrierInRegionContainer(container, minRx, minRy, minRz, anchorPos)) {
                        localPrimaryByPos.putIfAbsent(anchorPos, state);
                    }
                }

                // Expand multi-block ItemDisplay entities across their covered BARRIER footprint in this region
                CompoundTag entityTag = extractEntityInfoNbt(info);
                if (vec != null && entityTag != null && isMultiBlockSchematicEntity(entityTag, state)) {
                    Transformation affine = parseEntityNbtTransformation(entityTag);
                    float yaw = readRotationYaw(entityTag);
                    float pitch = readRotationPitch(entityTag);
                    ItemDisplayContext dispCtx = parseItemDisplayContext(entityTag);
                    AABB worldBox = CustomBlockHitboxManager.computeModelWorldUnionBox(
                            state.getModelId(), vec.x, vec.y, vec.z, yaw, pitch, affine, dispCtx
                    );
                    List<BlockPos> covered = CustomBlockHitboxManager.collectCoveredBlocks(worldBox, 2048);
                    if (covered.size() > 1) {
                        CustomBlockState projected = resolveProjectedMultiblockState(state);
                        String hostRoot = BlockModelClassifier.getMultiblockRoot(projected);
                        for (BlockPos bpos : covered) {
                            if (bpos.equals(anchorPos)) continue;
                            if (container != null && !isBarrierInRegionContainer(container, minRx, minRy, minRz, bpos)) {
                                continue;
                            }
                            footprintByPos.putIfAbsent(bpos, projected);
                            if (hostRoot != null) {
                                hostRootByPos.putIfAbsent(bpos, hostRoot);
                            }
                        }
                    }
                }
            }

            // Record real local primary blocks (remapping shared vacuum_freezer/*_completed ports)
            for (Map.Entry<BlockPos, CustomBlockState> e : localPrimaryByPos.entrySet()) {
                BlockPos pos = e.getKey();
                CustomBlockState st = e.getValue();
                String hostRoot = hostRootByPos.get(pos);
                if (hostRoot != null) {
                    CustomBlockState remapped = ResourcePackBlockIndex.remapSharedMultiblockPort(hostRoot, st);
                    if (remapped != null) {
                        st = remapped;
                    }
                }
                countsByBlockId.merge(st.getBlockId(), 1, Integer::sum);
                stateByBlockId.putIfAbsent(st.getBlockId(), st);
                customBarrierPositions.add(pos);
            }

            // Record footprint-projected multiblock parts for barriers not already occupied by a real local block
            for (Map.Entry<BlockPos, CustomBlockState> e : footprintByPos.entrySet()) {
                BlockPos pos = e.getKey();
                if (localPrimaryByPos.containsKey(pos)) continue;
                CustomBlockState st = e.getValue();
                countsByBlockId.merge(st.getBlockId(), 1, Integer::sum);
                stateByBlockId.putIfAbsent(st.getBlockId(), st);
                customBarrierPositions.add(pos);
            }

            for (CustomBlockState att : regionAttachments) {
                countsByBlockId.merge(att.getBlockId(), 1, Integer::sum);
                stateByBlockId.putIfAbsent(att.getBlockId(), att);
            }
        }

        if (countsByBlockId.isEmpty()) {
            return originalEntries;
        }

        int barriersToSubtract = customBarrierPositions.size();
        List<MaterialListEntry> result = new ArrayList<>(originalEntries.size() + countsByBlockId.size());
        for (MaterialListEntry entry : originalEntries) {
            ItemStack st = entry.getStack();
            if (barriersToSubtract > 0 && st.is(Items.BARRIER) && !isSkyBlockCustomStack(st)) {
                int remainingTotal = Math.max(0, entry.getCountTotal() - barriersToSubtract);
                int remainingMissing = Math.max(0, entry.getCountMissing() - barriersToSubtract);
                int remainingMismatched = Math.min(entry.getCountMismatched(), remainingTotal);
                barriersToSubtract = 0;
                if (remainingTotal > 0) {
                    result.add(new MaterialListEntry(st, remainingTotal, remainingMissing, remainingMismatched, entry.getCountAvailable()));
                }
            } else {
                result.add(entry);
            }
        }

        Minecraft mc = Minecraft.getInstance();
        for (Map.Entry<String, Integer> e : countsByBlockId.entrySet()) {
            String blockId = e.getKey();
            int count = e.getValue();
            CustomBlockState state = stateByBlockId.get(blockId);
            ItemStack repStack = createDisplayStack(blockId, state, ItemStack.EMPTY);
            int available = (player != null)
                    ? CustomBlockPickHandler.countMatchingInInventory(mc, player.getInventory(), state, state.getModelId(), repStack)
                    : 0;
            result.add(new MaterialListEntry(repStack, count, count, 0, available));
        }
        return result;
    }

    /**
     * Recomputes {@code countAvailable} accurately for every SkyBlockM custom block entry
     * (Litematica's default {@code updateAvailableCounts} ignores NBT/CustomModelData and sums all barriers together).
     */
    public static void updateAvailableCountsForCustomEntries(List<MaterialListEntry> entries, Player player) {
        if (entries == null || entries.isEmpty() || player == null || !ResourcePackBlockIndex.isLoaded()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Inventory inv = player.getInventory();
        warmKnownNamesFromInventory(inv);

        for (MaterialListEntry entry : entries) {
            ItemStack stack = entry.getStack();
            if (stack == null || stack.isEmpty()) continue;
            CustomBlockState state = ResourcePackBlockIndex.resolveItemStack(stack);
            if (state != null) {
                int count = CustomBlockPickHandler.countMatchingInInventory(mc, inv, state, state.getModelId(), stack);
                entry.setCountAvailable(count);
            } else if (stack.is(Items.BARRIER)) {
                // Only count plain (non-custom) barriers as available for a genuine vanilla barrier entry
                int plainBarriers = 0;
                for (int slot = 0; slot < 36; slot++) {
                    ItemStack invStack = inv.getItem(slot);
                    if (invStack.is(Items.BARRIER) && !isSkyBlockCustomStack(invStack)) {
                        plainBarriers += invStack.getCount();
                    }
                }
                entry.setCountAvailable(plainBarriers);
            }
        }
    }

    // ==================== Block Info HUD ====================

    /**
     * Builds display metadata for a SkyBlockM custom block at {@code pos} in either the schematic world
     * or live client world, or {@code null} if {@code pos} is not a SkyBlockM custom block.
     */
    public static CustomBlockRenderInfo resolveBlockInfoForHud(boolean schematicSide) {
        BlockInfoHudContext ctx = BLOCK_INFO_CONTEXT.get();
        if (ctx == null || ctx.pos == null) return null;
        return schematicSide
                ? resolveSchematicRenderInfo(ctx.worldSchematic, ctx.pos)
                : resolveWorldRenderInfo(ctx.pos);
    }

    public static CustomBlockRenderInfo resolveSchematicRenderInfo(WorldSchematic worldSchematic, BlockPos pos) {
        if (worldSchematic == null || pos == null) return null;
        List<SchematicCustomBlock> blocks = getSchematicBlocksAt(worldSchematic, pos);
        if (blocks.isEmpty()) return null;

        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            warmKnownNamesFromInventory(mc.player.getInventory());
        }

        SchematicCustomBlock primary = blocks.get(0);
        ItemStack icon = createDisplayStack(primary.blockId, primary.state, primary.displayStack);
        String displayName = icon.getHoverName().getString();
        List<String> props = buildHudPropertyLines(primary.state, primary.getFacing(), extractSchematicAttachmentIds(blocks));
        return new CustomBlockRenderInfo(icon, displayName, primary.blockId, props);
    }

    public static CustomBlockRenderInfo resolveWorldRenderInfo(BlockPos pos) {
        if (pos == null) return null;
        List<TrackedCustomBlock> blocks = filterNonOverlay(CustomBlockWorldTracker.getBlocksAt(pos));
        if (blocks.isEmpty()) return null;

        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            warmKnownNamesFromInventory(mc.player.getInventory());
        }

        TrackedCustomBlock primary = blocks.get(0);
        ItemStack icon = createDisplayStack(primary.getBlockId(), primary.getState(), ItemStack.EMPTY);
        String displayName = icon.getHoverName().getString();
        List<String> props = buildHudPropertyLines(primary.getState(), getWorldFacing(primary), extractWorldAttachmentIds(blocks));
        return new CustomBlockRenderInfo(icon, displayName, primary.getBlockId(), props);
    }

    private static List<String> buildHudPropertyLines(CustomBlockState state, Direction facing, List<String> attachmentIds) {
        List<String> props = new ArrayList<>();
        if (state != null) {
            if (facing != null && shouldCompareFacing(state)) {
                props.add("facing = " + facing.getName());
            }
            for (Map.Entry<String, String> e : state.getProperties().entrySet()) {
                String k = e.getKey();
                if ("inventory".equals(k) || "north".equals(k) || "east".equals(k)
                        || "south".equals(k) || "west".equals(k) || "up".equals(k) || "down".equals(k)) {
                    continue;
                }
                props.add(k + " = " + e.getValue());
            }
        }
        if (attachmentIds != null && !attachmentIds.isEmpty()) {
            props.add("attachments = " + String.join(", ", attachmentIds));
        }
        return props;
    }

    private static List<String> extractSchematicAttachmentIds(List<SchematicCustomBlock> list) {
        if (list.size() <= 1) return Collections.emptyList();
        List<String> ids = new ArrayList<>();
        for (int i = 1; i < list.size(); i++) {
            if (list.get(i).isAttachment()) {
                ids.add(list.get(i).blockId);
            }
        }
        return ids;
    }

    private static List<String> extractWorldAttachmentIds(List<TrackedCustomBlock> list) {
        if (list.size() <= 1) return Collections.emptyList();
        List<String> ids = new ArrayList<>();
        for (int i = 1; i < list.size(); i++) {
            if (list.get(i).getKind() == CustomBlockKind.ATTACHMENT) {
                ids.add(list.get(i).getBlockId());
            }
        }
        return ids;
    }

    /**
     * Replaces {@code minecraft:barrier} text lines in Litematica's Block Info Lines HUD
     * with SkyBlockM custom block info (including side-by-side mismatch display when both are BARRIER).
     *
     * @return {@code true} if lines were populated for a SkyBlockM custom block.
     */
    public static boolean tryPopulateBlockInfoLines(
            List<String> lines,
            BlockPos pos,
            WorldSchematic worldSchematic,
            ClientLevel worldClient,
            boolean isSchematicHit
    ) {
        if (lines == null || pos == null || worldSchematic == null || worldClient == null) return false;
        BlockState stateSchem = worldSchematic.getBlockState(pos);
        BlockState stateClient = worldClient.getBlockState(pos);

        CustomBlockRenderInfo schemInfo = stateSchem.is(Blocks.BARRIER)
                ? resolveSchematicRenderInfo(worldSchematic, pos)
                : null;
        CustomBlockRenderInfo worldInfo = stateClient.is(Blocks.BARRIER)
                ? resolveWorldRenderInfo(pos)
                : null;

        if (schemInfo == null && worldInfo == null) {
            return false;
        }

        lines.clear();
        ComparisonResult cmp = (stateSchem.is(Blocks.BARRIER) && stateClient.is(Blocks.BARRIER))
                ? compareBarrierCustomBlocks(worldSchematic, pos)
                : ComparisonResult.NOT_APPLICABLE;

        if (cmp == ComparisonResult.WRONG_BLOCK || cmp == ComparisonResult.WRONG_STATE) {
            lines.add("§nSchematic:");
            appendInfoLines(lines, schemInfo, stateSchem);
            lines.add("");
            lines.add("§nWorld (" + (cmp == ComparisonResult.WRONG_BLOCK ? "§cWrong Block§r" : "§6Wrong State§r") + "):");
            appendInfoLines(lines, worldInfo, stateClient);
            return true;
        }

        if (isSchematicHit && schemInfo != null) {
            lines.add("§nSchematic:");
            appendInfoLines(lines, schemInfo, stateSchem);
            return true;
        }
        if (worldInfo != null) {
            lines.add("§nWorld:");
            appendInfoLines(lines, worldInfo, stateClient);
            return true;
        }
        if (schemInfo != null) {
            lines.add("§nSchematic:");
            appendInfoLines(lines, schemInfo, stateSchem);
            return true;
        }
        return false;
    }

    private static void appendInfoLines(List<String> lines, CustomBlockRenderInfo info, BlockState fallbackState) {
        if (info != null) {
            lines.add("§f" + info.displayName);
            lines.add("§7" + info.blockId);
            for (String p : info.properties) {
                lines.add("§7" + p);
            }
        } else if (fallbackState != null) {
            lines.add(fallbackState.getBlock().getName().getString());
        }
    }

    // ==================== Display Stack & Name Helpers ====================

    public static ItemStack createDisplayStack(String blockId, CustomBlockState state, ItemStack sampleStack) {
        ItemStack stack = ResourcePackBlockIndex.createRepresentativeStackForBlockId(blockId, sampleStack);
        if (stack.isEmpty() && state != null) {
            ItemStack fromModel = ResourcePackBlockIndex.createStackForModel(state.getModelId(), sampleStack);
            if (fromModel != null && !fromModel.isEmpty()) {
                stack = fromModel;
            }
        }
        if (stack.isEmpty()) {
            stack = sampleStack != null && !sampleStack.isEmpty()
                    ? sampleStack.copyWithCount(1)
                    : new ItemStack(Items.BARRIER);
        }

        Component name = KNOWN_ITEM_NAMES.get(blockId);
        if (name == null) {
            name = Component.literal(formatFriendlyBlockName(blockId));
        }
        applyCustomDisplayName(stack, name);
        return stack;
    }

    public static void warmKnownNamesFromInventory(Inventory inventory) {
        if (inventory == null || !ResourcePackBlockIndex.isLoaded()) return;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            CustomBlockState state = ResourcePackBlockIndex.resolveItemStack(stack);
            if (state == null) continue;
            Component hover = stack.getHoverName();
            String plain = hover.getString();
            if (plain != null && !plain.isEmpty() && !plain.equalsIgnoreCase("Barrier") && !plain.equalsIgnoreCase("Барьер")) {
                KNOWN_ITEM_NAMES.put(state.getBlockId(), hover.copy());
            }
        }
    }

    public static String formatFriendlyBlockName(String blockId) {
        if (blockId == null || blockId.isEmpty()) return "Unknown Custom Block";
        int colon = blockId.indexOf(':');
        String ns = colon >= 0 ? blockId.substring(0, colon) : "";
        String path = colon >= 0 ? blockId.substring(colon + 1) : blockId;
        String[] parts = path.replace('/', ' ').replace('_', ' ').split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0)));
            if (p.length() > 1) sb.append(p.substring(1));
        }
        if (!ns.isEmpty()) {
            sb.append(" [").append(ns).append(']');
        }
        return sb.toString();
    }

    private static void applyCustomDisplayName(ItemStack stack, Component name) {
        if (stack == null || stack.isEmpty() || name == null) return;
        //? if >=1.21 {
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, name);
        //?} else {
        /*stack.setHoverName(name);
        *///?}
    }

    // ==================== Schematic NBT Parsing (MaterialListSchematic) ====================

    private static Vec3 extractEntityInfoPos(LitematicaSchematic.EntityInfo info) {
        if (info == null) return null;
        //? if >=1.21.11 {
        return info.posVec();
        //?} else {
        /*return info.posVec;
        *///?}
    }

    private static CompoundTag extractEntityInfoNbt(LitematicaSchematic.EntityInfo info) {
        if (info == null) return null;
        //? if >=1.21.11 {
        var data = info.nbt();
        return data != null ? fi.dy.masa.malilib.util.data.tag.converter.DataConverterNbt.toVanillaCompound(data) : null;
        //?} else {
        /*return info.nbt;
        *///?}
    }

    /**
     * Parses a {@code minecraft:item_display} entity entry from a saved {@link LitematicaSchematic}
     * into its {@link CustomBlockState} across all NBT/DataComponents formats (1.20.1 -> 26.3).
     */
    public static CustomBlockState resolveSchematicEntityInfo(LitematicaSchematic.EntityInfo info) {
        CompoundTag entityTag = extractEntityInfoNbt(info);
        if (entityTag == null) return null;

        String entityId = readString(entityTag, "id");
        if (!"minecraft:item_display".equals(entityId) && !"item_display".equals(entityId)) {
            return null;
        }

        CompoundTag itemTag = readCompound(entityTag, "item");
        if (itemTag == null) return null;

        String itemId = readString(itemTag, "id");
        if (itemId == null || itemId.isEmpty()) return null;

        String itemModelKey = itemId;
        boolean hasCmd = false;
        float cmd = 0.0f;

        // 1.21+ components format
        CompoundTag components = readCompound(itemTag, "components");
        if (components != null) {
            String customItemModel = readString(components, "minecraft:item_model");
            if (customItemModel != null && !customItemModel.isEmpty()) {
                itemModelKey = customItemModel;
            }
            Tag cmdTag = components.get("minecraft:custom_model_data");
            if (cmdTag instanceof NumericTag num) {
                hasCmd = true;
                cmd = readNumericAsFloat(num);
            } else if (cmdTag instanceof CompoundTag cmdComp) {
                ListTag floats = readList(cmdComp, "floats");
                if (floats != null && !floats.isEmpty() && floats.get(0) instanceof NumericTag firstFloat) {
                    hasCmd = true;
                    cmd = readNumericAsFloat(firstFloat);
                }
            }
        }

        // <=1.20.4 legacy tag format
        if (!hasCmd) {
            CompoundTag legacyTag = readCompound(itemTag, "tag");
            if (legacyTag != null && legacyTag.contains("CustomModelData")) {
                Tag legacyCmd = legacyTag.get("CustomModelData");
                if (legacyCmd instanceof NumericTag num) {
                    hasCmd = true;
                    cmd = readNumericAsFloat(num);
                }
            }
        }

        return ResourcePackBlockIndex.resolveItemKeyAndCmd(itemModelKey, hasCmd, cmd);
    }

    private static boolean isBarrierInRegionContainer(
            LitematicaBlockStateContainer container,
            int minRx,
            int minRy,
            int minRz,
            BlockPos pos
    ) {
        if (container == null || pos == null) return false;
        Vec3i size = container.getSize();
        int ix = pos.getX() - minRx;
        int iy = pos.getY() - minRy;
        int iz = pos.getZ() - minRz;
        if (ix < 0 || iy < 0 || iz < 0 || ix >= size.getX() || iy >= size.getY() || iz >= size.getZ()) {
            return false;
        }
        BlockState bs = container.get(ix, iy, iz);
        return bs != null && bs.is(Blocks.BARRIER);
    }

    private static boolean isMultiBlockSchematicEntity(CompoundTag entityTag, CustomBlockState state) {
        if (BlockModelClassifier.isWholeMultiblockCompleted(state)
                || BlockModelClassifier.isHomogeneousMultiblockShell(state)) {
            return true;
        }
        if (state.getKind() == CustomBlockKind.MULTIBLOCK_CONTROLLER
                || state.getKind() == CustomBlockKind.MULTIBLOCK_PART) {
            CompoundTag tr = readCompound(entityTag, "transformation");
            if (tr != null) {
                ListTag scale = readList(tr, "scale");
                if (scale != null && scale.size() >= 3) {
                    float sx = readListFloat(scale, 0, 1.0f);
                    float sy = readListFloat(scale, 1, 1.0f);
                    float sz = readListFloat(scale, 2, 1.0f);
                    return Math.abs(sx) >= 1.35f || Math.abs(sy) >= 1.35f || Math.abs(sz) >= 1.35f;
                }
            }
        }
        return false;
    }

    private static Transformation parseEntityNbtTransformation(CompoundTag entityTag) {
        CompoundTag tr = readCompound(entityTag, "transformation");
        if (tr == null) return CustomBlockHitboxManager.identityTransform();
        Vector3f trans = new Vector3f(0.0f, 0.0f, 0.0f);
        Quaternionf leftRot = new Quaternionf();
        Vector3f scale = new Vector3f(1.0f, 1.0f, 1.0f);
        Quaternionf rightRot = new Quaternionf();

        ListTag tList = readList(tr, "translation");
        if (tList != null && tList.size() >= 3) {
            trans.set(readListFloat(tList, 0, 0.0f), readListFloat(tList, 1, 0.0f), readListFloat(tList, 2, 0.0f));
        }
        ListTag lrList = readList(tr, "left_rotation");
        if (lrList != null && lrList.size() >= 4) {
            leftRot.set(
                    readListFloat(lrList, 0, 0.0f),
                    readListFloat(lrList, 1, 0.0f),
                    readListFloat(lrList, 2, 0.0f),
                    readListFloat(lrList, 3, 1.0f)
            );
        }
        ListTag sList = readList(tr, "scale");
        if (sList != null && sList.size() >= 3) {
            scale.set(readListFloat(sList, 0, 1.0f), readListFloat(sList, 1, 1.0f), readListFloat(sList, 2, 1.0f));
        }
        ListTag rrList = readList(tr, "right_rotation");
        if (rrList != null && rrList.size() >= 4) {
            rightRot.set(
                    readListFloat(rrList, 0, 0.0f),
                    readListFloat(rrList, 1, 0.0f),
                    readListFloat(rrList, 2, 0.0f),
                    readListFloat(rrList, 3, 1.0f)
            );
        }
        return new Transformation(trans, leftRot, scale, rightRot);
    }

    private static float readRotationYaw(CompoundTag entityTag) {
        ListTag rot = readList(entityTag, "Rotation");
        return (rot != null && !rot.isEmpty()) ? readListFloat(rot, 0, 0.0f) : 0.0f;
    }

    private static float readRotationPitch(CompoundTag entityTag) {
        ListTag rot = readList(entityTag, "Rotation");
        return (rot != null && rot.size() >= 2) ? readListFloat(rot, 1, 0.0f) : 0.0f;
    }

    private static ItemDisplayContext parseItemDisplayContext(CompoundTag entityTag) {
        String s = readString(entityTag, "item_display");
        if (s == null || s.isEmpty()) return ItemDisplayContext.NONE;
        if ("head".equalsIgnoreCase(s)) return ItemDisplayContext.HEAD;
        if ("fixed".equalsIgnoreCase(s)) return ItemDisplayContext.FIXED;
        return ItemDisplayContext.NONE;
    }

    private static float readListFloat(ListTag list, int idx, float fallback) {
        if (list == null || idx < 0 || idx >= list.size()) return fallback;
        Tag t = list.get(idx);
        return t instanceof NumericTag num ? readNumericAsFloat(num) : fallback;
    }

    private static String readString(CompoundTag tag, String key) {
        if (tag == null || !tag.contains(key)) return null;
        //? if >=1.21.5 {
        return tag.getString(key).orElse(null);
        //?} else {
        /*return tag.getString(key);
        *///?}
    }

    private static CompoundTag readCompound(CompoundTag tag, String key) {
        if (tag == null || !tag.contains(key)) return null;
        //? if >=1.21.5 {
        return tag.getCompound(key).orElse(null);
        //?} else {
        /*Tag t = tag.get(key);
        return t instanceof CompoundTag ct ? ct : null;
        *///?}
    }

    private static ListTag readList(CompoundTag tag, String key) {
        if (tag == null || !tag.contains(key)) return null;
        //? if >=1.21.5 {
        return tag.getList(key).orElse(null);
        //?} else {
        /*Tag t = tag.get(key);
        return t instanceof ListTag lt ? lt : null;
        *///?}
    }

    private static float readNumericAsFloat(NumericTag num) {
        //? if >=1.21.5 {
        return num.floatValue();
        //?} else {
        /*return num.getAsFloat();
        *///?}
    }

    private static int getMinBuildHeight(Level level) {
        //? if >=1.21.3 {
        return level.getMinY();
        //?} else {
        /*return level.getMinBuildHeight();
        *///?}
    }

    private static int getMaxBuildHeight(Level level) {
        //? if >=1.21.3 {
        return level.getMaxY();
        //?} else {
        /*return level.getMaxBuildHeight();
        *///?}
    }

    private static boolean isCreativeMode(LocalPlayer player) {
        //? if >=1.21 {
        return player.hasInfiniteMaterials();
        //?} else {
        /*return player.getAbilities().instabuild;
        *///?}
    }

    private static long packChunkKey(int cx, int cz) {
        return ((long) cx & 0xFFFFFFFFL) | (((long) cz & 0xFFFFFFFFL) << 32);
    }

    public static WorldSchematic getSchematicWorld() {
        return SchematicWorldHandler.getSchematicWorld();
    }
}
