package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.plant.PlantFreeze;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShearsItem.class)
public abstract class ShearsItemFreezeMixin {
	@Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$noClipFrozenHead(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (PlantFreeze.isFrozen(context.getLevel(), context.getClickedPos())) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
