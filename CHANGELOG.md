# Changelog

## 2026.12.28

- Fixed: `BlockFacades.StateFacade` now implements Rhino's `Wrapper` across all 12 `26.x` builds and `ModJSContextFactory` overrides Rhino 1.9.3's `TypeInfo` `WrapFactory` overloads with `UnwrappingJavaObject` (plus `MappedJavaObject.of` for `TypeInfo`), so passing a block state stand-in to Java methods expecting `BlockState` (such as `ServerLevel.sendBlockUpdated`) unwraps cleanly while keeping property/method reads on the stand-in.
- Fixed: `UnwrappingJavaObject` caches bound method wrappers, rejects foreign receivers on `.call(...)`, normalizes `null` `staticType`, and delegates JS `equals`/`hashCode` calls to the unwrapped target.
- Documented: upstream Rhino 1.9.3 `Parser.defineSymbol` scoping limitation (`const` is function/script-scoped in sibling blocks and retains its first value in loops; use `let` or distinct names), and updated `docs/DEPENDENCIES.md`, `docs/REFERENCE.md`, and `docs/PORTING.md` for Rhino 1.9.3.
- Confirmed: `java.lang.Class` remains denied in `ModJSContextFactory.DENIED_CLASSES` as intentional sandbox hardening.
- Tests: added `ScriptEngineTest` coverage for `Wrapper` unwrapping, `equals`/`hashCode`, cached/receiver-checked methods, `java.lang.Class` blocking, and `let` vs `const` scoping, plus a live `ServerLevel.sendBlockUpdated` check in `smoke-test/server_scripts/smoke.js`.

## 2026.12.27

- Upgraded: `org.mozilla:rhino` from `1.7.15.1` to **`1.9.3`** across all 17 builds (Java 11 bytecode, 0 transitive deps; widened `jarJar` range to `[1.9.3,2.0)` on Forge 1.x/NeoForge).
- Adapted: `MappedJavaObject` (`TypeInfoFactory.GLOBAL.create` / `TypeInfo.NONE`), `ModJSContextFactory` (`setInterpretedMode(true)`), and `Resolver` (`TypeInfo` overload of `NativeJavaObject.canConvert`) with zero Rhino deprecations left.
- Added: `MachineViewerLayout` shared slot/geometry helper in `common/`.
- Added: `event.modded('create' | 'mekanism' | 'thermal' | 'farmersdelight')` lightweight dependency-free JSON recipe builders (`ModdedRecipes`).
- Added: `RecipeChanges.unmatchedReplacementIds()` warning logs across all 17 `RecipeReloadHook.java` modules for `replaceInput`/`replaceOutput` calls that match 0 recipes.
- Added: `RealModpackRecipesTest` covering Create, Farmer's Delight, Mekanism, Thermal, Immersive Engineering, and AE2 recipe JSONs, plus `JsonUtil.property` support for plain Java `Map`.
- Fixed: replaced deprecated JEI `slot.addItemStack(...)` with `slot.addIngredients(VanillaTypes.ITEM_STACK, List.of(...))` across all 8 `26.x` `ModJSMachineCategory.java` adapters.

## 2026.12.26

