# ModJS

Editor support for [ModJS](https://itmecasey.com/wiki/modjs/) Minecraft scripts. It reads the files that `/modjs dump` writes to `modjs/probe/` and provides typings, autocomplete, hover docs, go to definition, diagnostics, and snippets.

## Quick Start: Setting up your project

1. **Install ModJS and launch Minecraft once.**
   Put the ModJS jar in your game or server's `mods/` folder and start the game. On first launch, ModJS creates a `modjs/` folder with `startup_scripts/`, `server_scripts/`, `client_scripts/`, `probe/modjs.d.ts`, and `jsconfig.json`.
2. **Generate a dump from the running game.**
   Load into a world (singleplayer with cheats, or as an operator on a server) and run:
   ```text
   /modjs dump
   /modjs types
   ```
   - `/modjs dump` writes registries, tags, block states, recipes, game rules, and language keys to `modjs/probe/`.
   - `/modjs types` writes `modjs/generated_ids.d.ts` with union types (`KnownItemId`, `KnownBlockId`, `KnownFluidId`, `KnownEntityId`, `KnownRecipeId`) so typos are flagged before you reload.
   *(Run both again whenever you add or remove mods.)*
3. **Open your `modjs/` folder in VS Code (or your game folder).**
   The extension activates automatically whenever a workspace contains `modjs/jsconfig.json` or `modjs/probe/`.
4. **Verify or create `jsconfig.json`.**
   Open the Command Palette (`Ctrl+Shift+P` / `Cmd+Shift+P`) and run **`ModJS: Set up project`**. This creates or updates `modjs/jsconfig.json` so `probe/**/*.d.ts`, `generated_ids.d.ts`, your script folders, and `tests/**/*.js` are included.
5. **Write your first script and reload in game.**
   Create `modjs/server_scripts/hello.js` (try typing `modjs-recipes` or `modjs-shaped` for a snippet):
   ```js
   ServerEvents.recipes(event => {
     event.shaped('minecraft:diamond', ['CCC', 'CCC', 'CCC'], { C: 'minecraft:coal_block' });
   });
   ```
   Save the file, then run `/modjs reload` in game (or `/modjs reload client` for `client_scripts/`). Check `/modjs errors` if anything looks wrong, or open `/modjs ui` for the Script Inspector.
6. **Refresh after changing mods.**
   After running `/modjs dump` again, run **`ModJS: Refresh dump`** from the Command Palette so completion and diagnostics pick up the new data.

## Features

- **Typings.** Declaration files in `modjs/probe/` (`ids.d.ts`, `tags.d.ts`, `states.d.ts`, `recipes.d.ts`, `overloads.d.ts`, `api.d.ts`), ModJS's `modjs.d.ts`, and `modjs/generated_ids.d.ts` (from `/modjs types`) are picked up through `jsconfig.json`.
- **Completion in strings.** Item, block, fluid, entity, effect, sound, particle, and enchantment ids, tag ids (with `#` in ingredients), recipe ids, mod ids, game rule names, and language keys. Entries show their English name and owning mod.
- **Hover & go to definition.** Inspect ids, tags, block state properties, recipes, and language keys, and jump straight to their dump entry.
- **Diagnostics.** Warns on unknown ids and unknown event names (toggle with `modjs.diagnostics.enabled`).
- **Snippets.** Prefix `modjs-` for recipes, custom `recipe_type`, `event.custom`, `hideRecipes`, tags, registry items/blocks, `Fluid.of`, `Color.of`, `BlockStatePredicate.of`, gameplay events, lang, commands, and pack `test()`.
- **Status bar.** Shows the Minecraft version, loader, and mod count of the loaded dump.

## Commands

| Command | Action |
|---|---|
| `ModJS: Refresh dump` | Reloads the files in `modjs/probe/` |
| `ModJS: Set up project` | Creates or fixes `jsconfig.json` |

## Settings

| Setting | Default | Meaning |
|---|---|---|
| `modjs.diagnostics.enabled` | `true` | Report unknown ids and event names |
| `modjs.completion.limit` | `4000` | Most ids in one completion list |

## Links

- [Wiki & Documentation](https://itmecasey.com/wiki/modjs/)
- [Inspector & Dev Tools](https://itmecasey.com/wiki/modjs/dev-tools/)
- [CurseForge](https://www.curseforge.com/minecraft/mc-mods/modjs)
- [Source & Issues](https://github.com/ItMeCasey/ModJS)
