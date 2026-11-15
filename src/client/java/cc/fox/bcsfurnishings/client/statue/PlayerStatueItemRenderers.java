package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.statue.PlayerStatueBlockItem;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class PlayerStatueItemRenderers {
	private PlayerStatueItemRenderers() {
	}

	public static void accept(PlayerStatueBlockItem item, Consumer<GeoRenderProvider> consumer) {
		consumer.accept(new GeoRenderProvider() {
			private final GeoItemRenderer<PlayerStatueBlockItem> renderer = new PlayerStatueItemRenderer();

			@Override
			public @Nullable GeoItemRenderer<?> getGeoItemRenderer() {
				return this.renderer;
			}
		});
	}
}
