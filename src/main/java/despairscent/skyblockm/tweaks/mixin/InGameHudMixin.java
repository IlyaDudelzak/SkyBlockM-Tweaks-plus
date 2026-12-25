package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule;
import despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule.PhantomSlot;
//? if >=1.21.8 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?} elif =1.21.3 {
/*import net.minecraft.client.render.RenderLayer;
import java.util.function.Function;
*///?}
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
//? if >=1.21 {
import net.minecraft.client.render.RenderTickCounter;
//?}
//? if >=1.20.5 {
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
//?} else {
/*import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
*///?}
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(InGameHud.class)
public class InGameHudMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    //? if >=1.20.4 {
    @Shadow
    @Final
    private static Identifier HOTBAR_OFFHAND_RIGHT_TEXTURE;
    //?} else {
    /*@Shadow
    @Final
    private static Identifier WIDGETS_TEXTURE;
    *///?}

    //? if <1.21 {
    /*@Shadow
    private int scaledWidth;

    @Shadow
    private int scaledHeight;
    *///?}

    @Shadow
    private PlayerEntity getCameraPlayer() {
        throw new AssertionError();
    }

    //? if >=1.21 {
    @Shadow
    private void renderHotbarItem(DrawContext context, int x, int y, RenderTickCounter tickCounter, PlayerEntity player, ItemStack stack, int seed) {
        throw new AssertionError();
    }
    //?} else {
    /*@Shadow
    private void renderHotbarItem(DrawContext context, int x, int y, float f, PlayerEntity player, ItemStack stack, int seed) {
        throw new AssertionError();
    }
    *///?}

    //? if >=1.21.8 {
    @Redirect(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V",
                    ordinal = 1))
    private void renderPhantomSlotAndSelection(DrawContext context, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
        PlayerEntity player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.client) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            PhantomSlot active = PhantomKnowledgeBookModule.getSelectedSlot(this.client);
            int centerX = context.getScaledWindowWidth() / 2;
            int slotY = context.getScaledWindowHeight() - 23;
            for (int i = 0; i < enabled.size(); i++) {
                int boxX = PhantomKnowledgeBookModule.getSlotBoxX(centerX, player, i);
                context.drawGuiTexture(pipeline, HOTBAR_OFFHAND_RIGHT_TEXTURE, 29, 24, 7, 0, boxX, slotY, 22, 24);
                if (enabled.get(i) == active) {
                    x = PhantomKnowledgeBookModule.getSelectionX(centerX, player, i);
                }
            }
        }
        context.drawGuiTexture(pipeline, sprite, x, y, width, height);
    }

    @Inject(method = "renderHotbar", at = @At("TAIL"))
    private void renderPhantomBookItem(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        PlayerEntity player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.client) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int centerX = context.getScaledWindowWidth() / 2;
            int itemY = context.getScaledWindowHeight() - 16 - 3;
            for (int i = 0; i < enabled.size(); i++) {
                int itemX = PhantomKnowledgeBookModule.getItemX(centerX, player, i);
                this.renderHotbarItem(context, itemX, itemY, tickCounter, player, PhantomKnowledgeBookModule.getStack(enabled.get(i)), 100 + i);
            }
        }
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V",
                    ordinal = 4),
            index = 2,
            require = 0)
    private int shiftAttackIndicatorBgX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIIIIIII)V",
                    ordinal = 0),
            index = 6,
            require = 0)
    private int shiftAttackIndicatorProgressX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }
    //?} elif =1.21.3 {
    /*@Redirect(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIII)V",
                    ordinal = 1))
    private void renderPhantomSlotAndSelection(DrawContext context, Function<Identifier, RenderLayer> renderLayers, Identifier sprite, int x, int y, int width, int height) {
        PlayerEntity player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.client) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            PhantomSlot active = PhantomKnowledgeBookModule.getSelectedSlot(this.client);
            int centerX = context.getScaledWindowWidth() / 2;
            int slotY = context.getScaledWindowHeight() - 23;
            for (int i = 0; i < enabled.size(); i++) {
                int boxX = PhantomKnowledgeBookModule.getSlotBoxX(centerX, player, i);
                context.drawGuiTexture(renderLayers, HOTBAR_OFFHAND_RIGHT_TEXTURE, 29, 24, 7, 0, boxX, slotY, 22, 24);
                if (enabled.get(i) == active) {
                    x = PhantomKnowledgeBookModule.getSelectionX(centerX, player, i);
                }
            }
        }
        context.drawGuiTexture(renderLayers, sprite, x, y, width, height);
    }

    @Inject(method = "renderHotbar", at = @At("TAIL"))
    private void renderPhantomBookItem(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        PlayerEntity player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.client) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int centerX = context.getScaledWindowWidth() / 2;
            int itemY = context.getScaledWindowHeight() - 16 - 3;
            for (int i = 0; i < enabled.size(); i++) {
                int itemX = PhantomKnowledgeBookModule.getItemX(centerX, player, i);
                this.renderHotbarItem(context, itemX, itemY, tickCounter, player, PhantomKnowledgeBookModule.getStack(enabled.get(i)), 100 + i);
            }
        }
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIII)V",
                    ordinal = 4),
            index = 2,
            require = 0)
    private int shiftAttackIndicatorBgX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIIIIIII)V",
                    ordinal = 0),
            index = 6,
            require = 0)
    private int shiftAttackIndicatorProgressX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }
    *///?} elif =1.21.1 {
    /*@Redirect(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V",
                    ordinal = 1))
    private void renderPhantomSlotAndSelection(DrawContext context, Identifier sprite, int x, int y, int width, int height) {
        PlayerEntity player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.client) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            PhantomSlot active = PhantomKnowledgeBookModule.getSelectedSlot(this.client);
            int centerX = context.getScaledWindowWidth() / 2;
            int slotY = context.getScaledWindowHeight() - 23;
            for (int i = 0; i < enabled.size(); i++) {
                int boxX = PhantomKnowledgeBookModule.getSlotBoxX(centerX, player, i);
                context.drawGuiTexture(HOTBAR_OFFHAND_RIGHT_TEXTURE, 29, 24, 7, 0, boxX, slotY, 22, 24);
                if (enabled.get(i) == active) {
                    x = PhantomKnowledgeBookModule.getSelectionX(centerX, player, i);
                }
            }
        }
        context.drawGuiTexture(sprite, x, y, width, height);
    }

    @Inject(method = "renderHotbar", at = @At("TAIL"))
    private void renderPhantomBookItem(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        PlayerEntity player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.client) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int centerX = context.getScaledWindowWidth() / 2;
            int itemY = context.getScaledWindowHeight() - 16 - 3;
            for (int i = 0; i < enabled.size(); i++) {
                int itemX = PhantomKnowledgeBookModule.getItemX(centerX, player, i);
                this.renderHotbarItem(context, itemX, itemY, tickCounter, player, PhantomKnowledgeBookModule.getStack(enabled.get(i)), 100 + i);
            }
        }
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V",
                    ordinal = 4),
            index = 1,
            require = 0)
    private int shiftAttackIndicatorBgX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIIIIIII)V",
                    ordinal = 0),
            index = 5,
            require = 0)
    private int shiftAttackIndicatorProgressX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }
    *///?} elif =1.20.4 {
    /*@Redirect(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V",
                    ordinal = 1))
    private void renderPhantomSlotAndSelection(DrawContext context, Identifier sprite, int x, int y, int width, int height) {
        PlayerEntity player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.client) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            PhantomSlot active = PhantomKnowledgeBookModule.getSelectedSlot(this.client);
            int centerX = this.scaledWidth / 2;
            int slotY = this.scaledHeight - 23;
            for (int i = 0; i < enabled.size(); i++) {
                int boxX = PhantomKnowledgeBookModule.getSlotBoxX(centerX, player, i);
                context.drawGuiTexture(HOTBAR_OFFHAND_RIGHT_TEXTURE, 29, 24, 7, 0, boxX, slotY, 22, 24);
                if (enabled.get(i) == active) {
                    x = PhantomKnowledgeBookModule.getSelectionX(centerX, player, i);
                }
            }
        }
        context.drawGuiTexture(sprite, x, y, width, height);
    }

    @Inject(method = "renderHotbar", at = @At("TAIL"))
    private void renderPhantomBookItem(float tickDelta, DrawContext context, CallbackInfo ci) {
        PlayerEntity player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.client) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int centerX = this.scaledWidth / 2;
            int itemY = this.scaledHeight - 16 - 3;
            for (int i = 0; i < enabled.size(); i++) {
                int itemX = PhantomKnowledgeBookModule.getItemX(centerX, player, i);
                this.renderHotbarItem(context, itemX, itemY, tickDelta, player, PhantomKnowledgeBookModule.getStack(enabled.get(i)), 100 + i);
            }
        }
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V",
                    ordinal = 4),
            index = 1,
            require = 0)
    private int shiftAttackIndicatorBgX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIIIIIII)V",
                    ordinal = 0),
            index = 5,
            require = 0)
    private int shiftAttackIndicatorProgressX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }
    *///?} else {
    /*@Redirect(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIIIII)V",
                    ordinal = 1))
    private void renderPhantomSlotAndSelection(DrawContext context, Identifier texture, int x, int y, int u, int v, int width, int height) {
        PlayerEntity player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.client) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            PhantomSlot active = PhantomKnowledgeBookModule.getSelectedSlot(this.client);
            int centerX = this.scaledWidth / 2;
            int slotY = this.scaledHeight - 23;
            for (int i = 0; i < enabled.size(); i++) {
                int boxX = PhantomKnowledgeBookModule.getSlotBoxX(centerX, player, i);
                context.drawTexture(WIDGETS_TEXTURE, boxX, slotY, 60, 22, 22, 24);
                if (enabled.get(i) == active) {
                    x = PhantomKnowledgeBookModule.getSelectionX(centerX, player, i);
                }
            }
        }
        context.drawTexture(texture, x, y, u, v, width, height);
    }

    @Inject(method = "renderHotbar", at = @At("TAIL"))
    private void renderPhantomBookItem(float tickDelta, DrawContext context, CallbackInfo ci) {
        PlayerEntity player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.client) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int centerX = this.scaledWidth / 2;
            int itemY = this.scaledHeight - 16 - 3;
            for (int i = 0; i < enabled.size(); i++) {
                int itemX = PhantomKnowledgeBookModule.getItemX(centerX, player, i);
                this.renderHotbarItem(context, itemX, itemY, tickDelta, player, PhantomKnowledgeBookModule.getStack(enabled.get(i)), 100 + i);
            }
        }
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIIIII)V",
                    ordinal = 4),
            index = 1,
            require = 0)
    private int shiftAttackIndicatorBgX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIIIII)V",
                    ordinal = 5),
            index = 1,
            require = 0)
    private int shiftAttackIndicatorProgressX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }
    *///?}

    @Unique
    private int skyblockm$shiftAttackIndicatorX(int x) {
        if (PhantomKnowledgeBookModule.isAvailable(this.client) && this.client.getWindow() != null) {
            int enabledCount = PhantomKnowledgeBookModule.getEnabledSlots().size();
            int centerX = this.client.getWindow().getScaledWidth() / 2;
            if (enabledCount > 0 && x == centerX + 91 + 6) {
                return x + PhantomKnowledgeBookModule.getAttackIndicatorShift(enabledCount);
            }
        }
        return x;
    }

    //? if >=1.21.8 {
    @Redirect(method = "tick()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerInventory;getSelectedStack()Lnet/minecraft/item/ItemStack;"))
    private ItemStack redirectTickSelectedStack(PlayerInventory inventory) {
        if (PhantomKnowledgeBookModule.isSelected(this.client)) {
            return PhantomKnowledgeBookModule.getSelectedStack(this.client);
        }
        return inventory.getSelectedStack();
    }
    //?} else {
    /*@Redirect(method = "tick()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerInventory;getMainHandStack()Lnet/minecraft/item/ItemStack;"))
    private ItemStack redirectTickSelectedStack(PlayerInventory inventory) {
        if (PhantomKnowledgeBookModule.isSelected(this.client)) {
            return PhantomKnowledgeBookModule.getSelectedStack(this.client);
        }
        return inventory.getMainHandStack();
    }
    *///?}

    @Redirect(method = "renderHeldItemTooltip",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;getName()Lnet/minecraft/text/Text;"))
    private Text itemNameModifier1(ItemStack itemStack) {
        return getExtendedName(itemStack);
    }

    @Redirect(method = "tick()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;getName()Lnet/minecraft/text/Text;"))
    private Text itemNameModifier2(ItemStack itemStack) {
        return getExtendedName(itemStack);
    }

    @Unique
    private static Text getExtendedName(ItemStack itemStack) {
        if (!CONFIG.moreTooltipInfo.enabled) {
            return itemStack.getName();
        }

        int modelId = ModUtils.getCustomModelId(itemStack);

        if (itemStack.getItem() == Items.BARRIER && modelId >= 1010 && modelId <= 1013) { // storage
            if (!CONFIG.moreTooltipInfo.storage) {
                return itemStack.getName();
            }

            return getExtendedNameForStorage(itemStack);
        } else if (itemStack.getItem() == Items.BARRIER && modelId >= 1020 && modelId <= 1023) { // fluid storage
            if (!CONFIG.moreTooltipInfo.fluidStorage) {
                return itemStack.getName();
            }

            return getExtendedNameForStorage(itemStack);
        } else if (itemStack.getItem() == Items.IRON_HORSE_ARMOR && modelId == 2001) { // memory crystal
            if (!CONFIG.moreTooltipInfo.crystalMemory) {
                return itemStack.getName();
            }

            //? if >=1.20.5 {
            LoreComponent lore = itemStack.get(DataComponentTypes.LORE);
            if (lore == null || lore.styledLines().size() != 4) {
                return itemStack.getName();
            }

            try {
                return Text.empty().append(itemStack.getName())
                        .append(Text.literal(" <").styled(style -> style.withColor(Formatting.WHITE).withItalic(false)))
                        .append(lore.styledLines().get(0).getSiblings().get(1))
                        .append(Text.literal(">").styled(style -> style.withColor(Formatting.WHITE).withItalic(false)));
            } catch (Exception e) {
            }
            //?} elif =1.20.4 {
            /*NbtCompound nbtDisplay = itemStack.getSubNbt(ItemStack.DISPLAY_KEY);
            if (nbtDisplay == null) {
                return itemStack.getName();
            }
            NbtList lore = nbtDisplay.getList(ItemStack.LORE_KEY, NbtElement.STRING_TYPE);
            if (lore.size() != 3) {
                return itemStack.getName();
            }

            try {
                Text itemStr = Text.Serialization.fromJson(lore.getString(0));
                return Text.empty().append(itemStack.getName())
                        .append(Text.literal(" <").styled(style -> style.withColor(Formatting.WHITE).withItalic(false)))
                        .append(itemStr.getSiblings().get(1))
                        .append(Text.literal(">").styled(style -> style.withColor(Formatting.WHITE).withItalic(false)));
            } catch (Exception e) {
            }
            *///?} else {
            /*NbtCompound nbtDisplay = itemStack.getSubNbt(ItemStack.DISPLAY_KEY);
            if (nbtDisplay == null) {
                return itemStack.getName();
            }
            NbtList lore = nbtDisplay.getList(ItemStack.LORE_KEY, NbtElement.STRING_TYPE);
            if (lore.size() != 3) {
                return itemStack.getName();
            }

            try {
                Text itemStr = Text.Serializer.fromJson(lore.getString(0));
                return Text.empty().append(itemStack.getName())
                        .append(Text.literal(" <").styled(style -> style.withColor(Formatting.WHITE).withItalic(false)))
                        .append(itemStr.getSiblings().get(1))
                        .append(Text.literal(">").styled(style -> style.withColor(Formatting.WHITE).withItalic(false)));
            } catch (Exception e) {
            }
            *///?}
        }

        return itemStack.getName();
    }

    @Unique
    private static Text getExtendedNameForStorage(ItemStack itemStack) {
        //? if >=1.20.5 {
        LoreComponent lore = itemStack.get(DataComponentTypes.LORE);
        if (lore == null || lore.styledLines().size() != 4) {
            return itemStack.getName();
        }

        try {
            return Text.empty().append(itemStack.getName())
                    .append(Text.literal(" <").styled(style -> style.withColor(Formatting.WHITE).withItalic(false)))
                    .append(lore.styledLines().get(3))
                    .append(Text.literal(">").styled(style -> style.withColor(Formatting.WHITE).withItalic(false)));
        } catch (Exception e) {
        }
        //?} elif =1.20.4 {
        /*NbtCompound nbtDisplay = itemStack.getSubNbt(ItemStack.DISPLAY_KEY);
        if (nbtDisplay == null) {
            return itemStack.getName();
        }
        NbtList lore = nbtDisplay.getList(ItemStack.LORE_KEY, NbtElement.STRING_TYPE);
        if (lore.size() != 4) {
            return itemStack.getName();
        }

        try {
            Text itemStr = Text.Serialization.fromJson(lore.getString(3));
            return Text.empty().append(itemStack.getName())
                    .append(Text.literal(" <").styled(style -> style.withColor(Formatting.WHITE).withItalic(false)))
                    .append(itemStr)
                    .append(Text.literal(">").styled(style -> style.withColor(Formatting.WHITE).withItalic(false)));
        } catch (Exception e) {
        }
        *///?} else {
        /*NbtCompound nbtDisplay = itemStack.getSubNbt(ItemStack.DISPLAY_KEY);
        if (nbtDisplay == null) {
            return itemStack.getName();
        }
        NbtList lore = nbtDisplay.getList(ItemStack.LORE_KEY, NbtElement.STRING_TYPE);
        if (lore.size() != 4) {
            return itemStack.getName();
        }

        try {
            Text itemStr = Text.Serializer.fromJson(lore.getString(3));
            return Text.empty().append(itemStack.getName())
                    .append(Text.literal(" <").styled(style -> style.withColor(Formatting.WHITE).withItalic(false)))
                    .append(itemStr)
                    .append(Text.literal(">").styled(style -> style.withColor(Formatting.WHITE).withItalic(false)));
        } catch (Exception e) {
        }
        *///?}

        return itemStack.getName();
    }

}
