package despairscent.skyblockm.tweaks.features.blocktracker;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Classifies resource pack block model IDs into canonical {@link CustomBlockState} instances.
 * <p>
 * Rules are completely data-driven by model path conventions in the SkyBlockM resource pack,
 * so newly added pipes, wires, multiblocks, and machines are automatically recognized without
 * requiring hardcoded CustomModelData tables.
 */
public final class BlockModelClassifier {

    private static final ConcurrentHashMap<String, CustomBlockState> CACHE = new ConcurrentHashMap<>();
    private static final CustomBlockState NULL_SENTINEL = new CustomBlockState(
            "__null__", "__null__", "__null__", "__null__", CustomBlockKind.OVERLAY, null, -1
    );

    private static final Set<String> IGNORED_TEMPLATES = new HashSet<>(Arrays.asList(
            "minecraft:block",
            "minecraft:cube",
            "minecraft:cube_all",
            "minecraft:invisible_tripwire",
            "mechsandtechs:root",
            "pipes:root",
            "electricity:wire/root",
            "electric_storage:cable/root",
            "electricity:overclock/root",
            "quantum:entropy_node/root",
            "electricity:temp/base"
    ));

    private static final Set<String> DIRECTION_LEAVES = new HashSet<>(Arrays.asList(
            "north", "east", "south", "west", "up", "down", "side", "default"
    ));

    private static final String[] STAGE_NUMERIC_PREFIXES = new String[]{
            "bonsai:",
            "electricity:washing_machine",
            "electricity:water_pump",
            "steam:water_pump",
            "electricity:windmill/rotor/",
            "skyblock:mech/bronze_anvil",
            "skyblock:mech/sieve/",
            "skyblock:mech/barrel/",
            "mechsandtechs:destroy_stage",
            "electricity:temp",
            "steam:boiler/"
    };

    private static final Set<String> MULTIBLOCK_PART_LEAVES = new HashSet<>(Arrays.asList(
            "casing", "advanced_casing", "reinforced_casing", "scanner_casing", "processing_casing",
            "conveyor_casing", "illuminator_casing", "projection_casing", "vessel_casing", "scrubber_casing",
            "cladding", "glass", "door", "filter", "hopper_in", "hopper_out", "pipe_in", "pipe_out",
            "optical_in", "optical_out", "power_unit", "core", "neutron_reflector", "temperature_controller",
            "rack", "valve", "chamber", "conductor", "bricks", "condenser", "gas_storage", "diode",
            "electric_storage_bus", "entropy_node", "freezer", "royal_jelly_consumer", "enriched_soil",
            "foup_input", "foup_output", "amplifier", "beam_output", "master_oscillator", "bubbler", "cap",
            "heater", "quartz_tube", "dicing_saw", "ebeam_column", "test_head", "euv_input", "metrology_frame",
            "metrology_sensor", "reticle_rail", "reticle_stage", "stage_base", "wafer_table", "beam_input",
            "collector", "exhaust_stack", "intermediate_focus", "tin_loop", "coat_develop_module",
            "thermal_module", "eddy_current_separator", "flotation_module", "grinding_module", "load_lock",
            "process_chamber", "rf_coil", "nozzle", "sprinkler", "water_purifier"
    ));

    private static final Set<String> MULTIBLOCK_ROOTS = new HashSet<>(Arrays.asList(
            "vacuum_freezer", "vacuum_furnace", "nuclear_reactor", "blast_furnace", "coke_oven",
            "assembly_line", "clean_room", "stabilizing_room", "co2_laser", "deposition_furnace",
            "ebeam_station", "euv_scanner", "euv_source", "flotation_cell", "grinding_machine",
            "high_pressure_reactor", "industrial_arboretum", "lithography", "lithography_track",
            "metalworking_complex", "ore_scanner", "plasma_etcher", "scrubber", "singular_compressor",
            "big_generator", "boiler", "mainframe", "electric_beehive", "entropy_converter"
    ));

    private static final String[] SIX_DIRECTIONS = new String[]{"north", "east", "south", "west", "up", "down"};
    private static final String[] FOUR_DIRECTIONS = new String[]{"left", "right", "up", "down"};

    private BlockModelClassifier() {
    }

