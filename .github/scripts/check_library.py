#!/usr/bin/env python3
"""Validates all bundled ModJS library packages and verifies sync with examples/."""

import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
LIB_DIR = ROOT / "common" / "src" / "main" / "resources" / "modjs_library"


def main() -> int:
    # 1. Verify sync_library.py produces zero diff against committed modjs_library
    sync = subprocess.run([sys.executable, str(ROOT / "scripts" / "sync_library.py")], cwd=ROOT)
    if sync.returncode != 0:
        return sync.returncode

    diff = subprocess.run(
        ["git", "diff", "--exit-code", "common/src/main/resources/modjs_library/"],
        cwd=ROOT,
        capture_output=True,
        text=True,
    )
    if diff.returncode != 0:
        print("ERROR: modjs_library/ is out of sync with examples/. Run `python scripts/sync_library.py` and commit.")
        print(diff.stdout)
        return 1

    # 2. Validate index.json and every modjs-pack.json
    index_file = LIB_DIR / "index.json"
    if not index_file.exists():
        print(f"ERROR: Missing {index_file}")
        return 1
    index = json.loads(index_file.read_text(encoding="utf-8"))
    if not isinstance(index, list) or not index:
        print("ERROR: index.json must be a non-empty JSON array")
        return 1

    js_files: list[Path] = []
    for pkg_id in index:
        pkg_dir = LIB_DIR / pkg_id
        manifest_path = pkg_dir / "modjs-pack.json"
        if not manifest_path.exists():
            print(f"ERROR: Missing manifest {manifest_path}")
            return 1
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
        for req in ("id", "name", "version", "description", "sides", "files"):
            if req not in manifest:
                print(f"ERROR: {manifest_path} missing required field '{req}'")
                return 1
        if manifest["id"] != pkg_id:
            print(f"ERROR: {manifest_path} id '{manifest['id']}' != folder '{pkg_id}'")
            return 1
        for rel in manifest["files"]:
            target = pkg_dir / rel
            if not target.is_file():
                print(f"ERROR: {manifest_path} references missing file '{rel}'")
                return 1
            if target.suffix == ".js":
                js_files.append(target)

    # 3. Syntax-check every .js file with Node
    for js in js_files:
        chk = subprocess.run(["node", "--check", str(js)], capture_output=True, text=True)
        if chk.returncode != 0:
            print(f"ERROR: JS syntax check failed for {js}:\n{chk.stderr}")
            return 1

    print(f"OK: validated {len(index)} library package(s) and {len(js_files)} JS file(s).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
