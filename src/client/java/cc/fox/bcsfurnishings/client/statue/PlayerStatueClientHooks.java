package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.client.profile.ClientSkinCache;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlocks;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

public final class PlayerStatueClientHooks {
	private PlayerStatueClientHooks() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> PlayerStatueSkinCache.tick());
		BlockEntityRenderers.register(PlayerStatueBlocks.BLOCK_ENTITY, PlayerStatueBlockRenderer::new);
		MenuScreens.register(PlayerStatueBlocks.MENU_TYPE, PlayerStatueScreen::new);
		SpecialGuiElementRegistry.register(ctx -> new StatueGuiPreviewRenderer(ctx.vertexConsumers()));
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloader(
				BcsFurnishings.id("statue_skins"),
				(ResourceManagerReloadListener) manager -> {
					ClientSkinCache.reload();
					PlayerStatueSkinCache.clear();
					PlayerStatueBlockRenderer.clearEquipmentRenderer();
				}
		);
	}
}
