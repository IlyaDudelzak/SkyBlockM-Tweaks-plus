package despairscent.skyblockm.tweaks.features.itemdisplay;

import despairscent.skyblockm.tweaks.config.ItemDisplayBakingConfig;
import despairscent.skyblockm.tweaks.mixininner.IClientWorldBakingAccess;
//? if >=1.21.8 {
import despairscent.skyblockm.tweaks.mixininner.IItemRenderStateAccessor;
import despairscent.skyblockm.tweaks.mixininner.ILayerRenderStateAccessor;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.model.json.Transformation;
import net.minecraft.component.ComponentChanges;
import net.minecraft.item.ItemDisplayContext;
//?} else {
/*import despairscent.skyblockm.tweaks.mixininner.IMinecraftClientAccessor;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.util.math.Direction;
*///?}
//? if >=1.21.11 {
import net.minecraft.client.render.BlockRenderLayers;
//?} elif =1.21.8 {
/*import net.minecraft.client.render.RenderLayers;
*///?}
//? if =1.21.3 {
/*import net.minecraft.component.ComponentChanges;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.item.ModelTransformationMode;
*///?} elif =1.21.1 {
/*import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.component.ComponentChanges;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
*///?} elif <1.21 {
/*import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.nbt.NbtCompound;
*///?}
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.AffineTransformation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

public class ItemDisplayBakingManager {

    private static final int MAX_MODEL_CACHE_SIZE = 4096;
    private static final long COMMIT_BUDGET_NANOS = 1_500_000L; // 1.5 ms per tick max on main thread
    private static final int MAX_SYNC_BAKES_PER_TICK = 8;
    private static final long PREVIEW_TTL_MS = 1500L;

    private static final byte STATE_PENDING = 1;
    private static final byte STATE_BAKED = 2;
    private static final byte STATE_NOT_BAKEABLE = 3;

    // Diagnostic reject reasons (for /sbm_baking_stats)
    public static final byte REASON_NONE = 0;
    public static final byte REASON_NO_BARRIER = 1;
    public static final byte REASON_BILLBOARD = 2;
    public static final byte REASON_EMPTY_ITEM = 3;
    public static final byte REASON_TRANSLUCENT_DISABLED = 4;
    public static final byte REASON_SPECIAL_OR_EMPTY_MODEL = 5;
    public static final byte REASON_TOO_LARGE = 6;
    public static final byte REASON_TRANSLUCENT_MULTIBLOCK = 7;

    //? if <1.21.8 {
    /*private static final Direction[] ALL_DIRECTIONS = new Direction[]{
            null, Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
    };
    *///?}

    public static class BakedEntityInfo {
        public final int entityId;
        public final BlockPos pos; // anchor BARRIER pos
        public final ModelCacheKey modelKey;
        public final PreBakedQuad.PackedQuads packedQuads;
        public final float yaw;
        public final float pitch;
        public final double x, y, z;
        public final AffineTransformation affineTransformation;

        public BakedEntityInfo(
                int entityId,
                BlockPos pos,
                ModelCacheKey modelKey,
                PreBakedQuad.PackedQuads packedQuads,
                float yaw,
                float pitch,
                double x,
                double y,
                double z,
                AffineTransformation affineTransformation
        ) {
            this.entityId = entityId;
            this.pos = pos;
            this.modelKey = modelKey;
            this.packedQuads = packedQuads;
            this.yaw = yaw;
            this.pitch = pitch;
            this.x = x;
            this.y = y;
            this.z = z;
            this.affineTransformation = affineTransformation;
        }

        public boolean matches(DisplayEntity.ItemDisplayEntity display) {
            return this.entityId == display.getId();
        }

        public boolean hasSameVisual(BakedEntityInfo other) {
            if (Math.abs(MathHelper.wrapDegrees(this.yaw - other.yaw)) > 0.01f
                    || Math.abs(MathHelper.wrapDegrees(this.pitch - other.pitch)) > 0.01f) {
                return false;
            }
            if (Math.abs(this.x - other.x) > 0.001
                    || Math.abs(this.y - other.y) > 0.001
                    || Math.abs(this.z - other.z) > 0.001) {
                return false;
            }
            if (!Objects.equals(this.modelKey, other.modelKey)) {
                return false;
            }
            return Objects.equals(this.affineTransformation, other.affineTransformation);
        }
    }

    private static final class BoxCacheEntry {
        Object renderState;
        Object data;
        double x, y, z;
        float yaw, pitch;
        Box cachedBox;
    }

    private static final class EntityState {
        volatile byte status;
        volatile byte rejectReason;
        long generation;
        long nextRetryMs;
        BlockPos entityPos;
        BlockPos anchorPos;
        double x, y, z;
        float yaw, pitch;
        Object renderState;
        Object data;

        void update(byte status, byte rejectReason, long generation, BlockPos entityPos, BlockPos anchorPos,
                    double x, double y, double z, float yaw, float pitch, Object renderState, Object data) {
            this.status = status;
            this.rejectReason = rejectReason;
            this.generation = generation;
            this.nextRetryMs = (status == STATE_NOT_BAKEABLE && rejectReason == REASON_NO_BARRIER)
                    ? (System.currentTimeMillis() + 1000L) : 0L;
            this.entityPos = entityPos;
            this.anchorPos = anchorPos;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
            this.renderState = renderState;
            this.data = data;
        }

        boolean matches(BlockPos entityPos, double x, double y, double z, float yaw, float pitch, Object rs, Object data, long gen) {
            return this.generation == gen
                    && this.entityPos != null && this.entityPos.equals(entityPos)
                    && this.x == x && this.y == y && this.z == z
                    && this.yaw == yaw && this.pitch == pitch
                    && this.renderState == rs
                    && this.data == data;
        }
    }

    private static final class EntityBakeSnapshot {
        final long generation;
        final int entityId;
        final BlockPos entityPos;
        final BlockPos anchorPos;
        final double x, y, z;
        final float yaw, pitch;
        final ItemStack itemStack;
        final Object itemTransform;
        final AffineTransformation affine;
        final Object sourceRenderState;
        final Object sourceData;
        final double maxBakeSize;
        final boolean bakeTranslucent;

        EntityBakeSnapshot(
                long generation,
                int entityId,
                BlockPos entityPos,
                BlockPos anchorPos,
                double x, double y, double z,
                float yaw, float pitch,
                ItemStack itemStack,
                Object itemTransform,
                AffineTransformation affine,
                Object sourceRenderState,
                Object sourceData,
                double maxBakeSize,
                boolean bakeTranslucent
        ) {
            this.generation = generation;
            this.entityId = entityId;
            this.entityPos = entityPos;
            this.anchorPos = anchorPos;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
            this.itemStack = itemStack;
            this.itemTransform = itemTransform;
            this.affine = affine;
            this.sourceRenderState = sourceRenderState;
            this.sourceData = sourceData;
            this.maxBakeSize = maxBakeSize;
            this.bakeTranslucent = bakeTranslucent;
        }
    }

    private static final class BakeResult {
        final long generation;
        final int entityId;
        final BlockPos entityPos;
        final BlockPos anchorPos;
        final double x, y, z;
        final float yaw, pitch;
        final Object sourceRenderState;
        final Object sourceData;
        final boolean bakeable;
        final byte rejectReason;
        final BakedEntityInfo bakedInfo;
        final Box worldBox;

        BakeResult(
                EntityBakeSnapshot snap,
                boolean bakeable,
                byte rejectReason,
                BakedEntityInfo bakedInfo,
                Box worldBox
        ) {
            this.generation = snap.generation;
            this.entityId = snap.entityId;
            this.entityPos = snap.entityPos;
            this.anchorPos = snap.anchorPos;
            this.x = snap.x;
            this.y = snap.y;
            this.z = snap.z;
            this.yaw = snap.yaw;
            this.pitch = snap.pitch;
            this.sourceRenderState = snap.sourceRenderState;
            this.sourceData = snap.sourceData;
            this.bakeable = bakeable;
            this.rejectReason = rejectReason;
            this.bakedInfo = bakedInfo;
            this.worldBox = worldBox;
        }
    }

    public static final class ModelCacheKey {
        final Item item;
        final Object extra;
        final Object transform;
        final int hash;

