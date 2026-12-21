package cc.fox.bcsfurnishings.decor;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

public enum DisplayStandMaterial {
	OAK("oak", "oak_planks", true, SoundType.WOOD, MapColor.WOOD),
	SPRUCE("spruce", "spruce_planks", true, SoundType.WOOD, MapColor.PODZOL),
	BIRCH("birch", "birch_planks", true, SoundType.WOOD, MapColor.SAND),
	JUNGLE("jungle", "jungle_planks", true, SoundType.WOOD, MapColor.DIRT),
	ACACIA("acacia", "acacia_planks", true, SoundType.WOOD, MapColor.COLOR_ORANGE),
	DARK_OAK("dark_oak", "dark_oak_planks", true, SoundType.WOOD, MapColor.COLOR_BROWN),
	MANGROVE("mangrove", "mangrove_planks", true, SoundType.WOOD, MapColor.COLOR_RED),
	CHERRY("cherry", "cherry_planks", true, SoundType.CHERRY_WOOD, MapColor.TERRACOTTA_WHITE),
	PALE_OAK("pale_oak", "pale_oak_planks", true, SoundType.WOOD, MapColor.QUARTZ),
	BAMBOO("bamboo", "bamboo_planks", true, SoundType.BAMBOO_WOOD, MapColor.COLOR_YELLOW),
	CRIMSON("crimson", "crimson_planks", true, SoundType.NETHER_WOOD, MapColor.CRIMSON_STEM),
	WARPED("warped", "warped_planks", true, SoundType.NETHER_WOOD, MapColor.WARPED_STEM),
	STONE("stone", "stone", false, SoundType.STONE, MapColor.STONE),
	COBBLESTONE("cobblestone", "cobblestone", false, SoundType.STONE, MapColor.STONE),
	ANDESITE("andesite", "andesite", false, SoundType.STONE, MapColor.STONE),
	GRANITE("granite", "granite", false, SoundType.STONE, MapColor.DIRT),
	DIORITE("diorite", "diorite", false, SoundType.STONE, MapColor.QUARTZ),
	COBBLED_DEEPSLATE("cobbled_deepslate", "cobbled_deepslate", false, SoundType.DEEPSLATE, MapColor.DEEPSLATE),
	TUFF("tuff", "tuff", false, SoundType.TUFF, MapColor.TERRACOTTA_GRAY),
	BLACKSTONE("blackstone", "blackstone", false, SoundType.STONE, MapColor.COLOR_BLACK);

	private final String name;
	private final String texture;
	private final boolean wood;
	private final SoundType soundType;
	private final MapColor mapColor;

	DisplayStandMaterial(String name, String texture, boolean wood, SoundType soundType, MapColor mapColor) {
		this.name = name;
		this.texture = texture;
		this.wood = wood;
		this.soundType = soundType;
		this.mapColor = mapColor;
	}

	public String materialName() {
		return this.name;
	}

	public String blockId() {
		return this.name + "_display_stand";
	}

	public String texture() {
		return this.texture;
	}

	public boolean wood() {
		return this.wood;
	}

	public SoundType soundType() {
		return this.soundType;
	}

	public MapColor mapColor() {
		return this.mapColor;
	}
}
