![ModJS](https://raw.githubusercontent.com/ItMeCasey/ModJS/main/branding/banners/banner.png)

[![Discord](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white)](https://discord.gg/zHU4EbpvNU) [![Wiki](https://img.shields.io/badge/Wiki-Read-2ea44f)](https://itmecasey.com/wiki/modjs/) [![GitHub](https://img.shields.io/badge/GitHub-Source-181717?logo=github&logoColor=white)](https://github.com/ItMeCasey/ModJS)

**Script Minecraft in JavaScript: items, blocks, entities, recipes, custom machine pages, dimensions, HUDs and menus from plain text files.**

Drop `.js` files in a `modjs/` folder and the game runs them. No Java, no build step. If you know KubeJS, you already know the layout.

```js
StartupEvents.registry('item', event => event.create('ruby').displayName('Ruby'));
ServerEvents.recipes(event => event.shaped('modjs:ruby', ['DD', 'DD'], { D: 'minecraft:diamond' }));
```

![Features](https://raw.githubusercontent.com/ItMeCasey/ModJS/main/branding/banners/h_features.png)

- **Custom content:** items, fluids, tools, armor, creative tabs, mob effects, enchantments, entities and blocks with real inventories, tick handlers and screens.
- **Recipes, tags, loot & world generation:** add, remove and rewrite recipes, use built-in `event.modded(...)` helpers for Create, Mekanism, Thermal and Farmer's Delight, define custom machine recipe types, or add in-world crafting (item-on-block, water, anvil, lightning, random tick and block break). Unmatched removals and replacements warn you automatically.
- **Custom recipe viewer pages:** script-registered machine recipes render as full graphical categories with real input/output slots inside JEI, REI, EMI and BEI.
- **Gameplay events:** react to, cancel or rewrite block, item, player, entity, chat and server events.
- **Dimensions:** define dimensions in scripts or create and remove them while the server runs.
- **HUDs, world overlays & custom menus:** draw progress bars, text, item icons and textures in-world or on screen, and customize the title and pause screens.
- **Script Library:** browse, enable, update and configure 25 bundled versioned packs in game—including *InGame Info HUD*, *Vein Miner*, *Light Level Overlay*, *Personal Waypoints* and *Right-Click Harvest*—or drop in your own `.zip` packs.
- **Unify:** pick one canonical ingot, ore, dust or fluid across mods automatically.
- **Built-in dev tools & editor support:** powered by Rhino 1.9.3, with an in-game Script Inspector UI, event profiler, pack test runner, recipe removal snippet dumper, pack exporter, live client script reload, generated TypeScript typings (`modjs.d.ts` and `generated_ids.d.ts`), and a VS Code extension.

![Compatibility](https://raw.githubusercontent.com/ItMeCasey/ModJS/main/branding/banners/h_compat.png)

- Show Me What This Is and Jade (`InfoEvents`)
- JEI, REI, EMI and BEI (`RecipeViewerEvents`: hide items, hide recipes, hide categories, add information, group items, and custom machine recipe pages)

![FAQ](https://raw.githubusercontent.com/ItMeCasey/ModJS/main/branding/banners/h_faq.png)

**Is it KubeJS?** No. It shares KubeJS's folder layout and style so scripts translate with few changes, but it is its own mod with its own engine.

**Can I add a new mob?** Yes. Register custom entities with models, animations, AI goals and spawning rules in startup scripts.

**How do I edit scripts with autocomplete?** ModJS writes TypeScript definitions to `modjs/probe/` and bundles a VS Code extension in `modjs/vscode/` automatically on launch.

**Can I use it in my modpack?** Yes.

![More ItMeCasey mods](https://raw.githubusercontent.com/ItMeCasey/ModJS/main/branding/banners/h_more.png)

<a href="https://www.curseforge.com/minecraft/mc-mods/bei"><img src="https://raw.githubusercontent.com/ItMeCasey/BEI/main/branding/thumbnail/thumbnail.png" alt="Barely Enough Items (BEI)" width="230"></a>&nbsp;&nbsp;&nbsp;<a href="https://www.curseforge.com/minecraft/mc-mods/smwti"><img src="https://raw.githubusercontent.com/ItMeCasey/SMWTI/main/branding/thumbnail/thumbnail.png" alt="Show Me What This Is (SMWTI)" width="230"></a>&nbsp;&nbsp;&nbsp;<a href="https://www.curseforge.com/minecraft/mc-mods/void-factory-idle"><img src="https://raw.githubusercontent.com/ItMeCasey/VoidFactoryIdle/main/branding/thumbnail/thumbnail.png" alt="Void Factory: Idle" width="230"></a>
