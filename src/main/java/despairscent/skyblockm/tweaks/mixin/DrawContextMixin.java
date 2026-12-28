package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils;
import despairscent.skyblockm.tweaks.features.renderiteminside.ItemInsideResolver;

//? if >=1.21.11 {
import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.config.Config;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.List;
import net.minecraft.client.Minecraft;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;

import static despairscent.skyblockm.tweaks.ModUtils.CLIENT;
import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

//? if >=26.1 {
/*@Mixin(GuiGraphicsExtractor.class)
*///?} else {
@Mixin(GuiGraphics.class)
//?}
public abstract class DrawContextMixin {

    @Shadow @Final private Minecraft minecraft;

    @Shadow @Final private Matrix3x2fStack pose;

    //? if >=26.1 {
    /*@Shadow protected abstract void item(LivingEntity entity, Level world, ItemStack stack, int x, int y, int seed);
    *///?} else {
    @Shadow protected abstract void renderItem(LivingEntity entity, Level world, ItemStack stack, int x, int y, int seed);
    //?}

    @Unique
    private boolean isRenderingItemInside = false;

    @Unique
    private boolean didPushOriginalMatrix = false;

    //? if >=26.1 {
    /*@Inject(method = "item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V",
            at = @At("HEAD"), cancellable = true)
    *///?} else {
    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V",
            at = @At("HEAD"), cancellable = true)
    //?}
    private void drawItemInjectHead(LivingEntity entity, Level world, ItemStack itemStack, int x, int y, int seed, CallbackInfo ci) {
        if (isRenderingItemInside) {
            return;
        }
        if (!CONFIG.renderItemInside.enabled ||
                !itemStack.has(DataComponents.CUSTOM_MODEL_DATA) ||
                !itemStack.has(DataComponents.CUSTOM_DATA)) {
            return;
        }

        CustomModelData cmd = itemStack.get(DataComponents.CUSTOM_MODEL_DATA);
        int modelId = (cmd != null && cmd.getFloat(0) != null) ? Math.round(cmd.getFloat(0)) : 0;
        CompoundTag customData = itemStack.get(DataComponents.CUSTOM_DATA).copyTag();

        ItemStack itemInside;
        boolean drawOriginal;
        int bgColor;

        if (itemStack.getItem() == Items.PAPER && modelId == 7301) {
            if (!customData.contains("ElectricStorage.RecipeResults") ||
                    !testRender(CONFIG.renderItemInside.esPattern)) {
                return;
            }
            drawOriginal = CONFIG.renderItemInside.esPattern.drawOriginal;
            bgColor = CONFIG.renderItemInside.esPattern.bgColor;
            itemInside = itemStackFromNbtPre1_20_5(
                    customData.getListOrEmpty("ElectricStorage.RecipeResults")
                            .getCompoundOrEmpty(0));
        } else if (itemStack.getItem() == Items.BARRIER && ((modelId >= 1010 && modelId <= 1013) || (modelId >= 1020 && modelId <= 1023))) {
            if (!customData.contains("ItemStack") ||
                    !testRender(CONFIG.renderItemInside.storage)) {
                return;
            }
            drawOriginal = CONFIG.renderItemInside.storage.drawOriginal;
            bgColor = CONFIG.renderItemInside.storage.bgColor;
            itemInside = itemStackFromNbtPre1_20_5(customData.getCompoundOrEmpty("ItemStack"));
        } else if (itemStack.getItem() == Items.IRON_HORSE_ARMOR && modelId == 2001) {
            if (!testRender(CONFIG.renderItemInside.crystalMemory)) {
                return;
            }
            drawOriginal = CONFIG.renderItemInside.crystalMemory.drawOriginal;
            bgColor = CONFIG.renderItemInside.crystalMemory.bgColor;
            itemInside = itemStackFromCrystalMemory(customData);
            if (itemInside == null) {
                return;
            }
        } else {
            return;
        }

        if (itemInside != null && !itemInside.isEmpty()) {
            if (bgColor >>> 24 != 0) {
                //? if >=26.1 {
                /*((GuiGraphicsExtractor) (Object) this).fill(x, y, x + 16, y + 16, bgColor);
                *///?} else {
                ((GuiGraphics) (Object) this).fill(x, y, x + 16, y + 16, bgColor);
                //?}
            }

            isRenderingItemInside = true;
            try {
                //? if >=26.1 {
                /*this.item(entity, world, itemInside, x, y, seed);
                *///?} else {
                this.renderItem(entity, world, itemInside, x, y, seed);
                //?}
            } finally {
                isRenderingItemInside = false;
            }

            if (drawOriginal) {
                this.pose.pushMatrix();
                this.pose.translate(x + 8.0f, y);
                this.pose.scale(0.5f, 0.5f);
                this.pose.translate(-x, -y);
                didPushOriginalMatrix = true;
            } else {
                ci.cancel();
            }
        }
    }

    //? if >=26.1 {
    /*@Inject(method = "item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V",
            at = @At("RETURN"))
    *///?} else {
    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V",
            at = @At("RETURN"))
    //?}
    private void drawItemInjectReturn(LivingEntity entity, Level world, ItemStack itemStack, int x, int y, int seed, CallbackInfo ci) {
        if (didPushOriginalMatrix) {
            this.pose.popMatrix();
            didPushOriginalMatrix = false;
        }
    }

    @Unique
    private static boolean testRender(Config.RenderItemInsideItemSetup itemSetup) {
        net.minecraft.client.gui.screens.Screen screen = ModUtils.getScreen(CLIENT);
        return itemSetup.enabled && (itemSetup.renderAlways ||
                (screen != null && ModUtils.hasShiftDown()) ||
                (itemSetup instanceof Config.RenderItemInsideItemSetupEsPattern itemSetupEsPattern &&
                        itemSetupEsPattern.forceRenderInsideInterface && ModUtils.testCustomScreen(screen, "electric_storage:interfaces", "\u0003")));
    }

    @Unique
    private static ItemStack itemStackFromCrystalMemory(CompoundTag nbt) {
        Item item;
        int modelId;
        item_definition:
        {
            if (nbt.getCompoundOrEmpty("StoredItem_Display") instanceof CompoundTag nbtStoredItem &&
                    nbtStoredItem.contains("id") &&
                    nbtStoredItem.contains("CustomModelData")) {
                item = BuiltInRegistries.ITEM.getValue(Identifier.tryParse(nbtStoredItem.getStringOr("id", "")));
                if (item != Items.AIR) {
                    modelId = nbtStoredItem.getIntOr("CustomModelData", 0);
                    break item_definition;
                }
            }

            if (nbt.contains("StoredItem")) {
                String identifierStr = nbt.getStringOr("StoredItem", "");

                item = BuiltInRegistries.ITEM.getValue(Identifier.tryParse(identifierStr));
                if (item != Items.AIR) {
                    modelId = 0;
                    break item_definition;
                }

                // TODO: удалить [по ненадобности] после обновы сервера
                switch (identifierStr) {
                    case "general:tin_ingot":
                        item = Items.PAPER;
                        modelId = 204;
                        break item_definition;
                    case "general:bronze_ingot":
                        item = Items.PAPER;
                        modelId = 304;
                        break item_definition;
                    case "general:steel_ingot":
                        item = Items.PAPER;
                        modelId = 1104;
                        break item_definition;
                    case "general:lead_ingot":
                        item = Items.PAPER;
                        modelId = 1004;
                        break item_definition;
                    case "electricity:iridium_shard":
                        item = Items.PAPER;
                        modelId = 4015;
                        break item_definition;
                    case "electricity:sunnarium_shard":
                        item = Items.PAPER;
                        modelId = 4019;
                        break item_definition;
                    case "electricity:silica":
                        item = Items.PAPER;
                        modelId = 4010;
                        break item_definition;
                    case "quantum:enderium":
                        item = Items.PAPER;
                        modelId = 8002;
                        break item_definition;
                }
            }

            return null;
        }

        ItemStack stack = new ItemStack(item);
        if (modelId != 0) {
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float) modelId), List.of(), List.of(), List.of()));
        }
        return stack;
    }

    @Unique
    private static ItemStack itemStackFromNbtPre1_20_5(CompoundTag stackNbt) {
        return ItemInsideResolver.resolveItemInside(stackNbt);
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(
            //? if >=26.1 {
            /*method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            *///?} else {
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            //?}
            at = @org.spongepowered.asm.mixin.injection.At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private String suppressVanillaStackCountText(String stackCountText, net.minecraft.client.gui.Font textRenderer, ItemStack stack, int x, int y) {
        if (CONFIG != null && CONFIG.terminalStackCount != null && CONFIG.terminalStackCount.enabled && !stack.isEmpty()) {
            if (StoredCountUtils.hasAnyTerminalOverlay(stack)) {
                return "";
            }
        }
        return stackCountText;
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            //? if >=26.1 {
            /*method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            *///?} else {
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            //?}
            at = @org.spongepowered.asm.mixin.injection.At("TAIL")
    )
    private void drawStoredCountOverlay(net.minecraft.client.gui.Font textRenderer, ItemStack stack, int x, int y, String stackCountText, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (CONFIG != null && CONFIG.terminalStackCount != null && CONFIG.terminalStackCount.enabled && !stack.isEmpty()) {
            String count = StoredCountUtils.getStoredCountFormatted(stack);
            boolean hasAutocraft = StoredCountUtils.hasAutocraft(stack);
            boolean right = true;
            boolean upper = false;

            if (CONFIG.terminalStackCount.cleanTitle && StoredCountUtils.isElectricStorageScreen()) {
                StoredCountUtils.ViaBridgeOverlayInfo overlay = StoredCountUtils.parseViaBridgeOverlay(stack);
                if (overlay != null) {
                    if (count == null && !hasAutocraft) {
                        count = overlay.text();
                        right = overlay.right();
                        upper = overlay.upper();
                    }
                    if (!hasAutocraft && overlay.hasPlusBadge()) {
                        hasAutocraft = true;
                    }
                }
            }

            if (count != null) {
                boolean isPlus = "+".equals(count);
                float scale = (float) (isPlus ? CONFIG.terminalStackCount.scalePlus : CONFIG.terminalStackCount.scaleDigits);
                if (scale <= 0.05f) {
                    scale = isPlus ? 1.0f : 0.58f;
                }
                this.pose.pushMatrix();
                this.pose.translate(x, y);
                this.pose.scale(scale, scale);
                int textX;
                if (!right) {
                    textX = 0;
                } else {
                    textX = isPlus ? (int) ((17.0f / scale) - textRenderer.width(count)) : (int) ((16.0f / scale) - textRenderer.width(count) - 0.5f);
                }
                int textY;
                if (upper) {
                    textY = 0;
                } else {
                    textY = isPlus ? (int) ((17.0f / scale) - textRenderer.lineHeight + 1.0f) : (int) ((16.0f / scale) - textRenderer.lineHeight + 0.5f);
                }
                //? if >=26.1 {
                /*((GuiGraphicsExtractor) (Object) this).text(textRenderer, count, textX, textY, 0xFFFFFFFF, true);
                *///?} else {
                ((GuiGraphics) (Object) this).drawString(textRenderer, count, textX, textY, 0xFFFFFFFF, true);
                //?}
                this.pose.popMatrix();
            }

            if (hasAutocraft) {
                float scale = (float) CONFIG.terminalStackCount.scalePlus;
                if (scale <= 0.05f) {
                    scale = 1.0f;
                }
                this.pose.pushMatrix();
                this.pose.translate(x, y);
                this.pose.scale(scale, scale);
                int textX = (int) ((17.0f / scale) - textRenderer.width("+"));
                int textY = 0;
                //? if >=26.1 {
                /*((GuiGraphicsExtractor) (Object) this).text(textRenderer, "+", textX, textY, 0xFFFFFFFF, true);
                *///?} else {
                ((GuiGraphics) (Object) this).drawString(textRenderer, "+", textX, textY, 0xFFFFFFFF, true);
                //?}
                this.pose.popMatrix();
            }
        }
    }

}
//?} elif =1.21.8 {
/*import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.config.Config;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;

import static despairscent.skyblockm.tweaks.ModUtils.CLIENT;
import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(GuiGraphics.class)
public abstract class DrawContextMixin {

    @Shadow @Final private Minecraft minecraft;

    @Shadow @Final private Matrix3x2fStack pose;

    @Shadow protected abstract void renderItem(LivingEntity entity, Level world, ItemStack stack, int x, int y, int seed);

    @Unique
    private boolean isRenderingItemInside = false;

    @Unique
    private boolean didPushOriginalMatrix = false;

    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V",
            at = @At("HEAD"), cancellable = true)
    private void drawItemInjectHead(LivingEntity entity, Level world, ItemStack itemStack, int x, int y, int seed, CallbackInfo ci) {
        if (isRenderingItemInside) {
            return;
        }
        if (!CONFIG.renderItemInside.enabled ||
                !itemStack.has(DataComponents.CUSTOM_MODEL_DATA) ||
                !itemStack.has(DataComponents.CUSTOM_DATA)) {
            return;
        }

        CustomModelData cmd = itemStack.get(DataComponents.CUSTOM_MODEL_DATA);
        int modelId = (cmd != null && cmd.getFloat(0) != null) ? Math.round(cmd.getFloat(0)) : 0;
        CompoundTag customData = itemStack.get(DataComponents.CUSTOM_DATA).getUnsafe();

        ItemStack itemInside;
        boolean drawOriginal;
        int bgColor;

        if (itemStack.getItem() == Items.PAPER && modelId == 7301) {
            if (!customData.contains("ElectricStorage.RecipeResults") ||
                    !testRender(CONFIG.renderItemInside.esPattern)) {
                return;
            }
            drawOriginal = CONFIG.renderItemInside.esPattern.drawOriginal;
            bgColor = CONFIG.renderItemInside.esPattern.bgColor;
            itemInside = itemStackFromNbtPre1_20_5(
                    customData.getListOrEmpty("ElectricStorage.RecipeResults")
                            .getCompoundOrEmpty(0));
        } else if (itemStack.getItem() == Items.BARRIER && ((modelId >= 1010 && modelId <= 1013) || (modelId >= 1020 && modelId <= 1023))) {
            if (!customData.contains("ItemStack") ||
                    !testRender(CONFIG.renderItemInside.storage)) {
                return;
            }
            drawOriginal = CONFIG.renderItemInside.storage.drawOriginal;
            bgColor = CONFIG.renderItemInside.storage.bgColor;
            itemInside = itemStackFromNbtPre1_20_5(customData.getCompoundOrEmpty("ItemStack"));
        } else if (itemStack.getItem() == Items.IRON_HORSE_ARMOR && modelId == 2001) {
            if (!testRender(CONFIG.renderItemInside.crystalMemory)) {
                return;
            }
            drawOriginal = CONFIG.renderItemInside.crystalMemory.drawOriginal;
            bgColor = CONFIG.renderItemInside.crystalMemory.bgColor;
            itemInside = itemStackFromCrystalMemory(customData);
            if (itemInside == null) {
                return;
            }
        } else {
            return;
        }

        if (itemInside != null && !itemInside.isEmpty()) {
            if (bgColor >>> 24 != 0) {
                ((GuiGraphics) (Object) this).fill(x, y, x + 16, y + 16, bgColor);
            }

            isRenderingItemInside = true;
            try {
                this.renderItem(entity, world, itemInside, x, y, seed);
            } finally {
                isRenderingItemInside = false;
            }

            if (drawOriginal) {
                this.pose.pushMatrix();
                this.pose.translate(x + 8.0f, y);
                this.pose.scale(0.5f, 0.5f);
                this.pose.translate(-x, -y);
                didPushOriginalMatrix = true;
            } else {
                ci.cancel();
            }
        }
    }

    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V",
            at = @At("RETURN"))
    private void drawItemInjectReturn(LivingEntity entity, Level world, ItemStack itemStack, int x, int y, int seed, CallbackInfo ci) {
        if (didPushOriginalMatrix) {
            this.pose.popMatrix();
            didPushOriginalMatrix = false;
        }
    }

    @Unique
    private static boolean testRender(Config.RenderItemInsideItemSetup itemSetup) {
        return itemSetup.enabled && (itemSetup.renderAlways ||
                (CLIENT.screen != null && Screen.hasShiftDown()) ||
                (itemSetup instanceof Config.RenderItemInsideItemSetupEsPattern itemSetupEsPattern &&
                        itemSetupEsPattern.forceRenderInsideInterface && ModUtils.testCustomScreen(CLIENT.screen, "electric_storage:interfaces", "\u0003")));
    }

    @Unique
    private static ItemStack itemStackFromCrystalMemory(CompoundTag nbt) {
        Item item;
        int modelId;
        item_definition:
        {
            if (nbt.getCompoundOrEmpty("StoredItem_Display") instanceof CompoundTag nbtStoredItem &&
                    nbtStoredItem.contains("id") &&
                    nbtStoredItem.contains("CustomModelData")) {
                item = BuiltInRegistries.ITEM.getValue(ResourceLocation.tryParse(nbtStoredItem.getStringOr("id", "")));
                if (item != Items.AIR) {
                    modelId = nbtStoredItem.getIntOr("CustomModelData", 0);
                    break item_definition;
                }
            }

            if (nbt.contains("StoredItem")) {
                String identifierStr = nbt.getStringOr("StoredItem", "");

                item = BuiltInRegistries.ITEM.getValue(ResourceLocation.tryParse(identifierStr));
                if (item != Items.AIR) {
                    modelId = 0;
                    break item_definition;
                }

                // TODO: удалить [по ненадобности] после обновы сервера
                switch (identifierStr) {
                    case "general:tin_ingot":
                        item = Items.PAPER;
                        modelId = 204;
                        break item_definition;
                    case "general:bronze_ingot":
                        item = Items.PAPER;
                        modelId = 304;
                        break item_definition;
                    case "general:steel_ingot":
                        item = Items.PAPER;
                        modelId = 1104;
                        break item_definition;
                    case "general:lead_ingot":
                        item = Items.PAPER;
                        modelId = 1004;
                        break item_definition;
                    case "electricity:iridium_shard":
                        item = Items.PAPER;
                        modelId = 4015;
                        break item_definition;
                    case "electricity:sunnarium_shard":
                        item = Items.PAPER;
                        modelId = 4019;
                        break item_definition;
                    case "electricity:silica":
                        item = Items.PAPER;
                        modelId = 4010;
                        break item_definition;
                    case "quantum:enderium":
                        item = Items.PAPER;
                        modelId = 8002;
                        break item_definition;
                }
            }

            return null;
        }

        ItemStack stack = new ItemStack(item);
        if (modelId != 0) {
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float) modelId), List.of(), List.of(), List.of()));
        }
        return stack;
    }

    @Unique
    private static ItemStack itemStackFromNbtPre1_20_5(CompoundTag stackNbt) {
        return ItemInsideResolver.resolveItemInside(stackNbt);
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @org.spongepowered.asm.mixin.injection.At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private String suppressVanillaStackCountText(String stackCountText, net.minecraft.client.gui.Font textRenderer, ItemStack stack, int x, int y) {
        if (CONFIG != null && CONFIG.terminalStackCount != null && CONFIG.terminalStackCount.enabled && !stack.isEmpty()) {
            if (StoredCountUtils.hasAnyTerminalOverlay(stack)) {
                return "";
            }
        }
        return stackCountText;
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @org.spongepowered.asm.mixin.injection.At("TAIL")
    )
    private void drawStoredCountOverlay(net.minecraft.client.gui.Font textRenderer, ItemStack stack, int x, int y, String stackCountText, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (CONFIG != null && CONFIG.terminalStackCount != null && CONFIG.terminalStackCount.enabled && !stack.isEmpty()) {
            String count = StoredCountUtils.getStoredCountFormatted(stack);
            boolean hasAutocraft = StoredCountUtils.hasAutocraft(stack);
            boolean right = true;
            boolean upper = false;

            if (CONFIG.terminalStackCount.cleanTitle && StoredCountUtils.isElectricStorageScreen()) {
                StoredCountUtils.ViaBridgeOverlayInfo overlay = StoredCountUtils.parseViaBridgeOverlay(stack);
                if (overlay != null) {
                    if (count == null && !hasAutocraft) {
                        count = overlay.text();
                        right = overlay.right();
                        upper = overlay.upper();
                    }
                    if (!hasAutocraft && overlay.hasPlusBadge()) {
                        hasAutocraft = true;
                    }
                }
            }

            if (count != null) {
                boolean isPlus = "+".equals(count);
                float scale = (float) (isPlus ? CONFIG.terminalStackCount.scalePlus : CONFIG.terminalStackCount.scaleDigits);
                if (scale <= 0.05f) {
                    scale = isPlus ? 1.0f : 0.58f;
                }
                this.pose.pushMatrix();
                this.pose.translate(x, y);
                this.pose.scale(scale, scale);
                int textX;
                if (!right) {
                    textX = 0;
                } else {
                    textX = isPlus ? (int) ((17.0f / scale) - textRenderer.width(count)) : (int) ((16.0f / scale) - textRenderer.width(count) - 0.5f);
                }
                int textY;
                if (upper) {
                    textY = 0;
                } else {
                    textY = isPlus ? (int) ((17.0f / scale) - textRenderer.lineHeight + 1.0f) : (int) ((16.0f / scale) - textRenderer.lineHeight + 0.5f);
                }
                ((GuiGraphics) (Object) this).drawString(textRenderer, count, textX, textY, 0xFFFFFFFF, true);
                this.pose.popMatrix();
            }

            if (hasAutocraft) {
                float scale = (float) CONFIG.terminalStackCount.scalePlus;
                if (scale <= 0.05f) {
                    scale = 1.0f;
                }
                this.pose.pushMatrix();
                this.pose.translate(x, y);
                this.pose.scale(scale, scale);
                int textX = (int) ((17.0f / scale) - textRenderer.width("+"));
                int textY = 0;
                ((GuiGraphics) (Object) this).drawString(textRenderer, "+", textX, textY, 0xFFFFFFFF, true);
                this.pose.popMatrix();
            }
        }
    }

}
*///?} elif =1.21.3 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;
import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.config.Config;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;

import static despairscent.skyblockm.tweaks.ModUtils.CLIENT;
import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(GuiGraphics.class)
public class DrawContextMixin {

    @Shadow @Final private Minecraft minecraft;

    @Shadow @Final private PoseStack pose;

    @Shadow @Final private MultiBufferSource.BufferSource bufferSource;

    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
            at = @At("HEAD"))
    private void drawItemInjectHead(LivingEntity entity, Level world, ItemStack itemStack, int x, int y, int seed, int z, CallbackInfo ci) {
        if (!CONFIG.renderItemInside.enabled ||
                !itemStack.has(DataComponents.CUSTOM_MODEL_DATA) ||
                !itemStack.has(DataComponents.CUSTOM_DATA)) {
            return;
        }

        int modelId = itemStack.get(DataComponents.CUSTOM_MODEL_DATA).value();
        CompoundTag customData = itemStack.get(DataComponents.CUSTOM_DATA).getUnsafe();

        int bgColor;
        if (itemStack.getItem() == Items.PAPER && modelId == 7301) {
            if (!customData.contains("ElectricStorage.RecipeResults") ||
                    !testRender(CONFIG.renderItemInside.esPattern)) {
                return;
            }
            bgColor = CONFIG.renderItemInside.esPattern.bgColor;
        } else if (itemStack.getItem() == Items.BARRIER && ((modelId >= 1010 && modelId <= 1013) || (modelId >= 1020 && modelId <= 1023))) {
            if (!customData.contains("ItemStack") ||
                    !testRender(CONFIG.renderItemInside.storage)) {
                return;
            }
            bgColor = CONFIG.renderItemInside.storage.bgColor;
        } else if (itemStack.getItem() == Items.IRON_HORSE_ARMOR && modelId == 2001) {
            if (!customData.contains("StoredItem") ||
                    !testRender(CONFIG.renderItemInside.crystalMemory)) {
                return;
            }
            bgColor = CONFIG.renderItemInside.crystalMemory.bgColor;
        } else {
            return;
        }

        if (bgColor >>> 24 != 0) {
            this.pose.pushPose();
            this.pose.translate(x, y, 1);
            ((GuiGraphics) (Object) this).fill(RenderType.guiOverlay(),0, 0, 16, 16, bgColor);
            this.pose.popPose();
        }
    }

    @Redirect(
            method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V"
            )
    )
    private void redirectRenderItem(ItemRenderer itemRenderer, ItemStack stack, ItemDisplayContext renderMode, boolean leftHanded, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay, BakedModel model, LivingEntity entity, Level world, ItemStack itemStack, int x, int y, int seed, int z) {
        if (!CONFIG.renderItemInside.enabled ||
                !itemStack.has(DataComponents.CUSTOM_MODEL_DATA) ||
                !itemStack.has(DataComponents.CUSTOM_DATA)) {
            itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
            return;
        }

        int modelId = itemStack.get(DataComponents.CUSTOM_MODEL_DATA).value();
        CompoundTag customData = itemStack.get(DataComponents.CUSTOM_DATA).getUnsafe();

        ItemStack itemInside;
        boolean drawOriginal;
        if (itemStack.getItem() == Items.PAPER && modelId == 7301) {
            if (!customData.contains("ElectricStorage.RecipeResults") ||
                    !testRender(CONFIG.renderItemInside.esPattern)) {
                itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
                return;
            }
            drawOriginal = CONFIG.renderItemInside.esPattern.drawOriginal;
            itemInside = itemStackFromNbtPre1_20_5(
                    customData.getList("ElectricStorage.RecipeResults", Tag.TAG_COMPOUND)
                            .getCompound(0));
        } else if (itemStack.getItem() == Items.BARRIER && ((modelId >= 1010 && modelId <= 1013) || (modelId >= 1020 && modelId <= 1023))) {
            if (!customData.contains("ItemStack") ||
                    !testRender(CONFIG.renderItemInside.storage)) {
                itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
                return;
            }
            drawOriginal = CONFIG.renderItemInside.storage.drawOriginal;
            itemInside = itemStackFromNbtPre1_20_5(customData.getCompound("ItemStack"));
        } else if (itemStack.getItem() == Items.IRON_HORSE_ARMOR && modelId == 2001) {
            if (!testRender(CONFIG.renderItemInside.crystalMemory)) {
                itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
                return;
            }
            drawOriginal = CONFIG.renderItemInside.crystalMemory.drawOriginal;
            itemInside = itemStackFromCrystalMemory(customData);
            if (itemInside == null) {
                itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
                return;
            }
        } else {
            itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
            return;
        }

        if (itemInside == null || itemInside.isEmpty()) {
            itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
            return;
        }

        BakedModel itemInsideModel = this.minecraft.getItemRenderer().getModel(itemInside, world, entity, seed);

        if (itemInsideModel.usesBlockLight()) {
            Lighting.setupFor3DItems();
        } else {
            Lighting.setupForFlatItems();
        }

        itemRenderer.render(itemInside, ItemDisplayContext.GUI, false, matrices, vertexConsumers, light, overlay, itemInsideModel);
        ((GuiGraphics) (Object) this).flush();

        if (drawOriginal) {
            matrices.pushPose();
            matrices.translate(0.25f, -0.25f, 1f);
            matrices.scale(0.5f, 0.5f, 1f);

            if (model.usesBlockLight()) {
                Lighting.setupFor3DItems();
            } else {
                Lighting.setupForFlatItems();
            }

            itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
            ((GuiGraphics) (Object) this).flush();
            matrices.popPose();
        }

        if (model.usesBlockLight()) {
            Lighting.setupFor3DItems();
        } else {
            Lighting.setupForFlatItems();
        }
    }

    @Unique
    private static boolean testRender(Config.RenderItemInsideItemSetup itemSetup) {
        return itemSetup.enabled && (itemSetup.renderAlways ||
                (CLIENT.screen != null && Screen.hasShiftDown()) ||
                (itemSetup instanceof Config.RenderItemInsideItemSetupEsPattern itemSetupEsPattern &&
                        itemSetupEsPattern.forceRenderInsideInterface && ModUtils.testCustomScreen(CLIENT.screen, "electric_storage:interfaces", "\u0003")));
    }

    @Unique
    private static ItemStack itemStackFromCrystalMemory(CompoundTag nbt) {
        Item item;
        int modelId;
        item_definition:
        {
            if (nbt.get("StoredItem_Display") instanceof CompoundTag nbtStoredItem &&
                    nbtStoredItem.contains("id", Tag.TAG_STRING) &&
                    nbtStoredItem.contains("CustomModelData", Tag.TAG_ANY_NUMERIC)) {
                item = BuiltInRegistries.ITEM.getValue(ResourceLocation.tryParse(nbtStoredItem.getString("id")));
                if (item != Items.AIR) {
                    modelId = nbtStoredItem.getInt("CustomModelData");
                    break item_definition;
                }
            }

            if (nbt.contains("StoredItem", Tag.TAG_STRING)) {
                String identifierStr = nbt.getString("StoredItem");

                item = BuiltInRegistries.ITEM.getValue(ResourceLocation.tryParse(identifierStr));
                if (item != Items.AIR) {
                    modelId = 0;
                    break item_definition;
                }

                // TODO: удалить [по ненадобности] после обновы сервера
                switch (identifierStr) {
                    case "general:tin_ingot":
                        item = Items.PAPER;
                        modelId = 204;
                        break item_definition;
                    case "general:bronze_ingot":
                        item = Items.PAPER;
                        modelId = 304;
                        break item_definition;
                    case "general:steel_ingot":
                        item = Items.PAPER;
                        modelId = 1104;
                        break item_definition;
                    case "general:lead_ingot":
                        item = Items.PAPER;
                        modelId = 1004;
                        break item_definition;
                    case "electricity:iridium_shard":
                        item = Items.PAPER;
                        modelId = 4015;
                        break item_definition;
                    case "electricity:sunnarium_shard":
                        item = Items.PAPER;
                        modelId = 4019;
                        break item_definition;
                    case "electricity:silica":
                        item = Items.PAPER;
                        modelId = 4010;
                        break item_definition;
                    case "quantum:enderium":
                        item = Items.PAPER;
                        modelId = 8002;
                        break item_definition;
                }
            }

            return null;
        }

        ItemStack stack = new ItemStack(item);
        if (modelId != 0) {
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(modelId));
        }
        return stack;
    }

    @Unique
    private static ItemStack itemStackFromNbtPre1_20_5(CompoundTag stackNbt) {
        return ItemInsideResolver.resolveItemInside(stackNbt);
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @org.spongepowered.asm.mixin.injection.At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private String suppressVanillaStackCountText(String stackCountText, net.minecraft.client.gui.Font textRenderer, ItemStack stack, int x, int y) {
        if (CONFIG != null && CONFIG.terminalStackCount != null && CONFIG.terminalStackCount.enabled && !stack.isEmpty()) {
            if (despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils.getStoredCountFormatted(stack) != null || despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils.hasAutocraft(stack)) {
                return "";
            }
        }
        return stackCountText;
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @org.spongepowered.asm.mixin.injection.At("TAIL")
    )
    private void drawStoredCountOverlay(net.minecraft.client.gui.Font textRenderer, ItemStack stack, int x, int y, String stackCountText, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (CONFIG != null && CONFIG.terminalStackCount != null && CONFIG.terminalStackCount.enabled && !stack.isEmpty()) {
            String count = despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils.getStoredCountFormatted(stack);
            if (count != null) {
                boolean isPlus = "+".equals(count);
                float scale = (float) (isPlus ? CONFIG.terminalStackCount.scalePlus : CONFIG.terminalStackCount.scaleDigits);
                if (scale <= 0.05f) {
                    scale = isPlus ? 1.0f : 0.58f;
                }
                this.pose.pushPose();
                this.pose.translate(x, y, 200.0f);
                this.pose.scale(scale, scale, 1.0f);
                int textX = isPlus ? (int) ((17.0f / scale) - textRenderer.width(count)) : (int) ((16.0f / scale) - textRenderer.width(count) - 0.5f);
                int textY = isPlus ? (int) ((17.0f / scale) - textRenderer.lineHeight + 1.0f) : (int) ((16.0f / scale) - textRenderer.lineHeight + 0.5f);
                ((GuiGraphics) (Object) this).drawString(textRenderer, count, textX, textY, 0xFFFFFFFF, true);
                this.pose.popPose();
            }

            if (despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils.hasAutocraft(stack)) {
                float scale = (float) CONFIG.terminalStackCount.scalePlus;
                if (scale <= 0.05f) {
                    scale = 1.0f;
                }
                this.pose.pushPose();
                this.pose.translate(x, y, 200.0f);
                this.pose.scale(scale, scale, 1.0f);
                int textX = (int) ((17.0f / scale) - textRenderer.width("+"));
                int textY = 0;
                ((GuiGraphics) (Object) this).drawString(textRenderer, "+", textX, textY, 0xFFFFFFFF, true);
                this.pose.popPose();
            }
        }
    }

}
*///?} elif =1.21.1 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;
import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.config.Config;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;

