package thatzritesh.feature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.GameMode;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import thatzritesh.config.ModConfig;
import thatzritesh.mixin.InventoryAccessor;

/** Everything in the "Misc" config category. */
@Environment(EnvType.CLIENT)
public class Misc {
    // ---------------------------------------------------------------- Air Pots

    private static boolean airPotThrown = false;
    private static int airPotWindDelay = 0;

    public static void tick(MinecraftClient client) {
        if (airPotThrown && --airPotWindDelay <= 0) {
            airPotThrown = false;
            fireAirPotWindCharge(client);
        }
    }

    public static void onSplashPotThrown(ClientPlayerEntity player) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.airPotsEnabled) return;
        if (player.isOnGround()) return;
        airPotThrown = true;
        airPotWindDelay = 2;
    }

    private static void fireAirPotWindCharge(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        if (p == null) return;
        if (p.getOffHandStack().isOf(Items.WIND_CHARGE)) {
            client.interactionManager.interactItem(p, Hand.OFF_HAND);
            p.swingHand(Hand.OFF_HAND);
            return;
        }
        int slot = Combat.findItem(p, "wind_charge");
        if (slot == -1) return;
        InventoryAccessor inv = (InventoryAccessor) p.getInventory();
        int returnSlot = inv.getSelectedSlot();
        inv.setSelectedSlot(slot);
        client.interactionManager.interactItem(p, Hand.MAIN_HAND);
        p.swingHand(Hand.MAIN_HAND);
        client.execute(() -> inv.setSelectedSlot(returnSlot));
    }

    public static void reset() {
        airPotThrown = false;
        airPotWindDelay = 0;
    }

    // ---------------------------------------------------------------- Life Saver

    /**
     * Auto MLG (Life Saver). Press the arm key; while armed, the next fall that would hurt makes the mod pick the safest MLG item in
     * your hotbar (or off-hand) for the exact spot you are about to land on, snap the camera onto that spot, use the item,
     * and swap back.
     *
     * Every item gets "safe points" for this landing (see score). The highest score is used. An item scores -1 (never used)
     * when it cannot work here, e.g. water in the Nether, or normal vines with no wall next to the landing.
     *
     * Snapping: always smooth. The camera glides onto the landing spot while you fall (using SmoothAim, the same
     * smoothing as Aim Assist), the item is used once the view is on target, and the camera glides back afterwards.
     *
     * Water bucket: after you land in the water it placed, the empty bucket is used on that water again to pick it up.
     * Wind charge: thrown straight down just before landing; the burst pushes you up and cancels the fall.
     */
    @Environment(EnvType.CLIENT)
    public static class AutoMlg {

        /** Feet-to-ground distance at which blocks and water are placed. Block reach is 4.5 from the eyes (1.62 up). */
        private static final double PLACE_HEIGHT = 2.7;
        private static final double WIND_MAX_HEIGHT = 9.0;
        /** The burst only pushes (and so only cancels the fall) while the feet are inside its ~2.4 block radius. */
        private static final double WIND_WIN_MIN = 0.4;
        private static final double WIND_WIN_MAX = 2.1;
        private static final double TERMINAL_FALL = 3.92;
        /** Placement is retried (next tick) this many times if the block did not go down. */
        private static final int PLACE_MAX_TRIES = 3;
        /** Ticks to wait before swapping the slot and view back. */
        private static final int RESTORE_TICKS = 3;
        /** Fall damage starts above 3 blocks; arm only reacts if the fall would reach this. */
        private static final double DAMAGE_FALL = 3.5;
        /** How far down we look for the landing spot. */
        private static final double SCAN_DEPTH = 28.0;
        /** View counts as on target within this many degrees. */
        private static final float AIM_TOLERANCE = 4.0F;
        /** Water pickup: give up after this many ticks, or this many right-clicks. */
        private static final int PICKUP_TIMEOUT = 50;
        private static final int PICKUP_MAX_TRIES = 3;
        /** Index used for the off-hand in the item search. */
        private static final int OFFHAND = 9;

        private static boolean armed = false;

        // The aim-and-use session
        private static boolean aiming = false;
        private static int plannedSlot = -1;
        private static int origSlot = -1;
        private static float origYaw = 0f;
        private static float origPitch = 0f;
        private static int placeTries = 0;

        // After the item was used
        private static int restoreDelay = 0;

        // Water pickup
        private static boolean pickupPending = false;
        private static BlockPos pickupWater = null;
        private static Hand pickupHand = Hand.MAIN_HAND;
        private static int pickupTicks = 0;
        private static int pickupTries = 0;
        private static int pickupAimTicks = 0;

        public static void toggleArm(MinecraftClient client) {
            ModConfig cfg = ModConfig.get();
            if (!cfg.lifeSaver.enabled) return;
            armed = !armed;
            if (!armed && aiming && client.player != null) abortAim(client, client.player);
            message(client, armed ? "ARMED" : "OFF", armed ? Formatting.GREEN : Formatting.RED);
        }

        public static void reset() {
            armed = false;
            aiming = false;
            plannedSlot = -1;
            origSlot = -1;
            placeTries = 0;
            restoreDelay = 0;
            pickupPending = false;
            pickupWater = null;
            pickupTicks = 0;
            pickupTries = 0;
            pickupAimTicks = 0;
            SmoothAim.release();
        }

        public static void tick(MinecraftClient client) {
            ClientPlayerEntity p = client.player;
            if (p == null || client.world == null || client.interactionManager == null
                    || client.getNetworkHandler() == null) return;
            ModConfig cfg = ModConfig.get();

            if (pickupPending) {
                tickPickup(client, p, cfg);
                return;
            }

            // Adventure mode cannot place blocks or buckets, so do nothing there.
            if (client.interactionManager.getCurrentGameMode() == GameMode.ADVENTURE) {
                if (aiming) abortAim(client, p);
                return;
            }

            if (restoreDelay > 0 && --restoreDelay == 0) {
                finishRestore(client, p, cfg, false);
            }

            if (aiming && !armed) {
                abortAim(client, p);
                return;
            }
            if (!armed || !cfg.lifeSaver.enabled) return;
            if (restoreDelay > 0) return;

            if (p.isOnGround() || p.isTouchingWater() || p.isClimbing() || p.isGliding()
                    || p.getAbilities().flying) {
                if (aiming) abortAim(client, p);
                return;
            }
            if (p.getVelocity().y > -0.3) {
                if (aiming) abortAim(client, p);
                return;
            }

            // Where do we land?
            Vec3d from = new Vec3d(p.getX(), p.getY(), p.getZ());
            BlockHitResult hit = client.world.raycast(new RaycastContext(from, from.subtract(0, SCAN_DEPTH, 0),
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.ANY, p));
            if (hit.getType() != HitResult.Type.BLOCK) {
                if (aiming) abortAim(client, p);
                return;
            }

            BlockPos ground = hit.getBlockPos();
            FluidState fluid = client.world.getFluidState(ground);
            if (fluid.isIn(FluidTags.WATER)) { // already landing in water, nothing to do
                if (aiming) abortAim(client, p);
                return;
            }

            double dist = from.y - hit.getPos().y;
            if (p.fallDistance + dist < DAMAGE_FALL) { // this fall will not hurt, stay armed
                if (aiming) abortAim(client, p);
                return;
            }

            BlockPos air = ground.up();
            int bestSlot = -1;
            int bestScore = -1;
            for (int i = 0; i <= OFFHAND; i++) {
                int s = score(client, cfg, stackAt(p, i), air);
                if (s > bestScore) { bestScore = s; bestSlot = i; }
            }

            double fall = -p.getVelocity().y;
            // Start turning early enough that the camera is there by the time we fire.
            double aimStart = fireHeight(stackAt(p, bestSlot), fall) + Math.max(5.0, fall * 4.5);
            if (!aiming && bestSlot == -1) {
                if (dist <= PLACE_HEIGHT) {
                    armed = false;
                }
                return;
            }
            if (bestSlot == -1) { // item vanished mid-aim
                abortAim(client, p);
                armed = false;
                return;
            }

            ItemStack item = stackAt(p, bestSlot);
            double fireAt = fireHeight(item, fall);
            if (!aiming && dist > Math.max(aimStart, fireAt)) return;

            if (!aiming) {
                beginAim(client, p, bestSlot);
                placeTries = 0;
            } else {
                if (bestSlot != plannedSlot) switchTo(client, p, bestSlot);
            }

            aimAt(client, p, item, ground, air);

            if (dist > fireAt) return;
            if (item.isOf(Items.WIND_CHARGE) && !windFireNow(dist, Math.max(fall, 0.0))) return;
            // Wait for the camera, unless we are about to land.
            boolean onTarget = SmoothAim.reached(p, AIM_TOLERANCE) || dist <= 1.0;
            if (!onTarget) return;

            use(client, p, cfg, bestSlot, item, ground, air, dist);
        }

        // ------------------------------------------------------------------ aim and use

        private static void beginAim(MinecraftClient client, ClientPlayerEntity p, int slot) {
            InventoryAccessor inv = (InventoryAccessor) p.getInventory();
            aiming = true;
            origSlot = inv.getSelectedSlot();
            origYaw = p.getYaw();
            origPitch = p.getPitch();
            SpearCombo.releaseEngageKey();
            switchTo(client, p, slot);
        }

        private static void switchTo(MinecraftClient client, ClientPlayerEntity p, int slot) {
            plannedSlot = slot;
            if (slot != OFFHAND && ((InventoryAccessor) p.getInventory()).getSelectedSlot() != slot) {
                selectSlot(client, p, slot);
            }
        }

        /** Snap the camera straight down (yaw stays as it is). */
        private static void aimAt(MinecraftClient client, ClientPlayerEntity p, ItemStack item, BlockPos ground, BlockPos air) {
            SmoothAim.aimAngles(null, 90f, false);
        }

        private static void use(MinecraftClient client, ClientPlayerEntity p, ModConfig cfg, int slot, ItemStack item,
                BlockPos ground, BlockPos air, double dist) {
            Hand hand = slot == OFFHAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
            boolean water = item.isOf(Items.WATER_BUCKET);

            if (water || item.isOf(Items.WIND_CHARGE)) {
                client.interactionManager.interactItem(p, hand);
            } else {
                BlockHitResult place = placementFor(client, p, item, ground, air);
                if (place != null) {
                    ActionResult r = client.interactionManager.interactBlock(p, hand, place);
                    // Block did not go down (e.g. it overlapped us): stay armed and try again next tick.
                    if (!r.isAccepted() && ++placeTries < PLACE_MAX_TRIES && dist > 0.2) return;
                }
            }
            p.swingHand(hand);

            aiming = false;
            armed = false; // one clutch per arm; press the key again for the next fall

            if (water && cfg.lifeSaver.bucketPickup && !p.getAbilities().creativeMode) {
                // Keep the bucket in hand and the camera on the spot; pick the water up once we are in it.
                pickupPending = true;
                pickupWater = air;
                pickupHand = hand;
                pickupTicks = 0;
                pickupTries = 0;
                pickupAimTicks = 0;
            } else {
                restoreDelay = RESTORE_TICKS;
            }
        }

        // ------------------------------------------------------------------ water pickup

        private static void tickPickup(MinecraftClient client, ClientPlayerEntity p, ModConfig cfg) {
            pickupTicks++;
            ItemStack held = p.getStackInHand(pickupHand);

            // Give the empty bucket a few ticks to show up after placing.
            if (held.isOf(Items.WATER_BUCKET)) {
                if (pickupTries > 0 || pickupTicks > 4) endPickup(client, p, cfg);
                return;
            }
            if (!held.isOf(Items.BUCKET) || pickupTicks > PICKUP_TIMEOUT || pickupTries >= PICKUP_MAX_TRIES) {
                endPickup(client, p, cfg);
                return;
            }

            // Wait until we are actually in the water (or standing on the landing spot).
            if (!(p.isTouchingWater() || p.isOnGround())) {
                // Keep the camera on the spot while we drop.
                BlockPos src = findWaterSource(client, p, pickupWater);
                if (src != null) trackWater(client, p, src);
                return;
            }

            BlockPos src = findWaterSource(client, p, pickupWater);
            if (src == null) { // water is gone or flowed away
                endPickup(client, p, cfg);
                return;
            }
            pickupWater = src;
            trackWater(client, p, src);

            boolean onTarget = SmoothAim.reached(p, AIM_TOLERANCE + 1.0F) || pickupAimTicks >= 3;
            if (!onTarget) {
                pickupAimTicks++;
                return;
            }
            client.interactionManager.interactItem(p, pickupHand);
            p.swingHand(pickupHand);
            pickupTries++;
            pickupAimTicks = 0;
        }

        private static void trackWater(MinecraftClient client, ClientPlayerEntity p, BlockPos src) {
            // Look straight down. Only turn toward the water if it is more than half a block off to the side.
            double dx = src.getX() + 0.5 - p.getX();
            double dz = src.getZ() + 0.5 - p.getZ();
            boolean offset = dx * dx + dz * dz > 0.36;
            if (offset) SmoothAim.aimPoint(new Vec3d(src.getX() + 0.5, src.getY() + 0.85, src.getZ() + 0.5), false);
            else SmoothAim.aimAngles(null, 90f, false);
        }

        /** The still water block we placed, or the nearest still water block next to it. */
        private static BlockPos findWaterSource(MinecraftClient client, ClientPlayerEntity p, BlockPos around) {
            if (around == null) return null;
            if (client.world.getFluidState(around).isOf(Fluids.WATER)) return around;
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        BlockPos q = around.add(dx, dy, dz);
                        if (!client.world.getFluidState(q).isOf(Fluids.WATER)) continue;
                        double d = p.squaredDistanceTo(q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5);
                        if (d < bestD) { bestD = d; best = q; }
                    }
                }
            }
            return best;
        }

        private static void endPickup(MinecraftClient client, ClientPlayerEntity p, ModConfig cfg) {
            pickupPending = false;
            pickupWater = null;
            pickupTicks = 0;
            pickupTries = 0;
            pickupAimTicks = 0;
            restoreDelay = 1;
        }

        // ------------------------------------------------------------------ restoring

        /** Swap back to the original slot. The camera only turns back if the MLG was cancelled. */
        private static void finishRestore(MinecraftClient client, ClientPlayerEntity p, ModConfig cfg, boolean restoreCamera) {
            if (origSlot != -1 && ((InventoryAccessor) p.getInventory()).getSelectedSlot() != origSlot) {
                selectSlot(client, p, origSlot);
            }
            if (restoreCamera) {
                SmoothAim.aimAngles(origYaw, origPitch, true);
            } else {
                // Finish the turn to straight down, then let go and stay there.
                SmoothAim.aimAngles(null, 90f, true);
            }
            origSlot = -1;
            plannedSlot = -1;
        }

        /** Stop aiming without using anything (we landed, the fall stopped, or the key was pressed again). */
        private static void abortAim(MinecraftClient client, ClientPlayerEntity p) {
            aiming = false;
            SmoothAim.release();
            finishRestore(client, p, ModConfig.get(), true);
        }

        // ------------------------------------------------------------------ scoring

        /** The stack at hotbar index 0-8, or the off-hand for index 9. */
        private static ItemStack stackAt(ClientPlayerEntity p, int i) {
            if (i < 0) return ItemStack.EMPTY;
            return i == OFFHAND ? p.getOffHandStack() : p.getInventory().getStack(i);
        }

        /** Feet-to-ground distance at which this item is used. */
        private static double fireHeight(ItemStack item, double fallSpeed) {
            if (item.isOf(Items.WIND_CHARGE)) {
                // The charge leaves the eyes at 1.5 + our own fall speed, so it reaches the ground after
                // (dist + 1.52) / (1.5 + f) ticks, while we keep falling f per tick. Solve for the throw height
                // that puts our feet just above the ground at that moment. Ticks are discrete, so also
                // add half a tick of fall to fire on the tick nearest to the ideal one.
                // This is only the gate: from here on windFireNow() simulates the throw tick by tick.
                return WIND_MAX_HEIGHT;
            }
            // Blocks: the faster the fall, the earlier we place (the window is only ~2 blocks tall and a fast fall
            // covers several blocks per tick). Water keeps the plain height because it is aimed by the look ray.
            if (item.isOf(Items.WATER_BUCKET)) return PLACE_HEIGHT;
            return PLACE_HEIGHT + MathHelper.clamp((fallSpeed - 1.5) * 0.45, 0.0, 0.9);
        }

        /**
         * Feet height above the ground at the moment the wind charge bursts, if it is thrown this tick from
         * {@code dist} blocks up while falling {@code f} blocks per tick. -1 = we land before it arrives.
         * The charge starts at the eyes and moves 1.5 + our fall speed per tick. We move after it each tick.
         */
        private static double windBurstFeet(double dist, double f) {
            double chargeY = dist + 1.62;
            double pv = 1.5 + f;
            double feet = dist;
            double fi = f;
            for (int k = 0; k < 14; k++) {
                chargeY -= pv;
                if (chargeY - 0.15 <= 0.0) return feet;
                feet -= fi;
                fi = Math.min((fi + 0.08) * 0.98, TERMINAL_FALL);
                if (feet <= 0.0) return -1.0;
            }
            return -1.0;
        }

        /**
         * Throw on the EARLIEST tick whose burst lands inside the push radius. The real burst comes 0 to 2 ticks
         * later than the simulation (server tick timing), so a higher burst leaves room for that; a burst after we
         * have already landed is what costs fall damage.
         */
        private static boolean windFireNow(double dist, double f) {
            double now = windBurstFeet(dist, f);
            if (now < 0.0) return true; // already too late for anything better
            if (now <= WIND_WIN_MAX) return true;
            double nextFall = Math.min((f + 0.08) * 0.98, TERMINAL_FALL);
            double nextDist = dist - f;
            double next = nextDist > 0.0 ? windBurstFeet(nextDist, nextFall) : -1.0;
            // Waiting would put us on the ground before the burst: throw now instead.
            return next < WIND_WIN_MIN;
        }

        /** Safe points for using this item on this landing. -1 = cannot be used here. */
        private static int score(MinecraftClient client, ModConfig cfg, ItemStack s, BlockPos air) {
            if (s.isEmpty()) return -1;
            if (s.isOf(Items.WATER_BUCKET)) {
                // Water evaporates in the Nether.
                return client.world.getRegistryKey() == World.NETHER ? -1 : 100;
            }
            if (s.isOf(Items.COBWEB)) return 90;
            if (s.isOf(Items.TWISTING_VINES)) return 85;
            if (s.isOf(Items.SLIME_BLOCK)) return 80;
            if (s.isOf(Items.VINE)) {
                // Normal vines only stick to the side of a block: needs a wall next to the landing column.
                return wallFace(client, air) != null ? 75 : -1;
            }
            if (s.isOf(Items.WIND_CHARGE)) return 70;
            if (s.isOf(Items.HAY_BLOCK)) return 60;
            if (s.isOf(Items.HONEY_BLOCK)) return 50;
            return -1;
        }

        private static BlockHitResult placementFor(MinecraftClient client, ClientPlayerEntity p, ItemStack item,
                BlockPos ground, BlockPos air) {
            if (item.isOf(Items.VINE)) return wallFace(client, air);
            // Click the point of the top face nearest to us, so the click is as short as it can be.
            double cx = MathHelper.clamp(p.getX(), ground.getX() + 0.1, ground.getX() + 0.9);
            double cz = MathHelper.clamp(p.getZ(), ground.getZ() + 0.1, ground.getZ() + 0.9);
            Vec3d top = new Vec3d(cx, ground.getY() + 1.0, cz);
            return new BlockHitResult(top, Direction.UP, ground, false);
        }

        /** A solid side face next to the landing air block that a vine can be attached to, or null. */
        private static BlockHitResult wallFace(MinecraftClient client, BlockPos air) {
            for (Direction d : Direction.Type.HORIZONTAL) {
                BlockPos n = air.offset(d);
                BlockState ns = client.world.getBlockState(n);
                if (ns.isSideSolidFullSquare(client.world, n, d.getOpposite())) {
                    Vec3d pos = new Vec3d(n.getX() + 0.5 - d.getOffsetX() * 0.5, air.getY() + 0.5,
                            n.getZ() + 0.5 - d.getOffsetZ() * 0.5);
                    return new BlockHitResult(pos, d.getOpposite(), n, false);
                }
            }
            return null;
        }

        // ------------------------------------------------------------------ helpers

        private static void selectSlot(MinecraftClient client, ClientPlayerEntity p, int slot) {
            ((InventoryAccessor) p.getInventory()).setSelectedSlot(slot);
            client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
        }

        private static void message(MinecraftClient client, String text, Formatting color) {
            if (client.player == null || !ModConfig.get().showActionBarMessages) return;
            client.player.sendMessage(Text.literal("Life Saver: ").append(Text.literal(text).formatted(color)), true);
        }
    }

    // ---------------------------------------------------------------- Snap Mode

    /**
     * Shared camera "snap" used by Pearl Catch and Auto MLG.
     *
     * Same idea as Aim Assist: every render frame the view moves a fraction of the way to the target, the step is quantised
     * to the real mouse sensitivity step (so it looks like mouse movement), and it is time based so it feels the same at
     * 60 or 300 fps. Snap Speed in the config controls how fast it closes the gap.
     *
     * A target is either fixed angles (yaw and/or pitch) or a world point. A point is re-aimed every frame, so the camera
     * keeps tracking it while you fall.
     */
    @Environment(EnvType.CLIENT)
    public static class SmoothAim {
        /** If nobody refreshes or releases a target for this long, drop it so the camera can never get stuck. */
        private static final long SAFETY_MS = 2500L;
        /** Hard cap on turn rate in degrees per second. */
        private static final float MAX_DEG_PER_SEC = 2400.0F;
        /** Closer than this to the target counts as there. */
        private static final float DONE_DEG = 0.25F;
        /** One-shot snaps let go of the camera as soon as they are this close, so you get control back quickly. */
        private static final float RELEASE_DEG = 2.0F;

        private static boolean hasYaw = false;
        private static boolean hasPitch = false;
        private static float targetYaw = 0.0F;
        private static float targetPitch = 0.0F;
        private static Vec3d targetPoint = null;
        private static boolean releaseOnReach = false;
        private static long lastStepMs = 0L;
        private static long lastSetMs = 0L;
        /** Snap speed, picked at random between 55 and 60 each time a new snap starts. */
        private static float speed = 57.0F;

        // ------------------------------------------------------------------ targets

        /** Turn to these angles. Pass null to leave that axis alone. */
        public static void aimAngles(Float yaw, Float pitch, boolean releaseWhenReached) {
            targetPoint = null;
            hasYaw = yaw != null;
            hasPitch = pitch != null;
            if (hasYaw) targetYaw = yaw;
            if (hasPitch) targetPitch = pitch;
            begin(releaseWhenReached);
        }

        /** Turn toward a point in the world and keep tracking it. */
        public static void aimPoint(Vec3d point, boolean releaseWhenReached) {
            targetPoint = point;
            hasYaw = true;
            hasPitch = true;
            begin(releaseWhenReached);
        }

        private static void begin(boolean releaseWhenReached) {
            releaseOnReach = releaseWhenReached;
            long now = System.currentTimeMillis();
            if (!isActiveRaw()) {
                lastStepMs = 0L;
                speed = 55.0F + (float) (Math.random() * 5.0);
            }
            lastSetMs = now;
        }

        public static void release() {
            hasYaw = false;
            hasPitch = false;
            targetPoint = null;
            releaseOnReach = false;
            lastStepMs = 0L;
        }

        private static boolean isActiveRaw() {
            return hasYaw || hasPitch;
        }

        public static boolean isActive() {
            return isActiveRaw();
        }

        // ------------------------------------------------------------------ queries

        /** True when the view is within tolDeg of the current target (or there is no target). */
        public static boolean reached(ClientPlayerEntity p, float tolDeg) {
            if (!isActiveRaw() || p == null) return true;
            float[] want = wanted(p);
            if (hasYaw && !Float.isNaN(want[0])
                    && Math.abs(MathHelper.wrapDegrees(want[0] - p.getYaw())) > tolDeg) return false;
            if (hasPitch && Math.abs(want[1] - p.getPitch()) > tolDeg) return false;
            return true;
        }

        /** {yaw, pitch} the camera should have right now. yaw is NaN when it should stay where it is. */
        private static float[] wanted(ClientPlayerEntity p) {
            if (targetPoint == null) return new float[] { targetYaw, targetPitch };
            float[] a = anglesTo(p, targetPoint);
            return a;
        }

        /** {yaw, pitch} from the player's eyes to a point. yaw is NaN when the point is straight above or below. */
        public static float[] anglesTo(ClientPlayerEntity p, Vec3d point) {
            Vec3d eye = p.getEyePos();
            double dx = point.x - eye.x;
            double dy = point.y - eye.y;
            double dz = point.z - eye.z;
            double flat = Math.sqrt(dx * dx + dz * dz);
            float yaw = flat < 0.05 ? Float.NaN : (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.max(flat, 1.0E-4)));
            return new float[] { yaw, MathHelper.clamp(pitch, -90.0F, 90.0F) };
        }

        // ------------------------------------------------------------------ stepping

        /**
         * Move the camera one step. Call every render frame and every tick (it is time based, so extra calls are fine).
         * Returns true if a target is active, so the caller can keep Aim Assist from fighting it.
         */
        public static boolean step(ClientPlayerEntity p, MinecraftClient client) {
            if (!isActiveRaw() || p == null) return false;
            long now = System.currentTimeMillis();
            if (now - lastSetMs > SAFETY_MS) {
                release();
                return false;
            }

            ModConfig cfg = ModConfig.get();
            float dt = lastStepMs == 0L ? 0.016F : (now - lastStepMs) / 1000.0F;
            dt = MathHelper.clamp(dt, 0.001F, 0.1F);
            lastStepMs = now;

            float[] want = wanted(p);
            float yaw = p.getYaw();
            float pitch = p.getPitch();
            float yawDiff = (hasYaw && !Float.isNaN(want[0])) ? MathHelper.wrapDegrees(want[0] - yaw) : 0.0F;
            float pitchDiff = hasPitch ? want[1] - pitch : 0.0F;

            // Exponential approach, same shape as Aim Assist's smoothing, but scaled by real time.
            float k = speed * 0.5F;
            float alpha = 1.0F - (float) Math.exp(-k * dt);
            float maxStep = MAX_DEG_PER_SEC * dt;
            float yawStep = MathHelper.clamp(yawDiff * alpha, -maxStep, maxStep);
            float pitchStep = MathHelper.clamp(pitchDiff * alpha, -maxStep, maxStep);

            // Tiny remaining gaps are closed outright so it never crawls.
            if (Math.abs(yawDiff) < DONE_DEG) yawStep = yawDiff;
            if (Math.abs(pitchDiff) < DONE_DEG) pitchStep = pitchDiff;

            // Quantise to the real mouse step, like Aim Assist's GCD rounding, but only for the bigger moves.
            float gcd = mouseStep(client);
            if (gcd > 0.001F) {
                if (Math.abs(yawDiff) >= DONE_DEG && Math.abs(yawStep) >= gcd) yawStep = Math.round(yawStep / gcd) * gcd;
                if (Math.abs(pitchDiff) >= DONE_DEG && Math.abs(pitchStep) >= gcd) pitchStep = Math.round(pitchStep / gcd) * gcd;
            }

            if (yawStep != 0.0F) p.setYaw(yaw + yawStep);
            if (pitchStep != 0.0F) p.setPitch(MathHelper.clamp(pitch + pitchStep, -90.0F, 90.0F));

            if (releaseOnReach && Math.abs(yawDiff - yawStep) < RELEASE_DEG && Math.abs(pitchDiff - pitchStep) < RELEASE_DEG) {
                release();
            }
            return true;
        }

        /** Smallest turn the real mouse can make at the player's sensitivity setting (degrees). */
        private static float mouseStep(MinecraftClient client) {
            double sens = client.options.getMouseSensitivity().getValue();
            double f = sens * 0.6 + 0.2;
            return (float) (f * f * f * 8.0 * 0.15);
        }

        // ------------------------------------------------------------------ instant fallback

        /** Instant turn plus a look packet. Used when Smooth Snap is off. Pass null to leave an axis alone. */
        public static void setNow(MinecraftClient client, ClientPlayerEntity p, Float yaw, Float pitch) {
            if (yaw != null) p.setYaw(yaw);
            if (pitch != null) p.setPitch(MathHelper.clamp(pitch, -90.0F, 90.0F));
            if (client.getNetworkHandler() != null) {
                client.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                        p.getYaw(), p.getPitch(), p.isOnGround(), false));
            }
        }
    }

    // ---------------------------------------------------------------- Pearl / Landing Highlights

    /**
     * Landing preview (Misc: "Highlight Pearl" and "Highlight Landing" are separate toggles).
     * Pearl block (default pink): where an opponent's pearl will hit.
     * Landing block (default orange): where an airborne opponent will land.
     * Both colours are picked in the ModMenu config (Misc tab).
     * Everything is recalculated every 2 ticks and drawn every frame.
     * The landing block disappears the moment the opponent lands, and plain jumps never show one (only drops of
     * about 2+ blocks, or launches like a wind charge). The pearl block stays for 3 seconds after the pearl hits.
     */
    @Environment(EnvType.CLIENT)
    public static class LandingPreview {
        private static final int UPDATE_INTERVAL_TICKS = 2;
        private static final int MAX_SIM_TICKS = 150;
        private static final float LINE_WIDTH = 2.0f;
        private static final double MAX_OPPONENT_DISTANCE_SQ = 64.0 * 64.0;
        private static final int MAX_OPPONENT_SIMS = 8;

        private static volatile List<BlockPos> opponentPearlBlocks = List.of();
        private static volatile List<BlockPos> opponentLandingBlocks = List.of();
        private static int tickCounter = 0;
        private static long nowTick = 0;

        private static final int LINGER_TICKS = 60; // 3 seconds
        // A plain jump rises ~1.25 blocks and lands back where it started; anything that drops less than this is a jump
        private static final double JUMP_DROP_LIMIT = 1.6;

        // A highlighted block. expiry < 0 means still active (opponent / pearl still in the air)
        private static final class Sticky {
            BlockPos pos;
            long expiry = -1;
            Sticky(BlockPos pos) { this.pos = pos; }
        }
        private static final Map<Integer, Sticky> pearlStickies = new HashMap<>();   // key: pearl entity id
        private static final Map<Integer, Sticky> landingStickies = new HashMap<>(); // key: player entity id

        // Last tick position of every other player, used to estimate their velocity
        private static final Map<Integer, Vec3d> prevPositions = new HashMap<>();
        private static final Map<Integer, Vec3d> velocities = new HashMap<>();

        // Called every game tick from Coordinator.tick
        public static void tick(MinecraftClient client) {
            ClientPlayerEntity p = client.player;
            ModConfig cfg = ModConfig.get();
            boolean showPearl = cfg.pearlHighlight.enabled;
            boolean showLanding = cfg.landingHighlight.enabled;
            if (p == null || client.world == null || (!showPearl && !showLanding)) {
                reset();
                return;
            }

            // Velocity of other players is not reliable on the client, so track it ourselves (every tick)
            if (showLanding) {
                trackOpponents(client, p);
                // every tick, so the block goes away right when he lands instead of up to 2 ticks later
                if (dropLandedOpponents(client, p)) opponentLandingBlocks = collect(landingStickies);
            }

            nowTick++;
            if (tickCounter++ % UPDATE_INTERVAL_TICKS != 0) return;

            if (showPearl) updateOpponentPearls(client, p); else pearlStickies.clear();
            if (showLanding) updateOpponentLandings(client, p); else landingStickies.clear();
            opponentPearlBlocks = collect(pearlStickies);
            opponentLandingBlocks = collect(landingStickies);
        }

        public static void reset() {
            opponentPearlBlocks = List.of();
            opponentLandingBlocks = List.of();
            prevPositions.clear();
            velocities.clear();
            pearlStickies.clear();
            landingStickies.clear();
            tickCounter = 0;
            nowTick = 0;
        }

        // Drops expired entries and returns the blocks that should currently be drawn
        private static List<BlockPos> collect(Map<Integer, Sticky> map) {
            map.values().removeIf(st -> st.expiry >= 0 && st.expiry <= nowTick);
            List<BlockPos> out = new ArrayList<>(map.size());
            for (Sticky st : map.values()) out.add(st.pos);
            return out;
        }

        private static void startLinger(Sticky st) {
            if (st.expiry < 0) st.expiry = nowTick + LINGER_TICKS;
        }

        private static boolean isAirborne(PlayerEntity p) {
            return !p.isOnGround()
                    && !p.isGliding()
                    && !p.isTouchingWater()
                    && !p.isClimbing()
                    && !p.isSpectator()
                    && !p.getAbilities().flying;
        }

        private static void trackOpponents(MinecraftClient client, ClientPlayerEntity me) {
            Map<Integer, Vec3d> seen = new HashMap<>();
            for (PlayerEntity other : client.world.getPlayers()) {
                if (other == me) continue;
                Vec3d now = new Vec3d(other.getX(), other.getY(), other.getZ());
                Vec3d before = prevPositions.get(other.getId());
                if (before != null) velocities.put(other.getId(), now.subtract(before));
                seen.put(other.getId(), now);
            }
            prevPositions.clear();
            prevPositions.putAll(seen);
            velocities.keySet().retainAll(seen.keySet());
        }

        // ---- Opponent pearls (pink) ----

        private static void updateOpponentPearls(MinecraftClient client, ClientPlayerEntity me) {
            java.util.Set<Integer> alive = new java.util.HashSet<>();
            int sims = 0;
            for (Entity e : client.world.getEntities()) {
                if (sims >= MAX_OPPONENT_SIMS) break;
                if (!(e instanceof EnderPearlEntity pearl)) continue;
                Entity owner = pearl.getOwner();
                if (!(owner instanceof PlayerEntity) || owner == me) continue;
                if (me.squaredDistanceTo(pearl) > MAX_OPPONENT_DISTANCE_SQ) continue;
                sims++;
                BlockPos hit = simulatePearl(client, pearl);
                if (hit == null) continue;
                alive.add(pearl.getId());
                Sticky st = pearlStickies.get(pearl.getId());
                if (st == null) pearlStickies.put(pearl.getId(), new Sticky(hit));
                else { st.pos = hit; st.expiry = -1; }
            }
            // pearl is gone (it hit something): keep the block for 3 more seconds
            for (Map.Entry<Integer, Sticky> en : pearlStickies.entrySet()) {
                if (!alive.contains(en.getKey())) startLinger(en.getValue());
            }
        }

        private static BlockPos simulatePearl(MinecraftClient client, EnderPearlEntity mine) {
            Vec3d pos = new Vec3d(mine.getX(), mine.getY(), mine.getZ());
            Vec3d vel = mine.getVelocity();
            int minY = client.world.getBottomY() - 16;

            for (int i = 0; i < MAX_SIM_TICKS; i++) {
                Vec3d next = pos.add(vel);
                BlockHitResult hit = client.world.raycast(new RaycastContext(
                        pos, next,
                        RaycastContext.ShapeType.COLLIDER,
                        RaycastContext.FluidHandling.NONE, mine));
                if (hit.getType() != HitResult.Type.MISS) return hit.getBlockPos();
                pos = next;
                // vanilla thrown projectile: drag first, then gravity
                vel = vel.multiply(0.99).add(0.0, -0.03, 0.0);
                if (pos.y < minY) return null;
            }
            return null;
        }

        // ---- Opponent landing (orange) ----

        /** Removes the landing block of every opponent who is no longer airborne. Returns true if any was removed. */
        private static boolean dropLandedOpponents(MinecraftClient client, ClientPlayerEntity me) {
            if (landingStickies.isEmpty()) return false;
            boolean changed = false;
            for (PlayerEntity other : client.world.getPlayers()) {
                if (other == me) continue;
                if (!isAirborne(other) && landingStickies.remove(other.getId()) != null) changed = true;
            }
            return changed;
        }

        /** How far the opponent still rises before gravity turns him around (vanilla: y += vy, vy = (vy - 0.08) * 0.98). */
        private static double remainingRise(double vy) {
            double rise = 0.0;
            double v = vy;
            for (int i = 0; i < 80 && v > 0.0; i++) {
                rise += v;
                v = (v - 0.08) * 0.98;
            }
            return rise;
        }

        private static void updateOpponentLandings(MinecraftClient client, ClientPlayerEntity me) {
            java.util.Set<Integer> airborneNow = new java.util.HashSet<>();
            int sims = 0;
            for (PlayerEntity other : client.world.getPlayers()) {
                if (other == me) continue;
                int id = other.getId();
                Sticky st = landingStickies.get(id);

                if (isAirborne(other)) {
                    if (sims >= MAX_OPPONENT_SIMS) continue;
                    if (me.squaredDistanceTo(other) > MAX_OPPONENT_DISTANCE_SQ) continue;
                    Vec3d vel = velocities.get(id);
                    if (vel == null) continue;
                    sims++;
                    BlockPos land = simulateLanding(client, other, other.getBoundingBox(), vel);
                    if (land == null) {
                        landingStickies.remove(id); // nowhere to land (void etc.)
                        continue;
                    }
                    // Jump filter: highest point of this flight vs where he lands. A jump lands back at its own level
                    // (~1.25 down from the peak), a real fall or launch comes down much further.
                    double peakFeetY = other.getY() + remainingRise(vel.y);
                    if (peakFeetY - (land.getY() + 1.0) <= JUMP_DROP_LIMIT) {
                        landingStickies.remove(id);
                        continue;
                    }
                    airborneNow.add(id);
                    if (st == null) landingStickies.put(id, new Sticky(land));
                    else { st.pos = land; st.expiry = -1; }
                } else if (st != null) {
                    landingStickies.remove(id); // landed: gone immediately
                }
            }
            // players who left the area / world
            landingStickies.entrySet().removeIf(en -> !airborneNow.contains(en.getKey())
                    && client.world.getEntityById(en.getKey()) == null);
        }

        private static BlockPos simulateLanding(MinecraftClient client, Entity p, Box box, Vec3d vel) {

            for (int i = 0; i < MAX_SIM_TICKS; i++) {
                double dx = vel.x;
                double dy = vel.y;
                double dz = vel.z;

                // vertical first, like vanilla
                double ay = collide(client, p, box, Direction.Axis.Y, dy);
                box = box.offset(0.0, ay, 0.0);
                if (dy < 0.0 && ay > dy + 1.0E-7) {
                    return blockUnder(client, box);
                }
                if (dy > 0.0 && ay < dy - 1.0E-7) dy = 0.0;

                // horizontal, larger axis first
                double ax;
                double az;
                if (Math.abs(dx) >= Math.abs(dz)) {
                    ax = collide(client, p, box, Direction.Axis.X, dx);
                    box = box.offset(ax, 0.0, 0.0);
                    az = collide(client, p, box, Direction.Axis.Z, dz);
                    box = box.offset(0.0, 0.0, az);
                } else {
                    az = collide(client, p, box, Direction.Axis.Z, dz);
                    box = box.offset(0.0, 0.0, az);
                    ax = collide(client, p, box, Direction.Axis.X, dx);
                    box = box.offset(ax, 0.0, 0.0);
                }
                if (Math.abs(ax - dx) > 1.0E-7) dx = 0.0;
                if (Math.abs(az - dz) > 1.0E-7) dz = 0.0;

                // vanilla air physics: gravity 0.08, vertical drag 0.98, horizontal drag 0.91
                vel = new Vec3d(dx * 0.91, (dy - 0.08) * 0.98, dz * 0.91);

                if (box.minY < client.world.getBottomY() - 16) return null;
            }
            return null;
        }

        private static double collide(MinecraftClient client, Entity e, Box box, Direction.Axis axis, double d) {
            if (d == 0.0) return 0.0;
            Box sweep = switch (axis) {
                case X -> box.stretch(d, 0.0, 0.0);
                case Y -> box.stretch(0.0, d, 0.0);
                case Z -> box.stretch(0.0, 0.0, d);
            };
            Iterable<VoxelShape> shapes = client.world.getBlockCollisions(e, sweep);
            return VoxelShapes.calculateMaxOffset(axis, box, shapes, d);
        }

        // The block you are standing on once the box has come to rest
        private static BlockPos blockUnder(MinecraftClient client, Box box) {
            double y = box.minY - 1.0E-3;
            double eps = 1.0E-4;
            double cx = (box.minX + box.maxX) / 2.0;
            double cz = (box.minZ + box.maxZ) / 2.0;

            BlockPos center = BlockPos.ofFloored(cx, y, cz);
            if (hasCollision(client, center)) return center;

            double[] xs = { box.minX + eps, box.maxX - eps };
            double[] zs = { box.minZ + eps, box.maxZ - eps };
            for (double x : xs) {
                for (double z : zs) {
                    BlockPos bp = BlockPos.ofFloored(x, y, z);
                    if (hasCollision(client, bp)) return bp;
                }
            }
            return center;
        }

        private static boolean hasCollision(MinecraftClient client, BlockPos pos) {
            BlockState state = client.world.getBlockState(pos);
            return !state.getCollisionShape(client.world, pos).isEmpty();
        }

        // ---- Rendering (every frame, uses the cached positions) ----

        public static void render(WorldRenderContext context) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.world == null || (!ModConfig.get().pearlHighlight.enabled && !ModConfig.get().landingHighlight.enabled)) return;

            List<BlockPos> pink = opponentPearlBlocks;
            List<BlockPos> orange = opponentLandingBlocks;
            if (pink.isEmpty() && orange.isEmpty()) return;

            MatrixStack matrices = context.matrices();
            Vec3d cam = context.worldState().cameraRenderState.pos;

            matrices.push();
            matrices.translate(-cam.x, -cam.y, -cam.z);
            ModConfig cfg = ModConfig.get();
            int pc = cfg.pearlHighlight.color & 0xFFFFFF;
            int lc = cfg.landingHighlight.color & 0xFFFFFF;
            float pr = ((pc >> 16) & 0xFF) / 255.0f, pg = ((pc >> 8) & 0xFF) / 255.0f, pb = (pc & 0xFF) / 255.0f;
            float lr = ((lc >> 16) & 0xFF) / 255.0f, lg = ((lc >> 8) & 0xFF) / 255.0f, lb = (lc & 0xFF) / 255.0f;
            for (BlockPos bp : pink) drawBlock(context, matrices, bp, pr, pg, pb, 0.003);
            for (BlockPos bp : orange) drawBlock(context, matrices, bp, lr, lg, lb, 0.005);
            matrices.pop();
        }

        private static void drawBlock(WorldRenderContext context, MatrixStack matrices, BlockPos pos,
                                      float r, float g, float b, double grow) {
            float x1 = (float) (pos.getX() - grow);
            float y1 = (float) (pos.getY() - grow);
            float z1 = (float) (pos.getZ() - grow);
            float x2 = (float) (pos.getX() + 1.0 + grow);
            float y2 = (float) (pos.getY() + 1.0 + grow);
            float z2 = (float) (pos.getZ() + 1.0 + grow);

            MatrixStack.Entry entry = matrices.peek();
            fillBox(entry.getPositionMatrix(),
                    context.consumers().getBuffer(RenderLayers.debugFilledBox()),
                    x1, y1, z1, x2, y2, z2, r, g, b, 0.35f);
            lineBox(entry,
                    context.consumers().getBuffer(RenderLayers.lines()),
                    x1, y1, z1, x2, y2, z2, r, g, b, 1.0f);
        }

        private static void quad(VertexConsumer c, Matrix4f m,
                                 float ax, float ay, float az, float bx, float by, float bz,
                                 float cx, float cy, float cz, float dx, float dy, float dz,
                                 float r, float g, float b, float a) {
            c.vertex(m, ax, ay, az).color(r, g, b, a);
            c.vertex(m, bx, by, bz).color(r, g, b, a);
            c.vertex(m, cx, cy, cz).color(r, g, b, a);
            c.vertex(m, dx, dy, dz).color(r, g, b, a);
        }

        private static void fillBox(Matrix4f m, VertexConsumer c,
                                    float x1, float y1, float z1, float x2, float y2, float z2,
                                    float r, float g, float b, float a) {
            quad(c, m, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, r, g, b, a); // -X
            quad(c, m, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, r, g, b, a); // +X
            quad(c, m, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r, g, b, a); // -Y
            quad(c, m, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, r, g, b, a); // +Y
            quad(c, m, x2, y1, z2, x2, y2, z2, x1, y2, z2, x1, y1, z2, r, g, b, a); // +Z
            quad(c, m, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, r, g, b, a); // -Z
        }

        private static void edge(VertexConsumer c, MatrixStack.Entry e,
                                 float x1, float y1, float z1, float x2, float y2, float z2,
                                 float r, float g, float b, float a) {
            float dx = x2 - x1;
            float dy = y2 - y1;
            float dz = z2 - z1;
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= len;
            dy /= len;
            dz /= len;
            c.vertex(e, x1, y1, z1).color(r, g, b, a).normal(e, dx, dy, dz).lineWidth(LINE_WIDTH);
            c.vertex(e, x2, y2, z2).color(r, g, b, a).normal(e, dx, dy, dz).lineWidth(LINE_WIDTH);
        }

        private static void lineBox(MatrixStack.Entry e, VertexConsumer c,
                                    float x1, float y1, float z1, float x2, float y2, float z2,
                                    float r, float g, float b, float a) {
            // bottom ring
            edge(c, e, x1, y1, z1, x2, y1, z1, r, g, b, a);
            edge(c, e, x2, y1, z1, x2, y1, z2, r, g, b, a);
            edge(c, e, x2, y1, z2, x1, y1, z2, r, g, b, a);
            edge(c, e, x1, y1, z2, x1, y1, z1, r, g, b, a);
            // top ring
            edge(c, e, x1, y2, z1, x2, y2, z1, r, g, b, a);
            edge(c, e, x2, y2, z1, x2, y2, z2, r, g, b, a);
            edge(c, e, x2, y2, z2, x1, y2, z2, r, g, b, a);
            edge(c, e, x1, y2, z2, x1, y2, z1, r, g, b, a);
            // verticals
            edge(c, e, x1, y1, z1, x1, y2, z1, r, g, b, a);
            edge(c, e, x2, y1, z1, x2, y2, z1, r, g, b, a);
            edge(c, e, x2, y1, z2, x2, y2, z2, r, g, b, a);
            edge(c, e, x1, y1, z2, x1, y2, z2, r, g, b, a);
        }
    }

    // ---------------------------------------------------------------- Quick Gear Up

    /**
     * Quick Gear Up.
     *
     * /bms misc record_inv_1 / _2 / _3 (record_inv = kit 1) -> saves every slot (empty ones too) for that kit
     * Gear Up 1/2/3 keybinds or /bms misc gearup_1 / _2 / _3 (gearup = kit 1) -> puts your items back where the record says,
     * using the best gear you currently have.
     *
     * Rules:
     *  - A recorded EMPTY slot is ignored. Whatever is in it stays. Nothing is ever cleared.
     *  - A recorded item that can't be found anywhere is skipped. That slot is left alone.
     *  - Armor slots pick the best piece you own for that slot (protection score), and any piece under 20%
     *    durability loses to a healthy one, so the second best gets chosen. If the record has an elytra on the
     *    chest, it puts the elytra back instead.
     *  - Only swap clicks (PICKUP, never a drop click). Items can't be thrown out.
     *  - Clicks per tick comes from the gearUpClicksPerTick setting (3 clicks = 1 move).
     */
    @Environment(EnvType.CLIENT)
    public static class GearUp {

        private static final float MIN_DURABILITY = 0.20F;
        private static final String FILE_NAME = "bettermaceswap_inventory.txt";

        // Slot index scheme (same as vanilla PlayerInventory):
        // 0-8 hotbar, 9-35 main inventory, 36 boots, 37 leggings, 38 chestplate, 39 helmet, 40 offhand
        private static final int SLOTS = 41;
        private static final EquipmentSlot[] ARMOR = {
                EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
        };

        private static final ArrayDeque<Integer> clickQueue = new ArrayDeque<>();
        private static boolean running = false;
        private static int delayLeft = 0;

        private static class Record {
            final String[] id = new String[SLOTS];
            final String[] ench = new String[SLOTS];
        }

        // ------------------------------------------------------------------
        // Record
        // ------------------------------------------------------------------

        public static void record(MinecraftClient client) {
            record(client, 1);
        }

        public static void record(MinecraftClient client, int kit) {
            ClientPlayerEntity p = client.player;
            if (p == null) return;

            List<String> lines = new ArrayList<>();
            lines.add("# Better Mace Swap inventory record v1");
            lines.add("# slot|item|enchants  (0-8 hotbar, 9-35 inventory, 36 boots, 37 leggings, 38 chestplate, 39 helmet, 40 offhand)");
            int count = 0;
            for (int i = 0; i < SLOTS; i++) {
                ItemStack s = getStack(p, i);
                if (s.isEmpty()) {
                    lines.add(i + "|empty");
                } else {
                    lines.add(i + "|" + itemId(s) + "|" + enchantSig(s));
                    count++;
                }
            }
            try {
                Files.write(file(kit), lines);
            } catch (IOException e) {
                msg(p, Text.literal("Failed to save inventory record").formatted(Formatting.RED), true);
                return;
            }
            msg(p, Text.literal("Recorded " + count + " items for Gear Up " + kit).formatted(Formatting.GREEN), false);
        }

        /** Kit 1 keeps the original file name so existing records still work. */
        private static Path file(int kit) {
            String name = kit == 1 ? FILE_NAME : "bettermaceswap_inventory_" + kit + ".txt";
            return FabricLoader.getInstance().getConfigDir().resolve(name);
        }

        private static Record load(int kit) {
            Path f = file(kit);
            if (!Files.exists(f)) return null;
            Record r = new Record();
            try {
                for (String line : Files.readAllLines(f)) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] parts = line.split("\\|", -1);
                    if (parts.length < 2) continue;
                    int idx;
                    try {
                        idx = Integer.parseInt(parts[0].trim());
                    } catch (NumberFormatException e) {
                        continue;
                    }
                    if (idx < 0 || idx >= SLOTS) continue;
                    if (parts[1].trim().equals("empty") || parts[1].isBlank()) {
                        r.id[idx] = null;
                    } else {
                        r.id[idx] = parts[1].trim();
                        r.ench[idx] = parts.length > 2 ? parts[2].trim() : "";
                    }
                }
            } catch (IOException e) {
                return null;
            }
            return r;
        }

        // ------------------------------------------------------------------
        // Restore (plan + execute)
        // ------------------------------------------------------------------

        public static void start(MinecraftClient client) {
            start(client, 1);
        }

        public static void start(MinecraftClient client, int kit) {
            ClientPlayerEntity p = client.player;
            if (p == null || client.interactionManager == null) return;
            if (running) return;
            if (p.currentScreenHandler != p.playerScreenHandler) {
                msg(p, "Gear Up " + kit + ": close the open container first", true);
                return;
            }

            Record rec = load(kit);
            if (rec == null) {
                msg(p, "Gear Up " + kit + ": no record found. Use /bms misc record_inv_" + kit + " first", true);
                return;
            }

            ItemStack[] cur = new ItemStack[SLOTS];
            for (int i = 0; i < SLOTS; i++) cur[i] = getStack(p, i).copy();

            List<int[]> moves = plan(rec, cur);
            if (moves.isEmpty()) {
                msg(p, "Gear Up " + kit + ": already set", false);
                return;
            }

            clickQueue.clear();
            for (int[] m : moves) {
                int a = screenSlot(m[0]);
                int b = screenSlot(m[1]);
                // pick up source, drop on destination (swaps if occupied), put leftover back on source
                clickQueue.add(a);
                clickQueue.add(b);
                clickQueue.add(a);
            }
            running = true;
            delayLeft = 0;
            msg(p, "Gear Up " + kit + ": " + moves.size() + (moves.size() == 1 ? " move" : " moves"), false);
        }

        /** Returns a list of {fromIndex, toIndex} swaps. Works on a simulated copy of the inventory. */
        private static List<int[]> plan(Record rec, ItemStack[] cur) {
            List<int[]> moves = new ArrayList<>();

            // --- Armor: best piece per slot ---
            for (int k = 0; k < 4; k++) {
                int dst = 36 + k;
                if (rec.id[dst] == null) continue; // recorded empty -> leave alone
                EquipmentSlot es = ARMOR[k];
                boolean wantElytra = rec.id[dst].contains("elytra");

                int best = -1;
                double bestScore = -1e9;
                for (int i = 0; i < SLOTS; i++) {
                    if (i >= 36 && i < 40 && i != dst) continue; // other armor slots can't hold this piece
                    ItemStack s = cur[i];
                    if (s.isEmpty()) continue;
                    double score;
                    if (wantElytra) {
                        if (!itemId(s).contains("elytra")) continue;
                        float d = durability(s);
                        score = d - (d < MIN_DURABILITY ? 1000.0 : 0.0);
                    } else {
                        if (!isArmorFor(s, es)) continue;
                        score = armorScore(s, es);
                    }
                    if (score > bestScore) {
                        bestScore = score;
                        best = i;
                    }
                }
                if (best == -1 || best == dst) continue;
                moves.add(new int[]{best, dst});
                swap(cur, best, dst);
            }

            // --- Everything else: put recorded items back in their slots ---
            for (int pass = 0; pass < 3; pass++) {
                boolean moved = false;
                for (int s = 0; s < SLOTS; s++) {
                    if (s >= 36 && s < 40) continue;      // armor done above
                    if (rec.id[s] == null) continue;       // recorded empty -> ignore, never clear
                    if (!cur[s].isEmpty() && itemId(cur[s]).equals(rec.id[s])) continue; // already there

                    int src = -1;
                    double bestScore = -1e9;
                    for (int c = 0; c < SLOTS; c++) {
                        if (c == s || (c >= 36 && c < 40)) continue;
                        if (cur[c].isEmpty() || !itemId(cur[c]).equals(rec.id[s])) continue;
                        // don't steal from a slot that already holds its own recorded item
                        if (rec.id[c] != null && itemId(cur[c]).equals(rec.id[c])) continue;
                        double score = (enchantSig(cur[c]).equals(rec.ench[s]) ? 10.0 : 0.0) + durability(cur[c]);
                        if (score > bestScore) {
                            bestScore = score;
                            src = c;
                        }
                    }
                    if (src == -1) continue; // item not found anywhere -> leave slot alone
                    moves.add(new int[]{src, s});
                    swap(cur, src, s);
                    moved = true;
                }
                if (!moved) break;
            }
            return moves;
        }

        public static void tick(MinecraftClient client) {
            if (!running) return;
            ClientPlayerEntity p = client.player;
            if (p == null || client.interactionManager == null || !p.isAlive()
                    || p.currentScreenHandler != p.playerScreenHandler) {
                clickQueue.clear();
                running = false;
                return;
            }

            // Delay between click batches (gearUpDelayTicks, 0 = none)
            if (delayLeft > 0) {
                delayLeft--;
                return;
            }

            int clicksPerTick = Math.max(1, ModConfig.get().gearUpClicksPerTick); // 3 clicks = 1 move
            for (int n = 0; n < clicksPerTick && !clickQueue.isEmpty(); n++) {
                int slot = clickQueue.poll();
                client.interactionManager.clickSlot(p.playerScreenHandler.syncId, slot, 0, SlotActionType.PICKUP, p);
            }

            if (!clickQueue.isEmpty()) {
                delayLeft = ModConfig.get().gearUpDelayTicks;
            }

            if (clickQueue.isEmpty()) {
                cleanupCursor(client, p);
                running = false;
                msg(p, "Gear Up: done", false);
            }
        }

        /** If a click failed and left an item on the cursor, put it in an empty slot. Never drops it. */
        private static void cleanupCursor(MinecraftClient client, ClientPlayerEntity p) {
            if (p.playerScreenHandler.getCursorStack().isEmpty()) return;
            for (int id = 9; id <= 44; id++) {
                if (p.playerScreenHandler.getSlot(id).getStack().isEmpty()) {
                    client.interactionManager.clickSlot(p.playerScreenHandler.syncId, id, 0, SlotActionType.PICKUP, p);
                    return;
                }
            }
        }

        public static void reset() {
            clickQueue.clear();
            running = false;
            delayLeft = 0;
        }

        // ------------------------------------------------------------------
        // Helpers
        // ------------------------------------------------------------------

        private static void msg(ClientPlayerEntity p, String text, boolean always) {
            msg(p, Text.literal(text), always);
        }

        private static void msg(ClientPlayerEntity p, Text text, boolean always) {
            if (always || ModConfig.get().showActionBarMessages) {
                p.sendMessage(text, true);
            }
        }

        private static void swap(ItemStack[] a, int i, int j) {
            ItemStack t = a[i];
            a[i] = a[j];
            a[j] = t;
        }

        private static ItemStack getStack(ClientPlayerEntity p, int idx) {
            if (idx < 36) return p.getInventory().getStack(idx);
            return switch (idx) {
                case 36 -> p.getEquippedStack(EquipmentSlot.FEET);
                case 37 -> p.getEquippedStack(EquipmentSlot.LEGS);
                case 38 -> p.getEquippedStack(EquipmentSlot.CHEST);
                case 39 -> p.getEquippedStack(EquipmentSlot.HEAD);
                default -> p.getEquippedStack(EquipmentSlot.OFFHAND);
            };
        }

        /** Inventory index -> PlayerScreenHandler slot id. */
        private static int screenSlot(int idx) {
            if (idx < 9) return 36 + idx;   // hotbar
            if (idx < 36) return idx;       // main inventory
            return switch (idx) {
                case 36 -> 8;               // boots
                case 37 -> 7;               // leggings
                case 38 -> 6;               // chestplate
                case 39 -> 5;               // helmet
                default -> 45;              // offhand
            };
        }

        private static String itemId(ItemStack s) {
            return Registries.ITEM.getId(s.getItem()).toString();
        }

        private static float durability(ItemStack s) {
            if (!s.isDamageable() || s.getMaxDamage() <= 0) return 1.0F;
            return (s.getMaxDamage() - s.getDamage()) / (float) s.getMaxDamage();
        }

        private static String enchantSig(ItemStack s) {
            ItemEnchantmentsComponent comp = EnchantmentHelper.getEnchantments(s);
            List<String> parts = new ArrayList<>();
            for (RegistryEntry<Enchantment> e : comp.getEnchantments()) {
                String path = e.getKey().isPresent() ? e.getKey().get().getValue().getPath() : "unknown";
                parts.add(path + ":" + comp.getLevel(e));
            }
            Collections.sort(parts);
            return String.join(",", parts);
        }

        private static int enchantLevel(ItemStack s, String name) {
            ItemEnchantmentsComponent comp = EnchantmentHelper.getEnchantments(s);
            for (RegistryEntry<Enchantment> e : comp.getEnchantments()) {
                if (e.getKey().isPresent() && e.getKey().get().getValue().getPath().equals(name)) {
                    return comp.getLevel(e);
                }
            }
            return 0;
        }

        private static boolean isArmorFor(ItemStack s, EquipmentSlot slot) {
            String path = Registries.ITEM.getId(s.getItem()).getPath();
            return switch (slot) {
                case HEAD -> path.endsWith("_helmet");
                case CHEST -> path.endsWith("_chestplate");
                case LEGS -> path.endsWith("_leggings");
                case FEET -> path.endsWith("_boots");
                default -> false;
            };
        }

        /**
         * Higher = better. Defense points + protection enchants, so iron with Prot IV beats weak diamond.
         * Under 20% durability gets a huge penalty so a healthy piece (second best) wins instead.
         */
        private static double armorScore(ItemStack s, EquipmentSlot slot) {
            String path = Registries.ITEM.getId(s.getItem()).getPath();
            int k = switch (slot) { // HEAD, CHEST, LEGS, FEET
                case HEAD -> 0;
                case CHEST -> 1;
                case LEGS -> 2;
                default -> 3;
            };

            int[] defense;
            double toughness = 0.0;
            double knockbackBonus = 0.0;
            if (path.startsWith("netherite")) {
                defense = new int[]{3, 8, 6, 3};
                toughness = 3.0;
                knockbackBonus = 0.5;
            } else if (path.startsWith("diamond")) {
                defense = new int[]{3, 8, 6, 3};
                toughness = 2.0;
            } else if (path.startsWith("iron")) {
                defense = new int[]{2, 6, 5, 2};
            } else if (path.startsWith("chainmail")) {
                defense = new int[]{2, 5, 4, 1};
            } else if (path.startsWith("golden")) {
                defense = new int[]{2, 5, 3, 1};
            } else if (path.startsWith("leather")) {
                defense = new int[]{1, 3, 2, 1};
            } else if (path.startsWith("turtle")) {
                defense = new int[]{2, 0, 0, 0};
            } else {
                defense = new int[]{1, 1, 1, 1}; // unknown / modded armor
            }

            double score = defense[k] + toughness * 0.25 + knockbackBonus;
            score += enchantLevel(s, "protection") * 1.0;
            score += enchantLevel(s, "blast_protection") * 0.8;
            score += enchantLevel(s, "projectile_protection") * 0.6;
            score += enchantLevel(s, "fire_protection") * 0.4;

            float d = durability(s);
            score += d * 0.01; // tiny tiebreak for healthier piece
            if (d < MIN_DURABILITY) score -= 1000.0;
            return score;
        }
    }
}
