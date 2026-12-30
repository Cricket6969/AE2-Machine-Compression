package dev.ae2compression;

import java.io.File;
import java.io.IOException;

import appeng.core.definitions.AEItems;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;

import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** First stage before the integrated world starts. All menu data and stacks are sample values. */
@EventBusSubscriber(modid = Compression.ID, value = Dist.CLIENT)
public final class Smoke {
    private static int frame;

    @SubscribeEvent public static void onRender(ScreenEvent.Render.Post event) {
        var client = Minecraft.getInstance();
        if (client.getOverlay() != null || client.screen == null || frame >= Tier.enabled().size()) return;
        var tier = Tier.enabled().get(frame++);
        checkAssets(client, tier);
        preview(client, event.getGuiGraphics(), tier);
        if (frame == Tier.enabled().size()) {
            var id = ResourceLocation.fromNamespaceAndPath(Compression.ID, "block/moving_platen");
            checkModel(client, client.getModelManager().getModel(ModelResourceLocation.standalone(id)), id);
            LiveCheck.begin(client);
        }
    }

    private static void checkModel(Minecraft client, BakedModel model, ResourceLocation id) {
        if (model == client.getModelManager().getMissingModel()
                || !model.getParticleIcon(ModelData.EMPTY).contents().name().equals(id.getPath().equals("block/moving_platen") ? ResourceLocation.parse("ae2:block/inscriber_inside") : id.withPrefix("block/")))
            throw new AssertionError("Missing model or texture for " + id);
    }

    private static void checkAssets(Minecraft client, Tier tier) {
        var id = ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.id());
        for (var state : tier.block().getStateDefinition().getPossibleStates())
            checkModel(client, client.getBlockRenderer().getBlockModel(state), id);
        checkModel(client, client.getModelManager().getModel(new ModelResourceLocation(id, "inventory")), id);