    public static void clearCache() {
        CACHE.clear();
    }

    /**
     * Normalizes a model identifier or resource pack path into a standard {@code namespace:block/...} model ID.
     * Supports inputs such as:
     * <ul>
     *   <li>{@code electricity:block/vacuum_freezer/completed_on}</li>
     *   <li>{@code electricity/models/block/vacuum_freezer/completed_on.json}</li>
     *   <li>{@code assets/electricity/models/block/vacuum_freezer/completed_on.json}</li>
     * </ul>
     */
    public static String normalizeModelId(String raw) {
        if (raw == null || raw.isEmpty()) return null;
        String s = raw.trim().replace('\\', '/');
        if (s.startsWith("/")) {
            s = s.substring(1);
        }
        if (s.startsWith("assets/")) {
            s = s.substring("assets/".length());
        }
        if (s.endsWith(".json")) {
            s = s.substring(0, s.length() - 5);
        }
        int colon = s.indexOf(':');
        if (colon > 0) {
            String ns = s.substring(0, colon).toLowerCase(Locale.ROOT);
            String rest = s.substring(colon + 1);
            if (rest.startsWith("models/")) {
                rest = rest.substring("models/".length());
            }
            if ("viabridge".equals(ns) && rest.startsWith("twin/")) {
                String inner = rest.substring("twin/".length());
                int slash = inner.indexOf('/');
                if (slash > 0 && slash < inner.length() - 1) {
                    ns = inner.substring(0, slash).toLowerCase(Locale.ROOT);
                    rest = inner.substring(slash + 1);
                    if (rest.startsWith("models/")) {
                        rest = rest.substring("models/".length());
                    }
                }
            }
            return ns + ":" + rest;
        }
        int modelsIdx = s.indexOf("/models/");
        if (modelsIdx > 0) {
            String ns = s.substring(0, modelsIdx).toLowerCase(Locale.ROOT);
            String rest = s.substring(modelsIdx + "/models/".length());
            return ns + ":" + rest;
        }
        return "minecraft:" + s;
    }

    /**
     * Classifies a resource pack model reference into a {@link CustomBlockState}, or {@code null}
     * if the model is not a custom block model (e.g. vanilla block, item-only model, or abstract template).
     */
    public static CustomBlockState classify(String rawModelId) {
        String normalized = normalizeModelId(rawModelId);
        if (normalized == null) return null;

        CustomBlockState cached = CACHE.get(normalized);
        if (cached != null) {
            return cached == NULL_SENTINEL ? null : cached;
        }

        CustomBlockState computed = classifyUncached(normalized);
        CACHE.put(normalized, computed != null ? computed : NULL_SENTINEL);
        return computed;
    }

