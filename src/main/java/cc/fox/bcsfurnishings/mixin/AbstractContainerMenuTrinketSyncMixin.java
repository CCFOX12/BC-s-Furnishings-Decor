package cc.fox.bcsfurnishings.mixin;

import dev.emi.trinkets.SurvivalTrinketSlot;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trinkets {@code trinkets$updateTrinketSlots} removes and re-adds
 * {@link SurvivalTrinketSlot}s. Vanilla {@link AbstractContainerMenu#addSlot}
 * always seeds {@code lastSlots} with {@link ItemStack#EMPTY}, so the next
 * {@code broadcastChanges} treats a real item as a change from empty and
 * {@link net.minecraft.client.gui.screens.inventory.CreativeInventoryListener}
 * clones it via {@code handleCreativeModeItemAdd}.
 *
 * <p>Keep {@code lastSlots} aligned with the live trinket stack after rebuild
 * and after a single-slot {@code setItem} packet.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuTrinketSyncMixin {
	@Shadow
	@Final
	private NonNullList<ItemStack> lastSlots;

	@Shadow
	@Final
	public NonNullList<Slot> slots;

	@Inject(method = "addSlot(Lnet/minecraft/world/inventory/Slot;)Lnet/minecraft/world/inventory/Slot;", at = @At("TAIL"))
	private void bcsfurnishings$trackTrinketLastSlot(Slot slot, CallbackInfoReturnable<Slot> cir) {
		if (slot instanceof SurvivalTrinketSlot) {
			this.lastSlots.set(slot.index, slot.getItem().copy());
		}
	}

	@Inject(method = "setItem(IILnet/minecraft/world/item/ItemStack;)V", at = @At("TAIL"))
	private void bcsfurnishings$trackTrinketSetItem(int slotIndex, int stateId, ItemStack stack, CallbackInfo ci) {
		if (slotIndex >= 0
				&& slotIndex < this.slots.size()
				&& this.slots.get(slotIndex) instanceof SurvivalTrinketSlot) {
			this.lastSlots.set(slotIndex, stack.copy());
		}
	}
}
