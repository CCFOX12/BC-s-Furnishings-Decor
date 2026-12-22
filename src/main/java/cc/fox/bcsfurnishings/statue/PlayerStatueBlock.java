package cc.fox.bcsfurnishings.statue;

import com.mojang.serialization.MapCodec;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.equipment.Equippable;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public class PlayerStatueBlock extends HorizontalDirectionalBlock implements EntityBlock, SimpleWaterloggedBlock {
	public static final MapCodec<PlayerStatueBlock> CODEC = simpleCodec(PlayerStatueBlock::new);
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);
	private static final int REMOVE_OTHER_HALF = Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS;

	public PlayerStatueBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(HALF, DoubleBlockHalf.LOWER)
				.setValue(WATERLOGGED, false)
				.setValue(LIT, false));
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, HALF, WATERLOGGED, LIT);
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
				.setValue(WATERLOGGED, fluid.getType() == Fluids.WATER)
				.setValue(LIT, context.getItemInHand().getOrDefault(PlayerStatueComponents.GLOWING, false));
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		boolean lit = stack.getOrDefault(PlayerStatueComponents.GLOWING, false);
		BlockState lower = state.setValue(LIT, lit);
		if (state.getValue(LIT) != lit) {
			level.setBlock(pos, lower, Block.UPDATE_ALL);
		}
		BlockPos above = pos.above();
		BlockState upper = lower.setValue(HALF, DoubleBlockHalf.UPPER);
		level.setBlock(above, DoublePlantBlock.copyWaterloggedFrom(level, above, upper), Block.UPDATE_ALL);
	}

	public static void setLitBothHalves(Level level, BlockPos basePos, boolean lit) {
		setLit(level, basePos, lit);
		setLit(level, basePos.above(), lit);
	}

	private static void setLit(Level level, BlockPos pos, boolean lit) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof PlayerStatueBlock && state.getValue(LIT) != lit) {
			level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_ALL);
		}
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
		if (player.isSpectator()) {
			return InteractionResult.PASS;
		}
		if (player.isSecondaryUseActive()) {
			return cyclePose(state, level, pos, player);
		}
		return unequipFromClick(state, level, pos, player, hit);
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
		if (player.isSpectator()) {
			return InteractionResult.PASS;
		}
		PlayerStatueBlockEntity blockEntity = statueEntity(level, pos, state);
		if (blockEntity == null) {
			return InteractionResult.PASS;
		}
		BlockPos base = basePos(pos, state);
		if (stack.is(Items.WATER_BUCKET)) {
			return washWithBucket(stack, state, level, base, player, hand, blockEntity);
		}
		if (stack.is(Items.GLOW_INK_SAC)) {
			return applyGlowInk(stack, level, base, player, blockEntity);
		}
		if (stack.is(Items.NAME_TAG) && stack.has(DataComponents.CUSTOM_NAME)) {
			return applyNameTag(stack, level, base, player, blockEntity);
		}
		if (stack.getItem() instanceof DyeItem dyeItem) {
			return applyDye(stack, level, base, player, blockEntity, dyeItem);
		}
		if (PlayerStatueEquipmentRules.resolveArmorSlot(stack) != null) {
			if (player.isSecondaryUseActive()) {
				return cyclePose(state, level, pos, player);
			}
			return equipArmor(stack, state, level, base, player, hand, hit, blockEntity);
		}
		if (PlayerStatueEquipmentRules.canHoldInHand(stack)) {
			if (player.isSecondaryUseActive()) {
				return cyclePose(state, level, pos, player);
			}
			return equipHand(stack, state, level, base, player, hand, hit, blockEntity);
		}
		if (player.isSecondaryUseActive()) {
			return cyclePose(state, level, pos, player);
		}
		return InteractionResult.PASS;
	}

	private static InteractionResult washWithBucket(
			ItemStack stack,
			BlockState state,
			Level level,
			BlockPos base,
			Player player,
			InteractionHand hand,
			PlayerStatueBlockEntity blockEntity
	) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (!blockEntity.getDyes().any() && !blockEntity.isGlowing()) {
			level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, base, 0);
			return InteractionResult.SUCCESS;
		}
		blockEntity.setDyes(StatueDyes.NONE);
		blockEntity.setGlowing(false);
		setLitBothHalves(level, base, false);
		if (!player.hasInfiniteMaterials()) {
			player.setItemInHand(hand, new ItemStack(Items.BUCKET));
		}
		level.playSound(null, base, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
		if (level instanceof ServerLevel serverLevel) {
			splash(serverLevel, base);
			splash(serverLevel, base.above());
		}
		return InteractionResult.SUCCESS;
	}

	private static void splash(ServerLevel level, BlockPos pos) {
		level.sendParticles(
				ParticleTypes.SPLASH,
				pos.getX() + 0.5,
				pos.getY() + 0.6,
				pos.getZ() + 0.5,
				12,
				0.25,
				0.35,
				0.25,
				0.08
		);
	}

	private static InteractionResult applyGlowInk(
			ItemStack stack,
			Level level,
			BlockPos base,
			Player player,
			PlayerStatueBlockEntity blockEntity
	) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (blockEntity.isGlowing()) {
			level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, base, 0);
			return InteractionResult.SUCCESS;
		}
		blockEntity.setGlowing(true);
		setLitBothHalves(level, base, true);
		if (!player.hasInfiniteMaterials()) {
			stack.shrink(1);
		}
		level.playSound(null, base, SoundEvents.GLOW_INK_SAC_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
		if (level instanceof ServerLevel serverLevel) {
			serverLevel.sendParticles(
					ParticleTypes.GLOW,
					base.getX() + 0.5,
					base.getY() + 1.0,
					base.getZ() + 0.5,
					16,
					0.3,
					0.7,
					0.3,
					0.02
			);
		}
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult applyNameTag(
			ItemStack stack,
			Level level,
			BlockPos base,
			Player player,
			PlayerStatueBlockEntity blockEntity
	) {
		Component name = stack.get(DataComponents.CUSTOM_NAME);
		if (name == null) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (name.equals(blockEntity.getCustomName())) {
			level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, base, 0);
			return InteractionResult.SUCCESS;
		}
		blockEntity.setCustomName(name.copy());
		if (!player.hasInfiniteMaterials()) {
			stack.shrink(1);
		}
		level.playSound(null, base, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.6F, 1.2F);
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult applyDye(
			ItemStack stack,
			Level level,
			BlockPos base,
			Player player,
			PlayerStatueBlockEntity blockEntity,
			DyeItem dyeItem
	) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (!blockEntity.getDyes().canAdd()) {
			level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, base, 0);
			return InteractionResult.SUCCESS;
		}
		StatueDyes next = blockEntity.getDyes().add(dyeItem.getDyeColor());
		if (!player.hasInfiniteMaterials()) {
			stack.shrink(1);
		}
		blockEntity.setDyes(next);
		level.playSound(null, base, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
		if (next.isOriginalRgb()) {
			level.playSound(null, base, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.65F, 1.2F);
		}
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult equipArmor(
			ItemStack stack,
			BlockState state,
			Level level,
			BlockPos base,
			Player player,
			InteractionHand hand,
			BlockHitResult hit,
			PlayerStatueBlockEntity blockEntity
	) {
		EquipmentSlot slot = PlayerStatueEquipmentRules.resolveArmorSlot(stack);
		if (slot == null) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		swapIntoSlot(stack, level, base, player, hand, blockEntity, slot, equipSound(stack));
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult equipHand(
			ItemStack stack,
			BlockState state,
			Level level,
			BlockPos base,
			Player player,
			InteractionHand hand,
			BlockHitResult hit,
			PlayerStatueBlockEntity blockEntity
	) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		EquipmentSlot slot = sideDot(state, base, hit.getLocation()) >= 0.0
				? EquipmentSlot.MAINHAND
				: EquipmentSlot.OFFHAND;
		swapIntoSlot(stack, level, base, player, hand, blockEntity, slot, SoundEvents.ARMOR_EQUIP_GENERIC.value());
		return InteractionResult.SUCCESS;
	}

	private static void swapIntoSlot(
			ItemStack stack,
			Level level,
			BlockPos base,
			Player player,
			InteractionHand hand,
			PlayerStatueBlockEntity blockEntity,
			EquipmentSlot slot,
			SoundEvent sound
	) {
		ItemStack oldStack = blockEntity.getEquipment(slot).copy();
		ItemStack toEquip = player.hasInfiniteMaterials() ? stack.copyWithCount(1) : stack.split(1);
		blockEntity.setEquipment(slot, toEquip);
		if (!oldStack.isEmpty()) {
			if (player.getItemInHand(hand).isEmpty()) {
				player.setItemInHand(hand, oldStack);
			} else {
				player.getInventory().placeItemBackInInventory(oldStack);
			}
		}
		level.playSound(null, base, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
	}

	private static SoundEvent equipSound(ItemStack stack) {
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		if (equippable != null) {
			return equippable.equipSound().value();
		}
		return SoundEvents.ARMOR_EQUIP_GENERIC.value();
	}

	private static InteractionResult unequipFromClick(
			BlockState state,
			Level level,
			BlockPos pos,
			Player player,
			BlockHitResult hit
	) {
		PlayerStatueBlockEntity blockEntity = statueEntity(level, pos, state);
		if (blockEntity == null || !blockEntity.hasAnyEquipment()) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		BlockPos base = basePos(pos, state);
		double relY = hit.getLocation().y - base.getY();
		double side = sideDot(state, base, hit.getLocation());
		EquipmentSlot clickedHand = side >= 0.0 ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
		EquipmentSlot otherHand = clickedHand == EquipmentSlot.MAINHAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
		ItemStack taken;
		if (relY >= 1.45) {
			taken = takeFirst(blockEntity, EquipmentSlot.HEAD, clickedHand, otherHand, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
		} else if (relY >= 0.85) {
			if (Math.abs(side) >= 0.14) {
				taken = takeFirst(blockEntity, clickedHand, EquipmentSlot.CHEST, otherHand, EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET);
			} else {
				taken = takeFirst(blockEntity, EquipmentSlot.CHEST, clickedHand, otherHand, EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET);
			}
		} else if (relY >= 0.40) {
			taken = takeFirst(blockEntity, EquipmentSlot.LEGS, clickedHand, otherHand, EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.FEET);
		} else {
			taken = takeFirst(blockEntity, EquipmentSlot.FEET, clickedHand, otherHand, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD);
		}
		if (taken.isEmpty()) {
			return InteractionResult.PASS;
		}
		if (player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
			player.setItemInHand(InteractionHand.MAIN_HAND, taken);
		} else {
			player.getInventory().placeItemBackInInventory(taken);
		}
		level.playSound(null, base, SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
		return InteractionResult.SUCCESS;
	}

	private static ItemStack takeFirst(PlayerStatueBlockEntity blockEntity, EquipmentSlot... order) {
		for (EquipmentSlot slot : order) {
			ItemStack stack = blockEntity.getEquipment(slot);
			if (!stack.isEmpty()) {
				ItemStack taken = stack.copy();
				blockEntity.setEquipment(slot, ItemStack.EMPTY);
				return taken;
			}
		}
		return ItemStack.EMPTY;
	}

	private static double sideDot(BlockState state, BlockPos base, Vec3 hit) {
		Direction statueRight = state.getValue(FACING).getClockWise();
		return (hit.x - (base.getX() + 0.5)) * statueRight.getStepX()
				+ (hit.z - (base.getZ() + 0.5)) * statueRight.getStepZ();
	}

	private static InteractionResult cyclePose(BlockState state, Level level, BlockPos pos, Player player) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		PlayerStatueBlockEntity blockEntity = statueEntity(level, pos, state);
		if (blockEntity == null) {
			return InteractionResult.SUCCESS;
		}
		int next = PlayerStatuePoses.next(blockEntity.getPose());
		blockEntity.setPose(next);
		level.playSound(null, pos, SoundEvents.ARMOR_STAND_HIT, SoundSource.BLOCKS, 0.5F, 1.0F);
		player.displayClientMessage(Component.translatable(
				"message.bcs_furnishings.player_statue.pose",
				Component.translatable(PlayerStatuePoses.poseNameKey(next))
		), true);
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
}
