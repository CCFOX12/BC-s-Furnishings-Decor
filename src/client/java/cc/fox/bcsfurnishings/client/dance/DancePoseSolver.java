package cc.fox.bcsfurnishings.client.dance;

import cc.fox.bcsfurnishings.client.dance.style.DanceSolveContext;
import cc.fox.bcsfurnishings.client.dance.style.DanceStyle;
import cc.fox.bcsfurnishings.client.dance.style.DanceStyles;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import org.jspecify.annotations.Nullable;

final class DancePoseSolver {
	private static final DanceSolveContext CTX = new DanceSolveContext();
	private static final DanceSolveContext READY_CTX = new DanceSolveContext();
	private static final DancePose SCRATCH_A = new DancePose();
	private static final DancePose SCRATCH_B = new DancePose();
	private static final DancePose SCRATCH_OUT = new DancePose();

	private DancePoseSolver() {
	}

	static @Nullable DancePose solve(DanceBinding binding, long nowNanos, boolean paused, float partialTick, float nativeYawRad) {
		if (binding.chart == null || binding.jukeboxPos == null) {
			return null;
		}
		if (binding.phase == DanceBinding.Phase.EXITING && binding.scrambleExit) {
			double progress = DanceMotionProfile.lerp(binding.prevExitProgress, binding.currExitProgress, partialTick);
			ScrambleTransition.solveOut(binding, progress, nativeYawRad, SCRATCH_OUT);
			return copyResult(SCRATCH_OUT);
		}
		float weight = (float) DanceMotionProfile.clamp01(
				DanceMotionProfile.lerp(binding.prevWeight, binding.currWeight, partialTick));
		if (weight <= 0.0F && binding.phase == DanceBinding.Phase.EXITING) {
			return null;
		}
		DanceChart chart = binding.chart;
		if (binding.phase != DanceBinding.Phase.EXITING && binding.session != null && binding.session.audioDelaySec > 0.0) {
			double musicElapsed = binding.session.musicElapsedSec(nowNanos, paused);
			if (musicElapsed < 0.0) {
				double rawElapsed = binding.session.elapsedSec(nowNanos, paused);
				double u = binding.session.audioDelaySec <= 0.0 ? 1.0 : rawElapsed / binding.session.audioDelaySec;
				ScrambleTransition.solveIn(binding, chart, u, nativeYawRad, SCRATCH_OUT);
				return copyResult(SCRATCH_OUT);
			}
		}
		double beat;
		if (binding.phase == DanceBinding.Phase.EXITING || binding.session == null) {
			beat = binding.frozenBeat;
		} else {
			beat = binding.chart.beatAt(binding.session.musicElapsedSec(nowNanos, paused));
		}
		int beatsPerBar = chart.beatsPerBar();
		DancePose out = SCRATCH_OUT;
		if (beat < 0.0) {
			if (chart.scrambleInSec() > 0.0) {
				solveReadyPose(binding, chart, nativeYawRad, out);
				return copyResult(out);
			}
			fillContext(CTX, binding, chart, -1, 0.0, nativeYawRad, weight);
			CTX.startSlot = binding.homeSlot;
			CTX.energy = 1.0;
			CTX.homeSlot = binding.homeSlot;
			CTX.cumulativeSlot = 0;
			DanceStyles.get(DanceStyles.GENTLE_SWAY).solve(CTX, out);
			return copyResult(out);
		}
		int barIndex = (int) Math.floor(beat / beatsPerBar);
		double beatInBar = beat - (double) barIndex * beatsPerBar;
		DanceStyle current = chart.styleAtBar(barIndex);
		fillContext(CTX, binding, chart, barIndex, beatInBar, nativeYawRad, weight);
		current.solve(CTX, SCRATCH_B);
		if (barIndex > 0 && beatInBar < DanceMotionProfile.SECTION_BLEND_BEATS) {
			DanceStyle previous = chart.styleAtBar(barIndex - 1);
			if (previous != current) {
				fillContext(CTX, binding, chart, barIndex - 1, beatsPerBar, nativeYawRad, weight);
				previous.solve(CTX, SCRATCH_A);
				double alpha = DanceMotionProfile.smoothstep(beatInBar / DanceMotionProfile.SECTION_BLEND_BEATS);
				DancePose.blend(SCRATCH_A, SCRATCH_B, alpha, out);
				return copyResult(out);
			}
		}
		out.copyFrom(SCRATCH_B);
		return copyResult(out);
	}

	static double effectiveBeat(DanceBinding binding, long nowNanos, boolean paused) {
		if (binding.phase == DanceBinding.Phase.EXITING || binding.session == null || binding.chart == null) {
			return binding.frozenBeat;
		}
		return binding.chart.beatAt(binding.session.musicElapsedSec(nowNanos, paused));
	}

	static void solveReadyPose(DanceBinding binding, DanceChart chart, float nativeYawRad, DancePose out) {
		fillContext(READY_CTX, binding, chart, 0, 0.0, nativeYawRad, 1.0F);
		READY_CTX.restActivity = 0.0;
		READY_CTX.barMoveProgress = 0.0;
		READY_CTX.energy = chart.smoothEnergy(0.0);
		chart.styleAtBar(0).solve(READY_CTX, out);
	}

	private static void fillContext(
			DanceSolveContext ctx,
			DanceBinding binding,
			DanceChart chart,
			int barIndex,
			double beatInBar,
			float nativeYawRad,
			float weight
	) {
		ctx.barIndex = barIndex;
		ctx.beatInBar = beatInBar;
		ctx.beatsPerBar = chart.beatsPerBar();
		ctx.homeSlot = binding.homeSlot;
		ctx.cumulativeSlot = chart.cumulativeSlotAtBar(Math.max(barIndex, 0));
		ctx.startSlot = Math.floorMod(binding.homeSlot + ctx.cumulativeSlot, 8);
		double currBeat = barIndex * (double) chart.beatsPerBar() + beatInBar;
		ctx.restActivity = barIndex < 0 ? 1.0 : chart.restActivity(currBeat);
		ctx.barMoveProgress = barIndex < 0 ? 0.0 : chart.barMoveProgress(barIndex, beatInBar);
		ctx.energy = chart.smoothEnergy(Math.max(barIndex, 0) + beatInBar / Math.max(chart.beatsPerBar(), 1));
		ctx.stayball = binding.stayball;
		ctx.jitter = binding.jitter;
		ctx.homePos = binding.homePos;
		ctx.jukeboxPos = binding.jukeboxPos;
		ctx.nativeYaw = nativeYawRad;
		ctx.danceWeight = weight;
	}

	private static DancePose copyResult(DancePose source) {
		DancePose pose = new DancePose();
		pose.copyFrom(source);
		return pose;
	}
}
