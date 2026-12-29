package dev.ae2compression;

import java.util.function.Supplier;

import appeng.api.AECapabilities;
import appeng.blockentity.misc.ChargerBlockEntity;
import appeng.blockentity.misc.GrowthAcceleratorBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

final class ChargerRegistry {
    static final Supplier<BlockEntityType<ChargerBlockEntity>> CHARGER = Compression.ENTITIES.register("charger", () ->
            BlockEntityType.Builder.<ChargerBlockEntity>of(ChargerEntity::new,
                    Tier.enabled().stream().map(Tier::charger).toArray(Block[]::new)).build(null));
    static final Supplier<BlockEntityType<GrowthAcceleratorBlockEntity>> GROWTH = Compression.ENTITIES.register(
            "growth_accelerator", () -> BlockEntityType.Builder.<GrowthAcceleratorBlockEntity>of(GrowthEntity::new,
                    Tier.enabled().stream().map(Tier::growth).toArray(Block[]::new)).build(null));

    static void register(IEventBus bus) {
        bus.addListener(ChargerRegistry::capabilities);
    }

    static void setup() {
        for (var tier : Tier.enabled()) {
            tier.charger().setBlockEntity(ChargerBlockEntity.class, CHARGER.get(), null, null);
            tier.growth().setBlockEntity(GrowthAcceleratorBlockEntity.class, GROWTH.get(), null, null);
        }
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        var charger = CHARGER.get();
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, charger, (be, side) -> be);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, charger,
                (be, side) -> ((ChargerEntity) be).enabled() ? be.getExposedItemHandler(side) : null);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, charger, ChargerBlockEntity::getEnergyStorage);
        event.registerBlockEntity(AECapabilities.CRANKABLE, charger,
                (be, side) -> ((ChargerEntity) be).enabled() ? be.getCrankable(side) : null);

        var growth = GROWTH.get();
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, growth, (be, side) -> be);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, growth, GrowthAcceleratorBlockEntity::getEnergyStorage);
        event.registerBlockEntity(AECapabilities.CRANKABLE, growth, GrowthAcceleratorBlockEntity::getCrankable);
    }
}
