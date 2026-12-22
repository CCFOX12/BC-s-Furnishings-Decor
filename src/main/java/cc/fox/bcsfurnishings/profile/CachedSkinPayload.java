package cc.fox.bcsfurnishings.profile;

import cc.fox.bcsfurnishings.BcsFurnishings;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record CachedSkinPayload(UUID id, String name, boolean slim, String skinKey, byte[] png)
		implements CustomPacketPayload {
	public static final int MAX_PNG_BYTES = 262144;
	public static final Type<CachedSkinPayload> TYPE = new Type<>(BcsFurnishings.id("cached_skin"));
	public static final StreamCodec<RegistryFriendlyByteBuf, CachedSkinPayload> STREAM_CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC,
			CachedSkinPayload::id,
			ByteBufCodecs.STRING_UTF8,
			CachedSkinPayload::name,
			ByteBufCodecs.BOOL,
			CachedSkinPayload::slim,
			ByteBufCodecs.stringUtf8(256),
			CachedSkinPayload::skinKey,
			ByteBufCodecs.byteArray(MAX_PNG_BYTES),
			CachedSkinPayload::png,
			CachedSkinPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
