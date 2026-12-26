package despairscent.skyblockm.tweaks.features.blocktracker;

/**
 * High-level structural role of a custom block derived from resource pack models.
 * Priority is used when multiple ItemDisplay entities occupy the same BlockPos
 * (e.g. a pipe + an attached servo/filter, or a block + a destroy stage overlay).
 */
public enum CustomBlockKind {
    MULTIBLOCK_CONTROLLER(0),
    BLOCK(1),
    MULTIBLOCK_PART(2),
    CONDUIT(3),
    ATTACHMENT(4),
    OVERLAY(5);

    private final int primaryPriority;

    CustomBlockKind(int primaryPriority) {
        this.primaryPriority = primaryPriority;
    }

    /**
     * Lower value means higher priority when choosing the primary block at a BlockPos.
     */
    public int getPrimaryPriority() {
        return primaryPriority;
    }

    public boolean isAttachmentOrOverlay() {
        return this == ATTACHMENT || this == OVERLAY;
    }
}
