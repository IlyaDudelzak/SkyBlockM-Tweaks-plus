package despairscent.skyblockm.tweaks.mixininner;

//? if >=26.1 {
/*import java.util.List;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import org.joml.Matrix4f;

public interface ILayerRenderStateAccessor {
    ItemTransform skyblockm$getTransform();
    Matrix4f skyblockm$getLocalTransform();
    int[] skyblockm$getTints();
    SpecialModelRenderer<?> skyblockm$getSpecialModelType();
    //? if >=26.3 {
    /^List<BakedQuad> skyblockm$getQuads();
    ^///?}
}
*///?} elif >=1.21.8 {
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
//?}
//? if =1.21.8 {
/*import net.minecraft.client.renderer.RenderType;
*///?}

public interface ILayerRenderStateAccessor {
    ItemTransform skyblockm$getTransform();
    RenderType skyblockm$getRenderLayer();
    int[] skyblockm$getTints();
    SpecialModelRenderer<?> skyblockm$getSpecialModelType();
}
//?} else {
/*public interface ILayerRenderStateAccessor {
}
*///?}
