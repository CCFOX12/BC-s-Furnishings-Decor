package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.craft.CraftFreeze;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@code updateShape} is vanilla neighbor/fluid/fence work. After it runs,
 * copy connection properties back if this cell was frozen by carpenter/mason.
 * Worlds that never froze skip the chunk lookup on the server.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseCraftFreezeMixin {
	@Inject(method = "updateShape", at = @At("RETURN"), cancellable = true)
	private void bcsfurnishings$keepFrozenConnections(
			LevelReader level,
			ScheduledTickAccess ticks,
			BlockPos pos,
			Direction direction,
			BlockPos neighborPos,
			BlockState neighborState,
			RandomSource random,
			CallbackInfoReturnable<BlockState> cir
	) {
		if (!(level instanceof Level) || !CraftFreeze.isFrozen(level, pos)) {
			return;
		}
		BlockState self = (BlockState) (Object) this;
		cir.setReturnValue(CraftFreeze.copyConnections(self, cir.getReturnValue()));
	}
}
