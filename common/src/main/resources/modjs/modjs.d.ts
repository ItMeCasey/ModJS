// ModJS type declarations. This file is regenerated on every launch; do not edit it.
// Add a jsconfig.json next to your scripts (ModJS creates one) and your editor will offer completions.

type Ingredient = string | string[] | ItemRef | { item: string } | { tag: string };
type ItemLike = string | ItemRef | { item?: string; id?: string; count?: number };
type Handler<E> = (event: E) => void;

interface ItemRef {
  id(): string;
  count(): number;
}

interface EventBase {
  cancel(): void;
  isCancelled(): boolean;
}

interface RecipeBuilder {
  id(id: string): RecipeBuilder;
  group(group: string): RecipeBuilder;
  category(category: string): RecipeBuilder;
  xp(experience: number): RecipeBuilder;
  cookingTime(ticks: number): RecipeBuilder;
}

interface RecipeFilter {
  id?: string;
  mod?: string;
  type?: string;
  group?: string;
  output?: ItemLike;
  input?: Ingredient;
  not?: RecipeFilter | string;
  or?: RecipeFilter | RecipeFilter[] | string;
}

interface RecipesEvent extends EventBase {
  shaped(result: ItemLike, pattern: string[], key: Record<string, Ingredient>): RecipeBuilder;
  shapeless(result: ItemLike, ingredients: Ingredient[]): RecipeBuilder;
  smelting(result: ItemLike, ingredient: Ingredient): RecipeBuilder;
  blasting(result: ItemLike, ingredient: Ingredient): RecipeBuilder;
  smoking(result: ItemLike, ingredient: Ingredient): RecipeBuilder;
  campfireCooking(result: ItemLike, ingredient: Ingredient): RecipeBuilder;
  stonecutting(result: ItemLike, ingredient: Ingredient): RecipeBuilder;
  smithing(result: ItemLike, template: Ingredient, base: Ingredient, addition: Ingredient): RecipeBuilder;
  custom(json: object): RecipeBuilder;
  remove(filter: RecipeFilter | RecipeFilter[] | string): void;
  replaceInput(filter: RecipeFilter | RecipeFilter[] | string, from: string, to: string): void;
  replaceOutput(filter: RecipeFilter | RecipeFilter[] | string, from: ItemLike, to: ItemLike): void;
}

interface TagsEvent extends EventBase {
  registry: string;
  add(tag: string, entries: string | string[]): TagsEvent;
  remove(tag: string, entries: string | string[]): TagsEvent;
  removeAll(tag: string): TagsEvent;
}

interface DataEvent extends EventBase {
  addJson(id: string, json: object): void;
  addText(id: string, text: string): void;
  exists(id: string): boolean;
}

interface LangEvent extends EventBase {
  language: string;
  add(key: string, value: string): void;
  renameItem(itemId: string, newName: string): void;
  renameBlock(blockId: string, newName: string): void;
  renameEntity(entityId: string, newName: string): void;
}

interface LootPool {
  rolls(value: number | [number, number]): LootPool;
  addItem(item: ItemLike, count?: number | [number, number], weight?: number): LootPool;
  addEntry(json: object): LootPool;
  addCondition(json: object): LootPool;
  survivesExplosion(): LootPool;
  killedByPlayer(): LootPool;
  randomChance(chance: number): LootPool;
}

interface LootTable {
  addPool(configure: (pool: LootPool) => void): LootTable;
  addFunction(json: object): LootTable;
}

interface LootEvent extends EventBase {
  add(id: string, configure: (table: LootTable) => void): void;
  addSimple(id: string, drop: ItemLike): void;
  addSimpleBlock(block: string, drop: ItemLike): void;
  clear(id: string): void;
  addJson(id: string, json: object): void;
}

interface OreOptions {
  id: string;
  block: string;
  size?: number;
  count?: number;
  minY?: number;
  maxY?: number;
  replaces?: string;
  biomes?: string | string[];
  step?: string;
}

interface WorldgenEvent extends EventBase {
  addOre(options: OreOptions): void;
  addFeature(options: { id: string; features: string | string[]; biomes?: string | string[]; step?: string }): void;
  removeFeature(options: { id: string; features: string | string[]; biomes?: string | string[] }): void;
  addSpawn(options: { id: string; entity: string; weight?: number; minCount?: number; maxCount?: number; biomes?: string | string[] }): void;
  removeSpawn(options: { id: string; entities: string | string[]; biomes?: string | string[] }): void;
}

