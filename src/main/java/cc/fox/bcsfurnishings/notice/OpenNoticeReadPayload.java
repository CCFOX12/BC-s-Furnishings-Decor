package cc.fox.bcsfurnishings.notice;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenNoticeReadPayload(int entityId, String title, String body, String author) implements CustomPacketPayload {
	public static final Type<OpenNoticeReadPayload> TYPE = new Type<>(BcsFurnishings.id("open_notice_read"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenNoticeReadPayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT,
			OpenNoticeReadPayload::entityId,
			ByteBufCodecs.stringUtf8(NoticeContent.MAX_TITLE),
			OpenNoticeReadPayload::title,
			ByteBufCodecs.stringUtf8(NoticeContent.MAX_BODY),
			OpenNoticeReadPayload::body,
			ByteBufCodecs.stringUtf8(NoticeContent.MAX_AUTHOR),
			OpenNoticeReadPayload::author,
			OpenNoticeReadPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
