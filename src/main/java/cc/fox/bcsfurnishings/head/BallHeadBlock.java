package cc.fox.bcsfurnishings.head;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public class BallHeadBlock extends Block implements EntityBlock {
	public static final MapCodec<BallHeadBlock> CODEC = simpleCodec(BallHeadBlock::new);
	public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	public static final EnumProperty<GiantBallRole> GIANT_ROLE = EnumProperty.create("giant_role", GiantBallRole.class);
	public static final int EVENT_BOUNCE = 1;
	private static final SoundType GIANT_PLUSH_SOUND = new SoundType(
			1.0F,
			1.0F,
			SoundEvents.WOOL_BREAK,
			SoundEvents.WOOL_STEP,
			SoundEvents.WOOL_PLACE,
			SoundEvents.WOOL_HIT,
			SoundEvents.WOOD_FALL
	);
	static final VoxelShape FLOOR = Block.box(4.0, 0.0, 4.0, 12.0, 8.0, 12.0);
	private static final VoxelShape CEILING = Block.box(4.0, 8.0, 4.0, 12.0, 16.0, 12.0);
	private static final VoxelShape NORTH = Block.box(4.0, 4.0, 8.0, 12.0, 12.0, 16.0);
	private static final VoxelShape SOUTH = Block.box(4.0, 4.0, 0.0, 12.0, 12.0, 8.0);
	private static final VoxelShape EAST = Block.box(0.0, 4.0, 4.0, 8.0, 12.0, 12.0);
	private static final VoxelShape WEST = Block.box(8.0, 4.0, 4.0, 16.0, 12.0, 12.0);

	public BallHeadBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(FACING, Direction.UP)
				.setValue(ROTATION, 0)
				.setValue(GIANT_ROLE, GiantBallRole.SINGLE));
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, ROTATION, GIANT_ROLE);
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
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		if (level instanceof ServerLevel serverLevel) {
			BallHeadMultiblock.tryAssemble(serverLevel, pos, state, placer);
		}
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
		if (state.getValue(GIANT_ROLE) != GiantBallRole.SINGLE) {
			return BallHeadMultiblock.outlineShape(level, pos, state);
		}
		return singleShape(state);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (state.getValue(GIANT_ROLE) != GiantBallRole.SINGLE) {
			return BallHeadMultiblock.collisionShape(level, pos, state);
		}
		return singleShape(state);
	}

	@Override
	protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return this.getCollisionShape(state, level, pos, context);
	}

	@Override
	protected int getLightBlock(BlockState state) {
		return 0;
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return true;
	}

	@Override
	protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
		return 1.0F;
	}

	@Override
	protected SoundType getSoundType(BlockState state) {
		if (state.hasProperty(GIANT_ROLE) && state.getValue(GIANT_ROLE) != GiantBallRole.SINGLE) {
			return GIANT_PLUSH_SOUND;
		}
		return super.getSoundType(state);
	}

	@Override
	public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
		if (!state.hasProperty(GIANT_ROLE) || state.getValue(GIANT_ROLE) == GiantBallRole.SINGLE || entity.isSuppressingBounce()) {
			super.fallOn(level, state, pos, entity, fallDistance);
			return;
		}
		entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
		if (!level.isClientSide() && fallDistance >= 0.35) {
			BlockPos masterPos = BallHeadMultiblock.resolveMasterPos(level, pos, state);
			int strength = Mth.clamp((int) Math.round(Math.min(fallDistance, 6.0) / 6.0 * 100.0), 25, 100);
			level.blockEvent(masterPos, this, EVENT_BOUNCE, strength);
			float t = strength / 100.0F;
			level.playSound(null, masterPos, SoundEvents.WOOD_FALL, SoundSource.BLOCKS, 0.45F + 0.25F * t, 0.75F + 0.15F * t);
			level.playSound(null, masterPos, SoundEvents.WOOL_FALL, SoundSource.BLOCKS, 0.70F, 0.85F + 0.15F * t);
		}
	}

	@Override
	public void updateEntityMovementAfterFallOn(BlockGetter level, Entity entity) {
		BlockPos supportPos = entity.getOnPos();
		BlockState support = level.getBlockState(supportPos);
		if (!support.is(this)) {
			supportPos = entity.blockPosition();
			support = level.getBlockState(supportPos);
		}
		if (!support.is(this)
				|| !support.hasProperty(GIANT_ROLE)
				|| support.getValue(GIANT_ROLE) == GiantBallRole.SINGLE
				|| entity.isSuppressingBounce()) {
			super.updateEntityMovementAfterFallOn(level, entity);
			return;
		}
		Vec3 motion = entity.getDeltaMovement();
		if (motion.y < 0.0) {
			double factor = entity instanceof LivingEntity ? 1.0 : 0.8;
			entity.setDeltaMovement(motion.x, -motion.y * factor, motion.z);
			if (entity.level().isClientSide() && -motion.y > 0.16) {
				BlockPos masterPos = BallHeadMultiblock.resolveMasterPos(level, supportPos, support);
				if (level.getBlockEntity(masterPos) instanceof BallHeadBlockEntity masterBe) {
					float strength = Mth.clamp((float) ((-motion.y - 0.12) / 0.9), 0.28F, 1.0F);
					masterBe.triggerLocalBounceVisual(strength);
				}
				if (entity.fallDistance < 0.35) {
					entity.level().playLocalSound(
							entity.getX(),
							entity.getY(),
							entity.getZ(),
							SoundEvents.WOOL_FALL,
							SoundSource.BLOCKS,
							0.55F,
							0.95F,
							false);
				}
			}
		}
	}

	@Override
	protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
		if (id == EVENT_BOUNCE && level.getBlockEntity(pos) instanceof BallHeadBlockEntity be) {
			be.onBounceEvent(param / 100.0F);
			return true;
		}
		return super.triggerEvent(state, level, pos, id, param);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new BallHeadBlockEntity(pos, state);
	}

	private static VoxelShape singleShape(BlockState state) {
		return switch (state.getValue(FACING)) {
			case DOWN -> CEILING;
			case NORTH -> NORTH;
			case SOUTH -> SOUTH;
			case EAST -> EAST;
			case WEST -> WEST;
			default -> FLOOR;
		};
	}
}
