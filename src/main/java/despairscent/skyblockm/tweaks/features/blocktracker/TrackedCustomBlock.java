package despairscent.skyblockm.tweaks.features.blocktracker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import java.util.Objects;

/**
 * Immutable snapshot of a custom block currently tracked at a specific world coordinate.
 */
public final class TrackedCustomBlock {

    public enum Source {
        ITEM_DISPLAY,
        BLOCK_STATE,
        MULTIBLOCK_FOOTPRINT
    }

    private final BlockPos pos;
    private final CustomBlockState state;
    private final Source source;
    private final int entityId;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;
    private final Direction facing;
    private final String sourceItemId;
    private final int customModelData;

    public TrackedCustomBlock(
            BlockPos pos,
            CustomBlockState state,
            Source source,
            int entityId,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            String sourceItemId,
            int customModelData
    ) {
        this.pos = pos.immutable();
        this.state = Objects.requireNonNull(state, "state");
        this.source = Objects.requireNonNull(source, "source");
        this.entityId = entityId;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        Direction modelFacing = state.getModelFacing();
        this.facing = modelFacing != null ? modelFacing : horizontalFacingFromYaw(yaw);
        this.sourceItemId = sourceItemId != null ? sourceItemId : "";
        this.customModelData = customModelData;
    }

    public static Direction horizontalFacingFromYaw(float yaw) {
        int idx = Mth.floor((double) (yaw * 4.0f / 360.0f) + 0.5) & 3;
        return switch (idx) {
            case 0 -> Direction.SOUTH;
            case 1 -> Direction.WEST;
            case 2 -> Direction.NORTH;
            default -> Direction.EAST;
        };
    }

    public BlockPos getPos() {
        return pos;
    }

    public CustomBlockState getState() {
        return state;
    }

    public String getBlockId() {
        return state.getBlockId();
    }

    public CustomBlockKind getKind() {
        return state.getKind();
    }

    public Source getSource() {
        return source;
    }

    public boolean isMultiblockFootprint() {
        return source == Source.MULTIBLOCK_FOOTPRINT;
    }

    /** Entity ID for {@link Source#ITEM_DISPLAY}, or {@code -1} for {@link Source#BLOCK_STATE}. */
    public int getEntityId() {
        return entityId;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public Direction getFacing() {
        return facing;
    }

    public String getSourceItemId() {
        return sourceItemId;
    }

    public int getCustomModelData() {
        return customModelData;
    }

    public boolean sameVisualState(TrackedCustomBlock other) {
        if (other == null) return false;
        return this.pos.equals(other.pos)
                && this.source == other.source
                && this.entityId == other.entityId
                && this.state.equals(other.state)
                && this.facing == other.facing;
    }

    @Override
    public String toString() {
        return state.formatWithState() + " @ " + pos.toShortString() + " (" + facing.getName() + ")";
    }
}
