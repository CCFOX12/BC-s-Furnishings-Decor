package cc.fox.bcsfurnishings.client.profile;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.profile.CachedSkinPayload;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jspecify.annotations.Nullable;

public final class ClientSkinCache {
	private static final Map<UUID, Held> SKINS = new ConcurrentHashMap<>();

	private ClientSkinCache() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(CachedSkinPayload.TYPE, (payload, context) ->
				context.client().execute(() -> accept(payload)));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
				client.execute(ClientSkinCache::clear));
	}

	public static @Nullable Identifier textureId(UUID id) {
		Held held = SKINS.get(id);
		return held == null ? null : held.textureId;
	}

	public static @Nullable PlayerSkin playerSkin(UUID id) {
		Held held = SKINS.get(id);
		return held == null ? null : held.skin;
	}

	public static void reload() {
		for (Held held : SKINS.values()) {
			held.close();
			held.upload();
		}
	}

	public static void clear() {
		for (Held held : SKINS.values()) {
			held.close();
		}
		SKINS.clear();
	}

	private static void accept(CachedSkinPayload payload) {
		if (payload.png().length == 0) {
			return;
		}
		Held previous = SKINS.remove(payload.id());
		if (previous != null) {
			previous.close();
		}
		Held held = new Held(payload.id(), payload.slim(), payload.png());
		held.upload();
		if (held.skin == null) {
			return;
		}
		SKINS.put(payload.id(), held);
	}

	private static final class Held {
		private final UUID id;
		private final boolean slim;
		private final byte[] png;
		private final Identifier textureId;
		private final ClientAsset.ResourceTexture body;
		private @Nullable DynamicTexture texture;
		private @Nullable PlayerSkin skin;

		private Held(UUID id, boolean slim, byte[] png) {
			this.id = id;
			this.slim = slim;
			this.png = png;
			this.body = new ClientAsset.ResourceTexture(BcsFurnishings.id("cached_skins/" + id));
			this.textureId = this.body.texturePath();
		}

		private void upload() {
			try {
				NativeImage image = NativeImage.read(this.png);
				this.texture = new DynamicTexture(() -> "bcs cached skin " + this.id, image);
				Minecraft.getInstance().getTextureManager().register(this.textureId, this.texture);
				this.skin = PlayerSkin.insecure(
						this.body,
						this.body,
						this.body,
						this.slim ? PlayerModelType.SLIM : PlayerModelType.WIDE
				);
			} catch (IOException exception) {
				BcsFurnishings.LOGGER.debug("Could not decode cached skin {}", this.id, exception);
				this.texture = null;
				this.skin = null;
			}
		}

		private void close() {
			if (this.texture != null) {
				Minecraft.getInstance().getTextureManager().release(this.textureId);
				this.texture = null;
			}
			this.skin = null;
		}
	}
}
