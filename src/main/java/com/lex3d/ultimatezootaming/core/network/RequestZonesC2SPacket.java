package com.lex3d.ultimatezootaming.core.network;

import com.lex3d.ultimatezootaming.saveddata.ZooSavedData;
import com.lex3d.ultimatezootaming.zones.ZooZone;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Le client demande la liste de ses enclos (pour ouvrir le GUI de gestion). */
public class RequestZonesC2SPacket {

    public RequestZonesC2SPacket() {}

    public static void encode(RequestZonesC2SPacket packet, FriendlyByteBuf buf) {}

    public static RequestZonesC2SPacket decode(FriendlyByteBuf buf) {
        return new RequestZonesC2SPacket();
    }

    public static void handle(RequestZonesC2SPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            List<SyncZonesS2CPacket.ZoneInfo> infos = new ArrayList<>();
            for (ZooZone zone : ZooSavedData.get(player.serverLevel()).getAllZones()) {
                infos.add(summarize(player.serverLevel(), zone));
            }
            // Collecte les soigneurs du joueur, charges dans le monde
            List<SyncZonesS2CPacket.KeeperInfo> keepers = new ArrayList<>();
            for (com.lex3d.ultimatezootaming.entities.ZooKeeperEntity keeper :
                    player.serverLevel().getEntitiesOfClass(
                            com.lex3d.ultimatezootaming.entities.ZooKeeperEntity.class,
                            player.getBoundingBox().inflate(256))) {
                { // multi : tous les soigneurs du zoo sont geres en commun
                    keepers.add(new SyncZonesS2CPacket.KeeperInfo(
                            keeper.getId(), keeper.getName().getString(),
                            keeper.getAssignedZone(), keeper.getJob()));
                }
            }
            // Note globale du zoo : moyenne ponderee du bien-etre + especes - malades
            int totalAnimals = 0, weighted = 0, totalSick = 0;
            java.util.Set<net.minecraft.world.entity.EntityType<?>> allSpecies = new java.util.HashSet<>();
            for (ZooZone zone : ZooSavedData.get(player.serverLevel()).getAllZones()) {
                if (!zone.isAnimalZone()) continue;
                for (net.minecraft.world.entity.animal.Animal a : player.serverLevel().getEntitiesOfClass(
                        net.minecraft.world.entity.animal.Animal.class, zone.boundingBox(),
                        an -> an.isAlive() && zone.contains(an.blockPosition())
                                && an.getCapability(com.lex3d.ultimatezootaming.capability.CapabilityHandler.TAMING_DATA)
                                    .resolve().map(com.lex3d.ultimatezootaming.capability.TamingData::isTamed).orElse(false))) {
                    allSpecies.add(a.getType());
                    totalAnimals++;
                    var d = a.getCapability(com.lex3d.ultimatezootaming.capability.CapabilityHandler.TAMING_DATA)
                            .resolve().orElse(null);
                    if (d != null) {
                        weighted += d.getSatisfaction();
                        if (d.isSick()) totalSick++;
                    }
                }
            }
            int avg = totalAnimals == 0 ? 0 : weighted / totalAnimals;
            int speciesBonus = Math.min(20, allSpecies.size());  // +1 par espece, max 20
            int sickMalus = Math.min(20, totalSick * 4);
            int zooScore = Math.max(0, Math.min(100, (int) (avg * 0.8) + speciesBonus - sickMalus));

            NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new SyncZonesS2CPacket(infos, keepers, zooScore, allSpecies.size(),
                            com.lex3d.ultimatezootaming.blocks.ZooVaultBlock.totalBalance(player.serverLevel())));
        });
        ctx.setPacketHandled(true);
    }

    /** Calcule le resume d'un enclos (animaux, especes, bien-etre moyen, malades, mangeoires). */
    private static SyncZonesS2CPacket.ZoneInfo summarize(
            net.minecraft.server.level.ServerLevel level, ZooZone zone) {
        java.util.List<net.minecraft.world.entity.animal.Animal> animals =
                level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, zone.boundingBox(),
                        a -> a.isAlive() && zone.contains(a.blockPosition())
                                && a.getCapability(com.lex3d.ultimatezootaming.capability.CapabilityHandler.TAMING_DATA)
                                    .resolve().map(com.lex3d.ultimatezootaming.capability.TamingData::isTamed).orElse(false));

        java.util.Set<net.minecraft.world.entity.EntityType<?>> species = new java.util.HashSet<>();
        java.util.List<String> names = new java.util.ArrayList<>();
        int welfareSum = 0, sick = 0;
        for (net.minecraft.world.entity.animal.Animal a : animals) {
            species.add(a.getType());
            if (names.size() < 12) names.add(a.getName().getString());
            var data = a.getCapability(com.lex3d.ultimatezootaming.capability.CapabilityHandler.TAMING_DATA)
                    .resolve().orElse(null);
            if (data != null) {
                welfareSum += data.getSatisfaction();
                if (data.isSick()) sick++;
            }
        }
        int avg = animals.isEmpty() ? 0 : welfareSum / animals.size();

        // Compte les mangeoires de l'enclos
        int feeders = 0;
        net.minecraft.world.phys.AABB bb = zone.boundingBox().inflate(1, 1, 1);
        for (net.minecraft.core.BlockPos p : net.minecraft.core.BlockPos.betweenClosed(
                (int) bb.minX, (int) bb.minY, (int) bb.minZ,
                (int) bb.maxX, (int) bb.maxY, (int) bb.maxZ)) {
            if (zone.containsNear(p) && level.getBlockEntity(p)
                    instanceof com.lex3d.ultimatezootaming.blocks.FeederBlockEntity) {
                feeders++;
            }
        }

        return new SyncZonesS2CPacket.ZoneInfo(zone.getId(), zone.getName(), zone.size(),
                animals.size(), species.size(), avg, sick, feeders, names, zone.getZoneType());
    }
}