interface ItemBuilder {
  displayName(name: string): ItemBuilder;
  maxStackSize(size: number): ItemBuilder;
  unstackable(): ItemBuilder;
  texture(texture: string): ItemBuilder;
  parentModel(model: string): ItemBuilder;
  tab(tab: string): ItemBuilder;
  rarity(rarity: 'common' | 'uncommon' | 'rare' | 'epic'): ItemBuilder;
  glow(glow: boolean): ItemBuilder;
  food(nutrition: number, saturation: number): ItemBuilder;
  alwaysEdible(): ItemBuilder;
  tooltip(line: string): ItemBuilder;
}

interface BlockBuilder {
  displayName(name: string): BlockBuilder;
  hardness(hardness: number): BlockBuilder;
  resistance(resistance: number): BlockBuilder;
  lightLevel(level: number): BlockBuilder;
  requiresTool(requiresTool: boolean): BlockBuilder;
  texture(texture: string): BlockBuilder;
  tab(tab: string): BlockBuilder;
  noItem(): BlockBuilder;
  dropsNothing(): BlockBuilder;
  /** A texture per face; the most specific key wins (north over side over all). front is north, end is top and bottom. */
  textures(faces: { all?: string; top?: string; bottom?: string; side?: string; north?: string; south?: string; east?: string; west?: string; front?: string; end?: string }): BlockBuilder;
  /** cube_all, cube, cube_column, cube_bottom_top, orientable (turns to face the player), or a model id such as 'mymod:block/thing'. */
  model(model: string): BlockBuilder;
  /** A block entity with slots (a count, or positions from the top left of the screen), a stack limit and named synced numbers. */
  inventory(options: { slots: number | { x: number; y: number }[]; stackLimit?: number; values?: string[] }): BlockBuilder;
  /** A block entity with a data map and no slots. */
  entity(): BlockBuilder;
  /** Runs on the server every interval ticks (default 1). */
  onTick(interval: number, handler: (be: ScriptBlockEntity) => void): BlockBuilder;
  onTick(handler: (be: ScriptBlockEntity) => void): BlockBuilder;
  /** Runs on the server when a screen button with an id is pressed. */
  onButton(handler: (id: string, be: ScriptBlockEntity, player: MinecraftObject) => void): BlockBuilder;
  /** Describes the screen: text, bar, button (with an id), background, size. Positions count from the panel's top left. */
  screen(define: (screen: BlockScreen) => void): BlockBuilder;
}

/** The block entity a handler of a scripted block receives. */
interface ScriptBlockEntity {
  readonly x: number;
  readonly y: number;
  readonly z: number;
  readonly blockId: string;
  readonly size: number;
  readonly clientSide: boolean;
  getItemId(slot: number): string;
  getCount(slot: number): number;
  setItem(slot: number, itemId: string, count: number): void;
  clearSlot(slot: number): void;
  /** Takes up to amount from a slot and returns how many were taken. */
  shrink(slot: number, amount: number): number;
  /** Puts items into the first slots that take them and returns how many did not fit. */
  insert(itemId: string, count: number): number;
  getData(key: string): number | string | boolean | null;
  setData(key: string, value: number | string | boolean | null): void;
  getValue(name: string): number;
  setValue(name: string, value: number): void;
  markChanged(): void;
  sync(): void;
}

interface BlockScreen {
  size(width: number, height: number): void;
  background(colorOrTexture: number | string): void;
  text(text: string, options?: { x?: number; y?: number; color?: number; left?: boolean }): void;
  bar(options: { value: string | number; max?: string | number; x: number; y: number; width?: number; height?: number; color?: number; background?: number }): void;
  button(label: string, options: { id?: string; x?: number; y?: number; width?: number; height?: number }): void;
}

/** One element of a world overlay: text, item, bar or texture. Sizes are in blocks. */
interface WorldOverlayElement {
  [option: string]: any;
  animate(properties: Record<string, number>, milliseconds: number, easing?: string): WorldOverlayElement;
  fadeIn(milliseconds: number): WorldOverlayElement;
  fadeOut(milliseconds: number): WorldOverlayElement;
  pulse(periodMs: number, minAlpha?: number, maxAlpha?: number): WorldOverlayElement;
}

interface WorldOverlayCommon {
  x?: number;
  y?: number;
  z?: number;
  /** billboard (default), up, down, north, south, east or west. */
  face?: string;
  scale?: number;
  distance?: number;
  layer?: number;
  alpha?: number;
  visible?: boolean;
}

/** A list of block positions: {x, y, z} objects (what findBlocks and connected return) or [x, y, z] arrays. */
type BlockPositions = Array<BlockPosition | [number, number, number]>;

