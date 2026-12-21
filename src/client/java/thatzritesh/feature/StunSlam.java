package thatzritesh.feature;

import net.minecraft.world.item.component.SwingAnimation;

import thatzritesh.config.ModConfig;
import thatzritesh.mixin.InventoryAccessor;
import thatzritesh.util.FieldAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;

/**
 * Stun Slam: axe hit inside your click, mace hit after your delay, swap back.
 *
 * Delay 0 (Unsafe): mace goes out at the end of the same tick as the axe.
 * Delay 1 (Normal): mace goes out at the start of the next tick (one more tick if the target was just hurt).
 * Delay 2 (Safe):   mace goes out at the start of the tick two ticks after the axe.
 *
 * The hit order, swing reset and slot sync follow Mace Stun Slam 1.6.4 by Hamza Champion Gaming YT (MIT).
 */
public class StunSlam {
    private enum Step { IDLE, MACE, RETURN }

    private static Step step = Step.IDLE;
    private static Entity target = null;
    private static int maceSlot = -1;
    private static int returnSlot = -1;
    private static int expectedSlot = -1;
    private static int wait = 0;
    private static int delay = 1;
    private static long clock = 0;
    private static long axeClock = 0;
    private static boolean cancelClick = false;
    private static boolean inSlamCombo = false;

    /** True while we are the ones calling attackEntity. */
    public static boolean isInSlamCombo() { return inSlamCombo; }

    /** Called for every hit. Starts the slam on a blocking target. Returns true if it took the hit. */
    public static boolean tryStart(Player player, Entity target, boolean isWeapon, int startingSlot) {
        ModConfig cfg = ModConfig.get();
        boolean slamAllowed = cfg.autoStunSlamEnabled
                && (cfg.stunSlamTriggerMode == ModConfig.StunSlamTriggerMode.ALL || isWeapon);
        if (!slamAllowed || !(target instanceof LivingEntity tp)) return false;
        if (!tp.isBlocking() || player.distanceTo(target) > 3.0) return false;

        int axeSlot = Combat.findItem(player, "_axe");
        if (axeSlot == -1) return false;
        boolean wantDensity = cfg.smartSwitchEnabled
                ? !player.onGround() && player.getDeltaMovement().y < -0.5
                : cfg.maceMode == ModConfig.MaceEnchantMode.DENSITY;
        int maceSlot = Combat.findBestMace(player, wantDensity);
        start((LocalPlayer) player, target, axeSlot, maceSlot, startingSlot);
        return true;
    }

    public static boolean isBusy() { return step != Step.IDLE; }

    public static boolean consumeCancel() {
        boolean c = cancelClick;
        cancelClick = false;
        return c;
    }

    /** Swallow the player's click: the sequence does its own hits. */
    public static void swallowClick() { cancelClick = true; }

    /** Called from the click (attack hook). Does the axe hit right away. Uses normal Stun Slam delay. */
    public static void start(LocalPlayer p, Entity t, int axe, int mace, int back) {
        start(p, t, axe, mace, back, ModConfig.get().withMace.axeToMaceDelay);
    }

    /**
     * Start a stun slam with an explicit axe→mace delay.
     * Used by normal combat (With Mace delay) and by spear combos (Spear Stun Slam Delay).
     */
    public static void start(LocalPlayer p, Entity t, int axe, int mace, int back, int delayTicks) {
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode == null || client.getConnection() == null) return;
        ModConfig cfg = ModConfig.get();
        InventoryAccessor inv = (InventoryAccessor) p.getInventory();

        target = t;
        maceSlot = mace;
        returnSlot = back;
        expectedSlot = axe;
        delay = Math.max(0, Math.min(delayTicks, 2));
        axeClock = clock;

        if (inv.getSelectedSlot() != axe) {
            // Item in hand: swap to the axe and hit now, inside the click. Your own click is swallowed.
            selectSlot(client, p, axe);
            hit(client, p);
            swallowClick();
        }
        // Holding the axe: your own click is the axe hit and goes through normally.

