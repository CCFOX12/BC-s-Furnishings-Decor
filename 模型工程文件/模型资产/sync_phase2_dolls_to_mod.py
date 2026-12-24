# -*- coding: utf-8 -*-
from __future__ import annotations

import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = Path(__file__).resolve().parent
ITEMS_SRC = ROOT / "模型工程文件" / "二期物品"
POOL_SRC = ROOT / "模型工程文件" / "二期扩池"
RES = ROOT / "src" / "main" / "resources"
JAVA = ROOT / "src" / "main" / "java" / "cc" / "fox" / "bcsfurnishings" / "doll" / "Phase2DollCatalog.java"
NS = "bcs_furnishings"
CP_DIR = ASSETS / "多人组合" / "XLT__Coin_MUMUXI123"

# (folder, stem, src_geo, src_png, zh, en, sit)
SKUS: list[dict] = [
	{
		"folder": "Bit_Rush_7",
		"stem": "Bit_Rush_7_xd",
		"geo": ASSETS / "Bit_Rush_7" / "Bit_Rush_7_xd.geo.json",
		"png": ASSETS / "Bit_Rush_7" / "Bit_Rush_7_xd.png",
		"zh": "Bit_Rush_7 限定款",
		"en": "Bit_Rush_7 Limited",
		"sit": False,
	},
	{
		"folder": "CHENLIN06",
		"stem": "CHENLIN06_xd",
		"geo": ASSETS / "CHENLIN06" / "CHENLIN06_xd.geo.json",
		"png": ASSETS / "CHENLIN06" / "CHENLIN06_xd.png",
		"zh": "CHENLIN06 限定款",
		"en": "CHENLIN06 Limited",
		"sit": False,
	},
	{
		"folder": "chenmoamoa",
		"stem": "chenmoamoa_xd",
		"geo": ASSETS / "chenmoamoa" / "chenmoamoa_xd.geo.json",
		"png": ASSETS / "chenmoamoa" / "chenmoamoa_xd.png",
		"zh": "chenmoamoa 限定款",
		"en": "chenmoamoa Limited",
		"sit": False,
	},
	{
		"folder": "chohiv",
		"stem": "chohiv_sit",
		"geo": ASSETS / "chohiv" / "chohiv_sit.geo.json",
		"png": ASSETS / "chohiv" / "chohiv_sit.png",
		"zh": "chohiv 坐姿",
		"en": "chohiv Sit",
		"sit": True,
	},
	{
		"folder": "chongqin2108",
		"stem": "chongqin2108_sit",
		"geo": ASSETS / "chongqin2108" / "chongqin2108_sit.geo.json",
		"png": ASSETS / "chongqin2108" / "chongqin2108_sit.png",
		"zh": "chongqin2108 坐姿",
		"en": "chongqin2108 Sit",
		"sit": True,
	},
	{
		"folder": "Hvayie",
		"stem": "Hvayie_sit",
		"geo": ASSETS / "Hvayie" / "Hvayie_sit.geo.json",
		"png": ASSETS / "Hvayie" / "Hvayie_sit.png",
		"zh": "Hvayie 坐姿",
		"en": "Hvayie Sit",
		"sit": True,
	},
	{
		"folder": "jing_lan10086",
		"stem": "jing_lan10086_xd",
		"geo": ASSETS / "jing_lan10086" / "jing_lan10086_xd.geo.json",
		"png": ASSETS / "jing_lan10086" / "jing_lan10086_xd.png",
		"zh": "jing_lan10086 限定款",
		"en": "jing_lan10086 Limited",
		"sit": False,
	},
	{
		"folder": "MUMUXI123",
		"stem": "MUMUXI123_sit",
		"geo": ASSETS / "MUMUXI123" / "MUMUXI123_sit.geo.json",
		"png": ASSETS / "MUMUXI123" / "MUMUXI123_sit.png",
		"zh": "MUMUXI123 坐姿",
		"en": "MUMUXI123 Sit",
		"sit": True,
	},
	{
		"folder": "Sleeping_Cloud_1",
		"stem": "Sleeping_Cloud_1_xd",
		"geo": ASSETS / "Sleeping_Cloud_1" / "Sleeping_Cloud_1_xd.geo.json",
		"png": ASSETS / "Sleeping_Cloud_1" / "Sleeping_Cloud_1_xd.png",
		"zh": "Sleeping_Cloud_1 限定款",
		"en": "Sleeping_Cloud_1 Limited",
		"sit": False,
	},
	{
		"folder": "Tianhongshu",
		"stem": "Tianhongshu_sit",
		"geo": ASSETS / "Tianhongshu" / "Tianhongshu_sit.geo.json",
		"png": ASSETS / "Tianhongshu" / "Tianhongshu_sit.png",
		"zh": "Tianhongshu 坐姿",
		"en": "Tianhongshu Sit",
		"sit": True,
	},
	{
		"folder": "Bit_Rush_7_Grace060824_banana23333_chenmoamoa_Elevenyears11",
		"stem": "Bit_Rush_7_Grace060824_banana23333_chenmoamoa_Elevenyears11_xd",
		"geo": ASSETS
		/ "多人组合"
		/ "Bit_Rush_7_Grace060824_banana23333_chenmoamoa_Elevenyears11"
		/ "Bit_Rush_7_Grace060824_banana23333_chenmoamoa_Elevenyears11_xd.geo.json",
		"png": ASSETS
		/ "多人组合"
		/ "Bit_Rush_7_Grace060824_banana23333_chenmoamoa_Elevenyears11"
		/ "Bit_Rush_7_Grace060824_banana23333_chenmoamoa_Elevenyears11_xd.png",
		"zh": "Bit_Rush_7 Grace060824 banana23333 chenmoamoa Elevenyears11",
		"en": "Bit_Rush_7 Grace060824 banana23333 chenmoamoa Elevenyears11",
		"sit": False,
		"players": ["Bit_Rush_7", "Grace060824", "banana23333", "chenmoamoa", "Elevenyears11"],
	},
	{
		"folder": "Kuluservski_Youoii_yu_Mur_MuMu_Grace060824",
		"stem": "Kuluservski_Youoii_yu_Mur_MuMu_Grace060824_xd",
		"geo": ASSETS
		/ "多人组合"
		/ "Kuluservski_Youoii_yu_Mur_MuMu_Grace060824"
		/ "Kuluservski_Youoii_yu_Mur_MuMu_Grace060824_xd.geo.json",
		"png": ASSETS
		/ "多人组合"
		/ "Kuluservski_Youoii_yu_Mur_MuMu_Grace060824"
		/ "Kuluservski_Youoii_yu_Mur_MuMu_Grace060824_xd.png",
		"zh": "Kuluservski Youoii_yu Mur_MuMu Grace060824",
		"en": "Kuluservski Youoii_yu Mur_MuMu Grace060824",
		"sit": False,
		"players": ["Kuluservski", "Youoii_yu", "Mur_MuMu", "Grace060824"],
	},
	{
		"folder": "TopiseaNotFound_AaBo_duck_wSogee_M_Mewlamb",
		"stem": "TopiseaNotFound_AaBo_duck_wSogee_M_Mewlamb_xd",
		"geo": ASSETS
		/ "多人组合"
		/ "TopiseaNotFound_AaBo_duck_wSogee_M_Mewlamb"
		/ "TopiseaNotFound_AaBo_duck_wSogee_M_Mewlamb_xd.geo.json",
		"png": ASSETS
		/ "多人组合"
		/ "TopiseaNotFound_AaBo_duck_wSogee_M_Mewlamb"
		/ "TopiseaNotFound_AaBo_duck_wSogee_M_Mewlamb_xd.png",
		"zh": "TopiseaNotFound AaBo_duck wSogee_M Mewlamb",
		"en": "TopiseaNotFound AaBo_duck wSogee_M Mewlamb",
		"sit": False,
		"players": ["TopiseaNotFound", "AaBo_duck", "wSogee_M", "Mewlamb"],
	},
	{
		"folder": "XLT__Coin_MUMUXI123",
		"stem": "XLT__Coin_MUMUXI123_xd",
		"geo": CP_DIR / "XLT__Coin_MUMUXI123_xd.geo.json",
		"png": CP_DIR / "XLT__Coin_MUMUXI123_xd.png",
		"zh": "XLT__Coin MUMUXI123",
		"en": "XLT__Coin MUMUXI123",
		"sit": False,
		"players": ["XLT__Coin", "MUMUXI123"],
	},
	{
		"folder": "XLT__Coin_MUMUXI123",
		"stem": "XLT__Coin_MUMUXI123_xd_2",
		"geo": CP_DIR / "XLT__Coin_MUMUXI123_xd_2.geo.json",
		"png": CP_DIR / "XLT__Coin_MUMUXI123_xd_2.png",
		"zh": "XLT__Coin MUMUXI123 2",
		"en": "XLT__Coin MUMUXI123 2",
		"sit": False,
		"players": ["XLT__Coin", "MUMUXI123"],
	},
	{
		"folder": "二期物品",
		"stem": "christmas_hat",
		"geo": ITEMS_SRC / "一点都不像圣诞帽的圣诞帽" / "一点都不像圣诞帽的圣诞帽.geo.json",
		"png": ITEMS_SRC / "一点都不像圣诞帽的圣诞帽" / "一点都不像圣诞帽的圣诞帽.png",
		"zh": "一点都不像圣诞帽的圣诞帽",
		"en": "Christmas Hat",
		"sit": False,
	},
	{
		"folder": "二期物品",
		"stem": "odd_crown",
		"geo": ITEMS_SRC / "一点都不像王冠的王冠" / "一点都不像王冠的王冠.geo.json",
		"png": ITEMS_SRC / "一点都不像王冠的王冠" / "一点都不像王冠的王冠.png",
		"zh": "一点都不像王冠的王冠",
		"en": "Odd Crown",
		"sit": False,
	},
	{
		"folder": "二期物品",
		"stem": "hidden_goddess",
		"geo": ITEMS_SRC / "隐藏版女神像" / "隐藏版女神像.geo.json",
		"png": ITEMS_SRC / "隐藏版女神像" / "隐藏版女神像.png",
		"zh": "隐藏版女神像",
		"en": "Hidden Goddess",
		"sit": False,
	},
]

