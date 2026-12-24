package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.fashion.FashionModelItem;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.base.GeoRenderState;

public class FashionModelGeoModel<T extends FashionModelItem> extends DefaultedItemGeoModel<T> {
	private final Identifier texture;

	public FashionModelGeoModel(T item) {
		super(item.entry().identifier());
		this.texture = item.entry().texturePath(false);
	}

	@Override
	public Identifier getTextureResource(GeoRenderState renderState) {
		return this.texture;
	}

	@Override
	public Identifier getAnimationResource(T animatable) {
		return BcsFurnishings.id("block/doll_empty");
	}
}
