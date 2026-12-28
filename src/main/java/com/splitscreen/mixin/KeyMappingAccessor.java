package com.splitscreen.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
    @Accessor("isDown")
    void splitscreen$setDown(boolean down);

    @Accessor("clickCount")
    int splitscreen$getClickCount();

    @Accessor("clickCount")
    void splitscreen$setClickCount(int count);
}
