package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class PairSwapStyle implements DanceStyle {
	@Override
	public int slotAdvancePerBar() {
		return 0;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		int hopBeats = DanceMotionProfile.hopBeats(ctx.beatsPerBar);
		double hopScale = ctx.stayball ? DanceMotionProfile.STAYBALL_HOP_SCALE : DanceMotionProfile.BALL_HOP_SCALE;
		double squash = ctx.stayball ? DanceMotionProfile.STAYBALL_SQUASH_SCALE : DanceMotionProfile.BALL_SQUASH_SCALE;
		double damping = ctx.stayball ? DanceMotionProfile.STAYBALL_LANDING_DAMPING : DanceMotionProfile.BALL_LANDING_DAMPING;
		double jitterMul = 1.0 + ctx.jitter;
		double energyAmp = DanceMotionProfile.bounceEnergy(ctx.energy);
		int partnerSlot = ctx.startSlot ^ 1;
		boolean isOddSlot = (ctx.startSlot & 1) != 0;
		boolean returnBar = (ctx.barIndex & 1) != 0;
		int fromSlot = returnBar ? partnerSlot : ctx.startSlot;
		int toSlot = returnBar ? ctx.startSlot : partnerSlot;
		double hopY;
		double sy;
		double roll = 0.0;
		double lean = 0.0;
		double theta;
		double radius = DanceMotionProfile.ORBIT_RADIUS;
		if (ctx.beatInBar < hopBeats) {
			int hopIndex = (int) Math.floor(ctx.beatInBar);
			double t = ctx.beatInBar - hopIndex;
			boolean first = hopIndex == 0;
			theta = DanceMotionProfile.theta(fromSlot);
			double h = (first ? DanceMotionProfile.HOP_HEIGHT_1 : DanceMotionProfile.HOP_HEIGHT_2)
					* DanceMotionProfile.PAIR_SWAP_IDLE_HOP_SCALE * hopScale * jitterMul * energyAmp;
			hopY = DanceMotionProfile.hopY(t, h);
			sy = DanceMotionProfile.hopSy(t, first, squash, damping);
			double tilt = Math.toRadians(DanceMotionProfile.PAIR_SWAP_TILT_DEG)
					* jitterMul * DanceParticles.hopEnvelope(t) * energyAmp;
			roll = first ? tilt : -tilt;
		} else {
			double w = (ctx.beatInBar - hopBeats) / 2.0;
			double wClamped = DanceMotionProfile.clamp01(w);
			theta = DanceMotionProfile.lerp(
					DanceMotionProfile.theta(fromSlot),
					DanceMotionProfile.theta(toSlot),
					DanceMotionProfile.easeInOutCubic(w));
			boolean outerArc = isOddSlot ^ returnBar;
			double arc = outerArc ? DanceMotionProfile.PAIR_SWAP_OUTER_ARC : -DanceMotionProfile.PAIR_SWAP_INNER_ARC;
			radius = DanceMotionProfile.ORBIT_RADIUS + arc * Math.sin(Math.PI * wClamped);
			double h = DanceMotionProfile.MOVE_HOP_HEIGHT * DanceMotionProfile.PAIR_SWAP_HOP_SCALE
					* hopScale * jitterMul * energyAmp;
			hopY = DanceMotionProfile.hopY(w, h);
			sy = DanceMotionProfile.hopSy(w, false, squash, damping);
			double dir = toSlot > fromSlot ? 1.0 : -1.0;
			lean = dir * Math.toRadians(DanceMotionProfile.PAIR_SWAP_LEAN_DEG) * 4.0 * wClamped * (1.0 - wClamped);
		}
		StylePose.fillAtPolar(ctx, out, radius, theta, hopY, sy, 0.0, roll, lean, 0.0);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		int hopBeats = DanceMotionProfile.hopBeats(beatsPerBar);
		for (int hop = 0; hop < hopBeats; hop++) {
			double offset = hop + DanceMotionProfile.AIR_END;
			if (DanceMotionProfile.crossed(prevBeat, currBeat, offset, beatsPerBar)) {
				int eventBar = DanceParticles.eventBar(currBeat, offset, beatsPerBar);
				int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
				int fromSlot = (eventBar & 1) == 0 ? startSlot : startSlot ^ 1;
				DanceParticles.landDust(level, binding, 2, DanceMotionProfile.theta(fromSlot));
			}
		}
		double moveLand = DanceMotionProfile.moveLandOffset(hopBeats);
		if (DanceMotionProfile.crossed(prevBeat, currBeat, moveLand, beatsPerBar)) {
			int eventBar = DanceParticles.eventBar(currBeat, moveLand, beatsPerBar);
			int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
			int toSlot = (eventBar & 1) == 0 ? startSlot ^ 1 : startSlot;
			DanceParticles.landDust(level, binding, 3, DanceMotionProfile.theta(toSlot));
		}
		if (DanceMotionProfile.crossed(prevBeat, currBeat, hopBeats, beatsPerBar)) {
			int eventBar = DanceParticles.eventBar(currBeat, hopBeats, beatsPerBar);
			int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
			int fromSlot = (eventBar & 1) == 0 ? startSlot : startSlot ^ 1;
			DanceParticles.noteIfHashed(level, binding, eventBar, DanceMotionProfile.theta(fromSlot));
		}
	}
}
