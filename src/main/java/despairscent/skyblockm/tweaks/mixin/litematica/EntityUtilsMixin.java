package despairscent.skyblockm.tweaks.mixin.litematica;

import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaSkyBlockBridge;
import fi.dy.masa.litematica.util.EntityUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ensures Easy Place verifies that the player is actually holding the matching SkyBlockM
 * custom block (by canonical blockId/textures) instead of accepting any unrelated {@code BARRIER}.
 */
@Mixin(EntityUtils.class)
public abstract class EntityUtilsMixin {

    @Inject(
            method = "getUsedHandForItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/InteractionHand;",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void skyblockm$matchCustomBlockInHand(
            Player player,
            ItemStack stack,
            CallbackInfoReturnable<InteractionHand> cir
    ) {
        if (!LitematicaCompat.isPickAndEasyPlaceEnabled()) return;
        if (LitematicaSkyBlockBridge.isSkyBlockCustomStack(stack)) {
            cir.setReturnValue(LitematicaSkyBlockBridge.findUsedHandForCustomStack(player, stack, false));
        }
    }
}
