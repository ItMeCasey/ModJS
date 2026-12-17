package com.itmecasey.modjs.script;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Which ModJS features the running build supports. The rules are plain data: a feature is supported from a Minecraft version on, or
 * everywhere, and may carry a note per build (for example a loader difference). Scripts read it through {@code Platform.supports(id)} and
 * {@code Platform.features()}, players through {@code /modjs features}, and errors for a missing feature build their text from the same entry.
 */
public final class Features {
    /** The build a rule is asked about: Minecraft version such as {@code 1.20.1} or {@code 26.2}, and loader {@code forge} or {@code neoforge}. */
    public record Build(String mcVersion, String loader) {
        /** True when the Minecraft version is {@code major.minor} or newer (patch numbers are ignored). */
        public boolean atLeast(int major, int minor) {
            String[] parts = mcVersion.split("[.]");
            try {
                int actualMajor = Integer.parseInt(parts[0]);
                int actualMinor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
                return actualMajor > major || (actualMajor == major && actualMinor >= minor);
            } catch (NumberFormatException e) {
                return false;
            }
        }

        public boolean isForge() {
            return loader.equals("forge");
        }

        public boolean is1_20() {
            return !atLeast(1, 21);
        }
    }

    /** One feature: id, description, the support rule, and the note shown for a build (empty when there is none). */
    public record Feature(String id, String description, Predicate<Build> supported, Function<Build, String> note) {
    }

    /** A feature as seen from one build. */
    public record Status(String id, String description, boolean supported, String note) {
    }

    private static final Function<Build, String> NO_NOTE = build -> "";
    private static final Predicate<Build> EVERYWHERE = build -> true;

    private static final List<Feature> ALL = List.of(
        everywhere("mob_effect", "StartupEvents.registry('mob_effect'): mob effects with attribute modifiers and tick and apply hooks"),
        everywhere("potion", "StartupEvents.registry('potion'): potions made from effects"),
        everywhere("brewing", "Brewing recipes for scripted potions"),
        everywhere("sound_event", "StartupEvents.registry('sound_event'): sound events with subtitles"),
        everywhere("particle_type", "StartupEvents.registry('particle_type'): particle types"),
        everywhere("damage_type", "StartupEvents.registry('damage_type') and Utils.hurt: damage types with death messages"),
        new Feature("enchantment", "StartupEvents.registry('enchantment'): data-driven enchantments",
            build -> build.atLeast(1, 21),
            build -> build.atLeast(1, 21) ? "" : "Enchantments are data-driven from Minecraft 1.21 on"),
        everywhere("block_states", "Scripted block states: integer, boolean and enum properties with per-state models, and world.setBlockProperty"),
        everywhere("recipe_types", "StartupEvents.registry('recipe_type'), event.custom(type, body), Utils.findRecipe and recipesOfType"),
        everywhere("shape_model", "shape() on a scripted block: collision and a generated model from its boxes"),
        everywhere("block_look", "noOcclusion, noCollision and renderType on a scripted block"),
        everywhere("block_model_files", "A block model or blockstate file in the pack wins over the generated one for a scripted block"),
        new Feature("button_sprites", "Title screen button sprites (idle, hover, pressed)", EVERYWHERE,
            build -> build.is1_20()
                ? "No GUI sprite system: sprites are read as plain textures and drawn as nine slices, with the border from the picture's .png.mcmeta (gui.scaling.border) or the whole picture stretched"
                : ""),
        everywhere("script_packs", "ScriptManager.addRoot: scripts, assets and data shipped by other mods"),
        everywhere("scripted_block_neighbors", "be.neighbor, be.getDimension and be.getFacing on scripted block entities"),
        everywhere("slot_rules", "Slot rules in inventory({ slots }): output and accepts"),
        everywhere("sided_item_access", "sides and noExtract in inventory({ slots, sides }): hoppers and pipes see the configured faces"),
        everywhere("force_load", "level.forceLoad(chunkX, chunkZ, on)"),
        everywhere("structure_placement", "world.placeStructure and structureSize"),
        everywhere("world_fill", "level.fill(x1, y1, z1, x2, y2, z2, block)"),
        new Feature("creative_tab_removal", "StartupEvents.modifyCreativeTab: event.remove(...ids) and event.removeAll()", EVERYWHERE,
            build -> build.isForge()
                ? "Removes every variant of an item from a tab, and there is no separate search tab removal, because Forge's tab event has one list for both"
                : ""),
        everywhere("dirt_background", "Title screen background 'dirt': a tiled dirt texture"),
        new Feature("fluid_properties", "viscosity, temperature and density of a scripted fluid",
            build -> !build.loader().equals("fabric"),
            build -> build.loader().equals("fabric") ? "Fabric has no fluid type object, so these values change nothing in the game" : "")
    );

