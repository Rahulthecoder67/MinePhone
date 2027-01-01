package dev.minephone.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Original UI sound palette reusing vanilla sound events at custom pitches (no copyrighted audio). */
public final class SoundSynth {
    private SoundSynth() {
    }

    private static void play(SoundEvent event, float pitch, float volume) {
        try {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
        } catch (Throwable ignored) {
        }
    }

    public static void click() { play(SoundEvents.UI_BUTTON_CLICK.value(), 1.8f, 0.6f); }
    public static void open() { play(SoundEvents.AMETHYST_BLOCK_CHIME.value(), 1.4f, 0.5f); }
    public static void back() { play(SoundEvents.UI_BUTTON_CLICK.value(), 1.0f, 0.5f); }
    public static void success() { play(SoundEvents.EXPERIENCE_ORB_PICKUP.value(), 1.2f, 0.7f); }
    public static void error() { play(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f, 0.7f); }
    public static void shutter() { play(SoundEvents.UI_BUTTON_CLICK.value(), 2.0f, 0.9f); }
    public static void jump() { play(SoundEvents.NOTE_BLOCK_HAT.value(), 2.0f, 0.5f); }
    public static void score() { play(SoundEvents.EXPERIENCE_ORB_PICKUP.value(), 1.6f, 0.5f); }
    public static void hit() { play(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f, 0.9f); }
    public static void ring() { play(SoundEvents.NOTE_BLOCK_BELL.value(), 1.5f, 0.8f); }
    public static void incoming() { play(SoundEvents.NOTE_BLOCK_BELL.value(), 1.0f, 0.8f); }
}
