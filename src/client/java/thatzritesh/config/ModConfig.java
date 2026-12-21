package thatzritesh.config;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry.BoundedDiscrete;
import me.shedaniel.autoconfig.annotation.ConfigEntry.Category;
import me.shedaniel.autoconfig.annotation.ConfigEntry.ColorPicker;
import me.shedaniel.autoconfig.annotation.ConfigEntry.Gui.EnumHandler;
import me.shedaniel.autoconfig.annotation.ConfigEntry.Gui.CollapsibleObject;
import me.shedaniel.autoconfig.annotation.ConfigEntry.Gui.Excluded;
import me.shedaniel.autoconfig.annotation.ConfigEntry.Gui.Tooltip;
import me.shedaniel.autoconfig.annotation.ConfigEntry.Gui.EnumHandler.EnumDisplayOption;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

@Config(name = "bettermaceswap")
@Environment(EnvType.CLIENT)
public class ModConfig implements ConfigData {
    @Category("Combat")
    @CollapsibleObject
    public AttributeSwap attributeSwap = new AttributeSwap();
    @Category("Combat")
    @Tooltip
    public boolean smartSwitchEnabled = false;
    @Category("Combat")
    @Tooltip
    @EnumHandler(option = EnumDisplayOption.BUTTON)
    public MaceEnchantMode maceMode = MaceEnchantMode.DENSITY;

    @Category("Combat")
    @CollapsibleObject
    public CombatTargets combatTargets = new CombatTargets();
    @Category("Aim Assist")
    @CollapsibleObject
    public AimAssistOptions aimAssist = new AimAssistOptions();
    @Category("Aim Assist")
    @CollapsibleObject
    public TriggerBot triggerBot = new TriggerBot();
    @Category("Aim Assist")
    @CollapsibleObject
    public AimTargets aimTargets = new AimTargets();

    @Category("Stun Slam")
    @Tooltip
    public boolean autoStunSlamEnabled = true;
    @Category("Stun Slam")
    @Tooltip
    @EnumHandler(option = EnumDisplayOption.BUTTON)
    public StunSlamTriggerMode stunSlamTriggerMode = StunSlamTriggerMode.WEAPONS;
    @Category("Stun Slam")
    @Tooltip
    public boolean stunSlamReturnSlot = false;
    @Category("Stun Slam")
    @CollapsibleObject
    public WithMace withMace = new WithMace();
    @Category("Stun Slam")
    @CollapsibleObject
    public NoMace noMace = new NoMace();

    @Category("Pearl")
    @CollapsibleObject
    public PearlCatch pearlCatch = new PearlCatch();
    @Category("Pearl")
    @CollapsibleObject
    public PearlReturn pearlReturn = new PearlReturn();


    @Category("Misc")
    @CollapsibleObject
    public WindChargeOptions windCharge = new WindChargeOptions();
    @Category("Misc")
    @CollapsibleObject
    public LifeSaver lifeSaver = new LifeSaver();
    // Highlights (RGB colours are picked in the ModMenu config screen)
    @Category("Misc")
    @CollapsibleObject
    public PearlHighlight pearlHighlight = new PearlHighlight();
    @Category("Misc")
    @CollapsibleObject
    public LandingHighlight landingHighlight = new LandingHighlight();

    @Category("Misc")
    @Tooltip
    public boolean showActionBarMessages = true;
    @Category("Misc")
    @Tooltip
    public boolean slotInputInterruption = true;
    @Category("Misc")
    @Tooltip
    @BoundedDiscrete(min = 1, max = 9)
    public int gearUpClicksPerTick = 1;
    @Category("Misc")
    @Tooltip
    @BoundedDiscrete(min = 0, max = 20)
    public int gearUpDelayTicks = 0;
    @Category("Misc")
    @Tooltip
    public boolean airPotsEnabled = false;

