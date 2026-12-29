package dev.ae2compression;

import appeng.client.gui.implementations.WirelessAccessPointScreen;
import appeng.client.gui.style.PaletteColor;
import appeng.client.gui.style.StyleManager;
import appeng.menu.SlotSemantics;
import appeng.menu.slot.AppEngSlot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = Compression.ID, value = Dist.CLIENT)
public final class WirelessScreen extends WirelessAccessPointScreen {
    private final WirelessMenu wireless;

    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(WirelessRegistry.MENU.get(), WirelessScreen::new);
    }

    WirelessScreen(appeng.menu.implementations.WirelessAccessPointMenu menu, Inventory player, Component title) {
        super(menu, player, title, StyleManager.loadStyleDoc("/screens/wireless_access_point.json"));
        wireless = (WirelessMenu) menu;
        imageHeight += 18;
        setTextHidden(TEXT_ID_DIALOG_TITLE, true);
    }

    @Override protected void updateBeforeRender() {
        super.updateBeforeRender();
        var slots = menu.getSlots(SlotSemantics.STORAGE);
        int count = wireless.capacity;
        for (int i = count; i < slots.size(); i++) if (slots.get(i).hasItem()) count = i + 1;
        for (int i = 0; i < slots.size(); i++) {
            var slot = (AppEngSlot) slots.get(i);
            boolean visible = i < wireless.capacity || slot.hasItem();
            slot.setActive(visible);
            slot.x = 80 + 18 * (i % 5) - 9 * (Math.min(5, count - i / 5 * 5) - 1);
            slot.y = 47 + i / 5 * 18 + (count <= 5 ? 9 : 0);
        }
    }

    @Override public void drawBG(GuiGraphics g, int x, int y, int mx, int my, float tick) {
        var bg = style.getBackground();
        bg.copy().src(0, 0, 176, 45).dest(x,y).blit(g);
        bg.copy().src(0, 42, 176, 1).dest(x,y+45,176,38).blit(g);
        bg.copy().src(0, 65, 176, 103).dest(x,y+83).blit(g);
        for (var slot : menu.getSlots(SlotSemantics.STORAGE))
            if (slot.isActive()) bg.copy().src(79,46,18,18).dest(x+slot.x-1,y+slot.y-1).blit(g);
    }

    @Override public void drawFG(GuiGraphics g, int x, int y, int mx, int my) {
        super.drawFG(g,x,y,mx,my);
        float scale = Math.min(1, 160f / Math.max(1, font.width(title)));
        g.pose().pushPose();
        g.pose().translate(8,7,0);
        g.pose().scale(scale,scale,1);
        g.drawString(font,title,0,0,style.getColor(PaletteColor.DEFAULT_TEXT_COLOR).toARGB(),false);
        g.pose().popPose();
    }
}
