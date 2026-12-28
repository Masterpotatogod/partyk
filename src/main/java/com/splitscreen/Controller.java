package com.splitscreen;

import com.mojang.blaze3d.platform.InputConstants;
import com.splitscreen.mixin.KeyMappingAccessor;
import com.splitscreen.mixin.MouseHandlerAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDLGamepad;
import org.lwjgl.sdl.SDLHints;
import org.lwjgl.sdl.SDLInit;
import org.lwjgl.sdl.SDLStdinc;

import java.nio.IntBuffer;

/** Reads the gamepad in the second game and turns it into game input. Runs every frame. */
public final class Controller {
    private static final float DEAD_ZONE = 0.18f;
    private static final float TRIGGER_PRESSED = 0.4f;
    private static final float LOOK_DEGREES_PER_SECOND = 200f;

    private static boolean initialised;
    private static boolean failed;
    private static long pad;
    private static long lastFrame = System.nanoTime();
    private static long nextSearch;

    private static final boolean[] down = new boolean[SDLGamepad.SDL_GAMEPAD_BUTTON_COUNT];
    private static final boolean[] before = new boolean[SDLGamepad.SDL_GAMEPAD_BUTTON_COUNT];
    private static boolean rt, lt, rtBefore, ltBefore;

    private static double cursorX, cursorY;
    private static Screen lastScreen;
    private static boolean leftHeld, rightHeld;
    private static boolean sprinting;

    public static void frame(Minecraft minecraft) {
        long now = System.nanoTime();
        float seconds = Math.min((now - lastFrame) / 1_000_000_000f, 0.05f);
        lastFrame = now;

        if (!open()) return;
        SDLGamepad.SDL_UpdateGamepads();
        read();

        float lx = axis(SDLGamepad.SDL_GAMEPAD_AXIS_LEFTX);
        float ly = axis(SDLGamepad.SDL_GAMEPAD_AXIS_LEFTY);
        float rx = axis(SDLGamepad.SDL_GAMEPAD_AXIS_RIGHTX);
        float ry = axis(SDLGamepad.SDL_GAMEPAD_AXIS_RIGHTY);

        Screen screen = minecraft.gui.screen();
        if (screen != lastScreen) {
            screenChanged(minecraft, screen);
        }

        if (screen != null) {
            menu(minecraft, screen, lx, ly, ry, seconds);
        } else if (minecraft.player != null) {
            game(minecraft, lx, ly, rx, ry, seconds);
        }

        if (lx != 0 || ly != 0 || rx != 0 || ry != 0 || anyPressed()) {
            minecraft.getFramerateLimitTracker().onInputReceived();
        }
    }

    private static boolean open() {
        if (failed) return false;
        if (!initialised) {
            // The second window is usually not focused, so this hint is essential.
            SDLHints.SDL_SetHint(SDLHints.SDL_HINT_JOYSTICK_ALLOW_BACKGROUND_EVENTS, "1");
            if (!SDLInit.SDL_InitSubSystem(SDLInit.SDL_INIT_GAMEPAD)) {
                SplitscreenClient.LOGGER.error("Gamepad support failed: {}", SDLError.SDL_GetError());
                failed = true;
                return false;
            }
            initialised = true;
        }
        if (pad != 0 && SDLGamepad.SDL_GamepadConnected(pad)) return true;
        if (pad != 0) {
            SDLGamepad.SDL_CloseGamepad(pad);
            pad = 0;
            releaseGameKeys(Minecraft.getInstance());
        }
        if (System.nanoTime() < nextSearch) return false;
        nextSearch = System.nanoTime() + 1_000_000_000L;

        SDLGamepad.SDL_UpdateGamepads();
        IntBuffer ids = SDLGamepad.SDL_GetGamepads();
        if (ids == null) return false;
        if (ids.remaining() > 0) {
            pad = SDLGamepad.SDL_OpenGamepad(ids.get(ids.position()));
        }
        SDLStdinc.SDL_free(ids);
        return pad != 0;
    }

