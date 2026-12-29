package despairscent.skyblockm.tweaks.mixin.litematica;

import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaSkyBlockBridge;
import fi.dy.masa.litematica.render.schematic.WorldRendererSchematic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hides the raw {@link Blocks#BARRIER} block mesh inside Litematica's schematic hologram
 * when a SkyBlockM {@code Display.ItemDisplay} represents a custom block at that position
 * (while keeping Litematica's colored mismatch overlay box and the crisp ItemDisplay hologram intact).
 */
@Mixin(value = WorldRendererSchematic.class, remap = false)
public abstract class WorldRendererSchematicMixin {

    //? if >=26.1 {
    /*@Inject(method = "renderBlock", at = @At("HEAD"), cancellable = true)
    private void skyblockm$hideCustomBlockBarrier(
            fi.dy.masa.litematica.render.schematic.BlockModelRendererSchematic blockRenderer,
            net.minecraft.client.renderer.block.BlockAndTintGetter world,
            BlockState state,
            BlockPos pos,
            net.minecraft.world.phys.Vec3 cameraPos,
            fi.dy.masa.litematica.render.schematic.IBlockOutputSchematic output,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (LitematicaCompat.isHideBarrierInSchematicEnabled()
                && state != null
                && state.is(Blocks.BARRIER)
                && LitematicaSkyBlockBridge.hasSchematicCustomBlockAt(LitematicaSkyBlockBridge.getSchematicWorld(), pos)) {
            cir.setReturnValue(false);
        }
    }
    *///?} else {
    @Inject(method = "renderBlock", at = @At("HEAD"), cancellable = true)
    private void skyblockm$hideCustomBlockBarrier(
            net.minecraft.world.level.BlockAndTintGetter world,
            BlockState state,
            BlockPos pos,
            com.mojang.blaze3d.vertex.PoseStack matrices,
            com.mojang.blaze3d.vertex.BufferBuilder bufferBuilderIn,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (LitematicaCompat.isHideBarrierInSchematicEnabled()
                && state != null
                && state.is(Blocks.BARRIER)
                && LitematicaSkyBlockBridge.hasSchematicCustomBlockAt(LitematicaSkyBlockBridge.getSchematicWorld(), pos)) {
            cir.setReturnValue(false);
        }
    }
    //?}
}
