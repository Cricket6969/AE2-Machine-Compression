package dev.ae2compression;

import java.util.Arrays;
import java.util.List;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.StorageCells;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.IOPortMenu;
import appeng.menu.implementations.MolecularAssemblerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public class AssemblerPortTests {
    private static final BlockPos POS = new BlockPos(4, 2, 4);

    @GameTest(template = "empty")
    public static void tieredUpgradeInventories(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var lookup = h.getLevel().registryAccess();
        for (Tier tier : Tier.enabled()) {
            h.setBlock(POS, tier.assembler());
            h.setBlock(POS.east(), tier.port());
            AssemblerEntity assembler = h.getBlockEntity(POS);
            PortEntity port = h.getBlockEntity(POS.east());
            var assemblerMenu = new MolecularAssemblerMenu(1, player.getInventory(), assembler);
            var portMenu = new IOPortMenu(2, player.getInventory(), port);
            int size = 6 + tier.ordinal();
            h.assertTrue(assemblerMenu.getSlots(SlotSemantics.UPGRADE).size() == size
                    && portMenu.getSlots(SlotSemantics.UPGRADE).size() == size, "Native upgrade panels " + tier);
            h.assertTrue(!assembler.getUpgrades().addItems(AEItems.REDSTONE_CARD.stack()).isEmpty()
                    && port.getUpgrades().addItems(AEItems.REDSTONE_CARD.stack()).isEmpty()
                    && !port.getUpgrades().addItems(AEItems.REDSTONE_CARD.stack()).isEmpty(), "Redstone support");
            for (var cards : List.of(assembler.getUpgrades(), port.getUpgrades())) {
                int remaining = cards.addItems(AEItems.SPEED_CARD.stack(size + 1)).getCount();
                h.assertTrue(remaining == (cards == assembler.getUpgrades() ? 1 : 2), "Wrong card count " + tier);
            }
            var smaller = new AssemblerEntity(assembler.getBlockPos(), Tier.COPPER.assembler().defaultBlockState());
            smaller.loadWithComponents(assembler.saveWithoutMetadata(lookup), lookup);
            var restored = new AssemblerEntity(assembler.getBlockPos(), assembler.getBlockState());
            restored.loadWithComponents(smaller.saveWithoutMetadata(lookup), lookup);
            h.assertTrue(restored.getUpgrades().getInstalledUpgrades(AEItems.SPEED_CARD) == size,
                    "Lost cards after resizing " + tier);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void assemblerCraftsWithExtraCards(GameTestHelper h) {
        var tier = Tier.enabled().getLast();
        h.setBlock(POS, tier.assembler());
        h.setBlock(POS.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        AssemblerEntity machine = h.getBlockEntity(POS);
        var node = machine.getMainNode();
        var level = h.getLevel();
        var log = new ItemStack(Items.OAK_LOG);
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,
                CraftingInput.of(1, 1, List.of(log)), level).orElseThrow();
        var input = new ItemStack[9];
        Arrays.fill(input, ItemStack.EMPTY);
        input[0] = log;
        var pattern = PatternDetailsHelper.encodeCraftingPattern(recipe, input,
                new ItemStack(Items.OAK_PLANKS, 4), false, false);
        var plan = PatternDetailsHelper.decodePattern(pattern, level);
        var table = new KeyCounter[]{new KeyCounter()};
        table[0].add(AEItemKey.of(Items.OAK_LOG), 1);
        machine.getUpgrades().addItems(AEItems.SPEED_CARD.stack(Machine.ASSEMBLER.cards(tier)));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(node.isActive(), "Assembler offline"))
                .thenExecute(() -> {
                    var host = level.getCapability(AECapabilities.CRAFTING_MACHINE, machine.getBlockPos(), Direction.EAST);
                    h.assertTrue(host == machine && host.pushPattern(plan, table, Direction.EAST), "Pattern push failed");
                    machine.tickingRequest(node.getNode(), 1);
                    int rate = (50 + 2 * (1 + tier.ordinal())) * (105 + 5 * tier.ordinal()) / 100;
                    h.assertTrue(machine.getCraftingProgress() == rate, "Wrong assembler progress " + machine.getCraftingProgress());
                    machine.tickingRequest(node.getNode(), 1);
                    var output = machine.getInternalInventory().getStackInSlot(9);
                    h.assertTrue(output.is(Items.OAK_PLANKS) && output.getCount() == 4, "Missing crafted planks");
                }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void portTransfersCellsWithExtraCards(GameTestHelper h) {
        h.setBlock(POS, Tier.COPPER.port());
        h.setBlock(POS.west(), AEBlocks.DRIVE.block());
        h.setBlock(POS.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        PortEntity port = h.getBlockEntity(POS);
        DriveBlockEntity drive = h.getBlockEntity(POS.west());
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_64K.stack());
        var node = port.getMainNode();
        var key = AEItemKey.of(Items.DIAMOND);
        var source = AEItems.ITEM_CELL_64K.stack();
        var contents = StorageCells.getCellInventory(source, null);
        long total = 16000;
        h.assertTrue(contents.insert(key, total, Actionable.MODULATE, IActionSource.empty()) == total, "Source rejected items");
        contents.persist();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(node.isActive() && drive.getMainNode().isActive(), "Port offline"))
                .thenExecute(() -> {
                    port.getInternalInventory().setItemDirect(0, source);
                    port.tickingRequest(node.getNode(), 1);
                    var destination = drive.getCellInventory(0);
                    h.assertTrue(destination.getAvailableStacks().get(key) == 512, "Base transfer budget");
                    port.getUpgrades().addItems(AEItems.SPEED_CARD.stack(4));
                    port.tickingRequest(node.getNode(), 1);
                    h.assertTrue(destination.getAvailableStacks().get(key) == 512 + 6144, "Four-card budget");
                }).thenWaitUntil(() -> {
                    h.assertTrue(!port.getInternalInventory().getStackInSlot(6).isEmpty(), "No output cell");
                    h.assertTrue(drive.getCellInventory(0).getAvailableStacks().get(key) == total, "Transfer lost items");
                }).thenSucceed();
    }
}
