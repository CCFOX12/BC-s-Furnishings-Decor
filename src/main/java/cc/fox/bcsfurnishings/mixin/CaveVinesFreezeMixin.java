package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.plant.PlantFreeze;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CaveVines.class)
public interface CaveVinesFreezeMixin {
	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private static void bcsfurnishings$noPickFrozenGlowBerries(
			Entity entity,
			BlockState state,
			Level level,
			BlockPos pos,
			CallbackInfoReturnable<InteractionResult> cir
	) {
		if (PlantFreeze.isFrozen(level, pos)) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
