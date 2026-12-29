package dev.ae2compression;

import java.util.List;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.Icon;
import appeng.client.gui.style.PaletteColor;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.IconButton;
import appeng.menu.SlotSemantics;
import guideme.PageAnchor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = Compression.ID, value = Dist.CLIENT)
public final class DriveScreen extends AEBaseScreen<DriveMenu> {
    private static final int GRID_X = 8;
    private static final int PAGE_CENTER = 139;
    private int gridY;
    private IconButton previous, next;
    private int displayedPage;

    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(DriveRegistry.MENU.get(), DriveScreen::new);
    }

    public DriveScreen(DriveMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, StyleManager.loadStyleDoc("/screens/drive.json"));
        setTextHidden(TEXT_ID_DIALOG_TITLE, true);
        widgets.addOpenPriorityButton();
    }

    public List<Rect2i> extraAreas() { return getExclusionZones(); }

    @Override protected PageAnchor getHelpTopic() {
        return PageAnchor.page(ResourceLocation.parse("ae2:items-blocks-machines/drive.md"));
    }

    @Override protected void init() {
        int rows = Math.ceilDiv(Math.min(DriveMenu.PAGE_SIZE, menu.cellSlots().size()), DriveMenu.COLUMNS);
        gridY = menu.pages() > 1 ? 35 : 22;
        imageWidth = 2 * GRID_X + 18 * DriveMenu.COLUMNS;
        imageHeight = gridY + rows * 18 + 108;
        style.getWidget("openPriority").setTop(0);
        style.getWidget("openPriority").setLeft(imageWidth - 24);
        int playerX = (imageWidth - 162) / 2 + 1;
        style.getSlots().get("PLAYER_INVENTORY").setLeft(playerX);
        style.getSlots().get("PLAYER_HOTBAR").setLeft(playerX);
        style.getText().get("player_inventory_title").getPosition().setLeft(playerX);
        super.init();
        previous = arrow(-1, Icon.ARROW_LEFT, "spectatorMenu.previous_page");
        next = arrow(1, Icon.ARROW_RIGHT, "spectatorMenu.next_page");
        displayedPage = -1;
        updatePage();
    }

    private IconButton arrow(int direction, Icon icon, String name) {
        var control = new IconButton(button -> {
            menu.selectPage(menu.page() + direction);
            updatePage();
        }) {
            @Override protected Icon getIcon() { return icon; }
        };
        control.setDisableBackground(true);
        control.setMessage(Component.translatable(name));
        control.setPosition(leftPos + PAGE_CENTER - 8 + direction * 24, topPos + 17);
        return addRenderableWidget(control);
    }

    private void updatePage() {
        if (displayedPage == menu.page()) return;
        displayedPage = menu.page();
        var cells = menu.getSlots(SlotSemantics.STORAGE_CELL);
        for (int i = 0; i < cells.size(); i++) {
            var slot = cells.get(i);
            slot.x = GRID_X + 1 + i % DriveMenu.COLUMNS * 18;
            slot.y = gridY + 1 + i / DriveMenu.COLUMNS * 18;
        }
        previous.setVisibility(displayedPage > 0);
        next.setVisibility(displayedPage + 1 < menu.pages());
    }

    @Override protected void updateBeforeRender() {
        super.updateBeforeRender();
        updatePage();
    }

    @Override public void drawBG(GuiGraphics g, int x, int y, int mx, int my, float tick) {
        var bg = style.getBackground();
        for (int side = 0; side < 2; side++) {
            int dx = x + side * (imageWidth - 6), u = side * 170;
            bg.copy().src(u, 0, 6, 6).dest(dx, y).blit(g);
            bg.copy().src(u, 10, 6, 1).dest(dx, y + 6, 6, imageHeight - 12).blit(g);
            bg.copy().src(u, 195, 6, 6).dest(dx, y + imageHeight - 6).blit(g);
        }
        bg.copy().src(10, 0, 1, 6).dest(x + 6, y, imageWidth - 12, 6).blit(g);
        bg.copy().src(10, 10, 1, 1).dest(x + 6, y + 6, imageWidth - 12, imageHeight - 12).blit(g);
        bg.copy().src(10, 195, 1, 6).dest(x + 6, y + imageHeight - 6, imageWidth - 12, 6).blit(g);
        int count = menu.getSlots(SlotSemantics.STORAGE_CELL).size();
        for (int i = 0; i < count; i += 2) {
            int width = Math.min(2, count - i) * 18;
            bg.copy().src(70, 13, width, 18)
                    .dest(x + GRID_X + i % DriveMenu.COLUMNS * 18, y + gridY + i / DriveMenu.COLUMNS * 18).blit(g);
        }
        bg.copy().src(7, 116, 162, 76).dest(x + (imageWidth - 162) / 2, y + imageHeight - 85).blit(g);
    }

    @Override public void drawFG(GuiGraphics g, int x, int y, int mx, int my) {
        super.drawFG(g, x, y, mx, my);
        int color = style.getColor(PaletteColor.DEFAULT_TEXT_COLOR).toARGB();
        float scale = Math.min(1, (imageWidth - 36f) / Math.max(1, font.width(title)));
        g.pose().pushPose();
        g.pose().translate(8, 6, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, title, 0, 0, color, false);
        g.pose().popPose();
        if (menu.pages() > 1) {
            String label = (menu.page() + 1) + " / " + menu.pages();
            g.drawString(font, label, PAGE_CENTER - font.width(label) / 2, 21, color, false);
        }
    }
}
