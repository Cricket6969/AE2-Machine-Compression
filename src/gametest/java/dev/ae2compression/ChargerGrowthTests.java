package dev.ae2compression;

import appeng.api.config.Actionable;
import appeng.api.config.PowerUnit;
import appeng.api.implementations.items.IAEItemPowerStorage;
import appeng.api.networking.ticking.IGridTickable;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public final class ChargerGrowthTests {
    private static final BlockPos P = new BlockPos(4, 2, 4);

    @GameTest(template = "empty")
    public static void chargeEveryTier(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var pos = h.absolutePos(P);
        var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
        for (var tier : Tier.enabled()) {
            h.setBlock(P, tier.charger());
            ChargerEntity be = h.getBlockEntity(P);
            var items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(P), Direction.UP);
            int batch = Machine.CHARGER.batch(tier);
            var stack = AEItems.CERTUS_QUARTZ_CRYSTAL.stack(64);
            h.assertTrue(items != null && items.getSlotLimit(0) == batch, "Charger capacity " + tier);
            h.assertTrue(!items.insertItem(0, new ItemStack(Items.DIRT), false).isEmpty(), "Accepted dirt");
            h.assertTrue(items.insertItem(0, stack, true).getCount() == 64 - batch && items.getStackInSlot(0).isEmpty(),
                    "Charger simulation modified inventory");
            h.assertTrue(items.insertItem(0, stack, false).getCount() == 64 - batch, "Lost remainder " + tier);
            h.assertTrue(items.extractItem(0, batch, false).isEmpty(), "Extracted uncharged crystals");
            double cost = 1600.0 * batch;
            be.injectExternalPower(PowerUnit.AE, cost - 1, Actionable.MODULATE);
            for (int i = 0; i < 50; i++) be.tickingRequest(null, 10);
            h.assertTrue(be.getInternalCurrentPower() == cost - 1 && items.getStackInSlot(0).is(stack.getItem()),
                    "Processed an underpowered batch " + tier);
            be.injectExternalPower(PowerUnit.AE, 1, Actionable.MODULATE);
            for (int i = 0; i < 256 && be.getInternalCurrentPower() > 0; i++) be.tickingRequest(null, 10);
            var output = items.extractItem(0, 64, false);
            h.assertTrue(output.is(AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED.asItem()) && output.getCount() == batch
                    && be.getInternalCurrentPower() == 0, "Incorrect charged stack or energy use " + tier);
            var held = AEItems.CERTUS_QUARTZ_CRYSTAL.stack(64);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            tier.charger().useItemOn(held, be.getBlockState(), h.getLevel(), pos,
                    player, InteractionHand.MAIN_HAND, hit);
            h.assertTrue(held.getCount() == 64 - batch && items.getStackInSlot(0).getCount() == batch,
                    "Hand insertion lost items " + tier);
            var lookup = h.getLevel().registryAccess();
            var restored = new ChargerEntity(pos, be.getBlockState());
            restored.loadWithComponents(be.saveWithoutMetadata(lookup), lookup);
            h.assertTrue(restored.getInternalInventory().getStackInSlot(0).getCount() == batch, "Reload count " + tier);
            be.clearContent();
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void networkChargeAndPowerTool(GameTestHelper h) {
        var tier = Tier.enabled().getLast();
        h.setBlock(P, tier.charger());
        ChargerEntity be = h.getBlockEntity(P);
        h.setBlock(P.above(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        var inv = be.getInternalInventory();
        inv.insertItem(0, AEItems.CERTUS_QUARTZ_CRYSTAL.stack(3), false);
        h.startSequence().thenWaitUntil(() -> {
            h.assertTrue(inv.getStackInSlot(0).is(AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED.asItem()),
                    "Grid did not charge crystals");
        }).thenExecute(() -> {
            h.assertTrue(inv.extractItem(0, 64, false).getCount() == 3, "Partial batch count");
            h.assertTrue(inv.insertItem(0, AEItems.CHARGED_STAFF.stack(), false).isEmpty(), "Staff rejected");
        }).thenWaitUntil(() -> {
            var tool = inv.getStackInSlot(0);
            h.assertTrue(((IAEItemPowerStorage) tool.getItem()).getAECurrentPower(tool) > 0, "Staff received no power");
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void growthRateAndPower(GameTestHelper h) {
        var cane = P.east();
        h.setBlock(cane.below(), Blocks.SAND);
        h.setBlock(cane.below().east(), Blocks.WATER);
        for (var tier : Tier.enabled()) {
            h.setBlock(P, tier.growth());
            h.setBlock(cane, Blocks.SUGAR_CANE.defaultBlockState());
            GrowthEntity be = h.getBlockEntity(P);
            int speed = new int[]{2,3,4,6,8,12,16,24,32}[tier.ordinal()];
            int interval = appeng.core.AEConfig.instance().getGrowthAcceleratorSpeed();
            int cost = 8 * interval;
            var tick = be.getTickingRequest(null);
            h.assertTrue(tick.minTickRate() == 1 && tick.maxTickRate() == 1
                    && be.getInternalMaxPower() == 1600 * speed, "Growth schedule or buffer " + tier);
            for (int i = 0; i < interval; i++) be.tickingRequest(null, 1);
            h.assertTrue(h.getBlockState(cane).getValue(SugarCaneBlock.AGE) == 0, "Growth without power");
            be.injectExternalPower(PowerUnit.AE, 2.0 * speed * cost, Actionable.MODULATE);
            int total = 0;
            for (int i = 1; i <= 2 * interval; i++) {
                // Reset the probe before it reaches age 15 and grows into a second block.
                h.setBlock(cane, Blocks.SUGAR_CANE.defaultBlockState());
                be.tickingRequest(null, 1);
                int count = h.getBlockState(cane).getValue(SugarCaneBlock.AGE);
                total += count;
                h.assertTrue(count >= speed / interval && count <= Math.ceilDiv(speed, interval)
                        && Math.abs(total * interval - i * speed) < interval, "Uneven growth " + tier + " tick " + i);
                h.assertTrue(be.getInternalCurrentPower() == (2 * speed - total) * cost, "Growth energy " + tier);
            }
            h.assertTrue(total == 2 * speed && be.getInternalCurrentPower() == 0, "Growth total " + tier);
            h.setBlock(cane, Blocks.SUGAR_CANE.defaultBlockState());
            be.injectExternalPower(PowerUnit.AE, 2 * cost - 1, Actionable.MODULATE);
            for (int i = 0; i < interval; i++) be.tickingRequest(null, 1);
            h.assertTrue(h.getBlockState(cane).getValue(SugarCaneBlock.AGE) == 1
                    && be.getInternalCurrentPower() == cost - 1, "Partial power " + tier);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void growthGridService(GameTestHelper h) {
        var tier = Tier.enabled().getLast();
        h.setBlock(P, tier.growth());
        GrowthEntity be = h.getBlockEntity(P);
        h.setBlock(P.relative(be.getFront()), AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.succeedWhen(() -> {
            var node = be.getMainNode().getNode();
            h.assertTrue(node != null && be.getMainNode().isPowered(), "Growth node offline");
            h.assertTrue(node.getService(IGridTickable.class) == be && node.getIdlePowerUsage() == 8 * Machine.GROWTH.speed(tier),
                    "Grid did not use tier growth service and cost");
        });
    }
}
