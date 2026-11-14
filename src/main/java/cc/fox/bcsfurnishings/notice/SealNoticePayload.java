package cc.fox.bcsfurnishings.notice;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SealNoticePayload(boolean offhand, int slot, String title, String body) implements CustomPacketPayload {
	public static final Type<SealNoticePayload> TYPE = new Type<>(BcsFurnishings.id("seal_notice"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SealNoticePayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL,
			SealNoticePayload::offhand,
			ByteBufCodecs.VAR_INT,
			SealNoticePayload::slot,
			ByteBufCodecs.stringUtf8(NoticeContent.MAX_TITLE),
			SealNoticePayload::title,
			ByteBufCodecs.stringUtf8(NoticeContent.MAX_BODY),
			SealNoticePayload::body,
			SealNoticePayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
