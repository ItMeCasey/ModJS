# Changelog

## 2026.12.25

- Expanded Marketplace README with a step-by-step Quick Start guide for setting up a ModJS script project.

## 2026.12.24

- Added `generated_ids.d.ts` (`/modjs types`) and `tests/**/*.js` (`/modjs test`) to the default `jsconfig.json` include list.
- Added `"fabric"` to extension keywords.
- Added snippets for `recipe_type`, `event.custom`, `RecipeViewerEvents.hideRecipes`, `Fluid.of`, `Color.of`, `BlockStatePredicate.of`, and pack `test()`.

## 2026.11.37

- Completion inside string literals for item, block, fluid, entity, effect, sound, particle and enchantment ids, tag ids, recipe ids, mod ids, game rule names and language keys.
- Hover and go to definition for ids, tags, recipe ids and language keys.
- Warnings for ids that are not in the dump and for unknown event names.
- Snippets with the prefix `modjs-`.
- Status bar item with the dump's Minecraft version, loader and mod count.
- Commands `ModJS: Refresh dump` and `ModJS: Set up project`.
