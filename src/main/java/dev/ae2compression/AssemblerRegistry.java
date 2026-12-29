package dev.ae2compression;

import java.util.function.Supplier;

import appeng.api.AECapabilities;
import appeng.api.upgrades.Upgrades;
import appeng.block.AEBaseEntityBlock;
import appeng.core.definitions.AEItems;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

final class AssemblerRegistry {
    static final Supplier<BlockEntityType<AssemblerEntity>> ASSEMBLER = Compression.ENTITIES.register("molecular_assembler", () ->
            BlockEntityType.Builder.of(AssemblerEntity::new,
                    Tier.enabled().stream().map(Tier::assembler).toArray(Block[]::new)).build(null));
    static final Supplier<BlockEntityType<PortEntity>> PORT = Compression.ENTITIES.register("io_port", () ->
            BlockEntityType.Builder.of(PortEntity::new,
                    Tier.enabled().stream().map(Tier::port).toArray(Block[]::new)).build(null));

    static void register(IEventBus bus) {
        bus.addListener(AssemblerRegistry::capabilities);
    }

    @SuppressWarnings("unchecked")
    static void setup() {
        for (Tier t : Tier.enabled()) {
            AEBaseEntityBlock<?> assembler = t.assembler();
            AEBaseEntityBlock<?> port = t.port();
            ((AEBaseEntityBlock<AssemblerEntity>) assembler).setBlockEntity(
                    AssemblerEntity.class, ASSEMBLER.get(), null, null);
            ((AEBaseEntityBlock<PortEntity>) port).setBlockEntity(
                    PortEntity.class, PORT.get(), null, null);
            if (Machine.ASSEMBLER.cards(t) > 0) {
                Upgrades.add(AEItems.SPEED_CARD, assembler, Machine.ASSEMBLER.cards(t));
            }
            if (Machine.PORT.cards(t) > 0) {
                Upgrades.add(AEItems.SPEED_CARD, port, Machine.PORT.cards(t));
                Upgrades.add(AEItems.REDSTONE_CARD, port, 1, "block.ae2.io_port");
            }
        }
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, ASSEMBLER.get(), (be, side) -> be);
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, PORT.get(), (be, side) -> be);
        event.registerBlockEntity(AECapabilities.CRAFTING_MACHINE, ASSEMBLER.get(),
                (be, side) -> be.enabled() ? be : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ASSEMBLER.get(),
                (be, side) -> be.enabled() ? be.getExposedItemHandler(side) : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PORT.get(),
                (be, side) -> be.enabled() ? be.getExposedItemHandler(side) : null);
    }
}
