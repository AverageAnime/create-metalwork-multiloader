package dev.averageanime.createmetalwork.neoforge.registry;

import dev.averageanime.createmetalwork.CreateMetalworkCommon;
import dev.averageanime.createmetalwork.config.AddonDefaults;
import dev.averageanime.createmetalwork.config.ConfigBootstrap;
import dev.averageanime.createmetalwork.config.ConfigDefaults;
import dev.averageanime.createmetalwork.lib.config.RegistryCondition;
import dev.averageanime.createmetalwork.lib.registry.RegistryAliases;
import dev.averageanime.createmetalwork.registry.MetalItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ItemRegistration {

    public static final Map<String, DeferredItem<Item>> BY_ID = new LinkedHashMap<>();

    private ItemRegistration() {}

    public static void register(IEventBus modEventBus) {
        RegistryCondition.Resolved configured =
                ConfigBootstrap.read(ConfigBootstrap.ITEMS, AddonDefaults.customItems(),
                        ConfigDefaults.RENAMED_ITEMS);
        for (String entry : configured.kept()) {
            MetalItem item = MetalItem.parse(entry);
            if (item == null) continue;
            if (BY_ID.containsKey(item.id())) {
                CreateMetalworkCommon.LOGGER.warn("Skipping duplicate item entry: {}", item.id());
                continue;
            }
            BY_ID.put(item.id(), FluidRegistration.ITEMS.registerItem(item.id(),
                    properties -> new Item(properties.stacksTo(item.maxStack()))));
        }
        CreateMetalworkCommon.LOGGER.info("Registering {} items ({} deferred to another mod)",
                BY_ID.size(), configured.skipped());
        // In the item RegisterEvent rather than here: this runs at mod construction, before the registry
        // is guaranteed to accept writes.
        modEventBus.addListener(RegisterEvent.class, event -> {
            if (event.getRegistryKey().equals(Registries.ITEM)) aliasRenamed();
        });
    }

    /** Only onto items that registered, so a config that left one out leaves its old id unresolved too. */
    private static void aliasRenamed() {
        Map<String, String> renames = new LinkedHashMap<>();
        ConfigDefaults.RENAMED_ITEMS.forEach((from, to) -> {
            if (BY_ID.containsKey(to)) renames.put(from, to);
        });
        RegistryAliases.alias(BuiltInRegistries.ITEM, CreateMetalworkCommon.MOD_ID, renames);
    }
}
