package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.trim.StackedTrims;
import cc.fox.bcsfurnishings.trim.TrimGlowRecipe;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Glow-ink smithing consumes one sac per unlit trim layer. Vanilla
 * {@code shrinkStackInSlot} always takes 1 from the addition slot.
 */
@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin extends ItemCombinerMenu {
	@Shadow
	@Final
	private Level level;

	protected SmithingMenuMixin(
			MenuType<?> menuType,
			int containerId,
			Inventory inventory,
			ContainerLevelAccess access,
			ItemCombinerMenuSlotDefinition slotDefinition
	) {
		super(menuType, containerId, inventory, access, slotDefinition);
	}

	@Inject(method = "onTake", at = @At("HEAD"))
	private void bcsfurnishings$captureGlowInkCost(
			Player player,
			ItemStack taken,
			CallbackInfo ci,
			@Share("glowInkCost") LocalIntRef glowInkCost
	) {
		if (!this.level.isClientSide()) {
			RecipeHolder<?> used = this.resultSlots.getRecipeUsed();
			if (used != null && used.value() instanceof TrimGlowRecipe) {
				glowInkCost.set(StackedTrims.glowInkCost(this.inputSlots.getItem(SmithingMenu.BASE_SLOT)));
			}
			return;
		}
		ItemStack template = this.inputSlots.getItem(SmithingMenu.TEMPLATE_SLOT);
		ItemStack addition = this.inputSlots.getItem(SmithingMenu.ADDITIONAL_SLOT);
		if (!template.isEmpty() || !addition.is(Items.GLOW_INK_SAC)) {
			return;
		}
		ItemStack base = this.inputSlots.getItem(SmithingMenu.BASE_SLOT);
		int cost = StackedTrims.glowInkCost(base);
		if (cost > 0
				&& addition.getCount() >= cost
				&& (taken.isEmpty() || StackedTrims.glowMask(taken) != StackedTrims.glowMask(base))) {
			glowInkCost.set(cost);
		}
	}

	@WrapOperation(
			method = "onTake",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/inventory/SmithingMenu;shrinkStackInSlot(I)V",
					ordinal = 2
			)
	)
	private void bcsfurnishings$shrinkGlowInk(
			SmithingMenu instance,
			int slot,
			Operation<Void> original,
			@Share("glowInkCost") LocalIntRef glowInkCost
	) {
		int cost = glowInkCost.get();
		if (cost <= 1) {
			original.call(instance, slot);
			return;
		}
		ItemStack addition = this.inputSlots.getItem(slot);
		if (!addition.isEmpty()) {
			addition.shrink(cost);
			this.inputSlots.setItem(slot, addition);
		}
	}
}
