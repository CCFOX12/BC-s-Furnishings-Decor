package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class ChoirWaveStyle implements DanceStyle {
	@Override
	public int slotAdvancePerBar() {
		return 0;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		double energyAmp = DanceMotionProfile.swayEnergy(ctx.energy);
		double barFrac = ctx.beatsPerBar <= 0 ? 0.0 : ctx.beatInBar / ctx.beatsPerBar;
		double barPos = ctx.barIndex + barFrac;
		double wavePos = barPos / 2.0 - ctx.startSlot / 8.0;
		double u = wavePos - Math.floor(wavePos);
		double crest = 0.0;
		if (u < DanceMotionProfile.WAVE_CREST) {
			double s = Math.sin(Math.PI * u / DanceMotionProfile.WAVE_CREST);
			crest = s * s;
		}
		double hopY = DanceMotionProfile.WAVE_LIFT * crest * energyAmp;
		double sy = 1.0 + DanceMotionProfile.WAVE_BREATH * crest * energyAmp;
		double pitch = Math.toRadians(DanceMotionProfile.WAVE_PITCH_DEG) * crest * energyAmp;
		double roll = Math.toRadians(DanceMotionProfile.CHOIR_SWAY_DEG) * 0.5 * Math.sin(Math.PI * barPos) * energyAmp;
		StylePose.fillAtTheta(ctx, out, DanceMotionProfile.theta(ctx.startSlot), hopY, sy, 0.0, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		int approxBar = Math.max(0, (int) Math.floor(currBeat / beatsPerBar));
		int startSlot = DanceParticles.startSlot(binding, chart, approxBar);
		double cycle = 2.0 * beatsPerBar;
		double offset = (startSlot / 8.0 + 0.225) * cycle;
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, offset, cycle)) {
			return;
		}
		int eventBar = DanceParticles.eventBar(currBeat, offset, beatsPerBar);
		int slot = DanceParticles.startSlot(binding, chart, eventBar);
		DanceParticles.endRod(level, binding, DanceMotionProfile.ORBIT_RADIUS, DanceMotionProfile.theta(slot),
				DanceMotionProfile.WAVE_GLOW_Y, DanceMotionProfile.WAVE_GLOW_VY);
	}
}
