package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.statue.PlayerStatueBlockItem;
import cc.fox.bcsfurnishings.statue.PlayerStatueComponents;
import cc.fox.bcsfurnishings.statue.PlayerStatuePoses;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

public class PlayerStatueItemRenderer extends GeoItemRenderer<PlayerStatueBlockItem> {
	public PlayerStatueItemRenderer() {
		super(new PlayerStatueGeoModel<>());
	}

	@Override
	public void addRenderData(
			PlayerStatueBlockItem animatable,
			RenderData relatedObject,
			GeoRenderState renderState,
			float partialTick
	) {
		renderState.addGeckolibData(PlayerStatueGeoModel.SKIN_TEXTURE, PlayerStatueSkinCache.textureFor(relatedObject.itemStack()));
		renderState.addGeckolibData(PlayerStatueGeoModel.SLIM, animatable.isSlim());
		renderState.addGeckolibData(
				PlayerStatueGeoModel.POSE,
				relatedObject.itemStack().getOrDefault(PlayerStatueComponents.POSE, PlayerStatuePoses.DEFAULT)
		);
	}

	@Override
	public void preRenderPass(RenderPassInfo<GeoRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
		PlayerStatuePoseApplier.attach(renderPassInfo);
		super.preRenderPass(renderPassInfo, renderTasks);
	}

	@Override
	public RenderType getRenderType(GeoRenderState renderState, Identifier texture) {
		return SkullBlockRenderer.getPlayerSkinRenderType(texture);
	}
}
