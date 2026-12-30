package dev.ae2compression;

import appeng.core.definitions.AEItems;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Compression.ID)
@PrefixGameTestTemplate(false)
public class MultiplayerTests {
    private static final BlockPos POS = new BlockPos(4, 2, 4);

    // Independent replicas receive the same changes as the vanilla menu synchronizer.
    // No rendering, sockets or client-side prediction in this headless test.
    private record Viewer(Player player, InscriberMenu server, InscriberMenu replica) implements ContainerSynchronizer {
        static Viewer open(GameTestHelper h, CombinedInscriberEntity be, int id) {
            var p = h.makeMockPlayer(GameType.SURVIVAL);
            p.setPos(h.absolutePos(POS).getCenter());
            var server = be.createMenu(id, p.getInventory(), p);
            var replica = new InscriberMenu(id, h.makeMockPlayer(GameType.SURVIVAL).getInventory(),
                    null, be.tier(), true, be.cardSlots(), be.menuCards());
            var viewer = new Viewer(p, server, replica);
            server.setSynchronizer(viewer);
            return viewer;
        }

        private <T> T transmit(StreamCodec<? super RegistryFriendlyByteBuf, T> codec, T message) {
            var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.level().registryAccess());
            try {
                codec.encode(buf, message);
                T decoded = codec.decode(buf);
                if (buf.isReadable()) throw new AssertionError("Unread menu bytes");
                return decoded;
            } finally {
                buf.release();
            }
        }

