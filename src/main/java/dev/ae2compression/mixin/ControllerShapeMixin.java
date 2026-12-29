package dev.ae2compression.mixin;

import appeng.block.networking.ControllerBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ae2compression.TieredControllerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ControllerBlock.class, remap = false)
abstract class ControllerShapeMixin {
    // AE2 checks exact block identity to choose its multiblock column textures.
    @WrapOperation(method = "isController", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private static boolean ae2compression$connect(BlockState state, Block block, Operation<Boolean> original) {
        return state.getBlock() instanceof TieredControllerBlock || original.call(state, block);
    }
}
