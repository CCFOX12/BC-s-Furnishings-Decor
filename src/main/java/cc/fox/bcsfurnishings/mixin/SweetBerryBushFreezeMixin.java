package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.plant.PlantFreeze;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SweetBerryBushBlock.class)
public abstract class SweetBerryBushFreezeMixin {
	@WrapOperation(
			method = "entityInside",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/entity/Entity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"
			)
	)
	private boolean bcsfurnishings$skipFrozenBerryHurt(
			Entity entity,
			ServerLevel serverLevel,
			DamageSource source,
			float amount,
			Operation<Boolean> original,
			BlockState state,
			Level level,
			BlockPos pos
	) {
		if (PlantFreeze.isFrozen(level, pos)) {
			return false;
		}
		return original.call(entity, serverLevel, source, amount);
	}

	@Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$noPickFrozenBerries(
			BlockState state,
			Level level,
			BlockPos pos,
			Player player,
			BlockHitResult hit,
			CallbackInfoReturnable<InteractionResult> cir
	) {
		if (PlantFreeze.isFrozen(level, pos)) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}

	@Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$noPickFrozenBerriesWithItem(
			ItemStack stack,
			BlockState state,
			Level level,
			BlockPos pos,
			Player player,
			net.minecraft.world.InteractionHand hand,
			BlockHitResult hit,
			CallbackInfoReturnable<InteractionResult> cir
	) {
		if (PlantFreeze.isFrozen(level, pos)) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