import static despairscent.skyblockm.tweaks.ModUtils.CLIENT;
import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(GuiGraphics.class)
public class DrawContextMixin {

    @Shadow @Final private Minecraft minecraft;

    @Shadow @Final private PoseStack pose;

    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
            at = @At("HEAD"))
    private void drawItemInjectHead(LivingEntity entity, Level world, ItemStack itemStack, int x, int y, int seed, int z, CallbackInfo ci) {
        if (!CONFIG.renderItemInside.enabled ||
                !itemStack.has(DataComponents.CUSTOM_MODEL_DATA) ||
                !itemStack.has(DataComponents.CUSTOM_DATA)) {
            return;
        }

        int modelId = itemStack.get(DataComponents.CUSTOM_MODEL_DATA).value();
        CompoundTag customData = itemStack.get(DataComponents.CUSTOM_DATA).getUnsafe();

        int bgColor;
        if (itemStack.getItem() == Items.PAPER && modelId == 7301) {
            if (!customData.contains("ElectricStorage.RecipeResults") ||
                    !testRender(CONFIG.renderItemInside.esPattern)) {
                return;
            }
            bgColor = CONFIG.renderItemInside.esPattern.bgColor;
        } else if (itemStack.getItem() == Items.BARRIER && ((modelId >= 1010 && modelId <= 1013) || (modelId >= 1020 && modelId <= 1023))) {
            if (!customData.contains("ItemStack") ||
                    !testRender(CONFIG.renderItemInside.storage)) {
                return;
            }
            bgColor = CONFIG.renderItemInside.storage.bgColor;
        } else if (itemStack.getItem() == Items.IRON_HORSE_ARMOR && modelId == 2001) {
            if (!customData.contains("StoredItem") ||
                    !testRender(CONFIG.renderItemInside.crystalMemory)) {
                return;
            }
            bgColor = CONFIG.renderItemInside.crystalMemory.bgColor;
        } else {
            return;
        }

        if (bgColor >>> 24 != 0) {
            this.pose.pushPose();
            this.pose.translate(x, y, 1);
            ((GuiGraphics) (Object) this).fill(RenderType.guiOverlay(),0, 0, 16, 16, bgColor);
            this.pose.popPose();
        }
    }

    @Redirect(
            method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V"
            )
    )
    private void redirectRenderItem(ItemRenderer itemRenderer, ItemStack stack, ItemDisplayContext renderMode, boolean leftHanded, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay, BakedModel model, LivingEntity entity, Level world, ItemStack itemStack, int x, int y, int seed, int z) {
        if (!CONFIG.renderItemInside.enabled ||
                !itemStack.has(DataComponents.CUSTOM_MODEL_DATA) ||
                !itemStack.has(DataComponents.CUSTOM_DATA)) {
            itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
            return;
        }

        int modelId = itemStack.get(DataComponents.CUSTOM_MODEL_DATA).value();
        CompoundTag customData = itemStack.get(DataComponents.CUSTOM_DATA).getUnsafe();

        ItemStack itemInside;
        boolean drawOriginal;
        if (itemStack.getItem() == Items.PAPER && modelId == 7301) {
            if (!customData.contains("ElectricStorage.RecipeResults") ||
                    !testRender(CONFIG.renderItemInside.esPattern)) {
                itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
                return;
            }
            drawOriginal = CONFIG.renderItemInside.esPattern.drawOriginal;
            itemInside = itemStackFromNbtPre1_20_5(
                    customData.getList("ElectricStorage.RecipeResults", Tag.TAG_COMPOUND)
                            .getCompound(0));
        } else if (itemStack.getItem() == Items.BARRIER && ((modelId >= 1010 && modelId <= 1013) || (modelId >= 1020 && modelId <= 1023))) {
            if (!customData.contains("ItemStack") ||
                    !testRender(CONFIG.renderItemInside.storage)) {
                itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
                return;
            }
            drawOriginal = CONFIG.renderItemInside.storage.drawOriginal;
            itemInside = itemStackFromNbtPre1_20_5(customData.getCompound("ItemStack"));
        } else if (itemStack.getItem() == Items.IRON_HORSE_ARMOR && modelId == 2001) {
            if (!testRender(CONFIG.renderItemInside.crystalMemory)) {
                itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
                return;
            }
            drawOriginal = CONFIG.renderItemInside.crystalMemory.drawOriginal;
            itemInside = itemStackFromCrystalMemory(customData);
            if (itemInside == null) {
                itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
                return;
            }
        } else {
            itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
            return;
        }

        if (itemInside == null || itemInside.isEmpty()) {
            itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
            return;
        }

        BakedModel itemInsideModel = this.minecraft.getItemRenderer().getModel(itemInside, world, entity, seed);

        if (itemInsideModel.usesBlockLight()) {
            Lighting.setupFor3DItems();
        } else {
            Lighting.setupForFlatItems();
        }

        itemRenderer.render(itemInside, ItemDisplayContext.GUI, false, matrices, vertexConsumers, light, overlay, itemInsideModel);
        ((GuiGraphics) (Object) this).flush();

        if (drawOriginal) {
            matrices.pushPose();
            matrices.translate(0.25f, -0.25f, 1f);
            matrices.scale(0.5f, 0.5f, 1f);

            if (model.usesBlockLight()) {
                Lighting.setupFor3DItems();
            } else {
                Lighting.setupForFlatItems();
            }

            itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
            ((GuiGraphics) (Object) this).flush();
            matrices.popPose();
        }

        if (model.usesBlockLight()) {
            Lighting.setupFor3DItems();
        } else {
            Lighting.setupForFlatItems();
        }
    }

    @Unique
    private static boolean testRender(Config.RenderItemInsideItemSetup itemSetup) {
        return itemSetup.enabled && (itemSetup.renderAlways ||
                (CLIENT.screen != null && Screen.hasShiftDown()) ||
                (itemSetup instanceof Config.RenderItemInsideItemSetupEsPattern itemSetupEsPattern &&
                        itemSetupEsPattern.forceRenderInsideInterface && ModUtils.testCustomScreen(CLIENT.screen, "electric_storage:interfaces", "\u0003")));
    }

    @Unique
    private static ItemStack itemStackFromCrystalMemory(CompoundTag nbt) {
        Item item;
        int modelId;
        item_definition:
        {
            if (nbt.get("StoredItem_Display") instanceof CompoundTag nbtStoredItem &&
                    nbtStoredItem.contains("id", Tag.TAG_STRING) &&
                    nbtStoredItem.contains("CustomModelData", Tag.TAG_ANY_NUMERIC)) {
                item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(nbtStoredItem.getString("id")));
                if (item != Items.AIR) {
                    modelId = nbtStoredItem.getInt("CustomModelData");
                    break item_definition;
                }
            }

            if (nbt.contains("StoredItem", Tag.TAG_STRING)) {
                String identifierStr = nbt.getString("StoredItem");

                item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(identifierStr));
                if (item != Items.AIR) {
                    modelId = 0;
                    break item_definition;
                }

                // TODO: удалить [по ненадобности] после обновы сервера
                switch (identifierStr) {
                    case "general:tin_ingot":
                        item = Items.PAPER;
                        modelId = 204;
                        break item_definition;
                    case "general:bronze_ingot":
                        item = Items.PAPER;
                        modelId = 304;
                        break item_definition;
                    case "general:steel_ingot":
                        item = Items.PAPER;
                        modelId = 1104;
                        break item_definition;
                    case "general:lead_ingot":
                        item = Items.PAPER;
                        modelId = 1004;
                        break item_definition;
                    case "electricity:iridium_shard":
                        item = Items.PAPER;
                        modelId = 4015;
                        break item_definition;
                    case "electricity:sunnarium_shard":
                        item = Items.PAPER;
                        modelId = 4019;
                        break item_definition;
                    case "electricity:silica":
                        item = Items.PAPER;
                        modelId = 4010;
                        break item_definition;
                    case "quantum:enderium":
                        item = Items.PAPER;
                        modelId = 8002;
                        break item_definition;
                }
            }

            return null;
        }

        ItemStack stack = new ItemStack(item);
        if (modelId != 0) {
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(modelId));
        }
        return stack;
    }

    @Unique
    private static ItemStack itemStackFromNbtPre1_20_5(CompoundTag stackNbt) {
        return ItemInsideResolver.resolveItemInside(stackNbt);
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @org.spongepowered.asm.mixin.injection.At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private String suppressVanillaStackCountText(String stackCountText, net.minecraft.client.gui.Font textRenderer, ItemStack stack, int x, int y) {
        if (CONFIG != null && CONFIG.terminalStackCount != null && CONFIG.terminalStackCount.enabled && !stack.isEmpty()) {
            if (despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils.getStoredCountFormatted(stack) != null || despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils.hasAutocraft(stack)) {
                return "";
            }
        }
        return stackCountText;
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @org.spongepowered.asm.mixin.injection.At("TAIL")
    )
    private void drawStoredCountOverlay(net.minecraft.client.gui.Font textRenderer, ItemStack stack, int x, int y, String stackCountText, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (CONFIG != null && CONFIG.terminalStackCount != null && CONFIG.terminalStackCount.enabled && !stack.isEmpty()) {
            String count = despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils.getStoredCountFormatted(stack);
            if (count != null) {
                boolean isPlus = "+".equals(count);
                float scale = (float) (isPlus ? CONFIG.terminalStackCount.scalePlus : CONFIG.terminalStackCount.scaleDigits);
                if (scale <= 0.05f) {
                    scale = isPlus ? 1.0f : 0.58f;
                }
                this.pose.pushPose();
                this.pose.translate(x, y, 200.0f);
                this.pose.scale(scale, scale, 1.0f);
                int textX = isPlus ? (int) ((17.0f / scale) - textRenderer.width(count)) : (int) ((16.0f / scale) - textRenderer.width(count) - 0.5f);
                int textY = isPlus ? (int) ((17.0f / scale) - textRenderer.lineHeight + 1.0f) : (int) ((16.0f / scale) - textRenderer.lineHeight + 0.5f);
                ((GuiGraphics) (Object) this).drawString(textRenderer, count, textX, textY, 0xFFFFFFFF, true);
                this.pose.popPose();
            }

            if (despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils.hasAutocraft(stack)) {
                float scale = (float) CONFIG.terminalStackCount.scalePlus;
                if (scale <= 0.05f) {
                    scale = 1.0f;
                }
                this.pose.pushPose();
                this.pose.translate(x, y, 200.0f);
                this.pose.scale(scale, scale, 1.0f);
                int textX = (int) ((17.0f / scale) - textRenderer.width("+"));
                int textY = 0;
                ((GuiGraphics) (Object) this).drawString(textRenderer, "+", textX, textY, 0xFFFFFFFF, true);
                this.pose.popPose();
            }
        }
    }

}
*///?} else {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.config.Config;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;

