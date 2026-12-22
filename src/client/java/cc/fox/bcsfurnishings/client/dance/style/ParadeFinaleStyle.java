package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class ParadeFinaleStyle implements DanceStyle {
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
		int lane = ParadeFormation.lane(ctx.homeSlot);
		double env = DanceParticles.hopEnvelope(clock.t());
		double baseR = ParadeFormation.baseRadius(ctx.homeSlot);
		double radius = baseR + (lane == 1
				? DanceMotionProfile.PARADE_FINALE_OUTER_RADIAL
				: -DanceMotionProfile.PARADE_FINALE_INNER_RADIAL) * env * energyAmp * act;
		double h = (strong ? DanceMotionProfile.PARADE_FINALE_STRONG_HOP : DanceMotionProfile.PARADE_FINALE_WEAK_HOP)
				* hopScale * jitterMul * energyAmp * act;
		double hopY = DanceMotionProfile.hopY(clock.t(), h);
		double sy = ParadeFormation.restBreathSy(ctx, DanceMotionProfile.hopSy(clock.t(), strong, squash, damping));
		double roll;
		double pitch;
		double spin;
		boolean twirl = (ctx.barIndex & 3) == 3
				&& clock.clampedBeat() >= 2.0
				&& ((ParadeFormation.row(ctx.homeSlot) & 1) == ((ctx.barIndex >> 2) & 1));
		if (twirl) {
			double twirlSpan = Math.max(1.0, clock.beats() - 2.0);
			double twirlU = (clock.clampedBeat() - 2.0) / twirlSpan;
			spin = Math.PI * 2.0 * DanceMotionProfile.smoothstep(twirlU) * act;
			roll = 0.0;
			pitch = Math.toRadians(DanceMotionProfile.PARADE_FINALE_TWIRL_PITCH_DEG)
					* Math.sin(Math.PI * twirlU) * act;
		} else {
			double swayPhase = (ctx.barIndex * (double) clock.beats() + clock.clampedBeat()) * Math.PI;
			double laneSign = lane == 0 ? -1.0 : 1.0;
			roll = Math.toRadians(DanceMotionProfile.PARADE_STRUT_ROLL_DEG) * Math.sin(swayPhase) * jitterMul * energyAmp * act;
			spin = (Math.toRadians(DanceMotionProfile.PARADE_STRUT_SPIN_DEG) * Math.sin(swayPhase)
					+ laneSign * Math.toRadians(DanceMotionProfile.PARADE_STRUT_LANE_SPIN_DEG) * env) * energyAmp * act;
			pitch = (strong
					? -Math.toRadians(DanceMotionProfile.PARADE_STRUT_STRONG_PITCH_DEG)
					: Math.toRadians(DanceMotionProfile.PARADE_STRUT_WEAK_PITCH_DEG)) * env * energyAmp * act;
		}
		StylePose.fillAtPolarFacing(
				ctx, out, radius, theta, DanceMotionProfile.PARADE_FACING_CW, hopY, sy, spin, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		if (!ParadeFormation.allowMotionParticles(chart, currBeat)) {
			return;
		}
		int beatsPerBar = chart.beatsPerBar();
		emitBurst(level, binding, chart, prevBeat, currBeat, 0.0);
		if (beatsPerBar >= 3) {
			emitBurst(level, binding, chart, prevBeat, currBeat, 2.0);
		}
		if (DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, beatsPerBar)
				&& ParadeFormation.row(binding.homeSlot) == 0) {
			int bar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
			double theta = ParadeFormation.dollTheta(
					binding.homeSlot, chart.cumulativeSlotAtBar(bar), ParadeFormation.twoCycleAdvance(bar, 0.0, 1.5));
			double radius = ParadeFormation.baseRadius(binding.homeSlot);
			DanceParticles.note(level, binding, bar, radius, theta);
		}
		emitStrongLand(level, binding, chart, prevBeat, currBeat, 0.0);
		if (beatsPerBar >= 3) {
			emitStrongLand(level, binding, chart, prevBeat, currBeat, 2.0);
		}
	}

	private static void emitBurst(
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
		DanceParticles.firework(level, binding, radius, theta,
				DanceMotionProfile.PARADE_FINALE_FIREWORK_Y, DanceMotionProfile.PARADE_FINALE_FIREWORK_VY);
		DanceParticles.spark(level, binding, radius, theta, DanceMotionProfile.PARADE_FINALE_SPARK_Y);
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
		double u = (beatOffset + 1.0) / (double) Math.max(1, beatsPerBar);
		double theta = ParadeFormation.dollTheta(
				binding.homeSlot, chart.cumulativeSlotAtBar(eventBar), ParadeFormation.twoCycleAdvance(eventBar, u, 1.5));
		double radius = ParadeFormation.baseRadius(binding.homeSlot);
		DanceParticles.landDust(level, binding, 1, radius, theta);
	}
}
