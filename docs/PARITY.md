# KubeJS parity checklist

Event names come from the KubeJS wiki's event list (kubejs.com/wiki/events, read 2026-11-03). `yes` means ModJS has the
event and it either passed an in-game check or is the same bridge as one that did; `compiled` means the bridge builds
and registers but nobody has triggered it in a running game; `no` means not implemented.

How things were checked: server-side data (recipes, tags, loot, worldgen files and registry) and the event bridges listed in
the self test ran in headless game-test servers across **17 builds** (Forge, NeoForge and Fabric for 26.4, 26.3, 26.2, 26.1.2,
and 1.21.1; Forge and Fabric for 1.20.1, where the Forge jar also loads on NeoForge 1.20.1). Real-client tours cover gameplay
events, networking, scripted screens, generated assets, run-time dimensions and recipe viewer adapters.

See [PORTING.md](PORTING.md) for what a new Minecraft version or loader has to provide.

## Script folders

| KubeJS | ModJS |
|---|---|
| `startup_scripts`, `server_scripts`, `client_scripts` | yes (`modjs/` in the game folder) |
| `assets`, `data` (resource and data pack folders) | yes, copied into the generated packs |
| `config`, `exported` | yes (`config/` via `Config`, `exported/` via `/modjs export` and `/modjs dump recipes`) |
| `tests`, `library` (ModJS additions) | yes (`tests/` via `/modjs test`, `library/` via `/modjs library` with 25 bundled packs) |

## Events

| Group | Event | Status |
|---|---|---|
| StartupEvents | registry | yes (item, block, creative_tab) |
| | init, postInit | compiled |
| | modifyCreativeTab (add only) | compiled |
| ServerEvents | recipes, tags, generateData, highPriorityData | yes |
| | blockLootTables, entityLootTables, chestLootTables, genericLootTables | yes (ModJS names; KubeJS names may differ) |
| | commandRegistry, loaded, unloaded, tick | yes |
| | afterRecipes | compiled |
| | command | compiled |
| | basicCommand | compiled |
| | compostableRecipes | yes (checked) |
| | recipeTypeRegistry | yes, as `StartupEvents.registry('recipe_type', ...)` with data-driven serializers and native JEI/REI/EMI/BEI categories |
| | specialRecipeSerializers | no |
| ClientEvents | lang, highPriorityAssets, tick | yes; generated assets and client callbacks checked |
| | loggedIn, loggedOut | yes; client login and clean logout |
| | splashes, titleScreen (ModJS only) | seen on nine builds; Forge 1.21.1 development first-menu limitation remains in PORTING.md |
| | init, leftDebugInfo, rightDebugInfo | init checked on all ten clients; F3 frames retained in docs/frames, with NeoForge 26.x debug-entry adaptation |
| | hud, keyBindings, keyBindingPressed (ModJS only) | yes; native HUD and rebindable Minecraft key mappings checked on all ten builds, client evidence in docs/testing/2026.11.30.md |
| | painterUpdated, paintScreen | no (use `ClientEvents.screens` for your own screens) |
| | screens (ModJS only): scripted screens with buttons, text and text boxes; `Client.openScreen` | yes; real-client frames on all ten builds |
| BlockEvents | broken, placed, rightClicked, leftClicked | yes (broken checked in game test) |
| | farmlandTrampled | compiled |
| | modification | yes (hardness, resistance, light, friction, speed, jump, tool requirement; checked) |
| | detectorChanged, detectorPowered, detectorUnpowered | no |
| ItemEvents | rightClicked, entityInteracted, crafted, smelted, foodEaten, dropped, pickedUp | crafted checked; others compiled |
| | tooltip (KubeJS: modifyTooltips) | yes; real item tooltip construction in client tours |
| | modification (max stack size, max damage, rarity) | yes, checked on both versions |
| | firstLeftClicked, firstRightClicked, canPickUp | compiled |
| | armorTierRegistry, toolTierRegistry (as `StartupEvents.registry` `armor_material` and `tool_tier`) | yes (checked) |
| | dynamicTooltips | yes; filtered diamond tooltip checked in client tours |
| | modelProperties | no |
| EntityEvents | hurt | yes (checked) |
| | death, spawned | compiled |
| | checkSpawn | compiled on both versions |
| LevelEvents | tick, loaded, unloaded, beforeExplosion, afterExplosion | compiled |
| PlayerEvents | chat, loggedIn | yes (checked) |
| | loggedOut, respawned, tick, advancement, inventoryOpened, inventoryClosed | compiled |
| | chestOpened, chestClosed | compiled |
| | decorateChat, inventoryChanged | yes (checked in the self test) |
| Commands (ModJS only) | `commandRegistry` add, remove, edit, alias, rename (usage strings with typed arguments) | checked in the self test on all six builds |
| Scoreboard global (ModJS only) | objectives, scores, display slots, teams | checked in the self test on all six builds |
| Toasts (ModJS only) | `Client.hideToasts`, `ClientEvents.toast`, `Client.showToast`, `Client.disableTutorial`, `Client.skipExperimentalWarning` | toasts and the warning checked in a client on every build; the tutorial option compiled only |
| World types (ModJS only) | `StartupEvents.worldTypes` add, edit, duplicate, hide, rename, drop | JSON parsed by the game's world preset codec in the self test on all six builds; the button not seen on a client |
| Dimensions global (ModJS only) | create, exists, list, teleport, delete at run time; saved per world | created, loaded as real levels, edited and deleted in the headless self test; a real client entered a run-time dimension on all ten builds (frames `docs/frames/dim-<build>.png`); restart restoration and saved block verified across two clean launches on all ten builds |
| DimensionEvents (ModJS only) | add, edit, duplicate, drop; dimension types | JSON checked against the game's codec; not seen in a real world |
| NetworkEvents | dataReceived | yes; client/server ping and reply checked in the existing all-ten-build tours |
| RecipeViewerEvents | hideItems, hideRecipes, addInformation, hideCategories | native JEI (13 builds), REI (10 builds) and EMI (4 builds) adapters |
| | groupItems (for viewers with grouping, such as Barely Enough Items) | event defined and unit tested; read by BEI, ignored by JEI/REI/EMI |
| | custom machine recipe categories | yes; script-registered `recipe_type` recipes render as native graphical categories with real input/output slots in JEI, REI, EMI and BEI (`MachineRecipeViewer.byType()`) |
| | Barely Enough Items (all builds) | reads `hideItems`, `hideRecipes`, `addInformation`, `hideCategories`, `groupItems` and custom machine categories by reflection (`ModJsCompat`) |

