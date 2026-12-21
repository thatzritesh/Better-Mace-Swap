package thatzritesh.mixin;

import thatzritesh.feature.Coordinator;
import thatzritesh.feature.SpearCombo;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class LungeAttackMixin {
    // While the spear is engaged (using item), vanilla's input handling throws away every left click before
    // startAttack is ever called. Run first: if a click is waiting and the mod is the one holding the spear
    // engaged, let go so the click survives and lunges.
    @Inject(method = "handleKeybinds", at = @At("HEAD"), require = 0)
    private void bms$beforeInput(CallbackInfo ci) {
        SpearCombo.beforeInput((Minecraft) (Object) this);
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true, require = 0)
    private void onStartAttack(CallbackInfoReturnable<Boolean> cir) {
        Minecraft client = (Minecraft) (Object) this;
        if (client.player != null) {
            // Spear Reach Swap takes over the click, so cancel the original (it would be a miss
            // and reset the attack cooldown right before the mace hit).
            if (Coordinator.onAttack(client.player)) {
                cir.setReturnValue(false);
            }
        }
    }
}
