package dev.minephone.client.gui;

import com.google.gson.JsonObject;
import dev.minephone.client.ClientState;
import dev.minephone.client.MinePhoneClient;
import dev.minephone.client.audio.SoundSynth;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Original Flappy-style side-scroller mini-game with its own vector graphics and synth sounds. */
public class FlappyApp extends App {
    private static final int PLAY_X = 10, PLAY_Y = 56, PLAY_W = 230, PLAY_H = 330;
    private static final float GRAVITY = 0.34f;
    private static final float FLAP = -5.4f;

    private float birdY = PLAY_H / 2f;
    private float vel = 0f;
    private final List<Pipe> pipes = new ArrayList<>();
    private float spawnTimer = 0f;
    private int score = 0;
    private boolean started = false;
    private boolean running = false;
    private boolean paused = false;
    private boolean dead = false;
    private long lastFrame = 0L;
    private final Random rand = new Random();
    private float wingPhase = 0f;
    private int scrollX = 0;

    private static final class Pipe {
        float x;
        int gapY;
        int gapH;
        boolean passed;

        Pipe(float x, int gapY, int gapH) {
            this.x = x;
            this.gapY = gapY;
            this.gapH = gapH;
        }
    }

    @Override
    public String title() {
        return "Flappy";
    }

    @Override
    public void attach(PhoneScreen phone) {
        super.attach(phone);
        MinePhoneClient.send("flappy_get", new JsonObject());
        reset();
    }

    private void reset() {
        birdY = PLAY_H / 2f;
        vel = 0f;
        pipes.clear();
        spawnTimer = 0f;
        score = 0;
        started = false;
        running = true;
        paused = false;
        dead = false;
        lastFrame = System.nanoTime();
    }

    private void flap() {
        if (dead) {
            reset();
            return;
        }
        if (!started) started = true;
        if (paused) return;
        vel = FLAP;
        wingPhase = 0f;
        SoundSynth.jump();
    }

    private void die() {
        if (dead) return;
        dead = true;
        running = false;
        SoundSynth.hit();
        JsonObject o = new JsonObject();
        o.addProperty("score", score);
        MinePhoneClient.send("flappy_submit", o);
    }

