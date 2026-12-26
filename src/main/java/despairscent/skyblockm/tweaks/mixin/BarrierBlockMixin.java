package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager;
import despairscent.skyblockm.tweaks.config.ItemDisplayHitboxConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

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
        if (CONFIG == null || CONFIG.itemDisplayHitbox == null || !CONFIG.itemDisplayHitbox.enabled) return;
        
        if (state.is(Blocks.BARRIER)) {
            if (CONFIG.itemDisplayHitbox.hitboxType == ItemDisplayHitboxConfig.HitboxType.ENTITY_AABB) {
                if (despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager.getStaticDisplaysAt(pos) != null) {
                    cir.setReturnValue(Shapes.empty());
                    return;
                }
            }
            if (world instanceof Level w) {
                List<Display.ItemDisplay> entities = w.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(pos), e -> true);
                if (!entities.isEmpty()) {
                    if (CONFIG.itemDisplayHitbox.hitboxType == ItemDisplayHitboxConfig.HitboxType.VOXEL_SHAPE) {
                        Display.ItemDisplay entity = entities.get(0);
                        AABB box = entity.getBoundingBox();
                        
                        if (box.getSize() > 0.01) {
                            VoxelShape shape = Shapes.box(
                                    box.minX - pos.getX(),
                                    box.minY - pos.getY(),
                                    box.minZ - pos.getZ(),
                                    box.maxX - pos.getX(),
                                    box.maxY - pos.getY(),
                                    box.maxZ - pos.getZ()
                            );
                            cir.setReturnValue(shape);
                        }
                    } else if (CONFIG.itemDisplayHitbox.hitboxType == ItemDisplayHitboxConfig.HitboxType.ENTITY_AABB) {
                        cir.setReturnValue(Shapes.empty());
                    }
                }
            }
        }
    }
}
