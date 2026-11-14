package cc.fox.bcsfurnishings.client.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CustomFeatureRenderer.class)
public class CustomFeatureRendererMixin {
	@Redirect(
			method = "render",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;getBuffer(Lnet/minecraft/client/renderer/rendertype/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
			)
	)
	private VertexConsumer bcsfurnishings$routeOutline(
			MultiBufferSource.BufferSource instance,
			RenderType type
	) {
		if (type.isOutline()) {
			OutlineBufferSource outline = Minecraft.getInstance().renderBuffers().outlineBufferSource();
			outline.setColor(0xFFFFFFFF);
			return outline.getBuffer(type);
		}
		return instance.getBuffer(type);
	}
}
