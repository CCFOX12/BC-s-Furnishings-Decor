package cc.fox.bcsfurnishings.client.decor;

import cc.fox.bcsfurnishings.decor.DisplayStandBlock;
import cc.fox.bcsfurnishings.decor.DisplayStandRenderData;
import java.util.Map;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class DisplayStandGlassModel extends WrapperBlockStateModel {
	private static final Direction[] GLASS_FACES = {
			Direction.UP,
			Direction.NORTH,
			Direction.SOUTH,
			Direction.EAST,
			Direction.WEST
	};

	private final Map<Block, TextureAtlasSprite> glassSprites;

	public DisplayStandGlassModel(BlockStateModel wrapped, Map<Block, TextureAtlasSprite> glassSprites) {
		super(wrapped);
		this.glassSprites = glassSprites;
	}

	@Override
	public @Nullable Object createGeometryKey(BlockAndTintGetter blockView, BlockPos pos, BlockState state, RandomSource random) {
		if (!state.getValue(DisplayStandBlock.ENCLOSED)) {
			return super.createGeometryKey(blockView, pos, state, random);
		}
		return null;
	}

	@Override
	public void emitQuads(
			QuadEmitter emitter,
			BlockAndTintGetter blockView,
			BlockPos pos,
			BlockState state,
			RandomSource random,
			Predicate<@Nullable Direction> cullTest
	) {
		super.emitQuads(emitter, blockView, pos, state, random, cullTest);
		if (!state.getValue(DisplayStandBlock.ENCLOSED)) {
			return;
		}
		Object raw = blockView.getBlockEntityRenderData(pos);
		if (!(raw instanceof DisplayStandRenderData data) || !data.hasGlass()) {
			return;
		}
		Block glassBlock = data.glassBlock();
		if (glassBlock == null) {
			return;
		}
		TextureAtlasSprite sprite = this.glassSprites.computeIfAbsent(glassBlock, block ->
				Minecraft.getInstance().getBlockRenderer().getBlockModel(block.defaultBlockState()).particleIcon()
		);
		if (sprite == null) {
			return;
		}
		for (Direction face : GLASS_FACES) {
			if (shouldCullInteriorGlassFace(blockView, pos, face, data)) {
				continue;
			}
			if (cullTest.test(face)) {
				continue;
			}
			emitter.square(face, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F);
			emitter.spriteBake(sprite, MutableQuadView.BAKE_LOCK_UV);
			emitter.color(-1, -1, -1, -1);
			emitter.renderLayer(ChunkSectionLayer.TRANSLUCENT);
			emitter.ambientOcclusion(TriState.FALSE);
			emitter.cullFace(face);
			emitter.emit();
		}
	}

	private static boolean shouldCullInteriorGlassFace(
			BlockAndTintGetter blockView,
			BlockPos pos,
			Direction face,
			DisplayStandRenderData selfData
	) {
		if (!selfData.isConnectedGlass()) {
			return false;
		}
		BlockPos neighborPos = pos.relative(face);
		BlockState neighborState = blockView.getBlockState(neighborPos);
		if (neighborState.getBlock() instanceof DisplayStandBlock) {
			if (!neighborState.getValue(DisplayStandBlock.ENCLOSED)) {
				return false;
			}
			Object other = blockView.getBlockEntityRenderData(neighborPos);
			return other instanceof DisplayStandRenderData otherData
					&& otherData.isConnectedGlass()
					&& otherData.glassBlock() == selfData.glassBlock();
		}
		return neighborState.getBlock() == selfData.glassBlock();
	}
}
