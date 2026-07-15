package com.lex3d.ultimatezootaming.core.network;

import com.lex3d.ultimatezootaming.UltimateZooTame;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class NetworkHandler {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(UltimateZooTame.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int id = 0;

    private static int nextId() {
        return id++;
    }

    public static void register() {
        CHANNEL.registerMessage(nextId(), ConfigSyncC2SPacket.class,
                ConfigSyncC2SPacket::encode, ConfigSyncC2SPacket::decode, ConfigSyncC2SPacket::handle);

        CHANNEL.registerMessage(nextId(), WhistleCommandC2SPacket.class,
                WhistleCommandC2SPacket::encode, WhistleCommandC2SPacket::decode, WhistleCommandC2SPacket::handle);

        CHANNEL.registerMessage(nextId(), UpdateWanderRadiusC2SPacket.class,
                UpdateWanderRadiusC2SPacket::encode, UpdateWanderRadiusC2SPacket::decode, UpdateWanderRadiusC2SPacket::handle);

        CHANNEL.registerMessage(nextId(), BirthToastS2CPacket.class,
                BirthToastS2CPacket::encode, BirthToastS2CPacket::decode, BirthToastS2CPacket::handle);

        CHANNEL.registerMessage(nextId(), RequestFamiliarsC2SPacket.class,
                RequestFamiliarsC2SPacket::encode, RequestFamiliarsC2SPacket::decode, RequestFamiliarsC2SPacket::handle);

        CHANNEL.registerMessage(nextId(), SyncFamiliarsS2CPacket.class,
                SyncFamiliarsS2CPacket::encode, SyncFamiliarsS2CPacket::decode, SyncFamiliarsS2CPacket::handle);

        CHANNEL.registerMessage(nextId(), RequestWelfareC2SPacket.class,
                RequestWelfareC2SPacket::encode, RequestWelfareC2SPacket::decode,
                RequestWelfareC2SPacket::handle);

        CHANNEL.registerMessage(nextId(), WelfareInfoS2CPacket.class,
                WelfareInfoS2CPacket::encode, WelfareInfoS2CPacket::decode,
                WelfareInfoS2CPacket::handle);

        CHANNEL.registerMessage(nextId(), RequestZonesC2SPacket.class,
                RequestZonesC2SPacket::encode, RequestZonesC2SPacket::decode,
                RequestZonesC2SPacket::handle);

        CHANNEL.registerMessage(nextId(), SyncZonesS2CPacket.class,
                SyncZonesS2CPacket::encode, SyncZonesS2CPacket::decode,
                SyncZonesS2CPacket::handle);

        CHANNEL.registerMessage(nextId(), RenameZoneC2SPacket.class,
                RenameZoneC2SPacket::encode, RenameZoneC2SPacket::decode,
                RenameZoneC2SPacket::handle);

        CHANNEL.registerMessage(nextId(), AssignKeeperC2SPacket.class,
                AssignKeeperC2SPacket::encode, AssignKeeperC2SPacket::decode,
                AssignKeeperC2SPacket::handle);

        CHANNEL.registerMessage(nextId(), SetZoneTypeC2SPacket.class,
                SetZoneTypeC2SPacket::encode, SetZoneTypeC2SPacket::decode,
                SetZoneTypeC2SPacket::handle);

        CHANNEL.registerMessage(nextId(), RequestAnimalsC2SPacket.class,
                RequestAnimalsC2SPacket::encode, RequestAnimalsC2SPacket::decode,
                RequestAnimalsC2SPacket::handle);

        CHANNEL.registerMessage(nextId(), SyncAnimalsS2CPacket.class,
                SyncAnimalsS2CPacket::encode, SyncAnimalsS2CPacket::decode,
                SyncAnimalsS2CPacket::handle);

        CHANNEL.registerMessage(nextId(), ReleaseAnimalC2SPacket.class,
                ReleaseAnimalC2SPacket::encode, ReleaseAnimalC2SPacket::decode,
                ReleaseAnimalC2SPacket::handle);

        CHANNEL.registerMessage(nextId(), OpenHabitatGuiS2CPacket.class,
                OpenHabitatGuiS2CPacket::encode, OpenHabitatGuiS2CPacket::decode,
                OpenHabitatGuiS2CPacket::handle);

        CHANNEL.registerMessage(nextId(), SaveHabitatC2SPacket.class,
                SaveHabitatC2SPacket::encode, SaveHabitatC2SPacket::decode,
                SaveHabitatC2SPacket::handle);

        CHANNEL.registerMessage(nextId(), FamiliarBadgeS2CPacket.class,
                FamiliarBadgeS2CPacket::encode, FamiliarBadgeS2CPacket::decode,
                FamiliarBadgeS2CPacket::handle);

        CHANNEL.registerMessage(nextId(), AdoptBabyC2SPacket.class,
                AdoptBabyC2SPacket::encode, AdoptBabyC2SPacket::decode, AdoptBabyC2SPacket::handle);
    }
}
