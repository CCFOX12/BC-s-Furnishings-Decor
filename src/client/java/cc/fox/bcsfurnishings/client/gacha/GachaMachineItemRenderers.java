package cc.fox.bcsfurnishings.client.gacha;

import cc.fox.bcsfurnishings.gacha.GachaMachineBlockItem;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class GachaMachineItemRenderers {
	private GachaMachineItemRenderers() {
	}

	public static void accept(GachaMachineBlockItem item, Consumer<GeoRenderProvider> consumer) {
		consumer.accept(new GeoRenderProvider() {
			private final GeoItemRenderer<GachaMachineBlockItem> renderer = new GachaMachineItemRenderer();

			@Override
			public @Nullable GeoItemRenderer<?> getGeoItemRenderer() {
				return this.renderer;
			}
		});
	}
}
