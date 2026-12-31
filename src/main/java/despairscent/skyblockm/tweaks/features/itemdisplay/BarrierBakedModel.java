package despairscent.skyblockm.tweaks.features.itemdisplay;

//? if >=1.21.8 {
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
*///?} else {
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.world.level.BlockAndTintGetter;
//?}
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

public class BarrierBakedModel extends WrapperBlockStateModel {

    //? if >=1.21.11 {
    private static final ChunkSectionLayer DEFAULT_CUTOUT_LAYER = ChunkSectionLayer.CUTOUT;
    //?} else {
    /*private static final ChunkSectionLayer DEFAULT_CUTOUT_LAYER = ChunkSectionLayer.CUTOUT_MIPPED;
    *///?}

    public BarrierBakedModel(BlockStateModel base) {
        super(base);
    }

    // Vanilla minecraft:barrier has no block model (its wrapped model is the missing purple/black cube).
    // Never expose wrapped parts via collectParts so Litematica or other vanilla model readers never render a missing cube.
    //? if >=26.1 {
    /*@Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
    }
    *///?} else {
    @Override
    public void collectParts(RandomSource random, List<BlockModelPart> output) {
    }

    @Override
    public List<BlockModelPart> collectParts(RandomSource random) {
        return Collections.emptyList();
    }
    //?}

    private static boolean isExternalSchematicView(BlockAndTintGetter blockView) {
        return blockView != null && blockView.getClass().getName().startsWith("fi.dy.masa.litematica.");
    }