/** Options of Overlay.outline. */
interface BlockOutlineOptions {
  /** Border color, '#ffd27a' or 0xAARRGGBB; an alpha of 0 draws no border. Default white. */
  color?: number | string;
  /** Optional fill for the faces of every block, with alpha ('#ffd27a33'); none by default. */
  fill?: number | string;
  /** true: one merged outline around the group; false (default): every block on its own. */
  connected?: boolean;
  /** Border width in pixels (26.x builds). */
  width?: number;
  /** Draw over blocks in front (1.20.1 and 1.21.1 builds). */
  throughWalls?: boolean;
  alpha?: number;
  visible?: boolean;
}

/** A set of outlined blocks made by Overlay.outline. */
interface BlockOutline {
  readonly id: string;
  /** Edge color, '#ffd24a' or 0xAARRGGBB. An alpha of 0 draws no edges. */
  color: number | string;
  /** Edge width in pixels (26.x builds; older builds use the standard line width). */
  width: number;
  /** Draw over blocks in front (1.20.1 and 1.21.1 builds; the 26.x builds draw with depth). */
  throughWalls: boolean;
  /** true: one merged outline around the whole group (only the outer edges, none between touching blocks); false (default): every block on its own. */
  connected: boolean;
  /** Tint for the faces of every block, or null for none. */
  fill: number | string | null;
  visible: boolean;
  alpha: number;
  /** Number of outlined blocks. */
  readonly count: number;
  setPositions(positions: BlockPositions): void;
  add(positions: BlockPositions): void;
  clear(): void;
  remove(): void;
}

/** The overlay of one block position. */
interface WorldOverlayAt {
  readonly x: number;
  readonly y: number;
  readonly z: number;
  readonly size: number;
  /** The synced data of the scripted block here. */
  readonly data: Record<string, any>;
  text(id: string, options?: WorldOverlayCommon & { text?: string; color?: number | string; shadow?: boolean; background?: number | string }): WorldOverlayElement;
  item(id: string, options?: WorldOverlayCommon & { item?: string }): WorldOverlayElement;
  bar(id: string, options?: WorldOverlayCommon & { value?: number; max?: number; width?: number; height?: number; color?: number | string; backgroundColor?: number | string }): WorldOverlayElement;
  texture(id: string, options?: WorldOverlayCommon & { texture?: string; width?: number; height?: number; color?: number | string }): WorldOverlayElement;
  get(id: string): WorldOverlayElement | null;
  has(id: string): boolean;
  remove(id: string): void;
  clear(): void;
}

declare const Overlay: {
  /** The overlay of a block position. */
  at(x: number, y: number, z: number): WorldOverlayAt;
  at(pos: { x: number; y: number; z: number }): WorldOverlayAt;
  /** The synced data of the scripted block at a position. */
  data(x: number, y: number, z: number): Record<string, any>;
  /** Runs when a block of this id comes near and again when its synced data changes; at is cleared before each run. */
  forBlock(blockId: string, template: (at: WorldOverlayAt, data: Record<string, any>, pos: { x: number; y: number; z: number }) => void): void;
  /**
   * Outlines (and optionally tints) whole blocks, any block in the world, up to 4096 per set. Calling it again with the same id replaces the blocks.
   * Forge 26.x draws only while the crosshair is on a block (Forge has no level-wide render event there); every other build draws always.
   */
  outline(id: string, positions: BlockPositions, options?: BlockOutlineOptions): BlockOutline;
  /** Without an id the set gets one of its own (its id field), which remove() and removeOutline accept. */
  outline(positions: BlockPositions, options?: BlockOutlineOptions): BlockOutline;
  getOutline(id: string): BlockOutline | null;
  removeOutline(id: string): boolean;
  /** Limits for world overlays. */
  world: { maxDistance: number; maxElements: number; readonly positions: number };
  /** The screen overlay (bar, text, rect, image, item, get, has, remove, clear). */
  [screenOverlay: string]: any;
};

interface RegistryEvent<B> extends EventBase {
  /** 'ruby' registers modjs:ruby; 'mypack:ruby' registers mypack:ruby (lowercase letters, digits, _ . - in the namespace; not 'minecraft'). */
  create(id: string): B;
  /** Plain ids in this handler go to this namespace from now on. */
  namespace(namespace: string): RegistryEvent<B>;
}

