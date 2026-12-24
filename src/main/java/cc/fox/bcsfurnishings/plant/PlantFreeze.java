package cc.fox.bcsfurnishings.plant;

import cc.fox.bcsfurnishings.craft.CraftEnchantments;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class PlantFreeze {
	private static final Map<Level, LongOpenHashSet> FROZEN_CHUNKS = new ConcurrentHashMap<>();
	private static final ThreadLocal<Harvest> HARVEST = new ThreadLocal<>();

	private PlantFreeze() {
	}

	public static void register() {
		PlantComponents.register();
		ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
			LongOpenHashSet frozen = chunk.getAttached(PlantComponents.PLANT_FREEZE);
			if (frozen != null && !frozen.isEmpty()) {
				rememberFrozenChunk(world, chunk.getPos().toLong());
			}
		});
		ServerChunkEvents.CHUNK_UNLOAD.register((world, chunk) ->
				forgetFrozenChunk(world, chunk.getPos().toLong()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> FROZEN_CHUNKS.clear());
	}

	public static boolean mightBeFrozen(Level level) {
		return FROZEN_CHUNKS.containsKey(level);
	}

	public static boolean isChunkPossiblyFrozen(Level level, BlockPos pos) {
		if (level.isClientSide()) {
			return true;
		}
		LongOpenHashSet set = FROZEN_CHUNKS.get(level);
		return set != null && set.contains(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
	}

	public static boolean isFrozen(LevelReader level, BlockPos pos) {
		if (!(level instanceof Level world)) {
			return false;
		}
		if (!world.isClientSide() && !isChunkPossiblyFrozen(world, pos)) {
			return false;
		}
		ChunkAccess chunk = world.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
		if (chunk == null) {
			return false;
		}
		LongOpenHashSet frozen = chunk.getAttached(PlantComponents.PLANT_FREEZE);
		return frozen != null && frozen.contains(pos.asLong());
	}

	public static boolean isSilkBladePlant(BlockState state) {
		Block block = state.getBlock();
		return block instanceof VegetationBlock || state.is(CraftEnchantments.SILK_BLADE_PLANTS);
	}

	public static boolean isTwoBlockPlant(BlockState state) {
		if (!state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			return false;
		}
		return !(state.getBlock() == Blocks.PITCHER_CROP
				&& state.hasProperty(BlockStateProperties.AGE_4)
				&& state.getValue(BlockStateProperties.AGE_4) < 3);
	}

	public static boolean hasSilkBlade(ItemStack stack, LevelReader level) {
		Holder<Enchantment> holder = level.registryAccess()
				.lookupOrThrow(Registries.ENCHANTMENT)
				.get(CraftEnchantments.SILK_BLADE)
				.orElse(null);
		return holder != null && EnchantmentHelper.getItemEnchantmentLevel(holder, stack) > 0;
	}

	public static void freeze(Level level, BlockPos pos) {
		if (isFrozen(level, pos)) {
			return;
		}
		ChunkAccess chunk = level.getChunk(pos);
		LongOpenHashSet current = chunk.getAttached(PlantComponents.PLANT_FREEZE);
		if (current != null && current.size() >= PlantComponents.MAX_FROZEN_PER_CHUNK) {
			return;
		}
		LongOpenHashSet next = current == null ? new LongOpenHashSet() : new LongOpenHashSet(current);
		next.add(pos.asLong());
		chunk.setAttached(PlantComponents.PLANT_FREEZE, next);
		rememberFrozenChunk(level, chunk.getPos().toLong());
	}

	public static void unfreeze(Level level, BlockPos pos) {
		if (!level.isClientSide() && !isChunkPossiblyFrozen(level, pos)) {
			return;
		}
		ChunkAccess chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
		if (chunk == null) {
			return;
		}
		LongOpenHashSet current = chunk.getAttached(PlantComponents.PLANT_FREEZE);
		if (current == null || current.isEmpty()) {
			return;
		}
		long packed = pos.asLong();
		if (!current.contains(packed)) {
			return;
		}
		if (current.size() == 1) {
			chunk.removeAttached(PlantComponents.PLANT_FREEZE);
			forgetFrozenChunk(level, chunk.getPos().toLong());
			return;
		}
		LongOpenHashSet next = new LongOpenHashSet(current);
		next.remove(packed);
		chunk.setAttached(PlantComponents.PLANT_FREEZE, next);
	}

	public static boolean isSupportBlock(BlockState state) {
		return !state.isAir()
				&& !(state.getBlock() instanceof LiquidBlock)
				&& !state.is(Blocks.BUBBLE_COLUMN);
	}

	public static boolean hasValidSupport(LevelReader level, BlockPos pos, BlockState plantState) {
		Block block = plantState.getBlock();
		if (isHanging(block)) {
			return isSupportBlock(level.getBlockState(pos.above()));
		}
		if (isWallPlant(block)) {
			for (Direction direction : Direction.values()) {
				if (isAttachedTowards(plantState, direction)
						&& isSupportBlock(level.getBlockState(pos.relative(direction)))) {
					return true;
				}
			}
			return false;
		}
		if (isTwoBlockPlant(plantState)) {
			DoubleBlockHalf half = plantState.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF);
			if (half == DoubleBlockHalf.UPPER) {
				return level.getBlockState(pos.below()).is(block);
			}
			return isSupportBlock(level.getBlockState(pos.below()))
					&& level.getBlockState(pos.above()).is(block);
		}
		if (block == Blocks.LILY_PAD || block == Blocks.FROGSPAWN) {
			return level.getFluidState(pos.below()).is(Fluids.WATER)
					|| isSupportBlock(level.getBlockState(pos.below()));
		}
		return isSupportBlock(level.getBlockState(pos.below()));
	}

	public static BlockState normalizeStoredState(BlockState state) {
		BlockState out = state;
		if (out.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			out = out.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
		}
		if (out.hasProperty(BlockStateProperties.WATERLOGGED)) {
			out = out.setValue(BlockStateProperties.WATERLOGGED, Boolean.FALSE);
		}
		return out;
	}

	public static ItemStack createDecorativeStack(
			ServerLevel level,
			BlockPos pos,
			BlockState state,
			ItemStack preCapturedClone
	) {
		BlockState normalized = normalizeStoredState(state);
		ItemStack stack;
		if (preCapturedClone != null && !preCapturedClone.isEmpty()) {
			stack = preCapturedClone.copy();
		} else {
			stack = normalized.getCloneItemStack(level, pos, false);
		}
		if (stack.isEmpty()) {
			stack = new ItemStack(normalized.getBlock().asItem());
		}
		if (stack.isEmpty()) {
			stack = new ItemStack(Items.SHORT_GRASS);
		}
		stack.setCount(1);
		stack.remove(DataComponents.FOOD);
		stack.remove(DataComponents.CONSUMABLE);
		stack.set(PlantComponents.DECORATIVE_PLANT, normalized);
		stack.set(
				DataComponents.ITEM_NAME,
				Component.translatable("item.bcs_furnishings.decorative_plant", normalized.getBlock().getName())
		);
		List<Component> lore = List.of(
				Component.translatable("tooltip.bcs_furnishings.decorative_plant").withStyle(ChatFormatting.GRAY)
		);
		stack.set(DataComponents.LORE, new ItemLore(lore, lore));
		return stack;
	}

	public static void beginHarvest(
			ServerLevel level,
			BlockPos pos,
			BlockState state,
			ItemStack cloneBase,
			boolean wasFrozen,
			boolean silkBlade,
			boolean creative
	) {
		BlockPos other = null;
		if (isTwoBlockPlant(state)) {
			other = pos.relative(state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF).getDirectionToOther());
		}
		HARVEST.set(new Harvest(level, pos, other, state, cloneBase, wasFrozen, silkBlade, creative));
	}

	public static void endHarvest() {
		HARVEST.remove();
	}

	public static @Nullable List<ItemStack> modifyDrops(LootParams.Builder params, BlockState self) {
		ServerLevel level = params.getLevel();
		Vec3 origin = params.getOptionalParameter(LootContextParams.ORIGIN);
		if (origin == null) {
			return frozenWithoutOrigin(level, self);
		}
		BlockPos pos = BlockPos.containing(origin);
		Harvest harvest = HARVEST.get();
		if (harvest != null && harvest.level == level && harvest.covers(pos)) {
			if (harvest.creative) {
				return List.of();
			}
			if (harvest.silkBlade) {
				if (harvest.dropped) {
					return List.of();
				}
				harvest.dropped = true;
				return List.of(createDecorativeStack(level, harvest.pos, harvest.state, harvest.cloneBase));
			}
			if (harvest.wasFrozen) {
				return List.of();
			}
		}
		if (isSilkBladePlant(self) && isFrozen(level, pos)) {
			return List.of();
		}
		return null;
	}

	public static boolean suppressExtraDrops(LevelReader level, BlockPos pos) {
		if (isFrozen(level, pos)) {
			return true;
		}
		Harvest harvest = HARVEST.get();
		return harvest != null && harvest.covers(pos) && (harvest.silkBlade || harvest.wasFrozen);
	}

	private static @Nullable List<ItemStack> frozenWithoutOrigin(ServerLevel level, BlockState self) {
		Harvest harvest = HARVEST.get();
		if (harvest != null && harvest.level == level && (harvest.silkBlade || harvest.wasFrozen)) {
			if (harvest.creative || !harvest.silkBlade || harvest.dropped) {
				return List.of();
			}
			harvest.dropped = true;
			return List.of(createDecorativeStack(level, harvest.pos, harvest.state, harvest.cloneBase));
		}
		if (isSilkBladePlant(self) && mightBeFrozen(level)) {
			return null;
		}
		return null;
	}

	private static boolean isHanging(Block block) {
		return block == Blocks.SPORE_BLOSSOM
				|| block == Blocks.HANGING_ROOTS
				|| block == Blocks.CAVE_VINES
				|| block == Blocks.CAVE_VINES_PLANT
				|| block == Blocks.WEEPING_VINES
				|| block == Blocks.WEEPING_VINES_PLANT
				|| block == Blocks.PALE_HANGING_MOSS;
	}

	private static boolean isWallPlant(Block block) {
		return block == Blocks.VINE || block == Blocks.GLOW_LICHEN || block == Blocks.COCOA;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static boolean isAttachedTowards(BlockState state, Direction direction) {
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			return state.getValue(BlockStateProperties.HORIZONTAL_FACING) == direction;
		}
		if (state.hasProperty(BlockStateProperties.FACING)) {
			return state.getValue(BlockStateProperties.FACING) == direction;
		}
		String name = direction.getSerializedName();
		for (Property property : state.getProperties()) {
			if (!property.getName().equals(name)) {
				continue;
			}
			Object value = state.getValue(property);
			if (value instanceof Boolean bool) {
				return bool;
			}
			return !"none".equals(property.getName((Comparable) value));
		}
		return false;
	}

	private static void rememberFrozenChunk(Level level, long chunkKey) {
		if (level.isClientSide()) {
			return;
		}
		FROZEN_CHUNKS.computeIfAbsent(level, unused -> new LongOpenHashSet()).add(chunkKey);
	}

	private static void forgetFrozenChunk(Level level, long chunkKey) {
		if (level.isClientSide()) {
			return;
		}
		LongOpenHashSet set = FROZEN_CHUNKS.get(level);
		if (set == null) {
			return;
		}
		set.remove(chunkKey);
		if (set.isEmpty()) {
			FROZEN_CHUNKS.remove(level);
		}
	}

	private static final class Harvest {
		private final ServerLevel level;
		private final BlockPos pos;
		private final @Nullable BlockPos otherPos;
		private final BlockState state;
		private final ItemStack cloneBase;
		private final boolean wasFrozen;
		private final boolean silkBlade;
		private final boolean creative;
		private boolean dropped;

		private Harvest(
				ServerLevel level,
				BlockPos pos,
				@Nullable BlockPos otherPos,
				BlockState state,
				ItemStack cloneBase,
				boolean wasFrozen,
				boolean silkBlade,
				boolean creative
		) {
			this.level = level;
			this.pos = pos;
			this.otherPos = otherPos;
			this.state = state;
			this.cloneBase = cloneBase == null || cloneBase.isEmpty() ? ItemStack.EMPTY : cloneBase.copy();
			this.wasFrozen = wasFrozen;
			this.silkBlade = silkBlade;
			this.creative = creative;
		}

		private boolean covers(BlockPos check) {
			return this.pos.equals(check) || this.otherPos != null && this.otherPos.equals(check);
		}
	}
}
