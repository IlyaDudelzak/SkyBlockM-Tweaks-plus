package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockWorldTracker;
import despairscent.skyblockm.tweaks.features.blocktracker.ResourcePackBlockIndex;
import despairscent.skyblockm.tweaks.features.itemdisplay.IBakedDisplay;
import despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager;
import despairscent.skyblockm.tweaks.features.wrench.WrenchInstantBreakManager;
import despairscent.skyblockm.tweaks.mixininner.IClientWorldBakingAccess;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTickList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(value = ClientLevel.class, priority = 100)
public abstract class ClientWorldMixin implements IClientWorldBakingAccess {

    @Shadow
    @Final
    EntityTickList tickingEntities;

    @Shadow
    public abstract Iterable<Entity> entitiesForRendering();

    @Unique
    private final Int2ObjectOpenHashMap<Entity> skyblockm$visibleEntities = new Int2ObjectOpenHashMap<>();

    @Override
    public void skyblockm$setEntityTickSuppressed(Entity entity, boolean suppressed) {
        if (entity == null) return;
        if (suppressed) {
            this.tickingEntities.remove(entity);
        } else if (!entity.isRemoved()) {
            this.tickingEntities.add(entity);
        }
    }

    @Override
    public void skyblockm$setEntityRenderHidden(Entity entity, boolean hidden) {
        if (entity == null) return;
        if (hidden) {
            this.skyblockm$visibleEntities.remove(entity.getId());
        } else if (!entity.isRemoved()) {
            this.skyblockm$visibleEntities.put(entity.getId(), entity);
        }
    }

    @Override
    public void skyblockm$onEntityTracked(Entity entity) {
        if (entity == null) return;
        CustomBlockWorldTracker.onEntityTracked(entity);
        boolean hidden = CONFIG != null && CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.enabled
                && entity instanceof IBakedDisplay baked
                && (baked.skyblockm$isBaked() || baked.skyblockm$isPendingBake());
        if (!hidden) {
            this.skyblockm$visibleEntities.put(entity.getId(), entity);
        }
    }

    @Override
    public void skyblockm$onEntityUntracked(Entity entity) {
        if (entity == null) return;
        this.skyblockm$visibleEntities.remove(entity.getId());
        CustomBlockWorldTracker.onEntityUntracked(entity);
        if (entity instanceof net.minecraft.world.entity.Display.ItemDisplay) {
            ItemDisplayBakingManager.removeEntityById(entity.getId());
        }
    }

    @Override
    public Iterable<Entity> skyblockm$getVisibleEntities() {
        if (CONFIG != null && CONFIG.itemDisplayBaking != null
                && CONFIG.itemDisplayBaking.enabled && CONFIG.itemDisplayBaking.hideBakeableEntities) {
            return this.skyblockm$visibleEntities.values();
        }
        return this.entitiesForRendering();
    }

    @Inject(method = "setServerVerifiedBlockState", at = @At("HEAD"))
    private void onHandleBlockUpdate(BlockPos pos, BlockState state, int flags, CallbackInfo ci) {
        WrenchInstantBreakManager.onServerBlockUpdate(pos, state);
        ItemDisplayBakingManager.onBlockChanged(pos, state);
        CustomBlockWorldTracker.onBlockChanged(pos, state);
    }

    @Inject(method = "setBlocksDirty", at = @At("HEAD"), require = 0)
    private void onScheduleBlockRerenderIfNeeded(BlockPos pos, BlockState oldState, BlockState newState, CallbackInfo ci) {
        if (oldState.is(net.minecraft.world.level.block.Blocks.BARRIER) || newState.is(net.minecraft.world.level.block.Blocks.BARRIER)) {
            ItemDisplayBakingManager.onBlockChanged(pos, newState);
        }
        if (ResourcePackBlockIndex.isOverriddenVanillaBlock(oldState.getBlock())
                || ResourcePackBlockIndex.isOverriddenVanillaBlock(newState.getBlock())) {
            CustomBlockWorldTracker.onBlockChanged(pos, newState);
        }
    }

    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void onTickEntity(Entity entity, CallbackInfo ci) {
        if (CONFIG != null && CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.enabled
                && entity instanceof IBakedDisplay baked && baked.skyblockm$isBaked() && !baked.skyblockm$isPendingBake()) {
            ci.cancel();
        }
    }

    @Inject(method = "removeEntity", at = @At("HEAD"))
    private void onRemoveEntity(int entityId, Entity.RemovalReason reason, CallbackInfo ci) {
        this.skyblockm$visibleEntities.remove(entityId);
        ItemDisplayBakingManager.removeEntityById(entityId);
        CustomBlockWorldTracker.onEntityRemoved(entityId);
    }
}
