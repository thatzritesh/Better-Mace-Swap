package thatzritesh.mixin;

import thatzritesh.feature.Coordinator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(MinecraftClient.class)
public class LungeAttackMixin {
    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void onDoAttack(CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient client = (MinecraftClient)(Object) this;
        if (client.player != null) {
            // Spear Reach Swap takes over the click, so cancel the original (it would be a miss
            // and reset the attack cooldown right before the mace hit).
            if (Coordinator.onAttack(client.player)) {
                cir.setReturnValue(false);
            }
        }
    }
}
