package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.base.GeoRenderState;

public class PlayerStatueGeoModel<T extends GeoAnimatable> extends DefaultedBlockGeoModel<T> {
	public static final DataTicket<Identifier> SKIN_TEXTURE = DataTicket.create("bcs_statue_skin", Identifier.class);
	public static final DataTicket<Boolean> SLIM = DataTicket.create("bcs_statue_slim", Boolean.class);
	public static final DataTicket<Integer> POSE = DataTicket.create("bcs_statue_pose", Integer.class);
	private static final Identifier WIDE_MODEL = BcsFurnishings.id("player_statue");
	private static final Identifier SLIM_MODEL = BcsFurnishings.id("player_statue_slim");

	public PlayerStatueGeoModel() {
		super(WIDE_MODEL);
		withAltAnimations(BcsFurnishings.id("doll_empty"));
	}

	@Override
	public Identifier getModelResource(GeoRenderState renderState) {
		boolean slim = Boolean.TRUE.equals(renderState.getOrDefaultGeckolibData(SLIM, false));
		return buildFormattedModelPath(slim ? SLIM_MODEL : WIDE_MODEL);
	}

	@Override
	public Identifier getTextureResource(GeoRenderState renderState) {
		boolean slim = Boolean.TRUE.equals(renderState.getOrDefaultGeckolibData(SLIM, false));
		Identifier fallback = PlayerStatueSkinCache.defaultSkin(slim);
		Identifier skin = renderState.getOrDefaultGeckolibData(SKIN_TEXTURE, fallback);
		return skin != null ? skin : fallback;
	}
}
