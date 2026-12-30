package dev.ae2compression;

import java.util.EnumMap;
import java.util.Locale;
import java.util.function.Function;

import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Shared registration, recipe conditions and validated settings for tiered machines. */
public enum Machine {
    DRIVE("drive", "ME Drive", DriveBlock::new),
    ASSEMBLER("molecular_assembler", "Molecular Assembler", AssemblerBlock::new),
    PORT("io_port", "ME IO Port", PortBlock::new),
    GROWTH("growth_accelerator", "Growth Accelerator", GrowthBlock::new),
    CHARGER("charger", "Charger", ChargerBlock::new),
    WIRELESS("wireless_access_point", "Wireless Access Point", WirelessBlock::new),
    PROCESSOR("crafting_accelerator", "Crafting Co-Processing Unit", ProcessorBlock::new),
    CELL("dense_energy_cell", "Energy Cell", TieredCellBlock::new),
    CHAMBER("vibration_chamber", "Vibration Chamber", ChamberBlock::new),
    RESONANCE("crystal_resonance_generator", "Crystal Resonance Generator", ResonanceBlock::new);

    public final String suffix;
    private final String label;
    private final Function<Tier, Block> factory;
    private final EnumMap<Tier, DeferredBlock<Block>> blocks = new EnumMap<>(Tier.class);
    private final EnumMap<Tier, Settings> settings = new EnumMap<>(Tier.class);

    Machine(String suffix, String label, Function<Tier, Block> factory) {
        this.suffix = suffix;
        this.label = label;
        this.factory = factory;
    }

    public String id(Tier tier) { return tier.name().toLowerCase(Locale.ROOT) + "_" + suffix; }
    public Block block(Tier tier) { return blocks.get(tier).get(); }
    public boolean enabled(Tier tier) { return settings.get(tier).enabled.get(); }
    boolean craftable(Tier tier) { return enabled(tier) && settings.get(tier).recipe.get(); }
    public int capacity(Tier tier) { return settings.get(tier).capacity.getAsInt(); }
    public int speed(Tier tier) { return settings.get(tier).speed.getAsInt(); }
    public int cards(Tier tier) { return settings.get(tier).cards.getAsInt(); }
    public int batch(Tier tier) { return settings.get(tier).batch.getAsInt(); }
    public int energy(Tier tier) { return settings.get(tier).energy.getAsInt(); }
    public int range(Tier tier) { return settings.get(tier).range.getAsInt(); }

    void register(Tier tier, DeferredRegister.Blocks registry, DeferredRegister.Items items) {
        var entry = registry.register(id(tier), () -> factory.apply(tier));
        blocks.put(tier, entry);
        items.register(id(tier), () -> {
            var props = new net.minecraft.world.item.Item.Properties();
            return this == CELL ? new appeng.block.networking.EnergyCellBlockItem(entry.get(), props)
                    : new appeng.block.AEBaseBlockItem(entry.get(), props);
        });
    }

    static void define(ModConfigSpec.Builder builder) {
        for (var machine : values()) for (var tier : Tier.values())
            machine.settings.put(tier, machine.new Settings(builder, tier));
    }

    private final class Settings {
        final ModConfigSpec.BooleanValue enabled, recipe;
        ModConfigSpec.IntValue capacity, speed, cards, batch, energy, range;

        Settings(ModConfigSpec.Builder b, Tier tier) {
            b.comment(label + ". Restart after editing. Use matching server and client settings.").push(id(tier));
            enabled = b.comment("Allow placement, Creative entry and supplied recipe. Default true. Values true or false.")
                    .gameRestart().define("enabled", true);
            recipe = b.comment("Load the standard upgrade recipe. Set false for custom crafting. Default true.")
                    .gameRestart().define("craftingRecipe", true);
            int i = tier.ordinal();
            switch (Machine.this) {
                case PROCESSOR -> capacity = option(b, "threads", new int[]{2,3,4,5,6,8,10,12,16}[i], 1, 16,
                        "Additional parallel operations in one crafting CPU. AE2 accepts at most 16 per block.");
                case CELL -> {
                    capacity = option(b, "capacityAE", 3_200_000 << i, 1, 2_000_000_000, "Maximum stored energy in AE.");
                    speed = option(b, "chargeRate", 3200 << i, 1, 2_000_000_000, "AE per charging step as an item. Grid transfer follows AE2.");
                }
                case CHAMBER -> {
                    speed = option(b, "outputMultiplier", 2 << i, 1, 4096, "Multiplier on the AE2 maximum AE/t before Acceleration Cards.");
                    energy = option(b, "efficiencyPercent", new int[]{110,120,130,140,150,160,180,200,250}[i], 1, 10000,
                            "Percent of AE2 energy per fuel tick before Energy Cards.");
                }
                case RESONANCE -> speed = option(b, "outputMultiplier", 2 << i, 1, 4096,
                        "Multiplier on AE2 passive AE/t. Only the strongest generator on a connected grid produces power.");
                case DRIVE -> capacity = option(b, "cellSlots", 20 + i * 10, 1, 100,
                        "Number of storage cells available to the network. The screen shows up to 50 at once.");
                case ASSEMBLER, PORT -> {
                    cards = option(b, "upgradeSlots", 6 + i, 0, 32, "Number of physical upgrade slots.");
                    if (Machine.this == ASSEMBLER)
                        energy = option(b, "energyPercent", 100, 1, 10000, "Percent of AE2 energy per unit of crafting progress after card costs.");
                    speed = Machine.this == ASSEMBLER
                            ? option(b, "speedPercent", 105 + i * 5, 1, 1000, "Percent of crafting progress after cards. At most one craft per tick.")
                            : option(b, "transferMultiplier", 2 + i, 1, 256, "Multiplies the base transfer budget before cards.");
                }
                case GROWTH -> {
                    speed = option(b, "speedMultiplier", new int[]{2,3,4,6,8,12,16,24,32}[i], 1, 64,
                            "Growth attempts per eligible neighbor spread across each AE2 growth interval.");
                    energy = option(b, "baseAE", 8, 1, 100000, "AE per tick before the speed multiplier.");
                    capacity = option(b, "bufferAE", 0, 0, 2_000_000_000,
                            "Local energy capacity in AE. Zero stores 200 ticks of power at the configured speed and cost."
                                    + " Always holds at least one full growth interval.");
                }
                case CHARGER -> {
                    speed = option(b, "speedMultiplier", 2 + i, 1, 64, "Multiplies powered item charging and recipe attempts.");
                    batch = option(b, "batchSize", new int[]{2,4,8,16,24,32,40,48,64}[i], 1, 64,
                            "Maximum recipe items per charge. Item stack limits still apply.");
                    energy = option(b, "recipeAE", 1600, 1, 100000, "AE per item in a charging recipe.");
                }
                case WIRELESS -> {
                    capacity = option(b, "boosterSlots", 2 + i, 1, 10, "Number of Wireless Booster stacks. Each holds up to 64.");
                    range = option(b, "bonusRange", 16 * (1 + i), 0, 100000, "Extra range in blocks before Wireless Boosters.");
                    energy = option(b, "energyPercent", 100, 1, 10000, "Percent of AE2 idle cost plus the cost of each group of 64 boosters.");
                }
            }
            b.pop();
        }
    }

    private static ModConfigSpec.IntValue option(ModConfigSpec.Builder b, String key, int initial, int min, int max, String help) {
        return b.comment(help + " Default " + initial + ".").gameRestart().defineInRange(key, initial, min, max);
    }
}
