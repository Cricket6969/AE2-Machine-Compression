package dev.ae2compression;

import java.util.function.Supplier;

import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.core.definitions.AEBlockEntities;
import appeng.menu.implementations.MenuTypeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;

final class WirelessRegistry {
    static final Supplier<MenuType<WirelessMenu>> MENU = Compression.MENUS.register("wireless_access_point", () ->
            MenuTypeBuilder.create(WirelessMenu::new, WirelessAccessPointBlockEntity.class)
                    .withMenuTitle(host -> host.hasCustomName() ? host.getCustomName() : host.getBlockState().getBlock().getName())
                    .buildUnregistered(ResourceLocation.fromNamespaceAndPath(Compression.ID, "wireless_access_point")));

    // AE2 terminal hosts query Grid.getMachines by exact owner class. Keep the native entity and its services.
    static void register(IEventBus bus) {
        bus.addListener((BlockEntityTypeAddBlocksEvent event) -> {
            for (var tier : Tier.enabled()) event.modify(AEBlockEntities.WIRELESS_ACCESS_POINT.get(), tier.wireless());
        });
    }

    static void setup() {
        for (var tier : Tier.enabled()) tier.wireless().setBlockEntity(WirelessAccessPointBlockEntity.class,
                AEBlockEntities.WIRELESS_ACCESS_POINT.get(), null, null);
    }
}
