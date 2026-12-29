package dev.ae2compression;

import java.util.function.Supplier;

import appeng.api.AECapabilities;
import appeng.block.AEBaseEntityBlock;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

final class DriveRegistry {
    static final Supplier<BlockEntityType<DriveEntity>> ENTITY = Compression.ENTITIES.register("drive", () ->
            BlockEntityType.Builder.of(DriveEntity::new,
                    Tier.enabled().stream().map(Tier::drive).toArray(Block[]::new)).build(null));
    static final Supplier<MenuType<DriveMenu>> MENU = Compression.MENUS.register("drive", DriveMenu::createType);

    static void register(IEventBus bus) {
        bus.addListener(DriveRegistry::capabilities);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, ENTITY.get(), (be, side) -> be);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY.get(),
                (be, side) -> be.enabled() ? be.getExposedItemHandler(side) : null);
    }

    @SuppressWarnings("unchecked")
    static void setup() {
        for (var tier : Tier.enabled()) {
            AEBaseEntityBlock<?> block = tier.drive();
            ((AEBaseEntityBlock<DriveEntity>) block).setBlockEntity(
                    DriveEntity.class, ENTITY.get(), null, null);
        }
    }
}
