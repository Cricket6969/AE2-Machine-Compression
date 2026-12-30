package dev.ae2compression;

import appeng.api.util.AEColor;
import appeng.core.definitions.AEBlocks;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public final class TooltipTests {
    private static final String PREFIX = "tooltip.ae2compression.";

    @GameTest(template = "empty")
    public static void tierRatings(GameTestHelper h) {
        for (var t : Tier.enabled()) {
            int i = t.ordinal();
            check(h, t.block(), "inscriber", t.capacity());
            check(h, t.provider(), "provider", t.defaultPatterns);
            check(h, t.iface(), "interface", t.defaultRequests());
            check(h, t.drive(), "drive", 20 + i * 10);
            check(h, t.charger(), "charger", new int[]{2,4,8,16,24,32,40,48,64}[i]);
            check(h, t.growth(), "growth", new int[]{2,3,4,6,8,12,16,24,32}[i]);
            check(h, t.processor(), "processor", new int[]{2,3,4,5,6,8,10,12,16}[i]);
            check(h, t.chamber(), "chamber", 80 << i);
            check(h, t.resonance(), "resonance", 40 << i);
            check(h, NetworkRegistry.controller(t), "controller", 36 + i * 4);
            for (var color : AEColor.values()) {
                check(h, CableRegistry.item(t, true, color), "cable", 36 + i * 4);
                check(h, CableRegistry.item(t, false, color), "cable", 36 + i * 4);
            }
        }
        var original = AEBlocks.INSCRIBER.stack().getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.NORMAL);
        h.assertTrue(original.stream().noneMatch(TooltipTests::isRating), "Modified native Inscriber tooltip");
        h.succeed();
    }

    private static boolean isRating(Component line) {
        return line.getContents() instanceof TranslatableContents text && text.getKey().startsWith(PREFIX);
    }

    private static void check(GameTestHelper h, ItemLike item, String key, int expected) {
        var stack = new ItemStack(item);
        var lines = stack.getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.NORMAL);
        h.assertTrue(lines.stream().filter(TooltipTests::isRating).count() == 1
                && lines.get(1).getContents() instanceof TranslatableContents text
                && text.getKey().equals(PREFIX + key) && text.getArgs().length == 1
                && text.getArgs()[0] instanceof Component value && value.getString().equals(Integer.toString(expected)),
                stack + " expected " + key + " " + expected + ", got " + lines);
    }
}
