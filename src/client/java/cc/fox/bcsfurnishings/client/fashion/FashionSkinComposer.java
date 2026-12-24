package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.fashion.FashionCatalog;
import cc.fox.bcsfurnishings.fashion.FashionEntry;
import cc.fox.bcsfurnishings.fashion.FashionKind;
import cc.fox.bcsfurnishings.fashion.FashionRegion;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class FashionSkinComposer {
	private static final int SKIN = 64;
	private static final int PUNCH_INNER = 200;
	private static final int PUNCH_OUTER = 8;
	private static final Map<Identifier, NativeImage> FASHION_IMAGES = new HashMap<>();

	private FashionSkinComposer() {
	}

	public static @Nullable NativeImage bake(ClientAsset.Texture body, ItemStack[] pieces, boolean slim) {
		NativeImage dest = openBody(body);
		if (dest == null) {
			return null;
		}
		overlayPieces(dest, pieces, slim, true);
		return dest;
	}

	public static @Nullable NativeImage bake(Identifier baseTexture, ItemStack[] pieces, boolean slim) {
		NativeImage dest = openIdentifier(baseTexture);
		if (dest == null) {
			return null;
		}
		overlayPieces(dest, pieces, slim, true);
		return dest;
	}

	public static @Nullable NativeImage bakeClothingOnly(ItemStack[] pieces, boolean slim) {
		if (pieces == null || pieces.length == 0) {
			return null;
		}
		NativeImage dest = new NativeImage(SKIN, SKIN, true);
		if (!overlayPieces(dest, pieces, slim, true)) {
			dest.close();
			return null;
		}
		return dest;
	}

	public static void clearFashionImages() {
		for (NativeImage image : FASHION_IMAGES.values()) {
			image.close();
		}
		FASHION_IMAGES.clear();
	}

	private static boolean overlayPieces(NativeImage dest, ItemStack[] pieces, boolean slim, boolean punchOutOuter) {
		boolean any = false;
		for (ItemStack piece : pieces) {
			if (piece == null || piece.isEmpty()) {
				continue;
			}
			FashionEntry entry = FashionCatalog.of(piece);
			if (entry == null || entry.kind() != FashionKind.TEXTURE) {
				continue;
			}
			NativeImage fashion = fashionImage(entry.texturePath(slim));
			if (fashion == null) {
				continue;
			}
			overlay(dest, fashion, entry.region(), entry.bootRows(), punchOutOuter);
			any = true;
		}
		return any;
	}

	private static NativeImage fashionImage(Identifier path) {
		NativeImage cached = FASHION_IMAGES.get(path);
		if (cached != null) {
			return cached;
		}
		NativeImage loaded = loadResource(path);
		if (loaded == null) {
			BcsFurnishings.LOGGER.warn("Missing fashion texture {}", path);
			return null;
		}
		NativeImage normalized = normalizeOwned(loaded);
		FASHION_IMAGES.put(path, normalized);
		return normalized;
	}

	private static NativeImage openBody(ClientAsset.Texture body) {
		return openIdentifier(body.texturePath());
	}

	private static @Nullable NativeImage openIdentifier(Identifier path) {
		NativeImage fromPack = null;
		if (!("minecraft".equals(path.getNamespace()) && path.getPath().startsWith("skins/"))) {
			fromPack = loadResource(path);
		}
		if (fromPack != null) {
			return normalizeOwned(fromPack);
		}
		if (Minecraft.getInstance().getTextureManager().getTexture(path) instanceof DynamicTexture dynamic
				&& dynamic.getPixels() != null) {
			return normalizeOwned(copyImage(dynamic.getPixels()));
		}
		BcsFurnishings.LOGGER.warn("Could not read player skin {}", path);
		return null;
	}

	private static NativeImage loadResource(Identifier id) {
		try {
			TextureContents contents = TextureContents.load(Minecraft.getInstance().getResourceManager(), id);
			try {
				return copyImage(contents.image());
			} finally {
				contents.close();
			}
		} catch (IOException ignored) {
			return null;
		}
	}

	private static NativeImage copyImage(NativeImage src) {
		NativeImage dest = new NativeImage(src.getWidth(), src.getHeight(), true);
		dest.copyFrom(src);
		return dest;
	}

	private static NativeImage normalizeOwned(NativeImage owned) {
		int width = owned.getWidth();
		int height = owned.getHeight();
		if (width == SKIN && height == SKIN) {
			return owned;
		}
		if (width == SKIN && height == 32) {
			NativeImage converted = convertLegacy(owned);
			owned.close();
			return converted;
		}
		NativeImage scaled = new NativeImage(SKIN, SKIN, true);
		owned.resizeSubRectTo(0, 0, width, height, scaled);
		owned.close();
		return scaled;
	}

	private static NativeImage convertLegacy(NativeImage src) {
		NativeImage dest = new NativeImage(SKIN, SKIN, true);
		dest.copyFrom(src);
		dest.fillRect(0, 32, SKIN, 32, 0);
		dest.copyRect(4, 16, 16, 32, 4, 4, true, false);
		dest.copyRect(8, 16, 16, 32, 4, 4, true, false);
		dest.copyRect(0, 20, 24, 32, 4, 12, true, false);
		dest.copyRect(4, 20, 16, 32, 4, 12, true, false);
		dest.copyRect(8, 20, 8, 32, 4, 12, true, false);
		dest.copyRect(12, 20, 16, 32, 4, 12, true, false);
		dest.copyRect(44, 16, -8, 32, 4, 4, true, false);
		dest.copyRect(48, 16, -8, 32, 4, 4, true, false);
		dest.copyRect(40, 20, 0, 32, 4, 12, true, false);
		dest.copyRect(44, 20, -8, 32, 4, 12, true, false);
		dest.copyRect(48, 20, -16, 32, 4, 12, true, false);
		dest.copyRect(52, 20, -8, 32, 4, 12, true, false);
		return dest;
	}

	private static void overlay(
			NativeImage dest,
			NativeImage fashion,
			FashionRegion region,
			int bootRows,
			boolean punchOutOuter
	) {
		int width = Math.min(SKIN, Math.min(dest.getWidth(), fashion.getWidth()));
		int height = Math.min(SKIN, Math.min(dest.getHeight(), fashion.getHeight()));
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				if (!region.containsPixel(x, y, bootRows)) {
					continue;
				}
				blendSrcOver(dest, x, y, fashion.getPixel(x, y));
			}
		}
		if (!punchOutOuter) {
			return;
		}
		for (int[] pair : region.layerPairs()) {
			int innerX = pair[0];
			int innerY = pair[1];
			int outerX = pair[2];
			int outerY = pair[3];
			int pairWidth = pair[4];
			int pairHeight = pair[5];
			for (int y = 0; y < pairHeight; y++) {
				for (int x = 0; x < pairWidth; x++) {
					int ix = innerX + x;
					int iy = innerY + y;
					int ox = outerX + x;
					int oy = outerY + y;
					if (!region.containsPixel(ix, iy, bootRows)) {
						continue;
					}
					if (!inBounds(fashion, ix, iy) || !inBounds(fashion, ox, oy) || !inBounds(dest, ox, oy)) {
						continue;
					}
					int inner = fashion.getPixel(ix, iy);
					int outer = fashion.getPixel(ox, oy);
					if (ARGB.alpha(inner) >= PUNCH_INNER && ARGB.alpha(outer) < PUNCH_OUTER) {
						dest.setPixel(ox, oy, 0);
					}
				}
			}
		}
	}

	private static void blendSrcOver(NativeImage dest, int x, int y, int src) {
		int srcA = ARGB.alpha(src);
		if (srcA == 0) {
			return;
		}
		if (srcA == 255) {
			dest.setPixel(x, y, src);
			return;
		}
		int dst = dest.getPixel(x, y);
		int dstA = ARGB.alpha(dst);
		int invSrc = 255 - srcA;
		int outA = srcA + dstA * invSrc / 255;
		if (outA == 0) {
			dest.setPixel(x, y, 0);
			return;
		}
		int outR = (ARGB.red(src) * srcA + ARGB.red(dst) * dstA * invSrc / 255) / outA;
		int outG = (ARGB.green(src) * srcA + ARGB.green(dst) * dstA * invSrc / 255) / outA;
		int outB = (ARGB.blue(src) * srcA + ARGB.blue(dst) * dstA * invSrc / 255) / outA;
		dest.setPixel(x, y, ARGB.color(outA, clamp(outR), clamp(outG), clamp(outB)));
	}

	private static boolean inBounds(NativeImage image, int x, int y) {
		return x >= 0 && y >= 0 && x < image.getWidth() && y < image.getHeight();
	}

	private static int clamp(int value) {
		return Math.max(0, Math.min(255, value));
	}
}
