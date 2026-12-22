package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DanceCharts;
import cc.fox.bcsfurnishings.client.dance.DanceManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.JukeboxSong;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelEventHandler.class)
public class LevelEventHandlerMixin {
	@Inject(method = "playJukeboxSong", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$delayPlayJukeboxSong(Holder<JukeboxSong> song, BlockPos pos, CallbackInfo ci) {
		ResourceKey<JukeboxSong> key = song.unwrapKey().orElse(null);
		if (key == null) {
			return;
		}
		DanceChart chart = DanceCharts.get(key.identifier());
		if (chart == null || chart.scrambleInSec() <= 0.0) {
			return;
		}
		ClientLevel level = ((LevelEventHandlerAccessor) this).bcsfurnishings$level();
		if (level == null || !DanceManager.hasCompleteRing(level, pos)) {
			return;
		}
		((LevelEventHandlerAccessor) this).bcsfurnishings$stopJukeboxSongAndNotifyNearby(pos);
		DanceManager.onPlay(song, pos, true);
		ci.cancel();
	}

	@Inject(method = "playJukeboxSong", at = @At("TAIL"))
	private void bcsfurnishings$onPlayJukeboxSong(Holder<JukeboxSong> song, BlockPos pos, CallbackInfo ci) {
		DanceManager.onPlay(song, pos, false);
	}

	@Inject(method = "stopJukeboxSong", at = @At("TAIL"))
	private void bcsfurnishings$onStopJukeboxSong(BlockPos pos, CallbackInfo ci) {
		DanceManager.onStop(pos);
	}
}
