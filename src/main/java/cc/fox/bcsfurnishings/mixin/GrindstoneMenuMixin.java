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

@Mixin(GrindstoneMenu.class)
public class GrindstoneMenuMixin {
	@Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$washStatueDyes(ItemStack first, ItemStack second, CallbackInfoReturnable<ItemStack> cir) {
		boolean firstStatue = first.is(PlayerStatueBlocks.ITEM);
		boolean secondStatue = second.is(PlayerStatueBlocks.ITEM);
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
