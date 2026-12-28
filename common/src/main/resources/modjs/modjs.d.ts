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
  /** Adds a recipe of any type from its fields, for example a recipe type registered with StartupEvents.registry('recipe_type'): event.custom('modjs:crushing', { ingredients: [...], results: [...], time: 100 }). */
  custom(type: string, body: object): RecipeBuilder;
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

interface LootDropsEvent extends EventBase {
  /** The loot table id, e.g. minecraft:blocks/stone. */
  readonly table: string;
  /** The block, entity and tool ids, or '' when they do not apply. */
  readonly block: string;
  readonly entity: string;
  readonly tool: string;
  readonly drops: { id: string; count: number }[];
  /** True when the table id matches a pattern where * is any text. */
  tableMatches(pattern: string): boolean;
  count(idOrPattern: string): number;
  has(idOrPattern: string): boolean;
  add(id: string, count?: number): void;
  remove(idOrPattern: string): number;
  replace(idOrPattern: string, newId: string): void;
  multiply(idOrPattern: string, factor: number): void;
  clear(): void;
}
interface AdvancementSpec {
  parent?: string;
  icon?: string;
  title?: any;
  description?: any;
  frame?: 'task' | 'goal' | 'challenge';
  background?: string;
  toast?: boolean;
  announce?: boolean;
  hidden?: boolean;
  /** name: 'minecraft:trigger' or { trigger, conditions } */
  criteria: { [name: string]: string | { trigger: string; conditions?: any } };
  requirements?: string[][];
  rewards?: { experience?: number; recipes?: string | string[]; loot?: string | string[]; function?: string };
}
interface AdvancementEvent extends EventBase {
  add(id: string, spec: AdvancementSpec): void;
  addJson(id: string, json: object): void;
}
declare function require(path: string): any;
declare const module: { exports: any; id: string };
declare const exports: any;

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
  /** basic (default), slab, stairs, wall or fence. */
  type(type: 'basic' | 'slab' | 'stairs' | 'wall' | 'fence'): BlockBuilder;
  /** Drops this item when broken (instead of the block itself). */
  drops(itemId: string): BlockBuilder;
  /** A chest-style inventory of 1 to 6 rows of nine slots. */
  container(rows: number): BlockBuilder;
  /** Makes this block the canonical one for a tag in unification. */
  unify(tag: string): BlockBuilder;
  /** A texture per face; the most specific key wins (north over side over all). front is north, end is top and bottom. */
  textures(faces: { all?: string; top?: string; bottom?: string; side?: string; north?: string; south?: string; east?: string; west?: string; front?: string; end?: string }): BlockBuilder;
  /** cube_all, cube, cube_column, cube_bottom_top, orientable (turns to face the player), or a model id such as 'mymod:block/thing'. */
  model(model: string): BlockBuilder;
  /** An integer block state property with an inclusive range (0 or more, at most 16 values; the minimum is the default): property('age', 0, 3). The name uses a-z and _; 'facing' belongs to model('orientable'). */
  property(name: string, min: number, max: number): BlockBuilder;
  /** A boolean property with its default (property('lit', false)), or a property of names whose first value is the default (property('mode', ['idle', 'active', 'broken'])). */
  property(name: string, values: boolean | string[]): BlockBuilder;
  /** Draws the states that match with another model: stateModel({ age: 3 }, 'modjs:block/ruby_crop_ripe'). A property may list several values ({ age: [2, 3] }). Later entries win over earlier ones. */
  stateModel(when: BlockStateMatch, model: string): BlockBuilder;
  /** Draws the generated model with other textures for the states that match: one texture for every face, or an object of faces that changes only those. */
  stateTexture(when: BlockStateMatch, textures: string | { all?: string; top?: string; bottom?: string; side?: string; north?: string; south?: string; east?: string; west?: string; front?: string; end?: string }): BlockBuilder;
  /** A block entity with slots (a count, or positions from the top left of the screen), a stack limit and named synced numbers. */
  /**
   * Slots, stack limit and synced values. A slot may be `output: true` (nothing is inserted by players or automation), `accepts: [item ids]`
   * or `noExtract: true` (hoppers and pipes cannot take items out; players can). `sides` maps absolute world faces
   * (`down`/`bottom`, `up`/`top`, `north`, `south`, `east`, `west`) to the slot indices that face exposes to hoppers and pipes;
   * a face that is not listed exposes nothing, and without `sides` every face exposes every slot.
   */
  inventory(options: {
    slots: number | { x: number; y: number; accepts?: string[]; output?: boolean; noExtract?: boolean }[];
    stackLimit?: number;
    values?: string[];
    sides?: { down?: number[]; bottom?: number[]; up?: number[]; top?: number[]; north?: number[]; south?: number[]; east?: number[]; west?: number[] };
  }): BlockBuilder;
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

/** Property values to match for stateModel and stateTexture; a list accepts any of its values. */
type BlockStateMatch = { [property: string]: number | boolean | string | (number | boolean | string)[] };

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

type OverlayAnchor =
  | 'topleft' | 'top' | 'topright'
  | 'left' | 'center' | 'right'
  | 'bottomleft' | 'bottom' | 'bottomright';

/** Common options for retained 2D HUD/screen overlays. `x` and `y` accept pixels or a percentage string such as `'-33.33%'`. */
interface ScreenOverlayCommon {
  x?: number | string;
  y?: number | string;
  anchor?: OverlayAnchor;
  surface?: 'hud' | 'screen';
  alpha?: number;
  visible?: boolean;
  layer?: number;
  [option: string]: any;
}

