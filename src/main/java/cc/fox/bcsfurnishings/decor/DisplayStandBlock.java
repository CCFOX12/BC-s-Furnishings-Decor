package cc.fox.bcsfurnishings.decor;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public class DisplayStandBlock extends Block implements EntityBlock {
	public static final MapCodec<DisplayStandBlock> CODEC = simpleCodec(DisplayStandBlock::new);
	public static final BooleanProperty ENCLOSED = BooleanProperty.create("enclosed");
	private static final VoxelShape PEDESTAL_SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 2.0, 15.0);

	public DisplayStandBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(ENCLOSED, false));
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ENCLOSED);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(ENCLOSED) ? Shapes.block() : PEDESTAL_SHAPE;
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return true;
	}

	@Override
	protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
		return 1.0F;
	}

	@Override
	protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	public BlockState getAppearance(
			BlockState state,
			BlockAndTintGetter renderView,
			BlockPos pos,
			Direction side,
			@Nullable BlockState sourceState,
			@Nullable BlockPos sourcePos
	) {
		if (!state.getValue(ENCLOSED)) {
			return state;
		}
		Object data = renderView.getBlockEntityRenderData(pos);
		if (data instanceof DisplayStandRenderData renderData && renderData.isConnectedGlass()) {
			Block glass = renderData.glassBlock();
			if (glass != null) {
				return glass.defaultBlockState();
			}
		}
		return state;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new DisplayStandBlockEntity(pos, state);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		if (level.isClientSide() || placer == null) {
			return;
		}
		if (level.getBlockEntity(pos) instanceof DisplayStandBlockEntity stand) {
			stand.initializePlacedYaw(placer.getYRot());
		}
	}

	@Override
	protected InteractionResult useItemOn(
			ItemStack stack,
			BlockState state,
			Level level,
			BlockPos pos,
			Player player,
			InteractionHand hand,
			BlockHitResult hit
	) {
		if (stack.isEmpty()) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		boolean sneaking = player.isShiftKeyDown();
		boolean holdingStand = stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof DisplayStandBlock;
		if (sneaking && holdingStand) {
			return InteractionResult.PASS;
		}
		if (!(level.getBlockEntity(pos) instanceof DisplayStandBlockEntity stand)) {
			return InteractionResult.SUCCESS;
		}
		boolean enclosed = state.getValue(ENCLOSED);
		if (enclosed) {
			if (!sneaking) {
				tellLocked(level, player);
				return InteractionResult.SUCCESS;
			}
			openStand(level, player, stand);
			return InteractionResult.SUCCESS;
		}
		if (DisplayStandGlass.isValidGlass(stack)) {
			if (!level.isClientSide()) {
				stand.installGlass(player, stack, sneaking);
			}
			return InteractionResult.SUCCESS;
		}
		if (sneaking) {
			openStand(level, player, stand);
			return InteractionResult.SUCCESS;
		}
		if (!level.isClientSide()) {
			stand.placeOrSwap(player, stack);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(
			BlockState state,
			Level level,
			BlockPos pos,
			Player player,
			BlockHitResult hit
	) {
		boolean sneaking = player.isShiftKeyDown();
		if (!(level.getBlockEntity(pos) instanceof DisplayStandBlockEntity stand)) {
			return InteractionResult.SUCCESS;
		}
		if (sneaking) {
			openStand(level, player, stand);
			return InteractionResult.SUCCESS;
		}
		if (state.getValue(ENCLOSED)) {
			tellLocked(level, player);
			return InteractionResult.SUCCESS;
		}
		if (!level.isClientSide()) {
			stand.take(player);
		}
		return InteractionResult.SUCCESS;
	}

	private static void tellLocked(Level level, Player player) {
		if (!level.isClientSide()) {
			player.displayClientMessage(Component.translatable("message.bcs_furnishings.display_stand.locked"), true);
		}
	}

	private static void openStand(Level level, Player player, DisplayStandBlockEntity stand) {
		if (!level.isClientSide()) {
			player.openMenu(stand);
		}
	}
}
