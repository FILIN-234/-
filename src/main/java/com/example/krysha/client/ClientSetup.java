package com.example.krysha.client;

import com.example.krysha.GangsterEntity;
import com.example.krysha.KryshaMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = KryshaMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(KryshaMod.HOSTILE.get(), GangsterRenderer::new);
        event.registerEntityRenderer(KryshaMod.NEUTRAL.get(), GangsterRenderer::new);
    }

    private static class GangsterRenderer
            extends HumanoidMobRenderer<GangsterEntity, HumanoidModel<GangsterEntity>> {
        GangsterRenderer(EntityRendererProvider.Context context) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(GangsterEntity entity) {
            return new ResourceLocation(KryshaMod.MODID,
                    "textures/entity/gangster_" + Math.floorMod(entity.getSkin(), 3) + ".png");
        }
    }
}
