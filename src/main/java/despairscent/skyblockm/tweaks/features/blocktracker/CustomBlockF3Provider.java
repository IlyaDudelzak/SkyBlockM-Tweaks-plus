package despairscent.skyblockm.tweaks.features.blocktracker;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Formats and injects targeted SkyBlockM custom block details into the right-hand F3 debug overlay.
 */
public final class CustomBlockF3Provider {

    private CustomBlockF3Provider() {
    }

    /**
     * Inserts targeted SkyBlockM custom block lines into the right-side F3 debug overlay list.
     */
    public static void appendDebugLines(List<String> rightLines) {
        if (rightLines == null) return;
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.level == null || client.player == null) return;

        List<String> customLines = buildTargetedCustomBlockLines(client);
        if (customLines.isEmpty()) return;

        try {
            int insertIdx = findInsertIndexAfterTargetedBlock(rightLines);
            if (insertIdx >= 0 && insertIdx <= rightLines.size()) {
                rightLines.addAll(insertIdx, customLines);
            } else {
                if (!rightLines.isEmpty() && !rightLines.get(rightLines.size() - 1).isEmpty()) {
                    rightLines.add("");
                }
                rightLines.addAll(customLines);
            }
        } catch (UnsupportedOperationException ignored) {
        }
    }

    private static int findInsertIndexAfterTargetedBlock(List<String> lines) {
        int blockHeaderIdx = -1;
        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i);
            if (raw == null) continue;
            String plain = ChatFormatting.stripFormatting(raw);
            if (plain != null && plain.startsWith("Targeted Block:")) {
                blockHeaderIdx = i;
                break;
            }
        }
        if (blockHeaderIdx < 0) {
            return -1;
        }
        // Advance to the end of the Targeted Block group (until the next blank line or end of list)
        int i = blockHeaderIdx + 1;
        while (i < lines.size()) {
            String s = lines.get(i);
            if (s == null || s.isEmpty()) {
                return i;
            }
            i++;
        }
        return lines.size();
    }

    private static List<String> buildTargetedCustomBlockLines(Minecraft client) {
        HitResult hit = client.hitResult;
        if (hit == null || hit.getType() == HitResult.Type.MISS) {
            return List.of();
        }

        BlockPos targetPos = null;
        CustomBlockState focusedState = null;
        boolean focusedFromMultiblockFootprint = false;
        int focusedEntityId = -1;
        List<TrackedCustomBlock> allAtPos = List.of();

        if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof Display.ItemDisplay display) {
            targetPos = display.blockPosition();
            if (ModUtils.hasEntityId(display)) {
                focusedEntityId = display.getId();
                TrackedCustomBlock tracked = CustomBlockWorldTracker.getBlockByEntityId(focusedEntityId);
                if (tracked != null && tracked.getKind() != CustomBlockKind.OVERLAY) {
                    focusedState = tracked.getState();
                }
            }
            if (focusedState == null) {
                ItemStack stack = CustomBlockWorldTracker.extractSyncedItemStack(display);
                CustomBlockState resolved = ResourcePackBlockIndex.resolveItemStack(stack);
                if (resolved != null && resolved.getKind() != CustomBlockKind.OVERLAY) {
                    focusedState = resolved;
                }
            }
            allAtPos = filterNonOverlay(CustomBlockWorldTracker.getBlocksAt(targetPos));
        } else if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof ItemFrame frame) {
            BlockPos behind = frame.getPos().relative(frame.getDirection().getOpposite());
            BlockPos framePos = frame.getPos();
            if (client.level.getBlockState(behind).is(Blocks.BARRIER) && !CustomBlockWorldTracker.getBlocksAt(behind).isEmpty()) {
                targetPos = behind;
            } else if (client.level.getBlockState(framePos).is(Blocks.BARRIER) && !CustomBlockWorldTracker.getBlocksAt(framePos).isEmpty()) {
                targetPos = framePos;
            }
            if (targetPos != null) {
                allAtPos = filterNonOverlay(CustomBlockWorldTracker.getBlocksAt(targetPos));
                if (!allAtPos.isEmpty()) {
                    focusedState = allAtPos.get(0).getState();
                    focusedEntityId = allAtPos.get(0).getEntityId();
                }
            }
        } else if (hit instanceof BlockHitResult blockHit) {
            targetPos = blockHit.getBlockPos();
            allAtPos = filterNonOverlay(CustomBlockWorldTracker.getBlocksAt(targetPos));

            LocalPlayer player = client.player;
            if (allAtPos.size() > 1 && player != null) {
                Vec3 eyePos = player.getEyePosition(1.0f);
                Vec3 lookVec = player.getViewVector(1.0f);
                List<CustomBlockHitboxManager.RaycastEntityHit> rayHits =
                        CustomBlockHitboxManager.raycastEntitiesAt(client.level, targetPos, eyePos, lookVec, 8.0);
                if (!rayHits.isEmpty() && rayHits.get(0).tracked != null) {
                    TrackedCustomBlock closest = rayHits.get(0).tracked;
                    focusedState = closest.getState();
                    focusedEntityId = closest.getEntityId();
                }
            }
            if (focusedState == null && !allAtPos.isEmpty()) {
                TrackedCustomBlock primary = allAtPos.get(0);
                focusedState = primary.getState();
                focusedEntityId = primary.getEntityId();
                focusedFromMultiblockFootprint = primary.isMultiblockFootprint();
            }
        }

        if (focusedState == null) {
            return List.of();
        }

        List<String> out = new ArrayList<>(5);
        out.add("");
        out.add(ChatFormatting.UNDERLINE + "SkyBlockM Block: " + targetPos.getX() + ", " + targetPos.getY() + ", " + targetPos.getZ());
        String kindLabel = focusedState.getKind().name().toLowerCase(java.util.Locale.ROOT);
        if (focusedFromMultiblockFootprint) {
            kindLabel = kindLabel + ", multiblock";
        }
        out.add(ChatFormatting.AQUA + focusedState.getBlockId()
                + ChatFormatting.GRAY + " (" + kindLabel + ")");

        String propsStr = formatCompactProperties(focusedState);
        if (!propsStr.isEmpty()) {
            out.add(ChatFormatting.GRAY + "state: " + ChatFormatting.WHITE + propsStr);
        }
        out.add(ChatFormatting.GRAY + "model: " + ChatFormatting.WHITE + focusedState.getModelId());

        // Show companion blocks at the same position (e.g. host pipe when aiming at a servo, or attachments on a pipe)
        if (allAtPos.size() > 1) {
            List<String> others = new ArrayList<>();
            for (TrackedCustomBlock b : allAtPos) {
                if (focusedEntityId >= 0 && b.getEntityId() == focusedEntityId) continue;
                if (focusedEntityId < 0 && b.getState().equals(focusedState)) continue;
                String label = b.getBlockId();
                String facing = b.getState().getProperty("facing");
                if (facing != null) {
                    label = label + "[" + facing + "]";
                }
                others.add(label);
            }
            if (!others.isEmpty()) {
                String prefix = focusedState.getKind() == CustomBlockKind.ATTACHMENT ? "host: " : "attachments: ";
                out.add(ChatFormatting.GRAY + prefix + ChatFormatting.YELLOW + String.join(", ", others));
            }
        }

        return out;
    }

    private static List<TrackedCustomBlock> filterNonOverlay(List<TrackedCustomBlock> list) {
        if (list == null || list.isEmpty()) return List.of();
        List<TrackedCustomBlock> out = new ArrayList<>(list.size());
        for (TrackedCustomBlock b : list) {
            if (b.getKind() != CustomBlockKind.OVERLAY) {
                out.add(b);
            }
        }
        return out;
    }

    private static String formatCompactProperties(CustomBlockState state) {
        Map<String, String> props = state.getProperties();
        if (props.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        boolean hasMask = state.getConnectionMask() >= 0;
        if (hasMask) {
            sb.append("connections=").append(props.get("connections"));
            String dirs = formatMaskDirections(state.getConnectionMask());
            if (!dirs.isEmpty()) {
                sb.append(" (").append(dirs).append(")");
            }
        }
        for (Map.Entry<String, String> entry : props.entrySet()) {
            String k = entry.getKey();
            if (hasMask && ("connections".equals(k) || "north".equals(k) || "east".equals(k)
                    || "south".equals(k) || "west".equals(k) || "up".equals(k) || "down".equals(k))) {
                continue;
            }
            if (sb.length() > 0) sb.append(", ");
            sb.append(k).append('=').append(entry.getValue());
        }
        return sb.toString();
    }

    private static String formatMaskDirections(int mask) {
        if (mask <= 0) return "none";
        String[] letters = new String[]{"N", "E", "S", "W", "U", "D"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            if ((mask & (1 << (5 - i))) != 0) {
                if (sb.length() > 0) sb.append(',');
                sb.append(letters[i]);
            }
        }
        return sb.toString();
    }
}
