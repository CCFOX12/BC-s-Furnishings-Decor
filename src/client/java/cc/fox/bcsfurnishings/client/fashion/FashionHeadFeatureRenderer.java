package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.client.doll.DollClientData;
import cc.fox.bcsfurnishings.fashion.FashionModelItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.jspecify.annotations.Nullable;

public class FashionHeadFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final RenderStateDataKey<FashionModelItem> HEAD_FASHION_MODEL =
			RenderStateDataKey.create(() -> "bcs_furnishings:head_fashion_model");

	public FashionHeadFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int packedLight,
			AvatarRenderState state,
			float yRot,
			float xRot
	) {
		if (Boolean.TRUE.equals(state.getData(DollClientData.HIDE_HEAD_DOLL))) {
			return;
		}
		@Nullable FashionModelItem item = state.getData(HEAD_FASHION_MODEL);
		if (item == null) {
			return;
		}
		PlayerModel model = this.getParentModel();
		poseStack.pushPose();
		model.root().translateAndRotate(poseStack);
		model.translateToHead(poseStack);
		FashionHeadGeoRenderer.render(
				item,
				poseStack,
				collector,
				packedLight,
				LivingEntityRenderer.getOverlayCoords(state, 0.0F)
		);
		poseStack.popPose();
	}
}
