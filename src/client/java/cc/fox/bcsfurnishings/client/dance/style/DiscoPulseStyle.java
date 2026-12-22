package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class DiscoPulseStyle implements DanceStyle {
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
		int beats = Math.max(1, ctx.beatsPerBar);
		int beatIdx = Math.min(beats - 1, Math.max(0, (int) Math.floor(ctx.beatInBar)));
		double t = DanceMotionProfile.clamp01(ctx.beatInBar - beatIdx);
		boolean snare = (beatIdx & 1) == 1;
		double side = ((beatIdx & 1) == 0 ? 1.0 : -1.0) * ((ctx.startSlot & 1) == 0 ? 1.0 : -1.0);
		double energyAmp = DanceMotionProfile.bounceEnergy(ctx.energy);
		double h = (snare ? DanceMotionProfile.DISCO_PULSE_SNARE_HOP : DanceMotionProfile.DISCO_PULSE_KICK_HOP)
				* hopScale * jitterMul * energyAmp;
		double hopY = DanceMotionProfile.hopY(t, h);
		double sy = DanceMotionProfile.hopSy(t, snare, squash, damping);
		double env = DanceParticles.hopEnvelope(t);
		double roll = side * Math.toRadians(snare
				? DanceMotionProfile.DISCO_PULSE_SNARE_ROLL_DEG
				: DanceMotionProfile.DISCO_PULSE_KICK_ROLL_DEG) * env * jitterMul * energyAmp;
		double spin = -side * Math.toRadians(snare
				? DanceMotionProfile.DISCO_PULSE_SNARE_SPIN_DEG
				: DanceMotionProfile.DISCO_PULSE_KICK_SPIN_DEG) * Math.sin(Math.PI * t) * energyAmp;
		double pitch = (snare
				? Math.toRadians(DanceMotionProfile.DISCO_PULSE_SNARE_PITCH_DEG)
				: -Math.toRadians(DanceMotionProfile.DISCO_PULSE_KICK_PITCH_DEG)) * env * energyAmp;
		double theta = DanceMotionProfile.theta(ctx.startSlot)
				+ side * Math.toRadians(DanceMotionProfile.DISCO_PULSE_STEP_DEG) * Math.sin(Math.PI * t) * energyAmp;
		double radial = snare ? DanceMotionProfile.DISCO_PULSE_SNARE_RADIAL : DanceMotionProfile.DISCO_PULSE_KICK_RADIAL;
		double radius = DanceMotionProfile.ORBIT_RADIUS + radial * env * energyAmp;
		StylePose.fillAtPolar(ctx, out, radius, theta, hopY, sy, spin, roll, 0.0, pitch);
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
					DanceMotionProfile.DISCO_PULSE_SPARK_Y);
		}
		double cycle = 2.0 * beatsPerBar;
		if (DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, cycle)) {
			int bar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
			int startSlot = DanceParticles.startSlot(binding, chart, bar);
			DanceParticles.noteIfHashed(level, binding, bar, DanceMotionProfile.theta(startSlot));
		}
	}
}
