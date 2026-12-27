package despairscent.skyblockm.tweaks.config;

public class ItemDisplayHitboxConfig {
    public static final int CURRENT_CONFIG_VERSION = 2;

    public boolean enabled = true;
    public boolean customCollision = false;
    public boolean antiRubberband = true;
    public double antiRubberbandDistance = 3.0;
    public HitboxType hitboxType = HitboxType.VOXEL_SHAPE;
    // Defaults to 0 so Gson-deserialized configs from older versions trigger one-time migration.
    public int configVersion = 0;

    public enum HitboxType {
        ENTITY_AABB,
        VOXEL_SHAPE
    }
}
