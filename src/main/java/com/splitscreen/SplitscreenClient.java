package com.splitscreen;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;

public class SplitscreenClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("splitscreen");

    private int guestTicks;
    private boolean guestWasInWorld;

    @Override
    public void onInitializeClient() {
        if (Guest.ACTIVE) {
            initGuest();
        } else {
            initHost();
        }
    }

    private void initGuest() {
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            minecraft.options.pauseOnLostFocus = false;
            if (guestTicks == 40) Windows.place(minecraft, true, Guest.TOP_BOTTOM);
            if (guestTicks <= 40) guestTicks++;

            // When the host leaves the world, close the second game.
            if (minecraft.level != null) {
                guestWasInWorld = true;
            } else if (guestWasInWorld) {
                minecraft.stop();
            }
        });

        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) ->
                ScreenEvents.afterExtract(screen).register((current, graphics) ->
                        Controller.drawCursor(Minecraft.getInstance(), graphics)));
    }

    private void initHost() {
        Config.load();
        try {
            Files.createDirectories(FabricLoader.getInstance().getConfigDir().resolve("splitscreen-skins"));
        } catch (java.io.IOException e) {
            LOGGER.warn("Could not create the skins folder", e);
        }

        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (Host.running()) minecraft.options.pauseOnLostFocus = false;
            Host.tick(minecraft);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, minecraft) -> Host.stop());
        ClientLifecycleEvents.CLIENT_STOPPING.register(minecraft -> Host.stop());

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
                ClientCommands.literal("splitscreen")
                        .then(ClientCommands.literal("start").executes(c -> {
                            c.getSource().sendFeedback(Host.start(Minecraft.getInstance()));
                            return 1;
                        }))
                        .then(ClientCommands.literal("stop").executes(c -> {
                            Host.stop();
                            return say(c.getSource(), "Player 2 closed.");
                        }))
                        .then(ClientCommands.literal("name")
                                .then(ClientCommands.argument("name", StringArgumentType.word()).executes(c ->
                                        setName(c.getSource(), StringArgumentType.getString(c, "name")))))
                        .then(ClientCommands.literal("skin")
                                .then(ClientCommands.argument("file", StringArgumentType.greedyString()).executes(c ->
                                        setSkin(c.getSource(), StringArgumentType.getString(c, "file")))))
                        .then(ClientCommands.literal("model")
                                .then(ClientCommands.literal("wide").executes(c -> setSlim(c.getSource(), false)))
                                .then(ClientCommands.literal("slim").executes(c -> setSlim(c.getSource(), true))))
                        .then(ClientCommands.literal("layout")
                                .then(ClientCommands.literal("sidebyside").executes(c -> setLayout(c.getSource(), false)))
                                .then(ClientCommands.literal("topbottom").executes(c -> setLayout(c.getSource(), true))))
                        .then(ClientCommands.literal("guestcommands")
                                .then(ClientCommands.argument("allow", BoolArgumentType.bool()).executes(c -> {
                                    Config.guestCommands = BoolArgumentType.getBool(c, "allow");
                                    Config.save();
                                    return say(c.getSource(), "Saved. Applies the next time the world is opened.");
                                })))));
    }

    private static int say(FabricClientCommandSource source, String message) {
        source.sendFeedback(Component.literal(message));
        return 1;
    }

    private static int setName(FabricClientCommandSource source, String name) {
        if (!name.matches("[A-Za-z0-9_]{3,16}")) {
            source.sendError(Component.literal("Names are 3 to 16 letters, numbers or _"));
            return 0;
        }
        Config.name = name;
        Config.save();
        return say(source, "Player 2 is now called " + name + restartNote());
    }

    private static int setSkin(FabricClientCommandSource source, String input) {
        String text = input.trim().replace("\"", "");
        if (text.equalsIgnoreCase("none")) {
            Config.skin = "";
            Config.save();
            return say(source, "Skin removed." + restartNote());
        }
        // A bare file name is looked up in config/splitscreen-skins
        Path folder = FabricLoader.getInstance().getConfigDir().resolve("splitscreen-skins");
        Path file = folder.resolve(text);
        if (!Files.isRegularFile(file)) {
            source.sendError(Component.literal("File not found: " + file));
            return 0;
        }
        Config.skin = file.toAbsolutePath().toString();
        Config.save();
        return say(source, "Player 2 skin set (needs a 64x64 PNG)." + restartNote());
    }

    private static int setSlim(FabricClientCommandSource source, boolean slim) {
        Config.slim = slim;
        Config.save();
        return say(source, "Model saved." + restartNote());
    }

    private static int setLayout(FabricClientCommandSource source, boolean topBottom) {
        Config.topBottom = topBottom;
        Config.save();
        return say(source, "Layout saved." + restartNote());
    }

    private static String restartNote() {
        return Host.running() ? " Use /splitscreen stop, then start, to apply it." : "";
    }
}
