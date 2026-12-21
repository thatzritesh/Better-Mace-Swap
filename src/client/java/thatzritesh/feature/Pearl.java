package thatzritesh.feature;

import net.minecraft.world.item.component.SwingAnimation;

import thatzritesh.config.ModConfig;
import thatzritesh.mixin.InventoryAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.phys.Vec3;

public class Pearl {
    private static boolean pearlThrown = false;
    private static float pearlSavedYaw = 0f;
    private static int pearlWindDelay = 0;
    private static boolean pearlRedirecting = false;
    private static boolean pearlExpMode = false;
    private static boolean pearlExpDropDetected = false;
    private static Vec3 pearlSpawnPos = null;
    private static Vec3 pearlInitialVel = null;
    private static int pearlSimTick = 0;
    private static int pearlCatchTimer = 0;
    private static int pearlReturnSlot = -1;
    /** Smooth Snap: how close (degrees) the view must be to the pearl before the wind charge fires, and how long to wait. */
    private static final float SNAP_TOLERANCE = 3.0F;
    private static final int SNAP_MAX_WAIT_TICKS = 3;
    private static int pearlExpWait = 0;
    private static final float SHALLOW_PITCH = -45.0F;
    private static final float SHALLOW_LOWER_MIN = 2.0F;
    private static final float SHALLOW_LOWER_MAX = 4.0F;
    // Pearl waits for wind charges that are on cooldown, then throws.
    private static final int HOLD_MAX_TICKS = 20;
    private static boolean holdPending = false;
    private static InteractionHand holdHand = InteractionHand.MAIN_HAND;
    private static int holdTicks = 0;
    private static boolean rethrowing = false;
    static boolean cameraLocked = false;
    static boolean isPearlCatchFire = false;

