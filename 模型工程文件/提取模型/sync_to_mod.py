# Copy player-made .geo.json + PNG into the mod as dolls.
# Overlay-only textures are skipped. PNG without a matching geo is skipped.
from __future__ import annotations

import json
import shutil
from datetime import datetime
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SRC = Path(__file__).resolve().parent
RES = ROOT / "src" / "main" / "resources"
NS = "bcs_furnishings"
JAVA = ROOT / "src" / "main" / "java" / "cc" / "fox" / "bcsfurnishings" / "doll" / "ExtractedDollCatalog.java"
TRASH = ROOT / "已删除文件"

SKIP_STEMS = {
    "项圈",
    "项圈_幼年",
    "蛰针",
    "斑纹_白色",
    "斑纹_白色_幼年",
    "斑纹_白色大片",
    "斑纹_白色大片_幼年",
    "斑纹_白色斑点",
    "斑纹_白色斑点_幼年",
    "斑纹_黑色斑点",
    "斑纹_黑色斑点_幼年",
    "温带",
    "寒带",
}

FOLDER_EN = {
    "快乐恶魂": "happy_ghast",
    "悦灵": "allay",
    "牛": "cow",
    "狼": "wolf",
    "猪": "pig",
    "猫": "cat",
    "美西螈": "axolotl",
    "蜜蜂": "bee",
    "马": "horse",
    "鸡": "chicken",
}

FOLDER_EN_NAME = {
    "快乐恶魂": "Happy Ghast",
    "悦灵": "Allay",
    "牛": "Cow",
    "狼": "Wolf",
    "猪": "Pig",
    "猫": "Cat",
    "美西螈": "Axolotl",
    "蜜蜂": "Bee",
    "马": "Horse",
    "鸡": "Chicken",
}

TOKEN_EN = [
    ("英国短毛", "british_shorthair"),
    ("红虎斑", "red"),
    ("纯黑", "all_black"),
    ("白色大片", "whitefield"),
    ("白色斑点", "whitedots"),
    ("黑色斑点", "blackdots"),
    ("深棕色", "darkbrown"),
    ("快乐恶魂", "happy_ghast"),
    ("斑点", "spotted"),
    ("条纹", "striped"),
    ("栗色", "chestnut"),
    ("森林", "woods"),
    ("灰烬", "ashen"),
    ("苍白", "pale"),
    ("锈色", "rusty"),
    ("雪白", "snowy"),
    ("黑色", "black"),
    ("三花", "calico"),
    ("布偶", "ragdoll"),
    ("暹罗", "siamese"),
    ("杰利", "jellie"),
    ("波斯", "persian"),
    ("白色", "white"),
    ("虎斑", "tabby"),
    ("西服", "tuxedo"),
    ("项圈", "collar"),
    ("棕色", "brown"),
    ("粉色", "lucy"),
    ("蓝色", "blue"),
    ("金色", "gold"),
    ("青色", "cyan"),
    ("奶油色", "creamy"),
    ("温带", "temperate"),
    ("寒带", "cold"),
    ("幼年", "baby"),
    ("愤怒", "angry"),
    ("驯服", "tamed"),
    ("携粉", "nectar"),
    ("普通", "normal"),
    ("蛰针", "stinger"),
    ("灰色", "gray"),
    ("悦灵", "allay"),
]

TOKEN_EN_NAME = {
    "british_shorthair": "British Shorthair",
    "all_black": "All Black",
    "happy_ghast": "Happy Ghast",
    "darkbrown": "Dark Brown",
    "whitefield": "Whitefield",
    "whitedots": "White Dots",
    "blackdots": "Black Dots",
}


def stem_tokens(stem: str) -> list[str]:
    rest = stem
    tokens: list[str] = []
    while rest:
        if rest.startswith("_"):
            rest = rest[1:]
            continue
        matched = None
        for zh, en in TOKEN_EN:
            if rest.startswith(zh):
                matched = (zh, en)
                break
        if matched is None:
            raise ValueError(f"unmapped token in {stem!r} leftover {rest!r}")
        tokens.append(matched[1])
        rest = rest[len(matched[0]) :]
    return tokens


