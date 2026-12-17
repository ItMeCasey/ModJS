#!/usr/bin/env python3
"""Run a released (intermediary-named) Fabric build of ModJS in a real, non-development client.

The dev client tours run a game with official names, so they cannot see problems with the remapped jar: the name table, ClientTweaks'
reflection or the mixin refmap. This assembles what a launcher would start (the obfuscated client jar, Mojang's libraries, Fabric Loader,
intermediary, Fabric API and the jar from build/libs) out of the Gradle and Loom caches, runs it hidden through launch-isolated.ps1 in a
folder under %TEMP%, drives it from inside with scripts and checks the log.

    cd fabric-1.21.1 && ./gradlew build              (the jar, and Loom's caches)
    ./gradlew runServer                              (once, with no scripts in run/modjs, then `stop`: makes run/world, the world the client opens)
    python scripts/fabric_production_client.py fabric-1.21.1

Offline only: no account is used and no launcher folder is touched. Evidence goes to docs/testing/production-client-<module>.log and
docs/frames/production-client-<module>.png.
"""
import json
import os
import shutil
import subprocess
import sys
import tempfile
import time
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LAUNCHER = Path.home() / '.claude/tools/launch-isolated.ps1'
GRADLE = Path.home() / '.gradle'
FILES = GRADLE / 'caches/modules-2/files-2.1'
LOOM = GRADLE / 'caches/fabric-loom'

STARTUP = r'''
console.log('PROD-CHECK PASS startup scripts running');
StartupEvents.registry('item', e => e.create('prod_item').displayName('Prod Item').tooltip('From a startup script').texture('minecraft:item/emerald'));
StartupEvents.registry('block', e => e.create('prod_block').displayName('Prod Block').texture('minecraft:block/gold_block'));
'''

SERVER = r'''
(function () {
  const check = (name, f) => {
    try { const r = f(); console.log('PROD-CHECK ' + (r === false ? 'FAIL ' : 'PASS ') + name + (r === true || r === false ? '' : ' ' + r)); }
    catch (err) { console.log('PROD-CHECK FAIL ' + name + ' ' + err); }
  };
  PlayerEvents.loggedIn(e => {
    console.log('PROD-CHECK PASS server PlayerEvents.loggedIn ' + e.playerName);
    Utils.runAfter(60, () => {
      const name = e.player.getName().getString();
      check('server official member names', () => String(e.player.level().dimension().location()));
      check('server class global', () => String(Items.DIAMOND).indexOf('diamond') >= 0);
      Utils.runCommand('gamemode creative ' + name);
      Utils.runCommand('time set noon');
      Utils.runCommand('clear ' + name);
      Utils.runCommand('give ' + name + ' modjs:prod_item');
      Utils.runCommand('give ' + name + ' modjs:prod_block');
      Utils.runCommand('execute at ' + name + ' run fill ~-6 ~ ~-6 ~6 ~5 ~8 air');
      Utils.runCommand('execute at ' + name + ' run fill ~-6 ~-1 ~-6 ~6 ~-1 ~8 stone');
      Utils.runCommand('execute at ' + name + ' run tp ' + name + ' ~ ~ ~ 0 22');
      Utils.runCommand('execute at ' + name + ' run setblock ~ ~ ~3 modjs:prod_block');
    });
  });
  BlockEvents.broken(e => { console.log('PROD-CHECK PASS server BlockEvents.broken'); });
})();
'''

