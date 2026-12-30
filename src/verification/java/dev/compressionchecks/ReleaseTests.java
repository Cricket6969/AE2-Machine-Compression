package dev.compressionchecks;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import appeng.api.config.Actionable;
import appeng.api.config.PowerUnit;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.StorageCells;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.blockentity.networking.EnergyCellBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEItems;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@Mod("compressionchecks")
@GameTestHolder("compressionchecks")
@PrefixGameTestTemplate(false)
public class ReleaseTests {
    static final boolean WRITE = Boolean.getBoolean("compressionchecks.legacy");
    static final BlockPos POS = new BlockPos(4, 2, 4);

    static BlockEntity place(GameTestHelper h, BlockPos pos, String name) {
        var id = ResourceLocation.fromNamespaceAndPath("ae2compression", name);
        h.setBlock(pos, BuiltInRegistries.BLOCK.getOptional(id).orElseThrow());
        return h.getBlockEntity(pos);
    }

    @GameTest(template = "empty")
    public static void packagedMachines(GameTestHelper h) {
        var file = ModList.get().getModFileById("ae2compression").getFile();
        h.assertTrue(file.getFileName().equals(System.getProperty("compressionchecks.jar")),
                "Loaded unexpected addon " + file.getFileName());
        var level = h.getLevel();
        var press = place(h, POS, "netherite_inscriber");
        var provider = place(h, POS.east(2), "netherite_pattern_provider");
        var iface = place(h, POS.west(2), "netherite_interface");
        var pattern = PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT), 1)),
                List.of(new GenericStack(AEItemKey.of(Items.GOLD_NUGGET), 9)));
        var stock = new GenericStack(AEItemKey.of(Items.DIAMOND), 27);
        var path = Path.of("../legacyRun/machines.nbt");
        try {
            if (WRITE) {
                Container slots = (Container) press;
                slots.setItem(0, AEItems.LOGIC_PROCESSOR_PRESS.stack());
                slots.setItem(1, new ItemStack(Items.GOLD_INGOT, 37));
                slots.setItem(7, AEItems.SPEED_CARD.stack());
                ((PatternProviderBlockEntity) provider).getTerminalPatternInventory().setItemDirect(107, pattern);
                var logic = ((InterfaceBlockEntity) iface).getInterfaceLogic();
                logic.getConfig().setStack(26, stock);
                logic.getStorage().setStack(26, stock);
                var data = new CompoundTag();
                data.putString("source", file.getFileName());
                data.put("press", press.saveWithFullMetadata(level.registryAccess()));
                data.put("provider", provider.saveWithFullMetadata(level.registryAccess()));
                data.put("interface", iface.saveWithFullMetadata(level.registryAccess()));
                // The Drive and Energy Cell were introduced after the 1.5 beta.
                if (BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse("ae2compression:netherite_drive"))) {
                    var drive = (DriveBlockEntity) place(h, POS.north(2), "netherite_drive");
                    var cell = AEItems.ITEM_CELL_1K.stack();
                    var inventory = StorageCells.getCellInventory(cell, null);
                    h.assertTrue(inventory.insert(AEItemKey.of(Items.DIAMOND), 321, Actionable.MODULATE,
                            IActionSource.empty()) == 321, "Could not fill migration cell");
                    inventory.persist();
                    drive.getInternalInventory().setItemDirect(69, cell);
                    drive.setPriority(37);
                    var energy = (EnergyCellBlockEntity) place(h, POS.south(2), "netherite_dense_energy_cell");
                    energy.injectAEPower(1234567, Actionable.MODULATE);
                    data.put("drive", drive.saveWithFullMetadata(level.registryAccess()));
                    data.put("energy", energy.saveWithFullMetadata(level.registryAccess()));
                }
                NbtIo.write(data, path);
            }
            if (!Files.isRegularFile(path)) throw new IOException("Run with -PwriteLegacy on the earlier release first");
            var data = NbtIo.read(path);
            if (!WRITE) h.assertTrue(!data.getString("source").equals(file.getFileName()), "Expected an earlier fixture");
            Container restored = (Container) restore(h, press, data.getCompound("press"));
            var oldProvider = (PatternProviderBlockEntity) restore(h, provider, data.getCompound("provider"));
            var oldInterface = ((InterfaceBlockEntity) restore(h, iface, data.getCompound("interface"))).getInterfaceLogic();
            h.assertTrue(AEItems.LOGIC_PROCESSOR_PRESS.is(restored.getItem(0))
                    && ItemStack.matches(restored.getItem(1), new ItemStack(Items.GOLD_INGOT, 37))
                    && AEItems.SPEED_CARD.is(restored.getItem(7)), "Lost Inscriber inventory or upgrades");
            h.assertTrue(ItemStack.matches(pattern, oldProvider.getTerminalPatternInventory().getStackInSlot(107)),
                    "Lost last pattern on migration");
            h.assertTrue(stock.equals(oldInterface.getConfig().getStack(26))
                    && stock.equals(oldInterface.getStorage().getStack(26)), "Lost final request or buffer");
            if (data.contains("drive")) {
                var drive = (DriveBlockEntity) restore(h, place(h, POS.north(2), "netherite_drive"), data.getCompound("drive"));
                var cell = StorageCells.getCellInventory(drive.getInternalInventory().getStackInSlot(69), null);
                h.assertTrue(drive.getPriority() == 37 && cell != null && cell.extract(AEItemKey.of(Items.DIAMOND),
                        1000, Actionable.SIMULATE, IActionSource.empty()) == 321, "Lost stored items or Drive priority");
                var energy = (EnergyCellBlockEntity) restore(h, place(h, POS.south(2), "netherite_dense_energy_cell"),
                        data.getCompound("energy"));
                h.assertTrue(energy.getAECurrentPower() == 1234567, "Lost Energy Cell charge");
                LogUtils.getLogger().info("Verification: restored 321 diamonds in bay 70 and 1234567 AE");
            }
            LogUtils.getLogger().info("Verification: {} -> {} inventories restored", data.getString("source"), file.getFileName());
            h.succeed();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    // Run alone. This changes the server's live recipes, not just a recipe cache or a mock.
    @GameTest(template = "empty", batch = "reload", timeoutTicks = 800)
    public static void replaceInFlightRecipe(GameTestHelper h) {
        var be = place(h, POS, "netherite_inscriber");
        var level = h.getLevel();
        var server = level.getServer();
        var slots = (Container) be;
        var power = level.getCapability(Capabilities.EnergyStorage.BLOCK, be.getBlockPos(), null);
        slots.setItem(1, new ItemStack(Items.CLAY_BALL, 2));
        power.receiveEnergy((int) PowerUnit.AE.convertTo(PowerUnit.FE, 40), false);
        h.runAfterDelay(5, () -> {
            var old = be.saveWithoutMetadata(level.registryAccess());
            h.assertTrue(old.getInt("Batch") == 2 && old.getInt("PaidTicks") == 1
                    && old.getCompound("Work").getCompound("Result").getString("id").equals("minecraft:brick"),
                    "Expected the original recipe paused after one paid step");
            String name = "compression-reload-test";
            var root = server.getWorldPath(LevelResource.DATAPACK_DIR).resolve(name);
            var recipe = root.resolve("data/compressionchecks/recipe/reload.json");
            try {
                Files.createDirectories(recipe.getParent());
                Files.writeString(root.resolve("pack.mcmeta"), """
                        {"pack":{"pack_format":48,"description":"Isolated reload fixture"}}
                        """);
                Files.writeString(recipe, """
                        {"type":"ae2:inscriber","ingredients":{"middle":{"item":"minecraft:clay_ball"}},
                         "mode":"inscribe","result":{"id":"minecraft:flint","count":2}}
                        """);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            var repo = server.getPackRepository();
            repo.reload();
            var ids = new ArrayList<>(repo.getSelectedIds());
            String id = "file/" + name;
            h.assertTrue(repo.isAvailable(id), "Missing reload fixture " + root);
            // An existing test world may already list the pack below the built-in recipe.
            ids.remove(id);
            ids.add(id);
            var reload = server.reloadResources(ids);
            h.succeedWhen(() -> {
                h.assertTrue(reload.isDone(), "Waiting for reload");
                reload.join();
                var live = server.getRecipeManager().byKey(ResourceLocation.parse("compressionchecks:reload"))
                        .orElseThrow().value().getResultItem(level.registryAccess());
                h.assertTrue(ItemStack.matches(live, new ItemStack(Items.FLINT, 2)),
                        "Reload fixture did not override the original recipe, saw " + live);
                var data = be.saveWithoutMetadata(level.registryAccess());
                if (power.getEnergyStored() == 0 && data.getInt("Batch") == 0 && slots.getItem(3).isEmpty()) {
                    h.assertTrue(slots.getItem(1).getCount() == 2 && data.getInt("PaidTicks") == 0,
                            "Inputs were lost or work was carried over");
                    power.receiveEnergy(100000, false);
                }
                h.assertTrue(slots.getItem(1).isEmpty() && ItemStack.matches(slots.getItem(3),
                        new ItemStack(Items.FLINT, 4)), "Waiting for four new results, saw " + slots.getItem(3)
                                + ", batch " + data.getInt("Batch") + ", paid " + data.getInt("PaidTicks")
                                + ", energy " + power.getEnergyStored());
                LogUtils.getLogger().info("Verification: live reload retained both inputs and produced four flint");
            });
        });
    }

    private static BlockEntity restore(GameTestHelper h, BlockEntity current, CompoundTag data) {
        return BlockEntity.loadStatic(current.getBlockPos(), current.getBlockState(), data, h.getLevel().registryAccess());
    }
}