def make_id(folder: str, stem: str) -> str:
    folder_en = FOLDER_EN[folder]
    tokens = [t for t in stem_tokens(stem) if t != "normal"]
    if tokens and tokens[0] == folder_en:
        tokens = tokens[1:]
    return "_".join(["mob", folder_en, *tokens])


def zh_name(folder: str, stem: str) -> str:
    tokens = []
    rest = stem
    while rest:
        if rest.startswith("_"):
            rest = rest[1:]
            continue
        matched = None
        for zh, _en in TOKEN_EN:
            if rest.startswith(zh):
                matched = zh
                break
        if matched is None:
            raise ValueError(stem)
        if matched not in {folder, "普通"}:
            tokens.append(matched)
        rest = rest[len(matched) :]
    if not tokens:
        return folder
    return folder + " " + " ".join(tokens)


def en_name(folder: str, stem: str) -> str:
    folder_name = FOLDER_EN_NAME[folder]
    tokens = [t for t in stem_tokens(stem) if t not in {"normal", FOLDER_EN[folder]}]
    pretty = [TOKEN_EN_NAME.get(t, t.replace("_", " ").title()) for t in tokens]
    if not pretty:
        return folder_name
    return folder_name + " " + " ".join(pretty)


def pick_geo(folder: str, stem: str, geos: list[str]) -> str | None:
    exact = f"{stem}.geo.json"
    if exact in geos:
        return exact
    want_baby = "幼年" in stem
    if want_baby:
        for name in (
            f"{folder}幼年.geo.json",
            f"{folder}_幼年.geo.json",
            "幼年.geo.json",
            "乐魂幼年.geo.json",
        ):
            if name in geos:
                return name
        babies = [g for g in geos if "幼年" in g]
        if len(babies) == 1:
            return babies[0]
        return None
    for name in (f"{folder}.geo.json",):
        if name in geos:
            return name
    adults = [g for g in geos if "幼年" not in g]
    if len(adults) == 1:
        return adults[0]
    return None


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
    variants = {}
    for facing in ("north", "south", "west", "east"):
        for lit in ("false", "true"):
            variants[f"facing={facing},lit={lit}"] = {"model": f"{NS}:block/{item_id}"}
    write_json(RES / "assets" / NS / "blockstates" / f"{item_id}.json", {"variants": variants})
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


def move_to_trash(src: Path) -> None:
    rel = src.relative_to(ROOT)
    dest = TRASH / rel
    dest.parent.mkdir(parents=True, exist_ok=True)
    if dest.exists():
        dest = dest.with_name(dest.name + "." + datetime.now().strftime("%Y%m%d-%H%M%S"))
    shutil.move(str(src), str(dest))


def retire_old_mob_assets() -> int:
    moved = 0
    for path in sorted(RES.rglob("mob_*")):
        if not path.is_file():
            continue
        move_to_trash(path)
        moved += 1
    return moved


def collect_skus() -> tuple[list[dict], list[str]]:
    skus = []
    skipped = []
    for folder_dir in sorted((p for p in SRC.iterdir() if p.is_dir()), key=lambda p: p.name):
        folder = folder_dir.name
        if folder not in FOLDER_EN:
            continue
        geos = [p.name for p in folder_dir.glob("*.geo.json")]
        pngs = sorted(p.stem for p in folder_dir.glob("*.png"))
        for stem in pngs:
            if stem in SKIP_STEMS:
                skipped.append(f"{folder}/{stem} overlay")
                continue
            geo_name = pick_geo(folder, stem, geos)
            if geo_name is None:
                skipped.append(f"{folder}/{stem} no geo")
                continue
            skus.append(
                {
                    "folder": folder,
                    "stem": stem,
                    "id": make_id(folder, stem),
                    "geo": folder_dir / geo_name,
                    "png": folder_dir / f"{stem}.png",
                    "zh": zh_name(folder, stem),
                    "en": en_name(folder, stem),
                    "catalog_folder": f"提取模型/{folder}",
                }
            )
    return skus, skipped


