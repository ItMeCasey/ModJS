package com.itmecasey.modjs.advancement;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.format.DataFolders;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdvancementEventTest {
    @AfterEach
    void reset() {
        DataFolders.usePlural(false);
    }

    private static JsonObject spec(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    @Test
    void buildsDisplayCriteriaAndRewards() {
        JsonObject out = AdvancementEventJS.build(spec("""
            { "parent": "mypack:story/root", "icon": "minecraft:ruby", "title": "Ruby!", "description": "Find a ruby", "frame": "goal",
              "toast": false, "criteria": { "got": "minecraft:inventory_changed", "hand": "impossible", "full": { "trigger": "minecraft:tick" } },
              "rewards": { "experience": 50, "recipes": "mypack:ruby_block", "loot": ["mypack:gift"] } }"""));
        assertEquals("mypack:story/root", out.get("parent").getAsString());
        JsonObject display = out.getAsJsonObject("display");
        assertEquals("minecraft:ruby", display.getAsJsonObject("icon").get("id").getAsString());
        assertEquals("Ruby!", display.getAsJsonObject("title").get("text").getAsString());
        assertEquals("goal", display.get("frame").getAsString());
        assertFalse(display.get("show_toast").getAsBoolean());
        JsonObject criteria = out.getAsJsonObject("criteria");
        assertEquals("minecraft:inventory_changed", criteria.getAsJsonObject("got").get("trigger").getAsString());
        assertEquals("minecraft:impossible", criteria.getAsJsonObject("hand").get("trigger").getAsString());
        assertEquals("minecraft:tick", criteria.getAsJsonObject("full").get("trigger").getAsString());
        assertEquals(50, out.getAsJsonObject("rewards").get("experience").getAsInt());
        assertEquals("mypack:ruby_block", out.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString());
        assertEquals("mypack:gift", out.getAsJsonObject("rewards").getAsJsonArray("loot").get(0).getAsString());
    }

    @Test
    void oldMinecraftVersionsUseTheItemKeyAndPluralFolder() {
        DataFolders.usePlural(true);
        JsonObject out = AdvancementEventJS.build(spec("{ \"parent\": \"a:b\", \"icon\": \"minecraft:apple\", \"title\": \"A\", \"criteria\": { \"c\": \"impossible\" } }"));
        assertEquals("minecraft:apple", out.getAsJsonObject("display").getAsJsonObject("icon").get("item").getAsString());
        assertEquals("advancements", DataFolders.advancement());
    }

    @Test
    void anAdvancementWithoutADisplayIsAHelper() {
        JsonObject out = AdvancementEventJS.build(spec("{ \"criteria\": { \"c\": \"impossible\" } }"));
        assertFalse(out.has("display"));
        assertTrue(out.has("criteria"));
    }

    @Test
    void aDisplayedRootNeedsABackground() {
        assertThrows(RuntimeException.class, () -> AdvancementEventJS.build(spec("{ \"icon\": \"a:b\", \"title\": \"x\", \"criteria\": { \"c\": \"impossible\" } }")));
        JsonObject out = AdvancementEventJS.build(spec("{ \"icon\": \"a:b\", \"title\": \"x\", \"background\": \"a:gui/bg\", \"criteria\": { \"c\": \"impossible\" } }"));
        assertEquals("a:gui/bg", out.getAsJsonObject("display").get("background").getAsString());
    }

    @Test
    void mistakesAreReported() {
        assertThrows(RuntimeException.class, () -> AdvancementEventJS.build(spec("{ \"icon\": \"minecraft:apple\", \"criteria\": { \"c\": \"impossible\" } }")));
        assertThrows(RuntimeException.class, () -> AdvancementEventJS.build(spec("{ \"icon\": \"a:b\", \"title\": \"x\" }")));
        assertThrows(RuntimeException.class, () -> AdvancementEventJS.build(spec("{ \"icon\": \"a:b\", \"title\": \"x\", \"frame\": \"huge\", \"criteria\": { \"c\": \"impossible\" } }")));
    }
}
