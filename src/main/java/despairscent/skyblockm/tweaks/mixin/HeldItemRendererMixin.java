package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    @Redirect(method = "updateHeldItems",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;getMainHandStack()Lnet/minecraft/item/ItemStack;"))
    private ItemStack redirectUpdateMainHandStack(ClientPlayerEntity player) {
        if (PhantomKnowledgeBookModule.isSelected()) {
            return PhantomKnowledgeBookModule.getSelectedStack();
        }
        return player.getMainHandStack();
    }

    @Redirect(method = "getHandRenderType",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;getMainHandStack()Lnet/minecraft/item/ItemStack;"))
    private static ItemStack redirectHandRenderTypeMainHandStack(ClientPlayerEntity player) {
        if (PhantomKnowledgeBookModule.isSelected()) {
            return PhantomKnowledgeBookModule.getSelectedStack();
        }
        return player.getMainHandStack();
    }
}
