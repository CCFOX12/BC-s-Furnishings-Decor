package cc.fox.bcsfurnishings.craft;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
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
	private static final Map<Level, LongOpenHashSet> FROZEN_CHUNKS = new ConcurrentHashMap<>();

	private CraftFreeze() {
	}

	public static void register() {
		CraftComponents.register();
		ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
			LongOpenHashSet frozen = chunk.getAttached(CraftComponents.FREEZE);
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
		LongOpenHashSet frozen = chunk.getAttached(CraftComponents.FREEZE);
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
			forgetFrozenChunk(level, chunk.getPos().toLong());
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
}
