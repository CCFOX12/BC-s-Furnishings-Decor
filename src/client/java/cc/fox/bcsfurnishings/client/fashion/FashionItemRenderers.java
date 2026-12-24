package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.client.mixin.SpecialModelRenderersAccessor;
import cc.fox.bcsfurnishings.fashion.FashionModelItem;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class FashionItemRenderers {
	private FashionItemRenderers() {
	}

	public static void register() {
		SpecialModelRenderersAccessor.bcsfurnishings$idMapper()
				.put(BcsFurnishings.id("fashion_item"), FashionItemRenderer.Unbaked.MAP_CODEC);
	}

	public static void acceptModel(FashionModelItem item, Consumer<GeoRenderProvider> consumer) {
		consumer.accept(new GeoRenderProvider() {
			private final GeoItemRenderer<FashionModelItem> renderer = new FashionModelItemRenderer(item);

			@Override
			public @Nullable GeoItemRenderer<?> getGeoItemRenderer() {
				return this.renderer;
			}
		});
	}
}
