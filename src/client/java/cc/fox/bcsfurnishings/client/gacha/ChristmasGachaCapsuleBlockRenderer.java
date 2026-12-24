package cc.fox.bcsfurnishings.client.gacha;

import cc.fox.bcsfurnishings.gacha.ChristmasGachaCapsuleBlockEntity;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;

public class ChristmasGachaCapsuleBlockRenderer<R extends BlockEntityRenderState & GeoRenderState>
		extends GeoBlockRenderer<ChristmasGachaCapsuleBlockEntity, R> {
	public ChristmasGachaCapsuleBlockRenderer() {
		super(new ChristmasGachaCapsuleGeoModel<>());
	}

	@Override
	public int getViewDistance() {
		return 48;
	}
}
