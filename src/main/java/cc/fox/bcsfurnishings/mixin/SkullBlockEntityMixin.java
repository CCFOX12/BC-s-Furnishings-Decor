package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.profile.PlayerProfiles;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Placing a player head applies PROFILE after the block entity is in the
 * world. Fill signed textures from the server player list / profile cache so
 * clients do not each query the session servers.
 */
@Mixin(SkullBlockEntity.class)
public abstract class SkullBlockEntityMixin {
	@Inject(method = "applyImplicitComponents", at = @At("TAIL"))
	private void bcsfurnishings$fillSkin(DataComponentGetter getter, CallbackInfo ci) {
		BlockEntity self = (BlockEntity) (Object) this;
		if (self.getLevel() instanceof ServerLevel serverLevel) {
			PlayerProfiles.completeBlockEntity(serverLevel.getServer(), self);
		}
	}
}
