package com.lex3d.ultimatezootaming.client;

import com.lex3d.ultimatezootaming.UltimateZooTame;
import com.lex3d.ultimatezootaming.client.gui.ConfigModScreen;
import com.lex3d.ultimatezootaming.client.gui.MaternityScreen;
import com.lex3d.ultimatezootaming.client.gui.WhistleScreen;
import com.lex3d.ultimatezootaming.client.toasts.BirthToast;
import com.lex3d.ultimatezootaming.core.network.SyncFamiliarsS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Point d'entree cote client uniquement (jamais charge sur un serveur dedie grace
 * au DistExecutor dans UltimateZooTame). Sert de petit hub pour que les packets et
 * les items puissent piloter les ecrans/toasts sans dependre les uns des autres.
 */
public class ClientSetup {

    private static final List<SyncFamiliarsS2CPacket.FamiliarInfo> FAMILIARS_CACHE = new ArrayList<>();
    private static final List<PendingBaby> PENDING_BABIES = new ArrayList<>();

    public record PendingBaby(UUID uuid, String descriptionId) {}

    public static void init() {
        UltimateZooTame.LOGGER.info("[UltimateZooTaming] Client setup termine.");
    }

    /**
     * Accroche ConfigModScreen au bouton "Config" de l'ecran des mods Forge natif.
     * DOIT rester dans cette classe (client-only) et jamais dans UltimateZooTame :
     * meme derriere un DistExecutor, une methode qui reference ConfigScreenHandler/
     * ConfigModScreen depuis la classe principale du mod fait planter le chargement
     * sur serveur dedie (la classe entiere est verifiee au chargement, pas juste
     * la partie executee).
     */
    public static void registerConfigScreen() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((client, parentScreen) -> new ConfigModScreen(parentScreen)));
    }

    public static void updateFamiliarsCache(List<SyncFamiliarsS2CPacket.FamiliarInfo> familiars) {
        FAMILIARS_CACHE.clear();
        FAMILIARS_CACHE.addAll(familiars);
        if (Minecraft.getInstance().screen instanceof WhistleScreen whistleScreen) {
            whistleScreen.refresh(FAMILIARS_CACHE);
        }
    }

    public static List<SyncFamiliarsS2CPacket.FamiliarInfo> getFamiliarsCache() {
        return FAMILIARS_CACHE;
    }

    public static void openHabitatScreen(java.util.Map<String, com.lex3d.ultimatezootaming.welfare.HabitatManager.Entry> overrides) {
        net.minecraft.client.Minecraft.getInstance().setScreen(
                new com.lex3d.ultimatezootaming.client.gui.HabitatConfigScreen(overrides));
    }

    public static void openAnimalScreen(java.util.UUID zoneId, String zoneName,
            java.util.List<com.lex3d.ultimatezootaming.core.network.SyncAnimalsS2CPacket.AnimalInfo> animals) {
        net.minecraft.client.Minecraft.getInstance().setScreen(
                new com.lex3d.ultimatezootaming.client.gui.AnimalListScreen(zoneId, zoneName, animals));
    }

    public static void openGuideScreen() {
        net.minecraft.client.Minecraft.getInstance().setScreen(
                new com.lex3d.ultimatezootaming.client.gui.ZooGuideScreen());
    }

    public static void openZoneScreen(
            java.util.List<com.lex3d.ultimatezootaming.core.network.SyncZonesS2CPacket.ZoneInfo> zones,
            java.util.List<com.lex3d.ultimatezootaming.core.network.SyncZonesS2CPacket.KeeperInfo> keepers,
            int zooScore, int globalSpecies, int treasury) {
        net.minecraft.client.Minecraft.getInstance().setScreen(
                new com.lex3d.ultimatezootaming.client.gui.ZoneManagerScreen(
                        zones, keepers, zooScore, globalSpecies, treasury));
    }

    public static void openWhistleScreen(UUID focusUUID) {
        Minecraft.getInstance().setScreen(new WhistleScreen(FAMILIARS_CACHE, focusUUID));
    }

    public static void showBirthToast(UUID babyUUID, String descriptionId) {
        PENDING_BABIES.add(new PendingBaby(babyUUID, descriptionId));
        Minecraft.getInstance().getToasts().addToast(new BirthToast(descriptionId));
    }

    public static List<PendingBaby> getPendingBabies() {
        return PENDING_BABIES;
    }

    public static void openMaternityScreen() {
        Minecraft.getInstance().setScreen(new MaternityScreen(new ArrayList<>(PENDING_BABIES)));
    }

    public static void clearPendingBaby(UUID uuid) {
        PENDING_BABIES.removeIf(b -> b.uuid().equals(uuid));
    }
}
