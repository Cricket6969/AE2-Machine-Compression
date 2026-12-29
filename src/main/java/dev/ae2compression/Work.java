package dev.ae2compression;

import appeng.blockentity.misc.InscriberRecipes;
import appeng.core.definitions.AEItems;
import appeng.recipes.handlers.InscriberProcessType;
import appeng.recipes.handlers.InscriberRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** A single immutable recipe decision for all lanes. Keep the actual input components for revalidation. */
record Work(String id, ItemStack top, ItemStack middle, ItemStack bottom, ItemStack result, boolean press, int speed) {
    private static final int[] SPEED = {2, 3, 5, 10, 50, 84, 125, 250};

    int processingTicks(MachineConfig config) {
        return Math.ceilDiv((200 / speed + 1) * config.time.get(), 100);
    }

    // Distribute the same total work over the configured duration, largest steps first.
    // In particular, five cards still pay 84 + 83 + 83 units at the default speed.
    int unitsAfter(int ticks, int duration) {
        int total = speed >= 50 ? 250 : (200 / speed + 1) * speed;
        return ticks * (total / duration) + Math.min(ticks, total % duration);
    }

    int stepAE(int ticks, int duration, int percent) {
        long total = (long) unitsAfter(duration, duration) * percent / 10;
        if (percent == 100 && duration == 200 / speed + 1)
            return 10 * (unitsAfter(ticks + 1, duration) - unitsAfter(ticks, duration));
        return (int) (Math.ceilDiv(total * (ticks + 1), duration) - Math.ceilDiv(total * ticks, duration));
    }

    int pressStride() {
        return switch (speed) {
            case 84 -> 2;
            case 125 -> 4;
            case 250 -> 8;
            default -> 1;
        };
    }

    static Work find(CombinedInscriberEntity be) {
        if (be.stack(1).isEmpty()) return null;
        var level = be.getLevel();
        var recipe = InscriberRecipes.findRecipe(level, be.stack(1), be.stack(0), be.stack(2), true);
        if (recipe == null || recipe.getResultItem().isEmpty()) return null;
        String id = "";
        for (var holder : InscriberRecipes.getRecipes(level)) {
            if (holder.value() == recipe) {
                id = holder.id().toString();
                break;
            }
        }
        // Dynamic name presses and unknown subclasses run one at a time.
        if (recipe.getClass() != InscriberRecipe.class) id = "";
        return new Work(id, be.stack(0).copy(), be.stack(1).copy(), be.stack(2).copy(),
                recipe.getResultItem().copy(), recipe.getProcessType() == InscriberProcessType.PRESS, speed(be));
    }

    private static int speed(CombinedInscriberEntity be) {
        int cards = 0;
        for (int i = 4; i < 4 + be.cardSlots(); i++) if (AEItems.SPEED_CARD.is(be.stack(i))) cards++;
        // Keep the existing work and energy table through seven cards. Additional
        // acceleration is applied to cycle timing, never to the per-craft charge.
        return SPEED[Math.min(cards, SPEED.length - 1)];
    }

    int limit(CombinedInscriberEntity be) {
        var out = be.stack(3);
        if (!out.isEmpty() && !ItemStack.isSameItemSameComponents(out, result)) return 0;
        int room = (Math.min(64, result.getMaxStackSize()) - out.getCount()) / result.getCount();
        int n = Math.min(room, Math.min(middle.getCount(), id.isEmpty() ? 1 : be.capacity()));
        if (press && !top.isEmpty()) n = Math.min(n, top.getCount());
        if (press && !bottom.isEmpty()) n = Math.min(n, bottom.getCount());
        return n;
    }

    boolean unchanged(CombinedInscriberEntity be) {
        return speed(be) == speed && ItemStack.matches(top, be.stack(0))
                && ItemStack.matches(middle, be.stack(1)) && ItemStack.matches(bottom, be.stack(2));
    }

    boolean stillValid(CombinedInscriberEntity be, int n) {
        if (!unchanged(be) || limit(be) < n) return false;
        Work live = find(be);
        return live != null && id.equals(live.id) && press == live.press && ItemStack.matches(result, live.result);
    }

    CompoundTag save(HolderLookup.Provider lookup) {
        var data = new CompoundTag();
        data.putString("Recipe", id);
        data.putInt("Speed", speed);
        data.putBoolean("Press", press);
        data.put("Top", top.saveOptional(lookup));
        data.put("Middle", middle.saveOptional(lookup));
        data.put("Bottom", bottom.saveOptional(lookup));
        data.put("Result", result.save(lookup));
        return data;
    }

    static Work load(CompoundTag data, HolderLookup.Provider lookup) {
        var result = ItemStack.parseOptional(lookup, data.getCompound("Result"));
        if (result.isEmpty()) return null;
        return new Work(data.getString("Recipe"), ItemStack.parseOptional(lookup, data.getCompound("Top")),
                ItemStack.parseOptional(lookup, data.getCompound("Middle")),
                ItemStack.parseOptional(lookup, data.getCompound("Bottom")), result,
                data.getBoolean("Press"), data.getInt("Speed"));
    }
}
