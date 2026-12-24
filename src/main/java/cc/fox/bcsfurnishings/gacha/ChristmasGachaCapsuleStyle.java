package cc.fox.bcsfurnishings.gacha;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.material.MapColor;

public enum ChristmasGachaCapsuleStyle implements StringRepresentable {
	STYLE_1("style_1", MapColor.COLOR_RED, 1),
	STYLE_2("style_2", MapColor.COLOR_GREEN, 2),
	STYLE_3("style_3", MapColor.COLOR_YELLOW, 3);

	public static final StringRepresentable.EnumCodec<ChristmasGachaCapsuleStyle> CODEC =
			StringRepresentable.fromEnum(ChristmasGachaCapsuleStyle::values);
	private static final ChristmasGachaCapsuleStyle[] VALUES = values();

	private final String name;
	private final MapColor mapColor;
	private final Identifier blockTexture;

	ChristmasGachaCapsuleStyle(String name, MapColor mapColor, int textureIndex) {
		this.name = name;
		this.mapColor = mapColor;
		this.blockTexture = Identifier.fromNamespaceAndPath(
				BcsFurnishings.MOD_ID,
				"textures/block/christmas_gacha_capsule_" + textureIndex + ".png");
	}

	public MapColor mapColor() {
		return this.mapColor;
	}

	public Identifier blockTexture() {
		return this.blockTexture;
	}

	public static ChristmasGachaCapsuleStyle pick(RandomSource random) {
		return VALUES[random.nextInt(VALUES.length)];
	}

	@Override
	public String getSerializedName() {
		return this.name;
	}
}
