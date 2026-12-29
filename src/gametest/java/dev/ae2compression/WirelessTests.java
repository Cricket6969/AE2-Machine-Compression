package dev.ae2compression;

import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.core.AEConfig;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.menu.SlotSemantics;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public class WirelessTests {
    private static final BlockPos POS = new BlockPos(4, 3, 4);

    @GameTest(template = "empty")
    public static void boosterInventory(GameTestHelper h) {
        var config = AEConfig.instance();
        h.setBlock(POS, AEBlocks.WIRELESS_ACCESS_POINT.block());
        WirelessAccessPointBlockEntity original = h.getBlockEntity(POS);
        h.assertTrue(original.getInternalInventory().size() == 1 && original.getRange() == config.wireless_getMaxRange(0),
                "Original access point changed");
        for (var tier : Tier.enabled()) {
            h.setBlock(POS, tier.wireless());
            WirelessAccessPointBlockEntity host = h.getBlockEntity(POS);
            var inv = (WirelessBoosters) host.getInternalInventory();
            int slots = tier.ordinal()+2;
            int extra = 16 * (1 + tier.ordinal());
            h.assertTrue(inv.activeSlots() == slots && host.getRange() == config.wireless_getMaxRange(0) + extra,
                    "Unboosted range " + tier);
            h.assertFalse(inv.insertItem(0, new ItemStack(Items.DIRT), false).isEmpty(), "Accepted dirt");
            for (int i = 0; i < slots; i++)
                h.assertTrue(inv.insertItem(i, AEItems.WIRELESS_BOOSTER.stack(64), false).isEmpty(), "Booster insertion");
            if (slots < inv.size()) h.assertFalse(inv.insertItem(slots, AEItems.WIRELESS_BOOSTER.stack(), false).isEmpty(),
                    "Booster overflow " + tier);
            h.assertTrue(host.getRange() == extra + config.wireless_getMaxRange(0)
                    + slots * (config.wireless_getMaxRange(64) - config.wireless_getMaxRange(0)), "Boosted range " + tier);
            var lookup = h.getLevel().registryAccess();
            var data = host.saveWithoutMetadata(lookup);
            host.clearContent();
            host.loadWithComponents(data, lookup);
            h.assertTrue(inv.getStackInSlot(slots-1).getCount() == 64, "Wireless reload");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void linkNativeTerminal(GameTestHelper h) {
        h.setBlock(POS, Tier.COPPER.wireless());
        WirelessAccessPointBlockEntity host = h.getBlockEntity(POS);
        var side = host.getGridConnectableSides(host.getOrientation()).iterator().next();
        h.setBlock(POS.relative(side), AEBlocks.CREATIVE_ENERGY_CELL.block());
        var inv = (WirelessBoosters) host.getInternalInventory();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(host.isActive(), "Wireless offline"))
                .thenExecute(() -> {
                    h.assertTrue(host.getGrid().getMachines(WirelessAccessPointBlockEntity.class).contains(host),
                            "Hidden from AE2 wireless terminals");
                    inv.insertItem(1, AEItems.WIRELESS_BOOSTER.stack(8), false);
                    h.assertTrue(host.getMainNode().getNode().getIdlePowerUsage() == inv.drain(), "Idle drain did not change");
                    var menu = new WirelessMenu(1, h.makeMockPlayer(GameType.SURVIVAL).getInventory(), host);
                    menu.getSlots(SlotSemantics.MACHINE_INPUT).getFirst().set(AEItems.WIRELESS_TERMINAL.stack());
                    var terminal = menu.getSlots(SlotSemantics.MACHINE_OUTPUT).getFirst().getItem();
                    h.assertTrue(terminal.is(AEItems.WIRELESS_TERMINAL.asItem())
                            && AEItems.WIRELESS_TERMINAL.asItem().getLinkedGrid(terminal, h.getLevel(), null) == host.getGrid(),
                            "Native wireless terminal did not link");
                }).thenSucceed();
    }
}
