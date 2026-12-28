package despairscent.skyblockm.tweaks.features.renderiteminside;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.21 {
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.FireworkExplosion;
//?}
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?}
//? if <1.21.11 {
/*import net.minecraft.resources.ResourceLocation;
*///?}
//? if <1.21.8 {
/*import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
*///?} else {
import java.util.Optional;
import net.minecraft.nbt.ListTag;
//?}

public class ItemInsideResolver {

    public record FluidDisplay(int cmd, int color) {
        public boolean hasTint() {
            return color >= 0;
        }
    }

    private static final FluidDisplay DEFAULT_FLUID_DISPLAY = new FluidDisplay(3314, 0x7EB8FF);

    private static final Map<String, FluidDisplay> FLUID_DISPLAY_MAP;
    private static final Map<Integer, String> LEGACY_SUGAR_CANE_FLUID_PREFIX_MAP;

    static {
        Map<String, FluidDisplay> map = new HashMap<>();
        // Special non-tinted fluid bar models on minecraft:firework_star (4114..5114)
        map.put("lava", new FluidDisplay(4114, -1));
        map.put("honey", new FluidDisplay(4214, -1));
        map.put("glowstone", new FluidDisplay(4314, -1));
        map.put("saline_solution", new FluidDisplay(4414, -1));
        map.put("prismarine_solution", new FluidDisplay(4514, -1));
        map.put("chromium_solution", new FluidDisplay(4614, -1));
        map.put("zinc_solution", new FluidDisplay(4714, -1));
        map.put("nickel_solution", new FluidDisplay(4814, -1));
        map.put("aluminium_solution", new FluidDisplay(4914, -1));
        map.put("netherrack_solution", new FluidDisplay(5014, -1));
        map.put("netherite_suspension", new FluidDisplay(5114, -1));

        // Tinted fluid bar models on minecraft:firework_star (base/1..5 opaque: 3114..3514, base/6..10 translucent: 3614..4014)
        map.put("acetic_acid", new FluidDisplay(3314, 0xE3E3E3));
        map.put("acetone", new FluidDisplay(3114, 0xFAFAFA));
        map.put("benzol", new FluidDisplay(3114, 0x383838));
        map.put("biodiesel", new FluidDisplay(3314, 0xFF8E3D));
        map.put("biogas", new FluidDisplay(3814, 0xA2FFB5));
        map.put("biomass", new FluidDisplay(3314, 0x86FF4D));
        map.put("bisphenol_a", new FluidDisplay(3314, 0xFE9991));
        map.put("chlorine", new FluidDisplay(3314, 0xDBFF45));
        map.put("coke_oven_gas", new FluidDisplay(3314, 0xD3D3D3));
        map.put("pure_coke_oven_gas", new FluidDisplay(3314, 0xE8E8E8));
        map.put("compressed_air", new FluidDisplay(3514, 0xEAF3FF));
        map.put("coolant", new FluidDisplay(3514, 0x52B5D7));
        map.put("creosote", new FluidDisplay(3414, 0xD1B75E));
        map.put("distilled_water", new FluidDisplay(3514, 0x6682E2));
        map.put("epoxy_resin", new FluidDisplay(3314, 0xFFBE77));
        map.put("ethanol", new FluidDisplay(3314, 0xFFA43A));
        map.put("ethylene", new FluidDisplay(3814, 0xFFFFFF));
        map.put("fermented_biomass", new FluidDisplay(3414, 0x5EE321));
        map.put("fluorine", new FluidDisplay(3314, 0xFAFFD6));
        map.put("fluorine_waste", new FluidDisplay(3314, 0xF9B791));
        map.put("glycerol", new FluidDisplay(3414, 0xEB6F17));
        map.put("gold_iii_chloride", new FluidDisplay(3214, 0xF1E95B));
        map.put("gustavson_complex", new FluidDisplay(3414, 0xDC7D80));
        map.put("helium", new FluidDisplay(3814, 0xFFE5A1));
        map.put("hydrochloric_acid", new FluidDisplay(3314, 0xECFFD7));
        map.put("hydrogen", new FluidDisplay(3214, 0xEBFFFD));
        map.put("hydrogen_fluoride", new FluidDisplay(3314, 0xE2FED2));
        map.put("hydrogen_fluorine", new FluidDisplay(3314, 0xE2FED2));
        map.put("indium_solder", new FluidDisplay(3314, 0x9E88C0));
        map.put("iron_ii_chloride", new FluidDisplay(3314, 0xD2B1E2));
        map.put("iron_iii_chloride", new FluidDisplay(3314, 0xDC93FF));
        map.put("liquid_helium", new FluidDisplay(3314, 0xFFEBB5));
        map.put("liquid_hydrogen", new FluidDisplay(3314, 0xE8FFFC));
        map.put("liquid_methane", new FluidDisplay(3814, 0x999FFF));
        map.put("liquid_oxygen", new FluidDisplay(3314, 0xB5F5FF));
        map.put("matter", new FluidDisplay(3514, 0xB144B2));
        map.put("fluid_matter", new FluidDisplay(3514, 0xB144B2));
        map.put("methane", new FluidDisplay(3614, 0xC0C6FF));
        map.put("methanol", new FluidDisplay(3414, 0x9097FF));
        map.put("molten_tin", new FluidDisplay(3314, 0xD0CECA));
        map.put("nether_concentrate", new FluidDisplay(3414, 0xF28080));
        map.put("nether_oil", new FluidDisplay(3214, 0xFA9696));
        map.put("nether_waste", new FluidDisplay(3114, 0xFAA2A2));
        map.put("nitrogen", new FluidDisplay(3814, 0xD0E8FF));
        map.put("oxygen", new FluidDisplay(3114, 0xBDF4FC));
        map.put("phenol", new FluidDisplay(3314, 0xFFBFFD));
        map.put("phosphoric_acid", new FluidDisplay(3314, 0xFFFB7C));
        map.put("photoresist", new FluidDisplay(3314, 0x7A49A5));
        map.put("photoresist_developer", new FluidDisplay(3314, 0xC8E6FF));
        map.put("polyethylene", new FluidDisplay(3314, 0xFFFFFF));
        map.put("polyvinyl_chloride", new FluidDisplay(3514, 0xFFFFFF));
        map.put("pure_titanium_tetrachloride", new FluidDisplay(3314, 0xB5617A));
        map.put("resin", new FluidDisplay(3514, 0xBB9F3F));
        map.put("rocket_fuel_mk_1", new FluidDisplay(3414, 0xD09D42));
        map.put("rocket_fuel_mk_2", new FluidDisplay(3414, 0x8F7A9C));
        map.put("rocket_fuel_mk_3", new FluidDisplay(3314, 0xF6DEAC));
        map.put("seed_oil", new FluidDisplay(3314, 0xFFFDD5));
        map.put("sodium_persulfate", new FluidDisplay(3314, 0xD7D1FF));
        map.put("solder", new FluidDisplay(3314, 0xD5EDFF));
        map.put("steam", new FluidDisplay(3514, 0xEAF3FF));
        map.put("sulfur_hexafluoride", new FluidDisplay(3814, 0xE8F5A0));
        map.put("sulphuric_acid", new FluidDisplay(3214, 0xB8B831));
        map.put("titanium_tetrachloride", new FluidDisplay(3314, 0xDA510E));
        map.put("turpentine", new FluidDisplay(3414, 0xF8DE84));
        map.put("uranium_hexafluoride", new FluidDisplay(3314, 0x93EC80));
        map.put("vinyl_chloride", new FluidDisplay(4014, 0xFFFFFF));
        map.put("water", new FluidDisplay(3514, 0x5270D7));
        FLUID_DISPLAY_MAP = Collections.unmodifiableMap(map);

        // Legacy sugar_cane CMD prefix (cmd / 100) -> fluid name, for old NBT without ES.Fluid
        Map<Integer, String> legacy = new HashMap<>();
        legacy.put(21000, "water");
        legacy.put(21001, "saline_solution");
        legacy.put(21002, "sulphuric_acid");
        legacy.put(21006, "honey");
        legacy.put(21008, "steam");
        legacy.put(21009, "compressed_air");
        legacy.put(21011, "matter");
        legacy.put(21012, "distilled_water");
        legacy.put(21013, "creosote");
        legacy.put(21014, "coolant");
        legacy.put(21018, "polyethylene");
        legacy.put(21019, "polyvinyl_chloride");
        legacy.put(21020, "coke_oven_gas");
        legacy.put(21021, "benzol");
        legacy.put(21022, "biomass");
        legacy.put(21023, "ethanol");
        legacy.put(21024, "ethylene");
        legacy.put(21025, "vinyl_chloride");
        legacy.put(21026, "solder");
        legacy.put(21027, "helium");
        legacy.put(21028, "liquid_helium");
        legacy.put(21029, "hydrogen");
        legacy.put(21030, "oxygen");
        legacy.put(21031, "chlorine");
        legacy.put(21032, "phenol");
        legacy.put(21033, "fermented_biomass");
        legacy.put(21034, "phosphoric_acid");
        legacy.put(21035, "methane");
        legacy.put(21036, "methanol");
        legacy.put(21037, "seed_oil");
        legacy.put(21038, "biodiesel");
        legacy.put(21039, "glycerol");
        legacy.put(21040, "iron_iii_chloride");
        legacy.put(21041, "hydrochloric_acid");
        legacy.put(21042, "sodium_persulfate");
        legacy.put(21043, "acetic_acid");
        legacy.put(21044, "acetone");
        legacy.put(21045, "bisphenol_a");
        legacy.put(21046, "epoxy_resin");
        legacy.put(21047, "glowstone");
        legacy.put(21049, "biogas");
        legacy.put(21050, "rocket_fuel_mk_1");
        legacy.put(21051, "rocket_fuel_mk_2");
        legacy.put(21052, "rocket_fuel_mk_3");
        legacy.put(21053, "liquid_oxygen");
        legacy.put(21054, "liquid_methane");
        legacy.put(21055, "liquid_hydrogen");
        legacy.put(21056, "resin");
        legacy.put(21057, "turpentine");
        legacy.put(21058, "chromium_solution");
        legacy.put(21059, "zinc_solution");
        legacy.put(21060, "nickel_solution");
        legacy.put(21061, "aluminium_solution");
        legacy.put(21062, "netherrack_solution");
        legacy.put(21063, "prismarine_solution");
        legacy.put(21065, "lava");
        legacy.put(21066, "gold_iii_chloride");
        legacy.put(21067, "nether_oil");
        legacy.put(21068, "nether_concentrate");
        legacy.put(21069, "nether_waste");
        legacy.put(21070, "gustavson_complex");
        legacy.put(21071, "netherite_suspension");
        legacy.put(21072, "hydrogen_fluorine");
        legacy.put(21073, "fluorine");
        legacy.put(21074, "uranium_hexafluoride");
        legacy.put(21075, "fluorine_waste");
        legacy.put(21076, "titanium_tetrachloride");
        legacy.put(21077, "pure_titanium_tetrachloride");
        legacy.put(21078, "iron_ii_chloride");
        LEGACY_SUGAR_CANE_FLUID_PREFIX_MAP = Collections.unmodifiableMap(legacy);
    }

