package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.trim.StackedTrims;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla {@code applyTrim} overwrites {@code DataComponents.TRIM}. Route through
 * {@link StackedTrims} so a new pattern/material stacks up to three layers.
 */
@Mixin(SmithingTrimRecipe.class)
public class SmithingTrimRecipeMixin {
	@Inject(method = "applyTrim", at = @At("HEAD"), cancellable = true)
	private static void bcsfurnishings$stackTrims(
			HolderLookup.Provider registries,
			ItemStack base,
			ItemStack addition,
			Holder<TrimPattern> pattern,
			CallbackInfoReturnable<ItemStack> cir
	) {
		Optional<Holder<TrimMaterial>> material = TrimMaterials.getFromIngredient(registries, addition);
		if (material.isEmpty()) {
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		cir.setReturnValue(StackedTrims.apply(base, new ArmorTrim(material.get(), pattern)));
	}
}
