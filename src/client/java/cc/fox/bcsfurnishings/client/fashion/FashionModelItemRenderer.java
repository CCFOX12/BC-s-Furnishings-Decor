package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.fashion.FashionModelItem;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

public class FashionModelItemRenderer extends GeoItemRenderer<FashionModelItem> {
	private static final float GEO_MIN_Y = 23.75F / 16.0F;
	private static final float GEO_CENTER_Z = 3.41F / 16.0F;

	public FashionModelItemRenderer(FashionModelItem item) {
		super(new FashionModelGeoModel<>(item));
	}

	@Override
	public RenderType getRenderType(GeoRenderState renderState, Identifier texture) {
		return RenderTypes.entityCutoutNoCull(texture);
	}

	/**
	 * GeoItemRenderer default is {@code translate(0.5, 0.51, 0.5)}, not (0.5, 0.5, 0.5).
	 * That 0.51 is the same rest pose dolls/capsules use for a Y=0 footed geo.
	 *
	 * <p>This hat is authored in player space: X∈[-4.25, 4.25] (cx=0),
	 * Y∈[23.75, 39.5445] (min 23.75), Z∈[-4.25, 11.0755] (cz≈3.41).
	 * After super, subtract minY and Z-center so the brim sits on the GeckoLib
	 * item rest plane and XZ is centered on the 1³ item cube.
	 */
	@Override
	public void adjustRenderPose(RenderPassInfo<GeoRenderState> renderPassInfo) {
		super.adjustRenderPose(renderPassInfo);
		renderPassInfo.poseStack().translate(0.0F, -GEO_MIN_Y, -GEO_CENTER_Z);
	}
}
