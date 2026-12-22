package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class ParadeBanjoSoloStyle implements DanceStyle {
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
		double act = ctx.restActivity;
		double u = ctx.barMoveProgress;
		ParadeFormation.BeatClock clock = ParadeFormation.BeatClock.of(ctx);
		int row = ParadeFormation.row(ctx.homeSlot);
		int lane = ParadeFormation.lane(ctx.homeSlot);
		int activeRow = Math.floorMod(ctx.barIndex / 2, 4);
		boolean soloist = row == activeRow;
		double theta = ParadeFormation.dollTheta(ctx.homeSlot, ctx.cumulativeSlot, u);
		double baseR = ParadeFormation.baseRadius(ctx.homeSlot);
		double radius;
		double hopY;
		double sy;
		double roll;
		double spin;
		double pitch;
		if (soloist) {
			double soloProgress = ((ctx.barIndex & 1) + u) * 0.5;
			double outEnv = Math.sin(Math.PI * soloProgress);
			radius = baseR + (lane == 1
					? DanceMotionProfile.PARADE_BANJO_OUTER_OUT
					: -DanceMotionProfile.PARADE_BANJO_INNER_IN) * outEnv;
			double sub = (clock.t() * 2.0) - Math.floor(clock.t() * 2.0);
			int subIdx = (int) Math.floor(clock.clampedBeat() * 2.0);
			double h = ((subIdx & 1) == 0
					? DanceMotionProfile.PARADE_BANJO_STRONG_HOP
					: DanceMotionProfile.PARADE_BANJO_WEAK_HOP) * hopScale * jitterMul * act;
			hopY = DanceMotionProfile.hopY(sub, h);
			sy = ParadeFormation.restBreathSy(ctx, DanceMotionProfile.hopSy(sub, (subIdx & 1) == 0, squash, damping));
			double subEnv = DanceParticles.hopEnvelope(sub);
			double strummingSign = (subIdx & 1) == 0 ? 1.0 : -1.0;
			roll = strummingSign * Math.toRadians(DanceMotionProfile.PARADE_BANJO_ROLL_DEG) * subEnv * act;
			spin = ((lane == 1 ? -1.0 : 1.0) * Math.toRadians(DanceMotionProfile.PARADE_BANJO_TURN_DEG) * outEnv
					+ strummingSign * Math.toRadians(DanceMotionProfile.PARADE_BANJO_STRUM_SPIN_DEG) * Math.sin(Math.PI * sub)) * act;
			pitch = -Math.toRadians(DanceMotionProfile.PARADE_BANJO_PITCH_DEG) * subEnv * act;
		} else {
			radius = baseR;
			double swayPhase = (ctx.barIndex * (double) clock.beats() + clock.clampedBeat()) * Math.PI;
			hopY = DanceMotionProfile.PARADE_BANJO_COMPANION_HOP * Math.abs(Math.sin(swayPhase)) * act;
			sy = ParadeFormation.restBreathSy(ctx,
					1.0 + DanceMotionProfile.PARADE_BANJO_COMPANION_SY * Math.cos(swayPhase * 2.0) * act);
			roll = Math.toRadians(DanceMotionProfile.PARADE_BANJO_COMPANION_ROLL_DEG) * Math.sin(swayPhase) * act;
			spin = Math.toRadians(DanceMotionProfile.PARADE_BANJO_COMPANION_SPIN_DEG) * Math.sin(swayPhase) * act;
			pitch = -Math.toRadians(DanceMotionProfile.PARADE_BANJO_COMPANION_PITCH_DEG) * Math.abs(Math.sin(swayPhase)) * act;
		}
		StylePose.fillAtPolarFacing(
				ctx, out, radius, theta, DanceMotionProfile.PARADE_FACING_CW, hopY, sy, spin, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		if (!ParadeFormation.allowMotionParticles(chart, currBeat)) {
			return;
		}
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, 1.0)) {
			return;
		}
		int beatsPerBar = chart.beatsPerBar();
		int eventBar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
		int activeRow = Math.floorMod(eventBar / 2, 4);
		if (ParadeFormation.row(binding.homeSlot) != activeRow) {
			return;
		}
		int lane = ParadeFormation.lane(binding.homeSlot);
		double barFrac = DanceMotionProfile.clamp01(
				(currBeat - (double) eventBar * beatsPerBar) / (double) Math.max(1, beatsPerBar));
		double soloProgress = ((eventBar & 1) + barFrac) * 0.5;
		double outEnv = Math.sin(Math.PI * soloProgress);
		double baseR = ParadeFormation.baseRadius(binding.homeSlot);
		double radius = baseR + (lane == 1
				? DanceMotionProfile.PARADE_BANJO_OUTER_OUT
				: -DanceMotionProfile.PARADE_BANJO_INNER_IN) * outEnv;
		double theta = ParadeFormation.dollTheta(binding.homeSlot, chart.cumulativeSlotAtBar(eventBar), barFrac);
		DanceParticles.note(level, binding, eventBar, radius, theta);
	}
}
