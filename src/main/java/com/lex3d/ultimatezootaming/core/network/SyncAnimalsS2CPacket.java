package com.lex3d.ultimatezootaming.core.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** Le serveur renvoie la fiche des animaux d'un enclos. */
public class SyncAnimalsS2CPacket {

    public record AnimalInfo(int entityId, String name, String species,
                             int welfare, boolean sick, boolean baby, String trait) {}

    private final UUID zoneId;
    private final String zoneName;
    private final List<AnimalInfo> animals;

    public SyncAnimalsS2CPacket(UUID zoneId, String zoneName, List<AnimalInfo> animals) {
        this.zoneId = zoneId;
        this.zoneName = zoneName;
        this.animals = animals;
    }

    public static void encode(SyncAnimalsS2CPacket p, FriendlyByteBuf buf) {
        buf.writeUUID(p.zoneId);
        buf.writeUtf(p.zoneName);
        buf.writeInt(p.animals.size());
        for (AnimalInfo a : p.animals) {
            buf.writeInt(a.entityId());
            buf.writeUtf(a.name());
            buf.writeUtf(a.species());
            buf.writeInt(a.welfare());
            buf.writeBoolean(a.sick());
            buf.writeBoolean(a.baby());
            buf.writeUtf(a.trait());
        }
    }

    public static SyncAnimalsS2CPacket decode(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        String name = buf.readUtf();
        int n = buf.readInt();
        List<AnimalInfo> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(new AnimalInfo(buf.readInt(), buf.readUtf(), buf.readUtf(),
                    buf.readInt(), buf.readBoolean(), buf.readBoolean(), buf.readUtf()));
        }
        return new SyncAnimalsS2CPacket(id, name, list);
    }

    public static void handle(SyncAnimalsS2CPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () ->
                        com.lex3d.ultimatezootaming.client.ClientSetup.openAnimalScreen(
                                packet.zoneId, packet.zoneName, packet.animals)));
        ctx.setPacketHandled(true);
    }
}
