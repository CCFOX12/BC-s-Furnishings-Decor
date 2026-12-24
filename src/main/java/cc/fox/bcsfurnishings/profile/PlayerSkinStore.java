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
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.UserWhiteListEntry;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

/**
 * Disk cache under {@code config/bcs_furnishings/skins/}. Each recorded player
 * is {@code <uuid>.png} plus {@code <uuid>.json} (name + textures property).
 */
public final class PlayerSkinStore {
	private static final int MAX_PNG_BYTES = CachedSkinPayload.MAX_PNG_BYTES;
	private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
	private static final long PNG_RETRY_MS = 60_000L;
	private static final long PRELOAD_REFRESH_MS = Duration.ofHours(12).toMillis();
	private static final long CHECKED_AT_PERSIST_MS = 3_600_000L;
	private static final int MAX_CONSECUTIVE_PRELOAD_FAILS = 3;
	private static final int MAX_PACKETS_PER_TICK = 3;
	private static final int MAX_BYTES_PER_TICK = 24 * 1024;
	private static final HttpClient HTTP = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(5))
			.followRedirects(HttpClient.Redirect.NEVER)
			.build();
	private static final Map<UUID, Entry> BY_ID = new ConcurrentHashMap<>();
	private static final Map<String, UUID> BY_NAME = new ConcurrentHashMap<>();
	private static final ConcurrentHashMap<String, Long> PNG_RETRY_AFTER = new ConcurrentHashMap<>();
	private static final Object[] ID_LOCK_STRIPES = createLockStripes(64);
	private static final Map<UUID, ArrayDeque<CachedSkinPayload>> SEND_QUEUES = new LinkedHashMap<>();
	private static final long SESSION_COOLDOWN_MS = Duration.ofMinutes(5).toMillis();
	private static volatile long sessionBlockedUntil;
	private static volatile @Nullable Path folder;
	private static volatile @Nullable MinecraftServer server;
	private static volatile @Nullable ExecutorService preloadExecutor;
	private static volatile @Nullable ExecutorService downloadExecutor;

	private PlayerSkinStore() {
	}

	public static void bind(MinecraftServer minecraftServer) {
		server = minecraftServer;
		shutdownExecutor(preloadExecutor);
		shutdownExecutor(downloadExecutor);
		preloadExecutor = Executors.newSingleThreadExecutor(runnable -> {
			Thread thread = new Thread(runnable, "bcs-skin-preload");
			thread.setDaemon(true);
			return thread;
		});
		downloadExecutor = Executors.newFixedThreadPool(2, new ThreadFactory() {
			private final AtomicInteger next = new AtomicInteger(1);

			@Override
			public Thread newThread(Runnable runnable) {
				Thread thread = new Thread(runnable, "bcs-skin-io-" + next.getAndIncrement());
				thread.setDaemon(true);
				return thread;
			}
		});
		SEND_QUEUES.clear();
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
		PNG_RETRY_AFTER.clear();
		sessionBlockedUntil = 0L;
		loadAll(dir);
		BcsFurnishings.LOGGER.info("Loaded {} cached player skins from {}", BY_ID.size(), dir);
	}

	public static void unbind() {
		shutdownExecutor(preloadExecutor);
		shutdownExecutor(downloadExecutor);
		preloadExecutor = null;
		downloadExecutor = null;
		server = null;
		folder = null;
		BY_ID.clear();
		BY_NAME.clear();
		PNG_RETRY_AFTER.clear();
		SEND_QUEUES.clear();
		sessionBlockedUntil = 0L;
	}

	private static void shutdownExecutor(@Nullable ExecutorService executor) {
		if (executor != null) {
			executor.shutdownNow();
		}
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

	/** 兼容旧调用：等价于 remember(profile, false)。 */
	public static void remember(GameProfile profile) {
		remember(profile, false);
	}

	/** forceRetry=true（玩家登录时）绕过单 URL 60 秒下载失败冷却。 */
	public static void remember(GameProfile profile, boolean forceRetry) {
		if (!PlayerProfiles.hasTextures(profile)) {
			return;
		}
		MinecraftServer minecraftServer = server;
		ExecutorService executor = downloadExecutor;
		if (executor == null || executor.isShutdown()) {
			return;
		}
		try {
			executor.execute(() -> {
				Stored stored = storeBlocking(profile, forceRetry);
				if (stored != null && stored.shouldBroadcast && minecraftServer != null) {
					minecraftServer.execute(() -> broadcast(minecraftServer, stored.entry));
				}
			});
		} catch (RejectedExecutionException ignored) {
		}
	}

	public static void startPreload(MinecraftServer minecraftServer, Collection<String> ballNames) {
		ExecutorService executor = preloadExecutor;
		if (executor == null || executor.isShutdown()) {
			return;
		}
		try {
			executor.execute(() -> {
				preloadWhitelist(minecraftServer);
				preloadNames(minecraftServer, ballNames);
			});
		} catch (RejectedExecutionException ignored) {
		}
	}

	/**
	 * 纯内存查找：先按 profile.partialProfile().id() 查 BY_ID，
	 * 未命中再按 profile.name().orElse(partial.name()) 查 BY_NAME；
	 * 仅返回包含 textures 属性的 GameProfile，否则返回 null。
	 */
	public static @Nullable GameProfile cachedForProfile(ResolvableProfile profile) {
		if (profile == null) {
			return null;
		}
		GameProfile partial = profile.partialProfile();
		GameProfile byId = textured(profile(partial.id()));
		if (byId != null) {
			return byId;
		}
		String name = profile.name().orElse(partial.name());
		if (!StringUtil.isValidPlayerName(name)) {
			return null;
		}
		return textured(profileByName(name));
	}

	/**
	 * 从 GameProfile 的 textures Property Base64 JSON 中解析 timestamp（毫秒）。
	 * 缺失或解析失败返回 0L。
	 */
	public static long texturesTimestamp(@Nullable GameProfile profile) {
		if (profile == null) {
			return 0L;
		}
		Property textures = texturesOf(profile);
		if (textures == null) {
			return 0L;
		}
		TextureMeta meta = decodeTextures(textures.value());
		return meta == null ? 0L : meta.timestamp;
	}

	/**
	 * 比较 candidate 是否严格新于 current：
	 * 两者均有有效 textures，且 candidateTs 大于 currentTs（且 candidateTs 大于 0L）；
	 * 若 current 缺少 textures 而 candidate 有，亦返回 true。
	 */
	public static boolean isNewer(@Nullable GameProfile candidate, @Nullable GameProfile current) {
		if (!PlayerProfiles.hasTextures(candidate)) {
			return false;
		}
		if (!PlayerProfiles.hasTextures(current)) {
			return true;
		}
		long candidateTs = texturesTimestamp(candidate);
		long currentTs = texturesTimestamp(current);
		return candidateTs > 0L && candidateTs > currentTs;
	}

	public static void sendAll(ServerPlayer player) {
		enqueueAll(player);
	}

	public static void enqueueAll(ServerPlayer player) {
		UUID playerId = player.getUUID();
		SEND_QUEUES.remove(playerId);
		ArrayDeque<CachedSkinPayload> queue = new ArrayDeque<>();
		for (Entry entry : BY_ID.values()) {
			if (entry.png.length > 0 && entry.pngSkinKey != null && !entry.pngSkinKey.isEmpty()) {
				queue.addLast(entry.payload());
			}
		}
		if (!queue.isEmpty()) {
			SEND_QUEUES.put(playerId, queue);
		}
	}

	public static void clearSendQueue(UUID playerId) {
		SEND_QUEUES.remove(playerId);
	}

	public static void tickSendQueues(MinecraftServer minecraftServer) {
		if (SEND_QUEUES.isEmpty()) {
			return;
		}
		Iterator<Map.Entry<UUID, ArrayDeque<CachedSkinPayload>>> iterator = SEND_QUEUES.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<UUID, ArrayDeque<CachedSkinPayload>> queued = iterator.next();
			ServerPlayer player = minecraftServer.getPlayerList().getPlayer(queued.getKey());
			ArrayDeque<CachedSkinPayload> queue = queued.getValue();
			if (player == null || queue == null || queue.isEmpty()) {
				iterator.remove();
				continue;
			}
			int packets = 0;
			int bytes = 0;
			while (!queue.isEmpty()) {
				CachedSkinPayload next = queue.peekFirst();
				int size = next.png().length;
				if (packets >= MAX_PACKETS_PER_TICK || (packets > 0 && bytes + size > MAX_BYTES_PER_TICK)) {
					break;
				}
				queue.pollFirst();
				ServerPlayNetworking.send(player, next);
				packets++;
				bytes += size;
			}
			if (queue.isEmpty()) {
				iterator.remove();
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
		int consecutiveFails = 0;
		List<UserWhiteListEntry> list = new ArrayList<>(entries);
		for (int i = 0; i < list.size(); i++) {
			if (Thread.currentThread().isInterrupted()) {
				break;
			}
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
			if (isFresh(named.id()) || isFreshByName(named.name())) {
				skipped++;
				continue;
			}
			GameProfile fetched = fetchProfile(minecraftServer, named);
			Stored stored = fetched == null ? null : storeBlocking(fetched, false);
			if (stored == null) {
				consecutiveFails++;
				if (consecutiveFails >= MAX_CONSECUTIVE_PRELOAD_FAILS) {
					sessionBlockedUntil = Math.max(sessionBlockedUntil, System.currentTimeMillis() + SESSION_COOLDOWN_MS);
					deferred = list.size() - i;
					break;
				}
				if (!sessionOpen()) {
					deferred = list.size() - i;
					break;
				}
				failed++;
				continue;
			}
			consecutiveFails = 0;
			if (stored.shouldBroadcast) {
				minecraftServer.execute(() -> broadcast(minecraftServer, stored.entry));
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
		int consecutiveFails = 0;
		for (int i = 0; i < unique.size(); i++) {
			if (Thread.currentThread().isInterrupted()) {
				break;
			}
			if (!sessionOpen()) {
				deferred = unique.size() - i;
				break;
			}
			String name = unique.get(i);
			if (isFreshByName(name)) {
				skipped++;
				continue;
			}
			GameProfile fetched = fetchByName(minecraftServer, name);
			Stored stored = fetched == null ? null : storeBlocking(fetched, false);
			if (stored == null) {
				consecutiveFails++;
				if (consecutiveFails >= MAX_CONSECUTIVE_PRELOAD_FAILS) {
					sessionBlockedUntil = Math.max(sessionBlockedUntil, System.currentTimeMillis() + SESSION_COOLDOWN_MS);
					deferred = unique.size() - i;
					break;
				}
				if (!sessionOpen()) {
					deferred = unique.size() - i;
					break;
				}
				failed++;
				continue;
			}
			consecutiveFails = 0;
			if (stored.shouldBroadcast) {
				minecraftServer.execute(() -> broadcast(minecraftServer, stored.entry));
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
		});
	}

	private static @Nullable GameProfile textured(@Nullable GameProfile profile) {
		return PlayerProfiles.hasTextures(profile) ? profile : null;
	}

	private static boolean isFresh(UUID id) {
		Entry entry = BY_ID.get(id);
		return entry != null
				&& entry.png.length > 0
				&& entry.pngVerified
				&& System.currentTimeMillis() - entry.checkedAt < PRELOAD_REFRESH_MS;
	}

	private static boolean isFreshByName(String name) {
		if (!StringUtil.isValidPlayerName(name)) {
			return false;
		}
		UUID id = BY_NAME.get(name.toLowerCase(Locale.ROOT));
		return id != null && isFresh(id);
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

	private static @Nullable Stored storeBlocking(GameProfile profile, boolean forceRetry) {
		Property textures = texturesOf(profile);
		if (textures == null) {
			return null;
		}
		TextureMeta meta = decodeTextures(textures.value());
		if (meta == null || meta.skinKey.isEmpty()) {
			return null;
		}
		UUID id = profile.id();
		synchronized (lockFor(id)) {
			return storeLocked(profile, textures, meta, forceRetry);
		}
	}

	private static @Nullable Stored storeLocked(
			GameProfile profile,
			Property textures,
			TextureMeta meta,
			boolean forceRetry
	) {
		UUID id = profile.id();
		Entry previous = BY_ID.get(id);
		long timestamp = meta.timestamp;
		String skinKey = meta.skinKey;
		if (previous != null
				&& previous.png.length > 0
				&& isTimestampRollback(previous.texturesTimestamp, timestamp)) {
			return new Stored(previous, false);
		}
		if (previous != null && previous.png.length > 0 && previous.pngVerified && skinKey.equals(previous.pngSkinKey)) {
			return storeSameSkin(profile, textures, meta, previous);
		}
		String retryKey = id + "|" + skinKey;
		long now = System.currentTimeMillis();
		if (!forceRetry) {
			Long until = PNG_RETRY_AFTER.get(retryKey);
			if (until != null && now < until) {
				return previous == null ? null : new Stored(previous, false);
			}
		}
		byte[] downloaded = downloadPng(meta.rawUrl);
		if (downloaded.length > 0) {
			PNG_RETRY_AFTER.remove(retryKey);
			String resolvedName = StringUtil.isValidPlayerName(profile.name())
					? profile.name()
					: (previous != null ? previous.name : "");
			boolean bytesChanged = previous == null || !Arrays.equals(downloaded, previous.png);
			boolean nameChanged = previous != null && !resolvedName.equals(previous.name);
			boolean slimChanged = previous != null && meta.slim != previous.slim;
			removeOldName(previous, resolvedName);
			Entry stored = new Entry(
					id,
					resolvedName,
					meta.slim,
					textures.value(),
					textures.signature(),
					downloaded,
					skinKey,
					timestamp,
					true,
					now
			);
			index(stored);
			persist(stored, bytesChanged || previous == null || previous.png.length == 0);
			return new Stored(stored, bytesChanged || nameChanged || slimChanged);
		}
		if (PNG_RETRY_AFTER.size() > 512) {
			PNG_RETRY_AFTER.entrySet().removeIf(e -> e.getValue() <= now);
		}
		PNG_RETRY_AFTER.put(retryKey, now + PNG_RETRY_MS);
		if (previous != null) {
			return new Stored(previous, false);
		}
		Entry entry = new Entry(
				id,
				nullToEmpty(profile.name()),
				meta.slim,
				textures.value(),
				textures.signature(),
				new byte[0],
				"",
				0L,
				false,
				0L
		);
		index(entry);
		persist(entry, false);
		return new Stored(entry, false);
	}

	private static Stored storeSameSkin(
			GameProfile profile,
			Property textures,
			TextureMeta meta,
			Entry previous
	) {
		if (isTimestampRollback(previous.texturesTimestamp, meta.timestamp)) {
			return new Stored(previous, false);
		}
		String incomingName = profile.name();
		boolean nameChanged = StringUtil.isValidPlayerName(incomingName) && !incomingName.equals(previous.name);
		String name = nameChanged ? incomingName : previous.name;
		boolean slimChanged = meta.slim != previous.slim;
		boolean valueChanged = !textures.value().equals(previous.texturesValue);
		boolean signatureChanged = !nullToEmpty(textures.signature()).equals(nullToEmpty(previous.signature));
		boolean timestampChanged = meta.timestamp != previous.texturesTimestamp;
		long now = System.currentTimeMillis();
		if (!nameChanged && !slimChanged && !valueChanged && !signatureChanged && !timestampChanged) {
			if (now - previous.checkedAt < CHECKED_AT_PERSIST_MS) {
				return new Stored(previous, false);
			}
			Entry touched = new Entry(
					previous.id,
					previous.name,
					previous.slim,
					previous.texturesValue,
					previous.signature,
					previous.png,
					previous.pngSkinKey,
					previous.texturesTimestamp,
					previous.pngVerified,
					now
			);
			index(touched);
			persist(touched, false);
			return new Stored(touched, false);
		}
		if (nameChanged) {
			removeOldName(previous, name);
		}
		Entry stored = new Entry(
				previous.id,
				name,
				meta.slim,
				textures.value(),
				textures.signature(),
				previous.png,
				previous.pngSkinKey,
				meta.timestamp,
				previous.pngVerified,
				now
		);
		index(stored);
		persist(stored, false);
		return new Stored(stored, nameChanged || slimChanged);
	}

	private static boolean isTimestampRollback(long previousTs, long incomingTs) {
		if (previousTs <= 0L) {
			return false;
		}
		if (incomingTs <= 0L) {
			return true;
		}
		return incomingTs < previousTs;
	}

	private static void removeOldName(@Nullable Entry previous, @Nullable String newName) {
		if (previous == null || !StringUtil.isValidPlayerName(previous.name)) {
			return;
		}
		if (newName != null && previous.name.equals(newName)) {
			return;
		}
		BY_NAME.remove(previous.name.toLowerCase(Locale.ROOT), previous.id);
	}

	private static void index(Entry entry) {
		BY_ID.put(entry.id, entry);
		if (StringUtil.isValidPlayerName(entry.name)) {
			BY_NAME.put(entry.name.toLowerCase(Locale.ROOT), entry.id);
		}
	}

	private static void loadAll(Path dir) {
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.json")) {
			for (Path json : stream) {
				try {
					Entry entry = readJson(json);
					if (entry != null) {
						index(entry);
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
		TextureMeta meta = value.isEmpty() ? null : decodeTextures(value);
		long timestamp = json.has("texturesTimestamp")
				? json.get("texturesTimestamp").getAsLong()
				: meta == null ? 0L : meta.timestamp;
		boolean hasSavedSkinKey = json.has("pngSkinKey") && !json.get("pngSkinKey").getAsString().isEmpty();
		String pngSkinKey = hasSavedSkinKey ? json.get("pngSkinKey").getAsString() : "";
		if (pngSkinKey.isEmpty() && png.length > 0 && meta != null) {
			pngSkinKey = meta.skinKey;
		}
		if (png.length == 0) {
			pngSkinKey = "";
		}
		boolean pngVerified = hasSavedSkinKey && png.length > 0;
		long checkedAt = (json.has("checkedAt") && json.get("checkedAt").isJsonPrimitive())
				? json.get("checkedAt").getAsLong()
				: 0L;
		return new Entry(id, name, slim, value, signature, png, pngSkinKey, timestamp, pngVerified, checkedAt);
	}

	private static void persist(Entry entry, boolean writePng) {
		Path dir = folder;
		if (dir == null) {
			return;
		}
		try {
			if (writePng && entry.png.length > 0) {
				writeAtomically(dir.resolve(entry.id + ".png"), entry.png);
			}
			JsonObject json = new JsonObject();
			json.addProperty("uuid", entry.id.toString());
			json.addProperty("name", entry.name);
			json.addProperty("slim", entry.slim);
			json.addProperty("texturesValue", entry.texturesValue);
			if (entry.signature != null && !entry.signature.isEmpty()) {
				json.addProperty("texturesSignature", entry.signature);
			}
			if (entry.texturesTimestamp > 0L) {
				json.addProperty("texturesTimestamp", entry.texturesTimestamp);
			}
			if (entry.checkedAt > 0L) {
				json.addProperty("checkedAt", entry.checkedAt);
			}
			if (entry.png.length > 0 && entry.pngSkinKey != null && !entry.pngSkinKey.isEmpty()) {
				json.addProperty("pngSkinKey", entry.pngSkinKey);
			}
			writeAtomically(dir.resolve(entry.id + ".json"), json.toString().getBytes(StandardCharsets.UTF_8));
		} catch (IOException exception) {
			BcsFurnishings.LOGGER.warn("Could not write skin cache for {}", entry.name, exception);
		}
	}

	private static void writeAtomically(Path dest, byte[] bytes) throws IOException {
		Path tmp = dest.resolveSibling(dest.getFileName().toString() + ".tmp");
		try {
			Files.write(tmp, bytes);
			try {
				Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException unsupported) {
				Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException exception) {
			try {
				Files.deleteIfExists(tmp);
			} catch (IOException ignored) {
			}
			throw exception;
		}
	}

	private static void broadcast(MinecraftServer minecraftServer, Entry entry) {
		if (entry.png.length == 0 || entry.pngSkinKey == null || entry.pngSkinKey.isEmpty()) {
			return;
		}
		CachedSkinPayload payload = entry.payload();
		for (ServerPlayer player : minecraftServer.getPlayerList().getPlayers()) {
			ArrayDeque<CachedSkinPayload> queue = SEND_QUEUES.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
			queue.removeIf(queued -> queued.id().equals(entry.id));
			queue.offerLast(payload);
		}
	}

	private static Object[] createLockStripes(int count) {
		Object[] stripes = new Object[count];
		for (int i = 0; i < count; i++) {
			stripes[i] = new Object();
		}
		return stripes;
	}

	private static Object lockFor(UUID id) {
		return ID_LOCK_STRIPES[Math.floorMod(id.hashCode(), ID_LOCK_STRIPES.length)];
	}

	private static @Nullable Property texturesOf(GameProfile profile) {
		Collection<Property> properties = profile.properties().get("textures");
		if (properties == null || properties.isEmpty()) {
			return null;
		}
		return properties.iterator().next();
	}

	private static byte[] downloadPng(String rawUrl) {
		try {
			if (rawUrl == null || rawUrl.isEmpty()) {
				return new byte[0];
			}
			URI uri = URI.create(rawUrl);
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

	private static @Nullable TextureMeta decodeTextures(String value) {
		try {
			if (value == null || value.isEmpty()) {
				return null;
			}
			byte[] decoded = Base64.getDecoder().decode(value);
			JsonObject root = JsonParser.parseString(new String(decoded, StandardCharsets.UTF_8)).getAsJsonObject();
			long timestamp = 0L;
			if (root.has("timestamp") && root.get("timestamp").isJsonPrimitive()) {
				try {
					timestamp = root.get("timestamp").getAsLong();
				} catch (RuntimeException ignored) {
					timestamp = 0L;
				}
			}
			JsonObject texturesJson = root.getAsJsonObject("textures");
			if (texturesJson == null || !texturesJson.has("SKIN")) {
				return new TextureMeta(timestamp, "", "", false);
			}
			JsonObject skin = texturesJson.getAsJsonObject("SKIN");
			String rawUrl = skin.has("url") ? skin.get("url").getAsString() : "";
			String skinKey = "";
			if (rawUrl != null && !rawUrl.isEmpty()) {
				try {
					URI uri = URI.create(rawUrl);
					if (allowedTextureHost(uri) && uri.getPath() != null && !uri.getPath().isEmpty()) {
						skinKey = uri.getPath();
					}
				} catch (IllegalArgumentException ignored) {
				}
			}
			boolean slim = false;
			if (skin.has("metadata") && skin.get("metadata").isJsonObject()) {
				JsonObject metadata = skin.getAsJsonObject("metadata");
				slim = metadata.has("model") && "slim".equalsIgnoreCase(metadata.get("model").getAsString());
			}
			return new TextureMeta(timestamp, rawUrl == null ? "" : rawUrl, skinKey, slim);
		} catch (RuntimeException ignored) {
			return null;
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

	private static String nullToEmpty(@Nullable String value) {
		return value == null ? "" : value;
	}

	private record TextureMeta(long timestamp, String rawUrl, String skinKey, boolean slim) {
	}

	private record Stored(Entry entry, boolean shouldBroadcast) {
	}

	private record Entry(
			UUID id,
			String name,
			boolean slim,
			String texturesValue,
			@Nullable String signature,
			byte[] png,
			String pngSkinKey,
			long texturesTimestamp,
			boolean pngVerified,
			long checkedAt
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
			return new CachedSkinPayload(id, nullToEmpty(name), slim, nullToEmpty(pngSkinKey), png);
		}
	}
}
