package cc.fox.bcsfurnishings.dance;

import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.jspecify.annotations.Nullable;

public final class JukeboxPlaylistHelper {
	public static final TagKey<Block> JUKEBOX_CONTAINERS = TagKey.create(
			Registries.BLOCK, Identifier.withDefaultNamespace("jukebox_containers"));

	private JukeboxPlaylistHelper() {
	}

	public static @Nullable Container resolvePlaylistContainer(ServerLevel level, BlockPos jukeboxPos) {
		BlockPos above = jukeboxPos.above();
		BlockState state = level.getBlockState(above);
		if (!state.is(JUKEBOX_CONTAINERS)) {
			return null;
		}
		if (state.hasProperty(ChestBlock.TYPE) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
			return null;
		}
		BlockEntity blockEntity = level.getBlockEntity(above);
		if (!(blockEntity instanceof Container container)) {
			return null;
		}
		if (blockEntity instanceof BaseContainerBlockEntity locked && locked.isLocked()) {
			return null;
		}
		return container;
	}

	public static boolean isPlayableDisc(ItemStack stack, HolderLookup.Provider registries) {
		return !stack.isEmpty()
				&& stack.has(DataComponents.JUKEBOX_PLAYABLE)
				&& JukeboxSong.fromStack(registries, stack).isPresent();
	}

	public static OptionalInt findNextPlaylistPosition(Container container, int fromSlot, HolderLookup.Provider registries) {
		int size = container.getContainerSize();
		if (size <= 0) {
			return OptionalInt.empty();
		}
		int start = (int) Math.clamp((long) fromSlot, -1, size);
		for (int i = 1; i <= size; i++) {
			int idx = Math.floorMod(start + i, size);
			if (isPlayableDisc(container.getItem(idx), registries)) {
				return OptionalInt.of(idx);
			}
		}
		return OptionalInt.empty();
	}
}
