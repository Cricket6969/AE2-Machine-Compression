package dev.ae2compression;

import appeng.core.definitions.AEItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class InscriberMenu extends AbstractContainerMenu {
    static final int EXPORT = 0, SIDES = 1, BUFFER = 2, BUFFER_BACK = 3;
    private static final int FIELDS = 7;
    private final Tier tier;
    private final int machineSlots;
    private final int capacityCards;
    private final CombinedInscriberEntity machine;
    private final ContainerData data;

    public InscriberMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, inv.player.level().getBlockEntity(buf.readBlockPos()) instanceof CombinedInscriberEntity be
                ? be : null, buf.readEnum(Tier.class), true, buf.readVarInt(), buf.readVarInt());
    }

    public InscriberMenu(int id, Inventory inv, CombinedInscriberEntity machine) {
        this(id, inv, machine, machine.tier(), false, machine.cardSlots(), machine.menuCards());
    }

    InscriberMenu(int id, Inventory inv, CombinedInscriberEntity machine, Tier tier, boolean client, int capacityCards, int shown) {
        super(Compression.MENU.get(), id);
        this.machine = machine;
        // The server sends the tier explicitly so the slot layout is stable even if the
        // client has not received the block entity yet.
        this.tier = tier;
        if (capacityCards < 0 || shown < capacityCards || shown > MachineConfig.MAX_CARDS)
            throw new IllegalArgumentException("Invalid upgrade panel size");
        this.capacityCards = capacityCards;
        machineSlots = 4 + shown;
        // Client predictions must never overwrite the block entity used for world rendering.
        Container inventory = client ? new SimpleContainer(machineSlots) : machine;
        data = client ? new SimpleContainerData(FIELDS) : new ContainerData() {
            @Override public int getCount() { return FIELDS; }
            @Override public void set(int i, int value) {}
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> machine.capacity();
                    case 1 -> machine.batch();
                    case 2 -> machine.progress();
                    case 3 -> machine.pressStep();
                    case 4 -> machine.autoExport() ? 1 : 0;
                    case 5 -> machine.separateSides() ? 1 : 0;
                    case 6 -> machine.inputLimit();
                    default -> throw new IndexOutOfBoundsException(i);
                };
            }
        };
        addDataSlots(data);

        addMachineSlot(inventory, 0, 39, 23);
        addMachineSlot(inventory, 1, 63, 39);
        addMachineSlot(inventory, 2, 39, 55);
        addMachineSlot(inventory, 3, 113, 40);
        if (client) {
            // AE2's panel counts AppEngSlots. Keep these backed by synchronized
            // menu contents only, independently of the client block entity.
            var cards = new appeng.util.inv.AppEngInternalInventory(null, shown, 1);
            for (int i = 0; i < shown; i++) {
                int cardIndex = i;
                addSlot(new appeng.menu.slot.AppEngSlot(cards, i) {
                    @Override public boolean mayPlace(ItemStack stack) {
                        return cardIndex < capacityCards && !locked() && AEItems.SPEED_CARD.is(stack);
                    }
                    @Override public boolean mayPickup(Player player) { return !locked(); }
                }.setNotDraggable());
            }
        } else {
            for (int i = 0; i < shown; i++)
                addMachineSlot(inventory, 4 + i, 175 + 18 * (i / 8), 6 + 18 * (i % 8));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, 9 + row * 9 + col, 8 + col * 18, 94 + row * 18));
            }
        }
        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 8 + i * 18, 152));
    }

    private void addMachineSlot(Container inventory, int machineIndex, int x, int y) {
        addSlot(new Slot(inventory, machineIndex, x, y) {
            @Override public boolean mayPlace(ItemStack stack) {
                if (machineIndex == 3 || locked() || machineIndex >= 4 && !AEItems.SPEED_CARD.is(stack)) return false;
                return machine == null || machine.canPlaceItem(machineIndex, stack);
            }

            @Override public boolean mayPickup(Player player) {
                return machineIndex == 3 || !locked() && (machine == null
                        || machine.canTakeItem(player.getInventory(), machineIndex, getItem()));
            }

            @Override public int getMaxStackSize() { return machineIndex >= 4 ? 1 : 64; }
        });
    }

    private boolean locked() { return batch() > 0 && pressStep() < 9; }
    int shownCards() { return machineSlots - 4; }
    int cardLimit() { return capacityCards; }
    public Tier tier() { return tier; }
    public int capacity() { return data.get(0); }
    public int batch() { return data.get(1); }
    public int progress() { return data.get(2); }
    public int pressStep() { return data.get(3); }
    public boolean autoExport() { return data.get(4) != 0; }
    public int inputLimit() { return data.get(6); }
    public boolean separateSides() { return data.get(5) != 0; }

    @Override public boolean stillValid(Player player) {
        return machine != null && machine.stillValid(player);
    }

    @Override public boolean clickMenuButton(Player player, int action) {
        if (player.level().isClientSide || !stillValid(player)) return false;
        switch (action) {
            case EXPORT -> machine.setAutoExport(!machine.autoExport());
            case SIDES -> machine.setSeparateSides(!machine.separateSides());
            case BUFFER, BUFFER_BACK -> machine.cycleInputLimit(action == BUFFER_BACK);
            default -> { return false; }
        }
        machine.setChanged();
        broadcastChanges();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var source = slots.get(index);
        if (!source.hasItem() || !source.mayPickup(player)) return ItemStack.EMPTY;
        var stack = source.getItem();
        var original = stack.copy();
        if (index < machineSlots) {
            if (!moveItemStackTo(stack, machineSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // moveItemStackTo merges into occupied slots without checking mayPlace.
            // safeInsert checks machine locks and the one-card limit on every transfer.
            boolean upgrade = AEItems.SPEED_CARD.is(stack);
            int start = upgrade ? 4 : 0;
            int end = upgrade ? 4 + capacityCards : 3;
            for (int i = start; i < end && !stack.isEmpty(); i++) slots.get(i).safeInsert(stack);
            if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return original;
    }
}
