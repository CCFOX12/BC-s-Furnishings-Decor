package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class RadialBreatheStyle implements DanceStyle {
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
		double energyMul = DanceMotionProfile.bounceEnergy(ctx.energy);
		double barFrac = ctx.beatsPerBar <= 0 ? 0.0 : ctx.beatInBar / ctx.beatsPerBar;
		double swing = Math.sin(Math.PI * 2.0 * barFrac);
		double radius = DanceMotionProfile.ORBIT_RADIUS - DanceMotionProfile.RADIAL_AMP * swing;
		double hopSpan = ctx.beatsPerBar / 2.0;
		double pos = hopSpan <= 0.0 ? 0.0 : ctx.beatInBar / hopSpan;
		int hopIndex = (int) Math.min(1, Math.floor(pos));
		double t = pos - Math.floor(pos);
		if (pos >= 2.0) {
			hopIndex = 1;
			t = 1.0;
		}
		double h = DanceMotionProfile.HOP_HEIGHT_1 * DanceMotionProfile.RADIAL_HOP_SCALE * hopScale * jitterMul * energyMul;
		double hopY = DanceMotionProfile.hopY(t, h);
		double sy = DanceMotionProfile.hopSy(t, hopIndex == 0, squash, damping);
		double gather = Math.max(0.0, swing);
		double spread = Math.max(0.0, -swing);
		double pitch = -Math.toRadians(DanceMotionProfile.RADIAL_NOD_DEG) * gather * energyMul;
		double tilt = Math.toRadians(DanceMotionProfile.RADIAL_TILT_DEG) * jitterMul * DanceParticles.hopEnvelope(t) * spread * energyMul;
		double roll = hopIndex == 0 ? tilt : -tilt;
		StylePose.fillAtPolar(ctx, out, radius, DanceMotionProfile.theta(ctx.startSlot), hopY, sy, 0.0, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		double hopSpan = beatsPerBar / 2.0;
		for (int hop = 0; hop < 2; hop++) {
			double offset = hop * hopSpan + DanceMotionProfile.AIR_END * hopSpan;
			if (!DanceMotionProfile.crossed(prevBeat, currBeat, offset, beatsPerBar)) {
				continue;
			}
			int eventBar = DanceParticles.eventBar(currBeat, offset, beatsPerBar);
			int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
			double barFrac = currBeat / beatsPerBar - Math.floor(currBeat / beatsPerBar);
			double radius = DanceMotionProfile.ORBIT_RADIUS - DanceMotionProfile.RADIAL_AMP * Math.sin(Math.PI * 2.0 * barFrac);
			DanceParticles.landDust(level, binding, 2, radius, DanceMotionProfile.theta(startSlot));
		}
	}
}
