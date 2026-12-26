package despairscent.skyblockm.tweaks.mixin;

//? if >=26.1 {
/*import despairscent.skyblockm.tweaks.mixininner.ILayerRenderStateAccessor;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.geometry.BakedQuad;
//? if >=26.3 {
/^import net.minecraft.client.resources.model.geometry.ItemQuads;
^///?}
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ItemStackRenderState.LayerRenderState.class)
public class LayerRenderStateMixin implements ILayerRenderStateAccessor {
    @Shadow
    private ItemTransform itemTransform;

    @Shadow
    private Matrix4f localTransform;

    @Shadow
    private IntList tintLayers;

    @Shadow
    private SpecialModelRenderer<Object> specialRenderer;

    //? if >=26.3 {
    /^@Shadow
    private ItemQuads quads;

    @Override
    public List<BakedQuad> skyblockm$getQuads() {
        return this.quads != null ? this.quads.all() : List.of();
    }
    ^///?}

    @Override
    public ItemTransform skyblockm$getTransform() {
        return this.itemTransform;
    }

    @Override
    public Matrix4f skyblockm$getLocalTransform() {
        return this.localTransform;
    }

    @Override
    public int[] skyblockm$getTints() {
        return (this.tintLayers == null || this.tintLayers.isEmpty()) ? null : this.tintLayers.toIntArray();
    }

    @Override
    public SpecialModelRenderer<?> skyblockm$getSpecialModelType() {
        return this.specialRenderer;
    }
}
*///?} elif >=1.21.8 {
import despairscent.skyblockm.tweaks.mixininner.ILayerRenderStateAccessor;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
//?}
//? if =1.21.8 {
/*import net.minecraft.client.renderer.RenderType;
*///?}

@Mixin(ItemStackRenderState.LayerRenderState.class)
public class LayerRenderStateMixin implements ILayerRenderStateAccessor {
    @Shadow
    ItemTransform transform;

    @Shadow
    private RenderType renderType;

    @Shadow
    private int[] tintLayers;

    @Shadow
    private SpecialModelRenderer<Object> specialRenderer;

    @Override
    public ItemTransform skyblockm$getTransform() {
        return this.transform;
    }

    @Override
    public RenderType skyblockm$getRenderLayer() {
        return this.renderType;
    }

    @Override
    public int[] skyblockm$getTints() {
        return this.tintLayers;
    }

    @Override
    public SpecialModelRenderer<?> skyblockm$getSpecialModelType() {
        return this.specialRenderer;
    }
}
//?}
