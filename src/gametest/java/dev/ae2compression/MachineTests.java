package dev.ae2compression;

import java.util.ArrayList;
import java.util.List;
import appeng.api.config.PowerUnit;
import appeng.api.ids.AEComponents;
import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public class MachineTests {
    private static final BlockPos P = new BlockPos(4, 2, 4);

    private static CombinedInscriberEntity place(GameTestHelper h, Tier tier, int cards) {
        h.setBlock(P, tier.block());
        CombinedInscriberEntity be = h.getBlockEntity(P);
        for (int i = 0; i < cards; i++) be.setItem(4 + i, AEItems.SPEED_CARD.stack());
        return be;
    }
    private static void power(CombinedInscriberEntity be, int ae) {
        be.energy.receiveEnergy((int) PowerUnit.AE.convertTo(PowerUnit.FE, ae), false);
    }
    private static void gold(CombinedInscriberEntity be, int count) {
        be.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
        be.setItem(1, new ItemStack(Items.GOLD_INGOT, count));
    }
    // Advance exact boundaries within one server callback. BenchmarkTests uses natural server ticks.
    private static void ticks(CombinedInscriberEntity be, int n) {
        for (int i = 0; i < n; i++) be.tick();
    }

    private static InteractionResult useCard(Player player, InteractionHand hand, BlockPos pos) {
        var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
        var held = player.getItemInHand(hand);
        return held.getItem().onItemUseFirst(held, new UseOnContext(player, hand, hit));
    }

    @GameTest(template = "empty")
    public static void nativeCardInteraction(GameTestHelper h) {
        var main = InteractionHand.MAIN_HAND;
        var off = InteractionHand.OFF_HAND;
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var pos = h.absolutePos(P);
        player.setPos(pos.getCenter());
        for (var tier : Tier.enabled()) {
            var be = place(h, tier, 0);
            player.setShiftKeyDown(false);
            player.setItemInHand(main, AEItems.SPEED_CARD.stack(2));
            h.assertTrue(useCard(player, main, pos) == InteractionResult.PASS && be.isEmpty(),
                    "Normal use intercepted " + tier);
            player.setShiftKeyDown(true);
            player.setItemInHand(off, AEItems.CAPACITY_CARD.stack());
            h.assertTrue(useCard(player, off, pos) == InteractionResult.FAIL && be.isEmpty()
                    && AEItems.CAPACITY_CARD.is(player.getOffhandItem()), "Unsupported card " + tier);
            h.assertTrue(useCard(player, main, pos).consumesAction() && player.getMainHandItem().isEmpty()
                    && be.getInstalledUpgrades(AEItems.SPEED_CARD) == 2, "Main hand insertion " + tier);
            player.setItemInHand(off, AEItems.SPEED_CARD.stack(tier.cardSlots()));
            h.assertTrue(useCard(player, off, pos).consumesAction() && player.getOffhandItem().getCount() == 2
                    && player.getMainHandItem().isEmpty(), "Offhand remainder " + tier);
            for (int i = 4; i < be.getContainerSize(); i++)
                h.assertTrue(ItemStack.matches(be.stack(i), AEItems.SPEED_CARD.stack()), "Card slot " + i);
            h.assertTrue(useCard(player, off, pos) == InteractionResult.FAIL
                    && player.getOffhandItem().getCount() == 2, "Full inventory " + tier);
            be.removeItem(4, 1);
            gold(be, 1);
            power(be, 2500);
            be.tick();
            useCard(player, off, pos);
            h.assertTrue(be.batch() == 1 && be.stack(4).isEmpty()
                    && player.getOffhandItem().getCount() == 2, "Changed locked work " + tier);
            ticks(be, 50);
            h.assertTrue(be.stack(3).getCount() == 1 && useCard(player, off, pos).consumesAction()
                    && player.getOffhandItem().getCount() == 1, "Refill after work " + tier);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shapedUpgradesAndLoot(GameTestHelper h) {
        var level = h.getLevel();
        var materials = List.of(Items.COPPER_INGOT, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.EMERALD, Items.NETHERITE_INGOT);
        var blocks = List.of(Items.COPPER_BLOCK, Items.IRON_BLOCK, Items.GOLD_BLOCK, Items.DIAMOND_BLOCK, Items.EMERALD_BLOCK, Items.NETHERITE_BLOCK);
        boolean atm = ModList.get().isLoaded("allthemodium");
        var metals = List.of("allthemodium", "vibranium", "unobtainium");
        h.assertTrue(Tier.enabled().size() == (atm ? 9 : 6), "Unexpected enabled tiers");
        Item previous = AEBlocks.INSCRIBER.asItem();
        for (var tier : Tier.values()) {
            int i = tier.ordinal();
            var id = ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.id());
            boolean enabled = i < 6 || atm;
            h.assertTrue(Tier.enabled().contains(tier) == enabled && BuiltInRegistries.ITEM.containsKey(id) == enabled
                    && BuiltInRegistries.BLOCK.containsKey(id) == enabled && level.getRecipeManager().byKey(id).isPresent() == enabled,
                    "Optional tier registration " + tier);
            var ifaceKey = ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.interfaceId());
            h.assertTrue(BuiltInRegistries.ITEM.containsKey(ifaceKey) == enabled
                    && BuiltInRegistries.BLOCK.containsKey(ifaceKey) == enabled
                    && level.getRecipeManager().byKey(ifaceKey).isPresent() == enabled, "Interface registration " + tier);
            var providerKey = ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.providerId());
            h.assertTrue(BuiltInRegistries.ITEM.containsKey(providerKey) == enabled
                    && BuiltInRegistries.BLOCK.containsKey(providerKey) == enabled
                    && level.getRecipeManager().byKey(providerKey).isPresent() == enabled, "Provider registration " + tier);
            if (!enabled) continue;
            var material = i < 6 ? materials.get(i) : atmItem(metals.get(i - 6) + "_ingot");
            var block = i < 6 ? blocks.get(i) : atmItem(metals.get(i - 6) + "_block");
            var m = new ItemStack(material);
            ChannelTests.upgrades(h, tier, m, new ItemStack(block));
            var grid = new ArrayList<>(List.of(m, m, m, new ItemStack(previous), new ItemStack(block),
                    new ItemStack(previous), m, m, m));
            for (Machine family : Machine.values()) {
                var key = ResourceLocation.fromNamespaceAndPath(Compression.ID, family.id(tier));
                var source = i == 0 ? BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:" + family.suffix))
                        : family.block(Tier.values()[i-1]).asItem();
                var priorMachine = new ItemStack(source);
                var input = CraftingInput.of(3, 3, List.of(m,m,m,priorMachine,new ItemStack(block),priorMachine.copy(),m,m,m));
                var match = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
                var output = match.value().assemble(input, level.registryAccess());
                h.assertTrue(match.id().equals(key) && output.is(family.block(tier).asItem()), "Upgrade " + key);
                h.assertFalse(match.value().matches(CraftingInput.of(3, 3, List.of(m,m,m,m,priorMachine,m,m,m,m)), level),
                        "Single-machine bypass " + key);
                if (family == Machine.CELL) {
                    priorMachine.set(AEComponents.STORED_ENERGY, 1.0);
                    h.assertFalse(match.value().matches(input, level), "Consumed charged cell " + key);
                    priorMachine.remove(AEComponents.STORED_ENERGY);
                }
                priorMachine.set(DataComponents.CUSTOM_NAME, Component.literal("saved"));
                h.assertFalse(match.value().matches(input, level), "Consumed named " + key);
                h.setBlock(P, family.block(tier));
                var host = h.getBlockEntity(P);
                h.assertTrue(host.getBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE), "Pickaxe tag " + key);
                var drops = Block.getDrops(host.getBlockState(), level, host.getBlockPos(), host);
                h.assertTrue(drops.size() == 1 && ItemStack.matches(output, drops.getFirst()), "Drops " + key);
            }
            var priorInterface = i == 0 ? AEBlocks.INTERFACE.stack() : new ItemStack(Tier.values()[i - 1].iface());
            var interfaceGrid = CraftingInput.of(3, 3, List.of(m,m,m,priorInterface,new ItemStack(block),priorInterface.copy(),m,m,m));
            var upgradeInterface = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, interfaceGrid, level).orElseThrow();
            var ifaceItem = upgradeInterface.value().assemble(interfaceGrid, level.registryAccess());
            h.assertTrue(upgradeInterface.id().equals(ifaceKey) && ifaceItem.is(tier.iface().asItem()), "Interface upgrade " + tier);
            h.assertFalse(upgradeInterface.value().matches(CraftingInput.of(3, 3, List.of(m,m,m,m,priorInterface,m,m,m,m)), level),
                    "Single-Interface bypass " + tier);
            priorInterface.set(DataComponents.CUSTOM_NAME, Component.literal("saved"));
            h.assertFalse(upgradeInterface.value().matches(interfaceGrid, level), "Consumed named Interface");
            h.setBlock(P, tier.iface());
            InterfaceEntity iface = h.getBlockEntity(P);
            var loot = Block.getDrops(iface.getBlockState(), level, iface.getBlockPos(), iface);
            h.assertTrue(loot.size() == 1 && ItemStack.matches(ifaceItem, loot.getFirst())
                    && iface.getConfig().size() == 12 + i * 3 && iface.getStorage().size() == 12 + i * 3,
                    "Interface capacity or drops " + tier);
            var providerGrid = new ArrayList<>(grid);
            var prior = i == 0 ? AEBlocks.PATTERN_PROVIDER.asItem() : Tier.values()[i - 1].provider().asItem();
            providerGrid.set(3, new ItemStack(prior));
            providerGrid.set(5, new ItemStack(prior));
            var providerInput = CraftingInput.of(3, 3, providerGrid);
            var upgrade = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, providerInput, level).orElseThrow();
            var providerItem = upgrade.value().assemble(providerInput, level.registryAccess());
            h.assertTrue(upgrade.id().equals(providerKey) && providerItem.is(tier.provider().asItem())
                    && providerItem.getCount() == 1, "Provider upgrade " + tier);
            providerGrid.get(3).set(DataComponents.CUSTOM_NAME, Component.literal("saved"));
            h.assertFalse(upgrade.value().matches(CraftingInput.of(3, 3, providerGrid), level), "Consumed named provider");
            providerGrid.set(3, ItemStack.EMPTY);
            h.assertFalse(upgrade.value().matches(CraftingInput.of(3, 3, providerGrid), level), "Single-provider bypass");
            h.setBlock(P, tier.provider());
            ProviderEntity provider = h.getBlockEntity(P);
            var shell = Block.getDrops(provider.getBlockState(), level, provider.getBlockPos(), provider);
            h.assertTrue(shell.size() == 1 && ItemStack.matches(providerItem, shell.getFirst())
                    && provider.getLogic().getReturnInv().size() == 9
                    && provider.getTerminalPatternInventory().size() == List.of(18,36,54,72,90,108,144,180,216).get(i),
                    "Provider capacity or drops " + tier);
            var processor = switch (tier) {
                case COPPER, IRON -> AEItems.CALCULATION_PROCESSOR;
                case GOLD, DIAMOND -> AEItems.LOGIC_PROCESSOR;
                case EMERALD, NETHERITE, ALLTHEMODIUM, VIBRANIUM, UNOBTAINIUM -> AEItems.ENGINEERING_PROCESSOR;
            };
            var recipes = level.getRecipeManager();
            h.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, grid), level).isEmpty(),
                    "Old six-material Inscriber recipe still works " + tier);
            grid.set(1, processor.stack());
            grid.set(7, processor.stack());
            var input = CraftingInput.of(3, 3, grid);
            var holder = recipes.getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
            var crafted = holder.value().assemble(input, level.registryAccess());
            h.assertTrue(holder.id().equals(id)
                    && holder.value() instanceof ShapedRecipe && crafted.is(tier.block().asItem()) && crafted.getCount() == 1,
                    "Wrong crafting result " + tier);
            for (int slot : List.of(1, 7)) {
                var wrong = processor == AEItems.LOGIC_PROCESSOR ? AEItems.CALCULATION_PROCESSOR : AEItems.LOGIC_PROCESSOR;
                for (var substitute : List.of(ItemStack.EMPTY, m, wrong.stack())) {
                    grid.set(slot, substitute);
                    h.assertFalse(holder.value().matches(CraftingInput.of(3, 3, grid), level),
                            "Accepted " + substitute + " in processor slot " + slot + " for " + tier);
                }
                grid.set(slot, processor.stack());
            }
            var tooltip = new ArrayList<Component>();
            crafted.getItem().appendHoverText(crafted, Item.TooltipContext.EMPTY, tooltip, TooltipFlag.NORMAL);
            h.assertTrue(tooltip.isEmpty(), "Unexpected hover text for " + tier);
            grid.get(3).set(DataComponents.BLOCK_ENTITY_DATA, net.minecraft.world.item.component.CustomData.of(new net.minecraft.nbt.CompoundTag()));
            h.assertFalse(holder.value().matches(CraftingInput.of(3, 3, grid), level), "Consumed stored machine " + tier);
            var be = place(h, tier, 0);
            var drops = Block.getDrops(be.getBlockState(), level, be.getBlockPos(), be);
            h.assertTrue(drops.size() == 1 && ItemStack.matches(crafted, drops.getFirst()), "Wrong loot " + tier);
            int slots = Math.max(4, i - 1);
            h.assertTrue(be.capacity() == Math.min(64, 2 << i) && be.tier() == tier && be.cardSlots() == slots
                    && tier.cardSlots() == slots && Upgrades.getMaxInstallable(AEItems.SPEED_CARD, tier.block()) == slots
                    && Upgrades.getMaxInstallable(AEItems.CAPACITY_CARD, tier.block()) == 0, "Registration " + tier);
            var player = h.makeMockPlayer(GameType.SURVIVAL);
            player.setPos(be.getBlockPos().getCenter());
            var menu = be.createMenu(1, player.getInventory(), player);
            var cards = AEItems.SPEED_CARD.stack(slots + 1);
            player.getInventory().setItem(9, cards);
            menu.quickMoveStack(player, 4 + slots);
            h.assertTrue(cards.getCount() == 1 && be.getContainerSize() == 4 + slots
                    && menu.slots.size() == 40 + slots, "Extra card or wrong inventory size " + tier);
            for (int j = 4; j < 4 + slots; j++) {
                h.assertTrue(be.stack(j).getCount() == 1 && !menu.getSlot(j).mayPlace(AEItems.CAPACITY_CARD.stack())
                        && menu.getSlot(j).safeInsert(AEItems.SPEED_CARD.stack()).getCount() == 1, "Card slot " + j);
            }
            previous = tier.block().asItem();
        }
        h.assertTrue(Upgrades.getMaxInstallable(AEItems.SPEED_CARD, AEBlocks.INSCRIBER) == 4, "Stock upgrades changed");
        h.succeed();
    }

    private static Item atmItem(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("allthemodium", path));
    }

    @GameTest(template = "empty")
    public static void copperPartial(GameTestHelper h) {
        var be = place(h, Tier.COPPER, 4);
        power(be, 12500);
        gold(be, 5);
        for (int n : new int[]{2, 2, 1}) {
            be.tick();
            h.assertTrue(be.batch() == n && be.progress() == 50, "Expected immediate batch of " + n);
            ticks(be, 20);
        }
        h.assertTrue(be.stack(1).isEmpty() && ItemStack.matches(be.stack(3), AEItems.LOGIC_PROCESSOR_PRINT.stack(5))
                && AEItems.LOGIC_PROCESSOR_PRESS.is(be.stack(0)) && be.energy.storedAE() == 0, "Copper accounting");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void processorSides(GameTestHelper h) {
        var be = place(h, Tier.NETHERITE, 4);
        be.setSeparateSides(true);
        var world = h.getLevel();
        var pos = be.getBlockPos();
        var top = world.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        var bottom = world.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN);
        var side = world.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.EAST);
        // Reverse the two outer ingredients. The stock matcher supports both orientations.
        var silicon = AEItems.SILICON_PRINT.stack(20);
        var logic = AEItems.LOGIC_PROCESSOR_PRINT.stack(64);
        h.assertTrue(top.insertItem(0, silicon, true).isEmpty() && be.stack(0).isEmpty()
                && side.insertItem(0, silicon, false).getCount() == 20 && top.insertItem(0, silicon, false).isEmpty()
                && bottom.insertItem(2, logic, false).isEmpty() && side.insertItem(1, new ItemStack(Items.REDSTONE, 7), false).isEmpty(),
                "Sided insertion/simulation");
        power(be, 20000);
        ticks(be, 13);
        h.assertTrue(be.batch() == 7 && be.stack(0).getCount() == 13 && be.stack(1).isEmpty()
                && be.stack(2).getCount() == 57 && be.energy.storedAE() == 2500, "Processor consumption");
        h.assertTrue(top.extractItem(0, 64, false).isEmpty() && bottom.extractItem(3, 64, false).isEmpty()
                && side.extractItem(3, 64, true).getCount() == 7
                && ItemStack.matches(side.extractItem(3, 64, false), AEItems.LOGIC_PROCESSOR.stack(7)), "Extraction");
        ticks(be, 12);
        h.assertTrue(be.stack(3).isEmpty(), "Output duplicated");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void outputLimits(GameTestHelper h) {
        var be = place(h, Tier.NETHERITE, 4);
        gold(be, 64);
        power(be, 160000);
        var wrong = AEItems.LOGIC_PROCESSOR_PRINT.stack();
        wrong.set(DataComponents.CUSTOM_NAME, Component.literal("Different"));
        be.setItem(3, wrong);
        ticks(be, 30);
        h.assertTrue(be.batch() == 0 && be.energy.storedAE() == 160000 && be.stack(1).getCount() == 64, "Incompatible");
        be.setItem(3, AEItems.LOGIC_PROCESSOR_PRINT.stack(52));
        ticks(be, 45);
        h.assertTrue(be.stack(3).getCount() == 64 && be.stack(1).getCount() == 52 && be.energy.storedAE() == 130000, "Output cap");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void dataPackAndComponents(GameTestHelper h) {
        var be = place(h, Tier.NETHERITE, 4);
        power(be, 100000);
        be.setItem(1, new ItemStack(Items.CLAY_BALL, 64));
        ticks(be, 44);
        h.assertTrue(be.stack(1).getCount() == 43 && be.stack(3).getCount() == 63 && be.stack(3).is(Items.BRICK)
                && be.stack(3).getHoverName().getString().equals("Batch test"), "Three-item recipe or components");
        be.clearContent();
        for (int i = 4; i < 8; i++) be.setItem(i, AEItems.SPEED_CARD.stack());
        var name = AEItems.NAME_PRESS.stack();
        name.set(AEComponents.NAME_PRESS_NAME, Component.literal("Hello"));
        be.setItem(2, name);
        be.setItem(1, new ItemStack(Items.ENDER_PEARL, 16));
        ticks(be, 21);
        h.assertTrue(be.stack(3).getHoverName().getString().equals("Hello") && be.stack(3).getCount() == 1
                && be.stack(1).getCount() == 15 && !be.stack(2).isEmpty(), "Special name press");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void exportDuringNeighborPull(GameTestHelper h) {
        var be = place(h, Tier.NETHERITE, 0);
        be.setItem(3, AEItems.LOGIC_PROCESSOR_PRINT.stack(37));
        var pipe = be.itemsFor(Direction.EAST);
        var target = new net.neoforged.neoforge.items.ItemStackHandler(1) {
            @Override public int getSlotLimit(int slot) { return 11; }
            @Override protected void onContentsChanged(int slot) {
                h.assertTrue(pipe.extractItem(3, 37, true).isEmpty()
                        && pipe.extractItem(3, 37, false).isEmpty()
                        && !be.canTakeItemThroughFace(3, be.stack(3), Direction.EAST),
                        "Neighbor retrieved prints already reserved for export");
            }
        };
        be.exportTo(target);
        h.assertTrue(ItemStack.matches(target.getStackInSlot(0), AEItems.LOGIC_PROCESSOR_PRINT.stack(11))
                && ItemStack.matches(pipe.extractItem(3, 64, false), AEItems.LOGIC_PROCESSOR_PRINT.stack(26))
                && be.stack(3).isEmpty(), "Partial export lost its remainder or stayed locked");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void orientationAndExport(GameTestHelper h) {
        var be = place(h, Tier.DIAMOND, 0);
        be.setSeparateSides(true);
        var block = Tier.DIAMOND.block();
        for (var state : block.getStateDefinition().getPossibleStates()) {
            h.setBlock(P, state);
            be.tick();
            var orientation = block.getOrientation(state);
            var front = orientation.getSide(appeng.api.orientation.RelativeSide.FRONT);
            var top = orientation.getSide(appeng.api.orientation.RelativeSide.TOP);
            h.assertTrue(be.getGridNode(front) == null && be.getGridNode(front.getOpposite()) != null
                    && be.visible(0, top) && be.visible(2, top.getOpposite()) && !be.visible(3, top)
                    && be.visible(1, front) && be.visible(3, front), "Bad face mapping " + orientation);
        }
        h.setBlock(P, block.defaultBlockState());
        h.setBlock(P.below(), net.minecraft.world.level.block.Blocks.BARREL);
        h.setBlock(P.east(), net.minecraft.world.level.block.Blocks.BARREL);
        be.setAutoExport(true);
        be.setItem(3, AEItems.LOGIC_PROCESSOR_PRINT.stack(16));
        h.runAfterDelay(8, () -> {
            h.assertContainerEmpty(P.below());
            net.minecraft.world.level.block.entity.BarrelBlockEntity barrel = h.getBlockEntity(P.east());
            h.assertTrue(barrel.countItem(AEItems.LOGIC_PROCESSOR_PRINT.asItem()) == 16, "Wrong exported count");
            h.assertTrue(be.stack(3).isEmpty(), "Auto export failed");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void smallerStacksAndFailedCommit(GameTestHelper h) {
        var be = place(h, Tier.NETHERITE, 4);
        var handler = be.itemsFor(Direction.SOUTH);
        var pearls = new ItemStack(Items.ENDER_PEARL, 16);
        h.assertTrue(handler.insertItem(1, pearls, false).isEmpty()
                && handler.insertItem(1, pearls, false).getCount() == 16, "Lower stack limit");
        be.clearContent();
        gold(be, 5);
        for (int i = 4; i < 8; i++) be.setItem(i, AEItems.SPEED_CARD.stack());
        power(be, 12500);
        ticks(be, 12);
        // Model a forced output mutation by an external system immediately before the press closes.
        be.setItem(3, AEItems.LOGIC_PROCESSOR_PRINT.stack(60));
        be.tick();
        h.assertTrue(be.batch() == 0 && be.stack(1).getCount() == 5 && be.stack(3).getCount() == 60,
                "Invalidated batch committed");
        be.setItem(3, ItemStack.EMPTY);
        power(be, 12500);
        ticks(be, 12);
        h.getLevel().destroyBlock(be.getBlockPos(), true);
        h.assertItemEntityCountIs(Items.GOLD_INGOT, P, 2, 5);
        h.assertItemEntityCountIs(AEItems.SPEED_CARD.asItem(), P, 2, 4);
        h.assertItemEntityCountIs(AEItems.LOGIC_PROCESSOR_PRESS.asItem(), P, 2, 1);
        h.assertItemEntityNotPresent(AEItems.LOGIC_PROCESSOR_PRINT.asItem());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void toolbarBuffer(GameTestHelper h) {
        var be = place(h, Tier.NETHERITE, 0);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(be.getBlockPos().getCenter());
        var menu = be.createMenu(1, player.getInventory(), player);
        var handler = be.itemsFor(Direction.SOUTH);
        gold(be, 0);
        h.assertTrue(menu.inputLimit() == 64, "Default input limit");
        for (int n : new int[]{1, 4, 64}) {
            h.assertTrue(menu.clickMenuButton(player, InscriberMenu.BUFFER) && menu.inputLimit() == n,
                    "Toolbar limit " + n);
            handler.insertItem(1, new ItemStack(Items.GOLD_INGOT, 64), false);
            h.assertTrue(be.stack(1).getCount() == n, "Automation limit " + n);
        }
        menu.clickMenuButton(player, InscriberMenu.BUFFER_BACK);
        var restored = reload(h, be);
        h.assertTrue(restored.inputLimit() == 4 && restored.stack(1).getCount() == 64, "Limit changed stored items");
        h.succeed();
    }

    private static CombinedInscriberEntity reload(GameTestHelper h, CombinedInscriberEntity be) {
        var level = h.getLevel();
        var tag = be.saveWithFullMetadata(level.registryAccess());
        var pos = be.getBlockPos();
        var state = be.getBlockState();
        be.onChunkUnloaded();
        level.removeBlockEntity(pos);
        var restored = BlockEntity.loadStatic(pos, state, tag, level.registryAccess());
        level.setBlockEntity(restored);
        return (CombinedInscriberEntity) restored;
    }

    @GameTest(template = "empty")
    public static void metalPressBoundaries(GameTestHelper h) {
        // A three-item partial batch must never lose a paid step on save/load.
        // Give every machine just enough power for that batch from four available inputs.
        for (var tier : Tier.enabled()) {
            if (tier.cardSlots() == 4) continue;
            var be = place(h, tier, tier.cardSlots());
            gold(be, 4);
            int[] costs = switch (tier) {
                case ALLTHEMODIUM -> new int[]{840, 830, 830};
                case VIBRANIUM -> new int[]{1250, 1250};
                case UNOBTAINIUM -> new int[]{2500};
                default -> throw new IllegalArgumentException();
            };
            int pressTicks = 16 >> (tier.cardSlots() - 4);
            for (int cost : costs) {
                // With no initial power, or too little for the next step, progress must pause.
                int progress = be.progress();
                ticks(be, 4);
                h.assertTrue(be.progress() == progress && be.pressStep() == 0, "Unpaid progress " + tier);
                power(be, 3 * cost);
                be.tick();
                h.assertTrue(be.batch() == 3 && be.energy.storedAE() == 0 && be.stack(1).getCount() == 4
                        && !be.canTakeItem(be, 3 + tier.cardSlots(), be.stack(3 + tier.cardSlots())), "Payment/lock " + tier);
                be = reload(h, be);
            }
            h.assertTrue(be.pressStep() == 1, "Expected press start " + tier);
            ticks(be, pressTicks / 2 - 1);
            h.assertTrue(be.stack(1).getCount() == 4 && be.stack(3).isEmpty(), "Early commit " + tier);
            be = reload(h, be);
            be.tick();
            h.assertTrue(be.pressStep() == 9 && be.stack(1).getCount() == 1
                    && ItemStack.matches(be.removeItem(3, 64), AEItems.LOGIC_PROCESSOR_PRINT.stack(3)), "Midpoint " + tier);
            be = reload(h, be);
            ticks(be, pressTicks / 2);
            h.assertTrue(be.batch() == 0 && be.pressStep() == 0 && be.stack(3).isEmpty()
                    && be.stack(1).getCount() == 1 && be.energy.storedAE() == 0, "Duplicate or stalled press " + tier);
            for (int i = 4; i < be.getContainerSize(); i++)
                h.assertTrue(ItemStack.matches(be.stack(i), AEItems.SPEED_CARD.stack()), "Lost card on reload " + tier);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void pauseAndResume(GameTestHelper h) {
        var be = place(h, Tier.NETHERITE, 4);
        gold(be, 64);
        power(be, 1750);
        ticks(be, 10);
        h.assertTrue(be.batch() == 3 && be.progress() == 50 && be.energy.storedAE() == 250, "Affordable lanes");
        h.assertTrue(!be.canTakeItem(be, 1, be.stack(1)) && !be.canPlaceItem(0, AEItems.NAME_PRESS.stack())
                && !be.canTakeItem(be, 4, be.stack(4)), "Missing lock");
        be = reload(h, be);
        power(be, 5750);
        ticks(be, 8);
        h.assertTrue(be.pressStep() == 5 && be.energy.storedAE() == 0, "Charged twice");
        be = reload(h, be);
        ticks(be, 4);
        h.assertTrue(be.stack(1).getCount() == 61 && be.removeItem(3, 64).getCount() == 3, "Press recovery");
        be = reload(h, be);
        ticks(be, 24);
        h.assertTrue(be.stack(3).isEmpty() && be.stack(1).getCount() == 61 && be.energy.storedAE() == 0, "Double commit");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void invalidateAndBreak(GameTestHelper h) {
        var be = place(h, Tier.NETHERITE, 4);
        power(be, 10000);
        gold(be, 2);
        ticks(be, 12);
        be.setItem(1, new ItemStack(Items.IRON_INGOT, 2)); // force a mutation outside the menu
        be.tick();
        h.assertTrue(be.stack(3).isEmpty() && be.batch() == 0 && be.energy.storedAE() == 5000, "Stale press");
        gold(be, 2);
        ticks(be, 13);
        h.getLevel().destroyBlock(be.getBlockPos(), true);
        h.assertItemEntityCountIs(AEItems.LOGIC_PROCESSOR_PRINT.asItem(), P, 2, 2);
        h.assertItemEntityCountIs(AEItems.SPEED_CARD.asItem(), P, 2, 4);
        h.assertItemEntityCountIs(AEItems.LOGIC_PROCESSOR_PRESS.asItem(), P, 2, 1);
        h.assertItemEntityCountIs(Tier.NETHERITE.block().asItem(), P, 2, 1);
        h.succeed();
    }
}