    // --- Spear Combo (Reach Swap + Double Pop). Reach window is hardcoded in SpearCombo. ---
    @Category("Spear Combo")
    @CollapsibleObject
    public LungeSwap lungeSwap = new LungeSwap();
    @Category("Spear Combo")
    @CollapsibleObject
    public SpearReach spearReach = new SpearReach();
    @Category("Spear Combo")
    @CollapsibleObject
    public DoublePop doublePop = new DoublePop();
    // Pre-group saves: read once in validatePostLoad, then dropped from the file.
    @Category("Spear Combo")
    @Excluded
    public Boolean lungeSwapEnabled;
    @Category("Spear Combo")
    @Excluded
    public Integer lungeSwapDelay;
    @Category("Spear Combo")
    @Tooltip
    @BoundedDiscrete(min = 0, max = 1)
    public int spearStunSlamDelay = 1;

    // Settings from before they were grouped (same reason as the Lunge Swap ones above).
    @Category("Combat")
    @Excluded
    public Boolean autoBreachSwapEnabled;
    @Category("Combat")
    @Excluded
    public Integer breachSwapBackTicks;
    @Category("Combat")
    @Excluded
    public AttributeSwapMode attributeSwapMode;
    @Category("Pearl")
    @Excluded
    public Boolean pearlCatchEnabled;
    @Category("Pearl")
    @Excluded
    public Integer pearlCatchDelayTicks;
    @Category("Pearl")
    @Excluded
    public ReturnSlotMode pearlReturnMode;
    @Category("Pearl")
    @Excluded
    public SnapMode snapMode;
    @Category("Pearl")
    @Excluded
    public Boolean experimentalPearlCatch;
    @Category("Aim Assist")
    @Excluded
    public Boolean aimAssistEnabled;
    @Category("Aim Assist")
    @Excluded
    public Integer aimSpeed;
    @Category("Aim Assist")
    @Excluded
    public Integer aimIntensity;
    @Category("Aim Assist")
    @Excluded
    public AimBone aimBone;
    @Category("Aim Assist")
    @Excluded
    public AimMode aimMode;
    @Category("Aim Assist")
    @Excluded
    public Boolean triggerBotEnabled;
    @Category("Aim Assist")
    @Excluded
    public Boolean autoChestplateOnTrigger;
    @Category("Spear Combo")
    @Excluded
    public Boolean spearReachSwapEnabled;
    @Category("Spear Combo")
    @Excluded
    public Integer spearReachSwapDelay;
    @Category("Spear Combo")
    @Excluded
    public Boolean doublePopEnabled;
    @Category("Spear Combo")
    @Excluded
    public Boolean spearAutoEngage;

    // Older saves can hold a higher delay than the slider now allows.
    @Override
    public void validatePostLoad() {
        if (autoBreachSwapEnabled != null) {
            attributeSwap.enabled = autoBreachSwapEnabled;
            autoBreachSwapEnabled = null;
        }
        if (breachSwapBackTicks != null) {
            attributeSwap.swapBackTicks = breachSwapBackTicks;
            breachSwapBackTicks = null;
        }
        if (attributeSwapMode != null) {
            attributeSwap.mode = attributeSwapMode;
            attributeSwapMode = null;
        }
        if (pearlCatchEnabled != null) {
            pearlCatch.enabled = pearlCatchEnabled;
            pearlCatchEnabled = null;
        }
        if (pearlCatchDelayTicks != null) {
            pearlCatch.delayTicks = pearlCatchDelayTicks;
            pearlCatchDelayTicks = null;
        }
        if (pearlReturnMode != null) {
            pearlCatch.returnSlot = pearlReturnMode;
            pearlReturnMode = null;
        }
        if (snapMode != null) {
            pearlCatch.snapMode = snapMode;
            snapMode = null;
        }
        if (experimentalPearlCatch != null) {
            pearlCatch.experimental = experimentalPearlCatch;
            experimentalPearlCatch = null;
        }
        if (aimAssistEnabled != null) {
            aimAssist.enabled = aimAssistEnabled;
            aimAssistEnabled = null;
        }
        if (aimSpeed != null) {
            aimAssist.speed = aimSpeed;
            aimSpeed = null;
        }
        if (aimIntensity != null) {
            aimAssist.distance = aimIntensity;
            aimIntensity = null;
        }
        if (aimBone != null) {
            aimAssist.bone = aimBone;
            aimBone = null;
        }
        if (aimMode != null) {
            aimAssist.mode = aimMode;
            aimMode = null;
        }
        if (triggerBotEnabled != null) {
            triggerBot.enabled = triggerBotEnabled;
            triggerBotEnabled = null;
        }
        if (autoChestplateOnTrigger != null) {
            triggerBot.autoChestplate = autoChestplateOnTrigger;
            autoChestplateOnTrigger = null;
        }
        if (spearReachSwapEnabled != null) {
            spearReach.enabled = spearReachSwapEnabled;
            spearReachSwapEnabled = null;
        }
        if (spearReachSwapDelay != null) {
            spearReach.delay = spearReachSwapDelay;
            spearReachSwapDelay = null;
        }
        if (doublePopEnabled != null) {
            doublePop.enabled = doublePopEnabled;
            doublePopEnabled = null;
        }
        if (spearAutoEngage != null) {
            doublePop.autoEngage = spearAutoEngage;
            spearAutoEngage = null;
        }
        if (lungeSwapEnabled != null) lungeSwap.enabled = lungeSwapEnabled;
        if (lungeSwapDelay != null) lungeSwap.delay = lungeSwapDelay;
        lungeSwapEnabled = null;
        lungeSwapDelay = null;
        attributeSwap.swapBackTicks = Math.max(1, Math.min(attributeSwap.swapBackTicks, 3));
        pearlCatch.delayTicks = Math.max(1, Math.min(pearlCatch.delayTicks, 3));
        spearReach.delay = Math.max(0, Math.min(spearReach.delay, 2));
        spearStunSlamDelay = Math.max(0, Math.min(spearStunSlamDelay, 1));
        withMace.axeToMaceDelay = Math.max(0, Math.min(withMace.axeToMaceDelay, 1));
    }

