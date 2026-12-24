package cc.fox.bcsfurnishings.profile;

import cc.fox.bcsfurnishings.head.BallHeads;
import cc.fox.bcsfurnishings.mixin.SkullBlockEntityAccessor;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlockEntity;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.UserWhiteListEntry;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * Fills player-head / statue profiles on the dedicated server. Online players
 * already carry signed textures from login; otherwise the disk cache under
 * {@code config/bcs_furnishings/skins/}, then vanilla {@code ProfileResolver}.
 * Recorded skins are written to that folder. Startup preloads whitelist names
 * in the background. Clients get the textures property plus a PNG packet for
 * statues, so they do not each hit the session servers.
 */
public final class PlayerProfiles {
	private static final Set<BlockEntity> PENDING = Collections.newSetFromMap(new WeakHashMap<>());
	private static final Set<BlockEntity> IN_FLIGHT = Collections.newSetFromMap(new WeakHashMap<>());

	private PlayerProfiles() {
	}

	public static void register() {
		PayloadTypeRegistry.playS2C().register(CachedSkinPayload.TYPE, CachedSkinPayload.STREAM_CODEC);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			PlayerSkinStore.bind(server);
			PlayerSkinStore.startPreload(server, snapshotWhitelist(server), BallHeads.playerNames());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> PlayerSkinStore.unbind());
		ServerTickEvents.END_SERVER_TICK.register(PlayerSkinStore::tickSendQueues);
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, world) ->
				completeBlockEntity(world.getServer(), blockEntity));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			GameProfile joined = handler.getPlayer().getGameProfile();
			PlayerSkinStore.remember(joined, true);
			PlayerSkinStore.enqueueAll(handler.getPlayer());
			completePending(server, joined);
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				PlayerSkinStore.clearSendQueue(handler.getPlayer().getUUID()));
	}

	private static List<NameAndId> snapshotWhitelist(MinecraftServer server) {
		List<NameAndId> snapshot = new ArrayList<>();
		for (UserWhiteListEntry entry : server.getPlayerList().getWhiteList().getEntries()) {
			NameAndId named = entry.getUser();
			if (named != null) {
				snapshot.add(named);
			}
		}
		return List.copyOf(snapshot);
	}

	/**
	 * 纯内存、零网络阻塞解析：优先 online(server, id, name)，
	 * 其次 PlayerSkinStore.cachedForProfile(profile)。未命中返回 null。
	 */
	public static @Nullable GameProfile resolveFromMemory(MinecraftServer server, ResolvableProfile profile) {
		if (profile == null) {
			return null;
		}
		GameProfile partial = profile.partialProfile();
		GameProfile online = online(server, partial.id(), profile.name().orElse(partial.name()));
		if (online != null) {
			return online;
		}
		return PlayerSkinStore.cachedForProfile(profile);
	}

	public static boolean hasTextures(GameProfile profile) {
		return profile != null && profile.properties().containsKey("textures");
	}

	public static @Nullable GameProfile online(MinecraftServer server, @Nullable UUID id, @Nullable String name) {
		PlayerList list = server.getPlayerList();
		if (id != null) {
			ServerPlayer byId = list.getPlayer(id);
			if (byId != null && hasTextures(byId.getGameProfile())) {
				return byId.getGameProfile();
			}
		}
		if (StringUtil.isValidPlayerName(name)) {
			ServerPlayer byName = list.getPlayerByName(name);
			if (byName == null) {
				for (ServerPlayer player : list.getPlayers()) {
					if (name.equalsIgnoreCase(player.getGameProfile().name())) {
						byName = player;
						break;
					}
				}
			}
			if (byName != null && hasTextures(byName.getGameProfile())) {
				return byName.getGameProfile();
			}
		}
		return null;
	}

	public static void lookupByName(MinecraftServer server, String name, Consumer<Optional<GameProfile>> callback) {
		GameProfile online = online(server, null, name);
		if (online != null) {
			PlayerSkinStore.remember(online);
			callback.accept(Optional.of(online));
			return;
		}
		GameProfile cached = PlayerSkinStore.profileByName(name);
		if (cached != null) {
			callback.accept(Optional.of(cached));
			return;
		}
		if (!PlayerSkinStore.sessionOpen()) {
			callback.accept(Optional.empty());
			return;
		}
		Util.nonCriticalIoPool().execute(() -> {
			Optional<GameProfile> fetched;
			try {
				fetched = server.services().profileResolver().fetchByName(name);
			} catch (RuntimeException exception) {
				PlayerSkinStore.noteSessionFailure(exception);
				fetched = Optional.empty();
			}
			Optional<GameProfile> result = fetched;
			server.execute(() -> {
				GameProfile nowOnline = online(server, null, name);
				if (nowOnline != null) {
					PlayerSkinStore.remember(nowOnline);
					callback.accept(Optional.of(nowOnline));
					return;
				}
				result.ifPresent(PlayerSkinStore::remember);
				callback.accept(result);
			});
		});
	}

	public static void completeBlockEntity(MinecraftServer server, BlockEntity blockEntity) {
		ResolvableProfile current = profileOf(blockEntity);
		if (current == null) {
			PENDING.remove(blockEntity);
			return;
		}
		if (hasTextures(current.partialProfile())) {
			PENDING.remove(blockEntity);
			return;
		}
		PENDING.add(blockEntity);
		if (!IN_FLIGHT.add(blockEntity)) {
			return;
		}
		fill(server, current, resolved -> {
			IN_FLIGHT.remove(blockEntity);
			if (blockEntity.isRemoved() || resolved == null || !hasTextures(resolved.partialProfile())) {
				return;
			}
			if (!applyProfile(blockEntity, resolved)) {
				return;
			}
			PENDING.remove(blockEntity);
			syncFilled(blockEntity);
		});
	}

	private static void fill(
			MinecraftServer server,
			ResolvableProfile current,
			Consumer<@Nullable ResolvableProfile> callback
	) {
		GameProfile partial = current.partialProfile();
		GameProfile online = online(server, partial.id(), current.name().orElse(partial.name()));
		if (online != null) {
			PlayerSkinStore.remember(online);
			callback.accept(ResolvableProfile.createResolved(online));
			return;
		}
		GameProfile cached = PlayerSkinStore.cachedForProfile(current);
		if (cached != null) {
			callback.accept(ResolvableProfile.createResolved(cached));
			return;
		}
		if (!PlayerSkinStore.sessionOpen()) {
			callback.accept(null);
			return;
		}
		Util.nonCriticalIoPool().execute(() -> {
			GameProfile fetched = fetch(server, current, partial);
			server.execute(() -> {
				GameProfile nowOnline = online(server, partial.id(), current.name().orElse(partial.name()));
				if (nowOnline != null) {
					PlayerSkinStore.remember(nowOnline);
					callback.accept(ResolvableProfile.createResolved(nowOnline));
					return;
				}
				if (fetched != null && hasTextures(fetched)) {
					PlayerSkinStore.remember(fetched);
					callback.accept(ResolvableProfile.createResolved(fetched));
					return;
				}
				callback.accept(null);
			});
		});
	}

	private static @Nullable GameProfile fetch(
			MinecraftServer server,
			ResolvableProfile current,
			GameProfile partial
	) {
		try {
			Optional<String> named = current.name();
			if (named.isPresent() && StringUtil.isValidPlayerName(named.get())) {
				Optional<GameProfile> byName = server.services().profileResolver().fetchByName(named.get());
				if (byName.isPresent()) {
					return byName.get();
				}
			}
			return server.services().profileResolver().fetchById(partial.id()).orElse(null);
		} catch (RuntimeException exception) {
			PlayerSkinStore.noteSessionFailure(exception);
			return null;
		}
	}

	private static void completePending(MinecraftServer server, GameProfile joined) {
		if (!hasTextures(joined)) {
			return;
		}
		for (BlockEntity blockEntity : new ArrayList<>(PENDING)) {
			if (blockEntity.isRemoved()) {
				PENDING.remove(blockEntity);
				continue;
			}
			ResolvableProfile current = profileOf(blockEntity);
			if (current == null || hasTextures(current.partialProfile())) {
				PENDING.remove(blockEntity);
				continue;
			}
			if (!matches(current, joined)) {
				continue;
			}
			if (!applyProfile(blockEntity, ResolvableProfile.createResolved(joined))) {
				continue;
			}
			PENDING.remove(blockEntity);
			IN_FLIGHT.remove(blockEntity);
			syncFilled(blockEntity);
		}
	}

	private static void syncFilled(BlockEntity blockEntity) {
		if (!(blockEntity.getLevel() instanceof ServerLevel level)) {
			return;
		}
		BlockPos pos = blockEntity.getBlockPos();
		LevelChunk chunk = level.getChunkSource().getChunkNow(
				SectionPos.blockToSectionCoord(pos.getX()),
				SectionPos.blockToSectionCoord(pos.getZ())
		);
		if (chunk == null) {
			return;
		}
		chunk.markUnsaved();
		level.sendBlockUpdated(pos, blockEntity.getBlockState(), blockEntity.getBlockState(), Block.UPDATE_CLIENTS);
	}

	private static boolean matches(ResolvableProfile current, GameProfile joined) {
		GameProfile partial = current.partialProfile();
		if (partial.id().equals(joined.id())) {
			return true;
		}
		String name = current.name().orElse(partial.name());
		return name != null && !name.isEmpty() && name.equalsIgnoreCase(joined.name());
	}

	private static @Nullable ResolvableProfile profileOf(BlockEntity blockEntity) {
		if (blockEntity instanceof PlayerStatueBlockEntity statue) {
			return statue.getProfile();
		}
		if (blockEntity instanceof SkullBlockEntity skull) {
			return skull.getOwnerProfile();
		}
		return null;
	}

	private static boolean applyProfile(BlockEntity blockEntity, ResolvableProfile resolved) {
		if (blockEntity instanceof PlayerStatueBlockEntity statue) {
			statue.setResolvedProfile(resolved);
			return true;
		}
		if (blockEntity instanceof SkullBlockEntity skull) {
			((SkullBlockEntityAccessor) skull).setOwner(resolved);
			return true;
		}
		return false;
	}
}
