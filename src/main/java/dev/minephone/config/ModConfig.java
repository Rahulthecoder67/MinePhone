package dev.minephone.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static ModConfig INSTANCE = new ModConfig();

    public boolean requirePhoneItemInInventory = true;
    public boolean autoRegisterSimOnJoin = true;
    public long startingBalance = 0L;
    public int maxPhotoBytes = 600_000;
    public int maxPhotoSide = 480;
    public int maxClipFrames = 8;
    public int maxClipFrameBytes = 400_000;
    public int maxTextLength = 200;
    public int maxMarketListingPrice = 1_000_000;
    public int maxMarketQuantity = 64 * 16;
    public double marketTaxPercent = 0.0;
    public double villagerPriceMultiplier = 1.0;
    public double villagerDemandSensitivity = 0.15;
    public int flappyRewardPerPoint = 0;
    public boolean allowOfflineModeServers = true;

    public static void load(Path configDir) {
        try {
            Files.createDirectories(configDir);
            Path file = configDir.resolve("minephone.json");
            ModConfig cfg = new ModConfig();
            if (Files.exists(file)) {
                JsonObject o = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                if (o.has("requirePhoneItemInInventory")) cfg.requirePhoneItemInInventory = o.get("requirePhoneItemInInventory").getAsBoolean();
                if (o.has("autoRegisterSimOnJoin")) cfg.autoRegisterSimOnJoin = o.get("autoRegisterSimOnJoin").getAsBoolean();
                if (o.has("startingBalance")) cfg.startingBalance = o.get("startingBalance").getAsLong();
                if (o.has("maxPhotoBytes")) cfg.maxPhotoBytes = o.get("maxPhotoBytes").getAsInt();
                if (o.has("maxPhotoSide")) cfg.maxPhotoSide = o.get("maxPhotoSide").getAsInt();
                if (o.has("maxClipFrames")) cfg.maxClipFrames = o.get("maxClipFrames").getAsInt();
                if (o.has("maxClipFrameBytes")) cfg.maxClipFrameBytes = o.get("maxClipFrameBytes").getAsInt();
                if (o.has("maxTextLength")) cfg.maxTextLength = o.get("maxTextLength").getAsInt();
                if (o.has("maxMarketListingPrice")) cfg.maxMarketListingPrice = o.get("maxMarketListingPrice").getAsInt();
                if (o.has("maxMarketQuantity")) cfg.maxMarketQuantity = o.get("maxMarketQuantity").getAsInt();
                if (o.has("marketTaxPercent")) cfg.marketTaxPercent = o.get("marketTaxPercent").getAsDouble();
                if (o.has("villagerPriceMultiplier")) cfg.villagerPriceMultiplier = o.get("villagerPriceMultiplier").getAsDouble();
                if (o.has("villagerDemandSensitivity")) cfg.villagerDemandSensitivity = o.get("villagerDemandSensitivity").getAsDouble();
                if (o.has("flappyRewardPerPoint")) cfg.flappyRewardPerPoint = o.get("flappyRewardPerPoint").getAsInt();
                if (o.has("allowOfflineModeServers")) cfg.allowOfflineModeServers = o.get("allowOfflineModeServers").getAsBoolean();
            }
            INSTANCE = cfg;
            save(file);
        } catch (Exception e) {
            INSTANCE = new ModConfig();
        }
    }

    private static void save(Path file) {
        try {
            Files.writeString(file, GSON.toJson(INSTANCE), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }
}
