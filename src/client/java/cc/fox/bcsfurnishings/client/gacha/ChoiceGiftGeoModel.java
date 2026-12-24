package cc.fox.bcsfurnishings.client.gacha;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.base.GeoRenderState;

public class ChoiceGiftGeoModel<T extends GeoAnimatable> extends DefaultedBlockGeoModel<T> {
	private static final Identifier TEXTURE = BcsFurnishings.id("textures/block/choice_gift.png");

	public ChoiceGiftGeoModel() {
		super(BcsFurnishings.id("choice_gift"));
		withAltModel(BcsFurnishings.id("christmas_gacha_capsule"));
		withAltAnimations(BcsFurnishings.id("doll_empty"));
	}

	@Override
	public Identifier getTextureResource(GeoRenderState renderState) {
		return TEXTURE;
	}
}