/** An in-world recipe from ServerEvents.worldRecipes; the methods chain. Blocks and items are ids, '#tags', and blocks may carry state values: 'minecraft:cauldron[level=3]'. */
interface WorldRecipe {
  id(id: string): WorldRecipe;
  /** true: the player must sneak; false: must not. */
  sneaking(sneaking: boolean): WorldRecipe;
  /** Which hand holds the item for a click: main (default), off or any. */
  hand(hand: 'main' | 'off' | 'any'): WorldRecipe;
  /** How many of the held item (or the dropped items) are used up; 0 keeps them. */
  consume(count: number): WorldRecipe;
  /** Wears the held tool down. */
  damage(amount: number): WorldRecipe;
  /** Chance 0 to 1 that the results happen; the items are used up either way. */
  chance(chance: number): WorldRecipe;
  turnInto(block: string): WorldRecipe;
  breakBlock(): WorldRecipe;
  drop(itemId: string, count?: number): WorldRecipe;
  give(itemId: string, count?: number): WorldRecipe;
  command(command: string): WorldRecipe;
  /** blockBreak: the tool the player must hold. */
  tool(matcher: string): WorldRecipe;
  /** blockBreak: only this recipe's drops. */
  replaceDrops(): WorldRecipe;
  /** lightning: dropped items needed within three blocks. */
  item(matcher: string, count?: number): WorldRecipe;
}

type WorldRecipeItem = string | { item: string; count?: number };

interface WorldRecipesEvent extends EventBase {
  itemOnBlock(block: string, item?: WorldRecipeItem): WorldRecipe;
  leftClickBlock(block: string, item?: WorldRecipeItem): WorldRecipe;
  itemsInBlock(block: string, items: WorldRecipeItem[]): WorldRecipe;
  itemsOnBlock(block: string, items: WorldRecipeItem[]): WorldRecipe;
  anvil(block: string): WorldRecipe;
  lightning(block: string): WorldRecipe;
  randomTick(block: string): WorldRecipe;
  blockBreak(block: string): WorldRecipe;
}

/** Minecraft objects are passed through as-is; see the Minecraft source for their methods. */
type MinecraftObject = any;

/** A block position, as findBlocks and connected return them. */
interface BlockPosition {
  x: number;
  y: number;
  z: number;
}

/** A block read from the world: its id, its state values as text, and where it is. */
interface BlockInfo extends BlockPosition {
  id: string;
  properties: { [name: string]: string };
}

/**
 * Read and search the blocks around a gameplay event (event.world), flood fill connected blocks, break blocks and grow plants.
 * A matcher is a block id ('minecraft:oak_log'), a tag ('#minecraft:logs') or either with state values ('minecraft:wheat[age=7]').
 */
interface LevelAccess {
  dimension: string;
  getBlock(x: number, y: number, z: number): BlockInfo | null;
  getBlockId(x: number, y: number, z: number): string | null;
  matches(x: number, y: number, z: number, matcher: string): boolean;
  isLoaded(x: number, y: number, z: number): boolean;
  findBlocks(x1: number, y1: number, z1: number, x2: number, y2: number, z2: number, matcher: string): BlockPosition[];
  findBlocksAround(x: number, y: number, z: number, radius: number, matcher: string): BlockPosition[];
  connected(x: number, y: number, z: number, matcher: string, diagonal: boolean, limit: number): BlockPosition[];
  connectedSame(x: number, y: number, z: number, diagonal: boolean, limit: number): BlockPosition[];
  destroyBlock(x: number, y: number, z: number, drop: boolean): boolean;
  setBlock(x: number, y: number, z: number, block: string): boolean;
  bonemeal(x: number, y: number, z: number): boolean;
}

/** The block under the crosshair (Client.lookingAt). */
interface LookingAt extends BlockPosition {
  id: string;
  /** The side you look at: up, down, north, south, east or west. */
  face: string;
  /** Distance from your eyes to the point you look at, in blocks. */
  distance: number;
}

interface GameEvent extends EventBase {
  /** The dimension of the event, such as 'minecraft:overworld'. */
  dimension: string;
  /** Read and search blocks around the event, break them, grow plants. Null on the client. */
  world: LevelAccess | null;
  /** Whether the event's player is crouching right now. */
  sneaking: boolean;
  /** True inside handlers for a break that a script started with breakBlock (see the fireEvents argument). */
  fromScript: boolean;
  /**
   * Breaks the block as the event's player: their tool is used (durability, enchantments, the right drops), hunger goes down, game mode and
   * protection mods can refuse. The block must be loaded, not air and within 64 blocks. BlockEvents.broken handlers do not run for it
   * unless fireEvents is true (nesting stops at 3). Returns whether it broke.
   */
  breakBlock(x: number, y: number, z: number, fireEvents?: boolean): boolean;
  /** breakBlock for a list (such as world.connected(...)), nearest the player first; stops when the tool breaks. Returns how many broke. */
  breakBlocks(positions: BlockPositions, fireEvents?: boolean): number;
  player: MinecraftObject;
  playerName: string;
  level: MinecraftObject;
  server: MinecraftObject;
  entity: MinecraftObject;
  entityId: string;
  item: MinecraftObject;
  itemId: string;
  blockState: MinecraftObject;
  blockId: string;
  pos: MinecraftObject;
  x: number;
  y: number;
  z: number;
  hand: string;
  face: string;
  damageType: string;
  message: string;
  amount: number;
  tell(text: string): void;
  runCommand(command: string): void;
}

