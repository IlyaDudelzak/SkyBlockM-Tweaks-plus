package despairscent.skyblockm.tweaks.features.esterminalscroll;

//? if >=1.21.11 {
import com.mojang.blaze3d.font.GlyphInfo;
import java.util.function.Supplier;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Style;

public class InvisibleGlyphSupplier implements Supplier<BakedGlyph> {
    private final Supplier<BakedGlyph> originalSupplier;

    public InvisibleGlyphSupplier(Supplier<BakedGlyph> originalSupplier) {
        this.originalSupplier = originalSupplier;
    }

    @Override
    public BakedGlyph get() {
        if (originalSupplier == null) return null;
        BakedGlyph original = originalSupplier.get();
        if (original == null) return null;
        return new InvisibleBakedGlyph(original);
    }

    public static class InvisibleBakedGlyph implements BakedGlyph {
        private final BakedGlyph original;

        public InvisibleBakedGlyph(BakedGlyph original) {
            this.original = original;
        }

        @Override
        public GlyphInfo info() {
            return original.info();
        }

        @Override
        public TextRenderable.Styled createGlyph(float x, float y, int color, int shadowColor, Style style, float boldOffset, float shadowOffset) {
            return null;
        }
    }
}
//?}
