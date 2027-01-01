package dev.minephone.items;

import dev.minephone.MinePhoneMod;
import dev.minephone.villagers.EconomyVillagerEntity;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

public final class ItemRegistry {
    public static Item PHONE;
    public static Item EGG_MINER;
    public static Item EGG_BUILDER;
    public static Item EGG_FARMER;
    public static Item EGG_BLACKSMITH;

    private ItemRegistry() {
    }

    private static ResourceKey<Item> key(String name) {
        return ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("minephone", name));
    }

    public static void register() {
        ResourceKey<Item> phoneKey = key("phone");
        PHONE = Registry.register(BuiltInRegistries.ITEM, phoneKey,
                new PhoneItem(new Item.Properties().setId(phoneKey).stacksTo(1)));
        EGG_MINER = registerEgg("egg_miner", MinePhoneMod.ENTITY_MINER);
        EGG_BUILDER = registerEgg("egg_builder", MinePhoneMod.ENTITY_BUILDER);
        EGG_FARMER = registerEgg("egg_farmer", MinePhoneMod.ENTITY_FARMER);
        EGG_BLACKSMITH = registerEgg("egg_blacksmith", MinePhoneMod.ENTITY_BLACKSMITH);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> {
            entries.accept(EGG_MINER);
            entries.accept(EGG_BUILDER);
            entries.accept(EGG_FARMER);
            entries.accept(EGG_BLACKSMITH);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(PHONE));
    }

    private static Item registerEgg(String name, EntityType<EconomyVillagerEntity> type) {
        ResourceKey<Item> k = key(name);
        return Registry.register(BuiltInRegistries.ITEM, k,
                new SpawnEggItem(new Item.Properties().setId(k).spawnEgg(type)));
    }
}
