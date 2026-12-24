package cc.fox.bcsfurnishings.client.gacha;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.gacha.ChristmasGachaMachineBlockEntity;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;

public class ChristmasGachaMachineBlockRenderer<R extends BlockEntityRenderState & GeoRenderState>
		extends GeoBlockRenderer<ChristmasGachaMachineBlockEntity, R> {
	public ChristmasGachaMachineBlockRenderer() {
		super(new DefaultedBlockGeoModel<ChristmasGachaMachineBlockEntity>(BcsFurnishings.id("christmas_gacha_machine"))
				.withAltAnimations(BcsFurnishings.id("doll_empty")));
	}
}
