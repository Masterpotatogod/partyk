package com.splitscreen.mixin;

import com.splitscreen.Controller;
import com.splitscreen.Guest;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "runTick", at = @At("HEAD"))
    private void splitscreen$readController(CallbackInfo ci) {
        if (Guest.ACTIVE) Controller.frame((Minecraft) (Object) this);
    }
}
