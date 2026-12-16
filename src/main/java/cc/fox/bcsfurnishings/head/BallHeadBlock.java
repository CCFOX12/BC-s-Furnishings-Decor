package cc.fox.bcsfurnishings.head;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public class BallHeadBlock extends Block implements EntityBlock {
	public static final MapCodec<BallHeadBlock> CODEC = simpleCodec(BallHeadBlock::new);
	public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	private static final VoxelShape FLOOR = Block.box(4.0, 0.0, 4.0, 12.0, 8.0, 12.0);
	private static final VoxelShape CEILING = Block.box(4.0, 8.0, 4.0, 12.0, 16.0, 12.0);
	private static final VoxelShape NORTH = Block.box(4.0, 4.0, 8.0, 12.0, 12.0, 16.0);
	private static final VoxelShape SOUTH = Block.box(4.0, 4.0, 0.0, 12.0, 12.0, 8.0);
	private static final VoxelShape EAST = Block.box(0.0, 4.0, 4.0, 8.0, 12.0, 12.0);
	private static final VoxelShape WEST = Block.box(8.0, 4.0, 4.0, 16.0, 12.0, 12.0);

	public BallHeadBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(FACING, Direction.UP)
				.setValue(ROTATION, 0));
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, ROTATION);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction clicked = context.getClickedFace();
		int rotation = RotationSegment.convertToSegment(context.getRotation());
		if (clicked.getAxis().isHorizontal()) {
			return this.defaultBlockState().setValue(FACING, clicked).setValue(ROTATION, 0);
		}
		return this.defaultBlockState().setValue(FACING, clicked).setValue(ROTATION, rotation);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		Direction face = state.getValue(FACING);
		if (face.getAxis().isVertical()) {
			return state.setValue(ROTATION, rotation.rotate(state.getValue(ROTATION), 16));
		}
		return state.setValue(FACING, rotation.rotate(face));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		Direction face = state.getValue(FACING);
		if (face.getAxis().isVertical()) {
			return state.setValue(ROTATION, mirror.mirror(state.getValue(ROTATION), 16));
		}
		return state.rotate(mirror.getRotation(face));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(FACING)) {
			case DOWN -> CEILING;
			case NORTH -> NORTH;
			case SOUTH -> SOUTH;
			case EAST -> EAST;
			case WEST -> WEST;
			default -> FLOOR;
		};
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new BallHeadBlockEntity(pos, state);
	}
}
