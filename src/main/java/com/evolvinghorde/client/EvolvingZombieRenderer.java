package com.evolvinghorde.client;

import com.evolvinghorde.entity.EvolvingZombie;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class EvolvingZombieRenderer extends MobRenderer<EvolvingZombie, ZombieModel<EvolvingZombie>> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation("textures/entity/zombie/zombie.png");

    public EvolvingZombieRenderer(EntityRendererProvider.Context context) {
        super(context, new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(EvolvingZombie entity) {
        return TEXTURE;
    }
}
