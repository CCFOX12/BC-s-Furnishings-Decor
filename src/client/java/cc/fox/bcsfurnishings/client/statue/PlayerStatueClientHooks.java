package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlocks;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

public final class PlayerStatueClientHooks {
	private PlayerStatueClientHooks() {
	}

	public static void register() {
		BlockEntityRenderers.register(PlayerStatueBlocks.BLOCK_ENTITY, context -> new PlayerStatueBlockRenderer<>());
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloader(
				BcsFurnishings.id("statue_skins"),
				(ResourceManagerReloadListener) manager -> PlayerStatueSkinCache.clear()
		);
	}
}
