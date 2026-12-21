package thatzritesh;

import thatzritesh.config.ModConfig;
import thatzritesh.feature.Misc.AutoMlg;
import thatzritesh.feature.Coordinator;
import thatzritesh.feature.Misc.GearUp;
import thatzritesh.feature.Misc.LandingPreview;
import thatzritesh.command.BmsCommand;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import thatzritesh.keybind.KeyBindings;
import thatzritesh.mixin.InventoryAccessor;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.ChatFormatting;

public class BettermaceswapClient implements ClientModInitializer {
    private boolean wasBreachSwapPressed = false;
    private boolean wasStunSlamPressed = false;
    private boolean wasMaceCyclePressed = false;
    private boolean wasPearlCatchPressed = false;
    private boolean wasElytraBoostArmPressed = false;
    private boolean wasAutoMlgPressed = false;
    private boolean wasAimAssistPressed = false;
    private boolean wasLungeSwapPressed = false;
    private boolean wasGearUpPressed = false;
    private boolean gearComboUsed = false;
    private int gearPrevSlot = -1;
    private final boolean[] wasGearNum = new boolean[3];

    public void onInitializeClient() {
        // Start of tick: stun slam mace hit for delay 1 and 2
        ClientTickEvents.START_CLIENT_TICK.register(client -> thatzritesh.feature.StunSlam.startTick(client));

        ClientCommandRegistrationCallback.EVENT
                .register((dispatcher, registryAccess) -> BmsCommand.register(dispatcher));

        AutoConfig.register(ModConfig.class, GsonConfigSerializer::new);
        KeyBindings.register();

        // Per-frame aim assist / snapping: HudRenderCallback was removed, HudElementRegistry replaces it.
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("bettermaceswap", "aim_assist"),
                (graphics, tickCounter) -> Coordinator.onRender(Minecraft.getInstance()));

        // Landing preview boxes (LevelRenderEvents.COLLECT_SUBMITS on 26.2+)
        LevelRenderEvents.COLLECT_SUBMITS.register(LandingPreview::render);

