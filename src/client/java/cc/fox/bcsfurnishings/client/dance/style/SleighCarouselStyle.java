package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class SleighCarouselStyle implements DanceStyle {
	private final int direction;

	SleighCarouselStyle(int direction) {
		this.direction = direction < 0 ? -1 : 1;
	}

	@Override
	public int slotAdvancePerBar() {
		return direction;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		double hopScale = ctx.stayball ? DanceMotionProfile.STAYBALL_HOP_SCALE : DanceMotionProfile.BALL_HOP_SCALE;
		double squash = ctx.stayball ? DanceMotionProfile.STAYBALL_SQUASH_SCALE : DanceMotionProfile.BALL_SQUASH_SCALE;
		double damping = ctx.stayball ? DanceMotionProfile.STAYBALL_LANDING_DAMPING : DanceMotionProfile.BALL_LANDING_DAMPING;
		double jitterMul = 1.0 + ctx.jitter;
		double energyAmp = DanceMotionProfile.bounceEnergy(ctx.energy);
		int beats = Math.max(1, ctx.beatsPerBar);
		int beatIdx = Math.min(beats - 1, Math.max(0, (int) Math.floor(ctx.beatInBar)));
		double t = DanceMotionProfile.clamp01(ctx.beatInBar - beatIdx);
		boolean strong = (beatIdx & 1) == 0;
		double h = (strong ? DanceMotionProfile.SLEIGH_STRONG_HOP : DanceMotionProfile.SLEIGH_WEAK_HOP)
				* hopScale * jitterMul * energyAmp;
		double hopY = DanceMotionProfile.hopY(t, h);
		double sy = DanceMotionProfile.hopSy(t, strong, squash, damping);
		double airU = DanceMotionProfile.clamp01(
				(t - DanceMotionProfile.CROUCH_END) / (DanceMotionProfile.AIR_END - DanceMotionProfile.CROUCH_END));
		double stepProgress = (beatIdx + DanceMotionProfile.smoothstep(airU)) / (double) beats;
		double theta = DanceMotionProfile.theta(ctx.startSlot) + direction * (Math.PI / 4.0) * stepProgress;
		double env = DanceParticles.hopEnvelope(t);
		double side = strong ? 1.0 : -1.0;
		double roll = side * Math.toRadians(DanceMotionProfile.SLEIGH_ROLL_DEG) * env * jitterMul * energyAmp;
		double lean = direction * Math.toRadians(DanceMotionProfile.SLEIGH_LEAN_DEG) * env * energyAmp;
		double spin = side * Math.toRadians(DanceMotionProfile.SLEIGH_SPIN_DEG) * env * energyAmp;
		double pitch = strong ? -Math.toRadians(DanceMotionProfile.SLEIGH_PITCH_DEG) * env * energyAmp : 0.0;
		double radial = strong ? DanceMotionProfile.SLEIGH_STRONG_RADIAL : DanceMotionProfile.SLEIGH_WEAK_RADIAL;
		double radius = DanceMotionProfile.ORBIT_RADIUS + radial * env * energyAmp;
		StylePose.fillAtPolar(ctx, out, radius, theta, hopY, sy, spin, roll, lean, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		emitStrongLand(level, binding, chart, prevBeat, currBeat, 0.0);
		if (beatsPerBar >= 3) {
			emitStrongLand(level, binding, chart, prevBeat, currBeat, 2.0);
		}
		emitTakeoffFirework(level, binding, chart, prevBeat, currBeat, 0.0);
		if (beatsPerBar >= 3) {
			emitTakeoffFirework(level, binding, chart, prevBeat, currBeat, 2.0);
		}
		double cycle = 2.0 * beatsPerBar;
		if (DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, cycle)) {
			int bar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
			int startSlot = DanceParticles.startSlot(binding, chart, bar);
			DanceParticles.noteIfHashed(level, binding, bar, DanceMotionProfile.theta(startSlot));
		}
	}

	private void emitStrongLand(
			ClientLevel level,
			DanceBinding binding,
			DanceChart chart,
			double prevBeat,
			double currBeat,
			double beatOffset
	) {
		int beatsPerBar = chart.beatsPerBar();
		double offset = beatOffset + DanceMotionProfile.AIR_END;
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, offset, beatsPerBar)) {
			return;
		}
		int eventBar = DanceParticles.eventBar(currBeat, offset, beatsPerBar);
		int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
		double theta = DanceMotionProfile.theta(startSlot)
				+ direction * (Math.PI / 4.0) * (beatOffset + 1.0) / (double) Math.max(1, beatsPerBar);
		DanceParticles.landDust(level, binding, 1, theta);
	}

	private void emitTakeoffFirework(
			ClientLevel level,
			DanceBinding binding,
			DanceChart chart,
			double prevBeat,
			double currBeat,
			double offset
	) {
		int beatsPerBar = chart.beatsPerBar();
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, offset, beatsPerBar)) {
			return;
		}
		int eventBar = DanceParticles.eventBar(currBeat, offset, beatsPerBar);
		if (!DanceParticles.picked(binding, eventBar * 2L + (offset > 1.0 ? 1L : 0L), 1, 2)) {
			return;
		}
		int startSlot = DanceParticles.startSlot(binding, chart, eventBar);
		double theta = DanceMotionProfile.theta(startSlot)
				+ direction * (Math.PI / 4.0) * offset / (double) Math.max(1, beatsPerBar);
		DanceParticles.firework(level, binding, DanceMotionProfile.ORBIT_RADIUS, theta,
				DanceMotionProfile.SLEIGH_FIREWORK_Y, DanceMotionProfile.SLEIGH_FIREWORK_VY);
	}
}