interface TooltipEvent extends EventBase {
  item: MinecraftObject;
  itemId: string;
  add(items: string | string[], text: string | MinecraftObject | (string | MinecraftObject)[]): void;
}

interface ClientEvent extends EventBase {
  key: number;
  action: number;
}

interface CommandRegistryEvent extends EventBase {
  register(command: MinecraftObject): void;
  dispatcher: MinecraftObject;
}

interface ScheduledTask {
  cancel(): void;
  isCancelled(): boolean;
}

interface CreativeTabBuilder {
  displayName(name: string): CreativeTabBuilder;
  icon(itemId: string): CreativeTabBuilder;
}

declare const StartupEvents: {
  init(handler: Handler<EventBase>): void;
  postInit(handler: Handler<EventBase>): void;
  registry(type: 'creative_tab', handler: Handler<RegistryEvent<CreativeTabBuilder>>): void;
  registry(type: 'item', handler: Handler<RegistryEvent<ItemBuilder>>): void;
  registry(type: 'block', handler: Handler<RegistryEvent<BlockBuilder>>): void;
};

declare const ServerEvents: {
  recipes(handler: Handler<RecipesEvent>): void;
  /** In-world crafting: item on block, items in water, anvil, lightning, random tick, block break. */
  worldRecipes(handler: Handler<WorldRecipesEvent>): void;
  tags(registry: string, handler: Handler<TagsEvent>): void;
  highPriorityData(handler: Handler<DataEvent>): void;
  generateData(handler: Handler<DataEvent>): void;
  blockLootTables(handler: Handler<LootEvent>): void;
  entityLootTables(handler: Handler<LootEvent>): void;
  chestLootTables(handler: Handler<LootEvent>): void;
  genericLootTables(handler: Handler<LootEvent>): void;
  commandRegistry(handler: Handler<CommandRegistryEvent>): void;
  afterRecipes(handler: Handler<EventBase>): void;
  loaded(handler: Handler<GameEvent>): void;
  unloaded(handler: Handler<GameEvent>): void;
  tick(handler: Handler<GameEvent>): void;
};

declare const WorldgenEvents: {
  add(handler: Handler<WorldgenEvent>): void;
};

declare const BlockEvents: {
  broken(handler: Handler<GameEvent>): void;
  broken(blockIdOrTag: string, handler: Handler<GameEvent>): void;
  placed(handler: Handler<GameEvent>): void;
  placed(blockIdOrTag: string, handler: Handler<GameEvent>): void;
  rightClicked(handler: Handler<GameEvent>): void;
  rightClicked(blockIdOrTag: string, handler: Handler<GameEvent>): void;
  leftClicked(handler: Handler<GameEvent>): void;
  leftClicked(blockIdOrTag: string, handler: Handler<GameEvent>): void;
};

interface ItemChanges {
  maxStackSize: number;
  maxDamage: number;
  rarity: 'common' | 'uncommon' | 'rare' | 'epic';
}

interface ItemModificationEvent extends EventBase {
  modify(id: string | string[], change: (item: ItemChanges) => void): void;
}

declare const ItemEvents: {
  /** Startup scripts only: change properties of existing items. */
  modification(handler: Handler<ItemModificationEvent>): void;
  rightClicked(handler: Handler<GameEvent>): void;
  rightClicked(itemId: string, handler: Handler<GameEvent>): void;
  entityInteracted(handler: Handler<GameEvent>): void;
  entityInteracted(itemId: string, handler: Handler<GameEvent>): void;
  crafted(handler: Handler<GameEvent>): void;
  crafted(itemId: string, handler: Handler<GameEvent>): void;
  smelted(handler: Handler<GameEvent>): void;
  smelted(itemId: string, handler: Handler<GameEvent>): void;
  foodEaten(handler: Handler<GameEvent>): void;
  foodEaten(itemId: string, handler: Handler<GameEvent>): void;
  dropped(handler: Handler<GameEvent>): void;
  dropped(itemId: string, handler: Handler<GameEvent>): void;
  pickedUp(handler: Handler<GameEvent>): void;
  pickedUp(itemId: string, handler: Handler<GameEvent>): void;
  /** Client scripts only. */
  tooltip(handler: Handler<TooltipEvent>): void;
};

