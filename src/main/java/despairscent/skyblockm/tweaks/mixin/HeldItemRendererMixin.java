package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule;
import net.minecraft.client.player.LocalPlayer;
//? if >=26.3 {
/*import net.minecraft.client.player.FirstPersonHandsAndItems;
*///?} else {
import net.minecraft.client.renderer.ItemInHandRenderer;
//?}
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

//? if >=26.3 {
/*@Mixin(FirstPersonHandsAndItems.class)
*///?} else {
@Mixin(ItemInHandRenderer.class)
//?}
public class HeldItemRendererMixin {

    @Redirect(method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack redirectUpdateMainHandStack(LocalPlayer player) {
        if (PhantomKnowledgeBookModule.isSelected()) {
            return PhantomKnowledgeBookModule.getSelectedStack();
        }
        return player.getMainHandItem();
    }

    @Redirect(method = "evaluateWhichHandsToRender",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack redirectHandRenderTypeMainHandStack(LocalPlayer player) {
        if (PhantomKnowledgeBookModule.isSelected()) {
            return PhantomKnowledgeBookModule.getSelectedStack();
        }
        return player.getMainHandItem();
    }
}
