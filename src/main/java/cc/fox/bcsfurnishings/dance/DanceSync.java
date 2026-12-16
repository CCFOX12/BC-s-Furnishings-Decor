package cc.fox.bcsfurnishings.dance;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class DanceSync {
	private DanceSync() {
	}

	public static void register() {
		PayloadTypeRegistry.playS2C().register(DanceSyncS2CPayload.TYPE, DanceSyncS2CPayload.STREAM_CODEC);
	}

	public static void broadcastPlaying(ServerLevel level, BlockPos pos, Identifier songId, long ticksSinceSongStarted) {
		DanceSyncS2CPayload payload = DanceSyncS2CPayload.start(pos, songId, ticksSinceSongStarted);
		for (ServerPlayer player : PlayerLookup.tracking(level, pos)) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	public static void broadcastStopped(ServerLevel level, BlockPos pos) {
		DanceSyncS2CPayload payload = DanceSyncS2CPayload.stop(pos);
		for (ServerPlayer player : PlayerLookup.tracking(level, pos)) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	public static void sendPlaying(ServerPlayer player, BlockPos pos, Identifier songId, long ticksSinceSongStarted) {
		ServerPlayNetworking.send(player, DanceSyncS2CPayload.start(pos, songId, ticksSinceSongStarted));
	}
}