POOL_ANIMALS = [
	("书", "pool_book", "书", "Book"),
	("凋零", "pool_wither", "凋零", "Wither"),
	("小乌龟", "pool_turtle", "小乌龟", "Baby Turtle"),
	("小兔子", "pool_rabbit", "小兔子", "Baby Rabbit"),
	("小蝌蚪", "pool_tadpole", "小蝌蚪", "Tadpole"),
	("小北极熊", "pool_polar_bear", "小北极熊", "Baby Polar Bear"),
	("小熊猫", "pool_panda", "小熊猫", "Baby Panda"),
	("小猪灵", "pool_piglin", "小猪灵", "Baby Piglin"),
	("小僵尸猪灵", "pool_zombified_piglin", "小僵尸猪灵", "Baby Zombified Piglin"),
	("小鹦鹉螺", "pool_nautilus", "小鹦鹉螺", "Baby Nautilus"),
	("小嗅探兽", "pool_sniffer", "小嗅探兽", "Baby Sniffer"),
	("小海豚", "pool_dolphin", "小海豚", "Baby Dolphin"),
	("小疣猪兽", "pool_hoglin", "小疣猪兽", "Baby Hoglin"),
	("小犰狳", "pool_armadillo", "小犰狳", "Baby Armadillo"),
	("小荧光鱿鱼", "pool_glow_squid", "小荧光鱿鱼", "Baby Glow Squid"),
	("小狐狸", "pool_fox", "小狐狸", "Baby Fox"),
	("小炽足兽", "pool_strider", "小炽足兽", "Baby Strider"),
	("小僵尸村民", "pool_zombie_villager", "小僵尸村民", "Baby Zombie Villager"),
	("小鱿鱼", "pool_squid", "小鱿鱼", "Baby Squid"),
	("小山羊", "pool_goat", "小山羊", "Baby Goat"),
]

