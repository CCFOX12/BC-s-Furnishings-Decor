package cc.fox.bcsfurnishings.dance;

import cc.fox.bcsfurnishings.BcsFurnishings;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record DanceSyncS2CPayload(
		BlockPos jukeboxPos,
		boolean playing,
		Optional<Identifier> songId,
		long ticksSinceSongStarted
) implements CustomPacketPayload {
	public static final Type<DanceSyncS2CPayload> TYPE = new Type<>(BcsFurnishings.id("dance_sync"));
	public static final StreamCodec<RegistryFriendlyByteBuf, DanceSyncS2CPayload> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC,
			DanceSyncS2CPayload::jukeboxPos,
			ByteBufCodecs.BOOL,
			DanceSyncS2CPayload::playing,
			ByteBufCodecs.optional(Identifier.STREAM_CODEC),
			DanceSyncS2CPayload::songId,
			ByteBufCodecs.VAR_LONG,
			DanceSyncS2CPayload::ticksSinceSongStarted,
			DanceSyncS2CPayload::new
	);

	public static DanceSyncS2CPayload start(BlockPos pos, Identifier songId, long ticksSinceSongStarted) {
		return new DanceSyncS2CPayload(pos.immutable(), true, Optional.of(songId), ticksSinceSongStarted);
	}

	public static DanceSyncS2CPayload stop(BlockPos pos) {
		return new DanceSyncS2CPayload(pos.immutable(), false, Optional.empty(), 0L);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