def write_catalog(skus: list[dict]) -> None:
    lines = [
        "package cc.fox.bcsfurnishings.doll;",
        "",
        "import java.util.List;",
        "import java.util.Set;",
        "import java.util.stream.Collectors;",
        "",
        "/** Vanilla-style dolls from {@code 模型工程文件/提取模型}. Gacha junk pool. */",
        "public final class ExtractedDollCatalog {",
        "	public static final List<DollEntry> ENTRIES = List.of(",
    ]
    for i, sku in enumerate(skus):
        comma = "," if i < len(skus) - 1 else ""
        lines.append(f'\t\tentry("{sku["catalog_folder"]}", "{sku["id"]}"){comma}')
    lines += [
        "	);",
        "",
        "	private ExtractedDollCatalog() {",
        "	}",
        "",
        "	public static Set<String> ids() {",
        "		return ENTRIES.stream().map(DollEntry::id).collect(Collectors.toUnmodifiableSet());",
        "	}",
        "",
        "	private static DollEntry entry(String folder, String id) {",
        "		return new DollEntry(folder, id, id);",
        "	}",
        "}",
        "",
    ]
    write_text(JAVA, "\n".join(lines))


def rewrite_lang(path: Path, entries: dict[str, str]) -> None:
    data = json.loads(path.read_text(encoding="utf-8"))
    for key in [k for k in data if k.startswith(f"block.{NS}.mob_")]:
        del data[key]
    data.update(entries)
    write_json(path, data)


def rewrite_tag(path: Path, ids: list[str]) -> None:
    data = json.loads(path.read_text(encoding="utf-8"))
    kept = [v for v in data["values"] if not str(v).startswith(f"{NS}:mob_")]
    kept.extend(f"{NS}:{item_id}" for item_id in ids)
    data["values"] = kept
    write_json(path, data)


def copy_geo(src: Path, dest: Path, identifier: str) -> None:
    geo = json.loads(src.read_text(encoding="utf-8"))
    geo["minecraft:geometry"][0]["description"]["identifier"] = identifier
    write_json(dest, geo)


def main() -> None:
    moved = retire_old_mob_assets()
    print(f"moved {moved} old mob_* files")
    skus, skipped = collect_skus()
    for line in skipped:
        print("skip", line)
    for sku in skus:
        item_id = sku["id"]
        copy_geo(
            sku["geo"],
            RES / "assets" / NS / "geckolib" / "models" / "block" / f"{item_id}.geo.json",
            "geometry." + item_id,
        )
        dest_png = RES / "assets" / NS / "textures" / "block" / f"{item_id}.png"
        dest_png.parent.mkdir(parents=True, exist_ok=True)
        dest_png.write_bytes(sku["png"].read_bytes())
        doll_jsons(item_id)
        print(f"ok {item_id} <- {sku['folder']}/{sku['stem']} geo={sku['geo'].name}")
    write_catalog(skus)
    ids = [s["id"] for s in skus]
    rewrite_tag(RES / "data" / NS / "tags" / "item" / "dolls.json", ids)
    rewrite_tag(RES / "data" / NS / "tags" / "block" / "dolls.json", ids)
    rewrite_lang(RES / "assets" / NS / "lang" / "zh_cn.json", {f"block.{NS}.{s['id']}": s["zh"] for s in skus})
    rewrite_lang(RES / "assets" / NS / "lang" / "en_us.json", {f"block.{NS}.{s['id']}": s["en"] for s in skus})
    print(f"total {len(skus)}")


if __name__ == "__main__":
    main()
