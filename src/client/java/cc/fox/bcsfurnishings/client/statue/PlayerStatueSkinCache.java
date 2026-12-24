package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.client.fashion.FashionSkinComposer;
import cc.fox.bcsfurnishings.client.profile.ClientSkinCache;
import cc.fox.bcsfurnishings.fashion.FashionCatalog;
import cc.fox.bcsfurnishings.fashion.FashionEntry;
import cc.fox.bcsfurnishings.fashion.FashionKind;
import cc.fox.bcsfurnishings.profile.PlayerProfiles;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlock;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlockEntity;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlockItem;
import cc.fox.bcsfurnishings.statue.PlayerStatueComponents;
import cc.fox.bcsfurnishings.statue.StatueDyes;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

public final class PlayerStatueSkinCache {
	public static final Identifier TEMPLATE = Identifier.fromNamespaceAndPath(
			BcsFurnishings.MOD_ID, "textures/block/player_statue.png");
	private static final Identifier STEVE = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/player/wide/steve.png");
	private static final Identifier ALEX = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/player/slim/alex.png");
	private static final EquipmentSlot[] FASHION_SLOTS = {
			EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
	};
	private static final int MAX_ENTRIES = 256;
	private static final Map<Identifier, Long> FAILED_UNTIL = new HashMap<>();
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

	public static Identifier defaultSkin(boolean slim) {
		return slim ? ALEX : STEVE;
	}

	public static Identifier textureFor(PlayerStatueBlockEntity blockEntity) {
		boolean slim = blockEntity.getBlockState().getBlock() instanceof PlayerStatueBlock statue && statue.isSlim();
		Identifier baseTexture = textureFor(blockEntity.getProfile(), blockEntity.getDyes(), slim);
		ItemStack[] pieces = fashionPieces(blockEntity);
		if (pieces.length == 0) {
			return baseTexture;
		}
		String key = fashionKey(slim, baseTexture, pieces);
		CacheEntry cached = CACHE.get(key);
		if (cached != null) {
			return cached.id();
		}
		if (isFailedCooldown(baseTexture)) {
			return baseTexture;
		}
		NativeImage baked = FashionSkinComposer.bake(baseTexture, pieces, slim);
		if (baked == null) {
			markFailed(baseTexture);
			return baseTexture;
		}
		return register(key, baked);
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
			return vanillaOrDyed(defaultSkin(slim), dyes);
		}
		Identifier cached = ClientSkinCache.resolveTextureId(profile);
		if (cached != null) {
			if (dyes.isOriginalRgb()) {
				return cached;
			}
			String key = "cached:" + cached + "|" + dyeKey(dyes);
			return bakeAndCache(key, cached, dyes, defaultSkin(slim));
		}
		PlayerSkin skin = skinOf(profile);
		if (skin != null) {
			if (dyes.isOriginalRgb()) {
				return skin.body().texturePath();
			}
			return bakeAndCache(skin.body().id() + "|" + dyeKey(dyes), skin.body(), dyes, defaultSkin(slim));
		}
		return vanillaOrDyed(defaultSkin(slim), dyes);
	}

	public static void invalidateTexture(Identifier textureId) {
		FAILED_UNTIL.remove(textureId);
		String dyedPrefix = "cached:" + textureId + "|";
		String fashionWide = "fashion|WIDE|" + textureId + "|";
		String fashionSlim = "fashion|SLIM|" + textureId + "|";
		List<Identifier> derived = new ArrayList<>();
		Iterator<Map.Entry<String, CacheEntry>> iterator = CACHE.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<String, CacheEntry> entry = iterator.next();
			String key = entry.getKey();
			if (key.startsWith(dyedPrefix)) {
				derived.add(entry.getValue().id());
				PENDING_CLOSE.add(entry.getValue());
				iterator.remove();
			} else if (key.startsWith(fashionWide) || key.startsWith(fashionSlim)) {
				PENDING_CLOSE.add(entry.getValue());
				iterator.remove();
			}
		}
		if (derived.isEmpty()) {
			return;
		}
		iterator = CACHE.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<String, CacheEntry> entry = iterator.next();
			String key = entry.getKey();
			if (!key.startsWith("fashion|")) {
				continue;
			}
			for (Identifier gpu : derived) {
				if (key.startsWith("fashion|WIDE|" + gpu + "|") || key.startsWith("fashion|SLIM|" + gpu + "|")) {
					PENDING_CLOSE.add(entry.getValue());
					iterator.remove();
					break;
				}
			}
		}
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
		FAILED_UNTIL.clear();
		tick();
	}

	private static ItemStack[] fashionPieces(PlayerStatueBlockEntity blockEntity) {
		ItemStack[] ordered = new ItemStack[FASHION_SLOTS.length];
		int count = 0;
		for (int i = 0; i < FASHION_SLOTS.length; i++) {
			ItemStack stack = blockEntity.getEquipment(FASHION_SLOTS[i]);
			FashionEntry entry = FashionCatalog.of(stack);
			if (entry != null && entry.kind() == FashionKind.TEXTURE) {
				ordered[i] = stack;
				count++;
			} else {
				ordered[i] = ItemStack.EMPTY;
			}
		}
		return count == 0 ? new ItemStack[0] : ordered;
	}

	private static String fashionKey(boolean slim, Identifier baseTexture, ItemStack[] pieces) {
		StringBuilder builder = new StringBuilder("fashion|");
		builder.append(slim ? "SLIM" : "WIDE").append('|').append(baseTexture);
		for (ItemStack piece : pieces) {
			builder.append('|');
			if (piece == null || piece.isEmpty()) {
				builder.append("empty");
			} else {
				builder.append(BuiltInRegistries.ITEM.getKey(piece.getItem()));
			}
		}
		return builder.toString();
	}

	private static Identifier vanillaOrDyed(Identifier vanilla, StatueDyes dyes) {
		if (dyes.isOriginalRgb()) {
			return vanilla;
		}
		return bakeAndCache("vanilla:" + vanilla + "|" + dyeKey(dyes), vanilla, dyes, vanilla);
	}

	private static Identifier bakeAndCache(String key, Identifier vanilla, StatueDyes dyes, Identifier fallback) {
		CacheEntry cached = CACHE.get(key);
		if (cached != null) {
			return cached.id();
		}
		if (isFailedCooldown(vanilla)) {
			return fallback;
		}
		NativeImage baked = PlayerStatueSkinComposer.bake(vanilla, dyes);
		if (baked == null) {
			markFailed(vanilla);
			return fallback;
		}
		return register(key, baked);
	}

	private static Identifier bakeAndCache(String key, ClientAsset.Texture body, StatueDyes dyes, Identifier fallback) {
		CacheEntry cached = CACHE.get(key);
		if (cached != null) {
			return cached.id();
		}
		Identifier skinId = body.texturePath();
		if (isFailedCooldown(skinId)) {
			return fallback;
		}
		NativeImage baked = PlayerStatueSkinComposer.bake(body, dyes);
		if (baked == null) {
			markFailed(skinId);
			return fallback;
		}
		return register(key, baked);
	}

	private static boolean isFailedCooldown(Identifier textureId) {
		Long until = FAILED_UNTIL.get(textureId);
		if (until == null) {
			return false;
		}
		if (Util.getMillis() < until) {
			return true;
		}
		FAILED_UNTIL.remove(textureId);
		return false;
	}

	private static void markFailed(Identifier textureId) {
		FAILED_UNTIL.put(textureId, Util.getMillis() + 10_000L);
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
		return dyes.cacheKey();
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
