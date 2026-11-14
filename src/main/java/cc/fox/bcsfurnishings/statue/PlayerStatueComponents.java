package cc.fox.bcsfurnishings.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class PlayerStatueComponents {
	public static DataComponentType<StatueDyes> DYES;

	private PlayerStatueComponents() {
	}

	public static void register() {
		DYES = Registry.register(
				BuiltInRegistries.DATA_COMPONENT_TYPE,
				BcsFurnishings.id("statue_dyes"),
				DataComponentType.<StatueDyes>builder()
						.persistent(StatueDyes.CODEC)
						.networkSynchronized(StatueDyes.STREAM_CODEC)
						.cacheEncoding()
						.build()
		);
	}
}
