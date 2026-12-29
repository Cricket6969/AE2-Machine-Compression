package dev.ae2compression;

import java.util.function.Supplier;

import appeng.api.AECapabilities;
import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.blockentity.misc.VibrationChamberBlockEntity;
import appeng.blockentity.networking.CrystalResonanceGeneratorBlockEntity;
import appeng.blockentity.networking.EnergyCellBlockEntity;
import appeng.core.definitions.AEBlockEntities;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;

final class PowerRegistry {
    static final Supplier<BlockEntityType<VibrationChamberBlockEntity>> CHAMBER =
            Compression.ENTITIES.register("vibration_chamber", () ->
                    BlockEntityType.Builder.<VibrationChamberBlockEntity>of(ChamberEntity::new,
                            Tier.enabled().stream().map(Tier::chamber).toArray(Block[]::new)).build(null));

    static void register(IEventBus bus) {
        bus.addListener((BlockEntityTypeAddBlocksEvent event) -> {
            for (var tier : Tier.enabled()) {
                event.modify(AEBlockEntities.CRAFTING_UNIT.get(), tier.processor());
                event.modify(AEBlockEntities.DENSE_ENERGY_CELL.get(), tier.cell());
                event.modify(AEBlockEntities.CRYSTAL_RESONANCE_GENERATOR.get(), tier.resonance());
            }
        });
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, CHAMBER.get(), (be, side) -> be);
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CHAMBER.get(),
                    (be, side) -> ((ChamberEntity) be).enabled() ? be.getExposedItemHandler(side) : null);
        });
    }

    static void setup() {
        for (var tier : Tier.enabled()) {
            tier.processor().setBlockEntity(CraftingBlockEntity.class, AEBlockEntities.CRAFTING_UNIT.get(), null, null);
            tier.cell().setBlockEntity(EnergyCellBlockEntity.class, AEBlockEntities.DENSE_ENERGY_CELL.get(), null, null);
            tier.resonance().setBlockEntity(CrystalResonanceGeneratorBlockEntity.class,
                    AEBlockEntities.CRYSTAL_RESONANCE_GENERATOR.get(), null, null);
            tier.chamber().setBlockEntity(VibrationChamberBlockEntity.class, CHAMBER.get(), null, null);
        }
    }
}
