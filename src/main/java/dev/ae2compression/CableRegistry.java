package dev.ae2compression;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import appeng.api.util.AEColor;
import appeng.items.parts.ColoredPartItem;
import appeng.parts.networking.DenseCablePart;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CableRegistry {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Compression.ID);
    private static final Map<String, Supplier<? extends ColoredPartItem<? extends DenseCablePart>>> CABLES = new HashMap<>();

    public static String id(Tier tier, boolean smart, AEColor color) {
        return tier.name().toLowerCase(Locale.ROOT) + "_" + color.registryPrefix
                + (smart ? "_smart_dense_cable" : "_covered_dense_cable");
    }

    public static ColoredPartItem<? extends DenseCablePart> item(Tier tier, boolean smart, AEColor color) {
        return CABLES.get(id(tier, smart, color)).get();
    }

    public static void register(IEventBus bus) {
        for (var tier : Tier.enabled()) for (var color : AEColor.values()) {
            var smart = id(tier, true, color);
            var covered = id(tier, false, color);
            CABLES.put(smart, ITEMS.register(smart, () -> new CableItem<>(tier, color, TieredCable.Smart.class,
                    item -> new TieredCable.Smart(item, tier))));
            CABLES.put(covered, ITEMS.register(covered, () -> new CableItem<>(tier, color, TieredCable.Covered.class,
                    item -> new TieredCable.Covered(item, tier))));
        }
        ITEMS.register(bus);
    }

    private static final class CableItem<T extends DenseCablePart> extends ColoredPartItem<T> {
        private final Tier tier;

        CableItem(Tier tier, AEColor color, Class<T> part, Function<ColoredPartItem<T>, T> factory) {
            super(new Item.Properties(), part, factory, color);
            this.tier = tier;
        }

        @Override public InteractionResult useOn(UseOnContext context) {
            return CableSettings.enabled(tier) ? super.useOn(context) : InteractionResult.FAIL;
        }
    }

    private CableRegistry() {}
}
