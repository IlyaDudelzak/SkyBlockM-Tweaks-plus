package despairscent.skyblockm.tweaks.mixin;

//? if >=1.20.2 {
import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class ClientCommonNetworkHandlerMixin {

    @Shadow @Nullable protected ServerData serverData;

    @Shadow @Final protected Connection connection;

    @Inject(
            method = "handleResourcePackPush",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/common/ClientboundResourcePackPushPacket;id()Ljava/util/UUID;"
            ),
            cancellable = true
    )
    public void onResourcePackSend(ClientboundResourcePackPushPacket packet, CallbackInfo ci) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled
                && this.serverData != null && this.serverData.getResourcePackStatus() == ServerData.ServerPackStatus.DISABLED) {
            this.connection.send(new ServerboundResourcePackPacket(packet.id(), ServerboundResourcePackPacket.Action.ACCEPTED));
            this.connection.send(new ServerboundResourcePackPacket(packet.id(), ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED));
            ci.cancel();
            return;
        }

        String serverAddress = this.serverData != null ? this.serverData.ip : null;
        if (SkyBlockPackManager.shouldBypassServerPack(packet, serverAddress)) {
            ModUtils.LOGGER.info("SkyBlockM Tweaks: Bypassing duplicate server pack download because SkyBlockM pack is already active.");
            this.connection.send(new ServerboundResourcePackPacket(packet.id(), ServerboundResourcePackPacket.Action.ACCEPTED));
            this.connection.send(new ServerboundResourcePackPacket(packet.id(), ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED));
            ci.cancel();
            return;
        }

        SkyBlockPackManager.onServerPackSend(packet, serverAddress);
    }
}
//?}
