package despairscent.skyblockm.tweaks.features.blocktracker;

import despairscent.skyblockm.tweaks.ModUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Middle-click (pick-block) handler for SkyBlockM custom blocks.
 * <p>
 * Because the {@link ItemStack} inside a world {@link Display.ItemDisplay} frequently uses a different
 * underlying item and/or model variant than the placeable item in the player's inventory (e.g.
 * {@code dirt[14] -> vacuum_freezer/completed_on} vs {@code barrier[2670] -> vacuum_freezer/controller},
 * or {@code nether_gold_ore[8] -> pipes:bronze/fluid/000000} vs {@code barrier[11164] -> pipes:bronze/fluid/inventory},
 * or {@code barrier[2051] -> furnace_on} vs {@code barrier[2750] -> furnace_inventory}),
 * matching combines canonical resource-pack block identity, item-to-block mapping, and resolved texture matching.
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

        List<PickTarget> targets = new ArrayList<>();
        BlockPos hitBlockPos = null;
        boolean targetIsBarrier = false;

        if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof Display.ItemDisplay display) {
            hitBlockPos = display.blockPosition();
            targetIsBarrier = client.level.getBlockState(hitBlockPos).is(Blocks.BARRIER);
            addEntityTarget(targets, display);
            addPosTargets(targets, hitBlockPos, display.getId());
        } else if (hit instanceof BlockHitResult blockHit) {
            hitBlockPos = blockHit.getBlockPos();
            BlockState bs = client.level.getBlockState(hitBlockPos);
            targetIsBarrier = bs.is(Blocks.BARRIER);
            addPosTargets(targets, hitBlockPos, -1);

            // Fallback: inspect live ItemDisplays at hitBlockPos even if their model isn't in models/block/
            if (targets.isEmpty() && targetIsBarrier) {
                List<Display.ItemDisplay> displays = client.level.getEntitiesOfClass(
                        Display.ItemDisplay.class, new AABB(hitBlockPos), e -> !e.isRemoved()
                );
                for (Display.ItemDisplay d : displays) {
                    addEntityTarget(targets, d);
                }
            }
        } else {
            return false;
        }

        if (targets.isEmpty()) {
            return false;
        }

        LocalPlayer player = client.player;
        Inventory inventory = player.getInventory();

        // Try each target candidate in priority order (hit entity / primary block first, attachments second)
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

    private static void addEntityTarget(List<PickTarget> out, Display.ItemDisplay display) {
        if (display == null) return;
        ItemStack stack = CustomBlockWorldTracker.extractSyncedItemStack(display);
        TrackedCustomBlock tracked = CustomBlockWorldTracker.getBlockByEntityId(display.getId());
        CustomBlockState state = tracked != null ? tracked.getState() : ResourcePackBlockIndex.resolveItemStack(stack);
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

        // 1. Texture match (works even when the display item/model differs completely from the inventory item/model)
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

        // 2. Canonical custom block ID match (handles multiblock completed_on -> controller, wire/copper/100000 -> inventory, etc.)
        int idScore = 0;
        if (target.blockState != null) {
            if (invState != null && target.blockState.getBlockId().equals(invState.getBlockId())) {
                idScore = 1000;
            } else if (invModelId != null) {
                String mappedBlockId = BlockModelClassifier.classifyItemModelToBlockId(invModelId);
                if (mappedBlockId != null && target.blockState.getBlockId().equals(mappedBlockId)) {
                    idScore = 920;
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

        return score;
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
