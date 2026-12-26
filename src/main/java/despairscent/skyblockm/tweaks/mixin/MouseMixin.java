package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
//? if >=1.21.3 {
import net.minecraft.client.ScrollWheelHandler;
//?}
//? if <1.21.3 {
/*import net.minecraft.world.entity.player.Inventory;
*///?}

@Mixin(MouseHandler.class)
public class MouseMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    //? if >=1.21.3 {
    @Redirect(method = "onScroll",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/ScrollWheelHandler;getNextScrollWheelSelection(DII)I"))
    private int redirectHotbarScroll(double amount, int selectedIndex, int total) {
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft)) {
            return PhantomKnowledgeBookModule.handleScrollAndReturnRealSlot(amount, selectedIndex);
        }
        return ScrollWheelHandler.getNextScrollWheelSelection(amount, selectedIndex, total);
    }
    //?} else {
    /*@Redirect(method = "onScroll",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;swapPaint(D)V"))
    private void redirectHotbarScroll(Inventory inventory, double scrollAmount) {
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft)) {
            PhantomKnowledgeBookModule.handleHotbarScroll(inventory, scrollAmount);
            return;
        }
        inventory.swapPaint(scrollAmount);
    }
    *///?}
}
