package cc.fox.bcsfurnishings.gacha;

import com.mojang.serialization.MapCodec;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GachaCapsuleBlock extends Block {
	public static final MapCodec<GachaCapsuleBlock> CODEC = simpleCodec(GachaCapsuleBlock::new);
	public static final EnumProperty<GachaCapsuleColor> COLOR = EnumProperty.create("color", GachaCapsuleColor.class);
	private static final VoxelShape SHAPE = Block.box(5.0, 0.0, 5.0, 11.0, 6.0, 11.0);

	public GachaCapsuleBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(COLOR, GachaCapsuleColor.YELLOW));
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(COLOR);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return GachaBlocks.capsuleStack(state.getValue(COLOR));
	}

	@Override
	public void destroy(LevelAccessor level, BlockPos pos, BlockState state) {
		if (level instanceof ServerLevel serverLevel) {
			popPrize(serverLevel, pos);
		}
	}

	@Override
	protected void onExplosionHit(
			BlockState state,
			ServerLevel level,
			BlockPos pos,
			Explosion explosion,
			BiConsumer<ItemStack, BlockPos> dropConsumer
	) {
		popPrize(level, pos);
		super.onExplosionHit(state, level, pos, explosion, dropConsumer);
	}

	private static void popPrize(ServerLevel level, BlockPos pos) {
		if (!level.getGameRules().get(GameRules.BLOCK_DROPS)) {
			return;
		}
		popResource(level, pos, GachaLoot.roll(level.random));
		level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.4F, 1.2F);
	}
}
