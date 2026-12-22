package cc.fox.bcsfurnishings.client.dance.style;

import net.minecraft.core.BlockPos;

public final class DanceSolveContext {
	public int barIndex;
	public double beatInBar;
	public int beatsPerBar;
	public int startSlot;
	public int homeSlot;
	public int cumulativeSlot;
	public double restActivity = 1.0;
	public double barMoveProgress = 0.0;
	public double energy;
	public boolean stayball;
	public double jitter;
	public BlockPos homePos;
	public BlockPos jukeboxPos;
	public float nativeYaw;
	public float danceWeight;
}