    private static void read() {
        System.arraycopy(down, 0, before, 0, down.length);
        for (int i = 0; i < down.length; i++) {
            down[i] = SDLGamepad.SDL_GetGamepadButton(pad, i);
        }
        rtBefore = rt;
        ltBefore = lt;
        rt = SDLGamepad.SDL_GetGamepadAxis(pad, SDLGamepad.SDL_GAMEPAD_AXIS_RIGHT_TRIGGER) / 32767f > TRIGGER_PRESSED;
        lt = SDLGamepad.SDL_GetGamepadAxis(pad, SDLGamepad.SDL_GAMEPAD_AXIS_LEFT_TRIGGER) / 32767f > TRIGGER_PRESSED;
    }

    private static float axis(int axis) {
        float value = SDLGamepad.SDL_GetGamepadAxis(pad, axis) / 32767f;
        if (Math.abs(value) < DEAD_ZONE) return 0;
        return Math.signum(value) * Math.min(1f, (Math.abs(value) - DEAD_ZONE) / (1f - DEAD_ZONE));
    }

    private static boolean pressed(int button) {
        return down[button] && !before[button];
    }

    private static boolean released(int button) {
        return !down[button] && before[button];
    }

    private static boolean anyPressed() {
        for (boolean b : down) {
            if (b) return true;
        }
        return rt || lt;
    }

    // ---- walking around ----

