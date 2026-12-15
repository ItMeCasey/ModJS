"""Real-client tour that captures the screenshots the wiki pages ask for.

Run from ModJS/scripts: python wiki_tour.py <module>   (for example neoforge-1.21.1)
Installs scripts/wiki_shots (startup, server and client scripts, textures, models and animations) into the module's run folder,
copies the module's tour world, starts the client on the hidden desktop through launch-isolated.ps1, waits for the tour to finish,
copies run/screenshots/wiki_*.png to scripts/wiki_shots/out/<module>/, and restores everything it replaced.
"""
import shutil
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LAUNCHER = Path.home() / '.claude/tools/launch-isolated.ps1'
PACK = Path(__file__).resolve().parent / 'wiki_shots'
DESKTOP = 'ModJSWiki'


def ps(*args):
    return subprocess.run(['powershell', '-NoProfile', '-File', str(LAUNCHER), *args], capture_output=True, text=True)


def tour(module, only=None, timeout=1500):
    folder = ROOT / module
    run = folder / 'run'
    world_name = 'modjs_wiki_' + str(time.time_ns())
    world = run / 'saves' / world_name
    shutil.copytree(run / 'saves/modjs_info', world, ignore=lambda directory, names: set(names) & {'playerdata', 'stats', 'advancements'})
    backups, generated = [], []
    shots = run / 'screenshots'
    shots.mkdir(parents=True, exist_ok=True)
    for stale in shots.glob('wiki_*.png'):
        stale.unlink()
    out = PACK / 'out' / module
    out.mkdir(parents=True, exist_ok=True)
    options = run / 'options.txt'
    options_before = options.read_text(encoding='utf-8') if options.exists() else None
    try:
        lines = [l for l in (options_before or '').splitlines() if not l.startswith('chatVisibility:')]
        options.write_text(chr(10).join(lines + ['chatVisibility:0']) + chr(10), encoding='utf-8')
        for pattern in ('modjs/**/*.js', 'mods/*.jar'):
            for original in run.glob(pattern):
                backup = original.with_name(original.name + '.wikibak')
                if backup.exists():
                    raise RuntimeError(f'Backup already exists: {backup}')
                original.rename(backup)
                backups.append((original, backup))
        for source in sorted(PACK.rglob('*')):
            relative = source.relative_to(PACK)
            if source.is_dir() or relative.parts[0] == 'out' or source.name == 'make_assets.py':
                continue
            if relative.parts[0] == 'assets':
                target = run / 'modjs' / relative
            else:
                target = run / 'modjs' / relative
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source, target)
            generated.append(target)
        if only:
            import json as _json
            marker = run / 'modjs/wiki_only.json'
            marker.write_text(_json.dumps(only), encoding='utf-8')
            generated.append(marker)
        latest = run / 'logs/latest.log'
        previous = latest.stat().st_mtime_ns if latest.exists() else 0
        command = ('set JAVA_HOME=' + __import__("os").path.expanduser("~") + '\\tools\\jdk-21&& "C:\\Program Files\\Git\\bin\\bash.exe" ' + __import__("os").path.expanduser("~").replace("\\", "/") + '/.claude/tools/gradle-slot.sh '
                   rf'./gradlew runClient --no-daemon -q -PquickWorld={world_name}')
        result = ps('-Run', '-Desktop', DESKTOP, '-WorkDir', str(folder), '-Command', command)
        if result.returncode:
            raise RuntimeError(result.stdout + result.stderr)
        deadline = time.monotonic() + timeout
        last_change = time.monotonic()
        last_size = -1
        while time.monotonic() < deadline:
            time.sleep(10)
            if not latest.exists() or latest.stat().st_mtime_ns == previous:
                continue
            size = latest.stat().st_size
            if size != last_size:
                last_size, last_change = size, time.monotonic()
            elif time.monotonic() - last_change > 300:
                print('the log has not moved for 5 minutes; stopping the tour (stop leftover java processes by pid)')
                break
            log = latest.read_text(encoding='utf-8', errors='replace')
            if 'WIKI-TOUR DONE' in log:
                time.sleep(8)
                break
            if 'Crash report saved' in log or 'Game crashed!' in log:
                raise RuntimeError(f'Client crashed; inspect {latest}')
        else:
            print('timed out; collecting what exists')
        log = latest.read_text(encoding='utf-8', errors='replace')
        (out / 'tour.log').write_text('\n'.join(l for l in log.splitlines() if 'WIKI-TOUR' in l or 'ERROR' in l) + '\n', encoding='utf-8')
        for shot in sorted(shots.glob('wiki_*.png')):
            shutil.copy2(shot, out / shot.name)
        print('captured', len(list(out.glob('wiki_*.png'))), 'screenshots into', out)
    finally:
        ps('-Kill', '-Desktop', DESKTOP, '-WorkDir', str(folder))
        for target in generated:
            target.unlink(missing_ok=True)
        for original, backup in reversed(backups):
            backup.rename(original)
        shutil.rmtree(world, ignore_errors=True)
        if options_before is not None:
            options.write_text(options_before, encoding='utf-8')


if __name__ == '__main__':
    args = sys.argv[1:]
    only = None
    if '--only' in args:
        i = args.index('--only')
        only = args[i + 1].split(',')
        args = args[:i] + args[i + 2:]
    for name in args:
        tour(name, only)
