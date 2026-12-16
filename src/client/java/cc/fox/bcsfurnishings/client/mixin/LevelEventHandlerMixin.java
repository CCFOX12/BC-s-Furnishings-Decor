package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.dance.DanceManager;
import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.JukeboxSong;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelEventHandler.class)
public class LevelEventHandlerMixin {
	@Inject(method = "playJukeboxSong", at = @At("TAIL"))
	private void bcsfurnishings$onPlayJukeboxSong(Holder<JukeboxSong> song, BlockPos pos, CallbackInfo ci) {
		DanceManager.onPlay(song, pos);
	}

	@Inject(method = "stopJukeboxSong", at = @At("TAIL"))
	private void bcsfurnishings$onStopJukeboxSong(BlockPos pos, CallbackInfo ci) {
		DanceManager.onStop(pos);
	}
}
