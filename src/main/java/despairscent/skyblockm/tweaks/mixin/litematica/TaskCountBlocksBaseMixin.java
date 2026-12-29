package despairscent.skyblockm.tweaks.mixin.litematica;

import despairscent.skyblockm.tweaks.features.litematica.ICustomMaterialTask;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import despairscent.skyblockm.tweaks.features.litematica.LitematicaSkyBlockBridge;
import fi.dy.masa.litematica.materials.IMaterialList;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.litematica.scheduler.tasks.TaskCountBlocksBase;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import java.util.ArrayList;
import java.util.List;

/**
 * Attaches a per-task {@link LitematicaSkyBlockBridge.CustomMaterialAccumulator} to {@link TaskCountBlocksBase}
 * and appends resolved SkyBlockM custom block entries when the material list finishes counting.
 */
@Mixin(value = TaskCountBlocksBase.class, remap = false)
public abstract class TaskCountBlocksBaseMixin implements ICustomMaterialTask {

    @Unique
    private final LitematicaSkyBlockBridge.CustomMaterialAccumulator skyblockm$customAccumulator =
            new LitematicaSkyBlockBridge.CustomMaterialAccumulator();

    @Override
    public LitematicaSkyBlockBridge.CustomMaterialAccumulator skyblockm$getCustomAccumulator() {
        return this.skyblockm$customAccumulator;
    }

    @Redirect(
            method = "onStop",
            at = @At(
                    value = "INVOKE",
                    target = "Lfi/dy/masa/litematica/materials/IMaterialList;setMaterialListEntries(Ljava/util/List;)V"
            )
    )
    private void skyblockm$appendCustomMaterials(IMaterialList materialList, List<MaterialListEntry> entries) {
        if (LitematicaCompat.isMaterialListEnabled() && !this.skyblockm$customAccumulator.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            List<MaterialListEntry> customEntries = this.skyblockm$customAccumulator.buildEntries(mc != null ? mc.player : null);
            if (!customEntries.isEmpty()) {
                List<MaterialListEntry> merged = new ArrayList<>(entries.size() + customEntries.size());
                merged.addAll(entries);
                merged.addAll(customEntries);
                materialList.setMaterialListEntries(merged);
                return;
            }
        }
        materialList.setMaterialListEntries(entries);
    }
}
