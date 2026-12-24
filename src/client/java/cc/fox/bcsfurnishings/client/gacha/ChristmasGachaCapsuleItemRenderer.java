package cc.fox.bcsfurnishings.client.gacha;

import cc.fox.bcsfurnishings.gacha.ChristmasGachaCapsuleBlock;
import cc.fox.bcsfurnishings.gacha.ChristmasGachaCapsuleItem;
import cc.fox.bcsfurnishings.gacha.ChristmasGachaCapsuleStyle;
import cc.fox.bcsfurnishings.gacha.GachaBlocks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;

public class ChristmasGachaCapsuleItemRenderer extends GeoItemRenderer<ChristmasGachaCapsuleItem> {
	public ChristmasGachaCapsuleItemRenderer() {
		super(new ChristmasGachaCapsuleGeoModel<>());
	}

	@Override
	public void addRenderData(
			ChristmasGachaCapsuleItem animatable,
			RenderData relatedObject,
			GeoRenderState renderState,
			float partialTick
	) {
		ItemStack stack = relatedObject.itemStack();
		BlockItemStateProperties properties = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
		BlockState state = properties.apply(GachaBlocks.CHRISTMAS_CAPSULE.defaultBlockState());
		ChristmasGachaCapsuleStyle style = state.hasProperty(ChristmasGachaCapsuleBlock.STYLE)
				? state.getValue(ChristmasGachaCapsuleBlock.STYLE)
				: ChristmasGachaCapsuleStyle.STYLE_1;
		renderState.addGeckolibData(ChristmasGachaCapsuleGeoModel.STYLE, style);
	}
}
