# InGame Info Example

A ModJS client script that mimics the **InGame Info XML** mod with a customizable HUD overlay and an in-game settings screen.

## Installation

Copy `client_scripts/ingame_info.js` into your game folder's `modjs/client_scripts/` directory, then restart the client (required once for new keybindings).

## Keybindings

Configurable under **Options -> Controls -> Key Binds -> Miscellaneous**:

- **`O`** (`ingame_info:settings`) — Open the InGame Info Settings screen
- **`F8`** (`ingame_info:toggle`) — Toggle the HUD overlay on/off

## Features

- **HUD Modules** (each toggleable on the settings page):
  - **Coordinates**: `XYZ` and 8-way compass facing + yaw angle
  - **World & Time**: Biome, Sky/Block light level, Day & 12h/24h clock, Weather (`Clear`, `Rain`, `Thunder`)
  - **FPS & Dimension**: Live FPS and current dimension
  - **Gear & Stats**: Health, Hunger, Armor, and held item count or remaining durability
  - **Target Block**: Block currently under the crosshair (`Client.lookingAt()`)
- **Layout & Formatting**:
  - Cycle screen corner (`topleft`, `topright`, `bottomright`, `bottomleft`)
  - Cycle text scale (`0.75x`, `1.0x`, `1.25x`, `1.5x`)
  - Toggle translucent panel background, text drop shadow, and 12h/24h clock
- **Persistent Config**:
  - Saved automatically to `modjs/config/ingame_info-client.toml` via `Config.register(..., { side: 'client' })`, with live `onChange` updates if edited by hand.
