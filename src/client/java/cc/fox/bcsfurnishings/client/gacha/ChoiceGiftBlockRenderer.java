package cc.fox.bcsfurnishings.client.gacha;

import cc.fox.bcsfurnishings.gacha.ChoiceGiftBlockEntity;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

public class ChoiceGiftBlockRenderer<R extends BlockEntityRenderState & GeoRenderState>
		extends GeoBlockRenderer<ChoiceGiftBlockEntity, R> {
	public ChoiceGiftBlockRenderer() {
		super(new ChoiceGiftGeoModel<>());
	}

	@Override
	public int getViewDistance() {
		return 48;
	}

	@Override
	public RenderType getRenderType(R renderState, Identifier texture) {
		return RenderTypes.entityCutoutNoCull(texture);
	}

	@Override
	public void submitRenderTasks(RenderPassInfo<R> renderPassInfo, OrderedSubmitNodeCollector renderTasks,
			@Nullable RenderType renderType) {
		super.submitRenderTasks(renderPassInfo, renderTasks, renderType);
		ChoiceGiftVoidGeometry.submit(renderPassInfo.poseStack(), renderTasks, false);
	}
}
