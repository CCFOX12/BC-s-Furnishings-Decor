package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.profile.ClientSkullSkinBridge;
import com.google.common.cache.LoadingCache;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.world.item.component.ResolvableProfile;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Inventory, dropped, and worn player heads use the server-synced PNG cache
 * when present. Uncached heads keep vanilla {@link PlayerSkinRenderCache}
 * lookup. Does not touch {@code SkinManager} (live player cape / elytra).
 */
@Mixin(PlayerSkinRenderCache.class)
public abstract class PlayerSkinRenderCacheMixin {
	@Shadow
	@Final
	private LoadingCache<ResolvableProfile, PlayerSkinRenderCache.RenderInfo> defaultSkinCache;

	@Inject(method = "getOrDefault", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$getOrDefaultCached(
			ResolvableProfile profile,
			CallbackInfoReturnable<PlayerSkinRenderCache.RenderInfo> cir
	) {
		PlayerSkinRenderCache.RenderInfo info = ClientSkullSkinBridge.cachedRenderInfo(
				(PlayerSkinRenderCache) (Object) this, profile);
		if (info != null) {
			cir.setReturnValue(info);
		}
	}

	@Inject(method = "lookup", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$lookupCached(
			ResolvableProfile profile,
			CallbackInfoReturnable<CompletableFuture<Optional<PlayerSkinRenderCache.RenderInfo>>> cir
	) {
		PlayerSkinRenderCache.RenderInfo info = ClientSkullSkinBridge.cachedRenderInfo(
				(PlayerSkinRenderCache) (Object) this, profile);
		if (info != null) {
			cir.setReturnValue(CompletableFuture.completedFuture(Optional.of(info)));
		}
	}

	@Inject(method = "createLookup", at = @At("HEAD"), cancellable = true)
	private void bcsfurnishings$createLookupCached(
			ResolvableProfile profile,
			CallbackInfoReturnable<Supplier<PlayerSkinRenderCache.RenderInfo>> cir
	) {
		PlayerSkinRenderCache self = (PlayerSkinRenderCache) (Object) this;
		if (ClientSkullSkinBridge.cachedRenderInfo(self, profile) == null) {
			return;
		}
		LoadingCache<ResolvableProfile, PlayerSkinRenderCache.RenderInfo> defaults = this.defaultSkinCache;
		cir.setReturnValue(() -> {
			PlayerSkinRenderCache.RenderInfo latest = ClientSkullSkinBridge.cachedRenderInfo(self, profile);
			return latest != null ? latest : defaults.getUnchecked(profile);
		});
	}

	@Inject(method = "createLookup", at = @At("RETURN"), cancellable = true)
	private void bcsfurnishings$createLookupHotSwap(
			ResolvableProfile profile,
			CallbackInfoReturnable<Supplier<PlayerSkinRenderCache.RenderInfo>> cir
	) {
		if (cir.isCancelled()) {
			return;
		}
		PlayerSkinRenderCache self = (PlayerSkinRenderCache) (Object) this;
		Supplier<PlayerSkinRenderCache.RenderInfo> vanilla = cir.getReturnValue();
		if (vanilla == null) {
			return;
		}
		cir.setReturnValue(() -> {
			PlayerSkinRenderCache.RenderInfo latest = ClientSkullSkinBridge.cachedRenderInfo(self, profile);
			return latest != null ? latest : vanilla.get();
		});
	}
}
