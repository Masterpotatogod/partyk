package com.splitscreen;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Settings chosen by the keyboard player, saved in config/splitscreen.properties. */
public final class Config {
    public static String name = "Player2";
    public static String skin = "";
    public static boolean slim = false;
    public static boolean topBottom = false;
    public static boolean guestCommands = false;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("splitscreen.properties");
    }

    public static void load() {
        if (!Files.exists(file())) return;
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
            p.load(in);
        } catch (IOException e) {
            SplitscreenClient.LOGGER.warn("Could not read splitscreen config", e);
            return;
        }
        name = p.getProperty("name", name);
        skin = p.getProperty("skin", skin);
        slim = Boolean.parseBoolean(p.getProperty("slim", "false"));
        topBottom = Boolean.parseBoolean(p.getProperty("topBottom", "false"));
        guestCommands = Boolean.parseBoolean(p.getProperty("guestCommands", "false"));
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("name", name);
        p.setProperty("skin", skin);
        p.setProperty("slim", Boolean.toString(slim));
        p.setProperty("topBottom", Boolean.toString(topBottom));
        p.setProperty("guestCommands", Boolean.toString(guestCommands));
        try (Writer out = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            p.store(out, "Couch Splitscreen");
        } catch (IOException e) {
            SplitscreenClient.LOGGER.warn("Could not save splitscreen config", e);
        }
    }

    private Config() {
    }
}
