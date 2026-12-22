package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class ParadeMarchStyle implements DanceStyle {
	@Override
	public int slotAdvancePerBar() {
		return 1;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		double hopScale = ctx.stayball ? DanceMotionProfile.STAYBALL_HOP_SCALE : DanceMotionProfile.BALL_HOP_SCALE;
		double squash = ctx.stayball ? DanceMotionProfile.STAYBALL_SQUASH_SCALE : DanceMotionProfile.BALL_SQUASH_SCALE;
		double damping = ctx.stayball ? DanceMotionProfile.STAYBALL_LANDING_DAMPING : DanceMotionProfile.BALL_LANDING_DAMPING;
		double jitterMul = 1.0 + ctx.jitter;
		double energyAmp = DanceMotionProfile.bounceEnergy(ctx.energy);
		double act = ctx.restActivity;
		double u = ctx.barMoveProgress;
		ParadeFormation.BeatClock clock = ParadeFormation.BeatClock.of(ctx);
		boolean strong = (clock.beatIdx() & 1) == 0;
		double theta = ParadeFormation.dollTheta(ctx.homeSlot, ctx.cumulativeSlot, u);
		double radius = ParadeFormation.baseRadius(ctx.homeSlot);
		double swayPhase = (ctx.barIndex * (double) clock.beats() + clock.clampedBeat()) * Math.PI;
		double h = (strong ? DanceMotionProfile.PARADE_MARCH_STRONG_HOP : DanceMotionProfile.PARADE_MARCH_WEAK_HOP)
				* hopScale * jitterMul * energyAmp * act;
		double hopY = DanceMotionProfile.hopY(clock.t(), h);
		double animatedSy = DanceMotionProfile.hopSy(clock.t(), strong, squash, damping);
		double sy = ParadeFormation.restBreathSy(ctx, animatedSy);
		double roll = Math.toRadians(DanceMotionProfile.PARADE_MARCH_ROLL_DEG) * Math.sin(swayPhase) * jitterMul * energyAmp * act;
		double spin = Math.toRadians(DanceMotionProfile.PARADE_MARCH_SPIN_DEG) * Math.sin(swayPhase) * energyAmp * act;
		double pitch = -Math.toRadians(strong
				? DanceMotionProfile.PARADE_MARCH_STRONG_PITCH_DEG
				: DanceMotionProfile.PARADE_MARCH_WEAK_PITCH_DEG)
				* DanceParticles.hopEnvelope(clock.t()) * energyAmp * act;
		StylePose.fillAtPolarFacing(
				ctx, out, radius, theta, DanceMotionProfile.PARADE_FACING_CW, hopY, sy, spin, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		if (!ParadeFormation.allowMotionParticles(chart, currBeat)) {
			return;
		}
		int beatsPerBar = chart.beatsPerBar();
		emitStrongLand(level, binding, chart, prevBeat, currBeat, 0.0);
		if (beatsPerBar >= 3) {
			emitStrongLand(level, binding, chart, prevBeat, currBeat, 2.0);
		}
		double cycle = 2.0 * beatsPerBar;
		if (DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, cycle)) {
			int bar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
			double theta = ParadeFormation.dollTheta(binding.homeSlot, chart.cumulativeSlotAtBar(bar), 0.0);
			double radius = ParadeFormation.baseRadius(binding.homeSlot);
			DanceParticles.noteIfHashed(level, binding, bar, radius, theta);
		}
	}

	private static void emitStrongLand(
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
		if (!DanceParticles.picked(binding, eventBar * 2L + (offset > 1.0 ? 1L : 0L), 2, 3)) {
			return;
		}
		double progress = (beatOffset + 1.0) / (double) Math.max(1, beatsPerBar);
		double theta = ParadeFormation.dollTheta(binding.homeSlot, chart.cumulativeSlotAtBar(eventBar), progress);
		double radius = ParadeFormation.baseRadius(binding.homeSlot);
		DanceParticles.landDust(level, binding, 1, radius, theta);
	}
}
