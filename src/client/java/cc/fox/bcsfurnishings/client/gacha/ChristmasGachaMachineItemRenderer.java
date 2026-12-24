package cc.fox.bcsfurnishings.client.gacha;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.gacha.ChristmasGachaMachineBlockItem;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class ChristmasGachaMachineItemRenderer extends GeoItemRenderer<ChristmasGachaMachineBlockItem> {
	public ChristmasGachaMachineItemRenderer() {
		super(new DefaultedBlockGeoModel<ChristmasGachaMachineBlockItem>(BcsFurnishings.id("christmas_gacha_machine"))
				.withAltAnimations(BcsFurnishings.id("doll_empty")));
	}
}
