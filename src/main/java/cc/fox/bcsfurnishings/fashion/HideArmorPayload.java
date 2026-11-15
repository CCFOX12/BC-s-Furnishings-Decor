package cc.fox.bcsfurnishings.fashion;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record HideArmorPayload(boolean hide) implements CustomPacketPayload {
	public static final Type<HideArmorPayload> TYPE = new Type<>(BcsFurnishings.id("hide_armor"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HideArmorPayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL,
			HideArmorPayload::hide,
			HideArmorPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
