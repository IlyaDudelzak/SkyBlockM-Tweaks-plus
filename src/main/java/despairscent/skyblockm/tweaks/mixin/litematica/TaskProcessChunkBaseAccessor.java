package despairscent.skyblockm.tweaks.mixin.litematica;

import fi.dy.masa.litematica.scheduler.tasks.TaskProcessChunkBase;
import fi.dy.masa.litematica.world.WorldSchematic;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = TaskProcessChunkBase.class, remap = false)
public interface TaskProcessChunkBaseAccessor {
    @Accessor("schematicWorld")
    WorldSchematic skyblockm$getSchematicWorld();

    @Accessor("clientWorld")
    ClientLevel skyblockm$getClientWorld();
}
