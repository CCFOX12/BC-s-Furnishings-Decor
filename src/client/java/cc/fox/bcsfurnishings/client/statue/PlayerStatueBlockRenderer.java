package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.statue.PlayerStatueBlock;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

public class PlayerStatueBlockRenderer<R extends BlockEntityRenderState & GeoRenderState>
		extends GeoBlockRenderer<PlayerStatueBlockEntity, R> {
	public PlayerStatueBlockRenderer() {
		super(new PlayerStatueGeoModel<>());
	}

	@Override
	public void addRenderData(PlayerStatueBlockEntity animatable, Void relatedObject, R renderState, float partialTick) {
		boolean slim = animatable.getBlockState().getBlock() instanceof PlayerStatueBlock statue && statue.isSlim();
		renderState.addGeckolibData(PlayerStatueGeoModel.SKIN_TEXTURE, PlayerStatueSkinCache.textureFor(animatable));
		renderState.addGeckolibData(PlayerStatueGeoModel.SLIM, slim);
		renderState.addGeckolibData(PlayerStatueGeoModel.POSE, animatable.getPose());
	}

	@Override
	public void preRenderPass(RenderPassInfo<R> renderPassInfo, SubmitNodeCollector renderTasks) {
		PlayerStatuePoseApplier.attach(renderPassInfo);
		super.preRenderPass(renderPassInfo, renderTasks);
	}

	@Override
	public RenderType getRenderType(R renderState, Identifier texture) {
		return SkullBlockRenderer.getPlayerSkinRenderType(texture);
	}
}
