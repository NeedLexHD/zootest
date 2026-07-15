package com.lex3d.ultimatezootaming.client.render;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Skins des visiteurs, cote client :
 * - un pseudo configure -> le vrai skin est telecharge chez Mojang (cache),
 * - sinon (ou en attendant) -> un des skins Minecraft par defaut, tire selon
 *   l'UUID du visiteur (Steve, Alex, Ari, Efe, Kai, Makena, Noor, Sunny, Zuri).
 */
public final class VisitorSkinCache {

    private static final Map<String, ResourceLocation> RESOLVED = new ConcurrentHashMap<>();
    private static final Set<String> PENDING = ConcurrentHashMap.newKeySet();

    private VisitorSkinCache() {}

    public static ResourceLocation get(Entity entity, String skinName) {
        if (skinName == null || skinName.isBlank()) {
            return DefaultPlayerSkin.getDefaultSkin(entity.getUUID());
        }
        ResourceLocation cached = RESOLVED.get(skinName);
        if (cached != null) return cached;
        request(skinName);
        return DefaultPlayerSkin.getDefaultSkin(entity.getUUID()); // en attendant
    }

    /** Resolution asynchrone du profil puis du skin (une seule fois par pseudo). */
    private static void request(String name) {
        if (!PENDING.add(name)) return;
        try {
            net.minecraft.world.level.block.entity.SkullBlockEntity.updateGameprofile(new GameProfile(null, name),
                    VisitorSkinCache::resolveSkin);
        } catch (Exception e) {
            // hors ligne ou profil introuvable : on garde le skin par defaut
        }
    }

    private static void resolveSkin(GameProfile profile) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            try {
                Map<com.mojang.authlib.minecraft.MinecraftProfileTexture.Type,
                        com.mojang.authlib.minecraft.MinecraftProfileTexture> textures =
                        mc.getSkinManager().getInsecureSkinInformation(profile);
                var skin = textures.get(com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.SKIN);
                if (skin == null) return;
                ResourceLocation loc = mc.getSkinManager().registerTexture(skin,
                        com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.SKIN);
                if (loc != null) RESOLVED.put(profile.getName(), loc);
            } catch (Exception ignored) {
                // pas de skin dispo : le visiteur garde un skin par defaut
            }
        });
    }

    /** Fallback direct (utilise si tout echoue). */
    public static ResourceLocation defaultFor(UUID uuid) {
        return DefaultPlayerSkin.getDefaultSkin(uuid);
    }
}
