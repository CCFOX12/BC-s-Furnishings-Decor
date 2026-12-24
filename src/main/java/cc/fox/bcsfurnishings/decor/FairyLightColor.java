package cc.fox.bcsfurnishings.decor;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.MapColor;

public enum FairyLightColor implements StringRepresentable {
	RED("red", "red_fairy_light", 0xFF0000, MapColor.COLOR_RED),
	GREEN("green", "green_fairy_light", 0x5BFF00, MapColor.COLOR_GREEN),
	YELLOW("yellow", "yellow_fairy_light", 0xFFE800, MapColor.COLOR_YELLOW),
	WHITE("white", "white_fairy_light", 0xF5F5F5, MapColor.SNOW);

	private static final FairyLightColor[] VALUES = values();

	private final String serializedName;
	private final String id;
	private final int rgb;
	private final MapColor mapColor;

	FairyLightColor(String serializedName, String id, int rgb, MapColor mapColor) {
		this.serializedName = serializedName;
		this.id = id;
		this.rgb = rgb;
		this.mapColor = mapColor;
	}

	public String id() {
		return this.id;
	}

	public int rgb() {
		return this.rgb;
	}

	public MapColor mapColor() {
		return this.mapColor;
	}

	public Item item() {
		return switch (this) {
			case RED -> DecorBlocks.RED_FAIRY_LIGHT_ITEM;
			case GREEN -> DecorBlocks.GREEN_FAIRY_LIGHT_ITEM;
			case YELLOW -> DecorBlocks.YELLOW_FAIRY_LIGHT_ITEM;
			case WHITE -> DecorBlocks.WHITE_FAIRY_LIGHT_ITEM;
		};
	}

	public static FairyLightColor fromOrdinal(int ordinal) {
		if (ordinal < 0 || ordinal >= VALUES.length) {
			return RED;
		}
		return VALUES[ordinal];
	}

	public static FairyLightColor bySerializedName(String name) {
		for (FairyLightColor color : VALUES) {
			if (color.serializedName.equals(name) || color.id.equals(name)) {
				return color;
			}
		}
		return RED;
	}

	@Override
	public String getSerializedName() {
		return this.serializedName;
	}
}
