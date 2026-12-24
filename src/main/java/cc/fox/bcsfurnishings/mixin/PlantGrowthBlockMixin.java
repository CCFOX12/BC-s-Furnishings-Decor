package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.plant.PlantFreeze;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BoneMealItem.class)
public abstract class PlantGrowthBlockMixin {
	@Inject(method = "growCrop", at = @At("HEAD"), cancellable = true)
	private static void bcsfurnishings$noBonemealFrozen(
			ItemStack stack,
			Level level,
			BlockPos pos,
			CallbackInfoReturnable<Boolean> cir
	) {
		if (PlantFreeze.isFrozen(level, pos)) {
			cir.setReturnValue(false);
		}
	}
}
