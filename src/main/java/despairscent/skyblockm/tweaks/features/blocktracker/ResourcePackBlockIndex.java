package despairscent.skyblockm.tweaks.features.blocktracker;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import despairscent.skyblockm.tweaks.features.nuclearcalculator.ModelDataHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static despairscent.skyblockm.tweaks.ModUtils.LOGGER;

/**
 * Dynamically indexes the active Minecraft {@link ResourceManager} on every resource reload
 * to map {@code (Item + CustomModelData)} and vanilla {@link BlockState} overrides directly
 * to their resource pack model IDs and classified {@link CustomBlockState}s.
 * <p>
 * Supports both Minecraft 1.21.4+ {@code assets/<ns>/items/*.json} item model definitions
 * and legacy &lt;=1.21.3 {@code assets/<ns>/models/item/*.json} override predicates,
 * plus {@code assets/<ns>/blockstates/*.json} across all supported versions.
 */
public final class ResourcePackBlockIndex {

    private static final class CmdEntry {
        final float threshold;
        final String modelId;
        final CustomBlockState blockState;

        CmdEntry(float threshold, String modelId, CustomBlockState blockState) {
            this.threshold = threshold;
            this.modelId = modelId;
            this.blockState = blockState;
        }
    }

    private static final class ItemModelTable {
        final String fallbackModelId;
        final CustomBlockState fallbackBlockState;
        final float[] thresholds;
        final String[] modelIds;
        final CustomBlockState[] blockStates;

        ItemModelTable(String fallbackModelId, CustomBlockState fallbackBlockState, List<CmdEntry> entries) {
            this.fallbackModelId = fallbackModelId;
            this.fallbackBlockState = fallbackBlockState;
            if (entries == null || entries.isEmpty()) {
                this.thresholds = new float[0];
                this.modelIds = new String[0];
                this.blockStates = new CustomBlockState[0];
            } else {
                entries.sort(Comparator.comparingDouble(e -> e.threshold));
                // Keep last entry for duplicate thresholds (matches vanilla behavior)
                List<CmdEntry> dedup = new ArrayList<>(entries.size());
                for (CmdEntry e : entries) {
                    if (!dedup.isEmpty() && dedup.get(dedup.size() - 1).threshold == e.threshold) {
                        dedup.set(dedup.size() - 1, e);
                    } else {
                        dedup.add(e);
                    }
                }
                int n = dedup.size();
                this.thresholds = new float[n];
                this.modelIds = new String[n];
                this.blockStates = new CustomBlockState[n];
                for (int i = 0; i < n; i++) {
                    CmdEntry e = dedup.get(i);
                    this.thresholds[i] = e.threshold;
                    this.modelIds[i] = e.modelId;
                    this.blockStates[i] = e.blockState;
                }
            }
        }

        int findIndex(float cmd) {
            if (thresholds.length == 0) return -1;
            int idx = Arrays.binarySearch(thresholds, cmd);
            if (idx >= 0) return idx;
            int insertionPoint = -idx - 1;
            return insertionPoint - 1;
        }

        CustomBlockState resolveBlockState(boolean hasCmd, float cmd) {
            if (hasCmd && thresholds.length > 0) {
                int idx = findIndex(cmd);
                if (idx >= 0) {
                    return blockStates[idx];
                }
            }
            return fallbackBlockState;
        }

        String resolveModelId(boolean hasCmd, float cmd) {
            if (hasCmd && thresholds.length > 0) {
                int idx = findIndex(cmd);
                if (idx >= 0) {
                    return modelIds[idx];
                }
            }
            return fallbackModelId;
        }
    }

    private static final class BlockStateVariantRule {
        final Map<String, String> requiredProperties;
        final CustomBlockState customState;

        BlockStateVariantRule(Map<String, String> requiredProperties, CustomBlockState customState) {
            this.requiredProperties = requiredProperties;
            this.customState = customState;
        }

