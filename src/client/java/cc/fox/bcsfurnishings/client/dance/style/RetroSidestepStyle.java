package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class RetroSidestepStyle implements DanceStyle {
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
		double barFrac = ctx.beatsPerBar <= 0 ? 0.0 : ctx.beatInBar / ctx.beatsPerBar;
		int beatIdx = (int) Math.floor(ctx.beatInBar);
		double t = ctx.beatInBar - beatIdx;
		boolean snare = (beatIdx & 1) == 1;
		double energyAmp = DanceMotionProfile.bounceEnergy(ctx.energy);
		double theta = DanceMotionProfile.theta(ctx.startSlot)
				+ Math.toRadians(DanceMotionProfile.RETRO_STEP_DEG) * Math.sin(Math.PI * 2.0 * barFrac) * energyAmp;
		double h = (snare ? DanceMotionProfile.RETRO_SNARE_HOP : DanceMotionProfile.RETRO_KICK_HOP)
				* hopScale * jitterMul * energyAmp;
		double hopY = DanceMotionProfile.hopY(t, h);
		double sy = DanceMotionProfile.hopSy(t, snare, squash, damping);
		double lean = Math.toRadians(DanceMotionProfile.RETRO_LEAN_DEG) * Math.cos(Math.PI * 2.0 * barFrac) * energyAmp;
		double spin = Math.toRadians(DanceMotionProfile.RETRO_SPIN_DEG) * Math.sin(Math.PI * 2.0 * barFrac) * energyAmp;
		double pitch = snare
				? -Math.toRadians(DanceMotionProfile.RETRO_NOD_DEG) * DanceParticles.hopEnvelope(t) * energyAmp
				: 0.0;
		double radius = DanceMotionProfile.ORBIT_RADIUS
				+ DanceMotionProfile.RETRO_RADIAL_AMP * Math.sin(Math.PI * (ctx.barIndex + barFrac)) * energyAmp;
		StylePose.fillAtPolar(ctx, out, radius, theta, hopY, sy, spin, 0.0, lean, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		for (double offset : new double[] {1.0, 3.0}) {
			if (!DanceMotionProfile.crossed(prevBeat, currBeat, offset, beatsPerBar)) {
				continue;
			}
			int eventBar = DanceParticles.eventBar(currBeat, offset, beatsPerBar);
			long pickKey = eventBar * 2L + (offset > 2.0 ? 1L : 0L);
			if (!DanceParticles.picked(binding, pickKey, 2, 3)) {
				continue;
			}
			int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
			DanceParticles.spark(level, binding, DanceMotionProfile.ORBIT_RADIUS, DanceMotionProfile.theta(startSlot),
					DanceMotionProfile.RETRO_SPARK_Y);
		}
		double cycle = 2.0 * beatsPerBar;
		if (DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, cycle)) {
			int bar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
			int startSlot = DanceParticles.startSlot(binding, chart, bar);
			DanceParticles.noteIfHashed(level, binding, bar, DanceMotionProfile.theta(startSlot));
		}
	}
}
