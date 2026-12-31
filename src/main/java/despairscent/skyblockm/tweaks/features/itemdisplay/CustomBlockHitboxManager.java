package despairscent.skyblockm.tweaks.features.itemdisplay;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.math.Axis;
import com.mojang.math.Transformation;
import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.config.ItemDisplayHitboxConfig;
import despairscent.skyblockm.tweaks.features.blocktracker.BlockModelClassifier;
import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockKind;
import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockState;
import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockWorldTracker;
import despairscent.skyblockm.tweaks.features.blocktracker.ResourcePackBlockIndex;
import despairscent.skyblockm.tweaks.features.blocktracker.TrackedCustomBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

/**
 * Exact resource-pack-driven hitbox and per-entity raycast manager for SkyBlockM custom blocks.
 * <p>
 * Reads model element geometry directly from the active resource pack JSONs (following parent chains),
 * transforms each element by the {@link Display.ItemDisplay}'s rotation/affine transform, and caches
 * combined per-block {@link VoxelShape}s. Works identically whether {@code itemDisplayBaking} is enabled
 * or disabled (never relying on suppressed entity ticks).
 */
public final class CustomBlockHitboxManager {

    public static final class RaycastEntityHit {
        public final TrackedCustomBlock tracked;
        public final Display.ItemDisplay display;
        public final double distanceSqr;
        public final double volume;
        public final Vec3 hitLocation;

        RaycastEntityHit(TrackedCustomBlock tracked, Display.ItemDisplay display, double distanceSqr, double volume, Vec3 hitLocation) {
            this.tracked = tracked;
            this.display = display;
            this.distanceSqr = distanceSqr;
            this.volume = volume;
            this.hitLocation = hitLocation;
        }
    }

    private static final class PreviewHitboxEntry {
        final String modelId;
        final float yaw;
        final long expiresAtMs;
        final int overrideEntityId; // < 0 for newly placed preview block; >= 0 when overriding an existing entity's model

        PreviewHitboxEntry(String modelId, float yaw, long expiresAtMs, int overrideEntityId) {
            this.modelId = modelId;
            this.yaw = yaw;
            this.expiresAtMs = expiresAtMs;
            this.overrideEntityId = overrideEntityId;
        }
    }

