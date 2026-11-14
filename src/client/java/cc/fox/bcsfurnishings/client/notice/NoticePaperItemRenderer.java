package cc.fox.bcsfurnishings.client.notice;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.notice.NoticePaperItem;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;

public class NoticePaperItemRenderer extends GeoItemRenderer<NoticePaperItem> {
	public NoticePaperItemRenderer() {
		super(new DefaultedBlockGeoModel<NoticePaperItem>(BcsFurnishings.id("notice_paper"))
				.withAltAnimations(BcsFurnishings.id("doll_empty")));
	}

	@Override
	public RenderType getRenderType(GeoRenderState renderState, Identifier texture) {
		return RenderTypes.entityCutoutNoCull(texture);
	}
}
