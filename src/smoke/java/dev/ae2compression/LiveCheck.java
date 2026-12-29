package dev.ae2compression;

import appeng.core.definitions.AEItems;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = Compression.ID, value = Dist.CLIENT)
public class LiveCheck {
    private static int stage, ticks, frames;
    private static volatile BlockPos machine;
    private static boolean observedBatch, observedPress;
    private static final boolean JEI = ModList.get().isLoaded("jei");

    static void begin(Minecraft client) {
        client.options.pauseOnLostFocus = false;
        stage = 1;
    }

    @SubscribeEvent public static void onTick(ClientTickEvent.Post event) {
        if (stage == 0) return;
        var client = Minecraft.getInstance();
        if (++ticks > 3200) throw new AssertionError("Live check timeout stage " + stage + " screen " + client.screen
                + " batch " + observedBatch + " press " + observedPress);
        if (stage == 1) {
            stage = 2;
            var settings = new LevelSettings("Inscriber test", GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                    new GameRules(), WorldDataConfiguration.DEFAULT);
            client.createWorldOpenFlows().createFreshLevel("Test-" + System.currentTimeMillis(), settings,
                    new WorldOptions(42L, false, false), access -> access.registryOrThrow(Registries.WORLD_PRESET)
                            .getOrThrow(WorldPresets.FLAT).createWorldDimensions(), client.screen);
            return;
        }
        var server = client.getSingleplayerServer();
        if (client.level == null || client.player == null || server == null || client.player.tickCount < 30) return;
        if (stage == 11) {
            client.getToasts().clear();
            if (CableGallery.capture(client, machine)) finish(client);
            return;
        }
        if (stage == 9) {
            client.getToasts().clear();
            if (InterfaceCheck.tick(client, machine.north().west())) stage = 10;
            return;
        }
        if (stage == 10) {
            client.getToasts().clear();
            if (ExpansionCheck.tick(client, machine.north().west())) {
                if (Tier.enabled().getLast().cardSlots() == 20 && JEI) {
                    stage = 6;
                    frames = 0;
                } else finish(client);
            }
            return;
        }
        if (stage == 8) {
            client.getToasts().clear();
            if (ProviderCheck.tick(client, machine.north())) stage = 9;
            return;
        }
        if (stage == 6) {
            client.getToasts().clear();
            client.options.hideGui = true;
            reviewPanels(client);
            return;
        }
        if (stage == 2) {
            if (JEI && !LiveJei.verify()) return;
            net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(
                    client.level.enabledFeatures(), true, client.level.registryAccess());
            if (Boolean.getBoolean("ae2compression.cableGallery")) {
                machine = client.player.blockPosition();
                stage = 11;
                return;
            }
            var tab = Compression.TAB.get();
            var items = new java.util.ArrayList<net.minecraft.world.item.Item>();
            for (var t : Tier.enabled()) items.add(t.block().asItem());
            for (var t : Tier.enabled()) items.add(t.provider().asItem());
            for (var t : Tier.enabled()) items.add(t.iface().asItem());
            for (var family : Machine.values()) for (var t : Tier.enabled()) items.add(family.block(t).asItem());
            for (var t : Tier.enabled()) items.add(NetworkRegistry.controller(t).asItem());
            var cableItems = new java.util.ArrayList<net.minecraft.world.item.Item>();
            for (var t : Tier.enabled()) for (boolean smart : new boolean[]{true, false}) {
                var fluix = appeng.api.util.AEColor.TRANSPARENT;
                cableItems.add(CableRegistry.item(t, smart, fluix));
                for (var color : appeng.api.util.AEColor.values())
                    if (color != fluix) cableItems.add(CableRegistry.item(t, smart, color));
            }
            var cables = Compression.CABLES.get();
            if (!cables.getDisplayItems().stream().map(ItemStack::getItem).toList().equals(cableItems))
                throw new AssertionError("Cable Creative tab contents");
            LogUtils.getLogger().info("Verified cable tab with {} variants", cableItems.size());
            if (!tab.getIconItem().is(Tier.NETHERITE.block().asItem())
                    || !tab.getDisplayName().getString().equals("AE2 Machine Compression")
                    || !tab.getDisplayItems().stream().map(ItemStack::getItem).toList().equals(items))
                throw new AssertionError("Wrong Creative tab icon, title or tier order");
            LogUtils.getLogger().info("Verified Creative tab with {} machines", tab.getDisplayItems().size());
            var renderer = client.getItemRenderer();
            var icon = renderer.getModel(tab.getIconItem(), client.level, client.player, 0).getParticleIcon().contents().name();
            var ordinary = renderer.getModel(new ItemStack(Tier.NETHERITE.block()), client.level, client.player, 0)
                    .getParticleIcon().contents().name();
            if (!icon.toString().equals("ae2compression:item/tier_stack") || icon.equals(ordinary))
                throw new AssertionError("Unexpected tab or machine icon " + icon + " / " + ordinary);
            var screen = new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(
                    client.player, client.level.enabledFeatures(), true);
            client.setScreen(screen);
            clickTab(screen, tab);
            stage = 7;
            frames = 0;
            return;
        }
        if (stage == 7) {
            client.getToasts().clear();
            if (++frames < 15) return;
            try (var shot = net.minecraft.client.Screenshot.takeScreenshot(client.getMainRenderTarget())) {
                shot.writeToFile(new java.io.File("../tier-stack-creative.png"));
            } catch (java.io.IOException e) { throw new RuntimeException(e); }
            clickTab((net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) client.screen, Compression.CABLES.get());
            frames = 0;
            stage = 12;
            return;
        }
        if (stage == 12) {
            client.getToasts().clear();
            if (++frames < 15) return;
            try (var shot = net.minecraft.client.Screenshot.takeScreenshot(client.getMainRenderTarget())) {
                shot.writeToFile(new java.io.File("../cables-creative.png"));
            } catch (java.io.IOException e) { throw new RuntimeException(e); }
            client.setScreen(null);
            LogUtils.getLogger().info("Verified Tier Stack tab icon and separate Netherite item model");
            frames = 0;
            stage = 3;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var level = player.serverLevel();
                var pos = player.blockPosition().south(3);
                int width = Tier.enabled().size();
                double distance = width * 0.475;
                float pitch = (float) Math.toDegrees(Math.atan(1.12 / (distance + 0.5)));
                player.teleportTo(level, pos.getX() + width * 0.5, pos.getY(), pos.getZ() - distance, 0, pitch);
                for (Tier tier : Tier.enabled())
                    level.setBlockAndUpdate(pos.east(width - 1 - tier.ordinal()), tier.block().defaultBlockState());
                var be = (CombinedInscriberEntity) level.getBlockEntity(pos);
                be.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
                be.setItem(1, new ItemStack(Items.GOLD_INGOT, 37));
                be.setAutoExport(true);
                machine = pos;
                // Outside simulation distance, load a disposable chunk with a short-lived ticket.
                remote = new BlockPos(1030, -59, 1030);
                for (int i = 0; i < 2; i++) {
                    var p = remote.east(i * 2);
                    level.setBlockAndUpdate(p, Tier.NETHERITE.block().defaultBlockState());
                    var test = (CombinedInscriberEntity) level.getBlockEntity(p);
                    test.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
                    test.setItem(1, new ItemStack(Items.GOLD_INGOT, 3));
                    for (int j = 4; j < 8; j++) test.setItem(j, AEItems.SPEED_CARD.stack());
                    test.energy.receiveEnergy(100000, false);
                    for (int j = 0; j < 10 + i * 4; j++) test.tick();
                    if (i == 1 && test.removeItem(3, 64).getCount() != 3) throw new AssertionError("Setup failed");
                    saved[i] = test;
                }
            });
        }
        if (machine == null || !(client.level.getBlockEntity(machine) instanceof CombinedInscriberEntity be)) return;
        if (stage == 3 && be.stack(1).getCount() == 37) {
            client.options.hideGui = true;
            if (++frames < 55) return;
            try (var shot = net.minecraft.client.Screenshot.takeScreenshot(client.getMainRenderTarget())) {
                shot.writeToFile(new java.io.File("../machines.png"));
                if (Tier.enabled().size() == 9) shot.writeToFile(new java.io.File("../machines-atm.png"));
            } catch (java.io.IOException e) { throw new RuntimeException(e); }
            client.options.hideGui = false;
            stage = 4;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var real = (CombinedInscriberEntity) player.serverLevel().getBlockEntity(machine);
                for (int i = 1; i < Tier.enabled().size(); i++) player.serverLevel().removeBlock(machine.east(i), false);
                player.openMenu(real, real::writeMenuData);
                real.energy.receiveEnergy(Integer.MAX_VALUE, false);
            });
        }
        if (stage == 5 && client.screen instanceof InscriberScreen screen) {
            var menu = screen.getMenu();
            if (menu.getSlot(3).getItem().getCount() != 64 || be.stack(3).getCount() != 64 || menu.batch() != 0) return;
            for (int i = 4; i < 4 + menu.tier().cardSlots(); i++) {
                if (!AEItems.SPEED_CARD.is(menu.getSlot(i).getItem()) || !AEItems.SPEED_CARD.is(be.stack(i))) throw new AssertionError("Missing card " + i);
            }
            LogUtils.getLogger().info("Verified fully upgraded {} and synchronized result", menu.tier());
            stage = 8;
            return;
        }
        if (stage == 4 && client.screen instanceof InscriberScreen screen) {
            var menu = screen.getMenu();
            Tier expected = Tier.enabled().getLast();
            if (menu.tier() != expected || menu.slots.size() != 40 + expected.cardSlots())
                throw new AssertionError("Server/client tier mismatch " + menu.tier() + " vs " + expected);
            if (menu.capacity() == 64 && menu.batch() == 37 && menu.progress() > 0 && menu.autoExport()
                    && menu.getSlot(1).getItem().getCount() == 37) observedBatch = true;
            if (be.pressStep() > 0 && menu.pressStep() > 0) observedPress = true;
            if (menu.getSlot(3).getItem().getCount() == 37 && be.stack(3).getCount() == 37
                    && be.stack(1).isEmpty() && menu.batch() == 0 && observedBatch && observedPress) {
                if (!chunkVerified) return;
                // Follow the long sync test with a fully upgraded run. A one-tick processing
                // phase can finish between packets, so check the final items on both views.
                stage = 5;
                server.execute(() -> {
                    var real = (CombinedInscriberEntity) server.overworld().getBlockEntity(machine);
                    var player = server.getPlayerList().getPlayers().getFirst();
                    var hand = InteractionHand.MAIN_HAND;
                    player.setItemInHand(hand, AEItems.SPEED_CARD.stack(expected.cardSlots() + 2));
                    player.setShiftKeyDown(true);
                    var hit = new BlockHitResult(machine.getCenter(), Direction.NORTH, machine, false);
                    var result = player.gameMode.useItemOn(player, player.serverLevel(), player.getItemInHand(hand), hand, hit);
                    player.setShiftKeyDown(false);
                    if (!result.consumesAction() || player.getItemInHand(hand).getCount() != 2)
                        throw new AssertionError("Sneak interaction or remainder failed " + result);
                    real.setItem(1, new ItemStack(Items.GOLD_INGOT, 27));
                });
            }
        }
    }

    private static final Tier[] REVIEW = {Tier.NETHERITE, Tier.EMERALD, Tier.DIAMOND, Tier.GOLD,
            Tier.UNOBTAINIUM, Tier.ALLTHEMODIUM, Tier.COPPER, Tier.IRON, Tier.VIBRANIUM};
    private static int reviewIndex;
    private static boolean tooltip;
    private static int moveStep;

    private static void reviewPanels(Minecraft client) {
        if (reviewIndex == REVIEW.length) {
            if (Showcase.capture(client, machine)) stage = 11;
            return;
        }
        Tier tier = REVIEW[reviewIndex];
        int n = tier.cardSlots();
        if (frames == 0) {
            frames = 1;
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.closeContainer();
                var level = player.serverLevel();
                ((CombinedInscriberEntity) level.getBlockEntity(machine)).clearContent();
                level.setBlockAndUpdate(machine, tier.block().defaultBlockState());
                var real = (CombinedInscriberEntity) level.getBlockEntity(machine);
                real.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
                real.setItem(1, new ItemStack(Items.GOLD_INGOT, 32));
                real.setItem(3, AEItems.LOGIC_PROCESSOR_PRINT.stack(16));
                for (int i = 0; i < n; i++)
                    if (i % 8 < 2 || i == n - 1) real.setItem(4 + i, AEItems.SPEED_CARD.stack());
                for (int i = 0; i < 9; i++) player.getInventory().setItem(i, new ItemStack(Tier.enabled().get(i).block()));
                player.getInventory().setItem(9, AEItems.SPEED_CARD.stack(32));
                player.openMenu(real, real::writeMenuData);
            });
            return;
        }
        if (!(client.screen instanceof InscriberScreen screen) || screen.getMenu().tier() != tier
                || screen.getMenu().getSlot(3).getItem().getCount() != 16 || ++frames < 12) return;
        var menu = screen.getMenu();
        if (menu.shownCards() != n || menu.getSlot(4 + n).getItem().getCount() != 32)
            throw new AssertionError("Wrong player inventory offset " + n);
        for (int i = 0; i < n; i++) {
            var slot = menu.getSlot(4 + i);
            if (!slot.isActive() && n == 252) continue;
            int x = screen.getGuiLeft() + slot.x, y = screen.getGuiTop() + slot.y;
            if (!slot.isActive() || x + 16 >= screen.width || y + 16 >= screen.height
                    || screen.extraAreas().stream().noneMatch(r -> r.contains(x, y) && r.contains(x + 15, y + 15)))
                throw new AssertionError("JEI exclusion or bounds failed " + n + " slot " + i);
        }
        if (n == 20 && moveStep != 0) {
            var synced = (CombinedInscriberEntity) client.level.getBlockEntity(machine);
            if (frames > 80) throw new AssertionError("Move " + moveStep + " slot 23 " + synced.stack(23)
                    + " slot 22 " + synced.stack(22) + " cursor " + menu.getCarried());
            if (moveStep == 1) {
                if (!synced.stack(23).isEmpty() || !AEItems.SPEED_CARD.is(menu.getCarried())) return;
                client.gameMode.handleInventoryMouseClick(menu.containerId, 22, 0,
                        net.minecraft.world.inventory.ClickType.PICKUP, client.player);
                moveStep = 2;
                return;
            }
            if (!AEItems.SPEED_CARD.is(synced.stack(22)) || !menu.getCarried().isEmpty()) return;
            LogUtils.getLogger().info("Verified third-column removal and reinsertion with server sync");
            reviewIndex++;
            frames = 0;
            return;
        }
        try (var shot = net.minecraft.client.Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            shot.writeToFile(new java.io.File("../panel-" + n + (tooltip ? "-tooltip" : "") + ".png"));
        } catch (java.io.IOException e) { throw new RuntimeException(e); }
        if (n == 20 && !tooltip) { tooltip = true; frames = 5; return; }
        tooltip = false;
        LogUtils.getLogger().info("Verified live panel with {} card slots", n);
        if (n == 20) {
            client.gameMode.handleInventoryMouseClick(menu.containerId, 23, 0,
                    net.minecraft.world.inventory.ClickType.PICKUP, client.player);
            moveStep = 1;
            return;
        }
        if (n == 252 && !menu.getSlot(255).isActive()) {
            var forward = screen.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.Button b
                    && b.getMessage().getString().equals(">")).findFirst().orElseThrow();
            for (int i = 0; i < 32 && !menu.getSlot(255).isActive(); i++)
                ((net.minecraft.client.gui.components.Button) forward).onPress();
            var last = menu.getSlot(255);
            if (!last.isActive() || menu.getSlot(4).isActive() || !AEItems.SPEED_CARD.is(last.getItem())
                    || screen.getGuiLeft() + last.x + 16 > screen.width)
                throw new AssertionError("Page navigation or last card failed");
            LogUtils.getLogger().info("Verified page navigation to card 252");
        }
        reviewIndex++;
        frames = 0;
    }

    // Exercise vanilla hover handling with a simulated pointer. Leave the user's OS cursor alone.
    @SubscribeEvent public static void hover(net.neoforged.neoforge.client.event.ScreenEvent.Render.Pre event) {
        if (stage == 10 && event.getScreen() instanceof appeng.client.gui.AEBaseScreen<?> expanded) {
            event.setCanceled(true);
            expanded.render(event.getGuiGraphics(), 0, 0, 0);
            return;
        }
        if (event.getScreen() instanceof TieredInterfaceScreen preview) {
            event.setCanceled(true);
            preview.render(event.getGuiGraphics(), 0, 0, 0);
            return;
        }
        if (event.getScreen() instanceof ProviderScreen provider) {
            event.setCanceled(true);
            provider.render(event.getGuiGraphics(), 0, 0, 0);
            return;
        }
        if (!tooltip || !(event.getScreen() instanceof InscriberScreen screen)) return;
        var slot = screen.getMenu().getSlot(23);
        event.setCanceled(true);
        screen.render(event.getGuiGraphics(), screen.getGuiLeft() + slot.x + 8, screen.getGuiTop() + slot.y + 8, 0);
    }

    private static void clickTab(net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen screen,
                                 net.minecraft.world.item.CreativeModeTab tab) {
        for (int i = 0; i < 10 && !screen.getCurrentPage().getVisibleTabs().contains(tab); i++) {
            var button = screen.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.Button b
                    && b.getMessage().getString().equals(">")).findFirst().orElseThrow();
            ((net.minecraft.client.gui.components.Button) button).onPress();
        }
        var page = screen.getCurrentPage();
        if (!page.getVisibleTabs().contains(tab)) throw new AssertionError("Missing Creative tab");
        int x = screen.getGuiLeft() + 27 * page.getColumn(tab) + 13;
        int y = screen.getGuiTop() + (page.isTop(tab) ? -16 : screen.getYSize() + 12);
        screen.mouseClicked(x, y, 0);
        screen.mouseReleased(x, y, 0);
    }

    private static void finish(Minecraft client) {
        stage = 0;
        LogUtils.getLogger().info("AE2 Compression client checks passed (JEI {}, integrated world, menu and press sync)", JEI);
        client.stop();
    }

    private static BlockPos remote;
    private static final CombinedInscriberEntity[] saved = new CombinedInscriberEntity[2];
    private static volatile boolean chunkVerified;

    @SubscribeEvent public static void verifyReload(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        if (remote == null || chunkVerified || saved[0] == null || !saved[0].isRemoved()) return;
        var level = event.getServer().overworld();
        if (level.hasChunkAt(remote)) return;
        level.getChunkAt(remote);
        for (int i = 0; i < 2; i++) {
            var restored = (CombinedInscriberEntity) level.getBlockEntity(remote.east(i * 2));
            if (restored == null || restored == saved[i] || restored.pressStep() != 6 + i * 4)
                throw new AssertionError("Unexpected reloaded press " + i);
            for (int j = 0; j < 24; j++) restored.tick();
            if (restored.energy.storedAE() != saved[i].energy.storedAE() || !restored.stack(1).isEmpty()
                    || restored.stack(3).getCount() != (i == 0 ? 3 : 0) || restored.batch() != 0)
                throw new AssertionError("Incorrect inventory or energy after unloading");
        }
        LogUtils.getLogger().info("Verified actual chunk unload and reload on both sides of press commit");
        chunkVerified = true;
    }
}
