package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class ParadeFanfareStyle implements DanceStyle {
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
		double act = ctx.restActivity;
		ParadeFormation.BeatClock clock = ParadeFormation.BeatClock.of(ctx);
		boolean strong = (clock.beatIdx() & 1) == 0;
		double theta = ParadeFormation.dollTheta(ctx.homeSlot, ctx.cumulativeSlot, 0.0);
		double radius = ParadeFormation.baseRadius(ctx.homeSlot);
		double swayPhase = (ctx.barIndex * (double) clock.beats() + clock.clampedBeat()) * Math.PI;
		double hopY = DanceMotionProfile.hopY(
				clock.t(), DanceMotionProfile.PARADE_FANFARE_HOP * hopScale * jitterMul * energyAmp * act);
		double sy = ParadeFormation.restBreathSy(ctx, DanceMotionProfile.hopSy(clock.t(), strong, squash, damping));
		double env = DanceParticles.hopEnvelope(clock.t());
		double roll = Math.toRadians(DanceMotionProfile.PARADE_FANFARE_ROLL_DEG) * Math.sin(swayPhase) * jitterMul * energyAmp * act;
		double spin = Math.toRadians(7.0) * Math.sin(swayPhase) * energyAmp * act;
		double pitch = -Math.toRadians(DanceMotionProfile.PARADE_FANFARE_PITCH_DEG) * env * energyAmp * act;
		StylePose.fillAtPolarFacing(
				ctx, out, radius, theta, DanceMotionProfile.PARADE_FACING_CW, hopY, sy, spin, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		if (!ParadeFormation.allowMotionParticles(chart, currBeat)) {
			return;
		}
		int beatsPerBar = chart.beatsPerBar();
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, beatsPerBar)) {
			return;
		}
		if (ParadeFormation.row(binding.homeSlot) != 0) {
			return;
		}
		int eventBar = DanceParticles.eventBar(currBeat, 0.0, beatsPerBar);
		double theta = ParadeFormation.dollTheta(binding.homeSlot, chart.cumulativeSlotAtBar(eventBar), 0.0);
		double radius = ParadeFormation.baseRadius(binding.homeSlot);
		DanceParticles.firework(level, binding, radius, theta,
				DanceMotionProfile.PARADE_FANFARE_FIREWORK_Y, DanceMotionProfile.PARADE_FANFARE_FIREWORK_VY);
		DanceParticles.spark(level, binding, radius, theta, DanceMotionProfile.PARADE_FANFARE_SPARK_Y);
	}
}
