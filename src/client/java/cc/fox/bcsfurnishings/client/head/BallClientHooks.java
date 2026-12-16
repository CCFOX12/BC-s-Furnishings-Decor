package cc.fox.bcsfurnishings.client.head;

import cc.fox.bcsfurnishings.head.BallHeads;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

public final class BallClientHooks {
	private BallClientHooks() {
	}

	public static void register() {
		BlockEntityRenderers.register(BallHeads.BLOCK_ENTITY, context -> new BallHeadBlockRenderer<>());
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
				helper.register(new BallHeadFeatureRenderer(avatarRenderer));
			}
		});
	}
}
