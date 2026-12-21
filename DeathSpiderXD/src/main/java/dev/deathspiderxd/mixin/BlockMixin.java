package dev.deathspiderxd.mixin;

import dev.deathspiderxd.Client;
import dev.deathspiderxd.Module;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public class BlockMixin {
    @Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
    private static void xray(BlockState state, BlockState neighbor, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (Module.XRAY.active())
            cir.setReturnValue(Client.XRAY_BLOCKS.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()));
    }
}
