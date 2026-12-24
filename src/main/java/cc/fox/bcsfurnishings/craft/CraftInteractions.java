package cc.fox.bcsfurnishings.craft;

import java.util.List;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class CraftInteractions {
	/** Same mask as the debug stick: notify clients, skip neighbor shape updates. */
	private static final int STICK_UPDATE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final double FENCE_CENTER = 0.125;
	private static final double WALL_CENTER = 0.25;
	private static final List<StairsShape> STAIR_SHAPES = List.of(
			StairsShape.STRAIGHT,
			StairsShape.INNER_LEFT,
			StairsShape.INNER_RIGHT,
			StairsShape.OUTER_LEFT,
			StairsShape.OUTER_RIGHT
	);

	private CraftInteractions() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register(CraftInteractions::interact);
	}

	private static InteractionResult interact(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) {
			return InteractionResult.PASS;
		}
		ItemStack mainHand = player.getMainHandItem();
		ItemStack offHand = player.getOffhandItem();
		boolean shift = player.isShiftKeyDown();
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		ItemStack tool;
		EquipmentSlot durabilitySlot;
		boolean unfreezeOnly;
		if (shift && matchesTool(mainHand, level, state)) {
			tool = mainHand;
			durabilitySlot = EquipmentSlot.MAINHAND;
			unfreezeOnly = false;
		} else if (mainHand.isEmpty() && !shift && matchesTool(offHand, level, state)) {
			tool = offHand;
			durabilitySlot = EquipmentSlot.OFFHAND;
			unfreezeOnly = false;
		} else if (mainHand.isEmpty() && shift && matchesTool(offHand, level, state)) {
			tool = offHand;
			durabilitySlot = EquipmentSlot.OFFHAND;
			unfreezeOnly = true;
		} else {
			return InteractionResult.PASS;
		}
		if (!canModify(player, level, pos)) {
			return InteractionResult.PASS;
		}
		if (unfreezeOnly) {
			if (CraftFreeze.unfreezeAndRefresh(level, pos)) {
				player.displayClientMessage(Component.translatable("message.bcs_furnishings.craft.unfrozen"), true);
				level.playSound(player, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4F, 0.8F);
			} else {
				player.displayClientMessage(Component.translatable("message.bcs_furnishings.craft.not_frozen"), true);
				level.playSound(player, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.2F, 1.4F);
			}
			return InteractionResult.SUCCESS;
		}
		ApplyResult apply = apply(level, pos, state, hit);
		if (apply == null) {
			fail(player, level, pos);
			return InteractionResult.SUCCESS;
		}
		level.setBlock(pos, apply.state(), STICK_UPDATE_FLAGS);
		CraftFreeze.freeze(level, pos);
		if (apply.otherPos() != null && apply.otherState() != null) {
			level.setBlock(apply.otherPos(), apply.otherState(), STICK_UPDATE_FLAGS);
			CraftFreeze.freeze(level, apply.otherPos());
		}
		if (player instanceof ServerPlayer) {
			tool.hurtAndBreak(1, player, durabilitySlot);
		}
		player.displayClientMessage(Component.translatable(
				"item.minecraft.debug_stick.update",
				apply.property().getName(),
				valueName(apply.state(), apply.property())
		), true);
		level.playSound(player, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4F, 1.0F);
		return InteractionResult.SUCCESS;
	}

	private static boolean matchesTool(ItemStack stack, Level level, BlockState state) {
		if (stack.is(ItemTags.AXES)
				&& hasEnchantment(stack, level, CraftEnchantments.CARPENTRY)
				&& state.is(CraftEnchantments.CARPENTER_EDITABLE)) {
			return true;
		}
		return stack.is(ItemTags.PICKAXES)
				&& hasEnchantment(stack, level, CraftEnchantments.MASONRY)
				&& state.is(CraftEnchantments.MASON_EDITABLE);
	}

	private static boolean canModify(Player player, Level level, BlockPos pos) {
		if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
			return serverPlayer.mayInteract(serverLevel, pos);
		}
		return level.mayInteract(player, pos);
	}

	private static boolean hasEnchantment(ItemStack stack, Level level, ResourceKey<Enchantment> key) {
		Holder<Enchantment> holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key).orElse(null);
		return holder != null && EnchantmentHelper.getItemEnchantmentLevel(holder, stack) > 0;
	}

	private static @Nullable ApplyResult apply(Level level, BlockPos pos, BlockState state, BlockHitResult hit) {
		ApplyResult result = resolveApply(level, pos, state, hit);
		if (result == null) {
			return null;
		}
		if (result.state().getShape(level, pos).isEmpty()) {
			return null;
		}
		return result;
	}

	private static @Nullable ApplyResult resolveApply(Level level, BlockPos pos, BlockState state, BlockHitResult hit) {
		if (isConnectionBlock(state)) {
			Property<?> connection = connectionProperty(state, hit);
			if (connection == null) {
				return null;
			}
			BlockState candidate = cycle(state, connection);
			if (isWallBlock(state) && isEmptyWall(candidate)) {
				if (connection == BlockStateProperties.UP) {
					return null;
				}
				candidate = candidate.setValue(BlockStateProperties.UP, Boolean.TRUE);
			}
			return new ApplyResult(candidate, connection);
		}
		if (state.hasProperty(BlockStateProperties.STAIRS_SHAPE) && state.hasProperty(BlockStateProperties.HALF)) {
			return applyStairs(state, hit);
		}
		if (state.hasProperty(BlockStateProperties.SLAB_TYPE)) {
			return applySlab(state);
		}
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.hasProperty(BlockStateProperties.DOOR_HINGE)) {
			return applyDoor(level, pos, state);
		}
		if (state.hasProperty(BlockStateProperties.IN_WALL) && named(state, "facing") != null) {
			return applyFenceGate(state, hit);
		}
		if (state.hasProperty(BlockStateProperties.HALF) && named(state, "facing") != null
				&& !state.hasProperty(BlockStateProperties.STAIRS_SHAPE)
				&& !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			return applyTrapdoor(state, hit);
		}
		if (state.hasProperty(BlockStateProperties.HANGING)) {
			return applyLantern(level, pos, state);
		}
		return faceSet(level, pos, state, hit);
	}

	private static boolean isWallBlock(BlockState state) {
		return state.hasProperty(BlockStateProperties.UP)
				&& state.hasProperty(BlockStateProperties.NORTH_WALL)
				&& state.hasProperty(BlockStateProperties.EAST_WALL)
				&& state.hasProperty(BlockStateProperties.SOUTH_WALL)
				&& state.hasProperty(BlockStateProperties.WEST_WALL);
	}

	private static boolean isEmptyWall(BlockState state) {
		return !state.getValue(BlockStateProperties.UP)
				&& state.getValue(BlockStateProperties.NORTH_WALL) == WallSide.NONE
				&& state.getValue(BlockStateProperties.EAST_WALL) == WallSide.NONE
				&& state.getValue(BlockStateProperties.SOUTH_WALL) == WallSide.NONE
				&& state.getValue(BlockStateProperties.WEST_WALL) == WallSide.NONE;
	}

	private static boolean isConnectionBlock(BlockState state) {
		return named(state, "north") != null
				|| named(state, "east") != null
				|| named(state, "south") != null
				|| named(state, "west") != null;
	}

	private static @Nullable ApplyResult applyStairs(BlockState state, BlockHitResult hit) {
		Property<?> facing = named(state, "facing");
		if (facing == null) {
			return null;
		}
		Direction clicked = hit.getDirection();
		if (clicked.getAxis().isVertical()) {
			HitSide hitSide = hitSide(hit);
			if (hitSide.dominant < WALL_CENTER) {
				Half current = state.getValue(BlockStateProperties.HALF);
				Half next = current == Half.BOTTOM ? Half.TOP : Half.BOTTOM;
				return new ApplyResult(state.setValue(BlockStateProperties.HALF, next), BlockStateProperties.HALF);
			}
			return setOrClockFacing(state, facing, hitSide.side);
		}
		StairsShape current = state.getValue(BlockStateProperties.STAIRS_SHAPE);
		int index = STAIR_SHAPES.indexOf(current);
		StairsShape next = STAIR_SHAPES.get((index + 1) % STAIR_SHAPES.size());
		return new ApplyResult(state.setValue(BlockStateProperties.STAIRS_SHAPE, next), BlockStateProperties.STAIRS_SHAPE);
	}

	private static @Nullable ApplyResult applySlab(BlockState state) {
		SlabType type = state.getValue(BlockStateProperties.SLAB_TYPE);
		if (type == SlabType.DOUBLE) {
			return null;
		}
		SlabType next = type == SlabType.BOTTOM ? SlabType.TOP : SlabType.BOTTOM;
		return new ApplyResult(state.setValue(BlockStateProperties.SLAB_TYPE, next), BlockStateProperties.SLAB_TYPE);
	}

	private static @Nullable ApplyResult applyDoor(Level level, BlockPos pos, BlockState state) {
		DoubleBlockHalf half = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF);
		BlockPos otherPos = pos.relative(half.getDirectionToOther());
		BlockState other = level.getBlockState(otherPos);
		if (!other.is(state.getBlock()) || !other.hasProperty(BlockStateProperties.DOOR_HINGE)) {
			return null;
		}
		DoorHingeSide hinge = state.getValue(BlockStateProperties.DOOR_HINGE);
		DoorHingeSide next = hinge == DoorHingeSide.LEFT ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT;
		return new ApplyResult(
				state.setValue(BlockStateProperties.DOOR_HINGE, next),
				BlockStateProperties.DOOR_HINGE,
				otherPos,
				other.setValue(BlockStateProperties.DOOR_HINGE, next)
		);
	}

	private static @Nullable ApplyResult applyFenceGate(BlockState state, BlockHitResult hit) {
		if (hit.getDirection().getAxis().isVertical()) {
			boolean inWall = state.getValue(BlockStateProperties.IN_WALL);
			return new ApplyResult(
					state.setValue(BlockStateProperties.IN_WALL, !inWall),
					BlockStateProperties.IN_WALL
			);
		}
		Property<?> facing = named(state, "facing");
		if (facing == null) {
			return null;
		}
		return setOrClockFacing(state, facing, pickHorizontal(hit));
	}

	private static @Nullable ApplyResult applyTrapdoor(BlockState state, BlockHitResult hit) {
		if (hit.getDirection().getAxis().isVertical()) {
			Half current = state.getValue(BlockStateProperties.HALF);
			Half next = current == Half.BOTTOM ? Half.TOP : Half.BOTTOM;
			return new ApplyResult(state.setValue(BlockStateProperties.HALF, next), BlockStateProperties.HALF);
		}
		Property<?> facing = named(state, "facing");
		if (facing == null) {
			return null;
		}
		return setOrClockFacing(state, facing, pickHorizontal(hit));
	}

	private static @Nullable ApplyResult applyLantern(Level level, BlockPos pos, BlockState state) {
		BlockState candidate = state.setValue(BlockStateProperties.HANGING, !state.getValue(BlockStateProperties.HANGING));
		if (!candidate.canSurvive(level, pos)) {
			return null;
		}
		return new ApplyResult(candidate, BlockStateProperties.HANGING);
	}

	private static @Nullable Property<?> connectionProperty(BlockState state, BlockHitResult hit) {
		HitSide hitSide = hitSide(hit);
		boolean verticalFace = hit.getDirection().getAxis() == Direction.Axis.Y;
		Property<?> up = named(state, "up");
		if (verticalFace && up != null && hitSide.dominant < WALL_CENTER) {
			return up;
		}
		Property<?> sideProperty = named(state, hitSide.side.getSerializedName());
		if (sideProperty == null) {
			return named(state, hit.getDirection().getSerializedName());
		}
		if (verticalFace && up == null && hitSide.dominant < FENCE_CENTER) {
			return null;
		}
		return sideProperty;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static @Nullable ApplyResult faceSet(Level level, BlockPos pos, BlockState state, BlockHitResult hit) {
		Direction clicked = hit.getDirection();
		Direction horizontal = pickHorizontal(hit);
		Property facing = named(state, "facing");
		if (facing != null) {
			Object use = facing.getPossibleValues().contains(horizontal) ? horizontal : clicked;
			if (facing.getPossibleValues().contains(use)) {
				BlockState candidate;
				if (state.getValue(facing).equals(use)) {
					candidate = cycle(state, facing);
				} else {
					candidate = state.setValue(facing, (Comparable) use);
				}
				if (!candidate.canSurvive(level, pos)) {
					return null;
				}
				return new ApplyResult(candidate, facing);
			}
		}
		Property axis = named(state, "axis");
		if (axis != null && axis.getPossibleValues().contains(clicked.getAxis())) {
			BlockState candidate;
			if (state.getValue(axis).equals(clicked.getAxis())) {
				candidate = cycle(state, axis);
			} else {
				candidate = state.setValue(axis, (Comparable) clicked.getAxis());
			}
			if (!candidate.canSurvive(level, pos)) {
				return null;
			}
			return new ApplyResult(candidate, axis);
		}
		Property half = named(state, "half");
		if (half != null && clicked.getAxis().isVertical()) {
			String want = clicked == Direction.UP ? "top" : "bottom";
			for (Object value : half.getPossibleValues()) {
				if (half.getName((Comparable) value).equals(want)) {
					BlockState candidate = state.setValue(half, (Comparable) value);
					if (!candidate.canSurvive(level, pos)) {
						return null;
					}
					return new ApplyResult(candidate, half);
				}
			}
		}
		return null;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static @Nullable ApplyResult setOrClockFacing(BlockState state, Property facing, Direction side) {
		if (!facing.getPossibleValues().contains(side)) {
			return null;
		}
		if (state.getValue(facing).equals(side)) {
			Direction next = side.getClockWise();
			if (facing.getPossibleValues().contains(next)) {
				return new ApplyResult(state.setValue(facing, (Comparable) next), facing);
			}
			return new ApplyResult(cycle(state, facing), facing);
		}
		return new ApplyResult(state.setValue(facing, (Comparable) side), facing);
	}

	private static HitSide hitSide(BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		Vec3 loc = hit.getLocation();
		double relX = loc.x - pos.getX();
		double relZ = loc.z - pos.getZ();
		double absX = Math.abs(relX - 0.5);
		double absZ = Math.abs(relZ - 0.5);
		if (absX > absZ) {
			return new HitSide(relX > 0.5 ? Direction.EAST : Direction.WEST, absX);
		}
		return new HitSide(relZ > 0.5 ? Direction.SOUTH : Direction.NORTH, absZ);
	}

	private static Direction pickHorizontal(BlockHitResult hit) {
		return hitSide(hit).side;
	}

	private static @Nullable Property<?> named(BlockState state, String name) {
		if ("waterlogged".equals(name) || "lit".equals(name) || "powered".equals(name) || "open".equals(name)) {
			return null;
		}
		for (Property<?> property : state.getProperties()) {
			if (property.getName().equals(name) && property.getPossibleValues().size() > 1) {
				return property;
			}
		}
		return null;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static BlockState cycle(BlockState state, Property property) {
		List values = property.getPossibleValues();
		int next = (values.indexOf(state.getValue(property)) + 1) % values.size();
		return state.setValue(property, (Comparable) values.get(next));
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static String valueName(BlockState state, Property property) {
		return property.getName(state.getValue(property));
	}

	private static void fail(Player player, Level level, BlockPos pos) {
		player.displayClientMessage(Component.translatable(
				"item.minecraft.debug_stick.empty",
				level.getBlockState(pos).getBlockHolder().getRegisteredName()
		), true);
		level.playSound(player, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.4F, 0.8F);
	}

	private record HitSide(Direction side, double dominant) {
	}

	private record ApplyResult(
			BlockState state,
			Property<?> property,
			@Nullable BlockPos otherPos,
			@Nullable BlockState otherState
	) {
		ApplyResult(BlockState state, Property<?> property) {
			this(state, property, null, null);
		}
	}
}
