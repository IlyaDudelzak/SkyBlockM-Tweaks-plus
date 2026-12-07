package despairscent.skyblockm.tweaks.mixin;

//? if >=1.20.5 {
import net.minecraft.resource.ResourcePackPosition;
//?}
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.resource.ResourcePackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.function.Function;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(ResourcePackProfile.InsertionPosition.class)
public abstract class ResourcePackProfileInsertionPositionMixin {

    @Unique
    private static boolean skyblockm$isBaseBottomPack(Object entry, boolean isFixedBottom) {
        if (isFixedBottom) {
            return true;
        }
        if (entry instanceof ResourcePackProfile existing) {
            //? if >=1.20.5 {
            String id = existing.getId();
            //?} else {
            /*String id = existing.getName();
            *///?}
            if ("vanilla".equals(id) || "fabric".equals(id) || id.startsWith("fabric:")) {
                return true;
            }
            if (existing.getSource() == ResourcePackSource.BUILTIN
                    && existing.getInitialPosition() == ResourcePackProfile.InsertionPosition.BOTTOM) {
                return true;
            }
        }
        return false;
    }

    //? if >=1.20.5 {
    @Inject(method = "insert", at = @At("HEAD"), cancellable = true)
    public <T> void modifyInsertionPosition(
            List<T> items, T item, Function<T, ResourcePackPosition> positionGetter,
            boolean listInverted, CallbackInfoReturnable<Integer> cir
    ) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled) {
            if (item instanceof ResourcePackProfile profile && profile.getSource() == ResourcePackSource.SERVER) {
                int insertPos;
                if (listInverted) {
                    insertPos = items.size();
                    for (int i = items.size() - 1; i >= 0; i--) {
                        T existing = items.get(i);
                        ResourcePackPosition p = positionGetter.apply(existing);
                        boolean fixedBottom = p != null && p.fixedPosition() && p.defaultPosition() == ResourcePackProfile.InsertionPosition.BOTTOM;
                        if (skyblockm$isBaseBottomPack(existing, fixedBottom)) {
                            insertPos = i;
                        } else {
                            break;
                        }
                    }
                } else {
                    insertPos = 0;
                    for (int i = 0; i < items.size(); i++) {
                        T existing = items.get(i);
                        ResourcePackPosition p = positionGetter.apply(existing);
                        boolean fixedBottom = p != null && p.fixedPosition() && p.defaultPosition() == ResourcePackProfile.InsertionPosition.BOTTOM;
                        if (skyblockm$isBaseBottomPack(existing, fixedBottom)) {
                            insertPos = i + 1;
                        } else {
                            break;
                        }
                    }
                }
                items.add(insertPos, item);
                cir.setReturnValue(insertPos);
            }
        }
    }
    //?} else {
    /*@Inject(method = "insert", at = @At("HEAD"), cancellable = true)
    public <T> void modifyInsertionPosition(
            List<T> items, T item, Function<T, ResourcePackProfile> profileGetter,
            boolean listInverted, CallbackInfoReturnable<Integer> cir
    ) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled) {
            if (item instanceof ResourcePackProfile profile && profile.getSource() == ResourcePackSource.SERVER) {
                int insertPos;
                if (listInverted) {
                    insertPos = items.size();
                    for (int i = items.size() - 1; i >= 0; i--) {
                        T existing = items.get(i);
                        ResourcePackProfile p = profileGetter.apply(existing);
                        boolean fixedBottom = p != null && p.isPinned() && p.getInitialPosition() == ResourcePackProfile.InsertionPosition.BOTTOM;
                        if (skyblockm$isBaseBottomPack(p != null ? p : existing, fixedBottom)) {
                            insertPos = i;
                        } else {
                            break;
                        }
                    }
                } else {
                    insertPos = 0;
                    for (int i = 0; i < items.size(); i++) {
                        T existing = items.get(i);
                        ResourcePackProfile p = profileGetter.apply(existing);
                        boolean fixedBottom = p != null && p.isPinned() && p.getInitialPosition() == ResourcePackProfile.InsertionPosition.BOTTOM;
                        if (skyblockm$isBaseBottomPack(p != null ? p : existing, fixedBottom)) {
                            insertPos = i + 1;
                        } else {
                            break;
                        }
                    }
                }
                items.add(insertPos, item);
                cir.setReturnValue(insertPos);
            }
        }
    }
    *///?}
}
