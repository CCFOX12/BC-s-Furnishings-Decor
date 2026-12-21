package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class StarBounceStyle implements DanceStyle {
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
		double energyAmp = DanceMotionProfile.bounceEnergy(ctx.energy);
		double totalBeat = ctx.barIndex * (double) ctx.beatsPerBar + ctx.beatInBar;
		int beatIdx = (int) Math.floor(ctx.beatInBar);
		double t = ctx.beatInBar - beatIdx;
		boolean oddSlot = (ctx.startSlot & 1) != 0;
		boolean active = ((beatIdx & 1) == 0) ^ oddSlot;
		double groupSign = oddSlot ? -1.0 : 1.0;
		double radius = DanceMotionProfile.ORBIT_RADIUS
				- DanceMotionProfile.STAR_RADIAL_AMP * groupSign * Math.sin(Math.PI * totalBeat) * energyAmp;
		double h = (active ? DanceMotionProfile.STAR_ACTIVE_HOP : DanceMotionProfile.STAR_IDLE_HOP)
				* hopScale * jitterMul * energyAmp;
		double hopY = DanceMotionProfile.hopY(t, h);
		double sy = DanceMotionProfile.hopSy(t, active, squash, damping);
		double env = DanceParticles.hopEnvelope(t);
		double tiltSign = active ? groupSign : -groupSign * DanceMotionProfile.STAR_IDLE_TILT_SCALE;
		double roll = Math.toRadians(DanceMotionProfile.STAR_TILT_DEG) * tiltSign * env * jitterMul * energyAmp;
		double pitch = active ? -Math.toRadians(DanceMotionProfile.STAR_NOD_DEG) * env * energyAmp : 0.0;
		StylePose.fillAtPolar(ctx, out, radius, DanceMotionProfile.theta(ctx.startSlot), hopY, sy, 0.0, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		int approxBar = Math.max(0, (int) Math.floor(currBeat / beatsPerBar));
		int startSlot = DanceParticles.startSlot(binding, chart, approxBar);
		boolean oddSlot = (startSlot & 1) != 0;
		double landOffset = oddSlot ? 1.0 + DanceMotionProfile.AIR_END : DanceMotionProfile.AIR_END;
		if (DanceMotionProfile.crossed(prevBeat, currBeat, landOffset, 2.0)) {
			DanceParticles.landDust(level, binding, 2, DanceMotionProfile.theta(startSlot));
		}
		double cycle = 2.0 * beatsPerBar;
		if (DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, cycle)) {
			int bar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
			int slot = DanceParticles.startSlot(binding, chart, bar);
			DanceParticles.noteIfHashed(level, binding, bar, DanceMotionProfile.theta(slot));
		}
	}
}