interface ScreenOverlayElement {
  [option: string]: any;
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
  bar(id: string, options?: ScreenOverlayCommon & { value?: number; max?: number; width?: number; height?: number; color?: number | string; background?: number | string }): ScreenOverlayElement;
  text(id: string, options?: ScreenOverlayCommon & { text?: string; color?: number | string; shadow?: boolean; scale?: number }): ScreenOverlayElement;
  rect(id: string, options?: ScreenOverlayCommon & { width?: number; height?: number; color?: number | string }): ScreenOverlayElement;
  image(id: string, options?: ScreenOverlayCommon & { texture?: string; width?: number; height?: number; color?: number | string }): ScreenOverlayElement;
  item(id: string, options?: ScreenOverlayCommon & { item?: string; scale?: number }): ScreenOverlayElement;
  get(id: string): ScreenOverlayElement | null;
  has(id: string): boolean;
  remove(id: string): void;
  clear(): void;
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
  /** The block id with optional state values in brackets: 'modjs:ruby_crop[age=2,lit=true]'. */
  setBlock(x: number, y: number, z: number, block: string): boolean;
  /** Sets one state property and keeps the others (value: number, boolean or text). An unknown property or value is an error that lists the choices. Returns whether the state changed. */
  setBlockProperty(x: number, y: number, z: number, name: string, value: number | boolean | string): boolean;
  bonemeal(x: number, y: number, z: number): boolean;
  /**
   * Places a structure template (the standard structure NBT file) with its minimum corner at the position; returns true when placed. 'modjs:ruins' reads
   * data/modjs/structure/ruins.nbt (structures on 1.20.1) from your modjs/data folder, a data pack or a mod; vanilla ids such as 'minecraft:igloo/top' work.
   * Every chunk it covers must be loaded (see forceLoad). An unknown id or a bad option is an error.
   */
  placeStructure(id: string, x: number, y: number, z: number, options?: StructurePlaceOptions): boolean;
  /** The unrotated size of a structure template; an unknown id is an error. */
  structureSize(id: string): { x: number; y: number; z: number };
}

interface StructurePlaceOptions {
  /** Degrees clockwise. Default 0. */
  rotation?: 0 | 90 | 180 | 270;
  /** Default 'none'. */
  mirror?: 'none' | 'left_right' | 'front_back';
  /** The chance (0 to 1) that each block is kept. Default 1. */
  integrity?: number;
  /** Seed for integrity, so the same seed gives the same ruin. Default: different every time. */
  seed?: number;
  /** Skip the entities stored in the template. Default false. */
  ignoreEntities?: boolean;
  /** Place the template's air blocks (clearing what is there). Default true; false keeps existing blocks where the template has air. */
  replaceAir?: boolean;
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
  /** The damage of a hurt event, read only; change it with setAmount. */
  readonly amount: number;
  setAmount(value: number): void;
  /** The inventory slot of inventory events, or -1. */
  readonly slot: number;
  /** The chest, furnace, sign or other block entity at the event's block, or null. */
  readonly blockEntity: BlockEntityInfo | null;
  tell(text: string): void;
  /** Runs a command as the server console, not as the player: use event.playerName where a selector would be (give Steve minecraft:apple), not @s. */
  runCommand(command: string): void;
}

interface BlockEntityInfo {
  readonly id: string;
  readonly blockId: string;
  readonly x: number;
  readonly y: number;
  readonly z: number;
  readonly hasInventory: boolean;
  readonly size: number;
  /** Every filled slot as { slot, id, count }. */
  readonly items: { slot: number; id: string; count: number }[];
  /** The saved data as SNBT text. */
  readonly nbt: string;
  getItemId(slot: number): string;
  getCount(slot: number): number;
  setItem(slot: number, itemId: string, count: number): void;
  clearSlot(slot: number): void;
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
  init: EventRegistrar<EventBase>;
  postInit: EventRegistrar<EventBase>;
  registry(type: 'creative_tab', handler: Handler<RegistryEvent<CreativeTabBuilder>>): void;
  registry(type: 'item', handler: Handler<RegistryEvent<ItemBuilder>>): void;
  registry(type: 'block', handler: Handler<RegistryEvent<BlockBuilder>>): void;
  registry(type: 'entity_type', handler: Handler<RegistryEvent<EntityTypeBuilder>>): void;
  registry(type: 'fluid', handler: Handler<RegistryEvent<FluidBuilder>>): void;
  registry(type: 'tool_tier', handler: Handler<RegistryEvent<ToolTierBuilder>>): void;
  registry(type: 'armor_material', handler: Handler<RegistryEvent<ArmorMaterialBuilder>>): void;
  registry(type: 'villager_profession', handler: Handler<RegistryEvent<VillagerProfessionBuilder>>): void;
  registry(type: 'mob_effect', handler: Handler<RegistryEvent<MobEffectBuilder>>): void;
  registry(type: 'potion', handler: Handler<RegistryEvent<PotionBuilder>>): void;
  registry(type: 'sound_event', handler: Handler<RegistryEvent<SoundEventBuilder>>): void;
  registry(type: 'particle_type', handler: Handler<RegistryEvent<ParticleTypeBuilder>>): void;
  registry(type: 'damage_type', handler: Handler<RegistryEvent<DamageTypeBuilder>>): void;
  registry(type: 'recipe_type', handler: Handler<RegistryEvent<RecipeTypeBuilder>>): void;
  /** Minecraft 1.21 and newer only; older versions report an error. */
  registry(type: 'enchantment', handler: Handler<RegistryEvent<EnchantmentBuilder>>): void;
  /** Adds items to an existing creative tab: StartupEvents.modifyCreativeTab('minecraft:ingredients', e => e.add('modjs:ruby')). */
  modifyCreativeTab: EventRegistrar<ModifyTabEvent>;
};

