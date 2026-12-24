package cc.fox.bcsfurnishings.client.gacha;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.gacha.ChristmasGachaCapsuleBlock;
import cc.fox.bcsfurnishings.gacha.ChristmasGachaCapsuleStyle;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.base.GeoRenderState;

public class ChristmasGachaCapsuleGeoModel<T extends GeoAnimatable> extends DefaultedBlockGeoModel<T> {
	public static final DataTicket<ChristmasGachaCapsuleStyle> STYLE =
			DataTicket.create("bcs_christmas_capsule_style", ChristmasGachaCapsuleStyle.class);

	public ChristmasGachaCapsuleGeoModel() {
		super(BcsFurnishings.id("christmas_gacha_capsule"));
		withAltAnimations(BcsFurnishings.id("doll_empty"));
	}

	@Override
	public Identifier getTextureResource(GeoRenderState renderState) {
		ChristmasGachaCapsuleStyle style = renderState.getOrDefaultGeckolibData(STYLE, (ChristmasGachaCapsuleStyle) null);
		if (style == null) {
			BlockState state = renderState.getOrDefaultGeckolibData(DataTickets.BLOCKSTATE, (BlockState) null);
			if (state != null && state.hasProperty(ChristmasGachaCapsuleBlock.STYLE)) {
				style = state.getValue(ChristmasGachaCapsuleBlock.STYLE);
			}
		}
		if (style == null) {
			style = ChristmasGachaCapsuleStyle.STYLE_1;
		}
		return style.blockTexture();
	}
}
