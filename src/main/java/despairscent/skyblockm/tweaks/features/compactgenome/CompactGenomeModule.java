package despairscent.skyblockm.tweaks.features.compactgenome;

import despairscent.skyblockm.tweaks.ModUtils;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import java.util.ArrayList;
import java.util.List;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;
import static despairscent.skyblockm.tweaks.ModUtils.getLiteralNested;

public class CompactGenomeModule {

    private static final GenomeType<?>[] FORMAT = new GenomeType[]{
            Genomes.SPEED,
            Genomes.LIFESPAN,
            Genomes.FERTILITY,
            null,
            Genomes.NOCTURNAL,
            Genomes.FLYER,
            null,
            Genomes.EFFECT,
            null,
            Genomes.TEMPERATURE,
            Genomes.HUMIDITY,
            Genomes.FLOWERS
    };

    private static boolean isGenomeHeader(String line) {
        if (line == null) return false;
        String trimmed = line.trim();
        return trimmed.equals("Изученные гены:") ||
               trimmed.equals("Вивчені гени:") ||
               trimmed.equals("Досліджені гени:") ||
               trimmed.equals("Researched genes:") ||
               trimmed.equals("Discovered genes:") ||
               trimmed.equals("Analyzed genes:") ||
               trimmed.toLowerCase().contains("гены:") ||
               trimmed.toLowerCase().contains("гени:") ||
               trimmed.toLowerCase().contains("genes:");
    }

    public static void init() {
        //? if >=1.20.5 {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> processTooltip(lines));
        //?} else {
        /*ItemTooltipCallback.EVENT.register((stack, context, lines) -> processTooltip(lines));
        *///?}
    }

    private static void processTooltip(List<Component> lines) {
        if (!CONFIG.compactGenome.enabled) {
            return;
        }

            int start = 0;
            for (; start < lines.size(); start++) {
                if (isGenomeHeader(getLiteralNested(lines.get(start), 0))) {
                    break;
                }
            }
            if (start == lines.size()) {
                return;
            }

            var genomeSet = new GenomeSet();

            int end = start + 1;
            while (end + 3 <= lines.size()) {
                String name = getLiteralNested(lines.get(end), 0);
                if (name == null || !name.startsWith("• ")) {
                    break;
                }
                name = name.substring(2);

                GenomeParser<?> parser = GenomeParser.get(name);
                if (parser == null || !parseLines(genomeSet, parser, lines, end)) {
                    end = -1;
                    break;
                }

                end += 3;
            }

            if (end < start || genomeSet.isEmpty()) {
                return;
            }
            lines.subList(start, end).clear();

            lines.addAll(start, generateLines(genomeSet, FORMAT));
    }

    private static <G> boolean parseLines(GenomeSet genomeSet, GenomeParser<G> parser, List<Component> lines, int i) {
        String firstStr = getLiteralNested(lines.get(i + 1), 1);
        String secondStr = getLiteralNested(lines.get(i + 2), 1);
        if (firstStr == null || secondStr == null) {
            return false;
        }

        G first = parser.valueParser().apply(firstStr.trim());
        G second = parser.valueParser().apply(secondStr.trim());
        if (first == null || second == null) {
            return false;
        }

        GenomeVariant firstVariant = GenomeVariant.parse(getLiteralNested(lines.get(i + 1), 3));
        GenomeVariant secondVariant = GenomeVariant.parse(getLiteralNested(lines.get(i + 2), 3));

        genomeSet.put(parser.type(), first, firstVariant, second, secondVariant);
        return true;
    }

    private static List<Component> generateLines(GenomeSet genomeSet, GenomeType<?>[] format) {
        var lines = new ArrayList<Component>();
        Component empty = Component.empty();

        boolean writingSection = false;
        for (GenomeType<?> type : format) {
            if (type == null) {
                if (writingSection) {
                    lines.add(empty);
                    writingSection = false;
                }
                continue;
            }

            if (!genomeSet.contains(type)) {
                continue;
            }
            writingSection = true;

            GenomePair<?> pair = genomeSet.get(type);
            MutableComponent line = Component.empty()
                    .append(GenomeCompacter.get(type).copy().withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(": ").withStyle(ChatFormatting.GOLD))
                    .append(GenomeCompacter.get(type, pair.first()).copy().withStyle(ChatFormatting.WHITE));
            if (pair.first() != pair.second()) {
                line.append(Component.literal(" (").withStyle(ChatFormatting.GRAY))
                    .append(GenomeCompacter.get(type, pair.second()).copy().withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(")").withStyle(ChatFormatting.GRAY));
            }
            lines.add(line);
        }

        if (!lines.isEmpty() && lines.get(lines.size() - 1) == empty) {
            return lines.subList(0, lines.size() - 1);
        }

        return lines;
    }

}
