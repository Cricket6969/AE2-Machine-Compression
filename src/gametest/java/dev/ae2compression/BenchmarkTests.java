package dev.ae2compression;

import java.util.ArrayList;
import java.util.Locale;

import appeng.api.config.PowerUnit;
import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ae2compression")
@PrefixGameTestTemplate(false)
public class BenchmarkTests {
    // The test structure has room for 8 x 8 x 8 blocks. Use normal block ticks,
    // a fixed energy budget and five fully synchronized waves of output.
    @GameTest(template = "empty", batch = "load", timeoutTicks = 180)
    public static void loadedInscribers(GameTestHelper h) {
        int count = Boolean.getBoolean("ae2compression.stress") ? 500 : 8;
        var machines = new ArrayList<CombinedInscriberEntity>();
        var cycles = new int[count];
        for (int i = 0; i < count; i++) {
            var pos = new BlockPos(i % 8, 1 + i / 64, i / 8 % 8);
            h.setBlock(pos, Tier.NETHERITE.block());
            CombinedInscriberEntity be = h.getBlockEntity(pos);
            for (int card = 4; card < 8; card++) be.setItem(card, AEItems.SPEED_CARD.stack());
            be.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
            be.setItem(1, new ItemStack(Items.GOLD_INGOT, 64));
            be.energy.receiveEnergy((int) PowerUnit.AE.convertTo(PowerUnit.FE, CYCLES * 64 * 2500), false);
            machines.add(be);
        }
        h.onEachTick(() -> {
            int complete = 0;
            for (int i = 0; i < count; i++) {
                var be = machines.get(i);
                if (!be.stack(3).isEmpty()) {
                    h.assertTrue(ItemStack.matches(be.removeItem(3, 64), AEItems.LOGIC_PROCESSOR_PRINT.stack(64))
                            && be.stack(1).isEmpty() && AEItems.LOGIC_PROCESSOR_PRESS.is(be.stack(0))
                            && be.energy.storedAE() == (CYCLES - cycles[i] - 1) * 64 * 2500,
                            "Incorrect batch or energy in machine " + i);
                    if (++cycles[i] < CYCLES) be.setItem(1, new ItemStack(Items.GOLD_INGOT, 64));
                }
                if (cycles[i] == CYCLES && be.batch() == 0) complete++;
            }
            if (complete == count) {
                LogUtils.getLogger().info("Verification: {} machines produced {} prints by tick {}",
                        count, count * CYCLES * 64, h.getTick());
                h.succeed();
            }
        });
    }

    private static final int CYCLES = 5;
    private static final int[] STEP = {2, 3, 5, 10, 50};

