package cc.fox.bcsfurnishings.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;

public class FairyLightItem extends Item {
	private final FairyLightColor color;

	public FairyLightItem(FairyLightColor color, Properties properties) {
		super(properties);
		this.color = color;
	}

	public FairyLightColor color() {
		return this.color;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Direction facing = context.getClickedFace();
		BlockPos targetPos = context.getClickedPos().relative(facing);
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		if (player != null && !player.mayUseItemAt(targetPos, facing, stack)) {
			return InteractionResult.FAIL;
		}
		Level level = context.getLevel();
		if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel
				&& !serverPlayer.mayInteract(serverLevel, targetPos)) {
			return InteractionResult.FAIL;
		}
		if (level.getBlockState(targetPos).isSolidRender()) {
			return InteractionResult.FAIL;
		}
		AABB search = new AABB(targetPos).inflate(0.1);
		for (FairyLightEntity existing : level.getEntitiesOfClass(FairyLightEntity.class, search)) {
			if (existing.getAttachPos().equals(targetPos) && existing.getFacing() == facing) {
				return InteractionResult.PASS;
			}
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		FairyLightEntity entity = new FairyLightEntity(level, targetPos, facing, this.color);
		if (!level.addFreshEntity(entity)) {
			return InteractionResult.FAIL;
		}
		level.playSound(player, targetPos, SoundType.RESIN.getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
		if (player == null || !player.hasInfiniteMaterials()) {
			stack.shrink(1);
		}
		return InteractionResult.SUCCESS;
	}
}
