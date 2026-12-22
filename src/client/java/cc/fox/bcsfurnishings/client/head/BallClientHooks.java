package cc.fox.bcsfurnishings.client.head;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.head.BallHeads;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

public final class BallClientHooks {
	private BallClientHooks() {
	}

	public static void register() {
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloader(
				BcsFurnishings.id("giant_ball_3d_meshes"),
				(ResourceManagerReloadListener) manager -> GiantBall3DMeshCache.clear()
		);
		BlockEntityRenderers.register(BallHeads.BLOCK_ENTITY, context -> new BallHeadBlockRenderer<>());
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
				helper.register(new BallHeadFeatureRenderer(avatarRenderer));
			}
		});
	}
}
