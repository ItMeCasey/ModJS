package com.itmecasey.modjs.model;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedrockModelTest {
    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    // the pig body and a zombie-like head: the numbers the game's own pig model has
    private static final String PIG = """
        { "format_version": "1.12.0", "minecraft:geometry": [ { "description": { "identifier": "geometry.pig", "texture_width": 64, "texture_height": 32 },
          "bones": [
            { "name": "root", "pivot": [0, 0, 0] },
            { "name": "body", "parent": "root", "pivot": [0, 13, 2], "rotation": [90, 0, 0],
              "cubes": [ { "origin": [-5, 7, -5], "size": [10, 16, 8], "uv": [28, 8] } ] },
            { "name": "head", "parent": "root", "pivot": [0, 12, -6],
              "cubes": [ { "origin": [-4, 8, -14], "size": [8, 8, 8], "uv": [0, 0], "mirror": true, "inflate": 0.25 },
                         { "origin": [-2, 9, -15], "size": [4, 3, 1], "uv": [16, 16], "pivot": [0, 10, -14], "rotation": [0, 45, 0] } ] },
            { "name": "leg", "parent": "body", "pivot": [3, 6, 7], "cubes": [ { "origin": [1, 0, 5], "size": [4, 6, 4], "uv": [0, 16] } ] }
          ] } ] }""";

    @Test
    void convertsToTheGamesCoordinates() {
        BedrockGeometry.Model model = BedrockGeometry.convert(BedrockGeometry.parse(json(PIG), null));
        assertEquals("geometry.pig", model.identifier());
        assertEquals(64, model.textureWidth());
        assertEquals(32, model.textureHeight());
        assertEquals(1, model.roots().size());
        BedrockGeometry.Part root = model.roots().get(0);
        assertEquals(0f, root.x);
        assertEquals(24f, root.y, "a root bone at the feet sits at y = 24 in the game's downward numbering");

        BedrockGeometry.Part body = root.children.get(0);
        assertEquals("body", body.name);
        // the game's pig: offset (0, 11, 2) from the model's feet-high origin, turned a quarter turn about X, box (-5, -10, -7, 10, 16, 8)
        assertEquals(0f, body.x);
        assertEquals(-13f, body.y, 1e-4, "relative to the root bone at y = 24: 24 - 13 = 11, the game's own pig body offset");
        assertEquals(11f, root.y + body.y, 1e-4);
        assertEquals(2f, body.z);
        assertEquals(Math.PI / 2, body.xRot, 1e-6);
        BedrockGeometry.Box box = body.boxes.get(0);
        assertEquals(-5f, box.x());
        assertEquals(-10f, box.y());
        assertEquals(-7f, box.z());
        assertEquals(10f, box.width());
        assertEquals(16f, box.height());
        assertEquals(8f, box.depth());
        assertEquals(28, box.u());
        assertEquals(8, box.v());

        BedrockGeometry.Part head = root.children.get(1);
        BedrockGeometry.Box skull = head.boxes.get(0);
        assertEquals(-4f, skull.x());
        assertEquals(-4f, skull.y(), "12 - 8 - 8");
        assertEquals(-8f, skull.z());
        assertTrue(skull.mirror());
        assertEquals(0.25f, skull.inflate());
        // a box that is rotated on its own becomes a child part around its own pivot
        assertEquals(1, head.children.size());
        BedrockGeometry.Part nose = head.children.get(0);
        assertEquals("head__box0", nose.name);
        assertEquals(Math.toRadians(45), nose.yRot, 1e-6);
        assertEquals(0f, nose.x);
        assertEquals(2f, nose.y, "12 - 10");
        assertEquals(-8f, nose.z, "-14 - (-6)");
        assertEquals(-2f, nose.boxes.get(0).x());

        // a child bone is placed relative to its parent's pivot
        BedrockGeometry.Part leg = body.children.get(0);
        assertEquals(3f, leg.x);
        assertEquals(7f, leg.y, "13 - 6");
        assertEquals(5f, leg.z, "7 - 2");
        assertEquals(java.util.List.of("root", "body", "leg"), model.paths().get("leg"));
    }

    @Test
    void theOlderFormatAndANamedGeometryWork() {
        JsonObject old = json("""
            { "format_version": "1.8.0", "geometry.a": { "texturewidth": 32, "textureheight": 16, "bones": [ { "name": "b", "pivot": [0, 0, 0], "cubes": [ { "origin": [0,0,0], "size": [1,1,1], "uv": [0,0] } ] } ] },
              "geometry.b": { "bones": [ { "name": "c", "pivot": [0, 0, 0] } ] } }""");
        assertEquals(32, BedrockGeometry.parse(old, null).textureWidth());
        assertEquals("geometry.b", BedrockGeometry.parse(old, "geometry.b").identifier());
        assertThrows(IllegalArgumentException.class, () -> BedrockGeometry.parse(old, "geometry.zzz"));
    }

    @Test
    void mistakesAreExplained() {
        JsonObject perFace = json("""
            { "minecraft:geometry": [ { "description": { "identifier": "geometry.x" }, "bones": [ { "name": "b", "cubes": [ { "origin": [0,0,0], "size": [1,1,1],
              "uv": { "north": { "uv": [0, 0], "uv_size": [1, 1] } } } ] } ] } ] }""");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> BedrockGeometry.parse(perFace, null)).getMessage().contains("Box UV"));
        assertThrows(IllegalArgumentException.class, () -> BedrockGeometry.parse(json("{}"), null));
        JsonObject missingParent = json("{ \"minecraft:geometry\": [ { \"description\": { \"identifier\": \"geometry.x\" }, \"bones\": [ { \"name\": \"b\", \"parent\": \"nope\" } ] } ] }");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> BedrockGeometry.convert(BedrockGeometry.parse(missingParent, null))).getMessage().contains("nope"));
        JsonObject twice = json("{ \"minecraft:geometry\": [ { \"description\": { \"identifier\": \"geometry.x\" }, \"bones\": [ { \"name\": \"b\" }, { \"name\": \"b\" } ] } ] }");
        assertThrows(IllegalArgumentException.class, () -> BedrockGeometry.convert(BedrockGeometry.parse(twice, null)));
    }

    private static final String ANIMATIONS = """
        { "format_version": "1.8.0", "animations": {
          "animation.golem.idle": { "loop": true, "animation_length": 2.0, "bones": { "head": { "rotation": { "0.0": [0, 0, 0], "1.0": [0, 10, 0], "2.0": [0, 0, 0] } } } },
          "animation.golem.walk": { "loop": true, "animation_length": 1.0, "bones": {
              "leg": { "rotation": { "0.0": [-30, 0, 0], "0.5": [30, 0, 0], "1.0": [-30, 0, 0] }, "position": [0, 1, 0] },
              "head": { "rotation": [0, 20, 0], "scale": 2 } } },
          "animation.golem.attack": { "animation_length": 0.5, "bones": { "arm": { "rotation": { "0.0": [0, 0, 0], "0.25": { "pre": [-80, 0, 0], "post": [-60, 0, 0] }, "0.5": [0, 0, 0] } } } },
          "animation.golem.smooth": { "loop": "hold_on_last_frame", "bones": { "b": { "rotation": { "0": [0, 0, 0], "1": { "post": [10, 0, 0], "lerp_mode": "catmullrom" }, "2": [0, 0, 0] } } } }
        } }""";

    @Test
    void sampledKeyframesBlendAndLoop() {
        Map<String, BedrockAnimation.Clip> clips = BedrockAnimation.parse(json(ANIMATIONS));
        assertEquals(4, clips.size());
        BedrockAnimation.Clip idle = clips.get("animation.golem.idle");
        assertEquals(BedrockAnimation.Loop.LOOP, idle.loop());
        assertEquals(2.0, idle.length());
        BedrockAnimation.Track head = idle.bones().get("head").rotation();
        assertArrayEquals(new double[] {0, 5, 0}, head.sample(0.5), 1e-9);
        assertArrayEquals(new double[] {0, 10, 0}, head.sample(1.0), 1e-9);
        assertArrayEquals(new double[] {0, 5, 0}, head.sample(1.5), 1e-9);
        assertEquals(0.5, idle.localTime(2.5), 1e-9, "a looping animation wraps");
        BedrockAnimation.Clip attack = clips.get("animation.golem.attack");
        assertEquals(BedrockAnimation.Loop.ONCE, attack.loop());
        assertEquals(0.5, attack.localTime(9.0), "a one-shot animation stops at its end");
        // a keyframe can jump: the value before it differs from the value after it
        BedrockAnimation.Track swing = attack.bones().get("arm").rotation();
        assertArrayEquals(new double[] {-80, 0, 0}, swing.sample(0.25 - 1e-12), 1e-6);
        assertArrayEquals(new double[] {-60, 0, 0}, swing.sample(0.25 + 1e-12), 1e-6);
        // a constant value, a single number for all three, and the smooth mode passing through its keyframes
        assertArrayEquals(new double[] {0, 1, 0}, clips.get("animation.golem.walk").bones().get("leg").position().sample(3.0), 1e-9);
        assertArrayEquals(new double[] {2, 2, 2}, clips.get("animation.golem.walk").bones().get("head").scale().sample(0), 1e-9);
        BedrockAnimation.Track smooth = clips.get("animation.golem.smooth").bones().get("b").rotation();
        assertEquals(BedrockAnimation.Loop.HOLD, clips.get("animation.golem.smooth").loop());
        assertArrayEquals(new double[] {10, 0, 0}, smooth.sample(1.0), 1e-9);
        double mid = smooth.sample(0.5)[0];
        assertTrue(mid > 0 && mid < 10, "smooth blending stays between the keyframes here: " + mid);
    }

    @Test
    void theStatesBlendByWalkingAndAttacking() {
        Map<String, BedrockAnimation.Clip> clips = BedrockAnimation.parse(json(ANIMATIONS));
        BedrockAnimation.StateSet set = new BedrockAnimation.StateSet(clips.get("animation.golem.idle"), clips.get("animation.golem.walk"), clips.get("animation.golem.attack"));
        assertEquals(java.util.Set.of("head", "leg", "arm"), set.bones());
        double[] out = new double[9];

        set.evaluate("head", 1.0, 0.0, 0.0, out);       // standing: the idle head turn, no scale
        assertEquals(10.0, out[1], 1e-9);
        assertEquals(1.0, out[7], 1e-9);
        set.evaluate("head", 1.0, 1.0, 0.0, out);       // walking: the walk animation's constant head turn and scale
        assertEquals(20.0, out[1], 1e-9);
        assertEquals(2.0, out[7], 1e-9);
        set.evaluate("head", 1.0, 0.5, 0.0, out);       // half way between the two
        assertEquals(15.0, out[1], 1e-9);
        assertEquals(1.5, out[7], 1e-9);
        set.evaluate("leg", 0.0, 0.0, 0.0, out);        // only the walk animation moves the leg: it rests while standing
        assertEquals(0.0, out[0], 1e-9);
        assertEquals(1.0, out[7], 1e-9);
        set.evaluate("leg", 0.0, 1.0, 0.0, out);
        assertEquals(-30.0, out[0], 1e-9);
        assertEquals(1.0, out[4], 1e-9);
        set.evaluate("arm", 0.0, 0.0, 0.0, out);        // not swinging
        assertEquals(0.0, out[0], 1e-9);
        set.evaluate("arm", 0.0, 0.0, 0.5, out);        // half way through the swing: 0.25 s into a 0.5 s clip
        assertEquals(-60.0, out[0], 1e-9);
        set.evaluate("nothing", 0.0, 1.0, 0.5, out);
        assertEquals(1.0, out[6], 1e-9);
        assertNull(null);
        assertNotNull(set);
    }

    @Test
    void expressionsAreRefusedWithTheirText() {
        JsonObject molang = json("{ \"animations\": { \"animation.x.a\": { \"bones\": { \"b\": { \"rotation\": { \"0\": [\"math.sin(query.anim_time * 90) * 20\", 0, 0] } } } } } }");
        String message = assertThrows(IllegalArgumentException.class, () -> BedrockAnimation.parse(molang)).getMessage();
        assertTrue(message.contains("math.sin") && message.contains("plain numbers"), message);
        assertThrows(IllegalArgumentException.class, () -> BedrockAnimation.parse(json("{}")));
        // numbers written as text are fine
        BedrockAnimation.Clip ok = BedrockAnimation.parse(json("{ \"animations\": { \"animation.x.a\": { \"bones\": { \"b\": { \"rotation\": [\"15\", 0, \"0.5\"] } } } } }")).get("animation.x.a");
        assertArrayEquals(new double[] {15, 0, 0.5}, ok.bones().get("b").rotation().sample(0), 1e-9);
    }
}