CLIENT = r'''
(function () {
  const J = name => Java.loadClass(name);
  const pass = (name, extra) => console.log('PROD-CHECK PASS ' + name + (extra === undefined || extra === true ? '' : ' ' + extra));
  const fail = (name, why) => console.log('PROD-CHECK FAIL ' + name + ' ' + String(why).replace(/\s+/g, ' ').slice(0, 400));
  const check = (name, f) => {
    try { const r = f(); if (r === false || r === null || r === undefined) fail(name, 'returned ' + r); else pass(name, r); }
    catch (err) { fail(name, err + (err && err.javaException ? ' ' + err.javaException : '')); }
  };
  const seen = {};
  const once = (name, extra) => { if (!seen[name]) { seen[name] = true; pass(name, extra); } };
  const rl = id => J('net.minecraft.resources.ResourceLocation').tryParse(id);
  const modern = MC_VERSION !== '1.20.1';

  let ticks = -1, waiting = 0, presses = 0, toasts = [], confirmed = null;
  Client.skipExperimentalWarning();
  ClientEvents.init(() => once('ClientEvents.init'));
  ClientEvents.loggedIn(() => { once('ClientEvents.loggedIn'); ticks = 0; });
  ClientEvents.loggedOut(() => once('ClientEvents.loggedOut'));
  ClientEvents.keyPressed(e => { if (e.key === 75) once('ClientEvents.keyPressed through KeyboardHandlerMixin'); });
  ClientEvents.leftDebugInfo(e => { e.add('ModJS prod left'); once('ClientEvents.leftDebugInfo through DebugScreenMixin'); });
  ClientEvents.rightDebugInfo(e => { e.add('ModJS prod right'); once('ClientEvents.rightDebugInfo through DebugScreenMixin'); });
  ClientEvents.toast(e => {
    toasts.push(e.type + '|' + e.id + '|' + e.title + '|' + e.message);
    if (e.title === 'PROD hide me') e.hide();
    if (e.title === 'PROD edit me') { e.setTitle('PROD edited'); e.setMessage('PROD new message'); }
  });
  ClientEvents.keyBindings(e => e.register('modjs:prod_key', 71, 'ModJS production test key'));
  ClientEvents.keyBindingPressed('modjs:prod_key', e => { presses++; });
  ItemEvents.tooltip(e => e.add('minecraft:diamond', 'PROD-TIP static'));
  ItemEvents.dynamicTooltips('minecraft:diamond', e => e.add('minecraft:diamond', 'PROD-TIP dynamic'));
  ClientEvents.hud(e => {
    e.fill(8, 8, 190, 40, 0xCC182432);
    e.text('ModJS HUD in a released client', 14, 14, 0xFFFFCC44);
    e.text('Minecraft ' + MC_VERSION, 14, 27);
    once('ClientEvents.hud');
  });

  const steps = {};
  const key = code => J('com.mojang.blaze3d.platform.InputConstants$Type').KEYSYM.getOrCreate(code);
  const debug = (mc) => { if (modern) mc.getDebugOverlay().toggleOverlay(); else mc.options.renderDebug = !mc.options.renderDebug; };

  steps[100] = mc => {
    check('the game is intermediary named', () => { const n = String(mc).split('@')[0]; return n === 'net.minecraft.class_310' ? n : false; });
    check('client class by official name, static method', () => J('net.minecraft.client.Minecraft').getInstance() === mc);
    check('client method chain', () => mc.getWindow().getGuiScaledWidth() > 0);
    check('client field read', () => mc.player != null && mc.level != null);
    check('client bean getter', () => mc.player.health > 0);
    check('client font', () => mc.font.width('ModJS') > 0);
    check('client static call I18n.get', () => String(J('net.minecraft.client.resources.language.I18n').get('gui.done', [])));
    check('client nested enum', () => String(key(65).getName()));
    check('client options chain', () => String(mc.options.fov().get()));
    check('client field write', () => { mc.options.hideGui = true; const r = mc.options.hideGui; mc.options.hideGui = false; return r === true; });
    check('overloaded Component factories', () => String(J('net.minecraft.network.chat.Component').translatable('gui.done').getString()));
    check('startup item registered', () => J('net.minecraft.core.registries.BuiltInRegistries').ITEM.containsKey(rl('modjs:prod_item')));
    check('startup block registered', () => J('net.minecraft.core.registries.BuiltInRegistries').BLOCK.containsKey(rl('modjs:prod_block')));
    check('generated item model in the client resources', () => mc.getResourceManager().getResource(rl('modjs:models/item/prod_item.json')).isPresent());
    check('startup item name from the generated language file', () => { const s = String(J('net.minecraft.client.resources.language.I18n').get('item.modjs.prod_item', [])); return s === 'Prod Item' ? s : false; });
    check('construct a client screen', () => { const s = new (J('net.minecraft.client.gui.screens.ChatScreen'))(''); mc.setScreen(s); const r = mc.screen === s; mc.setScreen(null); return r; });
  };
  steps[120] = mc => {
    check('tooltip events', () => {
      const stack = new (J('net.minecraft.world.item.ItemStack'))(Items.DIAMOND);
      const Flag = J('net.minecraft.world.item.TooltipFlag');
      const list = modern
        ? stack.getTooltipLines(J('net.minecraft.world.item.Item$TooltipContext').of(mc.level), mc.player, Flag.NORMAL)
        : stack.getTooltipLines(mc.player, Flag.NORMAL);
      const out = [];
      for (let i = 0; i < list.size(); i++) out.push(String(list.get(i).getString()));
      const t = out.join(' | ');
      return t.indexOf('PROD-TIP static') >= 0 && t.indexOf('PROD-TIP dynamic') >= 0 ? t : false;
    });
    check('key press driver', () => { mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), 75, 0, 1, 0); mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), 75, 0, 0, 0); return true; });
    check('key binding registered and clicked', () => {
      const binding = J('com.itmecasey.modjs.client.ScriptedKeys').get('modjs:prod_key');
      if (binding == null) return false;
      binding.setKey(key(72));
      const KM = J('net.minecraft.client.KeyMapping');
      KM.resetMapping();
      KM.click(key(72));
      return true;
    });
  };
  steps[135] = mc => {
    check('ClientEvents.keyBindingPressed after rebinding', () => presses === 1);
    check('ClientEvents.keyPressed seen', () => !!seen['ClientEvents.keyPressed through KeyboardHandlerMixin']);
    check('debug overlay on', () => { debug(mc); return true; });
  };
  steps[175] = mc => {
    check('F3 lines from both events', () => !!seen['ClientEvents.leftDebugInfo through DebugScreenMixin'] && !!seen['ClientEvents.rightDebugInfo through DebugScreenMixin']);
    check('debug overlay off', () => { debug(mc); return true; });
    check('toast request', () => {
      toasts = [];
      Client.showToast('PROD show me', 'first message');
      return true;
    });
  };
  steps[190] = mc => {
    check('ClientTweaks: toast event sees type, id, title and message', () => {
      const t = toasts.join(' ; ');
      return t.indexOf('system|periodic_notification|PROD show me|first message') >= 0 ? t : fail('toast detail', t);
    });
    Client.clearToasts();
  };
  steps[200] = mc => { toasts = []; Client.showToast('PROD edit me', 'second message'); };
  steps[215] = mc => {
    check('ClientTweaks: toast edited by a script', () => {
      const f = mc.getToasts();
      const Id = J('net.minecraft.client.gui.components.toasts.SystemToast$SystemToastId' + (modern ? '' : 's'));
      const t = f.getToast(J('net.minecraft.client.gui.components.toasts.SystemToast'), Id.PERIODIC_NOTIFICATION);
      if (t == null) return false;
      toasts = [];
      J('com.itmecasey.modjs.client.ClientTweaks').acceptToast(t);
      const s = toasts.join(' ; ');
      return s.indexOf('PROD edited|PROD new message') >= 0 ? s : fail('toast edit detail', s);
    });
    Client.clearToasts();
  };
  steps[225] = mc => { Client.showToast('PROD hide me', 'third message'); };
  steps[240] = mc => {
    check('ClientTweaks: toast hidden by a script', () => {
      const Id = J('net.minecraft.client.gui.components.toasts.SystemToast$SystemToastId' + (modern ? '' : 's'));
      return mc.getToasts().getToast(J('net.minecraft.client.gui.components.toasts.SystemToast'), Id.PERIODIC_NOTIFICATION) == null;
    });
    check('ClientTweaks: disableTutorial', () => {
      const Steps = J('net.minecraft.client.tutorial.TutorialSteps');
      mc.options.tutorialStep = Steps.MOVEMENT;
      Client.disableTutorial();
      return mc.options.tutorialStep === Steps.NONE;
    });
    check('ClientTweaks: experimental warning opened through ScreenMixin', () => {
      const C = J('net.minecraft.network.chat.Component');
      const S = J('net.minecraft.client.gui.screens.ConfirmScreen');
      mc.setScreen(new S(answer => { confirmed = answer; }, C.translatable('selectWorld.warning.experimental.title'), C.literal('test')));
      return mc.screen == null;
    });
  };
  steps[255] = mc => {
    check('ClientTweaks: experimental warning answered with proceed', () => confirmed === true);
    Client.clearToasts();
  };
  steps[330] = mc => { mc.gui.getChat().clearMessages(true); Client.screenshot('production.png'); };
  steps[370] = mc => {
    console.log('PROD-CHECK stopping');
    mc.stop();
  };

  ClientEvents.tick(() => {
    const mc = J('net.minecraft.client.Minecraft').getInstance();
    if (ticks < 0) {
      if (++waiting % 100 === 0 && mc.screen != null) console.log('PROD-CHECK waiting on screen ' + mc.screen + ' ' + mc.screen.getTitle().getString());
      return;
    }
    if (mc.level == null || mc.player == null) return;
    once('ClientEvents.tick');
    ticks++;
    const step = steps[ticks];
    if (step) { try { step(mc); } catch (err) { fail('step ' + ticks, err); } }
  });
})();
'''

