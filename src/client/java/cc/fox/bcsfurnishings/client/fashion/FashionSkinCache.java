package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.fashion.FashionCatalog;
import cc.fox.bcsfurnishings.fashion.FashionEntry;
import cc.fox.bcsfurnishings.fashion.FashionKind;
import com.mojang.blaze3d.platform.NativeImage;
import io.github.apace100.cosmetic_armor.CosmeticArmor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class FashionSkinCache {
	private static final int MAX_ENTRIES = 256;
	private static final EquipmentSlot[] SLOT_ORDER = {
			EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
	};
	private static long nextTextureId;
	private static final List<CacheEntry> PENDING_CLOSE = new ArrayList<>();
	private static final Map<String, CacheEntry> CACHE = lru();
	private static final Map<String, CacheEntry> CLOTHING = lru();
	private static final Map<Identifier, Long> FAILED_UNTIL = new HashMap<>();

	private FashionSkinCache() {
	}

	public static void apply(Avatar entity, AvatarRenderState state) {
		ItemStack[] pieces = equippedTexturePieces(entity);
		if (pieces.length == 0) {
			return;
		}
		boolean slim = state.skin.model() == PlayerModelType.SLIM;
		Identifier skinId = state.skin.body().texturePath();
		if (isFailedCooldown(skinId)) {
			return;
		}
		String key = cacheKey(state.skin, pieces);
		CacheEntry cached = CACHE.get(key);
		if (cached == null) {
			NativeImage baked = FashionSkinComposer.bake(state.skin.body(), pieces, slim);
			if (baked == null) {
				markFailed(skinId);
				return;
			}
			cached = register("fashion_baked/", "bcs fashion ", baked);
			CACHE.put(key, cached);
		}
		state.skin = state.skin.with(cached.bodyPatch());
	}

	public static @Nullable Identifier clothingTexture(ItemStack single, boolean slim) {
		if (!isTexture(single)) {
			return null;
		}
		String key = (slim ? "SLIM|" : "WIDE|") + BuiltInRegistries.ITEM.getKey(single.getItem());
		CacheEntry cached = CLOTHING.get(key);
		if (cached != null) {
			return cached.id();
		}
		return clothingTexture(new ItemStack[]{single}, slim);
	}

	public static @Nullable Identifier clothingTexture(ItemStack[] pieces, boolean slim) {
		if (!hasTexturePiece(pieces)) {
			return null;
		}
		String key = clothingKey(pieces, slim);
		CacheEntry cached = CLOTHING.get(key);
		if (cached == null) {
			NativeImage baked = FashionSkinComposer.bakeClothingOnly(pieces, slim);
			if (baked == null) {
				return null;
			}
			cached = register("fashion_clothing/", "bcs fashion clothing ", baked);
			CLOTHING.put(key, cached);
		}
		return cached.id();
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
		for (CacheEntry entry : CLOTHING.values()) {
			entry.close();
		}
		CLOTHING.clear();
		FAILED_UNTIL.clear();
		tick();
		FashionSkinComposer.clearFashionImages();
	}

	public static void invalidateTexture(Identifier textureId) {
		FAILED_UNTIL.remove(textureId);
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

	private static CacheEntry register(String pathPrefix, String label, NativeImage baked) {
		ClientAsset.ResourceTexture asset = new ClientAsset.ResourceTexture(
				BcsFurnishings.id(pathPrefix + Long.toUnsignedString(nextTextureId++)));
		Identifier gpuId = asset.texturePath();
		DynamicTexture texture = new DynamicTexture(() -> label + gpuId.getPath(), baked);
		Minecraft.getInstance().getTextureManager().register(gpuId, texture);
		PlayerSkin.Patch patch = PlayerSkin.Patch.create(
				Optional.of(asset),
				Optional.empty(),
				Optional.empty(),
				Optional.empty()
		);
		return new CacheEntry(gpuId, asset, patch, texture);
	}

	private static ItemStack[] equippedTexturePieces(Avatar entity) {
		ItemStack chest = CosmeticArmor.getCosmeticArmor(entity, EquipmentSlot.CHEST);
		if (FashionCatalog.isFullSet(chest) && isTexture(chest)) {
			ItemStack head = CosmeticArmor.getCosmeticArmor(entity, EquipmentSlot.HEAD);
			if (isTexture(head)) {
				return new ItemStack[]{chest, head};
			}
			return new ItemStack[]{chest};
		}
		ItemStack[] ordered = new ItemStack[SLOT_ORDER.length];
		int count = 0;
		for (int i = 0; i < SLOT_ORDER.length; i++) {
			ItemStack stack = CosmeticArmor.getCosmeticArmor(entity, SLOT_ORDER[i]);
			if (isTexture(stack)) {
				ordered[i] = stack;
				count++;
			} else {
				ordered[i] = ItemStack.EMPTY;
			}
		}
		if (count == 0) {
			return new ItemStack[0];
		}
		return ordered;
	}

	private static boolean hasTexturePiece(ItemStack[] pieces) {
		if (pieces == null) {
			return false;
		}
		for (ItemStack piece : pieces) {
			if (isTexture(piece)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isTexture(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return false;
		}
		FashionEntry entry = FashionCatalog.of(stack);
		return entry != null && entry.kind() == FashionKind.TEXTURE;
	}

	private static String cacheKey(PlayerSkin skin, ItemStack[] pieces) {
		StringBuilder builder = new StringBuilder(skin.model().name());
		builder.append('|').append(skin.body().id());
		appendPieceIds(builder, pieces);
		return builder.toString();
	}

	private static String clothingKey(ItemStack[] pieces, boolean slim) {
		StringBuilder builder = new StringBuilder(slim ? "SLIM" : "WIDE");
		appendPieceIds(builder, pieces);
		return builder.toString();
	}

	private static void appendPieceIds(StringBuilder builder, ItemStack[] pieces) {
		for (ItemStack piece : pieces) {
			builder.append('|');
			if (piece == null || piece.isEmpty()) {
				builder.append("empty");
			} else {
				builder.append(BuiltInRegistries.ITEM.getKey(piece.getItem()));
			}
		}
	}

	private static Map<String, CacheEntry> lru() {
		return new LinkedHashMap<>(64, 0.75F, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
				if (size() <= MAX_ENTRIES) {
					return false;
				}
				PENDING_CLOSE.add(eldest.getValue());
				return true;
			}
		};
	}

	private record CacheEntry(
			Identifier id,
			ClientAsset.ResourceTexture asset,
			PlayerSkin.Patch bodyPatch,
			DynamicTexture texture
	) {
		private void close() {
			Minecraft.getInstance().getTextureManager().release(this.id);
		}
	}
}
