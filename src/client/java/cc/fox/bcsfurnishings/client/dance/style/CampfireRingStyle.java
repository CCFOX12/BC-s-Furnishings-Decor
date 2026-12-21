package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class CampfireRingStyle implements DanceStyle {
	private final int direction;

	CampfireRingStyle(int direction) {
		this.direction = direction < 0 ? -1 : 1;
	}

	@Override
	public int slotAdvancePerBar() {
		return direction;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		int hopBeats = DanceMotionProfile.hopBeats(ctx.beatsPerBar);
		double hopScale = ctx.stayball ? DanceMotionProfile.STAYBALL_HOP_SCALE : DanceMotionProfile.BALL_HOP_SCALE;
		double squash = ctx.stayball ? DanceMotionProfile.STAYBALL_SQUASH_SCALE : DanceMotionProfile.BALL_SQUASH_SCALE;
		double damping = ctx.stayball ? DanceMotionProfile.STAYBALL_LANDING_DAMPING : DanceMotionProfile.BALL_LANDING_DAMPING;
		double jitterMul = 1.0 + ctx.jitter;
		double energyMul = DanceMotionProfile.CAMPFIRE_ENERGY_BASE + DanceMotionProfile.CAMPFIRE_ENERGY_SPAN * ctx.energy;
		double hopY;
		double sy;
		double spin = 0.0;
		double roll = 0.0;
		double lean = 0.0;
		double theta;
		if (ctx.beatInBar < hopBeats) {
			int hopIndex = (int) Math.floor(ctx.beatInBar);
			double t = ctx.beatInBar - hopIndex;
			boolean first = hopIndex == 0;
			theta = DanceMotionProfile.theta(ctx.startSlot);
			double h = (first ? DanceMotionProfile.HOP_HEIGHT_1 : DanceMotionProfile.HOP_HEIGHT_2)
					* hopScale * jitterMul * energyMul;
			hopY = DanceMotionProfile.hopY(t, h);
			sy = DanceMotionProfile.hopSy(t, first, squash, damping);
			double tilt = Math.toRadians(DanceMotionProfile.TILT_ROLL_DEG) * jitterMul * DanceParticles.hopEnvelope(t) * energyMul;
			roll = first ? tilt : -tilt;
		} else {
			double w = (ctx.beatInBar - hopBeats) / 2.0;
			double theta0 = DanceMotionProfile.theta(ctx.startSlot);
			theta = DanceMotionProfile.lerp(theta0, theta0 + direction * (Math.PI / 4.0), DanceMotionProfile.easeInOutCubic(w));
			double h = DanceMotionProfile.MOVE_HOP_HEIGHT * hopScale * jitterMul * energyMul;
			hopY = DanceMotionProfile.hopY(w, h);
			sy = DanceMotionProfile.hopSy(w, false, squash, damping);
			spin = direction * DanceMotionProfile.easeOutBack(w, DanceMotionProfile.SPIN_OVERSHOOT) * Math.PI * 2.0;
			double speed = 4.0 * DanceMotionProfile.clamp01(w) * (1.0 - DanceMotionProfile.clamp01(w));
			lean = direction * Math.toRadians(DanceMotionProfile.MOVE_PITCH_DEG) * speed;
		}
		StylePose.fillAtTheta(ctx, out, theta, hopY, sy, spin, roll, lean, 0.0);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		int hopBeats = DanceMotionProfile.hopBeats(beatsPerBar);
		for (int hop = 0; hop < hopBeats; hop++) {
			double offset = hop + DanceMotionProfile.AIR_END;
			if (DanceMotionProfile.crossed(prevBeat, currBeat, offset, beatsPerBar)) {
				int startSlot = DanceParticles.startSlot(binding, chart, DanceParticles.eventBar(currBeat, offset, beatsPerBar));
				DanceParticles.landDust(level, binding, 4, DanceMotionProfile.theta(startSlot));
			}
		}
		double moveLand = DanceMotionProfile.moveLandOffset(hopBeats);
		if (DanceMotionProfile.crossed(prevBeat, currBeat, moveLand, beatsPerBar)) {
			int startSlot = DanceParticles.startSlot(binding, chart, DanceParticles.eventBar(currBeat, moveLand, beatsPerBar));
			DanceParticles.landDust(level, binding, 4, DanceMotionProfile.theta(startSlot + direction));
		}
		if (DanceMotionProfile.crossed(prevBeat, currBeat, hopBeats, beatsPerBar)) {
			int startSlot = DanceParticles.startSlot(binding, chart, DanceParticles.eventBar(currBeat, hopBeats, beatsPerBar));
			long bar = DanceParticles.eventBar(currBeat, hopBeats, beatsPerBar);
			DanceParticles.noteIfHashed(level, binding, bar, DanceMotionProfile.theta(startSlot));
		}
	}
}
