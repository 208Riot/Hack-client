package dev.deathspiderxd.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.deathspiderxd.Module;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void zoom(Camera camera, float delta, boolean useSetting, CallbackInfoReturnable<Float> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (useSetting && mc.screen == null && Module.ZOOM.active()
                && InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_C))
            cir.setReturnValue(cir.getReturnValueF() / (1 + Module.ZOOM.level));
    }
}
