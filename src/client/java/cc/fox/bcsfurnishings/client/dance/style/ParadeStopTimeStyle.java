package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import net.minecraft.client.multiplayer.ClientLevel;

final class ParadeStopTimeStyle implements DanceStyle {
	private static final ParadeSwayWalkStyle INNER = new ParadeSwayWalkStyle();

	@Override
	public int slotAdvancePerBar() {
		return INNER.slotAdvancePerBar();
	}

	@Override
	public int slotAdvanceAtBar(int barIndex) {
		return INNER.slotAdvanceAtBar(barIndex);
	}

	@Override
	public void solve(DanceSolveContext ctx, DancePose out) {
		INNER.solve(ctx, out);
	}

	@Override
	public void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		INNER.onBeatAdvance(level, binding, chart, prevBeat, currBeat);
	}
}
