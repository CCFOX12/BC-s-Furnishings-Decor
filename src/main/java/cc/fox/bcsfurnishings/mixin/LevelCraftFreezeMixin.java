package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.craft.CraftFreeze;
import cc.fox.bcsfurnishings.plant.PlantFreeze;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Carpenter/mason freeze is stored per chunk. If the block type at a frozen
 * position changes (break, replace, piston, explosion), drop that freeze.
 * Wrapped so a failed {@code setBlock} does not clear it, and unused worlds
 * skip the extra {@code getBlockState}.
 */
@Mixin(Level.class)
public abstract class LevelCraftFreezeMixin {
	@WrapMethod(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z")
	private boolean bcsfurnishings$unfreezeAfterReplace(
			BlockPos pos,
			BlockState state,
			int flags,
			int recursionLeft,
			Operation<Boolean> original
	) {
		Level self = (Level) (Object) this;
		boolean craft = CraftFreeze.isChunkPossiblyFrozen(self, pos);
		boolean plant = PlantFreeze.isChunkPossiblyFrozen(self, pos);
		if (!craft && !plant) {
			return original.call(pos, state, flags, recursionLeft);
		}
		Block old = self.getBlockState(pos).getBlock();
		boolean ok = original.call(pos, state, flags, recursionLeft);
		if (ok && old != state.getBlock()) {
			if (craft) {
				CraftFreeze.unfreeze(self, pos);
			}
			if (plant) {
				PlantFreeze.unfreeze(self, pos);
			}
		}
		return ok;
	}
}
