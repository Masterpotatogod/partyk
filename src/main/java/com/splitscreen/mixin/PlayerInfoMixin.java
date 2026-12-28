package com.splitscreen.mixin;

import com.splitscreen.Skins;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Same skin in the player list. */
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void splitscreen$skin(CallbackInfoReturnable<PlayerSkin> cir) {
        String name = ((PlayerInfo) (Object) this).getProfile().name();
        cir.setReturnValue(Skins.apply(name, cir.getReturnValue()));
    }
}
