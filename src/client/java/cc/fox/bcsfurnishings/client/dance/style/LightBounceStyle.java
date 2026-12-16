package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class LightBounceStyle implements DanceStyle {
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
		double t = ctx.beatInBar - Math.floor(ctx.beatInBar);
		boolean first = (((int) Math.floor(ctx.beatInBar)) & 1) == 0;
		double h = DanceMotionProfile.HOP_HEIGHT_1 * DanceMotionProfile.LIGHT_BOUNCE_HOP_SCALE * hopScale * jitterMul * energyMul;
		double hopY = DanceMotionProfile.hopY(t, h);
		double sy = DanceMotionProfile.hopSy(t, first, squash, damping);
		double tilt = Math.toRadians(DanceMotionProfile.LIGHT_BOUNCE_TILT_DEG) * jitterMul * DanceParticles.hopEnvelope(t) * energyMul;
		double roll = first ? tilt : -tilt;
		StylePose.fillAtTheta(ctx, out, DanceMotionProfile.theta(ctx.startSlot), hopY, sy, 0.0, roll, 0.0, 0.0);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, DanceMotionProfile.AIR_END, 1.0)) {
			return;
		}
		int eventBar = DanceParticles.eventBar(currBeat, DanceMotionProfile.AIR_END, chart.beatsPerBar());
		int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
		DanceParticles.landDust(level, binding, 2, DanceMotionProfile.theta(startSlot));
	}
}
