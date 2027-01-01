package despairscent.skyblockm.tweaks.features.mainframeterminal;

import com.mojang.math.Transformation;
import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockWorldTracker;
import despairscent.skyblockm.tweaks.features.blocktracker.TrackedCustomBlock;
import despairscent.skyblockm.tweaks.features.itemdisplay.IBakedDisplay;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Represents a connected mainframe monitor multiblock ({@code computers:monitor})
 * and provides live spatial queries for the {@link Display.TextDisplay} entities
 * mounted on its screen face.
 */
public final class MonitorCluster {

    private static final int MAX_CLUSTER_BLOCKS = 256;

    public static final class ProjectedDisplay {
        public final Display.TextDisplay entity;
        public final Display.TextDisplay.TextRenderState textState;
        public final float uBlocks;
        public final float vBlocks;
        public final float worldPerFontPxX;
        public final float worldPerFontPxY;
        public final float depthAlongNormal;

        ProjectedDisplay(
                Display.TextDisplay entity,
                Display.TextDisplay.TextRenderState textState,
                float uBlocks,
                float vBlocks,
                float worldPerFontPxX,
                float worldPerFontPxY,
                float depthAlongNormal
        ) {
            this.entity = entity;
            this.textState = textState;
            this.uBlocks = uBlocks;
            this.vBlocks = vBlocks;
            this.worldPerFontPxX = worldPerFontPxX;
            this.worldPerFontPxY = worldPerFontPxY;
            this.depthAlongNormal = depthAlongNormal;
        }
    }

    private final BlockPos anchorPos;
    private final Direction facing;
    private final Direction uDir;
    private final float uMin;
    private final float uMax;
    private final float yMin;
    private final float yMax;
    private final float nMin;
    private final float nMax;
    private final AABB searchBox;
    private final int blocksWide;
    private final int blocksHigh;
    private final double centerX;
    private final double centerY;
    private final double centerZ;

    private MonitorCluster(
            BlockPos anchorPos,
            Direction facing,
            Direction uDir,
            float uMin,
            float uMax,
            float yMin,
            float yMax,
            float nMin,
            float nMax,
            AABB searchBox,
            int blocksWide,
            int blocksHigh,
            double centerX,
            double centerY,
            double centerZ
    ) {
        this.anchorPos = anchorPos.immutable();
        this.facing = facing;
        this.uDir = uDir;
        this.uMin = uMin;
        this.uMax = uMax;
        this.yMin = yMin;
        this.yMax = yMax;
        this.nMin = nMin;
        this.nMax = nMax;
        this.searchBox = searchBox;
        this.blocksWide = Math.max(1, blocksWide);
        this.blocksHigh = Math.max(1, blocksHigh);
        this.centerX = centerX;
        this.centerY = centerY;
        this.centerZ = centerZ;
    }

    public static boolean isMonitorBlockId(@Nullable String blockId) {
        if (blockId == null) return false;
        return "computers:monitor".equals(blockId) || blockId.startsWith("computers:monitor/");
    }

    @Nullable
    public static TrackedCustomBlock findMonitorBlockAt(@Nullable BlockPos pos) {
        if (pos == null) return null;
        for (TrackedCustomBlock block : CustomBlockWorldTracker.getBlocksAt(pos)) {
            if (isMonitorBlockId(block.getBlockId())) {
                return block;
            }
        }
        return null;
    }

    /**
     * Discovers the connected {@code computers:monitor} cluster starting from {@code startPos}.
     * Returns {@code null} if {@code startPos} is not tracked as a mainframe monitor.
     */
    @Nullable
    public static MonitorCluster discoverFromTracker(BlockPos startPos, @Nullable Direction fallbackFace) {
        TrackedCustomBlock start = findMonitorBlockAt(startPos);
        if (start == null) {
            return null;
        }

        Direction facing = start.getFacing();
        if (facing == null || !facing.getAxis().isHorizontal()) {
            facing = (fallbackFace != null && fallbackFace.getAxis().isHorizontal()) ? fallbackFace : Direction.SOUTH;
        }
        Direction uDir = facing.getCounterClockWise();

        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos startImm = startPos.immutable();
        visited.add(startImm);
        queue.add(startImm);

        Direction[] planeDirs = {Direction.UP, Direction.DOWN, uDir, uDir.getOpposite()};

        while (!queue.isEmpty() && visited.size() < MAX_CLUSTER_BLOCKS) {
            BlockPos current = queue.poll();
            for (Direction dir : planeDirs) {
                BlockPos next = current.relative(dir);
                if (visited.contains(next)) continue;
                TrackedCustomBlock candidate = findMonitorBlockAt(next);
                if (candidate == null) continue;
                Direction candFacing = candidate.getFacing();
                if (candFacing != null && candFacing.getAxis().isHorizontal() && candFacing != facing) {
                    continue;
                }
                visited.add(next.immutable());
                queue.add(next.immutable());
            }
        }

        return buildFromBlocks(startImm, facing, uDir, visited);
    }