declare const PlayerEvents: {
  loggedIn(handler: Handler<GameEvent>): void;
  loggedOut(handler: Handler<GameEvent>): void;
  respawned(handler: Handler<GameEvent>): void;
  tick(handler: Handler<GameEvent>): void;
  /** A player started crouching (once per press). */
  sneakStarted(handler: Handler<GameEvent>): void;
  /** A player stopped crouching. */
  sneakStopped(handler: Handler<GameEvent>): void;
  chat(handler: Handler<GameEvent>): void;
  death(handler: Handler<GameEvent>): void;
  advancement(handler: Handler<GameEvent>): void;
  advancement(advancementId: string, handler: Handler<GameEvent>): void;
  inventoryOpened(handler: Handler<GameEvent>): void;
  inventoryClosed(handler: Handler<GameEvent>): void;
};

declare const EntityEvents: {
  spawned(handler: Handler<GameEvent>): void;
  spawned(entityId: string, handler: Handler<GameEvent>): void;
  death(handler: Handler<GameEvent>): void;
  death(entityId: string, handler: Handler<GameEvent>): void;
  hurt(handler: Handler<GameEvent>): void;
  hurt(entityId: string, handler: Handler<GameEvent>): void;
};

declare const LevelEvents: {
  tick(handler: Handler<GameEvent>): void;
  tick(dimensionId: string, handler: Handler<GameEvent>): void;
  loaded(handler: Handler<GameEvent>): void;
  loaded(dimensionId: string, handler: Handler<GameEvent>): void;
  unloaded(handler: Handler<GameEvent>): void;
  unloaded(dimensionId: string, handler: Handler<GameEvent>): void;
  beforeExplosion(handler: Handler<GameEvent>): void;
  afterExplosion(handler: Handler<GameEvent>): void;
};

/** One HUD frame; positions and sizes are scaled GUI pixels, colors are ARGB. */
interface HudEvent extends EventBase {
  readonly width: number;
  readonly height: number;
  text(text: string, x: number, y: number, color?: number): void;
  fill(x: number, y: number, width: number, height: number, color: number): void;
}

interface KeyBindingEvent extends EventBase {
  register(id: string, defaultKey: number, name?: string): void;
}
interface KeyBindingPressedEvent extends EventBase { readonly id: string; }

/** The Client global (client scripts). */
declare const Client: {
  /** The block under the crosshair, or null. */
  lookingAt(): LookingAt | null;
  /** The client's world for reading (getBlock, matches, findBlocks, connected); destroyBlock, setBlock and bonemeal are errors here. Null outside a world. */
  readonly world: LevelAccess | null;
  /** The block at a position, or null when not loaded. */
  getBlock(x: number, y: number, z: number): BlockInfo | null;
  /** Whether the key registered with ClientEvents.keyBindings under this id is held down right now. */
  isKeyHeld(id: string): boolean;
  [other: string]: any;
};

declare const ClientEvents: {
  keyBindings(handler: Handler<KeyBindingEvent>): void;
  keyBindingPressed(handler: Handler<KeyBindingPressedEvent>): void;
  keyBindingPressed(id: string, handler: Handler<KeyBindingPressedEvent>): void;
  hud(handler: Handler<HudEvent>): void;
  lang(language: string, handler: Handler<LangEvent>): void;
  highPriorityAssets(handler: Handler<DataEvent>): void;
  generateAssets(handler: Handler<DataEvent>): void;
  tick(handler: Handler<ClientEvent>): void;
  loggedIn(handler: Handler<ClientEvent>): void;
  loggedOut(handler: Handler<ClientEvent>): void;
  keyPressed(handler: Handler<ClientEvent>): void;
  keyPressed(keyCode: string, handler: Handler<ClientEvent>): void;
};

declare const console: {
  log(...args: any[]): void;
  info(...args: any[]): void;
  debug(...args: any[]): void;
  warn(...args: any[]): void;
  error(...args: any[]): void;
};

/** Data shared between startup, server and client scripts for the current game session. */
declare const global: Record<string, any>;

declare const Java: {
  loadClass(name: string): any;
  exists(name: string): boolean;
};

declare const Item: {
  of(item: ItemLike, count?: number): ItemRef;
};

declare const Ingredient: {
  of(ingredient: Ingredient): any;
  tag(tag: string): string;
};

declare const Utils: {
  server: MinecraftObject;
  runAfter(ticks: number, callback: () => void): ScheduledTask;
  runEvery(ticks: number, callback: () => void): ScheduledTask;
  randomInt(min: number, max: number): number;
  random(): number;
  rollChance(chance: number): boolean;
  runCommand(command: string): boolean;
  currentTimeMillis(): number;
};

