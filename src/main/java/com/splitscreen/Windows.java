package com.splitscreen;

import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDL_Rect;
import org.lwjgl.system.MemoryStack;

/** Puts the two game windows next to each other. */
public final class Windows {
    private static final int TITLE_BAR = 32;

    public static void leaveFullscreen(Minecraft minecraft) {
        // Does nothing if the window is not fullscreen.
        SDLVideo.SDL_SetWindowFullscreen(minecraft.getWindow().handle(), false);
    }
    

    /** @param second false for the keyboard player (left/top), true for the controller player */
    public static void place(Minecraft minecraft, boolean second, boolean topBottom) {
        long window = minecraft.getWindow().handle();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            SDL_Rect area = SDL_Rect.malloc(stack);
            int display = SDLVideo.SDL_GetDisplayForWindow(window);
            if (!SDLVideo.SDL_GetDisplayUsableBounds(display, area)) return;

            int width = topBottom ? area.w() : area.w() / 2;
            int height = topBottom ? area.h() / 2 : area.h();
            int x = area.x() + (!topBottom && second ? width : 0);
            int y = area.y() + (topBottom && second ? height : 0);

            SDLVideo.SDL_RestoreWindow(window);
            SDLVideo.SDL_SetWindowSize(window, width, height - TITLE_BAR);
            SDLVideo.SDL_SetWindowPosition(window, x, y + TITLE_BAR);
        }
    }

    private Windows() {
    }
}
