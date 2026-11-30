package thatzritesh.feature;

import thatzritesh.config.ModConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.RaycastContext;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
public class LandingPreview {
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
        boolean showPearl = cfg.highlightPearlEnabled;
        boolean showLanding = cfg.highlightLandingEnabled;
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
        if (mc.player == null || mc.world == null || (!ModConfig.get().highlightPearlEnabled && !ModConfig.get().highlightLandingEnabled)) return;

        List<BlockPos> pink = opponentPearlBlocks;
        List<BlockPos> orange = opponentLandingBlocks;
        if (pink.isEmpty() && orange.isEmpty()) return;

        MatrixStack matrices = context.matrices();
        Vec3d cam = context.worldState().cameraRenderState.pos;

        matrices.push();
        matrices.translate(-cam.x, -cam.y, -cam.z);
        ModConfig cfg = ModConfig.get();
        int pc = cfg.highlightPearlColor & 0xFFFFFF;
        int lc = cfg.highlightLandingColor & 0xFFFFFF;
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
