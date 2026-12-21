package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.doll.DollTags;
import cc.fox.bcsfurnishings.fashion.FashionTags;
import cc.fox.bcsfurnishings.head.BallTags;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dolls, ball heads and fashion have {@code EQUIPPABLE} so vanilla would let
 * them into the real armor slot. They belong in Cosmetic Armor appearance slots.
 */
@Mixin(targets = "net.minecraft.world.inventory.ArmorSlot")
public class ArmorSlotMixin {
	@Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$rejectDolls(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (stack.is(DollTags.ITEMS) || stack.is(FashionTags.ITEMS) || stack.is(BallTags.ITEMS)) {
			cir.setReturnValue(false);
		}
	}
}