    public static FluidDisplay getFluidDisplay(String fluidId) {
        if (fluidId == null || fluidId.isEmpty()) return null;
        String key = fluidId;
        int colon = key.indexOf(':');
        if (colon != -1) {
            key = key.substring(colon + 1);
        }
        return FLUID_DISPLAY_MAP.get(key.toLowerCase(Locale.ROOT));
    }

    public static Integer getFluidCmd(String fluidId) {
        FluidDisplay display = getFluidDisplay(fluidId);
        return display != null ? display.cmd() : null;
    }

    public static ItemStack createStack(Item item, int cmd) {
        ItemStack stack = new ItemStack(item);
        if (cmd > 0) {
            //? if <=1.20.4 {
            /*stack.getOrCreateTag().putInt("CustomModelData", cmd);
            *///?} elif <=1.21.3 {
            /*stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(cmd));
            *///?} else {
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(
                    List.of((float) cmd),
                    List.of(),
                    List.of(),
                    List.of()
            ));
            //?}
        }
        return stack;
    }

    public static void applyFireworkColor(ItemStack stack, int color) {
        if (stack == null || stack.isEmpty() || color < 0) return;
        int rgb = color & 0xFFFFFF;
        //? if <=1.20.4 {
        /*stack.getOrCreateTagElement("Explosion").putIntArray("Colors", new int[]{rgb});
        *///?} else {
        stack.set(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(
                FireworkExplosion.Shape.SMALL_BALL,
                IntList.of(rgb),
                IntList.of(),
                false,
                false
        ));
        //?}
    }

    public static ItemStack createFluidStack(FluidDisplay display) {
        FluidDisplay effective = display != null ? display : DEFAULT_FLUID_DISPLAY;
        ItemStack stack = createStack(Items.FIREWORK_STAR, effective.cmd());
        if (effective.hasTint()) {
            applyFireworkColor(stack, effective.color());
        }
        return stack;
    }

    private static int getCmdFromCompound(CompoundTag nbt) {
        if (nbt == null) return -1;
        //? if <=1.21.3 {
        /*if (nbt.contains("CustomModelData", Tag.TAG_ANY_NUMERIC)) {
            return nbt.getInt("CustomModelData");
        }
        if (nbt.contains("custom_model_data", Tag.TAG_ANY_NUMERIC)) {
            return nbt.getInt("custom_model_data");
        }
        if (nbt.contains("minecraft:custom_model_data", Tag.TAG_ANY_NUMERIC)) {
            return nbt.getInt("minecraft:custom_model_data");
        }
        return -1;
        *///?} else {
        if (nbt.contains("CustomModelData")) {
            int val = nbt.getInt("CustomModelData").orElse(-1);
            if (val != -1) return val;
        }
        if (nbt.contains("custom_model_data")) {
            int val = nbt.getInt("custom_model_data").orElse(-1);
            if (val != -1) return val;
        }
        if (nbt.contains("minecraft:custom_model_data")) {
            int val = nbt.getInt("minecraft:custom_model_data").orElse(-1);
            if (val != -1) return val;
            CompoundTag cmdComp = nbt.getCompoundOrEmpty("minecraft:custom_model_data");
            if (!cmdComp.isEmpty() && cmdComp.contains("floats")) {
                ListTag floats = cmdComp.getListOrEmpty("floats");
                if (!floats.isEmpty()) {
                    float f = floats.getFloatOr(0, -1.0f);
                    if (f >= 0.0f) return Math.round(f);
                }
            }
        }
        return -1;
        //?}
    }

    private static int extractCmd(CompoundTag stackNbt) {
        if (stackNbt == null) return -1;
        //? if <=1.21.3 {
        /*if (stackNbt.contains("tag", Tag.TAG_COMPOUND)) {
            int cmd = getCmdFromCompound(stackNbt.getCompound("tag"));
            if (cmd != -1) return cmd;
        }
        if (stackNbt.contains("components", Tag.TAG_COMPOUND)) {
            int cmd = getCmdFromCompound(stackNbt.getCompound("components"));
            if (cmd != -1) return cmd;
        }
        if (stackNbt.contains("custom_data", Tag.TAG_COMPOUND)) {
            int cmd = getCmdFromCompound(stackNbt.getCompound("custom_data"));
            if (cmd != -1) return cmd;
        }
        *///?} else {
        if (stackNbt.contains("tag")) {
            int cmd = getCmdFromCompound(stackNbt.getCompoundOrEmpty("tag"));
            if (cmd != -1) return cmd;
        }
        if (stackNbt.contains("components")) {
            int cmd = getCmdFromCompound(stackNbt.getCompoundOrEmpty("components"));
            if (cmd != -1) return cmd;
        }
        if (stackNbt.contains("minecraft:custom_data")) {
            int cmd = getCmdFromCompound(stackNbt.getCompoundOrEmpty("minecraft:custom_data"));
            if (cmd != -1) return cmd;
        }
        if (stackNbt.contains("custom_data")) {
            int cmd = getCmdFromCompound(stackNbt.getCompoundOrEmpty("custom_data"));
            if (cmd != -1) return cmd;
        }
        //?}
        return getCmdFromCompound(stackNbt);
    }

    private static int getFirstColorFromExplosion(CompoundTag explosion) {
        if (explosion == null || explosion.isEmpty()) return -1;
        //? if <=1.21.3 {
        /*if (explosion.contains("Colors", Tag.TAG_INT_ARRAY)) {
            int[] colors = explosion.getIntArray("Colors");
            if (colors.length > 0) return colors[0] & 0xFFFFFF;
        }
        if (explosion.contains("colors", Tag.TAG_INT_ARRAY)) {
            int[] colors = explosion.getIntArray("colors");
            if (colors.length > 0) return colors[0] & 0xFFFFFF;
        }
        if (explosion.contains("Colors", Tag.TAG_LIST)) {
            ListTag list = explosion.getList("Colors", Tag.TAG_INT);
            if (!list.isEmpty()) return list.getInt(0) & 0xFFFFFF;
        }
        if (explosion.contains("colors", Tag.TAG_LIST)) {
            ListTag list = explosion.getList("colors", Tag.TAG_INT);
            if (!list.isEmpty()) return list.getInt(0) & 0xFFFFFF;
        }
        return -1;
        *///?} else {
        Optional<int[]> upper = explosion.getIntArray("Colors");
        if (upper.isPresent() && upper.get().length > 0) {
            return upper.get()[0] & 0xFFFFFF;
        }
        Optional<int[]> lower = explosion.getIntArray("colors");
        if (lower.isPresent() && lower.get().length > 0) {
            return lower.get()[0] & 0xFFFFFF;
        }
        if (explosion.contains("Colors")) {
            ListTag list = explosion.getListOrEmpty("Colors");
            if (!list.isEmpty()) {
                Optional<Integer> c = list.getInt(0);
                if (c.isPresent()) return c.get() & 0xFFFFFF;
            }
        }
        if (explosion.contains("colors")) {
            ListTag list = explosion.getListOrEmpty("colors");
            if (!list.isEmpty()) {
                Optional<Integer> c = list.getInt(0);
                if (c.isPresent()) return c.get() & 0xFFFFFF;
            }
        }
        return -1;
        //?}
    }

    private static int getFireworkColorFromCompound(CompoundTag nbt) {
        if (nbt == null || nbt.isEmpty()) return -1;
        //? if <=1.21.3 {
        /*if (nbt.contains("Explosion", Tag.TAG_COMPOUND)) {
            int c = getFirstColorFromExplosion(nbt.getCompound("Explosion"));
            if (c != -1) return c;
        }
        if (nbt.contains("minecraft:firework_explosion", Tag.TAG_COMPOUND)) {
            int c = getFirstColorFromExplosion(nbt.getCompound("minecraft:firework_explosion"));
            if (c != -1) return c;
        }
        if (nbt.contains("firework_explosion", Tag.TAG_COMPOUND)) {
            int c = getFirstColorFromExplosion(nbt.getCompound("firework_explosion"));
            if (c != -1) return c;
        }
        return -1;
        *///?} else {
        if (nbt.contains("Explosion")) {
            int c = getFirstColorFromExplosion(nbt.getCompoundOrEmpty("Explosion"));
            if (c != -1) return c;
        }
        if (nbt.contains("minecraft:firework_explosion")) {
            int c = getFirstColorFromExplosion(nbt.getCompoundOrEmpty("minecraft:firework_explosion"));
            if (c != -1) return c;
        }
        if (nbt.contains("firework_explosion")) {
            int c = getFirstColorFromExplosion(nbt.getCompoundOrEmpty("firework_explosion"));
            if (c != -1) return c;
        }
        return -1;
        //?}
    }

    private static int extractFireworkColor(CompoundTag stackNbt) {
        if (stackNbt == null || stackNbt.isEmpty()) return -1;
        //? if <=1.21.3 {
        /*if (stackNbt.contains("tag", Tag.TAG_COMPOUND)) {
            int c = getFireworkColorFromCompound(stackNbt.getCompound("tag"));
            if (c != -1) return c;
        }
        if (stackNbt.contains("components", Tag.TAG_COMPOUND)) {
            int c = getFireworkColorFromCompound(stackNbt.getCompound("components"));
            if (c != -1) return c;
        }
        if (stackNbt.contains("custom_data", Tag.TAG_COMPOUND)) {
            int c = getFireworkColorFromCompound(stackNbt.getCompound("custom_data"));
            if (c != -1) return c;
        }
        *///?} else {
        if (stackNbt.contains("tag")) {
            int c = getFireworkColorFromCompound(stackNbt.getCompoundOrEmpty("tag"));
            if (c != -1) return c;
        }
        if (stackNbt.contains("components")) {
            int c = getFireworkColorFromCompound(stackNbt.getCompoundOrEmpty("components"));
            if (c != -1) return c;
        }
        if (stackNbt.contains("minecraft:custom_data")) {
            int c = getFireworkColorFromCompound(stackNbt.getCompoundOrEmpty("minecraft:custom_data"));
            if (c != -1) return c;
        }
        if (stackNbt.contains("custom_data")) {
            int c = getFireworkColorFromCompound(stackNbt.getCompoundOrEmpty("custom_data"));
            if (c != -1) return c;
        }
        //?}
        return getFireworkColorFromCompound(stackNbt);
    }

    private static String readString(CompoundTag nbt, String key) {
        if (nbt == null || !nbt.contains(key)) return "";
        //? if >1.21.3 {
        return nbt.getStringOr(key, "");
        //?} else {
        /*return nbt.getString(key);
        *///?}
    }

    public static ItemStack resolveItemInside(CompoundTag stackNbt) {
        if (stackNbt == null || stackNbt.isEmpty()) {
            return ItemStack.EMPTY;
        }

        String fluid = readString(stackNbt, "ES.Fluid");
        if (fluid.isEmpty()) {
            fluid = readString(stackNbt, "Fluid");
        }

        String id = readString(stackNbt, "id");
        if (id.isEmpty()) {
            id = readString(stackNbt, "minecraft:item_model");
        }

        int cmd = extractCmd(stackNbt);

        // 1. If the NBT already specifies minecraft:firework_star with a valid CMD (new fluid bar or tinted item),
        // preserve its exact CMD and firework explosion color.
        if ("minecraft:firework_star".equals(id) && cmd > 0) {
            ItemStack stack = createStack(Items.FIREWORK_STAR, cmd);
            int fwColor = extractFireworkColor(stackNbt);
            if (fwColor < 0 && !fluid.isEmpty() && cmd >= 3100 && cmd <= 4015) {
                FluidDisplay fd = getFluidDisplay(fluid);
                if (fd != null && fd.hasTint()) {
                    fwColor = fd.color();
                }
            }
            if (fwColor >= 0) {
                applyFireworkColor(stack, fwColor);
            }
            return stack;
        }

        // 2. Resolve fluid by ES.Fluid / Fluid tag to the new firework_star fluid bar model
        if (!fluid.isEmpty()) {
            FluidDisplay display = getFluidDisplay(fluid);
            return createFluidStack(display);
        }

        if (id.isEmpty()) {
            return ItemStack.EMPTY;
        }

        // 3. Migrate legacy sugar_cane fluid bar CMDs (21000xx..21078xx) to the new firework_star fluid bar model
        if ("minecraft:sugar_cane".equals(id) && cmd >= 2100000 && cmd < 2107900) {
            String legacyFluid = LEGACY_SUGAR_CANE_FLUID_PREFIX_MAP.get(cmd / 100);
            if (legacyFluid != null) {
                return createFluidStack(getFluidDisplay(legacyFluid));
            }
        }

        // 4. Resolve regular item
        Item item;
        if ("mechsandtechs:block".equals(id) || id.startsWith("mechsandtechs:")) {
            item = Items.BARRIER;
        } else {
            //? if >=1.21.11 {
            Identifier identifier = Identifier.tryParse(id);
            //?} else {
            /*ResourceLocation identifier = ResourceLocation.tryParse(id);
            *///?}
            //? if >=1.21.3 {
            item = identifier != null ? BuiltInRegistries.ITEM.getValue(identifier) : Items.AIR;
            //?} else {
            /*item = identifier != null ? BuiltInRegistries.ITEM.get(identifier) : Items.AIR;
            *///?}
            if (item == Items.AIR) {
                if (cmd > 0 || stackNbt.contains("MechID")) {
                    item = Items.BARRIER;
                }
            }
        }

        if (item == Items.AIR) {
            return ItemStack.EMPTY;
        }

        ItemStack result = createStack(item, cmd);
        if (item == Items.FIREWORK_STAR) {
            int fwColor = extractFireworkColor(stackNbt);
            if (fwColor >= 0) {
                applyFireworkColor(result, fwColor);
            }
        }
        return result;
    }
}
