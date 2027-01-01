package dev.minephone.client;

import dev.minephone.banking.BankManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;



public class MinePhoneHud {
    public void render(GuiGraphicsExtractor ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.hud.isHidden()) return;
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        Font tr = mc.font;

        // DRX BANK balance bottom-right
        String bal = "$ " + BankManager.format(ClientState.balance());
        String label = "DRX BANK";
        int pad = 6;
        int w = Math.max(tr.width(label), tr.width(bal)) + pad * 2;
        int h = 22;
        int x = sw - w - 6;
        int y = sh - h - 6;
        if (ClientState.hasAccount()) {
            ctx.fill(x, y, x + w, y + h, 0xB0000000);
            ctx.outline(x, y, w, h, 0xFF1E88E5);
            ctx.text(tr, label, x + pad, y + 2, 0xFF42A5F5, false);
            ctx.text(tr, bal, x + pad, y + 11, 0xFFFFFFFF, false);
        }

        // Toast
        long now = System.currentTimeMillis();
        if (now < ClientState.toastUntil && !ClientState.toastText.isEmpty()) {
            int tw = tr.width(ClientState.toastText) + 12;
            int tx = (sw - tw) / 2;
            int ty = 10;
            ctx.fill(tx, ty, tx + tw, ty + 16, 0xD0000000);
            ctx.outline(tx, ty, tw, 16, 0xFF4CAF50);
            ctx.text(tr, ClientState.toastText, tx + 6, ty + 4, 0xFFFFFFFF, false);
        }

        // Incoming call / active call banner
        if (ClientState.incomingCall != null) {
            String from = ClientState.incomingCall.has("from") ? ClientState.incomingCall.get("from").getAsString() : "?";
            String t = "Incoming call: " + from + "  (open Phone to answer)";
            int tw = tr.width(t) + 12;
            int tx = (sw - tw) / 2;
            ctx.fill(tx, 30, tx + tw, 44, 0xD0000000);
            ctx.outline(tx, 30, tw, 14, 0xFF00BCD4);
            ctx.text(tr, t, tx + 6, 33, 0xFFFFFFFF, false);
        }
        if (ClientState.hasCall && ClientState.callState.has("state") && "ACTIVE".equals(ClientState.callState.get("state").getAsString())) {
            String t = "Call active • room " + (ClientState.callState.has("room") ? ClientState.callState.get("room").getAsString() : "");
            int tw = tr.width(t) + 12;
            int tx = (sw - tw) / 2;
            ctx.fill(tx, 30, tx + tw, 44, 0xD0000000);
            ctx.outline(tx, 30, tw, 14, 0xFF4CAF50);
            ctx.text(tr, t, tx + 6, 33, 0xFFFFFFFF, false);
        }

        // Unread notification dot top-right
        if (ClientState.unread > 0) {
            String t = "MinePhone (" + ClientState.unread + ")";
            int tw = tr.width(t);
            ctx.fill(sw - tw - 12, 6, sw - 4, 20, 0xB0000000);
            ctx.text(tr, t, sw - tw - 8, 9, 0xFF4CAF50, false);
        }
    }
}
