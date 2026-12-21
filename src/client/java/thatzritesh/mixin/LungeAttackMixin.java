package thatzritesh.mixin;

import thatzritesh.feature.Coordinator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(MinecraftClient.class)
public class LungeAttackMixin {
    // While the spear is engaged (using item), vanilla's input handling throws away every left click before doAttack
    // is ever called. Run first: if a click is waiting and the mod is the one holding the spear engaged, let go so the
    // click survives and lunges.
    @Inject(method = "handleInputEvents", at = @At("HEAD"))
    private void bms$beforeInput(CallbackInfo ci) {
        thatzritesh.feature.SpearCombo.beforeInput((MinecraftClient)(Object) this);
    }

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
