package dev.minephone.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.minephone.client.audio.SoundSynth;
import dev.minephone.client.camera.LiveCamera;
import dev.minephone.networking.Net;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.Base64;

public class MinePhoneClient implements ClientModInitializer {
    public static KeyMapping openKey;
    public static final MinePhoneHud HUD = new MinePhoneHud();

    @Override
    public void onInitializeClient() {
        openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.minephone.open", GLFW.GLFW_KEY_P, KeyMapping.Category.MULTIPLAYER));
        LiveCamera.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openKey.consumeClick() && client.player != null && client.gui.screen() == null) {
                ClientState.openRequested = true;
                send("hello", new JsonObject());
            }
            if (client.player != null && (ClientState.playerName == null || ClientState.playerName.equals("Player"))) {
                ClientState.playerName = client.player.getGameProfile().getName();
            }
            if (ClientState.openShopProfession != null && client.gui.screen() == null) {
                String prof = ClientState.openShopProfession;
                String disp = ClientState.pendingOpenShopDisplay;
                ClientState.openShopProfession = null;
                ClientState.pendingOpenShopDisplay = null;
                client.gui.setScreen(new dev.minephone.client.gui.ShopScreen(prof, disp == null ? "Shop" : disp));
            }
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.SUBTITLES, Identifier.fromNamespaceAndPath("minephone", "hud"),
                (graphics, deltaTracker) -> HUD.render(graphics));
        ClientPlayNetworking.registerGlobalReceiver(Net.S2C.TYPE, (payload, context) -> {
            handlePacket(context.client(), payload.action(), payload.json());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientState.photoCache.clear();
            ClientState.clipCache.clear();
            ClientState.blobIncoming.clear();
            ClientState.openRequested = false;
        });
    }

    public static void send(String action, JsonObject data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null || !ClientPlayNetworking.canSend(Net.C2S.TYPE)) return;
        ClientPlayNetworking.send(new Net.C2S(action, data == null ? "{}" : data.toString()));
    }

    private static void handlePacket(Minecraft client, String action, String json) {
        long now = System.currentTimeMillis();
        JsonObject d = Net.parse(json);
        switch (action) {
            case "sync" -> {
                if (d.has("sim")) ClientState.sim = d.getAsJsonObject("sim");
                if (d.has("bank")) ClientState.bank = d.getAsJsonObject("bank");
                if (d.has("notifs")) ClientState.notifs = d.getAsJsonArray("notifs");
                if (d.has("unread")) ClientState.unread = d.get("unread").getAsInt();
                if (d.has("emeraldRate")) ClientState.emeraldRate = d.get("emeraldRate").getAsLong();
                if (ClientState.openRequested && client.gui.screen() == null) {
                    ClientState.openRequested = false;
                    client.gui.setScreen(new dev.minephone.client.gui.PhoneScreen());
                }
            }
            case "open" -> {
                if (d.has("name")) ClientState.playerName = d.get("name").getAsString();
                ClientState.openRequested = false;
                if (client.gui.screen() == null) client.gui.setScreen(new dev.minephone.client.gui.PhoneScreen());
            }
            case "toast" -> ClientState.pushToast(d.has("msg") ? d.get("msg").getAsString() : "", now);
            case "sim" -> { if (d.has("sim")) ClientState.sim = d.getAsJsonObject("sim"); }
            case "gallery" -> ClientState.gallery = d.has("photos") ? d.getAsJsonArray("photos") : new JsonArray();
            case "market" -> ClientState.market = d;
            case "shop" -> {
                ClientState.shop = d;
            }
            case "open_shop" -> {
                ClientState.openShopProfession = d.has("profession") ? d.get("profession").getAsString() : "MINER";
                ClientState.pendingOpenShopDisplay = d.has("display") ? d.get("display").getAsString() : "Shop";
            }
            case "contacts" -> ClientState.contacts = d.has("contacts") ? d.getAsJsonArray("contacts") : new JsonArray();
            case "msg_list" -> ClientState.msgList = d;
            case "players_online" -> ClientState.onlinePlayers = d.has("players") ? d.getAsJsonArray("players") : new JsonArray();
            case "minegram_feed" -> ClientState.mgFeed = d;
            case "minegram_profile" -> ClientState.mgProfile = d;
            case "minetube_feed" -> ClientState.mtFeed = d;
            case "minetube_detail" -> ClientState.mtDetail = d;
            case "flappy_best" -> {
                ClientState.flappyBest = d.has("best") ? d.get("best").getAsInt() : 0;
                ClientState.flappyGlobalBest = d.has("globalBest") ? d.get("globalBest").getAsInt() : 0;
            }
            case "notifs" -> {
                ClientState.notifs = d.has("notifs") ? d.getAsJsonArray("notifs") : new JsonArray();
                ClientState.unread = d.has("unread") ? d.get("unread").getAsInt() : 0;
            }
            case "call_incoming" -> {
                ClientState.incomingCall = d;
                ClientState.hasCall = true;
                SoundSynth.incoming();
            }
            case "call_state" -> {
                String st = d.has("state") ? d.get("state").getAsString() : "NONE";
                ClientState.callState = d;
                if (st.equals("NONE") || st.equals("ENDED") || st.equals("REJECTED")) {
                    ClientState.hasCall = false;
                    if (st.equals("ENDED") || st.equals("REJECTED")) ClientState.incomingCall = null;
                } else {
                    ClientState.hasCall = true;
                    if (st.equals("ACTIVE")) {
                        ClientState.incomingCall = null;
                        SoundSynth.ring();
                    }
                }
            }
            case "photo_data_begin" -> ClientState.blobIncoming.put("photo:" + d.get("id").getAsString(), new StringBuilder());
            case "photo_data_chunk" -> {
                StringBuilder sb = ClientState.blobIncoming.get("photo:" + d.get("id").getAsString());
                if (sb != null) sb.append(d.get("data").getAsString());
            }
            case "photo_data_end" -> {
                String id = d.get("id").getAsString();
                StringBuilder sb = ClientState.blobIncoming.remove("photo:" + id);
                if (sb != null) {
                    try {
                        byte[] bytes = Base64.getDecoder().decode(sb.toString());
                        ClientState.photoCache.put(id, bytes);
                        ClientState.lastPhotoId = id;
                        ClientState.lastPhotoVersion++;
                    } catch (Exception ignored) {
                    }
                }
            }
            default -> {
            }
        }
    }
}
