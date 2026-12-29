package dev.ae2compression;

import java.util.ArrayList;
import java.util.List;

import appeng.api.networking.pathing.ControllerState;
import appeng.api.parts.PartHelper;
import appeng.api.util.AEColor;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.items.parts.FacadeItem;
import appeng.parts.networking.CablePart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public final class ChannelTests {
    private static final Tier TOP = Tier.enabled().getLast();
    private static final BlockPos CONTROLLER = new BlockPos(1, 3, 1);
    private static final AEColor FLUIX = AEColor.TRANSPARENT;

    private static CablePart cable(GameTestHelper h, BlockPos pos, Tier tier, boolean smart, AEColor color) {
        var world = h.getLevel();
        var p = h.absolutePos(pos);
        CablePart cable = tier == null ? PartHelper.setPart(world, p, null, null, AEParts.SMART_DENSE_CABLE.item(color))
                : PartHelper.setPart(world, p, null, null, CableRegistry.item(tier, smart, color));
        h.assertTrue(cable != null, "Cable placement " + pos);
        return cable;
    }

    private static void power(GameTestHelper h, Tier tier) {
        h.setBlock(CONTROLLER, tier == null ? AEBlocks.CONTROLLER.block() : NetworkRegistry.controller(tier));
        h.setBlock(CONTROLLER.north(), AEBlocks.CREATIVE_ENERGY_CELL.block());
    }

    // One feed into a bank of 80 channel-consuming drives. Test the actual server allocation,
    // including the cable-to-controller edge, independently from client indicators and tooltips.
    private static List<DriveBlockEntity> bank(GameTestHelper h) {
        var drives = new ArrayList<DriveBlockEntity>();
        for (int x = 4; x <= 8; x++) for (int z = 1; z <= 8; z++) {
            var p = new BlockPos(x, 3, z);
            cable(h, p, TOP, true, FLUIX);
            for (var load : List.of(p.above(), p.below())) {
                h.setBlock(load, AEBlocks.DRIVE.block());
                drives.add(h.getBlockEntity(load));
            }
        }
        return drives;
    }

    private static void checkLoad(GameTestHelper h, CablePart feed, List<DriveBlockEntity> drives, int expected) {
        var node = feed.getGridNode();
        h.assertTrue(node != null && node.hasGridBooted() && node.isPowered(), "Network booting");
        var path = node.getGrid().getPathingService();
        h.assertTrue(path.getControllerState() == ControllerState.CONTROLLER_ONLINE, "Controller " + path.getControllerState());
        long active = drives.stream().filter(d -> d.getMainNode().isActive()).count();
        h.assertTrue(active == expected && node.getUsedChannels() == expected,
                "Expected " + expected + ", active drives " + active + ", cable " + node.getUsedChannels());
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void tieredControllerAndBottlenecks(GameTestHelper h) {
        power(h, TOP);
        h.setBlock(CONTROLLER.south(), NetworkRegistry.controller(Tier.COPPER));
        h.setBlock(CONTROLLER.south(2), AEBlocks.CONTROLLER.block());
        var feed = cable(h, CONTROLLER.east(), TOP, true, FLUIX);
        var middle = CONTROLLER.east(2);
        cable(h, middle, TOP, false, FLUIX);
        var bank = bank(h);
        h.startSequence().thenWaitUntil(() -> checkLoad(h, feed, bank, TOP == Tier.NETHERITE ? 56 : 68))
                .thenExecute(() -> cable(h, middle, Tier.DIAMOND, false, FLUIX))
                .thenWaitUntil(() -> checkLoad(h, feed, bank, 48))
                .thenExecute(() -> cable(h, middle, null, true, FLUIX))
                .thenWaitUntil(() -> checkLoad(h, feed, bank, 32))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void nativeControllerLimit(GameTestHelper h) {
        power(h, null);
        var feed = cable(h, CONTROLLER.east(), TOP, true, FLUIX);
        cable(h, CONTROLLER.east(2), TOP, false, FLUIX);
        var bank = bank(h);
        h.succeedWhen(() -> checkLoad(h, feed, bank, 32));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void nativeTunnelAndMemoryCard(GameTestHelper h) {
        power(h, TOP);
        var world = h.getLevel();
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var inputPos = h.absolutePos(CONTROLLER.east());
        var outputPos = inputPos.east();
        var glass = AEParts.GLASS_CABLE.item(FLUIX);
        PartHelper.setPart(world, inputPos, null, null, glass);
        PartHelper.setPart(world, outputPos, null, null, glass);
        h.setBlock(CONTROLLER.east().south(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        var input = PartHelper.setPart(world, inputPos, Direction.WEST, null, AEParts.ME_P2P_TUNNEL.asItem());
        var output = PartHelper.setPart(world, outputPos, Direction.EAST, null, AEParts.ME_P2P_TUNNEL.asItem());
        var drives = bank(h);
        var feed = (CablePart) PartHelper.getPart(world, outputPos.east(), null);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(input.getGridNode() != null
                && input.getGridNode().isActive() && output.getGridNode().isActive(), "Transport network offline"))
                .thenExecute(() -> {
                    var card = AEItems.MEMORY_CARD.stack();
                    var hand = InteractionHand.MAIN_HAND;
                    player.setItemInHand(hand, card);
                    player.setShiftKeyDown(true);
                    input.onUseItemOn(card, player, hand, inputPos.getCenter());
                    player.setShiftKeyDown(false);
                    output.onUseItemOn(card, player, hand, outputPos.getCenter());
                    h.assertTrue(input.getFrequency() != 0 && output.getFrequency() == input.getFrequency()
                            && output.isOutput(), "Memory card linking failed");
                }).thenWaitUntil(() -> {
                    h.assertTrue(output.getInput() == input, "No P2P link");
                    checkLoad(h, feed, drives, TOP == Tier.NETHERITE ? 56 : 68);
                }).thenExecute(() -> cable(h, CONTROLLER.east(3), Tier.COPPER, true, FLUIX))
                  .thenWaitUntil(() -> {
                      var copper = (CablePart) PartHelper.getPart(world, outputPos.east(), null);
                      checkLoad(h, copper, drives, 36);
                  }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void insulationAndFacade(GameTestHelper h) {
        var p = new BlockPos(4, 3, 4);
        var red = cable(h, p, TOP, true, AEColor.RED);
        var blue = cable(h, p.east(), TOP, true, AEColor.BLUE);
        var fluix = cable(h, p.west(), Tier.COPPER, false, FLUIX);
        var world = h.getLevel();
        var host = PartHelper.getPartHost(world, h.absolutePos(p));
        var facade = AEItems.FACADE.asItem().createFacadeForItem(new ItemStack(Items.STONE), false);
        var cover = FacadeItem.createFacade(facade, Direction.UP);
        h.assertTrue(cover != null && FacadeItem.canPlaceFacade(host, cover)
                && host.getFacadeContainer().addFacade(cover), "Top tier rejected stone facade");
        h.startSequence().thenWaitUntil(() -> {
            h.assertTrue(red.getGridNode() != null && blue.getGridNode() != null && fluix.getGridNode() != null,
                    "Cable nodes not ready");
            h.assertTrue(red.getGridNode().getGrid() != blue.getGridNode().getGrid()
                    && red.getGridNode().getGrid() == fluix.getGridNode().getGrid(), "Insulation or Fluix connection");
        }).thenExecute(() -> {
            h.assertTrue(red.changeColor(AEColor.BLUE, h.makeMockPlayer(GameType.SURVIVAL)), "Recolor failed");
        }).thenWaitUntil(() -> {
            var replacement = (CablePart) host.getPart(null);
            h.assertTrue(replacement != null && replacement.getPartItem() == CableRegistry.item(TOP, true, AEColor.BLUE)
                    && host.getFacadeContainer().getFacade(Direction.UP) != null, "Recolor lost tier or facade");
            h.assertTrue(replacement.getGridNode().getGrid() == blue.getGridNode().getGrid(), "Recolor did not reconnect");
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void saveColoredCableWithFacade(GameTestHelper h) {
        var world = h.getLevel();
        var pos = new BlockPos(4, 3, 5);
        var absolute = h.absolutePos(pos);
        cable(h, pos, TOP, false, AEColor.ORANGE);
        var host = PartHelper.getPartHost(world, absolute);
        var stack = AEItems.FACADE.asItem().createFacadeForItem(new ItemStack(Items.STONE), false);
        var cover = FacadeItem.createFacade(stack, Direction.NORTH);
        h.assertTrue(host.getFacadeContainer().addFacade(cover), "Could not install facade");
        var saved = host.getBlockEntity().saveWithoutMetadata(world.registryAccess());
        world.removeBlock(absolute, false);
        var restored = PartHelper.getOrPlacePartHost(world, absolute, true, null);
        restored.getBlockEntity().loadWithComponents(saved, world.registryAccess());
        h.succeedWhen(() -> {
            var part = (CablePart) restored.getPart(null);
            h.assertTrue(part != null && part.getPartItem() == CableRegistry.item(TOP, false, AEColor.ORANGE)
                    && part.getGridNode() != null && part.getGridNode().getMaxChannels() == CableSettings.capacity(TOP)
                    && restored.getFacadeContainer().getFacade(Direction.NORTH) != null, "Lost tier, color or facade on reload");
        });
    }

    static void upgrades(GameTestHelper h, Tier t, ItemStack metal, ItemStack block) {
        var level = h.getLevel();
        int i = t.ordinal();
        var prev = i == 0 ? null : Tier.values()[i - 1];
        var controller = new ItemStack(prev == null ? AEBlocks.CONTROLLER.block() : NetworkRegistry.controller(prev));
        var input = CraftingInput.of(3, 3, List.of(metal,metal,metal,controller,block,controller.copy(),metal,metal,metal));
        var recipe = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(Compression.ID,
                NetworkRegistry.controllerId(t))).orElseThrow();
        h.assertTrue(recipe.value() instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped && shaped.matches(input, level)
                && shaped.assemble(input, level.registryAccess()).is(NetworkRegistry.controller(t).asItem()), "Controller recipe " + t);
        for (boolean smart : new boolean[]{true, false}) for (var color : AEColor.values()) {
            var old = prev != null ? new ItemStack(CableRegistry.item(prev, smart, color))
                    : (smart ? AEParts.SMART_DENSE_CABLE : AEParts.COVERED_DENSE_CABLE).stack(color);
            var grid = CraftingInput.of(3,3,List.of(old,old,old,old,block,old,old,old,old));
            var id = ResourceLocation.fromNamespaceAndPath(Compression.ID, CableRegistry.id(t, smart, color));
            var upgrade = level.getRecipeManager().byKey(id).orElseThrow();
            h.assertTrue(upgrade.value() instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped
                    && shaped.matches(grid, level) && ItemStack.matches(shaped.assemble(grid, level.registryAccess()),
                            new ItemStack(CableRegistry.item(t, smart, color), 8)), "Cable recipe " + id);
        }
    }
}
