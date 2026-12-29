package dev.ae2compression;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.util.AEColor;
import appeng.client.gui.me.patternaccess.PatternAccessTermScreen;
import appeng.client.gui.me.patternaccess.PatternContainerRecord;
import appeng.client.gui.widgets.IconButton;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEParts;
import appeng.menu.SlotSemantics;
import appeng.menu.locator.MenuLocators;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class ProviderCheck {
    private static int frame;
    private static boolean moved, opened;
    private static final Tier TIER = Tier.enabled().getLast();

    static boolean tick(Minecraft client, BlockPos pos) {
        var server = client.getSingleplayerServer();
        int n = ProviderConfig.of(TIER).slots.getAsInt();
        if (frame++ == 0) {
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.closeContainer();
                var level = player.serverLevel();
                level.setBlockAndUpdate(pos, TIER.provider().defaultBlockState());
                var provider = (ProviderEntity) level.getBlockEntity(pos);
                var patterns = provider.getLogic().getPatternInv();
                for (int i = 0; i < n; i++) {
                    var input = new GenericStack(AEItemKey.of(Items.GOLD_INGOT), i + 1);
                    var output = new GenericStack(AEItemKey.of(i < 72 ? Items.GOLD_NUGGET : Items.IRON_NUGGET), (i + 1) * 9L);
                    patterns.setItemDirect(i, PatternDetailsHelper.encodeProcessingPattern(List.of(input), List.of(output)));
                }
                provider.getLogic().getReturnInv().setStack(8, new GenericStack(AEItemKey.of(Items.DIAMOND), 8));
                for (var t : Tier.enabled()) player.getInventory().setItem(t.ordinal(), new ItemStack(t.provider()));
                level.setBlockAndUpdate(pos.east(), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                var host = PartHelper.placePartHost(player, level, pos.above());
                host.addPart(AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT), null, player);
                host.addPart(AEParts.PATTERN_ACCESS_TERMINAL.get(), Direction.NORTH, player);
            });
        }
        if (frame == 20) server.execute(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            var provider = (ProviderEntity) player.serverLevel().getBlockEntity(pos);
            provider.openMenu(player, MenuLocators.forBlockEntity(provider));
        });
        if (frame > 200) throw new AssertionError("Provider smoke stalled " + client.screen);
        if (client.screen instanceof ProviderScreen screen && frame >= 35 && !opened) {
            var menu = screen.getMenu();
            if (menu.patternSlots().size() != n || menu.getReturnInv().size() != 9 || menu.pages() != Math.ceilDiv(n, 72))
                throw new AssertionError("Provider capacity mismatch");
            var visible = menu.getSlots(SlotSemantics.ENCODED_PATTERN);
            if (visible.size() != Math.min(72, n - menu.page() * 72))
                throw new AssertionError("Wrong number of visible patterns");
            var boxes = new java.util.ArrayList<net.minecraft.client.renderer.Rect2i>();
            for (var slot : menu.slots) {
                if (!slot.isActive()) continue;
                int left = screen.getGuiLeft() + slot.x, top = screen.getGuiTop() + slot.y;
                var box = new net.minecraft.client.renderer.Rect2i(left, top, 16, 16);
                if (left < 0 || top < 0 || left + 16 > screen.width || top + 16 > screen.height
                        || boxes.stream().anyMatch(old -> Math.abs(old.getX() - left) < 16
                                && Math.abs(old.getY() - top) < 16))
                    throw new AssertionError("Overlapping or clipped slot " + slot.index + " at " + left + "," + top);
                boxes.add(box);
            }
            if (boxes.size() != visible.size() + 9 + 36) throw new AssertionError("Missing slots " + boxes.size());
            if (!moved) {
                capture(client, "provider-first");
                var next = screen.children().stream().filter(c -> c instanceof IconButton b
                        && b.getMessage().equals(Component.translatable("spectatorMenu.next_page"))).findFirst().orElseThrow();
                ((IconButton) next).onPress();
                if (menu.page() != 1) throw new AssertionError("Navigation failed");
                // Allow the intermediate page to render with both navigation arrows.
                moved = true;
                return false;
            }
            if (frame == 40) {
                capture(client, "provider-middle");
                menu.selectPage(menu.pages() - 1);
            }
            if (frame == 50) server.execute(() -> {
                var remote = (ProviderMenu) server.getPlayerList().getPlayers().getFirst().containerMenu;
                if (remote.getCarried().isEmpty() || !remote.patternSlots().getLast().getItem().isEmpty())
                    throw new AssertionError("Server pickup failed on page " + remote.page());
            });
            if (frame != 45 && frame != 55) return false;
            var last = menu.patternSlots().getLast();
            if ((menu.pages() > 1 && menu.patternSlots().getFirst().isActive()) || !last.isActive() || last.getItem().isEmpty() != (frame == 55)
                    || menu.getSlots(SlotSemantics.ENCODED_PATTERN).getLast() != last)
                throw new AssertionError("Last page visibility");
            if (frame == 45) capture(client, "provider-last");
            int x = screen.getGuiLeft() + last.x + 8, y = screen.getGuiTop() + last.y + 8;
            screen.mouseClicked(x, y, 0);
            screen.mouseReleased(x, y, 0);
            if (frame == 45) {
                if (menu.getCarried().isEmpty() || !last.getItem().isEmpty()) throw new AssertionError("Pickup failed");
            } else {
                if (!menu.getCarried().isEmpty() || last.getItem().isEmpty()) throw new AssertionError("Insertion failed");
                server.execute(() -> {
                    var provider = (ProviderEntity) server.overworld().getBlockEntity(pos);
                    provider.getConfigManager().putSetting(appeng.api.config.Settings.LOCK_CRAFTING_MODE,
                            appeng.api.config.LockCraftingMode.LOCK_WHILE_LOW);
                });
                opened = true;
            }
        }
        if (opened && frame == 64 && client.screen instanceof ProviderScreen screen) {
            if (screen.getMenu().getLockCraftingMode() != appeng.api.config.LockCraftingMode.LOCK_WHILE_LOW)
                throw new AssertionError("Crafting lock did not synchronize");
            capture(client, "provider-lock");
        }
        if (opened && frame == 65) server.execute(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            if (!(player.containerMenu instanceof ProviderMenu menu) || menu.page() != menu.pages() - 1
                    || !menu.getCarried().isEmpty() || menu.patternSlots().getLast().getItem().isEmpty())
                throw new AssertionError("Server page mismatch");
            player.closeContainer();
            var terminal = PartHelper.getPart(AEParts.PATTERN_ACCESS_TERMINAL.get(),
                    player.serverLevel(), pos.above(), Direction.NORTH);
            terminal.onUseWithoutItem(player, pos.above().getCenter());
        });
        if (frame < 75 || !(client.screen instanceof PatternAccessTermScreen<?> screen)) return false;
        try {
            var field = PatternAccessTermScreen.class.getDeclaredField("byId");
            field.setAccessible(true);
            var records = (Map<?, ?>) field.get(screen);
            if (records.isEmpty()) return false;
            var inventory = ((PatternContainerRecord) records.values().iterator().next()).getInventory();
            if (inventory.size() != n) throw new AssertionError("Wrong remote size");
            for (int i = 0; i < n; i++) if (inventory.getStackInSlot(i).isEmpty()) return false;
            capture(client, "provider-terminal");
            LogUtils.getLogger().info("Verified all {} patterns through the native Pattern Access Terminal", n);
            return true;
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static void capture(Minecraft client, String name) {
        try (var shot = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            shot.writeToFile(new File("../" + name + "-" + ProviderConfig.of(TIER).slots.getAsInt() + ".png"));
        } catch (IOException e) { throw new RuntimeException(e); }
    }
}
