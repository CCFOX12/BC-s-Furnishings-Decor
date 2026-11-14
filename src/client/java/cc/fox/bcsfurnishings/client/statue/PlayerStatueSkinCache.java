package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlockEntity;
import cc.fox.bcsfurnishings.statue.StatueDyes;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;

public final class PlayerStatueSkinCache {
	public static final Identifier TEMPLATE = Identifier.fromNamespaceAndPath(
			BcsFurnishings.MOD_ID, "textures/block/player_statue.png");
	private static final int MAX_ENTRIES = 48;
	private static long nextTextureId;
	private static final Map<String, CacheEntry> CACHE = new LinkedHashMap<>(64, 0.75F, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
			if (size() <= MAX_ENTRIES) {
				return false;
			}
			eldest.getValue().close();
			return true;
		}
	};

	private PlayerStatueSkinCache() {
	}

	public static Identifier textureFor(PlayerStatueBlockEntity blockEntity) {
		ResolvableProfile profile = blockEntity.getProfile();
		StatueDyes dyes = blockEntity.getDyes();
		PlayerSkin skin = skinOf(profile);
		if (skin == null) {
			return TEMPLATE;
		}
		String key = skin.body().id() + "|" + dyes.red() + dyes.yellow() + dyes.blue();
		CacheEntry cached = CACHE.get(key);
		if (cached != null) {
			return cached.id();
		}
		NativeImage baked = PlayerStatueSkinComposer.bake(skin.body(), dyes);
		if (baked == null) {
			return TEMPLATE;
		}
		ClientAsset.ResourceTexture asset = new ClientAsset.ResourceTexture(
				BcsFurnishings.id("statue_baked/" + Long.toUnsignedString(nextTextureId++)));
		Identifier gpuId = asset.texturePath();
		DynamicTexture texture = new DynamicTexture(() -> "bcs statue " + gpuId.getPath(), baked);
		Minecraft.getInstance().getTextureManager().register(gpuId, texture);
		cached = new CacheEntry(gpuId, texture);
		CACHE.put(key, cached);
		return gpuId;
	}

	public static void clear() {
		for (CacheEntry entry : CACHE.values()) {
			entry.close();
		}
		CACHE.clear();
	}

	private static PlayerSkin skinOf(ResolvableProfile profile) {
		if (profile == null) {
			return DefaultPlayerSkin.getDefaultSkin();
		}
		GameProfile gameProfile = profile.partialProfile();
		return Minecraft.getInstance().getSkinManager().createLookup(gameProfile, true).get();
	}

	private record CacheEntry(Identifier id, DynamicTexture texture) {
		private void close() {
			Minecraft.getInstance().getTextureManager().release(this.id);
		}
	}
}
