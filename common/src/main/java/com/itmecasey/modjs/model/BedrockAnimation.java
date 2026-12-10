package com.itmecasey.modjs.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads Bedrock animation files (Blockbench: Animate, export as Bedrock Animation) and samples them. Rotation, position and scale keyframes
 * with plain numbers are supported, with linear or smooth ({@code catmullrom}) blending; Molang expressions are not.
 */
public final class BedrockAnimation {
    private BedrockAnimation() {
    }

    public enum Loop {
        LOOP, ONCE, HOLD
    }

    /** One keyframe: the value just before it ({@code pre}) and just after it ({@code post}), and whether blending into it is smooth. */
    public record Key(double time, double[] pre, double[] post, boolean smooth) {
    }

    public static final class Track {
        private final List<Key> keys;

        Track(List<Key> keys) {
            this.keys = keys;
        }

        public List<Key> keys() {
            return keys;
        }

        /** The value at a time in seconds. */
        public double[] sample(double time) {
            if (time <= keys.get(0).time()) {
                return keys.get(0).post().clone();
            }
            Key last = keys.get(keys.size() - 1);
            if (time >= last.time()) {
                return last.pre().clone();
            }
            int i = 0;
            while (i + 1 < keys.size() - 1 && keys.get(i + 1).time() <= time) {
                i++;
            }
            Key a = keys.get(i);
            Key b = keys.get(i + 1);
            double f = (time - a.time()) / (b.time() - a.time());
            double[] out = new double[3];
            if (b.smooth() || a.smooth()) {
                double[] p0 = (i > 0 ? keys.get(i - 1) : a).post();
                double[] p3 = (i + 2 < keys.size() ? keys.get(i + 2) : b).pre();
                for (int c = 0; c < 3; c++) {
                    out[c] = catmullRom(p0[c], a.post()[c], b.pre()[c], p3[c], f);
                }
            } else {
                for (int c = 0; c < 3; c++) {
                    out[c] = a.post()[c] + (b.pre()[c] - a.post()[c]) * f;
                }
            }
            return out;
        }

