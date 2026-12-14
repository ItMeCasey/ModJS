#!/usr/bin/env python3
"""Bundles ModJS examples into common/src/main/resources/modjs_library/ as versioned packages."""

import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
EXAMPLES = ROOT / "examples"
OUT = ROOT / "common" / "src" / "main" / "resources" / "modjs_library"

PACKAGES = [
    {
        "id": "ingame-info",
        "name": "InGame Info HUD",
        "version": "1.0.0",
        "description": "InGame Info XML-style HUD showing coordinates, biome, light, time, FPS, gear, and target block, with a built-in settings screen (press O).",
        "author": "ModJS",
        "tags": ["hud", "client", "ui"],
        "sides": ["client"],
        "requires_restart": True,
        "settings_screen": "ingame_info_settings",
        "sources": [
            ("ingame-info/client_scripts/ingame_info.js", "client_scripts/ingame_info.js"),
        ],
    },
    {
        "id": "vein-miner",
        "name": "Vein Miner",
        "version": "1.0.0",
        "description": "Hold grave (`) while looking at a log to outline and vein-mine the whole tree.",
        "author": "ModJS",
        "tags": ["gameplay", "mining", "client", "server"],
        "sides": ["client", "server"],
        "requires_restart": True,
        "sources": [
            ("vein-miner/vein_miner_client.js", "client_scripts/vein_miner_client.js"),
            ("vein-miner/vein_miner_server.js", "server_scripts/vein_miner_server.js"),
        ],
    },
    {
        "id": "block-info",
        "name": "Block & Entity Info",
        "version": "1.0.0",
        "description": "Adds custom look-at info lines, progress bars, and icons for Jade and Show Me What This Is.",
        "author": "ModJS",
        "tags": ["tooltip", "jade", "smwti"],
        "sides": ["startup"],
        "requires_restart": True,
        "sources": [
            ("block-info/startup_scripts/block_info.js", "startup_scripts/block_info.js"),
        ],
    },
    {
        "id": "client-hud",
        "name": "Simple HUD & Keybinds",
        "version": "1.0.0",
        "description": "Minimalist welcome HUD banner and rebindable keybinding example (G).",
        "author": "ModJS",
        "tags": ["hud", "client", "keybinds"],
        "sides": ["client"],
        "requires_restart": True,
        "sources": [
            ("client/client_scripts/hud.js", "client_scripts/hud.js"),
            ("client/client_scripts/keys.js", "client_scripts/keys.js"),
        ],
    },
    {
        "id": "config-example",
        "name": "Typed Config Example",
        "version": "1.0.0",
        "description": "Demonstrates Config.register() with numbers, choices, lists, nested groups, and live reload callbacks.",
        "author": "ModJS",
        "tags": ["config", "server"],
        "sides": ["server"],
        "requires_restart": False,
        "sources": [
            ("config/config_example.js", "server_scripts/config_example.js"),
        ],
    },
    {
        "id": "entities-example",
        "name": "Custom Mobs Example",
        "version": "1.0.0",
        "description": "Registers Ruby Golem and Ruby Pig entities with custom AI, stats, and models.",
        "author": "ModJS",
        "tags": ["entities", "mobs", "startup"],
        "sides": ["startup"],
        "requires_restart": True,
        "sources": [
            ("entities/entities_example.js", "startup_scripts/entities_example.js"),
        ],
    },
    {
        "id": "namespaces",
        "name": "Custom Namespaces",
        "version": "1.0.0",
        "description": "Registers blocks and items under custom mod namespaces with bundled textures.",
        "author": "ModJS",
        "tags": ["registry", "assets", "startup"],
        "sides": ["startup"],
        "requires_restart": True,
        "sources": [
            ("namespaces/startup_scripts/namespaces.js", "startup_scripts/namespaces.js"),
            ("namespaces/assets", "assets"),
        ],
    },
    {
        "id": "registry-example",
        "name": "Registry Showcase",
        "version": "1.0.0",
        "description": "Registers a creative tab, items, tools, armor, blocks, slabs, stairs, and a fluid.",
        "author": "ModJS",
        "tags": ["registry", "items", "blocks", "startup"],
        "sides": ["startup"],
        "requires_restart": True,
        "sources": [
            ("registry/startup_scripts/registry_example.js", "startup_scripts/registry_example.js"),
        ],
    },
    {
        "id": "villagers-example",
        "name": "Villager Trades",
        "version": "1.0.0",
        "description": "Adds, replaces, and removes villager profession trades and wandering trader offers.",
        "author": "ModJS",
        "tags": ["villagers", "trades", "server"],
        "sides": ["server"],
        "requires_restart": False,
        "sources": [
            ("villagers/villagers_example.js", "server_scripts/villagers_example.js"),
        ],
    },
    {
        "id": "world-overlay",
        "name": "World Block Overlays",
        "version": "1.0.0",
        "description": "Demo Smelter block with floating 3D in-world progress bar, item icon, and texture badge.",
        "author": "ModJS",
        "tags": ["overlay", "blocks", "client", "startup"],
        "sides": ["startup", "client"],
        "requires_restart": True,
        "sources": [
            ("world-overlay/startup_scripts/demo_smelter.js", "startup_scripts/demo_smelter.js"),
            ("world-overlay/client_scripts/world_overlay.js", "client_scripts/world_overlay.js"),
            ("world-overlay/assets", "assets"),
        ],
    },
    {
        "id": "world-recipes",
        "name": "In-World Crafting",
        "version": "1.0.0",
        "description": "Demonstrates in-world block interaction, item tossing, and fluid crafting recipes.",
        "author": "ModJS",
        "tags": ["recipes", "server"],
        "sides": ["server"],
        "requires_restart": False,
        "sources": [
            ("world-recipes/server_scripts/world_recipes.js", "server_scripts/world_recipes.js"),
        ],
    },
    {
        "id": "light-overlay",
        "name": "Light Level Overlay",
        "version": "1.0.2",
        "description": "Highlights nearby spawnable blocks (red for light 0, yellow for 1-7). Press F7 to toggle or configure via Settings.",
        "author": "ModJS",
        "tags": ["overlay", "utility", "client"],
        "sides": ["client"],
        "requires_restart": True,
        "settings_screen": "light_overlay_settings",
        "sources": [
            ("light-overlay/client_scripts/light_overlay.js", "client_scripts/light_overlay.js"),
        ],
    },
    {
        "id": "durability-hud",
        "name": "Armor & Durability HUD",
        "version": "1.0.1",
        "description": "Displays equipped armor and held item durability with pulsing warnings and an adjustable screen position.",
        "author": "ModJS",
        "tags": ["hud", "gear", "client"],
        "sides": ["client"],
        "requires_restart": False,
        "settings_screen": "durability_hud_settings",
        "sources": [
            ("durability-hud/client_scripts/durability_hud.js", "client_scripts/durability_hud.js"),
        ],
    },
    {
        "id": "death-marker",
        "name": "Death Waypoint",
        "version": "1.0.0",
        "description": "Marks your last death coordinates with a floating in-world label and HUD distance indicator until you return (K to clear).",
        "author": "ModJS",
        "tags": ["waypoint", "utility", "client", "server"],
        "sides": ["client", "server"],
        "requires_restart": True,
        "sources": [
            ("death-marker/server_scripts/death_marker_server.js", "server_scripts/death_marker_server.js"),
            ("death-marker/client_scripts/death_marker_client.js", "client_scripts/death_marker_client.js"),
        ],
    },
    {
        "id": "easy-harvest",
        "name": "Right-Click Harvest",
        "version": "1.0.0",
        "description": "Right-click mature crops (wheat, carrots, potatoes, beetroots, nether wart) to harvest and automatically replant.",
        "author": "ModJS",
        "tags": ["farming", "qol", "server"],
        "sides": ["server"],
        "requires_restart": False,
        "sources": [
            ("easy-harvest/server_scripts/easy_harvest.js", "server_scripts/easy_harvest.js"),
        ],
    },
    {
        "id": "fast-leaf-decay",
        "name": "Fast Leaf Decay",
        "version": "1.0.0",
        "description": "Rapidly decays unsupported tree leaves after logs are chopped, with configurable delay and radius.",
        "author": "ModJS",
        "tags": ["trees", "qol", "server"],
        "sides": ["server"],
        "requires_restart": False,
        "sources": [
            ("fast-leaf-decay/server_scripts/fast_leaf_decay.js", "server_scripts/fast_leaf_decay.js"),
        ],
    },
    {
        "id": "waypoints",
        "name": "Personal Waypoints",
        "version": "1.0.0",
        "description": "Save named coordinates (press M or Settings) and display floating in-world markers with HUD distances.",
        "author": "ModJS",
        "tags": ["waypoint", "hud", "client"],
        "sides": ["client"],
        "requires_restart": True,
        "settings_screen": "waypoints_menu",
        "sources": [
            ("waypoints/client_scripts/waypoints.js", "client_scripts/waypoints.js"),
        ],
    },
    {
        "id": "target-health",
        "name": "Target Mob Health Bar",
        "version": "1.0.0",
        "description": "Displays a smooth top-center HP bar and name for the living mob or player under your crosshair.",
        "author": "ModJS",
        "tags": ["hud", "combat", "client"],
        "sides": ["client"],
        "requires_restart": False,
        "sources": [
            ("target-health/client_scripts/target_health.js", "client_scripts/target_health.js"),
        ],
    },
    {
        "id": "welcome-kit",
        "name": "Welcome & Starter Kit",
        "version": "1.0.0",
        "description": "Opens a welcome screen on a player's first join so they can pick a Miner, Builder, or Explorer starter kit.",
        "author": "ModJS",
        "tags": ["welcome", "kits", "client", "server"],
        "sides": ["client", "server"],
        "requires_restart": False,
        "sources": [
            ("welcome-kit/server_scripts/welcome_kit_server.js", "server_scripts/welcome_kit_server.js"),
            ("welcome-kit/client_scripts/welcome_kit_client.js", "client_scripts/welcome_kit_client.js"),
        ],
    },
    {
        "id": "chunk-bounds",
        "name": "Chunk Bounds Viewer",
        "version": "1.0.2",
        "description": "Shows the full chunk as a red outline with a yellow grid. Press F9 to toggle.",
        "author": "ModJS",
        "tags": ["utility", "overlay", "client"],
        "sides": ["client"],
        "requires_restart": True,
        "sources": [
            ("chunk-bounds/client_scripts/chunk_bounds.js", "client_scripts/chunk_bounds.js"),
        ],
    },
    {
        "id": "inventory-qol",
        "name": "Auto-Refill Hand",
        "version": "1.0.0",
        "description": "Automatically pulls a matching block stack from your inventory when the stack in your main hand runs out.",
        "author": "ModJS",
        "tags": ["qol", "building", "server"],
        "sides": ["server"],
        "requires_restart": False,
        "sources": [
            ("inventory-qol/server_scripts/inventory_qol.js", "server_scripts/inventory_qol.js"),
        ],
    },
    {
        "id": "auto-equip",
        "name": "Auto-Equip Armor Stand",
        "version": "1.0.0",
        "description": "Shift+right-click an armor stand to instantly swap your worn armor with the armor on the stand.",
        "author": "ModJS",
        "tags": ["qol", "armor", "server"],
        "sides": ["server"],
        "requires_restart": False,
        "sources": [
            ("auto-equip/server_scripts/auto_equip.js", "server_scripts/auto_equip.js"),
        ],
    },
    {
        "id": "no-crop-trample",
        "name": "Crop Trample Prevention",
        "version": "1.0.0",
        "description": "Prevents players and mobs from trampling farmland into dirt (configurable for players-only).",
        "author": "ModJS",
        "tags": ["farming", "qol", "server"],
        "sides": ["server"],
        "requires_restart": False,
        "sources": [
            ("no-crop-trample/server_scripts/no_crop_trample.js", "server_scripts/no_crop_trample.js"),
        ],
    },
    {
        "id": "sign-editor",
        "name": "Sign Editor",
        "version": "1.0.0",
        "description": "Right-click any sign (even if waxed) to open its text editor directly without breaking or re-placing it.",
        "author": "ModJS",
        "tags": ["qol", "building", "server"],
        "sides": ["server"],
        "requires_restart": False,
        "sources": [
            ("sign-editor/server_scripts/sign_editor.js", "server_scripts/sign_editor.js"),
        ],
    },
    {
        "id": "twerk-grow",
        "name": "Twerk to Grow",
        "version": "1.0.0",
        "description": "Sneaking rapidly near saplings or crops applies bonemeal growth around you (trees, crops, radius, and chance configurable).",
        "author": "ModJS",
        "tags": ["farming", "trees", "qol", "server"],
        "sides": ["server"],
        "requires_restart": False,
        "sources": [
            ("twerk-grow/server_scripts/twerk_grow.js", "server_scripts/twerk_grow.js"),
        ],
    },
]


