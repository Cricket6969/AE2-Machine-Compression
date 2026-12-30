package dev.ae2compression;

import java.util.EnumSet;
import java.util.List;
import appeng.blockentity.AEBaseBlockEntity;
import appeng.api.networking.*;
import appeng.api.orientation.BlockOrientation;

import appeng.api.upgrades.IUpgradeableObject;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.UpgradeInventories;
import appeng.api.util.AECableType;
import appeng.core.definitions.AEItems;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

public final class CombinedInscriberEntity extends AEBaseBlockEntity implements WorldlyContainer, MenuProvider, IInWorldGridNodeHost, IUpgradeableObject {
    final IManagedGridNode node = GridHelper.createManagedNode(this, (owner, gridNode) -> owner.markDirty())
            .setInWorldNode(true).setIdlePowerUsage(0);
    final InscriberPower energy = new InscriberPower(this);
    private final NonNullList<ItemStack> stacks = NonNullList.withSize(4, ItemStack.EMPTY);
    private IUpgradeInventory upgrades;
    private int configuredSlots;
    // Cards in excess of a lowered capacity stay accessible for removal only.
    private NonNullList<ItemStack> overflow = NonNullList.create();
    private final Tier tier;
    private Direction facing;
    private boolean autoExport, separate;
    private boolean exporting;
    private int batch, progress, pressStep, paidTicks;
    private final MachineConfig config;
    private int pressStride = 1;
    private int cycleRemainder;
    private boolean shortReturn;
    private Work work;
    private int revision = -1;
    private boolean dirty = true;

    public CombinedInscriberEntity(BlockPos pos, BlockState state) {
        super(Compression.ENTITY.get(), pos, state);
        tier = ((InscriberBlock) state.getBlock()).tier;
        config = MachineConfig.of(tier);
        configureSlots(tier.cardSlots());
        node.setVisualRepresentation(state.getBlock());
        orient();
    }

    private void configureSlots(int count) {
        configuredSlots = Math.clamp(count, 0, MachineConfig.MAX_CARDS);
        upgrades = UpgradeInventories.forMachine(getBlockState().getBlock(), configuredSlots, this::setChanged);
    }

    int menuCards() {
        int count = overflow.size();
        while (count > 0 && overflow.get(count - 1).isEmpty()) count--;
        return configuredSlots + count;
    }

