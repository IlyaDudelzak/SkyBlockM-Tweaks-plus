package despairscent.skyblockm.tweaks.mixin.litematica;

import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaSkyBlockBridge;
import fi.dy.masa.litematica.materials.MaterialCache;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Resolves the exact SkyBlockM custom block {@link ItemStack} when Litematica asks
 * {@link MaterialCache} for the required build item at a schematic {@code BARRIER} position.
 */
@Mixin(MaterialCache.class)
public abstract class MaterialCacheMixin {

    @Inject(
            method = "getRequiredBuildItemForState(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void skyblockm$getCustomBuildItem(
            BlockState state,
            Level world,
            BlockPos pos,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (!LitematicaCompat.isPickAndEasyPlaceEnabled()) return;
        ItemStack custom = LitematicaSkyBlockBridge.getRequiredBuildItemForPos(state, world, pos);
        if (custom != null && !custom.isEmpty()) {
            cir.setReturnValue(custom);
        }
    }
}