def copy_entry(src_rel: str, dst_rel: str, pkg_dir: Path, files_out: list[str]) -> None:
    src = EXAMPLES / src_rel
    if not src.exists():
        raise FileNotFoundError(f"Missing example source: {src}")
    if src.is_dir():
        for child in sorted(src.rglob("*")):
            if child.is_file():
                rel = child.relative_to(src)
                target_rel = (Path(dst_rel) / rel).as_posix()
                dest = pkg_dir / target_rel
                dest.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy2(child, dest)
                files_out.append(target_rel)
    else:
        target_rel = Path(dst_rel).as_posix()
        dest = pkg_dir / target_rel
        dest.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(src, dest)
        files_out.append(target_rel)


def main() -> None:
    if OUT.exists():
        shutil.rmtree(OUT)
    OUT.mkdir(parents=True, exist_ok=True)

    index = []
    for pkg in PACKAGES:
        pkg_id = pkg["id"]
        pkg_dir = OUT / pkg_id
        pkg_dir.mkdir(parents=True, exist_ok=True)
        files_out: list[str] = []
        for src_rel, dst_rel in pkg["sources"]:
            copy_entry(src_rel, dst_rel, pkg_dir, files_out)

        manifest = {
            "id": pkg_id,
            "name": pkg["name"],
            "version": pkg["version"],
            "description": pkg["description"],
            "author": pkg["author"],
            "tags": pkg["tags"],
            "sides": pkg["sides"],
            "requires_restart": pkg["requires_restart"],
            "files": files_out,
        }
        if "settings_screen" in pkg:
            manifest["settings_screen"] = pkg["settings_screen"]

        (pkg_dir / "modjs-pack.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
        index.append(pkg_id)

    (OUT / "index.json").write_text(json.dumps(index, indent=2) + "\n", encoding="utf-8")
    print(f"Bundled {len(index)} packages into {OUT}")


if __name__ == "__main__":
    main()
