package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;

final class ParadeFormation {
	private ParadeFormation() {
	}

	static int row(int homeSlot) {
		return Math.floorMod(homeSlot, 8) / 2;
	}

	static int lane(int homeSlot) {
		return Math.floorMod(homeSlot, 8) & 1;
	}

	static double baseRadius(int homeSlot) {
		return lane(homeSlot) == 0
				? DanceMotionProfile.PARADE_INNER_RADIUS
				: DanceMotionProfile.PARADE_OUTER_RADIUS;
	}

	static double leadTheta(int cumulativeSlot, double barAdvanceSlots) {
		return (cumulativeSlot + barAdvanceSlots) * (Math.PI / 4.0);
	}

	static double dollTheta(int homeSlot, int cumulativeSlot, double barAdvanceSlots) {
		return leadTheta(cumulativeSlot, barAdvanceSlots)
				- row(homeSlot) * DanceMotionProfile.PARADE_ROW_GAP_RAD;
	}

	static double twoCycleAdvance(int barIndex, double u, double speed) {
		return (barIndex & 1) == 0 ? speed * u : -0.5 + speed * u;
	}

	static double restBreathSy(DanceSolveContext ctx, double animatedSy) {
		BeatClock clock = BeatClock.of(ctx);
		double barFrac = clock.clampedBeat() / (double) clock.beats();
		double restSy = 1.0 + DanceMotionProfile.PARADE_REST_BREATH * Math.sin(Math.PI * 2.0 * barFrac);
		return DanceMotionProfile.lerp(restSy, animatedSy, ctx.restActivity);
	}

	static boolean allowMotionParticles(DanceChart chart, double currBeat) {
		return chart.restActivity(currBeat) >= 0.35;
	}

	record BeatClock(int beats, double clampedBeat, int beatIdx, double t) {
		static BeatClock of(DanceSolveContext ctx) {
			int beats = Math.max(1, ctx.beatsPerBar);
			double clampedBeat = DanceMotionProfile.clamp01(ctx.beatInBar / (double) beats) * beats;
			int beatIdx = Math.min(beats - 1, (int) Math.floor(clampedBeat));
			double t = DanceMotionProfile.clamp01(clampedBeat - beatIdx);
			return new BeatClock(beats, clampedBeat, beatIdx, t);
		}

		double barFrac() {
			return clampedBeat / (double) beats;
		}
	}
}
