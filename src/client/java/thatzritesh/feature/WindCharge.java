package thatzritesh.feature;

import net.minecraft.world.item.component.SwingAnimation;

import thatzritesh.config.ModConfig;
import thatzritesh.mixin.InventoryAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;

public class WindCharge {
    // --- Wind Charge shared state (Wind Charge category) ---
    static int windFireDelay = 0;
    static int windSlot = -1;
    static int windReturnSlot = -1;
    private static boolean wasUsePressed = false;
    private static int windActionCooldown = 0;
    private static int windReturnDelay = 0;
    /** Hotbar slot the wind throw actually used, so the swap back can tell if you moved off it. */
    private static int windFiredSlot = -1;

    // --- Auto Jump Wind Charge (Wind Charge category) ---
    private static int jumpDelay = 0;

    // --- Alien WC (Wind Charge category; was Elytra Boost). Armed with its keybind. ---
    private static boolean elytraBoostArmed = false;
    private static int elytraBoostFiredMessageClear = 0;
    /** Smooth turn onto straight down before the throw: wait at most this many ticks, within this many degrees. */
    private static boolean alienAiming = false;
    private static int alienAimWait = 0;
    private static final int ALIEN_AIM_MAX_WAIT_TICKS = 2;
    private static final float ALIEN_AIM_TOLERANCE = 8.0F;
    /** Above this horizontal speed (blocks per tick) the throw is never delayed: it fires on the trigger tick, as before. */
    private static final double ALIEN_SMOOTH_MAX_SPEED = 1.0;
    private static int alienWcRedirectDelay = 0;
    private static float alienWcRedirectAnglePending = 0f;

    /** Wind charge in the hotbar or off-hand. */
    public static boolean hasWindCharge(LocalPlayer p) {
        return p.getOffhandItem().is(Items.WIND_CHARGE) || Combat.findItem(p, "wind_charge") != -1;
    }

    public static void tick(Minecraft client) {
        LocalPlayer p = client.player;
        if (p == null) return;
        ModConfig cfg = ModConfig.get();
        InventoryAccessor inv = (InventoryAccessor) p.getInventory();

        // Alien WC armed HUD message
        if (elytraBoostArmed && (p.onGround() || !hasWindCharge(p))) {
            elytraBoostArmed = false;
        } else if (elytraBoostArmed && cfg.showActionBarMessages) {
            client.gui.hud.setOverlayMessage(net.minecraft.network.chat.Component.literal("Alien WC: ")
                    .append(net.minecraft.network.chat.Component.literal("ARMED")
                            .withStyle(net.minecraft.ChatFormatting.GREEN)),
                    false);
        }

        if (elytraBoostFiredMessageClear > 0 && --elytraBoostFiredMessageClear == 0) {
            if (cfg.showActionBarMessages)
                client.gui.hud.setOverlayMessage(net.minecraft.network.chat.Component.literal(""), false);
        }

        // Alien WC redirect
        if (alienWcRedirectDelay > 0 && --alienWcRedirectDelay == 0 && hasWindCharge(p)) {
            // Instant on purpose: the second wind charge is thrown a couple of ticks later and must go out at this angle.
            Misc.SmoothAim.release();
            Misc.SmoothAim.setNow(client, p, null, alienWcRedirectAnglePending);
        }

        // Auto Jump Wind Charge (Wind Charge category)
        if (jumpDelay > 0 && --jumpDelay == 0)
            p.jumpFromGround();

        if (cfg.windCharge.autoJump && p.onGround() && windActionCooldown <= 0 && p.getXRot() > 70.0F
                && !SpearCombo.suppressWind()) {
            int wcSlot = Combat.findItem(p, "wind_charge");
            if (wcSlot != -1 && client.options.keyUse.isDown()) {
                ItemStack wc = p.getInventory().getItem(wcSlot);
                if (!Combat.isValidWindItem(wc)) return;
                ItemStack held = p.getMainHandItem();
                if (Combat.isSword(held) || Combat.isAxe(held) || held.is(Items.MACE)) {
                    int delay = 3 + (int) (Math.random() * 2);
                    windReturnSlot = inv.getSelectedSlot();
                    windSlot = wcSlot;
                    inv.setSelectedSlot(wcSlot);
                    client.getConnection().send(new ServerboundSetCarriedItemPacket(wcSlot));
                    windActionCooldown = 3;
                    windFireDelay = delay;
                    jumpDelay = delay;
                }
            }
        }

        // Wind on right click (Wind Charge category)
        if (cfg.windCharge.rightClick)
            tickWindRightClick(p, client, inv, cfg);

        // Wind fire delay
        if (windFireDelay > 0 && --windFireDelay == 0)
            fireWindCharge(client);

        // Wind return delay
        if (windReturnDelay > 0 && --windReturnDelay == 0) {
            if (windReturnSlot != -1) {
                // Only swap back if you are still on the slot the throw used. If you switched, keep your choice.
                // (windFiredSlot is -1 for an offhand throw, where the return slot is a deliberate switch.)
                if (windFiredSlot == -1 || !ModConfig.get().slotInputInterruption || inv.getSelectedSlot() == windFiredSlot) {
                    inv.setSelectedSlot(windReturnSlot);
                    client.getConnection().send(new ServerboundSetCarriedItemPacket(windReturnSlot));
                }
                windReturnSlot = -1;
            }
            windFiredSlot = -1;
        }

        // Wind action cooldown
        if (windActionCooldown > 0) windActionCooldown--;

        // Alien WC (Wind Charge category)
        tickElytraBoost(client);
    }

