package com.lex3d.ultimatezootaming.core.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Envoie au client la liste des enclos + la liste des soigneurs du joueur, pour
 * afficher le GUI de gestion (renommage des enclos + affectation des soigneurs).
 */
public class SyncZonesS2CPacket {

    public record ZoneInfo(UUID id, String name, int size,
                            int animalCount, int speciesCount, int avgWelfare,
                            int sickCount, int feederCount, List<String> animalNames,
                            int zoneType) {}

    /** Un soigneur : id d'entite (pour le retrouver), nom affiche, id de l'enclos assigne (ou null). */
    public record KeeperInfo(int entityId, String name, UUID assignedZone, int job) {}

    private final List<ZoneInfo> zones;
    private final List<KeeperInfo> keepers;
    private final int zooScore;      // 0-100
    private final int globalSpecies; // especes distinctes dans tout le zoo
    private final int treasury;      // emeraudes dans les Caisses du Zoo

    public SyncZonesS2CPacket(List<ZoneInfo> zones, List<KeeperInfo> keepers,
                              int zooScore, int globalSpecies, int treasury) {
        this.zones = zones;
        this.keepers = keepers;
        this.zooScore = zooScore;
        this.globalSpecies = globalSpecies;
        this.treasury = treasury;
    }

    public static void encode(SyncZonesS2CPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.zones.size());
        for (ZoneInfo z : packet.zones) {
            buf.writeUUID(z.id());
            buf.writeUtf(z.name());
            buf.writeInt(z.size());
            buf.writeInt(z.animalCount());
            buf.writeInt(z.speciesCount());
            buf.writeInt(z.avgWelfare());
            buf.writeInt(z.sickCount());
            buf.writeInt(z.feederCount());
            buf.writeInt(z.animalNames().size());
            for (String n2 : z.animalNames()) buf.writeUtf(n2);
            buf.writeInt(z.zoneType());
        }
        buf.writeInt(packet.zooScore);
        buf.writeInt(packet.globalSpecies);
        buf.writeInt(packet.treasury);
        buf.writeInt(packet.keepers.size());
        for (KeeperInfo k : packet.keepers) {
            buf.writeInt(k.entityId());
            buf.writeUtf(k.name());
            buf.writeInt(k.job());
            buf.writeBoolean(k.assignedZone() != null);
            if (k.assignedZone() != null) buf.writeUUID(k.assignedZone());
        }
    }

    public static SyncZonesS2CPacket decode(FriendlyByteBuf buf) {
        int n = buf.readInt();
        List<ZoneInfo> zones = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            UUID zid = buf.readUUID(); String zname = buf.readUtf(); int zsize = buf.readInt();
            int ac = buf.readInt(), sc = buf.readInt(), aw = buf.readInt(), sk = buf.readInt(), fc = buf.readInt();
            int nn = buf.readInt();
            List<String> names = new ArrayList<>();
            for (int j = 0; j < nn; j++) names.add(buf.readUtf());
            int ztype = buf.readInt();
            zones.add(new ZoneInfo(zid, zname, zsize, ac, sc, aw, sk, fc, names, ztype));
        }
        int zooScore = buf.readInt();
        int globalSpecies = buf.readInt();
        int treasury = buf.readInt();
        int m = buf.readInt();
        List<KeeperInfo> keepers = new ArrayList<>();
        for (int i = 0; i < m; i++) {
            int id = buf.readInt();
            String name = buf.readUtf();
            int job = buf.readInt();
            UUID zone = buf.readBoolean() ? buf.readUUID() : null;
            keepers.add(new KeeperInfo(id, name, zone, job));
        }
        return new SyncZonesS2CPacket(zones, keepers, zooScore, globalSpecies, treasury);
    }

    public static void handle(SyncZonesS2CPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.lex3d.ultimatezootaming.client.ClientSetup.openZoneScreen(
                        packet.zones, packet.keepers, packet.zooScore,
                        packet.globalSpecies, packet.treasury)));
        ctx.setPacketHandled(true);
    }

    public List<ZoneInfo> getZones() { return zones; }
    public List<KeeperInfo> getKeepers() { return keepers; }
}
