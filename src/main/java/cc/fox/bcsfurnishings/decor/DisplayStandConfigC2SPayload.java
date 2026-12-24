package cc.fox.bcsfurnishings.decor;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record DisplayStandConfigC2SPayload(
		BlockPos pos,
		int spinSpeed,
		float heightOffset,
		int baseYawDeg,
		boolean isolated
) implements CustomPacketPayload {
	public static final Type<DisplayStandConfigC2SPayload> TYPE = new Type<>(BcsFurnishings.id("display_stand_config"));
	public static final StreamCodec<RegistryFriendlyByteBuf, DisplayStandConfigC2SPayload> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC,
			DisplayStandConfigC2SPayload::pos,
			ByteBufCodecs.VAR_INT,
			DisplayStandConfigC2SPayload::spinSpeed,
			ByteBufCodecs.FLOAT,
			DisplayStandConfigC2SPayload::heightOffset,
			ByteBufCodecs.VAR_INT,
			DisplayStandConfigC2SPayload::baseYawDeg,
			ByteBufCodecs.BOOL,
			DisplayStandConfigC2SPayload::isolated,
			DisplayStandConfigC2SPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
