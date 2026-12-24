package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.client.mixin.SpecialModelRenderersAccessor;

public final class FashionItemRenderers {
	private FashionItemRenderers() {
	}

	public static void register() {
		SpecialModelRenderersAccessor.bcsfurnishings$idMapper()
				.put(BcsFurnishings.id("fashion_item"), FashionItemRenderer.Unbaked.MAP_CODEC);
	}
}
