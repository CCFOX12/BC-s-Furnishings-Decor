package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.statue.PlayerStatueBlocks;
import cc.fox.bcsfurnishings.statue.PlayerStatueComponents;
import cc.fox.bcsfurnishings.statue.StatueDyes;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * One statue in a grindstone (other slot empty) strips dyes. Two statues or a
 * statue plus anything else yields nothing, same as washing a banner.
 */
@Mixin(GrindstoneMenu.class)
public class GrindstoneMenuMixin {
	@Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$washStatueDyes(ItemStack first, ItemStack second, CallbackInfoReturnable<ItemStack> cir) {
		boolean firstStatue = PlayerStatueBlocks.isStatue(first);
		boolean secondStatue = PlayerStatueBlocks.isStatue(second);
		if (!firstStatue && !secondStatue) {
			return;
		}
		if (!first.isEmpty() && !second.isEmpty()) {
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		ItemStack statue = first.isEmpty() ? second : first;
		if (statue.getCount() != 1) {
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		StatueDyes dyes = statue.getOrDefault(PlayerStatueComponents.DYES, StatueDyes.NONE);
		if (!dyes.any()) {
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		ItemStack washed = statue.copy();
		washed.set(PlayerStatueComponents.DYES, StatueDyes.NONE);
		cir.setReturnValue(washed);
	}
}
