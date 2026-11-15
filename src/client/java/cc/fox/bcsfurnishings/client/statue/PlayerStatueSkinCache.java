package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.client.profile.ClientSkinCache;
import cc.fox.bcsfurnishings.profile.PlayerProfiles;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlock;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlockEntity;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlockItem;
import cc.fox.bcsfurnishings.statue.PlayerStatueComponents;
import cc.fox.bcsfurnishings.statue.StatueDyes;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

public final class PlayerStatueSkinCache {
	public static final Identifier TEMPLATE = Identifier.fromNamespaceAndPath(
			BcsFurnishings.MOD_ID, "textures/block/player_statue.png");
	private static final Identifier STEVE = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/player/wide/steve.png");
	private static final Identifier ALEX = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/player/slim/alex.png");
	private static final int MAX_ENTRIES = 256;
	private static long nextTextureId;
	private static final List<CacheEntry> PENDING_CLOSE = new ArrayList<>();
	private static final Map<String, CacheEntry> CACHE = new LinkedHashMap<>(64, 0.75F, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
			if (size() <= MAX_ENTRIES) {
				return false;
			}
			PENDING_CLOSE.add(eldest.getValue());
			return true;
		}
	};

	private PlayerStatueSkinCache() {
	}

	public static Identifier textureFor(PlayerStatueBlockEntity blockEntity) {
		boolean slim = blockEntity.getBlockState().getBlock() instanceof PlayerStatueBlock statue && statue.isSlim();
		return textureFor(blockEntity.getProfile(), blockEntity.getDyes(), slim);
	}

	public static Identifier textureFor(ItemStack stack) {
		boolean slim = stack.getItem() instanceof PlayerStatueBlockItem item && item.isSlim();
		return textureFor(
				stack.get(DataComponents.PROFILE),
				stack.getOrDefault(PlayerStatueComponents.DYES, StatueDyes.NONE),
				slim
		);
	}

	public static Identifier textureFor(@Nullable ResolvableProfile profile, StatueDyes dyes, boolean slim) {
		if (profile == null) {
			Identifier vanilla = slim ? ALEX : STEVE;
			if (dyes.all()) {
				return vanilla;
			}
			return bakeAndCache("vanilla:" + vanilla + "|" + dyeKey(dyes), vanilla, dyes);
		}
		Identifier cached = ClientSkinCache.textureId(profile.partialProfile().id());
		if (cached != null) {
			if (dyes.all()) {
				return cached;
			}
			return bakeAndCache("cached:" + profile.partialProfile().id() + "|" + dyeKey(dyes), cached, dyes);
		}
		PlayerSkin skin = skinOf(profile);
		if (skin == null) {
			return TEMPLATE;
		}
		if (dyes.all()) {
			return skin.body().texturePath();
		}
		return bakeAndCache(skin.body().id() + "|" + dyeKey(dyes), skin.body(), dyes);
	}

	public static void tick() {
		if (PENDING_CLOSE.isEmpty()) {
			return;
		}
		for (CacheEntry entry : PENDING_CLOSE) {
			entry.close();
		}
		PENDING_CLOSE.clear();
	}

	public static void clear() {
		for (CacheEntry entry : CACHE.values()) {
			entry.close();
		}
		CACHE.clear();
		tick();
	}

	private static Identifier bakeAndCache(String key, Identifier vanilla, StatueDyes dyes) {
		CacheEntry cached = CACHE.get(key);
		if (cached != null) {
			return cached.id();
		}
		NativeImage baked = PlayerStatueSkinComposer.bake(vanilla, dyes);
		if (baked == null) {
			CACHE.put(key, new CacheEntry(TEMPLATE, null));
			return TEMPLATE;
		}
		return register(key, baked);
	}

	private static Identifier bakeAndCache(String key, ClientAsset.Texture body, StatueDyes dyes) {
		CacheEntry cached = CACHE.get(key);
		if (cached != null) {
			return cached.id();
		}
		NativeImage baked = PlayerStatueSkinComposer.bake(body, dyes);
		if (baked == null) {
			CACHE.put(key, new CacheEntry(TEMPLATE, null));
			return TEMPLATE;
		}
		return register(key, baked);
	}

	private static Identifier register(String key, NativeImage baked) {
		ClientAsset.ResourceTexture asset = new ClientAsset.ResourceTexture(
				BcsFurnishings.id("statue_baked/" + Long.toUnsignedString(nextTextureId++)));
		Identifier gpuId = asset.texturePath();
		DynamicTexture texture = new DynamicTexture(() -> "bcs statue " + gpuId.getPath(), baked);
		Minecraft.getInstance().getTextureManager().register(gpuId, texture);
		CACHE.put(key, new CacheEntry(gpuId, texture));
		return gpuId;
	}

	private static String dyeKey(StatueDyes dyes) {
		return dyes.red() + "|" + dyes.green() + "|" + dyes.blue();
	}

	private static @Nullable PlayerSkin skinOf(ResolvableProfile profile) {
		GameProfile gameProfile = profileForLookup(profile);
		PlayerSkin skin = Minecraft.getInstance().getSkinManager().createLookup(gameProfile, true).get();
		if (skin == null || isPlaceholder(skin)) {
			return null;
		}
		return skin;
	}

	private static GameProfile profileForLookup(ResolvableProfile profile) {
		GameProfile partial = profile.partialProfile();
		if (PlayerProfiles.hasTextures(partial)) {
			return partial;
		}
		PlayerInfo info = tabListInfo(partial, profile.name().orElse(partial.name()));
		if (info != null && PlayerProfiles.hasTextures(info.getProfile())) {
			return info.getProfile();
		}
		return partial;
	}

	private static @Nullable PlayerInfo tabListInfo(GameProfile partial, @Nullable String name) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection == null) {
			return null;
		}
		PlayerInfo info = connection.getPlayerInfo(partial.id());
		if (info == null) {
			info = connection.getSeenPlayers().get(partial.id());
		}
		if (info == null && name != null && !name.isEmpty()) {
			info = connection.getPlayerInfoIgnoreCase(name);
		}
		return info;
	}

	private static boolean isPlaceholder(PlayerSkin skin) {
		Identifier path = skin.body().texturePath();
		return "minecraft".equals(path.getNamespace()) && path.getPath().startsWith("textures/entity/player/");
	}

	private record CacheEntry(Identifier id, @Nullable DynamicTexture texture) {
		private void close() {
			if (this.texture != null) {
				Minecraft.getInstance().getTextureManager().release(this.id);
			}
		}
	}
}
