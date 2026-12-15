"""Real-client tour for the wiki's title screen button sprites (idle, hover and pressed frames).

Run from ModJS/scripts: python wiki_title_tour.py <module>   (for example neoforge-26.2)
Installs scripts/wiki_title_shots (a client script and the sprite assets) into the module's run folder, starts the client on the hidden
desktop through launch-isolated.ps1 and gradle-slot.sh, waits for the tour to finish, copies run/screenshots/wiki_title_*.png to
scripts/wiki_title_shots/out/<module>/ and restores everything it replaced.
"""
import shutil
import sys
import time
from pathlib import Path

from wiki_tour import LAUNCHER, ROOT, ps

PACK = Path(__file__).resolve().parent / 'wiki_title_shots'
DESKTOP = 'ModJSWikiTitle'


def tour(module, timeout=900):
    folder = ROOT / module
    run = folder / 'run'
    shots = run / 'screenshots'
    shots.mkdir(parents=True, exist_ok=True)
    for stale in shots.glob('wiki_title_*.png'):
        stale.unlink()
    out = PACK / 'out' / module
    out.mkdir(parents=True, exist_ok=True)
    backups, generated = [], []
    try:
        for pattern in ('modjs/**/*.js', 'mods/*.jar'):
            for original in run.glob(pattern):
                backup = original.with_name(original.name + '.wikibak')
                if backup.exists():
                    raise RuntimeError(f'Backup already exists: {backup}')
                original.rename(backup)
                backups.append((original, backup))
        for source in sorted(PACK.rglob('*')):
            relative = source.relative_to(PACK)
            if source.is_dir() or relative.parts[0] == 'out' or source.suffix == '.py':
                continue
            target = run / 'modjs' / relative
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source, target)
            generated.append(target)
        latest = run / 'logs/latest.log'
        previous = latest.stat().st_mtime_ns if latest.exists() else 0
        command = (('set JAVA_HOME=' + __import__("os").path.expanduser("~") + '\\tools\\jdk-21&& "C:\\Program Files\\Git\\bin\\bash.exe" ' + __import__("os").path.expanduser("~").replace("\\", "/") + '/.claude/tools/gradle-slot.sh ./gradlew runClient --no-daemon -q'))
        result = ps('-Run', '-Desktop', DESKTOP, '-WorkDir', str(folder), '-Command', command)
        if result.returncode:
            raise RuntimeError(result.stdout + result.stderr)
        deadline = time.monotonic() + timeout
        while time.monotonic() < deadline:
            time.sleep(10)
            if not latest.exists() or latest.stat().st_mtime_ns == previous:
                continue
            log = latest.read_text(encoding='utf-8', errors='replace')
            if 'WIKI-TITLE done' in log or 'no sprite buttons' in log:
                time.sleep(8)
                break
            if 'Crash report saved' in log or 'Game crashed!' in log:
                raise RuntimeError(f'Client crashed; inspect {latest}')
        else:
            print('timed out; collecting what exists')
        log = latest.read_text(encoding='utf-8', errors='replace')
        (out / 'tour.log').write_text('\n'.join(l for l in log.splitlines() if 'WIKI-TITLE' in l or 'ERROR' in l or 'WARN' in l and 'modjs' in l) + '\n', encoding='utf-8')
        for shot in sorted(shots.glob('wiki_title_*.png')):
            shutil.copy2(shot, out / shot.name)
        print('captured', len(list(out.glob('wiki_title_*.png'))), 'screenshots into', out)
    finally:
        ps('-Kill', '-Desktop', DESKTOP, '-WorkDir', str(folder))
        for target in generated:
            target.unlink(missing_ok=True)
        for original, backup in reversed(backups):
            backup.rename(original)


if __name__ == '__main__':
    for name in sys.argv[1:]:
        tour(name)
