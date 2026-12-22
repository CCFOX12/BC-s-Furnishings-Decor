package cc.fox.bcsfurnishings.mixin;

import dev.emi.trinkets.SurvivalTrinketSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Cosmetic appearance slots are 1-wide. SurvivalTrinketSlot does not override
 * {@link Slot#getMaxStackSize()}, so the inject lives on {@link Slot}. Creative
 * wrappers delegate to the inner SurvivalTrinketSlot and pick this up too.
 *
 * <p>{@link Slot#allowModification} also requires {@code mayPlace(getItem())}.
 * Cosmetic validators / {@code FashionItem#canEquip} can fail for the item
 * already in the slot, which would block {@link Slot#tryRemove} on some paths.
 * Pickup is gated by {@code mayPickup} (curse still handled there).
 *
 * <p>Do not call {@code TrinketInventory#markUpdate} on item changes.
 * {@code LivingEntityMixin#tick} already emits {@code contentUpdates}.
 */
@Mixin(Slot.class)
public class SlotCosmeticStackMixin {
	@Inject(method = "getMaxStackSize()I", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$cosmeticMaxStack(CallbackInfoReturnable<Integer> cir) {
		if ((Object) this instanceof SurvivalTrinketSlot trinketSlot
				&& "cosmetic".equals(trinketSlot.getType().getName())) {
			cir.setReturnValue(1);
		}
	}

	@Inject(method = "getMaxStackSize(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$cosmeticMaxStackForItem(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
		if ((Object) this instanceof SurvivalTrinketSlot trinketSlot
				&& "cosmetic".equals(trinketSlot.getType().getName())) {
			cir.setReturnValue(1);
		}
	}

	@Inject(method = "allowModification", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$cosmeticAllowModification(Player player, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof SurvivalTrinketSlot trinketSlot
				&& "cosmetic".equals(trinketSlot.getType().getName())) {
			cir.setReturnValue(((Slot) (Object) this).mayPickup(player));
		}
	}
}
