package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.plant.PlantComponents;
import cc.fox.bcsfurnishings.plant.SilkBladeInteractions;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
public class ItemStackPlantMixin {
	@WrapOperation(
			method = "useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/item/Item;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"
			)
	)
	private InteractionResult bcsfurnishings$placeDecorativePlant(
			Item item,
			UseOnContext context,
			Operation<InteractionResult> original
	) {
		ItemStack self = (ItemStack) (Object) this;
		if (self.has(PlantComponents.DECORATIVE_PLANT)) {
			return SilkBladeInteractions.placeDecorative(context);
		}
		return original.call(item, context);
	}
}
