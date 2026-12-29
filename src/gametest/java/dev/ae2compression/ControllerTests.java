package dev.ae2compression;

import java.util.ArrayList;
import java.util.List;

import appeng.api.networking.pathing.ControllerState;
import appeng.api.parts.PartHelper;
import appeng.api.util.AEColor;
import appeng.block.networking.ControllerBlock;
import appeng.block.networking.ControllerBlock.ControllerBlockState;
import appeng.block.networking.ControllerBlock.ControllerRenderType;
import appeng.blockentity.networking.ControllerBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.parts.networking.CablePart;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public final class ControllerTests {
    private static final BlockPos CENTER = new BlockPos(4, 3, 4);

    private record Bank(CablePart feed, List<DriveBlockEntity> drives) {
        void check(GameTestHelper h, int expected) {
            var node = feed.getGridNode();
            h.assertTrue(node != null && node.hasGridBooted() && node.isPowered(), "Branch offline");
            long active = drives.stream().filter(d -> d.getMainNode().isActive()).count();
            h.assertTrue(active == expected && node.getUsedChannels() == expected,
                    "Expected " + expected + " active drives, got " + active + ", cable " + node.getUsedChannels());
        }
    }

    private static Bank bank(GameTestHelper h, BlockPos feedPos, int firstX, int lastX) {
        var world = h.getLevel();
        var wire = CableRegistry.item(Tier.NETHERITE, true, AEColor.TRANSPARENT);
        var feed = PartHelper.setPart(world, h.absolutePos(feedPos), null, null, wire);
        h.assertTrue(feed != null, "Missing feed " + feedPos);
        var drives = new ArrayList<DriveBlockEntity>();
        for (int x = firstX; x <= lastX; x++) for (int z = 1; z <= 8; z++) {
            // Leave a gap along the controller column. Each bank has just one connection to it.
            if (x == feedPos.getX() && Math.abs(z - CENTER.getZ()) <= 1) continue;
            var p = new BlockPos(x, CENTER.getY(), z);
            h.assertTrue(PartHelper.setPart(world, h.absolutePos(p), null, null, wire) != null, "Missing cable " + p);
            for (var load : List.of(p.above(), p.below())) {
                h.setBlock(load, AEBlocks.DRIVE.block());
                drives.add(h.getBlockEntity(load));
            }
        }
        return new Bank(feed, drives);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void separateControllerFaceLimits(GameTestHelper h) {
        h.setBlock(CENTER, AEBlocks.CONTROLLER.block());
        h.setBlock(CENTER.north(), NetworkRegistry.controller(Tier.COPPER));
        h.setBlock(CENTER.south(), NetworkRegistry.controller(Tier.DIAMOND));
        h.setBlock(CENTER.above(), AEBlocks.CREATIVE_ENERGY_CELL.block());

        // Both feeds can carry 56 channels. Their respective controller faces limit them to 36 and 48.
        var copper = bank(h, CENTER.north().west(), 1, 3);
        var diamond = bank(h, CENTER.south().east(), 5, 8);
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(CENTER).getValue(ControllerBlock.CONTROLLER_TYPE) == ControllerRenderType.column_z,
                    "Native controller did not form a column with its upgraded neighbors");
            copper.check(h, 36);
            diamond.check(h, 48);
            var grid = copper.feed().getGridNode().getGrid();
            h.assertTrue(grid == diamond.feed().getGridNode().getGrid()
                    && grid.getPathingService().getControllerState() == ControllerState.CONTROLLER_ONLINE
                    && grid.getPathingService().getUsedChannels() == 84, "Expected 84 channels on one mixed grid");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void controllerCrossConflictAndRepair(GameTestHelper h) {
        h.setBlock(CENTER, NetworkRegistry.controller(Tier.IRON));
        h.setBlock(CENTER.north(), AEBlocks.CONTROLLER.block());
        h.setBlock(CENTER.south(), NetworkRegistry.controller(Tier.GOLD));
        h.setBlock(CENTER.east(), AEBlocks.CONTROLLER.block());
        h.setBlock(CENTER.west(), NetworkRegistry.controller(Tier.DIAMOND));
        h.setBlock(CENTER.above(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        ControllerBlockEntity middle = h.getBlockEntity(CENTER);
        var node = middle.getMainNode();
        h.startSequence().thenWaitUntil(() -> {
            var state = h.getBlockState(CENTER);
            var type = state.getValue(ControllerBlock.CONTROLLER_TYPE);
            h.assertTrue(node.getGrid() != null
                    && node.getGrid().getPathingService().getControllerState() == ControllerState.CONTROLLER_CONFLICT
                    && state.getValue(ControllerBlock.CONTROLLER_STATE) == ControllerBlockState.conflicted
                    && (type == ControllerRenderType.inside_a || type == ControllerRenderType.inside_b),
                    "Mixed cross must conflict and use the interior conflict texture");
        }).thenExecute(() -> h.setBlock(CENTER.west(), Blocks.AIR)).thenWaitUntil(() -> {
            var state = h.getBlockState(CENTER);
            h.assertTrue(node.getGrid() != null
                    && node.getGrid().getPathingService().getControllerState() == ControllerState.CONTROLLER_ONLINE
                    && state.getValue(ControllerBlock.CONTROLLER_STATE) == ControllerBlockState.online
                    && state.getValue(ControllerBlock.CONTROLLER_TYPE) == ControllerRenderType.column_z,
                    "Controller did not recover its channel and column state");
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void controllerDrops(GameTestHelper h) {
        for (var tier : Tier.enabled()) {
            var block = NetworkRegistry.controller(tier);
            h.setBlock(CENTER, block);
            ControllerBlockEntity be = h.getBlockEntity(CENTER);
            var state = be.getBlockState();
            var drops = Block.getDrops(state, h.getLevel(), be.getBlockPos(), be);
            h.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE) && drops.size() == 1
                    && ItemStack.matches(drops.getFirst(), new ItemStack(block)), "Controller tag or drops " + tier);
        }
        h.succeed();
    }
}
