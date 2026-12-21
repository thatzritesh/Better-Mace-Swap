package thatzritesh.feature;

import thatzritesh.config.ModConfig;
import thatzritesh.mixin.InventoryAccessor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

@Environment(EnvType.CLIENT)
public class Combat {
    private static int originalSlot = -1;
    private static int maceSelectedSlot = -1;
    private static int swapBackTimer = 0;
    private static boolean isBreachSwapped = false;
    static int lastSelectedSlot = -1;

    public static void onHit(PlayerEntity player, Entity target) {
        if (player == null || target == null)
            return;
        if (StunSlam.isInSlamCombo())
            return;
        // Sequence already running: ignore extra clicks so they don't land in the middle of it
        if (StunSlam.isBusy()) {
            StunSlam.swallowClick();
            return;
        }
        // Spear Combo does its own mace hit; don't let the normal attribute swap fire on top of it.
        if (SpearCombo.isStriking() || SpearCombo.isBusy())
            return;
        ModConfig cfg = ModConfig.get();
        if (SpearCombo.isLungeSwapPending())
            return;

        boolean isPlayer = target instanceof PlayerEntity;
        boolean isMob = target instanceof MobEntity || target instanceof AnimalEntity;
        if (isPlayer && !cfg.combatTargets.players)
            return;
        if (isMob && !cfg.combatTargets.mobs)
            return;

        InventoryAccessor inv = (InventoryAccessor) player.getInventory();
        int startingSlot = inv.getSelectedSlot();
        ItemStack held = player.getMainHandStack();

        boolean isWeapon = isSword(held) || isAxe(held) || held.isOf(Items.MACE);
        boolean allowedByMode = isWeapon || (cfg.attributeSwap.mode == ModConfig.AttributeSwapMode.ALL);
        if (StunSlam.tryStart(player, target, isWeapon, startingSlot))
            return;
        if (!allowedByMode)
            return;
        if (SpearCombo.isLungeSwapPending())
            return;

        if (isBreachSwapped && swapBackTimer <= 0) {
            forceReset((ClientPlayerEntity) player);
        }

        if (cfg.attributeSwap.enabled && !isBreachSwapped) {
            boolean wantDensity;
            if (cfg.smartSwitchEnabled) {
                // Jump hits peak around 0.45 blocks/tick, so they stay Breach. Faster falls use Density.
                wantDensity = !player.isOnGround() && player.getVelocity().y < -0.5;
            } else {
                wantDensity = (cfg.maceMode == ModConfig.MaceEnchantMode.DENSITY);
            }
            int maceSlot = findBestMace(player, wantDensity);
            if (maceSlot != -1 && maceSlot != startingSlot) {
                originalSlot = startingSlot;
                maceSelectedSlot = maceSlot;
                inv.setSelectedSlot(maceSlot);
                isBreachSwapped = true;
                swapBackTimer = cfg.attributeSwap.swapBackTicks + (Math.random() < 0.5 ? 1 : 0);
            }
        }
    }

    public static void tick(ClientPlayerEntity p) {
        InventoryAccessor inv = (InventoryAccessor) p.getInventory();
        int currentSlot = inv.getSelectedSlot();
        if (!p.getInventory().getStack(currentSlot).isOf(Items.ENDER_PEARL)) {
            lastSelectedSlot = currentSlot;
        }

        if (isBreachSwapped && --swapBackTimer <= 0)
            forceReset(p);
    }

    private static void forceReset(ClientPlayerEntity player) {
        // Only swap back if you are still on the mace slot we picked. If you switched to something else in the
        // meantime, keep your choice instead of snapping back to the old slot.
        if (originalSlot != -1
                && (!ModConfig.get().slotInputInterruption
                        || ((InventoryAccessor) player.getInventory()).getSelectedSlot() == maceSelectedSlot))
            ((InventoryAccessor) player.getInventory()).setSelectedSlot(originalSlot);
        isBreachSwapped = false;
        originalSlot = -1;
        maceSelectedSlot = -1;
    }

    public static void reset(ClientPlayerEntity player) {
        forceReset(player);
        lastSelectedSlot = -1;
    }

    // --- Shared item finders (used across categories) ---

    public static boolean isSword(ItemStack s) {
        return Registries.ITEM.getId(s.getItem()).toString().contains("sword");
    }

    public static boolean isAxe(ItemStack s) {
        return Registries.ITEM.getId(s.getItem()).getPath().endsWith("_axe");
    }

    public static boolean isSpear(ItemStack s) {
        return Registries.ITEM.getId(s.getItem()).getPath().endsWith("_spear");
    }

    public static int findSpear(ClientPlayerEntity p) {
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (!s.isEmpty() && Registries.ITEM.getId(s.getItem()).getPath().endsWith("_spear"))
                return i;
        }
        return -1;
    }

    public static int findItem(PlayerEntity p, String name) {
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (!s.isEmpty() && Registries.ITEM.getId(s.getItem()).toString().contains(name))
                return i;
        }
        return -1;
    }

    /** Hotbar first (single swap click), then the rest of the inventory (9-35). Returns inventory index or -1. */
    public static int findChestplate(ClientPlayerEntity p) {
        for (int i = 0; i < 36; i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (!s.isEmpty() && Registries.ITEM.getId(s.getItem()).getPath().endsWith("chestplate"))
                return i;
        }
        return -1;
    }

    public static int findBestMace(PlayerEntity p, boolean wantDensity) {
        int fallback = -1;
        String search = wantDensity ? "density" : "breach";
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (s.isOf(Items.MACE)) {
                if (fallback == -1)
                    fallback = i;
                if (hasEnchantByName(s, search))
                    return i;
            }
        }
        return fallback;
    }

    public static boolean hasEnchantByName(ItemStack s, String name) {
        return EnchantmentHelper.getEnchantments(s).getEnchantments().stream()
                .anyMatch(e -> e.getKey().isPresent() &&
                        e.getKey().get().getValue().getPath().contains(name.toLowerCase()));
    }

    public static boolean isValidWindItem(ItemStack s) {
        if (!s.contains(net.minecraft.component.DataComponentTypes.CUSTOM_NAME))
            return true;
        String name = s.get(net.minecraft.component.DataComponentTypes.CUSTOM_NAME).getString().toLowerCase();
        return name.equals("wind charge") || name.equals("firework rocket");
    }

    public static int getLastSelectedSlot() {
        return lastSelectedSlot;
    }
}
