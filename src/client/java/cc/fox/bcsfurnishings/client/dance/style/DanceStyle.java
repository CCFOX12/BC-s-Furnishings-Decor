package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import net.minecraft.client.multiplayer.ClientLevel;

public interface DanceStyle {
	int slotAdvancePerBar();

	default int slotAdvanceAtBar(int barIndex) {
		return slotAdvancePerBar();
	}

	void solve(DanceSolveContext ctx, DancePose out);

	default void onBeatAdvance(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
	}
}
