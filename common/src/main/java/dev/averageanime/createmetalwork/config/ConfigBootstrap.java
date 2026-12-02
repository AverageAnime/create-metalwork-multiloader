package dev.averageanime.createmetalwork.config;

import dev.averageanime.createmetalwork.CreateMetalworkCommon;
import dev.averageanime.createmetalwork.lib.config.EntryRenames;
import dev.averageanime.createmetalwork.lib.config.RegistryCondition;
import dev.averageanime.createmetalwork.lib.config.TomlListReader;
import dev.averageanime.createmetalwork.platform.Services;

import java.util.List;
import java.util.Map;

public final class ConfigBootstrap {

    public static final String FLUIDS = "blocks.fluid";
    public static final String ITEMS = "items.item";

    // AddonGate.KEY is read from the same file, and the reader caches it on first load, so it has to be
    // named here or it reads as absent for the rest of the launch.
    private static final List<String> KEYS = List.of(FLUIDS, ITEMS, AddonGate.KEY);

    private static volatile TomlListReader reader;

    private ConfigBootstrap() {}

    public static RegistryCondition.Resolved read(String key, List<String> defaults) {
        return read(key, defaults, Map.of());
    }

    /** @param renames old name to new, applied to the stored list before it inherits the defaults' clauses */
    public static RegistryCondition.Resolved read(String key, List<String> defaults,
                                                  Map<String, String> renames) {
        if (Services.PLATFORM.isRunningDataGen()) return new RegistryCondition.Resolved(defaults, 0);
        List<String> stored = EntryRenames.apply(reader().read(key, defaults), renames,
                ConfigBootstrap::idOf, CreateMetalworkCommon.LOGGER);
        return RegistryCondition.resolve(
                RegistryCondition.inherit(stored, defaults, ConfigBootstrap::idOf, CreateMetalworkCommon.LOGGER),
                ConfigBootstrap::idOf, Services.PLATFORM, "", CreateMetalworkCommon.LOGGER);
    }

    /** A stored list with no condition handling; {@code @} clauses are meaningless here. */
    public static List<String> readRaw(String key, List<String> defaults) {
        return reader().read(key, defaults);
    }

    /** The name at the front of a line, before any {@code |} tuning fields. */
    private static String idOf(String payload) {
        int bar = payload.indexOf('|');
        return bar < 0 ? payload : payload.substring(0, bar);
    }

    private static TomlListReader reader() {
        TomlListReader local = reader;
        if (local != null) return local;
        synchronized (ConfigBootstrap.class) {
            if (reader == null) {
                reader = new TomlListReader(
                        Services.PLATFORM.getConfigDir()
                                .resolve(CreateMetalworkCommon.MOD_ID + "-common.toml"),
                        KEYS, CreateMetalworkCommon.LOGGER);
            }
            return reader;
        }
    }
}
