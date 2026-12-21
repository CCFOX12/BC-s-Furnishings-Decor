package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class FestiveGrooveStyle implements DanceStyle {
	@Override
	public int slotAdvancePerBar() {
		return 0;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		double hopScale = ctx.stayball ? DanceMotionProfile.STAYBALL_HOP_SCALE : DanceMotionProfile.BALL_HOP_SCALE;
		double squash = ctx.stayball ? DanceMotionProfile.STAYBALL_SQUASH_SCALE : DanceMotionProfile.BALL_SQUASH_SCALE;
		double damping = ctx.stayball ? DanceMotionProfile.STAYBALL_LANDING_DAMPING : DanceMotionProfile.BALL_LANDING_DAMPING;
		double jitterMul = 1.0 + ctx.jitter;
		double energyAmp = DanceMotionProfile.bounceEnergy(ctx.energy);
		int beatIdx = (int) Math.floor(ctx.beatInBar);
		double t = ctx.beatInBar - beatIdx;
		boolean strong = (beatIdx & 1) == 0;
		double h = (strong ? DanceMotionProfile.GROOVE_STRONG_HOP : DanceMotionProfile.GROOVE_WEAK_HOP)
				* hopScale * jitterMul * energyAmp;
		double hopY = DanceMotionProfile.hopY(t, h);
		double sy = DanceMotionProfile.hopSy(t, strong, squash, damping);
		double swayPhase = (ctx.barIndex * (double) ctx.beatsPerBar + ctx.beatInBar) * Math.PI;
		double roll = Math.toRadians(DanceMotionProfile.GROOVE_SWAY_DEG) * Math.sin(swayPhase) * jitterMul * energyAmp;
		double pitch = 0.0;
		if (strong) {
			double env = DanceParticles.hopEnvelope(t);
			pitch = -Math.toRadians(DanceMotionProfile.GROOVE_NOD_DEG) * env * energyAmp;
		}
		double radius = DanceMotionProfile.ORBIT_RADIUS
				+ DanceMotionProfile.GROOVE_RADIAL_AMP * Math.sin(swayPhase) * energyAmp;
		StylePose.fillAtPolar(ctx, out, radius, DanceMotionProfile.theta(ctx.startSlot), hopY, sy, 0.0, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		for (int strongBeat = 0; strongBeat <= 2; strongBeat += 2) {
			double offset = strongBeat + DanceMotionProfile.AIR_END;
			if (DanceMotionProfile.crossed(prevBeat, currBeat, offset, beatsPerBar)) {
				int startSlot = DanceParticles.startSlot(binding, chart, DanceParticles.eventBar(currBeat, offset, beatsPerBar));
				DanceParticles.landDust(level, binding, 2, DanceMotionProfile.theta(startSlot));
			}
		}
		double cycle = 2.0 * beatsPerBar;
		if (DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, cycle)) {
			int bar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
			int startSlot = DanceParticles.startSlot(binding, chart, bar);
			DanceParticles.noteIfHashed(level, binding, bar, DanceMotionProfile.theta(startSlot));
		}
	}
}
