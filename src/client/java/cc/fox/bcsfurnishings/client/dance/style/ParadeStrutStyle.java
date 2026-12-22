package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class ParadeStrutStyle implements DanceStyle {
	@Override
	public int slotAdvancePerBar() {
		return 1;
	}

	@Override
	public int slotAdvanceAtBar(int barIndex) {
		return (barIndex & 1) == 0 ? 2 : 1;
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
		double barAdvanceSlots = ParadeFormation.twoCycleAdvance(ctx.barIndex, u, 1.5);
		double theta = ParadeFormation.dollTheta(ctx.homeSlot, ctx.cumulativeSlot, barAdvanceSlots);
		double swayPhase = (ctx.barIndex * (double) clock.beats() + clock.clampedBeat()) * Math.PI;
		double laneSign = ParadeFormation.lane(ctx.homeSlot) == 0 ? -1.0 : 1.0;
		double radius = ParadeFormation.baseRadius(ctx.homeSlot)
				+ laneSign * DanceMotionProfile.PARADE_STRUT_RADIUS_AMP * Math.sin(swayPhase) * energyAmp * act;
		double h = (strong ? DanceMotionProfile.PARADE_STRUT_STRONG_HOP : DanceMotionProfile.PARADE_STRUT_WEAK_HOP)
				* hopScale * jitterMul * energyAmp * act;
		double hopY = DanceMotionProfile.hopY(clock.t(), h);
		double sy = ParadeFormation.restBreathSy(ctx, DanceMotionProfile.hopSy(clock.t(), strong, squash, damping));
		double env = DanceParticles.hopEnvelope(clock.t());
		double roll = Math.toRadians(DanceMotionProfile.PARADE_STRUT_ROLL_DEG) * Math.sin(swayPhase) * jitterMul * energyAmp * act;
		double spin = (Math.toRadians(DanceMotionProfile.PARADE_STRUT_SPIN_DEG) * Math.sin(swayPhase)
				+ laneSign * Math.toRadians(DanceMotionProfile.PARADE_STRUT_LANE_SPIN_DEG) * env) * energyAmp * act;
		double pitch = (strong
				? -Math.toRadians(DanceMotionProfile.PARADE_STRUT_STRONG_PITCH_DEG)
				: Math.toRadians(DanceMotionProfile.PARADE_STRUT_WEAK_PITCH_DEG)) * env * energyAmp * act;
		StylePose.fillAtPolarFacing(
				ctx, out, radius, theta, DanceMotionProfile.PARADE_FACING_CW, hopY, sy, spin, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		if (!ParadeFormation.allowMotionParticles(chart, currBeat)) {
			return;
		}
		int beatsPerBar = chart.beatsPerBar();
		emitTakeoffSpark(level, binding, chart, prevBeat, currBeat, 0.0);
		if (beatsPerBar >= 3) {
			emitTakeoffSpark(level, binding, chart, prevBeat, currBeat, 2.0);
		}
		if (DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, beatsPerBar)) {
			int bar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
			if (ParadeFormation.row(binding.homeSlot) == 0 || DanceParticles.picked(binding, bar, 2, 2)) {
				double theta = ParadeFormation.dollTheta(
						binding.homeSlot, chart.cumulativeSlotAtBar(bar), ParadeFormation.twoCycleAdvance(bar, 0.0, 1.5));
				double radius = ParadeFormation.baseRadius(binding.homeSlot);
				DanceParticles.note(level, binding, bar, radius, theta);
			}
		}
	}

	private static void emitTakeoffSpark(
			ClientLevel level,
			DanceBinding binding,
			DanceChart chart,
			double prevBeat,
			double currBeat,
			double beatOffset
	) {
		int beatsPerBar = chart.beatsPerBar();
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, beatOffset, beatsPerBar)) {
			return;
		}
		int eventBar = DanceParticles.eventBar(currBeat, beatOffset, beatsPerBar);
		if (!DanceParticles.picked(binding, eventBar * 2L + (beatOffset > 1.0 ? 1L : 0L), 2, 3)) {
			return;
		}
		double u = beatOffset / (double) Math.max(1, beatsPerBar);
		double theta = ParadeFormation.dollTheta(
				binding.homeSlot, chart.cumulativeSlotAtBar(eventBar), ParadeFormation.twoCycleAdvance(eventBar, u, 1.5));
		double radius = ParadeFormation.baseRadius(binding.homeSlot);
		DanceParticles.spark(level, binding, radius, theta, DanceMotionProfile.PARADE_STRUT_SPARK_Y);
	}
}
