package cc.fox.bcsfurnishings.mixin;

import dev.emi.trinkets.SurvivalTrinketSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trinkets {@code PlayerScreenHandlerMixin#quickMove} HEAD-cancels vanilla
 * {@link InventoryMenu#quickMoveStack} for every SurvivalTrinketSlot, mutates
 * the live stack with {@code moveItemStackTo}, and returns that same reference
 * without {@link Slot#setByPlayer} / {@link Slot#onTake}. Cosmetic slots then
 * keep a 0-count leftover and {@code TrinketInventory#setChanged} is a no-op.
 *
 * <p>Priority 1100 so this HEAD injector runs before Trinkets (1000) and only
 * takes over cosmetic slots. Other trinket groups stay on Trinkets' handler.
 * Extends {@link AbstractContainerMenu} so {@code moveItemStackTo} / {@code slots}
 * are inherited; do not {@code @Shadow} parent members onto {@link InventoryMenu}.
 */
@Mixin(value = InventoryMenu.class, priority = 1100)
public abstract class InventoryMenuCosmeticQuickMoveMixin extends AbstractContainerMenu {
	protected InventoryMenuCosmeticQuickMoveMixin() {
		super(null, 0);
	}

	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$cosmeticQuickMove(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
		if (index < 0 || index >= this.slots.size()) {
			return;
		}
		Slot slot = this.slots.get(index);
		if (!(slot instanceof SurvivalTrinketSlot trinket)
				|| !"cosmetic".equals(trinket.getType().getName())
				|| !slot.hasItem()) {
			return;
		}
		ItemStack original = slot.getItem();
		ItemStack copy = original.copy();
		if (!this.moveItemStackTo(original, 9, 45, false)) {
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		if (original.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY, copy);
		} else {
			slot.setChanged();
		}
		if (original.getCount() == copy.getCount()) {
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		slot.onTake(player, original);
		cir.setReturnValue(copy);
	}
}
