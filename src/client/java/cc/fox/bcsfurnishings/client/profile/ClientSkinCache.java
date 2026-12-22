package cc.fox.bcsfurnishings.client.profile;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.client.statue.PlayerStatueSkinCache;
import cc.fox.bcsfurnishings.profile.CachedSkinPayload;
import cc.fox.bcsfurnishings.profile.PlayerProfiles;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

public final class ClientSkinCache {
	private static final int MAX_TEXTURE_ENTRIES = 256;
	private static final int MAX_SKIN_KEY_DECODE_CACHE = 512;
	private static final Map<String, TextureEntry> BY_SKIN_KEY = new LinkedHashMap<>(64, 0.75F, true);
	private static final Map<UUID, LatestEntry> LATEST_BY_ID = new ConcurrentHashMap<>();
	private static final Map<String, UUID> BY_NAME = new ConcurrentHashMap<>();
	private static final Map<String, String> DECODED_SKIN_KEYS = Collections.synchronizedMap(
			new LinkedHashMap<String, String>(128, 0.75F, true) {
				@Override
				protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
					return size() > MAX_SKIN_KEY_DECODE_CACHE;
				}
			}
	);
	private static final List<TextureEntry> PENDING_CLOSE = new ArrayList<>();
	private static long nextUploadSeq;

	private ClientSkinCache() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(CachedSkinPayload.TYPE, (payload, context) ->
				context.client().execute(() -> accept(payload)));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
				client.execute(ClientSkinCache::clear));
		ClientTickEvents.END_CLIENT_TICK.register(client -> ClientSkinCache.tick());
	}

	public static @Nullable Identifier textureId(UUID id) {
		LatestEntry latest = LATEST_BY_ID.get(id);
		return latest == null ? null : latest.texture().textureId;
	}

	public static @Nullable PlayerSkin playerSkin(UUID id) {
		LatestEntry latest = LATEST_BY_ID.get(id);
		if (latest == null) {
			return null;
		}
		return latest.slim() ? latest.texture().slimSkin : latest.texture().wideSkin;
	}

	public static @Nullable UUID idByName(@Nullable String name) {
		if (name == null || name.isEmpty()) {
			return null;
		}
		return BY_NAME.get(name.toLowerCase(Locale.ROOT));
	}

	public static @Nullable Identifier textureIdByName(@Nullable String name) {
		UUID id = idByName(name);
		return id == null ? null : textureId(id);
	}

	public static @Nullable PlayerSkin playerSkinByName(@Nullable String name) {
		UUID id = idByName(name);
		return id == null ? null : playerSkin(id);
	}

	public static String skinKeyOf(@Nullable GameProfile profile) {
		if (profile == null) {
			return "";
		}
		Collection<Property> properties = profile.properties().get("textures");
		if (properties == null || properties.isEmpty()) {
			return "";
		}
		Property textures = properties.iterator().next();
		String value = textures == null ? null : textures.value();
		if (value == null || value.isEmpty()) {
			return "";
		}
		String cached = DECODED_SKIN_KEYS.get(value);
		if (cached != null) {
			return cached;
		}
		String key = decodeSkinKey(value);
		DECODED_SKIN_KEYS.put(value, key);
		return key;
	}

	public static @Nullable Identifier resolveTextureId(@Nullable ResolvableProfile profile) {
		TextureEntry tex = resolveTexture(profile);
		return tex == null ? null : tex.textureId;
	}

	public static @Nullable PlayerSkin resolvePlayerSkin(@Nullable ResolvableProfile profile) {
		if (profile == null) {
			return null;
		}
		GameProfile partial = profile.partialProfile();
		if (PlayerProfiles.hasTextures(partial)) {
			TextureEntry tex = textureBySkinKey(skinKeyOf(partial));
			return tex == null ? null : tex.wideSkin;
		}
		LatestEntry latest = latestForUnsigned(profile, partial);
		if (latest == null) {
			return null;
		}
		return latest.slim() ? latest.texture().slimSkin : latest.texture().wideSkin;
	}

	public static void tick() {
		if (PENDING_CLOSE.isEmpty()) {
			return;
		}
		for (TextureEntry entry : PENDING_CLOSE) {
			entry.close();
		}
		PENDING_CLOSE.clear();
	}

	public static void reload() {
		tick();
		for (TextureEntry entry : uniqueTextures()) {
			entry.close();
			entry.upload();
		}
		ClientSkullSkinBridge.clear();
	}

	public static void clear() {
		tick();
		for (TextureEntry entry : uniqueTextures()) {
			entry.close();
		}
		BY_SKIN_KEY.clear();
		LATEST_BY_ID.clear();
		BY_NAME.clear();
		DECODED_SKIN_KEYS.clear();
		PlayerStatueSkinCache.clear();
		ClientSkullSkinBridge.clear();
	}

	private static @Nullable TextureEntry resolveTexture(@Nullable ResolvableProfile profile) {
		if (profile == null) {
			return null;
		}
		GameProfile partial = profile.partialProfile();
		if (PlayerProfiles.hasTextures(partial)) {
			return textureBySkinKey(skinKeyOf(partial));
		}
		LatestEntry latest = latestForUnsigned(profile, partial);
		return latest == null ? null : latest.texture();
	}

	private static @Nullable TextureEntry textureBySkinKey(String key) {
		if (key == null || key.isEmpty()) {
			return null;
		}
		return BY_SKIN_KEY.get(key);
	}

	private static @Nullable LatestEntry latestForUnsigned(ResolvableProfile profile, GameProfile partial) {
		LatestEntry latest = LATEST_BY_ID.get(partial.id());
		if (latest != null) {
			return latest;
		}
		String name = profile.name().orElse(partial.name());
		UUID id = idByName(name);
		return id == null ? null : LATEST_BY_ID.get(id);
	}

	private static void accept(CachedSkinPayload payload) {
		if (payload.png().length == 0 || payload.skinKey() == null || payload.skinKey().isEmpty()) {
			return;
		}
		String skinKey = payload.skinKey();
		TextureEntry tex = BY_SKIN_KEY.get(skinKey);
		TextureEntry replacedTex = null;
		if (tex == null || !Arrays.equals(tex.png, payload.png())) {
			NativeImage image;
			try {
				image = NativeImage.read(payload.png());
			} catch (IOException exception) {
				BcsFurnishings.LOGGER.debug("Could not decode cached skin {}", payload.id(), exception);
				return;
			}
			tex = new TextureEntry(skinKey, payload.png(), nextUploadSeq++);
			tex.upload(image);
			replacedTex = BY_SKIN_KEY.put(skinKey, tex);
		}
		LatestEntry existing = LATEST_BY_ID.get(payload.id());
		String resolvedName = StringUtil.isValidPlayerName(payload.name())
				? payload.name()
				: (existing != null ? existing.name() : "");
		LatestEntry previous = LATEST_BY_ID.put(
				payload.id(),
				new LatestEntry(payload.id(), resolvedName, payload.slim(), tex)
		);
		if (previous != null && !previous.name().isEmpty() && !previous.name().equals(resolvedName)) {
			BY_NAME.remove(previous.name().toLowerCase(Locale.ROOT), payload.id());
		}
		if (StringUtil.isValidPlayerName(resolvedName)) {
			BY_NAME.put(resolvedName.toLowerCase(Locale.ROOT), payload.id());
		}
		if (replacedTex != null && replacedTex != tex) {
			retireIfUnreferenced(replacedTex);
		}
		if (previous != null && previous.texture() != tex) {
			retireIfUnreferenced(previous.texture());
		}
		evictUnusedTextures();
	}

	private static void evictUnusedTextures() {
		if (BY_SKIN_KEY.size() <= MAX_TEXTURE_ENTRIES) {
			return;
		}
		Iterator<Map.Entry<String, TextureEntry>> iterator = BY_SKIN_KEY.entrySet().iterator();
		while (BY_SKIN_KEY.size() > MAX_TEXTURE_ENTRIES && iterator.hasNext()) {
			Map.Entry<String, TextureEntry> mapping = iterator.next();
			if (referencedByLatest(mapping.getValue())) {
				continue;
			}
			iterator.remove();
			retireIfUnreferenced(mapping.getValue());
		}
	}

	private static void retireIfUnreferenced(TextureEntry entry) {
		if (entry == null) {
			return;
		}
		if (BY_SKIN_KEY.get(entry.skinKey) == entry) {
			return;
		}
		if (referencedByLatest(entry)) {
			return;
		}
		PENDING_CLOSE.add(entry);
		PlayerStatueSkinCache.invalidateTexture(entry.textureId);
		ClientSkullSkinBridge.invalidateTexture(entry.textureId);
	}

	private static boolean referencedByLatest(TextureEntry entry) {
		for (LatestEntry latest : LATEST_BY_ID.values()) {
			if (latest.texture() == entry) {
				return true;
			}
		}
		return false;
	}

	private static Set<TextureEntry> uniqueTextures() {
		Set<TextureEntry> unique = Collections.newSetFromMap(new IdentityHashMap<>());
		unique.addAll(BY_SKIN_KEY.values());
		for (LatestEntry latest : LATEST_BY_ID.values()) {
			unique.add(latest.texture());
		}
		return unique;
	}

	private static String decodeSkinKey(String value) {
		try {
			byte[] decoded = Base64.getDecoder().decode(value);
			JsonObject root = JsonParser.parseString(new String(decoded, StandardCharsets.UTF_8)).getAsJsonObject();
			JsonObject texturesJson = root.getAsJsonObject("textures");
			if (texturesJson == null || !texturesJson.has("SKIN")) {
				return "";
			}
			JsonObject skin = texturesJson.getAsJsonObject("SKIN");
			String rawUrl = skin.has("url") ? skin.get("url").getAsString() : "";
			if (rawUrl == null || rawUrl.isEmpty()) {
				return "";
			}
			URI uri = URI.create(rawUrl);
			if (!allowedTextureHost(uri) || uri.getPath() == null || uri.getPath().isEmpty()) {
				return "";
			}
			return uri.getPath();
		} catch (RuntimeException ignored) {
			return "";
		}
	}

	private static boolean allowedTextureHost(URI uri) {
		String host = uri.getHost();
		String scheme = uri.getScheme();
		String path = uri.getPath();
		return host != null
				&& host.equalsIgnoreCase("textures.minecraft.net")
				&& ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))
				&& path != null
				&& path.startsWith("/texture/");
	}

	private record LatestEntry(UUID id, String name, boolean slim, TextureEntry texture) {
	}

	private static final class TextureEntry {
		private final String skinKey;
		private final byte[] png;
		private final Identifier textureId;
		private final ClientAsset.ResourceTexture body;
		private @Nullable DynamicTexture texture;
		private @Nullable PlayerSkin wideSkin;
		private @Nullable PlayerSkin slimSkin;

		private TextureEntry(String skinKey, byte[] png, long seq) {
			this.skinKey = skinKey;
			this.png = png;
			this.body = new ClientAsset.ResourceTexture(
					BcsFurnishings.id("cached_skins/" + Long.toUnsignedString(seq)));
			this.textureId = this.body.texturePath();
		}

		private void upload(NativeImage image) {
			this.texture = new DynamicTexture(() -> "bcs cached skin " + this.skinKey, image);
			Minecraft.getInstance().getTextureManager().register(this.textureId, this.texture);
			this.wideSkin = PlayerSkin.insecure(this.body, this.body, this.body, PlayerModelType.WIDE);
			this.slimSkin = PlayerSkin.insecure(this.body, this.body, this.body, PlayerModelType.SLIM);
		}

		private void upload() {
			try {
				upload(NativeImage.read(this.png));
			} catch (IOException exception) {
				BcsFurnishings.LOGGER.debug("Could not decode cached skin {}", this.skinKey, exception);
				this.texture = null;
				this.wideSkin = null;
				this.slimSkin = null;
			}
		}

		private void close() {
			if (this.texture != null) {
				Minecraft.getInstance().getTextureManager().release(this.textureId);
				this.texture = null;
			}
			this.wideSkin = null;
			this.slimSkin = null;
		}
	}
}
