package com.mallmotion.block;

import com.mallmotion.ModRegistry;
import com.mallmotion.door.DoorGeometry;
import com.mallmotion.door.DoorType;
import com.mallmotion.door.FrameColor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * One cell of a multi-block sliding door. The cell at col 0 / row 0 is the controller and owns the block entity.
 * The block itself is invisible; {@code DoorRenderer} draws the whole door from the controller.
 */
public class DoorBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty COL = IntegerProperty.create("col", 0, DoorType.MAX_WIDTH - 1);
    public static final IntegerProperty ROW = IntegerProperty.create("row", 0, DoorType.MAX_HEIGHT - 1);

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            SHAPES.put(d, Shapes.create(DoorGeometry.box(d, 0, 0, DoorBlockEntity.COLL_Z0, 1, 1, DoorBlockEntity.COLL_Z1)));
        }
    }

    private final DoorType type;
    private final FrameColor frame;

    public DoorBlock(DoorType type, FrameColor frame, Properties props) {
        super(props);
        this.type = type;
        this.frame = frame;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COL, 0).setValue(ROW, 0));
    }

    public DoorType type() {
        return type;
    }

    public FrameColor frame() {
        return frame;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COL, ROW);
    }

    public static boolean isController(BlockState state) {
        return state.getValue(COL) == 0 && state.getValue(ROW) == 0;
    }

    public static BlockPos controllerPos(BlockPos pos, BlockState state) {
        Direction r = DoorGeometry.right(state.getValue(FACING));
        return pos.relative(r, -state.getValue(COL)).below(state.getValue(ROW));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        BlockEntity be = level.getBlockEntity(controllerPos(pos, state));
        if (be instanceof DoorBlockEntity door) {
            return door.collision(state.getValue(COL), state.getValue(ROW), state.getValue(FACING));
        }
        return SHAPES.get(state.getValue(FACING));
    }

    /** If the controller disappears (explosion, commands...) the remaining cells remove themselves. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        BlockState ctrl = level.getBlockState(controllerPos(pos, state));
        if (!ctrl.is(this)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            DoorStructure.breakWholeDoor(level, pos, state, player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    // ---- block entity ----
    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isController(state) ? new DoorBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> beType) {
        if (beType == ModRegistry.DOOR_BE.get() && isController(state)) {
            return (l, p, s, be) -> DoorBlockEntity.tick(l, p, s, (DoorBlockEntity) be);
        }
        return null;
    }

    public ItemStack createDrop(int glassIndex) {
        ItemStack stack = new ItemStack(asItem());
        stack.set(ModRegistry.GLASS.get(), glassIndex);
        return stack;
    }
}
