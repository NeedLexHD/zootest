package com.lex3d.ultimatezootaming.client.render;

import com.lex3d.ultimatezootaming.UltimateZooTame;
import com.lex3d.ultimatezootaming.entities.VisitorEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/** Le visiteur reutilise le squelette du soigneur, avec ses propres skins. */
public class VisitorModel extends GeoModel<VisitorEntity> {

    @Override
    public ResourceLocation getModelResource(VisitorEntity e) {
        return new ResourceLocation(UltimateZooTame.MODID, "geo/zookeeper.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(VisitorEntity e) {
        // Vrai skin Minecraft : pseudo configure (telecharge) ou skin par defaut
        return VisitorSkinCache.get(e, e.getSkinName());
    }

    @Override
    public ResourceLocation getAnimationResource(VisitorEntity e) {
        return new ResourceLocation(UltimateZooTame.MODID, "animations/zookeeper.animation.json");
    }
}