interface ModifyTabEvent extends EventBase {
  add(...itemIds: string[]): void;
}

/** What StartupEvents.registry('fluid', ...) creates. */
interface FluidBuilder {
  displayName(name: string): FluidBuilder;
  /** The tint, as 0xRRGGBB. */
  color(color: number): FluidBuilder;
  /** Light the fluid gives, 0 to 15. */
  luminosity(level: number): FluidBuilder;
  density(density: number): FluidBuilder;
  viscosity(viscosity: number): FluidBuilder;
  /** In kelvin. */
  temperature(temperature: number): FluidBuilder;
  noBucket(): FluidBuilder;
  unify(tag: string): FluidBuilder;
}

/** What StartupEvents.registry('mob_effect', ...) creates. Callbacks run on the server; entity is the living entity (a player too) and amplifier is 0 for level I. */
interface MobEffectBuilder {
  displayName(name: string): MobEffectBuilder;
  category(category: 'beneficial' | 'harmful' | 'neutral'): MobEffectBuilder;
  /** The effect color as 0xRRGGBB (particles and potion color). */
  color(color: number): MobEffectBuilder;
  /** An instant effect applies once, like instant health. */
  instant(instant: boolean): MobEffectBuilder;
  /** Changes an attribute while the effect lasts; the amount grows with the amplifier. Can be repeated for other attributes. */
  attribute(attribute: string, amount: number, operation?: 'add' | 'multiply_base' | 'multiply_total'): MobEffectBuilder;
  /** Runs every interval ticks while the effect is on a living entity. */
  onTick(interval: number, handler: (entity: any, amplifier: number) => void): MobEffectBuilder;
  onTick(handler: (entity: any, amplifier: number) => void): MobEffectBuilder;
  /** Runs when the effect is first put on an entity (not when it is refreshed). */
  onApplied(handler: (entity: any, amplifier: number) => void): MobEffectBuilder;
  /** Runs when the effect expires or is taken off (milk, commands, Utils.removeEffect). */
  onRemoved(handler: (entity: any, amplifier: number) => void): MobEffectBuilder;
}

/**
 * What StartupEvents.registry('recipe_type', ...) creates: registers a recipe type and a data-driven serializer under the same id. Recipes of the type are datapack JSON
 * or ServerEvents.recipes calls: { type, ingredients: [{ item | tag, count }], results: [{ id, count, chance }], time, data }. Machines read them with Utils.findRecipe and Utils.recipesOfType.
 */
interface RecipeTypeBuilder {
  /** Recipes of this type may have at most this many ingredients (1 to 256); longer ones are rejected when they load. */
  maxInputs(count: number): RecipeTypeBuilder;
  /** Recipes of this type may have at most this many results (1 to 256); longer ones are rejected when they load. */
  maxOutputs(count: number): RecipeTypeBuilder;
}

/** A recipe of a script recipe type as Utils.findRecipe and Utils.recipesOfType return it. */
interface ScriptRecipe {
  /** The recipe id, such as 'modjs:crushing/gravel'. */
  id: string;
  /** The recipe type id, such as 'modjs:crushing'. */
  type: string;
  time: number;
  /** Each entry has an id (an item) or a tag (without #), and a count. */
  ingredients: { id?: string; tag?: string; count: number }[];
  /** chance is 0 to 1 (1 when the recipe does not set it). */
  results: { id: string; count: number; chance: number }[];
  /** The free-form data object of the recipe ({} when it has none). */
  data: any;
}

/** What StartupEvents.registry('sound_event', ...) creates. The audio is assets/<namespace>/sounds/<id>.ogg in the modjs/assets folder; ModJS writes sounds.json. */
interface SoundEventBuilder {
  /** Streams the file while it plays instead of loading it first; for long sounds and music. */
  stream(stream: boolean): SoundEventBuilder;
  /** The volume the file plays at, 0 to 2. */
  volume(volume: number): SoundEventBuilder;
  /** The pitch the file plays at, 0.5 to 2. */
  pitch(pitch: number): SoundEventBuilder;
  /** The subtitle text shown while it plays (it becomes a lang entry subtitles.<namespace>.<id>). */
  subtitle(text: string): SoundEventBuilder;
  /** Picks one of several files at random: variants('chime_a', 'chime_b') uses sounds/chime_a.ogg and sounds/chime_b.ogg. */
  variants(...files: string[]): SoundEventBuilder;
}

/** What StartupEvents.registry('particle_type', ...) creates: a particle without extra data. The pictures are assets/<namespace>/textures/particle/<id>.png, or numbered frames <id>_0.png, <id>_1.png; ModJS writes particles/<id>.json. */
interface ParticleTypeBuilder {
  /** Shows the particle at any particle setting and from further away. */
  alwaysShow(alwaysShow: boolean): ParticleTypeBuilder;
  /** How many ticks a particle lasts, 1 to 1200 (default 20); the frames play over this time. */
  lifetime(ticks: number): ParticleTypeBuilder;
  /** How fast it falls, -1 to 1 (negative rises, default 0). */
  gravity(gravity: number): ParticleTypeBuilder;
  /** The size in blocks, 0.01 to 2 (default 0.1). */
  scale(scale: number): ParticleTypeBuilder;
}

