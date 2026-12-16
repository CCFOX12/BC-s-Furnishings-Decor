package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.dance.DanceSync;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerChunkSender.class)
public class PlayerChunkSenderMixin {
	@Inject(method = "sendChunk", at = @At("TAIL"))
	private static void bcsfurnishings$syncDance(
			ServerGamePacketListenerImpl connection,
			ServerLevel level,
			LevelChunk chunk,
			CallbackInfo ci
	) {
		if (chunk.getBlockEntities().isEmpty()) {
			return;
		}
		ServerPlayer player = connection.player;
		if (player == null) {
			return;
		}
		for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
			if (!(blockEntity instanceof JukeboxBlockEntity jukebox)) {
				continue;
			}
			JukeboxSongPlayer songPlayer = jukebox.getSongPlayer();
			if (!songPlayer.isPlaying()) {
				continue;
			}
			Holder<JukeboxSong> holder = ((JukeboxSongPlayerAccessor) songPlayer).getSongHolder();
			if (holder == null) {
				continue;
			}
			Identifier songId = holder.unwrapKey().map(ResourceKey::identifier).orElse(null);
			if (songId == null) {
				continue;
			}
			DanceSync.sendPlaying(player, jukebox.getBlockPos(), songId, songPlayer.getTicksSinceSongStarted());
		}
	}
}
