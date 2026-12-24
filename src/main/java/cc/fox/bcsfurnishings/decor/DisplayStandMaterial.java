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
	STRIPPED_OAK_LOG("stripped_oak_log", "stripped_oak_log_top", "stripped_oak_log", true, SoundType.WOOD, MapColor.WOOD),
	STRIPPED_SPRUCE_LOG("stripped_spruce_log", "stripped_spruce_log_top", "stripped_spruce_log", true, SoundType.WOOD, MapColor.PODZOL),
	STRIPPED_BIRCH_LOG("stripped_birch_log", "stripped_birch_log_top", "stripped_birch_log", true, SoundType.WOOD, MapColor.SAND),
	STRIPPED_JUNGLE_LOG("stripped_jungle_log", "stripped_jungle_log_top", "stripped_jungle_log", true, SoundType.WOOD, MapColor.DIRT),
	STRIPPED_ACACIA_LOG("stripped_acacia_log", "stripped_acacia_log_top", "stripped_acacia_log", true, SoundType.WOOD, MapColor.COLOR_ORANGE),
	STRIPPED_DARK_OAK_LOG("stripped_dark_oak_log", "stripped_dark_oak_log_top", "stripped_dark_oak_log", true, SoundType.WOOD, MapColor.COLOR_BROWN),
	STRIPPED_MANGROVE_LOG("stripped_mangrove_log", "stripped_mangrove_log_top", "stripped_mangrove_log", true, SoundType.WOOD, MapColor.COLOR_RED),
	STRIPPED_CHERRY_LOG("stripped_cherry_log", "stripped_cherry_log_top", "stripped_cherry_log", true, SoundType.CHERRY_WOOD, MapColor.TERRACOTTA_WHITE),
	STRIPPED_PALE_OAK_LOG("stripped_pale_oak_log", "stripped_pale_oak_log_top", "stripped_pale_oak_log", true, SoundType.WOOD, MapColor.QUARTZ),
	STRIPPED_CRIMSON_STEM("stripped_crimson_stem", "stripped_crimson_stem_top", "stripped_crimson_stem", true, SoundType.STEM, MapColor.CRIMSON_STEM),
	STRIPPED_WARPED_STEM("stripped_warped_stem", "stripped_warped_stem_top", "stripped_warped_stem", true, SoundType.STEM, MapColor.WARPED_STEM),
	STRIPPED_BAMBOO_BLOCK("stripped_bamboo_block", "stripped_bamboo_block_top", "stripped_bamboo_block", true, SoundType.BAMBOO_WOOD, MapColor.COLOR_YELLOW),
	STONE("stone", "stone", false, SoundType.STONE, MapColor.STONE),
	COBBLESTONE("cobblestone", "cobblestone", false, SoundType.STONE, MapColor.STONE),
	SMOOTH_STONE("smooth_stone", "smooth_stone", "smooth_stone_slab_side", false, SoundType.STONE, MapColor.STONE),
	STONE_BRICKS("stone_bricks", "stone_bricks", false, SoundType.STONE, MapColor.STONE),
	MOSSY_STONE_BRICKS("mossy_stone_bricks", "mossy_stone_bricks", false, SoundType.STONE, MapColor.STONE),
	CHISELED_STONE_BRICKS("chiseled_stone_bricks", "chiseled_stone_bricks", false, SoundType.STONE, MapColor.STONE),
	ANDESITE("andesite", "andesite", false, SoundType.STONE, MapColor.STONE),
	GRANITE("granite", "granite", false, SoundType.STONE, MapColor.DIRT),
	DIORITE("diorite", "diorite", false, SoundType.STONE, MapColor.QUARTZ),
	POLISHED_ANDESITE("polished_andesite", "polished_andesite", false, SoundType.STONE, MapColor.STONE),
	POLISHED_GRANITE("polished_granite", "polished_granite", false, SoundType.STONE, MapColor.DIRT),
	POLISHED_DIORITE("polished_diorite", "polished_diorite", false, SoundType.STONE, MapColor.QUARTZ),
	COBBLED_DEEPSLATE("cobbled_deepslate", "cobbled_deepslate", false, SoundType.DEEPSLATE, MapColor.DEEPSLATE),
	POLISHED_DEEPSLATE("polished_deepslate", "polished_deepslate", false, SoundType.POLISHED_DEEPSLATE, MapColor.DEEPSLATE),
	DEEPSLATE_BRICKS("deepslate_bricks", "deepslate_bricks", false, SoundType.DEEPSLATE_BRICKS, MapColor.DEEPSLATE),
	DEEPSLATE_TILES("deepslate_tiles", "deepslate_tiles", false, SoundType.DEEPSLATE_TILES, MapColor.DEEPSLATE),
	CHISELED_DEEPSLATE("chiseled_deepslate", "chiseled_deepslate", false, SoundType.DEEPSLATE_BRICKS, MapColor.DEEPSLATE),
	TUFF("tuff", "tuff", false, SoundType.TUFF, MapColor.TERRACOTTA_GRAY),
	POLISHED_TUFF("polished_tuff", "polished_tuff", false, SoundType.POLISHED_TUFF, MapColor.TERRACOTTA_GRAY),
	TUFF_BRICKS("tuff_bricks", "tuff_bricks", false, SoundType.TUFF_BRICKS, MapColor.TERRACOTTA_GRAY),
	CHISELED_TUFF("chiseled_tuff", "chiseled_tuff_top", "chiseled_tuff", false, SoundType.TUFF, MapColor.TERRACOTTA_GRAY),
	BLACKSTONE("blackstone", "blackstone_top", "blackstone", false, SoundType.STONE, MapColor.COLOR_BLACK),
	POLISHED_BLACKSTONE("polished_blackstone", "polished_blackstone", false, SoundType.STONE, MapColor.COLOR_BLACK),
	POLISHED_BLACKSTONE_BRICKS("polished_blackstone_bricks", "polished_blackstone_bricks", false, SoundType.STONE, MapColor.COLOR_BLACK),
	CHISELED_POLISHED_BLACKSTONE("chiseled_polished_blackstone", "chiseled_polished_blackstone", false, SoundType.STONE, MapColor.COLOR_BLACK),
	GILDED_BLACKSTONE("gilded_blackstone", "gilded_blackstone", false, SoundType.GILDED_BLACKSTONE, MapColor.COLOR_BLACK),
	NETHER_BRICKS("nether_bricks", "nether_bricks", false, SoundType.NETHER_BRICKS, MapColor.NETHER),
	CHISELED_NETHER_BRICKS("chiseled_nether_bricks", "chiseled_nether_bricks", false, SoundType.NETHER_BRICKS, MapColor.NETHER),
	RED_NETHER_BRICKS("red_nether_bricks", "red_nether_bricks", false, SoundType.NETHER_BRICKS, MapColor.NETHER),
	POLISHED_BASALT("polished_basalt", "polished_basalt_top", "polished_basalt_side", false, SoundType.BASALT, MapColor.COLOR_BLACK),
	SMOOTH_BASALT("smooth_basalt", "smooth_basalt", false, SoundType.BASALT, MapColor.COLOR_BLACK),
	QUARTZ_BLOCK("quartz_block", "quartz_block_top", "quartz_block_side", false, SoundType.STONE, MapColor.QUARTZ),
	CHISELED_QUARTZ_BLOCK("chiseled_quartz_block", "chiseled_quartz_block_top", "chiseled_quartz_block", false, SoundType.STONE, MapColor.QUARTZ),
	QUARTZ_BRICKS("quartz_bricks", "quartz_bricks", false, SoundType.STONE, MapColor.QUARTZ),
	SANDSTONE("sandstone", "sandstone_top", "sandstone", false, SoundType.STONE, MapColor.SAND),
	RED_SANDSTONE("red_sandstone", "red_sandstone_top", "red_sandstone", false, SoundType.STONE, MapColor.COLOR_ORANGE),
	PRISMARINE("prismarine", "prismarine", false, SoundType.STONE, MapColor.COLOR_CYAN),
	PRISMARINE_BRICKS("prismarine_bricks", "prismarine_bricks", false, SoundType.STONE, MapColor.DIAMOND),
	DARK_PRISMARINE("dark_prismarine", "dark_prismarine", false, SoundType.STONE, MapColor.DIAMOND),
	CALCITE("calcite", "calcite", false, SoundType.CALCITE, MapColor.TERRACOTTA_WHITE),
	END_STONE("end_stone", "end_stone", false, SoundType.STONE, MapColor.SAND),
	END_STONE_BRICKS("end_stone_bricks", "end_stone_bricks", false, SoundType.STONE, MapColor.SAND),
	PURPUR_BLOCK("purpur_block", "purpur_block", false, SoundType.STONE, MapColor.COLOR_MAGENTA),
	MUD_BRICKS("mud_bricks", "mud_bricks", false, SoundType.MUD_BRICKS, MapColor.TERRACOTTA_LIGHT_GRAY),
	BRICKS("bricks", "bricks", false, SoundType.STONE, MapColor.COLOR_RED);

	private final String name;
	private final String topTexture;
	private final String sideTexture;
	private final boolean wood;
	private final SoundType soundType;
	private final MapColor mapColor;

	DisplayStandMaterial(String name, String texture, boolean wood, SoundType soundType, MapColor mapColor) {
		this(name, texture, texture, wood, soundType, mapColor);
	}

	DisplayStandMaterial(String name, String topTexture, String sideTexture, boolean wood, SoundType soundType, MapColor mapColor) {
		this.name = name;
		this.topTexture = topTexture;
		this.sideTexture = sideTexture;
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
		return this.sideTexture;
	}

	public String topTexture() {
		return this.topTexture;
	}

	public String sideTexture() {
		return this.sideTexture;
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
