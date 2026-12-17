#!/usr/bin/env python3
"""Makes modjs/names.txt.gz for the 1.20.1 builds from the mappings Gradle already built.

A real Minecraft 1.20.1 game only has Forge's own member names (m_82127_, f_42415_). Scripts use the official names (Commands.literal,
Items.DIAMOND), so the 1.20.1 jars ship this table and the script engine translates (see script/names/NameMap.java).

Run from the repository root after `cd forge-1.20.1 && ./gradlew createSrgToMcp`:
    python scripts/gen_name_map.py
It reads forge-1.20.1/build/createSrgToMcp/output.srg and writes the same resource into forge-1.20.1 and neoforge-1.20.1.

A real Fabric 1.20.1 or 1.21.1 game has intermediary names for classes as well as members (net.minecraft.class_1792, method_7909).
Their tables come from the mappings Loom built. Run a build of the module first, then:
    python scripts/gen_name_map.py fabric-1.21.1
    python scripts/gen_name_map.py fabric-1.20.1
"""
import gzip
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRG = ROOT / "forge-1.20.1" / "build" / "createSrgToMcp" / "output.srg"
TARGETS = [ROOT / "forge-1.20.1" / "src" / "main" / "resources" / "modjs" / "names.txt.gz",
           ROOT / "neoforge-1.20.1" / "src" / "main" / "resources" / "modjs" / "names.txt.gz"]
REAL = re.compile(r"^[mf]_\d+_$")


def write(target, out, classes):
    data = ("\n".join(out) + "\n").encode("utf-8")
    target.parent.mkdir(parents=True, exist_ok=True)
    with open(target, "wb") as handle, gzip.GzipFile(filename="", mode="wb", fileobj=handle, mtime=0) as gz:
        gz.write(data)
    print(f"{target.relative_to(ROOT)}: {classes} classes, {len(data) // 1024} KiB, {target.stat().st_size // 1024} KiB gzipped")


def loom_mappings(mc):
    key = "loom.mappings." + mc.replace(".", "_") + ".layered"
    homes = [ROOT / ("fabric-" + mc) / ".gradle" / "loom-cache", Path.home() / ".gradle" / "caches" / "fabric-loom" / mc]
    for home in homes:
        found = sorted(home.glob(f"**/{key}*/mappings.tiny")) if home.exists() else []
        for path in found:
            header = path.open(encoding="utf-8").readline().rstrip("\n").split("\t")
            if "intermediary" in header and "named" in header:
                return path
    sys.exit(f"no Loom mappings for {mc}: build fabric-{mc} first")


def fabric(module):
    path = loom_mappings(module.removeprefix("fabric-"))
    classes = {}
    current = None
    with path.open(encoding="utf-8") as handle:
        header = handle.readline().rstrip("\n").split("\t")[3:]
        inter, named = header.index("intermediary"), header.index("named")
        for line in handle:
            parts = line.rstrip("\n").split("\t")
            if parts[0] == "c":
                names = parts[1:]
                runtime = (names[inter] or names[0]).replace("/", ".")
                official = (names[named] or names[inter] or names[0]).replace("/", ".")
                current = classes.setdefault(runtime, (official, set()))[1]
            elif parts[0] == "" and len(parts) > 2 and parts[1] in ("m", "f") and current is not None:
                names = parts[3:]
                if len(names) <= max(inter, named):
                    continue
                runtime_name, official_name = names[inter], names[named]
                if not official_name or not runtime_name or official_name == runtime_name:
                    continue
                if official_name.startswith(("lambda$", "access$", "<")) or "$" in official_name:
                    continue
                current.add(f"{parts[1]}\t{official_name}\t{runtime_name}")
    out = []
    kept = 0
    for runtime in sorted(classes):
        official, members = classes[runtime]
        if runtime == official and not members:
            continue
        kept += 1
        out.append("#" + runtime)
        if runtime != official:
            out.append(f"c\t{official}\t")
        out.extend(sorted(members))
    write(ROOT / module / "src" / "main" / "resources" / "modjs" / "names.txt.gz", out, kept)


def main():
    if len(sys.argv) > 1 and sys.argv[1].startswith("fabric-"):
        fabric(sys.argv[1])
        return
    if not SRG.exists():
        sys.exit(f"missing {SRG}: run ./gradlew createSrgToMcp in forge-1.20.1 first")
    classes = {}
    for line in SRG.read_text(encoding="utf-8").splitlines():
        parts = line.split(" ")
        if parts[0] == "MD:" and len(parts) >= 5:
            kind, srg_ref, official_ref = "m", parts[1], parts[3]
        elif parts[0] == "FD:" and len(parts) >= 3:
            kind, srg_ref, official_ref = "f", parts[1], parts[2]
        else:
            continue
        owner, _, srg = srg_ref.rpartition("/")
        official = official_ref.rpartition("/")[2]
        if not REAL.match(srg) or official.startswith("lambda$") or "$" in official or official.startswith("access"):
            continue
        classes.setdefault(owner.replace("/", "."), []).append(f"{kind}\t{official}\t{srg}")
    out = []
    for owner in sorted(classes):
        out.append("#" + owner)
        out.extend(sorted(set(classes[owner])))
    data = ("\n".join(out) + "\n").encode("utf-8")
    for target in TARGETS:
        target.parent.mkdir(parents=True, exist_ok=True)
        with open(target, "wb") as handle, gzip.GzipFile(filename="", mode="wb", fileobj=handle, mtime=0) as gz:
            gz.write(data)
        print(f"{target.relative_to(ROOT)}: {len(classes)} classes, {len(data) // 1024} KiB, {target.stat().st_size // 1024} KiB gzipped")


if __name__ == "__main__":
    main()
