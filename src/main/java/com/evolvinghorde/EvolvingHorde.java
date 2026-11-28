package com.evolvinghorde;

import com.evolvinghorde.entity.EvolvingZombie;
import com.evolvinghorde.network.HordeNet;
import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

/**
 * 模组入口。只做三件事：注册实体类型、注册属性、挂配置。
 * 算法本体在 com.evolvinghorde.algo 包里，与 Minecraft 完全解耦，可以脱离游戏单独仿真。
 */
@Mod(EvolvingHorde.MOD_ID)
public final class EvolvingHorde {

    public static final String MOD_ID = "evolvinghorde";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);

    public static final RegistryObject<EntityType<EvolvingZombie>> EVOLVING_ZOMBIE =
            ENTITY_TYPES.register("evolving_zombie", () -> EntityType.Builder
                    .of(EvolvingZombie::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build("evolving_zombie"));

    public EvolvingHorde() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITY_TYPES.register(modBus);
        modBus.addListener(this::onAttributeCreation);
        HordeNet.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, EHConfig.SPEC);
        LOGGER.info("Evolving Horde loaded: zombies now carry genomes.");
    }

    private void onAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(EVOLVING_ZOMBIE.get(), EvolvingZombie.createEvolvingAttributes().build());
    }
}
