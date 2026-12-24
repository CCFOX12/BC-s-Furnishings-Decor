package cc.fox.bcsfurnishings.decor;

import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

public record DisplayStandRenderData(@Nullable Block glassBlock, boolean isolated) {
	public static final DisplayStandRenderData EMPTY = new DisplayStandRenderData(null, false);

	public boolean hasGlass() {
		return this.glassBlock != null;
	}

	public boolean isConnectedGlass() {
		return this.glassBlock != null && !this.isolated;
	}
}