        boolean matches(BlockState state) {
            for (Map.Entry<String, String> req : requiredProperties.entrySet()) {
                String propName = req.getKey();
                String expectedVal = req.getValue();
                boolean matched = false;
                for (Property<?> prop : state.getProperties()) {
                    if (prop.getName().equals(propName)) {
                        String actualVal = getPropertyValueName(state, prop);
                        matched = expectedVal.equals(actualVal);
                        break;
                    }
                }
                if (!matched) return false;
            }
            return true;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String getPropertyValueName(BlockState state, Property prop) {
        Comparable val = state.getValue(prop);
        return prop.getName(val);
    }

    public static final class Snapshot {
        final Map<String, ItemModelTable> itemTables;
        final Map<String, List<BlockStateVariantRule>> blockStateRules;
        final Set<String> overriddenVanillaBlocks;
        final int totalMappedModels;
        final int uniqueBlockTypes;
        final long reloadDurationMs;

        static final Snapshot EMPTY = new Snapshot(
                Collections.emptyMap(),
                Collections.emptyMap(),
                Collections.emptySet(),
                0,
                0,
                0L
        );

        Snapshot(
                Map<String, ItemModelTable> itemTables,
                Map<String, List<BlockStateVariantRule>> blockStateRules,
                Set<String> overriddenVanillaBlocks,
                int totalMappedModels,
                int uniqueBlockTypes,
                long reloadDurationMs
        ) {
            this.itemTables = itemTables;
            this.blockStateRules = blockStateRules;
            this.overriddenVanillaBlocks = overriddenVanillaBlocks;
            this.totalMappedModels = totalMappedModels;
            this.uniqueBlockTypes = uniqueBlockTypes;
            this.reloadDurationMs = reloadDurationMs;
        }

        public int getIndexedItemCount() {
            return itemTables.size();
        }

        public int getOverriddenBlockCount() {
            return overriddenVanillaBlocks.size();
        }

        public int getTotalMappedModels() {
            return totalMappedModels;
        }

        public int getUniqueBlockTypes() {
            return uniqueBlockTypes;
        }

        public long getReloadDurationMs() {
            return reloadDurationMs;
        }
    }

    private static volatile Snapshot current = Snapshot.EMPTY;

    private ResourcePackBlockIndex() {
    }

    public static Snapshot getSnapshot() {
        return current;
    }

    public static boolean isLoaded() {
        return current.totalMappedModels > 0 || !current.overriddenVanillaBlocks.isEmpty();
    }

    /**
     * Rebuilds the index from the active {@link ResourceManager}.
     */
    public static void reload(ResourceManager manager) {
        if (manager == null) {
            current = Snapshot.EMPTY;
            return;
        }
        long startNs = System.nanoTime();
        BlockModelClassifier.clearCache();

        Map<String, ItemModelTable> itemTables = new HashMap<>();
        Set<String> uniqueBlockIds = new HashSet<>();
        int[] mappedModelCount = new int[]{0};

        //? if >=1.21.4 {
        loadModernItemDefinitions(manager, itemTables, uniqueBlockIds, mappedModelCount);
        //?} else {
        /*loadLegacyItemModels(manager, itemTables, uniqueBlockIds, mappedModelCount);
        *///?}

        Map<String, List<BlockStateVariantRule>> blockStateRules = new HashMap<>();
        Set<String> overriddenVanillaBlocks = new HashSet<>();
        loadBlockStateOverrides(manager, blockStateRules, overriddenVanillaBlocks, uniqueBlockIds, mappedModelCount);

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        current = new Snapshot(
                Collections.unmodifiableMap(itemTables),
                Collections.unmodifiableMap(blockStateRules),
                Collections.unmodifiableSet(overriddenVanillaBlocks),
                mappedModelCount[0],
                uniqueBlockIds.size(),
                elapsedMs
        );

        LOGGER.info(
                "SkyBlockM BlockTracker: Indexed {} custom block models ({} unique blocks) across {} items and {} vanilla blockstate overrides in {} ms.",
                mappedModelCount[0], uniqueBlockIds.size(), itemTables.size(), overriddenVanillaBlocks.size(), elapsedMs
        );
    }

    /**
     * Resolves an {@link ItemStack} (e.g. from a Display.ItemDisplay or inventory) into its {@link CustomBlockState}.
     */
    public static CustomBlockState resolveItemStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        Snapshot snap = current;
        if (snap.itemTables.isEmpty()) return null;

        String itemModelKey = getItemModelKey(stack);
        if (itemModelKey == null) return null;

        ItemModelTable table = snap.itemTables.get(itemModelKey);
        if (table == null) return null;

        float cmd = getCustomModelDataFloat(stack);
        boolean hasCmd = !Float.isNaN(cmd);
        return table.resolveBlockState(hasCmd, hasCmd ? cmd : 0.0f);
    }