/** What StartupEvents.registry('damage_type', ...) creates. Hurt with it using Utils.hurt(entity, 'modjs:frostbite', 4). */
interface DamageTypeBuilder {
  /** The hunger the damage costs a player, 0 to 10 (default 0). */
  exhaustion(exhaustion: number): DamageTypeBuilder;
  /** Whether the damage grows with the difficulty (default when_caused_by_living_non_player). */
  scaling(scaling: 'never' | 'when_caused_by_living_non_player' | 'always'): DamageTypeBuilder;
  /** The hurt sound (default hurt). */
  effects(effects: 'hurt' | 'thorns' | 'drowning' | 'burning' | 'poking' | 'freezing'): DamageTypeBuilder;
  /** The word the death message key is built from: messageId('frostbite') uses death.attack.frostbite (default: the id). */
  messageId(messageId: string): DamageTypeBuilder;
  /** The death message: '%1$s froze solid' (%1$s is the victim, %2$s the attacker when there is one). */
  deathMessage(text: string): DamageTypeBuilder;
}

/** What StartupEvents.registry('enchantment', ...) creates (Minecraft 1.21 and newer). supportedItems is required. */
interface EnchantmentBuilder {
  displayName(name: string): EnchantmentBuilder;
  /** The highest level, 1 to 255 (default 1). */
  maxLevel(level: number): EnchantmentBuilder;
  /** How often the enchanting table and loot pick it, 1 to 1024 (default 10). */
  weight(weight: number): EnchantmentBuilder;
  /** What combining it in an anvil costs (default 2). */
  anvilCost(cost: number): EnchantmentBuilder;
  /** The lowest enchanting power that offers level N: base + perLevelAboveFirst * (N - 1). */
  minCost(base: number, perLevelAboveFirst: number): EnchantmentBuilder;
  maxCost(base: number, perLevelAboveFirst: number): EnchantmentBuilder;
  /** The equipment slots it works in (default any). */
  slots(...slots: ('any' | 'mainhand' | 'offhand' | 'hand' | 'feet' | 'legs' | 'chest' | 'head' | 'armor' | 'body' | 'saddle')[]): EnchantmentBuilder;
  /** The items it can be put on: one item tag ('#minecraft:enchantable/weapon') or item ids. */
  supportedItems(...items: string[]): EnchantmentBuilder;
  /** The items the enchanting table offers it for (default: the supported items). */
  primaryItems(...items: string[]): EnchantmentBuilder;
  /** Enchantments it cannot be combined with: one enchantment tag or enchantment ids. */
  exclusiveWith(...enchantments: string[]): EnchantmentBuilder;
  /** Extra melee damage: base + perLevelAboveFirst * (level - 1). */
  damageBonus(base: number, perLevelAboveFirst: number): EnchantmentBuilder;
  /** Changes an attribute while the item is in one of its slots: base + perLevelAboveFirst * (level - 1). Write the attribute id in full for the running version. */
  attribute(attribute: string, base: number, perLevelAboveFirst: number, operation?: 'add' | 'multiply_base' | 'multiply_total'): EnchantmentBuilder;
  /** Whether the enchanting table can offer it (default true). */
  inEnchantingTable(value: boolean): EnchantmentBuilder;
  /** Whether librarian villagers can sell it (default true). */
  tradeable(value: boolean): EnchantmentBuilder;
}

/** What StartupEvents.registry('potion', ...) creates. */
interface PotionBuilder {
  /** The potion item name; the splash, lingering and arrow names follow it ("Potion of Frost" gives "Splash Potion of Frost"). */
  displayName(name: string): PotionBuilder;
  /** Adds an effect (a vanilla or script effect id), its duration in ticks and its amplifier. Can be repeated. */
  effect(effectId: string, duration: number, amplifier?: number): PotionBuilder;
  /** Brews this potion from an input potion and an ingredient item. Can be repeated. */
  brewedFrom(inputPotionId: string, ingredientItemId: string): PotionBuilder;
}

/** What StartupEvents.registry('tool_tier', ...) creates. */
interface ToolTierBuilder {
  uses(uses: number): ToolTierBuilder;
  speed(speed: number): ToolTierBuilder;
  attackDamage(damage: number): ToolTierBuilder;
  /** wood, stone, iron, gold, diamond or netherite: which blocks it can mine. */
  level(level: string): ToolTierBuilder;
  enchantability(value: number): ToolTierBuilder;
  repair(itemId: string): ToolTierBuilder;
}

/** What StartupEvents.registry('armor_material', ...) creates. */
interface ArmorMaterialBuilder {
  durability(multiplier: number): ArmorMaterialBuilder;
  defense(helmet: number, chestplate: number, leggings: number, boots: number): ArmorMaterialBuilder;
  toughness(toughness: number): ArmorMaterialBuilder;
  knockbackResistance(value: number): ArmorMaterialBuilder;
  enchantability(value: number): ArmorMaterialBuilder;
  repair(itemId: string): ArmorMaterialBuilder;
  /** The tint of the armor texture, 0xRRGGBB. */
  color(rgb: number): ArmorMaterialBuilder;
}

