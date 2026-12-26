package despairscent.skyblockm.tweaks.features.itemdisplay;

import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class HitboxUtils {
    public static AABB calculateDisplayBox(Display.ItemDisplay display) {
        try {
            var renderState = display.renderState();
            if (renderState == null) return null;
            
            var data = display.itemRenderState();
            if (data == null || data.itemStack().isEmpty()) return null;
            
            com.mojang.blaze3d.vertex.PoseStack ms = new com.mojang.blaze3d.vertex.PoseStack();
            
            org.joml.Quaternionf billboardRot = new org.joml.Quaternionf().rotationYXZ(
                (float) Math.toRadians(-display.getYRot()),
                (float) Math.toRadians(display.getXRot()),
                0.0f
            );
            //? if >=26.3 {
            /*ms.rotate(billboardRot);
            *///?} else {
            ms.mulPose(billboardRot);
            //?}
            
            //? if >=1.21 {
            ms.mulPose(renderState.transformation().get(1.0f).getMatrix());
            //?} else {
            /*ms.mulPoseMatrix(renderState.transformation().get(1.0f).getMatrix());
            *///?}
            
            //? if >=26.3 {
            /*ms.rotate(Axis.YP.rotation((float)Math.PI));
            *///?} else {
            ms.mulPose(Axis.YP.rotation((float)Math.PI));
            //?}
            
            AABB rawBounds = new AABB(0, 0, 0, 1, 1, 1);
            if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
                //? if >=1.21.8 {
                rawBounds = ModelBoundsCache.getBounds(data.itemStack(), data.itemTransform());
                //?} else {
                /*rawBounds = ModelBoundsCache.getBounds(data.itemStack());
                
                net.minecraft.client.resources.model.BakedModel itemModel = net.minecraft.client.Minecraft.getInstance().getItemRenderer().getModel(data.itemStack(), null, null, 0);
                if (itemModel != null) {
                    itemModel.getTransforms().getTransform(data.itemTransform()).apply(false, ms);
                }
                *///?}
            }
            
            //? if <1.21.8 {
            /*ms.translate(-0.5f, -0.5f, -0.5f);
            *///?}
            Matrix4f matrix = ms.last().pose();
            
            Vector3f[] corners = new Vector3f[] {
                new Vector3f((float) rawBounds.minX, (float) rawBounds.minY, (float) rawBounds.minZ),
                new Vector3f((float) rawBounds.minX, (float) rawBounds.minY, (float) rawBounds.maxZ),
                new Vector3f((float) rawBounds.minX, (float) rawBounds.maxY, (float) rawBounds.minZ),
                new Vector3f((float) rawBounds.minX, (float) rawBounds.maxY, (float) rawBounds.maxZ),
                new Vector3f((float) rawBounds.maxX, (float) rawBounds.minY, (float) rawBounds.minZ),
                new Vector3f((float) rawBounds.maxX, (float) rawBounds.minY, (float) rawBounds.maxZ),
                new Vector3f((float) rawBounds.maxX, (float) rawBounds.maxY, (float) rawBounds.minZ),
                new Vector3f((float) rawBounds.maxX, (float) rawBounds.maxY, (float) rawBounds.maxZ)
            };
            
            double dx = display.getX();
            double dy = display.getY();
            double dz = display.getZ();
            
            double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
            
            for (Vector3f corner : corners) {
                corner.mulPosition(matrix);
                double cx = corner.x + dx;
                double cy = corner.y + dy;
                double cz = corner.z + dz;
                if (cx < minX) minX = cx;
                if (cy < minY) minY = cy;
                if (cz < minZ) minZ = cz;
                if (cx > maxX) maxX = cx;
                if (cy > maxY) maxY = cy;
                if (cz > maxZ) maxZ = cz;
            }

            return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
}