        @Override public void sendInitialData(AbstractContainerMenu menu, NonNullList<ItemStack> items,
                                             ItemStack carried, int[] data) {
            var packet = transmit(ClientboundContainerSetContentPacket.STREAM_CODEC,
                    new ClientboundContainerSetContentPacket(menu.containerId, menu.incrementStateId(), items, carried));
            replica.initializeContents(packet.getStateId(), packet.getItems(), packet.getCarriedItem());
            for (int i = 0; i < data.length; i++) sendDataChange(menu, i, data[i]);
        }
        @Override public void sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack stack) {
            var packet = transmit(ClientboundContainerSetSlotPacket.STREAM_CODEC,
                    new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), slot, stack));
            replica.setItem(packet.getSlot(), packet.getStateId(), packet.getItem());
        }
        @Override public void sendCarriedChange(AbstractContainerMenu menu, ItemStack stack) {
            var packet = transmit(ClientboundContainerSetSlotPacket.STREAM_CODEC,
                    new ClientboundContainerSetSlotPacket(-1, menu.incrementStateId(), -1, stack));
            replica.setCarried(packet.getItem());
        }
        @Override public void sendDataChange(AbstractContainerMenu menu, int index, int value) {
            var packet = transmit(ClientboundContainerSetDataPacket.STREAM_CODEC,
                    new ClientboundContainerSetDataPacket(menu.containerId, index, value));
            replica.setData(packet.getId(), packet.getValue());
        }
        void shift(int slot) {
            var click = transmit(ServerboundContainerClickPacket.STREAM_CODEC,
                    new ServerboundContainerClickPacket(replica.containerId, replica.getStateId(), slot, 0,
                            ClickType.QUICK_MOVE, replica.getCarried(), Int2ObjectMaps.emptyMap()));
            server.clicked(click.getSlotNum(), click.getButtonNum(), click.getClickType(), player);
        }
        void check(GameTestHelper h) {
            server.broadcastChanges();
            h.assertTrue(server.batch() == replica.batch() && server.progress() == replica.progress()
                    && server.pressStep() == replica.pressStep() && server.autoExport() == replica.autoExport()
                    && server.inputLimit() == replica.inputLimit() && server.separateSides() == replica.separateSides()
                    && server.capacity() == replica.capacity(), "Stale machine data");
            for (int i = 0; i < server.slots.size(); i++)
                h.assertTrue(ItemStack.matches(server.getSlot(i).getItem(), replica.getSlot(i).getItem()),
                        "Stale slot " + i);
        }
    }

    @GameTest(template = "empty")
    public static void competingViewersAndAutomation(GameTestHelper h) {
        h.setBlock(POS, Tier.NETHERITE.block());
        CombinedInscriberEntity be = h.getBlockEntity(POS);
        var a = Viewer.open(h, be, 1);
        var b = Viewer.open(h, be, 2);
        var pipe = be.itemsFor(Direction.EAST);
        a.server.clickMenuButton(a.player, InscriberMenu.SIDES);
        b.server.clickMenuButton(b.player, InscriberMenu.BUFFER);
        a.check(h);
        b.check(h);
        h.assertTrue(be.separateSides() && be.inputLimit() == 1, "Settings lost");
        a.server.clickMenuButton(a.player, InscriberMenu.BUFFER_BACK);
        a.player.getInventory().setItem(9, AEItems.SPEED_CARD.stack(6));
        a.check(h);
        a.shift(4 + be.menuCards());
        h.assertTrue(be.getInstalledUpgrades(AEItems.SPEED_CARD) == 4
                && a.player.getInventory().getItem(9).getCount() == 2, "Card overflow");
        be.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
        h.assertTrue(pipe.insertItem(1, new ItemStack(Items.GOLD_INGOT, 37), false).isEmpty(), "Pipe input");
        be.energy.receiveEnergy(1_000_000, false);
        be.tick();
        a.check(h);
        b.check(h);
        a.shift(1);
        b.shift(4);
        h.assertTrue(be.batch() == 37 && be.stack(1).getCount() == 37 && !be.stack(4).isEmpty(), "Lock bypass");
        for (int i = 0; i < 32 && be.stack(3).isEmpty(); i++) be.tick();
        a.check(h);
        b.check(h);
        var pulled = pipe.extractItem(3, 11, false);
        a.shift(3);
        // Both replicas still show the same 37 prints when the second click arrives.
        b.shift(3);
        b.shift(4);
        a.shift(4);
        a.check(h);
        b.check(h);
        h.assertTrue(ItemStack.matches(pulled, AEItems.LOGIC_PROCESSOR_PRINT.stack(11))
                && a.player.getInventory().countItem(AEItems.LOGIC_PROCESSOR_PRINT.asItem()) == 26
                && b.player.getInventory().countItem(AEItems.LOGIC_PROCESSOR_PRINT.asItem()) == 0
                && be.stack(1).isEmpty() && be.stack(3).isEmpty(), "Lost or duplicated print");
        h.assertTrue(b.player.getInventory().countItem(AEItems.SPEED_CARD.asItem()) == 1
                && be.getInstalledUpgrades(AEItems.SPEED_CARD) == 3, "Stale upgrade count");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void replacedMachineRejectsStaleTransfers(GameTestHelper h) {
        h.setBlock(POS, Tier.NETHERITE.block());
        CombinedInscriberEntity old = h.getBlockEntity(POS);
        var a = Viewer.open(h, old, 1);
        var b = Viewer.open(h, old, 2);
        var power = old.energy;
        var pipe = old.itemsFor(Direction.EAST);
        h.setBlock(POS, Blocks.AIR);
        h.setBlock(POS, Tier.NETHERITE.block());
        h.assertTrue(old.isRemoved() && !a.server.stillValid(a.player)
                && !b.server.clickMenuButton(b.player, InscriberMenu.EXPORT), "Stale menu");
        var gold = new ItemStack(Items.GOLD_INGOT);
        h.assertTrue(!pipe.isItemValid(1, gold) && pipe.insertItem(1, gold, false).getCount() == 1,
                "Removed machine advertised item input");
        h.assertTrue(!power.canReceive() && power.receiveEnergy(500, true) == 0
                && power.receiveEnergy(500, false) == 0, "Removed machine consumed power");
        h.assertTrue(old.getUpgrades().size() == 0, "Removed machine offered card slots");
        h.setBlock(POS, Tier.NETHERITE.charger());
        ChargerEntity charger = h.getBlockEntity(POS);
        var input = charger.getInternalInventory();
        h.setBlock(POS, Blocks.AIR);
        var crystal = AEItems.CERTUS_QUARTZ_CRYSTAL.stack();
        h.assertTrue(!input.isItemValid(0, crystal) && input.insertItem(0, crystal, false).getCount() == 1,
                "Removed charger accepted a crystal");
        h.succeed();
    }
}
