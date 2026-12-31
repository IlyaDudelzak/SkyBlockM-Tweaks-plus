package despairscent.skyblockm.tweaks.features.blocktracker;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import despairscent.skyblockm.tweaks.features.nuclearcalculator.ModelDataHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static despairscent.skyblockm.tweaks.ModUtils.LOGGER;

/**
 * Dynamically indexes the active Minecraft {@link ResourceManager} on every resource reload
 * to map {@code (Item + CustomModelData)} and vanilla {@link BlockState} overrides directly
 * to their resource pack model IDs, textures, and classified {@link CustomBlockState}s.
 * <p>
 * Also maintains a reverse lookup ({@code modelId -> (itemId, customModelData)}) so the mod
 * can synthesize preview {@link ItemStack}s for connected conduits / placed blocks, and lazily
 * resolves model texture signatures for middle-click pick-block matching.
 */
public final class ResourcePackBlockIndex {

    public static final class ModelItemSource {
        public final String itemKey;
        public final float cmd;
        public final boolean hasCmd;

        ModelItemSource(String itemKey, float cmd, boolean hasCmd) {
            this.itemKey = itemKey;
            this.cmd = cmd;
            this.hasCmd = hasCmd;
        }
    }

    public static final class ModelTextureInfo {
        public static final ModelTextureInfo EMPTY = new ModelTextureInfo(Collections.emptySet(), Collections.emptySet());

        /** Distinctive non-generic textures (e.g. {@code pipes:block/fluid/bronze}, {@code electricity:block/furnace_on}). */
        public final Set<String> primaryTextures;
        /** Normalized texture stems for state-invariant matching (e.g. {@code electricity:furnace}). */
        public final Set<String> normalizedStems;

        ModelTextureInfo(Set<String> primaryTextures, Set<String> normalizedStems) {
            this.primaryTextures = primaryTextures;
            this.normalizedStems = normalizedStems;
        }

        public boolean isEmpty() {
            return primaryTextures.isEmpty() && normalizedStems.isEmpty();
        }
    }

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
        final Map<String, ModelItemSource> modelToItemSource;
        final Map<String, List<BlockStateVariantRule>> blockStateRules;
        final Set<String> overriddenVanillaBlocks;
        final Map<String, Set<String>> multiblockPartsByRoot;
        final Map<String, String> blockIdToPreferredModel;
        final int totalMappedModels;
        final int uniqueBlockTypes;
        final long reloadDurationMs;

        static final Snapshot EMPTY = new Snapshot(
                Collections.emptyMap(),
                Collections.emptyMap(),
                Collections.emptyMap(),
                Collections.emptySet(),
                Collections.emptyMap(),
                Collections.emptyMap(),
                0,
                0,
                0L
        );

        Snapshot(
                Map<String, ItemModelTable> itemTables,
                Map<String, ModelItemSource> modelToItemSource,
                Map<String, List<BlockStateVariantRule>> blockStateRules,
                Set<String> overriddenVanillaBlocks,
                Map<String, Set<String>> multiblockPartsByRoot,
                Map<String, String> blockIdToPreferredModel,
                int totalMappedModels,
                int uniqueBlockTypes,
                long reloadDurationMs
        ) {
            this.itemTables = itemTables;
            this.modelToItemSource = modelToItemSource;
            this.blockStateRules = blockStateRules;
            this.overriddenVanillaBlocks = overriddenVanillaBlocks;
            this.multiblockPartsByRoot = multiblockPartsByRoot;
            this.blockIdToPreferredModel = blockIdToPreferredModel;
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
    private static final ConcurrentHashMap<String, ModelTextureInfo> TEXTURE_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, ModelItemSource> BLOCK_ID_REP_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, CustomBlockState> MULTIBLOCK_PART_STATE_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, CustomBlockState> SHARED_PORT_REMAP_CACHE = new ConcurrentHashMap<>();
    private static final CustomBlockState NO_REMAP_SENTINEL = new CustomBlockState(
            "__none__", "__none__", "__none__", "__none__", CustomBlockKind.OVERLAY, null, -1
    );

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
            TEXTURE_CACHE.clear();
            BLOCK_ID_REP_CACHE.clear();
            MULTIBLOCK_PART_STATE_CACHE.clear();
            SHARED_PORT_REMAP_CACHE.clear();
            return;
        }
        long startNs = System.nanoTime();
        BlockModelClassifier.clearCache();
        TEXTURE_CACHE.clear();
        BLOCK_ID_REP_CACHE.clear();
        MULTIBLOCK_PART_STATE_CACHE.clear();
        SHARED_PORT_REMAP_CACHE.clear();

