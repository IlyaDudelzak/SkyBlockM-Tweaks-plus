package despairscent.skyblockm.tweaks.mixininner;

//? if >=1.21.8 {
import net.minecraft.client.renderer.item.ItemStackRenderState;

public interface IItemRenderStateAccessor {
    int skyblockm$getLayerCount();
    ItemStackRenderState.LayerRenderState[] skyblockm$getLayers();
}
//?} else {
/*public interface IItemRenderStateAccessor {
}
*///?}
