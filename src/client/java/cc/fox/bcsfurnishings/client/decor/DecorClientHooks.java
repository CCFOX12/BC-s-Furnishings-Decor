package cc.fox.bcsfurnishings.client.decor;

import cc.fox.bcsfurnishings.decor.DecorBlocks;
import cc.fox.bcsfurnishings.decor.DisplayStandClientOpen;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;

public final class DecorClientHooks {
	private DecorClientHooks() {
	}

	public static void register() {
		ColorProviderRegistry.BLOCK.register(
				(state, level, pos, tintIndex) -> tintIndex != 0 ? -1 : ARGB.opaque(DecorBlocks.RED_FAIRY_LIGHT_COLOR),
				DecorBlocks.RED_FAIRY_LIGHT
		);
		ColorProviderRegistry.BLOCK.register(
				(state, level, pos, tintIndex) -> tintIndex != 0 ? -1 : ARGB.opaque(DecorBlocks.GREEN_FAIRY_LIGHT_COLOR),
				DecorBlocks.GREEN_FAIRY_LIGHT
		);
		ColorProviderRegistry.BLOCK.register(
				(state, level, pos, tintIndex) -> tintIndex != 0 ? -1 : ARGB.opaque(DecorBlocks.YELLOW_FAIRY_LIGHT_COLOR),
				DecorBlocks.YELLOW_FAIRY_LIGHT
		);
		ColorProviderRegistry.BLOCK.register(
				(state, level, pos, tintIndex) -> tintIndex != 0 ? -1 : ARGB.opaque(DecorBlocks.WHITE_FAIRY_LIGHT_COLOR),
				DecorBlocks.WHITE_FAIRY_LIGHT
		);
		for (var light : DecorBlocks.fairyLights()) {
			BlockRenderLayerMap.putBlock(light, ChunkSectionLayer.CUTOUT);
		}
		EntityRenderers.register(DecorBlocks.FAIRY_LIGHT_ENTITY, FairyLightEntityRenderer::new);
		EntityRenderers.register(DecorBlocks.FENCE_LEAD_KNOT, FenceLeadKnotRenderer::new);
		BlockEntityRenderers.register(DecorBlocks.DISPLAY_STAND_ENTITY, DisplayStandBlockRenderer::new);
		ModelLoadingPlugin.register(new DisplayStandModelPlugin());
		MenuScreens.register(DecorBlocks.DISPLAY_STAND_MENU, DisplayStandScreen::new);
		DisplayStandClientOpen.ON_VISUAL_CHANGE = DecorClientHooks::markVisualDirty;
	}

	private static void markVisualDirty(BlockPos pos) {
		Minecraft client = Minecraft.getInstance();
		if (client.levelRenderer == null) {
			return;
		}
		int x = pos.getX();
		int y = pos.getY();
		int z = pos.getZ();
		client.levelRenderer.setBlocksDirty(x - 1, y - 1, z - 1, x + 1, y + 1, z + 1);
	}
}