    @GameTest(template = "empty", timeoutTicks = 900)
    public static void sustainedPrinting(GameTestHelper h) {
        var pairs = new ArrayList<Pair>();
        for (int cards = 0; cards <= 4; cards++) pairs.add(new Pair(h, cards));
        h.onEachTick(() -> {
            boolean finished = true;
            for (var pair : pairs) {
                if (!pair.finished) pair.sample(h);
                finished &= pair.finished;
            }
            if (finished) h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sustainedMetalPrinting(GameTestHelper h) {
        if (!Tier.enabled().contains(Tier.ALLTHEMODIUM)) {
            h.assertTrue(Tier.enabled().getLast() == Tier.NETHERITE, "Wrong highest tier without Allthemodium");
            h.succeed();
            return;
        }
        // The nine valid combinations of the three metals and four to seven cards.
        // Supply exactly six batches' worth of energy, with no external power source.
        var machines = new ArrayList<CombinedInscriberEntity>();
        for (var tier : Tier.enabled()) {
            if (tier.cardSlots() <= 4) continue;
            for (int cards = 4; cards <= tier.cardSlots(); cards++) {
                var pos = new BlockPos(1 + 3 * (machines.size() % 3), 2, 1 + 3 * (machines.size() / 3));
                h.setBlock(pos, tier.block());
                CombinedInscriberEntity machine = h.getBlockEntity(pos);
                machines.add(machine);
                for (int slot = 4; slot < 4 + cards; slot++) machine.setItem(slot, AEItems.SPEED_CARD.stack());
                machine.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
                machine.setItem(1, new ItemStack(Items.GOLD_INGOT, 64));
                double initial = (CYCLES + 1) * 64 * 2500;
                machine.energy.receiveEnergy((int) PowerUnit.AE.convertTo(PowerUnit.FE, initial), false);
                h.assertTrue(machine.energy.storedAE() == initial, "Insufficient buffer for " + tier);
                observeMetal(h, machine, cards);
            }
        }
        h.assertTrue(machines.size() == 9, "Missing metal/card combination");
        h.succeedWhen(() -> {
            for (var machine : machines)
                h.assertTrue(machine.stack(1).isEmpty() && machine.stack(3).isEmpty() && machine.batch() == 0,
                        "Unfinished cycles for " + machine.tier());
        });
    }

    private static void observeMetal(GameTestHelper h, CombinedInscriberEntity machine, int cards) {
        int period = switch (cards) {
            case 4 -> 21;
            case 5 -> 11;
            case 6 -> 6;
            case 7 -> 3;
            default -> throw new IllegalArgumentException();
        };
        var run = new Run();
        var label = machine.tier() + " with " + cards + " cards";
        h.onEachTick(() -> {
            if (run.done() || machine.pressStep() != 0 || machine.stack(3).isEmpty()) return;
            h.assertTrue(ItemStack.matches(machine.removeItem(3, 64), AEItems.LOGIC_PROCESSOR_PRINT.stack(64))
                    && machine.stack(1).isEmpty() && AEItems.LOGIC_PROCESSOR_PRESS.is(machine.stack(0)), label);
            run.complete(h.getTick());
            h.assertTrue(run.ticks == period * (run.cycles - 1), "Wrong interval for " + label + ": " + run.ticks);
            double remaining = machine.energy.storedAE();
            h.assertTrue(remaining == 64 * 2500 * (CYCLES + 1 - run.cycles), "Wrong energy for " + label + ": " + remaining);
            if (run.cycles == 1) run.ae = remaining;
            if (!run.done()) {
                machine.setItem(1, new ItemStack(Items.GOLD_INGOT, 64));
            } else {
                LogUtils.getLogger().info(String.format(Locale.ROOT,
                        "Metal benchmark %s crafts=%d ticks=%d craftsPerSecondAt20TPS=%.3f AEPerCraft=%.3f",
                        label, 64 * CYCLES, run.ticks, 20.0 * 64 * CYCLES / run.ticks, (run.ae - remaining) / (64 * CYCLES)));
            }
        });
    }

    // Sample after the press has fully returned. The first cycle warms up the
    // grid scheduler, so its initial delay is excluded from all five intervals.
    private static final class Run {
        int step;
        int cycles;
        long start;
        long ticks;
        double ae;

        void observe(int progress, double consumed) {
            if (step == 0 && progress > 0) step = progress;
            if (cycles > 0) ae += consumed;
        }

        void complete(long tick) {
            if (cycles++ == 0) start = tick;
            ticks = tick - start;
        }

        boolean done() {
            return cycles == CYCLES + 1;
        }
    }

    private static final class Pair {
        final int cards;
        final InscriberBlockEntity stock;
        final CombinedInscriberEntity compressed;
        final Run one = new Run();
        final Run bank = new Run();
        boolean finished;

        Pair(GameTestHelper h, int cards) {
            this.cards = cards;
            // Separate by air on all sides. Only measured internal energy is available.
            var pos = new BlockPos(1 + 3 * (cards % 3), 2, 1 + 4 * (cards / 3));
            h.setBlock(pos, AEBlocks.INSCRIBER.block());
            h.setBlock(pos.south(2), Tier.NETHERITE.block());
            stock = h.getBlockEntity(pos);
            compressed = h.getBlockEntity(pos.south(2));
            stock.setInternalCurrentPower(stock.getInternalMaxPower());
            compressed.energy.receiveEnergy(Integer.MAX_VALUE, false);
            for (int i = 0; i < cards; i++) {
                stock.getUpgrades().setItemDirect(i, AEItems.SPEED_CARD.stack());
                compressed.setItem(4 + i, AEItems.SPEED_CARD.stack());
            }
            h.assertTrue(stock.getUpgrades().getInstalledUpgrades(AEItems.SPEED_CARD) == cards,
                    "Stock Inscriber rejected card count " + cards);
            // Native combined inventory order is top, bottom, middle, result.
            stock.getInternalInventory().setItemDirect(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
            stock.getInternalInventory().setItemDirect(2, new ItemStack(Items.GOLD_INGOT, CYCLES + 1));
            compressed.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
            compressed.setItem(1, new ItemStack(Items.GOLD_INGOT, 64));
        }

        void sample(GameTestHelper h) {
            if (!one.done()) {
                one.observe(stock.getProcessingTime(), stock.getInternalMaxPower() - stock.getInternalCurrentPower());
                stock.setInternalCurrentPower(stock.getInternalMaxPower());
                var result = stock.getInternalInventory().getStackInSlot(3);
                if (!stock.isSmash() && result.getCount() > one.cycles) {
                    h.assertTrue(AEItems.LOGIC_PROCESSOR_PRINT.is(result) && result.getCount() == one.cycles + 1,
                            "Unexpected stock output " + result);
                    one.complete(h.getTick());
                }
            }
            if (!bank.done()) {
                int refill = compressed.energy.receiveEnergy(Integer.MAX_VALUE, false);
                bank.observe(compressed.progress(), PowerUnit.FE.convertTo(PowerUnit.AE, refill));
                if (compressed.pressStep() == 0 && !compressed.getItem(3).isEmpty()) {
                    var result = compressed.removeItem(3, 64);
                    h.assertTrue(AEItems.LOGIC_PROCESSOR_PRINT.is(result) && result.getCount() == 64
                            && compressed.getItem(1).isEmpty(), "Unexpected Netherite batch " + result);
                    bank.complete(h.getTick());
                    if (!bank.done()) compressed.setItem(1, new ItemStack(Items.GOLD_INGOT, 64));
                }
            }
            if (one.done() && bank.done()) {
                report(h);
                finished = true;
            } else if (h.getTick() >= 890) {
                h.fail("Stalled with " + cards + " cards, stock cycles " + one.cycles + ", Netherite " + bank.cycles);
            }
        }

        void report(GameTestHelper h) {
            double stockCost = one.ae / CYCLES;
            double batchCost = bank.ae / (64 * CYCLES);
            var summary = String.format(Locale.ROOT,
                    "AE2 benchmark cards=%d cycles=%d stock/Netherite step=%d/%d ticks=%d/%d "
                            + "ticksPerCycle=%.2f/%.2f craftsPerSecondAt20TPS=%.3f/%.3f AEPerCraft=%.3f/%.3f",
                    cards, CYCLES, one.step, bank.step, one.ticks, bank.ticks,
                    (double) one.ticks / CYCLES, (double) bank.ticks / CYCLES,
                    20.0 * CYCLES / one.ticks, 20.0 * 64 * CYCLES / bank.ticks, stockCost, batchCost);
            LogUtils.getLogger().info(summary);
            h.assertTrue(one.step == STEP[cards] && bank.step == one.step, summary);
            h.assertTrue(one.ticks == bank.ticks && bank.ticks == (200 / one.step + 1 + 16) * CYCLES, summary);
            h.assertTrue(stockCost > 0 && Math.abs(stockCost - batchCost) < 0.001, summary);
        }
    }
}
