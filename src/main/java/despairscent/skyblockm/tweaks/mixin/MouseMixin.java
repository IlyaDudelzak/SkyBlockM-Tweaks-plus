package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
//? if >=1.21.3 {
import net.minecraft.client.input.Scroller;
//?} else {
/*import net.minecraft.entity.player.PlayerInventory;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Mouse.class)
public class MouseMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    //? if >=1.21.3 {
    @Redirect(method = "onMouseScroll",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/input/Scroller;scrollCycling(DII)I"))
    private int redirectHotbarScroll(double amount, int selectedIndex, int total) {
        if (PhantomKnowledgeBookModule.isAvailable(this.client)) {
            return PhantomKnowledgeBookModule.handleScrollAndReturnRealSlot(amount, selectedIndex);
        }
        return Scroller.scrollCycling(amount, selectedIndex, total);
    }
    //?} else {
    /*@Redirect(method = "onMouseScroll",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerInventory;scrollInHotbar(D)V"))
    private void redirectHotbarScroll(PlayerInventory inventory, double scrollAmount) {
        if (PhantomKnowledgeBookModule.isAvailable(this.client)) {
            PhantomKnowledgeBookModule.handleHotbarScroll(inventory, scrollAmount);
            return;
        }
        inventory.scrollInHotbar(scrollAmount);
    }
    *///?}
}