        Map<String, ItemModelTable> itemTables = new HashMap<>();
        Map<String, ModelItemSource> modelToItemSource = new HashMap<>();
        Set<String> uniqueBlockIds = new HashSet<>();
        int[] mappedModelCount = new int[]{0};

        //? if >=1.21.4 {
        loadModernItemDefinitions(manager, itemTables, modelToItemSource, uniqueBlockIds, mappedModelCount);
        //?} else {
        /*loadLegacyItemModels(manager, itemTables, modelToItemSource, uniqueBlockIds, mappedModelCount);
        *///?}

        Map<String, List<BlockStateVariantRule>> blockStateRules = new HashMap<>();
        Set<String> overriddenVanillaBlocks = new HashSet<>();
        loadBlockStateOverrides(manager, blockStateRules, overriddenVanillaBlocks, uniqueBlockIds, mappedModelCount);

        Map<String, Set<String>> multiblockPartsByRoot = new HashMap<>();
        Map<String, String> blockIdToPreferredModel = new HashMap<>();
        Map<String, Integer> blockIdModelScore = new HashMap<>();
        for (Map.Entry<String, ItemModelTable> e : itemTables.entrySet()) {
            String itemKey = e.getKey();
            ItemModelTable table = e.getValue();
            indexStateForMultiblockMetadata(itemKey, table.fallbackBlockState, false, multiblockPartsByRoot, blockIdToPreferredModel, blockIdModelScore);
            for (CustomBlockState st : table.blockStates) {
                indexStateForMultiblockMetadata(itemKey, st, true, multiblockPartsByRoot, blockIdToPreferredModel, blockIdModelScore);
            }
        }
        Map<String, Set<String>> frozenMbParts = new HashMap<>(multiblockPartsByRoot.size());
        for (Map.Entry<String, Set<String>> e : multiblockPartsByRoot.entrySet()) {
            frozenMbParts.put(e.getKey(), Collections.unmodifiableSet(e.getValue()));
        }

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        current = new Snapshot(
                Collections.unmodifiableMap(itemTables),
                Collections.unmodifiableMap(modelToItemSource),
                Collections.unmodifiableMap(blockStateRules),
                Collections.unmodifiableSet(overriddenVanillaBlocks),
                Collections.unmodifiableMap(frozenMbParts),
                Collections.unmodifiableMap(blockIdToPreferredModel),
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
     * Resolves an {@link ItemStack} to the raw resource pack model ID (including {@code ns:item/...} models), or {@code null}.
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
     * Returns the preferred {@code (itemKey, customModelData)} mapping for a resource pack model ID, or {@code null}.
     */
    public static ModelItemSource findItemSourceForModel(String rawModelId) {
        String normalized = BlockModelClassifier.normalizeModelId(rawModelId);
        if (normalized == null) return null;
        return current.modelToItemSource.get(normalized);
    }

    /**
     * Resolves an item key (e.g. {@code minecraft:barrier}) and optional CustomModelData float directly
     * without requiring a live {@link ItemStack} (useful for parsing schematic NBT across MC versions).
     */
    public static CustomBlockState resolveItemKeyAndCmd(String itemModelKey, boolean hasCmd, float cmd) {
        if (itemModelKey == null || itemModelKey.isEmpty()) return null;
        Snapshot snap = current;
        if (snap.itemTables.isEmpty()) return null;
        String key = itemModelKey.indexOf(':') >= 0 ? itemModelKey : ("minecraft:" + itemModelKey);
        ItemModelTable table = snap.itemTables.get(key);
        if (table == null) return null;
        return table.resolveBlockState(hasCmd, hasCmd ? cmd : 0.0f);
    }

    /**
     * Synthesizes a clean representative {@link ItemStack} for a canonical SkyBlockM {@code blockId}
     * (preferring the inventory/GUI model and placeable {@code minecraft:barrier} item when available).
     */
    public static ItemStack createRepresentativeStackForBlockId(String canonicalBlockId, ItemStack fallbackStack) {
        if (canonicalBlockId == null || canonicalBlockId.isEmpty()) {
            return fallbackStack != null && !fallbackStack.isEmpty() ? fallbackStack.copyWithCount(1) : ItemStack.EMPTY;
        }
        ModelItemSource best = findRepresentativeSourceForBlockId(canonicalBlockId);
        if (best != null) {
            Item item = resolveRegisteredItem(best.itemKey);
            if (item != null && item != Items.AIR) {
                ItemStack stack = new ItemStack(item);
                if (best.hasCmd) {
                    applyCustomModelData(stack, best.cmd);
                }
                if (item == Items.LEATHER_HORSE_ARMOR) {
                    int rgb = extractDyeColorRgb(fallbackStack);
                    applyDyeColorRgb(stack, rgb >= 0 ? rgb : 0xFFFFFF);
                }
                return stack;
            }
        }
        return fallbackStack != null && !fallbackStack.isEmpty() ? fallbackStack.copyWithCount(1) : ItemStack.EMPTY;
    }

    private static ModelItemSource findRepresentativeSourceForBlockId(String canonicalBlockId) {
        ModelItemSource cached = BLOCK_ID_REP_CACHE.get(canonicalBlockId);
        if (cached != null) {
            return cached;
        }
        Snapshot snap = current;
        ModelItemSource best = null;
        int bestScore = Integer.MIN_VALUE;

        for (Map.Entry<String, ItemModelTable> entry : snap.itemTables.entrySet()) {
            String itemKey = entry.getKey();
            ItemModelTable table = entry.getValue();
            if (table.fallbackBlockState != null && canonicalBlockId.equals(table.fallbackBlockState.getBlockId())) {
                int score = scoreRepresentativeCandidate(itemKey, table.fallbackBlockState, false);
                if (score > bestScore) {
                    bestScore = score;
                    best = new ModelItemSource(itemKey, 0.0f, false);
                }
            }
            for (int i = 0; i < table.blockStates.length; i++) {
                CustomBlockState st = table.blockStates[i];
                if (st == null || !canonicalBlockId.equals(st.getBlockId())) continue;
                int score = scoreRepresentativeCandidate(itemKey, st, true);
                if (score > bestScore) {
                    bestScore = score;
                    best = new ModelItemSource(itemKey, table.thresholds[i], true);
                }
            }
        }
        if (best != null) {
            BLOCK_ID_REP_CACHE.put(canonicalBlockId, best);
        }
        return best;
    }

    private static int scoreRepresentativeCandidate(String itemKey, CustomBlockState st, boolean hasCmd) {
        int score = itemSourcePriority(itemKey);
        if (hasCmd) score += 10;
        if (st.isInventoryModel()) score += 500;
        if (!st.isCompleted() && !st.getBoolean("formed")) score += 250;
        if ("single".equals(st.getProperty("variant"))) score += 100;
        if (!st.isActive()) score += 20;
        if (st.getConnectionMask() == 0) score += 15;
        else if (st.getConnectionMask() == (CustomBlockState.BIT_UP | CustomBlockState.BIT_DOWN)) score += 30;
        if (st.getModelFacing() == null) score += 15;
        else if (st.getModelFacing() == net.minecraft.core.Direction.NORTH) score += 5;
        if (st.getKind() != CustomBlockKind.OVERLAY) score += 50;
        return score;
    }

    private static void indexStateForMultiblockMetadata(
            String itemKey,
            CustomBlockState st,
            boolean hasCmd,
            Map<String, Set<String>> multiblockPartsByRoot,
            Map<String, String> blockIdToPreferredModel,
            Map<String, Integer> blockIdModelScore
    ) {
        if (st == null || st.getKind() == CustomBlockKind.OVERLAY) return;
        String blockId = st.getBlockId();
        int score = scoreRepresentativeCandidate(itemKey, st, hasCmd);
        Integer prev = blockIdModelScore.get(blockId);
        if (prev == null || score > prev) {
            blockIdModelScore.put(blockId, score);
            blockIdToPreferredModel.put(blockId, st.getModelId());
        }
        String root = BlockModelClassifier.getMultiblockRoot(st);
        if (root != null) {
            multiblockPartsByRoot.computeIfAbsent(root, k -> new LinkedHashSet<>()).add(blockId);
        }
    }

    /**
     * Resolves the default structural part {@link CustomBlockState} for a covered barrier block
     * inside an assembled multi-block {@code completed} controller (e.g. {@code computers:mainframe/casing},
     * {@code electricity:vacuum_freezer/casing}, {@code bees:electric_beehive/cladding}).
     */
    public static CustomBlockState resolveDefaultMultiblockPartState(CustomBlockState completedController) {
        if (completedController == null) return null;
        String root = BlockModelClassifier.getMultiblockRoot(completedController);
        if (root == null) return null;

        String cacheKey = root + "|" + completedController.isActive();
        CustomBlockState cached = MULTIBLOCK_PART_STATE_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        Snapshot snap = current;
        Set<String> knownParts = snap.multiblockPartsByRoot.getOrDefault(root, Collections.emptySet());
        String[] preferredLeaves = new String[]{
                "casing", "cladding", "bricks", "vessel_casing",
                "processing_casing", "reinforced_casing", "advanced_casing"
        };
        String chosenBlockId = null;
        for (String leaf : preferredLeaves) {
            String candidate = root + "/" + leaf;
            if (knownParts.contains(candidate)) {
                chosenBlockId = candidate;
                break;
            }
        }
        if (chosenBlockId == null) {
            chosenBlockId = root + "/part";
        }

        int colon = chosenBlockId.indexOf(':');
        String ns = colon > 0 ? chosenBlockId.substring(0, colon) : completedController.getNamespace();
        String path = colon > 0 ? chosenBlockId.substring(colon + 1) : chosenBlockId;
        String modelId = snap.blockIdToPreferredModel.getOrDefault(chosenBlockId, completedController.getModelId());
        String resPath = ns + "/models/block/" + path + ".json";

        Map<String, String> props = new LinkedHashMap<>();
        props.put("completed", "true");
        props.put("inferred", "true");
        props.put("multiblock", root);
        if (completedController.isActive()) {
            props.put("active", "true");
        }

        CustomBlockState built = new CustomBlockState(
                ns, path, modelId, resPath, CustomBlockKind.MULTIBLOCK_PART, props, -1
        );
        MULTIBLOCK_PART_STATE_CACHE.put(cacheKey, built);
        return built;
    }

    /**
     * Remaps a shared {@code electricity:vacuum_freezer/*_completed} port overlay entity sitting inside
     * another assembled multiblock (such as {@code computers:mainframe} or {@code electricity:flotation_cell})
     * to that host multiblock's own canonical port block ID, using the indexed resource pack definitions.
     */
    public static CustomBlockState remapSharedMultiblockPort(String hostMultiblockRoot, CustomBlockState portState) {
        if (hostMultiblockRoot == null || portState == null) return null;
        if ("electricity:vacuum_freezer".equals(hostMultiblockRoot)) return null;
        if (!"electricity".equals(portState.getNamespace()) || !portState.getPath().startsWith("vacuum_freezer/")) {
            return null;
        }
        if (!portState.isCompleted()) {
            return null;
        }

        String cacheKey = hostMultiblockRoot + "<-" + portState.getBlockId();
        CustomBlockState cached = SHARED_PORT_REMAP_CACHE.get(cacheKey);
        if (cached != null) {
            return cached == NO_REMAP_SENTINEL ? null : cached;
        }

        Snapshot snap = current;
        Set<String> hostParts = snap.multiblockPartsByRoot.get(hostMultiblockRoot);
        if (hostParts == null || hostParts.isEmpty()) {
            SHARED_PORT_REMAP_CACHE.put(cacheKey, NO_REMAP_SENTINEL);
            return null;
        }

        String leaf = portState.getPath().substring("vacuum_freezer/".length());
        String matchedBlockId = null;

        // 1. Exact leaf match (e.g. optical_out, optical_in, pipe_in, pipe_out, hopper_in, hopper_out)
        String directCandidate = hostMultiblockRoot + "/" + leaf;
        if (hostParts.contains(directCandidate)) {
            matchedBlockId = directCandidate;
        }

        // 2. Shared power_unit_N -> match by the exact vacuum_freezer/power_unit_N texture referenced by host's power_unit* model
        if (matchedBlockId == null && leaf.startsWith("power_unit")) {
            String expectedTex = "electricity:block/vacuum_freezer/" + leaf;
            String fallbackPowerUnit = null;
            for (String partId : hostParts) {
                if (!partId.startsWith(hostMultiblockRoot + "/power_unit")) continue;
                if (fallbackPowerUnit == null || partId.length() < fallbackPowerUnit.length()) {
                    fallbackPowerUnit = partId;
                }
                String partModel = snap.blockIdToPreferredModel.get(partId);
                if (partModel != null) {
                    ModelTextureInfo texInfo = getModelTextures(partModel);
                    if (texInfo != null && texInfo.primaryTextures.contains(expectedTex)) {
                        matchedBlockId = partId;
                        break;
                    }
                }
            }
            if (matchedBlockId == null) {
                matchedBlockId = fallbackPowerUnit;
            }
        }

        if (matchedBlockId == null) {
            SHARED_PORT_REMAP_CACHE.put(cacheKey, NO_REMAP_SENTINEL);
            return null;
        }

        int colon = matchedBlockId.indexOf(':');
        String ns = colon > 0 ? matchedBlockId.substring(0, colon) : portState.getNamespace();
        String path = colon > 0 ? matchedBlockId.substring(colon + 1) : matchedBlockId;
        String modelId = snap.blockIdToPreferredModel.getOrDefault(matchedBlockId, portState.getModelId());
        String resPath = ns + "/models/block/" + path + ".json";
        Map<String, String> props = new LinkedHashMap<>(portState.getProperties());
        props.put("multiblock", hostMultiblockRoot);

        CustomBlockState remapped = new CustomBlockState(
                ns, path, modelId, resPath, CustomBlockKind.MULTIBLOCK_PART, props, -1
        );
        SHARED_PORT_REMAP_CACHE.put(cacheKey, remapped);
        return remapped;
    }

    /**
     * Synthesizes an {@link ItemStack} that renders as the specified resource pack {@code rawModelId}
     * (e.g. {@code pipes:block/bronze/fluid/001010} or {@code electricity:block/furnace}), or {@code null}
     * if no item definition in the active resource pack maps to that model.
     */
    public static ItemStack createStackForModel(String rawModelId, ItemStack templateStack) {
        ModelItemSource src = findItemSourceForModel(rawModelId);
        if (src == null) return null;

        Item item = resolveRegisteredItem(src.itemKey);
        if (item == null || item == Items.AIR) return null;

        ItemStack stack = new ItemStack(item);
        if (src.hasCmd) {
            applyCustomModelData(stack, src.cmd);
        }

        // Preserve dye color on tintable items (e.g. ES cables on leather_horse_armor);
        // default undyed leather_horse_armor to white (0xFFFFFF) so plain ES cables don't render leather brown.
        if (item == Items.LEATHER_HORSE_ARMOR) {
            int rgb = extractDyeColorRgb(templateStack);
            applyDyeColorRgb(stack, rgb >= 0 ? rgb : 0xFFFFFF);
        }

        return stack;
    }

    /**
     * Lazily resolves and caches the distinctive textures of a resource pack model JSON (following parent chains).
     */
    public static ModelTextureInfo getModelTextures(String rawModelId) {
        String normalized = BlockModelClassifier.normalizeModelId(rawModelId);
        if (normalized == null || normalized.startsWith("minecraft:")) {
            return ModelTextureInfo.EMPTY;
        }
        ModelTextureInfo cached = TEXTURE_CACHE.get(normalized);
        if (cached != null) {
            return cached;
        }

        Minecraft client = Minecraft.getInstance();
        ResourceManager manager = client != null ? client.getResourceManager() : null;
        if (manager == null) {
            return ModelTextureInfo.EMPTY;
        }

        ModelTextureInfo computed = computeModelTextures(manager, normalized);
        TEXTURE_CACHE.put(normalized, computed);
        return computed;
    }

    private static ModelTextureInfo computeModelTextures(ResourceManager manager, String modelId) {
        Map<String, String> rawTex = new LinkedHashMap<>();
        collectModelTexturesRecursive(manager, modelId, rawTex, new HashSet<>(), 0);
        if (rawTex.isEmpty()) {
            return ModelTextureInfo.EMPTY;
        }

        // Resolve #variable indirections
        Map<String, String> resolved = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : rawTex.entrySet()) {
            String key = entry.getKey();
            String val = entry.getValue();
            Set<String> seen = new HashSet<>();
            while (val != null && val.startsWith("#") && seen.add(val)) {
                val = rawTex.get(val.substring(1));
            }
            if (val != null && !val.startsWith("#")) {
                String norm = BlockModelClassifier.normalizeTextureId(val);
                if (norm != null) {
                    resolved.put(key, norm);
                }
            }
        }

        if (resolved.isEmpty()) {
            return ModelTextureInfo.EMPTY;
        }

        // Collect non-particle distinctive textures first
        Set<String> nonParticleDistinctive = new LinkedHashSet<>();
        String overlayTex = null;
        for (Map.Entry<String, String> entry : resolved.entrySet()) {
            if ("particle".equals(entry.getKey())) continue;
            String tex = entry.getValue();
            if (!BlockModelClassifier.isGenericSharedTexture(tex)) {
                nonParticleDistinctive.add(tex);
                if ("overlay".equals(entry.getKey())) {
                    overlayTex = tex;
                }
            }
        }

        // If a multiblock part has a specific overlay (e.g. vacuum_freezer/pipe_in on top of vacuum_freezer/casing),
        // keep the overlay as primary and drop the shared casing texture so pipe_in doesn't falsely match casing.
        if (overlayTex != null && nonParticleDistinctive.size() > 1) {
            final String keepOverlay = overlayTex;
            nonParticleDistinctive.removeIf(t -> !t.equals(keepOverlay) && (t.endsWith("/casing") || t.endsWith("/cladding")));
        }

        // Fallback to particle only if no non-particle distinctive texture existed
        if (nonParticleDistinctive.isEmpty()) {
            String particle = resolved.get("particle");
            if (particle != null && !BlockModelClassifier.isGenericSharedTexture(particle)) {
                nonParticleDistinctive.add(particle);
            }
        }

        if (nonParticleDistinctive.isEmpty()) {
            return ModelTextureInfo.EMPTY;
        }

        Set<String> stems = new LinkedHashSet<>();
        for (String tex : nonParticleDistinctive) {
            String stem = BlockModelClassifier.normalizeTextureStem(tex);
            if (stem != null && !stem.isEmpty()) {
                stems.add(stem);
            }
        }

        return new ModelTextureInfo(
                Collections.unmodifiableSet(nonParticleDistinctive),
                Collections.unmodifiableSet(stems)
        );
    }

