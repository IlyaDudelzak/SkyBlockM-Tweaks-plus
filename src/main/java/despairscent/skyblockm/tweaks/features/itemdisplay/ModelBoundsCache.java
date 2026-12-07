package despairscent.skyblockm.tweaks.features.itemdisplay;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
//? if >=1.21.8 {
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.component.ComponentChanges;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Box;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

@Environment(EnvType.CLIENT)
public class ModelBoundsCache {
    private static final int MAX_CACHE_SIZE = 4096;
    private static final Box DEFAULT_BOX = new Box(0, 0, 0, 1, 1, 1);
    private static final Box EMPTY_BOX = new Box(0, 0, 0, 0, 0, 0);
    private static final ConcurrentHashMap<BoundsKey, Box> CACHE = new ConcurrentHashMap<>();

    private static final class BoundsKey {
        final Item item;
        final ComponentChanges changes;
        final ItemDisplayContext context;
        final int hash;

        BoundsKey(Item item, ComponentChanges changes, ItemDisplayContext context) {
            this.item = item;
            this.changes = changes;
            this.context = context;
            int h = System.identityHashCode(item);
            h = 31 * h + Objects.hashCode(changes);
            h = 31 * h + Objects.hashCode(context);
            this.hash = h;
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof BoundsKey other)) return false;
            return this.item == other.item
                    && this.context == other.context
                    && Objects.equals(this.changes, other.changes);
        }
    }

    public static void clear() {
        CACHE.clear();
    }

    public static Box getBounds(ItemStack stack) {
        return getBounds(stack, ItemDisplayContext.NONE);
    }

    public static Box getBounds(ItemStack stack, ItemDisplayContext context) {
        if (stack == null || stack.isEmpty()) return EMPTY_BOX;

        ItemDisplayContext ctx = context != null ? context : ItemDisplayContext.NONE;
        BoundsKey key = new BoundsKey(stack.getItem(), stack.getComponentChanges(), ctx);
        Box cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        Box computed = DEFAULT_BOX;
        try {
            ItemRenderState state = new ItemRenderState();
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.getItemModelManager() != null) {
                client.getItemModelManager().clearAndUpdate(state, stack, ctx, null, null, 0);
                Box box = state.getModelBoundingBox();
                if (box != null) {
                    computed = box;
                }
            }
        } catch (Exception e) {
            // fallback
        }

        if (CACHE.size() >= MAX_CACHE_SIZE) {
            CACHE.clear();
        }
        CACHE.putIfAbsent(key, computed);
        return computed;
    }

    public static void putCachedBounds(ItemStack stack, ItemDisplayContext context, Box box) {
        if (stack == null || stack.isEmpty() || box == null) return;
        if (CACHE.size() >= MAX_CACHE_SIZE) {
            CACHE.clear();
        }
        ItemDisplayContext ctx = context != null ? context : ItemDisplayContext.NONE;
        CACHE.putIfAbsent(new BoundsKey(stack.getItem(), stack.getComponentChanges(), ctx), box);
    }
}
//?} else {
/*import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Environment(EnvType.CLIENT)
public class ModelBoundsCache {
    private static final Box DEFAULT_BOX = new Box(0, 0, 0, 1, 1, 1);
    private static final Box EMPTY_BOX = new Box(0, 0, 0, 0, 0, 0);
    private static final Map<BakedModel, Box> CACHE = new ConcurrentHashMap<>();

    public static void clear() {
        CACHE.clear();
    }

    public static Box getBounds(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return EMPTY_BOX;

        try {
            ItemRenderer itemRenderer = MinecraftClient.getInstance().getItemRenderer();
            BakedModel model = itemRenderer.getModel(stack, null, null, 0);
            if (model == null) return DEFAULT_BOX;

            return getBoundsForModel(model);
        } catch (Exception e) {
            // fallback
        }

        return DEFAULT_BOX;
    }

    public static Box getBoundsForModel(BakedModel model) {
        if (model == null) return DEFAULT_BOX;
        return CACHE.computeIfAbsent(model, ModelBoundsCache::computeBounds);
    }

    private static Box computeBounds(BakedModel model) {
        try {
            float minX = Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float minZ = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE;
            float maxY = -Float.MAX_VALUE;
            float maxZ = -Float.MAX_VALUE;

            Random random = Random.create(42L);
            boolean found = false;

            Direction[] dirs = new Direction[]{null, Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
            for (Direction dir : dirs) {
                List<BakedQuad> quads = model.getQuads(null, dir, random);
                if (quads == null) continue;
                for (BakedQuad quad : quads) {
                    int[] vertexData = quad.getVertexData();
                    if (vertexData == null || vertexData.length < 32) continue;
                    for (int i = 0; i < 4; i++) {
                        float x = Float.intBitsToFloat(vertexData[i * 8 + 0]);
                        float y = Float.intBitsToFloat(vertexData[i * 8 + 1]);
                        float z = Float.intBitsToFloat(vertexData[i * 8 + 2]);

                        minX = Math.min(minX, x);
                        minY = Math.min(minY, y);
                        minZ = Math.min(minZ, z);
                        maxX = Math.max(maxX, x);
                        maxY = Math.max(maxY, y);
                        maxZ = Math.max(maxZ, z);
                        found = true;
                    }
                }
            }

            if (found && minX <= maxX && minY <= maxY && minZ <= maxZ) {
                return new Box(minX, minY, minZ, maxX, maxY, maxZ);
            }
        } catch (Exception ignored) {}

        return DEFAULT_BOX;
    }
}
*///?}