    public boolean smoothSnap() {
        return pearlCatch.snapMode == SnapMode.SMOOTH;
    }

    public static ModConfig get() {
        return AutoConfig.getConfigHolder(ModConfig.class).getConfig();
    }

    public static void save() {
        AutoConfig.getConfigHolder(ModConfig.class).save();
    }

    public static class WindChargeOptions {
        @Tooltip
        public boolean rightClick = true;
        @Tooltip
        public boolean rocketBoost = true;
        @Tooltip
        public boolean autoJump = false;
        @Tooltip
        public boolean elytraBoost = true;
        @Tooltip
        @BoundedDiscrete(min = -90, max = 50)
        public int elytraRedirectAngle = -35;
        @Tooltip
        @BoundedDiscrete(min = 1, max = 4)
        public int elytraRedirectTicks = 2;
    }

    public static class CombatTargets {
        @Tooltip
        public boolean mobs = true;
        @Tooltip
        public boolean players = true;
    }

    public static class AimTargets {
        @Tooltip
        public boolean mobs = true;
        @Tooltip
        public boolean players = true;
    }

    /** Turn the view to an angle after the pearl catch. */
    public static class PearlReturn {
        @Tooltip
        public boolean enabled = false;
        @Tooltip
        @BoundedDiscrete(min = -90, max = 90)
        public int angle = 40;
    }

    /** Life Saver. The wind charge is always part of it. */
    public static class LifeSaver {
        @Tooltip
        public boolean enabled = true;
        @Tooltip
        public boolean bucketPickup = true;
    }

    public static class AttributeSwap {
        @Tooltip
        public boolean enabled = true;
        @Tooltip
        @BoundedDiscrete(min = 1, max = 3)
        public int swapBackTicks = 3;
        @Tooltip
        @EnumHandler(option = EnumDisplayOption.BUTTON)
        public AttributeSwapMode mode = AttributeSwapMode.WEAPONS_ONLY;
    }

    public static class PearlCatch {
        @Tooltip
        public boolean enabled = true;
        @Tooltip
        @BoundedDiscrete(min = 1, max = 3)
        public int delayTicks = 2;
        @Tooltip
        @EnumHandler(option = EnumDisplayOption.BUTTON)
        public ReturnSlotMode returnSlot = ReturnSlotMode.PREVIOUS;
        @Tooltip
        @EnumHandler(option = EnumDisplayOption.BUTTON)
        public SnapMode snapMode = SnapMode.SMOOTH;
        @Tooltip
        public boolean experimental = false;
    }

