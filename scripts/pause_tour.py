"""Real-client check of the in-game Pause menu editor (ClientEvents.pauseScreen).

Run from ModJS/scripts: python pause_tour.py <module>. Starts the client through launch-isolated.ps1 (hidden desktop,
muted) with examples/pause-screen/tour installed, waits for the PAUSE-TOUR markers and a clean exit, and restores
everything afterwards. Writes docs/testing/pause-<module>.log and docs/frames/pause-<module>-before.png (title) and
docs/frames/pause-<module>-edited.png (the edited pause menu).
"""
import shutil
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LAUNCHER = Path.home() / '.claude/tools/launch-isolated.ps1'
DESKTOP = 'ModJSPause'

OPTIONS = (
    "tutorialStep:none\n"
    "onboardAccessibility:false\n"
    "skipMultiplayerWarning:true\n"
    "joinedFirstServer:true\n"
)


def ps(*args):
    return subprocess.run(['powershell', '-NoProfile', '-File', str(LAUNCHER), *args], capture_output=True, text=True)


def tour(module):
    folder = ROOT / module
    run = folder / 'run'
    run.mkdir(parents=True, exist_ok=True)
    shots = run / 'screenshots'
    for name in ('pause_before.png', 'pause_edited.png', 'pause_after.png', 'pause_stall.png'):
        (shots / name).unlink(missing_ok=True)
    backups, generated = [], []
    options = run / 'options.txt'
    options_bak = None
    try:
        # toasts/onboarding off per the test rules
        if options.exists():
            options_bak = options.with_name('options.txt.pausebak')
            if options_bak.exists():
                raise RuntimeError(f'Backup already exists: {options_bak}')
            options.rename(options_bak)
        options.write_text(OPTIONS, encoding='utf-8')

        # strip ModJS scripts (so only the tour script runs, no self-test), but KEEP mods so the quick-loaded world opens cleanly
        for pattern in ('modjs/**/*.js',):
            for original in run.glob(pattern):
                backup = original.with_name(original.name + '.pausebak')
                if backup.exists():
                    raise RuntimeError(f'Backup already exists: {backup}')
                original.rename(backup)
                backups.append((original, backup))
        target = run / 'modjs/client_scripts/pause_tour_client.js'
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(ROOT / 'examples/pause-screen/tour/pause_tour_client.js', target)
        generated.append(target)

        latest = run / 'logs/latest.log'
        previous = latest.stat().st_mtime_ns if latest.exists() else 0
        launch_log = Path.home() / f'AppData/Local/launch-isolated/{DESKTOP}.log'
        previous_launch = launch_log.stat().st_mtime_ns if launch_log.exists() else 0
        result = ps('-Run', '-Desktop', DESKTOP, '-WorkDir', str(folder), '-Command', r'.\gradlew.bat runClient --no-daemon -q -PquickWorld=modjs_info')
        if result.returncode:
            raise RuntimeError(result.stdout + result.stderr)
        deadline = time.monotonic() + 600
        while time.monotonic() < deadline:
            time.sleep(5)
            if launch_log.exists() and launch_log.stat().st_mtime_ns != previous_launch:
                output = launch_log.read_text(encoding='utf-8', errors='replace')
                if 'BUILD FAILED' in output or 'Game crashed!' in output:
                    raise RuntimeError(output[-3000:])
            if not latest.exists() or latest.stat().st_mtime_ns == previous:
                continue
            log = latest.read_text(encoding='utf-8', errors='replace')
            if 'PAUSE-TOUR clean client exit' in log and 'Stopping!' in log:
                time.sleep(5)
                break
            if 'Crash report saved' in log or 'Game crashed!' in log:
                raise RuntimeError(f'Client failed; inspect {latest}')
        else:
            raise RuntimeError(f'{module} timed out; inspect {latest}')

        log = latest.read_text(encoding='utf-8', errors='replace')
        lines = [line for line in log.splitlines() if 'PAUSE-TOUR' in line]
        (ROOT / 'docs/testing' / f'pause-{module}.log').write_text('\n'.join(lines) + '\n', encoding='utf-8')
        print('\n'.join(lines), flush=True)

        missing = []
        for shot, dest in (('pause_before.png', f'pause-{module}-before.png'), ('pause_edited.png', f'pause-{module}-edited.png'), ('pause_after.png', f'pause-{module}-after.png')):
            src = shots / shot
            if src.exists():
                shutil.copy2(src, ROOT / 'docs/frames' / dest)
            else:
                missing.append(shot)
        if 'PAUSE-TOUR resume returned to game' not in log:
            missing.append('resume confirmation')
        if missing:
            raise RuntimeError(f'{module}: {missing}')
        print(f'PASS {module} pause tour', flush=True)
    finally:
        ps('-Kill', '-Desktop', DESKTOP, '-WorkDir', str(folder))
        for target in generated:
            target.unlink(missing_ok=True)
        for original, backup in reversed(backups):
            backup.rename(original)
        if options_bak is not None:
            options.unlink(missing_ok=True)
            options_bak.rename(options)
        else:
            options.unlink(missing_ok=True)


if __name__ == '__main__':
    for name in sys.argv[1:]:
        tour(name)
