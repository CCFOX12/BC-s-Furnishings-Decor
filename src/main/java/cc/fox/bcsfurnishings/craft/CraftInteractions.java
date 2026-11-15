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
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class CraftInteractions {
	/** Same mask as the debug stick: notify clients, skip neighbor shape updates. */
	private static final int STICK_UPDATE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final double FENCE_CENTER = 0.125;
	private static final double WALL_CENTER = 0.25;

	private CraftInteractions() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register(CraftInteractions::interact);
	}

	private static InteractionResult interact(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}
		ItemStack offhand = player.getOffhandItem();
		if (offhand.isEmpty()) {
			return InteractionResult.PASS;
		}
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		boolean carpenter = offhand.is(ItemTags.AXES)
				&& hasEnchantment(offhand, level, CraftEnchantments.CARPENTRY)
				&& state.is(CraftEnchantments.CARPENTER_EDITABLE);
		boolean mason = offhand.is(ItemTags.PICKAXES)
				&& hasEnchantment(offhand, level, CraftEnchantments.MASONRY)
				&& state.is(CraftEnchantments.MASON_EDITABLE);
		if (!carpenter && !mason) {
			return InteractionResult.PASS;
		}
		if (!canModify(player, level, pos)) {
			return InteractionResult.PASS;
		}
		ApplyResult apply = apply(state, hit);
		if (apply == null) {
			fail(player, level, pos);
			return InteractionResult.SUCCESS;
		}
		level.setBlock(pos, apply.state(), STICK_UPDATE_FLAGS);
		CraftFreeze.freeze(level, pos);
		if (player instanceof ServerPlayer) {
			offhand.hurtAndBreak(1, player, EquipmentSlot.OFFHAND);
		}
		player.displayClientMessage(Component.translatable(
				"item.minecraft.debug_stick.update",
				apply.property().getName(),
				valueName(apply.state(), apply.property())
		), true);
		level.playSound(player, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4F, 1.0F);
		return InteractionResult.SUCCESS;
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

	private static @Nullable ApplyResult apply(BlockState state, BlockHitResult hit) {
		Property<?> connection = connectionProperty(state, hit);
		if (connection != null) {
			return new ApplyResult(cycle(state, connection), connection);
		}
		return faceSet(state, hit);
	}

	private static @Nullable Property<?> connectionProperty(BlockState state, BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		Vec3 loc = hit.getLocation();
		double relX = loc.x - pos.getX();
		double relZ = loc.z - pos.getZ();
		double absX = Math.abs(relX - 0.5);
		double absZ = Math.abs(relZ - 0.5);
		boolean verticalFace = hit.getDirection().getAxis() == Direction.Axis.Y;
		Direction side;
		double dominant;
		if (absX > absZ) {
			side = relX > 0.5 ? Direction.EAST : Direction.WEST;
			dominant = absX;
		} else {
			side = relZ > 0.5 ? Direction.SOUTH : Direction.NORTH;
			dominant = absZ;
		}
		Property<?> up = named(state, "up");
		if (verticalFace && up != null && dominant < WALL_CENTER) {
			return up;
		}
		Property<?> sideProperty = named(state, side.getSerializedName());
		if (sideProperty == null) {
			return named(state, hit.getDirection().getSerializedName());
		}
		if (verticalFace && up == null && dominant < FENCE_CENTER) {
			return null;
		}
		return sideProperty;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static @Nullable ApplyResult faceSet(BlockState state, BlockHitResult hit) {
		Direction clicked = hit.getDirection();
		Direction horizontal = pickHorizontal(hit);
		Property facing = named(state, "facing");
		if (facing != null) {
			Object use = facing.getPossibleValues().contains(horizontal) ? horizontal : clicked;
			if (facing.getPossibleValues().contains(use)) {
				if (state.getValue(facing).equals(use)) {
					return new ApplyResult(cycle(state, facing), facing);
				}
				return new ApplyResult(state.setValue(facing, (Comparable) use), facing);
			}
		}
		Property axis = named(state, "axis");
		if (axis != null && axis.getPossibleValues().contains(clicked.getAxis())) {
			if (state.getValue(axis).equals(clicked.getAxis())) {
				return new ApplyResult(cycle(state, axis), axis);
			}
			return new ApplyResult(state.setValue(axis, (Comparable) clicked.getAxis()), axis);
		}
		Property half = named(state, "half");
		if (half != null && clicked.getAxis().isVertical()) {
			String want = clicked == Direction.UP ? "top" : "bottom";
			for (Object value : half.getPossibleValues()) {
				if (half.getName((Comparable) value).equals(want)) {
					return new ApplyResult(state.setValue(half, (Comparable) value), half);
				}
			}
		}
		return null;
	}

	private static Direction pickHorizontal(BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		Vec3 loc = hit.getLocation();
		double relX = loc.x - pos.getX();
		double relZ = loc.z - pos.getZ();
		if (Math.abs(relX - 0.5) > Math.abs(relZ - 0.5)) {
			return relX > 0.5 ? Direction.EAST : Direction.WEST;
		}
		return relZ > 0.5 ? Direction.SOUTH : Direction.NORTH;
	}

	private static @Nullable Property<?> named(BlockState state, String name) {
		if ("waterlogged".equals(name)) {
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

	private record ApplyResult(BlockState state, Property<?> property) {
	}
}