    private static ChunkSectionLayer toBlockRenderLayer(byte layerId) {
        if (layerId == PreBakedQuad.LAYER_TRANSLUCENT) {
            return ChunkSectionLayer.TRANSLUCENT;
        }
        if (layerId == PreBakedQuad.LAYER_SOLID) {
            return ChunkSectionLayer.SOLID;
        }
        return DEFAULT_CUTOUT_LAYER;
    }

    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter blockView, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> cullTest) {
        if (CONFIG == null || CONFIG.itemDisplayBaking == null || !CONFIG.itemDisplayBaking.enabled) {
            return;
        }
        if (isExternalSchematicView(blockView)) {
            return;
        }

        ItemDisplayBakingManager.BakedEntityInfo[] displays = ItemDisplayBakingManager.getStaticDisplaysAt(pos);
        if (displays != null && displays.length > 0) {
            boolean emittedAny = false;

            for (int d = 0; d < displays.length; d++) {
                PreBakedQuad.PackedQuads packed = displays[d].packedQuads;
                if (packed == null || packed.count == 0) continue;

                int count = packed.count;
                var sourceQuads = packed.sourceQuads;
                float[] coords = packed.coords;
                int[] tints = packed.tintColors;
                byte[] flags = packed.flags;

                for (int q = 0; q < count; q++) {
                    byte f = flags[q];
                    byte layerId = (byte) (f & PreBakedQuad.FLAG_LAYER_MASK);
                    int base = q * PreBakedQuad.FLOATS_PER_QUAD;

                    emitter.fromBakedQuad(sourceQuads[q]);
                    //? if >=26.1 {
                    /*emitter.chunkLayer(toBlockRenderLayer(layerId));
                    *///?} else {
                    emitter.renderLayer(toBlockRenderLayer(layerId));
                    //?}
                    emitter.ambientOcclusion(TriState.FALSE);

                    emitter.pos(0, coords[base],     coords[base + 1],  coords[base + 2]);
                    emitter.pos(1, coords[base + 3], coords[base + 4],  coords[base + 5]);
                    emitter.pos(2, coords[base + 6], coords[base + 7],  coords[base + 8]);
                    emitter.pos(3, coords[base + 9], coords[base + 10], coords[base + 11]);

                    if ((f & PreBakedQuad.FLAG_FLIP_WINDING) != 0) {
                        float u1 = emitter.u(1), v1 = emitter.v(1);
                        emitter.uv(1, emitter.u(3), emitter.v(3));
                        emitter.uv(3, u1, v1);

                        int c1 = emitter.color(1);
                        emitter.color(1, emitter.color(3));
                        emitter.color(3, c1);

                        int l1 = emitter.lightmap(1);
                        emitter.lightmap(1, emitter.lightmap(3));
                        emitter.lightmap(3, l1);
                    }

                    emitter.nominalFace(null);
                    if ((f & PreBakedQuad.FLAG_HAS_NORMAL) != 0) {
                        float nx = coords[base + 12];
                        float ny = coords[base + 13];
                        float nz = coords[base + 14];
                        emitter.normal(0, nx, ny, nz);
                        emitter.normal(1, nx, ny, nz);
                        emitter.normal(2, nx, ny, nz);
                        emitter.normal(3, nx, ny, nz);
                    }

                    if (tints != null) {
                        int itemColor = tints[q];
                        if (itemColor != -1) {
                            int ta = (itemColor >> 24) & 0xFF;
                            int tr = (itemColor >> 16) & 0xFF;
                            int tg = (itemColor >> 8) & 0xFF;
                            int tb = itemColor & 0xFF;
                            for (int i = 0; i < 4; i++) {
                                int currentColor = emitter.color(i);
                                int a = ((currentColor >> 24) & 0xFF) * ta / 255;
                                int r = ((currentColor >> 16) & 0xFF) * tr / 255;
                                int g = ((currentColor >> 8) & 0xFF) * tg / 255;
                                int b = (currentColor & 0xFF) * tb / 255;
                                emitter.color(i, (a << 24) | (r << 16) | (g << 8) | b);
                            }
                        }
                    }

                    emitter.tintIndex(-1);
                    emitter.emit();
                    emittedAny = true;
                }
            }

            if (emittedAny) {
                return;
            }
        }
        // Do NOT call super.emitQuads(...) — vanilla barrier's wrapped model is the missing purple/black cube!
    }
}
//?} else {
/*import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

public class BarrierBakedModel extends ForwardingBakedModel {
    private static volatile RenderMaterial MATERIAL_TRANSLUCENT;
    private static volatile RenderMaterial MATERIAL_CUTOUT;
    private static volatile RenderMaterial MATERIAL_SOLID;

    public BarrierBakedModel(BakedModel base) {
        this.wrapped = base;
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand) {
        return Collections.emptyList();
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public boolean useAmbientOcclusion() {
        return false;
    }

    private static void initMaterials(Renderer renderer) {
        if (MATERIAL_CUTOUT != null || renderer == null) return;
        synchronized (BarrierBakedModel.class) {
            if (MATERIAL_CUTOUT == null) {
                MATERIAL_TRANSLUCENT = renderer.materialFinder()
                        .blendMode(BlendMode.TRANSLUCENT)
                        .ambientOcclusion(TriState.FALSE)
                        .find();
                MATERIAL_SOLID = renderer.materialFinder()
                        .blendMode(BlendMode.SOLID)
                        .ambientOcclusion(TriState.FALSE)
                        .find();
                MATERIAL_CUTOUT = renderer.materialFinder()
                        .blendMode(BlendMode.CUTOUT_MIPPED)
                        .ambientOcclusion(TriState.FALSE)
                        .find();
            }
        }
    }

    public static boolean isSpriteTranslucent(net.minecraft.client.renderer.texture.TextureAtlasSprite sprite) {
        return SpriteTranslucencyCache.isTranslucent(sprite);
    }

    private static RenderMaterial toRenderMaterial(byte layerId) {
        if (layerId == PreBakedQuad.LAYER_TRANSLUCENT) {
            return MATERIAL_TRANSLUCENT;
        }
        if (layerId == PreBakedQuad.LAYER_SOLID) {
            return MATERIAL_SOLID;
        }
        return MATERIAL_CUTOUT;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {
        if (CONFIG == null || CONFIG.itemDisplayBaking == null || !CONFIG.itemDisplayBaking.enabled) {
            return;
        }
        if (blockView != null && blockView.getClass().getName().startsWith("fi.dy.masa.litematica.")) {
            return;
        }

        ItemDisplayBakingManager.BakedEntityInfo[] displays = ItemDisplayBakingManager.getStaticDisplaysAt(pos);
        if (displays != null && displays.length > 0) {
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            initMaterials(renderer);
            if (MATERIAL_CUTOUT == null) {
                return;
            }

            QuadEmitter emitter = context.getEmitter();
            boolean emittedAny = false;

            for (int d = 0; d < displays.length; d++) {
                PreBakedQuad.PackedQuads packed = displays[d].packedQuads;
                if (packed == null || packed.count == 0) continue;

                int count = packed.count;
                var sourceQuads = packed.sourceQuads;
                float[] coords = packed.coords;
                int[] tints = packed.tintColors;
                byte[] flags = packed.flags;

                for (int q = 0; q < count; q++) {
                    byte f = flags[q];
                    byte layerId = (byte) (f & PreBakedQuad.FLAG_LAYER_MASK);
                    int base = q * PreBakedQuad.FLOATS_PER_QUAD;

                    emitter.fromVanilla(sourceQuads[q], toRenderMaterial(layerId), null);

                    emitter.pos(0, coords[base],     coords[base + 1],  coords[base + 2]);
                    emitter.pos(1, coords[base + 3], coords[base + 4],  coords[base + 5]);
                    emitter.pos(2, coords[base + 6], coords[base + 7],  coords[base + 8]);
                    emitter.pos(3, coords[base + 9], coords[base + 10], coords[base + 11]);

                    if ((f & PreBakedQuad.FLAG_FLIP_WINDING) != 0) {
                        float u1 = emitter.u(1), v1 = emitter.v(1);
                        emitter.uv(1, emitter.u(3), emitter.v(3));
                        emitter.uv(3, u1, v1);

                        int c1 = emitter.color(1);
                        emitter.color(1, emitter.color(3));
                        emitter.color(3, c1);

                        int l1 = emitter.lightmap(1);
                        emitter.lightmap(1, emitter.lightmap(3));
                        emitter.lightmap(3, l1);
                    }

                    emitter.nominalFace(null);
                    if ((f & PreBakedQuad.FLAG_HAS_NORMAL) != 0) {
                        float nx = coords[base + 12];
                        float ny = coords[base + 13];
                        float nz = coords[base + 14];
                        emitter.normal(0, nx, ny, nz);
                        emitter.normal(1, nx, ny, nz);
                        emitter.normal(2, nx, ny, nz);
                        emitter.normal(3, nx, ny, nz);
                    }

                    if (tints != null) {
                        int itemColor = tints[q];
                        if (itemColor != -1) {
                            int ta = (itemColor >> 24) & 0xFF;
                            int tr = (itemColor >> 16) & 0xFF;
                            int tg = (itemColor >> 8) & 0xFF;
                            int tb = itemColor & 0xFF;
                            for (int i = 0; i < 4; i++) {
                                int currentColor = emitter.color(i);
                                int a = ((currentColor >> 24) & 0xFF) * ta / 255;
                                int r = ((currentColor >> 16) & 0xFF) * tr / 255;
                                int g = ((currentColor >> 8) & 0xFF) * tg / 255;
                                int b = (currentColor & 0xFF) * tb / 255;
                                emitter.color(i, (a << 24) | (r << 16) | (g << 8) | b);
                            }
                        }
                    }

                    emitter.colorIndex(-1);
                    emitter.emit();
                    emittedAny = true;
                }
            }

            if (emittedAny) {
                return;
            }
        }
    }
}
*///?}
