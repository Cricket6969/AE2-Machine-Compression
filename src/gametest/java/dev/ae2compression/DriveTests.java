package dev.ae2compression;

import java.util.ArrayList;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public class DriveTests {
    @GameTest(template = "empty")
    public static void drivePages(GameTestHelper h) {
        var pos = new BlockPos(4, 2, 4);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var other = h.makeMockPlayer(GameType.SURVIVAL);
        for (var tier : Tier.enabled()) {
            h.setBlock(pos, tier.drive());
            DriveEntity drive = h.getBlockEntity(pos);
            int size = 20 + 10 * tier.ordinal();
            var inv = drive.getInternalInventory();
            h.assertTrue(drive.getCellCount() == size && inv.size() == size, "Capacity " + tier);
            h.assertFalse(inv.isItemValid(0, new ItemStack(Items.DIRT)), "Invalid cell accepted");
            h.assertTrue(inv.getSlotLimit(size - 1) == 1, "Invalid cell stack limit");
            var menu = new DriveMenu(DriveRegistry.MENU.get(), 1, player.getInventory(), drive);
            var second = new DriveMenu(DriveRegistry.MENU.get(), 2, other.getInventory(), drive);
            h.assertTrue(menu.pages() == Math.ceilDiv(size, 50), "Page count " + tier);
            menu.selectPage(menu.pages());
            menu.selectPage(-1);
            h.assertTrue(menu.page() == 0, "Invalid page accepted");
            menu.selectPage(menu.pages() - 1);
            h.assertTrue(second.page() == 0 && second.cellSlots().getFirst().isActive(), "Shared drive page");
            int first = menu.page() * 50;
            var input = menu.slots.stream().filter(s -> s.container == player.getInventory()).findFirst().orElseThrow();
            var cell = AEItems.ITEM_CELL_1K.stack();
            input.set(cell.copy());
            menu.quickMoveStack(player, input.index);
            h.assertTrue(input.getItem().isEmpty() && ItemStack.matches(cell, inv.getStackInSlot(first)),
                    "Cell inserted on wrong page " + tier);
            if (first > 0) second.quickMoveStack(other, second.cellSlots().get(first).index);
            h.assertTrue(!inv.getStackInSlot(first).isEmpty(), "Hidden cell was removed");
            menu.quickMoveStack(player, menu.cellSlots().get(first).index);
            h.assertTrue(inv.getStackInSlot(first).isEmpty(), "Cell extraction failed");
            player.getInventory().clearContent();
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void driveStorage(GameTestHelper h) {
        var pos = new BlockPos(4, 2, 4);
        var tier = Tier.enabled().getLast();
        var key = AEItemKey.of(Items.DIAMOND);
        var registry = h.getLevel().registryAccess();
        h.setBlock(pos, tier.drive());
        h.setBlock(pos.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        DriveEntity drive = h.getBlockEntity(pos);
        int last = drive.getCellCount() - 1;
        drive.getInternalInventory().setItemDirect(last, AEItems.ITEM_CELL_1K.stack());
        h.startSequence().thenWaitUntil(() -> {
            h.assertTrue(drive.getMainNode().isActive(), "Drive inactive");
        }).thenExecute(() -> {
            var storage = drive.getMainNode().getGrid().getStorageService().getInventory();
            h.assertTrue(storage.insert(key, 123, Actionable.MODULATE, IActionSource.empty()) == 123,
                    "Network could not use final bay");
            h.assertTrue(drive.getCellInventory(last).extract(key, 123, Actionable.SIMULATE, IActionSource.empty()) == 123,
                    "Cell did not receive items");
            drive.setPriority(37);
            for (int i = 0; i < last; i++) drive.getInternalInventory().setItemDirect(i, AEItems.ITEM_CELL_1K.stack());
            var target = new DriveEntity(drive.getBlockPos(), Tier.COPPER.drive().defaultBlockState());
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registry);
            try {
                drive.writeToStream(buffer);
                target.readFromStream(buffer);
                h.assertTrue(!buffer.isReadable() && target.getCellCount() == last + 1
                        && target.getCellItem(last) == drive.getCellItem(last)
                        && target.getCellStatus(last) == drive.getCellStatus(last), "Drive packet mismatch");
            } finally {
                buffer.release();
            }
            var smaller = new DriveEntity(drive.getBlockPos(), Tier.COPPER.drive().defaultBlockState());
            smaller.loadWithComponents(drive.saveWithoutMetadata(registry), registry);
            var drops = new ArrayList<ItemStack>();
            smaller.addAdditionalDrops(h.getLevel(), drive.getBlockPos(), drops);
            h.assertTrue(drops.size() == last + 1, "Lost surplus cells when breaking a reduced drive");
            var restored = new DriveEntity(drive.getBlockPos(), drive.getBlockState());
            restored.loadWithComponents(smaller.saveWithoutMetadata(registry), registry);
            h.assertTrue(restored.getPriority() == 37 && ItemStack.matches(drive.getInternalInventory().getStackInSlot(last),
                    restored.getInternalInventory().getStackInSlot(last)), "Lost priority or final cell during reload");
        }).thenSucceed();
    }
}
