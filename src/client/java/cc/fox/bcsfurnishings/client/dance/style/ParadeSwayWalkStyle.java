package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class ParadeSwayWalkStyle implements DanceStyle {
	@Override
	public int slotAdvancePerBar() {
		return 0;
	}

	@Override
	public int slotAdvanceAtBar(int barIndex) {
		return (barIndex & 1) == 0 ? 1 : 0;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		double hopScale = ctx.stayball ? DanceMotionProfile.STAYBALL_HOP_SCALE : DanceMotionProfile.BALL_HOP_SCALE;
		double jitterMul = 1.0 + ctx.jitter;
		double act = ctx.restActivity;
		double u = ctx.barMoveProgress;
		ParadeFormation.BeatClock clock = ParadeFormation.BeatClock.of(ctx);
		double barAdvanceSlots = ParadeFormation.twoCycleAdvance(ctx.barIndex, u, 0.5);
		double theta = ParadeFormation.dollTheta(ctx.homeSlot, ctx.cumulativeSlot, barAdvanceSlots);
		double radius = ParadeFormation.baseRadius(ctx.homeSlot);
		double swayPhase = (ctx.barIndex * (double) clock.beats() + clock.clampedBeat()) * Math.PI * 0.5;
		double hopY = DanceMotionProfile.PARADE_SWAY_HOP * Math.abs(Math.sin(swayPhase * 2.0)) * hopScale * act;
		double sy = ParadeFormation.restBreathSy(ctx, 1.0 + DanceMotionProfile.PARADE_SWAY_SY * Math.cos(swayPhase * 4.0) * act);
		double roll = Math.toRadians(DanceMotionProfile.PARADE_SWAY_ROLL_DEG) * Math.sin(swayPhase) * jitterMul * act;
		double spin = Math.toRadians(DanceMotionProfile.PARADE_SWAY_SPIN_DEG) * Math.sin(swayPhase) * act;
		double pitch = -Math.toRadians(DanceMotionProfile.PARADE_SWAY_PITCH_DEG) * Math.abs(Math.sin(swayPhase * 2.0)) * act;
		StylePose.fillAtPolarFacing(
				ctx, out, radius, theta, DanceMotionProfile.PARADE_FACING_CW, hopY, sy, spin, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		if (!ParadeFormation.allowMotionParticles(chart, currBeat)) {
			return;
		}
		int beatsPerBar = chart.beatsPerBar();
		double cycle = 2.0 * beatsPerBar;
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, cycle)) {
			return;
		}
		int bar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
		double theta = ParadeFormation.dollTheta(
				binding.homeSlot, chart.cumulativeSlotAtBar(bar), ParadeFormation.twoCycleAdvance(bar, 0.0, 0.5));
		double radius = ParadeFormation.baseRadius(binding.homeSlot);
		DanceParticles.noteIfHashed(level, binding, bar, radius, theta);
	}
}
