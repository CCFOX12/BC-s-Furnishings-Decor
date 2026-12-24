package cc.fox.bcsfurnishings.client.gacha;

import cc.fox.bcsfurnishings.gacha.ChoiceGiftItem;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

public class ChoiceGiftItemRenderer extends GeoItemRenderer<ChoiceGiftItem> {
	public ChoiceGiftItemRenderer() {
		super(new ChoiceGiftGeoModel<>());
	}

	@Override
	public RenderType getRenderType(GeoRenderState renderState, Identifier texture) {
		return RenderTypes.entityCutoutNoCull(texture);
	}

	@Override
	public void submitRenderTasks(RenderPassInfo<GeoRenderState> renderPassInfo, OrderedSubmitNodeCollector renderTasks,
			@Nullable RenderType renderType) {
		super.submitRenderTasks(renderPassInfo, renderTasks, renderType);
		ItemDisplayContext context = renderPassInfo.renderState()
				.getOrDefaultGeckolibData(DataTickets.ITEM_RENDER_PERSPECTIVE, ItemDisplayContext.NONE);
		ChoiceGiftVoidGeometry.submit(
				renderPassInfo.poseStack(), renderTasks, context == ItemDisplayContext.GUI);
	}
}