REQUIRED = [
    'startup scripts running', 'ClientEvents.init', 'ClientEvents.loggedIn', 'ClientEvents.loggedOut', 'ClientEvents.tick', 'ClientEvents.hud',
    'ClientEvents.keyPressed through KeyboardHandlerMixin', 'ClientEvents.keyBindingPressed after rebinding',
    'ClientEvents.leftDebugInfo through DebugScreenMixin', 'ClientEvents.rightDebugInfo through DebugScreenMixin',
    'the game is intermediary named', 'client class by official name, static method', 'startup item registered', 'startup block registered',
    'generated item model in the client resources', 'startup item name from the generated language file', 'tooltip events',
    'ClientTweaks: toast event sees type, id, title and message', 'ClientTweaks: toast edited by a script', 'ClientTweaks: toast hidden by a script',
    'ClientTweaks: disableTutorial', 'ClientTweaks: experimental warning opened through ScreenMixin', 'ClientTweaks: experimental warning answered with proceed',
    'server PlayerEvents.loggedIn', 'server official member names', 'server class global',
]


def cached(group, artifact, version, filename):
    found = sorted((FILES / group / artifact / version).glob(f'*/{filename}'))
    if not found:
        sys.exit(f'not in the Gradle cache: {group}:{artifact}:{version} ({filename})')
    return found[0]