        var controller = ResourceLocation.fromNamespaceAndPath(Compression.ID, NetworkRegistry.controllerId(tier));
        checkModel(client, client.getModelManager().getModel(new ModelResourceLocation(controller, "inventory")), controller);
        for (var state : NetworkRegistry.controller(tier).getStateDefinition().getPossibleStates())
            checkModel(client, client.getBlockRenderer().getBlockModel(state), controller);
        for (var color : appeng.api.util.AEColor.values()) for (boolean smart : new boolean[]{true, false}) {
            var stack = new ItemStack(CableRegistry.item(tier, smart, color));
            var model = client.getItemRenderer().getModel(stack, null, null, 0);
            if (model == client.getModelManager().getMissingModel()
                    || model.getParticleIcon(ModelData.EMPTY).contents().name().getPath().contains("missingno")
                    || stack.getHoverName().getString().startsWith("item."))
                throw new AssertionError("Missing cable model, sprite or translation " + stack);
        }
        var provider = ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.providerId());
        for (var state : tier.provider().getStateDefinition().getPossibleStates())
            checkModel(client, client.getBlockRenderer().getBlockModel(state), provider);
        checkModel(client, client.getModelManager().getModel(new ModelResourceLocation(provider, "inventory")), provider);
        var iface = ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.interfaceId());
        for (var state : tier.iface().getStateDefinition().getPossibleStates())
            checkModel(client, client.getBlockRenderer().getBlockModel(state), iface);
        checkModel(client, client.getModelManager().getModel(new ModelResourceLocation(iface, "inventory")), iface);
        for (var machine : Machine.values()) {
            var key = ResourceLocation.fromNamespaceAndPath(Compression.ID, machine.id(tier));
            var block = machine.block(tier);
            for (var state : block.getStateDefinition().getPossibleStates()) {
                var baked = client.getBlockRenderer().getBlockModel(state);
                if (state.getBlock() instanceof ProcessorBlock && state.getValue(appeng.block.crafting.AbstractCraftingUnitBlock.FORMED)
                        && !(baked instanceof appeng.client.render.crafting.LightBakedModel))
                    throw new AssertionError("Missing connected crafting model " + state);
                if (baked == client.getModelManager().getMissingModel()
                        || baked.getParticleIcon(ModelData.EMPTY).contents().name().getPath().contains("missingno"))
                    throw new AssertionError("Missing world model " + state);
            }
            checkModel(client, client.getModelManager().getModel(new ModelResourceLocation(key, "inventory")), key);
            if (machine == Machine.CELL) {
                var cell = (appeng.block.networking.EnergyCellBlockItem) block.asItem();
                var charged = new ItemStack(cell);
                cell.injectAEPower(charged, cell.getAEMaxPower(charged), appeng.api.config.Actionable.MODULATE);
                checkModel(client, client.getItemRenderer().getModel(charged, null, null, 0), key.withSuffix("_4"));
            }
        }
        var stack = new ItemStack(tier.block());
        var lines = stack.getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.NORMAL);
        if (lines.size() < 2 || !lines.get(1).getString().equals("Max operations per batch · " + MachineConfig.of(tier).batch.getAsInt())
                || lines.stream().anyMatch(line -> line.getString().contains("Acceleration Cards"))
                || stack.getHoverName().getString().startsWith("block."))
            throw new AssertionError("Unexpected tooltip for " + id + " " + lines);
    }

    private static void preview(Minecraft client, GuiGraphics graphics, Tier tier) {
        var inv = new Inventory(null);
        int start = (9 - Tier.enabled().size()) / 2;
        for (var item : Tier.enabled()) inv.setItem(start + item.ordinal(), new ItemStack(item.block()));
        var menu = new InscriberMenu(1, inv, null, tier, true, tier.cardSlots(), tier.cardSlots());
        int slots = 4 + tier.cardSlots();
        if (menu.slots.size() != slots + 36 || menu.getSlot(slots).container != inv)
            throw new AssertionError("Wrong inventory offset for " + tier);
        int n = Math.min(tier.capacity(), 37);
        menu.getSlot(0).set(AEItems.LOGIC_PROCESSOR_PRINT.stack(n));
        menu.getSlot(1).set(new ItemStack(Items.REDSTONE, n));
        menu.getSlot(2).set(AEItems.SILICON_PRINT.stack(n));
        menu.getSlot(3).set(AEItems.LOGIC_PROCESSOR.stack(64 - n));
        for (int i = 4; i < slots; i++) {
            var slot = menu.getSlot(i);
            if (!slot.mayPlace(AEItems.SPEED_CARD.stack()) || slot.mayPlace(AEItems.CAPACITY_CARD.stack())
                    || slot.getMaxStackSize() != 1) throw new AssertionError("Card slot " + i);
            slot.set(AEItems.SPEED_CARD.stack());
        }

        int[] values = { tier.capacity(), n, 150, tier == Tier.COPPER ? 8 : 0, 0, 1 };
        for (int i = 0; i < values.length; i++) menu.setData(i, values[i]);
        if (menu.batch() != n || menu.capacity() != tier.capacity() || menu.progress() != 150
                || menu.pressStep() != values[3] || menu.autoExport() || !menu.separateSides())
            throw new AssertionError("Menu field mismatch");
        if (slots > 4 && menu.getSlot(4).mayPlace(AEItems.SPEED_CARD.stack()) || menu.getSlot(0).mayPickup(null))
            throw new AssertionError("Active batch did not lock");

        if (tier == Tier.COPPER) {
            menu.getSlot(0).set(ItemStack.EMPTY);
            menu.getSlot(1).set(new ItemStack(Items.ENDER_PEARL, 12));
            menu.getSlot(2).set(ItemStack.EMPTY);
            menu.getSlot(3).set(AEItems.ENDER_DUST.stack(4));
            for (int i = 4; i < slots; i++) menu.getSlot(i).set(ItemStack.EMPTY);
        }
        var factory = MenuScreens.getScreenFactory(Compression.MENU.get()).orElseThrow();
        var screen = factory.create(menu, inv, tier.block().getName());
        screen.init(client, graphics.guiWidth(), graphics.guiHeight());
        for (int i = 0; i < slots - 4; i++) {
            var slot = menu.getSlot(4 + i);
            if (slot.isActive() && (slot.x != 175 + 18 * (i / 8) || slot.y != 6 + 18 * (i % 8)))
                throw new AssertionError("Panel alignment " + i);
        }
        graphics.flush();
        RenderSystem.clear(256, Minecraft.ON_OSX);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), 0xff22242c);
        graphics.flush();
        screen.render(graphics, -1, -1, 0);
        graphics.flush();
        if (tier == Tier.NETHERITE || tier == Tier.COPPER || tier.cardSlots() > 4) {
            try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
                String file = switch (tier) {
                    case COPPER -> "copper";
                    case NETHERITE -> "inscriber";
                    default -> tier.id();
                };
                image.writeToFile(new File("../" + file + ".png"));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

}
