package dev.ae2compression;

import appeng.api.config.LockCraftingMode;
import appeng.client.gui.Icon;
import appeng.client.gui.implementations.PatternProviderScreen;
import appeng.client.gui.style.PaletteColor;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.IconButton;
import appeng.menu.SlotSemantics;
import guideme.PageAnchor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = Compression.ID, value = Dist.CLIENT)
public final class ProviderScreen extends PatternProviderScreen<ProviderMenu> {
    private static final int GRID_Y = 33;
    private static final int GRID_BOTTOM = GRID_Y + ProviderMenu.ROWS * 18;
    private static final int NORMAL_HEIGHT = GRID_BOTTOM + 135;
    private static final int COMPACT_HEIGHT = GRID_BOTTOM + 99;
    private static final int PAGE_CENTER = 182;
    private IconButton previous, next;
    private int displayedPage;
    private boolean compact;

    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(ProviderRegistry.MENU.get(), ProviderScreen::new);
    }

    public ProviderScreen(ProviderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, StyleManager.loadStyleDoc("/screens/pattern_provider.json"));
        setTextHidden(TEXT_ID_DIALOG_TITLE, true);
        setTextHidden("interface_stored_items", true);
        setTextHidden("interface_config", true);
        style.getWidget("openPriority").setTop(0);
    }

    @Override protected PageAnchor getHelpTopic() {
        return PageAnchor.page(ResourceLocation.parse("ae2:items-blocks-machines/pattern_provider.md"));
    }

    @Override protected void init() {
        // At high GUI scales fit the nine returns beside the player inventory.
        // Only the screen dimensions change the layout. Page boundaries stay identical.
        compact = height < NORMAL_HEIGHT;
        imageWidth = 236;
        imageHeight = compact ? COMPACT_HEIGHT : NORMAL_HEIGHT;
        int playerX = compact ? 8 : 38;
        style.getWidget("openPriority").setLeft(imageWidth - 24);
        style.getSlots().get("PLAYER_INVENTORY").setLeft(playerX);
        style.getSlots().get("PLAYER_HOTBAR").setLeft(playerX);
        style.getText().get("player_inventory_title").getPosition().setLeft(playerX);
        super.init();
        positionGrid(SlotSemantics.STORAGE, compact ? 176 : playerX, compact ? 169 : GRID_BOTTOM + 17, compact ? 3 : 9);
        previous = arrow(-1, Icon.ARROW_LEFT, "spectatorMenu.previous_page");
        next = arrow(1, Icon.ARROW_RIGHT, "spectatorMenu.next_page");
        displayedPage = -1;
        updatePage();
    }

    private void positionGrid(appeng.menu.SlotSemantic semantic, int x, int y, int columns) {
        int i = 0;
        for (var slot : menu.getSlots(semantic)) {
            slot.x = x + (i % columns) * 18;
            slot.y = y + (i / columns) * 18;
            i++;
        }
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
        control.setPosition(leftPos + PAGE_CENTER - 8 + direction * 24, topPos + 16);
        return addRenderableWidget(control);
    }

    private void updatePage() {
        if (displayedPage == menu.page()) return;
        displayedPage = menu.page();
        positionGrid(SlotSemantics.ENCODED_PATTERN, 11, GRID_Y + 1, ProviderMenu.COLUMNS);
        previous.setVisibility(displayedPage > 0);
        next.setVisibility(displayedPage + 1 < menu.pages());
    }

    @Override protected void updateBeforeRender() {
        super.updateBeforeRender();
        updatePage();
    }

    // Use the native background, preserving all four edges and the original slot bevels.
    @Override public void drawBG(GuiGraphics graphics, int left, int top, int mouseX, int mouseY, float partialTick) {
        var bg = getStyle().getBackground();
        for (int side = 0; side < 2; side++) {
            int x = left + side * (imageWidth - 6);
            int u = side * 170;
            bg.copy().src(u, 0, 6, 6).dest(x, top).blit(graphics);
            bg.copy().src(u, 10, 6, 1).dest(x, top + 6, 6, imageHeight - 12).blit(graphics);
            bg.copy().src(u, 209, 6, 6).dest(x, top + imageHeight - 6).blit(graphics);
        }
        bg.copy().src(10, 0, 1, 6).dest(left + 6, top, imageWidth - 12, 6).blit(graphics);
        bg.copy().src(10, 10, 1, 1).dest(left + 6, top + 6, imageWidth - 12, imageHeight - 12).blit(graphics);
        bg.copy().src(10, 209, 1, 6).dest(left + 6, top + imageHeight - 6, imageWidth - 12, 6).blit(graphics);

        drawGrid(graphics, left, top, SlotSemantics.ENCODED_PATTERN, 44, ProviderMenu.COLUMNS);
        drawGrid(graphics, left, top, SlotSemantics.STORAGE, 96, compact ? 3 : 9);
        bg.copy().src(7, 130, 162, 76).dest(left + (compact ? 7 : 37), top + imageHeight - 85).blit(graphics);
    }

    private void drawGrid(GuiGraphics graphics, int left, int top, appeng.menu.SlotSemantic semantic,
                          int sourceY, int columns) {
        var slots = menu.getSlots(semantic);
        var bg = getStyle().getBackground();
        for (int i = 0; i < slots.size(); i += columns) {
            var slot = slots.get(i);
            int x = left + slot.x - 1, y = top + slot.y - 1;
            int width = Math.min(columns, slots.size() - i) * 18;
            // Keep both outer bevels of AE2's nine-cell strip, including on partial rows.
            int first = Math.min(width - 1, 8 * 18);
            bg.copy().src(7, sourceY, first, 18).dest(x, y).blit(graphics);
            int tail = width - first;
            bg.copy().src(169 - tail, sourceY, tail, 18).dest(x + first, y).blit(graphics);
        }
    }

    private void drawLabel(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        float scale = Math.min(1, (float) width / Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    @Override public void drawFG(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        super.drawFG(graphics, left, top, mouseX, mouseY);
        int color = getStyle().getColor(PaletteColor.DEFAULT_TEXT_COLOR).toARGB();
        drawLabel(graphics, title, 10, 6, 198, color);
        if (menu.getLockCraftingMode() == LockCraftingMode.NONE)
            drawLabel(graphics, style.getText().get("interface_config").getText(), 10, 21, 136, color);
        var returns = style.getText().get("interface_stored_items").getText();
        if (compact) {
            var lines = font.split(returns, 54);
            float scale = Math.min(1, 2f / lines.size());
            graphics.pose().pushPose();
            graphics.pose().translate(175, 145, 0);
            graphics.pose().scale(scale, scale, 1);
            for (int i = 0; i < lines.size(); i++)
                graphics.drawString(font, lines.get(i), 0, i * font.lineHeight, color, false);
            graphics.pose().popPose();
        } else {
            drawLabel(graphics, returns, 38, GRID_BOTTOM + 4, 160, color);
        }
        String label = (menu.page() + 1) + " / " + menu.pages();
        graphics.drawString(font, label, PAGE_CENTER - font.width(label) / 2, 20, color, false);
    }
}
