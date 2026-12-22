package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class HeartbreakTurnStyle implements DanceStyle {
	@Override
	public int slotAdvancePerBar() {
		return 0;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		double hopScale = ctx.stayball ? DanceMotionProfile.STAYBALL_HOP_SCALE : DanceMotionProfile.BALL_HOP_SCALE;
		double squash = ctx.stayball ? DanceMotionProfile.STAYBALL_SQUASH_SCALE : DanceMotionProfile.BALL_SQUASH_SCALE;
		double damping = ctx.stayball ? DanceMotionProfile.STAYBALL_LANDING_DAMPING : DanceMotionProfile.BALL_LANDING_DAMPING;
		double barFrac = ctx.beatsPerBar <= 0 ? 0.0 : ctx.beatInBar / ctx.beatsPerBar;
		double u = ((ctx.barIndex & 1) + barFrac) * 0.5;
		double energyAmp = DanceMotionProfile.swayEnergy(ctx.energy);
		double spin;
		double radius;
		double hopY;
		double sy;
		double pitch;
		double roll;
		if (u < DanceMotionProfile.HEARTBREAK_OUT_U) {
			double a = DanceMotionProfile.smoothstep(u / DanceMotionProfile.HEARTBREAK_OUT_U);
			spin = Math.PI * a;
			radius = DanceMotionProfile.lerp(
					DanceMotionProfile.ORBIT_RADIUS,
					DanceMotionProfile.ORBIT_RADIUS + DanceMotionProfile.HEARTBREAK_OUT_RADIAL,
					a);
			double t = u / DanceMotionProfile.HEARTBREAK_OUT_U;
			hopY = DanceMotionProfile.hopY(t, DanceMotionProfile.HEARTBREAK_OUT_HOP * hopScale * energyAmp);
			sy = DanceMotionProfile.hopSy(t, true, squash, damping);
			pitch = 0.0;
			roll = 0.0;
		} else if (u < DanceMotionProfile.HEARTBREAK_HOLD_END) {
			double p = (u - DanceMotionProfile.HEARTBREAK_OUT_U)
					/ (DanceMotionProfile.HEARTBREAK_HOLD_END - DanceMotionProfile.HEARTBREAK_OUT_U);
			spin = Math.PI;
			radius = DanceMotionProfile.ORBIT_RADIUS + DanceMotionProfile.HEARTBREAK_OUT_RADIAL;
			hopY = 0.0;
			sy = 1.0 + DanceMotionProfile.HEARTBREAK_SWAY_BREATH * Math.sin(Math.PI * 2.0 * p) * energyAmp;
			roll = Math.toRadians(DanceMotionProfile.HEARTBREAK_ROLL_DEG) * Math.sin(Math.PI * 2.0 * p) * energyAmp;
			pitch = Math.toRadians(DanceMotionProfile.HEARTBREAK_HOLD_PITCH_DEG) * Math.sin(Math.PI * p) * energyAmp;
		} else {
			double b = DanceMotionProfile.smoothstep(
					(u - DanceMotionProfile.HEARTBREAK_HOLD_END) / (1.0 - DanceMotionProfile.HEARTBREAK_HOLD_END));
			spin = Math.PI * (1.0 - b);
			radius = DanceMotionProfile.lerp(
					DanceMotionProfile.ORBIT_RADIUS + DanceMotionProfile.HEARTBREAK_OUT_RADIAL,
					DanceMotionProfile.ORBIT_RADIUS,
					b);
			double t = (u - DanceMotionProfile.HEARTBREAK_HOLD_END) / (1.0 - DanceMotionProfile.HEARTBREAK_HOLD_END);
			hopY = DanceMotionProfile.hopY(t, DanceMotionProfile.HEARTBREAK_RETURN_HOP * hopScale * energyAmp);
			sy = DanceMotionProfile.hopSy(t, false, squash, damping);
			pitch = -Math.toRadians(DanceMotionProfile.HEARTBREAK_RETURN_PITCH_DEG) * Math.sin(Math.PI * b) * energyAmp;
			roll = 0.0;
		}
		StylePose.fillAtPolar(ctx, out, radius, DanceMotionProfile.theta(ctx.startSlot), hopY, sy, spin, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		double cycle = 2.0 * beatsPerBar;
		double offset = DanceMotionProfile.HEARTBREAK_HOLD_END * cycle;
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, offset, cycle)) {
			return;
		}
		int eventBar = DanceParticles.eventBar(currBeat, offset, beatsPerBar);
		if (!DanceParticles.picked(binding, eventBar, 2, 3)) {
			return;
		}
		int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
		DanceParticles.heart(level, binding, DanceMotionProfile.ORBIT_RADIUS, DanceMotionProfile.theta(startSlot),
				DanceMotionProfile.HEARTBREAK_HEART_Y);
	}
}
