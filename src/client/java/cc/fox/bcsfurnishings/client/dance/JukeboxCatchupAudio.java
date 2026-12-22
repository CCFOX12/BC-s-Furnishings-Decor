package cc.fox.bcsfurnishings.client.dance;

import cc.fox.bcsfurnishings.client.mixin.ClientLevelAccessor;
import cc.fox.bcsfurnishings.client.mixin.LevelEventHandlerAccessor;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.phys.Vec3;

final class JukeboxCatchupAudio {
	private JukeboxCatchupAudio() {
	}

	static void playVanillaFromStart(ClientLevel level, Holder<JukeboxSong> song, BlockPos pos) {
		Minecraft minecraft = Minecraft.getInstance();
		LevelEventHandler handler = ((ClientLevelAccessor) level).bcsfurnishings$levelEventHandler();
		LevelEventHandlerAccessor access = (LevelEventHandlerAccessor) handler;
		Map<BlockPos, SoundInstance> playing = access.bcsfurnishings$playingJukeboxSongs();
		SoundManager sounds = minecraft.getSoundManager();
		SoundInstance existing = playing.remove(pos);
		if (existing != null) {
			sounds.stop(existing);
		}
		SoundInstance instance = SimpleSoundInstance.forJukeboxSong(song.value().soundEvent().value(), Vec3.atCenterOf(pos));
		playing.put(pos, instance);
		sounds.play(instance);
		minecraft.gui.setNowPlaying(song.value().description());
		access.bcsfurnishings$notifyNearbyEntities(level, pos, true);
	}

	static void startIfSilent(ClientLevel level, Holder<JukeboxSong> song, BlockPos pos, long ticksSinceSongStarted) {
		LevelEventHandler handler = ((ClientLevelAccessor) level).bcsfurnishings$levelEventHandler();
		LevelEventHandlerAccessor access = (LevelEventHandlerAccessor) handler;
		Map<BlockPos, SoundInstance> playing = access.bcsfurnishings$playingJukeboxSongs();
		SoundManager sounds = Minecraft.getInstance().getSoundManager();
		SoundInstance existing = playing.get(pos);
		if (existing != null && sounds.isActive(existing)) {
			return;
		}
		float length = song.value().lengthInSeconds();
		double skipSec = ticksSinceSongStarted / 20.0;
		if (skipSec >= length) {
			return;
		}
		SoundEvent sound = song.value().soundEvent().value();
		if (existing != null) {
			playing.remove(pos);
			sounds.stop(existing);
		}
		SoundInstance instance = new JukeboxCatchupSoundInstance(sound, Vec3.atCenterOf(pos), skipSec);
		playing.put(pos, instance);
		sounds.play(instance);
		access.bcsfurnishings$notifyNearbyEntities(level, pos, true);
	}

	static void stop(ClientLevel level, BlockPos pos) {
		LevelEventHandler handler = ((ClientLevelAccessor) level).bcsfurnishings$levelEventHandler();
		Map<BlockPos, SoundInstance> playing = ((LevelEventHandlerAccessor) handler).bcsfurnishings$playingJukeboxSongs();
		SoundInstance instance = playing.remove(pos);
		if (instance != null) {
			Minecraft.getInstance().getSoundManager().stop(instance);
		}
	}

	static void stopAll(ClientLevel level) {
		LevelEventHandler handler = ((ClientLevelAccessor) level).bcsfurnishings$levelEventHandler();
		Map<BlockPos, SoundInstance> playing = ((LevelEventHandlerAccessor) handler).bcsfurnishings$playingJukeboxSongs();
		SoundManager sounds = Minecraft.getInstance().getSoundManager();
		for (SoundInstance instance : playing.values()) {
			sounds.stop(instance);
		}
		playing.clear();
	}
}
