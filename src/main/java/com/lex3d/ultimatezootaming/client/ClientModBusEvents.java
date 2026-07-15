package com.lex3d.ultimatezootaming.client;

import com.lex3d.ultimatezootaming.UltimateZooTame;
import com.lex3d.ultimatezootaming.client.render.NetTrapRenderer;
import com.lex3d.ultimatezootaming.client.render.ZooKeeperRenderer;
import com.lex3d.ultimatezootaming.core.init.ModEntities;
import com.lex3d.ultimatezootaming.client.render.TrappingCageRenderer;
import com.lex3d.ultimatezootaming.core.init.ModBlockEntities;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = UltimateZooTame.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientModBusEvents {

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onRegisterItemColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) ->
                        com.lex3d.ultimatezootaming.items.PlushItem.colorOf(stack),
                com.lex3d.ultimatezootaming.core.init.ModItems.PLUSH.get());
    }

    public static final KeyMapping OPEN_MATERNITY = new KeyMapping(
            "key.ultimatezootaming.open_maternity",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_K,
            "key.categories.ultimatezootaming"
    );

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_MATERNITY);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "welfare_bar",
                com.lex3d.ultimatezootaming.client.WelfareOverlay.INSTANCE);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.TRAPPING_CAGE.get(), TrappingCageRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.FEEDER.get(),
                com.lex3d.ultimatezootaming.client.render.FeederRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.KEEPER_LOCKER.get(),
                com.lex3d.ultimatezootaming.client.render.KeeperLockerRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.NET_TRAP.get(), NetTrapRenderer::new);
        event.registerEntityRenderer(ModEntities.ZOO_KEEPER.get(), ZooKeeperRenderer::new);
        event.registerEntityRenderer(ModEntities.VISITOR.get(),
                com.lex3d.ultimatezootaming.client.render.VisitorRenderer::new);
    }
}
