package despairscent.skyblockm.tweaks.features.blocktracker;

import net.minecraft.core.Direction;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Immutable representation of a SkyBlockM custom block and its state properties
 * inferred from a resource pack model path.
 * <p>
 * Examples:
 * <ul>
 *   <li>{@code electricity:block/vacuum_freezer/completed_on}
 *       -> blockId {@code electricity:vacuum_freezer/controller}, properties {@code {active=true, completed=true}}</li>
 *   <li>{@code electricity:block/vacuum_freezer/pipe_in}
 *       -> blockId {@code electricity:vacuum_freezer/pipe_in}, properties {@code {completed=false}}</li>
 *   <li>{@code pipes:block/bronze/fluid/001010}
 *       -> blockId {@code pipes:bronze/fluid}, properties {@code {connections=001010, down=false, east=false, north=false, south=true, up=true, west=false}}</li>
 * </ul>
 */
public final class CustomBlockState {

    public static final int BIT_NORTH = 1 << 5;
    public static final int BIT_EAST = 1 << 4;
    public static final int BIT_SOUTH = 1 << 3;
    public static final int BIT_WEST = 1 << 2;
    public static final int BIT_UP = 1 << 1;
    public static final int BIT_DOWN = 1;

    private final String blockId;
    private final String namespace;
    private final String path;
    private final String modelId;
    private final String resourcePath;
    private final CustomBlockKind kind;
    private final Map<String, String> properties;
    private final int connectionMask;

    public CustomBlockState(
            String namespace,
            String path,
            String modelId,
            String resourcePath,
            CustomBlockKind kind,
            Map<String, String> properties,
            int connectionMask
    ) {
        this.namespace = Objects.requireNonNull(namespace, "namespace");
        this.path = Objects.requireNonNull(path, "path");
        this.blockId = namespace + ":" + path;
        this.modelId = Objects.requireNonNull(modelId, "modelId");
        this.resourcePath = Objects.requireNonNull(resourcePath, "resourcePath");
        this.kind = Objects.requireNonNull(kind, "kind");
        if (properties == null || properties.isEmpty()) {
            this.properties = Collections.emptyMap();
        } else {
            this.properties = Collections.unmodifiableMap(new TreeMap<>(properties));
        }
        this.connectionMask = connectionMask;
    }

    /** Canonical block ID without state variants (e.g. {@code electricity:vacuum_freezer/controller}, {@code pipes:bronze/fluid}). */
    public String getBlockId() {
        return blockId;
    }

    public String getNamespace() {
        return namespace;
    }

    /** Canonical block path within its namespace (e.g. {@code vacuum_freezer/controller}, {@code bronze/fluid}). */
    public String getPath() {
        return path;
    }

    /** Exact Minecraft model ID from the resource pack (e.g. {@code electricity:block/vacuum_freezer/completed_on}). */
    public String getModelId() {
        return modelId;
    }

    /** Resource pack relative path (e.g. {@code electricity/models/block/vacuum_freezer/completed_on.json}). */
    public String getResourcePath() {
        return resourcePath;
    }

    public CustomBlockKind getKind() {
        return kind;
    }

    /** Unmodifiable sorted map of state properties (e.g. active, completed, connections, facing, stage). */
    public Map<String, String> getProperties() {
        return properties;
    }

    public String getProperty(String key) {
        return properties.get(key);
    }

    public boolean hasProperty(String key) {
        return properties.containsKey(key);
    }

    public boolean getBoolean(String key) {
        return "true".equals(properties.get(key));
    }

    public int getInt(String key, int fallback) {
        String value = properties.get(key);
        if (value == null) return fallback;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    public boolean isActive() {
        return getBoolean("active");
    }

    public boolean isCompleted() {
        return getBoolean("completed");
    }

    public boolean isInventoryModel() {
        return getBoolean("inventory");
    }

    /**
     * Returns the 6-bit NESWUD connection mask ({@code 0..63}) for pipes/wires/cables/connecting blocks,
     * or {@code -1} if this block state does not have a 6-bit connection mask.
     */
    public int getConnectionMask() {
        return connectionMask;
    }

    public boolean isConnected(Direction direction) {
        if (connectionMask < 0 || direction == null) return false;
        return switch (direction) {
            case NORTH -> (connectionMask & BIT_NORTH) != 0;
            case EAST -> (connectionMask & BIT_EAST) != 0;
            case SOUTH -> (connectionMask & BIT_SOUTH) != 0;
            case WEST -> (connectionMask & BIT_WEST) != 0;
            case UP -> (connectionMask & BIT_UP) != 0;
            case DOWN -> (connectionMask & BIT_DOWN) != 0;
        };
    }

    /**
     * Returns the explicit facing encoded in the model path (for directional attachments/blocks),
     * or {@code null} if facing is not encoded in the model path.
     */
    public Direction getModelFacing() {
        String facing = properties.get("facing");
        if (facing == null) return null;
        return switch (facing.toLowerCase(Locale.ROOT)) {
            case "north" -> Direction.NORTH;
            case "east" -> Direction.EAST;
            case "south" -> Direction.SOUTH;
            case "west" -> Direction.WEST;
            case "up" -> Direction.UP;
            case "down" -> Direction.DOWN;
            default -> null;
        };
    }

    public boolean isSameBlock(CustomBlockState other) {
        return other != null && this.blockId.equals(other.blockId);
    }

    public boolean isSameBlock(String canonicalBlockId) {
        return canonicalBlockId != null && this.blockId.equals(canonicalBlockId);
    }

    public String formatWithState() {
        if (properties.isEmpty()) {
            return blockId;
        }
        StringBuilder sb = new StringBuilder(blockId);
        sb.append('[');
        boolean first = true;
        for (Map.Entry<String, String> entry : properties.entrySet()) {
            // Avoid repeating individual direction booleans in compact display when connections bitmask is present
            if (connectionMask >= 0 && isDirectionKey(entry.getKey())) {
                continue;
            }
            if (!first) sb.append(',');
            first = false;
            sb.append(entry.getKey()).append('=').append(entry.getValue());
        }
        sb.append(']');
        return sb.toString();
    }

    private static boolean isDirectionKey(String key) {
        return "north".equals(key) || "east".equals(key) || "south".equals(key)
                || "west".equals(key) || "up".equals(key) || "down".equals(key);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CustomBlockState other)) return false;
        return connectionMask == other.connectionMask
                && blockId.equals(other.blockId)
                && modelId.equals(other.modelId)
                && kind == other.kind
                && properties.equals(other.properties);
    }

    @Override
    public int hashCode() {
        return Objects.hash(blockId, modelId, kind, properties, connectionMask);
    }

    @Override
    public String toString() {
        return formatWithState();
    }
}
