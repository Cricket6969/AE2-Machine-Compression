package dev.ae2compression;

import java.util.function.Supplier;

import appeng.api.AECapabilities;
import appeng.api.upgrades.Upgrades;
import appeng.api.util.AEColor;
import appeng.core.definitions.AEItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Compression.ID)
public final class Compression {
    public static final String ID = "ae2compression";
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);

    public static final Supplier<BlockEntityType<CombinedInscriberEntity>> ENTITY = ENTITIES.register("inscriber", () ->
            BlockEntityType.Builder.of(CombinedInscriberEntity::new,
                    Tier.enabled().stream().map(Tier::block).toArray(Block[]::new)).build(null));
    public static final Supplier<MenuType<InscriberMenu>> MENU = MENUS.register("inscriber", () ->
            IMenuTypeExtension.create(InscriberMenu::new));

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    static final Supplier<CreativeModeTab> TAB = TABS.register("machines", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ae2compression"))
            .icon(() -> new ItemStack(Tier.NETHERITE.block()))
            .displayItems((parameters, output) -> {
                for (Tier t : Tier.enabled()) if (t.active()) output.accept(t.block());
                for (Tier t : Tier.enabled()) if (ProviderConfig.of(t).enabled.get()) output.accept(t.provider());
                for (Tier t : Tier.enabled()) if (InterfaceConfig.of(t).enabled.get()) output.accept(t.iface());
                for (var machine : Machine.values()) for (Tier t : Tier.enabled())
                    if (machine.enabled(t)) output.accept(machine.block(t));
                for (Tier t : Tier.enabled()) if (NetworkRegistry.controllerEnabled(t)) output.accept(NetworkRegistry.controller(t));
            })
            .build());
    static final Supplier<CreativeModeTab> CABLES = TABS.register("cables", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ae2compression.cables"))
            .icon(() -> new ItemStack(CableRegistry.item(Tier.DIAMOND, true, AEColor.TRANSPARENT)))
            .displayItems((parameters, output) -> {
                for (Tier tier : Tier.enabled()) {
                    if (!CableSettings.enabled(tier)) continue;
                    for (boolean smart : new boolean[]{true, false}) {
                        output.accept(CableRegistry.item(tier, smart, AEColor.TRANSPARENT));
                        for (var color : AEColor.values())
                            if (color != AEColor.TRANSPARENT) output.accept(CableRegistry.item(tier, smart, color));
                    }
                }
            })
            .build());

    static int recipeRevision;

    public Compression(IEventBus bus, net.neoforged.fml.ModContainer container) {
        MachineConfig.register(bus, container);
        for (Tier tier : Tier.enabled()) {
            for (var machine : Machine.values()) machine.register(tier, BLOCKS, ITEMS);
            tier.registration = BLOCKS.register(tier.id(), () -> new InscriberBlock(Block.Properties.of()
                    .strength(3.5f, 6).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), tier));
            ITEMS.registerSimpleBlockItem(tier.registration);
            tier.interfaceRegistration = BLOCKS.register(tier.interfaceId(), () -> new InterfaceBlock(tier));
            ITEMS.register(tier.interfaceId(), () -> new appeng.block.AEBaseBlockItem(tier.iface(),
                    new net.minecraft.world.item.Item.Properties()));
            tier.providerRegistration = BLOCKS.register(tier.providerId(), () -> new ProviderBlock(tier));
            ITEMS.register(tier.providerId(), () -> new appeng.block.AEBaseBlockItem(tier.provider(),
                    new net.minecraft.world.item.Item.Properties()));
        }
        ProviderRegistry.register(bus);
        InterfaceRegistry.register(bus);
        DriveRegistry.register(bus);
        AssemblerRegistry.register(bus);
        ChargerRegistry.register(bus);
        WirelessRegistry.register(bus);
        PowerRegistry.register(bus);
        NetworkRegistry.register(bus);
        CableRegistry.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        bus.addListener(Compression::capabilities);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            ProviderEntity.setup();
            InterfaceEntity.setup();
            DriveRegistry.setup();
            AssemblerRegistry.setup();
            ChargerRegistry.setup();
            WirelessRegistry.setup();
            PowerRegistry.setup();
            NetworkRegistry.setup();
            MachineTooltips.setup();
            for (Tier tier : Tier.enabled()) {
                int limit = MachineConfig.of(tier).cards.get();
                if (tier.active() && limit > 0) Upgrades.add(AEItems.SPEED_CARD, tier.block(), limit);
            }
        }));
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent e) -> {
            if (e.getPlayer() == null) recipeRevision++;
        });
    }

    private static void capabilities(RegisterCapabilitiesEvent e) {
        e.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, ENTITY.get(), (be, ignored) -> be);
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY.get(), CombinedInscriberEntity::itemsFor);
        e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ENTITY.get(), (be, side) -> be.energy);
    }
}
