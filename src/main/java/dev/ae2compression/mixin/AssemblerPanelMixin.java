package dev.ae2compression.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import appeng.client.Point;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.widgets.UpgradesPanel;
import appeng.menu.implementations.UpgradeableMenu;
import dev.ae2compression.AssemblerEntity;
import dev.ae2compression.PortEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** AE2 wraps the panel at 8 but continues positioning its slots vertically.
 * Split only the affected addon panels. Keep native tooltips and JEI exclusion zones. */
@Mixin(value = UpgradesPanel.class, remap = false)
abstract class AssemblerPanelMixin {
    @Shadow @Final private List<Slot> slots;
    @Shadow private Point screenOrigin;
    @Shadow private int x;
    @Shadow private int y;
    @Unique private List<UpgradesPanel> ae2compression$columns;

    @Inject(method = "populateScreen", at = @At("TAIL"))
    private void ae2compression$split(Consumer<AbstractWidget> sink, Rect2i bounds,
                                      AEBaseScreen<?> screen, CallbackInfo ci) {
        if (slots.size() <= 8 || !(screen.getMenu() instanceof UpgradeableMenu<?> menu)) return;
        if (!(menu.getHost() instanceof AssemblerEntity || menu.getHost() instanceof PortEntity)) return;
        ae2compression$columns = new ArrayList<>();
        for (int i = 0; i < slots.size(); i += 8)
            ae2compression$columns.add(new UpgradesPanel(slots.subList(i, Math.min(slots.size(), i + 8))));
    }

    @Inject(method = "updateBeforeRender", at = @At("HEAD"), cancellable = true)
    private void ae2compression$wrap(CallbackInfo ci) {
        if (ae2compression$columns == null) return;
        int left = x;
        for (var column : ae2compression$columns) {
            column.setPosition(new Point(left, y));
            column.updateBeforeRender();
            column.setPosition(new Point(left + screenOrigin.getX(), y + screenOrigin.getY()));
            left += 18;
        }
        ci.cancel();
    }

    @Inject(method = "drawBackgroundLayer", at = @At("HEAD"), cancellable = true)
    private void ae2compression$draw(GuiGraphics g, Rect2i bounds, Point mouse, CallbackInfo ci) {
        if (ae2compression$columns == null) return;
        for (var column : ae2compression$columns) {
            var area = column.getBounds();
            g.enableScissor(area.getX(), area.getY(), area.getX() + 23, area.getY() + area.getHeight() + 2);
            column.drawBackgroundLayer(g, area, mouse);
            g.disableScissor();
        }
        if (slots.size() % 8 != 0) {
            var last = ae2compression$columns.getLast().getBounds();
            g.blit(ResourceLocation.parse("ae2:textures/guis/extra_panels.png"), last.getX(),
                    last.getY() + last.getHeight() - 2, 18, 6, 4, 4, 128, 128);
        }
        ci.cancel();
    }
}
