package thatzritesh.feature;

import thatzritesh.config.ModConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

@Environment(EnvType.CLIENT)
public class Coordinator {

    // Called every render frame (from BettermaceswapClient or mixin)
    public static void onRender(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        if (p == null) return;
        ModConfig cfg = ModConfig.get();
        // Pearl Catch / Auto MLG snapping takes the camera first; Aim Assist waits.
        if (Misc.SmoothAim.step(p, client)) return;
        if (!cfg.aimAssist.enabled) return;
        AimAssist.applyRotation(p, cfg);
    }

    // Called every game tick
    public static void tick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        if (p == null) return;
        ModConfig cfg = ModConfig.get();

        // Combat (breach swap, last-slot tracking)
        Combat.tick(p);

        // Pearl Catch / Auto MLG camera snap (also stepped every render frame)
        Misc.SmoothAim.step(p, client);

        // Auto chestplate swap: must run BEFORE trigger bot, and works even if aim assist is off
        AimAssist.tickAutoChestplate(client, cfg);

        // Aim Assist
        if (cfg.aimAssist.enabled) {
            AimAssist.tick(client, cfg);
            if (!Misc.SmoothAim.isActive()) AimAssist.applyRotation(p, cfg);
        }

        // Trigger Bot: independent of Aim Assist (only needs the crosshair on a target in range)
        AimAssist.tickTriggerBot(client, cfg);

        // Quick Gear Up click queue
        Misc.GearUp.tick(client);

        // Pearl Catch
        Pearl.tick(client);

        // Landing preview (purple pearl block, red landing block; updates every 2 ticks)
        Misc.LandingPreview.tick(client);

        // Spear Reach Swap + Double Pop
        SpearCombo.tick(client);

        // After SpearCombo, so a delay 0 slam started by it still fires the mace this tick
        StunSlam.tick(client);

        // Auto MLG
        Misc.AutoMlg.tick(client);

        // Lunge Swap swap-back
        SpearCombo.tickLungeSwap(client);

        // Wind charge + Alien WC, then air pots
        WindCharge.tick(client);
        Misc.tick(client);
    }

    // Called when the player hits an entity
    public static void onHit(PlayerEntity player, Entity target) {
        Combat.onHit(player, target);
    }

    // Called before a normal hit goes out. Returns true if Spear Reach Swap took over the hit.
    public static boolean interceptHit(PlayerEntity player, Entity target) {
        return player instanceof ClientPlayerEntity cp && SpearCombo.onHit(cp, target);
    }

    // Called when the player attacks (miss / block hit).
    // Returns true if the click was taken over (Spear Reach Swap) and must be cancelled.
    public static boolean onAttack(PlayerEntity player) {
        if (player instanceof ClientPlayerEntity cp) {
            if (SpearCombo.onAttack(cp))
                return true;
            SpearCombo.onLungeAttack(cp);
        }
        return false;
    }

    // Called on block hit (for lunge swap)
    public static void onBlockHit(ClientPlayerEntity p) {
        SpearCombo.onBlockHit(p);
    }

    // Called when an ender pearl is thrown
    public static void onPearlThrown(ClientPlayerEntity player) {
        Pearl.onPearlThrown(player);
    }

    // Called when a splash potion is thrown
    public static void onSplashPotThrown(ClientPlayerEntity player) {
        Misc.onSplashPotThrown(player);
    }

    // Called when the Alien WC arm keybind is pressed
    public static void armElytraBoost() {
        WindCharge.armElytraBoost();
    }

    // Full reset on disconnect / world change
    public static void fullReset(ClientPlayerEntity player) {
        Combat.reset(player);
        StunSlam.reset();
        SpearCombo.reset();
        Pearl.reset();
        Misc.LandingPreview.reset();
        AimAssist.reset();
        AimAssist.resetTriggerBot();
        WindCharge.reset();
        Misc.reset();
        Misc.GearUp.reset();
        Misc.AutoMlg.reset();
        Misc.SmoothAim.release();
    }

    // Lunge swap delegation (used by LungeAttackMixin)
    public static boolean isLungeSwapPending() {
        return SpearCombo.isLungeSwapPending();
    }

    public static void startLungeSwap(int returnSlot) {
        SpearCombo.startLungeSwap(returnSlot);
    }
}
