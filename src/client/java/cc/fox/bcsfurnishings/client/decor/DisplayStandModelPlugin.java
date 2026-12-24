package cc.fox.bcsfurnishings.client.decor;

import cc.fox.bcsfurnishings.decor.DisplayStandBlock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.Block;

public final class DisplayStandModelPlugin implements ModelLoadingPlugin {
	@Override
	public void initialize(Context context) {
		Map<Block, TextureAtlasSprite> glassSprites = new ConcurrentHashMap<>();
		context.modifyBlockModelAfterBake().register((model, ctx) -> {
			if (ctx.state().getBlock() instanceof DisplayStandBlock) {
				return new DisplayStandGlassModel(model, glassSprites);
			}
			return model;
		});
	}
}
