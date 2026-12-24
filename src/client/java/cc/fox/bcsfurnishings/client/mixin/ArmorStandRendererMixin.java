package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.fashion.ArmorStandFashionLayer;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla {@code extractHumanoidRenderState} only copies stacks with an armor
 * {@code assetId}. Fashion has none, so fill {@link ArmorStandFashionLayer#ARMOR_STAND_FASHION_TEXTURE}
 * from the live equipment each frame (reset first to avoid state reuse).
 */
@Mixin(ArmorStandRenderer.class)
public class ArmorStandRendererMixin {
	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ArmorStand;Lnet/minecraft/client/renderer/entity/state/ArmorStandRenderState;F)V",
			at = @At("TAIL")
	)
	private void bcsfurnishings$extractFashion(
			ArmorStand entity,
			ArmorStandRenderState state,
			float partialTick,
			CallbackInfo ci
	) {
		ArmorStandFashionLayer.extract(entity, state);
	}
}
