package com.splitscreen.mixin;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {
    @Invoker("onMove")
    void splitscreen$onMove(long window, double x, double y, double deltaX, double deltaY);

    @Invoker("onButton")
    void splitscreen$onButton(long window, MouseButtonInfo button, int action);

    @Invoker("onScroll")
    void splitscreen$onScroll(long window, double horizontal, double vertical);
}