    public static void tick(Minecraft client) {
        LocalPlayer p = client.player;
        if (p == null) return;
        ModConfig cfg = ModConfig.get();
        InventoryAccessor inv = (InventoryAccessor) p.getInventory();

        tickHold(client, p);

        if (pearlThrown && --pearlCatchTimer <= 0) {
            pearlThrown = false;
            int slot = Combat.findItem(p, "wind_charge");
            boolean offhand = slot == -1 && p.getOffhandItem().is(Items.WIND_CHARGE);
            if ((slot != -1 || offhand) && cameraLocked) {
                WindCharge.setWindSlot(offhand ? -1 : slot);
                WindCharge.setWindReturnSlot(pearlReturnSlot);
                if (!offhand) {
                    inv.setSelectedSlot(slot);
                    client.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
                }
                isPearlCatchFire = true;
                WindCharge.setWindFireDelay(2);
            } else {
                cameraLocked = false;
                WindCharge.setWindSlot(-1);
                WindCharge.setWindReturnSlot(-1);
                WindCharge.setWindFireDelay(0);
            }
        }

        if (pearlRedirecting && !WindCharge.hasWindCharge(p)) {
            // No wind charge: leave the view alone.
            pearlRedirecting = false;
            pearlExpMode = false;
            pearlExpDropDetected = false;
            pearlSpawnPos = null;
            pearlInitialVel = null;
            Misc.SmoothAim.release();
        }

        if (pearlRedirecting) {
            if (pearlExpMode) {
                Vec3 eyePos = p.getEyePosition();

                if (!pearlExpDropDetected) {
                    Vec3 catchTarget = null;
                    for (int t = 1; t <= 5; t++) {
                        Vec3 simPos = simulatePearlPos(pearlSpawnPos, pearlInitialVel, t);
                        if (eyePos.distanceTo(simPos) <= 3.1) {
                            catchTarget = simPos;
                            break;
                        }
                    }

                    if (catchTarget == null) {
                        pearlRedirecting = false;
                        pearlExpMode = false;
                        pearlSimTick = 0;
                        pearlSpawnPos = null;
                        pearlInitialVel = null;
                    } else {
                        Vec3 biasedTarget;
                        if (!p.isSprinting()) {
                            biasedTarget = catchTarget.add(0.0, 0.05, 0.0);
                        } else {
                            biasedTarget = catchTarget.add(0.0, 0.08, 0.0);
                        }
                        Vec3 dir = biasedTarget.subtract(eyePos).normalize();
                        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
                        float pitch = (float) Math.toDegrees(-Math.asin(dir.y));

                        float correctedPitch;
                        if (!p.isSprinting() && p.isFallFlying()) {
                            if (!(p.getXRot() < -75.0F)) {
                                if (p.isShiftKeyDown()) {
                                    correctedPitch = pitch + 4.0F;
                                } else if (p.getDeltaMovement().y > 0.0F) {
                                    correctedPitch = pitch + 4.0F;
                                } else {
                                    correctedPitch = pitch + 4.0F;
                                }
                            } else {
                                correctedPitch = pitch + 4.0F;
                            }
                        } else {
                            correctedPitch = pitch + 4.0F;
                        }

                        // Shallow throws (pitch above -45): intercept pitch as the base, then a random 2-4 degrees
                        // lower (pitch is positive downwards). Steeper throws keep the normal old aim.
                        if (p.getXRot() > SHALLOW_PITCH) {
                            Float ip = interceptPitch(p, eyePos);
                            if (ip != null) correctedPitch = ip;
                            correctedPitch += SHALLOW_LOWER_MIN + (float) (Math.random() * (SHALLOW_LOWER_MAX - SHALLOW_LOWER_MIN));
                            correctedPitch = Math.min(correctedPitch, 90.0F);
                        }
                        if (cfg.smoothSnap()) {
                            // Glide onto the pearl; the wind charge waits below until the view is there.
                            Misc.SmoothAim.aimAngles(null, correctedPitch, true);
                        } else {
                            p.setXRot(correctedPitch);
                            if (client.getConnection() != null) {
                                client.getConnection().send(new ServerboundMovePlayerPacket.Rot(
                                        p.getYRot(), correctedPitch, p.onGround(), false));
                            }
                        }
                        pearlExpWait = 0;
                        pearlExpDropDetected = true;
                    }
                } else if (cfg.smoothSnap() && Misc.SmoothAim.isActive()
                        && !Misc.SmoothAim.reached(p, SNAP_TOLERANCE) && pearlExpWait++ < SNAP_MAX_WAIT_TICKS) {
                    // Still turning onto the pearl. Fire on a later tick once the view is on it.
                } else {
                    pearlExpWait = 0;
                    Misc.SmoothAim.release();
                    pearlRedirecting = false;
                    pearlExpMode = false;
                    pearlExpDropDetected = false;
                    pearlSimTick = 0;
                    pearlSpawnPos = null;
                    pearlInitialVel = null;
                    int slot = Combat.findItem(p, "wind_charge");
                    boolean offhand = slot == -1 && p.getOffhandItem().is(Items.WIND_CHARGE);
                    if (slot != -1 || offhand) {
                        if (!offhand) {
                            inv.setSelectedSlot(slot);
                            if (client.getConnection() != null)
                                client.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
                        }
                        WindCharge.setWindSlot(offhand ? -1 : slot);
                        WindCharge.setWindReturnSlot(pearlReturnSlot);
                        isPearlCatchFire = true;
                        WindCharge.fireWindCharge(client);
                    }
                }
            } else {
                p.setXRot(-90f);
                p.setYRot(pearlSavedYaw);
                if (client.getConnection() != null) {
                    client.getConnection().send(new ServerboundMovePlayerPacket.Rot(
                            pearlSavedYaw, -90f, p.onGround(), false));
                }
                if (pearlWindDelay > 0) {
                    pearlWindDelay--;
                } else {
                    pearlRedirecting = false;
                    int slot = Combat.findItem(p, "wind_charge");
                    boolean offhand = slot == -1 && p.getOffhandItem().is(Items.WIND_CHARGE);
                    if (slot != -1 || offhand) {
                        if (!offhand) {
                            inv.setSelectedSlot(slot);
                            if (client.getConnection() != null)
                                client.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
                        }
                        WindCharge.setWindSlot(offhand ? -1 : slot);
                        WindCharge.setWindReturnSlot(pearlReturnSlot);
                        isPearlCatchFire = true;
                        WindCharge.fireWindCharge(client);
                    }
                }
            }
        }

        if (cameraLocked)
            p.setXRot(-90.0F);
    }

    /** A wind charge stack (hotbar or off-hand) to check the cooldown on, or null if you have none. */
    private static ItemStack windStack(LocalPlayer p) {
        if (p.getOffhandItem().is(Items.WIND_CHARGE)) return p.getOffhandItem();
        int slot = Combat.findItem(p, "wind_charge");
        return slot == -1 ? null : p.getInventory().getItem(slot);
    }

    /**
     * Called when you try to throw a pearl. If Pearl Catch is on and your wind charges are on cooldown, the throw is
     * held back (returns true = cancel it) and thrown for you as soon as the cooldown ends, so the catch always has
     * a wind charge ready.
     */
    public static boolean shouldHoldThrow(LocalPlayer p, InteractionHand hand) {
        ModConfig cfg = ModConfig.get();
        if (rethrowing || !cfg.pearlCatch.enabled) return false;
        if (holdPending) return true; // already waiting, ignore repeat clicks
        ItemStack wind = windStack(p);
        if (wind == null || !p.getCooldowns().isOnCooldown(wind)) return false;
        holdPending = true;
        holdHand = hand;
        holdTicks = 0;
        return true;
    }

    private static void tickHold(Minecraft client, LocalPlayer p) {
        if (!holdPending) return;
        ItemStack held = p.getItemInHand(holdHand);
        ItemStack wind = windStack(p);
        boolean stillWaiting = wind != null && p.getCooldowns().isOnCooldown(wind);
        if (!held.is(Items.ENDER_PEARL) || ++holdTicks > HOLD_MAX_TICKS) {
            holdPending = false; // switched away or waited too long
            return;
        }
        if (stillWaiting) return;
        holdPending = false;
        rethrowing = true;
        try {
            client.gameMode.useItem(p, holdHand);
        } finally {
            rethrowing = false;
        }
        p.swing(holdHand, SwingAnimation.DEFAULT, true);
    }

