package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.plant.PlantFreeze;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModePlantMixin {
	@Shadow
	protected ServerLevel level;

	@Final
	@Shadow
	protected ServerPlayer player;

	@WrapMethod(method = "destroyBlock(Lnet/minecraft/core/BlockPos;)Z")
	private boolean bcsfurnishings$wrapPlantHarvest(BlockPos pos, Operation<Boolean> original) {
		if (this.player.isSpectator()) {
			return original.call(pos);
		}
		BlockState state = this.level.getBlockState(pos);
		boolean isPlant = PlantFreeze.isSilkBladePlant(state);
		boolean wasFrozen = PlantFreeze.isFrozen(this.level, pos);
		if (!wasFrozen && PlantFreeze.isTwoBlockPlant(state)) {
			BlockPos otherPos = pos.relative(state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF).getDirectionToOther());
			wasFrozen = PlantFreeze.isFrozen(this.level, otherPos);
		}
		boolean silkBlade = PlantFreeze.hasSilkBlade(this.player.getMainHandItem(), this.level);
		if (!wasFrozen && !(isPlant && silkBlade)) {
			return original.call(pos);
		}
		ItemStack cloneBase = state.getCloneItemStack(this.level, pos, false);
		PlantFreeze.beginHarvest(
				this.level,
				pos,
				state,
				cloneBase,
				wasFrozen,
				silkBlade,
				this.player.hasInfiniteMaterials()
		);
		try {
			return original.call(pos);
		} finally {
			PlantFreeze.endHarvest();
		}
	}
}
