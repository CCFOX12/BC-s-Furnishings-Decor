package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.statue.StatueDyes;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.core.ClientAsset;
import net.minecraft.util.ARGB;

public final class PlayerStatueSkinComposer {
	private static final int SKIN = 64;

	private PlayerStatueSkinComposer() {
	}

	public static NativeImage bake(ClientAsset.Texture body, StatueDyes dyes) {
		NativeImage source = openBody(body);
		if (source == null) {
			return null;
		}
		if (dyes.all()) {
			return source;
		}
		NativeImage dest = new NativeImage(SKIN, SKIN, true);
		for (int y = 0; y < SKIN; y++) {
			for (int x = 0; x < SKIN; x++) {
				int pixel = source.getPixel(x, y);
				int alpha = ARGB.alpha(pixel);
				int red = ARGB.red(pixel);
				int green = ARGB.green(pixel);
				int blue = ARGB.blue(pixel);
				int luma = Math.clamp(Math.round(0.299F * red + 0.587F * green + 0.114F * blue), 0, 255);
				dest.setPixel(x, y, ARGB.color(
						alpha,
						dyes.red() ? red : luma,
						dyes.yellow() ? green : luma,
						dyes.blue() ? blue : luma
				));
			}
		}
		source.close();
		return dest;
	}

	private static NativeImage openBody(ClientAsset.Texture body) {
		NativeImage fromPack = loadResource(body.texturePath());
		if (fromPack != null) {
			return normalizeOwned(fromPack);
		}
		if (Minecraft.getInstance().getTextureManager().getTexture(body.texturePath()) instanceof DynamicTexture dynamic
				&& dynamic.getPixels() != null) {
			return normalizeOwned(copyImage(dynamic.getPixels()));
		}
		BcsFurnishings.LOGGER.debug("Could not read statue skin {}", body.texturePath());
		return null;
	}

	private static NativeImage loadResource(net.minecraft.resources.Identifier id) {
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
}
