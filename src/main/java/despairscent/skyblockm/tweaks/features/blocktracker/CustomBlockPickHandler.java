package despairscent.skyblockm.tweaks.features.blocktracker;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Middle-click (pick-block) handler for SkyBlockM custom blocks.
 * <p>
 * Combines per-entity geometry raycasting (so aiming at a servo/filter/bus/terminal on a pipe or cable
 * picks the attachment instead of the pipe), strict canonical block identity (so different tiers of pipes
 * or storages never cross-match), empty-storage preference, and resolved texture matching.
 */
public final class CustomBlockPickHandler {

    private static final class PickTarget {
        final CustomBlockState blockState;
        final String modelId;
        final ItemStack displayStack;

        PickTarget(CustomBlockState blockState, String modelId, ItemStack displayStack) {
            this.blockState = blockState;
            this.modelId = modelId;
            this.displayStack = displayStack;
        }
    }

    private CustomBlockPickHandler() {
    }

    /**
     * Attempts to handle middle-click (pick block) for a SkyBlockM custom block.
     *
     * @return {@code true} if the pick action was handled (or suppressed for a barrier custom block),
     *         {@code false} to let vanilla pick-block proceed normally.
     */
    public static boolean tryPickCustomBlock(Minecraft client) {
        if (client == null || client.level == null || client.player == null || client.gameMode == null) {
            return false;
        }
        HitResult hit = client.hitResult;
        if (hit == null || hit.getType() == HitResult.Type.MISS) {
            return false;
        }

        LocalPlayer player = client.player;
        List<PickTarget> targets = new ArrayList<>();
        BlockPos hitBlockPos = null;
        boolean targetIsBarrier = false;

        if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof Display.ItemDisplay display) {
            hitBlockPos = display.blockPosition();
            targetIsBarrier = client.level.getBlockState(hitBlockPos).is(Blocks.BARRIER);
            addEntityTarget(targets, display);
            boolean hitAttachment = !targets.isEmpty()
                    && targets.get(0).blockState != null
                    && targets.get(0).blockState.getKind() == CustomBlockKind.ATTACHMENT;
            if (!hitAttachment) {
                addPosTargets(targets, hitBlockPos, display.getId());
            }
        } else if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof ItemFrame frame) {
            // Invisible ItemFrames on storages: resolve the storage block behind or at the frame
            BlockPos behind = frame.getPos().relative(frame.getDirection().getOpposite());
            BlockPos framePos = frame.getPos();
            if (client.level.getBlockState(behind).is(Blocks.BARRIER) && !CustomBlockWorldTracker.getBlocksAt(behind).isEmpty()) {
                hitBlockPos = behind;
                targetIsBarrier = true;
                addPosTargets(targets, behind, -1);
            } else if (client.level.getBlockState(framePos).is(Blocks.BARRIER) && !CustomBlockWorldTracker.getBlocksAt(framePos).isEmpty()) {
                hitBlockPos = framePos;
                targetIsBarrier = true;
                addPosTargets(targets, framePos, -1);
            } else {
                return false;
            }
        } else if (hit instanceof BlockHitResult blockHit) {
            hitBlockPos = blockHit.getBlockPos();
            BlockState bs = client.level.getBlockState(hitBlockPos);
            targetIsBarrier = bs.is(Blocks.BARRIER);

            // Raycast individual ItemDisplays at hitBlockPos so aiming at a servo/filter/bus picks it before the pipe
            Vec3 eyePos = player.getEyePosition(1.0f);
            Vec3 lookVec = player.getViewVector(1.0f);
            List<CustomBlockHitboxManager.RaycastEntityHit> rayHits =
                    CustomBlockHitboxManager.raycastEntitiesAt(client.level, hitBlockPos, eyePos, lookVec, 8.0);

            if (!rayHits.isEmpty()) {
                CustomBlockHitboxManager.RaycastEntityHit closest = rayHits.get(0);
                boolean closestIsAttachment = closest.tracked != null
                        && closest.tracked.getKind() == CustomBlockKind.ATTACHMENT;

                if (closestIsAttachment) {
                    // Player aimed specifically at a side attachment (servo, filter, bus, terminal) — do not pick host pipe
                    for (CustomBlockHitboxManager.RaycastEntityHit rh : rayHits) {
                        if (rh.tracked != null && rh.tracked.getKind() == CustomBlockKind.ATTACHMENT) {
                            addRaycastHitTarget(targets, rh);
                        }
                    }
                } else {
                    for (CustomBlockHitboxManager.RaycastEntityHit rh : rayHits) {
                        addRaycastHitTarget(targets, rh);
                    }
                }
            }

            if (targets.isEmpty()) {
                addPosTargets(targets, hitBlockPos, -1);
            }

            // Fallback: inspect live ItemDisplays at hitBlockPos with inflated AABB (handles entities at exact integer Y)
            if (targets.isEmpty() && targetIsBarrier) {
                final BlockPos targetPos = hitBlockPos;
                List<Display.ItemDisplay> displays = client.level.getEntitiesOfClass(
                        Display.ItemDisplay.class,
                        new AABB(targetPos).inflate(0.25),
                        e -> !e.isRemoved() && e.blockPosition().equals(targetPos)
                );
                for (Display.ItemDisplay d : displays) {
                    if (!CustomBlockHitboxManager.isOverlayDisplay(d)) {
                        addEntityTarget(targets, d);
                    }
                }
            }
        } else {
            return false;
        }

        if (targets.isEmpty()) {
            // Never let vanilla pick-block pick a random custom BARRIER item from inventory in survival
            return targetIsBarrier && !isCreativeMode(player);
        }

        Inventory inventory = player.getInventory();

        // Try each target candidate in priority order (raycast-hit entity / attachment first)
        for (PickTarget target : targets) {
            int matchedSlot = findBestMatchingInventorySlot(client, inventory, target);
            if (matchedSlot >= 0) {
                selectInventorySlot(player, client.gameMode, matchedSlot);
                return true;
            }
        }

        // If looking at a custom block backed by BARRIER in survival and we don't have the matching item,
        // suppress vanilla pick-block so vanilla doesn't pick an unrelated custom BARRIER block from inventory.
        return targetIsBarrier && !isCreativeMode(player);
    }

    /**
     * Finds the best matching inventory slot ({@code 0..35}) for an explicit SkyBlockM custom block state,
     * reusing the exact strict canonical ID + texture + empty-storage scoring rules.
     */
    public static int findBestMatchingSlotForState(
            Minecraft client,
            Inventory inventory,
            CustomBlockState state,
            String modelId,
            ItemStack displayStack
    ) {
        if (client == null || inventory == null) return -1;
        String effectiveModelId = modelId != null ? modelId : (state != null ? state.getModelId() : null);
        if (state == null && effectiveModelId == null && (displayStack == null || displayStack.isEmpty())) {
            return -1;
        }
        PickTarget target = new PickTarget(state, effectiveModelId, displayStack != null ? displayStack : ItemStack.EMPTY);
        return findBestMatchingInventorySlot(client, inventory, target);
    }

    /**
     * Selects or swaps the given player inventory slot ({@code 0..35}) into the active hotbar slot.
     */
    public static boolean pickInventorySlot(LocalPlayer player, MultiPlayerGameMode gameMode, int invSlot) {
        if (player == null || gameMode == null || invSlot < 0 || invSlot >= 36) {
            return false;
        }
        selectInventorySlot(player, gameMode, invSlot);
        return true;
    }

    /**
     * Returns {@code true} if {@code candidate} matches the target SkyBlockM custom block.
     */
    public static boolean doesStackMatchBlock(
            Minecraft client,
            ItemStack candidate,
            CustomBlockState targetState,
            String targetModelId,
            ItemStack targetDisplayStack
    ) {
        if (candidate == null || candidate.isEmpty()) return false;
        String effectiveModelId = targetModelId != null ? targetModelId : (targetState != null ? targetState.getModelId() : null);
        PickTarget target = new PickTarget(targetState, effectiveModelId, targetDisplayStack != null ? targetDisplayStack : ItemStack.EMPTY);
        ResourcePackBlockIndex.ModelTextureInfo targetTex = resolveTargetTextures(client, target);
        return scoreCandidate(client, candidate, target, targetTex) > 0;
    }

    /**
     * Counts the total number of items across the player's inventory (36 main slots + offhand)
     * that match the given SkyBlockM custom block.
     */
    public static int countMatchingInInventory(
            Minecraft client,
            Inventory inventory,
            CustomBlockState targetState,
            String targetModelId,
            ItemStack targetDisplayStack
    ) {
        if (inventory == null) return 0;
        String effectiveModelId = targetModelId != null ? targetModelId : (targetState != null ? targetState.getModelId() : null);
        PickTarget target = new PickTarget(targetState, effectiveModelId, targetDisplayStack != null ? targetDisplayStack : ItemStack.EMPTY);
        ResourcePackBlockIndex.ModelTextureInfo targetTex = resolveTargetTextures(client, target);
        int total = 0;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && scoreCandidate(client, stack, target, targetTex) > 0) {
                total += stack.getCount();
            }
        }
        // Also check offhand
        try {
            ItemStack offhand = inventory.player != null ? inventory.player.getOffhandItem() : ItemStack.EMPTY;
            if (!offhand.isEmpty() && scoreCandidate(client, offhand, target, targetTex) > 0) {
                total += offhand.getCount();
            }
        } catch (Throwable ignored) {}
        return total;
    }

    private static void addRaycastHitTarget(List<PickTarget> out, CustomBlockHitboxManager.RaycastEntityHit rh) {
        if (rh.tracked != null) {
            ItemStack stack = rh.display != null
                    ? CustomBlockWorldTracker.extractSyncedItemStack(rh.display)
                    : ItemStack.EMPTY;
            out.add(new PickTarget(rh.tracked.getState(), rh.tracked.getState().getModelId(), stack));
        } else if (rh.display != null) {
            addEntityTarget(out, rh.display);
        }
    }

    private static void addEntityTarget(List<PickTarget> out, Display.ItemDisplay display) {
        if (display == null) return;
        ItemStack stack = CustomBlockWorldTracker.extractSyncedItemStack(display);
        TrackedCustomBlock tracked = ModUtils.hasEntityId(display)
                ? CustomBlockWorldTracker.getBlockByEntityId(display.getId())
                : null;
        CustomBlockState state = tracked != null ? tracked.getState() : ResourcePackBlockIndex.resolveItemStack(stack);
        if (state != null && state.getKind() == CustomBlockKind.OVERLAY) {
            return;
        }
        String modelId = state != null ? state.getModelId() : ResourcePackBlockIndex.resolveItemModelId(stack);
        if (state != null || (modelId != null && !modelId.startsWith("minecraft:")) || !stack.isEmpty()) {
            out.add(new PickTarget(state, modelId, stack));
        }
    }

    private static void addPosTargets(List<PickTarget> out, BlockPos pos, int skipEntityId) {
        List<TrackedCustomBlock> trackedList = CustomBlockWorldTracker.getBlocksAt(pos);
        for (TrackedCustomBlock tracked : trackedList) {
            if (skipEntityId >= 0 && tracked.getEntityId() == skipEntityId) continue;
            if (tracked.getKind() == CustomBlockKind.OVERLAY) continue;
            out.add(new PickTarget(tracked.getState(), tracked.getState().getModelId(), ItemStack.EMPTY));
        }
    }

    private static int findBestMatchingInventorySlot(Minecraft client, Inventory inventory, PickTarget target) {
        ResourcePackBlockIndex.ModelTextureInfo targetTex = resolveTargetTextures(client, target);
        int selectedHotbar = getSelectedHotbarSlot(inventory);

        int bestSlot = -1;
        int bestScore = 0;

        for (int slot = 0; slot < 36; slot++) {
            ItemStack invStack = inventory.getItem(slot);
            if (invStack.isEmpty()) continue;

            int score = scoreCandidate(client, invStack, target, targetTex);
            if (score <= 0) continue;

            if (slot < 9) {
                score += 5;
                if (slot == selectedHotbar) {
                    score += 1;
                }
            }

            if (score > bestScore) {
                bestScore = score;
                bestSlot = slot;
            }
        }

        return bestSlot;
    }

    private static int scoreCandidate(
            Minecraft client,
            ItemStack invStack,
            PickTarget target,
            ResourcePackBlockIndex.ModelTextureInfo targetTex
    ) {
        CustomBlockState invState = ResourcePackBlockIndex.resolveItemStack(invStack);
        String invModelId = invState != null
                ? invState.getModelId()
                : ResourcePackBlockIndex.resolveItemModelId(invStack);

        String targetBlockId = resolveCanonicalBlockId(target.blockState, target.modelId);
        String invBlockId = resolveCanonicalBlockId(invState, invModelId);

        // Hard guard: two distinct known custom blocks (e.g. bronze pipe vs iron pipe, storage/1 vs storage/2)
        // must NEVER match each other via texture or fallback overlap.
        if (targetBlockId != null && invBlockId != null && !targetBlockId.equals(invBlockId)) {
            return 0;
        }
        // Hard guard: if target is a known custom block and candidate is an unrecognized barrier, never match it.
        if (targetBlockId != null && invBlockId == null && invStack.is(Items.BARRIER)) {
            return 0;
        }

        // 1. Canonical custom block ID match
        int idScore = 0;
        if (targetBlockId != null && targetBlockId.equals(invBlockId)) {
            idScore = invState != null ? 1000 : 920;
        }

        // 2. Texture match (works even when the display item/model differs completely from the inventory item/model)
        int textureScore = 0;
        if (targetTex != null && !targetTex.isEmpty()) {
            ResourcePackBlockIndex.ModelTextureInfo invTex = resolveStackTextures(client, invStack, invModelId);
            if (!invTex.isEmpty()) {
                int exactOverlap = countIntersection(targetTex.primaryTextures, invTex.primaryTextures);
                if (exactOverlap > 0) {
                    textureScore = 850 + Math.min(exactOverlap * 10, 40);
                } else {
                    int stemOverlap = countIntersection(targetTex.normalizedStems, invTex.normalizedStems);
                    if (stemOverlap > 0) {
                        textureScore = 750 + Math.min(stemOverlap * 10, 40);
                    }
                }
            }
        }

        int score = Math.max(textureScore, idScore);
        if (score <= 0) {
            return 0;
        }

        // Bonus when BOTH texture and canonical block identity agree
        if (textureScore > 0 && idScore > 0) {
            score += 40;
        }
        // Prefer inventory/placeable items (e.g. barrier with CMD over non-placeable crafting ingredients)
        if (invState != null && invState.isInventoryModel()) {
            score += 30;
        }
        if (invStack.is(Items.BARRIER)) {
            score += 20;
        }
        // For storages, strongly prefer an empty storage over one already containing items/fluids/gases
        if (isStorageBlockId(invBlockId) && !hasStoredStorageContents(invStack)) {
            score += 40;
        }

        return score;
    }

    static String resolveCanonicalBlockId(CustomBlockState state, String modelId) {
        if (state != null) {
            return state.getBlockId();
        }
        if (modelId != null) {
            return BlockModelClassifier.classifyItemModelToBlockId(modelId);
        }
        return null;
    }

    static boolean isStorageBlockId(String blockId) {
        if (blockId == null) return false;
        return blockId.startsWith("general:storage/")
                || blockId.startsWith("general:fluid_storage/")
                || blockId.startsWith("general:gas_storage/");
    }

    private static boolean hasStoredStorageContents(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        try {
            //? if >=1.21 {
            var customData = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
            if (customData == null) return false;
            net.minecraft.nbt.CompoundTag tag = customData.copyTag();
            return tag.contains("ItemStack") || tag.contains("Fluid") || tag.contains("FluidStack") || tag.contains("Gas");
            //?} else {
            /*if (!stack.hasTag() || stack.getTag() == null) return false;
            net.minecraft.nbt.CompoundTag tag = stack.getTag();
            return tag.contains("ItemStack") || tag.contains("Fluid") || tag.contains("FluidStack") || tag.contains("Gas");
            *///?}
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static ResourcePackBlockIndex.ModelTextureInfo resolveTargetTextures(Minecraft client, PickTarget target) {
        if (target.modelId != null) {
            ResourcePackBlockIndex.ModelTextureInfo info = ResourcePackBlockIndex.getModelTextures(target.modelId);
            if (!info.isEmpty()) {
                return info;
            }
        }
        if (target.displayStack != null && !target.displayStack.isEmpty()) {
            return extractLiveSpriteTextures(client, target.displayStack);
        }
        return ResourcePackBlockIndex.ModelTextureInfo.EMPTY;
    }

    private static ResourcePackBlockIndex.ModelTextureInfo resolveStackTextures(
            Minecraft client,
            ItemStack stack,
            String resolvedModelId
    ) {
        if (resolvedModelId != null && !resolvedModelId.startsWith("minecraft:")) {
            ResourcePackBlockIndex.ModelTextureInfo info = ResourcePackBlockIndex.getModelTextures(resolvedModelId);
            if (!info.isEmpty()) {
                return info;
            }
        }
        // Only fall back to live sprite extraction for items that have custom model data / custom item model
        if (resolvedModelId != null && !resolvedModelId.startsWith("minecraft:")) {
            return extractLiveSpriteTextures(client, stack);
        }
        if (stack.is(Items.BARRIER) && !Float.isNaN(ResourcePackBlockIndex.getCustomModelDataFloat(stack))) {
            return extractLiveSpriteTextures(client, stack);
        }
        return ResourcePackBlockIndex.ModelTextureInfo.EMPTY;
    }

    /**
     * Fallback sprite extraction directly from Minecraft's resolved item quads, used only if
     * JSON model texture resolution returned empty.
     */
    private static ResourcePackBlockIndex.ModelTextureInfo extractLiveSpriteTextures(Minecraft client, ItemStack stack) {
        if (client == null || stack == null || stack.isEmpty()) {
            return ResourcePackBlockIndex.ModelTextureInfo.EMPTY;
        }
        Set<String> textures = new LinkedHashSet<>();
        try {
            //? if >=1.21.8 {
            if (client.getItemModelResolver() != null) {
                var state = new net.minecraft.client.renderer.item.ItemStackRenderState();
                client.getItemModelResolver().updateForTopItem(
                        state, stack, net.minecraft.world.item.ItemDisplayContext.NONE, null, null, 0
                );
                if (state instanceof despairscent.skyblockm.tweaks.mixininner.IItemRenderStateAccessor itemAccessor) {
                    int layerCount = itemAccessor.skyblockm$getLayerCount();
                    var layers = itemAccessor.skyblockm$getLayers();
                    for (int l = 0; l < layerCount && l < layers.length; l++) {
                        var layer = layers[l];
                        if (!(layer instanceof despairscent.skyblockm.tweaks.mixininner.ILayerRenderStateAccessor layerAcc)) {
                            continue;
                        }
                        //? if >=26.3 {
                        /*var quads = layerAcc.skyblockm$getQuads();
                        *///?} else {
                        var quads = layer.prepareQuadList();
                        //?}
                        if (quads == null) continue;
                        for (var quad : quads) {
                            //? if >=26.1 {
                            /*var sp = quad.materialInfo().sprite();
                            *///?} else {
                            var sp = quad.sprite();
                            //?}
                            if (sp != null && sp.contents() != null) {
                                String name = BlockModelClassifier.normalizeTextureId(sp.contents().name().toString());
                                if (name != null && !BlockModelClassifier.isGenericSharedTexture(name)) {
                                    textures.add(name);
                                }
                            }
                        }
                    }
                }
            }
            //?} else {
            /*if (client.getItemRenderer() != null) {
                var model = client.getItemRenderer().getModel(stack, null, null, 0);
                if (model != null) {
                    var rand = net.minecraft.util.RandomSource.create(42L);
                    for (net.minecraft.core.Direction dir : new net.minecraft.core.Direction[]{
                            null, net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.EAST,
                            net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.WEST,
                            net.minecraft.core.Direction.UP, net.minecraft.core.Direction.DOWN
                    }) {
                        var quads = model.getQuads(null, dir, rand);
                        if (quads == null) continue;
                        for (var quad : quads) {
                            var sp = quad.getSprite();
                            if (sp != null && sp.contents() != null) {
                                String name = BlockModelClassifier.normalizeTextureId(sp.contents().name().toString());
                                if (name != null && !BlockModelClassifier.isGenericSharedTexture(name)) {
                                    textures.add(name);
                                }
                            }
                        }
                    }
                }
            }
            *///?}
        } catch (Throwable ignored) {
        }

        if (textures.isEmpty()) {
            return ResourcePackBlockIndex.ModelTextureInfo.EMPTY;
        }
        Set<String> stems = new LinkedHashSet<>();
        for (String tex : textures) {
            String stem = BlockModelClassifier.normalizeTextureStem(tex);
            if (stem != null && !stem.isEmpty()) {
                stems.add(stem);
            }
        }
        return new ResourcePackBlockIndex.ModelTextureInfo(
                Collections.unmodifiableSet(textures),
                Collections.unmodifiableSet(stems)
        );
    }

    private static int countIntersection(Set<String> a, Set<String> b) {
        if (a == null || b == null || a.isEmpty() || b.isEmpty()) return 0;
        int count = 0;
        for (String s : a) {
            if (b.contains(s)) {
                count++;
            }
        }
        return count;
    }

    private static void selectInventorySlot(LocalPlayer player, MultiPlayerGameMode gameMode, int invSlot) {
        Inventory inventory = player.getInventory();
        if (invSlot >= 0 && invSlot < 9) {
            setSelectedHotbarSlot(inventory, invSlot);
            gameMode.ensureHasSentCarriedItem();
            return;
        }
        if (invSlot >= 9 && invSlot < 36) {
            int hotbarSlot = inventory.getSuitableHotbarSlot();
            setSelectedHotbarSlot(inventory, hotbarSlot);
            gameMode.ensureHasSentCarriedItem();
            // In InventoryMenu, main inventory slots 9..35 have identical menu indices 9..35.
            ModUtils.clickContainerSlot(
                    gameMode,
                    player.inventoryMenu.containerId,
                    invSlot,
                    hotbarSlot,
                    ModUtils.CLICK_SWAP,
                    player
            );
        }
    }

    private static int getSelectedHotbarSlot(Inventory inventory) {
        //? if >=1.21.8 {
        return inventory.getSelectedSlot();
        //?} else {
        /*return inventory.selected;
        *///?}
    }

    private static void setSelectedHotbarSlot(Inventory inventory, int slot) {
        //? if >=1.21.8 {
        inventory.setSelectedSlot(slot);
        //?} else {
        /*inventory.selected = slot;
        *///?}
    }

    private static boolean isCreativeMode(LocalPlayer player) {
        //? if >=1.21 {
        return player.hasInfiniteMaterials();
        //?} else {
        /*return player.getAbilities().instabuild;
        *///?}
    }
}
