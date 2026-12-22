package cc.fox.bcsfurnishings.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

public final class PlayerStatueComponents {
	public static DataComponentType<StatueDyes> DYES;
	public static DataComponentType<Integer> POSE;
	public static DataComponentType<Boolean> GLOWING;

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
		POSE = Registry.register(
				BuiltInRegistries.DATA_COMPONENT_TYPE,
				BcsFurnishings.id("statue_pose"),
				DataComponentType.<Integer>builder()
						.persistent(Codec.INT)
						.networkSynchronized(ByteBufCodecs.VAR_INT)
						.cacheEncoding()
						.build()
		);
		GLOWING = Registry.register(
				BuiltInRegistries.DATA_COMPONENT_TYPE,
				BcsFurnishings.id("statue_glowing"),
				DataComponentType.<Boolean>builder()
						.persistent(Codec.BOOL)
						.networkSynchronized(ByteBufCodecs.BOOL)
						.cacheEncoding()
						.build()
		);
	}
}
