package cc.fox.bcsfurnishings.statue;

import com.mojang.serialization.MapCodec;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public class PlayerStatueBlock extends HorizontalDirectionalBlock implements EntityBlock, SimpleWaterloggedBlock {
	public static final MapCodec<PlayerStatueBlock> CODEC = simpleCodec(PlayerStatueBlock::new);
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);
	private static final int REMOVE_OTHER_HALF = Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS;

	public PlayerStatueBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(HALF, DoubleBlockHalf.LOWER)
				.setValue(WATERLOGGED, false));
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, HALF, WATERLOGGED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		Level level = context.getLevel();
		if (pos.getY() >= level.getMaxY() || !level.getBlockState(pos.above()).canBeReplaced(context)) {
			return null;
		}
		FluidState fluid = level.getFluidState(pos);
		return this.defaultBlockState()
				.setValue(FACING, context.getHorizontalDirection().getOpposite())
				.setValue(HALF, DoubleBlockHalf.LOWER)
				.setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		BlockPos above = pos.above();
		BlockState upper = state.setValue(HALF, DoubleBlockHalf.UPPER);
		level.setBlock(above, DoublePlantBlock.copyWaterloggedFrom(level, above, upper), Block.UPDATE_ALL);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		if (state.getValue(HALF) != DoubleBlockHalf.UPPER) {
			return true;
		}
		BlockState below = level.getBlockState(pos.below());
		return below.is(this) && below.getValue(HALF) == DoubleBlockHalf.LOWER;
	}

	@Override
	protected BlockState updateShape(
			BlockState state,
			LevelReader level,
			ScheduledTickAccess ticks,
			BlockPos pos,
			Direction direction,
			BlockPos neighborPos,
			BlockState neighborState,
			RandomSource random
	) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		DoubleBlockHalf half = state.getValue(HALF);
		if (direction.getAxis() == Direction.Axis.Y) {
			boolean lookingAtOther = half == DoubleBlockHalf.LOWER
					? direction == Direction.UP
					: direction == Direction.DOWN;
			if (lookingAtOther && !isOtherHalf(state, neighborState)) {
				return state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
			}
		}
		return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide()) {
			if (player.preventsBlockDrops()) {
				removeOtherHalf(level, pos, state, player);
			} else if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
				BlockPos below = pos.below();
				BlockState lower = level.getBlockState(below);
				if (isOtherHalf(state, lower)) {
					Block.dropResources(lower, level, below, level.getBlockEntity(below), player, player.getMainHandItem());
					removeOtherHalf(level, pos, state, player);
				}
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected void onExplosionHit(
			BlockState state,
			ServerLevel level,
			BlockPos pos,
			Explosion explosion,
			BiConsumer<ItemStack, BlockPos> drops
	) {
		if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
			BlockPos below = pos.below();
			BlockState lower = level.getBlockState(below);
			if (isOtherHalf(state, lower)) {
				removeHalf(level, pos, state);
				super.onExplosionHit(lower, level, below, explosion, drops);
				return;
			}
		}
		super.onExplosionHit(state, level, pos, explosion, drops);
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		ItemStack stack = new ItemStack(this);
		PlayerStatueBlockEntity blockEntity = statueEntity(level, pos, state);
		if (blockEntity != null) {
			blockEntity.copyToItem(stack);
		}
		return stack;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
			return null;
		}
		return new PlayerStatueBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(
			BlockState state,
			Level level,
			BlockPos pos,
			Player player,
			BlockHitResult hit
	) {
		return cyclePose(state, level, pos, player);
	}

	@Override
	protected InteractionResult useItemOn(
			ItemStack stack,
			BlockState state,
			Level level,
			BlockPos pos,
			Player player,
			InteractionHand hand,
			BlockHitResult hit
	) {
		DyeChannel channel = DyeChannel.of(stack);
		if (channel == null) {
			return cyclePose(state, level, pos, player);
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		PlayerStatueBlockEntity blockEntity = statueEntity(level, pos, state);
		if (blockEntity == null) {
			return InteractionResult.SUCCESS;
		}
		StatueDyes dyes = blockEntity.getDyes();
		if (channel.already(dyes)) {
			level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, pos, 0);
			return InteractionResult.SUCCESS;
		}
		if (!player.hasInfiniteMaterials()) {
			stack.shrink(1);
		}
		blockEntity.setDyes(channel.apply(dyes));
		level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult cyclePose(BlockState state, Level level, BlockPos pos, Player player) {
		if (player.isSpectator() || !player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		PlayerStatueBlockEntity blockEntity = statueEntity(level, pos, state);
		if (blockEntity == null) {
			return InteractionResult.SUCCESS;
		}
		blockEntity.setPose(PlayerStatuePoses.next(blockEntity.getPose()));
		level.playSound(null, pos, SoundEvents.ARMOR_STAND_HIT, SoundSource.BLOCKS, 0.5F, 1.0F);
		return InteractionResult.SUCCESS;
	}

	public static BlockPos basePos(BlockPos pos, BlockState state) {
		return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
	}

	public static @Nullable PlayerStatueBlockEntity statueEntity(BlockGetter level, BlockPos pos, BlockState state) {
		if (level.getBlockEntity(basePos(pos, state)) instanceof PlayerStatueBlockEntity blockEntity) {
			return blockEntity;
		}
		return null;
	}

	public boolean isSlim() {
		return this == PlayerStatueBlocks.SLIM;
	}

	private static boolean isOtherHalf(BlockState self, BlockState neighbor) {
		return neighbor.getBlock() == self.getBlock()
				&& neighbor.getValue(HALF) != self.getValue(HALF);
	}

	private static void removeOtherHalf(Level level, BlockPos pos, BlockState state, @Nullable Player player) {
		BlockPos otherPos = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos.above();
		BlockState other = level.getBlockState(otherPos);
		if (!isOtherHalf(state, other)) {
			return;
		}
		removeHalf(level, otherPos, other);
		if (player != null) {
			level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, otherPos, Block.getId(other));
		}
	}

	private static void removeHalf(Level level, BlockPos pos, BlockState state) {
		BlockState replacement = state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
		level.setBlock(pos, replacement, REMOVE_OTHER_HALF);
	}

	private enum DyeChannel {
		RED,
		GREEN,
		BLUE;

		static @Nullable DyeChannel of(ItemStack stack) {
			if (stack.is(Items.RED_DYE)) {
				return RED;
			}
			if (stack.is(Items.GREEN_DYE)) {
				return GREEN;
			}
			if (stack.is(Items.BLUE_DYE)) {
				return BLUE;
			}
			return null;
		}

		boolean already(StatueDyes dyes) {
			return switch (this) {
				case RED -> dyes.red();
				case GREEN -> dyes.green();
				case BLUE -> dyes.blue();
			};
		}

		StatueDyes apply(StatueDyes dyes) {
			return switch (this) {
				case RED -> dyes.withRed();
				case GREEN -> dyes.withGreen();
				case BLUE -> dyes.withBlue();
			};
		}
	}
}
