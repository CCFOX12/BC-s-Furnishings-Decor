package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.plant.PlantComponents;
import cc.fox.bcsfurnishings.plant.SilkBladeInteractions;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlaceOnWaterBlockItem.class)
public abstract class PlaceOnWaterBlockItemPlantMixin {
	@WrapOperation(
			method = "use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/item/BlockItem;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"
			)
	)
	private InteractionResult bcsfurnishings$placeDecorativeOnWater(
			PlaceOnWaterBlockItem instance,
			UseOnContext context,
			Operation<InteractionResult> original
	) {
		if (context.getItemInHand().has(PlantComponents.DECORATIVE_PLANT)) {
			return SilkBladeInteractions.placeDecorative(context);
		}
		return original.call(instance, context);
	}
}