    private static void tickWindRightClick(LocalPlayer p, Minecraft mc, InventoryAccessor inv,
            ModConfig cfg) {
        boolean usePressed = mc.options.keyUse.isDown();
        boolean justPressed = usePressed && !wasUsePressed;
        wasUsePressed = usePressed;
        // Spear combos press/release the use key themselves; that is not the player right-clicking.
        if (SpearCombo.suppressWind()) return;
        if (justPressed && windActionCooldown <= 0) {
            ItemStack offHandStack = p.getOffhandItem();
            if (!offHandStack.isEmpty() && offHandStack.getItem().getUseDuration(offHandStack, p) > 0) {
                return;
            }
            ItemStack held = p.getMainHandItem();
            if (Combat.isSword(held) || Combat.isAxe(held) || held.is(Items.MACE)) {
                int wcSlot = Combat.findItem(p, "wind_charge");
                int fwSlot = Combat.findItem(p, "firework_rocket");
                boolean hasOffhandWC = p.getOffhandItem().is(Items.WIND_CHARGE);

                if (hasOffhandWC) {
                    windReturnSlot = -1;
                    windSlot = -1;
                    windActionCooldown = 2;
                    fireWindCharge(mc);
                } else if (wcSlot != -1 && fwSlot != -1 && cfg.windCharge.rocketBoost) {
                    int cur = inv.getSelectedSlot();
                    int chosen = (Math.abs(wcSlot - cur) <= Math.abs(fwSlot - cur)) ? wcSlot : fwSlot;
                    windReturnSlot = cur;
                    windSlot = chosen;
                    inv.setSelectedSlot(chosen);
                    mc.getConnection().send(new ServerboundSetCarriedItemPacket(chosen));
                    windActionCooldown = 3;
                    windFireDelay = 3 + (int) (Math.random() * 2);
                } else if (wcSlot != -1) {
                    ItemStack wc = p.getInventory().getItem(wcSlot);
                    if (!Combat.isValidWindItem(wc)) return;
                    windReturnSlot = inv.getSelectedSlot();
                    windSlot = wcSlot;
                    inv.setSelectedSlot(wcSlot);
                    mc.getConnection().send(new ServerboundSetCarriedItemPacket(wcSlot));
                    windActionCooldown = 3;
                    windFireDelay = 1 + (int) (Math.random() * 2);
                } else if (fwSlot != -1 && cfg.windCharge.rocketBoost) {
                    ItemStack fw = p.getInventory().getItem(fwSlot);
                    if (!Combat.isValidWindItem(fw)) return;
                    windReturnSlot = inv.getSelectedSlot();
                    windSlot = fwSlot;
                    inv.setSelectedSlot(fwSlot);
                    mc.getConnection().send(new ServerboundSetCarriedItemPacket(fwSlot));
                    windActionCooldown = 3;
                    windFireDelay = 3 + (int) (Math.random() * 2);
                }
            }
        }
    }

    public static void fireWindCharge(Minecraft client) {
        LocalPlayer p = client.player;
        if (p == null) return;
        // You switched off the throw slot before it fired: cancel instead of using whatever you are holding now.
        if (ModConfig.get().slotInputInterruption && windSlot != -1 && ((InventoryAccessor) p.getInventory()).getSelectedSlot() != windSlot) {
            windSlot = -1;
            windReturnSlot = -1;
            windFiredSlot = -1;
            Pearl.setPearlCatchFire(false);
            Pearl.cameraLocked = false;
            Misc.SmoothAim.release();
            return;
        }
        windFiredSlot = windSlot;
        InteractionHand fireHand = (windSlot == -1) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        client.gameMode.useItem(p, fireHand);
        p.swing(fireHand, SwingAnimation.DEFAULT, true);
        float savedYaw = p.getYRot();
        boolean pearlFire = Pearl.isPearlCatchFire();
        Pearl.setPearlCatchFire(false);
        windSlot = -1;
        Pearl.cameraLocked = false;
        // Camera is yours again right after the throw (unless Return Angle is turning it back).
        if (!(pearlFire && ModConfig.get().pearlReturn.enabled)) Misc.SmoothAim.release();
        windReturnDelay = 1;
        if (pearlFire && ModConfig.get().pearlReturn.enabled) {
            float returnPitch = -(float) ModConfig.get().pearlReturn.angle;
            p.setYRot(savedYaw);
            Pearl.turnPitch(client, p, returnPitch);
        }
    }

