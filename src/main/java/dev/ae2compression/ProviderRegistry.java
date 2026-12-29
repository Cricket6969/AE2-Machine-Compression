package dev.ae2compression;

import java.util.function.Supplier;

import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;

final class ProviderRegistry {
    static final Supplier<BlockEntityType<ProviderEntity>> ENTITY = Compression.ENTITIES.register("pattern_provider", () ->
            BlockEntityType.Builder.of(ProviderEntity::new,
                    Tier.enabled().stream().map(Tier::provider).toArray(Block[]::new)).build(null));
    static final Supplier<MenuType<ProviderMenu>> MENU = Compression.MENUS.register("pattern_provider", ProviderMenu::createType);

    static void register(IEventBus bus) {
        bus.addListener(ProviderEntity::registerCapabilities);
    }
}
