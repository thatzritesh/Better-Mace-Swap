package thatzritesh;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.gui.ConfigScreenProvider;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.gui.AbstractConfigScreen;
import me.shedaniel.clothconfig2.gui.entries.SubCategoryListEntry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import thatzritesh.config.ModConfig;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Builds the config screen. Remembers which groups you left open (until the game closes). */
@Environment(EnvType.CLIENT)
public final class ConfigScreens {
    /** Tab names, as written in the @Category annotations in ModConfig. */
    private static final String[] CATEGORIES = { "Combat", "Aim Assist", "Stun Slam", "Pearl", "Misc", "Spear Combo" };

    /** The groups on the last screen we built, so we can read whether they were left open. */
    private static final Map<String, SubCategoryListEntry> lastGroups = new HashMap<>();
    private static final Map<String, Boolean> expanded = new HashMap<>();

    private ConfigScreens() {
    }

    public static Screen create(Screen parent) {
        return create(parent, null);
    }

    /** @param category tab to open on, or null for the first one */
    @SuppressWarnings({ "unchecked", "deprecation" })
    public static Screen create(Screen parent, String category) {
        ConfigScreenProvider<ModConfig> provider =
                (ConfigScreenProvider<ModConfig>) AutoConfig.getConfigScreen(ModConfig.class, parent);
        provider.setBuildFunction(builder -> {
            restoreGroups(builder);
            Screen screen = builder.build();
            // setFallbackCategory never matches here (it compares plain text with our translated tab names),
            // so pick the tab by its position. CATEGORIES is in the same order as the tabs.
            int index = Arrays.asList(CATEGORIES).indexOf(category);
            if (index >= 0 && screen instanceof AbstractConfigScreen config) config.selectedCategoryIndex = index;
            return screen;
        });
        return provider.get();
    }

    private static ConfigCategory tab(ConfigBuilder builder, String name) {
        return builder.getOrCreateCategory(Text.translatable("text.autoconfig.bettermaceswap.category." + name));
    }

    private static void restoreGroups(ConfigBuilder builder) {
        lastGroups.forEach((key, group) -> expanded.put(key, group.isExpanded()));
        lastGroups.clear();
        for (String name : CATEGORIES) {
            for (Object entry : tab(builder, name).getEntries()) {
                if (entry instanceof SubCategoryListEntry group) {
                    String key = name + "/" + group.getFieldName().getString();
                    group.setExpanded(expanded.getOrDefault(key, group.isExpanded()));
                    lastGroups.put(key, group);
                }
            }
        }
    }
}
