package dev.ae2compression.mixin;

import appeng.client.gui.AEBaseScreen;
import appeng.menu.implementations.UpgradeableMenu;
import dev.ae2compression.AssemblerEntity;
import dev.ae2compression.PortEntity;
import dev.ae2compression.ChamberEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AEBaseScreen.class, remap = false)
abstract class AssemblerTitleMixin {
    @Shadow protected abstract void setTextHidden(String id, boolean hidden);

    // VibrationChamberScreen overrides drawFG without calling super. All three screens share renderLabels.
    @Inject(method = "renderLabels", at = @At("HEAD"))
    private void ae2compression$title(GuiGraphics graphics, int mx, int my, CallbackInfo ci) {
        var screen = (AEBaseScreen<?>) (Object) this;
        if (!(screen.getMenu() instanceof UpgradeableMenu<?> menu)) return;
        Component name;
        if (menu.getHost() instanceof AssemblerEntity assembler) name = assembler.getName();
        else if (menu.getHost() instanceof PortEntity port) name = port.getName();
        else if (menu.getHost() instanceof ChamberEntity chamber) name = chamber.getName();
        else return;
        setTextHidden(AEBaseScreen.TEXT_ID_DIALOG_TITLE, true);
        var font = Minecraft.getInstance().font;
        float scale = Math.min(1.0F, 160F / Math.max(1, font.width(name)));
        graphics.pose().pushPose();
        graphics.pose().translate(8, 6, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, name, 0, 0, 0x404057, false);
        graphics.pose().popPose();
    }
}
