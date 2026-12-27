package despairscent.skyblockm.tweaks.config;

public class ItemDisplayHitboxConfig {
    public boolean enabled = true;
    public boolean customCollision = false;
    public boolean antiRubberband = true;
    public double antiRubberbandDistance = 3.0;
    public HitboxType hitboxType = HitboxType.VOXEL_SHAPE;
    public int configVersion = 1;

    public enum HitboxType {
        ENTITY_AABB,
        VOXEL_SHAPE
    }
}
