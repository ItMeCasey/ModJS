"""Builds the VS Code extension in vscode-modjs/ and puts the .vsix into the mod jar's resources.

ModJS writes the bundled .vsix to <game folder>/modjs/vscode/ on launch (common/.../script/VsixBundle.java). Run this whenever the
extension changes (its version in vscode-modjs/package.json goes up first), then commit the new file. The build happens in a temporary
copy, so vscode-modjs/ gets no node_modules or out/ folders.
"""
import pathlib
import shutil
import subprocess
import sys
import tempfile

root = pathlib.Path(__file__).resolve().parent.parent
source = root / "vscode-modjs"
target = root / "common" / "src" / "main" / "resources" / "modjs" / "vscode"
npm = "npm.cmd" if sys.platform == "win32" else "npm"

with tempfile.TemporaryDirectory(prefix="modjs-vsix-") as tmp:
    work = pathlib.Path(tmp) / "ext"
    shutil.copytree(source, work, ignore=shutil.ignore_patterns("node_modules", "out", "*.vsix"))
    subprocess.run([npm, "ci", "--no-audit", "--no-fund"], cwd=work, check=True)
    subprocess.run([npm, "run", "package"], cwd=work, check=True)
    built = sorted(work.glob("modjs-*.vsix"))
    if len(built) != 1:
        sys.exit(f"expected one .vsix, found {len(built)}")
    target.mkdir(parents=True, exist_ok=True)
    for old in target.glob("modjs-*.vsix"):
        old.unlink()
    shutil.copy2(built[0], target / built[0].name)
    (target / "bundle.txt").write_text(built[0].name + "\n", encoding="utf-8")
    print("bundled", built[0].name, built[0].stat().st_size, "bytes")
