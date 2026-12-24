package cc.fox.bcsfurnishings.gacha;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public class ChristmasGachaMachineBlock extends HorizontalDirectionalBlock implements EntityBlock {
	public static final MapCodec<ChristmasGachaMachineBlock> CODEC = simpleCodec(ChristmasGachaMachineBlock::new);
	private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 32.0, 16.0);
	private static final double DISPENSE_OFFSET = 0.7;
	private static final int TICKET_COOLDOWN_TICKS = 6;

	public ChristmasGachaMachineBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos above = context.getClickedPos().above();
		if (!context.getLevel().getBlockState(above).canBeReplaced()) {
			return null;
		}
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ChristmasGachaMachineBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(
			BlockState state,
			Level level,
			BlockPos pos,
			Player player,
			BlockHitResult hit
	) {
		return click(level, pos, player, ItemStack.EMPTY);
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
		return click(level, pos, player, stack);
	}

	private static InteractionResult click(Level level, BlockPos pos, Player player, ItemStack stack) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (stack.is(GachaBlocks.TICKET)) {
			if (player.getCooldowns().isOnCooldown(stack)) {
				level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, pos, 0);
				return InteractionResult.SUCCESS;
			}
			player.getCooldowns().addCooldown(stack, TICKET_COOLDOWN_TICKS);
			if (!player.hasInfiniteMaterials()) {
				stack.shrink(1);
			}
			ejectCapsule((ServerLevel) level, pos, level.getBlockState(pos));
			return InteractionResult.SUCCESS;
		}
		level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, pos, 0);
		return InteractionResult.SUCCESS;
	}

	private static void ejectCapsule(ServerLevel level, BlockPos pos, BlockState state) {
		Direction facing = state.getValue(FACING);
		Vec3 spawnAt = pos.getCenter().add(
				facing.getStepX() * DISPENSE_OFFSET,
				facing.getStepY() * DISPENSE_OFFSET,
				facing.getStepZ() * DISPENSE_OFFSET
		);
		DefaultDispenseItemBehavior.spawnItem(
				level,
				GachaBlocks.christmasCapsuleStack(ChristmasGachaCapsuleStyle.pick(level.random)),
				6,
				facing,
				spawnAt);
		level.levelEvent(LevelEvent.SOUND_DISPENSER_DISPENSE, pos, 0);
		level.levelEvent(LevelEvent.PARTICLES_SHOOT_SMOKE, pos, facing.get3DDataValue());
	}
}
