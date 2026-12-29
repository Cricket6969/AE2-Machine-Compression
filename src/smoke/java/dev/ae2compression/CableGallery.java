package dev.ae2compression;

import java.io.File;
import java.io.IOException;

import appeng.api.parts.PartHelper;
import appeng.api.util.AEColor;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.items.parts.FacadeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Screenshots taken in the temporary nine-tier client world with live grids and normal AE2 cable buses. */
final class CableGallery {
    private record View(String name, double x, double eye, double z, double targetX, double targetY, int fov) {}
    private static final View[] VIEWS = {
        new View("cable-lineup", .5, 4.65, -16.8, .5, 4, 38),
        new View("cable-close", -12.4, 6, -6.2, -6.9, 3.7, 37),
        new View("cable-junctions", -2.0, 5.3, -11.1, .5, 4, 42),
        new View("cable-reducers", 2.4, 5.72, -4.5, 1, 4.25, 30),
        new View("cable-colors", .5, 4.5, -12.45, .5, 4, 43),
        new View("cable-facades", -4.9, 5.5, -5.3, -.75, 4, 35),
        new View("cable-load", .5, 4.5, -13.6, .5, 4, 40)
    };
    private static final AEColor FLUIX = AEColor.TRANSPARENT;
    private static int frame, index;
    private static volatile boolean ready;

