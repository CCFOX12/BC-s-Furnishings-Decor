package cc.fox.bcsfurnishings.plant;

import cc.fox.bcsfurnishings.BcsFurnishings;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class PlantComponents {
	static final int MAX_FROZEN_PER_CHUNK = 4096;
	private static final Codec<LongOpenHashSet> FREEZE_CODEC = Codec.LONG.listOf().xmap(
			PlantComponents::toSet,
			PlantComponents::toList
	);
	public static final AttachmentType<LongOpenHashSet> PLANT_FREEZE = AttachmentRegistry.create(
			BcsFurnishings.id("plant_freeze"),
			builder -> builder
					.persistent(FREEZE_CODEC)
					.syncWith(
							ByteBufCodecs.LONG.apply(ByteBufCodecs.list(MAX_FROZEN_PER_CHUNK))
									.map(PlantComponents::toSet, PlantComponents::toList),
							AttachmentSyncPredicate.all()
					)
	);
	public static DataComponentType<BlockState> DECORATIVE_PLANT;

	private PlantComponents() {
	}

	static void register() {
		DECORATIVE_PLANT = Registry.register(
				BuiltInRegistries.DATA_COMPONENT_TYPE,
				BcsFurnishings.id("decorative_plant"),
				DataComponentType.<BlockState>builder()
						.persistent(BlockState.CODEC)
						.networkSynchronized(ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY))
						.cacheEncoding()
						.build()
		);
	}

	private static LongOpenHashSet toSet(List<Long> list) {
		LongOpenHashSet set = new LongOpenHashSet(list.size());
		for (Long value : list) {
			if (value != null) {
				set.add(value.longValue());
			}
		}
		return set;
	}

	private static List<Long> toList(LongOpenHashSet set) {
		List<Long> list = new ArrayList<>(set.size());
		LongIterator iterator = set.longIterator();
		while (iterator.hasNext()) {
			list.add(iterator.nextLong());
		}
		return list;
	}
}