import static despairscent.skyblockm.tweaks.ModUtils.CLIENT;
import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(GuiGraphics.class)
public class DrawContextMixin {

    @Shadow @Final private Minecraft minecraft;

    @Shadow @Final private PoseStack pose;

    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
            at = @At("HEAD"))
    private void drawItemInjectHead(LivingEntity entity, Level world, ItemStack itemStack, int x, int y, int seed, int z, CallbackInfo ci) {
        if (!CONFIG.renderItemInside.enabled || !itemStack.hasTag()) {
            return;
        }

        int modelId = ModUtils.getCustomModelId(itemStack);

        int bgColor;
        if (itemStack.getItem() == Items.PAPER && modelId == 7301) {
            if (!itemStack.getTag().contains("ElectricStorage.RecipeResults") ||
                    !testRender(CONFIG.renderItemInside.esPattern)) {
                return;
            }
            bgColor = CONFIG.renderItemInside.esPattern.bgColor;
        } else if (itemStack.getItem() == Items.BARRIER && ((modelId >= 1010 && modelId <= 1013) || (modelId >= 1020 && modelId <= 1023))) {
            if (!itemStack.getTag().contains("ItemStack") ||
                    !testRender(CONFIG.renderItemInside.storage)) {
                return;
            }
            bgColor = CONFIG.renderItemInside.storage.bgColor;
        } else if (itemStack.getItem() == Items.IRON_HORSE_ARMOR && modelId == 2001) {
            if (!itemStack.getTag().contains("StoredItem") ||
                    !testRender(CONFIG.renderItemInside.crystalMemory)) {
                return;
            }
            bgColor = CONFIG.renderItemInside.crystalMemory.bgColor;
        } else {
            return;
        }

        if (bgColor >>> 24 != 0) {
            this.pose.pushPose();
            this.pose.translate(x, y, 1);
            ((GuiGraphics) (Object) this).fill(RenderType.guiOverlay(),0, 0, 16, 16, bgColor);
            this.pose.popPose();
        }
    }

    @Redirect(
            method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V"
            )
    )
    private void redirectRenderItem(ItemRenderer itemRenderer, ItemStack stack, ItemDisplayContext renderMode, boolean leftHanded, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay, BakedModel model, LivingEntity entity, Level world, ItemStack itemStack, int x, int y, int seed, int z) {
        if (!CONFIG.renderItemInside.enabled || !itemStack.hasTag()) {
            itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
            return;
        }

        int modelId = ModUtils.getCustomModelId(itemStack);

        ItemStack itemInside;
        boolean drawOriginal;
        if (itemStack.getItem() == Items.PAPER && modelId == 7301) {
            if (!itemStack.getTag().contains("ElectricStorage.RecipeResults") ||
                    !testRender(CONFIG.renderItemInside.esPattern)) {
                itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
                return;
            }
            drawOriginal = CONFIG.renderItemInside.esPattern.drawOriginal;
            itemInside = ItemInsideResolver.resolveItemInside(
                    itemStack.getTag().getList("ElectricStorage.RecipeResults", Tag.TAG_COMPOUND)
                            .getCompound(0));
        } else if (itemStack.getItem() == Items.BARRIER && ((modelId >= 1010 && modelId <= 1013) || (modelId >= 1020 && modelId <= 1023))) {
            if (!itemStack.getTag().contains("ItemStack") ||
                    !testRender(CONFIG.renderItemInside.storage)) {
                itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
                return;
            }
            drawOriginal = CONFIG.renderItemInside.storage.drawOriginal;
            itemInside = ItemInsideResolver.resolveItemInside(itemStack.getTag().getCompound("ItemStack"));
        } else if (itemStack.getItem() == Items.IRON_HORSE_ARMOR && modelId == 2001) {
            if (!testRender(CONFIG.renderItemInside.crystalMemory)) {
                itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
                return;
            }
            drawOriginal = CONFIG.renderItemInside.crystalMemory.drawOriginal;
            itemInside = itemStackFromCrystalMemory(itemStack.getTag());
            if (itemInside == null) {
                itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
                return;
            }
        } else {
            itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
            return;
        }

        if (itemInside == null || itemInside.isEmpty()) {
            itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
            return;
        }

        BakedModel itemInsideModel = this.minecraft.getItemRenderer().getModel(itemInside, world, entity, seed);

        if (itemInsideModel.usesBlockLight()) {
            Lighting.setupFor3DItems();
        } else {
            Lighting.setupForFlatItems();
        }

        itemRenderer.render(itemInside, ItemDisplayContext.GUI, false, matrices, vertexConsumers, light, overlay, itemInsideModel);
        ((GuiGraphics) (Object) this).flush();

        if (drawOriginal) {
            matrices.pushPose();
            matrices.translate(0.25f, -0.25f, 1f);
            matrices.scale(0.5f, 0.5f, 1f);

            if (model.usesBlockLight()) {
                Lighting.setupFor3DItems();
            } else {
                Lighting.setupForFlatItems();
            }

            itemRenderer.render(stack, renderMode, leftHanded, matrices, vertexConsumers, light, overlay, model);
            ((GuiGraphics) (Object) this).flush();
            matrices.popPose();
        }

        if (model.usesBlockLight()) {
            Lighting.setupFor3DItems();
        } else {
            Lighting.setupForFlatItems();
        }
    }

    @Unique
    private static boolean testRender(Config.RenderItemInsideItemSetup itemSetup) {
        return itemSetup.enabled && (itemSetup.renderAlways ||
                (CLIENT.screen != null && Screen.hasShiftDown()) ||
                (itemSetup instanceof Config.RenderItemInsideItemSetupEsPattern itemSetupEsPattern &&
                        itemSetupEsPattern.forceRenderInsideInterface && ModUtils.testCustomScreen(CLIENT.screen, "electric_storage:interfaces", "\u0003")));
    }

    @Unique
    private static ItemStack itemStackFromCrystalMemory(CompoundTag nbt) {
        Item item;
        int modelId;
        item_definition:
        {
            if (nbt.get("StoredItem_Display") instanceof CompoundTag nbtStoredItem &&
                    nbtStoredItem.contains("id", Tag.TAG_STRING) &&
                    nbtStoredItem.contains("CustomModelData", Tag.TAG_ANY_NUMERIC)) {
                item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(nbtStoredItem.getString("id")));
                if (item != Items.AIR) {
                    modelId = nbtStoredItem.getInt("CustomModelData");
                    break item_definition;
                }
            }

            if (nbt.contains("StoredItem", Tag.TAG_STRING)) {
                String identifierStr = nbt.getString("StoredItem");

                item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(identifierStr));
                if (item != Items.AIR) {
                    modelId = 0;
                    break item_definition;
                }

                // TODO: удалить [по ненадобности] после обновы сервера
                switch (identifierStr) {
                    case "general:tin_ingot":
                        item = Items.PAPER;
                        modelId = 204;
                        break item_definition;
                    case "general:bronze_ingot":
                        item = Items.PAPER;
                        modelId = 304;
                        break item_definition;
                    case "general:steel_ingot":
                        item = Items.PAPER;
                        modelId = 1104;
                        break item_definition;
                    case "general:lead_ingot":
                        item = Items.PAPER;
                        modelId = 1004;
                        break item_definition;
                    case "electricity:iridium_shard":
                        item = Items.PAPER;
                        modelId = 4015;
                        break item_definition;
                    case "electricity:sunnarium_shard":
                        item = Items.PAPER;
                        modelId = 4019;
                        break item_definition;
                    case "electricity:silica":
                        item = Items.PAPER;
                        modelId = 4010;
                        break item_definition;
                    case "quantum:enderium":
                        item = Items.PAPER;
                        modelId = 8002;
                        break item_definition;
                }
            }

            return null;
        }

        ItemStack stack = new ItemStack(item);
        if (modelId != 0) {
            CompoundTag nbtCustomData = new CompoundTag();
            nbtCustomData.putInt("CustomModelData", modelId);
            stack.setTag(nbtCustomData);
        }
        return stack;
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @org.spongepowered.asm.mixin.injection.At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private String suppressVanillaStackCountText(String stackCountText, net.minecraft.client.gui.Font textRenderer, ItemStack stack, int x, int y) {
        if (CONFIG != null && CONFIG.terminalStackCount != null && CONFIG.terminalStackCount.enabled && !stack.isEmpty()) {
            if (despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils.getStoredCountFormatted(stack) != null || despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils.hasAutocraft(stack)) {
                return "";
            }
        }
        return stackCountText;
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @org.spongepowered.asm.mixin.injection.At("TAIL")
    )
    private void drawStoredCountOverlay(net.minecraft.client.gui.Font textRenderer, ItemStack stack, int x, int y, String stackCountText, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (CONFIG != null && CONFIG.terminalStackCount != null && CONFIG.terminalStackCount.enabled && !stack.isEmpty()) {
            String count = despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils.getStoredCountFormatted(stack);
            if (count != null) {
                boolean isPlus = "+".equals(count);
                float scale = (float) (isPlus ? CONFIG.terminalStackCount.scalePlus : CONFIG.terminalStackCount.scaleDigits);
                if (scale <= 0.05f) {
                    scale = isPlus ? 1.0f : 0.58f;
                }
                this.pose.pushPose();
                this.pose.translate(x, y, 200.0f);
                this.pose.scale(scale, scale, 1.0f);
                int textX = isPlus ? (int) ((17.0f / scale) - textRenderer.width(count)) : (int) ((16.0f / scale) - textRenderer.width(count) - 0.5f);
                int textY = isPlus ? (int) ((17.0f / scale) - textRenderer.lineHeight + 1.0f) : (int) ((16.0f / scale) - textRenderer.lineHeight + 0.5f);
                ((GuiGraphics) (Object) this).drawString(textRenderer, count, textX, textY, 0xFFFFFFFF, true);
                this.pose.popPose();
            }

            if (despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils.hasAutocraft(stack)) {
                float scale = (float) CONFIG.terminalStackCount.scalePlus;
                if (scale <= 0.05f) {
                    scale = 1.0f;
                }
                this.pose.pushPose();
                this.pose.translate(x, y, 200.0f);
                this.pose.scale(scale, scale, 1.0f);
                int textX = (int) ((17.0f / scale) - textRenderer.width("+"));
                int textY = 0;
                ((GuiGraphics) (Object) this).drawString(textRenderer, "+", textX, textY, 0xFFFFFFFF, true);
                this.pose.popPose();
            }
        }
    }

}
*///?}
