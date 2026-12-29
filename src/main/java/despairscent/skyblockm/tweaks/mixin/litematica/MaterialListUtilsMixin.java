package despairscent.skyblockm.tweaks.mixin.litematica;

import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaSkyBlockBridge;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.litematica.materials.MaterialListUtils;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Collection;
import java.util.List;

/**
 * Enriches static schematic material lists with SkyBlockM custom blocks parsed from saved
 * {@code Display.ItemDisplay} entities, and updates inventory available counts accurately
 * using canonical SkyBlockM custom block matching instead of ignoring CustomModelData/NBT.
 */
@Mixin(value = MaterialListUtils.class, remap = false)
public abstract class MaterialListUtilsMixin {

    @Inject(
            method = "createMaterialListFor(Lfi/dy/masa/litematica/schematic/LitematicaSchematic;Ljava/util/Collection;)Ljava/util/List;",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void skyblockm$enrichSchematicMaterialList(
            LitematicaSchematic schematic,
            Collection<String> subRegions,
            CallbackInfoReturnable<List<MaterialListEntry>> cir
    ) {
        if (!LitematicaCompat.isMaterialListEnabled()) return;
        List<MaterialListEntry> original = cir.getReturnValue();
        if (original == null) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc != null ? mc.player : null;
        List<MaterialListEntry> enriched = LitematicaSkyBlockBridge.enrichSchematicMaterialList(original, schematic, subRegions, player);
        if (enriched != original) {
            cir.setReturnValue(enriched);
        }
    }

    @Inject(method = "updateAvailableCounts", at = @At("TAIL"))
    private static void skyblockm$updateCustomAvailableCounts(
            List<MaterialListEntry> list,
            Player player,
            CallbackInfo ci
    ) {
        if (!LitematicaCompat.isMaterialListEnabled()) return;
        LitematicaSkyBlockBridge.updateAvailableCountsForCustomEntries(list, player);
    }
}
