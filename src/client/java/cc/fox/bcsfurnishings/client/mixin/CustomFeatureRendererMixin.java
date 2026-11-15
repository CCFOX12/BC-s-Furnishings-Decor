package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.ShaderPacks;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Unread notice papers submit outline custom geometry. Without a shader pack,
 * that buffer must go through {@code OutlineBufferSource} so
 * {@code endOutlineBatch} actually flushes it this frame.
 */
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
		if (type.isOutline() && !ShaderPacks.inUse()) {
			OutlineBufferSource outline = Minecraft.getInstance().renderBuffers().outlineBufferSource();
			outline.setColor(0xFFFFFFFF);
			return outline.getBuffer(type);
		}
		return instance.getBuffer(type);
	}
}
