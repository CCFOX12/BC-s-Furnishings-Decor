package cc.fox.bcsfurnishings.client.gacha;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.gacha.GachaMachineBlockItem;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class GachaMachineItemRenderer extends GeoItemRenderer<GachaMachineBlockItem> {
	public GachaMachineItemRenderer() {
		super(new DefaultedBlockGeoModel<>(BcsFurnishings.id("gacha_machine")));
	}
}