declare const ServerEvents: {
  recipes: EventRegistrar<RecipesEvent>;
  /** In-world crafting: item on block, items in water, anvil, lightning, random tick, block break. */
  worldRecipes: EventRegistrar<WorldRecipesEvent>;
  tags: EventRegistrar<TagsEvent>;
  highPriorityData: EventRegistrar<DataEvent>;
  generateData: EventRegistrar<DataEvent>;
  blockLootTables: EventRegistrar<LootEvent>;
  entityLootTables: EventRegistrar<LootEvent>;
  chestLootTables: EventRegistrar<LootEvent>;
  genericLootTables: EventRegistrar<LootEvent>;
  /** Runs for every loot roll and may change the items. */
  lootDrops: EventRegistrar<LootDropsEvent>;
  advancements: EventRegistrar<AdvancementEvent>;
  commandRegistry: EventRegistrar<CommandRegistryEvent>;
  afterRecipes: EventRegistrar<EventBase>;
  /** Runs for every command a player or the console runs, filtered by command name; event.message is the whole line and event.player the player (null for the console). Cancellable. */
  command: EventRegistrar<GameEvent>;
  /** Runs for every command line; only event.message is set (no player). Cancellable. */
  basicCommand: EventRegistrar<GameEvent>;
  compostableRecipes: EventRegistrar<CompostEvent>;
  loaded: EventRegistrar<GameEvent>;
  unloaded: EventRegistrar<GameEvent>;
  tick: EventRegistrar<GameEvent>;
};

interface CompostEvent extends EventBase {
  /** Makes items compostable with a chance (0 to 1) of raising the level; 0 removes them. */
  add(chance: number, ...itemIds: string[]): void;
}

declare const WorldgenEvents: {
  add: EventRegistrar<WorldgenEvent>;
};

declare const BlockEvents: {
  broken: EventRegistrar<GameEvent>;
  placed: EventRegistrar<GameEvent>;
  rightClicked: EventRegistrar<GameEvent>;
  leftClicked: EventRegistrar<GameEvent>;
  /** Farmland is about to be trampled. Cancellable. */
  farmlandTrampled: EventRegistrar<GameEvent>;
};

interface ItemChanges {
  maxStackSize: number;
  maxDamage: number;
  rarity: 'common' | 'uncommon' | 'rare' | 'epic';
}

interface ItemModificationEvent extends EventBase {
  modify(id: string | string[], change: (item: ItemChanges) => void): void;
}

/**
 * What every script event is: call it with a handler (or an id or key and a handler), or use its helpers.
 * `once` runs the handler one time, `priority` runs it before lower numbers (higher runs first), `off` removes it.
 */
interface EventRegistrar<E> {
  (handler: Handler<E>): void;
  (idOrFilter: string | number, handler: Handler<E>): void;
  once(handler: Handler<E>): void;
  once(idOrFilter: string | number, handler: Handler<E>): void;
  priority(priority: number, handler: Handler<E>): void;
  priority(priority: number, idOrFilter: string | number, handler: Handler<E>): void;
  off(handler: Handler<E>): void;
}

declare const ItemEvents: {
  /** Startup scripts only: change properties of existing items. */
  modification(handler: Handler<ItemModificationEvent>): void;
  rightClicked: EventRegistrar<GameEvent>;
  entityInteracted: EventRegistrar<GameEvent>;
  crafted: EventRegistrar<GameEvent>;
  smelted: EventRegistrar<GameEvent>;
  foodEaten: EventRegistrar<GameEvent>;
  dropped: EventRegistrar<GameEvent>;
  pickedUp: EventRegistrar<GameEvent>;
  /** The first right click of a use, not the repeats while the button is held. Cancellable. */
  firstRightClicked: EventRegistrar<GameEvent>;
  firstLeftClicked: EventRegistrar<GameEvent>;
  /** A player is about to pick an item up. Cancel to stop it. */
  canPickUp: EventRegistrar<GameEvent>;
  /** Client scripts only. */
  tooltip: EventRegistrar<TooltipEvent>;
};

declare const PlayerEvents: {
  loggedIn: EventRegistrar<GameEvent>;
  loggedOut: EventRegistrar<GameEvent>;
  respawned: EventRegistrar<GameEvent>;
  tick: EventRegistrar<GameEvent>;
  /** A player started crouching (once per press). */
  sneakStarted: EventRegistrar<GameEvent>;
  /** A player stopped crouching. */
  sneakStopped: EventRegistrar<GameEvent>;
  chat: EventRegistrar<GameEvent>;
  death: EventRegistrar<GameEvent>;
  advancement: EventRegistrar<GameEvent>;
  inventoryOpened: EventRegistrar<GameEvent>;
  inventoryClosed: EventRegistrar<GameEvent>;
  /** A slot of a player's inventory changed; event.slot and event.item say which and to what. */
  inventoryChanged: EventRegistrar<GameEvent>;
  chestOpened: EventRegistrar<GameEvent>;
  chestClosed: EventRegistrar<GameEvent>;
  /** Runs before chat; set event.message to change what chat shows. */
  decorateChat: EventRegistrar<GameEvent>;
};

declare const EntityEvents: {
  spawned: EventRegistrar<GameEvent>;
  death: EventRegistrar<GameEvent>;
  hurt: EventRegistrar<GameEvent>;
  /** A mob is about to spawn; cancel to deny it. */
  checkSpawn: EventRegistrar<GameEvent>;
};

declare const LevelEvents: {
  tick: EventRegistrar<GameEvent>;
  loaded: EventRegistrar<GameEvent>;
  unloaded: EventRegistrar<GameEvent>;
  beforeExplosion: EventRegistrar<GameEvent>;
  afterExplosion: EventRegistrar<GameEvent>;
};

/** One HUD frame; positions and sizes are scaled GUI pixels, colors are ARGB. */
interface HudEvent extends EventBase {
  readonly width: number;
  readonly height: number;
  text(text: string, x: number, y: number, color?: number): void;
  fill(x: number, y: number, width: number, height: number, color: number): void;
}

