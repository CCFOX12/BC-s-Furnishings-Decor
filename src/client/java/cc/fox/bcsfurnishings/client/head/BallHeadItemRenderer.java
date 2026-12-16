package cc.fox.bcsfurnishings.client.head;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.head.BallHeadItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

public class BallHeadItemRenderer extends GeoItemRenderer<BallHeadItem> {
	public BallHeadItemRenderer(BallHeadItem item) {
		super(new DefaultedBlockGeoModel<BallHeadItem>(BuiltInRegistries.ITEM.getKey(item))
				.withAltAnimations(BcsFurnishings.id("doll_empty")));
	}

	@Override
	public void adjustRenderPose(RenderPassInfo<GeoRenderState> renderPassInfo) {
		ItemDisplayContext perspective = renderPassInfo.renderState()
				.getOrDefaultGeckolibData(DataTickets.ITEM_RENDER_PERSPECTIVE, ItemDisplayContext.NONE);
		if (perspective == ItemDisplayContext.GUI) {
			renderPassInfo.poseStack().translate(0.5F, 0.25F, 0.5F);
			return;
		}
		super.adjustRenderPose(renderPassInfo);
	}
}
