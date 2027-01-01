package dev.minephone;

import com.google.gson.JsonObject;
import dev.minephone.commands.MinePhoneCommands;
import dev.minephone.config.ModConfig;
import dev.minephone.calls.CallManager;
import dev.minephone.items.ItemRegistry;
import dev.minephone.networking.Net;
import dev.minephone.networking.PhoneServerHandler;
import dev.minephone.sim.SimManager;
import dev.minephone.storage.DataStore;
import dev.minephone.villagers.EconomyVillagerEntity;
import dev.minephone.villagers.VillagerRegistration;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

public class MinePhoneMod implements ModInitializer {
    public static final String MOD_ID = "minephone";
    public static MinecraftServer server;
    public static EntityType<EconomyVillagerEntity> ENTITY_MINER;
    public static EntityType<EconomyVillagerEntity> ENTITY_BUILDER;
    public static EntityType<EconomyVillagerEntity> ENTITY_FARMER;
    public static EntityType<EconomyVillagerEntity> ENTITY_BLACKSMITH;

    private static int tickCounter = 0;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(s -> {
            server = s;
            DataStore.load(s.getWorldPath(LevelResource.ROOT).resolve("minephone"));
            ModConfig.load(FabricLoader.getInstance().getConfigDir());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            DataStore.save();
            server = null;
        });
        VillagerRegistration.register();
        ItemRegistry.register();
        Net.registerPayloads();
        PhoneServerHandler.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> MinePhoneCommands.register(dispatcher));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> {
            ServerPlayer p = handler.getPlayer();
            s.execute(() -> {
                if (ModConfig.INSTANCE.autoRegisterSimOnJoin) {
                    SimManager.ensureForServerPlayer(p);
                }
                pushBootstrap(p);
                giveStarterPhone(p);
            });
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, s) -> {
            PhoneServerHandler.cleanupUuids(handler.getPlayer().getUUID());
        });

        ServerTickEvents.END_SERVER_TICK.register(s -> {
            tickCounter++;
            if (tickCounter % 20 == 0) {
                CallManager.cleanupStale();
            }
            if (tickCounter % 100 == 0) {
                DataStore.saveIfDirty(System.currentTimeMillis());
            }
            if (tickCounter % 200 == 0) {
                for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                    pushBalance(p);
                }
            }
        });
    }

    /** Opens the phone UI for a player (server side). */
    public static void openPhone(ServerPlayer sp) {
        if (ModConfig.INSTANCE.autoRegisterSimOnJoin) {
            SimManager.ensureForServerPlayer(sp);
        }
        JsonObject o = new JsonObject();
        o.addProperty("name", sp.getGameProfile().getName());
        Net.sendToPlayer(sp, "open", o);
    }

    public static void pushBootstrap(ServerPlayer p) {
        JsonObject o = new JsonObject();
        JsonObject sim = SimManager.get(p.getUUID());
        o.add("sim", SimManager.toClient(sim));
        o.add("bank", dev.minephone.banking.BankManager.toClient(p.getUUID()));
        o.add("notifs", dev.minephone.social.NotifyManager.list(p.getUUID()));
        o.addProperty("unread", dev.minephone.social.NotifyManager.unread(p.getUUID()));
        o.addProperty("emeraldRate", PhoneServerHandler.EMERALD_RATE);
        Net.sendToPlayer(p, "sync", o);
    }

    private static void pushBalance(ServerPlayer p) {
        JsonObject o = new JsonObject();
        o.add("bank", dev.minephone.banking.BankManager.toClient(p.getUUID()));
        Net.sendToPlayer(p, "sync", o);
    }

    private static void giveStarterPhone(ServerPlayer p) {
        boolean has = false;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() == ItemRegistry.PHONE) {
                has = true;
                break;
            }
        }
        if (!has) {
            inv.add(new ItemStack(ItemRegistry.PHONE));
            p.sendSystemMessage(Component.literal("[MinePhone] Welcome! You received a MinePhone. Use it in your inventory to open it."));
        }
    }
}
