package despairscent.skyblockm.tweaks.mixin.litematica;

import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaSkyBlockBridge;
import fi.dy.masa.litematica.render.schematic.ChunkRendererSchematicVbo;
import fi.dy.masa.litematica.util.OverlayType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Compares SkyBlockM custom blocks backed by {@link Blocks#BARRIER} when computing Litematica's
 * 3D mismatch overlay color ({@code WRONG_BLOCK} / {@code WRONG_STATE} / {@code NONE}).
 */
@Mixin(value = ChunkRendererSchematicVbo.class, remap = false)
public abstract class ChunkRendererSchematicVboMixin {

    @Unique
    private BlockPos skyblockm$currentOverlayPos;

    //? if >=26.1 {
    /*@Inject(method = "renderBlocksAndOverlay", at = @At("HEAD"))
    private void skyblockm$captureOverlayPos(
            @Coerce Object p0,
            @Coerce Object p1,
            BlockPos pos,
            @Coerce Object p3,
            @Coerce Object p4,
            @Coerce Object p5,
            @Coerce Object p6,
            @Coerce Object p7,
            @Coerce Object p8,
            CallbackInfo ci
    ) {
        this.skyblockm$currentOverlayPos = pos;
    }

    @Inject(method = "renderBlocksAndOverlay", at = @At("RETURN"))
    private void skyblockm$clearOverlayPos(
            @Coerce Object p0,
            @Coerce Object p1,
            BlockPos pos,
            @Coerce Object p3,
            @Coerce Object p4,
            @Coerce Object p5,
            @Coerce Object p6,
            @Coerce Object p7,
            @Coerce Object p8,
            CallbackInfo ci
    ) {
        this.skyblockm$currentOverlayPos = null;
    }
    *///?} elif >=1.21.11 {
    @Inject(method = "renderBlocksAndOverlay", at = @At("HEAD"))
    private void skyblockm$captureOverlayPos(
            BlockPos pos,
            @Coerce Object p1,
            @Coerce Object p2,
            @Coerce Object p3,
            @Coerce Object p4,
            @Coerce Object p5,
            @Coerce Object p6,
            @Coerce Object p7,
            CallbackInfo ci
    ) {
        this.skyblockm$currentOverlayPos = pos;
    }

    @Inject(method = "renderBlocksAndOverlay", at = @At("RETURN"))
    private void skyblockm$clearOverlayPos(
            BlockPos pos,
            @Coerce Object p1,
            @Coerce Object p2,
            @Coerce Object p3,
            @Coerce Object p4,
            @Coerce Object p5,
            @Coerce Object p6,
            @Coerce Object p7,
            CallbackInfo ci
    ) {
        this.skyblockm$currentOverlayPos = null;
    }
    //?} else {
    /*@Inject(method = "renderBlocksAndOverlay", at = @At("HEAD"))
    private void skyblockm$captureOverlayPos(
            BlockPos pos,
            @Coerce Object p1,
            @Coerce Object p2,
            @Coerce Object p3,
            @Coerce Object p4,
            @Coerce Object p5,
            CallbackInfo ci
    ) {
        this.skyblockm$currentOverlayPos = pos;
    }

    @Inject(method = "renderBlocksAndOverlay", at = @At("RETURN"))
    private void skyblockm$clearOverlayPos(
            BlockPos pos,
            @Coerce Object p1,
            @Coerce Object p2,
            @Coerce Object p3,
            @Coerce Object p4,
            @Coerce Object p5,
            CallbackInfo ci
    ) {
        this.skyblockm$currentOverlayPos = null;
    }
    *///?}

    @Inject(method = "getOverlayType", at = @At("HEAD"), cancellable = true)
    private void skyblockm$compareBarrierCustomBlocks(
            BlockState stateSchematic,
            BlockState stateClient,
            CallbackInfoReturnable<OverlayType> cir
    ) {
        if (!LitematicaCompat.isVerifierAndOverlayEnabled()) return;
        if (this.skyblockm$currentOverlayPos == null) return;
        if (stateSchematic == null || stateClient == null) return;
        if (!stateSchematic.is(Blocks.BARRIER) || !stateClient.is(Blocks.BARRIER)) return;

        LitematicaSkyBlockBridge.ComparisonResult cmp = LitematicaSkyBlockBridge.compareBarrierCustomBlocks(
                LitematicaSkyBlockBridge.getSchematicWorld(),
                this.skyblockm$currentOverlayPos
        );
        if (cmp == LitematicaSkyBlockBridge.ComparisonResult.WRONG_BLOCK) {
            cir.setReturnValue(OverlayType.WRONG_BLOCK);
        } else if (cmp == LitematicaSkyBlockBridge.ComparisonResult.WRONG_STATE) {
            cir.setReturnValue(OverlayType.WRONG_STATE);
        } else if (cmp == LitematicaSkyBlockBridge.ComparisonResult.MATCH) {
            cir.setReturnValue(OverlayType.NONE);
        }
    }
}
