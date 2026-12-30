package dev.ae2compression;

import appeng.blockentity.misc.InscriberRecipes;
import appeng.core.definitions.AEItems;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.items.IItemHandler;

/** The public inventory never exposes the card slots. Shared mode also accepts full ME patterns. */
record MachineInventory(CombinedInscriberEntity machine, Direction side) implements IItemHandler {
    @Override public int getSlots() { return 4; }
    @Override public int getSlotLimit(int slot) { return slot == 3 ? 64 : machine.inputLimit(); }
    @Override public ItemStack getStackInSlot(int slot) {
        return !machine.isRemoved() && slot >= 0 && slot < 4 && machine.visible(slot, side) ? machine.stack(slot) : ItemStack.EMPTY;
    }
    @Override public boolean isItemValid(int slot, ItemStack stack) {
        return slot >= 0 && slot < 3 && machine.visible(slot, side) && machine.canPlaceItem(slot, stack);
    }
    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (machine.isRemoved() || stack.isEmpty() || !isItemValid(slot, stack)) return stack;
        var current = machine.stack(slot);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, stack)) return stack;
        int n = Math.min(stack.getCount(), Math.min(getSlotLimit(slot), stack.getMaxStackSize()) - current.getCount());
        if (n <= 0) return stack;
        if (!simulate) machine.setItem(slot, stack.copyWithCount(current.getCount() + n));
        return stack.copyWithCount(stack.getCount() - n);
    }
    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (!machine.canExtractOutput() || slot != 3 || amount <= 0 || !machine.visible(slot, side)) return ItemStack.EMPTY;
        var out = machine.stack(3);
        return simulate ? out.copyWithCount(Math.min(amount, out.getCount())) : machine.removeItem(3, amount);
    }

    // Test partial sets in either orientation, including when a provider sends the bottom item first.
    static boolean accepts(CombinedInscriberEntity machine, int slot, ItemStack stack) {
        var top = slot == 0 ? stack : machine.stack(0);
        var middle = slot == 1 ? stack : machine.stack(1);
        var bottom = slot == 2 ? stack : machine.stack(2);
        if (AEItems.NAME_PRESS.is(top) || AEItems.NAME_PRESS.is(bottom))
            return (top.isEmpty() || AEItems.NAME_PRESS.is(top)) && (bottom.isEmpty() || AEItems.NAME_PRESS.is(bottom));
        for (var holder : InscriberRecipes.getRecipes(machine.getLevel())) {
            var r = holder.value();
            if (!possible(r.getMiddleInput(), middle)) continue;
            if (possible(r.getTopOptional(), top) && possible(r.getBottomOptional(), bottom)
                    || possible(r.getTopOptional(), bottom) && possible(r.getBottomOptional(), top)) return true;
        }
        return false;
    }

    private static boolean possible(Ingredient ingredient, ItemStack stack) {
        return stack.isEmpty() || ingredient.test(stack);
    }
}