    static boolean capture(Minecraft client, BlockPos fixture) {
        var view = VIEWS[index];
        var origin = fixture.offset(0, 39, 12);
        if (frame++ == 0) {
            client.options.hideGui = true;
            client.options.fov().set(view.fov);
            ready = false;
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var level = player.serverLevel();
                player.closeContainer();
                player.setGameMode(GameType.SPECTATOR);
                double dx = view.x - view.targetX, dz = .5 - view.z;
                player.teleportTo(level, origin.getX() + view.x, origin.getY() + view.eye - 1.62,
                        origin.getZ() + view.z, (float) Math.toDegrees(Math.atan2(dx, dz)),
                        (float) Math.toDegrees(Math.atan2(view.eye - view.targetY, Math.hypot(dx, dz))));
                switch (view.name) {
                    case "cable-lineup" -> { room(level, origin); lineup(level, origin); }
                    case "cable-junctions" -> { reset(level, origin); junctions(level, origin); }
                    case "cable-colors" -> { reset(level, origin); colors(level, origin); }
                    case "cable-facades" -> { reset(level, origin); facades(level, origin); }
                    case "cable-load" -> { reset(level, origin); loads(level, origin); }
                }
                ready = true;
            });
        }
        if (!ready || frame < 86) return false;
        if (view.name.equals("cable-load")) {
            if (frame < 125) return false;
            for (int i = 0; i <= 4; i++) {
                var pos = origin.offset(8 - i * 4, 3, 0);
                var level = client.getSingleplayerServer().overworld();
                int expected = i * 17;
                int used = client.getSingleplayerServer().submit(() ->
                        PartHelper.getPart(level, pos, null).getGridNode().getUsedChannels()).join();
                if (used != expected) throw new AssertionError("Gallery load " + used + " expected " + expected);
            }
        }
        if (view.name.equals("cable-lineup"))
            for (var t : Tier.enabled()) CableGeometryCheck.verify(client, origin.offset(7 - 2 * t.ordinal(), 3, 0), t);
        if (view.name.equals("cable-facades")) CableGeometryCheck.verifyFacade(client, origin.above(3));
        try (var shot = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            shot.writeToFile(new File("../" + view.name + ".png"));
        } catch (IOException e) { throw new RuntimeException(e); }
        com.mojang.logging.LogUtils.getLogger().info("Captured {}", view.name);
        frame = 0;
        return ++index == VIEWS.length;
    }

    private static void room(ServerLevel level, BlockPos o) {
        for (int x = -15; x <= 15; x++) {
            for (int z = -9; z <= 3; z++) {
                if (Math.abs(x) == 15) for (int y = 0; y <= 8; y++)
                    level.setBlock(o.offset(x, y, z), Blocks.DEEPSLATE_TILES.defaultBlockState(), 2);
                var tile = z == -2 || z == 1 ? Blocks.SMOOTH_STONE :
                        Math.abs(x) % 4 == 2 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE;
                level.setBlock(o.offset(x, -1, z), tile.defaultBlockState(), 2);
                var light = z == -2 || z == 2 || z == -6;
                level.setBlock(o.offset(x, 9, z), (light ? Blocks.SEA_LANTERN : Blocks.GRAY_CONCRETE).defaultBlockState(), 2);
            }
            for (int y = 0; y <= 8; y++) {
                int a = Math.abs(x);
                var wall = a % 4 == 0 ? Blocks.POLISHED_BASALT : Blocks.GRAY_CONCRETE;
                if (y == 0 || y == 8) wall = Blocks.DEEPSLATE_TILES;
                if (y == 1 || y == 6) wall = Blocks.CYAN_TERRACOTTA;
                level.setBlock(o.offset(x, y, 3), wall.defaultBlockState(), 2);
                if (a % 4 == 2 && (y == 1 || y == 6) || a == 11 && y >= 1 && y <= 6)
                    level.setBlock(o.offset(x, y, 2), Blocks.SEA_LANTERN.defaultBlockState(), 2);
            }
            for (int y : new int[]{-1,8}) {
                level.setBlock(o.offset(x, y, 0), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
                level.setBlock(o.offset(x, y, -1), (x % 4 == 0 ? Blocks.SEA_LANTERN : Blocks.DEEPSLATE_BRICKS).defaultBlockState(), 2);
            }
        }
    }

    private static void reset(ServerLevel level, BlockPos o) {
        for (int x = -10; x <= 10; x++) for (int y = 7; y >= 0; y--) for (int z = 0; z <= 1; z++)
            level.removeBlock(o.offset(x, y, z), false);
    }

    private static void cable(ServerLevel level, BlockPos p, Tier t, boolean smart, AEColor color) {
        if (t == null) PartHelper.setPart(level, p, null, null, AEParts.SMART_DENSE_CABLE.item(color));
        else PartHelper.setPart(level, p, null, null, CableRegistry.item(t, smart, color));
    }

    private static void power(ServerLevel level, BlockPos pos, Tier tier) {
        level.setBlockAndUpdate(pos, (tier == null ? AEBlocks.CONTROLLER.block() : NetworkRegistry.controller(tier)).defaultBlockState());
        level.setBlockAndUpdate(pos.south(), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
    }

    private static void lineup(ServerLevel level, BlockPos o) {
        for (int i = -1; i < 9; i++) {
            Tier tier = i < 0 ? null : Tier.values()[i];
            var base = o.offset(7 - 2*i, 0, 0);
            power(level, base.above(7), tier);
            for (int y = 1; y <= 6; y++) cable(level, base.above(y), tier, true, FLUIX);
            level.setBlockAndUpdate(base, (tier == null ? AEBlocks.DRIVE.block() : tier.drive()).defaultBlockState());
        }
    }

    private static void junctions(ServerLevel level, BlockPos o) {
        var center = o.above(4);
        for (int y = 3; y <= 5; y++) power(level, o.offset(8, y, 0), Tier.UNOBTAINIUM);
        for (int x = 7; x >= -6; x--) {
            var tier = x > 3 ? Tier.COPPER : x > 0 ? Tier.DIAMOND : Tier.UNOBTAINIUM;
            cable(level, center.offset(x, 0, 0), tier, true, FLUIX);
        }
        for (int y = 1; y <= 3; y++) {
            for (var x : new int[]{6, -3}) cable(level, center.offset(x, y, 0), Tier.DIAMOND, false, FLUIX);
            for (var x : new int[]{6, -3, -6}) cable(level, center.offset(x, -y, 0), Tier.UNOBTAINIUM, true, FLUIX);
        }
        for (int x = -2; x <= 5; x++) cable(level, center.offset(x, 3, 0), Tier.DIAMOND, false, FLUIX);
        for (int x : new int[]{6, -3, -6}) level.setBlockAndUpdate(o.offset(x, 0, 0), Tier.DIAMOND.drive().defaultBlockState());
    }

    private static void colors(ServerLevel level, BlockPos o) {
        var spectrum = new AEColor[]{AEColor.BLACK, AEColor.GRAY, AEColor.LIGHT_GRAY, AEColor.WHITE,
                AEColor.BROWN, AEColor.RED, AEColor.ORANGE, AEColor.YELLOW, AEColor.LIME, AEColor.GREEN,
                AEColor.CYAN, AEColor.LIGHT_BLUE, AEColor.BLUE, AEColor.PURPLE, AEColor.MAGENTA, AEColor.PINK};
        for (int i = 0; i < spectrum.length; i++) {
            var pos = o.offset(8 - i, 0, 0);
            for (int y = 1; y <= 6; y++) cable(level, pos.above(y), Tier.UNOBTAINIUM, y <= 3, spectrum[i]);
            level.setBlockAndUpdate(pos, AEBlocks.DRIVE.block().defaultBlockState());
            level.setBlockAndUpdate(pos.above(7), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
        }
    }

    // Each run terminates in an isolated drive bank above the ceiling. No indicator data is mocked.
    private static void loads(ServerLevel level, BlockPos o) {
        for (int i = 0; i <= 4; i++) {
            int x = 8 - i * 4;
            var base = o.offset(x, 0, 0);
            power(level, base, Tier.UNOBTAINIUM);
            for (int dx = -1; dx <= 1; dx++) for (int y : new int[]{0,7})
                if (dx != 0 || y == 7) level.setBlockAndUpdate(base.offset(dx,y,0), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            for (int y = 1; y <= 10; y++) cable(level, base.above(y), Tier.UNOBTAINIUM, true, FLUIX);
            int remaining = 17 * i;
            for (int z = 0; z < 12 && remaining > 0; z++) for (int dx : new int[]{0, -1, 1}) {
                var spine = base.offset(dx, 11, z);
                cable(level, spine, Tier.UNOBTAINIUM, false, FLUIX);
                for (var load : new BlockPos[]{spine.above(), spine.below()}) {
                    if (remaining == 0 || load.equals(base.above(10))) continue;
                    level.setBlockAndUpdate(load, AEBlocks.DRIVE.block().defaultBlockState());
                    remaining--;
                }
            }
        }
    }

    private static void facades(ServerLevel level, BlockPos o) {
        for (int x = -4; x <= 4; x += 2) {
            var base = o.offset(x, 0, 0);
            power(level, base.above(7), Tier.UNOBTAINIUM);
            for (int y = 1; y <= 6; y++) {
                var p = base.above(y);
                cable(level, p, Tier.UNOBTAINIUM, true, FLUIX);
                if (x != 0 && x != -2 || y < 3 || y > 4) continue;
                var host = PartHelper.getPartHost(level, p);
                var stack = AEItems.FACADE.asItem().createFacadeForItem(new ItemStack(Blocks.IRON_BLOCK), false);
                var cover = FacadeItem.createFacade(stack, Direction.NORTH);
                if (!host.getFacadeContainer().addFacade(cover)) throw new AssertionError("Could not install facade");
                host.markForUpdate();
            }
            level.setBlockAndUpdate(base, Tier.UNOBTAINIUM.drive().defaultBlockState());
        }
    }
}
