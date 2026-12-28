package com.splitscreen.mixin;

import com.splitscreen.Host;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.net.InetSocketAddress;

/**
 * Lets player 2 join without a second account. This only applies to a connection from this same
 * computer, using the chosen name, while the second game started by this mod is running.
 * Everyone else on the network still goes through the normal account check.
 */
@Mixin(ServerLoginPacketListenerImpl.class)
public abstract class LoginMixin {
    @Shadow @Final private Connection connection;

    @Redirect(method = "handleHello", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/MinecraftServer;usesAuthentication()Z"))
    private boolean splitscreen$localGuest(MinecraftServer server, ServerboundHelloPacket packet) {
        String guest = Host.guestName();
        if (guest != null && guest.equals(packet.name())
                && connection.getRemoteAddress() instanceof InetSocketAddress address
                && address.getAddress() != null
                && address.getAddress().isLoopbackAddress()) {
            return false;
        }
        return server.usesAuthentication();
    }
}
