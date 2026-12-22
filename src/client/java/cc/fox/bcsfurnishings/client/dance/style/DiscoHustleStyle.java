package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class DiscoHustleStyle implements DanceStyle {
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
		double energyAmp = DanceMotionProfile.bounceEnergy(ctx.energy);
		double step = DanceMotionProfile.smoothstep(t);
		double env = DanceParticles.hopEnvelope(t);
		double baseR = DanceMotionProfile.ORBIT_RADIUS;
		double rIn1 = baseR - DanceMotionProfile.DISCO_HUSTLE_IN1 * energyAmp;
		double rIn2 = baseR - DanceMotionProfile.DISCO_HUSTLE_IN2 * energyAmp;
		double rOutMid = baseR - DanceMotionProfile.DISCO_HUSTLE_OUT_MID * energyAmp;
		double radius;
		double hopY;
		double sy;
		double roll;
		double pitch;
		double spin;
		if (beatIdx == 0) {
			radius = DanceMotionProfile.lerp(baseR, rIn1, step);
			hopY = DanceMotionProfile.hopY(t, DanceMotionProfile.DISCO_HUSTLE_HOP_1 * hopScale * jitterMul * energyAmp);
			sy = DanceMotionProfile.hopSy(t, true, squash, damping);
			roll = Math.toRadians(DanceMotionProfile.DISCO_HUSTLE_ROLL_1_DEG) * env * energyAmp;
			pitch = -Math.toRadians(DanceMotionProfile.DISCO_HUSTLE_PITCH_1_DEG) * env * energyAmp;
			spin = 0.0;
		} else if (beatIdx == 1) {
			radius = DanceMotionProfile.lerp(rIn1, rIn2, step);
			hopY = DanceMotionProfile.hopY(t, DanceMotionProfile.DISCO_HUSTLE_HOP_2 * hopScale * jitterMul * energyAmp);
			sy = DanceMotionProfile.hopSy(t, false, squash, damping);
			roll = -Math.toRadians(DanceMotionProfile.DISCO_HUSTLE_ROLL_2_DEG) * env * energyAmp;
			pitch = -Math.toRadians(DanceMotionProfile.DISCO_HUSTLE_PITCH_2_DEG) * env * energyAmp;
			spin = Math.toRadians(DanceMotionProfile.DISCO_HUSTLE_TWIST_DEG) * Math.sin(Math.PI * t) * energyAmp;
		} else if (beatIdx == 2) {
			radius = DanceMotionProfile.lerp(rIn2, rOutMid, step);
			hopY = DanceMotionProfile.hopY(t, DanceMotionProfile.DISCO_HUSTLE_HOP_3 * hopScale * jitterMul * energyAmp);
			sy = DanceMotionProfile.hopSy(t, true, squash, damping);
			roll = 0.0;
			pitch = Math.toRadians(DanceMotionProfile.DISCO_HUSTLE_PITCH_3_DEG) * env * energyAmp;
			spin = Math.PI * 2.0 * step;
		} else {
			radius = DanceMotionProfile.lerp(rOutMid, baseR, step);
			hopY = DanceMotionProfile.hopY(t, DanceMotionProfile.DISCO_HUSTLE_HOP_4 * hopScale * jitterMul * energyAmp);
			sy = DanceMotionProfile.hopSy(t, false, squash, damping);
			roll = Math.toRadians(DanceMotionProfile.DISCO_HUSTLE_ROLL_4_DEG) * env * energyAmp;
			pitch = -Math.toRadians(DanceMotionProfile.DISCO_HUSTLE_PITCH_4_DEG) * env * energyAmp;
			spin = 0.0;
		}
		StylePose.fillAtPolar(ctx, out, radius, DanceMotionProfile.theta(ctx.startSlot), hopY, sy, spin, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		if (DanceMotionProfile.crossed(prevBeat, currBeat, 2.0, beatsPerBar)) {
			int eventBar = DanceParticles.eventBar(currBeat, 2.0, beatsPerBar);
			if (DanceParticles.picked(binding, eventBar, 2, 3)) {
				int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
				double theta = DanceMotionProfile.theta(startSlot);
				DanceParticles.spark(level, binding, DanceMotionProfile.ORBIT_RADIUS, theta,
						DanceMotionProfile.DISCO_HUSTLE_SPARK_Y);
				DanceParticles.firework(level, binding, DanceMotionProfile.ORBIT_RADIUS, theta,
						DanceMotionProfile.DISCO_HUSTLE_FIREWORK_Y, DanceMotionProfile.DISCO_HUSTLE_FIREWORK_VY);
			}
		}
		for (int beat = 1; beat <= 3; beat += 2) {
			double offset = beat + DanceMotionProfile.AIR_END;
			if (DanceMotionProfile.crossed(prevBeat, currBeat, offset, beatsPerBar)) {
				int startSlot = DanceParticles.startSlot(binding, chart, DanceParticles.eventBar(currBeat, offset, beatsPerBar));
				DanceParticles.landDust(level, binding, 1, DanceMotionProfile.theta(startSlot));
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