## Registry builders

| Type | Status |
|---|---|
| Item (name, stack size, food, rarity, tooltip, texture, creative tab) | yes |
| Tools (pickaxe, axe, shovel, hoe, sword with a vanilla tier) | yes (registered; models unchecked on a client) |
| Armor (vanilla material) | yes (registered; worn look unchecked on a client) |
| Custom tool tiers and armor materials | yes (checked) |
| Block (hardness, resistance, light, requires tool, texture, loot drop) | yes |
| Block shapes: slab, stairs, wall, fence | yes (registered; models unchecked on a client) |
| Block entities, other shapes | no |
| Creative tab | yes |
| Fluid (source, flowing, block, bucket, tint) | yes (registered; look and behavior unchecked on a client) |
| Container block entity (`block.container(rows)`) | yes (checked on both versions) |
| Entity type (`StartupEvents.registry('entity_type')`: AI presets and goals, attributes, spawn egg, game or Bedrock models with animations, flying and swimming, natural spawning) | yes (headless self test on six builds; the renderers were never run in a client) |
| Other block entities, sound, enchantment, and the rest | no |

## Recipes

shaped, shapeless, smelting, blasting, smoking, campfireCooking, stonecutting, smithing, custom JSON, remove,
replaceInput, replaceOutput: yes. Filters support `id`, `mod`, `type`, `group`, `output`, `input`, `not`, `or` (including array values).
Unmatched `remove`, `replaceInput` and `replaceOutput` filters log warnings with close-match suggestions.
Lightweight dependency-free `event.modded(modId)` helpers are included for `create` (`crushing`, `milling`, `pressing`, `mixing`, `cutting`), `mekanism` (`crushing`, `enriching`), `thermal` (`pulverizer`, `smelter`), and `farmersdelight` (`cutting`).

## Global scope

| Name | Status |
|---|---|
| `console`, `global`, `Java`, `Item`, `Ingredient`, `Fluid`, `Color`, `BlockStatePredicate`, `Text`, `JsonIO`, `Utils`, `Platform`, `SECOND`, `MINUTE`, `HOUR` | yes |
| `Persistent` (ModJS only), `Network`, `GameRule` (ModJS only), `Scoreboard` (ModJS only), `Dimensions` (ModJS only), `Unify` (ModJS only), `Client`, `Config`, `Villagers`, `Keys`, `Overlay` | yes |
| `UUID`, `ResourceLocation`, `Direction`, `Facing`, `AABB`, `BlockPos`, `Vec3`, `JavaMath`, `Blocks`, `Items`, `Fluids`, `EntityType`, `MobEffects`, `Mth` and a few more | yes, as Java classes (checked: `Vec3`, `BlockPos`, `UUID`, `Direction`) |
| `Block`, `NBT`, `NBTIO`, `Stats`, `DamageSource`, `string#namespace` | no |

## Known behavior differences

- Tag removal and loot-table editing read the original files from the game and mod jars, not from world data packs.
- Gameplay events pass real Minecraft objects (`player`, `level`, `item`) instead of KubeJS wrapper classes.
- Recipe, tag, loot and worldgen changes are written as a generated data pack, so they work with any other data pack.
- On 26.1.2 a script cannot hold a raw Minecraft `Block` or block state (the engine would inspect client-only classes and crash a dedicated server), so those are swapped for stand-ins with `id`, `defaultState`, `blockId` and `properties`. Fixed and checked in the self test.
- `Unify` (ModJS only, an Ore Dictionary replacement): recipe, loot and inventory unification and generated materials were checked in the headless self test on both versions with a fake second mod (vanilla iron ingots as tin). Not checked with real mods that use custom recipe types.

## Left unbuilt on purpose

- **Entity types:** supported through one generic scripted mob (see `docs/REFERENCE.md`, Entities): a preset or scripted AI, attributes, a game model or a Blockbench (Bedrock) model with animations, flying and swimming movement, and natural spawning. Custom entity classes written in Java are not part of it.
- **Block detectors** (`detectorChanged`, `detectorPowered`, `detectorUnpowered`): they belong to a KubeJS-only detector block. Use a normal block with `BlockEvents` or a container block.
- **`specialRecipeSerializers`:** bespoke Java recipe serializers remain outside scripts; use `StartupEvents.registry('recipe_type', ...)` for data-driven custom machine recipe types (with native JEI/REI/EMI/BEI categories).
- **Other mod recipe schemas:** `event.modded(...)` provides dependency-free JSON helpers for `create`, `mekanism`, `thermal`, and `farmersdelight`. For any other mod's recipe type, use `event.custom({...})` with that mod's own JSON.
- **Bucket unification, custom-code ores, custom-code structures:** see the unification section of the reference.