        UseItemCallback.EVENT.register((player, world, hand) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && player == client.player) {
                if (player.getItemInHand(hand).is(Items.ENDER_PEARL)) {
                    // Wind charges on cooldown: hold the throw, it is thrown for you when they are ready.
                    if (thatzritesh.feature.Pearl.shouldHoldThrow((LocalPlayer) player, hand)) {
                        return InteractionResult.FAIL;
                    }
                    Coordinator.onPearlThrown((LocalPlayer) player);
                }
                if (player.getItemInHand(hand).is(Items.SPLASH_POTION)) {
                    Coordinator.onSplashPotThrown((LocalPlayer) player);
                }
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player != null) {
                ModConfig cfg = ModConfig.get();

                boolean breachPressed = KeyBindings.BREACH_SWAP_TOGGLE.isDown();
                if (!breachPressed && wasBreachSwapPressed) {
                    cfg.attributeSwap.enabled = !cfg.attributeSwap.enabled;
                    ModConfig.save();
                    if (cfg.showActionBarMessages)
                        client.gui.hud.setOverlayMessage(Component.literal("Attribute Swap: ").append(
                                Component.literal(cfg.attributeSwap.enabled ? "ON" : "OFF")
                                        .withStyle(cfg.attributeSwap.enabled ? ChatFormatting.GREEN : ChatFormatting.RED)),
                                false);
                }
                wasBreachSwapPressed = breachPressed;

                boolean stunPressed = KeyBindings.STUN_SLAM_TOGGLE.isDown();
                if (!stunPressed && wasStunSlamPressed) {
                    cfg.autoStunSlamEnabled = !cfg.autoStunSlamEnabled;
                    ModConfig.save();
                    if (cfg.showActionBarMessages)
                        client.gui.hud.setOverlayMessage(Component.literal("Stun Slam: ").append(
                                Component.literal(cfg.autoStunSlamEnabled ? "ON" : "OFF")
                                        .withStyle(cfg.autoStunSlamEnabled ? ChatFormatting.GREEN : ChatFormatting.RED)),
                                false);
                }
                wasStunSlamPressed = stunPressed;

                boolean cyclePressed = KeyBindings.MACE_MODE_CYCLE.isDown();
                if (!cyclePressed && wasMaceCyclePressed) {
                    cfg.maceMode = cfg.maceMode == ModConfig.MaceEnchantMode.DENSITY
                            ? ModConfig.MaceEnchantMode.BREACH
                            : ModConfig.MaceEnchantMode.DENSITY;
                    ModConfig.save();
                    if (cfg.showActionBarMessages)
                        client.gui.hud.setOverlayMessage(Component.literal("Mace Mode: ").append(
                                Component.literal(cfg.maceMode == ModConfig.MaceEnchantMode.DENSITY ? "Density" : "Breach")
                                        .withStyle(cfg.maceMode == ModConfig.MaceEnchantMode.DENSITY ? ChatFormatting.YELLOW
                                                : ChatFormatting.DARK_PURPLE)),
                                false);
                }
                wasMaceCyclePressed = cyclePressed;

                boolean pearlPressed = KeyBindings.PEARL_CATCH_TOGGLE.isDown();
                if (!pearlPressed && wasPearlCatchPressed) {
                    cfg.pearlCatch.enabled = !cfg.pearlCatch.enabled;
                    ModConfig.save();
                    if (cfg.showActionBarMessages)
                        client.gui.hud.setOverlayMessage(Component.literal("Pearl Catch: ").append(
                                Component.literal(cfg.pearlCatch.enabled ? "ON" : "OFF")
                                        .withStyle(cfg.pearlCatch.enabled ? ChatFormatting.GREEN : ChatFormatting.RED)),
                                false);
                }
                wasPearlCatchPressed = pearlPressed;

                boolean mlgPressed = KeyBindings.AUTO_MLG_ARM.isDown();
                if (!mlgPressed && wasAutoMlgPressed) {
                    AutoMlg.toggleArm(client);
                }
                wasAutoMlgPressed = mlgPressed;

                boolean elytraArmPressed = KeyBindings.ELYTRA_BOOST_ARM.isDown();
                if (!elytraArmPressed && wasElytraBoostArmPressed) {
                    if (cfg.windCharge.elytraBoost && thatzritesh.feature.WindCharge.hasWindCharge(client.player)) {
                        Coordinator.armElytraBoost();
                        if (cfg.showActionBarMessages)
                            client.gui.hud.setOverlayMessage(Component.literal("Alien WC: ").append(
                                    Component.literal("ARMED").withStyle(ChatFormatting.GREEN)), false);
                    }
                }
                wasElytraBoostArmPressed = elytraArmPressed;

                boolean lungePressed = KeyBindings.LUNGE_SWAP_TOGGLE.isDown();
                if (!lungePressed && wasLungeSwapPressed) {
                    cfg.lungeSwap.enabled = !cfg.lungeSwap.enabled;
                    ModConfig.save();
                    if (cfg.showActionBarMessages)
                        client.gui.hud.setOverlayMessage(Component.literal("Lunge Swap: ").append(
                                Component.literal(cfg.lungeSwap.enabled ? "ON" : "OFF")
                                        .withStyle(cfg.lungeSwap.enabled ? ChatFormatting.GREEN : ChatFormatting.RED)),
                                false);
                }
                wasLungeSwapPressed = lungePressed;

                boolean assistPressed = KeyBindings.AIM_ASSIST_TOGGLE.isDown();
                if (!assistPressed && wasAimAssistPressed) {
                    cfg.aimAssist.enabled = !cfg.aimAssist.enabled;
                    ModConfig.save();
                    if (cfg.showActionBarMessages)
                        client.gui.hud.setOverlayMessage(Component.literal("Aim Assist: ").append(
                                Component.literal(cfg.aimAssist.enabled ? "ON" : "OFF")
                                        .withStyle(cfg.aimAssist.enabled ? ChatFormatting.GREEN : ChatFormatting.RED)),
                                false);
                }
                wasAimAssistPressed = assistPressed;

                // Quick Gear Up: hold the key and press 1, 2 or 3 for that kit (like the hotbar saver).
                // A plain tap with no number runs kit 1. The number press must not change your hotbar slot.
                boolean gearHeld = KeyBindings.GEAR_UP.isDown();
                InventoryAccessor gearInv = (InventoryAccessor) client.player.getInventory();
                for (int i = 0; i < 3; i++) {
                    boolean numPressed = client.options.keyHotbarSlots[i].isDown();
                    if (gearHeld && numPressed && !wasGearNum[i]) {
                        GearUp.start(client, i + 1);
                        gearComboUsed = true;
                        if (gearPrevSlot != -1) gearInv.setSelectedSlot(gearPrevSlot);
                    }
                    wasGearNum[i] = numPressed;
                }
                if (!gearHeld && wasGearUpPressed && !gearComboUsed) {
                    GearUp.start(client);
                }
                if (!gearHeld) gearComboUsed = false;
                wasGearUpPressed = gearHeld;
                gearPrevSlot = gearInv.getSelectedSlot();

                Coordinator.tick(client);
            }
        });
    }
}