    private static void game(Minecraft minecraft, float lx, float ly, float rx, float ry, float seconds) {
        Options options = minecraft.options;

        // Squaring the stick gives fine aim near the middle. Entity.turn scales its input by 0.15.
        double scale = LOOK_DEGREES_PER_SECOND * seconds / 0.15;
        minecraft.player.turn(rx * Math.abs(rx) * scale, ry * Math.abs(ry) * scale);

        hold(options.keyUp, ly < -0.2f);
        hold(options.keyDown, ly > 0.2f);
        hold(options.keyLeft, lx < -0.2f);
        hold(options.keyRight, lx > 0.2f);

        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_LEFT_STICK)) sprinting = true;
        if (ly >= -0.2f) sprinting = false;
        hold(options.keySprint, sprinting);

        hold(options.keyJump, down[SDLGamepad.SDL_GAMEPAD_BUTTON_SOUTH]);
        hold(options.keyShift, down[SDLGamepad.SDL_GAMEPAD_BUTTON_EAST]);
        hold(options.keyAttack, rt);
        if (rt && !rtBefore) click(options.keyAttack);
        hold(options.keyUse, lt);
        if (lt && !ltBefore) click(options.keyUse);
        hold(options.keyPlayerList, down[SDLGamepad.SDL_GAMEPAD_BUTTON_BACK]);

        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_NORTH)) click(options.keyInventory);
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_WEST)) click(options.keySwapOffhand);
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_DOWN)) click(options.keyDrop);
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_UP)) click(options.keyTogglePerspective);
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_RIGHT_STICK)) click(options.keyPickItem);

        Inventory inventory = minecraft.player.getInventory();
        int size = Inventory.getSelectionSize();
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_RIGHT_SHOULDER)) {
            inventory.setSelectedSlot((inventory.getSelectedSlot() + 1) % size);
        }
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_LEFT_SHOULDER)) {
            inventory.setSelectedSlot((inventory.getSelectedSlot() + size - 1) % size);
        }

        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_START)) {
            minecraft.gui.setScreen(new PauseScreen(true));
        }
    }

    // ---- inventory and menus: a cursor moved by the controller ----

    private static void screenChanged(Minecraft minecraft, Screen screen) {
        if (screen == null) {
            leftHeld = rightHeld = false;
        } else if (lastScreen == null) {
            releaseGameKeys(minecraft);
            cursorX = minecraft.getWindow().getScreenWidth() / 2.0;
            cursorY = minecraft.getWindow().getScreenHeight() / 2.0;
            move(minecraft, 0, 0);
        }
        lastScreen = screen;
    }

    private static void menu(Minecraft minecraft, Screen screen, float lx, float ly, float scroll, float seconds) {
        double width = minecraft.getWindow().getScreenWidth();
        double height = minecraft.getWindow().getScreenHeight();

        double speed = width * 0.6 * seconds;
        double dx = lx * Math.abs(lx) * speed;
        double dy = ly * Math.abs(ly) * speed;

        // The d-pad jumps exactly one inventory slot (18 GUI pixels).
        double slot = 18.0 * width / minecraft.getWindow().getGuiScaledWidth();
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_LEFT)) dx -= slot;
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_RIGHT)) dx += slot;
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_UP)) dy -= slot;
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_DOWN)) dy += slot;

        if (dx != 0 || dy != 0) {
            double newX = Math.clamp(cursorX + dx, 0, width - 1);
            double newY = Math.clamp(cursorY + dy, 0, height - 1);
            double movedX = newX - cursorX;
            double movedY = newY - cursorY;
            cursorX = newX;
            cursorY = newY;
            move(minecraft, movedX, movedY);
        }

        // A = left click (hold to drag), X = right click, Y = shift click, B = close.
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_SOUTH)) {
            leftHeld = true;
            mouse(minecraft, InputConstants.MOUSE_BUTTON_LEFT, InputConstants.PRESS, 0);
        }
        if (leftHeld && released(SDLGamepad.SDL_GAMEPAD_BUTTON_SOUTH)) {
            leftHeld = false;
            mouse(minecraft, InputConstants.MOUSE_BUTTON_LEFT, InputConstants.RELEASE, 0);
        }
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_WEST)) {
            rightHeld = true;
            mouse(minecraft, InputConstants.MOUSE_BUTTON_RIGHT, InputConstants.PRESS, 0);
        }
        if (rightHeld && released(SDLGamepad.SDL_GAMEPAD_BUTTON_WEST)) {
            rightHeld = false;
            mouse(minecraft, InputConstants.MOUSE_BUTTON_RIGHT, InputConstants.RELEASE, 0);
        }
        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_NORTH)) {
            mouse(minecraft, InputConstants.MOUSE_BUTTON_LEFT, InputConstants.PRESS, InputConstants.MOD_SHIFT);
            mouse(minecraft, InputConstants.MOUSE_BUTTON_LEFT, InputConstants.RELEASE, InputConstants.MOD_SHIFT);
        }

        if (scroll != 0) {
            ((MouseHandlerAccessor) minecraft.mouseHandler)
                    .splitscreen$onScroll(minecraft.getWindow().handle(), 0, -scroll * seconds * 8);
        }

        if (pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_EAST) || pressed(SDLGamepad.SDL_GAMEPAD_BUTTON_START)) {
            screen.onClose();
        }
    }

    private static void move(Minecraft minecraft, double dx, double dy) {
        ((MouseHandlerAccessor) minecraft.mouseHandler)
                .splitscreen$onMove(minecraft.getWindow().handle(), cursorX, cursorY, dx, dy);
    }

    private static void mouse(Minecraft minecraft, int button, int action, int modifiers) {
        ((MouseHandlerAccessor) minecraft.mouseHandler).splitscreen$onButton(
                minecraft.getWindow().handle(), new MouseButtonInfo(button, modifiers), action);
    }

    /** A white arrow drawn over menus. */
    public static void drawCursor(Minecraft minecraft, GuiGraphicsExtractor graphics) {
        if (pad == 0) return;
        int x = (int) (cursorX * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getScreenWidth());
        int y = (int) (cursorY * minecraft.getWindow().getGuiScaledHeight() / minecraft.getWindow().getScreenHeight());
        for (int row = 0; row < 9; row++) {
            graphics.fill(x - 1, y + row - 1, x + row + 2, y + row + 2, 0xFF000000);
        }
        for (int row = 0; row < 9; row++) {
            graphics.fill(x, y + row, x + row + 1, y + row + 1, 0xFFFFFFFF);
        }
    }

    // ---- key helpers ----

    private static void hold(KeyMapping key, boolean isDown) {
        ((KeyMappingAccessor) key).splitscreen$setDown(isDown);
    }

    private static void click(KeyMapping key) {
        KeyMappingAccessor access = (KeyMappingAccessor) key;
        access.splitscreen$setClickCount(access.splitscreen$getClickCount() + 1);
    }

    private static void releaseGameKeys(Minecraft minecraft) {
        Options o = minecraft.options;
        for (KeyMapping key : new KeyMapping[]{o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift,
                o.keySprint, o.keyAttack, o.keyUse, o.keyPlayerList}) {
            hold(key, false);
        }
        sprinting = false;
    }

    private Controller() {
    }
}
