package dev.ae2compression;

import java.util.List;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEBlocks;
import appeng.api.upgrades.Upgrades;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public class PackTests {
    @GameTest(template = "empty")
    public static void configuredTooltips(GameTestHelper h) {
        var t = Tier.COPPER;
        checkStat(h, t.block(), "3");
        checkStat(h, t.provider(), "20");
        checkStat(h, t.iface(), "17");
        checkStat(h, t.drive(), "3");
        checkStat(h, t.charger(), "9");
        checkStat(h, t.growth(), "12");
        checkStat(h, t.processor(), "16");
        checkStat(h, t.chamber(), "120");
        double rate = appeng.core.AEConfig.instance().getCrystalResonanceGeneratorRate() * 11;
        checkStat(h, t.resonance(), java.math.BigDecimal.valueOf(rate).stripTrailingZeros().toPlainString());
        var mode = appeng.core.AEConfig.instance().getChannelMode();
        boolean infinite = mode == appeng.api.networking.pathing.ChannelMode.INFINITE;
        var unlimited = Component.translatable("tooltip.ae2compression.unlimited").getString();
        checkStat(h, NetworkRegistry.controller(t), infinite ? unlimited : Integer.toString(3 * mode.getCableCapacityFactor()));
        checkStat(h, CableRegistry.item(t, true, appeng.api.util.AEColor.RED),
                infinite ? unlimited : Integer.toString(77 * mode.getCableCapacityFactor()));
        h.succeed();
    }

    private static void checkStat(GameTestHelper h, ItemLike item, String expected) {
        var lines = new ItemStack(item).getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.ADVANCED);
        h.assertTrue(lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents text
                && text.getKey().startsWith("tooltip.ae2compression.") && text.getArgs().length == 1
                && text.getArgs()[0] instanceof Component value && value.getString().equals(expected)),
                "Expected " + expected + " for " + item + " in " + lines);
    }

    @GameTest(template = "empty")
    public static void scriptRecipes(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        var lookup = h.getLevel().registryAccess();
        for (var tier : Tier.values()) {
            var key = ResourceLocation.parse("ae2compression:" + tier.id());
            boolean absent = tier == Tier.IRON || tier == Tier.GOLD || tier == Tier.DIAMOND;
            h.assertTrue(manager.byKey(key).isEmpty() == absent, "Recipe condition or removal " + key);
            var extra = manager.byKey(ResourceLocation.parse("kubejs:extra_" + tier.id().replace("_inscriber", ""))).orElseThrow();
            h.assertTrue(extra.value().getResultItem(lookup).is(tier.block().asItem()), "Alternative output " + key);
        }
        var replacement = (ShapedRecipe) manager.byKey(ResourceLocation.parse("ae2compression:vibranium_inscriber")).orElseThrow().value();
        var gem = new ItemStack(Items.EMERALD);
        h.assertTrue(replacement.matches(CraftingInput.of(2, 1, List.of(gem, gem)), h.getLevel())
                && replacement.getResultItem(lookup).is(Tier.VIBRANIUM.block().asItem()), "Same-ID replacement");
        var recipe = (ShapedRecipe) manager.byKey(ResourceLocation.parse("ae2compression:copper_inscriber")).orElseThrow().value();
        var q = new ItemStack(Items.QUARTZ);
        var p = AEBlocks.INSCRIBER.stack();
        var chip = AEItems.LOGIC_PROCESSOR.stack();
        var input = CraftingInput.of(3, 3, List.of(q,chip,q,p,new ItemStack(Items.COPPER_BLOCK),p.copy(),q,chip,q));
        h.assertTrue(recipe.matches(input, h.getLevel()), "KubeJS did not replace copper ingots and processors");
        p.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("saved"));
        h.assertFalse(recipe.matches(input, h.getLevel()), "Strict component protection lost");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void providerConfiguration(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        var key = ResourceLocation.parse("ae2compression:copper_pattern_provider");
        var recipe = (ShapedRecipe) manager.byKey(key).orElseThrow().value();
        var q = new ItemStack(Items.QUARTZ);
        var p = AEBlocks.PATTERN_PROVIDER.stack();
        var input = CraftingInput.of(3, 3, List.of(q,q,q,p,new ItemStack(Items.COPPER_BLOCK),p,q,q,q));
        h.assertTrue(recipe.matches(input, h.getLevel()), "KubeJS did not change provider material");
        p.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("saved"));
        h.assertFalse(recipe.matches(input, h.getLevel()), "Strict provider check lost");
        for (var t : Tier.values()) {
            var id = ResourceLocation.fromNamespaceAndPath(Compression.ID, t.providerId());
            h.assertTrue(manager.byKey(id).isEmpty() == (t == Tier.IRON || t == Tier.GOLD), "Provider recipe " + t);
            var pos = new BlockPos(4, 2, 4);
            h.setBlock(pos, t.provider());
            ProviderEntity be = h.getBlockEntity(pos);
            int size = t == Tier.COPPER ? 20 : t == Tier.DIAMOND ? 252 : t.defaultPatterns;
            h.assertTrue(be.enabled() == (t != Tier.GOLD) && be.getTerminalPatternInventory().size() == size
                    && be.getLogic().getReturnInv().size() == 9, "Provider config " + t);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void interfaceConfiguration(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        var key = ResourceLocation.parse("ae2compression:copper_interface");
        var recipe = (ShapedRecipe) manager.byKey(key).orElseThrow().value();
        var q = new ItemStack(Items.QUARTZ);
        var p = AEBlocks.INTERFACE.stack();
        var input = CraftingInput.of(3, 3, List.of(q,q,q,p,new ItemStack(Items.COPPER_BLOCK),p.copy(),q,q,q));
        h.assertTrue(recipe.matches(input, h.getLevel()), "KubeJS did not change Interface material");
        p.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("saved"));
        h.assertFalse(recipe.matches(input, h.getLevel()), "Strict Interface check lost");
        for (var t : Tier.values()) {
            var id = ResourceLocation.fromNamespaceAndPath(Compression.ID, t.interfaceId());
            h.assertTrue(manager.byKey(id).isEmpty() == (t == Tier.IRON || t == Tier.GOLD), "Interface recipe " + t);
            var pos = new BlockPos(4, 2, 4);
            h.setBlock(pos, t.iface());
            InterfaceEntity be = h.getBlockEntity(pos);
            int size = t == Tier.COPPER ? 17 : t == Tier.DIAMOND ? 36 : t.defaultRequests();
            h.assertTrue(be.enabled() == (t != Tier.IRON) && be.getConfig().size() == size
                    && be.getStorage().size() == size, "Interface config " + t);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void expandedFamilies(GameTestHelper h) {
        var tier = Tier.COPPER;
        var pos = new BlockPos(4, 2, 4);
        var manager = h.getLevel().getRecipeManager();
        var q = new ItemStack(Items.QUARTZ);
        for (var family : Machine.values()) {
            var id = ResourceLocation.fromNamespaceAndPath(Compression.ID, family.id(tier));
            var recipe = (ShapedRecipe) manager.byKey(id).orElseThrow().value();
            var prior = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                    ResourceLocation.parse("ae2:" + family.suffix)));
            h.assertTrue(recipe.matches(CraftingInput.of(3, 3, List.of(q,q,q,prior,new ItemStack(Items.COPPER_BLOCK),prior.copy(),q,q,q)), h.getLevel()),
                    "KubeJS did not modify " + family);
            var iron = ResourceLocation.fromNamespaceAndPath(Compression.ID, family.id(Tier.IRON));
            h.assertTrue(manager.byKey(iron).isEmpty() == (family == Machine.DRIVE || family == Machine.ASSEMBLER),
                    "Machine recipe condition " + family);
        }
        h.setBlock(pos, tier.drive());
        DriveEntity drive = h.getBlockEntity(pos);
        h.assertTrue(drive.getInternalInventory().size() == 3 && !Machine.DRIVE.enabled(Tier.IRON), "Small drive");
        h.setBlock(pos, tier.assembler());
        AssemblerEntity assembler = h.getBlockEntity(pos);
        h.assertTrue(assembler.getUpgrades().size() == 0 && Machine.ASSEMBLER.speed(tier) == 200, "No upgrades");
        h.setBlock(pos, tier.port());
        PortEntity port = h.getBlockEntity(pos);
        h.assertTrue(port.getUpgrades().size() == 32 && port.transferBase(256) == 1280, "Port limits");
        h.setBlock(pos, tier.charger());
        ChargerEntity charger = h.getBlockEntity(pos);
        h.assertTrue(charger.getInternalInventory().getSlotLimit(0) == 9
                && charger.getInternalMaxPower() == 18000 && Machine.CHARGER.speed(tier) == 4, "Charger costs");
        h.setBlock(pos, tier.growth());
        GrowthEntity growth = h.getBlockEntity(pos);
        h.assertTrue(Machine.GROWTH.speed(tier) == 12 && Machine.GROWTH.energy(tier) == 15
                && growth.getInternalMaxPower() == 43210, "Growth overrides");
        h.setBlock(pos, Tier.IRON.growth());
        GrowthEntity expensive = h.getBlockEntity(pos);
        h.assertTrue(expensive.getInternalMaxPower() == 6400000.0 * appeng.core.AEConfig.instance().getGrowthAcceleratorSpeed(),
                "Growth buffer cannot fund a full interval");
        h.setBlock(pos, tier.wireless());
        appeng.blockentity.networking.WirelessAccessPointBlockEntity ap = h.getBlockEntity(pos);
        var boosters = (WirelessBoosters) ap.getInternalInventory();
        h.assertTrue(boosters.activeSlots() == 1 && ap.getRange() == 96 && boosters.drain() == 4, "Wireless balance");
        h.assertTrue(tier.processor().type.getAcceleratorThreads() == 16
                && Tier.IRON.processor().type.getAcceleratorThreads() == 7, "Co-processor thread bounds");
        h.setBlock(pos, tier.cell());
        appeng.blockentity.networking.EnergyCellBlockEntity cell = h.getBlockEntity(pos);
        h.assertTrue(cell.getAEMaxPower() == 1234567 && tier.cell().getChargeRate() == 789, "Cell balance");
        h.setBlock(pos, tier.chamber());
        ChamberEntity chamber = h.getBlockEntity(pos);
        h.assertTrue(chamber.getMaxEnergyRate() == 120 && chamber.getEnergyPerFuelTick() == 8.75, "Chamber balance");
        h.assertTrue(Machine.RESONANCE.speed(tier) == 11, "Resonance balance");
        h.succeed();
    }

    private static CombinedInscriberEntity place(GameTestHelper h, Tier tier) {
        var pos = new BlockPos(4, 2, 4);
        h.setBlock(pos, tier.block());
        CombinedInscriberEntity be = h.getBlockEntity(pos);
        be.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
        be.setItem(1, new ItemStack(Items.GOLD_INGOT, 64));
        return be;
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void channelSettingsAndRecipes(GameTestHelper h) {
        var world = h.getLevel();
        var manager = world.getRecipeManager();
        var t = Tier.COPPER;
        var q = new ItemStack(Items.QUARTZ);
        var c = AEBlocks.CONTROLLER.stack();
        var copper = new ItemStack(Items.COPPER_BLOCK);
        var controller = (ShapedRecipe) manager.byKey(ResourceLocation.parse("ae2compression:copper_controller")).orElseThrow().value();
        h.assertTrue(controller.matches(CraftingInput.of(3,3,List.of(q,q,q,c,copper,c,q,q,q)), world), "Controller cost edit");
        var red = appeng.api.util.AEColor.RED;
        var old = appeng.core.definitions.AEParts.SMART_DENSE_CABLE.stack(red);
        var wire = (ShapedRecipe) manager.byKey(ResourceLocation.parse("ae2compression:copper_red_smart_dense_cable")).orElseThrow().value();
        var input = CraftingInput.of(3,3,List.of(old,old,old,old,new ItemStack(Items.QUARTZ_BLOCK),old,old,old,old));
        h.assertTrue(wire.matches(input, world) && ItemStack.matches(wire.assemble(input, world.registryAccess()),
                new ItemStack(CableRegistry.item(t, true, red), 8)), "Bulk cable cost edit");
        for (String id : List.of("iron_controller", "iron_red_smart_dense_cable", "dye/iron_red_covered_dense_cable",
                "clean/iron_fluix_smart_dense_cable"))
            h.assertTrue(manager.byKey(ResourceLocation.parse("ae2compression:" + id)).isEmpty(), "Should be disabled " + id);

        var p = new BlockPos(2, 3, 4);
        h.setBlock(p, NetworkRegistry.controller(t));
        h.setBlock(p.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        appeng.blockentity.networking.ControllerBlockEntity host = h.getBlockEntity(p);
        var feed = appeng.api.parts.PartHelper.setPart(world, h.absolutePos(p.east()), null, null,
                CableRegistry.item(t, true, red));
        for (int x = 4; x < 8; x++) for (int z = 2; z < 6; z++) {
            var branch = new BlockPos(x, 3, z);
            appeng.api.parts.PartHelper.setPart(world, h.absolutePos(branch), null, null, CableRegistry.item(t, false, red));
            h.setBlock(branch.above(), AEBlocks.DRIVE.block());
        }
        h.succeedWhen(() -> {
            var node = feed.getGridNode();
            h.assertTrue(node != null && node.hasGridBooted() && node.isPowered(), "Network booting");
            var mode = node.getGrid().getPathingService().getChannelMode();
            boolean infinite = mode == appeng.api.networking.pathing.ChannelMode.INFINITE;
            int factor = mode.getCableCapacityFactor();
            h.assertTrue(node.getMaxChannels() == (infinite ? Integer.MAX_VALUE : 77 * factor)
                    && node.getUsedChannels() == (infinite ? 16 : 3 * factor)
                    && host.getMainNode().getNode().getIdlePowerUsage() == 7.5,
                    "Channel settings " + mode + " " + node.getUsedChannels() + "/" + node.getMaxChannels());
        });
    }

    @GameTest(template = "empty")
    public static void largeUpgradePanels(GameTestHelper h) {
        var player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var registry = h.getLevel().registryAccess();
        for (var tier : List.of(Tier.IRON, Tier.NETHERITE, Tier.GOLD, Tier.EMERALD)) {
            var be = place(h, tier);
            var menu = be.createMenu(1, player.getInventory(), player);
            int n = tier.cardSlots();
            h.assertTrue(menu.slots.size() == 40 + n, "Inventory size " + tier);
            int installed = 0;
            do {
                player.getInventory().setItem(9, AEItems.SPEED_CARD.stack(64));
                menu.quickMoveStack(player, 4 + n);
                int added = Math.min(64, n - installed);
                h.assertTrue(player.getInventory().getItem(9).getCount() == 64 - added, "Shift transfer " + tier);
                installed += added;
            } while (installed < n);
            var saved = be.saveWithoutMetadata(registry);
            be.loadWithComponents(saved, registry);
            for (int i = 0; i < n; i++) h.assertTrue(AEItems.SPEED_CARD.is(be.stack(4 + i)), "Reload " + i);
            if (n == 20) {
                var smaller = new CombinedInscriberEntity(be.getBlockPos(), Tier.NETHERITE.block().defaultBlockState());
                smaller.loadWithComponents(saved, registry);
                var recovery = smaller.createMenu(2, player.getInventory(), player);
                h.assertTrue(smaller.cardSlots() == 12 && smaller.menuCards() == 20, "Lost excess cards");
                for (int i = 16; i < 24; i++) {
                    var slot = recovery.getSlot(i);
                    h.assertTrue(!slot.mayPlace(AEItems.SPEED_CARD.stack()) && slot.remove(1).getCount() == 1, "Recovery " + i);
                }
                h.assertTrue(smaller.menuCards() == 12, "Did not contract");
                // Wrenching before manual recovery must also return all eight overflow cards.
                var pos = new BlockPos(4, 2, 6);
                h.setBlock(pos, Tier.NETHERITE.block());
                CombinedInscriberEntity target = h.getBlockEntity(pos);
                target.loadWithComponents(saved, registry);
                var user = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
                user.setPos(target.getBlockPos().getCenter());
                user.setShiftKeyDown(true);
                var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
                user.setItemInHand(hand, AEItems.CERTUS_QUARTZ_WRENCH.stack());
                var hit = new net.minecraft.world.phys.BlockHitResult(user.position(), net.minecraft.core.Direction.UP,
                        target.getBlockPos(), false);
                h.assertTrue(appeng.hooks.WrenchHook.onPlayerUseBlock(user, h.getLevel(), hand, hit).consumesAction()
                        && user.getInventory().countItem(AEItems.SPEED_CARD.asItem()) == 20
                        && h.getBlockState(pos).isAir(), "Wrench lost recovery cards");
            }
            if (n == 12 || n == 20 || n == 252) {
                be.energy.receiveEnergy(Integer.MAX_VALUE, false);
                int ticks = 0;
                for (int cycle = 0; cycle < n; cycle++) {
                    be.setItem(1, new ItemStack(Items.GOLD_INGOT));
                    do { be.tick(); ticks++; } while (be.batch() != 0 && ticks < 1000);
                    h.assertTrue(be.removeItem(3, 64).getCount() == 1, "Wrong output " + n);
                }
                h.assertTrue(ticks == Math.max(21, n) && be.energy.storedAE() == 1000000 - 2500 * n,
                        "Ticks or energy " + n + " ticks=" + ticks + " stored=" + be.energy.storedAE());
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void balancing(GameTestHelper h) {
        var be = place(h, Tier.COPPER);
        h.assertTrue(be.capacity() == 3 && Upgrades.getMaxInstallable(AEItems.SPEED_CARD, Tier.COPPER.block()) == 2,
                "Custom limits");
        h.assertTrue(be.getUpgrades().addItems(AEItems.SPEED_CARD.stack(4)).getCount() == 2, "Card limit");
        be.energy.receiveEnergy(Integer.MAX_VALUE, false);
        h.assertTrue(be.energy.storedAE() == 500000, "Buffer size");
        for (int i = 0; i < 21; i++) be.tick();
        h.assertTrue(be.pressStep() == 1 && be.batch() == 3 && be.energy.storedAE() == 500000 - 3 * 3075, "Custom timing/charge");
        for (int i = 0; i < 4; i++) be.tick();
        h.assertTrue(be.pressStep() == 0 && be.stack(3).getCount() == 3, "Press duration");
        var iron = place(h, Tier.IRON);
        iron.tick();
        h.assertTrue(iron.batch() == 4 && iron.progress() > 0, "Free work");
        var disabled = place(h, Tier.DIAMOND);
        disabled.tick();
        h.assertTrue(disabled.batch() == 0 && disabled.energy.receiveEnergy(10000, false) == 0
                && !disabled.canPlaceItem(1, new ItemStack(Items.GOLD_INGOT)), "Disabled machine");
        var fixed = MachineConfig.of(Tier.EMERALD);
        h.assertTrue(fixed.batch.get() <= 64 && fixed.cards.get() == MachineConfig.MAX_CARDS && fixed.pressTicks.get() == 0
                && fixed.time.get() > 0, "Invalid values not corrected");
        var slow = place(h, Tier.UNOBTAINIUM);
        slow.energy.receiveEnergy(Integer.MAX_VALUE, false);
        for (int i = 0; i < 10100; i++) {
            slow.energy.receiveEnergy(Integer.MAX_VALUE, false);
            slow.tick();
        }
        h.assertTrue(slow.pressStep() == 1 && slow.batch() == 64, "Longest duration");
        h.succeed();
    }
}