    private static CustomBlockState classifyUncached(String modelId) {
        int colon = modelId.indexOf(':');
        if (colon <= 0) return null;
        String ns = modelId.substring(0, colon);
        String rest = modelId.substring(colon + 1);

        // Ignore vanilla models and non-block (item/gui/font) models
        if ("minecraft".equals(ns) || !rest.startsWith("block/")) {
            return null;
        }

        String path = rest.substring("block/".length());
        if (path.isEmpty()) return null;

        String fullKey = ns + ":" + path;
        if (IGNORED_TEMPLATES.contains(fullKey)) {
            return null;
        }

        String resourcePath = ns + "/models/block/" + path + ".json";
        String[] segs = path.split("/");
        Map<String, String> props = new TreeMap<>();

        // 1. Special overlays
        if ("mechsandtechs".equals(ns) && segs.length == 2 && "destroy_stage".equals(segs[0])) {
            props.put("stage", segs[1]);
            return new CustomBlockState(ns, "destroy_stage", modelId, resourcePath, CustomBlockKind.OVERLAY, props, -1);
        }
        if ("pipes".equals(ns) && segs.length == 2 && "preview".equals(segs[0]) && isBitMask(segs[1], 6)) {
            int mask = parseSixBitMask(segs[1], props);
            return new CustomBlockState(ns, "preview", modelId, resourcePath, CustomBlockKind.OVERLAY, props, mask);
        }
        if ("electricity".equals(ns) && segs.length == 2 && "temp".equals(segs[0])) {
            props.put("level", segs[1]);
            return new CustomBlockState(ns, "temp", modelId, resourcePath, CustomBlockKind.OVERLAY, props, -1);
        }
        if ("steam".equals(ns) && segs.length == 3 && "boiler".equals(segs[0]) && isGridSize(segs[1])) {
            String lvl = segs[2];
            if ("16_without_down".equals(lvl)) {
                props.put("level", "16");
                props.put("without_down", "true");
            } else {
                props.put("level", lvl);
            }
            return new CustomBlockState(ns, "boiler/" + segs[1], modelId, resourcePath, CustomBlockKind.OVERLAY, props, -1);
        }

        // 2. 6-bit NESWUD connection mask leaf (pipes, wires, cables, fiber, entropy_node, connecting casings/glass, overclock)
        if (segs.length >= 2 && isBitMask(segs[segs.length - 1], 6)) {
            int mask = parseSixBitMask(segs[segs.length - 1], props);
            String base = join(segs, 0, segs.length - 1);
            CustomBlockKind kind;
            if (base.endsWith("_connecting")) {
                base = base.substring(0, base.length() - "_connecting".length());
                props.put("connected", "true");
                kind = CustomBlockKind.MULTIBLOCK_PART;
            } else if ("electricity".equals(ns) && base.startsWith("overclock/")) {
                kind = CustomBlockKind.ATTACHMENT;
            } else {
                kind = CustomBlockKind.CONDUIT;
            }
            return new CustomBlockState(ns, base, modelId, resourcePath, kind, props, mask);
        }

        // 3. 4-bit screen connection mask leaf (monitors / text_monitors)
        if (segs.length >= 2 && isBitMask(segs[segs.length - 1], 4)) {
            String bitStr = segs[segs.length - 1];
            props.put("connections", bitStr);
            for (int i = 0; i < 4; i++) {
                props.put(FOUR_DIRECTIONS[i], bitStr.charAt(i) == '1' ? "true" : "false");
            }
            String base = join(segs, 0, segs.length - 1);
            if (base.endsWith("/screen")) {
                base = base.substring(0, base.length() - "/screen".length());
                props.put("screen", "true");
            }
            return new CustomBlockState(ns, base, modelId, resourcePath, CustomBlockKind.BLOCK, props, -1);
        }

        // 4. Text monitor casing / extender aliases
        if ("general".equals(ns)) {
            if ("text_monitor/casing".equals(path)) {
                props.put("casing", "true");
                return new CustomBlockState(ns, "text_monitor", modelId, resourcePath, CustomBlockKind.BLOCK, props, -1);
            }
            if ("text_monitor_extender".equals(path)) {
                return new CustomBlockState(ns, "text_monitor/extender", modelId, resourcePath, CustomBlockKind.BLOCK, props, -1);
            }
            if ("text_monitor/extender/casing".equals(path)) {
                props.put("casing", "true");
                return new CustomBlockState(ns, "text_monitor/extender", modelId, resourcePath, CustomBlockKind.BLOCK, props, -1);
            }
        }

        // 5. Inventory leaf (e.g. pipes/bronze/fluid/inventory, electricity/wire/copper/inventory)
        if (segs.length >= 2 && "inventory".equals(segs[segs.length - 1])) {
            String base = join(segs, 0, segs.length - 1);
            props.put("inventory", "true");
            CustomBlockKind kind = CustomBlockKind.BLOCK;
            if ("pipes".equals(ns)
                    || ("electricity".equals(ns) && base.startsWith("wire/"))
                    || ("electric_storage".equals(ns) && base.startsWith("cable/"))
                    || ("computers".equals(ns) && base.startsWith("fiber/"))
                    || ("quantum".equals(ns) && "entropy_node".equals(base))) {
                kind = CustomBlockKind.CONDUIT;
            } else if ("electricity".equals(ns) && base.startsWith("overclock/")) {
                kind = CustomBlockKind.ATTACHMENT;
            }
            return new CustomBlockState(ns, base, modelId, resourcePath, kind, props, -1);
        }

        // 6. Directional leaves (servos, filters, ES buses/anchors/terminals/monitors, indicators, breakers, placers, elevators)
        if (segs.length >= 2 && DIRECTION_LEAVES.contains(segs[segs.length - 1])) {
            props.put("facing", segs[segs.length - 1]);
            int end = segs.length - 1;
            CustomBlockKind kind = CustomBlockKind.BLOCK;

            if ("pipes".equals(ns) && ("servo".equals(segs[0]) || "filter".equals(segs[0]))) {
                kind = CustomBlockKind.ATTACHMENT;
            } else if ("electric_storage".equals(ns)
                    && ("buses".equals(segs[0]) || "cable_anchor".equals(segs[0]) || "terminal".equals(segs[0]) || "monitor".equals(segs[0]))) {
                kind = CustomBlockKind.ATTACHMENT;
                if ("cable_anchor".equals(segs[0]) && end >= 2 && "fake".equals(segs[end - 1])) {
                    props.put("fake", "true");
                    end--;
                }
                if (end >= 2 && "rainbow".equals(segs[end - 1])) {
                    props.put("rainbow", "true");
                    end--;
                }
                if ("monitor".equals(segs[0]) && end >= 2 && ("locked".equals(segs[1]) || "unlocked".equals(segs[1]))) {
                    props.put("locked", "locked".equals(segs[1]) ? "true" : "false");
                    end = 1;
                }
            } else if ("electricity".equals(ns) && "indicator".equals(segs[0]) && end >= 2) {
                kind = CustomBlockKind.ATTACHMENT;
                props.put("mode", segs[1]);
                end = 1;
            }

            String base = join(segs, 0, end);
            return new CustomBlockState(ns, base, modelId, resourcePath, kind, props, -1);
        }

        // 7. SkyBlock sieve & barrel dynamic contents
        if ("skyblock".equals(ns) && segs.length >= 4 && "mech".equals(segs[0]) && "sieve".equals(segs[1])) {
            String tier = segs[2];
            if (segs.length == 4 && "sieve".equals(segs[3])) {
                props.put("material", "empty");
                props.put("stage", "0");
                return new CustomBlockState(ns, "mech/sieve/" + tier, modelId, resourcePath, CustomBlockKind.BLOCK, props, -1);
            }
            if (segs.length == 5) {
                props.put("material", segs[3]);
                props.put("stage", segs[4]);
                return new CustomBlockState(ns, "mech/sieve/" + tier, modelId, resourcePath, CustomBlockKind.BLOCK, props, -1);
            }
        }
        if ("skyblock".equals(ns) && segs.length >= 3 && "mech".equals(segs[0]) && "barrel".equals(segs[1])) {
            int idx = 2;
            boolean iron = false;
            if ("iron".equals(segs[idx])) {
                iron = true;
                idx++;
            }
            String base = iron ? "mech/barrel/iron" : "mech/barrel";
            if (idx < segs.length && "barrel".equals(segs[idx])) {
                props.put("fluid", "empty");
                props.put("stage", "0");
                return new CustomBlockState(ns, base, modelId, resourcePath, CustomBlockKind.BLOCK, props, -1);
            }
            if (idx < segs.length) {
                props.put("fluid", segs[idx]);
                idx++;
                if (idx < segs.length && "animation".equals(segs[idx])) {
                    props.put("animating", "true");
                    idx++;
                }
                if (idx < segs.length) {
                    props.put("stage", segs[idx]);
                }
                return new CustomBlockState(ns, base, modelId, resourcePath, CustomBlockKind.BLOCK, props, -1);
            }
        }

        // 8. Blast furnace coils: electricity:blast_furnace/coil/<mat>/(single|small_full|full|big_full)[_on]
        if ("electricity".equals(ns) && segs.length == 4 && "blast_furnace".equals(segs[0]) && "coil".equals(segs[1])) {
            String mat = segs[2];
            String leaf = segs[3];
            boolean active = false;
            if (leaf.endsWith("_on")) {
                active = true;
                leaf = leaf.substring(0, leaf.length() - 3);
            }
            props.put("variant", leaf);
            props.put("active", active ? "true" : "false");
            if (!"single".equals(leaf)) {
                props.put("formed", "true");
            }
            return new CustomBlockState(ns, "blast_furnace/coil/" + mat, modelId, resourcePath, CustomBlockKind.MULTIBLOCK_PART, props, -1);
        }

        // 8b. Formed multiblock casing shells (e.g. electricity:scrubber/full_top, scrubber/full_bottom -> scrubber/casing)
        if ("electricity".equals(ns) && segs.length == 2 && "scrubber".equals(segs[0])
                && ("full_top".equals(segs[1]) || "full_bottom".equals(segs[1]))) {
            props.put("formed", "true");
            props.put("section", "full_top".equals(segs[1]) ? "top" : "bottom");
            return new CustomBlockState(ns, "scrubber/casing", modelId, resourcePath, CustomBlockKind.MULTIBLOCK_PART, props, -1);
        }

        // 9. Multiblock completed subpaths (e.g. turbine/big/completed/fluid_on, water_pump/big/completed/0)
        if (segs.length >= 3 && "completed".equals(segs[segs.length - 2])) {
            String parent = join(segs, 0, segs.length - 2);
            String leaf = segs[segs.length - 1];
            props.put("completed", "true");
            if (leaf.endsWith("_on")) {
                props.put("active", "true");
                leaf = leaf.substring(0, leaf.length() - 3);
            } else if (!isAllDigits(leaf)) {
                props.put("active", "false");
            }
            if (isAllDigits(leaf)) {
                props.put("stage", leaf);
            } else {
                props.put("mode", leaf);
            }
            return new CustomBlockState(ns, parent + "/controller", modelId, resourcePath, CustomBlockKind.MULTIBLOCK_CONTROLLER, props, -1);
        }

        // 10. Multiblock controller / completed leaves
        if (segs.length >= 2) {
            String parent = join(segs, 0, segs.length - 1);
            String leaf = segs[segs.length - 1];
            if ("controller".equals(leaf) || "controller_on".equals(leaf) || "controller_completed".equals(leaf)
                    || "completed".equals(leaf) || "completed_on".equals(leaf)
                    || "completed_mirrored".equals(leaf) || "completed_mirrored_on".equals(leaf)
                    || "completed_old".equals(leaf)) {
                String ctrlName = ("bees".equals(ns) && "electric_beehive".equals(parent)) ? "core" : "controller";
                switch (leaf) {
                    case "controller" -> {
                        props.put("completed", "false");
                        props.put("active", "false");
                    }
                    case "controller_on" -> {
                        props.put("completed", "false");
                        props.put("active", "true");
                    }
                    case "controller_completed", "completed" -> {
                        props.put("completed", "true");
                        props.put("active", "false");
                    }
                    case "completed_on" -> {
                        props.put("completed", "true");
                        props.put("active", "true");
                    }
                    case "completed_mirrored" -> {
                        props.put("completed", "true");
                        props.put("active", "false");
                        props.put("mirrored", "true");
                    }
                    case "completed_mirrored_on" -> {
                        props.put("completed", "true");
                        props.put("active", "true");
                        props.put("mirrored", "true");
                    }
                    case "completed_old" -> {
                        props.put("completed", "true");
                        props.put("active", "false");
                        props.put("legacy", "true");
                    }
                }
                return new CustomBlockState(ns, parent + "/" + ctrlName, modelId, resourcePath, CustomBlockKind.MULTIBLOCK_CONTROLLER, props, -1);
            }
            if ("bees".equals(ns) && "electric_beehive".equals(parent) && "core".equals(leaf)) {
                props.put("completed", "false");
                return new CustomBlockState(ns, "electric_beehive/core", modelId, resourcePath, CustomBlockKind.MULTIBLOCK_CONTROLLER, props, -1);
            }
        }

        // 11. Growth / animation / progress stage numeric leaves (bonsai, washing_machine, water_pump, windmill/rotor, bronze_anvil)
        if (segs.length >= 2 && isAllDigits(segs[segs.length - 1])) {
            String parentPath = join(segs, 0, segs.length - 1);
            String parentFull = ns + ":" + parentPath;
            for (String prefix : STAGE_NUMERIC_PREFIXES) {
                if (parentFull.equals(prefix) || parentFull.startsWith(prefix)) {
                    props.put("stage", segs[segs.length - 1]);
                    return new CustomBlockState(ns, parentPath, modelId, resourcePath, CustomBlockKind.BLOCK, props, -1);
                }
            }
        }

        // 12. Generic state suffixes on leaf (_completed_on, _completed, _on, _off, _opened, _inventory, _actived, _finished, _maila)
        String leaf = segs[segs.length - 1];
        if (leaf.endsWith("_completed_on")) {
            leaf = leaf.substring(0, leaf.length() - "_completed_on".length());
            props.put("completed", "true");
            props.put("active", "true");
        } else if (leaf.endsWith("_completed")) {
            leaf = leaf.substring(0, leaf.length() - "_completed".length());
            props.put("completed", "true");
        } else if (leaf.endsWith("_on")) {
            leaf = leaf.substring(0, leaf.length() - "_on".length());
            props.put("active", "true");
        } else if (leaf.endsWith("_off")) {
            leaf = leaf.substring(0, leaf.length() - "_off".length());
            props.put("active", "false");
            props.put("formed", "true");
        } else if (leaf.endsWith("_opened")) {
            leaf = leaf.substring(0, leaf.length() - "_opened".length());
            props.put("open", "true");
        } else if (leaf.endsWith("_inventory")) {
            leaf = leaf.substring(0, leaf.length() - "_inventory".length());
            props.put("inventory", "true");
        } else if (leaf.endsWith("_actived")) {
            leaf = leaf.substring(0, leaf.length() - "_actived".length());
            props.put("stage", "active");
        } else if (leaf.endsWith("_finished")) {
            leaf = leaf.substring(0, leaf.length() - "_finished".length());
            props.put("stage", "finished");
        } else if (leaf.endsWith("_maila")) {
            leaf = leaf.substring(0, leaf.length() - "_maila".length());
            props.put("variant", "maila");
        }

        String canonicalPath = segs.length > 1
                ? join(segs, 0, segs.length - 1) + "/" + leaf
                : leaf;

        CustomBlockKind kind = CustomBlockKind.BLOCK;
        if (segs.length > 1) {
            if (MULTIBLOCK_PART_LEAVES.contains(leaf)
                    || leaf.startsWith("power_unit")
                    || leaf.startsWith("generator_")
                    || MULTIBLOCK_ROOTS.contains(segs[0])
                    || (segs.length >= 3 && "big".equals(segs[1]))) {
                kind = CustomBlockKind.MULTIBLOCK_PART;
            }
        }

        return new CustomBlockState(ns, canonicalPath, modelId, resourcePath, kind, props, -1);
    }

