package thatzritesh.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import thatzritesh.config.ModConfig;
import thatzritesh.feature.Misc.GearUp;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class BmsCommand {

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        var root = ClientCommandManager.literal("bms")

                // ═══════════════════════════════════════════════
                // COMBAT
                // ═══════════════════════════════════════════════
                .then(ClientCommandManager.literal("combat")
                        .then(ClientCommandManager.literal("attributeswap")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().attributeSwap.enabled = !ModConfig.get().attributeSwap.enabled;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Attribute Swap", ModConfig.get().attributeSwap.enabled, "/bms combat attributeswap");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().attributeSwap.enabled = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Attribute Swap", true, "/bms combat attributeswap");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().attributeSwap.enabled = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Attribute Swap", false, "/bms combat attributeswap");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("smartswitch")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().smartSwitchEnabled = !ModConfig.get().smartSwitchEnabled;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Smart Switch", ModConfig.get().smartSwitchEnabled, "/bms combat smartswitch");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().smartSwitchEnabled = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Smart Switch", true, "/bms combat smartswitch");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().smartSwitchEnabled = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Smart Switch", false, "/bms combat smartswitch");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("mace_mode")
                                .then(ClientCommandManager.literal("next").executes(ctx -> cycle(ctx.getSource(), "Mace Mode", ModConfig.get().maceMode, v -> ModConfig.get().maceMode = v, "/bms combat mace_mode")))
                                .then(ClientCommandManager.literal("density").executes(ctx -> {
                                    ModConfig.get().maceMode = ModConfig.MaceEnchantMode.DENSITY;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Mace Mode", "Density", "/bms combat mace_mode breach");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("breach").executes(ctx -> {
                                    ModConfig.get().maceMode = ModConfig.MaceEnchantMode.BREACH;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Mace Mode", "Breach", "/bms combat mace_mode density");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("attribute_swap_mode")
                                .then(ClientCommandManager.literal("next").executes(ctx -> cycle(ctx.getSource(), "Attribute Swap Mode", ModConfig.get().attributeSwap.mode, v -> ModConfig.get().attributeSwap.mode = v, "/bms combat attribute_swap_mode")))
                                .then(ClientCommandManager.literal("all").executes(ctx -> {
                                    ModConfig.get().attributeSwap.mode = ModConfig.AttributeSwapMode.ALL;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Attribute Swap Mode", "All", "/bms combat attribute_swap_mode weapons_only");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("weapons_only").executes(ctx -> {
                                    ModConfig.get().attributeSwap.mode = ModConfig.AttributeSwapMode.WEAPONS_ONLY;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Attribute Swap Mode", "Weapons Only", "/bms combat attribute_swap_mode all");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("target_players")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().combatTargets.players = !ModConfig.get().combatTargets.players;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Combat Target Players", ModConfig.get().combatTargets.players, "/bms combat target_players");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().combatTargets.players = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Combat Target Players", true, "/bms combat target_players");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().combatTargets.players = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Combat Target Players", false, "/bms combat target_players");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("target_mobs")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().combatTargets.mobs = !ModConfig.get().combatTargets.mobs;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Combat Target Mobs", ModConfig.get().combatTargets.mobs, "/bms combat target_mobs");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().combatTargets.mobs = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Combat Target Mobs", true, "/bms combat target_mobs");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().combatTargets.mobs = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Combat Target Mobs", false, "/bms combat target_mobs");
                                    return 1;
                                }))))

                // ═══════════════════════════════════════════════
                // STUN SLAM
                // ═══════════════════════════════════════════════
                .then(ClientCommandManager.literal("stunslam")
                        .then(ClientCommandManager.literal("stun_slam")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().autoStunSlamEnabled = !ModConfig.get().autoStunSlamEnabled;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Stun Slam", ModConfig.get().autoStunSlamEnabled, "/bms stunslam stun_slam");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().autoStunSlamEnabled = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Stun Slam", true, "/bms stunslam stun_slam");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().autoStunSlamEnabled = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Stun Slam", false, "/bms stunslam stun_slam");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("trigger_mode")
                                .then(ClientCommandManager.literal("next").executes(ctx -> cycle(ctx.getSource(), "Stun Trigger Mode", ModConfig.get().stunSlamTriggerMode, v -> ModConfig.get().stunSlamTriggerMode = v, "/bms stunslam trigger_mode")))
                                .then(ClientCommandManager.literal("weapons").executes(ctx -> {
                                    ModConfig.get().stunSlamTriggerMode = ModConfig.StunSlamTriggerMode.WEAPONS;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Stun Trigger Mode", "Weapons", "/bms stunslam trigger_mode all");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("all").executes(ctx -> {
                                    ModConfig.get().stunSlamTriggerMode = ModConfig.StunSlamTriggerMode.ALL;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Stun Trigger Mode", "All", "/bms stunslam trigger_mode weapons");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("speed")
                                .executes(ctx -> {
                                    ctx.getSource().sendFeedback(Text.literal("[BMS] Stun Slam Speed (ticks): " + ModConfig.get().withMace.axeToMaceDelay));
                                    return 1;
                                })
                                .then(ClientCommandManager.argument("ticks", IntegerArgumentType.integer(0, 1)).executes(ctx -> {
                                    int ticks = IntegerArgumentType.getInteger(ctx, "ticks");
                                    ModConfig.get().withMace.axeToMaceDelay = ticks;
                                    ModConfig.save();
                                    ctx.getSource().sendFeedback(Text.literal("[BMS] Stun Slam Speed (ticks): " + ticks));
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("swap_back")
                                .executes(ctx -> {
                                    ctx.getSource().sendFeedback(Text.literal("[BMS] With Mace: Swap Back Delay (ticks): " + ModConfig.get().withMace.swapBackDelay));
                                    return 1;
                                })
                                .then(ClientCommandManager.argument("ticks", IntegerArgumentType.integer(1, 10)).executes(ctx -> {
                                    int ticks = IntegerArgumentType.getInteger(ctx, "ticks");
                                    ModConfig.get().withMace.swapBackDelay = ticks;
                                    ModConfig.save();
                                    ctx.getSource().sendFeedback(Text.literal("[BMS] With Mace: Swap Back Delay (ticks): " + ticks));
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("no_mace_wait")
                                .executes(ctx -> {
                                    ctx.getSource().sendFeedback(Text.literal("[BMS] No-Mace Axe Hit Delay (ticks): " + ModConfig.get().noMace.waitAfterAxe));
                                    return 1;
                                })
                                .then(ClientCommandManager.argument("ticks", IntegerArgumentType.integer(0, 3)).executes(ctx -> {
                                    int ticks = IntegerArgumentType.getInteger(ctx, "ticks");
                                    ModConfig.get().noMace.waitAfterAxe = ticks;
                                    ModConfig.save();
                                    ctx.getSource().sendFeedback(Text.literal("[BMS] No-Mace Axe Hit Delay (ticks): " + ticks));
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("no_mace_return")
                                .executes(ctx -> {
                                    ctx.getSource().sendFeedback(Text.literal("[BMS] No-Mace Return Delay (ticks): " + ModConfig.get().noMace.swapBackDelay));
                                    return 1;
                                })
                                .then(ClientCommandManager.argument("ticks", IntegerArgumentType.integer(1, 10)).executes(ctx -> {
                                    int ticks = IntegerArgumentType.getInteger(ctx, "ticks");
                                    ModConfig.get().noMace.swapBackDelay = ticks;
                                    ModConfig.save();
                                    ctx.getSource().sendFeedback(Text.literal("[BMS] No-Mace Return Delay (ticks): " + ticks));
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("return_slot")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().stunSlamReturnSlot = !ModConfig.get().stunSlamReturnSlot;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Stun Return Slot", ModConfig.get().stunSlamReturnSlot, "/bms stunslam return_slot");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().stunSlamReturnSlot = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Stun Return Slot", true, "/bms stunslam return_slot");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().stunSlamReturnSlot = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Stun Return Slot", false, "/bms stunslam return_slot");
                                    return 1;
                                }))))

                // ═══════════════════════════════════════════════
                // PEARL
                // ═══════════════════════════════════════════════
                .then(ClientCommandManager.literal("pearl")
                        .then(ClientCommandManager.literal("pearl_catch")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().pearlCatch.enabled = !ModConfig.get().pearlCatch.enabled;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Pearl Catch", ModConfig.get().pearlCatch.enabled, "/bms pearl pearl_catch");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().pearlCatch.enabled = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Pearl Catch", true, "/bms pearl pearl_catch");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().pearlCatch.enabled = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Pearl Catch", false, "/bms pearl pearl_catch");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("return_angle")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().pearlReturn.enabled = !ModConfig.get().pearlReturn.enabled;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Pearl Return Angle", ModConfig.get().pearlReturn.enabled, "/bms pearl return_angle");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().pearlReturn.enabled = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Pearl Return Angle", true, "/bms pearl return_angle");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().pearlReturn.enabled = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Pearl Return Angle", false, "/bms pearl return_angle");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("return_mode")
                                .then(ClientCommandManager.literal("next").executes(ctx -> cycle(ctx.getSource(), "Pearl Return Mode", ModConfig.get().pearlCatch.returnSlot, v -> ModConfig.get().pearlCatch.returnSlot = v, "/bms pearl return_mode")))
                                .then(ClientCommandManager.literal("previous").executes(ctx -> {
                                    ModConfig.get().pearlCatch.returnSlot = ModConfig.ReturnSlotMode.PREVIOUS;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Pearl Return Mode", "Previous", "/bms pearl return_mode sword");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("sword").executes(ctx -> {
                                    ModConfig.get().pearlCatch.returnSlot = ModConfig.ReturnSlotMode.SWORD;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Pearl Return Mode", "Sword", "/bms pearl return_mode axe");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("axe").executes(ctx -> {
                                    ModConfig.get().pearlCatch.returnSlot = ModConfig.ReturnSlotMode.AXE;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Pearl Return Mode", "Axe", "/bms pearl return_mode elytra");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("elytra").executes(ctx -> {
                                    ModConfig.get().pearlCatch.returnSlot = ModConfig.ReturnSlotMode.ELYTRA;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Pearl Return Mode", "Elytra", "/bms pearl return_mode previous");
                                    return 1;
                                }))))

                // ═══════════════════════════════════════════════
                // AIM ASSIST
                // ═══════════════════════════════════════════════
                .then(ClientCommandManager.literal("aim")
                        .then(ClientCommandManager.literal("aim_assist")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().aimAssist.enabled = !ModConfig.get().aimAssist.enabled;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Aim Assist", ModConfig.get().aimAssist.enabled, "/bms aim aim_assist");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().aimAssist.enabled = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Aim Assist", true, "/bms aim aim_assist");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().aimAssist.enabled = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Aim Assist", false, "/bms aim aim_assist");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("target_players")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().aimTargets.players = !ModConfig.get().aimTargets.players;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Aim Target Players", ModConfig.get().aimTargets.players, "/bms aim target_players");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().aimTargets.players = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Aim Target Players", true, "/bms aim target_players");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().aimTargets.players = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Aim Target Players", false, "/bms aim target_players");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("target_mobs")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().aimTargets.mobs = !ModConfig.get().aimTargets.mobs;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Aim Target Mobs", ModConfig.get().aimTargets.mobs, "/bms aim target_mobs");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().aimTargets.mobs = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Aim Target Mobs", true, "/bms aim target_mobs");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().aimTargets.mobs = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Aim Target Mobs", false, "/bms aim target_mobs");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("bone")
                                .then(ClientCommandManager.literal("next").executes(ctx -> cycle(ctx.getSource(), "Aim Bone", ModConfig.get().aimAssist.bone, v -> ModConfig.get().aimAssist.bone = v, "/bms aim bone")))
                                .then(ClientCommandManager.literal("eye").executes(ctx -> {
                                    ModConfig.get().aimAssist.bone = ModConfig.AimBone.EYE;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Aim Bone", "Eye", "/bms aim bone chest");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("chest").executes(ctx -> {
                                    ModConfig.get().aimAssist.bone = ModConfig.AimBone.CHEST;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Aim Bone", "Chest", "/bms aim bone legs");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("legs").executes(ctx -> {
                                    ModConfig.get().aimAssist.bone = ModConfig.AimBone.LEGS;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Aim Bone", "Legs", "/bms aim bone eye");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("triggerbot")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().triggerBot.enabled = !ModConfig.get().triggerBot.enabled;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Trigger Bot", ModConfig.get().triggerBot.enabled, "/bms aim triggerbot");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().triggerBot.enabled = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Trigger Bot", true, "/bms aim triggerbot");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().triggerBot.enabled = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Trigger Bot", false, "/bms aim triggerbot");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("auto_chestplate")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().triggerBot.autoChestplate = !ModConfig.get().triggerBot.autoChestplate;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Auto Chestplate", ModConfig.get().triggerBot.autoChestplate, "/bms aim auto_chestplate");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().triggerBot.autoChestplate = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Auto Chestplate", true, "/bms aim auto_chestplate");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().triggerBot.autoChestplate = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Auto Chestplate", false, "/bms aim auto_chestplate");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("mode")
                                .then(ClientCommandManager.literal("next").executes(ctx -> cycle(ctx.getSource(), "Aim Mode", ModConfig.get().aimAssist.mode, v -> ModConfig.get().aimAssist.mode = v, "/bms aim mode")))
                                .then(ClientCommandManager.literal("while_falling").executes(ctx -> {
                                    ModConfig.get().aimAssist.mode = ModConfig.AimMode.WHILE_FALLING;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Aim Mode", "While Falling", "/bms aim mode always");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("always").executes(ctx -> {
                                    ModConfig.get().aimAssist.mode = ModConfig.AimMode.ALWAYS;
                                    ModConfig.save();
                                    sendEnum(ctx.getSource(), "Aim Mode", "Always", "/bms aim mode while_falling");
                                    return 1;
                                }))))

                // ═══════════════════════════════════════════════
                // MISC
                // ═══════════════════════════════════════════════
                .then(ClientCommandManager.literal("misc")
                        .then(ClientCommandManager.literal("record_inv_1")
                                .executes(ctx -> {
                                    GearUp.record(MinecraftClient.getInstance(), 1);
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("gearup_1")
                                .executes(ctx -> {
                                    GearUp.start(MinecraftClient.getInstance(), 1);
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("record_inv_2")
                                .executes(ctx -> {
                                    GearUp.record(MinecraftClient.getInstance(), 2);
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("gearup_2")
                                .executes(ctx -> {
                                    GearUp.start(MinecraftClient.getInstance(), 2);
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("record_inv_3")
                                .executes(ctx -> {
                                    GearUp.record(MinecraftClient.getInstance(), 3);
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("gearup_3")
                                .executes(ctx -> {
                                    GearUp.start(MinecraftClient.getInstance(), 3);
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("wind")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().windCharge.rightClick = !ModConfig.get().windCharge.rightClick;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Wind Right Click", ModConfig.get().windCharge.rightClick, "/bms misc wind");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().windCharge.rightClick = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Wind Right Click", true, "/bms misc wind");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().windCharge.rightClick = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Wind Right Click", false, "/bms misc wind");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("rocketboost")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().windCharge.rocketBoost = !ModConfig.get().windCharge.rocketBoost;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Rocket Boost", ModConfig.get().windCharge.rocketBoost, "/bms misc rocketboost");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().windCharge.rocketBoost = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Rocket Boost", true, "/bms misc rocketboost");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().windCharge.rocketBoost = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Rocket Boost", false, "/bms misc rocketboost");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("autojump_wind")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().windCharge.autoJump = !ModConfig.get().windCharge.autoJump;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Auto Jump Wind", ModConfig.get().windCharge.autoJump, "/bms misc autojump_wind");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().windCharge.autoJump = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Auto Jump Wind", true, "/bms misc autojump_wind");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().windCharge.autoJump = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Auto Jump Wind", false, "/bms misc autojump_wind");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("life_saver")
                                .then(ClientCommandManager.literal("arm").executes(ctx -> {
                                    thatzritesh.feature.Misc.AutoMlg.toggleArm(net.minecraft.client.MinecraftClient.getInstance());
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("alien_wc")
                                .then(ClientCommandManager.literal("arm").executes(ctx -> {
                                    thatzritesh.feature.Coordinator.armElytraBoost();
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("airpots")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().airPotsEnabled = !ModConfig.get().airPotsEnabled;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Air Pots", ModConfig.get().airPotsEnabled, "/bms misc airpots");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().airPotsEnabled = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Air Pots", true, "/bms misc airpots");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().airPotsEnabled = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Air Pots", false, "/bms misc airpots");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("highlight_pearl")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().pearlHighlight.enabled = !ModConfig.get().pearlHighlight.enabled;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Highlight Pearl", ModConfig.get().pearlHighlight.enabled, "/bms misc highlight_pearl");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().pearlHighlight.enabled = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Highlight Pearl", true, "/bms misc highlight_pearl");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().pearlHighlight.enabled = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Highlight Pearl", false, "/bms misc highlight_pearl");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("highlight_landing")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().landingHighlight.enabled = !ModConfig.get().landingHighlight.enabled;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Highlight Landing", ModConfig.get().landingHighlight.enabled, "/bms misc highlight_landing");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().landingHighlight.enabled = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Highlight Landing", true, "/bms misc highlight_landing");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().landingHighlight.enabled = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Highlight Landing", false, "/bms misc highlight_landing");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("slot_interrupt")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().slotInputInterruption = !ModConfig.get().slotInputInterruption;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Slot Input Interruption", ModConfig.get().slotInputInterruption, "/bms misc slot_interrupt");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().slotInputInterruption = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Slot Input Interruption", true, "/bms misc slot_interrupt");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().slotInputInterruption = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Slot Input Interruption", false, "/bms misc slot_interrupt");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("action_bar")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().showActionBarMessages = !ModConfig.get().showActionBarMessages;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Action Bar Messages", ModConfig.get().showActionBarMessages, "/bms misc action_bar");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().showActionBarMessages = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Action Bar Messages", true, "/bms misc action_bar");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().showActionBarMessages = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Action Bar Messages", false, "/bms misc action_bar");
                                    return 1;
                                }))))

                // ═══════════════════════════════════════════════
                // SPEAR COMBO
                // ═══════════════════════════════════════════════
                .then(ClientCommandManager.literal("spear")
                        .then(ClientCommandManager.literal("reach_swap")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().spearReach.enabled = !ModConfig.get().spearReach.enabled;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Spear Reach Swap", ModConfig.get().spearReach.enabled, "/bms spear reach_swap");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().spearReach.enabled = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Spear Reach Swap", true, "/bms spear reach_swap");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().spearReach.enabled = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Spear Reach Swap", false, "/bms spear reach_swap");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("reach_delay")
                                .executes(ctx -> {
                                    ctx.getSource().sendFeedback(Text.literal("[BMS] Spear Reach Delay (ticks): " + ModConfig.get().spearReach.delay));
                                    return 1;
                                })
                                .then(ClientCommandManager.argument("ticks", IntegerArgumentType.integer(0, 2)).executes(ctx -> {
                                    int ticks = IntegerArgumentType.getInteger(ctx, "ticks");
                                    ModConfig.get().spearReach.delay = ticks;
                                    ModConfig.save();
                                    ctx.getSource().sendFeedback(Text.literal("[BMS] Spear Reach Delay (ticks): " + ticks));
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("double_pop")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().doublePop.enabled = !ModConfig.get().doublePop.enabled;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Double Pop", ModConfig.get().doublePop.enabled, "/bms spear double_pop");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().doublePop.enabled = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Double Pop", true, "/bms spear double_pop");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().doublePop.enabled = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Double Pop", false, "/bms spear double_pop");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("auto_engage")
                                .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                                    ModConfig.get().doublePop.autoEngage = !ModConfig.get().doublePop.autoEngage;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Double Pop Auto Engage", ModConfig.get().doublePop.autoEngage, "/bms spear auto_engage");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("on").executes(ctx -> {
                                    ModConfig.get().doublePop.autoEngage = true;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Double Pop Auto Engage", true, "/bms spear auto_engage");
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("off").executes(ctx -> {
                                    ModConfig.get().doublePop.autoEngage = false;
                                    ModConfig.save();
                                    send(ctx.getSource(), "Double Pop Auto Engage", false, "/bms spear auto_engage");
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("stun_slam_delay")
                                .executes(ctx -> {
                                    ctx.getSource().sendFeedback(Text.literal("[BMS] Spear Stun Slam Delay (ticks): " + ModConfig.get().spearStunSlamDelay));
                                    return 1;
                                })
                                .then(ClientCommandManager.argument("ticks", IntegerArgumentType.integer(0, 1)).executes(ctx -> {
                                    int ticks = IntegerArgumentType.getInteger(ctx, "ticks");
                                    ModConfig.get().spearStunSlamDelay = ticks;
                                    ModConfig.save();
                                    ctx.getSource().sendFeedback(Text.literal("[BMS] Spear Stun Slam Delay (ticks): " + ticks));
                                    return 1;
                                }))))

                // ═══════════════════════════════════════════════
                // MENU
                // ═══════════════════════════════════════════════
                .then(ClientCommandManager.literal("menu")
                        .executes(ctx -> openMenu(null))
                        .then(ClientCommandManager.literal("combat").executes(ctx -> openMenu("Combat")))
                        .then(ClientCommandManager.literal("aim").executes(ctx -> openMenu("Aim Assist")))
                        .then(ClientCommandManager.literal("stunslam").executes(ctx -> openMenu("Stun Slam")))
                        .then(ClientCommandManager.literal("pearl").executes(ctx -> openMenu("Pearl")))
                        .then(ClientCommandManager.literal("misc").executes(ctx -> openMenu("Misc")))
                        .then(ClientCommandManager.literal("spear").executes(ctx -> openMenu("Spear Combo"))))

                // ═══════════════════════════════════════════════
                // STATUS
                // ═══════════════════════════════════════════════
                .then(ClientCommandManager.literal("status")
                        .executes(ctx -> {
                            statusMenu(ctx.getSource());
                            return 1;
                        })
                        .then(ClientCommandManager.literal("all").executes(ctx -> {
                            statusAll(ctx.getSource());
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("combat").executes(ctx -> {
                            statusOne(ctx.getSource(), "combat");
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("aim").executes(ctx -> {
                            statusOne(ctx.getSource(), "aim");
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("stunslam").executes(ctx -> {
                            statusOne(ctx.getSource(), "stunslam");
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("pearl").executes(ctx -> {
                            statusOne(ctx.getSource(), "pearl");
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("misc").executes(ctx -> {
                            statusOne(ctx.getSource(), "misc");
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("spear").executes(ctx -> {
                            statusOne(ctx.getSource(), "spear");
                            return 1;
                        })));

        registerExtras(root);

        dispatcher.register(root);
        dispatcher.register(
                ClientCommandManager.literal("bettermaceswap").redirect(dispatcher.getRoot().getChild("bms")));
    }



    // ── extra commands: every setting that had no command (merged into the existing /bms nodes) ──
    private static ModConfig c() {
        return ModConfig.get();
    }

    private static void registerExtras(LiteralArgumentBuilder<FabricClientCommandSource> root) {
        root.then(lit("combat")
                .then(intNode("swap_back_ticks", "Swap Delay (ticks)", 1, 3, () -> c().attributeSwap.swapBackTicks, v -> c().attributeSwap.swapBackTicks = v)));

        root.then(lit("pearl")
                .then(lit("snap_mode")
                        .executes(ctx -> cycle(ctx.getSource(), "Snapping Mode", c().pearlCatch.snapMode, v -> c().pearlCatch.snapMode = v, "/bms pearl snap_mode"))
                        .then(lit("next").executes(ctx -> cycle(ctx.getSource(), "Snapping Mode", c().pearlCatch.snapMode, v -> c().pearlCatch.snapMode = v, "/bms pearl snap_mode")))
                        .then(lit("smooth").executes(ctx -> setSnap(ctx.getSource(), ModConfig.SnapMode.SMOOTH)))
                        .then(lit("instant").executes(ctx -> setSnap(ctx.getSource(), ModConfig.SnapMode.INSTANT))))
                .then(boolNode("experimental", "Experimental Pearl Catch", () -> c().pearlCatch.experimental, v -> c().pearlCatch.experimental = v, "/bms pearl experimental"))
                .then(intNode("catch_delay", "Pearl Catch Delay (ticks)", 1, 3, () -> c().pearlCatch.delayTicks, v -> c().pearlCatch.delayTicks = v))
                .then(lit("return_angle")
                        .then(intNode("angle", "Return Angle Value", -90, 90, () -> c().pearlReturn.angle, v -> c().pearlReturn.angle = v))));

        root.then(lit("aim")
                .then(lit("triggerbot")
                        .then(intNode("hits", "Trigger Bot Max Hits Per Fall", 1, 10, () -> c().triggerBot.maxHits, v -> c().triggerBot.maxHits = v)))
                .then(intNode("speed", "Aim Speed", 20, 100, () -> c().aimAssist.speed, v -> c().aimAssist.speed = v))
                .then(intNode("distance", "Aim Distance", 1, 25, () -> c().aimAssist.distance, v -> c().aimAssist.distance = v)));

        root.then(lit("spear")
                .then(boolNode("lunge_swap", "Lunge Swap", () -> c().lungeSwap.enabled, v -> c().lungeSwap.enabled = v, "/bms spear lunge_swap"))
                .then(intNode("lunge_delay", "Lunge Swap Delay (ticks)", 0, 3, () -> c().lungeSwap.delay, v -> c().lungeSwap.delay = v)));

        root.then(lit("misc")
                .then(intNode("gearup_clicks", "Gear Up Clicks Per Tick", 1, 9, () -> c().gearUpClicksPerTick, v -> c().gearUpClicksPerTick = v))
                .then(intNode("gearup_delay", "Gear Up Delay Between Clicks (ticks)", 0, 20, () -> c().gearUpDelayTicks, v -> c().gearUpDelayTicks = v))
                .then(lit("alien_wc")
                        .then(intNode("angle", "Alien WC Redirect Angle", -90, 50, () -> c().windCharge.elytraRedirectAngle, v -> c().windCharge.elytraRedirectAngle = v))
                        .then(intNode("ticks", "Alien WC Redirect Delay (ticks)", 1, 10, () -> c().windCharge.elytraRedirectTicks, v -> c().windCharge.elytraRedirectTicks = v)))
                .then(lit("highlight_pearl")
                        .then(hexNode("color", "Pearl Highlight Color", () -> c().pearlHighlight.color, v -> c().pearlHighlight.color = v)))
                .then(lit("highlight_landing")
                        .then(hexNode("color", "Landing Highlight Color", () -> c().landingHighlight.color, v -> c().landingHighlight.color = v)))
                .then(lit("life_saver")
                        .then(boolNode("bucket_pickup", "Life Saver Bucket Pickup", () -> c().lifeSaver.bucketPickup, v -> c().lifeSaver.bucketPickup = v, "/bms misc life_saver bucket_pickup"))));
    }

    private static int openMenu(String category) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.send(() -> mc.setScreen(thatzritesh.ConfigScreens.create(mc.currentScreen, category)));
        return 1;
    }

    private static int setSnap(FabricClientCommandSource src, ModConfig.SnapMode mode) {
        c().pearlCatch.snapMode = mode;
        ModConfig.save();
        sendEnum(src, "Snapping Mode", mode.toString(), "/bms pearl snap_mode next");
        return 1;
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> lit(String name) {
        return ClientCommandManager.literal(name);
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> intNode(String name, String label, int min, int max,
            java.util.function.Supplier<Integer> get, java.util.function.IntConsumer set) {
        return lit(name)
                .executes(ctx -> {
                    ctx.getSource().sendFeedback(Text.literal("[BMS] " + label + ": " + get.get()));
                    return 1;
                })
                .then(ClientCommandManager.argument("value", IntegerArgumentType.integer(min, max)).executes(ctx -> {
                    int v = IntegerArgumentType.getInteger(ctx, "value");
                    set.accept(v);
                    ModConfig.save();
                    ctx.getSource().sendFeedback(Text.literal("[BMS] " + label + ": " + v));
                    return 1;
                }));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> boolNode(String name, String label,
            java.util.function.Supplier<Boolean> get, java.util.function.Consumer<Boolean> set, String baseCmd) {
        return lit(name)
                .then(lit("toggle").executes(ctx -> setBool(ctx.getSource(), label, !get.get(), set, baseCmd)))
                .then(lit("on").executes(ctx -> setBool(ctx.getSource(), label, true, set, baseCmd)))
                .then(lit("off").executes(ctx -> setBool(ctx.getSource(), label, false, set, baseCmd)));
    }

    private static int setBool(FabricClientCommandSource src, String label, boolean v,
            java.util.function.Consumer<Boolean> set, String baseCmd) {
        set.accept(v);
        ModConfig.save();
        send(src, label, v, baseCmd);
        return 1;
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> hexNode(String name, String label,
            java.util.function.Supplier<Integer> get, java.util.function.IntConsumer set) {
        return lit(name)
                .executes(ctx -> {
                    ctx.getSource().sendFeedback(Text.literal(String.format("[BMS] %s: #%06X", label, get.get() & 0xFFFFFF)));
                    return 1;
                })
                .then(ClientCommandManager.argument("hex", StringArgumentType.word()).executes(ctx -> {
                    String h = StringArgumentType.getString(ctx, "hex");
                    if (h.startsWith("#")) h = h.substring(1);
                    int v;
                    try {
                        if (h.length() != 6) throw new NumberFormatException();
                        v = Integer.parseInt(h, 16);
                    } catch (NumberFormatException e) {
                        ctx.getSource().sendFeedback(Text.literal("[BMS] Use a 6 digit hex colour, like FF4DCC"));
                        return 0;
                    }
                    set.accept(v);
                    ModConfig.save();
                    ctx.getSource().sendFeedback(Text.literal(String.format("[BMS] %s: #%06X", label, v)));
                    return 1;
                }));
    }

    // ── /bms status ──
    private static final String[][] STATUS_CATS = {
            {"combat", "Combat"}, {"aim", "Aim Assist"}, {"stunslam", "Stun Slam"},
            {"pearl", "Pearl"}, {"misc", "Misc"}, {"spear", "Spear Combo"}
    };

    /** /bms status : a clickable list of categories. */
    private static void statusMenu(FabricClientCommandSource src) {
        src.sendFeedback(Text.literal("§6§l━━━ Better Mace Swap Status ━━━"));
        for (String[] cat : STATUS_CATS) {
            src.sendFeedback(clickable("§e  " + cat[1], "/bms status " + cat[0], "Show " + cat[1] + " settings"));
        }
        src.sendFeedback(clickable("§a  All", "/bms status all", "Show every setting"));
        src.sendFeedback(clickable("§7  Open Menu", "/bms menu", "Open mod config screen"));
        src.sendFeedback(Text.literal("§6§l━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
    }

    private static void statusAll(FabricClientCommandSource src) {
        src.sendFeedback(Text.literal("§6§l━━━ Better Mace Swap Status ━━━"));
        src.sendFeedback(Text.literal("§7Click any toggle to flip it  •  ")
                .append(clickable("§e[Open Menu]", "/bms menu", "Open mod config screen")));
        for (String[] cat : STATUS_CATS) statusLines(src, cat[0]);
        src.sendFeedback(Text.literal("§6§l━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
    }

    private static void statusOne(FabricClientCommandSource src, String key) {
        String title = key;
        for (String[] cat : STATUS_CATS) if (cat[0].equals(key)) title = cat[1];
        src.sendFeedback(Text.literal("§6§l━━━ BMS: " + title + " ━━━"));
        statusLines(src, key);
        src.sendFeedback(Text.literal("§7")
                .append(clickable("§e[Back]", "/bms status", "Back to categories"))
                .append(Text.literal("  "))
                .append(clickable("§e[Open Menu]", "/bms menu " + key, "Open this tab in the config screen")));
    }

    // Same tabs, groups and order as the Mod Menu screen (the field order in ModConfig).
    private static void statusLines(FabricClientCommandSource src, String key) {
        ModConfig c = ModConfig.get();
        switch (key) {
            case "combat" -> {
                header(src, "Combat");
                group(src, "Attribute Swap");
                src.sendFeedback(toggleLine("  Auto Attribute Swap", c.attributeSwap.enabled, "/bms combat attributeswap"));
                src.sendFeedback(valueLine("  Swap Delay (ticks)", c.attributeSwap.swapBackTicks, "/bms combat swap_back_ticks"));
                src.sendFeedback(enumLine("  Swap Trigger", c.attributeSwap.mode.toString(), "/bms combat attribute_swap_mode next", "Click to switch"));
                group(src, "General");
                src.sendFeedback(toggleLine("  Smart Switch", c.smartSwitchEnabled, "/bms combat smartswitch"));
                src.sendFeedback(enumLine("  Default Mace Mode", c.maceMode.toString(), "/bms combat mace_mode next", "Click to switch"));
                group(src, "Combat Targets");
                src.sendFeedback(toggleLine("  Mobs", c.combatTargets.mobs, "/bms combat target_mobs"));
                src.sendFeedback(toggleLine("  Players", c.combatTargets.players, "/bms combat target_players"));
            }
            case "aim" -> {
                header(src, "Aim Assist");
                group(src, "Aim Assist");
                src.sendFeedback(toggleLine("  Aim Assist", c.aimAssist.enabled, "/bms aim aim_assist"));
                src.sendFeedback(valueLine("  Aim Speed", c.aimAssist.speed, "/bms aim speed"));
                src.sendFeedback(valueLine("  Aim Distance", c.aimAssist.distance, "/bms aim distance"));
                src.sendFeedback(enumLine("  Aim Target Bone", c.aimAssist.bone.toString(), "/bms aim bone next", "Click to cycle"));
                src.sendFeedback(enumLine("  Aim Assist Mode", c.aimAssist.mode.toString(), "/bms aim mode next", "Click to switch"));
                group(src, "Trigger Bot");
                src.sendFeedback(toggleLine("  Trigger Bot", c.triggerBot.enabled, "/bms aim triggerbot"));
                src.sendFeedback(valueLine("  Max Hits Per Fall", c.triggerBot.maxHits, "/bms aim triggerbot hits"));
                src.sendFeedback(toggleLine("  Auto Chestplate", c.triggerBot.autoChestplate, "/bms aim auto_chestplate"));
                group(src, "Aim Assist Targets");
                src.sendFeedback(toggleLine("  Mobs", c.aimTargets.mobs, "/bms aim target_mobs"));
                src.sendFeedback(toggleLine("  Players", c.aimTargets.players, "/bms aim target_players"));
            }
            case "stunslam" -> {
                header(src, "Stun Slam");
                src.sendFeedback(toggleLine("  Auto Stun Slam", c.autoStunSlamEnabled, "/bms stunslam stun_slam"));
                src.sendFeedback(enumLine("  Stun Trigger Mode", c.stunSlamTriggerMode.toString(), "/bms stunslam trigger_mode next", "Click to switch"));
                src.sendFeedback(toggleLine("  Return Slot", c.stunSlamReturnSlot, "/bms stunslam return_slot"));
                group(src, "With Mace");
                src.sendFeedback(valueLine("  Stun Slam Speed (ticks)", c.withMace.axeToMaceDelay, "/bms stunslam speed"));
                src.sendFeedback(valueLine("  Swap Back Delay (ticks)", c.withMace.swapBackDelay, "/bms stunslam swap_back"));
                group(src, "Without Mace");
                src.sendFeedback(valueLine("  No-Mace Axe Hit Delay (ticks)", c.noMace.waitAfterAxe, "/bms stunslam no_mace_wait"));
                src.sendFeedback(valueLine("  No-Mace Return Delay (ticks)", c.noMace.swapBackDelay, "/bms stunslam no_mace_return"));
            }
            case "pearl" -> {
                header(src, "Pearl");
                group(src, "Pearl Catch");
                src.sendFeedback(toggleLine("  Pearl Catch", c.pearlCatch.enabled, "/bms pearl pearl_catch"));
                src.sendFeedback(valueLine("  Catch Delay (ticks)", c.pearlCatch.delayTicks, "/bms pearl catch_delay"));
                src.sendFeedback(enumLine("  Return Slot", enumName(c.pearlCatch.returnSlot), "/bms pearl return_mode next", "Click to cycle"));
                src.sendFeedback(enumLine("  Snapping Mode", c.pearlCatch.snapMode.toString(), "/bms pearl snap_mode next", "Click to switch"));
                src.sendFeedback(toggleLine("  Experimental Pearl Catch", c.pearlCatch.experimental, "/bms pearl experimental"));
                group(src, "Return Angle");
                src.sendFeedback(toggleLine("  Enabled", c.pearlReturn.enabled, "/bms pearl return_angle"));
                src.sendFeedback(valueLine("  Angle", c.pearlReturn.angle, "/bms pearl return_angle angle"));
            }
            case "misc" -> {
                header(src, "Misc");
                group(src, "Wind Charge");
                src.sendFeedback(toggleLine("  Right-Click Wind Charge", c.windCharge.rightClick, "/bms misc wind"));
                src.sendFeedback(toggleLine("  Rocket Boost", c.windCharge.rocketBoost, "/bms misc rocketboost"));
                src.sendFeedback(toggleLine("  Auto Jump Wind Charge", c.windCharge.autoJump, "/bms misc autojump_wind"));
                src.sendFeedback(infoLine("  Alien WC", c.windCharge.elytraBoost));
                src.sendFeedback(valueLine("  Alien WC Redirect Angle", c.windCharge.elytraRedirectAngle, "/bms misc alien_wc angle"));
                src.sendFeedback(valueLine("  Alien WC Redirect Delay (ticks)", c.windCharge.elytraRedirectTicks, "/bms misc alien_wc ticks"));
                group(src, "Life Saver");
                src.sendFeedback(infoLine("  Life Saver", c.lifeSaver.enabled));
                src.sendFeedback(toggleLine("  Bucket Pickup", c.lifeSaver.bucketPickup, "/bms misc life_saver bucket_pickup"));
                group(src, "Pearl Highlight");
                src.sendFeedback(toggleLine("  Highlight Pearl", c.pearlHighlight.enabled, "/bms misc highlight_pearl"));
                src.sendFeedback(hexLine("  Colour", c.pearlHighlight.color, "/bms misc highlight_pearl color"));
                group(src, "Landing Highlight");
                src.sendFeedback(toggleLine("  Highlight Landing", c.landingHighlight.enabled, "/bms misc highlight_landing"));
                src.sendFeedback(hexLine("  Colour", c.landingHighlight.color, "/bms misc highlight_landing color"));
                group(src, "General");
                src.sendFeedback(toggleLine("  Show Action Bar Messages", c.showActionBarMessages, "/bms misc action_bar"));
                src.sendFeedback(toggleLine("  Slot Input Interruption", c.slotInputInterruption, "/bms misc slot_interrupt"));
                src.sendFeedback(valueLine("  Gear Up Clicks Per Tick", c.gearUpClicksPerTick, "/bms misc gearup_clicks"));
                src.sendFeedback(valueLine("  Gear Up Delay Between Clicks (ticks)", c.gearUpDelayTicks, "/bms misc gearup_delay"));
                src.sendFeedback(toggleLine("  Auto Air Pots", c.airPotsEnabled, "/bms misc airpots"));
            }
            case "spear" -> {
                header(src, "Spear Combo");
                group(src, "Lunge Swap");
                src.sendFeedback(toggleLine("  Lunge Swap", c.lungeSwap.enabled, "/bms spear lunge_swap"));
                src.sendFeedback(valueLine("  Lunge Swap Delay (ticks)", c.lungeSwap.delay, "/bms spear lunge_delay"));
                group(src, "Spear Reach");
                src.sendFeedback(toggleLine("  Spear Reach", c.spearReach.enabled, "/bms spear reach_swap"));
                src.sendFeedback(valueLine("  Spear Reach Delay (ticks)", c.spearReach.delay, "/bms spear reach_delay"));
                group(src, "Double Pop");
                src.sendFeedback(toggleLine("  Double Pop", c.doublePop.enabled, "/bms spear double_pop"));
                src.sendFeedback(toggleLine("  Double Pop Auto Engage", c.doublePop.autoEngage, "/bms spear auto_engage"));
                group(src, "General");
                src.sendFeedback(valueLine("  Spear Stun Slam Delay (ticks)", c.spearStunSlamDelay, "/bms spear stun_slam_delay"));
            }
            default -> { }
        }
    }

    private static void group(FabricClientCommandSource src, String name) {
        src.sendFeedback(Text.literal(" " + name).formatted(Formatting.GRAY));
    }

    // ── clickable toggle line ──
    private static MutableText toggleLine(String label, boolean on, String baseCmd) {
        String cmd = baseCmd + " toggle";
        MutableText badge = Text.literal(on ? " [ON]" : " [OFF]")
                .formatted(on ? Formatting.GREEN : Formatting.RED)
                .styled(s -> s
                        .withClickEvent(new ClickEvent.RunCommand(cmd))
                        .withHoverEvent(new HoverEvent.ShowText(Text.literal("Click to turn " + (on ? "OFF" : "ON")))));
        return Text.literal(label + ":").formatted(Formatting.WHITE).append(badge);
    }

    // ── plain on/off line (not clickable): these two can only be switched in the Mod Menu ──
    private static MutableText infoLine(String label, boolean on) {
        MutableText badge = Text.literal(on ? " [ON]" : " [OFF]")
                .formatted(on ? Formatting.GREEN : Formatting.RED)
                .styled(s -> s.withHoverEvent(new HoverEvent.ShowText(Text.literal("Switch this in the Mod Menu"))));
        return Text.literal(label + ":").formatted(Formatting.WHITE).append(badge);
    }

    // ── clickable enum line ──
    private static MutableText enumLine(String label, String currentVal, String cmd, String hoverMsg) {
        cmd = cmd.substring(0, cmd.lastIndexOf(' ')) + " next";
        final String fcmd = cmd;
        MutableText badge = Text.literal(" [" + currentVal + "]")
                .formatted(Formatting.YELLOW)
                .styled(s -> s
                        .withClickEvent(new ClickEvent.RunCommand(fcmd))
                        .withHoverEvent(new HoverEvent.ShowText(Text.literal(hoverMsg))));
        return Text.literal(label + ":").formatted(Formatting.WHITE).append(badge);
    }

    // ── category header ──
    private static void header(FabricClientCommandSource src, String name) {
        src.sendFeedback(Text.literal(name).formatted(Formatting.YELLOW, Formatting.BOLD));
    }

    // ── number line: click to put the command in chat, then type the new value ──
    private static MutableText valueLine(String label, int value, String cmd) {
        return Text.literal(label + ": ").formatted(Formatting.WHITE)
                .append(Text.literal(String.valueOf(value)).formatted(Formatting.AQUA)
                        .styled(s -> s
                                .withClickEvent(new ClickEvent.SuggestCommand(cmd + " "))
                                .withHoverEvent(new HoverEvent.ShowText(Text.literal("Click to change")))));
    }

    // ── colour line: click to put the command in chat, then type a hex colour ──
    private static MutableText hexLine(String label, int rgb, String cmd) {
        int c = rgb & 0xFFFFFF;
        return Text.literal(label + ": ").formatted(Formatting.WHITE)
                .append(Text.literal(String.format("#%06X", c)).styled(st -> st.withColor(c)
                        .withClickEvent(new ClickEvent.SuggestCommand(cmd + " "))
                        .withHoverEvent(new HoverEvent.ShowText(Text.literal("Click to change")))));
    }

    private static String enumName(Enum<?> e) {
        String n = e.name().toLowerCase().replace('_', ' ');
        return Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    // ── plain clickable text ──
    private static MutableText clickable(String display, String cmd, String hover) {
        return Text.literal(display)
                .styled(s -> s
                        .withClickEvent(new ClickEvent.RunCommand(cmd))
                        .withHoverEvent(new HoverEvent.ShowText(Text.literal(hover))));
    }

    // ── feedback helpers (every line is clickable: click again to flip back / cycle) ──
    private static void send(FabricClientCommandSource src, String feature, boolean on, String baseCmd) {
        String cmd = baseCmd + " toggle";
        MutableText line = Text.literal("[BMS] " + feature + ": ")
                .append(Text.literal(on ? "ON" : "OFF").formatted(on ? Formatting.GREEN : Formatting.RED));
        src.sendFeedback(line.styled(s -> s
                .withClickEvent(new ClickEvent.RunCommand(cmd))
                .withHoverEvent(new HoverEvent.ShowText(Text.literal("Click to turn " + (on ? "OFF" : "ON"))))));
    }

    private static void sendEnum(FabricClientCommandSource src, String feature, String value, String nextCmdIn) {
        final String nextCmd = nextCmdIn.substring(0, nextCmdIn.lastIndexOf(' ')) + " next";
        MutableText line = Text.literal("[BMS] " + feature + ": ")
                .append(Text.literal(value).formatted(Formatting.YELLOW));
        src.sendFeedback(line.styled(s -> s
                .withClickEvent(new ClickEvent.RunCommand(nextCmd))
                .withHoverEvent(new HoverEvent.ShowText(Text.literal("Click to switch")))));
    }

    private static <E extends Enum<E>> int cycle(FabricClientCommandSource src, String feature, E cur,
                                                 java.util.function.Consumer<E> setter, String base) {
        E[] vals = cur.getDeclaringClass().getEnumConstants();
        E next = vals[(cur.ordinal() + 1) % vals.length];
        setter.accept(next);
        ModConfig.save();
        sendEnum(src, feature, enumName(next), base + " next");
        return 1;
    }
}
