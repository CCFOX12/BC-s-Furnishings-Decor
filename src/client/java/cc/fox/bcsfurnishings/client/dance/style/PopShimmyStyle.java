package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class PopShimmyStyle implements DanceStyle {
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
		int beatIdx = (int) Math.floor(ctx.beatInBar);
		double t = ctx.beatInBar - beatIdx;
		boolean backbeat = (beatIdx & 1) == 1;
		double energyAmp = DanceMotionProfile.bounceEnergy(ctx.energy);
		double hopY;
		double spin;
		double roll;
		double pitch;
		double radius;
		double env = DanceParticles.hopEnvelope(t);
		if (backbeat) {
			hopY = DanceMotionProfile.hopY(t, DanceMotionProfile.POP_SHIMMY_BACK_HOP * hopScale * jitterMul * energyAmp);
			double side = beatIdx == 1 ? 1.0 : -1.0;
			spin = side * Math.toRadians(DanceMotionProfile.POP_SHIMMY_SPIN_DEG) * Math.sin(Math.PI * t) * energyAmp;
			roll = -side * Math.toRadians(DanceMotionProfile.POP_SHIMMY_ROLL_DEG) * env * energyAmp;
			pitch = Math.toRadians(DanceMotionProfile.POP_SHIMMY_PITCH_DEG) * env * energyAmp;
			radius = DanceMotionProfile.ORBIT_RADIUS - DanceMotionProfile.POP_SHIMMY_IN_AMP * env * energyAmp;
		} else {
			hopY = DanceMotionProfile.hopY(t, DanceMotionProfile.POP_SHIMMY_DOWN_HOP * hopScale * jitterMul * energyAmp);
			spin = 0.0;
			double side = beatIdx == 0 ? 1.0 : -1.0;
			roll = side * Math.toRadians(DanceMotionProfile.POP_SHIMMY_DOWN_ROLL_DEG) * env * energyAmp;
			pitch = 0.0;
			radius = DanceMotionProfile.ORBIT_RADIUS + DanceMotionProfile.POP_SHIMMY_OUT_AMP * env * energyAmp;
		}
		double sy = DanceMotionProfile.hopSy(t, backbeat, squash, damping);
		StylePose.fillAtPolar(ctx, out, radius, DanceMotionProfile.theta(ctx.startSlot), hopY, sy, spin, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		for (int backbeat = 1; backbeat <= 3; backbeat += 2) {
			double offset = backbeat + DanceMotionProfile.AIR_END;
			if (DanceMotionProfile.crossed(prevBeat, currBeat, offset, beatsPerBar)) {
				int startSlot = DanceParticles.startSlot(binding, chart, DanceParticles.eventBar(currBeat, offset, beatsPerBar));
				DanceParticles.landDust(level, binding, 2, DanceMotionProfile.theta(startSlot));
			}
		}
		if (DanceMotionProfile.crossed(prevBeat, currBeat, 1.0, beatsPerBar)) {
			int eventBar = DanceParticles.eventBar(currBeat, 1.0, beatsPerBar);
			if (DanceParticles.picked(binding, eventBar, 1, 2)) {
				int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
				DanceParticles.heart(level, binding, DanceMotionProfile.ORBIT_RADIUS, DanceMotionProfile.theta(startSlot),
						DanceMotionProfile.POP_SHIMMY_HEART_Y);
			}
		}
	}
}
