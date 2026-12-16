package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.fashion.FashionArmorVisibility;
import cc.fox.bcsfurnishings.fashion.FashionTags;
import cc.fox.bcsfurnishings.head.BallTags;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fashion items are not armor. Skip drawing them as armor, and skip the whole
 * layer when the hide-armor attachment is set. See {@link FashionArmorVisibility}.
 */
@Mixin(HumanoidArmorLayer.class)
public class HumanoidArmorLayerMixin {
	@Inject(
			method = "shouldRender(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;)Z",
			at = @At("HEAD"),
			cancellable = true
	)
	private static void bcsfurnishings$skipFashionArmor(
			ItemStack stack, EquipmentSlot slot, CallbackInfoReturnable<Boolean> cir
	) {
		if (stack.is(FashionTags.ITEMS) || stack.is(BallTags.ITEMS)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(
			method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
			at = @At("HEAD"),
			cancellable = true
	)
	private void bcsfurnishings$skipHiddenArmor(
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int light,
			HumanoidRenderState state,
			float yRot,
			float xRot,
			CallbackInfo ci
	) {
		if (Boolean.TRUE.equals(state.getData(FashionArmorVisibility.HIDE))) {
			ci.cancel();
		}
	}
}