    private static void collectModelTexturesRecursive(
            ResourceManager manager,
            String modelId,
            Map<String, String> outTextures,
            Set<String> visited,
            int depth
    ) {
        if (depth > 8 || modelId == null || !visited.add(modelId)) return;
        int colon = modelId.indexOf(':');
        if (colon <= 0) return;
        String ns = modelId.substring(0, colon);
        String path = modelId.substring(colon + 1);
        if ("minecraft".equals(ns)) return;

        Optional<Resource> resOpt = getModelResource(manager, ns, "models/" + path + ".json");
        if (resOpt.isEmpty()) return;

        try (Reader reader = resOpt.get().openAsReader()) {
            JsonElement rootEl = JsonParser.parseReader(reader);
            if (!rootEl.isJsonObject()) return;
            JsonObject root = rootEl.getAsJsonObject();

            String parent = getString(root, "parent");
            if (parent != null && !parent.isEmpty()) {
                String normParent = BlockModelClassifier.normalizeModelId(parent);
                collectModelTexturesRecursive(manager, normParent, outTextures, visited, depth + 1);
            }

            if (root.has("textures") && root.get("textures").isJsonObject()) {
                JsonObject texObj = root.getAsJsonObject("textures");
                for (Map.Entry<String, JsonElement> e : texObj.entrySet()) {
                    if (e.getValue().isJsonPrimitive()) {
                        outTextures.put(e.getKey(), e.getValue().getAsString());
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static Optional<Resource> getModelResource(ResourceManager manager, String ns, String path) {
        try {
            //? if >=1.21.11 {
            net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.tryBuild(ns, path);
            return id != null ? manager.getResource(id) : Optional.empty();
            //?} elif >=1.21 {
            /*net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryBuild(ns, path);
            return id != null ? manager.getResource(id) : Optional.empty();
            *///?} else {
            /*net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryBuild(ns, path);
            return id != null ? manager.getResource(id) : Optional.empty();
            *///?}
        } catch (Throwable ignored) {
            return Optional.empty();
        }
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

    private static Item resolveRegisteredItem(String itemKey) {
        if (itemKey == null || itemKey.isEmpty()) return null;
        //? if >=1.21.11 {
        net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.tryParse(itemKey);
        return id != null ? BuiltInRegistries.ITEM.getValue(id) : null;
        //?} elif >=1.21.3 {
        /*net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(itemKey);
        return id != null ? BuiltInRegistries.ITEM.getValue(id) : null;
        *///?} else {
        /*net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(itemKey);
        return id != null ? BuiltInRegistries.ITEM.get(id) : null;
        *///?}
    }

    private static void applyCustomModelData(ItemStack stack, float cmd) {
        //? if <=1.20.4 {
        /*stack.getOrCreateTag().putInt("CustomModelData", Math.round(cmd));
        *///?} elif <=1.21.3 {
        /*stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                new net.minecraft.world.item.component.CustomModelData(Math.round(cmd)));
        *///?} else {
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                new net.minecraft.world.item.component.CustomModelData(
                        List.of(cmd),
                        List.of(),
                        List.of(),
                        List.of()
                ));
        //?}
    }

    private static int extractDyeColorRgb(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return -1;
        //? if >=1.21 {
        try {
            var dyed = stack.get(net.minecraft.core.component.DataComponents.DYED_COLOR);
            if (dyed != null) {
                return dyed.rgb() & 0xFFFFFF;
            }
        } catch (Throwable ignored) {}
        try {
            var fw = stack.get(net.minecraft.core.component.DataComponents.FIREWORK_EXPLOSION);
            if (fw != null && !fw.colors().isEmpty()) {
                return fw.colors().getInt(0) & 0xFFFFFF;
            }
        } catch (Throwable ignored) {}
        return -1;
        //?} else {
        /*try {
            if (stack.hasTag() && stack.getTagElement("display") != null) {
                var displayTag = stack.getTagElement("display");
                if (displayTag != null && displayTag.contains("color", 99)) {
                    return displayTag.getInt("color") & 0xFFFFFF;
                }
            }
        } catch (Throwable ignored) {}
        return -1;
        *///?}
    }

    private static void applyDyeColorRgb(ItemStack stack, int rgb) {
        //? if >=1.21.5 {
        try {
            stack.set(net.minecraft.core.component.DataComponents.DYED_COLOR,
                    new net.minecraft.world.item.component.DyedItemColor(rgb & 0xFFFFFF));
        } catch (Throwable ignored) {}
        //?} elif >=1.21 {
        /*try {
            stack.set(net.minecraft.core.component.DataComponents.DYED_COLOR,
                    new net.minecraft.world.item.component.DyedItemColor(rgb & 0xFFFFFF, false));
        } catch (Throwable ignored) {}
        *///?} else {
        /*try {
            stack.getOrCreateTagElement("display").putInt("color", rgb & 0xFFFFFF);
        } catch (Throwable ignored) {}
        *///?}
    }

    private static void registerReverseMapping(
            Map<String, ModelItemSource> reverseMap,
            String modelId,
            String itemKey,
            float cmd,
            boolean hasCmd
    ) {
        if (modelId == null || modelId.startsWith("minecraft:")) return;
        ModelItemSource existing = reverseMap.get(modelId);
        if (existing == null || itemSourcePriority(itemKey) > itemSourcePriority(existing.itemKey)) {
            reverseMap.put(modelId, new ModelItemSource(itemKey, cmd, hasCmd));
        }
    }

    private static int itemSourcePriority(String itemKey) {
        if ("minecraft:barrier".equals(itemKey)) return 100;
        if ("minecraft:leather_horse_armor".equals(itemKey)) return 80;
        if ("minecraft:firework_star".equals(itemKey)) return 60;
        if ("minecraft:paper".equals(itemKey)) return 50;
        return 10;
    }

    //? if >=1.21.4 {
    private static void loadModernItemDefinitions(
            ResourceManager manager,
            Map<String, ItemModelTable> outTables,
            Map<String, ModelItemSource> reverseMap,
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
                boolean hasAnyCustomModel = fallbackHolder[0] != null && !fallbackHolder[0].startsWith("minecraft:");
                if (fallbackBlock != null) {
                    uniqueBlockIds.add(fallbackBlock.getBlockId());
                    mappedModelCount[0]++;
                }
                if (fallbackHolder[0] != null && !fallbackHolder[0].startsWith("minecraft:")) {
                    registerReverseMapping(reverseMap, fallbackHolder[0], itemKey, 0.0f, false);
                }

                for (CmdEntry cmdEntry : entries) {
                    if (cmdEntry.modelId != null && !cmdEntry.modelId.startsWith("minecraft:")) {
                        hasAnyCustomModel = true;
                        registerReverseMapping(reverseMap, cmdEntry.modelId, itemKey, cmdEntry.threshold, true);
                    }
                    if (cmdEntry.blockState != null) {
                        uniqueBlockIds.add(cmdEntry.blockState.getBlockId());
                        mappedModelCount[0]++;
                    }
                }
                if (hasAnyCustomModel) {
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
                        JsonObject fbObj = node.getAsJsonObject("fallback");
                        String fbType = stripMinecraftPrefix(getString(fbObj, "type"));
                        if ("range_dispatch".equals(fbType)) {
                            extractModernItemModels(fbObj, entries, fallbackHolder);
                        } else {
                            String fb = extractDirectModelId(fbObj);
                            if (fb != null && fallbackHolder[0] == null) {
                                fallbackHolder[0] = fb;
                            }
                        }
                    }
                    JsonArray arr = getArray(node, "entries");
                    if (arr != null) {
                        for (JsonElement el : arr) {
                            if (!el.isJsonObject()) continue;
                            JsonObject obj = el.getAsJsonObject();
                            if (!obj.has("threshold") || !obj.has("model") || !obj.get("model").isJsonObject()) continue;
                            float threshold = obj.get("threshold").getAsFloat();
                            JsonObject entryModel = obj.getAsJsonObject("model");
                            String entryType = stripMinecraftPrefix(getString(entryModel, "type"));
                            if ("range_dispatch".equals(entryType)) {
                                extractModernItemModels(entryModel, entries, fallbackHolder);
                            } else {
                                String modelId = extractDirectModelId(entryModel);
                                if (modelId != null) {
                                    CustomBlockState state = BlockModelClassifier.classify(modelId);
                                    entries.add(new CmdEntry(threshold, modelId, state));
                                }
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
            Map<String, ModelItemSource> reverseMap,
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
                boolean hasAnyCustomModel = false;
                for (JsonElement el : overrides) {
                    if (!el.isJsonObject()) continue;
                    JsonObject ov = el.getAsJsonObject();
                    if (!ov.has("predicate") || !ov.get("predicate").isJsonObject()) continue;
                    JsonObject pred = ov.getAsJsonObject("predicate");
                    if (!pred.has("custom_model_data") || !pred.get("custom_model_data").isJsonPrimitive()) continue;
                    String modelId = BlockModelClassifier.normalizeModelId(getString(ov, "model"));
                    if (modelId == null) continue;
                    float cmd = pred.get("custom_model_data").getAsFloat();
                    CustomBlockState state = BlockModelClassifier.classify(modelId);
                    entries.add(new CmdEntry(cmd, modelId, state));
                    if (!modelId.startsWith("minecraft:")) {
                        hasAnyCustomModel = true;
                        registerReverseMapping(reverseMap, modelId, itemKey, cmd, true);
                    }
                    if (state != null) {
                        uniqueBlockIds.add(state.getBlockId());
                        mappedModelCount[0]++;
                    }
                }
                if (hasAnyCustomModel) {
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
