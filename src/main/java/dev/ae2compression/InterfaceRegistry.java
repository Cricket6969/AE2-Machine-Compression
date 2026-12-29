package dev.ae2compression;

import java.util.function.Supplier;

import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;

final class InterfaceRegistry {
    static final Supplier<BlockEntityType<InterfaceEntity>> ENTITY = Compression.ENTITIES.register("interface", () ->
            BlockEntityType.Builder.of(InterfaceEntity::new,
                    Tier.enabled().stream().map(Tier::iface).toArray(Block[]::new)).build(null));
    static final Supplier<MenuType<TieredInterfaceMenu>> MENU = Compression.MENUS.register("interface", TieredInterfaceMenu::createType);

    static void register(IEventBus bus) {
        bus.addListener(InterfaceEntity::registerCapabilities);
    }
}
