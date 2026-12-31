package despairscent.skyblockm.tweaks.features.blocktracker;

import com.mojang.math.Transformation;
import despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Client-side spatial tracker that maintains a live map of all SkyBlockM custom blocks
 * in the loaded world, resolved dynamically from the active resource pack.
 * <p>
 * Works independently of {@code itemDisplayBaking} so any feature in the mod can query
 * what custom block and state exists at any {@link BlockPos}.
 */
public final class CustomBlockWorldTracker {

    public interface Listener {
        default void onBlockAdded(BlockPos pos, TrackedCustomBlock block) {}
        default void onBlockChanged(BlockPos pos, TrackedCustomBlock oldBlock, TrackedCustomBlock newBlock) {}
        default void onBlockRemoved(BlockPos pos, TrackedCustomBlock block) {}
        default void onCleared() {}
    }

    private static final class EntityFingerprint {
        long generation;
        BlockPos pos;
        float yaw;
        float pitch;
        float sx, sy, sz;
        float tx, ty, tz;
        float lrx, lry, lrz, lrw;
        Item item;
        String itemModelKey;
        float cmd;
        boolean empty;

        boolean matches(
                long gen, BlockPos pos, float yaw, float pitch,
                float sx, float sy, float sz,
                float tx, float ty, float tz,
                float lrx, float lry, float lrz, float lrw,
                Item item, String itemModelKey, float cmd, boolean empty
        ) {
            if (this.generation != gen || this.empty != empty) return false;
            if (!Objects.equals(this.pos, pos)) return false;
            if (Math.abs(this.yaw - yaw) > 0.05f || Math.abs(this.pitch - pitch) > 0.05f) return false;
            if (Math.abs(this.sx - sx) > 0.01f || Math.abs(this.sy - sy) > 0.01f || Math.abs(this.sz - sz) > 0.01f) return false;
            if (Math.abs(this.tx - tx) > 0.01f || Math.abs(this.ty - ty) > 0.01f || Math.abs(this.tz - tz) > 0.01f) return false;
            if (Math.abs(this.lrx - lrx) > 0.01f || Math.abs(this.lry - lry) > 0.01f
                    || Math.abs(this.lrz - lrz) > 0.01f || Math.abs(this.lrw - lrw) > 0.01f) return false;
            if (empty) return true;
            if (this.item != item || !Objects.equals(this.itemModelKey, itemModelKey)) return false;
            return Float.isNaN(this.cmd) ? Float.isNaN(cmd) : Float.compare(this.cmd, cmd) == 0;
        }

        void set(
                long gen, BlockPos pos, float yaw, float pitch,
                float sx, float sy, float sz,
                float tx, float ty, float tz,
                float lrx, float lry, float lrz, float lrw,
                Item item, String itemModelKey, float cmd, boolean empty
        ) {
            this.generation = gen;
            this.pos = pos;
            this.yaw = yaw;
            this.pitch = pitch;
            this.sx = sx;
            this.sy = sy;
            this.sz = sz;
            this.tx = tx;
            this.ty = ty;
            this.tz = tz;
            this.lrx = lrx;
            this.lry = lry;
            this.lrz = lrz;
            this.lrw = lrw;
            this.item = item;
            this.itemModelKey = itemModelKey;
            this.cmd = cmd;
            this.empty = empty;
        }
    }

    private static int effectivePrimaryOrder(TrackedCustomBlock b) {
        if (b.isMultiblockFootprint()) {
            return 4;
        }
        int kindPrio = b.getKind().getPrimaryPriority();
        if (b.getKind() == CustomBlockKind.ATTACHMENT) return 5;
        if (b.getKind() == CustomBlockKind.OVERLAY) return 6;
        return kindPrio;
    }

    private static final Comparator<TrackedCustomBlock> PRIMARY_ORDER = Comparator
            .comparingInt(CustomBlockWorldTracker::effectivePrimaryOrder)
            .thenComparingInt(TrackedCustomBlock::getEntityId);

    private static final int MAX_FOOTPRINT_BLOCKS = 2048;

