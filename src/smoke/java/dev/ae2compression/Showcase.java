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
            new View("machine-families", -1.65, 1.94, -3.55, .5, 32)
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
                double dx = view.x - view.targetX, dz = .35 - view.z;
                player.teleportTo(level, origin.getX() + view.x, origin.getY() + view.eye - 1.62,
                        origin.getZ() + view.z, (float) Math.toDegrees(Math.atan2(dx, dz)),
                        (float) Math.toDegrees(Math.atan2(view.eye - .48, Math.hypot(dx, dz))));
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
