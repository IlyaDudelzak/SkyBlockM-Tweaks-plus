package despairscent.skyblockm.tweaks.mixininner;

import net.minecraft.world.entity.Entity;

public interface IClientWorldBakingAccess {
    void skyblockm$setEntityTickSuppressed(Entity entity, boolean suppressed);
    void skyblockm$setEntityRenderHidden(Entity entity, boolean hidden);
    void skyblockm$onEntityTracked(Entity entity);
    void skyblockm$onEntityUntracked(Entity entity);
    Iterable<Entity> skyblockm$getVisibleEntities();
}
