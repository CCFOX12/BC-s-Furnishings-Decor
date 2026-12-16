package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;

final class GospelHymnStyle implements DanceStyle {
	@Override
	public int slotAdvancePerBar() {
		return 0;
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		double energyAmp = DanceMotionProfile.swayEnergy(ctx.energy);
		double barFrac = ctx.beatsPerBar <= 0 ? 0.0 : ctx.beatInBar / ctx.beatsPerBar;
		double barPos = ctx.barIndex + barFrac;
		double t = ctx.beatInBar - Math.floor(ctx.beatInBar);
		double roll = Math.toRadians(DanceMotionProfile.GOSPEL_SWAY_DEG) * Math.sin(Math.PI * barPos) * energyAmp;
		double sy = 1.0 + DanceMotionProfile.GOSPEL_BREATH * Math.sin(Math.PI * 2.0 * t) * energyAmp;
		double lift = Math.sin(Math.PI * t);
		double hopY = DanceMotionProfile.GOSPEL_LIFT * lift * lift * energyAmp;
		double pitch = 0.0;
		if (ctx.beatInBar < 1.0) {
			double nod = Math.sin(Math.PI * ctx.beatInBar);
			pitch = -Math.toRadians(DanceMotionProfile.GOSPEL_NOD_DEG) * nod * nod * energyAmp;
		}
		StylePose.fillAtTheta(ctx, out, DanceMotionProfile.theta(ctx.startSlot), hopY, sy, 0.0, roll, 0.0, pitch);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		DanceParticles.hymnGlow(level, binding, chart, prevBeat, currBeat);
	}
}
