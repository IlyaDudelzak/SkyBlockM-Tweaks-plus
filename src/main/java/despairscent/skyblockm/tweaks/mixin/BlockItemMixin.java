package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public class BlockItemMixin {

    @Inject(
            method = "place(Lnet/minecraft/item/ItemPlacementContext;Lnet/minecraft/block/BlockState;)Z",
            at = @At("RETURN")
    )
    private void onPlaceBlock(ItemPlacementContext context, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || context == null || state == null) {
            return;
        }
        World world = context.getWorld();
        if (!(world instanceof ClientWorld) || !state.isOf(Blocks.BARRIER)) {
            return;
        }
        ItemDisplayBakingManager.onClientBarrierPlaced(world, context.getBlockPos(), context.getStack());
    }
}
