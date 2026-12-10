package com.itmecasey.modjs.advancement;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.itmecasey.modjs.event.EventJS;
import com.itmecasey.modjs.format.DataFolders;
import com.itmecasey.modjs.json.JsonUtil;
import com.itmecasey.modjs.pack.GeneratedData;
import org.mozilla.javascript.Context;

/**
 * {@code ServerEvents.advancements}: adds advancements to the game's data. {@code event.add('mypack:story/ruby', { ... })} builds the
 * JSON for the running Minecraft version; {@code event.addJson(id, json)} writes JSON as it is.
 */
public final class AdvancementEventJS extends EventJS {
    private final GeneratedData data;

    public AdvancementEventJS(GeneratedData data) {
        this.data = data;
    }

    private static String[] split(String id) {
        int colon = id.indexOf(':');
        if (colon <= 0 || colon == id.length() - 1) {
            throw Context.reportRuntimeError("Expected 'namespace:path', got '" + id + "'");
        }
        return new String[] {id.substring(0, colon), id.substring(colon + 1)};
    }

    /** Writes advancement JSON as it is. */
    public void addJson(String id, Object json) {
        String[] parts = split(id);
        if (!(JsonUtil.toJson(json) instanceof JsonObject)) {
            throw Context.reportRuntimeError("Advancement JSON must be an object");
        }
        data.putJson(parts[0], DataFolders.advancement() + "/" + parts[1], JsonUtil.toJson(json));
    }

    /**
     * Adds an advancement. Fields: {@code parent}, {@code icon} (an item id), {@code title} and {@code description} (text or a JSON text
     * component), {@code frame} ({@code task}, {@code goal} or {@code challenge}), {@code background}, {@code toast}, {@code announce},
     * {@code hidden}, {@code criteria} ({@code name: 'minecraft:trigger'} or {@code name: { trigger, conditions }}), {@code requirements}
     * (a list of lists of criterion names) and {@code rewards} ({@code experience}, {@code recipes}, {@code loot}, {@code function}).
     * Leave out {@code icon} and {@code title} for a hidden helper advancement with no display.
     */
    public void add(String id, Object spec) {
        String[] parts = split(id);
        data.putJson(parts[0], DataFolders.advancement() + "/" + parts[1], build(JsonUtil.toJson(spec)));
    }

    /** Builds advancement JSON for {@code add}; public for tests. */
    public static JsonObject build(JsonElement specElement) {
        if (!(specElement instanceof JsonObject spec)) {
            throw Context.reportRuntimeError("An advancement needs an object with at least 'criteria'");
        }
        JsonObject out = new JsonObject();
        if (spec.has("parent")) {
            out.add("parent", spec.get("parent"));
        }
        if (spec.has("icon") || spec.has("title")) {
            JsonObject display = new JsonObject();
            if (!spec.has("icon") || !spec.has("title")) {
                throw Context.reportRuntimeError("An advancement with a display needs both 'icon' and 'title'");
            }
            JsonObject icon = new JsonObject();
            JsonElement iconSpec = spec.get("icon");
            if (iconSpec.isJsonObject()) {
                icon = iconSpec.getAsJsonObject().deepCopy();
            } else {
                icon.addProperty(DataFolders.iconItemKey(), iconSpec.getAsString());
            }
            if (!spec.has("parent") && !spec.has("background")) {
                throw Context.reportRuntimeError("An advancement with a display and no 'parent' is a tab of its own and needs a 'background' texture "
                    + "('minecraft:gui/advancements/backgrounds/stone' on Minecraft 26.1 and newer, 'minecraft:textures/gui/advancements/backgrounds/stone.png' before); "
                    + "give it a 'parent' to put it in an existing tab");
            }
            display.add("icon", icon);
            display.add("title", text(spec.get("title")));
            display.add("description", text(spec.has("description") ? spec.get("description") : new JsonPrimitive("")));
            if (spec.has("frame")) {
                String frame = spec.get("frame").getAsString();
                if (!frame.equals("task") && !frame.equals("goal") && !frame.equals("challenge")) {
                    throw Context.reportRuntimeError("frame must be task, goal or challenge, got '" + frame + "'");
                }
                display.addProperty("frame", frame);
            }
            if (spec.has("background")) {
                display.add("background", spec.get("background"));
            }
            if (spec.has("toast")) {
                display.add("show_toast", spec.get("toast"));
            }
            if (spec.has("announce")) {
                display.add("announce_to_chat", spec.get("announce"));
            }
            if (spec.has("hidden")) {
                display.add("hidden", spec.get("hidden"));
            }
            out.add("display", display);
        }
        if (!spec.has("criteria") || !spec.get("criteria").isJsonObject() || spec.getAsJsonObject("criteria").size() == 0) {
            throw Context.reportRuntimeError("An advancement needs 'criteria' with at least one entry, for example { got_it: 'minecraft:impossible' }");
        }
        JsonObject criteria = new JsonObject();
        for (var entry : spec.getAsJsonObject("criteria").entrySet()) {
            JsonElement value = entry.getValue();
            if (value.isJsonPrimitive()) {
                JsonObject criterion = new JsonObject();
                String trigger = value.getAsString();
                criterion.addProperty("trigger", trigger.contains(":") ? trigger : "minecraft:" + trigger);
                criteria.add(entry.getKey(), criterion);
            } else {
                criteria.add(entry.getKey(), value);
            }
        }
        out.add("criteria", criteria);
        if (spec.has("requirements")) {
            out.add("requirements", spec.get("requirements"));
        }
        if (spec.has("rewards")) {
            JsonObject rewards = new JsonObject();
            JsonObject in = spec.getAsJsonObject("rewards");
            if (in.has("experience")) {
                rewards.add("experience", in.get("experience"));
            }
            for (String key : new String[] {"recipes", "loot"}) {
                if (in.has(key)) {
                    rewards.add(key, in.get(key).isJsonArray() ? in.get(key) : array(in.get(key)));
                }
            }
            if (in.has("function")) {
                rewards.add("function", in.get("function"));
            }
            out.add("rewards", rewards);
        }
        return out;
    }

    private static JsonArray array(JsonElement single) {
        JsonArray array = new JsonArray();
        array.add(single);
        return array;
    }

    private static JsonElement text(JsonElement value) {
        if (value.isJsonPrimitive()) {
            JsonObject component = new JsonObject();
            component.addProperty("text", value.getAsString());
            return component;
        }
        return value;
    }
}
