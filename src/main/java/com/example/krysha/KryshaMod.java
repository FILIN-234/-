package com.example.krysha;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(KryshaMod.MODID)
public class KryshaMod {
    public static final String MODID = "krysha";

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<EntityType<GangsterEntity>> HOSTILE = gangster("hostile_gangster");
    public static final RegistryObject<EntityType<GangsterEntity>> NEUTRAL = gangster("neutral_gangster");

    public static final RegistryObject<Item> BAT = ITEMS.register("bat",
            () -> new SwordItem(Tiers.WOOD, 2, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> KNIFE = ITEMS.register("knife",
            () -> new SwordItem(Tiers.STONE, 1, -2.0F, new Item.Properties()));
    public static final RegistryObject<Item> PIPE = ITEMS.register("pipe",
            () -> new SwordItem(Tiers.IRON, 2, -2.6F, new Item.Properties()));
    public static final RegistryObject<Item> HOSTILE_EGG = ITEMS.register("hostile_gangster_spawn_egg",
            () -> new ForgeSpawnEggItem(HOSTILE, 0x202020, 0xCC2222, new Item.Properties()));
    public static final RegistryObject<Item> NEUTRAL_EGG = ITEMS.register("neutral_gangster_spawn_egg",
            () -> new ForgeSpawnEggItem(NEUTRAL, 0x202020, 0x22AA44, new Item.Properties()));

    public static final ForgeConfigSpec CONFIG;
    public static final ForgeConfigSpec.DoubleValue STRUCTURE_CHANCE;
    public static final ForgeConfigSpec.DoubleValue PATROL_CHANCE;
    public static final ForgeConfigSpec.IntValue GRACE_DAYS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        STRUCTURE_CHANCE = builder.comment("Шанс банды у постройки").defineInRange("structureChance", 0.7, 0.0, 1.0);
        PATROL_CHANCE = builder.comment("Шанс патруля в поле раз в 5 минут").defineInRange("patrolChance", 0.2, 0.0, 1.0);
        GRACE_DAYS = builder.comment("Сколько первых дней плохие банды не нападают").defineInRange("graceDays", 2, 0, 100);
        CONFIG = builder.build();
    }

    private static RegistryObject<EntityType<GangsterEntity>> gangster(String name) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(GangsterEntity::new, MobCategory.MISC)
                .sized(0.6F, 1.95F)
                .clientTrackingRange(8)
                .build(name));
    }

    public KryshaMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::creativeTabs);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CONFIG);
        MinecraftForge.EVENT_BUS.register(GangSpawner.class);
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(HOSTILE.get(), GangsterEntity.createAttributes().build());
        event.put(NEUTRAL.get(), GangsterEntity.createAttributes().build());
    }

    private void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(HOSTILE_EGG);
            event.accept(NEUTRAL_EGG);
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(BAT);
            event.accept(KNIFE);
            event.accept(PIPE);
        }
    }
}
