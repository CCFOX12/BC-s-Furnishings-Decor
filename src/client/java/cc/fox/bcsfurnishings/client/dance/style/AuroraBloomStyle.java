package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class AuroraBloomStyle implements DanceStyle {
	@Override
	public int slotAdvancePerBar() {
		return 0;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		double energyAmp = DanceMotionProfile.swayEnergy(ctx.energy);
		double hopScale = ctx.stayball ? DanceMotionProfile.STAYBALL_HOP_SCALE : DanceMotionProfile.BALL_HOP_SCALE;
		int beats = Math.max(1, ctx.beatsPerBar);
		int beatIdx = Math.min(beats - 1, Math.max(0, (int) Math.floor(ctx.beatInBar)));
		double t = DanceMotionProfile.clamp01(ctx.beatInBar - beatIdx);
		double barFrac = ctx.beatInBar / (double) beats;
		double cycle = (ctx.barIndex + barFrac) * 0.5;
		double radialPhase = Math.PI * 2.0 * cycle + ((ctx.startSlot & 1) != 0 ? Math.PI : 0.0);
		double radius = DanceMotionProfile.ORBIT_RADIUS
				+ DanceMotionProfile.AURORA_RADIAL_AMP * Math.sin(radialPhase) * energyAmp;
		boolean activeGroup = ((ctx.barIndex & 1) == 0) ^ ((ctx.startSlot & 1) != 0);
		double pulse = Math.sin(Math.PI * t);
		double hopY;
		double pitch;
		double roll;
		double sy;
		if (beatIdx == 0) {
			hopY = activeGroup
					? DanceMotionProfile.hopY(t, DanceMotionProfile.AURORA_STRONG_HOP * hopScale * energyAmp)
					: DanceMotionProfile.AURORA_PASSIVE_HOP * pulse * pulse * energyAmp;
			sy = 1.0 + (activeGroup ? DanceMotionProfile.AURORA_ACTIVE_SY : DanceMotionProfile.AURORA_PASSIVE_SY)
					* pulse * energyAmp;
			pitch = activeGroup
					? Math.toRadians(DanceMotionProfile.AURORA_ACTIVE_PITCH_DEG) * pulse * energyAmp
					: -Math.toRadians(DanceMotionProfile.AURORA_PASSIVE_PITCH_DEG) * pulse * energyAmp;
			roll = (activeGroup ? 1.0 : -1.0) * Math.toRadians(DanceMotionProfile.AURORA_ROLL_DEG) * pulse * energyAmp;
		} else {
			hopY = activeGroup ? DanceMotionProfile.AURORA_WEAK_HOP * pulse * pulse * energyAmp : 0.0;
			sy = 1.0 + DanceMotionProfile.AURORA_WEAK_SY * pulse * energyAmp;
			pitch = 0.0;
			roll = ((beatIdx & 1) == 1 ? -1.0 : 1.0)
					* Math.toRadians(DanceMotionProfile.AURORA_WEAK_ROLL_DEG) * pulse * energyAmp;
		}
		StylePose.fillAtPolar(ctx, out, radius, DanceMotionProfile.theta(ctx.startSlot), hopY, sy, 0.0, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, beatsPerBar)) {
			return;
		}
		int eventBar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
		int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
		boolean activeGroup = ((eventBar & 1) == 0) ^ ((startSlot & 1) != 0);
		if (!activeGroup || !DanceParticles.picked(binding, eventBar, 2, 3)) {
			return;
		}
		double theta = DanceMotionProfile.theta(startSlot);
		DanceParticles.snowflake(level, binding, DanceMotionProfile.ORBIT_RADIUS, theta,
				DanceMotionProfile.AURORA_SNOW_Y, DanceMotionProfile.AURORA_SNOW_VY);
		DanceParticles.endRod(level, binding, DanceMotionProfile.ORBIT_RADIUS, theta,
				DanceMotionProfile.AURORA_GLOW_Y, DanceMotionProfile.AURORA_GLOW_VY);
	}
}
