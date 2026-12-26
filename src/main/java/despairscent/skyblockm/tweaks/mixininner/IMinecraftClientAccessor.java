package despairscent.skyblockm.tweaks.mixininner;

//? if <1.21.8 {
/*import net.minecraft.client.color.item.ItemColors;

public interface IMinecraftClientAccessor {
    ItemColors skyblockm$getItemColors();
    void skyblockm$checkAccountSwitch();
}
*///?} else {
public interface IMinecraftClientAccessor {
    void skyblockm$checkAccountSwitch();
}
//?}
