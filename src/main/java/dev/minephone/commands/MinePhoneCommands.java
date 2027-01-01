package dev.minephone.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.minephone.MinePhoneMod;
import dev.minephone.banking.BankManager;
import dev.minephone.config.ModConfig;
import dev.minephone.networking.Net;
import dev.minephone.sim.SimManager;
import dev.minephone.storage.DataStore;
import dev.minephone.villagers.EconomyVillagerEntity;
import dev.minephone.villagers.VillagerShops;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;

import java.util.UUID;

public final class MinePhoneCommands {
    private MinePhoneCommands() {
    }

    private static void msg(CommandSourceStack src, String s) {
        src.sendSuccess(() -> Component.literal(s), false);
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rha")
                .executes(ctx -> { msg(ctx.getSource(), "DRX Admin: /rha balance|pay|give|set|shop|reload"); return 1; })
                .then(Commands.literal("balance")
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            msg(ctx.getSource(), "Balance: $" + BankManager.format(BankManager.balance(p.getUUID())));
                            return 1;
                        })
                        .then(Commands.argument("player", StringArgumentType.word())
                                .executes(ctx -> {
                                    String name = StringArgumentType.getString(ctx, "player");
                                    var acc = BankManager.getByName(name);
                                    if (acc == null) { msg(ctx.getSource(), name + " has no bank account"); return 0; }
                                    msg(ctx.getSource(), name + " balance: $" + BankManager.format(acc.get("balance").getAsLong()));
                                    return 1;
                                })))
                .then(Commands.literal("pay")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .then(Commands.argument("amount", LongArgumentType.longArg(1, 1_000_000_000L))
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            String to = StringArgumentType.getString(ctx, "player");
                                            long amt = LongArgumentType.getLong(ctx, "amount");
                                            String err = BankManager.transfer(p.getUUID(), p.getGameProfile().getName(), to, amt);
                                            msg(ctx.getSource(), err == null ? "Paid $" + BankManager.format(amt) + " to " + to : err);
                                            sync(p);
                                            return 1;
                                        }))))
                .then(Commands.literal("give")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .then(Commands.argument("amount", LongArgumentType.longArg(1, 1_000_000_000L))
                                        .executes(ctx -> {
                                            String name = StringArgumentType.getString(ctx, "player");
                                            long amt = LongArgumentType.getLong(ctx, "amount");
                                            var acc = BankManager.getByName(name);
                                            if (acc == null) { msg(ctx.getSource(), "Account not found"); return 0; }
                                            UUID u = UUID.fromString(acc.get("uuid").getAsString());
                                            BankManager.credit(u, amt, "ADMIN_GIVE", "Admin grant", "Admin");
                                            msg(ctx.getSource(), "Gave $" + BankManager.format(amt) + " to " + name);
                                            notify(u, "Admin gave you $" + BankManager.format(amt));
                                            return 1;
                                        }))))
                .then(Commands.literal("set")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .then(Commands.argument("amount", LongArgumentType.longArg(0, 1_000_000_000_000L))
                                        .executes(ctx -> {
                                            String name = StringArgumentType.getString(ctx, "player");
                                            long amt = LongArgumentType.getLong(ctx, "amount");
                                            var acc = BankManager.getByName(name);
                                            if (acc == null) { msg(ctx.getSource(), "Account not found"); return 0; }
                                            UUID u = UUID.fromString(acc.get("uuid").getAsString());
                                            BankManager.adminSet(u, amt);
                                            msg(ctx.getSource(), "Set " + name + "'s balance to $" + BankManager.format(amt));
                                            return 1;
                                        }))))
                .then(Commands.literal("shop")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("profession", StringArgumentType.word())
                                .executes(ctx -> {
                                    String profName = StringArgumentType.getString(ctx, "profession").toUpperCase();
                                    VillagerShops.Profession prof;
                                    try { prof = VillagerShops.Profession.valueOf(profName); } catch (Exception e) {
                                        msg(ctx.getSource(), "Professions: MINER, BUILDER, FARMER, BLACKSMITH");
                                        return 0;
                                    }
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    ServerLevel level = (ServerLevel) p.level();
                                    BlockPos pos = p.blockPosition().offset(2, 0, 0);
                                    EntityType<EconomyVillagerEntity> type = switch (prof) {
                                        case MINER -> MinePhoneMod.ENTITY_MINER;
                                        case BUILDER -> MinePhoneMod.ENTITY_BUILDER;
                                        case FARMER -> MinePhoneMod.ENTITY_FARMER;
                                        case BLACKSMITH -> MinePhoneMod.ENTITY_BLACKSMITH;
                                    };
                                    EconomyVillagerEntity v = type.spawn(level, pos, EntitySpawnReason.COMMAND);
                                    if (v != null) {
                                        v.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
                                        v.setEconomyProfession(prof);
                                        v.setPersistenceRequired();
                                        msg(ctx.getSource(), "Spawned DRX " + prof.display + " villager");
                                    }
                                    return 1;
                                })))
                .then(Commands.literal("reload")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(ctx -> {
                            ModConfig.load(FabricLoader.getInstance().getConfigDir());
                            msg(ctx.getSource(), "MinePhone config reloaded");
                            return 1;
                        })));

        dispatcher.register(Commands.literal("sim")
                .executes(ctx -> { msg(ctx.getSource(), "/sim info [player] | /sim block <player> | /sim activate <player>"); return 1; })
                .then(Commands.literal("info")
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            var sim = SimManager.getOrRegister(p.getUUID(), p.getGameProfile().getName());
                            msg(ctx.getSource(), "SIM " + sim.get("simId").getAsString() + " | Player: " + sim.get("name").getAsString() + " | Status: " + sim.get("status").getAsString());
                            return 1;
                        })
                        .then(Commands.argument("player", StringArgumentType.word())
                                .executes(ctx -> {
                                    String name = StringArgumentType.getString(ctx, "player");
                                    var sim = SimManager.findByName(name);
                                    if (sim == null) { msg(ctx.getSource(), "No SIM for " + name); return 0; }
                                    msg(ctx.getSource(), "SIM " + sim.get("simId").getAsString() + " | Name: " + sim.get("name").getAsString() + " | Status: " + sim.get("status").getAsString() + " | Activated: " + sim.get("activatedAt").getAsLong());
                                    return 1;
                                })))
                .then(Commands.literal("block")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .executes(ctx -> {
                                    String name = StringArgumentType.getString(ctx, "player");
                                    var sim = SimManager.findByName(name);
                                    if (sim == null) { msg(ctx.getSource(), "No SIM for " + name); return 0; }
                                    SimManager.setStatus(UUID.fromString(sim.get("uuid").getAsString()), SimManager.BLOCKED);
                                    msg(ctx.getSource(), "Blocked SIM of " + name);
                                    return 1;
                                })))
                .then(Commands.literal("activate")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .executes(ctx -> {
                                    String name = StringArgumentType.getString(ctx, "player");
                                    var sim = SimManager.findByName(name);
                                    if (sim == null) { msg(ctx.getSource(), "No SIM for " + name); return 0; }
                                    SimManager.setStatus(UUID.fromString(sim.get("uuid").getAsString()), SimManager.ACTIVE);
                                    msg(ctx.getSource(), "Activated SIM of " + name);
                                    return 1;
                                }))));
    }

    private static void sync(ServerPlayer p) {
        try {
            var o = new com.google.gson.JsonObject();
            o.add("bank", BankManager.toClient(p.getUUID()));
            Net.sendToPlayer(p, "sync", o);
        } catch (Exception ignored) {
        }
    }

    private static void notify(UUID u, String text) {
        var o = new com.google.gson.JsonObject();
        o.addProperty("msg", text);
        try {
            var p = MinePhoneMod.server.getPlayerList().getPlayer(u);
            if (p != null) Net.sendToPlayer(p, "toast", o);
        } catch (Exception ignored) {
        }
    }
}
