package cc.fox.bcsfurnishings.statue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record StatueDyes(boolean red, boolean yellow, boolean blue) {
	public static final StatueDyes NONE = new StatueDyes(false, false, false);
	public static final Codec<StatueDyes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.BOOL.fieldOf("red").forGetter(StatueDyes::red),
			Codec.BOOL.fieldOf("yellow").forGetter(StatueDyes::yellow),
			Codec.BOOL.fieldOf("blue").forGetter(StatueDyes::blue)
	).apply(instance, StatueDyes::new));
	public static final StreamCodec<ByteBuf, StatueDyes> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL,
			StatueDyes::red,
			ByteBufCodecs.BOOL,
			StatueDyes::yellow,
			ByteBufCodecs.BOOL,
			StatueDyes::blue,
			StatueDyes::new
	);

	public boolean any() {
		return this.red || this.yellow || this.blue;
	}

	public boolean all() {
		return this.red && this.yellow && this.blue;
	}

	public StatueDyes withRed() {
		return new StatueDyes(true, this.yellow, this.blue);
	}

	public StatueDyes withYellow() {
		return new StatueDyes(this.red, true, this.blue);
	}

	public StatueDyes withBlue() {
		return new StatueDyes(this.red, this.yellow, true);
	}

	public String dyeLineKey() {
		if (all()) {
			return "tooltip.bcs_furnishings.player_statue.complete";
		}
		if (!any()) {
			return "tooltip.bcs_furnishings.player_statue.unpainted";
		}
		if (this.red && this.yellow) {
			return "tooltip.bcs_furnishings.player_statue.dyed.red_yellow";
		}
		if (this.red && this.blue) {
			return "tooltip.bcs_furnishings.player_statue.dyed.red_blue";
		}
		if (this.yellow && this.blue) {
			return "tooltip.bcs_furnishings.player_statue.dyed.yellow_blue";
		}
		if (this.red) {
			return "tooltip.bcs_furnishings.player_statue.dyed.red";
		}
		if (this.yellow) {
			return "tooltip.bcs_furnishings.player_statue.dyed.yellow";
		}
		return "tooltip.bcs_furnishings.player_statue.dyed.blue";
	}
}
