package cc.fox.bcsfurnishings.client.gacha;

import cc.fox.bcsfurnishings.gacha.GachaBlocks;
import cc.fox.bcsfurnishings.gacha.GachaCapsuleBlock;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.util.ARGB;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public final class GachaClientHooks {
	private GachaClientHooks() {
	}

	public static void register() {
		BlockEntityRenderers.register(GachaBlocks.MACHINE_ENTITY, context -> new GeoBlockRenderer<>(GachaBlocks.MACHINE_ENTITY));
		BlockEntityRenderers.register(GachaBlocks.CHRISTMAS_MACHINE_ENTITY, context -> new ChristmasGachaMachineBlockRenderer<>());
		BlockEntityRenderers.register(GachaBlocks.CHRISTMAS_CAPSULE_ENTITY, context -> new ChristmasGachaCapsuleBlockRenderer<>());
		BlockEntityRenderers.register(GachaBlocks.CHOICE_GIFT_ENTITY, context -> new ChoiceGiftBlockRenderer<>());
		ColorProviderRegistry.BLOCK.register(
				(state, level, pos, tintIndex) -> tintIndex != 0 ? -1 : ARGB.opaque(state.getValue(GachaCapsuleBlock.COLOR).rgb()),
				GachaBlocks.CAPSULE
		);
	}
}