for _name, _stem, _zh, _en in POOL_ANIMALS:
	SKUS.append(
		{
			"folder": "二期扩池",
			"stem": _stem,
			"geo": POOL_SRC / f"{_name}.geo.json",
			"png": POOL_SRC / f"{_name}.png",
			"zh": _zh,
			"en": _en,
			"sit": False,
		}
	)


def write_json(path: Path, data) -> None:
	path.parent.mkdir(parents=True, exist_ok=True)
	path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def write_text(path: Path, text: str) -> None:
	path.parent.mkdir(parents=True, exist_ok=True)
	path.write_text(text.replace("\r\n", "\n"), encoding="utf-8")


def doll_jsons(item_id: str) -> None:
	write_json(
		RES / "assets" / NS / "items" / f"{item_id}.json",
		{
			"model": {
				"type": "minecraft:special",
				"base": f"{NS}:item/{item_id}",
				"model": {"type": "geckolib:geckolib"},
			}
		},
	)
	write_json(
		RES / "assets" / NS / "models" / "item" / f"{item_id}.json",
		{"parent": f"{NS}:item/doll_item", "textures": {"particle": f"{NS}:block/{item_id}"}},
	)
	write_json(
		RES / "assets" / NS / "models" / "block" / f"{item_id}.json",
		{"textures": {"particle": f"{NS}:block/{item_id}"}},
	)
	write_json(
		RES / "assets" / NS / "blockstates" / f"{item_id}.json",
		{
			"variants": {
				"facing=north,lit=false": {"model": f"{NS}:block/{item_id}"},
				"facing=north,lit=true": {"model": f"{NS}:block/{item_id}"},
				"facing=south,lit=false": {"model": f"{NS}:block/{item_id}"},
				"facing=south,lit=true": {"model": f"{NS}:block/{item_id}"},
				"facing=west,lit=false": {"model": f"{NS}:block/{item_id}"},
				"facing=west,lit=true": {"model": f"{NS}:block/{item_id}"},
				"facing=east,lit=false": {"model": f"{NS}:block/{item_id}"},
				"facing=east,lit=true": {"model": f"{NS}:block/{item_id}"},
			}
		},
	)
	write_json(
		RES / "data" / NS / "loot_table" / "blocks" / f"{item_id}.json",
		{
			"type": "minecraft:block",
			"pools": [
				{
					"bonus_rolls": 0.0,
					"conditions": [{"condition": "minecraft:survives_explosion"}],
					"entries": [{"type": "minecraft:item", "name": f"{NS}:{item_id}"}],
					"rolls": 1.0,
				}
			],
			"random_sequence": f"{NS}:blocks/{item_id}",
		},
	)


