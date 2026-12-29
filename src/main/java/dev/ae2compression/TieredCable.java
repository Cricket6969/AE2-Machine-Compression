package dev.ae2compression;

import java.util.function.Consumer;
import java.util.function.Predicate;

import appeng.api.parts.IPartCollisionHelper;
import appeng.api.parts.IPartItem;
import appeng.api.util.AEColor;
import appeng.items.parts.ColoredPartItem;
import appeng.parts.networking.CoveredDenseCablePart;
import appeng.parts.networking.DenseCablePart;
import appeng.parts.networking.SmartDenseCablePart;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;

/** Both cable variants remain native AE2 parts in a cable bus. */
public interface TieredCable {
    Tier tier();

    // AE2's default recoloring looks up the original cable by type, losing the upgrade.
    private static boolean recolor(DenseCablePart part, Tier tier, AEColor color, Consumer<IPartItem<?>> replace) {
        if (part.getCableColor() == color) return false;
        if (!part.isClientSide()) {
            replace.accept(CableRegistry.item(tier, part instanceof SmartDenseCablePart, color));
            part.getMainNode().setGridColor(color);
            var host = part.getHost();
            host.partChanged();
            host.markForUpdate();
            host.markForSave();
        }
        return true;
    }

    final class Smart extends SmartDenseCablePart implements TieredCable {
        private final Tier tier;

        Smart(ColoredPartItem<?> item, Tier tier) {
            super(item);
            this.tier = tier;
        }

        @Override public Tier tier() { return tier; }

        @Override public boolean changeColor(AEColor color, Player who) {
            return recolor(this, tier, color, this::setPartItem);
        }

        @Override public void getBoxes(IPartCollisionHelper boxes, Predicate<Direction> connections) {
            super.getBoxes(new CableBoxes(this, boxes, tier), connections);
        }
    }

    final class Covered extends CoveredDenseCablePart implements TieredCable {
        private final Tier tier;

        Covered(ColoredPartItem<?> item, Tier tier) {
            super(item);
            this.tier = tier;
        }

        @Override public Tier tier() { return tier; }

        @Override public boolean changeColor(AEColor color, Player who) {
            return recolor(this, tier, color, this::setPartItem);
        }

        @Override public void getBoxes(IPartCollisionHelper boxes, Predicate<Direction> connections) {
            super.getBoxes(new CableBoxes(this, boxes, tier), connections);
        }
    }
}
