package thatzritesh.feature;

import thatzritesh.config.ModConfig;
import thatzritesh.mixin.InventoryAccessor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class Pearl {
    private static boolean pearlThrown = false;
    private static float pearlSavedYaw = 0f;
    private static int pearlWindDelay = 0;
    private static boolean pearlRedirecting = false;
    private static boolean pearlExpMode = false;
    private static boolean pearlExpDropDetected = false;
    private static Vec3d pearlSpawnPos = null;
    private static Vec3d pearlInitialVel = null;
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
    private static Hand holdHand = Hand.MAIN_HAND;
    private static int holdTicks = 0;
    private static boolean rethrowing = false;
    static boolean cameraLocked = false;
    static boolean isPearlCatchFire = false;

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        if (p == null) return;
        ModConfig cfg = ModConfig.get();
        InventoryAccessor inv = (InventoryAccessor) p.getInventory();

        tickHold(client, p);

        if (pearlThrown && --pearlCatchTimer <= 0) {
            pearlThrown = false;
            int slot = Combat.findItem(p, "wind_charge");
            boolean offhand = slot == -1 && p.getOffHandStack().isOf(Items.WIND_CHARGE);
            if ((slot != -1 || offhand) && cameraLocked) {
                WindCharge.setWindSlot(offhand ? -1 : slot);
                WindCharge.setWindReturnSlot(pearlReturnSlot);
                if (!offhand) {
                    inv.setSelectedSlot(slot);
                    client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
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
                Vec3d eyePos = p.getEyePos();

                if (!pearlExpDropDetected) {
                    Vec3d catchTarget = null;
                    for (int t = 1; t <= 5; t++) {
                        Vec3d simPos = simulatePearlPos(pearlSpawnPos, pearlInitialVel, t);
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
                        Vec3d biasedTarget;
                        if (!p.isSprinting()) {
                            biasedTarget = catchTarget.add(0.0, 0.05, 0.0);
                        } else {
                            biasedTarget = catchTarget.add(0.0, 0.08, 0.0);
                        }
                        Vec3d dir = biasedTarget.subtract(eyePos).normalize();
                        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
                        float pitch = (float) Math.toDegrees(-Math.asin(dir.y));

                        float correctedPitch;
                        if (!p.isSprinting() && p.isGliding()) {
                            if (!(p.getPitch() < -75.0F)) {
                                if (p.isSneaking()) {
                                    correctedPitch = pitch + 4.0F;
                                } else if (p.getVelocity().y > 0.0F) {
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
                        if (p.getPitch() > SHALLOW_PITCH) {
                            Float ip = interceptPitch(p, eyePos);
                            if (ip != null) correctedPitch = ip;
                            correctedPitch += SHALLOW_LOWER_MIN + (float) (Math.random() * (SHALLOW_LOWER_MAX - SHALLOW_LOWER_MIN));
                            correctedPitch = Math.min(correctedPitch, 90.0F);
                        }
                        if (cfg.smoothSnap()) {
                            // Glide onto the pearl; the wind charge waits below until the view is there.
                            Misc.SmoothAim.aimAngles(null, correctedPitch, true);
                        } else {
                            p.setPitch(correctedPitch);
                            if (client.getNetworkHandler() != null) {
                                client.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                                        p.getYaw(), correctedPitch, p.isOnGround(), false));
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
                    boolean offhand = slot == -1 && p.getOffHandStack().isOf(Items.WIND_CHARGE);
                    if (slot != -1 || offhand) {
                        if (!offhand) {
                            inv.setSelectedSlot(slot);
                            if (client.getNetworkHandler() != null)
                                client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
                        }
                        WindCharge.setWindSlot(offhand ? -1 : slot);
                        WindCharge.setWindReturnSlot(pearlReturnSlot);
                        isPearlCatchFire = true;
                        WindCharge.fireWindCharge(client);
                    }
                }
            } else {
                p.setPitch(-90f);
                p.setYaw(pearlSavedYaw);
                if (client.getNetworkHandler() != null) {
                    client.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                            pearlSavedYaw, -90f, p.isOnGround(), false));
                }
                if (pearlWindDelay > 0) {
                    pearlWindDelay--;
                } else {
                    pearlRedirecting = false;
                    int slot = Combat.findItem(p, "wind_charge");
                    boolean offhand = slot == -1 && p.getOffHandStack().isOf(Items.WIND_CHARGE);
                    if (slot != -1 || offhand) {
                        if (!offhand) {
                            inv.setSelectedSlot(slot);
                            if (client.getNetworkHandler() != null)
                                client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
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
            p.setPitch(-90.0F);
    }

    /** A wind charge stack (hotbar or off-hand) to check the cooldown on, or null if you have none. */
    private static ItemStack windStack(ClientPlayerEntity p) {
        if (p.getOffHandStack().isOf(Items.WIND_CHARGE)) return p.getOffHandStack();
        int slot = Combat.findItem(p, "wind_charge");
        return slot == -1 ? null : p.getInventory().getStack(slot);
    }

    /**
     * Called when you try to throw a pearl. If Pearl Catch is on and your wind charges are on cooldown, the throw is
     * held back (returns true = cancel it) and thrown for you as soon as the cooldown ends, so the catch always has
     * a wind charge ready.
     */
    public static boolean shouldHoldThrow(ClientPlayerEntity p, Hand hand) {
        ModConfig cfg = ModConfig.get();
        if (rethrowing || !cfg.pearlCatch.enabled) return false;
        if (holdPending) return true; // already waiting, ignore repeat clicks
        ItemStack wind = windStack(p);
        if (wind == null || !p.getItemCooldownManager().isCoolingDown(wind)) return false;
        holdPending = true;
        holdHand = hand;
        holdTicks = 0;
        return true;
    }

    private static void tickHold(MinecraftClient client, ClientPlayerEntity p) {
        if (!holdPending) return;
        ItemStack held = p.getStackInHand(holdHand);
        ItemStack wind = windStack(p);
        boolean stillWaiting = wind != null && p.getItemCooldownManager().isCoolingDown(wind);
        if (!held.isOf(Items.ENDER_PEARL) || ++holdTicks > HOLD_MAX_TICKS) {
            holdPending = false; // switched away or waited too long
            return;
        }
        if (stillWaiting) return;
        holdPending = false;
        rethrowing = true;
        try {
            client.interactionManager.interactItem(p, holdHand);
        } finally {
            rethrowing = false;
        }
        p.swingHand(holdHand);
    }

    public static void onPearlThrown(ClientPlayerEntity player) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.pearlCatch.enabled || !WindCharge.hasWindCharge(player)) return;
        InventoryAccessor inv = (InventoryAccessor) player.getInventory();
        pearlReturnSlot = inv.getSelectedSlot();
        pearlSavedYaw = player.getYaw();
        pearlRedirecting = true;
        if (cfg.pearlCatch.experimental && player.getPitch() > -80.0F) {
            pearlExpMode = true;
            pearlExpDropDetected = false;
            pearlSimTick = 0;
            pearlSpawnPos = player.getEyePos();
            Vec3d look = player.getRotationVec(1.0F);
            Vec3d playerVel = player.getVelocity();
            pearlInitialVel = look.multiply(1.5).add(playerVel);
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
                    || player.getOffHandStack().isOf(Items.WIND_CHARGE);
            if (hasWindCharge && player.getPitch() <= -60.0F) {
                player.setPitch(-90.0F);
                cameraLocked = true;
            }
        }
    }

    /** Turn to a pitch: glides with Smooth Snap on, otherwise jumps there and tells the server. */
    static void turnPitch(MinecraftClient client, ClientPlayerEntity p, float pitch) {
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
    private static Float interceptPitch(ClientPlayerEntity p, Vec3d eye) {
        if (pearlSpawnPos == null || pearlInitialVel == null) return null;
        Vec3d v = p.getVelocity();
        double bestErr = Double.MAX_VALUE;
        Vec3d bestR = null;
        for (int t = 2; t <= 10; t++) {
            Vec3d r = simulatePearlPos(pearlSpawnPos, pearlInitialVel, t).subtract(eye.add(v.multiply(t)));
            double err = Math.abs(r.length() - 1.5 * (t - 1));
            if (err < bestErr) { bestErr = err; bestR = r; }
        }
        if (bestR == null || bestErr > 1.0 || bestR.length() < 0.5) return null;
        Vec3d d = bestR.normalize();
        return (float) Math.toDegrees(-Math.asin(d.y));
    }


    private static Vec3d simulatePearlPos(Vec3d spawnPos, Vec3d initialVel, int ticksAfterSpawn) {
        Vec3d pos = spawnPos;
        Vec3d vel = initialVel;
        for (int i = 0; i < ticksAfterSpawn; i++) {
            pos = pos.add(vel);
            vel = vel.add(0, -0.03, 0).multiply(0.99);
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
