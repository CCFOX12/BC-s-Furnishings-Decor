package cc.fox.bcsfurnishings.statue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record StatueDyes(boolean red, boolean green, boolean blue) {
	public static final StatueDyes NONE = new StatueDyes(false, false, false);
	public static final Codec<StatueDyes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.BOOL.fieldOf("red").forGetter(StatueDyes::red),
			Codec.BOOL.optionalFieldOf("green").forGetter(dyes -> Optional.of(dyes.green())),
			Codec.BOOL.optionalFieldOf("yellow").forGetter(dyes -> Optional.empty()),
			Codec.BOOL.fieldOf("blue").forGetter(StatueDyes::blue)
	).apply(instance, (red, green, yellow, blue) -> new StatueDyes(
			red,
			green.orElse(false) || yellow.orElse(false),
			blue
	)));
	public static final StreamCodec<ByteBuf, StatueDyes> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL,
			StatueDyes::red,
			ByteBufCodecs.BOOL,
			StatueDyes::green,
			ByteBufCodecs.BOOL,
			StatueDyes::blue,
			StatueDyes::new
	);

	public boolean any() {
		return this.red || this.green || this.blue;
	}

	public boolean all() {
		return this.red && this.green && this.blue;
	}

	public StatueDyes withRed() {
		return new StatueDyes(true, this.green, this.blue);
	}

	public StatueDyes withGreen() {
		return new StatueDyes(this.red, true, this.blue);
	}

	public StatueDyes withBlue() {
		return new StatueDyes(this.red, this.green, true);
	}

	public String dyeLineKey() {
		if (all()) {
			return "tooltip.bcs_furnishings.player_statue.complete";
		}
		if (!any()) {
			return "tooltip.bcs_furnishings.player_statue.unpainted";
		}
		if (this.red && this.green) {
			return "tooltip.bcs_furnishings.player_statue.dyed.red_green";
		}
		if (this.red && this.blue) {
			return "tooltip.bcs_furnishings.player_statue.dyed.red_blue";
		}
		if (this.green && this.blue) {
			return "tooltip.bcs_furnishings.player_statue.dyed.green_blue";
		}
		if (this.red) {
			return "tooltip.bcs_furnishings.player_statue.dyed.red";
		}
		if (this.green) {
			return "tooltip.bcs_furnishings.player_statue.dyed.green";
		}
		return "tooltip.bcs_furnishings.player_statue.dyed.blue";
	}
}
