package dev.ae2compression;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.core.definitions.AEItems;
import appeng.menu.MenuOpener;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.IOPortMenu;
import appeng.menu.implementations.MolecularAssemblerMenu;
import appeng.menu.locator.MenuLocators;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class ExpansionCheck {
    private static final List<Machine> TYPES = List.of(Machine.DRIVE, Machine.ASSEMBLER, Machine.PORT, Machine.WIRELESS, Machine.CHAMBER);
    private static final Tier TOP = Tier.enabled().getLast();
    private static int frame;

    static boolean tick(Minecraft client, BlockPos pos) {
        var server = client.getSingleplayerServer();
        var type = TYPES.get(frame / 40);
        int step = frame++ % 40;
        if (step == 0) server.execute(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            player.closeContainer();
            var world = player.serverLevel();
            world.setBlockAndUpdate(pos, type.block(TOP).defaultBlockState());
            for (var tier : Tier.enabled())
                player.getInventory().setItem(tier.ordinal(), new ItemStack(type.block(tier)));
            var block = world.getBlockEntity(pos);
            if (block instanceof DriveEntity drive) {
                var cells = drive.getInternalInventory();
                for (int i = 0; i < cells.size(); i++)
                    if (i % 5 != 3) cells.setItemDirect(i, (i % 2 == 0 ? AEItems.ITEM_CELL_1K : AEItems.FLUID_CELL_4K).stack());
            } else if (block instanceof ChamberEntity chamber) {
                chamber.getUpgrades().addItems(AEItems.ENERGY_CARD.stack());
                chamber.getUpgrades().addItems(AEItems.SPEED_CARD.stack());
                chamber.getInternalInventory().setItemDirect(0, new ItemStack(net.minecraft.world.item.Items.COAL, 64));
            } else if (block instanceof WirelessAccessPointBlockEntity ap) {
                ap.getInternalInventory().setItemDirect(0, AEItems.WIRELESS_BOOSTER.stack(64));
                ap.getInternalInventory().setItemDirect(Machine.WIRELESS.capacity(TOP)-1, AEItems.WIRELESS_BOOSTER.stack(8));
            } else {
                var upgrades = block instanceof AssemblerEntity a ? a.getUpgrades() : ((PortEntity) block).getUpgrades();
                upgrades.addItems(AEItems.SPEED_CARD.stack(type.cards(TOP) - 1));
            }
        });
        if (step == 9) server.execute(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            var block = player.serverLevel().getBlockEntity(pos);
            var locator = MenuLocators.forBlockEntity(block);
            switch (type) {
                case DRIVE -> ((DriveEntity) block).openMenu(player);
                case ASSEMBLER -> MenuOpener.open(MolecularAssemblerMenu.TYPE, player, locator);
                case PORT -> MenuOpener.open(IOPortMenu.TYPE, player, locator);
                case CHAMBER -> MenuOpener.open(appeng.menu.implementations.VibrationChamberMenu.TYPE, player, locator);
                case WIRELESS -> MenuOpener.open(WirelessRegistry.MENU.get(), player, locator);
                default -> throw new AssertionError();
            }
        });
        if (step == 23 || step == 36) {
            if (!(client.screen instanceof AbstractContainerScreen<?> screen))
                throw new AssertionError("Missing " + type + " screen " + client.screen);
            var menu = screen.getMenu();
            var active = new ArrayList<Slot>();
            for (var slot : menu.slots) {
                if (!slot.isActive()) continue;
                int x = screen.getGuiLeft() + slot.x, y = screen.getGuiTop() + slot.y;
                if (x < 0 || y < 0 || x + 16 > screen.width || y + 16 > screen.height)
                    throw new AssertionError(type + " slot clipped " + slot.index + " " + x + "," + y);
                for (var other : active) if (Math.abs(other.x-slot.x) < 16 && Math.abs(other.y-slot.y) < 16)
                    throw new AssertionError(type + " slots overlap " + other.index + " and " + slot.index);
                active.add(slot);
            }
            if (type == Machine.DRIVE) {
                if (!(menu instanceof DriveMenu drive) || drive.cellSlots().size() != type.capacity(TOP)
                        || drive.page() != (step == 23 ? 0 : 1)) throw new AssertionError("Drive pages");
                if (step == 23) drive.selectPage(1);
            } else if (type == Machine.CHAMBER) {
                if (!(menu instanceof appeng.menu.implementations.VibrationChamberMenu chamber)
                        || chamber.getFuelEfficiency() != Machine.CHAMBER.energy(TOP) * 1.5
                        || chamber.getSlots(SlotSemantics.UPGRADE).size() != 3)
                    throw new AssertionError("Chamber efficiency and card sync");
            } else if (type == Machine.WIRELESS) {
                if (!(menu instanceof WirelessMenu ap) || ap.getRange() <= 5280 || ap.getDrain() <= 0
                        || ap.getSlots(SlotSemantics.STORAGE).stream().filter(Slot::isActive).count() != type.capacity(TOP))
                    throw new AssertionError("Wireless range, drain or slots out of sync");
            } else if (!(menu instanceof appeng.menu.implementations.UpgradeableMenu<?> upgradeable)
                    || upgradeable.getSlots(SlotSemantics.UPGRADE).size() != type.cards(TOP))
                throw new AssertionError(type + " card slots");
            if (step == 23 || type == Machine.DRIVE) {
                try (var shot = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
                    shot.writeToFile(new File("../live-" + type.suffix + (step == 23 ? "" : "-last") + ".png"));
                } catch (IOException e) { throw new RuntimeException(e); }
            }
        }
        return frame == TYPES.size() * 40;
    }
}
