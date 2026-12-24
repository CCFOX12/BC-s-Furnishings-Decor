package cc.fox.bcsfurnishings.plant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jspecify.annotations.Nullable;

public final class SilkBladeInteractions {
	private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private SilkBladeInteractions() {
	}

	public static InteractionResult placeDecorative(UseOnContext context) {
		Player player = context.getPlayer();
		if (player != null && player.isSpectator()) {
			return InteractionResult.PASS;
		}
		Level level = context.getLevel();
		ItemStack stack = context.getItemInHand();
		BlockState stored = stack.get(PlantComponents.DECORATIVE_PLANT);
		if (stored == null) {
			return InteractionResult.PASS;
		}
		BlockPos clickedPos = context.getClickedPos();
		Direction clickedFace = context.getClickedFace();
		BlockState clicked = level.getBlockState(clickedPos);
		BlockPos targetPos = clicked.canBeReplaced() ? clickedPos : clickedPos.relative(clickedFace);
		if (!level.getBlockState(targetPos).canBeReplaced()) {
			return InteractionResult.FAIL;
		}
		if (!canPlace(player, level, targetPos, clickedFace, stack)) {
			return InteractionResult.FAIL;
		}
		BlockState placeState = PlantFreeze.normalizeStoredState(stored);
		Block block = placeState.getBlock();
		if (block == Blocks.COCOA) {
			if (!clickedFace.getAxis().isHorizontal()) {
				return InteractionResult.FAIL;
			}
			placeState = placeState.setValue(BlockStateProperties.HORIZONTAL_FACING, clickedFace.getOpposite());
		} else if (block == Blocks.VINE || block == Blocks.GLOW_LICHEN) {
			Direction attachSide = clickedFace.getOpposite();
			for (Direction direction : Direction.values()) {
				BooleanProperty face = PipeBlock.PROPERTY_BY_DIRECTION.get(direction);
				if (face != null && placeState.hasProperty(face)) {
					placeState = placeState.setValue(face, Boolean.FALSE);
				}
			}
			BooleanProperty attach = PipeBlock.PROPERTY_BY_DIRECTION.get(attachSide);
			if (attach == null || !placeState.hasProperty(attach)) {
				return InteractionResult.FAIL;
			}
			placeState = placeState.setValue(attach, Boolean.TRUE);
		}
		if (PlantFreeze.isTwoBlockPlant(placeState)) {
			BlockPos above = targetPos.above();
			if (!level.getBlockState(above).canBeReplaced() || !canPlace(player, level, above, clickedFace, stack)) {
				return InteractionResult.FAIL;
			}
			if (!PlantFreeze.isSupportBlock(level.getBlockState(targetPos.below()))) {
				return InteractionResult.FAIL;
			}
			BlockState lower = placeState.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
			BlockState upper = placeState.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
			level.setBlock(targetPos, lower, PLACE_FLAGS);
			level.setBlock(above, upper, PLACE_FLAGS);
			PlantFreeze.freeze(level, targetPos);
			PlantFreeze.freeze(level, above);
			playPlace(level, player, targetPos, lower);
		} else {
			if (!PlantFreeze.hasValidSupport(level, targetPos, placeState)) {
				return InteractionResult.FAIL;
			}
			level.setBlock(targetPos, placeState, PLACE_FLAGS);
			PlantFreeze.freeze(level, targetPos);
			playPlace(level, player, targetPos, placeState);
		}
		if (player == null || !player.hasInfiniteMaterials()) {
			stack.shrink(1);
		}
		return InteractionResult.SUCCESS;
	}

	private static boolean canPlace(@Nullable Player player, Level level, BlockPos pos, Direction face, ItemStack stack) {
		if (player != null && !player.mayUseItemAt(pos, face, stack)) {
			return false;
		}
		if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
			return serverPlayer.mayInteract(serverLevel, pos);
		}
		if (player != null) {
			return level.mayInteract(player, pos);
		}
		return true;
	}

	private static void playPlace(Level level, @Nullable Player player, BlockPos pos, BlockState state) {
		SoundType sounds = state.getSoundType();
		level.playSound(
				player,
				pos,
				sounds.getPlaceSound(),
				SoundSource.BLOCKS,
				(sounds.getVolume() + 1.0F) / 2.0F,
				sounds.getPitch() * 0.8F
		);
	}
}
