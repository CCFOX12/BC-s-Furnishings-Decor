package cc.fox.bcsfurnishings.decor;

import net.minecraft.core.BlockPos;

public final class DisplayStandClientOpen {
	public static VisualChange ON_VISUAL_CHANGE = pos -> {
	};

	private DisplayStandClientOpen() {
	}

	@FunctionalInterface
	public interface VisualChange {
		void run(BlockPos pos);
	}
}