def coordinate(name):
    group, artifact, version = name.split(':')[:3]
    return cached(group, artifact, version, f'{artifact}-{version}.jar')


def properties(module):
    out = {}
    for line in (ROOT / module / 'gradle.properties').read_text(encoding='utf-8').splitlines():
        if '=' in line and not line.startswith('#'):
            key, _, value = line.partition('=')
            out[key.strip()] = value.strip()
    return out


def java_for(major):
    homes = [Path(os.environ[name]) for name in (f'JAVA{major}_HOME',) if name in os.environ]
    homes += sorted((GRADLE / 'jdks').glob(f'*{major}*/**/bin/java.exe'))
    homes += sorted(Path(os.environ.get('ProgramFiles', '')).glob(f'*/jdk-{major}*/bin/java.exe'))
    for home in homes:
        exe = home if home.name == 'java.exe' else home / 'bin/java.exe'
        if exe.exists():
            return exe
    sys.exit(f'no Java {major} found; set JAVA{major}_HOME')


def classpath(mc, loader):
    info = json.loads((LOOM / mc / 'mojang_minecraft_info.json').read_text(encoding='utf-8'))
    jars = []
    for lib in info['libraries']:
        rules = lib.get('rules', [])
        if rules and not any(r['action'] == 'allow' and r.get('os', {}).get('name', 'windows') == 'windows' for r in rules):
            continue
        artifact = lib.get('downloads', {}).get('artifact')
        if not artifact or artifact['path'].endswith(('-arm64.jar', '-x86.jar')):
            continue
        group, name, version = lib['name'].split(':')[:3]
        jars.append(cached(group, name, version, artifact['path'].rsplit('/', 1)[-1]))
    loader_jar = coordinate(f'net.fabricmc:fabric-loader:{loader}')
    with zipfile.ZipFile(loader_jar) as archive:
        meta = json.loads(archive.read('fabric-installer.json'))['libraries']
    loader_libs = [coordinate(lib['name']) for side in ('common', 'client') for lib in meta.get(side, [])]
    intermediary = cached('net.fabricmc', 'intermediary', mc, f'intermediary-{mc}-v2.jar')
    return info, loader_libs + [intermediary, loader_jar] + jars + [LOOM / mc / 'minecraft-client.jar']


def launcher(*args):
    result = subprocess.run(['powershell', '-NoProfile', '-File', str(LAUNCHER), *args], capture_output=True, text=True)
    return result.returncode, result.stdout + result.stderr


