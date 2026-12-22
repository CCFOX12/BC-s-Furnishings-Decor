package cc.fox.bcsfurnishings.client.dance;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public final class DanceBinding {
	public enum Phase {
		ENTERING,
		DANCING,
		EXITING
	}

	public final BlockPos homePos;
	public BlockPos jukeboxPos;
	public int homeSlot;
	public boolean stayball;
	Identifier blockId;
	public double jitter;
	Phase phase;
	float prevWeight;
	public float currWeight;
	@Nullable DanceSession session;
	public DanceChart chart;
	double frozenBeat;
	double prevEffectiveBeat;
	boolean hasCustomEnterStart;
	double enterStartX;
	double enterStartZ;
	float enterStartYaw;
	boolean scrambleExit;
	double exitStartX;
	double exitStartZ;
	float exitStartYaw;
	float prevExitProgress;
	float currExitProgress;
	int exitDurationTicks;
	double prevScrambleFrac;

	DanceBinding(BlockPos homePos) {
		this.homePos = homePos;
	}
}
