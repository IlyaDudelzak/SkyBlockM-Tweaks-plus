package despairscent.skyblockm.tweaks.mixin.litematica;

import despairscent.skyblockm.tweaks.features.litematica.ICustomMaterialTask;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaSkyBlockBridge;
import fi.dy.masa.litematica.scheduler.tasks.TaskCountBlocksPlacement;
import fi.dy.masa.litematica.world.WorldSchematic;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts {@code BARRIER} positions during placement material counting and records their
 * actual SkyBlockM custom block(s) and attachments instead of generic barriers.
 */
@Mixin(value = TaskCountBlocksPlacement.class, remap = false)
public abstract class TaskCountBlocksPlacementMixin {

    @Inject(method = "countAtPosition", at = @At("HEAD"), cancellable = true)
    private void skyblockm$countCustomBlockAtPosition(BlockPos pos, CallbackInfo ci) {
        if (!LitematicaCompat.isMaterialListEnabled()) return;
        if (!(this instanceof ICustomMaterialTask customTask)) return;
        if (!(this instanceof TaskProcessChunkBaseAccessor accessor)) return;

        WorldSchematic worldSchematic = accessor.skyblockm$getSchematicWorld();
        if (worldSchematic == null) return;

        BlockState stateSchem = worldSchematic.getBlockState(pos);
        if (!stateSchem.is(Blocks.BARRIER)) return;

        ClientLevel clientWorld = accessor.skyblockm$getClientWorld();
        if (LitematicaSkyBlockBridge.countPlacementBarrierPosition(
                worldSchematic,
                clientWorld,
                pos,
                customTask.skyblockm$getCustomAccumulator()
        )) {
            ci.cancel();
        }
    }
}
