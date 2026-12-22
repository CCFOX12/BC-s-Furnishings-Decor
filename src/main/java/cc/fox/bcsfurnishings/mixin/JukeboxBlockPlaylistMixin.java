package cc.fox.bcsfurnishings.mixin;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(JukeboxBlock.class)
public abstract class JukeboxBlockPlaylistMixin extends BaseEntityBlock {
	protected JukeboxBlockPlaylistMixin(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Inject(method = "getTicker", at = @At("HEAD"), cancellable = true)
	private <T extends BlockEntity> void bcsfurnishings$tickEmptyForPlaylist(
			Level level,
			BlockState state,
			BlockEntityType<T> type,
			CallbackInfoReturnable<BlockEntityTicker<T>> ci
	) {
		if (state.getValue(JukeboxBlock.HAS_RECORD)) {
			return;
		}
		if (level.isClientSide()) {
			ci.setReturnValue(null);
			return;
		}
		ci.setReturnValue(createTickerHelper(type, BlockEntityType.JUKEBOX, JukeboxBlockEntity::tick));
	}
}
