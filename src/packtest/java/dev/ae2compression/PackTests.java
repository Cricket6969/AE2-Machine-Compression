package dev.ae2compression;

import java.util.List;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEBlocks;
import appeng.api.upgrades.Upgrades;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public class PackTests {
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
        var input = CraftingInput.of(3, 3, List.of(q,q,q,p,new ItemStack(Items.COPPER_BLOCK),p,q,q,q));
        h.assertTrue(recipe.matches(input, h.getLevel()), "KubeJS did not replace copper ingots");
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
        var input = CraftingInput.of(3, 3, List.of(q,q,q,q,p,q,q,q,q));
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

    private static CombinedInscriberEntity place(GameTestHelper h, Tier tier) {
        var pos = new BlockPos(4, 2, 4);
        h.setBlock(pos, tier.block());
        CombinedInscriberEntity be = h.getBlockEntity(pos);
        be.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
        be.setItem(1, new ItemStack(Items.GOLD_INGOT, 64));
        return be;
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