def append_tag(path: Path, ids: list[str]) -> None:
	data = json.loads(path.read_text(encoding="utf-8"))
	values = list(data.get("values", []))
	have = set(values)
	for item_id in ids:
		key = f"{NS}:{item_id}"
		if key not in have:
			values.append(key)
			have.add(key)
	data["values"] = values
	write_json(path, data)


def insert_lang(path: Path, entries: dict[str, str]) -> None:
	data = json.loads(path.read_text(encoding="utf-8"))
	for key, value in entries.items():
		data[key] = value
	write_json(path, data)


def java_string_list(names: list[str]) -> str:
	inner = ", ".join(f'"{name}"' for name in names)
	return f"List.of({inner})"


def write_catalog(skus: list[dict]) -> None:
	groups = [(sku["stem"].lower(), sku["players"]) for sku in skus if sku.get("players")]
	lines = [
		"package cc.fox.bcsfurnishings.doll;",
		"",
		"import java.util.List;",
		"import java.util.Map;",
		"",
		"/** Phase-2 dolls and placeable items. Creative tab 玩偶二期. Not in phase-1 gacha. */",
		"public final class Phase2DollCatalog {",
		"	public static final int JADE_TITLE_MAX = 22;",
		"	public static final int JADE_DETAIL_MAX = 36;",
		"",
		"	public static final List<DollEntry> ENTRIES = List.of(",
	]
	for i, sku in enumerate(skus):
		comma = "," if i < len(skus) - 1 else ""
		lines.append(f'\t\tentry("{sku["folder"]}", "{sku["stem"]}"){comma}')
	lines += [
		"	);",
		"",
	]
	if groups:
		lines.append("	private static final Map<String, List<String>> GROUP_PLAYERS = Map.ofEntries(")
		for i, (item_id, names) in enumerate(groups):
			comma = "," if i < len(groups) - 1 else ""
			lines.append(f'\t\tMap.entry("{item_id}", {java_string_list(names)}){comma}')
		lines.append("	);")
		lines.append("")
	lines += [
		"	private Phase2DollCatalog() {",
		"	}",
		"",
		"	public static List<String> groupPlayers(String id) {",
		"		List<String> names = GROUP_PLAYERS.get(id);",
		"		return names == null ? List.of() : names;",
		"	}",
		"",
		"	public static String ellipsize(String text, int maxChars) {",
		"		if (text == null || text.isEmpty()) {",
		"			return \"\";",
		"		}",
		"		if (text.length() <= maxChars) {",
		"			return text;",
		"		}",
		"		if (maxChars <= 1) {",
		"			return \"…\";",
		"		}",
		"		return text.substring(0, maxChars - 1) + \"…\";",
		"	}",
		"",
		"	private static DollEntry entry(String folder, String stem) {",
		"		return new DollEntry(folder, stem, stem.toLowerCase());",
		"	}",
		"}",
		"",
	]
	write_text(JAVA, "\n".join(lines))


