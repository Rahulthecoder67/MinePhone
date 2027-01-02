package dev.minephone.mixin;

import dev.minephone.client.camera.LiveCamera;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies the phone camera zoom to the player's field of view while the camera app is open. */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    @Inject(method = "getFieldOfViewModifier(ZF)F", at = @At("RETURN"), cancellable = true)
    private void minephone$zoomFov(boolean firstPerson, float partialTicks, CallbackInfoReturnable<Float> cir) {
        float mod = LiveCamera.fovModifier();
        if (mod != 1.0f) {
            cir.setReturnValue(cir.getReturnValueF() * mod);
        }
    }
}
