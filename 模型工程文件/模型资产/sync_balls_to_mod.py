# Register ball / stayball PNGs as decorative player-head blocks using those textures.
from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SRC = Path(__file__).resolve().parent
RES = ROOT / "src" / "main" / "resources"
NS = "bcs_furnishings"
JAVA = ROOT / "src" / "main" / "java" / "cc" / "fox" / "bcsfurnishings" / "doll" / "BallDollCatalog.java"

SKIP_FOLDERS = {"未分配", "多人组合"}


def write_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def write_text(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text.replace("\r\n", "\n"), encoding="utf-8")


def is_ball_id(item_id: str) -> bool:
    return item_id.endswith("_stayball") or item_id.endswith("_ball")


def collect_skus() -> list[dict]:
    skus = []
    for folder_dir in sorted((p for p in SRC.iterdir() if p.is_dir()), key=lambda p: p.name.casefold()):
        folder = folder_dir.name
        if folder in SKIP_FOLDERS:
            continue
        pngs = []
        for png in folder_dir.glob("*.png"):
            stem = png.stem
            if stem.endswith("_stayball") or stem.endswith("_ball"):
                pngs.append(png)
        pngs.sort(
            key=lambda p: (
                0 if p.stem.endswith("_ball") and not p.stem.endswith("_stayball") else 1,
                p.stem.casefold(),
            )
        )
        for png in pngs:
            stem = png.stem
            kind = "stayball" if stem.endswith("_stayball") else "ball"
            skus.append(
                {
                    "folder": folder,
                    "stem": stem,
                    "id": stem.lower(),
                    "png": png,
                    "kind": kind,
                    "zh": f"{folder} {'呆球' if kind == 'stayball' else '球'}",
                    "en": f"{folder} {'Stay Ball' if kind == 'stayball' else 'Ball'}",
                }
            )
    return skus


