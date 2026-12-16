package cc.fox.bcsfurnishings.client.dance;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.JukeboxSong;

final class DanceSession {
	final BlockPos jukeboxPos;
	final long startNanos;
	final long createdNanos;
	final double durationSec;
	final ResourceKey<JukeboxSong> songKey;
	DanceChart chart;
	boolean seenChunkLoaded;
	private long totalPausedNanos;
	private long pauseStartNanos = -1L;

	DanceSession(BlockPos jukeboxPos, long startNanos, double durationSec, ResourceKey<JukeboxSong> songKey, DanceChart chart) {
		this.jukeboxPos = jukeboxPos;
		this.startNanos = startNanos;
		this.createdNanos = System.nanoTime();
		this.durationSec = durationSec;
		this.songKey = songKey;
		this.chart = chart;
	}

	double elapsedSec(long nowNanos, boolean paused) {
		return (nowNanos - this.startNanos - pausedNanos(nowNanos, paused)) / 1_000_000_000.0;
	}

	double ageSec(long nowNanos, boolean paused) {
		return (nowNanos - this.createdNanos - pausedNanos(nowNanos, paused)) / 1_000_000_000.0;
	}

	private long pausedNanos(long nowNanos, boolean paused) {
		if (paused) {
			if (this.pauseStartNanos < 0L) {
				this.pauseStartNanos = nowNanos;
			}
		} else if (this.pauseStartNanos >= 0L) {
			this.totalPausedNanos += nowNanos - this.pauseStartNanos;
			this.pauseStartNanos = -1L;
		}
		return this.totalPausedNanos + (this.pauseStartNanos >= 0L ? nowNanos - this.pauseStartNanos : 0L);
	}
}