    private Features() {
    }

    private static Feature everywhere(String id, String description) {
        return new Feature(id, description, EVERYWHERE, NO_NOTE);
    }

    /** The build the game is running, from the values the platform module configured. */
    public static Build current() {
        return new Build(PlatformBinding.mcVersionValue(), com.itmecasey.modjs.format.LoaderNames.loader());
    }

    public static List<Feature> all() {
        return ALL;
    }

    public static List<String> ids() {
        List<String> ids = new ArrayList<>();
        for (Feature feature : ALL) {
            ids.add(feature.id());
        }
        return ids;
    }

    /** The feature with this id; an unknown id is an {@link IllegalArgumentException} naming the id and the nearest ids. */
    public static Feature find(String id) {
        for (Feature feature : ALL) {
            if (feature.id().equals(id)) {
                return feature;
            }
        }
        throw new IllegalArgumentException("Unknown ModJS feature '" + id + "'. Nearby ids: " + String.join(", ", nearby(id, 4)));
    }

    /** Whether the build supports the feature. */
    public static boolean supports(Build build, String id) {
        return find(id).supported().test(build);
    }

    public static Status status(Build build, Feature feature) {
        return new Status(feature.id(), feature.description(), feature.supported().test(build), feature.note().apply(build));
    }

    /** Every feature as seen from the build, in registry order. */
    public static List<Status> statuses(Build build) {
        List<Status> out = new ArrayList<>();
        for (Feature feature : ALL) {
            out.add(status(build, feature));
        }
        return out;
    }

    /** The message for a script that uses a feature this build lacks; built from the feature's own note. */
    public static String unsupportedMessage(Build build, String id) {
        Feature feature = find(id);
        Status status = status(build, feature);
        String loader = build.loader();
        String where = "Minecraft " + build.mcVersion() + " (" + loader + ")";
        String reason = status.note().isEmpty() ? "" : ": " + status.note();
        return "ModJS feature '" + id + "' (" + feature.description() + ") is not supported on " + where + reason;
    }

    /** Throws a script-visible error when the running build lacks the feature. */
    public static void require(String id) {
        Build build = current();
        if (!supports(build, id)) {
            throw org.mozilla.javascript.Context.reportRuntimeError(unsupportedMessage(build, id));
        }
    }

    /** The plain text of {@code /modjs features}: a header line and one line per feature. */
    public static List<String> lines(Build build) {
        List<String> out = new ArrayList<>();
        List<Status> statuses = statuses(build);
        long supported = statuses.stream().filter(Status::supported).count();
        out.add("ModJS features on Minecraft " + build.mcVersion() + " (" + build.loader() + "): " + supported + " of " + statuses.size() + " supported");
        for (Status status : statuses) {
            String line = status.id() + ": " + (status.supported() ? "supported" : "not supported");
            if (!status.note().isEmpty()) {
                line += " - " + status.note();
            }
            out.add(line);
        }
        return out;
    }

    private static List<String> nearby(String id, int count) {
        String wanted = id == null ? "" : id.toLowerCase(java.util.Locale.ROOT);
        List<String> ids = ids();
        ids.sort(Comparator.comparingInt((String candidate) -> rank(wanted, candidate)).thenComparing(Comparator.naturalOrder()));
        return ids.subList(0, Math.min(count, ids.size()));
    }

    private static int rank(String wanted, String candidate) {
        int distance = distance(wanted, candidate);
        if (!wanted.isEmpty() && (candidate.contains(wanted) || wanted.contains(candidate))) {
            distance -= 100;
        }
        return distance;
    }

    private static int distance(String a, String b) {
        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[b.length()];
    }
}
