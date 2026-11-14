package cc.fox.bcsfurnishings.notice;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SaveNoticeDraftPayload(boolean offhand, int slot, String title, String body) implements CustomPacketPayload {
	public static final Type<SaveNoticeDraftPayload> TYPE = new Type<>(BcsFurnishings.id("save_notice_draft"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SaveNoticeDraftPayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL,
			SaveNoticeDraftPayload::offhand,
			ByteBufCodecs.VAR_INT,
			SaveNoticeDraftPayload::slot,
			ByteBufCodecs.stringUtf8(NoticeContent.MAX_TITLE),
			SaveNoticeDraftPayload::title,
			ByteBufCodecs.stringUtf8(NoticeContent.MAX_BODY),
			SaveNoticeDraftPayload::body,
			SaveNoticeDraftPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