    /**
     * Resolves an {@link ItemStack} to the raw resource pack model ID (even if not a block model), or {@code null}.
     */
    public static String resolveItemModelId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        Snapshot snap = current;
        String itemModelKey = getItemModelKey(stack);
        if (itemModelKey == null) return null;

        ItemModelTable table = snap.itemTables.get(itemModelKey);
        if (table == null) return null;

        float cmd = getCustomModelDataFloat(stack);
        boolean hasCmd = !Float.isNaN(cmd);
        return table.resolveModelId(hasCmd, hasCmd ? cmd : 0.0f);
    }

    /**
     * Fast O(1) check whether a vanilla {@link Block} has any custom resource pack blockstate overrides.
     */
    public static boolean isOverriddenVanillaBlock(Block block) {
        if (block == null) return false;
        Snapshot snap = current;
        if (snap.overriddenVanillaBlocks.isEmpty()) return false;
        String id = BuiltInRegistries.BLOCK.getKey(block).toString();
        return snap.overriddenVanillaBlocks.contains(id);
    }

    /**
     * Resolves a vanilla {@link BlockState} against resource pack {@code blockstates/*.json} custom overrides
     * (e.g. {@code decor:block/railing_yellow} on {@code minecraft:iron_trapdoor}).
     */
    public static CustomBlockState resolveBlockState(BlockState state) {
        if (state == null) return null;
        Snapshot snap = current;
        if (snap.blockStateRules.isEmpty()) return null;

        String blockKey = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        List<BlockStateVariantRule> rules = snap.blockStateRules.get(blockKey);
        if (rules == null || rules.isEmpty()) return null;

        for (BlockStateVariantRule rule : rules) {
            if (rule.matches(state)) {
                return rule.customState;
            }
        }
        return null;
    }

    /**
     * Directly resolves a model ID or resource pack path (e.g. {@code electricity/models/block/vacuum_freezer/completed_on.json})
     * into its {@link CustomBlockState}.
     */
    public static CustomBlockState resolveModelPath(String modelPath) {
        return BlockModelClassifier.classify(modelPath);
    }

