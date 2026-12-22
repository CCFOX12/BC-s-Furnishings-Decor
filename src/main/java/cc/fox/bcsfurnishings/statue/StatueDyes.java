package cc.fox.bcsfurnishings.statue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;

public record StatueDyes(List<DyeColor> layers) {
	public static final int MAX_LAYERS = 3;
	public static final StatueDyes NONE = new StatueDyes(List.of());
	public StatueDyes {
		if (layers == null) {
			layers = List.of();
		} else if (layers.size() > MAX_LAYERS) {
			layers = List.copyOf(layers.subList(0, MAX_LAYERS));
		} else {
			layers = List.copyOf(layers);
		}
	}

	public static final Codec<StatueDyes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			DyeColor.CODEC.listOf(0, MAX_LAYERS).optionalFieldOf("layers").forGetter(dyes -> Optional.of(dyes.layers())),
			Codec.BOOL.optionalFieldOf("red").forGetter(dyes -> Optional.empty()),
			Codec.BOOL.optionalFieldOf("green").forGetter(dyes -> Optional.empty()),
			Codec.BOOL.optionalFieldOf("yellow").forGetter(dyes -> Optional.empty()),
			Codec.BOOL.optionalFieldOf("blue").forGetter(dyes -> Optional.empty())
	).apply(instance, (layers, red, green, yellow, blue) -> {
		if (layers.isPresent()) {
			return new StatueDyes(layers.get());
		}
		List<DyeColor> migrated = new ArrayList<>(MAX_LAYERS);
		if (red.orElse(false)) {
			migrated.add(DyeColor.RED);
		}
		if (green.orElse(false) || yellow.orElse(false)) {
			migrated.add(DyeColor.GREEN);
		}
		if (blue.orElse(false)) {
			migrated.add(DyeColor.BLUE);
		}
		return new StatueDyes(migrated);
	}));
	public static final StreamCodec<ByteBuf, StatueDyes> STREAM_CODEC = DyeColor.STREAM_CODEC
			.apply(ByteBufCodecs.list(MAX_LAYERS))
			.map(StatueDyes::new, StatueDyes::layers);

	public boolean any() {
		return !this.layers.isEmpty();
	}

	public boolean canAdd() {
		return this.layers.size() < MAX_LAYERS;
	}

	public StatueDyes add(DyeColor color) {
		if (!canAdd()) {
			return this;
		}
		List<DyeColor> next = new ArrayList<>(this.layers);
		next.add(color);
		return new StatueDyes(next);
	}

	public boolean isOriginalRgb() {
		return this.layers.size() == MAX_LAYERS
				&& this.layers.contains(DyeColor.RED)
				&& this.layers.contains(DyeColor.GREEN)
				&& this.layers.contains(DyeColor.BLUE);
	}

	public boolean isPartialRgb() {
		if (this.layers.isEmpty() || this.layers.size() >= MAX_LAYERS) {
			return false;
		}
		boolean[] seen = new boolean[3];
		for (DyeColor color : this.layers) {
			int index = switch (color) {
				case RED -> 0;
				case GREEN -> 1;
				case BLUE -> 2;
				default -> -1;
			};
			if (index < 0 || seen[index]) {
				return false;
			}
			seen[index] = true;
		}
		return true;
	}

	public boolean hasChannel(DyeColor rgbColor) {
		return this.layers.contains(rgbColor);
	}

	public int mixedDiffuseRgb() {
		if (this.layers.isEmpty()) {
			return 0xFFFFFF;
		}
		int sumR = 0;
		int sumG = 0;
		int sumB = 0;
		int sumMax = 0;
		for (DyeColor color : this.layers) {
			int packed = color.getTextureDiffuseColor();
			int red = ARGB.red(packed);
			int green = ARGB.green(packed);
			int blue = ARGB.blue(packed);
			sumR += red;
			sumG += green;
			sumB += blue;
			sumMax += Math.max(red, Math.max(green, blue));
		}
		int count = this.layers.size();
		int avgR = sumR / count;
		int avgG = sumG / count;
		int avgB = sumB / count;
		float avgMax = (float) sumMax / count;
		float brightest = Math.max(avgR, Math.max(avgG, avgB));
		if (brightest > 0.0F) {
			avgR = (int) (avgR * avgMax / brightest);
			avgG = (int) (avgG * avgMax / brightest);
			avgB = (int) (avgB * avgMax / brightest);
		}
		return ARGB.color(0, avgR, avgG, avgB);
	}

	public float tintStrength() {
		return switch (this.layers.size()) {
			case 1 -> 0.55F;
			case 2 -> 0.78F;
			case 3 -> 1.00F;
			default -> 0.0F;
		};
	}

	public String cacheKey() {
		if (this.layers.isEmpty()) {
			return "none";
		}
		StringBuilder key = new StringBuilder();
		for (int i = 0; i < this.layers.size(); i++) {
			if (i > 0) {
				key.append('|');
			}
			key.append(this.layers.get(i).getName());
		}
		return key.toString();
	}
}
