package dev.ae2compression;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.SetStockAmountMenu;
import appeng.menu.locator.MenuLocators;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

final class InterfaceCheck {
    private static final Item[] ITEMS = {
        Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT, Items.REDSTONE, Items.LAPIS_LAZULI,
        Items.DIAMOND, Items.EMERALD, Items.QUARTZ, Items.COAL, Items.ENDER_PEARL, Items.BLAZE_ROD,
        Items.GLOWSTONE_DUST, Items.OBSIDIAN, Items.GLASS, Items.SAND, Items.STONE, Items.OAK_LOG, Items.CHEST,
        Items.PISTON, Items.HOPPER, Items.COMPARATOR, Items.REPEATER, Items.LEVER, Items.RAIL, Items.TORCH,
        Items.CRAFTING_TABLE, Items.FURNACE, Items.PAPER, Items.STRING, Items.LEATHER, Items.CLAY_BALL, Items.SLIME_BALL,
        Items.BONE, Items.GUNPOWDER, Items.FLINT, Items.AMETHYST_SHARD
    };

    private static int frame, original;
    private static final Tier TOP = Tier.enabled().getLast();

    static boolean tick(Minecraft client, BlockPos pos) {
        var server = client.getSingleplayerServer();
        var second = pos.north();
        if (++frame == 1) {
            original = InterfaceLayout.get();
            InterfaceLayout.set(12);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.closeContainer();
                var level = player.serverLevel();
                for (var p : new BlockPos[]{pos, second}) {
                    var tier = p.equals(pos) ? TOP : Tier.GOLD;
                    level.setBlockAndUpdate(p, tier.iface().defaultBlockState());
                    var host = (InterfaceEntity) level.getBlockEntity(p);
                    for (int i = 0; i < host.getConfig().size(); i++) {
                        var key = AEItemKey.of(ITEMS[i]);
                        int amount = Math.min(64 >> (i % 4), ITEMS[i].getDefaultMaxStackSize());
                        host.getConfig().setStack(i, new GenericStack(key, amount));
                        if (i % 7 != 5) host.getStorage().setStack(i,
                                new GenericStack(key, i % 3 == 1 ? amount / 2 : amount));
                    }
                }
                for (var tier : Tier.enabled()) player.getInventory().setItem(tier.ordinal(), tier.iface().asItem().getDefaultInstance());
            });
        }
        if (frame == 15 || frame == 75) {
            var target = frame == 15 ? pos : second;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.closeContainer();
                var host = (InterfaceEntity) player.serverLevel().getBlockEntity(target);
                host.openMenu(player, MenuLocators.forBlockEntity(host));
            });
        }
        if (frame == 32 || frame == 42 || frame == 52) {
            int expected = frame == 32 ? 18 : frame == 42 ? 36 : 12;
            if (InterfaceLayout.get() != expected)
                throw new AssertionError("Layout button missed " + expected + " actual " + InterfaceLayout.get());
        }
        if (frame == 110) {
            if (!(client.player.containerMenu instanceof SetStockAmountMenu amount)
                    || !AEItemKey.of(ITEMS[17]).equals(amount.getWhatToStock()))
                throw new AssertionError("Wrong page or missing amount menu " + client.player.containerMenu);
            amount.confirm(7);
        }
        if (frame == 30 || frame == 40 || frame == 50 || frame == 60 || frame == 90 || frame == 100 || frame == 125) {
            if (!(client.screen instanceof TieredInterfaceScreen screen))
                throw new AssertionError("Expected Interface at " + frame + " got " + client.screen);
            var menu = screen.getMenu();
            int size = menu.pageSize();
            int desired = InterfaceLayout.get();
            if (size != (desired == 36 && screen.height < 294 && menu.capacity() > 24 ? 18 : desired))
                throw new AssertionError("Layout " + size + " out of sync with preference " + desired);
            if (frame == 30 && size != 12 || frame == 90 && (menu.capacity() != 18 || size != InterfaceLayout.get()))
                throw new AssertionError("Lost shared layout " + size + " on frame " + frame);
            var config = menu.getSlots(SlotSemantics.CONFIG);
            var storage = menu.getSlots(SlotSemantics.STORAGE);
            if (config.size() != Math.min(size, menu.capacity() - menu.page() * size) || config.size() != storage.size())
                throw new AssertionError("Missing request pairs");
            var positions = new HashSet<Integer>();
            for (var slot : menu.slots) {
                if (!slot.isActive()) continue;
                int x = screen.getGuiLeft() + slot.x, y = screen.getGuiTop() + slot.y;
                if (x < 0 || y < 0 || x + 16 > screen.width || y + 16 > screen.height || !positions.add(x + y * screen.width))
                    throw new AssertionError("Overlapping or clipped slot " + slot.index + " " + x + "," + y);
            }
            for (int i = 0; i < config.size(); i++) {
                var c = config.get(i);
                var stored = storage.get(i);
                if (c.x != stored.x || c.y + 18 != stored.y || c.getItem().isEmpty())
                    throw new AssertionError("Unpaired request " + i + " at " + frame);
            }
            if (frame <= 50 || frame == 100) {
                try (var shot = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
                    shot.writeToFile(new File("../live-interface-" + menu.capacity() + "-" + size + ".png"));
                } catch (IOException e) { throw new RuntimeException(e); }
            }
            if (frame <= 50) {
                int x = screen.getGuiLeft() - 9, y = screen.getGuiTop() + 33;
                screen.mouseClicked(x, y, 0);
                screen.mouseReleased(x, y, 0);
            }
            if (frame == 60) {
                for (int i = 0; i < 3 && InterfaceLayout.get() != 12; i++) screen.cycleLayout();
                if (InterfaceLayout.get() != 12) throw new AssertionError("Could not select 12");
            }
            if (frame == 90) {
                int x = screen.getGuiLeft() + screen.getXSize() - 36, y = screen.getGuiTop() + 27;
                screen.mouseClicked(x, y, 0);
                screen.mouseReleased(x, y, 0);
            }
            if (frame == 100 && menu.page() != 1) throw new AssertionError("Page arrow missed");
            if (frame == 100) screen.amountButton(5).onPress();
            if (frame == 125) {
                if (size != 12) throw new AssertionError("Lost layout after amount dialog");
                server.execute(() -> {
                    var host = (InterfaceEntity) server.overworld().getBlockEntity(second);
                    if (host.getConfig().getStack(17).amount() != 7 || host.getConfig().getStack(5).amount() == 7)
                        throw new AssertionError("Amount edit changed wrong request");
                    com.mojang.logging.LogUtils.getLogger().info("Verified shared Interface layout and last-page stock edit");
                });
                InterfaceLayout.set(original);
            }
        }
        return frame > 132;
    }
}
