package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlockEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.base.GeoRenderState;

public class PlayerStatueGeoModel extends DefaultedBlockGeoModel<PlayerStatueBlockEntity> {
	public static final DataTicket<Identifier> SKIN_TEXTURE = DataTicket.create("bcs_statue_skin", Identifier.class);

	public PlayerStatueGeoModel() {
		super(BcsFurnishings.id("player_statue"));
		withAltAnimations(BcsFurnishings.id("doll_empty"));
	}

	@Override
	public Identifier getTextureResource(GeoRenderState renderState) {
		Identifier skin = renderState.getOrDefaultGeckolibData(SKIN_TEXTURE, PlayerStatueSkinCache.TEMPLATE);
		return skin != null ? skin : PlayerStatueSkinCache.TEMPLATE;
	}
}
