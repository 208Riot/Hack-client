package dev.deathspiderxd.mixin;

import dev.deathspiderxd.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void esp(Entity e, CallbackInfoReturnable<Boolean> cir) {
        boolean player = e instanceof Player;
        if ((player && Module.PLAYER_ESP.active())
                || (!player && e instanceof LivingEntity && Module.ENTITY_ESP.active()))
            cir.setReturnValue(true);
    }
}
