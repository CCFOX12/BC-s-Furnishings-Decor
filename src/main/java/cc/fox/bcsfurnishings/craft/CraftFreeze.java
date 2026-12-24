package cc.fox.bcsfurnishings.craft;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class CraftFreeze {
	private static final Set<Property<?>> CONNECTIONS = Set.of(
			BlockStateProperties.NORTH,
			BlockStateProperties.EAST,
			BlockStateProperties.SOUTH,
			BlockStateProperties.WEST,
			BlockStateProperties.UP,
			BlockStateProperties.DOWN,
			BlockStateProperties.NORTH_WALL,
			BlockStateProperties.EAST_WALL,
			BlockStateProperties.SOUTH_WALL,
			BlockStateProperties.WEST_WALL,
			BlockStateProperties.STAIRS_SHAPE,
			BlockStateProperties.IN_WALL
	);
	private static final Map<Level, Boolean> USED = Collections.synchronizedMap(new WeakHashMap<>());

	private CraftFreeze() {
	}

	public static void register() {
		CraftComponents.register();
		ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
			LongOpenHashSet frozen = chunk.getAttached(CraftComponents.FREEZE);
			if (frozen != null && !frozen.isEmpty()) {
				markUsed(world);
			}
		});
	}

	public static boolean mightBeFrozen(Level level) {
		return Boolean.TRUE.equals(USED.get(level));
	}

	public static boolean isFrozen(LevelReader level, BlockPos pos) {
		if (!(level instanceof Level world)) {
			return false;
		}
		if (!world.isClientSide() && !mightBeFrozen(world)) {
			return false;
		}
		if (!world.isLoaded(pos)) {
			return false;
		}
		LongOpenHashSet frozen = world.getChunk(pos).getAttached(CraftComponents.FREEZE);
		return frozen != null && frozen.contains(pos.asLong());
	}

	public static void freeze(Level level, BlockPos pos) {
		if (isFrozen(level, pos)) {
			return;
		}
		ChunkAccess chunk = level.getChunk(pos);
		LongOpenHashSet current = chunk.getAttached(CraftComponents.FREEZE);
		if (current != null && current.size() >= CraftComponents.MAX_FROZEN_PER_CHUNK) {
			return;
		}
		LongOpenHashSet next = current == null ? new LongOpenHashSet() : new LongOpenHashSet(current);
		next.add(pos.asLong());
		chunk.setAttached(CraftComponents.FREEZE, next);
		markUsed(level);
	}

	public static void unfreeze(Level level, BlockPos pos) {
		if (!level.isClientSide() && !mightBeFrozen(level)) {
			return;
		}
		if (!level.isLoaded(pos)) {
			return;
		}
		ChunkAccess chunk = level.getChunk(pos);
		LongOpenHashSet current = chunk.getAttached(CraftComponents.FREEZE);
		if (current == null || current.isEmpty()) {
			return;
		}
		long packed = pos.asLong();
		if (!current.contains(packed)) {
			return;
		}
		if (current.size() == 1) {
			chunk.removeAttached(CraftComponents.FREEZE);
			return;
		}
		LongOpenHashSet next = new LongOpenHashSet(current);
		next.remove(packed);
		chunk.setAttached(CraftComponents.FREEZE, next);
	}

	public static boolean unfreezeAndRefresh(Level level, BlockPos pos) {
		if (!isFrozen(level, pos)) {
			return false;
		}
		unfreeze(level, pos);
		if (!level.isClientSide()) {
			BlockState current = level.getBlockState(pos);
			BlockState refreshed = Block.updateFromNeighbourShapes(current, level, pos);
			if (refreshed != current) {
				level.setBlock(pos, refreshed, Block.UPDATE_ALL);
			}
		}
		return true;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static BlockState copyConnections(BlockState from, BlockState to) {
		if (from.getBlock() != to.getBlock()) {
			return to;
		}
		BlockState out = to;
		for (Property property : from.getProperties()) {
			if (CONNECTIONS.contains(property) && to.hasProperty(property)) {
				out = out.setValue(property, from.getValue(property));
			}
		}
		return out;
	}

	private static void markUsed(Level level) {
		USED.put(level, Boolean.TRUE);
	}
}