    private static final ConcurrentHashMap<BlockPos, CopyOnWriteArrayList<TrackedCustomBlock>> BLOCKS_BY_POS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, TrackedCustomBlock> ENTITY_ID_TO_BLOCK = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, List<TrackedCustomBlock>> ENTITY_ID_TO_FOOTPRINT = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, EntityFingerprint> ENTITY_FINGERPRINTS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, Set<BlockPos>> POSITIONS_BY_CHUNK = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Set<BlockPos>> POSITIONS_BY_BLOCK_ID = new ConcurrentHashMap<>();
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private static final AtomicLong INDEX_GENERATION = new AtomicLong(0L);

    private CustomBlockWorldTracker() {
    }

    public static void addListener(Listener listener) {
        if (listener != null && !LISTENERS.contains(listener)) {
            LISTENERS.add(listener);
        }
    }

    public static void removeListener(Listener listener) {
        if (listener != null) {
            LISTENERS.remove(listener);
        }
    }

    /**
     * Called from the client resource reload listener whenever resource packs are loaded/reloaded.
     */
    public static void onResourceReload(ResourceManager manager) {
        ResourcePackBlockIndex.reload(manager);
        INDEX_GENERATION.incrementAndGet();
        clearWorldDataOnly();

        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            if (client.isSameThread()) {
                rescanLoadedWorld(client);
            } else {
                client.execute(() -> rescanLoadedWorld(client));
            }
        }
    }

    /**
     * Clears all tracked world block data (on world unload / server disconnect).
     */
    public static void clear() {
        clearWorldDataOnly();
        for (Listener listener : LISTENERS) {
            try {
                listener.onCleared();
            } catch (Throwable ignored) {}
        }
    }

    private static void clearWorldDataOnly() {
        BLOCKS_BY_POS.clear();
        ENTITY_ID_TO_BLOCK.clear();
        ENTITY_ID_TO_FOOTPRINT.clear();
        ENTITY_FINGERPRINTS.clear();
        POSITIONS_BY_CHUNK.clear();
        POSITIONS_BY_BLOCK_ID.clear();
        despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat.clearCaches();
    }

    /**
     * Rescans all currently loaded entities in the client level.
     */
    public static int rescanLoadedWorld(Minecraft client) {
        if (client == null || client.level == null) {
            return 0;
        }
        clearWorldDataOnly();
        int tracked = 0;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof Display.ItemDisplay display) {
                onEntityUpdated(display);
                if (ENTITY_ID_TO_BLOCK.containsKey(display.getId())) {
                    tracked++;
                }
            }
        }
        return tracked;
    }

    public static void onEntityTracked(Entity entity) {
        if (entity instanceof Display.ItemDisplay display) {
            onEntityUpdated(display);
        }
    }

    public static void onEntityUntracked(Entity entity) {
        if (entity instanceof Display.ItemDisplay display && despairscent.skyblockm.tweaks.ModUtils.hasEntityId(display)) {
            onEntityRemoved(display.getId());
        }
    }

    public static void onEntityRemoved(int entityId) {
        ENTITY_FINGERPRINTS.remove(entityId);
        removeFootprintForEntity(entityId);
        TrackedCustomBlock prev = ENTITY_ID_TO_BLOCK.remove(entityId);
        if (prev != null) {
            removeEntryFromSpatialMaps(prev);
            notifyRemoved(prev.getPos(), prev);
        }
    }

    private static void removeFootprintForEntity(int entityId) {
        List<TrackedCustomBlock> prevFootprint = ENTITY_ID_TO_FOOTPRINT.remove(entityId);
        if (prevFootprint == null || prevFootprint.isEmpty()) return;
        for (TrackedCustomBlock fb : prevFootprint) {
            removeEntryFromSpatialMaps(fb);
        }
    }

    private static long packChunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX & 0xFFFFFFFFL) | (((long) chunkZ & 0xFFFFFFFFL) << 32);
    }

    /**
     * Cleans up any tracked blockstate-override entries in an unloaded chunk.
     * (Entity-backed blocks are also cleaned up via {@link #onEntityUntracked(Entity)}.)
     */
    public static void onChunkUnloaded(int chunkX, int chunkZ) {
        long chunkKey = packChunkKey(chunkX, chunkZ);
        Set<BlockPos> positions = POSITIONS_BY_CHUNK.get(chunkKey);
        if (positions == null || positions.isEmpty()) return;

        for (BlockPos pos : List.copyOf(positions)) {
            CopyOnWriteArrayList<TrackedCustomBlock> list = BLOCKS_BY_POS.get(pos);
            if (list == null) continue;
            for (TrackedCustomBlock b : list) {
                if (b.getSource() == TrackedCustomBlock.Source.BLOCK_STATE) {
                    removeEntryFromSpatialMaps(b);
                    notifyRemoved(pos, b);
                }
            }
        }
    }

    /**
     * Updates tracking state for a {@link Display.ItemDisplay}.
     * Uses an O(1) allocation-free fingerprint check so calling this from tick/data hooks is virtually free.
     */
    public static void onEntityUpdated(Display.ItemDisplay display) {
        if (!despairscent.skyblockm.tweaks.ModUtils.hasEntityId(display)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.level != null && display.level() != mc.level) {
            return;
        }
        if (display.isRemoved()) {
            onEntityRemoved(display.getId());
            return;
        }
        if (!ResourcePackBlockIndex.isLoaded()) {
            return;
        }

        int entityId = display.getId();
        BlockPos pos = display.blockPosition();
        float yaw = display.getYRot();
        float pitch = display.getXRot();
        long gen = INDEX_GENERATION.get();

        Transformation affine = CustomBlockHitboxManager.getSyncedTransformation(display);
        Vector3fc sc = CustomBlockHitboxManager.getTransformScale(affine);
        Vector3fc tr = CustomBlockHitboxManager.getTransformTranslation(affine);
        Quaternionfc lr = CustomBlockHitboxManager.getTransformLeftRotation(affine);
        float sx = sc != null ? sc.x() : 1.0f, sy = sc != null ? sc.y() : 1.0f, sz = sc != null ? sc.z() : 1.0f;
        float tx = tr != null ? tr.x() : 0.0f, ty = tr != null ? tr.y() : 0.0f, tz = tr != null ? tr.z() : 0.0f;
        float lrx = lr != null ? lr.x() : 0.0f, lry = lr != null ? lr.y() : 0.0f,
                lrz = lr != null ? lr.z() : 0.0f, lrw = lr != null ? lr.w() : 1.0f;

        ItemStack stack = extractSyncedItemStack(display);
        boolean empty = stack == null || stack.isEmpty();
        Item item = empty ? null : stack.getItem();
        String itemModelKey = empty ? null : ResourcePackBlockIndex.getItemModelKey(stack);
        float cmd = empty ? Float.NaN : ResourcePackBlockIndex.getCustomModelDataFloat(stack);

        EntityFingerprint fp = ENTITY_FINGERPRINTS.get(entityId);
        if (fp != null && fp.matches(gen, pos, yaw, pitch, sx, sy, sz, tx, ty, tz, lrx, lry, lrz, lrw, item, itemModelKey, cmd, empty)) {
            return;
        }

        BlockPos immutablePos = pos.immutable();
        if (fp == null) {
            fp = new EntityFingerprint();
            ENTITY_FINGERPRINTS.put(entityId, fp);
        }
        fp.set(gen, immutablePos, yaw, pitch, sx, sy, sz, tx, ty, tz, lrx, lry, lrz, lrw, item, itemModelKey, cmd, empty);

        CustomBlockState resolved = empty ? null : ResourcePackBlockIndex.resolveItemStack(stack);
        if (resolved == null) {
            removeFootprintForEntity(entityId);
            TrackedCustomBlock prev = ENTITY_ID_TO_BLOCK.remove(entityId);
            if (prev != null) {
                removeEntryFromSpatialMaps(prev);
                notifyRemoved(prev.getPos(), prev);
            }
            return;
        }

        int cmdInt = Float.isNaN(cmd) ? -1 : Math.round(cmd);
        TrackedCustomBlock next = new TrackedCustomBlock(
                immutablePos,
                resolved,
                TrackedCustomBlock.Source.ITEM_DISPLAY,
                entityId,
                display.getX(),
                display.getY(),
                display.getZ(),
                yaw,
                pitch,
                itemModelKey,
                cmdInt
        );

        TrackedCustomBlock prev = ENTITY_ID_TO_BLOCK.put(entityId, next);
        boolean visualSame = prev != null && prev.sameVisualState(next);
        if (prev != null) {
            if (visualSame) {
                replaceEntryInPlace(prev, next);
            } else {
                removeEntryFromSpatialMaps(prev);
                addEntryToSpatialMaps(next);
            }
        } else {
            addEntryToSpatialMaps(next);
        }

        // Expand assembled multi-block ItemDisplays (e.g. mainframe/completed, scrubber/full_top,
        // blast_furnace/coil/*/big_full, vacuum_freezer/completed) onto every block inside their world footprint.
        updateMultiblockFootprint(display, entityId, immutablePos, resolved, yaw, pitch, itemModelKey, cmdInt);

        if (visualSame) {
            return;
        }

        if (CustomBlockHitboxManager.isEntityAabbMode()) {
            CustomBlockHitboxManager.syncEntityBoundingBox(display);
        }

        if (prev == null) {
            notifyAdded(immutablePos, next);
        } else if (prev.getPos().equals(immutablePos)) {
            notifyChanged(immutablePos, prev, next);
        } else {
            notifyRemoved(prev.getPos(), prev);
            notifyAdded(immutablePos, next);
        }
    }

    private static void updateMultiblockFootprint(
            Display.ItemDisplay display,
            int entityId,
            BlockPos anchorPos,
            CustomBlockState resolved,
            float yaw,
            float pitch,
            String itemModelKey,
            int cmdInt
    ) {
        removeFootprintForEntity(entityId);
        if (!CustomBlockHitboxManager.isOversizedMultiblockDisplay(display, resolved)) {
            return;
        }

        AABB worldBox = CustomBlockHitboxManager.computeEntityWorldUnionBox(display, resolved.getModelId());
        List<BlockPos> covered = CustomBlockHitboxManager.collectCoveredBlocks(worldBox, MAX_FOOTPRINT_BLOCKS);
        if (covered.size() <= 1) {
            return;
        }

        CustomBlockState projectedState;
        if (BlockModelClassifier.isHomogeneousMultiblockShell(resolved)) {
            projectedState = resolved;
        } else if (BlockModelClassifier.isWholeMultiblockCompleted(resolved)) {
            projectedState = ResourcePackBlockIndex.resolveDefaultMultiblockPartState(resolved);
            if (projectedState == null) {
                projectedState = resolved;
            }
        } else {
            projectedState = resolved;
        }

        List<TrackedCustomBlock> footprintEntries = new ArrayList<>(covered.size());
        for (BlockPos bpos : covered) {
            if (bpos.equals(anchorPos)) {
                continue;
            }
            TrackedCustomBlock fb = new TrackedCustomBlock(
                    bpos,
                    projectedState,
                    TrackedCustomBlock.Source.MULTIBLOCK_FOOTPRINT,
                    entityId,
                    bpos.getX() + 0.5,
                    bpos.getY() + 0.5,
                    bpos.getZ() + 0.5,
                    yaw,
                    pitch,
                    itemModelKey,
                    cmdInt
            );
            addEntryToSpatialMaps(fb);
            footprintEntries.add(fb);
        }

        if (!footprintEntries.isEmpty()) {
            ENTITY_ID_TO_FOOTPRINT.put(entityId, footprintEntries);
        }
    }

    /**
     * Tracks changes to vanilla blocks that have custom resource pack {@code blockstates/*.json} overrides
     * (e.g. {@code decor:railing_yellow} on {@code minecraft:iron_trapdoor}).
     */
    public static void onBlockChanged(BlockPos pos, BlockState newState) {
        if (pos == null || !ResourcePackBlockIndex.isLoaded()) return;
        BlockPos immutablePos = pos.immutable();

        CustomBlockState resolved = (newState != null && ResourcePackBlockIndex.isOverriddenVanillaBlock(newState.getBlock()))
                ? ResourcePackBlockIndex.resolveBlockState(newState)
                : null;

        TrackedCustomBlock prevBlockStateEntry = findBlockStateEntryAt(immutablePos);
        if (resolved == null) {
            if (prevBlockStateEntry != null) {
                removeEntryFromSpatialMaps(prevBlockStateEntry);
                notifyRemoved(immutablePos, prevBlockStateEntry);
            }
            return;
        }

        TrackedCustomBlock next = new TrackedCustomBlock(
                immutablePos,
                resolved,
                TrackedCustomBlock.Source.BLOCK_STATE,
                -1,
                immutablePos.getX() + 0.5,
                immutablePos.getY() + 0.5,
                immutablePos.getZ() + 0.5,
                0.0f,
                0.0f,
                "",
                -1
        );

        if (prevBlockStateEntry != null) {
            if (prevBlockStateEntry.sameVisualState(next)) {
                return;
            }
            removeEntryFromSpatialMaps(prevBlockStateEntry);
            addEntryToSpatialMaps(next);
            notifyChanged(immutablePos, prevBlockStateEntry, next);
        } else {
            addEntryToSpatialMaps(next);
            notifyAdded(immutablePos, next);
        }
    }

    /**
     * Reads the latest synced {@link ItemStack} directly from {@code Display.ItemDisplay} via {@code getSlot(0)},
     * falling back to {@code itemRenderState()} if needed.
     */
    public static ItemStack extractSyncedItemStack(Display.ItemDisplay display) {
        if (display == null) return ItemStack.EMPTY;
        try {
            var slot = display.getSlot(0);
            if (slot != null) {
                ItemStack direct = slot.get();
                if (direct != null && !direct.isEmpty()) {
                    return direct;
                }
            }
        } catch (Throwable ignored) {}

        var renderState = display.itemRenderState();
        if (renderState != null && !renderState.itemStack().isEmpty()) {
            return renderState.itemStack();
        }
        return ItemStack.EMPTY;
    }

    // ==================== Public Query API ====================

    /**
     * Returns all custom blocks (including attachments/overlays and any vanilla blockstate override)
     * present at {@code pos}, ordered by primary priority.
     */
    public static List<TrackedCustomBlock> getBlocksAt(BlockPos pos) {
        if (pos == null) return Collections.emptyList();
        BlockPos key = pos.immutable();
        CopyOnWriteArrayList<TrackedCustomBlock> list = BLOCKS_BY_POS.get(key);
        List<TrackedCustomBlock> result = null;
        boolean hasBlockStateEntry = false;
        String hostMultiblockRoot = null;
        Boolean isBarrierCached = null;

        if (list != null && !list.isEmpty()) {
            result = new ArrayList<>(list.size());
            for (TrackedCustomBlock b : list) {
                if (b.isMultiblockFootprint()) {
                    if (isBarrierCached == null) {
                        isBarrierCached = isLiveBarrierOrUnloaded(key);
                    }
                    if (!isBarrierCached) {
                        continue;
                    }
                    if (hostMultiblockRoot == null) {
                        hostMultiblockRoot = BlockModelClassifier.getMultiblockRoot(b.getState());
                    }
                } else if (b.getSource() == TrackedCustomBlock.Source.BLOCK_STATE) {
                    hasBlockStateEntry = true;
                }
                result.add(b);
            }

            // If a shared electricity:vacuum_freezer/*_completed port sits inside another multiblock's footprint
            // (e.g. computers:mainframe), remap it to that host multiblock's own canonical port block ID.
            boolean hasRealPrimary = false;
            for (int i = 0; i < result.size(); i++) {
                TrackedCustomBlock b = result.get(i);
                if (!b.isMultiblockFootprint() && !b.getKind().isAttachmentOrOverlay()) {
                    hasRealPrimary = true;
                }
                if (hostMultiblockRoot != null && b.getSource() == TrackedCustomBlock.Source.ITEM_DISPLAY) {
                    CustomBlockState remapped = ResourcePackBlockIndex.remapSharedMultiblockPort(hostMultiblockRoot, b.getState());
                    if (remapped != null) {
                        result.set(i, new TrackedCustomBlock(
                                b.getPos(),
                                remapped,
                                b.getSource(),
                                b.getEntityId(),
                                b.getX(),
                                b.getY(),
                                b.getZ(),
                                b.getYaw(),
                                b.getPitch(),
                                b.getSourceItemId(),
                                b.getCustomModelData()
                        ));
                    }
                }
            }
            // Drop redundant footprint entries when a real non-overlay/non-attachment custom block already occupies pos
            if (hasRealPrimary) {
                result.removeIf(TrackedCustomBlock::isMultiblockFootprint);
            }
        }

        // Also check live vanilla blockstate override on demand (covers already-loaded chunks)
        if (!hasBlockStateEntry) {
            TrackedCustomBlock liveBs = queryLiveBlockStateOverride(key);
            if (liveBs != null) {
                if (result == null) {
                    result = new ArrayList<>(1);
                }
                result.add(liveBs);
            }
        }

        if (result == null || result.isEmpty()) {
            return Collections.emptyList();
        }
        if (result.size() > 1) {
            result.sort(PRIMARY_ORDER);
        }
        return Collections.unmodifiableList(result);
    }

    private static boolean isLiveBarrierOrUnloaded(BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.level == null || !client.level.isLoaded(pos)) {
            return true;
        }
        return client.level.getBlockState(pos).is(Blocks.BARRIER);
    }

    /**
     * Returns the primary custom block at {@code pos} (preferring controllers/blocks/parts/conduits
     * over side attachments or temporary overlays), or {@code null} if none is present.
     */
    public static TrackedCustomBlock getPrimaryBlockAt(BlockPos pos) {
        List<TrackedCustomBlock> all = getBlocksAt(pos);
        return all.isEmpty() ? null : all.get(0);
    }

    /**
     * Convenience shortcut for {@code getPrimaryBlockAt(pos).getState()}.
     */
    public static CustomBlockState getBlockStateAt(BlockPos pos) {
        TrackedCustomBlock primary = getPrimaryBlockAt(pos);
        return primary != null ? primary.getState() : null;
    }

    /**
     * Returns side attachments/overlays at {@code pos} (e.g. servos, filters, ES buses, indicators).
     */
    public static List<TrackedCustomBlock> getAttachmentsAt(BlockPos pos) {
        List<TrackedCustomBlock> all = getBlocksAt(pos);
        if (all.isEmpty()) return Collections.emptyList();
        List<TrackedCustomBlock> attachments = new ArrayList<>();
        for (TrackedCustomBlock b : all) {
            if (b.getKind().isAttachmentOrOverlay()) {
                attachments.add(b);
            }
        }
        return attachments.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(attachments);
    }

    /**
     * Returns {@code true} if any tracked custom block at {@code pos} has the given canonical {@code blockId}
     * (e.g. {@code electricity:vacuum_freezer/controller} or {@code pipes:bronze/fluid}).
     */
    public static boolean isBlockAt(BlockPos pos, String canonicalBlockId) {
        if (pos == null || canonicalBlockId == null) return false;
        for (TrackedCustomBlock b : getBlocksAt(pos)) {
            if (canonicalBlockId.equals(b.getBlockId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the tracked custom block for a specific {@code Display.ItemDisplay} entity ID, or {@code null}.
     */
    public static TrackedCustomBlock getBlockByEntityId(int entityId) {
        return ENTITY_ID_TO_BLOCK.get(entityId);
    }

    /**
     * Returns an unmodifiable snapshot of all currently tracked positions containing {@code canonicalBlockId}.
     */
    public static Set<BlockPos> getPositionsByBlockId(String canonicalBlockId) {
        if (canonicalBlockId == null) return Collections.emptySet();
        Set<BlockPos> set = POSITIONS_BY_BLOCK_ID.get(canonicalBlockId);
        return set == null || set.isEmpty() ? Collections.emptySet() : Set.copyOf(set);
    }

    /**
     * Returns all tracked custom blocks inside the given chunk coordinates.
     */
    public static List<TrackedCustomBlock> getBlocksInChunk(int chunkX, int chunkZ) {
        long chunkKey = packChunkKey(chunkX, chunkZ);
        Set<BlockPos> positions = POSITIONS_BY_CHUNK.get(chunkKey);
        if (positions == null || positions.isEmpty()) {
            return Collections.emptyList();
        }
        List<TrackedCustomBlock> out = new ArrayList<>();
        for (BlockPos pos : positions) {
            CopyOnWriteArrayList<TrackedCustomBlock> atPos = BLOCKS_BY_POS.get(pos);
            if (atPos != null) {
                out.addAll(atPos);
            }
        }
        return out;
    }

    /**
     * Returns all tracked custom blocks within the inclusive axis-aligned box {@code [min, max]}.
     */
    public static List<TrackedCustomBlock> getBlocksInBox(BlockPos min, BlockPos max) {
        if (min == null || max == null) return Collections.emptyList();
        int minX = Math.min(min.getX(), max.getX());
        int minY = Math.min(min.getY(), max.getY());
        int minZ = Math.min(min.getZ(), max.getZ());
        int maxX = Math.max(min.getX(), max.getX());
        int maxY = Math.max(min.getY(), max.getY());
        int maxZ = Math.max(min.getZ(), max.getZ());

        int minCx = minX >> 4;
        int maxCx = maxX >> 4;
        int minCz = minZ >> 4;
        int maxCz = maxZ >> 4;

        List<TrackedCustomBlock> out = new ArrayList<>();
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                Set<BlockPos> positions = POSITIONS_BY_CHUNK.get(packChunkKey(cx, cz));
                if (positions == null || positions.isEmpty()) continue;
                for (BlockPos p : positions) {
                    if (p.getX() >= minX && p.getX() <= maxX
                            && p.getY() >= minY && p.getY() <= maxY
                            && p.getZ() >= minZ && p.getZ() <= maxZ) {
                        CopyOnWriteArrayList<TrackedCustomBlock> atPos = BLOCKS_BY_POS.get(p);
                        if (atPos != null) {
                            out.addAll(atPos);
                        }
                    }
                }
            }
        }
        return out;
    }

    /**
     * Finds all currently tracked blocks whose canonical {@code blockId} or {@code modelId}
     * contains {@code query} (case-insensitive).
     */
    public static List<TrackedCustomBlock> findBlocks(String query) {
        if (query == null || query.isEmpty()) return Collections.emptyList();
        String q = query.toLowerCase(Locale.ROOT);
        List<TrackedCustomBlock> out = new ArrayList<>();
        for (CopyOnWriteArrayList<TrackedCustomBlock> list : BLOCKS_BY_POS.values()) {
            for (TrackedCustomBlock b : list) {
                if (b.getBlockId().toLowerCase(Locale.ROOT).contains(q)
                        || b.getState().getModelId().toLowerCase(Locale.ROOT).contains(q)) {
                    out.add(b);
                }
            }
        }
        return out;
    }

    public static Set<BlockPos> getAllTrackedPositions() {
        return Set.copyOf(BLOCKS_BY_POS.keySet());
    }

    public static int getTrackedPositionCount() {
        return BLOCKS_BY_POS.size();
    }

    public static int getTrackedEntityBlockCount() {
        return ENTITY_ID_TO_BLOCK.size();
    }

    /**
     * Returns a map of {@code canonicalBlockId -> count} across all currently tracked blocks.
     */
    public static Map<String, Integer> getBlockCounts() {
        Map<String, Integer> counts = new HashMap<>();
        for (CopyOnWriteArrayList<TrackedCustomBlock> list : BLOCKS_BY_POS.values()) {
            for (TrackedCustomBlock b : list) {
                counts.merge(b.getBlockId(), 1, Integer::sum);
            }
        }
        return counts;
    }

    /**
     * Convenience wrapper around {@link ResourcePackBlockIndex#resolveItemStack(ItemStack)}.
     */
    public static CustomBlockState resolveItemStack(ItemStack stack) {
        return ResourcePackBlockIndex.resolveItemStack(stack);
    }

    /**
     * Convenience wrapper around {@link ResourcePackBlockIndex#resolveModelPath(String)}.
     */
    public static CustomBlockState resolveModelPath(String modelPath) {
        return ResourcePackBlockIndex.resolveModelPath(modelPath);
    }

    // ==================== Internal Helpers ====================

    private static TrackedCustomBlock queryLiveBlockStateOverride(BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.level == null) return null;
        Level level = client.level;
        if (!level.isLoaded(pos)) return null;
        BlockState bs = level.getBlockState(pos);
        if (!ResourcePackBlockIndex.isOverriddenVanillaBlock(bs.getBlock())) return null;
        CustomBlockState custom = ResourcePackBlockIndex.resolveBlockState(bs);
        if (custom == null) return null;
        return new TrackedCustomBlock(
                pos,
                custom,
                TrackedCustomBlock.Source.BLOCK_STATE,
                -1,
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                0.0f,
                0.0f,
                "",
                -1
        );
    }

    private static TrackedCustomBlock findBlockStateEntryAt(BlockPos pos) {
        CopyOnWriteArrayList<TrackedCustomBlock> list = BLOCKS_BY_POS.get(pos);
        if (list == null) return null;
        for (TrackedCustomBlock b : list) {
            if (b.getSource() == TrackedCustomBlock.Source.BLOCK_STATE) {
                return b;
            }
        }
        return null;
    }

    private static void replaceEntryInPlace(TrackedCustomBlock oldEntry, TrackedCustomBlock newEntry) {
        CopyOnWriteArrayList<TrackedCustomBlock> list = BLOCKS_BY_POS.get(oldEntry.getPos());
        if (list == null) {
            addEntryToSpatialMaps(newEntry);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            TrackedCustomBlock cur = list.get(i);
            if (cur.getEntityId() == oldEntry.getEntityId() && cur.getSource() == oldEntry.getSource()) {
                list.set(i, newEntry);
                return;
            }
        }
        list.add(newEntry);
    }

    private static void addEntryToSpatialMaps(TrackedCustomBlock entry) {
        BlockPos pos = entry.getPos();
        BLOCKS_BY_POS.computeIfAbsent(pos, k -> new CopyOnWriteArrayList<>()).add(entry);
        long chunkKey = packChunkKey(pos.getX() >> 4, pos.getZ() >> 4);
        POSITIONS_BY_CHUNK.computeIfAbsent(chunkKey, k -> ConcurrentHashMap.newKeySet()).add(pos);
        POSITIONS_BY_BLOCK_ID.computeIfAbsent(entry.getBlockId(), k -> ConcurrentHashMap.newKeySet()).add(pos);
    }

    private static void removeEntryFromSpatialMaps(TrackedCustomBlock entry) {
        BlockPos pos = entry.getPos();
        CopyOnWriteArrayList<TrackedCustomBlock> list = BLOCKS_BY_POS.get(pos);
        boolean posStillHasAny = false;
        boolean posStillHasSameBlockId = false;

        if (list != null) {
            list.removeIf(b -> b.getEntityId() == entry.getEntityId() && b.getSource() == entry.getSource());
            if (list.isEmpty()) {
                BLOCKS_BY_POS.remove(pos, list);
            } else {
                posStillHasAny = true;
                for (TrackedCustomBlock remaining : list) {
                    if (remaining.getBlockId().equals(entry.getBlockId())) {
                        posStillHasSameBlockId = true;
                        break;
                    }
                }
            }
        }

        if (!posStillHasAny) {
            long chunkKey = packChunkKey(pos.getX() >> 4, pos.getZ() >> 4);
            Set<BlockPos> chunkSet = POSITIONS_BY_CHUNK.get(chunkKey);
            if (chunkSet != null) {
                chunkSet.remove(pos);
                if (chunkSet.isEmpty()) {
                    POSITIONS_BY_CHUNK.remove(chunkKey, chunkSet);
                }
            }
        }

        if (!posStillHasSameBlockId) {
            Set<BlockPos> idSet = POSITIONS_BY_BLOCK_ID.get(entry.getBlockId());
            if (idSet != null) {
                idSet.remove(pos);
                if (idSet.isEmpty()) {
                    POSITIONS_BY_BLOCK_ID.remove(entry.getBlockId(), idSet);
                }
            }
        }
    }

    private static void notifyAdded(BlockPos pos, TrackedCustomBlock block) {
        for (Listener listener : LISTENERS) {
            try {
                listener.onBlockAdded(pos, block);
            } catch (Throwable ignored) {}
        }
    }

    private static void notifyChanged(BlockPos pos, TrackedCustomBlock oldBlock, TrackedCustomBlock newBlock) {
        for (Listener listener : LISTENERS) {
            try {
                listener.onBlockChanged(pos, oldBlock, newBlock);
            } catch (Throwable ignored) {}
        }
    }

    private static void notifyRemoved(BlockPos pos, TrackedCustomBlock block) {
        for (Listener listener : LISTENERS) {
            try {
                listener.onBlockRemoved(pos, block);
            } catch (Throwable ignored) {}
        }
    }
}
