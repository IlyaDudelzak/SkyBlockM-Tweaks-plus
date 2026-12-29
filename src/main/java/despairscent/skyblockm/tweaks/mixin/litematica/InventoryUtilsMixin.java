package despairscent.skyblockm.tweaks.mixin.litematica;

import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaSkyBlockBridge;
import fi.dy.masa.litematica.util.InventoryUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces Litematica's NBT-ignoring schematic pick-block with SkyBlockM's strict
 * canonical custom block + texture + empty-storage matcher.
 */
@Mixin(value = InventoryUtils.class, remap = false)
public abstract class InventoryUtilsMixin {

    @Inject(method = "schematicWorldPickBlock", at = @At("HEAD"), cancellable = true)
    private static void skyblockm$pickCustomBlock(
            ItemStack stack,
            BlockPos pos,
            Level world,
            Minecraft mc,
            CallbackInfo ci
    ) {
        if (!LitematicaCompat.isPickAndEasyPlaceEnabled()) return;
        if (LitematicaSkyBlockBridge.tryHandleSchematicPickBlock(stack, pos, world, mc)) {
            ci.cancel();
        }
    }
}
