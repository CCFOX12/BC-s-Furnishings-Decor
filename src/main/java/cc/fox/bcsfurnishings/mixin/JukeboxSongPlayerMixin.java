package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.dance.DanceSync;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JukeboxSongPlayer.class)
public abstract class JukeboxSongPlayerMixin {
	@Shadow
	@Final
	private BlockPos blockPos;

	@Shadow
	public abstract boolean isPlaying();

	@Shadow
	public abstract long getTicksSinceSongStarted();

	@Inject(method = "play", at = @At("TAIL"))
	private void bcsfurnishings$onPlay(LevelAccessor level, Holder<JukeboxSong> song, CallbackInfo ci) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		Identifier songId = song.unwrapKey().map(ResourceKey::identifier).orElse(null);
		if (songId == null) {
			return;
		}
		DanceSync.broadcastPlaying(serverLevel, this.blockPos, songId, this.getTicksSinceSongStarted());
	}

	@Inject(method = "stop", at = @At("HEAD"))
	private void bcsfurnishings$onStop(LevelAccessor level, BlockState state, CallbackInfo ci) {
		if (!this.isPlaying()) {
			return;
		}
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		DanceSync.broadcastStopped(serverLevel, this.blockPos);
	}
}