    void writeMenuData(net.minecraft.network.RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition).writeEnum(tier);
        buf.writeVarInt(configuredSlots);
        buf.writeVarInt(menuCards());
    }

    private void orient() {
        facing = getBlockState().getValue(InscriberBlock.FACING);
        node.setExposedOnSides(EnumSet.complementOf(EnumSet.of(facing)));
    }
    @Override public IGridNode getGridNode(Direction side) { return side == facing ? null : node.getNode(); }
    @Override public AECableType getCableConnectionType(Direction side) { return AECableType.COVERED; }
    @Override public void setRemoved() { node.destroy(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { node.destroy(); super.onChunkUnloaded(); }

    public Tier tier() { return tier; }
    public int cardSlots() { return configuredSlots; }
    // Query the native cached count even while public upgrade insertion is locked.
    int installedCards() { return upgrades.getInstalledUpgrades(AEItems.SPEED_CARD); }
    public int capacity() { return config.batch.get(); }
    int pressStride() { return pressStride; }
    public int batch() { return batch; }
    public int progress() { return progress; }
    public int pressStep() { return pressStep; }
    // AE2's UpgradeCardItem handles alternate use and returns the remainder to the correct hand.
    @Override public IUpgradeInventory getUpgrades() {
        return isRemoved() || !tier.active() || locked() ? UpgradeInventories.empty() : upgrades;
    }
    public ItemStack stack(int i) {
        if (i < 4) return stacks.get(i);
        if (i < 4 + configuredSlots) return upgrades.getStackInSlot(i - 4);
        return overflow.get(i - 4 - configuredSlots);
    }
    // AE2's toolbar setting only limits new automated insertions. Existing stacks stay intact.
    private int inputLimit = 64;
    public int inputLimit() { return inputLimit; }
    void cycleInputLimit(boolean reverse) {
        inputLimit = switch (inputLimit) {
            case 1 -> reverse ? 64 : 4;
            case 4 -> reverse ? 1 : 64;
            default -> reverse ? 4 : 1;
        };
    }
    public boolean autoExport() { return autoExport; }
    public boolean separateSides() { return separate; }
    public void setAutoExport(boolean value) { autoExport = value; markDirty(); }
    public void setSeparateSides(boolean value) { separate = value; markDirty(); }

    // Step 1 is the last paid processing tick. Step 9 is the midpoint at every speed.
    // Once the output exists, only animation remains, even if the output is removed.
    private boolean locked() { return batch > 0 && pressStep < 9; }

    void tick() {
        if (level.isClientSide) {
            // At seven cards every tick already has a server update (close, commit, reset).
            // Predicting ahead here could skip the entire closing stroke before rendering.
            if (pressStride == 8) return;
            if (pressStep > 0) pressStep = (pressStep + pressStride) > 16 ? 0 : pressStep + pressStride;
            return;
        }
        if (!tier.active()) return;
        if (facing != getBlockState().getValue(InscriberBlock.FACING)) orient();
        if (!node.isReady()) node.create(level, worldPosition);
        boolean reload = revision != Compression.recipeRevision;
        revision = Compression.recipeRevision;
        if (locked() && (work == null || !work.unchanged(this) || work.limit(this) < batch
                || reload && !work.stillValid(this, batch))) {
            reset();
        } else if (pressStep > 0) {
            pressStep += pressStride;
            if (pressStep > 16) reset();
            else if (pressStep == 9) {
                commit();
                if (shortReturn) finishFastCycle();
            }
            markDirty();
        } else {
            if (batch == 0 && (dirty || reload)) {
                work = Work.find(this);
                if (work != null && work.limit(this) <= 0) work = null;
                dirty = false;
            }
            if (work != null) process();
        }
        if (autoExport && !stack(3).isEmpty() && (pressStep == 9 || level.getGameTime() % config.exportInterval.get() == 0)) export();
    }

    private void process() {
        int duration = work.processingTicks(config);
        int step = work.stepAE(paidTicks, duration, config.energy.get());
        int paid = energy.pay(step, batch == 0 ? work.limit(this) : batch, batch == 0, node);
        if (paid == 0) return;
        boolean starting = batch == 0;
        batch = paid;
        paidTicks++;
        progress = config.time.get() == 100 ? work.unitsAfter(paidTicks, duration)
                : Math.max(1, paidTicks * 200 / duration);
        if (paidTicks >= duration) {
            progress = 201;
            // Capture the return speed too. Cards can be removed after the output appears.
            pressStride = config.pressTicks.get() == 0 ? work.pressStride() : 16 / config.pressTicks.get();
            pressStep = 1;
            int cards = installedCards();
            if (cards > 7 && config.pressTicks.get() == 0) {
                // Seven cards take three ticks. Average 21/cards ticks at normal
                // processing time, carrying fractions across cycles. At most one
                // full operation per server tick. Never skip payment or validation.
                cycleRemainder = cycleRemainder % cards + Math.max(0, 21 - cards);
                int strokes = cycleRemainder / cards;
                cycleRemainder %= cards;
                shortReturn = strokes == 1;
                if (strokes == 0) {
                    commit();
                    finishFastCycle();
                }
            }
        }
        if (starting || pressStep == 1) syncVisual();
        markDirty();
    }

    private void finishFastCycle() {
        reset();
        if (autoExport && !stack(3).isEmpty()) export();
    }

    private void commit() {
        if (!work.stillValid(this, batch)) {
            reset();
            return;
        }
        var result = work.result().copyWithCount(stack(3).getCount() + batch * work.result().getCount());
        if (work.press()) {
            stack(0).shrink(batch);
            stack(2).shrink(batch);
        }
        stack(1).shrink(batch);
        stacks.set(3, result);
        work = null;
        progress = 0;
        setChanged();
    }

    private void reset() {
        work = null;
        batch = progress = pressStep = paidTicks = 0;
        pressStride = 1;
        shortReturn = false;
        setChanged();
    }

    private void export() {
        for (Direction side : Direction.values()) {
            if (!visible(3, side)) continue;
            var pos = worldPosition.relative(side);
            if (!level.hasChunkAt(pos)) continue;
            var target = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side.getOpposite());
            if (target == null) continue;
            exportTo(target);
            if (stack(3).isEmpty() || isRemoved()) return;
        }
    }

    boolean canExtractOutput() { return !isRemoved() && !exporting; }

    void exportTo(IItemHandler target) {
        if (!canExtractOutput() || stack(3).isEmpty()) return;
        // A neighbor can synchronously pull from us inside its insertion callback.
        // Reserve the offered stack until the neighbor returns the unaccepted portion.
        exporting = true;
        try {
            var remaining = ItemHandlerHelper.insertItemStacked(target, stack(3).copy(), false);
            if (remaining.getCount() < stack(3).getCount()) setItem(3, remaining);
        } finally {
            exporting = false;
        }
    }

    IItemHandler itemsFor(Direction side) { return new MachineInventory(this, side); }
    boolean visible(int slot, Direction side) {
        if (!separate || side == null) return slot < 4;
        return switch (BlockOrientation.get(getBlockState()).getRelativeSide(side)) {
            case TOP -> slot == 0;
            case BOTTOM -> slot == 2;
            default -> slot == 1 || slot == 3;
        };
    }

    @Override public int[] getSlotsForFace(Direction side) {
        if (!separate) return new int[]{0, 1, 2, 3};
        return switch (BlockOrientation.get(getBlockState()).getRelativeSide(side)) {
            case TOP -> new int[]{0};
            case BOTTOM -> new int[]{2};
            default -> new int[]{1, 3};
        };
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack item, Direction face) {
        return visible(slot, face) && stack(slot).getCount() < inputLimit && canPlaceItem(slot, item);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canExtractOutput() && slot == 3 && visible(slot, side);
    }
    @Override public boolean canPlaceItem(int slot, ItemStack item) {
        if (isRemoved() || !tier.active() || locked() || slot < 0 || slot >= getContainerSize() || slot == 3 || item.isEmpty()) return false;
        if (slot >= 4) return slot < 4 + configuredSlots && AEItems.SPEED_CARD.is(item)
                && installedCards() < config.cards.get();
        return level != null && MachineInventory.accepts(this, slot, item);
    }
    @Override public boolean canTakeItem(Container dest, int slot, ItemStack item) { return slot == 3 ? canExtractOutput() : !isRemoved() && !locked(); }
    @Override public int getMaxStackSize() { return 64; }
    @Override public int getContainerSize() { return 4 + configuredSlots + overflow.size(); }
    @Override public boolean isEmpty() { return upgrades.isEmpty() && overflow.stream().allMatch(ItemStack::isEmpty) && stacks.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int i) { return stack(i); }
    @Override public void setItem(int i, ItemStack item) {
        if (i >= 4 + configuredSlots) {
            if (item.isEmpty()) {
                overflow.set(i - 4 - configuredSlots, ItemStack.EMPTY);
                setChanged();
            }
            return;
        }
        if (i >= 4) {
            if (item.isEmpty() || (AEItems.SPEED_CARD.is(item) && item.getCount() == 1))
                upgrades.setItemDirect(i - 4, item);
            return;
        }
        stacks.set(i, item);
        setChanged();
    }
    @Override public ItemStack removeItem(int i, int count) {
        if (i >= 4 + configuredSlots) {
            var result = ContainerHelper.removeItem(overflow, i - 4 - configuredSlots, count);
            if (!result.isEmpty()) setChanged();
            return result;
        }
        if (i >= 4) return upgrades.extractItem(i - 4, count, false);
        var removed = ContainerHelper.removeItem(stacks, i, count);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }
    @Override public ItemStack removeItemNoUpdate(int i) {
        dirty = true;
        if (i >= 4 + configuredSlots) return ContainerHelper.takeItem(overflow, i - 4 - configuredSlots);
        if (i >= 4) return upgrades.extractItem(i - 4, 1, false);
        return ContainerHelper.takeItem(stacks, i);
    }
    @Override protected Item getItemFromBlockEntity() { return getBlockState().getBlock().asItem(); }

    // AE2's wrench collects drops, clears the inventory, then removes the block.
    // Use the physical slots even during a locked batch or after a capacity reduction.
    @Override public void addAdditionalDrops(Level world, BlockPos pos, List<ItemStack> drops) {
        super.addAdditionalDrops(world, pos, drops);
        for (int i = 0; i < getContainerSize(); i++) {
            var item = stack(i);
            if (!item.isEmpty()) drops.add(item.copy());
        }
    }

    @Override public void clearContent() {
        stacks.clear();
        // Keep indices valid until any open menus have closed.
        java.util.Collections.fill(overflow, ItemStack.EMPTY);
        upgrades.clear();
        reset();
    }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public InscriberMenu createMenu(int id, Inventory inv, Player player) { return new InscriberMenu(id, inv, this); }

    void markDirty() { super.setChanged(); }
    @Override public void setChanged() {
        dirty = true;
        markDirty();
        syncVisual();
    }
    private void syncVisual() {
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup) {
        var data = new CompoundTag();
        data.putInt("Step", pressStep);
        data.putInt("Stride", pressStride);
        data.putInt("Batch", batch);
        data.putInt("CardSlots", configuredSlots);
        upgrades.writeToNBT(data, "Cards", lookup);
        for (int i = 0; i < 4; i++) data.put("Slot" + i, stack(i).saveOptional(lookup));
        return data;
    }
    @Override public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket packet,
                                       HolderLookup.Provider lookup) {
        handleUpdateTag(packet.getTag(), lookup);
    }
    private void readPress(CompoundTag data) {
        pressStep = data.getInt("Step");
        pressStride = switch (data.getInt("Stride")) {
            case 2, 4, 8 -> data.getInt("Stride");
            default -> 1; // Includes saves from before the optional tiers.
        };
        batch = data.getInt("Batch");
    }
    @Override public void handleUpdateTag(CompoundTag data, HolderLookup.Provider lookup) {
        readPress(data);
        if (data.getInt("CardSlots") != configuredSlots) configureSlots(data.getInt("CardSlots"));
        // AE2 writes occupied slots only. Clear stale client stacks on removal.
        upgrades.clear();
        upgrades.readFromNBT(data, "Cards", lookup);
        for (int i = 0; i < 4; i++) stacks.set(i, ItemStack.parseOptional(lookup, data.getCompound("Slot" + i)));
    }
    @Override public void saveAdditional(CompoundTag data, HolderLookup.Provider lookup) {
        super.saveAdditional(data, lookup);
        node.saveToNBT(data);
        // Keep the original save format with cards in slots 4 and up.
        var items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) items.set(i, stack(i));
        ContainerHelper.saveAllItems(data, items, lookup);
        data.putDouble("AE", energy.storedAE());
        data.putBoolean("Export", autoExport);
        data.putBoolean("Separate", separate);
        data.putInt("InputLimit", inputLimit);
        data.putInt("Batch", batch);
        data.putInt("Progress", progress);
        data.putInt("CycleRemainder", cycleRemainder);
        data.putBoolean("ShortReturn", shortReturn);
        data.putInt("PaidTicks", paidTicks);
        data.putInt("TimePercent", config.time.get());
        data.putInt("EnergyPercent", config.energy.get());
        data.putInt("Step", pressStep);
        data.putInt("Stride", pressStride);
        if (locked() && work != null) data.put("Work", work.save(lookup));
    }
    @Override public void loadTag(CompoundTag data, HolderLookup.Provider lookup) {
        super.loadTag(data, lookup);
        node.loadFromNBT(data);
        var items = NonNullList.withSize(4 + MachineConfig.MAX_CARDS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(data, items, lookup);
        overflow = NonNullList.create();
        for (int i = 4 + configuredSlots; i < items.size(); i++) {
            if (items.get(i).isEmpty()) continue;
            int free = 4;
            while (free < 4 + configuredSlots && !items.get(free).isEmpty()) free++;
            if (free < 4 + configuredSlots) items.set(free, items.get(i));
            else overflow.add(items.get(i));
        }
        for (int i = 0; i < 4; i++) stacks.set(i, items.get(i));
        for (int i = 0; i < upgrades.size(); i++) upgrades.setItemDirect(i, items.get(4 + i));
        energy.restore(data.getDouble("AE"));
        autoExport = data.getBoolean("Export");
        separate = data.getBoolean("Separate");
        int limit = data.getInt("InputLimit");
        inputLimit = limit == 1 || limit == 4 ? limit : 64;
        readPress(data);
        progress = data.getInt("Progress");
        work = data.contains("Work") ? Work.load(data.getCompound("Work"), lookup) : null;
        // Pre-1.3 saves stored progress in work units. A changed price or time must
        // never turn a partially paid operation into a free result.
        cycleRemainder = Math.clamp(data.getInt("CycleRemainder"), 0, MachineConfig.MAX_CARDS - 1);
        shortReturn = data.getBoolean("ShortReturn") && pressStep == 1;
        paidTicks = data.getInt("PaidTicks");
        if (work != null && !data.contains("PaidTicks") && work.speed() > 0)
            paidTicks = Math.ceilDiv(progress, work.speed());
        if (!tier.active() || (work != null && pressStep == 0 && (work.speed() <= 0
                || paidTicks < 0 || paidTicks >= work.processingTicks(config)
                || (data.contains("TimePercent") ? data.getInt("TimePercent") : 100) != config.time.get()
                || (data.contains("EnergyPercent") ? data.getInt("EnergyPercent") : 100) != config.energy.get()))) {
            batch = progress = pressStep = paidTicks = 0;
            shortReturn = false;
            work = null;
        }
        revision = -1;
        dirty = true;
    }
}
