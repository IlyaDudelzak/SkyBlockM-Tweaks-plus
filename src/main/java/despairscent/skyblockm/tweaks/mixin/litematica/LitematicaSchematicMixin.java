package despairscent.skyblockm.tweaks.mixin.litematica;

import despairscent.skyblockm.tweaks.features.litematica.LitematicaCompat;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Ensures zero-size {@link Display.ItemDisplay} entities sitting on exact integer boundaries
 * (such as the bottom layer {@code y == minY} of a selection box) are captured when saving a schematic.
 */
@Mixin(value = LitematicaSchematic.class, remap = false)
public abstract class LitematicaSchematicMixin {

    @Redirect(
            method = "takeEntitiesFromWorldWithinChunk",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;",
                    remap = true
            )
    )
    private List<Entity> skyblockm$captureBoundaryItemDisplays(
            Level world,
            Entity except,
            AABB box,
            Predicate<? super Entity> predicate
    ) {
        if (!LitematicaCompat.isEnabled()) {
            return world.getEntities(except, box, predicate);
        }

        // Inflate slightly so zero-volume ItemDisplay AABBs at y == box.minY aren't rejected by strict inequality
        List<Entity> candidates = world.getEntities(except, box.inflate(0.05), predicate);
        if (candidates.isEmpty()) {
            return candidates;
        }

        int minX = (int) Math.floor(box.minX);
        int minY = (int) Math.floor(box.minY);
        int minZ = (int) Math.floor(box.minZ);
        int maxX = (int) Math.ceil(box.maxX);
        int maxY = (int) Math.ceil(box.maxY);
        int maxZ = (int) Math.ceil(box.maxZ);

        List<Entity> filtered = new ArrayList<>(candidates.size());
        for (Entity entity : candidates) {
            if (entity instanceof Display.ItemDisplay) {
                BlockPos bpos = entity.blockPosition();
                if (bpos.getX() >= minX && bpos.getX() < maxX
                        && bpos.getY() >= minY && bpos.getY() < maxY
                        && bpos.getZ() >= minZ && bpos.getZ() < maxZ) {
                    filtered.add(entity);
                }
            } else if (entity.getBoundingBox().intersects(box)) {
                filtered.add(entity);
            }
        }
        return filtered;
    }
}
