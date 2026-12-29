package dev.ae2compression;

import java.util.List;
import java.util.concurrent.Future;

import appeng.api.config.Actionable;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.block.crafting.PatternProviderBlock;
import appeng.block.crafting.PushDirection;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ae2compression")
@PrefixGameTestTemplate(false)
public class NetworkTests {
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void requestLogicProcessors(GameTestHelper h) {
        request(h, List.of(AEItems.LOGIC_PROCESSOR_PRINT.genericStack(64),
                new GenericStack(AEItemKey.of(Items.REDSTONE), 64), AEItems.SILICON_PRINT.genericStack(64)),
                AEItems.LOGIC_PROCESSOR.genericStack(64), false);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void requestPrintedCircuits(GameTestHelper h) {
        request(h, List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT), 64)),
                AEItems.LOGIC_PROCESSOR_PRINT.genericStack(64), true);
    }

    private static void request(GameTestHelper h, List<GenericStack> inputs, GenericStack output, boolean printing) {
        var pos = new BlockPos(3, 2, 3);
        // A directional provider does not carry grid power on its output face.
        // The creative cell connects the machine to the same grid from behind.
        h.setBlock(pos.west(), AEBlocks.DRIVE.block());
        h.setBlock(pos, AEBlocks.PATTERN_PROVIDER.block().defaultBlockState()
                .setValue(PatternProviderBlock.PUSH_DIRECTION, PushDirection.EAST));
        var tier = printing ? Tier.NETHERITE : Tier.enabled().getLast();
        h.setBlock(pos.east(), tier.block());
        h.setBlock(pos.south(), AEBlocks.CRAFTING_STORAGE_4K.block());
        h.setBlock(pos.east().south(), AEBlocks.CREATIVE_ENERGY_CELL.block());

        DriveBlockEntity drive = h.getBlockEntity(pos.west());
        PatternProviderBlockEntity provider = h.getBlockEntity(pos);
        CombinedInscriberEntity machine = h.getBlockEntity(pos.east());
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        var pattern = PatternDetailsHelper.encodeProcessingPattern(inputs, List.of(output));
        provider.getLogic().getPatternInv().setItemDirect(0, pattern);
        machine.setAutoExport(true);
        for (int i = 4; i < 4 + tier.cardSlots(); i++) machine.setItem(i, AEItems.SPEED_CARD.stack());
        if (printing) machine.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());

        var node = provider.getMainNode();
        var source = IActionSource.empty();
        // AE2 schedules crafting calculations across ticks. Never block the server thread.
        class Job {
            Future<ICraftingPlan> calculation;
            boolean sawFullBatch;
        }
        var job = new Job();
        // The seven-card machine can jump straight into its press in one tick.
        h.onEachTick(() -> job.sawFullBatch |= machine.batch() == 64
                && (machine.progress() > 0 || machine.pressStep() > 0));
        h.startSequence().thenWaitUntil(() -> {
            h.assertTrue(node.isActive() && drive.getMainNode().isActive(), "ME grid failed to boot");
            var crafting = node.getGrid().getCraftingService();
            h.assertTrue(!crafting.getCpus().isEmpty(), "ME crafting CPU offline");
            h.assertTrue(crafting.isCraftable(output.what()), "Processing pattern unavailable");
        }).thenExecute(() -> {
            var storage = node.getGrid().getStorageService();
            for (var input : inputs) {
                var accepted = storage.getInventory().insert(input.what(), input.amount(), Actionable.MODULATE, source);
                h.assertTrue(accepted == input.amount(), "ME drive rejected " + input);
            }
            storage.invalidateCache();
        }).thenWaitUntil(() -> {
            var cached = node.getGrid().getStorageService().getCachedInventory();
            for (var input : inputs)
                h.assertTrue(cached.get(input.what()) == input.amount(), "ME storage cache waiting on " + input);
        }).thenExecuteAfter(2, () -> {
            job.calculation = node.getGrid().getCraftingService().beginCraftingCalculation(
                    h.getLevel(), new ICraftingSimulationRequester() {
                        @Override public IActionSource getActionSource() { return source; }
                        @Override public IGridNode getGridNode() { return node.getNode(); }
                    }, output.what(), output.amount(), CalculationStrategy.REPORT_MISSING_ITEMS);
        }).thenWaitUntil(() -> h.assertTrue(job.calculation.isDone(), "ME job calculation pending"))
                .thenExecute(() -> {
                    var plan = job.calculation.resultNow();
                    h.assertTrue(!plan.simulation() && plan.finalOutput().equals(output), "Incomplete plan for " + output + " simulation=" + plan.simulation() + " result=" + plan.finalOutput() + " missing=" + plan.missingItems().getFirstEntry() + " patterns=" + plan.patternTimes() + " used=" + plan.usedItems().getFirstEntry());
                    var submission = node.getGrid().getCraftingService().submitJob(plan, null, null, false, source);
                    h.assertTrue(submission.successful(), "ME job rejected " + submission.errorCode());
                }).thenWaitUntil(() -> {
                    h.assertTrue(job.sawFullBatch,
                            "No full powered batch on " + tier + " for " + output + " in " + machine.getItem(0)
                                    + ", " + machine.getItem(1) + ", " + machine.getItem(2));
                }).thenWaitUntil(() -> {
                    var grid = node.getGrid();
                    var stacks = grid.getStorageService().getInventory().getAvailableStacks();
                    h.assertTrue(stacks.get(output.what()) == output.amount(),
                            "ME storage has " + stacks.get(output.what()) + " of " + output
                                    + ", machine holds " + machine.getItem(3));
                    h.assertTrue(grid.getCraftingService().getCpus().stream().noneMatch(ICraftingCPU::isBusy),
                            "Crafting CPU did not finish");
                }).thenExecute(() -> {
                    var stored = drive.getCellInventory(0).getAvailableStacks();
                    h.assertTrue(stored.get(output.what()) == output.amount(), "Result missing from physical cell");
                    for (var input : inputs) h.assertTrue(stored.get(input.what()) == 0, "Unused input " + input);
                    if (printing) {
                        h.assertTrue(AEItems.LOGIC_PROCESSOR_PRESS.is(machine.getItem(0))
                                && machine.getItem(0).getCount() == 1, "Reusable press changed");
                    }
                    for (int i = printing ? 1 : 0; i < 4; i++) {
                        h.assertTrue(machine.getItem(i).isEmpty(), "Unexpected remainder in machine slot " + i);
                    }
                }).thenSucceed();
    }
}



