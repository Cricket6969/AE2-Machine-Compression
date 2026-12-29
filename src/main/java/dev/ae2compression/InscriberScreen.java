package dev.ae2compression;

import appeng.api.config.InscriberInputCapacity;
import appeng.api.config.Settings;
import appeng.api.config.YesNo;
import appeng.client.gui.Icon;
import appeng.client.Point;
import appeng.menu.slot.AppEngSlot;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import appeng.client.gui.widgets.*;
import appeng.items.tools.GuideItem;
import guideme.GuidesCommon;
import guideme.PageAnchor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = Compression.ID, value = Dist.CLIENT)
public final class InscriberScreen extends AbstractContainerScreen<InscriberMenu> {
    static final int ARROW_X = 82, ARROW_Y = 40, ARROW_W = 23, ARROW_H = 14;
    private static final ResourceLocation BACKGROUND = ResourceLocation.parse("ae2:textures/guis/inscriber.png");
    private static final ResourceLocation PANEL = ResourceLocation.parse("ae2:textures/guis/extra_panels.png");
    private static final int ROWS = 8, PANEL_X = 174;
    private final List<UpgradesPanel> columns = new ArrayList<>();
    private int page, pageSize, visible;
    private Button previous, next;
    private SettingToggleButton<YesNo> sides, export;
    private SettingToggleButton<InscriberInputCapacity> buffer;

    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(Compression.MENU.get(), InscriberScreen::new);
    }

    public InscriberScreen(InscriberMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 178;
        titleLabelY = 5;
        inventoryLabelY = 82;
    }

    @Override protected void init() {
        super.init();
        int columns = Math.ceilDiv(menu.shownCards(), ROWS);
        // Keep the main 176px body unchanged. Shift only on narrow screens.
        pageSize = ROWS * Math.max(1, (width - 19 - PANEL_X - 12) / 18);
        int right = PANEL_X + 10 + 18 * Math.min(columns, pageSize / ROWS);
        leftPos = Math.max(19, Math.min(leftPos, width - right - 2));
        previous = next = null;
        if (menu.shownCards() > pageSize) {
            previous = addRenderableWidget(Button.builder(Component.literal("<"), b -> showPage(page - 1))
                    .bounds(leftPos + 177, topPos + 159, 16, 16).build());
            next = addRenderableWidget(Button.builder(Component.literal(">"), b -> showPage(page + 1))
                    .bounds(leftPos + 194, topPos + 159, 16, 16).build());
        }
        showPage(0);
        toolbar(new OpenGuideButton(b -> GuidesCommon.openGuide(minecraft.player, GuideItem.GUIDE_ID,
                PageAnchor.page(ResourceLocation.parse("ae2:items-blocks-machines/inscriber.md")))), 0);
        sides = toolbar(new SettingToggleButton<>(Settings.INSCRIBER_SEPARATE_SIDES, YesNo.NO,
                (button, reverse) -> send(InscriberMenu.SIDES)), 1);
        export = toolbar(new SettingToggleButton<>(Settings.AUTO_EXPORT, YesNo.NO,
                (button, reverse) -> send(InscriberMenu.EXPORT)), 2);
        buffer = toolbar(new SettingToggleButton<>(Settings.INSCRIBER_INPUT_CAPACITY, InscriberInputCapacity.SIXTY_FOUR,
                (button, reverse) -> send(reverse ? InscriberMenu.BUFFER_BACK : InscriberMenu.BUFFER)), 3);
    }

    private <T extends IconButton> T toolbar(T button, int row) {
        button.setPosition(leftPos - 16, topPos + 3 + row * 22);
        return addRenderableWidget(button);
    }

    private void send(int action) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }

    private void showPage(int target) {
        page = target;
        int first = page * pageSize;
        visible = Math.min(pageSize, menu.shownCards() - first);
        for (int i = 0; i < menu.shownCards(); i++)
            ((AppEngSlot) menu.getSlot(4 + i)).setActive(i >= first && i < first + visible);
        var slots = menu.slots.subList(4 + first, 4 + first + visible);
        columns.clear();
        // AE2 19.2.20 wraps the background at eight rows, but its positioner
        // advances only vertically. Run that same positioner once per column.
        for (int i = 0; i < visible; i += ROWS) {
            var column = new UpgradesPanel(slots.subList(i, Math.min(visible, i + ROWS)));
            column.setPosition(new Point(PANEL_X + 18 * (i / ROWS), 0));
            column.updateBeforeRender();
            column.setPosition(new Point(leftPos + PANEL_X + 18 * (i / ROWS), topPos));
            columns.add(column);
        }
        if (previous != null) {
            previous.active = page > 0;
            next.active = first + visible < menu.shownCards();
        }
    }

    List<Rect2i> extraAreas() {
        var areas = new ArrayList<Rect2i>();
        areas.add(new Rect2i(leftPos - 19, topPos, 19, 92));
        // The Inscriber attaches flush to the body, without the generic panel's
        // five-pixel left margin. Reserve each column including the exposed bevel.
        for (int i = 0; i < visible; i += ROWS) {
            int rows = Math.min(ROWS, visible - i);
            areas.add(new Rect2i(leftPos + PANEL_X + (i / ROWS) * 18, topPos, 25, 12 + rows * 18));
        }
        if (previous != null) areas.add(new Rect2i(leftPos + 176, topPos + 158, 36, 18));
        return areas;
    }

    @Override protected boolean hasClickedOutside(double x, double y, int left, int top, int button) {
        for (var area : extraAreas()) if (area.contains((int) x, (int) y)) return false;
        return super.hasClickedOutside(x, y, left, top, button);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partialTick) {
        sides.set(menu.separateSides() ? YesNo.YES : YesNo.NO);
        export.set(menu.autoExport() ? YesNo.YES : YesNo.NO);
        buffer.set(switch (menu.inputLimit()) {
            case 1 -> InscriberInputCapacity.ONE;
            case 4 -> InscriberInputCapacity.FOUR;
            default -> InscriberInputCapacity.SIXTY_FOUR;
        });
        super.render(g, mx, my, partialTick);
        renderTooltip(g, mx, my);
        for (var widget : children()) {
            if (widget instanceof IconButton b && b.isHovered())
                g.renderComponentTooltip(font, b.getTooltipMessage(), mx, my);
        }
        if (isHovering(135, 39, 6, 18, mx, my))
            g.renderTooltip(font, Component.literal(Math.min(100, menu.progress() / 2) + "%"), mx, my);
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0x404057, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404057, false);
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        g.blit(BACKGROUND, x, y, 0, 0, 176, 178);
        // Extend the vanilla-sized body under the left toolbar, using AE2's own bevel.
        g.blit(BACKGROUND, x - 19, y, 0, 0, 23, 89);
        g.blit(BACKGROUND, x - 19, y + 89, 0, 175, 19, 3);
        if (visible > 0) {
            // Overlap just the native outer bevel. Drawing each column separately
            // keeps AE2's white frame and inner borders aligned to the slot grid.
            for (var column : columns) {
                var bounds = column.getBounds();
                g.enableScissor(bounds.getX(), y, bounds.getX() + 23, y + bounds.getHeight() + 2);
                column.drawBackgroundLayer(g, bounds, Point.ZERO);
                g.disableScissor();
            }
            if (columns.size() > 1 && visible % ROWS != 0) {
                // A short column's bottom bevel overlaps the previous column's
                // right edge. Continue that edge up to the horizontal highlight.
                var last = columns.getLast().getBounds();
                g.blit(PANEL, last.getX(), y + last.getHeight() - 2, 18, 6, 4, 4, 128, 128);
            }
            for (int i = 0; i < visible && page * pageSize + i < menu.cardLimit(); i++)
                ghost(g, 4 + page * pageSize + i, Icon.BACKGROUND_UPGRADE);
        }
        ghost(g, 0, Icon.BACKGROUND_PLATE);
        ghost(g, 2, Icon.BACKGROUND_PLATE);
        int height = Math.min(18, menu.progress() * 18 / 200);
        if (height > 0) g.blit(BACKGROUND, x + 135, y + 57 - height, 176, 18 - height, 6, height);
        int trim = 0xff000000 | InscriberSprites.color(menu.tier());
        g.fill(x - 18, y + 1, x + (visible == 0 ? 174 : PANEL_X + 18 * columns.size() + 4), y + 2, trim);
        g.fill(x + 1, y + 175, x + 174, y + 176, trim);
    }

    private void ghost(GuiGraphics g, int i, Icon icon) {
        var slot = menu.getSlot(i);
        if (!slot.hasItem()) icon.getBlitter().dest(leftPos + slot.x, topPos + slot.y).blit(g);
    }
}