declare const Text: {
  of(text: string): MinecraftObject;
  translate(key: string): MinecraftObject;
  color(color: string, text: string): MinecraftObject;
  red(text: string): MinecraftObject;
  green(text: string): MinecraftObject;
  yellow(text: string): MinecraftObject;
  gold(text: string): MinecraftObject;
  aqua(text: string): MinecraftObject;
  gray(text: string): MinecraftObject;
  white(text: string): MinecraftObject;
};

interface PersistentStore {
  get(key: string, fallback?: any): any;
  set(key: string, value: any): void;
  has(key: string): boolean;
  remove(key: string): void;
  keys(): string[];
}

declare const Persistent: {
  get(key: string, fallback?: any): any;
  set(key: string, value: any): void;
  has(key: string): boolean;
  remove(key: string): void;
  store(name: string): PersistentStore;
  player(uuid: string): PersistentStore;
  entity(uuid: string): PersistentStore;
};

interface NetworkEvent extends EventBase {
  channel: string;
  /** The JSON payload as a script value. */
  data: any;
  /** The sender when received on the server; null on the client. */
  player: MinecraftObject;
}

declare const NetworkEvents: {
  dataReceived(channel: string, handler: Handler<NetworkEvent>): void;
};

declare const Network: {
  /** Client scripts: send data to the server. */
  sendToServer(channel: string, data: any): void;
  /** Server scripts: send data to one player. */
  sendToPlayer(player: MinecraftObject, channel: string, data: any): void;
  /** Server scripts: send data to every connected player. */
  sendToAll(channel: string, data: any): void;
};

/** A trade for Villagers.addTrade and replaceTrades. */
interface VillagerTrade {
  /** The result: 'minecraft:diamond', '3x minecraft:diamond', Item.of(...) or { item, count, components, nbt }. */
  give: string | { item: string; count?: number; components?: Record<string, any>; nbt?: string | Record<string, any> };
  /** One cost, or a list of one or two costs ('8x minecraft:emerald'). */
  want: string | { item: string; count?: number } | Array<string | { item: string; count?: number }>;
  /** Trades before a restock (default 12). */
  maxUses?: number;
  /** Experience for the villager (default 1). */
  xp?: number;
  /** Price change from demand and reputation (default 0.05). */
  priceMultiplier?: number;
  /** Starting demand (1.20.1 and 1.21.1 only). */
  demand?: number;
  /** Only villagers of these types are offered the trade. */
  villagerType?: string | string[];
  /** Only villagers standing in these biomes. */
  biome?: string | string[];
  /** Runs when a villager rolls the trade (1.20.1 and 1.21.1 only). */
  when?: (trade: any, villager: any) => boolean;
}

/** What a removeTrades function receives. */
interface VillagerTradeView {
  profession: string;
  level: number;
  /** The trade's own id (26.x), else an empty text. */
  id: string;
  give: { id: string; count: number };
  want: Array<{ id: string; count: number }>;
  maxUses: number;
  xp: number;
}

/** Selects trades to remove: a function, or fields that must all match ('*' is a wildcard in ids). */
type VillagerTradeFilter = ((trade: VillagerTradeView) => boolean) | { level?: number; give?: string; want?: string; id?: string };

/** Options of Villagers.profession (startup scripts). */
interface VillagerProfessionOptions {
  /** The block or blocks a villager works at (required). */
  jobSite: string | string[];
  secondarySite?: string | string[];
  /** Items the villager picks up from the ground. */
  requests?: string | string[];
  /** A sound event id played at the job site. */
  workSound?: string;
  /** The displayed name (default: the id, capitalized). */
  name?: string;
  /** The vanilla profession skin to copy (default 'minecraft:nitwit'). */
  texture?: string;
  /** The trades of each level, 1 to 5. */
  trades?: { [level: number]: VillagerTrade[] };
}

/** What StartupEvents.registry('villager_profession', ...) creates. */
interface VillagerProfessionBuilder {
  jobSite(...blocks: string[]): VillagerProfessionBuilder;
  secondarySite(...blocks: string[]): VillagerProfessionBuilder;
  requests(...items: string[]): VillagerProfessionBuilder;
  workSound(sound: string): VillagerProfessionBuilder;
  name(name: string): VillagerProfessionBuilder;
  texture(base: string): VillagerProfessionBuilder;
  trade(level: number, trade: VillagerTrade): VillagerProfessionBuilder;
  trades(level: number, trades: VillagerTrade[]): VillagerProfessionBuilder;
}

