package cc.fox.bcsfurnishings.gacha;

import com.mojang.serialization.MapCodec;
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
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public class ChristmasGachaCapsuleBlock extends Block implements EntityBlock {
	public static final MapCodec<ChristmasGachaCapsuleBlock> CODEC = simpleCodec(ChristmasGachaCapsuleBlock::new);
	public static final EnumProperty<ChristmasGachaCapsuleStyle> STYLE =
			EnumProperty.create("style", ChristmasGachaCapsuleStyle.class);
	private static final VoxelShape SHAPE = Block.box(4.5, 0.0, 5.5, 11.5, 6.0, 10.5);

	public ChristmasGachaCapsuleBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(STYLE, ChristmasGachaCapsuleStyle.STYLE_1));
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(STYLE);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ChristmasGachaCapsuleBlockEntity(pos, state);
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return GachaBlocks.christmasCapsuleStack(state.getValue(STYLE));
	}

	@Override
	public void destroy(LevelAccessor level, BlockPos pos, BlockState state) {
		if (level instanceof ServerLevel serverLevel) {
			popPrize(serverLevel, pos);
		}
	}

	@Override
	public void wasExploded(ServerLevel level, BlockPos pos, Explosion explosion) {
		popPrize(level, pos);
	}

	private static void popPrize(ServerLevel level, BlockPos pos) {
		if (!level.getGameRules().get(GameRules.BLOCK_DROPS)) {
			return;
		}
		ItemStack prize = GachaLoot.rollPhase2(level.random);
		if (!prize.isEmpty()) {
			popResource(level, pos, prize);
		}
		level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.4F, 1.2F);
	}
}
