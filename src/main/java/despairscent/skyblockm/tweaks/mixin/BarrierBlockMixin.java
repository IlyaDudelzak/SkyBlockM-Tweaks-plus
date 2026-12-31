package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.class)
public class BarrierBlockMixin {

    @Inject(method = "getShape", at = @At("HEAD"), cancellable = true)
    private void customOutlineShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        handleShape(state, world, pos, cir, false);
    }

    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void customCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        handleShape(state, world, pos, cir, true);
    }

    private void handleShape(BlockState state, BlockGetter world, BlockPos pos, CallbackInfoReturnable<VoxelShape> cir, boolean isCollision) {
        if (!state.is(Blocks.BARRIER)) return;
        if (!CustomBlockHitboxManager.isCustomHitboxEnabled()) return;
        if (isCollision && !CustomBlockHitboxManager.isCustomCollisionEnabled()) {
            // Vanilla BlockBehaviour.getCollisionShape delegates to state.getShape(world, pos),
            // so we must explicitly return a full 1x1x1 cube here to keep solid barrier collision.
            cir.setReturnValue(Shapes.block());
            return;
        }
        if (!(world instanceof ClientLevel clientLevel)) return;

        if (CustomBlockHitboxManager.isEntityAabbMode()) {
            if (CustomBlockHitboxManager.hasCustomDisplayAt(clientLevel, pos)) {
                cir.setReturnValue(Shapes.empty());
            }
            return;
        }

        VoxelShape customShape = isCollision
                ? CustomBlockHitboxManager.getCollisionShape(clientLevel, pos)
                : CustomBlockHitboxManager.getOutlineShape(clientLevel, pos);
        if (customShape != null && !customShape.isEmpty()) {
            cir.setReturnValue(customShape);
        }
    }
}