- Fixed (#11): `RecipeFilter` now supports array values for `id`, `mod`, `type`, `group`, `output`, and `input` instead of silently ignoring arrays (added Rhino-backed `RecipeFilterTest`).
- Fixed: `smoke-test/client_scripts/toasts.js` now calls `Client.skipExperimentalWarning(true)` so automated client test runs do not stall on the experimental world warning screen.

## 2026.12.25

- Added: `.displayName(title)` and `.icon(itemId)` builders on `StartupEvents.registry('recipe_type', ...)`, wired across all 13 JEI, 10 REI, and 4 EMI adapters (BEI picks up `.displayName()` automatically).
- Fixed: EMI custom icon fallback now falls back to the first recipe output if `.icon(...)` does not resolve to an item.
- Fixed (Forge 1.20.1): replaced deprecated `new ResourceLocation("modjs", ...)` calls with `com.itmecasey.modjs.ResourceIds.of("modjs", ...)` (0 `[removal]` warnings).
- Updated: bundled VS Code extension (`modjs-2026.12.25.vsix`) with `generated_ids.d.ts`/`tests/**/*.js` project setup, Quick Start README, and autocomplete for `hideRecipes`, `event.custom`, and `recipe_type`.

## 2026.12.24

- Added: native graphical custom-slot recipe categories for script-registered `recipe_type` recipes in JEI (all 13 builds), REI (all 10 builds, with 26.x `Display` overrides), and EMI (all 4 builds, with readable `getName()` titles).
- Fixed (1.20.1): use `new ResourceLocation(...)` instead of `fromNamespaceAndPath` in custom recipe category plugins.

## 2026.12.23

- Added: script profiler (`/modjs profile [on|off|report|reset]`) with zero overhead when disabled.
- Added: real-ID TypeScript generator (`/modjs types` -> `modjs/generated_ids.d.ts`).
- Added: recipe snippet exporter (`/modjs dump recipes <modid>` -> `modjs/exported/recipes_<modid>.js`, admin-only).
- Added: pack self-test runner (`/modjs test` for `modjs/tests/*.js`).
- Added: shareable pack exporter (`/modjs export [name]` -> `modjs/exported/<name>.zip`).
- Added: client script hot-reload (`/modjs reload client`).
- Added: `RecipeViewerEvents.hideRecipes` wired into all 10 REI plugins (dual-key `minecraft:` / `minecraft:plugins/` lookup) and all 4 EMI plugins, with O(1) `Set<String>` lookups in `ViewerItems.hiddenRecipes()`.

## 2026.12.22

- Added: `Color`, `Fluid` (with JS-accessible `FluidDescriptor` fields and JSON serialization), and `BlockStatePredicate` global helpers on all 17 builds, with `modjs.d.ts` typings.
- Added: recipe discovery command `/modjs recipes [query]` and unmatched removal warnings with output/substring suggestions when a literal ID or `{ id: '...' }` removal matches 0 recipes.
- Added: automatic viewer pages for custom machine recipe types (`MachineRecipeViewer`), synced to clients on reload and player login (`modjs:sync_machine_recipes`).
- Added: `RecipeViewerEvents.hideRecipes` wired into JEI on all 13 JEI-enabled builds (and `ViewerItems.hiddenRecipes()` for optional viewer adapters); replaced deprecated `getRegistryName` with `getIdentifier` on 26.x JEI plugins.
- Added: graphical Script Inspector screen (`ScriptInspectorScreen`) for `/modjs ui` across all 17 builds (scrollable, client status, Reload button).
- Updated: `org.mozilla:rhino` from `1.7.15` to `1.7.15.1` (CVE-2025-66453) across all 17 builds.
- Fixed (Fabric 26.3 & 26.4): removed duplicate `FabricBiomeModifiers.capture` call and added a `bySyncedSerializer` non-null self-test check.

## 2026.12.21

- Fixed (Fabric 26.3 & 26.4): modifying or removing recipes crashed on world join (`NullPointerException` because `bySyncedSerializer` was `null`) when other mods registered synced recipe serializers, such as Farmer's Delight Refabricated (#10).

## 2026.12.20

- Added: `ClientEvents.pauseScreen` edits the in-game Pause menu the same way `ClientEvents.titleScreen` edits the main menu — add, move, hide and restyle buttons, add text and text boxes, with the same anchors and backgrounds. A new `resume` action (also `back` and `backToGame`) returns to the game.

## 2026.12.19

- Fixed: the mod logged a mixin configuration error at startup.
- Fixed: on Minecraft 26.3 and 26.4, changes to a recipe that uses an item tag, such as the piston or the smithing table, could be left out, with an error in the log.
- Fixed: on Forge and NeoForge, the script time limit (`[script] timeoutSeconds`) was removed from `modjs-common.toml` at startup, so a changed value was lost.
- Fixed: the Skip Experimental Warning setting and `Client.skipExperimentalWarning` did not skip the experimental settings warning shown when an existing world is opened.
- Fixed: with the Skip Bypassable Warnings setting on, Optimize World started without asking about a backup.
- Fixed: `Client.hideToasts`, `Client.showToast` and `ClientEvents.toast` had no effect on Minecraft 26.2 and later.
- Fixed: on Minecraft 26.3 and 26.4, chances set in `ServerEvents.compostableRecipes` were lost after `/reload`.
- Fixed: `ServerEvents.compostableRecipes` had no effect on NeoForge for Minecraft 1.21.1, 26.1.2 and 26.2.
- Fixed: on Fabric for Minecraft 1.20.1 and 1.21.1, every entity a script added logged an error about a missing data fixer.
- Replaced calls that Minecraft and the loaders have deprecated.
- On Forge for Minecraft 1.21.1, the mod needs Forge 52.0.50 or later.

## 2026.12.18

- Performance: event-handler lookup is now constant-time no matter how many id-filtered handlers are registered, and `Persistent` writes are coalesced to at most once per server tick instead of rewriting the file on every `set`.
- Robustness: a script that runs too long (default 5 seconds per call; `[script] timeoutSeconds` in `modjs-common.toml`, 0 disables) is aborted with an error instead of freezing the game, and an error thrown from any script handler is reported and dropped instead of risking a server crash.

## 2026.12.17

- Hardened the script data channel (`Network` / `NetworkEvents.dataReceived`): a malformed, oversized, or deeply nested message is now rejected safely as a script error instead of risking a crash, and a flood of bad messages can no longer grow the script-error list without bound.
- Documented that scripts run with full Java access, a trusted-author model like KubeJS: the class filter is a convenience guard, not a security boundary, so only install script packs from sources you trust.

## 2026.12.16

- TypeScript definitions (`modjs.d.ts`): added `LangEvent.renameItem`, `renameBlock`, and `renameEntity`; `ClientEvents.titleScreen` / `TitleScreenEvent` (including `rotateBackground` and `buttonSprites`); `Client.setWindowTitle` and `Client.setWindowIcon`; and typed 2D `Overlay` methods with percentage `x`/`y` positions.
- Packaging: Forge and NeoForge 1.20.1 now ship as a single `forge-1.20.1` jar tagged for both loaders (17 release jars total).

## 2026.12.15

- `ClientEvents.titleScreen`: `event.rotateBackground(textures, seconds, fadeSeconds)` crossfades through background textures across all builds.
- `Overlay`: `x` and `y` positions now accept percentages (such as `x: '-33.33%'`).
- `Client.setWindowTitle(title)` and `Client.setWindowIcon(textureId)` customize the game window title and icon (from launch in `startup_scripts`, or immediately in `client_scripts`).
- Added the ModJS icon in the Mods list (`iconFile` / `logoFile` / `icon`), `[client]` config toggles (`skipExperimentalWarning` and `skipBypassableWarnings`) with `en_us.json` translations for both `unify` and `client` config screens, and a one-time chat hint when another experimental-warning mod is installed while `client.skipExperimentalWarning` is off.

## 2026.12.14

- **Fabric support.** ModJS now runs on Fabric for Minecraft 26.4, 26.3, 26.2, 26.1.2, 1.21.1 and 1.20.1. Fabric API is required. A few things work differently there: there is no in-game settings screen (edit `config/modjs-common.toml`), and `viscosity`, `temperature` and `density` of a script fluid have no effect.
- **Minecraft 26.4 support** on NeoForge, Forge and Fabric. On 26.4 a script command with a `requires` function shows in command suggestions for players who may not run it (running it is still refused), and `density`, `viscosity` and `temperature` of a script fluid have no effect on NeoForge.
- Fixed: `ClientEvents.toast` could get an empty message for a toast's text, and `Client.showToast` now finds the game's toast type on every supported version.
- `/modjs features` and `Platform.supports('fluid_properties')` say whether this build applies `viscosity`, `temperature` and `density` to script fluids.

## 2026.12.12 (all builds)

- Fixed: one broken file in `modjs/data` (or one written by a script) could stop every world from loading, for example an advancement naming an item from a mod that is not installed, or a worldgen file naming something that does not exist. The game now loads the world without that file. The log and the server script errors name each file left out and why. Files that depend on it are left out too (advancement children, and anything that refers to it). If the broken file replaced one of the game's or another pack's, that one is used instead. Other packs are not touched.

## 2026.12.11 (NeoForge and Forge 26.3)

- Fixed: left-clicking a row in the script library screen did not select it. Minecraft 26.3 numbers the mouse buttons 1 (left), 2 (middle) and 3 (right).

## 2026.12.10 (NeoForge builds and the Forge 1.20.1 jar)

- Fixed: the game crashed during startup with a `NullPointerException` in "Config loading" when `config/modjs-common.toml` existed without the `unify.inputs` value, for example a trimmed file shipped with a modpack. The missing value now takes its default.
- The other Forge builds (1.21.1, 26.1.2, 26.2, 26.3) are unchanged and stay at 2026.12.9.

## 2026.12.7

Everything below is in all nine builds (Forge and NeoForge on 26.3, 26.2, 26.1.2 and 1.21.1, and Forge on 1.20.1 with NeoForge 1.20.1 sharing its jar), except enchantments, which need Minecraft 1.21 or newer.

- **Mob effects and potions.** `StartupEvents.registry('mob_effect')` makes effects with a category, color, attribute modifiers and `onTick`, `onApplied` and `onRemoved` hooks; `StartupEvents.registry('potion')` makes potions from effects, with `.brewedFrom(inputPotion, ingredient)` for the brewing recipe. `Utils.addEffect`, `removeEffect`, `hasEffect` and `getEffectAmplifier` work on any living entity.
- **Sound events, particle types and damage types.** `registry('sound_event')` (with `sounds.json` written for you), `registry('particle_type')` (sprite particles from your pack's textures) and `registry('damage_type')` with death messages, plus `Utils.hurt(entity, typeId, amount)`.
- **Enchantments (Minecraft 1.21 and newer).** `registry('enchantment')` writes a data-driven enchantment. On 1.20.1 it reports a clear error instead.
- **Block states.** `.property(name, min, max)`, `.property(name, bool)` and `.property(name, [values])` on a scripted block, with `.stateModel(when, model)` and `.stateTexture(when, texture)` per state, and `world.setBlockProperty(x, y, z, name, value)`.
- **Custom recipe types.** `registry('recipe_type')` registers a data-driven type for scripted machines; `event.custom(type, body)` adds recipes of it, and `Utils.findRecipe(type, items)` and `Utils.recipesOfType(type)` read them.
- **Structure placement.** `world.placeStructure(id, x, y, z, options)` places a structure template (rotation, mirror, integrity, seed, ignoreEntities, replaceAir) and `world.structureSize(id)` reads its size.
- **Sided item access.** `inventory({ slots, sides })` says which slots each face exposes, and a slot can say `noExtract: true`. Hoppers and other mods' pipes now respect slot rules (`accepts` and `output`) and the sides; before, hoppers could put items into output slots.
- **`.shape(boxes)` makes a model.** The block's model is generated from the boxes; a model or blockstate file in your pack still wins.
- **Title screen background `'dirt'`** draws a tiled dirt texture on every build; before it drew a flat dark screen on 26.x and 1.21.1.
- On Forge, a mob effect's `onRemoved` runs once per removal, after the effect is gone.
- `Platform.supports('enchantment')` says whether this build supports a ModJS feature, `Platform.features()` returns a script array of `{ id, supported, note }` for every feature, and `/modjs features` prints the same list (everyone can run it). An unknown id is an error that names it and the nearest ids. The "not supported on this build" error for enchantments on 1.20.1 is built from the same data. Shared code in `common`; every build has the command.

## 2026.12.6

- A block model or blockstate file a pack ships for a scripted block (`assets/<namespace>/models/block/<id>.json`, `blockstates/<id>.json`) now wins over the generated one. A block with the `orientable` model keeps its `facing` property and rotation, so a pack can give it a fully custom look (a low belt, a stair-like shape) without losing the way it turns to face the player. NeoForge 26.2 build; the code is in `common`.

## 2026.12.5

Everything listed under 2026.12.3 and 2026.12.4 as "NeoForge 26.2" now works on every build: Forge 26.2, NeoForge and Forge 26.3, NeoForge and Forge 26.1.2, NeoForge and Forge 1.21.1, and Forge 1.20.1 (NeoForge 1.20.1 uses the same jar). NeoForge 26.2 stays at 2026.12.4, which already has all of it.

- Scripted block entities (`neighbor`, `getDimension`, `getFacing`, `insert`, saved data and values), block look and shape, slot rules, `level.forceLoad`, title screen button sprites and creative tab removal are in all builds.
- On Forge, creative tab removal drops every variant of an item from a tab and has no separate search-tab removal, because Forge's tab event has one list for both.
- On 1.20.1 there is no GUI sprite system, so button sprites are read as plain textures and drawn as nine slices; the border comes from the picture's `.png.mcmeta` (`gui.scaling.border`), or the whole picture is stretched without one.

## 2026.12.4

For scripted games built on ModJS (a whole mod made from scripts). The pack, stagger and `fill` pieces are in shared code; the block entity, block look and shape, force-loading and creative tab pieces are on NeoForge 26.2 only until they are ported.

- **Script packs from other mods.** `ScriptManager.addRoot(path)` adds a folder (or a folder inside a mod's jar) laid out like `modjs/`. Its scripts, assets and data load first, so the game folder's own files override them; `require('lib/x')` looks in the game folder first, then in each pack. A mod calls it before the startup scripts run.
- **Scripted block entities reach their neighbors (NeoForge 26.2).** `be.getDimension()` and `be.neighbor(dx, dy, dz)` (the scripted block entity at an offset, or `null`) let a tick handler hand items on with `be.neighbor(1, 0, 0).insert(id, count)`. `Utils.blockEntity(...)` and `event.blockEntity` now also have `insert`, `getData`, `setData`, `getValue`, `setValue` and `isScripted()`, so a click handler can keep a cooldown in a scripted block's data.
- **Tick staggering.** `.stagger(true)` on a scripted block spreads `onTick(interval, ...)` over the interval by block position, so a thousand blocks do not all run on the same tick. Off by default, so existing scripts keep their timing.
- **Block look and shape (NeoForge 26.2).** `.noOcclusion()`, `.noCollision()`, `.shape([[x1, y1, z1, x2, y2, z2], ...])` (pixel units, 0 to 16) and `.renderType('solid' | 'cutout' | 'cutout_mipped' | 'translucent')`, which is written into the generated model.
- **`level.fill(x1, y1, z1, x2, y2, z2, block)`** fills a box and returns how many blocks changed (limit 262,144 blocks per call), and **`level.forceLoad(chunkX, chunkZ, on)`** keeps a chunk loaded (NeoForge 26.2; other builds return `false`).
- **Title screen button sprites (NeoForge 26.2).** `event.buttonSprites({ idle, hover, pressed })` draws the title screen's buttons from your own nine-slice sprites (for example `'mypack:widget/button'`, the file `textures/gui/sprites/widget/button.png` with its `.mcmeta`). The game's own buttons have no pressed look; these are pressed while the mouse is down on them and act when it is let go over them.
- **Slot rules (NeoForge 26.2).** A slot in `inventory({ slots: [...] })` can say `output: true` (players and `be.insert` never put items in it; scripts fill it with `setItem`) or `accepts: ['mod:item', ...]` (only those items go in), so a machine's input and output slots behave like a furnace's.
- **`be.getFacing()` (NeoForge 26.2).** The way a scripted block with an `orientable` model faces (`north`, `east`, `south`, `west`), also on `event.blockEntity` and `Utils.blockEntity`, so a tick handler can pass items to the block in front.
- **Creative tabs can lose items (NeoForge 26.2).** In `StartupEvents.modifyCreativeTab`, `event.remove(...ids)` and `event.removeAll()` take items out of a tab, including the game's own, and ModJS runs this after other mods have filled the tab.

## 2026.12.2

(2026.12.1 was tagged but its release build failed on one test, so it was never published; this release carries the same changes plus the fix.)

All ten builds (shared code).

- **Fixed: `event.drops` in `ServerEvents.lootDrops`** is a real script array (`length`, `map` and `forEach` work on every build, including 1.20.1).
- **Script load priority.** Put `// priority: 10` in the leading comment lines of a script to load it before others in its folder. Higher numbers load first, the default is 0, negative numbers load last, and equal priorities keep path order. A value that is not a whole number is reported and the script loads at 0.
- **Key names instead of key numbers.** New global `Keys`: `Keys.code('g')` is 71, `Keys.name(71)` is `'g'`. Letters, digits, punctuation, `space`, `enter`, `f1` to `f25`, arrows, `page up`, keypad keys and modifiers work, and case, spaces and `_` do not matter. `ClientEvents.keyBindings` (`event.register('pack:open', 'g', 'Open')`) and `ClientEvents.keyPressed('f6', ...)` take a name or a number. An unknown name is a script error that names the key.
- **New: custom entities.** `StartupEvents.registry('entity_type', event => event.create('mypack:ruby_golem')...)` registers a mob with a hostile, neutral, passive or no AI preset, health, speed, damage, armor and size, a spawn egg, a name, and a renderer that draws the game's humanoid or pig model with your skin (a placeholder skin is made when you have none). Drops, spawns and reactions use the normal script APIs.
- **Natural spawning for scripted entities.** `.spawn({ biomes, weight, minCount, maxCount, rule })` on an entity type adds it to biomes and registers the game's own spawn rule for it (`monster`, `animal`, `water` or `any`, chosen by default from the category and movement), so monsters, animals, flyers and water creatures spawn on their own.
- **Flying and swimming entities.** `.movement('fly')` and `.movement('swim')` on an entity type: flyers hover and fly with the game's flying navigation and controls and take no fall damage; swimmers are water animals with water navigation and smooth swimming, and suffocate on land. The AI presets and goals follow the movement (`wander` flies or swims).
- **Custom models, animations and AI for entities.** `.geometry(...)` draws an entity with your own Bedrock model from Blockbench, `.animations(...)` plays its idle, walk and attack animations (rotation, position and scale keyframes, loops, smooth blending), and `.goal(...)`, `.target(...)` and `.clearGoals()` build the AI from built-in goals (`melee_attack`, `wander`, `panic`, `avoid`, `leap_at_target`, `nearest` target and more) or goals you write with `canUse`, `start`, `tick` and `stop` functions and a `mob` helper.
- **`require()` for script modules.** `require('./lib/util')` or `require('lib/util')` loads another file and returns its `module.exports`. Files run once per reload, cycles work, `.json` files load as objects, and errors show the module's own file and line. A file in a `lib` folder or with `// module` on its first comment lines is only loaded by `require` and not run on its own.
- **Saved data of entities and block entities.** `Utils.readNbt(target)` and `Utils.mergeNbt(target, data)` for entities and block entities, `Utils.persistentData(entity)` and `Utils.mergePersistentData(entity, data)` for custom data (also on players).
- **Sounds and particles.** `Utils.playSound`, `Utils.playSoundTo` and `Utils.spawnParticles`, built on the game's own commands so they match every version; custom sounds work through `sounds.json` in the assets folder.
- **Advancements.** `ServerEvents.advancements(event => event.add(id, { icon, title, criteria, rewards, ... }))` writes the advancement JSON for the running version; `Utils.grantAdvancement` and `Utils.revokeAdvancement` give and take them.
- **Loot for every table.** `ServerEvents.lootDrops(event => ...)` can add, remove, replace and multiply the items of any loot roll (blocks, mobs, chests, other mods' tables), by table, block, entity or tool.
- **The VS Code extension ships in the jar.** On launch ModJS writes `modjs/vscode/modjs-<version>.vsix` (never replacing a file that is there); install it with "Extensions: Install from VSIX...". `scripts/bundle_vsix.py` refreshes the bundled file after the extension changes.
- **Key combinations.** `'ctrl+t'`, `'ctrl+shift+f5'` and so on work in `ClientEvents.keyBindings` and `ClientEvents.keyPressed`; a combo fires only with exactly those modifiers held. `keyPressed` events now have `e.ctrl`, `e.shift`, `e.alt`, `e.super` and `e.modifiers`, and `Keys.combo('ctrl+t')` parses a combo. The modifier tracking is in shared code, so it behaves the same on every build.

## 2026.11.39

All ten builds (the settings code is shared; each build registers the loader's own config spec).

- **ModJS's own settings are a real mod config.** They are in `config/modjs-common.toml` (a NeoForge `ModConfigSpec` / Forge `ForgeConfigSpec` file with a comment per setting and the allowed values listed), built from one list in shared code and pushed into the shared code when the loader loads or reloads the file. NeoForge 1.21.1 and newer show them on the mod's config screen. The `[unify]` table holds what `modjs/config/unify.json` held (`registerMaterials`, `materials`, `kinds`, `includeVanilla`, `colors`, `prefer`, `auto`, `autoFluids`, `oreWorldgen`, `oreChunks`, `inputs`, `skipMods`, `skipItems`, `skipRecipes`, `swapInventories`, `convertRecipes`); `colors` is now a list of `"name=#rrggbb"`.
- **Nothing is lost when you update.** When `modjs-common.toml` does not exist and `modjs/config/unify.json` does, every value you set is imported once under the same name; invalid values use the default and are logged, unknown keys are ignored, and the log lists what was imported. After checking that the new toml holds every migrated value and that the old file was read without a problem, ModJS moves `unify.json` to `unify.json.back` (a first line says where and why it migrated, then the exact original content; an existing `.back` is never overwritten, the next is `.back2`) and logs one line with the paths. If anything fails, or the old file is corrupt or only partly readable, `unify.json` stays where it is and the log says why. Once the toml exists nothing is imported again, so a toml you edited is never overwritten. Every released version (2026.11.24 and later) wrote the same file, and the unit tests import the exact files they wrote and files edited from them, including empty, corrupt, partial and wrong-type ones.
- **Script configs default to TOML.** `Config.register('name', ...)` now creates `modjs/config/name.toml` (a `#` comment per entry, a `[table]` per group) instead of `name.json5`. A config that already has a `name.json5` keeps using that file as it is (read and saved as JSON with comments, never converted), and a toml wins when both exist. The format is documented on the wiki's Config files page.

## 2026.11.38

All ten builds.

- **New: villager and wandering trader trades.** `Villagers.addTrade(profession, level, trade)`, `addTrades`, `replaceTrades` (the pool of a level becomes exactly these trades), `removeTrades(profession, [level,] filter)` (a function or `{ level, give, want, id }` with `*` wildcards) and `clearTrades(profession)`, for vanilla and modded professions and `minecraft:wandering_trader`. A trade has one or two costs, a result (with `components` on 1.21.1 and 26.x, `nbt` on 1.20.1), `maxUses`, `xp`, `priceMultiplier`, `demand` (1.20.1 and 1.21.1), conditions `villagerType` and `biome`, and a `when` function (1.20.1 and 1.21.1). On 26.1.2, 26.2 and 26.3, where trades are data, ModJS writes the trade files and the level tags (starting from the original tags, including the tags they reference, so shared trades can be removed); on 1.20.1 and 1.21.1 the trade lists are changed when a world starts. **New: villager professions.** `Villagers.profession(id, { jobSite, secondarySite, requests, workSound, name, texture, trades })` or `StartupEvents.registry('villager_profession', ...)` register a profession (any namespace) with its job site point of interest, a work sound, a name, a skin (a copy of a vanilla skin, or your own texture in the assets folder) and the trades of each level, which use the trade API above; on 26.x ModJS writes the profession's trade sets. Wiki page "Villager trades", typings, `examples/villagers`.

## 2026.11.37

All ten builds compile (the dump is shared code; every build has its own mod list hook and command registration). Seen in a real client on Forge 1.20.1 and NeoForge 1.21.1.

- **New: `/modjs dump`.** Writes everything scripts can reference into `modjs/probe/`: the ids of every registry (items, blocks, fluids, entity types, block entity types, enchantments, effects, biomes, dimensions, sounds, particles, creative tabs, villager professions, recipe types and every registry mods add), the tags of each registry, block state properties and values, recipes from the loaded data packs, loot table and advancement ids, the command tree, game rules and the id and version of every mod. Run in a client world it also writes the English language keys, the file ids of all textures, models, block states, particles, fonts and sounds in the loaded resource packs, and the key mappings. It runs in 8 millisecond slices so the game keeps ticking and prints its progress in chat. Operators can run it, and anyone in single player.
- **New: generated typings.** `probe/ids.d.ts` (`ItemId`, `BlockId`, ... and `ItemIdLike` forms that also accept any string), `tags.d.ts`, `states.d.ts`, `recipes.d.ts` (recipe JSON shapes), `overloads.d.ts` (id-typed overloads for the recipe and tag events) and `api.d.ts` (methods of the real event and builder classes that `modjs.d.ts` does not list). `jsconfig.json` is updated by the dump only when it is missing or the file ModJS generated.
- **New: VS Code extension** in `vscode-modjs/`: completion, hover and go to definition for ids, tags, recipe ids, mod ids, game rules and language keys, warnings for unknown ids and event names, snippets and a status bar item. Build with `npm install` and `npm run package`.

## 2026.11.36

All ten builds (the config code is shared; each build has a one-line client tick call and the `/modjs reload config` command).

- **New: config files for scripts.** `Config.register(name, schema, { side })` declares typed settings (`Config.number`, `integer`, `bool`, `string`, `choice`, `list`, nested groups, or plain values) and returns an object: `cfg.speed`, `cfg.nested.limit`, `cfg.speed = 3`, `cfg.get/set/save/reload/onChange`. The file is `modjs/config/<name>.json5` (`<name>-client.json5` and `<name>-server.json5` for the other sides): JSON with `//` comments, created with the defaults and a comment above every entry. An existing file is never rewritten when ModJS starts or reloads: missing entries and wrong or out-of-range values use their defaults with a log line, an unreadable file is left alone, and scripts never fail because of the file; `cfg.save()` writes the whole file and keeps a `.bak` copy of a file you edited. Files are checked about once a second and `onChange` runs after edits; `/modjs reload config [name]` reads server and common configs again. Config values are not synced to clients. Wiki page "Config files", typings, `examples/config`.
- **Config sharing between scripts is defined and tested.** A config is one object for all scripts of all types: `Config.get(name)` (null before registration, new `Config.has(name)`), writes visible at once and delivered to every `onChange`, `save()` from any script. Registering a name again keeps the config and its in-memory values (checked against the latest entries, which win; one log line when they differ); another side is refused with a log line; a script reload keeps the configs and other scripts' references. A script type is now recognized from the calling scope, so `onChange` registered from a function that runs later is delivered on the right side.
- **Safer file handling.** ModJS only creates files that do not exist (the example scripts for a script folder that did not exist, `jsconfig.json`, `config/unify.json`, a new config file) and never replaces a user file; the one folder it owns is `probe/`, whose `modjs.d.ts` is rewritten only when it differs. Every file ModJS writes (those, `JsonIO.write`, persistent data, the dimensions file of a world) goes through a temporary file and an atomic move, so a crash cannot leave a truncated file. Deleting a script-created dimension refuses any folder that is not inside a `dimensions` folder of the world.

## 2026.11.35

All ten builds (the new calls are in the shared code and every build has its own drawing and game hooks).

- **New: `Overlay.outline(id, positions, { color, width, fill, throughWalls })`.** Outlines, and optionally tints, any block in the world; `positions` is what `world.connected` or `world.findBlocks` return (or `[x, y, z]` arrays). Sets hold up to 4096 blocks; calling it again with the same id replaces them; `Overlay.getOutline` and `Overlay.removeOutline` find and remove them. `color` is the border, `fill` an optional tint with alpha (none by default), and `connected: true` draws one merged outline around the whole group (only the outer edges, none between touching blocks) while `false` outlines each block on its own. `throughWalls` draws over blocks in front on 1.20.1 and 1.21.1; `width` is honored on 26.x. `Overlay.outline(positions, options)` works without an id. **Forge 26.1.2, 26.2 and 26.3 draw outlines only while the crosshair is on a block** (Forge has no level-wide render event there; the block highlight callback is used); every other build draws always. (GitHub issue 3)
- **New: reading the client's world.** `Client.lookingAt()` answers `{x, y, z, id, face, distance}` for the block under the crosshair (or null), `Client.world` has the read calls of `event.world` (`getBlock`, `matches`, `findBlocks`, `connected`, ...) for loaded blocks, and `Client.getBlock(x, y, z)` is a shortcut. Changing calls are errors on the client. (GitHub issue 3)
- **New: `Client.isKeyHeld(id)`** for keys registered with `ClientEvents.keyBindings`, so a tick handler can follow a held key. An unregistered id is an error. (GitHub issue 3)
- **New: `event.breakBlock(x, y, z)` and `event.breakBlocks(positions)`** break blocks as the event's player: the tool in hand is used (durability, enchantments, drops), hunger goes down, game mode and protection mods can refuse. They must be loaded, not air and within 64 blocks. Breaks started this way skip `BlockEvents.broken` handlers (no recursion); pass `true` as the last argument to run them (nesting stops at 3 levels), and `event.fromScript` tells a handler where the break came from. `breakBlocks` goes nearest first and stops when the tool breaks. (GitHub issue 3)
- **Fix (Forge and NeoForge 26.3): keys registered with `ClientEvents.keyBindings` were bound to the wrong key, and the game could crash.** Minecraft 26.3 switched its input to SDL, where a key mapping holds an SDL scancode, not the GLFW code that scripts give (`event.register('pack:menu', 71, ...)` meant G but became scancode 71, Scroll Lock). Script key codes are now translated to scancodes when the key is registered, and the `keyPressed` event translates the game's scancode back to the GLFW code (`event.key`). Unbound (-1) and unknown keys stay unbound. Script code is unchanged: GLFW codes everywhere. 26.1.2 and 26.2 still use GLFW codes and are not affected; 1.20.1 and 1.21.1 are not affected.
- **Fix (Forge 26.1.2, 26.2, 26.3): `e.cancel()` in `BlockEvents.broken` now stops the player's break.** Forge 26.x reads the break event's result, which ModJS did not set, so the cancel was ignored there.
- Example `examples/vein-miner` (hold a key to outline a tree, break one log to fell it with your tool), wiki page "Vein miner", typings and wiki sections for all of it.

## 2026.11.34

All ten builds.

- **Fix (26.1.2, 26.2, 26.3): a title screen button with an item icon no longer crashes the game.** On 26.3 the main menu can draw before the item holders have their components bound (`Components not bound yet`). On the title screen the components are never bound, so the icon is drawn from the item's own texture file (`textures/item/NAME.png`, then `textures/block/NAME.png`); items without a single flat texture show no icon there. In a world the real item model is drawn and the stack is kept for the next frames. (GitHub issue 2)
- **New: anchors on the title screen and your own screens.** `button`, `text` and `input` take `anchor` (`topleft`, `top`, `topright`, `left`, `center`, `right`, `bottomleft`, `bottom`, `bottomright`, the same names as `Overlay`). `x` and `y` are then offsets from the anchor point and the widget's matching edge or corner lines up with it, recomputed on every resize and fullscreen change. `x` and `y` also take a share of the screen as text (`'25%'`). Without an anchor nothing changes. (GitHub issue 4)
- **New: read and change the blocks around an event.** Gameplay events have `event.dimension` and `event.world` with `getBlock(x, y, z)` (`{id, properties}`), `getBlockId`, `matches`, `isLoaded`, `findBlocks` (a box), `findBlocksAround` (a cube), `connected` and `connectedSame` (flood fill through connected blocks, optionally diagonal, with a limit), `destroyBlock(x, y, z, drop)`, `setBlock` and `bonemeal(x, y, z)`. Matchers are ids, `#tags` and state values (`minecraft:wheat[age=7]`). Searches are capped (262,144 blocks per box, 4,096 results). (GitHub issue 5)
- **New: block tags in block events.** `BlockEvents.broken('#minecraft:logs', ...)` (and `placed`, `rightClicked`, `leftClicked`) run for every block in the tag; a block that matches an id handler and a tag handler runs both once. (GitHub issue 5)
- **New: crouch events.** `PlayerEvents.sneakStarted` and `PlayerEvents.sneakStopped`, and `event.sneaking` on every event with a player. With `world.bonemeal(x, y, z)` a script can grow crops and saplings when a player crouches next to them. (GitHub issue 6)
- Wiki page "Reading and changing blocks around an event", typings, and the title screen page with the anchor section.

## 2026.11.33

All ten builds.

- **New: your own namespace.** `event.create('mypack:ruby')` in `StartupEvents.registry` registers `mypack:ruby`; a plain `ruby` still goes to `modjs:ruby`, so existing scripts do not change. It works for items, blocks (including scripted blocks and their menus), fluids, creative tabs, tool tiers and armor materials. Models, blockstates, language entries, loot tables, tags, repair tags and the default textures (`mypack:item/ruby`) are written under `assets/mypack` and `data/mypack`, and a mod-ids check refuses a namespace that is not lowercase letters, digits, `_ . -` or is `minecraft`. A duplicate is checked per full id (`modjs:ruby` and `mypack:ruby` can both exist), and an item and a block with an item that share a full id are reported. `event.namespace('mypack')` makes the plain ids of one handler go to that namespace. Unify, tooltips and the recipe viewer pages use the full id.
- **New: in-world crafting** (like the Lychee mod): `ServerEvents.worldRecipes(event => {...})` with right-click an item on a block (`itemOnBlock`), left-click (`leftClickBlock`), dropped items in a block such as water or a cauldron (`itemsInBlock`) or on top of one (`itemsOnBlock`), an anvil landing on a block (`anvil`), lightning (`lightning`, optionally with items lying nearby), random block changes near players (`randomTick`) and breaking blocks with extra or replaced drops (`blockBreak`). Recipes can need sneaking, a hand, a tag, a block state, can use up or keep the item, wear the tool, roll a chance, turn or remove the block, drop or give items and run a command. Every recipe shows up as an information page in JEI, EMI, REI and Barely Enough Items on the items it involves. Script only; `/modjs reload` applies changes.
- Examples in `examples/namespaces` and `examples/world-recipes`, wiki pages, typings.

## 2026.11.32

All ten builds.

- **New: world overlays.** `Overlay.at(x, y, z)` in a client script draws text, item icons, bars and textures in the world over a block, with sizes in blocks, a `face` (`billboard`, or lying flat on any side of the block), alpha, layers, animation, a per-element `distance`, a global `Overlay.world.maxDistance` and an element cap (`Overlay.world.maxElements`, nearest blocks first). Elements in unloaded chunks and on faces that point away are skipped. `Overlay.forBlock('modjs:id', (at, data, pos) => {...})` describes the overlay of every block of that id from the data it syncs, and runs again when the data changes. On Forge and NeoForge 1.20.1 and 1.21.1 and on NeoForge 26.x the overlay draws over any block; Forge 26.x has no level-wide drawing hook, so there it draws over ModJS's own block entities (scripted and storage blocks).
- **New: scripted blocks with real inventories and unique textures.** `.textures({ top, bottom, side, north, ... })` gives each face its own texture and `.model(...)` chooses cube, column, bottom and top, or `orientable` (the block turns to face the player and gets a `facing` property) or your own model file. `.inventory({ slots, stackLimit, values })` and `.entity()` give a block a block entity with slots (any positions on the screen), a saved data map that syncs to clients, and named numbers that reach an open screen; `.onTick(interval, be => ...)` runs on the server, `.onButton((id, be, player) => ...)` handles screen buttons, and `.screen(screen => ...)` describes the screen with the existing screen building blocks plus `size` and `bar`. The menu is a real container menu: Shift-click, hoppers and drops work, and the block's items are saved with it. `container(rows)` is unchanged.
- Four new example files in `examples/world-overlay` (a smelter machine, its overlay, textures and the screenshot tour), two wiki pages and typings for all of it in `modjs.d.ts`.
- ModJS now ships a small white texture (`modjs:textures/misc/white.png`) for the filled parts of world overlays, because 26.x no longer has the vanilla one.

## 2026.11.31

All ten builds.

- **Fix (Forge and NeoForge 1.20.1): the jar now loads in a normal game.** Versions 2026.11.28 to 2026.11.30 were built with development names and crashed a real Forge or NeoForge 1.20.1 install at startup (`NoSuchFieldError: Registries.CREATIVE_MODE_TAB`); the automatic checks only run in a development game, which hides this. The jar is now converted to the names a real 1.20.1 game uses, and the same file is uploaded for NeoForge 1.20.1 (checked in real Forge 47.4.28 and NeoForge 47.1.106 installs: mod loads, events fire, recipe changes apply). Item and block changes (`ItemEvents.modification`, `BlockEvents.modification`) find their fields by those names.
- **Fix (Forge and NeoForge 1.20.1): scripts can call Minecraft's own classes and methods by their usual names.** A normal 1.20.1 game only knows its own names (`m_82127_`, `f_42415_`), so `Items.DIAMOND`, `server.getRecipeManager()` and `Commands.literal` failed with "has no public instance field or method named". The script engine now translates the usual names with a table made from the build's own mappings (static and instance fields and methods, overloads, inherited methods, `player.health` style access, field writes). Checked in real Forge 47.4.28 and NeoForge 47.1.106 installs, where Jade also shows ModJS's info lines. The development game and newer versions are not affected.

- **New: the overlay.** `Overlay.bar`, `text`, `rect`, `image` and `item` create elements once in a client script; you change their fields afterwards (`bar.value = 40`) and the game draws them every frame. Progress bars have a value and a max, a color blend, a border, a label with `{value}`, `{max}` and `{percent}`, and a `smooth` option that eases the fill to a new value. Text has size, shadow, outline, alignment and a background box. Everything takes colors as numbers or `"#RRGGBB"` strings, an anchor (corners, edges, center), a layer and an alpha. Elements can `animate` any number field with an easing, `fadeIn`, `fadeOut` and `pulse`. See the new Overlay page on the wiki.
- **New: pictures on buttons.** Buttons on the title screen and on your own screens take `icon` (an item id or a texture), `iconSize` and `iconSide`.
- **Fix (Forge 1.21.1): the scripted title screen now shows.** Forge 52.1.21 never delivers its screen-opening event, so ModJS swaps the screen in when the vanilla one initializes. Seen in a real Forge install.

## 2026.11.30

All ten builds.

- Added `ClientEvents.hud` for scripted text and filled rectangles, with scaled GUI coordinates, ARGB colors, and per-frame cancellation.
- Removed obsolete global-loot-modifier list metadata on NeoForge 26.1.2 and 26.2; the loader now discovers modifiers directly and was trying to parse the old list as a modifier. Added a resource-manager registration check.
- Added rebindable scripted keys in Minecraft Controls, stable saved binding ids, and `ClientEvents.keyBindingPressed`.
- Added JEI bridges on NeoForge 26.1.2, 26.2 and 26.3, and legacy vanilla category aliases on JEI 1.20.1.
- Added native EMI bridges on Forge/NeoForge 1.20.1 and NeoForge 1.21.1, and REI bridges on those builds plus NeoForge 26.x. All support item hiding, information pages and category hiding.
- Test worlds now begin in Peaceful with natural and special mob spawning disabled before launch.
- Added repeatable isolated client checks for dimension restoration across clean game restarts, saved blocks, and logout/unload events.

## 2026.11.29

All ten builds.

- **Fix: `.glow(true)` on an item builder did nothing.** Plain items now shimmer like enchanted ones (tools and armor made with `.tool` or `.armor` do not take it yet).
- **Fix: a block made with `.noItem()` broke data loading on 26.3.** Its loot table named an item that does not exist; such a block now drops nothing unless `.drops(...)` is set.

- **`ClientEvents.leftDebugInfo` and `rightDebugInfo` now work on NeoForge 26.x.** The loader dropped its F3 text event, so the lines of both events show as one block, left ones first. Seen on a real client on 26.1.2 and 26.3.

- **Fix: a scripted title screen drew the Minecraft logo twice and garbled on 1.20.1.** It now draws the logo like the game does. Seen on a real client (docs/frames/title-forge-1.20.1.png), with the panorama, the scripted buttons and text, and a script-added splash line.
- Test only (all ten builds): the self test generates chunks and counts the ore a script added with `WorldgenEvents.addOre`.
- **`ItemEvents.modification` can now change `rarity` on 1.20.1.** Before, it was logged as unsupported. A new self-test check covers it.

## 2026.11.28

All ten builds.

- **Fix: the text box in your own screens ignored `initial`,** the option name the wiki and reference document. `initial` now sets the
  starting text; `value`, the older name, still works.
- Checked on a real client on every build: 31 of the 34 gameplay events (blocks, items, players, entities, ticks, explosions), a script
  message from the client to the server and the reply back, and a scripted screen. Forge 1.21.1 has an open problem in the development
  client (see docs/PORTING.md).

## 2026.11.27

Forge and NeoForge 26.3, 26.2 and 26.1.2 (six builds); the other four builds stay at 2026.11.26.

- **Fix: fluids registered by scripts were drawn as the pink-and-black missing texture on Forge and NeoForge 26.x.** They now use the vanilla water
  textures tinted with the fluid's color, as on the older versions.
- Checked on a real client on every build: the `/modjs hand`, `toolbar`, `inventory` and `reload` commands (a script added while the game ran
  is picked up by the reload), a player death, and one example script that registers every kind of content (`examples/registry`).
  Known open problem: on Forge 1.21.1, a dev client opened with Quick Play has no `/modjs` command (see docs/PORTING.md).

## 2026.11.26

All ten builds (Forge and NeoForge for 26.3, 26.2, 26.1.2, 1.21.1 and 1.20.1).

- **New: `InfoEvents`.** Scripts add lines, bars and item icons to what Show Me What This Is and Jade show for a block or entity,
  for their own blocks and entities and for any other block or entity (`InfoEvents.block(id, event => ...)`, `InfoEvents.entity(...)`).
  Show Me What This Is works on every build. Jade works on NeoForge 26.3, 26.2, 26.1.2 and 1.21.1; Forge has no Jade build for those
  versions, and Jade 1.20.1 is only compile-checked. `Client.screenshot(name)` saves a frame from a client script.
- **Fix: NeoForge 26.1.2, 26.2 and 26.3 crashed when the client loaded.** The toast manager was created before the game instance
  existed, and NeoForge 26.x also needs the client side of the `modjs:data` network message registered on its own event.
- **Fix: Forge 26.3, 26.2, 26.1.2 and 1.21.1 showed "Worlds using Experimental Settings are not supported" for every world,** so a
  world would not open until the player clicked through. The ore biome modifier shipped inside the jar caused it. It is now written
  into the generated data pack, and only while `Unify.ores()` is on. A pack that turns that on will still see the screen once per
  world on those Forge versions. NeoForge and Forge 1.20.1 are not affected.
- **Fix: a creative tab filled by a script listed each of its items twice,** which crashed 26.3 when the tab contents were built.
