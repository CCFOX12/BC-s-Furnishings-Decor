package cc.fox.bcsfurnishings.decor;

import net.minecraft.core.BlockPos;

public final class DisplayStandClientOpen {
	public static Open CONFIG = pos -> {
	};

	private DisplayStandClientOpen() {
	}

	@FunctionalInterface
	public interface Open {
		void open(BlockPos pos);
	}
}