    /**
     * Fallback discovery when {@link CustomBlockWorldTracker} has not indexed the monitor blocks:
     * searches for nearby fixed {@link Display.TextDisplay} entities around {@code clickedPos}.
     */
    @Nullable
    public static MonitorCluster discoverFallback(Level level, BlockPos clickedPos, @Nullable Direction fallbackFace) {
        if (level == null || clickedPos == null) return null;
        Direction facing = (fallbackFace != null && fallbackFace.getAxis().isHorizontal()) ? fallbackFace : Direction.SOUTH;

        AABB probeBox = new AABB(clickedPos).inflate(4.0);
        List<Display.TextDisplay> candidates = level.getEntitiesOfClass(Display.TextDisplay.class, probeBox);

        // Try to infer exact facing from the nearest FIXED TextDisplay if available
        Display.TextDisplay nearest = null;
        double nearestDistSq = Double.MAX_VALUE;
        Direction nearestFacing = null;

        double cx = clickedPos.getX() + 0.5;
        double cy = clickedPos.getY() + 0.5;
        double cz = clickedPos.getZ() + 0.5;

        for (Display.TextDisplay display : candidates) {
            if (!isFixedDisplay(display)) continue;
            Matrix4f mat = buildWorldMatrix(display);
            Vector3f normal = mat.transformDirection(new Vector3f(0, 0, 1));
            if (normal.lengthSquared() < 1e-6f) continue;
            normal.normalize();
            Direction inferred = nearestHorizontalDirection(normal);
            if (inferred == null) continue;

            Vector3f origin = mat.transformPosition(new Vector3f(0, 0, 0));
            double dx = origin.x - cx;
            double dy = origin.y - cy;
            double dz = origin.z - cz;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq < nearestDistSq) {
                nearestDistSq = distSq;
                nearest = display;
                nearestFacing = inferred;
            }
        }

        if (nearest == null) {
            return null;
        }

        facing = nearestFacing;
        Direction uDir = facing.getCounterClockWise();

        // Build a 1x1 initial cluster around the clicked block, expanded to include nearby matching displays
        Set<BlockPos> blocks = new HashSet<>();
        blocks.add(clickedPos.immutable());

        Matrix4f nearestMat = buildWorldMatrix(nearest);
        Vector3f nearestOrigin = nearestMat.transformPosition(new Vector3f(0, 0, 0));
        BlockPos nearBlock = BlockPos.containing(
                nearestOrigin.x - facing.getStepX() * 0.25,
                nearestOrigin.y,
                nearestOrigin.z - facing.getStepZ() * 0.25
        );
        blocks.add(nearBlock);

        // Expand around clickedPos to cover any barrier/monitor blocks in the same plane
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(blocks);
        Direction[] planeDirs = {Direction.UP, Direction.DOWN, uDir, uDir.getOpposite()};
        while (!queue.isEmpty() && blocks.size() < 64) {
            BlockPos cur = queue.poll();
            for (Direction dir : planeDirs) {
                BlockPos next = cur.relative(dir);
                if (blocks.contains(next)) continue;
                if (next.distManhattan(clickedPos) > 8) continue;
                if (!level.getBlockState(next).isAir() && level.getBlockState(next).equals(level.getBlockState(clickedPos))) {
                    blocks.add(next.immutable());
                    queue.add(next.immutable());
                }
            }
        }

