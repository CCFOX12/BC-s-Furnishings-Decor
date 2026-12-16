package cc.fox.bcsfurnishings.profile;

import cc.fox.bcsfurnishings.BcsFurnishings;
import com.google.common.collect.ArrayListMultimap;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.exceptions.MinecraftClientHttpException;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.UserWhiteListEntry;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/**
 * Disk cache under {@code config/bcs_furnishings/skins/}. Each recorded player
 * is {@code <uuid>.png} plus {@code <uuid>.json} (name + textures property).
 */
public final class PlayerSkinStore {
	private static final int MAX_PNG_BYTES = CachedSkinPayload.MAX_PNG_BYTES;
	private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
	private static final HttpClient HTTP = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(5))
			.followRedirects(HttpClient.Redirect.NEVER)
			.build();
	private static final Map<UUID, Entry> BY_ID = new ConcurrentHashMap<>();
	private static final Map<String, UUID> BY_NAME = new ConcurrentHashMap<>();
	private static final Set<String> PNG_ATTEMPTED = ConcurrentHashMap.newKeySet();
	private static final long SESSION_COOLDOWN_MS = Duration.ofMinutes(5).toMillis();
	private static volatile long sessionBlockedUntil;
	private static volatile @Nullable Path folder;
	private static volatile @Nullable MinecraftServer server;

	private PlayerSkinStore() {
	}

	public static void bind(MinecraftServer minecraftServer) {
		server = minecraftServer;
		Path dir = minecraftServer.getServerDirectory()
				.resolve("config")
				.resolve(BcsFurnishings.MOD_ID)
				.resolve("skins");
		try {
			Files.createDirectories(dir);
		} catch (IOException exception) {
			BcsFurnishings.LOGGER.warn("Could not create skin cache {}", dir, exception);
			folder = null;
			return;
		}
		folder = dir;
		BY_ID.clear();
		BY_NAME.clear();
		PNG_ATTEMPTED.clear();
		sessionBlockedUntil = 0L;
		loadAll(dir);
		BcsFurnishings.LOGGER.info("Loaded {} cached player skins from {}", BY_ID.size(), dir);
	}

	public static void unbind() {
		server = null;
		folder = null;
		BY_ID.clear();
		BY_NAME.clear();
		PNG_ATTEMPTED.clear();
		sessionBlockedUntil = 0L;
	}

	public static boolean sessionOpen() {
		return System.currentTimeMillis() >= sessionBlockedUntil;
	}

	public static boolean noteSessionFailure(@Nullable Throwable throwable) {
		MinecraftClientHttpException http = httpException(throwable);
		if (http != null && http.getStatus() == 429) {
			sessionBlockedUntil = Math.max(sessionBlockedUntil, System.currentTimeMillis() + SESSION_COOLDOWN_MS);
			return true;
		}
		if (throwable != null && String.valueOf(throwable.getMessage()).contains("429")) {
			sessionBlockedUntil = Math.max(sessionBlockedUntil, System.currentTimeMillis() + SESSION_COOLDOWN_MS);
			return true;
		}
		return false;
	}

	public static @Nullable GameProfile profile(UUID id) {
		Entry entry = BY_ID.get(id);
		return entry == null ? null : entry.profile();
	}

	public static @Nullable GameProfile profileByName(String name) {
		if (!StringUtil.isValidPlayerName(name)) {
			return null;
		}
		UUID id = BY_NAME.get(name.toLowerCase(Locale.ROOT));
		return id == null ? null : profile(id);
	}

	public static void remember(GameProfile profile) {
		if (!PlayerProfiles.hasTextures(profile)) {
			return;
		}
		MinecraftServer minecraftServer = server;
		Util.backgroundExecutor().execute(() -> {
			Stored stored = storeBlocking(profile);
			if (stored != null && stored.freshPng && minecraftServer != null) {
				minecraftServer.execute(() -> broadcast(minecraftServer, stored.entry));
			}
		});
	}

	public static void sendAll(ServerPlayer player) {
		for (Entry entry : BY_ID.values()) {
			if (entry.png.length > 0) {
				ServerPlayNetworking.send(player, entry.payload());
			}
		}
	}

	public static void preloadWhitelist(MinecraftServer minecraftServer) {
		Collection<UserWhiteListEntry> entries = minecraftServer.getPlayerList().getWhiteList().getEntries();
		if (entries.isEmpty()) {
			if (minecraftServer.isDedicatedServer()) {
				BcsFurnishings.LOGGER.info("Whitelist is empty; skipping skin preload");
			}
			return;
		}
		int ok = 0;
		int skipped = 0;
		int failed = 0;
		int deferred = 0;
		List<UserWhiteListEntry> list = new ArrayList<>(entries);
		for (int i = 0; i < list.size(); i++) {
			if (!sessionOpen()) {
				deferred = list.size() - i;
				break;
			}
			UserWhiteListEntry entry = list.get(i);
			NameAndId named = entry.getUser();
			if (named == null) {
				failed++;
				continue;
			}
			if (hasPng(named.id()) || hasPngByName(named.name())) {
				skipped++;
				continue;
			}
			GameProfile fetched = fetchProfile(minecraftServer, named);
			Stored stored = fetched == null ? null : storeBlocking(fetched);
			if (stored == null) {
				if (!sessionOpen()) {
					deferred = list.size() - i;
					break;
				}
				failed++;
				continue;
			}
			ok++;
			try {
				Thread.sleep(2000L);
			} catch (InterruptedException interrupted) {
				Thread.currentThread().interrupt();
				break;
			}
		}
		int loaded = ok;
		int already = skipped;
		int missing = failed;
		int waiting = deferred;
		minecraftServer.execute(() -> {
			if (waiting > 0) {
				BcsFurnishings.LOGGER.info(
						"Whitelist skin preload: {} fetched, {} already cached, {} failed, {} deferred (session 429)",
						loaded, already, missing, waiting
				);
			} else {
				BcsFurnishings.LOGGER.info(
						"Whitelist skin preload: {} fetched, {} already cached, {} failed",
						loaded, already, missing
				);
			}
			for (ServerPlayer player : minecraftServer.getPlayerList().getPlayers()) {
				sendAll(player);
			}
		});
	}

	public static void preloadNames(MinecraftServer minecraftServer, Collection<String> names) {
		List<String> unique = new ArrayList<>();
		Set<String> seen = ConcurrentHashMap.newKeySet();
		for (String name : names) {
			if (!StringUtil.isValidPlayerName(name)) {
				continue;
			}
			if (seen.add(name.toLowerCase(Locale.ROOT))) {
				unique.add(name);
			}
		}
		int ok = 0;
		int skipped = 0;
		int failed = 0;
		int deferred = 0;
		for (int i = 0; i < unique.size(); i++) {
			if (!sessionOpen()) {
				deferred = unique.size() - i;
				break;
			}
			String name = unique.get(i);
			if (hasPngByName(name)) {
				skipped++;
				continue;
			}
			GameProfile fetched = fetchByName(minecraftServer, name);
			Stored stored = fetched == null ? null : storeBlocking(fetched);
			if (stored == null) {
				if (!sessionOpen()) {
					deferred = unique.size() - i;
					break;
				}
				failed++;
				continue;
			}
			ok++;
			try {
				Thread.sleep(2000L);
			} catch (InterruptedException interrupted) {
				Thread.currentThread().interrupt();
				break;
			}
		}
		int loaded = ok;
		int already = skipped;
		int missing = failed;
		int waiting = deferred;
		minecraftServer.execute(() -> {
			if (waiting > 0) {
				BcsFurnishings.LOGGER.info(
						"Ball-head skin preload: {} fetched, {} already cached, {} failed, {} deferred (session 429)",
						loaded, already, missing, waiting
				);
			} else {
				BcsFurnishings.LOGGER.info(
						"Ball-head skin preload: {} fetched, {} already cached, {} failed",
						loaded, already, missing
				);
			}
			for (ServerPlayer player : minecraftServer.getPlayerList().getPlayers()) {
				sendAll(player);
			}
		});
	}

	private static boolean hasPng(UUID id) {
		Entry entry = BY_ID.get(id);
		return entry != null && entry.png.length > 0;
	}

	private static boolean hasPngByName(String name) {
		if (!StringUtil.isValidPlayerName(name)) {
			return false;
		}
		UUID id = BY_NAME.get(name.toLowerCase(Locale.ROOT));
		return id != null && hasPng(id);
	}

	private static @Nullable GameProfile fetchByName(MinecraftServer minecraftServer, String name) {
		if (!sessionOpen() || !StringUtil.isValidPlayerName(name)) {
			return null;
		}
		try {
			Optional<GameProfile> byName = minecraftServer.services().profileResolver().fetchByName(name);
			if (byName.isPresent() && PlayerProfiles.hasTextures(byName.get())) {
				return byName.get();
			}
		} catch (RuntimeException exception) {
			if (noteSessionFailure(exception)) {
				BcsFurnishings.LOGGER.info(
						"Mojang session rate-limited while preloading {}; remaining names wait until those players join",
						name
				);
			} else {
				BcsFurnishings.LOGGER.debug("Named skin fetch failed for {}", name, exception);
			}
		}
		return null;
	}

	private static @Nullable GameProfile fetchProfile(MinecraftServer minecraftServer, NameAndId named) {
		if (!sessionOpen()) {
			return null;
		}
		try {
			Optional<GameProfile> byId = minecraftServer.services().profileResolver().fetchById(named.id());
			if (byId.isPresent() && PlayerProfiles.hasTextures(byId.get())) {
				return byId.get();
			}
			if (!sessionOpen() || !StringUtil.isValidPlayerName(named.name())) {
				return null;
			}
			Optional<GameProfile> byName = minecraftServer.services().profileResolver().fetchByName(named.name());
			if (byName.isPresent() && PlayerProfiles.hasTextures(byName.get())) {
				return byName.get();
			}
		} catch (RuntimeException exception) {
			if (noteSessionFailure(exception)) {
				BcsFurnishings.LOGGER.info(
						"Mojang session rate-limited while preloading {}; remaining names wait until those players join",
						named.name()
				);
			} else {
				BcsFurnishings.LOGGER.debug("Whitelist skin fetch failed for {}", named.name(), exception);
			}
		}
		return null;
	}

	private static @Nullable MinecraftClientHttpException httpException(@Nullable Throwable throwable) {
		Throwable current = throwable;
		while (current != null) {
			if (current instanceof MinecraftClientHttpException http) {
				return http;
			}
			current = current.getCause();
		}
		return null;
	}

	private static @Nullable Stored storeBlocking(GameProfile profile) {
		Property textures = texturesOf(profile);
		if (textures == null) {
			return null;
		}
		UUID id = profile.id();
		Entry previous = BY_ID.get(id);
		if (previous != null
				&& textures.value().equals(previous.texturesValue)
				&& previous.png.length > 0
				&& Objects.equals(previous.name, profile.name())) {
			return new Stored(previous, false);
		}
		boolean needPng = previous == null
				|| !textures.value().equals(previous.texturesValue)
				|| previous.png.length == 0;
		byte[] png;
		if (!needPng) {
			png = previous.png;
		} else {
			String attemptKey = id + "|" + textures.value();
			if (!PNG_ATTEMPTED.add(attemptKey) && (previous == null || previous.png.length == 0)) {
				return previous == null ? null : new Stored(previous, false);
			}
			png = downloadPng(textures);
			if (png.length == 0 && previous != null) {
				png = previous.png;
			}
		}
		boolean slim = slimOf(textures);
		boolean freshPng = png.length > 0 && (previous == null || previous.png.length == 0
				|| !textures.value().equals(previous.texturesValue));
		Entry stored = new Entry(id, profile.name(), slim, textures.value(), textures.signature(), png);
		BY_ID.put(id, stored);
		if (StringUtil.isValidPlayerName(profile.name())) {
			BY_NAME.put(profile.name().toLowerCase(Locale.ROOT), id);
		}
		writeFiles(stored);
		return new Stored(stored, freshPng);
	}

	private static void loadAll(Path dir) {
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.json")) {
			for (Path json : stream) {
				try {
					Entry entry = readJson(json);
					if (entry != null) {
						BY_ID.put(entry.id, entry);
						if (StringUtil.isValidPlayerName(entry.name)) {
							BY_NAME.put(entry.name.toLowerCase(Locale.ROOT), entry.id);
						}
					}
				} catch (RuntimeException | IOException exception) {
					BcsFurnishings.LOGGER.debug("Skipping skin cache file {}", json, exception);
				}
			}
		} catch (IOException exception) {
			BcsFurnishings.LOGGER.warn("Could not list skin cache {}", dir, exception);
		}
	}

	private static @Nullable Entry readJson(Path jsonPath) throws IOException {
		JsonObject json = JsonParser.parseString(Files.readString(jsonPath, StandardCharsets.UTF_8)).getAsJsonObject();
		UUID id = UUID.fromString(json.get("uuid").getAsString());
		String name = json.has("name") ? json.get("name").getAsString() : "";
		boolean slim = json.has("slim") && json.get("slim").getAsBoolean();
		String value = json.has("texturesValue") ? json.get("texturesValue").getAsString() : "";
		String signature = json.has("texturesSignature") ? json.get("texturesSignature").getAsString() : "";
		Path pngPath = jsonPath.resolveSibling(id + ".png");
		byte[] png = Files.isRegularFile(pngPath) ? Files.readAllBytes(pngPath) : new byte[0];
		if (png.length > MAX_PNG_BYTES || (png.length > 0 && !isPng(png))) {
			png = new byte[0];
		}
		if (value.isEmpty() && png.length == 0) {
			return null;
		}
		return new Entry(id, name, slim, value, signature, png);
	}

	private static void writeFiles(Entry entry) {
		Path dir = folder;
		if (dir == null) {
			return;
		}
		try {
			JsonObject json = new JsonObject();
			json.addProperty("uuid", entry.id.toString());
			json.addProperty("name", entry.name);
			json.addProperty("slim", entry.slim);
			json.addProperty("texturesValue", entry.texturesValue);
			if (entry.signature != null && !entry.signature.isEmpty()) {
				json.addProperty("texturesSignature", entry.signature);
			}
			Files.writeString(dir.resolve(entry.id + ".json"), json.toString(), StandardCharsets.UTF_8);
			if (entry.png.length > 0) {
				Files.write(dir.resolve(entry.id + ".png"), entry.png);
			}
		} catch (IOException exception) {
			BcsFurnishings.LOGGER.warn("Could not write skin cache for {}", entry.name, exception);
		}
	}

	private static void broadcast(MinecraftServer minecraftServer, Entry entry) {
		CachedSkinPayload payload = entry.payload();
		for (ServerPlayer player : minecraftServer.getPlayerList().getPlayers()) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	private static @Nullable Property texturesOf(GameProfile profile) {
		Collection<Property> properties = profile.properties().get("textures");
		if (properties == null || properties.isEmpty()) {
			return null;
		}
		return properties.iterator().next();
	}

	private static boolean slimOf(Property textures) {
		try {
			JsonObject skin = skinObject(textures);
			if (skin == null || !skin.has("metadata")) {
				return false;
			}
			JsonObject metadata = skin.getAsJsonObject("metadata");
			return metadata.has("model") && "slim".equalsIgnoreCase(metadata.get("model").getAsString());
		} catch (RuntimeException ignored) {
			return false;
		}
	}

	private static byte[] downloadPng(Property textures) {
		try {
			JsonObject skin = skinObject(textures);
			if (skin == null || !skin.has("url")) {
				return new byte[0];
			}
			URI uri = URI.create(skin.get("url").getAsString());
			if (!allowedTextureHost(uri)) {
				return new byte[0];
			}
			HttpResponse<byte[]> response = HTTP.send(
					HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8)).GET().build(),
					HttpResponse.BodyHandlers.ofByteArray()
			);
			if (response.statusCode() != 200) {
				return new byte[0];
			}
			byte[] body = response.body();
			if (body == null || body.length == 0 || body.length > MAX_PNG_BYTES || !isPng(body)) {
				return new byte[0];
			}
			return body;
		} catch (IOException | InterruptedException | RuntimeException exception) {
			BcsFurnishings.LOGGER.debug("Skin PNG download failed", exception);
			if (exception instanceof InterruptedException) {
				Thread.currentThread().interrupt();
			}
			return new byte[0];
		}
	}

	private static @Nullable JsonObject skinObject(Property textures) {
		byte[] decoded = Base64.getDecoder().decode(textures.value());
		JsonObject root = JsonParser.parseString(new String(decoded, StandardCharsets.UTF_8)).getAsJsonObject();
		JsonObject texturesJson = root.getAsJsonObject("textures");
		if (texturesJson == null || !texturesJson.has("SKIN")) {
			return null;
		}
		return texturesJson.getAsJsonObject("SKIN");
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

	private static boolean isPng(byte[] bytes) {
		if (bytes.length < PNG_SIGNATURE.length) {
			return false;
		}
		for (int i = 0; i < PNG_SIGNATURE.length; i++) {
			if (bytes[i] != PNG_SIGNATURE[i]) {
				return false;
			}
		}
		return true;
	}

	private record Stored(Entry entry, boolean freshPng) {
	}

	private record Entry(
			UUID id,
			String name,
			boolean slim,
			String texturesValue,
			@Nullable String signature,
			byte[] png
	) {
		private @Nullable GameProfile profile() {
			if (texturesValue == null || texturesValue.isEmpty()) {
				return null;
			}
			ArrayListMultimap<String, Property> properties = ArrayListMultimap.create();
			if (signature == null || signature.isEmpty()) {
				properties.put("textures", new Property("textures", texturesValue));
			} else {
				properties.put("textures", new Property("textures", texturesValue, signature));
			}
			String profileName = name == null || name.isEmpty() ? "Steve" : name;
			return new GameProfile(id, profileName, new PropertyMap(properties));
		}

		private CachedSkinPayload payload() {
			return new CachedSkinPayload(id, name == null ? "" : name, slim, png);
		}
	}
}