        ModelCacheKey(Item item, Object extra, Object transform) {
            this.item = item;
            this.extra = extra;
            this.transform = transform;
            int h = System.identityHashCode(item);
            h = 31 * h + Objects.hashCode(extra);
            h = 31 * h + Objects.hashCode(transform);
            this.hash = h;
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ModelCacheKey other)) return false;
            return this.item == other.item
                    && Objects.equals(this.transform, other.transform)
                    && Objects.equals(this.extra, other.extra);
        }
    }

    private static final class ResolvedLayer {
        //? if >=1.21.8 {
        final Transformation transform;
        final boolean leftHand;
        //?} else {
        /*final BakedModel itemModel;
        *///?}
        final BakedQuad[] quads;
        final int[] tintColors;
        final byte[] layerIds;

        //? if >=1.21.8 {
        ResolvedLayer(Transformation transform, boolean leftHand, BakedQuad[] quads, int[] tintColors, byte[] layerIds) {
            this.transform = transform;
            this.leftHand = leftHand;
            this.quads = quads;
            this.tintColors = tintColors;
            this.layerIds = layerIds;
        }
        //?} else {
        /*ResolvedLayer(BakedModel itemModel, BakedQuad[] quads, int[] tintColors, byte[] layerIds) {
            this.itemModel = itemModel;
            this.quads = quads;
            this.tintColors = tintColors;
            this.layerIds = layerIds;
        }
        *///?}
    }

    private static final class ResolvedItemModel {
        static final ResolvedItemModel NOT_BAKEABLE = new ResolvedItemModel(null, false, false, new Box(0, 0, 0, 1, 1, 1), new ResolvedLayer[0]);

        final ModelCacheKey canonicalKey;
        final boolean bakeableModel;
        final boolean hasTranslucentQuads;
        final Box rawBounds;
        final ResolvedLayer[] layers;

        ResolvedItemModel(ModelCacheKey canonicalKey, boolean bakeableModel, boolean hasTranslucentQuads, Box rawBounds, ResolvedLayer[] layers) {
            this.canonicalKey = canonicalKey;
            this.bakeableModel = bakeableModel;
            this.hasTranslucentQuads = hasTranslucentQuads;
            this.rawBounds = rawBounds;
            this.layers = layers;
        }
    }

    private static final ConcurrentHashMap<BlockPos, BakedEntityInfo[]> STATIC_DISPLAYS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, BlockPos> ENTITY_ID_TO_POS = new ConcurrentHashMap<>();
    private static final Set<Integer> PENDING_CULLED_ENTITIES = ConcurrentHashMap.newKeySet();
    private static final ConcurrentHashMap<Integer, BoxCacheEntry> BOX_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, EntityState> ENTITY_STATES = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<ModelCacheKey, ResolvedItemModel> MODEL_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, Long> PENDING_SECTION_REBUILDS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, Long> SECTION_LAST_REBUILD = new ConcurrentHashMap<>();
    private static final ConcurrentLinkedQueue<Integer> PENDING_TICK_SUPPRESS = new ConcurrentLinkedQueue<>();
    private static final ConcurrentHashMap<BlockPos, Long> PREVIEW_EXPIRATIONS = new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT_PREVIEW_ID = new AtomicInteger(-1);
    private static int SYNC_BAKES_THIS_TICK = 0;
    private static long LAST_PLAYER_CHUNK_REBUILD = 0L;
    private static boolean LAST_ENABLED_STATE = true;
    private static boolean LAST_BAKE_TRANSLUCENT_STATE = true;

    private static final AsyncBakingWorker<EntityBakeSnapshot, BakeResult> WORKER =
            new AsyncBakingWorker<>("SkyBlockM-ItemDisplay-Baker", ItemDisplayBakingManager::bakeSnapshot);

    private static World getEntityWorldCompat(DisplayEntity.ItemDisplayEntity display) {
        //? if >=1.21.11 {
        return display.getEntityWorld();
        //?} else {
        /*return display.getWorld();
        *///?}
    }

    private static boolean isTranslucentBlockItem(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem blockItem && !stack.isOf(Items.BARRIER)) {
            //? if >=1.21.11 {
            return BlockRenderLayers.getBlockLayer(blockItem.getBlock().getDefaultState()) == BlockRenderLayer.TRANSLUCENT;
            //?} elif =1.21.8 {
            /*return RenderLayers.getBlockLayer(blockItem.getBlock().getDefaultState()) == BlockRenderLayer.TRANSLUCENT;
            *///?} else {
            /*return RenderLayers.getBlockLayer(blockItem.getBlock().getDefaultState()) == RenderLayer.getTranslucent();
            *///?}
        }
        return false;
    }

    private static BlockPos findBarrierAnchor(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isOf(Blocks.BARRIER)) {
            return pos;
        }
        if (!state.isAir()) {
            return null;
        }
        // Hollow multiblock center (e.g. 3x3x2 blast furnace coil or 3x3x3 vacuum furnace coil):
        // Check directly below first (y-1, y-2), then y+1 and horizontal neighbors.
        BlockPos check = pos.down();
        if (world.getBlockState(check).isOf(Blocks.BARRIER)) return check;
        check = pos.down(2);
        if (world.getBlockState(check).isOf(Blocks.BARRIER)) return check;
        check = pos.up();
        if (world.getBlockState(check).isOf(Blocks.BARRIER)) return check;
        check = pos.north();
        if (world.getBlockState(check).isOf(Blocks.BARRIER)) return check;
        check = pos.south();
        if (world.getBlockState(check).isOf(Blocks.BARRIER)) return check;
        check = pos.east();
        if (world.getBlockState(check).isOf(Blocks.BARRIER)) return check;
        check = pos.west();
        if (world.getBlockState(check).isOf(Blocks.BARRIER)) return check;
        return null;
    }

    private static ModelCacheKey createModelKey(ItemStack stack, Object transform) {
        //? if >=1.21 {
        ComponentChanges changes = stack.getComponentChanges();
        return new ModelCacheKey(stack.getItem(), changes, transform);
        //?} else {
        /*NbtCompound nbt = stack.getNbt();
        NbtCompound nbtCopy = nbt != null ? nbt.copy() : null;
        return new ModelCacheKey(stack.getItem(), nbtCopy, transform);
        *///?}
    }

    private static ResolvedItemModel getOrResolveModel(ItemStack stack, Object itemTransform) {
        if (stack == null || stack.isEmpty()) {
            return ResolvedItemModel.NOT_BAKEABLE;
        }
        ModelCacheKey key = createModelKey(stack, itemTransform);
        ResolvedItemModel cached = MODEL_CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        ResolvedItemModel resolved = resolveItemModel(key, stack, itemTransform);
        if (MODEL_CACHE.size() >= MAX_MODEL_CACHE_SIZE) {
            MODEL_CACHE.clear();
        }
        ResolvedItemModel existing = MODEL_CACHE.putIfAbsent(key, resolved);
        return existing != null ? existing : resolved;
    }

    //? if <1.21.8 {
    /*private static int getFallbackDyedColor(ItemStack stack) {
        return getFallbackDyedColorImpl(stack);
    }
    *///?}

    //? if =1.21.3 || =1.21.1 {
    /*private static int getFallbackDyedColorImpl(ItemStack stack) {
        try {
            DyedColorComponent dyed = stack.get(DataComponentTypes.DYED_COLOR);
            if (dyed != null) {
                return 0xFF000000 | dyed.rgb();
            }
        } catch (Throwable ignored) {}
        return -1;
    }
    *///?} elif <1.21 {
    /*private static int getFallbackDyedColorImpl(ItemStack stack) {
        try {
            if (stack.hasNbt() && stack.getSubNbt("display") != null) {
                NbtCompound displayTag = stack.getSubNbt("display");
                if (displayTag.contains("color", 99)) {
                    return 0xFF000000 | displayTag.getInt("color");
                }
            }
        } catch (Throwable ignored) {}
        return -1;
    }
    *///?}

    private static ResolvedItemModel resolveItemModel(ModelCacheKey canonicalKey, ItemStack stack, Object itemTransform) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return ResolvedItemModel.NOT_BAKEABLE;
        }

        boolean translucentBlockItem = isTranslucentBlockItem(stack);

        //? if >=1.21.8 {
        if (client.getItemModelManager() == null) {
            return ResolvedItemModel.NOT_BAKEABLE;
        }
        ItemDisplayContext ctx = (itemTransform instanceof ItemDisplayContext idc) ? idc : ItemDisplayContext.NONE;
        ItemRenderState itemRenderState = new ItemRenderState();
        try {
            client.getItemModelManager().clearAndUpdate(itemRenderState, stack, ctx, null, null, 0);
        } catch (Throwable t) {
            return ResolvedItemModel.NOT_BAKEABLE;
        }
        if (itemRenderState.isEmpty()) {
            return ResolvedItemModel.NOT_BAKEABLE;
        }

        Box rawBounds = itemRenderState.getModelBoundingBox();
        if (rawBounds == null) {
            rawBounds = new Box(0, 0, 0, 1, 1, 1);
        }
        ModelBoundsCache.putCachedBounds(stack, ctx, rawBounds);

        boolean hasTranslucent = translucentBlockItem;
        List<ResolvedLayer> resolvedLayers = new ArrayList<>();

        if (itemRenderState instanceof IItemRenderStateAccessor itemAccessor) {
            int layerCount = itemAccessor.skyblockm$getLayerCount();
            ItemRenderState.LayerRenderState[] layers = itemAccessor.skyblockm$getLayers();
            boolean isLeftHand = ctx.isLeftHand();

            for (int l = 0; l < layerCount && l < layers.length; l++) {
                ItemRenderState.LayerRenderState layer = layers[l];
                if (!(layer instanceof ILayerRenderStateAccessor layerAccessor)) {
                    continue;
                }
                if (layerAccessor.skyblockm$getSpecialModelType() != null) {
                    return ResolvedItemModel.NOT_BAKEABLE;
                }

                List<BakedQuad> layerQuads = layer.getQuads();
                if (layerQuads == null || layerQuads.isEmpty()) {
                    continue;
                }

                int[] tints = layerAccessor.skyblockm$getTints();
                Transformation trans = layerAccessor.skyblockm$getTransform();
                int qCount = layerQuads.size();
                BakedQuad[] qArr = new BakedQuad[qCount];
                int[] tintArr = new int[qCount];
                byte[] layerIdArr = new byte[qCount];

                for (int q = 0; q < qCount; q++) {
                    BakedQuad quad = layerQuads.get(q);
                    Sprite sprite = quad.sprite();
                    boolean quadTranslucent = translucentBlockItem || SpriteTranslucencyCache.isTranslucent(sprite);
                    if (quadTranslucent) {
                        hasTranslucent = true;
                    }

                    int tintColor = -1;
                    if (quad.hasTint() && quad.tintIndex() >= 0 && tints != null && quad.tintIndex() < tints.length) {
                        tintColor = tints[quad.tintIndex()];
                    }
                    qArr[q] = quad;
                    tintArr[q] = tintColor;
                    layerIdArr[q] = quadTranslucent ? PreBakedQuad.LAYER_TRANSLUCENT : PreBakedQuad.LAYER_CUTOUT;
                }

                resolvedLayers.add(new ResolvedLayer(trans, isLeftHand, qArr, tintArr, layerIdArr));
            }
        }

        if (resolvedLayers.isEmpty()) {
            return ResolvedItemModel.NOT_BAKEABLE;
        }
        return new ResolvedItemModel(canonicalKey, true, hasTranslucent, rawBounds, resolvedLayers.toArray(new ResolvedLayer[0]));
        //?} else {
        /*if (client.getItemRenderer() == null) {
            return ResolvedItemModel.NOT_BAKEABLE;
        }
        BakedModel model;
        try {
            model = client.getItemRenderer().getModel(stack, null, null, 0);
        } catch (Throwable t) {
            return ResolvedItemModel.NOT_BAKEABLE;
        }
        if (model == null || model.isBuiltin()) {
            return ResolvedItemModel.NOT_BAKEABLE;
        }

        ItemColors itemColors = null;
        if (client instanceof IMinecraftClientAccessor accessor) {
            itemColors = accessor.skyblockm$getItemColors();
        }

        List<BakedQuad> allQuads = new ArrayList<>();
        try {
            net.minecraft.util.math.random.Random random = net.minecraft.util.math.random.Random.create(42L);
            for (Direction dir : ALL_DIRECTIONS) {
                List<BakedQuad> quads = model.getQuads(null, dir, random);
                if (quads == null || quads.isEmpty()) continue;
                allQuads.addAll(quads);
            }
        } catch (Throwable t) {
            return ResolvedItemModel.NOT_BAKEABLE;
        }

        if (allQuads.isEmpty()) {
            return ResolvedItemModel.NOT_BAKEABLE;
        }

        boolean hasTranslucent = translucentBlockItem;
        int qCount = allQuads.size();
        BakedQuad[] qArr = new BakedQuad[qCount];
        int[] tintArr = new int[qCount];
        byte[] layerIdArr = new byte[qCount];

        for (int q = 0; q < qCount; q++) {
            BakedQuad quad = allQuads.get(q);
            boolean quadTranslucent = translucentBlockItem || SpriteTranslucencyCache.isTranslucent(quad.getSprite());
            if (quadTranslucent) {
                hasTranslucent = true;
            }

            int itemColor = -1;
            if (quad.hasColor()) {
                if (itemColors != null) {
                    try {
                        itemColor = itemColors.getColor(stack, quad.getColorIndex());
                    } catch (Throwable ignored) {}
                }
                if (itemColor == -1) {
                    itemColor = getFallbackDyedColor(stack);
                }
            }
            qArr[q] = quad;
            tintArr[q] = itemColor;
            layerIdArr[q] = quadTranslucent ? PreBakedQuad.LAYER_TRANSLUCENT : PreBakedQuad.LAYER_CUTOUT;
        }

        Box rawBounds = ModelBoundsCache.getBoundsForModel(model);
        ResolvedLayer layer = new ResolvedLayer(model, qArr, tintArr, layerIdArr);
        return new ResolvedItemModel(canonicalKey, true, hasTranslucent, rawBounds, new ResolvedLayer[]{layer});
        *///?}
    }

    private static Box transformRawBounds(Box rawBounds, Matrix4f matrix, double dx, double dy, double dz) {
        float m00 = matrix.m00(), m10 = matrix.m10(), m20 = matrix.m20(), m30 = matrix.m30();
        float m01 = matrix.m01(), m11 = matrix.m11(), m21 = matrix.m21(), m31 = matrix.m31();
        float m02 = matrix.m02(), m12 = matrix.m12(), m22 = matrix.m22(), m32 = matrix.m32();

        float bx0 = (float) rawBounds.minX, bx1 = (float) rawBounds.maxX;
        float by0 = (float) rawBounds.minY, by1 = (float) rawBounds.maxY;
        float bz0 = (float) rawBounds.minZ, bz1 = (float) rawBounds.maxZ;

        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;

        for (int i = 0; i < 8; i++) {
            float cx = ((i & 1) == 0) ? bx0 : bx1;
            float cy = ((i & 2) == 0) ? by0 : by1;
            float cz = ((i & 4) == 0) ? bz0 : bz1;

            double wx = (m00 * cx + m10 * cy + m20 * cz + m30) + dx;
            double wy = (m01 * cx + m11 * cy + m21 * cz + m31) + dy;
            double wz = (m02 * cx + m12 * cy + m22 * cz + m32) + dz;

            if (wx < minX) minX = wx;
            if (wy < minY) minY = wy;
            if (wz < minZ) minZ = wz;
            if (wx > maxX) maxX = wx;
            if (wy > maxY) maxY = wy;
            if (wz > maxZ) maxZ = wz;
        }

        return new Box(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static BakeResult bakeSnapshot(EntityBakeSnapshot snap) {
        if (snap.generation != WORKER.getGeneration()) {
            return null;
        }

        ResolvedItemModel resolved = getOrResolveModel(snap.itemStack, snap.itemTransform);
        if (!resolved.bakeableModel || resolved.layers.length == 0) {
            return new BakeResult(snap, false, REASON_SPECIAL_OR_EMPTY_MODEL, null, null);
        }
        if (resolved.hasTranslucentQuads && !snap.bakeTranslucent) {
            return new BakeResult(snap, false, REASON_TRANSLUCENT_DISABLED, null, null);
        }

        MatrixStack boundsMs = new MatrixStack();
        Quaternionf billboardRot = new Quaternionf().rotationYXZ(
                (float) Math.toRadians(-snap.yaw),
                (float) Math.toRadians(snap.pitch),
                0.0f
        );
        boundsMs.multiply(billboardRot);
        if (snap.affine != null) {
            boundsMs.multiplyPositionMatrix(snap.affine.getMatrix());
        }
        boundsMs.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.PI));

        //? if <1.21.8 {
        /*BakedModel itemModel = resolved.layers[0].itemModel;
        if (itemModel != null && snap.itemTransform instanceof ModelTransformationMode mode) {
            itemModel.getTransformation().getTransformation(mode).apply(false, boundsMs);
        }
        boundsMs.translate(-0.5f, -0.5f, -0.5f);
        *///?}

        Matrix4f boundsMatrix = boundsMs.peek().getPositionMatrix();
        Box worldBox = transformRawBounds(resolved.rawBounds, boundsMatrix, snap.x, snap.y, snap.z);

        double sizeX = worldBox.maxX - worldBox.minX;
        double sizeY = worldBox.maxY - worldBox.minY;
        double sizeZ = worldBox.maxZ - worldBox.minZ;
        if (sizeX > snap.maxBakeSize || sizeY > snap.maxBakeSize || sizeZ > snap.maxBakeSize) {
            return new BakeResult(snap, false, REASON_TOO_LARGE, null, worldBox);
        }
        // Push semi-transparent multiblock overlay quads (e.g. nuclear_reactor/completed) outward by 0.003 blocks
        // along their face normal so Sodium vertex quantization / depth test never occludes them behind solid casings.
        boolean isMultiblockOverlay = resolved.hasTranslucentQuads && (sizeX > 1.05 || sizeY > 1.05 || sizeZ > 1.05);

        float rx = (float) (snap.x - snap.anchorPos.getX());
        float ry = (float) (snap.y - snap.anchorPos.getY());
        float rz = (float) (snap.z - snap.anchorPos.getZ());

        Matrix4f baseMatrix = new Matrix4f().translation(rx, ry, rz).mul(boundsMatrix);

        int totalQuads = 0;
        for (ResolvedLayer layer : resolved.layers) {
            totalQuads += layer.quads.length;
        }
        PreBakedQuad.Builder builder = new PreBakedQuad.Builder(totalQuads);

        //? if >=1.21.8 {
        for (ResolvedLayer layer : resolved.layers) {
            Matrix4f layerMatrix;
            if (layer.transform != null) {
                MatrixStack layerMs = new MatrixStack();
                layerMs.multiplyPositionMatrix(baseMatrix);
                layer.transform.apply(layer.leftHand, layerMs.peek());
                layerMatrix = layerMs.peek().getPositionMatrix();
            } else {
                layerMatrix = baseMatrix;
            }
            boolean flipWinding = layerMatrix.determinant() < 0.0f;
            for (int i = 0; i < layer.quads.length; i++) {
                float offset = (isMultiblockOverlay && layer.layerIds[i] == PreBakedQuad.LAYER_TRANSLUCENT) ? 0.003f : 0.0f;
                builder.addQuad(layer.quads[i], layerMatrix, flipWinding, layer.layerIds[i], layer.tintColors[i], offset);
            }
        }
        //?} else {
        /*boolean flipWinding = baseMatrix.determinant() < 0.0f;
        ResolvedLayer layer = resolved.layers[0];
        for (int i = 0; i < layer.quads.length; i++) {
            float offset = (isMultiblockOverlay && layer.layerIds[i] == PreBakedQuad.LAYER_TRANSLUCENT) ? 0.003f : 0.0f;
            builder.addQuad(layer.quads[i], baseMatrix, flipWinding, layer.layerIds[i], layer.tintColors[i], offset);
        }
        *///?}

        PreBakedQuad.PackedQuads packed = builder.build();
        if (packed == null) {
            return new BakeResult(snap, false, REASON_SPECIAL_OR_EMPTY_MODEL, null, worldBox);
        }

        BakedEntityInfo info = new BakedEntityInfo(
                snap.entityId,
                snap.anchorPos,
                resolved.canonicalKey,
                packed,
                snap.yaw,
                snap.pitch,
                snap.x,
                snap.y,
                snap.z,
                snap.affine
        );
        return new BakeResult(snap, true, REASON_NONE, info, worldBox);
    }

    private static void setRenderHidden(World world, Entity entity, boolean hidden) {
        if (world instanceof IClientWorldBakingAccess access) {
            access.skyblockm$setEntityRenderHidden(entity, hidden);
        }
    }

    private static void setTickSuppressedNow(World world, Entity entity, boolean suppressed) {
        if (world instanceof IClientWorldBakingAccess access) {
            access.skyblockm$setEntityTickSuppressed(entity, suppressed);
        }
    }

    private static boolean removeFromStaticDisplays(BlockPos anchorPos, int entityId) {
        if (anchorPos == null) return false;
        boolean[] removed = new boolean[1];
        STATIC_DISPLAYS.computeIfPresent(anchorPos, (k, arr) -> {
            int idx = -1;
            for (int i = 0; i < arr.length; i++) {
                if (arr[i].entityId == entityId) {
                    idx = i;
                    break;
                }
            }
            if (idx == -1) return arr;
            removed[0] = true;
            if (arr.length == 1) return null;
            BakedEntityInfo[] next = new BakedEntityInfo[arr.length - 1];
            System.arraycopy(arr, 0, next, 0, idx);
            System.arraycopy(arr, idx + 1, next, idx, arr.length - idx - 1);
            return next;
        });
        return removed[0];
    }

    /**
     * Inserts or replaces newInfo at anchorPos.
     * Strips any client-side placement preview entries (entityId < 0) at anchorPos.
     * Returns true if geometry actually changed (needs chunk rebuild), false if identical visual already present.
     */
    private static boolean upsertStaticDisplay(BlockPos anchorPos, BakedEntityInfo newInfo) {
        PREVIEW_EXPIRATIONS.remove(anchorPos);
        boolean[] changed = new boolean[]{true};
        STATIC_DISPLAYS.compute(anchorPos, (k, arr) -> {
            if (arr == null || arr.length == 0) {
                return new BakedEntityInfo[]{newInfo};
            }
            // Strip any temporary placement previews (entityId < 0)
            boolean hadPreview = false;
            BakedEntityInfo singlePreview = null;
            int realCount = 0;
            for (int i = 0; i < arr.length; i++) {
                if (arr[i].entityId < 0) {
                    hadPreview = true;
                    singlePreview = arr[i];
                } else {
                    realCount++;
                }
            }
            if (hadPreview) {
                if (realCount == 0 && arr.length == 1 && singlePreview != null && singlePreview.hasSameVisual(newInfo)) {
                    changed[0] = false;
                }
                BakedEntityInfo[] cleaned = new BakedEntityInfo[realCount + 1];
                int dst = 0;
                boolean replacedExisting = false;
                for (int i = 0; i < arr.length; i++) {
                    if (arr[i].entityId < 0) continue;
                    if (arr[i].entityId == newInfo.entityId) {
                        cleaned[dst++] = newInfo;
                        replacedExisting = true;
                    } else {
                        cleaned[dst++] = arr[i];
                    }
                }
                if (!replacedExisting) {
                    cleaned[dst++] = newInfo;
                }
                return dst == cleaned.length ? cleaned : Arrays.copyOf(cleaned, dst);
            }

            for (int i = 0; i < arr.length; i++) {
                if (arr[i].entityId == newInfo.entityId) {
                    if (arr[i].hasSameVisual(newInfo)) {
                        changed[0] = false;
                        return arr;
                    }
                    BakedEntityInfo[] copy = Arrays.copyOf(arr, arr.length);
                    copy[i] = newInfo;
                    return copy;
                }
            }
            BakedEntityInfo[] grown = Arrays.copyOf(arr, arr.length + 1);
            grown[arr.length] = newInfo;
            return grown;
        });
        return changed[0];
    }

    private static boolean hasCustomBarrierModel(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isOf(Items.BARRIER)) {
            return false;
        }
        //? if >=1.21.1 {
        return !stack.getComponentChanges().isEmpty();
        //?} else {
        /*return stack.hasNbt() && stack.getNbt() != null && stack.getNbt().contains("CustomModelData");
        *///?}
    }

    /**
     * Immediately bakes a temporary client-side preview at pos when the player places a custom
     * minecraft:barrier block item, giving 0-frame placement feedback while waiting for the server
     * to spawn the authoritative ItemDisplayEntity.
     */
    public static void onClientBarrierPlaced(World world, BlockPos pos, ItemStack stack) {
        if (CONFIG == null || CONFIG.itemDisplayBaking == null || !CONFIG.itemDisplayBaking.enabled) {
            return;
        }
        if (world == null || pos == null || !hasCustomBarrierModel(stack)) {
            return;
        }
        BlockPos immutablePos = pos.toImmutable();
        BakedEntityInfo[] existing = STATIC_DISPLAYS.get(immutablePos);
        if (existing != null) {
            for (BakedEntityInfo info : existing) {
                if (info.entityId >= 0) {
                    return; // Real server display already present here
                }
            }
        }

        //? if >=1.21.8 {
        Object itemTransform = ItemDisplayContext.NONE;
        //?} else {
        /*Object itemTransform = ModelTransformationMode.NONE;
        *///?}

        ResolvedItemModel resolved = getOrResolveModel(stack, itemTransform);
        if (!resolved.bakeableModel || resolved.layers.length == 0) {
            return;
        }
        if (resolved.hasTranslucentQuads && !CONFIG.itemDisplayBaking.bakeTranslucent) {
            return;
        }

        Box rawBounds = resolved.rawBounds;
        if (rawBounds != null) {
            double sx = rawBounds.maxX - rawBounds.minX;
            double sy = rawBounds.maxY - rawBounds.minY;
            double sz = rawBounds.maxZ - rawBounds.minZ;
            if (sx > 1.5 || sy > 1.5 || sz > 1.5) {
                return;
            }
        }

        MatrixStack boundsMs = new MatrixStack();
        boundsMs.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.PI));
        //? if <1.21.8 {
        /*BakedModel itemModel = resolved.layers[0].itemModel;
        if (itemModel != null) {
            itemModel.getTransformation().getTransformation(ModelTransformationMode.NONE).apply(false, boundsMs);
        }
        boundsMs.translate(-0.5f, -0.5f, -0.5f);
        *///?}
        Matrix4f baseMatrix = new Matrix4f().translation(0.5f, 0.5f, 0.5f).mul(boundsMs.peek().getPositionMatrix());

        int totalQuads = 0;
        for (ResolvedLayer layer : resolved.layers) {
            totalQuads += layer.quads.length;
        }
        PreBakedQuad.Builder builder = new PreBakedQuad.Builder(totalQuads);

        //? if >=1.21.8 {
        for (ResolvedLayer layer : resolved.layers) {
            Matrix4f layerMatrix;
            if (layer.transform != null) {
                MatrixStack layerMs = new MatrixStack();
                layerMs.multiplyPositionMatrix(baseMatrix);
                layer.transform.apply(layer.leftHand, layerMs.peek());
                layerMatrix = layerMs.peek().getPositionMatrix();
            } else {
                layerMatrix = baseMatrix;
            }
            boolean flipWinding = layerMatrix.determinant() < 0.0f;
            for (int i = 0; i < layer.quads.length; i++) {
                builder.addQuad(layer.quads[i], layerMatrix, flipWinding, layer.layerIds[i], layer.tintColors[i], 0.0f);
            }
        }
        //?} else {
        /*boolean flipWinding = baseMatrix.determinant() < 0.0f;
        ResolvedLayer layer = resolved.layers[0];
        for (int i = 0; i < layer.quads.length; i++) {
            builder.addQuad(layer.quads[i], baseMatrix, flipWinding, layer.layerIds[i], layer.tintColors[i], 0.0f);
        }
        *///?}

        PreBakedQuad.PackedQuads packed = builder.build();
        if (packed == null) {
            return;
        }

        int previewId = NEXT_PREVIEW_ID.updateAndGet(v -> v <= -1_000_000_000 ? -1 : v - 1);
        BakedEntityInfo previewInfo = new BakedEntityInfo(
                previewId,
                immutablePos,
                resolved.canonicalKey,
                packed,
                0.0f,
                0.0f,
                immutablePos.getX() + 0.5,
                immutablePos.getY() + 0.5,
                immutablePos.getZ() + 0.5,
                null
        );

        boolean[] inserted = new boolean[]{false};
        STATIC_DISPLAYS.compute(immutablePos, (k, arr) -> {
            if (arr != null) {
                for (BakedEntityInfo info : arr) {
                    if (info.entityId >= 0) {
                        return arr;
                    }
                }
            }
            inserted[0] = true;
            return new BakedEntityInfo[]{previewInfo};
        });

        if (inserted[0]) {
            PREVIEW_EXPIRATIONS.put(immutablePos, System.currentTimeMillis() + PREVIEW_TTL_MS);
            triggerImmediateSectionRebuild(MinecraftClient.getInstance(), world, immutablePos);
        }
    }

    private static void triggerImmediateSectionRebuild(MinecraftClient client, World world, BlockPos pos) {
        if (client != null && client.worldRenderer != null && world != null && client.worldRenderer.isRenderingReady(pos)) {
            BlockState barrierState = Blocks.BARRIER.getDefaultState();
            client.worldRenderer.updateBlock(world, pos, barrierState, barrierState, 8);
            long sectionLong = ChunkSectionPos.asLong(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4);
            SECTION_LAST_REBUILD.put(sectionLong, System.currentTimeMillis());
            PENDING_SECTION_REBUILDS.remove(sectionLong);
        } else {
            markSectionDirty(pos);
        }
    }

    public static Box getCachedBox(DisplayEntity.ItemDisplayEntity display) {
        int id = display.getId();
        BoxCacheEntry entry = BOX_CACHE.computeIfAbsent(id, k -> new BoxCacheEntry());

        boolean posChanged = entry.x != display.getX() || entry.y != display.getY() || entry.z != display.getZ()
                || entry.yaw != display.getYaw() || entry.pitch != display.getPitch();

        boolean stateChanged = entry.renderState != display.getRenderState() || entry.data != display.getData();

        if (stateChanged || posChanged || entry.cachedBox == null) {
            entry.cachedBox = HitboxUtils.calculateDisplayBox(display);
            entry.x = display.getX();
            entry.y = display.getY();
            entry.z = display.getZ();
            entry.yaw = display.getYaw();
            entry.pitch = display.getPitch();
            entry.renderState = display.getRenderState();
            entry.data = display.getData();
        }

        return entry.cachedBox;
    }

    public static boolean shouldHideEntity(DisplayEntity.ItemDisplayEntity display) {
        if (CONFIG == null || CONFIG.itemDisplayBaking == null || !CONFIG.itemDisplayBaking.enabled) {
            return false;
        }
        if (!CONFIG.itemDisplayBaking.hideBakeableEntities) {
            return false;
        }
        if (display instanceof IBakedDisplay baked) {
            return baked.skyblockm$isBaked() || baked.skyblockm$isPendingBake();
        }
        return false;
    }

    public static void invalidateCache(DisplayEntity.ItemDisplayEntity display) {
        if (display != null) {
            int id = display.getId();
            BOX_CACHE.remove(id);
            ENTITY_STATES.remove(id);
        }
    }

    public static void updateEntity(DisplayEntity.ItemDisplayEntity display) {
        if (CONFIG == null || CONFIG.itemDisplayBaking == null || !CONFIG.itemDisplayBaking.enabled) {
            return;
        }
        World world = getEntityWorldCompat(display);
        if (world == null) {
            return;
        }

        int entityId = display.getId();
        BlockPos entityPos = display.getBlockPos();
        double x = display.getX();
        double y = display.getY();
        double z = display.getZ();
        float yaw = display.getYaw();
        float pitch = display.getPitch();
        var rs = display.getRenderState();
        var d = display.getData();
        long gen = WORKER.getGeneration();

        // Fast O(1) fingerprint check: skips unchanged baked, pending, AND non-bakeable entities in ~50 ns
        EntityState state = ENTITY_STATES.get(entityId);
        if (state != null && state.matches(entityPos, x, y, z, yaw, pitch, rs, d, gen)) {
            byte status = state.status;
            if (status == STATE_NOT_BAKEABLE) {
                if (state.rejectReason != REASON_NO_BARRIER || System.currentTimeMillis() < state.nextRetryMs) {
                    return;
                }
            }
            if (status == STATE_PENDING) {
                if (display instanceof IBakedDisplay baked) {
                    baked.skyblockm$setPendingBake(true);
                }
                setRenderHidden(world, display, true);
                return;
            }
            if (status == STATE_BAKED) {
                if (display instanceof IBakedDisplay baked) {
                    baked.skyblockm$setBaked(true);
                    baked.skyblockm$setPendingBake(false);
                }
                setRenderHidden(world, display, true);
                PENDING_TICK_SUPPRESS.offer(entityId);
                if (PENDING_CULLED_ENTITIES.contains(entityId)) {
                    boolean canUseEntityCulling = CONFIG.itemDisplayBaking.mode != ItemDisplayBakingConfig.BakingMode.CLASSIC
                            && CONFIG.itemDisplayBaking.entityCullingIntegration
                            && !CONFIG.itemDisplayBaking.hideBakeableEntities;
                    if (canUseEntityCulling && EntityCullingCompat.isCulledOrOutOfCamera(display)) {
                        return;
                    }
                    PENDING_CULLED_ENTITIES.remove(entityId);
                    markSectionDirty(state.anchorPos != null ? state.anchorPos : entityPos);
                }
                return;
            }
        }

        // Fast O(1) main-thread pre-filter with diagnostic reason
        byte preReject = REASON_NONE;
        BlockPos anchorPos = null;
        if (rs != null && rs.billboardConstraints() != DisplayEntity.BillboardMode.FIXED) {
            preReject = REASON_BILLBOARD;
        } else if (d == null || d.itemStack().isEmpty()) {
            preReject = REASON_EMPTY_ITEM;
        } else if (!CONFIG.itemDisplayBaking.bakeTranslucent && isTranslucentBlockItem(d.itemStack())) {
            preReject = REASON_TRANSLUCENT_DISABLED;
        } else {
            anchorPos = findBarrierAnchor(world, entityPos);
            if (anchorPos == null) {
                preReject = REASON_NO_BARRIER;
            }
        }

        if (preReject != REASON_NONE) {
            WORKER.cancel(entityId);
            EntityState newState = (state != null) ? state : new EntityState();
            newState.update(STATE_NOT_BAKEABLE, preReject, gen, entityPos.toImmutable(), null, x, y, z, yaw, pitch, rs, d);
            ENTITY_STATES.put(entityId, newState);

            if (display instanceof IBakedDisplay baked) {
                baked.skyblockm$setPendingBake(false);
                if (baked.skyblockm$isBaked()) {
                    removeBakedGeometryOnly(entityId, entityPos, display, world);
                } else {
                    setRenderHidden(world, display, false);
                }
            }
            return;
        }

        AffineTransformation affine = null;
        if (rs != null) {
            try {
                affine = rs.transformation().interpolate(1.0f);
            } catch (Exception ignored) {}
        }

        BlockPos immutableEntityPos = entityPos.toImmutable();
        BlockPos immutableAnchorPos = anchorPos.toImmutable();
        EntityState newState = (state != null) ? state : new EntityState();
        newState.update(STATE_PENDING, REASON_NONE, gen, immutableEntityPos, immutableAnchorPos, x, y, z, yaw, pitch, rs, d);
        ENTITY_STATES.put(entityId, newState);

        // Immediately hide entity while queued for baking to prevent massive FPS drops on large islands
        if (display instanceof IBakedDisplay baked) {
            baked.skyblockm$setPendingBake(true);
        }
        setRenderHidden(world, display, true);

        EntityBakeSnapshot snapshot = new EntityBakeSnapshot(
                gen,
                entityId,
                immutableEntityPos,
                immutableAnchorPos,
                x, y, z,
                yaw, pitch,
                d.itemStack().copy(),
                d.itemTransform(),
                affine,
                rs,
                d,
                CONFIG.itemDisplayBaking.maxBakeSize,
                CONFIG.itemDisplayBaking.bakeTranslucent
        );

        boolean fastSync = !CONFIG.itemDisplayBaking.asyncBaking;
        if (!fastSync && !WORKER.hasPendingWork() && SYNC_BAKES_THIS_TICK < MAX_SYNC_BAKES_PER_TICK) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.player != null) {
                double dx = x - mc.player.getX();
                double dy = y - mc.player.getY();
                double dz = z - mc.player.getZ();
                if (dx * dx + dy * dy + dz * dz <= 144.0) {
                    fastSync = true;
                    SYNC_BAKES_THIS_TICK++;
                }
            }
        }

        if (fastSync) {
            BakeResult result = bakeSnapshot(snapshot);
            if (result != null) {
                commitBakeResult(MinecraftClient.getInstance(), result, display, false, true);
            }
        } else {
            WORKER.enqueue(entityId, snapshot);
        }
    }

    private static void commitBakeResult(MinecraftClient client, BakeResult result, DisplayEntity.ItemDisplayEntity knownDisplay, boolean safeToMutateEntityList, boolean immediateRebuild) {
        if (result == null || result.generation != WORKER.getGeneration()) {
            return;
        }

        EntityState state = ENTITY_STATES.get(result.entityId);
        if (state == null
                || state.status != STATE_PENDING
                || state.generation != result.generation
                || !Objects.equals(state.entityPos, result.entityPos)
                || state.x != result.x || state.y != result.y || state.z != result.z
                || state.yaw != result.yaw || state.pitch != result.pitch
                || state.renderState != result.sourceRenderState
                || state.data != result.sourceData) {
            return;
        }

        DisplayEntity.ItemDisplayEntity display = knownDisplay;
        World world = null;
        if (display == null) {
            if (client == null || client.world == null) {
                return;
            }
            world = client.world;
            Entity e = client.world.getEntityById(result.entityId);
            if (e instanceof DisplayEntity.ItemDisplayEntity itemDisplay && !itemDisplay.isRemoved()) {
                display = itemDisplay;
            } else {
                ENTITY_STATES.remove(result.entityId);
                return;
            }
        } else {
            if (display.isRemoved()) {
                ENTITY_STATES.remove(result.entityId);
                return;
            }
            world = getEntityWorldCompat(display);
        }

        if (result.worldBox != null) {
            BoxCacheEntry boxEntry = BOX_CACHE.computeIfAbsent(result.entityId, k -> new BoxCacheEntry());
            boxEntry.cachedBox = result.worldBox;
            boxEntry.x = result.x;
            boxEntry.y = result.y;
            boxEntry.z = result.z;
            boxEntry.yaw = result.yaw;
            boxEntry.pitch = result.pitch;
            boxEntry.renderState = result.sourceRenderState;
            boxEntry.data = result.sourceData;
        }

        if (!result.bakeable || result.bakedInfo == null) {
            state.status = STATE_NOT_BAKEABLE;
            state.rejectReason = result.rejectReason;
            if (display instanceof IBakedDisplay baked) {
                baked.skyblockm$setPendingBake(false);
                if (baked.skyblockm$isBaked()) {
                    removeBakedGeometryOnly(result.entityId, result.anchorPos, display, world);
                } else {
                    setRenderHidden(world, display, false);
                }
            }
            return;
        }

        BakedEntityInfo newInfo = result.bakedInfo;
        BlockPos oldAnchor = ENTITY_ID_TO_POS.get(result.entityId);
        if (oldAnchor != null && !oldAnchor.equals(result.anchorPos)) {
            if (removeFromStaticDisplays(oldAnchor, result.entityId)) {
                markSectionDirty(oldAnchor);
            }
        }

        boolean geometryChanged = upsertStaticDisplay(result.anchorPos, newInfo);
        ENTITY_ID_TO_POS.put(result.entityId, result.anchorPos);
        state.status = STATE_BAKED;
        state.rejectReason = REASON_NONE;

        if (display instanceof IBakedDisplay baked) {
            baked.skyblockm$setBaked(true);
            baked.skyblockm$setPendingBake(false);
        }
        setRenderHidden(world, display, true);
        if (safeToMutateEntityList) {
            setTickSuppressedNow(world, display, true);
        } else {
            PENDING_TICK_SUPPRESS.offer(result.entityId);
        }

        boolean canUseEntityCulling = CONFIG != null && CONFIG.itemDisplayBaking != null
                && CONFIG.itemDisplayBaking.mode != ItemDisplayBakingConfig.BakingMode.CLASSIC
                && CONFIG.itemDisplayBaking.entityCullingIntegration
                && !CONFIG.itemDisplayBaking.hideBakeableEntities;

        if (!geometryChanged) {
            if (PENDING_CULLED_ENTITIES.contains(result.entityId)) {
                if (canUseEntityCulling && EntityCullingCompat.isCulledOrOutOfCamera(display)) {
                    return;
                }
                PENDING_CULLED_ENTITIES.remove(result.entityId);
                markSectionDirty(result.anchorPos);
            }
            return;
        }

        if (canUseEntityCulling && EntityCullingCompat.isCulledOrOutOfCamera(display)) {
            PENDING_CULLED_ENTITIES.add(result.entityId);
            return;
        }
        PENDING_CULLED_ENTITIES.remove(result.entityId);
        boolean isClassic = CONFIG == null || CONFIG.itemDisplayBaking == null
                || CONFIG.itemDisplayBaking.mode == ItemDisplayBakingConfig.BakingMode.CLASSIC;
        if (immediateRebuild && isClassic) {
            triggerImmediateSectionRebuild(client, world, result.anchorPos);
        } else {
            markSectionDirty(result.anchorPos);
        }
    }

    private static void removeBakedGeometryOnly(int entityId, BlockPos fallbackPos, DisplayEntity.ItemDisplayEntity display, World world) {
        if (display instanceof IBakedDisplay baked) {
            baked.skyblockm$setBaked(false);
            baked.skyblockm$setPendingBake(false);
        }
        if (display != null && world != null) {
            setRenderHidden(world, display, false);
            PENDING_TICK_SUPPRESS.offer(entityId); // will restore tick when drained outside entityList.forEach
        }
        PENDING_CULLED_ENTITIES.remove(entityId);
        BlockPos pos = ENTITY_ID_TO_POS.remove(entityId);
        if (pos == null) {
            pos = fallbackPos;
        }
        if (pos != null && removeFromStaticDisplays(pos, entityId)) {
            markSectionDirty(pos);
        }
    }

    public static void markSectionDirty(BlockPos pos) {
        if (CONFIG == null || CONFIG.itemDisplayBaking == null) return;
        int cx = pos.getX() >> 4;
        int cy = pos.getY() >> 4;
        int cz = pos.getZ() >> 4;
        long sectionLong = ChunkSectionPos.asLong(cx, cy, cz);

        boolean isClassic = CONFIG.itemDisplayBaking.mode == ItemDisplayBakingConfig.BakingMode.CLASSIC;
        if (isClassic) {
            PENDING_SECTION_REBUILDS.put(sectionLong, System.currentTimeMillis());
            return;
        }

        long now = System.currentTimeMillis();
        long settleDelayMs = Math.max(50, (long) (CONFIG.itemDisplayBaking.chunkSettleTime * 1000.0));
        long cooldownMs = Math.max(0, (long) (CONFIG.itemDisplayBaking.chunkRebuildCooldown * 1000.0));

        long lastRebuild = SECTION_LAST_REBUILD.getOrDefault(sectionLong, 0L);
        long targetTime = Math.max(now + settleDelayMs, lastRebuild + cooldownMs);

        Long existingTarget = PENDING_SECTION_REBUILDS.get(sectionLong);
        if (existingTarget != null) {
            targetTime = Math.max(targetTime, existingTarget);
        }

        PENDING_SECTION_REBUILDS.put(sectionLong, targetTime);
    }

    public static void removeEntity(DisplayEntity.ItemDisplayEntity display) {
        int id = display.getId();
        WORKER.cancel(id);
        ENTITY_STATES.remove(id);
        BOX_CACHE.remove(id);
        removeBakedGeometryOnly(id, display.getBlockPos(), display, getEntityWorldCompat(display));
    }

    public static void removeEntityById(int entityId) {
        WORKER.cancel(entityId);
        ENTITY_STATES.remove(entityId);
        PENDING_CULLED_ENTITIES.remove(entityId);
        BOX_CACHE.remove(entityId);
        BlockPos pos = ENTITY_ID_TO_POS.remove(entityId);
        if (pos == null) {
            return;
        }
        if (removeFromStaticDisplays(pos, entityId)) {
            markSectionDirty(pos);
        }
    }

    public static void onEntityRemoved(DisplayEntity.ItemDisplayEntity display) {
        removeEntity(display);
    }

    public static void onEntityDataChanged(DisplayEntity.ItemDisplayEntity display) {
        if (display == null) return;
        int id = display.getId();
        WORKER.cancel(id);
        ENTITY_STATES.remove(id);
        BOX_CACHE.remove(id);
        if (display instanceof IBakedDisplay baked && (baked.skyblockm$isBaked() || baked.skyblockm$isPendingBake())) {
            // Wake the entity up for one native DisplayEntity.tick() so vanilla refreshes BOTH
            // renderProperties (transformation/rotation/scale) and data (ItemStack) after the full
            // packet finishes applying, without flickering or removing existing baked geometry yet.
            baked.skyblockm$setPendingBake(true);
            PENDING_TICK_SUPPRESS.offer(id);
        }
    }

    public static void onEntityTransformChanged(DisplayEntity.ItemDisplayEntity display) {
        if (display == null) return;
        int id = display.getId();
        EntityState state = ENTITY_STATES.get(id);
        if (state != null) {
            if (Math.abs(MathHelper.wrapDegrees(state.yaw - display.getYaw())) <= 0.05f
                    && Math.abs(MathHelper.wrapDegrees(state.pitch - display.getPitch())) <= 0.05f) {
                return;
            }
            onEntityDataChanged(display);
        } else if (display instanceof IBakedDisplay baked && (baked.skyblockm$isBaked() || baked.skyblockm$isPendingBake())) {
            onEntityDataChanged(display);
        }
    }

    public static void onBlockChanged(BlockPos pos, BlockState newState) {
        if (newState.isOf(Blocks.BARRIER)) {
            // Wake up any displays at pos OR in hollow cavities above/adjacent to this barrier (up to y+2)
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.world != null) {
                Box wakeBox = new Box(
                        pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1,
                        pos.getX() + 2, pos.getY() + 3, pos.getZ() + 2
                );
                List<DisplayEntity.ItemDisplayEntity> entities = client.world.getEntitiesByClass(
                        DisplayEntity.ItemDisplayEntity.class, wakeBox, e -> true
                );
                for (DisplayEntity.ItemDisplayEntity display : entities) {
                    ENTITY_STATES.remove(display.getId());
                }
            }
            return;
        }

        PREVIEW_EXPIRATIONS.remove(pos);
        BakedEntityInfo[] removed = STATIC_DISPLAYS.remove(pos);
        if (removed != null && removed.length > 0) {
            MinecraftClient client = MinecraftClient.getInstance();
            for (BakedEntityInfo info : removed) {
                if (info.entityId < 0) continue;
                WORKER.cancel(info.entityId);
                ENTITY_ID_TO_POS.remove(info.entityId);
                ENTITY_STATES.remove(info.entityId);
                PENDING_CULLED_ENTITIES.remove(info.entityId);
                if (client != null && client.world != null) {
                    Entity e = client.world.getEntityById(info.entityId);
                    if (e instanceof IBakedDisplay baked) {
                        baked.skyblockm$setBaked(false);
                        baked.skyblockm$setPendingBake(false);
                        setRenderHidden(client.world, e, false);
                        PENDING_TICK_SUPPRESS.offer(info.entityId);
                    }
                }
            }
            markSectionDirty(pos);
        }
    }

    public static void fullRebuildSection(int cx, int cy, int cz) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.worldRenderer == null) return;

        STATIC_DISPLAYS.keySet().removeIf(pos -> (pos.getX() >> 4) == cx && (pos.getY() >> 4) == cy && (pos.getZ() >> 4) == cz);

        Box sectionBox = new Box(cx << 4, cy << 4, cz << 4, (cx + 1) << 4, (cy + 1) << 4, (cz + 1) << 4);
        List<DisplayEntity.ItemDisplayEntity> entities = client.world.getEntitiesByClass(
                DisplayEntity.ItemDisplayEntity.class, sectionBox, e -> true
        );

        for (DisplayEntity.ItemDisplayEntity display : entities) {
            int id = display.getId();
            WORKER.cancel(id);
            ENTITY_STATES.remove(id);
            ENTITY_ID_TO_POS.remove(id);
            PENDING_CULLED_ENTITIES.remove(id);
            if (display instanceof IBakedDisplay baked) {
                baked.skyblockm$setBaked(false);
                baked.skyblockm$setPendingBake(false);
            }
            setRenderHidden(client.world, display, false);
            setTickSuppressedNow(client.world, display, false);
        }

        for (DisplayEntity.ItemDisplayEntity display : entities) {
            updateEntity(display);
        }

        boolean isAsync = CONFIG != null && CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.asyncBaking;
        if (!isAsync || entities.isEmpty()) {
            long sectionLong = ChunkSectionPos.asLong(cx, cy, cz);
            int bx = (cx << 4) + 8;
            int by = (cy << 4) + 8;
            int bz = (cz << 4) + 8;
            client.worldRenderer.scheduleBlockRenders(bx, by, bz, bx, by, bz);
            SECTION_LAST_REBUILD.put(sectionLong, System.currentTimeMillis());
            PENDING_SECTION_REBUILDS.remove(sectionLong);
        }
    }

    private static void restoreAllEntitiesInWorld(MinecraftClient client) {
        if (client == null || client.world == null) return;
        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof IBakedDisplay baked) {
                if (baked.skyblockm$isBaked() || baked.skyblockm$isPendingBake()) {
                    baked.skyblockm$setBaked(false);
                    baked.skyblockm$setPendingBake(false);
                }
                setRenderHidden(client.world, entity, false);
                setTickSuppressedNow(client.world, entity, false);
            }
        }
    }

    public static void tickRebuilds() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.worldRenderer == null) return;

        boolean nowEnabled = CONFIG != null && CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.enabled;
        boolean nowBakeTranslucent = CONFIG != null && CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.bakeTranslucent;

        // Detect config toggle of enabled / bakeTranslucent at runtime
        if (LAST_ENABLED_STATE && !nowEnabled) {
            clear();
            restoreAllEntitiesInWorld(client);
            client.worldRenderer.reload();
        } else if (!LAST_ENABLED_STATE && nowEnabled) {
            onChunkReload();
        } else if (nowEnabled && LAST_BAKE_TRANSLUCENT_STATE != nowBakeTranslucent) {
            onChunkReload();
        }
        LAST_ENABLED_STATE = nowEnabled;
        LAST_BAKE_TRANSLUCENT_STATE = nowBakeTranslucent;

        if (!nowEnabled) return;

        SYNC_BAKES_THIS_TICK = 0;

        // 1. Apply deferred entityList tick suppression/restoration safely OUTSIDE ClientWorld.tickEntities()
        if (!PENDING_TICK_SUPPRESS.isEmpty() && client.world != null) {
            Integer entityId;
            while ((entityId = PENDING_TICK_SUPPRESS.poll()) != null) {
                Entity entity = client.world.getEntityById(entityId);
                if (entity instanceof IBakedDisplay baked) {
                    boolean suppress = baked.skyblockm$isBaked() && !baked.skyblockm$isPendingBake();
                    setTickSuppressedNow(client.world, entity, suppress);
                }
            }
        }

        // 2. Drain completed async baking results with a strict main-thread time budget
        WORKER.drainCompleted(COMMIT_BUDGET_NANOS, result -> commitBakeResult(client, result, null, true, false));

        long now = System.currentTimeMillis();

        // 2b. Expire any client-side placement previews whose server ItemDisplayEntity never arrived
        if (!PREVIEW_EXPIRATIONS.isEmpty()) {
            var it = PREVIEW_EXPIRATIONS.entrySet().iterator();
            while (it.hasNext()) {
                var entry = it.next();
                if (now >= entry.getValue()) {
                    BlockPos pos = entry.getKey();
                    it.remove();
                    boolean[] removedPreview = new boolean[]{false};
                    STATIC_DISPLAYS.computeIfPresent(pos, (k, arr) -> {
                        int realCount = 0;
                        for (BakedEntityInfo info : arr) {
                            if (info.entityId >= 0) realCount++;
                        }
                        if (realCount == arr.length) return arr;
                        removedPreview[0] = true;
                        if (realCount == 0) return null;
                        BakedEntityInfo[] cleaned = new BakedEntityInfo[realCount];
                        int dst = 0;
                        for (BakedEntityInfo info : arr) {
                            if (info.entityId >= 0) cleaned[dst++] = info;
                        }
                        return cleaned;
                    });
                    if (removedPreview[0]) {
                        markSectionDirty(pos);
                    }
                }
            }
        }

        // 3. Optional periodic rebuild of player's chunk
        if (CONFIG.itemDisplayBaking.playerChunkRebuildInterval > 0 && client.player != null && client.world != null) {
            long intervalMs = (long) (CONFIG.itemDisplayBaking.playerChunkRebuildInterval * 1000.0);
            if (now - LAST_PLAYER_CHUNK_REBUILD >= intervalMs) {
                LAST_PLAYER_CHUNK_REBUILD = now;
                int px = ((int) Math.floor(client.player.getX())) >> 4;
                int py = ((int) Math.floor(client.player.getY())) >> 4;
                int pz = ((int) Math.floor(client.player.getZ())) >> 4;
                int minY = client.world.getBottomY() >> 4;
                int maxY = (client.world.getBottomY() + client.world.getHeight()) >> 4;
                for (int dy = -1; dy <= 1; dy++) {
                    int cy = py + dy;
                    if (cy >= minY && cy <= maxY) {
                        fullRebuildSection(px, cy, pz);
                    }
                }
            }
        }

        // 4. Re-check culled entities that entered view
        if (!PENDING_CULLED_ENTITIES.isEmpty() && client.world != null) {
            var culledIterator = PENDING_CULLED_ENTITIES.iterator();
            while (culledIterator.hasNext()) {
                int id = culledIterator.next();
                Entity entity = client.world.getEntityById(id);
                if (entity instanceof DisplayEntity.ItemDisplayEntity display) {
                    if (display.isRemoved()) {
                        culledIterator.remove();
                    } else if (!CONFIG.itemDisplayBaking.entityCullingIntegration
                            || !EntityCullingCompat.isCulledOrOutOfCamera(display)) {
                        culledIterator.remove();
                        BlockPos pos = ENTITY_ID_TO_POS.get(id);
                        if (pos == null) pos = display.getBlockPos();
                        markSectionDirty(pos);
                    }
                } else {
                    culledIterator.remove();
                }
            }
        }

        if (PENDING_SECTION_REBUILDS.isEmpty()) return;

        List<Long> readySections = new ArrayList<>();
        for (var entry : PENDING_SECTION_REBUILDS.entrySet()) {
            if (now >= entry.getValue()) {
                readySections.add(entry.getKey());
            }
        }
        if (readySections.isEmpty()) return;

        if (client.player != null && readySections.size() > 1) {
            int px = ((int) Math.floor(client.player.getX())) >> 4;
            int py = ((int) Math.floor(client.player.getY())) >> 4;
            int pz = ((int) Math.floor(client.player.getZ())) >> 4;

            readySections.sort((s1, s2) -> {
                int x1 = ChunkSectionPos.unpackX(s1) - px;
                int y1 = ChunkSectionPos.unpackY(s1) - py;
                int z1 = ChunkSectionPos.unpackZ(s1) - pz;
                long dist1 = (long) x1 * x1 + (long) y1 * y1 + (long) z1 * z1;

                int x2 = ChunkSectionPos.unpackX(s2) - px;
                int y2 = ChunkSectionPos.unpackY(s2) - py;
                int z2 = ChunkSectionPos.unpackZ(s2) - pz;
                long dist2 = (long) x2 * x2 + (long) y2 * y2 + (long) z2 * z2;

                return Long.compare(dist1, dist2);
            });
        }

        int processed = 0;
        int maxPerFrame = Math.max(1, CONFIG.itemDisplayBaking.maxRebuildsPerFrame);
        int minSectionY = client.world != null ? (client.world.getBottomY() >> 4) : Integer.MIN_VALUE;
        int maxSectionY = client.world != null ? ((client.world.getBottomY() + client.world.getHeight() - 1) >> 4) : Integer.MAX_VALUE;
        BlockPos.Mutable sectionCenter = new BlockPos.Mutable();

        for (long sectionLong : readySections) {
            if (processed >= maxPerFrame) break;

            int cx = ChunkSectionPos.unpackX(sectionLong);
            int cy = ChunkSectionPos.unpackY(sectionLong);
            int cz = ChunkSectionPos.unpackZ(sectionLong);

            if (client.world != null) {
                if (cy < minSectionY || cy > maxSectionY || !client.world.getChunkManager().isChunkLoaded(cx, cz)) {
                    PENDING_SECTION_REBUILDS.remove(sectionLong);
                    continue;
                }
            }

            int bx = (cx << 4) + 8;
            int by = (cy << 4) + 8;
            int bz = (cz << 4) + 8;
            sectionCenter.set(bx, by, bz);

            // Critical for Sodium (and vanilla): RenderSectionManager.scheduleRebuild silently drops
            // rebuild requests when RenderSection == null or !section.isBuilt() (e.g. while initial
            // chunk build is still in flight using pre-bake empty STATIC_DISPLAYS).
            // Defer this section until it finishes its initial build so the rebuild is guaranteed to run.
            if (!client.worldRenderer.isRenderingReady(sectionCenter)) {
                PENDING_SECTION_REBUILDS.put(sectionLong, now + 100L);
                continue;
            }

            client.worldRenderer.scheduleBlockRenders(bx, by, bz, bx, by, bz);
            SECTION_LAST_REBUILD.put(sectionLong, now);
            PENDING_SECTION_REBUILDS.remove(sectionLong);

            if (!PENDING_CULLED_ENTITIES.isEmpty()) {
                PENDING_CULLED_ENTITIES.removeIf(id -> {
                    BlockPos p = ENTITY_ID_TO_POS.get(id);
                    if (p != null) {
                        return (p.getX() >> 4) == cx && (p.getY() >> 4) == cy && (p.getZ() >> 4) == cz;
                    }
                    return false;
                });
            }

            processed++;
        }
    }

    public static void clear() {
        WORKER.resetGeneration();
        STATIC_DISPLAYS.clear();
        ENTITY_ID_TO_POS.clear();
        PENDING_CULLED_ENTITIES.clear();
        BOX_CACHE.clear();
        ENTITY_STATES.clear();
        MODEL_CACHE.clear();
        PENDING_SECTION_REBUILDS.clear();
        SECTION_LAST_REBUILD.clear();
        PENDING_TICK_SUPPRESS.clear();
        PREVIEW_EXPIRATIONS.clear();
        SYNC_BAKES_THIS_TICK = 0;
        LAST_PLAYER_CHUNK_REBUILD = 0L;
        ModelBoundsCache.clear();
        SpriteTranslucencyCache.clear();
    }

    public static void onChunkReload() {
        clear();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.world != null) {
            for (Entity entity : client.world.getEntities()) {
                if (entity instanceof IBakedDisplay baked) {
                    baked.skyblockm$setBaked(false);
                    baked.skyblockm$setPendingBake(false);
                    setRenderHidden(client.world, entity, false);
                    setTickSuppressedNow(client.world, entity, false);
                }
                if (entity instanceof DisplayEntity.ItemDisplayEntity display) {
                    updateEntity(display);
                }
            }
        }
    }

    public static void onResourceReload() {
        clear();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.world != null) {
            restoreAllEntitiesInWorld(client);
            if (client.worldRenderer != null) {
                client.worldRenderer.reload();
            }
        }
    }

    public static BakedEntityInfo[] getStaticDisplaysAt(BlockPos pos) {
        return STATIC_DISPLAYS.get(pos);
    }

    public static boolean isBaked(DisplayEntity.ItemDisplayEntity display) {
        if (display instanceof IBakedDisplay baked) {
            return baked.skyblockm$isBaked();
        }
        return false;
    }

    private static String reasonName(byte reason) {
        return switch (reason) {
            case REASON_NO_BARRIER -> "no_barrier";
            case REASON_BILLBOARD -> "billboard";
            case REASON_EMPTY_ITEM -> "empty_item";
            case REASON_TRANSLUCENT_DISABLED -> "translucent_disabled";
            case REASON_SPECIAL_OR_EMPTY_MODEL -> "special_or_empty_model";
            case REASON_TOO_LARGE -> "too_large";
            case REASON_TRANSLUCENT_MULTIBLOCK -> "translucent_multiblock";
            default -> "other";
        };
    }

    /**
     * Generates a concise breakdown of all entities in the world and why any
     * ItemDisplayEntity instances are not baked (used by /sbm_baking_stats).
     */
    public static List<String> buildDiagnosticsReport() {
        List<String> lines = new ArrayList<>();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null) {
            lines.add("§cМир не загружен.");
            return lines;
        }

        int totalEntities = 0;
        int totalDisplays = 0;
        int bakedDisplays = 0;
        int pendingDisplays = 0;
        int unbakedDisplays = 0;
        int otherEntities = 0;
        Map<String, Integer> otherTypes = new HashMap<>();
        Map<String, Integer> rejectReasons = new HashMap<>();
        Map<String, Integer> unbakedDetails = new HashMap<>();

        for (Entity entity : client.world.getEntities()) {
            totalEntities++;
            if (entity instanceof DisplayEntity.ItemDisplayEntity display) {
                totalDisplays++;
                if (display instanceof IBakedDisplay baked && baked.skyblockm$isBaked()) {
                    bakedDisplays++;
                } else if (display instanceof IBakedDisplay baked && baked.skyblockm$isPendingBake()) {
                    pendingDisplays++;
                } else {
                    unbakedDisplays++;
                    EntityState st = ENTITY_STATES.get(display.getId());
                    String reason = st != null ? reasonName(st.rejectReason) : "untracked";
                    rejectReasons.merge(reason, 1, Integer::sum);

                    String itemId = "empty";
                    var d = display.getData();
                    if (d != null && !d.itemStack().isEmpty()) {
                        itemId = Registries.ITEM.getId(d.itemStack().getItem()).getPath();
                    }
                    String blockId = Registries.BLOCK.getId(client.world.getBlockState(display.getBlockPos()).getBlock()).getPath();
                    String detailKey = reason + " (" + itemId + " @ " + blockId + ")";
                    unbakedDetails.merge(detailKey, 1, Integer::sum);
                }
            } else {
                otherEntities++;
                String typeId = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
                otherTypes.merge(typeId, 1, Integer::sum);
            }
        }

        lines.add("§6=== SkyBlockM Baking Stats ===");
        lines.add("§7Всего сущностей: §f" + totalEntities + " §7(ItemDisplay: §f" + totalDisplays + "§7, прочие: §f" + otherEntities + "§7)");
        lines.add("§aЗапечено: §f" + bakedDisplays + " §e| В очереди: §f" + pendingDisplays + " §c| Не запечено: §f" + unbakedDisplays);
        lines.add("§7Кэш моделей: §f" + MODEL_CACHE.size() + " §7| Якорей-блоков: §f" + STATIC_DISPLAYS.size()
                + " §7| Очередь секций: §f" + PENDING_SECTION_REBUILDS.size());

        if (!rejectReasons.isEmpty()) {
            lines.add("§eПричины отказа ItemDisplay:");
            rejectReasons.entrySet().stream()
                    .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                    .forEach(e -> lines.add("  §7- §f" + e.getKey() + "§7: §c" + e.getValue()));
        }

        if (!unbakedDetails.isEmpty()) {
            lines.add("§eТоп-8 незапечённых ItemDisplay (причина / предмет @ блок):");
            unbakedDetails.entrySet().stream()
                    .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                    .limit(8)
                    .forEach(e -> lines.add("  §7- §f" + e.getKey() + "§7: §c" + e.getValue()));
        }

        if (!otherTypes.isEmpty()) {
            lines.add("§bТоп-5 прочих сущностей:");
            otherTypes.entrySet().stream()
                    .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                    .limit(5)
                    .forEach(e -> lines.add("  §7- §f" + e.getKey() + "§7: §b" + e.getValue()));
        }

        return lines;
    }

    /**
     * Inspects nearby ItemDisplayEntity instances (within 8 blocks) focusing on multiblocks / translucent / paper models.
     */
    public static List<String> buildInspectNearbyReport() {
        List<String> lines = new ArrayList<>();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null) {
            lines.add("§cМир не загружен.");
            return lines;
        }

        Box searchBox = client.player.getBoundingBox().expand(8.0);
        List<DisplayEntity.ItemDisplayEntity> nearby = client.world.getEntitiesByClass(
                DisplayEntity.ItemDisplayEntity.class, searchBox, e -> true
        );
        lines.add("§6=== Nearby ItemDisplays (r=8): " + nearby.size() + " ===");

        int printed = 0;
        for (DisplayEntity.ItemDisplayEntity display : nearby) {
            var d = display.getData();
            if (d == null || d.itemStack().isEmpty()) continue;
            String itemPath = Registries.ITEM.getId(d.itemStack().getItem()).getPath();
            ResolvedItemModel resolved = getOrResolveModel(d.itemStack(), d.itemTransform());

            String firstSprite = "none";
            boolean spriteExtOk = false;
            boolean spriteSemi = false;
            if (resolved.layers.length > 0 && resolved.layers[0].quads.length > 0) {
                BakedQuad q0 = resolved.layers[0].quads[0];
                //? if >=1.21.8 {
                Sprite sp = q0.sprite();
                //?} else {
                /*Sprite sp = q0.getSprite();
                *///?}
                if (sp != null && sp.getContents() != null) {
                    firstSprite = sp.getContents().getId().toString();
                    spriteExtOk = sp.getContents() instanceof despairscent.skyblockm.tweaks.mixininner.ISpriteContentsExt;
                    spriteSemi = SpriteTranslucencyCache.isTranslucent(sp);
                }
            }

            Box b = getCachedBox(display);
            double maxDim = b != null ? Math.max(b.maxX - b.minX, Math.max(b.maxY - b.minY, b.maxZ - b.minZ)) : 0.0;
            boolean interesting = "paper".equals(itemPath)
                    || firstSprite.contains("completed")
                    || firstSprite.contains("reactor")
                    || resolved.hasTranslucentQuads
                    || maxDim > 1.2;

            if (!interesting) continue;

            EntityState st = ENTITY_STATES.get(display.getId());
            boolean bakedFlag = display instanceof IBakedDisplay bd && bd.skyblockm$isBaked();
            boolean pendingFlag = display instanceof IBakedDisplay bd && bd.skyblockm$isPendingBake();
            BlockPos anchor = ENTITY_ID_TO_POS.get(display.getId());
            String layerStr = (resolved.layers.length > 0 && resolved.layers[0].layerIds.length > 0)
                    ? String.valueOf(resolved.layers[0].layerIds[0]) : "?";

            lines.add(String.format(
                    "§e#%d §f%s §7sp=§b%s §7ext=%s semi=%s hasTr=%s layer=%s size=%.2f baked=%s pend=%s anc=%s rsn=%s",
                    display.getId(), itemPath, firstSprite, spriteExtOk, spriteSemi,
                    resolved.hasTranslucentQuads, layerStr, maxDim, bakedFlag, pendingFlag,
                    anchor != null ? anchor.toShortString() : "null",
                    st != null ? reasonName(st.rejectReason) : "none"
            ));
            printed++;
            if (printed >= 10) {
                lines.add("§8...показаны первые 10 подходящих сущностей");
                break;
            }
        }
        if (printed == 0) {
            lines.add("§7В радиусе 8 блоков не найдено мультиблоков/полупрозрачных/paper ItemDisplay.");
        }
        return lines;
    }
}
