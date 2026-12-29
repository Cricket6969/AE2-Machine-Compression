package dev.ae2compression;

import appeng.core.definitions.AEBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.io.File;
import java.io.IOException;

// A photography bay in the disposable panel-test world, above the gameplay fixtures.
final class Showcase {
    private record View(String name, double x, double eye, double z, double targetX, int fov) {}
    private static final View[] VIEWS = {
            new View("lineup", .5, 2.85, -7.5, .5, 42),
            new View("alloys", -6.1, 1.94, -2.45, -2.8, 36),
            new View("metals", 6.35, 2.1, -2.6, 3.65, 36),
            new View("providers", .5, 3.4, -7, .5, 42),
            new View("interfaces", .5, 3.55, -7, .5, 40),
            new View("interface-alloys", -6.1, 2.45, -2.55, -2.85, 35),
            new View("machine-families", -1.65, 1.94, -3.55, .5, 32),
            new View("processing-tiers", .5, 2.8, -7.5, .5, 40),
            new View("network-tiers", .5, 2.65, -7.5, .5, 40),
            new View("power-tiers", .5, 3.25, -7.5, .5, 40),
            new View("crafting-cpu", -2.95, 2.45, -3.2, -.15, 33)
    };
    private static int frame, index;

    static boolean capture(Minecraft client, BlockPos fixture) {
        var view = VIEWS[index];
        if (frame++ == 0) {
            var origin = fixture.offset(0, 12, 12);
            client.options.hideGui = true;
            client.options.fov().set(view.fov);
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var level = player.serverLevel();
                player.closeContainer();
                player.setGameMode(GameType.SPECTATOR);
                if (view == VIEWS[0]) build(level, origin);
                if (view.name.equals("providers")) {
                    for (Tier t : Tier.enabled())
                        level.setBlockAndUpdate(origin.offset(4 - t.ordinal(), 0, 0), t.provider().defaultBlockState());
                }
                if (view.name.equals("interfaces")) {
                    for (Tier t : Tier.enabled())
                        level.setBlockAndUpdate(origin.offset(4 - t.ordinal(), 0, 0), t.iface().defaultBlockState());
                }
                if (view.name.equals("machine-families")) {
                    for (int x = -4; x <= 4; x++) level.removeBlock(origin.offset(x, 0, 0), false);
                    level.setBlockAndUpdate(origin.east(), Tier.COPPER.block().defaultBlockState());
                    level.setBlockAndUpdate(origin, Tier.DIAMOND.provider().defaultBlockState());
                    level.setBlockAndUpdate(origin.west(), Tier.UNOBTAINIUM.iface().defaultBlockState());
                }
                boolean cpu = view.name.equals("crafting-cpu");
                if (cpu) {
                    for (int x = -4; x <= 4; x++)
                        for (int y = 3; y >= 0; y--) level.removeBlock(origin.offset(x, y, 0), false);
                    level.setBlockAndUpdate(origin.west(), Tier.UNOBTAINIUM.processor().defaultBlockState());
                    level.setBlockAndUpdate(origin, Tier.DIAMOND.processor().defaultBlockState());
                    level.setBlockAndUpdate(origin.above(), AEBlocks.CRAFTING_STORAGE_256K.block().defaultBlockState());
                    level.setBlockAndUpdate(origin.above().west(), Tier.UNOBTAINIUM.processor().defaultBlockState());
                    level.setBlockAndUpdate(origin.south(), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                }
                boolean rack = view.name.endsWith("-tiers");
                boolean power = view.name.equals("power-tiers");
                if (power) {
                    for (Tier t : Tier.enabled()) {
                        var base = origin.offset(4 - t.ordinal(), 0, 0);
                        if (level.getBlockEntity(base) instanceof DriveEntity oldDrive) oldDrive.clearContent();
                        for (int y = 0; y <= 3; y++)
                            level.setBlockAndUpdate(base.above(y).south(), Blocks.GRAY_CONCRETE.defaultBlockState());
                        level.setBlockAndUpdate(base, t.processor().defaultBlockState());
                        level.setBlockAndUpdate(base.above(), t.chamber().defaultBlockState());
                        level.setBlockAndUpdate(base.above(2), t.cell().defaultBlockState());
                        level.setBlockAndUpdate(base.above(3), t.resonance().defaultBlockState()
                                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,
                                        net.minecraft.core.Direction.UP));
                        var cell = (appeng.blockentity.networking.EnergyCellBlockEntity) level.getBlockEntity(base.above(2));
                        cell.injectAEPower(cell.getAEMaxPower() * .6, appeng.api.config.Actionable.MODULATE);
                    }
                } else if (rack) {
                    boolean network = view.name.equals("network-tiers");
                    for (Tier t : Tier.enabled()) {
                        var base = origin.offset(4 - t.ordinal(), 0, 0);
                        for (int y = 0; y <= 2; y++)
                            level.setBlockAndUpdate(base.above(y).south(), Blocks.GRAY_CONCRETE.defaultBlockState());
                        if (network) level.setBlockAndUpdate(base.above(2).south(),
                                AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                        else level.setBlockAndUpdate(base.above(2).south(), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
                        level.setBlockAndUpdate(base, (network ? t.drive() : t.charger()).defaultBlockState());
                        level.setBlockAndUpdate(base.above(), (network ? t.port() : t.growth()).defaultBlockState());
                        level.setBlockAndUpdate(base.above(2), (network ? t.wireless() : t.assembler()).defaultBlockState());
                        if (level.getBlockEntity(base) instanceof DriveEntity drive) {
                            for (int slot = 0; slot <= t.ordinal(); slot++)
                                drive.getInternalInventory().setItemDirect(slot, appeng.core.definitions.AEItems.ITEM_CELL_1K.stack());
                        }
                    }
                }
                double dx = view.x - view.targetX, dz = .35 - view.z;
                player.teleportTo(level, origin.getX() + view.x, origin.getY() + view.eye - 1.62,
                        origin.getZ() + view.z, (float) Math.toDegrees(Math.atan2(dx, dz)),
                        (float) Math.toDegrees(Math.atan2(view.eye - (cpu ? 1 : power ? 1.98 : rack ? 1.48 : .48), Math.hypot(dx, dz))));
            });
        }
        if (frame < 65) return false;
        try (var shot = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            shot.writeToFile(new File("../" + view.name + ".png"));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        frame = 0;
        return ++index == VIEWS.length;
    }

    private static void build(ServerLevel level, BlockPos origin) {
        for (int x = -12; x <= 12; x++) {
            int a = Math.abs(x);
            for (int z = -10; z <= 5; z++) {
                var floor = a == 5 ? Blocks.CYAN_TERRACOTTA : Blocks.POLISHED_DEEPSLATE;
                level.setBlock(origin.offset(x, -2, z), floor.defaultBlockState(), 2);
                var light = z == -2 || z == 2 || a == 6;
                level.setBlock(origin.offset(x, 5, z), (light ? Blocks.SEA_LANTERN : Blocks.GRAY_CONCRETE).defaultBlockState(), 2);
                if (a == 12) for (int y = -1; y < 5; y++)
                    level.setBlock(origin.offset(x, y, z), Blocks.DEEPSLATE_TILES.defaultBlockState(), 2);
            }
            for (int y = -1; y < 5; y++) {
                var wall = y == 2 ? Blocks.CYAN_CONCRETE : Blocks.DEEPSLATE_TILES;
                level.setBlock(origin.offset(x, y, 5), wall.defaultBlockState(), 2);
                if (a % 5 == 2 || a % 5 == 3)
                    level.setBlock(origin.offset(x, y, 4), AEBlocks.DRIVE.block().defaultBlockState(), 2);
                if (a % 5 == 1) level.setBlock(origin.offset(x, y, 4),
                        (y == 1 || y == 2 ? Blocks.SEA_LANTERN : Blocks.POLISHED_BASALT).defaultBlockState(), 2);
            }
            if (a <= 5) {
                level.setBlock(origin.offset(x, -1, 0), (a == 5 ? Blocks.SEA_LANTERN : Blocks.SMOOTH_STONE).defaultBlockState(), 2);
                level.setBlock(origin.offset(x, -1, 1), Blocks.BLACK_CONCRETE.defaultBlockState(), 2);
            }
        }
        for (Tier tier : Tier.enabled())
            level.setBlockAndUpdate(origin.offset(4 - tier.ordinal(), 0, 0), tier.block().defaultBlockState());
    }
}
