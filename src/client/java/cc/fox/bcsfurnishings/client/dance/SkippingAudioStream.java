package cc.fox.bcsfurnishings.client.dance;

import java.io.IOException;
import java.nio.ByteBuffer;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.sounds.AudioStream;

public final class SkippingAudioStream implements AudioStream {
	private final AudioStream delegate;
	private long remainingBytes;

	public SkippingAudioStream(AudioStream delegate, double skipSec) {
		this.delegate = delegate;
		AudioFormat format = delegate.getFormat();
		int frameSize = Math.max(1, format.getFrameSize());
		long bytes = (long) (Math.max(0.0, skipSec) * format.getSampleRate() * frameSize);
		this.remainingBytes = bytes - (bytes % frameSize);
	}

	@Override
	public AudioFormat getFormat() {
		return this.delegate.getFormat();
	}

	@Override
	public ByteBuffer read(int size) throws IOException {
		while (this.remainingBytes > 0L) {
			int chunk = (int) Math.min(Math.max(1, size), this.remainingBytes);
			ByteBuffer skipped = this.delegate.read(chunk);
			if (skipped == null || !skipped.hasRemaining()) {
				this.remainingBytes = 0L;
				break;
			}
			this.remainingBytes -= skipped.remaining();
		}
		return this.delegate.read(size);
	}

	@Override
	public void close() throws IOException {
		this.delegate.close();
	}
}
