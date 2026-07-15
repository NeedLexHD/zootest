package com.lex3d.ultimatezootaming.client.render;

import com.lex3d.ultimatezootaming.UltimateZooTame;
import com.lex3d.ultimatezootaming.entities.ZooKeeperEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ZooKeeperModel extends GeoModel<ZooKeeperEntity> {

    @Override
    public ResourceLocation getModelResource(ZooKeeperEntity e) {
        return new ResourceLocation(UltimateZooTame.MODID, "geo/zookeeper.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(ZooKeeperEntity e) {
        // Skin aleatoire tire a l'apparition (1 a 4). Depose tes skins au format
        // Minecraft (64x64) dans textures/entity/keeper/zookeeper_1.png .. _4.png
        int variant = e.getSkin() + 1;
        return new ResourceLocation(UltimateZooTame.MODID,
                "textures/entity/keeper/zookeeper_" + variant + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(ZooKeeperEntity e) {
        return new ResourceLocation(UltimateZooTame.MODID, "animations/zookeeper.animation.json");
    }
}
