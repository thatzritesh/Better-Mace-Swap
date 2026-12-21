package thatzritesh.mixin;

import thatzritesh.feature.Coordinator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(ClientPlayerInteractionManager.class)
public class AttackMixin {
    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
    private void onAttack(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (player instanceof ClientPlayerEntity clientPlayer) {
            // Spear Reach Swap (when ON) routes every hit through spear -> mace, so cancel the original
            if (Coordinator.interceptHit(clientPlayer, target)) {
                ci.cancel();
                return;
            }
            Coordinator.onHit(clientPlayer, target);
            if (thatzritesh.feature.StunSlam.consumeCancel()) {
                ci.cancel();
            }
        }
    }
}
