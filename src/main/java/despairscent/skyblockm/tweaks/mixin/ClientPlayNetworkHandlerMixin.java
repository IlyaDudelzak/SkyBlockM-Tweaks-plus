package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager;
import despairscent.skyblockm.tweaks.features.inventorydesyncfix.InventoryDesyncFixModule;
import despairscent.skyblockm.tweaks.features.jetpack.CustomJetpackModule;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21.3 {
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
//?}
//? if <1.21.3 {
/*import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
*///?}
//? if <=1.20.1 {
/*import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundResourcePackPacket;
import net.minecraft.network.protocol.game.ServerboundResourcePackPacket;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
*///?}

import static despairscent.skyblockm.tweaks.ModUtils.CLIENT;
import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(ClientPacketListener.class)
public class ClientPlayNetworkHandlerMixin {

    //? if <1.20.2 {
    /*@Shadow @Nullable private ServerData serverData;

    @Shadow @Final private Connection connection;

    @Inject(method = "handleResourcePack", at = @At("HEAD"), cancellable = true)
    public void onResourcePackSend(ClientboundResourcePackPacket packet, CallbackInfo ci) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled && this.serverData != null && this.serverData.getResourcePackStatus() == ServerData.ServerPackStatus.DISABLED) {
            this.connection.send(new ServerboundResourcePackPacket(ServerboundResourcePackPacket.Action.ACCEPTED));
            this.connection.send(new ServerboundResourcePackPacket(ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED));
            ci.cancel();
            return;
        }

        String serverAddress = this.serverData != null ? this.serverData.ip : null;
        if (SkyBlockPackManager.shouldBypassServerPack(packet, serverAddress)) {
            ModUtils.LOGGER.info("SkyBlockM Tweaks: Bypassing duplicate server pack download because SkyBlockM pack is already active.");
            this.connection.send(new ServerboundResourcePackPacket(ServerboundResourcePackPacket.Action.ACCEPTED));
            this.connection.send(new ServerboundResourcePackPacket(ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED));
            ci.cancel();
            return;
        }

        SkyBlockPackManager.onServerPackSend(packet, serverAddress);
    }
    *///?}

    //? if >=1.21.3 {
    @Inject(method = "handleSetHeldSlot",
    //?} else {
    /*@Inject(method = "handleSetCarriedItem",
    *///?}
            at = @At("TAIL"))
    //? if >=1.21.3 {
    private void handlePacketInject(ClientboundSetHeldSlotPacket packet, CallbackInfo ci) {
    //?} else {
    /*private void handlePacketInject(ClientboundSetCarriedItemPacket packet, CallbackInfo ci) {
    *///?}
        if (CLIENT.isSameThread()) {
            InventoryDesyncFixModule.handleSelectedSlotUpdate();
        }
    }

    @Inject(method = "handleMovePlayer", at = @At("HEAD"), cancellable = true)
    private void onPlayerPositionLookInject(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        if (CONFIG != null && CONFIG.itemDisplayHitbox != null
                && CONFIG.itemDisplayHitbox.enabled
                && CONFIG.itemDisplayHitbox.customCollision
                && CONFIG.itemDisplayHitbox.antiRubberband
                && CLIENT.player != null) {
            //? if >=1.21.3 {
            net.minecraft.world.phys.Vec3 targetPos = packet.change().position();
            double dx = CLIENT.player.getX() - targetPos.x;
            double dy = CLIENT.player.getY() - targetPos.y;
            double dz = CLIENT.player.getZ() - targetPos.z;
            //?} else {
            /*double dx = CLIENT.player.getX() - packet.getX();
            double dy = CLIENT.player.getY() - packet.getY();
            double dz = CLIENT.player.getZ() - packet.getZ();
            *///?}
            double distSq = dx * dx + dy * dy + dz * dz;

            double maxDist = CONFIG.itemDisplayHitbox.antiRubberbandDistance;
            
            // Ignore small rubberbands
            if (distSq > 0 && distSq < maxDist * maxDist) {
                // We MUST confirm the teleport to the server, otherwise it will ignore our future movements
                ClientPacketListener handler = (ClientPacketListener) (Object) this;
                //? if >=26.3 {
                /*handler.send(new ServerboundAcceptTeleportationPacket(packet.id(), targetPos.x, targetPos.y, targetPos.z, CLIENT.player.getYRot(), CLIENT.player.getXRot()));
                *///?} elif >=1.21.3 {
                handler.send(new ServerboundAcceptTeleportationPacket(packet.id()));
                //?} else {
                /*handler.send(new ServerboundAcceptTeleportationPacket(packet.getId()));
                *///?}
                
                // Cancel the packet so the client doesn't visually snap back
                ci.cancel();
            }
        }
    }

    @Inject(method = "handlePlayerAbilities", at = @At("TAIL"))
    private void onPlayerAbilitiesTail(ClientboundPlayerAbilitiesPacket packet, CallbackInfo ci) {
        if (CLIENT.isSameThread()) {
            CustomJetpackModule.onServerAbilitiesUpdate(packet);
        }
    }

    @Inject(method = "handleRespawn", at = @At("HEAD"))
    private void onPlayerRespawn(ClientboundRespawnPacket packet, CallbackInfo ci) {
        despairscent.skyblockm.tweaks.features.autoreconnect.AutoReconnectManager.onServerOrWorldChange();
        CustomJetpackModule.resetState();
    }

    @Inject(method = "handleLogin", at = @At("HEAD"))
    private void onGameJoin(ClientboundLoginPacket packet, CallbackInfo ci) {
        despairscent.skyblockm.tweaks.features.autoreconnect.AutoReconnectManager.onServerOrWorldChange();
        despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule.deselect();
        CustomJetpackModule.resetState();
    }

    //? if >=1.20.4 {
    @Inject(method = "clearLevel", at = @At("HEAD"))
    //?} else {
    /*@Inject(method = "close", at = @At("HEAD"))
    *///?}
    private void onClearWorld(CallbackInfo ci) {
        despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager.clear();
        despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.clear();
        despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockWorldTracker.clear();
        despairscent.skyblockm.tweaks.features.wrench.WrenchInstantBreakManager.clear();
    }

    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void onSendChatCommand(String command, CallbackInfo ci) {
        if (command == null) return;
        String trimmed = command.trim();
        String lower = trimmed.toLowerCase();
        if (lower.startsWith("server ") || lower.equals("hub") || lower.startsWith("hub ") || lower.equals("lobby") || lower.startsWith("lobby ") || lower.equals("is") || lower.startsWith("is ") || lower.equals("island") || lower.startsWith("island ")) {
            despairscent.skyblockm.tweaks.features.autoreconnect.AutoReconnectManager.onManualServerSwitch();
        }
        if (trimmed.equalsIgnoreCase("ads off")) {
            if (CONFIG != null && CONFIG.adBlocker != null) {
                CONFIG.adBlocker.enabled = true;
                CONFIG.save();
                if (CLIENT.gui != null) {
                    despairscent.skyblockm.tweaks.ModUtils.addChatMessage(CLIENT, net.minecraft.network.chat.Component.literal("§7[§6SkyBlockM§7] §aБлокировка рекламы включена"));
                }
            }
            ci.cancel();
        } else if (trimmed.equalsIgnoreCase("ads on")) {
            if (CONFIG != null && CONFIG.adBlocker != null) {
                CONFIG.adBlocker.enabled = false;
                CONFIG.save();
                if (CLIENT.gui != null) {
                    despairscent.skyblockm.tweaks.ModUtils.addChatMessage(CLIENT, net.minecraft.network.chat.Component.literal("§7[§6SkyBlockM§7] §cБлокировка рекламы выключена"));
                }
            }
            ci.cancel();
        } else if (trimmed.equalsIgnoreCase("ads") || trimmed.equalsIgnoreCase("ads toggle")) {
            if (CONFIG != null && CONFIG.adBlocker != null) {
                CONFIG.adBlocker.enabled = !CONFIG.adBlocker.enabled;
                CONFIG.save();
                if (CLIENT.gui != null) {
                    despairscent.skyblockm.tweaks.ModUtils.addChatMessage(CLIENT, net.minecraft.network.chat.Component.literal("§7[§6SkyBlockM§7] Блокировка рекламы: " + (CONFIG.adBlocker.enabled ? "§aВКЛ" : "§cВЫКЛ")));
                }
            }
            ci.cancel();
        }
    }
}
