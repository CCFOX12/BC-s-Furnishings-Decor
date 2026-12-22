package cc.fox.bcsfurnishings.mixin;

import dev.emi.trinkets.SurvivalTrinketSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Cosmetic appearance slots must not accept binding-cursed items, but already
 * stuck ones have to come out. Oversized stacks (count > 1) are also allowed
 * to leave. Real armor slots keep vanilla curse rules.
 */
@Mixin(SurvivalTrinketSlot.class)
public class TrinketSlotCosmeticMixin {
	@Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$rejectBindingCurse(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (!this.cosmeticSlot()) {
			return;
		}
		if (EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$allowBindingCursePickup(Player player, CallbackInfoReturnable<Boolean> cir) {
		if (!this.cosmeticSlot()) {
			return;
		}
		ItemStack stack = ((SurvivalTrinketSlot) (Object) this).getItem();
		if (EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE) || stack.getCount() > 1) {
			cir.setReturnValue(true);
		}
	}

	private boolean cosmeticSlot() {
		return "cosmetic".equals(((SurvivalTrinketSlot) (Object) this).getType().getName());
	}
}