def write_sit_recipe(item_id: str, player: str) -> None:
	write_json(
		RES / "data" / NS / "recipe" / f"{item_id}_to_head.json",
		{
			"type": "minecraft:stonecutting",
			"ingredient": f"{NS}:{item_id}",
			"result": {
				"count": 1,
				"id": "minecraft:player_head",
				"components": {"minecraft:profile": {"name": player}},
			},
		},
	)


def patch_doll_heads(ids: list[str]) -> None:
	path = RES / "data" / NS / "advancement" / "recipes" / "doll_heads.json"
	data = json.loads(path.read_text(encoding="utf-8"))
	recipes = list(data["rewards"]["recipes"])
	have = set(recipes)
	for item_id in ids:
		key = f"{NS}:{item_id}_to_head"
		if key not in have:
			recipes.append(key)
			have.add(key)
	data["rewards"]["recipes"] = recipes
	write_json(path, data)


def ensure_cp_pair() -> None:
	src_geo = CP_DIR / "XLT__Coin_MUMUXI123_xd.geo.json"
	dest_geo = CP_DIR / "XLT__Coin_MUMUXI123_xd_2.geo.json"
	if not dest_geo.is_file():
		shutil.copy2(src_geo, dest_geo)


def main() -> None:
	ensure_cp_pair()
	ids = []
	sit_ids = []
	zh = {
		"jade.bcs_furnishings.group_limited": "%s 的限定",
	}
	en = {
		"jade.bcs_furnishings.group_limited": "%s Limited",
	}
	for sku in SKUS:
		if not sku["geo"].is_file():
			raise FileNotFoundError(sku["geo"])
		if not sku["png"].is_file():
			raise FileNotFoundError(sku["png"])
		item_id = sku["stem"].lower()
		ids.append(item_id)
		geo_dest = RES / "assets" / NS / "geckolib" / "models" / "block" / f"{item_id}.geo.json"
		png_dest = RES / "assets" / NS / "textures" / "block" / f"{item_id}.png"
		geo_dest.parent.mkdir(parents=True, exist_ok=True)
		png_dest.parent.mkdir(parents=True, exist_ok=True)
		shutil.copy2(sku["geo"], geo_dest)
		shutil.copy2(sku["png"], png_dest)
		doll_jsons(item_id)
		zh[f"block.{NS}.{item_id}"] = sku["zh"]
		en[f"block.{NS}.{item_id}"] = sku["en"]
		if sku["sit"]:
			sit_ids.append(item_id)
			write_sit_recipe(item_id, sku["folder"])
		print(f"ok {item_id}")
	write_catalog(SKUS)
	append_tag(RES / "data" / NS / "tags" / "item" / "dolls.json", ids)
	append_tag(RES / "data" / NS / "tags" / "block" / "dolls.json", ids)
	if sit_ids:
		append_tag(RES / "data" / NS / "tags" / "item" / "sit_dolls.json", sit_ids)
		patch_doll_heads(sit_ids)
	insert_lang(RES / "assets" / NS / "lang" / "zh_cn.json", zh)
	insert_lang(RES / "assets" / NS / "lang" / "en_us.json", en)
	print(f"total {len(SKUS)}")


if __name__ == "__main__":
	main()
