package cc.fox.bcsfurnishings.client.notice;

import cc.fox.bcsfurnishings.notice.NoticePaperItem;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class NoticePaperItemRenderers {
	private NoticePaperItemRenderers() {
	}

	public static void accept(NoticePaperItem item, Consumer<GeoRenderProvider> consumer) {
		consumer.accept(new GeoRenderProvider() {
			private final GeoItemRenderer<NoticePaperItem> renderer = new NoticePaperItemRenderer();

			@Override
			public @Nullable GeoItemRenderer<?> getGeoItemRenderer() {
				return this.renderer;
			}
		});
	}
}
