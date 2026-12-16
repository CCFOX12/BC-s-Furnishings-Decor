package cc.fox.bcsfurnishings.client.dance;

import java.util.concurrent.CompletableFuture;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

final class JukeboxCatchupSoundInstance extends AbstractSoundInstance {
	private final double skipSec;

	JukeboxCatchupSoundInstance(SoundEvent sound, Vec3 pos, double skipSec) {
		super(sound, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
		this.volume = 4.0F;
		this.pitch = 1.0F;
		this.x = pos.x;
		this.y = pos.y;
		this.z = pos.z;
		this.looping = false;
		this.delay = 0;
		this.attenuation = SoundInstance.Attenuation.LINEAR;
		this.skipSec = Math.max(0.0, skipSec);
	}

	@Override
	public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary loader, Identifier id, boolean repeatInstantly) {
		return loader.getStream(id, repeatInstantly).thenApply(stream -> {
			if (this.skipSec <= 0.05) {
				return stream;
			}
			return new SkippingAudioStream(stream, this.skipSec);
		});
	}
}
