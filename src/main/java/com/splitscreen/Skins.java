package com.splitscreen;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Replaces the controller player's skin with a PNG file. Both games run this. */
public final class Skins {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("splitscreen", "guest_skin");
    private static String loadedPath;
    private static boolean loadedOk;
    private static TextureResources texture;

    public static PlayerSkin apply(String playerName, PlayerSkin original) {
        String guestName = Guest.ACTIVE ? Guest.NAME : Host.guestName();
        String path = Guest.ACTIVE ? Guest.SKIN : Host.guestSkin();
        boolean slim = Guest.ACTIVE ? Guest.SLIM : Host.guestSlim();

        if (guestName == null || path == null || path.isEmpty() || !guestName.equalsIgnoreCase(playerName)) {
            return original;
        }
        if (!load(path)) return original;

        return new PlayerSkin(new ClientAsset.ResourceTexture(ID, ID), original.cape(), original.elytra(),
                slim ? PlayerModelType.SLIM : PlayerModelType.WIDE, original.secure());
    }

    /** Loads the file once. A failure is remembered so it is not retried every frame. */
    private static boolean load(String path) {
        if (path.equals(loadedPath)) return loadedOk;
        loadedPath = path;
        loadedOk = false;
        try (InputStream in = Files.newInputStream(Path.of(path))) {
            NativeImage image = NativeImage.read(in);
            if (image.getWidth() != 64 || image.getHeight() != 64) {
                image.close();
                SplitscreenClient.LOGGER.warn("Skin must be a 64x64 PNG: {}", path);
                return false;
            }
            TextureResources previous = texture;
            texture = TextureResources.from2dImage(() -> "splitscreen guest skin", image);
            Minecraft.getInstance().getTextureManager().registerProvider(ID, new ExternalTextureProvider(texture));
            if (previous != null) previous.close();
            loadedOk = true;
        } catch (IOException | RuntimeException e) {
            SplitscreenClient.LOGGER.warn("Could not load skin {}", path, e);
        }
        return loadedOk;
    }

    /** Called when the skin setting changes, so an edited file is read again. */
    public static void reload() {
        loadedPath = null;
    }

    private Skins() {
    }
}
