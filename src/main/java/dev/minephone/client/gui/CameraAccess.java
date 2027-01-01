package dev.minephone.client.gui;

/** Static bridge so camera captures can target Gallery, MineGram, avatar or a chat contact. */
public final class CameraAccess {
    public static String pendingTarget = "gallery";
    public static String pendingCaption = "";
    public static String pendingMessageTo = null;

    private CameraAccess() {
    }

    public static void reset() {
        pendingTarget = "gallery";
        pendingCaption = "";
        pendingMessageTo = null;
    }
}
