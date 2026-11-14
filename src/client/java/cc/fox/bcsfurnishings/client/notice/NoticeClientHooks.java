package cc.fox.bcsfurnishings.client.notice;

import cc.fox.bcsfurnishings.notice.NoticeBlocks;
import cc.fox.bcsfurnishings.notice.NoticeClientOpen;
import cc.fox.bcsfurnishings.notice.NoticeContent;
import cc.fox.bcsfurnishings.notice.NoticePaperEntity;
import cc.fox.bcsfurnishings.notice.OpenNoticeReadPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class NoticeClientHooks {
	private NoticeClientHooks() {
	}

	public static void register() {
		EntityRendererRegistry.register(NoticeBlocks.ENTITY, NoticePaperEntityRenderer::new);
		NoticePaperEntity.clientUnread = entity -> {
			Player player = Minecraft.getInstance().player;
			return player == null || !entity.hasRead(player.getUUID());
		};
		ClientPlayNetworking.registerGlobalReceiver(OpenNoticeReadPayload.TYPE, (payload, context) ->
				context.client().setScreen(new NoticeReadScreen(
						payload.entityId(),
						payload.title(),
						payload.body(),
						payload.author()
				)));
		NoticeClientOpen.HAND = NoticeClientHooks::openFromHand;
	}

	private static void openFromHand(ItemStack stack, InteractionHand hand, int slot) {
		Minecraft client = Minecraft.getInstance();
		NoticeContent content = NoticeContent.of(stack);
		if (content != null && content.sealed()) {
			client.setScreen(new NoticeReadScreen(null, content.title(), content.body(), content.author()));
			return;
		}
		String title = content == null ? "" : content.title();
		String body = content == null ? "" : content.body();
		client.setScreen(new NoticeEditScreen(hand, slot, title, body));
	}
}
