package com.splitscreen.mixin;

import com.splitscreen.Guest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The second game must never capture the real mouse, which belongs to the keyboard player. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "grabMouse", at = @At("HEAD"), cancellable = true)
    private void splitscreen$noGrab(CallbackInfo ci) {
        if (Guest.ACTIVE) ci.cancel();
    }

    @Inject(method = "releaseMouse", at = @At("HEAD"), cancellable = true)
    private void splitscreen$noRelease(CallbackInfo ci) {
        if (Guest.ACTIVE) ci.cancel();
    }

    /** The game only lets you keep mining while it believes the mouse is captured. */
    @Inject(method = "isMouseGrabbed", at = @At("HEAD"), cancellable = true)
    private void splitscreen$pretendGrabbed(CallbackInfoReturnable<Boolean> cir) {
        if (Guest.ACTIVE) cir.setReturnValue(Minecraft.getInstance().gui.screen() == null);
    }
}