    private static int parseSixBitMask(String bits, Map<String, String> props) {
        props.put("connections", bits);
        int mask = 0;
        for (int i = 0; i < 6; i++) {
            boolean set = bits.charAt(i) == '1';
            props.put(SIX_DIRECTIONS[i], set ? "true" : "false");
            if (set) {
                mask |= (1 << (5 - i));
            }
        }
        return mask;
    }

    private static boolean isBitMask(String s, int length) {
        if (s == null || s.length() != length) return false;
        for (int i = 0; i < length; i++) {
            char c = s.charAt(i);
            if (c != '0' && c != '1') return false;
        }
        return true;
    }

    private static boolean isAllDigits(String s) {
        if (s == null || s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    private static boolean isGridSize(String s) {
        return s.length() == 3
                && s.charAt(1) == 'x'
                && s.charAt(0) >= '0' && s.charAt(0) <= '9'
                && s.charAt(2) >= '0' && s.charAt(2) <= '9';
    }

    private static String join(String[] arr, int from, int toExclusive) {
        if (toExclusive - from == 1) return arr[from];
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < toExclusive; i++) {
            if (i > from) sb.append('/');
            sb.append(arr[i]);
        }
        return sb.toString();
    }

    /**
     * Returns the canonical multiblock root prefix (e.g. {@code computers:mainframe},
     * {@code electricity:vacuum_freezer}, {@code electricity:turbine/big}) for a multiblock
     * controller or part, or {@code null} if {@code state} is not part of a multiblock.
     */
    public static String getMultiblockRoot(CustomBlockState state) {
        if (state == null) return null;
        CustomBlockKind kind = state.getKind();
        if (kind != CustomBlockKind.MULTIBLOCK_CONTROLLER && kind != CustomBlockKind.MULTIBLOCK_PART) {
            return null;
        }
        String path = state.getPath();
        if (path == null || path.isEmpty()) return null;
        String[] segs = path.split("/");
        if (segs.length < 2) return null;
        String ns = state.getNamespace();
        if (segs.length >= 3 && "big".equals(segs[1])) {
            return ns + ":" + segs[0] + "/big";
        }
        if ("electricity".equals(ns) && segs.length >= 3 && "blast_furnace".equals(segs[0]) && "coil".equals(segs[1])) {
            return ns + ":blast_furnace";
        }
        return ns + ":" + segs[0];
    }

    /**
     * Returns {@code true} if {@code state} represents a formed homogeneous multi-block part shell
     * (every covered barrier block in its bounding box is the exact same block type, e.g. blast furnace
     * coil rings or scrubber casing shells).
     */
    public static boolean isHomogeneousMultiblockShell(CustomBlockState state) {
        if (state == null || state.getKind() != CustomBlockKind.MULTIBLOCK_PART) {
            return false;
        }
        if (!state.getBoolean("formed")) {
            return false;
        }
        String id = state.getBlockId();
        return id.startsWith("electricity:blast_furnace/coil/") || "electricity:scrubber/casing".equals(id);
    }

    /**
     * Returns {@code true} if {@code state} is a whole-structure assembled multiblock controller
     * (e.g. {@code computers:mainframe/completed}, {@code electricity:vacuum_freezer/completed}).
     */
    public static boolean isWholeMultiblockCompleted(CustomBlockState state) {
        return state != null
                && state.getKind() == CustomBlockKind.MULTIBLOCK_CONTROLLER
                && state.isCompleted();
    }

    /**
     * Maps a custom item-model ID (e.g. {@code pipes:item/bronze/servo}, {@code electric_storage:item/terminal},
     * {@code bonsai:item/oak_bonsai}) to the canonical block ID it places in the world, or {@code null} if unknown.
     */
    public static String classifyItemModelToBlockId(String rawModelId) {
        String modelId = normalizeModelId(rawModelId);
        if (modelId == null) return null;
        int colon = modelId.indexOf(':');
        if (colon <= 0) return null;
        String ns = modelId.substring(0, colon);
        String rest = modelId.substring(colon + 1);
        if ("minecraft".equals(ns)) return null;

        if (rest.startsWith("block/")) {
            CustomBlockState state = classify(modelId);
            return state != null ? state.getBlockId() : null;
        }
        if (!rest.startsWith("item/")) {
            return null;
        }

        String itemPath = rest.substring("item/".length());
        if (itemPath.isEmpty()) return null;

        // pipes:item/<material>/servo -> pipes:servo/<material>
        // pipes:item/<material>/filter -> pipes:filter/<material>
        if ("pipes".equals(ns)) {
            String[] segs = itemPath.split("/");
            if (segs.length == 2 && ("servo".equals(segs[1]) || "filter".equals(segs[1]))) {
                return "pipes:" + segs[1] + "/" + segs[0];
            }
        }

        // electric_storage:item/* attachments
        if ("electric_storage".equals(ns)) {
            return switch (itemPath) {
                case "terminal" -> "electric_storage:terminal/default";
                case "crafting_terminal" -> "electric_storage:terminal/crafting";
                case "pattern_encoding_terminal" -> "electric_storage:terminal/pattern_encoding";
                case "import_bus" -> "electric_storage:buses/import";
                case "export_bus" -> "electric_storage:buses/export";
                case "monitor" -> "electric_storage:monitor";
                case "cable_anchor" -> "electric_storage:cable_anchor";
                default -> ns + ":" + itemPath;
            };
        }

        // bonsai:item/<tree>_bonsai -> bonsai:<tree>_bonsai, and generic <ns>:item/<path> -> <ns>:<path>
        return ns + ":" + itemPath;
    }

    /**
     * Returns {@code true} for shared/placeholder textures (frames, empty slots, vanilla textures)
     * that must not be used to equate two unrelated custom blocks.
     */
    public static boolean isGenericSharedTexture(String rawTextureId) {
        String tex = normalizeTextureId(rawTextureId);
        if (tex == null || tex.isEmpty()) return true;
        if (tex.startsWith("minecraft:")) return true;
        if (tex.endsWith("/empty") || tex.endsWith("_empty")) return true;
        if (tex.startsWith("electricity:block/frame/")
                || tex.startsWith("steam:block/frame/")
                || tex.startsWith("general:block/mech_frame/")
                || tex.equals("electricity:block/overclock/0")
                || tex.equals("electricity:block/overclock/empty")
                || tex.startsWith("mechsandtechs:block/destroy_stage/")) {
            return true;
        }
        return false;
    }

    public static String normalizeTextureId(String raw) {
        if (raw == null || raw.isEmpty()) return null;
        String s = raw.trim().replace('\\', '/');
        if (s.startsWith("#")) return null;
        if (s.endsWith(".png")) {
            s = s.substring(0, s.length() - 4);
        }
        if (s.indexOf(':') < 0) {
            return "minecraft:" + s;
        }
        return s.toLowerCase(Locale.ROOT);
    }

    /**
     * Produces a canonical texture stem for fuzzy texture comparison across block states
     * (e.g. {@code electricity:block/furnace_on} -> {@code electricity:furnace},
     * {@code pipes:block/fluid/bronze} -> {@code pipes:fluid/bronze},
     * {@code bonsai:block/oak_bonsai/4} -> {@code bonsai:oak_bonsai}).
     */
    public static String normalizeTextureStem(String rawTextureId) {
        String tex = normalizeTextureId(rawTextureId);
        if (tex == null) return null;
        int colon = tex.indexOf(':');
        if (colon <= 0) return tex;
        String ns = tex.substring(0, colon);
        String path = tex.substring(colon + 1);
        if (path.startsWith("block/")) {
            path = path.substring("block/".length());
        } else if (path.startsWith("item/")) {
            path = path.substring("item/".length());
        }

        String[] segs = path.split("/");
        int end = segs.length;
        // Strip trailing bitmask, direction, or inventory/stage segments
        if (end >= 2) {
            String last = segs[end - 1];
            if (isBitMask(last, 6) || isBitMask(last, 4) || "inventory".equals(last) || DIRECTION_LEAVES.contains(last)) {
                end--;
            } else if (isAllDigits(last) && "bonsai".equals(ns)) {
                end--;
            }
        }
        if (end <= 0) return ns + ":" + path;

        String leaf = segs[end - 1];
        if (leaf.endsWith("_completed_mirrored_on")) {
            leaf = leaf.substring(0, leaf.length() - "_completed_mirrored_on".length());
        } else if (leaf.endsWith("_completed_mirrored")) {
            leaf = leaf.substring(0, leaf.length() - "_completed_mirrored".length());
        } else if (leaf.endsWith("_completed_on")) {
            leaf = leaf.substring(0, leaf.length() - "_completed_on".length());
        } else if (leaf.endsWith("_completed")) {
            leaf = leaf.substring(0, leaf.length() - "_completed".length());
        } else if (leaf.endsWith("_on")) {
            leaf = leaf.substring(0, leaf.length() - "_on".length());
        } else if (leaf.endsWith("_off")) {
            leaf = leaf.substring(0, leaf.length() - "_off".length());
        } else if (leaf.endsWith("_opened")) {
            leaf = leaf.substring(0, leaf.length() - "_opened".length());
        } else if (leaf.endsWith("_inventory")) {
            leaf = leaf.substring(0, leaf.length() - "_inventory".length());
        } else if (leaf.endsWith("_actived")) {
            leaf = leaf.substring(0, leaf.length() - "_actived".length());
        } else if (leaf.endsWith("_finished")) {
            leaf = leaf.substring(0, leaf.length() - "_finished".length());
        }

        // Map completed/completed_on leaf inside multiblock directory to controller
        if (end >= 2 && ("completed".equals(leaf) || "completed_on".equals(leaf) || "completed_mirrored".equals(leaf)
                || "completed_mirrored_on".equals(leaf) || "controller".equals(leaf) || "controller_on".equals(leaf))) {
            leaf = "controller";
        }

        if (leaf.isEmpty() && end > 1) {
            return ns + ":" + join(segs, 0, end - 1);
        }
        if (end == 1) {
            return ns + ":" + leaf;
        }
        return ns + ":" + join(segs, 0, end - 1) + "/" + leaf;
    }
}