        if (mace == -1) {
            wait = cfg.noMace.waitAfterAxe + cfg.noMace.swapBackDelay;
            step = Step.RETURN;
            return;
        }
        step = Step.MACE;
    }

    /** Start of every client tick: the mace hit for delay 1 and 2. */
    public static void startTick(Minecraft client) {
        clock++;
        if (step != Step.MACE || delay == 0) return;
        LocalPlayer p = client.player;
        if (p == null || client.gameMode == null || client.getConnection() == null) {
            reset();
            return;
        }
        // You changed slot yourself: drop the combo and leave your hotbar alone.
        if (ModConfig.get().slotInputInterruption && ((InventoryAccessor) p.getInventory()).getSelectedSlot() != expectedSlot) {
            reset();
            return;
        }
        if (target == null || !target.isAlive() || target.isRemoved()) {
            finish(p, ModConfig.get());
            return;
        }
        long since = clock - axeClock;
        long need = delay;
        // Target was just hurt: its hit immunity would eat the mace, so wait one more tick at Normal.
        if (delay == 1 && target instanceof LivingEntity le && le.hurtTime > 0) need = 2;
        if (since < need) return;
        fireMace(client, p);
    }

    /** End of every client tick: delay 0 mace hit and the swap back. */
    public static void tick(Minecraft client) {
        LocalPlayer p = client.player;
        if (step == Step.IDLE || p == null || client.gameMode == null) return;
        switch (step) {
            case MACE -> {
                if (delay != 0) return;
                if (target == null || !target.isAlive()) {
                    finish(p, ModConfig.get());
                    return;
                }
                fireMace(client, p);
            }
            case RETURN -> {
                if (wait > 0) {
                    wait--;
                    return;
                }
                finish(p, ModConfig.get());
            }
            default -> { }
        }
    }

    private static void fireMace(Minecraft client, LocalPlayer p) {
        ModConfig cfg = ModConfig.get();
        if (target != null && target.isAlive()) {
            selectSlot(client, p, maceSlot);
            expectedSlot = maceSlot;
            clearSwing(p);
            hit(client, p);
        }
        wait = cfg.withMace.swapBackDelay;
        step = Step.RETURN;
    }

    private static void selectSlot(Minecraft client, LocalPlayer p, int slot) {
        ((InventoryAccessor) p.getInventory()).setSelectedSlot(slot);
        client.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
    }

    /** Without this the axe swing is still running and the mace hit sends no swing of its own. */
    private static void clearSwing(LocalPlayer p) {
        FieldAccess.set(p, false, "swinging", "handSwinging");
        FieldAccess.set(p, 0, "swingTime", "handSwingTicks");
        FieldAccess.set(p, 0.0f, "oAttackAnim", "lastHandSwingProgress");
        FieldAccess.set(p, 0.0f, "attackAnim", "handSwingProgress");
    }

    private static void hit(Minecraft client, LocalPlayer p) {
        // Flag stops our own hits from triggering attribute swap or another slam
        inSlamCombo = true;
        try {
            client.gameMode.attack(p, target);
            p.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        } finally {
            inSlamCombo = false;
        }
    }

    private static void finish(LocalPlayer p, ModConfig cfg) {
        // Only swap back if you are still on the slot the combo selected (axe or mace). If you switched yourself, keep it.
        if (cfg.stunSlamReturnSlot && returnSlot != -1
                && (expectedSlot == -1 || !ModConfig.get().slotInputInterruption || ((InventoryAccessor) p.getInventory()).getSelectedSlot() == expectedSlot)) {
            ((InventoryAccessor) p.getInventory()).setSelectedSlot(returnSlot);
        }
        reset();
    }

    public static void reset() {
        step = Step.IDLE;
        target = null;
        maceSlot = -1;
        returnSlot = -1;
        expectedSlot = -1;
        wait = 0;
        cancelClick = false;
        inSlamCombo = false;
    }
}
