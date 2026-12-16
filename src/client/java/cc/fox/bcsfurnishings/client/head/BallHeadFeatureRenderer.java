package cc.fox.bcsfurnishings.client.head;

import cc.fox.bcsfurnishings.client.doll.DollClientData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class BallHeadFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public BallHeadFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector renderTasks, int packedLight, AvatarRenderState state, float yRot, float xRot) {
		if (Boolean.TRUE.equals(state.getData(DollClientData.HIDE_HEAD_DOLL))) {
			return;
		}
		ItemStackRenderState ballState = state.getData(BallClientData.HEAD_BALL_STATE);
		if (ballState == null || ballState.isEmpty()) {
			return;
		}

		PlayerModel model = this.getParentModel();
		poseStack.pushPose();
		model.root().translateAndRotate(poseStack);
		model.translateToHead(poseStack);
		if (Boolean.TRUE.equals(state.getData(BallClientData.SIT_ON_CROWN))) {
			poseStack.translate(0.0F, DollClientData.HEAD_SIT_Y, 0.0F);
			poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
			poseStack.scale(DollClientData.HEAD_SCALE, -DollClientData.HEAD_SCALE, -DollClientData.HEAD_SCALE);
		} else {
			poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
			poseStack.scale(BallClientData.HAT_SCALE, -BallClientData.HAT_SCALE, -BallClientData.HAT_SCALE);
		}
		ballState.submit(poseStack, renderTasks, packedLight, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}
}
