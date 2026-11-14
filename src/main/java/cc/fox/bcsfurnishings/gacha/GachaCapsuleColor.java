package cc.fox.bcsfurnishings.gacha;

import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.material.MapColor;

public enum GachaCapsuleColor implements StringRepresentable {
	YELLOW("yellow", 0xFFE800, MapColor.COLOR_YELLOW),
	RED("red", 0xFF0000, MapColor.COLOR_RED),
	LIME("lime", 0x5BFF00, MapColor.COLOR_LIGHT_GREEN),
	MAGENTA("magenta", 0xEC00FF, MapColor.COLOR_MAGENTA),
	BLUE("blue", 0x0036FF, MapColor.COLOR_BLUE),
	CYAN("cyan", 0x00FFE0, MapColor.COLOR_CYAN);

	public static final StringRepresentable.EnumCodec<GachaCapsuleColor> CODEC =
			StringRepresentable.fromEnum(GachaCapsuleColor::values);
	private static final GachaCapsuleColor[] VALUES = values();

	private final String name;
	private final int rgb;
	private final MapColor mapColor;

	GachaCapsuleColor(String name, int rgb, MapColor mapColor) {
		this.name = name;
		this.rgb = rgb;
		this.mapColor = mapColor;
	}

	public int rgb() {
		return this.rgb;
	}

	public MapColor mapColor() {
		return this.mapColor;
	}

	public static GachaCapsuleColor pick(RandomSource random) {
		return VALUES[random.nextInt(VALUES.length)];
	}

	@Override
	public String getSerializedName() {
		return this.name;
	}
}