/** Changes the trades of professions and of the wandering trader (minecraft:wandering_trader: level 1 common, 2 rare, 3 buying on 26.x). */
declare const Villagers: {
  addTrade(profession: string, level: number, trade: VillagerTrade): void;
  addTrades(profession: string, level: number, trades: VillagerTrade[]): void;
  /** The pool of the level becomes exactly these trades. */
  replaceTrades(profession: string, level: number, trades: VillagerTrade[]): void;
  removeTrades(profession: string, filter: VillagerTradeFilter): void;
  removeTrades(profession: string, level: number, filter: VillagerTradeFilter): void;
  /** Removes every trade of the profession. */
  clearTrades(profession: string): void;
  /** Registers a villager profession (startup scripts). */
  profession(id: string, options: VillagerProfessionOptions): void;
};

/** One entry of a config schema, made by Config.number, Config.integer, Config.bool, Config.string, Config.choice, Config.list or Config.group. */
interface ConfigEntry<T> {
  readonly __configType?: T;
}

type ConfigSchema = { [key: string]: ConfigEntry<any> | number | boolean | string | any[] | ConfigSchema };

/** The values of a config as properties. A nested object is a group. */
type ConfigValues<S> = {
  [K in keyof S]: S[K] extends ConfigEntry<infer T> ? T : S[K] extends number ? number : S[K] extends boolean ? boolean : S[K] extends string ? string
    : S[K] extends any[] ? S[K] : ConfigValues<S[K]>;
};

interface ConfigMethods {
  /** The value at a key; a dotted key reaches into a group ('nested.limit'). undefined for a key that is not in the schema. */
  get(key: string): any;
  /** Checks and stores a value; false (and a log line) when the key is unknown or the value is refused. Does not write the file. */
  set(key: string, value: any): boolean;
  /** Writes the current values to the file. */
  save(): void;
  /** Reads the file again; true when a value changed. */
  reload(): boolean;
  /** Runs after values change (set, an edited file, a reload) with the dotted keys that changed. */
  onChange(callback: (config: any, keys: string[]) => void): void;
  toJSON(): any;
}

type ConfigObject<S> = ConfigValues<S> & ConfigMethods;

/** Typed config files in modjs/config. */
declare const Config: {
  /**
   * Registers a config and reads (or creates) its file: modjs/config/<name>.toml, <name>-client.toml or <name>-server.toml (TOML; a config that already has a .json5 file keeps using it).
   * Missing entries are added with their defaults; wrong or out-of-range values are replaced by the default with a log line.
   */
  register<S extends ConfigSchema>(name: string, schema: S, options?: { side?: 'common' | 'client' | 'server' }): ConfigObject<S>;
  /** A registered config (the same object every script holds), or null when no script has registered that name (yet). */
  get(name: string): (ConfigValues<any> & ConfigMethods) | null;
  /** Whether a config with this name is registered. */
  has(name: string): boolean;
  /** Reads one config (or all of them) from disk again. */
  reload(name?: string): boolean;
  /** The path of a config's file, or null. */
  file(name: string): string | null;
  names(): string[];
  number(defaultValue: number, options?: { min?: number; max?: number; comment?: string }): ConfigEntry<number>;
  integer(defaultValue: number, options?: { min?: number; max?: number; comment?: string }): ConfigEntry<number>;
  int(defaultValue: number, options?: { min?: number; max?: number; comment?: string }): ConfigEntry<number>;
  bool(defaultValue: boolean, options?: { comment?: string }): ConfigEntry<boolean>;
  string(defaultValue?: string, options?: { maxLength?: number; pattern?: string; comment?: string }): ConfigEntry<string>;
  choice<T extends string>(defaultValue: T, options: T[], settings?: { comment?: string }): ConfigEntry<T>;
  list(element: 'string', defaultValue?: string[], options?: { maxSize?: number; comment?: string }): ConfigEntry<string[]>;
  list(element: 'number' | 'int', defaultValue?: number[], options?: { maxSize?: number; min?: number; max?: number; comment?: string }): ConfigEntry<number[]>;
  list(element: 'bool', defaultValue?: boolean[], options?: { maxSize?: number; comment?: string }): ConfigEntry<boolean[]>;
  /** A nested object with a comment of its own (a plain nested object works too). */
  group<S extends ConfigSchema>(entries: S, options?: { comment?: string }): ConfigEntry<ConfigValues<S>>;
};

declare const JsonIO: {
  /** Reads a JSON file relative to the modjs folder; null when missing. */
  read(path: string): any;
  /** Writes a JSON file relative to the modjs folder. */
  write(path: string, value: any): void;
  exists(path: string): boolean;
};

declare const Platform: {
  mcVersion: string;
  loader: string;
  isClient(): boolean;
  isLoaded(modId: string): boolean;
};

declare const SECOND: 1000;
declare const MINUTE: 60000;
declare const HOUR: 3600000;
