package dev.ae2compression;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.energy.IPassiveEnergyGenerator;
import appeng.block.networking.EnergyCellBlockItem;
import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.blockentity.networking.CrystalResonanceGeneratorBlockEntity;
import appeng.blockentity.networking.EnergyCellBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.util.SettingsFrom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public final class PowerTests {
    private static final BlockPos P = new BlockPos(4, 2, 4);
    private static final Tier TOP = Tier.enabled().getLast();

    @GameTest(template = "empty")
    public static void tieredCraftingCPU(GameTestHelper h) {
        for (var tier : Tier.enabled()) {
            var unit = tier.processor().type;
            h.assertTrue(unit.getStorageBytes() == 0 && unit.getItemFromType() == tier.processor().asItem()
                    && unit.getAcceleratorThreads() == new int[]{2,3,4,5,6,8,10,12,16}[tier.ordinal()],
                    "Wrong processor " + tier);
        }
        h.setBlock(P.west(), AEBlocks.CRAFTING_STORAGE_1K.block());
        h.setBlock(P, TOP.processor());
        h.setBlock(P.east(), Tier.COPPER.processor());
        h.setBlock(P.east(2), AEBlocks.CRAFTING_ACCELERATOR.block());
        h.setBlock(P.south(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        CraftingBlockEntity processor = h.getBlockEntity(P);
        h.succeedWhen(() -> {
            var cpu = processor.getCluster();
            h.assertTrue(cpu != null && cpu.isActive() && processor.isFormed(), "CPU not active");
            h.assertTrue(cpu.getAvailableStorage() == 1024 && cpu.getCoProcessors() == (TOP == Tier.NETHERITE ? 11 : 19),
                    "Expected one mixed CPU, got " + cpu.getCoProcessors() + " co-processors, " + cpu.getAvailableStorage() + " bytes");
            h.assertTrue(processor.getMainNode().getGrid().getCraftingService().getCpus().size() == 1, "Split CPU");
        });
    }

    @GameTest(template = "empty")
    public static void denseCellChargeAndDismantle(GameTestHelper h) {
        for (var tier : Tier.enabled()) {
            h.setBlock(P, tier.cell());
            EnergyCellBlockEntity be = h.getBlockEntity(P);
            var stack = new ItemStack(tier.cell());
            var item = (EnergyCellBlockItem) stack.getItem();
            int capacity = 3_200_000 << tier.ordinal();
            h.assertTrue(be.getAEMaxPower() == capacity && item.getAEMaxPower(stack) == capacity
                    && item.getChargeRate(stack) == (3200 << tier.ordinal()), "Cell rating " + tier);
            h.assertTrue(be.injectAEPower(capacity + 20, Actionable.SIMULATE) == 20
                    && be.getAECurrentPower() == 0, "Cell simulation " + tier);
            be.injectAEPower(capacity / 2, Actionable.MODULATE);
            h.assertTrue(be.getBlockState().getAnalogOutputSignal(h.getLevel(), be.getBlockPos()) == 8,
                    "Half-full comparator " + tier);
            var drops = Block.getDrops(be.getBlockState(), h.getLevel(), be.getBlockPos(), be);
            h.assertTrue(drops.size() == 1 && item.getAECurrentPower(drops.getFirst()) == capacity / 2, "Lost charge " + tier);
            h.setBlock(P, Blocks.AIR);
            h.setBlock(P, tier.cell());
            EnergyCellBlockEntity restored = h.getBlockEntity(P);
            restored.importSettings(SettingsFrom.DISMANTLE_ITEM, drops.getFirst().getComponents(), null);
            h.assertTrue(restored.extractAEPower(capacity, Actionable.MODULATE, PowerMultiplier.ONE) == capacity / 2,
                    "Cell restore " + tier);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void resonanceArbitration(GameTestHelper h) {
        h.setBlock(P, TOP.cell());
        h.setBlock(P.above(), Tier.COPPER.resonance().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        h.setBlock(P.east(), TOP.resonance().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        h.setBlock(P.west(), AEBlocks.CRYSTAL_RESONANCE_GENERATOR.block().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));
        EnergyCellBlockEntity cell = h.getBlockEntity(P);
        CrystalResonanceGeneratorBlockEntity small = h.getBlockEntity(P.above());
        CrystalResonanceGeneratorBlockEntity big = h.getBlockEntity(P.east());
        CrystalResonanceGeneratorBlockEntity original = h.getBlockEntity(P.west());
        double[] start = {0};
        double rate = 40 << TOP.ordinal();
        h.startSequence().thenWaitUntil(() -> {
            h.assertTrue(cell.getAECurrentPower() > 0 && small.isSuppressed() && original.isSuppressed()
                    && !big.isSuppressed(), "Strongest generator was not selected");
            h.assertTrue(big.getMainNode().getNode().getService(IPassiveEnergyGenerator.class).getRate() == rate,
                    "Wrong passive output");
        }).thenExecute(() -> start[0] = cell.getAECurrentPower()).thenExecuteAfter(5, () -> {
            h.assertTrue(cell.getAECurrentPower() - start[0] == rate * 5, "Passive power stacked or lost");
            h.setBlock(P.east(), Blocks.AIR);
        }).thenWaitUntil(() -> h.assertTrue(!small.isSuppressed() && original.isSuppressed(), "No failover"))
          .thenExecute(() -> start[0] = cell.getAECurrentPower()).thenExecuteAfter(5, () -> {
              h.assertTrue(cell.getAECurrentPower() - start[0] == 200, "Copper did not take over");
          }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void chamberTiersAndCards(GameTestHelper h) {
        var player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var pos = h.absolutePos(P);
        var hit = new net.minecraft.world.phys.BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
        player.setPos(pos.getCenter());
        player.setShiftKeyDown(true);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        for (var tier : Tier.enabled()) {
            h.setBlock(P, tier.chamber());
            ChamberEntity be = h.getBlockEntity(P);
            double perCoal = new int[]{8800,9600,10400,11200,12000,12800,14400,16000,20000}[tier.ordinal()];
            int max = 80 << tier.ordinal();
            h.assertTrue(be.getMaxEnergyRate() == max && Math.abs(be.getEnergyPerFuelTick() * 1600 - perCoal) < .001,
                    "Base chamber " + tier);
            for (var card : new ItemStack[]{AEItems.SPEED_CARD.stack(), AEItems.ENERGY_CARD.stack()}) {
                player.setItemInHand(hand, card);
                var use = new net.minecraft.world.item.context.UseOnContext(player, hand, hit);
                h.assertTrue(card.getItem().onItemUseFirst(card, use).consumesAction() && player.getMainHandItem().isEmpty(),
                        "Chamber card insertion " + tier);
            }
            h.assertTrue(be.getUpgrades().size() == 3 && be.getMaxEnergyRate() == max * 1.5
                    && Math.abs(be.getEnergyPerFuelTick() * 1600 - perCoal * 1.5) < .001, "Chamber cards " + tier);
            var fuel = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(P), Direction.UP);
            h.assertTrue(fuel != null && !fuel.insertItem(0, new ItemStack(Items.DIRT), false).isEmpty()
                    && fuel.insertItem(0, new ItemStack(Items.COAL), false).isEmpty()
                    && fuel.extractItem(0, 1, false).isEmpty(), "Fuel automation " + tier);
            be.clearContent();
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void chamberThroughput(GameTestHelper h) {
        h.setBlock(P, TOP.chamber());
        h.setBlock(P.west(), TOP.cell());
        ChamberEntity chamber = h.getBlockEntity(P);
        EnergyCellBlockEntity cell = h.getBlockEntity(P.west());
        chamber.getInternalInventory().setItemDirect(0, new ItemStack(Items.COAL_BLOCK, 64));
        double[] start = {0};
        h.startSequence().thenWaitUntil(() -> h.assertTrue(cell.getAECurrentPower() > 0, "Fuel did not start"))
                .thenExecuteAfter(110, () -> start[0] = cell.getAECurrentPower())
                .thenExecuteAfter(5, () -> {
                    double change = cell.getAECurrentPower() - start[0];
                    h.assertTrue(Math.abs(change - 5 * chamber.getMaxEnergyRate()) < .001, "Sustained rate " + change);
                    var fuel = chamber.getInternalInventory();
                    fuel.setItemDirect(0, new ItemStack(Items.STICK, 64));
                    var lookup = h.getLevel().registryAccess();
                    var restored = new ChamberEntity(chamber.getBlockPos(), chamber.getBlockState());
                    restored.loadWithComponents(chamber.saveWithoutMetadata(lookup), lookup);
                    h.assertTrue(restored.getRemainingFuelTicks() == chamber.getRemainingFuelTicks(), "Lost burn state");
                    start[0] = cell.getAECurrentPower() + (chamber.getRemainingFuelTicks() + 6400) * chamber.getEnergyPerFuelTick();
                }).thenExecuteAfter(1, () -> {
                    double remaining = chamber.getRemainingFuelTicks() + chamber.getInternalInventory().getStackInSlot(0).getCount() * 100;
                    double before = start[0] - cell.getAECurrentPower();
                    h.assertTrue(Math.abs(remaining * chamber.getEnergyPerFuelTick() - before) < .001, "Fuel and charge diverged");
                }).thenWaitUntil(() -> {
                    h.assertTrue(chamber.getInternalInventory().getStackInSlot(0).isEmpty() && chamber.getRemainingFuelTicks() == 0,
                            "Fuel never finished");
                    h.assertTrue(Math.abs(cell.getAECurrentPower() - start[0]) < .001, "Short fuels lost energy");
                }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void chamberBackpressure(GameTestHelper h) {
        h.setBlock(P, Tier.COPPER.chamber());
        h.setBlock(P.west(), Tier.COPPER.cell());
        ChamberEntity chamber = h.getBlockEntity(P);
        EnergyCellBlockEntity cell = h.getBlockEntity(P.west());
        var node = chamber.getMainNode();
        var fuel = chamber.getInternalInventory();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(node.getNode() != null
                && node.getGrid() == cell.getMainNode().getGrid(), "Chamber not connected"))
            .thenExecute(() -> {
                node.getGrid().getEnergyService().injectPower(10_000_000, Actionable.MODULATE);
                fuel.setItemDirect(0, new ItemStack(Items.LAVA_BUCKET));
            }).thenExecuteAfter(5, () -> {
                h.assertTrue(fuel.getStackInSlot(0).is(Items.LAVA_BUCKET), "Fuel wasted on full grid");
                cell.extractAEPower(10, Actionable.MODULATE, PowerMultiplier.ONE);
            }).thenExecuteAfter(8, () -> {
                h.assertTrue(fuel.getStackInSlot(0).is(Items.BUCKET) && cell.getAECurrentPower() == cell.getAEMaxPower(),
                        "Bucket or power lost");
                h.assertTrue(Math.abs((20000 - chamber.getRemainingFuelTicks()) * 5.5 - 10) < .001, "Burned excess fuel");
            }).thenSucceed();
    }
}
