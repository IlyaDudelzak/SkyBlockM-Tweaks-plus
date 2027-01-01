package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.mainframeterminal.MainframeTerminalModule;
import despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule;
import despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule.PhantomSlot;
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
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
//? if >=26.2 {
/*import net.minecraft.client.gui.Hud;
*///?} else {
import net.minecraft.client.gui.Gui;
//?}
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.21 {
import net.minecraft.client.DeltaTracker;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;
//?}
//? if >=26.3 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
*///?} elif >=1.21.8 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?}
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?}
//? if <1.21.11 {
/*import net.minecraft.resources.ResourceLocation;
*///?}
//? if <1.21 {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
*///?}
//? if =1.21.3 {
/*import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
*///?}

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

//? if >=26.2 {
/*@Mixin(Hud.class)
*///?} else {
@Mixin(Gui.class)
//?}
public class InGameHudMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    //? if >=1.20.4 {
    @Shadow
    @Final
    //? if >=1.21.11 {
    private static Identifier HOTBAR_SPRITE;
    //?} else {
    /*private static ResourceLocation HOTBAR_SPRITE;
    *///?}
    //?} else {
    /*@Shadow
    @Final
    private static ResourceLocation WIDGETS_LOCATION;
    *///?}

    //? if <1.21 {
    /*@Shadow
    private int screenWidth;

    @Shadow
    private int screenHeight;
    *///?}

    @Shadow
    private Player getCameraPlayer() {
        throw new AssertionError();
    }

    //? if >=26.1 {
    /*@Shadow
    private void extractSlot(GuiGraphicsExtractor context, int x, int y, DeltaTracker tickCounter, Player player, ItemStack stack, int seed) {
        throw new AssertionError();
    }
    *///?} elif >=1.21 {
    @Shadow
    private void renderSlot(GuiGraphics context, int x, int y, DeltaTracker tickCounter, Player player, ItemStack stack, int seed) {
        throw new AssertionError();
    }
    //?} else {
    /*@Shadow
    private void renderSlot(GuiGraphics context, int x, int y, float f, Player player, ItemStack stack, int seed) {
        throw new AssertionError();
    }
    *///?}

    //? if >=26.1 {
    /*@Redirect(method = "extractItemHotbar",
            at = @At(value = "INVOKE",
                    //? if >=26.3 {
                    /^target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
                    ^///?} else {
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
                    //?}
                    ordinal = 1))
    private void renderPhantomSlotAndSelection(GuiGraphicsExtractor context, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
        Player player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int count = enabled.size();
            if (count > 0) {
                int centerX = context.guiWidth() / 2;
                int barX = PhantomKnowledgeBookModule.getBarX(centerX, player);
                int barY = context.guiHeight() - 22;
                context.blitSprite(pipeline, HOTBAR_SPRITE, 182, 22, 0, 0, barX, barY, count * 20, 22);
                context.blitSprite(pipeline, HOTBAR_SPRITE, 182, 22, 180, 0, barX + count * 20, barY, 2, 22);
                PhantomSlot active = PhantomKnowledgeBookModule.getSelectedSlot(this.minecraft);
                if (active != null) {
                    int activeIdx = enabled.indexOf(active);
                    if (activeIdx >= 0) {
                        x = PhantomKnowledgeBookModule.getSelectionX(centerX, player, activeIdx);
                    }
                }
            }
        }
        context.blitSprite(pipeline, sprite, x, y, width, height);
    }

    @Inject(method = "extractItemHotbar", at = @At("TAIL"))
    private void renderPhantomBookItem(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
        Player player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int centerX = context.guiWidth() / 2;
            int itemY = context.guiHeight() - 16 - 3;
            for (int i = 0; i < enabled.size(); i++) {
                int itemX = PhantomKnowledgeBookModule.getItemX(centerX, player, i);
                this.extractSlot(context, itemX, itemY, tickCounter, player, PhantomKnowledgeBookModule.getStack(enabled.get(i)), 100 + i);
            }
        }
    }

    @ModifyArg(method = "extractItemHotbar",
            at = @At(value = "INVOKE",
                    //? if >=26.3 {
                    /^target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
                    ^///?} else {
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
                    //?}
                    ordinal = 4),
            index = 2,
            require = 0)
    private int shiftAttackIndicatorBgX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }

    @ModifyArg(method = "extractItemHotbar",
            at = @At(value = "INVOKE",
                    //? if >=26.3 {
                    /^target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V",
                    ^///?} else {
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V",
                    //?}
                    ordinal = 0),
            index = 6,
            require = 0)
    private int shiftAttackIndicatorProgressX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }
    *///?} elif >=1.21.8 {
    @Redirect(method = "renderItemHotbar",
            at = @At(value = "INVOKE",
                    //? if >=1.21.11 {
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
                    //?} else {
                    /*target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/ResourceLocation;IIII)V",
                    *///?}
                    ordinal = 1))
    //? if >=1.21.11 {
    private void renderPhantomSlotAndSelection(GuiGraphics context, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
    //?} else {
    /*private void renderPhantomSlotAndSelection(GuiGraphics context, RenderPipeline pipeline, ResourceLocation sprite, int x, int y, int width, int height) {
    *///?}
        Player player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int count = enabled.size();
            if (count > 0) {
                int centerX = context.guiWidth() / 2;
                int barX = PhantomKnowledgeBookModule.getBarX(centerX, player);
                int barY = context.guiHeight() - 22;
                context.blitSprite(pipeline, HOTBAR_SPRITE, 182, 22, 0, 0, barX, barY, count * 20, 22);
                context.blitSprite(pipeline, HOTBAR_SPRITE, 182, 22, 180, 0, barX + count * 20, barY, 2, 22);
                PhantomSlot active = PhantomKnowledgeBookModule.getSelectedSlot(this.minecraft);
                if (active != null) {
                    int activeIdx = enabled.indexOf(active);
                    if (activeIdx >= 0) {
                        x = PhantomKnowledgeBookModule.getSelectionX(centerX, player, activeIdx);
                    }
                }
            }
        }
        context.blitSprite(pipeline, sprite, x, y, width, height);
    }

    @Inject(method = "renderItemHotbar", at = @At("TAIL"))
    private void renderPhantomBookItem(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
        Player player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int centerX = context.guiWidth() / 2;
            int itemY = context.guiHeight() - 16 - 3;
            for (int i = 0; i < enabled.size(); i++) {
                int itemX = PhantomKnowledgeBookModule.getItemX(centerX, player, i);
                this.renderSlot(context, itemX, itemY, tickCounter, player, PhantomKnowledgeBookModule.getStack(enabled.get(i)), 100 + i);
            }
        }
    }

    @ModifyArg(method = "renderItemHotbar",
            at = @At(value = "INVOKE",
                    //? if >=1.21.11 {
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
                    //?} else {
                    /*target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/ResourceLocation;IIII)V",
                    *///?}
                    ordinal = 4),
            index = 2,
            require = 0)
    private int shiftAttackIndicatorBgX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }

    @ModifyArg(method = "renderItemHotbar",
            at = @At(value = "INVOKE",
                    //? if >=1.21.11 {
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V",
                    //?} else {
                    /*target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/ResourceLocation;IIIIIIII)V",
                    *///?}
                    ordinal = 0),
            index = 6,
            require = 0)
    private int shiftAttackIndicatorProgressX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }
    //?} elif =1.21.3 {
    /*@Redirect(method = "renderItemHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Ljava/util/function/Function;Lnet/minecraft/resources/ResourceLocation;IIII)V",
                    ordinal = 1))
    private void renderPhantomSlotAndSelection(GuiGraphics context, Function<ResourceLocation, RenderType> renderLayers, ResourceLocation sprite, int x, int y, int width, int height) {
        Player player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int count = enabled.size();
            if (count > 0) {
                int centerX = context.guiWidth() / 2;
                int barX = PhantomKnowledgeBookModule.getBarX(centerX, player);
                int barY = context.guiHeight() - 22;
                context.blitSprite(renderLayers, HOTBAR_SPRITE, 182, 22, 0, 0, barX, barY, count * 20, 22);
                context.blitSprite(renderLayers, HOTBAR_SPRITE, 182, 22, 180, 0, barX + count * 20, barY, 2, 22);
                PhantomSlot active = PhantomKnowledgeBookModule.getSelectedSlot(this.minecraft);
                if (active != null) {
                    int activeIdx = enabled.indexOf(active);
                    if (activeIdx >= 0) {
                        x = PhantomKnowledgeBookModule.getSelectionX(centerX, player, activeIdx);
                    }
                }
            }
        }
        context.blitSprite(renderLayers, sprite, x, y, width, height);
    }

    @Inject(method = "renderItemHotbar", at = @At("TAIL"))
    private void renderPhantomBookItem(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
        Player player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int centerX = context.guiWidth() / 2;
            int itemY = context.guiHeight() - 16 - 3;
            for (int i = 0; i < enabled.size(); i++) {
                int itemX = PhantomKnowledgeBookModule.getItemX(centerX, player, i);
                this.renderSlot(context, itemX, itemY, tickCounter, player, PhantomKnowledgeBookModule.getStack(enabled.get(i)), 100 + i);
            }
        }
    }

    @ModifyArg(method = "renderItemHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Ljava/util/function/Function;Lnet/minecraft/resources/ResourceLocation;IIII)V",
                    ordinal = 4),
            index = 2,
            require = 0)
    private int shiftAttackIndicatorBgX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }

    @ModifyArg(method = "renderItemHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Ljava/util/function/Function;Lnet/minecraft/resources/ResourceLocation;IIIIIIII)V",
                    ordinal = 0),
            index = 6,
            require = 0)
    private int shiftAttackIndicatorProgressX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }
    *///?} elif =1.21.1 {
    /*@Redirect(method = "renderItemHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V",
                    ordinal = 1))
    private void renderPhantomSlotAndSelection(GuiGraphics context, ResourceLocation sprite, int x, int y, int width, int height) {
        Player player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int count = enabled.size();
            if (count > 0) {
                int centerX = context.guiWidth() / 2;
                int barX = PhantomKnowledgeBookModule.getBarX(centerX, player);
                int barY = context.guiHeight() - 22;
                context.blitSprite(HOTBAR_SPRITE, 182, 22, 0, 0, barX, barY, count * 20, 22);
                context.blitSprite(HOTBAR_SPRITE, 182, 22, 180, 0, barX + count * 20, barY, 2, 22);
                PhantomSlot active = PhantomKnowledgeBookModule.getSelectedSlot(this.minecraft);
                if (active != null) {
                    int activeIdx = enabled.indexOf(active);
                    if (activeIdx >= 0) {
                        x = PhantomKnowledgeBookModule.getSelectionX(centerX, player, activeIdx);
                    }
                }
            }
        }
        context.blitSprite(sprite, x, y, width, height);
    }

    @Inject(method = "renderItemHotbar", at = @At("TAIL"))
    private void renderPhantomBookItem(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
        Player player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int centerX = context.guiWidth() / 2;
            int itemY = context.guiHeight() - 16 - 3;
            for (int i = 0; i < enabled.size(); i++) {
                int itemX = PhantomKnowledgeBookModule.getItemX(centerX, player, i);
                this.renderSlot(context, itemX, itemY, tickCounter, player, PhantomKnowledgeBookModule.getStack(enabled.get(i)), 100 + i);
            }
        }
    }

    @ModifyArg(method = "renderItemHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V",
                    ordinal = 4),
            index = 1,
            require = 0)
    private int shiftAttackIndicatorBgX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }

    @ModifyArg(method = "renderItemHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIIIIII)V",
                    ordinal = 0),
            index = 5,
            require = 0)
    private int shiftAttackIndicatorProgressX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }
    *///?} elif =1.20.4 {
    /*@Redirect(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V",
                    ordinal = 1))
    private void renderPhantomSlotAndSelection(GuiGraphics context, ResourceLocation sprite, int x, int y, int width, int height) {
        Player player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int count = enabled.size();
            if (count > 0) {
                int centerX = this.screenWidth / 2;
                int barX = PhantomKnowledgeBookModule.getBarX(centerX, player);
                int barY = this.screenHeight - 22;
                context.blitSprite(HOTBAR_SPRITE, 182, 22, 0, 0, barX, barY, count * 20, 22);
                context.blitSprite(HOTBAR_SPRITE, 182, 22, 180, 0, barX + count * 20, barY, 2, 22);
                PhantomSlot active = PhantomKnowledgeBookModule.getSelectedSlot(this.minecraft);
                if (active != null) {
                    int activeIdx = enabled.indexOf(active);
                    if (activeIdx >= 0) {
                        x = PhantomKnowledgeBookModule.getSelectionX(centerX, player, activeIdx);
                    }
                }
            }
        }
        context.blitSprite(sprite, x, y, width, height);
    }

    @Inject(method = "renderHotbar", at = @At("TAIL"))
    private void renderPhantomBookItem(float tickDelta, GuiGraphics context, CallbackInfo ci) {
        Player player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int centerX = this.screenWidth / 2;
            int itemY = this.screenHeight - 16 - 3;
            for (int i = 0; i < enabled.size(); i++) {
                int itemX = PhantomKnowledgeBookModule.getItemX(centerX, player, i);
                this.renderSlot(context, itemX, itemY, tickDelta, player, PhantomKnowledgeBookModule.getStack(enabled.get(i)), 100 + i);
            }
        }
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V",
                    ordinal = 4),
            index = 1,
            require = 0)
    private int shiftAttackIndicatorBgX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIIIIII)V",
                    ordinal = 0),
            index = 5,
            require = 0)
    private int shiftAttackIndicatorProgressX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }
    *///?} else {
    /*@Redirect(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V",
                    ordinal = 1))
    private void renderPhantomSlotAndSelection(GuiGraphics context, ResourceLocation texture, int x, int y, int u, int v, int width, int height) {
        Player player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int count = enabled.size();
            if (count > 0) {
                int centerX = this.screenWidth / 2;
                int barX = PhantomKnowledgeBookModule.getBarX(centerX, player);
                int barY = this.screenHeight - 22;
                context.blit(WIDGETS_LOCATION, barX, barY, 0, 0, count * 20, 22);
                context.blit(WIDGETS_LOCATION, barX + count * 20, barY, 180, 0, 2, 22);
                PhantomSlot active = PhantomKnowledgeBookModule.getSelectedSlot(this.minecraft);
                if (active != null) {
                    int activeIdx = enabled.indexOf(active);
                    if (activeIdx >= 0) {
                        x = PhantomKnowledgeBookModule.getSelectionX(centerX, player, activeIdx);
                    }
                }
            }
        }
        context.blit(texture, x, y, u, v, width, height);
    }

    @Inject(method = "renderHotbar", at = @At("TAIL"))
    private void renderPhantomBookItem(float tickDelta, GuiGraphics context, CallbackInfo ci) {
        Player player = this.getCameraPlayer();
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && player != null) {
            List<PhantomSlot> enabled = PhantomKnowledgeBookModule.getEnabledSlots();
            int centerX = this.screenWidth / 2;
            int itemY = this.screenHeight - 16 - 3;
            for (int i = 0; i < enabled.size(); i++) {
                int itemX = PhantomKnowledgeBookModule.getItemX(centerX, player, i);
                this.renderSlot(context, itemX, itemY, tickDelta, player, PhantomKnowledgeBookModule.getStack(enabled.get(i)), 100 + i);
            }
        }
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V",
                    ordinal = 4),
            index = 1,
            require = 0)
    private int shiftAttackIndicatorBgX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }

    @ModifyArg(method = "renderHotbar",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V",
                    ordinal = 5),
            index = 1,
            require = 0)
    private int shiftAttackIndicatorProgressX(int x) {
        return skyblockm$shiftAttackIndicatorX(x);
    }
    *///?}

    @Unique
    private int skyblockm$shiftAttackIndicatorX(int x) {
        if (PhantomKnowledgeBookModule.isAvailable(this.minecraft) && this.minecraft.getWindow() != null) {
            int enabledCount = PhantomKnowledgeBookModule.getEnabledSlots().size();
            int centerX = this.minecraft.getWindow().getGuiScaledWidth() / 2;
            if (enabledCount > 0 && x == centerX + 91 + 6) {
                return x + PhantomKnowledgeBookModule.getAttackIndicatorShift(enabledCount);
            }
        }
        return x;
    }

    //? if >=1.21.8 {
    @Redirect(method = "tick()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getSelectedItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack redirectTickSelectedStack(Inventory inventory) {
        if (PhantomKnowledgeBookModule.isSelected(this.minecraft)) {
            return PhantomKnowledgeBookModule.getSelectedStack(this.minecraft);
        }
        return inventory.getSelectedItem();
    }
    //?} else {
    /*@Redirect(method = "tick()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getSelected()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack redirectTickSelectedStack(Inventory inventory) {
        if (PhantomKnowledgeBookModule.isSelected(this.minecraft)) {
            return PhantomKnowledgeBookModule.getSelectedStack(this.minecraft);
        }
        return inventory.getSelected();
    }
    *///?}

    //? if >=26.1 {
    /*@Redirect(method = "extractSelectedItemName",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getHoverName()Lnet/minecraft/network/chat/Component;"))
    *///?} else {
    @Redirect(method = "renderSelectedItemName",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getHoverName()Lnet/minecraft/network/chat/Component;"))
    //?}
    private Component itemNameModifier1(ItemStack itemStack) {
        return getExtendedName(itemStack);
    }

    @Redirect(method = "tick()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getHoverName()Lnet/minecraft/network/chat/Component;"))
    private Component itemNameModifier2(ItemStack itemStack) {
        return getExtendedName(itemStack);
    }

    @Unique
    private static Component getExtendedName(ItemStack itemStack) {
        if (!CONFIG.moreTooltipInfo.enabled) {
            return itemStack.getHoverName();
        }

        int modelId = ModUtils.getCustomModelId(itemStack);

        if (itemStack.getItem() == Items.BARRIER && modelId >= 1010 && modelId <= 1013) { // storage
            if (!CONFIG.moreTooltipInfo.storage) {
                return itemStack.getHoverName();
            }

            return getExtendedNameForStorage(itemStack);
        } else if (itemStack.getItem() == Items.BARRIER && modelId >= 1020 && modelId <= 1023) { // fluid storage
            if (!CONFIG.moreTooltipInfo.fluidStorage) {
                return itemStack.getHoverName();
            }

            return getExtendedNameForStorage(itemStack);
        } else if (itemStack.getItem() == Items.IRON_HORSE_ARMOR && modelId == 2001) { // memory crystal
            if (!CONFIG.moreTooltipInfo.crystalMemory) {
                return itemStack.getHoverName();
            }

            //? if >=1.20.5 {
            ItemLore lore = itemStack.get(DataComponents.LORE);
            if (lore == null || lore.styledLines().size() != 4) {
                return itemStack.getHoverName();
            }

            try {
                return Component.empty().append(itemStack.getHoverName())
                        .append(Component.literal(" <").withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false)))
                        .append(lore.styledLines().get(0).getSiblings().get(1))
                        .append(Component.literal(">").withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false)));
            } catch (Exception e) {
            }
            //?} elif =1.20.4 {
            /*CompoundTag nbtDisplay = itemStack.getTagElement(ItemStack.TAG_DISPLAY);
            if (nbtDisplay == null) {
                return itemStack.getHoverName();
            }
            ListTag lore = nbtDisplay.getList(ItemStack.TAG_LORE, Tag.TAG_STRING);
            if (lore.size() != 3) {
                return itemStack.getHoverName();
            }

            try {
                Component itemStr = Component.Serializer.fromJson(lore.getString(0));
                return Component.empty().append(itemStack.getHoverName())
                        .append(Component.literal(" <").withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false)))
                        .append(itemStr.getSiblings().get(1))
                        .append(Component.literal(">").withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false)));
            } catch (Exception e) {
            }
            *///?} else {
            /*CompoundTag nbtDisplay = itemStack.getTagElement(ItemStack.TAG_DISPLAY);
            if (nbtDisplay == null) {
                return itemStack.getHoverName();
            }
            ListTag lore = nbtDisplay.getList(ItemStack.TAG_LORE, Tag.TAG_STRING);
            if (lore.size() != 3) {
                return itemStack.getHoverName();
            }

            try {
                Component itemStr = Component.Serializer.fromJson(lore.getString(0));
                return Component.empty().append(itemStack.getHoverName())
                        .append(Component.literal(" <").withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false)))
                        .append(itemStr.getSiblings().get(1))
                        .append(Component.literal(">").withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false)));
            } catch (Exception e) {
            }
            *///?}
        }

        return itemStack.getHoverName();
    }

    @Unique
    private static Component getExtendedNameForStorage(ItemStack itemStack) {
        //? if >=1.20.5 {
        ItemLore lore = itemStack.get(DataComponents.LORE);
        if (lore == null || lore.styledLines().size() != 4) {
            return itemStack.getHoverName();
        }

        try {
            return Component.empty().append(itemStack.getHoverName())
                    .append(Component.literal(" <").withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false)))
                    .append(lore.styledLines().get(3))
                    .append(Component.literal(">").withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false)));
        } catch (Exception e) {
        }
        //?} elif =1.20.4 {
        /*CompoundTag nbtDisplay = itemStack.getTagElement(ItemStack.TAG_DISPLAY);
        if (nbtDisplay == null) {
            return itemStack.getHoverName();
        }
        ListTag lore = nbtDisplay.getList(ItemStack.TAG_LORE, Tag.TAG_STRING);
        if (lore.size() != 4) {
            return itemStack.getHoverName();
        }

        try {
            Component itemStr = Component.Serializer.fromJson(lore.getString(3));
            return Component.empty().append(itemStack.getHoverName())
                    .append(Component.literal(" <").withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false)))
                    .append(itemStr)
                    .append(Component.literal(">").withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false)));
        } catch (Exception e) {
        }
        *///?} else {
        /*CompoundTag nbtDisplay = itemStack.getTagElement(ItemStack.TAG_DISPLAY);
        if (nbtDisplay == null) {
            return itemStack.getHoverName();
        }
        ListTag lore = nbtDisplay.getList(ItemStack.TAG_LORE, Tag.TAG_STRING);
        if (lore.size() != 4) {
            return itemStack.getHoverName();
        }

        try {
            Component itemStr = Component.Serializer.fromJson(lore.getString(3));
            return Component.empty().append(itemStack.getHoverName())
                    .append(Component.literal(" <").withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false)))
                    .append(itemStr)
                    .append(Component.literal(">").withStyle(style -> style.withColor(ChatFormatting.WHITE).withItalic(false)));
        } catch (Exception e) {
        }
        *///?}

        return itemStack.getHoverName();
    }

    @Inject(method = "setOverlayMessage", at = @At("HEAD"))
    private void onSetOverlayMessage(Component message, boolean animateColor, CallbackInfo ci) {
        MainframeTerminalModule.onServerMessage(this.minecraft, message);
    }

}
