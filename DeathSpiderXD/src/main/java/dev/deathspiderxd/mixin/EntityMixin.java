package dev.deathspiderxd.mixin;

import dev.deathspiderxd.Module;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void cyan(CallbackInfoReturnable<Integer> cir) {
        if (((Entity) (Object) this).level().isClientSide()
                && (Module.PLAYER_ESP.active() || Module.ENTITY_ESP.active()))
            cir.setReturnValue(0x00FFFF);
    }
}
