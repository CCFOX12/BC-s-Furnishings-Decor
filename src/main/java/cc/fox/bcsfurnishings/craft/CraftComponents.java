package cc.fox.bcsfurnishings.craft;

import cc.fox.bcsfurnishings.BcsFurnishings;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;

public final class CraftComponents {
	static final int MAX_FROZEN_PER_CHUNK = 4096;
	private static final Codec<LongOpenHashSet> FREEZE_CODEC = Codec.LONG.listOf().xmap(
			CraftComponents::toSet,
			CraftComponents::toList
	);
	public static final AttachmentType<LongOpenHashSet> FREEZE = AttachmentRegistry.create(
			BcsFurnishings.id("craft_freeze"),
			builder -> builder
					.persistent(FREEZE_CODEC)
					.syncWith(
							ByteBufCodecs.LONG.apply(ByteBufCodecs.list(MAX_FROZEN_PER_CHUNK))
									.map(CraftComponents::toSet, CraftComponents::toList),
							AttachmentSyncPredicate.all()
					)
	);

	private CraftComponents() {
	}

	static void register() {
		// Load this class in onInitialize so the client lists craft_freeze
		// during login. A static field only referenced from CHUNK_LOAD or
		// freeze() stays unloaded on a dedicated-server join, and Fabric
		// then skips syncing frozen connections.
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