        return buildFromBlocks(clickedPos.immutable(), facing, uDir, blocks);
    }

    private static MonitorCluster buildFromBlocks(BlockPos anchorPos, Direction facing, Direction uDir, Set<BlockPos> blocks) {
        float uMin = Float.POSITIVE_INFINITY;
        float uMax = Float.NEGATIVE_INFINITY;
        float yMin = Float.POSITIVE_INFINITY;
        float yMax = Float.NEGATIVE_INFINITY;
        float nMin = Float.POSITIVE_INFINITY;
        float nMax = Float.NEGATIVE_INFINITY;

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        for (BlockPos pos : blocks) {
            int bx = pos.getX();
            int by = pos.getY();
            int bz = pos.getZ();

            if (bx < minX) minX = bx;
            if (by < minY) minY = by;
            if (bz < minZ) minZ = bz;
            if (bx + 1 > maxX) maxX = bx + 1;
            if (by + 1 > maxY) maxY = by + 1;
            if (bz + 1 > maxZ) maxZ = bz + 1;

            float u0 = projectAxis(bx, bz, uDir);
            float u1 = projectAxis(bx + 1, bz + 1, uDir);
            uMin = Math.min(uMin, Math.min(u0, u1));
            uMax = Math.max(uMax, Math.max(u0, u1));

            yMin = Math.min(yMin, (float) by);
            yMax = Math.max(yMax, (float) (by + 1));

            float n0 = projectAxis(bx, bz, facing);
            float n1 = projectAxis(bx + 1, bz + 1, facing);
            nMin = Math.min(nMin, Math.min(n0, n1));
            nMax = Math.max(nMax, Math.max(n0, n1));
        }

        AABB searchBox = new AABB(minX, minY, minZ, maxX, maxY, maxZ).inflate(2.0);
        int blocksWide = Math.max(1, Math.round(uMax - uMin));
        int blocksHigh = Math.max(1, Math.round(yMax - yMin));
        double centerX = (minX + maxX) * 0.5;
        double centerY = (minY + maxY) * 0.5;
        double centerZ = (minZ + maxZ) * 0.5;

        return new MonitorCluster(
                anchorPos, facing, uDir,
                uMin, uMax, yMin, yMax, nMin, nMax,
                searchBox, blocksWide, blocksHigh,
                centerX, centerY, centerZ
        );
    }

    /**
     * Collects all live {@link Display.TextDisplay} entities currently mounted on this monitor's screen.
     */
    public List<ProjectedDisplay> collectDisplays(@Nullable Level level) {
        if (level == null) return List.of();
        List<Display.TextDisplay> candidates = level.getEntitiesOfClass(Display.TextDisplay.class, this.searchBox);
        if (candidates.isEmpty()) return List.of();

        List<ProjectedDisplay> result = new ArrayList<>();
        float fx = this.facing.getStepX();
        float fz = this.facing.getStepZ();
        float ux = this.uDir.getStepX();
        float uz = this.uDir.getStepZ();

        for (Display.TextDisplay display : candidates) {
            if (!display.isAlive()) continue;
            if (!isFixedDisplay(display)) continue;

            Display.TextDisplay.TextRenderState textState = display.textRenderState();
            if (textState == null || textState.text() == null) continue;

            Matrix4f worldMat = buildWorldMatrix(display);

            // Front face normal of the TextDisplay in world space
            Vector3f normal = worldMat.transformDirection(new Vector3f(0.0f, 0.0f, 1.0f));
            if (normal.lengthSquared() < 1e-8f) continue;
            normal.normalize();
            if (normal.x * fx + normal.z * fz < 0.65f) {
                continue;
            }

            Vector3f origin = worldMat.transformPosition(new Vector3f(0.0f, 0.0f, 0.0f));
            float u = origin.x * ux + origin.z * uz;
            float n = origin.x * fx + origin.z * fz;

            // Verify this TextDisplay actually sits on/in front of this monitor cluster
            if (u < this.uMin - 0.75f || u > this.uMax + 0.75f) continue;
            if (origin.y < this.yMin - 0.75f || origin.y > this.yMax + 0.75f) continue;
            if (n < this.nMin - 0.5f || n > this.nMax + 1.25f) continue;

            // Project TextDisplayRenderer's local (+X right, +Y down) 0.025-scaled axes into monitor space
            Vector3f rightVec = worldMat.transformDirection(new Vector3f(0.025f, 0.0f, 0.0f));
            Vector3f downVec = worldMat.transformDirection(new Vector3f(0.0f, -0.025f, 0.0f));

            float worldPerFontPxX = rightVec.x * ux + rightVec.z * uz;
            float worldPerFontPxY = -downVec.y;

            if (worldPerFontPxX <= 1e-6f || worldPerFontPxY <= 1e-6f) continue;

            float uBlocks = u - this.uMin;
            float vBlocks = this.yMax - origin.y;

            result.add(new ProjectedDisplay(
                    display,
                    textState,
                    uBlocks,
                    vBlocks,
                    worldPerFontPxX,
                    worldPerFontPxY,
                    n
            ));
        }

        result.sort(Comparator.comparingDouble((ProjectedDisplay p) -> p.depthAlongNormal)
                .thenComparingInt(p -> p.entity.getId()));
        return result;
    }

    private static boolean isFixedDisplay(Display.TextDisplay display) {
        Display.RenderState rs = display.renderState();
        return rs == null || rs.billboardConstraints() == Display.BillboardConstraints.FIXED;
    }

    private static Matrix4f buildWorldMatrix(Display.TextDisplay display) {
        Transformation transform = ((IBakedDisplay) display).skyblockm$getSyncedTransformation();
        Quaternionf orient = new Quaternionf().rotationYXZ(
                -0.017453292f * display.getYRot(),
                0.017453292f * display.getXRot(),
                0.0f
        );
        Matrix4f mat = new Matrix4f()
                .translate((float) display.getX(), (float) display.getY(), (float) display.getZ())
                .rotate(orient);
        if (transform != null) {
            mat.mul(transform.getMatrix());
        }
        return mat;
    }

    @Nullable
    private static Direction nearestHorizontalDirection(Vector3f v) {
        if (Math.abs(v.y) > 0.7f) return null;
        if (Math.abs(v.x) >= Math.abs(v.z)) {
            return v.x >= 0 ? Direction.EAST : Direction.WEST;
        } else {
            return v.z >= 0 ? Direction.SOUTH : Direction.NORTH;
        }
    }

    private static float projectAxis(float x, float z, Direction dir) {
        return x * dir.getStepX() + z * dir.getStepZ();
    }

    public BlockPos getAnchorPos() {
        return anchorPos;
    }

    public Direction getFacing() {
        return facing;
    }

    public float getMonitorWidthBlocks() {
        return Math.max(1.0f, uMax - uMin);
    }

    public float getMonitorHeightBlocks() {
        return Math.max(1.0f, yMax - yMin);
    }

    public int getBlocksWide() {
        return blocksWide;
    }

    public int getBlocksHigh() {
        return blocksHigh;
    }

    public double distanceSqTo(double x, double y, double z) {
        double dx = x - centerX;
        double dy = y - centerY;
        double dz = z - centerZ;
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * Converts normalized monitor viewport coordinates {@code (uFrac, vFrac)} in {@code [0, 1]}
     * (origin at top-left of the monitor screen) into the exact 3D world point on the monitor's front face.
     */
    public Vec3 screenPointToWorld(float uFrac, float vFrac) {
        float clampedU = Mth.clamp(uFrac, 0.0f, 1.0f);
        float clampedV = Mth.clamp(vFrac, 0.0f, 1.0f);
        double uWorld = (double) this.uMin + (double) clampedU * (double) (this.uMax - this.uMin);
        double yWorld = (double) this.yMax - (double) clampedV * (double) (this.yMax - this.yMin);
        double nWorld = (double) this.nMax;

        double wx = uWorld * this.uDir.getStepX() + nWorld * this.facing.getStepX();
        double wz = uWorld * this.uDir.getStepZ() + nWorld * this.facing.getStepZ();
        return new Vec3(wx, yWorld, wz);
    }

    /**
     * Returns the {@link BlockPos} of the monitor block directly behind a front-face surface point.
     */
    public BlockPos blockPosForSurfacePoint(Vec3 surfacePoint) {
        double uRaw = surfacePoint.x * this.uDir.getStepX() + surfacePoint.z * this.uDir.getStepZ();
        double uInset = Mth.clamp(uRaw, (double) this.uMin + 0.001, (double) this.uMax - 0.001);
        double nInset = (double) this.nMax - 0.01;

        double bx = uInset * this.uDir.getStepX() + nInset * this.facing.getStepX();
        double by = Mth.clamp(surfacePoint.y, (double) this.yMin + 0.001, (double) this.yMax - 0.001);
        double bz = uInset * this.uDir.getStepZ() + nInset * this.facing.getStepZ();
        return BlockPos.containing(bx, by, bz);
    }

    /**
     * Builds an exact {@link BlockHitResult} on the monitor's front face at {@code surfacePoint}.
     */
    public BlockHitResult buildBlockHitResult(Vec3 surfacePoint) {
        return new BlockHitResult(surfacePoint, this.facing, blockPosForSurfacePoint(surfacePoint), false);
    }
}
