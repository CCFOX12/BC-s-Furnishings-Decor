package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.statue.PlayerStatueBlockEntity;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;

public class PlayerStatueBlockRenderer<R extends BlockEntityRenderState & GeoRenderState>
		extends GeoBlockRenderer<PlayerStatueBlockEntity, R> {
	public PlayerStatueBlockRenderer() {
		super(new PlayerStatueGeoModel());
	}

	@Override
	public void addRenderData(PlayerStatueBlockEntity animatable, Void relatedObject, R renderState, float partialTick) {
		renderState.addGeckolibData(PlayerStatueGeoModel.SKIN_TEXTURE, PlayerStatueSkinCache.textureFor(animatable));
	}

	@Override
	public RenderType getRenderType(R renderState, Identifier texture) {
		return SkullBlockRenderer.getPlayerSkinRenderType(texture);
	}
}
