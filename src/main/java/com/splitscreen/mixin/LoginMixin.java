package com.splitscreen.mixin;

import com.mojang.authlib.GameProfile;
import com.splitscreen.Host;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.InetSocketAddress;

/**
 * Lets player 2 join without a second account. This only applies to a connection from this same
 * computer, using the chosen name, while the second game started by this mod is running.
 * Everyone else on the network still goes through the normal account check.
 */
@Mixin(ServerLoginPacketListenerImpl.class)
public abstract class LoginMixin {
    @Shadow @Final Connection connection;
    @Shadow String requestedUsername;

    @Shadow
    abstract void startClientVerification(GameProfile profile);

    @Inject(method = "handleHello", at = @At("HEAD"), cancellable = true)
    private void splitscreen$localGuest(ServerboundHelloPacket packet, CallbackInfo ci) {
        String guest = Host.guestName();
        if (guest == null || !guest.equals(packet.name())) return;
        if (!(connection.getRemoteAddress() instanceof InetSocketAddress address)) return;
        if (address.getAddress() == null || !address.getAddress().isLoopbackAddress()) return;

        requestedUsername = packet.name();
        startClientVerification(UUIDUtil.createOfflineProfile(packet.name()));
        ci.cancel();
    }
}
