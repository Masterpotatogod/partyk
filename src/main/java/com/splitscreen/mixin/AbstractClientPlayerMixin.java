package com.splitscreen.mixin;

import com.splitscreen.Skins;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void splitscreen$skin(CallbackInfoReturnable<PlayerSkin> cir) {
        String name = ((AbstractClientPlayer) (Object) this).getGameProfile().name();
        cir.setReturnValue(Skins.apply(name, cir.getReturnValue()));
    }
}
