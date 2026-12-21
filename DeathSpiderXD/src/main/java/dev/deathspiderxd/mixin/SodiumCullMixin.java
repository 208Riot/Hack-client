package dev.deathspiderxd.mixin;

import dev.deathspiderxd.Module;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sodium 0.8.15's chunk mesher uses this culler; selected blocks must show all faces. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext", remap = false)
public class SodiumCullMixin {
    @Inject(method = "isFaceCulled", at = @At("HEAD"), cancellable = true, require = 0)
    private void xray(Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (Module.XRAY.active()) cir.setReturnValue(false);
    }
}
