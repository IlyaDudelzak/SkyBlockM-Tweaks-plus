package despairscent.skyblockm.tweaks.mixin.litematica;

import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaSkyBlockBridge;
import fi.dy.masa.litematica.render.OverlayRenderer;
import fi.dy.masa.litematica.util.RayTraceUtils;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.List;

/**
 * Provides the hovered {@link BlockPos} context to {@code BlockInfo} and {@code BlockMismatchInfo}
 * during {@code renderBlockInfoOverlay}, and replaces {@code minecraft:barrier} lines in
 * {@code updateBlockInfoLines} with real SkyBlockM custom block info.
 */
@Mixin(value = OverlayRenderer.class, remap = false)
public abstract class OverlayRendererMixin {

    @Shadow
    private List<String> blockInfoLines;

    //? if >=1.21.11 {
    @Inject(method = "renderBlockInfoOverlay", at = @At("HEAD"))
    private void skyblockm$pushBlockInfoContext(
            @Coerce Object ctx,
            RayTraceUtils.RayTraceWrapper traceWrapper,
            CallbackInfo ci
    ) {
        skyblockm$beginContext(traceWrapper);
    }

    @Inject(method = "renderBlockInfoOverlay", at = @At("RETURN"))
    private void skyblockm$popBlockInfoContext(
            @Coerce Object ctx,
            RayTraceUtils.RayTraceWrapper traceWrapper,
            CallbackInfo ci
    ) {
        LitematicaSkyBlockBridge.setBlockInfoContext(null);
    }

    @Inject(method = "updateBlockInfoLines", at = @At("TAIL"))
    private void skyblockm$replaceBlockInfoLines(
            RayTraceUtils.RayTraceWrapper traceWrapper,
            CallbackInfo ci
    ) {
        skyblockm$applyBlockInfoLines(traceWrapper);
    }
    //?} elif >=1.21.8 {
    /*@Inject(method = "renderBlockInfoOverlay", at = @At("HEAD"))
    private void skyblockm$pushBlockInfoContext(
            @Coerce Object drawContext,
            RayTraceUtils.RayTraceWrapper traceWrapper,
            Minecraft mc,
            CallbackInfo ci
    ) {
        skyblockm$beginContext(traceWrapper);
    }

    @Inject(method = "renderBlockInfoOverlay", at = @At("RETURN"))
    private void skyblockm$popBlockInfoContext(
            @Coerce Object drawContext,
            RayTraceUtils.RayTraceWrapper traceWrapper,
            Minecraft mc,
            CallbackInfo ci
    ) {
        LitematicaSkyBlockBridge.setBlockInfoContext(null);
    }

    @Inject(method = "updateBlockInfoLines", at = @At("TAIL"))
    private void skyblockm$replaceBlockInfoLines(
            RayTraceUtils.RayTraceWrapper traceWrapper,
            Minecraft mc,
            CallbackInfo ci
    ) {
        skyblockm$applyBlockInfoLines(traceWrapper);
    }
    *///?} else {
    /*@Inject(method = "renderBlockInfoOverlay", at = @At("HEAD"))
    private void skyblockm$pushBlockInfoContext(
            RayTraceUtils.RayTraceWrapper traceWrapper,
            Minecraft mc,
            @Coerce Object drawContext,
            CallbackInfo ci
    ) {
        skyblockm$beginContext(traceWrapper);
    }

    @Inject(method = "renderBlockInfoOverlay", at = @At("RETURN"))
    private void skyblockm$popBlockInfoContext(
            RayTraceUtils.RayTraceWrapper traceWrapper,
            Minecraft mc,
            @Coerce Object drawContext,
            CallbackInfo ci
    ) {
        LitematicaSkyBlockBridge.setBlockInfoContext(null);
    }

    @Inject(method = "updateBlockInfoLines", at = @At("TAIL"))
    private void skyblockm$replaceBlockInfoLines(
            RayTraceUtils.RayTraceWrapper traceWrapper,
            Minecraft mc,
            CallbackInfo ci
    ) {
        skyblockm$applyBlockInfoLines(traceWrapper);
    }
    *///?}

    private void skyblockm$beginContext(RayTraceUtils.RayTraceWrapper traceWrapper) {
        if (!LitematicaCompat.isBlockInfoHudEnabled() || traceWrapper == null || traceWrapper.getBlockHitResult() == null) {
            LitematicaSkyBlockBridge.setBlockInfoContext(null);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        WorldSchematic worldSchematic = SchematicWorldHandler.getSchematicWorld();
        if (mc == null || mc.level == null || worldSchematic == null) {
            LitematicaSkyBlockBridge.setBlockInfoContext(null);
            return;
        }
        BlockPos pos = traceWrapper.getBlockHitResult().getBlockPos();
        LitematicaSkyBlockBridge.setBlockInfoContext(
                new LitematicaSkyBlockBridge.BlockInfoHudContext(pos, worldSchematic, mc.level)
        );
    }

    private void skyblockm$applyBlockInfoLines(RayTraceUtils.RayTraceWrapper traceWrapper) {
        if (!LitematicaCompat.isBlockInfoHudEnabled() || traceWrapper == null || traceWrapper.getBlockHitResult() == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        WorldSchematic worldSchematic = SchematicWorldHandler.getSchematicWorld();
        if (mc == null || mc.level == null || worldSchematic == null) {
            return;
        }
        BlockPos pos = traceWrapper.getBlockHitResult().getBlockPos();
        boolean isSchematicHit = traceWrapper.getHitType() == RayTraceUtils.RayTraceWrapper.HitType.SCHEMATIC_BLOCK;
        LitematicaSkyBlockBridge.tryPopulateBlockInfoLines(this.blockInfoLines, pos, worldSchematic, mc.level, isSchematicHit);
    }
}
