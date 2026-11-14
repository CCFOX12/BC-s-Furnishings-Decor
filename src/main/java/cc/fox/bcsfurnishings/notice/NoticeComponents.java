package cc.fox.bcsfurnishings.notice;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class NoticeComponents {
	public static DataComponentType<NoticeContent> CONTENT;

	private NoticeComponents() {
	}

	public static void register() {
		CONTENT = Registry.register(
				BuiltInRegistries.DATA_COMPONENT_TYPE,
				BcsFurnishings.id("notice_content"),
				DataComponentType.<NoticeContent>builder()
						.persistent(NoticeContent.CODEC)
						.networkSynchronized(NoticeContent.STREAM_CODEC)
						.cacheEncoding()
						.build()
		);
	}
}
