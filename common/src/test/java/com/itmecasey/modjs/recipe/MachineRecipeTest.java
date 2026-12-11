package com.itmecasey.modjs.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.data.DataBuilder;
import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.format.ModernFormat;
import com.itmecasey.modjs.format.VersionFormat;
import com.itmecasey.modjs.pack.GeneratedData;
import com.itmecasey.modjs.recipe.MachineMatcher.Entry;
import com.itmecasey.modjs.recipe.MachineMatcher.Stack;
import com.itmecasey.modjs.registry.RegistryManager;
import com.itmecasey.modjs.script.ModJSContextFactory;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mozilla.javascript.NativeArray;
import org.mozilla.javascript.Scriptable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MachineRecipeTest {
    @TempDir
    Path root;

    private static final MachineMatcher.TagResolver TAGS = MachineMatcher.TagResolver.of(Map.of(
        "minecraft:logs", Set.of("minecraft:oak_log", "minecraft:birch_log"),
        "c:cobblestones", Set.of("minecraft:cobblestone", "minecraft:mossy_cobblestone")));

    private static final String CRUSH = """
        {"type":"modjs:crushing","ingredients":[{"item":"minecraft:cobblestone","count":2},{"tag":"minecraft:logs"}],"results":[{"id":"minecraft:gravel","count":2},{"id":"minecraft:flint","chance":0.5}],"time":100,"data":{"keep":"minecraft:cobblestone"}}""";

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        VersionFormat.use(new ModernFormat());
        for (ScriptType type : ScriptType.values()) {
            EventGroups.clear(type);
        }
        ScriptManager.of(ScriptType.STARTUP).reload();
        ScriptManager.of(ScriptType.SERVER).reload();
        RecipeChanges.reset();
    }

    @AfterEach
    void tearDown() {
        for (ScriptType type : ScriptType.values()) {
            EventGroups.clear(type);
        }
        RegistryManager.collect();
        MachineRecipeScripts.setSource(null);
        RecipeChanges.reset();
    }

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private static MachineRecipe recipe(String text) {
        return MachineRecipe.parse("modjs:crushing", json(text), 0, 0);
    }

    private static void register(String types) {
        ScriptManager.of(ScriptType.STARTUP).eval("StartupEvents.registry('recipe_type', event => { " + types + " });", "types.js");
        RegistryManager.collect();
        assertEquals(List.of(), ScriptManager.of(ScriptType.STARTUP).errors());
    }

    // -- the builder ------------------------------------------------------------------------------------------------------

    @Test
    void aTypeIsRegisteredWithItsLimitsAndDefaultNamespace() {
        register("event.create('crushing').maxInputs(3).maxOutputs(2); event.create('mypack:washing');");
        var crushing = RegistryManager.recipeType("modjs:crushing");
        assertNotNull(crushing);
        assertEquals(3, crushing.maxInputs());
        assertEquals(2, crushing.maxOutputs());
        var washing = RegistryManager.recipeType("mypack:washing");
        assertNotNull(washing);
        assertEquals(0, washing.maxInputs());
        assertEquals(0, washing.maxOutputs());
        assertEquals(2, RegistryManager.recipeTypes().size());
    }

    @Test
    void builderRejectsBadLimitsIdsAndDuplicates() {
        ScriptManager.of(ScriptType.STARTUP).eval("StartupEvents.registry('recipe_type', event => {"
            + " try { event.create('a').maxInputs(0); } catch (e) { global.e1 = String(e); }"
            + " try { event.create('b').maxOutputs(300); } catch (e) { global.e2 = String(e); }"
            + " try { event.create('Bad Id'); } catch (e) { global.e3 = String(e); }"
            + " try { event.create('minecraft:smelting'); } catch (e) { global.e4 = String(e); }"
            + " event.create('dup'); try { event.create('dup'); } catch (e) { global.e5 = String(e); }"
            + " });", "bad.js");
        RegistryManager.collect();
        Object joined = ScriptManager.of(ScriptType.STARTUP).eval("[global.e1, global.e2, global.e3, global.e4, global.e5].join('|')", "read.js");
        String[] errors = String.valueOf(joined).split("\\|");
        assertTrue(errors[0].contains("maxInputs") && errors[0].contains("1 to 256"), errors[0]);
        assertTrue(errors[1].contains("maxOutputs"), errors[1]);
        assertTrue(errors[2].contains("Invalid recipe type id"), errors[2]);
        assertTrue(errors[3].contains("reserved"), errors[3]);
        assertTrue(errors[4].contains("Duplicate recipe type id"), errors[4]);
    }

    // -- JSON into the plain data model -----------------------------------------------------------------------------------

    @Test
    void jsonParsesIntoIngredientsResultsTimeAndData() {
        MachineRecipe parsed = recipe("""
            {"type":"modjs:crushing","ingredients":[{"item":"minecraft:cobblestone","count":2},{"tag":"minecraft:logs"},"minecraft:stick*3","#c:ores","dirt"],
             "results":[{"id":"minecraft:gravel","count":2},{"id":"minecraft:flint","chance":0.25},"minecraft:sand*4"],
             "time":100,"data":{"xp":1.5,"nested":{"a":[1,2]}}}""");
        assertEquals(5, parsed.ingredients().size());
        assertEquals(new MachineRecipe.Input("minecraft:cobblestone", null, 2), parsed.ingredients().get(0));
        assertEquals(new MachineRecipe.Input(null, "minecraft:logs", 1), parsed.ingredients().get(1));
        assertEquals(new MachineRecipe.Input("minecraft:stick", null, 3), parsed.ingredients().get(2));
        assertEquals(new MachineRecipe.Input(null, "c:ores", 1), parsed.ingredients().get(3));
        assertEquals(new MachineRecipe.Input("minecraft:dirt", null, 1), parsed.ingredients().get(4));
        assertEquals("#minecraft:logs", parsed.ingredients().get(1).token());
        assertEquals(new MachineRecipe.Output("minecraft:gravel", 2, 1.0), parsed.results().get(0));
        assertEquals(new MachineRecipe.Output("minecraft:flint", 1, 0.25), parsed.results().get(1));
        assertEquals(new MachineRecipe.Output("minecraft:sand", 4, 1.0), parsed.results().get(2));
        assertEquals(100, parsed.time());
        assertEquals(1.5, parsed.data().get("xp").getAsDouble());
        assertEquals(2, parsed.data().getAsJsonObject("nested").getAsJsonArray("a").get(1).getAsInt());
    }

    @Test
    void timeAndResultsAndDataAreOptional() {
        MachineRecipe parsed = recipe("{\"ingredients\":[{\"item\":\"minecraft:coal\"}]}");
        assertEquals(0, parsed.time());
        assertEquals(List.of(), parsed.results());
        assertEquals(0, parsed.data().size());
    }

    @Test
    void aTagWithAHashIsAccepted() {
        assertEquals("c:ores", recipe("{\"ingredients\":[{\"tag\":\"#c:ores\"}]}").ingredients().get(0).tag());
    }

    @Test
    void jsonRoundTripsThroughTheCanonicalForm() {
        MachineRecipe parsed = recipe("""
            {"ingredients":["minecraft:stick*3","#minecraft:logs"],"results":[{"id":"minecraft:flint","chance":0.5,"count":2}],"time":7,"data":{"k":"v"}}""");
        JsonObject out = parsed.toJson();
        assertEquals("modjs:crushing", out.get("type").getAsString());
        assertEquals(3, out.getAsJsonArray("ingredients").get(0).getAsJsonObject().get("count").getAsInt());
        assertEquals("minecraft:logs", out.getAsJsonArray("ingredients").get(1).getAsJsonObject().get("tag").getAsString());
        assertEquals(parsed, MachineRecipe.parse("modjs:crushing", out, 0, 0));
        assertFalse(recipe("{\"ingredients\":[\"minecraft:stick\"]}").toJson().has("data"));
    }

    private static String problem(String text) {
        return assertThrows(IllegalArgumentException.class, () -> recipe(text)).getMessage();
    }

    @Test
    void invalidRecipesSayWhatIsWrong() {
        assertTrue(problem("{}").contains("'ingredients'"));
        assertTrue(problem("{\"ingredients\":[]}").contains("at least one"));
        assertTrue(problem("{\"ingredients\":\"minecraft:stick\"}").contains("'ingredients'"));
        assertTrue(problem("{\"ingredients\":[{\"item\":\"a:b\",\"tag\":\"c:d\"}]}").contains("exactly one"));
        assertTrue(problem("{\"ingredients\":[{\"count\":2}]}").contains("exactly one"));
        assertTrue(problem("{\"ingredients\":[{\"item\":\"minecraft:stick\",\"count\":0}]}").contains("at least 1"));
        assertTrue(problem("{\"ingredients\":[{\"item\":\"minecraft:stick\",\"count\":1.5}]}").contains("whole number"));
        assertTrue(problem("{\"ingredients\":[{\"item\":\"minecraft:stick\",\"count\":\"2\"}]}").contains("must be a number"));
        assertTrue(problem("{\"ingredients\":[{\"item\":\"Bad Id\"}]}").contains("Invalid"));
        assertTrue(problem("{\"ingredients\":[\"minecraft:stick*x\"]}").contains("bad count"));
        assertTrue(problem("{\"ingredients\":[5]}").contains("ingredients[0]"));
        assertTrue(problem("{\"ingredients\":[\"minecraft:stick\"],\"results\":{}}").contains("'results' must be a list"));
        assertTrue(problem("{\"ingredients\":[\"minecraft:stick\"],\"results\":[{\"count\":2}]}").contains("results[0] needs an 'id'"));
        assertTrue(problem("{\"ingredients\":[\"minecraft:stick\"],\"results\":[{\"id\":\"minecraft:dirt\",\"chance\":1.5}]}").contains("0 to 1"));
        assertTrue(problem("{\"ingredients\":[\"minecraft:stick\"],\"results\":[{\"id\":\"minecraft:dirt\",\"chance\":-0.1}]}").contains("0 to 1"));
        assertTrue(problem("{\"ingredients\":[\"minecraft:stick\"],\"results\":[{\"id\":\"minecraft:dirt\",\"chance\":\"half\"}]}").contains("chance"));
        assertTrue(problem("{\"ingredients\":[\"minecraft:stick\"],\"time\":-1}").contains("at least 0"));
        assertTrue(problem("{\"ingredients\":[\"minecraft:stick\"],\"time\":\"soon\"}").contains("'time'"));
        assertTrue(problem("{\"ingredients\":[\"minecraft:stick\"],\"data\":[1]}").contains("'data' must be an object"));
    }

    @Test
    void theTypeLimitsAreEnforced() {
        String three = "{\"ingredients\":[\"minecraft:a\",\"minecraft:b\",\"minecraft:c\"],\"results\":[\"minecraft:x\",\"minecraft:y\"]}";
        assertEquals(3, MachineRecipe.parse("t:t", json(three), 3, 2).ingredients().size());
        assertTrue(assertThrows(IllegalArgumentException.class, () -> MachineRecipe.parse("t:t", json(three), 2, 2)).getMessage().contains("at most 2 ingredients"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> MachineRecipe.parse("t:t", json(three), 3, 1)).getMessage().contains("at most 1 results"));
    }

    // -- matching ---------------------------------------------------------------------------------------------------------

    private static List<Stack> stacks(String... items) {
        return java.util.Arrays.stream(items).map(MachineMatcher::parseStack).toList();
    }

    private static boolean fits(String recipe, String... items) {
        return MachineMatcher.matches(recipe(recipe), stacks(items), TAGS);
    }

    @Test
    void anItemIngredientNeedsEnoughOfThatItem() {
        String stone = "{\"ingredients\":[{\"item\":\"minecraft:cobblestone\",\"count\":3}]}";
        assertTrue(fits(stone, "minecraft:cobblestone*3"));
        assertTrue(fits(stone, "minecraft:cobblestone*64"));
        assertFalse(fits(stone, "minecraft:cobblestone*2"));
        assertFalse(fits(stone, "minecraft:stone*3"));
        assertFalse(fits(stone));
    }

    @Test
    void stacksOfTheSameItemAreAddedTogether() {
        assertTrue(fits("{\"ingredients\":[{\"item\":\"minecraft:cobblestone\",\"count\":5}]}", "minecraft:cobblestone*2", "minecraft:cobblestone*3"));
    }

    @Test
    void extraItemsDoNotMatter() {
        assertTrue(fits("{\"ingredients\":[\"minecraft:cobblestone\"]}", "minecraft:dirt*8", "minecraft:cobblestone", "minecraft:stick"));
    }

    @Test
    void everyIngredientMustBeCovered() {
        String two = "{\"ingredients\":[\"minecraft:cobblestone\",\"minecraft:coal*2\"]}";
        assertTrue(fits(two, "minecraft:coal*2", "minecraft:cobblestone"));
        assertFalse(fits(two, "minecraft:cobblestone"));
        assertFalse(fits(two, "minecraft:coal*2"));
        assertFalse(fits(two, "minecraft:coal", "minecraft:cobblestone"));
    }

    @Test
    void tagsMatchAnyMemberAndCountsAddUpAcrossMembers() {
        String logs = "{\"ingredients\":[{\"tag\":\"minecraft:logs\",\"count\":3}]}";
        assertTrue(fits(logs, "minecraft:oak_log*3"));
        assertTrue(fits(logs, "minecraft:oak_log*2", "minecraft:birch_log"));
        assertFalse(fits(logs, "minecraft:oak_log*2", "minecraft:stone"));
        assertFalse(fits(logs, "minecraft:spruce_log*3"));
        assertFalse(MachineMatcher.matches(recipe(logs), stacks("minecraft:oak_log*3"), MachineMatcher.TagResolver.NONE));
    }

    @Test
    void oneItemIsNeverCountedForTwoIngredients() {
        String both = "{\"ingredients\":[{\"item\":\"minecraft:cobblestone\"},{\"tag\":\"c:cobblestones\"}]}";
        assertFalse(fits(both, "minecraft:cobblestone"));
        assertTrue(fits(both, "minecraft:cobblestone*2"));
        assertTrue(fits(both, "minecraft:cobblestone", "minecraft:mossy_cobblestone"));
        // the tag ingredient has to take the mossy one so the plain cobblestone is left for the item ingredient
        assertTrue(fits("{\"ingredients\":[{\"tag\":\"c:cobblestones\"},{\"item\":\"minecraft:cobblestone\"}]}", "minecraft:cobblestone", "minecraft:mossy_cobblestone"));
    }

    @Test
    void emptyAndAirStacksAreIgnoredAndStackShorthandsParse() {
        assertEquals(new Stack("minecraft:cobblestone", 4), MachineMatcher.parseStack("minecraft:cobblestone*4"));
        assertEquals(new Stack("minecraft:cobblestone", 4), MachineMatcher.parseStack("4x cobblestone"));
        assertEquals(new Stack("minecraft:cobblestone", 1), MachineMatcher.parseStack(" cobblestone "));
        assertNull(MachineMatcher.parseStack(""));
        assertNull(MachineMatcher.parseStack(null));
        assertThrows(IllegalArgumentException.class, () -> MachineMatcher.parseStack("minecraft:stick*many"));
        assertEquals(List.of(new Stack("minecraft:stick", 3)), MachineMatcher.merge(List.of(new Stack("minecraft:stick", 1), new Stack("minecraft:air", 5),
            new Stack("minecraft:dirt", 0), new Stack("minecraft:stick", 2))));
        assertFalse(fits("{\"ingredients\":[\"minecraft:air\"]}", "minecraft:air"));
    }

    @Test
    void theFirstMatchByRecipeIdWins() {
        Entry b = new Entry("modjs:crushing/b", recipe("{\"ingredients\":[\"minecraft:cobblestone\"],\"results\":[\"minecraft:gravel\"]}"));
        Entry a = new Entry("modjs:crushing/a", recipe("{\"ingredients\":[\"minecraft:cobblestone\"],\"results\":[\"minecraft:flint\"]}"));
        Entry other = new Entry("modjs:crushing/c", recipe("{\"ingredients\":[\"minecraft:dirt\"]}"));
        assertEquals("modjs:crushing/a", MachineMatcher.find(List.of(b, other, a), stacks("minecraft:cobblestone"), TAGS).id());
        assertEquals("modjs:crushing/c", MachineMatcher.find(List.of(b, other, a), stacks("minecraft:dirt", "minecraft:sand"), TAGS).id());
        assertNull(MachineMatcher.find(List.of(b, other, a), stacks("minecraft:sand"), TAGS));
        assertNull(MachineMatcher.find(List.of(b, other, a), List.of(), TAGS));
    }

    // -- the script side --------------------------------------------------------------------------------------------------

    private void useRecipes(Entry... entries) {
        MachineRecipeScripts.setSource(new MachineRecipeScripts.Source() {
            @Override
            public List<Entry> recipes(String type) {
                return List.of(entries).stream().filter(e -> e.recipe().type().equals(type)).toList();
            }

            @Override
            public MachineMatcher.TagResolver tags() {
                return TAGS;
            }
        });
    }

    @Test
    void findRecipeReturnsAPlainScriptObjectAndNullWhenNothingFits() {
        register("event.create('crushing');");
        useRecipes(new Entry("modjs:crushing/gravel", recipe("""
            {"ingredients":[{"item":"minecraft:cobblestone","count":2},{"tag":"minecraft:logs"}],"results":[{"id":"minecraft:gravel","count":2,"chance":0.5}],"time":40,"data":{"xp":3,"list":[1,2]}}""")));
        Object items = ScriptManager.of(ScriptType.SERVER).eval("['minecraft:cobblestone*4', undefined, '', {id: 'minecraft:oak_log', count: 2}, 'minecraft:stick']", "items.js");
        Object none = ScriptManager.of(ScriptType.SERVER).eval("['minecraft:cobblestone*4']", "none.js");
        ModJSContextFactory.INSTANCE.call(cx -> {
            Scriptable found = (Scriptable) MachineRecipeScripts.find("modjs:crushing", items);
            assertNotNull(found);
            assertEquals("modjs:crushing/gravel", found.get("id", found));
            assertEquals("modjs:crushing", found.get("type", found));
            assertEquals(40.0, ((Number) found.get("time", found)).doubleValue());
            NativeArray ingredients = (NativeArray) found.get("ingredients", found);
            assertEquals(2, ingredients.getLength());
            Scriptable first = (Scriptable) ingredients.get(0, ingredients);
            assertEquals("minecraft:cobblestone", first.get("id", first));
            assertEquals(2.0, ((Number) first.get("count", first)).doubleValue());
            Scriptable second = (Scriptable) ingredients.get(1, ingredients);
            assertEquals("minecraft:logs", second.get("tag", second));
            assertEquals(Scriptable.NOT_FOUND, second.get("id", second));
            NativeArray results = (NativeArray) found.get("results", found);
            Scriptable gravel = (Scriptable) results.get(0, results);
            assertEquals("minecraft:gravel", gravel.get("id", gravel));
            assertEquals(0.5, ((Number) gravel.get("chance", gravel)).doubleValue());
            Scriptable data = (Scriptable) found.get("data", found);
            assertEquals(3.0, ((Number) data.get("xp", data)).doubleValue());
            assertTrue(data.get("list", data) instanceof NativeArray);
            assertNull(MachineRecipeScripts.find("modjs:crushing", none));
            assertNull(MachineRecipeScripts.find("crushing", none));
            return null;
        });
    }

    @Test
    void findRecipeAcceptsAPlainItemAndAShortTypeId() {
        register("event.create('crushing');");
        useRecipes(new Entry("modjs:crushing/a", recipe("{\"ingredients\":[\"minecraft:cobblestone\"]}")));
        Object item = ScriptManager.of(ScriptType.SERVER).eval("'minecraft:cobblestone'", "one.js");
        ModJSContextFactory.INSTANCE.call(cx -> {
            assertNotNull(MachineRecipeScripts.find("crushing", item));
            return null;
        });
    }

    @Test
    void recipesOfTypeIsARealScriptArrayInIdOrder() {
        register("event.create('crushing');");
        useRecipes(
            new Entry("modjs:crushing/b", recipe("{\"ingredients\":[\"minecraft:dirt\"]}")),
            new Entry("modjs:crushing/a", recipe("{\"ingredients\":[\"minecraft:cobblestone\"]}")));
        ModJSContextFactory.INSTANCE.call(cx -> {
            Object list = MachineRecipeScripts.recipesOfType("modjs:crushing");
            assertTrue(list instanceof NativeArray);
            NativeArray array = (NativeArray) list;
            assertEquals(2, array.getLength());
            Scriptable first = (Scriptable) array.get(0, array);
            assertEquals("modjs:crushing/a", first.get("id", first));
            return null;
        });
        ModJSContextFactory.INSTANCE.call(cx -> {
            NativeArray array = (NativeArray) MachineRecipeScripts.recipesOfType("crushing");
            assertEquals(2, array.getLength());
            return null;
        });
    }

    @Test
    void withoutARunningWorldRecipesOfTypeIsAnEmptyArrayAndFindIsNull() {
        register("event.create('crushing');");
        Object items = ScriptManager.of(ScriptType.SERVER).eval("['minecraft:dirt']", "x.js");
        ModJSContextFactory.INSTANCE.call(cx -> {
            assertEquals(0, ((NativeArray) MachineRecipeScripts.recipesOfType("modjs:crushing")).getLength());
            assertNull(MachineRecipeScripts.find("modjs:crushing", items));
            return null;
        });
    }

    @Test
    void anUnknownTypeIsAnError() {
        register("event.create('crushing');");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> MachineRecipeScripts.recipesOfType("modjs:nothing")).getMessage().contains("Unknown recipe type"));
        assertThrows(IllegalArgumentException.class, () -> MachineRecipeScripts.find(null, List.of()));
    }

    @Test
    void offeredItemsAcceptStringsObjectsAndASingleItem() {
        Object mixed = ScriptManager.of(ScriptType.SERVER).eval("['minecraft:stick*2', {id: 'dirt', count: 3}, {item: 'minecraft:coal'}, null]", "mixed.js");
        assertEquals(List.of(new Stack("minecraft:stick", 2), new Stack("minecraft:dirt", 3), new Stack("minecraft:coal", 1)), MachineRecipeScripts.parseOffered(mixed));
        assertEquals(List.of(new Stack("minecraft:stick", 1)), MachineRecipeScripts.parseOffered("minecraft:stick"));
        assertEquals(List.of(), MachineRecipeScripts.parseOffered(List.of()));
        Object bad = ScriptManager.of(ScriptType.SERVER).eval("[{nope: 1}]", "bad.js");
        assertThrows(IllegalArgumentException.class, () -> MachineRecipeScripts.parseOffered(bad));
    }

    // -- recipes from scripts, removal and replacement --------------------------------------------------------------------

    private GeneratedData buildServer(String source) throws IOException {
        Path file = root.resolve(ScriptType.SERVER.directory).resolve("recipes.js");
        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
        GeneratedData data = new GeneratedData();
        DataBuilder.buildServerData(data);
        return data;
    }

    @Test
    void customWithATypeAndABodyWritesARecipeNamedAfterItsFirstResult() throws IOException {
        register("event.create('crushing').maxInputs(2);");
        GeneratedData data = buildServer("""
            ServerEvents.recipes(event => {
              event.custom('modjs:crushing', { ingredients: [{ item: 'minecraft:cobblestone', count: 1 }], results: [{ id: 'minecraft:gravel', count: 2 }], time: 100, data: { a: 1 } });
              event.custom('modjs:crushing', { ingredients: ['minecraft:stone'], results: ['minecraft:cobblestone'] }).id('mypack:stone_crush');
            });
            """);
        byte[] bytes = data.get("modjs", "recipe/crushing/minecraft/gravel.json");
        assertNotNull(bytes);
        JsonObject written = json(new String(bytes, StandardCharsets.UTF_8));
        assertEquals("modjs:crushing", written.get("type").getAsString());
        assertEquals(100, written.get("time").getAsInt());
        assertNotNull(data.get("mypack", "recipe/stone_crush.json"));
        assertEquals(List.of(), ScriptManager.of(ScriptType.SERVER).errors());
    }

    @Test
    void customChecksRecipesOfRegisteredTypesWhereTheyAreWritten() throws IOException {
        register("event.create('crushing').maxInputs(1);");
        buildServer("""
            ServerEvents.recipes(event => {
              event.custom('modjs:crushing', { ingredients: ['minecraft:stone', 'minecraft:dirt'] });
            });
            """);
        List<String> errors = ScriptManager.of(ScriptType.SERVER).errors();
        assertTrue(errors.stream().anyMatch(e -> e.contains("at most 1 ingredients")), errors.toString());
    }

    @Test
    void customStillTakesOneObjectWithAType() throws IOException {
        register("event.create('crushing');");
        GeneratedData data = buildServer("""
            ServerEvents.recipes(event => {
              event.custom({ type: 'modjs:crushing', ingredients: ['minecraft:stone'], results: ['minecraft:gravel'] });
            });
            """);
        assertNotNull(data.get("modjs", "recipe/crushing/minecraft/gravel.json"));
    }

    private static RecipeFilter filter(String source) {
        return RecipeFilter.of(ScriptManager.of(ScriptType.SERVER).eval("(" + source + ")", "filter.js"));
    }

    @Test
    void removeByTypeOutputInputAndIdWorksOnRecipesOfTheType() {
        register("event.create('crushing');");
        JsonObject smelt = json("{\"type\":\"minecraft:smelting\",\"ingredient\":\"minecraft:cobblestone\",\"result\":{\"id\":\"minecraft:stone\"}}");
        for (String selector : new String[] {"{type: 'modjs:crushing'}", "{output: 'minecraft:flint'}", "{output: 'minecraft:gravel'}",
            "{input: 'minecraft:cobblestone', type: 'modjs:crushing'}", "{input: '#minecraft:logs'}", "{id: 'modjs:crushing/gravel'}", "'modjs:crushing/gravel'", "{mod: 'modjs'}"}) {
            RecipeChanges changes = new RecipeChanges();
            changes.remove(filter(selector));
            assertNull(changes.apply("modjs:crushing/gravel", json(CRUSH)), selector);
        }
        RecipeChanges byType = new RecipeChanges();
        byType.remove(filter("{type: 'modjs:crushing'}"));
        assertNotNull(byType.apply("minecraft:smelting/stone", smelt));
        assertNotNull(byType.apply("minecraft:other", json("{\"type\":\"modjs:washing\",\"ingredients\":[\"minecraft:dirt\"]}")));
    }

    @Test
    void replaceInputAndOutputKeepCountsChancesAndData() {
        register("event.create('crushing');");
        RecipeChanges changes = new RecipeChanges();
        changes.replaceInput(filter("{type: 'modjs:crushing'}"), "minecraft:cobblestone", "minecraft:andesite");
        changes.replaceInput(filter("{type: 'modjs:crushing'}"), "#minecraft:logs", "#minecraft:planks");
        changes.replaceOutput(filter("{type: 'modjs:crushing'}"), "minecraft:flint", "minecraft:sand");
        JsonObject out = changes.apply("modjs:crushing/gravel", json(CRUSH));
        assertEquals("minecraft:andesite", out.getAsJsonArray("ingredients").get(0).getAsJsonObject().get("item").getAsString());
        assertEquals(2, out.getAsJsonArray("ingredients").get(0).getAsJsonObject().get("count").getAsInt());
        assertEquals("minecraft:planks", out.getAsJsonArray("ingredients").get(1).getAsJsonObject().get("tag").getAsString());
        assertEquals("minecraft:sand", out.getAsJsonArray("results").get(1).getAsJsonObject().get("id").getAsString());
        assertEquals(0.5, out.getAsJsonArray("results").get(1).getAsJsonObject().get("chance").getAsDouble());
        assertEquals("minecraft:gravel", out.getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString());
        assertEquals("minecraft:cobblestone", out.getAsJsonObject("data").get("keep").getAsString());
        assertEquals(2, MachineRecipe.parse("modjs:crushing", out, 0, 0).ingredients().get(0).count());
    }

    @Test
    void resultIdReadsTheFirstResultOnlyForRegisteredTypes() {
        register("event.create('crushing');");
        assertEquals("minecraft:gravel", RecipeFilter.resultId(json(CRUSH)));
        assertNull(RecipeFilter.resultId(json("{\"type\":\"other:thing\",\"results\":[{\"id\":\"minecraft:gravel\"}]}")));
    }
}
