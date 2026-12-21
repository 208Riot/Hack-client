package dev.deathspiderxd.mixin;

import dev.deathspiderxd.Module;
import net.minecraft.client.renderer.chunk.VisGraph;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops solid underground chunk sections from being culled while X-Ray is on. */
@Mixin(VisGraph.class)
public class VisGraphMixin {
    @Inject(method = "setOpaque", at = @At("HEAD"), cancellable = true)
    private void xray(BlockPos pos, CallbackInfo ci) {
        if (Module.XRAY.active()) ci.cancel();
    }
}
