package despairscent.skyblockm.tweaks.mixin;

//? if >=1.21.8 {
import despairscent.skyblockm.tweaks.mixininner.IItemRenderStateAccessor;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ItemStackRenderState.class)
public class ItemRenderStateMixin implements IItemRenderStateAccessor {
    @Shadow
    private int activeLayerCount;

    @Shadow
    private ItemStackRenderState.LayerRenderState[] layers;

    @Override
    public int skyblockm$getLayerCount() {
        return this.activeLayerCount;
    }

    @Override
    public ItemStackRenderState.LayerRenderState[] skyblockm$getLayers() {
        return this.layers;
    }
}
//?}