    public static class AimAssistOptions {
        @Tooltip
        public boolean enabled = false;
        @Tooltip
        @BoundedDiscrete(min = 20, max = 100)
        public int speed = 50;
        @Tooltip
        @BoundedDiscrete(min = 1, max = 25)
        public int distance = 15;
        @Tooltip
        @EnumHandler(option = EnumDisplayOption.BUTTON)
        public AimBone bone = AimBone.EYE;
        @Tooltip
        @EnumHandler(option = EnumDisplayOption.BUTTON)
        public AimMode mode = AimMode.WHILE_FALLING;
    }

    public static class TriggerBot {
        @Tooltip
        public boolean enabled = false;
        @Tooltip
        @BoundedDiscrete(min = 1, max = 10)
        public int maxHits = 4;
        @Tooltip
        public boolean autoChestplate = false;
    }

    public static class SpearReach {
        @Tooltip
        public boolean enabled = true;
        @Tooltip
        @BoundedDiscrete(min = 0, max = 2)
        public int delay = 0;
    }

    public static class DoublePop {
        @Tooltip
        public boolean enabled = true;
        @Tooltip
        public boolean autoEngage = true;
    }

    public static class LungeSwap {
        @Tooltip
        public boolean enabled = false;
        @Tooltip
        @BoundedDiscrete(min = 0, max = 3)
        public int delay = 1;
    }

    public static class PearlHighlight {
        @Tooltip
        public boolean enabled = false;
        @Tooltip
        @ColorPicker
        public int color = 0xFF4DCC;
    }

    public static class LandingHighlight {
        @Tooltip
        public boolean enabled = false;
        @Tooltip
        @ColorPicker
        public int color = 0xFF991A;
    }

    /** Stun slam when you have a mace. */
    public static class WithMace {
        @Tooltip
        @BoundedDiscrete(min = 0, max = 1)
        public int axeToMaceDelay = 1;
        @Tooltip
        @BoundedDiscrete(min = 1, max = 5)
        public int swapBackDelay = 5;
    }

    /** Stun slam when you have no mace. */
    public static class NoMace {
        @Tooltip
        @BoundedDiscrete(min = 0, max = 3)
        public int waitAfterAxe = 1;
        @Tooltip
        @BoundedDiscrete(min = 1, max = 5)
        public int swapBackDelay = 4;
    }

    @Environment(EnvType.CLIENT)
    public enum SnapMode {
        INSTANT("Instant"), SMOOTH("Smooth");

        private final String label;

        SnapMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    @Environment(EnvType.CLIENT)
    public enum MaceEnchantMode {
        DENSITY, BREACH;

        @Override
        public String toString() {
            return this == DENSITY ? "Density" : "Breach";
        }

        public Text asText() {
            return this == DENSITY ? Text.literal("Density").formatted(Formatting.GREEN)
                    : Text.literal("Breach").formatted(Formatting.GOLD);
        }
    }

    @Environment(EnvType.CLIENT)
    public enum AimMode {
        WHILE_FALLING, ALWAYS;

        @Override
        public String toString() {
            return this == WHILE_FALLING ? "While Falling" : "Always";
        }

        public Text asText() {
            return this == WHILE_FALLING ? Text.literal("While Falling").formatted(Formatting.YELLOW)
                    : Text.literal("Always").formatted(Formatting.AQUA);
        }
    }

    @Environment(EnvType.CLIENT)
    public enum AttributeSwapMode {
        ALL("All"), WEAPONS_ONLY("Weapons Only");

        private final String label;

        AttributeSwapMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    @Environment(EnvType.CLIENT)
    public enum StunSlamTriggerMode {
        WEAPONS("Weapons"), ALL("All");

        private final String label;

        StunSlamTriggerMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    @Environment(EnvType.CLIENT)
    public enum ReturnSlotMode {
        PREVIOUS, SWORD, AXE, ELYTRA
    }

    @Environment(EnvType.CLIENT)
    public enum AimBone {
        EYE, CHEST, LEGS;

        @Override
        public String toString() {
            return name().charAt(0) + name().substring(1).toLowerCase();
        }
    }
}