        private static double catmullRom(double p0, double p1, double p2, double p3, double t) {
            double t2 = t * t;
            double t3 = t2 * t;
            return 0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3);
        }
    }

    public record BoneTracks(Track rotation, Track position, Track scale) {
    }

    public static final class Clip {
        private final String name;
        private final double length;
        private final Loop loop;
        private final Map<String, BoneTracks> bones;

        Clip(String name, double length, Loop loop, Map<String, BoneTracks> bones) {
            this.name = name;
            this.length = length;
            this.loop = loop;
            this.bones = bones;
        }

        public String name() {
            return name;
        }

        public double length() {
            return length;
        }

        public Loop loop() {
            return loop;
        }

        public Map<String, BoneTracks> bones() {
            return bones;
        }

        /** The time inside the clip for a running time in seconds, following the loop setting. */
        public double localTime(double seconds) {
            if (length <= 0) {
                return 0;
            }
            return switch (loop) {
                case LOOP -> seconds % length;
                case ONCE, HOLD -> Math.max(0, Math.min(length, seconds));
            };
        }
    }

    // -- reading -------------------------------------------------------------------------------------------------------------

    /** Every animation of a file by its name (for example {@code animation.golem.walk}). */
    public static Map<String, Clip> parse(JsonObject root) {
        if (!root.has("animations") || !root.get("animations").isJsonObject()) {
            throw new IllegalArgumentException("no 'animations' in the file (export it from Blockbench as Bedrock Animation)");
        }
        Map<String, Clip> clips = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("animations").entrySet()) {
            clips.put(entry.getKey(), readClip(entry.getKey(), entry.getValue().getAsJsonObject()));
        }
        return clips;
    }

    private static Clip readClip(String name, JsonObject clip) {
        Loop loop = Loop.ONCE;
        if (clip.has("loop") && clip.get("loop").isJsonPrimitive()) {
            if (clip.get("loop").getAsJsonPrimitive().isBoolean()) {
                loop = clip.get("loop").getAsBoolean() ? Loop.LOOP : Loop.ONCE;
            } else if (clip.get("loop").getAsString().equals("hold_on_last_frame")) {
                loop = Loop.HOLD;
            }
        }
        Map<String, BoneTracks> bones = new LinkedHashMap<>();
        double longest = 0;
        if (clip.has("bones")) {
            for (Map.Entry<String, JsonElement> bone : clip.getAsJsonObject("bones").entrySet()) {
                String where = "animation '" + name + "' bone '" + bone.getKey() + "'";
                JsonObject channels = bone.getValue().getAsJsonObject();
                Track rotation = channels.has("rotation") ? track(channels.get("rotation"), where + " rotation", 0.0) : null;
                Track position = channels.has("position") ? track(channels.get("position"), where + " position", 0.0) : null;
                Track scale = channels.has("scale") ? track(channels.get("scale"), where + " scale", 1.0) : null;
                for (Track t : new Track[] {rotation, position, scale}) {
                    if (t != null) {
                        longest = Math.max(longest, t.keys().get(t.keys().size() - 1).time());
                    }
                }
                bones.put(bone.getKey(), new BoneTracks(rotation, position, scale));
            }
        }
        double length = clip.has("animation_length") ? clip.get("animation_length").getAsDouble() : longest;
        return new Clip(name, length, loop, bones);
    }

    private static Track track(JsonElement element, String where, double fallback) {
        List<Key> keys = new ArrayList<>();
        if (element.isJsonArray() || element.isJsonPrimitive()) {
            double[] value = vec(element, where, fallback);
            keys.add(new Key(0, value, value, false));
        } else {
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                double time;
                try {
                    time = Double.parseDouble(entry.getKey());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(where + ": '" + entry.getKey() + "' is not a time in seconds");
                }
                JsonElement value = entry.getValue();
                if (value.isJsonObject()) {
                    JsonObject object = value.getAsJsonObject();
                    double[] post = object.has("post") ? vec(object.get("post"), where, fallback) : vec(object.get("pre"), where, fallback);
                    double[] pre = object.has("pre") ? vec(object.get("pre"), where, fallback) : post;
                    boolean smooth = object.has("lerp_mode") && object.get("lerp_mode").getAsString().equals("catmullrom");
                    keys.add(new Key(time, pre, post, smooth));
                } else {
                    double[] v = vec(value, where, fallback);
                    keys.add(new Key(time, v, v, false));
                }
            }
            keys.sort((a, b) -> Double.compare(a.time(), b.time()));
        }
        if (keys.isEmpty()) {
            throw new IllegalArgumentException(where + " has no keyframes");
        }
        return new Track(keys);
    }

    private static double[] vec(JsonElement element, String where, double fallback) {
        if (element.isJsonPrimitive()) {
            double single = number(element, where);
            return new double[] {single, single, single};
        }
        JsonArray array = element.getAsJsonArray();
        if (array.size() != 3) {
            throw new IllegalArgumentException(where + ": a keyframe is a list of three numbers");
        }
        return new double[] {number(array.get(0), where), number(array.get(1), where), number(array.get(2), where)};
    }

    private static double number(JsonElement element, String where) {
        JsonElement primitive = element;
        if (!primitive.isJsonPrimitive()) {
            throw new IllegalArgumentException(where + ": a keyframe value must be a number");
        }
        if (primitive.getAsJsonPrimitive().isNumber()) {
            return primitive.getAsDouble();
        }
        String text = primitive.getAsString().strip();
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(where + " uses the expression '" + text + "'; only plain numbers are supported in keyframes");
        }
    }

    // -- blending the three states ----------------------------------------------------------------------------------------------

    /** The idle, walk and attack animations of an entity, blended by how much it is walking and how far into a swing it is. */
    public static final class StateSet {
        private final Clip idle;
        private final Clip walk;
        private final Clip attack;

        public StateSet(Clip idle, Clip walk, Clip attack) {
            this.idle = idle;
            this.walk = walk;
            this.attack = attack;
        }

        public boolean isEmpty() {
            return idle == null && walk == null && attack == null;
        }

        /** The names of the bones any of the animations moves. */
        public java.util.Set<String> bones() {
            java.util.Set<String> out = new java.util.LinkedHashSet<>();
            for (Clip clip : new Clip[] {idle, walk, attack}) {
                if (clip != null) {
                    out.addAll(clip.bones().keySet());
                }
            }
            return out;
        }

        /**
         * Fills {@code out} with the movement of one bone: rotation in degrees (0 to 2), position in model units (3 to 5), scale factors (6 to 8).
         * {@code seconds} is the running time, {@code walking} 0 to 1 how much the entity is walking, {@code attackProgress} 0 to 1 through a swing
         * (0 means not swinging). Rotation and position are added to the bone's own pose, scale is multiplied.
         */
        public void evaluate(String bone, double seconds, double walking, double attackProgress, double[] out) {
            java.util.Arrays.fill(out, 0.0);
            out[6] = 1.0;
            out[7] = 1.0;
            out[8] = 1.0;
            double[] a = new double[9];
            double[] b = new double[9];
            boolean haveIdle = sample(idle, bone, seconds, a);
            boolean haveWalk = sample(walk, bone, seconds, b);
            double w = Math.max(0.0, Math.min(1.0, walking));
            if (haveIdle && haveWalk) {
                for (int i = 0; i < 9; i++) {
                    out[i] = a[i] + (b[i] - a[i]) * w;
                }
            } else if (haveIdle) {
                System.arraycopy(a, 0, out, 0, 9);
            } else if (haveWalk) {
                for (int i = 0; i < 9; i++) {
                    double rest = i >= 6 ? 1.0 : 0.0;
                    out[i] = rest + (b[i] - rest) * w;
                }
            }
            if (attack != null && attackProgress > 0.0) {
                double[] c = new double[9];
                if (sample(attack, bone, attackProgress * attack.length(), c)) {
                    System.arraycopy(c, 0, out, 0, 9);
                }
            }
        }

        private static boolean sample(Clip clip, String bone, double seconds, double[] out) {
            if (clip == null) {
                return false;
            }
            BoneTracks tracks = clip.bones().get(bone);
            if (tracks == null) {
                return false;
            }
            double t = clip.localTime(seconds);
            double[] rot = tracks.rotation() == null ? new double[] {0, 0, 0} : tracks.rotation().sample(t);
            double[] pos = tracks.position() == null ? new double[] {0, 0, 0} : tracks.position().sample(t);
            double[] scl = tracks.scale() == null ? new double[] {1, 1, 1} : tracks.scale().sample(t);
            System.arraycopy(rot, 0, out, 0, 3);
            System.arraycopy(pos, 0, out, 3, 3);
            System.arraycopy(scl, 0, out, 6, 3);
            return true;
        }
    }
}