interface KeyEvent extends EventBase {
  readonly key: number;
  /** 0 = release, 1 = press, 2 = repeat. */
  readonly action: number;
  readonly ctrl: boolean;
  readonly shift: boolean;
  readonly alt: boolean;
  readonly super: boolean;
  /** shift 1, ctrl 2, alt 4, super 8. */
  readonly modifiers: number;
}
interface KeyBindingEvent extends EventBase {
  /** The key is a key code or a key name such as 'g', 'f6' or 'left shift' (see Keys.code); -1 starts unbound. */
  register(id: string, key: number | string, name?: string): void; // key: a code, a name ('g') or a combo ('ctrl+t')
}
interface KeyBindingPressedEvent extends EventBase { readonly id: string; }

interface TitleScreenSpotOptions {
  anchor?: OverlayAnchor;
  x?: number | string;
  y?: number | string;
}

interface TitleScreenEvent extends EventBase {
  /** 'panorama', 'dirt', 'default', a texture id ('mymod:textures/gui/bg.png'), or an ARGB color. */
  background(value: string | number): void;
  /** Crossfade through background textures in a shuffled order each time the menu opens (seconds each, fade seconds). */
  rotateBackground(textures: string | string[], seconds?: number, fadeSeconds?: number): void;
  /** 'vanilla', 'none', or a texture id. */
  logo(value: string): void;
  showSplash(show: boolean): void;
  showVersion(show: boolean): void;
  /** Nine-slice sprite ids for screen buttons (`hover` defaults to `idle`, `pressed` to `hover`). */
  buttonSprites(options: { idle: string; hover?: string; pressed?: string }): void;
  button(label: string, action: string | (() => void), options?: TitleScreenSpotOptions & { width?: number; height?: number; icon?: string; iconSize?: number; iconSide?: 'left' | 'right' | 'center'; id?: string }): void;
  text(text: string, options?: TitleScreenSpotOptions & { color?: number | string; centered?: boolean }): void;
  input(id: string, options?: TitleScreenSpotOptions & { placeholder?: string; initial?: string; width?: number; height?: number; maxLength?: number }): void;
  closeOnEsc(close: boolean): void;
  onOpen(callback: () => void): void;
  onClose(callback: () => void): void;
}

interface PauseScreenEvent extends EventBase {
  /** 'default' (the game dimmed behind it, the usual pause look), 'dirt', a texture id ('mymod:textures/gui/bg.png'), or an ARGB color. */
  background(value: string | number): void;
  /** Crossfade through background textures in a shuffled order each time the menu opens (seconds each, fade seconds). */
  rotateBackground(textures: string | string[], seconds?: number, fadeSeconds?: number): void;
  /** Nine-slice sprite ids for screen buttons (`hover` defaults to `idle`, `pressed` to `hover`). */
  buttonSprites(options: { idle: string; hover?: string; pressed?: string }): void;
  button(label: string, action: string | (() => void), options?: TitleScreenSpotOptions & { width?: number; height?: number; icon?: string; iconSize?: number; iconSide?: 'left' | 'right' | 'center'; id?: string }): void;
  text(text: string, options?: TitleScreenSpotOptions & { color?: number | string; centered?: boolean }): void;
  input(id: string, options?: TitleScreenSpotOptions & { placeholder?: string; initial?: string; width?: number; height?: number; maxLength?: number }): void;
  /** Whether Escape closes this screen and resumes the game (default true). */
  closeOnEsc(close: boolean): void;
  onOpen(callback: () => void): void;
  onClose(callback: () => void): void;
}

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
  /** Sets the game window title (applies from launch in startup_scripts, or immediately in client_scripts; pass null to restore default). */
  setWindowTitle(title: string | null): void;
  /** Sets the game window icon from a texture id such as 'mypack:textures/gui/icon.png' (pass null to restore default). */
  setWindowIcon(icon: string | null): void;
  [other: string]: any;
};

