package dev.ae2compression;

import java.util.List;
import java.util.Locale;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredBlock;

public enum Tier implements net.minecraft.util.StringRepresentable {
    COPPER(2, 4, 18), IRON(4, 4, 36), GOLD(8, 4, 54),
    DIAMOND(16, 4, 72), EMERALD(32, 4, 90), NETHERITE(64, 4, 108),
    ALLTHEMODIUM(64, 5, 144), VIBRANIUM(64, 6, 180), UNOBTAINIUM(64, 7, 216);

    private final int capacity;
    private final int cardSlots;
    DeferredBlock<InscriberBlock> registration;

    DeferredBlock<ProviderBlock> providerRegistration;
    DeferredBlock<InterfaceBlock> interfaceRegistration;
    final int defaultPatterns;

    Tier(int capacity, int cardSlots, int patterns) {
        this.defaultPatterns = patterns;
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
    public String providerId() { return name().toLowerCase(Locale.ROOT) + "_pattern_provider"; }
    public String interfaceId() { return name().toLowerCase(Locale.ROOT) + "_interface"; }
    public InterfaceBlock iface() { return interfaceRegistration.get(); }
    int defaultRequests() { return 12 + ordinal() * 3; }
    public ProviderBlock provider() { return providerRegistration.get(); }
    public InscriberBlock block() { return registration.get(); }
}
