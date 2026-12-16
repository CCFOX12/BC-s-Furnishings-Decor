package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class ChoirAntiphonalStyle implements DanceStyle {
	@Override
	public int slotAdvancePerBar() {
		return 0;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		double energyAmp = DanceMotionProfile.swayEnergy(ctx.energy);
		double barFrac = ctx.beatsPerBar <= 0 ? 0.0 : ctx.beatInBar / ctx.beatsPerBar;
		double pulse = Math.sin(Math.PI * barFrac);
		pulse = pulse * pulse;
		boolean active = ((ctx.barIndex & 1) == 0) ^ ((ctx.startSlot & 1) != 0);
		double sway = Math.toRadians(DanceMotionProfile.CHOIR_SWAY_DEG) * Math.sin(Math.PI * (ctx.barIndex + barFrac)) * energyAmp;
		double hopY;
		double sy;
		double roll;
		double pitch;
		if (active) {
			hopY = DanceMotionProfile.CHOIR_LIFT * pulse * energyAmp;
			sy = 1.0 + DanceMotionProfile.CHOIR_BREATH * pulse * energyAmp;
			roll = sway;
			pitch = 0.0;
		} else {
			hopY = 0.0;
			sy = 1.0;
			roll = -sway;
			pitch = -Math.toRadians(DanceMotionProfile.CHOIR_NOD_DEG) * pulse * energyAmp;
		}
		StylePose.fillAtTheta(ctx, out, DanceMotionProfile.theta(ctx.startSlot), hopY, sy, 0.0, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, beatsPerBar)) {
			return;
		}
		int eventBar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
		int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
		boolean active = ((eventBar & 1) == 0) ^ ((startSlot & 1) != 0);
		if (!active || !DanceParticles.picked(binding, eventBar, 2, 2)) {
			return;
		}
		DanceParticles.endRod(level, binding, DanceMotionProfile.ORBIT_RADIUS, DanceMotionProfile.theta(startSlot),
				DanceMotionProfile.GOSPEL_GLOW_Y, DanceMotionProfile.GOSPEL_GLOW_VY);
	}
}
