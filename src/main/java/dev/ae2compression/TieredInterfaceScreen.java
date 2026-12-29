package dev.ae2compression;

import java.util.ArrayList;
import java.util.List;

import appeng.api.config.FuzzyMode;
import appeng.api.config.Settings;
import appeng.client.gui.Icon;
import appeng.client.gui.implementations.UpgradeableScreen;
import appeng.client.gui.style.PaletteColor;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.IconButton;
import appeng.client.gui.widgets.ServerSettingToggleButton;
import appeng.client.gui.widgets.SettingToggleButton;
import appeng.core.definitions.AEItems;
import appeng.core.localization.ButtonToolTips;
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

/** AE2's InterfaceScreen binds nine named amount widgets once, so bind these to visible pairs instead. */
@EventBusSubscriber(modid = Compression.ID, value = Dist.CLIENT)
public final class TieredInterfaceScreen extends UpgradeableScreen<TieredInterfaceMenu> {
    private final SettingToggleButton<FuzzyMode> fuzzyMode =
            new ServerSettingToggleButton<>(Settings.FUZZY_MODE, FuzzyMode.IGNORE_ALL);
    private final List<IconButton> amounts = new ArrayList<>();
    private IconButton previous, next;
    private int columns, rows, gearY, stride, pageCenter, displayedPage;

    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(InterfaceRegistry.MENU.get(), TieredInterfaceScreen::new);
    }

    public TieredInterfaceScreen(TieredInterfaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, StyleManager.loadStyleDoc("/screens/interface.json"));
        setTextHidden(TEXT_ID_DIALOG_TITLE, true);
        setTextHidden("interface_config", true);
        setTextHidden("interface_stored_items", true);
        addToLeftToolbar(new IconButton(button -> cycleLayout()) {
            @Override protected Icon getIcon() {
                return switch (InterfaceLayout.get()) {
                    case 12 -> Icon.TERMINAL_STYLE_SMALL;
                    case 36 -> Icon.TERMINAL_STYLE_TALL;
                    default -> Icon.TERMINAL_STYLE_MEDIUM;
                };
            }

            @Override public List<Component> getTooltipMessage() {
                var layout = Component.translatable("gui.ae2compression.layout", InterfaceLayout.get());
                var hint = Component.translatable("gui.ae2compression.layout_hint");
                if (menu.pageSize() == InterfaceLayout.get()) return List.of(layout, hint);
                return List.of(layout, hint, Component.translatable("gui.ae2compression.layout_fit", menu.pageSize()));
            }
        });
        addToLeftToolbar(fuzzyMode);
        widgets.addOpenPriorityButton();
    }

    @Override protected PageAnchor getHelpTopic() {
        return PageAnchor.page(ResourceLocation.parse("ae2:items-blocks-machines/interface.md"));
    }

    public List<Rect2i> extraAreas() { return getExclusionZones(); }

    public void cycleLayout() {
        InterfaceLayout.set(switch (InterfaceLayout.get()) {
            case 12 -> 18;
            case 18 -> 36;
            default -> 12;
        });
        rebuildWidgets();
    }

    @Override protected void init() {
        int preferred = InterfaceLayout.get();
        // Keep the saved choice intact if three rows won't fit at this GUI scale.
        menu.setPageSize(preferred == 36 && height < 294 && menu.capacity() > 24 ? 18 : preferred);
        columns = menu.pageSize() == 18 ? 9 : 12;
        rows = Math.ceilDiv(Math.min(menu.capacity(), menu.pageSize()), columns);
        imageWidth = 14 + columns * 18;
        int normalHeight = 207 + (rows - 1) * 60;
        boolean compact = height < normalHeight;
        gearY = compact ? 27 : 35;
        stride = compact ? 54 : 60;
        imageHeight = compact ? 240 + (rows - 2) * stride : normalHeight;
        pageCenter = imageWidth - 60;
        int playerX = (imageWidth - 162) / 2 + 1;
        style.getWidget("openPriority").setTop(0);
        style.getWidget("openPriority").setLeft(imageWidth - 24);
        style.getSlots().get("PLAYER_INVENTORY").setLeft(playerX);
        style.getSlots().get("PLAYER_HOTBAR").setLeft(playerX);
        style.getText().get("player_inventory_title").getPosition().setLeft(playerX);
        super.init();
        previous = arrow(-1, Icon.ARROW_LEFT, "spectatorMenu.previous_page");
        next = arrow(1, Icon.ARROW_RIGHT, "spectatorMenu.next_page");
        amounts.clear();
        for (int i = 0; i < Math.min(menu.capacity(), menu.pageSize()); i++) {
            int local = i;
            var button = new IconButton(b -> menu.openSetAmountMenu(menu.page() * menu.pageSize() + local)) {
                @Override protected Icon getIcon() { return isHoveredOrFocused() ? Icon.COG : Icon.COG_DISABLED; }
            };
            button.setDisableBackground(true);
            button.setMessage(ButtonToolTips.InterfaceSetStockAmount.text());
            button.setPosition(leftPos + 8 + i % columns * 18, topPos + gearY + i / columns * stride);
            amounts.add(addRenderableWidget(button));
        }
        displayedPage = -1;
        updatePage();
    }

    public IconButton amountButton(int local) { return amounts.get(local); }

    private IconButton arrow(int direction, Icon icon, String name) {
        var control = new IconButton(button -> {
            menu.selectPage(menu.page() + direction);
            updatePage();
        }) {
            @Override protected Icon getIcon() { return icon; }
        };
        control.setDisableBackground(true);
        control.setMessage(Component.translatable(name));
        control.setPosition(leftPos + pageCenter - 8 + direction * 24, topPos + gearY - 16);
        return addRenderableWidget(control);
    }

    private void updatePage() {
        var config = menu.getSlots(SlotSemantics.CONFIG);
        if (displayedPage != menu.page()) {
            displayedPage = menu.page();
            var storage = menu.getSlots(SlotSemantics.STORAGE);
            for (int i = 0; i < config.size(); i++) {
                config.get(i).x = storage.get(i).x = 8 + i % columns * 18;
                config.get(i).y = gearY + 18 + i / columns * stride;
                storage.get(i).y = config.get(i).y + 18;
            }
            previous.setVisibility(displayedPage > 0);
            next.setVisibility(displayedPage + 1 < menu.pages());
        }
        for (int i = 0; i < amounts.size(); i++)
            amounts.get(i).setVisibility(i < config.size() && config.get(i).hasItem());
    }

    @Override protected void updateBeforeRender() {
        super.updateBeforeRender();
        fuzzyMode.set(menu.getFuzzyMode());
        fuzzyMode.setVisibility(menu.hasUpgrade(AEItems.FUZZY_CARD));
        updatePage();
    }

    @Override public void drawBG(GuiGraphics g, int x, int y, int mx, int my, float tick) {
        var bg = style.getBackground();
        for (int side = 0; side < 2; side++) {
            int dx = x + side * (imageWidth - 6), u = side * 170;
            bg.copy().src(u, 0, 6, 6).dest(dx, y).blit(g);
            bg.copy().src(u, 10, 6, 1).dest(dx, y + 6, 6, imageHeight - 12).blit(g);
            bg.copy().src(u, 201, 6, 6).dest(dx, y + imageHeight - 6).blit(g);
        }
        bg.copy().src(10, 0, 1, 6).dest(x + 6, y, imageWidth - 12, 6).blit(g);
        bg.copy().src(10, 10, 1, 1).dest(x + 6, y + 6, imageWidth - 12, imageHeight - 12).blit(g);
        bg.copy().src(10, 201, 1, 6).dest(x + 6, y + imageHeight - 6, imageWidth - 12, 6).blit(g);
        int visible = menu.getSlots(SlotSemantics.CONFIG).size();
        for (int i = 0; i < visible; i += columns) {
            int width = Math.min(columns, visible - i) * 18;
            int first = Math.min(width - 1, 144), tail = width - first;
            int top = y + gearY + 17 + i / columns * stride;
            bg.copy().src(7, 52, first, 36).dest(x + 7, top).blit(g);
            bg.copy().src(169 - tail, 52, tail, 36).dest(x + 7 + first, top).blit(g);
        }
        bg.copy().src(7, 122, 162, 76).dest(x + (imageWidth - 162) / 2, y + imageHeight - 85).blit(g);
    }

    private void label(GuiGraphics g, Component text, int y, int width, int color) {
        float scale = Math.min(1, (float) width / Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(8, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    @Override public void drawFG(GuiGraphics g, int x, int y, int mx, int my) {
        super.drawFG(g, x, y, mx, my);
        int color = style.getColor(PaletteColor.DEFAULT_TEXT_COLOR).toARGB();
        label(g, title, gearY == 27 ? 4 : 6, imageWidth - 35, color);
        label(g, style.getText().get("interface_config").getText(), gearY - 11,
                menu.pages() > 1 ? pageCenter - 44 : imageWidth - 35, color);
        label(g, style.getText().get("interface_stored_items").getText(),
                gearY + (rows - 1) * stride + 55, imageWidth - 16, color);
        if (menu.pages() > 1) {
            String label = (menu.page() + 1) + " / " + menu.pages();
            g.drawString(font, label, pageCenter - font.width(label) / 2, gearY - 12, color, false);
        }
    }
}
