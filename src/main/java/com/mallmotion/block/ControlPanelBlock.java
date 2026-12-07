package com.mallmotion.block;

import com.mallmotion.ModRegistry;
import com.mallmotion.door.DoorMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Wall-mounted panel with four buttons (top to bottom): Open, Close, Auto, Lock. Controls every door within 6 blocks. */
public class ControlPanelBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final int RADIUS = 6;
    private static final int VRADIUS = 4;

    public ControlPanelBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        double d = 2 / 16.0, a = 5 / 16.0, b = 11 / 16.0, y0 = 2 / 16.0, y1 = 14 / 16.0;
        return switch (state.getValue(FACING)) {
            case NORTH -> Shapes.box(a, y0, 1 - d, b, y1, 1);
            case SOUTH -> Shapes.box(a, y0, 0, b, y1, d);
            case WEST -> Shapes.box(1 - d, y0, a, 1, y1, b);
            default -> Shapes.box(0, y0, a, d, y1, b);
        };
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        if (face.getAxis().isVertical()) {
            return null;
        }
        BlockState s = defaultBlockState().setValue(FACING, face);
        return s.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? s : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction f = state.getValue(FACING);
        BlockPos support = pos.relative(f.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, f);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (directionToNeighbour == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        double ly = hit.getLocation().y - pos.getY();
        int button = (int) Math.floor((0.875 - ly) / 0.1875);
        button = Math.max(0, Math.min(3, button));
        DoorMode requested = switch (button) {
            case 0 -> DoorMode.HOLD_OPEN;
            case 1 -> DoorMode.HOLD_CLOSED;
            case 2 -> DoorMode.AUTO;
            default -> DoorMode.LOCKED;
        };
        int found = 0;
        int refused = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-RADIUS, -VRADIUS, -RADIUS), pos.offset(RADIUS, VRADIUS, RADIUS))) {
            if (level.getBlockEntity(p) instanceof DoorBlockEntity door) {
                found++;
                if (!door.panelCommand(requested)) {
                    refused++;
                }
            }
        }
        if (found == 0) {
            player.sendOverlayMessage(Component.translatable("message.mallmotion.panel_none"));
            level.playSound(null, pos, ModRegistry.PANEL_DENIED.get(), SoundSource.BLOCKS, 0.6f, 1f);
        } else if (refused == found) {
            player.sendOverlayMessage(Component.translatable("message.mallmotion.panel_locked"));
            level.playSound(null, pos, ModRegistry.PANEL_DENIED.get(), SoundSource.BLOCKS, 0.6f, 1f);
        } else {
            player.sendOverlayMessage(Component.translatable("message.mallmotion.panel_mode",
                    Component.translatable("mode.mallmotion." + requested.id), found - refused));
            level.playSound(null, pos, ModRegistry.PANEL_BEEP.get(), SoundSource.BLOCKS, 0.6f, 1f);
        }
        return InteractionResult.SUCCESS;
    }
}