    public static void tickElytraBoost(Minecraft client) {
        LocalPlayer p = client.player;
        if (p == null || !elytraBoostArmed || !ModConfig.get().windCharge.elytraBoost) {
            cancelAlienAim();
            return;
        }
        if (!p.isFallFlying()) {
            cancelAlienAim();
            return;
        }

        net.minecraft.world.phys.Vec3 vel = p.getDeltaMovement();
        double totalSpeed = vel.length();
        double hSpeed = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
        if (totalSpeed < 0.173 || hSpeed < 0.27) {
            cancelAlienAim();
            return;
        }

        if (client.level == null) return;
        float yaw = p.getYRot();
        boolean[] existBlock = new boolean[3];
        for (int i = 0; i < 3; i++) {
            double rad = Math.toRadians(yaw + (-45 + i * 45));
            double offsetX = -Math.sin(rad);
            double offsetZ = Math.cos(rad);
            net.minecraft.core.BlockPos blockPos = new net.minecraft.core.BlockPos(
                    (int) Math.floor(p.getX() + offsetX),
                    (int) Math.floor(p.getY() - 1),
                    (int) Math.floor(p.getZ() + offsetZ));
            net.minecraft.world.level.block.state.BlockState state = client.level.getBlockState(blockPos);
            existBlock[i] = !state.isAir()
                    && (state.canOcclude()
                            || state.isCollisionShapeFullBlock(client.level, blockPos)
                            || !state.getCollisionShape(client.level, blockPos).isEmpty());
        }
        if (!existBlock[1]) {
            cancelAlienAim();
            return;
        }

        int wcSlot = Combat.findItem(p, "wind_charge");
        boolean offhand = wcSlot == -1 && p.getOffhandItem().is(Items.WIND_CHARGE);
        if (wcSlot == -1 && !offhand) {
            cancelAlienAim();
            return;
        }

        net.minecraft.world.phys.Vec3 velv = p.getDeltaMovement();
        double vy = -velv.y;
        double y = p.getY();
        int tick = (vy != 0.0) ? (int) Math.ceil((y - Math.floor(y)) / vy) : 0;
        int boostThrow = (tick <= 3) ? 5 : 4;
        int boostJump = (tick <= 3) ? 4 : 3;

        ModConfig cfg = ModConfig.get();

        // Smooth Snap: glide the view straight down first (a tick or two at most), then fire. The few degrees left are
        // closed instantly below so the throw is still exactly straight down.
        // At speed even one tick of waiting moves you several blocks and breaks the timing, so it only waits when slow.
        if (hSpeed <= ALIEN_SMOOTH_MAX_SPEED) {
            if (!alienAiming) {
                alienAiming = true;
                alienAimWait = 0;
                Misc.SmoothAim.aimAngles(null, 90.0F, false);
            }
            if (!Misc.SmoothAim.reached(p, ALIEN_AIM_TOLERANCE) && alienAimWait++ < ALIEN_AIM_MAX_WAIT_TICKS) {
                return;
            }
        }
        alienAiming = false;

        if (!offhand) {
            InventoryAccessor inv = (InventoryAccessor) p.getInventory();
            windReturnSlot = inv.getSelectedSlot();
            windSlot = wcSlot;
            inv.setSelectedSlot(wcSlot);
            client.getConnection().send(new ServerboundSetCarriedItemPacket(wcSlot));
        } else {
            windSlot = -1;
            windReturnSlot = -1;
        }
        float fireAngle = 90.0f;
        Misc.SmoothAim.release();
        Misc.SmoothAim.setNow(client, p, null, fireAngle);
        InteractionHand hand = offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        client.gameMode.useItem(p, hand);
        p.swing(hand, SwingAnimation.DEFAULT, true);
        alienWcRedirectAnglePending = (float) cfg.windCharge.elytraRedirectAngle;
        alienWcRedirectDelay = cfg.windCharge.elytraRedirectTicks;
        windFireDelay = boostThrow;
        jumpDelay = boostJump;
        elytraBoostArmed = false;
        elytraBoostFiredMessageClear = 20;
    }

    public static void armElytraBoost() {
        elytraBoostArmed = true;
    }

    private static void cancelAlienAim() {
        if (alienAiming) {
            alienAiming = false;
            Misc.SmoothAim.release();
        }
        alienAimWait = 0;
    }

    // --- Wind state setters (used by Pearl.java) ---
    public static void setWindSlot(int v) { windSlot = v; }
    public static void setWindReturnSlot(int v) { windReturnSlot = v; }
    public static void setWindFireDelay(int v) { windFireDelay = v; }

    public static void reset() {
        elytraBoostArmed = false;
        alienAiming = false;
        alienAimWait = 0;
        alienWcRedirectDelay = 0;
        alienWcRedirectAnglePending = 0f;
        windFireDelay = 0;
        windSlot = -1;
        windReturnSlot = -1;
        windActionCooldown = 0;
        windReturnDelay = 0;
        windFiredSlot = -1;
        jumpDelay = 0;
        wasUsePressed = false;
    }
}
