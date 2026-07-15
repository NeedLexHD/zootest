package com.lex3d.ultimatezootaming.client.render;

import com.lex3d.ultimatezootaming.entities.VisitorEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class VisitorRenderer extends GeoEntityRenderer<VisitorEntity> {
    public VisitorRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new VisitorModel());
        this.shadowRadius = 0.4f;
    }
}
