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
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;

@Environment(EnvType.CLIENT)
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

        HudRenderCallback.EVENT
                .register((drawContext, renderTickCounter) -> Coordinator.onRender(MinecraftClient.getInstance()));

        WorldRenderEvents.BEFORE_TRANSLUCENT.register(LandingPreview::render);

        UseItemCallback.EVENT.register((player, world, hand) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null && player == client.player) {
                if (player.getStackInHand(hand).isOf(Items.ENDER_PEARL)) {
                    // Wind charges on cooldown: hold the throw, it is thrown for you when they are ready.
                    if (thatzritesh.feature.Pearl.shouldHoldThrow((ClientPlayerEntity) player, hand)) {
                        return ActionResult.FAIL;
                    }
                    Coordinator.onPearlThrown((ClientPlayerEntity) player);
                }
                if (player.getStackInHand(hand).isOf(Items.SPLASH_POTION)) {
                    Coordinator.onSplashPotThrown((ClientPlayerEntity) player);
                }
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player != null) {
                ModConfig cfg = ModConfig.get();

                boolean breachPressed = KeyBindings.BREACH_SWAP_TOGGLE.isPressed();
                if (!breachPressed && wasBreachSwapPressed) {
                    cfg.attributeSwap.enabled = !cfg.attributeSwap.enabled;
                    ModConfig.save();
                    if (cfg.showActionBarMessages)
                        client.player.sendMessage(Text.literal("Attribute Swap: ").append(
                                Text.literal(cfg.attributeSwap.enabled ? "ON" : "OFF")
                                        .formatted(cfg.attributeSwap.enabled ? Formatting.GREEN : Formatting.RED)),
                                true);
                }
                wasBreachSwapPressed = breachPressed;

                boolean stunPressed = KeyBindings.STUN_SLAM_TOGGLE.isPressed();
                if (!stunPressed && wasStunSlamPressed) {
                    cfg.autoStunSlamEnabled = !cfg.autoStunSlamEnabled;
                    ModConfig.save();
                    if (cfg.showActionBarMessages)
                        client.player.sendMessage(Text.literal("Stun Slam: ").append(
                                Text.literal(cfg.autoStunSlamEnabled ? "ON" : "OFF")
                                        .formatted(cfg.autoStunSlamEnabled ? Formatting.GREEN : Formatting.RED)),
                                true);
                }
                wasStunSlamPressed = stunPressed;

                boolean cyclePressed = KeyBindings.MACE_MODE_CYCLE.isPressed();
                if (!cyclePressed && wasMaceCyclePressed) {
                    cfg.maceMode = cfg.maceMode == ModConfig.MaceEnchantMode.DENSITY
                            ? ModConfig.MaceEnchantMode.BREACH
                            : ModConfig.MaceEnchantMode.DENSITY;
                    ModConfig.save();
                    if (cfg.showActionBarMessages)
                        client.player.sendMessage(Text.literal("Mace Mode: ").append(
                                Text.literal(cfg.maceMode == ModConfig.MaceEnchantMode.DENSITY ? "Density" : "Breach")
                                        .formatted(cfg.maceMode == ModConfig.MaceEnchantMode.DENSITY ? Formatting.YELLOW
                                                : Formatting.DARK_PURPLE)),
                                true);
                }
                wasMaceCyclePressed = cyclePressed;

                boolean pearlPressed = KeyBindings.PEARL_CATCH_TOGGLE.isPressed();
                if (!pearlPressed && wasPearlCatchPressed) {
                    cfg.pearlCatch.enabled = !cfg.pearlCatch.enabled;
                    ModConfig.save();
                    if (cfg.showActionBarMessages)
                        client.player.sendMessage(Text.literal("Pearl Catch: ").append(
                                Text.literal(cfg.pearlCatch.enabled ? "ON" : "OFF")
                                        .formatted(cfg.pearlCatch.enabled ? Formatting.GREEN : Formatting.RED)),
                                true);
                }
                wasPearlCatchPressed = pearlPressed;

                boolean mlgPressed = KeyBindings.AUTO_MLG_ARM.isPressed();
                if (!mlgPressed && wasAutoMlgPressed) {
                    AutoMlg.toggleArm(client);
                }
                wasAutoMlgPressed = mlgPressed;

                boolean elytraArmPressed = KeyBindings.ELYTRA_BOOST_ARM.isPressed();
                if (!elytraArmPressed && wasElytraBoostArmPressed) {
                    if (cfg.windCharge.elytraBoost && thatzritesh.feature.WindCharge.hasWindCharge(client.player)) {
                        Coordinator.armElytraBoost();
                        if (cfg.showActionBarMessages)
                            client.player.sendMessage(Text.literal("Alien WC: ").append(
                                    Text.literal("ARMED").formatted(Formatting.GREEN)), true);
                    }
                }
                wasElytraBoostArmPressed = elytraArmPressed;

                boolean lungePressed = KeyBindings.LUNGE_SWAP_TOGGLE.isPressed();
                if (!lungePressed && wasLungeSwapPressed) {
                    cfg.lungeSwap.enabled = !cfg.lungeSwap.enabled;
                    ModConfig.save();
                    if (cfg.showActionBarMessages)
                        client.player.sendMessage(Text.literal("Lunge Swap: ").append(
                                Text.literal(cfg.lungeSwap.enabled ? "ON" : "OFF")
                                        .formatted(cfg.lungeSwap.enabled ? Formatting.GREEN : Formatting.RED)),
                                true);
                }
                wasLungeSwapPressed = lungePressed;

                boolean assistPressed = KeyBindings.AIM_ASSIST_TOGGLE.isPressed();
                if (!assistPressed && wasAimAssistPressed) {
                    cfg.aimAssist.enabled = !cfg.aimAssist.enabled;
                    ModConfig.save();
                    if (cfg.showActionBarMessages)
                        client.player.sendMessage(Text.literal("Aim Assist: ").append(
                                Text.literal(cfg.aimAssist.enabled ? "ON" : "OFF")
                                        .formatted(cfg.aimAssist.enabled ? Formatting.GREEN : Formatting.RED)),
                                true);
                }
                wasAimAssistPressed = assistPressed;

                // Quick Gear Up: hold the key and press 1, 2 or 3 for that kit (like the hotbar saver).
                // A plain tap with no number runs kit 1. The number press must not change your hotbar slot.
                boolean gearHeld = KeyBindings.GEAR_UP.isPressed();
                InventoryAccessor gearInv = (InventoryAccessor) client.player.getInventory();
                for (int i = 0; i < 3; i++) {
                    boolean numPressed = client.options.hotbarKeys[i].isPressed();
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