package dev.ae2compression;

import java.util.List;
import java.util.Locale;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredBlock;

public enum Tier implements net.minecraft.util.StringRepresentable {
    COPPER(2), IRON(4), GOLD(8), DIAMOND(16), EMERALD(32), NETHERITE(64),
    ALLTHEMODIUM(64, 5), VIBRANIUM(64, 6), UNOBTAINIUM(64, 7);

    private final int capacity;
    private final int cardSlots;
    DeferredBlock<InscriberBlock> registration;

    Tier(int capacity) { this(capacity, 4); }
    Tier(int capacity, int cardSlots) {
        this.capacity = capacity;
        this.cardSlots = cardSlots;
    }

    private static final List<Tier> ENABLED = ModList.get().isLoaded("allthemodium")
            ? List.of(values()) : List.of(COPPER, IRON, GOLD, DIAMOND, EMERALD, NETHERITE);

    public static List<Tier> enabled() { return ENABLED; }
    public boolean active() { return MachineConfig.of(this).enabled.get(); }
    @Override public String getSerializedName() { return id(); }
    public int capacity() { return capacity; }
    int defaultCards() { return cardSlots; }
    public int cardSlots() { return MachineConfig.of(this).cards.get(); }
    public String id() { return name().toLowerCase(Locale.ROOT) + "_inscriber"; }
    public InscriberBlock block() { return registration.get(); }
}