    public static void onPearlThrown(LocalPlayer player) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.pearlCatch.enabled || !WindCharge.hasWindCharge(player)) return;
        InventoryAccessor inv = (InventoryAccessor) player.getInventory();
        pearlReturnSlot = inv.getSelectedSlot();
        pearlSavedYaw = player.getYRot();
        pearlRedirecting = true;
        if (cfg.pearlCatch.experimental && player.getXRot() > -80.0F) {
            pearlExpMode = true;
            pearlExpDropDetected = false;
            pearlSimTick = 0;
            pearlSpawnPos = player.getEyePosition();
            Vec3 look = player.getViewVector(1.0F);
            Vec3 playerVel = player.getDeltaMovement();
            pearlInitialVel = look.scale(1.5).add(playerVel);
        } else {
            pearlExpMode = false;
            pearlRedirecting = false;
            pearlThrown = true;
            pearlCatchTimer = cfg.pearlCatch.delayTicks;
            pearlReturnSlot = switch (cfg.pearlCatch.returnSlot) {
                case SWORD -> Combat.findItem(player, "sword");
                case AXE -> Combat.findItem(player, "_axe");
                case ELYTRA -> Combat.findItem(player, "elytra");
                default -> Combat.getLastSelectedSlot() != -1 ? Combat.getLastSelectedSlot() : inv.getSelectedSlot();
            };
            if (pearlReturnSlot == -1)
                pearlReturnSlot = Combat.getLastSelectedSlot() != -1 ? Combat.getLastSelectedSlot() : inv.getSelectedSlot();
            boolean hasWindCharge = Combat.findItem(player, "wind_charge") != -1
                    || player.getOffhandItem().is(Items.WIND_CHARGE);
            if (hasWindCharge && player.getXRot() <= -60.0F) {
                player.setXRot(-90.0F);
                cameraLocked = true;
            }
        }
    }

    /** Turn to a pitch: glides with Smooth Snap on, otherwise jumps there and tells the server. */
    static void turnPitch(Minecraft client, LocalPlayer p, float pitch) {
        if (ModConfig.get().smoothSnap()) {
            Misc.SmoothAim.aimAngles(null, pitch, true);
        } else {
            Misc.SmoothAim.setNow(client, p, null, pitch);
        }
    }

    /**
     * Pitch that makes a wind charge fired next tick meet the pearl. The charge flies straight at 1.5 blocks per tick
     * and inherits your speed; the pearl follows gravity and drag. Works in your own frame: the charge reaches
     * 1.5 * (t - 1) blocks by tick t, so we look for the tick where the pearl is exactly that far from you.
     * Returns null when they never meet closely enough (then the old aim is used).
     */
    private static Float interceptPitch(LocalPlayer p, Vec3 eye) {
        if (pearlSpawnPos == null || pearlInitialVel == null) return null;
        Vec3 v = p.getDeltaMovement();
        double bestErr = Double.MAX_VALUE;
        Vec3 bestR = null;
        for (int t = 2; t <= 10; t++) {
            Vec3 r = simulatePearlPos(pearlSpawnPos, pearlInitialVel, t).subtract(eye.add(v.scale(t)));
            double err = Math.abs(r.length() - 1.5 * (t - 1));
            if (err < bestErr) { bestErr = err; bestR = r; }
        }
        if (bestR == null || bestErr > 1.0 || bestR.length() < 0.5) return null;
        Vec3 d = bestR.normalize();
        return (float) Math.toDegrees(-Math.asin(d.y));
    }


    private static Vec3 simulatePearlPos(Vec3 spawnPos, Vec3 initialVel, int ticksAfterSpawn) {
        Vec3 pos = spawnPos;
        Vec3 vel = initialVel;
        for (int i = 0; i < ticksAfterSpawn; i++) {
            pos = pos.add(vel);
            vel = vel.add(0, -0.03, 0).scale(0.99);
        }
        return pos;
    }

    public static void reset() {
        pearlRedirecting = false;
        pearlExpMode = false;
        pearlExpDropDetected = false;
        pearlWindDelay = 0;
        pearlSimTick = 0;
        pearlSpawnPos = null;
        pearlInitialVel = null;
        pearlSavedYaw = 0f;
        pearlThrown = false;
        pearlCatchTimer = 0;
        pearlReturnSlot = -1;
        pearlExpWait = 0;
        holdPending = false;
        rethrowing = false;
        cameraLocked = false;
        isPearlCatchFire = false;
    }

    public static boolean isPearlCatchFire() { return isPearlCatchFire; }
    public static void setPearlCatchFire(boolean v) { isPearlCatchFire = v; }
}
