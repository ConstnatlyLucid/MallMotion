package com.mallmotion.block;

import com.mallmotion.door.DoorGeometry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Placement, resizing and removal of the multi-block footprint. */
public final class DoorStructure {
    private DoorStructure() {
    }

    private static final int REMOVE_FLAGS = Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS;

    public static BlockPos cell(BlockPos origin, Direction facing, int col, int row) {
        return origin.relative(DoorGeometry.right(facing), col).above(row);
    }

    public static boolean canPlace(Level level, BlockPos origin, Direction facing, int w, int h) {
        for (int c = 0; c < w; c++) {
            for (int r = 0; r < h; r++) {
                BlockPos p = cell(origin, facing, c, r);
                if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced()) {
                    return false;
                }
            }
        }
        return true;
    }

    public static void place(Level level, BlockPos origin, Direction facing, DoorBlock block, int w, int h, int glass) {
        BlockState base = block.defaultBlockState().setValue(DoorBlock.FACING, facing);
        // controller first so the other cells find it while they are placed
        level.setBlock(origin, base, Block.UPDATE_ALL);
        for (int c = 0; c < w; c++) {
            for (int r = 0; r < h; r++) {
                if (c == 0 && r == 0) continue;
                level.setBlock(cell(origin, facing, c, r), base.setValue(DoorBlock.COL, c).setValue(DoorBlock.ROW, r), Block.UPDATE_ALL);
            }
        }
        if (level.getBlockEntity(origin) instanceof DoorBlockEntity be) {
            be.init(w, h, glass);
        }
    }

    public static boolean resize(Level level, BlockPos ctrl, DoorBlockEntity be, int nw, int nh) {
        BlockState cs = level.getBlockState(ctrl);
        Direction f = cs.getValue(DoorBlock.FACING);
        int ow = be.width();
        int oh = be.height();
        for (int c = 0; c < nw; c++) {
            for (int r = 0; r < nh; r++) {
                if (c < ow && r < oh) continue;
                BlockPos p = cell(ctrl, f, c, r);
                if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced()) {
                    return false;
                }
            }
        }
        for (int c = 0; c < ow; c++) {
            for (int r = 0; r < oh; r++) {
                if (c >= nw || r >= nh) {
                    level.setBlock(cell(ctrl, f, c, r), Blocks.AIR.defaultBlockState(), REMOVE_FLAGS);
                }
            }
        }
        for (int c = 0; c < nw; c++) {
            for (int r = 0; r < nh; r++) {
                if (c >= ow || r >= oh) {
                    level.setBlock(cell(ctrl, f, c, r), cs.setValue(DoorBlock.COL, c).setValue(DoorBlock.ROW, r), Block.UPDATE_ALL);
                }
            }
        }
        be.setSize(nw, nh);
        return true;
    }

    /** Removes every other cell of the door and drops one door item (not in creative). The broken cell is removed by vanilla. */
    public static void breakWholeDoor(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos ctrl = DoorBlock.controllerPos(pos, state);
        if (!(level.getBlockEntity(ctrl) instanceof DoorBlockEntity be) || !(state.getBlock() instanceof DoorBlock door)) {
            return;
        }
        Direction f = state.getValue(DoorBlock.FACING);
        int w = be.width();
        int h = be.height();
        int glass = be.glassIndex();
        for (int c = 0; c < w; c++) {
            for (int r = 0; r < h; r++) {
                BlockPos p = cell(ctrl, f, c, r);
                if (!p.equals(pos) && level.getBlockState(p).is(door)) {
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), REMOVE_FLAGS);
                }
            }
        }
        if (!player.isCreative()) {
            Block.popResource(level, pos, door.createDrop(glass));
        }
    }
}