    public static String getItemModelKey(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        //? if >=1.21.3 {
        try {
            var itemModel = stack.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
            if (itemModel != null) {
                return itemModel.toString();
            }
        } catch (Throwable ignored) {}
        //?}
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static float getCustomModelDataFloat(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return Float.NaN;
        //? if >=1.21.4 {
        try {
            net.minecraft.world.item.component.CustomModelData comp =
                    stack.get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
            if (comp != null && !comp.floats().isEmpty()) {
                return comp.floats().get(0);
            }
        } catch (Throwable ignored) {}
        //?}
        int intCmd = ModelDataHelper.getCustomModelData(stack);
        return intCmd >= 0 ? (float) intCmd : Float.NaN;
    }

    //? if >=1.21.4 {
    private static void loadModernItemDefinitions(
            ResourceManager manager,
            Map<String, ItemModelTable> outTables,
            Set<String> uniqueBlockIds,
            int[] mappedModelCount
    ) {
        var resources = manager.listResources("items", id -> id.getPath().endsWith(".json"));
        for (var entry : resources.entrySet()) {
            var id = entry.getKey();
            Resource resource = entry.getValue();
            String path = id.getPath();
            if (!path.startsWith("items/") || !path.endsWith(".json")) continue;
            String itemName = path.substring("items/".length(), path.length() - 5);
            String itemKey = id.getNamespace() + ":" + itemName;

            try (Reader reader = resource.openAsReader()) {
                JsonElement rootEl = JsonParser.parseReader(reader);
                if (!rootEl.isJsonObject()) continue;
                JsonObject root = rootEl.getAsJsonObject();
                JsonElement modelEl = root.get("model");
                if (modelEl == null || !modelEl.isJsonObject()) continue;

                List<CmdEntry> entries = new ArrayList<>();
                String[] fallbackHolder = new String[]{null};
                extractModernItemModels(modelEl.getAsJsonObject(), entries, fallbackHolder);

                CustomBlockState fallbackBlock = fallbackHolder[0] != null
                        ? BlockModelClassifier.classify(fallbackHolder[0]) : null;
                boolean hasAnyCustomBlock = fallbackBlock != null;
                if (fallbackBlock != null) {
                    uniqueBlockIds.add(fallbackBlock.getBlockId());
                    mappedModelCount[0]++;
                }
                for (CmdEntry cmdEntry : entries) {
                    if (cmdEntry.blockState != null) {
                        hasAnyCustomBlock = true;
                        uniqueBlockIds.add(cmdEntry.blockState.getBlockId());
                        mappedModelCount[0]++;
                    }
                }
                if (hasAnyCustomBlock) {
                    outTables.put(itemKey, new ItemModelTable(fallbackHolder[0], fallbackBlock, entries));
                }
            } catch (Exception e) {
                LOGGER.debug("SkyBlockM BlockTracker: Failed to parse item definition {}: {}", id, e.getMessage());
            }
        }
    }

    private static void extractModernItemModels(JsonObject node, List<CmdEntry> entries, String[] fallbackHolder) {
        if (node == null) return;
        String type = getString(node, "type");
        if (type == null) return;
        String normType = stripMinecraftPrefix(type);

        switch (normType) {
            case "model" -> {
                String modelId = BlockModelClassifier.normalizeModelId(getString(node, "model"));
                if (modelId != null && fallbackHolder[0] == null) {
                    fallbackHolder[0] = modelId;
                }
            }
            case "composite" -> {
                JsonArray models = getArray(node, "models");
                if (models != null) {
                    for (JsonElement el : models) {
                        if (el.isJsonObject()) {
                            extractModernItemModels(el.getAsJsonObject(), entries, fallbackHolder);
                        }
                    }
                }
            }
            case "range_dispatch" -> {
                String prop = stripMinecraftPrefix(getString(node, "property"));
                int index = node.has("index") && node.get("index").isJsonPrimitive() ? node.get("index").getAsInt() : 0;
                if ("custom_model_data".equals(prop) && index == 0) {
                    if (node.has("fallback") && node.get("fallback").isJsonObject()) {
                        String fb = extractDirectModelId(node.getAsJsonObject("fallback"));
                        if (fb != null && fallbackHolder[0] == null) {
                            fallbackHolder[0] = fb;
                        }
                    }
                    JsonArray arr = getArray(node, "entries");
                    if (arr != null) {
                        for (JsonElement el : arr) {
                            if (!el.isJsonObject()) continue;
                            JsonObject obj = el.getAsJsonObject();
                            if (!obj.has("threshold") || !obj.has("model") || !obj.get("model").isJsonObject()) continue;
                            float threshold = obj.get("threshold").getAsFloat();
                            String modelId = extractDirectModelId(obj.getAsJsonObject("model"));
                            if (modelId != null) {
                                CustomBlockState state = BlockModelClassifier.classify(modelId);
                                entries.add(new CmdEntry(threshold, modelId, state));
                            }
                        }
                    }
                } else if (node.has("fallback") && node.get("fallback").isJsonObject()) {
                    extractModernItemModels(node.getAsJsonObject("fallback"), entries, fallbackHolder);
                }
            }
            case "select" -> {
                String prop = stripMinecraftPrefix(getString(node, "property"));
                if ("display_context".equals(prop)) {
                    // Skip GUI-only overlay branches (e.g. ViaBridge); check non-gui cases or fallback
                    JsonArray cases = getArray(node, "cases");
                    if (cases != null) {
                        for (JsonElement el : cases) {
                            if (!el.isJsonObject()) continue;
                            JsonObject c = el.getAsJsonObject();
                            if (isGuiOnlyWhen(c.get("when"))) continue;
                            if (c.has("model") && c.get("model").isJsonObject()) {
                                extractModernItemModels(c.getAsJsonObject("model"), entries, fallbackHolder);
                            }
                        }
                    }
                }
                if (node.has("fallback") && node.get("fallback").isJsonObject()) {
                    extractModernItemModels(node.getAsJsonObject("fallback"), entries, fallbackHolder);
                }
            }
            case "condition" -> {
                if (node.has("on_false") && node.get("on_false").isJsonObject()) {
                    extractModernItemModels(node.getAsJsonObject("on_false"), entries, fallbackHolder);
                }
                if (entries.isEmpty() && fallbackHolder[0] == null && node.has("on_true") && node.get("on_true").isJsonObject()) {
                    extractModernItemModels(node.getAsJsonObject("on_true"), entries, fallbackHolder);
                }
            }
            default -> {
                // Special or empty models do not map to custom block models
            }
        }
    }

    private static String extractDirectModelId(JsonObject node) {
        if (node == null) return null;
        String type = stripMinecraftPrefix(getString(node, "type"));
        if ("model".equals(type)) {
            return BlockModelClassifier.normalizeModelId(getString(node, "model"));
        }
        if ("composite".equals(type)) {
            JsonArray models = getArray(node, "models");
            if (models != null) {
                for (JsonElement el : models) {
                    if (el.isJsonObject()) {
                        String found = extractDirectModelId(el.getAsJsonObject());
                        if (found != null) return found;
                    }
                }
            }
        }
        if ("condition".equals(type)) {
            if (node.has("on_false") && node.get("on_false").isJsonObject()) {
                String found = extractDirectModelId(node.getAsJsonObject("on_false"));
                if (found != null) return found;
            }
            if (node.has("on_true") && node.get("on_true").isJsonObject()) {
                return extractDirectModelId(node.getAsJsonObject("on_true"));
            }
        }
        if ("select".equals(type)) {
            if (node.has("fallback") && node.get("fallback").isJsonObject()) {
                return extractDirectModelId(node.getAsJsonObject("fallback"));
            }
        }
        return null;
    }

    private static boolean isGuiOnlyWhen(JsonElement when) {
        if (when == null) return false;
        if (when.isJsonPrimitive()) {
            return "gui".equalsIgnoreCase(when.getAsString());
        }
        if (when.isJsonArray()) {
            JsonArray arr = when.getAsJsonArray();
            if (arr.isEmpty()) return false;
            for (JsonElement el : arr) {
                if (!el.isJsonPrimitive() || !"gui".equalsIgnoreCase(el.getAsString())) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }
    //?} else {
    /*private static void loadLegacyItemModels(
            ResourceManager manager,
            Map<String, ItemModelTable> outTables,
            Set<String> uniqueBlockIds,
            int[] mappedModelCount
    ) {
        var resources = manager.listResources("models/item", id -> id.getPath().endsWith(".json"));
        for (var entry : resources.entrySet()) {
            var id = entry.getKey();
            Resource resource = entry.getValue();
            String path = id.getPath();
            if (!path.startsWith("models/item/") || !path.endsWith(".json")) continue;
            String itemName = path.substring("models/item/".length(), path.length() - 5);
            String itemKey = id.getNamespace() + ":" + itemName;

            try (Reader reader = resource.openAsReader()) {
                JsonElement rootEl = JsonParser.parseReader(reader);
                if (!rootEl.isJsonObject()) continue;
                JsonObject root = rootEl.getAsJsonObject();
                JsonArray overrides = getArray(root, "overrides");
                if (overrides == null || overrides.isEmpty()) continue;

                List<CmdEntry> entries = new ArrayList<>();
                boolean hasAnyCustomBlock = false;
                for (JsonElement el : overrides) {
                    if (!el.isJsonObject()) continue;
                    JsonObject ov = el.getAsJsonObject();
                    if (!ov.has("predicate") || !ov.get("predicate").isJsonObject()) continue;
                    JsonObject pred = ov.getAsJsonObject("predicate");
                    if (!pred.has("custom_model_data") || !pred.get("custom_model_data").isJsonPrimitive()) continue;
                    // Ignore multi-predicate overrides if they also depend on unrelated dynamic predicates
                    String modelId = BlockModelClassifier.normalizeModelId(getString(ov, "model"));
                    if (modelId == null) continue;
                    float cmd = pred.get("custom_model_data").getAsFloat();
                    CustomBlockState state = BlockModelClassifier.classify(modelId);
                    entries.add(new CmdEntry(cmd, modelId, state));
                    if (state != null) {
                        hasAnyCustomBlock = true;
                        uniqueBlockIds.add(state.getBlockId());
                        mappedModelCount[0]++;
                    }
                }
                if (hasAnyCustomBlock) {
                    outTables.put(itemKey, new ItemModelTable(null, null, entries));
                }
            } catch (Exception e) {
                LOGGER.debug("SkyBlockM BlockTracker: Failed to parse legacy item model {}: {}", id, e.getMessage());
            }
        }
    }
    *///?}

    private static void loadBlockStateOverrides(
            ResourceManager manager,
            Map<String, List<BlockStateVariantRule>> outRules,
            Set<String> overriddenVanillaBlocks,
            Set<String> uniqueBlockIds,
            int[] mappedModelCount
    ) {
        var resources = manager.listResources("blockstates", id -> id.getPath().endsWith(".json"));
        for (var entry : resources.entrySet()) {
            var id = entry.getKey();
            Resource resource = entry.getValue();
            String path = id.getPath();
            if (!path.startsWith("blockstates/") || !path.endsWith(".json")) continue;
            String blockName = path.substring("blockstates/".length(), path.length() - 5);
            String blockKey = id.getNamespace() + ":" + blockName;

            try (Reader reader = resource.openAsReader()) {
                JsonElement rootEl = JsonParser.parseReader(reader);
                if (!rootEl.isJsonObject()) continue;
                JsonObject root = rootEl.getAsJsonObject();
                if (!root.has("variants") || !root.get("variants").isJsonObject()) continue;

                JsonObject variants = root.getAsJsonObject("variants");
                List<BlockStateVariantRule> rules = new ArrayList<>();
                for (Map.Entry<String, JsonElement> varEntry : variants.entrySet()) {
                    String modelRaw = extractVariantModel(varEntry.getValue());
                    if (modelRaw == null) continue;
                    CustomBlockState customState = BlockModelClassifier.classify(modelRaw);
                    if (customState == null) continue;

                    Map<String, String> reqProps = parseVariantKey(varEntry.getKey());
                    rules.add(new BlockStateVariantRule(reqProps, customState));
                    uniqueBlockIds.add(customState.getBlockId());
                    mappedModelCount[0]++;
                }
                if (!rules.isEmpty()) {
                    outRules.put(blockKey, Collections.unmodifiableList(rules));
                    overriddenVanillaBlocks.add(blockKey);
                }
            } catch (Exception e) {
                LOGGER.debug("SkyBlockM BlockTracker: Failed to parse blockstate {}: {}", id, e.getMessage());
            }
        }
    }

    private static String extractVariantModel(JsonElement el) {
        if (el == null) return null;
        if (el.isJsonObject()) {
            return getString(el.getAsJsonObject(), "model");
        }
        if (el.isJsonArray()) {
            JsonArray arr = el.getAsJsonArray();
            if (!arr.isEmpty() && arr.get(0).isJsonObject()) {
                return getString(arr.get(0).getAsJsonObject(), "model");
            }
        }
        return null;
    }

    private static Map<String, String> parseVariantKey(String key) {
        if (key == null || key.isEmpty()) return Collections.emptyMap();
        Map<String, String> map = new HashMap<>();
        String[] parts = key.split(",");
        for (String part : parts) {
            int eq = part.indexOf('=');
            if (eq > 0 && eq < part.length() - 1) {
                map.put(part.substring(0, eq).trim(), part.substring(eq + 1).trim());
            }
        }
        return map;
    }

    private static String stripMinecraftPrefix(String s) {
        if (s == null) return null;
        String lower = s.toLowerCase(Locale.ROOT);
        return lower.startsWith("minecraft:") ? lower.substring("minecraft:".length()) : lower;
    }

    private static String getString(JsonObject obj, String member) {
        if (obj == null || !obj.has(member)) return null;
        JsonElement el = obj.get(member);
        return el.isJsonPrimitive() ? el.getAsString() : null;
    }

    private static JsonArray getArray(JsonObject obj, String member) {
        if (obj == null || !obj.has(member)) return null;
        JsonElement el = obj.get(member);
        return el.isJsonArray() ? el.getAsJsonArray() : null;
    }
}
