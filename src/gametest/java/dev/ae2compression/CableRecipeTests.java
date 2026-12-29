package dev.ae2compression;

import java.util.ArrayList;
import java.util.List;

import appeng.api.parts.PartHelper;
import appeng.api.util.AEColor;
import appeng.core.definitions.AEItems;
import appeng.items.parts.FacadeItem;
import appeng.parts.BusCollisionHelper;
import appeng.parts.networking.DenseCablePart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public final class CableRecipeTests {
    @GameTest(template = "empty")
    public static void cableDyeAndWash(GameTestHelper h) {
        var world = h.getLevel();
        var recipes = world.getRecipeManager();
        for (var tier : Tier.enabled()) for (boolean smart : new boolean[]{true, false}) {
            var fluix = new ItemStack(CableRegistry.item(tier, smart, AEColor.TRANSPARENT));
            var cleanId = ResourceLocation.fromNamespaceAndPath(Compression.ID,
                    "clean/" + CableRegistry.id(tier, smart, AEColor.TRANSPARENT));
            var clean = (ShapelessRecipe) recipes.byKey(cleanId).orElseThrow().value();
            var snow = new ItemStack(Items.SNOWBALL);
            h.assertFalse(clean.matches(CraftingInput.of(2, 1, List.of(fluix, snow)), world),
                    "Washed uncolored cable " + cleanId);
            for (var color : AEColor.values()) {
                if (color == AEColor.TRANSPARENT) continue;
                var dyeId = ResourceLocation.fromNamespaceAndPath(Compression.ID,
                        "dye/" + CableRegistry.id(tier, smart, color));
                var recipe = (ShapedRecipe) recipes.byKey(dyeId).orElseThrow().value();
                var dye = new ItemStack(DyeItem.byColor(color.dye));
                var grid = CraftingInput.of(3, 3, List.of(fluix,fluix,fluix,fluix,dye,fluix,fluix,fluix,fluix));
                var colored = new ItemStack(CableRegistry.item(tier, smart, color), 8);
                h.assertTrue(recipe.matches(grid, world) && ItemStack.matches(colored, recipe.assemble(grid, world.registryAccess())),
                        "Cable dye recipe " + dyeId);
                var wash = CraftingInput.of(2, 1, List.of(colored.copyWithCount(1), snow));
                h.assertTrue(clean.matches(wash, world) && ItemStack.matches(fluix, clean.assemble(wash, world.registryAccess())),
                        "Cable washing changed color, tier or type " + dyeId);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void cableWidthsAndDrops(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(new BlockPos(4, 3, 4));
        for (var tier : Tier.enabled()) for (boolean smart : new boolean[]{true, false}) {
            var item = CableRegistry.item(tier, smart, AEColor.RED);
            var part = PartHelper.setPart(world, pos, null, null, item);
            h.assertTrue(part != null, "Cable placement " + tier);
            double inset = (16 - CableSettings.width(tier)) / 2;
            checkBoxes(h, part, inset, inset);
            var facade = AEItems.FACADE.asItem().createFacadeForItem(new ItemStack(Items.STONE), false);
            var cover = FacadeItem.createFacade(facade, Direction.UP);
            var host = PartHelper.getPartHost(world, pos);
            h.assertTrue(cover != null && FacadeItem.canPlaceFacade(host, cover) && host.getFacadeContainer().addFacade(cover),
                    "Unable to install facade " + tier);
            checkBoxes(h, part, inset, Math.max(inset, 1.05));
            h.assertTrue(part.changeColor(AEColor.CYAN, h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL)),
                    "Unable to recolor " + tier);
            var expected = new ItemStack(CableRegistry.item(tier, smart, AEColor.CYAN));
            var drops = Block.getDrops(world.getBlockState(pos), world, pos, world.getBlockEntity(pos));
            h.assertTrue(drops.size() == 2 && drops.stream().anyMatch(stack -> ItemStack.matches(stack, expected))
                    && drops.stream().anyMatch(stack -> ItemStack.matches(stack, facade)), "Recolored cable or facade lost " + tier);
            world.removeBlock(pos, false);
        }
        h.succeed();
    }

    private static void checkBoxes(GameTestHelper h, DenseCablePart part, double inset, double top) {
        for (boolean visual : new boolean[]{true, false}) {
            var boxes = new ArrayList<AABB>();
            part.getBoxes(new BusCollisionHelper(boxes, null, visual), side -> side == null);
            h.assertTrue(boxes.size() == 1, "Missing cable core");
            var box = boxes.getFirst();
            h.assertTrue(box.minX == inset / 16 && box.minY == inset / 16 && box.minZ == inset / 16
                    && box.maxX == 1 - inset / 16 && box.maxY == 1 - top / 16 && box.maxZ == 1 - inset / 16,
                    "Cable or facade shape " + part.getPartItem() + " " + box);
        }
    }
}
