package despairscent.skyblockm.tweaks.mixin.litematica;

import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaSkyBlockBridge;
import fi.dy.masa.litematica.gui.widgets.WidgetSchematicVerificationResult;
import fi.dy.masa.malilib.util.StringUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces generic {@code minecraft:barrier} entries in Litematica's side-by-side
 * {@code BlockMismatchInfo} HUD card with the actual SkyBlockM custom block icon, name, and ID.
 */
@Mixin(value = WidgetSchematicVerificationResult.BlockMismatchInfo.class, remap = false)
public abstract class BlockMismatchInfoMixin {

    @Shadow @Final @Mutable private ItemStack stackExpected;
    @Shadow @Final @Mutable private ItemStack stackFound;
    @Shadow @Final @Mutable private String blockRegistrynameExpected;
    @Shadow @Final @Mutable private String blockRegistrynameFound;
    @Shadow @Final @Mutable private String nameExpected;
    @Shadow @Final @Mutable private String nameFound;
    @Shadow @Final @Mutable private int columnWidthExpected;
    @Shadow @Final @Mutable private int totalWidth;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void skyblockm$overrideMismatchCustomBlocks(BlockState stateExpected, BlockState stateFound, CallbackInfo ci) {
        if (!LitematicaCompat.isBlockInfoHudEnabled()) return;
        LitematicaSkyBlockBridge.BlockInfoHudContext ctx = LitematicaSkyBlockBridge.getBlockInfoContext();
        if (ctx == null || ctx.pos == null) return;

        boolean changed = false;
        if (stateExpected != null && stateExpected.is(Blocks.BARRIER)) {
            LitematicaSkyBlockBridge.CustomBlockRenderInfo schemInfo =
                    LitematicaSkyBlockBridge.resolveSchematicRenderInfo(ctx.worldSchematic, ctx.pos);
            if (schemInfo != null) {
                this.stackExpected = schemInfo.iconStack;
                this.nameExpected = schemInfo.displayName;
                this.blockRegistrynameExpected = schemInfo.blockId;
                changed = true;
            }
        }
        if (stateFound != null && stateFound.is(Blocks.BARRIER)) {
            LitematicaSkyBlockBridge.CustomBlockRenderInfo worldInfo =
                    LitematicaSkyBlockBridge.resolveWorldRenderInfo(ctx.pos);
            if (worldInfo != null) {
                this.stackFound = worldInfo.iconStack;
                this.nameFound = worldInfo.displayName;
                this.blockRegistrynameFound = worldInfo.blockId;
                changed = true;
            }
        }

        if (changed) {
            int wExp = Math.max(
                    StringUtils.getStringWidth(this.nameExpected) + 20,
                    StringUtils.getStringWidth(this.blockRegistrynameExpected)
            );
            int wFound = Math.max(
                    StringUtils.getStringWidth(this.nameFound) + 20,
                    StringUtils.getStringWidth(this.blockRegistrynameFound)
            );
            this.columnWidthExpected = Math.max(this.columnWidthExpected, wExp);
            this.totalWidth = Math.max(this.totalWidth, this.columnWidthExpected + wFound + 40);
        }
    }
}
