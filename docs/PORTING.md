# Porting ModJS to more versions

ModJS has Forge, NeoForge and Fabric modules for 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3 and 26.4. This file lists what a new port has to provide and every gap that exists because a version could not do something yet.

## Ports so far

| Module | Minecraft | Loader | Status |
|---|---|---|---|
| `forge-26.4` | 26.4 | Forge 67.0.4 | build, 426 unit tests and the headless self test (251 passing checks, same set as `forge-26.3`) pass; client evidence in docs/testing/client-forge-26.4.log |
| `neoforge-26.4` | 26.4 | NeoForge 26.4.0.34-beta | build, 426 unit tests and the headless self test (252 passing checks, same set as `neoforge-26.3`) pass; client evidence in docs/testing/client-neoforge-26.4.log |
| `forge-26.3` | 26.3 | Forge 66.1.5 | build, 87 unit tests and 91 headless self-test checks pass; client evidence in docs/testing/2026.11.30.md |
| `neoforge-26.3` | 26.3 | NeoForge 26.3.0.101 | build, 87 unit tests and 92 headless self-test checks pass; client evidence in docs/testing/2026.11.30.md |
| `forge-26.2` | 26.2 | Forge 65.1.6 | build, 87 unit tests and 91 headless self-test checks pass; client evidence in docs/testing/2026.11.30.md |
| `neoforge-26.2` | 26.2 | NeoForge 26.2.0.93 | build, 87 unit tests and 92 headless self-test checks pass; client evidence in docs/testing/2026.11.30.md |
| `forge-26.1.2` | 26.1.2 | Forge 64.1.6 | build, 87 unit tests and 91 headless self-test checks pass; client evidence in docs/testing/2026.11.30.md |
| `forge-1.21.1` | 1.21.1 | Forge 52.1.21 | build, 87 unit tests and 91 headless self-test checks pass; client evidence in docs/testing/2026.11.30.md |
| `forge-1.20.1` | 1.20.1 | Forge 47.4.28 | build, 87 unit tests and 94 headless self-test checks pass; client evidence in docs/testing/2026.11.30.md |
| `neoforge-1.20.1` | 1.20.1 | NeoForge 47.1.106 | build, 87 unit tests and 94 headless self-test checks pass; client evidence in docs/testing/2026.11.30.md |
| `neoforge-1.21.1` | 1.21.1 | NeoForge 21.1.265 | build, 87 unit tests and 91 headless self-test checks pass; client evidence in docs/testing/2026.11.30.md |
| `neoforge-26.1.2` | 26.1.2 | NeoForge 26.1.2.125 | build, 87 unit tests and 92 headless self-test checks pass; client evidence in docs/testing/2026.11.30.md |
| `fabric-26.4` | 26.4 | Fabric Loader 0.20.1, Fabric API 0.169.4+26.4 | build, 426 unit tests and 267 headless self-test checks pass; client events, restart, HUD and JEI seen in a hidden client (docs/frames/*-fabric-26.4.png, docs/testing/*-fabric-26.4*.log) |
| `fabric-26.2` | 26.2 | Fabric Loader 0.20.1, Fabric API 0.161.0+26.2 | build, 426 unit tests and 270 headless self-test checks pass; client events, restart, HUD, JEI and REI seen in a hidden client (docs/frames/*-fabric-26.2.png, docs/testing/*-fabric-26.2*.log) |
| `fabric-26.1.2` | 26.1.2 | Fabric Loader 0.20.1, Fabric API 0.155.3+26.1.2 | build, 426 unit tests and 267 headless self-test checks pass; client events, restart, HUD, JEI and REI seen in a hidden client (docs/frames/*-fabric-26.1.2.png, docs/testing/*-fabric-26.1.2*.log) |
| `fabric-26.3` | 26.3 | Fabric Loader 0.20.1, Fabric API 0.165.2+26.3 | build, unit tests and 267 headless self-test checks pass; client events, restart, HUD, world overlays, outlines, F3 lines, title screen, scripted blocks, fluids, entities, JEI and REI seen in a hidden client (docs/frames/*-fabric-26.3*.png, docs/testing/*-fabric-26.3*.log) |
| `fabric-1.21.1` | 1.21.1 | Fabric Loader 0.16.9, Fabric API 0.116.17+1.21.1 | build, 427 unit tests and 267 headless self-test checks pass; the released (intermediary) jar passes the same self test in a real Fabric server; client events, HUD, a restart, JEI, REI and EMI seen in a hidden client (docs/frames/hud-fabric-1.21.1.png, docs/testing/*-fabric-1.21.1*.log); the released jar passes the production client check (docs/testing/production-client-fabric-1.21.1.log, docs/frames/production-client-fabric-1.21.1.png) |
| `fabric-1.20.1` | 1.20.1 | Fabric Loader 0.16.9, Fabric API 0.92.2+1.20.1 | build, 427 unit tests and 269 headless self-test checks pass; the released (intermediary) jar passes the same self test in a real Fabric server; client events, HUD, a restart, JEI, REI and EMI seen in a hidden client (docs/frames/hud-fabric-1.20.1.png, docs/testing/*-fabric-1.20.1*.log); the released jar passes the production client check (docs/testing/production-client-fabric-1.20.1.log, docs/frames/production-client-fabric-1.20.1.png) |

The 1.20.1 module copies the Forge 1.21.1 one and adapts to the older game: plural data folders and `item`/string recipe results (`DataFolders`, `Legacy120Format`), `FriendlyByteBuf` messages on a `SimpleChannel`, the old `Tier` and `ArmorMaterial` interfaces, `RecipeManager.fromJson`, reflection for item stack size and durability, `Codec` instead of `MapCodec`, and Rhino through `minecraftLibrary`. Its self test needs a connected test player (an `EmbeddedChannel`) because Forge reacts to logins.

NeoForge 1.20.1 (47.1) still uses the `net.minecraftforge` packages and the `forge` ids, so its sources are the Forge 1.20.1 ones unchanged; only the build differs (NeoGradle 7, Rhino through a `library` configuration added to each run, the `-all` jar from Jar-in-Jar).

### Clients without ModJS, and the 1.20.1 login stall

A server with ModJS and only server scripts takes players who do not have ModJS. `modjs:data` accepts a missing or vanilla other side (the self test checks
both directions), and without startup scripts ModJS adds nothing to a registry that Forge syncs at login.

On Forge 47.4.28 a login sometimes hangs on "Connecting to the server..." until the client gives up after 30 seconds and the server logs
`lost connection: Disconnected`. This is not ModJS: it reproduces with no ModJS on either side, and with ModJS on both. It is a race in the client's
`Connection`. Forge patches `setProtocol` to enable auto read in a queued task, so the `clearReadPending` queued by `sendPacket` for the login hello can run
after auto read is already back on, which leaves the channel with `autoRead=true` and no read interest. The server's handshake packets then sit in the socket:
the client debug log has `Starting new vanilla impl connection.` and never `Recieved login wrapper packet event ... index 0`. Calling `channel.read()` once on
the stuck client completes the login. NeoForge 47.1.106 has the same patch. Forge 1.21.1 has no such code.

It depends on timing, so one stalled login says nothing about a mod, and neither does one that works (a logging proxy between client and server is enough to
change the result). Compare against a server and client without ModJS before looking for the cause in ModJS.

The 26.2 modules copy the 26.1.2 ones and the 26.3 modules copy the 26.2 ones. 26.2 moved screen handling to `Minecraft.gui`, replaced `ChatFormatting` colors with `TextColor` and `TeamColor`, and (NeoForge) renamed `ModListScreen` and dropped `EntityInteractSpecific`. 26.3 turned ore generation into the new `Feature` model (one `worldgen/feature` registry, ores read through `AbstractOreFeature`), made composter chances an item component (`ServerEvents.compostableRecipes` snaps a chance to the nearest vanilla one: 0.3, 0.5, 0.65, 0.85 or always one layer), changed the recipe registry, pack supplier and loot and biome modifier signatures, and renamed `Name` to `id` in block states and `minCount`/`maxCount` to `count` in spawner entries (the shared code writes the right format for the running version). Forge 26.3 ships its own `modjs:remove_spawns` because the stock `forge:remove_spawns` crashes on biomes without spawns in a category.

The 26.4 modules copy the 26.3 ones. What 26.4 changed for ModJS:

- The game copies the finished command tree into a parsing tree and a suggestion tree, and the copy only accepts its own
  permission checks, argument types and suggestion providers, and no redirects to nodes outside the tree. `command/CommandCompat`
  adapts the nodes ModJS and scripts register, right after `ServerEvents.commandRegistry`. `Commands.getDispatcher()` is gone, so
  `/modjs dump` reads `CommandCompat.tree()` (each module has its own copy of `probe/GameCollector` and excludes the shared one).
- NeoForge's command event no longer carries the sender; a mixin on `Commands.performCommand` notes it. Forge's event still has it.
- Source and flowing fluid are states of one registered fluid. NeoForge removed `FluidType`; Forge kept it.
- Menu screens, entity renderers, block entity renderers, particle providers and F3 entries are client registries filled through
  `RegisterEvent` (or a dependent deferred register). They refuse the same object under two ids, so a shared method reference
  crashes startup: make one instance per id. The headless self test cannot see this; run a client with scripted content.
- GUI pipelines moved to `GuiPipeline`, screens and widgets lost their mouse and partial tick parameters (`GuiGraphicsExtractor.mouseX()`),
  `Slot` takes a section, and `StructureTemplate` is captured with `StructureTemplate.createFromWorld`.
- The mixins the older 26.x modules share from `mixins/` are copied into each 26.4 module.

The NeoForge 1.21.1 and 26.1.2 modules copy the Forge 1.21.1 one and changes only loader API names: events on `NeoForge.EVENT_BUS` with `net.neoforged` packages, `PlayerTickEvent.Post` and friends for ticks, `LivingIncomingDamageEvent` for hurt,
`ItemEntityPickupEvent.Pre`, `ModifyDefaultComponentsEvent` for item changes, payload handlers instead of a channel for networking, `DeferredHolder` instead of `RegistryObject`, `BaseFlowingFluid`,
and `neoforge:` ids and data folders (`LoaderNames`). Build files use ModDevGradle with Gradle 9.3.1, Rhino on `additionalRuntimeClasspath` and as Jar-in-Jar.
On NeoForge 26.1.2, 26.2 and 26.3 `ClientEvents.leftDebugInfo` and `rightDebugInfo` go through a `RegisterDebugEntriesEvent` entry (`client/ScriptDebugEntries`): the loader has no F3 text event any more, so both events show as one block of lines, left ones first (seen on a client on 26.1.2 and 26.3, frames docs/frames/f3-neoforge-26.1.2.png and f3-neoforge-26.3.png; 26.2 shares the code and compiles). The entry is switched on when a player joins a world, because saved debug screen settings do not know it. Script fluids use tinted water fluid models, verified in real clients on all six 26.x builds. Native JEI adapters are available on NeoForge 26.1.2, 26.2 and 26.3. Block breaking uses `BreakBlockEvent`, reload listeners `AddServerReloadListenersEvent`, and the client can only send with `ClientPacketDistributor`.
On NeoForge 1.21.1 fluid client art still uses the deprecated `FluidType.initializeClient`; move it to `RegisterClientExtensionsEvent` when a later NeoForge removes it.

## Optional recipe viewers

The [reference matrix](REFERENCE.md#recipe-viewers-jei-emi-and-rei) lists native adapters.
Forge 26.x has no JEI, EMI or REI adapter because those viewer builds target other loaders;
Forge 1.21.1 has JEI, while EMI and REI use NeoForge on that Minecraft version.
Each adapter is discovered by its viewer, with compile-only API dependencies, so absent viewers
never load the adapter classes. BEI consumes the shared script events through its own bridge.

Development profiles `-PjeiTour`, `-PemiTour` and `-PreiTour` install one viewer for a client check.
NeoForge 1.20.1 uses the same Forge sources; its NeoGradle 7 development runtime needs the
Mojang-named optional mod jars produced by running the corresponding Forge 1.20.1 profile first.
The build resolves those opt-in files from the local Gradle cache and fails clearly if missing.
The profiles also remap viewer access-transformer rules for the Mojang-named development runtime.
Ordinary builds and shipped jars do not depend on those cached development artifacts or include the dev-only rules.
Forge/NeoForge 1.20.1 EMI and REI profiles also remap their SRG mixin refmaps in development.

## Client and restart verification

`python scripts/client_tour.py <module> [--jei|--emi|--rei]` checks tooltip callbacks, raw loader
input, rebindable keys, HUD rendering, client events, chat receipt, logout and level unload.
`python scripts/restart_tour.py <module>` creates a runtime dimension, saves a diamond block,
exits the client cleanly, relaunches and verifies the restored dimension and block.
`client_tour.py --restart` combines both stages. Logs are retained in `docs/testing` and frames
in `docs/frames`. Checks call game and loader APIs inside the client; they never send OS input.

Copied worlds are prepared before launch: Peaceful difficulty, mob spawning disabled, special
spawn sources disabled, and a fresh player for restart/client tours. Modern copied gamerules
exclude optional-mod entries because the isolated tour removes optional mods; stale registry keys
would otherwise make Minecraft discard the saved rules. Test helpers preserve scripts and mods
in a `finally` block and refuse to overwrite an existing restart/client test world.

## What a port provides

`common/` holds everything free of Minecraft classes (scripting, events, recipes, tags, loot, data and asset
generation, dimensions' JSON, title screen description). A port is a new module next to `forge-1.21.1/` that:

1. Adds `common/src/main/java` as a source dir and installs a `VersionFormat` (ingredient and result JSON, item
   definitions) for its Minecraft version.
2. Bridges platform events to the script event groups (`game/GameEvents`) and the registries (`registry/ContentRegistry`,
   `FluidRegistry`).
3. Provides the platform globals: `Utils`, `Text`, `Network`, `GameRule`, `Dimensions`, and the `/modjs` commands.
4. Adds the generated resource and data packs (`pack/ModJSPacks`), and the recipe reload hook.
5. Copies the self test (`game/SelfTest`) and runs `./gradlew runGameTestServer` until it prints `failures=0`.

Look at `forge-1.21.1/` for the older API shape and `forge-26.1.2/` for the newer one; most differences are renames
(`ResourceLocation` to `Identifier`), event buses (`MinecraftForge.EVENT_BUS` to per-event `BUS`), and rendering
(`GuiGraphics` to `GuiGraphicsExtractor`).

## Block and entity info

`InfoEvents` (shared in `common/info`) feeds two optional overlays. `compat/smwti/ModJSSmwtiPlugin` and `compat/jade/ModJSJadePlugin` are found by their annotations,
so they load only when SMWTI or Jade is installed; the SMWTI API jars are compile-only in `libs/` and Jade is compile-only from CurseForge. `info/InfoBridge` builds the
events and moves lines from server to client for Jade. The per-version files are generated from one template, so change all ten together.

## Known gaps to close when porting

| Area | Gap | Why |
|---|---|---|
| 1.20.1 production | A real 1.20.1 game only knows Forge's own member names (`m_82127_`, `f_42415_`); scripts and ModJS's reflection use the official ones | Solved by a name table: `scripts/gen_name_map.py` makes `modjs/names.txt.gz` from `forge-1.20.1/build/createSrgToMcp/output.srg` (run `./gradlew createSrgToMcp` in forge-1.20.1 first) and writes it into both 1.20.1 modules. `script/names/` (`NameMap`, `MappedJavaObject`, `MappedJavaClass`, `Resolver`) answers an official name when the game has none, for static and instance members, overloads (best match by argument types), inherited and interface methods, bean style access and field writes; `ClientTweaks` reflection and the item and block field lookups use it too. Builds without the resource skip all of it. Checked in real Forge 47.4.28 and NeoForge 47.1.106 installs with `examples/events/tour/names_check.js`. Regenerate the table if the Forge version changes. |
| 1.20.1 production | The NeoForge 1.20.1 module builds a jar with development names | NeoGradle 7 does not reobfuscate. CI uploads the Forge 1.20.1 jar for both loaders (`.github/scripts/publish_curseforge.py`); it loads and works on NeoForge 47.1.106. |
| World overlays | Forge 26.1.2, 26.2 and 26.3 have no level-wide world render hook | Forge 26.x offers no counterpart to NeoForge's `SubmitCustomGeometryEvent` or the older `RenderLevelStageEvent`. A block entity renderer is registered for each block entity type ModJS adds (`WorldOverlayHook`), so overlays draw over scripted and storage blocks. A renderer on a vanilla type (a chest, say) would replace the vanilla one, so plain blocks and vanilla block entities get no overlay there. All other builds draw over any block. |
| World overlays | Forge 1.21.1 `RenderLevelStageEvent.getPoseStack()` returns a view matrix, not a stack | The 1.21.1 level renderer draws with an identity pose stack and applies the view matrix in the shader, so the Forge 1.21.1 hook starts from an empty `PoseStack`, the same frame NeoForge's event gives. Seen in a client (docs/frames/worldoverlay-forge-1.21.1-world.png). |
| World overlays | 1.20.1 billboards need one more half turn | The 1.20.1 level pose stack carries the view rotation with an extra half turn (vanilla name tags scale x by -1), so after the camera orientation x points left. `WorldOverlayHook` adds a half turn on 1.20.1 only (seen: text and bar fills were hidden behind their backgrounds before it). |
| Scripted blocks | Menu types are made per build | NeoForge 1.21.1 and 26.x use the public `MenuType` constructor, Forge uses `IForgeMenuType.create`; the menu needs no extra data because there is one menu type per scripted block. The 26.x block entities save through `ValueInput` and `ValueOutput`. |
| Recipe viewers | Create recipe types: not planned | Create has no build for most supported versions and its recipe types are a large separate API. |
| Recipe viewers | `hideItems` and `hideCategories` not seen in a client | BEI's JEI bridge (2026.11.8) feeds ModJS's plugin `registerRecipes` (info pages work) but never calls `onRuntimeAvailable`; real JEI on 1.21.1 or 1.20.1 has not been run in a client. |
| Recipe viewers | KubeJS events beyond hide items, add information, hide categories | Not built (custom categories, hiding single recipes, and so on). |
| Scripts | On 26.x `Block` and `BlockState` are replaced by stand-ins (`BlockFacades`) | The script engine would inspect client-only classes and crash a dedicated server. `StateFacade` implements Rhino's `Wrapper` (unwrapped by `ModJSContextFactory.UnwrappingJavaObject`) so Java methods expecting `BlockState` (such as `ServerLevel.sendBlockUpdated`) receive the underlying `BlockState`. Check whether each new version needs the same. |
| Title screen | Vanilla panorama background only on 1.21.1 | `PanoramaRenderer` was removed in 26.1.2. |
| Block info | Jade plugin missing on Forge 26.1.2, 26.2, 26.3 and Forge 1.21.1 | Jade publishes no Forge build for those versions (checked 2026-11-05 on CurseForge). `compat/jade/` is copied from the NeoForge module when one appears. |
| Block info | `hideTag` only works in Jade | SMWTI's API only lets a mod add lines, not remove another mod's. |
| Block info | Jade shows a bar as a row of blocks | Jade's bar element differs between its 1.20.1, 1.21.1 and 26.x versions. |
| Forge 26.x and 1.21.1 | A biome modifier shipped in the mod jar makes every world "use experimental settings" | The world then waits on a vanilla confirmation screen. ModJS therefore writes its ore-swap modifier into the generated data pack only while `Unify.ores()` is on (`UnifyOreData`); with that on, players see the screen once per world. Forge 1.20.1 and NeoForge are not affected. |
| Block info | Jade on 1.20.1 cannot run in the development game | Jade's 1.20.1 jar uses SRG names and its mixins fail in the Mojang-named dev game. It runs in a real install: seen with ModJS's lines on real Forge 47.4.28 and NeoForge 47.1.106 (docs/frames/info-forge-1.20.1-real-*.png and info-neoforge-1.20.1-real-*.png, Jade 11.13.3). |
| Block info | Entity `nbt` is empty | Saving an entity changed on 26.x (value output), so scripts read `event.entity` instead. |
| Forge 1.21.1 | Quick Play (`--quickPlaySingleplayer`, used by the dev client tours) opens the world and the first title screen before Forge starts its event bus, so every event posted then is dropped for every mod, Forge's own included: `RegisterCommandsEvent` (no `/modjs`, no script commands), `AddReloadListenerEvent` (ModJS's recipe hook and Forge's loot modifier manager, which throws "Can not retrieve LootModifierManager" on a player death) and `ScreenEvent.Opening` for the first title screen | Proved on 2026-11-09 in a real Forge 1.21.1 install built with Forge's own installer. Opened with Quick Play, `/modjs` was missing and `ModJS recipes:` was absent from the log. The same install opening the same world from the title screen (`createWorldOpenFlows().openWorld` called from a script) logged `PROBE commandRegistry` and `ModJS recipes: 1292 loaded, 3 removed`, and `/modjs` existed. So a player who clicks Singleplayer is not affected. ModJS only works around the first title screen: it swaps its scripted title screen in from `ScreenEvent.Init.Pre` (frame docs/frames/title-forge-1.21.1-real-install.png). Tests on Forge 1.21.1 that need commands or recipes must open the world from the menu, not with Quick Play. |
| Worldgen | The chunk-generation self-test check runs in a run-time dimension that copies the overworld on builds whose game-test overworld is flat (Forge 1.21.1, 26.x and NeoForge 1.21.1) | A flat world places no features. The test world is saved between runs, so the check uses random far-away chunks. NeoForge 1.21.1's headless self test also fails if `run/mods` holds Jade (NPE in Jade's player join handler); move the jar away first (do not rename the whole `mods` folder: Gradle recreates it and a later move nests it). |
| Dimensions | Teleporting the self-test player is only checked on 1.20.1 | On 1.21.1 and 26.x the headless test player has no network connection and `teleportTo` throws a NullPointerException. A real-client tour now enters a run-time dimension on all ten builds (`docs/frames/dim-<build>.png`). |
| Item modification | Applies on the server and single player, not to a remote client | Components are not synced. |
| 26.4 fluids | No `<namespace>:<id>_flowing` fluid is registered; the self-test check `registered fluid test_goo_flowing` is `registered fluid test_goo flows` there | 26.4 has one fluid per liquid, with source and flowing as its states (vanilla has no `flowing_water` any more). |
| 26.4 fluids | `density`, `viscosity` and `temperature` of a script fluid do nothing on NeoForge 26.4 | NeoForge 26.4 removed `FluidType` and its replacement (`ExtendedFluidProperties`) has no such values. Forge 26.4 still applies them. |
| 26.4 commands | A script command with a `requires` function (and `/modjs dump`) shows in command suggestions for players who may not run it; it is refused when they run it | 26.4 only allows permission checks as node requirements, so any other requirement is checked at execution. Commands restricted only by `permission` level stay hidden as before. |
| Recipe viewers | NeoForge 26.4 has the JEI adapter only | REI has no 26.4 build (checked 2026-12-17 on CurseForge and maven.shedaniel.me). Copy `compat/rei/` from the 26.3 module when one appears. |

### Fabric

| Area | Gap or difference | Why |
|---|---|---|
| Config screen | No in-game settings screen; `config/modjs-common.toml` is the interface and edits are picked up while a server runs | Fabric has no config screen system of its own, and the screen on NeoForge is NeoForge's. |
| Title screen | The `mods` button action works only with Mod Menu installed, and logs a warning otherwise | Vanilla and Fabric API have no mod list screen. |
| Block info | No SMWTI plugin | SMWTI has no Fabric build (checked 2026-12-17). `InfoEvents` reaches Jade. |
| Block info | The Jade plugin compiles and Jade 26.3.5 loads it in a client; no tooltip frame was taken | `scripts/info_tour.py` needs SMWTI's saved test world. |
| Startup events | `StartupEvents.init` and `postInit` fire one after the other in the client or server entrypoint, after ModJS registered its content | Fabric has no common-setup or load-complete phase. |
| Startup scripts | They run in the `client` or `server` entrypoint, so another mod's own `main` entrypoint cannot see ModJS-registered content | Running later than every `main` entrypoint is what lets other mods call `ExtraBindings.register` there and lets scripts refer to their blocks and items. |
| Block events | `BlockEvents.placed` fires for blocks placed by a block item | Posted from `BlockItem.placeBlock`. NeoForge's event also sees a few non-item placements. |
| Block events | `BlockEvents.leftClicked` fires once, when digging starts | Fabric's `AttackBlockCallback` on the server has no stop or abort phase. |
| Entity events | `EntityEvents.checkSpawn` fires for natural spawning only | Posted from `NaturalSpawner.isValidPositionForMob`; spawner blocks are not hooked. |
| Entity events | `EntityEvents.hurt` fires at the head of `LivingEntity.hurtServer`, before shields and armor, and also for hits the invulnerability window then drops | There is no loader damage pipeline; Fabric API's event can cancel damage but not change the amount. |
| Fluids | `viscosity`, `temperature` and `density` change nothing in the game | They are NeoForge `FluidType` properties. A script fluid is a vanilla `FlowingFluid` (flow speed and distance as NeoForge's defaults); luminosity is the liquid block's light. |
| Worldgen | Biome modifiers are read from `data/<namespace>/fabric/biome_modifier/` and applied through Fabric API's biome modification API | Fabric has no data-driven biome modifiers. The files have NeoForge's shape with `fabric:` types (`add_features`, `remove_features`, `add_spawns`, `remove_spawns`); `WorldgenEvents` writes them. They apply when a server starts. |
| Unification | Ore swapping in world generation is a mixin on the two ore features | Biome modifiers on Fabric can only add features by registry key, not replace them with new instances. |
| Recipe viewers | Fabric 26.4 has the JEI and Jade adapters only | REI has no 26.4 build (checked 2026-12-17 on maven.shedaniel.me). Copy `compat/rei/` from the 26.3 module when one appears. |
| Block info | The Jade plugins on Fabric 26.1.2, 26.2 and 26.4 compile; none has run in a client | Same as Fabric 26.3's missing tooltip frame: `scripts/info_tour.py` needs SMWTI's saved test world. |
| 26.4 fluids | No `<namespace>:<id>_flowing` fluid is registered on Fabric 26.4 | 26.4 has one fluid per liquid, with source and flowing as its states. |
| 26.4 commands | A script command with a `requires` function (and `/modjs dump`) shows in suggestions for players who may not run it, and is refused when they run it. A script that calls `requires(fn)` itself on a builder from the game's `Commands.literal` or `Commands.argument` fails | 26.4 only allows permission checks as node requirements. `command/CommandCompat` moves other requirements to execution, as on NeoForge and Forge, but Fabric API 26.4 also rejects them inside `requires` on the game's own builders, before ModJS sees the tree. Builders from Brigadier's `LiteralArgumentBuilder.literal` are not checked there. |

### Fabric 1.21.1 and 1.20.1

Everything in the table above applies to these two as well (with `LivingEntity.hurt` where it says `hurtServer`). In addition:

| Area | Gap or difference | Why |
|---|---|---|
| Names in a released game | Classes and members are intermediary (`net.minecraft.class_1792`, `method_7909`) | Both jars ship `modjs/names.txt.gz` with class and member names, made by `python scripts/gen_name_map.py fabric-<mc>` from Loom's mappings; regenerate it when the Minecraft version or the mappings change. Code that looks a game class or member up by a name in a string goes through `NameMap` (`forName`, `simpleName`, `declaredField`, `declaredMethod`). Checked by running the remapped jar with Fabric API in a real Fabric dedicated server with the smoke scripts and `-Dmodjs.selftest=true`: `failures=0` on both (the texture sampling check is skipped there, a server jar has no textures). |
| Names in a released game | Checked in a released client on both versions (2026-12-17); a change to client bridges, `ClientTweaks`, client mixins or the name table needs the check again | The client tours run the development game, which has official names. `python scripts/fabric_production_client.py fabric-<mc>` starts the jar from `build/libs` in a real Fabric Loader client (obfuscated game, intermediary names, assembled from the Gradle and Loom caches, hidden, offline) and checks startup scripts, client classes and members by official name, HUD, key bindings, F3 lines and key events through the client mixins, tooltips, `ClientTweaks` (toasts, tutorial, experimental warning), a server script in the opened world and a clean exit. Its first run found two `ClientTweaks` bugs: `Client.showToast` read the toast id field without the name table (and looked for the wrong class on 1.20.1, where it is `SystemToastIds`), and `ClientEvents.toast` got a null message because wrapped lines are lambdas that reflection could not call directly. |
| Names in a released game | `/modjs dump` and typings describe game classes with their intermediary names; a script object that implements a game interface with several methods by name is untested | The table translates lookups on objects and classes. It does not rename reflected output or proxy method names. |
| Loader | Fabric Loader 0.16.9 or newer, also on 1.20.1 | The mixins use MixinExtras `WrapMethod`, which older loaders do not bundle. |
| F3 lines | A mixin on `DebugScreenOverlay.getGameInformation` and `getSystemInformation` | These versions have no debug entry registry. |
| Loot events and loot unification | A mixin on `LootTable.getRandomItems(LootContext, Consumer)` | Fabric API's loot v2 (and v3 in 0.116) has no event for finished drops. On 1.20.1 a loaded table does not know its id, so it is looked up in the loot data manager. |
| Villager trades | Script changes rebuild `VillagerTrades.TRADES` and the wandering trader's lists when a server starts | Fabric has no trade events. |
| Mob effects | On 1.20.1 `onApplied` is a mixin on `LivingEntity.onEffectAdded` | Forge has an event; 1.21.1 has a hook on the effect. |
| Block info, recipe viewers | The Jade plugin compiles and has not been seen in a client | No tooltip tour was run. |
| Self test on 1.20.1 | A watchdog ends the JVM 45 seconds after `SELFTEST DONE` if it is still alive | Seen once: the server waited forever while saving, on a point of interest task queued for a run-time dimension the checks had deleted. Not investigated further. |

Unification needs from a port: the item tag folder name (`tags/item`), an item-exists check, the recipe reload hook calling
`UnifyReload.prepare`, a loot modifier (`UnifyLootModifier`), an inventory sweep (`InventoryUnifier`) and the `/modjs unify` command.
Ore swapping needs a biome modifier (`UnifyOreBiomeModifier`), `OreUnifier` and a chunk-load listener. Everything else (`common/unify`) is shared.

## Porting the Fabric module to another version

`fabric-26.3` is the reference for the 26.x versions, `fabric-1.21.1` and `fabric-1.20.1` for obfuscated ones (mixins in `mixins/fabric121` and
`mixins/fabric120`). Copy one to `fabric-<mc>`, then work down this list. Apart from the name table of the obfuscated versions, nothing in it is
generated. The files that differed between the NeoForge modules of two versions differ the same way here, so `git merge-file` with the NeoForge
file of the reference version as the base and the NeoForge file of the new version as theirs does most of the work.

### Layout

- `fabric-<mc>/build.gradle`: Fabric Loom (pinned release, never a snapshot), Fabric API, Rhino as `implementation` plus `include` (Jar-in-Jar),
  the `gameTestServer` run and the task hook that writes its `eula.txt` and `server.properties`. CI finds the module by its folder name.
- `fabric-<mc>/src/main/java/com/itmecasey/modjs/fabric/`: everything that exists only because this is Fabric.
  - `Bus` and `event/`: a small event bus with event classes named and shaped like NeoForge's. The bridges (`game/GameEvents`,
    `game/ExtraGameEvents`, `worldcraft/WorldCraftHooks`, `client/ClientBridge`, the self test) listen here and are otherwise the NeoForge
    code, so a diff against `neoforge-<mc>` stays readable. When a bridge needs a new loader event, add the class here and post it.
  - `FabricEvents` and `client/FabricClientEvents`: the events Fabric API already has.
  - `reg/DeferredRegister` and `DeferredHolder`: stand-ins for NeoForge's, so the registry classes keep their shape. `registerAllNow`
    writes the entries in dependency order; a new kind of registry entry may need a place in its order list.
  - `FabricBiomeModifiers`, `PersistentEntityData`: biome modifier files and the entity `persistentData` NeoForge patches in.
- `mixins/fabric26/`: the mixins and their config, shared by all 26.x Fabric modules. A version whose targets differ gets its own
  folder (`mixins/fabric121`, ...), the way `mixins/neo26` and `mixins/legacy` are split. When only a few differ, the module excludes those
  files from the shared folder and adds a folder with its own versions: `mixins/fabric262` (farmland, ore features, item drops; 26.2 and
  26.1.2), `mixins/fabric2612` (the screen mixin; 26.1.2), `mixins/fabric264` (the command mixin; 26.4).
- `src/main/resources/modjs.accesswidener`: what NeoForge's access transformer and patches open up. `./gradlew build` validates it.

### What is hooked where

| Script-facing feature | Hook |
|---|---|
| Startup scripts and content | `ModJS.Client` / `ModJS.Server` entrypoints (after every mod's `main`), before the registries freeze |
| Generated data and resource packs | `PackRepositoryMixin` adds a `RepositorySource` to the repository that holds `ServerPacksSource` or `ClientPackSource` |
| Recipe changes, unification, biome modifier files | `ReloadableServerResourcesMixin` appends a reload listener; `recipe/RecipeReloadHook` swaps `RecipeManager.recipes` |
| Broken files in `modjs/data` | `RegistryDataLoaderMixin` (the `load` signature differs from NeoForge's) |
| Loot events and loot unification | Fabric API `LootTableEvents.MODIFY_DROPS` |
| Break, use, attack, interact, join/leave, ticks, death, respawn | Fabric API (`FabricEvents`) |
| Place, craft, smelt, food finished, hurt, effect removed | `BlockItemMixin`, `ResultSlotMixin`, `FurnaceResultSlotMixin`, `LivingEntityMixin` |
| Drop, container open/close, pickup, player tick, advancement, chat | `ServerPlayerMixin`, `ItemEntityMixin`, `PlayerMixin`, `PlayerAdvancementsMixin`, `ChatMixin` |
| Entity spawn (cancellable), spawn check, commands, explosions, trampling | `EntityManagerMixin`, `NaturalSpawnerMixin`, `CommandsMixin`, `ServerExplosionMixin`, `FarmlandMixin` |
| Item modification | Fabric API `DefaultItemComponentEvents.MODIFY` |
| Creative tabs | Fabric API `CreativeModeTabEvents.MODIFY_OUTPUT_ALL`, in a phase after the default one |
| `/modjs` and script commands | Fabric API `CommandRegistrationCallback`, in a phase after the default one |
| Script networking | Fabric API networking, one payload type in both directions |
| Scripted block item transfer | nothing: Fabric's transfer API wraps a `WorldlyContainer` block entity by itself |
| HUD, keys, entity renderers, particles, fluid models, world overlays and outlines | Fabric API client registries and `LevelRenderEvents.COLLECT_SUBMITS` |
| Title screen swap, `ClientEvents.keyPressed` | `GuiScreenMixin` (`Gui.setScreen`; before 26.2 the method is on `Minecraft`), `KeyboardHandlerMixin` |
| F3 lines | a vanilla `DebugScreenEntries` entry (26.x); older versions need a mixin on the debug overlay's line lists |
| JEI, REI, Jade | entrypoints `jei_mod_plugin`, `rei_client`, `jade` in `fabric.mod.json` (no annotations) |

### Order of work

1. Get `compileJava` green. Take version differences (renames, rendering, recipe and pack APIs) from the diff between `neoforge-26.3` and
   `neoforge-<mc>`; take loader differences from the diff between `neoforge-26.3` and `fabric-26.3`.
2. Check every mixin target and Fabric API signature with `javap` against that version's merged jar (`~/.gradle/caches/fabric-loom/<mc>/`).
   A wrong target only fails when the class loads, so compiling proves nothing about them.
3. Run `runGameTestServer` (CI copies `smoke-test/*_scripts` into `run/modjs` first; do the same locally) until `SELFTEST DONE failures=0`.
   `game/FabricSelfTest` is the part that runs the game's own code and checks that each mixin posts its event; extend it with any hook you add.
4. Read the dev client's log on the first world join. Vanilla evaluates command requirements with a source that has no server, which no
   headless check sees.
5. Run `scripts/client_tour.py fabric-<mc> --restart` (and `--jei`, `--rei`), `scripts/world_overlay_tour.py fabric-<mc>` and
   `scripts/outline_tour.py fabric-<mc>`. They copy `run/saves/modjs_info` as their world: copy `run/world` of a self-test server that ran
   with no scripts to `run/saves/modjs_info` once. They also expect a `run/options.txt` to exist.

### Traps already met

- In `fabric.mod.json`, `$` in an entrypoint class name is expanded by Gradle; `build.gradle` passes `Client` and `Server` as template values.
- `RecipeMap` has no list factory in vanilla 26.3 (NeoForge adds one); the access widener opens its constructor.
- `ServerPlayer.tick` does not call `Player.tick`; `ServerPlayer.doTick` does.
- 26.4 keeps entity renderers, menu screens and F3 entries in `BuiltInClientRegistries`; Fabric API freezes them after the client entrypoints,
  so ModJS registers into them directly.
- Fabric API for 26.2 and older has no registry access on `BiomeSelectionContext`; `FabricBiomeModifiers` takes the registries from the reload.
- Loom 1.20 (26.4) needs Gradle 9.9.
- Older versions: 1.21.1 and 1.20.1 are obfuscated on Fabric, so Loom remaps to intermediary. Rhino scripts and ModJS's reflection use official
  names, so they need a name table like the one the Forge 1.20.1 build uses (`script/names/`, `scripts/gen_name_map.py`), mixin targets need a refmap,
  and the access widener namespace changes. Data folder names and JSON formats follow the Forge module of the same version.

## Version-specific pitfalls already met

- Dimension, recipe, tag and loot JSON formats change between versions; read vanilla's own JSON from the game jar instead
  of hard-coding fields (see `DimensionEventJS.addType`).
- 26.1.2 needs `setId` on block and item properties, and has no chunk progress listener or random sequences in
  `ServerLevel`'s constructor.
- Run the headless self test on every port, and unit tests in `common/`.
- Client-only code (title screen, tooltips, key events, JEI) cannot be run here; compile it, then test with `runClient`.
