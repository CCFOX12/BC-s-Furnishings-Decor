package cc.fox.bcsfurnishings.client.gacha;

import cc.fox.bcsfurnishings.gacha.ChoiceGiftItem;
import cc.fox.bcsfurnishings.gacha.ChristmasGachaCapsuleItem;
import cc.fox.bcsfurnishings.gacha.ChristmasGachaMachineBlockItem;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class ChristmasGachaItemRenderers {
	private ChristmasGachaItemRenderers() {
	}

	public static void acceptMachine(ChristmasGachaMachineBlockItem item, Consumer<GeoRenderProvider> consumer) {
		consumer.accept(new GeoRenderProvider() {
			private final GeoItemRenderer<ChristmasGachaMachineBlockItem> renderer = new ChristmasGachaMachineItemRenderer();

			@Override
			public @Nullable GeoItemRenderer<?> getGeoItemRenderer() {
				return this.renderer;
			}
		});
	}

	public static void acceptCapsule(ChristmasGachaCapsuleItem item, Consumer<GeoRenderProvider> consumer) {
		consumer.accept(new GeoRenderProvider() {
			private final GeoItemRenderer<ChristmasGachaCapsuleItem> renderer = new ChristmasGachaCapsuleItemRenderer();

			@Override
			public @Nullable GeoItemRenderer<?> getGeoItemRenderer() {
				return this.renderer;
			}
		});
	}

	public static void acceptChoiceGift(ChoiceGiftItem item, Consumer<GeoRenderProvider> consumer) {
		consumer.accept(new GeoRenderProvider() {
			private final GeoItemRenderer<ChoiceGiftItem> renderer = new ChoiceGiftItemRenderer();

			@Override
			public @Nullable GeoItemRenderer<?> getGeoItemRenderer() {
				return this.renderer;
			}
		});
	}
}
