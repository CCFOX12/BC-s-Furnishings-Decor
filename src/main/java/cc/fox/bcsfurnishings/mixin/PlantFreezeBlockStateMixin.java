package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.plant.PlantFreeze;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class PlantFreezeBlockStateMixin {
	@Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$keepFrozenPlant(
			LevelReader level,
			ScheduledTickAccess ticks,
			BlockPos pos,
			Direction direction,
			BlockPos neighborPos,
			BlockState neighborState,
			RandomSource random,
			CallbackInfoReturnable<BlockState> cir
	) {
		if (!(level instanceof Level) || !PlantFreeze.isFrozen(level, pos)) {
			return;
		}
		BlockState self = (BlockState) (Object) this;
		if (PlantFreeze.hasValidSupport(level, pos, self)) {
			cir.setReturnValue(self);
		}
	}

	@Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$skipFrozenPlantTick(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
		if (PlantFreeze.isFrozen(level, pos)) {
			ci.cancel();
		}
	}

	@Inject(method = "getDrops", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$plantDrops(LootParams.Builder params, CallbackInfoReturnable<List<ItemStack>> cir) {
		List<ItemStack> custom = PlantFreeze.modifyDrops(params, (BlockState) (Object) this);
		if (custom != null) {
			cir.setReturnValue(custom);
		}
	}

	@Inject(method = "spawnAfterBreak", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$skipFrozenPlantXp(
			ServerLevel level,
			BlockPos pos,
			ItemStack stack,
			boolean dropExperience,
			CallbackInfo ci
	) {
		if (PlantFreeze.suppressExtraDrops(level, pos)) {
			ci.cancel();
		}
	}
}
