package dev.ae2compression;

import appeng.core.definitions.AEItems;
import appeng.hooks.WrenchHook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public class WrenchTests {
    @GameTest(template = "empty")
    public static void wrenchOtherMachines(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var p = new BlockPos(4, 2, 4);
        var pos = h.absolutePos(p);
        var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
        player.setPos(pos.getCenter());
        player.setShiftKeyDown(true);
        var hand = InteractionHand.MAIN_HAND;
        for (var tier : Tier.enabled()) {
            var blocks = new java.util.ArrayList<net.minecraft.world.level.block.Block>();
            blocks.add(tier.provider());
            blocks.add(tier.iface());
            blocks.add(NetworkRegistry.controller(tier));
            for (var machine : Machine.values()) blocks.add(machine.block(tier));
            for (var block : blocks) {
                var inv = player.getInventory();
                inv.clearContent();
                player.setItemInHand(hand, AEItems.CERTUS_QUARTZ_WRENCH.stack());
                h.setBlock(p, block);
                h.assertTrue(WrenchHook.onPlayerUseBlock(player, h.getLevel(), hand, hit).consumesAction()
                        && h.getBlockState(p).isAir() && inv.countItem(block.asItem()) == 1,
                        "Wrench failed to return " + block);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nativeInscriberWrench(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var p = new BlockPos(4, 2, 4);
        var pos = h.absolutePos(p);
        var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
        var hand = InteractionHand.MAIN_HAND;
        player.setPos(pos.getCenter());
        for (var tier : Tier.enabled()) {
            for (boolean committed : new boolean[]{false, true}) {
                var inv = player.getInventory();
                inv.clearContent();
                var wrench = committed ? AEItems.NETHER_QUARTZ_WRENCH : AEItems.CERTUS_QUARTZ_WRENCH;
                player.setItemInHand(hand, wrench.stack());
                h.setBlock(p, tier.block());
                CombinedInscriberEntity be = h.getBlockEntity(p);
                for (int i = 0; i < tier.cardSlots(); i++) be.setItem(4 + i, AEItems.SPEED_CARD.stack());
                be.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
                be.setItem(1, new ItemStack(Items.GOLD_INGOT, 13));
                player.setShiftKeyDown(false);
                var state = be.getBlockState();
                h.assertTrue(WrenchHook.onPlayerUseBlock(player, h.getLevel(), hand, hit).consumesAction()
                        && h.getBlockState(p) != state && be == h.getLevel().getBlockEntity(pos), "Rotation " + tier);
                be.energy.receiveEnergy(1000000, false);
                be.tick();
                h.assertTrue(be.batch() > 0 && be.stack(3).isEmpty(), "Expected an active press " + tier);
                int prints = committed ? be.batch() : 0;
                if (committed) {
                    for (int i = 0; i < 30 && be.stack(3).isEmpty(); i++) be.tick();
                }
                player.setShiftKeyDown(true);
                h.assertTrue(WrenchHook.onPlayerUseBlock(player, h.getLevel(), hand, hit).consumesAction()
                        && h.getBlockState(p).isAir(), "AE2 wrench failed to dismantle " + tier);
                h.assertTrue(inv.countItem(tier.block().asItem()) == 1 && inv.countItem(Items.GOLD_INGOT) == 13 - prints
                        && inv.countItem(AEItems.SPEED_CARD.asItem()) == tier.cardSlots()
                        && inv.countItem(AEItems.LOGIC_PROCESSOR_PRESS.asItem()) == 1
                        && inv.countItem(AEItems.LOGIC_PROCESSOR_PRINT.asItem()) == prints
                        && wrench.is(player.getMainHandItem()), "Incorrect wrench returns " + tier);
                h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1)).isEmpty(),
                        "Extra drops after wrenching " + tier);
            }
        }
        h.succeed();
    }
}
