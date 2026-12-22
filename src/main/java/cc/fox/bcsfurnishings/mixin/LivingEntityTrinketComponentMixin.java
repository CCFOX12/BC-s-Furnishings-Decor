package cc.fox.bcsfurnishings.mixin;

import dev.emi.trinkets.api.LivingEntityTrinketComponent;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Trinkets 3.11.0-beta.2 writes CCA sync NBT with
 * {@link TagValueOutput#createWithoutContext}, so {@code ItemStack} codecs run
 * on raw {@code NbtOps} and drop registry-bound components. Other clients then
 * see empty cosmetic slots until a later incremental {@code SyncInventoryPayload}.
 */
@Mixin(LivingEntityTrinketComponent.class)
public class LivingEntityTrinketComponentMixin {
	@Redirect(
			method = "writeSyncPacket(Lnet/minecraft/network/RegistryFriendlyByteBuf;Lnet/minecraft/server/level/ServerPlayer;)V",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/level/storage/TagValueOutput;createWithoutContext(Lnet/minecraft/util/ProblemReporter;)Lnet/minecraft/world/level/storage/TagValueOutput;"
			)
	)
	private TagValueOutput bcsfurnishings$registryOps(
			ProblemReporter reporter,
			RegistryFriendlyByteBuf buf,
			ServerPlayer recipient
	) {
		return TagValueOutput.createWithContext(reporter, recipient.registryAccess());
	}
}
