package dev.minephone.villagers;

import dev.minephone.MinePhoneMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.villager.Villager;

public final class VillagerRegistration {
    private VillagerRegistration() {
    }

    private static EntityType<EconomyVillagerEntity> make(String name) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("minephone", name));
        EntityType<EconomyVillagerEntity> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.<EconomyVillagerEntity>of(EconomyVillagerEntity::new, MobCategory.CREATURE)
                        .sized(0.6f, 1.95f).clientTrackingRange(10).build(key));
        FabricDefaultAttributeRegistry.register(type, Villager.createAttributes());
        return type;
    }

    public static void register() {
        MinePhoneMod.ENTITY_MINER = make("drx_miner");
        MinePhoneMod.ENTITY_BUILDER = make("drx_builder");
        MinePhoneMod.ENTITY_FARMER = make("drx_farmer");
        MinePhoneMod.ENTITY_BLACKSMITH = make("drx_blacksmith");
    }
}