def main(module):
    props = properties(module)
    mc, loader = props['minecraft_version'], props['loader_version']
    jar = ROOT / module / 'build/libs' / f"modjs-fabric-mc{mc}-{props['mod_version']}.jar"
    source_world = ROOT / module / 'run/world'
    if not jar.exists():
        sys.exit(f'missing {jar}: build {module} first')
    if not (source_world / 'level.dat').exists():
        sys.exit(f'missing {source_world}: make it with runServer in {module} once, without scripts')
    info, jars = classpath(mc, loader)
    game = Path(tempfile.gettempdir()) / f'modjs-production-client-{mc}'
    if game.exists():
        shutil.rmtree(game)
    (game / 'mods').mkdir(parents=True)
    shutil.copy2(jar, game / 'mods')
    api = props['fabric_version']
    shutil.copy2(cached('net.fabricmc.fabric-api', 'fabric-api', api, f'fabric-api-{api}.jar'), game / 'mods')
    world = game / 'saves/prod'
    shutil.copytree(source_world, world, ignore=lambda directory, names: set(names) & {'playerdata', 'stats', 'advancements', 'session.lock'})
    sys.path.insert(0, str(ROOT / 'scripts'))
    from world_setup import peaceful_world
    peaceful_world(world, reset_player=True)
    scripts = {'startup_scripts': STARTUP, 'server_scripts': SERVER, 'client_scripts': CLIENT.replace('MC_VERSION', repr(mc))}
    for folder, text in scripts.items():
        (game / 'modjs' / folder).mkdir(parents=True)
        (game / 'modjs' / folder / 'production_check.js').write_text(text, encoding='utf-8')
    assets = game / 'assets'
    (assets / 'indexes').mkdir(parents=True)
    index = info['assetIndex']['id']
    shutil.copy2(LOOM / 'assets/indexes' / f'{mc}-{index}.json', assets / 'indexes' / f'{index}.json')
    subprocess.run(['cmd', '/c', 'mklink', '/J', str(assets / 'objects'), str(LOOM / 'assets/objects')], check=True, capture_output=True)
    args = ['-Xmx2G', '-cp', ';'.join(str(p) for p in jars), 'net.fabricmc.loader.impl.launch.knot.KnotClient',
            '--version', mc, '--gameDir', str(game), '--assetsDir', str(assets), '--assetIndex', index,
            '--accessToken', '0', '--username', 'Dev', '--userType', 'legacy', '--versionType', 'release',
            '--width', '854', '--height', '480', '--quickPlaySingleplayer', 'prod']
    argfile = game / 'java.args'
    argfile.write_text('\n'.join('"' + a.replace('\\', '/') + '"' for a in args), encoding='utf-8')
    java = java_for(17 if mc == '1.20.1' else 21)
    if ' ' in str(java):
        sys.exit(f'{java} has a space in its path; set JAVA{17 if mc == "1.20.1" else 21}_HOME to a JDK without one')
    desktop = 'ModJSProd' + mc.replace('.', '')
    launch_log = Path(os.environ['LOCALAPPDATA']) / 'launch-isolated' / f'{desktop}.log'
    launch_log.unlink(missing_ok=True)
    output = ''
    code, message = launcher('-Run', '-Desktop', desktop, '-WorkDir', str(game), '-RunDir', str(game),
                             '-Command', f'({java} @{argfile} && echo PROD-EXIT-OK || echo PROD-EXIT-BAD)')
    if code:
        sys.exit(message)
    try:
        deadline = time.monotonic() + 420
        while time.monotonic() < deadline:
            time.sleep(3)
            if launch_log.exists():
                output = launch_log.read_text(encoding='utf-8', errors='replace')
                if 'PROD-EXIT-OK' in output or 'PROD-EXIT-BAD' in output:
                    break
    finally:
        launcher('-Kill', '-Desktop', desktop, '-WorkDir', str(game))
        os.rmdir(assets / 'objects')  # the junction only, never the cache behind it
    latest = game / 'logs/latest.log'
    log = latest.read_text(encoding='utf-8', errors='replace') if latest.exists() else output
    checks = [line for line in log.splitlines() if 'PROD-CHECK' in line]
    header = [f'{module}: {jar.name}, Minecraft {mc}, Fabric Loader {loader}, Fabric API {api}, production client (KnotClient, intermediary names)']
    header += [line for line in log.splitlines() if 'with Fabric Loader' in line][:1]
    footer = [line for line in log.splitlines() if 'Stopping!' in line][:1]
    footer += ['process exit: ' + ('clean (code 0)' if 'PROD-EXIT-OK' in output else 'NOT clean')]
    evidence = ROOT / 'docs/testing' / f'production-client-{module}.log'
    evidence.write_text('\n'.join(header + checks + footer) + '\n', encoding='utf-8')
    print(evidence.read_text(encoding='utf-8'))
    shot = game / 'screenshots/production.png'
    problems = [f'missing: {name}' for name in REQUIRED if f'PROD-CHECK PASS {name}' not in log]
    problems += [line for line in checks if 'PROD-CHECK FAIL' in line]
    if shot.exists():
        shutil.copy2(shot, ROOT / 'docs/frames' / f'production-client-{module}.png')
    else:
        problems.append('no screenshot')
    if 'PROD-EXIT-OK' not in output:
        problems.append('the client did not exit cleanly')
    if problems:
        print('\n'.join(problems))
        sys.exit(f'{module}: {len(problems)} problems; game folder left at {game}')
    print(f'PASS {module} production client')


if __name__ == '__main__':
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