    private static final int MAX_SHAPE_CACHE_SIZE = 32768;
    private static final int MAX_MODEL_CACHE_SIZE = 8192;
    private static final double MIN_BOX_EXTENT = 1.0e-4;
    private static final List<AABB> FULL_CUBE_LOCAL = Collections.singletonList(
            new AABB(-0.5, -0.5, -0.5, 0.5, 0.5, 0.5)
    );
    private static final AABB UNIT_BLOCK_LOCAL = new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0);
    private static final VoxelShape NO_SHAPE_SENTINEL = Shapes.empty();

    private static final ConcurrentHashMap<String, List<AABB>> MODEL_BOXES_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Matrix4f> MODEL_DISPLAY_TRANSFORM_CACHE = new ConcurrentHashMap<>();
    private static final Matrix4f IDENTITY_SENTINEL = new Matrix4f();
    private static final ConcurrentHashMap<BlockPos, VoxelShape> SHAPE_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<BlockPos, PreviewHitboxEntry> PREVIEW_HITBOXES = new ConcurrentHashMap<>();

    private static volatile boolean initialized = false;

    private CustomBlockHitboxManager() {
    }

    public static void init() {
        if (initialized) return;
        initialized = true;
        CustomBlockWorldTracker.addListener(new CustomBlockWorldTracker.Listener() {
            @Override
            public void onBlockAdded(BlockPos pos, TrackedCustomBlock block) {
                if (block != null && block.getKind() != CustomBlockKind.OVERLAY) {
                    clearPreviewHitbox(pos);
                }
                invalidatePos(pos);
            }

            @Override
            public void onBlockChanged(BlockPos pos, TrackedCustomBlock oldBlock, TrackedCustomBlock newBlock) {
                if (newBlock != null && newBlock.getKind() != CustomBlockKind.OVERLAY) {
                    clearPreviewHitbox(pos);
                }
                invalidatePos(pos);
            }

            @Override
            public void onBlockRemoved(BlockPos pos, TrackedCustomBlock block) {
                invalidatePos(pos);
            }

            @Override
            public void onCleared() {
                SHAPE_CACHE.clear();
                PREVIEW_HITBOXES.clear();
            }
        });
    }

    public static void onResourceReload() {
        MODEL_BOXES_CACHE.clear();
        MODEL_DISPLAY_TRANSFORM_CACHE.clear();
        SHAPE_CACHE.clear();
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            if (client.isSameThread()) {
                syncAllLoadedEntityBoundingBoxes(client);
            } else {
                client.execute(() -> syncAllLoadedEntityBoundingBoxes(client));
            }
        }
    }

    public static void onConfigChanged() {
        SHAPE_CACHE.clear();
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            if (client.isSameThread()) {
                syncAllLoadedEntityBoundingBoxes(client);
            } else {
                client.execute(() -> syncAllLoadedEntityBoundingBoxes(client));
            }
        }
    }

    public static void clear() {
        SHAPE_CACHE.clear();
        PREVIEW_HITBOXES.clear();
    }

    public static void invalidatePos(BlockPos pos) {
        if (pos != null) {
            SHAPE_CACHE.remove(pos.immutable());
        }
    }

    /**
     * Registers a temporary client-side preview hitbox at {@code pos} for a newly placed custom barrier block,
     * eliminating the 1x1x1 barrier outline flash while waiting for the server's ItemDisplay entity.
     */
    public static void registerPreviewHitbox(BlockPos pos, String modelId, float yaw, long ttlMs) {
        if (pos == null || modelId == null || modelId.isEmpty()) return;
        BlockPos key = pos.immutable();
        PREVIEW_HITBOXES.put(key, new PreviewHitboxEntry(modelId, yaw, System.currentTimeMillis() + ttlMs, -1));
        SHAPE_CACHE.remove(key);
    }

    /**
     * Registers a temporary hitbox override for a specific existing neighbor entity (e.g. a real conduit
     * gaining a connection arm toward a newly placed matching conduit).
     */
    public static void registerNeighborOverrideHitbox(BlockPos pos, int entityId, String modelId, float yaw, long ttlMs) {
        if (pos == null || entityId < 0 || modelId == null || modelId.isEmpty()) return;
        BlockPos key = pos.immutable();
        PREVIEW_HITBOXES.put(key, new PreviewHitboxEntry(modelId, yaw, System.currentTimeMillis() + ttlMs, entityId));
        SHAPE_CACHE.remove(key);
    }

    public static void clearPreviewHitbox(BlockPos pos) {
        if (pos == null) return;
        BlockPos key = pos.immutable();
        if (PREVIEW_HITBOXES.remove(key) != null) {
            SHAPE_CACHE.remove(key);
        }
    }

    public static void extendPreviewHitbox(BlockPos pos, long ttlMs) {
        if (pos == null) return;
        BlockPos key = pos.immutable();
        PREVIEW_HITBOXES.computeIfPresent(key, (k, existing) ->
                new PreviewHitboxEntry(existing.modelId, existing.yaw, System.currentTimeMillis() + ttlMs, existing.overrideEntityId));
    }

    public static boolean isCustomHitboxEnabled() {
        return CONFIG != null && CONFIG.itemDisplayHitbox != null && CONFIG.itemDisplayHitbox.enabled;
    }

    public static boolean isCustomCollisionEnabled() {
        return isCustomHitboxEnabled() && CONFIG.itemDisplayHitbox.customCollision;
    }

    public static boolean isEntityAabbMode() {
        return isCustomHitboxEnabled()
                && CONFIG.itemDisplayHitbox.hitboxType == ItemDisplayHitboxConfig.HitboxType.ENTITY_AABB;
    }

    public static boolean isVoxelShapeMode() {
        return isCustomHitboxEnabled()
                && CONFIG.itemDisplayHitbox.hitboxType != ItemDisplayHitboxConfig.HitboxType.ENTITY_AABB;
    }

    /**
     * Returns the cached combined {@link VoxelShape} for a custom block at {@code pos}, or {@code null}
     * if no non-overlay {@link Display.ItemDisplay} is present at {@code pos} (meaning vanilla barrier shape applies).
     * <p>
     * Includes interactive pipe connection preview indicators ({@code pipes:preview} and stained-glass
     * {@link Display.BlockDisplay} indicators) so wrench clicks on unconnected pipe sides work reliably
     * even when another pipe sits behind the indicator.
     */
    public static VoxelShape getOutlineShape(ClientLevel level, BlockPos pos) {
        if (level == null || pos == null) return null;
        BlockPos key = pos.immutable();
        VoxelShape baseShape = SHAPE_CACHE.get(key);
        if (baseShape == null) {
            boolean[] cacheable = new boolean[]{true};
            baseShape = computeBlockVoxelShape(level, key, cacheable, true);
            if (baseShape != null && !baseShape.isEmpty() && cacheable[0]) {
                if (SHAPE_CACHE.size() >= MAX_SHAPE_CACHE_SIZE) {
                    SHAPE_CACHE.clear();
                }
                SHAPE_CACHE.put(key, baseShape);
            }
        }
        if (baseShape == null || baseShape.isEmpty()) {
            return baseShape;
        }
        // If this block is a pipe, also merge any live dynamic stained-glass BlockDisplay/ItemDisplay
        // connection indicators (uncached so they disappear immediately when the server removes them).
        if (isPipeBlockAt(key)) {
            VoxelShape extra = computeLivePipeIndicatorShape(level, key);
            if (extra != null && !extra.isEmpty()) {
                return Shapes.or(baseShape, extra);
            }
        }
        return baseShape;
    }

    /**
     * Returns the collision {@link VoxelShape} for a custom block at {@code pos}, excluding temporary
     * pipe wrench connection previews so player movement never snags on preview indicators.
     */
    public static VoxelShape getCollisionShape(ClientLevel level, BlockPos pos) {
        if (level == null || pos == null) return null;
        BlockPos key = pos.immutable();
        if (!hasTrackedPipePreviewAt(key)) {
            VoxelShape cached = SHAPE_CACHE.get(key);
            if (cached != null) {
                return cached;
            }
        }
        boolean[] cacheable = new boolean[]{true};
        return computeBlockVoxelShape(level, key, cacheable, false);
    }

    /**
     * Returns {@code true} if {@code pos} hosts at least one non-overlay {@link Display.ItemDisplay}
     * (used in {@code ENTITY_AABB} mode so the barrier outline yields to the entity's AABB).
     */
    public static boolean hasCustomDisplayAt(ClientLevel level, BlockPos pos) {
        if (level == null || pos == null) return false;
        List<TrackedCustomBlock> tracked = CustomBlockWorldTracker.getBlocksAt(pos);
        for (TrackedCustomBlock b : tracked) {
            if (b.getSource() == TrackedCustomBlock.Source.ITEM_DISPLAY && b.getKind() != CustomBlockKind.OVERLAY) {
                return true;
            }
        }
        if (ItemDisplayBakingManager.getStaticDisplaysAt(pos) != null) {
            return true;
        }
        List<Display.ItemDisplay> live = findLiveDisplaysAt(level, pos);
        for (Display.ItemDisplay d : live) {
            if (!isOverlayDisplay(d)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns {@code true} if the given {@link Display.ItemDisplay} represents a non-interactive overlay
     * (break cracks, placement preview, temperature/boiler overlays).
     */
    public static boolean isOverlayDisplay(Display.ItemDisplay display) {
        if (display == null) return true;
        if (ModUtils.hasEntityId(display)) {
            TrackedCustomBlock tracked = CustomBlockWorldTracker.getBlockByEntityId(display.getId());
            if (tracked != null) {
                return tracked.getKind() == CustomBlockKind.OVERLAY;
            }
        }
        ItemStack stack = CustomBlockWorldTracker.extractSyncedItemStack(display);
        CustomBlockState state = ResourcePackBlockIndex.resolveItemStack(stack);
        return state != null && state.getKind() == CustomBlockKind.OVERLAY;
    }

    /**
     * Synchronizes a {@link Display.ItemDisplay}'s entity bounding box for {@code ENTITY_AABB} mode.
     * Safe to call on baked/tick-suppressed entities as well as live ticking entities.
     */
    public static void syncEntityBoundingBox(Display.ItemDisplay display) {
        if (display == null || display.isRemoved() || !isEntityAabbMode()) {
            return;
        }
        if (isOverlayDisplay(display)) {
            return;
        }
        TrackedCustomBlock tracked = ModUtils.hasEntityId(display)
                ? CustomBlockWorldTracker.getBlockByEntityId(display.getId())
                : null;
        AABB union = computeEntityUnionBox(display, tracked);
        if (union != null && union.getSize() > 1.0e-3) {
            display.setBoundingBox(union);
        }
    }

    /**
     * Synchronizes entity bounding boxes across all loaded {@link Display.ItemDisplay} entities when
     * {@code ENTITY_AABB} mode is enabled (or after config change / resource reload).
     */
    public static void syncAllLoadedEntityBoundingBoxes(Minecraft client) {
        if (client == null || client.level == null || !isEntityAabbMode()) {
            return;
        }
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof Display.ItemDisplay display && !display.isRemoved()) {
                syncEntityBoundingBox(display);
            }
        }
    }

    /**
     * Computes the actual hit {@link Direction} face on {@code box} closest to {@code hitLoc}
     * (for {@code ENTITY_AABB} mode redirects instead of hardcoding {@link Direction#UP}).
     */
    public static Direction computeHitDirection(AABB box, Vec3 hitLoc) {
        if (box == null || hitLoc == null) {
            return Direction.UP;
        }
        double dWest = Math.abs(hitLoc.x - box.minX);
        double dEast = Math.abs(box.maxX - hitLoc.x);
        double dDown = Math.abs(hitLoc.y - box.minY);
        double dUp = Math.abs(box.maxY - hitLoc.y);
        double dNorth = Math.abs(hitLoc.z - box.minZ);
        double dSouth = Math.abs(box.maxZ - hitLoc.z);

        Direction best = Direction.UP;
        double minDist = dUp;
        if (dDown < minDist) { minDist = dDown; best = Direction.DOWN; }
        if (dNorth < minDist) { minDist = dNorth; best = Direction.NORTH; }
        if (dSouth < minDist) { minDist = dSouth; best = Direction.SOUTH; }
        if (dWest < minDist) { minDist = dWest; best = Direction.WEST; }
        if (dEast < minDist) { best = Direction.EAST; }
        return best;
    }

    /**
     * Raycasts from {@code eyePos} along {@code lookVec} up to {@code reach} against every non-overlay
     * custom block display at {@code pos}, returning intersected entries sorted by closest ray distance first.
     * <p>
     * Used by pick-block (SKM) and F3 overlay so aiming at a servo/filter/bus/terminal on a pipe or cable
     * selects the attachment rather than the host pipe/cable.
     */
    public static List<RaycastEntityHit> raycastEntitiesAt(
            Level level,
            BlockPos pos,
            Vec3 eyePos,
            Vec3 lookVec,
            double reach
    ) {
        if (level == null || pos == null || eyePos == null || lookVec == null) {
            return Collections.emptyList();
        }
        Vec3 endPos = eyePos.add(lookVec.scale(reach));
        List<RaycastEntityHit> hits = new ArrayList<>();
        Set<Integer> testedEntityIds = new HashSet<>();

        List<TrackedCustomBlock> trackedList = CustomBlockWorldTracker.getBlocksAt(pos);
        for (TrackedCustomBlock tracked : trackedList) {
            if (tracked.getKind() == CustomBlockKind.OVERLAY) continue;
            if (tracked.getSource() != TrackedCustomBlock.Source.ITEM_DISPLAY) continue;
            int eid = tracked.getEntityId();
            testedEntityIds.add(eid);

            Display.ItemDisplay liveDisplay = null;
            Entity ent = level.getEntity(eid);
            if (ent instanceof Display.ItemDisplay d && !d.isRemoved()) {
                liveDisplay = d;
            }
            if (isOversizedMultiblockDisplay(liveDisplay, tracked.getState())) {
                continue;
            }
            List<AABB> boxes = getEntityWorldBoxes(liveDisplay, tracked);
            RaycastEntityHit hit = intersectBoxes(tracked, liveDisplay, boxes, eyePos, endPos);
            if (hit != null) {
                hits.add(hit);
            }
        }

        // Also check any untracked live ItemDisplays at pos
        for (Display.ItemDisplay d : findLiveDisplaysAt(level, pos)) {
            if (ModUtils.hasEntityId(d) && testedEntityIds.contains(d.getId())) continue;
            if (isOverlayDisplay(d)) continue;
            List<AABB> boxes = getEntityWorldBoxes(d, null);
            RaycastEntityHit hit = intersectBoxes(null, d, boxes, eyePos, endPos);
            if (hit != null) {
                hits.add(hit);
            }
        }

        if (hits.size() > 1) {
            hits.sort(Comparator
                    .comparingDouble((RaycastEntityHit h) -> h.distanceSqr)
                    .thenComparingDouble(h -> h.volume));
        }
        return hits;
    }

    /**
     * Public helper for tests and callers to retrieve centered model-space element boxes ({@code [-0.5..+0.5]})
     * directly from a {@link ResourceManager} for a given model ID.
     */
    public static List<AABB> loadModelElementBoxes(ResourceManager manager, String rawModelId) {
        String normalized = BlockModelClassifier.normalizeModelId(rawModelId);
        if (normalized == null || normalized.startsWith("minecraft:")) {
            return Collections.emptyList();
        }
        return computeModelBoxes(manager, normalized);
    }

    // ==================== Internal Geometry Computation ====================

    private static boolean isInteractivePipePreview(TrackedCustomBlock tracked) {
        return tracked != null && isInteractivePipePreview(tracked.getState());
    }

    private static boolean isInteractivePipePreview(CustomBlockState state) {
        if (state == null) return false;
        if ("pipes:preview".equals(state.getBlockId())) {
            return true;
        }
        String modelId = state.getModelId();
        return modelId != null && modelId.startsWith("pipes:block/preview/");
    }

    private static boolean isPipeBlockAt(BlockPos pos) {
        List<TrackedCustomBlock> trackedList = CustomBlockWorldTracker.getBlocksAt(pos);
        for (TrackedCustomBlock b : trackedList) {
            if (b.getKind() == CustomBlockKind.CONDUIT && "pipes".equals(b.getState().getNamespace())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasTrackedPipePreviewAt(BlockPos pos) {
        List<TrackedCustomBlock> trackedList = CustomBlockWorldTracker.getBlocksAt(pos);
        for (TrackedCustomBlock b : trackedList) {
            if (isInteractivePipePreview(b)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Collects live {@link Display.BlockDisplay} or vanilla stained-glass {@link Display.ItemDisplay}
     * pipe connection indicators whose transformed center lies inside {@code pos}.
     */
    private static VoxelShape computeLivePipeIndicatorShape(ClientLevel level, BlockPos pos) {
        List<Display> displays;
        try {
            displays = level.getEntitiesOfClass(
                    Display.class,
                    new AABB(pos).inflate(0.35),
                    e -> e != null && !e.isRemoved()
            );
        } catch (Throwable ignored) {
            return null;
        }
        if (displays.isEmpty()) {
            return null;
        }

        int bx = pos.getX();
        int by = pos.getY();
        int bz = pos.getZ();
        List<AABB> localBoxes = new ArrayList<>();

        for (Display display : displays) {
            if (display instanceof Display.BlockDisplay blockDisplay) {
                var brs = blockDisplay.blockRenderState();
                if (brs != null && !isStainedGlassBlock(brs.blockState())) {
                    continue;
                }
                Matrix4f m = buildBlockDisplayMatrix(blockDisplay, blockDisplay.getYRot(), blockDisplay.getXRot());
                AABB wb = transformBox(UNIT_BLOCK_LOCAL, m, blockDisplay.getX(), blockDisplay.getY(), blockDisplay.getZ());
                if (wb != null && isBoxCenterInsideBlock(wb, bx, by, bz)) {
                    collectClampedLocalBoxes(pos, Collections.singletonList(wb), localBoxes);
                }
            } else if (display instanceof Display.ItemDisplay itemDisplay) {
                ItemStack stack = CustomBlockWorldTracker.extractSyncedItemStack(itemDisplay);
                if (stack.isEmpty()) {
                    continue;
                }
                if (isStainedGlassItem(stack)) {
                    Matrix4f m = buildDisplayMatrix(itemDisplay, itemDisplay.getYRot(), itemDisplay.getXRot());
                    AABB wb = transformBox(FULL_CUBE_LOCAL.get(0), m, itemDisplay.getX(), itemDisplay.getY(), itemDisplay.getZ());
                    if (wb != null && isBoxCenterInsideBlock(wb, bx, by, bz)) {
                        collectClampedLocalBoxes(pos, Collections.singletonList(wb), localBoxes);
                    }
                } else {
                    CustomBlockState st = ResourcePackBlockIndex.resolveItemStack(stack);
                    if (isInteractivePipePreview(st)) {
                        CustomBlockWorldTracker.onEntityUpdated(itemDisplay);
                        collectClampedLocalBoxes(pos, getEntityWorldBoxes(itemDisplay, null), localBoxes);
                    }
                }
            }
        }

        if (localBoxes.isEmpty()) {
            return null;
        }
        VoxelShape combined = Shapes.empty();
        for (AABB b : localBoxes) {
            combined = Shapes.or(combined, Shapes.box(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ));
        }
        return combined.isEmpty() ? null : combined;
    }

    private static boolean isBoxCenterInsideBlock(AABB box, int bx, int by, int bz) {
        double cx = (box.minX + box.maxX) * 0.5;
        double cy = (box.minY + box.maxY) * 0.5;
        double cz = (box.minZ + box.maxZ) * 0.5;
        return cx >= bx && cx < bx + 1.0 && cy >= by && cy < by + 1.0 && cz >= bz && cz < bz + 1.0;
    }

    private static boolean isStainedGlassBlock(net.minecraft.world.level.block.state.BlockState state) {
        if (state == null) return false;
        String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return path.endsWith("_stained_glass") || path.endsWith("_stained_glass_pane") || "glass".equals(path);
    }

    private static boolean isStainedGlassItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return path.endsWith("_stained_glass") || path.endsWith("_stained_glass_pane") || "glass".equals(path);
    }

    private static Matrix4f buildBlockDisplayMatrix(Display.BlockDisplay display, float yaw, float pitch) {
        Matrix4f m = new Matrix4f();
        Quaternionf rot = new Quaternionf().rotationYXZ(
                (float) Math.toRadians(-yaw),
                (float) Math.toRadians(pitch),
                0.0f
        );
        m.rotate(rot);
        if (display != null) {
            try {
                var renderState = display.renderState();
                if (renderState != null) {
                    org.joml.Matrix4fc affineMat = renderState.transformation().get(1.0f).getMatrix();
                    if (affineMat != null) {
                        m.mul(affineMat);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return m;
    }

    private static VoxelShape computeBlockVoxelShape(ClientLevel level, BlockPos pos, boolean[] cacheable, boolean includePipePreview) {
        List<AABB> clampedLocalBoxes = new ArrayList<>();
        Set<Integer> seenEntityIds = new HashSet<>();

        PreviewHitboxEntry preview = PREVIEW_HITBOXES.get(pos);
        if (preview != null && System.currentTimeMillis() >= preview.expiresAtMs) {
            PREVIEW_HITBOXES.remove(pos, preview);
            preview = null;
        }
        if (preview != null) {
            // Do not permanently cache temporary preview shapes
            cacheable[0] = false;
        }

        List<TrackedCustomBlock> trackedList = CustomBlockWorldTracker.getBlocksAt(pos);
        for (TrackedCustomBlock tracked : trackedList) {
            if (tracked.getKind() == CustomBlockKind.OVERLAY) {
                if (!includePipePreview || !isInteractivePipePreview(tracked)) {
                    continue;
                }
            }
            if (tracked.getSource() != TrackedCustomBlock.Source.ITEM_DISPLAY) continue;
            int eid = tracked.getEntityId();
            seenEntityIds.add(eid);

            if (preview != null && preview.overrideEntityId == eid) {
                collectClampedLocalBoxes(pos, getPreviewModelWorldBoxes(pos, preview.modelId, preview.yaw), clampedLocalBoxes);
                continue;
            }

            Display.ItemDisplay liveDisplay = null;
            Entity ent = level.getEntity(eid);
            if (ent instanceof Display.ItemDisplay d && !d.isRemoved()) {
                liveDisplay = d;
                if (d.renderState() == null) {
                    cacheable[0] = false;
                }
            }
            // Keep clean 1x1x1 outlines for assembled multi-block controllers/shells instead of clamping huge meshes
            if (isOversizedMultiblockDisplay(liveDisplay, tracked.getState())) {
                continue;
            }
            collectClampedLocalBoxes(pos, getEntityWorldBoxes(liveDisplay, tracked), clampedLocalBoxes);
        }

        // Fallback for untracked ItemDisplays at pos (e.g. arrived during async reload or non-block item models)
        if (seenEntityIds.isEmpty()) {
            for (Display.ItemDisplay d : findLiveDisplaysAt(level, pos)) {
                CustomBlockWorldTracker.onEntityUpdated(d);
                if (isOverlayDisplay(d)) {
                    ItemStack stack = CustomBlockWorldTracker.extractSyncedItemStack(d);
                    if (!includePipePreview || !isInteractivePipePreview(ResourcePackBlockIndex.resolveItemStack(stack))) {
                        continue;
                    }
                }
                if (d.renderState() == null) {
                    cacheable[0] = false;
                }
                collectClampedLocalBoxes(pos, getEntityWorldBoxes(d, null), clampedLocalBoxes);
            }
        }

        // If no server display exists yet at pos, use the client-side placement preview hitbox (0-frame, no 1x1x1 flash)
        if (clampedLocalBoxes.isEmpty() && preview != null && preview.overrideEntityId < 0) {
            collectClampedLocalBoxes(pos, getPreviewModelWorldBoxes(pos, preview.modelId, preview.yaw), clampedLocalBoxes);
        }

        if (clampedLocalBoxes.isEmpty()) {
            return null;
        }

        VoxelShape combined = Shapes.empty();
        for (AABB b : clampedLocalBoxes) {
            combined = Shapes.or(combined, Shapes.box(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ));
        }
        return combined.isEmpty() ? null : combined;
    }

    private static List<AABB> getPreviewModelWorldBoxes(BlockPos pos, String modelId, float yaw) {
        List<AABB> modelBoxes = getCachedModelBoxes(modelId);
        if (modelBoxes.isEmpty()) {
            return Collections.emptyList();
        }
        Matrix4f matrix = buildDisplayMatrix(null, yaw, 0.0f);
        double ex = pos.getX() + 0.5;
        double ey = pos.getY() + 0.5;
        double ez = pos.getZ() + 0.5;
        List<AABB> out = new ArrayList<>(modelBoxes.size());
        for (AABB local : modelBoxes) {
            AABB wb = transformBox(local, matrix, ex, ey, ez);
            if (wb != null) {
                out.add(wb);
            }
        }
        return out;
    }

    private static void collectClampedLocalBoxes(BlockPos pos, List<AABB> worldBoxes, List<AABB> outLocal) {
        if (worldBoxes == null || worldBoxes.isEmpty()) return;
        int bx = pos.getX();
        int by = pos.getY();
        int bz = pos.getZ();

        for (AABB wb : worldBoxes) {
            double minX = clamp01(wb.minX - bx);
            double minY = clamp01(wb.minY - by);
            double minZ = clamp01(wb.minZ - bz);
            double maxX = clamp01(wb.maxX - bx);
            double maxY = clamp01(wb.maxY - by);
            double maxZ = clamp01(wb.maxZ - bz);

            if (maxX - minX >= MIN_BOX_EXTENT
                    && maxY - minY >= MIN_BOX_EXTENT
                    && maxZ - minZ >= MIN_BOX_EXTENT) {
                AABB candidate = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
                if (!containsApproxBox(outLocal, candidate)) {
                    outLocal.add(candidate);
                }
            }
        }
    }

    private static RaycastEntityHit intersectBoxes(
            TrackedCustomBlock tracked,
            Display.ItemDisplay display,
            List<AABB> boxes,
            Vec3 eyePos,
            Vec3 endPos
    ) {
        if (boxes == null || boxes.isEmpty()) return null;
        double bestDistSqr = Double.MAX_VALUE;
        double bestVolume = Double.MAX_VALUE;
        Vec3 bestHit = null;

        for (AABB box : boxes) {
            // Slightly inflate thin planes by 1e-4 so grazing rays don't miss due to float rounding
            AABB testBox = box.inflate(1.0e-4);
            double distSqr;
            Vec3 hitLoc;
            if (testBox.contains(eyePos)) {
                distSqr = 0.0;
                hitLoc = eyePos;
            } else {
                Optional<Vec3> clip = testBox.clip(eyePos, endPos);
                if (clip.isEmpty()) continue;
                hitLoc = clip.get();
                distSqr = eyePos.distanceToSqr(hitLoc);
            }
            double vol = Math.max(0.0, (box.maxX - box.minX) * (box.maxY - box.minY) * (box.maxZ - box.minZ));
            if (distSqr < bestDistSqr - 1.0e-6 || (Math.abs(distSqr - bestDistSqr) <= 1.0e-6 && vol < bestVolume)) {
                bestDistSqr = distSqr;
                bestVolume = vol;
                bestHit = hitLoc;
            }
        }

        if (bestHit == null) return null;
        return new RaycastEntityHit(tracked, display, bestDistSqr, bestVolume, bestHit);
    }

    private static AABB computeEntityUnionBox(Display.ItemDisplay display, TrackedCustomBlock tracked) {
        List<AABB> boxes = getEntityWorldBoxes(display, tracked);
        if (boxes.isEmpty()) return null;
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (AABB b : boxes) {
            if (b.minX < minX) minX = b.minX;
            if (b.minY < minY) minY = b.minY;
            if (b.minZ < minZ) minZ = b.minZ;
            if (b.maxX > maxX) maxX = b.maxX;
            if (b.maxY > maxY) maxY = b.maxY;
            if (b.maxZ > maxZ) maxZ = b.maxZ;
        }
        return minX < maxX && minY < maxY && minZ < maxZ
                ? new AABB(minX, minY, minZ, maxX, maxY, maxZ)
                : null;
    }

    private static List<AABB> getEntityWorldBoxes(Display.ItemDisplay display, TrackedCustomBlock tracked) {
        String modelId = null;
        if (tracked != null) {
            modelId = tracked.getState().getModelId();
        } else if (display != null) {
            ItemStack stack = CustomBlockWorldTracker.extractSyncedItemStack(display);
            modelId = ResourcePackBlockIndex.resolveItemModelId(stack);
        }

        List<AABB> modelBoxes = modelId != null ? getCachedModelBoxes(modelId) : Collections.emptyList();
        if (!modelBoxes.isEmpty()) {
            double ex = display != null ? display.getX() : tracked.getX();
            double ey = display != null ? display.getY() : tracked.getY();
            double ez = display != null ? display.getZ() : tracked.getZ();
            float yaw = display != null ? display.getYRot() : tracked.getYaw();
            float pitch = display != null ? display.getXRot() : tracked.getPitch();

            Matrix4f matrix = buildDisplayMatrix(display, yaw, pitch);
            List<AABB> out = new ArrayList<>(modelBoxes.size());
            for (AABB local : modelBoxes) {
                AABB worldBox = transformBox(local, matrix, ex, ey, ez);
                if (worldBox != null) {
                    out.add(worldBox);
                }
            }
            if (!out.isEmpty()) {
                return out;
            }
        }

        // Fallback to Minecraft's baked model AABB when JSON elements were unavailable
        if (display != null) {
            AABB fallback = HitboxUtils.calculateDisplayBox(display);
            if (fallback != null && fallback.getSize() > 1.0e-3) {
                return Collections.singletonList(fallback);
            }
        }
        return Collections.emptyList();
    }

    public static Transformation identityTransform() {
        //? if >=26.1 {
        /*return Transformation.IDENTITY;
        *///?} else {
        return Transformation.identity();
        //?}
    }

    public static Vector3fc getTransformScale(Transformation t) {
        if (t == null) return null;
        //? if >=26.1 {
        /*return t.scale();
        *///?} else {
        return t.getScale();
        //?}
    }

    public static Vector3fc getTransformTranslation(Transformation t) {
        if (t == null) return null;
        //? if >=26.1 {
        /*return t.translation();
        *///?} else {
        return t.getTranslation();
        //?}
    }

    public static org.joml.Quaternionfc getTransformLeftRotation(Transformation t) {
        if (t == null) return null;
        //? if >=26.1 {
        /*return t.leftRotation();
        *///?} else {
        return t.getLeftRotation();
        //?}
    }

    /**
     * Extracts the synced {@link Transformation} of a {@link Display} entity even before its first tick
     * or inside unticked preview worlds (such as Litematica's {@code WorldSchematic}).
     */
    public static Transformation getSyncedTransformation(Display display) {
        if (display == null) {
            return identityTransform();
        }
        if (display instanceof IBakedDisplay baked) {
            Transformation t = baked.skyblockm$getSyncedTransformation();
            if (t != null) {
                return t;
            }
        }
        try {
            var rs = display.renderState();
            if (rs != null) {
                Transformation t = rs.transformation().get(1.0f);
                if (t != null) {
                    return t;
                }
            }
        } catch (Throwable ignored) {
        }
        return identityTransform();
    }

    /**
     * Returns {@code true} if {@code display} / {@code state} represents an assembled multi-block
     * entity whose visual model spans multiple world blocks (e.g. {@code mainframe/completed},
     * {@code scrubber/full_top}, {@code blast_furnace/coil/kanthal/big_full}, {@code vacuum_freezer/completed}).
     */
    public static boolean isOversizedMultiblockDisplay(Display.ItemDisplay display, CustomBlockState state) {
        if (state == null || state.getKind() == CustomBlockKind.OVERLAY) {
            return false;
        }
        if (BlockModelClassifier.isWholeMultiblockCompleted(state)
                || BlockModelClassifier.isHomogeneousMultiblockShell(state)) {
            return true;
        }
        if (display != null && (state.getKind() == CustomBlockKind.MULTIBLOCK_CONTROLLER
                || state.getKind() == CustomBlockKind.MULTIBLOCK_PART)) {
            Transformation t = getSyncedTransformation(display);
            Vector3fc sc = getTransformScale(t);
            if (sc != null && (Math.abs(sc.x()) >= 1.35f || Math.abs(sc.y()) >= 1.35f || Math.abs(sc.z()) >= 1.35f)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Computes the exact world-space union {@link AABB} of a {@link Display.ItemDisplay} entity,
     * applying entity rotation, synced {@link Transformation}, and optional model JSON display transform
     * ({@code head}/{@code fixed}). Works in both live client worlds and unticked Litematica schematic worlds.
     */
    public static AABB computeEntityWorldUnionBox(Display.ItemDisplay display, String modelId) {
        if (display == null) return null;
        String effectiveModelId = modelId;
        if (effectiveModelId == null) {
            ItemStack stack = CustomBlockWorldTracker.extractSyncedItemStack(display);
            effectiveModelId = ResourcePackBlockIndex.resolveItemModelId(stack);
        }
        if (effectiveModelId == null) return null;

        Transformation affine = getSyncedTransformation(display);
        ItemDisplayContext ctx = ItemDisplayContext.NONE;
        try {
            var irs = display.itemRenderState();
            if (irs != null && irs.itemTransform() != null) {
                ctx = irs.itemTransform();
            }
        } catch (Throwable ignored) {
        }
        return computeModelWorldUnionBox(
                effectiveModelId,
                display.getX(),
                display.getY(),
                display.getZ(),
                display.getYRot(),
                display.getXRot(),
                affine,
                ctx
        );
    }

    /**
     * Computes the exact world-space union {@link AABB} for a resource pack block model placed with
     * an explicit world position, rotation, affine {@link Transformation}, and {@link ItemDisplayContext}.
     */
    public static AABB computeModelWorldUnionBox(
            String rawModelId,
            double ex,
            double ey,
            double ez,
            float yaw,
            float pitch,
            Transformation affine,
            ItemDisplayContext displayContext
    ) {
        if (rawModelId == null) return null;
        List<AABB> modelBoxes = getCachedModelBoxes(rawModelId);
        if (modelBoxes.isEmpty()) {
            modelBoxes = FULL_CUBE_LOCAL;
        }
        Matrix4f matrix = buildDisplayMatrixFromTransform(rawModelId, yaw, pitch, affine, displayContext);
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (AABB local : modelBoxes) {
            AABB wb = transformBox(local, matrix, ex, ey, ez);
            if (wb == null) continue;
            if (wb.minX < minX) minX = wb.minX;
            if (wb.minY < minY) minY = wb.minY;
            if (wb.minZ < minZ) minZ = wb.minZ;
            if (wb.maxX > maxX) maxX = wb.maxX;
            if (wb.maxY > maxY) maxY = wb.maxY;
            if (wb.maxZ > maxZ) maxZ = wb.maxZ;
        }
        return minX < maxX && minY < maxY && minZ < maxZ
                ? new AABB(minX, minY, minZ, maxX, maxY, maxZ)
                : null;
    }

    /**
     * Returns all integer block coordinates overlapped by {@code worldBox} by at least {@code 0.25}
     * on every axis (preventing {@code 1.01}-scaled single blocks from spilling into neighbors).
     */
    public static List<BlockPos> collectCoveredBlocks(AABB worldBox, int maxBlocks) {
        if (worldBox == null || maxBlocks <= 0) {
            return Collections.emptyList();
        }
        double minOverlap = 0.25;
        int minBx = (int) Math.floor(worldBox.minX + minOverlap);
        int minBy = (int) Math.floor(worldBox.minY + minOverlap);
        int minBz = (int) Math.floor(worldBox.minZ + minOverlap);
        int maxBx = (int) Math.floor(worldBox.maxX - minOverlap);
        int maxBy = (int) Math.floor(worldBox.maxY - minOverlap);
        int maxBz = (int) Math.floor(worldBox.maxZ - minOverlap);

        if (maxBx < minBx || maxBy < minBy || maxBz < minBz) {
            return Collections.emptyList();
        }
        long count = (long) (maxBx - minBx + 1) * (maxBy - minBy + 1) * (maxBz - minBz + 1);
        if (count <= 0 || count > maxBlocks) {
            return Collections.emptyList();
        }

        List<BlockPos> out = new ArrayList<>((int) count);
        for (int bx = minBx; bx <= maxBx; bx++) {
            for (int by = minBy; by <= maxBy; by++) {
                for (int bz = minBz; bz <= maxBz; bz++) {
                    out.add(new BlockPos(bx, by, bz));
                }
            }
        }
        return out;
    }

    private static Matrix4f buildDisplayMatrix(Display.ItemDisplay display, float yaw, float pitch) {
        Transformation affine = display != null ? getSyncedTransformation(display) : identityTransform();
        return buildDisplayMatrixFromTransform(null, yaw, pitch, affine, ItemDisplayContext.NONE);
    }

    private static Matrix4f buildDisplayMatrixFromTransform(
            String rawModelId,
            float yaw,
            float pitch,
            Transformation affine,
            ItemDisplayContext displayContext
    ) {
        Matrix4f m = new Matrix4f();
        Quaternionf billboardRot = new Quaternionf().rotationYXZ(
                (float) Math.toRadians(-yaw),
                (float) Math.toRadians(pitch),
                0.0f
        );
        m.rotate(billboardRot);

        if (affine != null) {
            org.joml.Matrix4fc affineMat = affine.getMatrix();
            if (affineMat != null) {
                m.mul(affineMat);
            }
        }

        m.rotate(Axis.YP.rotation((float) Math.PI));

        if (rawModelId != null && (displayContext == ItemDisplayContext.HEAD || displayContext == ItemDisplayContext.FIXED)) {
            String key = displayContext == ItemDisplayContext.HEAD ? "head" : "fixed";
            Matrix4f dispMat = getCachedModelDisplayTransform(rawModelId, key);
            if (dispMat != null && dispMat != IDENTITY_SENTINEL) {
                m.mul(dispMat);
            }
        }
        return m;
    }

    private static Matrix4f getCachedModelDisplayTransform(String rawModelId, String displayKey) {
        String normalized = BlockModelClassifier.normalizeModelId(rawModelId);
        if (normalized == null || normalized.startsWith("minecraft:")) {
            return IDENTITY_SENTINEL;
        }
        String cacheKey = normalized + "|" + displayKey;
        Matrix4f cached = MODEL_DISPLAY_TRANSFORM_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        Minecraft client = Minecraft.getInstance();
        ResourceManager manager = client != null ? client.getResourceManager() : null;
        if (manager == null) {
            return IDENTITY_SENTINEL;
        }

        Matrix4f computed = computeModelDisplayTransform(manager, normalized, displayKey);
        if (MODEL_DISPLAY_TRANSFORM_CACHE.size() >= MAX_MODEL_CACHE_SIZE) {
            MODEL_DISPLAY_TRANSFORM_CACHE.clear();
        }
        MODEL_DISPLAY_TRANSFORM_CACHE.putIfAbsent(cacheKey, computed);
        return computed;
    }

    private static Matrix4f computeModelDisplayTransform(ResourceManager manager, String modelId, String displayKey) {
        Set<String> visited = new HashSet<>();
        String current = modelId;
        for (int depth = 0; depth < 10 && current != null && visited.add(current); depth++) {
            int colon = current.indexOf(':');
            if (colon <= 0) break;
            String ns = current.substring(0, colon);
            String path = current.substring(colon + 1);
            if ("minecraft".equals(ns)) break;

            Optional<Resource> resOpt = ResourcePackBlockIndex.getModelResource(manager, ns, "models/" + path + ".json");
            if (resOpt.isEmpty()) break;

            try (Reader reader = resOpt.get().openAsReader()) {
                JsonElement rootEl = JsonParser.parseReader(reader);
                if (!rootEl.isJsonObject()) break;
                JsonObject root = rootEl.getAsJsonObject();

                if (root.has("display") && root.get("display").isJsonObject()) {
                    JsonObject disp = root.getAsJsonObject("display");
                    if (disp.has(displayKey) && disp.get(displayKey).isJsonObject()) {
                        JsonObject entry = disp.getAsJsonObject(displayKey);
                        float tx = 0, ty = 0, tz = 0;
                        float rx = 0, ry = 0, rz = 0;
                        float sx = 1, sy = 1, sz = 1;
                        if (entry.has("translation") && entry.get("translation").isJsonArray()) {
                            JsonArray arr = entry.getAsJsonArray("translation");
                            if (arr.size() >= 3) {
                                tx = arr.get(0).getAsFloat() / 16.0f;
                                ty = arr.get(1).getAsFloat() / 16.0f;
                                tz = arr.get(2).getAsFloat() / 16.0f;
                            }
                        }
                        if (entry.has("rotation") && entry.get("rotation").isJsonArray()) {
                            JsonArray arr = entry.getAsJsonArray("rotation");
                            if (arr.size() >= 3) {
                                rx = arr.get(0).getAsFloat();
                                ry = arr.get(1).getAsFloat();
                                rz = arr.get(2).getAsFloat();
                            }
                        }
                        if (entry.has("scale") && entry.get("scale").isJsonArray()) {
                            JsonArray arr = entry.getAsJsonArray("scale");
                            if (arr.size() >= 3) {
                                sx = arr.get(0).getAsFloat();
                                sy = arr.get(1).getAsFloat();
                                sz = arr.get(2).getAsFloat();
                            }
                        }
                        Matrix4f mat = new Matrix4f();
                        mat.translate(tx, ty, tz);
                        if (rx != 0 || ry != 0 || rz != 0) {
                            mat.rotate(new Quaternionf().rotationXYZ(
                                    (float) Math.toRadians(rx),
                                    (float) Math.toRadians(ry),
                                    (float) Math.toRadians(rz)
                            ));
                        }
                        mat.scale(sx, sy, sz);
                        return mat;
                    }
                }

                if (root.has("parent") && root.get("parent").isJsonPrimitive()) {
                    current = BlockModelClassifier.normalizeModelId(root.get("parent").getAsString());
                } else {
                    break;
                }
            } catch (Exception ignored) {
                break;
            }
        }
        return IDENTITY_SENTINEL;
    }

    private static AABB transformBox(AABB local, Matrix4f matrix, double dx, double dy, double dz) {
        float x0 = (float) local.minX;
        float y0 = (float) local.minY;
        float z0 = (float) local.minZ;
        float x1 = (float) local.maxX;
        float y1 = (float) local.maxY;
        float z1 = (float) local.maxZ;

        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;

        Vector3f v = new Vector3f();
        for (int i = 0; i < 8; i++) {
            v.set(
                    (i & 1) == 0 ? x0 : x1,
                    (i & 2) == 0 ? y0 : y1,
                    (i & 4) == 0 ? z0 : z1
            );
            v.mulPosition(matrix);
            double wx = v.x + dx;
            double wy = v.y + dy;
            double wz = v.z + dz;
            if (wx < minX) minX = wx;
            if (wy < minY) minY = wy;
            if (wz < minZ) minZ = wz;
            if (wx > maxX) maxX = wx;
            if (wy > maxY) maxY = wy;
            if (wz > maxZ) maxZ = wz;
        }

        if (minX >= maxX || minY >= maxY || minZ >= maxZ) {
            return null;
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static List<AABB> getCachedModelBoxes(String rawModelId) {
        String normalized = BlockModelClassifier.normalizeModelId(rawModelId);
        if (normalized == null || normalized.startsWith("minecraft:")) {
            return Collections.emptyList();
        }
        List<AABB> cached = MODEL_BOXES_CACHE.get(normalized);
        if (cached != null) {
            return cached;
        }

        Minecraft client = Minecraft.getInstance();
        ResourceManager manager = client != null ? client.getResourceManager() : null;
        if (manager == null) {
            return Collections.emptyList();
        }

        List<AABB> computed = computeModelBoxes(manager, normalized);
        if (!computed.isEmpty() || ResourcePackBlockIndex.isLoaded()) {
            if (MODEL_BOXES_CACHE.size() >= MAX_MODEL_CACHE_SIZE) {
                MODEL_BOXES_CACHE.clear();
            }
            MODEL_BOXES_CACHE.putIfAbsent(normalized, computed);
        }
        return computed;
    }

    private static List<AABB> computeModelBoxes(ResourceManager manager, String modelId) {
        Set<String> visited = new HashSet<>();
        String current = modelId;
        boolean sawFullCubeParent = false;

        for (int depth = 0; depth < 10 && current != null && visited.add(current); depth++) {
            if (isFullCubeTemplate(current)) {
                sawFullCubeParent = true;
                break;
            }
            int colon = current.indexOf(':');
            if (colon <= 0) break;
            String ns = current.substring(0, colon);
            String path = current.substring(colon + 1);
            if ("minecraft".equals(ns)) {
                break;
            }

            Optional<Resource> resOpt = ResourcePackBlockIndex.getModelResource(manager, ns, "models/" + path + ".json");
            if (resOpt.isEmpty()) break;

            try (Reader reader = resOpt.get().openAsReader()) {
                JsonElement rootEl = JsonParser.parseReader(reader);
                if (!rootEl.isJsonObject()) break;
                JsonObject root = rootEl.getAsJsonObject();

                if (root.has("elements") && root.get("elements").isJsonArray()) {
                    List<AABB> parsed = parseElementsArray(root.getAsJsonArray("elements"));
                    if (!parsed.isEmpty()) {
                        return Collections.unmodifiableList(parsed);
                    }
                }

                if (root.has("parent") && root.get("parent").isJsonPrimitive()) {
                    String parent = root.get("parent").getAsString();
                    current = BlockModelClassifier.normalizeModelId(parent);
                } else {
                    break;
                }
            } catch (Exception ignored) {
                break;
            }
        }

        return sawFullCubeParent ? FULL_CUBE_LOCAL : Collections.emptyList();
    }

    private static List<AABB> parseElementsArray(JsonArray elements) {
        List<AABB> boxes = new ArrayList<>(elements.size());
        for (JsonElement el : elements) {
            if (!el.isJsonObject()) continue;
            JsonObject obj = el.getAsJsonObject();
            if (!obj.has("from") || !obj.has("to")) continue;
            JsonArray from = obj.getAsJsonArray("from");
            JsonArray to = obj.getAsJsonArray("to");
            if (from == null || to == null || from.size() < 3 || to.size() < 3) continue;

            double fx = from.get(0).getAsDouble() / 16.0;
            double fy = from.get(1).getAsDouble() / 16.0;
            double fz = from.get(2).getAsDouble() / 16.0;
            double tx = to.get(0).getAsDouble() / 16.0;
            double ty = to.get(1).getAsDouble() / 16.0;
            double tz = to.get(2).getAsDouble() / 16.0;

            double minX = Math.min(fx, tx);
            double minY = Math.min(fy, ty);
            double minZ = Math.min(fz, tz);
            double maxX = Math.max(fx, tx);
            double maxY = Math.max(fy, ty);
            double maxZ = Math.max(fz, tz);

            AABB box = new AABB(minX, minY, minZ, maxX, maxY, maxZ);

            // Apply element-level rotation if present
            if (obj.has("rotation") && obj.get("rotation").isJsonObject()) {
                box = applyElementRotation(box, obj.getAsJsonObject("rotation"));
            }

            // Shift [0..1] block model coordinates to centered [-0.5..+0.5] ItemDisplay space
            AABB centered = box.move(-0.5, -0.5, -0.5);
            if (!containsApproxBox(boxes, centered)) {
                boxes.add(centered);
            }
        }
        return boxes;
    }

    private static AABB applyElementRotation(AABB box, JsonObject rotObj) {
        try {
            if (!rotObj.has("axis") || !rotObj.has("angle") || !rotObj.has("origin")) {
                return box;
            }
            String axisStr = rotObj.get("axis").getAsString();
            float angleDeg = rotObj.get("angle").getAsFloat();
            if (Math.abs(angleDeg) < 1.0e-3f) {
                return box;
            }
            JsonArray originArr = rotObj.getAsJsonArray("origin");
            if (originArr == null || originArr.size() < 3) {
                return box;
            }
            float ox = originArr.get(0).getAsFloat() / 16.0f;
            float oy = originArr.get(1).getAsFloat() / 16.0f;
            float oz = originArr.get(2).getAsFloat() / 16.0f;

            Quaternionf q;
            if ("x".equalsIgnoreCase(axisStr)) {
                q = Axis.XP.rotationDegrees(angleDeg);
            } else if ("y".equalsIgnoreCase(axisStr)) {
                q = Axis.YP.rotationDegrees(angleDeg);
            } else if ("z".equalsIgnoreCase(axisStr)) {
                q = Axis.ZP.rotationDegrees(angleDeg);
            } else {
                return box;
            }

            Matrix4f mat = new Matrix4f()
                    .translate(ox, oy, oz)
                    .rotate(q)
                    .translate(-ox, -oy, -oz);
            AABB rotated = transformBox(box, mat, 0.0, 0.0, 0.0);
            return rotated != null ? rotated : box;
        } catch (Throwable ignored) {
            return box;
        }
    }

    private static boolean isFullCubeTemplate(String modelId) {
        return "minecraft:block/cube".equals(modelId)
                || "minecraft:block/cube_all".equals(modelId)
                || "minecraft:block/cube_column".equals(modelId)
                || "minecraft:block/cube_bottom_top".equals(modelId)
                || "minecraft:block/orientable".equals(modelId)
                || "minecraft:block/orientable_with_bottom".equals(modelId);
    }

    private static List<Display.ItemDisplay> findLiveDisplaysAt(Level level, BlockPos pos) {
        if (level == null || pos == null) return Collections.emptyList();
        return level.getEntitiesOfClass(
                Display.ItemDisplay.class,
                new AABB(pos).inflate(0.1),
                e -> !e.isRemoved() && e.blockPosition().equals(pos)
        );
    }

    private static boolean containsApproxBox(List<AABB> list, AABB candidate) {
        for (AABB existing : list) {
            if (Math.abs(existing.minX - candidate.minX) < 1.0e-4
                    && Math.abs(existing.minY - candidate.minY) < 1.0e-4
                    && Math.abs(existing.minZ - candidate.minZ) < 1.0e-4
                    && Math.abs(existing.maxX - candidate.maxX) < 1.0e-4
                    && Math.abs(existing.maxY - candidate.maxY) < 1.0e-4
                    && Math.abs(existing.maxZ - candidate.maxZ) < 1.0e-4) {
                return true;
            }
        }
        return false;
    }

    private static double clamp01(double v) {
        if (v < 0.0) return 0.0;
        if (v > 1.0) return 1.0;
        return v;
    }
}