    @Override
    public void tick() {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        if (!running || paused || dead) return;
        wingPhase += dt * 14f;
        if (!started) {
            birdY = PLAY_H / 2f + (float) Math.sin(now / 300_000_000.0) * 6f;
            return;
        }
        // physics
        vel += GRAVITY * dt * 60f;
        birdY += vel * dt * 60f;
        if (birdY < 12) { birdY = 12; vel = 0.5f; }
        if (birdY > PLAY_H - 12) { birdY = PLAY_H - 12; die(); return; }

        // pipes
        spawnTimer += dt * 60f;
        if (spawnTimer >= 92f) {
            spawnTimer = 0f;
            int gapH = 78;
            int gapY = 36 + rand.nextInt(Math.max(1, PLAY_H - 36 - gapH - 30));
            pipes.add(new Pipe(PLAY_W + 20, gapY, gapH));
        }
        float speed = 2.1f * dt * 60f;
        int birdX = 66;
        for (int i = pipes.size() - 1; i >= 0; i--) {
            Pipe p = pipes.get(i);
            p.x -= speed;
            if (!p.passed && p.x + 26 < birdX) {
                p.passed = true;
                score++;
                SoundSynth.score();
            }
            if (p.x < -30) { pipes.remove(i); continue; }
            // collision: bird rect (birdX-7..birdX+7, birdY-7..birdY+7)
            boolean inX = birdX + 7 > p.x && birdX - 7 < p.x + 26;
            if (inX) {
                boolean inGap = birdY - 7 > p.gapY && birdY + 7 < p.gapY + p.gapH;
                if (!inGap) { die(); return; }
            }
        }
        scrollX += 1;
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, Font tr, long now, double mx, double my, float anim) {
        Ui.topBar(ctx, tr, "Flappy Bird", "Best " + ClientState.flappyBest);

        // Sky backdrop
        for (int y = 0; y < PLAY_H; y++) {
            float t = y / (float) PLAY_H;
            int c = Ui.lerp(0xFF0B2545, 0xFF1B6B8A, t);
            Ui.rect(ctx, PLAY_X, PLAY_Y + y, PLAY_W, 1, c);
        }
        // parallax clouds
        for (int i = 0; i < 5; i++) {
            int cx = (int) ((i * 73 - scrollX * 0.3f) % (PLAY_W + 60)) + PLAY_X - 20;
            int cy = PLAY_Y + 20 + (i * 47) % (PLAY_H - 80);
            Ui.rect(ctx, cx, cy, 26, 6, 0x33FFFFFF);
            Ui.rect(ctx, cx + 6, cy - 4, 14, 6, 0x33FFFFFF);
        }
        // ground
        Ui.rect(ctx, PLAY_X, PLAY_Y + PLAY_H - 14, PLAY_W, 14, 0xFF143D2B);
        Ui.rect(ctx, PLAY_X, PLAY_Y + PLAY_H - 14, PLAY_W, 2, 0xFF2E7D4F);
        for (int i = 0; i < 10; i++) {
            int gx = PLAY_X + ((i * 28 - scrollX) % (PLAY_W + 28));
            Ui.rect(ctx, gx, PLAY_Y + PLAY_H - 8, 14, 2, 0xFF1E5C3D);
        }

        // Pipes
        for (Pipe p : pipes) {
            int px = PLAY_X + (int) p.x;
            int topH = p.gapY;
            int botY = p.gapY + p.gapH;
            Ui.rect(ctx, px, PLAY_Y, 26, topH, 0xFF2E7D32);
            Ui.rect(ctx, px + 4, PLAY_Y, 4, topH, 0xFF66BB6A);
            Ui.rect(ctx, px, PLAY_Y + topH - 8, 26, 8, 0xFF1B5E20);
            Ui.rect(ctx, px, PLAY_Y + botY, 26, PLAY_H - 14 - botY, 0xFF2E7D32);
            Ui.rect(ctx, px + 4, PLAY_Y + botY, 4, PLAY_H - 14 - botY, 0xFF66BB6A);
            Ui.rect(ctx, px, PLAY_Y + botY, 26, 8, 0xFF1B5E20);
        }

        // Bird (original design: round teal bird with yellow beak)
        int bx = PLAY_X + 66;
        int by = PLAY_Y + (int) birdY;
        Ui.rect(ctx, bx - 8, by - 6, 16, 12, 0xFFFFD54F);
        Ui.rect(ctx, bx - 6, by - 8, 12, 16, 0xFFFFD54F);
        Ui.rect(ctx, bx - 8, by - 4, 16, 8, 0xFFFFD54F);
        Ui.rect(ctx, bx - 4, by - 4, 10, 8, 0xFFFFEE58);
        // wing flap
        int wing = (int) (Math.sin(wingPhase) * 3);
        Ui.rect(ctx, bx - 8, by - 2 + wing, 8, 5, 0xFFFBC02D);
        // eye
        Ui.rect(ctx, bx + 2, by - 4, 4, 4, 0xFFFFFFFF);
        Ui.rect(ctx, bx + 4, by - 3, 2, 2, 0xFF111111);
        // beak
        Ui.rect(ctx, bx + 8, by, 5, 4, 0xFFFF7043);

        // score
        Ui.textShadowed(ctx, tr, String.valueOf(score), Ui.W / 2 - tr.width(String.valueOf(score)) / 2, PLAY_Y + 12, 0xFFFFFFFF);
        if (ClientState.flappyGlobalBest > 0) Ui.right(ctx, tr, "Global " + ClientState.flappyGlobalBest, Ui.W - 16, PLAY_Y + 14, 0xBBFFFFFF);

        // Overlays
        if (!started && !dead) {
            overlay(ctx, tr, "TAP TO START", "Tap screen or press SPACE to flap");
        }
        if (paused) {
            overlay(ctx, tr, "PAUSED", "Tap resume to continue");
        }
        if (dead) {
            overlay(ctx, tr, "GAME OVER", "Score: " + score + "   Best: " + ClientState.flappyBest);
        }

        // Buttons below play area
        int byy = PLAY_Y + PLAY_H + 8;
        boolean hRestart = hit(mx, my, 10, byy, 72, 22);
        boolean hPause = hit(mx, my, 88, byy, 72, 22);
        boolean hJump = hit(mx, my, 166, byy, 74, 22);
        Ui.button(ctx, tr, "Restart", 10, byy, 72, 22, Theme.CARD2, Theme.TEXT, hRestart);
        Ui.button(ctx, tr, paused ? "Resume" : "Pause", 88, byy, 72, 22, paused ? Theme.OK : Theme.CARD2, Theme.TEXT, hPause);
        Ui.button(ctx, tr, "JUMP", 166, byy, 74, 22, Theme.ACCENT, Theme.TEXT, hJump);
        Ui.center(ctx, tr, "Tap play area = flap", Ui.W / 2, byy + 30, Theme.MUTED);
    }

    private void overlay(GuiGraphicsExtractor ctx, Font tr, String big, String small) {
        Ui.rect(ctx, PLAY_X, PLAY_Y + PLAY_H / 2 - 26, PLAY_W, 52, 0xCC000000);
        Ui.center(ctx, tr, big, Ui.W / 2, PLAY_Y + PLAY_H / 2 - 16, Theme.TEXT);
        Ui.center(ctx, tr, small, Ui.W / 2, PLAY_Y + PLAY_H / 2 + 2, Theme.MUTED);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int byy = PLAY_Y + PLAY_H + 8;
        if (hit(mx, my, 10, byy, 72, 22)) { SoundSynth.click(); reset(); return true; }
        if (hit(mx, my, 88, byy, 72, 22)) { SoundSynth.click(); if (!dead) paused = !paused; return true; }
        if (hit(mx, my, 166, byy, 74, 22)) { flap(); return true; }
        if (hit(mx, my, PLAY_X, PLAY_Y, PLAY_W, PLAY_H)) {
            if (dead) reset();
            else flap();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 32 || keyCode == 265) { // SPACE or UP
            if (!dead) flap();
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(char chr) {
        if (chr == ' ') { if (!dead) flap(); return true; }
        return false;
    }
}
