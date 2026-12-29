package despairscent.skyblockm.tweaks.mixin.litematica;

import com.google.common.collect.ArrayListMultimap;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaSkyBlockBridge;
import fi.dy.masa.litematica.schematic.verifier.SchematicVerifier;
import fi.dy.masa.litematica.world.WorldSchematic;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.commons.lang3.tuple.Pair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Teaches Litematica's {@link SchematicVerifier} to detect mismatched SkyBlockM custom blocks
 * (different custom blocks, wrong machine facing, or missing attachments) even when both
 * schematic and world blocks are vanilla {@link Blocks#BARRIER}.
 */
@Mixin(value = SchematicVerifier.class, remap = false)
public abstract class SchematicVerifierMixin {

    @Shadow
    private WorldSchematic worldSchematic;

    @Shadow
    private ArrayListMultimap<Pair<BlockState, BlockState>, BlockPos> wrongBlocksPositions;

    @Shadow
    private ArrayListMultimap<Pair<BlockState, BlockState>, BlockPos> wrongStatesPositions;

    @Shadow
    private Object2ObjectOpenHashMap<BlockPos, SchematicVerifier.BlockMismatch> blockMismatches;

    @Inject(method = "checkBlockStates", at = @At("HEAD"), cancellable = true)
    private void skyblockm$checkBarrierCustomBlocks(
            int x,
            int y,
            int z,
            BlockState stateSchematic,
            BlockState stateClient,
            CallbackInfo ci
    ) {
        if (!LitematicaCompat.isVerifierAndOverlayEnabled()) return;
        if (this.worldSchematic == null) return;
        if (stateSchematic == null || stateClient == null) return;
        if (!stateSchematic.is(Blocks.BARRIER) || !stateClient.is(Blocks.BARRIER)) return;

        BlockPos pos = new BlockPos(x, y, z);
        LitematicaSkyBlockBridge.ComparisonResult cmp =
                LitematicaSkyBlockBridge.compareBarrierCustomBlocks(this.worldSchematic, pos);

        if (cmp == LitematicaSkyBlockBridge.ComparisonResult.WRONG_BLOCK) {
            SchematicVerifier.BlockMismatch mismatch = new SchematicVerifier.BlockMismatch(
                    SchematicVerifier.MismatchType.WRONG_BLOCK,
                    stateSchematic,
                    stateClient,
                    1
            );
            this.wrongBlocksPositions.put(Pair.of(stateSchematic, stateClient), pos);
            this.blockMismatches.put(pos, mismatch);
            ci.cancel();
        } else if (cmp == LitematicaSkyBlockBridge.ComparisonResult.WRONG_STATE) {
            SchematicVerifier.BlockMismatch mismatch = new SchematicVerifier.BlockMismatch(
                    SchematicVerifier.MismatchType.WRONG_STATE,
                    stateSchematic,
                    stateClient,
                    1
            );
            this.wrongStatesPositions.put(Pair.of(stateSchematic, stateClient), pos);
            this.blockMismatches.put(pos, mismatch);
            ci.cancel();
        }
    }
}
