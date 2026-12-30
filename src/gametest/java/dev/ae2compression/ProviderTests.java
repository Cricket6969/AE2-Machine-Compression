package dev.ae2compression;

import java.util.ArrayList;
import java.util.List;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.core.network.clientbound.PatternAccessTerminalPacket;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public class ProviderTests {
    @GameTest(template = "empty")
    public static void terminalWireFormat(GameTestHelper h) {
        // Integrated clients can bypass serialization. Exercise the exact AE2 remote packet codec.
        var slots = new Int2ObjectOpenHashMap<ItemStack>();
        var pattern = PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT), 1)),
                List.of(new GenericStack(AEItemKey.of(Items.GOLD_NUGGET), 9)));
        for (int i = 0; i < 252; i++) slots.put(i, pattern);
        var full = PatternAccessTerminalPacket.fullUpdate(7L, 252, 1L, PatternContainerGroup.nothing(), slots);
        for (var update : List.of(full, PatternAccessTerminalPacket.incrementalUpdate(7L, slots))) {
            var received = new Int2ObjectOpenHashMap<ItemStack>();
            TerminalUpdates.split(update, part -> {
                var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
                try {
                    PatternAccessTerminalPacket.STREAM_CODEC.encode(buffer, part);
                    var copy = PatternAccessTerminalPacket.STREAM_CODEC.decode(buffer);
                    h.assertTrue(copy.fullUpdate() == (update.fullUpdate() && received.isEmpty())
                            && copy.inventoryId() == 7L && copy.slots().size() <= 128, "Terminal packet framing");
                    received.putAll(copy.slots());
                } finally {
                    buffer.release();
                }
            });
            h.assertTrue(received.keySet().equals(slots.keySet()) && received.values().stream()
                    .allMatch(stack -> ItemStack.matches(pattern, stack)), "Corrupted terminal snapshot");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void providerPages(GameTestHelper h) {
        var pos = new BlockPos(4, 2, 4);
        var player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var second = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var pattern = PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT), 1)),
                List.of(new GenericStack(AEItemKey.of(Items.GOLD_NUGGET), 9)));
        for (var tier : Tier.enabled()) {
            h.setBlock(pos, tier.provider());
            ProviderEntity be = h.getBlockEntity(pos);
            var menu = new ProviderMenu(ProviderRegistry.MENU.get(), 1, player.getInventory(), be);
            var other = new ProviderMenu(ProviderRegistry.MENU.get(), 2, second.getInventory(), be);
            int size = tier.defaultPatterns;
            h.assertTrue(menu.pages() == Math.ceilDiv(size, 72), "Wrong pages " + tier);
            menu.selectPage(menu.pages());
            menu.selectPage(-1);
            h.assertTrue(menu.page() == 0, "Invalid page accepted");
            menu.selectPage(menu.pages() - 1);
            int start = menu.page() * 72;
            h.assertTrue(other.page() == 0 && other.patternSlots().getFirst().isActive(), "Shared cursor");
            for (int i = 0; i < size; i++)
                h.assertTrue(menu.patternSlots().get(i).isActive() == (i >= start), "Active slot " + i);
            var input = menu.slots.stream().filter(s -> s.container == player.getInventory()).findFirst().orElseThrow();
            input.set(pattern.copy());
            menu.quickMoveStack(player, input.index);
            h.assertTrue(input.getItem().isEmpty() && ItemStack.matches(pattern, be.getTerminalPatternInventory()
                    .getStackInSlot(start)), "Shift click did not target current page " + tier);
            if (start > 0) {
                var viewer = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
                menu.doAction(viewer, appeng.helpers.InventoryAction.MOVE_REGION, menu.patternSlots().getFirst().index, 0);
                h.assertTrue(ItemStack.matches(pattern, be.getTerminalPatternInventory().getStackInSlot(start)),
                        "A delayed move-region action emptied the wrong page");
            }
            menu.quickMoveStack(player, menu.patternSlots().get(start).index);
            h.assertTrue(be.getTerminalPatternInventory().getStackInSlot(start).isEmpty(), "Removal " + tier);
            player.getInventory().clearContent();
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void providerPersistence(GameTestHelper h) {
        var pos = new BlockPos(4, 2, 4);
        var tier = Tier.enabled().getLast();
        var level = h.getLevel();
        var registry = level.registryAccess();
        h.setBlock(pos, tier.provider());
        ProviderEntity source = h.getBlockEntity(pos);
        source.setPriority(37);
        var inv = source.getTerminalPatternInventory();
        var expected = new ArrayList<ItemStack>();
        for (int i = 0; i < inv.size(); i++) {
            var stack = PatternDetailsHelper.encodeProcessingPattern(
                    List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT), i + 1)),
                    List.of(new GenericStack(AEItemKey.of(Items.GOLD_NUGGET), (i + 1) * 9L)));
            expected.add(stack.copy());
            inv.setItemDirect(i, stack);
        }
        var result = new GenericStack(AEItemKey.of(Items.GOLD_NUGGET), 9);
        source.getLogic().getReturnInv().setStack(8, result);
        var saved = source.saveWithoutMetadata(registry);
        var small = new ProviderEntity(source.getBlockPos(), Tier.COPPER.provider().defaultBlockState());
        small.loadWithComponents(saved, registry);
        var drops = new ArrayList<ItemStack>();
        small.addAdditionalDrops(level, source.getBlockPos(), drops);
        h.assertTrue(drops.stream().filter(s -> s.is(expected.getFirst().getItem())).count() == inv.size(),
                "Missing surplus patterns after reduction " + drops.size());
        var restored = new ProviderEntity(source.getBlockPos(), source.getBlockState());
        restored.loadWithComponents(small.saveWithoutMetadata(registry), registry);
        h.assertTrue(restored.getPriority() == 37 && result.equals(restored.getLogic().getReturnInv().getStack(8)),
                "Native settings or return lost");
        for (int i = 0; i < inv.size(); i++)
            h.assertTrue(ItemStack.matches(expected.get(i), restored.getTerminalPatternInventory().getStackInSlot(i)),
                    "Wrong restored pattern at " + i);
        h.succeed();
    }
}
