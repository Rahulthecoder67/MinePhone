package dev.minephone.villagers;

import com.google.gson.JsonObject;
import dev.minephone.networking.Net;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class EconomyVillagerEntity extends Villager {
    private VillagerShops.Profession profession = VillagerShops.Profession.MINER;

    public EconomyVillagerEntity(EntityType<? extends Villager> type, Level level) {
        super(type, level);
    }

    public VillagerShops.Profession getEconomyProfession() {
        return profession;
    }

    public void setEconomyProfession(VillagerShops.Profession p) {
        this.profession = p;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.level().isClientSide() && player instanceof ServerPlayer sp) {
            JsonObject o = new JsonObject();
            o.addProperty("profession", profession.name());
            o.addProperty("display", profession.display);
            o.addProperty("villager", this.getStringUUID());
            Net.sendToPlayer(sp, "open_shop", o);
            this.playSound(SoundEvents.VILLAGER_YES, 1.0f, 1.0f);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("DrxProfession", profession.name());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        String name = input.getStringOr("DrxProfession", "MINER");
        try {
            profession = VillagerShops.Profession.valueOf(name);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }
}
