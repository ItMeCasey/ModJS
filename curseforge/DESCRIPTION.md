![ModJS](https://raw.githubusercontent.com/ItMeCasey/ModJS/main/branding/banners/banner.png)

[![Discord](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white)](https://discord.gg/zHU4EbpvNU) [![Wiki](https://img.shields.io/badge/Wiki-Read-2ea44f)](https://itmecasey.com/wiki/modjs/) [![GitHub](https://img.shields.io/badge/GitHub-Source-181717?logo=github&logoColor=white)](https://github.com/ItMeCasey/ModJS)

**Script Minecraft in JavaScript: items, blocks, recipes, dimensions, HUDs and menus from plain text files.**

Drop `.js` files in a `modjs/` folder and the game runs them. No Java, no build step. If you know KubeJS, you already know the layout.

```js
StartupEvents.registry('item', event => event.create('ruby').displayName('Ruby'));
ServerEvents.recipes(event => event.shaped('modjs:ruby', ['DD', 'DD'], { D: 'minecraft:diamond' }));
```

![Features](https://raw.githubusercontent.com/ItMeCasey/ModJS/main/branding/banners/h_features.png)

- **Content:** items, fluids and blocks with real inventories and screens.
- **Recipes, tags, loot and world generation.**
- **Gameplay events** you can react to, cancel or rewrite.
- **Dimensions,** including ones created while the server runs.
- **HUDs, world overlays and custom menus,** up to the title screen.
- **Script Library:** turn ready-made features on and off in game, such as a vein miner or waypoints.
- **Unify:** one tin ingot instead of three.

![Compatibility](https://raw.githubusercontent.com/ItMeCasey/ModJS/main/branding/banners/h_compat.png)

- Show Me What This Is and Jade
- JEI, EMI, REI and BEI

![FAQ](https://raw.githubusercontent.com/ItMeCasey/ModJS/main/branding/banners/h_faq.png)

**Is it KubeJS?** No. It shares KubeJS's structure, so scripts translate with few changes, but it is its own mod.

**Can I add a new mob?** Not yet.

**Can I use it in my modpack?** Yes.

![More ItMeCasey mods](https://raw.githubusercontent.com/ItMeCasey/ModJS/main/branding/banners/h_more.png)

<a href="https://www.curseforge.com/minecraft/mc-mods/bei"><img src="https://raw.githubusercontent.com/ItMeCasey/BEI/main/branding/thumbnail/thumbnail.png" alt="Barely Enough Items (BEI)" width="230"></a>&nbsp;&nbsp;&nbsp;<a href="https://www.curseforge.com/minecraft/mc-mods/smwti"><img src="https://raw.githubusercontent.com/ItMeCasey/SMWTI/main/branding/thumbnail/thumbnail.png" alt="Show Me What This Is (SMWTI)" width="230"></a>&nbsp;&nbsp;&nbsp;<a href="https://www.curseforge.com/minecraft/mc-mods/void-factory-idle"><img src="https://raw.githubusercontent.com/ItMeCasey/VoidFactoryIdle/main/branding/thumbnail/thumbnail.png" alt="Void Factory: Idle" width="230"></a>
