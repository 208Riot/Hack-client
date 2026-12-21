package dev.deathspiderxd.mixin;

import dev.deathspiderxd.Module;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sodium has its own face culling. Selected blocks must show all faces. Both known package paths are listed. */
@Pseudo
@Mixin(targets = {
        "net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext",
        "net.caffeinemc.mods.sodium.client.render.frapi.render.AbstractBlockRenderContext"
}, remap = false)
public class SodiumCullMixin {
    @Inject(method = "isFaceCulled", at = @At("HEAD"), cancellable = true, require = 0)
    private void xray(Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (Module.XRAY.active()) cir.setReturnValue(false);
    }
}
