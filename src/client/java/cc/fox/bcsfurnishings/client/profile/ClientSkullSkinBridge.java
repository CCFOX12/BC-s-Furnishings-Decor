package cc.fox.bcsfurnishings.client.profile;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

/**
 * Builds {@link PlayerSkinRenderCache.RenderInfo} from the server-synced PNG
 * cache so inventory / world player heads skip Mojang HTTP. Lives outside the
 * mixin so {@code cache.new RenderInfo(...)} is not remapped from mixin bytecode.
 */
public final class ClientSkullSkinBridge {
	private static volatile @Nullable PlayerSkinRenderCache lastCache;
	private static final Map<Identifier, PlayerSkinRenderCache.RenderInfo> CACHE = new ConcurrentHashMap<>();

	private ClientSkullSkinBridge() {
	}

	public static void clear() {
		CACHE.clear();
	}

	public static void invalidateTexture(Identifier textureId) {
		CACHE.remove(textureId);
	}

	public static @Nullable PlayerSkinRenderCache.RenderInfo cachedRenderInfo(
			PlayerSkinRenderCache cache,
			@Nullable ResolvableProfile profile
	) {
		if (profile == null) {
			return null;
		}
		if (cache != lastCache) {
			CACHE.clear();
			lastCache = cache;
		}
		PlayerSkin skin = ClientSkinCache.resolvePlayerSkin(profile);
		if (skin == null) {
			return null;
		}
		if (profile.skinPatch().equals(PlayerSkin.Patch.EMPTY)) {
			Identifier texPath = skin.body().texturePath();
			return CACHE.computeIfAbsent(
					texPath,
					ignored -> cache.new RenderInfo(profile.partialProfile(), skin, PlayerSkin.Patch.EMPTY)
			);
		}
		return cache.new RenderInfo(profile.partialProfile(), skin, profile.skinPatch());
	}
}
