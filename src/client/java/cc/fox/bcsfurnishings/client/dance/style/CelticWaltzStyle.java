package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class CelticWaltzStyle implements DanceStyle {
	private final int direction;

	CelticWaltzStyle(int direction) {
		this.direction = direction < 0 ? -1 : 1;
	}

	@Override
	public int slotAdvancePerBar() {
		return 0;
	}

	@Override
	public int slotAdvanceAtBar(int barIndex) {
		return (barIndex & 1) == 0 ? direction : 0;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		int beats = Math.max(1, ctx.beatsPerBar);
		double clampedBeat = DanceMotionProfile.clamp01(ctx.beatInBar / (double) beats) * beats;
		double barFrac = clampedBeat / (double) beats;
		int beatIdx = Math.min(beats - 1, (int) Math.floor(clampedBeat));
		double t = DanceMotionProfile.clamp01(clampedBeat - beatIdx);
		double energyAmp = DanceMotionProfile.swayEnergy(ctx.energy);
		double hopScale = ctx.stayball ? DanceMotionProfile.STAYBALL_HOP_SCALE : DanceMotionProfile.BALL_HOP_SCALE;
		double theta0 = DanceMotionProfile.theta(ctx.startSlot);
		boolean glideBar = (ctx.barIndex & 1) == 0;
		double beatWave = Math.sin(Math.PI * t);
		double arc = Math.sin(Math.PI * barFrac);
		double theta;
		double radius;
		double hopY;
		double sy;
		double roll;
		double spin;
		double lean;
		double pitch;
		if (glideBar) {
			double ease = 0.5 - 0.5 * Math.cos(Math.PI * barFrac);
			theta = theta0 + direction * (Math.PI / 4.0) * ease;
			radius = DanceMotionProfile.ORBIT_RADIUS + DanceMotionProfile.CELTIC_GLIDE_RADIAL * arc * energyAmp;
			hopY = (beatIdx == 0 ? DanceMotionProfile.CELTIC_GLIDE_HOP_0 : DanceMotionProfile.CELTIC_GLIDE_HOP_WEAK)
					* beatWave * beatWave * hopScale * energyAmp;
			sy = 1.0 + (beatIdx == 0 ? DanceMotionProfile.CELTIC_GLIDE_SY_0 : DanceMotionProfile.CELTIC_GLIDE_SY_WEAK)
					* beatWave * energyAmp;
			roll = direction * Math.toRadians(DanceMotionProfile.CELTIC_ROLL_DEG) * arc * energyAmp;
			spin = direction * Math.toRadians(DanceMotionProfile.CELTIC_SPIN_DEG) * arc * energyAmp;
			lean = direction * Math.toRadians(DanceMotionProfile.CELTIC_LEAN_DEG) * arc * energyAmp;
			pitch = beatIdx == 0
					? -Math.toRadians(DanceMotionProfile.CELTIC_GLIDE_PITCH_DEG) * beatWave * energyAmp
					: 0.0;
		} else {
			theta = theta0;
			radius = DanceMotionProfile.ORBIT_RADIUS - DanceMotionProfile.CELTIC_HOLD_RADIAL * arc * energyAmp;
			hopY = beatIdx == 0
					? DanceMotionProfile.CELTIC_HOLD_HOP * beatWave * beatWave * hopScale * energyAmp
					: 0.0;
			sy = 1.0 + DanceMotionProfile.CELTIC_HOLD_SY * arc * energyAmp;
			roll = -direction * Math.toRadians(DanceMotionProfile.CELTIC_ROLL_DEG) * arc * energyAmp;
			spin = 0.0;
			lean = 0.0;
			pitch = beatIdx == 0
					? -Math.toRadians(DanceMotionProfile.CELTIC_HOLD_PITCH_DEG) * beatWave * energyAmp
					: 0.0;
		}
		StylePose.fillAtPolar(ctx, out, radius, theta, hopY, sy, spin, roll, lean, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		double offset = 0.5 * beatsPerBar;
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, offset, beatsPerBar)) {
			return;
		}
		int eventBar = DanceParticles.eventBar(currBeat, offset, beatsPerBar);
		if (!DanceParticles.picked(binding, eventBar, 2, 3)) {
			return;
		}
		int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
		double theta = DanceMotionProfile.theta(startSlot);
		if ((eventBar & 1) == 0) {
			theta += direction * (Math.PI / 8.0);
		}
		DanceParticles.snowflake(level, binding, DanceMotionProfile.ORBIT_RADIUS, theta,
				DanceMotionProfile.CELTIC_SNOW_Y, DanceMotionProfile.CELTIC_SNOW_VY);
		DanceParticles.endRod(level, binding, DanceMotionProfile.ORBIT_RADIUS, theta,
				DanceMotionProfile.CELTIC_GLOW_Y, DanceMotionProfile.CELTIC_GLOW_VY);
	}
}
