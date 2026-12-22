package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.profile.PlayerProfiles;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlocks;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * After vanilla fills the stonecutter output, stamp a signed profile from the
 * in-memory skin store onto player heads and statues. Name-only recipes stay
 * on disk; this path is memory-only (no session / CDN I/O).
 */
@Mixin(StonecutterMenu.class)
public abstract class StonecutterMenuMixin {
	@Shadow
	@Final
	private ContainerLevelAccess access;

	@Shadow
	@Final
	ResultContainer resultContainer;

	@Inject(
			method = "setupResultSlot(I)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/StonecutterMenu;broadcastChanges()V")
	)
	private void bcsfurnishings$fillSignedProfile(int selectedRecipe, CallbackInfo ci) {
		this.access.execute((level, pos) -> {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			ItemStack result = this.resultContainer.getItem(0);
			if (result.isEmpty() || (!result.is(Items.PLAYER_HEAD) && !PlayerStatueBlocks.isStatue(result))) {
				return;
			}
			ResolvableProfile profile = result.get(DataComponents.PROFILE);
			if (profile == null || PlayerProfiles.hasTextures(profile.partialProfile())) {
				return;
			}
			GameProfile resolved = PlayerProfiles.resolveFromMemory(serverLevel.getServer(), profile);
			if (resolved == null || !PlayerProfiles.hasTextures(resolved)) {
				return;
			}
			ItemStack updated = result.copy();
			updated.set(DataComponents.PROFILE, ResolvableProfile.createResolved(resolved));
			this.resultContainer.setItem(0, updated);
		});
	}
}