declare const ClientEvents: {
  keyBindings: EventRegistrar<KeyBindingEvent>;
  keyBindingPressed: EventRegistrar<KeyBindingPressedEvent>;
  hud: EventRegistrar<HudEvent>;
  lang: EventRegistrar<LangEvent>;
  titleScreen: EventRegistrar<TitleScreenEvent>;
  pauseScreen: EventRegistrar<PauseScreenEvent>;
  highPriorityAssets: EventRegistrar<DataEvent>;
  generateAssets: EventRegistrar<DataEvent>;
  tick: EventRegistrar<ClientEvent>;
  loggedIn: EventRegistrar<ClientEvent>;
  loggedOut: EventRegistrar<ClientEvent>;
  keyPressed: EventRegistrar<KeyEvent>;
  /** A key code, a name ('g'), or a combo ('ctrl+t', which fires only with exactly those modifiers held). */
  keyPressed(key: number | string, handler: Handler<KeyEvent>): void;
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
  /** Plays a sound at a position for the players near it. Volume above 1 carries further. source: master, music, record, weather, block, hostile, neutral, player, ambient or voice. */
  playSound(dimension: string, sound: string, x: number, y: number, z: number, volume?: number, pitch?: number, source?: string): boolean;
  /** Plays a sound for one player, by name, at their position. */
  playSoundTo(player: string, sound: string, volume?: number, pitch?: number, source?: string): boolean;
  /** Spawns particles. The particle is the game's own text: 'minecraft:flame', or with options for the running Minecraft version. */
  spawnParticles(dimension: string, particle: string, x: number, y: number, z: number, count?: number, dx?: number, dy?: number, dz?: number, speed?: number, force?: boolean): boolean;
  grantAdvancement(player: string, advancement: string, criterion?: string): boolean;
  revokeAdvancement(player: string, advancement: string, criterion?: string): boolean;
  /** The saved data (NBT) of an entity, player or block entity as a plain object. */
  readNbt(target: any): any;
  /** Merges an object into the saved data of an entity or block entity, like /data merge. Not for players. */
  mergeNbt(target: any, data: object): void;
  /** The custom data kept on an entity or player. */
  persistentData(entity: any): any;
  mergePersistentData(entity: any, data: object): void;
  /** Puts an effect (vanilla or script id) on a living entity or player. False when it did not apply. */
  addEffect(entity: any, effectId: string, duration: number, amplifier?: number): boolean;
  /** Takes an effect off a living entity. True when it had it. */
  removeEffect(entity: any, effectId: string): boolean;
  hasEffect(entity: any, effectId: string): boolean;
  /** The amplifier of an effect on an entity (0 is level I), or -1 when it does not have it. */
  getEffectAmplifier(entity: any, effectId: string): number;
  /** Hurts an entity or player with a damage type (a vanilla id such as 'minecraft:magic' or a script damage type) for amount health points (2 is one heart). True when it took damage. The attacker gets the blame and shows in the death message. */
  hurt(entity: any, damageType: string, amount: number, attacker?: any): boolean;
  /**
   * The best recipe of a script recipe type for some items, or null. items are item ids; 'minecraft:cobblestone*4' stands for four of them, and empty entries are skipped, so a machine can pass every slot.
   * Every ingredient must be covered (an item or a tag, enough count); extra items do not matter; the first match by recipe id wins.
   */
  findRecipe(type: string, items: (string | { id: string; count?: number })[]): ScriptRecipe | null;
  /** Every loaded recipe of a script recipe type, in id order, as a real array. */
  recipesOfType(type: string): ScriptRecipe[];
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

/** Key names and key codes, so scripts need no table of numbers. */
declare const Keys: {
  /** The key code for a character or name ('g', '5', 'space', 'f5', 'left shift', 'page up'); throws on an unknown name. A number passes through. */
  code(key: string | number): number;
  /** The name of a key code (71 is 'g'), or null when it has none. */
  name(code: number): string | null;
  /** Parses 'ctrl+t' into its key and modifiers; throws on an unknown name. */
  combo(key: string | number): { key: number; ctrl: boolean; shift: boolean; alt: boolean; super: boolean; modifiers: number };
};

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
  dataReceived: EventRegistrar<NetworkEvent>;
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

/** What StartupEvents.registry('entity_type', ...) creates: a mob drawn with one of the game's models and your skin. */
interface EntityTypeBuilder {
  name(name: string): EntityTypeBuilder;
  /** Spawn cap group: monster (default), creature, ambient, water_creature, water_ambient or misc. */
  category(category: string): EntityTypeBuilder;
  /** walk (default), fly (hovers and flies, no fall damage) or swim (stays in water, suffocates on land; water_creature category unless you pick one). */
  movement(movement: 'walk' | 'fly' | 'swim'): EntityTypeBuilder;
  /** hostile (attacks players, default), neutral (fights back when hurt), passive (wanders, runs from damage) or none. */
  ai(ai: 'hostile' | 'neutral' | 'passive' | 'none'): EntityTypeBuilder;
  /** humanoid (the zombie model, 64x64 skin) or pig (four legs, 64x32 skin). */
  model(model: 'humanoid' | 'pig'): EntityTypeBuilder;
  /** A texture id such as 'mypack:textures/entity/golem.png'. Default <namespace>:textures/entity/<id>.png; a plain placeholder is made when the file is missing. */
  texture(texture: string): EntityTypeBuilder;
  size(width: number, height: number): EntityTypeBuilder;
  /** In half hearts. */
  health(health: number): EntityTypeBuilder;
  speed(speed: number): EntityTypeBuilder;
  attackDamage(damage: number): EntityTypeBuilder;
  followRange(range: number): EntityTypeBuilder;
  knockbackResistance(value: number): EntityTypeBuilder;
  armor(armor: number): EntityTypeBuilder;
  fireImmune(): EntityTypeBuilder;
  /** Spawn egg colors, as numbers or '#rrggbb'. */
  spawnEgg(primary: number | string, secondary: number | string): EntityTypeBuilder;
  noSpawnEgg(): EntityTypeBuilder;
  trackingRange(chunks: number): EntityTypeBuilder;
  /** Your own model: a Bedrock geometry file from Blockbench ("Bedrock Entity", Box UV), e.g. 'mypack:models/entity/golem.geo.json' (= modjs/assets/mypack/models/entity/golem.geo.json). */
  geometry(file: string): EntityTypeBuilder;
  /** Which geometry of the file to use when it holds several, e.g. 'geometry.golem'. */
  geometryName(name: string): EntityTypeBuilder;
  /** The Bedrock animation file, e.g. 'mypack:animations/golem.animation.json'. Animations named ...idle, ...walk and ...attack are used by their names. */
  animations(file: string): EntityTypeBuilder;
  /** Picks the animation for a state: 'idle' (always), 'walk' (blended in by walking speed) or 'attack' (plays through each swing). */
  animation(state: 'idle' | 'walk' | 'attack', name: string): EntityTypeBuilder;
  /**
   * Makes it spawn naturally. biomes: a biome id, a #tag or a list (default #minecraft:is_overworld, #minecraft:is_ocean for swimmers); weight (default 10);
   * minCount and maxCount (group size, 1 and 3); rule: 'monster' (dark places), 'animal' (grass in light), 'water' (in water near the surface) or 'any' (any solid ground),
   * by default following the category and movement. Call again for more biomes.
   */
  spawn(options?: { biomes?: string | string[]; weight?: number; minCount?: number; maxCount?: number; rule?: 'monster' | 'animal' | 'water' | 'any' }): EntityTypeBuilder;
  /** Adds a goal on top of the ai preset. Lower priority numbers run first. */
  goal(priority: number, name: 'float' | 'melee_attack' | 'wander' | 'look_at_player' | 'look_around' | 'panic' | 'avoid' | 'leap_at_target', options?: object): EntityTypeBuilder;
  /** A goal you write: canUse(mob) decides when it starts; start, tick, canContinue and stop are optional. flags: move, look, jump, target. */
  goal(priority: number, script: EntityGoalScript): EntityTypeBuilder;
  /** Adds a target goal (who it attacks): 'hurt_by' or 'nearest' ({ type: 'minecraft:villager', mustSee, interval }), or a script goal. */
  target(priority: number, name: 'hurt_by' | 'nearest', options?: object): EntityTypeBuilder;
  target(priority: number, script: EntityGoalScript): EntityTypeBuilder;
  /** Drops the goals of the ai preset, so only the goal and target calls remain. */
  clearGoals(): EntityTypeBuilder;
}

interface EntityGoalScript {
  canUse(mob: EntityMob): boolean;
  canContinue?(mob: EntityMob): boolean;
  start?(mob: EntityMob): void;
  tick?(mob: EntityMob): void;
  stop?(mob: EntityMob): void;
  flags?: ('move' | 'look' | 'jump' | 'target')[];
}

/** What a script goal gets: the things goals usually do. */
interface EntityMob {
  /** The real mob, for anything not listed here. */
  readonly entity: any;
  readonly x: number;
  readonly y: number;
  readonly z: number;
  /** Ticks it has existed. */
  readonly age: number;
  readonly health: number;
  /** The id of its entity type. */
  readonly type: string;
  target: any;
  distanceTo(entity: any): number;
  canSee(entity: any): boolean;
  lookAt(entity: any): void;
  moveTo(x: number, y: number, z: number, speed?: number): boolean;
  moveToEntity(entity: any, speed?: number): boolean;
  stopMoving(): void;
  isMoving(): boolean;
  attack(entity: any): boolean;
  randomInt(bound: number): number;
  random(): number;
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
  /** Whether this build supports a ModJS feature (see `features()` for the ids). An unknown id is an error naming the nearest ids. */
  supports(id: string): boolean;
  /** Every ModJS feature as seen from this build; `note` is empty unless the loader or version differs. */
  features(): { id: string; supported: boolean; note: string }[];
};

declare const SECOND: 1000;
declare const MINUTE: 60000;
declare const HOUR: 3600000;

/** Item unification (ore dictionary style): see the Unify pages of the wiki. */
declare const Unify: {
  /** Registers canonical items for materials. Startup scripts. */
  materials(options?: { materials?: string[]; kinds?: string[]; includeVanilla?: boolean; [key: string]: any }): void;
  fluid(tag: string, options?: object): void;
  ores(options?: object): void;
  autoFluids(enabled: boolean): void;
  /** Colors of generated sprites: { tin: 0xC9D3D9 }. */
  colors(colors: { [material: string]: number }): void;
  /** Who wins when no ModJS item exists: mod ids in order. */
  prefer(mods: string[] | string): void;
  /** Picks the canonical item of a tag, e.g. { canonical: 'thermal:lead_ingot' }. */
  group(tag: string, options?: { canonical?: string; [key: string]: any }): void;
  /** Unifies every c:<kind>/* tag, or only some kinds. */
  auto(categories?: string | string[]): void;
  skipRecipes(filter: object): void;
  skipItems(items: string[]): void;
  /** 'canonical' (default) or 'tag': whether recipe inputs become the tag. */
  inputs(mode: 'canonical' | 'tag'): void;
  swapInventories(enabled: boolean): void;
  convertRecipes(enabled: boolean): void;
};

/** Color parsing and manipulation helper. */
declare const Color: {
  /** Parses #RGB, #RRGGBB, #AARRGGBB, 0xRRGGBB, named color, or integer into packed ARGB. */
  of(value: string | number): number;
  rgb(r: number, g: number, b: number): number;
  argb(a: number, r: number, g: number, b: number): number;
  withAlpha(value: string | number, alpha: number): number;
  hex(value: string | number): string;
  hexAlpha(value: string | number): string;
  lerp(from: string | number, to: string | number, t: number): number;
};

/** Fluid descriptor helper for recipes and data packs. */
declare const Fluid: {
  of(id: string, amount?: number): { fluid: string; amount: number };
  bucket(id: string): { fluid: string; amount: number };
  tag(tagId: string, amount: number): { tag: string; amount: number };
};

interface BlockStateMatcher {
  isAny(): boolean;
  isNone(): boolean;
  blockId(): string | null;
  tag(): string | null;
  properties(): Record<string, string>;
  test(id: string, props?: Record<string, string>): boolean;
  toString(): string;
}

/** Block-state predicate helper for matching block IDs, state properties, and tags. */
declare const BlockStatePredicate: {
  of(spec: string): BlockStateMatcher;
  any(): BlockStateMatcher;
  none(): BlockStateMatcher;
};

declare const RecipeViewerEvents: {
  hideItems(handler: (event: { hide(...items: string[]): void }) => void): void;
  hideCategories(handler: (event: { hide(...categories: string[]): void }) => void): void;
  hideRecipes(handler: (event: { hide(categoryId: string, ...recipeIds: string[]): void }) => void): void;
  addInformation(handler: (event: { add(items: string, ...paragraphs: string[]): void }) => void): void;
  groupItems(handler: (event: { group(name: string, items: string | string[], options?: { icon?: string }): void }) => void): void;
};
