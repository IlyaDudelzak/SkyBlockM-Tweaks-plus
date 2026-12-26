package despairscent.skyblockm.tweaks.features.nuclearcalculator;

import net.minecraft.world.item.ItemStack;

public class ModelDataHelper {

    public static int getCustomModelData(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return -1;

        //? if <=1.20.4 {
        /*if (stack.hasTag() && stack.getTag().contains("CustomModelData")) {
            return stack.getTag().getInt("CustomModelData");
        }
        return -1;
        *///?} else {
        // 1. Проверяем штатный дата-компонент CustomModelData
        net.minecraft.world.item.component.CustomModelData comp =
                stack.get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
        if (comp != null) {
            //? if <=1.21.3 {
            /*return comp.value();
            *///?} else {
            return comp.floats().isEmpty() ? -1 : (int) (float) comp.floats().getFirst();
             //?}
        }

        // 2. Запасной вариант: кастомный NBT (custom_data)
        net.minecraft.world.item.component.CustomData customData =
                stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);

        if (customData != null) {
            net.minecraft.nbt.CompoundTag nbt = customData.copyTag();
            if (nbt.contains("CustomModelData")) {
                //? if <=1.21.3 {
                /*return nbt.getInt("CustomModelData");
                *///?} else {
                return nbt.getInt("CustomModelData").orElse(-1);
                 //?}
            }
        }

        return -1;
        //?}
    }

    public static ItemStack createReactorStack(int cmd, String name) {
        ItemStack stack = new ItemStack(net.minecraft.world.item.Items.WOODEN_HOE);
        //? if <=1.20.4 {
        /*net.minecraft.nbt.CompoundTag nbt = stack.getOrCreateTag();
        nbt.putInt("CustomModelData", cmd);
        stack.setHoverName(net.minecraft.network.chat.Component.literal(name));
        *///?} elif <=1.21.3 {
        /*stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                new net.minecraft.world.item.component.CustomModelData(cmd));
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(name));
        *///?} else {
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                new net.minecraft.world.item.component.CustomModelData(
                        java.util.List.of((float) cmd),
                        java.util.List.of(),
                        java.util.List.of(),
                        java.util.List.of()
                ));
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(name));
        //?}
        return stack;
    }
}
