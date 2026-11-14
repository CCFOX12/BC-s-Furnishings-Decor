package cc.fox.bcsfurnishings.notice;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ReadNoticePayload(int entityId) implements CustomPacketPayload {
	public static final Type<ReadNoticePayload> TYPE = new Type<>(BcsFurnishings.id("read_notice"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ReadNoticePayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT,
			ReadNoticePayload::entityId,
			ReadNoticePayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
