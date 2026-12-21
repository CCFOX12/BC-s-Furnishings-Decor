package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class JingleWaveStyle implements DanceStyle {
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
		double energyAmp = DanceMotionProfile.JINGLE_WAVE_ENERGY_BASE
				+ DanceMotionProfile.JINGLE_WAVE_ENERGY_SPAN * DanceMotionProfile.clamp01(ctx.energy);
		double barFrac = ctx.beatsPerBar <= 0 ? 0.0 : ctx.beatInBar / ctx.beatsPerBar;
		double wavePos = (ctx.barIndex + barFrac) - ctx.startSlot / 8.0;
		double u = wavePos - Math.floor(wavePos);
		double hopY;
		double sy;
		double roll;
		double pitch;
		if (u < DanceMotionProfile.JINGLE_WAVE_CREST) {
			double t = u / DanceMotionProfile.JINGLE_WAVE_CREST;
			double h = DanceMotionProfile.JINGLE_WAVE_HOP * hopScale * jitterMul * energyAmp;
			hopY = DanceMotionProfile.hopY(t, h);
			sy = DanceMotionProfile.hopSy(t, true, squash, damping);
			double env = Math.sin(Math.PI * t);
			roll = Math.toRadians(DanceMotionProfile.JINGLE_WAVE_ROLL_DEG) * Math.sin(2.0 * Math.PI * t) * jitterMul * energyAmp;
			pitch = Math.toRadians(DanceMotionProfile.JINGLE_WAVE_PITCH_DEG) * env * env * energyAmp;
		} else {
			hopY = 0.0;
			sy = 1.0;
			pitch = 0.0;
			roll = Math.toRadians(DanceMotionProfile.JINGLE_WAVE_IDLE_ROLL_DEG) * Math.sin(2.0 * Math.PI * barFrac) * energyAmp;
		}
		StylePose.fillAtTheta(ctx, out, DanceMotionProfile.theta(ctx.startSlot), hopY, sy, 0.0, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		int currBar = Math.max(0, (int) Math.floor(currBeat / beatsPerBar));
		int slot = DanceParticles.startSlot(binding, chart, currBar);
		double offset = (slot / 8.0 + DanceMotionProfile.JINGLE_WAVE_CREST * DanceMotionProfile.JINGLE_WAVE_GLOW_PHASE)
				* beatsPerBar;
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, offset, beatsPerBar)) {
			return;
		}
		DanceParticles.endRod(level, binding, DanceMotionProfile.ORBIT_RADIUS, DanceMotionProfile.theta(slot),
				DanceMotionProfile.JINGLE_WAVE_GLOW_Y, DanceMotionProfile.JINGLE_WAVE_GLOW_VY);
		if ((currBar & 1) == 0 && DanceParticles.picked(binding, currBar, 1, 2)) {
			DanceParticles.note(level, binding, currBar, DanceMotionProfile.theta(slot));
		}
	}
}