def skull_geo(identifier: str) -> dict:
    head_uv = {
        "north": {"uv": [8, 8], "uv_size": [8, 8]},
        "east": {"uv": [0, 8], "uv_size": [8, 8]},
        "south": {"uv": [24, 8], "uv_size": [8, 8]},
        "west": {"uv": [16, 8], "uv_size": [8, 8]},
        "up": {"uv": [8, 0], "uv_size": [8, 8]},
        "down": {"uv": [16, 8], "uv_size": [8, -8]},
    }
    hat_uv = {
        "north": {"uv": [40, 8], "uv_size": [8, 8]},
        "east": {"uv": [32, 8], "uv_size": [8, 8]},
        "south": {"uv": [56, 8], "uv_size": [8, 8]},
        "west": {"uv": [48, 8], "uv_size": [8, 8]},
        "up": {"uv": [40, 0], "uv_size": [8, 8]},
        "down": {"uv": [48, 8], "uv_size": [8, -8]},
    }
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": identifier,
                    "texture_width": 64,
                    "texture_height": 64,
                    "visible_bounds_width": 2,
                    "visible_bounds_height": 1.5,
                    "visible_bounds_offset": [0, 0.25, 0],
                },
                "bones": [
                    {
                        "name": "bone3",
                        "pivot": [0, 0, 0],
                    },
                    {
                        "name": "Head",
                        "parent": "bone3",
                        "pivot": [0, 0, 0],
                        "cubes": [
                            {
                                "origin": [-4, 0, -4],
                                "size": [8, 8, 8],
                                "uv": head_uv,
                            },
                            {
                                "origin": [-4, 0, -4],
                                "size": [8, 8, 8],
                                "inflate": 0.3,
                                "uv": hat_uv,
                            },
                        ],
                    },
                ],
            }
        ],
    }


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
        {"parent": f"{NS}:item/ball_item", "textures": {"particle": f"{NS}:block/{item_id}"}},
    )
    write_json(
        RES / "assets" / NS / "models" / "block" / f"{item_id}.json",
        {"textures": {"particle": f"{NS}:block/{item_id}"}},
    )
    write_json(
        RES / "assets" / NS / "blockstates" / f"{item_id}.json",
        {"variants": {"": {"model": f"{NS}:block/{item_id}"}}},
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


def write_catalog(skus: list[dict]) -> None:
    lines = [
        "package cc.fox.bcsfurnishings.doll;",
        "",
        "import java.util.List;",
        "import java.util.Set;",
        "import java.util.stream.Collectors;",
        "",
        "/** Ball-series decorative heads from {@code 模型工程文件/模型资产}. Folder is PROFILE name for statues only. */",
        "public final class BallDollCatalog {",
        "	public static final List<DollEntry> ENTRIES = List.of(",
    ]
    for i, sku in enumerate(skus):
        comma = "," if i < len(skus) - 1 else ""
        lines.append(f'\t\tentry("{sku["folder"]}", "{sku["stem"]}"){comma}')
    lines += [
        "	);",
        "",
        "	private BallDollCatalog() {",
        "	}",
        "",
        "	public static Set<String> ids() {",
        "		return ENTRIES.stream().map(DollEntry::id).collect(Collectors.toUnmodifiableSet());",
        "	}",
        "",
        "	private static DollEntry entry(String folder, String stem) {",
        "		return new DollEntry(folder, stem, stem.toLowerCase());",
        "	}",
        "}",
        "",
    ]
    write_text(JAVA, "\n".join(lines))


def write_ball_tags(ids: list[str]) -> None:
    values = [f"{NS}:{item_id}" for item_id in ids]
    write_json(RES / "data" / NS / "tags" / "item" / "ball_heads.json", {"replace": False, "values": values})
    write_json(RES / "data" / NS / "tags" / "block" / "ball_heads.json", {"replace": False, "values": values})


def write_statue_recipes() -> None:
    for slim, item_id in ((False, "player_statue"), (True, "player_statue_slim")):
        name = "player_statue_slim_from_ball" if slim else "player_statue_from_ball"
        write_json(
            RES / "data" / NS / "recipe" / f"{name}.json",
            {
                "type": f"{NS}:player_statue_stonecutting",
                "ingredient": f"#{NS}:ball_heads",
                "result": {
                    "count": 1,
                    "id": f"{NS}:{item_id}",
                    "components": {
                        "minecraft:item_name": {"translate": f"block.{NS}.{item_id}"}
                    },
                },
            },
        )


def is_ball_lang_key(key: str) -> bool:
    for prefix in (f"block.{NS}.", f"item.{NS}."):
        if key.startswith(prefix) and is_ball_id(key[len(prefix) :]):
            return True
    return False


def rewrite_lang(path: Path, block_entries: dict[str, str], item_entries: dict[str, str]) -> None:
    data = json.loads(path.read_text(encoding="utf-8"))
    items = [(k, v) for k, v in data.items() if not is_ball_lang_key(k)]
    cut = next((i for i, (k, _) in enumerate(items) if k.startswith(f"block.{NS}.mob_")), len(items))
    insert = list(item_entries.items()) + list(block_entries.items())
    write_json(path, dict(items[:cut] + insert + items[cut:]))


def strip_doll_tag(path: Path, ids: set[str]) -> None:
    if not path.is_file():
        return
    data = json.loads(path.read_text(encoding="utf-8"))
    data["values"] = [v for v in data["values"] if str(v).split(":", 1)[-1] not in ids]
    write_json(path, data)


def main() -> None:
    skus = collect_skus()
    if not skus:
        raise SystemExit("no *_ball.png / *_stayball.png under 模型资产")
    ids = [s["id"] for s in skus]
    for sku in skus:
        item_id = sku["id"]
        write_json(
            RES / "assets" / NS / "geckolib" / "models" / "block" / f"{item_id}.geo.json",
            skull_geo("geometry." + item_id),
        )
        dest_png = RES / "assets" / NS / "textures" / "block" / f"{item_id}.png"
        dest_png.parent.mkdir(parents=True, exist_ok=True)
        dest_png.write_bytes(sku["png"].read_bytes())
        doll_jsons(item_id)
        print(f"ok {item_id} texture={sku['folder']}/{sku['stem']} profile={sku['folder']}")
    write_catalog(skus)
    strip_doll_tag(RES / "data" / NS / "tags" / "item" / "dolls.json", set(ids))
    strip_doll_tag(RES / "data" / NS / "tags" / "block" / "dolls.json", set(ids))
    write_ball_tags(ids)
    write_statue_recipes()
    rewrite_lang(
        RES / "assets" / NS / "lang" / "zh_cn.json",
        {f"block.{NS}.{s['id']}": s["zh"] for s in skus},
        {f"item.{NS}.{s['id']}": s["zh"] for s in skus},
    )
    rewrite_lang(
        RES / "assets" / NS / "lang" / "en_us.json",
        {f"block.{NS}.{s['id']}": s["en"] for s in skus},
        {f"item.{NS}.{s['id']}": s["en"] for s in skus},
    )
    print(f"total {len(skus)}")


if __name__ == "__main__":
    main()
