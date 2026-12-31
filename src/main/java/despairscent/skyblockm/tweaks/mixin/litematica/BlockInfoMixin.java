package despairscent.skyblockm.tweaks.mixin.litematica;

import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaSkyBlockBridge;
import fi.dy.masa.litematica.render.BlockInfo;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Replaces generic {@code minecraft:barrier} data in Litematica's {@link BlockInfo} HUD card
 * with the real SkyBlockM custom block icon, display name, canonical block ID, and properties
 * (including mismatch summary when both schematic and world are {@code BARRIER} but differ).
 */
@Mixin(value = BlockInfo.class, remap = false)
public abstract class BlockInfoMixin {

    @Shadow @Final private String title;
    @Shadow @Final @Mutable private ItemStack stack;
    //? if >=1.21 {
    @Shadow @Final @Mutable private String blockRegistryName;
    //?} else {
    /*@Shadow @Final @Mutable private String blockRegistryname;
    *///?}
    @Shadow @Final @Mutable private String stackName;
    @Shadow @Final @Mutable private List<String> props;
    @Shadow @Final @Mutable private int totalWidth;
    @Shadow @Final @Mutable private int totalHeight;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void skyblockm$overrideCustomBlockInfo(BlockState state, String titleKey, CallbackInfo ci) {
        if (!LitematicaCompat.isBlockInfoHudEnabled()) return;
        if (state == null || !state.is(Blocks.BARRIER)) return;

        LitematicaSkyBlockBridge.BlockInfoHudContext ctx = LitematicaSkyBlockBridge.getBlockInfoContext();
        if (ctx == null || ctx.pos == null) return;

        boolean schematicSide = titleKey != null && titleKey.contains("schematic");
        LitematicaSkyBlockBridge.CustomBlockRenderInfo primaryInfo =
                LitematicaSkyBlockBridge.resolveBlockInfoForHud(schematicSide);
        if (primaryInfo == null) {
            primaryInfo = LitematicaSkyBlockBridge.resolveBlockInfoForHud(!schematicSide);
        }
        if (primaryInfo == null) return;

        this.stack = primaryInfo.iconStack;
        this.stackName = primaryInfo.displayName;
        //? if >=1.21 {
        this.blockRegistryName = primaryInfo.blockId;
        //?} else {
        /*this.blockRegistryname = primaryInfo.blockId;
        *///?}

        List<String> newProps = new ArrayList<>(primaryInfo.properties);
        // If both schematic and world are BARRIER at this pos, surface any SkyBlockM custom mismatch right on the card!
        if (ctx.worldSchematic != null && ctx.worldClient != null
                && ctx.worldSchematic.getBlockState(ctx.pos).is(Blocks.BARRIER)
                && ctx.worldClient.getBlockState(ctx.pos).is(Blocks.BARRIER)) {
            LitematicaSkyBlockBridge.ComparisonResult cmp =
                    LitematicaSkyBlockBridge.compareBarrierCustomBlocks(ctx.worldSchematic, ctx.pos);
            if (cmp == LitematicaSkyBlockBridge.ComparisonResult.WRONG_BLOCK
                    || cmp == LitematicaSkyBlockBridge.ComparisonResult.WRONG_STATE) {
                LitematicaSkyBlockBridge.CustomBlockRenderInfo schemInfo =
                        LitematicaSkyBlockBridge.resolveSchematicRenderInfo(ctx.worldSchematic, ctx.pos);
                LitematicaSkyBlockBridge.CustomBlockRenderInfo worldInfo =
                        LitematicaSkyBlockBridge.resolveWorldRenderInfo(ctx.pos);
                if (schemInfo != null) {
                    this.stack = schemInfo.iconStack;
                    this.stackName = schemInfo.displayName;
                    //? if >=1.21 {
                    this.blockRegistryName = schemInfo.blockId;
                    //?} else {
                    /*this.blockRegistryname = schemInfo.blockId;
                    *///?}
                }
                newProps.clear();
                newProps.add(cmp == LitematicaSkyBlockBridge.ComparisonResult.WRONG_BLOCK
                        ? "§cMismatch: Wrong Block"
                        : "§6Mismatch: Wrong State");
                if (schemInfo != null) {
                    newProps.add("§aExpected: §f" + schemInfo.displayName + " §7(" + schemInfo.blockId + ")");
                }
                if (worldInfo != null) {
                    newProps.add("§cFound: §f" + worldInfo.displayName + " §7(" + worldInfo.blockId + ")");
                } else {
                    newProps.add("§cFound: §7minecraft:barrier");
                }
            }
        }

        this.props = newProps;

        int w = StringUtils.getStringWidth(this.stackName) + 20;
        //? if >=1.21 {
        w = Math.max(w, StringUtils.getStringWidth(this.blockRegistryName));
        //?} else {
        /*w = Math.max(w, StringUtils.getStringWidth(this.blockRegistryname));
        *///?}
        w = Math.max(w, StringUtils.getStringWidth(this.title));
        for (String line : this.props) {
            w = Math.max(w, StringUtils.getStringWidth(line));
        }
        this.totalWidth = w + 40;
        this.totalHeight = this.props.size() * (StringUtils.getFontHeight() + 2) + 60;
    }
}
