package dev.ae2compression.mixin;

import appeng.core.network.ClientboundPacket;
import appeng.core.network.clientbound.PatternAccessTerminalPacket;
import appeng.menu.implementations.PatternAccessTermMenu;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ae2compression.TerminalUpdates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PatternAccessTermMenu.class, remap = false)
abstract class PatternTerminalMixin {
    @WrapOperation(method = {"sendFullUpdate", "sendIncrementalUpdate"}, at = @At(value = "INVOKE",
            target = "Lappeng/menu/implementations/PatternAccessTermMenu;sendPacketToClient(Lappeng/core/network/ClientboundPacket;)V"),
            require = 3)
    private void ae2compression$send(PatternAccessTermMenu menu, ClientboundPacket packet, Operation<Void> original) {
        if (packet instanceof PatternAccessTerminalPacket update && update.slots().size() > TerminalUpdates.LIMIT) {
            TerminalUpdates.split(update, part -> original.call(menu, part));
        } else {
            original.call(menu, packet);
        }
    }
}
