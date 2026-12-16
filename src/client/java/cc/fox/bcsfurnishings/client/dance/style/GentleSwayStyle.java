package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;

final class GentleSwayStyle implements DanceStyle {
	@Override
	public int slotAdvancePerBar() {
		return 0;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		double energyAmp = DanceMotionProfile.swayEnergy(ctx.energy);
		double phase = ctx.beatsPerBar <= 0 ? 0.0 : (ctx.beatInBar / ctx.beatsPerBar) * Math.PI * 2.0;
		double roll = Math.toRadians(DanceMotionProfile.SWAY_ROLL_DEG) * Math.sin(phase) * energyAmp;
		double breathOffset = DanceMotionProfile.SWAY_BREATH * Math.sin(phase + Math.PI / 2.0);
		double sy = 1.0 + breathOffset * energyAmp;
		StylePose.fillAtTheta(ctx, out, DanceMotionProfile.theta(ctx.startSlot), 0.0, sy, 0.0, roll, 0.0, 0.0);
	}
}
