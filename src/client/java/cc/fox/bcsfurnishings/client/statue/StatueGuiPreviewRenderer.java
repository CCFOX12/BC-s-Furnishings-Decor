package cc.fox.bcsfurnishings.client.statue;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;

public class StatueGuiPreviewRenderer extends PictureInPictureRenderer<StatueGuiPreviewState> {
	public StatueGuiPreviewRenderer(MultiBufferSource.BufferSource bufferSource) {
		super(bufferSource);
	}

	@Override
	public Class<StatueGuiPreviewState> getRenderStateClass() {
		return StatueGuiPreviewState.class;
	}

	@Override
	protected float getTranslateY(int heightPx, int guiScale) {
		return heightPx / 2.0F;
	}

	@Override
	protected String getTextureLabel() {
		return "player_statue_preview";
	}

	@Override
	protected void renderToTexture(StatueGuiPreviewState state, PoseStack poseStack) {
		Minecraft.getInstance().gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
		poseStack.translate(0.0F, 0.94F, 0.0F);
		poseStack.mulPose(Axis.ZP.rotation((float) Math.PI));
		poseStack.mulPose(Axis.XP.rotationDegrees(state.pitchDeg()));
		poseStack.mulPose(Axis.YP.rotationDegrees(state.yawDeg()));
		FeatureRenderDispatcher featureDispatcher = Minecraft.getInstance().gameRenderer.getFeatureRenderDispatcher();
		state.renderer().submitStatueFigure(state.statueState(), poseStack, featureDispatcher.getSubmitNodeStorage());
		featureDispatcher.renderAllFeatures();
	}
}
